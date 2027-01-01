package net.pglol.katamod.client;

import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;
import net.pglol.kata.client.Clock;
import net.pglol.katamod.Town;
import net.pglol.katamod.Weather;
import org.joml.Matrix4f;

/**
 * How the town's weather looks (which there is: Weather). All of it one hand, and the world's own: made of blocks, with sides to them that
 * take the light, out in the street and not on the glass. It's drawn in the world itself, so that it's the same with shaders as without.
 *  - fog: the air itself thick with it, drifting, and a sea of it to look down into from up high; banks of soft blocks going along the
 *    streets, swelling and sinking; and wisps round the ankles
 *  - wind: a run of little blocks that curls over, and what it carries: leaves shaken off the trees that are really there, falling, blown
 *    along, come to rest and picked up again (Leaf)
 *  - rain: falling slivers, and where each lands a few crumbs of it jump. Snow: small cubes, turning over, in no hurry
 *  - a golden evening: warm haze, and motes hanging in the light
 * It's nowhere there's a roof over.
 */
public final class WeatherView {
    private WeatherView() {}

    /** What a weather's made of. */
    private static final int VEIL = 0, LOW = 1, WIND = 2, RAIN = 3, SNOW = 4, PETALS = 5, LEAVES = 6, DUST = 7, WARM = 8, GREY = 9, STROKES = 10, TALL = 11, SHAFT = 12, N = 13;
    private static final float[][] OF = new float[Weather.NAMES.size()][N];

    private static void of(int k, double... v) { for (int i = 0; i < N; i++) OF[k][i] = (float) v[i]; }

    static {
        //                  veil low  wind rain snow petal leaf dust warm grey stroke tall shaft
        of(Weather.CLEAR,   0,   0,   .25, 0,   0,   0,    0,   0,   0,   0,   0,     1,   1);
        of(Weather.MIST,    .3,  .85, .2,  0,   0,   0,    0,   0,   .25, 0,   0,     .55,   1.1);
        of(Weather.FOG,     1,   1,   .15, 0,   0,   0,    0,   0,   0,   .25, 0,     1.5,   .7);
        of(Weather.BREEZE,  0,   0,   .8,  0,   0,   1,    0,   0,   0,   0,   1,     1,   1);
        of(Weather.HAZE,    .3,  .12, .15, 0,   0,   0,    0,   1,   1,   0,   0,     1.4,   1.5);
        of(Weather.RAIN,    .38, .4,  .5,  .6,  0,   0,    0,   0,   0,   .6,  0,     1.5,   .1);
        of(Weather.STORM,   .55, .35, 1.5, 1,   0,   0,    1,   0,   0,   1,   1,     1.8,   0);
        of(Weather.SNOW,    .42, .3,  .3,  0,   1,   0,    0,   0,   0,   .15, 0,     1.5,   .25);
    }

    private static int set = -1;
    private static final float[] is = new float[N], want = new float[N], dry = new float[Weather.NAMES.size()];
    /** How wet it still is from the rain that's gone (0..1): a mist comes up off it. */
    private static float wet, open = 1;
    private static double blown;
    private static long last;
    private static ClientWorld in;

