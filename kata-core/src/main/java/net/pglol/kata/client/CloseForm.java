package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Fighting;
import net.pglol.kata.Fighting.Move;
import net.pglol.kata.Fighting.Path;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * What's thrown from close, for anyone throwing it, all of it off the floor and through the hips (never an arm or a leg
 * moving on a body that's just standing there). An elbow: the shoulder rolled right through, the point of it leading, the
 * fist folded in to the chest. A knee: both hands thrown out to take hold of them, then hauled down past the hip as the
 * knee is driven up through the middle, hips first, up on the toes. A palm: sunk and coiled, then the whole body lunged in
 * behind a straight arm off the back foot, the other hand torn back to the hip. A hammer, out of the air: see smash.
 */
final class CloseForm {
    private CloseForm() {
    }

    static boolean fits(Move m) {
        if (m.from() == Fighting.From.AIR) return m.path() == Path.KNEE || hammer(m) || axe(m);
        if (Fighting.hop(m) > 0) return false;
        return m.path() == Path.KNEE || m.path() == Path.PALM && !m.turns() || m.path() == Path.ELBOW && !Fight.whirlwind(m);
    }

    /** Both hands clasped and brought down on them out of the air. */
    private static boolean hammer(Move m) {
        return m.from() == Fighting.From.AIR && m.path() == Path.OVERHAND && !Fight.whirlwind(m);
    }

    /** Senpu's hammer is a heel: the leg swung up over the head and dropped on them. (A blow of the leg, whatever its path is called.) */
    static boolean axe(Move m) {
        return m.from() == Fighting.From.AIR && m.path() == Path.OVERHAND && Fight.whirlwind(m);
    }

    /** As HookForm.pose. */
    static void pose(Pose out, Move m, float s, float c, float k, float wind, boolean right, Vector3f aim) {
        float x = s / c, load, hit, past = 0;
        if (wind > 0) {
            load = smooth(hammer(m) || axe(m) ? wind * 3.5f : wind); // (up there early in the charge: the drop comes at once)
            hit = 0;
        } else if (s < c) {
            float y = MathHelper.clamp((x - 0.38f) / 0.62f, 0, 1);
            load = x < 0.38f ? hammer(m) || axe(m) ? 1 : smooth(x / 0.34f) : 1 - smooth(y / 0.7f);
            hit = y * y * (1.7f - 0.7f * y);
        } else {
            load = 0;
            hit = Math.max(0, k);
            past = smooth((s - c) / 0.1f) * smooth(hit);
        }
        float o = right ? -1 : 1, big = m.heavy() ? 1.2f : 1; // the striking side (the model's left is +x)
        if (hammer(m)) {
            smash(out, load, hit, past);
            return;
        }
        if (axe(m)) {
            heel(out, load, hit, past, o, right);
            return;
        }
        switch (m.path()) {
            case ELBOW -> elbow(out, m, load, hit, past, o, big, right, aim);
            case KNEE -> {
                knee(out, m, load, hit, o, right);
                if (m.from() == Fighting.From.AIR) { // flown in on it: the other leg trailing out straight behind
                    Fluid.toward(out, right ? Bone.LEFT_LEG : Bone.RIGHT_LEG, Math.max(load, hit), 38, 0, 0);
                    Fluid.toward(out, right ? Bone.LEFT_SHIN : Bone.RIGHT_SHIN, Math.max(load, hit), 14, 0, 0);
                }
            }
            default -> palm(out, m, load, hit, past, o, big, right, aim);
        }
    }

    /** Turned about the feet towards facing them, the striking side leading by this much. */
    private static void square(Pose out, Move m, float w, float yaw) {
        if (m.turns() || w <= 0) return; // (a spinning one is turned already: see Fight.bodyTurn)
        float was = MathHelper.wrapDegrees(out.get(Bone.ROOT, Pose.YAW));
        out.set(Bone.ROOT, Pose.YAW, MathHelper.lerp(w, was, yaw));
    }

