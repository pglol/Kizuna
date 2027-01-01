package net.pglol.katamod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.pglol.katamod.KataMod;
import org.joml.Matrix4f;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Smooth lettering, its corners a touch square, each letter with a soft shadow of its own (one sheet of both: tools/font/letters.py).
 * Sizes are the usual text's: seven to a capital. What it has no letter for is written the usual way.
 */
final class Letters {
    private Letters() {}

    private static final Identifier SHEET = Identifier.of(KataMod.ID, "textures/gui/letters.png");
    /** Of a unit of the sheet: so a capital's seven high, and its foot where the usual one's is. */
    private static final float K = 7.2f / 46.5f;
    private static final Map<Integer, float[]> AT = new HashMap<>(); // (which, how far on to the next)
    private static int pad, cols, w, h, up;
    private static float space;

    static {
        try (var in = new BufferedReader(new InputStreamReader(Letters.class.getResourceAsStream("/kata_letters.txt"), StandardCharsets.UTF_8))) {
            String[] a = in.readLine().trim().split(" ");
            pad = Integer.parseInt(a[1]);
            cols = Integer.parseInt(a[2]);
            w = Integer.parseInt(a[3]);
            h = Integer.parseInt(a[4]);
            up = Integer.parseInt(a[5]);
            space = Float.parseFloat(a[6]);
            int i = 0;
            for (String l; (l = in.readLine()) != null; ) if (!l.isBlank()) AT.put(Integer.parseInt(l.substring(0, l.indexOf(' '))), new float[] {i++, Float.parseFloat(l.substring(l.indexOf(' ') + 1).trim())});
        } catch (Exception e) {
            throw new IllegalStateException("The lettering (kata_letters.txt) can't be read", e);
        }
    }

    private static boolean has(String s) {
        return s.codePoints().allMatch(c -> c == ' ' || AT.containsKey(c));
    }

    static float width(String s) {
        if (!has(s)) return MinecraftClient.getInstance().textRenderer.getWidth(s);
        float x = 0;
        for (int i = 0; i < s.length(); i++) x += s.charAt(i) == ' ' ? space : AT.get((int) s.charAt(i))[1];
        return x * K;
    }

    /** All the shadow goes down first (`shade`), then the letters over it, so no letter's shadow lies on the one before it. */
    static void draw(DrawContext c, String s, float x, float y, int rgb, float a, boolean shade) {
        if (a < 0.01f || s.isEmpty()) return;
        if (!has(s)) {
            if (a > 0.04f && !shade) c.drawText(MinecraftClient.getInstance().textRenderer, s, Math.round(x), Math.round(y), Math.round(a * 255) << 24 | rgb, true);
            return;
        }
        c.draw();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, SHEET);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        Matrix4f m = c.getMatrices().peek().getPositionMatrix();
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        int rows = (AT.size() + cols - 1) / cols, col = Math.round(a * 255) << 24 | rgb & 0xFFFFFF;
        float across = w * cols, down = h * rows * 2, top = y + 7.2f - (pad + up) * K;
        boolean any = false;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == ' ') {
                x += space * K;
                continue;
            }
            float[] g = AT.get((int) s.charAt(i));
            int n = (int) g[0];
            float u = n % cols * w, v = (n / cols + (shade ? rows : 0)) * h, l = x - pad * K, r = l + w * K, f = top + h * K;
            b.vertex(m, l, top, 0).texture(u / across, v / down).color(col);
            b.vertex(m, l, f, 0).texture(u / across, (v + h) / down).color(col);
            b.vertex(m, r, f, 0).texture((u + w) / across, (v + h) / down).color(col);
            b.vertex(m, r, top, 0).texture((u + w) / across, v / down).color(col);
            x += g[1] * K;
            any = true;
        }
        if (any) BufferRenderer.drawWithGlobalProgram(b.end());
        RenderSystem.enableDepthTest();
    }
}
