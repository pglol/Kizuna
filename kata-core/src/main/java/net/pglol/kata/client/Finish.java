package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.pglol.kata.Finisher;
import net.pglol.kata.KataNet;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finishers on this side (see Finisher): the two bodies drawn through the scene from where it began, the view brought in
 * on it for the two in it, each blow's jar and the last one's impact frame; and before it, whoever's one blow from the end:
 * swaying on their feet (nothing on the screen says so: any strike that gets through is the finisher).
 */
final class Finish {
    private Finish() {}

    private static final class Scene {
        int by, on, which, told, side = 1;
        Vec3d at, way;
        float yaw, byYaw, onYaw;
        long began;

        float s() {
            return (Clock.now() - began) / 1e9f;
        }
    }

    private static final List<Scene> SCENES = new ArrayList<>();
    private static final Map<Integer, Long> OPEN = new HashMap<>();

    static void heard(KataNet.FinishOf m) {
        if (m.which() < 0 || m.which() >= Finisher.KINDS.length) return;
        SCENES.removeIf(s -> s.by == m.by() || s.on == m.on());
        Scene s = new Scene();
        s.by = m.by();
        s.on = m.on();
        s.which = m.which();
        s.at = new Vec3d(m.x(), m.y(), m.z());
        s.yaw = m.yaw();
        s.way = Vec3d.fromPolar(0, m.yaw());
        s.began = Clock.now();
        SCENES.add(s);
        OPEN.remove(m.on());
        MinecraftClient mc = MinecraftClient.getInstance();
        s.byYaw = mc.world != null && mc.world.getEntityById(s.by) instanceof LivingEntity e ? e.bodyYaw : s.yaw;
        s.onYaw = mc.world != null && mc.world.getEntityById(s.on) instanceof LivingEntity e ? e.bodyYaw : s.yaw + 180;
        if (mc.player != null && mc.player.getId() == s.by && !Finisher.KINDS[s.which].name().isEmpty()) Hud.pop(Finisher.KINDS[s.which].name(), 0xFFFFFFFF);
    }

    static void open(int id, boolean on) {
        if (on) OPEN.putIfAbsent(id, Clock.now());
        else OPEN.remove(id);
        if (OPEN.size() > 256) OPEN.clear();
    }

    private static Scene of(int id) {
        for (Scene s : SCENES) if (s.by == id && s.s() <= FinishForm.length(s.which) || s.on == id && s.s() < over(s)) return s;
        return null;
    }

    private static float last(Scene s) {
        int[] h = Finisher.KINDS[s.which].hits();
        return h[h.length - 1] / 20f;
    }

    /** When it's over for the one it's done to. */
    private static float over(Scene s) {
        return last(s) + Finisher.KINDS[s.which].stays() / 20f + 0.12f;
    }

    /** How long they take to be where it has them: longer where that's round and into a wall. */
    private static float enter(Scene s) {
        return Finisher.KINDS[s.which].stays() > 0 ? 0.22f : 0.09f;
    }

    /** In a scene of some sort: a finisher, or a clash battle. */
    static boolean on(int id) {
        return of(id) != null || Duels.on(id);
    }

    /** The way the last blow sends the one it finishes (blocks a tick), or null. */
    static Vec3d fling(int id) {
        for (Scene s : SCENES) if (s.on == id) {
            Finisher.Kind k = Finisher.KINDS[s.which];
            return s.way.multiply(k.along()).add(new Vec3d(-s.way.z, 0, s.way.x).multiply(k.across())).add(0, k.up(), 0);
        }
        return null;
    }

