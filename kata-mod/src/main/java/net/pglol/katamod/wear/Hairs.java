package net.pglol.katamod.wear;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;
import static net.pglol.katamod.wear.Rail.in;

final class Hairs {
    private Hairs() {}

    static void hang() {
        Rail.hair("windswept", "Windswept", "japanese boys straight short", Hairs::windswept);
        Rail.hair("wolf_cut", "Wolf cut", "japanese wavy long", Hairs::wolf);
    }

    /**
     * What every head of hair starts from: the scalp painted, and a solid cap under the locks so no skin shows between them. sides,
     * back, brow: how far down it comes (0 the crown .. 16 the chin, half pixels).
     */
    static void cap(Paint p, Tone t, int sides, int back, int brow) {
        for (boolean over : new boolean[] {UNDER, OVER}) for (int f = 0; f < 5; f++) {
            int down = f == FRONT ? brow : f == BACK ? back : f == TOP ? 16 : sides;
            for (int y = 0; y < down; y++) for (int x = 0; x < 16; x++) {
                if ((f == RIGHT || f == LEFT) && y > 7 && (f == RIGHT ? x > 6 && x < 12 : x > 3 && x < 9)) continue; // (round the ear)
                p.px(Area.HEAD, over, f, x, y, mix(mul(t.root(), 0.86f + ((x * 7 + f * 3) % 5) * 0.06f), t.deep(), over ? 0.25f : 0.5f));
            }
        }
    }

    /** Short and messy, blown to one side: a stepped layer over a shorter one, a fringe that parts over one eye, blocks kicked up at the crown. */
    private static void windswept(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 9, 13, 4);
        // the under layer, close to the head
        p.comb(t, BACK, 0.5, -6, 0, 1, 0, 0, 0, -1.5, -0.5, -1, 0.5, -0.5, 0, -1, -2);
        p.comb(t, RIGHT, 0.5, -6, 0, 1, -1, 0, 0, -0.5, -1.5, -1, -2.5, -3.5, -2.5, -1);
        p.comb(t, LEFT, 0.5, -6, 1, 1, 1, 0, 0, -1, -2.5, -3.5, -2.5, -1, -1.5, -0.5);
        // the one over it: starts a step in from the top, longer, cut ragged, its ends turned out
        p.comb(t, BACK, 1, -8, -0.5, 1.5, 0, 3, 0, -3.5, -1.5, -3, -1, -2.5, -3.5);
        p.comb(t, RIGHT, 1, -8, -0.5, 1.5, -1, 3, 0, -1.5, -3.5, -2, -4, -2.5, -4);
        p.comb(t, LEFT, 1, -8, -0.5, 1.5, 1, 3, 0, -4, -2.5, -4, -1.5, -3, -2);
        p.comb(t, BACK, 1.5, -7.5, 0.5, 2, 1, 4, 0, -4.5, -3, -5, -4);
        p.comb(t, RIGHT, 1.5, -7.5, 0.5, 2, -1, 4, 0, -4, -5, -3.5);
        p.comb(t, LEFT, 1.5, -7.5, 1, 2, 1, 4, 0, -3.5, -5, -4);
        // the fringe: two sweeps from a parting over the right eye, a heavier one across the top of them
        p.comb(t, FRONT, 0.6, -8, -0.5, 1, -1, 0, 0, -1.5, -3, -4);
        p.comb(t, FRONT, 0.6, -8, 2.5, 1, 1, 0, 0, -4.5, -3, -3.5, -4.5, -3, -1);
        p.comb(t, FRONT, 1.1, -8, -0.5, 1.5, -1, 2, 0, -4, -5.5);
        p.comb(t, FRONT, 1.1, -8, 2.5, 1.5, 1, 2, 0, -5.5, -4, -5, -3);
        p.top(t, 0.5, new double[] {0.5, 0.8, 1, 0.6}, new double[] {0.9, 1.4, 1.3, 0.9}, new double[] {1.2, 2, 1.7, 1.1}, new double[] {1.1, 1.6, 2.2, 1.4}, new double[] {1, 1.5, 1.4, 0.9}, new double[] {0.5, 1, 0.8, 0.5});
        p.tuft(t, 2.2, -9, -1.5, 2, 2.6, 24, 52);
        p.tuft(t, -2, -8.8, 0, 2, 2.3, -6, -50);
        p.tuft(t, 1, -9, 2.5, 2, 2.6, -52, 16);
        p.tuft(t, 0, -9.3, 0, 1.5, 2.2, 8, 24);
    }

    /** Full at the crown in steps, blocks that frame the face, thinning to long loose ends down the neck. */
    private static void wolf(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 4);
        p.comb(t, BACK, 0.4, -4, 0, 1, 0, 2, 0.5, 1.5, 4, 3, 6, 4.5, 6.5, 3, 2);
        p.comb(t, BACK, 0.8, -6, -0.5, 1.5, 0, 4, 0.25, 0.5, 2.5, 1, 3, 2, 0);
        p.comb(t, BACK, 1.2, -8, -0.5, 1.5, 0, 5, 0, -2.5, -0.5, -2, 0, -1.5, -3);
        p.comb(t, BACK, 1.7, -7.5, 0.5, 2, 1, 6, 0, -4, -2.5, -4.5, -3);
        p.comb(t, RIGHT, 0.7, -6, -0.5, 1.5, -1, 3, 0, 1.5, -0.5, 0.5, -2.5);
        p.comb(t, LEFT, 0.7, -6, 2.5, 1.5, 1, 3, 0, -2.5, 0.5, -0.5, 1.5);
        p.comb(t, RIGHT, 1.1, -8, -0.5, 1.5, -1, 5, 0, -0.5, -2.5, -1, -3.5, -2, -3);
        p.comb(t, LEFT, 1.1, -8, -0.5, 1.5, 1, 5, 0, -3, -2, -3.5, -1, -2.5, -0.5);
        p.comb(t, RIGHT, 1.6, -7.5, 0.5, 2, -1, 6, 0, -3.5, -5, -4);
        p.comb(t, LEFT, 1.6, -7.5, 1.5, 2, 1, 6, 0, -4, -5, -3.5);
        // strands that frame the face, down past the chin
        p.comb(t, FRONT, 0.8, -8, -1, 1, 0, 1, 0.2, 3.5, 0.5);
        p.comb(t, FRONT, 0.8, -8, 7, 1, 0, 1, 0.2, 0, 4);
        p.comb(t, FRONT, 0.6, -8, 1, 1, 1, 0, 0, -3, -4, -3, -4.5, -2.5, -3.5);
        p.comb(t, FRONT, 1.2, -8, -0.5, 1.5, -1, 2, 0, -3.5, -5, -5.5);
        p.comb(t, FRONT, 1.2, -8, 4, 1.5, 1, 2, 0, -5.5, -4.5, -3.5);
        p.top(t, 0.6, new double[] {0.5, 0.9, 1, 0.6}, new double[] {1, 1.7, 1.5, 1}, new double[] {1, 1.9, 2.1, 1.3}, new double[] {1.1, 1.8, 2.2, 1.3}, new double[] {1, 1.6, 1.6, 1}, new double[] {0.5, 1, 0.9, 0.5});
        p.tuft(t, 2.2, -9.2, 0, 2, 2.4, -6, 54);
        p.tuft(t, -2.2, -9.2, 0.4, 2, 2.4, -8, -56);
        p.tuft(t, 0, -9.4, 2.6, 2, 2.4, -56, 4);
    }
}
