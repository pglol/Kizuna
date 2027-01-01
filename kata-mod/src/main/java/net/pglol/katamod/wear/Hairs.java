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

    /** n, moved by up to this much either way: no two locks are quite alike. */
    private static double near(Paint p, double n, double by) {
        return n + (p.r.nextDouble() - 0.5) * 2 * by;
    }

    /** Locks off the crown, all the way round and in layers, each layer longer and lying under the one above. a: degrees round from the front (right is 90). */
    private static double[] round(double a, double out, double y) {
        double r = Math.toRadians(a), x = -Math.sin(r), z = -Math.cos(r), k = out / Math.max(Math.abs(x), Math.abs(z)) * 0.55 + out * 0.5; // (between a square head and a round one)
        return new double[] {x * k, y, z * k};
    }

    private static void layer(Paint p, Tone t, double from, double to, int n, double w, double top, double out, double low, double flick, int segs, double hang, double uneven) {
        for (int i = 0; i < n; i++) {
            double a = near(p, from + (to - from) * (i + 0.5) / n, 3), l = near(p, low, uneven);
            double[] r = round(a, 2.2, top), m = round(near(p, a, 3), out + 0.35, (top + l) * 0.5 - 0.8), q = round(near(p, a, 2), out + 0.15, l - 1.6), e = round(near(p, a, 9), out + near(p, flick, 0.35), l);
            p.lock(Limb.HEAD, t, near(p, w, 0.25), 0.95, segs, hang, r[0], r[1], r[2], m[0], m[1], m[2], q[0], q[1], q[2], e[0], e[1], e[2]);
        }
    }

    /** The crown: locks that turn out from a whorl a little behind the middle, over the edge and into the layer below. */
    static void crown(Paint p, Tone t, int n, double w, double out, double low) {
        for (int i = 0; i < n; i++) {
            double a = near(p, 360.0 * i / n, 6);
            double[] m = round(a + 18, 2.6, -9.5), q = round(a + 8, out - 0.1, -8.7), e = round(a, out + 0.5, near(p, low, 0.5));
            p.lock(Limb.HEAD, t, near(p, w, 0.2), 0.9, 4, 0, 0.3, -9.1, 0.9, m[0] + 0.15, m[1], m[2] + 0.45, q[0], q[1], q[2], e[0], e[1], e[2]);
        }
    }

    /** Short and messy, blown to one side: three layers of pointed locks, a fringe that parts over one eye, loose tufts at the crown. */
    private static void windswept(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 9, 13, 4);
        layer(p, t, 62, 298, 13, 2.5, -8.1, 4.5, -1.2, 0.7, 4, 0, 0.7);
        layer(p, t, 50, 310, 12, 2.6, -8.7, 4.75, -3.4, 1.2, 4, 0, 0.6);
        layer(p, t, 30, 330, 10, 2.5, -9.1, 4.7, -5.6, 1.5, 3, 0, 0.5);
        crown(p, t, 11, 2.7, 4.5, -6.6);
        double[][] fringe = {{-3.9, -3.2}, {-2.6, -4.5}, {-1.5, -3.0}, {-0.6, -4.9}, {1.1, -4.3}, {2.3, -3.1}, {3.4, -2.2}, {4.3, -1.2}};
        for (int i = 0; i < 8; i++) {
            double x = fringe[i][0], y = fringe[i][1], from = 0.9;
            p.lock(Limb.HEAD, t, 1.9, 0.8, 4, 0, from + x * 0.25, -8.9, -2.2, from + x * 0.62, -8.5, -4.7, x * 0.95, -6.4, -5.25, x + (x < 0 ? -0.5 : 0.7), y, -4.9);
        }
        double[][] tufts = {{1, -8.6, -1, 2.6, -10.4, -2.2, 5.1, -9.6, -3}, {0, -8.6, 0, -1.4, -10.7, -0.8, -3.6, -10.4, -2.2}, {0.5, -8.6, 1, 1.4, -10.8, 1.6, 3.9, -10.5, 2.6}, {-1, -8.6, 1, -2.6, -10.3, 2, -5, -9.2, 2.6}, {0, -8.5, 2, 0.3, -10.3, 3.8, 0.9, -9.3, 6}, {0.6, -8.7, -0.5, 0.4, -11, -0.6, 2.2, -11.6, -1.7}};
        for (double[] q : tufts) p.lock(Limb.HEAD, t, 1.9, 0.8, 3, 0, q);
    }

    /** Full and layered at the crown, strands that frame the face, thinning to long loose ends down the neck. */
    private static void wolf(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 4);
        layer(p, t, 118, 242, 9, 2.1, -6.5, 4.5, 6.2, 0.9, 5, 0.5, 1.2);
        layer(p, t, 100, 260, 10, 2.3, -7.6, 4.8, 2.8, 1.5, 5, 0.3, 0.8);
        layer(p, t, 62, 298, 13, 2.5, -8.4, 4.9, -1.0, 1.7, 4, 0, 0.8);
        layer(p, t, 40, 320, 11, 2.6, -9.2, 4.9, -4.2, 1.8, 4, 0, 0.7);
        crown(p, t, 11, 2.8, 4.7, -6.3);
        for (int s = -1; s <= 1; s += 2) {
            p.lock(Limb.HEAD, t, 1.7, 0.8, 5, 0.35, s * 1.2, -8.8, -3, s * 4.2, -7.6, -4.9, s * 4.7, -2, -4.7, s * 4.3, 1.6, -4.4, s * 4.9, 4.6, -4);
            p.lock(Limb.HEAD, t, 1.5, 0.7, 5, 0.3, s * 1.6, -8.8, -2, s * 4.8, -7, -3.9, s * 5.1, -1.5, -3.6, s * 4.7, 2.6, -3.4);
        }
        double[][] fringe = {{-3.3, -2.9}, {-2.2, -4.2}, {-1.2, -2.5}, {0.2, -4.6}, {1.2, -3.0}, {2.3, -4.1}, {3.4, -2.6}};
        for (double[] f : fringe) p.lock(Limb.HEAD, t, 1.7, 0.75, 4, 0, -0.4 + f[0] * 0.3, -9.1, -2, -0.3 + f[0] * 0.75, -8.9, -5, f[0], -6, -5.5, f[0] + (f[0] < 0 ? 0.5 : 0.6), f[1], -4.95);
        double[][] tufts = {{0, -8.7, 0, 1.8, -10.8, -0.6, 4.4, -10.2, -1.2}, {0, -8.7, 0.5, -2, -10.7, 0.2, -4.6, -9.8, -0.4}, {0, -8.7, 1, 0.6, -10.9, 2, 1.8, -10.3, 4.4}, {-0.5, -8.7, 1, -1.8, -10.6, 2.4, -2.8, -9.7, 5}};
        for (double[] q : tufts) p.lock(Limb.HEAD, t, 2, 0.8, 3, 0, q);
    }
}
