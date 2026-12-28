package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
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
 * swaying on their feet, a red line beating round them, the click named under the crosshair.
 */
final class Finish {
    private Finish() {}

    private static final class Scene {
        int by, on, which, told, side = 1;
        Vec3d at, way;
        float yaw;
        long began;

        float s() {
            return (System.nanoTime() - began) / 1e9f;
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
        s.began = System.nanoTime();
        SCENES.add(s);
        OPEN.remove(m.on());
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && mc.player.getId() == s.by) Hud.pop(Finisher.KINDS[s.which].name(), 0xFFFFFFFF);
    }

    static void open(int id, boolean on) {
        if (on) OPEN.putIfAbsent(id, System.nanoTime());
        else OPEN.remove(id);
        if (OPEN.size() > 256) OPEN.clear();
    }

    private static Scene of(int id) {
        for (Scene s : SCENES) if (s.by == id || s.on == id && s.s() < last(s) + 0.12f) return s;
        return null;
    }

    private static float last(Scene s) {
        int[] h = Finisher.KINDS[s.which].hits();
        return h[h.length - 1] / 20f;
    }

    static boolean on(int id) {
        return of(id) != null;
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
        SCENES.removeIf(s -> s.s() > FinishForm.length(s.which));
        for (Scene s : SCENES) {
            int[] h = Finisher.KINDS[s.which].hits();
            while (s.told < h.length && s.s() >= h[s.told] / 20f) {
                boolean end = s.told == h.length - 1, mine = mc.player != null && (mc.player.getId() == s.by || mc.player.getId() == s.on);
                if (mine) {
                    float a = (s.told % 2 == 0 ? 1 : -1);
                    ImpactFrames.jolt(a * (end ? 4 : 1.6f), end ? -4 : -1, end ? 1.5f : 0.7f);
                    if (end) ImpactFrames.hit(middle(s, 0.1f), 1.5f, mc.player.getId() == s.by ? ImpactFrames.ATTACKER : ImpactFrames.VICTIM);
                }
                s.told++;
            }
            for (int id : new int[] {s.by, s.on}) if (of(id) == s && mc.world.getEntityById(id) instanceof LivingEntity e) {
                float y = s.yaw + (id == s.on ? 180 : 0);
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
        double along = p.getId() == s.on ? k.gap() : k.pass() <= 0 || s.s() * 20 < k.passAt() ? 0 : k.pass() * Math.min(1, (s.s() * 20 - k.passAt()) / 2);
        Vec3d off = s.at.add(s.way.multiply(along)).subtract(p.getPos());
        p.setVelocity(off.x * 0.7, Math.min(0, p.getVelocity().y), off.z * 0.7);
        p.setSprinting(false);
        p.fallDistance = 0;
    }

    // ---- the bodies

    static void pose(LivingEntity e, float td, Pose out) {
        Scene s = of(e.getId());
        if (s == null) {
            sway(e, out);
            return;
        }
        boolean on = e.getId() == s.on;
        float t = s.s(), len = FinishForm.length(s.which), w = smooth(t / 0.09f) * (on ? 1 : 1 - smooth((t - len + 0.1f) / 0.1f));
        FinishForm.pose(out, s.which, on, t, w);
        float[] at = FinishForm.place(s.which, on, t);
        Finisher.Kind k = Finisher.KINDS[s.which];
        double along = on ? k.gap() + at[0] : at[0];
        Vec3d right = new Vec3d(-s.way.z, 0, s.way.x), want = s.at.add(s.way.multiply(along)).add(right.multiply(at[1])).add(0, at[2], 0), is = e.getLerpedPos(td);
        float yaw = MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw);
        var a = Animator.toModel(want, is, yaw);
        var b = Animator.toModel(is, is, yaw);
        out.offset[0] += (a.x - b.x) * w;
        out.offset[1] += (a.y - b.y) * w;
        out.offset[2] += (a.z - b.z) * w;
        if (on) return;
        // The blow lights up as any does: building into it, white at the touch, gone.
        int[] h = k.hits();
        for (int i = 0; i < h.length; i++) {
            float d = t - h[i] / 20f;
            boolean end = i == h.length - 1;
            if (d > (end ? -0.3f : -0.06f) && d < (end ? 0.22f : 0.07f)) {
                StrikeGlow.set(e.getId(), FinishForm.limb(s.which, i), end, d < 0 ? 0.35f + d : 1 - d / (end ? 0.22f : 0.07f), 0, 1);
                return;
            }
        }
        StrikeGlow.clear(e.getId());
    }

    /** One blow from the end: the knees going, the head hanging, the whole of them swaying after their balance. */
    private static void sway(LivingEntity e, Pose out) {
        Long at = OPEN.get(e.getId());
        if (at == null || !e.isAlive() || !e.isOnGround() || Fight.kicking(e)) return;
        float s = (System.nanoTime() - at) / 1e9f, w = smooth(s / 0.35f), a = MathHelper.sin(s * 2.3f), b = MathHelper.sin(s * 1.7f + 1);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (e == mc.player) w *= 0.45f; // (yours is still yours to fight with)
        out.set(Bone.CHEST, out.get(Bone.CHEST, Pose.PITCH) + w * (9 + 4 * b), out.get(Bone.CHEST, Pose.YAW), out.get(Bone.CHEST, Pose.ROLL) + w * 7 * a);
        out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + w * (16 + 5 * a));
        out.set(Bone.RIGHT_ARM, Pose.PITCH, out.get(Bone.RIGHT_ARM, Pose.PITCH) + w * 24);
        out.set(Bone.LEFT_ARM, Pose.PITCH, out.get(Bone.LEFT_ARM, Pose.PITCH) + w * 18);
        out.set(Bone.ROOT, Pose.ROLL, out.get(Bone.ROOT, Pose.ROLL) + w * 3.5f * b);
    }

