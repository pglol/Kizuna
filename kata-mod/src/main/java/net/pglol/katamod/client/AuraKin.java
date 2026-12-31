package net.pglol.katamod.client;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.client.Glyphs;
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
 * Three that are nobody else's. Kotodama: words with a will of their own, that ring them and are written on the air by what they do.
 * Murmur: a thousand small wings with one mind. Oni: a horned thing at their back, with arms of its own that hit when they hit.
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

    /** Where it's looked at from (from the feet of whoever's it is): a word's always the right way round. */
    static Vec3d eye = new Vec3d(0, 1, 9);

    /** A word at `o`, the plane of it square to `n`, whichever side of it's being looked at. */
    static void word(Pixels px, int which, Vec3d o, Vec3d n, Vec3d up, double size, int front, int back, double gone) {
        if (size < px.g * 4) return;
        Glyphs.word(px, which, o, eye.subtract(o).dotProduct(n) < 0 ? n.multiply(-1) : n, up, size, front, back, gone, AuraForms.low);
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

    static void kotodama(Pixels px, Lit l, Vec3d heart, int c, double t, double tall, double big, long id) {
        l.kind = Spirit.KOTODAMA;
        double charge = l.fight.charge, felt = Aura.felt(l, Spirit.KOTODAMA), since = (System.nanoTime() - l.noteAt) / 1e9, step = 1 - Math.exp(-since * 9);
        int hot = hot(c), light = light(c), full = BODY[c], ink = 0x140E1E;
        for (int ring = 0; ring < (charge > 0.35 ? 2 : 1); ring++) {
            int many = ring == 0 ? 6 : 5; // (slips of paper, each with its word)
            double grown = ring == 0 ? 1 : ease((charge - 0.35) / 0.3), r = (1.06 + 0.12 * l.swell + 0.35 * felt + 0.25 * l.push - 0.12 * ring) * big * grown, size = (ring == 0 ? 0.92 : 0.8) * big * grown * (0.85 + 0.15 * tall);
            // (every blow turns it on by one, hard, and it settles)
            double turn = (ring == 0 ? 1 : -1.3) * (t * 0.32 + (l.note - 1 + step) * 6.2832 / many), lean = 0.2 + 0.07 * Math.sin(t * 0.7);
            Vec3d a = new Vec3d(1, lean * (ring == 0 ? 1 : -1.4), 0).normalize(), b = new Vec3d(0, ring == 0 ? 0.1 : -0.18, 1).normalize(), up = b.crossProduct(a).normalize();
            Vec3d mid = new Vec3d(0, (ring == 0 ? 0.95 : 1.75) * big, 0);
            if (l.run < 0.6) hoop(px, mid.add(up.multiply(size * 0.5)), a, b, r, turn, light); // (hung from one line)
            for (int k = 0; k < many; k++) {
                double w = turn + 6.2832 * k / many, u = (k + 0.5) / many;
                Vec3d out = a.multiply(Math.cos(w)).add(b.multiply(Math.sin(w))), o = mid.add(out.multiply(r)).add(0, 0.03 * Math.sin(t * 2.3 + k * 1.9), 0), n = out, top = up;
                if (l.run > 0.02) {
                    // Going somewhere, it's a banner: word after word of it, streaming from the shoulders.
                    Vec3d s = l.across, over = Aura.over(l), way = l.heading;
                    double back = (0.45 + 3.6 * u + 0.4 * ring) * big, wave = 0.16 * Math.sin(u * 7 - t * 9) * (0.4 + u);
                    o = o.lerp(way.multiply(-back).add(0, 1.15 * big, 0).add(s.multiply((ring == 0 ? 0.34 : -0.34) + wave)).add(over.multiply(0.12 * Math.sin(u * 5 - t * 7))), l.run);
                    n = n.lerp(s, l.run).normalize();
                    top = up.lerp(Math.abs(way.y) > 0.8 ? way : new Vec3d(0, 1, 0), l.run).normalize();
                    top = top.subtract(n.multiply(top.dotProduct(n))).normalize();
                }
                boolean lit = ring == 0 && k == Math.floorMod(-l.note, many) && since < 0.5;
int which = (int) Math.floorMod(k * 5 + ring * 3 + id, (long) Glyphs.MANY);
                Vec3d face = eye.subtract(o).dotProduct(n) < 0 ? n.multiply(-1) : n;
                int paper = lit ? 0xFFFFFF : (t * 1.1 + k * 0.7) % many < 0.4 ? hot : mix(EDGE[c], 0xFFF6E2, 0.7f);
                Glyphs.slip(px, which, o, face, top, size * (lit ? 1.4 - 0.8 * since : 1), (0.1 * Math.sin(t * 3.1 + k) + 0.12 * l.run * Math.sin(t * 13 + k * 2)) * big, paper, lit ? full : ink, full, AuraForms.low);
            }
        }
    }

    /** A brush's stroke across there (`side`: the width of it), as old as `q`: whole, then dry, then only what the last hairs left. */
    static void bristle(Pixels px, Vec3d p, Vec3d side, double wide, double q, long n, int c) {
        int hairs = Math.max(3, (int) (2 * wide / px.g));
        int hot = hot(c), light = light(c), ink = mix(BODY[c], 0x0C0814, 0.5f);
        for (int i = 0; i <= hairs; i++) {
            double w = 2.0 * i / hairs - 1, dry = hash(i * 977L + n / 7 * 31L), left = 1.15 - q * 1.5 - 0.35 * Math.abs(w);
            if (dry > left) continue;
            Vec3d o = p.add(side.multiply(w * wide));
            if (o.y > AuraForms.low) px.put(o.x, o.y, o.z, Math.abs(w) > 0.8 ? hot : q < 0.12 ? 0xFFFFFF : hash(i * 31L) < 0.35 ? light : ink);
        }
    }

    /** The seal, flat on the floor or on nothing: ring in ring of it, writing between. */
    private static void seal(Pixels px, double r, double turn, int c, double in, long id) {
        Vec3d a = new Vec3d(1, 0, 0), b = new Vec3d(0, 0, 1), up = new Vec3d(0, 1, 0), o = new Vec3d(0, 0.05, 0);
        int hot = hot(c), light = light(c), ink = mix(BODY[c], 0x0C0814, 0.72f);
        double[] at = {0.3, 0.34, 0.64, 0.98, 1.03};
        for (int k = 0; k < at.length; k++) if (in > at[k] * 0.8) hoop(px, o, a, b, r * at[k], turn * (k % 2 == 0 ? 1 : -1), k % 2 == 0 ? hot : light);
        for (int ring = 0; ring < 2; ring++) {
            int many = ring == 0 ? 4 : 9;
            double far = (ring == 0 ? 0.485 : 0.81) * r, size = (ring == 0 ? 0.29 : 0.31) * r;
            for (int k = 0; k < many; k++) if (in > (k + 0.5) / many) {
                double w = (ring == 0 ? -turn : turn * 0.6) + 6.2832 * k / many;
                Vec3d out = new Vec3d(Math.cos(w), 0, Math.sin(w));
                Glyphs.word(px, Glyphs.bold(k * 3L + ring * 2L), o.add(out.multiply(far)).add(0, px.g, 0), up, out, size, ring == 0 ? 0xFFFFFF : hot, ink, 0, AuraForms.low - 9);
            }
        }
    }

    private static double near(Lit l, Hitbox.Box o) {
        double arm = 0;
        if (l.limb != null) for (int q = 0; q < 2; q++) arm = Math.max(arm, l.hit * (1 - MathHelper.clamp((o.c().distanceTo(l.limb[q].lerp(l.limb[q + 1], 0.5)) - 0.12) * 8, 0, 1)));
        return arm;
    }

    // ---- Murmur

    /** Where the flock's going, `s` along its way: never the same way round twice. */
    private static Vec3d flight(double s, double wide, double tall) {
        double r = 0.68 + 0.13 * Math.sin(s * 1.7) + 0.07 * Math.sin(s * 2.9 + 1);
        return new Vec3d(Math.cos(s) * r * wide, 0.98 + (0.6 * Math.sin(s * 0.61) + 0.16 * Math.sin(s * 1.43 + 2)) * tall, Math.sin(s) * r * wide);
    }

    static void murmur(Pixels px, Lit l, Vec3d at, Vec3d heart, int c, double t, double tall, double big, long id) {
        l.kind = Spirit.MURMUR;
        double b = l.burst * (0.75 + 0.25 * l.push), charge = l.fight.charge, felt = Aura.felt(l, Spirit.MURMUR);
        double wide = (1 + 0.3 * felt + 0.2 * charge + 0.15 * l.swell) * (1 + 2.1 * b);
        int many = (int) (210 + 90 * charge + 460 * b);
        int hot = hot(c), light = light(c), full = BODY[c], deep = mix(BODY[c], 0x0C0A14, 0.45f);
        for (int k = 0; k < many; k++) {
            double lag = 3.3 * hash(id + k), w = 2 * hash(id + k * 3L) - 1, s = l.wound * 1.05 - lag * (1 + 0.5 * b);
            // One sheet of them, that folds as it goes: where it's edge on they're all together and dark; where it turns, it flashes.
            double fold = Math.sin(s * 1.9 + t * 0.6), spread = (0.3 + 0.3 * b) * wide * w;
            Vec3d p = flight(s, wide, (1 + 0.7 * b) * (0.85 + 0.15 * tall)), next = flight(s + 0.05, wide, (1 + 0.7 * b) * (0.85 + 0.15 * tall)), out = new Vec3d(p.x, 0, p.z).normalize();
            p = p.add(0, spread * fold, 0).add(out.multiply(spread * Math.cos(s * 1.9 + t * 0.6) * 0.55)).multiply(big);
            p = p.add(0.05 * Math.sin(t * 5 + k), 0.04 * Math.sin(t * 6.1 + k * 2), 0.05 * Math.cos(t * 4.7 + k));
            Vec3d go = next.subtract(flight(s, wide, 1));
            if (l.run > 0.02) {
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
                    p = p.lerp(q.subtract(at).add(side), l.hit * (k % 6 == 0 ? 0.25 : 1));
                    if (q.squaredDistanceTo(then) > 1e-6) go = go.normalize().lerp(q.subtract(then).normalize(), l.hit);
                }
            }
            double sent = (System.nanoTime() - l.fight.sentAt) / 1e9 / 0.75;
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
            wing(px, p, go, t * (11 + 5 * hash(id + k)) + k, b > 0.4 || k % 4 == 0 ? 2 : 1, Math.abs(fold) > 0.86 ? hot : fold > 0.1 ? light : fold > -0.55 ? full : deep);
        }
    }

    /** One of them: a body, and two wings up or down. */
    private static void wing(Pixels px, Vec3d p, Vec3d go, double beat, int size, int rgb) {
        double g = px.g, flat = Math.max(1e-6, Math.hypot(go.x, go.z)), fx = go.x / flat, fz = go.z / flat, up = Math.sin(beat);
        px.put(p.x, p.y, p.z, rgb);
        px.put(p.x + fx * g, p.y, p.z + fz * g, rgb);
        for (int s = -1; s <= 1; s += 2) for (int i = 1; i <= size; i++) px.put(p.x - fz * s * g * i - fx * g * (i - 1), p.y + up * g * i * 0.9, p.z + fx * s * g * i - fz * g * (i - 1), rgb);
    }

    // ---- Oni

    /** A piece of an arm, thick here and thinner there, banded. */
    private static void bone(Pixels px, Vec3d a, Vec3d b, double from, double to, int c, double t) {
        double len = a.distanceTo(b), step = px.g * 0.7;
        int light = light(c), full = BODY[c], dark = mix(BODY[c], 0x0B0710, 0.5f);
        for (double x = 0; x <= len; x += step) {
            double u = x / Math.max(1e-6, len), r = MathHelper.lerp(u, from, to) * (1 + 0.28 * Math.sin(Math.PI * u));
            Vec3d p = a.lerp(b, u);
            if (p.y > AuraForms.low) px.ball(p.x, p.y, p.z, r, (int) (x / 0.13 + 40 - t * 1.5) % 4 == 0 ? light : u < 0.12 ? dark : full);
        }
    }

    /** Its hand at `o`, going `d`, `size` across: shut (0), or open with the claws out (1). */
    private static void hand(Pixels px, Vec3d o, Vec3d d, double size, double open, int c, boolean lit) {
        double g = px.g;
        Vec3d up = Math.abs(d.y) > 0.9 ? new Vec3d(0, 0, 1) : new Vec3d(0, 1, 0), r = d.crossProduct(up).normalize(), u = r.crossProduct(d).normalize();
        int hot = hot(c), light = light(c), full = lit ? light(c) : BODY[c], dark = mix(BODY[c], 0x0B0710, 0.65f);
        double h = size / 2, deep = MathHelper.lerp(open, 0.95, 0.45) * h, step = g * 0.8;
        for (double x = -h; x <= h; x += step) for (double y = -h * 0.85; y <= h * 0.85; y += step) for (double z = -deep; z <= deep; z += step) {
            boolean skin = Math.abs(x) > h - step || Math.abs(y) > h * 0.85 - step || Math.abs(z) > deep - step;
            if (!skin || Math.abs(x) > h * 0.86 && Math.abs(y) > h * 0.7) continue;
            // (four knuckles, and the dark between them)
            double four = (x / h + 1) * 2, gap = Math.abs(four - Math.round(four));
            boolean front = z > deep - step * 1.5 && open < 0.5;
            Vec3d p = o.add(r.multiply(x)).add(u.multiply(y)).add(d.multiply(z));
            if (p.y > AuraForms.low) px.put(p.x, p.y, p.z, front && gap < 0.13 && Math.abs(x) < h * 0.8 ? dark : front && y > h * 0.35 ? hot : y > h * 0.6 ? light : full);
        }
        if (open > 0.05) for (int f = 0; f < 5; f++) {
            double side = f == 4 ? -1.1 : (f - 1.5) * 0.52, high = f == 4 ? -0.1 : 0.75;
            Vec3d a = o.add(r.multiply(side * h)).add(u.multiply(high * h)), way = u.multiply(f == 4 ? 0.35 : 1).add(r.multiply(side * 0.4)).add(d.multiply(0.55)).normalize(), b = a.add(way.multiply(0.75 * h * open)), e = b.add(way.multiply(0.4).add(d.multiply(0.75)).normalize().multiply(0.7 * h * open));
            for (double x = 0; x <= 1; x += step / h) {
                Vec3d p = a.lerp(b, x), q = b.lerp(e, x);
                if (p.y > AuraForms.low) px.ball(p.x, p.y, p.z, 0.2 * h, full);
                if (q.y > AuraForms.low) px.ball(q.x, q.y, q.z, 0.17 * h * (1 - 0.8 * x), x > 0.5 ? 0xFFF8E6 : light);
            }
        }
        // A ring on its wrist.
        for (double w = 0; w < 6.283; w += step / (0.62 * h)) for (int k = 0; k < 2; k++) {
            Vec3d p = o.add(d.multiply(-deep - k * g)).add(r.multiply(Math.cos(w) * 0.66 * h)).add(u.multiply(Math.sin(w) * 0.66 * h));
            if (p.y > AuraForms.low) px.put(p.x, p.y, p.z, k == 0 ? 0xFFFFFF : hot);
        }
    }

    /** Its hair: tongues of it standing up off the back of the mask. */
    private static void mane(Pixels px, Vec3d o, Vec3d n, double wide, double t, int c, double wild) {
        Vec3d r = new Vec3d(0, 1, 0).crossProduct(n).normalize();
        int light = light(c), full = BODY[c], hot = hot(c);
        for (int k = 0; k < 9; k++) {
            double w = (k - 4) / 4.0, long_ = (0.55 + 0.3 * hash(k * 31L) + 0.5 * wild) * (1 - 0.35 * Math.abs(w)) * wide, step = px.g * 0.75;
            for (double x = 0; x < long_; x += step) {
                double u = x / long_, sway = 0.09 * wide * u * Math.sin(t * 6 - u * 5 + k * 1.3);
                Vec3d p = o.add(r.multiply((0.4 * w + 0.22 * w * u) * wide + sway)).add(0, (0.2 - 0.25 * Math.abs(w) + 0.55 * u) * wide * 0.9, 0).subtract(n.multiply((0.1 + 0.75 * u) * wide));
                if (p.y > AuraForms.low) px.ball(p.x, p.y, p.z, 0.1 * wide * Math.pow(1 - u, 0.8), u > 0.7 ? hot : u > 0.35 ? light : full);
            }
        }
    }

    private static Vec3d level(Vec3d v, Vec3d or) {
        Vec3d f = new Vec3d(v.x, 0, v.z);
        return f.lengthSquared() < 1e-6 ? or : f.normalize();
    }

    static void oni(Pixels px, Lit l, List<Hitbox.Box> body, Vec3d at, Vec3d heart, int c, double t, double tall, double big, long id) {
        l.kind = Spirit.ONI;
        for (Hitbox.Box o : body) if (o.part() == net.pglol.kata.Fighting.Part.TORSO) {
            l.face = level(o.az(), l.face);
            break;
        }
        double charge = l.fight.charge, felt = Aura.felt(l, Spirit.ONI), b = l.burst, breath = Math.sin(t * 1.9), size = (0.4 + 0.1 * charge + 0.06 * l.swell) * (0.85 + 0.15 * tall) * big;
        Vec3d f = l.face, r = f.crossProduct(new Vec3d(0, 1, 0)).normalize(), prey = l.loose.nearest == null ? null : l.loose.nearest.subtract(at);
        double close = prey == null ? 0 : clamp((3.6 - prey.distanceTo(heart)) / 1.6);
        if (b > 0.5) return; // (all of it's stood up: see expel)
        double less = 1 - 2 * b;
        // At a run it's thrown back off them, and it leans over the way they go.
        Vec3d drag = l.heading.multiply(-l.run);
        Vec3d root = heart.subtract(f.multiply(0.26 * big)), head = heart.add(f.multiply(-0.42 * big)).add(0, (1.02 + 0.03 * breath + 0.12 * felt) * big, 0).add(drag.multiply(0.55 * big));
        for (int k = 0; k < 6; k++) { // (the back of its neck, up out of the chest)
            double u = k / 6.0;
            Vec3d p = root.lerp(head.subtract(f.multiply(0.18 * big)), u).subtract(f.multiply(0.16 * Math.sin(Math.PI * u) * big));
            px.ball(p.x, p.y, p.z, (0.085 + 0.02 * Math.sin(t * 3 - k)) * less * big, k % 2 == 0 ? light(c) : BODY[c]);
        }
        Vec3d look = prey == null || close < 0.05 ? f : f.lerp(prey.add(0, 0.3, 0).subtract(head).normalize(), 0.8 * close).normalize();
        if (l.run > 0.3) look = look.lerp(l.heading, 0.6 * l.run).normalize();
        Vec3d top = new Vec3d(0, 1, 0).subtract(look.multiply(look.y)).normalize();
        double wide = (0.82 + 0.14 * charge + 0.1 * l.swell) * less * big, jaw = clamp(0.12 + 0.08 * breath + 0.7 * l.hit + 0.5 * close + 0.4 * l.push);
        mane(px, head, look, wide, t, c, 0.5 * charge + l.run);
        Glyphs.mask(px, head, look, top, wide, jaw, Math.max(l.hit, charge), BODY[c], light(c), hot(c), AuraForms.low);
        for (int s = -1; s <= 1; s += 2) {
            // (s = 1: the right)
            double sway = 0.05 * Math.sin(t * 1.9 + s), wideArm = 0.82 * big;
            Vec3d from = heart.add(r.multiply(0.2 * s * big)).subtract(f.multiply(0.24 * big)).add(0, 0.1 * big, 0);
            Vec3d fist = heart.add(r.multiply(s * wideArm)).add(f.multiply((0.3 + sway) * big)).add(0, (-0.12 + sway) * big, 0).add(drag.multiply(1.35 * big)), way = f;
            double open = 0, grown = size;
            boolean mine = l.end == net.pglol.kata.client.Ragdoll.RH || l.end == net.pglol.kata.client.Ragdoll.RF ? s == 1 : s == -1, lit = false;
            if (prey != null && close > 0.05 && s == (prey.dotProduct(r) >= 0 ? 1 : -1)) {
                // Someone's too near: one hand comes round open, to within a hair of them.
                Vec3d to = prey.subtract(heart).normalize();
                fist = fist.lerp(prey.subtract(to.multiply(0.62 * big)).add(0, 0.12 * Math.sin(t * 2), 0), 0.75 * close);
                way = way.lerp(to, close).normalize();
                open = close;
            }
            if (mine && l.limb != null && l.hit > 0.02) {
                // They hit; so does it, with them, right over the top of it.
                Vec3d end = l.limb[2].subtract(at), d = l.fight.way;
                fist = fist.lerp(end.add(d.multiply(0.34 * big)), Math.min(1, l.hit * 1.2));
                way = way.lerp(d, l.hit).normalize();
                open *= 1 - l.hit;
                grown = size * (1 + 0.75 * l.hit);
                lit = l.hit > 0.4;
            }
            grown *= less;
            Vec3d mid = from.lerp(fist, 0.45).add(r.multiply(s * 0.34 * big)).add(0, 0.16 * big, 0).subtract(f.multiply(0.1 * big));
            bone(px, from, mid, 0.075 * big * less, 0.11 * big * less, c, t);
            bone(px, mid, fist.subtract(way.multiply(grown * 0.45)), 0.11 * big * less, 0.085 * big * less, c, t + 1);
            hand(px, fist, way, grown, open, c, lit);
        }
    }

    /** A fist of its own, sent, with the dark streaming off the back of it. */
    static void thrown(Pixels px, Vec3d o, Vec3d from, Vec3d d, double size, double q, int c) {
        if (size < 0.12) return;
        for (int n = 0; n < 10; n++) {
            Vec3d side = turned(d, n * 0.628).multiply(0.46 * size), tail = o.add(side).subtract(d.multiply((0.5 + 0.9 * hash(n * 31L)) * Math.min(1.6, o.distanceTo(from))));
            for (double u = 0; u < 1; u += 0.06) {
                Vec3d p = o.add(side).lerp(tail, u);
                if (p.y > AuraForms.low) px.ball(p.x, p.y, p.z, 0.1 * size * (1 - u), u < 0.25 ? hot(c) : u < 0.6 ? light(c) : BODY[c]);
            }
        }
        hand(px, o, d, size, 0, c, q < 0.35);
    }

    /** All of it, stood up behind them: ribs, six arms, and the head of it over the lot. */
    private static void risen(Pixels px, Lit l, long id, Vec3d h, int c, double v, double k, double big) {
        Vec3d f = l.face, r = f.crossProduct(new Vec3d(0, 1, 0)).normalize(), up = new Vec3d(0, 1, 0);
        double beat = v * 1.9, z = k * big;
        Vec3d root = h.subtract(f.multiply(0.4 * big)), neck = root.add(0, 1.15 * z, 0), head = neck.add(0, 0.75 * z, 0).add(f.multiply(0.15 * z));
        int light = light(c), full = BODY[c], dark = mix(BODY[c], 0x0B0710, 0.5f);
        for (double y = -0.5; y < 1.25; y += px.g * 0.8) {
            Vec3d p = root.add(0, y * z, 0);
            if (p.y > AuraForms.low) px.ball(p.x, p.y, p.z, 0.11 * z, (int) (y * 9 + 20) % 2 == 0 ? light : dark);
        }
        for (int n = 0; n < 5; n++) for (int s = -1; s <= 1; s += 2) for (double w = 0; w < 2.5; w += px.g * 0.8 / (0.7 * z)) {
            double wide = (0.92 - 0.13 * Math.abs(n - 3)) * z, y = (-0.15 + 0.27 * n) * z - 0.16 * w * z;
            Vec3d p = root.add(r.multiply(s * Math.sin(w) * wide)).add(f.multiply((1 - Math.cos(w)) * 0.42 * z)).add(0, y, 0);
            if (p.y > AuraForms.low) px.ball(p.x, p.y, p.z, 0.055 * z, w > 2.1 ? hot(c) : w > 1 ? light : full);
        }
        mane(px, head, f, 1.7 * z, v, c, 0.7);
        Glyphs.mask(px, head, f, up, 1.75 * z, clamp(0.55 + 0.45 * Math.sin(v * 3.2)), 1, BODY[c], light, hot(c), AuraForms.low);
        for (int n = 0; n < 3; n++) for (int s = -1; s <= 1; s += 2) {
            // Three pair: over its head, out wide, and down in front, and they never stop.
            double own = beat + n * 2.1 + (s > 0 ? 0 : 1.2), out = Math.max(0, Math.sin(own * 2)), a = 1.0 - 0.85 * n + 0.1 * Math.sin(own);
            Vec3d from = neck.add(r.multiply(s * 0.42 * z)).add(0, (-0.05 - 0.28 * n) * z, 0);
            Vec3d mid = from.add(r.multiply(s * (0.95 + 0.1 * n) * z)).add(0, (0.55 * a - 0.12) * z, 0).subtract(f.multiply(0.15 * z));
            Vec3d fist = mid.add(r.multiply(s * (0.32 - 0.28 * out) * z)).add(0, (0.85 * a) * z, 0).add(f.multiply((0.35 + 1.0 * out) * z));
            Vec3d d = f.multiply(0.5 + out).add(0, 0.6 * a * (1 - out), 0).normalize();
            bone(px, from, mid, 0.17 * z, 0.21 * z, c, v);
            bone(px, mid, fist, 0.21 * z, 0.14 * z, c, v + 1);
            hand(px, fist, d, 0.66 * z, n == 1 ? 1 : 0, c, out > 0.6);
        }
    }

    // ---- the soul let out, and the burst

    /** Which way whoever's letting it out is facing. */
    static Vec3d arriveFace = new Vec3d(0, 0, 1);

    static void arrive(Pixels px, int style, Vec3d h, int c, double t, double big, long id) {
        double q = clamp(t / 0.9), go = 1 - Math.pow(1 - q, 3);
        switch (style) {
            case Spirit.KOTODAMA -> {
                // One word out of the chest, bigger and bigger; and it breaks, and it's all of them.
                if (q < 0.55) word(px, Glyphs.SOUL, h.add(0, 0.2 * go, 0), new Vec3d(0, 0, 1), new Vec3d(0, 1, 0), (0.3 + 2 * go) * big, 0xFFFFFF, BODY[c], clamp((q - 0.3) / 0.25));
                for (int k = 0; k < 6; k++) {
                    double w = 6.2832 * k / 6 + 3 * (1 - go);
                    Vec3d out = new Vec3d(Math.cos(w), 0, Math.sin(w));
                    word(px, k * 5, h.add(out.multiply((0.2 + 1.9 * Math.sin(Math.PI * Math.pow(q, 0.7))) * big)), out, new Vec3d(0, 1, 0), 1.05 * go * big, hot(c), BODY[c], clamp((q - 0.75) / 0.25));
                }
            }
            case Spirit.ONI -> {
                // The mask comes up through their back, roaring, and two hands open either side of it.
                Vec3d r = arriveFace.crossProduct(new Vec3d(0, 1, 0)).normalize(), o = h.subtract(arriveFace.multiply(0.5 * big)).add(0, 1.3 * go * big, 0);
                double z = Math.sin(Math.PI * Math.pow(q, 0.6)) * big;
                if (z > 0.1) {
                    mane(px, o, arriveFace, 1.6 * z, t, c, 1);
                    Glyphs.mask(px, o, arriveFace, new Vec3d(0, 1, 0), 1.7 * z, clamp(q * 3), 1, BODY[c], light(c), hot(c), AuraForms.low);
                    for (int s = -1; s <= 1; s += 2) hand(px, o.add(r.multiply(s * 1.5 * z)).add(0, -0.5 * z, 0).add(arriveFace.multiply(0.4 * z)), arriveFace, 0.6 * z, 1, c, true);
                }
            }
            default -> {
                for (int k = 0; k < 260; k++) {
                    Vec3d d = way(k, 260, 1.6 * t);
                    double u = clamp(q * 1.4 - 0.4 * hash(id + k)), r = (0.15 + 2.2 * Math.sin(Math.PI * Math.pow(u, 0.7)) + 0.5 * u) * big;
                    if (u > 0 && u < 1) wing(px, h.add(d.multiply(r)).add(0, 0.3 * u, 0), new Vec3d(d.x - d.z, 0, d.z + d.x), t * 16 + k, 2, k % 3 == 0 ? hot(c) : light(c));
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
                // The seal opens under them, writing goes up all round, and over it all the word of the moment, as tall as they are.
                seal(px, 3.3 * Math.min(1.25, k) * big, v * 0.55, c, clamp(v / 0.45), id);
                Vec3d up = new Vec3d(0, 1, 0);
                for (int n = 0; n < 16; n++) {
                    double u = (v * 0.42 + n / 16.0) % 1, w = n * 2.399963 + v * 1.6, r = (1.5 + 0.9 * u) * big;
                    Vec3d out = new Vec3d(Math.cos(w), 0, Math.sin(w)), o = out.multiply(r).add(0, (0.4 + 2.5 * u * k) * big, 0);
                    Glyphs.slip(px, n * 5, o, eye.subtract(o).dotProduct(out) < 0 ? out.multiply(-1) : out, up, 1.3 * big * Math.min(1, Math.min(u * 7, (1 - u) * 5)), 0.2 * Math.sin(v * 9 + n), n % 4 == 0 ? 0xFFFFFF : mix(EDGE[c], 0xFFF6E2, 0.6f), 0x140E1E, BODY[c], AuraForms.low);
                }
                double beat = v / 0.7, in = beat - Math.floor(beat);
                Vec3d o = new Vec3d(0, 3.5 * big, 0), n = eye.subtract(o).multiply(1, 0, 1).normalize();
                word(px, Glyphs.bold(id + (long) beat), o, n, up, (1.7 + 0.5 * Math.exp(-in * 9)) * Math.min(1.2, k) * big, 0xFFFFFF, mix(BODY[c], 0x0C0814, 0.35f), clamp((in - 0.8) / 0.2));
            }
            case Spirit.ONI -> risen(px, l, id, h, c, v, Math.min(1.35, k), big);
            default -> { } // (Murmur: it's all the one flock, see murmur)
        }
    }
}
