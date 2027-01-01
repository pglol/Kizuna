package net.pglol.katamod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.client.KataBrand;
import net.pglol.kata.client.PixelFont;
import net.pglol.kata.client.Ui;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Starting Kata: the bus to school (BusRide) from the game's first loading until you're in the town, signing in and reaching the server on
 * the way, so it never cuts away. Back here after leaving (or failing to reach the server): the name, and Enter the dojo, Options, Quit
 * game. Kata is played on its server only.
 */
public final class KataBoot extends Screen {
    private static boolean introSeen;
    /** When the current reaching-the-server began (for the connecting screens' scene). */
    static long connectAt;

    private final boolean intro;
    private final String problem;
    private long openedAt;
    private boolean connectSent;
    private final float[] hover = new float[4];

    private KataBoot(boolean intro, String problem) {
        super(Text.literal("Kata"));
        this.intro = intro;
        this.problem = problem;
    }

    /** What the title screen becomes: the intro the first time, the menu after. */
    public static Screen title(String problem) {
        // The intro until it has actually played (Minecraft opens its title screen more than once while
        // it starts: each gets the same intro, still waiting to begin).
        if (problem == null && !introSeen) {
            if (pending == null) pending = new KataBoot(true, null);
            return pending;
        }
        return new KataBoot(false, problem);
    }

    private static KataBoot pending;

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // The intro waits until the game is done with its own start-up work (frames coming steadily), so it
    // plays smoothly from its first frame instead of stuttering through the last of the loading.
    private long lastFrame, waitSince;
    private int steady;

    private void warm() {
        if (openedAt != 0) return;
        long now = System.nanoTime();
        if (!intro) { openedAt = now; return; }
        if (client != null && client.getOverlay() != null) {
            steady = 0;
            lastFrame = now;
            return;
        }
        if (waitSince == 0) waitSince = now;
        float dt = lastFrame == 0 ? 1 : (now - lastFrame) / 1e9f;
        lastFrame = now;
        steady = dt < 1 / 25f ? steady + 1 : 0;
        if (steady >= 12 || (now - waitSince) / 1e9f > 1.5f) {
            openedAt = now;
            if (intro) {
                introSeen = true;
                pending = null;
            }
        }
    }

    private float secs() {
        return openedAt == 0 ? 0 : (System.nanoTime() - openedAt) / 1e9f;
    }

    static String address() {
        for (Path p : new Path[] {
            net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("kata").resolve("address.txt"),
            net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("kizuna").resolve("address.txt")}) {
            try {
                if (Files.exists(p)) {
                    String v = Files.readString(p).trim();
                    if (!v.isEmpty()) return v;
                }
            } catch (Exception ignored) {
            }
        }
        return "25.52.234.232:25566";
    }

    private void connect() {
        if (connectSent || client == null || Boolean.getBoolean("kata.stay")) return; // (kata.stay: at the title, for watching replays in the lab)
        connectSent = true;
        connectAt = System.nanoTime();
        String addr = address();
        ConnectScreen.connect(this, client, ServerAddress.parse(addr), new ServerInfo("Kata", addr, ServerInfo.ServerType.OTHER), false, null);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float d) {
        warm();
        float t = secs();
        if (intro && (openedAt == 0 || !connectSent)) {
            // The bus, on from the game's own loading (which has the same one up), and straight on to the server.
            BusRide.reached(.62f);
            if (client == null || client.getOverlay() == null) BusRide.draw(c, 1);
            if (openedAt != 0) connect();
            return;
        }
        float since = openedAt == 0 ? 0 : t;
        titleScene(c, since, MathHelper.clamp(since / 0.5f, 0, 1), null);
        menu(c, mx, my, t);
    }

    /** The buttons: Replays too when Replay Mod is in (its own button lives on the title screen this replaces). */
    private static String[] labels() {
        return net.pglol.kata.client.Replays.present() ? new String[] {"ENTER THE DOJO", "OPTIONS", "REPLAYS", "QUIT GAME"}
            : new String[] {"ENTER THE DOJO", "OPTIONS", "QUIT GAME"};
    }

