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
 * the way, so it never cuts away. Back here after leaving (or failing to reach the server): the same bus, with the name over it, and Enter the dojo, Options, Quit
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

    private long backAt = System.nanoTime();

    @Override
    public void onDisplayed() {
        backAt = System.nanoTime();
    }

    /** Out of the world: the bus again, from the moment it's gone. */
    public static Screen leaving() {
        joiningSeen = 0;
        BusRide.another();
        return new Screen(Text.literal("Kata")) {
            @Override
            public void render(DrawContext c, int mx, int my, float d) {
                BusRide.draw(c, 1, false);
            }

            @Override
            public boolean shouldCloseOnEsc() {
                return false;
            }
        };
    }

    /** Called off on the way in, by whoever's waiting. */
    public static void callOff() {
        MinecraftClient mc = MinecraftClient.getInstance();
        joiningSeen = 0;
        if (mc.world != null) mc.world.disconnect();
        mc.disconnect(title(null));
    }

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
        if (openedAt != 0 || !intro) return;
        long now = System.nanoTime();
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
        // (left, or called off: the same bus, and what there is to do)
        BusRide.draw(c, 1, false);
        menu(c, mx, my, (System.nanoTime() - backAt) / 1e9f);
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

    private static float ease(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x < 0.5f ? 4 * x * x * x : 1 - (float) Math.pow(-2 * x + 2, 3) / 2;
    }

    /** The last frame the joining screen was up (the world fades in from it). */
    static long joiningSeen;

    /** Only just in: the bus is still up over it, and nothing of the game's own is on the screen with it. */
    public static boolean coming() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return joiningSeen != 0 && mc.world != null && !net.pglol.kata.client.Clock.replaying() && (System.nanoTime() - joiningSeen) / 1e9f <= 2f;
    }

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
        if (t > 3) {
            String esc = "ESC  CANCEL";
            PixelFont.draw(c, esc, c.getScaledWindowWidth() - PixelFont.width(esc, 1, 1.5f) - 12, c.getScaledWindowHeight() - 14, 1, 1.5f, Ui.alpha(0xF2ECE0, 0.35f));
        }
    }
}
