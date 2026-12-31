package net.pglol.katamod.client;

import net.pglol.katamod.CarShape;

import java.util.ArrayList;
import java.util.List;

/**
 * A car's panels, made from its measures (CarShape). The lower body is one skin wrapped round it (seen from above an outline with
 * rounded corners, seen from the side cut away over the wheels), the bonnet, boot and roof are stretched between their own edges, and lamps, plates, door
 * gaps and handles are laid on the skin where it really is. Plain Java: tools/city/CarDraw.java draws its pictures from this very class.
 */
public final class CarMesh {
    /** What a face is made of. PAINT takes the car's colour; the lamps are lit or not when it's drawn; GLASS can be seen through. */
    public static final int PAINT = 0, DARK = 1, BLACK = 2, CHROME = 3, STEEL = 4, RUBBER = 5, SEAT = 6, HEAD = 7, TAIL = 8, AMBER = 9, PLATE = 10, GLASS = 11, SHINE = 12, WHITE = 13, SKIN = 14, HAIR = 15, CLOTH = 16, LENS = 17, SIGN = 18, BAND = 19, WOOD = 20;
    public static final int[] RGB = {0xFFFFFF, 0x3B3E45, 0x1C1E24, 0xC9CED3, 0x8E949B, 0x26272C, 0x6B6660, 0xE4E9E6, 0xA3363A, 0xD98B3A, 0xF2F1E8, 0x8FA9B5, 0xFFFFFF, 0xE9E6DC, 0xE8BC9A, 0x2B2630, 0x4C5A72, 0xB9C4C8, 0xF4EFD8, 0xE9E6DC, 0x8A7458};
    /** What it moves with. The glass is its own, so that each pane can go. */
    public static final int BODY = 0, BONNET = 1, DOOR_L = 2, DOOR_R = 3, MIRROR_L = 4, MIRROR_R = 5, WHEEL = 6, DRIVER = 7, STEER = 8, SCREEN = 9, BACKLIGHT = 10, PANE_L = 11, PANE_R = 12, PANE_DL = 13, PANE_DR = 14, BOOT = 15;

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
        outline();
        lower();
        decks();
        glasshouse();
        if (far < 2) inside();
        if (s.bed) bed();
        if (far < 2) details();
        if (s.wild) wild();
        wheel();
        if (far < 2) driver();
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

    /** As they lie, lit as one flat face looking away from (ox, oy, oz). */
    private void plane(int what, double ox, double oy, double oz, V a, V b, V c, V d) {
        double ax = c.x - a.x, ay = c.y - a.y, az = c.z - a.z, bx = d.x - b.x, by = d.y - b.y, bz = d.z - b.z;
        double x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx;
        double mx = (a.x + b.x + c.x + d.x) / 4 - ox, my = (a.y + b.y + c.y + d.y) / 4 - oy, mz = (a.z + b.z + c.z + d.z) / 4 - oz;
        double f = x * mx + y * my + z * mz < 0 ? -1 : 1;
        V m = v(0, 0, 0).facing(x * f, y * f, z * f);
        quad(what, flat(a, m), flat(b, m), flat(c, m), flat(d, m));
    }

    /** The normals of a sheet of points from how it bends, looking away from (0, cy, its own z). */
    private static void smooth(V[][] g, double cy) {
        int r = g.length, c = g[0].length;
        double[][][] m = new double[r][c][];
        for (int i = 0; i < r; i++) for (int j = 0; j < c; j++) {
            V a = g[Math.max(0, i - 1)][j], b = g[Math.min(r - 1, i + 1)][j], d = g[i][Math.max(0, j - 1)], e = g[i][Math.min(c - 1, j + 1)];
            double ax = b.x - a.x, ay = b.y - a.y, az = b.z - a.z, bx = e.x - d.x, by = e.y - d.y, bz = e.z - d.z;
            m[i][j] = new double[] {ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx};
        }
        double way = 0;
        for (int i = 0; i < r; i++) for (int j = 0; j < c; j++) way += m[i][j][0] * g[i][j].x + m[i][j][1] * (g[i][j].y - cy) + m[i][j][2] * g[i][j].z * .3;
        double f = way < 0 ? -1 : 1;
        for (int i = 0; i < r; i++) for (int j = 0; j < c; j++) if (m[i][j][0] * m[i][j][0] + m[i][j][1] * m[i][j][1] + m[i][j][2] * m[i][j][2] > 1e-16) g[i][j] = g[i][j].facing(m[i][j][0] * f, m[i][j][1] * f, m[i][j][2] * f);
    }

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

    private double wide(double z) {
        double mid = (s.l + s.back) / 2, half = (s.l - s.back) / 2, t = Math.max(0, (Math.abs(z - mid) - half * .45) / (half * .55));
        return s.w - (s.wild ? .02 : .055) * t * t;
    }

    private void outline() {
        List<double[]> p = new ArrayList<>();
        double cf = s.cornerF, cr = s.cornerR, bow = s.wild ? .03 : .07, zf = s.l - bow - cf, zr = s.back + bow * .6 + cr, xf = wide(zf) - cf, xr = wide(zr) - cr;
        for (int i = 0; i <= 16; i++) { double x = xf * i / 16; p.add(new double[] {x, s.l - bow * (x / xf) * (x / xf)}); }
        int nose = p.size() - 1;
        for (int i = 1; i <= 16; i++) { double t = Math.PI / 2 * i / 16; p.add(new double[] {xf + cf * Math.sin(t), zf + cf * Math.cos(t)}); }
        int a = p.size() - 1;
        for (int i = 1; i <= 60; i++) { double z = zf + (zr - zf) * i / 60; p.add(new double[] {wide(z), z}); }
        int b = p.size() - 1;
        for (int i = 1; i <= 16; i++) { double t = Math.PI / 2 * i / 16; p.add(new double[] {xr + cr * Math.cos(t), zr - cr * Math.sin(t)}); }
        int tail = p.size() - 1;
        for (int i = 1; i <= 16; i++) { double x = xr * (1 - i / 16.0); p.add(new double[] {x, s.back + bow * .6 * (x / xr) * (x / xr)}); }
        ring = new double[p.size()][];
        double d = 0;
        for (int i = 0; i < ring.length; i++) {
            double[] q = p.get(i), o = p.get(Math.max(0, i - 1)), e = p.get(Math.min(ring.length - 1, i + 1));
            double tx = e[0] - o[0], tz = e[1] - o[1], tl = Math.hypot(tx, tz);
            d += Math.hypot(q[0] - o[0], q[1] - o[1]);
            ring[i] = new double[] {q[0], q[1], -tz / tl, tx / tl, d};
        }
        ring[0][2] = 0; ring[0][3] = 1;
        ring[ring.length - 1][2] = 0; ring[ring.length - 1][3] = -1;
        around = d;
        noseEnd = ring[nose][4]; sideStart = ring[a][4]; sideEnd = ring[b][4]; tailStart = ring[tail][4];
    }

    private double[] on(double k) {
        k = Math.max(0, Math.min(around, k));
        int i = 1;
        while (i < ring.length - 1 && ring[i][4] < k) i++;
        double[] a = ring[i - 1], b = ring[i], o = new double[4];
        double t = (k - a[4]) / (b[4] - a[4]);
        for (int j = 0; j < 4; j++) o[j] = a[j] + (b[j] - a[j]) * t;
        double l = Math.hypot(o[2], o[3]);
        o[2] /= l; o[3] /= l;
        return o;
    }

    /** How far round the side the place that far forwards is. */
    private double beside(double z) {
        double a = sideStart, b = sideEnd;
        for (int i = 0; i < 40; i++) { double m = (a + b) / 2; if (on(m)[1] > z) a = m; else b = m; }
        return (a + b) / 2;
    }

    /** How far in the skin stands at each height (shares of it), down the side, the nose and the tail. The steps are its creases. */
    private static final double[][] SIDE = {{0, .07}, {.08, .025}, {.2, .008}, {.42, 0}, {.56, .004}, {.6, .022}, {.86, .04}, {.95, .062}, {1, .1}};
    private static final double[][] NOSE = {{0, .12}, {.08, .04}, {.16, .005}, {.4, 0}, {.45, .012}, {.48, .05}, {.86, .07}, {.95, .1}, {1, .16}};
    private static final double[][] REAR = {{0, .1}, {.08, .04}, {.16, .005}, {.42, 0}, {.47, .012}, {.5, .045}, {.86, .055}, {.95, .08}, {1, .12}};

    private static double in(double[][] p, double t) {
        for (int i = 1; i < p.length; i++) if (t <= p[i][0]) return p[i - 1][1] + (p[i][1] - p[i - 1][1]) * (t - p[i - 1][0]) / (p[i][0] - p[i - 1][0]);
        return p[p.length - 1][1];
    }

    private double inset(double t, double nx, double nz) {
        double f = nz * nz;
        return in(SIDE, t) * (1 - f) + in(nz > 0 ? NOSE : REAR, t) * f;
    }

