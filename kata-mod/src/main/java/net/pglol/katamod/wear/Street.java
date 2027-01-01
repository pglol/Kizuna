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

    /** Folds, in whole pixels: two or three steps down and inwards from a side seam, in one darker tone. how: how many. */
    private static void creases(Box b, int rgb, double how) {
        int low = mul(rgb, 0.9f), turn = (int) Math.round((b.x + b.y * 3 + b.limb.ordinal() * 5) * 2);
        for (int f = 0; f < 4; f++) {
            int n = b.across(f) / 2, m = b.down(f) / 2, many = (int) Math.round(how * m / 4.0);
            if (n < 3 || m < 3) continue;
            for (int q = 0; q < many; q++) {
                int y = 1 + over(turn + f * 3 + q * 3, m - 2), run = 2 + over(turn + q + f, 2);
                for (int k = 0; k < run && y + k / 2 < m - 1; k++) {
                    int x = (q + f + turn & 1) == 0 ? k : n - 1 - k;
                    b.rect(f, x * 2, (y + k / 2) * 2, x * 2 + 1, (y + k / 2) * 2 + 1, low);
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

    /** Denim: flat blue, with whole pixels worn paler here and there. */
    private static Weave denim(int rgb) {
        int pale = mul(rgb, 1.09f), low = mul(rgb, 0.93f);
        return (f, i, j) -> {
            int x = Math.floorDiv(i, 2), y = Math.floorDiv(j, 2), k = over(x * 3 + y * 5 + f * 2, 11);
            return k == 0 || k == 3 ? pale : k == 7 ? low : -1;
        };
    }

    /** Ribs that run down, for cuffs and hems and necks. */
    private static Weave rib(int rgb) {
        int low = mul(rgb, 0.84f);
        return (f, i, j) -> over(i, 4) < 2 ? low : -1;
    }

    /** Little flowers set out in rows, each other row between the last, with a leaf to each. */
    private static Weave flowers(int petal, int other, int heart, int leaf) {
        return (f, i, j) -> {
            int w = Math.floorDiv(i, 2), h = Math.floorDiv(j, 2), row = Math.floorDiv(h, 4), x = over(w + (row & 1) * 3, 6), y = over(h, 4);
            if (x == 1 && y == 1) return heart;
            if (x == 1 && (y == 0 || y == 2) || y == 1 && (x == 0 || x == 2)) return (row + Math.floorDiv(w + (row & 1) * 3, 6) & 1) == 0 ? petal : other;
            return x == 3 && y == 2 ? leaf : -1;
        };
    }

    /** Big open flowers and broad leaves, for a holiday shirt. */
    private static Weave blooms(int petal, int heart, int leaf) {
        String[] g = {".11...2.", "1441..22", "1441....", ".11.2...", "....22.1", ".2.....1", "22......"};
        int[] c = {petal, leaf, 0, heart};
        return (f, i, j) -> {
            char k = g[over(Math.floorDiv(j, 2), 7)].charAt(over(Math.floorDiv(i, 2), 8));
            return k == '.' ? -1 : c[k - '1'];
        };
    }

    /** Waves, one line under another, drawn in steps. */
    private static Weave waves(int line, int inner) {
        return (f, i, j) -> {
            int y = Math.floorDiv(j, 2) + (over(Math.floorDiv(i, 2), 6) < 3 ? 1 : 0), k = over(y, 6);
            return k == 0 ? line : k == 3 ? inner : -1;
        };
    }

    /** Rows of running stitch, as a mended work jacket has. */
    private static Weave sashiko(int thread) {
        return (f, i, j) -> over(j, 4) == 1 && over(i + (Math.floorDiv(j, 4) & 1) * 4, 8) < 4 ? thread : -1;
    }

    /** Arrow feathers, in columns. */
    private static Weave arrows(int rgb) {
        return (f, i, j) -> {
            int x = over(Math.floorDiv(i, 2), 6);
            return over(Math.floorDiv(j, 2) + (x < 3 ? x : 5 - x), 6) < 2 ? rgb : -1;
        };
    }

    /** Broken blotches with square edges. */
    private static Weave camo(int a, int b) {
        String[] g = {"11....22....", "1111..222...", ".11....2..11", "....22...111", "22.2222...1.", "222..22.....", ".2......11..", "...11..1111.", "..1111..11..", "...11......2"};
        return (f, i, j) -> {
            char k = g[over(Math.floorDiv(j, 2), 10)].charAt(over(Math.floorDiv(i, 2) + f * 5, 12));
            return k == '1' ? a : k == '2' ? b : -1;
        };
    }

    /** Knitted: broad ribs, far apart. */
    private static Weave knit(int rgb) {
        int low = mul(rgb, 0.92f);
        return (f, i, j) -> over(i, 8) < 2 ? low : -1;
    }

    /** Corduroy: fine cords. */
    private static Weave cord(int rgb) {
        int low = mul(rgb, 0.9f);
        return (f, i, j) -> over(i, 4) < 2 ? low : -1;
    }

    /** Deep fleece: tufts. */
    private static Weave tufts(int rgb) {
        int low = mul(rgb, 0.92f), lit = mul(rgb, 1.06f);
        return (f, i, j) -> {
            int k = over(Math.floorDiv(i, 2) + Math.floorDiv(j, 2) * 2, 5);
            return k == 0 ? low : k == 2 ? lit : -1;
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
        double in = arm(l) ? 1 : 2, odd = right ? 0 : 0.02, most = Math.max(top, low), near = arm(l) ? Math.min(0.3, 0.04 + most * 0.2) : 0.04 + most * 0.05;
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

    /** Worn outside the trousers: their belt's out of the way, so that it doesn't come through (but not what goes over a top, as dungarees do). */
    private static void untuck(Paint p) {
        for (Box b : p.boxes) if (!b.hair && b.limb == Limb.CHEST) return;
        p.boxes.removeIf(b -> !b.hair && b.limb == Limb.HIPS && b.y < 10.6 && b.y + b.h < 12.6);
    }

    /** The body of a top, down to this far (12 the hips' end), with its flat colours under it. */
    private static void torso(Paint p, int rgb, Weave w, double out, double low, double hem, double how) {
        untuck(p);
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

    /** A picture put on a face, in whole pixels (two of ours each way), a letter to each: 1 is the first of the colours, . is nothing. */
    private static Box print(Box b, int f, int x, int y, int[] c, String... rows) {
        for (int j = 0; j < rows.length; j++) for (int i = 0; i < rows[j].length(); i++) {
            char k = rows[j].charAt(i);
            if (k != '.') b.rect(f, x + i * 2, y + j * 2, x + i * 2 + 1, y + j * 2 + 1, c[k - '1']);
        }
        return b;
    }

    /** The last piece put on this limb: what a print goes on. */
    private static Box last(Paint p, Limb l) {
        for (int i = p.boxes.size() - 1; i >= 0; i--) if (p.boxes.get(i).limb == l) return p.boxes.get(i);
        throw new IllegalStateException();
    }

    private static final String[][] DIGITS = {
        {"111", "1.1", "1.1", "1.1", "111"}, {".1.", "11.", ".1.", ".1.", "111"}, {"111", "..1", "111", "1..", "111"}, {"111", "..1", ".11", "..1", "111"}, {"1.1", "1.1", "111", "..1", "..1"},
        {"111", "1..", "111", "..1", "111"}, {"111", "1..", "111", "1.1", "111"}, {"111", "..1", "..1", "..1", "..1"}, {"111", "1.1", "111", "1.1", "111"}, {"111", "1.1", "111", "..1", "111"}};

    /** Two figures, seven pixels across and five down. */
    private static void number(Box b, int f, int x, int y, int n, int rgb) {
        print(b, f, x, y, new int[] {rgb}, DIGITS[n / 10]);
        print(b, f, x + 8, y, new int[] {rgb}, DIGITS[n % 10]);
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
        parted(join(cover(p.shell(Limb.HIPS, out + 0.05, 7.9, hem), rgb, how, w), true, false).taper(tw, td).open(FRONT).open(BOTTOM), (gap + wide) / 2);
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

    /** Nothing across the gap of an open jacket, from above or below. */
    private static Box parted(Box b, double gap) {
        for (int f : new int[] {TOP, BOTTOM}) for (int j = 0; j < b.pd; j++) for (int x = 0; x < b.pw; x++) {
            if (Math.abs(x + 0.5 - b.pw / 2.0) < gap * 2 + 1 && (f == TOP ? j > b.pd - 4 : j < 4)) b.hole(f, x, j);
        }
        return b;
    }

    /** A band round the bottom of an open jacket. */
    private static void hem(Paint p, int rgb, Weave w, double out, double gap, double y0, double y1) {
        parted(cover(p.shell(Limb.HIPS, out, y0, y1), rgb, 0, w).open(FRONT), gap);
        for (int s = -1; s <= 1; s += 2) cover(on(p, Limb.HIPS, s, gap, y0, -2.04 - out, 4.02 + out - gap, y1 - y0, 0.5), rgb, 0, w);
    }

    /** A panel of a skirt: leaning out from the body, wider at the bottom, its inner edge upright. */
    private static Box flare(Box b, int s, double lean, double grow) {
        float[][] c = b.turn((float) lean, 0, 0).corners();
        for (int n = 0; n < 8; n++) if ((n & 2) != 0 && (n & 1) == 0 == s < 0) c[n][0] += s * grow;
        b.free = c;
        return b;
    }

    /** The tails of a long coat or a haori, swung with the legs: two fronts, two backs with a vent between them, and the sides. */
    private static void tails(Paint p, int rgb, Weave w, double out, double gap, double to, double flare, double how, int hem) {
        for (int s = -1; s <= 1; s += 2) {
            double wide = 4.05 + out;
            double grow = (to - 10.9) * Math.sin(Math.toRadians(flare));
            Box[] all = {flare(on(p, Limb.SKIRT_FRONT, s, gap, 10.9, -2.1 - out, wide - gap, to - 10.9, 0.5), s, -flare, grow),
                flare(on(p, Limb.SKIRT_BACK, s, 0.06, 10.9, 1.6 + out, wide - 0.06, to - 10.9, 0.5), s, flare, grow),
                on(p, Limb.SKIRT_SIDE, s, 3.52 + out, 10.9, -2 - out, 0.5, to - 10.9, 4 + 2 * out).turn(0, 0, (float) (s * -flare)).taper(1, (float) (1 + grow / (2 + out)))};
            for (Box b : all) {
                join(cover(b, rgb, how, w), true, false);
                if (hem >= 0) for (int f = 0; f < 4; f++) b.rect(f, 0, b.ph - 2, b.across(f) - 1, b.ph - 2, hem);
            }
        }
        int g = (int) Math.ceil(gap * 2), y = (int) ((to - 12) * 2) - 1;
        for (int s = -1; s <= 1; s += 2) {
            p.rect(LEGS[i(s)], OVER, FRONT, s < 0 ? 0 : g, 0, s < 0 ? 7 - g : 7, y, rgb);
            p.rect(LEGS[i(s)], OVER, BACK, 0, 0, 7, y, rgb);
            p.rect(LEGS[i(s)], OVER, out(s), 0, 0, 7, y, rgb);
        }
    }

    /** Lapels that fold back from the fronts, a notch in each, and the collar behind. */
    private static void lapels(Paint p, int rgb, double out, double tall, double x) {
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, x, 0.75, -2.7 - out, 1.9, tall, 0.5).cloth(rgb, 0).taper(0.3f, 1).turn(0, s * 8, s * 9);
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
        Rail.add("st_tee_block", "Cut-out print tee", Slot.TOP, 2200, "street home summer", Street::blockTee, in("Cream", 0xEAE4D6, 0xC8553D, 0x2F4858, 0xE2A23B), in("Ink", 0x2A2C36, 0xE8DFC9, 0xC8553D, 0x5E8C86), in("Moss", 0x5E6B4E, 0xE9E0C6, 0xD98E3F, 0x2C3328));
        Rail.add("st_tee_brush", "Brushstroke tee", Slot.TOP, 2400, "street summer night", Street::brushTee, in("White on black", 0x24252B, 0xECE8DF, 0xB23A36), in("Black on white", 0xEEEBE4, 0x25252B, 0xB23A36), in("Cobalt on stone", 0xC9C2B3, 0x2C4C94, 0x1F2A48));
        Rail.add("st_tee_sun", "Low sun tee", Slot.TOP, 2800, "street summer outdoor", Street::sunTee, in("Faded navy", 0x34425C, 0xE8794A, 0xF0B65A, 0xE9E0CF), in("Bone", 0xE6DECB, 0xC9503C, 0xE99A4E, 0x3C5A6B), in("Plum", 0x58405E, 0xE58AA0, 0xF2C2A2, 0x2E2238));
        Rail.add("st_layer_tee", "Tee over long sleeves", Slot.TOP, 0, "street home starter", Street::layerTee, in("Black over white", 0x2B2C33, 0xE8E5DD, 0xC8553D), in("Rust over cream", 0xA94F35, 0xE9E0CC, 0xF0D9A8), in("Grey over stripes", 0x8E9299, 0xE8E5DD, 0x2E3446), in("Lilac over black", 0xB3A3CC, 0x2B2A33, 0xF2EEF6));
        Rail.add("st_warmer_tee", "Tee with arm warmers", Slot.TOP, 3600, "street night summer", Street::warmerTee, in("Black and red", 0x26262C, 0x8F2F36, 0xD9D4CA), in("Pink and grey", 0xD9A3B2, 0x575A66, 0xF3ECEA), in("White and teal", 0xE9E7E1, 0x35706F, 0x24373B));
        Rail.add("st_hoodie", "Heavy hoodie", Slot.TOP, 0, "street home starter winter", Street::hoodie, in("Grey marl", 0x9A9DA3, 0x6B6E76, 0xEDEAE4), in("Black", 0x2A2B31, 0x17181C, 0xE8E4DA), in("Brick red", 0xA63A34, 0x6C2423, 0xF0E9DE), in("Forest", 0x3E5A48, 0x26392E, 0xE2D9BE), in("Oat", 0xCDBDA0, 0x93826A, 0x5B4B3A));
        Rail.add("st_hoodie_half", "Split hoodie", Slot.TOP, 6800, "street night", Street::halfHoodie, in("Red and cream", 0xB23B36, 0xE8E0D0, 0x2A2A30), in("Black and violet", 0x26262D, 0x6B5A9A, 0xE9E5F0), in("Teal and sand", 0x2F6B6B, 0xD8C8A4, 0x23302F));
        Rail.add("st_hoodie_cut", "Cut-off hoodie over sleeves", Slot.TOP, 5800, "street sport night", Street::cutHoodie, in("Black over grey", 0x2B2C32, 0x9A9DA3, 0xE8E4DA, 0), in("Mustard over stripes", 0xC2913A, 0xE9E4D8, 0x3A2E24, 0x2E3446), in("Violet over black", 0x6F5C9A, 0x2A2930, 0xEDE9F4, 0));
        Rail.add("st_crop_jumper", "Short jumper and long shirt", Slot.TOP, 5200, "street home winter", Street::shortJumper, in("Mint", 0x9CC5AE, 0xEFEBE2, 0x5E8C76), in("Mustard", 0xC9962F, 0xE8E4DA, 0x8A5F1B), in("Charcoal", 0x43464F, 0xDCE3EA, 0x24262C));
        Rail.add("st_stripe_knit", "Slouchy striped knit", Slot.TOP, 5800, "street home winter", Street::stripeKnit, in("Navy and ecru", 0xE4DCC8, 0x2F3B59, 0x2F3B59), in("Black and red", 0x28272C, 0x9C3034, 0x28272C), in("Lilac and plum", 0xC3B2D6, 0x5A3E66, 0x5A3E66), in("Moss and cream", 0x6D7450, 0xE2D8BE, 0x4A5036));
        Rail.add("st_cable_jumper", "Cable jumper", Slot.TOP, 7800, "street home winter outdoor", Street::cable, in("Cream", 0xE7DDC6), in("Bottle green", 0x35513F), in("Burgundy", 0x6E2B35), in("Sky", 0x94B3C6));
        Rail.add("st_turtleneck", "Roll neck", Slot.TOP, 0, "street home winter starter", Street::rollNeck, in("Black", 0x26272C), in("Ivory", 0xE8E0D0), in("Camel", 0xB88B58), in("Wine", 0x6C2D39));
        Rail.add("st_chunky_neck", "Chunky roll neck", Slot.TOP, 8200, "street home winter outdoor", Street::chunky, in("Oat", 0xD3C4A6), in("Forest", 0x38533F), in("Rust", 0xA9583A), in("Ink", 0x32343E));
        Rail.add("st_polo", "Knitted polo", Slot.TOP, 2600, "street home summer", Street::polo, in("Bottle green", 0x2F4D3E, 0xE9DFC6), in("Ecru", 0xE5DCC6, 0x8C5A3A), in("Navy", 0x2C3A5A, 0xC8553D), in("Dusty pink", 0xCFA09E, 0xF3ECE4));
        Rail.add("st_rugby", "Rugby shirt", Slot.TOP, 5400, "street outdoor", Street::rugby, in("Navy and gold", 0x2C3852, 0xD0A03C, 0xEEEAE0), in("Green and cream", 0x2F5544, 0xE7DEC6, 0xEEEAE0), in("Burgundy and sky", 0x702F3C, 0x8FB2C8, 0xEEEAE0));
        Rail.add("st_flannel", "Flannel shirt", Slot.TOP, 4200, "street home outdoor winter", Street::flannel, in("Red", 0xA5383A, 0x2B2629, 0xE5D6B8), in("Green", 0x4C6B50, 0x23302B, 0xD9C27A), in("Blue", 0x4F6E93, 0x232C40, 0xE4E2DC), in("Brown", 0x8C6746, 0x3A2A24, 0xE6CFA0));
        Rail.add("st_shirt", "Plain big shirt", Slot.TOP, 3800, "street home formal", Street::plainShirt, in("White", 0xEBE8E0, 0xB9B4A6), in("Blue stripe", 0xE4E8EC, 0x8C9AAF, 0x8FA9C9), in("Black", 0x2B2C32, 0x6D7078), in("Sage", 0x9DAF94, 0xE9E4D6));
        Rail.add("st_football", "Football shirt", Slot.TOP, 5200, "street sport summer", Street::football, in("Red and white", 0xA83235, 0xEBE6DC, 0xEBE6DC, 17), in("Sky and navy", 0x8FB6D0, 0x2B3852, 0xF2EEE4, 24), in("Black and gold", 0x2A2B30, 0xC9A04A, 0xE9E2D0, 80));
        Rail.add("st_tank", "Ribbed tank top", Slot.TOP, 0, "street home summer starter", Street::tank, in("White", 0xEAE8E2), in("Black", 0x28292E), in("Olive", 0x6B7050));
        Rail.add("st_jersey", "Court jersey over a tee", Slot.TOP, 4800, "street sport summer", Street::jersey, in("Purple", 0x54407E, 0xE0B04A, 0xEDEAE4, 48), in("Cream", 0xE8E1CF, 0xB23F36, 0x2B2C33, 7), in("Teal", 0x2D6F72, 0xEDEAE0, 0x26282E, 91), in("Black", 0x26272D, 0xC9CCD2, 0xE9E6DF, 30));
        Rail.add("st_butterfly", "Butterfly long sleeve", Slot.TOP, 5600, "street night", Street::butterfly, in("Orange", 0xD97B34, 0x2A2022, 0xF2C562, 0xF3E9D6), in("Black", 0x27272D, 0x7FA9C9, 0xDCE9F0, 0x3A4C66), in("Lavender", 0xBDB0DA, 0x4A3A70, 0xE9A6C0, 0xF5EEF8));
        Rail.add("st_blouse", "Tied-neck blouse", Slot.TOP, 5200, "street formal girls", Street::blouse, in("Ivory", 0xEFE8DA, 0x5A4636, 0xC9A45A), in("Powder blue", 0xB4C8D8, 0x2F3B59, 0xE9E4DA), in("Black", 0x2B2A30, 0xE6DFD2, 0xC9A45A), in("Rose", 0xDDB3B4, 0x7A3644, 0xF1E8DF));
        Rail.add("st_half_shirt", "Two-shirt shirt", Slot.TOP, 7200, "street night", Street::halfShirt, in("Check and white", 0xA5383A, 0x26252A, 0xE9E5DC, 0x2A2A30), in("Blue and stripe", 0x46628A, 0x1F2A40, 0xE7E2D6, 0x7A3B3B), in("Green and black", 0x57775A, 0x24322A, 0x2A2B30, 0xD9CFB6));
        Rail.add("st_wrap_top", "Crossed-collar top", Slot.TOP, 5800, "street traditional home", Street::wrapTop, in("Indigo", 0x33415F, 0xE6DFCF, 0xA9473A), in("Charcoal", 0x3A3B42, 0xB9AE98, 0x6F7F6A), in("Plaster pink", 0xD3AEA2, 0x6E3D42, 0xEFE6D8), in("Tea green", 0x95A584, 0xEFE9D6, 0x4A5740));
        Rail.add("st_waistcoat", "Shirt, tie and waistcoat", Slot.TOP, 8600, "street formal night", Street::waistcoat, in("Grey", 0x5A5F6B, 0xECE8DF, 0x3A2A2A), in("Brown check", 0x7A5A42, 0xE9E2D2, 0x35503F), in("Black", 0x29292F, 0xDAD4C8, 0x7E2D33), in("Navy", 0x2D3955, 0xE8E8E8, 0xB98C3F));
        Rail.add("st_combat", "Strapped black top", Slot.TOP, 9800, "street night outdoor", Street::combat, in("Black", 0x25262B, 0x3A3C44, 0x9EA3AC), in("Graphite", 0x454952, 0x2A2C32, 0xC2A25A), in("Deep olive", 0x3F4536, 0x23261F, 0xA9AEB4));
    }

    /** A hoodie with its sleeves cut off, over long ones. */
    private static void cutHoodie(Paint p, int[] c) {
        sleeves(p, c[1], c[3] > 0 ? stripes(6, 2, c[3]) : null, 0.2, 0.26, 0.3, 8.2, 0.5);
        cuffs(p, c[1], rib(c[1]), 0.4, 7.6, 8.7);
        torso(p, c[0], null, 0.44, 0.5, 12, 0.5);
        ribbedHem(p, c[0], 0.38, 11.9, 13);
        hood(p, c[0], mul(c[0], 0.66f), null, 0.44, true, c[2]);
        kangaroo(p, c[0], 0.44);
        // the armholes, left raw
        for (int s = -1; s <= 1; s += 2) cover(tube(p, UPPER[i(s)], -2.35, 0.4, 0.42, 0.5), c[0], 0.4, null).band(5, mul(c[0], 1.25f));
    }

    /** A plain shirt, its collar buttoned, one pocket. */
    private static void plainShirt(Paint p, int[] c) {
        Weave w = c.length > 2 ? (f, i, j) -> over(i, 6) < 2 ? c[2] : -1 : null;
        shirt(p, c[0], w, 0.4, mul(c[0], 0.95f), c[1]);
        cover(on(p, Limb.CHEST, 1, 1.2, 2.7, -2.66, 2.5, 2.5, 0.4), c[0], 0, w).band(0, mul(c[0], 0.82f));
        for (int s = -1; s <= 1; s += 2) on(p, Limb.CHEST, s, 1.75, 0.95, -3.1, 0.5, 0.5, 0.3).fill(c[1]).small();
    }

    /** Thick ribs and a neck that folds over twice. */
    private static void chunky(Paint p, int[] c) {
        Weave w = (f, i, j) -> over(i, 4) < 2 ? mul(c[0], 0.86f) : -1;
        torso(p, c[0], w, 0.45, 0.5, 12.4, 0);
        cover(p.shell(Limb.HIPS, 0.58, 11.6, 13.2), mul(c[0], 1.06f), 0, w);
        sleeves(p, c[0], w, 0.38, 0.49, 0.5, 7.6, 0);
        cuffs(p, mul(c[0], 1.06f), w, 0.58, 7, 8.9);
        for (int k = 0; k < 2; k++) cover(p.box(Limb.CHEST, -3.2 + k * 0.3, -0.7 + k * 1.05, -3.1 + k * 0.2, 6.4 - k * 0.6, 1.3, 6.2 - k * 0.4), mul(c[0], 1.1f - k * 0.08f), 0, w);
        for (int s = -1; s <= 1; s += 2) cover(on(p, Limb.CHEST, s, 3.2, -0.5, -2.5, 1.1, 1, 5), mul(c[0], 1.1f), 0, null);
    }

    /** A football shirt: a V at the neck, a broad sash, a number behind. */
    private static void football(Paint p, int[] c) {
        Weave w = (f, i, j) -> f == FRONT && over(Math.floorDiv(i, 2) + Math.floorDiv(j, 2) - 1, 40) > 10 && over(Math.floorDiv(i, 2) + Math.floorDiv(j, 2) - 1, 40) < 15 ? c[1] : -1;
        torso(p, c[0], w, 0.42, 0.5, 12.9, 0.3);
        last(p, Limb.HIPS).band(last(p, Limb.HIPS).ph - 1, c[1]).band(last(p, Limb.HIPS).ph - 2, c[1]);
        for (int s = -1; s <= 1; s += 2) {
            shortSleeve(p, s, c[0], null, 0.34, 0.49, 3, 0.4);
            cover(tube(p, UPPER[i(s)], 2.6, 3.5, 0.55, 0.55), c[1], 0, null);
            on(p, UPPER[i(s)], s, 1.95, -1.4, -0.5, 0.55, 1, 1).fill(c[2]).small();
            on(p, Limb.CHEST, s, 0, 1.7, -2.72, 2.4, 0.6, 0.45).fill(c[1]).turn(0, 0, s * -38).about(0, 2, -2.5f);
            on(p, Limb.CHEST, s, 1.9, -0.25, -2.5, 1.2, 0.5, 5).cloth(c[1], 0);
        }
        p.box(Limb.CHEST, -1.5, -0.1, -2.56, 3, 1.3, 0.4).fill(p.flesh).taper(0.4f, 1);
        p.box(Limb.CHEST, 2, 2.4, -2.66, 1.5, 1.5, 0.35).fill(c[2]).px(FRONT, 1, 1, c[0]).small();
        number(chest(p), BACK, 2, 4, c[3], c[2]);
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

    /** The upper sleeve of that arm, as it was first put on. */
    private static Box arm(Paint p, int s) {
        for (Box b : p.boxes) if (b.limb == UPPER[i(s)] && b.ph > 9) return b;
        throw new IllegalStateException();
    }

    private static void pocketTee(Paint p, int[] c) {
        tee(p, c[0], null);
        on(p, Limb.CHEST, 1, 1, 2.7, -2.56, 2.4, 2.5, 0.35).cloth(mul(c[0], 1.05f), 0).rect(FRONT, 0, 0, 4, 0, mul(c[0], 0.8f));
        on(p, Limb.CHEST, 1, 3, 2.9, -2.62, 0.5, 0.9, 0.3).fill(c[1]).small();
        // the hem's split at the sides, longer behind
        p.box(Limb.HIPS, -4.1, 12.6, 1.95, 8.2, 0.8, 0.5).cloth(c[0], 0);
        on(p, Limb.ARM_L, 1, 2.3, 2.3, -0.5, 0.35, 0.7, 1).fill(c[1]).small();
    }

    private static void blockTee(Paint p, int[] c) {
        tee(p, c[0], null);
        int[] k = {c[1], c[2], c[3], mix(c[1], c[2], 0.5f)};
        print(chest(p), FRONT, 2, 4, k, "..11122", "1111122", "1114422", "1114422", ".133322");
        print(chest(p), BACK, 2, 4, k, "111.33.", "111433.", ".24422.", ".222.33", ".222.33");
        // one shape's sewn on, and another on a sleeve
        p.box(Limb.CHEST, -2.3, 2.3, -2.55, 1.5, 1.5, 0.3).fill(c[1]).turn(0, 0, 14).small();
        p.box(Limb.CHEST, 1, 4.9, -2.55, 1.4, 1.9, 0.3).fill(c[2]).turn(0, 0, -6).small();
        on(p, Limb.ARM_L, 1, 2.3, 0, -1, 0.3, 1.6, 2).fill(c[3]).small();
    }

    private static void brushTee(Paint p, int[] c) {
        tee(p, c[0], null);
        int[] k = {c[1], c[2], mix(c[0], c[1], 0.5f)};
        print(chest(p), FRONT, 2, 4, k, "....1..", "...11..", "1111111", "..11..1", ".11.113", "13..1..");
        print(chest(p), BACK, 2, 2, k, "....1..", "...11..", ".111...", "1111111", "..11.1.", ".11..1.", "13..11.");
        // the maker's red seal, sewn on
        p.box(Limb.CHEST, 2.1, 5.6, -2.6, 1.1, 1.4, 0.35).fill(c[2]).px(FRONT, 0, 1, c[1]).px(FRONT, 1, 0, c[1]).small();
        p.box(Limb.HIPS, -3.3, 11.2, -2.7, 0.9, 1.1, 0.35).fill(c[2]).small();
    }

    private static void sunTee(Paint p, int[] c) {
        tee(p, c[0], null);
        int[] k = {c[1], c[2], c[3]};
        String[] sun = {"..222..", ".22222.", ".22222.", "1111111", ".......", ".11111."};
        print(chest(p), FRONT, 2, 4, k, sun);
        print(chest(p), BACK, 2, 4, k, sun);
        Box hips = last(p, Limb.HIPS);
        for (int f = 0; f < 4; f++) for (int i = 0; i < hips.across(f); i++) {
            int top = 4 + (over(i / 2 + f, 4) < 2 ? 0 : 2);
            hips.px(f, i, top, c[3]).px(f, i, top + 1, c[3]);
        }
        for (int s = -1; s <= 1; s += 2) last(p, UPPER[i(s)]).band(8, c[1]).band(7, c[1]).band(6, c[2]).band(5, c[2]);
    }

    private static void layerTee(Paint p, int[] c) {
        sleeves(p, c[1], c[2] == 0x2E3446 ? stripes(6, 2, c[2]) : null, 0.2, 0.24, 0.3, 8.2, 0.8);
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
        print(chest(p), FRONT, 2, 4, k, "1111...", "1111...", "112222.", "112222.", "..2222.", "..2222.");
        p.box(Limb.CHEST, -0.5, 4, -2.6, 1, 1, 0.35).fill(c[2]).small();
    }

    private static void warmerTee(Paint p, int[] c) {
        tee(p, c[0], null);
        for (int s = -1; s <= 1; s += 2) {
            p.px(ARMS[i(s)], UNDER, FRONT, 0, 0, c[0]);
            for (int f : ROUND) p.rect(ARMS[i(s)], UNDER, f, 0, 14, ARMS[0].across(f) - 1, 21, c[1]);
            cover(tube(p, LOWER[i(s)], 4.7, 8.9, 0.34, 0.5), c[1], 0.3, (f, i, j) -> over(j, 6) < 2 ? c[0] : -1);
            cover(tube(p, LOWER[i(s)], 4.3, 5.2, 0.5, 0.45), c[1], 0, rib(c[1]));
            for (int k = 0; k < 3; k++) on(p, LOWER[i(s)], s, -0.8 + (k & 1) * 0.5, 5.6 + k, -2.65, 1.5, 0.3, 0.3).fill(c[2]).turn(0, 0, k % 2 == 0 ? 22 : -22).small();
        }
        int[] k = {c[1], c[2]};
        print(chest(p), FRONT, 2, 4, k, "1.....1", ".1.2.1.", "..222..", ".1.2.1.", "1.....1");
        p.box(Limb.CHEST, -0.5, 4, -2.62, 1, 1, 0.35).fill(mul(c[2], 1.1f)).small();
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
            on(p, UPPER[i(s)], s, -0.6, 1.2, -2.6, 2.9, 0.7, 5.2).cloth(c[2], 0);
        }
    }

    private static void shortJumper(Paint p, int[] c) {
        untuck(p);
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
            int z = over(i / 2, 4), y = 6 + (z == 3 ? 1 : z) * 2;
            b.px(f, i, y, c[1]).px(f, i, y + 1, c[1]).px(f, i, y + 2, c[2]).px(f, i, y + 3, c[2]);
        }
    }

    private static void stripeKnit(Paint p, int[] c) {
        Weave w = (f, i, j) -> over(j, 8) < 4 ? c[1] : -1;
        torso(p, c[0], w, 0.45, 0.5, 12.6, 0.3);
        for (int f : ROUND) for (int y = 0; y < 24; y++) if (y % 8 < 4) p.rect(Area.BODY, UNDER, f, 0, y, Area.BODY.across(f) - 1, y, c[1]);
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
            Box b = p.box(y > 7.6 ? Limb.HIPS : Limb.CHEST, k * 2.5 - ((j & 1) == 0 ? 1 : 0.5), y, y > 7.6 ? -2.72 : -2.66, 1.5, 1.5, 0.45).fill(lit);
            b.rect(FRONT, 0, b.ph - 1, b.pw - 1, b.ph - 1, low);
        }
        for (int s = -1; s <= 1; s += 2) for (int j = 0; j < 6; j++) {
            double y = -1.3 + j * 1.5;
            on(p, y > 3.5 ? LOWER[i(s)] : UPPER[i(s)], s, 2.1, y, (j & 1) == 0 ? -1 : -0.5, 0.55, 1.45, 1.5).fill(lit).rect(out(s), 0, 2, 2, 2, low);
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
        Weave w = (f, i, j) -> j == 8 || j == 9 || j == 12 || j == 13 ? c[1] : cord(c[0]).at(f, i, j);
        torso(p, c[0], w, 0.34, 0.4, 12.2, 0.2);
        cover(p.shell(Limb.HIPS, 0.32, 12, 12.9), c[0], 0, rib(c[0]));
        for (int s = -1; s <= 1; s += 2) {
            shortSleeve(p, s, c[0], cord(c[0]), 0.28, 0.4, 2.4, 0.3);
            cover(tube(p, UPPER[i(s)], 2.1, 3.1, 0.36, 0.36), c[1], 0, rib(c[1]));
        }
        p.box(Limb.CHEST, -0.65, 0.2, -2.62, 1.3, 3.5, 0.4).cloth(c[1], 0);
        buttons(p, 0, 1.3, 0.95, 2, -2.85, mul(c[0], 0.8f));
        collar(p, c[1], 0.36, 1.05);
    }

    private static void rugby(Paint p, int[] c) {
        Weave w = (f, i, j) -> over(j + 2, 12) < 6 ? c[1] : -1;
        torso(p, c[0], w, 0.42, 0.48, 12.7, 0.5);
        for (int y = 0; y < 24; y++) if (over(y + 2, 12) < 6) for (int f : ROUND) p.rect(Area.BODY, UNDER, f, 0, y, Area.BODY.across(f) - 1, y, c[1]);
        sleeves(p, c[0], w, 0.34, 0.45, 0.48, 7.7, 0.6);
        cuffs(p, c[2], rib(c[2]), 0.34, 7.5, 8.7);
        p.box(Limb.CHEST, -0.8, 0.1, -2.72, 1.6, 4, 0.45).cloth(c[2], 0);
        buttons(p, 0, 1.4, 1.1, 2, -2.95, mul(c[2], 0.7f));
        collar(p, c[2], 0.46, 1.15);
        // elbows patched, a number on the back
        for (int s = -1; s <= 1; s += 2) on(p, LOWER[i(s)], s, -0.7, 4, 2.15, 1.9, 1.9, 0.5).cloth(mul(c[0], 0.8f), 0).small();
        p.box(Limb.CHEST, -4, 1, 2.2, 8, 6, 0.4).cloth(c[2], 0);
        number(last(p, Limb.CHEST), BACK, 1, 1, 15, c[0]);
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
        untuck(p);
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
        torso(p, c[0], (f, i, j) -> (f == RIGHT || f == LEFT) && i > 13 && i < 18 ? c[2] : -1, 0.48, 0.5, 13, 0.3);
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
        number(chest(p), FRONT, 2, 5, c[3], c[1]);
        // the number behind is sewn on
        for (int k = 0; k < 2; k++) for (int y = 0; y < 5; y++) for (int x = 0; x < 3; x++) {
            if (DIGITS[k == 0 ? c[3] / 10 : c[3] % 10][y].charAt(x) == '1') p.box(Limb.CHEST, (k == 0 ? 2.5 : -1.5) - x, 1.7 + y, 2.3, 1, 1, 0.45).fill(c[1]).rect(BACK, 0, 0, 1, 1, c[1]);
        }
    }

    private static void butterfly(Paint p, int[] c) {
        torso(p, c[0], null, 0.42, 0.5, 12.9, 0.5);
        sleeves(p, c[0], null, 0.34, 0.46, 0.5, 8.6, 1);
        crew(p, c[1], 0.42);
        int[] k = {c[1], c[2], c[3]};
        print(chest(p), FRONT, 0, 2, k, "11.....11", "121...121", "1221.1221", "122212221", ".1122211.", ".1231321.", ".11...11.");
        for (int s = -1; s <= 1; s += 2) {
            // its wings lift off the cloth in steps
            on(p, Limb.CHEST, s, 0.5, 3, -2.6, 2, 1, 0.3).fill(c[2]);
            on(p, Limb.CHEST, s, 2.5, 2, -2.75, 1, 2, 0.45).fill(mul(c[2], 1.08f)).px(FRONT, 0, 0, c[3]).px(FRONT, 1, 1, c[3]);
            on(p, Limb.CHEST, s, 1.5, 5, -2.65, 1, 2, 0.35).fill(mix(c[2], c[3], 0.5f));
            on(p, Limb.CHEST, s, 0.15, 1.3, -2.62, 0.25, 1.3, 0.25).fill(c[1]).turn(0, 0, s * 24).small();
            // a small one to each sleeve
            print(arm(p, s), out(s), 2, 4, k, "2.2", ".1.", "2.2");
            cuff(p, s, c[1]);
        }
        p.box(Limb.CHEST, -0.3, 2.6, -2.78, 0.6, 3.5, 0.4).fill(c[1]);
        print(chest(p), BACK, 4, 4, k, "22.22", "22122", ".212.", ".2.2.");
        last(p, Limb.HIPS).band(7, c[1]);
    }

    private static void cuff(Paint p, int s, int rgb) {
        cover(tube(p, LOWER[i(s)], 7.9, 8.9, 0.56, 0.56), rgb, 0, rib(rgb));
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
        Weave fine = (f, i, j) -> over(i, 6) < 2 ? c[3] : c[2];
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
            cover(tube(p, LOWER[i(s)], 6.1, 6.9, 0.56, 0.56), c[1], 0, null);
        }
        // the collar crosses left over right, and a second, pale one under it
        Box under = p.box(Limb.CHEST, -3.1, -0.3, -2.62, 1.15, 5.4, 0.4).cloth(mix(c[1], 0xFFFFFF, 0.35f), 0);
        under.turn(0, 0, -36).about(-2.5f, -0.2f, -2.4f);
        p.box(Limb.CHEST, -3.5, -0.3, -2.68, 1.15, 5.9, 0.4).cloth(c[1], 0).turn(0, 0, -36).about(-2.9f, -0.2f, -2.4f);
        p.box(Limb.CHEST, 2.2, -0.35, -2.85, 1.25, 10.3, 0.5).cloth(c[1], 0).turn(0, 0, 39).about(2.8f, -0.2f, -2.5f);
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
        Weave w = checked ? check(c[0], mul(c[0], 0.78f), 0xC9A878, 8) : (f, i, j) -> over(i, 6) < 2 ? mul(c[0], 1.08f) : -1;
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

    // ---- jackets ----

    private static void jackets() {
        Rail.add("st_open_shirt", "Open check shirt", Slot.OUTER, 0, "street home outdoor starter", Street::openShirt, in("Blue", 0x3F639A, 0x22304F, 0xB9CBE0), in("Rust", 0xA5573A, 0x4A2C26, 0xE2BE8E), in("Grey", 0x7E8289, 0x36383F, 0xDCDCDA), in("Green", 0x56755A, 0x26362C, 0xD0D3A8));
        Rail.add("st_zip_hoodie", "Zip hoodie, worn open", Slot.OUTER, 5200, "street home sport", Street::zipHoodie, in("Charcoal", 0x45474F, 0x2C2D33, 0xE6E1D6), in("Plum", 0x67405F, 0x40263C, 0xE8D9DF), in("Sand", 0xC3AE8C, 0x8A7659, 0x4B3E31), in("Pine", 0x335347, 0x1F352D, 0xE0D7B9));
        Rail.add("st_bomber", "Embroidered bomber", Slot.OUTER, 18800, "street night winter", (p, c) -> bomber(p, c, true), in("Olive and plum blossom", 0x59603F, 0x35392A, 0xE7A9B4, 0xC7CDB8), in("Midnight and gold", 0x28304A, 0x1B2032, 0xD9A548, 0xE9E2D2), in("Wine and silver", 0x6B2736, 0x2A2026, 0xC9CCD6, 0xE7A58A), in("Black and teal", 0x27282E, 0x1B1C21, 0x4FA39A, 0xE6D3A0));
        Rail.add("st_flight", "Plain bomber", Slot.OUTER, 13800, "street outdoor winter", (p, c) -> bomber(p, c, false), in("Sage", 0x6F7A5E, 0x4A523F, 0xC8693A, 0xC9CCD2), in("Black", 0x2A2B31, 0x1D1E23, 0xB98C3F, 0xC9CCD2), in("Sand", 0xBCA67F, 0x86734F, 0x5B6C82, 0xE9E2D2));
        Rail.add("st_varsity", "Varsity jacket", Slot.OUTER, 16800, "street sport school winter", Street::varsity, in("Navy and cream", 0x2C3A5C, 0xE9E0CC, 0xB8433B), in("Green and tan", 0x2F5443, 0xC79F68, 0xEFE6D0), in("Burgundy and white", 0x762C38, 0xE9E6E0, 0xD9A84A), in("Black and grey", 0x28292F, 0x9DA0A8, 0xE5E2DB));
        Rail.add("st_denim_jacket", "Denim jacket", Slot.OUTER, 9800, "street outdoor", Street::denimJacket, in("Mid blue", 0x54749B, 0xD6A25A, 0xE9E0CF), in("Washed black", 0x4A4C53, 0x9A9CA3, 0x8C4A3C), in("Pale blue", 0x93ACC4, 0xC98F52, 0xF0EBE0), in("Ecru", 0xDCD0B6, 0xA47A4C, 0x6E7F62));
        Rail.add("st_puffer", "Short puffer", Slot.OUTER, 21800, "street winter outdoor", (p, c) -> puffer(p, c, false), in("Tomato", 0xB9402F, 0x25262B, 0xE9E5DC), in("Black", 0x2B2C33, 0x1C1D22, 0xC9CCD3), in("Ice blue", 0xA9C4D4, 0x45586B, 0xEDF1F3), in("Ochre", 0xC28A33, 0x49382A, 0xF0E6CF));
        Rail.add("st_puffer_long", "Long puffer", Slot.OUTER, 29800, "street winter night", (p, c) -> puffer(p, c, true), in("Black", 0x2B2C33, 0x1C1D22, 0xC9CCD3), in("Cocoa", 0x6B4A3A, 0x3C2A22, 0xE9DCC4), in("Stone", 0xCFC6B4, 0x86796A, 0x4B4A50));
        Rail.add("st_puffer_vest", "Puffer waistcoat", Slot.OUTER, 12800, "street winter outdoor", Street::pufferVest, in("Forest", 0x3C5D4B, 0x26352D, 0xD9A548), in("Cream", 0xE4DAC3, 0x9A8567, 0x6E4A33), in("Violet", 0x5C4E86, 0x2C2742, 0xE3B9C8));
        Rail.add("st_coach", "Coach jacket", Slot.OUTER, 9400, "street sport outdoor", Street::coach, in("Royal", 0x2F4C8F, 0xECE8DE, 0xD9533F), in("Black", 0x28292E, 0xE5DFD0, 0x6FA39A), in("Brick", 0x9E4634, 0xF0E5CF, 0x2E3B4C), in("Mint", 0x9CC2AE, 0x2D4A43, 0xF3EEE2));
        Rail.add("st_shell", "Strapped storm shell", Slot.OUTER, 32800, "street night outdoor winter", Street::stormShell, in("Black", 0x26272D, 0x3D4048, 0xC9CED6), in("Ash", 0x8C9097, 0x3A3D45, 0xD0622F), in("Dark teal", 0x274548, 0x1A2629, 0xB8C7C4), in("Khaki", 0x7C7558, 0x38362C, 0xD9B35C));
        Rail.add("st_rig", "Pocketed utility waistcoat", Slot.OUTER, 14800, "street night outdoor", Street::rig, in("Black", 0x2A2B31, 0x3F424A, 0xC9CED6), in("Olive", 0x626847, 0x3E432F, 0xC9B27A), in("Sand", 0xBBA67E, 0x7F6D4C, 0x3A3B42));
        Rail.add("st_long_coat", "Long wool coat", Slot.OUTER, 36800, "street formal night winter", (p, c) -> longCoat(p, c, 19.4), in("Camel", 0xB48A5A, 0x5E412B), in("Charcoal", 0x42444C, 0x1F2025), in("Navy", 0x2B3550, 0x171B28), in("Grey check", 0x85878C, 0x3C3E45, 0xB9745A), in("Deep red", 0x7B2B30, 0x341619));
        Rail.add("st_pea_coat", "Short wool coat", Slot.OUTER, 24800, "street formal school winter", (p, c) -> longCoat(p, c, 14.6), in("Navy", 0x2B3652, 0xC9A45A), in("Black", 0x2A2B30, 0x6D7078), in("Oat", 0xCBB995, 0x6B4A32));
        Rail.add("st_duffle", "Duffle coat", Slot.OUTER, 28800, "street home winter outdoor school", Street::duffle, in("Navy", 0x2E3A57, 0xC9A06A, 0x8E3B3B), in("Oatmeal", 0xC9B896, 0x6B4A32, 0x55604A), in("Moss", 0x5A6447, 0xC9A06A, 0xA9603A), in("Red", 0x9E3431, 0xD9B98A, 0x2A3247));
        Rail.add("st_biker", "Biker jacket", Slot.OUTER, 38000, "street night", (p, c) -> biker(p, c, true), in("Black", 0x25252A, 0xC6CAD2), in("Oxblood", 0x5D2328, 0xC6CAD2), in("Tan", 0x94623C, 0xD2B26A), in("White", 0xDEDAD2, 0x8E929B));
        Rail.add("st_rider", "Collarless leather jacket", Slot.OUTER, 31800, "street night formal", (p, c) -> biker(p, c, false), in("Black", 0x28282D, 0xB9BDC6), in("Chestnut", 0x6E4430, 0xD2B26A), in("Dark green", 0x2F4238, 0xB9BDC6));
        Rail.add("st_haori", "Patterned haori", Slot.OUTER, 19800, "street traditional night", (p, c) -> haori(p, c, 15.6), in("Indigo waves", 0x2E3D63, 0x8FA9C9, 0x5E7BA6, 0xD9533F, 0), in("Smoke waves", 0x3A3B42, 0x8D8F97, 0x5F6169, 0xC9A45A, 0), in("Rust arrows", 0x9C4A32, 0xE6CDA8, 0xE6CDA8, 0x2C3A4A, 1), in("Violet arrows", 0x54436F, 0xB7A6CF, 0xB7A6CF, 0xE0C07A, 1), in("Flowers on black", 0x27262C, 0xD98C9B, 0xE9DFCF, 0xA9333A, 2), in("Flowers on sage", 0x8CA287, 0xF1E6DC, 0xE0A0A0, 0x4C5E4A, 2));
        Rail.add("st_haori_plain", "Plain haori", Slot.OUTER, 12800, "street traditional home", (p, c) -> haori(p, c, 14), in("Dark blue", 0x2F3A52, 0x1E2636, 0, 0xB9AE98, 3), in("Ink", 0x2D2D33, 0x1E1E23, 0, 0x8E3B3B, 3), in("Chalk", 0xDAD3C4, 0x8D8778, 0, 0x5A6B7A, 3), in("Moss", 0x66704F, 0x434B34, 0, 0xD9B98A, 3));
        Rail.add("st_haori_long", "Long flowered haori", Slot.OUTER, 26800, "street traditional night winter", (p, c) -> haori(p, c, 19), in("Crimson", 0x8C2F35, 0xEBD9C2, 0xE7A65A, 0x2A2428, 2), in("Night green", 0x24423B, 0xDDE6CF, 0xE0A0A0, 0xC9A45A, 2), in("Pearl", 0xDDD6CC, 0xA95A6B, 0x6E86A6, 0x54436F, 2));
        Rail.add("st_work_coat", "Mended work coat", Slot.OUTER, 15800, "street traditional outdoor work", Street::workCoat, in("Indigo", 0x35476C, 0xD9DCE0, 0x8AA0BF), in("Persimmon", 0xB05B34, 0xEED9B8, 0x6E3526), in("Ink", 0x2C2E36, 0xA9ADB6, 0x7D3B3B));
        Rail.add("st_flower_shirt", "Open flower shirt", Slot.OUTER, 6800, "street summer outdoor", Street::flowerShirt, in("Green garden", 0x3F7A5B, 0xF0E3C6, 0xE8A04C, 0x234A3A), in("Night garden", 0x262A3A, 0xE58C8A, 0xF2CF7A, 0x4E7A6B), in("Coral", 0xD9755E, 0xF6EBDD, 0xEBB04C, 0x7A3A3C), in("Sky", 0x8DB6CC, 0xF7F3EA, 0xE9B44C, 0x3E6B7D));
        Rail.add("st_track_top", "Zip track top", Slot.OUTER, 8800, "street sport", Street::trackTop, in("Green", 0x2D6149, 0xEFEAE0, 0xE0B04A), in("Red", 0xA9332F, 0xEFEAE0, 0x27304A), in("Black", 0x28292F, 0xC7B58E, 0x7E3B3E), in("Lilac", 0xA797C9, 0xF3EFF6, 0x47396B), in("Brown", 0x6A4836, 0xE3A95C, 0xEFE3CB));
        Rail.add("st_patch_cardigan", "Patchwork cardigan", Slot.OUTER, 13800, "street home winter", (p, c) -> cardigan(p, c, true), in("Violet", 0x8A74AE, 0xD9C7E6, 0x4E5F8C, 0xE3A5B5, 0x3E3358), in("Autumn", 0xB0683A, 0xE2C48A, 0x5F6B46, 0x7C3434, 0x4A3226), in("Sea", 0x5A8A94, 0xDCE5DC, 0x35516B, 0xE0A376, 0x243847));
        Rail.add("st_cardigan", "Big cardigan", Slot.OUTER, 7800, "street home school winter", (p, c) -> cardigan(p, c, false), in("Violet", 0x8E79B5, 0xEDE6F2, 0x7B66A3, 0x7B66A3, 0x6A5792), in("Beige", 0xC7B08C, 0x6B4E38, 0xB59D78, 0xB59D78, 0xA88F69), in("Navy", 0x33415F, 0xD9C9A6, 0x2A3650, 0x2A3650, 0x243047), in("Sage", 0x93A58A, 0xF0EADB, 0x7F9177, 0x7F9177, 0x6F8168));
        Rail.add("st_windbreaker", "Colour-block windbreaker", Slot.OUTER, 11800, "street sport outdoor", Street::windbreaker, in("Teal, violet, sun", 0x2F8A86, 0x5C4A92, 0xE2A93C, 0xEDEAE2), in("Navy, red, white", 0x2B3A62, 0xB93B36, 0xE9E6DE, 0xE9E6DE), in("Black, sand, orange", 0x2A2B31, 0xC4B08A, 0xD9662F, 0x8D9098), in("Pink, mint, grey", 0xD98FA5, 0x8CC2AE, 0x6B7080, 0xF3EFEA));
        Rail.add("st_poncho", "Poncho hoodie", Slot.OUTER, 16800, "street outdoor winter", Street::poncho, in("Desert", 0xC9AE86, 0x8F3B2E, 0x2F4F58, 0xEADFC8), in("Dusk", 0x3C4263, 0xD98A5A, 0x8E5A7A, 0xE6DCC8), in("Forest", 0x4C6250, 0xD9C188, 0x26352F, 0xA9573A));
        Rail.add("st_fleece", "Deep-pile fleece", Slot.OUTER, 12800, "street home winter outdoor", Street::fleece, in("Cream and brown", 0xE6DAC0, 0x7A5138, 0x3F5A55), in("Rust and navy", 0xB0623C, 0x2B3853, 0xE6D6B4), in("Grey and lime", 0x9A9C9E, 0x3A3C42, 0xA9B54A));
    }

    private static void openShirt(Paint p, int[] c) {
        Weave w = check(c[0], c[1], c[2], 8);
        int plain = mul(c[0], 0.85f);
        open(p, c[0], w, 0.66, 1.2, 2, 0.9, 12.9, 0);
        arms(p, c[0], w, 0.56, 0.62, 0.62, 5.6, 0);
        for (int s = -1; s <= 1; s += 2) {
            // sleeves rolled twice, the paler inside showing
            for (int k = 0; k < 2; k++) cover(tube(p, LOWER[i(s)], 5.1 + k * 0.7, 6 + k * 0.7, 0.8 - k * 0.04, 0.76), mix(c[0], c[2], 0.35f), 0, null);
            pocket(p, Limb.CHEST, s, 2.05, 2.6, 0.72, 2, 2.1, c[0], c[2]);
            cover(on(p, Limb.HIPS, s, 0, 12.7, 2.4, 4, 1.2, 0.45), c[0], 0, w).taper(0.85f, 1);
            on(p, Limb.CHEST, s, 1.15, -0.25, -3.35, 2.5, 1.6, 0.6).cloth(plain, 0).turn(-6, s * 8, s * 24).taper(0.7f, 1);
            on(p, Limb.CHEST, s, 2.8, -0.45, -2.7, 1.6, 0.6, 5.2).cloth(plain, 0);
            for (int k = 0; k < 4; k++) on(p, k > 2 ? Limb.HIPS : Limb.CHEST, s, 1.45 + k * 0.14, 2 + k * 2.3, -3.3, 0.5, 0.5, 0.3).fill(c[2]).small();
        }
        p.box(Limb.CHEST, -3.5, -0.4, 2.2, 7, 1.5, 0.6).cloth(plain, 0);
    }

    /** Half an open zip, down the edge of one front (out: the jacket's), slanting with it. */
    private static void openZip(Paint p, int s, double top, double low, double out, double hem, int metal) {
        for (int k = 0; k < 2; k++) {
            double y0 = k == 0 ? 0.6 : 7.95, y1 = k == 0 ? 8.05 : hem, mid = (top + low) / 2;
            Box z = on(p, k == 0 ? Limb.CHEST : Limb.HIPS, s, top, y0, -2.25 - out - k * 0.05, 0.5, y1 - y0, 0.4).fill(mul(metal, 0.6f));
            for (int j = 0; j < z.ph; j += 2) z.px(FRONT, 0, j, metal);
            float[][] c = z.corners();
            for (int n = 0; n < 8; n++) c[n][0] += s * (((n & 2) == 0 ? k == 0 ? top : mid : k == 0 ? mid : low) - top);
            z.free = c;
            z.small();
        }
    }

    private static void zipHoodie(Paint p, int[] c) {
        open(p, c[0], null, 0.72, 0.9, 1.7, 0.85, 12.1, 0.6);
        hem(p, c[0], rib(c[0]), 0.66, 1.75, 11.9, 13.1);
        arms(p, c[0], null, 0.58, 0.74, 0.76, 7.7, 0.7);
        cuffs(p, c[0], rib(c[0]), 0.55, 7.5, 8.8);
        hood(p, c[0], c[1], null, 0.74, true, c[2]);
        for (int s = -1; s <= 1; s += 2) {
            openZip(p, s, 0.9, 1.7, 0.72, 13, 0xC9CCD2);
            on(p, Limb.HIPS, s, 2.3, 8.6, -3.25, 2.4, 3, 0.5).cloth(mul(c[0], 1.06f), 0);
            on(p, Limb.HIPS, s, 2.2, 8.4, -3.35, 0.5, 2.1, 0.45).cloth(c[1], 0).turn(0, 0, s * -18).small();
        }
        p.box(Limb.CHEST, 2.5, 3, -3.15, 1.5, 1, 0.3).fill(c[2]).small();
    }

    /** A blossom, sewn on: a square of petals round a heart, each petal its own piece. */
    private static void blossom(Paint p, Limb l, double x, double y, double z, double size, int petal, int heart) {
        double back = z > 0 ? 0 : -0.3;
        for (int k = 0; k < 4; k++) {
            double dx = k == 0 ? -1.5 : k == 1 ? 0.5 : -0.5, dy = k == 2 ? -1.5 : k == 3 ? 0.5 : -0.5;
            p.box(l, x + dx * size, y + dy * size, z + back, size, size, 0.3).fill(k % 2 == 0 ? petal : mul(petal, 0.9f));
        }
        p.box(l, x - size * 0.5, y - size * 0.5, z + back - 0.12, size, size, 0.54).fill(heart);
    }

    private static void bomber(Paint p, int[] c, boolean sewn) {
        open(p, c[0], null, 0.95, 1, 1.5, 1.1, 11.5, 0.7);
        hem(p, c[1], rib(c[1]), 0.78, 1.4, 11.3, 12.9);
        arms(p, c[0], null, 0.74, 1, 1, 7.4, 0.9);
        cuffs(p, c[1], rib(c[1]), 0.6, 7.2, 8.8);
        stand(p, c[1], rib(c[1]), 0.95, 1, 1);
        for (int s = -1; s <= 1; s += 2) {
            openZip(p, s, 1, 1.5, 0.95, 12.8, 0xC9B27A);
            on(p, Limb.HIPS, s, 2.4, 8.8, -3.55, 0.6, 2.3, 0.5).cloth(c[1], 0).turn(0, 0, s * -24);
        }
        // the pocket on the sleeve, its zip
        on(p, Limb.ARM_L, 1, 2.75, 0.2, -1, 0.5, 3, 2).cloth(mul(c[0], 1.08f), 0);
        on(p, Limb.ARM_L, 1, 3.1, 0.7, -0.5, 0.3, 0.5, 1).fill(0xC9B27A).small();
        if (!sewn) {
            // the lining, turned out along both fronts, and seams that shape the back
            for (int s = -1; s <= 1; s += 2) {
                on(p, Limb.CHEST, s, 1.5, 0.9, -3.3, 0.8, 7.1, 0.4).cloth(c[2], 0);
                on(p, Limb.HIPS, s, 1.7, 8, -3.35, 0.8, 3.4, 0.4).cloth(c[2], 0);
                on(p, Limb.CHEST, s, 2.5, 1.4, 2.75, 0.5, 6.7, 0.4).cloth(mul(c[0], 0.86f), 0);
            }
            p.box(Limb.CHEST, -4.9, 1.2, 2.75, 9.8, 0.5, 0.4).cloth(mul(c[0], 0.86f), 0);
            on(p, Limb.ARM_L, 1, 3, 3.3, -0.5, 0.3, 1.6, 0.5).fill(c[2]).hang(0.5f).small();
            return;
        }
        int vine = mul(c[3], 0.8f);
        // a branch up each front, in steps
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 4; k++) on(p, Limb.CHEST, s, 2 + k * 0.5, 6 - k * 1.5, -3.25, 0.5, 2, 0.3).fill(vine).small();
        blossom(p, Limb.CHEST, 3.5, 3.5, -3.1, 1, c[2], c[3]);
        blossom(p, Limb.CHEST, 2.5, 6.4, -3.1, 0.75, mul(c[2], 0.9f), c[3]);
        blossom(p, Limb.CHEST, -3.5, 5, -3.1, 1, c[2], c[3]);
        // across the back: a square moon with its corners off, a bough over it, blossoms, falling petals
        Box back = p.box(Limb.CHEST, -4, 1, 2.72, 8, 7, 0.4).cloth(c[0], 0);
        print(back, BACK, 0, 0, new int[] {c[1], c[2], c[3]}, "..3333..", "13333332", "11333333", ".1113333", "33311133", ".3333111", "2.3333.1");
        blossom(p, Limb.CHEST, 2, 3, 3.1, 1, c[2], c[1]);
        blossom(p, Limb.CHEST, -1.5, 5, 3.1, 1, c[2], c[1]);
    }

    private static void varsity(Paint p, int[] c) {
        Weave band = (f, i, j) -> over(j, 6) == 1 || over(j, 6) == 2 ? c[1] : rib(c[0]).at(f, i, j);
        open(p, c[0], null, 0.9, 0.95, 1.4, 1, 11.7, 0.4);
        hem(p, c[0], band, 0.84, 1.3, 11.5, 13);
        arms(p, c[1], null, 0.7, 0.9, 0.9, 7.4, 0.7);
        cuffs(p, c[0], band, 0.66, 7.2, 8.8);
        stand(p, c[0], band, 0.9, 0.9, 0.95);
        for (int s = -1; s <= 1; s += 2) {
            for (int k = 0; k < 4; k++) on(p, k > 2 ? Limb.HIPS : Limb.CHEST, s, 1.25, 1.6 + k * 2.6, -3.3, 0.7, 0.7, 0.35).fill(c[1]).small();
            on(p, Limb.HIPS, s, 2.3, 8.6, -3.5, 0.75, 2.5, 0.5).cloth(c[1], 0).turn(0, 0, s * -18);
            // the seam where the leather sleeve's let in
            on(p, UPPER[i(s)], s, -0.9, -2.5, -2.75, 0.5, 4.5, 5.5).cloth(mul(c[1], 0.85f), 0);
        }
        // a letter in felt on the chest, edged
        p.box(Limb.CHEST, 1.7, 2.3, -3.15, 3, 4, 0.3).fill(c[2]);
        p.box(Limb.CHEST, 1.95, 2.55, -3.3, 1, 3.5, 0.35).fill(c[1]);
        for (int k = 0; k < 2; k++) p.box(Limb.CHEST, 2.9, 2.55 + k * 2.5, -3.3, 1.55, 1, 0.35).fill(c[1]);
        // a badge on a sleeve, a star over a bar behind
        on(p, Limb.ARM_R, -1, 2.75, 0, -1, 0.4, 2, 2).fill(c[2]).rect(RIGHT, 1, 1, 2, 2, c[0]).small();
        Box b = p.box(Limb.CHEST, -3.5, 1.1, 2.65, 7, 7, 0.4).cloth(c[0], 0);
        print(b, BACK, 0, 0, new int[] {c[1], c[2]}, "...1...", "..121..", "1122211", ".12221.", ".11.11.", ".......", "2222222");
    }

    private static void denimJacket(Paint p, int[] c) {
        Weave w = denim(c[0]);
        int seam = c[1], metal = 0xC8A66A;
        open(p, c[0], w, 0.72, 0.9, 1.3, 0.72, 11.4, 0.3);
        hem(p, c[0], w, 0.84, 1.15, 11.2, 12.3);
        arms(p, c[0], w, 0.6, 0.72, 0.68, 7.6, 0.5);
        for (Limb l : LOWER) {
            cover(tube(p, l, 7.3, 8.7, 0.82, 0.8), c[0], 0, w).band(0, seam);
            on(p, l, l == Limb.FOREARM_R ? -1 : 1, 0.9, 7.8, -3.05, 0.5, 0.5, 0.3).fill(metal).small();
        }
        for (int s = -1; s <= 1; s += 2) {
            // the yoke, a seam that runs in to the waist, pockets with their flaps, the button strip
            on(p, Limb.CHEST, s, 1.2, 1.9, -3.02, 3.5, 0.4, 0.35).fill(seam).small();
            on(p, Limb.CHEST, s, 2.7, 3.8, -3, 0.4, 4.3, 0.3).fill(seam).small();
            cover(on(p, Limb.CHEST, s, 1.95, 2.3, -3.15, 2, 1.5, 0.45), mul(c[0], 1.1f), 0, null).band(0, seam);
            on(p, Limb.CHEST, s, 2.7, 2.9, -3.3, 0.5, 0.5, 0.3).fill(metal).small();
            on(p, Limb.CHEST, s, 0.95, 1, -3.1, 0.85, 7.1, 0.4).cloth(mul(c[0], 1.12f), 0).turn(0, 0, s * -1.5f);
            on(p, Limb.HIPS, s, 1.15, 7.9, -3.15, 0.85, 4.4, 0.4).cloth(mul(c[0], 1.12f), 0).turn(0, 0, s * -1.5f);
            for (int k = 0; k < 4; k++) on(p, k > 2 ? Limb.HIPS : Limb.CHEST, s, 1.15 + k * 0.08, 2 + k * 2.3, -3.25, 0.5, 0.5, 0.3).fill(metal).small();
            on(p, Limb.HIPS, s, 2.6, 8.8, -3.1, 0.5, 2, 0.4).cloth(mul(c[0], 0.75f), 0).turn(0, 0, s * -16).small();
            // the collar turned up, its pale lining out
            on(p, Limb.CHEST, s, 1, -0.3, -3.4, 2.8, 1.75, 0.65).cloth(c[2], 0).turn(-8, s * 8, s * 22).taper(0.7f, 1);
            on(p, Limb.CHEST, s, 3.1, -1, -2.9, 1.55, 1.35, 5.6).cloth(c[2], 0);
            on(p, Limb.CHEST, s, 2.3, 2.3, 2.6, 0.4, 5.8, 0.3).fill(seam).small();
        }
        p.box(Limb.CHEST, -4.2, -1.1, 2.3, 8.4, 2.4, 0.75).cloth(c[2], 0);
        p.box(Limb.CHEST, -4.5, 1.9, 2.6, 9, 0.4, 0.35).fill(seam).small();
        // a patch on an elbow and two pins
        on(p, Limb.FOREARM_L, 1, -0.6, 4, 2.55, 2, 2, 0.4).fill(c[2]).small();
        p.box(Limb.CHEST, -4.2, 0.8, -3.1, 1, 1, 0.3).fill(0xC8553D).small();
        p.box(Limb.CHEST, -3, 0.8, -3.1, 0.5, 1, 0.3).fill(0xE3B54A).small();
    }

    /** One quilted tube: lit along the top, dark along the seam it's sewn to. */
    private static Box puff(Box b, int rgb) {
        b.fill(rgb).band(0, mul(rgb, 1.14f));
        if (b.ph > 3) b.band(b.ph - 1, mul(rgb, 0.74f));
        return b;
    }

    /** Quilted tubes round the body, one under the other, each fatter in the middle. */
    private static void quilt(Paint p, int rgb, double out, double gap, int rows, double y0, double high) {
        for (int k = 0; k < rows; k++) {
            double y = y0 + k * high;
            Limb l = y + high / 2 < 8 ? Limb.CHEST : Limb.HIPS;
            parted(puff(p.box(l, -4 - out, y, -1.9 - out, 8 + 2 * out, high - 0.12, 3.95 + 2 * out), rgb).open(FRONT), gap + k * 0.06);
            puff(p.box(l, -3.6 - out, y + 0.5, 1.85 + out, 7.2 + out * 2, high - 1, 0.5), rgb);
            for (int s = -1; s <= 1; s += 2) {
                puff(on(p, l, s, gap + k * 0.06, y, -2.45 - out, 4.05 + out - gap - k * 0.06, high - 0.12, 1), rgb);
                on(p, l, s, gap + 0.4, y + 0.5, -2.7 - out, 3.3 + out - gap, high - 1, 0.5).fill(mul(rgb, 1.07f));
            }
        }
    }

    private static void downBody(Paint p, int[] c) {
        open(p, c[0], null, 0.75, 1, 1.3, 0.75, 12.3, 0);
        quilt(p, c[0], 1.1, 0.95, 4, 0, 2.95);
        hem(p, c[1], null, 0.95, 1.2, 11.7, 12.7);
        // a fat collar that stands open, its zip on both sides
        for (int s = -1; s <= 1; s += 2) {
            puff(on(p, Limb.CHEST, s, 3.4, -1.5, -3.4, 1.7, 2, 6.6), c[0]);
            puff(on(p, Limb.CHEST, s, 1.1, -0.35, -3.9, 3.1, 1.5, 1.2), c[0]).turn(0, 0, s * -9);
            on(p, Limb.CHEST, s, 0.75, 0.6, -3.63, 0.5, 7.5, 0.68).fill(c[1]).small();
            on(p, Limb.HIPS, s, 0.9, 8, -3.63, 0.5, 4.5, 0.68).fill(c[1]).small();
            on(p, Limb.HIPS, s, 2.5, 8.9, -3.95, 0.6, 2.4, 0.5).cloth(c[1], 0).turn(0, 0, s * -18);
        }
        puff(p.box(Limb.CHEST, -4.4, -1.5, 2.5, 8.8, 2, 1.3), c[0]);
        p.box(Limb.CHEST, 2, 3.4, -3.95, 1.5, 1, 0.3).fill(c[2]).rect(FRONT, 1, 1, 1, 1, c[1]).small();
    }

    private static void puffer(Paint p, int[] c, boolean tall) {
        downBody(p, c);
        for (int s = -1; s <= 1; s += 2) {
            p.wrap(ARMS[i(s)], OVER, 0, 19, c[0]);
            for (int k = 0; k < 4; k++) {
                double y = -2.5 + k * 2.65;
                Limb l = y > 2.7 ? LOWER[i(s)] : UPPER[i(s)];
                puff(tube(p, l, y, y + 2.6, 0.95, 1.05), c[0]);
                on(p, l, s, 2.7, y + 0.5, -1.9, 0.7, 1.6, 3.8).fill(mul(c[0], 1.07f));
            }
            cover(tube(p, LOWER[i(s)], 7.9, 8.9, 0.75, 0.65), c[1], 0, rib(c[1]));
        }
        if (!tall) return;
        // two rows more, which swing with the legs
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 2; k++) {
            double y = 11.6 + k * 2.7;
            puff(on(p, Limb.SKIRT_FRONT, s, 1.2, y, -3.2, 3.9, 2.6, 0.9), c[0]).turn(-5, 0, 0).about(0, 11, -3);
            puff(on(p, Limb.SKIRT_BACK, s, 0.04, y, 2.3, 5.05, 2.6, 0.9), c[0]).turn(5, 0, 0).about(0, 11, 3);
            puff(on(p, Limb.SKIRT_SIDE, s, 4.3, y, -2.9, 0.9, 2.6, 5.8), c[0]).turn(0, 0, s * -5).about(s * 4.5f, 11, 0);
        }
        hood(p, c[0], c[1], null, 1.2, true, c[2]);
    }

    private static void pufferVest(Paint p, int[] c) {
        downBody(p, c);
        // the bound edge of the armhole, standing over the shoulder
        for (int s = -1; s <= 1; s += 2) {
            puff(on(p, Limb.CHEST, s, 3.7, -0.5, -3, 1.55, 1, 6), c[0]);
            on(p, Limb.CHEST, s, 4.9, -0.2, -3, 0.5, 5, 0.7).cloth(c[1], 0);
            on(p, Limb.CHEST, s, 4.9, -0.2, 2.4, 0.5, 5, 0.7).cloth(c[1], 0);
        }
    }

    private static void coach(Paint p, int[] c) {
        open(p, c[0], null, 0.76, 0.8, 1.5, 0.95, 13, 0.6);
        arms(p, c[0], null, 0.62, 0.8, 0.82, 7.9, 0.8);
        cuffs(p, c[0], rib(c[0]), 0.7, 7.8, 8.7);
        int lit = mul(c[0], 1.1f);
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, 0.95, -0.25, -3.4, 2.7, 1.6, 0.6).cloth(lit, 0).turn(-6, s * 7, s * 22).taper(0.72f, 1);
            on(p, Limb.CHEST, s, 2.8, -0.5, -2.8, 1.7, 0.7, 5.5).cloth(lit, 0);
            for (int k = 0; k < 5; k++) on(p, k > 2 ? Limb.HIPS : Limb.CHEST, s, 1.15 + k * 0.13, 1.7 + k * 2.4, -3.1 - (k > 2 ? 0.12 : 0), 0.55, 0.55, 0.35).fill(c[1]).small();
            on(p, Limb.HIPS, s, 2.5, 9, -3.25, 0.6, 2.6, 0.5).cloth(mul(c[0], 0.75f), 0).turn(0, 0, s * -16);
            on(p, UPPER[i(s)], s, 2.45, -1.9, -0.5, 0.45, 5.9, 1).cloth(c[1], 0);
            on(p, LOWER[i(s)], s, 2.6, 4, -0.5, 0.45, 3.9, 1).cloth(c[1], 0);
            on(p, Limb.HIPS, s, 1.7, 12.9, -2.95, 0.3, 1.4, 0.3).fill(c[1]).hang(0.5f).small();
        }
        p.box(Limb.CHEST, -3.5, -0.45, 2.3, 7, 1.6, 0.65).cloth(lit, 0);
        p.box(Limb.CHEST, 2.1, 3, -3.1, 1.5, 1.5, 0.35).fill(c[1]).rect(FRONT, 1, 1, 1, 1, c[2]).small();
        // printed across the back: a sun over a stepped hill
        Box b = p.box(Limb.CHEST, -3.5, 1.3, 2.5, 7, 6, 0.4).cloth(c[0], 0);
        print(b, BACK, 0, 0, new int[] {c[1], c[2]}, "..22...", "..22...", "....11.", ".1.1111", "1111111", "1111111");
    }

    private static void stormShell(Paint p, int[] c) {
        open(p, c[0], null, 0.84, 0.75, 1.5, 1.1, 12.9, 0.5);
        arms(p, c[0], null, 0.66, 0.86, 0.74, 8, 0.6);
        int strap = mul(c[1], 0.7f), lit = mul(c[0], 1.2f);
        // a hood down, and a tall collar standing open
        hood(p, c[0], mul(c[1], 0.8f), null, 0.84, false, 0);
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, 0.8, -0.3, -3.75, 2.9, 2.3, 0.8).cloth(mul(c[0], 1.1f), 0).turn(-4, s * 6, s * 8).band(3, c[1]);
            // the shoulders in the darker cloth, a taped seam under them
            on(p, UPPER[i(s)], s, -0.95, -2.65, -2.8, 3.8, 2.7, 5.6).cloth(c[1], 0).band(4, lit);
            on(p, Limb.CHEST, s, 1.6, 2.2, -3.15, 3.2, 0.5, 0.4).fill(c[2]).small();
            on(p, LOWER[i(s)], s, 2.55, 4.4, -1, 0.5, 2.5, 2).cloth(c[1], 0);
            cover(tube(p, LOWER[i(s)], 7.3, 7.9, 0.92, 0.9), strap, 0, null);
            on(p, LOWER[i(s)], s, 2.75, 7.1, -0.5, 0.4, 1, 1).fill(c[2]).small();
            cover(tube(p, UPPER[i(s)], 2.3, 2.95, 0.95, 0.95), strap, 0, null);
            on(p, UPPER[i(s)], s, 2.1, 2.9, -2.95, 0.5, 2, 0.35).cloth(strap, 0).hang(0.4f).small();
            bigPocket(p, s, 8.8, c[0], c[1], strap, c[2]);
            // a strap down from the collar, its buckle and loose end
            on(p, Limb.CHEST, s, 2.9, 0.6, -3.25, 1, 5, 0.4).cloth(strap, 0);
            on(p, Limb.CHEST, s, 2.65, 3.6, -3.4, 1.5, 1, 0.35).fill(c[2]).rect(FRONT, 1, 1, 1, 1, strap).small();
            on(p, Limb.CHEST, s, 3.15, 5.6, -3.2, 0.5, 2, 0.3).cloth(strap, 0).hang(0.35f).small();
            on(p, Limb.CHEST, s, 1.9, 1.4, 2.65, 0.8, 6.5, 0.35).cloth(strap, 0);
            // tails behind, cut away
            cover(on(p, Limb.SKIRT_BACK, s, 0.1, 11.9, 2.45, 4.6, 2.7, 0.5), c[0], 0, null).turn(6, 0, 0).taper(0.75f, 1).band(4, c[1]);
        }
        openZip(p, -1, 0.75, 1.5, 0.84, 12.9, c[2]);
        openZip(p, 1, 0.75, 1.5, 0.84, 12.9, c[2]);
    }

    /** A deep pocket on a jacket's hip: its box, its flap, a strap over it and the buckle. */
    private static void bigPocket(Paint p, int s, double y, int rgb, int flap, int strap, int metal) {
        on(p, Limb.HIPS, s, 2, y, -3.6, 2.8, 3, 0.8).cloth(mul(rgb, 1.06f), 0);
        on(p, Limb.HIPS, s, 1.9, y - 0.1, -3.75, 3, 1.1, 0.6).cloth(flap, 0);
        on(p, Limb.HIPS, s, 2.9, y, -3.9, 1, 2.4, 0.4).cloth(strap, 0).small();
        on(p, Limb.HIPS, s, 2.9, y + 1, -4, 1, 0.5, 0.4).fill(metal).small();
    }

    /** Sleeveless, all pockets, open down the front, with webbing at the sides. */
    private static void rig(Paint p, int[] c) {
        open(p, c[0], null, 0.74, 0.9, 1.2, 0.8, 12.4, 0.3);
        int strap = mul(c[1], 0.8f);
        for (int s = -1; s <= 1; s += 2) {
            openZip(p, s, 0.9, 1.2, 0.74, 12.4, c[2]);
            bigPocket(p, s, 8.8, c[0], c[1], strap, c[2]);
            on(p, Limb.CHEST, s, 1.9, 3.4, -3.4, 2.5, 3, 0.7).cloth(mul(c[0], 1.06f), 0);
            on(p, Limb.CHEST, s, 1.8, 3.3, -3.55, 2.7, 1, 0.6).cloth(c[1], 0);
            on(p, Limb.CHEST, s, 2.9, 3.8, -3.7, 0.5, 0.5, 0.3).fill(c[2]).small();
            // padded straps over the shoulders, a ring on each
            on(p, Limb.CHEST, s, 2.1, -0.5, -3.1, 2, 0.8, 6.2).cloth(c[1], 0);
            on(p, Limb.CHEST, s, 2.1, 0.2, -3.25, 2, 2, 0.5).cloth(c[1], 0);
            on(p, Limb.CHEST, s, 2.6, 2, -3.45, 1, 1, 0.3).fill(c[2]).rect(FRONT, 0, 1, 1, 1, strap).small();
            for (int k = 0; k < 2; k++) on(p, k == 0 ? Limb.CHEST : Limb.HIPS, s, 4.6, 6 + k * 3.5, -2, 0.4, 1, 4).cloth(strap, 0);
        }
        // a big pocket and a loop behind
        p.box(Limb.CHEST, -3, 3, 2.6, 6, 4.5, 0.6).cloth(mul(c[0], 1.06f), 0);
        p.box(Limb.CHEST, -3.2, 2.9, 2.8, 6.4, 1.5, 0.55).cloth(c[1], 0);
        p.box(Limb.CHEST, -0.5, 1, 2.7, 1, 1.5, 0.4).cloth(strap, 0).small();
    }

    private static void longCoat(Paint p, int[] c, double to) {
        Weave w = c.length > 2 ? check(c[0], mul(c[0], 0.84f), c[2], 16) : null;
        open(p, c[0], w, 0.84, 0.95, 1.1, 0.9, 11.6, 0.4);
        arms(p, c[0], w, 0.66, 0.78, 0.8, 8.7, 0.5);
        tails(p, c[0], w, 0.92, 0.95, to, to > 16 ? 5 : 7, 0.5, -1);
        lapels(p, c.length > 2 ? mul(c[0], 0.85f) : mul(c[0], 1.06f), 0.9, to > 16 ? 6 : 4.2, 0.85);
        for (int s = -1; s <= 1; s += 2) {
            cover(tube(p, LOWER[i(s)], 7.2, 7.8, 0.94, 0.94), mul(c[0], 0.86f), 0, null);
            on(p, LOWER[i(s)], s, 2.85, 7, -0.5, 0.35, 1, 1).fill(c[1]).small();
            on(p, Limb.HIPS, s, 2, 9.6, -3.3, 2.7, 1.05, 0.5).cloth(mul(c[0], 0.88f), 0);
            for (int k = 0; k < (to > 16 ? 3 : 4); k++) {
                double y = (to > 16 ? 5.9 : 4.6) + k * 1.9;
                on(p, y > 7.8 ? Limb.HIPS : Limb.CHEST, s, 1.45, y, -3.25, 0.8, 0.8, 0.4).fill(c[1]).small();
            }
            on(p, Limb.CHEST, s, 3.5, -0.3, -2.8, 1.5, 0.4, 5.6).cloth(mul(c[0], 1.05f), 0);
            on(p, Limb.HIPS, s, 2.1, 8.55, 2.95, 0.6, 0.6, 0.35).fill(c[1]).small();
        }
        on(p, Limb.CHEST, 1, 2.9, 4.3, -3.2, 1.6, 0.5, 0.4).cloth(mul(c[0], 0.8f), 0).small();
        // the half belt behind
        p.box(Limb.HIPS, -3.2, 8.3, 2.6, 6.4, 1.1, 0.5).cloth(mul(c[0], 0.9f), 0);
    }

    private static void duffle(Paint p, int[] c) {
        open(p, c[0], null, 0.88, 0.35, 0.6, 1, 11.6, 0.5);
        arms(p, c[0], null, 0.7, 0.82, 0.84, 8.5, 0.6);
        tails(p, c[0], null, 0.96, 0.5, 16, 7, 0.4, mul(c[0], 0.8f));
        hood(p, c[0], c[2], null, 0.9, false, 0);
        // a yoke over the shoulders, front and back
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, 0.5, 1, -3.15, 4.2, 1.6, 0.4).cloth(mul(c[0], 1.08f), 0);
            pocket(p, Limb.HIPS, s, 1.9, 9, 0.97, 2.7, 2.4, c[0], -1);
            on(p, LOWER[i(s)], s, 1, 7.3, -3, 1.5, 1, 0.4).cloth(mul(c[0], 0.82f), 0).small();
        }
        p.box(Limb.CHEST, -4.6, -0.1, 2.62, 9.2, 2.6, 0.4).cloth(mul(c[0], 1.08f), 0);
        // four toggles on leather loops
        for (int k = 0; k < 4; k++) {
            double y = 2.9 + k * 2.3, z = y > 7.8 ? -3.42 : -3.3;
            Limb l = y > 7.8 ? Limb.HIPS : Limb.CHEST;
            for (int s = -1; s <= 1; s += 2) on(p, l, s, 1.9, y - 0.15, z, 1, 1, 0.4).fill(mul(c[1], 0.55f)).small();
            p.box(l, -2, y + 0.1, z - 0.05, 4, 0.5, 0.3).fill(mul(c[1], 0.65f));
            p.box(l, -1, y - 0.1, z - 0.35, 2, 0.8, 0.55).fill(mul(c[1], 1.1f)).rect(FRONT, 1, 0, 1, 1, mul(c[1], 0.65f));
        }
    }

    /** collar: wide lapels, a belt and its zips; or else plain, round at the neck. */
    private static void biker(Paint p, int[] c, boolean collar) {
        int lit = mul(c[0], 1.22f), low = mul(c[0], 0.72f), m = c[1];
        open(p, c[0], null, 0.72, collar ? 0.9 : 0.5, collar ? 1.5 : 1, 0.66, 11.3, 0.5);
        hem(p, c[0], null, 0.8, collar ? 1.4 : 0.95, 11.1, 12.1);
        arms(p, c[0], null, 0.6, 0.7, 0.62, 8.4, 0.6);
        for (int s = -1; s <= 1; s += 2) {
            // the light along the leather of the sleeves, in square steps
            for (Box b : p.boxes) if ((b.limb == UPPER[i(s)] || b.limb == LOWER[i(s)]) && b.pd > 9 && b.ph > 7) b.rect(out(s), 4, 2, 5, 5, lit).rect(FRONT, 2, 2, 3, 3, lit);
            // quilted shoulders
            on(p, UPPER[i(s)], s, -0.95, -2.6, -2.7, 3.7, 2, 5.4).cloth(c[0], 0).band(1, low).band(3, low);
            Box z = on(p, Limb.HIPS, s, 2.6, 8.4, -3.05, 0.5, 2.5, 0.4).fill(m).turn(0, 0, s * -18);
            z.rect(FRONT, 0, 1, 0, 1, low).rect(FRONT, 0, 3, 0, 3, low).small();
            on(p, LOWER[i(s)], s, 0.9, 5.4, -2.85, 0.5, 3, 0.35).fill(m).small();
            on(p, Limb.CHEST, s, 2.3, 2.3, 2.6, 0.5, 5.8, 0.3).fill(low).small();
            if (!collar) {
                openZip(p, s, 0.5, 1, 0.72, 12, m);
                on(p, Limb.CHEST, s, 1.2, 0, -3.1, 3, 0.8, 0.5).cloth(lit, 0).turn(0, 0, s * -6);
                on(p, Limb.CHEST, s, 3.4, -0.35, -2.75, 1.2, 0.6, 5.4).cloth(lit, 0);
                for (int k = 0; k < 3; k++) on(p, Limb.CHEST, s, 1.5, 2.2 + k, -3, 3, 0.5, 0.35).cloth(mul(c[0], 1.1f), 0);
                continue;
            }
            // wide lapels with a snap at each point, straps on the shoulders, studs along the hem
            on(p, Limb.CHEST, s, 0.8, 0.8, -3.3, 2.9, 4.7, 0.5).cloth(mul(c[0], 1.12f), 0).taper(0.2f, 1).turn(0, s * 6, s * 8);
            on(p, Limb.CHEST, s, 1.1, -0.35, -3.45, 2.7, 1.3, 0.6).cloth(mul(c[0], 1.22f), 0).turn(0, s * 6, s * 18);
            on(p, Limb.CHEST, s, 3, 1.5, -3.5, 0.5, 0.5, 0.3).fill(m).small();
            on(p, Limb.CHEST, s, 2.9, -0.65, -2.75, 1.7, 0.85, 5.4).cloth(mul(c[0], 1.15f), 0);
            on(p, UPPER[i(s)], s, -1.1, -2.85, -0.75, 3.6, 0.4, 1.5).cloth(mul(c[0], 1.2f), 0);
            on(p, UPPER[i(s)], s, -0.7, -3, -0.25, 0.5, 0.4, 0.5).fill(m).small();
            for (int k = 0; k < 3; k++) on(p, Limb.HIPS, s, 1.8 + k * 1, 11.4, -3.05, 0.5, 0.5, 0.3).fill(m).small();
        }
        p.box(Limb.CHEST, -3.5, -0.5, 2.3, 7, collar ? 1.6 : 0.9, 0.6).cloth(mul(c[0], 1.12f), 0);
        p.box(Limb.CHEST, -4.4, 2, 2.62, 8.8, 0.5, 0.3).fill(low).small();
        if (!collar) return;
        // the pocket's zip, and the belt's ends hanging loose
        p.box(Limb.CHEST, -4.2, 5.6, -3.05, 2, 0.5, 0.35).fill(m).small();
        on(p, Limb.HIPS, -1, 1.2, 11.1, -3.25, 1, 1.5, 0.4).fill(m).rect(FRONT, 1, 1, 1, 1, low);
        on(p, Limb.HIPS, 1, 1.5, 11.3, -3.2, 1, 2.5, 0.35).cloth(mul(c[0], 1.15f), 0).hang(0.5f);
    }

    /** Wide sleeves that hang below the arm, and their edges. */
    private static void kimonoSleeves(Paint p, int rgb, Weave w, int edge, double to, double deep) {
        for (int s = -1; s <= 1; s += 2) {
            p.wrap(ARMS[i(s)], OVER, 0, 15, rgb);
            join(cover(tube(p, UPPER[i(s)], -2.4, 4.15, 0.6, 0.85, deep * 0.6), rgb, 0.5, w), false, true);
            join(cover(tube(p, LOWER[i(s)], 3.85, to, 0.86, 1.1, deep), rgb, 0.5, w), true, false);
            cover(tube(p, LOWER[i(s)], to - 0.3, to + 0.35, 1.15, 1.18, deep + 0.08), edge, 0, null);
        }
    }

    /** The long band that runs down both fronts of a haori from behind the neck. */
    private static void band(Paint p, int rgb, Weave w, double out, double gap, double to) {
        for (int s = -1; s <= 1; s += 2) {
            slant(cover(on(p, Limb.CHEST, s, gap, -0.25, -2.5 - out, 1.15, 8.35, 0.6), rgb, 0, w), s, gap + 0.5, gap, -0.5, 0);
            cover(on(p, Limb.HIPS, s, gap, 7.95, -2.56 - out, 1.15, 3.7, 0.6), rgb, 0, w);
            if (to > 12) cover(on(p, Limb.SKIRT_FRONT, s, gap, 11.1, -2.55 - out, 1.15, to - 11.1, 0.6), rgb, 0, w).turn(-6, 0, 0);
            cover(on(p, Limb.CHEST, s, gap + 0.6, -0.55, -2.4 - out, 1.3, 0.6, 5 + 2 * out), rgb, 0, w);
        }
        cover(p.box(Limb.CHEST, -2.9, -0.55, 1.8 + out, 5.8, 1.5, 0.7), rgb, 0, w);
    }

    private static void haori(Paint p, int[] c, double to) {
        Weave w = c[4] == 0 ? waves(c[1], c[2]) : c[4] == 1 ? arrows(c[1]) : c[4] == 2 ? flowers(c[1], c[2], 0xE3B54A, mul(c[0], light(c[0]) < 60 ? 1.9f : 0.74f)) : null;
        open(p, c[0], w, 0.8, 1.15, 1.35, 1, 11.6, w == null ? 0.5 : 0);
        kimonoSleeves(p, c[0], w, c[4] == 3 ? c[1] : c[3], 6.8, 1.5);
        tails(p, c[0], w, 0.9, 1.35, to, 6, w == null ? 0.5 : 0, -1);
        band(p, c[4] == 2 ? c[3] : c[4] == 3 ? c[1] : mul(c[0], 0.72f), null, 0.84, 1.2, to + 0.1);
        // the cord that ties it, its knot and tassels
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, 0.1, 5.1, -3.55, 1.6, 0.5, 0.35).fill(c[3]);
            on(p, Limb.CHEST, s, 0.1, 5.6, -3.55, 0.5, 1.7, 0.35).fill(c[3]).hang(0.5f).small();
            on(p, Limb.CHEST, s, 0.05, 7.1, -3.6, 0.9, 1.2, 0.5).fill(mul(c[3], 0.85f)).hang(0.5f).small();
        }
        p.box(Limb.CHEST, -0.5, 4.9, -3.7, 1, 1, 0.6).fill(mul(c[3], 1.12f));
        // a crest behind: four squares round one
        if (w != null) return;
        for (int k = 0; k < 4; k++) p.box(Limb.CHEST, k == 0 ? -1.5 : k == 1 ? 0.5 : -0.5, k == 2 ? 1.5 : k == 3 ? 3.5 : 2.5, 2.68, 1, 1, 0.3).fill(0xEDE6D6);
    }

    private static void workCoat(Paint p, int[] c) {
        Weave stitch = sashiko(c[1]);
        open(p, c[0], null, 0.76, 1, 1.15, 0.95, 13, 0.5);
        kimonoSleeves(p, c[0], null, c[2], 6.4, 0.95);
        band(p, c[0], stitch, 0.8, 1, 0);
        // patches of other cloths, each sewn on
        cover(p.box(Limb.CHEST, 2.2, 2.6, -3.12, 2.5, 2.5, 0.4), c[2], 0, stitch);
        cover(p.box(Limb.HIPS, -4.5, 9, -3.15, 2.5, 3, 0.4), c[0], 0, stitch);
        cover(p.box(Limb.HIPS, 2.2, 9.5, -3.2, 2.5, 2.5, 0.45), mix(c[0], c[1], 0.3f), 0, null).band(0, c[1]);
        cover(p.box(Limb.CHEST, -4.2, 4.5, -3.1, 2, 2, 0.4), mix(c[0], c[2], 0.5f), 0, null);
        cover(p.box(Limb.CHEST, -4.2, 0, 2.5, 8.4, 3.5, 0.4), c[0], 0, stitch);
        cover(p.box(Limb.HIPS, 0.6, 8.6, 2.6, 3, 3, 0.4), c[2], 0, stitch);
        cover(on(p, Limb.FOREARM_L, 1, 2.6, 3.9, -1.5, 0.5, 2, 3), c[2], 0, stitch);
        cover(on(p, Limb.ARM_R, -1, 2.4, -0.8, -1.5, 0.5, 2.5, 3), c[0], 0, stitch);
        // ties at the chest, undone
        for (int s = -1; s <= 1; s += 2) on(p, Limb.CHEST, s, 1.4, 6.2, -3.6, 0.5, s < 0 ? 3 : 2, 0.35).cloth(c[2], 0).hang(0.6f);
    }

    private static void flowerShirt(Paint p, int[] c) {
        Weave w = blooms(c[1], c[2], c[3]);
        int lit = mul(c[0], 1.1f);
        open(p, c[0], w, 0.68, 0.9, 1.9, 1.05, 12.9, 0);
        arms(p, c[0], w, 0.58, 0.95, 0.95, 3.6, 0);
        for (int s = -1; s <= 1; s += 2) {
            cover(tube(p, UPPER[i(s)], 3.1, 3.85, 1.02, 1.02), mul(c[0], 0.85f), 0, null);
            // a wide flat collar
            on(p, Limb.CHEST, s, 0.95, -0.15, -3.3, 2.7, 2.5, 0.5).cloth(lit, 0).turn(-5, s * 6, s * 26).taper(0.45f, 1);
            on(p, Limb.CHEST, s, 2.8, -0.45, -2.75, 1.6, 0.6, 5.3).cloth(lit, 0);
            for (int k = 0; k < 3; k++) on(p, k > 1 ? Limb.HIPS : Limb.CHEST, s, 1.45 + k * 0.28, 3.6 + k * 2.6, -3.15, 0.5, 0.5, 0.35).fill(c[1]).small();
        }
        p.box(Limb.CHEST, 2.2, 3, -3.1, 2, 2, 0.4).cloth(mul(c[0], 0.9f), 0).small();
        p.box(Limb.CHEST, -3.4, -0.4, 2.25, 6.8, 1.4, 0.55).cloth(lit, 0);
        // a few flowers stand off it
        blossom(p, Limb.CHEST, -3, 5, -2.9, 1, c[1], c[2]);
        blossom(p, Limb.HIPS, 3.2, 10.5, -2.95, 1, c[1], c[2]);
        blossom(p, Limb.CHEST, 2, 4.5, 2.65, 1, c[1], c[2]);
        blossom(p, Limb.HIPS, -2, 10, 2.75, 1, c[1], c[2]);
    }

    private static void trackTop(Paint p, int[] c) {
        open(p, c[0], null, 0.7, 0.55, 1.1, 0.78, 12, 0.5);
        hem(p, c[0], rib(c[0]), 0.64, 1.1, 11.8, 12.9);
        arms(p, c[0], null, 0.58, 0.7, 0.68, 7.8, 0.6);
        cuffs(p, c[0], rib(c[0]), 0.56, 7.6, 8.8);
        stand(p, c[0], null, 0.72, 0.85, 0.6);
        for (int s = -1; s <= 1; s += 2) {
            // two stripes that stand off each arm, two that step down each side of the chest
            for (int k = 0; k < 2; k++) {
                on(p, UPPER[i(s)], s, 2.4, -2.1, -1.25 + k * 1.5, 0.42, 6.2, 1).cloth(c[1 + k], 0);
                on(p, LOWER[i(s)], s, 2.5, 4, -1.25 + k * 1.5, 0.42, 3.7, 1).cloth(c[1 + k], 0);
                on(p, Limb.CHEST, s, 0.8, 4.2 + k, -3.05, 2, 1, 0.4).cloth(c[1 + k], 0);
                on(p, Limb.CHEST, s, 2.8, 3.2 + k, -3.05, 1.92, 1, 0.4).cloth(c[1 + k], 0);
                p.box(Limb.CHEST, -4.7, 3.2 + k, 2.35, 9.4, 1, 0.45).cloth(c[1 + k], 0);
            }
            openZip(p, s, 0.55, 1.1, 0.74, 12.8, 0xD5D8DD);
            on(p, Limb.HIPS, s, 2.4, 8.8, -3.05, 0.5, 2.5, 0.4).cloth(c[1], 0).turn(0, 0, s * -14).small();
            on(p, Limb.CHEST, s, 3.3, -0.55, -3.1, 1.25, 0.3, 6.2).fill(c[1]).small();
        }
    }

    private static void cardigan(Paint p, int[] c, boolean patched) {
        Weave squares = (f, i, j) -> {
            int x = Math.floorDiv(Math.floorDiv(i, 2) + f, 4), y = Math.floorDiv(Math.floorDiv(j, 2) + 1, 4), a = over(Math.floorDiv(i, 2) + f, 4), b = over(Math.floorDiv(j, 2) + 1, 4), k = over(x * 3 + y * 5 + f, 4), rgb = c[k];
            if (k == 1) return (a + b & 1) == 0 ? mul(rgb, 0.88f) : rgb;
            if (k == 2) return b == 1 ? c[1] : rgb;
            return k == 3 && a > 0 && a < 3 && b > 0 && b < 3 ? c[1] : rgb;
        };
        Weave w = patched ? squares : knit(c[0]);
        open(p, c[0], w, 0.78, 1, 1.5, 1, 12.8, 0);
        hem(p, c[4], rib(c[4]), 0.95, 1.4, 12.5, 13.7);
        arms(p, c[0], w, 0.64, 0.86, 0.9, 7.8, 0);
        cuffs(p, c[4], rib(c[4]), 0.72, 7.6, 9);
        for (int s = -1; s <= 1; s += 2) {
            slant(cover(on(p, Limb.CHEST, s, 0.85, -0.2, -3.2, 1.1, 8.3, 0.5), c[4], 0, null), s, 1.5, 1.05, 0, 0);
            slant(cover(on(p, Limb.HIPS, s, 1.05, 8, -3.25, 1.1, 5.6, 0.5), c[4], 0, null), s, 1.05, 1.3, 0.2, 0.15);
            for (int k = 0; k < 4 && s > 0; k++) on(p, k > 1 ? Limb.HIPS : Limb.CHEST, s, 1.25, 3.4 + k * 2.5, -3.5, 1, 1, 0.4).fill(c[1]).small();
            cover(on(p, Limb.HIPS, s, 2.3, 9, -3.35, 2.5, 2.7, 0.55), c[s < 0 ? 2 : 3], 0, null).rect(FRONT, 0, 0, 4, 1, c[4]);
            cover(on(p, Limb.CHEST, s, 1.6, -0.4, -2.9, 2.2, 0.6, 5.6), c[4], 0, null);
        }
        cover(p.box(Limb.CHEST, -3.2, -0.45, 2.4, 6.4, 1.2, 0.6), c[4], 0, null);
        if (!patched) return;
        cover(p.box(Limb.CHEST, -4, 2.2, -3.12, 1.5, 1.5, 0.35), c[3], 0, null).small();
        blossom(p, Limb.CHEST, 3.3, 3.9, -2.95, 0.9, c[1], c[3]);
    }

    private static void windbreaker(Paint p, int[] c) {
        // one colour over the shoulders, a stripe that steps down to the sides, another below
        Weave w = (f, i, j) -> {
            int across = Math.floorDiv(i, 2), y = Math.floorDiv(j, 2) - (f == FRONT || f == BACK ? 3 - Math.min(3, Math.abs(2 * across - 15) / 4) : 0);
            return y < 2 ? c[1] : y < 4 ? c[2] : y < 5 ? c[3] : -1;
        };
        open(p, c[0], w, 0.9, 0.6, 1.2, 1.15, 12.2, 0.6);
        hem(p, c[1], null, 0.95, 1.1, 12, 12.9);
        for (int s = -1; s <= 1; s += 2) {
            p.wrap(ARMS[i(s)], OVER, 0, 19, c[1]);
            join(cover(tube(p, UPPER[i(s)], -2.5, 4.15, 0.72, 1.05), c[1], 0.6, (f, i, j) -> j < 4 ? -1 : j < 8 ? c[2] : j < 10 ? c[3] : c[0]), false, true);
            join(cover(tube(p, LOWER[i(s)], 3.85, 7.6, 1.08, 0.95), c[0], 0.7, null), true, false);
            cover(tube(p, LOWER[i(s)], 7.4, 8.6, 0.72, 0.7), c[1], 0, rib(c[1]));
            on(p, Limb.HIPS, s, 2.3, 8.9, -3.45, 2.5, 2.3, 0.5).cloth(mul(c[0], 1.07f), 0);
            on(p, Limb.HIPS, s, 2.2, 8.8, -3.6, 2.7, 1, 0.5).cloth(c[2], 0).small();
            openZip(p, s, 0.6, 1.2, 0.95, 12.8, c[3]);
            on(p, Limb.HIPS, s, 1.3, 12.7, -3.1, 0.3, 1.7, 0.3).fill(c[3]).hang(0.5f).small();
            on(p, Limb.HIPS, s, 1.2, 14.1, -3.15, 0.5, 0.6, 0.4).fill(c[2]).hang(0.5f).small();
        }
        stand(p, c[1], null, 0.95, 1.5, 0.7);
        // the vent behind, standing off
        p.box(Limb.CHEST, -4.6, 5, 2.75, 9.2, 0.8, 0.5).cloth(mul(c[0], 0.85f), 0);
    }

    private static void poncho(Paint p, int[] c) {
        Weave w = (f, i, j) -> {
            int y = Math.floorDiv(j, 2) - 4, z = over(Math.floorDiv(i, 2), 4), v = z == 0 ? 0 : z == 2 ? 2 : 1;
            if (y == 0 || y == 5) return c[1];
            if (y > 0 && y < 5) return y == 1 + v || y == 2 + v && v < 2 ? c[3] : y > 2 + v ? c[2] : -1;
            return y == -2 ? c[2] : -1;
        };
        int under = mul(c[0], 0.82f);
        p.wrap(Area.BODY, OVER, 0, 23, c[0]);
        join(cover(p.shell(Limb.CHEST, 0.95, -0.2, 8.1), c[0], 0, w), false, true);
        join(cover(p.shell(Limb.HIPS, 1, 7.9, 12.6), c[0], 0, w), true, false).taper(1.07f, 1.14f);
        // a hoodie's sleeves come out from under it
        arms(p, under, null, 0.55, 0.6, 0.64, 7.7, 0.6);
        cuffs(p, under, rib(under), 0.5, 7.5, 8.7);
        for (int s = -1; s <= 1; s += 2) {
            cover(tube(p, UPPER[i(s)], -2.55, 3.9, 0.8, 1.5, 1.35), c[0], 0, w);
            for (int k = 0; k < 4; k++) on(p, UPPER[i(s)], s, 3.1, 3.8, -2.9 + k * 1.6, 0.3, 1, 0.5).fill(k % 2 == 0 ? c[1] : c[3]).hang(0.5f).small();
        }
        // a fringe along the hem
        for (int k = 0; k < 8; k++) for (int f = 0; f < 2; f++) p.box(Limb.HIPS, -4.7 + k * 1.28, 12.4, f == 0 ? -3.55 : 3.2, 0.5, 1.5, 0.35).fill(k % 2 == 0 ? c[1] : c[3]).hang(0.5f).small();
        hood(p, c[0], c[2], null, 1, true, c[3]);
    }

    private static void fleece(Paint p, int[] c) {
        Weave w = tufts(c[0]);
        open(p, c[0], w, 1, 0.45, 0.9, 1.1, 12.3, 0);
        hem(p, c[1], null, 0.95, 0.85, 12.1, 12.9);
        arms(p, c[0], w, 0.8, 1, 1.02, 7.8, 0);
        cuffs(p, c[1], null, 0.8, 7.7, 8.6);
        // a fat collar, edges bound in the other colour
        for (int s = -1; s <= 1; s += 2) {
            cover(on(p, Limb.CHEST, s, 3.3, -1.2, -3.3, 1.65, 1.6, 6.5), c[0], 0, w);
            cover(on(p, Limb.CHEST, s, 0.6, -0.3, -3.75, 3.2, 1.7, 1), c[0], 0, w).turn(0, 0, s * -8);
            on(p, Limb.CHEST, s, 0.45, 0.9, -3.35, 0.5, 7.2, 0.5).cloth(c[1], 0).turn(0, 0, s * -1.5f);
            on(p, Limb.HIPS, s, 0.6, 8, -3.42, 0.5, 4.8, 0.5).cloth(c[1], 0).turn(0, 0, s * -2);
            on(p, Limb.HIPS, s, 2.3, 8.8, -3.5, 2.5, 3, 0.5).cloth(c[1], 0);
            on(p, Limb.HIPS, s, 2.4, 9, -3.65, 0.5, 2.5, 0.35).fill(c[2]).small();
            // smooth cloth on the shoulders and elbows
            on(p, UPPER[i(s)], s, -0.9, -2.85, -2.95, 3.8, 1.7, 5.9).cloth(c[1], 0);
            on(p, LOWER[i(s)], s, 2.6, 4, -1.5, 0.6, 2.5, 3).cloth(c[1], 0);
        }
        cover(p.box(Limb.CHEST, -4.3, -1.2, 2.5, 8.6, 1.9, 1), c[0], 0, w);
        // the pocket on the chest: flap, snap
        p.box(Limb.CHEST, 1.6, 2.7, -3.45, 3, 3, 0.5).cloth(c[1], 0);
        p.box(Limb.CHEST, 1.5, 2.6, -3.6, 3.2, 1, 0.5).cloth(c[2], 0);
        p.box(Limb.CHEST, 2.85, 2.85, -3.75, 0.5, 0.5, 0.3).fill(0xC9CCD2).small();
    }

    // ---- bottoms ----

    private static void bottoms() {
        Rail.add("st_slim_jeans", "Slim jeans", Slot.BOTTOM, 0, "street home starter", (p, c) -> jeans(p, c, 0), in("Dark blue", 0x2F4260, 0xC98F52), in("Black", 0x2B2C31, 0x54565E), in("Mid blue", 0x56779F, 0xD6A25A), in("Grey", 0x777B83, 0xB9BDC6));
        Rail.add("st_wide_jeans", "Wide jeans, rolled", Slot.BOTTOM, 5800, "street home", (p, c) -> jeans(p, c, 1), in("Pale blue", 0x8FA9C4, 0xC98F52), in("Deep blue", 0x33486B, 0xD6A25A), in("Ecru", 0xD9CDB2, 0xA47A4C), in("Washed black", 0x484A51, 0x8C8F96));
        Rail.add("st_ripped_jeans", "Ripped jeans", Slot.BOTTOM, 6800, "street night", (p, c) -> jeans(p, c, 2), in("Light blue", 0x7F9DBE, 0xE3E6E6), in("Black", 0x2C2D32, 0x9A9CA3), in("White", 0xDDD9CE, 0xB3AEA2));
        Rail.add("st_flares", "Flared cords", Slot.BOTTOM, 7800, "street home winter", Street::flares, in("Tobacco", 0x8C5F3A, 0x5C3C24), in("Plum", 0x5B3A52, 0x3A2435), in("Olive", 0x666A43, 0x42452B), in("Cream", 0xDCCFB2, 0xA8977A));
        Rail.add("st_cargos", "Loose cargos", Slot.BOTTOM, 8400, "street outdoor", (p, c) -> cargos(p, c, false), in("Olive", 0x676C4A, 0x484C34, 0xB9A878), in("Sand", 0xBFAA82, 0x94815D, 0x6B5A40), in("Black", 0x2C2D33, 0x1D1E22, 0x8D9098), in("Camouflage", 0x77795A, 0x4A4E38, 0xA99C74, 1));
        Rail.add("st_tech_cargos", "Strapped cargos", Slot.BOTTOM, 14800, "street night outdoor", (p, c) -> cargos(p, c, true), in("Black", 0x292A30, 0x3C3E46, 0xC9CED6), in("Slate", 0x565C69, 0x2C2F38, 0xD0622F), in("Dark olive", 0x474C3A, 0x26291F, 0xC2A25A));
        Rail.add("st_half_trousers", "Half-and-half trousers", Slot.BOTTOM, 9800, "street night", Street::halves, in("White and black", 0xE6E2D8, 0x27282D, 0xB23B36), in("Blue and ecru", 0x3E5680, 0xDACDB0, 0xC98F52), in("Check and black", 0x9C3A38, 0x28282D, 0xE5D6B8, 1));
        Rail.add("st_joggers", "Heavy joggers", Slot.BOTTOM, 0, "street home sport starter", (p, c) -> joggers(p, c, false), in("Grey marl", 0x94979D, 0xE9E6DE), in("Black", 0x2A2B31, 0xC9C5BB), in("Oat", 0xCBBC9F, 0x6B5A45), in("Dark green", 0x37503F, 0xDCD3B6));
        Rail.add("st_track_pants", "Track trousers", Slot.BOTTOM, 6400, "street sport", (p, c) -> joggers(p, c, true), in("Green", 0x2D6149, 0xEFEAE0, 0xE0B04A), in("Red", 0xA9332F, 0xEFEAE0, 0x27304A), in("Black", 0x28292F, 0xC7B58E, 0x7E3B3E), in("Lilac", 0xA797C9, 0xF3EFF6, 0x47396B), in("Brown", 0x6A4836, 0xE3A95C, 0xEFE3CB));
        Rail.add("st_tartan_trousers", "Tartan trousers, chained", Slot.BOTTOM, 11800, "street night", Street::tartan, in("Red", 0x9E3336, 0x2A2529, 0xE3D3B5), in("Green", 0x3F5F4C, 0x1F2A2A, 0xD9B95E), in("Grey", 0x7D8087, 0x393B42, 0xC9635A), in("Mustard", 0xB98D35, 0x4A3A26, 0xEFE3C6));
        Rail.add("st_wide_pleats", "Wide pleated trousers", Slot.BOTTOM, 9200, "street formal", Street::widePleats, in("Charcoal", 0x45474F, 0x2A2B31), in("Camel", 0xB08A5C, 0x7A5A38), in("Ivory", 0xE0D8C6, 0xAFA48C), in("Deep green", 0x2F4A40, 0x1C2E28));
        Rail.add("st_shorts", "Loose shorts", Slot.BOTTOM, 0, "street home summer sport starter", (p, c) -> shorts(p, c, false), in("Khaki", 0xA8966E, 0x6E6044), in("Black", 0x2B2C32, 0x8C8F96), in("Dusty blue", 0x6F88A3, 0xE4DFD3), in("Brick", 0x9E4B38, 0xE6CDB0));
        Rail.add("st_long_shorts", "Long denim shorts over leggings", Slot.BOTTOM, 7200, "street outdoor", (p, c) -> shorts(p, c, true), in("Blue on black", 0x5A7CA3, 0xD6A25A, 0x25262B), in("Black on red", 0x36373D, 0x8C8F96, 0x7C2B30), in("Ecru on brown", 0xD8CBAE, 0xA47A4C, 0x4E382B));
        Rail.add("st_denim_skirt", "Denim skirt", Slot.BOTTOM, 5800, "street girls summer", Street::denimSkirt, in("Blue", 0x56779F, 0xD6A25A), in("Black", 0x33343A, 0x8C8F96), in("White", 0xDFDBD0, 0xB79A6A));
        Rail.add("st_tartan_skirt", "Tartan skirt, buckled", Slot.BOTTOM, 7800, "street girls night", Street::tartanSkirt, in("Red", 0x9E3336, 0x2A2529, 0xE3D3B5), in("Blue", 0x3D5580, 0x1E2638, 0xD9CFA6), in("Violet", 0x6B5590, 0x2B2438, 0xDCC8E0), in("Green", 0x46664F, 0x222C28, 0xE0C276));
        Rail.add("st_layer_skirt", "Two skirts over leggings", Slot.BOTTOM, 9600, "street girls winter night", Street::layerSkirt, in("Black and lace", 0x2B2A30, 0xE6DFD2, 0x25242A), in("Violet and grey", 0x7B66A3, 0xB9BDC6, 0x3A3D46), in("Moss and check", 0x5F6B46, 0xB08A5C, 0x33291F));
        Rail.add("st_flower_skirt", "Tiered flower skirt", Slot.BOTTOM, 8800, "street girls summer outdoor", Street::flowerSkirt, in("Green garden", 0x4C8060, 0xF3E3C6, 0xE9A7B0, 0x2C5040), in("Indigo garden", 0x323F63, 0xE9DCC4, 0xD98C7A, 0x5E7BA6), in("Butter", 0xE5CF93, 0xC8553D, 0xF6F0E2, 0x7F8F5A));
        Rail.add("st_hakama", "Hakama-cut trousers", Slot.BOTTOM, 12800, "street traditional", Street::hakama, in("Ink", 0x2C2D35, 0xB9AE98), in("Indigo", 0x33446B, 0xDAD3C4), in("Ash", 0x8D8F94, 0x3A3B42), in("Dark red", 0x6E2A31, 0xD9C7A6));
        Rail.add("st_dungarees", "Dungarees", Slot.BOTTOM, 9800, "street home outdoor", (p, c) -> dungarees(p, c, false), in("Denim", 0x4F709A, 0xD6A25A, 0xC9CCD2), in("Black", 0x2E2F35, 0x6D7078, 0xC8A66A), in("Brown cord", 0x7A553A, 0x4E3423, 0xC8A66A), in("Pale green", 0x93A88A, 0x6A7E62, 0xE6DEC8));
        Rail.add("st_pinafore", "Pinafore dress", Slot.BOTTOM, 8800, "street home girls", (p, c) -> dungarees(p, c, true), in("Denim", 0x4F709A, 0xD6A25A, 0xC9CCD2), in("Rust cord", 0xA2573A, 0x6E3826, 0xC8A66A), in("Black", 0x2E2F35, 0x6D7078, 0xC9CCD2));
    }

    /** Both legs (each its own colour) and the seat: how far the cloth stands off at the hip, the knee and the hem, and where the hem is (11 at the ankle). */
    private static void legs(Paint p, int right, int left, Weave w, double hip, double knee, double low, double to, double how) {
        for (int s = -1; s <= 1; s += 2) {
            int rgb = s < 0 ? right : left;
            p.wrap(LEGS[i(s)], UNDER, 0, (int) Math.min(20, to * 2 - 1), rgb);
            for (int f : ROUND) {
                int n = Area.BODY.across(f), half = n / 2;
                boolean all = f == (s < 0 ? RIGHT : LEFT), first = f == FRONT == s < 0;
                if (all || f == FRONT || f == BACK) p.rect(Area.BODY, UNDER, f, all || first ? 0 : half, 19, all || !first ? n - 1 : half - 1, 23, rgb);
            }
            if (to <= 6.5) cover(tube(p, THIGH[i(s)], -0.2, to, hip, low), rgb, how, w);
            else {
                join(cover(tube(p, THIGH[i(s)], -0.2, 6.15, hip, knee), rgb, how, w), false, true);
                join(cover(tube(p, SHIN[i(s)], 5.85, to, knee + 0.03, low), rgb, how, w), true, false);
            }
            cover(on(p, Limb.HIPS, s, 0, 9, -2.26, 4.26, 3.3, 4.52), rgb, 0, w);
        }
    }

    /** A strip that follows the outside of a leg (or, in front, the front of it), standing a little off: a stripe, a pleat, a seam. a to b: across it. */
    private static Box strip(Paint p, Limb l, int s, boolean front, double a, double b, double y0, double y1, double top, double low, int rgb) {
        Box q = front ? on(p, l, s, a, y0, -2.2 - top, b - a, y1 - y0, 0.4) : on(p, l, s, 1.8 + top, y0, a, 0.4, y1 - y0, b - a);
        float[][] c = q.corners();
        for (int n = 0; n < 8; n++) if ((n & 2) != 0) {
            if (front) c[n][2] -= low - top;
            else c[n][0] += s * (low - top);
        }
        q.free = c;
        return q.cloth(rgb, 0);
    }

    /** A strip the whole way down a leg. */
    private static void seam(Paint p, int s, boolean front, double a, double b, double hip, double knee, double low, double to, int rgb) {
        strip(p, THIGH[i(s)], s, front, a, b, 0, 6.05, hip, knee, rgb);
        strip(p, SHIN[i(s)], s, front, a, b, 5.95, to, knee + 0.03, low, rgb);
    }

    /** kind: 0 slim, 1 wide and rolled up, 2 ripped. */
    private static void jeans(Paint p, int[] c, int kind) {
        double hip = kind == 1 ? 0.35 : 0.24, knee = kind == 1 ? 0.6 : kind == 2 ? 0.36 : 0.2, low = kind == 1 ? 0.85 : kind == 2 ? 0.4 : 0.2, to = kind == 1 ? 10.3 : 10.8;
        legs(p, c[0], c[0], denim(c[0]), hip, knee, low, to, kind == 1 ? 0.6 : 0.4);
        for (int s = -1; s <= 1; s += 2) {
            seam(p, s, false, 0, 0.5, hip - 0.08, knee - 0.08, low - 0.08, to, mul(c[0], 0.8f));
            // pockets behind, stitched; the corner of a front pocket
            on(p, THIGH[i(s)], s, -1.3, 1.6, 1.85 + hip, 2.6, 2.5, 0.45).cloth(mul(c[0], 1.07f), 0).rect(BACK, 0, 1, 4, 1, c[1]);
            on(p, THIGH[i(s)], s, 0.5, 1.5, -2.15 - hip, 1.5, 0.5, 0.3).fill(c[1]).small();
            if (kind == 1) {
                // rolled up once, the pale inside out
                cover(tube(p, SHIN[i(s)], 9.3, 10.9, 1.05, 1.08), mix(c[0], 0xEDEAE2, 0.5f), 0, null).band(0, mul(c[0], 0.85f));
            } else if (kind == 0) cover(tube(p, SHIN[i(s)], 10.3, 11, 0.36, 0.38), mul(c[0], 0.9f), 0.3, null);
        }
        if (kind != 2) return;
        // torn at the knee and the thigh: skin, and the white threads still across it
        for (int s = -1; s <= 1; s += 2) {
            Limb t = THIGH[i(s)], k = SHIN[i(s)];
            tear(p, k, s, -1, 6.2, 2.5, 2, 2.38, c);
            tear(p, t, s, s < 0 ? -1.5 : 0, 2.5, 2, 1.5, 2.3, c);
            if (s > 0) tear(p, k, s, -0.5, 9, 1.5, 1, 2.4, c);
            for (int j = 0; j < 4; j++) on(p, k, s, -1.9 + j * 1.15, 10.7, -2.45, 0.5, 0.5 + (j & 1) * 0.3, 0.3).fill(c[1]).small();
        }
    }

    private static void tear(Paint p, Limb l, int s, double x, double y, double w, double h, double z, int[] c) {
        Box b = on(p, l, s, x, y, -z - 0.08, w, h, 0.3).fill(p.flesh);
        b.rect(FRONT, 0, 0, b.pw - 1, 0, mul(p.flesh, 0.78f));
        for (int j = 2; j < b.ph; j += 2) on(p, l, s, x - 0.25, y + j / 2.0, -z - 0.2, w + 0.5, 0.3, 0.3).fill(c[1]).small();
        on(p, l, s, x - 0.25, y + h - 0.1, -z - 0.22, w + 0.5, 0.5, 0.4).fill(c[1]);
    }

    private static void flares(Paint p, int[] c) {
        legs(p, c[0], c[0], cord(c[0]), 0.24, 0.2, 1.15, 11.5, 0);
        for (int s = -1; s <= 1; s += 2) {
            strip(p, SHIN[i(s)], s, true, -0.5, 0.5, 6, 11.4, 0.2, 1.1, mul(c[0], 1.1f));
            strip(p, THIGH[i(s)], s, true, -0.5, 0.5, 0, 6, 0.2, 0.16, mul(c[0], 1.1f));
            // a wedge let in at the side, where it flares
            strip(p, SHIN[i(s)], s, false, -0.5, 0.5, 7, 9.2, 0.38, 0.75, c[1]);
            strip(p, SHIN[i(s)], s, false, -1, 1, 9.1, 11.5, 0.75, 1.15, c[1]);
            on(p, THIGH[i(s)], s, 0.5, 1.5, -2.45, 1.5, 0.5, 0.4).cloth(c[1], 0).small();
            on(p, THIGH[i(s)], s, -1.3, 1.6, 2.05, 2.6, 2.5, 0.45).cloth(mul(c[0], 1.07f), 0).band(0, c[1]);
        }
    }

    private static void cargos(Paint p, int[] c, boolean strapped) {
        Weave w = c.length > 3 ? camo(c[1], c[2]) : null;
        legs(p, c[0], c[0], w, 0.4, 0.75, 0.75, 10.3, w == null ? 0.7 : 0);
        int lit = mul(c[0], 1.08f);
        for (int s = -1; s <= 1; s += 2) {
            Limb t = THIGH[i(s)], k = SHIN[i(s)];
            // gathered in at the ankle
            cover(tube(p, k, 10.1, 11, 0.6, 0.4), strapped ? c[1] : c[0], 0, strapped ? null : rib(c[0]));
            // the big pocket on the thigh: its box, its bellows, its flap and button
            on(p, t, s, 2.35, 2.6, -1.75, 0.75, 3.5, 3.5).cloth(c[1], 0);
            on(p, t, s, 2.55, 2.7, -1.5, 0.9, 3.2, 3).cloth(lit, 0);
            on(p, t, s, 2.6, 2.4, -1.75, 1.05, 1.1, 3.5).cloth(strapped ? c[1] : mul(c[0], 0.9f), 0);
            on(p, t, s, 3.5, 2.8, -0.25, 0.35, 0.5, 0.5).fill(c[2]).small();
            // the knee's second layer, a pocket behind
            on(p, k, s, -1.5, 5.9, -2.95, 3, 2.5, 0.5).cloth(lit, 0).band(0, mul(c[0], 0.75f));
            on(p, t, s, -1.2, 1, 2.35, 2.5, 2.5, 0.45).cloth(lit, 0).band(1, mul(c[0], 0.75f));
            if (!strapped) {
                on(p, k, s, 1.9, 10.2, -2.9, 0.3, 1.6, 0.3).fill(c[2]).hang(0.4f).small();
                continue;
            }
            int web = mul(c[1], 0.75f);
            // webbing round the thigh and the shin, buckled, its ends loose
            cover(tube(p, t, 1.6, 2.5, 0.66, 0.68), web, 0, null);
            on(p, t, s, 0.3, 1.55, -2.85, 1.5, 1, 0.35).fill(c[2]).rect(FRONT, 1, 1, 1, 1, web);
            cover(tube(p, k, 8.8, 9.6, 0.95, 0.95), web, 0, null);
            on(p, k, s, 0.3, 8.7, -3.1, 1, 1, 0.35).fill(c[2]).small();
            on(p, t, s, 1.4, 2.4, -2.75, 0.5, 2.5, 0.3).cloth(web, 0).hang(0.5f);
            on(p, k, s, 2.7, 6.4, -1, 0.6, 2, 2).cloth(c[1], 0);
            on(p, k, s, 2.75, 6.3, -1.1, 0.7, 0.8, 2.2).cloth(web, 0).small();
        }
    }

    private static void halves(Paint p, int[] c) {
        Weave tartan = c.length > 3 ? check(c[0], 0x2A2529, c[2], 8) : null;
        legs(p, c[0], c[1], null, 0.36, 0.55, 0.7, 11, 0.6);
        if (tartan != null) for (Box b : p.boxes) if ((b.limb == Limb.THIGH_R || b.limb == Limb.SHIN_R) && b.ph > 9) cover(b, c[0], 0, tartan);
        for (int s = -1; s <= 1; s += 2) {
            int own = s < 0 ? c[0] : c[1], other = s < 0 ? c[1] : c[0];
            seam(p, s, false, -0.5, 0.5, 0.36, 0.55, 0.65, 10.9, other);
            cover(tube(p, SHIN[i(s)], 10.1, 11.1, 0.86, 0.88), other, 0, null);
            on(p, THIGH[i(s)], s, 0.5, 1, -2.6, 1.7, 2.2, 0.45).cloth(other, 0).small();
            on(p, THIGH[i(s)], s, -1.2, 1, 2.2, 2.5, 2.5, 0.45).cloth(other, 0);
            on(p, SHIN[i(s)], s, -1.5, 6, -2.72, 3, 2.5, 0.4).cloth(mul(own, 1.06f), 0).band(0, mul(own, 0.8f));
        }
        // two straps across from one leg, a ring on them
        for (int k = 0; k < 2; k++) on(p, Limb.THIGH_L, 1, -2, 3.6 + k * 1.2, -2.85, 4.5, 0.5, 0.35).cloth(c[2], 0);
        on(p, Limb.THIGH_L, 1, 0, 3.5, -3, 1, 1.9, 0.35).fill(0xB9BDC6).rect(FRONT, 0, 1, 1, 2, c[1]).small();
    }

    /** track: a stripe down each side and a zip at the ankle; or else ribbed in, with a drawstring. */
    private static void joggers(Paint p, int[] c, boolean track) {
        double knee = track ? 0.45 : 0.7, low = track ? 0.55 : 0.7;
        legs(p, c[0], c[0], null, 0.36, knee, low, track ? 11 : 9.9, 0.7);
        for (int s = -1; s <= 1; s += 2) {
            if (track) {
                seam(p, s, false, -1.25, -0.25, 0.36, knee, low, 10.9, c[1]);
                seam(p, s, false, 0.25, 1.25, 0.36, knee, low, 10.9, c[2]);
                strip(p, SHIN[i(s)], s, true, -0.25, 0.25, 8, 10.9, 0.5, 0.5, 0xC9CCD2).small();
                strip(p, THIGH[i(s)], s, true, -0.25, 0.25, 0.4, 6, 0.3, 0.38, mul(c[0], 1.14f));
                strip(p, SHIN[i(s)], s, true, -0.25, 0.25, 6, 8, 0.38, 0.45, mul(c[0], 1.14f));
                continue;
            }
            cover(tube(p, SHIN[i(s)], 9.7, 10.9, 0.45, 0.35), c[0], 0, rib(c[0]));
            on(p, THIGH[i(s)], s, 1.4, 0.7, -2.55, 0.5, 2.5, 0.4).cloth(mul(c[0], 0.75f), 0).turn(0, 0, s * -14).small();
            on(p, SHIN[i(s)], s, -1.6, 5.9, -2.9, 3.2, 2.5, 0.45).cloth(mul(c[0], 1.06f), 0).band(0, mul(c[0], 0.82f));
            on(p, Limb.SKIRT_FRONT, s, 0.35, 12.2, -2.95, 0.4, s < 0 ? 2.4 : 1.9, 0.35).fill(c[1]).hang(0.5f).small();
        }
        if (!track) on(p, Limb.THIGH_L, 1, -1.3, 1, 2.2, 2.6, 2.5, 0.45).cloth(mul(c[0], 1.06f), 0).band(1, mul(c[0], 0.8f));
    }

    private static void tartan(Paint p, int[] c) {
        Weave w = check(c[0], c[1], c[2], 8);
        legs(p, c[0], c[0], w, 0.26, 0.28, 0.34, 10.9, 0);
        for (int s = -1; s <= 1; s += 2) {
            // zips above the knee and at the ankle, straps behind
            strip(p, THIGH[i(s)], s, true, -1.5, 1.5, 4, 4.6, 0.3, 0.3, 0x2A2A30);
            strip(p, THIGH[i(s)], s, true, -1.25, 1.25, 4.1, 4.4, 0.42, 0.42, 0xC9CCD2).small();
            strip(p, SHIN[i(s)], s, false, -0.25, 0.25, 7.6, 10.8, 0.3, 0.34, 0xC9CCD2).small();
            on(p, SHIN[i(s)], s, -2, 8, 2.2, 4, 1, 0.45).cloth(0x2A2A30, 0);
            on(p, SHIN[i(s)], s, -0.5, 7.9, 2.45, 1, 1.2, 0.35).fill(0xC9CCD2).small();
            cover(tube(p, SHIN[i(s)], 10.3, 11.1, 0.5, 0.52), 0x2A2A30, 0, null);
        }
        chain(p, 2.35, 7, 0.7);
        chain(p, 2.55, 8, 1.3);
    }

    /** A chain that hangs in a loop down the outside of the left thigh, from front to back. */
    private static void chain(Paint p, double x, int n, double deep) {
        for (int k = 0; k <= n; k++) {
            double t = k / (double) n, y = 0.6 + Math.round(4 * deep * 4 * t * (1 - t)) / 2.0;
            on(p, Limb.THIGH_L, 1, x, y, -2.6 + t * 4.6, 0.4, 0.7, 0.55).fill(k % 2 == 0 ? 0xD5D8DD : 0x9DA1A9).small();
        }
    }

    private static void widePleats(Paint p, int[] c) {
        legs(p, c[0], c[0], null, 0.5, 0.95, 1.3, 11.4, 0.3);
        for (int s = -1; s <= 1; s += 2) {
            // two deep pleats in front, pressed all the way down, and one behind
            seam(p, s, true, -0.25, 0.25, 0.5, 0.95, 1.3, 11.3, mul(c[0], 1.15f));
            seam(p, s, true, 0.35, 0.85, 0.42, 0.87, 1.22, 11.3, c[1]);
            strip(p, THIGH[i(s)], s, true, 1.3, 1.8, 0, 4, 0.5, 0.75, mul(c[0], 1.12f));
            strip(p, THIGH[i(s)], s, true, -1.5, -1, 0, 3, 0.5, 0.65, c[1]);
            on(p, THIGH[i(s)], s, 2.45, 0.5, -1.5, 0.45, 3, 0.5).cloth(c[1], 0).small();
            on(p, THIGH[i(s)], s, -1, 1.2, 2.4, 2.3, 0.5, 0.45).cloth(c[1], 0).small();
            on(p, SHIN[i(s)], s, -0.25, 6, 2.85, 0.5, 5, 0.45).cloth(mul(c[0], 0.86f), 0).turn(3, 0, 0);
        }
    }

    private static void shorts(Paint p, int[] c, boolean longer) {
        if (longer) {
            legs(p, c[2], c[2], null, 0.1, 0.14, 0.14, 10.8, 0);
            for (int s = -1; s <= 1; s += 2) {
                p.wrap(LEGS[i(s)], UNDER, 0, 13, c[0]);
                join(cover(tube(p, THIGH[i(s)], -0.2, 6.15, 0.45, 0.85), c[0], 0.5, denim(c[0])), false, true);
                cover(tube(p, SHIN[i(s)], 5.85, 7.6, 0.88, 0.95), c[0], 0, denim(c[0]));
                cover(tube(p, SHIN[i(s)], 7.3, 8, 1.02, 1.04), mix(c[0], 0xEDEAE2, 0.45f), 0, null);
                strip(p, THIGH[i(s)], s, false, 0, 0.5, 0, 6, 0.4, 0.8, mul(c[0], 0.8f));
                on(p, THIGH[i(s)], s, -1.3, 1, 2.3, 2.7, 2.6, 0.45).cloth(mul(c[0], 1.07f), 0).rect(BACK, 0, 1, 4, 1, c[1]);
                on(p, THIGH[i(s)], s, 2.4, 2.8, -1.5, 0.75, 2.5, 2.5).cloth(mul(c[0], 1.07f), 0).band(1, c[1]);
                on(p, SHIN[i(s)], s, -1.4, 8.3, -2.3, 2.8, 0.5, 0.3).fill(mul(c[2], 1.35f)).small();
            }
            return;
        }
        legs(p, c[0], c[0], null, 0.42, 0.7, 0.9, 5.9, 0.7);
        for (int s = -1; s <= 1; s += 2) {
            cover(tube(p, THIGH[i(s)], 5.3, 6.2, 0.98, 1), mul(c[0], 0.9f), 0, null);
            strip(p, THIGH[i(s)], s, false, -0.5, 0.5, 0, 5.4, 0.4, 0.8, c[1]);
            on(p, THIGH[i(s)], s, 1.2, 0.6, -2.7, 0.5, 2.5, 0.4).cloth(mul(c[0], 0.72f), 0).turn(0, 0, s * -14).small();
            on(p, THIGH[i(s)], s, -1.3, 1, 2.4, 2.6, 2.3, 0.45).cloth(mul(c[0], 1.07f), 0).band(1, mul(c[0], 0.8f));
            on(p, Limb.SKIRT_FRONT, s, 0.35, 12.2, -2.95, 0.4, s < 0 ? 2.2 : 1.7, 0.35).fill(c[1]).hang(0.5f).small();
        }
    }

    /** What's under any skirt: short dark leggings on the flat skin, and the skirt's own waist. */
    private static void waist(Paint p, int rgb, Weave w) {
        p.wrap(Area.BODY, UNDER, 18, 23, rgb);
        for (Area a : LEGS) p.wrap(a, UNDER, 0, 8, 0x2B2C33);
        cover(p.shell(Limb.HIPS, 0.36, 9, 11.4), rgb, 0, w);
    }

    /** Box pleats all round, a fold behind between each two, swung with the legs. hem: a line of colour above the edge (-1: none). */
    private static void pleats(Paint p, int rgb, Weave w, double to, double flare, int hem) {
        for (int side = 0; side < 2; side++) for (int layer = 1; layer >= 0; layer--) for (int k = 0; k < 5 - layer; k++) {
            double x = -4.6 + (k + layer * 0.5) * 1.84;
            Box b = p.box(side == 0 ? Limb.SKIRT_FRONT : Limb.SKIRT_BACK, x, 10.5, side == 0 ? -2.95 + layer * 0.4 : 2.35 - layer * 0.4, 1.84, to - 10.5, 0.6);
            fold(cover(b, mul(rgb, layer == 0 ? 1 : 0.7f), 0, layer == 0 ? w : null), side == 0 ? FRONT : BACK, rgb, hem, layer);
            b.turn((float) (side == 0 ? -flare : flare), 0, (float) (-(x + 0.92) * flare / 5)).taper(1.18f, 1);
        }
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 3; k++) {
            Box b = on(p, Limb.SKIRT_SIDE, s, 4.3, 10.5, -2.75 + k * 1.83, 0.6, to - 10.5, 1.83);
            fold(cover(b, rgb, 0, w), out(s), rgb, hem, 0);
            b.turn(0, 0, (float) (s * -flare)).taper(1, 1.15f);
        }
    }

    private static void fold(Box b, int f, int rgb, int hem, int layer) {
        if (hem >= 0) b.rect(f, 0, b.ph - 4, b.across(f) - 1, b.ph - 3, mul(hem, layer == 0 ? 1 : 0.7f));
        for (int j = 0; j < b.ph; j++) {
            int n = b.across(f);
            b.px(f, 0, j, mul(b.faces[f][j * n] & 0xFFFFFF, 1.14f)).px(f, n - 1, j, mul(b.faces[f][j * n + n - 1] & 0xFFFFFF, 0.78f));
        }
    }

    /** A plain skirt, in flat panels, from y to y: two in front, two behind, one each side. */
    private static void panels(Paint p, int rgb, Weave w, double out, double from, double to, double flare, double how) {
        for (int s = -1; s <= 1; s += 2) {
            double grow = (to - from) * Math.sin(Math.toRadians(flare));
            join(cover(flare(on(p, Limb.SKIRT_FRONT, s, 0, from, -2.1 - out, 4.05 + out, to - from, 0.5), s, -flare, grow), rgb, how, w), from < 11.5, false);
            join(cover(flare(on(p, Limb.SKIRT_BACK, s, 0, from, 1.6 + out, 4.05 + out, to - from, 0.5), s, flare, grow), rgb, how, w), from < 11.5, false);
            join(cover(on(p, Limb.SKIRT_SIDE, s, 3.52 + out, from, -2 - out, 0.5, to - from, 4 + 2 * out), rgb, how, w), from < 11.5, false).turn(0, 0, (float) (s * -flare)).taper(1, (float) (1 + grow / (2 + out)));
        }
    }

    private static void denimSkirt(Paint p, int[] c) {
        waist(p, c[0], denim(c[0]));
        panels(p, c[0], denim(c[0]), 0.45, 10.8, 16.6, 6, 0.3);
        int dark = mul(c[0], 0.78f);
        // buttons down the front, two pockets, a stitched, frayed hem
        on(p, Limb.SKIRT_FRONT, 1, -0.6, 10.9, -2.75, 1.2, 5.6, 0.5).cloth(mul(c[0], 1.1f), 0).turn(-6, 0, 0);
        for (int k = 0; k < 3; k++) p.box(Limb.SKIRT_FRONT, -0.3, 12.6 + k * 1.4, -3.15 - k * 0.14, 0.6, 0.6, 0.35).fill(0xC8A66A).small();
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.SKIRT_FRONT, s, 1.3, 12.5, -2.95, 2.3, 2.3, 0.45).cloth(mul(c[0], 1.06f), 0).turn(-6, 0, 0).band(1, c[1]);
            on(p, Limb.SKIRT_BACK, s, 0.9, 12.5, 2.5, 2.5, 2.4, 0.45).cloth(mul(c[0], 1.06f), 0).turn(6, 0, 0).band(1, c[1]);
            on(p, Limb.SKIRT_FRONT, s, 0.02, 15.6, -3.25, 4.85, 1, 0.55).cloth(mix(c[0], 0xEDEAE2, 0.4f), 0).turn(-6, 0, 0).band(0, c[1]);
            on(p, Limb.SKIRT_BACK, s, 0.02, 15.6, 2.7, 4.85, 1, 0.55).cloth(mix(c[0], 0xEDEAE2, 0.4f), 0).turn(6, 0, 0).band(0, c[1]);
            on(p, Limb.SKIRT_SIDE, s, 4.35, 15.55, -2.8, 0.6, 1, 5.6).cloth(mix(c[0], 0xEDEAE2, 0.4f), 0).band(0, c[1]);
            on(p, Limb.SKIRT_SIDE, s, 4.15, 11.5, -0.25, 0.5, 4, 0.5).cloth(dark, 0).turn(0, 0, s * -6).small();
        }
    }

    private static void tartanSkirt(Paint p, int[] c) {
        Weave w = check(c[0], c[1], c[2], 8);
        waist(p, c[0], w);
        pleats(p, c[0], w, 16.8, 11, -1);
        // the wrap across one hip, its two straps and buckles, a pin
        cover(p.box(Limb.SKIRT_FRONT, 0.4, 10.8, -3.35, 4, 5.9, 0.5), c[0], 0, w).turn(-11, 0, -4);
        for (int k = 0; k < 2; k++) {
            p.box(Limb.SKIRT_FRONT, 0.6, 12.5 + k * 1.5, -3.75 - k * 0.28, 4, 0.7, 0.4).cloth(0x2A2A30, 0);
            p.box(Limb.SKIRT_FRONT, 1, 12.35 + k * 1.5, -3.95 - k * 0.28, 1, 1, 0.35).fill(0xC9CCD2).rect(FRONT, 1, 1, 1, 1, 0x2A2A30);
        }
        p.box(Limb.SKIRT_FRONT, 1.3, 15.3, -4.4, 0.5, 1.5, 0.35).fill(0xD9B35C).turn(-11, 0, 0).small();
        for (int k = 0; k < 5; k++) on(p, Limb.SKIRT_SIDE, -1, 5 + 0.1 * k * (4 - k), 12.3 + (k == 0 || k == 4 ? 0 : k == 2 ? 1 : 0.7), -2 + k * 0.9, 0.4, 0.6, 0.6).fill(k % 2 == 0 ? 0xD5D8DD : 0x9DA1A9).small();
    }

    private static void layerSkirt(Paint p, int[] c) {
        legs(p, c[2], c[2], null, 0.1, 0.14, 0.16, 10.9, 0);
        waist(p, c[0], null);
        for (Area a : LEGS) p.wrap(a, UNDER, 0, 20, c[2]);
        for (int s = -1; s <= 1; s += 2) {
            on(p, SHIN[i(s)], s, -1.4, 6.2, -2.35, 2.8, 2, 0.35).cloth(mul(c[2], 1.25f), 0);
            cover(tube(p, SHIN[i(s)], 10, 11, 0.3, 0.32), mul(c[2], 1.25f), 0, rib(mul(c[2], 1.25f)));
        }
        // the longer, lighter one below, then the short pleated one over it, cut on a slant
        panels(p, c[1], null, 0.3, 11, 18, 8, 0.4);
        for (int k = 0; k < 9; k++) for (int f = 0; f < 2; f++) p.box(f == 0 ? Limb.SKIRT_FRONT : Limb.SKIRT_BACK, -4.95 + k * 1.1, 17.7, f == 0 ? -3.45 : 2.95, 0.9, 0.9 - (k & 1) * 0.3, 0.45).fill(mul(c[1], 0.9f)).small();
        pleats(p, c[0], null, 15.6, 12, mul(c[0], 1.5f));
        cover(p.box(Limb.SKIRT_FRONT, -4.6, 10.9, -3.4, 4.4, 5.7, 0.5), c[0], 0.5, null).turn(-12, 0, 6);
        p.box(Limb.SKIRT_FRONT, -3.9, 12.6, -3.95, 2.2, 0.7, 0.4).cloth(0x26252A, 0).small();
        p.box(Limb.SKIRT_FRONT, -3.3, 12.4, -4.1, 1, 1, 0.35).fill(0xC9CCD2).small();
    }

    private static void flowerSkirt(Paint p, int[] c) {
        Weave w = flowers(c[1], c[2], 0xE3B54A, c[3]);
        waist(p, c[0], w);
        // two tiers, the lower gathered on to the upper and standing further out
        panels(p, c[0], w, 0.45, 10.8, 15.6, 6, 0);
        panels(p, c[0], w, 1, 15, 20, 6, 0);
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.SKIRT_FRONT, s, 0.01, 14.7, -3.3, 5.1, 0.5, 0.5).cloth(c[3], 0);
            on(p, Limb.SKIRT_BACK, s, 0.01, 14.7, 2.8, 5.1, 0.5, 0.5).cloth(c[3], 0);
            on(p, Limb.SKIRT_SIDE, s, 4.65, 14.7, -3.1, 0.5, 0.5, 6.2).cloth(c[3], 0);
        }
        // a sash tied at one side
        for (int k = 0; k < 2; k++) p.box(Limb.SKIRT_FRONT, 2.3 + k, 11.8, -3.25, 0.9, 5 - k * 1.3, 0.4).cloth(c[1], 0).turn(-6, 0, -3).hang(0.4f);
    }

    private static void hakama(Paint p, int[] c) {
        legs(p, c[0], c[0], null, 0.6, 1.15, 1.7, 11.3, 0);
        int lit = mul(c[0], 1.12f), low = mul(c[0], 0.74f);
        for (int s = -1; s <= 1; s += 2) {
            // deep pleats: a lit edge and the dark fold beside it
            for (int k = 0; k < 3; k++) {
                double x = -1.6 + k * 1.5;
                seam(p, s, true, x, x + 0.5, 0.62, 1.17, 1.72, 11.3, lit);
                seam(p, s, true, x + 0.5, x + 1, 0.5, 1.05, 1.6, 11.2, low);
            }
            seam(p, s, false, -0.75, 0.25, 0.55, 1.1, 1.65, 11.2, low);
            for (int k = 0; k < 2; k++) on(p, THIGH[i(s)], s, -1 + k * 1.6, 0, 2.5, 0.5, 6, 0.5).cloth(k == 0 ? lit : low, 0).turn(5, 0, 0);
            // the cord's long ends, tied in front
            on(p, Limb.SKIRT_FRONT, s, 0.25, 12.3, -3.5, 1, s < 0 ? 5.5 : 4.5, 0.4).cloth(c[1], 0).turn(-8, 0, s * -4).hang(0.4f);
            on(p, Limb.SKIRT_FRONT, s, 0.35, 11.6, -3.55, 2, 1, 0.6).cloth(mul(c[1], 1.05f), 0);
        }
        p.box(Limb.SKIRT_FRONT, -0.5, 11.5, -3.75, 1, 1.2, 0.6).cloth(mul(c[1], 0.9f), 0);
        p.shell(Limb.HIPS, 0.4, 9, 10.5).cloth(c[1], 0);
    }

    private static void dungarees(Paint p, int[] c, boolean skirt) {
        boolean corded = c[0] == 0x7A553A || c[0] == 0xA2573A;
        Weave w = corded ? cord(c[0]) : denim(c[0]);
        if (skirt) {
            waist(p, c[0], w);
            panels(p, c[0], w, 0.62, 11.2, 17.4, 8, 0);
            for (int s = -1; s <= 1; s += 2) on(p, Limb.SKIRT_FRONT, s, 1.2, 12.9, -3.3, 2.5, 2.5, 0.5).cloth(mul(c[0], 1.08f), 0).turn(-8, 0, 0).band(1, c[1]);
        } else {
            legs(p, c[0], c[0], w, 0.5, 0.7, 0.8, 10.3, 0.4);
            for (int s = -1; s <= 1; s += 2) {
                cover(tube(p, SHIN[i(s)], 9.4, 10.8, 0.96, 1), mix(c[0], 0xEDEAE2, 0.4f), 0, null);
                seam(p, s, false, 0, 0.5, 0.44, 0.64, 0.74, 9.4, mul(c[0], 0.8f));
                on(p, THIGH[i(s)], s, 2.35, 2.5, -0.5, 0.5, 2.5, 2).cloth(mul(c[0], 1.07f), 0).band(1, c[1]);
                on(p, THIGH[i(s)], s, -1.3, 1, 2.35, 2.7, 2.6, 0.45).cloth(mul(c[0], 1.07f), 0).band(1, c[1]);
            }
        }
        // over whatever top's on: the hips, the bib and its pocket, the straps and their buckles
        cover(p.shell(Limb.HIPS, 0.6, 8.6, 12.7), c[0], 0, w).band(0, c[1]);
        cover(p.box(Limb.CHEST, -2.75, 2.6, -2.68, 5.5, 6, 0.4), c[0], 0, w).band(0, c[1]);
        p.box(Limb.CHEST, -1.5, 4.1, -2.77, 3, 3, 0.35).cloth(mul(c[0], 1.08f), 0).band(1, c[1]).rect(FRONT, 3, 1, 3, 5, c[1]);
        cover(p.box(Limb.CHEST, -2, 5, 2.22, 4, 3.7, 0.4), c[0], 0, w).band(0, c[1]);
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, 1.6, -0.45, -2.7, 1.1, 3.6, 0.4).cloth(mul(c[0], 1.06f), 0);
            on(p, Limb.CHEST, s, 1.6, -0.55, -2.64, 1.1, 0.45, 5.3).cloth(mul(c[0], 1.06f), 0);
            on(p, Limb.CHEST, s, 1.1, -0.45, 2.24, 1.1, 5.8, 0.4).cloth(mul(c[0], 1.06f), 0);
            on(p, Limb.CHEST, s, 1.55, 2.5, -2.82, 1.2, 1.1, 0.35).fill(c[2]).rect(FRONT, 1, 1, 1, 1, c[0]);
            for (int k = 0; k < 2; k++) on(p, Limb.HIPS, s, 4.45, 9.3 + k * 1.3, -0.6, 0.35, 0.6, 0.6).fill(c[2]).small();
        }
    }
}
