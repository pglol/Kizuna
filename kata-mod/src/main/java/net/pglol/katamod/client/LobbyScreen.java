package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.client.Ui;
import net.pglol.katamod.BoutNet;

/**
 * A custom game gathering: red on the left, blue on the right, a place for each of them, and a switch between the two you
 * slide to your side. Whoever set it up starts it; otherwise it starts by itself. Escape puts it away (you're still in it).
 */
public final class LobbyScreen extends Screen {
    private static final int PAPER = 0xFFF2ECE0, DIM = 0xFF8E887C, GOLD = 0xFFE0A64A, AKA = 0xFFC8342B, AO = 0xFF2F4FC2;
    private static final int PW = 130, SW = 90;

    private static boolean away;
    private BoutNet.Lobby now;
    private float knob;
    private boolean dragging;

    private LobbyScreen(BoutNet.Lobby first) {
        super(Text.literal("The sides"));
        now = first;
        knob = first.you();
    }

    static void heard(BoutNet.Lobby l) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!l.open()) {
            away = false;
            if (mc.currentScreen instanceof LobbyScreen) mc.setScreen(null);
        } else if (mc.currentScreen instanceof LobbyScreen s) s.now = l;
        else if (!away && mc.currentScreen == null) mc.setScreen(new LobbyScreen(l));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        away = true;
        super.close();
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float d) {
        c.fillGradient(0, height / 4, width, height, 0x00000000, 0xB8060608);
    }

    private int top() {
        return height / 2 - 40;
    }

    private int switchX() {
        return width / 2 - SW / 2;
    }

    private int switchY() {
        return top() + 34;
    }

    private void side(DrawContext c, int x, String names, int size, int col, String title, boolean yours) {
        int y = top();
        BoutHud.para(c, x, y, PW, 20, 6, Ui.alpha(col, yours ? 1f : 0.7f));
        BoutHud.spaced(c, textRenderer, title, x + PW / 2f, y + 6, 0.9f, 4, PAPER);
        String[] who = names.isEmpty() ? new String[0] : names.split(",");
        for (int i = 0; i < size; i++) {
            int ry = y + 24 + i * 15;
            boolean in = i < who.length;
            c.fill(x, ry, x + PW, ry + 13, in ? 0xE0141518 : 0x80101114);
            c.fill(x, ry, x + 2, ry + 13, Ui.alpha(col, in ? 1 : 0.35f));
            Ui.text(c, textRenderer, in ? who[i] : "open", x + 8, ry + 3, 0.8f, in ? PAPER : Ui.alpha(DIM, 0.8f));
        }
    }

    @Override
    public void render(DrawContext c, int mx, int my, float d) {
        renderBackground(c, mx, my, d);
        BoutHud.spaced(c, textRenderer, "PICK A SIDE", width / 2f, top() - 22, 0.9f, 4, GOLD);
        side(c, width / 2 - SW / 2 - 14 - PW, now.red(), now.redSize(), AKA, "RED", now.you() == 0);
        side(c, width / 2 + SW / 2 + 14, now.blue(), now.blueSize(), AO, "BLUE", now.you() == 1);
        // The switch: it goes where you put it, and back if there was no room.
        int x = switchX(), y = switchY();
        float want = dragging ? (float) MathHelper.clamp((mx - x - 16.0) / (SW - 32), 0, 1) : now.you();
        knob += (want - knob) * 0.3f;
        c.fill(x, y, x + SW / 2, y + 16, Ui.alpha(AKA, 0.35f + 0.4f * (1 - knob)));
        c.fill(x + SW / 2, y, x + SW, y + 16, Ui.alpha(AO, 0.35f + 0.4f * knob));
        BoutHud.para(c, x + 1 + (SW - 34) * knob, y - 2, 32, 20, 5, PAPER);
        BoutHud.spaced(c, textRenderer, "YOU", x + 17 + (SW - 34) * knob, y + 5, 0.6f, 1, 0xFF141518);
        String s = "starts in " + now.secs();
        Ui.text(c, textRenderer, s, width / 2f - textRenderer.getWidth(s) * 0.6f / 2, y + 24, 0.6f, DIM);
        if (now.host()) {
            boolean over = overStart(mx, my);
            BoutHud.para(c, x, startY(), SW, 18, 5, Ui.alpha(AKA, over ? 1 : 0.85f));
            BoutHud.spaced(c, textRenderer, "START", width / 2f, startY() + 5, 0.75f, 3, PAPER);
        }
    }

    private int startY() {
        return switchY() + 38;
    }

    private boolean overStart(double mx, double my) {
        return mx >= switchX() && mx < switchX() + SW && my >= startY() && my < startY() + 18;
    }

    private void send(int side) {
        if (client != null && client.player != null) client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.4f, 1.3f);
        if (ClientPlayNetworking.canSend(BoutNet.Side.ID)) ClientPlayNetworking.send(new BoutNet.Side(side));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (now.host() && overStart(mx, my)) {
            send(2);
            return true;
        }
        if (mx >= switchX() && mx < switchX() + SW && my >= switchY() - 3 && my < switchY() + 19) {
            dragging = true;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragging) {
            dragging = false;
            int side = mx < width / 2.0 ? 0 : 1;
            if (side != now.you()) send(side);
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }
}
