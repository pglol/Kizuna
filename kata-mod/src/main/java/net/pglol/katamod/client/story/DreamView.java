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
import net.pglol.kata.client.Contact;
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
    /** Where the one on top kneels, facing which way; the one under's angry, not frightened; when a blow last landed. */
    private static Vec3d spot = Vec3d.ZERO;
    private static float yaw;
    private static boolean angry;
    private static long struckAt;
    /** What's being said (null: nothing), and since when. */
    private static Dream.Line line;
    private static long saidAt;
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
    /** What they're at is to be their last till the tip that's coming (nothing new starts), since then; and whether they've been said to be free. */
    private static long hushAt;
    private static boolean wasFree = true;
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
        net.pglol.kata.api.client.KataClientApi.still(DreamView::locked);
        CoreShaderRegistrationCallback.EVENT.register(c -> c.register(Identifier.of("kata", "dream"), VertexFormats.POSITION_TEXTURE, p -> program = p));
        ClientPlayNetworking.registerGlobalReceiver(Dream.Scene.ID, (m, ctx) -> {
            if (!Clock.replaying()) scene(m);
        });
        ClientPlayNetworking.registerGlobalReceiver(Dream.Line.ID, (m, ctx) -> {
            if (Clock.replaying()) return;
            line = m;
            saidAt = System.nanoTime();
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
            eyes(c);
            bars(c);
            said(c);
            keys(c);
            dark(c);
        });
        // (the dark over whatever screen's up as well: worlds loading in go by behind it)
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> ScreenEvents.afterRender(screen).register((s, c, mx, my, td) -> {
            if (MinecraftClient.getInstance().world == null || s instanceof net.minecraft.client.gui.screen.DownloadingTerrainScreen) dark(c);
        }));
        KataClientApi.camera(DreamView::camera);
        KataClientApi.wide(DreamView::wide);
        KataClientApi.unseen(DreamView::unseen);
        KataClientApi.hud(DreamView::may);
    }

    /**
     * What of the HUD there is: never the cross, the style or what's at hand; the bars and the rest of it once it's yours to fight, and a
     * hold's own bar once the tip about it has gone; nothing in any other part of it, nor behind the dark.
     */
    private static boolean may(String part) {
        if (!on()) return !black && blackNow <= 0;
        if (what != Dream.YOURS) return false;
        return switch (part) {
            case "kit" -> false;
            case "hold" -> shown < 0;
            default -> true;
        };
    }

    private static void reset() {
        what = Dream.OFF;
        tip = shown = -1;
        hushAt = 0;
        wasFree = true;
        busy = early = false;
        doneIn = -1;
        cut = null;
        gaze = null;
        backAt = 0;
        line = null;
        struckAt = 0;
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
        if (m.what() == Dream.STRUCK) {
            struckAt = System.nanoTime();
            return;
        }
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
            case Dream.OVER -> {
                release();
                shown = -1;
            }
            default -> { }
        }
        if (m.what() == Dream.SLAMMED || m.what() == Dream.MOUNTED) {
            top = m.a();
            under = m.b();
            spot = m.at();
            yaw = m.yaw();
            angry = m.angry();
            if (m.what() == Dream.MOUNTED) {
                if (!mine()) cut = null; // (already behind those eyes)
            }
            else glide = null;
        }
        if (m.what() != Dream.FACING) line = null;
        what = m.what();
        since = System.nanoTime();
        if (locked()) KeyBinding.unpressAll();
        else KeyBinding.updatePressedStates();
    }

    private static void tip(Dream.Tip m) {
        if (m.which() == Dream.HUSH) {
            hushAt = System.nanoTime();
            return;
        }
        hushAt = 0;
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
        return what == Dream.FALLING || what == Dream.HAZY || what == Dream.FACING || what == Dream.COMING || what >= Dream.OVER;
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
        var o = MinecraftClient.getInstance().options;
        if (tip < 0 && !locked()) return hushAt != 0 && secs(hushAt) < 1.5f && (is(o.attackKey, key) || is(o.jumpKey, key) || is(KataClient.dodgeKey, key));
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
        if (on() && mc.player != null) {
            boolean free = Fight.free(mc.player);
            if (free != wasFree) say(-2, free ? 1 : 0);
            wasFree = free;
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
            case Dream.FACING -> 1 - MathHelper.clamp(secs(since) / 1.1f, 0, 1);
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

    // ---- the camera ----

    /** Where it's been put, eased along from there. */
    private static KataCam.Cam cut;
    /** Where it was being looked at from as the end of it began, and which side it goes round to. */
    private static KataCam.Cam glide;
    private static Vec3d across;
    private static long cutAt;
    /** Face to face: which way your own head's turned, and what the camera's on. */
    private static float headYaw, headPitch;
    private static Vec3d gaze;
    /** When it started back to behind your shoulder (0: not yet). */
    private static long backAt;

    private static boolean ending() {
        return what == Dream.SLAMMED || what == Dream.MOUNTED || what == Dream.BLACK;
    }

    /** How near it's drawn in (see KataClientApi.wide). */
    private static float wide() {
        return switch (what) {
            case Dream.HAZY, Dream.FACING, Dream.COMING -> MathHelper.lerp(back(), (float) rail(along())[6] - 0.035f * press(along()), 1);
            case Dream.SLAMMED -> mine() ? MathHelper.lerp(ease(secs(since) / 0.4f), 1, 1.14f) : 1;
            case Dream.MOUNTED, Dream.BLACK -> 1.14f;
            default -> 1;
        };
    }

    /** Nobody else in the picture at the end: not whoever's under (it's out of their eyes), nor anybody near. */
    private static boolean unseen(LivingEntity e) {
        // (face to face, whoever the camera goes by too close to)
        if (cut != null && (what == Dream.HAZY || what == Dream.FACING || what == Dream.COMING)) {
            double x = e.getX() - cut.x(), z = e.getZ() - cut.z();
            return e.getZ() > 2 && x * x + z * z < 0.62 * 0.62 && cut.y() < e.getY() + e.getHeight() + 0.45;
        }
        if (!ending() || e.getId() == top) return false;
        if (e.getId() == under) return what != Dream.SLAMMED || mine() && secs(since) > 0.16f;
        var mc = MinecraftClient.getInstance();
        if (mc.world == null) return false;
        for (int id : new int[] {top, under}) if (mc.world.getEntityById(id) instanceof LivingEntity o && o.distanceTo(e) < 3.2) return true;
        return cut != null && e.squaredDistanceTo(cut.x(), cut.y(), cut.z()) < 3.5 * 3.5;
    }

    private static KataCam.Cam camera(float td, KataCam.Cam was) {
        var mc = MinecraftClient.getInstance();
        float dt = MathHelper.clamp(secs(cutAt), 0.001f, 0.1f);
        cutAt = System.nanoTime();
        if (mc.player != null && (what == Dream.HAZY || what == Dream.FACING || what == Dream.COMING)) {
            if (what == Dream.COMING && backAt == 0) backAt = System.nanoTime();
            cut = facing(mc.player, td, dt, was);
            return cut == null ? was : cut;
        }
        if (!ending()) return was;
        if (mc.world == null || !(mc.world.getEntityById(top) instanceof LivingEntity a)) return cut != null ? cut : was;
        float t = secs(since);
        if (what == Dream.SLAMMED && mine()) return cut = taken(a, t, dt, was);
        if (what == Dream.SLAMMED) {
            // One long move: from wherever you were looking from, round to the side of the two of them; down low as the knees go, up after
            // them as they leave the ground, and down with them, in close, as they land.
            Vec3d fwd = Vec3d.fromPolar(0, yaw), right = new Vec3d(-fwd.z, 0, fwd.x);
            if (glide == null) {
                glide = was != null ? was : new KataCam.Cam(a.getX(), a.getEyeY(), a.getZ(), a.getYaw(td), 0);
                // (whichever side it's already on, so it never crosses over; unless there's not the yard to stand back in)
                double by = new Vec3d(glide.x(), 0, glide.z()).subtract(spot.x, 0, spot.z).dotProduct(right);
                if (Math.abs(by) > 1 ? by < 0 : right.dotProduct(new Vec3d(middle(spot.x) - spot.x, 0, -spot.z)) < 0) right = right.negate();
                if (Math.abs(spot.z + right.z * 4.2) > 8.5 || Math.abs(spot.x + right.x * 4.2 - middle(spot.x)) > 11) right = right.negate();
                across = right;
            }
            right = across;
            float in = ease(t / 0.75f), up = ease((t - 0.86f) / 0.4f) * (1 - ease((t - 1.40f) / 0.17f)), low = ease((t - 0.55f) / 0.35f), down = ease((t - 1.42f) / 0.2f), swing = t / 2.1f;
            Vec3d eye = spot.add(fwd.multiply(0.55 - 0.9 * (1 - swing) + 0.75 * down)).add(right.multiply(3.9 - 0.5 * low - 0.5 * down)).add(0, 1.35 - 0.75 * low + 0.35 * up - 0.1 * down, 0),
                look = spot.add(fwd.multiply(0.6 + 0.75 * down)).add(0, 1.2 + 1.0 * up - 0.65 * down, 0);
            float shake = t < 1.55f ? 0 : 0.09f * (float) Math.exp(-(t - 1.55f) * 7) * MathHelper.sin((t - 1.55f) * 62);
            look = look.add(0, shake, 0);
            Vec3d d = look.subtract(eye);
            float yw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalLength()));
            // (round them, not through them)
            Vec3d from = new Vec3d(glide.x(), glide.y(), glide.z()), o = from.subtract(spot), e = eye.subtract(spot);
            double fa = Math.atan2(o.z, o.x), ta = Math.atan2(e.z, e.x), turn = MathHelper.wrapDegrees(Math.toDegrees(ta - fa)), ang = fa + Math.toRadians(turn) * in, far = MathHelper.lerp(in, Math.max(1.2, o.horizontalLength()), e.horizontalLength());
            Vec3d at = new Vec3d(spot.x + Math.cos(ang) * far, MathHelper.lerp(in, from.y, eye.y), spot.z + Math.sin(ang) * far);
            return cut = new KataCam.Cam(at.x, at.y, at.z, MathHelper.lerpAngleDegrees(in, glide.yaw(), yw), MathHelper.lerp(in, glide.pitch(), pitch));
        }
        // Out of the eyes of whoever's on the ground: at their head, back along the ground from under the other's chest, looking up at the
        // face and the fists over it. Never closer to any part of them than an arm's thickness and a bit.
        Vec3d fwd = Vec3d.fromPolar(0, yaw);
        double up = 0.34, gone = off(a, fwd, 0.72, up);
        Vec3d eye = spot.add(fwd.multiply(Math.min(gone, 1.15))).add(0, up, 0), face = Contact.joint(top, HEAD);
        if (face == null) face = a.getLerpedPos(td).add(0, a.getStandingEyeHeight(), 0);
        face = face.add(0, 0.5 * ease((t - 0.5f) / 0.6f), 0); // (a little over it: that's where the fists are)
        if (angry) { // (he's trying to get up at them, all the way through it)
            float fight = ease((t - 0.7f) / 0.4f), heave = Math.max(0, MathHelper.sin(t * 7.3f)) * fight;
            eye = eye.add(0, 0.07 * heave, 0);
            face = face.add(new Vec3d(-fwd.z, 0, fwd.x).multiply(0.14 * MathHelper.sin(t * 11) * fight)).add(0, -0.12 * heave, 0);
        } else face = face.add(new Vec3d(-fwd.z, 0, fwd.x).multiply(0.05 * MathHelper.sin(t * 2.3f))); // (dazed: it swims a little)
        // (back out of the way of the fists quicker than in again)
        boolean back = cut != null && eye.subtract(cut.x(), cut.y(), cut.z()).dotProduct(fwd) > 0;
        return cut = follow(eye, face, dt, back ? 30 : 6, 8);
    }

    /** So far along from the spot, at that height, to be clear of every part of whoever's on top. */
    private static double off(LivingEntity a, Vec3d fwd, double gone, double up) {
        for (int[] j : NEAR) {
            Vec3d q = Contact.joint(top, j[0]);
            if (q == null) continue;
            q = q.subtract(spot);
            double along = q.dotProduct(fwd), off = q.lengthSquared() - q.y * q.y - along * along + (q.y - up) * (q.y - up), r = (j[0] == 5 || j[0] == 8 ? 0.16 : 0.34) + j[1] / 100.0 * a.getScale();
            if (r * r > off) gone = Math.max(gone, along + Math.sqrt(r * r - off));
        }
        return gone;
    }

    /** It's the player that's being put down. */
    private static boolean mine() {
        var p = MinecraftClient.getInstance().player;
        return p != null && p.getId() == under;
    }

    /**
     * Taken by the face, up off the ground and down on their back, all of it out of their own eyes: into them at once, his hand coming at
     * them, him over them the whole way up, the sky as they go over, and the ground.
     */
    private static KataCam.Cam taken(LivingEntity a, float t, float dt, KataCam.Cam was) {
        Vec3d fwd = Vec3d.fromPolar(0, yaw), face = Contact.joint(top, HEAD);
        if (face == null) face = a.getPos().add(0, a.getStandingEyeHeight(), 0);
        if (glide == null) glide = was != null ? was : new KataCam.Cam(a.getX(), a.getEyeY(), a.getZ(), yaw + 180, 0);
        float in = ease(t / 0.3f), up = ease((t - 0.86f) / 0.36f), over = ease((t - 1.24f) / 0.3f), down = MathHelper.clamp((t - 1.24f) / 0.31f, 0, 1);
        down *= down; // (faster all the way, like anything that falls)
        double held = 0.1 * ease((t - 0.5f) / 0.3f) * (1 - up), h = MathHelper.lerp(down, MathHelper.lerp(up, 1.56 - held, face.y - spot.y + 0.02), 0.34);
        double least = MathHelper.lerp(over, 1.2, 1.42 + 0.72);
        Vec3d eye = spot.add(fwd.multiply(Math.min(off(a, fwd, least, h), least + 0.45))).add(0, h, 0);
        // (the back of their head hits, and it's the sky for a moment before he's there again)
        float hit = t < 1.55f ? 0 : (float) Math.exp(-(t - 1.55f) * 5), sky = Math.max(0.55f * over * (1 - ease((t - 1.6f) / 0.35f)), 0.25f * up * (1 - over));
        Vec3d look = face.add(0, 2.2 * sky, 0).add(fwd.multiply(0.5 * sky));
        look = look.add(new Vec3d(-fwd.z, 0, fwd.x).multiply(0.10 * hit * MathHelper.sin((t - 1.55f) * 47))).add(0, 0.16 * hit * MathHelper.sin((t - 1.55f) * 61), 0);
        KataCam.Cam c = follow(eye, look, dt, t > 1.2f ? 60 : 24, t > 1.2f ? 26 : 14);
        if (in >= 1) return c;
        Vec3d d = look.subtract(eye);
        return new KataCam.Cam(MathHelper.lerp(in, glide.x(), eye.x), MathHelper.lerp(in, glide.y(), eye.y), MathHelper.lerp(in, glide.z(), eye.z),
            MathHelper.lerpAngleDegrees(in, glide.yaw(), (float) Math.toDegrees(Math.atan2(-d.x, d.z))), MathHelper.lerp(in, glide.pitch(), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalLength()))));
    }

    /** The parts of whoever's on top that are kept off (Ragdoll's numbers), and how thick each is (hundredths of a block). */
    private static final int HEAD = 2;
    private static final int[][] NEAR = {{HEAD, 34}, {1, 20}, {3, 14}, {6, 14}, {4, 13}, {7, 13}, {5, 14}, {8, 14}};

    /** Across, the middle of the yard this is in. */
    private static double middle(double x) {
        return Math.round(x / 1000) * 1000.0;
    }

    private static KataCam.Cam follow(Vec3d eye, Vec3d look, float dt, float fast, float turn) {
        if (cut != null) { // (a head's never quite still, and a blow moves it: followed, not stuck to)
            eye = new Vec3d(cut.x(), cut.y(), cut.z()).lerp(eye, 1 - Math.exp(-dt * fast));
        }
        Vec3d d = look.subtract(eye);
        float yw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalLength()));
        if (cut != null) {
            float k = 1 - (float) Math.exp(-dt * turn);
            yw = cut.yaw() + MathHelper.wrapDegrees(yw - cut.yaw()) * k;
            pitch = cut.pitch() + (pitch - cut.pitch()) * k;
        }
        return new KataCam.Cam(eye.x, eye.y, eye.z, yw, pitch);
    }

    /**
     * Face to face, the one long move: when (seconds into it; the haze is before 0), where from, what at, and how near it's drawn in.
     * Over your shoulder with you at the left of the picture; past you, between you and your friend; the three of them with the boy in the
     * middle; in on the biggest for his knuckles; across to the other one and his arm. (Blocks from the middle of the yard and off the ground;
     * the times are Dream's: 102 ticks the biggest answers, 119 and 135 his knuckles go, 148 to 162 the other one's pulling his arm across.)
     */
    private static final double[][] RAIL = {
        {-2.2, 1.32, 1.96, 7.4, 0.85, 1.35, -2.3, 1}, {0.2, 1.24, 1.9, 6.8, 0.65, 1.35, -2.3, 1}, {1.6, 1.12, 1.78, 4.4, 0.08, 1.35, -2.3, 0.93},
        {2.9, 0.42, 1.68, 1.1, 0, 1.3, -2.4, 0.83}, {4.9, 0.2, 1.63, 0.6, 0.06, 1.35, -2.5, 0.8}, {5.75, 1.02, 1.58, -0.5, 1.32, 1.45, -2.6, 0.8},
        {6.95, 1.1, 1.56, -0.62, 1.34, 1.44, -2.6, 0.77}, {7.72, -0.9, 1.55, -0.7, -1.33, 1.48, -2.8, 0.78}, {8.4, -1.08, 1.54, -0.84, -1.34, 1.48, -2.8, 0.76}};
    /** It starts back, and how long that takes: behind you before the punch is thrown. */
    private static final float BACK = 8.05f, BACK_FOR = 1.05f;
    /** His knuckles. */
    private static final float[] PRESSES = {5.95f, 6.75f};

    private static float along() {
        return what == Dream.HAZY ? Math.min(0, secs(since) - 2.2f) : backAt != 0 ? Math.min(8.4f, BACK + secs(backAt)) : what == Dream.FACING ? secs(since) : BACK;
    }

    private static float back() {
        return backAt == 0 ? 0 : ease(secs(backAt) / BACK_FOR);
    }

    /** A small push in as they go, let out again slowly. */
    private static float press(float t) {
        float k = 0;
        for (float at : PRESSES) k = Math.max(k, t < at - 0.12f ? 0 : t < at + 0.06f ? ease((t - at + 0.12f) / 0.18f) : 1 - ease((t - at - 0.06f) / 0.6f));
        return k;
    }

    /** Where along it: one smooth line through all of them, never past any. */
    private static double[] rail(float t) {
        double[] out = new double[7];
        int n = RAIL.length, i = 0;
        while (i < n - 2 && t > RAIL[i + 1][0]) i++;
        double h = RAIL[i + 1][0] - RAIL[i][0], u = MathHelper.clamp((t - RAIL[i][0]) / h, 0, 1);
        for (int c = 0; c < 7; c++) {
            double a = RAIL[i][c + 1], b = RAIL[i + 1][c + 1], ma = slope(i, c + 1) * h, mb = slope(i + 1, c + 1) * h;
            out[c] = (1 + 2 * u) * (1 - u) * (1 - u) * a + u * (1 - u) * (1 - u) * ma + u * u * (3 - 2 * u) * b + u * u * (u - 1) * mb;
        }
        return out;
    }

    private static double slope(int i, int c) {
        if (i == 0 || i == RAIL.length - 1) return 0;
        double h = RAIL[i][0] - RAIL[i - 1][0], g = RAIL[i + 1][0] - RAIL[i][0], d = (RAIL[i][c] - RAIL[i - 1][c]) / h, e = (RAIL[i + 1][c] - RAIL[i][c]) / g;
        if (d * e <= 0) return 0;
        double a = 2 * g + h, b = g + 2 * h;
        return (a + b) / (a / d + b / e);
    }

    /** Along that line, and then back over everybody to behind your shoulder as they run. You're turned to whoever's talking, all of you. */
    private static KataCam.Cam facing(net.minecraft.client.network.ClientPlayerEntity me, float td, float dt, KataCam.Cam was) {
        var mc = MinecraftClient.getInstance();
        float t = along();
        double x = middle(me.getX());
        if (backAt == 0 && t >= BACK) backAt = System.nanoTime();
        if (what != Dream.COMING) {
            LivingEntity on = line != null && mc.world.getEntityById(line.who()) instanceof LivingEntity l ? l : null;
            if (gaze == null) {
                gaze = new Vec3d(x, me.getY() + 1.5, -2);
                headYaw = 180;
                headPitch = 0;
            }
            // (a little after they've started)
            Vec3d to = (on == null ? gaze : on.getEyePos()).subtract(me.getEyePos());
            float k = 1 - (float) Math.exp(-dt * 4);
            headYaw += MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - headYaw) * k;
            headPitch += ((float) -Math.toDegrees(Math.atan2(to.y, to.horizontalLength())) - headPitch) * k;
            me.setYaw(headYaw);
            me.setPitch(headPitch);
            // (stood still, the body keeps whichever way it last walked: it's them you're facing)
            me.headYaw = me.prevHeadYaw = headYaw;
            me.bodyYaw = me.prevBodyYaw = 180 + MathHelper.wrapDegrees(headYaw - 180) * 0.4f;
        }
        float k = back();
        if (was != null && k >= 1) {
            cut = null;
            return null;
        }
        // (from where it was on the line as it started back, still going on along it a little)
        double[] p = rail(t);
        float in = press(t);
        Vec3d look = new Vec3d(x + p[3], me.getY() + p[4] - 0.12 * in, p[5]), eye = new Vec3d(x + p[0], me.getY() + p[1], p[2]);
        eye = eye.add(look.subtract(eye).normalize().multiply(0.14 * in));
        Vec3d d = look.subtract(eye);
        KataCam.Cam c = new KataCam.Cam(eye.x, eye.y, eye.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalLength())));
        if (k <= 0 || was == null) return c;
        double over = 3.6 * k * (1 - k); // (up over the heads of whoever's in the way)
        return new KataCam.Cam(MathHelper.lerp(k, c.x(), was.x()), MathHelper.lerp(k, c.y(), was.y()) + over, MathHelper.lerp(k, c.z(), was.z()),
            MathHelper.lerpAngleDegrees(k, c.yaw(), was.yaw()), MathHelper.lerp(k, c.pitch(), was.pitch()) + (float) over * 9);
    }

    private static float side;

    private static float ease(float k) {
        k = MathHelper.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    // ---- on the screen ----

    private static void bars(DrawContext c) {
        float k = switch (what) {
            case Dream.HAZY, Dream.FACING, Dream.SLAMMED, Dream.MOUNTED, Dream.BLACK -> 1;
            case Dream.COMING -> 1 - ease(secs(since) / 0.5f);
            case Dream.OVER -> ease(secs(since) / 0.4f);
            default -> 0;
        };
        if (k <= 0) return;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight(), b = Math.round(h * 0.11f * k);
        c.getMatrices().push();
        c.getMatrices().translate(0, 0, 450);
        c.fill(0, 0, w, b, 0xFF000000);
        c.fill(0, h - b, w, h, 0xFF000000);
        c.getMatrices().pop();
    }

    /** Through the eyes of whoever's under: opening again after the slam, and white for a moment as a blow lands. */
    private static void eyes(DrawContext c) {
        if (what != Dream.MOUNTED) return;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        float shut = 1 - ease(secs(since) / 0.4f), white = struckAt == 0 ? 0 : 1 - secs(struckAt) / 0.2f;
        c.getMatrices().push();
        c.getMatrices().translate(0, 0, 440);
        if (white > 0) c.fill(0, 0, w, h, Ui.alpha(0xFFF4E8, 0.75f * white * white));
        if (shut > 0) {
            int b = (int) Math.ceil(h / 2f * shut) + 1;
            c.fill(0, 0, w, b, 0xFF000000);
            c.fill(0, h - b, w, h, 0xFF000000);
        }
        c.getMatrices().pop();
    }

    /** What's being said, face to face: as people's talk is anywhere (see TalkScreen), with nothing to answer. */
    private static void said(DrawContext c) {
        if (line == null) return;
        if (what == Dream.YOURS) called(c);
        if (what != Dream.FACING) return;
        float t = secs(saidAt), all = line.ticks() / 20f, a = ease(t / 0.16f) * (1 - ease((t - all + 0.05f) / 0.16f));
        if (a <= 0.03f) return;
        var tr = MinecraftClient.getInstance().textRenderer;
        int w = Math.min(360, c.getScaledWindowWidth() - 40), x = c.getScaledWindowWidth() / 2 - w / 2, h = c.getScaledWindowHeight();
        String text = line.text().substring(0, Math.min(line.text().length(), (int) (t * 42)));
        var whole = tr.wrapLines(net.minecraft.text.Text.literal(line.text()), w - 24);
        int foot = h - Math.round(h * 0.11f) - 8 + Math.round((1 - ease(t / 0.16f)) * 10), head = foot - 28 - whole.size() * 11;
        c.getMatrices().push();
        c.getMatrices().translate(0, 0, 460);
        c.fill(x, head, x + w, foot, Ui.alpha(0xFF0F1012, 0.88f * a));
        c.fill(x, head, x + 2, foot, Ui.alpha(0xFFE0A64A, a));
        c.drawText(tr, line.name(), x + 12, head + 7, Ui.alpha(0xFFF2ECE0, a), false);
        int y = head + 22, from = 0;
        for (var l : whole) { // (broken where the whole line will be, so no word jumps down as it's said)
            int[] n = {0};
            l.accept((i, s, cp) -> {
                n[0] += Character.charCount(cp);
                return true;
            });
            while (from < line.text().length() && line.text().charAt(from) == ' ') from++;
            int to = Math.min(text.length(), from + n[0]);
            if (to > from) c.drawText(tr, text.substring(from, to), x + 12, y, Ui.alpha(0xFFF2ECE0, a * 0.94f), false);
            from += n[0];
            y += 11;
        }
        c.getMatrices().pop();
    }

    /** Called out in the middle of the fight: the same, small, up at the top out of the way of it. */
    private static void called(DrawContext c) {
        float t = secs(saidAt), a = ease(t / 0.16f) * (1 - ease((t - line.ticks() / 20f + 0.25f) / 0.25f));
        if (a <= 0.03f) return;
        var tr = MinecraftClient.getInstance().textRenderer;
        int w = Math.max(tr.getWidth(line.text()), tr.getWidth(line.name())) + 20;
        float s = 0.85f;
        c.getMatrices().push();
        c.getMatrices().translate(c.getScaledWindowWidth() / 2f - w * s / 2, c.getScaledWindowHeight() * 0.13f - 6 * (1 - ease(t / 0.16f)), 290);
        c.getMatrices().scale(s, s, 1);
        c.fill(0, 0, w, 31, Ui.alpha(0xFF0F1012, 0.72f * a));
        c.fill(0, 0, 2, 31, Ui.alpha(0xFFE0A64A, a));
        c.drawText(tr, line.name(), 10, 5, Ui.alpha(0xFFB9B2A2, a), false);
        c.drawText(tr, line.text().substring(0, Math.min(line.text().length(), (int) (t * 42))), 10, 17, Ui.alpha(0xFFF2ECE0, a), false);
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
        if (holding && goneAt == 0 && (secs(shownAt) > 4.5f || secs(shownAt) > 1.5f && !Grip.holding())) goneAt = System.nanoTime();
        float in = ease(secs(shownAt) / 0.35f), out = goneAt == 0 ? 1 : 1 - ease((secs(goneAt) - 0.35f) / 0.45f), a = in * out;
        if (goneAt != 0 && out <= 0 || what >= Dream.OVER) {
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
