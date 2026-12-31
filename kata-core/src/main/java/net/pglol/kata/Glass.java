package net.pglol.kata;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Glass: a body sent into it fast goes through it and on, and a strike that means it puts it out. What's glass is a block
 * tag (kata_core:shatters), so any world's can be added. Another (kata_core:chips) is windows that are only painted on, with
 * nothing behind them: shards fly, and it holds. It's put back by Walls, once there's nobody by to see it.
 */
public final class Glass {
    private Glass() {}

    public static final TagKey<Block> SHATTERS = tag("shatters"), CHIPS = tag("chips"), OVER = tag("glass_over");
    /** How fast a body has to go into it to go through (blocks a second): across, a knockdown from a step or two off is enough; and down on to a roof of it. */
    public static final double THROUGH = 3.5, DOWN = 9;

    private static TagKey<Block> tag(String n) {
        return TagKey.of(RegistryKeys.BLOCK, Identifier.of(KataCore.ID, n));
    }

    public static boolean is(BlockState s) {
        return s.isIn(SHATTERS);
    }

    /** The glass at that spot (a door's own block, if it's what's held over one), or null. */
    public static BlockPos at(World w, BlockPos p) {
        BlockPos q = p;
        for (int i = 0; i < 4 && w.getBlockState(q).isIn(OVER); i++) q = q.down();
        return is(w.getBlockState(q)) ? q.toImmutable() : null;
    }

    /** What goes with that one: the glass joined on to it within a block, and what's held over a door of it. The same on every side of the wire. */
    public static List<BlockPos> pane(World w, BlockPos at) {
        Set<BlockPos> all = new LinkedHashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(at.toImmutable());
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            if (!is(w.getBlockState(p)) || !all.add(p)) continue;
            for (var d : net.minecraft.util.math.Direction.values()) {
                BlockPos q = p.offset(d);
                if (Math.abs(q.getX() - at.getX()) <= 1 && Math.abs(q.getY() - at.getY()) <= 1 && Math.abs(q.getZ() - at.getZ()) <= 1) next.add(q);
            }
        }
        for (BlockPos p : List.copyOf(all)) for (BlockPos q = p.up(); w.getBlockState(q).isIn(OVER); q = q.up()) all.add(q);
        return new ArrayList<>(all);
    }

    /** Out it goes, the shards on the way it was hit (blocks a second). */
    static void shatter(ServerWorld w, BlockPos at, Vec3d hit, Vec3d way) {
        List<BlockPos> all = pane(w, at);
        if (all.isEmpty()) return;
        int[] was = new int[all.size()];
        for (int i = 0; i < was.length; i++) was[i] = Block.getRawIdFromState(w.getBlockState(all.get(i)));
        Walls.out(w, all);
        tell(w, new KataNet.Shatter(all, was, hit, way, false));
    }

    /** Only painted on: a spray of it, and it holds. */
    static void chip(ServerWorld w, BlockPos at, Vec3d hit, Vec3d way) {
        tell(w, new KataNet.Shatter(List.of(at.toImmutable()), new int[] {Block.getRawIdFromState(w.getBlockState(at))}, hit, way, true));
    }

    private static void tell(ServerWorld w, KataNet.Shatter s) {
        for (ServerPlayerEntity p : net.fabricmc.fabric.api.networking.v1.PlayerLookup.around(w, s.hit(), 80))
            if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, KataNet.Shatter.ID)) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, s);
    }

    // ---- a body going through it: whoever's game works the fall out sees it first, and says so ----

    /** Fighters lately dead (id -> tick, where): their bodies fly on, and the server has nobody there any more. */
    private static final Map<Integer, Object[]> DEAD = new HashMap<>();
    /** When each player last said so, and how often in that tick. */
    private static final Map<java.util.UUID, int[]> SAID = new HashMap<>();

    static void register() {
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((e, by) -> {
            if (DEAD.size() > 256) DEAD.clear();
            if (e instanceof Dummy) DEAD.put(e.getId(), new Object[] {e.getServer().getTicks(), e.getPos()});
        });
    }

    static void through(ServerPlayerEntity p, KataNet.Through t) {
        ServerWorld w = p.getServerWorld();
        int now = p.getServer().getTicks();
        BlockPos at = t.pos();
        if (!w.isChunkLoaded(at) || at.getSquaredDistance(p.getPos()) > 64 * 64) return;
        int[] said = SAID.computeIfAbsent(p.getUuid(), k -> new int[2]);
        if (SAID.size() > 512) SAID.clear();
        said[1] = said[0] == now ? said[1] + 1 : 0;
        said[0] = now;
        Entity e = w.getEntityById(t.body());
        boolean ok = is(w.getBlockState(at)) && Walls.breaking && said[1] < 8 && p.canModifyAt(w, at);
        if (e == p) ok &= Vec3d.ofCenter(at).squaredDistanceTo(p.getPos()) < 8 * 8;
        else if (e instanceof Dummy d && d.isAlive()) ok &= d.fallWith(p) && d.down() > 0 && Vec3d.ofCenter(at).squaredDistanceTo(d.getPos()) < 8 * 8;
        else {
            Object[] dead = DEAD.get(t.body());
            ok &= dead != null && now - (int) dead[0] < 160 && Vec3d.ofCenter(at).squaredDistanceTo((Vec3d) dead[1]) < 32 * 32;
        }
        if (!ok) { // (their game has taken it out already: it's still there)
            for (BlockPos q : BlockPos.iterate(at.add(-1, -1, -1), at.add(1, 4, 1))) p.networkHandler.sendPacket(new BlockUpdateS2CPacket(w, q));
            return;
        }
        Vec3d way = t.way().lengthSquared() > 45 * 45 ? t.way().normalize().multiply(45) : t.way();
        if (!Double.isFinite(way.lengthSquared())) way = Vec3d.ZERO;
        shatter(w, at, Vec3d.ofCenter(at), way);
        if (e instanceof LivingEntity l && l.isAlive()) l.damage(w.getDamageSources().flyIntoWall(), 1.5f);
    }
}
