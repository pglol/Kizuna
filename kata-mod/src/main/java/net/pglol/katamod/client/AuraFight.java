package net.pglol.katamod.client;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.client.Glyphs;
import net.pglol.kata.client.Pixels;
import net.pglol.kata.client.Ragdoll;
import net.pglol.kata.client.Spirit;
import net.pglol.katamod.client.Aura.Lit;

import java.util.ArrayList;

import static net.pglol.katamod.client.Aura.BODY;
import static net.pglol.katamod.client.Aura.EDGE;
import static net.pglol.katamod.client.Aura.clamp;
import static net.pglol.katamod.client.Aura.hash;
import static net.pglol.katamod.client.Aura.mix;

/**
 * An aura in a fight. Every blow thrown stirs it up, and it doesn't settle at once: the hands and feet that have been used carry it, all of it runs
 * faster and stands further out, and a heavy sends off what's gathered, the way it was thrown. And while a limb's moving the aura is where it has
 * been: each kind leaves something of its own along the very line it took.
 */
final class AuraFight {
    private AuraFight() {}

    /** One place the end of a striking limb has been: there, a little way up the limb from there, when, and in which blow. */
    private record Mark(Vec3d p, Vec3d in, long at, int blow) { }

    static final class Stirred {
        /** What's gathered (0..1), how much of that each hand and foot has (right hand, left, right foot, left), and its own time, quicker the more there is. */
        double charge, clock, fed, sent;
        final double[] heat = new double[4];
        final ArrayList<Mark> marks = new ArrayList<>();
        int blow;
        long loaded, sentAt;
        boolean burst;
        Vec3d way = new Vec3d(1, 0, 0), from = Vec3d.ZERO;
        long seed;
    }

    static final int[] ENDS = {Ragdoll.RH, Ragdoll.LH, Ragdoll.RF, Ragdoll.LF};
    /** How long what's left along a blow's line lasts (s), and how long after the last blow it's all kept up. */
    private static final double STAYS = 0.6, KEEPS = 3.5;

    private static int which(int end) {
        for (int i = 0; i < 4; i++) if (ENDS[i] == end) return i;
        return 0;
    }

    /** A blow's moving (Aura.struck, every frame of it). */
    static void blow(Lit l, Vec3d p, Vec3d[] limb, boolean fresh, long now) {
        Stirred f = l.fight;
        if (fresh) {
            f.blow++;
            f.charge = Math.min(1, f.charge + 0.045);
            if (now - f.loaded < 700_000_000L && f.charge > 0.12) {
                f.sent = f.charge;
                f.sentAt = now;
                f.seed = now;
                f.charge *= 0.3;
            }
        }
        Mark last = f.marks.isEmpty() ? null : f.marks.get(f.marks.size() - 1);
        double far = last == null || last.blow != f.blow ? 0 : last.p.distanceTo(p);
        if (last != null && last.blow == f.blow && far < 0.03) return;
        if (far > 1.6) f.blow++; // (moved by something else)
        else if (far > 0) {
            f.charge = Math.min(1, f.charge + 0.022 * far);
            int i = which(l.end);
            f.heat[i] = Math.min(1, f.heat[i] + 0.16 * far);
            f.way = p.subtract(last.p).normalize();
        }
        f.from = p;
        f.marks.add(new Mark(p, limb == null ? p : limb[1].lerp(limb[2], 0.25), now, f.blow));
        if (f.marks.size() > 90) f.marks.remove(0);
    }

    static void tick(Lit l, double dt, long now) {
        Stirred f = l.fight;
        f.marks.removeIf(m -> (now - m.at) / 1e9 > STAYS);
        double idle = l.struck == 0 ? 99 : (now - l.struck) / 1e9;
        if (!l.on) f.charge = 0;
        else if (idle > KEEPS) f.charge = Math.max(0, f.charge - 0.17 * dt);
        for (int i = 0; i < 4; i++) f.heat[i] = Math.max(0, f.heat[i] - (idle > KEEPS ? 0.5 : 0.1) * dt);
        // (a burst takes all there is, and is that much more of one)
        boolean burst = l.burst > 0.3;
        if (burst && !f.burst) {
            f.fed = f.charge;
            f.charge = 0;
        }
        f.burst = burst;
        if (!burst) f.fed = Math.max(0, f.fed - dt);
        f.clock += dt * (1 + 0.9 * f.charge + 0.5 * l.hit);
    }