    /** On the skin: that far round, that high. */
    private V skin(double k, double y) {
        double[] o = on(k);
        double top = s.deck(o[1]), e = .012, t = (y - s.sill) / (top - s.sill), d = inset(t, o[2], o[3]);
        double slope = (inset(Math.min(1, t + e), o[2], o[3]) - inset(Math.max(0, t - e), o[2], o[3])) / ((Math.min(1, t + e) - Math.max(0, t - e)) * (top - s.sill));
        return v(o[0] - o[2] * d, y, o[1] - o[3] * d).facing(o[2], slope * .9, o[3]);
    }

    /** The height of the edge over a wheel there (0: none). */
    private double arch(double z) {
        double best = 0, ra = s.r + .065;
        for (int i = 0; i < (s.bed ? 1 : 2); i++) {
            double d = z - (i == 0 ? s.front : s.rear);
            if (Math.abs(d) < ra) best = Math.max(best, s.r + Math.sqrt(ra * ra - d * d) * 1.02);
        }
        return best;
    }

    private void lower() {
        List<Double> ks = new ArrayList<>();
        int nf = far == 0 ? 6 : far == 1 ? 3 : 2, nc = far == 0 ? 6 : far == 1 ? 3 : 2, na = far == 0 ? 14 : far == 1 ? 8 : 6;
        for (int i = 0; i <= nf; i++) ks.add(noseEnd * i / nf);
        for (int i = 1; i <= nc; i++) ks.add(noseEnd + (sideStart - noseEnd) * i / nc);
        double ra = s.r + .065;
        for (int w = 0; w < (s.bed ? 1 : 2); w++) for (int i = 0; i <= na; i++) ks.add(beside((w == 0 ? s.front : s.rear) + ra * Math.cos(Math.PI * i / na)));
        int more = far == 0 ? 24 : far == 1 ? 6 : 3;
        for (int i = 1; i < more; i++) {
            double k = sideStart + (sideEnd - sideStart) * i / more;
            if (ks.stream().allMatch(q -> Math.abs(q - k) > .05)) ks.add(k);
        }
        ks.add(beside(s.wsBase));
        for (int i = 0; i <= nc; i++) ks.add(sideEnd + (tailStart - sideEnd) * i / nc);
        for (int i = 1; i <= nf; i++) ks.add(tailStart + (around - tailStart) * i / nf);
        ks.sort(null);
        double[] rows = far == 0 ? new double[] {0, .08, .2, .4, .48, .56, .6, .74, .86, .95, 1} : far == 1 ? new double[] {0, .1, .42, .56, .6, .86, 1} : new double[] {0, .5, 1};
        V[][] g = new V[ks.size()][rows.length];
        for (int i = 0; i < g.length; i++) {
            double z = on(ks.get(i))[1], top = s.deck(z), cut = ks.get(i) > sideStart - 1e-6 && ks.get(i) < sideEnd + 1e-6 ? arch(z) : 0;
            for (int j = 0; j < rows.length; j++) g[i][j] = skin(ks.get(i), Math.max(s.sill + (top - s.sill) * rows[j], Math.min(cut, top - .05)));
        }
        double fd = s.doors[0], bd = s.doors[1];
        for (int i = 0; i + 1 < g.length; i++) for (int j = 0; j + 1 < rows.length; j++) {
            double t = (rows[j] + rows[j + 1]) / 2, mz = (g[i][j].z + g[i + 1][j].z) / 2, mk = (ks.get(i) + ks.get(i + 1)) / 2;
            boolean door = far == 0 && mk > sideStart && mk < sideEnd && mz < fd && mz > bd && t > .08;
            // Drawn: lit along the shoulder, the street's shade thrown up under the crease, darkest at the sill.
            double tone = t > .95 ? 1.1 : t > .86 ? 1.16 : t > .6 ? 1 : t > .56 ? .8 : t > .2 ? .9 : .74;
            boolean bumper = (mk < noseEnd + .12 || mk > tailStart - .12) && t < .44 && far == 0;
            int what = t < .08 && !s.wild ? DARK : PAINT;
            if (s.taxi && t > .42 && t < .6) { what = BAND; tone = 1; }
            for (int f = 0; f < 2; f++) {
                now = door ? f == 0 ? DOOR_L : DOOR_R : BODY;
                V a = g[i][j].tone(tone), b = g[i + 1][j].tone(tone), c = g[i + 1][j + 1].tone(tone), d = g[i][j + 1].tone(tone);
                if (f == 0) quad(what, a, b, c, d); else quad(what, a.flip(), b.flip(), c.flip(), d.flip());
            }
        }
        now = BODY;
        // The wheel wells: a lip, the dark round over the wheel, and the wall behind it.
        for (int w = 0; w < (s.bed ? 1 : 2); w++) {
            double zw = w == 0 ? s.front : s.rear, deep = s.track - s.tyre - .06;
            V was = null;
            for (int i = 0; i <= na; i++) {
                double z = zw + ra * Math.cos(Math.PI * i / na) * .999;
                V o = skin(beside(z), Math.max(arch(z), s.sill));
                if (was != null) {
                    V a = was.lift(.012), b = o.lift(.012);
                    both(PAINT, a.tone(1.08), b.tone(1.08), b.lift(.001).add(0, .028), a.lift(.001).add(0, .028));
                    both(BLACK, a.facing(0, -1, 0), b.facing(0, -1, 0), v(deep, o.y, o.z).facing(0, -1, 0), v(deep, was.y, was.z).facing(0, -1, 0));
                    both(BLACK, v(deep, was.y, was.z).facing(1, 0, 0), v(deep, o.y, o.z).facing(1, 0, 0), v(deep, s.sill, o.z).facing(1, 0, 0), v(deep, s.sill, was.z).facing(1, 0, 0));
                }
                was = o;
            }
        }
        // Underneath.
        double y = s.sill + .03;
        V d = v(0, 0, 0).facing(0, -1, 0);
        double e = s.track - s.tyre - .06;
        quad(BLACK, flat(v(-e, y, s.l - .2), d), flat(v(e, y, s.l - .2), d), flat(v(e, y, s.back + .15), d), flat(v(-e, y, s.back + .15), d));
    }

    // ---- bonnet, boot and roof ----

    /** A sheet between four edges (each from its own first corner), swelling by `crown` in the middle. a: across (0 left .. 1 right), b: from the first edge to the second. */
    private static V[][] sheet(V[] first, V[] second, V[] left, V[] right, double[] as, double[] bs, double crown) {
        V[][] g = new V[as.length][bs.length];
        V p00 = first[0], p10 = first[first.length - 1], p01 = second[0], p11 = second[second.length - 1];
        for (int i = 0; i < as.length; i++) for (int j = 0; j < bs.length; j++) {
            double a = as[i], b = bs[j];
            double[] f = pick(first, a), t = pick(second, a), l = pick(left, b), r = pick(right, b), o = new double[3], q00 = {p00.x, p00.y, p00.z}, q10 = {p10.x, p10.y, p10.z}, q01 = {p01.x, p01.y, p01.z}, q11 = {p11.x, p11.y, p11.z};
            for (int k = 0; k < 3; k++) o[k] = (1 - b) * f[k] + b * t[k] + (1 - a) * l[k] + a * r[k] - ((1 - a) * (1 - b) * q00[k] + a * (1 - b) * q10[k] + (1 - a) * b * q01[k] + a * b * q11[k]);
            double u = 1 - Math.pow(2 * a - 1, 4), w = 1 - Math.pow(2 * b - 1, 4);
            g[i][j] = v(o[0], o[1] + crown * u * w, o[2]);
        }
        smooth(g, 0);
        return g;
    }

    private static double[] pick(V[] p, double t) {
        double k = t * (p.length - 1);
        int i = Math.min(p.length - 2, (int) k);
        V a = p[i], b = p[i + 1];
        double f = k - i;
        return new double[] {a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f, a.z + (b.z - a.z) * f};
    }

    private static V[] mirrored(V[] half) { // (from the far left to the far right, given from the middle to the left)
        V[] o = new V[half.length * 2 - 1];
        for (int i = 0; i < half.length; i++) {
            o[half.length - 1 - i] = half[i];
            o[half.length - 1 + i] = half[i].flip();
        }
        return o;
    }

    private static V[] flipped(V[] p) {
        V[] o = new V[p.length];
        for (int i = 0; i < p.length; i++) o[i] = p[i].flip();
        return o;
    }

    private V[] rim(double from, double to, int steps) {
        V[] o = new V[steps + 1];
        for (int i = 0; i <= steps; i++) { double k = from + (to - from) * i / steps; o[i] = skin(k, s.deck(on(k)[1])); }
        return o;
    }

    private void decks() {
        deck(true);
        if (s.rwTop - s.rwBase > .3) deck(false);
    }

