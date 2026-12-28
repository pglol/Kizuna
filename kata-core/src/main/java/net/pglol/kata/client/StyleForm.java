package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Fighting;
import net.pglol.kata.Fighting.Move;
import net.pglol.kata.Fighting.Path;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;

/**
 * What each look a player can pick (see Look) does with the body, whatever style they fight in and whatever they're
 * throwing: the rest of it behind a strike, how it gets out of the way, and the colour of the light it leaves. How it
 * stands and never stands still (alive) goes by the style they fight in instead (see Fight.stanceForm).
 *
 * Brawler: hunched over its fists, always weaving, short and hot. Whirlwind: open palms going round, twirled off a
 * strike's line, long wind behind it. Heavenly: up on one leg with the other ready, the hands down and idle, one wide
 * golden cut. (The glow on the striking limb stays the same whatever's picked: blue light, orange heavy is how
 * anyone reads what's coming.)
 */
final class StyleForm {
    private StyleForm() {
    }

    /** The light it leaves: red, green, blue. */
    static int[] light(int look, boolean heavy) {
        return switch (look) {
            case Look.BRAWLER -> heavy ? new int[] {255, 72, 24} : new int[] {255, 104, 58};
            case Look.WHIRLWIND -> heavy ? new int[] {20, 196, 190} : new int[] {60, 206, 214};
            case Look.HEAVENLY -> heavy ? new int[] {255, 160, 10} : new int[] {255, 190, 40};
            default -> heavy ? new int[] {255, 214, 160} : new int[] {210, 232, 255};
        };
    }

    /** Squared up, and never quite still: t in seconds, still when the feet are planted (on the move only the top half goes). */
    static void alive(int look, Pose g, float t, boolean mirror, boolean still) {
        float o = mirror ? -1 : 1; // the front side (the model's left is +x)
        switch (look) {
            case Look.BRAWLER -> {
                // Weaving: the head never in the same place twice, the weight rolled from knee to knee, the fists turning over.
                float a = t * 4.6f, x = MathHelper.sin(a), low = x * x;
                if (still) DefenceForm.body(g, 1, 1.7f * x, 1.3f - 0.9f * low, 0.5f * MathHelper.cos(a), 0, 3 * x, 3, 5 * x, 5 * x, 0.4f);
                add(g, Bone.HEAD, Pose.ROLL, -4 * x);
                add(g, Bone.RIGHT_ARM, Pose.PITCH, 7 * MathHelper.sin(a * 2));
                add(g, Bone.LEFT_ARM, Pose.PITCH, 7 * MathHelper.cos(a * 2));
            }
            case Look.WHIRLWIND -> {
                // Turning the air: the palms going round one after the other, the body swaying after them.
                float a = t * 2.4f, x = MathHelper.sin(a), y = MathHelper.cos(a);
                if (still) DefenceForm.body(g, 1, 1.5f * x, 0.4f * y, 0, 0, 0, 0, 3 * x, 11 * x, 0);
                add(g, Bone.HEAD, Pose.YAW, -9 * x);
                add(g, Bone.LEFT_ARM, Pose.PITCH, 20 * x);
                add(g, Bone.LEFT_ARM, Pose.ROLL, -16 * y);
                add(g, Bone.LEFT_FOREARM, Pose.PITCH, 14 * y);
                add(g, Bone.RIGHT_ARM, Pose.PITCH, -20 * x);
                add(g, Bone.RIGHT_ARM, Pose.ROLL, -16 * y);
                add(g, Bone.RIGHT_FOREARM, Pose.PITCH, -14 * y);
            }
            case Look.HEAVENLY -> {
                // On the ball of one foot, bouncing; the front knee cocked, the foot under it flicking on every beat.
                float a = t * 5.2f, up = Math.abs(MathHelper.sin(a)), flick = MathHelper.sin(a * 2);
                g.offset[1] += 0.3f - 1.2f * up;
                if (still) {
                    Bone leg = mirror ? Bone.RIGHT_LEG : Bone.LEFT_LEG, shin = mirror ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN;
                    Bone sLeg = mirror ? Bone.LEFT_LEG : Bone.RIGHT_LEG, sShin = mirror ? Bone.LEFT_SHIN : Bone.RIGHT_SHIN;
                    g.set(leg, -58 - 7 * up, 0, -o * 7).set(shin, 82 + 13 * flick, 0, 0);
                    g.set(sLeg, 3 - 6 * (1 - up), 0, o * 2).set(sShin, 6 + 14 * (1 - up), 0, 0);
                }
                add(g, Bone.RIGHT_ARM, Pose.PITCH, 5 * flick);
                add(g, Bone.LEFT_ARM, Pose.PITCH, -5 * flick);
            }
            default -> { }
        }
    }

    /** Behind a kick, the rest of it: k how far out it is (negative loading). */
    static void carry(int look, Pose out, Move m, float k) {
        if (!m.leg() || m.path() == Path.KNEE || m.path() == Path.DROPKICK || Fighting.flip(m) != 0) return;
        float w = Math.min(1, Math.abs(k) * 1.5f);
        w = w * w * (3 - 2 * w);
        switch (look) {
            case Look.BRAWLER -> { // the fists never leave the chin, the shoulders up round them
                Fluid.toward(out, Bone.RIGHT_ARM, 0.85f * w, -64, -16, 6);
                Fluid.toward(out, Bone.LEFT_ARM, 0.85f * w, -64, 16, -6);
                Fluid.toward(out, Bone.RIGHT_FOREARM, 0.85f * w, 118, 0, 0);
                Fluid.toward(out, Bone.LEFT_FOREARM, 0.85f * w, 118, 0, 0);
            }
            case Look.HEAVENLY -> { // the hands stay home: hung down behind the hips, nothing to do with it
                Fluid.toward(out, Bone.RIGHT_ARM, w, 30, 0, 17);
                Fluid.toward(out, Bone.LEFT_ARM, w, 30, 0, -17);
                Fluid.toward(out, Bone.RIGHT_FOREARM, w, 16, 0, 0);
                Fluid.toward(out, Bone.LEFT_FOREARM, w, 16, 0, 0);
            }
            case Look.WHIRLWIND -> wings(out, w, -14, 74, 10);
            default -> { }
        }
    }