    private static int hot(int c) {
        return mix(EDGE[c], 0xFFFFFF, 0.55f);
    }

    private static int light(int c) {
        return mix(BODY[c], EDGE[c], 0.6f);
    }

    /** Where the end of the limb was, `back` blocks behind where it is now (past the start of it: the start); null: nowhere just now. */
    static Vec3d back(Lit l, double back) {
        ArrayList<Mark> m = l.fight.marks;
        if (m.isEmpty()) return null;
        Mark a = m.get(m.size() - 1);
        for (int i = m.size() - 2; i >= 0; i--) {
            Mark b = m.get(i);
            if (b.blow != a.blow) break;
            double d = a.p.distanceTo(b.p);
            if (d >= back) return a.p.lerp(b.p, back / Math.max(1e-6, d));
            back -= d;
            a = b;
        }
        return a.p;
    }

    private interface Sweep {
        /** A place along the line (from the feet of whoever it is): its way, toward the limb it was on, how old (0..1), how far along (blocks), which. */
        void at(Vec3d p, Vec3d way, Vec3d in, double q, double along, int n);
    }

    private static void sweep(Lit l, Vec3d at, double step, long now, Sweep to) {
        ArrayList<Mark> m = l.fight.marks;
        double along = 0, next = 0;
        int n = 0;
        for (int i = 1; i < m.size(); i++) {
            Mark a = m.get(i - 1), b = m.get(i);
            if (a.blow != b.blow) {
                along = next = 0;
                continue;
            }
            double len = a.p.distanceTo(b.p);
            Vec3d way = b.p.subtract(a.p).normalize();
            for (; next < along + len; next += step) {
                double u = (next - along) / len;
                Vec3d p = a.p.lerp(b.p, u);
                to.at(p.subtract(at), way, a.in.lerp(b.in, u).subtract(p), clamp((now - MathHelper.lerp(u, (double) a.at, (double) b.at)) / 1e9 / STAYS), next, b.blow * 1000 + n);
                n++;
            }
            along += len;
        }
    }

    private static void put(Pixels px, Vec3d p, int rgb) {
        if (p.y > AuraForms.low) px.put(p.x, p.y, p.z, rgb);
    }

    private static void ball(Pixels px, Vec3d p, double r, int rgb) {
        if (p.y > AuraForms.low) px.ball(p.x, p.y, p.z, r, rgb);
    }

    static void draw(Pixels px, Lit l, Vec3d at, int style, int c, double t, double big, long now) {
        follow(px, l, at, style, c, t, big, now);
        for (int i = 0; i < 4; i++) if (l.fight.heat[i] > 0.12 && l.used[i] != null) used(px, l.used[i], l.fight.heat[i], at, style, c, t, big, i * 977L);
        double s = (now - l.fight.sentAt) / 1e9;
        if (l.fight.sentAt != 0 && s < 0.6) send(px, l, at, style, c, s, big);
    }