    private void deck(boolean nose) {
        double base = nose ? s.wsBase : s.rwBase, k = beside(base);
        int q = far == 0 ? 12 : far == 1 ? 6 : 3;
        V[] end = mirrored(nose ? rim(0, sideStart, q) : reversed(rim(sideEnd, around, q)));
        V[] left = nose ? rim(sideStart, k, 10) : reversed(rim(k, sideEnd, 10));
        V[] cowl = new V[25];
        for (int i = 0; i < 25; i++) { double a = 1 - i / 12.0; V e = left[10]; cowl[i] = v(e.x * a, e.y + .012 * (1 - a * a), e.z + (nose ? .1 : -.06) * (1 - a * a)); }
        double[] as = far == 0 ? new double[] {0, .05, .1, .2, .3, .4, .5, .6, .7, .8, .9, .95, 1} : far == 1 ? new double[] {0, .1, .3, .5, .7, .9, 1} : new double[] {0, .5, 1};
        double[] bs = far == 0 ? new double[] {0, .06, .14, .28, .42, .56, .7, .84, .95, 1} : far == 1 ? new double[] {0, .12, .5, 1} : new double[] {0, 1};
        V[][] g = sheet(end, cowl, left, flipped(left), as, bs, nose ? .035 : .022);
        for (int i = 0; i + 1 < as.length; i++) for (int j = 0; j + 1 < bs.length; j++) {
            boolean lid = far == 0 && i > 0 && i + 2 < as.length && j > 0;
            now = lid ? nose ? BONNET : BOOT : BODY;
            double t = i == 1 || i + 3 == as.length ? 1.12 : 1.04; // (the raised edge down each side of it)
            quad(PAINT, g[i][j].tone(t), g[i + 1][j].tone(t), g[i + 1][j + 1].tone(t), g[i][j + 1].tone(t));
        }
        if (far == 0) {
            now = BODY;
            double[][] path = {{.05, .985}, {.05, .06}, {.5, .06}, {.95, .06}, {.95, .985}};
            for (int i = 0; i + 1 < path.length; i++) line(g, as, bs, path[i], path[i + 1]);
            // What's under it, when it's up.
            double y = Math.min(s.deck(base), s.deck(nose ? s.l : s.back)) - .1, z0 = nose ? s.l - .3 : s.back + .25, x = s.w - .2;
            for (int i = 0; i < 1; i++) quad(BLACK, v(-x, y, z0), v(x, y, z0), v(x, y, base), v(-x, y, base));
            if (nose) { box(DARK, .1, y + .03, (z0 + base) / 2, .26, .05, .2, .02, 1); box(STEEL, -.35, y + .02, (z0 + base) / 2 + .1, .12, .05, .08, .01, .8); }
        }
        now = BODY;
    }

    private static V[] reversed(V[] p) {
        V[] o = new V[p.length];
        for (int i = 0; i < p.length; i++) o[i] = p[p.length - 1 - i];
        return o;
    }

    private static V look(V[][] g, double[] as, double[] bs, double a, double b) {
        int i = 0, j = 0;
        while (i + 2 < as.length && as[i + 1] < a) i++;
        while (j + 2 < bs.length && bs[j + 1] < b) j++;
        double f = (a - as[i]) / (as[i + 1] - as[i]), t = (b - bs[j]) / (bs[j + 1] - bs[j]);
        return mix(mix(g[i][j], g[i + 1][j], f), mix(g[i][j + 1], g[i + 1][j + 1], f), t);
    }

    private static V mix(V a, V b, double t) {
        return new V(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t, a.nx + (b.nx - a.nx) * t, a.ny + (b.ny - a.ny) * t, a.nz + (b.nz - a.nz) * t, a.u, a.v, 1);
    }

    private void line(V[][] g, double[] as, double[] bs, double[] from, double[] to) {
        int q = 10;
        V[] p = new V[q + 1];
        for (int i = 0; i <= q; i++) p[i] = look(g, as, bs, from[0] + (to[0] - from[0]) * i / q, from[1] + (to[1] - from[1]) * i / q).lift(.004);
        gap(p, .006, BLACK);
    }

    /** A dark line along those places, lying on what they're on. */
    private void gap(V[] p, double half, int what) {
        V a = null, b = null;
        for (int i = 0; i < p.length; i++) {
            V o = p[Math.max(0, i - 1)], e = p[Math.min(p.length - 1, i + 1)], m = p[i];
            double tx = e.x - o.x, ty = e.y - o.y, tz = e.z - o.z, x = ty * m.nz - tz * m.ny, y = tz * m.nx - tx * m.nz, z = tx * m.ny - ty * m.nx, l = Math.sqrt(x * x + y * y + z * z) + 1e-9;
            x *= half / l; y *= half / l; z *= half / l;
            V c = new V(m.x + x, m.y + y, m.z + z, m.nx, m.ny, m.nz, m.u, m.v, 1), d = new V(m.x - x, m.y - y, m.z - z, m.nx, m.ny, m.nz, m.u, m.v, 1);
            if (a != null) quad(what, a, c, d, b);
            a = c;
            b = d;
        }
    }

    // ---- the glasshouse ----

    private V[] footLine, roofLine;

