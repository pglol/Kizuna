package net.pglol.kata.client;

import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.KataNet;
import net.pglol.kata.api.KataApi;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Focus: everyone has it. Press and a pulse goes out from you; the world sinks to dusk behind it and is heard instead of
 * seen, pixel by pixel. What's lying about answers, in the place they're in and no
 * further (no thing comes through a wall or a floor). So does everyone's chi, through walls too, the stronger the further: a small thing cupped in
 * the chest, theirs and nobody else's; or all of it, if they've let it out. Hold it and it goes on asking.
 * A mod on the server can put its own things in front of it (see KataApi.onFocus).
 */
public final class Focus {
    private Focus() {}

    /** How far an ordinary soul is felt through a wall (blocks). */
    private static final double SOUL = 13;
    /** How far it reaches, how fast it goes (blocks, a second), how long it's kept up after the last pulse (seconds). */
    private static final float REACH = 40, SPEED = 27, LAST = 6.5f, AGAIN = 2.1f;

    private static KeyBinding key;
    private static ShaderProgram program;
    private static Framebuffer depth, picture;
    private static final Matrix4f turned = new Matrix4f(), seen = new Matrix4f();
    private static boolean caught;

    private static long pulse, frame;
    /** Whose it is, and where. */
    private static Object world, me;
    private static float dusk, ever;
    private static Vec3d from = Vec3d.ZERO;
    /** What's been found, and when it first answered. */
    private static final Map<Long, Long> FOUND = new HashMap<>();

    private record Answer(Vec3d at, int rgb, long time) { }

    private static final List<Answer> ANSWERS = new ArrayList<>();
    private static List<KataApi.Mark> marks = List.of();
    /** A tag to put on the screen this frame: where in the world, its name, what sort of thing, gold or red, a way (a line up from there), how long it's been there, a person. */
    private record Word(Vec3d at, String text, String sort, boolean gold, boolean always, float age, boolean person) { }

    private static final List<Word> WORDS = new ArrayList<>();

