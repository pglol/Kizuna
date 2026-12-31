import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;

/** Draws a plan (plan.py writes the faces): sun, shadow, a little dark in the corners, and at night what's lit. java Draw.java faces.bin out.png */
public class Draw {
    static final int SS = 2;
    static int W, H, SM = 3072, n;
    static float[] q; // a face: 4 corners xyz, 4 uv, texture, light
    static int[][] tex; static int[] tw, th;
    static float[] z, sz, nx, ny, nz, px, py, pz; static int[] rgb; static boolean[] lit;
    static double[] E = new double[3], R = new double[3], U = new double[3], F = new double[3], L, SR, SU; static double foc, mx, my, ms;

    static double dot(double[] a, double x, double y, double w) { return a[0] * x + a[1] * y + a[2] * w; }
    static double[] norm(double x, double y, double w) { double l = Math.sqrt(x * x + y * y + w * w); return new double[] {x / l, y / l, w / l}; }
    static double[] cross(double[] a, double[] b) { return norm(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]); }

    interface Px { void at(int i, double d, double u, double v, double x, double y, double z); }

    /** One triangle: corners as (screen x, screen y, depth, 1/w) and what's carried across it. */
    static void tri(double[][] c, int w, int h, int y0, int y1, Px to) {
        double ax = c[0][0], ay = c[0][1], bx = c[1][0], by = c[1][1], cx = c[2][0], cy = c[2][1], area = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay);
        if (Math.abs(area) < 1e-9) return;
        int minY = Math.max(y0, (int) Math.floor(Math.min(ay, Math.min(by, cy)))), maxY = Math.min(y1 - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy))));
        int minX = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx)))), maxX = Math.min(w - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx))));
        for (int y = minY; y <= maxY; y++) for (int x = minX; x <= maxX; x++) {
            double X = x + .5, Y = y + .5, b = ((X - ax) * (cy - ay) - (cx - ax) * (Y - ay)) / area, g = ((bx - ax) * (Y - ay) - (X - ax) * (by - ay)) / area, a = 1 - b - g;
            if (a < -1e-7 || b < -1e-7 || g < -1e-7) continue;
            double iw = a * c[0][3] + b * c[1][3] + g * c[2][3], k0 = a * c[0][3] / iw, k1 = b * c[1][3] / iw, k2 = g * c[2][3] / iw;
            to.at(y * w + x, k0 * c[0][2] + k1 * c[1][2] + k2 * c[2][2], k0 * c[0][4] + k1 * c[1][4] + k2 * c[2][4], k0 * c[0][5] + k1 * c[1][5] + k2 * c[2][5],
                k0 * c[0][6] + k1 * c[1][6] + k2 * c[2][6], k0 * c[0][7] + k1 * c[1][7] + k2 * c[2][7], k0 * c[0][8] + k1 * c[1][8] + k2 * c[2][8]);
        }
    }

    static double[] eye(int o, int k) {
        double x = q[o + k * 3], y = q[o + k * 3 + 1], w = q[o + k * 3 + 2], dx = x - E[0], dy = y - E[1], dz = w - E[2];
        return new double[] {dot(R, dx, dy, dz), dot(U, dx, dy, dz), dot(F, dx, dy, dz), q[o + 12 + k * 2], q[o + 13 + k * 2], x, y, w};
    }

    static void face(int f, int y0, int y1, Px to) {
        int o = f * 22;
        java.util.List<double[]> in = new java.util.ArrayList<>(), out = new java.util.ArrayList<>();
        for (int k = 0; k < 4; k++) in.add(eye(o, k));
        double near = .15;
        for (int k = 0; k < 4; k++) { // (what's behind the eye is cut off)
            double[] a = in.get(k), b = in.get((k + 1) % 4);
            if (a[2] > near) out.add(a);
            if (a[2] > near != b[2] > near) { double t = (near - a[2]) / (b[2] - a[2]); double[] m = new double[8]; for (int i = 0; i < 8; i++) m[i] = a[i] + (b[i] - a[i]) * t; out.add(m); }
        }
        if (out.size() < 3) return;
        double[][] s = new double[out.size()][];
        for (int k = 0; k < s.length; k++) { double[] a = out.get(k); s[k] = new double[] {W / 2.0 + a[0] / a[2] * foc, H / 2.0 - a[1] / a[2] * foc, a[2], 1 / a[2], a[3], a[4], a[5], a[6], a[7]}; }
        for (int k = 1; k + 1 < s.length; k++) tri(new double[][] {s[0], s[k], s[k + 1]}, W, H, y0, y1, to);
    }

    static int look(int t, double u, double v) {
        int x = Math.min(tw[t] - 1, Math.max(0, (int) (u * tw[t]))), y = Math.min(th[t] - 1, Math.max(0, (int) (v * th[t])));
        return tex[t][y * tw[t] + x];
    }

    static double[] sun(double x, double y, double w) { return new double[] {(dot(SR, x, y, w) - mx) * ms + SM / 2.0, (dot(SU, x, y, w) - my) * ms + SM / 2.0, dot(L, x, y, w)}; }

    public static void main(String[] a) throws Exception {
        ByteBuffer b = ByteBuffer.wrap(Files.readAllBytes(Path.of(a[0]))).order(ByteOrder.LITTLE_ENDIAN);
        W = b.getInt() * SS; H = b.getInt() * SS; boolean night = b.getInt() == 1;
        double[] to = new double[3]; for (int i = 0; i < 3; i++) E[i] = b.getFloat(); for (int i = 0; i < 3; i++) to[i] = b.getFloat(); double fov = b.getFloat(); L = norm(b.getFloat(), b.getFloat(), b.getFloat());
        F = norm(to[0] - E[0], to[1] - E[1], to[2] - E[2]); R = cross(F, new double[] {0, 1, 0}); U = cross(R, F); foc = H / 2.0 / Math.tan(Math.toRadians(fov / 2));
        int t = b.getInt(); tex = new int[t][]; tw = new int[t]; th = new int[t];
        for (int i = 0; i < t; i++) { tw[i] = b.getInt(); th[i] = b.getInt(); tex[i] = new int[tw[i] * th[i]]; for (int k = 0; k < tex[i].length; k++) tex[i][k] = b.getInt(); }
        n = b.getInt(); q = new float[n * 22]; b.asFloatBuffer().get(q);
        int N = W * H; z = new float[N]; java.util.Arrays.fill(z, 1e9f); nx = new float[N]; ny = new float[N]; nz = new float[N]; px = new float[N]; py = new float[N]; pz = new float[N]; rgb = new int[N]; lit = new boolean[N];
        sz = new float[SM * SM]; java.util.Arrays.fill(sz, -1e9f);
        SR = cross(L, new double[] {0, 1, 0}); SU = cross(SR, L);
        double lo = 1e9, hi = -1e9, lo2 = 1e9, hi2 = -1e9;
        for (int f = 0; f < n; f++) { double x = q[f * 22], y = q[f * 22 + 1], w = q[f * 22 + 2], r = dot(SR, x, y, w), u = dot(SU, x, y, w); lo = Math.min(lo, r); hi = Math.max(hi, r); lo2 = Math.min(lo2, u); hi2 = Math.max(hi2, u); }
        mx = (lo + hi) / 2; my = (lo2 + hi2) / 2; ms = (SM - 8) / Math.max(4, Math.max(hi - lo, hi2 - lo2) + 4);
        int bands = Runtime.getRuntime().availableProcessors() / 2 + 1;
        IntStream.range(0, bands).parallel().forEach(j -> {
            int y0 = SM * j / bands, y1 = SM * (j + 1) / bands;
            for (int f = 0; f < n; f++) {
                int o = f * 22, tx = (int) q[o + 20]; double[][] s = new double[4][];
                for (int k = 0; k < 4; k++) { double[] p = sun(q[o + k * 3], q[o + k * 3 + 1], q[o + k * 3 + 2]); s[k] = new double[] {p[0], p[1], p[2], 1, q[o + 12 + k * 2], q[o + 13 + k * 2], 0, 0, 0}; }
                Px put = (i, d, u, v, x, y, w) -> { if (d > sz[i] && look(tx, u, v) >>> 24 > 128) sz[i] = (float) d; };
                tri(new double[][] {s[0], s[1], s[2]}, SM, SM, y0, y1, put); tri(new double[][] {s[0], s[2], s[3]}, SM, SM, y0, y1, put);
            }
        });
        int[] clear = new int[N]; float[] cz = new float[N]; java.util.Arrays.fill(cz, 1e9f);
        IntStream.range(0, bands).parallel().forEach(j -> {
            int y0 = H * j / bands, y1 = H * (j + 1) / bands;
            for (int f = 0; f < n; f++) {
                int o = f * 22, tx = (int) q[o + 20]; boolean on = q[o + 21] > 5;
                double[] e1 = {q[o + 3] - q[o], q[o + 4] - q[o + 1], q[o + 5] - q[o + 2]}, e2 = {q[o + 9] - q[o], q[o + 10] - q[o + 1], q[o + 11] - q[o + 2]}, m = cross(e1, e2);
                face(f, y0, y1, (i, d, u, v, x, y, w) -> {
                    int c = look(tx, u, v), al = c >>> 24;
                    if (al < 24) return;
                    if (al < 200) { if (d < cz[i]) { cz[i] = (float) d; clear[i] = c; } return; }
                    if (d >= z[i]) return;
                    z[i] = (float) d; rgb[i] = c; lit[i] = on; nx[i] = (float) m[0]; ny[i] = (float) m[1]; nz[i] = (float) m[2]; px[i] = (float) x; py[i] = (float) y; pz[i] = (float) w;
                });
            }
        });
        float[][] col = new float[3][N], glow = new float[3][(W / 8) * (H / 8)];
        IntStream.range(0, H).parallel().forEach(y -> {
            for (int x = 0; x < W; x++) {
                int i = y * W + x; double up = (double) y / H; double[] c = night ? new double[] {.06 + .10 * up, .07 + .10 * up, .17 + .16 * up} : new double[] {.36 + .42 * up, .66 + .26 * up, .93 + .04 * up};
                if (z[i] < 1e8) {
                    double fx = nx[i], fy = ny[i], fw = nz[i]; if (fx * (E[0] - px[i]) + fy * (E[1] - py[i]) + fw * (E[2] - pz[i]) < 0) { fx = -fx; fy = -fy; fw = -fw; }
                    double d = Math.max(0, fx * L[0] + fy * L[1] + fw * L[2]), in = 0;
                    if (d > 0) { double[] s = sun(px[i] + fx * .05, py[i] + fy * .05, pz[i] + fw * .05); for (int k = 0; k < 9; k++) { int sx = (int) (s[0] + (k % 3 - 1) * 1.1), sy = (int) (s[1] + (k / 3 - 1) * 1.1); if (sx >= 0 && sy >= 0 && sx < SM && sy < SM && sz[sy * SM + sx] < s[2] + .07) in += 1 / 9.0; } }
                    double occ = 0; int m = 0; // (corners a little darker)
                    for (int k = 0; k < 14; k++) { double w = k * 2.4 + (x * 7 + y * 13) % 6, r = (.12 + .9 * k / 14) * foc / z[i]; int ax = (int) (x + Math.cos(w) * r), ay = (int) (y + Math.sin(w) * r); if (ax < 0 || ay < 0 || ax >= W || ay >= H) continue; int o = ay * W + ax; m++; if (z[o] > 1e8) continue;
                        double vx = px[o] - px[i], vy = py[o] - py[i], vw = pz[o] - pz[i], l = Math.sqrt(vx * vx + vy * vy + vw * vw) + 1e-6, h = (vx * fx + vy * fy + vw * fw) / l; if (h > .12 && l < 1.6) occ += h * (1 - l / 1.6); }
                    double ao = 1 - .8 * Math.min(1, occ / Math.max(1, m) * 2.4), sky = .5 + .5 * fy;
                    double[] amb = night ? new double[] {.17 + .05 * sky, .19 + .06 * sky, .34 + .09 * sky} : new double[] {.52 + .13 * sky, .54 + .13 * sky, .64 + .11 * sky}, sn = night ? new double[] {.10, .13, .22} : new double[] {.58, .50, .36};
                    for (int k = 0; k < 3; k++) { double t0 = (rgb[i] >> (16 - 8 * k) & 255) / 255.0; c[k] = lit[i] ? t0 * (night ? 1.12 : 1.0) : t0 * (amb[k] * ao + sn[k] * d * in); }
                    double fog = Math.min(.55, Math.max(0, (z[i] - 60) / 420)); double[] far = night ? new double[] {.12, .13, .27} : new double[] {.76, .88, .96}; for (int k = 0; k < 3; k++) c[k] += (far[k] - c[k]) * fog;
                }
                if (cz[i] < z[i]) { double al = (clear[i] >>> 24) / 255.0; for (int k = 0; k < 3; k++) c[k] += ((clear[i] >> (16 - 8 * k) & 255) / 255.0 * (night ? .45 : 1) - c[k]) * al; }
                for (int k = 0; k < 3; k++) col[k][i] = (float) c[k];
            }
        });
        int gw = W / 8, gh = H / 8;
        for (int y = 0; y < gh * 8; y++) for (int x = 0; x < gw * 8; x++) { int i = y * W + x; if (z[i] < 1e8 && lit[i]) for (int k = 0; k < 3; k++) glow[k][y / 8 * gw + x / 8] += col[k][i] / 64; }
        for (int k = 0; k < 3; k++) for (int pass = 0; pass < 6; pass++) { float[] g = glow[k], o = new float[g.length]; int st = pass % 2 == 0 ? 1 : gw, r = 5; for (int i = 0; i < g.length; i++) { float s = 0; int m = 0; for (int d = -r; d <= r; d++) { int at = i + d * st; if (at < 0 || at >= g.length || st == 1 && at / gw != i / gw) continue; s += g[at]; m++; } o[i] = s / m; } glow[k] = o; }
        int ow = W / SS, oh = H / SS; BufferedImage im = new BufferedImage(ow, oh, BufferedImage.TYPE_INT_RGB); double gl = night ? .95 : .12;
        for (int y = 0; y < oh; y++) for (int x = 0; x < ow; x++) { int v = 0; for (int k = 0; k < 3; k++) { double s = 0; for (int j = 0; j < SS * SS; j++) s += Math.min(1, col[k][(y * SS + j / SS) * W + x * SS + j % SS]); s /= SS * SS; s += gl * glow[k][Math.min(gh - 1, y * SS / 8) * gw + Math.min(gw - 1, x * SS / 8)] * (1 - s * .6); v = v << 8 | (int) (255 * Math.min(1, Math.max(0, s))); } im.setRGB(x, y, v); }
        ImageIO.write(im, "png", new File(a[1]));
    }
}
