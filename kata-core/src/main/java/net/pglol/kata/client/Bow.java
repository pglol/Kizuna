package net.pglol.kata.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.KataNet;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * The bow (V): heels together, hands flat at the sides, a bend from the waist with the back straight and
 * the eyes down, held a breath, and up. Anyone can, any time; an event asking for one shows the prompt.
 */
public final class Bow {
    private Bow() {}

    public static KeyBinding key;
    private static final Map<Integer, Long> BOWS = new HashMap<>();
    private static boolean asked;
    private static long askedAt, sentAt;
    private static final float LEN = 1.6f;

    static void init() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.bow", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.kata_core"));
    }

    static void heard(int entity, int kind, int a) {
        if (kind == KataNet.BOW && a == 1) {
            HONOURED.put(entity, System.nanoTime());
            if (HONOURED.size() > 128) HONOURED.clear();
        } else if (kind == KataNet.BOW) {
            BOWS.put(entity, System.nanoTime());
            if (BOWS.size() > 128) BOWS.clear();
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null && entity == mc.player.getId()) asked = false; // taken
        } else if (kind == KataNet.BOW_ASK) {
            asked = a == 1;
            askedAt = System.nanoTime();
        }
    }

    // ---- what it looks like: a brushed circle round the feet, and, honour shown, a line of gold climbing the body ----

    private static final Map<Integer, Long> HONOURED = new HashMap<>();
    private static final float RING = 1.9f, CLIMB = 1.1f;

    /** Gold, from the feet to over the head and gone. */
    static void line(LivingEntity e, net.minecraft.client.render.entity.model.PlayerEntityModel<?> model, net.minecraft.client.util.math.MatrixStack ms,
                     net.minecraft.client.render.VertexConsumerProvider vcp) {
        Long at = HONOURED.get(e.getId());
        if (at == null) return;
        float t = (System.nanoTime() - at) / 1e9f / CLIMB;
        if (t >= 1) return;
        // (Heights are from the eye here: the model's feet are 1.5 below its middle, drawn upside down.)
        org.joml.Vector3f feet = ms.peek().getPositionMatrix().transformPosition(0, 1.5f, 0, new org.joml.Vector3f());
        float tall = e.getHeight(), top = feet.y + (tall + 0.9f) * smooth(t);
        java.util.function.Consumer<net.minecraft.client.render.VertexConsumer> all = vc -> model.render(ms, vc, 0xF000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV, -1);
        Edge.round(vcp, 0.025f, 0xFFFFF6D8, 0.2f, null, top - 0.75f, top, all);
        Edge.round(vcp, 0.055f, 0xF0F2B632, 0.45f, null, top - 0.95f, top, all);
    }

    /** The circle: one stroke of the brush round the feet as they go down, running dry, then lifted off from where it began. */
    static void render(net.minecraft.client.util.math.MatrixStack ms, net.minecraft.client.render.VertexConsumerProvider vcp, net.minecraft.util.math.Vec3d cam, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || BOWS.isEmpty() && HONOURED.isEmpty()) return;
        java.util.Set<Integer> who = new java.util.HashSet<>(BOWS.keySet());
        who.addAll(HONOURED.keySet());
        var vc = vcp.getBuffer(net.minecraft.client.render.RenderLayer.getDebugQuads());
        var m = ms.peek().getPositionMatrix();
        for (int id : who) {
            if (!(mc.world.getEntityById(id) instanceof LivingEntity e)) continue;
            Long b = BOWS.get(id), h = HONOURED.get(id);
            if (b != null) { // (a thread of paper white under the ink, so it's seen on a dark floor too)
                stroke(vc, m, e, cam, td, (System.nanoTime() - b) / 1e9f, 0.95f, 0.125f, 0xF4EEDF, id, 0.012f);
                stroke(vc, m, e, cam, td, (System.nanoTime() - b) / 1e9f, 0.95f, 0.1f, 0x15131A, id, 0.02f);
            }
            if (h != null) stroke(vc, m, e, cam, td, (System.nanoTime() - h) / 1e9f, 1.12f, 0.05f, 0xF2B632, id + 7, 0.026f);
        }
    }

    private static void stroke(net.minecraft.client.render.VertexConsumer vc, org.joml.Matrix4f m, LivingEntity e, net.minecraft.util.math.Vec3d cam, float td,
                               float s, float r, float wide, int rgb, int seed, float up) {
        if (s >= RING) return;
        float tip = smooth(s / 0.5f) * 0.94f, tail = smooth((s - 1.15f) / (RING - 1.15f)) * 0.94f;
        net.minecraft.util.math.Vec3d at = e.getLerpedPos(td).subtract(cam);
        double from = Math.toRadians(e.bodyYaw + 120);
        int n = 72;
        float[][] was = null;
        for (int i = 0; i <= n; i++) {
            float u = i / (float) n;
            if (u < tail || u > tip) {
                was = null;
                continue;
            }
            // Pressed down where it starts, thinning as the brush runs dry; the edge a little rough.
            float w = wide * (1.25f - 0.95f * u) * (0.82f + 0.18f * MathHelper.sin(u * 61 + seed)) * Math.min(1, (tip - u) * 14 + 0.12f) * Math.min(1, (u - tail) * 20 + 0.15f);
            float rr = r * (1 + 0.035f * MathHelper.sin(u * 5.1f + seed));
            double a = from + u * Math.PI * 2;
            float cx = (float) Math.cos(a), cz = (float) Math.sin(a), y = (float) at.y + up;
            float[][] now = {{(float) at.x + cx * (rr - w), y, (float) at.z + cz * (rr - w)}, {(float) at.x + cx * (rr + w), y, (float) at.z + cz * (rr + w)}};
            if (was != null) for (float[] p : new float[][] {was[0], was[1], now[1], now[0]}) vc.vertex(m, p[0], p[1], p[2]).color(0xF0000000 | rgb);
            was = now;
        }
    }

    static void tick(MinecraftClient mc) {
        HONOURED.values().removeIf(at -> System.nanoTime() - at > 3_000_000_000L);
        if (mc.player == null) {
            asked = false;
            return;
        }
        while (key.wasPressed()) {
            if (mc.currentScreen != null || Grip.involved() || Rigging.active() || !mc.player.isOnGround()) continue;
            if ((System.nanoTime() - sentAt) / 1e9f < LEN) continue;
            sentAt = System.nanoTime();
            Fight.send(KataNet.BOW, 0, 0);
        }
    }

    public static boolean bowing(LivingEntity e) {
        Long at = BOWS.get(e.getId());
        return at != null && (System.nanoTime() - at) / 1e9f < LEN;
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    static void pose(LivingEntity e, Pose out) {
        Long at = BOWS.get(e.getId());
        if (at == null) return;
        float s = (System.nanoTime() - at) / 1e9f;
        if (s >= LEN) {
            if (s >= RING) BOWS.remove(e.getId());
            return;
        }
        // Into it, held, and up again.
        float k = s < 0.45f ? smooth(s / 0.45f) : s < 1.05f ? 1 : 1 - smooth((s - 1.05f) / (LEN - 1.05f));
        // Standing to attention first (feet together, hands to the sides), then the bend.
        float stand = Math.min(1, s / 0.2f) * (s < 1.05f ? 1 : 1 - smooth((s - 1.05f) / (LEN - 1.05f)));
        for (Bone b : new Bone[] {Bone.RIGHT_ARM, Bone.LEFT_ARM, Bone.RIGHT_FOREARM, Bone.LEFT_FOREARM, Bone.RIGHT_LEG, Bone.LEFT_LEG, Bone.RIGHT_SHIN, Bone.LEFT_SHIN})
            for (int a = 0; a < 3; a++) out.set(b, a, MathHelper.lerp(stand, out.get(b, a), 0));
        out.set(Bone.RIGHT_ARM, Pose.ROLL, MathHelper.lerp(stand, out.get(Bone.RIGHT_ARM, Pose.ROLL), 3));
        out.set(Bone.LEFT_ARM, Pose.ROLL, MathHelper.lerp(stand, out.get(Bone.LEFT_ARM, Pose.ROLL), -3));
        out.set(Bone.RIGHT_ARM, Pose.PITCH, -8 * k);
        out.set(Bone.LEFT_ARM, Pose.PITCH, -8 * k);
        out.set(Bone.CHEST, Pose.PITCH, MathHelper.lerp(stand, out.get(Bone.CHEST, Pose.PITCH), 0) + 34 * k);
        out.set(Bone.HEAD, Pose.PITCH, MathHelper.lerp(stand, out.get(Bone.HEAD, Pose.PITCH), 0) + 14 * k);
        out.offset[2] = MathHelper.lerp(stand, out.offset[2], 0) + 1.2f * k; // the hips go back a little as the chest goes forward
        out.gait = false;
    }

    /** An event asks for a bow: the prompt, off to the side of the crosshair. */
    static void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!asked || mc.options.hudHidden || mc.currentScreen != null || mc.player == null) return;
        var tr = mc.textRenderer;
        String k = key.getBoundKeyLocalizedText().getString().toUpperCase(java.util.Locale.ROOT), label = "Bow";
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        int kw = tr.getWidth(k) + 8, lw = tr.getWidth(label), total = kw + 6 + lw;
        float in = smooth((System.nanoTime() - askedAt) / 1e9f / 0.3f);
        float pulse = 0.75f + 0.25f * MathHelper.sin((System.nanoTime() % 6_283_000_000L) / 1e9f * 4);
        int x = w / 2 - total / 2, y = (int) (h * 0.62f + 8 * (1 - in));
        c.fill(x - 4, y - 3, x + total + 4, y + 12, Ui.alpha(0x0E0F11, 0.6f * in));
        c.fill(x, y - 1, x + kw, y + 10, Ui.alpha(0xE0A64A, in * pulse));
        c.drawText(tr, k, x + 4, y + 1, Ui.alpha(0x111111, in), false);
        c.drawText(tr, label, x + kw + 6, y + 1, Ui.alpha(0xE8E2D6, in), false);
    }
}
