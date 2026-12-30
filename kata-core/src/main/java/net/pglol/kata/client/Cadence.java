package net.pglol.kata.client;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * How often the feet come down. Minecraft's own count of the legs' swing, slowed: long steps with the body's weight on
 * each, not many quick ones. Kept per body, so changing pace changes how fast the legs go, never where they are.
 */
public final class Cadence {
    private Cadence() {}

    /** Of Minecraft's own: the walk, the quick walk, the run. */
    static final float WALK = 0.8f, FAST = 0.74f, RUN = 0.8f;

    /** The run's, at this speed (blocks a second): the steps come a little slower while it's still building up. */
    static float run(float speed) {
        return RUN * (0.6f + 0.4f * Math.min(1, speed / 8.5f));
    }

    private static final Map<LivingEntity, float[]> AT = new WeakHashMap<>();

    /** Where the stride's got to (radians, a whole turn both feet), going on at this much of Minecraft's rate. */
    static float phase(LivingEntity e, float td, float rate) {
        float pos = e.limbAnimator.getPos(td) * 0.6662f;
        float[] a = AT.computeIfAbsent(e, k -> new float[] {pos, pos, 1});
        a[1] += (pos - a[0]) * rate;
        a[0] = pos;
        a[2] = rate;
        return a[1];
    }

    /** The same, going on as it last was. */
    static float phase(LivingEntity e, float td) {
        float[] a = AT.get(e);
        return phase(e, td, a == null ? WALK : a[2]);
    }

    /** The same, counted so that a foot comes down at every half turn (the rough run's steps come a little quicker). */
    public static float beat(PlayerEntity p, float td) {
        float a = phase(p, td);
        return Move.mode == Move.Mode.RUN && Look.of(p, Look.RUN) == Look.SCRAPPY ? a * MoveForm.QUICK : a;
    }
}