    private void menu(DrawContext c, int mx, int my, float t) {
        float a = MathHelper.clamp((t - 0.3f) / 0.5f, 0, 1);
        if (a <= 0) return;
        String[] labels = labels();
        int bw = 170, y = (int) (height * 0.66f);
        for (int i = 0; i < labels.length; i++) {
            int bh = i == 0 ? 22 : 16, x = width / 2 - bw / 2;
            boolean over = mx >= x && mx < x + bw && my >= y && my < y + bh;
            hover[i] += ((over ? 1 : 0) - hover[i]) * 0.25f;
            float k = MathHelper.clamp(a * 1.4f - i * 0.15f, 0, 1);
            if (i == 0) BoutHud.para(c, x - 4 * hover[i], y, bw + 8 * hover[i], bh, 8, Ui.alpha(0xC8342B, (0.85f + 0.15f * hover[i]) * k));
            else {
                c.fill(x, y, x + bw, y + bh, Ui.alpha(0x0F1012, (0.75f + 0.2f * hover[i]) * k));
                c.fill(x, y + bh - 1, x + (int) (bw * hover[i]), y + bh, Ui.alpha(0xE0A64A, k));
            }
            float ps = i == 0 ? 1.4f : 1.0f;
            PixelFont.centered(c, labels[i], width / 2f, y + bh / 2f - 3.5f * ps, ps, 1.6f, Ui.alpha(0xF2ECE0, k));
            y += bh + 6;
        }
        if (problem != null && !problem.isEmpty()) {
            TextRenderer tr = textRenderer;
            String p = problem.length() > 90 ? problem.substring(0, 90) + "…" : problem;
            Ui.text(c, tr, p, width / 2f - tr.getWidth(p) * 0.7f / 2, height * 0.66f - 16, 0.7f, Ui.alpha(0xE36B5A, a));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (intro && !connectSent) return true;
        int bw = 170, y = (int) (height * 0.66f);
        String[] labels = labels();
        for (int i = 0; i < labels.length; i++) {
            int bh = i == 0 ? 22 : 16, x = width / 2 - bw / 2;
            if (mx >= x && mx < x + bw && my >= y && my < y + bh) {
                if (client != null && client.player == null) client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK, 1.2f));
                if (i == 0) {
                    connectSent = false;
                    BusRide.again();
                    connect();
                } else if (labels[i].equals("OPTIONS")) client.setScreen(new OptionsScreen(this, client.options));
                else if (labels[i].equals("REPLAYS")) net.pglol.kata.client.Replays.openViewer();
                else client.scheduleStop();
                return true;
            }
            y += bh + 6;
        }
        return true;
    }

    // ---- the scenes ----

    private static float ease(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x < 0.5f ? 4 * x * x * x : 1 - (float) Math.pow(-2 * x + 2, 3) / 2;
    }

    private static int a(int rgb, float k) {
        return Ui.alpha(rgb, MathHelper.clamp(k, 0, 1));
    }

    /**
     * The name, in the interface's colours: ink, a vermilion band, the kanji faint behind, KATA in block
     * letters, gold rules; and under it what's happening (statuses, the last one live), if any.
     */
    static void titleScene(DrawContext c, float t, float alpha, String[] statuses) {
        Ui.batch(c, () -> titleSceneIn(c, t, alpha, statuses));
    }

    private static void titleSceneIn(DrawContext c, float t, float alpha, String[] statuses) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        TextRenderer tr = mc.textRenderer;
        c.fillGradient(0, 0, w, h, a(0x0F1012, alpha), a(0x17130F, alpha));
        float cx = w / 2f, cy = h * 0.4f;
        // The band, brushed in from the left.
        float sweep = ease(t / 0.7f);
        int bandH = Math.max(34, h / 7);
        for (int i = 0; i < 32; i++) {
            float u = i / 32f;
            if (u > sweep) break;
            float k = 1 - Math.abs(i - 15.5f) / 16f;
            c.fill((int) (w * u), (int) (cy - bandH / 2f), (int) (w * (i + 1) / 32f) + 1, (int) (cy + bandH / 2f), a(0xC8342B, alpha * 0.55f * k * k));
        }
        c.fill(0, (int) (cy + bandH / 2f), (int) (w * sweep), (int) (cy + bandH / 2f) + 1, a(0xE0A64A, alpha * 0.35f));
        // The kanji, huge and faint, settling.
        float ks = h / 34f, kk = ease(t / 1.2f);
        String kj = "型";
        Ui.text(c, tr, kj, cx - tr.getWidth(kj) * ks / 2, cy - 4.5f * ks - 6 * (1 - kk), ks, a(0xE0A64A, alpha * 0.07f * kk));
        // The emblem turning slowly behind.
        KataBrand.emblem(c, cx, cy, Math.min(w, h) * 0.5f, 0, a(0xE0A64A, alpha * 0.045f));
        // Embers.
        for (int i = 0; i < 30; i++) {
            float sx = (MathHelper.sin(i * 12.99f) * 0.5f + 0.5f) * w;
            float life = (t * (0.05f + 0.04f * (i % 5) / 5f) + i * 0.137f) % 1f;
            float sy = h - life * h * 1.1f;
            float k = MathHelper.sin(life * MathHelper.PI);
            c.fill((int) (sx + MathHelper.sin(t + i) * 10), (int) sy, (int) (sx + MathHelper.sin(t + i) * 10) + 1 + i % 2, (int) sy + 1 + i % 2, a(i % 4 == 0 ? 0xC8342B : 0xE0A64A, alpha * 0.6f * k));
        }
        // KATA, rising in letter by letter.
        float px = Math.max(3, Math.min(w / 46f, h / 26f));
        String name = "KATA";
        float nw = PixelFont.width(name, px, 2.2f), x = cx - nw / 2, ny = cy - 3.5f * px;
        for (int i = 0; i < name.length(); i++) {
            float k = ease((t - 0.15f - i * 0.09f) / 0.5f);
            String ch = String.valueOf(name.charAt(i));
            float lx = x + i * 7.2f * px;
            PixelFont.draw(c, ch, lx + px * 0.6f, ny + px * 0.6f + 10 * (1 - k), px, 0, a(0x000000, alpha * 0.6f * k));
            PixelFont.draw(c, ch, lx, ny + 10 * (1 - k), px, 0, a(0xF2ECE0, alpha * k));
        }
        float rk = ease((t - 0.5f) / 0.6f);
        float rw = nw * 0.6f * rk;
        c.fill((int) (cx - rw), (int) (ny - 3 * px), (int) (cx + rw), (int) (ny - 3 * px) + 1, a(0xE0A64A, alpha * 0.8f));
        KataBrand.diamond(c, cx, ny - 3 * px + 0.5f, px * 0.8f * rk, a(0xE0A64A, alpha));
        c.fill((int) (cx - rw * 0.5f), (int) (ny + 10 * px), (int) (cx + rw * 0.5f), (int) (ny + 10 * px) + 1, a(0xE0A64A, alpha * 0.4f));
        if (statuses == null || statuses.length == 0) return;
        // What's happening: one line, the newest; a change crossfades (the old one drifting up and out,
        // the new one in), never a list growing.
        String now = statuses[statuses.length - 1];
        long nowN = System.nanoTime();
        if (!now.equals(shownStatus)) {
            oldStatus = shownStatus;
            shownStatus = now;
            statusAt = nowN;
        }
        float ck = ease((nowN - statusAt) / 1e9f / 0.45f);
        float sy = ny + 13 * px;
        if (oldStatus != null && ck < 1) {
            float ow = PixelFont.width(oldStatus, 1, 1.6f);
            PixelFont.draw(c, oldStatus, cx - ow / 2, sy - 6 * ck, 1, 1.6f, a(0x8E887C, alpha * (1 - ck)));
        }
        float sw = PixelFont.width(now, 1, 1.6f);
        PixelFont.draw(c, now, cx - sw / 2, sy + 6 * (1 - ck), 1, 1.6f, a(0xF2ECE0, alpha * ck));
        float pulse = 0.55f + 0.45f * MathHelper.sin(nowN / 1e9f * 4);
        KataBrand.diamond(c, cx - sw / 2 - 8, sy + 3.5f + 6 * (1 - ck), 2.5f, a(0xC8342B, alpha * ck * pulse));
        // A working line under it: a gold shimmer gliding along it.
        float lw = 120, lx = cx - lw / 2, ly = sy + 16;
        float run = (nowN / 1e9f * 0.6f) % 1f;
        c.fill((int) lx, (int) ly, (int) (lx + lw), (int) ly + 1, a(0xF2ECE0, alpha * 0.12f));
        c.fill((int) (lx + lw * Math.max(0, run - 0.3f)), (int) ly, (int) (lx + lw * run), (int) ly + 1, a(0xE0A64A, alpha * 0.9f));
    }

    private static String shownStatus, oldStatus;
    private static long statusAt;

    /** The last frame the joining screen was up (the world fades in from it). */
    static long joiningSeen;

    /** Into the world: the bus stays a moment longer, while the last of the town comes in behind it, and then gives way. */
    public static void fadeIn(DrawContext c) {
        if (joiningSeen == 0) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.currentScreen instanceof net.minecraft.client.gui.screen.DownloadingTerrainScreen) return;
        float s = (System.nanoTime() - joiningSeen) / 1e9f;
        if (s > 2f) {
            joiningSeen = 0;
            return;
        }
        BusRide.reached(1);
        BusRide.draw(c, 1 - ease((s - .7f) / 1.3f));
    }

    /** The connecting and joining screens: the same bus, still going. */
    public static void reaching(DrawContext c, boolean joining) {
        long now = System.nanoTime();
        if (joining) joiningSeen = now;
        float t = connectAt == 0 ? 2 : (now - connectAt) / 1e9f;
        // (nobody can say how long this takes: most of the way at once, and then less and less)
        BusRide.reached(joining ? .82f + .15f * (1 - (float) Math.exp(-t / 5)) : .64f + .16f * (1 - (float) Math.exp(-t / 3)));
        BusRide.draw(c, 1);
        if (!joining && t > 6) {
            String esc = "ESC  CANCEL";
            PixelFont.draw(c, esc, c.getScaledWindowWidth() - PixelFont.width(esc, 1, 1.5f) - 12, c.getScaledWindowHeight() - 14, 1, 1.5f, Ui.alpha(0xF2ECE0, 0.35f));
        }
    }
}
