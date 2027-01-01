package net.pglol.katamod.client.story;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.client.Clock;
import net.pglol.kata.client.Ui;
import net.pglol.katamod.story.Story;

/** What there is to do now, said quietly at the left: there when it changes, then faint. */
final class QuestView {
    private QuestView() {}

    private static Story.Now now = new Story.Now("", "", false);
    private static long since;

    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Story.Now.ID, (m, ctx) -> {
            if (!m.equals(now)) since = System.nanoTime();
            now = m;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> now = new Story.Now("", "", false));
        HudRenderCallback.EVENT.register((c, tick) -> draw(c));
    }

    private static void draw(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (now.objective().isEmpty() || Clock.replaying() || mc.currentScreen != null || DreamView.on() || DreamView.black) {
            if (DreamView.on() || DreamView.black) since = System.nanoTime(); // (new to them once they can see it)
            return;
        }
        float t = (System.nanoTime() - since) / 1e9f, in = MathHelper.clamp(t / 0.8f, 0, 1);
        float a = in * in * (3 - 2 * in) * (1 - 0.55f * MathHelper.clamp((t - 7) / 2, 0, 1));
        float x = 10 - 6 * (1 - in), y = c.getScaledWindowHeight() * 0.3f;
        int mark = now.high() ? 0xE0A64A : 0xB8B2A4;
        c.fill((int) x, (int) y, (int) x + 1, (int) y + 20, Ui.alpha(mark, a * 0.9f));
        Ui.text(c, mc.textRenderer, now.title(), x + 6, y + 1, 0.75f, Ui.alpha(mark, Math.max(0.03f, a * 0.85f)));
        Ui.text(c, mc.textRenderer, now.objective(), x + 6, y + 11, 0.95f, Ui.alpha(0xF2ECE0, Math.max(0.03f, a)));
    }
}
