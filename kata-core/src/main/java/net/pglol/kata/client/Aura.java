package net.pglol.kata.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.KataNet;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * Aura: the life in a body let out round it, on and off with a key nothing on screen ever mentions. Five ways it can
 * look and eight colours, a player's own pick (see Look). Drawn from pixels the size of a skin's (tools/fx/aura.py),
 * cut flat and hard-edged on twos, so it's anime's flame and still Minecraft's: let go off the
 * body all round and floating free of it (see drift), little of it across the near side, each style its own thing:
 * rolling fire, a skin of water, long dark ribbons, broken flecks and sparks, arcs whipping round, and a line round the body itself. It leans away from the way they move, flares as it's let
 * out and again as a heavy blow is loaded, and gives their strikes its colour.
 */
public final class Aura {
    private Aura() {}

    public static final int BLAZE = 0, SHROUD = 1, NIGHT = 2, CINDER = 3, STORM = 4;
    static final String[] STYLES = {"Blaze", "Shroud", "Night", "Cinder", "Storm"};
    static final String[] COLOURS = {"Gold", "Azure", "Crimson", "Jade", "Violet", "Rose", "Ember", "Pearl"};
    static final int[] BODY = {0xC9A812, 0x2F86F0, 0xC81428, 0x18A85A, 0x6A34E0, 0xE84296, 0xEE5520, 0xA9BCD2};
    static final int[] EDGE = {0xFFF99A, 0xE2F6FF, 0xFF8A78, 0xD6FFDC, 0xECDFFF, 0xFFE2F0, 0xFFDE86, 0xFFFFFF};

    private static final Identifier SHEET = Identifier.of("kata_core", "textures/fx/aura.png");
    private static final int FRAMES = 16;
    private static final float CELL = 3.75f, FPS = 14;

    private static final class Lit {
        boolean on;
        long since;
        /** How much of it shows, eased; how loaded a heavy is; which way it's blown (blocks). */
        float level, swell, wantSwell;
        Vec3d at, blow = Vec3d.ZERO;
        long frame;
        /** What's floating off it (or the skin of water round it), and where it was let go from last. */
        int kind = -1;
        Strand[] strands;
        Vec3d stood;
        Vec3d[] rings, going;
        long drawn;
        double pace;
    }

    private static final Map<Integer, Lit> LIT = new HashMap<>();
    /** Its own key for whoever wants one (none to begin with); otherwise the bow's, held. */
    private static KeyBinding key;
    private static long holding;
    /** The floors it has been let out on, and their colour. */
    private static final Map<net.minecraft.block.BlockState, Integer> FLOORS = new HashMap<>();

