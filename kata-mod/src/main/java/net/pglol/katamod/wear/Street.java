package net.pglol.katamod.wear;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;
import static net.pglol.katamod.wear.Rail.in;

/** What the clothes shop in the mall sells: tops, jackets and bottoms for the street. How they're put together comes first, then each of them. */
final class Street {
    private Street() {}

    static void hang() {
        tops();
        jackets();
        bottoms();
    }

    // ---- patterns ----

    /** A pattern in cloth: the colour at a pixel (-1: the cloth's own). i and j are counted over the whole body, so that it carries on from piece to piece. */
    private interface Weave {
        int at(int f, int i, int j);
    }

    /** Cloth with a pattern in it; the folds still show through. */
    private static Box cover(Box b, int rgb, double how, Weave w) {
        creases(b.cloth(rgb, 0), rgb, how);
        if (w == null) return b;
        int down = (int) Math.round(b.y * 2) + switch (b.limb) {
            case ARM_R, FOREARM_R, ARM_L, FOREARM_L -> 4;
            case THIGH_R, SHIN_R, THIGH_L, SHIN_L -> 24;
            default -> 0;
        };
        float own = light(rgb);
        for (int f = 0; f < 6; f++) {
            int side = (int) Math.round(switch (f) {
                case RIGHT -> 8 - b.z - b.d;
                case LEFT -> 8 + b.z;
                case BACK -> 8 - b.x - b.w;
                default -> 8 + b.x;
            } * 2);
            for (int j = 0; j < b.down(f); j++) for (int i = 0; i < b.across(f); i++) {
                int c = w.at(f, i + side, j + (f == BOTTOM ? b.ph - 1 : 0) + down);
                int was = b.faces[f][j * b.across(f) + i];
                if (c >= 0 && was != 0) b.px(f, i, j, mul(c, Math.max(0.7f, Math.min(1.15f, light(was & 0xFFFFFF) / own))));
            }
        }
        return b;
    }

    /** Folds as they're drawn in an anime: long and soft, from a side seam inwards and down, a lit edge over each. how: how many. */
    private static void creases(Box b, int rgb, double how) {
        int low = mul(rgb, 0.87f), mid = mul(rgb, 0.93f), lit = mul(rgb, 1.06f), turn = (int) Math.round((b.x + b.y * 3 + b.limb.ordinal() * 5) * 2);
        for (int f = 0; f < 4; f++) {
            int n = b.across(f), m = b.down(f), many = (int) Math.round(how * m / 5.5);
            if (n < 5 || m < 6) continue;
            for (int q = 0; q < many; q++) {
                boolean left = (q + f + turn & 1) == 0;
                int y = 1 + over(turn + f * 3 + q * (m / Math.max(1, many) + 1), m - 3), long_ = Math.min(n * 2 / 3, 3 + over(turn + q * 5 + f, 4));
                for (int k = 0; k < long_; k++) {
                    int x = left ? k : n - 1 - k, j = y + k * 2 / 3;
                    if (j > m - 2) break;
                    b.px(f, x, j, k > long_ - 2 ? mid : low);
                    if (k < long_ - 1) b.px(f, x, j + 1, mid);
                    if (k > 0 && j > 0) b.px(f, x, j - 1, lit);
                }
            }
        }
    }

    private static float light(int rgb) {
        return 8 + ((rgb >> 16 & 255) * 3 + (rgb >> 8 & 255) * 6 + (rgb & 255)) / 10f;
    }

    private static int over(int i, int n) {
        return Math.floorMod(i, n);
    }

    private static Weave stripes(int every, int thick, int rgb) {
        return (f, i, j) -> over(j, every) < thick ? rgb : -1;
    }

    /** A check: broad bands that cross, and a fine line between them. */
    private static Weave check(int base, int band, int line, int n) {
        int half = mix(base, band, 0.55f);
        return (f, i, j) -> {
            int a = over(i, n), b = over(j, n);
            boolean x = a < n / 2, y = b < n / 2;
            if (b == n * 3 / 4 || a == n * 3 / 4) return mix(line, x && y ? band : base, b == n * 3 / 4 && a == n * 3 / 4 ? 0 : 0.3f);
            return x && y ? band : x || y ? half : -1;
        };
    }

    /** Denim: a slanting twill, worn pale where it rubs. */
    private static Weave denim(int rgb) {
        int pale = mul(rgb, 1.13f), low = mul(rgb, 0.92f);
        return (f, i, j) -> over(i + j, 4) == 0 ? pale : over(i + j, 4) == 2 && (i & 1) == 0 ? low : -1;
    }

    /** Ribs that run down, for cuffs and hems and necks. */
    private static Weave rib(int rgb) {
        int low = mul(rgb, 0.78f);
        return (f, i, j) -> (i & 1) == 0 ? low : -1;
    }

    /** Little flowers set out in rows, each other row between the last, with a leaf to each. */
    private static Weave flowers(int petal, int other, int heart, int leaf) {
        return (f, i, j) -> {
            int row = Math.floorDiv(j, 6), x = over(i + (row & 1) * 4, 8), y = over(j, 6), c = (row + Math.floorDiv(i + (row & 1) * 4, 8) & 1) == 0 ? petal : other;
            if (x == 2 && y == 2) return heart;
            if ((x == 1 || x == 3) && y == 2 || x == 2 && (y == 1 || y == 3)) return c;
            if ((x == 1 || x == 3) && (y == 1 || y == 3)) return mul(c, 0.82f);
            return x == 5 && (y == 3 || y == 4) || x == 6 && y == 2 ? leaf : -1;
        };
    }

    /** Big open flowers and broad leaves, for a holiday shirt. */
    private static Weave blooms(int petal, int heart, int leaf) {
        String[] g = {"..11...2....", ".1441.22....", "114411.2....", ".1111...11..", "..11...1441.", ".2....114411", "222....1111.", ".22.....11..", "..........2.", ".....2...22."};
        int[] c = {petal, leaf, 0, heart};
        return (f, i, j) -> {
            char k = g[over(j, 10)].charAt(over(i, 12));
            return k == '.' ? -1 : c[k - '1'];
        };
    }

    /** Waves that overlap like scales. */
    private static Weave waves(int line, int inner) {
        String[] g = {"..1111..", ".1....1.", "1..22..1", "1.2..2.1"};
        return (f, i, j) -> {
            int row = Math.floorDiv(j, 4);
            char k = g[over(j, 4)].charAt(over(i + (row & 1) * 4, 8));
            return k == '1' ? line : k == '2' ? inner : -1;
        };
    }

    /** Stitched crosses and bars, as a mended work jacket has. */
    private static Weave sashiko(int thread) {
        return (f, i, j) -> {
            int x = over(i, 6), y = over(j, 6);
            return y == 3 && x != 0 && x != 3 || x == 3 && y != 0 && y != 3 ? thread : -1;
        };
    }

    /** Arrow feathers, in columns. */
    private static Weave arrows(int rgb) {
        return (f, i, j) -> {
            int x = over(i, 8), half = x < 4 ? x : 7 - x;
            return over(j + half + (Math.floorDiv(i, 8) & 1) * 4, 8) < 4 ? rgb : -1;
        };
    }

    /** Broken blotches with square edges. */
    private static Weave camo(int a, int b) {
        String[] g = {"11....22....", "1111..222...", ".11....2..11", "....22...111", "22.2222...1.", "222..22.....", ".2......11..", "...11..1111.", "..1111..11..", "...11......2"};
        return (f, i, j) -> {
            char k = g[over(j, 10)].charAt(over(i + f * 5, 12));
            return k == '1' ? a : k == '2' ? b : -1;
        };
    }

    /** Knitted: little slanting stitches in columns. */
    private static Weave knit(int rgb) {
        int low = mul(rgb, 0.87f), lit = mul(rgb, 1.07f);
        return (f, i, j) -> over(i, 4) == 3 ? low : over(j + (over(i, 4) == 1 ? 1 : 0), 2) == 0 ? lit : -1;
    }

    /** Corduroy: fine cords. */
    private static Weave cord(int rgb) {
        int low = mul(rgb, 0.84f);
        return (f, i, j) -> over(i, 3) == 0 ? low : -1;
    }

    /** Deep fleece: tufts. */
    private static Weave tufts(int rgb) {
        int low = mul(rgb, 0.88f), lit = mul(rgb, 1.08f);
        return (f, i, j) -> {
            int x = over(i + (Math.floorDiv(j, 3) & 1) * 2, 4), y = over(j, 3);
            return y == 2 && x != 0 ? low : y == 0 && (x == 1 || x == 2) ? lit : -1;
        };
    }

    // ---- making up ----

    private static final Limb[] UPPER = {Limb.ARM_R, Limb.ARM_L}, LOWER = {Limb.FOREARM_R, Limb.FOREARM_L}, THIGH = {Limb.THIGH_R, Limb.THIGH_L}, SHIN = {Limb.SHIN_R, Limb.SHIN_L};

    private static boolean arm(Limb l) {
        return l.ordinal() >= Limb.ARM_R.ordinal() && l.ordinal() <= Limb.FOREARM_L.ordinal();
    }

    /** -1 the body's right, 1 its left: a piece at the same place on that side, x counted outwards from the middle of the body, arm or leg. */
    private static Box on(Paint p, Limb l, int s, double x, double y, double z, double w, double h, double d) {
        return p.box(l, s < 0 ? -x - w : x, y, z, w, h, d);
    }

    private static int i(int s) {
        return s < 0 ? 0 : 1;
    }

    /** The face that looks out on that side. */
    private static int out(int s) {
        return s < 0 ? RIGHT : LEFT;
    }

    /** No hem and no lit edge where the next piece of the same cloth carries on. */
    private static Box join(Box b, boolean top, boolean low) {
        for (int f = 0; f < 4; f++) {
            int n = b.across(f), m = b.down(f);
            if (m < 3) continue;
            for (int x = 0; x < n; x++) {
                if (top) b.faces[f][x] = b.faces[f][n + x];
                if (low) b.faces[f][(m - 1) * n + x] = b.faces[f][(m - 2) * n + x];
            }
        }
        return b;
    }