    private static void elbow(Pose out, Move m, float load, float hit, float past, float o, float big, boolean right, Vector3f aim) {
        square(out, m, load, -o * 28);
        square(out, m, hit, o * (30 + 14 * past));
        if (load > 0) DefenceForm.body(out, load, o * 1.6f, 2.6f * big, 1.2f, 0, o * 4, 8, o * 9, -o * 34, 1.8f);
        if (hit > 0) DefenceForm.body(out, hit, -o * 0.8f, 2.4f * big, -4.6f, 7, -o * 4, 10, -o * 9, o * (m.turns() ? 14 : 40 + 14 * past), 2.4f);
        head(out, o, load, hit);
        home(out, right, o, Math.max(load, hit));

        Matrix4f frame = Animator.armFrame(out);
        Vector3f from = frame.transformPosition(new Vector3f(right ? -5 : 5, 2, 0));
        Vector3f guard = new Vector3f(Ragdoll.joints(out)[right ? Ragdoll.RH : Ragdoll.LH]);
        // The point of it: back and high beside them, round level from the side, in and across the jaw.
        Vector3f back = new Vector3f(o, -0.35f, 0.75f), side = new Vector3f(o * 1.1f, -0.25f, -0.55f), in = new Vector3f(-o * (0.12f + 0.55f * past), -0.18f, -1);
        float a = (1 - hit) * (1 - hit), b = 2 * (1 - hit) * hit, e = hit * hit;
        Vector3f point = hit > 0 ? back.mul(a).add(side.mul(b)).add(in.mul(e)) : back;
        point.normalize();
        // Folded shut: the fist lies in by the chest, off the line the elbow goes along.
        Vector3f fold = new Vector3f(from).add(new Vector3f(point).mul(1.6f)).add(-o * 3.4f, 0.6f, -0.8f);
        Vector3f fist = guard.lerp(fold, smooth(Math.min(1, Math.max(load, hit) * 1.5f)));
        Animator.reach(out, right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM,
            new Vector3f(right ? -5 : 5, 2, 0), fist, frame.invert(), 1, point);
    }