    /** The player here is in one. */
    static boolean local() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && on(mc.player.getId());
    }

    /** Every frame: the clock, each blow as it comes. */
    static void frame(MinecraftClient mc, float td) {
        if (mc.world == null || SCENES.isEmpty()) return;
        SCENES.removeIf(s -> s.s() > Math.max(FinishForm.length(s.which), over(s)));
        for (Scene s : SCENES) {
            int[] h = Finisher.KINDS[s.which].hits();
            while (s.told < h.length && s.s() >= h[s.told] / 20f) {
                boolean slam = s.told == Finisher.KINDS[s.which].slam(), end = s.told == h.length - 1 || slam, mine = mc.player != null && (mc.player.getId() == s.by || mc.player.getId() == s.on);
                if (mine) {
                    float a = (s.told % 2 == 0 ? 1 : -1);
                    ImpactFrames.jolt(a * (end ? 4 : 1.6f), end ? -4 : -1, end ? 1.5f : 0.7f);
                    if (slam) ImpactFrames.hit(middle(s, 0.1f), 1.5f, mc.player.getId() == s.by ? ImpactFrames.ATTACKER : ImpactFrames.VICTIM);
                }
                s.told++;
            }
            for (int id : new int[] {s.by, s.on}) if (of(id) == s && mc.world.getEntityById(id) instanceof LivingEntity e) {
                float y = MathHelper.lerpAngleDegrees(smooth(s.s() / enter(s)), id == s.on ? s.onYaw : s.byYaw, s.yaw + (id == s.on ? 180 : 0));
                e.bodyYaw = e.prevBodyYaw = e.headYaw = e.prevHeadYaw = y;
                if (e != mc.player) {
                    e.setPitch(0);
                    e.prevPitch = 0;
                }
            }
        }
    }

    /** Your own feet kept where the scene has them. */
    static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (mc.world == null) {
            SCENES.clear();
            OPEN.clear();
            return;
        }
        Scene s = p == null ? null : of(p.getId());
        if (s == null) return;
        Finisher.Kind k = Finisher.KINDS[s.which];
        double along = p.getId() == s.on ? k.gap() + (s.s() > last(s) ? k.left() : 0) : k.pass() <= 0 || s.s() * 20 < k.passAt() ? 0 : k.pass() * Math.min(1, (s.s() * 20 - k.passAt()) / 2);
        Vec3d off = s.at.add(s.way.multiply(along)).subtract(p.getPos());
        p.setVelocity(off.x * 0.7, Math.min(0, p.getVelocity().y), off.z * 0.7);
        p.setSprinting(false);
        p.fallDistance = 0;
    }

    // ---- the bodies

    /** Each blow held a beat as it meets (the last one longer), and the time made up again after it. */
    private static float onBlow(Scene s, float t) {
        int[] h = Finisher.KINDS[s.which].hits();
        for (int i = 0; i < h.length; i++) {
            float d = t - h[i] / 20f, stop = i == h.length - 1 ? 0.09f : 0.05f;
            if (d >= 0 && d < stop) return h[i] / 20f;
            if (d >= stop && d < stop + 0.12f) return h[i] / 20f + (d - stop) * (stop + 0.12f) / 0.12f;
        }
        return t;
    }

    static void pose(LivingEntity e, float td, Pose out) {
        Scene s = of(e.getId());
        if (s == null) {
            sway(e, out);
            return;
        }
        boolean on = e.getId() == s.on;
        float t = onBlow(s, s.s()), len = FinishForm.length(s.which), in = smooth(t / enter(s)), w = in * (on ? 1 : 1 - smooth((t - len + 0.24f) / 0.24f));
        // (With a weapon it isn't let go of at the end: the weapon's own stance goes on from the last of it.)
        float[] v = FinishForm.value(s.which, on, t);
        boolean kept = !on && ArmsForm.scene(e, v, in);
        FinishForm.pose(out, v, kept ? in : w, FinishForm.kneels(s.which, on, t));
        float[] at = FinishForm.place(s.which, on, t);
        Hold grip = FinishForm.held(s.which) ? hold(s, t) : null;
        Finisher.Kind k = Finisher.KINDS[s.which];
        double along = on ? k.gap() + at[0] : at[0];
        Vec3d right = new Vec3d(-s.way.z, 0, s.way.x), want = s.at.add(s.way.multiply(along)).add(right.multiply(at[1])).add(0, at[2], 0), is = e.getLerpedPos(td);
        if (grip != null) want = want.add(on ? grip.themBy : grip.byBy);
        float yaw = MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw);
        var a = Animator.toModel(want, is, yaw);
        var b = Animator.toModel(is, is, yaw);
        out.offset[0] += (a.x - b.x) * w;
        out.offset[1] += (a.y - b.y) * w;
        out.offset[2] += (a.z - b.z) * w;
        if (grip != null) hands(grip, on, t, FinishForm.slam(s.which) - 0.32f, w, is, yaw, out);
        if (!on && k.arranged()) face(s, t, w, is, yaw, out);
        if (on) return;
        // The blow lights up as any does: building into it, white at the touch, gone.
        int[] h = k.hits();
        for (int i = 0; i < h.length; i++) {
            float d = t - h[i] / 20f;
            boolean end = i == h.length - 1 || i == k.slam();
            if (d > (end ? -0.3f : -0.06f) && d < (end ? 0.22f : 0.07f)) {
                StrikeGlow.set(e.getId(), FinishForm.limb(s.which, i), end, d < 0 ? 0.35f + d : 1 - d / (end ? 0.22f : 0.07f), 0, 1);
                return;
            }
        }
        StrikeGlow.clear(e.getId());
    }

    /** A hand on a head, worked out from the two bodies as they're drawn (so it's on it, whatever shape they're in): where it takes hold and
     *  the striker's wrist there, and how far each is brought in for the arm to reach. */
    private record Hold(Vec3d at, Vec3d wrist, Vec3d byBy, Vec3d themBy, float grip) { }

    private static final float ARM = 0.575f, HEAD = 0.235f;

    private static Vec3d stood(Scene s, boolean on, float t) {
        float[] p = FinishForm.place(s.which, on, t);
        return s.at.add(s.way.multiply(p[0] + (on ? Finisher.KINDS[s.which].gap() : 0))).add(new Vec3d(-s.way.z, 0, s.way.x).multiply(p[1])).add(0, p[2], 0);
    }

    /** Astride them: each fist as it lands is on their face, wherever the two bodies have that. */
    private static void face(Scene s, float t, float w, Vec3d is, float yaw, Pose out) {
        int[] h = Finisher.KINDS[s.which].hits();
        float right = 0, left = 0;
        for (int i = Finisher.KINDS[s.which].slam() + 1; i < h.length; i++) {
            float d = t - h[i] / 20f, k = FinishForm.ease((d + 0.11f) / 0.11f) * (1 - FinishForm.ease((d - 0.07f) / 0.16f));
            if (i == h.length - 1) right = left = Math.max(k, Math.max(right, left));
            else if (FinishForm.limb(s.which, i) == StrikeGlow.LEFT_ARM) left = Math.max(left, k);
            else right = Math.max(right, k);
        }
        if (right <= 0 && left <= 0) return;
        Pose b = new Pose();
        FinishForm.pose(b, s.which, true, t, 1);
        Vec3d head = Ragdoll.toWorld(Animator.armFrame(b).rotateX(b.rad(Bone.HEAD, Pose.PITCH)).transformPosition(new org.joml.Vector3f(0, -4, -3)), stood(s, true, t), s.yaw + 180);
        Vec3d across = new Vec3d(-s.way.z, 0, s.way.x).multiply(0.07);
        var inv = Animator.armFrame(out).invert();
        if (right > 0) Animator.reach(out, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, new org.joml.Vector3f(-5, 2, 0), Animator.toModel(head.add(left > 0 ? across : Vec3d.ZERO), is, yaw), inv, right * w, new org.joml.Vector3f(-0.9f, 0.4f, 0.5f));
        if (left > 0) Animator.reach(out, Bone.LEFT_ARM, Bone.LEFT_FOREARM, new org.joml.Vector3f(5, 2, 0), Animator.toModel(head.subtract(right > 0 ? across : Vec3d.ZERO), is, yaw), inv, left * w, new org.joml.Vector3f(0.9f, 0.4f, 0.5f));
    }

    private static Hold hold(Scene s, float t) {
        float g = FinishForm.grip(s.which, t), slam = FinishForm.slam(s.which);
        if (g <= 0) return new Hold(Vec3d.ZERO, Vec3d.ZERO, Vec3d.ZERO, Vec3d.ZERO, 0);
        Pose a = new Pose(), b = new Pose();
        FinishForm.pose(a, s.which, false, t, 1);
        FinishForm.pose(b, s.which, true, t, 1);
        Vec3d shoulder = Ragdoll.toWorld(Animator.armFrame(a).transformPosition(new org.joml.Vector3f(-5, 2, 0)), stood(s, false, t), s.yaw);
        Vec3d head = Ragdoll.toWorld(Animator.armFrame(b).rotateX(b.rad(Bone.HEAD, Pose.PITCH)).transformPosition(new org.joml.Vector3f(0, -4, 0)), stood(s, true, t), s.yaw + 180);
        // Too far for the arm: before it goes they're pulled in to it; from when it lands the one doing it goes in after them.
        Vec3d to = head.subtract(shoulder);
        double most = ARM + HEAD, flat = Math.hypot(to.x, to.z), down = MathHelper.clamp(Math.abs(to.y) - most * 0.96, 0, 0.5) * Math.signum(to.y), dy = to.y - down;
        double over = flat - Math.sqrt(Math.max(0, most * most - dy * dy));
        Vec3d in = over > 0 && flat > 1e-4 ? new Vec3d(to.x / flat * over, down, to.z / flat * over) : new Vec3d(0, down, 0);
        float theirs = 1 - FinishForm.ease((t - slam + 0.16f) / 0.15f);
        Vec3d byBy = in.multiply(g * (1 - theirs)), themBy = in.multiply(-g * theirs);
        head = head.add(themBy);
        shoulder = shoulder.add(byBy);
        Vec3d back = shoulder.subtract(head).normalize(), at = head.add(back.multiply(HEAD));
        return new Hold(at, at.add(back.multiply(0.2)), byBy, themBy, g);
    }

    /** The hand onto it; and theirs up at the wrist of it, till they're in no state to. */
    private static void hands(Hold h, boolean on, float t, float off, float w, Vec3d is, float yaw, Pose out) {
        if (h.grip <= 0) return;
        var inv = Animator.armFrame(out).invert();
        if (!on) {
            Animator.reach(out, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, new org.joml.Vector3f(-5, 2, 0), Animator.toModel(h.at, is, yaw), inv, h.grip * w, new org.joml.Vector3f(-0.8f, 0.8f, 0.3f));
            return;
        }
        float c = w * FinishForm.ease((t - 0.36f) / 0.14f) * (1 - FinishForm.ease((t - off) / 0.2f));
        if (c <= 0) return;
        var to = Animator.toModel(h.wrist, is, yaw);
        Animator.reach(out, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, new org.joml.Vector3f(-5, 2, 0), to, inv, c, new org.joml.Vector3f(-0.8f, 0.8f, 0.2f));
        Animator.reach(out, Bone.LEFT_ARM, Bone.LEFT_FOREARM, new org.joml.Vector3f(5, 2, 0), to, inv, c, new org.joml.Vector3f(0.8f, 0.8f, 0.2f));
    }

    /** One blow from the end: the knees going, the head hanging, the whole of them swaying after their balance. */
    private static void sway(LivingEntity e, Pose out) {
        Long at = OPEN.get(e.getId());
        if (at == null || !e.isAlive() || !e.isOnGround() || Fight.kicking(e)) return;
        float s = (Clock.now() - at) / 1e9f, w = smooth(s / 0.35f), a = MathHelper.sin(s * 2.3f), b = MathHelper.sin(s * 1.7f + 1);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (e == mc.player) w *= 0.45f; // (yours is still yours to fight with)
        out.set(Bone.CHEST, out.get(Bone.CHEST, Pose.PITCH) + w * (9 + 4 * b), out.get(Bone.CHEST, Pose.YAW), out.get(Bone.CHEST, Pose.ROLL) + w * 7 * a);
        out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + w * (16 + 5 * a));
        out.set(Bone.RIGHT_ARM, Pose.PITCH, out.get(Bone.RIGHT_ARM, Pose.PITCH) + w * 24);
        out.set(Bone.LEFT_ARM, Pose.PITCH, out.get(Bone.LEFT_ARM, Pose.PITCH) + w * 18);
        out.set(Bone.ROOT, Pose.ROLL, out.get(Bone.ROOT, Pose.ROLL) + w * 3.5f * b);
    }

    // ---- the view

    private static float into;
    private static Scene shown;
    private static double lens = Double.NaN;
    private static KataCam.Cam held;

    private static Vec3d middle(Scene s, float t) {
        float[] a = FinishForm.place(s.which, false, s.s()), b = FinishForm.place(s.which, true, Math.min(s.s(), last(s) + 0.1f));
        double gap = Finisher.KINDS[s.which].gap();
        return s.at.add(s.way.multiply((a[0] + gap + b[0]) / 2)).add(0, 1.15 + (a[2] + b[2]) * 0.42, 0);
    }

    static KataCam.Cam camera(KataCam.Cam c, ClientPlayerEntity p, float td, float dt) {
        Scene s = p == null ? null : of(p.getId());
        if (s != null && s != shown) {
            shown = s;
            lens = Double.NaN;
            Vec3d across = new Vec3d(-s.way.z, 0, s.way.x), mid = middle(s, 0);
            Vec3d from = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
            s.side = from.subtract(mid).dotProduct(across) < 0 ? -1 : 1;
            if (room(p, mid, off(s, 0)) < 2) {
                s.side = -s.side;
                if (room(p, mid, off(s, 0)) < 2) s.side = -s.side;
            }
        }
        into = MathHelper.clamp(into + (s != null ? dt / 0.16f : -dt / 0.38f), 0, 1);
        if (into <= 0 || shown == null) {
            shown = null;
            return c;
        }
        float k = smooth(into);
        if (s != null) {
            Vec3d mid = middle(s, 0), o = off(s, s.s());
            double len = o.length(), ok = room(p, mid, o);
            lens = Double.isNaN(lens) || ok < lens ? ok : lens + (ok - lens) * (1 - Math.exp(-dt * 5));
            Vec3d at = mid.add(o.multiply(lens / len)), to = mid.subtract(at);
            held = new KataCam.Cam(at.x, at.y, at.z, (float) (MathHelper.atan2(to.z, to.x) * MathHelper.DEGREES_PER_RADIAN) - 90f,
                (float) -(MathHelper.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * MathHelper.DEGREES_PER_RADIAN));
        }
        if (c == null) {
            Vec3d eye = p.getCameraPosVec(td);
            c = new KataCam.Cam(eye.x, eye.y, eye.z, p.getYaw(td), p.getPitch(td));
        }
        Vec3d pos = new Vec3d(c.x(), c.y(), c.z()).lerp(new Vec3d(held.x(), held.y(), held.z()), k);
        return new KataCam.Cam(pos.x, pos.y, pos.z, MathHelper.lerpAngleDegrees(k, c.yaw(), held.yaw()), MathHelper.lerp(k, c.pitch(), held.pitch()));
    }

    /** From beside them and a little behind the striker; creeping in and down as the last one's wound up, thrown back as it lands. */
    private static Vec3d off(Scene s, float t) {
        float end = last(s), wind = smooth((t - end + 0.5f) / 0.45f), hit = t < end ? 0 : 1 - (float) Math.exp(-(t - end) * 9);
        Finisher.Kind k = Finisher.KINDS[s.which];
        float around = 62 + 10 * smooth(t / Math.max(0.3f, end)) - (k.pass() > 0 ? 0 : 16 * hit), far = 3.9f - 0.9f * wind * (1 - hit) + 0.7f * hit + (float) (k.pass() > 0 ? 1.2 : 0), up = 0.35f - 0.75f * wind + 0.25f * hit;
        if (k.quick()) far += 0.2f;
        double a = Math.toRadians(around);
        Vec3d across = new Vec3d(-s.way.z, 0, s.way.x);
        return across.multiply(Math.sin(a) * far * s.side).add(s.way.multiply(-Math.cos(a) * far)).add(0, up, 0);
    }

    static double room(ClientPlayerEntity p, Vec3d from, Vec3d off) {
        var hit = p.getWorld().raycast(new RaycastContext(from, from.add(off), RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? off.length() : Math.max(0.2, hit.getPos().distanceTo(from) - 0.3);
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
