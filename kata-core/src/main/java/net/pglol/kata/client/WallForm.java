package net.pglol.kata.client;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Running on walls: along one, laid out from it with the sprint's own stride and a hand brushing it, nose up as the run
 * climbs and down as it falls away; and straight down one, the wall for a floor, arms streaming behind.
 * The feet are put on the wall wherever the stride has them, so they neither sink into it nor paddle in the air.
 */
final class WallForm {
    private WallForm() {}

    /** The first code of a run down a wall (sixteen: which way the wall faces). */
    static final int DOWN = 96;
    private static final float GAP = 5.2f; // from the middle of the body to the wall, in the model's pixels

    static boolean down(int code) {
        return code >= DOWN && code < DOWN + 16;
    }

    /** Any of the ways of being on a wall or thrown off one that end early (see KataNet.AIR_END). */
    static boolean held(int code) {
        return code >= 32 && code < 80 || down(code);
    }

    /** On the wall itself: clinging, running along it or down it. */
    static boolean on(int code) {
        return code >= 32 && code < 64 || down(code);
    }

    static void pose(LivingEntity e, int idx, boolean down, float s, Pose out) {
        if (s > (down ? 8 : 1.9f) || e.isOnGround() && s > 0.1f) return;
        if (e instanceof PlayerEntity pe && Parkour.view(pe).mode() != Parkour.Mode.NONE) return;
        float w = MoveForm.ease(s / (down ? 0.2f : 0.12f));
        double ang = idx * Math.PI / 8;
        float nx = (float) Math.cos(ang), nz = (float) Math.sin(ang); // out of the wall, in the world
        double by = Math.toRadians(e.bodyYaw);
        float fx = (float) -Math.sin(by), fz = (float) Math.cos(by), lx = fz, lz = -fx;
        // Which way the body runs: along the wall the way it's going (or looking), or straight out from it, tipped right over.
        double vx = e.getX() - e.prevX, vz = e.getZ() - e.prevZ;
        float tx = -nz, tz = nx;
        double go = vx * tx + vz * tz;
        if (Math.abs(go) < 0.05) go = fx * tx + fz * tz;
        if (go < 0) {
            tx = -tx;
            tz = -tz;
        }
        if (down) {
            tx = nx;
            tz = nz;
        }
        float yaw = (float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(-tx, tz)) - e.bodyYaw);
        float ox = nx * lx + nz * lz, oz = -(nx * fx + nz * fz); // out of the wall, in the model (left +x, forward -z)
        boolean wallLeft = !down && tz * nx - tx * nz < 0; // (the wall is on its left hand)

        float u = s * (down ? 2.9f : 2.45f), swing = MathHelper.sin(u * MathHelper.PI * 2);
        float[] r = MoveForm.stride(u), l = MoveForm.stride(u + 0.5f);
        float reach = down ? 0.9f : 1;
        Fluid.toward(out, Bone.RIGHT_LEG, w, r[0] * reach, 0, 0);
        Fluid.toward(out, Bone.LEFT_LEG, w, l[0] * reach, 0, 0);
        Fluid.toward(out, Bone.RIGHT_SHIN, w, r[1], 0, 0);
        Fluid.toward(out, Bone.LEFT_SHIN, w, l[1], 0, 0);
        Fluid.toward(out, Bone.CHEST, w, down ? 10 : 12, swing * 9, 0);
        // Both arms streaming back; along a wall, the near hand held out to brush it.
        float flap = 7 * MathHelper.sin(u * MathHelper.PI * 4 + 0.8f);
        arm(out, true, w, 66 + 10 * swing, 20 + flap, 14);
        arm(out, false, w, 66 - 10 * swing, 20 + flap, 14);
        if (!down) arm(out, !wallLeft, w, 16 + 10 * swing, 42, 10);
        // Nose up while it climbs, over the top of the arc, down as it falls away.
        float climb = down ? 0 : 13 * (1 - s / 0.62f);
        Quaternionf q = new Quaternionf().rotationAxis((float) Math.toRadians(down ? 80 : 44), new Vector3f(-oz, 0, ox).normalize());
        q.mul(new Quaternionf().rotationY((float) Math.toRadians(yaw)));
        if (!down) q.premul(new Quaternionf().rotationAxis((float) Math.toRadians(wallLeft ? climb : -climb), new Vector3f(ox, 0, oz).normalize()));
        q.mul(new Quaternionf().rotationX((float) Math.toRadians(down ? 6 : 10)));
        Quaternionf was = Fluid.rot(out, Bone.ROOT), now = new Quaternionf(was).slerp(q, w);
        Vector3f a = was.transform(new Vector3f(0, -12, 0)), b = now.transform(new Vector3f(0, -12, 0));
        for (int i = 0; i < 3; i++) out.offset[i] += a.get(i) - b.get(i);
        Fluid.write(out, Bone.ROOT, now, 0, yaw, 0);
        out.headFollow = w;
        // (The head's laid over with the body: their look's taken back out of it, or it would be bent double.)
        out.set(Bone.HEAD, Pose.PITCH, MathHelper.lerp(w, out.get(Bone.HEAD, Pose.PITCH), down ? -e.getPitch() - 12 : -8));
        // Feet on the wall.
        Vector3f[] j = Ragdoll.joints(out);
        float deep = Math.max(-(j[Ragdoll.RF].x * ox + j[Ragdoll.RF].z * oz), -(j[Ragdoll.LF].x * ox + j[Ragdoll.LF].z * oz));
        float push = (deep - GAP) * w;
        out.offset[0] += ox * push;
        out.offset[2] += oz * push;
    }

    private static void arm(Pose out, boolean right, float w, float pitch, float away, float elbow) {
        Fluid.toward(out, right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, w, pitch, 0, right ? away : -away);
        Fluid.toward(out, right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, w, elbow, 0, 0);
    }
}
