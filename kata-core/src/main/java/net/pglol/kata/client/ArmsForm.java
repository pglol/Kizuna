package net.pglol.kata.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Fighting;
import net.pglol.kata.Fighting.Move;
import net.pglol.kata.KataCore;
import net.pglol.kata.WeaponMoves;
import net.pglol.kata.api.Arms;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A body fighting with a weapon: the stance it's stood in, its block, and every move thrown with it, all out of the weapon's own file
 * (see WeaponMoves). The poses are FinishForm's words, and three more: g where the right hand has the grip (the chest's own frame: x to the
 * body's left, y down, z behind, pixels), d which way the weapon points from there, o how far along it the left hand is. The hands are solved
 * onto the grip, and the weapon lies along d, so the two never come apart. One shape runs into the next from wherever the body has got to.
 */
final class ArmsForm {
    private ArmsForm() {}

    private static final int F = 0, U = 1, T = 3, Y = 5, C = 6, H = 9, A = 11, L = 15, R = 19, K = 23, G = FinishForm.G, D = FinishForm.D, O = FinishForm.O, G_ON = FinishForm.G_ON, O_ON = FinishForm.O_ON;

    // ---- the shapes, out of the files

    private static final class Forms {
        final Map<String, FinishForm.At[]> keys = new HashMap<>();
        float[] stand, guard;
        boolean grips;
    }

    private static final Map<String, Forms> FORMS = new HashMap<>();

    private static Forms forms(WeaponMoves.Set set) {
        return FORMS.computeIfAbsent(set.id(), id -> {
            JsonObject poses = set.json().getAsJsonObject("poses");
            Forms f = new Forms();
            f.stand = FinishForm.at(0, "", poses.get("stand").getAsString()).v();
            f.guard = poses.has("guard") ? FinishForm.at(0, "", poses.get("guard").getAsString()).v() : f.stand;
            f.grips = f.stand[G_ON] > 0;
            for (JsonElement e : set.json().getAsJsonArray("moves")) {
                JsonObject m = e.getAsJsonObject();
                f.keys.put(id + ":" + m.get("id").getAsString(), keys(set, m.get("keys").getAsString()));
            }
            return f;
        });
    }

    /** "0.1 pose word word | 0.3 other": the set's own poses, or any a finisher has. */
    static FinishForm.At[] keys(WeaponMoves.Set set, String is) {
        JsonObject poses = set.json().getAsJsonObject("poses");
        List<FinishForm.At> l = new ArrayList<>();
        for (String k : is.split("\\|")) {
            String[] w = k.trim().split("\\s+");
            String[] but = java.util.Arrays.copyOfRange(w, 2, w.length);
            if (!poses.has(w[1])) l.add(FinishForm.at(Double.parseDouble(w[0]), w[1], but));
            else {
                String[] all = new String[but.length + 1];
                all[0] = poses.get(w[1]).getAsString();
                System.arraycopy(but, 0, all, 1, but.length);
                l.add(FinishForm.at(Double.parseDouble(w[0]), "", all));
            }
        }
        return l.toArray(new FinishForm.At[0]);
    }

    // ---- the bodies

    private static final class Body {
        /** How far it's being kept off the body: the grip, and which way it points. */
        final float[] push = new float[6];
        /** As it's held this frame; and turned out of its line past somebody who's dodged it (degrees, which way). */
        float[] used;
        float leftNow, tilt;
        int end = 1;
        long endAt;
        Vector3f tiltWay;
        boolean tilting;
        long tiltAt;
        float[] shown, from;
        /** What it was in the middle of: it's still turning as the next takes it over. */
        Move was;
        float wasS;
        Object doing;
        long since, last, seen, ended;
        float w, walk, over, s, wind, aim;
        /** Which hand has it: 0 the right, 1 the left (stood the other way round, all of it is turned over). */
        float left;
        /** This frame's strike, as Fight has it. */
        Move move;
        WeaponMoves.Set set;
        Vector3f dir;
    }

    private static final Map<Integer, Body> BODIES = new HashMap<>();

