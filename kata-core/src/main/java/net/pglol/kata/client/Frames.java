package net.pglol.kata.client;

import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

/**
 * Impact frames as they're cut into a fight scene: for a few drawn beats (a twentieth of a second each) the picture
 * itself is redrawn, in ink, in negative, torn by speed lines, or in two colours, with the lines closing on where the
 * blow landed. Three of them (manga, star, void) draw the two fighters themselves: white paper and pencil, a cross of
 * light with the shade scribbled in, black scratched out round a white line. Only for the two in it, and only for heavies (see ImpactFrames.hit).
 */
final class Frames {
    private Frames() {}

    static final int NONE = 0, INK = 1, NEGATIVE = 2, LINES = 3, DUO = 4, MANGA = 5, STAR = 6, VOID = 7;
    static final String[] LOOKS = {"none", "ink", "negative", "lines", "duo", "manga", "star", "void"};
    static int look = NEGATIVE;

    private static final int BEAT = 50;
    private static ShaderProgram program;
    private static Framebuffer copy;
    private static long at = -10_000;
    private static int beats, hot;
    private static Vec3d where;

    static void init() {
        CoreShaderRegistrationCallback.EVENT.register(ctx -> ctx.register(Identifier.of("kata_core", "impact"), VertexFormats.POSITION_TEXTURE, p -> program = p));
    }

    static void hit(Vec3d pos, float strength, boolean mine) {
        long now = Util.getMeasuringTimeMs();
        if (now - at < 350) return; // (one at a time: never a flicker)
        at = now;
        where = pos;
        beats = look == MANGA ? 5 : strength >= 0.9f ? 4 : 3;
        hot = mine ? 0xFF7A2E : 0x5AA9FF;
    }

    /** How the world was looked at, the last time it was drawn (every shake, tilt and zoom in it). */
    private static final org.joml.Matrix4f turned = new org.joml.Matrix4f(), seen = new org.joml.Matrix4f();

    static void eye(org.joml.Matrix4f view, org.joml.Matrix4f projection) {
        turned.set(view);
        seen.set(projection);
    }

    /** Where the two nearest the blow are on the screen, limb by limb, so they can be drawn apart from what's behind them. */
    private static void bodies(MinecraftClient mc) {
        java.util.List<net.minecraft.entity.LivingEntity> near = new java.util.ArrayList<>(mc.world.getEntitiesByClass(net.minecraft.entity.LivingEntity.class,
            net.minecraft.util.math.Box.of(where, 7, 6, 7), e -> e.isAlive() && !e.isSpectator()));
        near.sort(java.util.Comparator.comparingDouble(e -> e.getPos().add(0, 1, 0).squaredDistanceTo(where)));
        var cam = mc.gameRenderer.getCamera();
        float focal = seen.m11() * 0.5f, wide = seen.m00() * 0.5f * mc.getWindow().getFramebufferWidth() / mc.getWindow().getFramebufferHeight();
        for (int w = 0; w < 2; w++) {
            float[][] lim = new float[12][4];
            float size = 0;
            // (its boxes just as they're drawn this frame: eight for the limbs, the head, the two halves of the chest)
            var boxes = w < near.size() ? Hitbox.of(near.get(w), mc.getRenderTickCounter().getTickDelta(false)) : java.util.List.<Hitbox.Box>of();
            if (boxes.size() == 10) {
                boolean front = true;
                float deep = 0;
                int limb = 0;
                for (Hitbox.Box b : boxes) {
                    int parts = b.part() == net.pglol.kata.Fighting.Part.TORSO ? 2 : 1;
                    for (int k = 0; k < parts; k++) {
                        Vec3d mid = parts == 1 ? b.c() : b.c().add(b.ax().multiply(b.hx() * (k - 0.5))), up = b.ay().multiply(b.hy());
                        float[] line = new float[4];
                        for (int e = 0; e < 2; e++) {
                            Vec3d r = mid.add(up.multiply(e * 2 - 1)).subtract(cam.getPos());
                            org.joml.Vector3f v = turned.transformPosition(new org.joml.Vector3f((float) r.x, (float) r.y, (float) r.z));
                            if (v.z > -0.35f) front = false;
                            line[e * 2] = v.x / -v.z * wide;
                            line[e * 2 + 1] = v.y / -v.z * focal;
                            deep += -v.z / 22;
                        }
                        lim[b.part() == net.pglol.kata.Fighting.Part.HEAD ? 9 : parts == 2 ? 10 + k : limb++] = line;
                    }
                }
                lim[8] = lim[10];
                if (front) size = focal / deep;
            }
            for (int k = 0; k < 3; k++) {
                float[] a = lim[k * 4], b = lim[k * 4 + 1], c = lim[k * 4 + 2], d = lim[k * 4 + 3];
                program.getUniformOrDefault("Body" + (w * 3 + k)).set(new org.joml.Matrix4f(a[0], a[1], a[2], a[3], b[0], b[1], b[2], b[3], c[0], c[1], c[2], c[3], d[0], d[1], d[2], d[3]));
            }
            program.getUniformOrDefault("Size" + w).set(size);
        }
    }

    /** Over the world, under the HUD. */
    static void render(MinecraftClient mc) {
        long t = Util.getMeasuringTimeMs() - at;
        if (look == NONE || program == null || t >= (long) beats * BEAT || mc.player == null || mc.options.hudHidden) return;
        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        if (copy == null) copy = new SimpleFramebuffer(w, h, false, MinecraftClient.IS_SYSTEM_MAC);
        else if (copy.textureWidth != w || copy.textureHeight != h) copy.resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
        GlStateManager._glBindFramebuffer(GlConst.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GlConst.GL_DRAW_FRAMEBUFFER, copy.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GlConst.GL_COLOR_BUFFER_BIT, GlConst.GL_NEAREST);
        main.beginWrite(false);
        float[] o = ImpactFrames.screen(mc, where, mc.getWindow().getScaledWidth(), mc.getWindow().getScaledHeight());
        int beat = (int) (t / BEAT);
        program.getUniformOrDefault("Look").set((float) look, (float) beat, 1f, (float) ((at / 7 + beat * 13) % 97));
        program.getUniformOrDefault("Spot").set(o[0] / mc.getWindow().getScaledWidth(), 1 - o[1] / mc.getWindow().getScaledHeight(), (float) w, (float) h);
        program.getUniformOrDefault("Hot").set((hot >> 16 & 255) / 255f, (hot >> 8 & 255) / 255f, (hot & 255) / 255f);
        if (look >= MANGA) bodies(mc);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, copy.getColorAttachment());
        RenderSystem.setShader(() -> program);
        var b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        b.vertex(-1, -1, 0).texture(0, 0);
        b.vertex(1, -1, 0).texture(1, 0);
        b.vertex(1, 1, 0).texture(1, 1);
        b.vertex(-1, 1, 0).texture(0, 1);
        BufferRenderer.drawWithGlobalProgram(b.end());
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
