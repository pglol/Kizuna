package net.pglol.kata;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Walls take a beating and come back. A strike that meets a wall instead of a body dents it (each game draws
 * the dent and its cracks: see client Dents); hit again and again, or a body slammed into the same spot, and
 * the block breaks out. Cracks fade after a few seconds without being hit, and a broken block grows back where it
 * was a few seconds later (once nobody's standing in its space). Nothing is ever dropped or lost: blocks
 * with contents, unbreakable ones and very hard ones only ever crack, and anything still broken when the
 * server stops (or after a crash, on the next start) is put back.
 */
public final class Walls {
    private Walls() {}

    /** Whether blocks can break out at all (cracks always show). Toggled with /kata walls. */
    public static boolean breaking = true;
    /** How long a broken block stays out (ticks). */
    private static final int REGROW = 140;
    /** Cracks start fading after this long without a blow (ticks). */
    private static final int FADE_AFTER = 60;

    private static final class Crack {
        float dmg;
        int last;
    }

    private record Key(RegistryKey<World> dim, BlockPos pos) { }

    /** (glass: it's back only when there's nobody by to see it come.) */
    private record Broken(RegistryKey<World> dim, BlockPos pos, BlockState state, int at, boolean glass) { }

    private static final Map<Key, Crack> CRACKS = new HashMap<>();
    private static final List<Broken> BROKEN = new ArrayList<>();
    private static MinecraftServer server;

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(Walls::tick);
        Glass.register();
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            recover(s);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            restoreAll(s);
        });
        // Rubble an older version left saved with the world: gone when it loads.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, w) -> {
            if (e.getCommandTags().contains(DEBRIS)) e.discard();
        });
    }

    // ---- strikes meeting a wall ----

    /**
     * A strike that touched nobody: if the limb's line ran into a wall within reach, it hits the wall.
     * Lights chip it; a full heavy cracks it deep (two of them and it's through).
     */
    static void strike(ServerPlayerEntity p, Fighting.Move m, float power) {
        float pitch = MathHelper.clamp(p.getPitch(), -35, 35);
        Vec3d look = Vec3d.fromPolar(pitch, p.getYaw());
        Vec3d from = p.getEyePos().add(0, m.leg() ? -0.75 : -0.25, 0);
        double reach = m.leg() ? 2.2 : 1.9;
        BlockHitResult r = p.getWorld().raycast(new RaycastContext(from, from.add(look.multiply(reach)), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
        float amount = (m.heavy() ? 0.28f + 0.5f * power : 0.11f) * (m.leg() ? 1.2f : 1f);
        if (Solids.strike(p, from, from.add(look.multiply(reach)), r.getType() == HitResult.Type.BLOCK ? r.getPos().distanceTo(from) : 99, amount)) return;
        if (r.getType() != HitResult.Type.BLOCK || !(p.getWorld() instanceof ServerWorld w)) return;
        dent(w, r.getPos(), r.getSide(), m.heavy() ? 0.38f + 0.34f * power : 0.2f, false);
        crack(w, r.getBlockPos(), amount, r.getPos(), p);
    }

    /**
     * A body slammed into a wall at speed (blocks a tick): the blocks it hit at the back and shoulders
     * crack or burst.
     */
    static void slam(Entity p, double speed) {
        if (!(p.getWorld() instanceof ServerWorld w)) return;
        float amount = (float) MathHelper.clamp((speed - 0.15) * 3.2, 0.35, 1.8);
        Box b = p.getBoundingBox();
        Entity by = p instanceof ServerPlayerEntity ? p : null;
        // The face it hit (the side with the most wall at the back and shoulders): a crater there.
        for (Direction d : Direction.Type.HORIZONTAL) {
            double cx = (b.minX + b.maxX) / 2 + d.getOffsetX() * (b.getLengthX() / 2 + 0.2);
            double cz = (b.minZ + b.maxZ) / 2 + d.getOffsetZ() * (b.getLengthZ() / 2 + 0.2);
            for (double y : new double[] {1.1, 0.4, 1.6}) {
                BlockPos at = BlockPos.ofFloored(cx, b.minY + y, cz);
                if (w.getBlockState(at).getCollisionShape(w, at).isEmpty()) continue;
                crater(w, at, new Vec3d(cx, b.minY + y, cz), amount, by, d.getOpposite());
                return;
            }
        }
    }

    /** As slam, the wall being that way: found out ahead of it (a body going in head first has its hips well short of it). */
    static void slam(Entity p, double speed, Direction wall) {
        if (!(p.getWorld() instanceof ServerWorld w)) return;
        Vec3d way = Vec3d.of(wall.getVector()).multiply(2);
        for (double y : new double[] {0.8, 1.2, 0.4}) {
            Vec3d from = p.getPos().add(0, y, 0);
            BlockHitResult r = w.raycast(new RaycastContext(from, from.add(way), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
            if (r.getType() != HitResult.Type.BLOCK || r.getSide() != wall.getOpposite()) continue;
            crater(w, r.getBlockPos(), r.getPos(), (float) MathHelper.clamp((speed - 0.15) * 3.2, 0.35, 1.8), p instanceof ServerPlayerEntity ? p : null, r.getSide());
            return;
        }
        slam(p, speed);
    }

    /** A body driven into the ground (a slam): a crater in the floor under it. */
    public static void crater(ServerWorld w, BlockPos center, Vec3d at, float amount, Entity by) {
        crater(w, center, at, amount, by, Direction.UP);
    }

    /** Marked there, on that face, on every screen near. */
    static void dent(ServerWorld w, Vec3d at, Direction out, float size, boolean hole) {
        BlockState on = w.getBlockState(BlockPos.ofFloored(at.subtract(Vec3d.of(out.getVector()).multiply(0.05))));
        if (!hole && (Glass.is(on) || on.isIn(Glass.CHIPS))) return; // (it doesn't dent, it goes)
        KataNet.Dent d = new KataNet.Dent(at.x, at.y, at.z, out.getId(), size, w.random.nextInt(1 << 20), hole);
        for (ServerPlayerEntity p : net.fabricmc.fabric.api.networking.v1.PlayerLookup.around(w, at, 64))
            if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, KataNet.Dent.ID)) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, d);
    }

    /**
     * A crater: the surface caves in where it was hit (`out`: the way its face looks). Nothing flies off it.
     */
    public static void crater(ServerWorld w, BlockPos center, Vec3d at, float amount, Entity by, Direction out) {
        // The surface itself caves in there; only a second one in the same place goes through it.
        dent(w, at, out, 0.72f + 0.38f * Math.min(1.6f, amount), false);
        Crack was = CRACKS.get(new Key(w.getRegistryKey(), center.toImmutable()));
        crack(w, center, was == null ? Math.min(amount, 0.55f) : amount, at, by);
    }

    private static final String DEBRIS = "kata_debris";

    /** Glass out, all of it at once, to come back later. */
    static void out(ServerWorld w, List<BlockPos> all) {
        int now = w.getServer().getTicks();
        for (BlockPos p : all) {
            BlockState s = w.getBlockState(p);
            CRACKS.remove(new Key(w.getRegistryKey(), p));
            w.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS | Block.FORCE_STATE);
            BROKEN.add(new Broken(w.getRegistryKey(), p.toImmutable(), s, now, true));
        }
        save();
    }

    /** A blow of `amount` (1 is through) on the block at pos, felt at `at`. */
    public static void crack(ServerWorld w, BlockPos pos, float amount, Vec3d at, Entity by) {
        BlockState s = w.getBlockState(pos);
        if (s.isAir() || s.getCollisionShape(w, pos).isEmpty()) return;
        float hard = s.getHardness(w, pos);
        if (hard < 0) return; // bedrock and the like: not a mark on it
        // Glass doesn't dent: a blow that means it puts it out, a light one takes a few.
        if (Glass.is(s) || s.isIn(Glass.CHIPS)) {
            boolean paint = !Glass.is(s);
            Crack g = CRACKS.computeIfAbsent(new Key(w.getRegistryKey(), pos.toImmutable()), x -> new Crack());
            g.last = w.getServer().getTicks();
            Vec3d way = Vec3d.ofCenter(pos).subtract(by == null ? at : by.getEyePos()).multiply(1, 0.3, 1);
            way = way.lengthSquared() < 1e-6 ? new Vec3d(0, 0, 0) : way.normalize().multiply(5 + 7 * Math.min(1, amount));
            if ((g.dmg += amount) < 0.3f) w.playSound(null, pos, s.getSoundGroup().getHitSound(), SoundCategory.BLOCKS, 0.9f, 1.1f);
            else if (paint) {
                Glass.chip(w, pos, at, way.multiply(-0.6));
                g.dmg = 0;
            } else if (breaking && (!(by instanceof ServerPlayerEntity sp) || sp.canModifyAt(w, pos))) Glass.shatter(w, pos, at, way);
            return;
        }
        // Harder stuff takes more (stone about as given, deepslate and bricks a little more).
        amount /= Math.max(0.6f, Math.min(3f, hard / 1.5f + 0.2f));
        int now = w.getServer().getTicks();
        Key k = new Key(w.getRegistryKey(), pos.toImmutable());
        Crack c = CRACKS.computeIfAbsent(k, x -> new Crack());
        c.dmg += amount;
        c.last = now;
        // The knock of it.
        w.playSound(null, pos, s.getSoundGroup().getHitSound(), SoundCategory.BLOCKS, 0.7f + amount, 0.6f + w.random.nextFloat() * 0.2f);
        if (c.dmg >= 1 && canBreak(w, pos, s, by)) {
            CRACKS.remove(k);
            w.playSound(null, pos, s.getSoundGroup().getBreakSound(), SoundCategory.BLOCKS, 1, 0.8f); // (its sound, without Minecraft's burst of pieces)
            Vec3d fromHit = Vec3d.ofCenter(pos).subtract(at);
            Direction face = Direction.getFacing(-fromHit.x, -fromHit.y, -fromHit.z);
            dent(w, Vec3d.ofCenter(pos).add(Vec3d.of(face.getVector()).multiply(0.5)), face, 1, true);
            // Out, with nothing dropped and nothing next to it knocked off.
            w.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS | Block.FORCE_STATE);
            BROKEN.add(new Broken(w.getRegistryKey(), pos.toImmutable(), s, now, false));
            save();
            return;
        }
        c.dmg = Math.min(c.dmg, 0.95f);
    }

    private static boolean canBreak(ServerWorld w, BlockPos pos, BlockState s, Entity by) {
        if (!breaking || s.hasBlockEntity() || !s.getFluidState().isEmpty() || s.getHardness(w, pos) > 4) return false;
        if (!w.getWorldBorder().contains(pos)) return false;
        return !(by instanceof ServerPlayerEntity sp) || sp.canModifyAt(w, pos);
    }

    // ---- healing ----

    private static void tick(MinecraftServer s) {
        server = s;
        int now = s.getTicks();
        if (!CRACKS.isEmpty() && now % 5 == 0) {
            for (Iterator<Map.Entry<Key, Crack>> it = CRACKS.entrySet().iterator(); it.hasNext(); ) {
                var e = it.next();
                Crack c = e.getValue();
                if (now - c.last < FADE_AFTER) continue;
                ServerWorld w = s.getWorld(e.getKey().dim());
                c.dmg -= 0.06f;
                if (w == null) {
                    it.remove();
                    continue;
                }
                if (c.dmg <= 0.02f) it.remove();
            }
        }
        if (BROKEN.isEmpty()) return;
        boolean changed = false;
        for (Iterator<Broken> it = BROKEN.iterator(); it.hasNext(); ) {
            Broken b = it.next();
            if (now - b.at < (b.glass ? 600 : REGROW)) continue;
            ServerWorld w = s.getWorld(b.dim);
            if (w == null) {
                it.remove();
                changed = true;
                continue;
            }
            // Not into anyone standing in the gap: it waits for them.
            if (!w.getEntitiesByClass(LivingEntity.class, new Box(b.pos), e -> e.isAlive()).isEmpty()) continue;
            if (b.glass && now - b.at < 2400 && w.isPlayerInRange(b.pos.getX(), b.pos.getY(), b.pos.getZ(), 20)) continue;
            if (w.getBlockState(b.pos).isAir()) {
                w.setBlockState(b.pos, b.state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                if (!b.glass) w.playSound(null, b.pos, b.state.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 0.6f, 0.8f);
            }
            it.remove();
            changed = true;
        }
        if (changed) save();
    }

    private static void restoreAll(MinecraftServer s) {
        for (Broken b : BROKEN) {
            ServerWorld w = s.getWorld(b.dim);
            if (w != null && w.getBlockState(b.pos).isAir()) w.setBlockState(b.pos, b.state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
        BROKEN.clear();
        CRACKS.clear();
        save();
    }

    // ---- kept on disk while anything's out, so a crash never leaves a hole ----

    private static Path file() {
        return server == null ? null : server.getSavePath(WorldSavePath.ROOT).resolve("kata_walls.txt");
    }

    private static void save() {
        Path f = file();
        if (f == null) return;
        try {
            if (BROKEN.isEmpty()) {
                Files.deleteIfExists(f);
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (Broken b : BROKEN)
                sb.append(b.dim.getValue()).append(' ').append(b.pos.getX()).append(' ').append(b.pos.getY()).append(' ').append(b.pos.getZ())
                    .append(' ').append(net.minecraft.command.argument.BlockArgumentParser.stringifyBlockState(b.state)).append('\n');
            Files.writeString(f, sb.toString(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            KataCore.LOG.warn("Couldn't note the broken walls", e);
        }
    }

    private static void recover(MinecraftServer s) {
        Path f = file();
        if (f == null || !Files.exists(f)) return;
        try {
            for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                String[] t = line.trim().split(" ");
                if (t.length != 5) continue;
                ServerWorld w = s.getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.of(t[0])));
                if (w == null) continue;
                BlockPos pos = new BlockPos(Integer.parseInt(t[1]), Integer.parseInt(t[2]), Integer.parseInt(t[3]));
                // (by name: the numbers aren't the same from one version of the mods to the next)
                BlockState st = t[4].matches("[0-9]+") ? Block.getStateFromRawId(Integer.parseInt(t[4])) : net.minecraft.command.argument.BlockArgumentParser.block(net.minecraft.registry.Registries.BLOCK.getReadOnlyWrapper(), t[4], false).blockState();
                if (w.getBlockState(pos).isAir() && !st.isAir()) w.setBlockState(pos, st, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            }
            Files.deleteIfExists(f);
        } catch (Exception e) {
            KataCore.LOG.warn("Couldn't put back the walls broken before the last stop", e);
        }
    }
}
