package net.pglol.katamod.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.SkinTextures;
import net.pglol.katamod.wear.Baked;
import net.pglol.katamod.wear.Limb;
import net.pglol.katamod.wear.Persona;
import net.pglol.katamod.wear.Slot;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.client.Ui;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * On the way: the bus to school, from the moment the game starts until you're in the town. Whoever's playing sits by the aisle, in their own
 * skin, eating, asleep, boxing nobody or reading, something else each ride; the kid next to them is reading, the rest mess about, and now and then one goes tearing down the aisle. The sun comes
 * in low through the windows and slides over all of it as the trees go by. A ring and a thin bar in the middle, and no words.
 * It's drawn by itself, in flat coloured squares (a skin a pixel at a time), into a picture of its own: so it can be up before the game has
 * anything loaded, and can be faded off the world at the end of it.
 */
public final class BusRide {
    private BusRide() {}

    // ---- how far it's got ----

    private static float shown, goal;
    private static long lastBar, began;

    /** From the start again (setting off from the menu). */
    static void again() { shown = goal = 0; }

    static void reached(float k) { goal = Math.max(goal, k); }

    /** The whole screen of it: this much of it there (1 but for the end, as it gives way to the world). */
    public static void draw(DrawContext c, float alpha) { draw(c, alpha, true); }

    private static float going = 1;

    /** on: on the way somewhere (the ring, and how far); or not: only the bus, and the name over it. */
    static void draw(DrawContext c, float alpha, boolean on) {
        if (alpha <= .002f) return;
        long now = System.nanoTime();
        if (began == 0) began = now;
        float dt = lastBar == 0 ? 0 : Math.min(.1f, (now - lastBar) / 1e9f);
        lastBar = now;
        shown += (goal - shown) * (1 - (float) Math.exp(-dt * 4));
        float t = (now - began) / 1e9f;
        going += ((on ? 1 : 0) - going) * (1 - (float) Math.exp(-dt * 6));
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        c.draw();
        boolean there = false;
        try {
            picture(t);
            there = true;
        } catch (Throwable e) {
            if (!told) net.pglol.kata.KataCore.LOG.warn("The bus didn't come", e);
            told = true;
        }
        if (there) {
            sheet(c, scene, 0, 0, w, h, alpha, false);
            sheet(c, soft, 0, 0, w, h, alpha * .30f, true); // the light, spilling a little
        } else c.fill(0, 0, w, h, Ui.alpha(0x14151A, alpha));
        // Darker to the edges, and behind the ring.
        int dark = 0x07080C;
        c.fillGradient(0, 0, w, h / 3, Ui.alpha(dark, .42f * alpha), Ui.alpha(dark, 0));
        c.fillGradient(0, h * 3 / 5, w, h, Ui.alpha(dark, 0), Ui.alpha(dark, .6f * alpha));
        c.draw();
        // The name, faint, coming up slowly over the top of it.
        float named = MathHelper.clamp((t - .9f) / 2.6f, 0, 1), px = Math.max(1.5f, h / 130f) * (2.1f - 1.1f * going);
        int soft = Ui.alpha(0xF4EFE4, (.46f + .44f * (1 - going)) * named * named * (3 - 2 * named) * alpha);
        if (named > 0) Ui.batch(c, () -> net.pglol.kata.client.PixelFont.centered(c, "KATA", w / 2f, h * (.085f + .1f * (1 - going)), px, 4.2f, soft));
        c.draw();
        if (going > .01f) ring(w / 2f, h / 2f, Math.max(11, h * .05f), t, alpha * going);
        float in = Math.min(1, t / 1.2f);
        if (in < 1) c.fill(0, 0, w, h, Ui.alpha(0x000000, (1 - in) * (1 - in) * alpha));
    }

    private static boolean told;
    private static final boolean TIMED = Boolean.getBoolean("kata.bus.time");
    private static long spent, inBus, inPeople, squares;
    private static int frames;

    /** The ring and the bar under it. */
    private static void ring(float cx, float cy, float r, float t, float alpha) {
        begin();
        for (int i = 0; i < 40; i++) { // a soft dark behind them
            float a = i * MathHelper.TAU / 40, b = a + MathHelper.TAU / 40, far = r * 4.6f;
            p(cx, cy, 0x06070A, .46f * alpha); p(cx, cy, 0x06070A, .46f * alpha);
            p(cx + MathHelper.cos(b) * far, cy + MathHelper.sin(b) * far * .8f, 0x06070A, 0); p(cx + MathHelper.cos(a) * far, cy + MathHelper.sin(a) * far * .8f, 0x06070A, 0);
        }
        float wide = Math.max(.9f, r * .085f);
        arc(cx, cy, r, wide, 0, MathHelper.TAU, 0xF4EFE4, .17f * alpha, .17f * alpha);
        float turn = t * 3.1f + MathHelper.sin(t * 1.55f) * .8f, len = 2.3f + 1.2f * MathHelper.sin(t * 1.55f);
        arc(cx, cy, r, wide, turn - len, turn, 0xFBF6EA, 0, alpha);
        float hx = cx + MathHelper.cos(turn) * r, hy = cy + MathHelper.sin(turn) * r;
        for (int i = 0; i < 12; i++) { // (its head, round)
            float a = i * MathHelper.TAU / 12, b = a + MathHelper.TAU / 12;
            p(hx, hy, 0xFBF6EA, alpha); p(hx, hy, 0xFBF6EA, alpha);
            p(hx + MathHelper.cos(b) * wide, hy + MathHelper.sin(b) * wide, 0xFBF6EA, alpha); p(hx + MathHelper.cos(a) * wide, hy + MathHelper.sin(a) * wide, 0xFBF6EA, alpha);
        }
        float bw = r * 5.2f, y = cy + r * 1.95f, half = Math.max(.5f, r * .045f), x0 = cx - bw / 2;
        flat(x0, y - half, x0 + bw, y + half, 0xF4EFE4, .2f * alpha);
        flat(x0, y - half, x0 + bw * MathHelper.clamp(shown, 0, 1), y + half, 0xFBF6EA, alpha);
        end();
    }

    private static void flat(float x0, float y0, float x1, float y1, int rgb, float a) { p(x0, y0, rgb, a); p(x0, y1, rgb, a); p(x1, y1, rgb, a); p(x1, y0, rgb, a); }

    private static void arc(float cx, float cy, float r, float wide, float from, float to, int rgb, float a0, float a1) {
        int n = 56;
        float[] rs = {r - wide - .6f, r - wide, r + wide, r + wide + .6f}, k = {0, 1, 1, 0}; // (feathered, so it isn't jagged)
        for (int i = 0; i < n; i++) {
            float u = i / (float) n, v = (i + 1) / (float) n, a = from + (to - from) * u, b = from + (to - from) * v, p = a0 + (a1 - a0) * u * u, q = a0 + (a1 - a0) * v * v;
            for (int j = 0; j < 3; j++) {
                p(cx + MathHelper.cos(a) * rs[j], cy + MathHelper.sin(a) * rs[j], rgb, p * k[j]);
                p(cx + MathHelper.cos(b) * rs[j], cy + MathHelper.sin(b) * rs[j], rgb, q * k[j]);
                p(cx + MathHelper.cos(b) * rs[j + 1], cy + MathHelper.sin(b) * rs[j + 1], rgb, q * k[j + 1]);
                p(cx + MathHelper.cos(a) * rs[j + 1], cy + MathHelper.sin(a) * rs[j + 1], rgb, p * k[j + 1]);
            }
        }
    }

    // ---- getting it onto the screen ----

    private static SimpleFramebuffer scene, half, soft;
    private static BufferBuilder to;

