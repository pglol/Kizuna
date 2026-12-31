package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.List;

/**
 * Down, and not up yet. The fall's the thing: your body goes where it goes, seen from outside (see Corpses.camera), and nothing's
 * over it till it has. Then the picture closes in a little, what did it is said in a line, and there are two things to choose from.
 */
public final class Down {
    private Down() {}

    private static final float AFTER = 1.1f;
    private static long since, lastDrawn;

    private static float age() {
        long now = net.minecraft.util.Util.getMeasuringTimeNano();
        if (since == 0 || now - lastDrawn > 500_000_000L) since = now;
        lastDrawn = now;
        return (now - since) / 1e9f;
    }

    private static float ease(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return 1 - (1 - x) * (1 - x) * (1 - x);
    }

    public static List<PressableWidget> buttons(int w, int h) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int x = Math.max(18, w / 14), y = h - Math.max(26, h / 9) - 54;
        return List.of(
            new Choice(x, y, "Get back up", 0, () -> {
                if (mc.player != null) mc.player.requestRespawn();
            }),
            new Choice(x, y + 24, "Leave", 1, () -> {
                boolean single = mc.isInSingleplayer();
                if (mc.world != null) mc.world.disconnect();
                if (single) mc.disconnect(new net.minecraft.client.gui.screen.MessageScreen(Text.translatable("menu.savingLevel")));
                else mc.disconnect();
                mc.scheduleStop(); // (as the menu's own Quit: Kata's played on its server only)
            }));
    }

    public static void draw(DrawContext c, int w, int h, Text what) {
        float t = age(), in = ease(t / 1.6f), said = ease((t - AFTER) / 0.6f);
        int bar = Math.round(Math.max(20, h / 11f) * in);
        c.fill(0, 0, w, bar, 0xFF0B0A09);
        c.fill(0, h - bar, w, h, 0xFF0B0A09);
        // Darker towards the foot of it, where the words are.
        c.fillGradient(0, h / 2, w, h - bar, 0x000B0A09, Ui.alpha(0x0B0A09, 0.72f * in));
        if (said <= 0.02f) return;
        var tr = MinecraftClient.getInstance().textRenderer;
        int x = Math.max(18, w / 14), y = h - Math.max(26, h / 9) - 54;
        String line = what == null ? "" : what.getString();
        float slide = 10 * (1 - said);
        c.fill(x, y - 14, x + Math.round(22 * said), y - 13, Ui.alpha(Ui.EDGE_LIT, said));
        if (!line.isEmpty()) Ui.text(c, tr, line, x - slide, y - 28, 1, Ui.alpha(Ui.SOFT, Math.max(0.03f, said)));
    }

    /** A word to choose, and the mark that comes to it. */
    private static final class Choice extends PressableWidget {
        private final Runnable does;
        private final int nth;
        private float over;
        private long last;

        Choice(int x, int y, String word, int nth, Runnable does) {
            super(x - 6, y, 150, 22, Text.literal(word));
            this.does = does;
            this.nth = nth;
        }

        @Override
        public void onPress() {
            if (net.minecraft.util.Util.getMeasuringTimeNano() - since < AFTER * 1e9f) return; // (not by a click that was meant for the fight)
            active = false;
            does.run();
        }

        @Override
        protected void renderWidget(DrawContext c, int mx, int my, float delta) {
            long now = net.minecraft.util.Util.getMeasuringTimeNano();
            float dt = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1e9f), a = ease(((now - since) / 1e9f - AFTER - 0.12f * (nth + 1)) / 0.5f);
            last = now;
            over += ((isSelected() && active ? 1 : 0) - over) * (1 - (float) Math.exp(-dt * 16));
            if (a <= 0.03f) return;
            int x = getX() + 6, y = getY() + 5;
            c.fill(x, y - 1, x + 2, y + 11, Ui.alpha(Ui.EDGE_LIT, a * over));
            Ui.text(c, MinecraftClient.getInstance().textRenderer, getMessage().getString(), x + 8 * over, y, 1.25f, Ui.alpha(nth == 0 ? Ui.TEXT : Ui.SOFT, a * (0.72f + 0.28f * over) * (active ? 1 : 0.5f)));
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder b) {
            appendDefaultNarrations(b);
        }
    }
}
