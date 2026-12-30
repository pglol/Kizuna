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
 * Three that are nobody else's. Resonance: a note held in the body, and sand on it, that stands where the note leaves it still and draws its figure.
 * Murmur: a thousand small wings with one mind. Lodestone: black metal, wet, that stands up in spikes toward whatever's near it.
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

    // ---- Resonance

    /** How far from still it is there (0: a line of the figure), for the figure `n`. */
    private static double figure(double x, double z, long n, double fine) {
        double a = 1 + (int) (3 * hash(n)) + fine, b = a + 1 + (int) (3 * hash(n + 1));
        a = Math.floor(a);
        b = Math.floor(b);
        double sign = hash(n + 2) < 0.5 ? 1 : -1;
        return Math.cos(a * Math.PI * x) * Math.cos(b * Math.PI * z) + sign * Math.cos(b * Math.PI * x) * Math.cos(a * Math.PI * z);
    }

    /** The one it's on and the one before, and how far over it's gone: it changes with every blow, and now and then by itself. */
    private static double still(Lit l, double x, double z) {
        double u = ease((System.nanoTime() - l.noteAt) / 1e9 / 0.35);
        return MathHelper.lerp(u, figure(x, z, l.note * 97L - 97, l.fineWas), figure(x, z, l.note * 97L, l.fine));
    }

    static void note(Lit l, long now) {
        long due = l.kicks * 1000L + l.fight.blow + (l.burst > 0.2 ? (long) (l.gale / 0.42) * 7 : 0);
        if (due == l.noteFor) return;
        l.noteFor = due;
        l.note++;
        l.noteAt = now;
        l.fineWas = l.fine;
        l.fine = (int) (3.4 * l.fight.charge + 1.5 * l.burst);
    }

    /** A plate of it lying on the floor, out to `r`. */
    private static void plate(Pixels px, Lit l, double r, double from, int c, double t, double much) {
        double g = px.g * 0.95, shake = (System.nanoTime() - l.noteAt) / 1e9;
        for (double x = -r; x <= r; x += g) for (double z = -r; z <= r; z += g) {
            double d = Math.sqrt(x * x + z * z);
            if (d > r || d < from) continue;
            double f = Math.abs(still(l, x / r, z / r)), line = 0.085 * much * (1 - 0.35 * d / r);
            if (f > line) continue;
            // (it jumps as the note changes, and settles)
            double up = 0.03 + 0.11 * much * hash((long) (x * 911) * 31 + (long) (z * 877)) * Math.exp(-shake * 6) * Math.min(1, shake * 20);
            px.put(x, up, z, f < line * 0.4 ? hot(c) : f < line * 0.75 ? light(c) : BODY[c]);
        }
    }

    static void resonance(Pixels px, Lit l, List<Hitbox.Box> body, Vec3d at, int c, double t, double tall, double big, boolean floor) {
        l.kind = Spirit.RESONANCE;
        double g = px.g, shake = (System.nanoTime() - l.noteAt) / 1e9, jump = Math.exp(-shake * 5) * Math.min(1, shake * 16), charge = l.fight.charge;
        for (int n = 0; n < body.size(); n++) {
            Hitbox.Box o = body.get(n);
            if (o.part() == net.pglol.kata.Fighting.Part.HEAD) continue;
            double round = 4 * (o.hx() + o.hz()), arm = near(l, o);
            int as = (int) (round / g), vs = (int) (2 * o.hy() / g);
            for (int i = 0; i < as; i++) for (int j = 0; j <= vs; j++) {
                double a = Math.PI * 2 * i / as, y = 2.0 * j / Math.max(1, vs) - 1;
                double f = Math.abs(still(l, a / Math.PI * 0.5 + n * 0.37, y * o.hy() * 1.7)), line = 0.24 + 0.1 * charge + 0.16 * arm + 0.1 * l.push;
                boolean loose = hash(n * 7919L + i * 131L + j) < 0.035 + 0.05 * charge;
                if (f > line && !loose) continue;
                // Humming: what's on the lines lies close; what isn't can't lie down.
                long own = n * 613L + i * 31L + j * 1009L;
                double off = loose ? 0.06 + 0.2 * Math.abs(Math.sin(t * (5 + 4 * hash(own)) + 40 * hash(own + 1))) * (0.5 + charge + jump) : 0.04 + 0.025 * Math.sin(t * 38 + f * 20) + (0.2 * jump + 0.08 * arm) * hash(own);
                Vec3d p = Aura.off(o, a, y, off * big).subtract(at).add(l.blow.multiply(loose ? 0.8 : 0.15));
                if (p.y > AuraForms.low) px.put(p.x, p.y, p.z, loose ? light(c) : f < line * 0.35 ? hot(c) : f < line * 0.75 ? light(c) : BODY[c]);
            }
        }
        if (floor && l.run < 0.5) plate(px, l, (0.85 + 0.25 * tall + 0.35 * charge + 0.3 * Aura.felt(l, Spirit.RESONANCE)) * big, 0.2, c, t, 1);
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

    // ---- Lodestone

    /** One spike, wide at the foot and fine at the point, black below and lit up one side of it. */
    static void spike(Pixels px, Vec3d o, Vec3d d, double len, double fat, int c) {
        double g = px.g;
        if (len < g) return;
        int black = mix(BODY[c], 0x07070C, 0.74f), sheen = mix(BODY[c], 0x07070C, 0.25f);
        Vec3d s = turned(d, 0).multiply(g);
        for (double x = 0; x < len; x += g * 0.85) {
            double u = x / len, w = fat * Math.pow(1 - u, 1.7), y = o.y + d.y * x;
            if (y < AuraForms.low) continue;
            px.ball(o.x + d.x * x, y, o.z + d.z * x, w, u > 0.86 ? hot(c) : u > 0.66 ? light(c) : u > 0.45 ? sheen : black);
            if (w > g) px.put(o.x + d.x * x + s.x * (w / g + 0.4), y + s.y * (w / g + 0.4), o.z + d.z * x + s.z * (w / g + 0.4), light(c));
        }
    }

    static void lodestone(Pixels px, Lit l, List<Hitbox.Box> body, Vec3d at, Vec3d heart, int c, double t, double tall, double big, long id) {
        l.kind = Spirit.LODESTONE;
        double charge = l.fight.charge, felt = Aura.felt(l, Spirit.LODESTONE);
        // What it's drawn to: whoever's nearest; or the hand that's striking; or else nothing, and it only breathes.
        Vec3d pull = l.limb != null && l.hit > 0.2 ? l.limb[2].add(l.fight.way.multiply(0.5)) : l.loose.nearest;
        double drawn = pull == null ? 0 : l.limb != null && l.hit > 0.2 ? l.hit : clamp((4.2 - pull.distanceTo(at.add(0, 1, 0))) / 2.6);
        for (int n = 0; n < body.size(); n++) {
            Hitbox.Box o = body.get(n);
            boolean head = o.part() == net.pglol.kata.Fighting.Part.HEAD;
            if (head) continue;
            double arm = near(l, o);
            int many = (int) (46 * (o.hx() + o.hz()) / 0.4 * o.hy() / 0.2);
            for (int k = 0; k < Math.min(many, 90); k++) {
                double y = 1.9 * (k + 0.5) / Math.min(many, 90) - 0.95, a = k * 2.399963;
                Vec3d p = Aura.off(o, a, y, 0.005), out = p.subtract(o.c()).subtract(o.ay().multiply(y * o.hy())).normalize();
                double toward = 0;
                if (drawn > 0) {
                    Vec3d to = pull.subtract(p).normalize();
                    toward = drawn * Math.max(0, out.dotProduct(to));
                    out = out.lerp(to, 0.55 * drawn * Math.max(0, out.dotProduct(to) + 0.25)).normalize();
                }
                // (a wave goes over it, from the chest out, whenever it lets go)
                double far = p.subtract(at).distanceTo(heart), wave = Math.max(0, Math.sin(far * 5 - t * 3.2)), len = 0.045 + 0.05 * wave + 0.3 * toward * toward + 0.16 * felt + 0.1 * charge + 0.13 * l.swell + 0.22 * l.push + 0.2 * arm;
                out = out.add(l.blow.multiply(0.5)).normalize();
                spike(px, p.subtract(at), out, len * (0.75 + 0.5 * hash(id + n * 131L + k)) * (0.8 + 0.2 * tall) * big, (0.042 + 0.03 * Math.min(1, len * 3)) * big, c);
            }
        }
        // Someone close enough: one long one, out to within a hair of them, shivering, and it never quite gets there.
        if (drawn > 0.35 && l.limb == null && l.loose.nearest != null) {
            Vec3d to = l.loose.nearest.subtract(at), way = to.subtract(heart).normalize();
            double gap = to.distanceTo(heart) - 0.34;
            for (int k = 0; k < 5; k++) {
                double w = k == 0 ? 0 : 0.09, a = k * 1.571;
                Vec3d from = heart.add(way.multiply(0.24)).add(turned(way, a).multiply(w));
                spike(px, from, way.add(turned(way, a + t).multiply(0.03 * Math.sin(t * 31 + k))).normalize(), (gap - 0.24) * (k == 0 ? 1 : 0.55) * ease((drawn - 0.35) / 0.4) * (0.97 + 0.03 * Math.sin(t * 27)), (k == 0 ? 0.11 : 0.08) * big, c);
            }
        }
    }

    // ---- the soul let out, and the burst

    static void arrive(Pixels px, int style, Vec3d h, int c, double t, double big, long id) {
        double q = clamp(t / 0.9), go = 1 - Math.pow(1 - q, 3);
        switch (style) {
            case Spirit.RESONANCE -> shell(px, h, (0.3 + 2.3 * go) * big, 0.3 * (1 - q), id, c, 0);
            case Spirit.LODESTONE -> {
                for (int k = 0; k < 60; k++) {
                    Vec3d d = way(k, 60, 0);
                    spike(px, h.add(d.multiply(0.2 * big)), d, (0.7 + 1.1 * hash(id + k)) * Math.sin(Math.PI * Math.pow(q, 0.55)) * big, 0.1 * big, c);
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

    /** A bubble of sound going out, with its figure standing on it in grains. */
    private static void shell(Pixels px, Vec3d h, double r, double line, long n, int c, double turn) {
        int many = (int) Math.min(5200, 14 * r * r / (px.g * px.g) / 3);
        for (int k = 0; k < many; k++) {
            double up = 0.97 - 1.7 * (k + 0.5) / many, w = Math.sqrt(1 - up * up), a = k * 2.399963, f = Math.abs(figure((a % 6.2832) / 3.1416 + turn, up * 1.3, n, 1));
            if (f > line) continue;
            double y = h.y + up * r;
            if (y > 0.03) px.put(h.x + Math.cos(a) * w * r, y, h.z + Math.sin(a) * w * r, f < line * 0.4 ? hot(c) : f < line * 0.75 ? light(c) : BODY[c]);
        }
    }

    static void expel(Pixels px, Lit l, int style, long id, Vec3d h, int c, double v, double k, double big, boolean floor) {
        switch (style) {
            case Spirit.RESONANCE -> {
                // Struck like a bell, over and over: each note goes out as a bubble with its figure on it, and the whole floor shows it.
                for (int n = 0; n < 2; n++) {
                    double life = v / 0.84 + n / 2.0, q = life - Math.floor(life);
                    shell(px, h, (0.35 + 2.9 * k * (1 - Math.pow(1 - q, 1.7))) * big, 0.2 * (1 - q) * Math.min(1, k), id + n * 31L + (long) life * 7919L, c, v * 0.2);
                }
                if (floor) plate(px, l, 3.3 * k * big, 0.3, c, v, 0.7);
            }
            case Spirit.LODESTONE -> {
                // It stands up off them every way at once, higher and lower and higher, and up out of the floor in rings.
                for (int n = 0; n < 72; n++) {
                    Vec3d d = way(n, 72, 0);
                    double beat = 0.5 + 0.5 * Math.sin(v * 9 + 6.28 * hash(id + n)), len = (0.7 + 1.9 * hash(id + n * 3L)) * (0.55 + 0.45 * beat) * k * big;
                    spike(px, h.add(d.multiply(0.25 * big)), d, len, 0.13 * big, c);
                }
                if (floor) for (int ring = 0; ring < 4; ring++) for (int n = 0; n < 12 + ring * 6; n++) {
                    double a = Math.PI * 2 * (n + 0.5 * (ring % 2)) / (12 + ring * 6), r = (0.75 + 0.62 * ring) * k * big, up = Math.max(0, Math.sin(v * 8 - ring * 1.3)) * (0.85 - 0.15 * ring) * (0.6 + 0.6 * hash(id + n * 7L + ring)) * k * big;
                    spike(px, new Vec3d(Math.cos(a) * r, 0.02, Math.sin(a) * r), new Vec3d(0.35 * Math.cos(a), 1, 0.35 * Math.sin(a)).normalize(), up, 0.1 * big, c);
                }
            }
            default -> { } // (Murmur: it's all the one flock, see murmur)
        }
    }
}
