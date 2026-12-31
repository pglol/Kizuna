package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Bodies just as this frame drew them, hair and sleeves and all, kept while Focus is on: what's cut out of the picture as
 * somebody has to be them to the pixel. (The boxes they're hit by are only near it.)
 */
final class Drawn implements VertexConsumer {
    private static final Map<Integer, Drawn> THIS_FRAME = new HashMap<>();

    /** The corners, four to a side, from the eye; and where each is on their skin. */
    private float[] at = new float[1024], on = new float[700];
    private int n, m;
    private net.minecraft.util.Identifier skin;

    static void take(LivingEntity e, PlayerEntityModel<?> model, MatrixStack ms, float td) {
        if (!Focus.looking()) return;
        Drawn d = new Drawn();
        d.skin = MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(e).getTexture(e);
        model.render(ms, d, 0xF000F0, OverlayTexture.DEFAULT_UV, -1);
        // (a picture of them on a screen isn't them)
        Vec3d where = e.getLerpedPos(td).subtract(MinecraftClient.getInstance().gameRenderer.getCamera().getPos());
        if (d.n >= 12 && where.squaredDistanceTo(d.at[0], d.at[1], d.at[2]) < 36 * e.getScale() * e.getScale()) {
            THIS_FRAME.put(e.getId(), d);
            if (Telemetry.on && e instanceof net.pglol.kata.Dummy && d.n >= 72) {
                double x = 0, y = 0, z = 0;
                for (int i = 0; i < 72; i += 3) { x += d.at[i] / 24; y += d.at[i + 1] / 24; z += d.at[i + 2] / 24; }
                Vec3d head = new Vec3d(x, y, z).add(MinecraftClient.getInstance().gameRenderer.getCamera().getPos());
                Telemetry.note(e.getId(), "DRAWN", String.format(java.util.Locale.ROOT, "head %.3f off the box it's hit by", head.distanceTo(Hitbox.of(e, td).get(0).c())));
            }
        }
    }

    static Drawn of(int id) {
        return THIS_FRAME.get(id);
    }

    static void done() {
        THIS_FRAME.clear();
    }

    net.minecraft.util.Identifier skin() {
        return skin;
    }

    /** Flat, in one colour (and nothing where their skin has nothing: most of the layer over it is empty). Every corner comes the same little way straight at the eye: over its own surface, and not a pixel off it. */
    void cutout(VertexConsumer vc, Matrix4f view, int rgb) {
        for (int i = 0; i + 11 < n; i += 12) for (int k = i; k < i + 12; k += 3) {
            float x = at[k], y = at[k + 1], z = at[k + 2], s = 1 - 0.05f / Math.max(0.5f, (float) Math.sqrt(x * x + y * y + z * z));
            vc.vertex(view, x * s, y * s, z * s).texture(on[k / 3 * 2], on[k / 3 * 2 + 1]).color(rgb | 0xFF000000);
        }
    }

    @Override
    public VertexConsumer vertex(float x, float y, float z) {
        if (n + 3 > at.length) at = Arrays.copyOf(at, at.length * 2);
        at[n++] = x;
        at[n++] = y;
        at[n++] = z;
        return this;
    }

    @Override
    public VertexConsumer texture(float u, float v) {
        if (m + 2 > on.length) on = Arrays.copyOf(on, on.length * 2);
        on[m++] = u;
        on[m++] = v;
        return this;
    }

    @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
    @Override public VertexConsumer overlay(int u, int v) { return this; }
    @Override public VertexConsumer light(int u, int v) { return this; }
    @Override public VertexConsumer normal(float x, float y, float z) { return this; }
}
