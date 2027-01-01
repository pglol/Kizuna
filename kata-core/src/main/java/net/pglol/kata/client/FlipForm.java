package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Fighting;
import net.pglol.kata.Fighting.Move;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Vector3f;

/**
 * The kicks that go right over, drawn as an acrobat does them: a dip and a spring, the body opened out long at the
 * moment the kick lands (that's the picture you remember), gathered again to come down. Each is a handful of keyed
 * shapes, run through smoothly; the turn is the whole body's, about the waist.
 *  - back: a flash kick. The straight leg swept up through them as the body lays back and over it.
 *  - front: a somersault, opened out at the end into a heel dropped on them from above.
 *  - corkscrew: laid out flat on the air, spun round behind a straight leg whipped through them.
 */
final class FlipForm {
    private FlipForm() {
    }

    /** How far into the wind-up (of the time to contact) a flip leaves the ground: the dip comes first. */
    static float takeoff(Move m) {
        return Fighting.flip(m) == 1 ? 0.36f : 0.18f;
    }

    /**
     * The jump under it, for a body that isn't up there yet: someone else's place reaches you a few ticks behind their
     * move, so theirs turned over lying on the floor. Drawn at least as high as the jump is taking it (blocks up now: above).
     */
    static void lift(Pose out, Move m, float s, float above) {
        float x = (s - takeoff(m) * m.contact()) / 0.52f;
        if (x <= 0 || x >= 1) return;
        out.offset[1] -= 16 * Math.max(0, 0.85f * 4 * x * (1 - x) - Math.max(0, above));
    }

    static void pose(Pose out, Move m, float s, boolean right) {
        float len = Math.max(0.1f, m.length()), u = MathHelper.clamp(s / len, 0, 1), c = MathHelper.clamp(m.contact() / len, 0.2f, 0.7f);
        float w = Math.min(smooth(u / 0.1f), 1 - smooth((u - 0.86f) / 0.14f));
        float side = right ? 1 : -1; // (the right leg's outward roll and yaw are +)
        switch (Fighting.flip(m)) {
            case 1 -> {
                float[] t = {0, 0.5f * c, c, c + 0.13f, 0.76f, 1};
                square(out, w, side * 14);
                leg(out, right, w, key(u, t, 0, 30, -82, -74, -28, -22), 0, side * 4, key(u, t, 10, 72, 2, 2, 44, 34));
                leg(out, !right, w, key(u, t, 0, -34, 6, 14, -44, -22), 0, -side * 6, key(u, t, 10, 62, 58, 66, 78, 34));
                arms(out, w, key(u, t, -40, 48, -118, -158, -74, -45), key(u, t, 6, 20, 44, 38, 44, 14), key(u, t, 80, 28, 14, 10, 40, 80));
                back(out, w, key(u, t, 0, 26, -16, -28, 20, 8), key(u, t, 0, -14, -8, -24, 0, 0));
                out.offset[1] -= key(u, t, 0, -3.5f, 2.5f, 7, 4, 0);
                Fight.tipAboutWaist(out, new Vector3f(1, 0, 0), -key(u, t, 0, -8, 52, 138, 292, 360));
            }
            case 2 -> {
                float[] t = {0, 0.2f * c, 0.52f * c, 0.82f * c, c, c + 0.13f, 1};
                square(out, w, side * 10);
                leg(out, right, w, key(u, t, 0, -56, -104, -132, -92, -44, -14), 0, side * 3, key(u, t, 10, 80, 124, 14, 2, 10, 20));
                leg(out, !right, w, key(u, t, 0, -52, -108, -72, 4, 24, 10), 0, -side * 4, key(u, t, 10, 84, 124, 92, 46, 58, 30));
                arms(out, w, key(u, t, -40, -140, -62, -70, -96, -28, -45), key(u, t, 6, 12, 10, 42, 54, 46, 12), key(u, t, 80, 20, 104, 40, 14, 30, 80));
                back(out, w, key(u, t, 0, 24, 46, 8, -8, 26, 6), key(u, t, 0, 8, 26, 0, 0, -16, 0));
                out.offset[1] -= key(u, t, 0, -2.5f, 3, 1, -2, -4, 0);
                Fight.tipAboutWaist(out, new Vector3f(1, 0, 0), key(u, t, 0, 16, 156, 304, 358, 360, 360));
            }
            case 3 -> {
                float[] t = {0, 0.5f * c, c, c + 0.15f, 0.8f, 1};
                boolean tall = m.id().endsWith("kick_540"); // (stood taller through it, the other knee drawn up first)
                leg(out, right, w, key(u, t, 0, 24, -88, -80, -30, -10), side * key(u, t, 0, 8, REACH, 50, 18, 0), side * key(u, t, 5, 26, 4, 8, 14, 5), key(u, t, 10, 56, 2, 3, 42, 16));
                if (tall) leg(out, !right, w, key(u, t, 0, -98, -58, -34, -20, 0), 0, -side * 8, key(u, t, 10, 112, 104, 84, 50, 16));
                else leg(out, !right, w, key(u, t, 0, -22, 24, 30, 8, 0), 0, -side * key(u, t, 5, 8, 20, 18, 10, 5), key(u, t, 10, 50, 8, 16, 46, 16));
                arms(out, w, key(u, t, -40, 14, -18, -22, -34, -45), key(u, t, 6, 42, 82, 86, 50, 12), key(u, t, 80, 34, 8, 8, 34, 80));
                back(out, w, key(u, t, 0, 20, -14, -18, 2, 0), key(u, t, 0, 0, -8, -8, 0, 0));
                out.offset[1] -= key(u, t, 0, 0, 2, 4, 2, 0);
                float flat = tall ? 0.62f : 1;
                Fight.tipAboutWaist(out, new Vector3f(1, 0, 0), key(u, t, 0, 12, 4, 0, 0, 0));
                Fight.tipAboutWaist(out, new Vector3f(0, 0, 1), side * flat * key(u, t, 0, 18, 70, 74, 36, 0));
            }
            default -> { }
        }
    }

