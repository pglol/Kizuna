package net.pglol.katamod.wear;

import java.util.Random;

/**
 * A solid piece: a box on a limb, in Minecraft's own model pixels for that limb (see Paint for where things are), with every face
 * painted pixel by pixel, two to each of Minecraft's. It can be turned about a point, tapered towards its bottom, and left to hang.
 */
public final class Box {
    public final Limb limb;
    public final float x, y, z, w, h, d;
    /** Turned about (px, py, pz), degrees: x first, then y, then z. */
    public float px, py, pz, rx, ry, rz;
    /** How wide and deep the bottom end is against the top (1: the same; 0: a point). */
    public float taper = 1, taperDeep = 1;
    /** 0 stiff .. 1 hangs free, from (px, py, pz). */
    public float hang;
    /** Only seen from close by (a button, a stitch, a small lock): left out further off, so a crowd stays quick. */
    public boolean small;
    /** 0 always there; 1 only with the eyes half shut, 2 only with them shut (see Looks2D). */
    public int when;
    /** Its eight corners just where they are, instead of a box (numbered as in corners()). */
    public float[][] free;
    /** Hair, for a hat to press down (see Paint.tuck). */
    public boolean hair;
    /** Each face's pixels, across then down: RIGHT FRONT LEFT BACK TOP BOTTOM. 0 isn't there at all. */
    public final int[][] faces = new int[6][];
    public final int pw, ph, pd;
    private final Random r;

    Box(Limb limb, float x, float y, float z, float w, float h, float d, long seed) {
        this.limb = limb;
        this.x = x;
        this.y = y;
        this.z = z;
        this.w = w;
        this.h = h;
        this.d = d;
        pw = Math.max(1, Math.round(w * 2));
        ph = Math.max(1, Math.round(h * 2));
        pd = Math.max(1, Math.round(d * 2));
        px = x + w / 2;
        py = y;
        pz = z + d / 2;
        r = new Random(seed);
        for (int f = 0; f < 6; f++) faces[f] = new int[across(f) * down(f)];
    }

    public int across(int f) {
        return f == Paint.RIGHT || f == Paint.LEFT ? pd : pw;
    }

    public int down(int f) {
        return f == Paint.TOP || f == Paint.BOTTOM ? pd : ph;
    }

    /** One colour all over, a little uneven, darker underneath and towards the bottom. */
    public Box fill(int rgb) {
        return fade(rgb, Paint.mul(rgb, 0.9f));
    }

    /** From one colour at the top to another at the bottom, in the same uneven way. */
    public Box fade(int top, int bottom) {
        for (int f = 0; f < 6; f++) for (int j = 0; j < down(f); j++) for (int i = 0; i < across(f); i++) {
            float k = f == Paint.TOP ? 0 : f == Paint.BOTTOM ? 1 : ph == 1 ? 0 : j / (float) (ph - 1);
            float lit = f == Paint.TOP ? 1.06f : f == Paint.BOTTOM ? 0.8f : f == Paint.BACK ? 0.95f : f == Paint.FRONT ? 1 : 0.97f;
            faces[f][j * across(f) + i] = 0xFF000000 | Paint.mul(Paint.mix(top, bottom, k), lit + (r.nextFloat() - 0.5f) * 0.06f);
        }
        return this;
    }

    /** Hair: strands that run down it, lighter and darker side by side, a sheen near the top, darker at the tips. */
    public Box strands(int root, int tip) {
        for (int f = 0; f < 6; f++) {
            int n = across(f), m = down(f);
            for (int i = 0; i < n; i++) {
                float s = 0.9f + r.nextFloat() * 0.2f;
                for (int j = 0; j < m; j++) {
                    float k = f >= Paint.TOP ? f == Paint.TOP ? 0 : 1 : m == 1 ? 0.4f : j / (float) (m - 1);
                    float sheen = f < Paint.TOP && m > 3 && (j == 1 || j == 2 && (i & 1) == 0) ? 1.14f : 1;
                    faces[f][j * n + i] = 0xFF000000 | Paint.mul(Paint.mix(root, tip, k * k), s * sheen * (f == Paint.BOTTOM ? 0.8f : f == Paint.TOP ? 1.05f : 1) + (r.nextFloat() - 0.5f) * 0.04f);
                }
            }
        }
        hair = true;
        return this;
    }

    /** One pixel of a face. */
    public Box px(int face, int i, int j, int rgb) {
        if (i >= 0 && j >= 0 && i < across(face) && j < down(face)) faces[face][j * across(face) + i] = 0xFF000000 | rgb;
        return this;
    }

    /** A rectangle of a face. */
    public Box rect(int face, int i0, int j0, int i1, int j1, int rgb) {
        for (int j = j0; j <= j1; j++) for (int i = i0; i <= i1; i++) px(face, i, j, rgb);
        return this;
    }

    /** A hole: nothing there. */
    public Box hole(int face, int i, int j) {
        if (i >= 0 && j >= 0 && i < across(face) && j < down(face)) faces[face][j * across(face) + i] = 0;
        return this;
    }