    private void glasshouse() {
        // Its left half, from the middle of the windscreen back: {glass?, foot x, z, roof x, z, which pane}.
        double[] fx = far == 0 ? new double[] {0, .25, .5, .72, .9, .97, 1} : new double[] {0, .5, .9, 1};
        List<double[]> c = new ArrayList<>();
        double bf = .1, bt = .06, rb = s.rwTop - s.rwBase > .3 ? .07 : .03;
        for (double x : fx) c.add(new double[] {x, s.foot * x, s.wsBase + bf * (1 - x * x) - .05 * Math.pow(x, 8), s.top * x, s.wsTop + bt * (1 - x * x) - .04 * Math.pow(x, 8), 0});
        double[] w = s.side;
        double z0 = s.wsBase - .05, z1 = s.rwBase + .04, t0 = s.wsTop - .04, t1 = s.rwTop + .03;
        List<Double> ss = new ArrayList<>(List.of(w[0], w[1], w[2], w[3]));
        if (far == 0) for (int i = 0; i < 2; i++) for (int j = 1; j < 3; j++) ss.add(w[i * 2] + (w[i * 2 + 1] - w[i * 2]) * j / 3);
        ss.sort(null);
        for (int i = ss.size() - 1; i > 0; i--) if (ss.get(i) - ss.get(i - 1) < 1e-4) ss.remove(i);
        for (double q : ss) {
            double bulge = .02 * Math.sin(Math.PI * q);
            c.add(new double[] {q, s.foot + bulge + .012, z0 + (z1 - z0) * q, s.top + bulge + .012, t0 + (t1 - t0) * q, 1});
        }
        for (int i = fx.length - 1; i >= 0; i--) { double x = fx[i]; c.add(new double[] {x, s.foot * x, s.rwBase - rb * (1 - x * x) + .04 * Math.pow(x, 8), s.top * x, s.rwTop - rb * .7 * (1 - x * x) + .03 * Math.pow(x, 8), 2}); }
        double[] rows = far == 0 ? new double[] {0, .09, .36, .64, .88, 1} : new double[] {0, .1, .88, 1};
        V[][] g = new V[c.size()][rows.length];
        double lip = .055;
        for (int i = 0; i < g.length; i++) for (int j = 0; j < rows.length; j++) {
            double[] q = c.get(i);
            double y0 = s.deck(q[2]) - .015, y1 = s.roof - lip - .02 * (Math.abs(q[4] - (s.wsTop + s.rwTop) / 2) / (s.wsTop - s.rwTop)), t = rows[j], b = .022 * Math.sin(Math.PI * t);
            double nx = q[5] == 1 ? 1 : 0, nz = q[5] == 0 ? 1 : q[5] == 2 ? -1 : 0;
            g[i][j] = v(q[1] + (q[3] - q[1]) * t + nx * b, y0 + (y1 - y0) * t, q[2] + (q[4] - q[2]) * t + nz * b);
        }
        smooth(g, 1.2);
        footLine = new V[g.length];
        roofLine = new V[g.length];
        for (int i = 0; i < g.length; i++) { footLine[i] = g[i][0]; roofLine[i] = g[i][rows.length - 1]; }
        for (int i = 0; i + 1 < g.length; i++) {
            double[] a = c.get(i), b = c.get(i + 1);
            boolean front = a[5] == 0 && b[5] == 0, back = a[5] == 2 && b[5] == 2, side = a[5] == 1 && b[5] == 1;
            double mid = (a[0] + b[0]) / 2;
            boolean glass = (front || back) && mid < .93 || side && (mid > w[0] && mid < w[1] || mid > w[2] && mid < w[3]);
            boolean post = side && mid > w[1] && mid < w[2], doorway = side && mid < w[2] && far == 0;
            for (int j = 0; j + 1 < rows.length; j++) for (int f = 0; f < 2; f++) {
                V p = g[i][j], q = g[i + 1][j], r = g[i + 1][j + 1], t = g[i][j + 1];
                if (f == 1) { p = p.flip(); q = q.flip(); r = r.flip(); t = t.flip(); }
                boolean pane = glass && j > 0 && j + 2 < rows.length;
                now = pane ? front ? SCREEN : back ? BACKLIGHT : mid < w[1] ? f == 0 ? PANE_DL : PANE_DR : f == 0 ? PANE_L : PANE_R : doorway && !post ? f == 0 ? DOOR_L : DOOR_R : BODY;
                if (pane) {
                    double k = -.012;
                    quad(GLASS, p.lift(k).tone(j == rows.length - 3 ? .75 : 1), q.lift(k).tone(j == rows.length - 3 ? .75 : 1), r.lift(k).tone(j == rows.length - 3 ? .75 : 1), t.lift(k).tone(j == rows.length - 3 ? .75 : 1));
                } else {
                    boolean dark = post || glass && j == 0;
                    double tn = j + 2 == rows.length ? 1.06 : 1;
                    quad(dark ? BLACK : PAINT, p.tone(tn), q.tone(tn), r.tone(tn), t.tone(tn));
                }
            }
        }
        // The rubber round each pane, and the light across it, drawn as a hand would.
        if (far == 0) {
            int last = rows.length - 1, m = fx.length;
            double[] fr = {0, fx.length - 3};
            frame(g, rows, 0, m - 3, last, true);
            int a0 = m, a1 = m + ss.indexOf(w[1]), b0 = m + ss.indexOf(w[2]), b1 = m + ss.size() - 1;
            now = DOOR_L; frame(g, rows, a0, a1, last, false);
            now = BODY;
            if (b1 > b0) frame(g, rows, b0, b1, last, false);
            frame(g, rows, g.length - 1, g.length - m + 2, last, true);
            now = SCREEN; streak(g, rows, 1.0, 2.2, false); streak(g, rows, 2.5, 2.75, false);
            now = PANE_DL; streak(g, rows, a0 + .8, a0 + 1.7, true);
            if (b1 > b0) { now = PANE_L; streak(g, rows, b0 + .7, b0 + 1.9, true); }
            now = BODY;
        }
        // The shoulder between the skin and the foot of the glass.
        boolean boot = s.rwTop - s.rwBase > .3;
        double ka = beside(s.wsBase), kb = boot ? beside(s.rwBase) : around;
        int q = far == 0 ? 24 : 8;
        int i0 = fx.length - 1, i1 = boot ? g.length - fx.length : g.length - 1;
        V[] foot = new V[i1 - i0 + 1];
        System.arraycopy(footLine, i0, foot, 0, foot.length);
        V[] out = rim(ka, kb, 60);
        V wa = null, wb = null;
        for (int i = 0; i <= q; i++) {
            double[] f = near(foot, i / (double) q), o = near(out, i / (double) q);
            V a = v(f[0], f[1] + .012, f[2]).facing(.25, 1, 0), b = v(o[0], o[1], o[2]).facing(.6, 1, 0);
            if (wa != null) both(PAINT, wa.tone(1.12), a.tone(1.12), b.tone(1.12), wb.tone(1.12));
            wa = a;
            wb = b;
        }
        // The roof: rolled over at the edge, then nearly flat.
        int m = fx.length;
        V[] roofF = new V[m], roofB = new V[m], roofL = new V[g.length - 2 * m + 2];
        for (int i = 0; i < m; i++) { roofF[i] = roofLine[i]; roofB[i] = roofLine[g.length - 1 - i]; }
        System.arraycopy(roofLine, m - 1, roofL, 0, roofL.length);
        double[] as = far == 0 ? new double[] {0, .025, .07, .2, .35, .5, .65, .8, .93, .975, 1} : new double[] {0, .07, .5, .93, 1}, bs = far == 0 ? new double[] {0, .025, .07, .25, .5, .75, .93, .975, 1} : new double[] {0, .07, .5, .93, 1};
        V[][] h = sheet(mirrored(roofF), mirrored(roofB), roofL, flipped(roofL), as, bs, 0);
        for (int i = 0; i < as.length; i++) for (int j = 0; j < bs.length; j++) {
            double e = Math.min(Math.min(as[i], 1 - as[i]) * 2 * s.top, Math.min(bs[j], 1 - bs[j]) * (s.wsTop - s.rwTop)), t = Math.min(1, e / .14), u = 2 * as[i] - 1;
            h[i][j] = v(h[i][j].x, h[i][j].y + lip * .8 * Math.sqrt(1 - (1 - t) * (1 - t)) + lip * .35 * (1 - u * u) * t, h[i][j].z);
        }
        smooth(h, .5);
        for (int i = 0; i + 1 < as.length; i++) for (int j = 0; j + 1 < bs.length; j++) quad(PAINT, h[i][j].tone(1.05), h[i + 1][j].tone(1.05), h[i + 1][j + 1].tone(1.05), h[i][j + 1].tone(1.05));
        // The lining under it.
        double y = s.roof - lip - .02;
        quad(SEAT, v(-s.top + .03, y, s.wsTop).facing(0, -1, 0), v(s.top - .03, y, s.wsTop).facing(0, -1, 0), v(s.top - .03, y, s.rwTop).facing(0, -1, 0), v(-s.top + .03, y, s.rwTop).facing(0, -1, 0));
    }

    private static double[] near(V[] p, double t) { // (by how far along it really is, not by which point)
        double[] d = new double[p.length];
        for (int i = 1; i < p.length; i++) d[i] = d[i - 1] + Math.sqrt(Math.pow(p[i].x - p[i - 1].x, 2) + Math.pow(p[i].z - p[i - 1].z, 2));
        double k = t * d[p.length - 1];
        int i = 1;
        while (i < p.length - 1 && d[i] < k) i++;
        double f = d[i] - d[i - 1] < 1e-9 ? 0 : (k - d[i - 1]) / (d[i] - d[i - 1]);
        V a = p[i - 1], b = p[i];
        return new double[] {a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f, a.z + (b.z - a.z) * f};
    }

    private void frame(V[][] g, double[] rows, int a, int b, int last, boolean open) {
        int d = a <= b ? 1 : -1;
        List<V> p = new ArrayList<>();
        for (int i = a; i != b + d; i += d) p.add(g[i][1].lift(.004));
        for (int j = 1; j <= last - 1; j++) if (j > 1) p.add(g[b][j].lift(.004));
        List<V> t = new ArrayList<>();
        for (int i = b; i != a - d; i -= d) t.add(g[i][last - 1].lift(.004));
        if (!open) for (int j = last - 1; j >= 1; j--) t.add(g[a][j].lift(.004));
        for (List<V> l : List.of(p, t)) {
            V[] k = l.toArray(new V[0]), f = flipped(k);
            int was = now;
            gap(k, .009, BLACK);
            if (now == DOOR_L) now = DOOR_R;
            gap(f, .009, BLACK);
            now = was;
        }
    }

    /** A slanting streak of light across a pane, from one column's place to another's. */
    private void streak(V[][] g, double[] rows, double a, double b, boolean two) {
        int top = rows.length - 2;
        for (int f = 0; f < (two ? 2 : 1); f++) {
            if (f == 1) now = now == PANE_DL ? PANE_DR : PANE_R;
            for (int j = 1; j < top; j++) {
                double u0 = (j - 1.0) / (top - 1), u1 = (double) j / (top - 1), d = .7;
                V p = row(g, j, a + d * (1 - u0)), q = row(g, j, b + d * (1 - u0)), r = row(g, j + 1, b + d * (1 - u1)), t = row(g, j + 1, a + d * (1 - u1));
                if (f == 1) { p = p.flip(); q = q.flip(); r = r.flip(); t = t.flip(); }
                quad(SHINE, p, q, r, t);
            }
        }
    }

    private static V row(V[][] g, int j, double i) {
        int k = Math.max(0, Math.min(g.length - 2, (int) i));
        return mix(g[k][j], g[k + 1][j], i - k).lift(-.004);
    }

    // ---- inside ----

