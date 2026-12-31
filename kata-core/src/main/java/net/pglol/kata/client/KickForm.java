package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Fighting;
import net.pglol.kata.Fighting.Move;
import net.pglol.kata.Fighting.Path;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The body behind a kick thrown from the ground, for anyone throwing one (players and dummies alike).
 *
 * A kick reads as a kick when the head, the back and the leg make one line through the target: the body tips away
 * over the standing leg as the leg goes out, the pelvis turned the way that kick needs it (square for a front kick,
 * side on for a side kick, rolled over for a roundhouse), the standing foot planted where it was. An upright body
 * with a leg held out of its side pokes; it doesn't hit.
 */
final class KickForm {
    private KickForm() {
    }

    private static final float LEG = 11.9f;

    /**
     * A kick's shape at full extension. tip: how far the hips tip away from the target, back: how much further the
     * back does (degrees); hips, shoulders: how far each is turned from facing the target, the kicking side leading;
     * drive: how far the hips push in behind it (pixels); low, high: the leg's line above level (degrees).
     */
    private record Shape(float tip, float back, float hips, float shoulders, float drive, float low, float high) { }

    /** How far down over the standing leg a takedown goes (pixels). */
    private static float crouch(String t) {
        return t == null ? 0 : switch (t) { case "ankle" -> 3.5f; case "hook" -> 4.5f; case "reap" -> 2.5f; case "scissor" -> 7; case "whirl" -> 8; default -> 7; };
    }

    /** How close a takedown wants to be in (blocks). */
    static double close(Move m) {
        return switch (Fighting.takedown(m)) { case "reap" -> 0.85; case "ankle", "hook" -> 1.0; default -> 1.1; };
    }

    private static Shape takedown(String t) {
        return switch (t) {
            case "ankle" -> new Shape(14, 6, 48, 16, 3, -38, -30); // the sole along the floor into their ankle, still nearly upright
            case "hook" -> new Shape(26, 14, 104, 60, 3.5f, -34, -26); // turned past side on, the heel round behind theirs
            case "reap" -> new Shape(-12, -14, 14, -10, 5.5f, -46, -36); // chest to chest, the leg through behind their knee, and they're pushed over it
            case "scissor" -> new Shape(58, 10, 88, 74, 5, -16, -6); // laid right out on a hand, the legs either side of theirs
            case "whirl" -> new Shape(30, 8, 72, 40, 3, -24, -16);
            default -> new Shape(26, 10, 66, 30, 3, -26, -18);
        };
    }

    private static Shape shape(Move m) {
        boolean h = m.heavy();
        if (Fighting.takedown(m) != null) return takedown(Fighting.takedown(m));
        if (Fight.whirlwind(m) && !m.turns()) switch (m.path()) { // Senpu's crescents: a straight leg swept up round over the head, the back laid right away from it
            case ROUNDHOUSE -> { return h ? new Shape(38, 30, 62, 20, 4, 40, 52) : new Shape(30, 26, 56, 16, 3, 36, 48); }
            case FRONT_KICK -> { return new Shape(32, 22, 26, 6, 3.5f, 48, 60); }
            default -> { }
        }
        return switch (m.path()) {
            case FRONT_KICK -> h ? new Shape(36, 34, 24, 10, 4.5f, 6, 14) : new Shape(24, 26, 18, 4, 3, 8, 16);
            case SIDE_KICK -> h ? new Shape(42, 36, 88, 70, 4.5f, 6, 14) : new Shape(36, 32, 84, 66, 3.5f, 6, 14);
            case ROUNDHOUSE -> h ? new Shape(34, 28, 84, 46, 3, 20, 32) : new Shape(28, 24, 78, 40, 2.5f, 18, 30);
            case LOW_KICK -> new Shape(12, 10, 50, 22, 2, -30, -22);
            case BACK_KICK -> h ? new Shape(40, 36, 180, 160, 3.5f, 6, 14) : new Shape(34, 30, 180, 160, 2.5f, 6, 14); // (back to them, looking round the kicking side)
            default -> null;
        };
    }

