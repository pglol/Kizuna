package net.pglol.katamod.client;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.pglol.kata.client.Contact;
import net.pglol.kata.client.Pixels;
import net.pglol.kata.client.Ragdoll;
import net.pglol.katamod.client.Aura.Lit;

import java.util.ArrayList;
import java.util.List;

import static net.pglol.katamod.client.Aura.BODY;
import static net.pglol.katamod.client.Aura.EDGE;
import static net.pglol.katamod.client.Aura.clamp;
import static net.pglol.katamod.client.Aura.hash;
import static net.pglol.katamod.client.Aura.mix;

/**
 * Cinder: the ground can't take them. It splits where a foot comes down and stays split there, in the world, while they go on: open and
 * white first, then red, then black, and shut. Running, one split runs into the next all the way behind them; a landing, a heavy and a burst
 * open it wide. Stood by, it's kept hot; stepped on by anyone, it spits. For show alone.
 */
final class AuraGround {
    private AuraGround() {}

    /** One piece of a crack: from, to (blocks from its middle), how far along it that is, how wide. */
    private record Bit(float x0, float z0, float x1, float z1, float far, float wide) { }

    /** One place it's split: where, when, how quickly it opens (blocks a second), how long before it's shut (s). */
    private static final class Split {
        Vec3d at;
        long since, seed;
        double opens, life, warm;
        final List<Bit> bits = new ArrayList<>();
    }

    /** Everything split under one of them, and how their feet stood a moment ago. */
    static final class Broken {
        final ArrayList<Split> all = new ArrayList<>();
        final Vec3d[] foot = new Vec3d[2], set = new Vec3d[2];
        Vec3d last, burst;
        long lastAt, count, up, heavy, spat;
        double fell;
    }

    private static final int MOST = 34;
    private static final int[] FEET = {Ragdoll.RF, Ragdoll.LF};

    /** The top of the floor just there (none within a step of `y`: NaN). */
    private static double floor(World w, double x, double y, double z) {
        for (double d = 0.5; d > -0.56; d -= 0.0625) if (AuraReach.solid(w, new Vec3d(x, y + d - 0.03, z))) return d > 0.45 ? Double.NaN : y + d;
        return Double.NaN;
    }

    /** One arm of it, on from there that way, wandering, and forking as it goes. */
    private static void arm(Split s, World w, double x, double z, double way, double len, double from, double wide, long seed, int deep) {
        double step = 0.15, all = from + len;
        for (int i = 0; i * step < len; i++) {
            way += (hash(seed + i * 7L) - 0.5) * 1.15;
            double nx = x + Math.cos(way) * step, nz = z + Math.sin(way) * step, far = from + i * step;
            double top = floor(w, s.at.x + nx, s.at.y, s.at.z + nz);
            if (!(Math.abs(top - s.at.y) < 0.03)) return; // (over an edge, or up against a wall: it stops there)
            s.bits.add(new Bit((float) x, (float) z, (float) nx, (float) nz, (float) far, (float) (wide * (1 - 0.8 * far / all))));
            if (deep > 0 && hash(seed + i * 13L) < 0.2) arm(s, w, nx, nz, way + (hash(seed + i * 17L) < 0.5 ? -1 : 1) * (0.6 + 0.5 * hash(seed + i * 19L)), (len - i * step) * 0.55, far, wide * 0.6, seed * 31 + i, deep - 1);
            x = nx;
            z = nz;
        }
    }

    /** Split it there: so many arms, so long; `way` the way most of them go (NaN: all round). */
    private static Split split(Broken b, World w, Vec3d at, int arms, double len, double wide, double way, double life, double opens, long now) {
        double top = floor(w, at.x, at.y, at.z);
        if (Double.isNaN(top)) return null;
        Split s = new Split();
        s.at = new Vec3d(at.x, top, at.z);
        s.since = now;
        s.seed = ++b.count * 7919L + (long) (at.x * 97) * 31 + (long) (at.z * 89);
        s.life = life;
        s.opens = opens;
        for (int n = 0; n < arms; n++) {
            double a = Double.isNaN(way) ? Math.PI * 2 * (n + 0.6 * hash(s.seed + n)) / arms : way + (n - (arms - 1) / 2.0) * 0.65 + 0.5 * (hash(s.seed + n) - 0.5);
            arm(s, w, 0, 0, a, len * (0.6 + 0.6 * hash(s.seed + n * 3L)), 0, wide, s.seed + n * 104729L, len > 0.8 ? 2 : 1);
        }
        b.all.add(s);
        if (b.all.size() > MOST) b.all.remove(0);
        return s;
    }

