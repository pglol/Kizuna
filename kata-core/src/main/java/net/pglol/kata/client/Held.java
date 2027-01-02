package net.pglol.kata.client;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** For something held in the hands by an addon (api KataClientApi): where the chest is, a hand put to a place, and the model's points in the world. */
public final class Held {
    private Held() {}

    public static Matrix4f chest(Pose out) {
        return Animator.armFrame(out);
    }

    public static void hand(Pose out, boolean right, Vector3f to, float w, Vector3f pole) {
        Animator.reach(out, right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, new Vector3f(right ? -5 : 5, 2, 0), to, new Matrix4f(), w, pole);
    }

    private static float yaw(LivingEntity e, float td) {
        return MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw);
    }

    public static Vector3f model(LivingEntity e, float td, Vec3d at) {
        float was = Animator.sized(e);
        Vector3f v = Animator.toModel(at, e.getLerpedPos(td), yaw(e, td));
        Animator.size = was;
        return v;
    }

    public static Vec3d world(LivingEntity e, float td, Vector3f at) {
        float was = Animator.sized(e);
        Vec3d v = Ragdoll.toWorld(at, e.getLerpedPos(td), yaw(e, td));
        Animator.size = was;
        return v;
    }
}