    /** How far out to its own side the corkscrew's leg points at contact (degrees): the body's turned this much short of them. */
    static final float REACH = 38;

    /** The hips brought round to face them (this many degrees off square). */
    private static void square(Pose out, float w, float yaw) {
        out.set(Bone.ROOT, Pose.YAW, MathHelper.lerp(w, MathHelper.wrapDegrees(out.get(Bone.ROOT, Pose.YAW)), yaw));
    }

    private static void leg(Pose out, boolean right, float w, float pitch, float yaw, float roll, float knee) {
        Fluid.toward(out, right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, w, pitch, yaw, roll);
        Fluid.toward(out, right ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN, w, Math.max(0, knee), 0, 0);
    }

    private static void arms(Pose out, float w, float pitch, float wide, float bend) {
        Fluid.toward(out, Bone.RIGHT_ARM, w, pitch, 0, wide);
        Fluid.toward(out, Bone.LEFT_ARM, w, pitch, 0, -wide);
        Fluid.toward(out, Bone.RIGHT_FOREARM, w, Math.max(0, bend), 0, 0);
        Fluid.toward(out, Bone.LEFT_FOREARM, w, Math.max(0, bend), 0, 0);
    }

    private static void back(Pose out, float w, float bend, float head) {
        Fluid.toward(out, Bone.CHEST, w, bend, 0, 0);
        out.headFollow = 1;
        Fluid.toward(out, Bone.HEAD, w, head, 0, 0);
    }

    /** The value at u on a smooth curve through v at the times t (its speed carried through each key, never stopping at one). */
    static float key(float u, float[] t, float... v) {
        int n = t.length, i = 0;
        while (i < n - 2 && u >= t[i + 1]) i++;
        float h = t[i + 1] - t[i], x = MathHelper.clamp((u - t[i]) / h, 0, 1);
        float d = (v[i + 1] - v[i]) / h, a = slope(t, v, i), b = slope(t, v, i + 1), x2 = x * x, x3 = x2 * x;
        return v[i] * (2 * x3 - 3 * x2 + 1) + a * h * (x3 - 2 * x2 + x) + v[i + 1] * (3 * x2 - 2 * x3) + b * h * (x3 - x2);
    }

    /** The same, but with the key that hits come into at speed and gone on from at speed; stop: the keys it turns back at. */
    static float key(float u, float[] t, float[] v, int hit, boolean[] stop) {
        int n = t.length, i = 0;
        while (i < n - 2 && u >= t[i + 1]) i++;
        float h = t[i + 1] - t[i], x = MathHelper.clamp((u - t[i]) / h, 0, 1), d = (v[i + 1] - v[i]) / h, x2 = x * x, x3 = x2 * x;
        boolean on = hit > 0 && hit < n - 1 && (v[hit] - v[hit - 1]) * (v[hit + 1] - v[hit]) > 0 && (stop == null || !stop[hit]);
        float a = stop != null && stop[i] ? 0 : i == hit && on ? 2 * d : slope(t, v, i);
        float b = i + 1 == hit ? 2 * d : stop != null && stop[i + 1] ? 0 : slope(t, v, i + 1);
        return v[i] * (2 * x3 - 3 * x2 + 1) + a * h * (x3 - 2 * x2 + x) + v[i + 1] * (3 * x2 - 2 * x3) + b * h * (x3 - x2);
    }

    /** The curve's slope at a key: level at the ends and at a peak, so it never swings past the shapes given. */
    private static float slope(float[] t, float[] v, int i) {
        if (i == 0 || i == t.length - 1) return 0;
        float l = (v[i] - v[i - 1]) / (t[i] - t[i - 1]), r = (v[i + 1] - v[i]) / (t[i + 1] - t[i]);
        return l * r <= 0 ? 0 : 2 * l * r / (l + r);
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
