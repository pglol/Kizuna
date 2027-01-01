package net.pglol.kata.client;

import net.pglol.kata.Pummel;
import net.pglol.kata.rig.Pose;

import java.util.HashMap;
import java.util.Map;

/** The pummel as it's drawn (see Pummel): the one on top, on their knees. The one under it is a limp body all the way. Shapes as in FinishForm. */
final class PummelForm {
    private PummelForm() {}

    private static final Map<String, FinishForm.At[]> RUNS = new HashMap<>();

    static {
        String up = " r2,0,20,88 k2,0,-20,88", low = " r-34,0,24,124 k-34,0,-24,124";
        FinishForm.shape("pKneel", "c16,0,0 h8,0 a-52,8,8,84 l-52,-8,-8,84 r-8,0,20,98 k-8,0,-20,98");
        FinishForm.shape("pUpR", "c-10,38,4 h16,-30 a-168,0,16,64 l-46,-12,-4,66" + up);                 // the fist gone up over the ear, the chest opened after it
        FinishForm.shape("pDownR", "c50,-26,-4 h-8,22 a-60,-8,0,4 l-6,0,-26,76" + low);                  // and down, all the weight behind it
        FinishForm.shape("pUpL", "c-10,-38,-4 h16,30 a-46,12,4,66 l-168,0,-16,64" + up);
        FinishForm.shape("pDownL", "c50,26,4 h-8,-22 a-6,0,26,76 l-60,8,0,4" + low);
        FinishForm.shape("pUpB", "c-26,0,0 h10,0 a-176,18,0,46 l-176,-18,0,46 r8,0,20,82 k8,0,-20,82");  // both hands locked, right back
        FinishForm.shape("pDownB", "c60,0,0 h-14,0 a-64,14,0,2 l-64,-14,0,2 r-40,0,24,130 k-40,0,-24,130");
        FinishForm.shape("pPunR", "c40,-34,0 h-4,28 a-58,-8,0,2 l-24,0,-18,122 r-22,0,22,112 k-22,0,-22,112");
        FinishForm.shape("pPunL", "c40,34,0 h-4,-28 a-24,0,18,122 l-58,8,0,2 r-22,0,22,112 k-22,0,-22,112");
        FinishForm.shape("pHoldUp", "c26,44,2 h2,-36 a-20,0,48,118 l-62,-4,0,16 r-10,0,20,100 k-10,0,-20,100"); // the left hand in the collar, the right drawn back
        FinishForm.shape("pHoldR", "c46,-30,0 h-6,26 a-60,-10,0,4 l-52,6,-6,44" + low);
        FinishForm.shape("pHoldFar", "c2,58,6 h6,-46 a-120,0,60,96 l-78,-4,0,2" + up);
        FinishForm.shape("pStand", "c22,0,0 h-6,0 a-30,8,8,70 l-30,-8,-8,70 r-58,0,8,70 k-20,0,-8,70");

        // (The arm goes up slow and comes down fast: the weight's in the wait.)
        RUNS.put("hammers", new FinishForm.At[] {
            at(0, "pKneel"), at(.10, "pKneel"), at(.30, "pUpR"), at(.37, "pUpR", "c-14,42,4"), at(.45, "pDownR"), at(.52, "pDownR"), at(.67, "pUpL"), at(.72, "pUpL", "c-14,-42,-4"), at(.80, "pDownL"), at(.92, "pDownL"),
            at(1.25, "pUpB"), at(1.50, "pUpB", "c-34,0,0"), at(1.60, "pDownB"), at(1.82, "pDownB"), at(2.04, "pStand"), at(2.25, "pStand")});
        RUNS.put("rain", new FinishForm.At[] {
            at(0, "pKneel"), at(.10, "pKneel"), at(.26, "pUpR", "a-120,0,40,110"), at(.35, "pPunR"), at(.50, "pPunL"), at(.65, "pPunR"), at(.80, "pPunL"), at(.86, "pPunL"),
            at(1.12, "pUpR"), at(1.25, "pUpR", "c-18,48,6"), at(1.35, "pDownR", "c60,-34,-4"), at(1.52, "pDownR", "c58,-32,-4"), at(1.72, "pStand"), at(1.9, "pStand")});
        RUNS.put("collar", new FinishForm.At[] {
            at(0, "pKneel"), at(.18, "pHoldUp", "a-52,8,8,84 c24,0,0"), at(.41, "pHoldUp"), at(.50, "pHoldR"), at(.58, "pHoldR"), at(.81, "pHoldUp"), at(.90, "pHoldR"), at(.99, "pHoldR"),
            at(1.30, "pHoldFar"), at(1.50, "pHoldFar", "c-4,64,6"), at(1.60, "pDownR", "c60,-40,-4"), at(1.80, "pDownR", "c58,-38,-4"), at(1.98, "pStand"), at(2.15, "pStand")});
        // (Both hands up over the head, and down, and the same again with more in it. A dream's: seen from under it, so the fists stay over the head and never go out of sight behind it.)
        RUNS.put("slams", new FinishForm.At[] {
            at(0, "pKneel"), at(.14, "pKneel"), at(.56, "pUpB", "c-10,0,0 a-156,14,0,18 l-156,-14,0,18"), at(.72, "pUpB", "c-15,0,0 a-156,14,0,18 l-156,-14,0,18"), at(.85, "pDownB"), at(1.0, "pDownB"), at(1.48, "pUpB", "c-13,0,0 a-156,14,0,18 l-156,-14,0,18"), at(1.72, "pUpB", "c-20,0,0 a-156,14,0,18 l-156,-14,0,18"), at(1.85, "pDownB"), at(2.1, "pDownB"), at(2.4, "pStand"), at(2.6, "pStand")});
        RUNS.put("one_two", new FinishForm.At[] {
            at(0, "pKneel"), at(.09, "pKneel"), at(.30, "pUpR"), at(.37, "pUpR", "c-14,42,4"), at(.45, "pDownR"), at(.54, "pDownR"), at(.82, "pUpB"), at(.95, "pUpB", "c-32,0,0"), at(1.05, "pDownB"), at(1.22, "pDownB"), at(1.42, "pStand"), at(1.6, "pStand")});
    }

    private static FinishForm.At at(double t, String shape, String... but) {
        return FinishForm.at(t, shape, but);
    }

    static void pose(Pose out, int which, float s, float w) {
        FinishForm.pose(out, FinishForm.value(RUNS.get(Pummel.KINDS[which].id()), s), w, true);
    }

    static int limb(int which, int hit) {
        return hit == Pummel.KINDS[which].hits().length - 1 || hit % 2 == 0 || Pummel.KINDS[which].id().equals("collar") ? StrikeGlow.RIGHT_ARM : StrikeGlow.LEFT_ARM;
    }
}
