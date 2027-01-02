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

/** What there is to do now, said quietly at the left: there when it changes, then faint. And when a quest's done, what it got you. */
public final class QuestView {
    private QuestView() {}

    private static Story.Now now = new Story.Now("", "", false);
    private static long since;

    /** Not to be shown (see client.QuestLog). */
    private static final java.util.Set<String> HIDDEN = new java.util.HashSet<>();
    private static Story.Done done;
    private static long doneAt;

    public static boolean tracks(String title) {
        return !HIDDEN.contains(title);
    }

    public static void track(String title) {
        if (!HIDDEN.remove(title)) HIDDEN.add(title);
        since = System.nanoTime();
    }

    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Story.Done.ID, (m, ctx) -> {
            done = m;
            doneAt = System.nanoTime();
            ctx.client().getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(net.minecraft.sound.SoundEvents.ITEM_BOOK_PAGE_TURN, 0.7f, 0.8f));
        });
        ClientPlayNetworking.registerGlobalReceiver(Story.Now.ID, (m, ctx) -> {
            if (!m.equals(now)) since = System.nanoTime();
            now = m;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> now = new Story.Now("", "", false));
        HudRenderCallback.EVENT.register((c, tick) -> draw(c));
    }

    /** Its name, stamped; and what there was in it for you. */
    private static void over(DrawContext c, MinecraftClient mc) {
        if (done == null || Clock.replaying() || mc.options.hudHidden) return;
        float t = (System.nanoTime() - doneAt) / 1e9f;
        if (t > 6.5f) {
            done = null;
            return;
        }
        float in = MathHelper.clamp(t / 0.5f, 0, 1), a = (1 - (1 - in) * (1 - in)) * MathHelper.clamp((6.5f - t) / 0.7f, 0, 1);
        float tw = Ui.width(mc.textRenderer, done.title(), 1.7f), pw = Ui.width(mc.textRenderer, done.prize(), 0.8f), w = Math.max(tw, pw) + 84;
        float x = c.getScaledWindowWidth() / 2f - w / 2, y = c.getScaledWindowHeight() * 0.17f - 6 * (1 - in);
        net.pglol.kata.client.MeditationScreen.slanted(c, x, y, w * in, 40, 12, Ui.alpha(0x0F1012, 0.88f * a));
        Ui.text(c, mc.textRenderer, done.title(), x + 24, y + 8, 1.7f, Ui.alpha(0xF2ECE0, Math.max(0.03f, a)));
        Ui.text(c, mc.textRenderer, done.prize(), x + 24, y + 26, 0.8f, Ui.alpha(0xE0A64A, Math.max(0.03f, a)));
        float s = MathHelper.clamp((t - 0.55f) / 0.14f, 0, 1);
        if (s <= 0) return;
        float size = 1 + 1.2f * (1 - s) * (1 - s);
        c.getMatrices().push();
        c.getMatrices().translate(x + w - 30, y + 20, 0);
        c.getMatrices().multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(-9));
        c.getMatrices().scale(size, size, 1);
        c.fill(-14, -14, 14, 14, Ui.alpha(0xD9472B, a * s));
        c.fill(-12, -12, 12, 12, Ui.alpha(0xB83A22, a * s));
        c.fill(-11, -11, 11, 11, Ui.alpha(0xD9472B, a * s));
        Ui.text(c, mc.textRenderer, "済", -9, -8, 2, Ui.alpha(0xF2ECE0, Math.max(0.03f, a * s)));
        c.getMatrices().pop();
    }

    private static void draw(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        over(c, mc);
        if (!tracks(now.title())) return;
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
