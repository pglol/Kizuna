package net.pglol.kata.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The body behind a dodge or a block, for anyone (players and dummies alike).
 *
 * Getting out of a strike's way is done with the legs: the knees fold, the hips drop and shift, the back goes over
 * with them, and the feet stay where they are, wide. The same for taking one on the arms: low behind them, driven
 * back into the far leg. A chest tipped on two straight legs only nods at it.
 */
final class DefenceForm {
    private DefenceForm() {
    }

    /** Which way the body goes: under it, out to its own left or right, back from it. */
    static final int BACK = 0, DUCK = 1, LEFT = 2, RIGHT = 3;
    /** Into it, held there, and back out of it (seconds from the start). */
    static final float IN = 0.07f, HELD = 0.2f, OUT = 0.46f;

    /** How far into a dodge the body is, s seconds after it began (0..1). */
    static float weight(float s) {
        return s < 0 || s > OUT ? 0 : s < IN ? smooth(s / IN) : s < HELD ? 1 : 1 - smooth((s - HELD) / (OUT - HELD));
    }

    static void dodge(Pose out, int kind, float s) {
        float w = weight(s);
        if (w <= 0) return;
        switch (kind) {
            case DUCK -> {
                // Under it and through: folded right down over the knees, the head rolling from one side of its line to the other.
                float roll = MathHelper.clamp(s / 0.3f, 0, 1) * 2 - 1;
                body(out, w, 2.6f * roll, 5.2f, -1.4f, 10, 5 * roll, 50, 20 * roll, 12 * roll, 3);
                add(out, Bone.HEAD, Pose.PITCH, -34 * w);
                hands(out, w);
            }
            case LEFT, RIGHT -> {
                // Off the line: the weight dropped onto that leg, the shoulders turned through and over it, coiled to come back.
                float sd = kind == LEFT ? 1 : -1; // (the model's left is +x)
                body(out, w, 4.4f * sd, 3.6f, -0.8f, 6, 13 * sd, 18, 26 * sd, 30 * sd, 2.5f);
                add(out, Bone.HEAD, Pose.ROLL, -14 * sd * w);
                add(out, Bone.HEAD, Pose.PITCH, -10 * w);
                hands(out, w);
            }
            default -> {
                // Back out of its reach: sat into the back leg, the head furthest away.
                body(out, w, 0, 3.4f, 4.2f, -8, 0, -26, 0, 14, 3.5f);
                add(out, Bone.HEAD, Pose.PITCH, 18 * w);
                hands(out, w * 0.6f);
            }
        }
    }

    private static final class Guard {
        float w;
        long at;
    }

    private static final Map<Integer, Guard> GUARDS = new HashMap<>();

    /**
     * Behind the arms. up: the guard's held now; since: seconds since a strike met it (large: none); hard: how heavy
     * that was (0 light to 1).
     */
    static void guard(int id, Pose out, boolean up, float since, float hard) {
        Guard g = GUARDS.get(id);
        if (g == null) {
            if (!up && since > 0.5f) return;
            if (GUARDS.size() > 256) GUARDS.clear();
            GUARDS.put(id, g = new Guard());
        }
        long now = System.nanoTime();
        float dt = g.at == 0 ? 0 : Math.min(0.1f, (now - g.at) / 1e9f);
        g.at = now;
        g.w += ((up ? 1 : 0) - g.w) * (1 - (float) Math.exp(-dt * 18));
        // The blow arriving: driven down and back behind the arms at once, held, and pushed back up out of it.
        float end = 0.36f + 0.2f * hard;
        float k = since < 0.04f ? smooth(since / 0.04f) : since < 0.11f + 0.08f * hard ? 1 : since < end ? 1 - smooth((since - 0.11f - 0.08f * hard) / (end - 0.11f - 0.08f * hard)) : 0;
        if (g.w < 0.01f && k <= 0) {
            if (!up) GUARDS.remove(id);
            return;
        }
        float b = Math.max(g.w, k), hit = k * (0.65f + 0.6f * hard);
        body(out, 1, 0, 1.8f * b + 2.6f * hit, 0.6f * b + 3.2f * hit, 3 * b - 5 * hit, 0, 8 * b + 16 * hit, 0, 0, 1.6f * b + 2.4f * hit);
        add(out, Bone.HEAD, Pose.PITCH, -6 * b - 4 * hit);
    }

