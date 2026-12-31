package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * What's in the middle of everyone, as Focus sees it: each kind a thing of its own, that you'd know by its outline alone
 * from across the street. Drawn as from in front of them (x across the chest, y up it, z out of it), about a quarter of a block each way.
 */
final class Souls {
    private Souls() { }

    private static double h(long n) {
        return Pixels.hash(n);
    }

    private static int mix(int a, int b, double k) {
        int r = a >> 16 & 255, g = a >> 8 & 255, l = a & 255;
        return (int) (r + ((b >> 16 & 255) - r) * k) << 16 | (int) (g + ((b >> 8 & 255) - g) * k) << 8 | (int) (l + ((b & 255) - l) * k);
    }

    /** `s` its size (1: whole), `gone`: how much of it's out of there already (the dragon's, from its head). */
    static void draw(Pixels px, int style, double s, int body, int light, int hot, double t, double gone, long id) {
        switch (style) {
            case Spirit.BLAZE -> blaze(px, s, body, light, hot, t);
            case Spirit.SHROUD -> water(px, s, body, light, hot, t);
            case Spirit.NIGHT -> moon(px, s, body, light, hot, t);
            case Spirit.CINDER -> coal(px, s, body, light, hot, t);
            case Spirit.STORM -> bolts(px, s, light, hot, t, id);
            case Spirit.VOID -> hole(px, s, body, light, hot, t);
            case Spirit.INFINITY -> loop(px, s, body, light, hot, t);
            case Spirit.DRAGON -> dragon(px, s, body, light, hot, t, gone);
            case Spirit.BLOOM -> lotus(px, s, body, light, hot, t);
            case Spirit.RESONANCE -> figure(px, s, body, light, hot, t);
            case Spirit.MURMUR -> bird(px, s, body, light, hot, t);
            default -> magnet(px, s, body, light, hot, t);
        }
    }

    // A fire: three tongues off one root, the middle one tallest, white at the heart of it; embers up off the ends.
    private static void blaze(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g;
        for (int k = 0; k < 3; k++) {
            double x0 = (k == 0 ? 0 : k == 1 ? -0.085 : 0.09) * s, tall = (k == 0 ? 0.42 : 0.24 + 0.05 * Math.sin(t * 4.1 + k * 2)) * s * (1 + 0.07 * Math.sin(t * 7 + k)), broad = (k == 0 ? 0.105 : 0.06) * s;
            for (double y = 0; y < tall; y += g) {
                double u = y / tall, w = broad * Math.sqrt(Math.min(1, u / 0.22 + 0.25)) * Math.pow(1 - u, 0.75), x = x0 * (1 + 0.6 * u) + 0.075 * s * u * Math.sin(t * 5.5 - u * 5 + k * 1.7);
                for (double a = -w; a <= w; a += g * 0.9) for (double z = -w * 0.6; z <= w * 0.6; z += g * 0.9) {
                    double in = Math.abs(a) / Math.max(g, w);
                    if (Math.hypot(a, z / 0.6) <= Math.max(g, w)) px.put(x + a, -0.2 * s + y, z, in + 0.75 * u < 0.62 ? hot : in + 0.6 * u < 1.05 ? light : body);
                }
            }
        }
        for (int k = 0; k < 5; k++) {
            double q = (t * (0.7 + 0.3 * h(k)) + h(k * 7L)) % 1;
            px.put((0.13 * (h(k * 3L) - 0.5) * 2 + 0.04 * Math.sin(t * 4 + k)) * s, (0.02 + 0.3 * q) * s, 0, q < 0.45 ? hot : q < 0.8 ? light : body);
        }
    }

    // Water: a round of it held in nothing, half full, and it slops; a drop jumps out of the top of it and falls back.
    private static void water(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g, r = 0.2 * s, lean = 0.4 * Math.sin(t * 1.5);
        int deep = mix(body, 0x081428, 0.35);
        for (double x = -r; x <= r; x += g * 0.9) {
            double top = (0.015 + 0.022 * Math.sin(x / s * 21 + t * 3.4)) * s + x * lean;
            for (double y = -r; y <= r; y += g * 0.9) {
                double off = Math.hypot(x, y);
                if (off > r) continue;
                // (what holds it: a thin round of light, and a glint)
                if (off > r - g * 1.1) px.put(x, y, 0, x < -0.3 * r && y > 0.45 * r ? hot : light);
                if (y > top || off > r - g * 1.6) continue;
                double z = Math.sqrt(r * r - off * off) * 0.8, down = top - y;
                double wave = Math.sin(x / s * 26 + 3 * Math.sin(y / s * 19 + t * 1.3) + t * 1.8);
                int rgb = down < g * 1.3 ? hot : wave > 0.72 && down < 0.16 * s ? light : down < 0.1 * s ? body : deep;
                for (double d = 0; d <= z; d += g * 0.9) {
                    px.put(x, y, d, rgb);
                    px.put(x, y, -d, rgb);
                }
            }
        }
        double q = t * 0.55 % 1, up = 0.03 + 0.62 * q * (1 - q) * 0.9;
        if (q < 0.94) px.ball(0.03 * s, up * s, 0, 0.022 * s, hot);
    }

