package net.pglol.katamod.client;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.client.Hitbox;
import net.pglol.kata.client.Pixels;
import net.pglol.kata.client.Spirit;
import net.pglol.katamod.client.Aura.Lit;

import java.util.List;

import static net.pglol.katamod.client.Aura.BODY;
import static net.pglol.katamod.client.Aura.EDGE;
import static net.pglol.katamod.client.Aura.clamp;
import static net.pglol.katamod.client.Aura.hash;
import static net.pglol.katamod.client.Aura.mix;

/**
 * How three of them come, and burst (as they're worn: AuraSkin). Kotodama: a voice, and what it does to the air. Murmur: thousands of
 * grains with one mind. Oni: strength, more than a body's for.
 */
final class AuraKin {
    private AuraKin() {}

    private static int hot(int c) {
        return mix(EDGE[c], 0xFFFFFF, 0.55f);
    }

    private static int light(int c) {
        return mix(BODY[c], EDGE[c], 0.6f);
    }

    private static double ease(double u) {
        u = clamp(u);
        return u * u * (3 - 2 * u);
    }

    /** Square to `n`, turned so far round it. */
    static Vec3d turned(Vec3d n, double a) {
        Vec3d s = n.crossProduct(Math.abs(n.y) > 0.9 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize(), u = n.crossProduct(s);
        return s.multiply(Math.cos(a)).add(u.multiply(Math.sin(a)));
    }

    // ---- Kotodama

    /** A sound sent out from `o`, square to `n`. */
    static void word(Pixels px, long which, Vec3d o, Vec3d n, double size, int front, int back, double gone) {
        AuraSkin.pulse(px, which, o, n, size, gone, front, back);
    }

    static void note(Lit l, long now) {
        long due = l.fight.blow + (l.burst > 0.2 ? (long) (l.gale / 0.7) * 7 : 0);
        if (due == l.noteFor) return;
        l.noteFor = due;
        l.note++;
        l.noteAt = now;
    }

    /** Lines drawn round, that a brush was lifted from. */
    private static void hoop(Pixels px, Vec3d mid, Vec3d a, Vec3d b, double r, double from, int rgb) {
        double step = px.g * 0.85 / r;
        for (double w = 0; w < 5.9; w += step) {
            Vec3d p = mid.add(a.multiply(Math.cos(w + from) * r)).add(b.multiply(Math.sin(w + from) * r));
            if (p.y > AuraForms.low) px.put(p.x, p.y, p.z, rgb);
        }
    }

    /** The air there, still shaking where a blow went by (`side`: the width of it), as old as `q`: all of it, and then in lines, fewer and fewer. */
    static void bristle(Pixels px, Vec3d p, Vec3d side, double wide, double q, long n, int c) {
        int hairs = Math.max(3, (int) (2 * wide / px.g));
        int hot = hot(c), light = light(c), ink = BODY[c];
        for (int i = 0; i <= hairs; i++) {
            double w = 2.0 * i / hairs - 1, dry = hash(i * 977L + n / 7 * 31L), left = 1.15 - q * 1.5 - 0.35 * Math.abs(w);
            if (dry > left) continue;
            Vec3d o = p.add(side.multiply(w * wide));
            if (o.y > AuraForms.low) px.put(o.x, o.y, o.z, Math.abs(w) > 0.8 ? hot : q < 0.12 ? 0xFFFFFF : hash(i * 31L) < 0.35 ? light : ink);
        }
    }

    /** The floor, shaken: it stands in ridges all round them, that go out, and stand, and go out. */
    private static void shaken(Pixels px, double r, double v, int c, double in, long id) {
        double g = px.g;
        int hot = hot(c), light = light(c), full = BODY[c];
        for (double q = 0.55; q < r * in; q += g * 0.95) {
            double wave = Math.sin(q * 9 - v * 16), high = 0.34 * Math.max(0, wave) * (1 - q / (r * 1.1)) * (0.4 + 0.6 * AuraSkin.loud(q * 0.4, v * 2));
            if (high < g) continue;
            int round = (int) (Math.PI * 2 * q / g / 0.9);
            for (int i = 0; i < round; i++) {
                double a = Math.PI * 2 * i / round, own = high * (0.75 + 0.25 * Math.sin(a * 7 + id % 5) * Math.sin(a * 4 - v * 5));
                for (double y = Math.max(0.03, own - g * 2.5); y <= own; y += g * 0.9) px.put(Math.cos(a) * q, y, Math.sin(a) * q, y > own - g ? wave > 0.85 ? 0xFFFFFF : hot : y > own - g * 2 ? light : full);
            }
        }
    }

    /** All the height of them sounding: rounds of the air driven out from them, each its own way, as loud as it is just there. */
    private static void sounding(Pixels px, Vec3d h, double v, double k, double wide, double tall, double big, int c) {
        double g = px.g;
        for (double y = 0.06; y < tall * big; y += g * 1.9) {
            double off = Math.abs(y - h.y) / big, wave = 0.6 * Math.sin(off * 9 - v * 19) + 0.4 * Math.sin(off * 17 - v * 31), loud = 0.35 + 0.65 * AuraSkin.loud(off, v * 2.2), r = (0.62 + wide * k * loud * (0.35 + 0.65 * Math.max(0, wave)) * Math.sqrt(Math.max(0, 1 - Math.pow(off / tall, 2)))) * big;
            if (wave < -0.35) continue;
            int round = (int) (Math.PI * 2 * r / g / 0.9);
            for (int i = 0; i < round; i++) {
                double a = Math.PI * 2 * i / round, own = r * (1 + 0.05 * Math.sin(a * 5 + v * 20) * Math.sin(a * 3 + y * 7));
                for (int x = 0; x < 2; x++) px.put(Math.cos(a) * (own - x * g), y, Math.sin(a) * (own - x * g), x == 0 ? wave > 0.65 ? 0xFFFFFF : wave > 0.25 ? hot(c) : light(c) : BODY[c]);
            }
        }
    }

    // ---- Murmur

    /** Where the flock's going, `s` along its way: never the same way round twice. */
    private static Vec3d flight(double s, double wide, double tall) {
        double r = 0.68 + 0.13 * Math.sin(s * 1.7) + 0.07 * Math.sin(s * 2.9 + 1);
        return new Vec3d(Math.cos(s) * r * wide, 0.98 + (0.6 * Math.sin(s * 0.61) + 0.16 * Math.sin(s * 1.43 + 2)) * tall, Math.sin(s) * r * wide);
    }

    static void murmur(Pixels px, Lit l, List<Hitbox.Box> body, Vec3d at, Vec3d heart, int c, double t, double tall, double big, long id) {
        l.kind = Spirit.MURMUR;
        double b = l.burst * (0.75 + 0.25 * l.push), charge = l.fight.charge, felt = Aura.felt(l, Spirit.MURMUR);
        double wide = (1 + 0.3 * felt + 0.2 * charge + 0.15 * l.swell) * (1 + 2.1 * b);
        int many = (int) (1050 + 250 * charge + 500 * b);
        int hot = hot(c), light = light(c), full = BODY[c], deep = mix(BODY[c], 0x0C0A14, 0.45f);
        for (int k = 0; k < many; k++) {
            double lag = 3.3 * hash(id + k), w = 2 * hash(id + k * 3L) - 1, s = l.wound * 1.05 - lag * (1 + 0.5 * b);
            // One sheet of them, that folds as it goes: where it's edge on they're all together and dark; where it turns, it flashes.
            double fold = Math.sin(s * 1.9 + t * 0.6), spread = (0.3 + 0.3 * b) * wide * w;
            Vec3d p = flight(s, wide, (1 + 0.7 * b) * (0.85 + 0.15 * tall)), next = flight(s + 0.05, wide, (1 + 0.7 * b) * (0.85 + 0.15 * tall)), out = new Vec3d(p.x, 0, p.z).normalize();
            p = p.add(0, spread * fold, 0).add(out.multiply(spread * Math.cos(s * 1.9 + t * 0.6) * 0.55)).multiply(big);
            p = p.add(0.05 * Math.sin(t * 5 + k), 0.04 * Math.sin(t * 6.1 + k * 2), 0.05 * Math.cos(t * 4.7 + k));
            Vec3d go = next.subtract(flight(s, wide, 1));
            // (all over them, till it's let go of altogether: then it's round them)
            Vec3d[] on = AuraSkin.crawl(l, body, at, id + k * 17L, t, big);
            double loose = ease(b * 1.6 - 0.4 * hash(id + k * 19L)), heap = on.length > 2 ? on[2].x : 0;
            p = on[0].lerp(p, loose);
            go = on[1].lerp(go, loose);
            if (b < 0.02) fold = 2 * heap - 1;
            if (l.run > 0.02 && k % 3 == 0) {
                // (flat out they're strung out behind, a long skein of them, low over the shoulder)
                double u = lag / 3.3;
                Vec3d side = l.across, over = Aura.over(l);
                p = p.lerp(l.heading.multiply((0.4 - 3.4 * u) * big).add(side.multiply((0.55 * Math.sin(u * 5 - t * 4) + 0.35 * w) * big)).add(over.multiply((0.15 + 0.35 * Math.sin(u * 7 - t * 5 + w)) * big)).add(0, 0.95 * big, 0), l.run * (1 - b));
                go = go.lerp(l.heading, l.run);
            }
            if (l.hit > 0.02) {
                // A blow, and they're all after it: down the very line it took.
                Vec3d q = AuraFight.back(l, 1.5 * lag / 3.3), then = AuraFight.back(l, 1.5 * lag / 3.3 + 0.08);
                if (q != null) {
                    Vec3d side = turned(l.fight.way, 6.28 * hash(id + k * 5L)).multiply((0.06 + 0.2 * hash(id + k * 7L)) * big);
                    p = p.lerp(q.subtract(at).add(side), l.hit * (k % 5 < 2 ? 0 : 1));
                    if (q.squaredDistanceTo(then) > 1e-6) go = go.normalize().lerp(q.subtract(then).normalize(), l.hit);
                }
            }
            double sent = (net.pglol.kata.client.Clock.now() - l.fight.sentAt) / 1e9 / 0.75;
            if (l.fight.sentAt != 0 && sent < 1 && k % 5 != 0) {
                // (sent off with a heavy: out all together, and round, and home)
                double u = clamp(sent * 1.3 - 0.3 * hash(id + k)), reach = 2.6 * (0.55 + 0.6 * l.fight.sent) * Math.sin(Math.PI * u);
                Vec3d side = turned(l.fight.way, 6.28 * hash(id + k * 5L) + 2 * u).multiply(0.45 * Math.sin(Math.PI * u) * hash(id + k * 7L));
                p = p.lerp(l.fight.from.subtract(at).add(l.fight.way.multiply(reach)).add(side), Math.sin(Math.PI * Math.min(1, u * 1.05)));
                go = u < 0.5 ? l.fight.way : l.fight.way.multiply(-1);
            }
            if (l.loose.out > 0 && k % 2 == 0) {
                // Some of them have gone to see who that is: close round them, once, and back.
                double a = l.loose.from + t * 6 - lag * 1.2, r = l.loose.wide + 0.22 + 0.16 * hash(id + k * 9L);
                Vec3d q = l.loose.prey.subtract(at).add(Math.cos(a) * r, l.loose.high * 0.42 * Math.sin(a * 0.7 + k % 3), Math.sin(a) * r);
                p = p.lerp(q, ease(l.loose.out * 1.35 - 0.35 * hash(id + k * 13L)));
                if (l.loose.out > 0.6) go = new Vec3d(-Math.sin(a), 0, Math.cos(a));
            }
            if (p.y < AuraForms.low + 0.03) p = new Vec3d(p.x, AuraForms.low + 0.03 + 0.1 * hash(k), p.z);
            AuraSkin.grain(px, p, go, b > 0.4 || k % 4 == 0 ? 2 : 1, fold > 0.8 ? hot : fold > 0.1 ? light : fold > -0.7 ? full : deep);
        }
    }

    // ---- Oni

    /** The weight of it, sent, with the dark streaming off the back. */
    static void thrown(Pixels px, Vec3d o, Vec3d from, Vec3d d, double size, double q, int c) {
        if (size < 0.12) return;
        for (int n = 0; n < 10; n++) {
            Vec3d side = turned(d, n * 0.628).multiply(0.46 * size), tail = o.add(side).subtract(d.multiply((0.5 + 0.9 * hash(n * 31L)) * Math.min(1.6, o.distanceTo(from))));
            for (double u = 0; u < 1; u += 0.06) {
                Vec3d p = o.add(side).lerp(tail, u);
                if (p.y > AuraForms.low) px.ball(p.x, p.y, p.z, 0.1 * size * (1 - u), u < 0.25 ? hot(c) : u < 0.6 ? light(c) : BODY[c]);
            }
        }
        AuraSkin.mass(px, o, d, size, 1, q * 9, c, q < 0.35);
    }

    /** Nothing's holding it: out of them every way at once, blow after blow, each as thick as they are, driven out and hauled back; and the floor takes it. */
    private static void risen(Pixels px, long id, Vec3d h, int c, double v, double k, double big, boolean floor) {
        for (int n = 0; n < 11; n++) {
            double life = v / (0.42 + 0.2 * hash(id + n)) + hash(id + n * 3L), q = life - Math.floor(life);
            long own = id + n * 131L + (long) life * 7919L;
            if (hash(own) > k * 1.1) continue;
            double a = n * 2.399963 + 1.2 * hash(own + 1), up = 1.15 * hash(own + 2) - 0.2;
            Vec3d d = new Vec3d(Math.cos(a), up, Math.sin(a)).normalize();
            AuraSkin.ram(px, h.add(d.multiply(0.25 * big)), d, (1.1 + 1.5 * hash(own + 3)) * k * big, (0.5 + 0.4 * hash(own + 4)) * big, q, v, c);
        }
        if (floor) for (int n = 0; n < 2; n++) {
            double life = v / 0.6 + n * 0.5, q = life - Math.floor(life), r = (0.5 + 2.6 * k * (1 - Math.pow(1 - q, 2.4))) * big, high = 0.55 * (1 - q) * (1 - q) * k * big;
            int round = (int) (Math.PI * 2 * r / px.g / 0.9);
            for (int i = 0; i < round; i++) {
                double a = Math.PI * 2 * i / round, own = high * (0.4 + 0.6 * hash(id + (long) life * 31L + (long) (a * 5)));
                for (double y = 0.02; y < own; y += px.g * 0.9) px.put(Math.cos(a) * (r + 0.4 * y), y, Math.sin(a) * (r + 0.4 * y), y > own - px.g * 1.5 ? hot(c) : y > own * 0.5 ? light(c) : BODY[c]);
            }
        }
    }

    // ---- the soul let out, and the burst

    static void arrive(Pixels px, int style, Vec3d h, int c, double t, double big, long id) {
        double q = clamp(t / 0.9), go = 1 - Math.pow(1 - q, 3);
        switch (style) {
            case Spirit.KOTODAMA -> {
                // The first sound out of them, and the air goes from it, all the height of them at once.
                sounding(px, h, t, Math.sin(Math.PI * Math.pow(q, 0.55)), 2.2, 1.25, big, c);
            }
            case Spirit.ONI -> {
                // It's out through every side of them at the same moment, and it's hauled back in.
                for (int n = 0; n < 9; n++) {
                    double a = n * 2.399963 + hash(id + n), up = 1.2 * hash(id + n * 3L) - 0.25;
                    Vec3d d = new Vec3d(Math.cos(a), up, Math.sin(a)).normalize();
                    AuraSkin.ram(px, h.add(d.multiply(0.2 * big)), d, (1.1 + 1.0 * hash(id + n * 5L)) * big, (0.45 + 0.35 * hash(id + n * 7L)) * big, clamp(q * 1.15 - 0.15 * hash(id + n * 11L)), t, c);
                }
            }
            default -> {
                for (int k = 0; k < 900; k++) {
                    Vec3d d = way(k, 900, 1.6 * t);
                    double u = clamp(q * 1.4 - 0.4 * hash(id + k)), r = (0.15 + 2.2 * Math.sin(Math.PI * Math.pow(u, 0.7)) + 0.5 * u) * big;
                    if (u > 0 && u < 1) AuraSkin.grain(px, h.add(d.multiply(r)).add(0, 0.3 * u, 0), new Vec3d(d.x - d.z, d.y, d.z + d.x), 3, k % 3 == 0 ? hot(c) : k % 3 == 1 ? light(c) : BODY[c]);
                }
            }
        }
    }

    private static Vec3d way(int k, int many, double turn) {
        double up = 0.97 - 1.35 * (k + 0.5) / many, w = Math.sqrt(Math.max(0.02, 1 - up * up)), a = k * 2.399963 + turn;
        return new Vec3d(Math.cos(a) * w, up, Math.sin(a) * w);
    }

    static void expel(Pixels px, Lit l, int style, long id, Vec3d h, int c, double v, double k, double big, boolean floor) {
        switch (style) {
            case Spirit.KOTODAMA -> {
                // A shout that doesn't stop: the whole height of them sounding, the air driven back off it, and the floor standing in ridges.
                sounding(px, h, v, k, 2.9, 1.9, big, c);
                if (floor) shaken(px, 3.4 * Math.min(1.25, k) * big, v, c, clamp(v / 0.35), id);
            }
            case Spirit.ONI -> risen(px, id, h, c, v, Math.min(1.35, k), big, floor);
            default -> { } // (Murmur: it's all the one flock, see murmur)
        }
    }
}
