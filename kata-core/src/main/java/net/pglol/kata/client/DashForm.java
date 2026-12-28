package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The dash, locked on: the body thrown low along the line it goes, a leg driven out behind it, eyes still on them.
 * Any of eight ways, the chest always to the opponent: in at them like a lunge, round them side on, or out of reach
 * leaning away with the hands up.
 */
final class DashForm {
    private DashForm() {}

    /** The first of the eight codes a dash is sent as (see KataNet.DODGE): straight at them, then round to the left. */
    static final int CODE = 5, WAYS = 8;
    /** Out into it, let go of, and back on the feet (seconds). */
    private static final float IN = 0.055f, HELD = 0.17f, OUT = 0.42f;

    static boolean is(int code) {
        return code >= CODE && code < CODE + WAYS;
    }

    static float weight(float s) {
        return s < 0 || s > OUT ? 0 : s < IN ? MoveForm.ease(s / IN) : s < HELD ? 1 : 1 - MoveForm.ease((s - HELD) / (OUT - HELD));
    }

    static void pose(Pose out, int way, float s) {
        float w = weight(s);
        if (w <= 0) return;
        float a = way * MathHelper.PI / 4, left = MathHelper.sin(a), fwd = MathHelper.cos(a);
        float in = Math.max(0, fwd), back = Math.max(0, -fwd), side = Math.abs(left), sd = Math.signum(left);
        // Skidding out of it: the lean goes the other way for a moment, the front foot catching the ground.
        float brake = s > HELD ? MathHelper.sin(MathHelper.PI * MathHelper.clamp((s - HELD) / (OUT - HELD), 0, 1)) : 0;
        // The leg that reaches (the one on the side they go to; going straight, the right) and the one that drives.
        boolean lead = sd > 0.3f; // the left one
        Bone reach = lead ? Bone.LEFT_LEG : Bone.RIGHT_LEG, drive = lead ? Bone.RIGHT_LEG : Bone.LEFT_LEG;
        Bone reachK = lead ? Bone.LEFT_SHIN : Bone.RIGHT_SHIN, driveK = lead ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN;
        // (A leg's roll: positive takes the foot to its right.)
        Fluid.toward(out, reach, w, -104 * in + 6 * back - 34 * side, 0, -sd * 30 * side);
        Fluid.toward(out, reachK, w, 78 * in + 52 * back + 52 * side, 0, 0);
        Fluid.toward(out, drive, w, 26 * in - 50 * back - 6 * side, 0, sd * 40 * side);
        Fluid.toward(out, driveK, w, 16 * in + 14 * back + 8 * side, 0, 0);
        // Hands: swept back behind going in, up in front coming out, the far one trailing going round.
        Bone nearA = sd > 0 ? Bone.LEFT_ARM : Bone.RIGHT_ARM, farA = sd > 0 ? Bone.RIGHT_ARM : Bone.LEFT_ARM;
        float out1 = nearA == Bone.LEFT_ARM ? -1 : 1;
        Fluid.toward(out, nearA, w * 0.9f, 62 * in - 78 * back - 58 * side, 0, out1 * (16 - 6 * back));
        Fluid.toward(out, farA, w * 0.9f, 66 * in - 70 * back + 8 * side, 0, -out1 * (16 + 46 * side));
        Fluid.toward(out, nearA == Bone.LEFT_ARM ? Bone.LEFT_FOREARM : Bone.RIGHT_FOREARM, w * 0.9f, 14 * in + 96 * back + 92 * side, 0, 0);
        Fluid.toward(out, farA == Bone.LEFT_ARM ? Bone.LEFT_FOREARM : Bone.RIGHT_FOREARM, w * 0.9f, 14 * in + 104 * back + 24 * side, 0, 0);
        Fluid.toward(out, Bone.CHEST, w, 16 * in + 12 * back + 10 * side, 0, sd * 8 * side);
        // The whole of it thrown that way, about the waist.
        float lean = (15 + 23 * in + 13 * side) * w * (1 - 0.8f * brake);
        Fight.tipAboutWaist(out, new Vector3f(fwd, 0, left), lean);
        out.headFollow = 0;
        out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) - 4 * in * w);
        ground(out, w, 0.6f * (1 - brake));
    }

    /** Down (or up) until the lower foot is on the floor, skimming it by a little. */
    static void ground(Pose out, float w, float skim) {
        Vector3f[] j = Ragdoll.joints(out);
        float low = Math.max(j[Ragdoll.RF].y, j[Ragdoll.LF].y);
        out.offset[1] += (REST - skim - low) * w;
    }

    /** Where a foot is, standing (the model's down). */
    static final float REST = Ragdoll.joints(new Pose())[Ragdoll.RF].y;
}