    // Night: a black moon, nearly shut, lit only along the inside of it, with a few stars in its arms; the dark runs off its lower end.
    private static void moon(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g, r = 0.215 * s, tip = 0.35 + 0.08 * Math.sin(t * 0.7), ox = 0.085 * s * Math.cos(tip), oy = 0.085 * s * Math.sin(tip), in = 0.165 * s;
        for (double x = -r; x <= r; x += g * 0.9) for (double y = -r; y <= r; y += g * 0.9) {
            double off = Math.hypot(x, y), hollow = Math.hypot(x - ox, y - oy) - in;
            if (off > r || hollow < 0) continue;
            double z = 0.055 * s * Math.sqrt(Math.max(0, 1 - Math.pow(off / r, 6))) * Math.min(1, hollow / (0.05 * s) + 0.35);
            for (double d = -z; d <= z; d += g * 0.9) px.put(x, y, d, hollow < g * 1.2 ? light : body);
        }
        for (int k = 0; k < 4; k++) {
            double a = 1.6 * k + 0.6, far = (0.035 + 0.055 * h(k * 5L)) * s, on = Math.sin(t * (1.1 + 0.5 * h(k)) + k * 2.2);
            if (on < -0.3) continue;
            double x = ox + Math.cos(a) * far, y = oy + Math.sin(a) * far;
            px.put(x, y, 0, hot);
            if (on > 0.55) for (int d = -1; d <= 1; d += 2) {
                px.put(x + d * g, y, 0, light);
                px.put(x, y + d * g, 0, light);
            }
        }
        for (int k = 0; k < 5; k++) {
            double q = (t * 0.3 + h(k * 11L)) % 1, x = (-0.13 + 0.045 * k) * s, from = -Math.sqrt(Math.max(0, r * r - x * x));
            for (double y = 0; y < 0.06 * s * (1 - q); y += g) px.put(x, from - 0.13 * s * q * q + y, 0, body);
        }
    }

    private static final Vec3d[] FACETS = new Vec3d[13];

    static {
        for (int k = 0; k < FACETS.length; k++) {
            double up = 1 - 2 * (k + 0.5) / FACETS.length, w = Math.sqrt(1 - up * up), a = k * 2.399963 + 0.7 * h(k * 17L);
            FACETS[k] = new Vec3d(Math.cos(a) * w, up, Math.sin(a) * w);
        }
    }

    // Cinder: one lump of coal, all flat faces and corners, cracked through; it draws breath, and the cracks open and burn.
    private static void coal(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g, breath = 0.5 + 0.5 * Math.sin(t * 1.5), most = 0.23 * s;
        int black = mix(body, 0x120C0C, 0.8), grey = mix(body, 0x2A2020, 0.6);
        for (double x = -most; x <= most; x += g) for (double y = -most; y <= most; y += g) for (double z = -most; z <= most; z += g) {
            double best = -9, next = -9;
            int face = 0;
            for (int k = 0; k < FACETS.length; k++) {
                double d = (x * FACETS[k].x + y * FACETS[k].y + z * FACETS[k].z) / (0.86 + 0.28 * h(k * 29L));
                if (d > best) {
                    next = best;
                    best = d;
                    face = k;
                } else if (d > next) next = d;
            }
            double skin = 0.165 * s, gap = best - next;
            boolean crack = gap < (0.012 + 0.014 * breath) * s;
            if (best > skin + (crack ? -g : 0.012 * s * breath) || best < skin - g * 2.4) continue;
            px.put(x, y, z, crack ? breath + 0.3 * Math.sin(t * 5 + face) > 0.45 ? hot : light : h(face * 41L) > 0.5 ? grey : black);
        }
        for (int k = 0; k < 5; k++) {
            double q = (t * 0.55 + h(k * 13L)) % 1;
            px.put((0.12 * (h(k * 3L + (long) (t * 0.55 + h(k * 13L))) - 0.5) * 2 + 0.03 * Math.sin(t * 3 + k)) * s, (0.14 + 0.2 * q) * s, 0, q < 0.4 ? hot : q < 0.75 ? light : body);
        }
    }

