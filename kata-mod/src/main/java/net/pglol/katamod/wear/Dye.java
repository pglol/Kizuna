package net.pglol.katamod.wear;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;

/** Hair in two colours: whatever the style, which parts of it are the second one. */
public final class Dye {
    private Dye() {}

    public static final String[] WAYS = {"None", "Dyed ends", "Split", "Streaks", "Front pieces", "Underlayer", "Roots"};
    public static final int NONE = 0, ENDS = 1, SPLIT = 2, STREAKS = 3, FRONTS = 4, UNDER_LAYER = 5, ROOTS = 6;

    private static float light(int c) {
        return ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10f;
    }

    /** The same pixel as if the hair were that colour: as light or dark beside it as it was. */
    private static int as(int c, int was, int now, float much) {
        float k = Math.max(0.55f, Math.min(1.4f, (float) Math.pow((light(c) + 14) / (light(was) + 14), 0.55)));
        return 0xFF000000 | mix(c & 0xFFFFFF, mul(now, k), much);
    }

    /** Once the hair's been cut (and before anything goes over it). */
    static void dye(Paint p, int way, int was, int now) {
        if (way <= NONE || way >= WAYS.length) return;
        double low = -8, high = -8;
        for (Box b : p.boxes) if (b.hair) {
            low = Math.max(low, bottom(b));
            for (float[] q : b.corners()) high = Math.min(high, q[1]);
        }
        // (hair that stands up has its ends at the top)
        double tall = high < -11.4 ? high + (-8 - high) * 0.4 : -99;
        for (Box b : p.boxes) {
            if (!b.hair) continue;
            float[][] c = b.corners();
            double x = 0, z = 0, top = 99, end = -99;
            for (float[] q : c) {
                x += q[0] / 8;
                z += q[2] / 8;
                top = Math.min(top, q[1]);
                end = Math.max(end, q[1]);
            }
            double out = Math.max(Math.abs(x), Math.abs(z));
            // (each strand takes it a little higher or lower than the next)
            double uneven = (((int) Math.floor(x + 20) * 0x45D9F3B ^ (int) Math.floor(z + 20) * 0x119DE1F3) >>> 9 & 3) * 0.75 - 1.1;
            for (int f = 0; f < 6; f++) for (int j = 0; j < b.down(f); j++) for (int i = 0; i < b.across(f); i++) {
                int at = j * b.across(f) + i, v = b.faces[f][at];
                if (v == 0) continue;
                double y = f == TOP ? top : f == BOTTOM ? end : top + (end - top) * (j + 0.5) / b.down(f);
                float much = switch (way) {
                    case ENDS -> tall > -90 && (low < 0 || y < -8) ? step((tall - y - uneven * 0.5) / 1.2) : step((y + uneven - (low - Math.max(2.5, (low + 8) * 0.42))) / 1.5);
                    case SPLIT -> x > 0 || x > -0.3 && x == 0 ? 1 : 0;
                    case STREAKS -> (Math.floorMod((int) Math.floor((Math.abs(x) > Math.abs(z) ? z : x) * 0.9 + 40), 4) == 0) ? 1 : 0;
                    case FRONTS -> z < -2.6 && Math.abs(x) > 1.9 ? 1 : 0;
                    case UNDER_LAYER -> y > -3.4 && out < 5.05 || y > 1.5 ? 1 : 0;
                    default -> step((-6.6 - y + uneven) / 1.4);
                };
                if (much > 0) b.faces[f][at] = as(v, was, now, much);
            }
        }
        // the flat hair on the head goes the same way
        for (int f = 0; f < 5; f++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) for (boolean over : new boolean[] {UNDER, OVER}) {
            int v = p.get(Area.HEAD, over, f, x, y);
            if (v == 0 || !over && v != 0 && p.get(Area.HEAD, OVER, f, x, y) == 0) continue;
            double at = f == FRONT || f == TOP ? x / 2.0 - 4 : f == BACK ? 4 - x / 2.0 : f == RIGHT ? -4 : 4;
            boolean on = switch (way) {
                case SPLIT -> at >= 0;
                case UNDER_LAYER -> f != TOP && f != FRONT && y > 8;
                case ROOTS -> f == TOP || y < 3;
                case ENDS -> tall < -90 && low < -1 && f != TOP && y > 10;
                default -> false;
            };
            if (on) p.px(Area.HEAD, over, f, x, y, as(v, was, now, 1) & 0xFFFFFF);
        }
    }

    private static double bottom(Box b) {
        double m = -99;
        for (float[] q : b.corners()) m = Math.max(m, q[1]);
        return m;
    }

    /** Over two steps, not a smooth fade: it's drawn in blocks. */
    private static float step(double k) {
        return k <= 0 ? 0 : k < 0.5 ? 0.5f : 1;
    }
}
