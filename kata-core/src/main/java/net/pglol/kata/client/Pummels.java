package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.KataNet;
import net.pglol.kata.Pummel;
import net.pglol.kata.rig.Pose;

import java.util.ArrayList;
import java.util.List;

/** The ground pummel on this side (see Pummel): the one on top drawn through it, the body under them jarred by each blow. */
final class Pummels {
    private Pummels() {}

    private static final class Scene {
        int by, on, which, told;
        Vec3d at;
        float yaw;
        long began;

        float s() {
            return (System.nanoTime() - began) / 1e9f;
        }
    }

    private static final List<Scene> SCENES = new ArrayList<>();
    private static long askedAt;

    static void heard(KataNet.PummelOf m) {
        SCENES.removeIf(s -> s.by == m.by() || s.on == m.on());
        if (m.which() < 0 || m.which() >= Pummel.KINDS.length) return;
        Scene s = new Scene();
        s.by = m.by();
        s.on = m.on();
        s.which = m.which();
        s.at = new Vec3d(m.x(), m.y(), m.z());
        s.yaw = m.yaw();
        s.began = System.nanoTime();
        SCENES.add(s);
    }

    private static Scene by(int id) {
        for (Scene s : SCENES) if (s.by == id) return s;
        return null;
    }

    /** On top, giving it. */
    static boolean giving(int id) {
        return by(id) != null;
    }

    static boolean under(int id) {
        for (Scene s : SCENES) if (s.on == id) return true;
        return false;
    }

    /** Out from under whoever's on top: to the side of them your own body's nearer, else their right. */
    static Vec3d aside(ClientPlayerEntity p) {
        for (Scene s : SCENES) if (s.on == p.getId()) {
            Vec3d f = Vec3d.fromPolar(0, s.yaw), right = new Vec3d(-f.z, 0, f.x);
            for (Vec3d way : new Vec3d[] {right, right.negate()}) if (p.getWorld().isSpaceEmpty(p, p.getBoundingBox().contract(0.1).offset(way.multiply(1.6)).offset(0, 0.2, 0))) return way;
            return right;
        }
        return Vec3d.ZERO;
    }

    static boolean local() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && giving(mc.player.getId());
    }

    static void frame(MinecraftClient mc) {
        if (mc.world == null || SCENES.isEmpty()) return;
        SCENES.removeIf(s -> s.s() > Pummel.KINDS[s.which].length() / 20f);
        for (Scene s : SCENES) {
            int[] h = Pummel.KINDS[s.which].hits();
            Ragdoll r = mc.world.getEntityById(s.on) instanceof LivingEntity t ? Ragdoll.of(t) : null;
            if (r != null) r.hold();
            while (s.told < h.length && s.s() >= h[s.told] / 20f) {
                boolean end = s.told == h.length - 1;
                if (r != null) r.jar(end ? 0.27 : 0.15);
                if (mc.player != null && (mc.player.getId() == s.by || mc.player.getId() == s.on)) ImpactFrames.jolt((s.told % 2 == 0 ? 1 : -1) * (end ? 3 : 1.4f), end ? 4 : 1.5f, end ? 1.2f : 0.6f);
                s.told++;
            }
            if (mc.world.getEntityById(s.by) instanceof LivingEntity e) {
                float to = MathHelper.lerpAngleDegrees(Math.min(1, s.s() / 0.15f), e.bodyYaw, s.yaw);
                e.bodyYaw = e.prevBodyYaw = to;
                if (e != mc.player) e.headYaw = e.prevHeadYaw = to;
            }
        }
    }

    /** Your own body kept over theirs. */
    static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (mc.world == null) {
            SCENES.clear();
            return;
        }
        Scene s = p == null ? null : by(p.getId());
        if (s == null) return;
        Vec3d off = Pummel.spot(p, s.at, s.yaw, s.which, s.s() * 20).subtract(p.getPos());
        p.setVelocity(off.x * 0.5, Math.min(0, p.getVelocity().y), off.z * 0.5);
        p.setSprinting(false);
        p.fallDistance = 0;
    }

    /** Whoever's down right by you, in front: the one a click would go down onto. */
    private static LivingEntity near(ClientPlayerEntity p) {
        if (!p.isOnGround() || local() || Grip.involved() || p.isSprinting() && p.getVelocity().horizontalLength() > 0.45) return null;
        Vec3d face = Vec3d.fromPolar(0, p.getYaw());
        LivingEntity best = null;
        double bd = Pummel.REACH - 0.15;
        for (Entity e : p.getWorld().getOtherEntities(p, p.getBoundingBox().expand(5))) {
            Ragdoll r = e instanceof LivingEntity l && l.isAlive() ? Ragdoll.of(l) : null;
            if (r == null || Corpses.is(e.getId()) || r.risen() > 0.35f || r.inWater() || r.stuck > 0 || r.speed().length() > 5.5 || under(e.getId())) continue;
            Vec3d to = r.pelvis().subtract(p.getPos());
            double d = to.horizontalLength();
            if (d < bd && Math.abs(to.y) < 0.9 && (d < 0.7 || to.multiply(1, 0, 1).normalize().dotProduct(face) > 0.35)) {
                bd = d;
                best = (LivingEntity) e;
            }
        }
        return best;
    }

    /** A left click: taken if there's someone down to go onto (or already on them). */
    static boolean click(ClientPlayerEntity p) {
        if (local()) return true;
        if (!Fight.fists(p) || (System.nanoTime() - askedAt) / 1e9 < 0.25) return false;
        LivingEntity t = near(p);
        if (t == null) return false;
        askedAt = System.nanoTime();
        Fight.send(KataNet.PUMMEL, t.getId(), 0);
        return true;
    }

    static void pose(LivingEntity e, float td, Pose out) {
        Scene s = by(e.getId());
        if (s == null) return;
        float t = s.s(), len = Pummel.KINDS[s.which].length() / 20f;
        float w = smooth(t / 0.15f) * (1 - smooth((t - len + 0.16f) / 0.16f));
        PummelForm.pose(out, s.which, t, w);
        int[] h = Pummel.KINDS[s.which].hits();
        for (int i = 0; i < h.length; i++) {
            float d = t - h[i] / 20f;
            boolean end = i == h.length - 1;
            if (d > (end ? -0.25f : -0.06f) && d < (end ? 0.2f : 0.07f)) {
                StrikeGlow.set(e.getId(), PummelForm.limb(s.which, i), end, d < 0 ? 0.35f + d : 1 - d / (end ? 0.2f : 0.07f), 0, 1);
                return;
            }
        }
        StrikeGlow.clear(e.getId());
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
