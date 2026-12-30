package net.pglol.katamod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.pglol.kata.client.Hitbox;
import net.pglol.kata.client.Pixels;
import net.pglol.kata.client.Spirit;
import net.pglol.katamod.client.Aura.Lit;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.pglol.katamod.client.Aura.BODY;
import static net.pglol.katamod.client.Aura.EDGE;
import static net.pglol.katamod.client.Aura.clamp;
import static net.pglol.katamod.client.Aura.hash;
import static net.pglol.katamod.client.Aura.mix;

/**
 * What an aura does to what's round it, as Storm's lightning does (Aura.strike): never aimed at anyone. It sheds what it's made of, on
 * its own beat, whichever way that goes; and only where a piece of it really gets to somebody (their own body, part by part), the floor or
 * a wall does anything show there, at that very spot. Nothing's ever simply put on a person. For show alone: it hurts and moves nobody.
 */
final class AuraReach {
    private AuraReach() {}

    /** Loose pieces at most, for one aura; how far off someone can be and still be looked at for it (blocks). */
    private static final int MOST = 230;
    private static final double FAR = 4.5;

    /** One loose piece: flying, or stuck where it landed (on a part of somebody, held in that part's own directions; or on a block). */
    private static final class Piece {
        Vec3d p, v, n = new Vec3d(0, 1, 0), local;
        double age, life, landed = -1, size;
        long seed;
        int who = -1, part;
        boolean small, bounced;
    }

    /** What's loose off one aura, and how things stood a moment ago (so as to know what's just happened). */
    static final class Loose {
        final ArrayList<Piece> all = new ArrayList<>();
        final AuraGround.Broken floor = new AuraGround.Broken();
        final Map<Integer, Vec3d> was = new HashMap<>();
        List<LivingEntity> near = List.of();
        long last, asked, seen, count;
        int kicks = -1;
        double owed;
        boolean struck;
        Pixels px;
        Vec3d base;
        /** The dragon: who it's got hold of (their middle), since when, how far it's gone over to them and how tight it is (0..1), how big they are, and the side it came from. */
        Vec3d prey;
        double out, rest, tight, wide = 0.3, high = 1.8, from;
        int hunted = -1;
        long shut;
        Vec3d shutAt;
        /** Where the nearest of anyone is (the middle of them), if they're near at all. */
        Vec3d nearest;
    }

    private static double some(Loose o) {
        return hash(++o.count * 7919L + 13);
    }

    private static Vec3d any(Loose o, double up) {
        double a = Math.PI * 2 * some(o), y = up + (some(o) - 0.5) * 0.9;
        return new Vec3d(Math.cos(a), y, Math.sin(a)).normalize();
    }

    private static Piece loose(Loose o, Vec3d p, Vec3d v, double life, double size) {
        Piece n = new Piece();
        n.p = p;
        n.v = v;
        n.life = life;
        n.size = size;
        n.seed = o.count * 131L + (long) (some(o) * 1e6);
        if (o.all.size() < MOST) o.all.add(n);
        return n;
    }

    static boolean solid(World w, Vec3d p) {
        BlockPos at = BlockPos.ofFloored(p);
        var shape = w.getBlockState(at).getCollisionShape(w, at);
        if (shape.isEmpty()) return false;
        double x = p.x - at.getX(), y = p.y - at.getY(), z = p.z - at.getZ();
        for (var b : shape.getBoundingBoxes()) if (b.contains(x, y, z)) return true;
        return false;
    }

    /** Is it in that part of them? */
    private static boolean in(Hitbox.Box b, Vec3d p, double room) {
        Vec3d d = p.subtract(b.c());
        return Math.abs(d.dotProduct(b.ax())) < b.hx() + room && Math.abs(d.dotProduct(b.ay())) < b.hy() + room && Math.abs(d.dotProduct(b.az())) < b.hz() + room;
    }

    /** It's got to somebody: it holds to that part, on the side it came in by. */
    private static void stick(Piece n, LivingEntity who, int part, Hitbox.Box b) {
        Vec3d d = n.p.subtract(b.c());
        double x = d.dotProduct(b.ax()), y = MathHelper.clamp(d.dotProduct(b.ay()), -b.hy(), b.hy()), z = d.dotProduct(b.az());
        if (b.hx() - Math.abs(x) < b.hz() - Math.abs(z)) {
            x = x < 0 ? -b.hx() - 0.015 : b.hx() + 0.015;
            z = MathHelper.clamp(z, -b.hz(), b.hz());
        } else {
            z = z < 0 ? -b.hz() - 0.015 : b.hz() + 0.015;
            x = MathHelper.clamp(x, -b.hx(), b.hx());
        }
        n.who = who.getId();
        n.part = part;
        n.local = new Vec3d(x, y, z);
        n.landed = 0;
    }