    private void inside() {
        double x = s.w - .13, y0 = s.sill + .08, y1 = s.deck(0) - .06, zf = s.wsBase - .02, zb = Math.max(s.rwBase, s.back) + .08;
        V f = v(0, 0, 0);
        quad(DARK, flat(v(-x, y0, zf), f), flat(v(x, y0, zf), f), flat(v(x, y0, zb), f), flat(v(-x, y0, zb), f));
        both(DARK, v(x, y0, zf).facing(-1, 0, 0), v(x, y0, zb).facing(-1, 0, 0), v(x, y1, zb).facing(-1, 0, 0), v(x, y1, zf).facing(-1, 0, 0));
        quad(DARK, v(-x, y0, zb).facing(0, 0, 1), v(x, y0, zb).facing(0, 0, 1), v(x, y1, zb).facing(0, 0, 1), v(-x, y1, zb).facing(0, 0, 1));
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
    public double seatZ() { return s.wsTop - (s.bed || s.name.equals("van") ? .28 : .34); }
    public double seatY() { return s.sill + (s.roof - s.sill > 1.35 ? .42 : s.wild ? .16 : .24); }
    public static final double SEAT_X = -.34;
    public double[] helm() { return new double[] {SEAT_X, seatY() + .33, seatZ() + .4}; }

    private void seat(double x, double z) {
        double y = seatY();
        box(SEAT, x, y - .07, z + .04, .23, .08, .25, .04, 1);
        box(SEAT, x, y + .24, z - .2, .22, .29, .06, .04, .92);
        box(SEAT, x, y + .6, z - .22, .11, .07, .045, .03, .85);
    }

    // ---- lying on the skin ----

    /** A patch with round corners on the skin, middle at (k, y): a dark rim, then the thing itself standing a little proud. */
    private void patch(int what, double k, double y, double hk, double hy, double lift, double rim, boolean mirror) {
        for (int pass = rim > 0 ? 0 : 1; pass < 2; pass++) {
            double a = hk + (pass == 0 ? rim : 0), b = hy + (pass == 0 ? rim : 0), up = pass == 0 ? lift * .5 : lift;
            int q = 20;
            V mid = skin(k, y).lift(up + (pass == 1 ? .012 : 0)), was = null, wasIn = null;
            for (int i = 0; i <= q; i++) {
                double t = Math.PI * 2 * i / q, c = Math.cos(t), sn = Math.sin(t), px = Math.signum(c) * Math.pow(Math.abs(c), .38), py = Math.signum(sn) * Math.pow(Math.abs(sn), .38);
                V e = skin(k + a * px, y + b * py).lift(up), in = skin(k + a * px * .6, y + b * py * .6).lift(up + (pass == 1 ? .009 : 0));
                if (was != null) {
                    int m = pass == 0 ? BLACK : what;
                    V[] o = {was, e, in, wasIn}, o2 = {wasIn, in, mid, mid};
                    for (V[] w : new V[][] {o, o2}) {
                        double tone = pass == 0 ? 1 : w == o ? .9 : 1.1;
                        quad(m, w[0].tone(tone), w[1].tone(tone), w[2].tone(tone), w[3].tone(tone));
                        if (mirror) quad(m, w[0].flip().tone(tone), w[1].flip().tone(tone), w[2].flip().tone(tone), w[3].flip().tone(tone));
                    }
                }
                was = e;
                wasIn = in;
            }
        }
    }

    private void seam(double... kz) { // z, height as a share, ... down the side
        List<V> p = new ArrayList<>();
        for (int i = 0; i + 3 < kz.length; i += 2) for (int j = 0; j <= 14; j++) {
            double z = kz[i] + (kz[i + 2] - kz[i]) * j / 14, t = kz[i + 1] + (kz[i + 3] - kz[i + 1]) * j / 14, k = beside(z), y = s.sill + (s.deck(z) - s.sill) * t;
            p.add(skin(k, Math.max(y, arch(z) + .01)).lift(.004));
        }
        V[] a = p.toArray(new V[0]);
        gap(a, .0065, BLACK);
        gap(flipped(a), .0065, BLACK);
    }

    /** A plate flat against the nose or the tail, its picture from the sheet (its place on it in shares: u0, v0, u1, v1). */
    private void plate(int what, boolean nose, double x, double y, double hx, double hy, double u0, double v0, double u1, double v1) {
        double f = nose ? 1 : -1, z = f * 9;
        for (double[] c : new double[][] {{x - hx, y - hy}, {x + hx, y - hy}, {x - hx, y + hy}, {x + hx, y + hy}, {x, y}}) { V q = skin(nose ? Math.abs(c[0]) : around - Math.abs(c[0]), c[1]); z = nose ? Math.max(z * (z == 9 ? -1 : 1), q.z) : Math.min(z * (z == -9 ? -1 : 1), q.z); }
        z += f * .014;
        V a = v(x + f * hx, y + hy, z).facing(0, .1, f).uv(u0, v0), b = v(x - f * hx, y + hy, z).facing(0, .1, f).uv(u1, v0), c = v(x - f * hx, y - hy, z).facing(0, .1, f).uv(u1, v1), d = v(x + f * hx, y - hy, z).facing(0, .1, f).uv(u0, v1);
        box(BLACK, x, y, z - f * .012, hx + .012, hy + .012, .008, 0, 1);
        quad(what, a, b, c, d);
    }

    private void details() {
        now = BODY;
        double top = s.deck(s.l - .1), nose = s.sill + (top - s.sill), band = s.sill + (nose - s.sill) * .67, h = (nose - s.sill);
        boolean box = s.bed || s.name.equals("van");
        // The face: lamps, grille, the lower mouth, the plate.
        if (s.wild) {
            for (int i = 0; i < 2; i++) patch(HEAD, .46 + i * .17, band, .07, .05, .012, .012, true);
            patch(BLACK, 0, band, .36, .055, .006, 0, false);
            for (int i = -4; i <= 4; i++) box(CHROME, i * .08, band, s.l - .055, .008, .05, .01, 0, 1);
            patch(AMBER, .52, s.sill + h * .3, .1, .028, .01, .008, true);
        } else if (box) {
            patch(HEAD, noseEnd - .02, s.sill + h * .62, .12, .085, .014, .014, true);
            patch(AMBER, noseEnd + .19, s.sill + h * .62, .05, .07, .012, .01, true);
            patch(DARK, 0, s.sill + h * .62, .2, .05, .006, 0, false);
            box(CHROME, 0, s.sill + h * .62, s.l - .045, .05, .022, .012, .006, 1);
            patch(BLACK, 0, s.sill + h * .26, .3, .045, .005, 0, false);
        } else if (s.name.equals("kei")) { // (round eyes and a small mouth)
            patch(HEAD, noseEnd + .03, band + .005, .105, .09, .018, .014, true);
            patch(AMBER, noseEnd + .2, band - .02, .045, .05, .012, .008, true);
            patch(DARK, 0, band - .02, .2, .035, .006, .008, false);
            box(CHROME, 0, band + .035, s.l - .055, .035, .02, .012, .006, 1);
            patch(BLACK, 0, s.sill + h * .26, .26, .05, .005, 0, false);
        } else {
            patch(HEAD, noseEnd - .02, band, .17, .062, .014, .014, true);
            patch(AMBER, noseEnd + .23, band, .055, .056, .012, .01, true);
            patch(BLACK, 0, band, .25, .062, .006, .012, false);
            for (int i = -1; i <= 1; i++) box(CHROME, 0, band + i * .034, s.l - .052, .24, .007, .012, 0, .9);
            box(CHROME, 0, band, s.l - .043, .03, .03, .012, .008, 1.05);
            patch(BLACK, 0, s.sill + h * .2, .42, .035, .005, 0, false);
        }
        plate(PLATE, true, 0, s.sill + h * (s.wild ? .34 : .34), .165, .083, 72 / 256.0, 0, 8 / 256.0, 32 / 256.0);
        // The bumpers' step, all round each end.
        // The tail.
        double tb = s.deck(s.back) , th = tb - s.sill;
        if (!s.bed) {
            boolean tall = !(s.rwTop - s.rwBase > .3);
            double k = tailStart + (tall ? -.03 : .1), y = s.sill + th * (tall ? .74 : .68);
            patch(TAIL, k, y, tall ? .055 : .15, tall ? .12 : .06, .014, .012, true);
            patch(AMBER, tall ? k : k + .21, tall ? y - .17 : y, tall ? .055 : .05, tall ? .045 : .056, .013, .01, true);
            patch(WHITE, tall ? k : k + .305, tall ? y - .245 : y, tall ? .05 : .035, tall ? .025 : .05, .012, .008, true);
            plate(PLATE, false, 0, s.sill + th * (tall ? .56 : .66), .165, .083, 72 / 256.0, 0, 8 / 256.0, 32 / 256.0);
            box(CHROME, 0, s.sill + th * (tall ? .56 : .66) + .105, s.back + .03, .12, .012, .02, .004, .95);
            patch(BLACK, around, s.sill + th * .25, .3, .03, .005, 0, true);
            bar(STEEL, new double[] {.42, s.sill + .02, s.back + .3}, new double[] {.42, s.sill, s.back - .02}, .028, .032, 8);
            if (tall) for (int f = -1; f <= 1; f += 2) { // the tailgate's own gap
                V[] p = new V[12];
                for (int i = 0; i < 12; i++) p[i] = skin(tailStart + .1, s.sill + th * (.5 + .49 * i / 11)).lift(.004);
                gap(f < 0 ? flipped(p) : p, .0065, BLACK);
            }
        }
        // The side: the doors, their handles, the strip along them, the filler.
        double[] d = s.doors;
        now = DOOR_L;
        seam(d[0], .99, d[0] - .02, .5, d[0], .12);
        seam(d[1], .99, d[1], .12);
        seam(d[0], .12, d[1], .12);
        now = BODY;
        if (d[2] < d[1] - .1) {
            seam(d[1] - .02, .12, Math.max(d[2], s.rear + s.r + .09), .12);
            if (box) seam(d[2], .99, d[2], .12);
            else seam(d[2], .99, d[2], .66, s.rear + s.r + .08, .3, s.rear + s.r + .08, .12);
        }
        for (int i = 0; i < (d[2] < d[1] - .1 ? 2 : 1); i++) {
            double z = i == 0 ? d[1] + .13 : box ? d[1] - .16 : d[2] + .13;
            V q = skin(beside(z), s.sill + (s.deck(z) - s.sill) * .78);
            for (int f = -1; f <= 1; f += 2) {
                now = i > 0 ? BODY : f > 0 ? DOOR_L : DOOR_R;
                box(BLACK, f * (q.x - .001), q.y - .012, z, .006, .02, .062, 0, 1);
                box(s.wild || s.name.equals("kei") || box ? PAINT : CHROME, f * (q.x + .016), q.y + .004, z, .01, .012, .07, .005, 1.12);
            }
        }
        now = BODY;
        if (box) { // the rail its door slides on
            for (int f = -1; f <= 1; f += 2) if (!s.bed) { double z = (d[2] + s.back) / 2 + .12; V q = skin(beside(z), s.sill + (s.deck(z) - s.sill) * .72); box(BLACK, f * (q.x + .003), q.y, z, .005, .012, .26, 0, 1); }
        }
        if (!s.bed) { double z = s.rear - .1; patch(PAINT, beside(z) + .1, s.sill + (s.deck(z) - s.sill) * .78, .055, .055, .003, .006, false); }
        // Mirrors: out on the doors, or away along the wings.
        double mz = s.taxi || s.wild && false ? s.front + .05 : d[0] - .07;
        for (int f = -1; f <= 1; f += 2) {
            now = f > 0 ? MIRROR_L : MIRROR_R;
            double y = s.taxi ? s.deck(mz) + .02 : s.deck(mz) + .08, x = s.taxi ? s.w - .14 : s.foot + .02;
            if (s.taxi) {
                bar(BLACK, new double[] {f * x, y - .03, mz}, new double[] {f * (x + .05), y + .11, mz + .01}, .012, .01, 5);
                box(CHROME, f * (x + .07), y + .15, mz + .01, .065, .05, .025, .02, 1);
                quad(LENS, v(f * (x + .02), y + .115, mz - .017).facing(0, 0, -1), v(f * (x + .12), y + .115, mz - .017).facing(0, 0, -1), v(f * (x + .12), y + .185, mz - .017).facing(0, 0, -1), v(f * (x + .02), y + .185, mz - .017).facing(0, 0, -1));
            } else {
                box(BLACK, f * (x + .03), y - .02, mz, .05, .02, .025, .008, 1);
                box(PAINT, f * (x + .13), y + .02, mz, .075, box ? .085 : .055, .035, .025, 1.05);
                double hy = box ? .068 : .04;
                quad(LENS, v(f * (x + .075), y + .02 - hy, mz - .037).facing(0, 0, -1), v(f * (x + .185), y + .02 - hy, mz - .037).facing(0, 0, -1), v(f * (x + .185), y + .02 + hy, mz - .037).facing(0, 0, -1), v(f * (x + .075), y + .02 + hy, mz - .037).facing(0, 0, -1));
            }
        }
        now = SCREEN; // wipers, at rest along the foot of the glass (they go when it does)
        for (int i = 0; i < 2; i++) {
            double x0 = i == 0 ? .12 : -.42 * s.foot / .75, x1 = x0 + .46 * s.foot / .75;
            bar(BLACK, screen(x0, .02, .02), screen(x1, .15, .018), .008, .006, 4);
            bar(BLACK, screen(x0 - .06, .1, .012), screen(x1 + .02, .16, .012), .006, .006, 4);
        }
        now = BODY;
        // The aerial, folded back along the pillar.
        if (!s.wild) bar(BLACK, new double[] {s.top - .1, s.roof - .015, s.wsTop - .08}, new double[] {s.top - .16, s.roof + .2, s.wsTop - .5}, .006, .004, 4);
        if (s.taxi) {
            double z = s.wsTop - .3, y = s.roof + .08;
            box(DARK, 0, s.roof + .005, z, .2, .02, .07, .01, 1);
            box(SIGN, 0, y, z, .19, .055, .055, .02, 1);
            for (int f = -1; f <= 1; f += 2) {
                double zz = z + f * .0565;
                quad(SIGN, v(f * .16, y + .04, zz).facing(0, 0, f).uv(72 / 256.0, 40 / 256.0), v(-f * .16, y + .04, zz).facing(0, 0, f).uv(8 / 256.0, 40 / 256.0), v(-f * .16, y - .04, zz).facing(0, 0, f).uv(8 / 256.0, 56 / 256.0), v(f * .16, y - .04, zz).facing(0, 0, f).uv(72 / 256.0, 56 / 256.0));
            }
        }
    }

    /** A place on the windscreen: that far across, that far up it, standing off it a little. */
    private double[] screen(double x, double t, double off) {
        double u = x / s.foot, z0 = s.wsBase + .1 * (1 - u * u), y0 = s.deck(z0) - .015, z1 = s.wsTop + .06 * (1 - u * u), y1 = s.roof - .055, dy = y1 - y0, dz = z1 - z0, l = Math.hypot(dy, dz);
        return new double[] {x * (1 + (s.top / s.foot - 1) * t), y0 + dy * t - dz / l * (off + .02), z0 + dz * t + dy / l * (off + .02)};
    }

    // ---- the truck's bed ----

    private void bed() {
        now = BODY;
        double z0 = -s.l, z1 = s.back - .04, zm = (z0 + z1) / 2, hz = (z1 - z0) / 2, w = s.w - .005;
        box(DARK, 0, .5, zm + .02, .3, .07, hz, .01, 1); // the frame
        box(PAINT, 0, .62, zm, w, .04, hz, .012, .86);
        for (int i = -4; i <= 4; i++) box(STEEL, i * .15, .665, zm, .045, .006, hz - .05, 0, .82);
        for (int f = -1; f <= 1; f += 2) {
            box(PAINT, f * (w - .02), .8, zm, .02, .14, hz, .01, 1);
            for (int i = 0; i < 4; i++) box(PAINT, f * (w + .004), .79, z0 + .2 + i * (hz * 2 - .4) / 3, .008, .11, .03, .004, .84);
            box(PAINT, f * (w + .002), .925, zm, .026, .016, hz + .01, .006, 1.1);
            box(STEEL, f * (w + .012), .72, z1 - .1, .012, .05, .025, .006, 1);
            box(BLACK, f * (w - .12), .36, s.rear + .42, .1, .13, .008, 0, 1); // mudflaps and the guard over the wheel
            box(BLACK, f * (w - .12), .575, s.rear, .11, .008, .36, 0, 1);
            box(DARK, f * (w - .1), .4, .02, .09, .09, .2, .02, .9);
        }
        box(PAINT, 0, .8, z0 + .02, w - .03, .14, .02, .01, 1);
        box(PAINT, 0, .925, z0 + .02, w, .016, .026, .006, 1.1);
        for (int i = -1; i <= 1; i++) box(PAINT, i * .45, .79, z0 - .004, .03, .11, .008, .004, .84);
        // The guard that keeps the load off the cab.
        for (int f = -1; f <= 1; f += 2) bar(PAINT, new double[] {f * .6, .66, z1 - .02}, new double[] {f * .6, 1.62, z1 - .02}, .02, .02, 6);
        for (int i = 0; i < 3; i++) bar(PAINT, new double[] {-.6, 1.12 + i * .25, z1 - .02}, new double[] {.6, 1.12 + i * .25, z1 - .02}, .015, .015, 6);
        // Behind: the bar with its lamps and the plate.
        box(DARK, 0, .46, z0 + .06, w - .04, .06, .03, .01, .9);
        if (far > 1) return;
        for (int f = -1; f <= 1; f += 2) {
            box(TAIL, f * (w - .13), .46, z0 + .025, .07, .042, .012, .008, 1);
            box(AMBER, f * (w - .25), .46, z0 + .025, .04, .042, .012, .008, 1);
            box(WHITE, f * (w - .325), .46, z0 + .025, .025, .042, .012, .008, 1);
        }
        V a = v(-.165, .5, z0 - .012).facing(0, 0, -1).uv(72 / 256.0, 0), b = v(.165, .5, z0 - .012).facing(0, 0, -1).uv(8 / 256.0, 0), c = v(.165, .335, z0 - .012).facing(0, 0, -1).uv(8 / 256.0, 32 / 256.0), d = v(-.165, .335, z0 - .012).facing(0, 0, -1).uv(72 / 256.0, 32 / 256.0);
        box(BLACK, 0, .418, z0, .177, .095, .008, 0, 1);
        quad(PLATE, a, b, c, d);
    }

    // ---- the show car ----

    private void wild() {
        now = BODY;
        double l = s.l;
        // The shovel: a long flat lip run out along the road, turned up at its ends.
        double[][] lip = {{0, l + .42, .16}, {.5, l + .4, .16}, {.86, l + .3, .2}, {.93, l + .02, .3}};
        for (int i = 0; i + 1 < lip.length; i++) {
            double[] p = lip[i], q = lip[i + 1];
            double xa = Math.min(p[0], .74), xb = Math.min(q[0], .8);
            both(PAINT, v(p[0], p[2], p[1]).facing(0, 1, .3).tone(1.05), v(q[0], q[2], q[1]).facing(.2, 1, .3).tone(1.05), v(xb, .36, l - .12).facing(.2, 1, .4), v(xa, .36, l - .08).facing(0, 1, .4));
            both(BLACK, v(p[0], p[2] - .05, p[1] - .01).facing(0, -1, 0), v(q[0], q[2] - .05, q[1] - .01).facing(0, -1, 0), v(xb, .1, l - .2).facing(0, -1, 0), v(xa, .1, l - .2).facing(0, -1, 0));
            both(PAINT, v(p[0], p[2], p[1]).facing(.1, 0, 1).tone(1.18), v(q[0], q[2], q[1]).facing(.4, 0, 1).tone(1.18), v(q[0], q[2] - .05, q[1] - .01).facing(.4, 0, 1).tone(.8), v(p[0], p[2] - .05, p[1] - .01).facing(.1, 0, 1).tone(.8));
        }
        // Boxed-out wings over the wheels.
        for (int w = 0; w < 2; w++) {
            double zw = w == 0 ? s.front : s.rear, a = .52, x = .95, y1 = s.deck(zw) - .1;
            double[][] p = {{zw + a, .14}, {zw + a * .72, y1 - .04}, {zw + a * .5, y1}, {zw - a * .5, y1}, {zw - a * .8, y1 - .05}, {zw - a, .14}}, h = {{zw + .36, .14}, {zw + .32, .42}, {zw + .16, .59}, {zw - .16, .59}, {zw - .32, .42}, {zw - .36, .14}};
            for (int i = 0; i + 1 < p.length; i++) {
                both(PAINT, v(x, p[i][1], p[i][0]).facing(1, .1, 0), v(x, p[i + 1][1], p[i + 1][0]).facing(1, .1, 0), v(x, h[i + 1][1], h[i + 1][0]).facing(1, .1, 0).tone(.92), v(x, h[i][1], h[i][0]).facing(1, .1, 0).tone(.92));
                double ny = i == 0 ? .3 : i == 4 ? .3 : 1, nz = i < 2 ? 1 : i > 2 ? -1 : 0;
                both(PAINT, v(x, p[i][1], p[i][0]).facing(.2, ny, nz).tone(1.12), v(x, p[i + 1][1], p[i + 1][0]).facing(.2, ny, nz).tone(1.12), v(s.w - .12, p[i + 1][1] + .05, p[i + 1][0]).facing(.2, ny, nz), v(s.w - .12, p[i][1] + .05, p[i][0]).facing(.2, ny, nz));
                both(BLACK, v(x, h[i][1], h[i][0]).facing(0, -1, 0), v(x, h[i + 1][1], h[i + 1][0]).facing(0, -1, 0), v(.6, h[i + 1][1], h[i + 1][0]).facing(0, -1, 0), v(.6, h[i][1], h[i][0]).facing(0, -1, 0));
            }
            if (far < 2) for (int i = 0; i < 4; i++) for (int f = -1; f <= 1; f += 2) box(STEEL, f * (x + .003), .3 + (i % 2) * .22, zw + (i < 2 ? .42 : -.42) * (i % 2 == 0 ? 1 : .86), .006, .012, .012, 0, 1);
        }
        // Side skirts between them.
        both(PAINT, v(.93, .1, s.front - .5).facing(1, .2, 0).tone(.95), v(.93, .1, s.rear + .5).facing(1, .2, 0).tone(.95), v(s.w - .02, .3, s.rear + .5).facing(1, .5, 0).tone(1.05), v(s.w - .02, .3, s.front - .5).facing(1, .5, 0).tone(1.05));
        // The scoops on the bonnet.
        now = far == 0 ? BONNET : BODY;
        for (int i = 0; i < 2; i++) {
            double x = i == 0 ? .3 : .12, z1 = 1.95 - i * .25, z0 = 1.1, y1 = s.deck(z1) + .03, y0 = s.deck(z0) + .16;
            both(PAINT, v(0, y1 + .01, z1).tone(1.1), v(x * .7, y1, z1).tone(1.1), v(x, y0, z0).tone(1.1), v(0, y0 + .01, z0).tone(1.1));
            both(PAINT, v(x * .7, y1, z1).facing(1, .4, 0).tone(.9), v(x, y0, z0).facing(1, .4, 0).tone(.9), v(x + .03, s.deck(z0) + .02, z0).facing(1, .4, 0).tone(.9), v(x * .7, y1 - .03, z1).facing(1, .4, 0).tone(.9));
            both(BLACK, v(0, y0, z0 + .002).facing(0, 0, -1), v(x, y0, z0 + .002).facing(0, 0, -1), v(x + .03, s.deck(z0) + .01, z0 + .002).facing(0, 0, -1), v(0, s.deck(z0) + .01, z0 + .002).facing(0, 0, -1));
        }
        now = BODY;
        // The wing: two tall fins swept back off the boot, and the blade between them.
        for (int f = -1; f <= 1; f += 2) for (int in = 0; in < 2; in++) {
            double x = f * (.84 - in * .035);
            V a = v(x, .76, -l + .45), b = v(x, .78, -l + .02), c = v(f * (.86 - in * .035), 1.92, -l - .5), d = v(f * (.86 - in * .035), 1.7, -l + .1);
            double o = in == 0 ? f : -f, t = in == 0 ? 1.02 : .85;
            quad(PAINT, a.facing(o, .1, 0).tone(t), b.facing(o, .1, 0).tone(t), c.facing(o, .1, 0).tone(t), d.facing(o, .1, 0).tone(t));
        }
        for (int f = -1; f <= 1; f += 2) {
            quad(PAINT, v(f * .84, .76, -l + .45).facing(0, .3, 1).tone(1.15), v(f * .805, .76, -l + .45).facing(0, .3, 1).tone(1.15), v(f * .825, 1.7, -l + .1).facing(0, .3, 1).tone(1.15), v(f * .86, 1.7, -l + .1).facing(0, .3, 1).tone(1.15));
            quad(PAINT, v(f * .84, .78, -l + .02).facing(0, -.2, -1).tone(.8), v(f * .805, .78, -l + .02).facing(0, -.2, -1).tone(.8), v(f * .825, 1.92, -l - .5).facing(0, -.2, -1).tone(.8), v(f * .86, 1.92, -l - .5).facing(0, -.2, -1).tone(.8));
        }
        double[][] bl = {{-l + .12, 1.56}, {-l + .02, 1.6}, {-l - .2, 1.62}, {-l - .44, 1.7}};
        for (int i = 0; i + 1 < bl.length; i++) {
            both(PAINT, v(0, bl[i][1], bl[i][0]).facing(0, 1, .15).tone(1.1), v(.83, bl[i][1], bl[i][0]).facing(0, 1, .15).tone(1.1), v(.83, bl[i + 1][1], bl[i + 1][0]).facing(0, 1, .15).tone(1.1), v(0, bl[i + 1][1], bl[i + 1][0]).facing(0, 1, .15).tone(1.1));
            both(PAINT, v(0, bl[i][1] - .035, bl[i][0]).facing(0, -1, 0).tone(.8), v(.83, bl[i][1] - .035, bl[i][0]).facing(0, -1, 0).tone(.8), v(.83, bl[i + 1][1] - .035, bl[i + 1][0]).facing(0, -1, 0).tone(.8), v(0, bl[i + 1][1] - .035, bl[i + 1][0]).facing(0, -1, 0).tone(.8));
        }
        both(PAINT, v(0, 1.56, -l + .12).facing(0, 0, 1).tone(1.2), v(.83, 1.56, -l + .12).facing(0, 0, 1).tone(1.2), v(.83, 1.525, -l + .12).facing(0, 0, 1).tone(.9), v(0, 1.525, -l + .12).facing(0, 0, 1).tone(.9));
        both(PAINT, v(0, 1.7, -l - .44).facing(0, 0, -1).tone(1), v(.83, 1.7, -l - .44).facing(0, 0, -1).tone(1), v(.83, 1.665, -l - .44).facing(0, 0, -1).tone(.9), v(0, 1.665, -l - .44).facing(0, 0, -1).tone(.9));
        // The pipes: out from under the back, up and away behind it, one longer than the last.
        for (int i = 0; i < 4; i++) {
            double x = -.62 + i * .1, y = .2, z = -l + .1, up = .62 + i * .2, out = .5 + i * .06;
            bar(CHROME, new double[] {x, y, z}, new double[] {x, y + .02, -l - .16}, .032, .032, 8);
            bar(CHROME, new double[] {x, y + .02, -l - .16}, new double[] {x, y + up, -l - out}, .032, .032, 8);
            bar(CHROME, new double[] {x, y + up, -l - out}, new double[] {x, y + up + .16, -l - out - .24}, .036, .052, 8);
        }
        if (far == 0) { // the band across the top of the glass
            now = SCREEN;
            V p = null, q = null;
            for (int i = -8; i <= 8; i++) {
                double x = i / 8.0 * s.foot * .9, u = (i + 8) / 16.0;
                double[] a = screen(x, .86, -.012), b = screen(x, .66, -.012);
                V c = v(a[0], a[1], a[2]).facing(0, .6, .8).uv((8 + 120 * u) / 256, 64 / 256.0), d = v(b[0], b[1], b[2]).facing(0, .6, .8).uv((8 + 120 * u) / 256, 80 / 256.0);
                if (p != null) quad(SIGN, p, c, d, q);
                p = c;
                q = d;
            }
            now = BODY;
        }
    }

    // ---- a wheel, about its own middle, its face to +x ----

    private void wheel() {
        now = WHEEL;
        double r = s.r, h = s.tyre / 2, rim = s.wild ? .2 : r * .66;
        int q = far == 0 ? 20 : far == 1 ? 12 : 8, spokes = s.wild ? 5 : s.bed || s.name.equals("van") ? 8 : 5;
        double[][] p = {{rim, -h}, {r - .025, -h}, {r, -h + .03}, {r, h - .03}, {r - .025, h}, {rim, h - .004}};
        for (int i = 0; i < q; i++) {
            double a = Math.PI * 2 * i / q, b = Math.PI * 2 * (i + 1) / q;
            for (int j = 0; j + 1 < p.length; j++) {
                double nr = j == 0 || j == 4 ? 0 : 1, nx = j < 2 ? -1 : j > 2 ? 1 : 0;
                quad(RUBBER, turn(p[j], a, nr, nx), turn(p[j], b, nr, nx), turn(p[j + 1], b, nr, nx), turn(p[j + 1], a, nr, nx));
            }
            quad(BLACK, turn(new double[] {rim, -h + .01}, a, 0, -1), turn(new double[] {rim, -h + .01}, b, 0, -1), turn(new double[] {0, -h + .01}, b, 0, -1), turn(new double[] {0, -h + .01}, b, 0, -1));
            // The rim's edge, the dish going in, and what's behind the spokes.
            double in = s.wild ? h - .13 : h - .035;
            quad(CHROME, turn(new double[] {rim, h - .004}, a, .3, 1), turn(new double[] {rim, h - .004}, b, .3, 1), turn(new double[] {rim - .02, h}, b, .3, 1), turn(new double[] {rim - .02, h}, a, .3, 1));
            quad(STEEL, turn(new double[] {rim - .02, h}, a, -1, .4), turn(new double[] {rim - .02, h}, b, -1, .4), turn(new double[] {rim - .035, in - .01}, b, -1, .4), turn(new double[] {rim - .035, in - .01}, a, -1, .4));
            quad(BLACK, turn(new double[] {rim - .035, in - .01}, a, 0, 1), turn(new double[] {rim - .035, in - .01}, b, 0, 1), turn(new double[] {0, in - .01}, b, 0, 1), turn(new double[] {0, in - .01}, b, 0, 1));
        }
        double in = s.wild ? h - .12 : h - .022;
        for (int i = 0; i < spokes; i++) {
            double a = Math.PI * 2 * i / spokes, w0 = .5 / spokes, w1 = 1.35 / spokes;
            quad(CHROME, turn(new double[] {.05, in + .012}, a - w1 * 1.4, 0, 1), turn(new double[] {.05, in + .012}, a + w1 * 1.4, 0, 1), turn(new double[] {rim - .03, in}, a + w0 + .12, 0, 1), turn(new double[] {rim - .03, in}, a - w0 - .12, 0, 1));
        }
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10, b = Math.PI * 2 * (i + 1) / 10;
            quad(CHROME, turn(new double[] {.055, in + .01}, a, .3, 1), turn(new double[] {.055, in + .01}, b, .3, 1), turn(new double[] {.03, in + .03}, b, .3, 1), turn(new double[] {.03, in + .03}, a, .3, 1));
            quad(DARK, turn(new double[] {.03, in + .03}, a, 0, 1), turn(new double[] {.03, in + .03}, b, 0, 1), turn(new double[] {0, in + .03}, b, 0, 1), turn(new double[] {0, in + .03}, b, 0, 1));
        }
        now = BODY;
    }