    // Storm: lightning with nowhere to go. A point too bright to look at, and bolts off it, kinked and forked, struck again every moment somewhere else.
    private static void bolts(Pixels px, double s, int light, int hot, double t, long id) {
        long shake = (long) (t * 17);
        Vec3d o = new Vec3d((h(shake) - 0.5) * 0.03 * s, (h(shake + 5) - 0.5) * 0.03 * s, 0);
        px.ball(o.x, o.y, o.z, 0.034 * s, 0xFFFFFF);
        for (int k = 0; k < 7; k++) {
            double run = t * (8 + 4 * h(k)) + h(k * 3L), since = run - Math.floor(run);
            long own = id * 31 + k * 7919L + (long) run * 104729L;
            if (h(own) < 0.2) continue;
            double a = Math.PI * 2 * (k + 0.8 * h(own + 1)) / 7, far = (0.17 + 0.12 * h(own + 2)) * s;
            strike(px, o, new Vec3d(o.x + Math.cos(a) * far, o.y + Math.sin(a) * far, (h(own + 3) - 0.5) * 0.2 * s), own, since < 0.45 ? 0xFFFFFF : hot, since < 0.6 ? hot : light, 0.3, true);
        }
        // (and it crawls along whatever it is that's keeping it in)
        for (int k = 0; k < 3; k++) {
            long own = id + k * 613L + (long) (t * 9 + k * 0.33) * 7919L;
            if (h(own) < 0.25) continue;
            double a = Math.PI * 2 * h(own + 1);
            Vec3d was = null;
            for (int i = 0; i < 5; i++) {
                double r = (0.235 + 0.035 * (h(own + 10 + i) - 0.5) * 2) * s, b = a + i * 0.2;
                Vec3d p = new Vec3d(Math.cos(b) * r, Math.sin(b) * r, 0);
                if (was != null) px.line(was, p, i % 2 == 0 ? light : hot);
                was = p;
            }
        }
    }

    private static void strike(Pixels px, Vec3d from, Vec3d to, long own, int near, int far, double kink, boolean forks) {
        Vec3d line = to.subtract(from), side = new Vec3d(-line.y, line.x, 0), was = from;
        for (int i = 1; i <= 5; i++) {
            Vec3d p = i == 5 ? to : from.add(line.multiply(i / 5.0)).add(side.multiply((h(own + 20 + i) * 0.7 + 0.3) * (i % 2 == 0 ? kink : -kink)));
            px.line(was, p, i < 4 ? near : far);
            if (forks && (i == 2 || i == 3) && h(own + 40 + i) < 0.6) strike(px, p, p.add(line.multiply(0.42)).add(side.multiply((h(own + 50 + i) < 0.5 ? -1 : 1) * 0.4)), own + 97 * i, far, far, 0.22, false);
            was = p;
        }
    }

    // Void: a black sun, its edge alight, and a wide flat ring of what's falling in, tipped, faster the nearer it is.
    private static void hole(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g, r = 0.092 * s;
        for (double q = 0.12 * s; q < 0.285 * s; q += g * 0.8) {
            double out = (q / s - 0.12) / 0.165;
            for (double a = 0; a < Math.PI * 2; a += g * 0.8 / q) {
                double turn = a + t * (3.6 - 2.4 * out), clump = Math.sin(turn * 3 + out * 9) + 0.6 * Math.sin(turn * 7 - out * 5);
                if (clump < -0.55 + 1.1 * out) continue;
                px.put(Math.cos(a) * q, Math.cos(a) * q * 0.34 + Math.sin(a) * q * 0.2, Math.sin(a) * q, out < 0.2 ? hot : out < 0.55 ? light : body);
            }
        }
        for (double a = 0; a < Math.PI * 2; a += g * 0.7 / r) for (double d = -g; d <= g; d += g) px.put(Math.cos(a) * (r + g), Math.sin(a) * (r + g), d, hot);
        px.ball(0, 0, 0, r, 0x040208);
    }

