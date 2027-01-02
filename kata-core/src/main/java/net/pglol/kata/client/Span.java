package net.pglol.kata.client;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChainBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * A chain strung between two things: not a bar. It gives under whoever hangs from it, most in the middle and
 * hardly at all by the ends, bends to their hands and goes with their swing; let go of, it twangs and settles.
 * Walked on, it gives a little too, under each foot.
 *
 * Where the body is says it all (the hands are always the same way above the feet), so everyone sees the same
 * bend without being told. While it's bent its blocks aren't drawn and the links are; what was there is still
 * known here ({@link #state}), so it's held on to just the same.
 */
final class Span {
    private Span() {}

    /** The hands above the feet, hanging. */
    static final double REACH = 2.0;
    private static final int MOST = 32;

    /** From its first block to its last, and which way it runs. */
    record Line(BlockPos a, BlockPos b, Direction.Axis axis) {
        double length() {
            return b.getX() - a.getX() + b.getZ() - a.getZ() + 1;
        }

        Vec3d unit() {
            return axis == Direction.Axis.X ? new Vec3d(1, 0, 0) : new Vec3d(0, 0, 1);
        }

        /** The end it starts from. */
        Vec3d start() {
            return Vec3d.ofCenter(a).subtract(unit().multiply(0.5));
        }

        /** How far along it (blocks from the start) this is. */
        double along(Vec3d p) {
            return p.subtract(start()).dotProduct(unit());
        }

        /** How far it gives at most, with someone's weight this far along. */
        double give(double along) {
            double f = MathHelper.clamp(along / length(), 0, 1);
            return Math.min(1.0, 0.07 * length()) * 4 * f * (1 - f);
        }
    }

    private static final Map<BlockPos, BlockState> HIDDEN = new HashMap<>();
    private static final Map<BlockPos, Bend> BENDS = new HashMap<>();
    private static World in;

    /** What's really there to take hold of: the block, or the link of a bent chain that isn't drawn just now. */
    static BlockState state(World w, BlockPos b) {
        BlockState s = w.getBlockState(b);
        if (bagged(w, b, s)) return Blocks.AIR.getDefaultState();
        if (HIDDEN.isEmpty() || !s.isAir()) return s;
        return HIDDEN.getOrDefault(b, s);
    }

    /** A link of what a punching bag hangs on: that's there for the bag, and nobody takes hold of it (so, to hands and feet, it isn't there). */
    private static boolean bagged(World w, BlockPos b, BlockState s) {
        if (!(s.getBlock() instanceof ChainBlock) || s.get(Properties.AXIS) != Direction.Axis.Y) return false;
        BlockPos.Mutable m = b.mutableCopy();
        for (int i = 0; i < 48; i++) {
            BlockState u = w.getBlockState(m.move(Direction.DOWN));
            if (u.getBlock() instanceof net.pglol.kata.api.OnLine) return true;
            if (!(u.getBlock() instanceof ChainBlock) || u.get(Properties.AXIS) != Direction.Axis.Y) return false;
        }
        return false;
    }

    private static boolean link(World w, BlockPos b, Direction.Axis a) {
        BlockState s = state(w, b);
        return s.getBlock() instanceof ChainBlock && s.get(Properties.AXIS) == a;
    }

    /** The strung chain b is part of, or null (not a chain, made fast at one end only, or too short to give). */
    static Line at(World w, BlockPos b) {
        BlockState s = state(w, b);
        if (!(s.getBlock() instanceof ChainBlock) || s.get(Properties.AXIS) == Direction.Axis.Y) return null;
        Direction.Axis axis = s.get(Properties.AXIS);
        Direction d = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        BlockPos lo = b, hi = b;
        for (int k = 0; k < MOST && link(w, lo.offset(d, -1), axis); k++) lo = lo.offset(d, -1);
        for (int k = 0; k < MOST && link(w, hi.offset(d), axis); k++) hi = hi.offset(d);
        if (state(w, lo.offset(d, -1)).isAir() || state(w, hi.offset(d)).isAir()) return null;
        Line l = new Line(lo.toImmutable(), hi.toImmutable(), axis);
        return l.length() >= 4 ? l : null;
    }

    // ---- everyone's: the bend in it ----

    private static final class Bend {
        final Line l;
        final Map<BlockPos, BlockState> was = new HashMap<>();
        int by = -1, free;
        /** Where it was last held, and how far from straight it was. */
        double held;
        Vec3d pull = Vec3d.ZERO;
        boolean back;
        /** Walked on, not hung from; how far it's down under the feet, this tick and last. */
        boolean trod;
        double dip, dipWas;

        Bend(World w, Line l) {
            this.l = l;
            for (BlockPos p : BlockPos.iterate(l.a, l.b)) was.put(p.toImmutable(), state(w, p));
        }

        /** Just over it. */
        boolean above(Vec3d feet) {
            double x = l.along(feet), up = feet.y - l.a.getY() - 0.5;
            return x > -0.3 && x < l.length() + 0.3 && up > 0 && up < 1.4 && Math.abs(l.axis == Direction.Axis.X ? feet.z - l.a.getZ() - 0.5 : feet.x - l.a.getX() - 0.5) < 0.5;
        }

        void hide(World w) {
            was.forEach((p, s) -> {
                HIDDEN.put(p, s);
                if (w.getBlockState(p).getBlock() instanceof ChainBlock) w.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            });
        }

        void restore(World w) {
            back = true;
            was.forEach((p, s) -> {
                HIDDEN.remove(p);
                if (w.getBlockState(p).isAir()) w.setBlockState(p, s, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            });
        }

        /** How far off straight it is, this far along. */
        Vec3d off(double x, float td, World w) {
            double len = l.length();
            if (by >= 0 && w.getEntityById(by) instanceof PlayerEntity p) {
                // Straight from each end to the hands, as they're drawn this frame.
                if (trod) tread(p, td);
                else take(p.getLerpedPos(td));
                return pull.multiply(x < held ? x / Math.max(0.05, held) : (len - x) / Math.max(0.05, len - held));
            }
            // Loose: the bend it had, ringing (each part of it at its own pitch, the finer ones gone first).
            double t = (free + td) / 20.0, sum = 0, f = MathHelper.clamp(held / len, 0.04, 0.96);
            for (int n = 1; n <= 6; n++) {
                double b = 2 * Math.sin(n * Math.PI * f) / (n * n * Math.PI * Math.PI * f * (1 - f));
                sum += b * Math.sin(n * Math.PI * x / len) * Math.cos(n * 22 * t) * Math.exp(-(2.6 + n * 1.3) * t);
            }
            return pull.multiply(sum);
        }

        /** Under someone's feet: down with them at once, back up after them in its own time (they come up off it in a stride). */
        double under(PlayerEntity p, double y, double loose) {
            BlockPos u = Rigging.under(p);
            return u == null ? loose : MathHelper.clamp(Math.max(Rigging.top(p.getWorld(), u) - y, loose), 0, 0.7);
        }

        void tread(PlayerEntity p, float td) {
            Vec3d at = p.getLerpedPos(td);
            held = MathHelper.clamp(l.along(at), 0.05, l.length() - 0.05);
            pull = new Vec3d(0, -under(p, at.y, MathHelper.lerp(td, dipWas, dip)), 0);
        }

        void take(Vec3d feet) {
            held = MathHelper.clamp(l.along(feet), 0.05, l.length() - 0.05);
            pull = hands(l, feet).subtract(l.start().add(l.unit().multiply(l.along(feet))));
        }

        void draw(MatrixStack ms, VertexConsumerProvider vc, Vec3d cam, float td, World w) {
            var blocks = MinecraftClient.getInstance().getBlockRenderManager();
            Vec3d a = l.start(), u = l.unit();
            org.joml.Vector3f along = new org.joml.Vector3f((float) u.x, 0, (float) u.z);
            Vec3d from = a.add(off(0, td, w));
            int i = 0;
            for (BlockPos p : BlockPos.iterate(l.a, l.b)) {
                Vec3d to = a.add(u.multiply(++i)).add(off(i, td, w)), e = to.subtract(from), mid = from.lerp(to, 0.5);
                double len = e.length();
                ms.push();
                ms.translate(mid.x - cam.x, mid.y - cam.y, mid.z - cam.z);
                ms.multiply(new org.joml.Quaternionf().rotationTo(along, new org.joml.Vector3f((float) (e.x / len), (float) (e.y / len), (float) (e.z / len))));
                ms.scale(l.axis == Direction.Axis.X ? (float) len * 1.01f : 1, 1, l.axis == Direction.Axis.Z ? (float) len * 1.01f : 1);
                ms.translate(-0.5, -0.5, -0.5);
                blocks.renderBlockAsEntity(was.get(p), ms, vc, WorldRenderer.getLightmapCoordinates(w, BlockPos.ofFloored(mid)), OverlayTexture.DEFAULT_UV);
                ms.pop();
                from = to;
            }
        }
    }

    /** Where the hands of a body hanging from it with its feet there are: on it, or as far down as it's given. */
    static Vec3d hands(Line l, Vec3d feet) {
        Vec3d on = l.start().add(l.unit().multiply(l.along(feet))), d = feet.subtract(on);
        double r = d.length();
        return r <= REACH ? on : on.add(d.multiply((r - REACH) / r));
    }

    /** Hanging from the line b is part of: it bends to them from now on (true if it's one that gives). */
    static boolean hold(PlayerEntity p, BlockPos b, boolean feet) {
        World w = p.getWorld();
        Line l = at(w, b);
        if (l == null) return false;
        Bend n = BENDS.get(l.a);
        if (n == null || n.back) {
            n = new Bend(w, l);
            BENDS.put(l.a, n);
        }
        n.hide(w);
        if (n.by != p.getId() || n.trod != feet) n.dip = n.dipWas = 0;
        n.by = p.getId();
        n.trod = feet;
        n.free = 0;
        return true;
    }

    /** The line someone's on: hanging from it, or walking it. Null: neither. */
    private static BlockPos on(PlayerEntity p) {
        return switch (Rigging.of(p)) {
            case HANG -> Rigging.lineOf(p);
            case ROPE -> Rigging.under(p);
            default -> null;
        };
    }

    /** How far the chain someone's walking is down under them, as it's drawn now. */
    static double dip(PlayerEntity p, float td) {
        for (Bend n : BENDS.values()) if (n.trod && n.by == p.getId()) return n.under(p, p.getLerpedPos(td).y, MathHelper.lerp(td, n.dipWas, n.dip));
        return 0;
    }

    static void tick(MinecraftClient mc) {
        if (mc.world != in) {
            BENDS.clear();
            HIDDEN.clear();
            in = mc.world;
        }
        if (mc.world == null) return;
        for (PlayerEntity p : mc.world.getPlayers()) {
            BlockPos b = on(p);
            if (b != null) hold(p, b, Rigging.of(p) == Rigging.Mode.ROPE);
        }
        for (Iterator<Bend> i = BENDS.values().iterator(); i.hasNext(); ) {
            Bend n = i.next();
            if (n.by >= 0) {
                if (mc.world.getEntityById(n.by) instanceof PlayerEntity p) {
                    BlockPos b = on(p);
                    Line l = b == null ? null : at(mc.world, b);
                    if (l != null && l.a.equals(n.l.a)) {
                        if (n.trod) {
                            n.dipWas = n.dip;
                            n.dip = n.under(p, p.getY(), Math.max(0, n.dip - 0.07));
                            n.tread(p, 1);
                        } else n.take(p.getPos());
                        continue;
                    }
                }
                n.by = -1;
                n.free = 0;
                continue;
            }
            n.free++;
            // (Going up onto it: straight back under the feet.)
            boolean near = mc.player != null && Rigging.active() && Rigging.mode() != Rigging.Mode.HANG && Rigging.mode() != Rigging.Mode.SWING && Rigging.mode() != Rigging.Mode.ROPE;
            // (Coming down on top of it with nothing held: it's there to land on.)
            boolean onto = mc.player != null && !Rigging.active() && mc.player.getVelocity().y <= 0 && n.above(mc.player.getPos());
            if (!n.back && (n.free > 28 || (near || onto) && n.free > 3)) {
                n.restore(mc.world);
                n.free = 100;
            }
            if (n.back && n.free > 103) i.remove(); // (drawn a moment longer, until the blocks are)
        }
    }

    static void render(MatrixStack ms, VertexConsumerProvider vc, Vec3d cam, float td) {
        World w = MinecraftClient.getInstance().world;
        if (w == null) return;
        for (Bend n : BENDS.values()) n.draw(ms, vc, cam, td, w);
    }
}
