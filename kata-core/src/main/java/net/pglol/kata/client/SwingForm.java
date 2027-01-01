package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * The body from the reach for a chain, through the catch and the swing, off it, through the air and on to the next: one motion, never a row of
 * poses. Every bone has weight: it's drawn after where it ought to be and keeps its speed when that changes (so nothing's ever cut to), the
 * hips first, the chest after them, then the thighs, the shins last, which is what makes the legs whip through. One hand takes the chain
 * and the other comes up after it; the last hand to have it is the last to leave it.
 */
final class SwingForm {
    private SwingForm() {}

    private static final Bone[] BONES = {Bone.ROOT, Bone.CHEST, Bone.RIGHT_LEG, Bone.LEFT_LEG, Bone.RIGHT_SHIN, Bone.LEFT_SHIN, Bone.RIGHT_ARM, Bone.LEFT_ARM, Bone.RIGHT_FOREARM, Bone.LEFT_FOREARM};
    private static final int ROOT = 0, CHEST = 1, LEG = 2, SHIN = 4, ARM = 6, FORE = 8;
    /** How fast each goes to where it ought to be (a second): less, and it trails further behind. */
    private static final float[] QUICK = {13, 12, 11, 9.5f, 9, 7.5f, 11, 9.5f, 11, 10};

    private static final class S {
        /** Where each bone is and how fast it's turning (degrees; the body's own turn is the world's). */
        final float[][] a = new float[BONES.length][3], v = new float[BONES.length][3];
        long last;
        /** How much of the body it has; how much the eyes go with it. */
        float w, wv, eyes;
        /** Which shoulder it's hung from (-1..1, right to left: eased over as they change hands), and how much it hangs from it. */
        float from, hang;
        boolean on, flight;
        /** Since it was caught, or let go of (s). */
        float since;
        /** Which hand leads (0 right, 1 left): the other one every time. */
        int lead = 1;
        final float[] hold = new float[2];
        final Vec3d[] held = new Vec3d[2];
        double th, sw;
        boolean fresh = true;
    }

    private static final Map<Integer, S> ALL = new HashMap<>();

