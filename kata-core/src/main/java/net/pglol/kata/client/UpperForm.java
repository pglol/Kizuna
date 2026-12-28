package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Fighting.Move;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * An uppercut, for anyone throwing one: folded right down over the knees with the fist by the shin and the shoulders
 * wound away, then everything uncoiled up through them at once, ending arched back at full stretch with the fist straight
 * overhead. A heavy leaves the floor with it, the knee driven up. (An arm bent up in front of a standing body is a wave.)
 */
final class UpperForm {
    private UpperForm() {
    }

    /**
     * s: seconds into it, c: when it lands, k: how far out it is (the way back in, once it's landed), wind: how charged
     * it is while it's held (0 when it isn't). aim: where it lands, in the model's own space.
     */
    static void pose(Pose out, Move m, float s, float c, float k, float wind, boolean right, Vector3f aim, boolean ground) {
        float x = s / c, load, rise, past;
        if (wind > 0) {
            load = smooth(wind);
            rise = past = 0;
        } else if (s < c) {
            float y = MathHelper.clamp((x - 0.5f) / 0.5f, 0, 1);
            load = x < 0.5f ? smooth(x / 0.4f) : 1 - smooth(y / 0.7f);
            rise = y * y;
            past = 0;
        } else {
            load = 0;
            rise = Math.max(0, k);
            past = smooth((s - c) / 0.07f) * smooth(rise); // on up through them, to straight overhead
        }
        float o = right ? -1 : 1, turn = right ? -1 : 1; // the striking side (the model's left is +x), and the way it turns in
        float big = m.heavy() ? 1 : 0.8f;
        Vector3f guard = new Vector3f(Ragdoll.joints(out)[right ? Ragdoll.RH : Ragdoll.LH]);

        if (load > 0) DefenceForm.body(out, load, o * 1.4f, 5.6f * big, -0.8f, 8, o * 5, 46 * big, o * 14, -turn * 42, 2.4f);
        if (rise > 0) DefenceForm.body(out, rise, -o * 0.8f, -0.6f, -4.2f, -4 - 5 * past, 0, -14 - 14 * past, -o * 9, turn * (34 + 16 * past), 1.2f);
        add(out, Bone.HEAD, Pose.PITCH, -26 * load - 16 * past);
        if (m.heavy() && rise > 0) {
            // Off the floor: the far knee driven up with it, the near leg trailing straight below.
            float w = ground ? rise * 0.75f : rise;
            Bone up = right ? Bone.LEFT_LEG : Bone.RIGHT_LEG, upShin = right ? Bone.LEFT_SHIN : Bone.RIGHT_SHIN;
            Bone low = right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, lowShin = right ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN;
            Fluid.toward(out, up, w, -92, 0, -o * 4);
            Fluid.toward(out, upShin, w, 112, 0, 0);
            Fluid.toward(out, low, w, 14, 0, 0);
            Fluid.toward(out, lowShin, w, 12, 0, 0);
            out.offset[1] -= 3.5f * w;
        }

        // The other hand: by the face as it loads, ripped down past the hip as this one goes up.
        Bone oArm = right ? Bone.LEFT_ARM : Bone.RIGHT_ARM, oFore = right ? Bone.LEFT_FOREARM : Bone.RIGHT_FOREARM;
        Fluid.toward(out, oArm, load * 0.8f, -78, o * 12, 0);
        Fluid.toward(out, oFore, load * 0.8f, 112, 0, 0);
        Fluid.toward(out, oArm, rise, 44, 0, -o * 26);
        Fluid.toward(out, oFore, rise, 62, 0, 0);

        // The fist: down by the shin, up the middle into the chin, and on to the end of the arm above the head.
        Bone arm = right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, fore = right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM;
        Vector3f shoulder = new Vector3f(right ? -5 : 5, 2, 0);
        Matrix4f frame = Animator.armFrame(out);
        Vector3f from = frame.transformPosition(new Vector3f(shoulder));
        Vector3f low = new Vector3f(from).add(o * 2.2f, 10, 0.5f);
        Vector3f chin = new Vector3f(aim.x * 0.6f, Math.min(aim.y, from.y - 2.5f), MathHelper.clamp(aim.z, from.z - 7.5f, from.z - 6));
        Vector3f high = new Vector3f(from).add(-o * 2.2f, -10.2f, -1.6f);
        Vector3f fist;
        if (wind > 0 || s < c) {
            fist = guard.lerp(low, load > 0 && x < 0.5f || wind > 0 ? load : 1);
            if (rise > 0) {
                // Scooped: out in front as it comes up, never straight through your own knees.
                Vector3f scoop = new Vector3f(from).add(0, 7.5f, -6.5f);
                float a = (1 - rise) * (1 - rise), b = 2 * (1 - rise) * rise, e = rise * rise;
                fist = new Vector3f(low).mul(a).add(scoop.mul(b)).add(new Vector3f(chin).mul(e));
            }
        } else {
            fist = guard.lerp(new Vector3f(chin).lerp(high, past), smooth(Math.min(1, rise * 1.3f)));
        }
        Animator.reach(out, arm, fore, shoulder, fist, frame.invert(), 1, new Vector3f(o * 0.5f, 1, 0.5f - 0.9f * past));
    }

    private static void add(Pose p, Bone b, int axis, float v) {
        p.set(b, axis, p.get(b, axis) + v);
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