    static void forget() {
        BODIES.clear();
    }

    private static int key(LivingEntity e) {
        return preview(e) ? ~e.getId() : e.getId();
    }

    private static boolean preview(LivingEntity e) {
        return Fight.previewing && e == net.minecraft.client.MinecraftClient.getInstance().player;
    }

    /** What they're fighting with, if it's a weapon with moves of its own and it's in their hand to use. */
    static WeaponMoves.Set set(LivingEntity e) {
        if (preview(e)) return WeaponMoves.of(Fight.previewMove);
        return Worn.handsFree(e) ? WeaponMoves.of(Worn.inHand(e)) : null;
    }

    /** Stood, or moving, as the weapon has them: nothing of the bare hands' stance shows. */
    static boolean on(LivingEntity e) {
        Body b = BODIES.get(key(e));
        return set(e) != null || b != null && b.w > 0.5f && b.set != null && !preview(e);
    }

    /** It's only being held: nothing's being thrown with it. */
    static boolean carried(LivingEntity e) {
        Body b = BODIES.get(key(e));
        return b == null || b.w < 0.01f || "stand".equals(b.doing);
    }

    /** How far the body's turned, stood ready with it. */
    static float turn(LivingEntity e) {
        WeaponMoves.Set s = set(e);
        if (s == null) return 0;
        Body b = BODIES.get(key(e));
        return forms(s).stand[Y] * (1 - 2 * ease(b == null ? 0 : b.left));
    }

    /** How much it's in the left hand. */
    static float left(LivingEntity e) {
        Body b = BODIES.get(key(e));
        if (b == null) return 0;
        float l = ease(b.left), p = b.used == null || b.w < 0.5f ? 0 : b.used[FinishForm.P];
        return l + p - 2 * l * p;
    }

    /** They're stood the other way round (a clash and a finisher are drawn one way only). */
    private static boolean other(LivingEntity e) {
        if (preview(e)) return !Fighting.rightSide(Fight.previewStance);
        return e instanceof net.minecraft.entity.player.PlayerEntity p && !Duels.on(p.getId()) && Fight.leftStance(p);
    }

    /** One of its shapes turned over: the same thing from the other side, in the other hand. */
    private static float[] over(float[] v, float left) {
        if (left <= 0) return v;
        float[] m = FinishForm.mirror(v);
        m[G] = -v[G];
        m[D] = -v[D];
        if (left >= 1) return m;
        float[] o = v.clone();
        for (int i = 0; i < o.length; i++) o[i] = MathHelper.lerp(left, v[i], m[i]);
        o[G + 2] -= 2.5f * 4 * left * (1 - left); // (passed across in front of them)
        return o;
    }

    /** This frame they're throwing this, so far into it (wind: only winding it up); aim: how far down it's going (degrees). */
    static void strike(LivingEntity e, Move m, float s, float wind, float aim) {
        Body b = BODIES.computeIfAbsent(key(e), k -> new Body());
        b.move = m;
        b.s = s;
        b.wind = wind;
        b.aim = aim;
    }

    /** Which way it points (the chest's frame) while it's held to fight, or null; and how much it's held so. */
    static Vector3f dir(LivingEntity e) {
        Body b = BODIES.get(key(e));
        return b == null || b.dir == null || b.w < 0.004f ? null : b.dir;
    }

    static float held(LivingEntity e) {
        Body b = BODIES.get(key(e));
        return b == null ? 0 : b.w;
    }

    /** The end of it, in the model, as the body's drawn now (null: nothing long in the hand). */
    static Vector3f tip(LivingEntity e, Pose out, Vector3f hand) {
        Vector3f d = dir(e);
        if (d == null) return null;
        Body b = BODIES.get(key(e));
        float far = b.set.json().has("tip") ? b.set.json().get("tip").getAsFloat() : 14;
        return Animator.armFrame(out).transformDirection(new Vector3f(d)).mul(far * end(b)).add(hand);
    }

