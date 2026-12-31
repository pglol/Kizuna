package net.pglol.katamod.client;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.client.Pixels;
import net.pglol.kata.client.Spirit;
import net.pglol.katamod.client.Aura.Lit;

import static net.pglol.katamod.client.Aura.BODY;
import static net.pglol.katamod.client.Aura.EDGE;
import static net.pglol.katamod.client.Aura.clamp;
import static net.pglol.katamod.client.Aura.hash;
import static net.pglol.katamod.client.Aura.mix;

/**
 * How the rarer auras come (as they're worn: AuraSkin), and the great current of Dragon's, that's one thing worn, struck with or let go. And the
 * burst: what every kind does while it's being forced out of them (see Aura.tapped). Everything here starts in the chest.
 */
final class AuraForms {
    private AuraForms() {}

    private static final int DARK = 0x07050E;

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    private static double ease(double u) {
        u = clamp(u);
        return u * u * (3 - 2 * u);
    }

    private static int hot(int c) {
        return mix(EDGE[c], 0xFFFFFF, 0.5f);
    }

    private static int light(int c) {
        return mix(BODY[c], EDGE[c], 0.6f);
    }

    /** Some way out from the chest, one of `many`, spread evenly over everything but straight down. */
    private static Vec3d way(int k, int many, double turn) {
        double up = 0.97 - 1.35 * (k + 0.5) / many, w = Math.sqrt(Math.max(0.02, 1 - up * up)), a = k * 2.399963 + turn;
        return new Vec3d(Math.cos(a) * w, up, Math.sin(a) * w);
    }

    /** Flat out, what's round them is drawn back behind, the hindmost of it furthest. */
    private static Vec3d swept(Vec3d p, Lit l, double far) {
        if (l.run < 0.02) return p;
        double f = clamp((Aura.rear(l, p.x, p.y, p.z, 1) + 0.25) / 0.9) * l.run;
        return p.add(l.heading.multiply(-far * f * f - (0.12 + 0.3 * Math.abs(l.heading.y)) * l.run)).add(Aura.over(l).multiply(0.12 * f * f));
    }

    /** A place on the limb that's striking, wound round it: `u` along it (0 the root, 1 the end). */
    private static Vec3d wound(Lit l, Vec3d at, double u, double turn, double out) {
        Vec3d on = u < 0.5 ? l.limb[0].lerp(l.limb[1], u * 2) : l.limb[1].lerp(l.limb[2], Math.min(1.25, u * 2 - 1)), line = l.limb[2].subtract(l.limb[0]);
        Vec3d sd = line.crossProduct(new Vec3d(0, 1, 0));
        sd = sd.lengthSquared() < 1e-3 ? new Vec3d(1, 0, 0) : sd.normalize();
        Vec3d up = sd.crossProduct(line.normalize());
        return on.subtract(at).add(sd.multiply(Math.cos(turn) * out)).add(up.multiply(Math.sin(turn) * out));
    }

