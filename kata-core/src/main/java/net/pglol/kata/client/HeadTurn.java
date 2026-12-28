package net.pglol.kata.client;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * The head, from lying limp to looking at something again: brought round no faster than a neck does it, whatever the look
 * itself jumps to meanwhile (a fighter starting to stare at you, the body's facing changing under it). In force while
 * they get up and for a moment after; otherwise the head's only followed, so there's somewhere to start from.
 */
final class HeadTurn {
    private HeadTurn() {}

    private static final float RATE = 260, SOFT = 9, AFTER = 1.6f;

    private static final class Last {
        final Quaternionf q = new Quaternionf();
        long at, limp;
        boolean primed;
    }

    private static final Map<Integer, Last> LAST = new HashMap<>();

    /** The pose about to be drawn (over a body facing bodyYaw). limp: lying, its head the body's to throw about. */
    static void ease(LivingEntity p, float td, float bodyYaw, Pose out, boolean limp) {
        if (LAST.size() > 256) LAST.clear();
        long now = System.nanoTime();
        Last l = LAST.get(p.getId());
        if (l == null) {
            if (!limp) return; // (never been down: nothing to come back from)
            LAST.put(p.getId(), l = new Last());
        }
        if (limp) l.limp = now;
        else if ((now - l.limp) / 1e9f > AFTER) {
            LAST.remove(p.getId());
            return;
        }
        if (out.headFollow > 0) { // going over with the body (a roll): its own business
            l.primed = false;
            return;
        }
        float pitch = MathHelper.lerp(td, p.prevPitch, p.getPitch());
        float yaw = MathHelper.wrapDegrees(MathHelper.lerpAngleDegrees(td, p.prevHeadYaw, p.headYaw) - bodyYaw);
        float dt = (now - l.at) / 1e9f;
        Quaternionf frame = new Quaternionf().rotationY((float) Math.toRadians(bodyYaw));
        // As it would be drawn, against the world.
        Quaternionf want = new Quaternionf(frame).mul(new Quaternionf().rotationZYX(out.rad(Bone.HEAD, Pose.ROLL),
            (float) Math.toRadians(out.get(Bone.HEAD, Pose.YAW) + yaw), (float) Math.toRadians(out.get(Bone.HEAD, Pose.PITCH) + pitch)));
        l.at = now;
        if (limp || !l.primed || dt > 0.25f) {
            l.q.set(want);
            l.primed = true;
            return;
        }
        float dot = Math.min(1, Math.abs(l.q.dot(want))), apart = (float) Math.toDegrees(2 * Math.acos(dot));
        // Held to a neck's pace, let off again as the moment passes.
        float free = MathHelper.clamp(((now - l.limp) / 1e9f - AFTER * 0.6f) / (AFTER * 0.4f), 0, 1);
        float go = Math.min(apart * (1 - (float) Math.exp(-dt * SOFT)), RATE * dt);
        if (apart > 0.05f) l.q.slerp(want, MathHelper.lerp(free * free, go / apart, 1)).normalize();
        Vector3f e = net.pglol.kata.rig.Turns.angles(new Matrix3f().set(frame.conjugate().mul(l.q)));
        if (!Float.isFinite(e.x) || !Float.isFinite(e.y) || !Float.isFinite(e.z)) return;
        out.set(Bone.HEAD, MathHelper.wrapDegrees((float) Math.toDegrees(e.x) - pitch), MathHelper.wrapDegrees((float) Math.toDegrees(e.y) - yaw), (float) Math.toDegrees(e.z));
    }

    /** Forget how it was turning. */
    static void forget(int id) {
        LAST.remove(id);
    }
}
