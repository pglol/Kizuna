package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Fighting.Move;
import net.pglol.kata.Fighting.Path;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Hooks and overhands, for anyone throwing one. A hook: wound away over the near leg, then the hips and shoulders turned
 * through as one with the elbow up level with the shoulder and the arm bent square, the fist carried round flat into the
 * side of the jaw and on across. An overhand: the same turn thrown over the top, down onto them. (An arm that opens out
 * straight in front is a straight, however wide it set off.)
 */
final class HookForm {
    private HookForm() {
    }

    static boolean fits(Move m) {
        return m.path() == Path.HOOK && (!Fight.whirlwind(m) || m.from() != net.pglol.kata.Fighting.From.AIR) || m.path() == Path.OVERHAND && m.from() != net.pglol.kata.Fighting.From.AIR;
    }

    /** As UpperForm.pose: s seconds in, c when it lands, k how far out it is, wind how charged it's held, aim in the model's space. */
    static void pose(Pose out, Move m, float s, float c, float k, float wind, boolean right, Vector3f aim) {
        boolean over = m.path() == Path.OVERHAND;
        float x = s / c, load, swing, past;
        if (wind > 0) {
            load = smooth(wind);
            swing = past = 0;
        } else if (s < c) {
            float y = MathHelper.clamp((x - 0.42f) / 0.58f, 0, 1);
            load = x < 0.42f ? smooth(x / 0.36f) : 1 - smooth(y / 0.75f);
            swing = y * y * (1.6f - 0.6f * y);
            past = 0;
        } else {
            load = 0;
            swing = Math.max(0, k);
            past = smooth((s - c) / 0.1f) * smooth(swing); // on round, through where they were
        }
        float o = right ? -1 : 1, turn = o; // the striking side (the model's left is +x), and the way it turns in
        float big = m.heavy() ? 1.15f : 0.9f;
        Vector3f guard = new Vector3f(Ragdoll.joints(out)[right ? Ragdoll.RH : Ragdoll.LH]);

        // The hips first: wound back, then turned right through over the front leg.
        float yaw = MathHelper.wrapDegrees(out.get(Bone.ROOT, Pose.YAW));
        out.set(Bone.ROOT, Pose.YAW, MathHelper.lerp(swing, yaw - turn * 16 * big * load, turn * (12 + 14 * past)));
        if (over) {
            if (load > 0) DefenceForm.body(out, load, o * 2, 2.4f, 1.6f, -4, o * 4, -8, o * 16, -turn * 40, 2);
            if (swing > 0) DefenceForm.body(out, swing, -o * 1.4f, 3 + past, -3.4f, 8, -o * 5, 20 + 12 * past, -o * 14, turn * (32 + 14 * past), 2.2f);
        } else {
            if (load > 0) DefenceForm.body(out, load, o * 1.8f, 2.4f * big, 0.8f, 2, o * 4, 12, o * 11, -turn * 42 * big, 1.8f);
            if (swing > 0) DefenceForm.body(out, swing, -o, 1.8f * big, -3, 4, -o * 3, 8, -o * 7, turn * (36 + 20 * past), 1.8f);
        }
        out.set(Bone.HEAD, Pose.YAW, out.get(Bone.HEAD, Pose.YAW) + turn * (18 * load - 14 * swing)); // (the eyes stay on them)

        // The other hand stays home by the jaw, drawn in tight as the shoulders come round.
        Bone oArm = right ? Bone.LEFT_ARM : Bone.RIGHT_ARM, oFore = right ? Bone.LEFT_FOREARM : Bone.RIGHT_FOREARM;
        float home = Math.max(load, swing);
        Fluid.toward(out, oArm, home, -58, o * 16, 0);
        Fluid.toward(out, oFore, home, 128, 0, 0);

        Bone arm = right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, fore = right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM;
        Vector3f shoulder = new Vector3f(right ? -5 : 5, 2, 0);
        Matrix4f frame = Animator.armFrame(out);
        Vector3f from = frame.transformPosition(new Vector3f(shoulder));
        float level = MathHelper.clamp(aim.y, from.y - 4.5f, from.y + 2);
        Vector3f back, side, hit, on;
        if (over) {
            back = new Vector3f(from).add(o * 3, -5, 4.5f);
            side = new Vector3f(from).add(o * 4, -12, -4.5f);
            hit = new Vector3f(aim.x * 0.5f, level, MathHelper.clamp(aim.z, from.z - 9.8f, from.z - 8));
            on = new Vector3f(-o * 3.5f, from.y + 6, from.z - 8);
        } else {
            back = new Vector3f(from).add(o * 5.5f, -1.2f, 4);
            side = new Vector3f(from).add(o * 10, level - from.y, -5.5f);
            hit = new Vector3f(aim.x * 0.4f, level, MathHelper.clamp(aim.z, from.z - 8.2f, from.z - 7));
            on = new Vector3f(-o * 6.5f, level + 0.5f, from.z - 4.5f);
        }
        Vector3f fist;
        if (wind > 0 || s < c) {
            fist = new Vector3f(guard).lerp(back, x < 0.42f || wind > 0 ? load : 1);
            if (swing > 0) {
                float a = (1 - swing) * (1 - swing), b = 2 * (1 - swing) * swing, e = swing * swing;
                fist = back.mul(a).add(side.mul(b)).add(hit.mul(e));
            }
        } else fist = guard.lerp(hit.lerp(on, past), smooth(Math.min(1, swing * 1.3f)));
        // The elbow up and out behind the fist the whole way: that's what makes it a hook.
        Animator.reach(out, arm, fore, shoulder, fist, frame.invert(), 1, new Vector3f(o, over ? -0.55f : -0.12f, over ? 0.15f : -0.1f));
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
