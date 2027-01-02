package net.pglol.katamod.client.story;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.pglol.kata.KataCore;
import net.pglol.kata.api.client.KataClientApi;
import net.pglol.kata.client.KitClient;
import net.pglol.kata.client.Ui;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import net.pglol.katamod.Cast;
import net.pglol.katamod.Characters;
import net.pglol.katamod.Town;
import net.pglol.katamod.client.WearView;
import net.pglol.katamod.story.Waking;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Waking up on the drive, as it's seen: the eyes opening, a shake of the head, Mum calling, round to the house and out of their own
 * eyes to the camera behind them, the dog; then the keys are back, and the last box is theirs to bring in. (What's said of where
 * everybody is comes from the server's half, story.Waking; it's told here how far it's got.)
 */
public final class WakingView {
    private WakingView() {}

    /** This frame's camera, when the scene has it. */
    public record Shot(Vec3d at, float yaw, float pitch, float roll, boolean outside) { }

    private enum At {
        NONE, DARK, SCENE, FREE, LIFT, CARRY, LOWER, HOME
    }

    private record Said(double at, double lasts, String who, String text) { }

    private static final int GOLD = 0xFFE0A64A, PAPER = 0xFFF2ECE0;
    /** The scene's clock, in seconds: the head shaken; called; round to the house; out to the camera; they go in; back behind the player; the keys. */
    private static final double SHAKE = 2.2, SHAKEN = 3.3, CALLED = 3.7, LOOK = 4.5, LOOKED = 6.3, OUT = 6.5, THERE = 9.3, IN = 11.3, TURN = 14.0, BACK = 14.8, KEYS = 16.3;
    /** Which way the house is from where they stand, and where the camera goes to see it all. */
    private static final float HOUSE = -74;
    private static final Vec3d HIGH = Cast.at(217.0, 8.7, 229.8), OVER = Cast.at(218.2, 8.5, 231.8), SIGHT = Cast.at(224.5, 6.0, 232.6);
    private static final double LIFTS = 0.95, LOWERS = 0.9;

    private static At at = At.NONE;
    /** The scene's clock; how long this part's gone on; the last frame's time. */
    private static double t, since;
    private static long frame, told;
    private static boolean set;
    private static int mum, dad;
    private static HouseDog dog;
    private static Carton box, other, third;
    private static boolean hidden, hudWas;
    private static final Set<String> SAID = new HashSet<>();
    private static List<Said> lines = new ArrayList<>();
    private static double linesAt;
    private static final Matrix4f SEEN = new Matrix4f();
    private static Vec3d eye = Vec3d.ZERO;
    private static long carriedFrame, frames;
    private static boolean boxIn;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Waking.Scene.ID, (m, ctx) -> told(m));
        // (whoever's dog it is: yours, or the one at your party's host's)
        ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.Home.Dog.ID, (m, ctx) -> {
            if (at != At.NONE && at != At.HOME) return;
            if (dog == null) dog = new HouseDog();
            dog.told(m);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(WakingView::off));
        // (before anything else has looked at the keys this tick)
        Identifier first = Identifier.of("kata", "scene_keys");
        ClientTickEvents.START_CLIENT_TICK.addPhaseOrdering(first, net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE);
        ClientTickEvents.START_CLIENT_TICK.register(first, WakingView::tick);
        ScreenEvents.AFTER_INIT.register((mc, s, w, h) -> ScreenEvents.afterRender(s).register((q, c, mx, my, d) -> {
            if (at == At.DARK && !(q instanceof WakingScreen) && !(q instanceof GameMenuScreen)) {
                c.getMatrices().push();
                c.getMatrices().translate(0, 0, 900);
                c.fill(0, 0, q.width, q.height, 0xFF000000);
                c.getMatrices().pop();
            }
        }));
        KataClientApi.still(() -> locked() || at == At.LIFT || at == At.LOWER);
        HudRenderCallback.EVENT.register((c, tick) -> hud(c));
        WorldRenderEvents.AFTER_ENTITIES.register(WakingView::world);
        WorldRenderEvents.LAST.register(ctx -> {
            SEEN.set(ctx.projectionMatrix()).mul(ctx.positionMatrix());
            eye = ctx.camera().getPos();
        });
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerEntityRenderer r) helper.register(new Held(r));
        });
        KataClientApi.layer(WakingView::pose);
        // (a staff in the hands that have the box in them: no)
        KataClientApi.bare = id -> at != At.NONE && at != At.HOME && at != At.FREE && MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().player.getId() == id;
    }

    // ---- how it goes ----

    private static void log(String what) {
        KataCore.LOG.info("[waking] client: {} (at {}s)", what, String.format(java.util.Locale.ROOT, "%.1f", t));
    }

    private static void told(Waking.Scene m) {
        MinecraftClient mc = MinecraftClient.getInstance();
        switch (m.what()) {
            case "black" -> {
                off();
                make();
                hudWas = mc.options.hudHidden;
                hidden = true;
                to(At.DARK, "dark");
            }
            case "wake" -> {
                if (at != At.DARK) return;
                mum = m.mum();
                dad = m.dad();
                set = true;
                told = Util.getMeasuringTimeMs();
                log("told to wake, waiting for the drive to be drawn");
            }
            case "home" -> {
                if (at == At.HOME) return;
                off();
                make();
                boxIn = true;
                dog.settle();
                to(At.HOME, "at home");
                since = 60;
            }
            default -> off();
        }
    }

    private static void make() {
        dog = new HouseDog();
        if (box == null) {
            box = new Carton(1, Carton.W, Carton.H, Carton.D, true);
            other = new Carton(5, 7.6f, 6.4f, 7, false);
            third = new Carton(9, 8.4f, 9, 6.4f, false);
        }
    }

    private static void to(At next, String what) {
        at = next;
        since = 0;
        log(what);
    }

    /** Nothing going on; and whatever was held is let go of. */
    private static void off() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (at != At.NONE) log("put away");
        at = At.NONE;
        t = since = 0;
        set = boxIn = false;
        SAID.clear();
        lines = new ArrayList<>();
        linesAt = -1;
        dog = null;
        show(mc);
        if (mc.currentScreen instanceof WakingScreen) mc.setScreen(null);
    }

    private static void show(MinecraftClient mc) {
        if (!hidden) return;
        hidden = false;
        mc.options.hudHidden = hudWas;
    }

    private static boolean locked() {
        return at == At.DARK || at == At.SCENE;
    }

    /** Once, when the clock's past it. */
    private static boolean once(String what, double when) {
        return t >= when && SAID.add(what);
    }

    private static void beat(String what) {
        if (ClientPlayNetworking.canSend(Waking.Beat.ID)) ClientPlayNetworking.send(new Waking.Beat(what));
    }

    private static void heard(SoundEvent s, float volume, float pitch) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(s, pitch, volume));
    }

    private static void heard(Vec3d from, SoundEvent s, float volume, float pitch) {
        var w = MinecraftClient.getInstance().world;
        if (w != null) w.playSound(from.x, from.y, from.z, s, SoundCategory.PLAYERS, volume, pitch, false);
    }

    private static void say(Said... what) {
        lines = new ArrayList<>(List.of(what));
        linesAt = 0;
    }

    private static boolean inTown(MinecraftClient mc) {
        return mc.world != null && mc.player != null && mc.world.getRegistryKey().equals(Town.WORLD);
    }

    /** Every tick: the keys, and the parts that wait for something. */
    private static void tick(MinecraftClient mc) {
        if (at == At.NONE || mc.player == null || mc.world == null) return;
        ClientPlayerEntity p = mc.player;
        if (locked()) {
            mc.options.hudHidden = true;
            // (a menu left open as the dark came down is put away: it can't be seen in the dark, and nothing would ever wake them behind it)
            boolean left = at == At.DARK && since > 0.3 && mc.currentScreen != null && !(mc.currentScreen instanceof WakingScreen) && !(mc.currentScreen instanceof GameMenuScreen);
            if ((mc.currentScreen == null || left) && mc.getOverlay() == null) mc.setScreen(new WakingScreen());
            if (at == At.DARK && since > 0.3 && mc.currentScreen instanceof WakingScreen) DreamView.black = false; // (this dark takes over from the dream's)
            if (at == At.DARK && set && mc.currentScreen instanceof WakingScreen && inTown(mc) && p.getPos().squaredDistanceTo(Waking.WAKE) < 16) {
                boolean drawn = mc.worldRenderer.isRenderingReady(BlockPos.ofFloored(Waking.WAKE)) && mc.worldRenderer.isRenderingReady(BlockPos.ofFloored(Waking.DOOR)) && mc.world.getEntityById(mum) != null;
                long waited = Util.getMeasuringTimeMs() - told;
                if (since > 0.8 && (drawn && waited > 700 || waited > 12000)) {
                    mc.options.setPerspective(Perspective.FIRST_PERSON);
                    t = 0;
                    to(At.SCENE, drawn ? "eyes open" : "eyes open (not all of it drawn yet)");
                    beat("awake");
                }
            }
            return;
        }
        if (at == At.HOME) return;
        if (!inTown(mc)) return;
        GameOptions o = mc.options;
        boolean byBox = at == At.FREE && flat(p.getPos(), Waking.BOX) < 1.7, byPlace = at == At.CARRY && flat(p.getPos(), Waking.DOWN) < 1.9 && Math.abs(p.getY() - Waking.DOWN.y) < 1.2;
        boolean pressed = false;
        if (at != At.FREE || byBox) {
            // (if the two share a key, the press is the swap's: see KitClient)
            boolean shared = o.swapHandsKey.getBoundKeyTranslationKey().equals(KitClient.interactKey.getBoundKeyTranslationKey());
            while (KitClient.interactKey.wasPressed()) pressed = true;
            while (o.swapHandsKey.wasPressed()) pressed |= shared;
        }
        if (at != At.FREE) hands(o, at == At.CARRY);
        if (at == At.CARRY) p.setSprinting(false);
        if (mc.currentScreen != null) pressed = false;
        if (byBox && pressed && p.isOnGround()) to(At.LIFT, "picks up the box");
        else if (byPlace && pressed) to(At.LOWER, "puts it down");
        if (at == At.LIFT || at == At.LOWER) {
            // Round to it, and up to it or back off it to an arm's length.
            Vec3d goal = at == At.LIFT ? Waking.BOX : Waking.DOWN, d = p.getPos().subtract(goal).multiply(1, 0, 1);
            if (d.lengthSquared() < 1e-3) d = new Vec3d(0, 0, -1);
            p.setYaw(p.getYaw() + MathHelper.clamp(MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(d.x, -d.z)) - p.getYaw()), -24, 24));
            p.bodyYaw = MathHelper.stepUnwrappedAngleTowards(p.bodyYaw, p.getYaw(), 30);
            Vec3d step = goal.add(d.normalize().multiply(0.74)).subtract(p.getPos()).multiply(0.3, 0, 0.3);
            if (since < 0.5) p.setVelocity(step.x, p.getVelocity().y, step.z);
        } else if (at == At.FREE) {
            double d = flat(p.getPos(), Waking.BOX); // (it's in the way, like anything else)
            if (d < 0.6 && d > 0.01) {
                Vec3d by = p.getPos().subtract(Waking.BOX).multiply(1, 0, 1).normalize().multiply((0.6 - d) * 0.5);
                p.addVelocity(by.x, 0, by.z);
            }
        }
    }

    private static double flat(Vec3d a, Vec3d b) {
        return a.subtract(b).horizontalLength();
    }

    /** Both hands full: nothing but walking and looking about (and talking). */
    private static void hands(GameOptions o, boolean walk) {
        Set<KeyBinding> may = new HashSet<>(List.of(o.chatKey, o.commandKey, o.playerListKey, o.screenshotKey, o.fullscreenKey, o.togglePerspectiveKey));
        if (walk) may.addAll(List.of(o.forwardKey, o.backKey, o.leftKey, o.rightKey));
        for (KeyBinding k : o.allKeys) {
            if (may.contains(k)) continue;
            k.setPressed(false);
            while (k.wasPressed()) { }
        }
    }

    /** Every frame: the clocks on, and what happens at each time. */
    private static void on(ClientPlayerEntity p, MinecraftClient mc) {
        long now = System.nanoTime();
        double dt = frame == 0 ? 0 : MathHelper.clamp((now - frame) / 1e9, 0, 0.1);
        frame = now;
        frames++;
        if (at == At.NONE && dog != null && inTown(mc)) {
            if (dog.live()) dog.tick(0, (float) dt, p.getPos());
            else dog = null;
        }
        if (at == At.NONE || mc.isPaused() || locked() && mc.currentScreen != null && !(mc.currentScreen instanceof WakingScreen)) return;
        since += dt;
        if (linesAt >= 0) linesAt += dt;
        if (at == At.DARK) return;
        t += dt;
        if (dog != null && (at != At.HOME || inTown(mc) && p.getPos().squaredDistanceTo(Waking.DOWN) < 60 * 60)) dog.tick(t, (float) dt, p.getPos());
        switch (at) {
            case SCENE -> scene(p, mc);
            case LIFT -> {
                if (since > LIFTS * 0.4 && SAID.add("up")) {
                    heard(Waking.BOX, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), 0.7f, 0.8f);
                    beat("up");
                }
                if (since >= LIFTS) to(At.CARRY, "carrying it");
            }
            case LOWER -> {
                if (since > LOWERS * 0.6 && SAID.add("down")) {
                    heard(Waking.DOWN, SoundEvents.BLOCK_WOOD_PLACE, 0.5f, 0.75f);
                    beat("down");
                }
                if (since < LOWERS) return;
                boxIn = true;
                to(At.HOME, "the box is in, home");
                mc.execute(KeyBinding::updatePressedStates);
                say(new Said(0.4, 2.8, "Dad", "That's the last one. Good job, kid."), new Said(3.6, 2.8, "Mum", "So. ...This is us now. Welcome home."),
                    new Said(7.2, 3.6, "Mum", "Your room's upstairs, first right. Dad built the desk. Be nice about it."), new Said(11.4, 4, "Mum", "Go get some air. Headphones are on your desk. Go on, before it's dark."));
            }
            default -> { }
        }
    }

    private static void scene(ClientPlayerEntity p, MinecraftClient mc) {
        if (once("gasp", 0.3)) heard(SoundEvents.ENTITY_PLAYER_BREATH, 0.9f, 0.85f);
        if (once("heart", 0.05)) heard(SoundEvents.ENTITY_WARDEN_HEARTBEAT, 0.8f, 1.1f);
        if (once("heart2", 0.95)) heard(SoundEvents.ENTITY_WARDEN_HEARTBEAT, 0.5f, 1.05f);
        if (once("shake", SHAKE)) {
            log("shakes their head");
            heard(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), 0.25f, 1.4f);
        }
        if (once("out breath", SHAKEN)) heard(SoundEvents.ENTITY_PLAYER_BREATH, 0.45f, 0.7f);
        if (once("called", CALLED)) {
            log("called");
            var me = WearView.mine();
            String name = me == null || me.name.isBlank() ? "Hey" : me.name.split(" ")[0];
            say(new Said(0, 3.2, "Mum", name + "! You drooled on the window. We're here. Up!"), new Said(8.6 - CALLED, 4, "Dad", "Grab that last box? Living room. Lift with your... you know."),
                new Said(13.2 - CALLED, 2.4, "Mum", "Hey, sleepy! Inside!"));
        }
        if (once("look", LOOK)) log("looks to the house");
        if (once("out", OUT)) {
            mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            log("out to the camera");
        }
        if (once("in", IN)) {
            beat("in");
            log("they go in");
        }
        if (once("back", BACK)) log("back behind them");
        // Which way they're looking: up off the ground with a start, about the drive, round to the house, and back round to the box.
        float snap = ease(0.3, 0.72, t), calm = ease(0.7, 1.7, t), round = ease(LOOK, LOOKED, t), box = ease(TURN, BACK + 0.9, t);
        float pitch = MathHelper.lerp(calm, MathHelper.lerp(snap, 52f, 4f), 21f);
        pitch = MathHelper.lerp(round, pitch, -7);
        float to = (float) Math.toDegrees(Math.atan2(p.getX() - Waking.BOX.x, Waking.BOX.z - p.getZ()));
        float yaw = MathHelper.lerp(box, HOUSE * round, to);
        pitch = MathHelper.lerp(box, pitch, 16);
        p.setYaw(yaw);
        p.prevYaw = yaw;
        p.setPitch(pitch);
        p.prevPitch = pitch;
        p.setHeadYaw(yaw);
        p.prevHeadYaw = yaw;
        if (t < KEYS) return;
        show(mc);
        beat("free");
        to(At.FREE, "the keys are theirs");
        if (mc.currentScreen instanceof WakingScreen) mc.setScreen(null);
        mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
    }

    private static float ease(double a, double b, double v) {
        float k = (float) MathHelper.clamp((v - a) / (b - a), 0, 1);
        return k * k * k * (k * (k * 6 - 15) + 10);
    }

    // ---- the camera ----

    /** Once a frame, after everything else has said where the camera goes. Null: leave it there. */
    public static Shot shot(Camera c, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) return null;
        on(p, mc);
        if (at != At.SCENE) return null;
        Vec3d head = p.getLerpedPos(td).add(0, p.getStandingEyeHeight(), 0);
        float yaw = p.getYaw(), pitch = p.getPitch(), roll = 0;
        // Up with a start, and a shake of the head.
        double settle = Math.exp(-2.2 * Math.max(0, t - 0.3));
        head = head.add(0, -0.3 * (1 - ease(0.3, 0.85, t)) + 0.045 * Math.sin((t - 0.3) * 9) * settle * ease(0.3, 0.8, t), 0);
        roll += (float) (7 * settle * Math.cos((t - 0.3) * 4.5));
        if (t > SHAKE && t < SHAKEN) {
            double k = (t - SHAKE) / (SHAKEN - SHAKE), much = Math.pow(Math.sin(Math.PI * k), 0.8);
            yaw += (float) (15 * much * Math.sin(k * Math.PI * 6));
            roll += (float) (4.5 * much * Math.sin(k * Math.PI * 6 - 0.7));
            pitch += (float) (5 * much);
        }
        // Breathing, a little hard at first.
        pitch += (float) (0.7 * Math.sin(t * 3.3) * Math.exp(-0.25 * t));
        float out = ease(OUT, THERE, t);
        if (out <= 0) return new Shot(head, yaw, pitch, roll, false);
        // Out of their own eyes, back and up over the drive, looking at the two of them on the step and the dog.
        Vec3d a = head.lerp(OVER, out), b = OVER.lerp(HIGH, out), cam = a.lerp(b, out);
        double drift = Math.max(0, t - THERE);
        cam = cam.add(-0.05 * drift, 0.02 * drift, -0.03 * drift);
        Vec3d sight = SIGHT;
        if (dog != null) {
            double near = ease(THERE - 0.6, THERE + 1, t) * (1 - ease(TURN - 0.4, TURN + 0.6, t));
            sight = sight.lerp(dog.at.add(0, 0.6, 0), 0.42 * near);
        }
        Vec3d d = sight.subtract(cam);
        float ty = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), tp = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalLength())), turn = ease(OUT, THERE - 0.3, t);
        yaw = HOUSE + MathHelper.wrapDegrees(ty - HOUSE) * turn;
        pitch = MathHelper.lerp(turn, -7, tp);
        roll *= 1 - turn;
        cam = clear(mc, p, head, cam);
        // And down in behind them, to where the camera'll be from then on.
        float back = ease(BACK, KEYS, t);
        if (back > 0) {
            cam = cam.lerp(c.getPos(), back);
            yaw += MathHelper.wrapDegrees(c.getYaw() - yaw) * back;
            pitch = MathHelper.lerp(back, pitch, c.getPitch());
        }
        return new Shot(cam, yaw, pitch, roll, cam.squaredDistanceTo(head) > 1.1);
    }

    /** As far out as there's nothing between. */
    private static Vec3d clear(MinecraftClient mc, ClientPlayerEntity p, Vec3d from, Vec3d to) {
        if (from.squaredDistanceTo(to) < 1e-4) return to;
        var hit = mc.world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, p));
        if (hit.getType() == HitResult.Type.MISS) return to;
        Vec3d d = to.subtract(from);
        return from.add(d.normalize().multiply(Math.max(0.1, hit.getPos().distanceTo(from) - 0.25)));
    }

    // ---- over the view ----

    /** How far their eyes are open, by the scene's clock. */
    private static float open() {
        double[][] k = {{0.25, 0}, {0.45, 0.42}, {0.62, 0.12}, {0.95, 0.9}, {1.12, 0.86}, {1.2, 0.05}, {1.42, 0.97}, {2.55, 1}, {2.65, 0}, {2.85, 0.5}, {3.0, 0.2}, {3.35, 1}};
        if (t <= k[0][0]) return 0;
        for (int i = 1; i < k.length; i++) if (t < k[i][0]) {
            float u = (float) ((t - k[i - 1][0]) / (k[i][0] - k[i - 1][0]));
            return MathHelper.lerp(u * u * (3 - 2 * u), (float) k[i - 1][1], (float) k[i][1]);
        }
        return 1;
    }

    /** The screen's: blur, eyelids, what's said. */
    static void over(DrawContext c, int w, int h, float d) {
        if (at == At.DARK || at == At.NONE) {
            c.fill(0, 0, w, h, 0xFF000000);
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        int soft = Math.round(MathHelper.clamp((float) (10 * (1 - ease(0.5, 2.1, t)) + 5 * ease(SHAKE, SHAKE + 0.3, t) * (1 - ease(SHAKEN - 0.3, SHAKEN + 0.4, t))), 0, 10));
        if (soft > 0) {
            var set = mc.options.getMenuBackgroundBlurriness();
            int was = set.getValue();
            set.setValue(soft);
            mc.gameRenderer.renderBlur(d);
            mc.getFramebuffer().beginWrite(false);
            set.setValue(was);
        }
        float open = open();
        if (open < 1) {
            // Two lids, each a curve: higher in the middle as they part, soft along the edge.
            int bits = 64;
            for (int i = 0; i < bits; i++) {
                int x0 = w * i / bits, x1 = w * (i + 1) / bits;
                float x = (i + 0.5f) / bits * 2 - 1, gap = h * 0.62f * open * (1 - 0.5f * x * x * (1 - open * 0.4f));
                int top = Math.round(h * 0.5f - gap), low = Math.round(h * 0.52f + gap * 0.92f), edge = Math.max(2, Math.round(h * 0.07f * Math.min(1, open * 3)));
                if (top > -edge) {
                    c.fill(x0, 0, x1, Math.max(0, top), 0xFF050304);
                    c.fillGradient(x0, top, x1, top + edge, 0xFF050304, 0x00050304);
                }
                if (low < h + edge) {
                    c.fillGradient(x0, low - edge, x1, low, 0x00050304, 0xFF050304);
                    c.fill(x0, Math.min(h, low), x1, h, 0xFF050304);
                }
            }
        }
        float dark = 1 - ease(0.25, 0.9, t);
        if (dark > 0) c.fill(0, 0, w, h, Ui.alpha(0xFF050304, dark));
        said(c, w, h);
    }

    /** Whoever's talking, as the town's people do it: their name, and the words as they come. */
    private static void said(DrawContext c, int w, int h) {
        if (linesAt < 0) return;
        for (Said s : lines) {
            double k = linesAt - s.at;
            if (k < 0 || k > s.lasts) continue;
            net.pglol.katamod.client.Subtitles.draw(c, s.who, s.text, (float) k, ease(0, 0.4, k) * (1 - ease(s.lasts - 0.5, s.lasts, k)), w / 2f, h - 62, 260, net.pglol.katamod.client.Subtitles.big());
        }
    }

    private static void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        if (at == At.DARK) { // (between two screens)
            if (mc.currentScreen == null) c.fill(0, 0, w, h, 0xFF000000);
            return;
        }
        if (at == At.NONE || at == At.SCENE || mc.player == null || mc.options.hudHidden) return;
        said(c, w, h);
        if (at != At.FREE && at != At.CARRY || mc.currentScreen != null || !inTown(mc)) return;
        var tr = mc.textRenderer;
        float in = ease(0, 0.5, since);
        String todo = at == At.FREE ? "Get the last box" : "Take it into the living room";
        int tw = tr.getWidth(todo) + 20, x = w / 2 - tw / 2;
        c.fill(x, 14, x + tw, 31, Ui.alpha(0xFF0F1012, 0.7f * in));
        c.fill(x, 14, x + 2, 31, Ui.alpha(GOLD, in));
        if (in > 0.05f) c.drawText(tr, todo, x + 11, 19, Ui.alpha(PAPER, in), false);
        Vec3d goal = at == At.FREE ? Waking.BOX : Waking.DOWN;
        boolean near = flat(mc.player.getPos(), goal) < (at == At.FREE ? 1.7 : 1.9) && Math.abs(mc.player.getY() - goal.y) < 1.2;
        if (!near) mark(c, goal.add(0, at == At.FREE ? 0.85 : 0.5, 0), w, h, in);
        else prompt(c, at == At.FREE ? "Pick up the box" : "Put it down");
    }

    /** The key, and what it'd do, by the middle of the screen. */
    static void prompt(DrawContext c, String label) {
        var tr = MinecraftClient.getInstance().textRenderer;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        {
            String key = KitClient.interactKey.getBoundKeyLocalizedText().getString().toUpperCase(java.util.Locale.ROOT);
            int kw = tr.getWidth(key) + 8, total = kw + 6 + tr.getWidth(label), px = w / 2 + 26, py = h / 2 + 8;
            c.fill(px - 4, py - 3, px + total + 4, py + 12, 0x9A0E0F11);
            c.fill(px, py - 1, px + kw, py + 10, GOLD);
            c.drawText(tr, key, px + 4, py + 1, 0xFF111111, false);
            c.drawText(tr, label, px + kw + 6, py + 1, 0xFFE8E2D6, false);
        }
    }

    /** A small gold arrowhead over it, or at the edge of the screen the way it is. */
    static void mark(DrawContext c, Vec3d goal, int w, int h, float in) {
        Vec3d d = goal.subtract(eye);
        Vector4f v = SEEN.transform(new Vector4f((float) d.x, (float) d.y, (float) d.z, 1));
        boolean behind = v.w <= 0.05f;
        float x = v.x / Math.max(0.05f, Math.abs(v.w)), y = -v.y / Math.max(0.05f, Math.abs(v.w)), dx = 0, dy = 1;
        if (behind || Math.abs(x) > 0.94f || Math.abs(y) > 0.88f) {
            if (behind && Math.abs(y) < 0.2f) y = 0.2f;
            float far = Math.max(Math.abs(x) / 0.93f, Math.abs(y) / 0.84f);
            x /= far;
            y /= far;
            float len = (float) Math.max(0.001, Math.hypot(x * w, y * h));
            dx = x * w / len;
            dy = y * h / len;
        }
        var m = c.getMatrices();
        m.push();
        m.translate((x + 1) * w / 2, (y + 1) * h / 2 + MathHelper.sin((float) (System.nanoTime() / 1e9 % 1000) * 3) * 1.5f, 200);
        m.multiply(RotationAxis.POSITIVE_Z.rotation((float) Math.atan2(-dx, dy)));
        for (int pass = 0; pass < 2; pass++) {
            int o = pass == 0 ? 1 : 0, rgb = Ui.alpha(pass == 0 ? 0xFF14100A : GOLD, pass == 0 ? 0.75f * in : in);
            for (int r = 0; r < 6; r++) c.fill(-(r + 2) / 2 - o, -r - 1 - o, (r + 2) / 2 + o, -r + o, rgb);
        }
        m.pop();
    }

    // ---- in the world ----

    private static void world(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (at == At.NONE && dog == null || at == At.DARK || !inTown(mc) || mc.player.getPos().squaredDistanceTo(Waking.DOWN) > 60 * 60) return;
        var to = ctx.consumers();
        if (to == null) return;
        MatrixStack m = ctx.matrixStack() == null ? new MatrixStack() : ctx.matrixStack();
        Vec3d cam = ctx.camera().getPos();
        m.push();
        m.translate(-cam.x, -cam.y, -cam.z);
        if (dog != null) dog.draw(m, to);
        if (at == At.SCENE || at == At.FREE) put(m, to, box, Waking.BOX, 12, true);
        if (boxIn) put(m, to, box, Waking.DOWN, 0, true);
        if (at != At.HOME || since < 4) { // the two that are staying in the van
            put(m, to, other, Cast.at(216.81, 5.45, 233.33), -6, false);
            put(m, to, third, Cast.at(217.39, 5.45, 233.4), 7, false);
        }
        if (at == At.CARRY) corners(m, to, Waking.DOWN);
        m.pop();
        boolean held = at == At.LIFT || at == At.CARRY || at == At.LOWER;
        if (held && carriedFrame != frames) inFront(m, to, mc.player, cam, ctx.tickCounter().getTickDelta(true));
    }

    private static void put(MatrixStack m, net.minecraft.client.render.VertexConsumerProvider to, Carton b, Vec3d at, float yaw, boolean shadow) {
        if (shadow) BoxyView.shadow(m, to, at, 1.15f, 0.5f);
        m.push();
        m.translate(at.x, at.y, at.z);
        m.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(yaw));
        m.scale(1 / 16f, 1 / 16f, 1 / 16f);
        BoxyView.draw(b.model, m, to, BoxyView.light(at));
        m.pop();
    }

    /** Where it goes: four gold corners on the floor, coming and going. */
    private static void corners(MatrixStack m, net.minecraft.client.render.VertexConsumerProvider to, Vec3d at) {
        var v = to.getBuffer(net.minecraft.client.render.RenderLayer.getDebugQuads());
        Matrix4f p = m.peek().getPositionMatrix();
        float a = 0.55f + 0.3f * MathHelper.sin((float) since * 3.4f), y = (float) at.y + 0.02f, hx = 0.4f, hz = 0.35f, l = 0.15f, w = 0.03f;
        int col = Ui.alpha(GOLD, a);
        for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) {
            float x = (float) at.x + i * hx, z = (float) at.z + j * hz;
            for (float[] q : new float[][] {{x, z, x - i * l, z - j * w}, {x, z - j * w, x - i * w, z - j * l}}) {
                v.vertex(p, q[0], y, q[1]).color(col);
                v.vertex(p, q[0], y, q[3]).color(col);
                v.vertex(p, q[2], y, q[3]).color(col);
                v.vertex(p, q[2], y, q[1]).color(col);
            }
        }
    }

    // ---- carrying it ----

    /** How far into it they are: bent down to it, arms out to it, and the box up off the ground (0 to 1 each). */
    private static float[] hold() {
        double k = at == At.LIFT ? since / LIFTS : at == At.LOWER ? 1 - since / LOWERS : 1;
        if (at != At.LIFT && at != At.CARRY && at != At.LOWER) return new float[3];
        return new float[] {ease(0, 0.4, k) * (1 - ease(0.45, 1, k)), ease(0, 0.38, k), ease(0.4, 1, k)};
    }

    /** They're being drawn on some screen of their own, not stood in the world with it. */
    private static boolean elsewhere(MinecraftClient mc) {
        return mc.currentScreen != null && !(mc.currentScreen instanceof WakingScreen) && !(mc.currentScreen instanceof GameMenuScreen) && !(mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen);
    }

    /** From their own eyes (or whenever the body isn't drawn): low in front of them. */
    private static void inFront(MatrixStack m, net.minecraft.client.render.VertexConsumerProvider to, ClientPlayerEntity p, Vec3d cam, float td) {
        float up = hold()[2], yaw = p.getYaw(td);
        Vec3d fwd = Vec3d.fromPolar(0, yaw), ground = at == At.LOWER ? Waking.DOWN : Waking.BOX;
        Vec3d held = p.getLerpedPos(td).add(0, p.getStandingEyeHeight() * 0.52, 0).add(fwd.multiply(0.55)), at = ground.lerp(held, up);
        m.push();
        m.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
        m.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(yaw));
        m.scale(1 / 16f, 1 / 16f, 1 / 16f);
        BoxyView.draw(box.model, m, to, BoxyView.light(at));
        m.pop();
    }

    /** The box in their arms, where the chest has it: off the ground, up, and down again. */
    private static final class Held extends net.minecraft.client.render.entity.feature.FeatureRenderer<net.minecraft.client.network.AbstractClientPlayerEntity, net.minecraft.client.render.entity.model.PlayerEntityModel<net.minecraft.client.network.AbstractClientPlayerEntity>> {
        Held(PlayerEntityRenderer r) {
            super(r);
        }

        @Override
        public void render(MatrixStack m, net.minecraft.client.render.VertexConsumerProvider to, int light, net.minecraft.client.network.AbstractClientPlayerEntity e, float limb, float much, float td, float age, float headYaw, float headPitch) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (e != mc.player || at != At.LIFT && at != At.CARRY && at != At.LOWER || elsewhere(mc)) return;
            carriedFrame = frames;
            Vec3d cam = mc.gameRenderer.getCamera().getPos(), ground = (at == At.LOWER ? Waking.DOWN : Waking.BOX).subtract(cam);
            m.push();
            net.pglol.kata.client.Rig.root(m, net.pglol.kata.client.Rig.current);
            net.pglol.kata.client.Rig.chest(m, net.pglol.kata.client.Rig.current);
            m.translate(0, 11.7f / 16, -7.7f / 16);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
            Matrix4f h = new Matrix4f(m.peek().getPositionMatrix());
            m.pop();
            float up = hold()[2];
            var q = new org.joml.Quaternionf().rotationY((float) Math.toRadians(at == At.LOWER ? 0 : -12));
            var there = h.getNormalizedRotation(new org.joml.Quaternionf());
            // (either end to the front: whichever's the shorter way round)
            if (new org.joml.Vector3f(0, 0, 1).rotate(q).dot(new org.joml.Vector3f(0, 0, 1).rotate(there)) < 0) q.rotateY((float) Math.PI);
            var at = new org.joml.Vector3f((float) ground.x, (float) ground.y, (float) ground.z).lerp(h.getTranslation(new org.joml.Vector3f()), up);
            MatrixStack n = new MatrixStack();
            n.translate(at.x, at.y, at.z);
            n.multiply(q.slerp(there, up));
            n.scale(1 / 16f, 1 / 16f, 1 / 16f);
            BoxyView.draw(box.model, n, to, light);
        }
    }

    /** Both arms round it, down to it and up with it; and Mum, waving them in. */
    private static void pose(LivingEntity e, float td, Pose out) {
        if (at == At.NONE) return;
        if (at == At.SCENE && e.getId() == mum) {
            float w = ease(7.4, 7.9, t) * (1 - ease(9.9, 10.4, t)), s = MathHelper.sin((float) (t * 9));
            if (w <= 0) return;
            KataClientApi.toward(out, Bone.RIGHT_ARM, w, -18, 0, 138 + 7 * s);
            KataClientApi.toward(out, Bone.RIGHT_FOREARM, w, 22 + 12 * s, 0, 16 * s);
            KataClientApi.toward(out, Bone.CHEST, w * 0.6f, 0, 0, -3);
            return;
        }
        if (e != MinecraftClient.getInstance().player || elsewhere(MinecraftClient.getInstance())) return;
        float[] k = hold();
        if (k[1] <= 0) return;
        float down = k[0], up = k[2];
        if (down > 0) {
            for (int i = 0; i < 2; i++) {
                KataClientApi.toward(out, i == 0 ? Bone.RIGHT_LEG : Bone.LEFT_LEG, down, i == 0 ? -62 : -78, 0, i == 0 ? 8 : -8);
                KataClientApi.toward(out, i == 0 ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN, down, i == 0 ? 112 : 104, 0, 0);
            }
            out.offset[1] += 5.2f * down;
            KataClientApi.toward(out, Bone.CHEST, down, 40, 0, 0);
        }
        // Stood up with it: leaning back a little against the weight.
        KataClientApi.toward(out, Bone.CHEST, up * 0.85f, -5, 0, 0);
        float give = MathHelper.sin((float) since * 2.1f) * 0.8f;
        float arm = MathHelper.lerp(up, -48f, -13f) + give, elbow = MathHelper.lerp(up, 18f, 61f), yaw = MathHelper.lerp(up, 6f, 15f);
        KataClientApi.toward(out, Bone.RIGHT_ARM, k[1], arm, yaw, 2);
        KataClientApi.toward(out, Bone.LEFT_ARM, k[1], arm, -yaw, -2);
        KataClientApi.toward(out, Bone.RIGHT_FOREARM, k[1], elbow, 0, 0);
        KataClientApi.toward(out, Bone.LEFT_FOREARM, k[1], elbow, 0, 0);
    }
}