    /** From one foot to the next: one long split, wandering between the two. */
    private static void join(Split s, World w, Vec3d to, double wide) {
        double dx = to.x - s.at.x, dz = to.z - s.at.z, len = Math.hypot(dx, dz), x = 0, z = 0;
        int n = Math.max(2, (int) (len / 0.15));
        for (int i = 1; i <= n; i++) {
            double u = i / (double) n, off = i == n ? 0 : (hash(s.seed + i * 23L) - 0.5) * 0.2, nx = dx * u - dz / len * off, nz = dz * u + dx / len * off;
            if (!(Math.abs(floor(w, s.at.x + nx, s.at.y, s.at.z + nz) - s.at.y) < 0.03)) return;
            s.bits.add(new Bit((float) x, (float) z, (float) nx, (float) nz, (float) (len * u), (float) (wide * (0.6 + 0.6 * hash(s.seed + i)))));
            x = nx;
            z = nz;
        }
    }

    /** What's under them just now, and what they've done to it since the last frame. */
    static void tread(Broken b, Lit l, LivingEntity e, Vec3d at, double dt, boolean out, long now, double big) {
        World w = e.getWorld();
        b.all.removeIf(s -> (now - s.since) / 1e9 > s.life);
        if (dt <= 0) return;
        Vec3d was = b.last;
        b.last = at;
        if (was == null || !out) return;
        Vec3d v = at.subtract(was).multiply(1 / dt);
        double fast = v.horizontalLength();
        if (fast > 40) return;
        if (!l.floor) {
            if (b.up == 0) b.up = now;
            b.fell = Math.max(b.fell, -v.y);
            return;
        }
        // Come down on it: the further they fell, the more of it goes.
        if (b.up != 0 && now - b.up > 220_000_000L) {
            double hard = clamp((b.fell - 4) / 14);
            split(b, w, at, 5 + (int) (4 * hard), (0.55 + 1.5 * hard) * big, 0.05 + 0.05 * hard, Double.NaN, 2.6 + 2.4 * hard, 9, now);
        }
        b.up = 0;
        b.fell = 0;
        // A foot put down, and stood on (it isn't going anywhere while they are).
        boolean run = fast > 4.6;
        for (int i = 0; i < 2; i++) {
            Vec3d f = Contact.joint(e.getId(), FEET[i]), old = b.foot[i];
            b.foot[i] = f;
            if (f == null || old == null || fast < 0.9 || f.y - at.y > 0.34 * big) continue;
            double slides = f.subtract(old).horizontalLength() / dt;
            if (slides > fast * 0.45 || b.set[i] != null && b.set[i].subtract(f).horizontalLength() < 0.55 * big) continue;
            b.set[i] = f;
            step(b, w, new Vec3d(f.x, at.y, f.z), v, run, l, now, big);
        }
        // (their feet not seen, or never still: by how far they've got)
        if (fast > 0.9 && now - b.lastAt > (long) (1.35 * big / fast * 1e9)) {
            Vec3d side = new Vec3d(-v.z, 0, v.x).normalize().multiply((b.count % 2 == 0 ? 0.13 : -0.13) * big);
            step(b, w, at.add(side), v, run, l, now, big);
        }
        // A heavy: it runs out over the floor the way it's thrown.
        if (now - l.struck < 60_000_000L && now - l.fight.loaded < 700_000_000L && l.limb != null && now - b.heavy > 700_000_000L) {
            b.heavy = now;
            Vec3d d = l.limb[2].subtract(at);
            split(b, w, at, 3, 2.9 * big, 0.1, Math.atan2(d.z, d.x), 3.4, 13, now);
        }
        // Forced out: the whole of the ground round them, and again wherever they've got to.
        if (l.burst > 0.4 && (b.burst == null || b.burst.squaredDistanceTo(at) > 1.9 * 1.9)) {
            split(b, w, at, b.burst == null ? 8 : 5, 2.6 * big, 0.12, Double.NaN, 4.2, 8, now);
            b.burst = at;
        }
        if (l.burst < 0.1) b.burst = null;
    }

    private static void step(Broken b, World w, Vec3d at, Vec3d v, boolean run, Lit l, long now, double big) {
        Split last = b.all.isEmpty() ? null : b.all.get(b.all.size() - 1);
        boolean on = run && last != null && now - b.lastAt < 700_000_000L && last.at.squaredDistanceTo(at) < 9 && Math.abs(last.at.y - at.y) < 0.03;
        b.lastAt = now;
        double back = Math.atan2(-v.z, -v.x);
        Split s = split(b, w, at, run ? 3 : 4, (run ? 0.62 : 0.34) * big, run ? 0.055 : 0.04, run ? back : Double.NaN, run ? 2.5 : 1.7, 5, now);
        if (s != null && on) join(s, w, last.at, 0.05);
    }

