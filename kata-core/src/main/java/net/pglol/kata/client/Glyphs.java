package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Things with a face to them, for the auras and their souls: words, and a demon's mask. Put down in Pixels, turned any way. */
public final class Glyphs {
    private Glyphs() {}

    /** Seventeen rows of seventeen, the leftmost the lowest bit. */
    private static final int[][] WORDS = {
        {0xc00, 0xffbf, 0xffbf, 0xc980, 0xc980, 0xffbf, 0xc9bf, 0xc98c, 0xff84, 0x1a36, 0x5b26, 0xdb7e, 0x1fb7f, 0x3983, 0x119c0, 0x1f8f0, 0x1f820}, // 魂
        {0x1800, 0x187f, 0x1ffff, 0x1ff8c, 0x1998c, 0xd98c, 0x1986, 0xffbe, 0x1ffbf, 0xc5b7, 0xcdb7, 0x6db6, 0x39be, 0x38fe, 0xfcf6, 0x1cfe6, 0x10340}, // 破
        {0x18, 0x1ff98, 0x1ff98, 0x307f, 0x307f, 0x3018, 0x3018, 0x3018, 0x3078, 0x307e, 0x301f, 0x3019, 0x3018, 0x3018, 0x3018, 0x3c1e, 0x3c0e}, // 打
        {0x380, 0x180, 0x180, 0x4180, 0xc398, 0x6398, 0x638c, 0x338c, 0x3786, 0x6c0, 0xec0, 0xce0, 0x1c70, 0x3838, 0xf01c, 0x1e00f, 0x8002}, // 火
        {0x180, 0x180, 0x7ffc, 0x7ffc, 0x618c, 0x7ffc, 0x7ffc, 0x618c, 0x7ffc, 0x7ffc, 0x1360, 0x5b60, 0xdb30, 0xff30, 0x1831c, 0x1ff0f, 0xfe03}, // 鬼
        {0x1ffff, 0x1ffff, 0x180, 0x180, 0x180, 0xfffe, 0xfffe, 0x380, 0x3c0, 0x6c0, 0xee0, 0x1c70, 0x3838, 0xf01e, 0x1e00f, 0x8002, 0x0}, // 天
        {0x1c00, 0x79fc, 0xc9fc, 0x8800, 0x1ffff, 0x1ffff, 0x1800, 0x1860, 0x186c, 0x1bec, 0x1bec, 0x186c, 0x306c, 0x1376c, 0x1f7fc, 0x1e07f, 0xc007}, // 武
        {0xc0, 0x3e0, 0xf80, 0x600, 0x0, 0x60, 0x4060, 0x606c, 0xe06e, 0xc066, 0x1c066, 0x18066, 0x19867, 0x9863, 0x1860, 0x1fe0, 0xfc0}, // 心
        {0x180, 0x180, 0x180, 0x180, 0xfffe, 0xfffe, 0xe180, 0xe1c0, 0xe0c0, 0xe0c0, 0x60c0, 0x6060, 0x6070, 0x6038, 0x601c, 0x7e0f, 0x3e06}, // 力
        {0x380, 0x2180, 0x6198, 0x3398, 0x1f8c, 0x6c0, 0x1c70, 0xf83c, 0xe39e, 0xe19a, 0x3398, 0x1b8c, 0x6cc, 0xce0, 0x3878, 0x1f01f, 0xc006}, // 炎
        {0x180, 0x180, 0x1ffff, 0xfffe, 0x8002, 0x186e3, 0xc660, 0xfe38, 0x7e1e, 0x4, 0x7ffc, 0x7ffc, 0x180, 0x180, 0x180, 0x1ffff, 0x1ffff}, // 空
        {0x0, 0xfffe, 0xfffe, 0x180, 0x180, 0x180, 0x180, 0x7ffc, 0x7ffc, 0x180, 0x180, 0x180, 0x180, 0x180, 0x1ffff, 0x1ffff, 0x0}, // 王
    };
    /** The same, small enough for a slip of paper: eleven by eleven. */
    private static final int[][] SMALL = {
        {0x40, 0x27, 0x3f0, 0x250, 0x3f7, 0x252, 0x3f2, 0xa9, 0x2af, 0x490, 0x78c}, // 魂
        {0x100, 0x7ef, 0x522, 0x122, 0x7ee, 0x4aa, 0x4ab, 0x2aa, 0x12a, 0x2ae, 0x450}, // 破
        {0x4, 0x7e4, 0x10f, 0x104, 0x104, 0x10c, 0x107, 0x104, 0x104, 0x104, 0x186}, // 打
        {0x20, 0x20, 0x222, 0x222, 0x121, 0x50, 0x50, 0x88, 0x104, 0x202, 0x401}, // 火
        {0x8, 0x1fe, 0x112, 0x1fe, 0x112, 0x1fe, 0x48, 0x148, 0x3c8, 0x444, 0x7c3}, // 鬼
        {0x7ff, 0x20, 0x20, 0x20, 0x3fe, 0x20, 0x50, 0x88, 0x104, 0x603, 0x0}, // 天
        {0x140, 0x25e, 0x40, 0x3ff, 0x80, 0x88, 0xba, 0x10a, 0x57a, 0x60f, 0x400}, // 武
        {0x20, 0x40, 0x40, 0x0, 0x8, 0x208, 0x40a, 0x40a, 0x9, 0x108, 0x1f8}, // 心
        {0x10, 0x10, 0x3ff, 0x210, 0x210, 0x210, 0x208, 0x208, 0x204, 0x202, 0x181}, // 力
        {0x224, 0x122, 0x50, 0x18c, 0x623, 0x20, 0x224, 0x152, 0x50, 0x18c, 0x603}, // 炎
        {0x20, 0x7ff, 0x449, 0x244, 0x3c3, 0x0, 0x3fe, 0x20, 0x20, 0x20, 0x7ff}, // 空
        {0x7ff, 0x20, 0x20, 0x20, 0x20, 0x3fe, 0x20, 0x20, 0x20, 0x20, 0x7ff}, // 王
    };
    public static final int SOUL = 0, MANY = 12;
    /** The plain ones, that read from across a street: for writing large. */
    public static int bold(long n) {
        return new int[] {5, 8, 3, 11, 10, 2, 9}[(int) Math.floorMod(n, 7L)];
    }

