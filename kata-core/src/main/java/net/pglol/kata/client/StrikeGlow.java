package net.pglol.kata.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.Map;

/**
 * The striking limb lights up, as in Absolver: it glows as the strike winds up, brightest at contact,
 * fading as it's drawn back. Lights glow a cool blue, heavies a fiery orange that builds while charged
 * (gold at full charge). Drawn as a slightly larger glowing shell over the limb, for everyone watching.
 */
public final class StrikeGlow<T extends net.minecraft.entity.LivingEntity> extends FeatureRenderer<T, PlayerEntityModel<T>> {
    public static final int RIGHT_ARM = 0, LEFT_ARM = 1, RIGHT_LEG = 2, LEFT_LEG = 3;
    private static final Identifier WHITE = Identifier.ofVanilla("textures/misc/white.png");

    private record Glow(int limb, float alpha, int rgb, boolean heavy, boolean out) { }

    private static final Map<Integer, Glow> GLOWS = new HashMap<>();

    public StrikeGlow(FeatureRendererContext<T, PlayerEntityModel<T>> ctx) {
        super(ctx);
    }

    /** No strike going for this one this frame. */
    static void clear(int id) {
        GLOWS.remove(id);
    }

    /** This frame's glow on someone's striking limb: k is the strike's progress (negative loading), wind a heavy's charge. */
    static void set(int id, int limb, boolean heavy, float k, float wind, float power) {
        float a;
        if (wind > 0) a = 0.3f + 0.45f * wind + 0.1f * MathHelper.sin((System.nanoTime() % 6_283_185_307L) / 1e9f * 9);
        else a = k < 0 ? 0.25f + 0.5f * Math.min(1, -k / 0.4f) : 0.75f * Math.max(0, k) + 0.05f;
        if (a < 0.04f) {
            GLOWS.remove(id);
            return;
        }
        float charge = wind > 0 ? wind : power;
        if (wind > 0) Spirit.it.swell(id, wind);
        int rgb = !heavy ? 0x6FD2FF : charge >= 0.98f ? 0xFFD54A : 0xFF6A26;
        int[] own = {rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255}, hue = Spirit.it.tint(id, own);
        if (hue != own) rgb = hue[0] << 16 | hue[1] << 8 | hue[2];
        GLOWS.put(id, new Glow(limb, MathHelper.clamp(a, 0, 0.85f), rgb, heavy, wind <= 0 && k > 0));
        if (GLOWS.size() > 256) GLOWS.clear();
    }

    /** Where the striking limb's middle was a frame ago (as drawn, from the eye), and when; and the drag it's left with. */
    private static final Map<Integer, Object[]> WAS = new HashMap<>();
    private static final int INK = 0x100E14;

    /** The strike's drawn line: a light's round the limb, a heavy's round all of them; boldest as it lands. */
    private void line(int id, Glow g, PlayerEntityModel<T> model, ModelPart part, MatrixStack ms, VertexConsumerProvider vcp) {
        float k = MathHelper.clamp(g.alpha / 0.8f, 0, 1), big = g.heavy ? 1.15f : 1;
        java.util.function.Consumer<VertexConsumer> limb = Edge.limb(part, ms),
            all = vc -> model.render(ms, vc, 0xF000F0, OverlayTexture.DEFAULT_UV, -1), what = g.heavy ? all : limb;
        switch (Edge.line) {
            case Edge.INK -> { // a brush line, black, a thread of colour outside it on the limb
                Edge.round(vcp, 0.03f * big * (0.4f + 0.6f * k), 0xFF000000 | INK, 0.55f, null, what);
                Edge.round(vcp, 0.055f * big * k, (int) (255 * k) << 24 | g.rgb, 0.4f, null, limb);
            }
            case Edge.FLASH -> { // nothing much till it goes; then white hot, and its colour round that
                float f = (g.out ? k : (g.heavy ? 0.5f : 0.25f) * k) * (g.heavy ? 0.8f : 1);
                Edge.round(vcp, 0.015f * big * f, 0xFFFFFFFF, 0, null, what);
                Edge.round(vcp, 0.038f * big * f, (int) (230 * f) << 24 | g.rgb, 0, null, what);
            }
            default -> { // the line dragged out behind the limb, in torn points
                org.joml.Vector3f[] tip = {null};
                float[] n = {0};
                org.joml.Vector3f sum = new org.joml.Vector3f();
                limb.accept(new Middle(sum, n));
                tip[0] = sum.div(Math.max(1, n[0]));
                Object[] w = WAS.get(id);
                long now = System.nanoTime();
                org.joml.Vector3f drag = new org.joml.Vector3f();
                if (w != null) {
                    float dt = Math.max(0.002f, (now - (long) w[1]) / 1e9f);
                    if (dt < 0.1f) {
                        drag.set(tip[0]).sub((org.joml.Vector3f) w[0]).div(dt).mul(0.055f);
                        drag.lerp((org.joml.Vector3f) w[2], 0.6f);
                    }
                }
                if (drag.length() > 0.55f * big) drag.normalize(0.55f * big);
                WAS.put(id, new Object[] {tip[0], now, drag});
                Edge.round(vcp, 0.02f * big, 0xFF000000 | INK, 0.3f, null, what);
                Edge.round(vcp, 0.035f * big, (int) (235 * k) << 24 | g.rgb, 0.3f, drag, limb);
            }
        }
        if (WAS.size() > 128) WAS.clear();
    }

    /** Only finds the middle of what's drawn into it. */
    private record Middle(org.joml.Vector3f sum, float[] n) implements VertexConsumer {
        @Override
        public void vertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            sum.add(x, y, z);
            n[0]++;
        }

        @Override
        public VertexConsumer vertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer texture(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer overlay(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer light(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            return this;
        }
    }

    @Override
    public void render(MatrixStack ms, VertexConsumerProvider vcp, int light, T e, float limbAngle, float limbDistance,
                       float tickDelta, float animationProgress, float headYaw, float headPitch) {
        if (Fight.previewing && e == net.minecraft.client.MinecraftClient.getInstance().player) return; // (a picture of them: nothing they've got on in the world)
        Glow g = GLOWS.get(e.getId());
        PlayerEntityModel<T> model = getContextModel();
        if (!e.isInvisible()) {
            Drawn.take(e, model, ms, tickDelta);
            Bow.line(e, model, ms, vcp);
            Spirit.it.line(e, model, ms, vcp);
        }
        if (g == null || e.isInvisible()) {
            WAS.remove(e.getId());
            return;
        }
        ModelPart part = switch (g.limb) {
            case RIGHT_ARM -> model.rightArm;
            case LEFT_ARM -> model.leftArm;
            case RIGHT_LEG -> model.rightLeg;
            default -> model.leftLeg;
        };
        if (Edge.line != Edge.GLOW) {
            line(e.getId(), g, model, part, ms, vcp);
            return;
        }
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucentEmissive(WHITE));
        int color = ((int) (g.alpha * 255) << 24) | g.rgb;
        // A shell a touch bigger than the limb, scaled about its joint.
        float px = part.pivotX / 16f, py = part.pivotY / 16f, pz = part.pivotZ / 16f;
        for (float grow : new float[] {1.12f, 1.25f}) {
            ms.push();
            ms.translate(px, py, pz);
            ms.scale(grow, grow, grow);
            ms.translate(-px, -py, -pz);
            int c = grow > 1.2f ? ((int) (g.alpha * 0.4f * 255) << 24) | g.rgb : color;
            part.render(ms, vc, 0xF000F0, OverlayTexture.DEFAULT_UV, c);
            ms.pop();
        }
    }
}