    /** Is this one of them: feet on the ground, not a flip, a hop or one of Senpu's own ways of moving? */
    static boolean fits(Move m) {
        return shape(m) != null && m.from() != Fighting.From.AIR && Fighting.flip(m) == 0 && !m.id().equals("tenkyaku:skyward_kick")
            && (m.turns() ? Fight.spinReach(m, true) != null : Fighting.hop(m) <= 0 && !m.id().equals("senpu:cyclone_kick"));
    }

    /** kk: 0 in the stance, 1 at full extension. on: how far to landing it is by the clock (0 after). aim: where it's thrown, in the model's own space. */
    static void pose(Pose out, Move m, float kk, float on, boolean right, Vector3f aim) {
        if (kk <= 0 && on <= 0) return;
        kk = Math.max(0, kk);
        Shape sh = shape(m);
        float side = right ? -1 : 1;
        Bone leg = right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, shin = right ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN;
        Bone sLeg = right ? Bone.LEFT_LEG : Bone.RIGHT_LEG, sShin = right ? Bone.LEFT_SHIN : Bone.RIGHT_SHIN;
        Vector3f hip = new Vector3f(1.9f * side, 12, 0), sHip = new Vector3f(-1.9f * side, 12, 0);
        Vector3f[] was = Ragdoll.joints(out);
        Vector3f rest = was[right ? Ragdoll.RF : Ragdoll.LF], planted = was[right ? Ragdoll.LF : Ragdoll.RF], pelvis = was[Ragdoll.PELVIS];
        Quaternionf root = rot(out, Bone.ROOT), chest = new Quaternionf(root).mul(rot(out, Bone.CHEST));

        // Which way it goes, flat: at them; a spinning one goes wherever the turn has brought its line.
        Vector3f flat;
        if (m.turns()) flat = root.transform(new Vector3f(Fight.spinReach(m, right)).sub(hip));
        else flat = new Vector3f(aim);
        flat.y = 0;
        if (flat.lengthSquared() < 1e-3f) flat.set(0, 0, -1);
        flat.normalize();
        float face = (float) Math.toDegrees(Math.atan2(-flat.x, -flat.z));

        // The body goes over with the leg: gathered as the knee comes up, all the way there as it snaps out.
        float w = smooth(Math.min(1, on > 0 ? kk / 0.75f : kk)); // (and back with it, from the moment it lets go)
        if (m.turns()) w = Math.max(w, smooth(MathHelper.clamp((on - 0.4f) / 0.6f, 0, 1))); // (going over on the way round, not all at once at the end of it)
        Vector3f over = new Vector3f(0, -1, 0).cross(new Vector3f(flat).negate()).normalize();
        // (Turned first, then leaned: done as one blend, a body that starts with its back to them goes over sideways.)
        if (!m.turns()) {
            // (The hips start round the moment it's thrown, over the standing foot, and bring the leg with them: left to
            // the leg, all of the turn came in the last two frames, a snap.)
            float turn = Math.max(w, smooth(Math.min(1, on / 0.92f)));
            blend(root, tilt(new Vector3f(0, 1, 0), face + side * sh.hips), turn);
            blend(chest, tilt(new Vector3f(0, 1, 0), face + side * sh.shoulders), turn);
        }
        root.premul(tilt(over, sh.tip * w));
        chest.premul(tilt(over, (sh.tip + sh.back) * w));

        // The hips pushed in behind it, and low enough for the standing foot to stay where it is.
        Vector3f at = new Vector3f(pelvis).add(new Vector3f(flat).mul(sh.drive * w));
        Vector3f standing = root.transform(new Vector3f(sHip.x, 0, 0)).add(at);
        Vector3f foot = new Vector3f(planted);
        foot.y = MathHelper.lerp(w, foot.y, 24);
        float dx = foot.x - standing.x, dz = foot.z - standing.z, far = (float) Math.sqrt(dx * dx + dz * dz), reach = 5.5f;
        if (far > reach) {
            foot.x = standing.x + dx * reach / far;
            foot.z = standing.z + dz * reach / far;
            far = reach;
        }
        float tall = (float) Math.sqrt(11.6f * 11.6f - far * far), drop = foot.y - standing.y - tall;
        boolean fly = Fighting.hop(m) > 0; // thrown off the floor: nothing to stand on
        if (fly) at.y -= 2 * w;
        else if (drop > 0) at.y += drop * Math.min(1, Math.max(w, on) * 2);
        String down = Fighting.takedown(m);
        float sunk = down == null ? 0 : smooth(Math.min(1, Math.max(on * 1.5f, kk * 1.3f)));
        if (down != null) at.y = Math.min(20.5f, Math.max(at.y, pelvis.y) + crouch(down) * sunk);
        Vector3f lift = root.transform(new Vector3f(0, 12 - Rig.FEET_Y, 0));
        out.offset[0] = at.x - lift.x;
        out.offset[1] = at.y - Rig.FEET_Y - lift.y;
        out.offset[2] = at.z - lift.z;
        put(out, Bone.ROOT, root);
        put(out, Bone.CHEST, new Quaternionf(root).conjugate().mul(chest));

        // The leg: from the floor, the knee up and the foot tucked, then out straight along the line.
        Matrix4f frame = Ragdoll.rootFrame(out), inv = new Matrix4f(frame).invert();
        Vector3f from = frame.transformPosition(new Vector3f(hip));
        float up = m.turns() ? fly ? 0 : (sh.low + sh.high) / 2 // (off the floor already: level, into the chest, not over the head)
            : MathHelper.clamp((float) Math.toDegrees(Math.atan2(from.y - aim.y, Math.max(10, Math.hypot(aim.x - from.x, aim.z - from.z)))), sh.low, sh.high);
        float cu = MathHelper.cos((float) Math.toRadians(up)), su = MathHelper.sin((float) Math.toRadians(up));
        Vector3f end = new Vector3f(from).add(flat.x * cu * LEG, -su * LEG, flat.z * cu * LEG);
        Vector3f wide = new Quaternionf().rotationY((float) Math.toRadians(face)).transform(new Vector3f(side, 0, 0)); // the kicking side
        boolean round = !m.turns() && (m.path() == Path.ROUNDHOUSE || m.path() == Path.LOW_KICK);
        Vector3f tucked = new Vector3f(from);
        if (round) tucked.add(new Vector3f(wide).mul(5)).add(new Vector3f(flat).mul(-1.5f)).add(0, m.path() == Path.LOW_KICK ? 5 : 1.5f, 0);
        else tucked.add(new Vector3f(flat).mul(m.path() == Path.BACK_KICK ? -3 : 3)).add(0, 3, 0); // (a back kick's knee comes up in front of it)
        Vector3f at2;
        if (kk < 0.4f) at2 = new Vector3f(rest).lerp(tucked, smooth(kk / 0.4f));
        else {
            // Straight well before the end and still straight well after it (a leg a hair short of its length is
            // already bent 30 degrees at the knee): it snaps out, stays locked, and folds once the body lets go.
            float x = 1 - Math.min(1, (kk - 0.4f) / 0.4f);
            x = 1 - x * x;
            if (round) {
                // Whipped round, not pushed: the foot swings in from the side and through.
                Vector3f swing = new Vector3f(from).add(new Vector3f(wide).mul(9)).add(new Vector3f(flat).mul(7)).add(0, -su * 8, 0);
                float a = (1 - x) * (1 - x), b = 2 * (1 - x) * x, c = x * x;
                at2 = tucked.mul(a).add(swing.mul(b)).add(new Vector3f(end).mul(c));
            } else at2 = tucked.lerp(end, x);
        }
        Vector3f knee = switch (m.path()) {
            case ROUNDHOUSE -> m.turns() ? new Vector3f(side, -0.2f, -0.4f) : new Vector3f(side * 0.4f, -0.3f, -1);
            case LOW_KICK -> new Vector3f(side * 0.4f, 0, -1);
            case SIDE_KICK -> new Vector3f(side * 0.25f, -0.45f, -1);
            case BACK_KICK -> new Vector3f(0, 1, 0.3f);
            default -> new Vector3f(side * 0.15f, 0, -1);
        };
        Animator.kickLeg(out, leg, shin, hip, at2, inv, 1, knee);
        if ("scissor".equals(down)) {
            // The under leg goes in too, along the floor, the other side of their ankles.
            Vector3f base = frame.transformPosition(new Vector3f(sHip)), under = new Vector3f(base).add(new Vector3f(flat).mul(LEG)).add(new Vector3f(wide).mul(-3));
            under.y = 23;
            Animator.kickLeg(out, sLeg, sShin, sHip, new Vector3f(foot).lerp(under, smooth(MathHelper.clamp((kk - 0.3f) / 0.5f, 0, 1))), inv, 1, new Vector3f(0, -1, -0.4f));
        } else if (fly) {
            Fluid.toward(out, sLeg, w, -78, 0, -side * 6); // the other knee drawn up tight under it
            Fluid.toward(out, sShin, w, 116, 0, 0);
        } else Animator.kickLeg(out, sLeg, sShin, sHip, foot, inv, Math.min(1, Math.max(w, on) * 3), new Vector3f(-side * 0.2f, 0, -1));

        // The arm on the kicking side thrown down and back against it; the other stays up.
        Bone arm = right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, fore = right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM;
        Fluid.toward(out, arm, w, 40, 0, -side * 34);
        Fluid.toward(out, fore, w, 22, 0, 0);
        if (down != null) {
            if (down.equals("reap")) {
                // Both hands into their chest as the leg goes: they've nothing to step back on.
                Vector3f c = new Vector3f(at).add(new Vector3f(flat).mul(15.5f)).add(0, -9.5f, 0);
                for (boolean r : new boolean[] {true, false}) {
                    Vector3f now = Ragdoll.joints(out)[r ? Ragdoll.RH : Ragdoll.LH], to = new Vector3f(c).add(new Vector3f(wide).mul((r == right ? 1 : -1) * 2.4f));
                    Grip.handTo(out, r, now.lerp(to, smooth(kk)), new Vector3f(r ? -1 : 1, 0.7f, 0.3f));
                }
            } else if (!down.equals("ankle")) {
                // Down on the far hand, the weight on it; the near one thrown back against the leg.
                Vector3f floor = new Vector3f(at).add(new Vector3f(flat).mul(down.equals("hook") ? -7 : -10)).add(new Vector3f(wide).mul(-3.5f));
                floor.y = 23.4f;
                Vector3f now = Ragdoll.joints(out)[right ? Ragdoll.LH : Ragdoll.RH];
                Grip.handTo(out, !right, now.lerp(floor, down.equals("hook") ? 0.5f * sunk : sunk), new Vector3f(right ? 1 : -1, 0.2f, 0.8f));
            }
            // The whirl: once right round on the way in, low, the leg coming out of the turn into them.
            if (down.equals("whirl") && on > 0 && on < 1) Fight.tipAboutWaist(out, new Vector3f(0, 1, 0), side * 360 * smooth(on));
            return;
        }
        if (Fight.whirlwind(m)) { // Senpu: both arms flung out wide, like wings
            Fluid.toward(out, Bone.RIGHT_ARM, w, -14, 0, 74);
            Fluid.toward(out, Bone.LEFT_ARM, w, -14, 0, -74);
            Fluid.toward(out, Bone.RIGHT_FOREARM, w, 10, 0, 0);
            Fluid.toward(out, Bone.LEFT_FOREARM, w, 10, 0, 0);
        }
    }

    private static float smooth(float x) {
        return x * x * (3 - 2 * x);
    }

    private static Quaternionf tilt(Vector3f axis, float deg) {
        return new Quaternionf().rotationAxis((float) Math.toRadians(deg), axis);
    }

    private static void blend(Quaternionf q, Quaternionf to, float w) {
        if (q.dot(to) < 0) to.mul(-1);
        q.slerp(to, w);
    }

    private static Quaternionf rot(Pose p, Bone b) {
        return new Quaternionf().rotationZYX(p.rad(b, Pose.ROLL), p.rad(b, Pose.YAW), p.rad(b, Pose.PITCH));
    }

    private static void put(Pose p, Bone b, Quaternionf q) {
        Fluid.write(p, b, q, 0, p.get(b, Pose.YAW), 0); // (upright numbers even with its back turned)
    }
}
