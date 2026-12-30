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
        draw(vc, m, mid, crest, alpha, solid, 0, 0, 0);
    }

    /** How far out to the side it goes at each height, as it's seen (see draw). */
    private float[] wide = new float[0];

    /**
     * `rim`: how much darker it is in the middle, as it's seen, than out at its edge (0: the same all through); its very
     * edge goes over to `edge`. `heat`: how far all of it does.
     */
    public void draw(VertexConsumer vc, Matrix4f m, Vec3d mid, int crest, float alpha, float solid, float rim, int edge, float heat) {
        if (at.isEmpty()) return;
        double flat = Math.max(1e-3, Math.hypot(mid.x, mid.z)), sx = -mid.z / flat, sz = mid.x / flat;
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        if (rim > 0) {
            for (var it = at.long2IntEntrySet().fastIterator(); it.hasNext(); ) {
                int y = (int) (it.next().getLongKey() >> 21 & MASK) - HALF >> 1;
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
            if (wide.length < high - low + 1) wide = new float[high - low + 17];
            java.util.Arrays.fill(wide, 0);
            for (var it = at.long2IntEntrySet().fastIterator(); it.hasNext(); ) {
                long key = it.next().getLongKey();
                int x = (int) (key >> 42 & MASK) - HALF, y = ((int) (key >> 21 & MASK) - HALF >> 1) - low, z = (int) (key & MASK) - HALF;
                wide[y] = Math.max(wide[y], (float) Math.abs(x * sx + z * sz));
            }
        }
        int a = (int) (MathHelper.clamp(alpha, 0, 1) * 255) << 24;
        for (var it = at.long2IntEntrySet().fastIterator(); it.hasNext(); ) {
            var en = it.next();
            long key = en.getLongKey();
            int x = (int) (key >> 42 & MASK) - HALF, y = (int) (key >> 21 & MASK) - HALF, z = (int) (key & MASK) - HALF, rgb = en.getIntValue();
            double x0 = mid.x + x * g, y0 = mid.y + y * g, z0 = mid.z + z * g;
            if (rim > 0) {
                // (in steps, as everything here is; the top of it is an edge too)
                int row = (y >> 1) - low;
                float side = (float) Math.abs(x * sx + z * sz) / Math.max(3, wide[row]), top = MathHelper.clamp((row / (float) Math.max(1, high - low) - 0.62f) / 0.38f, 0, 1);
                float k = MathHelper.clamp((Math.max(side, top) - 0.3f) / 0.62f, 0, 1);
                k = Math.round(k * k * 6) / 6f;
                rgb = k > 0.8f ? toward(rgb, edge, 0.45f * rim) : dark(rgb, 1 - 0.42f * rim * (1 - k));
            }
            if (heat > 0) rgb = toward(rgb, edge, heat);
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

    private static int toward(int c, int to, float k) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        return (int) (r + ((to >> 16 & 255) - r) * k) << 16 | (int) (g + ((to >> 8 & 255) - g) * k) << 8 | (int) (b + ((to & 255) - b) * k);
    }

    /**
     * Light round it: its shape, a size or two up (`soft`: a third, fading), and only the far side of that, so what's in front of it hides all but what
     * stands out past its edge. To be added onto the picture, after the thing itself is in it.
     */
    public void glow(VertexConsumer vc, Matrix4f m, Vec3d mid, int rgb, float alpha, boolean soft) {
        if (at.isEmpty()) return;
        int x0 = Integer.MAX_VALUE, y0 = x0, z0 = x0, x1 = Integer.MIN_VALUE, y1 = x1, z1 = x1;
        for (var it = at.long2IntEntrySet().fastIterator(); it.hasNext(); ) {
            long key = it.next().getLongKey();
            int x = (int) (key >> 42 & MASK) - HALF, y = (int) (key >> 21 & MASK) - HALF, z = (int) (key & MASK) - HALF;
            x0 = Math.min(x0, x); y0 = Math.min(y0, y); z0 = Math.min(z0, z);
            x1 = Math.max(x1, x); y1 = Math.max(y1, y); z1 = Math.max(z1, z);
        }
        // Kept as rows of bits, a cell each: it's made bigger, and its faces found, 64 of them at a time, and faces in a line are drawn as one.
        int size = 1;
        do {
            ox = (x0 >> size) - 4; oy = (y0 >> size) - 4; oz = (z0 >> size) - 4;
            wide64 = ((x1 >> size) - ox + 5 + 63) >> 6; tall = (y1 >> size) - oy + 5; deep = (z1 >> size) - oz + 5;
        } while ((long) wide64 * tall * deep > 1 << 17 && size++ < 12); // (coarser, if it's spread as wide as that)
        int all = wide64 * tall * deep;
        if (near.length < all) {
            near = new long[all];
            outer = new long[all];
        }
        java.util.Arrays.fill(near, 0, all, 0);
        java.util.Arrays.fill(outer, 0, all, 0);
        for (var it = at.long2IntEntrySet().fastIterator(); it.hasNext(); ) {
            long key = it.next().getLongKey();
            int x = ((int) (key >> 42 & MASK) - HALF >> size) - ox, y = ((int) (key >> 21 & MASK) - HALF >> size) - oy, z = ((int) (key & MASK) - HALF >> size) - oz;
            near[(z * tall + y) * wide64 + (x >> 6)] |= 1L << (x & 63);
        }
        double cell = g * (1 << size);
        grown(near, outer);
        far(outer, cell, vc, m, mid, (int) (255 * MathHelper.clamp(alpha, 0, 1)) << 24 | rgb);
        grown(outer, near);
        far(near, cell, vc, m, mid, (int) (255 * MathHelper.clamp(alpha * (soft ? 0.5f : 0.45f), 0, 1)) << 24 | rgb);
        if (!soft) return;
        grown(near, outer);
        far(outer, cell, vc, m, mid, (int) (255 * MathHelper.clamp(alpha * 0.22f, 0, 1)) << 24 | rgb);
    }

    private static long[] near = new long[0], outer = new long[0];
    private static int ox, oy, oz, wide64, tall, deep;

    /** All of it a cell bigger each way (there's always room round it: see glow). */
    private static void grown(long[] from, long[] to) {
        int w = wide64, layer = w * tall;
        for (int z = 1; z < deep - 1; z++) for (int y = 1; y < tall - 1; y++) for (int i = (z * tall + y) * w, k = 0; k < w; k++, i++) {
            long v = from[i];
            to[i] = v | v << 1 | v >>> 1 | (k > 0 ? from[i - 1] >>> 63 : 0) | (k < w - 1 ? from[i + 1] << 63 : 0) | from[i - w] | from[i + w] | from[i - layer] | from[i + layer];
        }
    }

    /** Which cells of that word have nothing next to them on that side of x. */
    private static long bare(long[] of, int i, int k, boolean up) {
        long v = of[i];
        return up ? v & ~(v >>> 1 | (k < wide64 - 1 ? of[i + 1] << 63 : 0)) : v & ~(v << 1 | (k > 0 ? of[i - 1] >>> 63 : 0));
    }

    private static void far(long[] of, double g, VertexConsumer vc, Matrix4f m, Vec3d mid, int c) {
        int w = wide64, layer = w * tall;
        float s = (float) g;
        for (int z = 1; z < deep - 1; z++) for (int y = 1; y < tall - 1; y++) {
            float ay = (float) (mid.y + (y + oy) * g), az = (float) (mid.z + (z + oz) * g);
            for (int i = (z * tall + y) * w, k = 0; k < w; k++, i++) {
                long v = of[i];
                if (v == 0) continue;
                double left = mid.x + ((k << 6) + ox) * g;
                // (only the sides turned from the eye)
                for (int f = 0; f < 4; f++) {
                    if (f == 0 && ay + s <= 0 || f == 1 && ay >= 0 || f == 2 && az + s <= 0 || f == 3 && az >= 0) continue;
                    long open = v & ~of[f == 0 ? i + w : f == 1 ? i - w : f == 2 ? i + layer : i - layer];
                    while (open != 0) {
                        int a = Long.numberOfTrailingZeros(open), n = Long.numberOfTrailingZeros(~(open >>> a));
                        float p = (float) (left + a * g), q = (float) (left + (a + n) * g);
                        if (f < 2) {
                            float yy = f == 0 ? ay + s : ay;
                            quad(vc, m, c, p, yy, az, p, yy, az + s, q, yy, az + s, q, yy, az);
                        } else {
                            float zz = f == 2 ? az + s : az;
                            quad(vc, m, c, p, ay, zz, q, ay, zz, q, ay + s, zz, p, ay + s, zz);
                        }
                        open = a + n > 63 ? 0 : open & -1L << a + n;
                    }
                }
                for (int f = 0; f < 2; f++) {
                    // (up the side of it as one, from the lowest)
                    long open = bare(of, i, k, f == 0) & ~bare(of, i - w, k, f == 0);
                    for (; open != 0; open &= open - 1) {
                        int a = Long.numberOfTrailingZeros(open), n = 1;
                        float xx = (float) (left + (a + (f == 0 ? 1 : 0)) * g);
                        if (f == 0 ? xx <= 0 : xx >= 0) continue;
                        while (y + n < tall && (bare(of, i + n * w, k, f == 0) >>> a & 1) != 0) n++;
                        quad(vc, m, c, xx, ay, az, xx, ay, az + s, xx, ay + n * s, az + s, xx, ay + n * s, az);
                    }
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
