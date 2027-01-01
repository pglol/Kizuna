package net.pglol.katamod.client;

import net.pglol.katamod.CarShape;

import java.util.ArrayList;
import java.util.List;

/**
 * A car's panels, made from its measures (CarShape). Square, like everything else in the town: boxes, their sides cut
 * into small squares so that they can be dented.
 */
public final class CarMesh {
    /** What a face is made of. PAINT takes the car's colour; the lamps are lit or not when it's drawn; GLASS can be seen through. */
    public static final int PAINT = 0, DARK = 1, BLACK = 2, CHROME = 3, STEEL = 4, RUBBER = 5, SEAT = 6, HEAD = 7, TAIL = 8, AMBER = 9, PLATE = 10, GLASS = 11, SHINE = 12, WHITE = 13, SKIN = 14, HAIR = 15, CLOTH = 16, LENS = 17, SIGN = 18, BAND = 19, WOOD = 20;
    public static final int[] RGB = {0xFFFFFF, 0x3B3E45, 0x1C1E24, 0xC9CED3, 0x8E949B, 0x26272C, 0x6B6660, 0xE4E9E6, 0xA3363A, 0xD98B3A, 0xF2F1E8, 0x8FA9B5, 0xFFFFFF, 0xE9E6DC, 0xE8BC9A, 0x2B2630, 0x4C5A72, 0xB9C4C8, 0xF4EFD8, 0xE9E6DC, 0x8A7458};
    /** What it moves with. The glass is its own, so that each pane can go. */
    public static final int BODY = 0, BONNET = 1, DOOR_L = 2, DOOR_R = 3, MIRROR_L = 4, MIRROR_R = 5, WHEEL = 6, STEER = 8, SCREEN = 9, BACKLIGHT = 10, PANE_L = 11, PANE_R = 12, PANE_DL = 13, PANE_DR = 14, BOOT = 15;

    /** To a corner: place, normal, texture, tone (how light it's drawn against the rest of the same thing). */
    public static final int STRIDE = 9;

    public final CarShape s;
    /** Fine (0), from across the street (1), from far off (2). */
    public final int far;
    public float[] at = new float[4096 * STRIDE];
    public byte[] kind = new byte[1024], part = new byte[1024];
    /** Faces. */
    public int n;
    private int now;

    public CarMesh(CarShape s, int far) {
        this.s = s;
        this.far = far;
        boxy();
        if (far < 2) inside();
    }

    private CarMesh(CarMesh o) {
        s = o.s;
        far = o.far;
        n = o.n;
        kind = o.kind;
        part = o.part;
        at = java.util.Arrays.copyOf(o.at, n * 4 * STRIDE);
    }

    // ---- making faces ----

    /** A corner: place, normal, texture, tone. */
    record V(double x, double y, double z, double nx, double ny, double nz, double u, double v, double tone) {
        V flip() { return new V(-x, y, z, -nx, ny, nz, u, v, tone); }
        V add(double dx, double dy) { return new V(x + dx, y + dy, z, nx, ny, nz, u, v, tone); }
        V tone(double t) { return new V(x, y, z, nx, ny, nz, u, v, t); }
        V uv(double a, double b) { return new V(x, y, z, nx, ny, nz, a, b, tone); }
        V lift(double d) { return new V(x + nx * d, y + ny * d, z + nz * d, nx, ny, nz, u, v, tone); }
        V facing(double a, double b, double c) { double l = Math.sqrt(a * a + b * b + c * c) + 1e-9; return new V(x, y, z, a / l, b / l, c / l, u, v, tone); }
    }

    private static V v(double x, double y, double z) {
        return new V(x, y, z, 0, 1, 0, WHITE_U, WHITE_U, 1);
    }

    /** Where the picture's plain white (tools/city/cars.py draws it). */
    private static final double WHITE_U = 4 / 256.0;

