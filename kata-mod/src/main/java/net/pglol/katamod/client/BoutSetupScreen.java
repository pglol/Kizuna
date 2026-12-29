package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.client.Ui;
import net.pglol.katamod.BoutNet;

/**
 * The first one on the mat chooses the bout: eight cards (the kind of bout), then the settings under
 * them (who against, best of, the time, the bots' level), then Begin. Escape steps aside. The world
 * keeps going behind it.
 */
public final class BoutSetupScreen extends Screen {
    private static final int PAPER = 0xFFF2ECE0, DIM = 0xFF8E887C, GOLD = 0xFFE0A64A, AKA = 0xFFC8342B;
    private static final String[][] MODES = {
        {"組手", "KUMITE", "Points, and no stopping.", "Lead by eight, or at time."},
        {"一本勝負", "IPPON SHOBU", "One knockdown blow,", "or two good ones."},
        {"喧嘩", "KENKA", "Knocked out twice loses.", "One second wind."},
        {"倒し", "TAKEDOWN", "Put them down three times.", "A free fight."},
        {"お山の大将", "OYAMA NO TAISHO", "King of the hill.", "Hold the mat."},
        {"百人組手", "GAUNTLET", "Bot after bot.", "How long can you last?"},
        {"乱戦", "CUSTOM GAME", "Red against blue, 1 to 5 a side.", "Your rules."},
        {"生存", "SURVIVAL", "Together, against all of them.", "How many can you put down?"},
    };
    /** The cards, in order, as the server's mode numbers. */
    private static final int[] MODE_OF = {BoutNet.OFFICIAL, BoutNet.SUDDEN, BoutNet.KNOCKOUT, BoutNet.TAKEDOWN, BoutNet.KOTH, BoutNet.GAUNTLET, BoutNet.BRAWL, BoutNet.SURVIVAL};
    private static final int[] ROUNDS = {1, 3, 5}, MINUTES = {1, 2, 3, 5};
    private static final String[] LEVELS = {"SHODAN", "NORMAL", "EXPERT", "MASTER"};

    private final boolean botsOnly;
    private int card = 0, bots = 0, rounds = 0, minutes = 1, level = 1;
    /** The custom game's own: places a side, health (percent), bots in the empty places, off the mat is out. */
    private final int[] slide = {2, 2, 100};
    private boolean fill = true, ringOut = true;
    private int dragging = -1;
    private boolean sent;
    private final long openedAt = System.nanoTime();
    private final float[] hover = new float[8];

    public BoutSetupScreen(boolean botsOnly) {
        super(Text.literal("The bout"));
        this.botsOnly = botsOnly;
        if (botsOnly) bots = 1;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float d) {
        c.fillGradient(0, height / 4, width, height, 0x00000000, 0xC8060608);
    }

    private float secs() {
        return (System.nanoTime() - openedAt) / 1e9f;
    }

    private static float ease(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return 1 - (1 - x) * (1 - x) * (1 - x);
    }

    private int mode() {
        return MODE_OF[card];
    }

    private int cardW() {
        return Math.min(120, (width - 60) / 4);
    }

    private static final int CH = 54, GAP = 6;

    private int cardsY() {
        return height / 2 - 106;
    }

    private int cardX(int i) {
        int cw = cardW(), total = cw * 4 + GAP * 3;
        return width / 2 - total / 2 + (i % 4) * (cw + GAP);
    }

    private int cardY(int i) {
        return cardsY() + (i / 4) * (CH + GAP);
    }

    /** The settings rows: label, options, which is chosen, whether it applies to this bout. */
    private String[][] rowOptions() {
        String[] who = mode() == BoutNet.BRAWL ? new String[] {"RED V BLUE", "FREE FOR ALL", "BOTS FILL IN", "RING OUT"}
            : mode() == BoutNet.KOTH ? new String[] {"OTHERS LINE UP", "BOTS LINE UP"} : new String[] {"A CHALLENGER", "A BOT"};
        return new String[][] {who, {"BEST OF 1", "BEST OF 3", "BEST OF 5"}, {"1 MIN", "2 MIN", "3 MIN", "5 MIN"}, LEVELS};
    }

    private boolean rowOn(int r) {
        int m = mode();
        return switch (r) {
            case 0 -> (!botsOnly || m == BoutNet.BRAWL) && m != BoutNet.GAUNTLET && m != BoutNet.SURVIVAL;
            case 1 -> m != BoutNet.KOTH && m != BoutNet.GAUNTLET && m != BoutNet.SURVIVAL && !(m == BoutNet.BRAWL && bots == 1);
            case 2 -> m != BoutNet.GAUNTLET && m != BoutNet.SURVIVAL;
            default -> bots >= 1 || botsOnly || m == BoutNet.GAUNTLET || m == BoutNet.BRAWL || m == BoutNet.SURVIVAL;
        };
    }