    /** A sleeve or a trouser leg that loosens or narrows: how far out it stands at the top and at the bottom, and deep: at the bottom, front and back. Its inner side stays close. */
    private static Box tube(Paint p, Limb l, double y0, double y1, double top, double low, double deep) {
        boolean right = l == Limb.ARM_R || l == Limb.FOREARM_R || l == Limb.THIGH_R || l == Limb.SHIN_R;
        int s = right ? -1 : 1;
        double in = arm(l) ? 1 : 2, odd = right ? 0 : 0.02, most = Math.max(top, low), near = arm(l) ? 0.22 : 0.08;
        Box b = on(p, l, s, -in - near, y0, -2 - Math.max(top, deep), in + near + 2 + most, y1 - y0, 4 + 2 * Math.max(top, deep));
        b.free = new float[8][];
        for (int n = 0; n < 8; n++) {
            boolean j = (n & 2) != 0, outer = (n & 1) == 0 == right;
            double x = outer ? 2 + (j ? low : top) : -in - near, z = 2 + (j ? deep : top) + odd;
            b.free[n] = new float[] {(float) (s * x), (float) (j ? y1 : y0), (float) ((n & 4) == 0 ? -z : z)};
        }
        return b;
    }

    private static Box tube(Paint p, Limb l, double y0, double y1, double top, double low) {
        return tube(p, l, y0, y1, top, low, low);
    }

    /** The body of a top, down to this far (12 the hips' end), with its flat colours under it. */
    private static void torso(Paint p, int rgb, Weave w, double out, double low, double hem, double how) {
        p.wrap(Area.BODY, UNDER, 0, 23, rgb);
        join(cover(p.shell(Limb.CHEST, out, -0.1, 8.1), rgb, how, w), false, true);
        join(cover(p.shell(Limb.HIPS, out + 0.05, 7.9, hem), rgb, how * 0.8, w), true, false).taper((float) ((4 + low) / (4 + out)), (float) ((2 + low) / (2 + out)));
    }

    /** A short sleeve, hemmed, down to y (4 the elbow). */
    private static void shortSleeve(Paint p, int s, int rgb, Weave w, double top, double low, double to, double how) {
        p.wrap(ARMS[i(s)], UNDER, 0, (int) (to * 2) + 3, rgb);
        cover(tube(p, UPPER[i(s)], -2.06 - top * 0.55, to, top, low), rgb, how, w);
    }

    /** A long one. */
    private static void sleeve(Paint p, int s, int rgb, Weave w, double top, double elbow, double low, double to, double how) {
        p.wrap(ARMS[i(s)], UNDER, 0, 19, rgb);
        join(cover(tube(p, UPPER[i(s)], -2.06 - top * 0.55, 4.15, top, elbow), rgb, how, w), false, true);
        join(cover(tube(p, LOWER[i(s)], 3.85, to, elbow + 0.03, low), rgb, how, w), true, false);
    }

    private static void sleeves(Paint p, int rgb, Weave w, double top, double elbow, double low, double to, double how) {
        for (int s = -1; s <= 1; s += 2) sleeve(p, s, rgb, w, top, elbow, low, to, how);
    }

    /** A band round each wrist. */
    private static void cuffs(Paint p, int rgb, Weave w, double out, double y0, double y1) {
        for (Limb l : LOWER) cover(tube(p, l, y0, y1, out, out), rgb, 0, w);
    }

    /** A round neck: the skin above it, and a ribbed edge that stands off the cloth. out: the top's own. */
    private static void crew(Paint p, int rgb, double out) {
        double z = -2.2 - out;
        for (int x = 5; x < 11; x++) for (int y = 0; y < (x == 5 || x == 10 ? 1 : 2); y++) p.px(Area.BODY, UNDER, FRONT, x, y, p.flesh);
        p.box(Limb.CHEST, -1.5, -0.12, z + 0.08, 3, 0.75, 0.4).fill(mul(p.flesh, 0.9f));
        p.box(Limb.CHEST, -1.6, 0.55, z, 3.2, 0.55, 0.5).cloth(rgb, 0).small();
        for (int s = -1; s <= 1; s += 2) on(p, Limb.CHEST, s, 1.45, -0.15, z, 0.6, 1.05, 0.5).cloth(rgb, 0).turn(0, 0, s * 28).small();
        p.box(Limb.CHEST, -2.6, -0.12, 1.9 + out, 5.2, 0.6, 0.35).cloth(rgb, 0).small();
    }

