package net.pglol.kata.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChainBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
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
import net.pglol.kata.KataNet;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Swinging on a chain that hangs free (made fast at the top, nothing at the bottom): caught at a run it takes
 * all your speed and you go through on it like a pendulum. The way you hold pumps it higher; jump lets go with
 * all of it, onto the next one if there's one ahead; look up and hold forward to climb it, crouch to slide down.
 *
 * The chain goes with you: while someone swings on it the blocks aren't drawn, and the links are, hung from the
 * top through their hands with the end trailing. Let go of, it swings on by itself and comes to rest.
 */
final class Swing {
    private Swing() {}

    /** A chain hanging free: its lowest and highest blocks. */
    record Chain(BlockPos low, BlockPos high) {
        Vec3d pivot() {
            return new Vec3d(high.getX() + 0.5, high.getY() + 1, high.getZ() + 0.5);
        }

        double length() {
            return high.getY() + 1 - low.getY();
        }
    }

    /** The hands above the feet, along the chain. */
    static final double REACH = 1.92;
    private static final double G = 0.085, PUMP = 0.031;
    /** The most a swing keeps (blocks a tick): anything over it is soaked up by the arms and the chain in a moment. */
    private static final double LEAST = 0.55, MOST = 0.86;

    /** The longer it is the faster it goes: what takes it out to about sixty-five degrees, and never wilder than can be followed. */
    private static double easy(double r) {
        return MathHelper.clamp(Math.sqrt(1.15 * G * r), LEAST, MOST);
    }

    private static boolean link(World w, BlockPos b) {
        BlockState s = w.getBlockState(b);
        return s.getBlock() instanceof ChainBlock && s.get(Properties.AXIS) == Direction.Axis.Y;
    }

    /** The free-hanging chain b is part of, or null (a post, a chain made fast at both ends, too short to swing on). */
    static Chain at(World w, BlockPos b) {
        if (!link(w, b)) return null;
        BlockPos hi = b, lo = b;
        while (hi.getY() - b.getY() < 48 && link(w, hi.up())) hi = hi.up();
        while (b.getY() - lo.getY() < 48 && link(w, lo.down())) lo = lo.down();
        if (w.getBlockState(hi.up()).isAir() || !w.getBlockState(lo.down()).getCollisionShape(w, lo.down()).isEmpty()) return null;
        return hi.getY() - lo.getY() >= 3 ? new Chain(lo.toImmutable(), hi.toImmutable()) : null;
    }

    // ---- you, on it ----

    static Chain on;
    /** From the top of it to the feet, and how fast they go (blocks a tick). */
    private static Vec3d d = Vec3d.ZERO, v = Vec3d.ZERO;
    private static int beat;

    static Vec3d velocity() {
        return v;
    }

    /** Taken hold of with this speed: false if there's no swinging from here (too near the top of it). */
    static boolean take(ClientPlayerEntity p, Chain c, Vec3d vel) {
        Vec3d from = p.getPos().subtract(c.pivot());
        double r = from.length();
        if (from.y > -REACH - 0.7 || c.length() < 2.4 || r - REACH > c.length() + 0.6) return false;
        on = c;
        d = from;
        // All the speed it came with goes on along the swing (a fall as well: down and through).
        Vec3d n = d.multiply(1 / r);
        Vec3d flat = new Vec3d(vel.x, 0, vel.z);
        double sp = Math.min(0.9, flat.length() * 1.05 + Math.max(0, -vel.y) * 0.4);
        Vec3d t = flat.lengthSquared() < 1e-4 ? Vec3d.ZERO : flat.subtract(n.multiply(flat.dotProduct(n)));
        v = t.lengthSquared() < 1e-6 ? Vec3d.ZERO : t.normalize().multiply(sp);
        // (What it was falling away from the top with isn't stopped dead: the hands run down it a little.)
        give = MathHelper.clamp(vel.dotProduct(n), 0, 0.42);
        beat = 0;
        hold(p, c, r - REACH);
        tell(p);
        return true;
    }

    private static void tell(ClientPlayerEntity p) {
        if (ClientPlayNetworking.canSend(KataNet.Swing.ID)) ClientPlayNetworking.send(new KataNet.Swing(on.high, (float) (d.length() - REACH)));
    }

    /** How fast the hands are still running down it from the catch. */
    private static double give;

    enum Then { ON, CLIMB, LET_GO, DOWN }