    private static float ease(double x) {
        float k = (float) MathHelper.clamp(x, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** Critically damped: there without a wobble, and without ever stopping dead. */
    private static void spring(float[] a, float[] v, int i, float to, float q, float dt) {
        float x = a[i] - to, e = (float) Math.exp(-q * dt), c = v[i] + q * x;
        a[i] = to + (x + c * dt) * e;
        v[i] = (v[i] - c * q * dt) * e;
    }

    /** The body as it's shown, or null if it isn't this that shows it (for another hold to carry on from). */
    static boolean has(int id) {
        S s = ALL.get(id);
        return s != null && s.w > 0.3f;
    }

    static void forget(int id) {
        ALL.remove(id);
    }

    private static boolean busy(PlayerEntity p) {
        return p.isOnGround() || p.isTouchingWater() || p.hasVehicle() || p.getAbilities().flying || p.isDead() || Ragdoll.of(p) != null || Parkour.view(p).mode() != Parkour.Mode.NONE;
    }

    /** The ground (or a roof) about to be under them: the landing's own then. */
    private static boolean landing(PlayerEntity p, double vy) {
        if (vy > -0.05) return false;
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (double d = 0.2; d < Math.min(6, -vy * 7); d += 0.9) {
            m.set(p.getX(), p.getY() - d, p.getZ());
            if (!p.getWorld().getBlockState(m).getCollisionShape(p.getWorld(), m).isEmpty()) return true;
        }
        return false;
    }

    /** True while the body's its own to show (nothing else is to be put on top of it). */
    static boolean pose(PlayerEntity p, float td, Pose out) {
        int id = p.getId();
        Vec3d top = Rigging.of(p) == Rigging.Mode.SWING ? Swing.pivotOf(p) : null;
        Reach.Goal goal = top == null ? Reach.of(p) : null;
        S s = ALL.get(id);
        boolean reaching = goal != null && goal.ticks() < 16;
        if (s == null) {
            if (top == null && !reaching) return false;
            if (ALL.size() > 128) ALL.clear();
            ALL.put(id, s = new S());
        }
        long now = Clock.now();
        float dt = s.last == 0 ? 0 : (now - s.last) / 1e9f;
        if (dt < 0 || dt > 0.3f) s.fresh = true; // (not drawn for a while, or a replay gone back)
        dt = MathHelper.clamp(dt, 0, 0.1f);
        s.last = now;
        Vec3d pos = p.getLerpedPos(td);
        float bodyYaw = MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw), look = MathHelper.lerpAngleDegrees(td, p.prevHeadYaw, p.headYaw);
        double vy = p.getY() - p.prevY;

        boolean on = top != null;
        if (on != s.on) {
            s.on = on;
            s.since = 0;
            if (on) {
                s.flight = true;
            }
        }
        s.since += dt;
        boolean mine = on || (s.flight || reaching) && !busy(p) && (reaching || !landing(p, vy));
        if (!on && !mine) s.flight = false;

        // Taken up from however the body is, and given back the same way.
        if (s.fresh) {
            s.fresh = false;
            for (int i = 0; i < BONES.length; i++) {
                for (int k = 0; k < 3; k++) {
                    s.a[i][k] = out.get(BONES[i], k);
                    s.v[i][k] = 0;
                }
            }
            s.a[ROOT][1] += bodyYaw;
            s.w = on ? 1 : 0;
            s.wv = 0;
            s.hold[0] = s.hold[1] = 0;
        }
        float[] wa = {s.w}, wv = {s.wv};
        spring(wa, wv, 0, mine ? 1 : 0, mine ? 16 : 13, dt);
        s.w = MathHelper.clamp(wa[0], 0, 1);
        s.wv = wv[0];
        if (!mine && s.w < 0.02f) {
            ALL.remove(id);
            return false;
        }

        float[][] t = new float[BONES.length][3];
        t[ROOT][1] = look;
        int r = s.lead, l = 1 - s.lead;
        float sr = r == 0 ? 1 : -1, sl = -sr; // (which side each is of: out is away from the body)
        Vec3d facing = Vec3d.fromPolar(0, s.a[ROOT][1]), rope = null;
        if (on) {
            rope = top.subtract(pos).normalize();
            Vec3d d = pos.subtract(top);
            double th = Math.atan2(d.dotProduct(facing), Math.max(0.2, -d.y));
            if (s.since <= dt) {
                // (The next catch is led by the other hand; the speed it's caught with is there from the first of it.)
                Vec3d going = new Vec3d(p.getX() - p.prevX, 0, p.getZ() - p.prevZ);
                s.sw = going.dotProduct(facing) * 20 / Math.max(2, d.length());
            } else if (dt > 0) s.sw += ((th - s.th) / dt - s.sw) * (1 - Math.exp(-dt * 9));
            s.th = th;
            onIt(s, t, r, l, sr, sl);
        } else inAir(s, t, r, l, sr, sl, vy, goal, reaching);

        int steps = Math.max(1, (int) Math.ceil(dt / 0.012f));
        for (int n = 0; n < steps && dt > 0; n++)
            for (int i = 0; i < BONES.length; i++) {
                // (The one leading's a little quicker than the one after it, whichever side it is.)
                int q = i < LEG ? i : (i & ~1) + ((i & 1) == r ? 0 : 1);
                for (int k = 0; k < 3; k++) spring(s.a[i], s.v[i], k, s.a[i][k] + near(t[i][k] - s.a[i][k], i), QUICK[q], dt / steps);
            }

        // Put on the body: each bone as one turn.
        float turn = MathHelper.wrapDegrees(s.a[ROOT][1] - bodyYaw);
        Pose was = out.copy();
        for (int i = 0; i < BONES.length; i++) out.set(BONES[i], s.a[i][0], i == ROOT ? turn : s.a[i][1], s.a[i][2]);
        if (on) {
            // Along the chain from both hands, and a little behind it: what hangs from it comes after it.
            Vector3f up = Animator.toModel(pos.add(rope), pos, bodyYaw).sub(Animator.toModel(pos, pos, bodyYaw)).normalize();
            Quaternionf q = new Quaternionf().rotationTo(new Vector3f(0, -1, 0), up).mul(new Quaternionf().rotationY((float) Math.toRadians(turn)));
            float lean = -(float) Math.toDegrees(s.th);
            Pose hung = new Pose();
            Fluid.write(hung, Bone.ROOT, q, lean, turn, 0);
            // (Into it over the catch; after that it is the chain's.)
            float k = ease(s.since / 0.32f);
            Fluid.toward(out, Bone.ROOT, k, hung.get(Bone.ROOT, 0), hung.get(Bone.ROOT, 1), hung.get(Bone.ROOT, 2));
            for (int ax = 0; ax < 3; ax += 2) {
                float at = out.get(Bone.ROOT, ax);
                if (dt > 0) s.v[ROOT][ax] += (MathHelper.clamp(MathHelper.wrapDegrees(at - s.a[ROOT][ax]) / dt, -260, 260) - s.v[ROOT][ax]) * k * 0.5f;
                s.a[ROOT][ax] = at;
            }
        }
        if (s.w < 1) {
            for (int i = 0; i < BONES.length; i++) {
                float a = out.get(BONES[i], 0), b = out.get(BONES[i], 1), c = out.get(BONES[i], 2);
                out.set(BONES[i], was.get(BONES[i], 0), was.get(BONES[i], 1), was.get(BONES[i], 2));
                Fluid.toward(out, BONES[i], s.w, a, b, c);
            }
        }
        for (int a = 0; a < 3; a++) out.offset[a] *= 1 - s.w;
        // Hung from the shoulder of the hand that has it, and a little behind it: the arm's straight up beside the head, not through it.
        s.hang += ((on ? 1 : 0) - s.hang) * (1 - (float) Math.exp(-dt * (on ? 11 : 5)));
        s.from += (sr - s.from) * (1 - (float) Math.exp(-dt * 9));
        if (s.hang > 0.01f) {
            Vec3d by = Vec3d.fromPolar(0, s.a[ROOT][1] + 90).multiply(-0.34 * s.from).add(facing.multiply(-0.16)).multiply(s.hang * s.w * Animator.size);
            Vector3f m = Animator.toModel(pos.add(by), pos, bodyYaw).sub(Animator.toModel(pos, pos, bodyYaw));
            out.offset[0] += m.x;
            out.offset[1] += m.y;
            out.offset[2] += m.z;
        }

        hands(p, s, out, pos, bodyYaw, dt, rope, goal, reaching, r);

        // The eyes: with the body on it, on where they're going off it.
        s.eyes += ((on ? 1 : 0) - s.eyes) * (1 - (float) Math.exp(-dt * 7));
        if (s.eyes > 0.01f) {
            float lookP = MathHelper.lerp(td, p.prevPitch, p.getPitch()), lookY = MathHelper.wrapDegrees(look - bodyYaw);
            float hp = -6 - lookP, hy = MathHelper.wrapDegrees(out.get(Bone.ROOT, Pose.YAW) + out.get(Bone.CHEST, Pose.YAW) - lookY);
            out.set(Bone.HEAD, MathHelper.lerp(s.eyes, out.get(Bone.HEAD, 0), hp), MathHelper.lerp(s.eyes, out.get(Bone.HEAD, 1), hy), MathHelper.lerp(s.eyes, out.get(Bone.HEAD, 2), 0));
        }
        if (s.w > 0.5f) out.gait = false;
        if (s.w > 0.9f) Fluid.own(id);
        return true;
    }

    private static float loose(S s) {
        return s.since < 0.12f ? 0 : ease((s.sw - 0.5) / 0.35);
    }

    private static float near(float by, int bone) {
        return bone >= SHIN && bone < ARM || bone >= FORE ? by : MathHelper.wrapDegrees(by);
    }

    private static void set(float[] t, float pitch, float roll) {
        t[0] = pitch;
        t[1] = 0;
        t[2] = roll;
    }

    /** On it: given to as it's caught, trailed behind on the way down, thrown through at the bottom, out ahead at the top, and folded back under. */
    private static void onIt(S s, float[][] t, int r, int l, float sr, float sl) {
        float k = (float) MathHelper.clamp(s.sw * 1.15, -1, 1), fwd = Math.max(0, k), back = Math.max(0, -k), still = 1 - fwd - back;
        // How far through the forward swing it is: behind the chain's foot, under it, ahead of it.
        float u = ease((s.th + 0.36) / 0.8), b = ease((0.4 - s.th) / 0.85), arch = 4 * u * (1 - u);
        set(t[LEG + r], fwd * (40 - 128 * u * u) + back * (-46 + 78 * b) - 24 * still, 4 * sr);
        set(t[LEG + l], fwd * (52 - 106 * u) + back * (-26 + 46 * b) + 8 * still, 5 * sl);
        set(t[SHIN + r], fwd * (62 - 50 * u) + back * (38 + 52 * b) + 46 * still, 0);
        set(t[SHIN + l], fwd * (78 - 36 * u - 22 * arch) + back * (48 + 30 * b) + 22 * still, 0);
        // (Hung from the one shoulder: that side drawn up long, the other dropped.)
        set(t[CHEST], fwd * (14 - 30 * u) + back * (-6 + 24 * b) - 3 * still, -7 * sr);
        t[CHEST][1] = sr * (16 * fwd - 10 * back);
        // Taking the weight of it: a gather, and out of that into the swing.
        float c = s.since / 0.13f, give = c * (float) Math.exp(1 - c);
        t[LEG + r][0] -= 30 * give;
        t[LEG + l][0] -= 14 * give;
        t[SHIN + r][0] += 42 * give;
        t[SHIN + l][0] += 30 * give;
        t[CHEST][0] += 10 * give;
        set(t[ARM + r], -172, 6 * sr);
        t[FORE + r][0] = 8;
        // Going through fast the other hand's off it, trailing out behind; slow, and coming back, it's on.
        float loose = loose(s);
        set(t[ARM + l], MathHelper.lerp(loose, -165, 38 - 62 * u), sl * MathHelper.lerp(loose, 6, 34 + 14 * arch));
        t[FORE + l][0] = MathHelper.lerp(loose, 14, 24);
    }

    /** Off it: drawn out long as it goes, gathered up over the top, opened out again on the way down. */
    private static void inAir(S s, float[][] t, int r, int l, float sr, float sl, double vy, Reach.Goal goal, boolean reaching) {
        float off = s.flight ? 1 - ease((s.since - 0.12f) / 0.34f) : 0;
        float over = (1 - off) * (float) Math.exp(-Math.pow((vy + 0.02) / 0.24, 2)), down = (1 - off) * (1 - over) * ease((-vy + 0.05) / 0.4), up = Math.max(0, 1 - off - over - down);
        // (drawn out / going up / over the top / on the way down)
        set(t[ROOT], 2 * off + 8 * up + 12 * over + 16 * down, 0);
        set(t[CHEST], -20 * off - 8 * up + 14 * over - 10 * down, 0);
        t[CHEST][1] = sr * (-12 * off + 10 * over);
        set(t[LEG + r], 26 * off - 30 * up - 88 * over - 34 * down, 4 * sr);
        set(t[LEG + l], 8 * off + 16 * up - 30 * over + 26 * down, 4 * sl);
        set(t[SHIN + r], 18 * off + 50 * up + 98 * over + 42 * down, 0);
        set(t[SHIN + l], 34 * off + 40 * up + 84 * over + 48 * down, 0);
        // One arm after the chain it's left, the other thrown wide; both out for balance, and up as it drops.
        set(t[ARM + r], -150 * off - 70 * up - 22 * over - 64 * down, sr * (14 * off + 40 * up + 50 * over + 62 * down));
        set(t[ARM + l], 34 * off + 30 * up + 20 * over - 30 * down, sl * (42 * off + 44 * up + 58 * over + 70 * down));
        t[FORE + r][0] = 10 * off + 24 * up + 46 * over + 22 * down;
        t[FORE + l][0] = 16 * off + 22 * up + 38 * over + 26 * down;
        if (reaching) {
            // For the next: opened up towards it, a knee up, the other leg long behind.
            float k = ease(1.1f - goal.ticks() / 16f);
            int a = 1 - r, b = r; // (the other hand's turn)
            float sa = a == 0 ? 1 : -1;
            mix(t[CHEST], k, -6, 10 * -sa, 0);
            mix(t[ROOT], k, 10, t[ROOT][1], 0);
            mix(t[ARM + a], k, -158, 0, 8 * sa);
            mix(t[ARM + b], k * k, -128, 0, -16 * sa);
            mix(t[FORE + a], k, 10, 0, 0);
            mix(t[FORE + b], k, 28, 0, 0);
            mix(t[LEG + a], k, 18, 0, 3 * sa);
            mix(t[LEG + b], k, -48, 0, -3 * sa);
            mix(t[SHIN + a], k, 38, 0, 0);
            mix(t[SHIN + b], k, 70, 0, 0);
        }
    }

    private static void mix(float[] t, float k, float p, float y, float r) {
        t[0] += (p - t[0]) * k;
        t[1] += (y - t[1]) * k;
        t[2] += (r - t[2]) * k;
    }

    /** The hands: out to the chain, one on it and then the other, and off it the same way. */
    private static void hands(PlayerEntity p, S s, Pose out, Vec3d pos, float bodyYaw, float dt, Vec3d rope, Reach.Goal goal, boolean reaching, int r) {
        Vec3d side = Vec3d.fromPolar(0, s.a[ROOT][1] + 90);
        Vec3d[] at = new Vec3d[2];
        float[] want = new float[2], quick = {12, 12};
        // (The lead changes hands on the way to the next: it's the one that gets there first that takes it.)
        int first = s.on ? s.lead : 1 - s.lead;
        if (s.on && s.since <= dt && s.hold[1 - s.lead] > s.hold[s.lead]) {
            s.lead = 1 - s.lead;
            first = s.lead;
        }
        for (int i = 0; i < 2; i++) {
            float sg = i == 0 ? 1 : -1;
            boolean lead = i == first;
            if (rope != null) {
                // (As high as the arm goes, however tall they are; the chain's straight there.)
                at[i] = pos.add(rope.multiply((lead ? 2.02 : 1.86) * Animator.size)).add(side.multiply(0.04 * sg));
                want[i] = lead ? 1 : s.since > 0.1f ? 1 - loose(s) : s.hold[i];
                quick[i] = lead ? 26 : want[i] > s.hold[i] ? 12 : 9;
            } else if (reaching) {
                at[i] = goal.at().add(0, lead ? 0.12 : -0.16, 0).add(side.multiply(0.07 * sg));
                float k = ease(1.15f - goal.ticks() / 16f);
                want[i] = lead ? k : k * k * 0.8f;
                quick[i] = 14;
            } else {
                at[i] = s.held[i];
                quick[i] = i == s.lead ? 13 : 24; // (the one that had it first has it longest)
            }
            if (at[i] == null) continue;
            // (Where it's gone for slides as they fall by it: eased, and never through the air to somewhere new.)
            if (rope == null && reaching && s.held[i] != null && s.hold[i] > 0.05f && s.held[i].squaredDistanceTo(at[i]) < 16) at[i] = s.held[i].lerp(at[i], 1 - Math.exp(-dt * 16));
            s.held[i] = at[i];
            s.hold[i] += (want[i] - s.hold[i]) * (1 - (float) Math.exp(-dt * quick[i]));
            if (rope != null && s.hold[i] > 0.97f) s.hold[i] = 1;
            if (s.hold[i] < 0.01f) continue;
            Bone arm = i == 0 ? Bone.RIGHT_ARM : Bone.LEFT_ARM, fore = i == 0 ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM;
            float[] before = {out.get(arm, 0), out.get(arm, 1), out.get(arm, 2), out.get(fore, 0)};
            Matrix4f inv = Animator.armFrame(out).invert();
            Animator.reach(out, arm, fore, new Vector3f(-5 * sg, 2, 0), Animator.toModel(at[i], pos, bodyYaw), inv, 1, new Vector3f(-sg, 0.2f, 0.3f));
            float[] got = {out.get(arm, 0), out.get(arm, 1), out.get(arm, 2), out.get(fore, 0)};
            float h = ease(s.hold[i]);
            out.set(arm, before[0], before[1], before[2]);
            Fluid.toward(out, arm, h, got[0], got[1], got[2]);
            out.set(fore, MathHelper.lerp(h, before[3], got[3]), 0, 0);
            // (Off it, the arm goes on from just there.)
            if (rope != null && h > 0.95f) {
                int a = ARM + i, f = FORE + i;
                for (int k = 0; k < 3; k++) {
                    s.a[a][k] = out.get(arm, k);
                    s.v[a][k] = 0;
                }
                s.a[f][0] = out.get(fore, 0);
                s.v[f][0] = 0;
            }
        }
        if (rope != null) Rigging.pinned(p.getId(), s.hold[0] >= 1 ? at[0] : null, s.hold[1] >= 1 ? at[1] : null);
        else Rigging.pinned(p.getId(), null, null);
        // Well away from the last one: the other hand's turn to lead.
        if (!s.on && s.flight && !reaching && s.since > 0.5f && s.hold[0] < 0.02f && s.hold[1] < 0.02f) s.held[0] = s.held[1] = null;
    }
}
