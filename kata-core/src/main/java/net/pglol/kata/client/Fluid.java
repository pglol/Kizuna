package net.pglol.kata.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Keeping every body's motion fluid, whatever drives it (springs, strikes, reaching, authored shapes).
 *
 * The rules every animation layer keeps to:
 *  - A bone's three angles are one rotation. Blending a bone towards a shape is done as a rotation
 *    ({@link #toward}), never angle by angle: the same rotation can be written two ways, and blending
 *    the numbers between two ways swings the limb through its other side.
 *  - Solvers (the arm and leg IK) write their result the one standard way (see Animator.solve), so a
 *    shape layered on top means the same thing from one frame to the next.
 *  - Last of all, {@link #settle} joins everything up (inertial blending): wherever the pose would
 *    jump between frames (a layer switching on or off, a move cut short, two solutions swapping), the
 *    body carries on from where it was drawn and settles onto the new pose, decelerating into it.
 *    Continuous motion passes untouched, so a strike keeps its snap; only the joins flow.
 */
public final class Fluid {
    private Fluid() {}

    /** The rotation a bone's angles stand for (the order the model is drawn in). */
    public static Quaternionf rot(Pose p, Bone b) {
        return new Quaternionf().rotationZYX(p.rad(b, Pose.ROLL), p.rad(b, Pose.YAW), p.rad(b, Pose.PITCH));
    }

    /** Write a rotation into a bone, as the angles nearest to (pitch, yaw, roll) given (of its two ways). */
    public static void write(Pose p, Bone b, Quaternionf q, float np, float ny, float nr) {
        Vector3f e = net.pglol.kata.rig.Turns.angles(new Matrix3f().set(q));
        float pd = (float) Math.toDegrees(e.x), yd = (float) Math.toDegrees(e.y), rd = (float) Math.toDegrees(e.z);
        float ap = pd + 180, ay = 180 - yd, ar = rd + 180;
        float d1 = Math.abs(MathHelper.wrapDegrees(pd - np)) + Math.abs(MathHelper.wrapDegrees(yd - ny)) + Math.abs(MathHelper.wrapDegrees(rd - nr));
        float d2 = Math.abs(MathHelper.wrapDegrees(ap - np)) + Math.abs(MathHelper.wrapDegrees(ay - ny)) + Math.abs(MathHelper.wrapDegrees(ar - nr));
        if (d2 < d1) {
            pd = ap;
            yd = ay;
            rd = ar;
        }
        // Kept close to the numbers it had (no 360s added or lost).
        p.set(b, np + MathHelper.wrapDegrees(pd - np), ny + MathHelper.wrapDegrees(yd - ny), nr + MathHelper.wrapDegrees(rd - nr));
    }

    /** A bone part way (w) to a shape, as one rotation, the short way round. */
    public static void toward(Pose out, Bone b, float w, float pitch, float yaw, float roll) {
        if (w <= 0) return;
        if (hinge(b)) {
            out.set(b, Pose.PITCH, MathHelper.lerp(Math.min(1, w), out.get(b, Pose.PITCH), pitch));
            return;
        }
        float p0 = out.get(b, Pose.PITCH), y0 = out.get(b, Pose.YAW), r0 = out.get(b, Pose.ROLL);
        if (w >= 1) {
            out.set(b, pitch, yaw, roll);
            return;
        }
        Quaternionf a = rot(out, b);
        Quaternionf t = new Quaternionf().rotationZYX((float) Math.toRadians(roll), (float) Math.toRadians(yaw), (float) Math.toRadians(pitch));
        if (a.dot(t) < 0) t.mul(-1);
        // Written near the shape's own numbers as it gets there (so the layers after it see the shape).
        float np = MathHelper.lerp(w, p0, pitch), ny = MathHelper.lerp(w, y0, yaw), nr = MathHelper.lerp(w, r0, roll);
        write(out, b, a.slerp(t, w), np, ny, nr);
    }

    private static boolean leg(Bone b) {
        return b == Bone.RIGHT_LEG || b == Bone.LEFT_LEG || b == Bone.RIGHT_SHIN || b == Bone.LEFT_SHIN;
    }

    /** Elbows and knees: they only bend one way, so they're just their bend. */
    static boolean hinge(Bone b) {
        return b == Bone.RIGHT_FOREARM || b == Bone.LEFT_FOREARM || b == Bone.RIGHT_SHIN || b == Bone.LEFT_SHIN;
    }

    // ---- the last pass: inertial blending ----

    private static final Bone[] LIMBS = {Bone.RIGHT_ARM, Bone.LEFT_ARM, Bone.RIGHT_FOREARM, Bone.LEFT_FOREARM,
        Bone.RIGHT_LEG, Bone.LEFT_LEG, Bone.RIGHT_SHIN, Bone.LEFT_SHIN, Bone.CHEST, Bone.ROOT, Bone.HEAD}; // the head only joins up past JUMP_HEAD: otherwise it follows the view exactly

    private static final int ROOT_AT = java.util.Arrays.asList(LIMBS).indexOf(Bone.ROOT);

    /** Where the waist is from the feet, for a body turned this way (model pixels, y down). */
    private static Vector3f waist(Quaternionf root) {
        return root.transform(new Vector3f(0, -12, 0));
    }

    /**
     * How quickly a join settles (seconds to half way). Short enough that nothing reads as late, long
     * enough that a change of move is a body changing direction, not a cut.
     */
    private static final float HALF_LIFE = 0.11f; // (a join between one move and the next eases over about a tenth of a second)
    /** A frame-to-frame turn bigger than this (degrees) is a join, not motion (strikes move far less a frame). */
    /** How far an elbow or knee can bend (degrees): straight (a hair past) to fully folded. */
    private static final float BEND_MIN = -2, BEND_MAX = 155;
    /** A turn this big in one frame is always a join, however fast the bone was going (no swing is that fast). */
    private static final float JUMP_ALWAYS = 60;
    private static final float JUMP = 12, JUMP_HINGE = 16, JUMP_MOVE = 1.6f, JUMP_ROOT = 30, JUMP_HEAD = 60, JUMP_STRIDE = 45; // (the body spins fast in a spinning kick: a bigger turn a frame is still motion)

    /** The rate the limits above were set at (frames a second): on a slower frame everything turns further. */
    private static final float JUMP_FPS = 120;
    /** A striking limb's joins settle this much quicker: it has to be out there by the time the strike lands. */
    private static final float STRIKE_QUICK = 10;

    /** The two bones each body is striking with this frame (see {@link #striking}). */
    private static final Map<Integer, Strike> STRIKING = new HashMap<>();

    /**
     * This body is throwing a strike with these bones this frame. A punch goes from folded to straight in two or
     * three frames, which looks just like a cut; settled like any other join, the arm was still bent when the
     * punch was over. (Said again every frame of the strike.) age: how long it's been going, contact: when it lands.
     */
    public static void striking(int id, Bone upper, Bone lower, float age, float contact) {
        STRIKING.put(id, new Strike(upper, lower, age, contact));
    }

    /** The bodies whose legs are in a stride this frame: a foot coming down turns a leg as sharply as a cut would, and isn't one. */
    private static final java.util.Set<Integer> STRIDING = new java.util.HashSet<>();

    public static void striding(int id) {
        STRIDING.add(id);
    }

    /** The bodies something else has already joined up this frame (see ArmsForm): however fast they go, it's meant. */
    private static final java.util.Set<Integer> OWNED = new java.util.HashSet<>();

    static void own(int id) {
        OWNED.add(id);
    }

    private record Strike(Bone upper, Bone lower, float age, float contact) { }

    private static final class Last {
        final Quaternionf[] target = new Quaternionf[LIMBS.length], shown = new Quaternionf[LIMBS.length];
        /** The offset still being worked off (a rotation vector, radians) and how fast it's changing. */
        final Vector3f[] off = new Vector3f[LIMBS.length], vel = new Vector3f[LIMBS.length];
        final float[] bendT = new float[LIMBS.length], bendShown = new float[LIMBS.length], bendOff = new float[LIMBS.length], bendVel = new float[LIMBS.length];
        final float[] moveT = new float[3], moveShown = new float[3], moveOff = new float[3], moveVel = new float[3];
        /** How far each bone was drawn moving the frame before (degrees): a fast swing isn't a join. */
        final float[] lastStep = new float[LIMBS.length];
        long at;
        boolean primed, strode;
        /** How long the strike drawn last frame had been going (-1: none). */
        float strikeAge = -1;

        Last() {
            for (int i = 0; i < LIMBS.length; i++) {
                off[i] = new Vector3f();
                vel[i] = new Vector3f();
            }
        }
    }

    private static final Map<Integer, Last> LAST = new HashMap<>();

    /**
     * The pose as it will be drawn, joined up. Whatever the layers do (a strike starting or cut off, a
     * reaction, a block, a dodge, a move ending), where the pose would jump from one frame to the next
     * the body carries on from where it was, with the speed it had, and settles onto the new pose
     * (critically damped: no overshoot, no wobble). Motion that's already continuous, the strike itself
     * speeding into contact included, passes untouched.
     */
    public static void settle(int id, Pose out) {
        long now = Clock.now();
        Last l = LAST.get(id);
        if (l == null) {
            if (LAST.size() > 512) LAST.clear();
            LAST.put(id, l = new Last());
        }
        float dt = l.at == 0 ? 0 : (now - l.at) / 1e9f;
        // Drawn again within the same frame (a second view of the same body): as it was.
        if (l.at != 0 && dt >= 0 && dt < 0.003f) return;
        boolean fresh = !l.primed || dt > 0.25f || dt <= 0; // first seen, or not drawn for a while: as it is
        l.at = now;
        float settle = 1.678f / HALF_LIFE;
        // The limits are a frame's turn at 120 frames a second. On longer frames the same motion turns further in
        // each: held to the same limits, every kick at 30 was taken for a cut and flattened.
        float slow = MathHelper.clamp(dt * JUMP_FPS, 1, 3);
        Strike strike = STRIKING.remove(id);
        // (In a stride, and the frame before too: getting into one still joins.)
        boolean strides = STRIDING.remove(id), stride = strides && l.strode;
        l.strode = strides;
        // One strike taking over from another, or cut off: always a join, however small. A kick's lean is less than a
        // spinning kick turns in a frame, so by the limits alone the body stood bolt upright between two kicks; this
        // way it rolls out of the one straight into the next.
        boolean next = !fresh && (strike == null ? l.strikeAge >= 0 : strike.age < l.strikeAge);
        l.strikeAge = strike == null ? -1 : strike.age;
        boolean owned = OWNED.remove(id);
        // The limb takes its last place along into the wind-up, and is free of it by the time it goes out.
        float quick = strike != null && strike.age < strike.contact * 0.4f ? STRIKE_QUICK * 0.3f : STRIKE_QUICK;
        for (int i = 0; i < LIMBS.length; i++) {
            Bone b = LIMBS[i];
            float omega = strike != null && (b == strike.upper || b == strike.lower) ? settle * quick : settle;
            if (hinge(b)) {
                float t = out.get(b, Pose.PITCH);
                float step = fresh ? 0 : Math.abs(t - l.bendT[i]);
                if (fresh) {
                    l.bendOff[i] = l.bendVel[i] = 0;
                } else if (!owned && (next || join(step, (stride && leg(b) ? JUMP_STRIDE : JUMP_HINGE) * slow, l.lastStep[i], slow))) {
                    l.bendOff[i] = l.bendShown[i] - t; // carry on from where it was drawn
                }
                float was = l.bendShown[i];
                if (!fresh) {
                    float[] xv = spring(l.bendOff[i], l.bendVel[i], omega, dt);
                    l.bendOff[i] = xv[0];
                    l.bendVel[i] = xv[1];
                }
                l.bendT[i] = t;
                // An elbow or knee only bends one way, and only so far: held inside that, whatever the layers
                // or the join asked for (never backwards on a landing, never folded through itself).
                float shown = MathHelper.clamp(t + l.bendOff[i], BEND_MIN, BEND_MAX);
                out.set(b, Pose.PITCH, shown);
                l.lastStep[i] = fresh ? 0 : Math.abs(shown - was);
                l.bendShown[i] = shown;
                continue;
            }
            Quaternionf q = rot(out, b);
            if (fresh || l.target[i] == null) {
                l.off[i].zero();
                l.vel[i].zero();
                l.lastStep[i] = 0;
            } else {
                Quaternionf was = l.target[i];
                float jump = (float) Math.toDegrees(2 * Math.acos(MathHelper.clamp(Math.abs(was.dot(q)), 0, 1)));
                if (!owned && (next || join(jump, (b == Bone.ROOT ? JUMP_ROOT : b == Bone.HEAD ? JUMP_HEAD : stride && leg(b) ? JUMP_STRIDE : JUMP) * slow, l.lastStep[i], slow))) {
                    // A join: the offset that keeps the body where it was drawn, to be worked off from here.
                    Quaternionf o = new Quaternionf(l.shown[i]).mul(new Quaternionf(q).conjugate());
                    if (o.w < 0) o.mul(-1);
                    l.off[i].set(rotVec(o));
                }
                for (int c = 0; c < 3; c++) {
                    float[] xv = spring(l.off[i].get(c), l.vel[i].get(c), omega, dt);
                    l.off[i].setComponent(c, xv[0]);
                    l.vel[i].setComponent(c, xv[1]);
                }
            }
            l.target[i] = new Quaternionf(q);
            Quaternionf shown = l.off[i].lengthSquared() < 1e-8f ? new Quaternionf(q) : fromRotVec(l.off[i]).mul(q);
            if (l.off[i].lengthSquared() >= 1e-8f) write(out, b, shown, out.get(b, Pose.PITCH), out.get(b, Pose.YAW), out.get(b, Pose.ROLL));
            l.lastStep[i] = fresh || l.shown[i] == null ? 0 : (float) Math.toDegrees(2 * Math.acos(MathHelper.clamp(Math.abs(l.shown[i].dot(shown)), 0, 1)));
            l.shown[i] = shown;
        }
        // The body's own shift (bob, drop, lean) joined up the same way.
        // (Followed at the waist, which is what the eye follows and what a flip turns about: the feet, where the offset
        // is measured, swing right round it, and smoothing those dragged the hips off their path.)
        Vector3f want = waist(l.target[ROOT_AT]), drawn = waist(l.shown[ROOT_AT]);
        for (int a = 0; a < 3; a++) {
            float t = out.offset[a] + want.get(a);
            if (fresh) l.moveOff[a] = l.moveVel[a] = 0;
            else {
                if (!owned && (next || Math.abs(t - l.moveT[a]) > (stride ? 3 : 1) * JUMP_MOVE * slow)) l.moveOff[a] = l.moveShown[a] - t;
                float[] xv = spring(l.moveOff[a], l.moveVel[a], settle, dt);
                l.moveOff[a] = xv[0];
                l.moveVel[a] = xv[1];
            }
            l.moveT[a] = t;
            l.moveShown[a] = t + l.moveOff[a];
            out.offset[a] = l.moveShown[a] - drawn.get(a);
        }
        l.primed = true;
    }

    /**
     * Whether a bone's move this frame is a join (a cut to a new pose) rather than motion: bigger than the
     * limit, and much bigger than it was drawn moving the frame before (or bigger than any swing). A limb
     * already swinging fast (a kick moving 11-12 degrees a frame) carries on untouched; a still limb that
     * suddenly jumps, or a pose flicking to another solution and back, is joined up.
     */
    private static boolean join(float step, float limit, float before, float slow) {
        return step > limit && (step > before * 2.5f || step > Math.min(150, JUMP_ALWAYS * slow));
    }

    /**
     * A body drawn by something else this frame (the ragdoll): its pose is left exactly as it is, only
     * noted as what was drawn, so when the animation takes over again the first frame is a join that
     * settles from where the body lay, not a cut to the new pose.
     */
    public static void track(int id, Pose out) {
        Last l = LAST.get(id);
        if (l == null) {
            if (LAST.size() > 512) LAST.clear();
            LAST.put(id, l = new Last());
        }
        l.at = Clock.now();
        for (int i = 0; i < LIMBS.length; i++) {
            Bone b = LIMBS[i];
            if (hinge(b)) {
                l.bendT[i] = l.bendShown[i] = out.get(b, Pose.PITCH);
                l.bendOff[i] = l.bendVel[i] = l.lastStep[i] = 0;
                continue;
            }
            Quaternionf q = rot(out, b);
            l.lastStep[i] = 0;
            l.target[i] = q;
            l.shown[i] = new Quaternionf(q);
            l.off[i].zero();
            l.vel[i].zero();
        }
        Vector3f at = waist(l.shown[ROOT_AT]);
        for (int a = 0; a < 3; a++) {
            l.moveT[a] = l.moveShown[a] = out.offset[a] + at.get(a);
            l.moveOff[a] = l.moveVel[a] = 0;
        }
        l.primed = true;
    }

    /**
     * One step of the critically damped spring that works an offset off, worked out exactly for the
     * time that passed: however long the frame (a hit-stop, a hitch), the offset only shrinks towards
     * zero and never swings past it. Returns {offset, speed}.
     */
    static float[] spring(float x, float v, float omega, float dt) {
        float e = (float) Math.exp(-omega * dt);
        float j = v + omega * x;
        return new float[] {(x + j * dt) * e, (v - omega * j * dt) * e};
    }

    private static Vector3f rotVec(Quaternionf q) {
        float sinHalf = (float) Math.sqrt(q.x * q.x + q.y * q.y + q.z * q.z);
        if (sinHalf < 1e-6f) return new Vector3f(q.x, q.y, q.z).mul(2);
        float ang = 2 * (float) Math.atan2(sinHalf, q.w);
        return new Vector3f(q.x, q.y, q.z).mul(ang / sinHalf);
    }

    private static Quaternionf fromRotVec(Vector3f r) {
        float ang = r.length();
        if (ang < 1e-6f) return new Quaternionf();
        return new Quaternionf().rotationAxis(ang, r.x / ang, r.y / ang, r.z / ang);
    }

    /** Someone gone: forget them. */
    public static void forget(int id) {
        LAST.remove(id);
        STRIKING.remove(id);
    }
}
