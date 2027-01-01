import net.pglol.katamod.wear.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Pictures of hair and clothes without the game.   tools/wear/look.sh OUT.png [size=N: 20 or more, only the head] [blink=1|2] PERSON PERSON ...
 * A PERSON is words joined by commas: hair=ID  hc=0..17 (colour)  tip=N (second colour) dye=1..6 (where: Dye.WAYS)  skin=0..7  build=0..3  face=N eyes=N brows=N mouth=N mark=N  height=0..1
 * and garments, ID or ID:COLOUR. Each is shown from the front, the front corner, the side, behind, and walking (legs and arms swung).
 * all=hair | all=SLOT | all=TAG  shows every one of those instead (with=... for what else they have on, hc=, skin=).
 */
public final class Preview {
    static int S = 10, blink;
    static double[] depth;
    static BufferedImage img;
    static int ox, oy, W, H;

    public static void main(String[] a) throws Exception {
        List<String> who = new ArrayList<>();
        for (int i = 1; i < a.length; i++) {
            if (a[i].startsWith("size=")) S = Integer.parseInt(a[i].substring(5));
            else if (a[i].startsWith("blink=")) blink = Integer.parseInt(a[i].substring(6)); // (1 half shut, 2 shut)
            else if (a[i].startsWith("all=")) {
                String k = a[i].substring(4), rest = "";
                int c = k.indexOf(',');
                if (c > 0) { rest = k.substring(c); k = k.substring(0, c); }
                if (k.equals("hair")) for (Rail.Hair h : Rail.hairs()) who.add("hair=" + h.id() + rest);
                else for (Garment g : Rail.all()) if (g.slot().name().equalsIgnoreCase(k) || g.tags().contains(k)) for (int n = 0; n < g.colours().size(); n++) who.add(g.id() + ":" + n + rest);
            } else who.add(a[i]);
        }
        W = 22 * S; H = 42 * S;
        if (S >= 20) { H = 20 * S; } // (a close look: the head only)
        int per = who.size() > 6 ? 2 : 1, rows = (who.size() + per - 1) / per;
        img = new BufferedImage(W * 5 * per, rows * (H + 14), BufferedImage.TYPE_INT_RGB);
        depth = new double[img.getWidth() * img.getHeight()];
        java.util.Arrays.fill(depth, 1e9);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x8A8F98)); g.fillRect(0, 0, img.getWidth(), img.getHeight());
        for (int i = 0; i < who.size(); i++) {
            Persona p = person(who.get(i));
            Paint paint = p.paint();
            Baked b = new Baked(paint);
            int bx = i % per * W * 5, by = i / per * (H + 14);
            double[][] view = {{0, 0}, {-38, 0}, {-90, 0}, {180, 0}, {-32, 1}};
            for (int v = 0; v < 5; v++) { ox = bx + v * W; oy = by + 14; body(b, p, view[v][0], view[v][1]); }
            g.setColor(Color.BLACK); g.drawString(who.get(i) + "   (" + paint.boxes.size() + " pieces)", bx + 4, by + 11);
        }
        javax.imageio.ImageIO.write(img, "png", new File(a[0]));
        System.out.println(who.size() + " drawn, " + img.getWidth() + " x " + img.getHeight());
    }

    static Persona person(String s) {
        Persona p = new Persona();
        for (String q : s.split(",")) {
            int e = q.indexOf('=');
            if (e < 0) {
                int c = q.indexOf(':');
                String id = c < 0 ? q : q.substring(0, c);
                if (Rail.of(id) == null) throw new IllegalArgumentException("no garment called " + id);
                p.wear(id, c < 0 ? 0 : Integer.parseInt(q.substring(c + 1)));
                continue;
            }
            String k = q.substring(0, e), v = q.substring(e + 1);
            switch (k) {
                case "hair" -> { if (Rail.hairOf(v) == null) throw new IllegalArgumentException("no hair called " + v); p.hair = v; }
                case "hc" -> p.hairColour = Integer.parseInt(v);
                case "tip" -> { p.tip = Integer.parseInt(v); if (p.dye == 0) p.dye = 1; }
                case "dye" -> p.dye = Integer.parseInt(v);
                case "skin" -> p.skin = Integer.parseInt(v);
                case "build" -> p.build = Integer.parseInt(v);
                case "face" -> p.face = Integer.parseInt(v);
                case "eyes" -> p.eyes = Integer.parseInt(v);
                case "brows" -> p.brows = Integer.parseInt(v);
                case "mouth" -> p.mouth = Integer.parseInt(v);
                case "mark" -> p.mark = Integer.parseInt(v);
                case "height" -> p.height = Float.parseFloat(v);
                default -> throw new IllegalArgumentException(k);
            }
        }
        return p;
    }

    // Each box of the body itself: area, its corner and size, and where it hangs from.
    record Part(Paint.Area a, double x, double y, double z, double px, double py, Limb limb) { }

    static void body(Baked b, Persona p, double yaw, double walk) {
        float[] k = Persona.BUILD[Math.floorMod(p.build, Persona.BUILD.length)];
        Part[] parts = {new Part(Paint.Area.HEAD, -4, -8, -4, 0, 0, Limb.HEAD), new Part(Paint.Area.BODY, -4, 0, -2, 0, 0, Limb.CHEST),
            new Part(Paint.Area.ARM_R, -2, -2, -2, -5 * k[0], 2, Limb.ARM_R), new Part(Paint.Area.ARM_L, -1, -2, -2, 5 * k[0], 2, Limb.ARM_L),
            new Part(Paint.Area.LEG_R, -2, 0, -2, -1.9 * k[2], 12, Limb.THIGH_R), new Part(Paint.Area.LEG_L, -2, 0, -2, 1.9 * k[2], 12, Limb.THIGH_L)};
        for (Part q : parts) for (int layer = 0; layer < 2; layer++) {
            double g = layer == 0 ? 0 : q.a == Paint.Area.HEAD ? 0.5 : 0.25;
            for (int f = 0; f < 6; f++) {
                int w = q.a.across(f), h = q.a.down(f);
                for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
                    int c = get(b.skin, q.a, layer == 1, f, i, j);
                    if (c >>> 24 == 0) continue;
                    double[][] v = new double[4][];
                    for (int n = 0; n < 4; n++) {
                        double s = (i + (n == 1 || n == 2 ? 1 : 0)) / (double) w, t = (j + (n > 1 ? 1 : 0)) / (double) h;
                        double x0 = q.x - g, x1 = q.x + q.a.w / 2.0 + g, y0 = q.y - g, y1 = q.y + q.a.h / 2.0 + g, z0 = q.z - g, z1 = q.z + q.a.d / 2.0 + g;
                        v[n] = switch (f) {
                            case Paint.RIGHT -> new double[] {x0, y0 + (y1 - y0) * t, z1 + (z0 - z1) * s};
                            case Paint.FRONT -> new double[] {x0 + (x1 - x0) * s, y0 + (y1 - y0) * t, z0};
                            case Paint.LEFT -> new double[] {x1, y0 + (y1 - y0) * t, z0 + (z1 - z0) * s};
                            case Paint.BACK -> new double[] {x1 + (x0 - x1) * s, y0 + (y1 - y0) * t, z1};
                            case Paint.TOP -> new double[] {x0 + (x1 - x0) * s, y0, z1 + (z0 - z1) * t};
                            default -> new double[] {x0 + (x1 - x0) * s, y1, z0 + (z1 - z0) * t};
                        };
                        if (q.a == Paint.Area.BODY) { v[n][0] *= across(k, v[n][1]); v[n][2] *= k[3]; }
                        v[n] = put(v[n], q.limb, k, walk);
                    }
                    quad(v, c, yaw);
                }
            }
        }
        for (Baked.Mesh m : b.meshes) if (m.when() == 0 || m.when() == blink) for (int q = 0; q * 20 < m.corners().length; q++) {
            double[][] v = new double[4][];
            float[] c = m.corners();
            int u0 = Math.round(c[q * 20 + 3] * Baked.SHEET), v0 = Math.round(c[q * 20 + 4] * b.tall), u1 = Math.round(c[q * 20 + 13] * Baked.SHEET), v1 = Math.round(c[q * 20 + 14] * b.tall);
            for (int j = v0; j < v1; j++) for (int i = u0; i < u1; i++) {
                int col = b.sheet[j * Baked.SHEET + i];
                if (col >>> 24 == 0) continue;
                for (int n = 0; n < 4; n++) {
                    double s = (i - u0 + (n == 1 || n == 2 ? 1 : 0)) / (double) (u1 - u0), t = (j - v0 + (n > 1 ? 1 : 0)) / (double) (v1 - v0);
                    double[] at = new double[3];
                    for (int x = 0; x < 3; x++) at[x] = (c[q * 20 + x] * (1 - s) + c[q * 20 + 5 + x] * s) * (1 - t) + (c[q * 20 + 15 + x] * (1 - s) + c[q * 20 + 10 + x] * s) * t;
                    if (m.limb() == Limb.CHEST) { at[0] *= (k[0] + k[1]) / 2; at[2] *= k[3]; }
                    if (m.limb() == Limb.HIPS || m.limb().name().startsWith("SKIRT")) { at[0] *= k[2]; at[2] *= k[3]; }
                    v[n] = put(at, m.limb(), k, walk);
                }
                quad(v, col, yaw);
            }
        }
    }

    static double across(float[] k, double y) {
        return y <= 8 ? k[0] + (k[1] - k[0]) * Math.max(0, y) / 8 : k[1] + (k[2] - k[1]) * Math.min(1, (y - 8) / 4);
    }

    static double[] rotX(double[] v, double py, double deg) {
        double a = Math.toRadians(deg), y = v[1] - py, z = v[2];
        return new double[] {v[0], py + y * Math.cos(a) - z * Math.sin(a), y * Math.sin(a) + z * Math.cos(a)};
    }

    /** From a limb's own place to the body's. */
    static double[] put(double[] v, Limb l, float[] k, double walk) {
        double leg = 34 * walk, arm = 30 * walk;
        switch (l) {
            case ARM_R, FOREARM_R, ARM_L, FOREARM_L -> {
                boolean r = l == Limb.ARM_R || l == Limb.FOREARM_R;
                v = rotX(new double[] {v[0] * k[4], v[1] > 4 ? 4 + (v[1] - 4) * 1.25 : v[1], v[2] * k[4]}, 0, r ? arm : -arm);
                return new double[] {v[0] + (r ? -5 : 5) * k[0], v[1] + 2, v[2]};
            }
            case THIGH_R, SHIN_R, THIGH_L, SHIN_L -> {
                boolean r = l == Limb.THIGH_R || l == Limb.SHIN_R;
                v = rotX(new double[] {v[0] * k[5], v[1], v[2] * k[5]}, 0, r ? -leg : leg);
                return new double[] {v[0] + (r ? -1.9 : 1.9) * k[2], v[1] + 12, v[2]};
            }
            case SKIRT_FRONT -> { return rotX(v, 11, -leg * 0.92); }
            case SKIRT_BACK -> { return rotX(v, 11, leg * 0.92); }
            default -> { return v; }
        }
    }

    static int get(int[] skin, Paint.Area a, boolean over, int f, int x, int y) {
        int[][] at = {{0, 0, 64, 0}, {32, 32, 32, 64}, {80, 32, 80, 64}, {64, 96, 96, 96}, {0, 32, 0, 64}, {32, 96, 0, 96}};
        int u = at[a.ordinal()][over ? 2 : 0], v = at[a.ordinal()][over ? 3 : 1];
        switch (f) {
            case Paint.RIGHT -> v += a.d;
            case Paint.FRONT -> { u += a.d; v += a.d; }
            case Paint.LEFT -> { u += a.d + a.w; v += a.d; }
            case Paint.BACK -> { u += 2 * a.d + a.w; v += a.d; }
            case Paint.TOP -> u += a.d;
            default -> u += a.d + a.w;
        }
        return skin[(v + y) * 128 + u + x];
    }

    /** One pixel of somebody, drawn with its depth and the light it's in. */
    static void quad(double[][] v, int c, double yaw) {
        double a = Math.toRadians(yaw), e = Math.toRadians(9);
        double[][] s = new double[4][];
        for (int i = 0; i < 4; i++) {
            double x = v[i][0] * Math.cos(a) + v[i][2] * Math.sin(a), z = -v[i][0] * Math.sin(a) + v[i][2] * Math.cos(a), y = v[i][1] - 7;
            s[i] = new double[] {W / 2.0 + x * S, H / 2.0 + (y * Math.cos(e) - z * Math.sin(e)) * S - 2 * S + (S >= 20 ? 11 * S : 0), z * Math.cos(e) + y * Math.sin(e), x, y, z};
        }
        double ax = s[2][3] - s[0][3], ay = s[2][4] - s[0][4], az = s[2][5] - s[0][5], bx = s[3][3] - s[1][3], by = s[3][4] - s[1][4], bz = s[3][5] - s[1][5];
        double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, l = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-9) return;
        double lit = 0.8 + 0.24 * Math.max(0, (-nx * 0.35 - ny * 0.7 - nz * 0.62) / l);
        lit = Math.min(1, lit); int rgb = (int) ((c >> 16 & 255) * lit) << 16 | (int) ((c >> 8 & 255) * lit) << 8 | (int) ((c & 255) * lit);
        for (int t = 0; t < 2; t++) tri(s[0], s[t + 1], s[t + 2], rgb);
    }

    static void tri(double[] a, double[] b, double[] c, int rgb) {
        int x0 = (int) Math.floor(Math.min(a[0], Math.min(b[0], c[0]))), x1 = (int) Math.ceil(Math.max(a[0], Math.max(b[0], c[0]))), y0 = (int) Math.floor(Math.min(a[1], Math.min(b[1], c[1]))), y1 = (int) Math.ceil(Math.max(a[1], Math.max(b[1], c[1])));
        double area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
        if (Math.abs(area) < 1e-9) return;
        for (int y = Math.max(0, y0); y <= Math.min(H - 1, y1); y++) for (int x = Math.max(0, x0); x <= Math.min(W - 1, x1); x++) {
            double px = x + 0.5, py = y + 0.5;
            double w0 = ((b[0] - px) * (c[1] - py) - (b[1] - py) * (c[0] - px)) / area, w1 = ((c[0] - px) * (a[1] - py) - (c[1] - py) * (a[0] - px)) / area, w2 = 1 - w0 - w1;
            if (w0 < -1e-6 || w1 < -1e-6 || w2 < -1e-6) continue;
            double z = w0 * a[2] + w1 * b[2] + w2 * c[2];
            int i = (oy + y) * img.getWidth() + ox + x;
            if (z < depth[i]) { depth[i] = z; img.setRGB(ox + x, oy + y, rgb); }
        }
    }
}
