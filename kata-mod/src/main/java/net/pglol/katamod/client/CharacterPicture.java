package net.pglol.katamod.client;

import net.pglol.katamod.wear.Baked;
import net.pglol.katamod.wear.Limb;
import net.pglol.katamod.wear.Paint;
import net.pglol.katamod.wear.Persona;

import java.util.Arrays;

/**
 * A small picture of somebody, drawn here and not by the graphics card: for the portraits in the character screens, which are
 * made on a thread of their own and then only shown. No Minecraft in it.
 */
final class CharacterPicture {
    /** What the picture's of. */
    enum View {
        /** The head, and all of the hair however long it is. */
        HAIR,
        /** The head, with whatever's on it. */
        HEAD,
        /** All of them. */
        WHOLE,
        /** What they have on (they've only one thing on), as close as it'll go. */
        GARMENT,
        /** Parts of the face, straight on. */
        EYES, BROWS, MOUTH, FACE
    }

    /** Somebody drawn and made ready, to be pictured as often as it's wanted. */
    record Model(Baked body, float[] build) {
        static Model of(Persona p) {
            return new Model(new Baked(p.paint()), Persona.BUILD[Math.floorMod(p.build, Persona.BUILD.length)]);
        }
    }

    // Each box of the body itself: where it hangs from, its corner and its size.
    private record Part(Paint.Area area, float x, float y, float z, Limb limb) { }

    private static final Part[] BODY = {new Part(Paint.Area.HEAD, -4, -8, -4, Limb.HEAD), new Part(Paint.Area.BODY, -4, 0, -2, Limb.CHEST),
        new Part(Paint.Area.ARM_R, -2, -2, -2, Limb.ARM_R), new Part(Paint.Area.ARM_L, -1, -2, -2, Limb.ARM_L),
        new Part(Paint.Area.LEG_R, -2, 0, -2, Limb.THIGH_R), new Part(Paint.Area.LEG_L, -2, 0, -2, Limb.THIGH_L)};
    private static final int[][] SKIN_AT = {{0, 0, 64, 0}, {32, 32, 32, 64}, {80, 32, 80, 64}, {64, 96, 96, 96}, {0, 32, 0, 64}, {32, 96, 0, 96}};
    /** Drawn this much bigger first, and brought down: smooth edges. */
    private static final int FINE = 2;

    private final Model m;
    private final int w, h;
    private final int[] out;
    private final float[] deep;
    private float cosY, sinY, cosX, sinX, size, midX, midY;

    private CharacterPicture(Model m, int w, int h) {
        this.m = m;
        this.w = w * FINE;
        this.h = h * FINE;
        out = new int[this.w * this.h];
        deep = new float[out.length];
        Arrays.fill(deep, 1e9f);
    }

    /** ARGB, w by h, clear where there's nobody. turn: degrees, 0 facing you. */
    static int[] draw(Model m, View view, float turn, int w, int h) {
        CharacterPicture p = new CharacterPicture(m, w, h);
        boolean flat = view.ordinal() >= View.EYES.ordinal();
        // (shoes are looked down on)
        boolean low = view == View.GARMENT && !m.body.meshes.isEmpty() && m.body.meshes.stream().allMatch(q -> q.when() != 0 || q.limb() == Limb.SHIN_R || q.limb() == Limb.SHIN_L);
        p.look(flat ? 0 : turn, flat ? 0 : low ? 24 : 7);
        p.frame(view);
        p.body();
        p.pieces();
        return p.smaller(w, h);
    }

    private void look(float turn, float down) {
        cosY = (float) Math.cos(Math.toRadians(turn));
        sinY = (float) Math.sin(Math.toRadians(turn));
        cosX = (float) Math.cos(Math.toRadians(down));
        sinX = (float) Math.sin(Math.toRadians(down));
    }

    /** As it's seen: across, down, away. */
    private float[] seen(float[] v) {
        float x = v[0] * cosY + v[2] * sinY, z = -v[0] * sinY + v[2] * cosY;
        return new float[] {x, v[1] * cosX - z * sinX, z * cosX + v[1] * sinX};
    }

