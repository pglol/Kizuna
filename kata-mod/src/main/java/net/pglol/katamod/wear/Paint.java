package net.pglol.katamod.wear;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Somebody being drawn: a 128 x 128 skin (Minecraft's, slim arms, at twice the detail) in two layers, the body and what stands a little off it, and solid pieces over
 * that. Garments and hair paint on it, in the order they're put on (see Slot).
 *
 * The flat skin. Areas: in half pixels: HEAD (16 wide 16 high 16 deep), BODY (16, 24, 8), ARM_R and ARM_L (6, 24, 8), LEG_R and LEG_L (8, 24, 8).
 * Faces: RIGHT FRONT LEFT BACK TOP BOTTOM. A pixel (x, y) is counted from a face's top left as you look at that face, so on a FRONT
 * x 0 is the body's own right; on a RIGHT x 0 is the back edge; on a LEFT x 0 is the front edge. y 0 is the top: a belt's at BODY
 * y 18 to 20, an elbow at ARM y 12, a wrist at y 19, the hand y 20 to 23, a knee at LEG y 12, an ankle y 20.
 *
 * The layers: UNDER is the body itself: skin, tops, trousers, socks, shoes. OVER stands 0.25 off it (0.5 on the head): jackets,
 * cuffs, hoods lying flat, hair off the head. Leave OVER clear wherever there's nothing.
 *
 * The flat skin is only what shows between the solid pieces, and what's seen from far away: every garment paints its colours there AND is
 * built solid over it (see shell).
 *
 * Solid pieces, in whole model pixels (painted at two to each), y DOWN, the front at -z, the body's right at -x:
 *   HEAD      x -4..4, y -8 (the crown) .. 0 (the chin), z -4 (the face) .. 4
 *   CHEST     x -4..4, y 0 (the neck) .. 8, z -2..2; HIPS the same box below, y 8..12
 *   ARM_R     x -2..1, y -2 (the shoulder) .. 4, z -2..2; FOREARM_R the same box, y 4..10 (the hand y 9..10)
 *   ARM_L     x -1..2, and FOREARM_L, the same way
 *   THIGH_R/L x -2..2, y 0..6, z -2..2; SHIN_R/L y 6..12 (the sole at 12)
 *   SKIRT_FRONT, SKIRT_BACK, SKIRT_SIDE  like HIPS, but swung with the legs (fixed at y 11): y 9..20, pieces at z -2.6, at z 2.6, at the sides
 * A piece that lies on the body starts 0.3 or more off it (0.6 on the head), or the two flicker through each other.
 */
public final class Paint {
    public static final int RIGHT = 0, FRONT = 1, LEFT = 2, BACK = 3, TOP = 4, BOTTOM = 5;
    public static final int[] ROUND = {RIGHT, FRONT, LEFT, BACK};

    public enum Area {
        HEAD(0, 0, 64, 0, 16, 16, 16), BODY(32, 32, 32, 64, 16, 24, 8), ARM_R(80, 32, 80, 64, 6, 24, 8), ARM_L(64, 96, 96, 96, 6, 24, 8),
        LEG_R(0, 32, 0, 64, 8, 24, 8), LEG_L(32, 96, 0, 96, 8, 24, 8);

        final int u, v, ou, ov;
        public final int w, h, d;

        Area(int u, int v, int ou, int ov, int w, int h, int d) {
            this.u = u;
            this.v = v;
            this.ou = ou;
            this.ov = ov;
            this.w = w;
            this.h = h;
            this.d = d;
        }

        public int across(int f) {
            return f == RIGHT || f == LEFT ? d : w;
        }

        public int down(int f) {
            return f == TOP || f == BOTTOM ? d : h;
        }
    }

    public static final Area[] ARMS = {Area.ARM_R, Area.ARM_L}, LEGS = {Area.LEG_R, Area.LEG_L};
    public static final boolean UNDER = false, OVER = true;

    /** ARGB, 128 x 128. */
    public final int[] skin = new int[128 * 128];
    public final List<Box> boxes = new ArrayList<>();
    /** The bare skin's colour and the hair's: for whatever shows either. */
    public final int flesh, hair;
    public final Random r;
    private final long seed;

    public Paint(int flesh, int hair, long seed) {
        this.flesh = flesh;
        this.hair = hair;
        this.seed = seed;
        r = new Random(seed);
    }

    // ---- colours (0xRRGGBB) ----

    /** Lighter or darker. Shadows go a little cool and lights a little warm, as they're drawn in an anime. */
    public static int mul(int rgb, float k) {
        float dr = k < 1 ? k * (1 - (1 - k) * 0.12f) : k, db = k < 1 ? Math.min(1, k + (1 - k) * 0.10f) : k * (1 - (k - 1) * 0.2f);
        return clamp((rgb >> 16 & 255) * dr) << 16 | clamp((rgb >> 8 & 255) * k) << 8 | clamp((rgb & 255) * db);
    }

    private static int clamp(float v) {
        return Math.max(0, Math.min(255, Math.round(v)));
    }

    public static int mix(int a, int b, float k) {
        int x = 0;
        for (int s = 0; s <= 16; s += 8) x |= Math.round((a >> s & 255) * (1 - k) + (b >> s & 255) * k) << s;
        return x;
    }

    // ---- the flat skin ----

    private int at(Area a, boolean over, int f, int x, int y) {
        int u = over ? a.ou : a.u, v = over ? a.ov : a.v;
        switch (f) {
            case RIGHT -> v += a.d;
            case FRONT -> { u += a.d; v += a.d; }
            case LEFT -> { u += a.d + a.w; v += a.d; }
            case BACK -> { u += a.d + a.w + a.d; v += a.d; }
            case TOP -> u += a.d;
            default -> u += a.d + a.w;
        }
        return (v + y) * 128 + u + x;
    }

    /** One pixel, exactly this colour. */
    public void px(Area a, boolean over, int face, int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < a.across(face) && y < a.down(face)) skin[at(a, over, face, x, y)] = 0xFF000000 | rgb;
    }

    /** What's there (0: nothing). */
    public int get(Area a, boolean over, int face, int x, int y) {
        return x >= 0 && y >= 0 && x < a.across(face) && y < a.down(face) ? skin[at(a, over, face, x, y)] : 0;
    }

    public void clear(Area a, boolean over, int face, int x, int y) {
        if (x >= 0 && y >= 0 && x < a.across(face) && y < a.down(face)) skin[at(a, over, face, x, y)] = 0;
    }

    /** A pixel of cloth: the colour as the light falls there (edges and the bottom darker, a little uneven). */
    public void cloth(Area a, boolean over, int face, int x, int y, int rgb) {
        int n = a.across(face);
        float k = (face == BACK ? 0.95f : face == FRONT ? 1.02f : face == TOP ? 1.05f : face == BOTTOM ? 0.8f : 0.96f) - (face < TOP && (x == 0 || x == n - 1) ? 0.05f : 0)
            - (face < TOP ? 0.08f * y / a.h : 0) + (r.nextFloat() - 0.5f) * 0.05f;
        px(a, over, face, x, y, mul(rgb, k));
    }

    /** A rectangle of cloth on one face (both corners in it). */
    public void rect(Area a, boolean over, int face, int x0, int y0, int x1, int y1, int rgb) {
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) cloth(a, over, face, x, y, rgb);
    }

    /** Rows y0 to y1 all the way round, and the end caps if it gets to them. */
    public void wrap(Area a, boolean over, int y0, int y1, int rgb) {
        for (int f : ROUND) rect(a, over, f, 0, y0, a.across(f) - 1, Math.min(y1, a.h - 1), rgb);
        if (y0 <= 0) rect(a, over, TOP, 0, 0, a.w - 1, a.d - 1, rgb);
        if (y1 >= a.h - 1) rect(a, over, BOTTOM, 0, 0, a.w - 1, a.d - 1, rgb);
    }

    /** Both arms, from the shoulder down to this row (7 a short sleeve, 12 to the elbow, 19 a long one). */
    public void sleeves(boolean over, int to, int rgb) {
        for (Area a : ARMS) wrap(a, over, 0, to, rgb);
    }

    /** Both legs from the hip to this row (11 shorts, 20 long), and the seat of them at the bottom of the body. */
    public void trousers(int to, int rgb) {
        for (Area a : LEGS) wrap(a, UNDER, 0, to, rgb);
        wrap(Area.BODY, UNDER, 20, 23, rgb);
    }

    /** Folds: a few darker and lighter pixels down a limb's or a body's cloth, so it isn't flat. Uses what's there already. */
    public void folds(Area a, boolean over, int y0, int y1, float how) {
        for (int f : ROUND) {
            int n = a.across(f), x = r.nextInt(n);
            for (int y = y0; y <= y1; y++) {
                if (r.nextInt(3) == 0) x = Math.max(0, Math.min(n - 1, x + r.nextInt(3) - 1));
                int c = get(a, over, f, x, y);
                if (c != 0 && r.nextInt(4) != 0) px(a, over, f, x, y, mul(c & 0xFFFFFF, 1 - how));
                int l = get(a, over, f, x - 1, y);
                if (l != 0 && r.nextInt(3) == 0) px(a, over, f, x - 1, y, mul(l & 0xFFFFFF, 1 + how * 0.7f));
            }
        }
    }

    // ---- solid pieces ----

    /** A box: its corner nearest the body's right, top and front (x, y, z), then its size. Paint it next: fill, fade, strands, px. */
    public Box box(Limb limb, double x, double y, double z, double w, double h, double d) {
        Box b = new Box(limb, (float) x, (float) y, (float) z, (float) w, (float) h, (float) d, seed * 31 + boxes.size() * 7919L);
        boxes.add(b);
        return b;
    }

    /**
     * Cloth round a limb, standing this far off it, from y0 to y1 (the limb's own y): a solid sleeve, a trouser leg, the body of a jacket.
     * Give neighbours different distances (the body 0.5, the arms 0.3) or they flicker where they meet. Paint it next: cloth, knit...
     */
    public Box shell(Limb l, double out, double y0, double y1) {
        return switch (l) {
            case HEAD -> box(l, -4 - out, y0, -4 - out, 8 + 2 * out, y1 - y0, 8 + 2 * out);
            case ARM_R, FOREARM_R -> box(l, -2 - out, y0, -2 - out, 3 + 2 * out, y1 - y0, 4 + 2 * out);
            case ARM_L, FOREARM_L -> box(l, -1 - out, y0, -2 - out, 3 + 2 * out, y1 - y0, 4 + 2 * out);
            case THIGH_R, SHIN_R, THIGH_L, SHIN_L -> box(l, -2 - out, y0, -2 - out, 4 + 2 * out, y1 - y0, 4 + 2 * out);
            default -> box(l, -4 - out, y0, -2 - out, 8 + 2 * out, y1 - y0, 4 + 2 * out);
        };
    }

    /** The colours of a head of hair: where it grows, its ends, the light on it, and the shadow in it. */
    public record Tone(int root, int tip, int sheen, int deep) {
        /** As it's drawn in an anime: a cool sheen on dark hair, a pale one on light. */
        public static Tone of(int root, int tip) {
            int l = ((root >> 16 & 255) * 3 + (root >> 8 & 255) * 6 + (root & 255)) / 10;
            return new Tone(root, tip, l < 70 ? mix(mix(root, 0x8A80B8, 0.42f), root, 0.1f) : mix(root, l < 150 ? 0xFFD9B0 : 0xFFFFFF, 0.4f), mix(mul(root, 0.62f), 0x1B1630, 0.25f));
        }
    }

    /**
     * A lock of hair, in blocks: along a line through these points (x y z, three of them or more, from the root to the tip), w wide and
     * d thick, each block overlapping the last and a step narrower, the end blunt. It's squared up to the side of the head it lies on.
     * segs: how many blocks it's made of (3 at most).
     */
    public void lock(Limb limb, Tone t, double w, double d, int segs, double hang, double... pts) {
        run(limb, t, w, d, segs, hang, true, pts);
    }

    /** The same, but as thick at the end as at the start: a loc, a braid, a tied tail. */
    public void rope(Limb limb, Tone t, double w, double d, int segs, double hang, double... pts) {
        run(limb, t, w, d, segs, hang, false, pts);
    }

    private static double[] along(double[] q, double t) {
        int n = q.length / 3 - 1;
        double f = Math.min(t * n, n - 1e-9);
        int i = (int) f;
        f -= i;
        double[] out = new double[3];
        for (int a = 0; a < 3; a++) {
            double p1 = q[i * 3 + a], p2 = q[i * 3 + 3 + a], p0 = i > 0 ? q[i * 3 - 3 + a] : 2 * p1 - p2, p3 = i + 2 <= n ? q[i * 3 + 6 + a] : 2 * p2 - p1;
            out[a] = 0.5 * (2 * p1 + (p2 - p0) * f + (2 * p0 - 5 * p1 + 4 * p2 - p3) * f * f + (3 * p1 - p0 - 3 * p2 + p3) * f * f * f);
        }
        return out;
    }

    private static double[] unit(double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        return l < 1e-6 ? new double[] {0, 0, -1} : new double[] {x / l, y / l, z / l};
    }

    /** To the nearest half pixel, and never thinner than this. */
    private static double half(double v, double least) {
        return Math.max(least, Math.round(v * 2) / 2.0);
    }

    private void run(Limb limb, Tone t, double w, double d, int segs, double hang, boolean point, double[] pts) {
        double mid = limb == Limb.HEAD ? -3.5 : 4;
        segs = point ? Math.max(1, Math.min(segs, 3)) : segs;
        double length = 0;
        double[][] at = new double[segs + 1][];
        for (int i = 0; i <= segs; i++) {
            at[i] = along(pts, i / (double) segs);
            if (i > 0) length += Math.sqrt(Math.pow(at[i][0] - at[i - 1][0], 2) + Math.pow(at[i][1] - at[i - 1][1], 2) + Math.pow(at[i][2] - at[i - 1][2], 2));
        }
        // Which side of the head it lies on: squared up to that face, as a block would be (a little turned near the corners).
        double[] c = along(pts, 0.6);
        double way = Math.toDegrees(Math.atan2(c[0], -c[2])), turn = Math.toRadians(Math.round(way / 90) * 90 + Math.max(-15, Math.min(15, (way - Math.round(way / 90) * 90) * 0.35)));
        double fx = Math.sin(turn), fz = -Math.cos(turn);
        float[] streak = new float[16];
        for (int i = 0; i < 16; i++) streak[i] = 0.92f + r.nextFloat() * 0.16f;
        float band = 0.26f + r.nextFloat() * 0.1f;
        for (int i = 0; i < segs; i++) {
            double[] p = at[i], q = at[i + 1], down = unit(q[0] - p[0], q[1] - p[1], q[2] - p[2]);
            // out: the face it lies on, or straight up where it runs over the top
            double ox = fx, oy = 0, oz = fz;
            if (Math.abs(ox * down[0] + oz * down[2]) > 0.75) {
                ox = 0;
                oy = -1;
                oz = 0;
            }
            double dot = ox * down[0] + oy * down[1] + oz * down[2];
            double[] n = unit(ox - dot * down[0], oy - dot * down[1], oz - dot * down[2]);
            double[] s = {n[1] * down[2] - n[2] * down[1], n[2] * down[0] - n[0] * down[2], n[0] * down[1] - n[1] * down[0]};
            // it steps down in width, block by block, and ends blunt
            double step = !point || segs == 1 ? 1 : i == segs - 1 ? 0.5 : i == segs - 2 && segs > 2 ? 0.85 : 1;
            double hw = half(w * step, 1) / 2, hd = half(d * (point && i == segs - 1 ? 0.8 : 1), 0.8) / 2 - i * 0.03;
            double len = Math.sqrt(Math.pow(q[0] - p[0], 2) + Math.pow(q[1] - p[1], 2) + Math.pow(q[2] - p[2], 2)), over = i > 0 ? 0.35 : 0, more = i < segs - 1 ? 0.1 : 0;
            Box b = box(limb, 0, 0, 0, hw * 2, len + over + more, hd * 2);
            b.hair = true;
            b.free = new float[8][];
            for (int k = 0; k < 8; k++) {
                double a = (k & 1) == 0 ? -hw : hw, e = (k & 2) == 0 ? -over : len + more, o = (k & 4) == 0 ? hd : -hd;
                b.free[k] = new float[] {(float) (p[0] + down[0] * e + s[0] * a + n[0] * o), (float) (p[1] + down[1] * e + s[1] * a + n[1] * o), (float) (p[2] + down[2] * e + s[2] * a + n[2] * o)};
            }
            b.about((float) pts[0], (float) pts[1], (float) pts[2]).hang((float) hang);
            for (int f = 0; f < 6; f++) {
                int across = b.across(f), m = b.down(f);
                for (int j = 0; j < m; j++) for (int x = 0; x < across; x++) {
                    float k = f == TOP ? i / (float) segs : f == BOTTOM ? (i + 1) / (float) segs : (i + (j + 0.5f) / m) / segs, v = streak[(x * 5 + f + i * 3) & 15];
                    int col = mix(t.root, t.tip, Math.max(0, Math.min(1, (k - 0.45f) * 2)));
                    float off = Math.abs(k - band - (x % 2 == 0 ? 0.035f : -0.03f) - (v - 1) * 0.3f);
                    if (f == FRONT && off < 0.085f) col = mix(col, t.sheen, 0.95f);
                    else if (f != BACK && f < TOP && off < 0.15f) col = mix(col, t.sheen, 0.4f);
                    if (k < 0.08f) col = mix(col, t.deep, 0.45f);
                    if (f == BACK || f == BOTTOM) col = mix(col, t.deep, 0.8f);
                    else if (f == RIGHT || f == LEFT) col = mix(col, t.deep, 0.45f);
                    else if (f == FRONT && (j == m - 1 || across > 3 && (x == 0 || x == across - 1))) col = mix(col, t.deep, 0.3f);
                    b.px(f, x, j, mul(col, v));
                }
            }
        }
    }

    /** Hair's colours on a block, by how high up the head each pixel is: shadow under the layer above, a broken band of sheen, darker ends. */
    public Box strands(Box b, Tone t, double top, double end, int column) {
        b.hair = true;
        for (int f = 0; f < 6; f++) for (int j = 0; j < b.down(f); j++) for (int x = 0; x < b.across(f); x++) {
            double y = f == TOP ? b.y : f == BOTTOM ? b.y + b.h : b.y + (j + 0.5) / 2, k = Math.max(0, Math.min(1, (y - top) / Math.max(0.5, end - top)));
            int h = (x + column * 3) * 0x45D9F3B ^ (f == BACK ? 7 : 1) * 0x119DE1F3;
            float v = 0.93f + ((h >>> 8 & 7) / 7f) * 0.14f;
            double off = Math.abs(y - (top + 1.2 + (column % 4) * 0.3 + (h >>> 14 & 3) * 0.45));
            int c = mix(t.root, t.tip, (float) Math.max(0, Math.min(1, (k - 0.5) * 2)));
            if (f == TOP) c = mix(c, t.sheen, ((h ^ j * 0x2F1B) >>> 5 & 3) == 0 ? 0.4f : 0.08f);
            else if (off < 0.55 && (h >>> 20 & 7) != 0) c = mix(c, t.sheen, 0.85f);
            else if (off < 1.1) c = mix(c, t.sheen, 0.35f);
            if (k > 0.82 && f < TOP) c = mix(c, t.deep, 0.3f);
            if (f == BOTTOM) c = mix(c, t.deep, 0.8f);
            b.px(f, x, j, mul(c, v));
        }
        return b;
    }

    /** A box on a side of the head as you look at that side: u across from its left (0 to 8), y down the head, from in to out off its face. */
    public Box on(int face, double u, double y, double w, double h, double in, double out) {
        return switch (face) {
            case FRONT -> box(Limb.HEAD, u - 4, y, -4 - out, w, h, out - in);
            case BACK -> box(Limb.HEAD, 4 - u - w, y, 4 + in, w, h, out - in);
            case RIGHT -> box(Limb.HEAD, -4 - out, y, 4 - u - w, out - in, h, w);
            default -> box(Limb.HEAD, 4 + in, y, u - 4, out - in, h, w);
        };
    }

    /**
     * A layer of hair on one side of the head: square columns side by side, joined into one mass, each cut to its own length, so the
     * edge goes up and down in steps. out: how far the layer stands off the head (the one under it less, the one over it more). top: where
     * it starts. u: where the first column starts, as you look at that side (-0.5 is round the corner), w: how wide each is. lean: the
     * ends step over to that side (-1 left, 1 right, 0 straight). kick: degrees the whole layer stands away at the bottom. hang: as a Box's.
     * ends: how far down each column comes (-8 the crown, 0 the chin; 99: leave a gap).
     */
    public void comb(Tone t, int face, double out, double top, double u, double w, double lean, double kick, double hang, double... ends) {
        out += 0.06 + face * 0.01; // (clear of the flat layer off the head, and of the sides beside it)
        for (int i = 0; i < ends.length; i++) {
            if (ends[i] > 90) continue;
            double at = u + i * w, len = ends[i] - top, rise = (i * 5 % 3) * 0.2, tip = Math.min(1.5, Math.max(0.5, Math.round(len * 0.5) / 2.0)), low = len > 3.5 ? Math.max(1, Math.round(len * 0.5) / 2.0) : 0;
            Box[] made = {on(face, at, top, w, len - tip - low + 0.02, out - 1, out + rise), low > 0 ? on(face, at + lean * 0.5, top + len - tip - low, w, low, out - 0.95, out + rise - 0.05) : null,
                on(face, at + lean * (low > 0 ? 1 : 0.5) + (lean > 0 ? w - Math.max(0.5, w / 2) : lean < 0 ? 0 : i % 2 == 0 ? 0 : w - Math.max(0.5, w / 2)), top + len - tip, Math.max(0.5, w / 2), tip, out - 0.7, out + rise + (kick > 0 ? 0.35 : -0.1))};
            for (Box b : made) if (b != null) {
                strands(b, t, top, Math.max(ends[i], top + 3), i + face * 11);
                b.about((float) (face == RIGHT ? -4 - out + 1 : face == LEFT ? 4 + out - 1 : 0), (float) top, (float) (face == FRONT ? -4 - out + 1 : face == BACK ? 4 + out - 1 : 0));
                b.turn(face == FRONT ? (float) -kick : face == BACK ? (float) kick : 0, 0, face == RIGHT ? (float) kick : face == LEFT ? (float) -kick : 0);
                b.hang((float) hang);
            }
        }
    }

    /**
     * The top of the hair: a field of square blocks over the crown, each row front to back, each number how high that block stands over
     * the head (0.5 to 3). Rows go from the body's right to its left.
     */
    public void top(Tone t, double out, double[]... rows) {
        out += 0.13;
        double w = (8 + 2 * out) / rows.length;
        for (int i = 0; i < rows.length; i++) for (int j = 0; j < rows[i].length; j++) {
            double d = (8 + 2 * out) / rows[i].length, h = rows[i][j];
            if (h <= 0) continue;
            Box b = box(Limb.HEAD, -4 - out + i * w, -8 - h, -4 - out + j * d, w, h + 0.6, d);
            strands(b, t, -9.6, -5, i * 3 + j * 5);
        }
    }

    /** A tuft: a block of hair kicked up or out, and a smaller one on its end. From (x, y, z), this long, turned (degrees): pitch tips it forward (+) or back, roll to the body's right (-) or left. */
    public void tuft(Tone t, double x, double y, double z, double w, double len, double pitch, double roll) {
        for (int i = 0; i < 2; i++) {
            double ww = i == 0 ? w : Math.max(0.5, w / 2), l = i == 0 ? len * 0.65 : len * 0.4;
            Box b = box(Limb.HEAD, x - ww / 2, i == 0 ? y - l : y - len, z - ww / 2, ww, l, ww);
            strands(b, t, y - len - 0.5, y + 2, i);
            b.about((float) x, (float) y, (float) z).turn((float) pitch, 0, (float) roll);
        }
    }

    /** The same to both sides: made once for the right, and again mirrored for the left. */
    public void both(java.util.function.BiConsumer<Integer, Boolean> make) {
        make.accept(-1, true);
        make.accept(1, false);
    }

    /** A hat going on: hair that's above this (head pixels: -8 the crown) is pressed away, and on the layer off the head as well. */
    public void tuck(double above) {
        boxes.removeIf(b -> b.hair && b.limb == Limb.HEAD && b.middle() < above);
        int rows = (int) Math.ceil(above + 8) * 2;
        for (int f : ROUND) for (int y = 0; y < rows; y++) for (int x = 0; x < 16; x++) clear(Area.HEAD, OVER, f, x, y);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) clear(Area.HEAD, OVER, TOP, x, y);
    }
}
