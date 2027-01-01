package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Dummy;
import net.pglol.kata.api.Seated;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;

/** What a body does with an ordinary day: sat at a table, eating, cross-legged on a cushion, asleep, busy behind a counter, looking along a rail, on the phone, at practice. */
final class Daily {
    private Daily() {}

    /** Not on its feet (so the ground under its feet is no business of the pose). */
    static boolean off(Dummy d) {
        int w = d.doing();
        return w == Dummy.SIT || w == Dummy.EAT || w == Dummy.FLOOR || w == Dummy.LIE || w == Dummy.DAZED;
    }

    /** `o`: at ease, or walking. */
    static Pose pose(Dummy d, float td, Pose o) {
        float t = (d.age + td) / 20f + d.getId() * 1.7f, breath = MathHelper.sin(t * 1.3f);
        switch (d.doing()) {
            case Dummy.SIT, Dummy.EAT -> {
                o = sat(net.pglol.kata.api.Seated.kind(d), d.getY() - Math.floor(d.getY()), t, d.getId());
                o.offset[1] += 10;
                if (d.doing() == Dummy.EAT) eat(o, t);
            }
            case Dummy.FLOOR -> {
                o = seated(o, 10, breath);
                o.set(Bone.RIGHT_LEG, -80, 16, 34).set(Bone.LEFT_LEG, -80, -16, -34).set(Bone.RIGHT_SHIN, 130, 0, 0).set(Bone.LEFT_SHIN, 130, 0, 0);
                eat(o, t * 0.6f);
            }
            // Sat where they ended up, a knee up, rubbing the back of the head: round and round, a rest, a wince, and again. Not quite steady.
            case Dummy.DAZED -> {
                o = seated(o, 10, breath);
                boolean right = (d.getId() & 1) == 0;
                int s = right ? 1 : -1;
                float on = MathHelper.clamp(MathHelper.sin(t * 0.62f) * 3 + 1.9f, 0, 1), rub = MathHelper.sin(t * 9.5f) * on, round = MathHelper.cos(t * 9.5f) * on;
                float wince = MathHelper.clamp(MathHelper.sin(t * 0.47f + 1) * 9 - 7.6f, 0, 1), sway = MathHelper.sin(t * 0.9f);
                // (one leg out along the ground, the other knee up)
                o.set(right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, -84, 10 * s, 6 * s).set(right ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN, 10, 0, 0);
                o.set(right ? Bone.LEFT_LEG : Bone.RIGHT_LEG, -112, -6 * s, -7 * s).set(right ? Bone.LEFT_SHIN : Bone.RIGHT_SHIN, 92, 0, 0);
                o.set(Bone.ROOT, 0, 0, 2.5f * sway).set(Bone.CHEST, 13 + 1.5f * breath + 5 * wince, 3 * sway, 3 * MathHelper.sin(t * 0.9f - 0.5f));
                o.set(Bone.HEAD, 9 + 2 * rub + 8 * wince, -4 * s, 5 * s + 3 * round + 2 * sway);
                // (elbow up and out, the forearm folded back behind the head)
                o.set(right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, -158 + 5 * rub, 0, (24 + 4 * round) * s).set(right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, 116 + 9 * rub, 0, 0);
                // (the other propping them up)
                o.set(right ? Bone.LEFT_ARM : Bone.RIGHT_ARM, 24, 0, -16 * s).set(right ? Bone.LEFT_FOREARM : Bone.RIGHT_FOREARM, 8, 0, 0);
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
            // Hands in the pockets, shoulders up, elbows out behind: in no hurry at all.
            case Dummy.POCKETS -> o.set(Bone.RIGHT_ARM, 25, -46, -3).set(Bone.LEFT_ARM, 25, 46, 3).set(Bone.RIGHT_FOREARM, 47, 0, 0).set(Bone.LEFT_FOREARM, 47, 0, 0)
                .set(Bone.CHEST, 5 + breath, 2 * MathHelper.sin(t * 2.2f), 0).set(Bone.HEAD, 5, 0, 0);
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

    /** Sat, the way this kind of seat is sat on. `high`: how far off the floor it is. Drawn for a body whose hips are at the seat. */
    static Pose sat(int kind, double high, float t, int who) {
        Pose o = new Pose();
        o.gait = true;
        float breath = MathHelper.sin(t * 1.35f), slow = MathHelper.sin(t * 0.31f + who), shift = MathHelper.clamp(MathHelper.sin(t * 0.17f + who * 2.3f) * 5, -1, 1); // (now and then the weight goes over to the other side)
        boolean other = (who & 1) == 0;
        // Thighs down from the seat's edge just as far as brings the feet to the floor.
        float thigh = (float) Math.toDegrees(Math.acos(MathHelper.clamp((high - 0.27) / 0.35, 0.12, 0.52)));
        legs(o, thigh, thigh - 6, 5);
        o.offset[1] = 0.6f;
        o.offset[2] = 0.7f; // (back is +)
        o.set(Bone.CHEST, 2 + breath, 2 * shift, 0);
        switch (kind) {
            case Seated.BENCH -> { // back against it, a leg out in front, a hand on the thigh, the other elbow over the back
                o.offset[2] = 0.7f;
                o.set(Bone.CHEST, -7 + breath, 0, 0).set(Bone.HEAD, 5, 0, 0);
                o.set(other ? Bone.LEFT_LEG : Bone.RIGHT_LEG, -thigh + 4, other ? -9 : 9, 0).set(other ? Bone.LEFT_SHIN : Bone.RIGHT_SHIN, thigh - 26, 0, 0);
                arm(o, other, -24, 4, 30);
                arm(o, !other, 10, 46, 52);
            }
            case Seated.SOFA -> { // sunk right into it
                o.offset[1] = 1.6f;
                o.offset[2] = 0.9f;
                legs(o, thigh + 8, thigh - 14, 11);
                o.set(Bone.CHEST, -14 + breath, 3 * shift, 0).set(Bone.HEAD, 11, 0, 0);
                arm(o, true, -14, 26, 34);
                arm(o, false, -20, 16, 46);
            }
            case Seated.STOOL -> { // up at a counter: heels on the ring, leant on the forearms
                o.offset[2] = 0;
                legs(o, 72, 92, 9);
                o.set(Bone.CHEST, 15 + breath, 3 * shift, 0).set(Bone.HEAD, -9, 0, 0);
                arm(o, true, -46, -8, 58);
                arm(o, false, -44, -8, 60);
            }
            case Seated.FLOOR -> { // cross-legged, hands on the knees
                o.offset[1] = 0.8f;
                o.offset[2] = 2.2f;
                o.set(Bone.RIGHT_LEG, -80, 16, 34).set(Bone.LEFT_LEG, -80, -16, -34).set(Bone.RIGHT_SHIN, 130, 0, 0).set(Bone.LEFT_SHIN, 130, 0, 0);
                o.set(Bone.CHEST, 5 + 1.5f * breath, 0, 0).set(Bone.HEAD, -3, 0, 0);
                arm(o, true, -34, 14, 22);
                arm(o, false, -34, 14, 22);
            }
            case Seated.RIDER -> { // astride: feet on the pegs, hands on the bar, giving with the spring
                float rock = MathHelper.sin(t * 2.6f);
                o.offset[1] = 0.4f + 0.35f * rock;
                o.offset[2] = 2.2f;
                o.set(Bone.RIGHT_LEG, -48, 14, 30).set(Bone.LEFT_LEG, -48, -14, -30).set(Bone.RIGHT_SHIN, 62, 0, 0).set(Bone.LEFT_SHIN, 62, 0, 0);
                o.set(Bone.CHEST, 9 + 3 * rock, 0, 0).set(Bone.HEAD, -6 - 2 * rock, 0, 0);
                arm(o, true, -46 - 3 * rock, 12, 18 + 5 * rock);
                arm(o, false, -46 - 3 * rock, 12, 18 + 5 * rock);
            }
            case Seated.DESK -> { // up to a desk, both hands on it
                o.set(Bone.CHEST, 6 + breath, 0, 0).set(Bone.HEAD, 4, 0, 0);
                arm(o, true, -40, -4, 44 + 2 * MathHelper.sin(t * 7) * Math.max(0, slow));
                arm(o, false, -40, -4, 44 + 2 * MathHelper.sin(t * 7 + 2) * Math.max(0, slow));
            }
            case Seated.BED -> { // propped on the hands behind, legs out along it
                boolean low = high < 0.3;
                o.offset[2] = 1;
                if (low) legs(o, 84, 8, 6); else legs(o, thigh, thigh - 20, 7);
                if (low) o.set(other ? Bone.RIGHT_LEG : Bone.LEFT_LEG, -112, 0, 0).set(other ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN, 84, 0, 0); // (a knee up)
                o.set(Bone.CHEST, -17 + breath, 0, 0).set(Bone.HEAD, 14, 0, 0);
                arm(o, true, 42, 12, 4);
                arm(o, false, 42, 12, 4);
            }
            case Seated.TOILET -> { // elbows on the knees
                o.offset[2] = 1.4f;
                o.set(Bone.CHEST, 27 + breath, 0, 0).set(Bone.HEAD, -14, 0, 0);
                arm(o, true, -40, -5, 40);
                arm(o, false, -40, -5, 40);
            }
            case Seated.ARMS -> { // upright, an arm along each armrest
                o.offset[2] = 1.8f;
                o.set(Bone.CHEST, -5 + breath, 0, 0).set(Bone.HEAD, 3, 0, 0);
                arm(o, true, -6, 14, 54);
                arm(o, false, -6, 14, 54);
            }
            case Seated.WHEEL -> { // at the wheel
                float steer = 7 * slow;
                o.offset[2] = 0.9f;
                legs(o, 74, 42, 6);
                o.set(Bone.CHEST, -4 + breath, 0, 0).set(Bone.HEAD, 3, 0, 0);
                arm(o, true, -58 + steer, -6, 26);
                arm(o, false, -58 - steer, -6, 26);
            }
            case Seated.LOW -> { // knees up on something small, arms across them
                o.offset[2] = 2.4f;
                legs(o, 88, 78, 8);
                o.set(Bone.CHEST, 19 + breath, 0, 0).set(Bone.HEAD, -10, 0, 0);
                arm(o, true, -52, -12, 44);
                arm(o, false, -50, -12, 48);
            }
            default -> { // a plain chair: hands on the thighs
                arm(o, true, -27, 3, 36);
                arm(o, false, -25, 3, 39);
            }
        }
        return o;
    }

    private static void legs(Pose o, float up, float bent, float apart) {
        o.set(Bone.RIGHT_LEG, -up, apart, 1).set(Bone.LEFT_LEG, -up, -apart, -1).set(Bone.RIGHT_SHIN, bent, 0, 0).set(Bone.LEFT_SHIN, bent, 0, 0);
    }

    /** An arm: back (+) or forward, out from the side, and the elbow. */
    private static void arm(Pose o, boolean right, float pitch, float out, float elbow) {
        o.set(right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, pitch, 0, right ? out : -out).set(right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, elbow, 0, 0);
    }

    /** The left hand by the bowl, the right going from it to the mouth and back, with a rest between. */
    private static void eat(Pose o, float t) {
        float up = MathHelper.clamp(MathHelper.sin(t * 1.5f) * 2.2f - 0.4f, 0, 1) * (MathHelper.sin(t * 0.29f) > -0.55f ? 1 : 0);
        o.set(Bone.RIGHT_ARM, -42 - 16 * up, -16, 4).set(Bone.RIGHT_FOREARM, 46 + 66 * up, 0, 0);
        o.set(Bone.LEFT_ARM, -44, 14, -4).set(Bone.LEFT_FOREARM, 52, 0, 0);
        o.set(Bone.CHEST, 9, 0, 0).set(Bone.HEAD, 14 - 6 * up, 0, 0);
    }
}