    private static void put(Pixels px, double low, Vec3d p, int rgb) {
        if (p.y > low) px.put(p.x, p.y, p.z, rgb);
    }

    /**
     * One word, stood at `o`: `n` is the way it faces, `up` its top. `size` high; `back` is what's behind the front of it.
     * `gone` (0..1): it comes apart, bit by bit, each bit off its own way.
     */
    public static void word(Pixels px, int which, Vec3d o, Vec3d n, Vec3d up, double size, int front, int back, double gone, double low) {
        Vec3d r = up.crossProduct(n).normalize();
        double cell = size / 17, step = Math.min(cell, px.g * 0.72), deep = px.g * 0.9;
        int[] rows = WORDS[Math.floorMod(which, MANY)];
        int many = (int) Math.ceil(size / step);
        int edge = (int) Math.ceil(1.05 * Math.max(cell, px.g) / step);
        for (int j = -edge; j < many + edge; j++) for (int i = -edge; i < many + edge; i++) {
            double x = (i + 0.5) * step, y = (j + 0.5) * step;
            boolean on = ink(rows, x / cell, y / cell);
            // (behind it, the same a little fatter: it stands out from whatever's behind it)
            double out = 1.05 * Math.max(cell, px.g) / cell;
            if (!on && !ink(rows, x / cell - out, y / cell) && !ink(rows, x / cell + out, y / cell) && !ink(rows, x / cell, y / cell - out) && !ink(rows, x / cell, y / cell + out)) continue;
            Vec3d p = o.add(r.multiply(x - size / 2)).add(up.multiply(size / 2 - y));
            if (gone > 0) {
                double h = Pixels.hash(which * 7919L + (long) Math.floor(y / cell / 2) * 31L + (long) Math.floor(x / cell / 2)), q = MathHelper.clamp(gone * 1.5 - 0.5 * h, 0, 1);
                if (q > 0.9) continue;
                p = p.add(r.multiply((x - size / 2) * 1.1 * q)).add(up.multiply((size / 2 - y) * 0.5 * q - 0.25 * size * q * q)).add(n.multiply((h - 0.3) * size * q));
            }
            put(px, low, p.subtract(n.multiply(deep)), back);
            if (on) put(px, low, p, front);
        }
    }

    private static boolean ink(int[] rows, double x, double y) {
        return x >= 0 && y >= 0 && x < 17 && y < 17 && (rows[(int) y] >> (int) x & 1) != 0;
    }

    /** A slip of paper with a word brushed on it, the same from either side: `tall` high, bent by so much toward its foot (`bend`, along `n`). */
    public static void slip(Pixels px, int which, Vec3d o, Vec3d n, Vec3d up, double tall, double bend, int paper, int ink, int rim, double low) {
        Vec3d r = up.crossProduct(n).normalize();
        double cell = tall / 21, step = Math.min(cell, px.g * 0.72);
        int[] rows = SMALL[Math.floorMod(which, MANY)];
        int wide = (int) Math.ceil(15 * cell / step), high = (int) Math.ceil(tall / step);
        // (the paper, and then what's on it: turned a little, the one would eat into the other)
        for (int pass = 0; pass < 2; pass++) for (int j = 0; j < high; j++) for (int i = 0; i < wide; i++) {
            int x = Math.min(14, (int) ((i + 0.5) * step / cell)), y = Math.min(20, (int) ((j + 0.5) * step / cell));
            boolean word = x >= 2 && x < 13 && y >= 4 && y < 15 && (rows[y - 4] >> x - 2 & 1) != 0, seal = y >= 17 && y < 19 && x >= 5 && x < 10;
            int rgb = word ? ink : seal || y < 2 || y == 20 || x == 0 || x == 14 ? rim : paper;
            if (word != (pass == 1)) continue;
            double v = (j + 0.5) / high;
            put(px, low, o.add(r.multiply((i + 0.5) * step - 7.5 * cell)).add(up.multiply(tall / 2 - (j + 0.5) * step)).add(n.multiply(bend * v * v)), rgb);
        }
    }