    /** What each kind leaves where the limb went. */
    private static void follow(Pixels px, Lit l, Vec3d at, int style, int c, double t, double big, long now) {
        if (l.fight.marks.size() < 2) return;
        double g = px.g, k = (0.75 + 0.6 * l.fight.charge) * big;
        int hot = hot(c), light = light(c), full = BODY[c], dark = 0x100810;
        switch (style) {
            // The air it went through burns: a sheet of fire on that line, standing up off it, eaten away from where it began.
            case Spirit.BLAZE -> sweep(l, at, g * 1.6, now, (p, way, in, q, along, n) -> {
                double tall = (0.34 + 0.16 * Math.sin(along * 9 + t * 11)) * (1 - q) * k, w = 0.075 * (1 - q) * k;
                for (double y = 0; y < tall; y += g * 0.9) {
                    double u = y / tall, lag = 0.12 * u;
                    ball(px, p.add(-way.x * lag, y + 0.25 * q, -way.z * lag), w * (1 - u), u + q < 0.35 ? hot : u + q < 0.75 ? light : full);
                }
            });
            // A rope of water thrown after it, that sags, and comes apart in drops.
            case Spirit.SHROUD -> sweep(l, at, g * 1.2, now, (p, way, in, q, along, n) -> {
                double sag = 1.5 * q * q * big;
                if (q < 0.55) ball(px, p.add(0, -sag, 0), 0.1 * (1 - q * 1.5) * k, n % 9 < 2 ? hot : q < 0.25 ? light : full);
                else if (n % 6 == 0) ball(px, p.add((hash(n) - 0.5) * 0.3, -sag, (hash(n + 7) - 0.5) * 0.3), 0.045 * (1 - q) / 0.45 * k, light);
            });
            // The cut itself: it stays in the air a moment, black, one lit edge, and closes from its ends.
            case Spirit.NIGHT -> sweep(l, at, g * 0.8, now, (p, way, in, q, along, n) -> {
                Vec3d side = in.normalize();
                double w = 0.3 * k * (1 - q) * (1 - q) * Math.min(1, along / 0.25);
                for (double d = 0; d < w; d += g * 0.85) put(px, p.add(side.multiply(d)), d < g ? light : d < w * 0.3 ? full : dark);
            });
            // Coals left hanging the whole way along it, that go one by one, and drop.
            case Spirit.CINDER -> sweep(l, at, 0.075, now, (p, way, in, q, along, n) -> {
                double go = 0.15 + 0.45 * hash(n), f = Math.max(0, q - go), size = (0.028 + 0.035 * hash(n + 3L)) * k * (1 - 0.7 * q);
                Vec3d w = p.add((hash(n + 5L) - 0.5) * 0.16 * (1 + q), -3.2 * f * f * big + 0.05 * Math.sin(t * 9 + n), (hash(n + 9L) - 0.5) * 0.16 * (1 + q));
                ball(px, w, size, q < 0.22 ? hot : q < 0.5 ? light : hash(n + (long) (t * 9)) < 0.3 ? light : full);
            });
            // It's a wire: the current runs back and forth along it, and off it.
            case Spirit.STORM -> {
                Vec3d[] was = new Vec3d[2];
                long beat = (long) (t * 24);
                sweep(l, at, 0.14, now, (p, way, in, q, along, n) -> {
                    if (along < 0.01) was[0] = was[1] = null;
                    for (int j = 0; j < 2; j++) {
                        long own = beat * 131 + n * 7L + j * 53L;
                        double off = 0.16 * (0.4 + q) * k;
                        Vec3d to = p.add((hash(own) - 0.5) * off, (hash(own + 1) - 0.5) * off, (hash(own + 2) - 0.5) * off);
                        if (was[j] != null && hash(own + 3) > q * 1.1) px.line(was[j], to, j == 0 && q < 0.5 ? 0xFFFFFF : light);
                        if (hash(own + 4) < 0.12 * (1 - q)) px.line(to, to.add((hash(own + 5) - 0.5) * 0.9 * k, (hash(own + 6) - 0.5) * 0.9 * k, (hash(own + 7) - 0.5) * 0.9 * k), hot);
                        was[j] = to;
                    }
                });
            }
            // A tear, with nothing behind it; what's round it falls in, and it's drawn shut after the hand that made it.
            case Spirit.VOID -> {
                Vec3d end = back(l, 0).subtract(at);
                sweep(l, at, g * 0.8, now, (p, way, in, q, along, n) -> {
                    Vec3d side = in.crossProduct(way), o = p.lerp(end, q * q * 0.8);
                    side = side.lengthSquared() < 1e-6 ? new Vec3d(0, 1, 0) : side.normalize();
                    double w = 0.1 * k * (1 - q) * (0.8 + 0.3 * Math.sin(along * 14));
                    for (double d = -w; d <= w; d += g * 0.85) put(px, o.add(side.multiply(d)), Math.abs(d) > w - g ? hot : 0x07050E);
                    if (n % 7 == 0) for (int i = 0; i < 4; i++) put(px, o.add(side.multiply((n % 2 == 0 ? 1 : -1) * (w + 0.3 * k * ((1.3 - q - 0.07 * i) % 0.5)))), i < 1 ? light : full);
                });
            }
            // Half the way, and half again: rings the limb went through, stopped there, crowding up on where it's got to.
            case Spirit.INFINITY -> {
                double run = 1.7;
                for (int i = 0; i < 9; i++) {
                    double b = run * Math.pow(0.62, i);
                    Vec3d p = back(l, b), before = back(l, b + 0.05);
                    if (p == null || p.squaredDistanceTo(before) < 1e-8) continue;
                    double r = (0.09 + 0.17 * b / run) * k * (0.35 + 0.65 * l.hit);
                    ring(px, p.subtract(at), p.subtract(before).normalize(), r, i > 5 ? hot : i > 2 ? light : full);
                }
            }
            // Where it's been, flowers: open as it goes by, one after another, and let go.
            case Spirit.BLOOM -> sweep(l, at, 0.24, now, (p, way, in, q, along, n) -> {
                double open = Math.min(1, q / 0.18) * (1 - clamp((q - 0.7) / 0.3));
                AuraForms.flower(px, p.add(0, -0.25 * q * q, 0), way.add((hash(n) - 0.5) * 0.8, 0.3, (hash(n + 3L) - 0.5) * 0.8).normalize(), (0.13 + 0.1 * hash(n + 5L)) * open * k, 6 * hash(n + 7L) + q, c);
                if (q > 0.3) AuraForms.petal(px, p.add((hash(n + 11L) - 0.5) * 0.7 * q, -0.9 * q * q, (hash(n + 13L) - 0.5) * 0.7 * q), n, t * 4, 0.05 * big, c);
            });
            // It's written: one stroke of a wide brush along the very line, and at the end of it, the word for it.
            case Spirit.KOTODAMA -> {
                sweep(l, at, g * 0.8, now, (p, way, in, q, along, n) -> {
                    Vec3d side = in.subtract(way.multiply(in.dotProduct(way)));
                    side = side.lengthSquared() < 1e-4 ? AuraKin.turned(way, 0) : side.normalize();
                    AuraKin.bristle(px, p, side, 0.2 * Math.min(1, 0.25 + along * 1.6) * k, q, n, c);
                });
                Mark last = l.fight.marks.get(l.fight.marks.size() - 1);
                double q = clamp((now - last.at) / 1e9 / STAYS);
                word(px, l.fight.blow, last.p.subtract(at).add(l.fight.way.multiply((0.3 + 0.35 * q) * big)), l.fight.way, (0.55 + 0.5 * Math.min(1, q * 5)) * k, q, c);
            }
            // The path of that great fist: bars of it left on the air, each a knuckle wide.
            case Spirit.ONI -> sweep(l, at, g * 1.3, now, (p, way, in, q, along, n) -> {
                Vec3d a = AuraKin.turned(way, 0), b = way.crossProduct(a);
                for (int j = 0; j < 4; j++) {
                    double w = 0.8 + j * 1.571, r = 0.24 * k;
                    if (q + 0.12 * j < 1) ball(px, p.add(a.multiply(Math.cos(w) * r)).add(b.multiply(Math.sin(w) * r)), 0.06 * (1 - q - 0.1 * j) * k, q < 0.12 ? 0xFFFFFF : q < 0.35 ? hot : q < 0.65 ? light : full);
                }
            });
            default -> { } // (Dragon and Murmur go there themselves)
        }
    }