    // Infinity: the sign itself, one band crossing over itself, and light that goes round it and round it and never gets to the end.
    private static void loop(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g;
        for (double a = 0; a < Math.PI * 2; a += 0.022) {
            double k = 1 + Math.sin(a) * Math.sin(a), x = 0.285 * Math.cos(a) / k, y = 0.33 * Math.sin(a) * Math.cos(a) / k, z = 0.07 * Math.sin(a);
            double run = ((a / (Math.PI * 2) * 2 - t * 0.55) % 1 + 1) % 1, fat = (0.017 + 0.02 * Math.pow(run, 4)) * s;
            px.ball(x * s, (y + 0.012 * Math.sin(t * 1.6)) * s, z * s, Math.max(fat, g * 0.9), run > 0.93 ? 0xFFFFFF : run > 0.74 ? hot : run > 0.4 ? light : body);
        }
        // (half the way to the middle, and half again)
        for (int k = 0; k < 12; k++) {
            double q = (t * 0.25 + k / 12.0) % 1, far = 0.27 * Math.pow(0.5, q * 5), a = k * 2.399963;
            px.put(Math.cos(a) * far * s, Math.sin(a) * far * s, 0, q > 0.5 ? hot : light);
        }
    }

    // The dragon, asleep: wound up on itself, tail outermost, its head laid down in the middle of it with its eyes shut. It breathes.
    private static void dragon(Pixels px, double s, int body, int light, int hot, double t, double gone) {
        double g = px.g, breath = Math.sin(t * 1.25);
        int gold = mix(hot, 0xFFDF90, 0.6), deep = mix(body, 0x100810, 0.45), dark = mix(body, 0x100810, 0.72), face = mix(light, body, 0.25);
        int n = (int) (1.3 * s / (g * 0.7));
        for (int i = n; i >= (int) Math.ceil(gone * n); i--) {
            double u = i / (double) n, a = -2.2 - 8.2 * u, r = (0.075 + 0.155 * Math.pow(u, 0.9)) * s, fat = 0.04 * s * Math.pow(1 - u, 0.5) * (1 + (0.09 + 0.05 * breath) * Math.sin(Math.PI * Math.min(1, u * 1.6)));
            double ca = Math.cos(a), sa = Math.sin(a), x = ca * r, y = sa * r * 0.94 - 0.01 * s;
            for (double b = 0; b < Math.PI * 2; b += g * 0.8 / Math.max(g, fat)) {
                double o = Math.cos(b), z = Math.sin(b);
                boolean scale = (i / 3 + (int) Math.floor(b / 0.8)) % 2 == 0;
                px.put(x + ca * o * fat, y + sa * o * fat, z * fat * 1.5, o < -0.45 || o > 0.93 ? dark : scale ? body : mix(body, deep, 0.5));
            }
            // (its back's the outside of the coil: a row of fins down it; a tuft at the end of the tail)
            if (i % 5 < 2 && u > 0.06 && u < 0.93) for (double d = fat; d < fat + 0.024 * s; d += g * 0.8) px.put(x + ca * d, y + sa * d, 0, gold);
            if (u > 0.93) for (int k = -1; k <= 1; k++) px.put(x + ca * (fat + k * g), y + sa * (fat + k * g), k * g, gold);
        }
        if (gone > 0.02) return;
        // The head, seen from the side of it, chin down on its own neck, nose to the left.
        double hx = 0.035 * s, hy = (-0.012 + 0.006 * breath) * s;
        s *= 1.4;
        for (double x = -0.115; x <= 0.055; x += g * 0.8 / s) {
            double q = (x + 0.115) / 0.17, top = q < 0.5 ? 0.018 + 0.022 * q : 0.03 + 0.03 * Math.sin(Math.PI * (q - 0.35)), low = q < 0.6 ? -0.022 : -0.034;
            for (double y = low; y <= top; y += g * 0.8 / s) for (double z = -1; z <= 1; z += 0.25)
                px.put(hx + x * s, hy + y * s, z * 0.075 * s, y < low + 0.007 || y > top - 0.006 ? dark : y > -0.009 && y < -0.002 && q < 0.62 ? dark : y > top - 0.016 ? hot : face);
        }
        for (int side = -1; side <= 1; side += 2) {
            double z = side * (0.075 * s + g);
            // (shut: a line, down at the ends)
            for (double x = -0.036; x <= 0.012; x += g * 0.8 / s) for (int d = 0; d < 2; d++) px.put(hx + x * s, hy - d * g + (0.012 - 9 * (x + 0.012) * (x + 0.012) - 0.002) * s, z, 0x0A0508);
            px.put(hx - 0.098 * s, hy + 0.008 * s, z, 0x0A0508);
            // Horns, laid back; a whisker, hanging.
            for (double x = 0; x < 1; x += 0.08) {
                px.ball(hx + (0.03 + 0.095 * x) * s, hy + (0.045 + 0.05 * x + 0.025 * x * x) * s, side * (0.05 + 0.03 * x) * s, g * 0.6 * (1.4 - x), gold);
                if (x > 0.35 && x < 0.75) px.put(hx + (0.03 + 0.095 * 0.4) * s + (x - 0.35) * 0.02 * s, hy + (0.07 + (x - 0.35) * 0.14) * s, side * 0.065 * s, gold);
                px.put(hx + (-0.1 - 0.035 * x) * s, hy + (-0.005 - 0.085 * x * x + 0.012 * Math.sin(t * 1.3 + x * 3)) * s, z * 0.9, gold);
            }
        }
        // (a breath of light out of its nose)
        double q = t * 1.25 / (Math.PI * 2) % 1;
        if (q > 0.5) for (int k = 0; k < 3; k++) {
            double o = (q - 0.5) * 2 - k * 0.12;
            if (o > 0) px.put(hx + (-0.13 - 0.09 * o) * s, hy + (0.01 + 0.07 * o * o + 0.012 * k) * s, 0, o < 0.5 ? hot : light);
        }
    }