    /** Which end of it the light runs off: the one that lands, or the one it's been running off as one blow goes into the next. */
    private static int end(Body b) {
        long now = Clock.now();
        if (now - b.endAt > 120_000_000L) b.end = b.doing instanceof Move m && other(b.set, m) ? -1 : 1;
        b.endAt = now;
        return b.end;
    }

    /** It's the other end of this that lands it. */
    private static boolean other(WeaponMoves.Set set, Move m) {
        FinishForm.At[] k = forms(set).keys.get(m.id());
        return k != null && set.json().has("both_ends") && FinishForm.value(k, m.contact())[D + 2] > 0.3f;
    }

    private static float ease(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** Over the body as it's got to so far. fighting: squared up; guard: blocking; walk: on its feet and going somewhere. */
    static void apply(LivingEntity e, float td, Pose out, boolean fighting, boolean guard, boolean walk) {
        int id = key(e);
        Body b = BODIES.get(id);
        WeaponMoves.Set set = set(e);
        if (b == null) {
            if (set == null || !fighting) return;
            if (BODIES.size() > 256) BODIES.clear();
            BODIES.put(id, b = new Body());
        }
        boolean still = Fight.previewFixed >= 0;
        long now = Clock.now();
        float dt = b.last == 0 ? 0 : MathHelper.clamp((now - b.last) / 1e9f, 0, 0.1f);
        boolean fresh = b.last == 0 || (now - b.last) / 1e9f > 0.25f || still;
        b.last = now;
        Move m = b.move != null && WeaponMoves.of(b.move) == set ? b.move : null;
        b.move = null;
        if (set != null) {
            if (b.set != set) b.shown = null;
            b.set = set;
        } else set = b.set;
        if (set == null) return;
        boolean slow = b.ended != 0 && (now - b.ended) / 1e9f < 0.9f; // (a finisher just done: up out of it, no hurry)
        boolean want = set(e) != null && (fighting || m != null);
        b.w += ((want ? 1 : 0) - b.w) * (fresh ? 1 : 1 - (float) Math.exp(-dt * (m != null ? 40 : slow ? 5 : want ? 13 : 8)));
        if (b.w < 0.004f) {
            b.w = 0;
            b.shown = null;
            b.dir = null;
            return;
        }
        Forms f = forms(set);
        // Where it should be now.
        float[] to;
        Object doing;
        float take;
        float t = (e.age + td) / 20f;
        if (m != null) {
            float s = b.wind > 0 ? 0.6f * m.contact() * ease(b.wind) : b.s;
            to = FinishForm.value(f.keys.get(m.id()), s, m.contact()).clone();
            // Met by a guard: it stops there, and comes back off it the way it went.
            float past = s - m.contact();
            if (past > 0 && Contact.stopK(e.getId(), 1, Contact.guardNear(e, false)) < 0.99f) to = FinishForm.value(f.keys.get(m.id()), m.contact() * (1 - 0.34f * ease(past / 0.22f)), m.contact()).clone();
            to[C] += b.aim * 0.7f * ease(s / m.contact()) * (1 - ease((s - m.contact() - 0.12f) / 0.2f));
            doing = m;
            take = b.wind > 0 || m.heavy() ? 0.14f : 0.085f;
            if (b.doing == m && s < b.over - 0.05f) b.doing = null; // (the same one again)
            b.over = s;
        } else {
            to = (guard ? f.guard : f.stand).clone();
            doing = guard ? "guard" : "stand";
            take = guard ? 0.09f : slow ? 0.55f : 0.2f;
            if (!guard) { // alive: a breath in it, the weight going from one foot to the other
                float br = MathHelper.sin(t * 2.1f), way = MathHelper.sin(t * 1.15f);
                to[C] += 1.3f * br;
                to[C + 2] += 1.2f * way;
                to[G + 1] += 0.25f * br;
                to[R] += 1.5f * way;
                to[K] += 1.5f * way;
                to[D] += 0.03f * way;
            }
        }
        if (b.shown == null) {
            b.shown = to.clone();
            b.doing = doing;
        }
        if (doing != b.doing) {
            b.was = b.doing instanceof Move p && (b.from == null || (b.last - b.since) / 1e9f > 0.1f) && f.keys.containsKey(p.id()) ? p : null;
            b.wasS = b.over;
            b.from = b.shown.clone();
            b.since = now;
            b.doing = doing;
        }
        float a = b.from == null || still ? 1 : ease((now - b.since) / 1e9f / take);
        if (a < 1 && b.was != null) b.from = FinishForm.value(f.keys.get(b.was.id()), b.wasS + (now - b.since) / 1e9f, b.was.contact()).clone();
        if (a < 1) b.from[Y] += 360 * Math.round((to[Y] - b.from[Y]) / 360); // (a whole turn round is no turn at all)
        for (int i = 0; i < to.length; i++) b.shown[i] = a >= 1 ? to[i] : MathHelper.lerp(a, b.from[i], to[i]);
        if (a < 1 && b.from[G_ON] > 0.5f && to[G_ON] > 0.5f) { // (which way it points: turned there, not cut across)
            Vector3f d0 = new Vector3f(b.from[D], b.from[D + 1], b.from[D + 2]).normalize(), d1 = new Vector3f(to[D], to[D + 1], to[D + 2]).normalize();
            if (d0.isFinite() && d1.isFinite()) {
                new org.joml.Quaternionf().slerp(new org.joml.Quaternionf().rotationTo(d0, d1), a).transform(d0);
                b.shown[D] = d0.x;
                b.shown[D + 1] = d0.y;
                b.shown[D + 2] = d0.z;
            }
        }
        // Changing stance passes it across to the other hand; mid-blow it stays where it is.
        boolean turned = want && other(e);
        if (fresh || still) b.left = turned ? 1 : 0;
        else if (m == null || b.wind > 0) b.left = MathHelper.clamp(b.left + (turned ? dt : -dt) / 0.24f, 0, 1);
        float left = ease(b.left);
        float[] v = b.shown.clone(), line = v.clone();
        clear(set, v);
        for (int i = 0; i < 6; i++) { // (kept off the body one side of it, then the other: brought across, not jumped there)
            b.push[i] += (v[G + i] - line[G + i] - b.push[i]) * (fresh || still ? 1 : 1 - (float) Math.exp(-dt * 38));
            v[G + i] = line[G + i] + b.push[i];
        }
        v = over(v, left);
        // On the move with nothing being thrown: the legs are the walk's, and the hips go with them.
        b.walk += ((walk && m == null ? 1 : 0) - b.walk) * (fresh ? 1 : 1 - (float) Math.exp(-dt * 14));
        b.used = v;
        b.leftNow = left;
        put(out, v, left, b.w, b.walk, e.isOnGround() || m != null && m.from() != net.pglol.kata.Fighting.From.AIR);
        b.dir = v[G_ON] > 0.5f ? new Vector3f(v[D], v[D + 1], v[D + 2]).normalize() : null;
        if (b.dir != null && !b.dir.isFinite()) b.dir = new Vector3f(0, -1, 0);
        if (!still) Fluid.own(id);
        b.seen = now;
    }

    private static final int[] WHOLE = {Ragdoll.HEAD, Ragdoll.NECK, Ragdoll.PELVIS, Ragdoll.RK, Ragdoll.LK, Ragdoll.RF, Ragdoll.LF};

    /** In a fight: somebody's got out of the way of this. */
    static void past(LivingEntity e, float td, Pose out) {
        Body b = BODIES.get(key(e));
        if (b == null || Duels.on(e.getId())) return;
        int who = b.doing instanceof Move ? Contact.evaded(e.getId()) : -1;
        Vec3d[] them = null;
        if (who >= 0) {
            them = new Vec3d[WHOLE.length];
            for (int i = 0; i < WHOLE.length; i++) if ((them[i] = Contact.joint(who, WHOLE[i])) == null) {
                them = null;
                break;
            }
        }
        past(e, td, out, them);
    }

    /**
     * Dodged: as long as some of these are, a blade swung at where somebody was still goes through where they are. It's tilted past them, the
     * nearest way round (over the top, or to one side), no more than it has to be, and comes back to its own line after.
     */
    static void past(LivingEntity e, float td, Pose out, Vec3d[] them) {
        Body b = BODIES.get(key(e));
        if (b == null || b.used == null || b.used[G_ON] < 0.5f || b.set == null || them == null && Math.abs(b.tilt) < 0.01f) return;
        long now = Clock.now();
        float dt = MathHelper.clamp((now - b.tiltAt) / 1e9f, 0, 0.1f);
        b.tiltAt = now;
        float[] v = b.used;
        Vector3f g = new Vector3f(v[G], v[G + 1], v[G + 2]), d = new Vector3f(v[D], v[D + 1], v[D + 2]).normalize();
        if (!d.isFinite()) return;
        float want = 0;
        if (them != null) {
            float tip = b.set.json().has("tip") ? b.set.json().get("tip").getAsFloat() : 14;
            var in = Animator.armFrame(out).invert();
            float yaw = MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw);
            Vec3d is = e.getLerpedPos(td);
            Vector3f[] p = new Vector3f[them.length + 2];
            for (int i = 0; i < them.length; i++) p[i] = in.transformPosition(Animator.toModel(them[i], is, yaw));
            p[them.length] = new Vector3f(p[1]).lerp(p[2], 0.33f); // (the body between neck and hips)
            p[them.length + 1] = new Vector3f(p[1]).lerp(p[2], 0.67f);
            if (!b.tilting) { // which way round: whichever's the least of a turn, and it keeps to that
                float least = 999;
                for (Vector3f way : new Vector3f[] {new Vector3f(0, -1, 0), new Vector3f(1, -0.3f, 0), new Vector3f(-1, -0.3f, 0)}) {
                    float a = round(g, d, way, tip, p) * (way.x == 0 ? 0.85f : 1);
                    if (a < least) {
                        least = a;
                        b.tiltWay = way;
                    }
                }
                b.tilting = least > 0;
            }
            want = b.tilting ? round(g, d, b.tiltWay, tip, p) : 0;
        }
        b.tilt += (want - b.tilt) * (1 - (float) Math.exp(-dt * (want > b.tilt ? 45 : 9)));
        if (them == null && b.tilt < 1) b.tilting = false;
        if (b.tilt < 0.3f || b.tiltWay == null) return;
        Vector3f to = tilted(d, b.tiltWay, b.tilt);
        float[] o = v.clone();
        o[D] = to.x;
        o[D + 1] = to.y;
        o[D + 2] = to.z;
        FinishForm.grip(out, o, b.w, b.leftNow);
        b.dir = to;
    }