    private static void ring(Pixels px, Vec3d o, Vec3d n, double r, int rgb) {
        Vec3d a = AuraKin.turned(n, 0), b = n.crossProduct(a);
        int many = Math.max(6, (int) (Math.PI * 2 * r / px.g / 0.85));
        for (int i = 0; i < many; i++) {
            double w = Math.PI * 2 * i / many;
            put(px, o.add(a.multiply(Math.cos(w) * r)).add(b.multiply(Math.sin(w) * r)), rgb);
        }
    }

    /** A word thrown out that way, stood square to it (level enough to read). */
    private static void word(Pixels px, long which, Vec3d o, Vec3d way, double size, double gone, int c) {
        Vec3d n = Math.abs(way.y) > 0.8 ? AuraKin.eye.subtract(o).multiply(1, 0, 1).normalize() : new Vec3d(way.x, 0.35 * way.y, way.z).normalize(), up = new Vec3d(0, 1, 0);
        up = up.subtract(n.multiply(up.dotProduct(n))).normalize();
        AuraKin.word(px, Glyphs.bold(which * 3), o, n, up, size, gone < 0.3 ? 0xFFFFFF : hot(c), BODY[c], clamp((gone - 0.4) / 0.6));
    }

    /** A hand or a foot that's been at it, and what it carries: more the more it has done. */
    private static void used(Pixels px, Vec3d[] limb, double k, Vec3d at, int style, int c, double t, double big, long id) {
        Vec3d a = limb[1].subtract(at), b = limb[2].subtract(at), line = b.subtract(a);
        if (line.lengthSquared() < 1e-4) return;
        Vec3d n = line.normalize(), sd = AuraKin.turned(n, 0), up = n.crossProduct(sd);
        int hot = hot(c), light = light(c), full = BODY[c];
        int many = switch (style) {
            case Spirit.BLAZE -> 14;
            case Spirit.SHROUD -> 22;
            case Spirit.NIGHT, Spirit.BLOOM -> 7;
            case Spirit.STORM -> 5;
            case Spirit.VOID, Spirit.INFINITY -> 3;
            case Spirit.CINDER -> 16;
            default -> 0; // (the others are all over their hands already)
        };
        for (int i = 0; i < many * (0.3 + 0.7 * k); i++) {
            long own = id + i * 131L;
            double u = 0.25 + 0.85 * hash(own), w = 6.283 * hash(own + 1) + t * (style == Spirit.SHROUD ? 7 : 2.5), r = (0.12 + 0.03 * hash(own + 2)) * big;
            Vec3d out = sd.multiply(Math.cos(w)).add(up.multiply(Math.sin(w))), p = a.add(line.multiply(u)).add(out.multiply(r));
            switch (style) {
                case Spirit.BLAZE -> {
                    double tall = (0.1 + 0.2 * k) * (0.6 + 0.4 * Math.sin(t * 15 + i * 2)) * big;
                    for (double y = 0; y < tall; y += px.g * 0.9) ball(px, p.add(out.multiply(0.03)).add(0, y, 0), 0.05 * (1 - y / tall) * big, y < tall * 0.4 ? hot : y < tall * 0.75 ? light : full);
                }
                case Spirit.SHROUD -> ball(px, p, 0.045 * k * big, i % 4 == 0 ? hot : light);
                case Spirit.NIGHT -> Aura.blade(px, p.x, p.y, p.z, w, 1.2 * hash(own + 3) - 0.6, 0.17 * big, 1.3, 0.09 * k * big, c, px.g);
                case Spirit.CINDER -> ball(px, p, 0.035 * big, Math.sin(t * 7 + i * 1.7) > 0.2 ? hot : light);
                case Spirit.STORM -> {
                    long beat = own + (long) (t * 17) * 7919L;
                    if (hash(beat) < 0.3 + 0.6 * k) {
                        Vec3d m = p.add(out.multiply(0.1)).add(n.multiply((hash(beat + 1) - 0.5) * 0.2)), e = a.add(line.multiply(hash(beat + 2) + 0.2)).add(out.multiply(-r));
                        px.line(p, m, 0xFFFFFF);
                        px.line(m, e, light);
                    }
                }
                case Spirit.VOID -> ring(px, a.add(line.multiply(0.45 + 0.27 * i)), n.add(out.multiply(0.5)).normalize(), (0.17 + 0.04 * k) * big, i == 0 ? hot : light);
                case Spirit.INFINITY -> ring(px, a.add(line.multiply(1.12 - 0.7 * Math.pow(0.5, i + ((t * 1.2) % 1)))), n, (0.15 + 0.02 * i) * big, i == 0 ? light : hot);
                case Spirit.BLOOM -> AuraForms.petal(px, p.add(out.multiply(0.05)), own, t * 3, 0.05 * big, c);
                default -> { }
            }
        }
    }