    private void frame(View view) {
        float x0 = -4.6f, x1 = 4.6f, y0, y1;
        switch (view) {
            case WHOLE -> {
                y0 = -10.5f;
                y1 = 25;
            }
            case EYES -> {
                y0 = -5.4f;
                y1 = -1.1f;
                x0 = -4;
                x1 = 4;
            }
            case BROWS -> {
                y0 = -6.6f;
                y1 = -2.6f;
                x0 = -4;
                x1 = 4;
            }
            case MOUTH -> {
                y0 = -3.2f;
                y1 = 0;
                x0 = -3;
                x1 = 3;
            }
            case FACE -> {
                y0 = -6.4f;
                y1 = 0.2f;
                x0 = -4;
                x1 = 4;
            }
            default -> {
                boolean head = view == View.HAIR || view == View.HEAD;
                y0 = head ? -9.5f : 99;
                y1 = head ? 1.5f : -99;
                float a0 = head ? -4.5f : 99, a1 = head ? 4.5f : -99;
                for (Baked.Mesh q : m.body.meshes) {
                    if (q.when() != 0) continue;
                    for (int i = 0; i < q.corners().length; i += 5) {
                        float[] s = seen(put(q.limb(), q.corners()[i], q.corners()[i + 1], q.corners()[i + 2]));
                        a0 = Math.min(a0, s[0]);
                        a1 = Math.max(a1, s[0]);
                        y0 = Math.min(y0, s[1]);
                        y1 = Math.max(y1, s[1]);
                    }
                }
                if (a0 > a1) { // (nothing solid in it)
                    a0 = -7;
                    a1 = 7;
                    y0 = -1;
                    y1 = 14;
                }
                if (head) y1 = Math.min(y1, 13);
                x0 = a0;
                x1 = a1;
                // (a little thing isn't shown so close that nobody can tell what it's on)
                float least = 9 - Math.min(y1 - y0, x1 - x0);
                if (least > 0 && Math.max(y1 - y0, x1 - x0) < 9) {
                    y0 -= least / 2;
                    y1 += least / 2;
                }
            }
        }
        float room = view.ordinal() >= View.EYES.ordinal() ? 1 : 1.1f;
        size = Math.min(w / ((x1 - x0) * room), h / ((y1 - y0) * room));
        if (room == 1) size = Math.max(w / (x1 - x0), h / (y1 - y0)); // (a face fills it)
        midX = (x0 + x1) / 2;
        midY = (y0 + y1) / 2;
    }

    // ---- where things are ----

    private static float across(float[] k, float y) {
        return y <= 8 ? k[0] + (k[1] - k[0]) * Math.max(0, y) / 8 : k[1] + (k[2] - k[1]) * Math.min(1, (y - 8) / 4);
    }

    /** From a limb's own place to the body's. The arms stand a little away. */
    private float[] put(Limb l, float x, float y, float z) {
        float[] k = m.build;
        switch (l) {
            case CHEST -> {
                return new float[] {x * (k[0] + k[1]) / 2, y, z * k[3]};
            }
            case HIPS, SKIRT_FRONT, SKIRT_BACK, SKIRT_SIDE -> {
                return new float[] {x * k[2], y, z * k[3]};
            }
            case ARM_R, FOREARM_R, ARM_L, FOREARM_L -> {
                boolean r = l == Limb.ARM_R || l == Limb.FOREARM_R;
                float s = r ? 1 : -1, ax = x * k[4], lean = 0.07f * s;
                return new float[] {ax - y * lean + s * -5 * k[0], y + ax * lean + 2, z * k[4]};
            }
            case THIGH_R, SHIN_R, THIGH_L, SHIN_L -> {
                boolean r = l == Limb.THIGH_R || l == Limb.SHIN_R;
                return new float[] {x * k[5] + (r ? -1.9f : 1.9f) * k[2], y + 12, z * k[5]};
            }
            default -> {
                return new float[] {x, y, z};
            }
        }
    }