    private boolean chosen(int r, int i) {
        return switch (r) {
            case 0 -> mode() == BoutNet.BRAWL ? i == 2 ? fill : i == 3 ? ringOut : bots == i : bots == i;
            case 1 -> rounds == i;
            case 2 -> minutes == i;
            default -> level == i;
        };
    }

    private void rowSet(int r, int v) {
        switch (r) {
            case 0 -> {
                if (v == 2) fill = !fill;
                else if (v == 3) ringOut = !ringOut;
                else bots = v;
            }
            case 1 -> rounds = v;
            case 2 -> minutes = v;
            default -> level = v;
        }
    }

    private int rowsY() {
        return cardY(4) + CH + 10;
    }

    private static final int ROW_H = 14, ROW_GAP = 4, OPT_W = 74;

    private int optX(int r, int i) {
        int n = rowOptions()[r].length, total = n * OPT_W + (n - 1) * 4;
        return width / 2 - total / 2 + i * (OPT_W + 4);
    }

    private int rowY(int r) {
        return rowsY() + r * (ROW_H + ROW_GAP);
    }

    private int beginY() {
        return rowY(4) + ROW_H + 8;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float d) {
        renderBackground(c, mx, my, d);
        var tr = textRenderer;
        float in = ease(secs() / 0.4f);
        int cw = cardW(), drop = (int) (14 * (1 - in));
        int hy = cardsY() - 24 + drop;
        BoutHud.spaced(c, tr, botsOnly ? "TRAINING" : "THE BOUT", width / 2f, hy, 0.9f, 4, Ui.alpha(GOLD, in));
        c.fill(width / 2 - 30, hy + 11, width / 2 + 30, hy + 12, Ui.alpha(GOLD, 0.6f * in));
        for (int i = 0; i < MODES.length; i++) {
            int x = cardX(i);
            float k = ease((secs() - 0.04f * i) / 0.4f);
            int y0 = cardY(i) + drop;
            boolean over = mx >= x && mx < x + cw && my >= y0 && my < y0 + CH;
            hover[i] += ((over ? 1 : 0) - hover[i]) * 0.25f;
            boolean sel = card == i;
            int yy = y0 - (int) (3 * hover[i]) + (int) (8 * (1 - k));
            BoutHud.para(c, x, yy, cw, CH, 7, Ui.alpha(sel ? 0x1C1414 : 0x0F1012, 0.92f * k));
            if (sel) {
                BoutHud.para(c, x, yy + CH - 3, cw, 3, 0, Ui.alpha(AKA, k));
                BoutHud.para(c, x, yy, cw, 1, 0, Ui.alpha(GOLD, k));
            }
            String[] m = MODES[i];
            float ks = 1.6f;
            Ui.text(c, tr, m[0], x + cw / 2f - tr.getWidth(m[0]) * ks / 2, yy + 7, ks, Ui.alpha(sel ? PAPER : DIM, k));
            BoutHud.spaced(c, tr, m[1], x + cw / 2f, yy + 27, 0.58f, 2, Ui.alpha(sel ? GOLD : PAPER, k));
            Ui.text(c, tr, m[2], x + cw / 2f - tr.getWidth(m[2]) * 0.56f / 2, yy + 39, 0.56f, Ui.alpha(PAPER, 0.85f * k));
            Ui.text(c, tr, m[3], x + cw / 2f - tr.getWidth(m[3]) * 0.56f / 2, yy + 48, 0.56f, Ui.alpha(DIM, k));
        }
        // The settings.
        String[][] opts = rowOptions();
        for (int r = 0; r < opts.length; r++) {
            boolean on = rowOn(r);
            int ry = rowY(r) + drop;
            for (int i = 0; i < opts[r].length; i++) {
                int x = optX(r, i);
                boolean over = on && mx >= x && mx < x + OPT_W && my >= ry && my < ry + ROW_H;
                boolean sel = chosen(r, i);
                float a = on ? in : 0.3f * in;
                c.fill(x, ry, x + OPT_W, ry + ROW_H, Ui.alpha(sel ? 0xE0A64A : 0x0F1012, sel ? 0.95f * a : (0.78f + (over ? 0.15f : 0)) * a));
                BoutHud.spaced(c, tr, opts[r][i], x + OPT_W / 2f, ry + 5, 0.52f, 1, Ui.alpha(sel ? 0x111111 : PAPER, a));
            }
        }
        if (mode() == BoutNet.BRAWL) for (int i = 0; i < 3; i++) slider(c, i, mx, my, in, drop);
        // Begin.
        int bw = 140, bx = width / 2 - bw / 2, by = beginY() + drop;
        boolean overB = mx >= bx && mx < bx + bw && my >= by && my < by + 20;
        float pulse = 0.85f + 0.15f * MathHelper.sin(secs() * 3);
        BoutHud.para(c, bx, by, bw, 20, 6, Ui.alpha(AKA, (overB ? 1 : 0.85f * pulse) * in));
        BoutHud.spaced(c, tr, "BEGIN", width / 2f, by + 6, 0.8f, 4, Ui.alpha(PAPER, in));
        String esc = "ESC  step aside";
        Ui.text(c, tr, esc, width / 2f - tr.getWidth(esc) * 0.55f / 2, by + 27, 0.55f, Ui.alpha(DIM, in));
    }