    private static Vector3f tilted(Vector3f d, Vector3f way, float a) {
        Vector3f axis = new Vector3f(d).cross(way);
        return axis.lengthSquared() < 1e-5f ? new Vector3f(d) : new Vector3f(d).rotateAxis((float) Math.toRadians(a), axis.normalize().x, axis.y, axis.z);
    }

    /** How far it has to turn that way (degrees) to be clear of all of them. */
    private static float round(Vector3f g, Vector3f d, Vector3f way, float tip, Vector3f[] p) {
        float best = 0, most = -99;
        for (float a = 0; a <= 100; a += 4) {
            Vector3f q = tilted(d, way, a);
            float near = 99;
            for (int i = 0; i < p.length; i++) {
                Vector3f o = new Vector3f(p[i]).sub(g);
                float t = MathHelper.clamp(o.dot(q), 0, tip), big = i == 0 ? 7 : i >= 3 && i < p.length - 2 ? 4.2f : 6.4f;
                near = Math.min(near, o.sub(q.x * t, q.y * t, q.z * t).length() - big);
            }
            if (near >= 0) return a;
            if (near > most) {
                most = near;
                best = a;
            }
        }
        return best;
    }

    /**
     * Never through whoever's holding it: where the line of it would go through the body or the head, it's brought round the near side of
     * them (some of that the hands moving over, some of it the weapon turning in them).
     */
    private static void clear(WeaponMoves.Set set, float[] v) {
        if (v[G_ON] < 0.5f) return;
        float fore = set.json().has("tip") ? set.json().get("tip").getAsFloat() : 14, aft = set.json().has("both_ends") ? fore : 4;
        Vector3f g = new Vector3f(v[G], v[G + 1], v[G + 2]), d = new Vector3f(v[D], v[D + 1], v[D + 2]);
        if (d.lengthSquared() < 1e-6f || !d.isFinite()) return;
        d.normalize();
        for (int i = 0; i < 4; i++) {
            // The body: wide one way and flat the other, so measured with its depth drawn out to its width.
            float deep = 4.7f / 2.8f, from = -aft, to = fore;
            if (Math.abs(d.y) > 1e-3f) { // (only as much of it as is between the hips and the neck)
                float a = (-0.5f - g.y) / d.y, b = (12.5f - g.y) / d.y;
                from = Math.max(from, Math.min(a, b));
                to = Math.min(to, Math.max(a, b));
            } else if (g.y < -0.5f || g.y > 12.5f) to = from - 1;
            if (from < to) {
                float dx = d.x, dz = d.z * deep, gx = g.x, gz = g.z * deep, l2 = dx * dx + dz * dz;
                float t = l2 < 1e-4f ? (from + to) / 2 : MathHelper.clamp(-(gx * dx + gz * dz) / l2, from, to);
                push(g, d, t, new Vector3f(gx + dx * t, 0, gz + dz * t), 4.7f, deep, dx, dz);
            }
            // And the head.
            float t = MathHelper.clamp(new Vector3f(0, -4.2f, 0).sub(g).dot(d), -aft, fore);
            Vector3f p = new Vector3f(d).mul(t).add(g).sub(0, -4.2f, 0);
            push(g, d, t, p, 5.4f, 1, d.x, d.z);
        }
        v[G] = g.x;
        v[G + 1] = g.y;
        v[G + 2] = g.z;
        v[D] = d.x;
        v[D + 1] = d.y;
        v[D + 2] = d.z;
    }