    static void init() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.focus", InputUtil.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_4, "category.kata_core"));
        CoreShaderRegistrationCallback.EVENT.register(ctx -> ctx.register(Identifier.of("kata_core", "focus"), VertexFormats.POSITION_TEXTURE, p -> program = p));
    }

    static void tick(MinecraftClient mc) {
        if (mc.world != world || mc.player != me) {
            // (none of it is carried into another world, or another life)
            world = mc.world;
            me = mc.player;
            pulse = 0;
            dusk = ever = flood = showing = gaze = 0;
            FOUND.clear();
            SIGHT.clear();
            ANSWERS.clear();
            WORDS.clear();
            PEOPLE.clear();
            marks = List.of();
        }
        if (mc.player == null) return;
        boolean asked = false;
        while (key.wasPressed()) asked = true;
        float since = since();
        if (mc.currentScreen != null || mc.player.isSpectator() || !mc.player.isAlive()) return;
        if (asked && since > 0.5f || key.isPressed() && since > AGAIN) pulse(mc);
    }

    private static float since() {
        return pulse == 0 ? 1e6f : (System.nanoTime() - pulse) / 1e9f;
    }

    private static void pulse(MinecraftClient mc) {
        pulse = System.nanoTime();
        from = mc.player.getPos().add(0, 1.1, 0);
        ANSWERS.clear();
        if (dusk < 0.05f) {
            ever = 0;
            FOUND.clear();
            SIGHT.clear();
            marks = List.of();
        }
        Fight.send(KataNet.FOCUS, 0, 0);
        mc.world.playSound(from.x, from.y, from.z, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 0.7f, 0.5f, false);
        mc.world.playSound(from.x, from.y, from.z, SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.PLAYERS, 0.5f, 1.5f, false);
    }

    /** On, or still going down. */
    static boolean looking() {
        return dusk >= 0.01f || since() < LAST;
    }

    /** In it now (whatever else is written on the screen about things lying around stays out of its way). */
    public static boolean deep() {
        return dusk > 0.3f;
    }

    static void sensed(List<KataApi.Mark> all) {
        marks = all;
    }

    /** The world's been drawn: how far off everything is, before the hand goes over it. */
    static void depth(Matrix4f view, Matrix4f projection) {
        caught = false;
        if (dusk < 0.01f && since() > LAST) return;
        Framebuffer main = MinecraftClient.getInstance().getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        depth = sized(depth, w, h);
        turned.set(view);
        seen.set(projection);
        GlStateManager._glBindFramebuffer(GlConst.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GlConst.GL_DRAW_FRAMEBUFFER, depth.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GlConst.GL_DEPTH_BUFFER_BIT, GlConst.GL_NEAREST);
        main.beginWrite(false);
        caught = true;
    }

    private static Framebuffer sized(Framebuffer f, int w, int h) {
        if (f == null) return new SimpleFramebuffer(w, h, true, MinecraftClient.IS_SYSTEM_MAC);
        if (f.textureWidth != w || f.textureHeight != h) f.resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
        return f;
    }

    private static float[] rgb(int c) {
        return new float[] {(c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f};
    }

    /** How flooded it is with somebody's (0..1), from where (from the eye), in what colours. */
    private static float flood;
    private static Vec3d flooding = Vec3d.ZERO;
    private static int[] dyes = {0, 0};

    /** How far off somebody bursting is still a light (blocks), and how much of it is left by there. */
    private static final double SHINES = 190;

    private static double lost(double far) {
        return MathHelper.clamp((SHINES - far) / 40, 0, 1) / (1 + Math.pow(far / 45, 1.5));
    }

    /** Over the finished world, under everything on the screen. */
    public static void render(float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        WORDS.clear();
        long now = System.nanoTime();
        float dt = frame == 0 ? 0 : MathHelper.clamp((now - frame) / 1e9f, 0, 0.1f), t = since();
        frame = now;
        boolean on = mc.player != null && t < LAST;
        dusk += ((on ? 1 : 0) - dusk) * (1 - (float) Math.exp(-dt * (on ? 9 : 4.5f)));
        if (!on && dusk < 0.01f) {
            dusk = gaze = 0;
            PEOPLE.clear();
            return;
        }
        // What's found comes up with it and is gone as it ends, not after.
        showing = MathHelper.clamp(showing + (on && t < LAST - 0.55f ? 2.2f : -1.8f) * dt, 0, 1);
        if (program == null || !caught || mc.player == null || mc.world == null) return;
        caught = false;
        float wave = t * SPEED;
        ever = Math.min(400, Math.max(ever, wave + (t > 1 ? (t - 1) * 60 : 0)));
        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        List<Runnable> found = new ArrayList<>();
        look(mc, cam, now, td, found);
        attend(mc, cam, dt);

        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        picture = sized(picture, w, h);
        GlStateManager._glBindFramebuffer(GlConst.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GlConst.GL_DRAW_FRAMEBUFFER, picture.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GlConst.GL_COLOR_BUFFER_BIT, GlConst.GL_NEAREST);
        people(cam, td);
        Drawn.done();
        main.beginWrite(false);
        int tint = Look.mine(Look.TINT), style = Spirit.it.form(net.minecraft.client.MinecraftClient.getInstance().player);
        program.getUniformOrDefault("Back").set(new Matrix4f(seen).mul(turned).invert());
        Vec3d o = from.subtract(cam);
        program.getUniformOrDefault("From").set((float) o.x, (float) o.y, (float) o.z);
        program.getUniformOrDefault("Grid").set((float) (cam.x - Math.floor(cam.x / 64) * 64), (float) (cam.y - Math.floor(cam.y / 64) * 64), (float) (cam.z - Math.floor(cam.z / 64) * 64));
        program.getUniformOrDefault("Wave").set(wave, ever, dusk, (float) (now / 1e9 % 1000));
        float[] low = rgb(mix(Spirit.BODY[tint], 0x18204A, 0.62f)), high = rgb(mix(Spirit.BODY[tint], Spirit.EDGE[tint], 0.6f));
        program.getUniformOrDefault("Low").set(low[0], low[1], low[2]);
        program.getUniformOrDefault("High").set(high[0], high[1], high[2]);
        program.getUniformOrDefault("Gaze").set(gaze);
        // Somebody's aura forced out: open to it as this is, it comes in like the light at the end of a tunnel.
        Vec3d source = Vec3d.ZERO;
        double most = 0;
        int dye = 0, bright = 0;
        for (var e : mc.world.getPlayers()) {
            double shine = e == mc.player ? 0 : Spirit.it.shine(e.getId());
            if (shine <= 0.01) continue;
            double far = e.distanceTo(mc.player), k = Math.min(0.96, 0.72 * shine * lost(far));
            if (k <= most) continue;
            most = k;
            source = chest(e, td).subtract(cam);
            int c = MathHelper.clamp(Look.of(e, Look.TINT), 0, Spirit.BODY.length - 1);
            dye = Spirit.BODY[c];
            bright = mix(Spirit.EDGE[c], 0xFFFFFF, 0.35f);
        }
        flood += (float) ((most - flood) * (1 - Math.exp(-dt * (most > flood ? 14 : 2.6))));
        if (most > 0) {
            flooding = source;
            dyes = new int[] {dye, bright};
        }
        float[] d0 = rgb(dyes[0]), d1 = rgb(dyes[1]);
        program.getUniformOrDefault("Flood").set((float) flooding.x, (float) flooding.y, (float) flooding.z, flood < 0.01f ? 0 : flood * dusk);
        program.getUniformOrDefault("Dye").set(d0[0], d0[1], d0[2]);
        program.getUniformOrDefault("Bright").set(d1[0], d1[1], d1[2]);
        float[] at = new float[32], hue = new float[32];
        java.util.Arrays.fill(at, -1);
        ANSWERS.removeIf(a -> now - a.time > 1_200_000_000L);
        for (int i = 0; i < 8 && i < ANSWERS.size(); i++) {
            Answer a = ANSWERS.get(ANSWERS.size() - 1 - i);
            Vec3d r = a.at.subtract(cam);
            float[] c = rgb(a.rgb);
            at[i * 4] = (float) r.x;
            at[i * 4 + 1] = (float) r.y;
            at[i * 4 + 2] = (float) r.z;
            at[i * 4 + 3] = (now - a.time) / 1e9f;
            System.arraycopy(c, 0, hue, i * 4, 3);
        }
        for (int i = 0; i < 2; i++) {
            program.getUniformOrDefault("Ask" + i).set(new Matrix4f().set(java.util.Arrays.copyOfRange(at, i * 16, i * 16 + 16)));
            program.getUniformOrDefault("Hue" + i).set(new Matrix4f().set(java.util.Arrays.copyOfRange(hue, i * 16, i * 16 + 16)));
        }
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, picture.getColorAttachment());
        RenderSystem.setShaderTexture(1, depth.getDepthAttachment());
        RenderSystem.setShaderTexture(2, depth.getColorAttachment());
        RenderSystem.setShader(() -> program);
        var b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        b.vertex(-1, -1, 0).texture(0, 0);
        b.vertex(1, -1, 0).texture(1, 0);
        b.vertex(1, 1, 0).texture(1, 1);
        b.vertex(-1, 1, 0).texture(0, 1);
        BufferRenderer.drawWithGlobalProgram(b.end());

        // What was found goes over all of it, sorted only among itself.
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.clear(GlConst.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(seen, VertexSorter.BY_DISTANCE);
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        if (showing > 0) for (Runnable r : found) {
            fade(1);
            r.run();
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
        RenderSystem.clear(GlConst.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);
        RenderSystem.enableCull();
    }

    /** Someone in sight: how much of them has come out of the dusk, and how hard they're looked at (0..1 each, evenly). */
    private static final class Person {
        final LivingEntity e;
        final int tint;
        boolean on;
        float show, look;

        Person(LivingEntity e, int tint) {
            this.e = e;
            this.tint = tint;
        }
    }

    private static final Map<Integer, Person> PEOPLE = new HashMap<>();
    /** How hard anyone at all is being looked at: they come forward, and all the rest falls back. */
    private static float gaze;

    /** Who's being looked at: whoever they've squared up to, or whoever's nearest the middle of it (the one it was already, if it's close between them). */
    private static void attend(MinecraftClient mc, Vec3d cam, float dt) {
        var c = mc.gameRenderer.getCamera();
        Vec3d way = Vec3d.fromPolar(c.getPitch(), c.getYaw());
        Entity foe = Fight.targetEntity(mc);
        PEOPLE.values().removeIf(p -> p.e.isRemoved() || !p.e.isAlive() || p.e.isInvisible() || Dissolve.hiding(p.e.getId()) || Fx.vanished(p.e) || !p.on && p.show <= 0);
        Person best = null;
        double least = 1;
        for (Person p : PEOPLE.values()) {
            Vec3d to = p.e.getPos().add(0, p.e.getHeight() * 0.6, 0).subtract(cam);
            double far = Math.max(0.5, to.length()), along = to.dotProduct(way);
            if (!p.on || p.e == mc.player || along <= 0) continue;
            double miss = Math.sqrt(Math.max(0, far * far - along * along)) / (0.45 + far * 0.1) * (p.look > 0.3f ? 0.65 : 1) * (p.e == foe ? 0.2 : 1);
            if (miss >= least) continue;
            least = miss;
            best = p;
        }
        float most = 0;
        for (Person p : PEOPLE.values()) {
            p.show = MathHelper.clamp(p.show + (p.on ? 3.5f : -2.5f) * dt, 0, 1);
            p.look = MathHelper.clamp(p.look + (p == best ? 3.2f : -2.4f) * dt, 0, 1);
            most = Math.max(most, p.look * p.show);
            p.on = false;
        }
        // (eased down, not dropped, if the one it was is gone all at once)
        gaze = Math.max(most, gaze - 2.4f * dt);
    }

    /** Which of the picture is somebody, and whose: cut out against how far off everything is, for the dusk to be laid round. */
    private static void people(Vec3d cam, float td) {
        depth.beginWrite(false);
        RenderSystem.clearColor(0, 0, 0, 0);
        RenderSystem.clear(GlConst.GL_COLOR_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);
        if (PEOPLE.isEmpty()) return;
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(seen, VertexSorter.BY_DISTANCE);
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getRenderTypeOutlineProgram); // (all one colour, wherever the skin's anything)
        for (Person p : PEOPLE.values()) {
            float k = (float) (ease(p.show) * (0.4 + 0.6 * ease(p.look)));
            Drawn as = Drawn.of(p.e.getId());
            if (k < 0.004f || as == null) continue;
            RenderSystem.setShaderTexture(0, as.skin());
            RenderSystem.setShaderColor(1, 1, 1, k);
            var b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            as.cutout(b, turned, mix(Spirit.BODY[p.tint], Spirit.EDGE[p.tint], 0.45f));
            var built = b.endNullable();
            if (built != null) BufferRenderer.drawWithGlobalProgram(built);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }

    /** How much of what's found shows (0..1, evenly). */
    private static float showing;

    /** So much of what's drawn next, of what's showing at all. */
    private static void fade(float k) {
        float a = showing * MathHelper.clamp(k, 0, 1);
        RenderSystem.setShaderColor(1, 1, 1, Math.max(0.004f, a * a * (3 - 2 * a)));
    }

    private static void draw(Pixels px, Vec3d mid, int crest, float alpha) {
        var b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        px.draw(b, turned, mid, crest, alpha);
        var built = b.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }

    /**
     * As draw, inside someone: turned as their chest is, their size, and no deeper than they are (a body's only a quarter
     * of a block through). `out` (0..1): how far it's on its way out of them, and its own shape again.
     */
    private static void within(LivingEntity e, float td, Pixels px, Vec3d mid, int crest, double out) {
        Vec3d[] j = joints(e, td);
        Vec3d up = j[Ragdoll.NECK].subtract(j[Ragdoll.PELVIS]), across = j[Ragdoll.RS].subtract(j[Ragdoll.LS]);
        if (up.lengthSquared() < 1e-4 || across.lengthSquared() < 1e-4) {
            draw(px, mid, crest, 1);
            return;
        }
        up = up.normalize();
        across = across.subtract(up.multiply(across.dotProduct(up))).normalize();
        Vec3d deep = across.crossProduct(up);
        double k = ease(out), size = e.getHeight() / 1.8, a = MathHelper.lerp(k, 0.8 * size, 1), d = MathHelper.lerp(k, 0.42 * size, 1);
        Matrix4f m = new Matrix4f(turned).mul(new Matrix4f((float) (across.x * a), (float) (across.y * a), (float) (across.z * a), 0, (float) (up.x * a), (float) (up.y * a), (float) (up.z * a), 0,
            (float) (deep.x * d), (float) (deep.y * d), (float) (deep.z * d), 0, 0, 0, 0, 1));
        var b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        px.draw(b, m, new Vec3d(mid.dotProduct(across) / a, mid.dotProduct(up) / a, mid.dotProduct(deep) / d), crest, 1);
        var built = b.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }

    /** The glow in someone's own skin, over the dusk. */
    private static void skin(LivingEntity e, Vec3d cam, float td) {
        var b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        Spirit.it.skin(b, turned, cam, e, td);
        var built = b.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }

    /** How long since that was found (seconds; below nothing: not yet), the pulse just getting there now finding it. */
    private static float known(long id, Vec3d at, int rgb, long now, double reach) {
        Long since = FOUND.get(id);
        double d = at.distanceTo(from);
        if (since == null) {
            if (d > reach || d > Math.min(REACH, since() * SPEED) && !(reach > REACH && since() * SPEED > REACH)) return -1;
            FOUND.put(id, since = now);
            ANSWERS.add(new Answer(at, rgb, now));
            MinecraftClient mc = MinecraftClient.getInstance();
            if (ANSWERS.size() < 7) mc.world.playSound(at.x, at.y, at.z, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.35f, 0.7f + (float) Pixels.hash(id) * 0.7f, false);
        }
        return (now - since) / 1e9f;
    }

    /** What's in the same place as them (nothing's sensed through a wall, a floor or a shut door): when it was last asked, and last so. */
    private static final Map<Long, long[]> SIGHT = new HashMap<>();

    private static boolean here(MinecraftClient mc, long id, long now, Vec3d... points) {
        long[] was = SIGHT.get(id);
        if (was == null) {
            if (SIGHT.size() > 512) SIGHT.clear();
            SIGHT.put(id, was = new long[] {0, 0});
        }
        if (now - was[0] > 90_000_000L) {
            was[0] = now;
            Vec3d eye = mc.player.getEyePos();
            for (Vec3d p : points) {
                // (glass is seen through; a box is in its own way)
                var hit = mc.world.raycast(new net.minecraft.world.RaycastContext(eye, p, net.minecraft.world.RaycastContext.ShapeType.VISUAL, net.minecraft.world.RaycastContext.FluidHandling.NONE, mc.player));
                if (hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS || hit.getBlockPos().equals(net.minecraft.util.math.BlockPos.ofFloored(p))) {
                    was[1] = now;
                    break;
                }
            }
        }
        return was[1] != 0 && now - was[1] < 300_000_000L;
    }

    private static final Pixels FINE = new Pixels(Pixels.FINE), COARSE = new Pixels(Pixels.FINE * 1.8), FINEST = new Pixels(Pixels.FINE / 2), TINY = new Pixels(Pixels.FINE / 3);

    private static void look(MinecraftClient mc, Vec3d cam, long now, float td, List<Runnable> out) {
        double t = now / 1e9 % 10000;
        for (Entity e : mc.world.getEntities()) {
            double reach = Spirit.it.shine(e.getId()) > 0.01 ? SHINES : REACH; // (bursting, they're seen from as far as their light is)
            if (e.squaredDistanceTo(mc.player) > (reach + 6) * (reach + 6) || e.isInvisible() || e.isSpectator()) continue;
            if (e instanceof ItemEntity it) {
                int rgb = switch (it.getStack().getRarity()) {
                    case COMMON -> 0xF2E9CF;
                    case UNCOMMON -> 0xFFD24A;
                    case RARE -> 0x63D8FF;
                    default -> 0xE88BFF;
                };
                Vec3d at = it.getLerpedPos(td).add(0, 0.25, 0);
                if (!here(mc, e.getId(), now, at)) continue;
                float k = known(e.getId(), at, rgb, now, REACH);
                if (k < 0) continue;
                out.add(() -> thing(at, cam, rgb, k, t, 0.3, e.getId()));
                WORDS.add(new Word(at.add(0, 0.55, 0), it.getStack().getCount() > 1 ? it.getStack().getName().getString() + " x" + it.getStack().getCount() : it.getStack().getName().getString(), sort(it.getStack()), false, false, k, false));
            } else if (e instanceof LivingEntity l && l.isAlive()) {
                if (Dissolve.hiding(e.getId()) || Fx.vanished(l)) continue;
                boolean kata = Hitbox.of(e, td).size() == 10;
                int tint = kata ? MathHelper.clamp(Look.of(l, Look.TINT), 0, Spirit.BODY.length - 1) : 7, style = kata ? MathHelper.clamp(Spirit.it.form(l), 0, Spirit.FORMS.length - 1) : 1;
                // (people of the town have never chosen: it's in them all the same)
                if (kata && !(e instanceof net.minecraft.entity.player.PlayerEntity)) {
                    long id = e.getUuid().getMostSignificantBits();
                    tint = (int) (Pixels.hash(id) * Spirit.BODY.length);
                    style = (int) (Pixels.hash(id + 9) * 5);
                    int[] own = Spirit.it.leak(e.getId());
                    if (own != null) {
                        style = own[0];
                        tint = own[1];
                    }
                }
                Vec3d mid = l.getLerpedPos(td).add(0, l.getHeight() * 0.6, 0);
                // A soul comes through walls, so far: a bigger one from further (someone strong, something huge, an aura let out).
                boolean seen = e == mc.player || here(mc, e.getId(), now, mid, l.getLerpedPos(td).add(0, l.getHeight() * 0.9, 0));
                double strong = MathHelper.clamp(Math.sqrt(l.getMaxHealth() / 20) * Math.sqrt(l.getHeight() / 1.8), 0.5, 2) * (1 + 0.8 * Spirit.it.open(e.getId()));
                if (!seen && mid.distanceTo(mc.player.getEyePos()) > (reach > REACH ? reach : Math.min(REACH, SOUL * strong))) continue;
                float k = known(e.getId(), mid, Spirit.EDGE[tint], now, reach);
                if (k < 0) continue;
                int colour = tint, st = style;
                if (seen && kata && (e != mc.player || mc.gameRenderer.getCamera().isThirdPerson())) {
                    Person p = PEOPLE.computeIfAbsent(e.getId(), i -> new Person(l, colour));
                    p.on = true;
                }
                out.add(() -> soul(l, mid, cam, st, colour, kata, k, t, td));
            }
        }
        // Boxes with something kept in them.
        ChunkPos in = mc.player.getChunkPos();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            var chunk = mc.world.getChunkManager().getWorldChunk(in.x + x, in.z + z);
            if (chunk == null) continue;
            for (BlockEntity b : chunk.getBlockEntities().values()) {
                if (!(b instanceof LootableContainerBlockEntity)) continue;
                Vec3d at = b.getPos().toCenterPos();
                if (at.squaredDistanceTo(from) > 18 * 18) continue;
                if (!here(mc, b.getPos().asLong() ^ 0x5A5A5AL, now, at)) continue;
                float k = known(b.getPos().asLong() ^ 0x5A5A5AL, at, 0xC9A36A, now, 18);
                if (k < 0) continue;
                out.add(() -> thing(at, cam, 0xC9A36A, k, t, 0.52, b.getPos().asLong()));
                WORDS.add(new Word(at.add(0, 0.8, 0), b.getCachedState().getBlock().getName().getString(), "箱", true, false, k, false));
            }
        }
        for (KataApi.Mark m : marks) {
            Vec3d at = m.at();
            if (m.kind() == KataApi.Mark.WAY) {
                float k = since() - 0.25f;
                if (k < 0 && FOUND.isEmpty()) continue;
                out.add(() -> way(at, cam, m.rgb(), Math.max(0, ever > 12 ? 1 : k), t));
                double off = at.distanceTo(mc.player.getPos());
                WORDS.add(new Word(at.add(0, 2.4, 0), m.label() + "  " + (int) off + "m", m.sort(), m.rgb() != 0xE2564A, true, 9, false));
            } else {
                long id = Double.doubleToLongBits(at.x * 31 + at.y * 17 + at.z);
                if (!here(mc, id, now, at)) continue;
                float k = known(id, at, m.rgb(), now, REACH);
                if (k < 0) continue;
                if (m.kind() == KataApi.Mark.PERSON) { }
                else if (m.kind() == KataApi.Mark.HIDDEN) out.add(() -> hidden(at, cam, m.rgb(), k, t));
                else out.add(() -> thing(at, cam, m.rgb(), k, t, 0.45, (long) (at.x * 13 + at.z)));
                if (!m.label().isEmpty()) WORDS.add(new Word(at.add(0, m.kind() == KataApi.Mark.PERSON ? 0.1 : 0.7, 0), m.label(), m.sort(), m.rgb() != 0xE2564A, false, k, m.kind() == KataApi.Mark.PERSON));
            }
        }
    }

    /** Coming together out of loose pixels: 0 when it's found, 1 when it's all there. */
    private static double there(float k) {
        double u = Math.min(1, k / 0.55);
        return u * (2 - u);
    }

    private static void loose(Pixels px, double x, double y, double z, double in, long id, int rgb) {
        double h = Pixels.hash(id);
        if (h > in * 1.4) return;
        double o = (1 - in) * (1 - in) * 1.1;
        px.put(x + (Pixels.hash(id + 1) - 0.5) * o, y + (Pixels.hash(id + 2) - 0.3) * o, z + (Pixels.hash(id + 3) - 0.5) * o, rgb);
    }

    /** Something lying there: the eight corners of it, drawn in, a few pixels lifting off it. */
    private static void thing(Vec3d at, Vec3d cam, int rgb, float k, double t, double half, long id) {
        Pixels px = at.squaredDistanceTo(cam) > 196 ? COARSE : FINE;
        px.clear();
        double in = there(k), s = half * (1 + 0.06 * Math.sin(t * 3 + id)), g = px.g;
        int arm = Math.max(2, (int) (half * 0.5 / g)), hot = mix(rgb, 0xFFFFFF, 0.6f);
        for (int c = 0; c < 8; c++) {
            int sx = (c & 1) * 2 - 1, sy = (c & 2) - 1, sz = (c >> 2) * 2 - 1;
            for (int i = 0; i < arm; i++) {
                loose(px, sx * (s - i * g), sy * s, sz * s, in, id * 31 + c * 100L + i, i == 0 ? hot : rgb);
                loose(px, sx * s, sy * (s - i * g), sz * s, in, id * 37 + c * 100L + i, i == 0 ? hot : rgb);
                loose(px, sx * s, sy * s, sz * (s - i * g), in, id * 41 + c * 100L + i, i == 0 ? hot : rgb);
            }
        }
        for (int i = 0; i < 5; i++) {
            double q = (t * 0.45 + i * 0.2 + Pixels.hash(id + i)) % 1;
            if (q < 0.8) px.put((Pixels.hash(id * 3 + i) - 0.5) * half, s + q * 0.9, (Pixels.hash(id * 5 + i) - 0.5) * half, q < 0.3 ? hot : rgb);
        }
        draw(px, at.subtract(cam), -1, 1);
    }

    /** Something put out of sight on purpose: a knot of pixels turning over on itself, a thread of them up out of it. */
    private static void hidden(Vec3d at, Vec3d cam, int rgb, float k, double t) {
        Pixels px = at.squaredDistanceTo(cam) > 196 ? COARSE : FINE;
        px.clear();
        double in = there(k), a = t * 1.3, ca = Math.cos(a), sa = Math.sin(a);
        int hot = mix(rgb, 0xFFFFFF, 0.65f), n = 0;
        for (double x = -0.24; x <= 0.24; x += px.g * 0.9) for (double y = -0.3; y <= 0.3; y += px.g * 0.9) for (double z = -0.24; z <= 0.24; z += px.g * 0.9) {
            double d = Math.abs(x) + Math.abs(y) * 0.8 + Math.abs(z);
            n++;
            if (d > 0.24 || d < 0.24 - px.g * 1.6) continue;
            boolean band = Math.sin(y * 24 - t * 5) > 0.2;
            if (!band && Pixels.hash(n) < 0.6) continue;
            loose(px, x * ca - z * sa, y, x * sa + z * ca, in, n, band ? hot : rgb);
        }
        px.ball(0, 0, 0, 0.05 + 0.02 * Math.sin(t * 5), hot);
        for (double y = 0.34; y < 1.7 * in; y += px.g) if ((y * 3 - t * 1.4) % 1 < -0.45) px.put(0.05 * Math.sin(y * 6 + t * 2), y, 0.05 * Math.cos(y * 6 + t * 2), rgb);
        draw(px, at.subtract(cam), -1, 1);
    }

    /** Where you're wanted: a tall broken line of pixels climbing, seen from anywhere. */
    private static void way(Vec3d at, Vec3d cam, int rgb, double k, double t) {
        Vec3d to = at.subtract(cam);
        double d = to.length(), near = Math.min(d, 60), g = Math.max(Pixels.FINE * 2, near * 0.0034);
        Pixels px = new Pixels(g);
        int hot = mix(rgb, 0xFFFFFF, 0.6f), rows = (int) (Math.min(1, k * 2) * Math.max(14, near * 0.5) / g);
        for (int y = 0; y < rows; y++) {
            double q = ((y * g - t * 3.2) / 2.4 % 1 + 1) % 1;
            if (q > 0.62) continue;
            int wide = y * g < 1.2 && q < 0.4 ? 1 : 0;
            for (int x = -wide; x <= wide; x++) for (int z = -wide; z <= wide; z++) if (x == 0 || z == 0) px.cell(x, y, z, q < 0.14 ? hot : rgb);
        }
        int round = 28;
        double r = 0.7 + 0.25 * ((t * 0.8) % 1);
        for (int i = 0; i < round; i++) if (i % 4 != 0) px.put(Math.cos(Math.PI * 2 * i / round + t * 0.6) * r * near / Math.max(near, 12) * Math.max(1, near / 14), 0, Math.sin(Math.PI * 2 * i / round + t * 0.6) * r * Math.max(1, near / 14), rgb);
        draw(px, to.multiply(near / Math.max(0.1, d)), -1, 1);
    }

    // ---- a soul: small, cupped in the chest

    public static Vec3d chest(LivingEntity e, float td) {
        Vec3d[] j = joints(e, td);
        return j[Ragdoll.NECK].lerp(j[Ragdoll.PELVIS], 0.38);
    }

    private static Vec3d[] joints(LivingEntity e, float td) {
        Vec3d[] j = new Vec3d[Ragdoll.N];
        boolean drawn = true;
        for (int i = 0; i < j.length && drawn; i++) drawn = (j[i] = Contact.joint(e.getId(), i)) != null;
        if (drawn) return j;
        // Behind a wall it isn't drawn at all: stood there plainly, then.
        Vec3d at = e.getLerpedPos(td);
        double s = e.getHeight() / 1.8, yaw = Math.toRadians(MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw)), rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double[][] p = new double[Ragdoll.N][];
        p[Ragdoll.PELVIS] = new double[] {0, 0.72};
        p[Ragdoll.NECK] = new double[] {0, 1.4};
        p[Ragdoll.HEAD] = new double[] {0, 1.62};
        p[Ragdoll.RS] = new double[] {0.3, 1.32};
        p[Ragdoll.RE] = new double[] {0.36, 1.05};
        p[Ragdoll.RH] = new double[] {0.36, 0.78};
        p[Ragdoll.LS] = new double[] {-0.3, 1.32};
        p[Ragdoll.LE] = new double[] {-0.36, 1.05};
        p[Ragdoll.LH] = new double[] {-0.36, 0.78};
        p[Ragdoll.RHIP] = new double[] {0.12, 0.7};
        p[Ragdoll.RK] = new double[] {0.12, 0.36};
        p[Ragdoll.RF] = new double[] {0.12, 0.05};
        p[Ragdoll.LHIP] = new double[] {-0.12, 0.7};
        p[Ragdoll.LK] = new double[] {-0.12, 0.36};
        p[Ragdoll.LF] = new double[] {-0.12, 0.05};
        for (int i = 0; i < j.length; i++) j[i] = at.add(rx * p[i][0] * s, p[i][1] * s, rz * p[i][0] * s);
        return j;
    }

    private static void soul(LivingEntity e, Vec3d mid, Vec3d cam, int style, int c, boolean kata, float k, double t, float td) {
        fade(k / 0.7f);
        Vec3d[] about = new Vec3d[1];
        Pixels show = Spirit.it.show(e.getId(), about);
        if (show != null) draw(show, about[0].subtract(cam), -1, 1);
        // Let out, it's the whole of it that shows, all through them.
        if (kata) skin(e, cam, td);
        double open = Spirit.it.open(e.getId());
        Vec3d[] stood = new Vec3d[1];
        int[] top = new int[1];
        if (Spirit.it.leak(e.getId()) != null) Spirit.it.again(e.getId(), p -> draw(p, stood[0].subtract(cam), top[0], 1), stood, top);
        else if (open >= 1 && Spirit.it.again(e.getId(), p -> draw(p, stood[0].subtract(cam), top[0], 1), stood, top)) return;
        double off = mid.distanceTo(cam);
        Pixels px = off > 22 ? COARSE : off > 9 ? FINE : style == Spirit.DRAGON || style == Spirit.STORM ? TINY : FINEST;
        px.clear();
        int body = style == Spirit.NIGHT ? 0x1C1430 : Spirit.BODY[c], light = mix(Spirit.BODY[c], Spirit.EDGE[c], 0.6f), hot = mix(Spirit.EDGE[c], 0xFFFFFF, 0.6f);
        double in = there(k), hurt = 1 - MathHelper.clamp(e.getHealth() / Math.max(1, e.getMaxHealth()), 0, 1);
        // It beats: slow and even in someone whole, quick and catching in someone hurt.
        double rate = 1.05 + hurt * 1.5, beat = Math.pow(Math.max(0, Math.sin(t * Math.PI * rate + e.getId())), 8), miss = hurt > 0.5 && Pixels.hash((long) (t * rate) + e.getId()) < 0.3 ? 0.4 : 1;
        Vec3d seat = mid;
        if (kata) {
            // In the chest, everyone's: what's theirs alone is the form it takes there.
            seat = chest(e, td);
        }
        if (open > 0) {
            // On its way out, each kind its own way, and put away the same way back.
            Vec3d from = seat;
            double o = open;
            boolean out = Spirit.it.again(e.getId(), p -> draw(p, stood[0].subtract(cam), top[0], 1), stood, top);
            double left = MathHelper.clamp(1.6 - o * 2.2, 0, 1), grow = switch (style) {
                case Spirit.BLAZE -> 1 + 0.9 * Math.sin(Math.min(1, o * 1.7) * Math.PI * 0.5);
                case Spirit.SHROUD -> 1 + 0.5 * Math.min(1, o * 3);
                case Spirit.STORM -> 1 + 0.7 * Pixels.hash((long) (o * 16) * 31 + e.getId());
                case Spirit.DRAGON -> 1; // (it only uncurls: it's the same one that comes out)
                default -> Math.max(0.3, 1 - 3.2 * o); // (drawn in tight, before it goes)
            };
            if (left > 0) {
                boolean coiled = style == Spirit.DRAGON;
                Souls.draw(px, style, coiled ? 1 : grow * Math.min(1, left * 1.5), body, light, hot, t + e.getId(), coiled ? Math.min(1, o * 1.7) : 0, e.getId());
            }
            if (style == Spirit.STORM && o < 0.92) {
                // It breaks out of them, a bolt at a time.
                long tick = (long) (o * 15) * 7919 + e.getId();
                for (int q = 0; q < 2 + (int) (o * 5); q++) {
                    double a = Math.PI * 2 * Pixels.hash(tick + q * 7L), reach = (0.35 + 0.9 * o) * (0.6 + 0.5 * Pixels.hash(tick + q * 11L)), rise = 1.7 * Pixels.hash(tick + q * 13L) - 0.95;
                    Vec3d was = Vec3d.ZERO, end = new Vec3d(Math.cos(a), rise, Math.sin(a)).multiply(reach);
                    for (int n = 1; n <= 4; n++) {
                        double w = n == 4 ? 0 : 0.16 * reach * (n % 2 == 0 ? 1 : -1);
                        Vec3d to = end.multiply(n / 4.0).add(-Math.sin(a) * w, w * 0.6, Math.cos(a) * w);
                        px.line(was, to, n < 3 ? hot : light);
                        was = to;
                    }
                }
            }
            within(e, td, px, from.subtract(cam), style == Spirit.NIGHT ? light : -1, Math.min(1, o * 3));
            if (out || left > 0) return;
        }
        double r = (0.78 + 0.22 * (1 - hurt)) * (1 + 0.1 * beat * miss) * Math.max(0.3, in);
        boolean shut = e instanceof net.pglol.kata.Dummy d && d.nerve() > 0.1f && in > 0.6;
        if (shut) egg(px, 0.1, body, light, hot, t, ((net.pglol.kata.Dummy) e).nerve(), beat * miss, e.getId());
        Souls.draw(px, style, shut ? 0.62 * r : r, body, light, hot, t + e.getId(), 0, e.getId());
        // (it comes together out of the air of them, as it's first seen)
        if (in < 1) px.thin((x, y, z) -> in * 1.3);
        if (kata) within(e, td, px, seat.subtract(cam), style == Spirit.NIGHT ? light : -1, 0);
        else draw(px, seat.subtract(cam), style == Spirit.NIGHT ? light : -1, 1);
    }

    /** One pixel of the aura on its way out of the chest, `o` of the way there (0..1): where it is by now, if it's out at all. */
    public static void unfold(Pixels to, Vec3d chest, int style, double o, long id, double x, double y, double z, int rgb, int hot, int light) {
        double far = Math.sqrt(x * x + y * y + z * z);
        long lump = (long) Math.floor(x / 0.22) * 7919 + (long) Math.floor(y / 0.22) * 104729 + (long) Math.floor(z / 0.22) * 613 + id;
        switch (style) {
            case Spirit.BLAZE -> {
                // It stands up: one flame from the chest, higher and higher, then broadening and catching all the way down them.
                double front = y > -0.15 ? o * 3 - y : (o - 0.35) * 2.6 + y, s = ease((o - 0.25) / 0.65), wide = 0.14 + 0.86 * s;
                if (front > 0) to.put(chest.x + x * wide, chest.y + y, chest.z + z * wide, front < 0.14 ? light : s < 0.45 ? hot : s < 0.8 && rgb != hot ? light : rgb);
            }
            case Spirit.SHROUD -> {
                // It brims over: runs down them to the floor, and fills from there, over the chest, to the top of the head.
                double front = y < 0 ? o * 2.7 + y : (o - 0.5) * 2.9 - y, s = 0.45 + 0.55 * ease(front / 0.4);
                if (front > 0) to.put(chest.x + x * s, chest.y + y, chest.z + z * s, front < 0.1 ? hot : front < 0.2 ? light : rgb);
            }
            case Spirit.NIGHT -> {
                // It's cut free: one slice of it, then another, each all at once.
                int arm = (int) ((Math.atan2(z, x) + Math.PI) / (Math.PI * 2) * 7);
                double q = MathHelper.clamp((o - 0.1 - 0.5 * Pixels.hash(arm * 31L + id)) / 0.36, 0, 1), reach = 2.4 * (1 - Math.pow(1 - q, 3));
                if (q > 0 && far < reach) to.put(chest.x + x, chest.y + y, chest.z + z, q < 1 && reach - far < 0.09 ? light : rgb);
            }
            case Spirit.CINDER -> {
                // It takes: from the chest outward over all of them, hotter along the edge of it.
                double front = o * 2.9 - 0.25 - far + 0.22 * (Pixels.hash(lump) - 0.5);
                if (front > 0) to.put(chest.x + x, chest.y + y, chest.z + z, front < 0.2 ? hot : rgb);
            }
            case Spirit.VOID -> {
                // It opens: a hole in the chest, wider and wider, burning along its lip, and they're inside it.
                double front = 2.7 * o * o * (1.6 - 0.6 * o) - far;
                if (front > 0) to.put(chest.x + x, chest.y + y, chest.z + z, front < 0.1 ? hot : front < 0.2 ? light : rgb);
            }
            case Spirit.INFINITY -> {
                // Half the way out, and half again: each step smaller, till there's nothing left to cross.
                double step = Math.floor(o * 6), in = ease((o * 6 - step) * 1.6), front = 2.7 * (1 - Math.pow(0.42, step + in)) - far;
                if (o > 0.97 || front > 0) to.put(chest.x + x, chest.y + y, chest.z + z, front < 0.07 && o <= 0.97 ? hot : rgb);
            }
            case Spirit.BLOOM -> {
                // It swells: a fold of it, then the next, down and out from the chest.
                double a = (Math.atan2(z, x) + Math.PI) / (Math.PI * 2) * 5, fold = Math.abs(a - Math.floor(a) - 0.5) * 2, own = 0.12 * Math.floor(a);
                double front = (o - own * 0.6) * 3.4 * (1.15 - 0.55 * fold * fold) - far;
                if (o > 0.97 || front > 0) to.put(chest.x + x, chest.y + y, chest.z + z, front < 0.12 && o <= 0.97 ? hot : rgb);
            }
            case Spirit.KOTODAMA -> {
                // It rings: line after line of it going out from the chest, closer and closer together, till it's all there.
                double front = o * 3 - far, band = far * 5 - o * 9;
                if (o > 0.97 || front > 0 && band - Math.floor(band) < 0.2 + 0.8 * o * o) to.put(chest.x + x, chest.y + y, chest.z + z, front < 0.12 && o <= 0.97 ? hot : rgb);
            }
            case Spirit.MURMUR -> {
                // They fly up out of there, a few and then all of them, round, and each to its place.
                double q = ease((o - 0.55 * Pixels.hash(lump)) / 0.45), turn = (1 - q) * 3.5, ca = Math.cos(turn), sa = Math.sin(turn);
                if (q > 0) to.put(chest.x + (x * ca - z * sa) * q, chest.y + y * q + 0.5 * Math.sin(Math.PI * q), chest.z + (x * sa + z * ca) * q, q < 0.6 ? hot : rgb);
            }
            case Spirit.ONI -> {
                // It's forced through them from the chest, tearing along the edge of it.
                double front = o * 3 - 0.2 - far + 0.35 * Math.pow(Pixels.hash(lump), 3);
                if (front > 0) to.put(chest.x + x, chest.y + y, chest.z + z, front < 0.08 ? light : rgb);
            }
            default -> {
                // It flashes in and out, further from the chest every time, till it stays.
                double q = Pixels.hash(lump + (long) (o * 13) * 131);
                if (o > 0.95 || far < o * 2.6 && q < 0.25 + o * o * 0.8) to.put(chest.x + x, chest.y + y, chest.z + z, q < 0.25 * (1 - o) ? hot : rgb);
            }
        }
    }

    private static double ease(double u) {
        u = MathHelper.clamp(u, 0, 1);
        return u * u * (3 - 2 * u);
    }

    /**
     * What it's held in: a little bowl with a lip, like two hands put together, open at the top; it comes together first. It's made of
     * the same thing as what's in it, asleep: it does, small, what the aura does once it's out.
     */
    /**
     * Someone used to a fight: it's grown a shell, dark, and it's too much for it. Light stands in the cracks and comes out of
     * them, more the nearer they are to a fight and the better they are at one: like an egg that's about to open.
     */
    private static void egg(Pixels px, double r, int body, int light, int hot, double t, double nerve, double beat, long id) {
        double wide = 0.2, tall = 0.27, g = px.g, much = nerve * (0.75 + 0.25 * Math.sin(t * 2.3 + id)) + 0.35 * beat * nerve;
        int shell = mix(body, 0x06040A, 0.72f), rows = (int) Math.ceil(tall * 2 / g);
        for (int j = 0; j <= rows; j++) {
            double u = 2.0 * j / rows - 1, y = u * tall, in = Math.sqrt(Math.max(0, 1 - u * u)) * wide * (u > 0 ? 1 - 0.22 * u : 1);
            int round = Math.max(1, (int) (Math.PI * 2 * in / g * 1.25));
            for (int i = 0; i < round; i++) {
                double a = Math.PI * 2 * i / round;
                // (cracks: two families of them, crossing, each wandering its own way)
                double one = Math.abs(Math.sin(a * 1.5 + 2.2 * Math.sin(u * 4 + id) + id)), two = Math.abs(Math.sin(u * 4.6 + 1.4 * Math.sin(a * 2 + id * 0.7))), crack = Math.min(one * 0.8, two);
                double x = Math.cos(a) * in, z = Math.sin(a) * in;
                if (crack > 0.07 + 0.11 * much) {
                    px.put(x, y - 0.02, z, crack < 0.13 + 0.16 * much ? mix(shell, light, 0.3f) : shell);
                    continue;
                }
                px.put(x, y - 0.02, z, crack < 0.04 + 0.07 * much ? hot : light);
                // Out through it, here and there, coming and going.
                long own = id + (i / 2) * 131L + (j / 2) * 7919L;
                double go = Math.max(0, Math.sin(t * (1.6 + 2 * Pixels.hash(own)) + 40 * Pixels.hash(own + 1))) * much;
                if (Pixels.hash(own + 2) > 0.45) continue;
                for (double q = g; q < 0.02 + 0.07 * go; q += g) px.put(x * (1 + q / wide), y * (1 + q / tall) - 0.02, z * (1 + q / wide), q < 0.05 ? hot : light);
            }
        }
    }

    /** What sort of thing it is, in a word. */
    private static String sort(net.minecraft.item.ItemStack s) {
        var i = s.getItem();
        if (i instanceof net.minecraft.item.SwordItem || i instanceof net.minecraft.item.RangedWeaponItem || i instanceof net.minecraft.item.TridentItem || i instanceof net.minecraft.item.MaceItem) return "武器";
        if (i instanceof net.minecraft.item.ArmorItem || i instanceof net.minecraft.item.ShieldItem) return "防具";
        if (i instanceof net.minecraft.item.PotionItem) return "薬";
        if (s.contains(net.minecraft.component.DataComponentTypes.FOOD)) return "食べ物";
        if (s.contains(net.minecraft.component.DataComponentTypes.TOOL) || s.isDamageable()) return "道具";
        if (s.contains(net.minecraft.component.DataComponentTypes.STORED_ENCHANTMENTS) || s.contains(net.minecraft.component.DataComponentTypes.WRITTEN_BOOK_CONTENT) || s.isOf(net.minecraft.item.Items.BOOK)) return "書物";
        return i instanceof net.minecraft.item.BlockItem ? "建材" : "素材";
    }

    /** What's being looked at, and how long it has been (0..1, eased in and out). */
    private static Word looked;
    private static float shown;
    private static long hudAt;

    /** The tag: what's looked at, its name, small, and under it what sort of thing it is, in Kata's red or gold. Nothing else is named. */
    static void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float dt = hudAt == 0 ? 0 : Math.min(0.1f, (now - hudAt) / 1e9f);
        hudAt = now;
        if (dusk < 0.2f || mc.options.hudHidden || mc.currentScreen != null) {
            looked = null;
            shown = 0;
            return;
        }
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        Word best = null;
        double least = h * 0.075;
        for (Word o : WORDS) {
            // (it's the thing that's looked at, not the words over it: anywhere from there down to its foot, or up a way's own line)
            float[] a = spot(o.at, w, h), b = spot(o.at.add(0, o.always ? 14 : o.person ? -1.7 : -0.9, 0), w, h);
            if (a == null || b == null || o.age < 0.3f) continue;
            double x = b[0] - a[0], y = b[1] - a[1], u = MathHelper.clamp(((w / 2f - a[0]) * x + (h / 2f - a[1]) * y) / Math.max(1, x * x + y * y), 0, 1);
            double d = Math.hypot(a[0] + x * u - w / 2f, a[1] + y * u - h / 2f) + (o.always ? h * 0.02 : 0);
            if (d < least) {
                least = d;
                best = o;
            }
        }
        boolean same = best != null && looked != null && best.text.equals(looked.text) && best.at.squaredDistanceTo(looked.at) < 4;
        if (same || best != null && shown < 0.05f) looked = best;
        shown = MathHelper.clamp(shown + (same || looked == best && best != null ? 5.5f : -9) * dt, 0, 1);
        if (looked == null || shown < 0.02f) return;
        float[] at = spot(looked.at, w, h);
        if (at == null) return;
        // (its strokes are half a pixel of the screen's own scale: a size where each is a whole one, or it can't be read)
        float gui = (float) mc.getWindow().getScaleFactor(), kanji = 2 * Math.max(1, Math.round(gui * 0.4f)) / gui, a = dusk * shown * 0.95f;
        float name = Ui.width(mc.textRenderer, looked.text, 0.7f), sort = Ui.width(mc.textRenderer, looked.sort, kanji), half = Math.max(name, sort) / 2;
        float x = MathHelper.clamp(at[0], half + 6, w - half - 6), y = MathHelper.clamp(at[1] - 14 - 3 * shown, 12, h - 70);
        soft(c, mc, looked.text, x - name / 2, y, 0.7f, 0xF2ECE0, a);
        if (!looked.sort.isEmpty()) soft(c, mc, looked.sort, x - sort / 2, y + 7.5f, kanji, looked.gold ? 0xF0B04A : 0xFF6A58, a);
    }

    /** Where on the screen that is (null: behind). */
    private static float[] spot(Vec3d at, int w, int h) {
        Vec3d r = at.subtract(MinecraftClient.getInstance().gameRenderer.getCamera().getPos());
        Vector4f v = seen.transform(turned.transform(new Vector4f((float) r.x, (float) r.y, (float) r.z, 1))); // (as it was drawn, the sway of a run and all)
        return v.w < 0.1f ? null : new float[] {w / 2f * (1 + v.x / v.w), h / 2f * (1 - v.y / v.w)};
    }

    private static void soft(DrawContext c, MinecraftClient mc, String s, float x, float y, float scale, int rgb, float a) {
        int ink = (int) (a * 95) << 24 | 0x0F1012;
        for (int k = 0; k < 4; k++) Ui.text(c, mc.textRenderer, s, x + (k % 2 * 2 - 1) * 0.45f, y + (k / 2 * 2 - 1) * 0.45f, scale, ink);
        Ui.text(c, mc.textRenderer, s, x, y, scale, Math.max(4, (int) (a * 255)) << 24 | rgb);
    }

    private static int mix(int a, int b, float k) {
        return (int) MathHelper.lerp(k, a >> 16 & 255, b >> 16 & 255) << 16 | (int) MathHelper.lerp(k, a >> 8 & 255, b >> 8 & 255) << 8 | (int) MathHelper.lerp(k, a & 255, b & 255);
    }
}
