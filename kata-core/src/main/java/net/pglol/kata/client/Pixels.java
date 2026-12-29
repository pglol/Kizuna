package net.pglol.kata.client;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Something made out of pixels: small cubes on a grid of their own, the way a skin or a block model is, in flat colours
 * shaded a side at a time as blocks are. Whatever moves in it moves; what's drawn is which pixels it fills. Only faces
 * with nothing against them, and turned to the eye, are drawn.
 */
public final class Pixels {
    /** A pixel (blocks): three quarters of a skin's own. */
    public static final double FINE = 0.044;

    private static final int HALF = 1 << 20, MASK = (1 << 21) - 1;
    public final double g;
    private final Long2IntOpenHashMap at = new Long2IntOpenHashMap(2048);

    public Pixels(double g) {
        this.g = g;
        at.defaultReturnValue(-1);
    }

    public void clear() {
        at.clear();
    }

    private static long key(int x, int y, int z) {
        return (long) (x + HALF & MASK) << 42 | (long) (y + HALF & MASK) << 21 | z + HALF & MASK;
    }

    public void cell(int x, int y, int z, int rgb) {
        at.put(key(x, y, z), rgb & 0xFFFFFF);
    }

    /** Fill the pixel there (blocks from its own middle). */
    public void put(double x, double y, double z, int rgb) {
        cell(MathHelper.floor(x / g), MathHelper.floor(y / g), MathHelper.floor(z / g), rgb);
    }

    /** A ball of them, `r` blocks (one pixel at the least). */
    public void ball(double x, double y, double z, double r, int rgb) {
        int n = (int) (r / g + 0.2);
        int cx = MathHelper.floor(x / g), cy = MathHelper.floor(y / g), cz = MathHelper.floor(z / g);
        if (n <= 0) {
            cell(cx, cy, cz, rgb);
            return;
        }
        double most = (r / g + 0.3) * (r / g + 0.3);
        for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) for (int k = -n; k <= n; k++) if (i * i + j * j + k * k <= most) cell(cx + i, cy + j, cz + k, rgb);
    }

    /** A line of single pixels. */
    public void line(Vec3d a, Vec3d b, int rgb) {
        int n = (int) Math.ceil(a.distanceTo(b) / g * 1.2);
        for (int i = 0; i <= n; i++) {
            Vec3d p = a.lerp(b, i / (double) Math.max(1, n));
            put(p.x, p.y, p.z, rgb);
        }
    }

    public interface Each {
        void at(double x, double y, double z, int rgb);
    }

    /** Every one of them: its middle, its colour. */
    public void each(Each to) {
        for (var it = at.long2IntEntrySet().fastIterator(); it.hasNext(); ) {
            var en = it.next();
            long key = en.getLongKey();
            to.at(((key >> 42 & MASK) - HALF + 0.5) * g, ((key >> 21 & MASK) - HALF + 0.5) * g, ((key & MASK) - HALF + 0.5) * g, en.getIntValue());
        }
    }

    public interface Keep {
        /** How likely the pixel there is to stay (1: always). */
        double at(double x, double y, double z);
    }

    /** Take some of them out: the same ones for as long as they're there. */
    public void thin(Keep keep) {
        for (var it = at.long2IntEntrySet().fastIterator(); it.hasNext(); ) {
            long key = it.next().getLongKey();
            double k = keep.at(((key >> 42 & MASK) - HALF + 0.5) * g, ((key >> 21 & MASK) - HALF + 0.5) * g, ((key & MASK) - HALF + 0.5) * g);
            if (k < 1 && hash(key) >= k) it.remove();
        }
    }

    private static final int[][] WAYS = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};
    private static final float[] SHADE = {1, 0.52f, 0.84f, 0.84f, 0.68f, 0.68f};

    /** Draw them: `mid` its middle from the eye, `crest` the colour of their tops (-1: their own), `alpha` 0..1. */
    public void draw(VertexConsumer vc, Matrix4f m, Vec3d mid, int crest, float alpha) {
        draw(vc, m, mid, crest, alpha, 1);
    }

    /** `solid`: how much its sides are shaded (0: it's its own light). */
    public void draw(VertexConsumer vc, Matrix4f m, Vec3d mid, int crest, float alpha, float solid) {
        int a = (int) (MathHelper.clamp(alpha, 0, 1) * 255) << 24;
        for (var it = at.long2IntEntrySet().fastIterator(); it.hasNext(); ) {
            var en = it.next();
            long key = en.getLongKey();
            int x = (int) (key >> 42 & MASK) - HALF, y = (int) (key >> 21 & MASK) - HALF, z = (int) (key & MASK) - HALF, rgb = en.getIntValue();
            double x0 = mid.x + x * g, y0 = mid.y + y * g, z0 = mid.z + z * g;
            for (int f = 0; f < 6; f++) {
                int[] w = WAYS[f];
                // (turned away from the eye, or up against another)
                if (f == 0 && y0 + g >= 0 || f == 1 && y0 <= 0 || f == 2 && z0 + g >= 0 || f == 3 && z0 <= 0 || f == 4 && x0 + g >= 0 || f == 5 && x0 <= 0) continue;
                if (at.containsKey(key(x + w[0], y + w[1], z + w[2]))) continue;
                int c = a | (f == 0 && crest >= 0 ? crest : dark(rgb, 1 - (1 - SHADE[f]) * solid));
                float ax = (float) x0, ay = (float) y0, az = (float) z0, s = (float) g;
                if (w[1] != 0) {
                    float yy = w[1] > 0 ? ay + s : ay;
                    quad(vc, m, c, ax, yy, az, ax, yy, az + s, ax + s, yy, az + s, ax + s, yy, az);
                } else if (w[2] != 0) {
                    float zz = w[2] > 0 ? az + s : az;
                    quad(vc, m, c, ax, ay, zz, ax + s, ay, zz, ax + s, ay + s, zz, ax, ay + s, zz);
                } else {
                    float xx = w[0] > 0 ? ax + s : ax;
                    quad(vc, m, c, xx, ay, az, xx, ay, az + s, xx, ay + s, az + s, xx, ay + s, az);
                }
            }
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m, int c, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3) {
        vc.vertex(m, x0, y0, z0).color(c);
        vc.vertex(m, x1, y1, z1).color(c);
        vc.vertex(m, x2, y2, z2).color(c);
        vc.vertex(m, x3, y3, z3).color(c);
    }

    private static int dark(int c, float k) {
        return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k);
    }

    /** The same number for the same thing, 0..1. */
    public static double hash(long n) {
        n = (n ^ n >>> 31) * 0x7FB5D329728EA185L;
        n = (n ^ n >>> 27) * 0x81DADEF4BC2DD44DL;
        return ((n ^ n >>> 33) & 0xFFFFFF) / (double) 0x1000000;
    }
}