    /** p: the nearest it comes (t along it) to the middle of something this big. */
    private static void push(Vector3f g, Vector3f d, float t, Vector3f p, float big, float deep, float dx, float dz) {
        float far = p.length();
        if (far >= big) return;
        // Right through the middle there's no nearer side: out past the right arm then, or the front.
        Vector3f side = new Vector3f(dz, 0, -dx);
        if (side.lengthSquared() < 1e-4f) side.set(-1, 0, 0);
        side.normalize();
        if (side.x + side.z * 0.5f > 0) side.negate();
        Vector3f way = new Vector3f(p).mul(1 / Math.max(far, 1e-3f)).lerp(side, MathHelper.clamp(1 - far / 1.2f, 0, 1));
        if (way.lengthSquared() < 1e-4f) way.set(side);
        way.normalize().mul(big - far);
        way.z /= deep;
        if (Math.abs(t) < 5) g.add(way);
        else {
            g.add(way.x * 0.5f, way.y * 0.5f, way.z * 0.5f);
            d.add(way.x * 0.5f / t, way.y * 0.5f / t, way.z * 0.5f / t).normalize();
        }
    }

    /** The striker of a finisher, as the scene has them: what's in their hand goes with it. */
    static boolean scene(LivingEntity e, float[] v, float w) {
        WeaponMoves.Set set = WeaponMoves.of(Worn.inHand(e));
        if (set == null) return false;
        Body b = BODIES.computeIfAbsent(key(e), k -> new Body());
        clear(set, v);
        b.set = set;
        b.w = Math.max(b.w, w);
        b.left = Math.min(b.left, 1 - w);
        b.ended = b.last = Clock.now();
        b.shown = v.clone();
        b.doing = "scene";
        b.dir = v[G_ON] > 0.5f ? new Vector3f(v[D], v[D + 1], v[D + 2]).normalize() : null;
        return true;
    }