    /** Half the mask, down from the brow; its other half's the same. b, l: skin; k: hollow; w: tooth; e: eye; B: brow; N: nose. */
    private static final String[] MASK = {
        "......bbbbbb", "....bbllllll", "...bllllblll", "..BBllllllbl", "..BBBBllllbl", "..bkBBBBllll", "..bkkkBBBBlN", "..bkeekkBBBN", "..bbkeeeekbN", "..blkkkkkkbN", "..bllbbbllNN",
        "...blllllbNN", "...bbllllbkN", "..bbkbbbbbbb", "..bwkkkkkkkk", "..bwwkwkwkwk", "..bwkkkkkkkk", "..bbkwkwkwkw", "...bbbbbbbbb", "....bllllbll", ".....bbllbbb", ".......bbbbb"};

    /** The mask, `wide` across, facing `n`; how far its jaw's dropped (0..1), and how its eyes burn (0..1). */
    public static void mask(Pixels px, Vec3d o, Vec3d n, Vec3d up, double wide, double jaw, double burn, int body, int light, int hot, double low) {
        Vec3d r = up.crossProduct(n).normalize();
        double cell = wide / 23, step = Math.min(cell, px.g * 0.72), drop = jaw * 4.5 * cell;
        int dark = 0x0B0710, many = (int) Math.ceil(23 * cell / step), high = (int) Math.ceil(22 * cell / step);
        for (int j = 0; j < high; j++) for (int i = 0; i < many; i++) {
            double x = (i + 0.5) * step, y = (j + 0.5) * step;
            int cx = Math.min(22, (int) (x / cell)), cy = Math.min(21, (int) (y / cell));
            char ch = MASK[cy].charAt(cx < 12 ? cx : 22 - cx);
            if (ch == '.') continue;
            double a = (x - wide / 2) / (wide / 2), z = (0.24 * Math.sqrt(Math.max(0, 1 - a * a)) + switch (ch) { case 'B' -> 0.09; case 'N' -> 0.13; case 'w' -> 0.1; case 'k' -> -0.07; default -> 0; }) * wide;
            int rgb = switch (ch) { case 'k' -> dark; case 'w' -> 0xFFF8E6; case 'e' -> burn > 0.5 ? 0xFFFFFF : hot; case 'B' -> light; case 'N', 'l' -> body; default -> mix(body, dark, 0.38); };
            boolean lower = cy >= 16;
            Vec3d p = o.add(r.multiply(x - wide / 2)).add(up.multiply(wide * 0.48 - y - (lower ? drop : 0))).add(n.multiply(z));
            put(px, low, p, rgb);
            put(px, low, p.subtract(n.multiply(px.g)), ch == 'k' ? dark : mix(body, dark, 0.6));
            if (cy == 16 && drop > 0) for (double d = 0; d < drop; d += step) put(px, low, p.add(up.multiply(d)).subtract(n.multiply(0.06 * wide)), dark);
        }
        // Two horns, out and up and in again; and a tusk either side.
        for (int s = -1; s <= 1; s += 2) {
            for (double u = 0; u < 1; u += 0.5 * px.g / wide) {
                double x = (0.27 + 0.33 * Math.sin(u * 2.3)) * wide, y = (0.36 + 0.78 * u * u + 0.12 * u) * wide, f = 0.085 * wide * Math.pow(1 - u, 0.8);
                Vec3d p = o.add(r.multiply(s * x)).add(up.multiply(y)).add(n.multiply((0.12 + 0.16 * u) * wide));
                if (p.y > low) px.ball(p.x, p.y, p.z, f, u > 0.78 ? hot : (int) (u * 9) % 2 == 0 ? light : mix(light, body, 0.55));
            }
            for (double u = 0; u < 1; u += 0.8 * px.g / (0.2 * wide)) {
                Vec3d p = o.add(r.multiply(s * (0.33 + 0.05 * u) * wide)).add(up.multiply((-0.2 + 0.2 * u) * wide - drop)).add(n.multiply((0.3 + 0.04 * u) * wide));
                if (p.y > low) px.ball(p.x, p.y, p.z, 0.035 * wide * (1 - u), 0xFFF8E6);
            }
        }
    }

    private static int mix(int a, int b, double k) {
        int r = a >> 16 & 255, g = a >> 8 & 255, l = a & 255;
        return (int) (r + ((b >> 16 & 255) - r) * k) << 16 | (int) (g + ((b >> 8 & 255) - g) * k) << 8 | (int) (l + ((b & 255) - l) * k);
    }
}
