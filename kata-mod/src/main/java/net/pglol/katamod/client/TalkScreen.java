package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.client.Ui;
import net.pglol.katamod.Talk;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Talking to someone: their name and what they're saying along the bottom, spoken out as you read, and
 * your answers under it (click one, or its number). The world goes on behind it. Escape walks off.
 */
public final class TalkScreen extends Screen {
    private static final int PAPER = 0xFFF2ECE0, DIM = 0xFF8E887C, GOLD = 0xFFE0A64A;
    private static final int ROW = 15;

    private Talk.Say say;
    private long saidAt = System.nanoTime();
    private final long openedAt = System.nanoTime();
    private final float[] hover = new float[8];
    private boolean answered, over;

    private TalkScreen(Talk.Say say) {
        super(Text.literal(say.name()));
        this.say = say;
    }

    /** A line from the server: shown, or with nothing in it, the end. */
    static void heard(Talk.Say s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.currentScreen instanceof TalkScreen t) {
            if (s.text().isEmpty()) {
                t.over = true;
                t.close();
            } else {
                t.say = s;
                t.saidAt = System.nanoTime();
                t.answered = false;
            }
        } else if (!s.text().isEmpty()) {
            if (mc.currentScreen == null) mc.setScreen(new TalkScreen(s));
            else ClientPlayNetworking.send(new Talk.Answer(s.seq(), -1)); // (busy with something else)
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        if (!over && !answered) ClientPlayNetworking.send(new Talk.Answer(say.seq(), -1));
        over = true;
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float d) {
        c.fillGradient(0, height / 2, width, height, 0x00000000, 0xB4060608);
    }

    private int w() {
        return Math.min(360, width - 40);
    }

    private int answersY() {
        return height - 22 - Math.max(1, say.answers().size()) * ROW;
    }

    /** How much of the line's been said (a letter every fortieth of a second or so). */
    private int said() {
        return (int) ((System.nanoTime() - saidAt) / 1e9 * 42);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float d) {
        super.render(c, mx, my, d);
        float in = MathHelper.clamp((System.nanoTime() - openedAt) / 1.6e8f, 0, 1);
        in = 1 - (1 - in) * (1 - in) * (1 - in);
        int w = w(), x = width / 2 - w / 2, slide = Math.round((1 - in) * 14);
        List<OrderedText> lines = textRenderer.wrapLines(Text.literal(say.text()), w - 24);
        int ay = answersY() + slide, ty = ay - 10 - lines.size() * 11, top = ty - 22;
        c.fill(x, top, x + w, ay - 5, Ui.alpha(0xFF0F1012, 0.88f * in));
        c.fill(x, top, x + 2, ay - 5, Ui.alpha(GOLD, in));
        c.drawText(textRenderer, say.name(), x + 12, top + 7, Ui.alpha(PAPER, in), false);
        if (!say.role().isEmpty()) Ui.text(c, textRenderer, say.role(), x + 18 + textRenderer.getWidth(say.name()), top + 9, 0.75f, Ui.alpha(GOLD, in));
        int left = said(), all = 0;
        for (int i = 0; i < lines.size(); i++) {
            int len = length(lines.get(i));
            if (left > all) c.drawText(textRenderer, first(lines.get(i), left - all), x + 12, ty + i * 11, Ui.alpha(PAPER, in * 0.94f), false);
            all += len;
        }
        for (int i = 0; i < say.answers().size(); i++) {
            int y = ay + i * ROW;
            boolean on = left >= all && mx >= x && mx < x + w && my >= y && my < y + ROW - 2;
            hover[i & 7] += ((on ? 1 : 0) - hover[i & 7]) * 0.35f;
            float h = hover[i & 7], show = in * (left >= all ? 1 : 0.35f);
            c.fill(x, y, x + w, y + ROW - 2, Ui.alpha(0xFF0F1012, (0.72f + 0.2f * h) * in));
            c.fill(x, y, x + 2, y + ROW - 2, Ui.alpha(GOLD, h * in));
            Ui.text(c, textRenderer, String.valueOf(i + 1), x + 9 + h * 3, y + 3.5f, 0.8f, Ui.alpha(GOLD, show));
            Ui.text(c, textRenderer, say.answers().get(i), x + 21 + h * 3, y + 3, 0.9f, Ui.alpha(h > 0.5f ? PAPER : 0xFFC9C2B4, show));
            SoftTalk.hints(c, say.seq(), i, x + w - 6, y + 3, show, false); // (what the party would say)
        }
    }

    private static int length(OrderedText t) {
        int[] n = {0};
        t.accept((i, s, cp) -> {
            n[0]++;
            return true;
        });
        return n[0];
    }

    private static OrderedText first(OrderedText t, int count) {
        return v -> {
            int[] n = {0};
            return t.accept((i, s, cp) -> n[0]++ >= count || v.accept(i, s, cp));
        };
    }

    private void pick(int i) {
        if (answered || i < 0 || i >= say.answers().size()) return;
        answered = true;
        ClientPlayNetworking.send(new Talk.Answer(say.seq(), i));
    }

    /** Still being said: all of it at once. True if it was. */
    private boolean hurry() {
        if (said() >= say.text().length()) return false;
        saidAt = System.nanoTime() - 60_000_000_000L;
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (hurry()) return true;
        int i = (int) Math.floor((my - answersY()) / ROW), x = width / 2 - w() / 2;
        if (my >= answersY() && mx >= x && mx < x + w()) pick(i);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_8) {
            if (!hurry()) pick(key - GLFW.GLFW_KEY_1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_SPACE) return hurry() || true;
        return super.keyPressed(key, scan, mods);
    }
}