    /** Something to hold on to, and not worn on the hands. */
    static boolean grips(WeaponMoves.Set set) {
        return forms(set).grips;
    }

    static float[] guard(WeaponMoves.Set set) {
        return forms(set).guard.clone();
    }

    /** Pressed against another (see Clashes): held just so, this much. */
    static void pressed(LivingEntity e, float[] v, float w) {
        Body b = BODIES.computeIfAbsent(key(e), k -> new Body());
        b.set = WeaponMoves.of(Worn.inHand(e));
        b.w = Math.max(b.w, w);
        b.left = Math.min(b.left, 1 - w);
        b.last = Clock.now();
        b.doing = "pressed";
        b.used = v;
        b.leftNow = 0;
        Vector3f d = new Vector3f(v[D], v[D + 1], v[D + 2]).normalize();
        b.dir = b.dir == null || w > 0.99f ? d : new Vector3f(b.dir).lerp(d, w).normalize();
        if (b.shown != null) for (int i = G; i <= O_ON; i++) b.shown[i] = MathHelper.lerp(w, b.shown[i], v[i]);
    }

    /** How the head goes with a body turning under it: left looking where it was, till it can't be, then round after it and on again first. */
    private static float head(float turn) {
        float whole = 360 * (float) Math.floor((turn + 180) / 360), d = turn - whole;
        return whole + (Math.abs(d) < 70 ? 0 : Math.signum(d) * (Math.abs(d) - 70) * 180 / 110);
    }