    private static void knee(Pose out, Move m, float load, float hit, float o, boolean right) {
        square(out, m, load, -o * 14);
        square(out, m, hit, o * 30); // the hip on that side goes in with it
        if (load > 0) DefenceForm.body(out, load, 0, 2.6f, 0.6f, 6, 0, 14, 0, -o * 14, 1);
        if (hit > 0) DefenceForm.body(out, hit, -o * 0.8f, -1.1f, -5.4f, -16, -o * 5, 4, -o * 5, o * 10, 0);
        out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + 10 * hit - 6 * load);
        // Both hands out for the back of their neck, then torn down past the hip as the knee comes up between them.
        for (int i = 0; i < 2; i++) {
            boolean r = i == 0;
            float q = r ? -1 : 1, up = r == right ? 14 : 0;
            Bone arm = r ? Bone.RIGHT_ARM : Bone.LEFT_ARM, fore = r ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM;
            Fluid.toward(out, arm, load, -98, -q * 10, 0);
            Fluid.toward(out, fore, load, 26, 0, 0);
            Fluid.toward(out, arm, hit, 10 + up, -q * 6, -q * 16);
            Fluid.toward(out, fore, hit, 74, 0, 0);
        }
        Fluid.toward(out, right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, Math.max(hit, 0), -112, o * 4, 0);
        Fluid.toward(out, right ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN, smooth(Math.min(1, hit * 1.6f)), 122, 0, 0);
    }

    /** The back bent like a bow with both fists clasped up behind the head, then the whole of it snapped shut on them. */
    private static void smash(Pose out, float load, float hit, float past) {
        Fluid.toward(out, Bone.ROOT, load, -20, 0, 0);
        Fluid.toward(out, Bone.CHEST, load, -30, 0, 0);
        Fluid.toward(out, Bone.ROOT, hit, 26, 0, 0);
        Fluid.toward(out, Bone.CHEST, hit, 34 + 16 * past, 0, 0);
        out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + 26 * load - 30 * hit);
        for (int i = 0; i < 2; i++) {
            float q = i == 0 ? -1 : 1;
            Bone arm = i == 0 ? Bone.RIGHT_ARM : Bone.LEFT_ARM, fore = i == 0 ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM;
            Fluid.toward(out, arm, load, -168, -q * 14, 0);
            Fluid.toward(out, fore, load, 62, 0, 0);
            Fluid.toward(out, arm, hit, -88 + 26 * past, -q * 21, 0); // (wrists together, arms straight: a hammer, not two fists)
            Fluid.toward(out, fore, hit, 4, 0, 0);
            Bone leg = i == 0 ? Bone.RIGHT_LEG : Bone.LEFT_LEG, shin = i == 0 ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN;
            Fluid.toward(out, leg, load, 34, 0, -q * 5); // the heels up behind with the bow, then thrown forward under it
            Fluid.toward(out, shin, load, 78, 0, 0);
            Fluid.toward(out, leg, hit, -52 + 14 * i, 0, -q * 4);
            Fluid.toward(out, shin, hit, 58, 0, 0);
        }
    }

    /** An axe kick: laid back under a straight leg gone right up past the head, then folded forward over it as it comes down. */
    private static void heel(Pose out, float load, float hit, float past, float o, boolean right) {
        Fluid.toward(out, Bone.ROOT, load, -30, 0, -o * 8);
        Fluid.toward(out, Bone.CHEST, load, -14, 0, 0);
        Fluid.toward(out, Bone.ROOT, hit, 8 + 14 * past, 0, -o * 6);
        Fluid.toward(out, Bone.CHEST, hit, 22 + 10 * past, 0, 0);
        Bone leg = right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, shin = right ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN;
        Bone sLeg = right ? Bone.LEFT_LEG : Bone.RIGHT_LEG, sShin = right ? Bone.LEFT_SHIN : Bone.RIGHT_SHIN;
        Fluid.toward(out, leg, load, -142, 0, o * 3);
        Fluid.toward(out, shin, load, 3, 0, 0);
        Fluid.toward(out, leg, hit, -98 + 34 * past, 0, o * 2);
        Fluid.toward(out, shin, hit, 2, 0, 0);
        float w = Math.max(load, hit);
        Fluid.toward(out, sLeg, w, 14 - 40 * hit, 0, 0); // the other tucked up under it
        Fluid.toward(out, sShin, w, 84, 0, 0);
        for (int i = 0; i < 2; i++) { // flung out wide, and swept back behind as it drops
            float q = i == 0 ? -1 : 1;
            Bone arm = i == 0 ? Bone.RIGHT_ARM : Bone.LEFT_ARM, fore = i == 0 ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM;
            Fluid.toward(out, arm, load, -40, 0, -q * 72);
            Fluid.toward(out, arm, hit, 46, 0, -q * 40);
            Fluid.toward(out, fore, w, 14, 0, 0);
        }
    }

    private static void palm(Pose out, Move m, float load, float hit, float past, float o, float big, boolean right, Vector3f aim) {
        boolean both = Fight.whirlwind(m) && m.heavy(); // the tempest palm: the two of them together
        square(out, m, load, -o * (both ? 10 : 30));
        square(out, m, hit, o * (both ? 0 : 26));
        if (load > 0) DefenceForm.body(out, load, both ? 0 : o * 1.4f, 3 * big, 2.2f, 4, 0, 10, both ? 0 : o * 7, both ? 0 : -o * 32, 2);
        if (hit > 0) DefenceForm.body(out, hit, both ? 0 : -o * 0.6f, 3.2f * big + past, -5.2f * big, 13, 0, both ? 10 : 7, both ? 0 : -o * 4, both ? 0 : o * (34 + 6 * past), 2.8f);
        head(out, o, both ? 0 : load, both ? 0 : hit);
        for (int i = 0; i < 2; i++) {
            boolean r = i == 0 ? right : !right, strikes = i == 0 || both;
            float q = r ? -1 : 1;
            Bone arm = r ? Bone.RIGHT_ARM : Bone.LEFT_ARM, fore = r ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM;
            Vector3f shoulder = new Vector3f(q * 5, 2, 0);
            Matrix4f frame = Animator.armFrame(out);
            Vector3f from = frame.transformPosition(new Vector3f(shoulder)), guard = new Vector3f(Ragdoll.joints(out)[r ? Ragdoll.RH : Ragdoll.LH]);
            Vector3f hip = new Vector3f(from).add(q * 1.5f, 6.2f, 1.6f); // cocked at the ribs, the elbow behind
            Vector3f fist;
            if (strikes) {
                fist = guard.lerp(hip, load);
                if (hit > 0) {
                    Vector3f line = new Vector3f(aim).add(both ? q * 2.6f : 0, 0, 0).sub(from);
                    line.y = MathHelper.clamp(line.y, -4, 4);
                    if (line.lengthSquared() < 1) line.set(0, 0, -1);
                    fist.lerp(new Vector3f(from).add(line.normalize().mul(11.9f)), hit);
                }
            } else { // out in front of them first, then torn back to the hip against it
                fist = guard.lerp(new Vector3f(from).add(-q * 1.5f, 0.5f, -9.5f), load).lerp(hip, smooth(hit));
            }
            Animator.reach(out, arm, fore, shoulder, fist, frame.invert(), 1, new Vector3f(q * 0.5f, 0.8f, 0.5f));
        }
    }

    /** The eyes stay on them, whichever way the shoulders have gone. */
    private static void head(Pose out, float o, float load, float hit) {
        out.set(Bone.HEAD, Pose.YAW, out.get(Bone.HEAD, Pose.YAW) + o * (18 * load - 16 * hit));
    }

    /** The other hand stays up by the jaw. */
    private static void home(Pose out, boolean right, float o, float w) {
        Fluid.toward(out, right ? Bone.LEFT_ARM : Bone.RIGHT_ARM, w, -62, o * 14, 0);
        Fluid.toward(out, right ? Bone.LEFT_FOREARM : Bone.RIGHT_FOREARM, w, 122, 0, 0);
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