    /**
     * Thrown back off a guard: the chest goes, the arms fly open after it, one foot comes up off the floor and stabs back to
     * catch it all, and only then the head comes forward again.
     */
    static void heels(Pose out, float s, boolean left) {
        if (s > 0.8f) return;
        float w = s < 0.06f ? smooth(s / 0.06f) : s < 0.3f ? 1 : 1 - smooth((s - 0.3f) / 0.5f), sway = (float) Math.sin(s * 15) * w * (1 - s), step = (float) Math.sin(Math.min(1, s / 0.34f) * Math.PI);
        float o = left ? 1 : -1;
        body(out, 1, 1.4f * o * w, 1.6f * w, 4.2f * w, -15 * w, 7 * o * sway + 4 * o * w, -13 * w, 5 * o * w, 14 * o * w, 1.4f * w);
        add(out, left ? Bone.LEFT_LEG : Bone.RIGHT_LEG, Pose.PITCH, 30 * step);
        add(out, left ? Bone.LEFT_SHIN : Bone.RIGHT_SHIN, Pose.PITCH, 34 * step);
        Fluid.toward(out, Bone.RIGHT_ARM, w * 0.8f, -34 - 22 * sway, 0, 62);
        Fluid.toward(out, Bone.LEFT_ARM, w * 0.8f, -34 + 22 * sway, 0, -62);
        Fluid.toward(out, Bone.RIGHT_FOREARM, w * 0.7f, 38, 0, 0);
        Fluid.toward(out, Bone.LEFT_FOREARM, w * 0.7f, 38, 0, 0);
        add(out, Bone.HEAD, Pose.PITCH, s < 0.16f ? -14 * w : 12 * w);
    }

    /**
     * Gone on after a blow that met nothing: the arm still out there ahead of them, the chest pulled over the front foot after
     * it and a shoulder through, the other arm flung back for balance, the back foot dragged up; then they find out, head
     * first, and haul it all back. Hit in the middle of it (struck: how long ago), it lets go at once.
     */
    static void past(Pose out, float s, boolean left, float struck) {
        if (s > 0.85f) return;
        float w = 0.55f * (s < 0.09f ? smooth(s / 0.09f) : s < 0.4f ? 1 : 1 - smooth((s - 0.4f) / 0.45f)); // (an overstep, not a stumble)
        if (struck >= 0) w *= 1 - smooth(Math.min(1, struck / 0.1f));
        if (w < 0.01f) return;
        float o = left ? 1 : -1, on = smooth(Math.min(1, s / 0.3f)), sway = (float) Math.sin(s * 11) * (1 - Math.min(1, s)), step = (float) Math.sin(Math.min(1, s / 0.34f) * Math.PI);
        body(out, 1, -1.2f * o * w, 1.8f * w, (-3 - 2.4f * on) * w, (13 + 6 * on) * w, (-5 * o + 5 * sway) * w, 20 * w, -6 * o * w, 26 * o * w, 1.8f * w);
        add(out, left ? Bone.LEFT_LEG : Bone.RIGHT_LEG, Pose.PITCH, 16 * step * w);
        add(out, left ? Bone.LEFT_SHIN : Bone.RIGHT_SHIN, Pose.PITCH, 30 * step * w);
        Bone lead = left ? Bone.RIGHT_ARM : Bone.LEFT_ARM, rear = left ? Bone.LEFT_ARM : Bone.RIGHT_ARM;
        Fluid.toward(out, lead, w * 0.9f, -74 + 26 * on, 14 * o, 0);
        Fluid.toward(out, left ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, w * 0.9f, 12, 0, 0);
        Fluid.toward(out, rear, w * 0.8f, 44 + 12 * sway, 0, -42 * o);
        Fluid.toward(out, left ? Bone.LEFT_FOREARM : Bone.RIGHT_FOREARM, w * 0.7f, 34, 0, 0);
        add(out, Bone.HEAD, Pose.PITCH, (s < 0.22f ? 6 : -24) * w);
        add(out, Bone.HEAD, Pose.YAW, (s < 0.22f ? 0 : -18 * o) * w);
    }