    private static void put(Pose out, float[] v, float left, float w, float walk, boolean grounded) {
        float legs = w * (1 - walk), was = out.get(Bone.ROOT, Pose.YAW);
        float root = MathHelper.lerp(legs, was, v[Y]);
        out.set(Bone.ROOT, MathHelper.lerp(legs, out.get(Bone.ROOT, Pose.PITCH), 0), root, MathHelper.lerp(legs, out.get(Bone.ROOT, Pose.ROLL), 0));
        Fluid.toward(out, Bone.CHEST, w, v[C], v[C + 1] + (v[Y] - root) * walk, v[C + 2]);
        out.set(Bone.HEAD, out.get(Bone.HEAD, Pose.PITCH) * (1 - w) + v[H] * w, out.get(Bone.HEAD, Pose.YAW) * (1 - w) + (v[H + 1] + head(v[Y])) * w, out.get(Bone.HEAD, Pose.ROLL) * (1 - w));
        limb(out, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, w, v, A);
        limb(out, Bone.LEFT_ARM, Bone.LEFT_FOREARM, w, v, L);
        limb(out, Bone.RIGHT_LEG, Bone.RIGHT_SHIN, legs, v, R);
        limb(out, Bone.LEFT_LEG, Bone.LEFT_SHIN, legs, v, K);
        out.offset[0] *= 1 - legs;
        out.offset[1] = MathHelper.lerp(legs, out.offset[1], grounded ? FinishForm.hips(v) - v[U] * 16 : 0);
        out.offset[2] = MathHelper.lerp(legs, out.offset[2], -v[F] * 16);
        FinishForm.grip(out, v, w, left);
    }

    private static void limb(Pose out, Bone upper, Bone lower, float w, float[] v, int at) {
        Fluid.toward(out, upper, w, v[at], v[at + 1], v[at + 2]);
        Fluid.toward(out, lower, w, Math.max(0, v[at + 3]), 0, 0);
    }

    /** One of the weapons a set's for, to show it with (the first there is). */
    static ItemStack sample(WeaponMoves.Set set) {
        if (set == null) return ItemStack.EMPTY;
        for (var e : Arms.all().entrySet())
            if (e.getKey().charAt(0) != '#' && set.id().equals(e.getValue().moves())) return new ItemStack(net.minecraft.registry.Registries.ITEM.get(net.minecraft.util.Identifier.of(e.getKey())));
        return ItemStack.EMPTY;
    }

    /** Every move read through once, so a slip in a file is found at the start and not in a fight. */
    static void check() {
        for (WeaponMoves.Set s : WeaponMoves.all()) try {
            forms(s);
        } catch (Exception e) {
            KataCore.LOG.error("The {} weapon moves have a mistake in them", s.id(), e);
        }
    }
}