    private static V turn(double[] rx, double a, double nr, double nx) {
        double c = Math.cos(a), sn = Math.sin(a);
        return v(rx[1], rx[0] * c, rx[0] * sn).facing(nx, nr * c, nr * sn);
    }

    // ---- who's driving ----

    private void driver() {
        now = DRIVER;
        double x = SEAT_X, y = seatY(), z = seatZ();
        double[] h = helm();
        box(CLOTH, x, y + .24, z - .05, .17, .24, .1, .05, 1);
        box(SKIN, x, y + .52, z - .03, .045, .05, .045, .01, .9);
        box(SKIN, x, y + .66, z + .01, .105, .12, .11, .04, 1);
        box(HAIR, x, y + .73, z - .02, .118, .075, .125, .045, 1);
        box(HAIR, x, y + .64, z - .085, .115, .12, .06, .035, .9);
        for (int f = -1; f <= 1; f += 2) {
            box(BLACK, x + f * .045, y + .665, z + .122, .016, .02, .002, 0, 1);
            double[] sh = {x + f * .19, y + .4, z - .03}, el = {x + f * .22, y + .2, z + .15}, ha = {x + f * .14, h[1] + .03, h[2] - .02};
            bar(CLOTH, sh, el, .055, .048, 6);
            bar(CLOTH, el, ha, .048, .038, 6);
            box(SKIN, ha[0], ha[1], ha[2], .035, .04, .04, .012, 1);
            bar(DARK, new double[] {x + f * .09, y + .06, z + .02}, new double[] {x + f * .1, y + .08, z + .42}, .075, .06, 6);
        }
        now = BODY;
    }

