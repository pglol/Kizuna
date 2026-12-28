package net.pglol.katamod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.pglol.kata.client.Ui;
import net.pglol.katamod.TownStory;

import java.util.ArrayList;
import java.util.List;

/**
 * The run to school on screen: one slim card under the top edge with what this roof asks of you (your own
 * keys named in it), a line of ticks for how far along you are, and the clock. Someone's message has their
 * name over it. Reaching school it says what they say, and your time.
 */
final class StoryHud {
    private StoryHud() {}

    private static final int GOLD = 0xFFE0A64A, INK = 0xD80F1012, PAPER = 0xFFF2ECE0, DIM = 0xFF8E887C;
    private static TownStory.Step step;
    private static long heardAt, newAt;

    static void heard(TownStory.Step s) {
        long now = System.nanoTime();
        if (step == null || step.at() != s.at() || step.kind() != s.kind()) newAt = now;
        step = s.kind() == 0 ? null : s;
        heardAt = now;
    }

    private static String keys(String t) {
        var o = MinecraftClient.getInstance().options;
        return t.replace("{forward}", key(o.forwardKey)).replace("{jump}", key(o.jumpKey)).replace("{sneak}", key(o.sneakKey)).replace("{sprint}", key(o.sprintKey));
    }

    private static String key(KeyBinding k) {
        return "[" + k.getBoundKeyLocalizedText().getString() + "]";
    }

    private static List<String> wrap(TextRenderer tr, String t, int width) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String w : t.split(" ")) {
            if (line.length() > 0 && tr.getWidth(line + " " + w) > width) {
                out.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(w);
        }
        out.add(line.toString());
        return out;
    }

    private static String clock(float secs) {
        return (int) (secs / 60) + ":" + String.format("%04.1f", secs % 60);
    }

    static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (step == null || mc.options.hudHidden || mc.player == null || mc.currentScreen != null) return;
        float since = (System.nanoTime() - heardAt) / 1e9f, shown = (System.nanoTime() - newAt) / 1e9f;
        boolean there = step.kind() == 2;
        if (since > (there ? 9 : 4)) {
            step = null;
            return;
        }
        TextRenderer tr = mc.textRenderer;
        float in = 1 - (float) Math.pow(1 - Math.min(1, shown / 0.35f), 3);
        List<String> lines = wrap(tr, keys(step.text()), 250);
        float sc = 0.85f;
        int w = 0;
        for (String l : lines) w = Math.max(w, (int) (tr.getWidth(l) * sc));
        w = Math.max(w, 150) + 30;
        boolean who = !step.who().isEmpty();
        int h = 17 + lines.size() * 10 + (who ? 10 : 0), cx = c.getScaledWindowWidth() / 2, y = (int) (-h + (h + 8) * in) + net.pglol.kata.client.Hud.topBar();
        BoutHud.para(c, cx - w / 2f, y, w, h, 7, INK);
        int ty = y + 6;
        if (who) {
            Ui.text(c, tr, step.who(), cx - tr.getWidth(step.who()) * 0.65f / 2, ty, 0.65f, GOLD);
            ty += 10;
        }
        for (String l : lines) {
            Ui.text(c, tr, l, cx - tr.getWidth(l) * sc / 2, ty, sc, PAPER);
            ty += 10;
        }
        // How far along, and the clock.
        float secs = step.ticks() / 20f + (there || step.at() == 0 ? 0 : since);
        String t = there ? clock(secs) + (step.best() == 0 || step.ticks() < step.best() ? "   best yet" : "   best " + clock(step.best() / 20f)) : clock(secs);
        int n = step.of(), pw = 8, gap = 3, tw = (int) (tr.getWidth(t) * 0.6f), all = n * (pw + gap) + 6 + tw;
        int px = cx - all / 2, py = y + h - 7;
        for (int k = 1; k <= n; k++) {
            c.fill(px, py, px + pw, py + 2, k <= step.at() ? GOLD : 0x558E887C);
            px += pw + gap;
        }
        Ui.text(c, tr, t, px + 3, py - 2, 0.6f, there ? GOLD : DIM);
    }
}
