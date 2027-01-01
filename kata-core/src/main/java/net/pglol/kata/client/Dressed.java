package net.pglol.kata.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.api.client.Dress;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/** The solid pieces somebody wears (see Dress), each with the limb it's fixed to. */
final class Dressed<T extends LivingEntity> extends FeatureRenderer<T, PlayerEntityModel<T>> {
    /** How what hangs is swinging, body by body: back and forth, side to side (radians), and how fast. */
    private static final Map<Integer, float[]> SWING = new HashMap<>();

    Dressed(FeatureRendererContext<T, PlayerEntityModel<T>> ctx) {
        super(ctx);
    }

    @Override
    public void render(MatrixStack ms, VertexConsumerProvider vcp, int light, T e, float limbAngle, float limbDistance, float td, float age, float headYaw, float headPitch) {
        Dress d = Dress.of(e);
        if (d == null || d.pieces().isEmpty() || e.isInvisible()) return;
        double far = net.minecraft.client.MinecraftClient.getInstance().getEntityRenderDispatcher().getSquaredDistanceToCamera(e);
        if (far > 48 * 48) return; // (the flat skin has the same colours on it)
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(d.sheet()));
        draw(d, getContextModel(), ms, vc, light, LivingEntityRenderer.getOverlay(e, 0), swing(e, td), far < 14 * 14, far < 24 * 24 ? lids(e, td) : 0);
    }

    /** Hair lags behind what the body does: a soft spring, driven by how it's moving. */
    private static float[] swing(LivingEntity e, float td) {
        if (SWING.size() > 256) SWING.clear();
        float[] s = SWING.computeIfAbsent(e.getId(), k -> new float[] {0, 0, 0, 0, Float.NaN, 0});
        float now = e.age + td, dt = Float.isNaN(s[4]) ? 0 : MathHelper.clamp((now - s[4]) / 20f, 0, 0.05f);
        s[4] = now;
        double dx = e.getX() - e.prevX, dy = e.getY() - e.prevY, dz = e.getZ() - e.prevZ;
        float yaw = (float) Math.toRadians(e.bodyYaw), fwd = (float) (-Math.sin(yaw) * dx + Math.cos(yaw) * dz), side = (float) (Math.cos(yaw) * dx + Math.sin(yaw) * dz);
        float wantBack = MathHelper.clamp(fwd * 2.6f - (float) dy * 1.6f, -0.35f, 1.1f), wantSide = MathHelper.clamp(side * 2, -0.5f, 0.5f);
        s[2] += ((wantBack - s[0]) * 90 - s[2] * 11) * dt;
        s[3] += ((wantSide - s[1]) * 90 - s[3] * 11) * dt;
        s[0] = MathHelper.clamp(s[0] + s[2] * dt, -0.5f, 1.4f);
        s[1] = MathHelper.clamp(s[1] + s[3] * dt, -0.7f, 0.7f);
        return s;
    }

    /** How shut their eyes are: 0 open, 1 half, 2 shut. Everybody blinks in their own time, now and then twice; out cold, or struck, they're shut. */
    static int lids(LivingEntity e, float td) {
        if (e.isDead() || e.getId() < 0 || e.hurtTime > 4 || e.isSleeping()) return 2;
        int id = e.getId() * 0x9E3779B9;
        float t = e.age + td + (id >>> 20), every = 74;
        int n = (int) (t / every), h = (n * 0x45D9F3B ^ id) * 0x119DE1F3;
        float in = t - n * every - (h >>> 27) * 1.4f;
        if (in > 7 && (h >>> 9 & 3) == 0) in -= 7; // (twice)
        return in < 0 || in > 4.2f ? 0 : in < 0.9f || in > 2.9f ? 1 : 2;
    }

    static void draw(Dress d, PlayerEntityModel<?> m, MatrixStack ms, VertexConsumer vc, int light, int overlay, float[] swing, boolean close, int lids) {
        for (Dress.Piece p : d.pieces()) {
            if (p.small() && !close || p.when() != 0 && p.when() != lids) continue;
            ms.push();
            if (Rig.place(ms, p.limb(), m, d.build())) {
                if (p.hang() > 0) {
                    ms.translate(p.hx() / 16f, p.hy() / 16f, p.hz() / 16f);
                    // (it hangs down whichever way the head's tipped: but never into the back)
                    float back = p.limb() == Dress.Limb.HEAD ? MathHelper.clamp(-m.head.pitch, -0.9f, 0.15f) : 0;
                    ms.multiply(new org.joml.Quaternionf().rotationZYX(swing[1] * p.hang(), 0, (back + Math.max(0, swing[0])) * p.hang()));
                    ms.translate(-p.hx() / 16f, -p.hy() / 16f, -p.hz() / 16f);
                }
                quads(ms.peek(), vc, p, light, overlay);
            }
            ms.pop();
        }
    }

    private static void quads(MatrixStack.Entry e, VertexConsumer vc, Dress.Piece p, int light, int overlay) {
        Matrix4f mat = e.getPositionMatrix();
        float[] c = p.corners(), n = p.normals();
        Vector3f at = new Vector3f(), nn = new Vector3f();
        for (int q = 0; q * 20 < c.length; q++) {
            e.transformNormal(n[q * 3], n[q * 3 + 1], n[q * 3 + 2], nn);
            for (int k = 0; k < 4; k++) {
                int i = q * 20 + k * 5;
                mat.transformPosition(c[i] / 16f, c[i + 1] / 16f, c[i + 2] / 16f, at);
                vc.vertex(at.x, at.y, at.z, -1, c[i + 3], c[i + 4], overlay, light, nn.x, nn.y, nn.z);
            }
        }
    }
}