    // ---- knocked about ----

    /**
     * The same car with its dents: each {x, y, z, way in x, y, z, how deep, how wide}. The metal round it goes in, with folds in it, and is lit as
     * it then lies. What moves by itself (wheels, whoever's driving) is left alone; loose glass is the renderer's.
     */
    public CarMesh dented(List<double[]> dents) {
        if (dents.isEmpty()) return this;
        CarMesh m = new CarMesh(this);
        for (int i = 0; i < n; i++) {
            if (part[i] == WHEEL || part[i] == DRIVER || part[i] == STEER) continue;
            for (int k = 0; k < 4; k++) {
                int o = (i * 4 + k) * STRIDE;
                for (double[] d : dents) press(m.at, o, d);
            }
        }
        return m;
    }

    private static double push(double x, double y, double z, double[] d) {
        double dx = x - d[0], dy = y - d[1], dz = z - d[2], a = dx * d[3] + dy * d[4] + dz * d[5], r = Math.sqrt(dx * dx + dy * dy + dz * dz) / d[7];
        if (r >= 1 || Math.abs(a) > d[7] * .8) return 0;
        // A bowl with a flat bottom, and three folds running out of it.
        double bowl = 1 - r * r * (3 - 2 * r), fold = Math.abs(((dx * 3.1 + dy * 4.7 + dz * 2.3 + d[0] * 7) * 1.7 % 1 + 1) % 1 - .5) * 2;
        return d[6] * bowl * (.78 + .34 * fold);
    }

    private static void press(float[] at, int o, double[] d) {
        double x = at[o], y = at[o + 1], z = at[o + 2], p = push(x, y, z, d);
        if (p <= 0) return;
        double e = .01, gx = (push(x + e, y, z, d) - p) / e, gy = (push(x, y + e, z, d) - p) / e, gz = (push(x, y, z + e, d) - p) / e;
        double nx = at[o + 3], ny = at[o + 4], nz = at[o + 5], along = nx * d[3] + ny * d[4] + nz * d[5], k = along / Math.max(.35, 1 + gx * d[3] + gy * d[4] + gz * d[5]);
        nx -= gx * k; ny -= gy * k; nz -= gz * k;
        double l = Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9;
        at[o] = (float) (x + d[3] * p); at[o + 1] = (float) (y + d[4] * p); at[o + 2] = (float) (z + d[5] * p);
        at[o + 3] = (float) (nx / l); at[o + 4] = (float) (ny / l); at[o + 5] = (float) (nz / l);
        at[o + 8] *= (float) (1 - Math.min(.22, p * 1.6)); // (scuffed, and shaded in the hollow)
    }
}