    // Bloom: a lotus, two rounds of petals that open and shut as they breathe, gold at the heart; a ring going out on the water it's sat on.
    private static void lotus(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g, breath = 0.5 + 0.5 * Math.sin(t * 1.2);
        for (int row = 0; row < 2; row++) for (int k = 0; k < (row == 0 ? 8 : 6); k++) {
            double a = Math.PI * 2 * (k + 0.5 * row) / (row == 0 ? 8 : 6) + 0.2, open = row == 0 ? 0.95 + 0.42 * breath : 0.35 + 0.35 * breath, long_ = (row == 0 ? 0.27 : 0.23) * s;
            double x = 0, y = -0.13 * s, step = g * 0.7;
            for (double d = 0; d < long_; d += step) {
                double u = d / long_, lean = open * (1.25 - 0.75 * u), w = 0.062 * s * Math.pow(Math.sin(Math.PI * Math.min(1, 0.12 + 0.88 * u)), 0.8);
                x += Math.sin(lean) * step;
                y += Math.cos(lean) * step;
                for (double e = -w; e <= w; e += g * 0.8) px.put(Math.cos(a) * x - Math.sin(a) * e, y + 0.1 * Math.abs(e), Math.sin(a) * x + Math.cos(a) * e, u > 0.8 || Math.abs(e) > w - g * 0.8 ? hot : u > 0.4 ? light : body);
            }
        }
        for (int k = 0; k < 9; k++) px.put(Math.cos(k * 2.4) * 0.03 * s, (-0.06 + 0.012 * Math.sin(t * 2 + k)) * s, Math.sin(k * 2.4) * 0.03 * s, 0xFFE08A);
        double q = t * 0.35 % 1, r = (0.08 + 0.2 * q) * s;
        for (double a = 0; a < Math.PI * 2; a += g * 1.3 / r) if (q < 0.85) px.put(Math.cos(a) * r, -0.16 * s, Math.sin(a) * r, q < 0.5 ? light : body);
    }

    // Resonance: a round plate of sand, stood up to be seen, ringing: the sand runs to where it's still and draws a figure, and then another.
    private static void figure(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g, r = 0.235 * s, beat = t * 0.45, own = Math.floor(beat), into = MathHelper.clamp((beat - own) / 0.3, 0, 1);
        int[][] notes = {{1, 2}, {2, 3}, {1, 4}, {3, 4}, {2, 5}};
        int[] now = notes[(int) (own % 5)], was = notes[(int) ((own + 4) % 5)];
        for (double x = -r; x <= r; x += g * 0.9) for (double y = -r; y <= r; y += g * 0.9) {
            double off = Math.hypot(x, y);
            if (off > r) continue;
            if (off > r - g * 1.1) {
                px.put(x, y, 0, Math.sin(Math.atan2(y, x) * 2 + t * 3) > 0.6 ? hot : light);
                continue;
            }
            double f = MathHelper.lerp(into, still(was, x / r, y / r), still(now, x / r, y / r));
            if (f < 0.3) px.put(x, y, (0.012 + 0.03 * (1 - into)) * s * Math.sin(t * 60 + x * 900), f < 0.1 ? hot : f < 0.2 ? light : body);
        }
        // (struck, it's heard: a thin round of it going out past the edge)
        double q = (beat - own) * 2.2, far = r * (1 + 0.32 * q);
        if (q < 1) for (double a = 0; a < Math.PI * 2; a += g * 2.2 / far) px.put(Math.cos(a) * far, Math.sin(a) * far, 0, q < 0.5 ? light : body);
    }

