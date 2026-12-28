package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;

/**
 * How a slam and a throw look to the ones in them: the view drawn back as the body goes up, held wide while it
 * hits, home after; wider again for the second straight after the first; and a throw off the back of a slam
 * whipped after the body, the air torn out behind it. Every body thrown hard draws a little wind.
 */
final class SlamCam {
    private SlamCam() {}

    private static long at;
    private static float far, wide, out, hold, home;
    /** Bodies in the air off a throw, drawing wind: until when, and when the next strand comes away. */
    private static final Map<Integer, long[]> FLYING = new HashMap<>();

    private static void go(float blocks, float open, float rise, float stay, float back) {
        // (From wherever the last one had got to: a second on top of the first only ever opens further.)
        float now = k();
        from = now * far;
        fromWide = now * wide;
        at = System.nanoTime();
        far = blocks;
        wide = open;
        out = rise;
        hold = stay;
        home = back;
    }

    private static float from, fromWide;

    static void slam(boolean again) {
        if (again) go(3.6f, 0.17f, 0.42f, 0.62f, 0.9f);
        else go(1.7f, 0.07f, 0.4f, 0.4f, 0.7f);
    }

    static void hurl(int body, boolean afterSlam) {
        if (afterSlam) go(3.0f, 0.24f, 0.16f, 0.5f, 0.9f);
        else go(1.3f, 0.11f, 0.2f, 0.3f, 0.8f);
        ImpactFrames.jolt(0, -3.2f, afterSlam ? 1.3f : 0.7f);
        if (afterSlam) Fight.slowDown();
        trail(body, afterSlam);
    }

    static void trail(int body, boolean afterSlam) {
        FLYING.put(body, new long[] {System.nanoTime() + 1_600_000_000L, 0, afterSlam ? 1 : 0});
        if (FLYING.size() > 32) FLYING.clear();
    }

    /** The body hits the ground: felt by whoever's near it. */
    static void landed(int by, int body, Vec3d where, boolean second) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        boolean mine = mc.player.getId() == by || mc.player.getId() == body;
        double d = mc.player.getPos().distanceTo(where);
        if (!mine && d > 12) return;
        float s = mine ? 1 : (float) (1 - d / 14);
        ImpactFrames.jolt(0, (second ? 7 : 4.5f) * s, second ? 1.5f : 1);
        if (mine) {
            Frames.from(new Vec3d(0, -1, 0));
            ImpactFrames.hit(where, second ? 1.5f : 0.8f, mc.player.getId() == by ? ImpactFrames.ATTACKER : ImpactFrames.VICTIM);
            if (second) Fight.slowDown();
        }
    }

    /** How much of it there is now (0..1): out quick and easing, held, home without a corner to it. */
    private static float k() {
        if (at == 0) return 0;
        float s = (System.nanoTime() - at) / 1e9f;
        if (s < out) {
            float u = s / out;
            return 1 - (1 - u) * (1 - u) * (1 - u);
        }
        float u = MathHelper.clamp((s - out - hold) / home, 0, 1);
        return 1 - u * u * u * (u * (u * 6 - 15) + 10);
    }

    private static float blend(float was, float now) {
        float s = (System.nanoTime() - at) / 1e9f;
        return at == 0 ? 0 : Math.max(now * k(), was * MathHelper.clamp(1 - s / 0.5f, 0, 1));
    }

    /** Blocks further back. */
    static float back() {
        return blend(from, far);
    }

    /** How much wider the view is. */
    static float open() {
        return 1 + blend(fromWide, wide);
    }

    static void tick(MinecraftClient mc) {
        if (mc.world == null) FLYING.clear();
        long now = System.nanoTime();
        for (var it = FLYING.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            long[] f = en.getValue();
            if (now > f[0] || !(mc.world.getEntityById(en.getKey()) instanceof LivingEntity e)) {
                it.remove();
                continue;
            }
            Ragdoll r = Ragdoll.of(e);
            if (r == null || r.pinHead != null) continue;
            Vec3d v = r.speed();
            if (f[1] == 0) { // it leaves the hand
                f[1] = 1;
                Wind.hurled(e, v.multiply(0.05), f[2] == 1);
            } else if (r.stuck > 0 || v.length() < 7) it.remove();
            else if (++f[1] % 4 == 0) Wind.wisp(e, v);
        }
    }
}