    private static void begin() {
        RenderSystem.enableBlend();
        solid();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getRenderTypeGuiProgram); // (one of the few there are before anything's loaded)
        to = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
    }

    private static void end() {
        var b = to.endNullable();
        if (b != null) BufferRenderer.drawWithGlobalProgram(b);
    }

    private static void p(float x, float y, int rgb, float a) { to.vertex(x, y, 0).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (MathHelper.clamp(a, 0, 1) * 255)); }

    private static void sheet(DrawContext c, Framebuffer f, float x0, float y0, float x1, float y1, float a, boolean add) {
        RenderSystem.enableBlend();
        if (add) RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        else RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        RenderSystem.setShaderTexture(0, f.getColorAttachment());
        RenderSystem.setShaderColor(1, 1, 1, a);
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        b.vertex(x0, y0, 0).texture(0, 1);
        b.vertex(x0, y1, 0).texture(0, 0);
        b.vertex(x1, y1, 0).texture(1, 0);
        b.vertex(x1, y0, 0).texture(1, 1);
        BufferRenderer.drawWithGlobalProgram(b.end());
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
    }

    private static SimpleFramebuffer fit(SimpleFramebuffer f, int w, int h, boolean depth) {
        w = Math.max(2, w);
        h = Math.max(2, h);
        if (f == null) {
            f = new SimpleFramebuffer(w, h, depth, MinecraftClient.IS_SYSTEM_MAC);
            f.setTexFilter(9729);
        } else if (f.textureWidth != w || f.textureHeight != h) {
            f.resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
            f.setTexFilter(9729);
        }
        return f;
    }

    /** The bus itself, into its own picture. */
    private static void picture(float t) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int w = mc.getWindow().getFramebufferWidth(), h = mc.getWindow().getFramebufferHeight();
        if (w < 2 || h < 2) return;
        scene = fit(scene, w, h, true);
        half = fit(half, w / 4, h / 4, false);
        soft = fit(soft, w / 12, h / 12, false);
        skins(mc);
        long from = System.nanoTime();
        RenderSystem.backupProjectionMatrix();
        var mv = RenderSystem.getModelViewStack();
        mv.pushMatrix();
        mv.identity();
        RenderSystem.applyModelViewMatrix();
        try {
            scene.setClearColor(.75f, .87f, .92f, 1);
            scene.clear(MinecraftClient.IS_SYSTEM_MAC);
            scene.beginWrite(true);
            // The eye: across the aisle from you, sat down there, you and the window behind you in it; it rides over the road with everyone else.
            jolt = bump(t);
            float sway = MathHelper.sin(t * .9f) * .012f + MathHelper.sin(t * 2.1f) * .005f;
            eye.set(1.42f + sway, 1.34f + jolt * .35f, 1.95f);
            looks.set(-1.30f + sway * .5f, 1.02f + jolt * .2f, -.02f);
            // (never more across than this, however wide the screen: the back of the bus would be in it, where they come from and go to)
            wide = Math.min((float) Math.atan(Math.tan(Math.toRadians(23)) * w / h), (float) Math.toRadians(37.2));
            float high = 2 * (float) Math.atan(Math.tan(wide) * h / w);
            Matrix4f view = new Matrix4f().perspective(high, w / (float) h, .11f, 120)
                .rotateZ(sway * .35f).lookAt(eye.x, eye.y, eye.z, looks.x, looks.y, looks.z, 0, 1, 0);
            RenderSystem.setProjectionMatrix(view, VertexSorter.BY_DISTANCE);
            sides.set(view);
            begin();
            RenderSystem.depthMask(false);
            outside(t);
            end();
            begin();
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
            RenderSystem.depthMask(true);
            time = t;
            for (int i = 0; i < TREES.length; i++) TREES[i] = trees(i / 24f - 14);
            long q0 = System.nanoTime();
            bus();
            long q1 = System.nanoTime();
            people(t);
            if (TIMED) { inBus += q1 - q0; inPeople += System.nanoTime() - q1; }
            end();
            begin();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE, GlStateManager.SrcFactor.ZERO, GlStateManager.DstFactor.ONE);
            shafts(t);
            end();
            RenderSystem.depthMask(true);
            RenderSystem.disableDepthTest();
            if (TIMED && ++frames % 100 == 0) {
                net.pglol.kata.KataCore.LOG.info("The bus: {} ms a picture ({} the bus, {} who's on it), {} squares", String.format("%.2f", spent / 1e8), String.format("%.2f", inBus / 1e8), String.format("%.2f", inPeople / 1e8), squares / 400);
                spent = inBus = inPeople = squares = 0;
            }
            spent += System.nanoTime() - from;
            // And the light of it, blurred small.
            Matrix4f one = new Matrix4f().setOrtho(0, 1, 1, 0, -1, 1);
            RenderSystem.setProjectionMatrix(one, VertexSorter.BY_Z);
            half.beginWrite(true);
            sheet(null, scene, 0, 0, 1, 1, 1, false);
            soft.beginWrite(true);
            sheet(null, half, 0, 0, 1, 1, 1, false);
        } finally {
            mv.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            mc.getFramebuffer().beginWrite(true);
        }
    }

    // ---- the light ----

    private static final Vector3f eye = new Vector3f(), looks = new Vector3f();
    /** Half of how much can be seen across (radians). */
    private static float wide = 1;

    /** Any of somebody here, this far round them, could be in the picture. */
    private static boolean seen(float x, float z, float round) {
        float dx = x - eye.x, dz = z - eye.z, far = MathHelper.sqrt(dx * dx + dz * dz);
        if (far < round) return true;
        float off = Math.abs(MathHelper.wrapDegrees((float) Math.toDegrees(MathHelper.atan2(dz, dx) - MathHelper.atan2(looks.z - eye.z, looks.x - eye.x))));
        return Math.toRadians(off) < wide + Math.asin(Math.min(1, round / far));
    }
    private static float time, jolt;
    /** The sides of what can be seen, this picture. */
    private static final FrustumIntersection sides = new FrustumIntersection();

    private static boolean inView(float x, float y, float z, float round) { return sides.testSphere(x, y, z, round); }
    /** Half as wide as it is, its ceiling, its windows (from, to), how far apart its posts and seats are, and how fast it's going. */
    private static final float W = 2.45f, TOP = 2.72f, SILL = 1.02f, HEAD = 2.18f, BAY = 1.5f, FAST = 9.5f;
    private static final float SX = -.735f, SY = .50f, SZ = .458f;

    private static float hash(int n) {
        n = (n << 13) ^ n;
        return ((n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff) / 2147483647f;
    }

    private static float noise(float x) {
        int i = MathHelper.floor(x);
        float u = x - i;
        u = u * u * (3 - 2 * u);
        return hash(i) + (hash(i + 1) - hash(i)) * u;
    }

    private static float step(float a, float b, float x) { x = MathHelper.clamp((x - a) / (b - a), 0, 1); return x * x * (3 - 2 * x); }

    /** A bump in the road, now and then, and the engine under it all the time. */
    private static float bump(float t) { float u = t % 5.3f; return (u < .5f ? MathHelper.sin(u * 12.5f) * (float) Math.exp(-u * 7) * .05f : 0) + MathHelper.sin(t * 31) * .0016f + MathHelper.sin(t * 3.1f) * .004f; }

    /** How much sun gets here: in through a window, between the trees going by. */
    private static float sun(float x, float y, float z) {
        float k = (x + W) / -SX;
        if (k < 0) return 0;
        float hy = y + k * SY, hz = z + k * SZ, soften = .03f + k * .016f;
        float in = step(SILL - soften, SILL + soften, hy) * (1 - step(HEAD - soften, HEAD + soften, hy));
        if (in <= 0) return 0;
        float q = MathHelper.floorMod(hz + BAY / 2, BAY);
        in *= step(.09f - soften, .09f + soften, q) * (1 - step(BAY - .09f - soften, BAY - .09f + soften, q));
        return in * shade(hz);
    }

    /** What's going by between it and the sun. */
    private static float shade(float z) {
        // (worked out once a picture, all along the bus, and read off after that: it's asked for thousands of times)
        float q = (z + 14) * 24;
        int i = MathHelper.floor(q);
        if (i < 0 || i >= TREES.length - 1) return trees(z);
        return TREES[i] + (TREES[i + 1] - TREES[i]) * (q - i);
    }

    private static final float[] TREES = new float[24 * 26];

    private static float trees(float z) { float d = z + time * FAST; return step(.36f, .62f, noise(d * .21f) * .72f + noise(d * .83f + 40) * .28f); }

    private static int light(float x, float y, float z, float nx, float ny, float nz, int rgb) {
        float d = nx * SX + ny * SY + nz * SZ, s = d > 0 ? sun(x + nx * .01f, y + ny * .01f, z) * Math.min(1, d * 1.25f + .12f) : 0;
        // (the sky through the left windows mostly; less the further back and the lower down)
        float sky = .30f + .20f * Math.max(0, -nx) + .10f * Math.max(0, nx) + .13f * ny + .09f * Math.max(0, nz);
        sky *= (.62f + .38f * step(0, 1.5f, y)) * (1 - .05f * Math.max(0, -z - 1)) * (1 - .12f * step(-1.5f, 2, x));
        float r = (rgb >> 16 & 255) / 255f * (sky * .94f + s * 1.34f), g = (rgb >> 8 & 255) / 255f * (sky * 1.0f + s * .95f), b = (rgb & 255) / 255f * (sky * 1.13f + s * .55f);
        return tone(r) << 16 | tone(g) << 8 | tone(b);
    }

    /** However bright, as it's shown: straight up to .7, and softly to full after that. */
    private static final short[] TONES = new short[1024];
    static {
        for (int i = 0; i < TONES.length; i++) {
            float v = i / 400f;
            v = v < .7f ? v : .7f + .3f * (1 - (float) Math.exp(-(v - .7f) / .3f));
            TONES[i] = (short) (MathHelper.clamp(v, 0, 1) * 255);
        }
    }

    private static int tone(float v) { return v <= 0 ? 0 : TONES[Math.min(TONES.length - 1, (int) (v * 400 + .5f))]; }

    private static void v(float x, float y, float z, int rgb, float a) { squares++; to.vertex(x, y, z).color(a >= 1 ? 0xFF000000 | rgb : (int) (MathHelper.clamp(a, 0, 1) * 255) << 24 | rgb & 0xFFFFFF); }

    /** A flat piece (a corner, along, up), lit in squares this big. */
    private static void flat(float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, int rgb, float size) {
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, l = MathHelper.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-7f) return;
        nx /= l; ny /= l; nz /= l;
        if ((eye.x - x) * nx + (eye.y - y) * ny + (eye.z - z) * nz <= 0) return; // (its back)
        if (!inView(x + (ax + bx) / 2, y + (ay + by) / 2, z + (az + bz) / 2, MathHelper.sqrt((ax + bx) * (ax + bx) + (ay + by) * (ay + by) + (az + bz) * (az + bz)) / 2 + .02f)) return;
        int m = Math.max(1, MathHelper.ceil(MathHelper.sqrt(ax * ax + ay * ay + az * az) / size)), n = Math.max(1, MathHelper.ceil(MathHelper.sqrt(bx * bx + by * by + bz * bz) / size));
        int[] was = new int[n + 1], is = new int[n + 1];
        for (int i = 0; i <= m; i++) {
            float u = i / (float) m;
            for (int j = 0; j <= n; j++) {
                float w = j / (float) n;
                is[j] = light(x + ax * u + bx * w, y + ay * u + by * w, z + az * u + bz * w, nx, ny, nz, rgb);
            }
            if (i > 0) for (int j = 0; j < n; j++) {
                float u0 = (i - 1) / (float) m, w0 = j / (float) n, w1 = (j + 1) / (float) n;
                v(x + ax * u0 + bx * w0, y + ay * u0 + by * w0, z + az * u0 + bz * w0, was[j], 1);
                v(x + ax * u + bx * w0, y + ay * u + by * w0, z + az * u + bz * w0, is[j], 1);
                v(x + ax * u + bx * w1, y + ay * u + by * w1, z + az * u + bz * w1, is[j + 1], 1);
                v(x + ax * u0 + bx * w1, y + ay * u0 + by * w1, z + az * u0 + bz * w1, was[j + 1], 1);
            }
            int[] q = was; was = is; is = q;
        }
    }

    private static void box(float x0, float y0, float z0, float x1, float y1, float z1, int rgb, float size) {
        float w = x1 - x0, h = y1 - y0, d = z1 - z0;
        flat(x0, y0, z1, w, 0, 0, 0, h, 0, rgb, size);
        flat(x1, y0, z0, -w, 0, 0, 0, h, 0, rgb, size);
        flat(x1, y0, z1, 0, 0, -d, 0, h, 0, rgb, size);
        flat(x0, y0, z0, 0, 0, d, 0, h, 0, rgb, size);
        flat(x0, y1, z1, w, 0, 0, 0, 0, -d, rgb, size);
        flat(x0, y0, z0, w, 0, 0, 0, 0, d, rgb, size);
    }

    // ---- outside ----

    /** One thing going by: where it is now, and whether it's near enough to see. The same thing each time its number comes up. */
    private static void outside(float t) {
        float gone = t * FAST;
        for (int side : new int[] {-1, 1}) {
            float s = side;
            // The sky, paler down low.
            v(s * 60, 60, -110, 0x6FB6D6, 1); v(s * 60, 60, 110, 0x6FB6D6, 1); v(s * 60, 9, 110, 0xC6E6EA, 1); v(s * 60, 9, -110, 0xC6E6EA, 1);
            v(s * 60, 9, -110, 0xC6E6EA, 1); v(s * 60, 9, 110, 0xC6E6EA, 1); v(s * 60, -6, 110, 0xF3E9D2, 1); v(s * 60, -6, -110, 0xF3E9D2, 1);
            for (int i = 0; i < 7; i++) { // clouds, hardly moving
                float z = MathHelper.floorMod(i * 31 - gone * .15f, 210) - 105, y = 13 + hash(i + 5) * 13, l = 8 + hash(i + 9) * 11;
                for (int k = 0; k < 3; k++) wall(s * 58, y + k * 1.1f, z + k * 2.2f, l - k * 4.1f, 1.3f, 0xF7FAF8, .8f);
            }
            // The town, far off; houses; then what's along the road, each nearer and quicker.
            pass(gone, 7.5f, 82, 44, (n, z) -> { float h = 6 + hash(n * 7 + side) * 13; wall(s * 46, -2, z, 6.3f, h, mixed(0x93B4C2, 0xA9C3CB, hash(n * 3)), 1); for (int k = 0; k < 4; k++) wall(s * 45.9f, h * .3f + k * 2.2f - 1, z + .6f, 5.1f, .5f, 0xBBD2D8, .55f); });
            pass(gone, 11.5f, 60, 24, (n, z) -> {
                float h = 3.1f + hash(n * 5 + side) * 2.2f, l = 7.5f + hash(n * 11) * 2.4f;
                wall(s * 22, -1.5f, z, l, h + 1.5f, WALLS[Math.floorMod(n * 3 + side, WALLS.length)], 1);
                slope(s * 21.9f, h, z - .6f, l + 1.2f, 1.5f, ROOFS[Math.floorMod(n, ROOFS.length)]);
                for (int k = 0; k < 3; k++) { wall(s * 21.8f, 1.0f, z + .9f + k * l * .31f, 1.2f, 1.1f, 0x44525C, 1); wall(s * 21.7f, 1.55f, z + .9f + k * l * .31f, 1.2f, .5f, 0x9FC2CC, .8f); }
            });
            v(s * 20, -1.4f, -90, 0x8FA06A, 1); v(s * 20, -1.4f, 90, 0x8FA06A, 1); v(s * 3.4f, -1.0f, 90, 0x6E7076, 1); v(s * 3.4f, -1.0f, -90, 0x6E7076, 1);
            pass(gone, 6.2f, 34, 11, (n, z) -> {
                float y = 2.5f + hash(n * 13 + side) * 1.1f, r = 1.3f + hash(n * 17) * .7f;
                boolean pink = hash(n * 29 + side) < .3f;
                int c = pink ? 0xDCCBCB : 0x6E9457;
                smear(z, q -> wall(s * 10, -1.3f, q + .0f, .34f, y + 1, 0x5A4634, .34f));
                smear(z, q -> { wall(s * 9.9f, y - r * .6f, q - r, r * 2.1f, r * 1.25f, shade(c, .8f), .32f); wall(s * 9.8f, y, q - r * .8f, r * 1.8f, r * 1.3f, c, .32f); wall(s * 9.7f, y + r * .7f, q - r * .3f, r * 1.1f, r * .8f, shade(c, 1.18f), .32f); });
            });
            pass(gone, 2.2f, 26, 7, (n, z) -> smear(z, q -> wall(s * 6.4f, -1.2f, q, 2.25f, 1.05f + hash(n * 3) * .25f, shade(0x7F8D5C, .85f + .3f * hash(n)), .3f)));
            pass(gone, 13.5f, 28, 5, (n, z) -> {
                smear(z, q -> wall(s * 5.2f, -1.1f, q, .24f, 9, 0x8D8A84, .26f));
                smear(z, q -> wall(s * 5.2f, 3.9f, q - .8f, 1.9f, .14f, 0x77746F, .24f));
            });
            for (int k = 0; k < 3; k++) { // the wires between them, dipping
                float y = 3.95f - k * .32f;
                for (int i = -24; i < 24; i++) { float a = i * 1.1f, b = a + 1.1f; line(s * 5.2f, y - dip(a + gone), a, y - dip(b + gone), b); }
            }
        }
    }

    private static final int[] WALLS = {0xD9CFBC, 0xC9B79B, 0xB9C2BE, 0xCFA98C, 0xE3DCCB}, ROOFS = {0x55606B, 0x7A4B40, 0x4C5560, 0x6C5B52};

    private interface Thing { void at(int n, float z); }

    private interface Once { void at(float z); }

    private static void pass(float gone, float apart, float reach, float x, Thing what) {
        int first = MathHelper.ceil((gone - reach) / apart);
        for (int n = first; n * apart - gone < reach * .7f; n++) what.at(n, n * apart - gone);
    }

    /** As it's seen going by this close: drawn a few times over along the way it's going. */
    private static void smear(float z, Once what) { for (int i = 0; i < 5; i++) what.at(z - i * FAST * .0045f); }

    private static void wall(float x, float y, float z, float l, float h, int rgb, float a) { v(x, y, z, rgb, a); v(x, y, z + l, rgb, a); v(x, y + h, z + l, rgb, a); v(x, y + h, z, rgb, a); }

    private static void slope(float x, float y, float z, float l, float h, int rgb) { v(x, y, z, rgb, 1); v(x, y, z + l, rgb, 1); v(x, y + h, z + l - 1.3f, shade(rgb, 1.25f), 1); v(x, y + h, z + 1.3f, shade(rgb, 1.25f), 1); }

    private static float dip(float z) { float u = MathHelper.floorMod(z, 13.5f) / 13.5f; return 4 * u * (1 - u) * .55f; }

    private static void line(float x, float y0, float z0, float y1, float z1) { v(x, y0, z0, 0x4A4F55, .7f); v(x, y1, z1, 0x4A4F55, .7f); v(x, y1 + .035f, z1, 0x4A4F55, .7f); v(x, y0 + .035f, z0, 0x4A4F55, .7f); }

    private static int shade(int rgb, float k) { return Math.min(255, (int) ((rgb >> 16 & 255) * k)) << 16 | Math.min(255, (int) ((rgb >> 8 & 255) * k)) << 8 | Math.min(255, (int) ((rgb & 255) * k)); }

    private static int mixed(int a, int b, float k) { int out = 0; for (int s = 16; s >= 0; s -= 8) out |= (int) ((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * k) << s; return out; }

    // ---- the bus ----

    private static final int CREAM = 0xD8D0BC, GREEN = 0x5E7568, FLOOR = 0x6C655C, BLUE = 0x3F5F8C, BLUE2 = 0x35507A, STEEL = 0xB9BEC2, DARK = 0x3A3D42;
    private static final float BACK = -7.6f, FRONT = 3.4f;
    private static final int ROWS = 5;

    private static void bus() {
        float l = FRONT - BACK, y = jolt * .25f;
        for (int i = 0; i < 28; i++) flat(-W + i * W / 14, y, FRONT, W / 14, 0, 0, 0, 0, -l, i % 2 == 0 ? FLOOR : shade(FLOOR, .88f), .17f); // ribbed
        flat(-W, TOP, BACK, 2 * W, 0, 0, 0, 0, l, 0xC9C5B8, .5f);
        for (int s = -1; s <= 1; s += 2) {
            // (each piece of the side has its face to the inside)
            side(s, 0, .55f, GREEN); side(s, .55f, .60f, STEEL); side(s, .60f, SILL, CREAM); side(s, HEAD, TOP, CREAM);
            for (float z = BACK; z < FRONT; z += BAY) { // (posts where the light's sums have them)
                float c = Math.round(z / BAY) * BAY + BAY / 2;
                box(s * W - .05f, SILL, c - .09f, s * W + .05f, HEAD, c + .09f, CREAM, .3f);
                box(s * W - .03f, SILL + .72f, c - BAY + .09f, s * W + .03f, SILL + .76f, c - .09f, DARK, .8f); // the sash
            }
            box(s * W - .07f, SILL - .05f, BACK, s * W + .07f, SILL, FRONT, STEEL, .5f);
            // The rack, and its rails; a bag or two up there.
            for (float q : new float[] {1.92f, 2.12f, 2.32f}) box(s * q - .014f, 2.24f, BACK, s * q + .014f, 2.27f, FRONT, STEEL, .6f);
            for (int i = 0; i < 4; i++) if (hash(i * 3 + s) > .3f) box(s * 2.12f - .2f, 2.27f, -5.6f + i * 1.7f, s * 2.12f + .2f, 2.53f, -5.1f + i * 1.7f, new int[] {0x8C3B34, 0x3E5347, 0xB08D4B, 0x3A4663}[i], .25f);
            // The rail over the aisle, and the straps swinging from it.
            box(s * .62f - .016f, 2.36f, BACK, s * .62f + .016f, 2.39f, FRONT, STEEL, .6f);
            for (int i = 0; i < 9; i++) strap(s * .62f, 2.36f, 1.35f - i * .75f, MathHelper.sin(time * 2.3f + i * .55f) * .09f + jolt * 2);
        }
        for (int i = 0; i < 6; i++) box(-.28f, TOP - .03f, 2.2f - i * 1.7f, .28f, TOP, 3.1f - i * 1.7f, 0xF1ECDC, .9f); // lamps
        // The back, its window.
        flat(-W, 0, BACK, 2 * W, 0, 0, 0, SILL, 0, GREEN, .3f);
        flat(-W, HEAD, BACK, 2 * W, 0, 0, 0, TOP - HEAD, 0, CREAM, .3f);
        for (float x : new float[] {-W, -.08f, W - .3f}) flat(x, SILL, BACK, x == -.08f ? .16f : .3f, 0, 0, 0, HEAD - SILL, 0, CREAM, .3f);
        for (int r = -1; r < ROWS; r++) for (int s = -1; s <= 1; s += 2) {
            if (r < 0 && s > 0) continue; // (that one's where it's seen from)
            float z = -r * BAY, c = s * 1.45f, f = .94f;
            box(c - f, .27f + y, z - .28f, c + f, .41f + y, z + .32f, BLUE, .16f);
            box(c - f, .41f + y, z - .42f, c + f, 1.10f + y, z - .28f, BLUE2, .16f);
            box(c - f, 1.10f + y, z - .44f, c + f, 1.15f + y, z - .26f, STEEL, .3f);
            for (float q : new float[] {c - f + .08f, c + f - .14f}) box(q, 0, z - .2f, q + .06f, .27f + y, z + .2f, DARK, .4f);
            if (r % 2 == 0) box(s * .56f - .02f, 1.1f, z - .37f, s * .56f + .02f, 2.72f, z - .33f, STEEL, .25f); // something to hold on to
        }
    }

    private static void side(int s, float y0, float y1, int rgb) {
        float l = FRONT - BACK;
        if (s < 0) flat(-W, y0, FRONT, 0, 0, -l, 0, y1 - y0, 0, rgb, .2f);
        else flat(W, y0, BACK, 0, 0, l, 0, y1 - y0, 0, rgb, .2f);
    }

    private static void strap(float x, float y, float z, float lean) {
        float dx = MathHelper.sin(lean) * .3f, y1 = y - MathHelper.cos(lean) * .3f, w = .014f;
        int c = light(x, y, z, 0, 0, 1, 0xD8D2C2), d = light(x, y1, z, 0, 0, 1, 0xE9E4D6);
        v(x - w, y, z, c, 1); v(x + w, y, z, c, 1); v(x + dx + w, y1, z, c, 1); v(x + dx - w, y1, z, c, 1);
        float r = .065f, cx = x + dx * 1.2f, cy = y1 - r;
        for (int i = 0; i < 8; i++) {
            float a = i * MathHelper.TAU / 8, b = a + MathHelper.TAU / 8, q = r - .018f;
            v(cx + MathHelper.cos(a) * r, cy + MathHelper.sin(a) * r, z, d, 1); v(cx + MathHelper.cos(b) * r, cy + MathHelper.sin(b) * r, z, d, 1);
            v(cx + MathHelper.cos(b) * q, cy + MathHelper.sin(b) * q, z, d, 1); v(cx + MathHelper.cos(a) * q, cy + MathHelper.sin(a) * q, z, d, 1);
        }
    }

    /** The sun in the air: a leaf of it from each window, down across the bus. */
    private static void shafts(float t) {
        float far = 3.1f;
        for (int b = 2; b >= -5; b--) for (int k = 0; k < 4; k++) {
            float z0 = b * BAY - BAY / 2 + .12f + k * (BAY - .24f) / 3, a = .035f * shade(z0);
            if (a < .004f) continue;
            float dx = -SX * far, dy = -SY * far, dz = -SZ * far;
            v(-W, HEAD, z0, 0xFFD79A, a); v(-W, SILL, z0, 0xFFD79A, a); v(-W + dx, SILL + dy, z0 + dz, 0xFFC27A, 0); v(-W + dx, HEAD + dy, z0 + dz, 0xFFC27A, 0);
        }
        for (int i = 0; i < 46; i++) { // dust in it
            float x = -W + hash(i * 3) * 3.4f + MathHelper.sin(t * .3f + i) * .1f, y = .5f + MathHelper.floorMod(hash(i * 5) * 1.9f + t * .03f * (1 + hash(i)), 1.9f), z = 1.9f - hash(i * 7) * 6 + MathHelper.sin(t * .23f + i * 2) * .15f, a = sun(x, y, z) * .6f, r = .006f;
            if (a > .02f) { v(x - r, y - r, z, 0xFFE2B0, a); v(x + r, y - r, z, 0xFFE2B0, a); v(x + r, y + r, z, 0xFFE2B0, a); v(x - r, y + r, z, 0xFFE2B0, a); }
        }
    }

    // ---- who's on it ----

    private static final class Skin {
        int[] px = new int[64 * 64];
        boolean slim;
        /** How many squares to a pixel of it; and what they have on and how their hair is, if they're a character. */
        int fine = 1;
        Baked worn;
        final Map<Baked.Mesh, int[]> flat = new java.util.IdentityHashMap<>();
    }

    private static Skin mine;
    /**
     * The others: characters as well, every one in some version of the uniform. Skin, height; eyes, their colour, brows, mouth, mark; hair, its
     * colour, a second one in it (-1 none) and where; then what they've on.
     */
    private record Kid(int skin, int[] face, String hair, int colour, int tip, int dye, String... on) { }

    private static final Kid[] KIDS = {
        new Kid(1, new int[] {2, 1, 1, 0, 0}, "two_block", 1, -1, 0, "school_shirt:0", "school_tie:0", "school_blazer_open:0", "school_trousers:2", "loafers:0"),
        new Kid(0, new int[] {5, 2, 2, 1, 2}, "half_up_ribbon", 3, -1, 0, "school_sailor_winter:0", "pleated_skirt:0", "school_socks_knee:0", "loafers:0"),
        new Kid(6, new int[] {1, 0, 0, 2, 0}, "locs_shoulder_thin", 0, -1, 0, "school_shirt:0", "school_tie_loose:1", "school_blazer:0", "school_trousers:1", "loafers:0"),
        new Kid(4, new int[] {3, 1, 1, 1, 1}, "twist_out", 2, -1, 0, "school_shirt:0", "school_bow:0", "school_cardigan:0", "school_skirt_check:0", "school_socks_knee:0", "loafers:0"),
        new Kid(2, new int[] {4, 3, 2, 0, 6}, "wild_spikes", 0, 11, 1, "gakuran:0", "school_trousers:0", "school_trainers:0"),
        new Kid(0, new int[] {6, 5, 1, 1, 0}, "slanted_bob", 6, -1, 0, "school_shirt:0", "school_ribbon:1", "school_jumper:0", "school_skirt_check:2", "school_socks_crew:0", "loafers:0"),
        new Kid(5, new int[] {0, 0, 1, 2, 0}, "taper_curls", 0, -1, 0, "school_shirt:1", "school_tie:1", "school_vest:1", "school_trousers:2", "loafers:0"),
        new Kid(1, new int[] {7, 6, 0, 0, 3}, "low_twin_tails", 0, -1, 0, "school_sailor_winter:2", "pleated_skirt:2", "school_socks_loose:0", "loafers:0"),
        new Kid(3, new int[] {2, 2, 2, 1, 0}, "curly_mop", 4, -1, 0, "school_shirt:0", "school_tie:2", "school_blazer:3", "school_trousers:3", "loafers:0"),
        new Kid(1, new int[] {8, 4, 1, 0, 0}, "hime_cut", 12, -1, 0, "school_shirt:0", "school_bow:1", "school_blazer:0", "school_skirt_check:1", "school_socks_knee:0", "loafers:0"),
        new Kid(0, new int[] {3, 6, 0, 2, 7}, "swept_back_spikes", 9, -1, 0, "school_gakuran_hoodie:0", "school_trousers:0", "school_trainers:0"),
        new Kid(7, new int[] {5, 0, 1, 1, 0}, "braids_pony", 0, -1, 0, "school_shirt:0", "school_ribbon:0", "school_blazer_open:0", "pleated_skirt:1", "school_socks_knee:0", "loafers:0"),
        new Kid(2, new int[] {1, 1, 2, 0, 0}, "middle_part", 2, -1, 0, "gakuran:1", "school_trousers:1", "loafers:0"),
        new Kid(1, new int[] {4, 2, 0, 1, 1}, "twin_braids", 10, -1, 0, "school_shirt:2", "school_bow:3", "school_vest:3", "school_skirt_check:3", "school_socks_crew:0", "loafers:0"),
        new Kid(5, new int[] {6, 1, 2, 0, 0}, "flat_top_low", 0, -1, 0, "school_shirt:0", "school_cardigan:2", "school_trousers:0", "school_trainers:0"),
        new Kid(0, new int[] {0, 5, 1, 2, 0}, "bob", 14, -1, 0, "school_sailor_winter:1", "pleated_skirt:2", "school_tights:0", "loafers:0"),
        new Kid(3, new int[] {7, 2, 1, 0, 0}, "high_ponytail", 1, 13, 1, "school_shirt:0", "school_tie:0", "school_jumper:3", "pleated_skirt:0", "school_socks_knee:0", "loafers:0"),
        new Kid(1, new int[] {2, 0, 0, 1, 0}, "wolf_tail_short", 0, -1, 0, "school_shirt:1", "school_scarf:0", "school_blazer:1", "school_trousers:2", "loafers:0"),
    };
    private static final Skin[] kids = new Skin[KIDS.length];
    private static List<CompletableFuture<Skin>> coming;

    /** Dressed, all of them, out of the way of the picture; the first few are the ones nearest. */
    private static void boarding() {
        coming = new java.util.ArrayList<>();
        for (int i = 0; i < KIDS.length; i++) {
            Kid k = KIDS[i];
            coming.add(CompletableFuture.supplyAsync(() -> {
                Persona p = new Persona();
                p.skin = k.skin;
                p.face = k.face[0]; p.eyes = k.face[1]; p.brows = k.face[2]; p.mouth = k.face[3]; p.mark = k.face[4];
                p.hair = k.hair; p.hairColour = k.colour; p.tip = k.tip; p.dye = k.dye;
                for (String o : k.on) p.wear(o.substring(0, o.indexOf(':')), Integer.parseInt(o.substring(o.indexOf(':') + 1)));
                return made(p);
            }));
        }
    }

    private static void seated() {
        if (coming == null) return;
        boolean all = true;
        long till = System.nanoTime() + 2_500_000_000L;
        for (int i = 0; i < coming.size(); i++) {
            try { // (waited for, as you are: nobody's suddenly in a seat)
                if (kids[i] == null) kids[i] = coming.get(i).get(Math.max(1, till - System.nanoTime()), java.util.concurrent.TimeUnit.NANOSECONDS);
            } catch (java.util.concurrent.TimeoutException e) {
                all = false;
            } catch (Exception e) {
                if (!told) net.pglol.kata.KataCore.LOG.warn("One of the kids missed the bus", e);
                told = true;
            }
        }
        if (all) coming = null;
    }
    private static CompletableFuture<SkinTextures> asked;
    private static boolean looked, own;
    private static CompletableFuture<Skin> dressing;

    private static Path who() { return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("kizuna").resolve("bus_character.json"); }

    /** The character you're playing now: it's them on the bus, from here on and the next time the game's opened. */
    static void riding(String json) {
        try {
            Files.createDirectories(who().getParent());
            Files.writeString(who(), json);
        } catch (Exception ignored) {
        }
        dressing = CompletableFuture.supplyAsync(() -> dressed(json));
    }

    private static Skin made(Persona p) {
        Skin s = new Skin();
        s.worn = new Baked(p.paint());
        s.px = s.worn.skin;
        s.fine = 2;
        s.slim = true;
        return s;
    }

    private static Skin dressed(String json) {
        try {
            Persona p = new com.google.gson.Gson().fromJson(json, Persona.class);
            p.having.clear(); // (what the story has them carrying stays with the story)
            p.wearing.remove(Slot.BAG); // (theirs is on the floor, or open on their lap)
            return made(p);
        } catch (Throwable e) {
            net.pglol.kata.KataCore.LOG.warn("Couldn't put your character on the bus", e);
            return null;
        }
    }
    private static long tried;

    private static Path kept() { return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("kizuna").resolve("bus_skin.png"); }

    private static Skin read(NativeImage im) {
        Skin s = new Skin();
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
            int c = im.getColor(x * im.getWidth() / 64, Math.min(im.getHeight() - 1, y * im.getWidth() / 64));
            s.px[y * 64 + x] = c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255;
        }
        s.slim = s.px[20 * 64 + 54] >>> 24 == 0;
        return s;
    }

    private static Skin stock(MinecraftClient mc, String name) {
        try (var in = mc.getDefaultResourcePack().open(ResourceType.CLIENT_RESOURCES, Identifier.ofVanilla("textures/entity/player/slim/" + name + ".png")).get(); var im = NativeImage.read(in)) {
            return read(im);
        } catch (Exception e) {
            return null;
        }
    }

    /** Whoever's playing, in their own skin: the one from last time till it's been fetched. */
    private static void skins(MinecraftClient mc) {
        if (!looked) {
            looked = true;
            try {
                if (dressing == null && Files.exists(who())) {
                    String json = Files.readString(who());
                    dressing = CompletableFuture.supplyAsync(() -> dressed(json));
                }
            } catch (Exception ignored) {
            }
            try {
                if (Files.exists(kept())) try (var in = Files.newInputStream(kept()); var im = NativeImage.read(in)) { mine = read(im); }
            } catch (Exception ignored) {
            }
            boarding();
            if (mine == null) mine = stock(mc, "steve");
        }
        seated();
        if (dressing != null) try { // (waited for, the first time: never somebody else in the seat and then you)
            Skin s = mine != null && mine.worn != null && !dressing.isDone() ? null : dressing.get(3, java.util.concurrent.TimeUnit.SECONDS);
            if (s != null) mine = s;
            if (dressing.isDone()) dressing = null;
        } catch (Exception e) {
            dressing = null;
        }
        if (mine != null && mine.worn != null) return;
        long now = System.nanoTime();
        if (own || now - tried < 400_000_000L) return;
        tried = now;
        try {
            if (asked == null) { if (mc.getSkinProvider() != null) asked = mc.getSkinProvider().fetchSkinTextures(mc.getGameProfile()); return; }
            if (!asked.isDone()) return;
            SkinTextures s = asked.getNow(null);
            if (s == null) { own = true; return; }
            var tex = mc.getTextureManager().getOrDefault(s.texture(), null);
            NativeImage im;
            if (tex != null) {
                tex.bindTexture();
                int w = com.mojang.blaze3d.platform.GlStateManager._getTexLevelParameter(3553, 0, 4096), h = com.mojang.blaze3d.platform.GlStateManager._getTexLevelParameter(3553, 0, 4097);
                if (w < 64 || h < 64) return; // (not here yet)
                im = new NativeImage(w, h, false);
                im.loadFromTextureImage(0, false);
            } else try (var in = mc.getDefaultResourcePack().open(ResourceType.CLIENT_RESOURCES, s.texture()).get()) { im = NativeImage.read(in); }
            try (im) {
                Skin got = read(im);
                boolean any = false;
                for (int i = 0; i < 64 * 16; i++) any |= got.px[i] >>> 24 > 40;
                if (!any) return;
                got.slim = s.model() == SkinTextures.Model.SLIM;
                mine = got;
                own = true;
                Files.createDirectories(kept().getParent());
                im.writeTo(kept());
            }
        } catch (Throwable e) {
            if (now - began > 20_000_000_000L) own = true;
        }
    }

    /** One somebody: everything's turned from here. Angles in degrees: lean (+ forward), twist, tilt; the head's nod, turn and tilt; each arm
     *  and leg its swing (+ forward and up), out to the side, and bend; an arm, how far it's turned in across them first. */
    private static final class Pose {
        /** How shut their eyes are: 0 open, 1 half, 2 shut. */
        int lids;
        float lean, twist, tilt, nod, turn, cock;
        final float[] ra = new float[8], la = new float[8], rl = new float[3], ll = new float[3];

        Pose arms(float a, float out, float bend) { ra[0] = la[0] = a; ra[1] = la[1] = out; ra[2] = la[2] = bend; return this; }
        Pose legs(float a, float out, float bend) { rl[0] = ll[0] = a; rl[1] = ll[1] = out; rl[2] = ll[2] = bend; return this; }
    }

    private static final float RAD = MathHelper.PI / 180;

    private static void people(float t) {
        float hip = .41f + .12f + jolt * .25f;
        // Whoever's playing, at whatever it is this time; and the one by the window, with a comic, or nosy about yours.
        int doing = doing();
        me(doing, t, hip);
        Pose r = new Pose().arms(46, -6, 58).legs(84, 4, 80);
        float peek = doing == READS ? 1 - step(5, 6, t % 11) * (1 - step(8.4f, 9.4f, t % 11)) : doing == CHIPS ? step(3, 3.7f, t % 9) * (1 - step(5.5f, 6.2f, t % 9)) : doing == JABS ? step(6.2f, 6.8f, t % 9) * (1 - step(8, 8.7f, t % 9)) : 0;
        r.lean = -5;
        r.nod = (doing == READS ? 5 + 13 * peek : 27 - 18 * peek) + MathHelper.sin(t * .5f) * 2 + jolt * 130;
        r.turn = MathHelper.sin(t * .6f) * 5 * (1 - peek) + 38 * peek - (doing == READS ? 24 * (1 - peek) : 0);
        if (doing == READS) { reach(r, -1, -2.2f, 2.3f, 5.4f); reach(r, 1, 2.3f, 2.1f, 5.3f); }
        Matrix4f comic = book(t + 3);
        if (doing != READS) holds(r, comic, t + 3);
        Matrix4f at = person(kids[0], -1.93f, hip - .02f, -.05f, .052f, r, true);
        if (doing != READS) paper(at.mul(comic), t + 3, 0xC4573F);
        int n = 1;
        for (int row = 1; row < ROWS; row++) for (int s = -1; s <= 1; s += 2) for (int seat = 0; seat < 2; seat++) {
            int id = row * 7 + (s + 1) * 3 + seat * 5;
            if (hash(id * 13) < (row == 1 ? .0f : .22f)) continue;
            sitting(id, n++, s * (seat == 0 ? .99f : 1.91f), hip - .02f, -row * BAY - .05f, t, seat == 0 ? s : -s, false);
        }
        // (and the two sat in front of you; nobody in those across from you: that's where it's seen from)
        sitting(40, 16, -.99f, hip - .02f, BAY - .05f, t, -1, true);
        sitting(43, 17, -1.91f, hip - .02f, BAY - .05f, t, 1, true);
        runners(t);
        for (float[] q : zs) z(q);
        zs.clear();
    }

    // ---- what you do on the way ----

    private static final int CHIPS = 0, SLEEPS = 1, JABS = 2, READS = 3, WAYS = 4;
    private static int doing = -1;

    private static Path last() { return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("kizuna").resolve("bus_last.txt"); }

    /** Something else each ride: never what it was the last time. (-Dkata.bus=0..3: that one.) */
    private static int doing() {
        if (doing >= 0) return doing;
        int was = -1;
        try {
            if (Files.exists(last())) was = Integer.parseInt(Files.readString(last()).trim());
        } catch (Exception ignored) {
        }
        doing = Integer.getInteger("kata.bus", -1);
        if (doing < 0 || doing >= WAYS) {
            java.util.Random q = new java.util.Random();
            do doing = q.nextInt(WAYS); while (doing == was);
        }
        try {
            Files.createDirectories(last().getParent());
            Files.writeString(last(), "" + doing);
        } catch (Exception ignored) {
        }
        return doing;
    }

    /** Another ride: it comes up out of the dark again, and you're at something else. */
    static void another() {
        doing = -1;
        began = 0;
        again();
    }

    private static void me(int doing, float t, float hip) {
        float x = -.97f, z = -.05f, px = .0586f, road = jolt * 170;
        Pose p = new Pose().arms(24, 6, 62).legs(80, 9, 72);
        p.lean = -11 + jolt * 30;
        p.rl[1] = 13;
        switch (doing) {
            case CHIPS -> {
                // A bag in the left hand; the right goes in, has a feel about, comes up with one, and it's gone in two bites.
                float u = t % 3.4f, in = step(.15f, .6f, u) * (1 - step(1.15f, 1.3f, u)), up = step(1.2f, 1.75f, u) * (1 - step(2.25f, 2.8f, u)), chew = u > 1.95f || u < .5f ? 1 : 0;
                float look = step(6, 7, t % 13) * (1 - step(10, 11, t % 13));
                p.nod = 15 - 10 * look + 7 * in - 4 * up + chew * 2.6f * MathHelper.sin(t * 15) + road;
                p.turn = -34 * look * (1 - in) + 5 * MathHelper.sin(t * .4f) + 9 * in;
                p.cock = 3;
                float bx = 2.2f, by = 3.6f + .35f * MathHelper.sin(t * 1.3f) + in * .5f, bz = 8.6f;
                reach(p, 1, bx + 1.6f, by, bz - .2f);
                Vector3f m = mouth(p);
                float ix = bx - .5f + .5f * MathHelper.sin(t * 13) * in, iy = by + 2.6f - .9f * in + .35f * MathHelper.sin(t * 17) * in, rx = -3.4f, ry = 4.6f, rz = 7.6f;
                float hx = rx + (ix - rx) * in, hy = ry + (iy - ry) * in + 1.6f * 4 * in * (1 - in), hz = rz + (bz - .4f - rz) * in;
                reach(p, -1, hx + (m.x - .7f - hx) * up, hy + (m.y - .6f - hy) * up, hz + (m.z + .7f - hz) * up + 1.2f * 4 * up * (1 - up));
                Matrix4f body = person(mine, x, hip, z, px, p, true), bag = new Matrix4f(body).translate(bx, by, bz).rotateX(-16 * RAD).rotateZ(4 * RAD);
                block(bag, -2.7f, -3.4f, -1.1f, 5.4f, 6.0f, 2.2f, 0xC23B2E);
                block(bag, -2.75f, -1.8f, -1.15f, 5.5f, 2.1f, 2.3f, 0xF0D27A);
                block(bag, -1.0f, -1.3f, 1.15f, 2.0f, 1.1f, .08f, 0xC9852F);
                block(bag, -2.6f, 2.6f, .85f, 5.2f, .8f, .25f, 0xD9DCE0); // (its mouth, torn open)
                block(bag, -2.6f, 2.6f, -1.1f, 5.2f, 1.0f, .25f, 0xD9DCE0);
                block(bag, -2.4f, 2.55f, -.85f, 4.8f, .1f, 1.7f, 0x5A4220);
                if (u > 1.1f && u < 2.12f) block(new Matrix4f(hands[0]).translate(.4f, -6.3f, .6f).scale(1, 1 / LONG, 1).rotateZ(.5f), -1.0f, -.9f, 0, u < 1.9f ? 2.0f : 1.1f, 1.7f, .35f, 0xEBC05A);
            }
            case SLEEPS -> {
                // Gone. The head sinks and sinks, over towards the window; a bump has it up again, for about as long as it takes to look round.
                float u = t % 10.6f, far = step(.9f, 6.5f, u), wake = (1 - step(.05f, .9f, u)) * (t > 10 ? 1 : 0), breath = MathHelper.sin(t * 1.25f);
                far = Math.max(far, t < 10 ? .7f : 0);
                float roll = MathHelper.sin(t * .8f) * 2;
                p.lean = -14 + 1.3f * breath + jolt * 40;
                p.nod = 12 + 24 * far - 14 * wake + 1.4f * breath + road * .8f;
                p.cock = 4 + 15 * far + roll;
                p.tilt = 5 * far + roll * .3f;
                p.turn = -8 * far + 26 * wake * MathHelper.sin(u * 5);
                // Hands fallen in the lap, one over the other, riding up and down with it.
                reach(p, -1, -1.6f, 2.6f + .25f * breath, 5.6f);
                reach(p, 1, 1.9f, 2.0f + .25f * breath, 5.2f);
                p.rl[1] = 16; p.ll[1] = 15;
                p.lids = wake > .3f ? 0 : wake > .08f ? 1 : 2;
                snore(person(mine, x, hip - .012f, z, px, p, true), p, t, 1 - step(.02f, .2f, wake));
            }
            case JABS -> {
                swing = 30;
                // Up off the back of the seat, hands up, at nobody: one, one-two, a slip, one-two again; and a breather.
                float u = t % 6.4f, rest = step(4.9f, 5.4f, u) * (1 - step(6f, 6.4f, u)), slip = blip(u, 2.35f, .26f) - blip(u, 2.95f, .26f);
                float l = Math.max(Math.max(blip(u, .5f, .15f), blip(u, 1.35f, .15f)), Math.max(blip(u, 3.5f, .14f), blip(u, 3.85f, .14f))), q = Math.max(blip(u, 1.63f, .17f), blip(u, 4.16f, .18f)), bob = MathHelper.sin(t * 6.4f) * (1 - rest);
                p.lean = 3 + 5 * Math.max(l, q) + bob * .8f - 10 * rest;
                p.twist = (16 * q - 11 * l) * 1;
                p.tilt = 9 * slip + bob * 1.2f;
                p.nod = 9 + 2 * bob - 2 * rest + road * .5f;
                p.turn = -p.twist * .8f + 14 * rest * MathHelper.sin(t * 2);
                float low = 4.2f * rest, sh = .35f * bob;
                reach(p, 1, 4.1f - 2.9f * l, 11.0f + .9f * l - low + sh, 8.6f + 3.9f * l);
                reach(p, -1, -3.8f + 2.8f * q, 10.6f + 1.2f * q - low - sh, 8.0f + 4.5f * q);
                p.ll[0] = 78 + 3 * bob;
                swing = 48;
                person(mine, x, hip + .004f * bob, z, px, p, true);
            }
            default -> {
                // A book, held open low in front; the eyes along the lines and down the page, and then over it goes.
                float down = (t % 6.5f) / 6.5f, line = (t * .55f) % 1;
                p.lean = -6 + jolt * 30;
                p.nod = 27 + 6 * down + road * .5f;
                p.turn = (line < .85f ? 4 - line / .85f * 8 : -4 + (line - .85f) / .15f * 8);
                p.cock = 1.5f * MathHelper.sin(t * .5f);
                Matrix4f book = book(t);
                holds(p, book, t);
                Matrix4f body = person(mine, x, hip, z, px, p, true);
                paper(new Matrix4f(body).mul(book), t, 0x2F5570);
            }
        }
    }

    // ---- asleep ----

    /** The Zs in the air this picture: where, how big, how much of each there is, how it's leant. */
    private static final List<float[]> zs = new java.util.ArrayList<>();
    /** How long each is on its way up (seconds), and how many of them are at once. */
    private static final float DRIFT = 4.8f;
    private static final int OUT = 3;

    /** Small Zs out of their mouth, one after another: slowly up, a little from side to side, growing, and gone. */
    private static void snore(Matrix4f body, Pose p, float t, float much) {
        if (much <= 0) return;
        Vector3f m = body.transformPosition(mouth(p).add(0, 0, .5f));
        for (int i = 0; i < OUT; i++) {
            float k = (t / DRIFT + i / (float) OUT) % 1, side = MathHelper.sin(t * 1.1f + i * 2.1f) * .035f * k;
            // (out in front of them and towards whoever's looking, clear of any amount of hair, and only then up)
            float out = .10f + .30f * (float) Math.sqrt(k), dx = eye.x - m.x, dz = eye.z - m.z, l = MathHelper.sqrt(dx * dx + dz * dz);
            zs.add(new float[] {m.x + dx / l * out + side, m.y - .02f + .44f * k * k + .08f * k, m.z + dz / l * out * .7f + .05f + .20f * k, .020f + .036f * (float) Math.sqrt(k), much * step(0, .12f, k) * (1 - step(.68f, 1, k)) * .95f, MathHelper.sin(t * .9f + i * 1.7f) * .22f});
        }
    }

    /** One of them, turned to whoever's looking: a bar, three squares down across, and a bar; a darker one just behind it, or it's lost against a window. */
    private static void z(float[] q) {
        if (q[4] <= .01f) return;
        Vector3f f = new Vector3f(eye.x - q[0], eye.y - q[1], eye.z - q[2]).normalize(), a = new Vector3f(f.z, 0, -f.x).normalize(), b = new Vector3f(f).cross(a);
        float c = MathHelper.cos(q[5]), n = MathHelper.sin(q[5]), w = q[3] / 2.5f;
        Vector3f across = new Vector3f(a).mul(c).add(new Vector3f(b).mul(n)).mul(w), up = new Vector3f(b).mul(c).sub(new Vector3f(a).mul(n)).mul(w);
        for (int back = 1; back >= 0; back--) {
            Vector3f o = new Vector3f(q[0], q[1], q[2]).sub(new Vector3f(f).mul(.006f * back));
            int rgb = back == 1 ? 0x2A3348 : 0xF6F3EA;
            float g = back * .42f, alpha = back == 1 ? q[4] * .7f : q[4];
            bar(o, across, up, -2.5f - g, 1.5f - g, 2.5f + g, 2.5f + g, rgb, alpha);
            for (int i = -1; i <= 1; i++) bar(o, across, up, i - .5f - g, i - .5f, i + .5f + g, i + .5f, rgb, alpha);
            bar(o, across, up, -2.5f - g, -2.5f - g, 2.5f + g, -1.5f + g, rgb, alpha);
        }
    }

    private static void bar(Vector3f o, Vector3f a, Vector3f b, float x0, float y0, float x1, float y1, int rgb, float alpha) {
        v(o.x + a.x * x0 + b.x * y1, o.y + a.y * x0 + b.y * y1, o.z + a.z * x0 + b.z * y1, rgb, alpha);
        v(o.x + a.x * x0 + b.x * y0, o.y + a.y * x0 + b.y * y0, o.z + a.z * x0 + b.z * y0, rgb, alpha);
        v(o.x + a.x * x1 + b.x * y0, o.y + a.y * x1 + b.y * y0, o.z + a.z * x1 + b.z * y0, rgb, alpha);
        v(o.x + a.x * x1 + b.x * y1, o.y + a.y * x1 + b.y * y1, o.z + a.z * x1 + b.z * y1, rgb, alpha);
    }

    /** Out and back again: a jab's worth of it, about then, this long each way. */
    private static float blip(float u, float at, float way) {
        float k = Math.abs(u - at) / way;
        return k >= 1 ? 0 : u < at ? 1 - k * k * k : (1 - k) * (1 - k) * (1 + 2 * k);
    }

    /** Where their mouth is, off the body. */
    private static Vector3f mouth(Pose p) { return new Matrix4f().translate(0, 12, 0).rotateY(p.turn * RAD).rotateX(p.nod * RAD).rotateZ(p.cock * RAD).transformPosition(new Vector3f(0, 1.7f, 4.4f)); }

    /** A hand put somewhere (off the body, a pixel of them a step): the arm turned that way, and bent as much as it takes. */
    private static void reach(Pose p, int side, float x, float y, float z) {
        float in = -side * (x - side * 6), dy = y - 10, out = MathHelper.sqrt(in * in + z * z), d = MathHelper.clamp(MathHelper.sqrt(out * out + dy * dy), 7.6f, 12 * LONG - 2.1f), a = 6 * LONG - 2, b = 6 * LONG;
        float[] arm = side < 0 ? p.ra : p.la;
        arm[3] = (float) MathHelper.atan2(in, z) / RAD;
        arm[1] = 0;
        float to = (float) MathHelper.atan2(out, -dy), at = (float) Math.acos(MathHelper.clamp((a * a + d * d - b * b) / (2 * a * d), -1, 1)), elbow = (float) Math.acos(MathHelper.clamp((a * a + b * b - d * d) / (2 * a * b), -1, 1));
        arm[0] = (to - at) / RAD;
        arm[2] = 180 - elbow / RAD;
        arm[4] = side * swing;
        arm[5] = x - side * 6;
        arm[6] = dy;
        arm[7] = z;
    }

    /** How much longer an arm is than the game's own (sat down, with everything held out towards us, those are stumps); and how far out from
     *  under it the elbow's held, in degrees about the line from the shoulder to the hand. */
    private static final float LONG = 1.24f;
    private static float swing = 48;

    /** A kid in a seat: talking to the one beside them (that way: which side they're on), asleep, or up on their knees for a look. */
    private static void sitting(int id, int n, float x, float y, float z, float t, int that, boolean near) {
        Pose p = new Pose().arms(26, 5, 50).legs(82, 5, 78);
        float a = t + hash(id) * 20, kind = hash(id * 5 + 2);
        p.lean = -4 + jolt * 30;
        if (kind < .45f) { // talking: one, then the other
            float on = step(-.2f, .4f, MathHelper.sin(t * .9f + (id / 7) * 2 + (that > 0 ? 0 : 3.1f)));
            p.turn = that * 42;
            p.twist = that * 9;
            p.nod = 4 + on * MathHelper.sin(a * 7) * 6;
            p.ra[0] += on * (26 + 20 * MathHelper.sin(a * 5));
            p.ra[2] += on * 20;
        } else if (kind < .62f) {
            p.lean = -9;
            p.nod = 34 + MathHelper.sin(a * .9f) * 4 + jolt * 260;
            p.cock = -that * 14;
            p.lids = 2;
        } else if (kind < .8f) { // can't sit still
            float b = Math.abs(MathHelper.sin(a * 4.2f));
            y += b * .045f;
            p.arms(70 + 60 * b, 24, 40);
            p.nod = -6 + 6 * b;
            p.turn = MathHelper.sin(a * 1.3f) * 30;
        } else {
            p.nod = 6 + MathHelper.sin(a * .7f) * 5;
            p.turn = MathHelper.clamp(MathHelper.sin(a * .45f) * 90, -55, 55);
        }
        Matrix4f body = person(kids[n % kids.length], x, y, z, .050f + .003f * hash(id * 3), p, near);
        if (p.lids == 2) snore(body, p, a, 1);
    }

    /** Along the aisle between you and the eye, at an easy jog, one or one after another: in at one side of the picture and out at the other. */
    private static void runners(float t) {
        float every = 9.5f, u = t + every - 2.6f;
        int go = MathHelper.floor(u / every);
        u -= go * every;
        int how = hash(go * 17 + 3) < .45f ? 2 : 1;
        boolean back = go % 3 == 2;
        for (int i = 0; i < how; i++) {
            float s = u - i * .8f, z = back ? 3.1f - s * 2.5f : -6.9f + s * 2.5f;
            if (s < 0 || z > 3.1f || z < -6.9f) continue; // (well out of the picture at both ends)
            float ph = s * 10.5f, c = MathHelper.cos(ph), q = MathHelper.sin(ph);
            Pose p = new Pose();
            p.lean = 7;
            p.twist = q * 6;
            p.nod = -4;
            p.turn = i == 0 && how == 2 ? 25 * MathHelper.sin(s * 3) : 0;
            p.ra[0] = 4 - q * 36; p.la[0] = 4 + q * 36;
            p.ra[1] = p.la[1] = 9;
            p.ra[2] = p.la[2] = 62;
            p.rl[0] = 8 + q * 36; p.ll[0] = 8 - q * 36;
            p.rl[2] = 30 + 30 * c; p.ll[2] = 30 - 30 * c;
            float x = (i == 0 ? .04f : -.06f) + MathHelper.sin(s * 4 + i) * .09f - .12f, y = .60f + Math.abs(c) * .045f;
            Skin k = kids[(go * 2 + i) % kids.length];
            facing = back ? 180 : 0;
            Matrix4f m = person(k, x, y, z, .0505f, p, true);
            facing = 0;
            block(m, -3.4f, 2.5f, -6.4f, 6.8f, 8.2f, 4.2f, i == 0 ? 0x7C352F : 0x2E2B2A); // the bag on their back
            block(m, -3.0f, 6.6f, -6.9f, 6.0f, 3.9f, .5f, i == 0 ? 0x95453C : 0x403C3A);
        }
    }

    private static float facing;

    /** Blended over what's there, and never leaving the picture itself see-through (whatever's under it on the screen would come up in it). */
    private static void solid() {
        RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SrcFactor.ZERO, GlStateManager.DstFactor.ONE);
    }

    /** Somebody, from the hips (x, y, z), a pixel of them this big. Gives back how their body's turned. */
    private static Matrix4f person(Skin s, float x, float y, float z, float px, Pose p, boolean near) {
        Matrix4f root = new Matrix4f().translate(x, y, z).rotateY(facing * RAD).scale(px);
        if (s == null || !seen(x, z, .75f)) return root;
        close = near;
        int w = s.slim ? 3 : 4;
        Matrix4f body = new Matrix4f(root).rotateY(-p.twist * RAD).rotateX(p.lean * RAD).rotateZ(p.tilt * RAD);
        part(s, body, -4, 0, -2, 8, 12, 4, 16, 16, 0, 12, 0, true, true);
        if (near) part(s, body, -4, 0, -2, 8, 12, 4, 16, 32, 0, 12, .25f, true, true);
        Matrix4f head = new Matrix4f(body).translate(0, 12, 0).rotateY(p.turn * RAD).rotateX(p.nod * RAD).rotateZ(p.cock * RAD);
        part(s, head, -4, 0, -4, 8, 8, 8, 0, 0, 0, 8, 0, true, true);
        part(s, head, -4, 0, -4, 8, 8, 8, 32, 0, 0, 8, .5f, true, true);
        if (s.worn != null) {
            float lap = (p.rl[0] + p.ll[0]) / 2;
            for (Baked.Mesh q : s.worn.meshes) if (q.when() == 0 || q.when() == p.lids) switch (q.limb()) {
                case HEAD -> piece(s, q, head, 0);
                case CHEST -> piece(s, q, body, 12);
                case HIPS -> piece(s, q, root, 12);
                // (a skirt goes with their lap)
                case SKIRT_FRONT, SKIRT_SIDE, SKIRT_BACK -> piece(s, q, new Matrix4f(root).rotateX(-lap * (q.limb() == Limb.SKIRT_FRONT ? 1 : .85f) * RAD), 12);
                default -> { }
            }
        }
        arm(s, body, -1, p.ra, w, 40, 16, 40, 32, near);
        arm(s, body, 1, p.la, w, 32, 48, 48, 48, near);
        leg(s, root, -1, p.rl, 0, 16, 0, 32, near);
        leg(s, root, 1, p.ll, 16, 48, 0, 48, near);
        return body;
    }

    /** Whoever was drawn last: their forearms, right and left (the hand's six down). */
    private static final Matrix4f[] hands = {new Matrix4f(), new Matrix4f()};

    private static void arm(Skin s, Matrix4f body, int side, float[] a, int w, int u, int v, int u2, int v2, boolean near) {
        Matrix4f m = new Matrix4f(body).translate(side * (4 + w / 2f), 10, 0);
        if (a[4] != 0) m.rotate(a[4] * RAD, Q.set(a[5], a[6], a[7]).normalize());
        m.rotateY(-side * a[3] * RAD).rotateX(-a[0] * RAD).rotateZ(side * a[1] * RAD);
        Matrix4f low = limb(s, m, w, 2, a[2], u, v, u2, v2, near, -1, LONG);
        hands[side < 0 ? 0 : 1].set(low);
        worn(s, m, low, side < 0 ? Limb.ARM_R : Limb.ARM_L, side < 0 ? Limb.FOREARM_R : Limb.FOREARM_L, -side * .5f, 4);
    }

    private static void leg(Skin s, Matrix4f root, int side, float[] a, int u, int v, int u2, int v2, boolean near) {
        Matrix4f m = new Matrix4f(root).translate(side * 2, 0, 0).rotateY(side * a[1] * RAD).rotateX(-a[0] * RAD);
        worn(s, m, limb(s, m, 4, 0, a[2], u, v, u2, v2, near, 1, 1), side < 0 ? Limb.THIGH_R : Limb.THIGH_L, side < 0 ? Limb.SHIN_R : Limb.SHIN_L, 0, 6);
    }

    /** What's on an arm or a leg, over and under the bend. */
    private static void worn(Skin s, Matrix4f m, Matrix4f low, Limb upper, Limb lower, float in, float down) {
        if (s.worn == null) return;
        Matrix4f a = new Matrix4f(m).translate(in, 0, 0), b = new Matrix4f(low).translate(in, 0, 0).scale(1.03f, 1, 1.03f); // (a hair wider, so the two halves of a sleeve never fight over the elbow)
        for (Baked.Mesh q : s.worn.meshes) if (q.when() == 0) {
            if (q.limb() == upper) piece(s, q, a, 0);
            else if (q.limb() == lower) piece(s, q, b, down);
        }
    }

    /** A solid piece of somebody's hair or clothes, in the squares it's painted in. up: where its nought is, in what it's fixed to. */
    private static void piece(Skin s, Baked.Mesh q, Matrix4f m, float up) {
        float[] c = q.corners();
        int[] flat = close || q.when() != 0 ? null : s.flat.computeIfAbsent(q, k -> flat(s, k));
        for (int f = 0; f * 20 < c.length; f++) {
            int o = f * 20;
            m.transformPosition(c[o], up - c[o + 1], -c[o + 2], A);
            m.transformPosition(c[o + 5], up - c[o + 6], -c[o + 7], B).sub(A);
            m.transformPosition(c[o + 15], up - c[o + 16], -c[o + 17], C).sub(A);
            m.transformPosition(c[o + 10], up - c[o + 11], -c[o + 12], D).sub(A);
            float nx = C.y * B.z - C.z * B.y, ny = C.z * B.x - C.x * B.z, nz = C.x * B.y - C.y * B.x, l = MathHelper.sqrt(nx * nx + ny * ny + nz * nz);
            if (l < 1e-9f || (eye.x - A.x) * nx + (eye.y - A.y) * ny + (eye.z - A.z) * nz <= 0 || !inView(A.x, A.y, A.z, .25f)) continue;
            int u = Math.round(c[o + 3] * Baked.SHEET), v = Math.round(c[o + 4] * s.worn.tall), w = Math.round(c[o + 8] * Baked.SHEET) - u, h = Math.round(c[o + 19] * s.worn.tall) - v;
            // (lit as one: they're small)
            int by = light(A.x + D.x / 2, A.y + D.y / 2, A.z + D.z / 2, nx / l, ny / l, nz / l, 0xFFFFFF);
            if (flat != null) {
                if (flat[f] >>> 24 > 100) {
                    int lit = by(flat[f], by);
                    spot(0, 0, lit);
                    spot(0, 1, lit);
                    spot(1, 1, lit);
                    spot(1, 0, lit);
                }
                continue;
            }
            for (int j = 0; j < h; j++) for (int i = 0; i < w; ) {
                int col = s.worn.sheet[(v + j) * Baked.SHEET + u + i], n = 1;
                while (i + n < w && alike(s.worn.sheet[(v + j) * Baked.SHEET + u + i + n], col)) n++;
                if (col >>> 24 > 100) {
                    int lit = by(col, by);
                    spot(i / (float) w, j / (float) h, lit);
                    spot(i / (float) w, (j + 1) / (float) h, lit);
                    spot((i + n) / (float) w, (j + 1) / (float) h, lit);
                    spot((i + n) / (float) w, j / (float) h, lit);
                }
                i += n;
            }
        }
    }

    private static final Vector3f D = new Vector3f();

    /** Whether whoever's being drawn is near enough to see what their things are painted with. */
    private static boolean close = true;

    private static int by(int col, int by) { return (col >> 16 & 255) * (by >> 16 & 255) / 255 << 16 | (col >> 8 & 255) * (by >> 8 & 255) / 255 << 8 | (col & 255) * (by & 255) / 255; }

    /** Each side of a piece as the one colour it comes to from down the bus. */
    private static int[] flat(Skin s, Baked.Mesh q) {
        float[] c = q.corners();
        int[] out = new int[c.length / 20];
        for (int f = 0; f < out.length; f++) {
            int o = f * 20, u = Math.round(c[o + 3] * Baked.SHEET), v = Math.round(c[o + 4] * s.worn.tall), w = Math.round(c[o + 8] * Baked.SHEET) - u, h = Math.round(c[o + 19] * s.worn.tall) - v, n = 0, all = 0, r = 0, g = 0, b = 0;
            for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
                int col = s.worn.sheet[(v + j) * Baked.SHEET + u + i];
                all++;
                if (col >>> 24 <= 100) continue;
                n++; r += col >> 16 & 255; g += col >> 8 & 255; b += col & 255;
            }
            if (n * 2 >= all && n > 0) out[f] = 0xFF000000 | r / n << 16 | g / n << 8 | b / n;
        }
        return out;
    }

    /** A place on the face at hand: across, down (its corners needn't be square). */
    private static boolean alike(int a, int b) {
        return (a >>> 24 > 100) == (b >>> 24 > 100) && Math.abs((a >> 16 & 255) - (b >> 16 & 255)) < 7 && Math.abs((a >> 8 & 255) - (b >> 8 & 255)) < 7 && Math.abs((a & 255) - (b & 255)) < 7;
    }

    private static void spot(float x, float y, int lit) {
        float b = x * (1 - y), c = y * (1 - x), d = x * y;
        v(A.x + B.x * b + C.x * c + D.x * d, A.y + B.y * b + C.y * c + D.y * d, A.z + B.z * b + C.z * c + D.z * d, lit, 1);
    }

    /** An arm or a leg in two halves, bent in the middle (the elbow forward, the knee back). */
    private static Matrix4f limb(Skin s, Matrix4f m, int w, int over, float bend, int u, int v, int u2, int v2, boolean near, int way, float tall) {
        int up = 6;
        Matrix4f bent = new Matrix4f(m).translate(0, over - up * tall, way * 2f).rotateX(way * bend * RAD).translate(0, 0, -way * 2f);
        // (longer: drawn out along itself, over the bend and under it)
        m.translate(0, over, 0).scale(1, tall, 1).translate(0, -over, 0);
        part(s, m, -w / 2f, over - up, -2, w, up, 4, u, v, 0, 12, 0, true, false);
        if (near) part(s, m, -w / 2f, over - up, -2, w, up, 4, u2, v2, 0, 12, .25f, true, false);
        // (turned about the edge that stays shut, so there's no gap)
        Matrix4f k = bent.scale(1, tall, 1);
        part(s, k, -w / 2f, -6, -2, w, 6, 4, u, v, up, 12, 0, false, true);
        if (near) part(s, k, -w / 2f, -6, -2, w, 6, 4, u2, v2, up, 12, .25f, false, true);
        return k;
    }

    private static final Vector3f A = new Vector3f(), B = new Vector3f(), C = new Vector3f(), Q = new Vector3f();

    /** A box of a skin, a pixel at a time: where it is, where in the skin (u, v) and how far down it starts; whether its ends show. */
    private static void part(Skin s, Matrix4f m, float x, float y, float z, int w, int h, int d, int u, int v, int from, int whole, float fat, boolean top, boolean bottom) {
        float x1 = x + w + fat, y1 = y + h + fat, z1 = z + d + fat;
        x -= fat; y -= fat; z -= fat;
        float W0 = x1 - x, H0 = y1 - y, D0 = z1 - z;
        face(s, m, x, y1, z1, W0, 0, 0, 0, -H0, 0, w, h, u + d, v + d + from);
        face(s, m, x1, y1, z, -W0, 0, 0, 0, -H0, 0, w, h, u + 2 * d + w, v + d + from);
        face(s, m, x, y1, z, 0, 0, D0, 0, -H0, 0, d, h, u, v + d + from);
        face(s, m, x1, y1, z1, 0, 0, -D0, 0, -H0, 0, d, h, u + d + w, v + d + from);
        if (top) face(s, m, x, y1, z, W0, 0, 0, 0, 0, D0, w, d, u + d, v);
        if (bottom) face(s, m, x, y, z1, W0, 0, 0, 0, 0, -D0, w, d, u + d + w, v);
    }

    /** One side of one: from its top left corner (as it's seen), across, and down. */
    private static void face(Skin s, Matrix4f m, float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, int w, int h, int u, int v) {
        m.transformPosition(x, y, z, A);
        m.transformDirection(ax, ay, az, B);
        m.transformDirection(bx, by, bz, C);
        float nx = C.y * B.z - C.z * B.y, ny = C.z * B.x - C.x * B.z, nz = C.x * B.y - C.y * B.x, l = MathHelper.sqrt(nx * nx + ny * ny + nz * nz);
        if ((eye.x - A.x) * nx + (eye.y - A.y) * ny + (eye.z - A.z) * nz <= 0) return;
        nx /= l; ny /= l; nz /= l;
        int wide = 64 * s.fine;
        // (dressed, only the face is painted finer than that: the rest of them, a pixel of it at a time)
        int step = s.worn == null || w == 8 && h == 8 && v == 8 && (u == 8 || u == 40) ? 1 : s.fine;
        w *= s.fine; h *= s.fine; u *= s.fine; v *= s.fine;
        // (a run of one colour is one piece of it, lit a skin's pixel at a time)
        int cell = s.fine;
        for (int j = 0; j < h; j += step) for (int i = 0; i < w; ) {
            int c = at(s, wide, u + i, v + j), n = step, to = Math.min(w, (i / cell + 1) * cell);
            if (step > 1) to = w;
            while (i + n < to && alike(at(s, wide, u + i + n, v + j), c)) n += step;
            if (c >>> 24 >= 100) {
                float u0 = i / (float) w, u1 = (i + n) / (float) w, v0 = j / (float) h, v1 = (j + step) / (float) h, um = step > 1 ? (u0 + u1) / 2 : (i / cell + .5f) * cell / w, vm = (j / cell + .5f) * cell / h;
                int lit = light(A.x + B.x * um + C.x * vm, A.y + B.y * um + C.y * vm, A.z + B.z * um + C.z * vm, nx, ny, nz, c & 0xFFFFFF);
                v(A.x + B.x * u0 + C.x * v0, A.y + B.y * u0 + C.y * v0, A.z + B.z * u0 + C.z * v0, lit, 1);
                v(A.x + B.x * u0 + C.x * v1, A.y + B.y * u0 + C.y * v1, A.z + B.z * u0 + C.z * v1, lit, 1);
                v(A.x + B.x * u1 + C.x * v1, A.y + B.y * u1 + C.y * v1, A.z + B.z * u1 + C.z * v1, lit, 1);
                v(A.x + B.x * u1 + C.x * v0, A.y + B.y * u1 + C.y * v0, A.z + B.z * u1 + C.z * v0, lit, 1);
            }
            i += n;
        }
    }

    private static int at(Skin s, int wide, int u, int v) { return u < wide && v < wide ? s.px[v * wide + u] : 0; }

    private static final Skin plain = new Skin();

    /** A plain box that goes with somebody. */
    private static void block(Matrix4f m, float x, float y, float z, float w, float h, float d, int rgb) {
        java.util.Arrays.fill(plain.px, 0xFF000000 | rgb);
        face(plain, m, x, y + h, z + d, w, 0, 0, 0, -h, 0, 3, 3, 0, 0);
        face(plain, m, x + w, y + h, z, -w, 0, 0, 0, -h, 0, 3, 3, 0, 0);
        face(plain, m, x, y + h, z, 0, 0, d, 0, -h, 0, 3, 3, 0, 0);
        face(plain, m, x + w, y + h, z + d, 0, 0, -d, 0, -h, 0, 3, 3, 0, 0);
        face(plain, m, x, y + h, z, w, 0, 0, 0, 0, d, 3, 3, 0, 0);
        face(plain, m, x, y, z + d, w, 0, 0, 0, 0, -d, 3, 3, 0, 0);
    }

    /** How long between pages, and how long one takes to go over. */
    private static final float PAGE = 6.5f, OVER = .75f;

    /** Where a book's held (off the body): its top away from them, so that the pages are to their face, and the outside of it to us. */
    private static Matrix4f book(float t) { return new Matrix4f().translate(0, 5.2f + .15f * MathHelper.sin(t * 1.2f), 8.4f).rotateX(24 * RAD); }

    /** How far over the page is: lying on the left of it, up towards them, and down on the right. */
    private static float over(float t) { return (16 + 148 * step(0, 1, (t % PAGE) / OVER)) * RAD; }

    /** A hand to each side of it, and the left one taking the page across when it's time. */
    private static void holds(Pose p, Matrix4f book, float t) {
        Vector3f r = book.transformPosition(new Vector3f(-4.7f, -1.4f, -1.5f)), l = book.transformPosition(new Vector3f(4.7f, -1.4f, -1.5f));
        float u = t % PAGE, with = step(PAGE - .35f, PAGE, u) + (u < 1.3f ? 1 - step(OVER * .8f, 1.3f, u) : 0);
        if (with > 0) l.lerp(new Matrix4f(book).rotateY(Math.min(over(u > 2 ? 0 : u), 112 * RAD)).transformPosition(new Vector3f(3.9f, .4f, -.5f)), with);
        reach(p, -1, r.x, r.y, r.z);
        reach(p, 1, l.x, l.y, l.z);
    }

    /** What somebody's reading, open, its covers to us and the pages to them; one turned over now and then, on their side of it. */
    private static void paper(Matrix4f at, float t, int cover) {
        int dark = shade(cover, .72f), cream = 0xEFE7D2;
        for (int s = -1; s <= 1; s += 2) {
            Matrix4f p = new Matrix4f(at).rotateY(s * 16 * RAD);
            float x = s < 0 ? -5.0f : .25f;
            block(p, x, -3.4f, -.3f, 4.75f, 6.8f, .3f, cover);
            block(p, s < 0 ? -4.7f : .1f, -3.1f, -1.0f, 4.6f, 6.2f, .7f, cream); // (the pages, a little short of the covers all round)
            if (s < 0) { // the front of it: a plate for its name, and a band
                block(p, -4.1f, .6f, 0, 3.0f, 1.5f, .05f, cream);
                block(p, -3.6f, 1.15f, .05f, 2.0f, .35f, .03f, dark);
                block(p, -5.0f, -2.6f, 0, 4.75f, .5f, .05f, dark);
            } else block(p, .25f, -2.6f, 0, 4.75f, .5f, .05f, dark);
        }
        block(at, -.45f, -3.4f, -.25f, .9f, 6.8f, .4f, dark); // its back
        if (t % PAGE < OVER) block(new Matrix4f(at).translate(0, 0, -.9f).rotateY(over(t)), .1f, -3.0f, -.03f, 4.5f, 6.0f, .06f, 0xF7F1E2);
    }
}