    /** Leaves a whole face off. */
    public Box open(int face) {
        java.util.Arrays.fill(faces[face], 0);
        return this;
    }

    public Box turn(float degX, float degY, float degZ) {
        rx = degX;
        ry = degY;
        rz = degZ;
        return this;
    }

    /** Where it's turned about and hangs from (at first: the middle of its top). */
    public Box about(float ax, float ay, float az) {
        px = ax;
        py = ay;
        pz = az;
        return this;
    }

    public Box taper(float wide, float deep) {
        taper = wide;
        taperDeep = deep;
        return this;
    }

    public Box small() {
        small = true;
        return this;
    }

    /** How high the middle of it is. */
    double middle() {
        if (free == null) return y + h * 0.35;
        double s = 0;
        for (float[] c : free) s += c[1] / 8;
        return s;
    }

    /** Cloth, as it's drawn in an anime: three clean tones, folds that run slantwise, a darker hem, the light on the upper edge. how: how creased (0 pressed .. 1). */
    public Box cloth(int rgb, double how) {
        int dark = Paint.mul(rgb, 0.8f), deep = Paint.mul(rgb, 0.66f), light = Paint.mul(rgb, 1.1f);
        for (int f = 0; f < 6; f++) {
            int n = across(f), m = down(f);
            int base = f == Paint.BOTTOM ? deep : f == Paint.BACK ? Paint.mul(rgb, 0.95f) : rgb;
            for (int j = 0; j < m; j++) for (int i = 0; i < n; i++) {
                int c = base;
                if (f < Paint.TOP) {
                    if (j == m - 1 && m > 2) c = dark;
                    else if (i == 0 || i == n - 1) c = Paint.mul(base, 0.92f);
                    else if (j == 0) c = Paint.mul(base, 1.08f);
                }
                px(f, i, j, Paint.mul(c, 0.985f + r.nextFloat() * 0.03f));
            }
            if (f >= Paint.TOP || n < 3 || m < 4) continue;
            int folds = (int) Math.round(how * (0.6 + n * m / 70.0));
            for (int q = 0; q < folds; q++) {
                int i = r.nextInt(n), j = 1 + r.nextInt(Math.max(1, m - 3)), way = r.nextBoolean() ? 1 : -1, l = 3 + r.nextInt(3 + m / 4);
                for (int s = 0; s < l && j + s < m - 1; s++) {
                    px(f, i, j + s, s == 0 || s == l - 1 ? Paint.mul(rgb, 0.88f) : dark);
                    if (s < l - 1) px(f, i - way, j + s, light);
                    if (r.nextInt(5) < 3) i += way;
                }
            }
        }
        return this;
    }

    /** A line of stitching or piping all the way round, this many pixels down. */
    public Box band(int j, int rgb) {
        for (int f = 0; f < 4; f++) for (int i = 0; i < across(f); i++) px(f, i, j, Paint.mul(rgb, f == Paint.BACK ? 0.94f : 1));
        return this;
    }

    public Box hang(float k) {
        hang = k;
        return this;
    }

    /** The eight corners as they're turned and tapered: [i + 2j + 4k] with i across, j down, k back. */
    float[][] corners() {
        if (free != null) return free;
        float[][] out = new float[8][];
        double a = Math.toRadians(rx), b = Math.toRadians(ry), c = Math.toRadians(rz);
        double sa = Math.sin(a), ca = Math.cos(a), sb = Math.sin(b), cb = Math.cos(b), sc = Math.sin(c), cc = Math.cos(c);
        for (int n = 0; n < 8; n++) {
            boolean low = (n & 2) != 0;
            double mx = x + w / 2, mz = z + d / 2, hw = w / 2 * (low ? taper : 1), hd = d / 2 * (low ? taperDeep : 1);
            double vx = mx + ((n & 1) == 0 ? -hw : hw) - px, vy = y + (low ? h : 0) - py, vz = mz + ((n & 4) == 0 ? -hd : hd) - pz;
            double t = vy * ca - vz * sa;
            vz = vy * sa + vz * ca;
            vy = t;
            t = vx * cb + vz * sb;
            vz = -vx * sb + vz * cb;
            vx = t;
            t = vx * cc - vy * sc;
            vy = vx * sc + vy * cc;
            vx = t;
            out[n] = new float[] {(float) (vx + px), (float) (vy + py), (float) (vz + pz)};
        }
        return out;
    }

    /** A face's corners (top left, top right, bottom right, bottom left as it's looked at), as numbers into corners(). The body's right is -x. */
    static final int[][] FACE = {
        {4, 0, 2, 6}, // RIGHT (-x): from the back to the front
        {0, 1, 3, 2}, // FRONT (-z): from its right to its left
        {1, 5, 7, 3}, // LEFT (+x): from the front to the back
        {5, 4, 6, 7}, // BACK (+z): from its left to its right
        {4, 5, 1, 0}, // TOP (-y): the back at the top
        {2, 3, 7, 6}, // BOTTOM (+y): the front at the top
    };
}
