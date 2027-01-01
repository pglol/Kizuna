package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.katamod.Thief;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.HashMap;
import java.util.Map;

/** Who has your money: a small gold arrowhead over them, and at the edge of the screen, the way they went, when they're out of view. Nobody else sees it. */
final class ThiefMark {
    private ThiefMark() {}

    private static final int GOLD = 0xE0A64A, DARK = 0x14100A;
    /** Each of them, and when it was. */
    private static final Map<Integer, Long> WHO = new HashMap<>();
    private static final Matrix4f SEEN = new Matrix4f();
    private static Vec3d eye = Vec3d.ZERO;

    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Thief.ID, (p, ctx) -> {
            if (p.has()) WHO.put(p.entity(), net.pglol.kata.client.Clock.now());
            else WHO.remove(p.entity());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> WHO.clear());
        WorldRenderEvents.LAST.register(ctx -> {
            if (WHO.isEmpty()) return;
            SEEN.set(ctx.projectionMatrix()).mul(ctx.positionMatrix());
            eye = ctx.camera().getPos();
        });
        HudRenderCallback.EVENT.register((c, tick) -> { if (!net.pglol.kata.client.Clock.replaying()) hud(c, tick.getTickDelta(false)); });
    }

    private static void hud(DrawContext c, float part) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (WHO.isEmpty() || mc.world == null || mc.player == null || mc.options.hudHidden || mc.currentScreen != null || !net.pglol.kata.api.client.KataClientApi.mayHud("marks")) return;
        float w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        for (var one : WHO.entrySet()) {
            Entity e = mc.world.getEntityById(one.getKey());
            if (e == null || !e.isAlive()) continue;
            Vec3d at = e.getLerpedPos(part).add(0, e.getHeight() + 0.42, 0).subtract(eye);
            Vector4f v = SEEN.transform(new Vector4f((float) at.x, (float) at.y, (float) at.z, 1));
            boolean behind = v.w <= 0.05f;
            float x = v.x / Math.max(0.05f, Math.abs(v.w)), y = -v.y / Math.max(0.05f, Math.abs(v.w));
            float since = (net.pglol.kata.client.Clock.now() - one.getValue()) / 1e9f, in = MathHelper.clamp(since / 0.25f, 0, 1), pop = 1 + 0.9f * (1 - in) * (1 - in);
            float size = (float) MathHelper.clamp(6.5 - at.length() * 0.06, 4, 6) * pop;
            if (!behind && Math.abs(x) < 0.94f && Math.abs(y) < 0.9f) arrow(c, (x + 1) * w / 2, (y + 1) * h / 2 + MathHelper.sin(since * 3) * 0.8f, 0, 1, size, in);
            else {
                // Out of view: just in from the edge, pointing the way they are.
                if (behind && Math.abs(y) < 0.2f) y = 0.2f; // (behind you is down)
                float far = Math.max(Math.abs(x) / 0.93f, Math.abs(y) / 0.86f), px = x / far, py = y / far, len = (float) Math.max(0.001, Math.hypot(px * w, py * h));
                arrow(c, (px + 1) * w / 2, (py + 1) * h / 2, px * w / len, py * h / len, size, in * 0.9f);
            }
        }
    }

    /** One with its point at x, y, facing along dx, dy; a dark edge round it, so it's seen on anything. */
    private static void arrow(DrawContext c, float x, float y, float dx, float dy, float size, float alpha) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 200);
        c.getMatrices().multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotation((float) Math.atan2(-dx, dy)));
        c.getMatrices().scale(size / 6, size / 6, 1);
        for (int pass = 0; pass < 2; pass++) {
            int o = pass == 0 ? 1 : 0, rgb = (int) (255 * alpha * (pass == 0 ? 0.75f : 1)) << 24 | (pass == 0 ? DARK : GOLD);
            for (int row = 0; row < 6; row++) c.fill(-(row + 2) / 2 - o, -row - 1 - o, (row + 2) / 2 + o, -row + o, rgb);
        }
        c.getMatrices().pop();
    }
}