    /** A tick of it: where the feet go. wish: the way the keys push; up: climbing it's wanted; down: sliding. */
    static Then step(ClientPlayerEntity p, Vec3d wish, boolean up, boolean down, java.util.function.Predicate<Vec3d> clear) {
        double r = d.length();
        Vec3d n = d.multiply(1 / r);
        double out = Math.acos(MathHelper.clamp(-n.y, -1, 1));
        if (up) {
            // Gathering it in, then up it.
            v = v.multiply(0.86);
            if (out < 0.16 && v.length() < 0.12) return Then.CLIMB;
        }
        if (give > 0.01) {
            double low = Math.max(r, REACH + on.length() - 0.5);
            r = Math.min(low, r + give);
            give *= 0.6;
        }
        if (down) {
            r += 0.16;
            if (r - REACH > on.length() - 0.1) return Then.LET_GO;
        }
        // (Caught right up at the top of it: the hands slip down to where there's enough of it to swing on.)
        else if (!up && r - REACH < 2) r += 0.09;
        v = v.add(0, -G, 0);
        if (!up && wish.lengthSquared() > 0.04) {
            // The legs drive it on the way you want: with the swing, not against it.
            Vec3d w = wish.subtract(n.multiply(wish.dotProduct(n)));
            if (w.lengthSquared() > 1e-4) {
                w = w.normalize();
                double with = v.dotProduct(w);
                if (with > -0.03) v = v.add(w.multiply(PUMP * (out > 0.95 ? 0.15 : 1)));
                // (And what's left of going any other way is steered out of it: it comes round to where you look.)
                if (with > 0) v = v.subtract(v.subtract(w.multiply(v.dotProduct(w))).multiply(0.12));
                // Across the way you're going it only bends the swing round to it.
                Vec3d side = v.subtract(w.multiply(with));
                v = v.subtract(side.subtract(n.multiply(side.dotProduct(n))).multiply(0.05));
            }
        }
        v = v.subtract(n.multiply(v.dotProduct(n)));
        double pace = v.length();
        double easy = easy(r);
        if (pace > easy) v = v.multiply((pace - (pace - easy) * 0.15) / pace);
        v = v.multiply(wish.lengthSquared() > 0.04 ? 0.993 : 0.97);
        if (out > 1.08) v = v.multiply(0.88);
        Vec3d to = d.add(v).normalize().multiply(r);
        Vec3d feet = on.pivot().add(to);
        if (!clear.test(feet)) {
            // Ground under it: off at a run. Anything else: thrown back off it.
            if (clear.test(feet.add(0, 0.7, 0)) && Math.hypot(v.x, v.z) > 0.12 || p.isOnGround()) return Then.DOWN;
            v = v.multiply(-0.35);
            to = d.normalize().multiply(d.length());
        }
        Vec3d was = d;
        d = to;
        // The speed along the arc where it is now (the pull of the chain turns it, it doesn't take any away).
        Vec3d nn = d.normalize();
        double sp = v.length();
        Vec3d tv = v.subtract(nn.multiply(v.dotProduct(nn)));
        v = tv.lengthSquared() < 1e-8 ? Vec3d.ZERO : tv.normalize().multiply(sp);
        p.setPosition(on.pivot().add(d));
        hold(p, on, d.length() - REACH);
        if (++beat % 10 == 0) tell(p);
        // The creak of it at each end, the air past you at the bottom.
        if (was.y < d.y != lastRising) {
            lastRising = was.y < d.y;
            if (!lastRising && out > 0.3) p.getWorld().playSound(on.pivot().x, on.pivot().y, on.pivot().z, net.minecraft.sound.SoundEvents.BLOCK_CHAIN_STEP, net.minecraft.sound.SoundCategory.PLAYERS, 0.7f, 0.6f, false);
            else if (sp > 0.45) p.getWorld().playSound(p.getX(), p.getY() + 1, p.getZ(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, net.minecraft.sound.SoundCategory.PLAYERS, 0.22f, 0.7f, false);
        }
        return Then.ON;
    }

    private static boolean lastRising;

    /** Off it: its speed (blocks a tick) as it was. The chain swings on by itself (or, now: is put straight back). */
    static Vec3d letGo(PlayerEntity p, boolean now) {
        Vec3d was = v;
        Rope r = on == null ? null : ROPES.get(on.high);
        if (r != null) {
            r.by = -1;
            if (now) r.restore(p.getWorld());
        }
        on = null;
        v = Vec3d.ZERO;
        return was;
    }

    /** Where the speed goes at a jump off it: thrown a little further than it was going, and up. */
    static Vec3d thrown() {
        double hs = Math.hypot(v.x, v.z);
        double k = Math.min(1.75, Math.max(0.94, hs * 1.08) / Math.max(0.01, hs)); // (never further than a roof you could see to land on)
        return new Vec3d(v.x * k, MathHelper.clamp(v.y * 0.75 + 0.3 + hs * 0.14, 0.32, 0.64), v.z * k);
    }

    /** Let go of without throwing yourself: what it was going, and never much. */
    static Vec3d eased() {
        double k = Math.min(1, 0.42 / Math.max(0.01, Math.hypot(v.x, v.z)));
        return new Vec3d(v.x * k, MathHelper.clamp(v.y * 0.6 + 0.16, 0.16, 0.4), v.z * k);
    }

    /**
     * The next one to go for (its speed to leave with), or null: a chain hanging ahead, or strung across
     * the way dir goes, that the speed there is (hs) will reach. mine: the one held now.
     */
    static Vec3d next(ClientPlayerEntity p, Vec3d dir, double hs, BlockPos mine) {
        World w = p.getWorld();
        double hands = p.getY() + REACH;
        BlockPos.Mutable m = new BlockPos.Mutable();
        Vec3d best = null;
        double score = 99;
        for (int dx = -14; dx <= 14; dx++)
            for (int dz = -14; dz <= 14; dz++) {
                double hx = MathHelper.floor(p.getX()) + dx + 0.5 - p.getX(), hz = MathHelper.floor(p.getZ()) + dz + 0.5 - p.getZ(), far = Math.hypot(hx, hz);
                if (far < 2.2 || far > 14.5) continue;
                double along = (hx * dir.x + hz * dir.z) / far;
                if (along < 0.78) continue;
                for (int dy = 6; dy >= -6; dy--) {
                    m.set(MathHelper.floor(p.getX()) + dx, MathHelper.floor(hands) + dy, MathHelper.floor(p.getZ()) + dz);
                    BlockState s0 = Span.state(w, m);
                    if (s0.getBlock() instanceof ChainBlock && s0.get(Properties.AXIS) != Direction.Axis.Y) {
                        // One strung across the way: the hands to it where the way there meets it.
                        Direction.Axis a = s0.get(Properties.AXIS);
                        if (Math.abs(a == Direction.Axis.X ? dir.z : dir.x) < 0.5) continue;
                        if (mine != null && m.getY() == mine.getY() && (a == Direction.Axis.X ? m.getZ() == mine.getZ() : m.getX() == mine.getX())) continue;
                        double to = m.getY() + 0.35, s = (1 - along) * 12 + far * 0.2 + Math.abs(to - hands) * 0.1;
                        Vec3d go = s >= score ? null : arc(far, to - hands, hs * 1.75 + 0.34);
                        if (go != null) {
                            score = s;
                            best = new Vec3d(hx / far * go.x, go.y, hz / far * go.x);
                        }
                        continue;
                    }
                    if (!link(w, m)) continue;
                    Chain c = at(w, m.toImmutable());
                    if (c == null || on != null && c.high.equals(on.high)) break;
                    // The hands to it a little under where they are now, on the part that's there to hold.
                    double grab = MathHelper.clamp(hands - 0.4, c.low.getY() + 1.0, c.high.getY() - 2.2);
                    double s = (1 - along) * 12 + far * 0.2;
                    if (s >= score) break;
                    Vec3d go = arc(far, grab - hands, hs * 1.75 + 0.34);
                    if (go == null) break;
                    score = s;
                    best = new Vec3d(hx / far * go.x, go.y, hz / far * go.x);
                    break;
                }
            }
        return best;
    }

    /** The flattest throw that goes far across and up by 'up' (across, up), no faster across than most. */
    private static Vec3d arc(double far, double up, double most) {
        // (Thrown, the air hardly slows you, and coming down pulls harder than going up.)
        for (int t = 6; t <= 26; t++) {
            double across = far * 0.007 / (1 - Math.pow(0.993, t));
            if (across > Math.min(1.2, most)) continue;
            for (double vy = 0.1; vy <= 0.86; vy += 0.02) {
                double y = 0, u = vy;
                for (int k = 0; k < t; k++) {
                    y += u;
                    u -= u > 0 ? 0.078 : 0.098;
                }
                if (y >= up) return new Vec3d(across, vy, 0);
            }
            return null;
        }
        return null;
    }

    // ---- everyone's: the chain itself ----

    private static final double SEG = 0.5;

    private static boolean loaded(BlockState s) {
        return s.getBlock() instanceof net.pglol.kata.api.OnLine;
    }

    /** One chain being swung on (or still swinging after): its links, a point every half block. */
    private static final class Rope {
        final Chain c;
        /** What hangs on the end of it (a punching bag), part of it: the lowest block of it then. */
        final boolean load;
        final BlockPos low;
        final BlockState[] was;
        final Vec3d[] x, px, shown;
        int by, free, heard;
        double held;
        boolean back;

        Rope(World w, Chain c) {
            this.c = c;
            load = loaded(w.getBlockState(c.low.down()));
            low = load ? c.low.down() : c.low;
            int n = (int) Math.round(c.length()) + (load ? 1 : 0);
            was = new BlockState[n];
            for (int i = 0; i < n; i++) was[i] = w.getBlockState(low.up(i));
            x = new Vec3d[(int) Math.round(n / SEG) + 1];
            px = new Vec3d[x.length];
            shown = new Vec3d[x.length];
            for (int i = 0; i < x.length; i++) x[i] = px[i] = shown[i] = c.pivot().add(0, -i * SEG, 0);
        }

        void hide(World w) {
            for (int i = 0; i < was.length; i++)
                if (link(w, low.up(i)) || load && i == 0 && loaded(w.getBlockState(low))) w.setBlockState(low.up(i), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }

        void restore(World w) {
            if (back) return;
            back = true;
            free = 0;
            for (int i = 0; i < was.length; i++)
                if (w.getBlockState(low.up(i)).isAir()) w.setBlockState(low.up(i), was[i], Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }

        void tick(World w) {
            System.arraycopy(x, 0, shown, 0, x.length);
            if (back) {
                free++;
                return;
            }
            hide(w);
            PlayerEntity p = by < 0 ? null : (PlayerEntity) (w.getEntityById(by) instanceof PlayerEntity q ? q : null);
            MinecraftClient mc = MinecraftClient.getInstance();
            if (by >= 0 && p != mc.player && ++heard > 30) by = -1;
            if (p == null) by = -1;
            if (by < 0) free++;
            else free = 0;
            // Loose, it loses its swing over a couple of seconds and hangs straight again.
            double keep = by >= 0 ? 0.97 : free > 40 ? 0.86 : 0.975;
            for (int i = 1; i < x.length; i++) {
                Vec3d vel = x[i].subtract(px[i]).multiply(load && i >= x.length - 3 ? keep * 0.9 : keep); // (a weight on the end doesn't whip about)
                if (vel.length() > 1.2) vel = vel.normalize().multiply(1.2);
                px[i] = x[i];
                x[i] = x[i].add(vel).add(0, -0.08, 0);
                if (free > 40) x[i] = x[i].lerp(c.pivot().add(0, -i * SEG, 0), Math.min(1, (free - 40) / 26.0 * 0.4));
            }
            Vec3d hand = p == null ? null : hands(p.getPos(), c.pivot());
            int h = (int) MathHelper.clamp(Math.round(held / SEG), 1, x.length - 1);
            for (int k = 0; k < 16; k++) {
                x[0] = c.pivot();
                for (int i = 1; i < x.length; i++) {
                    Vec3d e = x[i].subtract(x[i - 1]);
                    double l = e.length();
                    if (l < 1e-6) continue;
                    Vec3d fix = e.multiply((l - SEG) / l * (i == 1 ? 1 : 0.5));
                    x[i] = x[i].subtract(fix);
                    if (i > 1) x[i - 1] = x[i - 1].add(fix);
                }
                if (hand != null) taut(h, c.pivot(), hand);
            }
            if (free > 66) restore(w);
        }

        /** Straight from the top to the hands. */
        void taut(int h, Vec3d top, Vec3d hand) {
            for (int i = 0; i <= h; i++) x[i] = top.lerp(hand, i / (double) h);
        }

        void draw(MatrixStack ms, VertexConsumerProvider vc, Vec3d cam, float td, World w) {
            Vec3d[] at = new Vec3d[x.length];
            for (int i = 0; i < x.length; i++) at[i] = shown[i].lerp(x[i], td);
            if (by >= 0 && w.getEntityById(by) instanceof PlayerEntity p) {
                // Through the hands as they're drawn this frame.
                Vec3d hand = hands(p.getLerpedPos(td), c.pivot());
                int h = (int) MathHelper.clamp(Math.round(held / SEG), 1, x.length - 1);
                Vec3d off = hand.subtract(at[h]);
                for (int i = 0; i < at.length; i++) at[i] = i <= h ? c.pivot().lerp(hand, i / (double) h) : at[i].add(off.multiply(Math.max(0, 1 - (i - h) / 4.0)));
            }
            var blocks = MinecraftClient.getInstance().getBlockRenderManager();
            BlockState one = was[was.length - 1], link = one.getBlock() instanceof net.pglol.kata.api.Hanging h ? h.still(one) : one;
            int per = (int) Math.round(1 / SEG);
            for (int i = 0; i + per < at.length; i += per) {
                // (Two halves to a block of it: each bent its own way would break the links; the pair goes as one.)
                Vec3d a = at[i], b = at[i + per], e = b.subtract(a);
                if (load && i + per == at.length - 1 && i >= per) { // (too heavy to fold up on the end: it hangs on mostly the way the chain goes)
                    e = e.multiply(0.4).add(a.subtract(at[i - per]).multiply(0.6));
                    e = e.lengthSquared() < 1e-4 ? new Vec3d(0, -1, 0) : e.normalize();
                    b = a.add(e);
                }
                double l = e.length();
                if (l < 1e-4) continue;
                Vec3d mid = a.lerp(b, 0.5);
                ms.push();
                ms.translate(mid.x - cam.x, mid.y - cam.y, mid.z - cam.z);
                org.joml.Vector3f dn = new org.joml.Vector3f((float) (e.x / l), (float) (e.y / l), (float) (e.z / l));
                ms.multiply(new org.joml.Quaternionf().rotationTo(new org.joml.Vector3f(0, -1, 0), dn));
                if (load && i + per == at.length - 1) { // what's on the end: as it is, made fast to the last link
                    ms.translate(-0.5, (l - 1) / 2 - 0.5, -0.5);
                    blocks.getModelRenderer().render(ms.peek(), vc.getBuffer(net.minecraft.client.render.RenderLayer.getCutout()), was[0], blocks.getModel(was[0]), 1, 1, 1, WorldRenderer.getLightmapCoordinates(w, BlockPos.ofFloored(mid)), OverlayTexture.DEFAULT_UV);
                    ms.pop();
                    continue;
                }
                ms.scale(1, (float) l * 1.01f, 1);
                ms.translate(-0.5, -0.5, -0.5);
                // (What's on the end of it, a hook, stays on the end of it.)
                blocks.renderBlockAsEntity(i + per >= at.length - 1 && !load ? was[0].getBlock() instanceof net.pglol.kata.api.Hanging e0 ? e0.still(was[0]) : was[0] : link, ms, vc, WorldRenderer.getLightmapCoordinates(w, BlockPos.ofFloored(mid)), OverlayTexture.DEFAULT_UV);
                ms.pop();
            }
        }
    }

    private static final Map<BlockPos, Rope> ROPES = new HashMap<>();
    private static World in;

    /** Where the hands of a body with its feet there hold it. */
    static Vec3d hands(Vec3d feet, Vec3d pivot) {
        Vec3d up = pivot.subtract(feet);
        return feet.add(up.normalize().multiply(REACH));
    }

    private static void hold(PlayerEntity p, Chain c, double held) {
        Rope r = ROPES.get(c.high);
        if (r == null || r.back) {
            r = new Rope(p.getWorld(), c);
            r.hide(p.getWorld());
            ROPES.put(c.high, r);
        }
        r.by = p.getId();
        r.held = held;
        r.free = r.heard = 0;
    }

    /** Someone else on one (again every half second while they are). */
    static void heard(KataNet.SwingOf s) {
        World w = MinecraftClient.getInstance().world;
        if (w == null || !(w.getEntityById(s.entity()) instanceof PlayerEntity p)) return;
        Rope r = ROPES.get(s.top());
        Chain c = r != null && !r.back ? r.c : at(w, s.top());
        if (c != null) hold(p, c, s.held());
    }

    /** The top of the one they're on, or null. */
    static Vec3d pivotOf(PlayerEntity p) {
        for (Rope r : ROPES.values()) if (r.by == p.getId()) return r.c.pivot();
        return null;
    }

    static void tick(MinecraftClient mc) {
        if (mc.world != in) {
            ROPES.clear();
            in = mc.world;
        }
        if (mc.world == null) return;
        if (on != null && Rigging.mode() != Rigging.Mode.SWING && mc.player != null) letGo(mc.player, false);
        for (Iterator<Rope> i = ROPES.values().iterator(); i.hasNext(); ) {
            Rope r = i.next();
            if (r.by >= 0 && mc.world.getEntityById(r.by) instanceof PlayerEntity p && p != mc.player && Rigging.of(p) != Rigging.Mode.SWING && r.heard > 4) r.by = -1;
            r.tick(mc.world);
            if (r.back && r.free > 3) i.remove(); // (drawn a moment longer, until the blocks are)
        }
    }

    static void render(MatrixStack ms, VertexConsumerProvider vc, Vec3d cam, float td) {
        World w = MinecraftClient.getInstance().world;
        if (w == null) return;
        for (Rope r : ROPES.values()) r.draw(ms, vc, cam, td, w);
    }
}
