package net.pglol.katamod.client.story;

import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Fighting;
import net.pglol.kata.KataCore;
import net.pglol.kata.api.client.KataClientApi;
import net.pglol.kata.client.Clock;
import net.pglol.kata.client.Fight;
import net.pglol.kata.client.Grip;
import net.pglol.kata.client.KataCam;
import net.pglol.kata.client.KataClient;
import net.pglol.kata.client.Ragdoll;
import net.pglol.kata.client.Ui;
import net.pglol.katamod.Tutorial;
import net.pglol.katamod.story.Dream;

/** The dream as it's seen: the haze it starts in, time slowing round each tip, the keys drawn on the screen, the last of it through the eyes of whoever's down, and the dark. */
public final class DreamView {
    private DreamView() {}

    /** The screen's dark, and stays it until somebody makes this false (then it clears over a moment). */
    public static boolean black;

    private static float blackNow;
    private static long blackSince, frameAt;
    /** Nobody came to lift it: it lifts by itself. */
    private static final float TOO_LONG = 30;

    /** What's going on (see Dream's constants), since when, and the two in it at the end. */
    private static int what = Dream.OFF, top, under;
    private static long since;
    private static boolean told;
    private static int thereFor;

    /** The tip that's up (-1 none): waiting for its key, or at it. */
    private static int tip = -1;
    private static boolean busy, wasHeld, early;
    private static int doneIn = -1;
    private static long tipAt, busyAt, heldAt, retryAt;
    /** The one drawn (it stays a moment, fading, once it's done). */
    private static int shown = -1;
    private static long shownAt, goneAt;
    private static boolean again;
    /** How lit each of the two keys drawn is. */
    private static final float[] LIT = new float[3];

    // ---- time ----

    private static float rate = 1, from = 1, to = 1;
    private static long rampAt;
    private static int rampFor;
    /** Chat's been asked for while nothing moves: a moment of time, for it to open in. */
    private static long nudge;

    /** How fast time's going (1 as it is, 0 stood still). */
    public static float rate() {
        if (System.nanoTime() - nudge < 120_000_000L) return Math.max(rate, 0.6f);
        return rate;
    }

    private static void pace(float a, float b, int ms) {
        from = a;
        to = b;
        rampFor = ms;
        rampAt = System.nanoTime();
        time();
    }

    private static void time() {
        rate = rampFor <= 0 ? to : Dream.ease(from, to, (System.nanoTime() - rampAt) / 1e6f / rampFor);
        Clock.pace(rate());
    }

    private static float secs(long at) {
        return (System.nanoTime() - at) / 1e9f;
    }

    /** In the dream, at any point of it. */
    public static boolean on() {
        return what >= Dream.FALLING;
    }

    // ---- told ----