    private void quad(int what, V a, V b, V c, V d) {
        double ax = c.x - a.x, ay = c.y - a.y, az = c.z - a.z, bx = d.x - b.x, by = d.y - b.y, bz = d.z - b.z;
        double cx = ay * bz - az * by, cy = az * bx - ax * bz, cz = ax * by - ay * bx;
        if (cx * cx + cy * cy + cz * cz < 1e-14) return;
        if (n == kind.length) {
            kind = java.util.Arrays.copyOf(kind, n * 2);
            part = java.util.Arrays.copyOf(part, n * 2);
            at = java.util.Arrays.copyOf(at, at.length * 2);
        }
        kind[n] = (byte) what;
        part[n] = (byte) now;
        int o = n++ * 4 * STRIDE;
        for (V q : new V[] {a, b, c, d}) for (double f : new double[] {q.x, q.y, q.z, q.nx, q.ny, q.nz, q.u, q.v, q.tone}) at[o++] = (float) f;
    }

    private void both(int what, V a, V b, V c, V d) {
        quad(what, a, b, c, d);
        quad(what, a.flip(), b.flip(), c.flip(), d.flip());
    }

    private static V flat(V a, V n) { return a.facing(n.nx, n.ny, n.nz); }

    /** A box with its edges taken off. */
    private void box(int what, double x, double y, double z, double hx, double hy, double hz, double b, double tone) {
        double[] h = {hx, hy, hz}, c = {x, y, z};
        for (int a = 0; a < 3; a++) for (int s0 = -1; s0 <= 1; s0 += 2) {
            int p = (a + 1) % 3, q = (a + 2) % 3;
            V[] k = new V[4];
            for (int i = 0; i < 4; i++) {
                double[] o = c.clone();
                o[a] += s0 * h[a];
                o[p] += (i == 0 || i == 3 ? -1 : 1) * (h[p] - b);
                o[q] += (i < 2 ? -1 : 1) * (h[q] - b);
                k[i] = v(o[0], o[1], o[2]).facing(a == 0 ? s0 : 0, a == 1 ? s0 : 0, a == 2 ? s0 : 0).tone(tone);
            }
            quad(what, k[0], k[1], k[2], k[3]);
            if (b <= 0 || far > 1) continue;
            for (int s1 = -1; s1 <= 1; s1 += 2) { // the edge between this side and the next one round
                double[] o = c.clone(), e = c.clone();
                o[a] += s0 * h[a]; o[p] += s1 * (h[p] - b);
                e[a] += s0 * (h[a] - b); e[p] += s1 * h[p];
                double[] m = new double[3];
                m[a] = s0; m[p] = s1;
                V[] t = new V[4];
                for (int i = 0; i < 4; i++) {
                    double[] w = (i < 2 ? o : e).clone();
                    w[q] += (i == 0 || i == 3 ? -1 : 1) * (h[q] - b);
                    t[i] = v(w[0], w[1], w[2]).facing(m[0], m[1], m[2]).tone(tone);
                }
                quad(what, t[0], t[1], t[2], t[3]);
                for (int s2 = -1; a == 0 && s2 <= 1; s2 += 2) {
                    V i0 = v(x + s0 * hx, y + s1 * (hy - b), z + s2 * (hz - b)), i1 = v(x + s0 * (hx - b), y + s1 * hy, z + s2 * (hz - b)), i2 = v(x + s0 * (hx - b), y + s1 * (hy - b), z + s2 * hz);
                    quad(what, i0.facing(s0, s1, s2).tone(tone), i1.facing(s0, s1, s2).tone(tone), i2.facing(s0, s1, s2).tone(tone), i2.facing(s0, s1, s2).tone(tone));
                }
            }
        }
    }