    static void draw(Pixels px, Broken b, Lit l, List<LivingEntity> near, Vec3d at, Vec3d base, int c, double big, long now, float td) {
        int hot = mix(EDGE[c], 0xFFFFFF, 0.55f), light = mix(BODY[c], EDGE[c], 0.6f), full = BODY[c], deep = mix(BODY[c], 0x300A0A, 0.5f), dead = 0x1B1516;
        double g = px.g, t = now / 1e9 % 10000;
        for (Split s : b.all) {
            double age = (now - s.since) / 1e9, front = s.opens * age, shut = clamp((s.life - age) / (0.4 * s.life)), y = s.at.y - base.y + 0.025;
            // (stood by them it's kept hot, and as it's let out the harder)
            double by = clamp(1 - (s.at.distanceTo(at) - 0.4) / 1.6) * (0.25 + 0.5 * l.push + 0.3 * l.swell + 0.4 * Aura.felt(l, net.pglol.kata.client.Spirit.CINDER));
            int n = 0;
            for (Bit k : s.bits) {
                n++;
                if (k.far > front) continue;
                double since = age - k.far / s.opens, len = Math.hypot(k.x1 - k.x0, k.z1 - k.z0), wide = k.wide * big * Math.min(1, since / 0.08 + 0.3) * shut;
                double heat = 1.15 * Math.exp(-since * 2.6 / s.life) + by - 0.1 * k.far + 0.13 * Math.sin(t * 5 - k.far * 6 + n % 3);
                double nx = -(k.z1 - k.z0) / len, nz = (k.x1 - k.x0) / len;
                if (wide < g * 0.3) wide = 0;
                for (double x = 0; x < len; x += g * 0.85) {
                    double u = x / len, cx = s.at.x - base.x + k.x0 + (k.x1 - k.x0) * u, cz = s.at.z - base.z + k.z0 + (k.z1 - k.z0) * u;
                    for (double d = -wide; d <= wide; d += g * 0.9) {
                        double q = heat - 0.35 * Math.abs(d) / Math.max(g, wide);
                        px.put(cx + nx * d, y, cz + nz * d, q > 0.86 ? hot : q > 0.62 ? light : q > 0.42 ? full : q > 0.26 ? deep : dead);
                    }
                    // (its lips, heaved up: broken bits of the floor, tipped back off it, sinking again as it shuts)
                    if (wide > g * 1.4) for (int side = -1; side <= 1; side += 2) {
                        double up = hash(s.seed + n * 31L + side) * 0.11 * Math.min(1, since / 0.06) * shut * big;
                        for (double h = 0; h < up; h += g * 0.9) px.put(cx + nx * side * (wide + g + h * 0.7), y + h, cz + nz * side * (wide + g + h * 0.7), h > up - g ? 0x4A4041 : dead);
                    }
                }
                // Fire stands in it while it's hot, taller where it's wider.
                long lick = s.seed + n * 131L;
                double tall = (heat - 0.55) * (0.16 + 2.4 * k.wide) * (0.55 + 0.45 * Math.sin(t * 13 + hash(lick) * 30)) * big;
                if (hash(lick + 1) < 0.34) for (double h = 0; h < tall; h += g * 0.85) {
                    double q = h / tall, wag = 0.05 * q * Math.sin(t * 8 - q * 4 + n);
                    px.ball(s.at.x - base.x + k.x1 + wag, y + h, s.at.z - base.z + k.z1 + wag, 0.045 * (1 - q), q < 0.35 ? hot : q < 0.7 ? light : full);
                }
                if (hash(lick + 2) < 0.16 && heat > 0.4) {
                    double q = (t * 0.7 + hash(lick + 3)) % 1;
                    px.put(s.at.x - base.x + k.x1 + 0.1 * Math.sin(q * 6 + n), y + 0.75 * q * big, s.at.z - base.z + k.z1 + 0.1 * Math.cos(q * 5 + n), q < 0.4 ? hot : q < 0.75 ? light : full);
                }
            }
            // Someone else's foot in it, still hot: it spits, right there.
            if (age < 0.5 * s.life) for (LivingEntity x : near) {
                Vec3d f = x.getLerpedPos(td);
                if (Math.abs(f.y - s.at.y) > 0.2) continue;
                for (Bit k : s.bits) {
                    if (k.far > front || Math.hypot(s.at.x + k.x1 - f.x, s.at.z + k.z1 - f.z) > 0.2) continue;
                    for (int i = 0; i < 12; i++) {
                        double life = t * 2.1 + hash(x.getId() * 31L + i), q = life % 1, a = 6.283 * hash(i * 7L + (long) life), r = 0.08 + 0.3 * q;
                        px.ball(f.x - base.x + Math.cos(a) * r, y + (1.5 * q - 1.5 * q * q) * (0.6 + 0.6 * hash(i * 11L)) * big, f.z - base.z + Math.sin(a) * r, 0.03 * (1 - q), q < 0.4 ? hot : light);
                    }
                    break;
                }
            }
        }
    }
}