    /** All that was gathered, sent off with a heavy: straight on, the way it was thrown, `s` seconds ago. */
    private static void send(Pixels px, Lit l, Vec3d at, int style, int c, double s, double big) {
        Stirred f = l.fight;
        double k = (0.55 + 0.75 * f.sent) * big, q = s / 0.6, go = 1 - Math.pow(1 - q, 2.4), g = px.g;
        Vec3d o = f.from.subtract(at), d = f.way, a = AuraKin.turned(d, 0), b = d.crossProduct(a);
        int hot = hot(c), light = light(c), full = BODY[c];
        for (int n = 0; n < 26; n++) {
            long own = f.seed + n * 131L;
            double w = n * 2.399963, wide = 0.42 * Math.sqrt((n + 0.5) / 26), far = (1.1 + 1.5 * hash(own)) * k, x = 0.1 + far * go;
            Vec3d way = d.add(a.multiply(Math.cos(w) * wide)).add(b.multiply(Math.sin(w) * wide)).normalize(), p = o.add(way.multiply(x));
            switch (style) {
                case Spirit.BLAZE -> AuraForms.jet(px, o, way, Math.max(0, x - 0.7 * (1 - q) * k), x, 0.12 * (1 - q) * k, 0.12, c);
                case Spirit.SHROUD -> {
                    for (int i = 0; i < 7; i++) ball(px, o.add(way.multiply(Math.max(0, x - i * 0.07))).add(0, -1.1 * q * q, 0), 0.085 * (1 - q) * (1 - i / 8.0) * k, i < 2 ? hot : i < 4 ? light : full);
                }
                case Spirit.CINDER -> {
                    ball(px, p.add(0, -1.6 * q * q, 0), (0.03 + 0.05 * hash(own + 1)) * k, q < 0.25 ? hot : q < 0.6 ? light : full);
                    put(px, o.add(way.multiply(x * 0.93)).add(0, -1.5 * q * q, 0), light);
                }
                case Spirit.STORM -> {
                    long beat = own + (long) (s * 22) * 977L;
                    if (n > 8 || hash(beat) < q) continue;
                    Vec3d was = o;
                    for (int i = 1; i <= 7; i++) {
                        Vec3d to = o.add(way.multiply(far * i / 7)).add((hash(beat + i) - 0.5) * 0.4, (hash(beat + i * 3L) - 0.5) * 0.4, (hash(beat + i * 5L) - 0.5) * 0.4);
                        px.line(was, to, i < 5 ? 0xFFFFFF : light);
                        if (n < 3) px.line(was.add(0, g, 0), to.add(0, g, 0), hot);
                        was = to;
                    }
                }
                case Spirit.INFINITY -> AuraForms.held(px, o, way, Math.max(0.01, q), far * 1.1, 0.9, 0.035 * big, c, 0);
                case Spirit.BLOOM -> AuraForms.petal(px, p.add(0, -0.4 * q * q, 0), own, s * 12, 0.085 * (1 - 0.5 * q) * k, c);
                default -> { }
            }
        }
        switch (style) {
            // (one cut, as wide as they are tall, that goes on through)
            case Spirit.NIGHT -> {
                for (int n = 0; n < 2; n++) Aura.blade(px, o.x, o.y, o.z, Math.atan2(d.z, d.x), n == 0 ? 0.9 : -0.7, (0.3 + 2.3 * go - 0.3 * n) * k, 1.5, 0.45 * (1 - q) * (1 - q) * k, c, g);
            }
            case Spirit.VOID -> {
                // (a hole punched in the way of it, and it all goes in)
                Vec3d m = o.add(d.multiply(1.1 * k * Math.min(1, q * 4)));
                double r = 0.55 * k * Math.sin(Math.PI * Math.pow(q, 0.6));
                px.ball(m.x, m.y, m.z, r * 0.55, 0x07050E);
                for (int n = 0; n < 3; n++) ring(px, m, d, r * (0.7 + 0.16 * n), n == 0 ? hot : n == 1 ? light : full);
                for (int n = 0; n < 40; n++) {
                    double w = n * 2.4 + s * 9, z = (1 - (q * 1.6 + hash(n)) % 1) * 1.4 * k;
                    put(px, m.add(a.multiply(Math.cos(w) * z)).add(b.multiply(Math.sin(w) * z)), n % 3 == 0 ? hot : light);
                }
            }
            case Spirit.KOTODAMA -> {
                // The one word, as tall as the one who said it, and rings of ink off it as it goes.
                Vec3d m = o.add(d.multiply(2.6 * go * k));
                word(px, f.seed % 97, m, d, (0.9 + 1.0 * Math.min(1, q * 4)) * k, q, c);
                for (int n = 0; n < 3; n++) if (q > 0.12 * n) ring(px, o.add(d.multiply((2.6 * go - 0.35 * n) * k)), d, (0.5 + 0.5 * q + 0.16 * n) * k * Math.min(1, q * 5), n == 0 ? hot : light);
            }
            // Its own fist, off its arm, as big as they are.
            case Spirit.ONI -> AuraKin.thrown(px, o.add(d.multiply((0.3 + 2.4 * go) * k)), o, d, (0.55 + 0.6 * Math.min(1, q * 4)) * (1 - q * q) * k, q, c);
            default -> { }
        }
    }
}