    /** A bar from one place to another. */
    private void bar(int what, double[] a, double[] b, double r0, double r1, int round) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= l; dy /= l; dz /= l;
        double ux = Math.abs(dy) > .9 ? 1 : 0, uy = Math.abs(dy) > .9 ? 0 : 1;
        double px = uy * dz, py = -ux * dz, pz = ux * dy - uy * dx, pl = Math.sqrt(px * px + py * py + pz * pz);
        px /= pl; py /= pl; pz /= pl;
        double qx = dy * pz - dz * py, qy = dz * px - dx * pz, qz = dx * py - dy * px;
        V[] was = null;
        for (int i = 0; i <= round; i++) {
            double t = Math.PI * 2 * i / round, c = Math.cos(t), sn = Math.sin(t), nx = px * c + qx * sn, ny = py * c + qy * sn, nz = pz * c + qz * sn;
            V[] k = {v(a[0] + nx * r0, a[1] + ny * r0, a[2] + nz * r0).facing(nx, ny, nz), v(b[0] + nx * r1, b[1] + ny * r1, b[2] + nz * r1).facing(nx, ny, nz), v(b[0], b[1], b[2]).facing(dx, dy, dz).tone(.8)};
            if (was != null) {
                quad(what, was[0], was[1], k[1], k[0]);
                quad(what, flat(was[1], k[2]).tone(.6), flat(k[1], k[2]).tone(.6), k[2].tone(.6), k[2].tone(.6));
            }
            was = k;
        }
    }

    // ---- the skin ----

    /** The outline seen from above, from the middle of the nose round the left side to the middle of the tail: x, z, the way out, how far round. */
    private double[][] ring;
    private double around, noseEnd, sideStart, sideEnd, tailStart;

    /** How far in the skin stands at each height (shares of it), down the side, the nose and the tail. The steps are its creases. */
    private static final double[][] SIDE = {{0, .07}, {.08, .025}, {.2, .008}, {.42, 0}, {.56, .004}, {.6, .022}, {.86, .04}, {.95, .062}, {1, .1}};
    private static final double[][] NOSE = {{0, .12}, {.08, .04}, {.16, .005}, {.4, 0}, {.45, .012}, {.48, .05}, {.86, .07}, {.95, .1}, {1, .16}};
    private static final double[][] REAR = {{0, .1}, {.08, .04}, {.16, .005}, {.42, 0}, {.47, .012}, {.5, .045}, {.86, .055}, {.95, .08}, {1, .12}};

    // ---- bonnet, boot and roof ----

    // ---- the glasshouse ----

    private V[] footLine, roofLine;

    // ---- the square ones ----

    /** A box's sides, in small squares (so that they can be dented), each a shade off the next. Which: x X y Y z Z, low and high. */
    private void slab(int what, double x0, double y0, double z0, double x1, double y1, double z1, String faces, double tone) {
        double[] a = {x0, y0, z0}, b = {x1, y1, z1};
        double cell = far == 0 ? .125 : far == 1 ? .25 : 9;
        for (int f = 0; f < faces.length(); f++) {
            int i = "xXyYzZ".indexOf(faces.charAt(f)), n = i / 2, p = (n + 1) % 3, q = (n + 2) % 3, up = i % 2;
            int np = Math.max(1, (int) Math.round((b[p] - a[p]) / cell)), nq = Math.max(1, (int) Math.round((b[q] - a[q]) / cell));
            for (int j = 0; j < np; j++) for (int k = 0; k < nq; k++) {
                V[] c = new V[4];
                double my = 0;
                for (int m = 0; m < 4; m++) {
                    double[] o = new double[3];
                    o[n] = up == 1 ? b[n] : a[n];
                    o[p] = a[p] + (b[p] - a[p]) * (j + (m == 1 || m == 2 ? 1 : 0)) / np;
                    o[q] = a[q] + (b[q] - a[q]) * (k + (m > 1 ? 1 : 0)) / nq;
                    my += o[1] / 4;
                    c[m] = v(o[0], o[1], o[2]).facing(n == 0 ? up * 2 - 1 : 0, n == 1 ? up * 2 - 1 : 0, n == 2 ? up * 2 - 1 : 0);
                }
                double t = tone;
                if (what == PAINT || what == WHITE) {
                    int h = (j * 73 + k * 151 + i * 31) * 40503;
                    t *= (far == 0 ? 1 + ((h >> 7 & 15) / 15.0 - .5) * .035 : 1) * (n == 1 ? 1.04 : my < s.deck(0) ? .86 + .16 * (my - s.sill) / (s.deck(0) - s.sill) : 1);
                }
                quad(what, c[0].tone(t), c[1].tone(t), c[2].tone(t), c[3].tone(t));
            }
        }
    }

    /** One side's (f: 1 left, -1 right), from its inner x to its outer. */
    private void flank(int what, int f, double in, double out, double y0, double z0, double y1, double z1, String faces, double tone) {
        slab(what, Math.min(f * in, f * out), y0, z0, Math.max(f * in, f * out), y1, z1, faces.replace('O', f > 0 ? 'X' : 'x'), tone);
    }

    /** Boxes, as the parked van is: a body, a cabin on it with the glass let in, bumpers, square lamps, and the wheels showing under the sill. */
    private void boxy() {
        double l = s.l, w = s.w, y0 = s.sill, d = s.deck(0), c = s.foot, roof = s.roof, back = s.back, ws = s.wsBase, rw = s.rwBase, d0 = s.doors[0], d1 = s.doors[1];
        double lo = d + .08, hi = roof - .17, tail = s.bed ? back : -l;
        int top = s.name.equals("van") || s.name.equals("kei") ? WHITE : PAINT;
        boolean near = far < 2;
        // underneath
        slab(DARK, -w + .3, .24, -l + .1, w - .3, y0, l - .1, "xXyzZ", .9);
        slab(DARK, -w, y0, tail, w, y0 + .01, l, "y", .8);
        // the body
        now = BODY;
        boolean lifts = s.name.equals("van"); // (the back of it, all one door, hung from the roof)
        slab(PAINT, -w, y0, tail, w, d, l, lifts ? "Z" : "zZ", 1);
        if (lifts) {
            for (int f = -1; f <= 1; f += 2) flank(PAINT, f, w - .15, w, y0, tail, d, l, "z", 1);
            slab(PAINT, -w + .15, y0, tail, w - .15, y0 + .05, l, "z", 1);
            slab(DARK, -w + .02, y0, tail, w - .02, y0 + .04, d1, "Y", 1.3);
            now = BOOT;
            slab(PAINT, -w + .15, y0 + .05, tail, w - .15, d, l, "z", 1);
            if (near) {
                for (int f = -1; f <= 1; f += 2) flank(BLACK, f, w - .155, w - .147, y0 + .05, tail - .003, d, l, "z", 1);
                slab(CHROME, -.14, y0 + .1, tail - .03, .14, y0 + .15, tail, "xXyYz", 1);
            }
            now = BODY;
        }
        for (int f = -1; f <= 1; f += 2) {
            int door = f > 0 ? DOOR_L : DOOR_R, pane = f > 0 ? PANE_L : PANE_R;
            flank(PAINT, f, 0, w, y0, d0, d, l, "O", 1);
            if (d1 > tail) flank(PAINT, f, 0, w, y0, tail, d, d1, "O", 1);
            flank(PAINT, f, c, w, d - .01, rw, d, ws, "Y", 1);
            now = door;
            flank(PAINT, f, 0, w, y0, d1, d, d0, "O", 1);
            if (near) {
                for (double z : new double[] {d0, d1}) flank(BLACK, f, 0, w + .003, y0 + .03, z - .008, d, z + .008, "O", 1);
                flank(CHROME, f, w - .01, w + .025, d - .24, d1 + .1, d - .18, d1 + .28, "xXyYzZ", 1);
            }
            now = BODY;
            if (near && s.doors[2] < d1 - .1) {
                flank(BLACK, f, 0, w + .003, y0 + .03, s.doors[2] - .008, d, s.doors[2] + .008, "O", 1);
                flank(CHROME, f, w - .01, w + .025, d - .24, s.doors[2] + .1, d - .18, s.doors[2] + .28, "xXyYzZ", 1);
            }
            // the cabin's side: a sill, a header, and posts between the panes
            double g1 = Math.min(d0, ws) - .07, g0 = d1 + .05;
            flank(PAINT, f, 0, c, d, rw, lo, ws, "O", 1);
            flank(PAINT, f, 0, c, hi, rw, roof, ws, "O", 1);
            flank(PAINT, f, 0, c, lo, g1, hi, ws, "O", 1);
            now = f > 0 ? PANE_DL : PANE_DR;
            window(f, c - .015, lo, g0, hi, g1);
            now = BODY;
            double at = g0;
            if (g0 - rw > .4) {
                int many = g0 - rw > 1.2 ? 2 : 1;
                double wide = (g0 - rw - .08 - .1 * many) / many;
                for (int i = 0; i < many; i++) {
                    flank(PAINT, f, 0, c, lo, at - .1, hi, at, "O", 1);
                    now = pane;
                    window(f, c - .015, lo, at - .1 - wide, hi, at - .1);
                    now = BODY;
                    at -= .1 + wide;
                }
            }
            flank(PAINT, f, 0, c, lo, rw, hi, at, "O", 1);
            if (near) {
                now = f > 0 ? MIRROR_L : MIRROR_R;
                flank(BLACK, f, c - .02, w + .12, lo + .02, ws - .2, lo + .22, ws - .11, "xXyYzZ", 1);
                now = BODY;
            }
        }
        // its ends: the windscreen, and the glass behind
        for (int e = 0; e < 2; e++) {
            String out = e == 0 ? "Z" : "z";
            double z = e == 0 ? ws : rw, in = e == 0 ? z - .015 : z + .015;
            if (e == 1 && lifts) now = BOOT;
            slab(PAINT, -c, d, z, c, lo, z, out, 1);
            slab(PAINT, -c, hi, z, c, roof, z, out, 1);
            slab(PAINT, -c, lo, z, -c + .09, hi, z, out, 1);
            slab(PAINT, c - .09, lo, z, c, hi, z, out, 1);
            now = e == 0 ? SCREEN : BACKLIGHT;
            slab(GLASS, -c + .09, lo, in, c - .09, hi, in, out, .62);
            if (far == 0) for (double x : new double[] {-.28, -.12}) {
                double q = e == 0 ? z - .008 : z + .008, ww = x < -.2 ? .1 : .04;
                quad(SHINE, v(x, lo, q), v(x + ww, lo, q), v(x + ww + .22, hi, q), v(x + .22, hi, q));
            }
            now = BODY;
        }
        // the roof, a little proud of it
        slab(top, -c - .025, roof - .06, rw - .025, c + .025, roof, ws + .025, "xXyYzZ", 1);
        quad(SEAT, v(-c, roof - .065, ws).facing(0, -1, 0), v(c, roof - .065, ws).facing(0, -1, 0), v(c, roof - .065, rw).facing(0, -1, 0), v(-c, roof - .065, rw).facing(0, -1, 0));
        if (near && s.name.equals("van")) for (int f = -1; f <= 1; f += 2) flank(STEEL, f, c - .2, c - .14, roof + .03, rw + .2, roof + .09, ws - .3, "xXyYzZ", 1);
        // the bonnet and the boot
        now = BONNET;
        slab(PAINT, -w, d - .01, ws, w, d, l, "Y", 1);
        now = BODY;
        if (l - ws > .3) slab(DARK, -w + .05, d - .16, ws, w - .05, d - .15, l - .05, "Y", .8);
        if (lifts) now = BOOT;
        if (!s.bed && rw + l > .01) slab(PAINT, -w, d - .01, -l, w, d, rw, "Y", 1);
        now = BODY;
        if (near && l - ws > .6) slab(BLACK, -w + .06, d, ws + .02, w - .06, d + .003, ws + .04, "Y", 1);
        // front and back
        double nose = d - y0, y = y0 + nose * .56;
        slab(DARK, -w * .44, y - .08, l, w * .44, y + .09, l + .012, "xXyYZ", .9);
        if (far == 0) for (int i = 0; i < 3; i++) slab(STEEL, -w * .42, y - .055 + i * .05, l + .012, w * .42, y - .038 + i * .05, l + .018, "yYZ", 1);
        slab(STEEL, -w - .015, y0 - .06, l - .06, w + .015, y0 + .12, l + .06, "xXyYzZ", 1);
        slab(STEEL, -w - .015, y0 - .06, -l - .06, w + .015, y0 + .12, -l + .06, "xXyYzZ", 1);
        for (int f = -1; f <= 1; f += 2) {
            flank(HEAD, f, w * .52, w * .88, y - .11, l, y + .11, l + .025, "xXyYZ", 1);
            flank(AMBER, f, w * .89, w + .006, y - .07, l - .07, y + .07, l + .02, "xXyYzZ", 1);
            if (s.bed) {
                flank(TAIL, f, w * .7, w * .92, .47, -l - .02, .57, -l + .02, "xXyYz", 1);
                flank(AMBER, f, w * .55, w * .68, .47, -l - .02, .57, -l + .02, "xXyYz", 1);
            } else {
                boolean tall = s.name.equals("van") || s.name.equals("kei");
                flank(TAIL, f, tall ? w * .82 : w * .6, w * .97, y - .06, -l - .02, tall ? d - .03 : y + .1, -l, "xXyYz", 1);
                flank(AMBER, f, tall ? w * .82 : w * .44, tall ? w * .97 : w * .58, tall ? y - .16 : y - .06, -l - .02, tall ? y - .07 : y + .1, -l, "xXyYz", 1);
            }
        }
        for (int e = 0; e < 2 && near; e++) {
            int f = e == 0 ? 1 : -1;
            double z = f * (l + .066), h = y0 + .03, u0 = 72 / 256.0, u1 = 8 / 256.0;
            if (e == 1 && !s.bed) { z = -l - .012; h = y + (s.taxi || s.name.equals("sedan") ? .02 : 0); }
            if (e == 1 && s.bed) h = y0 + .03;
            now = e == 1 && lifts ? BOOT : BODY;
            quad(PLATE, v(f * .165, h + .083, z).facing(0, 0, f).uv(u0, 0), v(-f * .165, h + .083, z).facing(0, 0, f).uv(u1, 0), v(-f * .165, h - .083, z).facing(0, 0, f).uv(u1, 32 / 256.0), v(f * .165, h - .083, z).facing(0, 0, f).uv(u0, 32 / 256.0));            now = BODY;
        }
        now = BODY;
        if (s.taxi) {
            double z = s.wsTop - .3;
            slab(SIGN, -.2, roof, z - .07, .2, roof + .14, z + .07, "xXYzZ", 1);
            for (int f = -1; f <= 1; f += 2) {
                double zz = z + f * .073, h = roof + .07;
                quad(SIGN, v(f * .16, h + .045, zz).facing(0, 0, f).uv(72 / 256.0, 40 / 256.0), v(-f * .16, h + .045, zz).facing(0, 0, f).uv(8 / 256.0, 40 / 256.0), v(-f * .16, h - .045, zz).facing(0, 0, f).uv(8 / 256.0, 56 / 256.0), v(f * .16, h - .045, zz).facing(0, 0, f).uv(72 / 256.0, 56 / 256.0));
                flank(BAND, f, 0, w + .002, d - .16, -l, d - .1, l, "O", 1);
            }
        }
        if (s.wild) { // the shovel, the skirts, the wing as tall as the roof, and the pipes up behind it
            slab(PAINT, -.9, .2, l - .1, .9, .3, l + .42, "xXyYzZ", 1.1);
            for (int f = -1; f <= 1; f += 2) {
                flank(PAINT, f, .84, .9, .16, l - .1, .46, l + .42, "xXyYzZ", 1);
                flank(PAINT, f, w, w + .05, .16, s.rear + .4, .36, s.front - .4, "xXyYzZ", 1);
                flank(PAINT, f, .79, .85, d - .05, -l - .3, 1.75, -l + .1, "xXyYzZ", .95);
            }
            slab(PAINT, -.79, 1.57, -l - .42, .79, 1.64, -l + .1, "xXyYzZ", 1.1);
            slab(PAINT, -.26, d, ws + .25, .26, d + .14, l - .5, "xXYzZ", 1);
            slab(BLACK, -.22, d + .03, l - .5, .22, d + .11, l - .495, "Z", 1);
            for (int i = 0; i < 4; i++) {
                double x = -.62 + i * .12, up = .62 + i * .2;
                slab(CHROME, x - .035, .2, -l - .5, x + .035, .27, -l, "xXyYzZ", 1);
                slab(CHROME, x - .035, .27, -l - .5, x + .035, up + .3, -l - .43, "xXyYzZ", 1);
            }
        }
        if (s.bed) {
            slab(STEEL, -w + .02, .5, -l, w - .02, .66, back - .02, "xXyYzZ", .9);
            for (int f = -1; f <= 1; f += 2) flank(PAINT, f, w - .06, w, .6, -l, .94, back - .02, "xXyYzZ", 1);
            slab(PAINT, -w + .06, .6, -l, w - .06, .94, -l + .06, "yYzZ", 1);
            slab(PAINT, -w + .06, .6, back - .08, w - .06, .94, back - .02, "yYzZ", 1);
            if (near) {
                for (double x : new double[] {-w + .03, -.24, .24, w - .03}) slab(STEEL, x - .03, .94, back - .08, x + .03, 1.6, back - .02, "xXyYzZ", 1);
                slab(STEEL, -w, 1.54, back - .08, w, 1.6, back - .02, "xXyYzZ", 1.02);
            }
        }
        // a wheel: three boxes to its round, and a square of metal
        now = WHEEL;
        double r = s.r, h = s.tyre / 2;
        slab(RUBBER, -h, -r * .44, -r, h, r * .44, r, "xXyYzZ", 1);
        slab(RUBBER, -h, -r, -r * .44, h, r, r * .44, "xXyYzZ", 1);
        slab(RUBBER, -h + .001, -r * .78, -r * .78, h - .001, r * .78, r * .78, "xXyYzZ", 1);
        slab(CHROME, h - .01, -r * .36, -r * .36, h + .012, r * .36, r * .36, "XyYzZ", .92);
        slab(DARK, h, -r * .13, -r * .13, h + .02, r * .13, r * .13, "XyYzZ", 1);
        now = BODY;
    }

    private void window(int f, double x, double y0, double z0, double y1, double z1) {
        flank(GLASS, f, 0, x, y0, z0, y1, z1, "O", .62);
        if (far > 0) return;
        double q = f * (x + .006), t = z0 + (z1 - z0) * .3, e = Math.min(.18, (z1 - z0) * .3);
        quad(SHINE, v(q, y0, t).facing(f, 0, 0), v(q, y0, t + .08).facing(f, 0, 0), v(q, y1, t + .08 + e).facing(f, 0, 0), v(q, y1, t + e).facing(f, 0, 0));
    }

    // ---- inside ----

    private void inside() {
        double x = s.w - .13, y0 = s.sill + .08, y1 = s.deck(0) - .06, zf = s.wsBase - .02, zb = Math.max(s.rwBase, s.back) + .08;
        V f = v(0, 0, 0);
        quad(DARK, flat(v(-x, y0, zf), f), flat(v(x, y0, zf), f), flat(v(x, y0, zb), f), flat(v(-x, y0, zb), f));
        both(DARK, v(x, y0, zf).facing(-1, 0, 0), v(x, y0, zb).facing(-1, 0, 0), v(x, y1, zb).facing(-1, 0, 0), v(x, y1, zf).facing(-1, 0, 0));
        if (s.name.equals("van")) now = BOOT; // (the lining of it goes up with it)
        quad(DARK, v(-x, y0, zb).facing(0, 0, 1), v(x, y0, zb).facing(0, 0, 1), v(x, y1, zb).facing(0, 0, 1), v(-x, y1, zb).facing(0, 0, 1));
        now = BODY;
        box(DARK, 0, y1 - .02, zf - .17, x, .07, .15, .03, .95);
        double z = seatZ();
        for (int i = -1; i <= 1; i += 2) seat(i * .34, z);
        if (s.side[3] > s.side[2] + .1) { seat(.34, z - .78); seat(-.34, z - .78); }
        now = STEER; // (drawn from the middle of the wheel, as it's turned)
        int q = far == 0 ? 14 : 8;
        for (int i = 0; i < q; i++) { double a = Math.PI * 2 * i / q, b = Math.PI * 2 * (i + 1) / q; bar(BLACK, new double[] {Math.cos(a) * .15, Math.sin(a) * .15, 0}, new double[] {Math.cos(b) * .15, Math.sin(b) * .15, 0}, .014, .014, 4); }
        box(BLACK, 0, 0, .01, .14, .018, .01, 0, 1);
        box(BLACK, 0, -.07, .01, .018, .07, .01, 0, 1);
        now = BODY;
    }

    /** Where whoever drives sits (on the right, as in Japan), how high, and where the wheel's held. */
    public double seatZ() { return s.wsTop - .6; }
    public double seatY() { return Math.min(s.sill + .38, s.roof - 1.02); }
    public static final double SEAT_X = -.34;
    public double[] helm() { return new double[] {SEAT_X, seatY() + .33, seatZ() + .4}; }

    private void seat(double x, double z) {
        double y = seatY();
        box(SEAT, x, y - .07, z + .04, .23, .08, .25, .04, 1);
        box(SEAT, x, y + .24, z - .2, .22, .29, .06, .04, .92);
        box(SEAT, x, y + .6, z - .22, .11, .07, .045, .03, .85);
    }

    // ---- lying on the skin ----

    // ---- the truck's bed ----

    // ---- the show car ----

    // ---- a wheel, about its own middle, its face to +x ----

    // ---- knocked about ----

    /**
     * The same car with its dents: each {x, y, z, way in x, y, z, how deep, how wide}. The metal round it goes in, with folds in it, and is lit as
     * it then lies. What moves by itself (wheels, whoever's driving) is left alone; loose glass is the renderer's.
     */
    public CarMesh dented(List<double[]> dents) {
        if (dents.isEmpty()) return this;
        CarMesh m = new CarMesh(this);
        for (int i = 0; i < n; i++) {
            if (part[i] == WHEEL || part[i] == STEER) continue;
            if (kind[i] == SEAT) continue;
            if (kind[i] == DARK) { // the lining on that side gives way, always further than the skin before it
                for (double[] d : dents) clear(m.at, i * 4 * STRIDE, d);
                continue;
            }
            for (int k = 0; k < 4; k++) {
                int o = (i * 4 + k) * STRIDE;
                for (double[] d : dents) press(m.at, o, d, s);
            }
        }
        return m;
    }

    private static final double DEEP = .17;

    private static void clear(float[] at, int o, double[] d) {
        double[] lo = {9, 9, 9}, hi = {-9, -9, -9};
        for (int k = 0; k < 4; k++) for (int q = 0; q < 3; q++) { double c = at[o + k * STRIDE + q]; lo[q] = Math.min(lo[q], c); hi[q] = Math.max(hi[q], c); }
        double off = 0;
        for (int q = 0; q < 3; q++) { double g = Math.max(Math.max(lo[q] - d[q], d[q] - hi[q]), 0); off += g * g; }
        if (off > d[7] * d[7]) return;
        double by = Math.min(DEEP, d[6] * 1.12) + .015;
        for (int k = 0; k < 4; k++) {
            int c = o + k * STRIDE;
            if (at[c] * d[3] + (at[c + 1] - .75) * d[4] + at[c + 2] * d[5] > -.05) continue; // (the far side stays where it is)
            for (int q = 0; q < 3; q++) at[c + q] += (float) (d[3 + q] * by);
        }
    }

    private static double push(double x, double y, double z, double[] d) {
        double dx = x - d[0], dy = y - d[1], dz = z - d[2], a = dx * d[3] + dy * d[4] + dz * d[5], r = Math.sqrt(Math.max(0, dx * dx + dy * dy + dz * dz - a * a)) / d[7], away = (Math.abs(a) - d[7] * .6) / (d[7] * .5);
        if (r >= 1 || away >= 1) return 0; // (as far in for whatever lies one behind the other, so nothing comes through)
        // A bowl with a flat bottom, and three folds running out of it.
        double bowl = 1 - r * r * (3 - 2 * r), fold = Math.sin((dx * 3.1 + dy * 4.7 + dz * 2.3 + d[0] * 7) * 2.6) * .5 + .5;
        return Math.min(DEEP, d[6] * (.78 + .34 * fold)) * bowl * (away > 0 ? 1 - away * away * (3 - 2 * away) : 1);
    }

    private static void press(float[] at, int o, double[] d, CarShape s) {
        double x = at[o], y = at[o + 1], z = at[o + 2], p = push(x, y, z, d);
        if (p <= 0) return;
        // (as far as the tyre behind it, and no further)
        double a = Math.min(Math.abs(z - s.front), Math.abs(z - s.rear)) - s.r, b = y - 2 * s.r, spare = .03 + 1.4 * Math.max(0, Math.max(a, b));
        double k0 = Math.abs(d[3]) > .5 && spare < p ? spare / p : 1;
        double e = .01, gx = (push(x + e, y, z, d) - p) / e, gy = (push(x, y + e, z, d) - p) / e, gz = (push(x, y, z + e, d) - p) / e;
        double nx = at[o + 3], ny = at[o + 4], nz = at[o + 5], along = nx * d[3] + ny * d[4] + nz * d[5], k = along / Math.max(.35, 1 + gx * d[3] + gy * d[4] + gz * d[5]);
        nx -= gx * k; ny -= gy * k; nz -= gz * k;
        double l = Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9;
        p *= k0;
        at[o] = (float) (x + d[3] * p); at[o + 1] = (float) (y + d[4] * p); at[o + 2] = (float) (z + d[5] * p);
        at[o + 3] = (float) (nx / l); at[o + 4] = (float) (ny / l); at[o + 5] = (float) (nz / l);
        at[o + 8] *= (float) (1 - Math.min(.22, p * 1.6)); // (scuffed, and shaded in the hollow)
    }
}
