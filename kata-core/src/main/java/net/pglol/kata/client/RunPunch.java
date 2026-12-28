package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Fighting;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;

/**
 * The punch off a sprint, as it's drawn: everything they've got. The arm hauled right back on the last stride, the whole
 * body thrown round and over behind it, on through where they stood, bent double, and then the feet scrambling to get back
 * under it, arms out for balance. (Whether they do: see Fight.thrustTick.) Shapes as in FinishForm, off the right hand.
 */
final class RunPunch {
    private RunPunch() {}

    private static final FinishForm.At[] RUN;

    static {
        FinishForm.shape("tCock", "c-4,58,10 h0,-50 a34,0,64,74 l-86,-24,0,14 r-16,0,6,74 k22,0,-5,30");       // off the back foot, the fist behind the hip and out wide
        FinishForm.shape("tHaul", "c-8,64,12 h0,-54 a10,0,86,70 l-88,-20,0,8 r46,0,6,22 k-62,0,-5,40");        // the long stride in, the arm coming up and round
        FinishForm.shape("tHit", "c34,-58,-8 h-16,48 a-94,-34,6,0 l44,0,-34,64 r56,0,8,6 k-56,0,-5,60");       // all of it, up on the back toes
        FinishForm.shape("tOver", "c64,-88,-12 h-38,52 a-58,-74,0,14 l62,0,-54,26 r24,0,10,64 k-44,0,-5,78");  // and on over, the arm wrapped across, nearly face first
        FinishForm.shape("tReelR", "c60,-34,14 h-36,20 a6,0,66,22 l-44,0,-64,18 r-74,0,8,58 k34,0,-8,44");     // the back foot thrown forward to catch it, arms going
        FinishForm.shape("tReelL", "c44,18,-14 h-28,-8 a-52,0,58,20 l16,0,-70,24 r36,0,8,44 k-62,0,-8,46");
        FinishForm.shape("tReelR2", "c26,-10,6 h-14,6 a-8,0,36,40 l-26,0,-34,44 r-42,0,6,40 k24,0,-6,34");
        FinishForm.shape("tDone", "c10,4,0 h0,0 a-24,0,14,62 l-30,0,-14,62 r12,0,5,24 k-16,0,-5,26");
        RUN = new FinishForm.At[] {
            FinishForm.at(0, "tCock"), FinishForm.at(.10, "tCock"), FinishForm.at(.21, "tHaul"), FinishForm.at(Fighting.RUN_THRUST.contact(), "tHit"), FinishForm.at(.37, "tHit"),
            FinishForm.at(.50, "tOver"), FinishForm.at(.66, "tReelR"), FinishForm.at(.83, "tReelL"), FinishForm.at(1.0, "tReelR2"), FinishForm.at(1.15, "tDone")};
    }

    /** Held, the run going on underneath: the arm hauled back and the shoulders wound up behind it. */
    static void cocked(Pose out, float wind, boolean right) {
        Pose legs = new Pose();
        Bone[] keep = {Bone.ROOT, Bone.RIGHT_LEG, Bone.LEFT_LEG, Bone.RIGHT_SHIN, Bone.LEFT_SHIN};
        for (Bone b : keep) for (int i = 0; i < 3; i++) legs.set(b, i, out.get(b, i));
        float[] off = out.offset.clone(), v = FinishForm.value(RUN, 0);
        FinishForm.pose(out, right ? v : FinishForm.mirror(v), smooth(wind * 1.4f), false);
        for (Bone b : keep) for (int i = 0; i < 3; i++) out.set(b, i, legs.get(b, i));
        System.arraycopy(off, 0, out.offset, 0, off.length);
    }

    static void pose(Pose out, float s, boolean right, Fighting.Move m) {
        float hit = Fighting.RUN_THRUST.contact(), len = Fighting.RUN_THRUST.length();
        s = s < m.contact() ? s * hit / m.contact() : hit + (s - m.contact()) * (len - hit) / (m.length() - m.contact()); // (the heavy one: the same, slower)
        float w = smooth(s / 0.09f) * (1 - smooth((s - len + 0.16f) / 0.16f));
        float[] v = FinishForm.value(RUN, s);
        FinishForm.pose(out, right ? v : FinishForm.mirror(v), w, false);
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
