package net.pglol.katamod.client;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Fighting;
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
 * The rarer auras as they're worn. None of them's a picture of anything: each is a mass that comes out of the body and stays on
 * it, and what tells one from another is the force in it: what falls in, what's slowed, what swells, sounds, swarms, strains.
 */
final class AuraSkin {
    private AuraSkin() {}

    private static final int DARK = 0x07050E;

    private static int hot(int c) {
        return mix(EDGE[c], 0xFFFFFF, 0.55f);
    }

    private static int light(int c) {
        return mix(BODY[c], EDGE[c], 0.6f);
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    private static void put(Pixels px, Vec3d p, int rgb) {
        if (p.y > AuraForms.low) px.put(p.x, p.y, p.z, rgb);
    }

    private static void ball(Pixels px, Vec3d p, double r, int rgb) {
        if (p.y > AuraForms.low) px.ball(p.x, p.y, p.z, r, rgb);
    }

    interface Spot {
        /** A place on the outside of a part (from the feet), which way's out from there and which way's along the skin, how much of a blow's on that part, and how much it's been drawn off it for one elsewhere. */
        void at(Hitbox.Box o, int part, long id, Vec3d p, Vec3d out, Vec3d side, double arm, double held);
    }

    /** All over them but the head, evenly: so many to a square block. */
    static void over(Lit l, List<Hitbox.Box> body, Vec3d at, double thick, Spot to) {
        for (int n = 0; n < body.size(); n++) {
            Hitbox.Box o = body.get(n);
            if (o.part() == Fighting.Part.HEAD) continue;
            double arm = arm(l, o), held = l.limb == null ? 0 : l.hit * (1 - arm);
            int many = (int) (thick * 8 * (o.hx() + o.hz()) * o.hy() * (1 + 0.5 * arm)) + 1;
            for (int k = 0; k < many; k++) {
                long id = n * 7919L + k * 104729L;
                double y = 1.96 * ((k * 0.618034) % 1) - 0.98, a = Math.PI * 2 * hash(id);
                Vec3d p = Aura.off(o, a, y, 0), out = p.subtract(o.c());
                out = out.subtract(o.ay().multiply(out.dotProduct(o.ay()))).normalize();
                to.at(o, n, id, p.subtract(at), out, o.ay().crossProduct(out).normalize(), arm, held);
            }
        }
    }

    /** How much of a blow is that part's. */
    static double arm(Lit l, Hitbox.Box o) {
        double arm = 0;
        if (l.limb != null) for (int q = 0; q < 2; q++) arm = Math.max(arm, l.hit * (1 - MathHelper.clamp((o.c().distanceTo(l.limb[q].lerp(l.limb[q + 1], 0.5)) - 0.12) * 8, 0, 1)));
        return arm;
    }

    /** Which way it's all dragged (blocks, for a block of it): back from where they're going, blown, and back up a limb that's hitting. */
    static Vec3d drag(Lit l, double arm) {
        Vec3d d = l.blow.multiply(0.8).add(l.heading.multiply(-1.5 * l.run));
        return l.limb == null ? d : d.add(l.limb[0].subtract(l.limb[2]).multiply(1.3 * arm));
    }

    interface Face {
        /** What colour it is that way round (-1: open there). */
        int at(Vec3d d);
    }

    /** A round of it, hollow. */
    static void shell(Pixels px, Vec3d o, double r, Face face) {
        int n = (int) (Math.PI * 4 * r * r / (px.g * px.g) * 1.3) + 6;
        for (int k = 0; k < n; k++) {
            double up = 1 - 2 * (k + 0.5) / n, w = Math.sqrt(1 - up * up), a = k * 2.399963;
            Vec3d d = new Vec3d(Math.cos(a) * w, up, Math.sin(a) * w);
            int rgb = face.at(d);
            if (rgb >= 0) put(px, o.add(d.multiply(r)), rgb);
        }
    }

    // ---- Void: weight. The dark lies on them thick and heavy, and whatever's near enough falls into it from every side: slow,
    // then drawn out long, then gone, white as it goes in.

    static void sink(Pixels px, Lit l, List<Hitbox.Box> body, Vec3d at, int c, double t, double tall, double big) {
        l.kind = Spirit.VOID;
        double felt = Aura.felt(l, Spirit.VOID), g = px.g;
        int hot = hot(c), light = light(c), full = BODY[c], deep = mix(BODY[c], DARK, 0.6f);
        over(l, body, at, 62, (o, n, id, p, out, side, arm, held) -> {
            Vec3d drag = drag(l, arm);
            if (hash(id + 1) < 0.66) {
                // The dark itself: lumps that shoulder up out of it and settle, its rim just lit.
                double heave = 0.5 + 0.5 * Math.sin(p.y * 5 - t * 1.3 + 3 * hash(id + 2) + n), r = (0.045 + 0.05 * heave + 0.05 * felt + 0.04 * arm + 0.025 * l.swell) * (1 - 0.5 * held) * big;
                Vec3d q = p.add(out.multiply(r * 0.45)).add(drag.multiply(0.1 + 0.16 * heave));
                ball(px, q, r, heave > 0.5 ? DARK : deep);
                if (heave > 0.55) for (int e = -1; e <= 1; e++) put(px, q.add(out.multiply(r + g * 0.6)).add(side.multiply(e * g)), heave > 0.9 ? hot : heave > 0.75 ? light : full);
                return;
            }
            double life = t * (0.55 + 0.5 * hash(id + 3)) + hash(id + 4), q = frac(life), far = (0.3 + 0.24 * hash(id + (long) life) + 0.35 * felt + 0.14 * l.swell + 0.2 * arm) * (1 - 0.5 * held) * tall * big, turn = hash(id + 5) < 0.5 ? -1 : 1, len = 0.24 + 0.4 * q;
            for (double u = 0; u < 1; u += 0.028) {
                double s = q - u * len;
                if (s < 0) break;
                double off = far * (1 - Math.pow(s, 2.6)), lean = far * (1 - s) * (0.4 + s);
                Vec3d w = p.add(out.multiply(off)).add(side.multiply(turn * lean * 0.8)).add(0, 0.7 * lean, 0).add(drag.multiply(off * 1.1));
                double r = 0.045 * s * (1 - u) * big;
                ball(px, w, r, off < 0.07 * big ? hot : s > 0.55 ? light : full);
            }
        });
    }

    // ---- Infinity: nothing gets there. It comes out of them quick, and goes half the way that's left, and half again; and it
    // packs up a hand's breadth off the skin, sheet behind sheet, that whatever's coming has to get through all of.

    static void slowed(Pixels px, Lit l, List<Hitbox.Box> body, Vec3d at, int c, double t, double tall, double big) {
        l.kind = Spirit.INFINITY;
        double felt = Aura.felt(l, Spirit.INFINITY), g = px.g;
        int hot = hot(c), light = light(c), full = BODY[c];
        over(l, body, at, 30, (o, n, id, p, out, side, arm, held) -> {
            double life = t * (0.24 + 0.1 * hash(id + 1)) + hash(id + 2), q = frac(life), gone = 1 - Math.pow(0.5, q * 7), ahead = out.dotProduct(l.heading) * l.run;
            // (going somewhere, it's crushed up in front of them, and strung out behind)
            double far = (0.15 + 0.07 * hash(id + (long) life) + 0.22 * felt + 0.08 * l.swell + 0.16 * arm) * (1 - 0.45 * held) * big * (ahead > 0 ? 1 - 0.45 * ahead : 1 - 1.4 * ahead), off = far * gone;
            Vec3d drag = drag(l, arm), up = out.crossProduct(side), tip = p.add(out.multiply(off)).add(drag.multiply(off * 0.8)).add(0, off * 0.25, 0);
            double wide = (0.045 + 0.1 * gone) * (q > 0.85 ? (1 - q) / 0.15 : 1) * (0.7 + 0.5 * hash(id + 3)) * big;
            for (double a = -wide; a <= wide; a += g * 0.9) for (double b = -wide; b <= wide; b += g * 0.9) {
                if (Math.abs(a) + Math.abs(b) > wide * 1.35) continue;
                put(px, tip.add(side.multiply(a)).add(up.multiply(b)), q < 0.12 ? 0xFFFFFF : Math.abs(a) + Math.abs(b) > wide * 1.0 ? hot : q < 0.3 ? light : q < 0.62 ? full : mix(full, 0x182038, 0.3f));
            }
            for (double x = off - 0.09 * big * (1 - gone) - g; x > 0 && x > off - 0.5 * far * Math.pow(0.5, q * 7) - g * 2; x -= g * 0.9) put(px, p.add(out.multiply(x)).add(drag.multiply(x * 0.8)), light);
        });
    }

    // ---- Bloom: more and more. It swells up out of them, soft and full, one place and then the next; stretches till it's thin,
    // and lets go; and there's always another coming up under it.

    static void swelling(Pixels px, Lit l, List<Hitbox.Box> body, Vec3d at, int c, double t, double tall, double big) {
        l.kind = Spirit.BLOOM;
        double felt = Aura.felt(l, Spirit.BLOOM);
        over(l, body, at, 24, (o, n, id, p, out, side, arm, held) -> {
            double life = t * (0.42 + 0.25 * hash(id + 1) + 0.3 * arm) + hash(id + 2), q = frac(life);
            long own = id + (long) life * 613L;
            swell(px, p.add(out.multiply(-0.02)), out.add(0, 0.55, 0).normalize(), (0.085 + 0.065 * hash(own + 3) + 0.05 * felt + 0.03 * l.swell + 0.05 * arm) * (1 - 0.45 * held) * (0.8 + 0.2 * tall) * big, q, own, drag(l, arm), c);
        });
    }

    /** One swelling, `q` through its life (0..1): out of there that way, full, and then thin, and off. */
    static void swell(Pixels px, Vec3d p, Vec3d out, double size, double q, long own, Vec3d drag, int c) {
        double full = Math.sin(Math.PI * 0.5 * clamp(q / 0.58)), thin = clamp((q - 0.58) / 0.42), r = size * (0.25 + 0.75 * full) * (1 + 0.35 * thin);
        if (r < px.g * 0.7) return;
        Vec3d o = p.add(out.multiply(r * 0.55 + 1.1 * size * thin)).add(drag.multiply(size * (0.8 * full + 3.2 * thin)));
        int hot = hot(c), light = light(c), body = BODY[c];
        shell(px, o, r, d -> {
            double face = d.dotProduct(out), torn = 0.5 + 0.5 * Math.sin(d.x * 4 + own % 7 + 1.5 * Math.sin(d.y * 3.3 + own % 5)) * Math.sin(d.z * 4.4 + d.y * 2);
            return thin > 0 && torn < thin * 1.15 ? -1 : thin > 0.05 && face > 0.4 ? 0xFFFFFF : face > 0.75 ? hot : face > 0.15 ? light : body;
        });
    }

    /** A shred of it, let go: a drop drawn out behind the way it's going. */
    static void shred(Pixels px, Vec3d p, long seed, double turn, double size, int c) {
        double a = turn * 0.6 + 6 * hash(seed), b = 0.9 * Math.sin(turn * 0.5 + 6 * hash(seed + 1));
        Vec3d go = new Vec3d(Math.cos(a) * Math.cos(b), Math.sin(b), Math.sin(a) * Math.cos(b));
        for (double u = 0; u < 1; u += px.g * 0.8 / (size * 2.6)) ball(px, p.subtract(go.multiply(u * size * 2.6)).add(0, size * 0.7 * u * u, 0), size * 0.62 * Math.pow(1 - u, 1.3), u < 0.25 ? hot(c) : u < 0.6 ? light(c) : BODY[c]);
    }

    // ---- Kotodama: a voice. It starts in the chest and goes out through all of them, down the arms and the legs, and the skin
    // stands up in ridges where it's passing: a word loud, a word low, a breath, and on.

    /** How loud it is just there and then (`s` from the chest): in words, with a breath now and again between them. */
    static double loud(double s, double t) {
        double w = t * 1.9 - s * 0.9, in = frac(w), own = hash((long) Math.floor(w) * 31);
        return own < 0.16 ? 0.12 : Math.pow(Math.sin(Math.PI * Math.min(1, in * 1.1)), 0.6) * (0.45 + 0.55 * own);
    }

    static void sound(Pixels px, Lit l, List<Hitbox.Box> body, Vec3d at, Vec3d heart, int c, double t, double tall, double big) {
        l.kind = Spirit.KOTODAMA;
        double g = px.g, felt = Aura.felt(l, Spirit.KOTODAMA), since = (net.pglol.kata.client.Clock.now() - l.noteAt) / 1e9;
        int hot = hot(c), light = light(c), full = BODY[c];
        for (int n = 0; n < body.size(); n++) {
            Hitbox.Box o = body.get(n);
            if (o.part() == Fighting.Part.HEAD) continue;
            double arm = arm(l, o), held = l.limb == null ? 0 : l.hit * (1 - arm);
            Vec3d drag = drag(l, arm);
            for (double y = -o.hy(); y <= o.hy(); y += g * 0.95) {
                Vec3d mid = o.c().add(o.ay().multiply(y)).subtract(at);
                double s = mid.distanceTo(heart) / big, wave = 0.68 * Math.sin(s * 14 - t * 13) + 0.32 * Math.sin(s * 27 - t * 22 + n);
                // (and each blow's a shout: one great ridge of it, right down them)
                double shout = Math.exp(-Math.pow((s - since * 5.5) * 6, 2));
                double high = ((0.09 + 0.27 * loud(s, t) + 0.1 * l.swell + 0.16 * felt + 0.16 * arm) * Math.max(0, wave) * (1 - 0.6 * held) + 0.2 * shout) * (0.7 + 0.3 * tall) * big;
                if (high < g * 0.7) continue;
                int round = Math.max(10, (int) ((o.hx() + o.hz() + high * 2) * 4 / g));
                for (int k = 0; k < round; k++) {
                    double a = Math.PI * 2 * k / round, own = high * (0.8 + 0.2 * Math.sin(a * 3 + t * 9 + y * 6));
                    double ca = Math.cos(a), sa = Math.sin(a), ex = Math.signum(ca) * Math.pow(Math.abs(ca), 0.6), ez = Math.signum(sa) * Math.pow(Math.abs(sa), 0.6);
                    for (double x = own; x > Math.max(0, own - g * 4); x -= g * 0.9)
                        put(px, mid.add(o.ax().multiply(ex * (o.hx() + x))).add(o.az().multiply(ez * (o.hz() + x))).add(drag.multiply(x * 1.4)), x > own - g ? shout > 0.4 ? 0xFFFFFF : wave > 0.75 ? hot : light : x > own - g * 2.2 ? light : full);
                }
            }
        }
    }

    /** A sound sent that way from there: ridge after ridge of the air, wider the further out, shaking (`gone`: how much of it's died away). */
    static void pulse(Pixels px, long own, Vec3d o, Vec3d n, double size, double gone, int front, int back) {
        double g = px.g;
        if (size < g * 4 || gone >= 1) return;
        Vec3d a = AuraKin.turned(n, 0), b = n.crossProduct(a);
        for (int k = 0; k < 4; k++) {
            double r = size * (0.16 + 0.13 * k), deep = size * 0.05 * (1 - gone);
            int round = Math.max(8, (int) (Math.PI * 2 * r / g / 0.85));
            for (int i = 0; i < round; i++) {
                double w = Math.PI * 2 * i / round, shake = Math.sin(w * (5 + k) + own % 7 + k) * Math.sin(w * 3 - own % 5);
                if (hash(own + k * 31L + (long) (w * 5) * 7L) < gone * 1.1) continue;
                double rr = r * (1 + 0.1 * shake);
                Vec3d p = o.add(a.multiply(Math.cos(w) * rr)).add(b.multiply(Math.sin(w) * rr)).subtract(n.multiply(size * 0.12 * k));
                for (double x = 0; x <= deep; x += g * 0.9) put(px, p.subtract(n.multiply(x)), x < g ? k < 2 ? front : mix(front, back, 0.4f) : back);
            }
        }
    }

    // ---- Murmur: a swarm of it, with one mind. Next to nothing each, and there's no end of them: they pour over the skin like
    // sand over a drum, heap up in a wave that goes round them, and all go at once where they go.

    /** Everything for yards falling in on one place, `q` through it (0..1). */
    static void inrush(Pixels px, Vec3d h, double far, double q, double t, long id, int c) {
        for (int k = 0; k < 150; k++) {
            double up = 1 - 1.5 * (k + 0.5) / 150, w = Math.sqrt(Math.max(0.02, 1 - up * up)), a = k * 2.399963 + hash(id + k), late = 0.35 * hash(id + k * 3L), s = clamp((q - late) / 0.65), r1 = far * (0.6 + 0.4 * hash(id + k * 5L));
            if (s <= 0 || s >= 1) continue;
            Vec3d d = new Vec3d(Math.cos(a) * w, up, Math.sin(a) * w), side = new Vec3d(-d.z, 0.3, d.x);
            for (double u = 0; u < 1; u += 0.03) {
                double e = s - u * (0.12 + 0.3 * s);
                if (e < 0) break;
                double r = r1 * (1 - Math.pow(e, 2.4)), bend = 1.5 * e * e;
                Vec3d p = h.add(d.multiply(Math.cos(bend)).add(side.multiply(Math.sin(bend))).multiply(r));
                ball(px, p, 0.06 * e * (1 - u), r < 0.5 ? 0xFFFFFF : e > 0.6 ? hot(c) : e > 0.3 ? light(c) : BODY[c]);
            }
        }
    }

    /** Where one of them is on the body, `k` of them, just now; and which way it's headed. */
    static Vec3d[] crawl(Lit l, List<Hitbox.Box> body, Vec3d at, long own, double t, double big) {
        int parts = 0;
        for (Hitbox.Box o : body) if (o.part() != Fighting.Part.HEAD) parts++;
        if (parts == 0) return new Vec3d[] {new Vec3d(0, 1, 0), new Vec3d(0, 1, 0)};
        // (more of them on the body than on any one limb)
        double pick = hash(own) * (parts + 1.6);
        int which = pick < 2.6 ? 0 : (int) (pick - 1.6), i = 0;
        Hitbox.Box o = null;
        for (Hitbox.Box q : body) if (q.part() != Fighting.Part.HEAD && i++ == which) o = q;
        double run = t * (0.22 + 0.16 * hash(own + 1)) + hash(own + 2), y = 1 - 2 * Math.abs(2 * frac(run * 0.5) - 1), a = Math.PI * 2 * hash(own + 3) + 1.4 * Math.sin(t * 0.7 + y * 2) + t * 0.5;
        Vec3d on = Aura.off(o, a, y, 0), out = on.subtract(o.c());
        out = out.subtract(o.ay().multiply(out.dotProduct(o.ay()))).normalize();
        double heap = Math.pow(0.5 + 0.5 * Math.sin((on.y - at.y) * 5.5 - t * 3.2 + 1.3 * Math.sin(a + t * 0.8)), 2.2), arm = arm(l, o), off = (0.015 + (0.2 * heap + 0.14 * l.swell + 0.18 * arm) * hash(own + 4)) * big;
        return new Vec3d[] {on.subtract(at).add(out.multiply(off)).add(drag(l, arm).multiply(off * 1.6)), o.ay().multiply(frac(run * 0.5) < 0.5 ? 1 : -1).add(o.ay().crossProduct(out).multiply(0.6)), new Vec3d(heap, arm, 0)};
    }

    /** One of them: a grain, and the streak it makes. */
    static void grain(Pixels px, Vec3d p, Vec3d go, int size, int rgb) {
        double f = go.length();
        Vec3d d = f < 1e-6 ? new Vec3d(0, 1, 0) : go.multiply(px.g * 0.95 / f);
        for (int i = 0; i <= size; i++) put(px, p.subtract(d.multiply(i)), rgb);
    }

    // ---- Oni: strength. Thick cords of it stand out over their back and arms, dragged tight round each other, white where it's
    // near to tearing; it hangs off their fists like something far too heavy, and that's what lands.

    static void strain(Pixels px, Lit l, List<Hitbox.Box> body, Vec3d at, Vec3d heart, int c, double t, double tall, double big) {
        l.kind = Spirit.ONI;
        for (Hitbox.Box o : body) if (o.part() == Fighting.Part.TORSO) {
            Vec3d f = new Vec3d(o.az().x, 0, o.az().z);
            if (f.lengthSquared() > 1e-6) l.face = f.normalize();
            break;
        }
        double g = px.g, charge = l.fight.charge, felt = Aura.felt(l, Spirit.ONI), pull = clamp(0.5 + 0.5 * Math.sin(t * 1.7) + charge + felt + 0.4 * l.push);
        int hot = hot(c), light = light(c), full = BODY[c], dark = mix(BODY[c], 0x0B0710, 0.55f);
        for (int n = 0; n < body.size(); n++) {
            Hitbox.Box o = body.get(n);
            if (o.part() == Fighting.Part.HEAD) continue;
            boolean trunk = o.hx() > 0.17, leg = o.part() == Fighting.Part.LEG || !trunk && o.c().y - at.y < 0.6 * big;
            double arm = arm(l, o), held = l.limb == null ? 0 : l.hit * (1 - arm), thick = (trunk ? 0.085 : leg ? 0.05 : 0.07) * (1 + 0.25 * pull + 0.7 * arm - 0.35 * held + 0.3 * l.swell) * (0.75 + 0.25 * tall) * big;
            Vec3d drag = drag(l, arm);
            int cords = trunk ? 5 : 3;
            for (int k = 0; k < cords; k++) for (double y = -1; y <= 1; y += g * 0.9 / o.hy()) {
                double a = Math.PI * 2 * k / cords + y * (trunk ? 1.1 : 1.7) + n + 0.12 * Math.sin(t * 1.7 + k), knot = 0.6 + 0.4 * Math.sin(y * 4.5 - t * 2.1 + k * 1.9 + n), r = thick * (0.5 + 0.5 * knot) * (trunk ? 1 : 0.75 + 0.25 * Math.cos(y * 1.5));
                Vec3d on = Aura.off(o, a, y, r * 0.35), out = on.subtract(o.c());
                out = out.subtract(o.ay().multiply(out.dotProduct(o.ay()))).normalize();
                Vec3d q = on.subtract(at).add(drag.multiply(r * 0.8));
                if (trunk && l.face != null) q = q.subtract(l.face.multiply(Math.max(0, -out.dotProduct(l.face)) * thick * 0.6 * (0.6 + 0.4 * y))); // (most of it over the back)
                ball(px, q, r, knot > 0.72 ? full : dark);
                if (knot > 0.8) put(px, q.add(out.multiply(r + g * 0.5)), light);
                // (between them, how near it is to going)
                Vec3d gap = Aura.off(o, a + Math.PI / cords, y, g * 0.7).subtract(at);
                if (hash((long) (y * 9 + 40) * 31 + k * 7 + n + (long) (t * 7) * 113L) < 0.25 + 0.65 * Math.max(pull, arm)) put(px, gap, pull > 0.75 || arm > 0.4 ? 0xFFFFFF : hot);
            }
        }
        // Off the shoulders and the back it can't be held down: thick, short, hauled in again.
        Vec3d f = l.face, side = f.crossProduct(new Vec3d(0, 1, 0)).normalize(), lean = drag(l, 0);
        for (int k = 0; k < 9; k++) {
            double life = t * (0.8 + 0.4 * hash(k * 31L)) + hash(k * 7L), q = frac(life), up = Math.sin(Math.PI * Math.pow(q, 0.7)), w = (k - 4) / 4.0, long_ = (0.26 + 0.24 * hash(k + (long) life * 13L) + 0.25 * charge + 0.3 * felt + 0.2 * l.push) * up * (0.75 + 0.25 * tall) * big;
            Vec3d from = heart.add(side.multiply(0.3 * w * big)).subtract(f.multiply((0.17 - 0.04 * Math.abs(w)) * big)).add(0, (0.12 - 0.16 * hash(k * 3L)) * big, 0), way = f.multiply(-0.8).add(side.multiply(0.7 * w)).add(0, 0.75, 0).add(lean).normalize();
            for (double x = 0; x < long_; x += g * 0.8) {
                double u = x / long_;
                ball(px, from.add(way.multiply(x)).add(0, 0.25 * u * x, 0), 0.085 * (1 - 0.75 * u) * big, u < 0.25 ? light : u < 0.65 ? full : dark);
            }
        }
        fists(px, l, body, at, c, t, tall, big, pull);
    }

    /** The weight on the end of each arm, and on whichever limb's hitting. */
    private static void fists(Pixels px, Lit l, List<Hitbox.Box> body, Vec3d at, int c, double t, double tall, double big, double pull) {
        for (int n = 0; n < body.size(); n++) {
            Hitbox.Box o = body.get(n);
            boolean model = l == Aura.MODEL && (n == 1 || n == 2);
            if (o.part() != Fighting.Part.ARM && !model) continue;
            Vec3d way = o.ay().multiply(o.c().add(o.ay().multiply(o.hy())).distanceTo(at.add(0, 1.4 * big, 0)) > o.c().subtract(o.ay().multiply(o.hy())).distanceTo(at.add(0, 1.4 * big, 0)) ? 1 : -1), end = o.c().add(way.multiply(o.hy())).subtract(at);
            // (an arm can be two of these: only the end of the last of it)
            boolean last = true;
            for (Hitbox.Box q : body) if (q != o && q.part() == Fighting.Part.ARM && q.c().subtract(at).distanceTo(end) < q.hy() * 1.3 && q.c().distanceTo(at.add(0, 1.4 * big, 0)) > o.c().distanceTo(at.add(0, 1.4 * big, 0))) last = false;
            if (last) mass(px, end.add(way.multiply(0.03 * big)), way, (0.36 + 0.06 * pull + 0.1 * l.fight.charge) * (1 - 0.4 * (l.limb == null ? 0 : l.hit * (1 - arm(l, o)))) * (0.75 + 0.25 * tall) * big, pull, t, c, false);
        }
        if (l.limb != null && l.hit > 0.04) mass(px, l.limb[2].subtract(at).add(l.fight.way.multiply(0.12 * l.hit * big)), l.fight.way, (0.35 + 0.5 * l.hit) * big, 1, t, c, l.hit > 0.4);
    }

    /** A lump of it, `size` across, going `way`: cords wound tight, squashed flat in front as it lands. */
    static void mass(Pixels px, Vec3d o, Vec3d way, double size, double pull, double t, int c, boolean lit) {
        double r0 = size / 2, g = px.g;
        if (r0 < g) return;
        Vec3d a = AuraKin.turned(way, 0), b = way.crossProduct(a);
        int hot = hot(c), light = light(c), full = BODY[c], dark = mix(BODY[c], 0x0B0710, 0.55f);
        int n = (int) (Math.PI * 4 * r0 * r0 / (g * g) * 1.35) + 8;
        for (int k = 0; k < n; k++) {
            double up = 1 - 2 * (k + 0.5) / n, w = Math.sqrt(1 - up * up), q = k * 2.399963, one = Math.sin(q + up * 3 + 0.4 + 0.2 * Math.sin(t * 2)), two = Math.sin(q - up * 3.6 + 2.2), top = Math.max(Math.abs(one) - 0.05, Math.abs(two) - 0.12), cord = Math.pow(Math.max(0, (top - 0.5) / 0.45), 0.6);
            double r = r0 * (0.72 + 0.32 * Math.min(1, cord));
            Vec3d p = o.add(way.multiply(up * r * (up > 0 ? 0.72 : 1.1))).add(a.multiply(Math.cos(q) * w * r)).add(b.multiply(Math.sin(q) * w * r));
            put(px, p, cord < 0.3 + 0.25 * pull ? lit ? 0xFFFFFF : hot : cord < 0.68 ? light : cord < 0.92 ? full : dark);
        }
    }

    /** Driven out from there, hard, and hauled back (`q` 0..1): a wedge of the same cords, thick as they are at the root, and wrung to an end. */
    static void ram(Pixels px, Vec3d from, Vec3d way, double far, double size, double q, double t, int c) {
        double go = q < 0.3 ? 1 - Math.pow(1 - q / 0.3, 3) : 1 - Math.pow((q - 0.3) / 0.7, 2), x1 = far * go, g = px.g;
        if (x1 < g * 2) return;
        Vec3d a = AuraKin.turned(way, 0), b = way.crossProduct(a);
        int hot = hot(c), light = light(c), full = BODY[c], dark = mix(BODY[c], 0x0B0710, 0.55f);
        for (int k = 0; k < 4; k++) for (double x = 0; x < x1; x += g * 0.8) {
            double u = x / x1, w = Math.PI * 0.5 * k + 3.4 * u + 0.4 * Math.sin(t * 3), r = size * 0.3 * Math.pow(1 - u, 0.75);
            Vec3d p = from.add(way.multiply(x)).add(a.multiply(Math.cos(w) * r * 0.8)).add(b.multiply(Math.sin(w) * r * 0.8)).add(0, 0.12 * u * u * far, 0);
            ball(px, p, r * 0.62, (k & 1) == 0 ? u < 0.55 ? full : light : dark);
            if (hash(k * 31L + (long) (x * 9) + (long) (t * 12) * 7L) < 0.4) put(px, from.add(way.multiply(x)).add(a.multiply(Math.cos(w + 0.785) * r * 1.15)).add(b.multiply(Math.sin(w + 0.785) * r * 1.15)).add(0, 0.12 * u * u * far, 0), q < 0.4 ? 0xFFFFFF : hot);
        }
    }
}
