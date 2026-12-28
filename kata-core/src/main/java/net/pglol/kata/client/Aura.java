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
 * cut flat and hard-edged on twos, so it's anime's flame and still Minecraft's: a sheet of it behind the body, a
 * little licking up in front, a line round the body itself. It leans away from the way they move, flares as it's let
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
    }

    private static final Map<Integer, Lit> LIT = new HashMap<>();
    private static KeyBinding key;
    /** The floors it has been let out on, and their colour. */
    private static final Map<net.minecraft.block.BlockState, Integer> FLOORS = new HashMap<>();

    static void init() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.aura", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_GRAVE_ACCENT, "category.kata_core"));
    }

    static void tick(MinecraftClient mc) {
        if (mc.player == null) {
            LIT.clear();
            return;
        }
        boolean mine = on(mc.player.getId());
        while (key.wasPressed()) {
            if (mc.currentScreen != null || mc.player.isSpectator()) continue;
            mine = !mine;
            heard(mc.player.getId(), mine ? 1 : 0);
            Fight.send(KataNet.AURA, mine ? 1 : 0, 0);
        }
        if (mine && !mc.player.isAlive()) { // (it goes out with them)
            heard(mc.player.getId(), 0);
            Fight.send(KataNet.AURA, 0, 0);
        }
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
        float wide = (style == SHROUD ? 0.03f : 0.02f) * l.level * (1 + 0.6f * l.swell);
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
        Vec3d to = new Vec3d(cam.x - at.x, 0, cam.z - at.z);
        to = to.lengthSquared() < 1e-4 ? new Vec3d(1, 0, 0) : to.normalize();
        Vec3d side = new Vec3d(-to.z, 0, to.x);
        int f = (int) (now / 1e9 * FPS + e.getId() * 5L) & FRAMES - 1;
        int body = style == NIGHT ? 0x0D0B13 : BODY[c], edge = style == NIGHT ? mix(EDGE[c], BODY[c], 0.5f) : EDGE[c];
        float solid = switch (style) { case SHROUD -> 0.34f; case NIGHT -> 0.92f; case STORM -> 0.55f; default -> 0.72f; };
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucentEmissive(SHEET));
        MatrixStack.Entry m = ms.peek();
        // Round the body, not a card held up to the eye: the same flame wrapped as a ring of faces standing fixed
        // round them (turning slowly of its own accord), so walking round someone shows it from round the side,
        // the far faces seen dimmer through the near ones. Your own isn't drawn round the eye in first person.
        boolean inside = me && MinecraftClient.getInstance().options.getPerspective().isFirstPerson();
        double r = 0.54 * wide * big;
        if (!inside && at.add(0, 1, 0).distanceTo(cam) > r + 0.35) {
            double spin = s * 0.35 + e.getId() * 0.9;
            Vec3d base = at.subtract(cam);
            ring(vc, m, base, to, r, spin, l.blow, style * 2, f, body, solid * l.level, tall * big, 1);
            ring(vc, m, base, to, r + 0.02, spin, l.blow, style * 2 + 1, f, edge, l.level, tall * big, 1);
        }
        embers(vcp.getBuffer(RenderLayer.getDebugQuads()), m.getPositionMatrix(), cam, e, l, at, style, c, now, inside);
        ground(vcp.getBuffer(RenderLayer.getDebugQuads()), m.getPositionMatrix(), cam, e, l, at, style, c, s, now);
    }

    /** Faces round the body, the flame's frame wrapped round them (a slice of it on each), blown over the higher it goes. */
    private static void ring(VertexConsumer vc, MatrixStack.Entry m, Vec3d at, Vec3d toEye, double r, double spin, Vec3d blow, int row, int f, int rgb, float a, double tall, float up) {
        int faces = 8, n = 6;
        for (int j = 0; j < faces; j++) {
            double a0 = spin + Math.PI * 2 * j / faces, a1 = spin + Math.PI * 2 * (j + 1) / faces;
            Vec3d o0 = new Vec3d(Math.cos(a0) * r, 0, Math.sin(a0) * r), o1 = new Vec3d(Math.cos(a1) * r, 0, Math.sin(a1) * r);
            // The far side is seen through the near: dimmer, so it reads as behind.
            Vec3d out = o0.add(o1).normalize();
            float k = out.dotProduct(toEye) > 0 ? 1 : 0.55f;
            float u0 = (f + (float) j / faces) / FRAMES, u1 = (f + (j + 1f) / faces) / FRAMES;
            Vec3d was0 = null, was1 = null;
            for (int i = 0; i <= n; i++) {
                float u = up * i / n;
                double lean = Math.pow(u, 1.5);
                // (narrowing in a little as it rises: a flame, not a tube)
                double pinch = 1 - 0.18 * u;
                Vec3d lift = new Vec3d(blow.x * lean, u * CELL * tall + Math.max(-0.5, Math.min(0.5, blow.y)) * lean, blow.z * lean);
                Vec3d p0 = at.add(o0.multiply(pinch)).add(lift), p1 = at.add(o1.multiply(pinch)).add(lift);
                if (was0 != null) {
                    float v0 = (row + 1 - up * (i - 1) / n) / 10, v1 = (row + 1 - u) / 10;
                    put(vc, m, was0, u0, v0, rgb, a * k);
                    put(vc, m, was1, u1, v0, rgb, a * k);
                    put(vc, m, p1, u1, v1, rgb, a * k);
                    put(vc, m, p0, u0, v1, rgb, a * k);
                }
                was0 = p0;
                was1 = p1;
            }
        }
    }

    /** Pixel embers rising off the body through the flame and turning, gone small at the top (round them, so seen from anywhere). */
    private static void embers(VertexConsumer vc, Matrix4f m, Vec3d cam, LivingEntity e, Lit l, Vec3d at, int style, int c, long now, boolean inside) {
        int n = style == SHROUD ? 6 : style == STORM ? 16 : 11;
        double big = e.getHeight() / 1.8;
        for (int i = 0; i < n; i++) {
            double rate = 0.55 + 0.12 * (i % 4);
            double t = now / 1e9 * rate + i * 0.381 + e.getId() * 0.17;
            float q = (float) (t % 1);
            long lap = (long) Math.floor(t);
            double a = i * 2.39 + lap * 1.3, r = (0.25 + 0.35 * ((i * 29 + lap * 7) % 10) / 10.0) * big;
            Vec3d p = new Vec3d(at.x + Math.cos(a + q) * r + l.blow.x * q, at.y + 0.1 + q * 2.3 * big, at.z + Math.sin(a + q) * r + l.blow.z * q);
            if (inside && p.squaredDistanceTo(cam) < 0.8) continue;
            float z = 0.0293f * (2 - q * 1.6f) * Math.min(1, q * 6) * l.level;
            int rgb = style == NIGHT ? 0x0D0B13 : mix(EDGE[c], BODY[c], q);
            cube(vc, m, p.subtract(cam), z, rgb, EDGE[c], a + q * 4);
        }
    }

    /** One sheet of it, standing up square to the eye, blown over the higher it goes. (up: how much of its height; fade: gone by the top of that) */
    private static void sheet(VertexConsumer vc, MatrixStack.Entry m, Vec3d at, Vec3d side, Vec3d blow, int row, int f, int rgb, float a, double tall, double wide, float up, boolean fade) {
        int n = 6;
        double half = CELL / 2 * wide;
        Vec3d was = null;
        for (int i = 0; i <= n; i++) {
            float u = up * i / n;
            double lean = Math.pow(u, 1.5);
            Vec3d p = at.add(blow.x * lean, u * CELL * tall + Math.max(-0.5, Math.min(0.5, blow.y)) * lean, blow.z * lean);
            if (was != null) {
                float v0 = (row + 1 - up * (i - 1) / n) / 10, v1 = (row + 1 - u) / 10, a0 = fade ? a * (1 - (i - 1f) / n) : a, a1 = fade ? a * (1 - (float) i / n) : a;
                put(vc, m, was.subtract(side.multiply(half)), f / (float) FRAMES, v0, rgb, a0);
                put(vc, m, was.add(side.multiply(half)), (f + 1) / (float) FRAMES, v0, rgb, a0);
                put(vc, m, p.add(side.multiply(half)), (f + 1) / (float) FRAMES, v1, rgb, a1);
                put(vc, m, p.subtract(side.multiply(half)), f / (float) FRAMES, v1, rgb, a1);
            }
            was = p;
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

    private static void put(VertexConsumer vc, MatrixStack.Entry m, Vec3d p, float u, float v, int rgb, float a) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (MathHelper.clamp(a, 0, 1) * 255))
            .texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(m, 0, 1, 0);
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
            float z = 0.0293f * (1 + (i + (int) lap) % 3) * Math.min(1, q * 8) * Math.min(1, (1 - q) * 5) * l.level; // (a pixel's half, one to three)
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