    private static Vec3d[] frame(Vec3d n) {
        Vec3d a = Math.abs(n.y) > 0.9 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0), s = n.crossProduct(a).normalize();
        return new Vec3d[] {s, n.crossProduct(s).normalize()};
    }

    // ---- Void: light going round it, quick along the inside and slower further out.

    private static void disc(Pixels px, Vec3d mid, Vec3d n, double r0, double r1, double full, int c, double t, long id, Lit l) {
        double g = px.g;
        Vec3d[] f = frame(n);
        int lanes = Math.max(2, (int) ((r1 - r0) / (g * 0.95)));
        int deep = mix(BODY[c], DARK, 0.6f);
        for (int k = 0; k < lanes; k++) {
            double r = r0 + k * g * 0.95, u = k / (double) lanes, spin = t * 3.4 / Math.pow(r / 0.6, 1.5);
            int round = (int) (Math.PI * 2 * r / g * 1.15);
            for (int i = 0; i < round; i++) {
                double a = Math.PI * 2 * i / round, own = frac((a - spin) / (Math.PI * 2)) * 9;
                // (long arcs of it, each its own length, thinner on the ground further out)
                double here = hash(id + k / 2 * 131L + (long) own * 7919L);
                if (k > 1 && here > (1.02 - 0.62 * u) * full) continue;
                double end = frac(own);
                if (k > 1 && end > 0.55 + 0.5 * here) continue;
                Vec3d p = mid.add(f[0].multiply(Math.cos(a) * r)).add(f[1].multiply(Math.sin(a) * r));
                if (l != null) p = swept(p, l, 1.5);
                if (p.y < low) continue;
                px.put(p.x, p.y, p.z, k < 2 ? hot(c) : u < 0.34 ? light(c) : u < 0.72 ? BODY[c] : deep);
                if (k == 0) px.put(p.x, p.y + g, p.z, light(c));
            }
        }
    }

    /** What it gives back: a gout of dark, flung round as it goes out, its light burning at the root and going out along it. */
    private static void gout(Pixels px, Vec3d h, Vec3d d, double a, double b, double fat, double whirl, int c) {
        int deep = mix(BODY[c], DARK, 0.62f);
        for (double x = a; x < b; x += px.g * 0.9) {
            double u = (x - a) / Math.max(0.01, b - a), turn = whirl * x, cos = Math.cos(turn), sin = Math.sin(turn), w = fat * Math.pow(Math.sin(Math.PI * Math.min(1, 0.15 + 0.85 * u)), 0.7);
            double y = h.y + d.y * x;
            if (y > 0.04) px.ball(h.x + (d.x * cos - d.z * sin) * x, y, h.z + (d.x * sin + d.z * cos) * x, w, u < 0.16 ? hot(c) : u < 0.34 ? light(c) : u < 0.55 ? BODY[c] : u < 0.75 ? deep : DARK);
        }
    }

    // ---- Infinity: nothing gets there. The room round them is longer than it looks: what leaves the chest flies, and is drawn
    // out fine as wire, and goes half the way that's left, and half again; till it hangs in the air an arm's length off, all but still.

    /** How much of the way it's gone, `q` through its life: quick, then never quite arriving. */
    private static double slowing(double q) {
        return 1 - Math.pow(0.5, q * 9);
    }

    /** One line of it: drawn out right back to the chest while it's quick, shut up shorter and shorter as it's stopped, till it only hangs there, fine as a pin. */
    static void held(Pixels px, Vec3d from, Vec3d d, double q, double far, double stretch, double fat, int c, double shake) {
        if (q <= 0 || q >= 1) return;
        double g = px.g, f = slowing(q), left = clamp((1 - q) / 0.22), len = Math.max(g, far * (0.05 + stretch * Math.pow(0.5, q * 9)) * Math.min(1, q * 10) * left), tip = far * f + shake * f;
        for (double x = 0; x < len; x += g * 0.85) {
            double u = x / len, r = tip - x, y = from.y + d.y * r;
            if (r < 0.12) break;
            if (y < low) continue;
            int rgb = x < g ? hot(c) : u < 0.45 ? light(c) : BODY[c];
            if (fat * (1 - u) > g * 0.7) px.ball(from.x + d.x * r, y, from.z + d.z * r, fat * (1 - u), rgb);
            else px.put(from.x + d.x * r, y, from.z + d.z * r, rgb);
        }
    }

    // ---- Dragon: one great current of it, wound about them and never still, all of it pulling after its front; it goes where they strike.

    /** The lowest any of it may go, from the feet: the floor (Aura sets it, for whoever's being drawn). */
    static double low = 0.02;

    interface Path {
        /** Where it is, `u` along it from the head (0..1); null: not there. */
        Vec3d at(double u);
    }

    /** The current, down that path: thick as a river in spate, all of it streaming back from a front that's driving into the air ahead. */
    static void serpent(Pixels px, Path path, double len, double fat, int c, double t) {
        double g = px.g;
        int n = Math.max(12, (int) (len / (g * 0.9)));
        int hot = hot(c), light = light(c), full = BODY[c], deep = mix(BODY[c], 0x100810, 0.42f);
        Vec3d was = path.at(0), first = null;
        for (int i = 1; i <= n; i++) {
            double u = i / (double) n, down = u * len;
            Vec3d p = path.at(u);
            if (p == null || was == null) {
                was = p;
                continue;
            }
            Vec3d go = was.subtract(p);
            if (go.lengthSquared() < 1e-9) continue;
            go = go.normalize();
            if (first == null) first = go;
            Vec3d side = go.crossProduct(new Vec3d(0, 1, 0));
            side = side.lengthSquared() < 1e-3 ? new Vec3d(1, 0, 0) : side.normalize();
            Vec3d up = side.crossProduct(go).normalize();
            // (it goes in surges, one after another down the length of it)
            double surge = Math.sin(down * 5.2 + t * 7), r = fat * Math.pow(1 - u, 0.5) * (1.05 + 0.2 * surge);
            for (double a = 0; a < Math.PI * 2; a += g * 0.8 / Math.max(r, g)) {
                double run = Math.sin(a * 2 + down * 6.5 + t * 9) + 0.45 * Math.sin(a * 3 - down * 11 - t * 13), own = r * (1 + 0.09 * run);
                put(px, p.add(side.multiply(Math.cos(a) * own)).add(up.multiply(Math.sin(a) * own)), run > 1.05 ? hot : run > 0.45 ? light : run > -0.6 ? full : deep);
            }
            // (and what can't keep up comes off it in long shreds, back and out)
            if (i % 4 == 0 && u < 0.95) {
                double a = i * 2.399963, long_ = fat * (1.1 + 1.6 * hash(i * 31L)) * (0.6 + 0.4 * surge) * (1 - 0.6 * u);
                Vec3d off = side.multiply(Math.cos(a)).add(up.multiply(Math.sin(a)));
                for (double x = 0; x < long_; x += g * 0.85) {
                    double q = x / long_;
                    if (q > 0.5 && fat * (1 - q) < g) put(px, p.add(off.multiply(r + 0.45 * x)).subtract(go.multiply(x * 1.3)), full);
                    else ball(px, p.add(off.multiply(r + 0.45 * x)).subtract(go.multiply(x * 1.3)), 0.24 * fat * (1 - q), q < 0.35 ? light : full);
                }
            }
            was = p;
        }
        Vec3d head = path.at(0);
        if (head == null || first == null) return;
        // The front of it: packed white, the air split either side and thrown back along it.
        Vec3d go = first, side = go.crossProduct(new Vec3d(0, 1, 0));
        side = side.lengthSquared() < 1e-3 ? new Vec3d(1, 0, 0) : side.normalize();
        Vec3d up = side.crossProduct(go).normalize();
        ball(px, head.add(go.multiply(0.5 * fat)), 1.15 * fat, hot);
        ball(px, head.add(go.multiply(1.35 * fat)), 0.7 * fat, 0xFFFFFF);
        for (int k = 0; k < 7; k++) {
            double a = Math.PI * 2 * k / 7 + 0.5 * Math.sin(t * 2 + k), long_ = fat * (3.4 + 1.4 * Math.sin(t * 8 + k * 2.1));
            Vec3d off = side.multiply(Math.cos(a)).add(up.multiply(Math.sin(a)));
            for (double x = 0; x < long_; x += g * 0.8) {
                double q = x / long_;
                ball(px, head.add(go.multiply(1.3 * fat - x)).add(off.multiply(fat * (0.55 + 1.25 * Math.sqrt(q)))), 0.32 * fat * (1 - q), q < 0.3 ? 0xFFFFFF : q < 0.6 ? hot : light);
            }
        }
    }

    /** Along it from its birth (radians round them): out of the chest and clear, then winding. */
    private static final double TURNS = 9.4, IN = 1.7;

    /** Let out, it's quick till the last of its tail's clear of the chest; called back, it goes in the same way it came, head first. */
    static void fly(Aura.Lit l, boolean here, double dt, double facing) {
        double much = 2.3 + 1.6 * l.fight.charge + 1.5 * l.push + 1.2 * l.burst;
        if (here && !l.loosed) {
            if (l.coil < 0.05) l.wound = l.born = facing;
            l.home = 1e9;
        }
        if (!here && l.loosed) l.home = l.wound;
        l.loosed = here;
        if (l.kind == Spirit.DRAGON || l.coil > 0 && l.coil < 1) {
            double left = here ? 1 - clamp((l.wound - l.born) / (TURNS + 1.5)) : 1;
            if (left > 0) much += here ? 1.5 + 11 * Math.pow(left, 0.6) : 17;
        }
        l.wound += dt * much;
        l.coil = here ? clamp((l.wound - l.born) / (TURNS + 1.5)) : l.home > 1e8 ? 0 : 1 - clamp((l.wound - l.home) / (TURNS + IN));
    }

    /**
     * There's only ever the one of it. Asleep it's the one curled up in the soul; let out, that one flies: its head straight out of the chest and up
     * over them, and the whole length of it after, down the one line its head took, round and round them. Put away, it dives back in the same. In a
     * burst it's that same one again, all of it bigger.
     */
    static void coil(Pixels px, Lit l, Vec3d at, Vec3d heart, int c, double t, double tall, double big, long id) {
        l.kind = Spirit.DRAGON;
        boolean shown = l == Aura.MODEL;
        double felt = Aura.felt(l, Spirit.DRAGON), out = shown ? 1 : l.coil, b = l.burst * (0.8 + 0.2 * l.push) * (1 + 0.25 * l.fight.fed), born = shown ? -1e9 : l.born, home = shown ? 1e9 : l.home;
        double grown = (1 + 1.15 * b) * (1 + 0.22 * l.fight.charge), long_ = TURNS * 0.72 * grown * big + 5 * l.loose.out;
        double sent = (net.pglol.kata.client.Clock.now() - l.fight.sentAt) / 1e9 / 0.7, gone = l.fight.sentAt == 0 || sent > 1 ? 0 : Math.sin(Math.PI * Math.pow(sent, 0.7)), reach = 2.9 * (0.5 + 0.6 * l.fight.sent) * gone * big;
        Vec3d first = new Vec3d(Math.cos(born), 0, Math.sin(born)), over = Aura.over(l), mid = new Vec3d(0, 0.95 * big, 0);
        Path path = u -> {
            // Every bit of it goes where its head went: `s` is how far along that is.
            double s = l.wound - u * TURNS, been = s - born, back = s - home;
            if (been < 0 || back > IN) return null;
            double r = (0.56 + 0.05 * Math.sin(s * 0.9) + 0.12 * felt + 0.08 * l.swell) * big;
            Vec3d p = new Vec3d(Math.cos(s) * r, (0.8 + 0.5 * Math.sin(s * 0.37) + 0.05 * Math.sin(s * 2.1)) * big, Math.sin(s) * r);
            if (been < 5) {
                double q = Math.min(been, 2.6);
                Vec3d leap = heart.add(first.multiply((1.15 * q - 0.24 * q * q) * big)).add(0, (0.12 * q + 0.24 * q * q) * big, 0);
                p = leap.lerp(p, ease((been - 1.1) / 3.4));
            }
            if (b > 0.01) p = p.subtract(mid).multiply(1 + 1.15 * b).add(mid).add(0, 0.5 * b * big, 0).lerp(p, been < 1.5 ? 1 - been / 1.5 : 0);
            if (l.run > 0.02) {
                // Going, it lets go of them and flies at their shoulder, whichever way that is, the length of it streaming away behind.
                double a = t * 3 - u * 5;
                Vec3d fly = mid.add(l.heading.multiply((0.75 - 3.3 * u) * grown * big)).add(l.across.multiply((0.62 - 0.35 * u + 0.3 * Math.sin(a)) * grown * big)).add(over.multiply((0.17 + 0.2 * Math.cos(a)) * grown * big));
                p = p.lerp(fly, l.run * clamp(been / 2));
            }
            double down = u * long_;
            if (l.limb != null) {
                // A blow: it's its head that's thrown. On past the fist, and the neck of it lying along the whole line that took; then down the arm, and home.
                Vec3d arm = wound(l, at, 1.22 - 1.25 * u, t * 9 - u * 13, 0.19 * big), line = AuraFight.back(l, Math.max(0, down - 0.4));
                if (line != null) arm = arm.lerp(line.subtract(at).add(l.fight.way.multiply(Math.max(0, 0.4 - down))), ease((1.9 - down) / 0.7));
                p = p.lerp(arm, l.hit * (1 - 0.3 * u) * (1 - Math.min(1, b)));
            }
            // (and with a heavy it goes on out by itself, and is back)
            if (gone > 0) p = p.lerp(l.fight.from.subtract(at).add(l.fight.way.multiply(reach - down)), Math.min(1, gone * 1.6) * ease((reach + 0.5 - down) / 0.6));
            // (it's got hold of somebody: see AuraReach.hunt)
            if (l.loose.out > 0) p = p.lerp(gripped(l, at, u, p), l.loose.out * ease((0.78 - u) / 0.4));
            return back > 0 ? p.lerp(heart, ease(back / IN)) : p;
        };
        double fat = (0.115 + 0.02 * l.swell) * grown * big * (0.8 + 0.2 * tall);
        serpent(px, path, long_, fat, c, t);
        // Light comes off it as it goes, and hangs where it was a while.
        for (int k = 0; k < 26; k++) {
            double life = t * 0.7 + hash(id + k), q = frac(life), u = hash(id + k * 3L + (long) life * 31);
            Vec3d on = path.at(u);
            if (on == null) continue;
            double a = 6.28 * hash(id + k * 5L + (long) life), off = fat * (1.3 + 2.4 * q);
            put(px, on.add(Math.cos(a) * off, off * 0.4 + 0.35 * q * big, Math.sin(a) * off).add(l.heading.multiply(-1.2 * q * l.run)), q < 0.35 ? 0xFFFFFF : q < 0.7 ? hot(c) : light(c));
        }
    }

    private static void put(Pixels px, Vec3d p, int rgb) {
        if (p.y > low) px.put(p.x, p.y, p.z, rgb);
    }

    private static void ball(Pixels px, Vec3d p, double r, int rgb) {
        if (p.y > low) px.ball(p.x, p.y, p.z, r, rgb);
    }

    /** Round whoever it's gone for: the front of it over their shoulder, and a turn and a half of it about their body, drawing tight. */
    private static Vec3d gripped(Lit l, Vec3d at, double u, Vec3d own) {
        Vec3d mid = l.loose.prey.subtract(at);
        double tight = l.loose.tight, r = l.loose.wide * (1.75 - 0.6 * tight), a = l.loose.from + 2.4 - u * 19;
        if (u < 0.07) return mid.add(Math.cos(a) * r * (0.75 + 2 * u), l.loose.high * (0.36 - 0.9 * u), Math.sin(a) * r * (0.75 + 2 * u));
        if (u < 0.52) return mid.add(Math.cos(a) * r, l.loose.high * (0.3 - 1.05 * (u - 0.07)), Math.sin(a) * r);
        return mid.add(Math.cos(a) * r, -0.17 * l.loose.high, Math.sin(a) * r).lerp(own, ease((u - 0.52) / 0.26));
    }

    // ---- Bloom: what's let go of it, and where that swells up again.

    static void petal(Pixels px, Vec3d p, long seed, double turn, double size, int c) {
        AuraSkin.shred(px, p, seed, turn, size, c);
    }

    /** It swells there, out that way, `r` across. */
    static void flower(Pixels px, Vec3d o, Vec3d n, double r, double turn, int c) {
        AuraSkin.swell(px, o, n, r * 0.75, 0.7 + 0.06 * Math.sin(turn * 3), (long) (turn * 100), Vec3d.ZERO, c);
    }

    /** It comes up out of the floor all about them, the near ones first and then further out, each full a moment and gone; none where they stand. */
    private static void garden(Pixels px, Vec3d h, long id, double v, double k, int c, double big) {
        for (int ring = 0; ring < 3; ring++) {
            int many = 5 + ring * 3;
            for (int n = 0; n < many; n++) {
                double life = v / 1.15 - ring * 0.16 - 0.12 * hash(id + ring * 31L + n);
                if (life < 0) continue;
                double q = frac(life), open = Math.sin(Math.PI * Math.min(1, q * 1.15));
                long own = id + ring * 977L + n * 131L + (long) life * 7919L;
                if (q > 0.87 || hash(own) > k * 1.1) continue;
                double a = Math.PI * 2 * (n + 0.5 * hash(own + 1)) / many + ring, r = (0.95 + 0.72 * ring + 0.25 * hash(own + 2)) * big;
                flower(px, new Vec3d(Math.cos(a) * r, 0.05 + 0.1 * open * big, Math.sin(a) * r), new Vec3d(0.35 * Math.cos(a), 1, 0.35 * Math.sin(a)).normalize(), (0.12 + (0.3 + 0.12 * ring) * open) * big, 5 * hash(own + 3) + q, c);
            }
        }
    }

    // ---- how they come: `t` seconds after it breaks out of the chest

    static void arrive(Pixels px, int style, Vec3d h, int c, double t, double big, long id) {
        double g = px.g;
        switch (style) {
            case Spirit.VOID -> {
                // All at once they weigh more than the street does: everything loose in the air for yards about goes in at the chest.
                AuraSkin.inrush(px, h, 2.7 * big, clamp(t / 0.9), t, id, c);
            }
            case Spirit.INFINITY -> {
                // One blow, and it all stops in the air at the same moment, shaking, wherever it had got to; then it comes home.
                double home = ease((t - 0.62) / 0.3), q = clamp(t / 0.62) * 0.82;
                for (int k = 0; k < 330; k++) {
                    double far = (k % 3 == 0 ? 1.5 : k % 3 == 1 ? 2.1 : 2.4) * (1 - home * 0.72) * big;
                    held(px, h, way(k, 330, 0.8 * hash(id + k)), q, far, 0.85, (k % 11 == 0 ? 0.05 : 0.02) * big, c, 0.02 * big * Math.sin(t * 90 + k));
                }
            }
            case Spirit.DRAGON -> { } // (it's the one that's worn: see coil)
            default -> {
                // It swells: great shreds of it thrown off them, and where it comes down round their feet it's up out of the floor, one swelling after another. Nothing through them.
                double open = 1 - Math.pow(1 - clamp(t / 0.2), 3), fall = ease((t - 0.4) / 0.5);
                garden(px, h, id, t * 1.5, 0.85, c, big);
                for (int k = 0; k < 130; k++) {
                    Vec3d d = way(k, 130, t * 1.6);
                    double r = Math.max(0.5, 2.3 * open * (0.55 + 0.6 * hash(id + k)) * (1 - fall) + 0.62 * fall) * big;
                    petal(px, h.add(d.multiply(r)).add(0, 0.25 * Math.sin(t * 5 + k) * open, 0), id + k * 31L, t * 4, 0.075 * big, c);
                }
            }
        }
    }

    // ---- the burst. The key's still down: it's forced out of them, every way there is, and doesn't let up till they do.
    // `v` seconds of it so far, `k` how hard (0..1). Everything in it leaves the chest and goes outward.

    /** A flame driven out: from here, that way, from `a` to `b` along it, fat in the middle, bending up as it slows. */
    static void jet(Pixels px, Vec3d h, Vec3d d, double a, double b, double fat, double rise, int c) {
        double g = px.g;
        for (double x = a; x < b; x += g * 0.85) {
            double u = (x - a) / Math.max(0.01, b - a), w = fat * Math.pow(Math.sin(Math.PI * Math.min(1, 0.12 + 0.88 * u)), 0.8), y = h.y + d.y * x + rise * x * x;
            if (y > 0.04) px.ball(h.x + d.x * x, y, h.z + d.z * x, w, u < 0.3 ? hot(c) : u < 0.68 ? light(c) : BODY[c]);
        }
    }

    static void expel(Pixels px, int style, long id, Vec3d h, int c, double v, double k, double big, boolean floor) {
        if (k < 0.03) return;
        double g = px.g;
        int hot = hot(c), light = light(c), full = BODY[c];
        switch (style) {
            case Spirit.BLAZE -> {
                // A torch: it all goes up. One great roaring stand of fire off the chest, leaning out wider the higher it gets, and a skirt of it at the feet.
                for (int n = 0; n < 52; n++) {
                    double life = v / (0.26 + 0.2 * hash(id + n)) + hash(id + n * 3L), q = frac(life);
                    long own = id + n * 131L + (long) life * 7919L;
                    if (hash(own) > k * 1.1) continue;
                    double a = n * 2.399963 + 0.5 * hash(own + 2), w = 0.12 + 0.75 * hash(own + 3), up = 0.5 + 0.5 * (1 - w);
                    double reach = (1.7 + 1.7 * hash(own + 1)) * (1.15 - 0.5 * w) * k * big, b = 0.3 * big + reach * (1 - Math.pow(1 - q, 2)), len = (0.45 + 0.8 * Math.sin(Math.PI * q)) * big;
                    jet(px, h, new Vec3d(Math.cos(a) * w, up, Math.sin(a) * w).normalize(), Math.max(0.28 * big, b - len), b, 0.15 * big * (1 - 0.6 * q), 0.1, c);
                }
                if (floor) for (int n = 0; n < 2; n++) skirt(px, id + n, frac(v / 0.46 + n * 0.5), 1.7 * k, 0.75 * k, c, big);
            }
            case Spirit.SHROUD -> {
                // A burst main: water thrown out on every side in long arcs, and wall after wall of it going away over the floor.
                for (int n = 0; n < 34; n++) {
                    double life = v / (0.5 + 0.16 * hash(id + n)) + hash(id + n * 3L);
                    long own = id + n * 131L + (long) life * 7919L;
                    if (hash(own) > k * 1.1) continue;
                    double a = n * 2.399963 + hash(own + 1), far = (1.5 + 1.5 * hash(own + 2)) * k * big, high = (0.35 + 1.0 * hash(own + 3)) * big;
                    for (int i = 0; i < 15; i++) {
                        double q = frac(life) - i * 0.022;
                        if (q < 0) break;
                        double r = 0.25 * big + far * q, y = h.y * (1 - q * q) + high * 4 * q * (1 - q) * 0.7;
                        if (y > 0.03) px.ball(h.x + Math.cos(a) * r, y, h.z + Math.sin(a) * r, 0.095 * (1 - i / 16.0) * big, i < 3 ? hot : i < 8 ? light : full);
                    }
                }
                if (floor) for (int n = 0; n < 2; n++) Aura.wave(px, id + n + (long) (v / 0.34) * 7, frac(v / 0.34) * 0.34 + n * 0.3, 3.0 * k, 0.72 * k, c, big);
            }
            case Spirit.NIGHT -> {
                // Cut loose: blades off the heart of it without a gap between them, and long low ones that clear the ground.
                double fast = Math.floor(v / 0.05), slow = Math.floor(v / 0.2);
                for (int n = 0; n < 9; n++) Aura.thrown(px, h, id + ((long) fast - n) * 7919L, v - (fast - n) * 0.05, 1.3 + 1.6 * k * hash(id + ((long) fast - n)), 0.4 * k, c, big);
                for (int n = 0; n < 3; n++) {
                    double s = (v - (slow - n) * 0.2) / 0.55;
                    long own = id + ((long) slow - n) * 613L;
                    if (s > 0 && s < 1) Aura.blade(px, h.x, 0.16 * big + (h.y - 0.16 * big) * Math.pow(1 - s, 3), h.z, 6.28 * hash(own), 0.1, (0.3 + 2.8 * (1 - Math.pow(1 - s, 2)) * k) * big, 2.3, 0.42 * (1 - s) * k * big, c, g);
                }
            }
            case Spirit.CINDER -> {
                // The ground gives (AuraGround: it splits where they are, and stays there); and blow after blow, never evenly, heaves lumps of coal up out
                // of them that hang, come down, and lie there going out.
                for (int n = 0; n < 4; n++) {
                    double every = 0.42, beat = Math.floor(v / every) - n;
                    if (beat < 0) continue;
                    long own = id + (long) beat * 7919L;
                    double s = v - beat * every - 0.16 * hash(own);
                    if (s < 0 || s > 1.25) continue;
                    for (int i = 0; i < 44; i++) {
                        if (hash(own + i) > k * 1.1) continue;
                        double a = i * 2.399963 + own % 6, w = (0.9 + 1.5 * hash(own + i * 3L)) * k, up = 1.6 + 2.6 * hash(own + i * 5L), fly = 1 - Math.pow(1 - Math.min(1, s / 0.85), 1.6);
                        double y = h.y + (up * s - 4.6 * s * s) * big, r = (0.2 + w * fly) * big, fat = (0.03 + 0.055 * hash(own + i * 7L)) * big * (1 - 0.5 * s);
                        boolean down = y < 0.06;
                        px.ball(h.x + Math.cos(a) * r, Math.max(0.05, y), h.z + Math.sin(a) * r, down ? fat * 0.8 : fat, s < 0.18 ? hot : s < 0.55 ? light : hash(own + i * 11L + (long) (s * 9)) < 0.35 ? light : full);
                        if (!down && s > 0.03) for (int tail = 1; tail < 4; tail++) {
                            double z = s - tail * 0.018, yy = h.y + (up * z - 4.6 * z * z) * big, rr = (0.2 + w * (1 - Math.pow(1 - Math.min(1, z / 0.85), 1.6))) * big;
                            if (z > 0 && yy > 0.04) px.put(h.x + Math.cos(a) * rr, yy, h.z + Math.sin(a) * rr, light);
                        }
                    }
                }
            }
            case Spirit.VOID -> {
                // Everything it ever took, given back: great arms of dark swung out and round, the air cracking away from them, rings of the edge of it going off past everyone, and a wall of it over the floor.
                // (six great arms of it, all bent the one way, swung out nearly flat from the chest and torn off at the end)
                for (int n = 0; n < 6; n++) for (int m = 0; m < 5; m++) {
                    double life = v / 0.62 + m / 5.0 + hash(id + n) * 0.2, q = frac(life);
                    long own = id + n * 131L + m * 17L + (long) life * 7919L;
                    if (hash(own) > k * 1.25) continue;
                    double b = (0.3 + 3.0 * k * (1 - Math.pow(1 - q, 1.7))) * big, a = Math.PI * 2 * n / 6 - v * 1.6, lift = 0.32 * (hash(own + 1) - 0.4) + 0.12 * Math.sin(a * 2);
                    gout(px, h, new Vec3d(Math.cos(a), lift, Math.sin(a)), Math.max(0.28 * big, b - (0.7 + 0.5 * Math.sin(Math.PI * q)) * big), b, 0.2 * big * (1 - 0.6 * q), 0.95 / big, c);
                }
                for (int n = 0; n < 10; n++) {
                    double every = 0.24 + 0.2 * hash(id + n), life = v / every + hash(id + n * 3L), q = frac(life);
                    long own = id + n * 131L + (long) life * 7919L;
                    if (hash(own) > k * 1.05) continue;
                    Vec3d d = way(n, 10, 2 * hash(own + 1)), side = new Vec3d(-d.z, 0, d.x).normalize(), up = d.crossProduct(side);
                    double far = (1.4 + 1.5 * hash(own + 2)) * k * big, head = 0.25 * big + far * (1 - Math.pow(1 - Math.min(1, q * 2.2), 3)), tail = 0.25 * big + far * clamp((q - 0.45) / 0.55), x0 = 0, y0 = 0;
                    for (int i = 0; i < 7; i++) {
                        double x1 = (hash(own + 10 + i) - 0.5) * 0.5 * big, y1 = (hash(own + 30 + i) - 0.5) * 0.5 * big, from = i * far / 7 + 0.25 * big, to = from + far / 7;
                        for (double x = from; x < to; x += g * 0.8) {
                            if (x < tail || x > head) continue;
                            double f = (x - from) / (to - from), wide = Math.max(1, 3.4 * (1 - (x / big) / 3.4)) * g;
                            Vec3d p = h.add(d.multiply(x)).add(side.multiply(MathHelper.lerp(f, x0, x1))).add(up.multiply(MathHelper.lerp(f, y0, y1)));
                            for (double z = -wide - g; z <= wide + g; z += g * 0.9) if (p.y + z > 0.02) px.put(p.x, p.y + z, p.z, Math.abs(z) > wide - g * 0.4 ? hot : DARK);
                        }
                        x0 = x1;
                        y0 = y1;
                    }
                }
                for (int n = 0; n < 2; n++) {
                    double life = v / 0.55 + n * 0.5, q = frac(life), a = 6 * hash(id + (long) life * 31 + n), r = (0.4 + 2.5 * (1 - Math.pow(1 - q, 2)) * k) * big;
                    disc(px, h, new Vec3d(0.4 * Math.cos(a), 1, 0.4 * Math.sin(a)).normalize(), r, r + 0.42 * (1 - q) * big, 0.9 * (1 - q), c, v * 4, id + n, null);
                }
                if (floor) for (int n = 0; n < 2; n++) {
                    double life = v / 0.5 + n * 0.5, q = frac(life), r = (0.35 + 3.0 * k * (1 - Math.pow(1 - q, 1.8))) * big;
                    long own = id + n * 31L + (long) life * 7919L;
                    int round = (int) (Math.PI * 2 * r / g / 0.9);
                    for (int i = 0; i < round; i++) {
                        double a = Math.PI * 2 * i / round, high = 0.6 * k * Math.sin(Math.PI * Math.min(1, 0.2 + 0.8 * q)) * (0.5 + 0.35 * Math.sin(a * 5 + own % 7) + 0.3 * Math.sin(a * 9 - q * 6)) * big;
                        for (double y = 0.02; y < high; y += g * 0.9) px.put(Math.cos(a) * (r + 0.5 * y), y, Math.sin(a) * (r + 0.5 * y), y > high - g * 1.5 ? light : y > high * 0.6 ? full : DARK);
                    }
                }
            }
            case Spirit.INFINITY -> {
                // Shove after shove: the room itself thrown back off them, drawn out to wire as it goes; it slams to a stop out there, and the next one's into the back of it.
                double every = 0.3;
                for (int n = 0; n < 4; n++) {
                    double beat = Math.floor(v / every) - n, q = (v / every - beat) / 4;
                    if (beat < 0) continue;
                    long own = id + (long) beat * 7919L;
                    // (each front further out than the one behind it, by less and less: they crowd up at the end of it)
                    for (int i = 0; i < 240; i++) {
                        if (hash(own + i) > k * 1.1) continue;
                        double late = 0.03 * hash(own + i * 3L), far = (2.3 + 0.9 * q + 0.12 * hash(own + i * 5L)) * k * big;
                        held(px, h, way(i, 240, own % 63 + 0.3 * hash(own + i * 7L)), (q - late) / (1 - late), far, 0.95, (i % 9 == 0 ? 0.05 : 0.02) * big, c, 0.03 * big * Math.sin(v * 80 + i));
                    }
                    // (and the floor feels each of them go)
                    if (floor) {
                        double r = (0.35 + 3.1 * k * slowing(q)) * big, fade = 1 - q;
                        int round = (int) (Math.PI * 2 * r / g / 0.9);
                        for (int i = 0; i < round; i++) {
                            double a = Math.PI * 2 * i / round, high = 0.5 * k * fade * fade * hash(own + (long) (a * 8) * 31) * big;
                            if (high > 0.06) for (double y = 0.02; y < high; y += g * 0.9) px.put(Math.cos(a) * r, y, Math.sin(a) * r, y > high - g * 1.3 ? hot : light);
                        }
                    }
                }
            }
            case Spirit.DRAGON -> { } // (the one that's worn, grown: see coil)
            case Spirit.BLOOM -> {
                // More than there's room for: shreds of it by the hundred going round them as they go out, wider the higher they've got, and off over everyone's heads.
                for (int n = 0; n < 230; n++) {
                    double life = v / (0.7 + 0.35 * hash(id + n)) + hash(id + n * 3L), q = frac(life);
                    long own = id + n * 131L + (long) life * 7919L;
                    if (hash(own) > k * 1.05) continue;
                    double strand = n % 4 * Math.PI / 2, a = strand + 0.7 * hash(own + 1) + 7.5 * q - v * 1.2, r = (0.62 + (0.35 + 1.5 * q + 0.5 * hash(own + 2)) * Math.min(1, q * 4) * k) * big; // (round them, never across them)
                    double y = h.y + ((n % 4 < 2 ? 1.7 : -1.0) * q + 0.25 * (hash(own + 4) - 0.5)) * big;
                    petal(px, new Vec3d(h.x + Math.cos(a) * r, Math.max(0.06, y), h.z + Math.sin(a) * r), own, v * 9, (0.07 + 0.045 * hash(own + 3)) * (1 - 0.4 * q) * big, c);
                }
                if (floor) garden(px, h, id, v, k, c, big);
            }
            default -> {
                // Nowhere to go but out: it's all round them at once, thick as rope near the chest, and it runs away over the floor.
                for (int n = 0; n < 24; n++) {
                    double every = 0.05 + 0.1 * hash(id + n * 3L);
                    long beat = id + n * 101L + (long) (v / every) * 17;
                    if (hash(beat) > 0.75 * k) continue;
                    boolean low = floor && n % 3 == 0;
                    double a = Math.PI * 2 * (n + hash(beat + 1)) / 24, far = (1.5 + 2.2 * hash(beat + 2)) * k * big, end = low ? 0.03 : h.y + (2.1 * hash(beat + 3) - 0.6) * big;
                    Vec3d was = h;
                    int parts = 8;
                    for (int i = 1; i <= parts; i++) {
                        double u = i / (double) parts, b = a + (hash(beat + i * 3L) - 0.5) * 0.55, y = low ? Math.max(0.03, h.y * (1 - u * 2.6)) : MathHelper.lerp(u, h.y, end) + (i < parts ? (hash(beat + i * 5L) - 0.5) * 0.34 : 0);
                        Vec3d p = new Vec3d(h.x + Math.cos(b) * far * u, Math.max(0.03, y), h.z + Math.sin(b) * far * u);
                        int rgb = i < 4 ? 0xFFFFFF : i < 7 ? hot : light;
                        px.line(was, p, rgb);
                        if (i < 6) px.line(was.add(0, g, 0), p.add(0, g, 0), hot);
                        if (i < 4) px.line(was.add(g, 0, g), p.add(g, 0, g), light);
                        if (i == 5) px.line(p, p.add(Math.cos(b + 0.9) * 0.6, 0.3 * (hash(beat + 9) - 0.4), Math.sin(b + 0.9) * 0.6), light);
                        was = p;
                    }
                }
            }
        }
    }

    /** Fire run out over the floor: a ring of it, its top all tongues, lower as it goes (`q` of the way, 0..1). */
    private static void skirt(Pixels px, long seed, double q, double far, double high, int c, double big) {
        double g = px.g, r = (0.35 + far * (1 - Math.pow(1 - q, 1.8))) * big;
        int n = (int) (Math.PI * 2 * r / g / 0.9);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, own = high * Math.sin(Math.PI * Math.min(1, 0.2 + q * 0.8)) * (0.45 + 0.4 * Math.sin(a * 7 + seed % 7 + q * 5) + 0.25 * Math.sin(a * 13 - q * 9)) * big;
            for (double y = 0.02; y < own; y += g * 0.9) {
                double u = y / own, rr = r + 0.4 * y;
                px.put(Math.cos(a) * rr, y, Math.sin(a) * rr, u < 0.4 ? hot(c) : u < 0.75 ? light(c) : BODY[c]);
            }
        }
    }
}