    /** The guard driven out into them: both forearms shot forward off the back foot, and drawn in again. */
    static void thrust(Pose out, float s) {
        if (s > 0.42f) return;
        float w = s < 0.05f ? smooth(s / 0.05f) : s < 0.14f ? 1 : 1 - smooth((s - 0.14f) / 0.28f);
        body(out, 1, 0, 1.6f * w, -3.4f * w, 11 * w, 0, 9 * w, 0, 0, 2.2f * w);
        Fluid.toward(out, Bone.RIGHT_ARM, w, -84, -10, 6);
        Fluid.toward(out, Bone.LEFT_ARM, w, -84, 10, -6);
        Fluid.toward(out, Bone.RIGHT_FOREARM, w, 52, 0, 0);
        Fluid.toward(out, Bone.LEFT_FOREARM, w, 52, 0, 0);
        add(out, Bone.HEAD, Pose.PITCH, -10 * w);
    }

    /** Both hands up tight by the face. */
    private static void hands(Pose out, float w) {
        Fluid.toward(out, Bone.RIGHT_ARM, w * 0.8f, -70, -14, 4);
        Fluid.toward(out, Bone.LEFT_ARM, w * 0.8f, -70, 14, -4);
        Fluid.toward(out, Bone.RIGHT_FOREARM, w * 0.8f, 116, 0, 0);
        Fluid.toward(out, Bone.LEFT_FOREARM, w * 0.8f, 116, 0, 0);
    }

    /**
     * The hips moved (pixels: x to its left, down, z back), the whole body tipped (pitch forward, roll to its left) and
     * the back beyond it (pitch, roll, and turned), the feet kept on the ground where they stood, a little wider.
     */
    static void body(Pose out, float w, float x, float down, float z, float pitch, float roll, float bend, float lean, float turn, float wide) {
        Vector3f rHip = new Vector3f(-1.9f, 12, 0), lHip = new Vector3f(1.9f, 12, 0);
        Vector3f[] was = Ragdoll.joints(out);
        Vector3f pelvis = was[Ragdoll.PELVIS], rf = new Vector3f(was[Ragdoll.RF]), lf = new Vector3f(was[Ragdoll.LF]);
        Quaternionf root = Fluid.rot(out, Bone.ROOT), chest = new Quaternionf(root).mul(Fluid.rot(out, Bone.CHEST));
        Quaternionf tip = turned(pitch * w, 0, roll * w);
        root.premul(tip);
        chest.premul(tip).premul(turned(bend * w, turn * w, lean * w));

        Vector3f at = new Vector3f(pelvis).add(x * w, down * w, z * w);
        Vector3f lift = root.transform(new Vector3f(0, 12 - Rig.FEET_Y, 0));
        out.offset[0] = at.x - lift.x;
        out.offset[1] = at.y - Rig.FEET_Y - lift.y;
        out.offset[2] = at.z - lift.z;
        put(out, Bone.ROOT, root);
        put(out, Bone.CHEST, new Quaternionf(root).conjugate().mul(chest));

        Vector3f apart = new Vector3f(lf).sub(rf);
        apart.y = 0;
        if (apart.lengthSquared() < 0.25f) apart.set(1, 0, 0);
        apart.normalize().mul(wide * w);
        lf.add(apart);
        rf.sub(apart);
        Matrix4f inv = Ragdoll.rootFrame(out).invert();
        Animator.kickLeg(out, Bone.RIGHT_LEG, Bone.RIGHT_SHIN, rHip, rf, inv, 1, new Vector3f(-0.35f, 0, -1));
        Animator.kickLeg(out, Bone.LEFT_LEG, Bone.LEFT_SHIN, lHip, lf, inv, 1, new Vector3f(0.35f, 0, -1));
    }

    private static Quaternionf turned(float pitch, float yaw, float roll) {
        return new Quaternionf().rotationZYX((float) Math.toRadians(roll), (float) Math.toRadians(yaw), (float) Math.toRadians(pitch));
    }

    private static void put(Pose p, Bone b, Quaternionf q) {
        Fluid.write(p, b, q, 0, p.get(b, Pose.YAW), 0); // (upright numbers even with its back turned)
    }

    private static void add(Pose p, Bone b, int axis, float v) {
        p.set(b, axis, p.get(b, axis) + v);
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