    private void body() {
        for (Part q : BODY) for (int layer = 0; layer < 2; layer++) {
            float g = layer == 0 ? 0 : q.area == Paint.Area.HEAD ? 0.5f : 0.25f;
            float x0 = q.x - g, x1 = q.x + q.area.w / 2f + g, z0 = q.z - g, z1 = q.z + q.area.d / 2f + g;
            int[] at = SKIN_AT[q.area.ordinal()];
            // (the trunk's narrower at the waist: drawn in bands)
            int bands = q.area == Paint.Area.BODY ? 3 : 1;
            float[] cut = bands == 3 ? new float[] {0, 8 / 12f, 10 / 12f, 1} : new float[] {0, 1};
            for (int f = 0; f < 6; f++) {
                int u = at[layer == 0 ? 0 : 2], v = at[layer == 0 ? 1 : 3], fw = q.area.across(f), fh = q.area.down(f), d = q.area.d, aw = q.area.w;
                switch (f) {
                    case Paint.RIGHT -> v += d;
                    case Paint.FRONT -> {
                        u += d;
                        v += d;
                    }
                    case Paint.LEFT -> {
                        u += d + aw;
                        v += d;
                    }
                    case Paint.BACK -> {
                        u += 2 * d + aw;
                        v += d;
                    }
                    case Paint.TOP -> u += d;
                    default -> u += d + aw;
                }
                int n = f < Paint.TOP ? bands : 1;
                for (int b = 0; b < n; b++) {
                    float t0 = n == 1 ? 0 : cut[b], t1 = n == 1 ? 1 : cut[b + 1];
                    float top = q.y - g, tall = q.area.h / 2f + 2 * g, y0 = top + tall * t0, y1 = top + tall * t1;
                    float[][] c = switch (f) {
                        case Paint.RIGHT -> new float[][] {{x0, y0, z1}, {x0, y0, z0}, {x0, y1, z0}, {x0, y1, z1}};
                        case Paint.FRONT -> new float[][] {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}};
                        case Paint.LEFT -> new float[][] {{x1, y0, z0}, {x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}};
                        case Paint.BACK -> new float[][] {{x1, y0, z1}, {x0, y0, z1}, {x0, y1, z1}, {x1, y1, z1}};
                        case Paint.TOP -> new float[][] {{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}};
                        default -> new float[][] {{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
                    };
                    for (int i = 0; i < 4; i++) {
                        float[] p = c[i];
                        c[i] = q.area == Paint.Area.BODY ? new float[] {p[0] * across(m.build, p[1]), p[1], p[2] * m.build[3]} : put(q.limb, p[0], p[1], p[2]);
                    }
                    float[][] uv = {{u, v + fh * t0}, {u + fw, v + fh * t0}, {u + fw, v + fh * t1}, {u, v + fh * t1}};
                    quad(c, uv, m.body.skin, 128);
                }
            }
        }
    }

    private void pieces() {
        for (Baked.Mesh q : m.body.meshes) {
            if (q.when() != 0) continue;
            float[] c = q.corners();
            for (int f = 0; f * 20 < c.length; f++) {
                float[][] at = new float[4][], uv = new float[4][];
                for (int k = 0; k < 4; k++) {
                    int i = f * 20 + k * 5;
                    at[k] = put(q.limb(), c[i], c[i + 1], c[i + 2]);
                    uv[k] = new float[] {c[i + 3] * Baked.SHEET, c[i + 4] * m.body.tall};
                }
                quad(at, uv, m.body.sheet, Baked.SHEET);
            }
        }
    }

    // ---- drawing ----

    private void quad(float[][] at, float[][] uv, int[] from, int wide) {
        float[][] s = new float[4][];
        for (int i = 0; i < 4; i++) s[i] = seen(at[i]);
        float ax = s[2][0] - s[0][0], ay = s[2][1] - s[0][1], az = s[2][2] - s[0][2], bx = s[3][0] - s[1][0], by = s[3][1] - s[1][1], bz = s[3][2] - s[1][2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-6) return;
        // (lit from above, from the front and a little to one side: as the big one is)
        float lit = Math.min(1.06f, 0.8f + 0.3f * Math.max(0, (nx * -0.3f + ny * -0.62f + nz * -0.72f) / l));
        int u0 = (int) Math.floor(Math.min(uv[0][0], uv[2][0])), v0 = (int) Math.floor(Math.min(uv[0][1], uv[2][1]) + 1e-3f);
        int u1 = Math.max(u0, (int) Math.ceil(Math.max(uv[0][0], uv[2][0]) - 1e-3f) - 1), v1 = Math.max(v0, (int) Math.ceil(Math.max(uv[0][1], uv[2][1]) - 1e-3f) - 1);
        for (float[] p : s) {
            p[0] = w / 2f + (p[0] - midX) * size;
            p[1] = h / 2f + (p[1] - midY) * size;
        }
        triangle(s[0], s[1], s[2], uv[0], uv[1], uv[2], from, wide, lit, u0, v0, u1, v1);
        triangle(s[0], s[2], s[3], uv[0], uv[2], uv[3], from, wide, lit, u0, v0, u1, v1);
    }

    private void triangle(float[] a, float[] b, float[] c, float[] ta, float[] tb, float[] tc, int[] from, int wide, float lit, int u0, int v0, int u1, int v1) {
        float area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
        if (Math.abs(area) < 1e-6) return;
        int x0 = Math.max(0, (int) Math.floor(Math.min(a[0], Math.min(b[0], c[0])))), x1 = Math.min(w - 1, (int) Math.ceil(Math.max(a[0], Math.max(b[0], c[0]))));
        int y0 = Math.max(0, (int) Math.floor(Math.min(a[1], Math.min(b[1], c[1])))), y1 = Math.min(h - 1, (int) Math.ceil(Math.max(a[1], Math.max(b[1], c[1]))));
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            float px = x + 0.5f, py = y + 0.5f;
            float i = ((b[0] - px) * (c[1] - py) - (b[1] - py) * (c[0] - px)) / area, j = ((c[0] - px) * (a[1] - py) - (c[1] - py) * (a[0] - px)) / area, k = 1 - i - j;
            if (i < -1e-4f || j < -1e-4f || k < -1e-4f) continue;
            float z = i * a[2] + j * b[2] + k * c[2];
            int at = y * w + x;
            if (z >= deep[at]) continue;
            int u = Math.max(u0, Math.min(u1, (int) Math.floor(i * ta[0] + j * tb[0] + k * tc[0]))), v = Math.max(v0, Math.min(v1, (int) Math.floor(i * ta[1] + j * tb[1] + k * tc[1])));
            int col = from[v * wide + u];
            if (col >>> 24 == 0) continue;
            deep[at] = z;
            out[at] = 0xFF000000 | Math.min(255, (int) ((col >> 16 & 255) * lit)) << 16 | Math.min(255, (int) ((col >> 8 & 255) * lit)) << 8 | Math.min(255, (int) ((col & 255) * lit));
        }
    }

    private int[] smaller(int tw, int th) {
        int[] s = new int[tw * th];
        for (int y = 0; y < th; y++) for (int x = 0; x < tw; x++) {
            int r = 0, g = 0, b = 0, n = 0;
            for (int j = 0; j < FINE; j++) for (int i = 0; i < FINE; i++) {
                int c = out[(y * FINE + j) * w + x * FINE + i];
                if (c == 0) continue;
                n++;
                r += c >> 16 & 255;
                g += c >> 8 & 255;
                b += c & 255;
            }
            if (n > 0) s[y * tw + x] = 255 * n / (FINE * FINE) << 24 | r / n << 16 | g / n << 8 | b / n;
        }
        return s;
    }
}