    /** A folded shirt collar: two points that stand off the front, and the fall of it behind. */
    private static void collar(Paint p, int rgb, double out, double size) {
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, 0.25, -0.15, -2.45 - out, 2.5 * size, 1.35 * size, 0.55).cloth(rgb, 0).turn(-8, s * 6, s * 16).taper(0.72f, 1);
            on(p, Limb.CHEST, s, 2.5, -0.35, -2.3 - out, 1.7, 0.6, 4.6 + 2 * out).cloth(rgb, 0);
        }
        p.box(Limb.CHEST, -3.4, -0.3, 1.75 + out, 6.8, 1.35 * size, 0.55).cloth(mul(rgb, 0.96f), 0);
    }

    /** Buttons down the front, x from the middle. */
    private static void buttons(Paint p, double x, double y, double step, int n, double z, int rgb) {
        for (int k = 0; k < n; k++) {
            double at = y + step * k;
            p.box(at > 7.8 ? Limb.HIPS : Limb.CHEST, x - 0.28, at, z, 0.56, 0.56, 0.35).fill(rgb).small();
        }
    }

    /** The strip buttons sit on, chest and hips. */
    private static void placket(Paint p, int rgb, double x, double w, double out, double y0, double hem) {
        p.box(Limb.CHEST, x, y0, -2.18 - out, w, 8.05 - y0, 0.4).cloth(rgb, 0);
        p.box(Limb.HIPS, x, 7.95, -2.24 - out, w, hem - 7.95, 0.4).cloth(rgb, 0);
    }

    /** A patch pocket with a flap and a button to it. */
    private static void pocket(Paint p, Limb l, int s, double x, double y, double out, double w, double h, int rgb, int button) {
        double z = -2.25 - out;
        on(p, l, s, x, y, z, w, h, 0.4).cloth(mul(rgb, 1.05f), 0);
        on(p, l, s, x - 0.12, y - 0.1, z - 0.17, w + 0.24, 0.85, 0.5).cloth(mul(rgb, 0.93f), 0).small();
        if (button >= 0) on(p, l, s, x + w / 2 - 0.25, y + 0.25, z - 0.35, 0.5, 0.5, 0.3).fill(button).small();
    }

    /** A zip from y0 to y1, its teeth and its pull. */
    private static void zip(Paint p, double x, double y0, double y1, double z, int metal) {
        for (int k = 0; k < 2; k++) {
            double a = k == 0 ? y0 : Math.max(8, y0), b = k == 0 ? Math.min(8, y1) : y1;
            if (b - a < 0.3) continue;
            Box q = p.box(k == 0 ? Limb.CHEST : Limb.HIPS, x - 0.25, a, z, 0.5, b - a, 0.35).fill(mul(metal, 0.55f));
            for (int j = 0; j < q.down(FRONT); j += 2) q.px(FRONT, 0, j, metal);
        }
        p.box(y0 > 7.8 ? Limb.HIPS : Limb.CHEST, x - 0.25, y0 + 0.1, z - 0.22, 0.5, 1, 0.3).fill(mul(metal, 1.15f)).small();
    }

    /** A hood down behind the neck: the bag of it, the thick rolled edge that comes round over the shoulders to the throat, and the dark inside. */
    private static void hood(Paint p, int rgb, int lining, Weave w, double out, boolean strings, int cord) {
        double b = 1.75 + out;
        cover(p.box(Limb.CHEST, -3.5, 0.3, b, 7, 3.4, 1.35), rgb, 0.7, w).taper(0.55f, 0.6f);
        cover(p.box(Limb.CHEST, -4.2, -0.9, b - 0.1, 8.4, 1.9, 1.85), rgb, 0.3, w).turn(-10, 0, 0).taper(0.94f, 0.8f);
        p.box(Limb.CHEST, -3.5, -1.1, b - 0.05, 7, 0.5, 1.3).fill(lining);
        for (int s = -1; s <= 1; s += 2) {
            cover(on(p, Limb.CHEST, s, 3.15, -0.95, -2.5, 1.45, 1.35, 4.5 + out), rgb, 0.2, w).turn(4, s * -4, s * 10);
            cover(on(p, Limb.CHEST, s, 1.35, -0.3, -2.85 - out, 2.65, 1.3, 1.1), rgb, 0, w).turn(0, 0, s * -24);
            cover(on(p, Limb.CHEST, s, 0.1, 0.75, -2.75 - out, 1.75, 1.05, 0.9), rgb, 0, w).turn(0, 0, s * -36);
            if (!strings) continue;
            on(p, Limb.CHEST, s, 0.95, 1.7, -2.5 - out, 0.34, s < 0 ? 2.9 : 2.4, 0.34).fill(cord).hang(0.35f).small();
            on(p, Limb.CHEST, s, 0.87, s < 0 ? 4.5 : 4, -2.56 - out, 0.5, 0.6, 0.46).fill(mul(cord, 0.6f)).small();
        }
    }

    /** A hoodie's pocket, its two slanting mouths edged. */
    private static void kangaroo(Paint p, int rgb, double out) {
        Box b = p.box(Limb.HIPS, -2.9, 8.5, -2.5 - out, 5.8, 3, 0.6).cloth(mul(rgb, 1.04f), 0.3).taper(1.12f, 1);
        for (int s = -1; s <= 1; s += 2) on(p, Limb.HIPS, s, 2.25, 8.4, -2.62 - out, 0.5, 2, 0.5).cloth(mul(rgb, 0.78f), 0).turn(0, 0, s * -24).small();
        b.rect(FRONT, 0, 0, b.across(FRONT) - 1, 0, mul(rgb, 0.8f));
    }

    /** A picture put on a face, a letter to a pixel: 1 is the first of the colours, . is nothing. */
    private static Box draw(Box b, int f, int x, int y, int[] c, String... rows) {
        for (int j = 0; j < rows.length; j++) for (int i = 0; i < rows[j].length(); i++) {
            char k = rows[j].charAt(i);
            if (k != '.') b.px(f, x + i, y + j, c[k - '1']);
        }
        return b;
    }

    /** The last piece put on this limb: what a print goes on. */
    private static Box last(Paint p, Limb l) {
        for (int i = p.boxes.size() - 1; i >= 0; i--) if (p.boxes.get(i).limb == l) return p.boxes.get(i);
        throw new IllegalStateException();
    }

    private static final String[][] DIGITS = {
        {"11111", "11.11", "11.11", "11.11", "11.11", "11.11", "11111"}, {".111.", "1111.", ".111.", ".111.", ".111.", ".111.", "11111"},
        {"11111", "...11", "...11", "11111", "11...", "11...", "11111"}, {"11111", "...11", "...11", ".1111", "...11", "...11", "11111"},
        {"11.11", "11.11", "11.11", "11111", "...11", "...11", "...11"}, {"11111", "11...", "11...", "11111", "...11", "...11", "11111"},
        {"11111", "11...", "11...", "11111", "11.11", "11.11", "11111"}, {"11111", "...11", "...11", "..11.", "..11.", ".11..", ".11.."},
        {"11111", "11.11", "11.11", "11111", "11.11", "11.11", "11111"}, {"11111", "11.11", "11.11", "11111", "...11", "...11", "11111"}};

    private static void number(Box b, int f, int x, int y, int n, int rgb) {
        draw(b, f, x, y, new int[] {rgb}, DIGITS[n / 10]);
        draw(b, f, x + 6, y, new int[] {rgb}, DIGITS[n % 10]);
    }

    // ---- jackets: the parts of an open one ----

    /** The body of a jacket left open: its back and sides, and two thick fronts with the top showing between. gap: half as wide as that, at the neck and at the hem. */
    private static void open(Paint p, int rgb, Weave w, double out, double gap, double wide, double low, double hem, double how) {
        for (int f : new int[] {RIGHT, LEFT, BACK}) p.rect(Area.BODY, OVER, f, 0, 0, Area.BODY.across(f) - 1, 23, rgb);
        int g = (int) Math.ceil(wide * 2);
        p.rect(Area.BODY, OVER, FRONT, 0, 0, 7 - g, 23, rgb);
        p.rect(Area.BODY, OVER, FRONT, 8 + g, 0, 15, 23, rgb);
        float tw = (float) ((4 + low) / (4 + out)), td = (float) ((2 + low) / (2 + out));
        join(cover(p.shell(Limb.CHEST, out, -0.15, 8.1), rgb, how, w), false, true).open(FRONT).open(BOTTOM);
        join(cover(p.shell(Limb.HIPS, out + 0.05, 7.9, hem), rgb, how, w), true, false).taper(tw, td).open(FRONT).open(BOTTOM);
        for (int s = -1; s <= 1; s += 2) {
            double z = -2.03 - out;
            slant(join(cover(on(p, Limb.CHEST, s, gap, -0.16, z, 4.02 + out - gap, 8.27, 0.45), rgb, how * 0.7, w), false, true), s, gap, (gap + wide) / 2, 0, 0);
            slant(join(cover(on(p, Limb.HIPS, s, gap, 7.9, z - 0.05, 4.07 + out - gap, hem - 7.9, 0.45), rgb, how * 0.7, w), true, false), s, (gap + wide) / 2, wide, low - out, low - out);
        }
    }

    /** Moves the inner edge of a front (top, then bottom), and its bottom outwards and forwards. */
    private static Box slant(Box b, int s, double top, double low, double wide, double deep) {
        float[][] c = b.corners();
        for (int n = 0; n < 8; n++) {
            boolean j = (n & 2) != 0, inner = (n & 1) == 0 == s > 0;
            if (inner) c[n][0] = (float) (s * (j ? low : top));
            else if (j) c[n][0] += s * wide;
            if (j) c[n][2] -= deep;
        }
        b.free = c;
        return b;
    }

    /** A jacket's sleeves, and the flat colour under them. */
    private static void arms(Paint p, int rgb, Weave w, double top, double elbow, double low, double to, double how) {
        for (int s = -1; s <= 1; s += 2) {
            p.wrap(ARMS[i(s)], OVER, 0, (int) Math.min(19, to * 2 + 3), rgb);
            if (to <= 4.6) {
                cover(tube(p, UPPER[i(s)], -2.06 - top * 0.55, to, top, low), rgb, how, w);
                continue;
            }
            join(cover(tube(p, UPPER[i(s)], -2.06 - top * 0.55, 4.15, top, elbow), rgb, how, w), false, true);
            join(cover(tube(p, LOWER[i(s)], 3.85, to, elbow + 0.03, low), rgb, how, w), true, false);
        }
    }

    /** A band round the bottom of an open jacket. */
    private static void hem(Paint p, int rgb, Weave w, double out, double gap, double y0, double y1) {
        cover(p.shell(Limb.HIPS, out, y0, y1), rgb, 0, w).open(FRONT);
        for (int s = -1; s <= 1; s += 2) cover(on(p, Limb.HIPS, s, gap, y0, -2.04 - out, 4.02 + out - gap, y1 - y0, 0.5), rgb, 0, w);
    }

    /** The tails of a long coat or a haori, swung with the legs: two fronts, two backs with a vent between them, and the sides. */
    private static void tails(Paint p, int rgb, Weave w, double out, double gap, double to, double flare, double how, int hem) {
        for (int s = -1; s <= 1; s += 2) {
            double wide = 4.05 + out;
            Box[] all = {on(p, Limb.SKIRT_FRONT, s, gap, 10.9, -2.1 - out, wide - gap, to - 10.9, 0.5).turn((float) -flare, 0, (float) (s * -flare / 3)),
                on(p, Limb.SKIRT_BACK, s, 0.06, 10.9, 1.6 + out, wide - 0.06, to - 10.9, 0.5).turn((float) flare, 0, (float) (s * -flare / 3)),
                on(p, Limb.SKIRT_SIDE, s, 3.52 + out, 10.9, -2 - out, 0.5, to - 10.9, 4 + 2 * out).turn(0, 0, (float) (s * -flare)).taper(1, 1.12f)};
            for (Box b : all) {
                join(cover(b, rgb, how, w), true, false);
                if (hem >= 0) for (int f = 0; f < 4; f++) b.rect(f, 0, b.ph - 2, b.across(f) - 1, b.ph - 2, hem);
            }
        }
        for (Area a : LEGS) for (int f : ROUND) p.rect(a, OVER, f, 0, 0, a.across(f) - 1, (int) ((to - 12) * 2) - 1, rgb);
    }

    /** Lapels that fold back from the fronts, a notch in each, and the collar behind. */
    private static void lapels(Paint p, int rgb, double out, double long_, double x) {
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, x, 0.75, -2.7 - out, 1.9, long_, 0.5).cloth(rgb, 0).taper(0.3f, 1).turn(0, s * 8, s * 9);
            on(p, Limb.CHEST, s, x + 0.5, -0.3, -2.75 - out, 2.4, 1.15, 0.6).cloth(mul(rgb, 1.06f), 0).turn(0, s * 6, s * 20);
            on(p, Limb.CHEST, s, 2.7, -0.6, -2.2 - out, 1.8, 0.75, 4.3 + 2 * out).cloth(rgb, 0);
        }
        p.box(Limb.CHEST, -3.9, -0.55, 1.75 + out, 7.8, 1.8, 0.6).cloth(mul(rgb, 1.03f), 0);
    }

    /** A collar that stands up round the neck, open at the throat. */
    private static void stand(Paint p, int rgb, Weave w, double out, double high, double gap) {
        for (int s = -1; s <= 1; s += 2) {
            cover(on(p, Limb.CHEST, s, 3.35, 0.35 - high, -2.3 - out, 1.15, high, 4.5 + 2 * out), rgb, 0, w);
            cover(on(p, Limb.CHEST, s, gap, -0.25, -2.6 - out, 3.9 - gap, 1.25, 0.7), rgb, 0, w).turn(0, 0, s * -7);
        }
        cover(p.box(Limb.CHEST, -4.1, 0.35 - high, 1.7 + out, 8.2, high + 0.5, 0.75), rgb, 0, w);
    }

    // ---- tops ----

    private static void tops() {
        Rail.add("st_tee_plain", "Boxy pocket tee", Slot.TOP, 0, "street home summer starter", Street::pocketTee, in("Off white", 0xE9E5DB, 0x8C8A84), in("Washed black", 0x33343A, 0x9A9AA0), in("Sage", 0x8A9A80, 0x4E5B49), in("Clay", 0xB5745A, 0x6E3F30), in("Slate blue", 0x5D7188, 0x2F3C4D));
        Rail.add("st_tee_block", "Cut-out print tee", Slot.TOP, 0, "street home summer starter", Street::blockTee, in("Cream", 0xEAE4D6, 0xC8553D, 0x2F4858, 0xE2A23B), in("Ink", 0x2A2C36, 0xE8DFC9, 0xC8553D, 0x5E8C86), in("Moss", 0x5E6B4E, 0xE9E0C6, 0xD98E3F, 0x2C3328));
        Rail.add("st_tee_brush", "Brushstroke tee", Slot.TOP, 2400, "street summer night", Street::brushTee, in("White on black", 0x24252B, 0xECE8DF, 0xB23A36), in("Black on white", 0xEEEBE4, 0x25252B, 0xB23A36), in("Cobalt on stone", 0xC9C2B3, 0x2C4C94, 0x1F2A48));
        Rail.add("st_tee_sun", "Low sun tee", Slot.TOP, 2800, "street summer outdoor", Street::sunTee, in("Faded navy", 0x34425C, 0xE8794A, 0xF0B65A, 0xE9E0CF), in("Bone", 0xE6DECB, 0xC9503C, 0xE99A4E, 0x3C5A6B), in("Plum", 0x58405E, 0xE58AA0, 0xF2C2A2, 0x2E2238));
        Rail.add("st_layer_tee", "Tee over long sleeves", Slot.TOP, 0, "street home starter", Street::layerTee, in("Black over white", 0x2B2C33, 0xE8E5DD, 0xC8553D), in("Rust over cream", 0xA94F35, 0xE9E0CC, 0xF0D9A8), in("Grey over stripes", 0x8E9299, 0xE8E5DD, 0x2E3446), in("Lilac over black", 0xB3A3CC, 0x2B2A33, 0xF2EEF6));
        Rail.add("st_warmer_tee", "Tee with arm warmers", Slot.TOP, 3600, "street night summer", Street::warmerTee, in("Black and red", 0x26262C, 0x8F2F36, 0xD9D4CA), in("Pink and grey", 0xD9A3B2, 0x575A66, 0xF3ECEA), in("White and teal", 0xE9E7E1, 0x35706F, 0x24373B));
        Rail.add("st_hoodie", "Heavy hoodie", Slot.TOP, 0, "street home starter winter", Street::hoodie, in("Grey marl", 0x9A9DA3, 0x6B6E76, 0xEDEAE4), in("Black", 0x2A2B31, 0x17181C, 0xE8E4DA), in("Brick red", 0xA63A34, 0x6C2423, 0xF0E9DE), in("Forest", 0x3E5A48, 0x26392E, 0xE2D9BE), in("Oat", 0xCDBDA0, 0x93826A, 0x5B4B3A));
        Rail.add("st_hoodie_half", "Split hoodie", Slot.TOP, 6800, "street night", Street::halfHoodie, in("Red and cream", 0xB23B36, 0xE8E0D0, 0x2A2A30), in("Black and violet", 0x26262D, 0x6B5A9A, 0xE9E5F0), in("Teal and sand", 0x2F6B6B, 0xD8C8A4, 0x23302F));
        Rail.add("st_crop_jumper", "Short jumper and long shirt", Slot.TOP, 5200, "street home winter", Street::shortJumper, in("Mint", 0x9CC5AE, 0xEFEBE2, 0x5E8C76), in("Mustard", 0xC9962F, 0xE8E4DA, 0x8A5F1B), in("Charcoal", 0x43464F, 0xDCE3EA, 0x24262C));
        Rail.add("st_stripe_knit", "Slouchy striped knit", Slot.TOP, 5800, "street home winter", Street::stripeKnit, in("Navy and ecru", 0xE4DCC8, 0x2F3B59, 0x2F3B59), in("Black and red", 0x28272C, 0x9C3034, 0x28272C), in("Lilac and plum", 0xC3B2D6, 0x5A3E66, 0x5A3E66), in("Moss and rust", 0x6D7450, 0xB05E37, 0x4A5036));
        Rail.add("st_cable_jumper", "Cable jumper", Slot.TOP, 7800, "street home winter outdoor", Street::cable, in("Cream", 0xE7DDC6), in("Bottle green", 0x35513F), in("Burgundy", 0x6E2B35), in("Sky", 0x94B3C6));
        Rail.add("st_turtleneck", "Roll neck", Slot.TOP, 0, "street home winter starter", Street::rollNeck, in("Black", 0x26272C), in("Ivory", 0xE8E0D0), in("Camel", 0xB88B58), in("Wine", 0x6C2D39));
        Rail.add("st_polo", "Knitted polo", Slot.TOP, 0, "street home summer starter", Street::polo, in("Bottle green", 0x2F4D3E, 0xE9DFC6), in("Ecru", 0xE5DCC6, 0x8C5A3A), in("Navy", 0x2C3A5A, 0xC8553D), in("Dusty pink", 0xCFA09E, 0xF3ECE4));
        Rail.add("st_rugby", "Rugby shirt", Slot.TOP, 5400, "street outdoor", Street::rugby, in("Navy and gold", 0x2C3852, 0xD0A03C, 0xEEEAE0), in("Green and cream", 0x2F5544, 0xE7DEC6, 0xEEEAE0), in("Burgundy and sky", 0x702F3C, 0x8FB2C8, 0xEEEAE0));
        Rail.add("st_flannel", "Flannel shirt", Slot.TOP, 4200, "street home outdoor winter", Street::flannel, in("Red", 0xA5383A, 0x2B2629, 0xE5D6B8), in("Green", 0x4C6B50, 0x23302B, 0xD9C27A), in("Blue", 0x4F6E93, 0x232C40, 0xE4E2DC), in("Brown", 0x8C6746, 0x3A2A24, 0xE6CFA0));
        Rail.add("st_tank", "Ribbed tank top", Slot.TOP, 0, "street home summer starter", Street::tank, in("White", 0xEAE8E2), in("Black", 0x28292E), in("Olive", 0x6B7050));
        Rail.add("st_jersey", "Court jersey over a tee", Slot.TOP, 4800, "street sport summer", Street::jersey, in("Purple", 0x54407E, 0xE0B04A, 0xEDEAE4, 48), in("Cream", 0xE8E1CF, 0xB23F36, 0x2B2C33, 7), in("Teal", 0x2D6F72, 0xEDEAE0, 0x26282E, 91), in("Black", 0x26272D, 0xC9CCD2, 0xE9E6DF, 30));
        Rail.add("st_butterfly", "Butterfly long sleeve", Slot.TOP, 5600, "street night", Street::butterfly, in("Orange", 0xD97B34, 0x2A2022, 0xF2C562, 0xF3E9D6), in("Black", 0x27272D, 0x7FA9C9, 0xDCE9F0, 0x3A4C66), in("Lavender", 0xBDB0DA, 0x4A3A70, 0xE9A6C0, 0xF5EEF8));
        Rail.add("st_blouse", "Tied-neck blouse", Slot.TOP, 5200, "street formal girls", Street::blouse, in("Ivory", 0xEFE8DA, 0x5A4636, 0xC9A45A), in("Powder blue", 0xB4C8D8, 0x2F3B59, 0xE9E4DA), in("Black", 0x2B2A30, 0xE6DFD2, 0xC9A45A), in("Rose", 0xDDB3B4, 0x7A3644, 0xF1E8DF));
        Rail.add("st_half_shirt", "Two-shirt shirt", Slot.TOP, 7200, "street night", Street::halfShirt, in("Check and white", 0xA5383A, 0x26252A, 0xE9E5DC, 0x2A2A30), in("Blue and stripe", 0x46628A, 0x1F2A40, 0xE7E2D6, 0x7A3B3B), in("Green and black", 0x57775A, 0x24322A, 0x2A2B30, 0xD9CFB6));
        Rail.add("st_wrap_top", "Crossed-collar top", Slot.TOP, 5800, "street traditional home", Street::wrapTop, in("Indigo", 0x33415F, 0xE6DFCF, 0xA9473A), in("Charcoal", 0x3A3B42, 0xB9AE98, 0x6F7F6A), in("Plaster pink", 0xD3AEA2, 0x6E3D42, 0xEFE6D8), in("Tea green", 0x95A584, 0xEFE9D6, 0x4A5740));
        Rail.add("st_waistcoat", "Shirt, tie and waistcoat", Slot.TOP, 8600, "street formal night", Street::waistcoat, in("Grey", 0x5A5F6B, 0xECE8DF, 0x3A2A2A), in("Brown check", 0x7A5A42, 0xE9E2D2, 0x35503F), in("Black", 0x29292F, 0xDAD4C8, 0x7E2D33), in("Navy", 0x2D3955, 0xE8E8E8, 0xB98C3F));
        Rail.add("st_combat", "Strapped black top", Slot.TOP, 9800, "street night outdoor", Street::combat, in("Black", 0x25262B, 0x3A3C44, 0x9EA3AC), in("Graphite", 0x454952, 0x2A2C32, 0xC2A25A), in("Deep olive", 0x3F4536, 0x23261F, 0xA9AEB4));
    }

    /** The body and sleeves of a big tee: dropped shoulders, a stitched hem that stands away. */
    private static void tee(Paint p, int rgb, Weave w) {
        torso(p, rgb, w, 0.4, 0.5, 12.9, 0.5);
        last(p, Limb.HIPS).band(last(p, Limb.HIPS).ph - 3, mul(rgb, 0.86f));
        for (int s = -1; s <= 1; s += 2) {
            shortSleeve(p, s, rgb, w, 0.34, 0.49, 3.5, 0.5);
            last(p, UPPER[i(s)]).band(9, mul(rgb, 0.84f));
        }
        crew(p, mul(rgb, 0.9f), 0.4);
    }

    private static Box chest(Paint p) {
        for (Box b : p.boxes) if (b.limb == Limb.CHEST && b.pw > 14 && b.ph > 12) return b;
        throw new IllegalStateException();
    }

    private static void pocketTee(Paint p, int[] c) {
        tee(p, c[0], null);
        on(p, Limb.CHEST, 1, 1, 2.7, -2.62, 2.4, 2.5, 0.35).cloth(mul(c[0], 1.05f), 0).rect(FRONT, 0, 0, 4, 0, mul(c[0], 0.8f));
        on(p, Limb.CHEST, 1, 3, 2.9, -2.72, 0.5, 0.9, 0.3).fill(c[1]).small();
        // the hem's split at the sides, longer behind
        p.box(Limb.HIPS, -4.1, 12.6, 1.95, 8.2, 0.8, 0.5).cloth(c[0], 0);
        on(p, Limb.ARM_L, 1, 2.3, 2.3, -0.5, 0.35, 0.7, 1).fill(c[1]).small();
    }

    private static void blockTee(Paint p, int[] c) {
        tee(p, c[0], null);
        int[] k = {c[1], c[2], c[3], mix(c[1], c[2], 0.5f)};
        draw(chest(p), FRONT, 3, 4, k, "....1111....", "..11111122..", ".1111111222.", ".1111114222.", "11111144222.", "111111442222", ".11133322222", ".13333332222", "..3333332222", "..33333.2222", "...333..222.");
        draw(chest(p), BACK, 2, 3, k, "1111111.......", "1111111..33...", "1111111.3333..", "111144422333..", "111144422233..", "....22222.....", "....22222.3333", "....22222.3333", "..........3333");
        // one shape's sewn on, and another on a sleeve
        p.box(Limb.CHEST, -2.3, 2.3, -2.55, 1.5, 1.5, 0.3).fill(c[1]).turn(0, 0, 14).small();
        p.box(Limb.CHEST, 1, 4.9, -2.55, 1.4, 1.9, 0.3).fill(c[2]).turn(0, 0, -6).small();
        on(p, Limb.ARM_L, 1, 2.3, 0, -1, 0.3, 1.6, 2).fill(c[3]).small();
    }

    private static void brushTee(Paint p, int[] c) {
        tee(p, c[0], null);
        int[] k = {c[1], c[2], mix(c[0], c[1], 0.5f)};
        draw(chest(p), FRONT, 2, 3, k, "........111...", "......1111....", ".1...1111.....", "1111111111113.", ".3111111111111", "....1111...13.", "...1111.......", "..1111...111..", ".1111..3111113", "1113..1113.111", "13...113....1.");
        draw(chest(p), BACK, 1, 2, k, "..........111...", "........11111...", "......111113....", "....111113......", "..1111113...11..", ".11111111111111.", "3.3.11111111113.", "....1111..1113..", "...1111...111...", "..1111...1113...", ".11113..1111....", ".1113..1111.....", "113...1113......");
        // the maker's red seal, sewn on
        p.box(Limb.CHEST, 2.1, 5.6, -2.6, 1.1, 1.4, 0.35).fill(c[2]).px(FRONT, 0, 1, c[1]).px(FRONT, 1, 0, c[1]).small();
        p.box(Limb.HIPS, -3.3, 11.2, -2.7, 0.9, 1.1, 0.35).fill(c[2]).small();
    }

    private static void sunTee(Paint p, int[] c) {
        tee(p, c[0], null);
        int[] k = {c[1], c[2], c[3]};
        String[] sun = {"....22222....", "..222222222..", ".22222222222.", ".22222222222.", "1111111111111", ".............", "1111111111111", ".............", ".11111111111.", ".............", "...1111111..."};
        draw(chest(p), FRONT, 2, 3, k, sun);
        draw(chest(p), BACK, 3, 3, k, sun);
        Box hips = last(p, Limb.HIPS);
        for (int f = 0; f < 4; f++) for (int i = 0; i < hips.across(f); i++) {
            int top = 4 + (int) Math.round(1.4 * Math.sin((i + f * 7) * 0.8));
            hips.px(f, i, top, c[3]).px(f, i, top + 2, mix(c[0], c[3], 0.5f));
        }
        for (int s = -1; s <= 1; s += 2) last(p, UPPER[i(s)]).band(7, c[1]).band(6, c[2]);
    }

    private static void layerTee(Paint p, int[] c) {
        sleeves(p, c[1], c[2] == 0x2E3446 ? stripes(4, 1, c[2]) : null, 0.2, 0.24, 0.3, 8.2, 0.8);
        cuffs(p, c[1], rib(c[1]), 0.42, 7.5, 8.7);
        torso(p, c[0], null, 0.42, 0.5, 12.5, 0.5);
        for (int s = -1; s <= 1; s += 2) {
            shortSleeve(p, s, c[0], null, 0.36, 0.49, 2.7, 0.4);
            p.rect(ARMS[i(s)], UNDER, out(s), 0, 11, 7, 19, c[1]);
            for (int f : ROUND) p.rect(ARMS[i(s)], UNDER, f, 0, 10, ARMS[0].across(f) - 1, 19, c[1]);
        }
        crew(p, c[1], 0.42);
        cover(p.shell(Limb.HIPS, 0.3, 12.3, 13.3), c[1], 0, null);
        int[] k = {c[2], mix(c[0], c[2], 0.5f)};
        draw(chest(p), FRONT, 4, 5, k, "1111111111", "1........1", "1.111111.1", "1.12..21.1", "1.1.22.1.1", "1.12..21.1", "1.111111.1", "1........1", "1111111111");
        p.box(Limb.CHEST, -0.55, 4.05, -2.6, 1.1, 1.1, 0.35).fill(c[2]).turn(0, 0, 45).about(0, 4.6f, -2.4f).small();
    }

    private static void warmerTee(Paint p, int[] c) {
        tee(p, c[0], null);
        for (int s = -1; s <= 1; s += 2) {
            p.px(ARMS[i(s)], UNDER, FRONT, 0, 0, c[0]);
            for (int f : ROUND) p.rect(ARMS[i(s)], UNDER, f, 0, 14, ARMS[0].across(f) - 1, 21, c[1]);
            cover(tube(p, LOWER[i(s)], 4.7, 8.9, 0.34, 0.5), c[1], 0.3, (f, i, j) -> over(j, 4) == 0 ? c[0] : -1);
            cover(tube(p, LOWER[i(s)], 4.3, 5.2, 0.5, 0.45), c[1], 0, rib(c[1]));
            for (int k = 0; k < 3; k++) on(p, LOWER[i(s)], s, -0.8 + (k & 1) * 0.5, 5.6 + k, -2.65, 1.5, 0.3, 0.3).fill(c[2]).turn(0, 0, k % 2 == 0 ? 22 : -22).small();
        }
        int[] k = {c[1], c[2]};
        draw(chest(p), FRONT, 3, 4, k, "1..........1", "11...22...11", ".11.2222.11.", "..11.22.11..", "...111111...", "....1111....", "...111111...", "..11.22.11..", ".11......11.", "11........11");
        p.box(Limb.CHEST, -0.6, 3.9, -2.62, 1.2, 1.2, 0.35).fill(c[2]).turn(0, 0, 45).about(0, 4.5f, -2.4f).small();
        // a chain from one shoulder
        for (int j = 0; j < 6; j++) p.box(Limb.CHEST, -3 + j * 0.55, 1.7 + Math.sin(j / 5.0 * Math.PI) * 0.9, -2.72, 0.42, 0.42, 0.3).fill(0xB9BDC6).small();
    }

    private static void ribbedHem(Paint p, int rgb, double out, double y0, double y1) {
        cover(p.shell(Limb.HIPS, out, y0, y1), rgb, 0, rib(rgb));
    }

    private static void hoodie(Paint p, int[] c) {
        torso(p, c[0], null, 0.44, 0.5, 12, 0.7);
        ribbedHem(p, c[0], 0.38, 11.9, 13);
        sleeves(p, c[0], null, 0.36, 0.48, 0.5, 7.7, 1);
        cuffs(p, c[0], rib(c[0]), 0.28, 7.5, 8.7);
        hood(p, c[0], c[1], null, 0.44, true, c[2]);
        kangaroo(p, c[0], 0.44);
        // seams over the shoulders, a small label
        for (int s = -1; s <= 1; s += 2) on(p, UPPER[i(s)], s, -1, -2.45, -2.1, 3.1, 0.3, 0.3).fill(mul(c[0], 0.8f)).small();
        p.box(Limb.HIPS, 1.6, 12, -2.6, 1.1, 0.8, 0.3).fill(c[2]).small();
    }

    private static void halfHoodie(Paint p, int[] c) {
        Weave side = (f, i, j) -> f == LEFT || (f == BACK ? i < 16 : f != RIGHT && i >= 16) ? c[1] : -1;
        torso(p, c[0], side, 0.44, 0.5, 12, 0.6);
        for (int f : new int[] {FRONT, BACK}) p.rect(Area.BODY, UNDER, f, f == FRONT ? 8 : 0, 0, f == FRONT ? 15 : 7, 23, c[1]);
        p.rect(Area.BODY, UNDER, LEFT, 0, 0, 7, 23, c[1]);
        cover(p.shell(Limb.HIPS, 0.38, 11.9, 13), c[2], 0, rib(c[2]));
        sleeve(p, -1, c[1], null, 0.36, 0.48, 0.5, 7.7, 0.9);
        sleeve(p, 1, c[0], null, 0.36, 0.48, 0.5, 7.7, 0.9);
        cuffs(p, c[2], rib(c[2]), 0.28, 7.5, 8.7);
        hood(p, c[0], c[2], side, 0.44, true, c[2]);
        kangaroo(p, c[2], 0.44);
        // the seam where the two are joined, sewn over and over
        for (int k = 0; k < 6; k++) p.box(k > 4 ? Limb.HIPS : Limb.CHEST, -0.5, 2.5 + k * 1.15, -2.62, 1, 0.3, 0.3).fill(c[2]).turn(0, 0, k % 2 == 0 ? 16 : -16).small();
        for (int s = -1; s <= 1; s += 2) {
            last(p, LOWER[i(s)]);
            on(p, UPPER[i(s)], s, -0.6, 1.2, -2.6, 2.9, 0.7, 5.2).cloth(c[2], 0);
        }
    }

    private static void shortJumper(Paint p, int[] c) {
        p.wrap(Area.BODY, UNDER, 0, 23, c[1]);
        // the shirt below, its tails cut round
        cover(p.shell(Limb.HIPS, 0.34, 7.6, 12.6), c[1], 0.7, null).taper(1.03f, 1.05f);
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.HIPS, s, 0.15, 12.4, -2.5, 3, 1, 0.4).cloth(c[1], 0).taper(0.7f, 1);
            on(p, Limb.HIPS, s, 0.05, 12.4, 2.05, 3.6, 1.2, 0.4).cloth(c[1], 0).taper(0.75f, 1);
        }
        p.box(Limb.HIPS, -0.5, 8.5, -2.6, 1, 4.4, 0.4).cloth(mul(c[1], 1.03f), 0);
        buttons(p, 0, 9.5, 1.3, 3, -2.85, mul(c[1], 0.62f));
        for (int f : ROUND) p.rect(Area.BODY, UNDER, f, 0, 0, Area.BODY.across(f) - 1, 16, c[0]);
        cover(p.shell(Limb.CHEST, 0.46, -0.1, 7.7), c[0], 0.3, knit(c[0]));
        cover(p.shell(Limb.HIPS, 0.5, 7.55, 8.8), c[2], 0, rib(c[2]));
        sleeves(p, c[0], knit(c[0]), 0.38, 0.48, 0.5, 7.5, 0.4);
        cuffs(p, c[2], rib(c[2]), 0.36, 7.3, 8.5);
        cover(p.shell(Limb.FOREARM_R, 0.2, 8.4, 9), c[1], 0, null);
        cover(p.shell(Limb.FOREARM_L, 0.2, 8.4, 9), c[1], 0, null);
        collar(p, c[1], 0.42, 1);
        // one broad zigzag across it
        Box b = chest(p);
        for (int f = 0; f < 4; f++) for (int i = 0; i < b.across(f); i++) {
            int z = over(i, 6), y = 7 + (z < 3 ? z : 6 - z);
            b.px(f, i, y, c[1]).px(f, i, y + 1, c[2]).px(f, i, y - 3, c[2]);
        }
    }

    private static void stripeKnit(Paint p, int[] c) {
        Weave w = (f, i, j) -> over(j, 6) < 3 ? c[1] : knit(c[0]).at(f, i, j);
        torso(p, c[0], w, 0.45, 0.5, 12.6, 0.3);
        for (int f : ROUND) for (int y = 0; y < 24; y++) if (y % 6 < 3) p.rect(Area.BODY, UNDER, f, 0, y, Area.BODY.across(f) - 1, y, c[1]);
        cover(p.shell(Limb.HIPS, 0.4, 12.4, 13.5), c[2], 0, rib(c[2]));
        sleeves(p, c[0], w, 0.38, 0.49, 0.5, 8, 0.4);
        cuffs(p, c[2], rib(c[2]), 0.44, 7.9, 9.3);
        crew(p, c[2], 0.45);
        // a wide neck, folded over; a hole or two mended
        for (int s = -1; s <= 1; s += 2) cover(on(p, Limb.CHEST, s, 2, -0.35, -2.65, 2, 0.8, 5.3), c[2], 0, rib(c[2])).turn(0, 0, s * 7);
        p.box(Limb.CHEST, 1.6, 5.1, -2.65, 1.1, 1, 0.3).fill(mix(c[1], 0xFFFFFF, 0.25f)).turn(0, 0, 10).small();
        p.box(Limb.HIPS, -2.8, 9.7, -2.7, 0.9, 1.1, 0.3).fill(mix(c[1], 0xFFFFFF, 0.25f)).turn(0, 0, -12).small();
    }

    private static void cable(Paint p, int[] c) {
        torso(p, c[0], knit(c[0]), 0.4, 0.45, 12.2, 0);
        cover(p.shell(Limb.HIPS, 0.44, 12, 13.2), c[0], 0, rib(c[0]));
        sleeves(p, c[0], knit(c[0]), 0.34, 0.42, 0.42, 7.8, 0);
        cuffs(p, c[0], rib(c[0]), 0.44, 7.6, 8.9);
        int lit = mul(c[0], 1.1f), low = mul(c[0], 0.74f);
        // three thick cables, each twist of them its own piece
        for (int k = -1; k <= 1; k++) for (int j = 0; j < 7; j++) {
            double y = 1.5 + j * 1.55;
            Box b = p.box(y > 7.6 ? Limb.HIPS : Limb.CHEST, k * 2.5 - 0.62, y, y > 7.6 ? -2.72 : -2.66, 1.24, 1.5, 0.45).fade(lit, mul(c[0], 0.9f)).turn(0, 0, (j & 1) == 0 ? 17 : -17);
            b.rect(FRONT, 0, b.ph - 1, b.pw - 1, b.ph - 1, low).small = k != 0;
        }
        for (int s = -1; s <= 1; s += 2) for (int j = 0; j < 6; j++) {
            double y = -1.3 + j * 1.5;
            on(p, y > 3.5 ? LOWER[i(s)] : UPPER[i(s)], s, 2.1, y, -0.62, 0.55, 1.45, 1.24).fade(lit, mul(c[0], 0.9f)).turn((j & 1) == 0 ? 17 : -17, 0, 0);
        }
        crew(p, c[0], 0.4);
        cover(p.box(Limb.CHEST, -3, -0.5, 1.9, 6, 1.1, 0.9), c[0], 0, rib(c[0]));
    }

    private static void rollNeck(Paint p, int[] c) {
        torso(p, c[0], null, 0.28, 0.32, 12.4, 0.6);
        sleeves(p, c[0], null, 0.22, 0.25, 0.26, 8.2, 0.9);
        cuffs(p, c[0], rib(c[0]), 0.36, 7.7, 8.8);
        cover(p.shell(Limb.HIPS, 0.4, 11.9, 12.8), c[0], 0, rib(c[0]));
        // the neck, rolled over on itself
        cover(p.box(Limb.CHEST, -2.6, -0.5, -2.85, 5.2, 1.5, 5.7), mul(c[0], 1.08f), 0, rib(mul(c[0], 1.08f)));
        cover(p.box(Limb.CHEST, -2.9, 0.75, -2.72, 5.8, 0.55, 5.44), c[0], 0, null).taper(1.1f, 1);
        // the seams that shape it
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, 2.7, 1.4, -2.42, 0.3, 6.4, 0.3).fill(mul(c[0], 0.78f)).turn(0, 0, s * 4).small();
            on(p, UPPER[i(s)], s, -1, -2.4, -0.15, 3.2, 0.3, 0.3).fill(mul(c[0], 0.78f)).small();
        }
        p.box(Limb.HIPS, 2.3, 11.7, -2.62, 0.9, 0.5, 0.3).fill(mix(c[0], 0xFFFFFF, 0.5f)).small();
    }

    private static void polo(Paint p, int[] c) {
        Weave w = (f, i, j) -> j == 8 || j == 11 ? c[1] : cord(c[0]).at(f, i, j);
        torso(p, c[0], w, 0.34, 0.4, 12.2, 0.2);
        cover(p.shell(Limb.HIPS, 0.32, 12, 12.9), c[0], 0, rib(c[0]));
        for (int s = -1; s <= 1; s += 2) {
            shortSleeve(p, s, c[0], cord(c[0]), 0.28, 0.4, 2.4, 0.3);
            cover(tube(p, UPPER[i(s)], 2.1, 3.1, 0.36, 0.36), c[1], 0, rib(c[1]));
        }
        p.box(Limb.CHEST, -0.65, 0.2, -2.62, 1.3, 3.5, 0.4).cloth(c[1], 0);
        buttons(p, 0, 1.3, 0.95, 2, -2.85, mul(c[0], 0.8f));
        collar(p, c[1], 0.36, 1.05);
        for (int s = -1; s <= 1; s += 2) last(p, Limb.CHEST);
    }

    private static void rugby(Paint p, int[] c) {
        Weave w = (f, i, j) -> over(j + 2, 10) < 5 ? c[1] : -1;
        torso(p, c[0], w, 0.42, 0.48, 12.7, 0.5);
        for (int y = 0; y < 24; y++) if (over(y + 2, 10) < 5) for (int f : ROUND) p.rect(Area.BODY, UNDER, f, 0, y, Area.BODY.across(f) - 1, y, c[1]);
        sleeves(p, c[0], w, 0.34, 0.45, 0.48, 7.7, 0.6);
        cuffs(p, c[2], rib(c[2]), 0.34, 7.5, 8.7);
        p.box(Limb.CHEST, -0.8, 0.1, -2.72, 1.6, 4, 0.45).cloth(c[2], 0);
        buttons(p, 0, 1.4, 1.1, 2, -2.95, mul(c[2], 0.7f));
        collar(p, c[2], 0.46, 1.15);
        // elbows patched, a number on the back
        for (int s = -1; s <= 1; s += 2) on(p, LOWER[i(s)], s, -0.7, 4, 2.15, 1.9, 1.9, 0.5).cloth(mul(c[0], 0.8f), 0).small();
        p.box(Limb.CHEST, -2.6, 2, 2.2, 5.2, 4.6, 0.4).cloth(c[2], 0);
        number(last(p, Limb.CHEST), BACK, 0, 1, 15, c[0]);
        p.box(Limb.CHEST, 1.6, 2.7, -2.66, 1.3, 1.5, 0.35).fill(c[2]).px(FRONT, 1, 1, c[0]).small();
    }

    private static void flannel(Paint p, int[] c) {
        Weave w = check(c[0], c[1], c[2], 8);
        shirt(p, c[0], w, 0.42, mul(c[0], 0.85f), mul(c[2], 0.85f));
        for (int s = -1; s <= 1; s += 2) {
            cover(on(p, Limb.CHEST, s, 1.15, 2.4, -2.68, 2.3, 2.5, 0.4), c[0], 0, w);
            cover(on(p, Limb.CHEST, s, 1.05, 2.3, -2.85, 2.5, 0.9, 0.5), mul(c[0], 0.8f), 0, null).small();
            on(p, Limb.CHEST, s, 2.05, 2.65, -3, 0.5, 0.5, 0.3).fill(c[2]).small();
        }
    }

    /** A shirt buttoned to the neck: a yoke, a placket, a collar, cuffs with a button, tails cut round. */
    private static void shirt(Paint p, int rgb, Weave w, double out, int trim, int button) {
        torso(p, rgb, w, out, out + 0.06, 12.4, 0.5);
        if (w != null) for (int f : ROUND) for (int y = 0; y < 24; y++) for (int x = 0; x < Area.BODY.across(f); x++) {
            int k = w.at(f, x + 8, y);
            if (k >= 0) p.cloth(Area.BODY, UNDER, f, x, y, k);
        }
        for (int s = -1; s <= 1; s += 2) {
            cover(on(p, Limb.HIPS, s, 0.05, 12.2, -2.15 - out, 3.4, 1, 0.4), rgb, 0, w).taper(0.75f, 1);
            cover(on(p, Limb.HIPS, s, 0.02, 12.2, 1.75 + out, 3.8, 1.4, 0.4), rgb, 0, w).taper(0.8f, 1);
        }
        sleeves(p, rgb, w, out - 0.08, out, out, 7.6, 0.7);
        for (Limb l : LOWER) {
            cover(tube(p, l, 7.3, 8.8, 0.48, 0.44), trim, 0, null);
            on(p, l, l == Limb.FOREARM_R ? -1 : 1, 0.6, 7.8, -2.7, 0.5, 0.5, 0.3).fill(button).small();
        }
        placket(p, trim, -0.6, 1.2, out, 0.4, 12.9);
        buttons(p, 0, 1.9, 1.75, 6, -2.42 - out, button);
        collar(p, mul(trim, 1.1f), out, 1.15);
        p.box(Limb.CHEST, -4.1, 1.5, 1.82 + out, 8.2, 0.35, 0.35).fill(mul(trim, 0.8f)).small();
    }

    private static void tank(Paint p, int[] c) {
        for (int f : ROUND) p.rect(Area.BODY, UNDER, f, 0, f == RIGHT || f == LEFT ? 6 : 4, Area.BODY.across(f) - 1, 23, c[0]);
        for (int f : new int[] {FRONT, BACK}) for (int x : new int[] {3, 11}) p.rect(Area.BODY, UNDER, f, x, 0, x + 1, 3, c[0]);
        join(cover(p.shell(Limb.CHEST, 0.3, 2.6, 8.1), c[0], 0, rib(mul(c[0], 1.02f))), false, true);
        join(cover(p.shell(Limb.HIPS, 0.34, 7.9, 12.9), c[0], 0.5, rib(mul(c[0], 1.02f))), true, false);
        int edge = mul(c[0], 0.82f);
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, 1.7, -0.2, -2.4, 1.5, 3, 0.45).cloth(c[0], 0);
            on(p, Limb.CHEST, s, 1.7, -0.2, 1.95, 1.5, 3, 0.45).cloth(c[0], 0);
            on(p, Limb.CHEST, s, 1.7, -0.3, -2.4, 1.5, 0.4, 4.8).cloth(c[0], 0);
            on(p, Limb.CHEST, s, 1.45, 0.2, -2.5, 0.4, 2.4, 0.4).fill(edge).turn(0, 0, s * 8).small();
            on(p, Limb.CHEST, s, 3.1, 0.1, -2.5, 0.4, 2.8, 0.4).fill(edge).turn(0, 0, s * -14).small();
            on(p, Limb.CHEST, s, 3.1, 0.1, 2.1, 0.4, 2.8, 0.4).fill(edge).turn(0, 0, s * -14).small();
            on(p, Limb.CHEST, s, 4.05, 2.45, -2.2, 0.35, 0.4, 4.4).fill(edge).small();
        }
        p.box(Limb.CHEST, -1.55, 2.35, -2.5, 3.1, 0.45, 0.4).fill(edge);
        p.box(Limb.CHEST, -1.9, 1.9, 2.05, 3.8, 0.45, 0.4).fill(edge);
        p.box(Limb.CHEST, -1.8, 2.2, 1.95, 3.6, 0.6, 0.4).fill(c[0]);
        cover(p.shell(Limb.HIPS, 0.42, 12.3, 13.1), c[0], 0, null);
    }

    private static void jersey(Paint p, int[] c) {
        for (int s = -1; s <= 1; s += 2) shortSleeve(p, s, c[2], null, 0.32, 0.47, 3.6, 0.6);
        torso(p, c[0], (f, i, j) -> (f == RIGHT || f == LEFT) && i > 13 && i < 18 ? i == 14 || i == 17 ? c[1] : c[2] : (i + j) % 4 == 0 && (i & 1) == 0 ? mul(c[0], 0.9f) : -1, 0.48, 0.5, 13, 0.3);
        Box b = last(p, Limb.HIPS);
        b.band(b.ph - 2, c[1]);
        // the tee at the neck and shoulders, and the wide armholes' piping
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, 3.5, -0.25, -2.6, 1.05, 2.6, 5.2).cloth(c[2], 0);
            on(p, Limb.CHEST, s, 3.25, -0.2, -2.7, 0.45, 3, 0.4).fill(c[1]).turn(0, 0, s * -10);
            on(p, Limb.CHEST, s, 3.25, -0.2, 2.3, 0.45, 3, 0.4).fill(c[1]).turn(0, 0, s * -10);
            on(p, Limb.CHEST, s, 0, 1.7, -2.75, 2.1, 0.45, 0.45).fill(c[1]).turn(0, 0, s * -38).about(0, 1.95f, -2.5f);
        }
        p.box(Limb.CHEST, -1.5, -0.1, -2.6, 3, 1, 0.4).cloth(c[2], 0).taper(0.45f, 1);
        number(chest(p), FRONT, 4, 7, c[3], c[1]);
        // the number behind is sewn on
        for (int k = 0; k < 2; k++) {
            Box n = p.box(Limb.CHEST, 0.2 - k * 3.2, 1.9, 2.32, 2.5, 5, 0.4).fill(c[1]);
            String[] d = DIGITS[k == 0 ? c[3] / 10 : c[3] % 10];
            for (int f = 0; f < 6; f++) n.open(f);
            for (int y = 0; y < 10; y++) for (int x = 0; x < 5; x++) if (d[Math.min(6, y * 7 / 10)].charAt(x) == '1') n.px(BACK, x, y, mul(c[1], 1 - y * 0.01f));
        }
    }

    private static void butterfly(Paint p, int[] c) {
        torso(p, c[0], null, 0.42, 0.5, 12.9, 0.5);
        sleeves(p, c[0], null, 0.34, 0.46, 0.5, 8.6, 1);
        crew(p, c[1], 0.42);
        int[] k = {c[1], c[2], c[3]};
        draw(chest(p), FRONT, 1, 2, k, "111..........111", "12211......11221", "123221.11.122321", "1122221111222211", ".12232211223221.", "..112221122211..", "...1111111111...", "..122211112221..", "..123321123321..", "..12221..12221..", "...111....111...");
        // its upper wings lift off the cloth, and its body
        for (int s = -1; s <= 1; s += 2) {
            Box b = on(p, Limb.CHEST, s, 0.35, 2.1, -2.62, 2.7, 1.9, 0.3).fill(c[2]).turn(0, s * 9, s * -14).taper(0.72f, 1);
            b.band(0, c[1]).band(b.ph - 1, c[1]).rect(FRONT, s < 0 ? 0 : b.pw - 1, 0, s < 0 ? 0 : b.pw - 1, 3, c[1]).px(FRONT, 2, 1, c[3]);
            Box q = on(p, Limb.CHEST, s, 0.35, 4.5, -2.58, 1.9, 1.7, 0.28).fill(mix(c[2], c[3], 0.35f)).turn(0, s * 7, s * 16).taper(0.7f, 1);
            q.band(q.ph - 1, c[1]);
            on(p, Limb.CHEST, s, 0.15, 1.3, -2.62, 0.25, 1.3, 0.25).fill(c[1]).turn(0, 0, s * 24).small();
            // a small one to each sleeve
            draw(p.boxes.get(s < 0 ? 2 : 4), out(s), 2, 4, k, "1...1", "12.21", "12121", ".212.", ".1.1.");
            cuff(p, s, c[1]);
        }
        p.box(Limb.CHEST, -0.3, 2.6, -2.78, 0.6, 3.5, 0.4).fill(c[1]);
        draw(chest(p), BACK, 6, 4, k, "1...1", "12.21", "12121", ".212.", ".1.1.");
        last(p, Limb.HIPS).band(7, c[1]);
    }

    private static void cuff(Paint p, int s, int rgb) {
        cover(tube(p, LOWER[i(s)], 7.9, 8.9, 0.5, 0.5), rgb, 0, rib(rgb));
    }

    private static void blouse(Paint p, int[] c) {
        torso(p, c[0], null, 0.38, 0.3, 11.9, 0.7);
        int lit = mul(c[0], 1.05f);
        for (int s = -1; s <= 1; s += 2) {
            p.wrap(ARMS[i(s)], UNDER, 0, 19, c[0]);
            // gathered at the shoulder, full below the elbow, caught in at the wrist
            cover(tube(p, UPPER[i(s)], -2.4, 0.2, 0.3, 0.5), c[0], 1, null);
            join(cover(tube(p, UPPER[i(s)], 0, 4.15, 0.5, 0.36), c[0], 1, null), true, true);
            cover(tube(p, LOWER[i(s)], 3.9, 6.4, 0.38, 0.55), c[0], 1, null);
            cover(tube(p, LOWER[i(s)], 6.2, 7.7, 0.55, 0.2), c[0], 0.6, null);
            cover(tube(p, LOWER[i(s)], 7.5, 8.5, 0.34, 0.34), lit, 0, null);
            cover(tube(p, LOWER[i(s)], 8.3, 8.9, 0.34, 0.5), c[0], 0, rib(c[0]));
            on(p, LOWER[i(s)], s, 2.1, 7.8, -0.3, 0.4, 0.5, 0.5).fill(c[2]).small();
            // pin tucks
            for (int k = 0; k < 3; k++) on(p, Limb.CHEST, s, 1.5 + k * 0.7, 1.6, -2.5, 0.28, 4.4 - k * 0.7, 0.3).fill(mul(c[0], k == 1 ? 0.84f : 0.9f)).small();
        }
        placket(p, lit, -0.5, 1, 0.38, 0.5, 12);
        buttons(p, 0, 3.6, 1.5, 5, -2.78, c[2]);
        // the ribbon: round the neck, a soft bow, two long ends
        p.box(Limb.CHEST, -2.9, -0.25, -2.75, 5.8, 0.9, 5.5).cloth(c[1], 0);
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, 0.25, 0.85, -3.05, 2, 1.25, 0.6).cloth(c[1], 0).turn(0, s * -10, s * 12).taper(1, 0.8f);
            on(p, Limb.CHEST, s, 0.1, 1.7, -3, 0.95, s < 0 ? 4 : 3.3, 0.35).cloth(c[1], 0).turn(-3, 0, s * -9).taper(1.3f, 1).hang(0.4f);
        }
        p.box(Limb.CHEST, -0.45, 0.95, -3.2, 0.9, 1, 0.6).cloth(mul(c[1], 1.15f), 0);
    }

    private static void halfShirt(Paint p, int[] c) {
        Weave tartan = check(c[0], c[1], c[2], 8);
        Weave fine = (f, i, j) -> over(i, 4) == 0 ? c[3] : c[2];
        Weave w = (f, i, j) -> {
            if (f == LEFT || (f == BACK ? i < 16 : f != RIGHT && i >= 16)) return fine.at(f, i, j);
            return tartan.at(f, i, j);
        };
        shirt(p, c[0], w, 0.42, c[3], c[2]);
        for (int f : new int[] {FRONT, BACK}) p.rect(Area.BODY, UNDER, f, f == FRONT ? 8 : 0, 0, f == FRONT ? 15 : 7, 23, c[2]);
        p.rect(Area.BODY, UNDER, LEFT, 0, 0, 7, 23, c[2]);
        p.boxes.removeIf(b -> b.limb == Limb.ARM_L || b.limb == Limb.FOREARM_L);
        sleeve(p, 1, c[2], fine, 0.34, 0.42, 0.42, 7.6, 0.7);
        cuff(p, 1, c[3]);
        // one side hangs longer, with a pocket of the other's cloth, and a loop of braid
        cover(p.box(Limb.HIPS, 0.1, 12, -2.68, 4.1, 2.3, 0.4), c[2], 0, fine).taper(0.85f, 1);
        cover(p.box(Limb.CHEST, 1.2, 2.8, -2.72, 2.4, 2.6, 0.45), c[0], 0, tartan).rect(FRONT, 0, 0, 4, 0, c[3]);
        p.box(Limb.CHEST, -3.3, 2.6, -2.72, 2.1, 0.5, 0.4).fill(c[3]);
        for (int k = 0; k < 2; k++) p.box(Limb.CHEST, -3.1 + k * 1.3, 2.9, -2.74, 0.4, 2.2 - k * 0.6, 0.35).fill(c[3]).hang(0.3f).small();
    }

    private static void wrapTop(Paint p, int[] c) {
        torso(p, c[0], null, 0.42, 0.48, 12.9, 0.7);
        for (int s = -1; s <= 1; s += 2) {
            p.wrap(ARMS[i(s)], UNDER, 0, 15, c[0]);
            join(cover(tube(p, UPPER[i(s)], -2.25, 4.15, 0.34, 0.48), c[0], 0.9, null), false, true);
            join(cover(tube(p, LOWER[i(s)], 3.85, 6.6, 0.49, 0.5, 0.5), c[0], 0.8, null), true, false);
            cover(tube(p, LOWER[i(s)], 6.1, 6.9, 0.5, 0.5), c[1], 0, null);
        }
        // the collar crosses left over right, and a second, pale one under it
        Box under = p.box(Limb.CHEST, -3.1, -0.3, -2.62, 1.15, 5.4, 0.4).cloth(mix(c[1], 0xFFFFFF, 0.35f), 0);
        under.turn(0, 0, -36).about(-2.5f, -0.2f, -2.4f);
        p.box(Limb.CHEST, -3.5, -0.3, -2.68, 1.15, 5.9, 0.4).cloth(c[1], 0).turn(0, 0, -36).about(-2.9f, -0.2f, -2.4f);
        p.box(Limb.CHEST, 2.2, -0.35, -2.85, 1.25, 8.6, 0.5).cloth(c[1], 0).turn(0, 0, 37).about(2.8f, -0.2f, -2.5f);
        Box throat = chest(p);
        for (int y = 0; y < 5; y++) for (int x = 5 + y; x < 13 - y; x++) throat.px(FRONT, x, y, y == 0 ? mul(p.flesh, 0.92f) : p.flesh);
        cover(p.box(Limb.CHEST, -3.3, -0.35, 1.9, 6.6, 1.1, 0.75), c[1], 0, null);
        for (int s = -1; s <= 1; s += 2) on(p, Limb.CHEST, s, 2.5, -0.4, -2.5, 1, 0.5, 4.9).cloth(c[1], 0);
        // a narrow sash, knotted at the side
        p.shell(Limb.HIPS, 0.62, 8.7, 10.3).cloth(c[2], 0).band(1, mul(c[2], 1.18f));
        p.box(Limb.HIPS, 2.1, 8.6, -3.05, 1.5, 1.6, 0.7).cloth(mul(c[2], 1.1f), 0);
        for (int k = 0; k < 2; k++) p.box(Limb.HIPS, 2 + k * 0.9, 9.9, -3 + k * 0.1, 0.85, 3.4 - k, 0.4).cloth(c[2], 0).turn(-4, 0, k == 0 ? 8 : -8).hang(0.5f);
        // the side panel below, cut shorter on one side
        p.box(Limb.HIPS, -4.4, 12.6, -2.6, 5, 0.9, 0.4).cloth(c[0], 0).taper(0.9f, 1);
    }

    private static void waistcoat(Paint p, int[] c) {
        boolean checked = c[0] == 0x7A5A42;
        Weave w = checked ? check(c[0], mul(c[0], 0.78f), 0xC9A878, 8) : (f, i, j) -> over(i, 5) == 0 ? mul(c[0], 1.14f) : -1;
        for (int s = -1; s <= 1; s += 2) {
            // sleeves rolled to the elbow, in three folds
            p.wrap(ARMS[i(s)], UNDER, 0, 13, c[1]);
            join(cover(tube(p, UPPER[i(s)], -2.25, 4.1, 0.3, 0.42), c[1], 1, null), false, true);
            for (int k = 0; k < 2; k++) cover(tube(p, LOWER[i(s)], 3.9 + k * 0.75, 4.8 + k * 0.75, 0.5 - k * 0.03, 0.48), mul(c[1], 1 - k * 0.05f), 0, null);
        }
        torso(p, c[0], w, 0.46, 0.34, 12.1, 0.2);
        Box b = chest(p);
        for (int y = 0; y < 9; y++) for (int x = 0; x < 18; x++) if (Math.abs(x - 8.5) < 5 - y * 0.55) {
            b.px(FRONT, x, y, mul(c[1], x < 9 ? 1 : 0.95f));
            p.px(Area.BODY, UNDER, FRONT, x - 1, y, c[1]);
        }
        // the edges of the V, the points at the bottom, a buckle behind
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, 2.35, -0.2, -2.72, 0.85, 4.9, 0.45).cloth(mul(c[0], 1.1f), 0).turn(0, 0, s * 28);
            on(p, Limb.HIPS, s, 0.05, 11.9, -2.6, 2.3, 1.3, 0.4).cloth(c[0], 0).taper(0.35f, 1).turn(0, 0, s * 6);
            on(p, Limb.HIPS, s, 1.5, 9.2, -2.72, 2.1, 0.6, 0.4).cloth(mul(c[0], 0.82f), 0).turn(0, 0, s * -5).small();
            on(p, Limb.HIPS, s, 0.6, 9, 2.35, 3.6, 0.6, 0.35).cloth(mul(c[0], 0.75f), 0);
            on(p, Limb.CHEST, s, 3.6, -0.25, -2.55, 0.9, 0.5, 5.1).cloth(c[0], 0);
        }
        p.box(Limb.HIPS, -0.6, 8.85, 2.45, 1.2, 0.95, 0.4).fill(0xB9BDC6).rect(BACK, 1, 1, 1, 1, c[0]).small();
        for (int k = 0; k < 4; k++) p.box(k > 1 ? Limb.HIPS : Limb.CHEST, -0.28, 5.1 + k * 1.75, -2.72, 0.56, 0.56, 0.35).fill(0xB79A62).small();
        // the tie and its knot, the shirt's collar
        p.box(Limb.CHEST, -0.55, 0.95, -2.82, 1.1, 3.8, 0.45).cloth(c[2], 0).taper(1.2f, 1).rect(FRONT, 0, 3, 1, 3, mul(c[2], 1.5f));
        p.box(Limb.CHEST, -0.6, 0.15, -2.95, 1.2, 1, 0.6).cloth(mul(c[2], 1.12f), 0).taper(0.75f, 1);
        collar(p, mul(c[1], 1.04f), 0.44, 1);
    }

    private static void combat(Paint p, int[] c) {
        torso(p, c[0], null, 0.36, 0.34, 12.6, 0.5);
        sleeves(p, c[0], null, 0.28, 0.34, 0.3, 8.1, 0.8);
        int lit = mul(c[0], 1.22f);
        // a high neck with a slanting zip
        cover(p.box(Limb.CHEST, -2.7, -0.5, -2.85, 5.4, 1.6, 5.7), lit, 0, null);
        p.box(Limb.CHEST, 0.9, -0.3, -2.95, 0.5, 6, 0.4).fill(mul(c[2], 0.6f)).turn(0, 0, 14).small();
        p.box(Limb.CHEST, 0.85, 0.5, -3.1, 0.55, 1.1, 0.35).fill(c[2]).small();
        // panels over the shoulders and ribs, stitched
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, 2.4, 2, -2.58, 1.9, 5.6, 0.4).cloth(c[1], 0).taper(0.8f, 1).band(3, lit);
            on(p, UPPER[i(s)], s, -0.9, -2.55, -2.2, 3.4, 2.4, 4.4).cloth(c[1], 0).taper(0.95f, 1).band(3, lit);
            cover(tube(p, LOWER[i(s)], 4.6, 8.4, 0.48, 0.42), c[1], 0, null).band(1, lit).band(5, lit);
            for (int k = 0; k < 2; k++) {
                cover(tube(p, LOWER[i(s)], 5.2 + k * 1.7, 5.8 + k * 1.7, 0.56, 0.55), mul(c[1], 0.7f), 0, null);
                on(p, LOWER[i(s)], s, 2.45, 5.15 + k * 1.7, -0.5, 0.3, 0.75, 1).fill(c[2]).small();
            }
        }
        // straps across the chest, joined by a ring, and a belt
        p.box(Limb.CHEST, -4.45, 3.1, -2.68, 8.9, 0.75, 0.4).cloth(mul(c[1], 0.75f), 0);
        p.box(Limb.CHEST, -4.45, 3.1, 2.1, 8.9, 0.75, 0.4).cloth(mul(c[1], 0.75f), 0);
        p.box(Limb.CHEST, -0.6, 2.85, -2.9, 1.2, 1.2, 0.4).fill(c[2]).rect(FRONT, 1, 1, 1, 1, c[0]);
        for (int s = -1; s <= 1; s += 2) on(p, Limb.CHEST, s, 1.6, -0.2, -2.72, 0.75, 3.6, 0.4).cloth(mul(c[1], 0.75f), 0);
        p.shell(Limb.HIPS, 0.58, 9.2, 10.3).cloth(mul(c[1], 0.7f), 0);
        p.box(Limb.HIPS, -0.9, 9, -2.95, 1.8, 1.5, 0.5).fill(c[2]).rect(FRONT, 1, 1, 2, 1, c[0]);
        on(p, Limb.HIPS, 1, 1.8, 9.9, -2.9, 1.9, 2, 0.5).cloth(c[1], 0).band(1, lit);
        on(p, Limb.HIPS, 1, 1.7, 9.8, -3.05, 2.1, 0.8, 0.5).cloth(mul(c[1], 1.15f), 0).small();
    }

    private static void jackets() {}

    private static void bottoms() {}
}