    static void init() {
        net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback.EVENT.register(c -> c.register(net.minecraft.util.Identifier.of("kata", "fog"), VertexFormats.POSITION_TEXTURE, p -> program = p));
        ClientPlayNetworking.registerGlobalReceiver(Weather.Now.ID, (p, ctx) -> set = p.kind());
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> set = -1);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(c -> behind());
        WorldRenderEvents.AFTER_TRANSLUCENT.register(c -> { if (!shaded()) render(c); else { seen = c; at.set(c.positionMatrix()); through.set(c.projectionMatrix()); } });
    }

    private static WorldRenderContext seen;
    private static final Matrix4f at = new Matrix4f(), through = new Matrix4f();

    /** Shaders are on: they'd light every face of it their own way, so it's drawn over what they've made of the world, once they're done. */
    private static boolean shaded() {
        return IRIS && Iris.on();
    }

    private static final boolean IRIS = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");

    private static final class Iris {
        private static java.lang.reflect.Method on;
        private static Object api;

        static boolean on() {
            try {
                if (on == null) {
                    Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                    api = c.getMethod("getInstance").invoke(null);
                    on = c.getMethod("isShaderPackInUse");
                }
                return (boolean) on.invoke(api);
            } catch (ReflectiveOperationException | LinkageError e) {
                return false;
            }
        }
    }

    /** The world's all drawn (GameRendererMixin), and nothing in front of it yet. */
    public static void after() {
        WorldRenderContext c = seen;
        seen = null;
        if (c == null) return;
        MinecraftClient.getInstance().getFramebuffer().beginWrite(false);
        Matrix4f was = new Matrix4f(RenderSystem.getProjectionMatrix());
        var sorts = RenderSystem.getVertexSorting();
        var mv = RenderSystem.getModelViewStack();
        mv.pushMatrix();
        mv.set(at);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(through, sorts);
        try {
            render(c);
        } finally {
            mv.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(was, sorts);
        }
    }

    /** Whether the weather here is ours to draw (not the game's). */
    public static boolean ours() {
        var w = MinecraftClient.getInstance().world;
        return w != null && w.getRegistryKey() == Town.WORLD;
    }

    private static final RenderLayer LAYER = new RenderLayer("kata_weather", VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS, 262144, false, false, () -> {
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.depthMask(false);
    }, () -> {
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }) { };

    // ---- the sums ----

    private static double hash(long n) {
        n = (n ^ n >>> 30) * 0xBF58476D1CE4E5B9L;
        n = (n ^ n >>> 27) * 0x94D049BB133111EBL;
        return ((n ^ n >>> 31) >>> 11) * 0x1p-53;
    }

    private static double hash(long a, long b, long c) { return hash(a * 0x9E3779B97F4A7C15L + b * 0xC2B2AE3D27D4EB4FL + c * 0x165667B19E3779F9L + 77); }

    /** Smooth, wandering, 0..1. */
    private static double drift(double x, double y) {
        long i = (long) Math.floor(x), j = (long) Math.floor(y);
        double u = x - i, v = y - j;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        return MathHelper.lerp(v, MathHelper.lerp(u, hash(i, j, 3), hash(i + 1, j, 3)), MathHelper.lerp(u, hash(i, j + 1, 3), hash(i + 1, j + 1, 3)));
    }

    private static double clouds(double x, double y) { return drift(x, y) * .62 + drift(x * 2.3 + 9, y * 2.3 - 4) * .38; }

    private static double ease(double x) { x = MathHelper.clamp(x, 0, 1); return x * x * (3 - 2 * x); }

    private static void follow(ClientWorld w, float dt, Vec3d cam) {
        java.util.Arrays.fill(want, 0);
        float rain = set >= 0 ? (set >= Weather.RAIN ? 1 : 0) : w.getRainGradient(1), thunder = set >= 0 ? (set == Weather.STORM ? 1 : 0) : w.getThunderGradient(1) * rain;
        boolean snow = set == Weather.SNOW || set < 0 && Weather.cold(w.getTimeOfDay());
        if (set >= 0) {
            java.util.Arrays.fill(dry, 0);
            if (set < Weather.RAIN) dry[set] = 1;
        } else Weather.dry(w.getTimeOfDay(), dry);
        wet = rain > .3f && !snow ? Math.min(1, wet + dt / 30) : Math.max(0, wet - dt / 150);
        if (set < 0) dry[Weather.MIST] = Math.max(dry[Weather.MIST], wet * .8f);
        float all = 0;
        for (int k = 0; k < dry.length; k++) {
            float much = dry[k] * (1 - rain);
            all += much;
            add(k, much);
        }
        add(snow ? Weather.SNOW : Weather.RAIN, rain * (1 - thunder));
        add(Weather.STORM, rain * thunder);
        all += rain;
        if (all < 1) add(Weather.CLEAR, 1 - all);
        else if (all > 1) for (int i = 0; i < N; i++) want[i] /= all;
        float k = in == w ? 1 - (float) Math.exp(-dt / 2.2f) : 1;
        in = w;
        for (int i = 0; i < N; i++) is[i] += (want[i] - is[i]) * k;
        // Under a roof it's outside: what's close by goes.
        BlockPos at = BlockPos.ofFloored(cam);
        float sky = MathHelper.clamp((w.getLightLevel(LightType.SKY, at) - 4) / 9f, 0, 1);
        open += (sky - open) * (1 - (float) Math.exp(-dt / .5f));
        blown += dt * is[WIND] * (1 + .5 * Math.sin(last / 1e9 * .7) * Math.sin(last / 1e9 * .31));
    }

    private static void add(int kind, float much) { for (int i = 0; i < N; i++) want[i] += OF[kind][i] * much; }

    // ---- drawing ----

    private static Matrix4f m;
    private static VertexConsumer to;
    private static Vec3d cam;
    private static ClientWorld world;
    /** The fog's own colour just now, and how bright the day is. */
    private static double red, green, blue, day;

    private static void v(double x, double y, double z, int rgb, double a) {
        to.vertex(m, (float) x, (float) y, (float) z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) MathHelper.clamp(a * 255 + .5, 0, 255));
    }

    private static int tint(double r, double g, double b) { return (int) MathHelper.clamp(r * 255, 0, 255) << 16 | (int) MathHelper.clamp(g * 255, 0, 255) << 8 | (int) MathHelper.clamp(b * 255, 0, 255); }

    private static int lit(int rgb) { double k = .3 + .7 * day; return tint((rgb >> 16 & 255) / 255.0 * k, (rgb >> 8 & 255) / 255.0 * k, (rgb & 255) / 255.0 * (k * .92 + .08)); }

    /** The lowest it can fall to here: the top of whatever's there. */
    private static int top(double x, double z) { return world.getTopY(Heightmap.Type.MOTION_BLOCKING, MathHelper.floor(x), MathHelper.floor(z)); }

    private static void render(WorldRenderContext ctx) {
        if (ctx.matrixStack() == null) { LAMPS.clear(); return; }
        if (!ours()) {
            in = null;
            if (!LAMPS.isEmpty()) { // (an aura's light is in the air anywhere)
                cam = ctx.camera().getPos();
                m = ctx.matrixStack().peek().getPositionMatrix();
                java.util.Arrays.fill(is, 0);
                beams = 0;
                air(ctx, Clock.now() / 1e9 % 36000, 0);
            }
            return;
        }
        long now = Clock.now();
        float dt = last == 0 ? 0 : MathHelper.clamp((now - last) / 1e9f, 0, .25f);
        last = now;
        world = ctx.world();
        cam = ctx.camera().getPos();
        follow(world, dt, cam);
        float some = 0;
        for (int i : new int[] {VEIL, LOW, RAIN, SNOW, PETALS, LEAVES, DUST, STROKES, WIND, SHAFT}) some += is[i];
        if (some < .01f && LAMPS.isEmpty()) return;
        double t = now / 1e9 % 36000;
        // The colour of it: the sky's own light, grey under cloud, gold with the sun low.
        double a = world.getSkyAngle(ctx.tickCounter().getTickDelta(false)) * Math.PI * 2;
        day = ease(Math.cos(a) * 1.6 + .45);
        double low = Math.exp(-Math.pow(Math.cos(a) / .28, 2)), gold = MathHelper.clamp(low * .8 + is[WARM] * .5 * day, 0, 1);
        red = mix(mix(.175, .80, day), mix(.32, .97, day), gold * .75);
        green = mix(mix(.205, .855, day), mix(.24, .80, day), gold * .75);
        blue = mix(mix(.275, .885, day), mix(.24, .62, day), gold * .75);
        double dim = 1 - .30 * is[GREY] * (.4 + .6 * day);
        red *= dim; green *= dim; blue *= dim * .99 + .01;
        m = ctx.matrixStack().peek().getPositionMatrix();
        sun(ctx, a);
        if (is[VEIL] > .01f || beams > .004 || !LAMPS.isEmpty()) air(ctx, t, a);
        try (var mem = new net.minecraft.client.util.BufferAllocator(1 << 20)) {
        var vcp = VertexConsumerProvider.immediate(mem);
        to = vcp.getBuffer(LAYER);
        banks(t, dt);
        if (is[RAIN] > .01f) rain(t);
        if (is[SNOW] > .01f) snow(t);
        leaves(t, dt);
        if (is[DUST] > .01f) dust(t);
        if (is[STROKES] > .01f) strokes(t);
        vcp.draw(LAYER);
        }
    }

    private static double mix(double a, double b, double k) { return a + (b - a) * k; }

    // ---- the fog that fills the air (shaders/core/fog) ----

    private static net.minecraft.client.gl.ShaderProgram program;
    private static net.minecraft.client.gl.Framebuffer depth;
    /** The streets' height: what the fog lies on. */
    private static final double STREET = Town.AT.getY() + 1;

    /** How far off everything solid is, kept before the glass and the water go over it: the air behind a window's seen through it. */
    private static void behind() {
        if (program == null || !ours() && LAMPS.isEmpty()) return;
        var mc = MinecraftClient.getInstance();
        var main = mc.getFramebuffer();
        // (whoever was drawn last is still waiting to be: without this the haze goes over them as if they weren't there)
        mc.getBufferBuilders().getEntityVertexConsumers().draw();
        int w = main.textureWidth, h = main.textureHeight;
        if (depth == null) depth = new net.minecraft.client.gl.SimpleFramebuffer(w, h, true, MinecraftClient.IS_SYSTEM_MAC);
        else if (depth.textureWidth != w || depth.textureHeight != h) depth.resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
        GlStateManager._glBindFramebuffer(GlConst.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GlConst.GL_DRAW_FRAMEBUFFER, depth.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GlConst.GL_DEPTH_BUFFER_BIT, GlConst.GL_NEAREST);
        main.beginWrite(false);
    }

    /** Over everything that's been drawn, by how far off it is. Up high it's what's below that goes: you look down into it. */
    private static void air(WorldRenderContext ctx, double t, double angle) {
        if (program == null) return;
        if (depth == null) return;
        double high = ease((cam.y - STREET - 7) / 27);
        program.getUniformOrDefault("Back").set(new Matrix4f(ctx.projectionMatrix()).mul(ctx.positionMatrix()).mul(m).invert());
        program.getUniformOrDefault("Grid").set((float) MathHelper.floorMod(cam.x * .021 - blown * .05, 289), (float) MathHelper.floorMod(cam.y * .055 + t * .012, 289), (float) MathHelper.floorMod(cam.z * .021 - blown * .018, 289));
        program.getUniformOrDefault("Air").set((float) Math.pow(is[VEIL], 1.15), (float) Math.max(45 * is[TALL], MathHelper.clamp(cam.y - STREET, 0, 90) * 1.25 + 34 * is[TALL]), (float) (STREET - cam.y), (float) mix(26, 4, open));
        program.getUniformOrDefault("Tint").set((float) red, (float) green, (float) blue, (float) high);
        program.getUniformOrDefault("Sun").set((float) sunX, (float) sunY, (float) sunZ, (float) (ease(Math.cos(angle) * 3 + .4) * (1 - .8 * is[GREY])));
        var lamps = new java.util.ArrayList<>(LAMPS.values());
        LAMPS.clear();
        lamps.sort(java.util.Comparator.comparingDouble(l -> l.at.squaredDistanceTo(cam) / (l.reach * l.reach * (.1 + l.much))));
        for (int i = 0; i < 4; i++) {
            Lamp l = i < lamps.size() ? lamps.get(i) : null;
            if (l != null) program.getUniformOrDefault("Lamp" + i).set((float) (l.at.x - cam.x), (float) (l.at.y - cam.y), (float) (l.at.z - cam.z), (float) l.reach);
            program.getUniformOrDefault("Glow" + i).set(l == null ? 0 : (l.rgb >> 16 & 255) / 255f, l == null ? 0 : (l.rgb >> 8 & 255) / 255f, l == null ? 0 : (l.rgb & 255) / 255f, l == null ? 0 : (float) l.much);
        }
        program.getUniformOrDefault("Turn").set((float) (t * .11 % 289), (float) (-t * .34 % 289 + 289), (float) (t * .07 % 289));
        double warm = MathHelper.clamp(1.15 - sunY * 1.1 + is[WARM] * .3, 0, 1);
        program.getUniformOrDefault("Beam").set((float) mix(1, 1, warm), (float) mix(.95, .82, warm), (float) mix(.84, .56, warm), (float) beams);
        program.getUniformOrDefault("Over").set((float) (shadeX - cam.x), (float) (shadeZ - cam.z), (float) WIDE, (float) -cam.y);
        program.getUniformOrDefault("Roof").set((float) (cam.x - Town.AT.getX() + blown * .15), (float) (cam.z - Town.AT.getZ()), (float) (STREET + 24 - cam.y));
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, depth.getDepthAttachment());
        if (shade != 0) RenderSystem.setShaderTexture(1, shade);
        RenderSystem.setShader(() -> program);
        var b = net.minecraft.client.render.Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        b.vertex(-1, -1, 0).texture(0, 0);
        b.vertex(1, -1, 0).texture(1, 0);
        b.vertex(1, 1, 0).texture(1, 1);
        b.vertex(-1, 1, 0).texture(0, 1);
        net.minecraft.client.render.BufferRenderer.drawWithGlobalProgram(b.end());
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    // ---- the sun in the air: how high up the shade of the houses comes, everywhere near ----

    private record Lamp(Vec3d at, int rgb, double much, double reach) { }

    private static final java.util.Map<Integer, Lamp> LAMPS = new java.util.HashMap<>();

    /** Somebody's aura this frame, as a light in the air: where the middle of it is, its colour, how strong, how far it's seen going (blocks). */
    static void lamp(int id, Vec3d at, int rgb, double much, double reach) {
        if (much > .01) LAMPS.put(id, new Lamp(at, rgb, much, reach));
    }

    private static final int WIDE = 192;
    private static final float[] tops = new float[WIDE * WIDE], shades = new float[WIDE * WIDE];
    private static int shade, shadeX, shadeZ;
    private static long shadeAt, topsAt;
    private static double sunX, sunY = 1, sunZ, beams;
    /** How far the sun's path leans in the shader pack (degrees). */
    private static final double TILT = 0;

    /** Where it is, how much of it there is to see, and (a few times a second) the shade everything throws. */
    private static void sun(WorldRenderContext ctx, double angle) {
        double tilt = Math.toRadians(shaded() ? TILT : 0);
        sunX = -Math.sin(angle);
        sunY = Math.cos(angle) * Math.cos(tilt);
        sunZ = -Math.cos(angle) * Math.sin(tilt);
        beams = .0165 * is[SHAFT] * ease(sunY * 7 - .1) * (1 - .35 * ease(sunY * 2 - 1)) * (1 - .9 * is[GREY]);
        if (beams < .004) return;
        int x0 = (MathHelper.floor(cam.x) >> 3 << 3) - WIDE / 2, z0 = (MathHelper.floor(cam.z) >> 3 << 3) - WIDE / 2;
        boolean moved = shade == 0 || x0 != shadeX || z0 != shadeZ;
        if (!moved && last - shadeAt < 250_000_000L) return;
        if (moved || last - topsAt > 2_000_000_000L) {
            topsAt = last;
            // (chunk by chunk: one of them not here yet throws no shade)
            for (int cz = z0 >> 4; cz <= z0 + WIDE - 1 >> 4; cz++) for (int cx = x0 >> 4; cx <= x0 + WIDE - 1 >> 4; cx++) {
                var c = world.getChunkManager().getWorldChunk(cx, cz);
                var h = c == null ? null : c.getHeightmap(Heightmap.Type.MOTION_BLOCKING);
                for (int z = Math.max(z0, cz << 4); z < Math.min(z0 + WIDE, (cz << 4) + 16); z++) for (int x = Math.max(x0, cx << 4); x < Math.min(x0 + WIDE, (cx << 4) + 16); x++)
                    tops[(z - z0) * WIDE + x - x0] = h == null ? -64 : h.get(x & 15, z & 15);
            }
        }
        shadeAt = last;
        shadeX = x0;
        shadeZ = z0;
        // Each spot's shade is its neighbour's towards the sun, a bit lower down.
        boolean alongX = Math.abs(sunX) >= Math.abs(sunZ);
        double most = Math.max(1e-3, Math.max(Math.abs(sunX), Math.abs(sunZ))), aside = (alongX ? sunZ : sunX) / most;
        float drop = (float) Math.min(64, sunY / most);
        int to = (alongX ? sunX : sunZ) > 0 ? 1 : -1, one = alongX ? 1 : WIDE, other = alongX ? WIDE : 1, lean = (int) Math.floor(aside);
        float k = (float) (aside - lean);
        for (int n = 0; n < WIDE; n++) {
            int i = to > 0 ? WIDE - 1 - n : n;
            for (int j = 0; j < WIDE; j++) {
                int me = i * one + j * other;
                if (n == 0) { shades[me] = -64; continue; }
                int a = (i + to) * one + MathHelper.clamp(j + lean, 0, WIDE - 1) * other, b = (i + to) * one + MathHelper.clamp(j + lean + 1, 0, WIDE - 1) * other;
                float sa = Math.max(tops[a], shades[a]), sb = Math.max(tops[b], shades[b]);
                shades[me] = Math.max(-64, sa + (sb - sa) * k - drop);
            }
        }
        var buf = org.lwjgl.system.MemoryUtil.memAllocFloat(WIDE * WIDE);
        try {
            buf.put(shades).flip();
            boolean fresh = shade == 0;
            if (fresh) shade = GlStateManager._genTexture();
            RenderSystem.activeTexture(GlConst.GL_TEXTURE0);
            RenderSystem.bindTexture(shade);
            org.lwjgl.opengl.GL15.glBindBuffer(org.lwjgl.opengl.GL21.GL_PIXEL_UNPACK_BUFFER, 0);
            GlStateManager._pixelStore(GlConst.GL_UNPACK_ROW_LENGTH, 0);
            GlStateManager._pixelStore(GlConst.GL_UNPACK_SKIP_ROWS, 0);
            GlStateManager._pixelStore(GlConst.GL_UNPACK_SKIP_PIXELS, 0);
            GlStateManager._pixelStore(GlConst.GL_UNPACK_ALIGNMENT, 4);
            org.lwjgl.opengl.GL11.glTexImage2D(GlConst.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL30.GL_R32F, WIDE, WIDE, 0, org.lwjgl.opengl.GL11.GL_RED, org.lwjgl.opengl.GL11.GL_FLOAT, buf);
            if (fresh) {
                RenderSystem.texParameter(GlConst.GL_TEXTURE_2D, GlConst.GL_TEXTURE_MIN_FILTER, GlConst.GL_LINEAR);
                RenderSystem.texParameter(GlConst.GL_TEXTURE_2D, GlConst.GL_TEXTURE_MAG_FILTER, GlConst.GL_LINEAR);
                RenderSystem.texParameter(GlConst.GL_TEXTURE_2D, GlConst.GL_TEXTURE_WRAP_S, GlConst.GL_CLAMP_TO_EDGE);
                RenderSystem.texParameter(GlConst.GL_TEXTURE_2D, GlConst.GL_TEXTURE_WRAP_T, GlConst.GL_CLAMP_TO_EDGE);
            }
        } finally {
            org.lwjgl.system.MemoryUtil.memFree(buf);
        }
    }

    private static double stood = Double.NaN;

    private static double ground() {
        var p = MinecraftClient.getInstance().player;
        double y = p != null && p.squaredDistanceTo(cam) < 900 ? p.getY() : cam.y - 1.6;
        // (jumping doesn't shake it)
        if (Double.isNaN(stood) || Math.abs(stood - y) > 12) stood = y;
        stood += (Math.min(y, stood + 20) - stood) * .03;
        return stood;
    }

    // ---- blocks: everything near is made of them ----

    private static final double[] A = new double[3], B = new double[3], C = new double[3];

    /** A block there (from the eye), its half sides A, B and C: only what's turned to the eye, lit from above. */
    private static void block(double x, double y, double z, int rgb, double a, double shade) {
        side(x, y, z, A, B, C, rgb, a, shade);
        side(x, y, z, B, C, A, rgb, a, shade);
        side(x, y, z, C, A, B, rgb, a, shade);
    }

    private static void side(double x, double y, double z, double[] n, double[] u, double[] w, int rgb, double a, double shade) {
        double k = x * n[0] + y * n[1] + z * n[2], l = n[0] * n[0] + n[1] * n[1] + n[2] * n[2];
        if (l < 1e-12) return;
        double s = k > 0 ? -1 : 1;
        if (s * k + l > 0) return; // (the eye's between the two of them: neither's seen from outside)
        double up = n[1] * s / Math.sqrt(l), e = 1 + shade * (up > 0 ? up * .5 : up) - shade * .5 * Math.abs(n[0]) / Math.sqrt(l);
        int c = tint((rgb >> 16 & 255) / 255.0 * e, (rgb >> 8 & 255) / 255.0 * e, (rgb & 255) / 255.0 * e);
        x += n[0] * s; y += n[1] * s; z += n[2] * s;
        v(x - u[0] - w[0], y - u[1] - w[1], z - u[2] - w[2], c, a);
        v(x + u[0] - w[0], y + u[1] - w[1], z + u[2] - w[2], c, a);
        v(x + u[0] + w[0], y + u[1] + w[1], z + u[2] + w[2], c, a);
        v(x - u[0] + w[0], y - u[1] + w[1], z - u[2] + w[2], c, a);
    }

    private static void upright(double hx, double hy, double hz) {
        A[0] = hx; A[1] = A[2] = B[0] = B[2] = C[0] = C[1] = 0;
        B[1] = hy;
        C[2] = hz;
    }

    /** Turned over by so much, two ways. */
    private static void turned(double p, double q, double hx, double hy, double hz) {
        double c = Math.cos(p), s = Math.sin(p), d = Math.cos(q), e = Math.sin(q);
        A[0] = c * hx; A[1] = 0; A[2] = s * hx;
        B[0] = -s * e * hy; B[1] = d * hy; B[2] = c * e * hy;
        C[0] = -s * d * hz; C[1] = -e * hz; C[2] = c * d * hz;
    }

    /** One bank of fog: where it lies, and how much of it there is, following on behind what's under it. */
    private static final class Bank {
        double y = Double.NaN, much;
        long seen;
    }

    private static final it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<Bank> BANKS = new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();
    private static final int MOST = 7000;
    private static final float[] BL = new float[MOST * 8];
    private static final long[] ORDER = new long[MOST];
    private static int count, frame;

    /** The fog near by: big banks of it with the sky over them, and low slabs along the ground. They go with the wind; each swells and sinks by itself. */
    private static void banks(double t, float dt) {
        count = 0;
        frame++;
        double base = ground();
        if (is[VEIL] > .02f) lay(t, dt, 0, 6.5, 46, is[VEIL], base);
        if (is[LOW] > .02f) lay(t, dt, 1, 2.7, 21, is[LOW], base);
        if (frame % 200 == 0) BANKS.values().removeIf(b -> frame - b.seen > 200);
        if (count == 0) return;
        java.util.Arrays.sort(ORDER, 0, count); // (the furthest first: each is seen through the one before it)
        for (int i = count - 1; i >= 0; i--) {
            int k = (int) (ORDER[i] & 0xFFFFFF) * 8;
            float l = BL[k + 7];
            if (BL[k + 4] == 0) { wisp(BL[k], BL[k + 1], BL[k + 2], BL[k + 3], BL[k + 5], l, tint(red + .04 * day, green + .04 * day, blue + .04 * day), BL[k + 6]); continue; }
            upright(BL[k + 3], BL[k + 4], BL[k + 5]);
            block(BL[k], BL[k + 1], BL[k + 2], tint(red * l + .03 * day, green * l + .03 * day, blue * l + .03 * day), BL[k + 6], .17);
        }
    }

    /** A scrap of the mist on the ground: lying flat, drawn out along the wind, thickest in the middle and nothing at all by its edge. */
    private static void wisp(double x, double y, double z, double hx, double hz, double shape, int rgb, double a) {
        double c = .94, s = .34;
        double px = 0, pz = 0;
        for (int i = 0; i <= 10; i++) {
            double an = i % 10 * Math.PI / 5, far = .78 + .44 * hash(i % 10, (long) (shape * 1e5), 61), u = Math.cos(an) * hx * far, w = Math.sin(an) * hz * far, ox = u * c - w * s, oz = u * s + w * c;
            if (i > 0) {
                // (the middle of it even, then thinning out to its edge)
                v(x, y, z, rgb, a); v(x, y, z, rgb, a); v(x + px * .4, y, z + pz * .4, rgb, a * .8); v(x + ox * .4, y, z + oz * .4, rgb, a * .8);
                v(x + px * .4, y, z + pz * .4, rgb, a * .8); v(x + px, y, z + pz, rgb, 0); v(x + ox, y, z + oz, rgb, 0); v(x + ox * .4, y, z + oz * .4, rgb, a * .8);
            }
            px = ox; pz = oz;
        }
    }

    private static void lay(double t, float dt, int kind, double apart, double reach, double much, double base) {
        double gx = blown * (kind == 0 ? 1.5 : 1.1), gz = blown * .55;
        int n = (int) Math.ceil(reach / apart), cx = (int) Math.floor((cam.x - gx) / apart), cz = (int) Math.floor((cam.z - gz) / apart);
        for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) {
            long u = cx + i, w = cz + j;
            double x = (u + .15 + .7 * hash(u, w, 40 + kind)) * apart + gx - cam.x, z = (w + .15 + .7 * hash(u, w, 42 + kind)) * apart + gz - cam.z, d = Math.hypot(x, z);
            if (d > reach) continue;
            Bank b = BANKS.computeIfAbsent((u << 33) ^ ((w & 0xFFFFFFFFL) << 1) ^ kind, k -> new Bank());
            boolean fresh = frame - b.seen > 3;
            b.seen = frame;
            int top = top(x + cam.x, z + cam.z);
            // Nowhere up on the roofs; and where there's less of it, fewer banks.
            double want = top > base + 3.2 || top < base - 10 ? 0 : ease((much * 1.25 - hash(u, w, 44 + kind) * .75) / .4) * ease((clouds(u * .31 + 3, w * .31 + t * .015) - .28) / .2);
            b.y = Double.isNaN(b.y) || fresh || want == 0 && b.much < .02 ? want == 0 ? b.y : top : b.y + (want == 0 ? 0 : (top - b.y) * (1 - Math.exp(-dt * 1.2)));
            b.much = fresh ? want : b.much + (want - b.much) * (1 - Math.exp(-dt * (want == 0 ? 2.4 : 1)));
            if (b.much < .01 || Double.isNaN(b.y)) continue;
            int lumps = kind == 0 ? d > 30 ? 9 : 14 + (int) (hash(u, w, 46) * 8) : 8 + (int) (hash(u, w, 47) * 6);
            double tall = kind == 0 ? .75 + .5 * is[TALL] : 1;
            for (int q = 0; q < lumps && count < MOST; q++) {
                double h1 = hash(u * 31 + q, w, 50 + kind), h2 = hash(u, w * 31 + q, 52 + kind), h3 = hash(u + q * 17, w - q * 5, 54 + kind), swell = .86 + .14 * Math.sin(t * (.25 + .3 * h1) + h2 * 20);
                double px, py, pz, hx, hy, hz;
                if (kind == 0) { // heaped: the big ones in the middle and low, small ones at the edges and on top
                    double out = q == 0 ? 0 : .35 + 2.7 * h1, an = h2 * Math.PI * 2, big = (q == 0 ? .8 : mix(.72, .2, (out - .35) / 2.7) * (.7 + .6 * h3)) * (d > 30 ? 1.45 : 1) * swell;
                    px = Math.cos(an) * out; pz = Math.sin(an) * out;
                    hx = big * (1 + .35 * h3); hz = big * (1 + .35 * h1); hy = big * .7;
                    py = .1 + hy + h3 * h3 * 2.3 * tall * (1 - .6 * (out - .35) / 2.7) + .12 * Math.sin(t * .4 + h1 * 9);
                } else {
                    double out = 2.3 * Math.sqrt(h1), an = h2 * Math.PI * 2;
                    px = Math.cos(an) * out * 1.4; pz = Math.sin(an) * out;
                    hx = (1.3 + 1.3 * h3) * swell; hz = (.6 + .6 * h1) * swell; hy = 0;
                    py = .05 + .42 * h3 * (1 - out / 3) + .03 * Math.sin(t * .5 + h1 * 9);
                }
                double ax = x + px, ay = b.y + py - cam.y, az = z + pz, dd = Math.sqrt(ax * ax + ay * ay + az * az);
                double a = b.much * (kind == 0 ? .19 : .17) * ease((reach - d) / (reach * .3)) * (.35 * ease((dd - 1.4) / 3) + .65 * ease((dd - 4) / (kind == 0 ? 14 : 11))) * (d < 14 ? open : 1);
                if (a < .006) continue;
                int k = count * 8;
                BL[k] = (float) ax; BL[k + 1] = (float) ay; BL[k + 2] = (float) az; BL[k + 3] = (float) hx; BL[k + 4] = (float) hy; BL[k + 5] = (float) hz; BL[k + 6] = (float) a; BL[k + 7] = (float) (.96 + .1 * h2);
                ORDER[count] = (long) (dd * 1000) << 24 | count;
                count++;
            }
        }
    }

    private static void rain(double t) {
        double much = is[RAIN], slant = .1 + is[WIND] * .2, fast = 21 + 7 * much;
        int reach = 15, cx = MathHelper.floor(cam.x), cz = MathHelper.floor(cam.z), rgb = tint(mix(.42, .80, day), mix(.48, .87, day), mix(.60, .95, day));
        double tallest = 18;
        for (int i = -reach; i <= reach; i++) for (int j = -reach; j <= reach; j++) {
            double d = Math.hypot(i, j);
            if (d > reach) continue;
            int x = cx + i, z = cz + j, top = Integer.MIN_VALUE;
            for (int k = 0; k < 2; k++) {
                double h = hash(x, z, k);
                if (hash(x, z, k + 9) > much * (k == 0 ? 1 : .75)) continue;
                double turn = h * 97 + t * fast * (.9 + .2 * hash(x, z, k + 5)) / tallest, n = Math.floor(turn), u = turn - n;
                double ox = hash(x, z, (long) n * 4 + k), oz = hash(z, x, (long) n * 4 + k + 1), y = cam.y + 9 - u * tallest;
                if (top == Integer.MIN_VALUE) top = top(x, z);
                double len = .75 + .7 * much, fade = ease((reach - d) / 5) * ease((d - .8) / 2);
                if (y > top) { // a sliver of it, on the slant
                    double wide = .0035 + d * .0011;
                    A[0] = wide; A[1] = A[2] = 0; C[0] = C[1] = 0; C[2] = wide;
                    B[0] = -slant * len * .5; B[1] = len * .5; B[2] = -slant * .2 * len;
                    block(x + ox - cam.x + B[0], y + B[1] - cam.y, z + oz - cam.z + B[2], rgb, .40 * fade, .25);
                }
                // Where one's landed: crumbs of it, jumping.
                double since = (cam.y + 9 - top) / tallest;
                if (k == 0 && since > 0 && since < 1 && d < 11) {
                    double gone = (u - since + 1) % 1 * tallest / fast;
                    if (gone < .3) splash(x + .1 + .8 * ox, top, z + .1 + .8 * oz, gone / .3, rgb, fade, h);
                }
            }
        }
    }

    private static void splash(double x, int top, double z, double k, int rgb, double fade, double h) {
        BlockPos at = BlockPos.ofFloored(x, top - 1, z);
        var shape = world.getBlockState(at).getOutlineShape(world, at);
        double y = (shape.isEmpty() ? top : top - 1 + Math.min(1, shape.getMax(net.minecraft.util.math.Direction.Axis.Y))) - cam.y;
        for (int i = 0; i < 4; i++) {
            double an = h * 40 + i * 1.7, out = (.05 + .13 * k) * (1 + .4 * (i & 1)), s = .016 * (1 - .6 * k);
            upright(s, s, s);
            block(x - cam.x + Math.cos(an) * out, y + s + (.5 + .2 * (i & 1)) * k * (1 - k), z - cam.z + Math.sin(an) * out, rgb, .7 * fade * (1 - k * k), .2);
        }
    }

    /** Somewhere in a box that goes along with the eye: the same place in the world till it leaves one side and comes in at the other. */
    private static double wrap(double p, double eye, double box) { return MathHelper.floorMod(p - eye + box / 2, box) - box / 2; }

    private static void snow(double t) {
        double box = 26, high = 16;
        int rgb = lit(0xF4F7FA), n = (int) (620 * is[SNOW]);
        for (int i = 0; i < n; i++) {
            double h = hash(i, 1, 0), g = hash(i, 2, 0), f = hash(i, 3, 0);
            double x = wrap(h * box + blown * 1.6 + Math.sin(t * (.6 + f) + i) * .45, cam.x, box), z = wrap(g * box + blown * .6 + Math.cos(t * (.5 + h) + i) * .45, cam.z, box), y = wrap(f * high - t * (.9 + .7 * g), cam.y, high), d = Math.hypot(x, z);
            if (d > 13 || d < .5 || cam.y + y < top(cam.x + x, cam.z + z)) continue;
            double s = .017 + .02 * h;
            turned(t * (.5 + g) + i, t * (.4 + h) + i * 2, s, s, s);
            block(x, y, z, rgb, .95 * ease((13 - d) / 4), .22);
        }
    }

    // ---- leaves: off the trees that are there ----

    private static final class Leaf {
        double x, y, z, px, py, pz, vx, vy, vz, turn, tip, spin, lies = -1;
        int rgb;
        float age, size;
    }

    private static final java.util.List<Leaf> LEAF = new java.util.ArrayList<>();
    /** Undersides of trees seen near by: x, y, z, colour. */
    private static final java.util.ArrayDeque<int[]> TREES = new java.util.ArrayDeque<>();
    private static final java.util.Map<net.minecraft.block.Block, Integer> KINDS = new java.util.IdentityHashMap<>();
    private static final java.util.Random R = new java.util.Random();
    private static double owed, stepped;

    /** The colour of what comes off this, or 0: it's nothing with leaves. */
    private static int leafy(net.minecraft.block.BlockState st) {
        if (st.isAir()) return 0;
        return KINDS.computeIfAbsent(st.getBlock(), b -> {
            String n = net.minecraft.registry.Registries.BLOCK.getId(b).getPath();
            return !n.startsWith("leaf_") ? 0 : n.startsWith("leaf_sakura") ? 0xE3BFC7 : n.startsWith("leaf_maple") ? 0xA0603F : n.startsWith("leaf_deep") ? 0x55764F : n.startsWith("leaf_pine") ? 0x4A6552 : 0x7A9753;
        });
    }

    /** How hard it's blowing this moment: it comes in gusts. */
    private static double gust(double t) { return Math.max(0, .35 + .75 * Math.sin(t * .43) * Math.sin(t * .19 + 1) + .35 * Math.sin(t * 1.3)) * is[WIND]; }

    private static void leaves(double t, float dt) {
        if (stepped == 0) LEAF.clear();
        // A look round for trees, a few columns at a time.
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (int k = 0; k < 24; k++) {
            int x = MathHelper.floor(cam.x + (R.nextDouble() - .5) * 84), z = MathHelper.floor(cam.z + (R.nextDouble() - .5) * 84), y = top(x, z), rgb = 0;
            for (int i = 1; i < 16; i++) {
                var st = world.getBlockState(p.set(x, y - i, z));
                int c = leafy(st);
                if (c != 0) rgb = c;
                else if (rgb != 0 && st.isAir()) { TREES.addLast(new int[] {x, y - i, z, rgb}); break; }
                else if (!st.isAir()) break;
            }
        }
        while (TREES.size() > 90) TREES.removeFirst();
        double g = gust(t), often = (.5 + 7 * is[PETALS] + 11 * is[LEAVES]) * (.25 + 1.5 * g);
        owed = Math.min(6, owed + dt * often);
        int[][] from = TREES.toArray(new int[0][]);
        while (owed >= 1 && from.length > 0) {
            owed--;
            int[] q = from[R.nextInt(from.length)];
            if (LEAF.size() > 260 || Math.hypot(q[0] - cam.x, q[2] - cam.z) > 42) continue;
            int shaken = g > .6 && R.nextInt(4) == 0 ? 5 : 1; // (a gust has a handful off at once)
            for (int i = 0; i < shaken; i++) {
                Leaf l = new Leaf();
                l.x = l.px = q[0] + R.nextDouble(); l.y = l.py = q[1] + .8 + R.nextDouble() * .15; l.z = l.pz = q[2] + R.nextDouble();
                l.turn = R.nextDouble() * 6; l.tip = R.nextDouble() * 6; l.spin = .6 + R.nextDouble();
                l.size = .045f + R.nextFloat() * .03f;
                float e = .68f + R.nextFloat() * .24f;
                l.rgb = tint((q[3] >> 16 & 255) / 255.0 * e, (q[3] >> 8 & 255) / 255.0 * e, (q[3] & 255) / 255.0 * e);
                LEAF.add(l);
            }
        }
        // They go in even steps, whatever the screen's doing.
        stepped = Math.min(stepped + dt, .25);
        if (stepped == 0) stepped = 1e-6;
        while (stepped > .05) {
            stepped -= .05;
            LEAF.removeIf(l -> !go(l, t, g, p));
        }
        double f = stepped / .05;
        for (Leaf l : LEAF) {
            double x = mix(l.px, l.x, f) - cam.x, y = mix(l.py, l.y, f) - cam.y, z = mix(l.pz, l.z, f) - cam.z, d = Math.hypot(x, z);
            if (d > 44) continue;
            double a = ease(l.age / .25) * ease((44 - d) / 8) * (l.lies > 0 ? ease((9 - l.lies) / 2) : 1);
            turned(l.turn, l.lies >= 0 ? .08 : l.tip, l.size, l.size * .16, l.size * 1.35);
            block(x, y, z, lit(l.rgb), a, .3);
        }
    }

    /** A twentieth of a second of it. False: it's gone. */
    private static boolean go(Leaf l, double t, double g, BlockPos.Mutable p) {
        l.age += .05f;
        l.px = l.x; l.py = l.y; l.pz = l.z;
        if (l.age > 40 || Math.abs(l.x - cam.x) > 50 || Math.abs(l.z - cam.z) > 50) return false;
        if (l.lies >= 0) { // on the ground: there till it fades, or a gust has it up again
            l.lies += .05;
            if (g > .8 && R.nextInt(50) == 0 && l.lies < 6) { l.lies = -1; l.vy = .07 + R.nextDouble() * .1; l.y += .05; }
            return l.lies < 9;
        }
        // Down from side to side, turning over; along with the wind when there is one.
        double sway = t * 2.3 * l.spin + l.spin * 40;
        l.vx += (.11 * g + Math.sin(sway) * .035 - l.vx) * .12;
        l.vz += (.045 * g + Math.cos(sway * .8) * .035 - l.vz) * .12;
        l.vy += (-.055 - .025 * Math.cos(sway * 2) + .03 * g * Math.sin(sway * .5) - l.vy) * .2;
        l.turn += .05 + Math.hypot(l.vx, l.vz) * 1.2;
        l.tip += (.11 + .5 * g) * l.spin * .6;
        double nx = l.x + l.vx, ny = l.y + l.vy, nz = l.z + l.vz;
        if (in(p, nx, l.y, l.z)) { nx = l.x; l.vx *= -.2; }
        if (in(p, nx, l.y, nz)) { nz = l.z; l.vz *= -.2; }
        double on = floor(p, nx, ny, nz);
        if (!Double.isNaN(on) && ny <= on + .012) {
            ny = on + .012;
            l.lies = 0;
            l.vx = l.vz = 0;
        }
        l.x = nx; l.y = ny; l.z = nz;
        return true;
    }

    private static boolean in(BlockPos.Mutable p, double x, double y, double z) {
        double on = floor(p, x, y, z);
        return !Double.isNaN(on) && on > y + .1;
    }

    /** The top of what's at this very place, or nothing. Leaves are no floor to one of their own. */
    private static double floor(BlockPos.Mutable p, double x, double y, double z) {
        p.set(MathHelper.floor(x), MathHelper.floor(y), MathHelper.floor(z));
        var st = world.getBlockState(p);
        if (st.isAir()) return Double.NaN;
        if (!st.getFluidState().isEmpty()) return p.getY() + .88;
        if (leafy(st) != 0) return Double.NaN;
        var s = st.getCollisionShape(world, p);
        if (s.isEmpty()) return Double.NaN;
        double best = Double.NaN;
        for (var b : s.getBoundingBoxes()) if (x - p.getX() >= b.minX && x - p.getX() <= b.maxX && z - p.getZ() >= b.minZ && z - p.getZ() <= b.maxZ && y - p.getY() >= b.minY - .3) best = Double.isNaN(best) ? p.getY() + b.maxY : Math.max(best, p.getY() + b.maxY);
        return best;
    }

    private static void dust(double t) {
        double box = 18, high = 8;
        int rgb = tint(mix(.6, 1, day), mix(.45, .86, day), mix(.3, .58, day));
        for (int i = 0; i < 90 * is[DUST]; i++) {
            double h = hash(i, 21, 0), g = hash(i, 22, 0), f = hash(i, 23, 0);
            double x = wrap(h * box + blown * .5 + Math.sin(t * .21 + i) * .9, cam.x, box), z = wrap(g * box + Math.cos(t * .17 + i * 2) * .9, cam.z, box), y = wrap(f * high + Math.sin(t * .13 + i * 3) * .8, cam.y, high), d = Math.hypot(x, z);
            if (d > 9 || d < .8 || cam.y + y < top(cam.x + x, cam.z + z)) continue;
            double s = .009 + .011 * h;
            turned(t * .3 + i, t * .2 + i * 2, s, s, s);
            block(x, y, z, rgb, (.25 + .45 * (.5 + .5 * Math.sin(t * (.6 + g) + i * 5))) * ease((9 - d) / 3), .15);
        }
    }

    /** The wind itself: a brushed stroke that runs along, curls over once, and is gone. */
    private static void strokes(double t) {
        int rgb = tint(mix(.5, 1, day), mix(.55, 1, day), mix(.65, 1, day));
        for (int i = 0; i < 5; i++) {
            double turn = t / (2.6 + .5 * i) + i * .37, n = Math.floor(turn), u = (turn - n) * 1.5;
            if (u > 1 || hash(i, (long) n, 31) > .8 * is[STROKES]) continue;
            double an = hash(i, (long) n, 32) * Math.PI * 2, far = 5 + 7 * hash(i, (long) n, 33), high = 1.6 + 2.6 * hash(i, (long) n, 34), big = .55 + .5 * hash(i, (long) n, 35);
            // (it stays where it began, in the world: begun round where the eye was to the nearest few blocks)
            double ox = Math.round(cam.x / 6) * 6 + Math.cos(an) * far - cam.x, oz = Math.round(cam.z / 6) * 6 + Math.sin(an) * far - cam.z;
            double oy = top(cam.x + ox, cam.z + oz) + high - cam.y;
            if (oy > 9) continue;
            double head = ease(u / .75) * 1.0, tail = ease((u - .28) / .72);
            for (int s = 0; s <= 80; s++) { // little blocks of it, one after another, big in the middle
                double w = tail + (head - tail) * s / 80.0, k = Math.sin(Math.PI * (s + .5) / 81), q = .006 + .015 * k * (.7 + .6 * hash(i, s, 36));
                double[] b = curl(w, big);
                turned(w * 9 + s, w * 7, q, q, q);
                block(ox + b[0] * .94 - 4, oy + b[1] + .05 * Math.sin(s * 2.1), oz + b[0] * .34 - 1.4, rgb, ease((1 - u) / .3) * .5 * k, .2);
            }
        }
    }

    /** Along a stroke (0..1): straight, one turn over itself, and on. */
    private static double[] curl(double w, double big) {
        if (w < .5) return new double[] {w * 10, Math.sin(w * 7) * .18};
        if (w < .82) {
            double p = (w - .5) / .32 * Math.PI * 2;
            return new double[] {5 + Math.sin(p) * big + (w - .5) * 2.2, Math.sin(3.5) * .18 + (1 - Math.cos(p)) * big};
        }
        return new double[] {5.7 + (w - .82) * 9, Math.sin(3.5) * .18 + Math.sin((w - .82) * 9) * .12};
    }
}