    private static double still(int[] n, double x, double y) {
        double a = Math.PI * n[0] * 0.5, b = Math.PI * n[1] * 0.5;
        return Math.abs(Math.cos(a * x) * Math.cos(b * y) + Math.cos(b * x) * Math.cos(a * y));
    }

    // Murmur: a hundred of them that are, for as long as it lasts, one bird, beating its wings; and a few always catching up.
    private static void bird(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g, flap = Math.sin(t * 4.2), up = 0.02 - 0.02 * flap;
        for (int k = 0; k < 190; k++) {
            double w = 2 * h(k * 3L) - 1, side = Math.signum(w), out = Math.pow(Math.abs(w), 0.85), chord = h(k * 5L);
            double bend = 0.55 * flap - 0.5 * out * Math.cos(t * 4.2 - 0.6), x = side * out * 0.285 * (1 - 0.16 * Math.abs(flap)), y = up + out * 0.24 * bend + 0.05 * out - (0.02 + 0.075 * (1 - out)) * chord;
            double stray = Math.pow(h(k * 7L), 9) * 0.1, a = t * 3 + k;
            px.put((x + stray * Math.cos(a)) * s, (y + stray * Math.sin(a)) * s, (0.05 * (chord - 0.5) + stray * Math.sin(a * 0.7)) * s, out > 0.72 ? hot : k % 3 == 0 ? body : light);
        }
        // Its body, its head turned, and a forked tail.
        for (double u = 0; u <= 1; u += 0.05) px.ball(0, (up + 0.055 - 0.15 * u) * s, 0, (0.03 * Math.sin(Math.PI * (0.2 + 0.75 * u))) * s, u < 0.3 ? light : body);
        px.ball(0.008 * s, (up + 0.078) * s, 0, 0.024 * s, light);
        for (double x = 0; x < 0.035; x += g * 0.7 / s) px.put((0.03 + x) * s, (up + 0.078 - 0.2 * x) * s, 0, hot);
        for (int e = -1; e <= 1; e += 2) for (double d = 0; d < 0.085; d += g * 0.7 / s) px.put(e * (0.008 + 0.55 * d) * s, (up - 0.09 - d) * s, 0, d > 0.06 ? hot : light);
    }

    // Lodestone: a black ball of needles, that bristles and lies down again, and the lines it draws in the air from its one end to the other.
    private static void magnet(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g;
        int black = mix(body, 0x07070C, 0.78);
        px.ball(0, 0, 0, 0.082 * s, black);
        for (int k = 0; k < 34; k++) {
            double y = 1 - 2 * (k + 0.5) / 34, w = Math.sqrt(1 - y * y), a = k * 2.399963, pull = Math.pow(Math.max(0, Math.sin(t * 1.9 - y * 1.6)), 2), long_ = (0.115 + 0.03 * Math.abs(y) + 0.055 * pull) * s;
            for (double d = 0.06 * s; d < long_; d += g * 0.8) px.put(Math.cos(a) * w * d, y * d, Math.sin(a) * w * d, d > long_ - g * 1.2 ? pull > 0.5 ? hot : light : pull > 0.5 && d > long_ - g * 2.2 ? body : black);
        }
        for (int side = -1; side <= 1; side += 2) for (int lane = 0; lane < 2; lane++) for (double a = 0.42; a < Math.PI - 0.42; a += 0.05) {
            double r = (0.215 + 0.07 * lane) * Math.pow(Math.sin(a), 1.3) * s, q = ((a * 2.6 + t * 1.4 + lane * 0.4) % 1 + 1) % 1;
            if (q < 0.55 && r > 0.1 * s) px.put(side * r * Math.sin(a), r * Math.cos(a) * 1.25 + 0.05 * Math.cos(a) * s, 0, q > 0.42 ? hot : lane == 0 ? light : body);
        }
    }
}
