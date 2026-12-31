package net.pglol.kata.client;

import java.awt.image.BufferedImage;

/** Every soul as it's drawn, a row each, some moments of it side by side, without the game: see soulsheet.py. */
public final class SoulSheet {
    /** Pixels seen from the front and a little above, nearest first, shaded a side at a time. */
    public static void shoot(Pixels px, BufferedImage to, int cx, int cy, double scale, double yaw, double pitch, float solid) {
        int w = to.getWidth(), h = to.getHeight();
        double cs = Math.cos(yaw), sn = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch), g = px.g;
        java.util.List<double[]> all = new java.util.ArrayList<>();
        px.each((x, y, z, rgb) -> {
            double X = x * cs + z * sn, Z = -x * sn + z * cs, Y = y * cp - Z * sp, D = y * sp + Z * cp;
            all.add(new double[] {D, X, Y, rgb});
        });
        all.sort((a, b) -> Double.compare(a[0], b[0]));
        int n = Math.max(1, (int) Math.ceil(g * scale)), cap = Math.max(1, n / 3);
        for (double[] a : all) {
            int x0 = cx + (int) Math.round(a[1] * scale - n / 2.0), y0 = cy - (int) Math.round(a[2] * scale + n / 2.0), rgb = (int) a[3];
            for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
                int X = x0 + i, Y = y0 + j;
                if (X < 0 || Y < 0 || X >= w || Y >= h) continue;
                double k = j < cap ? 1 : 1 - 0.22 * solid;
                to.setRGB(X, Y, (int) ((rgb >> 16 & 255) * k) << 16 | (int) ((rgb >> 8 & 255) * k) << 8 | (int) ((rgb & 255) * k));
            }
        }
    }

    static int mix(int a, int b, double k) {
        int r = 0;
        for (int s = 0; s < 24; s += 8) r |= (int) ((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * k) << s;
        return r;
    }

    public static void main(String[] a) throws Exception {
        int many = 7, box = 170;
        int[] colour = {0, 1, 2, 6, 4, 10, 7, 3, 5, 8, 1, 2};
        BufferedImage im = new BufferedImage(many * box * 2, 6 * box, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) im.setRGB(x, y, 0x2A2C38);
        for (int st = 0; st < 12; st++) for (int k = 0; k < many; k++) {
            int c = colour[st], body = st == Spirit.NIGHT ? 0x1C1430 : Spirit.BODY[c], light = mix(Spirit.BODY[c], Spirit.EDGE[c], 0.6), hot = mix(Spirit.EDGE[c], 0xFFFFFF, 0.6);
            Pixels px = new Pixels(0.0147);
            long from = System.nanoTime();
            Souls.draw(px, st, 1, body, light, hot, 3.1 + k * 0.23, st == Spirit.DRAGON && k == many - 1 ? 0.5 : 0, 7);
            if (k == 1) System.out.printf("%s %.1f ms%n", Spirit.FORMS[st], (System.nanoTime() - from) / 1e6);
            shoot(px, im, (st % 2 * many + k) * box + box / 2, st / 2 * box + box / 2, 260, k * 0.12, 0.15, st == 0 || st == 3 ? 0.35f : 1);
        }
        javax.imageio.ImageIO.write(im, "png", new java.io.File(a[0]));
    }
}