    /** Aura.draw calls it every frame, whatever the aura's doing, so what's loose lives out its time even once it's put away. */
    static void draw(VertexConsumer vc, Matrix4f m, Vec3d cam, LivingEntity e, Lit l, Vec3d at, Vec3d heart, int style, int c, long now) {
        Loose o = l.loose;
        double dt = o.last == 0 ? 0 : Math.min(0.05, (now - o.last) / 1e9), big = e.getHeight() / 1.8;
        o.last = now;
        if (style == Spirit.STORM || at.squaredDistanceTo(cam) > 32 * 32) {
            o.all.clear();
            o.floor.all.clear();
            return;
        }
        World w = e.getWorld();
        if (now - o.asked > 100_000_000L) {
            o.asked = now;
            o.near = w.getEntitiesByClass(LivingEntity.class, e.getBoundingBox().expand(FAR), x -> x != e && x.isAlive() && !x.isInvisible() && !x.isSpectator());
        }
        float td = MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false);
        boolean out = l.on && l.level > 0.8f && l.hold < 0.3;
        shed(o, l, w, at, heart, style, big, dt, out, now, td);
        fly(o, w, heart, style, dt, td);
        if (o.base == null || o.base.squaredDistanceTo(at) > 24 * 24) o.base = new Vec3d(Math.floor(at.x), Math.floor(at.y), Math.floor(at.z));
        if (o.px == null) o.px = new Pixels(Pixels.FINE);
        Pixels px = o.px;
        px.clear();
        for (Piece n : o.all) show(px, n, o.base, style, c, big, heart, now / 1e9 % 10000);
        if (style == Spirit.CINDER) {
            AuraGround.tread(o.floor, l, e, at, dt, out, now, big);
            AuraGround.draw(px, o.floor, l, o.near, at, o.base, c, big, now, td);
        }
        if (style == Spirit.SHROUD && out && l.floor) for (LivingEntity x : o.near) splash(px, x, l, at, o.base, c, big, now, td);
        if (style == Spirit.INFINITY && out) for (LivingEntity x : o.near) press(px, x, l, o, at, heart, c, dt, now, td);
        if (style == Spirit.RESONANCE && out) for (LivingEntity x : o.near) ringing(px, x, l, at, o.base, c, big, now, td);
        o.nearest = null;
        for (LivingEntity x : o.near) {
            Vec3d mid = x.getLerpedPos(td).add(0, x.getHeight() * 0.62, 0);
            if (o.nearest == null || mid.squaredDistanceTo(at) < o.nearest.squaredDistanceTo(at)) o.nearest = mid;
        }
        if (style == Spirit.DRAGON || style == Spirit.MURMUR) hunt(o, l, at, dt, out, now, td, c, big, style);
        Vec3d eye = cam.subtract(o.base);
        px.thin((x, y, z) -> eye.squaredDistanceTo(x, y, z) < 0.5 ? 0 : 1); // (never in your own face)
        px.draw(vc, m, o.base.subtract(cam), -1, 1, 0.4f);
    }

    /** What comes off it, and when: a little all the while; more when it lets go of some (Lit.kicks) or they strike; and in a burst, all it's got. */
    private static void shed(Loose o, Lit l, World w, Vec3d at, Vec3d heart, int style, double big, double dt, boolean out, long now, float td) {
        boolean kick = out && o.kicks != -1 && l.kicks != o.kicks, hit = now - l.struck < 60_000_000L, struck = out && hit && !o.struck && l.limb != null;
        o.kicks = l.kicks;
        o.struck = hit;
        if (!out) return;
        double rate = switch (style) {
            case Spirit.BLAZE -> 5 + 55 * l.burst;
            case Spirit.CINDER -> 3 + 50 * l.burst;
            case Spirit.BLOOM -> 4 + 45 * l.burst;
            case Spirit.NIGHT -> 14 * l.burst;
            case Spirit.VOID -> 70 * l.burst + (Aura.felt(l, style) > 0.1 ? 110 : 0);
            default -> 0;
        };
        o.owed += rate * dt;
        int many = (int) o.owed;
        o.owed -= many;
        double gust = l.burst > 0.3 ? 1.5 : 1;
        for (int k = 0; k < many; k++) one(o, w, at, heart, style, big, gust, null, td);
        if (kick) {
            // (all that goes at once goes much the same way: whichever way that is)
            Vec3d way = any(o, 0.15);
            int n = switch (style) {
                case Spirit.BLAZE -> 12;
                case Spirit.CINDER -> 26;
                case Spirit.BLOOM -> 22;
                case Spirit.NIGHT -> 5;
                default -> 0;
            };
            for (int k = 0; k < n; k++) one(o, w, at, heart, style, big, 1.35, style == Spirit.CINDER || style == Spirit.NIGHT ? null : way, td);
        }
        if (struck) {
            Vec3d way = l.limb[2].subtract(l.limb[0]);
            if (way.lengthSquared() > 0.01) for (int k = 0; k < (style == Spirit.NIGHT ? 1 : 7); k++) one(o, w, at, l.limb[2], style, big, 1.3, way.normalize(), td);
        }
    }

    private static void one(Loose o, World w, Vec3d at, Vec3d from, int style, double big, double hard, Vec3d way, float td) {
        Vec3d d = any(o, style == Spirit.CINDER ? 0.5 : style == Spirit.BLAZE ? 0.35 : 0.1);
        if (way != null) d = way.multiply(1.5).add(d.multiply(0.75)).normalize();
        double s = some(o);
        switch (style) {
            case Spirit.BLAZE -> loose(o, from.add(d.multiply(0.3 * big)).add(0, (some(o) - 0.6) * 0.7 * big, 0), d.multiply((1.6 + 2.2 * s) * hard), 0.45 + 0.35 * some(o), (0.05 + 0.035 * s) * big);
            case Spirit.CINDER -> loose(o, from.add(d.multiply(0.2 * big)), d.multiply((2 + 2.6 * s) * hard), 3, (0.018 + 0.022 * some(o)) * big);
            case Spirit.BLOOM -> loose(o, from.add(d.multiply(0.4 * big)), d.multiply((1.4 + 1.8 * s) * hard), 4, (0.045 + 0.02 * some(o)) * big);
            case Spirit.NIGHT -> loose(o, from.add(d.multiply(0.3 * big)), new Vec3d(d.x, d.y * 0.4, d.z).normalize().multiply(9), 0.34, (0.3 + 0.15 * s) * big);
            case Spirit.VOID -> dust(o, w, at, from, big, td);
            default -> { }
        }
    }

    /** It breathes in: what's loose goes to it, off the floor round about, and off whoever's side is turned to it, the near before the far. */
    private static void dust(Loose o, World w, Vec3d at, Vec3d heart, double big, float td) {
        double a = Math.PI * 2 * some(o), r = 0.8 + 2.4 * some(o);
        Vec3d p = null;
        if (!o.near.isEmpty() && some(o) < 0.45) {
            LivingEntity x = o.near.get((int) (some(o) * o.near.size()) % o.near.size());
            double off = x.getLerpedPos(td).distanceTo(at);
            var body = off > 3 || some(o) < off / 3.4 ? List.<Hitbox.Box>of() : Hitbox.of(x, td);
            if (!body.isEmpty()) {
                Hitbox.Box b = body.get((int) (some(o) * body.size()) % body.size());
                Vec3d q = Aura.off(b, Math.PI * 2 * some(o), 1.8 * some(o) - 0.9, 0.03);
                if (q.subtract(b.c()).dotProduct(heart.subtract(b.c())) > 0) p = q; // (only the side that's turned to it)
            }
        }
        if (p == null) {
            p = at.add(Math.cos(a) * r, 0.04, Math.sin(a) * r);
            if (solid(w, p) || !solid(w, p.add(0, -0.1, 0))) return;
        }
        loose(o, p, Vec3d.ZERO, 1.7, 0.02 * big);
    }

    /** They fly as what they are does (fire up, coals down, petals on the air), till they meet somebody, or the ground. */
    private static void fly(Loose o, World w, Vec3d heart, int style, double dt, float td) {
        ArrayList<Piece> more = new ArrayList<>();
        o.all.removeIf(n -> {
            n.age += dt;
            if (n.landed >= 0) {
                n.landed += dt;
                double stays = style == Spirit.CINDER ? 2.2 : style == Spirit.BLOOM ? 2.6 : style == Spirit.BLAZE ? 0.8 + 0.6 * hash(n.seed) : 0.45;
                if (n.landed > stays) return true;
                if (n.who < 0) return false;
                if (!(w.getEntityById(n.who) instanceof LivingEntity x) || !x.isAlive()) return true;
                var body = Hitbox.of(x, td);
                if (n.part >= body.size()) return true;
                Hitbox.Box b = body.get(n.part);
                n.p = b.c().add(b.ax().multiply(n.local.x)).add(b.ay().multiply(n.local.y)).add(b.az().multiply(n.local.z));
                n.n = n.p.subtract(b.c().add(b.ay().multiply(n.local.y))).normalize();
                return false;
            }
            if (n.age > n.life) return true;
            switch (style) {
                case Spirit.BLAZE -> n.v = n.v.multiply(Math.exp(-2.4 * dt)).add(0, 3.4 * dt, 0);
                case Spirit.CINDER -> n.v = n.v.add(0, -8 * dt, 0);
                case Spirit.BLOOM -> n.v = n.v.multiply(Math.exp(-1.3 * dt)).add(Math.sin(n.age * 5 + n.seed % 7) * 2 * dt, -0.9 * dt, Math.cos(n.age * 4.3 + n.seed % 5) * 2 * dt);
                case Spirit.NIGHT -> {
                    if (n.small) n.v = n.v.add(0, -7 * dt, 0);
                }
                default -> {
                    // (harder the nearer it gets, and round)
                    Vec3d to = heart.subtract(n.p);
                    double d = Math.max(0.2, to.length());
                    if (d < 0.32) return true;
                    Vec3d in = to.multiply(1 / d), round = new Vec3d(-in.z, 0, in.x);
                    n.v = n.v.multiply(Math.exp(-1.5 * dt)).add(in.multiply((5 + 9 / d) * dt)).add(round.multiply(4 / d * dt));
                }
            }
            Vec3d go = n.v.multiply(dt);
            int steps = MathHelper.clamp((int) Math.ceil(go.length() / 0.08), 1, 8);
            for (int k = 0; k < steps; k++) {
                n.p = n.p.add(go.multiply(1.0 / steps));
                if (style == Spirit.VOID || n.small && n.age < 0.08) continue;
                if (!n.small) for (LivingEntity x : o.near) {
                    if (x.squaredDistanceTo(n.p.x, x.getY(), n.p.z) > 1.7) continue;
                    var body = Hitbox.of(x, td);
                    for (int i = 0; i < body.size(); i++) if (in(body.get(i), n.p, 0.03)) {
                        Vec3d v = n.v;
                        stick(n, x, i, body.get(i));
                        if (style == Spirit.NIGHT) shatter(n, v, more);
                        return false;
                    }
                }
                if (solid(w, n.p)) {
                    Vec3d back = n.p.subtract(go.multiply(1.5 / steps));
                    boolean up = !solid(w, new Vec3d(n.p.x, back.y, n.p.z));
                    if (n.small) return true;
                    n.p = back;
                    if (style == Spirit.CINDER && !n.bounced && n.v.length() > 2) {
                        n.bounced = true;
                        n.v = up ? new Vec3d(n.v.x * 0.45, -n.v.y * 0.35, n.v.z * 0.45) : new Vec3d(-n.v.x * 0.3, n.v.y * 0.5, -n.v.z * 0.3);
                        return false;
                    }
                    n.n = up ? new Vec3d(0, 1, 0) : new Vec3d(-n.v.x, 0, -n.v.z).normalize();
                    n.landed = 0;
                    if (style == Spirit.NIGHT) shatter(n, n.v, more);
                    return false;
                }
            }
            return false;
        });
        for (Piece n : more) if (o.all.size() < MOST) o.all.add(n);
    }

    /** A blade that's met something breaks on it. */
    private static void shatter(Piece n, Vec3d v, List<Piece> more) {
        for (int k = 0; k < 9; k++) {
            Piece s = new Piece();
            s.small = true;
            s.p = n.p;
            s.v = v.multiply(-0.18).add((hash(n.seed + k) - 0.5) * 4.5, 0.4 + 2.4 * hash(n.seed + k * 3L), (hash(n.seed + k * 5L) - 0.5) * 4.5);
            s.life = 0.35 + 0.25 * hash(n.seed + k * 7L);
            s.size = 0.03;
            s.seed = n.seed + k * 11L;
            more.add(s);
        }
    }

    private static void show(Pixels px, Piece n, Vec3d base, int style, int c, double big, Vec3d heart, double t) {
        int hot = mix(EDGE[c], 0xFFFFFF, 0.55f), light = mix(BODY[c], EDGE[c], 0.6f), full = BODY[c];
        double g = px.g, x = n.p.x - base.x, y = n.p.y - base.y, z = n.p.z - base.z, s = n.landed;
        switch (style) {
            case Spirit.BLAZE -> {
                if (s < 0) {
                    // (a tongue of it, torn off: its tail behind it, thinner and thinner)
                    double left = 1 - n.age / n.life;
                    for (int i = 0; i < 7; i++) {
                        double b = i * 0.022;
                        px.ball(x - n.v.x * b, y - n.v.y * b, z - n.v.z * b, n.size * (0.35 + 0.65 * left) * (1 - i / 7.0), i < 2 && left > 0.35 ? hot : i < 4 ? light : full);
                    }
                } else {
                    // Caught: one flame, there where it hit, up off it, till it's burnt out.
                    double all = 0.8 + 0.6 * hash(n.seed), u = s / all, tall = 0.3 * Math.min(1, s / 0.09) * Math.pow(1 - u, 0.7) * (0.85 + 0.15 * Math.sin(t * 23 + n.seed % 7)) * big;
                    for (double h = 0; h < tall; h += g * 0.8) {
                        double q = h / tall, wag = 0.05 * q * Math.sin(t * 11 - q * 4 + n.seed % 5);
                        px.ball(x + n.n.x * 0.03 + wag, y + h, z + n.n.z * 0.03 + wag, n.size * 0.85 * (1 - q) * (1 - 0.5 * u), q < 0.35 && u < 0.7 ? hot : q < 0.7 ? light : full);
                    }
                }
            }
            case Spirit.CINDER -> {
                if (s < 0) {
                    for (int i = 0; i < 5; i++) px.ball(x - n.v.x * i * 0.012, y - n.v.y * i * 0.012, z - n.v.z * i * 0.012, i == 0 ? n.size : 0, i < 2 ? hot : i < 4 ? light : full);
                } else {
                    double u = s / 2.2, drop = n.who >= 0 ? clamp((u - 0.85) / 0.15) : 0;
                    int rgb = u < 0.12 ? hot : u < 0.4 ? hash(n.seed + (long) (t * 9)) < 0.3 ? hot : light : u < 0.65 ? full : mix(full, 0x2B2627, (float) clamp((u - 0.65) / 0.15));
                    px.ball(x, y - 0.5 * drop * drop, z, n.size * (1 - 0.7 * clamp((u - 0.8) / 0.2)), rgb);
                }
            }
            case Spirit.NIGHT -> {
                if (n.small) px.ball(x, y, z, n.size * (1 - n.age / n.life), n.age < 0.12 ? light : full);
                else if (s < 0) Aura.blade(px, x - n.v.x * 0.03, y - n.v.y * 0.03, z - n.v.z * 0.03, Math.atan2(n.v.z, n.v.x), hash(n.seed) * 2 - 1, n.size, 1.7, 0.1 * big, c, g);
                else {
                    // The mark of it, one line across where it broke, closing from its ends.
                    double half = 0.2 * big * Math.min(1, s / 0.03) * (1 - Math.pow(s / 0.45, 2)), lean = hash(n.seed) * 1.6 - 0.8;
                    Vec3d side = n.n.y > 0.7 ? new Vec3d(1, 0, 0) : new Vec3d(-n.n.z, 0, n.n.x).normalize();
                    for (double d = -half; d <= half; d += g * 0.7) {
                        double up = n.n.y > 0.7 ? 0 : d * lean;
                        px.put(x + side.x * d, y + up, z + side.z * d + (n.n.y > 0.7 ? d * lean : 0), Math.abs(d) < half * 0.5 && s < 0.15 ? hot : light);
                        if (Math.abs(d) < half * 0.6) px.put(x + side.x * d, y + up - g, z + side.z * d + (n.n.y > 0.7 ? d * lean : 0), full);
                    }
                }
            }
            case Spirit.VOID -> {
                // (drawn out longer the faster it falls)
                double near = n.p.distanceTo(heart);
                for (int i = 0; i < 9; i++) {
                    double b = i * 0.013;
                    if (b > n.age) break;
                    px.put(x - n.v.x * b, y - n.v.y * b, z - n.v.z * b, near < 0.55 ? 0x07050E : i < 2 ? hot : i < 5 ? light : full);
                }
            }
            case Spirit.BLOOM -> {
                double fall = s < 0 ? 0 : clamp((s - 2.2) / 0.4);
                AuraForms.petal(px, new Vec3d(x, y - 0.4 * fall * fall, z), n.seed, s < 0 ? n.age * 6 : 0, n.size * (1 - 0.6 * fall), c);
            }
            default -> { }
        }
    }

    /** Shroud: the wave it throws over the floor (Aura.wave) goes out as it always does; whoever's legs are in the way of it, it breaks on them. */
    private static void splash(Pixels px, LivingEntity x, Lit l, Vec3d at, Vec3d base, int c, double big, long now, float td) {
        Vec3d feet = x.getLerpedPos(td), d = feet.subtract(at);
        double off = d.horizontalLength() - 0.22;
        if (Math.abs(d.y) > 0.5 || off < 0.2) return;
        double s = -1, high = 0;
        if (l.kickAt != 0) {
            double u = 1 - Math.pow(1 - (off / big - 0.4) / Aura.SURGE, 1 / 2.2); // (when the front of it gets there: Aura.wave, the other way about)
            if (off / big < 0.4 + 0.96 * Aura.SURGE) {
                s = (now - l.kickAt) / 1e9 - 0.12 - 0.6 * Math.max(0, u);
                high = 0.62 * (1 - 0.45 * u);
            }
        }
        if (l.burst > 0.4 && off < 2.7) {
            // (forced out, it doesn't stop coming)
            s = 0.1 + 0.25 * (l.gale / 0.45 - Math.floor(l.gale / 0.45));
            high = 0.75 * (1 - off / 4);
        }
        if (s < 0 || s > 0.6) return;
        double g = px.g, u = s / 0.6, from = Math.atan2(-d.z, -d.x), up = high * Math.sin(Math.PI * Math.min(1, 0.15 + u * 0.85)) * big;
        int hot = mix(EDGE[c], 0xFFFFFF, 0.6f), light = mix(BODY[c], EDGE[c], 0.5f);
        double fx = feet.x - base.x, fy = feet.y - base.y, fz = feet.z - base.z, r = 0.27 + 0.16 * u;
        // Up the side it came from, highest in the middle, and away round both sides of them.
        for (double a = -1.9; a <= 1.9; a += g * 0.85 / r) {
            double own = up * Math.pow(Math.cos(a * 0.8), 1.5) * (0.75 + 0.25 * Math.sin(a * 9 + l.kicks));
            if (!(own > 0)) continue;
            for (double y = 0.02; y < own; y += g * 0.85) {
                double q = y / own, rr = r + 0.14 * q * q + 0.12 * Math.abs(a) * u;
                px.put(fx + Math.cos(from + a) * rr, fy + y, fz + Math.sin(from + a) * rr, q > 0.75 ? hot : q > 0.4 ? light : BODY[c]);
            }
        }
        for (int k = 0; k < 16; k++) {
            double a = from + (hash(l.kicks * 31L + k) - 0.5) * 2.6, out = r + s * (0.5 + 1.1 * hash(k * 7L)), y = 0.2 + s * (1.4 + 1.8 * hash(k * 5L + l.kicks)) - 4.5 * s * s;
            if (y > 0.02) px.ball(fx + Math.cos(a) * out, fy + y * big, fz + Math.sin(a) * out, 0.022 * (1 - u), k % 3 == 0 ? hot : light);
        }
    }

    /**
     * Whoever stands in a burst is in its way: what would have gone through them heaps up on them and parts round both sides, and there's none of
     * it behind them till it closes again further out. `from` as it comes, `to` as it's left (both from the feet of the one it belongs to).
     */
    static void part(Pixels from, Pixels to, Lit l, LivingEntity e, Vec3d at, float td) {
        to.clear();
        List<double[]> stood = new ArrayList<>();
        for (LivingEntity x : l.loose.near) {
            Vec3d d = x.getLerpedPos(td).subtract(at);
            double off = d.horizontalLength();
            if (off > 0.5 && off < FAR) stood.add(new double[] {d.x / off, d.z / off, off, d.y, d.y + x.getHeight() + 0.05, 0.12 + 0.36 * x.getWidth()});
        }
        from.each((x, y, z, rgb) -> {
            for (double[] b : stood) {
                double along = x * b[0] + z * b[1] - b[2];
                if (along < -0.36 || along > 2.2 || y < b[3] || y > b[4]) continue;
                double across = z * b[0] - x * b[1], wide = b[5] * (along < 0 ? Math.sqrt(1 - Math.pow(along / 0.36, 2)) : 1 - along / 2.2);
                if (Math.abs(across) >= wide) continue;
                if (along > 0.2) return;
                // (what hits them slides off to the side it was nearer, up against the rest of it, and rides up a little)
                double way = across < 0 ? -1 : 1, new_ = way * (wide + 0.02 + 0.09 * hash((long) (x * 977) * 31 + (long) (y * 983) * 17 + (long) (z * 991)));
                double go = along + b[2];
                to.put(b[0] * go - b[1] * new_, y + 0.05 * (1 - Math.abs(across) / wide), b[1] * go + b[0] * new_, rgb);
                return;
            }
            to.put(x, y, z, rgb);
        });
    }

    /** Infinity: come at them, and there's more and more room in the way. Where a hand, a foot or a head is nearly there, the air packs up in front of it. */
    private static void press(Pixels px, LivingEntity x, Lit l, Loose o, Vec3d at, Vec3d heart, int c, double dt, long now, float td) {
        double far = 1.55 + 1.2 * l.burst, t = now / 1e9 % 10000;
        Vec3d base = o.base;
        if (x.squaredDistanceTo(at) > (far + 1) * (far + 1)) return;
        var body = Hitbox.of(x, td);
        for (int i = 0; i < body.size(); i++) {
            Hitbox.Box b = body.get(i);
            Vec3d best = null;
            double least = far;
            for (int e = -1; e <= 1; e++) {
                Vec3d q = b.c().add(b.ay().multiply(e * b.hy()));
                double d = Math.hypot(q.x - at.x, q.z - at.z);
                if (d < least && q.y > at.y - 0.2 && q.y < at.y + 2.4) {
                    least = d;
                    best = q;
                }
            }
            if (best == null || least < 0.35) continue;
            double k = clamp((far - least) / 0.7);
            Vec3d in = new Vec3d(at.x - best.x, (heart.y - best.y) * 0.4, at.z - best.z).normalize(), side = new Vec3d(-in.z, 0, in.x).normalize(), up = side.crossProduct(in).normalize();
            Vec3d wall = best.add(in.multiply(Math.min(0.24, least * 0.4))).subtract(base);
            int many = (int) (5 + 22 * k);
            for (int n = 0; n < many; n++) {
                long own = x.getId() * 131L + i * 7919L + n * 31L;
                double a = n * 2.399963, r = 0.032 * Math.sqrt(n) * (1.5 + 0.9 * k), sink = 0.05 * (r / 0.2) * (r / 0.2);
                if (hash(own + (long) (t * 3 + hash(own))) < 0.18) continue;
                Vec3d p = wall.add(side.multiply(Math.cos(a) * r)).add(up.multiply(Math.sin(a) * r)).add(in.multiply(-sink));
                int rgb = n < 6 * k ? mix(EDGE[c], 0xFFFFFF, 0.6f) : n < many * 0.6 ? mix(BODY[c], EDGE[c], 0.6f) : BODY[c];
                double len = 0.05 + 0.2 * k * hash(own + 5);
                for (double d = 0; d < len; d += px.g * 0.9) px.put(p.x + in.x * d, p.y + in.y * d, p.z + in.z * d, d < px.g ? rgb : BODY[c]);
            }
        }
    }

    /** Resonance: each note goes out from them; and as it gets to somebody it rings in them too, the side of them it came to: the same figure, a moment, in grains. */
    private static void ringing(Pixels px, LivingEntity x, Lit l, Vec3d at, Vec3d base, int c, double big, long now, float td) {
        double off = x.getLerpedPos(td).distanceTo(at), s = (now - (l.burst > 0.3 ? l.noteAt : Math.max(l.kickAt, l.fight.sentAt))) / 1e9 - Math.max(0, off - 0.6) / 7;
        if (s < 0 || s > 0.6 || off > 4) return;
        double q = s / 0.6, g = px.g;
        int hot = mix(EDGE[c], 0xFFFFFF, 0.55f), light = mix(BODY[c], EDGE[c], 0.6f);
        for (Hitbox.Box b : Hitbox.of(x, td)) {
            int as = (int) (4 * (b.hx() + b.hz()) / g), vs = (int) (2 * b.hy() / g);
            for (int i = 0; i < as; i++) for (int j = 0; j <= vs; j++) {
                double a = Math.PI * 2 * i / as, y = 2.0 * j / Math.max(1, vs) - 1;
                Vec3d p = Aura.off(b, a, y, 0.02);
                if (p.subtract(b.c()).subtract(b.ay().multiply(y * b.hy())).dotProduct(at.subtract(p)) < 0) continue;
                double wave = Math.abs(Math.cos(p.distanceTo(at.add(0, 1.2 * big, 0)) * 26 - s * 30));
                if (wave > 0.42 * (1 - q)) continue;
                Vec3d w = p.add(p.subtract(b.c()).normalize().multiply(0.1 * hash(i * 31L + j) * Math.sin(Math.PI * q))).subtract(base);
                px.put(w.x, w.y, w.z, wave < 0.14 ? hot : light);
            }
        }
    }

    /** How long it keeps hold (s), and when in that it closes on them. */
    private static final double HOLDS = 1.35, SHUTS = 0.42;

    /**
     * The dragon's alive, and it's strong. Whoever comes in close or moves sharply there, and whoever its own have just hit, it goes for: over to
     * them, round them, and it shuts on them, hard enough that the floor and the air know it; it holds a moment, and it's gone back
     * (AuraForms.coil draws it). It never lets go of who it belongs to, and it's only ever on one of them.
     */
    private static void hunt(Loose o, Lit l, Vec3d at, double dt, boolean out, long now, float td, int c, double big, int style) {
        o.rest = Math.max(0, o.rest - dt);
        LivingEntity still = null, best = null;
        double least = 9;
        boolean fought = now - l.struck < 400_000_000L;
        for (LivingEntity x : o.near) {
            Vec3d p = x.getLerpedPos(td), was = o.was.put(x.getId(), p);
            if (x.getId() == o.hunted) still = x;
            if (!out || was == null || dt <= 0 || o.hunted != -1) continue;
            double fast = p.subtract(was).length() / dt, far = p.distanceTo(at);
            boolean hurt = x.hurtTime > 4 && fought, stirs = fast > 2.2 && fast < 40 || x.handSwinging || x.hurtTime > 4;
            if (o.rest > (hurt ? 2.4 : stirs ? 1.5 : 0) || far > (hurt || stirs ? 3.4 : 2.7) || far >= least) continue;
            least = far;
            best = x;
        }
        if (best != null) {
            still = best;
            o.hunted = best.getId();
            o.seen = now;
            o.struck = false;
            Vec3d d = best.getLerpedPos(td).subtract(at);
            o.from = Math.atan2(-d.z, -d.x);
        }
        o.was.keySet().removeIf(id -> o.near.stream().noneMatch(x -> x.getId() == id));
        double s = (now - o.seen) / 1e9;
        if (still != null) {
            o.high = still.getHeight();
            o.wide = still.getWidth() * 0.5;
            // (where their body really is, lying down or thrown as well)
            var body = Hitbox.of(still, td);
            Vec3d mid = still.getLerpedPos(td).add(0, o.high * 0.56, 0);
            for (Hitbox.Box b : body) if (b.part() == net.pglol.kata.Fighting.Part.TORSO) mid = b.c();
            o.prey = o.prey == null || best != null ? mid : o.prey.lerp(mid, 1 - Math.exp(-dt * 30));
        }
        if (o.hunted != -1 && (still == null || !out || s > HOLDS || o.prey.distanceTo(at) > FAR)) {
            o.hunted = -1;
            o.rest = 3; // (sooner for whoever moves, and sooner still for whoever's been hit)
        }
        boolean has = o.hunted != -1;
        o.out += ((has ? 1 : 0) - o.out) * (1 - Math.exp(-dt * (has ? 11 : 4.5)));
        if (o.out < 0.01) o.out = 0;
        double was = o.tight;
        o.tight += ((has && s > SHUTS ? 1 : 0) - o.tight) * (1 - Math.exp(-dt * (has ? 26 : 6)));
        if (has && was < 0.5 && o.tight >= 0.5) {
            o.shut = now;
            if (style == Spirit.MURMUR) return; // (they've only come to look)
            o.shutAt = o.prey;
            var me = MinecraftClient.getInstance().player;
            if (me != null) {
                double near = still == me ? 1 : 1 - me.getPos().distanceTo(o.prey) / 7;
                if (near > 0) net.pglol.kata.client.ImpactFrames.jolt(0.5f, -0.7f, (float) (2.2 * near));
            }
        }
        // Where it shut: a hoop of it driven out from between its coils, and scales struck off, falling.
        double q = (now - o.shut) / 1e9 / 0.5;
        if (o.shutAt == null || q > 1.4) return;
        Pixels px = o.px;
        Vec3d m = o.shutAt.subtract(o.base);
        int hot = mix(EDGE[c], 0xFFFFFF, 0.55f), light = mix(BODY[c], EDGE[c], 0.6f);
        double g = px.g;
        if (q < 1) for (int ring = 0; ring < 2; ring++) {
            double r = o.wide * 1.4 + (1.25 - 0.45 * ring) * (1 - Math.pow(1 - q, 3)) * big, band = 0.13 * (1 - q) * big;
            int n = (int) (Math.PI * 2 * r / g / 0.9);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                if (hash(o.shut + ring * 31L + (long) (a * 6)) < q * 0.9) continue;
                for (double y = -band; y <= band; y += g * 0.9) px.put(m.x + Math.cos(a) * r, m.y + (ring == 0 ? 0.12 : -0.3) * o.high + y + 0.12 * r * Math.sin(a + ring * 2), m.z + Math.sin(a) * r, Math.abs(y) < band * 0.4 ? hot : light);
            }
        }
        for (int k = 0; k < 34; k++) {
            double z = q * 0.5, a = k * 2.399963, fast = 1.2 + 2.2 * hash(o.shut + k), up = 0.6 + 2 * hash(o.shut + k * 3L), y = m.y + (hash(o.shut + k * 5L) - 0.5) * 0.7 * o.high + up * z - 5 * z * z;
            Vec3d p = new Vec3d(m.x + Math.cos(a) * (o.wide + fast * z), y, m.z + Math.sin(a) * (o.wide + fast * z));
            double size = 0.045 * big * (1 - q / 1.4);
            for (double d = -size; d <= size; d += g * 0.9) for (double f = -size; f <= size - Math.abs(d); f += g * 0.9) px.put(p.x - Math.sin(a) * d, p.y + f, p.z + Math.cos(a) * d, f > size * 0.3 ? hot : k % 2 == 0 ? light : BODY[c]);
        }
    }
}