    static void init() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.aura_own", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.kata_core"));
    }

    static void tick(MinecraftClient mc) {
        if (mc.player == null) {
            LIT.clear();
            return;
        }
        boolean mine = on(mc.player.getId());
        while (key.wasPressed()) if (mc.currentScreen == null) mine = toggle(mc);
        if (mine && !mc.player.isAlive()) { // (it goes out with them)
            heard(mc.player.getId(), 0);
            Fight.send(KataNet.AURA, 0, 0);
        }
    }

    private static boolean toggle(MinecraftClient mc) {
        boolean on = !on(mc.player.getId()) && !mc.player.isSpectator();
        heard(mc.player.getId(), on ? 1 : 0);
        Fight.send(KataNet.AURA, on ? 1 : 0, 0);
        return on;
    }

    /** The bow's key, every tick: let go quickly it's a bow (true, once); held, it's the aura. */
    static boolean tapped(MinecraftClient mc, KeyBinding bow) {
        while (bow.wasPressed()) if (mc.currentScreen == null && holding == 0) holding = System.nanoTime();
        if (holding == 0) return false;
        long held = holding < 0 ? 0 : System.nanoTime() - holding;
        if (holding > 0 && bow.isPressed() && held > 280_000_000L) {
            holding = -1; // (done; nothing more till it's let go)
            toggle(mc);
        }
        if (bow.isPressed()) return false;
        boolean tap = holding > 0 && mc.currentScreen == null;
        holding = 0;
        return tap;
    }

    static void heard(int entity, int a) {
        if (LIT.size() > 256) LIT.clear();
        Lit l = LIT.computeIfAbsent(entity, k -> new Lit());
        if (l.on == (a != 0)) return;
        l.on = a != 0;
        l.since = System.nanoTime();
    }

    static boolean on(int id) {
        Lit l = LIT.get(id);
        return l != null && l.on;
    }

    /** A heavy being loaded: the aura draws up with it. */
    static void swell(int id, float wind) {
        Lit l = LIT.get(id);
        if (l != null) l.wantSwell = wind;
    }

    /** The colour their strikes take from it, or what they'd have been. */
    static int tint(LivingEntity e, int rgb) {
        return on(e.getId()) ? BODY[colour(e)] : rgb;
    }

    static int[] tint(int id, int[] rgb) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!on(id) || mc.world == null || !(mc.world.getEntityById(id) instanceof LivingEntity e)) return rgb;
        int c = BODY[colour(e)];
        return new int[] {c >> 16 & 255, c >> 8 & 255, c & 255};
    }

    private static int colour(LivingEntity e) {
        return MathHelper.clamp(Look.of(e, Look.TINT), 0, BODY.length - 1);
    }

    /** The line round the body itself, while it's out. */
    static void line(LivingEntity e, PlayerEntityModel<?> model, MatrixStack ms, VertexConsumerProvider vcp) {
        Lit l = LIT.get(e.getId());
        if (l == null || l.level < 0.05f) return;
        int style = Look.of(e, Look.AURA), c = colour(e);
        float wide = (style == SHROUD ? 0.015f : 0.01f) * l.level * (1 + 0.6f * l.swell);
        Edge.round(vcp, wide, 0xFF000000 | (style == NIGHT ? mix(EDGE[c], BODY[c], 0.5f) : EDGE[c]), style == STORM ? 0.7f : 0.3f, null, vc -> model.render(ms, vc, 0xF000F0, OverlayTexture.DEFAULT_UV, -1));
    }

    static void render(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || LIT.isEmpty()) return;
        long now = System.nanoTime();
        LIT.entrySet().removeIf(x -> !x.getValue().on && x.getValue().level < 0.01f && now - x.getValue().since > 1_000_000_000L);
        for (var it : LIT.entrySet()) {
            Lit l = it.getValue();
            if (!(mc.world.getEntityById(it.getKey()) instanceof LivingEntity e)) continue;
            float dt = l.frame == 0 ? 0 : MathHelper.clamp((now - l.frame) / 1e9f, 0, 0.1f);
            l.frame = now;
            boolean shows = l.on && e.isAlive() && !e.isInvisible() && !e.isSpectator() && !Fx.vanished(e) && !Dissolve.hiding(e.getId());
            l.level += ((shows ? 1 : 0) - l.level) * (1 - (float) Math.exp(-dt * (shows ? 11 : 7)));
            l.swell += (l.wantSwell - l.swell) * (1 - (float) Math.exp(-dt * 8));
            l.wantSwell = 0;
            Vec3d at = Wind.body(e, td);
            if (l.at != null && dt > 0) {
                Vec3d v = at.subtract(l.at).multiply(1 / dt);
                if (v.lengthSquared() < 1600) l.blow = l.blow.lerp(v.multiply(-0.11), 1 - Math.exp(-dt * 7));
            }
            l.at = at;
            if (l.level < 0.02f || at.squaredDistanceTo(cam) > 80 * 80) continue;
            draw(ms, vcp, cam, e, l, at, now, e == mc.player);
        }
    }

    private static void draw(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam, LivingEntity e, Lit l, Vec3d at, long now, boolean me) {
        int style = Math.min(STYLES.length - 1, Look.of(e, Look.AURA)), c = colour(e);
        float s = (now - l.since) / 1e9f;
        // Let out: it goes up tall and wide in a frame or two, sinks past where it'll be, and settles there.
        float burst = l.on ? (float) (Math.exp(-s * 5.5) * Math.cos(s * 9)) : 0;
        float tall = l.level * (1 + 0.5f * burst + 0.28f * l.swell), wide = (0.35f + 0.65f * l.level) * (1 + 0.38f * burst + 0.12f * l.swell);
        double big = e.getHeight() / 1.8;
        // Standing fixed round the body, a solid thing: walked round, it's seen from round there. Not drawn round your own eye.
        boolean inside = me && MinecraftClient.getInstance().options.getPerspective().isFirstPerson();
        if (!inside && vcp instanceof VertexConsumerProvider.Immediate drawn) drawn.draw(); // (the body itself first: it hides whatever's drawn behind it later)
        if (!inside) flame(vcp.getBuffer(FLOW), ms.peek().getPositionMatrix(), cam, e, l, at, style, c, now, tall, wide * big, big, me);
        MatrixStack.Entry m = ms.peek();
        embers(vcp.getBuffer(RenderLayer.getDebugQuads()), m.getPositionMatrix(), cam, e, l, at, style, c, now, inside);
        ground(vcp.getBuffer(RenderLayer.getDebugQuads()), m.getPositionMatrix(), cam, e, l, at, style, c, s, now);
    }

    // ---- the aura itself: it isn't drawn to a pattern, it's let go of. Each strand is what's come off one place on the body
    // these last moments, every bit of it floating on its own way since: left below in a jump, streaming up in a fall.

    /** One bit of it: where it is, how far through its life (0..1), how much there was as it came off. */
    private static final class Bit {
        double x, y, z, age, much;
    }

    private static final class Strand {
        final java.util.ArrayList<Bit> bits = new java.util.ArrayList<>();
        double since;
    }

    /** By style: how many strands, how long a bit of it lives (s), how fast it floats up, how much it wanders, half how wide it gets, how much it's carried along with the body. */
    private static final int[] STRANDS = {32, 0, 13, 34, 14};
    private static final double[] LIFE = {0.9, 1, 1.7, 0.75, 0.34}, RISE = {1.85, 1, 1.05, 1.9, 0.3}, WANDER = {0.85, 0, 0.42, 1.2, 0.2}, HALF = {0.18, 0, 0.13, 0.075, 0.05}, CARRY = {0.35, 0, 0.45, 0.2, 0.92};

    /** Drawn in the order it's given, near ones first, each hiding what's behind: many strands, one shape with one edge. */
    private static final RenderLayer FLOW = new RenderLayer("kata_core_aura", net.minecraft.client.render.VertexFormats.POSITION_COLOR, net.minecraft.client.render.VertexFormat.DrawMode.QUADS, 262144, false, false, () -> {
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.render.GameRenderer::getPositionColorProgram);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthFunc(515); // (nearer or level)
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
    }, () -> {
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }) { };

    private static double hash(long n) {
        n = (n ^ n >>> 31) * 0x7FB5D329728EA185L;
        n = (n ^ n >>> 27) * 0x81DADEF4BC2DD44DL;
        return ((n ^ n >>> 33) & 0xFFFFFF) / (double) 0x1000000;
    }

    private static double clamp(double v) {
        return MathHelper.clamp(v, 0, 1);
    }

    /** Where on the body a strand comes off now, and how much is coming off there. */
    private static Bit source(int style, int k, double t, Vec3d at, double big, double wide) {
        double h1 = hash(k * 7919L + 3), h2 = hash(k * 104729L + 11), a = k * 2.399963 + 0.5 * Math.sin(t * (0.4 + 0.5 * h1) + k), h, r, much;
        switch (style) {
            case NIGHT -> { // (off the back and shoulders, long and unbroken)
                h = 0.45 + 1.15 * h2;
                r = 0.32;
                much = 0.75 + 0.35 * Math.sin(t * (0.8 + 0.7 * h1) + k * 1.9);
            }
            case CINDER -> { // (flecks: a lick, a gap, a lick)
                h = 0.15 + 1.6 * h2;
                r = 0.3 + 0.12 * h1;
                much = 1.7 * Math.sin(t * (7 + 6 * h1) + k * 2.7) - 0.45;
            }
            case STORM -> { // (whipping round, each on its own tilted hoop, one way or the other, and stopping short)
                a = k * 2.399963 + t * (5.5 + 4.5 * h1) * (k % 3 == 0 ? -1 : 1);
                h = 0.15 + 1.9 * (k + 0.5) / STRANDS[STORM] + (0.12 + 0.3 * h1) * Math.sin(a + k * 1.3) + 0.09 * (hash((long) (t * 45) * 31 + k) - 0.5);
                r = 0.5 + 0.22 * h2 + 0.13 * (hash((long) (t * 45) * 17 + k) - 0.5);
                much = 1.5 * Math.sin(t * (2.2 + 1.6 * h2) + k * 2.1) + 0.35;
            }
            default -> { // (more off the legs and hips than the head; swelling, sinking away, breaking off)
                h = 0.12 + 1.6 * h2 * h2;
                r = 0.27 + 0.1 * h1;
                much = 0.62 + 0.55 * Math.sin(t * (2 + 2.6 * h1) + k * 2.4) + 0.3 * Math.sin(t * (5 + 3 * h2) + k * 5.1);
            }
        }
        Bit b = new Bit();
        b.x = at.x + Math.cos(a) * r * wide;
        b.y = at.y + h * big;
        b.z = at.z + Math.sin(a) * r * wide;
        b.much = MathHelper.clamp(much, 0, 1.25) * (0.7 + 0.6 * h1);
        return b;
    }

    /** A moment of it: carried a little with the body, floating up, wandering as water does, out from the body and in again above. */
    private static void drift(Lit l, LivingEntity e, Vec3d at, int style, double t, double dt, double tall, double wide, double big) {
        int n = STRANDS[style];
        Vec3d moved = l.stood == null ? Vec3d.ZERO : at.subtract(l.stood);
        if (l.strands == null || l.strands.length != n || l.kind != style || moved.lengthSquared() > 16) {
            l.strands = new Strand[n];
            for (int k = 0; k < n; k++) l.strands[k] = new Strand();
            l.kind = style;
            moved = Vec3d.ZERO;
        }
        l.stood = at;
        // However fast they go it never trails more than this far behind them (a run leans it back, it isn't a comet).
        double pace = dt > 0 ? moved.horizontalLength() / dt : 0, drop = dt > 0 ? Math.abs(moved.y) / dt : 0;
        l.pace += (pace - l.pace) * (1 - Math.exp(-dt * 12));
        double keep = Math.max(CARRY[style], 1 - 0.75 * big / Math.max(0.01, l.pace * LIFE[style])), keepUp = Math.max(CARRY[style], 1 - 1.5 * big / Math.max(0.01, drop * LIFE[style])), life = LIFE[style], wander = WANDER[style] * big;
        for (int k = 0; k < n; k++) {
            Strand s = l.strands[k];
            double up = RISE[style] * tall * big * (0.75 + 0.5 * hash(k * 31L + 5));
            for (Bit b : s.bits) {
                b.age += dt / life;
                double q = b.age, rx = b.x - at.x, rz = b.z - at.z, far = Math.max(0.05, Math.hypot(rx, rz)), out = (q < 0.3 ? 0.75 * (1 - q / 0.3) : style == NIGHT ? 0.12 : -0.5 * Math.min(1, far * 2)) * wander;
                double vx = Math.sin(b.y * 2.3 - t * 2.9 + b.z * 1.9 + k * 0.35) + 0.6 * Math.sin(b.y * 4.7 - t * 4.3 + k), vz = Math.cos(b.y * 2.0 - t * 2.5 + b.x * 2.2 + k * 0.35) + 0.6 * Math.cos(b.y * 4.1 - t * 4.9 + k * 1.7);
                double sway = wander * (0.25 + 0.75 * Math.min(1, q * 2)) * 0.6;
                b.x += moved.x * keep + (vx * sway + rx / far * out) * dt;
                b.y += moved.y * keepUp + up * (0.3 + 0.9 * Math.min(1, q * 2.5)) * (1 + 0.25 * Math.sin(t * 2.1 + k * 1.3)) * dt;
                b.z += moved.z * keep + (vz * sway + rz / far * out) * dt;
            }
            while (!s.bits.isEmpty() && s.bits.get(s.bits.size() - 1).age >= 1) s.bits.remove(s.bits.size() - 1);
            s.since += dt;
            double gap = life / 22;
            Bit now = source(style, k, t, at, big, wide);
            if (s.bits.isEmpty() || s.since > gap) {
                s.bits.add(0, now);
                s.since = 0;
            } else s.bits.set(0, now); // (the end that's still on the body)
        }
    }

    private static void flame(VertexConsumer vc, Matrix4f m, Vec3d cam, LivingEntity e, Lit l, Vec3d at, int style, int c, long now, float tall, double wide, double big, boolean me) {
        double t = now / 1e9 + e.getId() * 0.37 % 10, dt = l.drawn == 0 ? 0 : Math.min(0.06, (now - l.drawn) / 1e9);
        l.drawn = now;
        if (style == SHROUD) {
            veil(vc, m, cam, l, at, c, t, dt, tall, wide, big, me);
            return;
        }
        drift(l, e, at, style, t, dt, tall, wide, big);
        double eye = at.add(0, 1, 0).distanceTo(cam), ex = (cam.x - at.x) / Math.max(0.1, eye), ez = (cam.z - at.z) / Math.max(0.1, eye);
        int body = style == NIGHT ? 0x0D0B13 : style == STORM ? EDGE[c] : BODY[c], edge = style == NIGHT ? mix(EDGE[c], BODY[c], 0.55f) : style == STORM ? BODY[c] : EDGE[c];
        double fine = Math.max(style == NIGHT ? 0.016 : 0.012, eye * 0.0022);
        // The hot middle of it, then its body, then the edge set back behind them all: it only shows round the outside.
        for (int lay = style == BLAZE || style == CINDER ? 0 : 1; lay < 3; lay++) {
            int rgb = lay == 0 ? mix(body, edge, 0.6f) : lay == 1 ? body : edge;
            double nearer = lay == 0 ? -0.05 : lay == 1 ? 0 : style == BLAZE ? 0.2 : 0.05;
            for (Strand s : l.strands) {
                int n = s.bits.size();
                Vec3d a0 = null, b0 = null, was = null;
                float al0 = 0;
                for (int i = 0; i < n; i++) {
                    Bit b = s.bits.get(i), p = s.bits.get(Math.max(0, i - 1)), q = s.bits.get(Math.min(n - 1, i + 1));
                    Vec3d v = new Vec3d(b.x - cam.x, b.y - cam.y, b.z - cam.z), way = new Vec3d(q.x - p.x, q.y - p.y, q.z - p.z);
                    double len = v.length(), u = Math.min(1, b.age);
                    double shape = style == NIGHT ? Math.min(1, u * 4) * (1 - u * u) : style == STORM ? 1 - u : Math.sqrt(Math.min(1, u / 0.25)) * Math.pow(1 - u, 0.75);
                    double w = b.much * HALF[style] * shape * Math.min(1, (n - 1 - i) / 4.0) * wide * (lay == 0 ? 0.42 : 1);
                    if (lay == 0) w *= clamp(1.5 - u * 1.6);
                    if (lay == 2) w = w < 0.004 ? 0 : w + fine;
                    Vec3d side = way.crossProduct(v);
                    side = side.lengthSquared() < 1e-9 ? was == null ? new Vec3d(1, 0, 0) : was : side.normalize();
                    if (was != null && side.dotProduct(was) < 0) side = side.multiply(-1);
                    was = side;
                    Vec3d o = v.multiply(1 + nearer / Math.max(0.5, len)), a1 = o.add(side.multiply(w)), b1 = o.subtract(side.multiply(w));
                    // Little of it across the front of them: you see who it is.
                    double rx = b.x - at.x, rz = b.z - at.z, ahead = clamp((rx * ex + rz * ez) * 6), across = clamp((0.5 * big - Math.abs(rx * ez - rz * ex)) * 6), h = (b.y - at.y) / big;
                    float al = (float) ((1 - (me ? 0.86 : 0.75) * ahead * across * clamp((h - 0.35) * 3) * clamp((2.05 - h) * 5)) * (lay == 1 ? style == NIGHT ? 0.93 : 0.82 : 1)) * l.level;
                    if (i > 0 && len > 0.6) face(vc, m, a0, b0, b1, a1, rgb, (al + al0) / 2);
                    a0 = a1;
                    b0 = b1;
                    al0 = al;
                }
            }
        }
    }

    // ---- Shroud: a skin of water standing off the body, hung on springs: it lags, bobs and settles, light running up it

    private static final int RINGS = 18, ROUND = 30;

    private static void veil(VertexConsumer vc, Matrix4f m, Vec3d cam, Lit l, Vec3d at, int c, double t, double dt, double tall, double wide, double big, boolean me) {
        if (l.rings == null || l.kind != SHROUD || l.rings[0].distanceTo(at) > 5) {
            l.rings = new Vec3d[RINGS + 1];
            l.going = new Vec3d[RINGS + 1];
            for (int i = 0; i <= RINGS; i++) {
                l.rings[i] = at;
                l.going[i] = Vec3d.ZERO;
            }
            l.kind = SHROUD;
        }
        for (int i = 0; i <= RINGS; i++) {
            double u = i / (double) RINGS, pull = 150 - 105 * u;
            // (in small steps, so it's as soft at any frame rate; the bottom hangs too, only less)
            int steps = Math.max(1, (int) Math.ceil(dt / 0.012));
            for (int k = 0; k < steps; k++) {
                double d = dt / steps;
                l.going[i] = l.going[i].add(at.subtract(l.rings[i]).multiply(pull * d)).multiply(Math.exp(-6.5 * d));
                l.rings[i] = l.rings[i].add(l.going[i].multiply(d));
            }
            Vec3d off = l.rings[i].subtract(at);
            if (off.length() > 0.95) l.rings[i] = at.add(off.normalize().multiply(0.95));
        }
        Vec3d[][] p = new Vec3d[RINGS + 1][ROUND + 1];
        int[][] col = new int[RINGS + 1][ROUND + 1];
        double high = 2.45 * tall * big;
        for (int i = 0; i <= RINGS; i++) {
            double u = i / (double) RINGS, h = 0.06 * big + u * high, fat = 0.6 * Math.pow(Math.sin(Math.PI * Math.pow(u, 0.85) * 0.985 + 0.02), 0.6) * (1 - 0.2 * u);
            for (int j = 0; j <= ROUND; j++) {
                double a = Math.PI * 2 * j / ROUND, wave = 0.05 * Math.sin(2 * a + h * 3 - t * 2.3) + 0.035 * Math.sin(3 * a - h * 4.6 + t * 1.7) + 0.03 * Math.sin(h * 6 - t * 4);
                double r = Math.max(0.005, fat + wave * Math.min(1, fat * 3)) * wide, lift = 0.12 * u * u * Math.sin(a * 3 + t * 1.9);
                p[i][j] = new Vec3d(l.rings[i].x - cam.x + Math.cos(a) * r + 0.1 * u * u * Math.sin(t * 1.3), l.rings[i].y - cam.y + h + lift, l.rings[i].z - cam.z + Math.sin(a) * r + 0.1 * u * u * Math.cos(t * 1.1));
            }
        }
        boolean[][] near = new boolean[RINGS + 1][ROUND + 1];
        for (int i = 0; i <= RINGS; i++) for (int j = 0; j <= ROUND; j++) {
            Vec3d along = p[Math.min(RINGS, i + 1)][j].subtract(p[Math.max(0, i - 1)][j]), round = p[i][(j + 1) % ROUND].subtract(p[i][(j + ROUND - 1) % ROUND]), n = along.crossProduct(round);
            double look = n.lengthSquared() < 1e-12 ? 0 : n.normalize().dotProduct(p[i][j].normalize()), h = i / (double) RINGS * 2.45, a = Math.PI * 2 * j / ROUND;
            // Clear where it's looked straight through, bright where it's seen along its skin, thin light running up it.
            double rim = clamp((0.62 - Math.abs(look)) / 0.4), run = clamp((Math.sin(2 * a + h * 5 - t * 4 + Math.sin(a * 3 + t)) - 0.86) * 7) * 0.45;
            near[i][j] = new Vec3d(Math.cos(a), 0, Math.sin(a)).dotProduct(p[i][j]) < 0;
            double al = clamp((near[i][j] ? me ? 0.07 : 0.1 : 0.3) + rim * rim * 0.85 + run * (near[i][j] ? 0.6 : 1)) * l.level;
            col[i][j] = (int) (al * 255) << 24 | mix(BODY[c], EDGE[c], (float) clamp(rim * rim * 1.1 + run * 1.5));
        }
        for (int side = 0; side < 2; side++) for (int i = 0; i < RINGS; i++) for (int j = 0; j < ROUND; j++) {
            if (near[i][j] != (side == 1) || p[i][j].lengthSquared() < 0.4) continue;
            put(vc, m, p[i][j], col[i][j]);
            put(vc, m, p[i][j + 1], col[i][j + 1]);
            put(vc, m, p[i + 1][j + 1], col[i + 1][j + 1]);
            put(vc, m, p[i + 1][j], col[i + 1][j]);
        }
    }

    private static void put(VertexConsumer vc, Matrix4f m, Vec3d p, int argb) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(argb);
    }

    private static void face(VertexConsumer vc, Matrix4f m, Vec3d a, Vec3d b, Vec3d c, Vec3d d, int rgb, float al) {
        int col = (int) (MathHelper.clamp(al, 0, 1) * 255) << 24 | rgb;
        put(vc, m, a, col);
        put(vc, m, b, col);
        put(vc, m, c, col);
        put(vc, m, d, col);
    }

    /** Pixel embers rising off the body through the flame and turning, gone small at the top (round them, so seen from anywhere). */
    private static void embers(VertexConsumer vc, Matrix4f m, Vec3d cam, LivingEntity e, Lit l, Vec3d at, int style, int c, long now, boolean inside) {
        int n = style == SHROUD ? 0 : style == CINDER ? 44 : style == STORM || style == NIGHT ? 5 : 9;
        double big = e.getHeight() / 1.8;
        for (int i = 0; i < n; i++) {
            double rate = 0.55 + 0.12 * (i % 4);
            double t = now / 1e9 * rate + i * 0.381 + e.getId() * 0.17;
            float q = (float) (t % 1);
            long lap = (long) Math.floor(t);
            double a = i * 2.39 + lap * 1.3, r = (0.25 + 0.35 * ((i * 29 + lap * 7) % 10) / 10.0) * big;
            Vec3d p = new Vec3d(at.x + Math.cos(a + q) * r + l.blow.x * q, at.y + 0.1 + q * 2.3 * big, at.z + Math.sin(a + q) * r + l.blow.z * q);
            if (inside && p.squaredDistanceTo(cam) < 0.8) continue;
            float z = 0.0293f * (0.9f - q * 0.7f) * Math.min(1, q * 6) * l.level;
            int rgb = style == NIGHT ? 0x0D0B13 : mix(EDGE[c], BODY[c], q);
            cube(vc, m, p.subtract(cam), z, rgb, EDGE[c], a + q * 4);
        }
    }

    /** Yours, flat, behind you on the menu's picture of you (feet at x, y; a block is `size` across). */
    static void preview(net.minecraft.client.gui.DrawContext c, float x, float y, float size, float a) {
        int style = Look.mine(Look.AURA), t = Look.mine(Look.TINT), f = (int) (System.nanoTime() / 1e9 * FPS) & FRAMES - 1;
        int w = (int) (CELL * size), px = (int) (x - w / 2f), py = (int) (y - w);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        for (int lay = 0; lay < 2; lay++) {
            int rgb = lay == 0 ? style == NIGHT ? 0x0D0B13 : BODY[t] : style == NIGHT ? mix(EDGE[t], BODY[t], 0.5f) : EDGE[t];
            c.setShaderColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, a * (lay == 0 ? 0.8f : 1));
            c.drawTexture(SHEET, px, py, w, w, f * 64, (style * 2 + lay) * 64, 64, 64, 1024, 640);
        }
        c.setShaderColor(1, 1, 1, 1);
    }

    /** Under it: a square-cut ring that runs out as it's let go, and crumbs of the floor drawn up off it, turning. */
    private static void ground(VertexConsumer vc, Matrix4f m, Vec3d cam, LivingEntity e, Lit l, Vec3d at, int style, int c, float s, long now) {
        if (!e.isOnGround()) return;
        double y = at.y + 0.02;
        float t = s / 0.45f;
        if (l.on && t < 1) {
            float k = 1 - (1 - t) * (1 - t) * (1 - t), r = 0.4f + 2.6f * k, w = 0.34f * (1 - t) * (1 - t) + 0.02f;
            int n = 40;
            for (int i = 0; i < n; i++) {
                if ((i * 7 + e.getId()) % 5 == 0) continue; // (torn, not a hoop)
                double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n, r0 = r + 0.09 * Math.sin(i * 2.7);
                quad(vc, m, cam, at.x + Math.cos(a0) * r0, at.z + Math.sin(a0) * r0, at.x + Math.cos(a1) * r0, at.z + Math.sin(a1) * r0,
                    at.x + Math.cos(a1) * (r0 - w), at.z + Math.sin(a1) * (r0 - w), at.x + Math.cos(a0) * (r0 - w), at.z + Math.sin(a0) * (r0 - w), y, EDGE[c], 0.9f * (1 - t));
            }
        }
        if (style == SHROUD || l.blow.horizontalLength() > 0.28) return; // (only stood in one place)
        BlockPos b = BlockPos.ofFloored(at.x, at.y - 0.2, at.z);
        var st = e.getWorld().getBlockState(b);
        if (st.isAir()) return;
        int rgb = FLOORS.computeIfAbsent(st, k -> Dents.colour(e.getWorld(), k, b, Direction.UP));
        for (int i = 0; i < 9; i++) {
            float q = (float) ((now / 1e9 * (0.3 + 0.05 * (i % 3)) + i * 0.618) % 1);
            long lap = (long) Math.floor(now / 1e9 * (0.3 + 0.05 * (i % 3)) + i * 0.618);
            double a = i * 2.4 + lap * 1.7, r = 0.75 + 0.5 * ((i * 37 + lap * 11) % 10) / 10.0;
            float z = 0.0293f * 0.5f * (1 + (i + (int) lap) % 3) * Math.min(1, q * 8) * Math.min(1, (1 - q) * 5) * l.level; // (a pixel's half, one to three)
            cube(vc, m, new Vec3d(at.x + Math.cos(a) * r, at.y + 0.05 + 1.5 * q * q + 0.25 * q, at.z + Math.sin(a) * r).subtract(cam), z, rgb, EDGE[c], a + q * 5);
        }
    }

    private static void cube(VertexConsumer vc, Matrix4f m, Vec3d p, float z, int rgb, int lit, double turn) {
        if (z < 0.002f) return;
        Vec3d x = new Vec3d(Math.cos(turn) * z, 0, Math.sin(turn) * z), w = new Vec3d(-Math.sin(turn) * z, 0, Math.cos(turn) * z), u = new Vec3d(0, z, 0);
        Vec3d[][] f = {{x, w, u}, {x.multiply(-1), w, u}, {w, x, u}, {w.multiply(-1), x, u}, {u, x, w}, {u.multiply(-1), x, w}};
        for (int i = 0; i < 6; i++) {
            if (f[i][0].dotProduct(p.add(f[i][0])) >= 0) continue; // (turned from us)
            int c = i == 4 ? mix(rgb, 0xFFFFFF, 0.2f) : i == 5 ? mix(rgb, lit, 0.55f) : mix(rgb, 0x1A1626, i % 2 == 0 ? 0.35f : 0.55f);
            for (int k = 0; k < 4; k++) {
                Vec3d q = p.add(f[i][0]).add(f[i][1].multiply(k == 0 || k == 3 ? -1 : 1)).add(f[i][2].multiply(k < 2 ? -1 : 1));
                vc.vertex(m, (float) q.x, (float) q.y, (float) q.z).color(0xFF000000 | c);
            }
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Vec3d cam, double x0, double z0, double x1, double z1, double x2, double z2, double x3, double z3, double y, int rgb, float a) {
        int c = (int) (MathHelper.clamp(a, 0, 1) * 255) << 24 | rgb;
        vc.vertex(m, (float) (x0 - cam.x), (float) (y - cam.y), (float) (z0 - cam.z)).color(c);
        vc.vertex(m, (float) (x1 - cam.x), (float) (y - cam.y), (float) (z1 - cam.z)).color(c);
        vc.vertex(m, (float) (x2 - cam.x), (float) (y - cam.y), (float) (z2 - cam.z)).color(c);
        vc.vertex(m, (float) (x3 - cam.x), (float) (y - cam.y), (float) (z3 - cam.z)).color(c);
    }

    private static int mix(int a, int b, float k) {
        return (int) MathHelper.lerp(k, a >> 16 & 255, b >> 16 & 255) << 16 | (int) MathHelper.lerp(k, a >> 8 & 255, b >> 8 & 255) << 8 | (int) MathHelper.lerp(k, a & 255, b & 255);
    }
}