    /** Out of the way, its own way: true if this look has one (otherwise the classic: see DefenceForm). striking: already throwing out of it. */
    static boolean dodge(int look, Pose out, int kind, float s, boolean striking) {
        if (look == Look.CLASSIC || look == Look.VANISH) return false;
        float w = DefenceForm.weight(s);
        if (w <= 0) return true;
        float sd = kind == DefenceForm.LEFT ? 1 : kind == DefenceForm.RIGHT ? -1 : 0;
        if (look == Look.BRAWLER) {
            // Dropped right down and rolled under it, the fists glued to the chin, coming up the other side of it.
            float roll = MathHelper.clamp(s / 0.34f, 0, 1) * 2 - 1;
            if (sd != 0) DefenceForm.body(out, w, 5.2f * sd, 5.4f, -2, 8, 16 * sd, 34, 16 * sd, -30 * sd * roll, 3);
            else if (kind == DefenceForm.DUCK) DefenceForm.body(out, w, 4.4f * roll, 6.4f, -3, 14, 9 * roll, 52, 24 * roll, 24 * roll, 3.4f);
            else DefenceForm.body(out, w, 0, 4.6f, 3.4f, 4, 0, 26, 0, 34, 3.4f); // (the shoulder rolled across in front of it)
            add(out, Bone.HEAD, Pose.PITCH, -30 * w);
            Fluid.toward(out, Bone.RIGHT_ARM, w, -72, -18, 4);
            Fluid.toward(out, Bone.LEFT_ARM, w, -72, 18, -4);
            Fluid.toward(out, Bone.RIGHT_FOREARM, w, 126, 0, 0);
            Fluid.toward(out, Bone.LEFT_FOREARM, w, 126, 0, 0);
            return true;
        }
        if (look == Look.WHIRLWIND) {
            if (sd != 0) {
                // Twirled off it like a leaf: right round on the ball of the foot, the arms floating out.
                DefenceForm.body(out, w, 4 * sd, 1.6f, 0, 0, 7 * sd, 4, 8 * sd, 0, 0.5f);
                if (!striking) add(out, Bone.ROOT, Pose.YAW, sd * 360 * smooth(s / DefenceForm.OUT));
                wings(out, w, -58, 62, 20);
            } else if (kind == DefenceForm.DUCK) {
                // Sunk under it, the arms swept out wide over the floor.
                DefenceForm.body(out, w, 0, 5.6f, 0, 6, 0, 34, 0, 26 * MathHelper.sin(s * 14), 4);
                add(out, Bone.HEAD, Pose.PITCH, -30 * w);
                wings(out, w, 10, 66, 14);
            } else {
                // Gone with it: drifted back, the palms turned up in front as it goes by.
                DefenceForm.body(out, w, 0, 2.4f, 4.6f, -6, 0, -14, 0, 24, 2);
                wings(out, w, -74, 34, 30);
            }
            return true;
        }
        if (sd != 0) {
            // Skipped aside on one leg, the other knee up, leaning away from it with the hands down.
            DefenceForm.body(out, w, 4.6f * sd, 0.4f, 0.6f, -2, 11 * sd, -6, 10 * sd, -10 * sd, 1);
            Bone leg = sd > 0 ? Bone.RIGHT_LEG : Bone.LEFT_LEG, shin = sd > 0 ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN;
            Fluid.toward(out, leg, w, -72, 0, sd * 8);
            Fluid.toward(out, shin, w, 98, 0, 0);
        } else if (kind == DefenceForm.DUCK) {
            // Straight down onto the heels, one leg slid out in front.
            DefenceForm.body(out, w, 0, 6.4f, 1.5f, 0, 0, 22, 0, 0, 1);
            Fluid.toward(out, Bone.LEFT_LEG, w, -78, 0, -8);
            Fluid.toward(out, Bone.LEFT_SHIN, w, 8, 0, 0);
            add(out, Bone.HEAD, Pose.PITCH, -18 * w);
        } else {
            // Laid right back under it from the knees, looking at it go over.
            DefenceForm.body(out, w, 0, 4.6f, -2.6f, -34, 0, -34, 0, 0, 2.4f);
            add(out, Bone.HEAD, Pose.PITCH, 26 * w);
        }
        wings(out, w, 26, 22, 14);
        return true;
    }

    private static void wings(Pose out, float w, float pitch, float roll, float fore) {
        Fluid.toward(out, Bone.RIGHT_ARM, w, pitch, 0, roll);
        Fluid.toward(out, Bone.LEFT_ARM, w, pitch, 0, -roll);
        Fluid.toward(out, Bone.RIGHT_FOREARM, w, fore, 0, 0);
        Fluid.toward(out, Bone.LEFT_FOREARM, w, fore, 0, 0);
    }

    private static void add(Pose p, Bone b, int axis, float v) {
        p.set(b, axis, p.get(b, axis) + v);
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