    public static void init() {
        QuestView.init();
        CoreShaderRegistrationCallback.EVENT.register(c -> c.register(Identifier.of("kata", "dream"), VertexFormats.POSITION_TEXTURE, p -> program = p));
        ClientPlayNetworking.registerGlobalReceiver(Dream.Scene.ID, (m, ctx) -> {
            if (!Clock.replaying()) scene(m);
        });
        ClientPlayNetworking.registerGlobalReceiver(Dream.Tip.ID, (m, ctx) -> {
            if (!Clock.replaying()) tip(m);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> {
            reset();
            black = false;
            blackNow = 0;
        }));
        WorldRenderEvents.START.register(ctx -> time());
        ClientTickEvents.END_CLIENT_TICK.register(DreamView::tick);
        HudRenderCallback.EVENT.register((c, t) -> {
            if (Clock.replaying()) return;
            bars(c);
            keys(c);
            dark(c);
        });
        // (the dark over whatever screen's up as well: worlds loading in go by behind it)
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> ScreenEvents.afterRender(screen).register((s, c, mx, my, td) -> {
            if (MinecraftClient.getInstance().world == null || s instanceof net.minecraft.client.gui.screen.DownloadingTerrainScreen) dark(c);
        }));
        KataClientApi.camera(DreamView::camera);
    }

    private static void reset() {
        what = Dream.OFF;
        tip = shown = -1;
        busy = early = false;
        doneIn = -1;
        cut = null;
        pace(1, 1, 0);
        KeyBinding.updatePressedStates();
    }

    private static void dark(boolean atOnce) {
        black = true;
        blackSince = System.nanoTime();
        if (atOnce) blackNow = 1;
    }

    private static void scene(Dream.Scene m) {
        KataCore.LOG.info("Dream: scene {}", m.what());
        var mc = MinecraftClient.getInstance();
        switch (m.what()) {
            case Dream.OFF, Dream.GONE -> {
                boolean was = on();
                reset();
                if (mc.player != null && was) Ragdoll.stop(mc.player);
                if (m.what() == Dream.OFF) black = false;
                else dark(true);
                return;
            }
            case Dream.FALLING -> {
                reset();
                dark(false);
                told = false;
                thereFor = 0;
            }
            case Dream.HAZY -> black = false;
            case Dream.BLACK -> dark(true);
            case Dream.YOURS -> release();
            default -> { }
        }
        if (m.what() == Dream.SLAMMED || m.what() == Dream.MOUNTED) {
            top = m.a();
            under = m.b();
            cut = null;
        }
        what = m.what();
        since = System.nanoTime();
        if (locked()) KeyBinding.unpressAll();
        else KeyBinding.updatePressedStates();
    }

    private static void tip(Dream.Tip m) {
        KataCore.LOG.info("Dream: tip {}", m.which());
        for (int i = 0; i < LIT.length; i++) LIT[i] = 0;
        shown = m.which();
        shownAt = System.nanoTime();
        goneAt = 0;
        again = false;
        if (m.which() == Dream.HOLDING) return; // (nothing stops for it)
        what = Dream.YOURS;
        tip = m.which();
        tipAt = System.nanoTime();
        busy = early = false;
        doneIn = -1;
        KeyBinding.unpressAll();
        pace(rate, 0, m.ms());
        if (tip == Dream.LOCK) Fight.lockOn(-1);
    }

    // ---- the keys ----

    private static boolean locked() {
        return what == Dream.FALLING || what == Dream.HAZY || what == Dream.COMING || what >= Dream.SLAMMED;
    }

    private static KeyBinding key(int which) {
        var o = MinecraftClient.getInstance().options;
        return switch (which) {
            case Dream.DODGE -> KataClient.dodgeKey;
            case Dream.LOCK -> KataClient.lockKey;
            case Dream.GUARD -> o.useKey;
            default -> o.attackKey;
        };
    }

    private static boolean is(KeyBinding k, InputUtil.Key key) {
        return KeyBindingHelper.getBoundKeyOf(k).equals(key);
    }

    /** That key does nothing now: a tip's up that's about another, or it's a scene. (press: it's gone down; else held, or held still) */
    public static boolean stops(InputUtil.Key key, boolean press) {
        if (tip < 0 && !locked()) return false;
        var o = MinecraftClient.getInstance().options;
        if (is(o.chatKey, key) || is(o.commandKey, key)) {
            if (press) nudge = System.nanoTime();
            return false;
        }
        if (is(o.screenshotKey, key) || is(o.fullscreenKey, key)) return false;
        if (tip < 0) return true;
        if (tip == Dream.GRAB && is(o.useKey, key)) return false;
        if (!is(key(tip), key)) return true;
        if (tip == Dream.GRAB && !o.useKey.isPressed()) return true;
        if (!press || busy) return false;
        // (pressed before time's quite stopped: it goes as soon as it has, or they'd be out of the way too early)
        if (tip <= Dream.DODGE && rate > 0.08f) {
            early = true;
            return true;
        }
        begun();
        return false;
    }

    /** The key it's about has gone down: time again, as much as it takes. */
    private static void begun() {
        busy = true;
        busyAt = heldAt = System.nanoTime();
        again = false;
        if (tip == Dream.LIGHT || tip == Dream.HEAVY) {
            pace(Dream.BUSY, Dream.BUSY, 0);
            say(tip, 1);
            wasHeld = true;
        } else {
            pace(Dream.JUMP, 1, Dream.AGAIN);
            doneIn = 0; // (said once this press has been dealt with: what it does gets there first)
        }
    }

    private static void say(int which, int how) {
        if (ClientPlayNetworking.canSend(Dream.Did.ID)) ClientPlayNetworking.send(new Dream.Did(which, how));
    }

    /** It's done: everything theirs again. */
    private static void release() {
        if (tip < 0) return;
        tip = -1;
        busy = false;
        goneAt = System.nanoTime();
        pace(Math.max(rate, Dream.JUMP), 1, Dream.AGAIN);
        KeyBinding.updatePressedStates();
    }

    private static void tick(MinecraftClient mc) {
        if (what == Dream.FALLING && !told && mc.player != null && mc.world != null && mc.world.getRegistryKey() == Tutorial.WORLD) {
            // (there, the yard come in round them, and a moment for it to be drawn)
            if (mc.currentScreen == null && ++thereFor > 25) {
                told = true;
                say(-1, 0);
            }
        }
        if (tip < 0 || !busy) return;
        if (doneIn >= 0) {
            if (doneIn-- > 0) return;
            say(tip, 2);
            release();
            return;
        }
        boolean held = mc.options.attackKey.isPressed();
        if (held && secs(busyAt) * Dream.BUSY < Fighting.FULL_CHARGE + 0.2f) return; // (held right through, it's gone by itself)
        if (wasHeld) {
            wasHeld = false;
            heldAt = System.nanoTime() - heldAt; // (from here on: how long it was held)
            retryAt = System.nanoTime();
        }
        boolean heavy = heldAt / 1e9f * Dream.BUSY >= Fighting.HEAVY_AFTER + 0.03f;
        if (tip == Dream.LIGHT || heavy) {
            say(tip, 2);
            release();
        } else if (secs(retryAt) > 0.7f) { // (let go too soon, that was a light: once that's through, once more)
            busy = false;
            again = true;
            say(tip, 0);
            pace(rate, 0, 200);
        }
    }

    // ---- every frame, over the world ----

    private static ShaderProgram program;
    private static Framebuffer copy;

    private static float haze() {
        return switch (what) {
            case Dream.FALLING, Dream.HAZY -> 1;
            case Dream.COMING -> 1 - MathHelper.clamp(secs(since) / 1.1f, 0, 1);
            default -> 0;
        };
    }

    /** The haze, over the world once it's drawn and under the HUD. */
    public static void after() {
        if (tip >= 0 && early && !busy && rate <= 0.08f) { // (the press that came too soon)
            early = false;
            KeyBinding.onKeyPressed(KeyBindingHelper.getBoundKeyOf(key(tip)));
        }
        float k = haze();
        if (k <= 0 || program == null || Clock.replaying()) return;
        k = k * k * (3 - 2 * k);
        Framebuffer main = MinecraftClient.getInstance().getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        if (copy == null) copy = new SimpleFramebuffer(w, h, false, MinecraftClient.IS_SYSTEM_MAC);
        else if (copy.textureWidth != w || copy.textureHeight != h) copy.resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
        GlStateManager._glBindFramebuffer(GlConst.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GlConst.GL_DRAW_FRAMEBUFFER, copy.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GlConst.GL_COLOR_BUFFER_BIT, GlConst.GL_NEAREST);
        main.beginWrite(false);
        program.getUniformOrDefault("Much").set(k, secs(since) % 600, (float) w, (float) h);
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
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    // ---- the camera at the end ----

    /** Where it's been cut to, eased along from there. */
    private static KataCam.Cam cut;
    private static long cutAt;

    private static KataCam.Cam camera(float td, KataCam.Cam was) {
        if (what != Dream.SLAMMED && what != Dream.MOUNTED && what != Dream.BLACK) return was;
        var mc = MinecraftClient.getInstance();
        if (mc.world == null || !(mc.world.getEntityById(top) instanceof LivingEntity a) || !(mc.world.getEntityById(under) instanceof LivingEntity b)) return cut != null ? cut : was;
        float t = secs(since), dt = cut == null ? 1 : MathHelper.clamp(secs(cutAt), 0.001f, 0.1f);
        cutAt = System.nanoTime();
        Vec3d at = a.getLerpedPos(td), eye, look;
        if (what == Dream.SLAMMED) {
            // From the side, low, closing in on the two of them as the body goes up and over.
            // (From whichever side there's the whole yard to stand back in. Which way they face takes a moment to be heard.)
            if (t < 0.2f) cut = null;
            if (cut == null) side = a.getYaw(td);
            Vec3d fwd = Vec3d.fromPolar(0, side), right = new Vec3d(-fwd.z, 0, fwd.x);
            if (right.dotProduct(new Vec3d(Math.round(at.x / 1000) * 1000 - at.x, 0, -at.z)) < 0) right = right.negate();
            eye = at.add(fwd.multiply(1.5)).add(right.multiply(3.5 - 0.5 * Math.min(1, t / 1.4))).add(0, 0.75, 0);
            look = at.add(fwd.multiply(0.5)).add(0, 1.15 - 0.35 * MathHelper.clamp((t - 0.9f) / 0.4f, 0, 1), 0);
        } else {
            // Out of the eyes of whoever's on the ground, up at the one coming down onto them.
            Vec3d head = KataClientApi.head(b, td), over = at.add(0, a.getStandingEyeHeight() * (1 - 0.34 * ease((t - 0.45f) / 0.5f)), 0);
            Vec3d flat = over.subtract(head).multiply(1, 0, 1);
            eye = head.add(0, 0.27, 0).add(flat.lengthSquared() < 1e-4 ? Vec3d.ZERO : flat.normalize().multiply(0.1));
            look = over;
        }
        Vec3d d = look.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalLength()));
        if (cut != null) { // (a head's never quite still, and a blow moves it: followed, not stuck to)
            float k = 1 - (float) Math.exp(-dt * 11);
            Vec3d e = new Vec3d(cut.x(), cut.y(), cut.z()).lerp(eye, k);
            eye = e;
            yaw = cut.yaw() + MathHelper.wrapDegrees(yaw - cut.yaw()) * k;
            pitch = cut.pitch() + (pitch - cut.pitch()) * k;
        }
        return cut = new KataCam.Cam(eye.x, eye.y, eye.z, yaw, pitch);
    }

    private static float side;

    private static float ease(float k) {
        k = MathHelper.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    // ---- on the screen ----

    private static void bars(DrawContext c) {
        float k = what == Dream.SLAMMED || what == Dream.MOUNTED || what == Dream.BLACK ? what == Dream.SLAMMED ? ease(secs(since) / 0.25f) : 1 : what == Dream.HAZY ? 1 : what == Dream.COMING ? 1 - ease(secs(since) / 0.5f) : 0;
        if (k <= 0) return;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight(), b = Math.round(h * 0.11f * k);
        c.getMatrices().push();
        c.getMatrices().translate(0, 0, 450);
        c.fill(0, 0, w, b, 0xFF000000);
        c.fill(0, h - b, w, h, 0xFF000000);
        c.getMatrices().pop();
    }

    private static void dark(DrawContext c) {
        float dt = MathHelper.clamp(secs(frameAt), 0, 0.1f);
        frameAt = System.nanoTime();
        blackNow = MathHelper.clamp(blackNow + (black ? dt / 0.5f : -dt / 0.9f), 0, 1);
        if (black && secs(blackSince) > TOO_LONG && what != Dream.FALLING) {
            KataCore.LOG.warn("Dream: nobody lifted the dark, so it's lifted itself");
            black = false;
        }
        if (blackNow <= 0) return;
        c.getMatrices().push();
        c.getMatrices().translate(0, 0, 900);
        c.fill(0, 0, c.getScaledWindowWidth(), c.getScaledWindowHeight(), Ui.alpha(0, ease(blackNow)));
        c.draw();
        c.getMatrices().pop();
    }

    private static final String[] NAMES = {"Dodge", "Strike", "Heavy strike", "Lock on", "Guard", "Grab", "You've got them"};
    private static final String[] SAYS = {"Out of the way, just before it lands", "A click: quick, and another after it", "Hold it, and let go", "Keep your eyes on one of them",
        "Just as it lands, and it's turned aside", "Hold guard, and strike", "Wear them down, then drag them, or throw them"};

    private static float keyAlpha;

    /** What the tip's about, drawn as the keys it's really on. */
    private static void keys(DrawContext c) {
        if (shown < 0) return;
        var mc = MinecraftClient.getInstance();
        boolean holding = shown == Dream.HOLDING;
        if (holding && goneAt == 0 && (secs(shownAt) > 7 || secs(shownAt) > 1.5f && !Grip.holding())) goneAt = System.nanoTime();
        float in = ease(secs(shownAt) / 0.35f), out = goneAt == 0 ? 1 : 1 - ease((secs(goneAt) - 0.35f) / 0.45f), a = in * out;
        if (goneAt != 0 && out <= 0 || what >= Dream.SLAMMED) {
            shown = -1;
            return;
        }
        keyAlpha = a;
        var o = mc.options;
        KeyBinding[] ks = switch (shown) {
            case Dream.GRAB -> new KeyBinding[] {o.useKey, o.attackKey};
            case Dream.HOLDING -> new KeyBinding[] {o.attackKey, Grip.grabKey, o.useKey};
            default -> new KeyBinding[] {key(shown)};
        };
        boolean hold = shown == Dream.HEAVY || shown == Dream.GUARD;
        // Lit as it goes down, and a moment after.
        float step = MathHelper.clamp(secs(litAt), 0, 0.1f);
        litAt = System.nanoTime();
        for (int i = 0; i < ks.length; i++) {
            boolean down = ks[i].isPressed() || !holding && ks.length == 1 && busy && secs(busyAt) < 0.25f || ks.length == 2 && i == 1 && goneAt != 0 && secs(goneAt) < 0.2f;
            LIT[i] += ((down ? 1 : 0) - LIT[i]) * (1 - (float) Math.exp(-step * (down ? 26 : 6)));
        }
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        float cx = w / 2f, cy = h * 0.69f + 5 * (1 - in);
        c.getMatrices().push();
        c.getMatrices().translate(0, 0, 300);
        Ui.batch(c, () -> {
            // (a soft dark behind it, so it's read over anything)
            for (int i = 0; i < 9; i++) c.fill((int) cx - 122 + i * 9, (int) cy - 27 + i, (int) cx + 122 - i * 9, (int) cy + 47 - i, Ui.alpha(0x0B0A09, 0.055f * a));
            float all = 0, gap = 9;
            for (KeyBinding k : ks) all += width(mc, k);
            all += (ks.length - 1) * gap;
            float x = cx - all / 2;
            for (int i = 0; i < ks.length; i++) {
                float kw = width(mc, ks[i]);
                // (waiting: it breathes, and the one that's held looks held)
                float ask = goneAt != 0 || holding ? 0 : 0.5f + 0.5f * MathHelper.sin(secs(shownAt) * 4.2f - i * 1.1f);
                boolean first = ks.length == 2 && i == 0;
                draw(c, mc, ks[i], x + kw / 2, cy, LIT[i], ask, hold || first ? heldPart(first) : -1);
                x += kw;
                if (i < ks.length - 1) {
                    String and = holding ? "" : "+";
                    Ui.text(c, mc.textRenderer, and, x + gap / 2 - 2.5f, cy - 4, 1, Ui.alpha(0xCFC8B8, Math.max(0.03f, a * 0.8f)));
                    x += gap;
                }
            }
        });
        var tr = mc.textRenderer;
        String name = NAMES[shown], says = again && shown == Dream.HEAVY ? "Longer: hold it till the arm's right back" : SAYS[shown];
        float s = 1.25f;
        Ui.text(c, tr, name, cx - tr.getWidth(name) * s / 2, cy + 21, s, Ui.alpha(0xF2ECE0, Math.max(0.03f, a)));
        Ui.text(c, tr, says, cx - tr.getWidth(says) * 0.85f / 2, cy + 35, 0.85f, Ui.alpha(0xB9B2A2, Math.max(0.03f, a)));
        c.getMatrices().pop();
    }

    private static long litAt;

    /** How far a hold's got (0..1). */
    private static float heldPart(boolean first) {
        if (first) return MinecraftClient.getInstance().options.useKey.isPressed() ? 1 : 0;
        if (shown == Dream.GUARD) return LIT[0];
        return goneAt != 0 ? 1 : busy && wasHeld ? MathHelper.clamp(secs(busyAt) * Dream.BUSY / Fighting.HEAVY_AFTER, 0, 1) : 0;
    }

    private static boolean mouse(KeyBinding k) {
        InputUtil.Key b = KeyBindingHelper.getBoundKeyOf(k);
        return b.getCategory() == InputUtil.Type.MOUSE && b.getCode() <= 2;
    }

    private static String name(KeyBinding k) {
        String s = k.getBoundKeyLocalizedText().getString();
        return s.length() > 14 ? s.substring(0, 14) : s;
    }

    private static float width(MinecraftClient mc, KeyBinding k) {
        return mouse(k) ? 22 : Math.max(26, mc.textRenderer.getWidth(name(k)) + 16);
    }

    private static void draw(DrawContext c, MinecraftClient mc, KeyBinding k, float cx, float cy, float lit, float ask, float held) {
        int gold = 0xE8AE4E, hot = 0xFFE9B0, ink = 0x1B1916, face = 0xE9E2D2;
        float a = keyAlpha, glow = Math.max(lit, ask * 0.28f);
        if (mouse(k)) {
            int code = KeyBindingHelper.getBoundKeyOf(k).getCode(); // 0 left, 1 right, 2 the wheel
            float w = 21, h = 31, x = cx - w / 2, y = cy - h / 2 + lit * 0.7f;
            shine(c, x, y, w, h, 9, gold, glow * a);
            round(c, x - 1, y - 1, w + 2, h + 2, 10, 10, Ui.alpha(ink, a * 0.9f));
            round(c, x, y, w, h, 9.5f, 10, Ui.alpha(face, a));
            // Its two buttons, the one that's meant in colour, and the wheel between them.
            for (int b = 0; b < 2; b++) {
                boolean it = b == code;
                int col = it ? mix(mix(face, gold, 0.55f + 0.25f * ask), hot, lit) : 0xD3CBBA;
                half(c, x, y, w, 13, 9.5f, b == 0, Ui.alpha(col, a));
            }
            rect(c, x, y + 13, w, 0.8f, Ui.alpha(0x6E675A, a));
            rect(c, cx - 0.4f, y, 0.8f, 13, Ui.alpha(0x6E675A, a));
            round(c, cx - 1.8f, y + 3.5f, 3.6f, 6.5f, 1.8f, 1.8f, Ui.alpha(code == 2 ? mix(gold, hot, lit) : 0x4A453C, a));
        } else {
            String s = name(k);
            float w = width(mc, k), h = 22, x = cx - w / 2, y = cy - h / 2, down = lit * 2.2f;
            shine(c, x, y, w, h + 3, 5, gold, glow * a);
            round(c, x - 1, y - 1 + down, w + 2, h + 5 - down, 6, 6, Ui.alpha(ink, a * 0.9f));
            round(c, x, y + 3, w, h, 5, 5, Ui.alpha(0x9C9483, a)); // (its side, seen under it till it's pressed in)
            round(c, x, y + down, w, h, 5, 5, Ui.alpha(mix(0xCFC7B5, gold, lit * 0.8f), a));
            round(c, x + 2, y + 1 + down, w - 4, h - 4, 4, 4, Ui.alpha(mix(mix(face, gold, 0.18f * ask), hot, lit), a));
            c.getMatrices().push();
            c.getMatrices().translate(cx - mc.textRenderer.getWidth(s) / 2f, y + 6 + down, 1);
            c.drawText(mc.textRenderer, s, 0, 0, Ui.alpha(0x2A261F, Math.max(0.03f, a)), false);
            c.getMatrices().pop();
        }
        if (held >= 0) { // (held: a line under it that fills)
            float w = width(mc, k) - 4, y = cy + 17.5f;
            rect(c, cx - w / 2, y, w, 1.5f, Ui.alpha(0xE9E2D2, a * 0.25f));
            rect(c, cx - w / 2, y, w * held, 1.5f, Ui.alpha(mix(gold, hot, lit), a));
        }
    }

    private static int mix(int a, int b, float k) {
        k = MathHelper.clamp(k, 0, 1);
        int r = (int) MathHelper.lerp(k, a >> 16 & 255, b >> 16 & 255), g = (int) MathHelper.lerp(k, a >> 8 & 255, b >> 8 & 255), l = (int) MathHelper.lerp(k, a & 255, b & 255);
        return r << 16 | g << 8 | l;
    }

    // (shapes, to a quarter of a pixel)
    private static void rect(DrawContext c, float x, float y, float w, float h, int col) {
        c.getMatrices().push();
        c.getMatrices().scale(0.25f, 0.25f, 1);
        c.fill(Math.round(x * 4), Math.round(y * 4), Math.round((x + w) * 4), Math.round((y + h) * 4), col);
        c.getMatrices().pop();
    }

    private static float in(float r, float from) {
        return from >= r ? 0 : r - (float) Math.sqrt(Math.max(0, r * r - (r - from) * (r - from)));
    }

    /** With round corners: this much at the top, that at the bottom. */
    private static void round(DrawContext c, float x, float y, float w, float h, float top, float foot, int col) {
        for (float j = 0; j < top; j += 0.25f) {
            float i = in(top, j + 0.125f);
            rect(c, x + i, y + j, w - 2 * i, 0.25f, col);
        }
        rect(c, x, y + top, w, h - top - foot, col);
        for (float j = 0; j < foot; j += 0.25f) {
            float i = in(foot, j + 0.125f);
            rect(c, x + i, y + h - j - 0.25f, w - 2 * i, 0.25f, col);
        }
    }

    /** One of a mouse's buttons: half of its top. */
    private static void half(DrawContext c, float x, float y, float w, float h, float r, boolean left, int col) {
        for (float j = 0; j < h; j += 0.25f) {
            float i = in(r, j + 0.125f);
            if (left) rect(c, x + i, y + j, w / 2 - i, 0.25f, col);
            else rect(c, x + w / 2, y + j, w / 2 - i, 0.25f, col);
        }
    }

    private static void shine(DrawContext c, float x, float y, float w, float h, float r, int col, float much) {
        if (much <= 0.01f) return;
        for (int i = 6; i >= 1; i--) round(c, x - i * 1.5f, y - i * 1.5f, w + i * 3, h + i * 3, r + i * 1.5f, r + i * 1.5f, Ui.alpha(col, much * 0.11f));
    }
}