    /** The red line round them, beating. */
    static void line(LivingEntity e, PlayerEntityModel<?> model, MatrixStack ms, VertexConsumerProvider vcp) {
        Long at = OPEN.get(e.getId());
        if (at == null || !e.isAlive()) return;
        float s = (System.nanoTime() - at) / 1e9f, beat = (float) Math.exp(-(s * 1.9f % 1) * 3.2f), k = smooth(s / 0.2f) * (0.35f + 0.65f * beat);
        Edge.round(vcp, 0.014f + 0.012f * k, (int) (235 * k) << 24 | 0xFF3B2E, 0, null, vc -> model.render(ms, vc, 0xF000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV, -1));
    }

    /** Someone open in reach in front of you: what to press, by the crosshair. */
    static void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (OPEN.isEmpty() || mc.player == null || mc.world == null || mc.options.hudHidden || mc.currentScreen != null || local()) return;
        Vec3d look = Vec3d.fromPolar(0, mc.player.getYaw());
        for (int id : OPEN.keySet()) {
            Entity e = mc.world.getEntityById(id);
            if (e == null || e == mc.player || !e.isAlive() || e.squaredDistanceTo(mc.player) > 3.6 * 3.6) continue;
            Vec3d to = e.getPos().subtract(mc.player.getPos()).multiply(1, 0, 1);
            if (to.lengthSquared() > 1e-4 && to.normalize().dotProduct(look) < 0.4) continue;
            String k = "LEFT CLICK", what = "FINISH";
            var tr = mc.textRenderer;
            int kw = tr.getWidth(k) + 8, total = kw + 6 + tr.getWidth(what), x = c.getScaledWindowWidth() / 2 - total / 2, y = (int) (c.getScaledWindowHeight() * 0.62f);
            float beat = 0.8f + 0.2f * MathHelper.sin((System.nanoTime() % 6_283_000_000L) / 1e9f * 9);
            c.fill(x - 4, y - 3, x + total + 4, y + 12, 0x990E0F11);
            c.fill(x, y - 1, x + kw, y + 10, Ui.alpha(0xD9352B, beat));
            c.drawText(tr, k, x + 4, y + 1, 0xFFFFFFFF, false);
            c.drawText(tr, what, x + kw + 6, y + 1, 0xFFF0E9DC, false);
            return;
        }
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

    private static double room(ClientPlayerEntity p, Vec3d from, Vec3d off) {
        var hit = p.getWorld().raycast(new RaycastContext(from, from.add(off), RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? off.length() : Math.max(0.2, hit.getPos().distanceTo(from) - 0.3);
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
