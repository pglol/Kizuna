package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Now and then a leap off an edge goes right over on the way, head under heels every time: a front flip with a full
 * twist in it, a cork (over backwards off its axis, spinning as it goes, a leg swept out wide), a backflip laid out
 * still going forwards, or an aerial (over sideways, legs split). Never a turn on the spot, standing up. It keeps
 * its own time, apart from the leap: a wall met half way round, or the ground, and the rest of it is whipped round
 * as the feet go down, so it runs into whatever comes next instead of being cut.
 */
final class LeapTurn {
    private LeapTurn() {}

    /** What a leap's side says it is (Parkour's vault sides; everyone's told them). */
    static final int FULL = 9, CORK = 10, BACK = 11, AERIAL = 12;
    private static final float LAST = 0.65f, REST = 0.26f;

    private static final class Turn {
        int kind;
        long start, cut;
        float at;
    }

    private static final Map<Integer, Turn> TURNS = new HashMap<>();

    static boolean is(int side) {
        return side >= FULL && side <= AERIAL;
    }

    /** Put on over the finished shape, about the body's own middle. */
    static void apply(PlayerEntity p, Pose out) {
        Parkour.View v = Parkour.view(p);
        boolean leaping = v.mode() == Parkour.Mode.VAULT && is(v.side());
        long now = System.nanoTime();
        Turn t = TURNS.get(p.getId());
        if (leaping) {
            long start = now - (long) (v.secs() * 1e9);
            if (t == null || Math.abs(start - t.start) > 200_000_000L) {
                if (TURNS.size() > 128) TURNS.clear();
                TURNS.put(p.getId(), t = new Turn());
                t.kind = v.side();
                t.start = start;
            }
        } else if (t == null) return;
        float k = (now - t.start) / 1e9f / LAST, over;
        if (!leaping && t.cut == 0) {
            t.cut = now;
            t.at = turned(p, k);
        }
        if (t.cut != 0) {
            float r = Math.min(1, (now - t.cut) / 1e9f / REST);
            over = t.at + (1 - t.at) * (1 - (1 - r) * (1 - r));
        } else over = turned(p, k);
        if (over >= 1) {
            if (!leaping) TURNS.remove(p.getId());
            return;
        }
        if (over <= 0) return;
        if (Parkour.view(p).mode() == Parkour.Mode.RAGDOLL) {
            TURNS.remove(p.getId());
            return;
        }
        Quaternionf was = new Quaternionf().rotationZYX(out.rad(Bone.ROOT, Pose.ROLL), out.rad(Bone.ROOT, Pose.YAW), out.rad(Bone.ROOT, Pose.PITCH)), now2 = new Quaternionf(was);
        float all = MathHelper.PI * 2 * over;
        switch (t.kind) {
            case BACK -> now2.rotateX(-all);
            // (leaned off its axis as it goes over, and round once the long way)
            case CORK -> now2.premul(new Quaternionf().rotationZ((float) Math.toRadians(34) * MathHelper.sin(MathHelper.PI * over))).rotateX(-all).rotateY(-MathHelper.PI * 2 * twist(over));
            case AERIAL -> now2.rotateZ(all);
            // (over first; the twist's in the middle of it, so it leaves and lands facing the way it's going)
            default -> now2.rotateX(all).rotateY(MathHelper.PI * 2 * twist(over));
        }
        Vector3f a = was.transform(new Vector3f(0, -12, 0)), b = now2.transform(new Vector3f(0, -12, 0));
        for (int i = 0; i < 3; i++) out.offset[i] += a.get(i) - b.get(i);
        Vector3f e = net.pglol.kata.rig.Turns.angles(new Matrix3f().set(now2));
        out.set(Bone.ROOT, (float) Math.toDegrees(e.x), (float) Math.toDegrees(e.y), (float) Math.toDegrees(e.z));
        out.headFollow = 1;
    }

    private static float twist(float over) {
        float u = MathHelper.clamp((over - 0.14f) / 0.68f, 0, 1);
        return u * u * (3 - 2 * u);
    }

