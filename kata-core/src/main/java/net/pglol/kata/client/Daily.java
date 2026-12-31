package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Dummy;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;

/** What a body does with an ordinary day: sat at a table, eating, cross-legged on a cushion, asleep, busy behind a counter, looking along a rail, on the phone, at practice. */
final class Daily {
    private Daily() {}

    /** Not on its feet (so the ground under its feet is no business of the pose). */
    static boolean off(Dummy d) {
        int w = d.doing();
        return w == Dummy.SIT || w == Dummy.EAT || w == Dummy.FLOOR || w == Dummy.LIE;
    }

    /** `o`: at ease, or walking. */
    static Pose pose(Dummy d, float td, Pose o) {
        float t = (d.age + td) / 20f + d.getId() * 1.7f, breath = MathHelper.sin(t * 1.3f);
        switch (d.doing()) {
            case Dummy.SIT, Dummy.EAT -> {
                o = seated(o, 10, breath);
                if (d.doing() == Dummy.EAT) eat(o, t);
            }
            case Dummy.FLOOR -> {
                o = seated(o, 10, breath);
                o.set(Bone.RIGHT_LEG, -80, 16, 34).set(Bone.LEFT_LEG, -80, -16, -34).set(Bone.RIGHT_SHIN, 130, 0, 0).set(Bone.LEFT_SHIN, 130, 0, 0);
                eat(o, t * 0.6f);
            }
            case Dummy.LIE -> {
                o = new Pose();
                o.set(Bone.ROOT, -90, 0, 0).set(Bone.CHEST, breath * 0.8f, 0, 0);
                o.set(Bone.RIGHT_ARM, 3, 0, 5).set(Bone.LEFT_ARM, -26, 0, 12).set(Bone.LEFT_FOREARM, 74, 0, 0).set(Bone.LEFT_LEG, 0, 0, -4);
                o.offset[1] = -2;
                o.headFollow = 1;
                o.gait = true;
            }
            case Dummy.WORK -> {
                float a = MathHelper.sin(t * 2.6f), b = MathHelper.sin(t * 2.6f + 1.9f), rest = MathHelper.clamp(MathHelper.sin(t * 0.37f) * 3 + 1.6f, 0, 1);
                o.set(Bone.RIGHT_ARM, (-40 + 7 * a) * rest - 4, -8 * rest, 4).set(Bone.LEFT_ARM, (-38 + 6 * b) * rest - 4, 8 * rest, -4);
                o.set(Bone.RIGHT_FOREARM, 14 + (34 + 8 * b) * rest, 0, 0).set(Bone.LEFT_FOREARM, 14 + (36 + 8 * a) * rest, 0, 0);
                o.set(Bone.CHEST, 3 + 5 * rest + breath, 4 * a * rest, 0).set(Bone.HEAD, 16 * rest, 0, 0);
            }
            case Dummy.BROWSE -> {
                float reach = MathHelper.clamp(MathHelper.sin(t * 0.7f) * 4 - 1.5f, 0, 1);
                o.set(Bone.RIGHT_ARM, -6 - 62 * reach, -10 * reach, 4).set(Bone.RIGHT_FOREARM, 10 + 22 * reach + 5 * reach * MathHelper.sin(t * 3), 0, 0);
                o.set(Bone.LEFT_ARM, -22, 14, -4).set(Bone.LEFT_FOREARM, 84, 0, 0).set(Bone.CHEST, 3 + 4 * reach + breath, -6 * reach, 0).set(Bone.HEAD, 9 * reach, 0, 0);
            }
            case Dummy.PHONE -> o.set(Bone.RIGHT_ARM, -34, -14, 2).set(Bone.RIGHT_FOREARM, 92 + 2 * MathHelper.sin(t * 5), 0, 0).set(Bone.HEAD, 20, -4, 0).set(Bone.CHEST, 4 + breath, 0, 0);
            case Dummy.TRAIN -> {
                // Low in a horse stance, a fist out and a fist back, once a second, and a pause at the end of ten.
                float n = t * 1.1f % 12, k = n % 1, e = n > 10 ? 1 : 1 - (float) Math.pow(1 - Math.min(1, k * 4), 3), w = ((int) Math.min(n, 9)) % 2 == 0 ? e : 1 - e;
                o.set(Bone.RIGHT_LEG, -34, 14, 22).set(Bone.LEFT_LEG, -34, -14, -22).set(Bone.RIGHT_SHIN, 52, 0, 0).set(Bone.LEFT_SHIN, 52, 0, 0);
                o.set(Bone.RIGHT_ARM, MathHelper.lerp(w, 38, -88), 0, 4).set(Bone.RIGHT_FOREARM, MathHelper.lerp(w, 104, 4), 0, 0);
                o.set(Bone.LEFT_ARM, MathHelper.lerp(1 - w, 38, -88), 0, -4).set(Bone.LEFT_FOREARM, MathHelper.lerp(1 - w, 104, 4), 0, 0);
                o.set(Bone.CHEST, 2, 14 - 28 * w, 0);
                o.offset[1] = 2.2f;
                o.gait = true;
            }
            default -> { }
        }
        return o;
    }

    private static Pose seated(Pose was, float down, float breath) {
        Pose o = new Pose();
        o.set(Bone.RIGHT_LEG, -82, 5, 5).set(Bone.LEFT_LEG, -82, -5, -5).set(Bone.RIGHT_SHIN, 78, 0, 0).set(Bone.LEFT_SHIN, 80, 0, 0);
        o.set(Bone.RIGHT_ARM, -30, -6, 5).set(Bone.LEFT_ARM, -28, 6, -5).set(Bone.RIGHT_FOREARM, 40, 0, 0).set(Bone.LEFT_FOREARM, 42, 0, 0);
        o.set(Bone.CHEST, 3 + breath, 0, 0);
        o.offset[1] = down;
        o.gait = true;
        return o;
    }

    /** The left hand by the bowl, the right going from it to the mouth and back, with a rest between. */
    private static void eat(Pose o, float t) {
        float up = MathHelper.clamp(MathHelper.sin(t * 1.5f) * 2.2f - 0.4f, 0, 1) * (MathHelper.sin(t * 0.29f) > -0.55f ? 1 : 0);
        o.set(Bone.RIGHT_ARM, -42 - 16 * up, -16, 4).set(Bone.RIGHT_FOREARM, 46 + 66 * up, 0, 0);
        o.set(Bone.LEFT_ARM, -44, 14, -4).set(Bone.LEFT_FOREARM, 52, 0, 0);
        o.set(Bone.CHEST, 9, 0, 0).set(Bone.HEAD, 14 - 6 * up, 0, 0);
    }
}
