package net.pglol.katamod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.pglol.kata.client.MeditationScreen;
import net.pglol.kata.client.Ui;

/** What you've got, on a tab of ink at the top corner of the menu, whichever part of it's open: cash, then credits. They count to a new amount. */
final class Purse {
    private Purse() {}

    private static final int PAPER = 0xF0E9DC, DIM = 0x8E887C, GOLD = 0xE0A64A, INK = 0x0F1012;
    private static double cash = -1, credits = -1;

    private static double count(double v, long to) {
        if (v < 0 || Math.abs(to - v) < 1) return to;
        return v + (to - v) * 0.12;
    }

    static void draw(MeditationScreen s, DrawContext c, int right, int top, float a) {
        cash = count(cash, ShopTab.w.cash());
        credits = count(credits, ShopTab.w.credits());
        var tr = MinecraftClient.getInstance().textRenderer;
        String m = String.format(java.util.Locale.ROOT, "¥%,d", Math.round(cash)), k = String.format(java.util.Locale.ROOT, "%,d", Math.round(credits));
        float mw = Ui.width(tr, m, 0.8f), kw = Ui.width(tr, k, 0.8f), cw = Ui.width(tr, "CASH", 0.6f), rw = Ui.width(tr, "CREDITS", 0.6f);
        float w = 12 + mw + 4 + cw + 18 + kw + 4 + rw + 10, h = 16, x = right - w, y = top - h + 4 * (1 - a);
        MeditationScreen.slanted(c, x, y, w, h, 7, Ui.alpha(INK, 0.94f * a));
        c.fill((int) x + 7, (int) y, right, (int) y + 1, Ui.alpha(GOLD, 0.55f * a));
        float t = x + 13;
        Ui.text(c, tr, m, t, y + 5.5f, 0.8f, Ui.alpha(PAPER, a));
        Ui.text(c, tr, "CASH", t += mw + 4, y + 6.8f, 0.6f, Ui.alpha(DIM, a));
        t += cw + 8;
        MeditationScreen.slanted(c, t - 1, y + 4, 2, 9, 3, Ui.alpha(PAPER, 0.25f * a));
        t += 9;
        Ui.text(c, tr, k, t, y + 5.5f, 0.8f, Ui.alpha(GOLD, a));
        Ui.text(c, tr, "CREDITS", t + kw + 4, y + 6.8f, 0.6f, Ui.alpha(DIM, a));
    }
}