    private static float turned(PlayerEntity p, float k) {
        // (Someone else's body comes along its path a moment behind the word that it's leaping.)
        float u = MathHelper.clamp((k - (p == MinecraftClient.getInstance().player ? 0.1f : 0.2f)) / 0.76f, 0, 1);
        return u * u * (3 - 2 * u) * 0.5f + u * 0.5f;
    }

    /** The shape held through it: thrown up off one leg, the shape, opened out to land running. */
    static Pose pose(int kind, float k, Pose open) {
        Pose up = new Pose();
        up.set(Bone.CHEST, -6, 0, 0).set(Bone.HEAD, -4, 0, 0);
        up.set(Bone.RIGHT_ARM, -150, 0, 14).set(Bone.LEFT_ARM, -140, 0, -14);
        up.set(Bone.RIGHT_LEG, -72, 0, 3).set(Bone.RIGHT_SHIN, 88, 0, 0);
        up.set(Bone.LEFT_LEG, 26, 0, -3).set(Bone.LEFT_SHIN, 18, 0, 0);
        Pose air = new Pose();
        switch (kind) {
            case CORK -> { // one leg swept out long, the other folded, an arm thrown wide to counter it
                air.set(Bone.CHEST, 12, -16, 0);
                air.set(Bone.RIGHT_LEG, -34, 0, 58).set(Bone.RIGHT_SHIN, 6, 0, 0);
                air.set(Bone.LEFT_LEG, -40, 0, -6).set(Bone.LEFT_SHIN, 98, 0, 0);
                air.set(Bone.RIGHT_ARM, -40, 0, -12).set(Bone.RIGHT_FOREARM, 96, 0, 0);
                air.set(Bone.LEFT_ARM, -28, 0, -74).set(Bone.LEFT_FOREARM, 18, 0, 0);
            }
            case BACK -> { // laid out long, arms wide, one leg trailing the other over
                air.set(Bone.CHEST, -20, 0, 0).set(Bone.HEAD, -16, 0, 0);
                air.set(Bone.RIGHT_LEG, -44, 0, 5).set(Bone.RIGHT_SHIN, 12, 0, 0);
                air.set(Bone.LEFT_LEG, 24, 0, -5).set(Bone.LEFT_SHIN, 38, 0, 0);
                air.set(Bone.RIGHT_ARM, -20, 0, 78).set(Bone.RIGHT_FOREARM, 14, 0, 0);
                air.set(Bone.LEFT_ARM, -20, 0, -78).set(Bone.LEFT_FOREARM, 14, 0, 0);
            }
            case AERIAL -> { // legs split wide over the top, arms thrown out either side
                air.set(Bone.CHEST, 0, 0, 10);
                air.set(Bone.RIGHT_LEG, -30, 0, 52).set(Bone.RIGHT_SHIN, 8, 0, 0);
                air.set(Bone.LEFT_LEG, 22, 0, -46).set(Bone.LEFT_SHIN, 26, 0, 0);
                air.set(Bone.RIGHT_ARM, -30, 0, 96).set(Bone.RIGHT_FOREARM, 18, 0, 0);
                air.set(Bone.LEFT_ARM, -30, 0, -96).set(Bone.LEFT_FOREARM, 18, 0, 0);
            }
            default -> { // wrapped in tight, one knee up
                air.set(Bone.CHEST, 18, 0, 0).set(Bone.HEAD, 10, 0, 0);
                air.set(Bone.RIGHT_LEG, -82, 0, 4).set(Bone.RIGHT_SHIN, 104, 0, 0);
                air.set(Bone.LEFT_LEG, 20, 0, -3).set(Bone.LEFT_SHIN, 46, 0, 0);
                air.set(Bone.RIGHT_ARM, -46, 0, -14).set(Bone.RIGHT_FOREARM, 104, 0, 0);
                air.set(Bone.LEFT_ARM, -38, 0, 14).set(Bone.LEFT_FOREARM, 100, 0, 0);
            }
        }
        if (k < 0.14f) return Pose.lerp(new Pose(), up, MoveForm.ease(k / 0.14f));
        if (k < 0.34f) return Pose.lerp(up, air, MoveForm.ease((k - 0.14f) / 0.2f));
        if (k < 0.7f) return air;
        return Pose.lerp(air, open, MoveForm.ease(Math.min(1, (k - 0.7f) / 0.26f)));
    }
}
