package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * What's in the middle of everyone, as Focus sees it. Never a picture of anything: it's energy, so much of it in so small a
 * place, and each kind is told by what that does there (burns, sloshes, clenches, falls in, slows, runs, swells, sounds, strains). Drawn as from in front of them (x across the chest, y up it, z out of it), about a quarter of a block each way.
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
            case Spirit.NIGHT -> clench(px, s, body, light, hot, t, id);
            case Spirit.CINDER -> ember(px, s, body, light, hot, t);
            case Spirit.STORM -> bolts(px, s, light, hot, t, id);
            case Spirit.VOID -> sink(px, s, body, light, hot, t);
            case Spirit.INFINITY -> slowed(px, s, body, light, hot, t);
            case Spirit.DRAGON -> current(px, s, body, light, hot, t, gone);
            case Spirit.BLOOM -> swelling(px, s, body, light, hot, t);
            case Spirit.KOTODAMA -> sound(px, s, body, light, hot, t);
            case Spirit.MURMUR -> swarm(px, s, body, light, hot, t);
            default -> strain(px, s, body, light, hot, t);
        }
    }

    private interface Skin {
        /** How far out it comes that way (blocks), and what colour it is there: {r, rgb}. */
        void at(Vec3d d, double[] to);
    }

    /** A mass, by how far out it comes every way from the middle: a skin of it two pixels thick, and anything under that seen where it's open (r below 0). */
    private static void mass(Pixels px, Vec3d o, double most, Skin skin) {
        int n = (int) (Math.PI * 4 * most * most / (px.g * px.g) * 1.35) + 8;
        double[] is = new double[2];
        for (int k = 0; k < n; k++) {
            double up = 1 - 2 * (k + 0.5) / n, w = Math.sqrt(1 - up * up), a = k * 2.399963;
            Vec3d d = new Vec3d(Math.cos(a) * w, up, Math.sin(a) * w);
            skin.at(d, is);
            if (is[0] <= 0) continue;
            for (int i = 0; i < 2; i++) {
                double r = is[0] - i * px.g * 0.9;
                if (r > 0) px.put(o.x + d.x * r, o.y + d.y * r, o.z + d.z * r, (int) is[1]);
            }
        }
    }

    /** Slow lumps in it, never the same twice (-1..1). */
    private static double lumps(double x, double y, double z, double t) {
        return (Math.sin(x + 1.7 * Math.sin(y * 0.8 + t) + t * 0.6) + Math.sin(y * 1.2 + 1.5 * Math.sin(z * 0.9 - t * 0.8)) + Math.sin(z * 1.1 + 1.6 * Math.sin(x * 0.7 + t * 0.7) - t * 0.5)) / 3;
    }

    // Blaze: burning, so hot in the middle that it's white, and it can't be kept down: all of it goes up, and tears off at the top.
    private static void blaze(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g;
        px.ball(0, -0.09 * s, 0, (0.088 + 0.008 * Math.sin(t * 9)) * s, 0xFFFFFF);
        for (int k = 0; k < 11; k++) {
            double run = t * (1.15 + 0.5 * h(k * 5L)) + h(k * 3L), q = run - Math.floor(run);
            long own = k * 613L + (long) run * 7919L;
            double a = Math.PI * 2 * (k * 0.382 + 0.1 * h(own)), tall = (0.15 + 0.24 * h(own + 1)) * s, from = (-0.16 + 0.05 * h(own + 3) + 0.17 * q * q) * s;
            double left = Math.sin(Math.PI * Math.min(1, 0.18 + 0.82 * q)), broad = (0.036 + 0.026 * h(own + 2)) * s * left;
            for (double y = 0; y < tall; y += g * 0.9) {
                double u = y / tall, r = (0.1 + 0.055 * Math.sin(Math.PI * u) - 0.05 * u) * s, b = a + 1.1 * u + 0.35 * Math.sin(t * 6 - u * 4 + k);
                // (its root eaten away, once it's on its way)
                if (u < (q - 0.55) * 1.6) continue;
                double w = broad * Math.pow(1 - u, 0.7) * Math.min(1, 0.45 + 2 * u);
                px.ball(Math.cos(b) * r + 0.05 * s * u * Math.sin(t * 5 - u * 5 + k), from + y, Math.sin(b) * r, w, u + 0.35 * q < 0.3 ? hot : u + 0.3 * q < 0.68 ? light : body);
            }
        }
    }

    // Shroud: a great weight of it in a small place. It sags, and slews from one side to the other after itself; and a lump of it goes up, and comes down on the rest.
    private static void water(Pixels px, double s, int body, int light, int hot, double t) {
        int deep = mix(body, 0x081428, 0.4);
        double lean = Math.sin(t * 1.5), after = Math.sin(t * 1.5 - 0.9), q = t * 0.42 % 1, up = q < 0.75 ? Math.sin(Math.PI * q / 0.75) : 0, blow = q > 0.75 ? Math.exp(-(q - 0.75) * 16) : 0;
        mass(px, new Vec3d(0.035 * lean * s, -0.045 * s, 0), 0.2 * s, (d, to) -> {
            double run = d.x * 5.5 + d.y * 7 + 1.4 * Math.sin(d.z * 4 + t * 1.6) - t * 3.4, wave = Math.sin(run), flat = d.y < 0 ? 1 - 0.18 * d.y * d.y : 1 - 0.3 * d.y;
            double pull = Math.pow(Math.max(0, d.y), 8) * 0.075 * up;
            to[0] = (0.168 * flat + 0.045 * d.x * after * (1 - d.y) + 0.013 * wave + pull + 0.03 * blow * (1 - Math.abs(d.y)) - 0.05 * blow * Math.max(0, d.y)) * s;
            to[1] = wave > 0.8 ? hot : wave > 0.32 ? light : wave > -0.45 ? body : deep;
        });
        if (up > 0) {
            double y = (0.1 + 0.17 * up) * s;
            px.ball(0.05 * s * lean, y, 0, (0.03 + 0.02 * up) * s, light);
            px.ball(0.05 * s * lean - px.g, y + px.g, px.g, 0.022 * s, hot);
        }
    }

    // Night: a heart shut like a fist. It clenches, once, and again harder; and what that lets go of is edges, straight out of it, there and gone.
    private static void clench(Pixels px, double s, int body, int light, int hot, double t, long id) {
        double g = px.g, run = t * 0.62, q = run - Math.floor(run), one = Math.exp(-Math.pow((q - 0.12) * 16, 2)), two = Math.exp(-Math.pow((q - 0.28) * 14, 2)), shut = Math.min(1, 0.6 * one + two), after = q < 0.3 ? 0 : Math.exp(-(q - 0.3) * 4.2) * Math.min(1, (q - 0.3) * 30);
        int black = mix(body, 0x05030A, 0.6);
        mass(px, Vec3d.ZERO, 0.17 * s, (d, to) -> {
            double twist = Math.atan2(d.z, d.x) + 2.6 * d.y + 0.8 * Math.sin(d.y * 4 + d.x * 3 + t * 0.4), fold = Math.abs(Math.sin(twist * 1.5));
            to[0] = (0.098 - 0.03 * shut + 0.072 * fold * (1 - 0.35 * shut) + 0.012 * after) * s;
            to[1] = fold < 0.24 + 0.2 * shut ? shut > 0.35 ? hot : light : fold < 0.6 ? black : body;
        });
        if (after > 0.03) for (int k = 0; k < 9; k++) {
            long own = id + k * 613L + (long) run * 7919L;
            double a = Math.PI * 2 * (k + 0.7 * h(own)) / 9, tip = 2.2 * (h(own + 1) - 0.5), far = (0.13 + 0.17 * h(own + 2)) * Math.pow(after, 0.6) * s;
            Vec3d d = new Vec3d(Math.cos(a) * Math.cos(tip), Math.sin(a), Math.cos(a) * Math.sin(tip)).normalize(), side = new Vec3d(-d.y, d.x, 0).normalize();
            for (double x = 0; x < far; x += g * 0.8) {
                double w = 0.05 * s * (1 - x / far);
                for (double z = -w; z <= w; z += g * 0.8) px.put(d.x * (0.1 * s + x) + side.x * (z + x * 0.25), d.y * (0.1 * s + x) + side.y * (z + x * 0.25), d.z * (0.1 * s + x), z > w - g * 1.1 ? hot : z > 0 ? light : black);
            }
        }
    }

    // Cinder: heat, packed. All one solid glow that wanders about in it, brighter as it draws breath; the outside of it's always coming away as ash.
    private static void ember(Pixels px, double s, int body, int light, int hot, double t) {
        double breath = 0.5 + 0.5 * Math.sin(t * 1.5);
        int ash = mix(body, 0x241C1C, 0.72), dull = mix(body, 0x2A1010, 0.4);
        mass(px, Vec3d.ZERO, 0.19 * s, (d, to) -> {
            double heat = lumps(d.x * 4, d.y * 4 - t * 0.5, d.z * 4, t * 0.45) * 0.75 + 0.55 * breath - 0.12, grain = Pixels.hash((long) Math.floor(d.x * 7) * 31 + (long) Math.floor(d.y * 7) * 7919 + (long) Math.floor(d.z * 7) * 613);
            to[0] = (0.158 + 0.012 * breath + (heat < 0.1 ? 0.045 * Math.pow(grain, 3) : 0) - (heat > 0.42 ? 0.014 : 0)) * s;
            to[1] = heat > 0.62 ? hot : heat > 0.34 ? light : heat > 0.08 ? body : heat > -0.2 ? dull : ash;
        });
        for (int k = 0; k < 14; k++) {
            double run = t * (0.3 + 0.25 * h(k)) + h(k * 7L), q = run - Math.floor(run);
            long own = k * 613L + (long) run * 7919L;
            double a = Math.PI * 2 * h(own), y = 1.5 * h(own + 1) - 0.6, w = Math.sqrt(Math.max(0, 1 - y * y)), r = (0.17 + 0.05 * q) * s;
            px.ball(Math.cos(a + 0.6 * q) * w * r, y * r + 0.13 * q * q * s, Math.sin(a + 0.6 * q) * w * r, 0.014 * (1 - q) * s, q < 0.25 ? hot : q < 0.55 ? light : ash);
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

    // Void: so much of it, in so small a place, that nothing gets away: everything about it's drawn out long, and falls in, from every side.
    private static void sink(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g, core = (0.088 + 0.004 * Math.sin(t * 2.1)) * s;
        for (int k = 0; k < 30; k++) {
            double run = t * (0.42 + 0.3 * h(k * 3L)) + h(k * 7L), q = run - Math.floor(run);
            long own = k * 613L + (long) run * 7919L;
            double a = Math.PI * 2 * h(own), y = 1.9 * h(own + 1) - 0.95, w = Math.sqrt(1 - y * y), long_ = 0.05 + 0.3 * q;
            Vec3d d = new Vec3d(Math.cos(a) * w, y, Math.sin(a) * w), side = new Vec3d(-d.z, 0.35 * (h(own + 2) - 0.5), d.x).normalize();
            for (double u = 0; u < 1; u += 0.05) {
                double at = Math.max(0, q - u * long_), r = MathHelper.lerp(Math.pow(at, 2.4), 0.285 * s, core * 0.9), bend = 2.6 * at * at;
                Vec3d p = d.multiply(Math.cos(bend)).add(side.multiply(Math.sin(bend))).multiply(r);
                double fat = 0.02 * s * at * (1 - u);
                if (at > 0.02) px.ball(p.x, p.y, p.z, fat, r < core * 1.35 ? 0xFFFFFF : at > 0.72 ? hot : at > 0.42 ? light : body);
            }
        }
        px.ball(0, 0, 0, core, 0x040208);
        // (what's at the very edge of it, for a moment)
        mass(px, Vec3d.ZERO, core, (d, to) -> {
            double lit = lumps(d.x * 5, d.y * 5, d.z * 5, t * 2.2);
            to[0] = lit > 0.5 ? core + g * 0.6 : 0;
            to[1] = lit > 0.62 ? hot : light;
        });
    }

    // Infinity: whatever leaves the middle of it never gets there. It goes out quick, and slower, and slower, and packs up against nothing at all, sheet behind sheet.
    private static void slowed(Pixels px, double s, int body, int light, int hot, double t) {
        px.ball(0, 0, 0, (0.045 + 0.008 * Math.sin(t * 3)) * s, 0xFFFFFF);
        for (int k = 0; k < 5; k++) {
            double run = t * 0.23 + k / 5.0, q = run - Math.floor(run), r = 0.245 * (1 - Math.pow(0.5, q * 5.2)) * s;
            long own = k * 31L + (long) run * 977L;
            double turn = 6.28 * h(own), left = q < 0.86 ? 1 : (1 - q) / 0.14;
            if (r < 0.05 * s) continue;
            mass(px, Vec3d.ZERO, r, (d, to) -> {
                // (torn wider open the further out it's got, so there's always the ones behind to see)
                double a = Math.atan2(d.z, d.x) + turn, hold = Math.sin(a * 2 + 2.2 * d.y + own % 7) * Math.sin(d.y * 4 + a + turn) ;
                to[0] = hold > 0.3 + 0.22 * q + 0.5 * (1 - left) ? r : 0;
                to[1] = q < 0.16 ? 0xFFFFFF : q < 0.36 ? hot : q < 0.62 ? light : hold < 0.62 ? mix(body, 0x182038, 0.35) : body;
            });
        }
    }

    /** The way the current runs, wound up in there: `u` along it from its front (0..1). */
    private static Vec3d wound(double u, double t) {
        double a = -2.2 - 13 * u, tip = 1.15 * Math.sin(u * 5.2 + 0.25 * t), r = 0.105 + 0.105 * Math.sin(Math.PI * Math.min(1, 0.12 + u * 0.95));
        return new Vec3d(Math.cos(a) * r, Math.sin(a) * Math.cos(tip) * r, Math.sin(a) * Math.sin(tip) * r);
    }

    // Dragon: one great current, all of it on the move, wound up in too small a place for it and pulling at every turn. (`gone`: how much of it's away, front first.)
    private static void current(Pixels px, double s, int body, int light, int hot, double t, double gone) {
        double g = px.g;
        int deep = mix(body, 0x100810, 0.5);
        int n = (int) (2.2 * s / (g * 0.7));
        for (int i = n; i >= (int) Math.ceil(gone * n); i--) {
            double u = i / (double) n, surge = Math.sin(u * 26 + t * 6), fat = 0.043 * s * Math.pow(1 - u, 0.42) * (1 + 0.16 * surge) + g * 0.3;
            Vec3d p = wound(u, t).multiply(s), go = wound(Math.max(0, u - 0.01), t).subtract(wound(u + 0.01, t)).normalize(), side = go.crossProduct(new Vec3d(0.2, 0.3, 1)).normalize(), up = side.crossProduct(go);
            for (double b = 0; b < Math.PI * 2; b += g * 0.8 / Math.max(g, fat)) {
                double run = Math.sin(b * 2 + u * 34 + t * 8.5);
                Vec3d q = p.add(side.multiply(Math.cos(b) * fat)).add(up.multiply(Math.sin(b) * fat));
                px.put(q.x, q.y, q.z, run > 0.82 ? hot : run > 0.3 ? light : run > -0.5 ? body : deep);
            }
            // (it's going so hard that some of it's left behind at the bends)
            if (i % 9 == 0 && u < 0.9) for (double x = 0; x < 0.07 * s * (1 - u); x += g * 0.8) {
                Vec3d q = p.add(p.normalize().multiply(fat + x * 0.8)).subtract(go.multiply(x * 1.6));
                px.put(q.x, q.y, q.z, x < 0.03 * s ? light : body);
            }
        }
        if (gone < 0.02) {
            Vec3d p = wound(0, t).multiply(s);
            px.ball(p.x, p.y, p.z, 0.05 * s, hot);
        }
    }

    // Bloom: more of it all the time. It swells from the inside, one side and then another, each swelling filling till it's thin and lets go, and there's the next one under it.
    private static void swelling(Pixels px, double s, int body, int light, int hot, double t) {
        double beat = 0.5 + 0.5 * Math.sin(t * 1.9);
        px.ball(0, 0, 0, (0.1 + 0.01 * beat) * s, light);
        for (int k = 0; k < 11; k++) {
            double run = t * (0.34 + 0.12 * h(k * 3L)) + k * 0.618, q = run - Math.floor(run);
            long own = k * 613L + (long) run * 7919L;
            double y = 1.7 * h(own + 1) - 0.75, w = Math.sqrt(Math.max(0, 1 - y * y)), a = Math.PI * 2 * (k * 0.382 + 0.2 * h(own)), full = Math.sin(Math.PI * 0.5 * Math.min(1, q / 0.62)), off = (0.06 + 0.075 * full + (q > 0.62 ? 0.11 * (q - 0.62) : 0)) * s, r = (0.03 + 0.056 * full) * s, thin = Math.max(0, (q - 0.62) / 0.38);
            Vec3d o = new Vec3d(Math.cos(a) * w * off, y * off, Math.sin(a) * w * off), out = o.normalize();
            mass(px, o, r, (d, to) -> {
                double face = d.dotProduct(out), hold = lumps(d.x * 4 + own % 9, d.y * 4, d.z * 4, t * 0.6);
                to[0] = thin > 0 && hold < thin * 1.7 - 0.8 ? 0 : r;
                to[1] = face > 0.8 ? thin > 0 ? 0xFFFFFF : hot : face > 0.25 ? light : body;
            });
        }
    }

    // Kotodama: a voice. The whole height of it sounding, layer on layer driven out and drawn in, loud and then low, and never quite silent.
    private static void sound(Pixels px, double s, int body, int light, int hot, double t) {
        double g = px.g, tall = 0.25 * s;
        long word = (long) Math.floor(t * 1.7);
        double in = t * 1.7 - word, loud = 0.35 + 0.65 * Math.pow(Math.sin(Math.PI * Math.min(1, in * 1.15)), 0.6) * (0.45 + 0.55 * h(word));
        int rows = (int) (tall * 2 / (g * 2));
        for (int i = 0; i <= rows; i++) {
            double e = 2.0 * i / rows - 1, away = Math.abs(e), hold = Math.sqrt(1 - e * e * 0.96);
            double wave = Math.sin(away * 13 - t * 15) * 0.55 + Math.sin(away * 29 - t * 23 + word) * 0.45, r = (0.035 + (0.09 + 0.12 * loud * wave) * hold) * s;
            r = Math.max(g, r);
            int rgb = wave > 0.5 ? hot : wave > 0 ? light : body;
            for (double q = r; q > Math.max(0, r - g * 3); q -= g * 0.9) for (double a = 0; a < Math.PI * 2; a += g * 0.85 / Math.max(g, q)) px.put(Math.cos(a) * q, e * tall, Math.sin(a) * q, q > r - g ? rgb : body);
        }
        for (double y = -tall; y <= tall; y += g) px.ball(0, y, 0, g * 1.1, 0xFFFFFF);
    }

    // Murmur: thousands of it, each next to nothing, and one weight between them: it pours, and folds over on itself, thick there and thin here, and it's never still.
    private static void swarm(Pixels px, double s, int body, int light, int hot, double t) {
        for (int k = 0; k < 900; k++) {
            double w = 2 * h(k * 3L) - 1, lag = 3.4 * h(k), a = t * 1.7 - lag, fold = Math.sin(a * 1.6 + t * 0.5), wide = 0.1 * w;
            double r = 0.1 + 0.035 * Math.sin(a * 1.3) + wide * Math.cos(a * 1.6 + t * 0.5), stray = Math.pow(h(k * 7L), 7) * 0.07;
            Vec3d p = new Vec3d(Math.cos(a) * r, 0.1 * Math.sin(a * 2.1 + 0.8) + wide * fold * 1.3, Math.sin(a) * r * 0.9).multiply(s);
            p = p.add(stray * s * Math.sin(t * 4 + k), stray * s * Math.cos(t * 3.3 + k * 2), stray * s * Math.sin(t * 3.7 + k * 3));
            int rgb = k % 9 == 0 ? hot : lag < 0.8 ? k % 2 == 0 ? hot : light : lag < 2 ? light : body;
            px.put(p.x, p.y, p.z, rgb);
            px.put(p.x + Math.sin(a) * px.g, p.y, p.z - Math.cos(a) * px.g, rgb);
        }
    }

    // Oni: strength with nothing to hit. Thick cords of it, dragged tight round each other; it strains, and swells between them, white in the gaps, and is hauled back down.
    private static void strain(Pixels px, double s, int body, int light, int hot, double t) {
        double run = t * 0.8, q = run - Math.floor(run), pull = q < 0.7 ? Math.pow(q / 0.7, 2) : Math.exp(-(q - 0.7) * 14), shake = pull * 0.006 * Math.sin(t * 60);
        int dark = mix(body, 0x0B0710, 0.55);
        long side = (long) Math.floor(run);
        Vec3d bulge = new Vec3d(h(side * 3) - 0.5, h(side * 5) - 0.3, h(side * 7) - 0.5).normalize();
        mass(px, new Vec3d(shake * s, 0, 0), 0.23 * s, (d, to) -> {
            double a = Math.atan2(d.z, d.x), one = Math.sin(a * 1.0 + d.y * 3.0 + 0.4), two = Math.sin(a - d.y * 3.6 + 2.2), three = Math.sin(d.y * 4.4 + 1.2 * d.x + 0.9), top = Math.max(Math.abs(one) - 0.05, Math.max(Math.abs(two) - 0.12, Math.abs(three) - 0.2));
            // (which cord's uppermost there, and how far down between two of them)
            double cord = Math.pow(Math.max(0, (top - 0.66) / 0.3), 0.6), out = Math.pow(Math.max(0, d.dotProduct(bulge)), 3);
            to[0] = (0.085 + 0.085 * Math.min(1.1, cord) + 0.06 * pull * out + 0.012 * pull) * s;
            to[1] = cord < 0.35 + 0.15 * pull ? pull > 0.4 ? 0xFFFFFF : hot : cord < 0.62 ? light : cord < 0.9 ? body : dark;
        });
    }
}
