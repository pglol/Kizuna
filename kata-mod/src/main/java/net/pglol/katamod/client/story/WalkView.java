package net.pglol.katamod.client.story;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.RaycastContext;
import net.pglol.kata.KataCore;
import net.pglol.kata.api.client.KataClientApi;
import net.pglol.kata.client.KataCam;
import net.pglol.kata.client.KitClient;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import net.pglol.katamod.Cast;
import net.pglol.katamod.Town;
import net.pglol.katamod.story.Outing;
import net.pglol.katamod.story.Story;
import net.pglol.katamod.story.Waking;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * The first walk, as it's seen: the headphones on their stand and up to your ears, what people do with their hands as you go by, the ball.
 * All of it's laid over whatever you and they are doing: you never stop having hold of yourself. (Who and when: story.Outing.)
 */
public final class WalkView {
    private WalkView() {}

    /** Something somebody's doing. `at`: to whom (-1 nobody); */
    private record Doing(String what, int at, long from) { }

    private static final Map<Integer, Doing> ON = new HashMap<>(), HEADS = new HashMap<>();
    private static int step;
    /** It's your own, and not your party's host's: theirs to take the headphones off the stand. */
    private static boolean yours = true;
    private static Boxy phones, football;
    /** The ball: from, to, when, how long (s), how high. */
    private static Vec3d from, to;
    private static long sent;
    private static float takes, high, turned;
    private static Vec3d was;
    /** Who the view's easing round to take in, and since when. */
    private static int framed = -1;
    private static long framedAt;
    private static Vec3d framedTo = Vec3d.ZERO;
    private static Playing playing;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Outing.At.ID, (m, ctx) -> {
            step = m.step();
            yours = m.yours();
        });
        ClientPlayNetworking.registerGlobalReceiver(Outing.Act.ID, (m, ctx) -> act(m));
        ClientPlayNetworking.registerGlobalReceiver(Outing.Ball.ID, (m, ctx) -> {
            if (m.ticks() < 0) {
                to = null;
                return;
            }
            Vec3d now = to == null ? null : ball();
            from = now != null && now.squaredDistanceTo(m.from()) < 4 ? new Vec3d(now.x, m.from().y, now.z) : m.from();
            to = m.to();
            sent = System.nanoTime();
            takes = m.ticks() / 20f;
            high = m.high();
            if (m.ticks() > 0) heard(from, high > .6f ? 0.9f : 0.5f);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> {
            ON.clear();
            HEADS.clear();
            HELD.clear();
            step = 0;
            to = null;
            framed = -1;
            playing = null;
        }));
        ClientTickEvents.START_CLIENT_TICK.register(WalkView::tick);
        HudRenderCallback.EVENT.register((c, t) -> hud(c));
        WorldRenderEvents.AFTER_ENTITIES.register(WalkView::world);
        KataClientApi.layer(WalkView::pose);
        KataClientApi.camera(WalkView::camera);
    }

    private static float secs(long at) {
        return (System.nanoTime() - at) / 1e9f;
    }

    private static float ease(float a, float b, float v) {
        float k = MathHelper.clamp((v - a) / (b - a), 0, 1);
        return k * k * (3 - 2 * k);
    }

    private static void heard(Vec3d at, float much) {
        var w = MinecraftClient.getInstance().world;
        if (w != null) w.playSound(at.x, at.y, at.z, SoundEvents.BLOCK_WOOL_HIT, SoundCategory.PLAYERS, much, 0.75f, false);
    }

    private static void act(Outing.Act m) {
        MinecraftClient mc = MinecraftClient.getInstance();
        switch (m.what()) {
            case "" -> ON.remove(m.who());
            case "look", "glance" -> HEADS.put(m.who(), new Doing(m.what(), m.at(), System.nanoTime()));
            case "frame" -> {
                framed = m.at();
                framedAt = System.nanoTime();
            }
            default -> ON.put(m.who(), new Doing(m.what(), m.at(), System.nanoTime()));
        }
        if (mc.player == null || m.who() != mc.player.getId()) return;
        if (m.what().equals("don")) {
            mc.getMusicTracker().stop();
            mc.getSoundManager().play(playing = new Playing());
            KataCore.LOG.info("[outing] client: headphones on");
        }
        if (m.what().equals("doff") && playing != null) playing.over = true;
    }

    // ---- what's in them ----

    /** Something easy to walk to; it comes up as they go on, and away as they come off. */
    private static final class Playing extends MovingSoundInstance {
        private boolean over;
        private final long began = System.nanoTime();

        Playing() {
            super(SoundEvents.MUSIC_DISC_RELIC.value(), SoundCategory.MUSIC, Random.create());
            relative = true;
            attenuationType = AttenuationType.NONE;
            volume = 0.001f;
            repeat = false;
        }

        float loud() {
            return volume;
        }

        @Override
        public boolean shouldAlwaysPlay() {
            return true;
        }

        @Override
        public void tick() {
            float want = over || secs(began) < 1 ? 0 : 0.5f;
            volume += MathHelper.clamp(want - volume, -0.02f, 0.012f);
            if (over && volume < 0.005f) setDone();
        }
    }

    /** How much of the world gets in (1: all of it). */
    public static float outside() {
        return playing == null || playing.isDone() ? 1 : 1 - 0.9f * Math.min(0.5f, playing.loud());
    }

    // ---- the keys ----

    private static boolean inTown(MinecraftClient mc) {
        return mc.world != null && mc.player != null && mc.world.getRegistryKey().equals(Town.WORLD);
    }

    private static boolean byPhones(ClientPlayerEntity p) {
        return step == Story.HOME && yours && !ON.containsKey(p.getId()) && p.getPos().subtract(Outing.PHONES).horizontalLength() < 2.5 && Math.abs(p.getEyeY() - Outing.PHONES.y) < 1.4;
    }

    /** It's stopped by your feet, and nobody's standing over it. */
    private static boolean byBall(ClientPlayerEntity p) {
        if (to == null || high < 0 || secs(sent) < takes * 0.8f || ON.containsKey(p.getId()) && ON.get(p.getId()).what.equals("kick") || p.getPos().squaredDistanceTo(to) > 2.1 * 2.1) return false;
        return p.getWorld().getEntitiesByClass(net.pglol.kata.Dummy.class, net.minecraft.util.math.Box.of(to, 2, 2, 2), d -> d.getPos().squaredDistanceTo(to) < 0.9).isEmpty();
    }

    private static void tick(MinecraftClient mc) {
        if (!inTown(mc)) return;
        ON.entrySet().removeIf(e -> !lasting(e.getValue().what) && secs(e.getValue().from) > lasts(e.getValue().what));
        HEADS.entrySet().removeIf(e -> secs(e.getValue().from) > 2.6f);
        if (playing != null) {
            if (playing.isDone()) playing = null;
            else if (mc.player.age % 40 == 0) mc.getMusicTracker().stop();
        }
        Doing mine = ON.get(mc.player.getId());
        if (mine != null && mine.what.equals("don") && secs(mine.from) < 0.5f) {
            // (half a step in, if that's what it takes to have them)
            Vec3d d = Outing.PHONES.subtract(mc.player.getPos()).multiply(1, 0, 1);
            if (d.horizontalLength() > 0.95 && mc.player.isOnGround()) mc.player.addVelocity(d.normalize().multiply(Math.min(0.055, (d.horizontalLength() - 0.95) * 0.3)));
        }
        boolean phones = byPhones(mc.player), ball = !phones && byBall(mc.player);
        if (!phones && !ball || mc.currentScreen != null) return;
        boolean pressed = false, shared = mc.options.swapHandsKey.getBoundKeyTranslationKey().equals(KitClient.interactKey.getBoundKeyTranslationKey());
        while (KitClient.interactKey.wasPressed()) pressed = true;
        if (shared) while (mc.options.swapHandsKey.wasPressed()) pressed = true;
        if (pressed && ClientPlayNetworking.canSend(Outing.Did.ID)) ClientPlayNetworking.send(new Outing.Did(phones ? "phones" : "kick"));
    }

    private static void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!inTown(mc) || mc.options.hudHidden || mc.currentScreen != null || net.pglol.kata.client.Clock.replaying()) return;
        ClientPlayerEntity p = mc.player;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        if (byPhones(p)) WakingView.prompt(c, "Take your headphones");
        else if (byBall(p)) WakingView.prompt(c, "Kick it back");
        else if (step == Story.HOME && !ON.containsKey(p.getId())) WakingView.mark(c, Outing.PHONES.add(0, 0.45, 0), w, h, 0.8f);
        else if (step == Story.PARTY && p.getPos().squaredDistanceTo(Outing.FIELD) < 20 * 20) {
            if (p.getPos().squaredDistanceTo(Outing.FIELD) > 3.5 * 3.5) WakingView.mark(c, Outing.FIELD.add(0, 1.2, 1.6), w, h, 0.5f);
        } else if (step == Story.BACK) {
            Vec3d next = p.getZ() < Outing.CROSSING.z - 2 ? Outing.PARK_IN.add(0, 0, 3) : p.getZ() < Outing.LANE.z + 14 ? Outing.LANE.add(0, 0, 18) : Waking.DOOR;
            WakingView.mark(c, next.add(0, 1.7, 0), w, h, 0.5f);
        } else if (step == Story.WORN || step >= Story.MET && step <= Story.PARTY && p.getZ() > Outing.PARK_IN.z + 1 || step == Story.PARK && p.getZ() > Outing.PARK_IN.z + 1) {
            // (the way there, a turn at a time: quietly, and only as a way to go)
            Vec3d next = p.getZ() > Outing.LANE.z + 3 ? Outing.LANE : p.getZ() > Outing.CROSSING.z + 3 ? Outing.CROSSING : Outing.PARK_IN;
            WakingView.mark(c, next.add(0, 1.7, 0), w, h, 0.5f);
        }
    }

    // ---- what's in the world ----

    private static Vec3d ball() {
        float u = takes <= 0 ? 1 : MathHelper.clamp(secs(sent) / takes, 0, 1), k = high > 0 ? u : 1 - (float) Math.pow(1 - u, 1.7);
        Vec3d v = from.lerp(to, k);
        // (up and over, and one small bounce)
        double up = high <= 0 ? 0 : u < 0.8f ? high * 4 * (u / 0.8f) * (1 - u / 0.8f) : 0.16 * high * 4 * ((u - 0.8f) / 0.2f) * (1 - (u - 0.8f) / 0.2f);
        return v.add(0, up, 0);
    }

    private static void make() {
        phones = new Boxy(128);
        Boxy.Part b = phones.part(null, 0, 0, 0);
        int shell = 0x2B2C32, pad = 0x50535D, red = 0xC8423A;
        Boxy.box(b, 0, 0.5f, 0, 8.4f, 0.8f, 1.6f, (s, x, y, z) -> Boxy.lit(shell, s == Boxy.TOP ? 1.15f : 0.95f));
        Boxy.box(b, 0, 0, 0, 5, 0.4f, 1.9f, (s, x, y, z) -> Boxy.lit(pad, 1));
        for (int f = -1; f <= 1; f += 2) {
            Boxy.box(b, f * 4.3f, -1.8f, 0, 0.7f, 4.4f, 1.5f, (s, x, y, z) -> Boxy.lit(shell, 1));
            Boxy.box(b, f * 3.9f, -5, 0, 0.9f, 3.5f, 3.5f, (s, x, y, z) -> Boxy.lit(pad, 0.8f));
            Boxy.box(b, f * 4.8f, -5, 0, 1.1f, 4, 4, (s, x, y, z) -> Boxy.lit(Math.hypot(y + 5, z) < 0.9 && (s == Boxy.LEFT || s == Boxy.RIGHT) ? red : shell, 1.05f));
        }
        phones.done();
        phones.pose();
        football = new Boxy(128);
        Boxy.Part q = football.part(null, 0, 0, 0);
        Boxy.Brush skin = (s, x, y, z) -> {
            float a = s < 2 ? x : s < 4 ? x : z, e = s < 2 ? z : y;
            return Boxy.lit(Math.abs(a) + Math.abs(e) < 1.1f ? 0x2C2E36 : 0xECE8DF, 0.98f);
        };
        Boxy.box(q, 0, 0, 0, 4.2f, 4.2f, 4.2f, (s, x, y, z) -> Boxy.lit(0xE2DDD2, 1));
        Boxy.box(q, 0, 0, 0, 5.2f, 3, 3, skin);
        Boxy.box(q, 0, 0, 0, 3, 5.2f, 3, skin);
        Boxy.box(q, 0, 0, 0, 3, 3, 5.2f, skin);
        football.done();
        football.pose();
    }

    private static void world(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        var out = ctx.consumers();
        if (!inTown(mc) || out == null) return;
        if (phones == null) make();
        MatrixStack m = ctx.matrixStack() == null ? new MatrixStack() : ctx.matrixStack();
        Vec3d cam = ctx.camera().getPos();
        float td = ctx.tickCounter().getTickDelta(true);
        m.push();
        m.translate(-cam.x, -cam.y, -cam.z);
        Doing d = ON.get(mc.player.getId());
        float t = d != null && d.what.equals("don") ? secs(d.from) : -1;
        HELD.values().removeIf(h -> secs(h.when) > 0.25f);
        if (mc.player.squaredDistanceTo(Outing.PHONES) < 48 * 48 && step <= Story.HOME && t < GRAB)
            phones(m, out, new InHand(Outing.PHONES, new Quaternionf().rotationY((float) Math.toRadians(-90)), 1, 0));
        for (InHand h : HELD.values()) phones(m, out, h);
        if (to != null && to.squaredDistanceTo(cam) < 90 * 90) {
            Vec3d at = ball();
            if (was != null) turned += (float) (at.subtract(was).horizontalLength() / 0.16);
            was = at;
            Vec3d way = to.subtract(from);
            BoxyView.shadow(m, out, new Vec3d(at.x, to.y, at.z), 0.55f, 0.45f);
            m.push();
            m.translate(at.x, at.y + 0.17, at.z);
            m.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.atan2(way.x, way.z)));
            m.multiply(RotationAxis.POSITIVE_X.rotation(turned));
            m.scale(1.06f / 16f, 1.06f / 16f, 1.06f / 16f);
            BoxyView.draw(football, m, out, BoxyView.light(at));
            m.pop();
        }
        m.pop();
    }

    private static void phones(MatrixStack m, net.minecraft.client.render.VertexConsumerProvider out, InHand h) {
        m.push();
        m.translate(h.at.x, h.at.y, h.at.z);
        m.multiply(h.way);
        m.scale(h.size / 16f, h.size / 16f, h.size / 16f);
        BoxyView.draw(phones, m, out, BoxyView.light(h.at));
        m.pop();
    }

    // ---- what they do with their hands ----

    private static boolean lasting(String what) {
        return what.equals("arms");
    }

    private static float lasts(String what) {
        return switch (what) {
            case "kick" -> 0.6f;
            case "nod" -> 1.1f;
            case "bow" -> 1.9f;
            case "whisper" -> 2.8f;
            case "don" -> 3.1f;
            case "doff" -> 2;
            case "beckon" -> 1.6f;
            case "shrug", "thumb", "jump" -> 1.5f;
            default -> 2;
        };
    }

    private static void pose(LivingEntity e, float td, Pose o) {
        if (ON.isEmpty() && HEADS.isEmpty()) return;
        Doing h = HEADS.get(e.getId());
        if (h != null && e.getWorld().getEntityById(h.at) instanceof LivingEntity to) {
            float t = secs(h.from), w = ease(0, 0.35f, t) * (1 - ease(1.9f, 2.6f, t));
            Vec3d d = to.getLerpedPos(td).subtract(e.getLerpedPos(td));
            float yaw = MathHelper.clamp(MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(-d.x, d.z)) - MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw)), -62, 62);
            KataClientApi.toward(o, Bone.HEAD, w * 0.8f, 2, yaw, 0);
            KataClientApi.toward(o, Bone.CHEST, w * 0.25f, 0, yaw * 0.5f, 0);
        }
        Doing d = ON.get(e.getId());
        if (d == null) return;
        float t = secs(d.from), all = lasts(d.what), w = ease(0, 0.28f, t) * (lasting(d.what) ? 1 : 1 - ease(all - 0.4f, all, t)), s = MathHelper.sin(t * 9);
        switch (d.what) {
            case "wave" -> {
                arm(o, true, w, -18, 0, 138 + 7 * s, 22 + 12 * s);
                KataClientApi.toward(o, Bone.CHEST, w * 0.5f, -2, 0, -4);
            }
            case "beckon" -> {
                float c = 0.5f + 0.5f * MathHelper.sin(t * 8.5f);
                arm(o, true, w, -98, -6, 10, 18 + 62 * c);
                KataClientApi.toward(o, Bone.CHEST, w * 0.5f, 3, 8, 0);
            }
            case "bow" -> {
                float b = ease(0.05f, 0.6f, t) * (1 - ease(1.15f, 1.9f, t));
                KataClientApi.toward(o, Bone.CHEST, b, 34, 0, 0);
                KataClientApi.toward(o, Bone.HEAD, b, 16, 0, 0);
                arm(o, true, b, -26, -14, 0, 24);
                arm(o, false, b, -26, 14, 0, 24);
            }
            case "nod" -> {
                float b = MathHelper.sin(MathHelper.clamp(t / all, 0, 1) * MathHelper.PI);
                KataClientApi.toward(o, Bone.CHEST, b * 0.8f, 15, 0, 0);
                KataClientApi.toward(o, Bone.HEAD, b * 0.8f, 20, 0, 0);
            }
            case "whisper" -> {
                arm(o, false, w, -76, 34, 0, 104);
                KataClientApi.toward(o, Bone.CHEST, w, 4, 12, -7);
                KataClientApi.toward(o, Bone.HEAD, w, 4, 24, -8);
            }
            case "arms" -> {
                // One over the other, the weight on one hip.
                arm(o, true, w, -33, -34, 2, 96);
                arm(o, false, w, -40, 36, -2, 92);
                KataClientApi.toward(o, Bone.CHEST, w * 0.8f, -4 + MathHelper.sin(t * 1.3f), 0, 2);
            }
            case "shrug" -> {
                arm(o, true, w, -14, 24, 22, 74);
                arm(o, false, w, -14, -24, -22, 74);
                KataClientApi.toward(o, Bone.HEAD, w * 0.7f, 0, 0, 9);
            }
            case "thumb" -> {
                arm(o, true, w, -62, -4, 10, 46);
                KataClientApi.toward(o, Bone.CHEST, w * 0.5f, -2, 8, 0);
            }
            case "jump" -> {
                float b = Math.abs(MathHelper.sin(t * 7.2f)) * w;
                o.offset[1] -= 4.5f * b;
                arm(o, true, w, -20, 0, 128 + 22 * b, 14);
                arm(o, false, w, -20, 0, -128 - 22 * b, 14);
                for (Bone k : new Bone[] {Bone.RIGHT_SHIN, Bone.LEFT_SHIN}) KataClientApi.toward(o, k, b * 0.7f, 38, 0, 0);
            }
            case "kick" -> {
                float back = ease(0, 0.14f, t) * (1 - ease(0.14f, 0.25f, t)), on = ease(0.14f, 0.27f, t) * (1 - ease(0.33f, 0.6f, t));
                KataClientApi.toward(o, Bone.RIGHT_LEG, back, 42, 0, 4);
                KataClientApi.toward(o, Bone.RIGHT_SHIN, back, 62, 0, 0);
                KataClientApi.toward(o, Bone.RIGHT_LEG, on, -58, -8, 2);
                KataClientApi.toward(o, Bone.RIGHT_SHIN, on, 6, 0, 0);
                KataClientApi.toward(o, Bone.CHEST, on * 0.7f, -9, 14, 0);
                arm(o, false, on * 0.8f, -42, 0, -24, 18);
                arm(o, true, on * 0.8f, 34, 0, 20, 12);
            }
            case "don" -> {
                hold(e, td, o, t, true);
            }
            case "doff" -> {
                hold(e, td, o, t, false);
            }
            default -> { }
        }
    }

    /** The headphones in somebody's hands: where, which way round, how big; and when that was. */
    private record InHand(Vec3d at, Quaternionf way, float size, long when) { }

    private static final Map<Integer, InHand> HELD = new HashMap<>();

    /**
     * Where they go, in the chest's own pixels (x left, y down, z back; the middle of the band), how far tipped back, and when: all one
     * line, with no stop in it. On: off the stand, in to look at, up in front, over the top, down onto the ears. Off: up, forward, and down
     * round the neck.
     */
    private static final float[][] UP = {{0.55f, 0, 0, 0, 0}, {1.05f, 0, 1.5f, -11, 38}, {1.4f, 0, -7.5f, -11.5f, 22}, {1.78f, 0, -14, -2.5f, 4}, {2.14f, 0, -8.5f, 0, 0}},
        DOWN = {{0.36f, 0, -8.5f, 0, 0}, {0.68f, 0, -13, -4, 8}, {1, 0, -6.5f, -9.5f, 30}, {1.36f, 0, 0.5f, -3.5f, 62}};
    /** Off the stand; on the ears (they're worn from then: Outing); off the ears; round the neck. */
    private static final float GRAB = 0.55f, ON_EARS = 2.14f, OFF_EARS = 0.4f, ROUND_NECK = 1.36f;

    /** Along it, smoothly through every point of it. */
    private static float along(float[][] k, int c, float t) {
        int n = k.length;
        if (t <= k[0][0]) return k[0][c];
        if (t >= k[n - 1][0]) return k[n - 1][c];
        int i = 0;
        while (t > k[i + 1][0]) i++;
        float d = k[i + 1][0] - k[i][0], u = (t - k[i][0]) / d;
        float a = i == 0 ? 0 : (k[i + 1][c] - k[i - 1][c]) / (k[i + 1][0] - k[i - 1][0]) * d, b = i + 2 >= n ? 0 : (k[i + 2][c] - k[i][c]) / (k[i + 2][0] - k[i][0]) * d;
        float u2 = u * u, u3 = u2 * u;
        return (2 * u3 - 3 * u2 + 1) * k[i][c] + (u3 - 2 * u2 + u) * a + (3 * u2 - 2 * u3) * k[i + 1][c] + (u3 - u2) * b;
    }

    /** Both hands on them the whole way, and they're where the hands are. */
    private static void hold(LivingEntity e, float td, Pose o, float t, boolean don) {
        float look = MathHelper.wrapDegrees(MathHelper.lerpAngleDegrees(td, e.prevHeadYaw, e.headYaw) - MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw)), pitch = MathHelper.lerp(td, e.prevPitch, e.getPitch());
        float all = lasts(don ? "don" : "doff"), w = don ? ease(0.04f, 0.5f, t) * (1 - ease(2.42f, all, t)) : ease(0, 0.34f, t) * (1 - ease(1.5f, all, t));
        // Round to the stand with the whole of you, and back to where you're looking on the way up.
        float still = MathHelper.clamp(1 - (float) e.getVelocity().horizontalLength() * 8, 0, 1);
        if (don) {
            Vec3d d = Outing.PHONES.subtract(e.getLerpedPos(td));
            float to = MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(-d.x, d.z)) - MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw)), was = o.get(Bone.ROOT, Pose.YAW);
            float at = was + MathHelper.wrapDegrees(to - was) * ease(0, 0.45f, t);
            at += MathHelper.wrapDegrees(look - at) * ease(0.75f, 1.7f, t);
            o.set(Bone.ROOT, Pose.YAW, was + MathHelper.wrapDegrees(at - was) * (1 - ease(2.5f, all, t)));
        } else o.set(Bone.ROOT, Pose.YAW, o.get(Bone.ROOT, Pose.YAW) + MathHelper.wrapDegrees(look - o.get(Bone.ROOT, Pose.YAW)) * w * still);
        // A bit of a stoop to it as they come in, straight again as they go over.
        KataClientApi.toward(o, Bone.CHEST, don ? ease(0.05f, 0.5f, t) * (1 - ease(0.7f, 1.5f, t)) : w * 0.5f, don ? 9 : 4, 0, 0);
        Matrix4f chest = KataClientApi.chest(o);
        float[][] path = don ? UP : DOWN;
        if (don) {
            Vector3f from = new Matrix4f(chest).invert().transformPosition(KataClientApi.model(e, td, Outing.PHONES));
            path = UP.clone();
            path[0] = new float[] {GRAB, from.x, from.y, from.z, 0};
        }
        Vector3f at = new Vector3f(along(path, 1, t), along(path, 2, t), along(path, 3, t));
        float tip = along(path, 4, t), press = don ? ease(ON_EARS - 0.05f, ON_EARS + 0.1f, t) * (1 - ease(ON_EARS + 0.16f, ON_EARS + 0.34f, t)) : 0;
        // The head: down to them, along with them, and dipped into them as they come on.
        float eyes = don ? ease(0.1f, 0.5f, t) * (1 - ease(1.15f, 1.55f, t)) : ease(0.6f, 1, t) * (1 - ease(1.3f, all, t)), into = don ? ease(1.5f, 2, t) * (1 - ease(2.4f, all, t)) : (1 - ease(0.45f, 0.8f, t)) * ease(0, 0.3f, t);
        float turned = o.get(Bone.ROOT, Pose.YAW) - look;
        KataClientApi.toward(o, Bone.HEAD, Math.max(eyes, into), (eyes * 24 + into * (8 + 5 * press)) / Math.max(0.001f, eyes + into) - pitch * 0.8f, turned, 0);
        // A hand on each ear of them.
        Quaternionf q = new Quaternionf().rotationX((float) Math.toRadians(-tip));
        float wide = 6.6f - 0.5f * press, high = MathHelper.clamp((3 - at.y) / 12, 0, 1);
        for (int s = -1; s <= 1; s += 2)
            KataClientApi.hand(o, s < 0, q.transform(new Vector3f(s * wide, 5, 0)).add(at), w, new Vector3f(s * MathHelper.lerp(high, 0.35f, 1), MathHelper.lerp(high, 1, 0.55f), MathHelper.lerp(high, 0.45f, 0.1f)));
        boolean mine = don ? t >= GRAB && t < ON_EARS + 0.06f : t >= OFF_EARS && t < ROUND_NECK + 0.06f;
        if (!mine) {
            HELD.remove(e.getId());
            return;
        }
        float half = (float) Math.PI;
        Quaternionf way = new Quaternionf().rotationY((float) Math.toRadians(180 - MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw))).rotateZ(half)
            .mul(chest.getNormalizedRotation(new Quaternionf())).mul(q).rotateZ(half);
        Vec3d in = KataClientApi.world(e, td, chest.transformPosition(new Vector3f(at)));
        float size = 0.9375f * e.getScale();
        if (don) { // (up into the hands, if they don't quite come to it)
            float k = ease(GRAB, GRAB + 0.4f, t);
            way = new Quaternionf().rotationY((float) Math.toRadians(-90)).slerp(way, k);
            size = MathHelper.lerp(k, 1, size);
        }
        HELD.put(e.getId(), new InHand(in, way, size, System.nanoTime()));
    }

    private static void arm(Pose o, boolean right, float w, float pitch, float yaw, float roll, float elbow) {
        KataClientApi.toward(o, right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, w, pitch, yaw, roll);
        KataClientApi.toward(o, right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, w, elbow, 0, 0);
    }

    private static void both(Pose o, float w, float pitch, float yaw, float roll, float elbow) {
        arm(o, true, w, pitch, yaw, roll, elbow);
        arm(o, false, w, pitch, -yaw, -roll, elbow);
    }

    // ---- the view ----

    /** It gives a little as somebody takes notice of you: back, up, and off to the side that has them in it. Where you look stays yours. */
    private static KataCam.Cam camera(float td, KataCam.Cam was) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (framed < 0 || was == null || mc.player == null || mc.world == null) return was;
        float t = secs(framedAt), w = ease(0, 1.1f, t) * (1 - ease(3.4f, 5, t));
        if (t > 5) framed = -1;
        if (w <= 0) return was;
        if (mc.world.getEntityById(framed) instanceof LivingEntity e) framedTo = e.getLerpedPos(td);
        Vec3d at = new Vec3d(was.x(), was.y(), was.z()), fwd = Vec3d.fromPolar(0, was.yaw()), right = new Vec3d(-fwd.z, 0, fwd.x), them = framedTo.subtract(at).multiply(1, 0, 1);
        double side = MathHelper.clamp(them.normalize().dotProduct(right) * 1.4, -0.6, 0.6);
        Vec3d by = fwd.multiply(-0.85).add(right.multiply(side)).add(0, 0.3, 0);
        var hit = mc.world.raycast(new RaycastContext(at, at.add(by.multiply(1.25)), RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, mc.player));
        double free = hit.getType() == HitResult.Type.MISS ? 1 : Math.max(0, hit.getPos().distanceTo(at) - 0.3) / by.length();
        by = by.multiply(w * Math.min(1, free));
        return new KataCam.Cam(was.x() + by.x, was.y() + by.y, was.z() + by.z, was.yaw(), was.pitch());
    }
}
