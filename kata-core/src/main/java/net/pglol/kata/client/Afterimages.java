package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.rig.Pose;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Afterimages: translucent copies of a body left where it just was, in the pose it had, fading out. Only ever
 * where the body isn't: what somebody's doing is never hidden behind one. A parry sends a thin line out from round the
 * parrier and throws a red one off whoever was parried; slipping a strike leaves them where it went through (and nothing
 * else does: seen, it means something was dodged). Drawn through the same rig as the body, so every bend is there.
 */
public final class Afterimages {
    private Afterimages() {}

    /** Where a body was and how it stood, a moment ago. */
    private record Snap(Vec3d pos, float bodyYaw, float headYaw, float pitch, Pose pose, long at) { }

    private record Ghost(int entity, Snap snap, long born, float life, int rgb, float alpha, float grow, Vec3d drift) { }

    private static final Map<Integer, ArrayDeque<Snap>> HISTORY = new HashMap<>();
    private static final List<Ghost> GHOSTS = new ArrayList<>();

    /** Remember how a body stands this frame (called as it's posed; a few dozen ms apart). */
    static void record(LivingEntity e, Pose pose, float td) {
        ArrayDeque<Snap> h = HISTORY.computeIfAbsent(e.getId(), k -> new ArrayDeque<>());
        long now = Clock.now();
        if (!h.isEmpty() && now - h.peekLast().at < 25_000_000L) return;
        float body = net.minecraft.util.math.MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw);
        float head = net.minecraft.util.math.MathHelper.wrapDegrees(net.minecraft.util.math.MathHelper.lerpAngleDegrees(td, e.prevHeadYaw, e.headYaw) - body);
        h.addLast(new Snap(e.getLerpedPos(td), body, head, e.getPitch(td), pose.copy(), now));
        while (h.size() > 12) h.removeFirst();
        if (HISTORY.size() > 128) HISTORY.clear();
    }

    /** The snapshot from about `ago` seconds back (or the oldest kept). */
    private static Snap back(int id, float ago) {
        ArrayDeque<Snap> h = HISTORY.get(id);
        if (h == null || h.isEmpty()) return null;
        long want = Clock.now() - (long) (ago * 1e9);
        Snap best = h.peekFirst();
        for (Snap s : h) if (s.at <= want) best = s;
        return best;
    }

    private static void add(int id, float ago, float life, int rgb, float alpha, float grow, Vec3d drift) {
        Snap s = back(id, ago);
        if (s != null) GHOSTS.add(new Ghost(id, s, Clock.now(), life, rgb, alpha, grow, drift));
        if (GHOSTS.size() > 64) GHOSTS.remove(0);
    }

    /** A parry: a bright burst out of the parrier, swelling as it fades, and two quick echoes. */
    public static void parry(int id) {
        add(id, 0, 0.26f, 0x9FE4FF, 0.45f, 0.22f, Vec3d.ZERO);
    }

    /** Parried: a red ghost thrown back off the attacker. */
    public static void parried(int id, Vec3d back) {
        add(id, 0, 0.35f, 0xFF4A3A, 0.5f, 0.03f, back.multiply(0.9));
    }

    /** An evade: a trail of pale ghosts where the body was as the strike went through. */
    public static void evade(int id) {
        for (int i = 0; i < 2; i++) add(id, 0.05f + i * 0.07f, 0.42f - i * 0.08f, 0xA9CDEB, 0.5f - i * 0.15f, 0, Vec3d.ZERO);
    }

    /** None left of theirs. */
    static void clear(int id) {
        GHOSTS.removeIf(g -> g.entity == id);
    }

    /** Where every joint of theirs is in the world right now, as last drawn (null: not drawn lately). */
    static Vec3d[] shape(int id) {
        Snap s = back(id, 0);
        if (s == null) return null;
        org.joml.Vector3f[] j = Ragdoll.joints(s.pose);
        Vec3d[] out = new Vec3d[j.length];
        for (int i = 0; i < j.length; i++) out[i] = Ragdoll.toWorld(j[i], s.pos, s.bodyYaw);
        return out;
    }

    /** Stunned: grey ghosts pulse out of the body three times over a second. */
    public static void stun(int id) {
        long now = Clock.now();
        for (int i = 0; i < 3; i++) LATER.add(new long[] {id, now + i * 330_000_000L});
    }

    private static final List<long[]> LATER = new ArrayList<>();

    private static void pulses() {
        long now = Clock.now();
        for (Iterator<long[]> it = LATER.iterator(); it.hasNext(); ) {
            long[] l = it.next();
            if (now < l[1]) continue;
            it.remove();
            add((int) l[0], 0, 0.3f, 0x9A9A9A, 0.35f, 0.14f, Vec3d.ZERO);
        }
        if (LATER.size() > 64) LATER.clear();
    }

    /** How far (blocks) somebody's chest is by now from where it was then. */
    private static float apart(int id, Snap then, Vec3d there) {
        Snap now = back(id, 0);
        if (now == null) return 1;
        Vec3d a = Ragdoll.toWorld(Ragdoll.joints(then.pose)[Ragdoll.NECK], there, then.bodyYaw), b = Ragdoll.toWorld(Ragdoll.joints(now.pose)[Ragdoll.NECK], now.pos, now.bodyYaw);
        return (float) a.distanceTo(b);
    }

    /** Draw them all (after the world's entities). */
    static void render(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam) {
        pulses();
        if (GHOSTS.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        long now = Clock.now();
        for (Iterator<Ghost> it = GHOSTS.iterator(); it.hasNext(); ) {
            Ghost g = it.next();
            float age = (now - g.born) / 1e9f, u = age / g.life;
            if (u >= 1) {
                it.remove();
                continue;
            }
            var e = mc.world.getEntityById(g.entity);
            PlayerEntityModel<?> model;
            Identifier tex;
            if (e instanceof AbstractClientPlayerEntity pl && mc.getEntityRenderDispatcher().getRenderer(pl) instanceof net.minecraft.client.render.entity.PlayerEntityRenderer r) {
                model = r.getModel();
                tex = pl.getSkinTextures().texture();
            } else if (e instanceof net.pglol.kata.Dummy d && mc.getEntityRenderDispatcher().getRenderer(d) instanceof DummyRenderer r) {
                model = r.getModel();
                tex = Identifier.ofVanilla("textures/entity/player/wide/steve.png");
            } else continue;
            float a = g.alpha * (1 - u) * (1 - u);
            float scale = 1 + g.grow * u;
            Snap s = g.snap;
            Vec3d there = s.pos.add(g.drift.multiply(u)), at = there.subtract(cam);
            // Clear of the body itself: nothing of it over them, more the further off it is (theirs now: standing somewhere else, or bent
            // out of the way on the same spot).
            float off = net.minecraft.util.math.MathHelper.clamp((apart(g.entity, s, there) - 0.18f) / 0.4f, 0, 1);
            ms.push();
            ms.translate(at.x, at.y, at.z);
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180 - s.bodyYaw));
            // Swell from the middle of the body, not the feet.
            ms.translate(0, 0.9, 0);
            ms.scale(scale, scale, scale);
            ms.translate(0, -0.9, 0);
            ms.scale(-1, -1, 1);
            ms.scale(0.9375f, 0.9375f, 0.9375f);
            ms.translate(0, -1.501, 0);
            Rig.current = s.pose;
            try {
                @SuppressWarnings({"unchecked", "rawtypes"})
                PlayerEntityModel<LivingEntity> m = (PlayerEntityModel) model;
                m.sneaking = false;
                m.riding = false;
                m.child = false;
                m.setAngles((LivingEntity) e, 0, 0, e.age, s.headYaw, s.pitch);
                // Themselves, faintly, in its colour, and a thin line round it. (Lit as the world is, not by itself: with shaders
                // anything that glows this big burns the picture out.)
                int lit = net.minecraft.client.render.WorldRenderer.getLightmapCoordinates(mc.world, net.minecraft.util.math.BlockPos.ofFloored(there.add(0, 1, 0)));
                if (off > 0.05f) m.render(ms, vcp.getBuffer(RenderLayer.getEntityTranslucent(tex)), lit, OverlayTexture.DEFAULT_UV, ((int) (a * off * 170) << 24) | g.rgb);
                if (off > 0.05f || g.grow > 0) Edge.round(vcp, 0.012f * (1 - u), ((int) (Math.min(1, a * 1.3f * (g.grow > 0 ? 1 : off)) * 255) << 24) | g.rgb, 0, null, v -> m.render(ms, v, 0xF000F0, OverlayTexture.DEFAULT_UV, -1));
            } finally {
                Rig.current = null;
                ms.pop();
            }
        }
    }
}
