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
 * blow landed. Only for the two in it, and only for heavies (see ImpactFrames.hit).
 */
final class Frames {
    private Frames() {}

    static final int NONE = 0, INK = 1, NEGATIVE = 2, LINES = 3, DUO = 4;
    static final String[] LOOKS = {"none", "ink", "negative", "lines", "duo"};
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
        beats = strength >= 0.9f ? 4 : 3;
        hot = mine ? 0xFF7A2E : 0x5AA9FF;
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