    // ---- the custom game's sliders: red's places, blue's, health

    private static final int SLIDE_W = 100;
    private static final int[] LEAST = {1, 1, 50}, MOST = {5, 5, 300}, STEP = {1, 1, 25};

    private int slideX(int i) {
        return width / 2 - (SLIDE_W * 3 + 24) / 2 + i * (SLIDE_W + 12);
    }

    private void slider(DrawContext c, int i, int mx, int my, float in, int drop) {
        int x = slideX(i), y = rowY(4) + drop, col = i == 0 ? AKA : i == 1 ? 0xFF2F4FC2 : GOLD;
        String name = (i == 0 ? "RED  " : i == 1 ? "BLUE  " : "HEALTH  ") + slide[i] + (i == 2 ? "%" : "");
        BoutHud.spaced(c, textRenderer, name, x + SLIDE_W / 2f, y, 0.52f, 1, Ui.alpha(PAPER, in));
        float k = (slide[i] - LEAST[i]) / (float) (MOST[i] - LEAST[i]);
        int kx = x + 3 + Math.round((SLIDE_W - 6) * k);
        boolean over = dragging == i || mx >= x && mx < x + SLIDE_W && my >= y && my < y + ROW_H;
        c.fill(x, y + 9, x + SLIDE_W, y + 11, Ui.alpha(0x3A3A3F, in));
        c.fill(x, y + 9, kx, y + 11, Ui.alpha(col, in));
        if (i < 2) for (int n = LEAST[i]; n <= MOST[i]; n++) {
            int nx = x + 3 + Math.round((SLIDE_W - 6) * (n - LEAST[i]) / (float) (MOST[i] - LEAST[i]));
            c.fill(nx, y + 8, nx + 1, y + 12, Ui.alpha(PAPER, 0.35f * in));
        }
        BoutHud.para(c, kx - 4, y + 6, 8, 8, 2, Ui.alpha(over ? PAPER : col, in));
    }

    private void slideTo(double mx) {
        int i = dragging;
        double k = MathHelper.clamp((mx - slideX(i) - 3) / (SLIDE_W - 6), 0, 1);
        int v = LEAST[i] + (int) Math.round(k * (MOST[i] - LEAST[i]) / STEP[i]) * STEP[i];
        if (v != slide[i]) click();
        slide[i] = v;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging < 0) return super.mouseDragged(mx, my, button, dx, dy);
        slideTo(mx);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = -1;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int cw = cardW();
        for (int i = 0; i < MODES.length; i++) {
            int x = cardX(i), y0 = cardY(i);
            if (mx >= x && mx < x + cw && my >= y0 && my < y0 + CH) {
                if (card == i) choose(); // a second click on the chosen card begins
                card = i;
                click();
                return true;
            }
        }
        String[][] opts = rowOptions();
        for (int r = 0; r < opts.length; r++) {
            if (!rowOn(r)) continue;
            int ry = rowY(r);
            for (int i = 0; i < opts[r].length; i++) {
                int x = optX(r, i);
                if (mx >= x && mx < x + OPT_W && my >= ry && my < ry + ROW_H) {
                    rowSet(r, i);
                    click();
                    return true;
                }
            }
        }
        if (mode() == BoutNet.BRAWL) for (int i = 0; i < 3; i++) if (mx >= slideX(i) - 3 && mx < slideX(i) + SLIDE_W + 3 && my >= rowY(4) && my < rowY(4) + ROW_H + 2) {
            dragging = i;
            slideTo(mx);
            return true;
        }
        int bw = 140, bx = width / 2 - bw / 2, by = beginY();
        if (mx >= bx && mx < bx + bw && my >= by && my < by + 20) {
            choose();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private void click() {
        if (client != null && client.player != null) client.player.playSound(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK.value(), 0.4f, 1.3f);
    }

    private void choose() {
        if (sent) return;
        sent = true;
        if (ClientPlayNetworking.canSend(BoutNet.Choose.ID))
            ClientPlayNetworking.send(new BoutNet.Choose(mode(), mode() == BoutNet.BRAWL ? bots * 2 : botsOnly ? 1 : Math.min(1, bots), ROUNDS[rounds], MINUTES[minutes], level,
                slide[0], slide[1], slide[2], fill, ringOut));
        close();
    }

    @Override
    public void close() {
        if (!sent) {
            sent = true;
            if (ClientPlayNetworking.canSend(BoutNet.Choose.ID)) ClientPlayNetworking.send(new BoutNet.Choose(-1, 0, 1, 3, 1, 2, 2, 100, true, true));
        }
        super.close();
    }

    /** The server takes the card back (stepped off, too long): gone without answering. */
    void dropped() {
        sent = true;
        super.close();
    }
}
