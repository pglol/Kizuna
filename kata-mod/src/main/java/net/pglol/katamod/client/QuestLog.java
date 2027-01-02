package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.pglol.kata.client.Clock;
import net.pglol.kata.client.MeditationScreen;
import net.pglol.kata.client.Ui;
import net.pglol.katamod.client.story.QuestView;
import net.pglol.katamod.story.Meeting;
import net.pglol.katamod.story.Story;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The log (J): a kid's own notebook, in ink. What there is to do down the left, with a stamp pressed on whatever's finished; on the right
 * the one that's picked, told as a line of ink with a knot for everything that's happened and what they wrote about it, down to what's next.
 * The other page is the people they've met, and how they stand with each. The world goes on behind it.
 */
public final class QuestLog extends Screen {
    private static final int INK = 0x0F1012, PAPER = 0xF2ECE0, SOFT = 0xA79F8E, DIM = 0x8E887C, GOLD = 0xE0A64A, VERMILION = 0xD9472B, GREEN = 0x7FBF6A;

    private static KeyBinding key;
    private static Story.Log log = new Story.Log("", List.of(), List.of());

    public static void register() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata.quests", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.kata_core"));
        ClientPlayNetworking.registerGlobalReceiver(Story.Log.ID, (m, ctx) -> log = m);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) if (mc.currentScreen == null && mc.player != null && !Clock.replaying() && ClientPlayNetworking.canSend(Story.Ask.ID)) mc.setScreen(new QuestLog());
        });
    }

    private record Hot(float x, float y, float w, float h, Runnable run) { }

    private final List<Hot> hots = new ArrayList<>();
    private final Map<String, Float> hover = new HashMap<>();
    private final long opened = System.nanoTime();
    private long closing, turned = opened, last;
    private int page, mx, my, asked;
    private String picked = "";
    private float scroll, scrollTo, most, dt;

    private QuestLog() {
        super(Text.literal("Quests"));
        ClientPlayNetworking.send(new Story.Ask());
        var s = MinecraftClient.getInstance().getSoundManager();
        s.play(net.minecraft.client.sound.PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.9f, 0.6f));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void tick() {
        if (++asked % 20 == 0 && ClientPlayNetworking.canSend(Story.Ask.ID)) ClientPlayNetworking.send(new Story.Ask()); // (the party's host may be getting on with it)
    }

    @Override
    public void close() {
        if (closing == 0) closing = System.nanoTime();
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
    }

    private static float secs(long since) {
        return (System.nanoTime() - since) / 1e9f;
    }

    private static float ease(float t) {
        t = MathHelper.clamp(t, 0, 1);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private boolean over(float x, float y, float w, float h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private float hover(String k, boolean on) {
        float v = hover.getOrDefault(k, 0f);
        v += ((on ? 1 : 0) - v) * Math.min(1, dt * 14);
        hover.put(k, v);
        return v;
    }

    private void caps(DrawContext c, String s, float x, float y, float scale, int col, float a) {
        Ui.text(c, textRenderer, s, x, y, scale, Ui.alpha(col, a));
    }

    private static void soft(DrawContext c, String s, float x, float y, float scale, int col, float a) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(scale, scale, 1);
        Letters.draw(c, s, 0, 0, col, a, false);
        c.getMatrices().pop();
    }

    private static List<String> wrap(String s, float w) {
        List<String> l = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            if (!line.isEmpty() && Letters.width(line + " " + word) > w) {
                l.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        if (!line.isEmpty()) l.add(line.toString());
        return l;
    }

    /** A square seal: a character in it, filled (pressed) or only its edge. */
    private void seal(DrawContext c, String ch, float x, float y, float s, boolean full, float a) {
        int x0 = (int) x, y0 = (int) y, x1 = (int) (x + s), y1 = (int) (y + s);
        if (full) {
            c.fill(x0, y0, x1, y1, Ui.alpha(VERMILION, a));
            c.fill(x0 + 2, y0 + 2, x1 - 2, y1 - 2, Ui.alpha(0xB83A22, a));
            c.fill(x0 + 3, y0 + 3, x1 - 3, y1 - 3, Ui.alpha(VERMILION, a));
        } else Ui.edge(c, x0, y0, x1 - x0, y1 - y0, Ui.alpha(0x8C857A, a * 0.6f));
        float k = s / 13f;
        caps(c, ch, x + s / 2 - textRenderer.getWidth(ch) * k / 2 + k * 0.5f, y + s / 2 - 4 * k, k, full ? PAPER : SOFT, a);
    }

    private int x, y, w, h, split;

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        dt = last == 0 ? 0.016f : Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        mx = mouseX;
        my = mouseY;
        hots.clear();
        float in = ease(secs(opened) / 0.4f), o = closing == 0 ? in : in * (1 - ease(secs(closing) / 0.18f));
        if (closing != 0 && secs(closing) > 0.18f) {
            MinecraftClient.getInstance().setScreen(null);
            return;
        }
        c.fill(0, 0, width, height, Ui.alpha(0x000000, 0.45f * o));
        w = Math.min((int) (width * 0.84f), 620);
        h = Math.min((int) (height * 0.8f), 340);
        x = (width - w) / 2;
        y = (height - h) / 2;
        split = x + (int) (w * 0.36f);
        // Two sheets of ink, one over the other, drawn out from the fold between them.
        int left = (int) ((split - x) * o), right = (int) ((x + w - split) * o);
        MeditationScreen.slanted(c, split - left, y + 4, left + 8, h - 8, 10, Ui.alpha(0x17181B, 0.96f * o));
        MeditationScreen.slanted(c, split, y, right, h, 10, Ui.alpha(INK, 0.97f * o));
        c.fill(split + 10, y, split + right, y + 1, Ui.alpha(PAPER, 0.2f * o));
        float a = ease((secs(opened) - 0.16f) / 0.3f) * (closing == 0 ? 1 : 1 - ease(secs(closing) / 0.12f));
        if (a < 0.02f) return;
        head(c, a);
        if (page == 0) {
            quests(c, a);
        } else people(c, a);
    }

    private void head(DrawContext c, float a) {
        String[] seals = {"話", "人"}, names = {"QUESTS", "PEOPLE"};
        for (int i = 0; i < 2; i++) {
            final int k = i;
            float sx = x + 20 + i * 72, sy = y + 16;
            boolean on = over(sx - 2, sy - 2, 68, 22);
            float hv = hover("page" + i, on);
            seal(c, seals[i], sx, sy - hv, 18, page == i, a);
            caps(c, names[i], sx + 23, sy + 6, 0.75f, page == i ? PAPER : SOFT, a * (page == i ? 1 : 0.55f + 0.45f * hv));
            hots.add(new Hot(sx - 2, sy - 2, 68, 22, () -> {
                if (page == k) return;
                page = k;
                turned = System.nanoTime();
                scroll = scrollTo = 0;
                client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.1f, 0.5f));
            }));
        }
    }

    // ---- what there is to do ----

    private void quests(DrawContext c, float a) {
        List<Story.Entry> now = log.quests().stream().filter(e -> !e.now().isEmpty()).toList(), done = log.quests().stream().filter(e -> e.now().isEmpty()).toList();
        List<Story.Entry> all = new ArrayList<>(now);
        all.addAll(done);
        if (all.isEmpty()) {
            soft(c, "Nothing yet.", x + 22, y + 56, 1, DIM, a);
            return;
        }
        Story.Entry sel = all.stream().filter(e -> e.title().equals(picked)).findFirst().orElse(all.get(0));
        float yy = y + 50;
        int i = 0;
        for (Story.Entry e : all) {
            if (i == 0 || i == now.size()) {
                if (i == now.size() && i > 0) yy += 8;
                caps(c, i < now.size() ? "NOW" : "DONE", x + 20, yy, 0.75f, DIM, a);
                yy += 10;
            }
            boolean fin = e.now().isEmpty(), me = e == sel;
            float cw = split - x - 26, hh = 30, cx = x + 16;
            float hv = hover("q" + e.title(), over(cx, yy, cw, hh)), k = ease((secs(opened) - 0.2f - i * 0.06f) / 0.3f), on = hover("sel" + e.title(), me);
            cx -= 10 * (1 - k);
            float q = a * k;
            MeditationScreen.slanted(c, cx, yy, cw, hh, 5, Ui.alpha(PAPER, (0.03f + 0.05f * Math.max(hv, on)) * q));
            MeditationScreen.slanted(c, cx, yy, 2 + 2 * on, hh, 5, Ui.alpha(e.high() ? VERMILION : GOLD, (0.35f + 0.65f * on) * q));
            caps(c, e.title(), cx + 13 + 2 * hv, yy + 7, 0.9f, fin ? SOFT : PAPER, q);
            soft(c, trim(fin ? "Done." : e.now(), (cw - 34) / 0.8f), cx + 12 + 2 * hv, yy + 18, 0.8f, fin ? DIM : SOFT, q);
            if (fin) stamp(c, cx + cw - 16, yy + hh / 2, 15, q, 1);
            else if (QuestView.tracks(e.title())) Ui.diamond(c, cx + cw - 12, yy + hh / 2, 4, 1, -1, q, 0xFF000000 | GOLD);
            hots.add(new Hot(cx, yy, cw, hh, () -> {
                if (sel == e) return;
                picked = e.title();
                turned = System.nanoTime();
                scroll = scrollTo = 0;
            }));
            yy += hh + 4;
            i++;
        }
        detail(c, sel, a * ease(secs(turned) / 0.25f));
    }

    private static String trim(String s, float w) {
        if (Letters.width(s) <= w) return s;
        while (s.length() > 3 && Letters.width(s + "...") > w) s = s.substring(0, s.length() - 1).stripTrailing();
        return s + "...";
    }

    /** 済, pressed on a bit crooked. */
    private void stamp(DrawContext c, float cx, float cy, float s, float a, float size) {
        c.getMatrices().push();
        c.getMatrices().translate(cx, cy, 0);
        c.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-9));
        c.getMatrices().scale(size, size, 1);
        seal(c, "済", -s / 2, -s / 2, s, true, a * 0.92f);
        c.getMatrices().pop();
    }

    private void detail(DrawContext c, Story.Entry e, float a) {
        float dx = split + 24, dw = x + w - dx - 20, top = y + 18, foot = y + h - 34;
        boolean fin = e.now().isEmpty();
        caps(c, e.title(), dx, top, 1.7f, PAPER, a);
        String whose = log.host().isEmpty() ? "" : log.host() + "'s story";
        if (!whose.isEmpty()) caps(c, whose, x + w - 20 - Ui.width(textRenderer, whose, 0.6f), top + 3, 0.6f, PartyView.colour(log.host(), GOLD), a);
        float yy = top + 20;
        for (String l : wrap(e.about(), dw)) {
            soft(c, l, dx, yy, 1, SOFT, a);
            yy += 11;
        }
        yy += 8;
        // The line of ink, a knot for each thing.
        float from = yy;
        scroll += (scrollTo - scroll) * Math.min(1, dt * 14);
        c.enableScissor((int) dx - 6, (int) from - 4, x + w - 8, (int) foot - 4);
        yy -= scroll;
        float lx = dx + 3, began = yy, lastKnot = yy;
        List<String> notes = e.notes();
        List<float[]> knots = new ArrayList<>();
        for (int i = 0; i < notes.size(); i++) {
            float k = a * ease((secs(turned) - 0.05f - i * 0.03f) / 0.25f);
            knots.add(new float[] {yy + 4, 0});
            for (String l : wrap(notes.get(i), dw - 18)) {
                soft(c, l, dx + 16, yy, 1, DIM, k);
                yy += 11;
            }
            yy += 5;
        }
        if (!fin) {
            yy += 2;
            knots.add(new float[] {yy + 5, 1});
            for (String l : wrap(e.now(), (dw - 18) / 1.25f)) {
                soft(c, l, dx + 16, yy, 1.25f, PAPER, a);
                yy += 14;
            }
        }
        for (float[] k : knots) lastKnot = k[0];
        if (!knots.isEmpty()) c.fill((int) lx, (int) began + 4, (int) lx + 1, (int) lastKnot, Ui.alpha(PAPER, 0.22f * a));
        for (float[] k : knots) {
            if (k[1] > 0) {
                float beat = 0.5f + 0.5f * MathHelper.sin(secs(opened) * 3);
                Ui.diamond(c, lx + 0.5f, k[0], 5 + beat, 1, -1, a * (0.25f + 0.2f * beat), 0xFF000000 | VERMILION);
                Ui.diamond(c, lx + 0.5f, k[0], 3.5f, 1, -1, a, 0xFF000000 | VERMILION);
            } else Ui.diamond(c, lx + 0.5f, k[0], 2.5f, 1, -1, a * 0.9f, 0xFF000000 | GOLD);
        }
        c.disableScissor();
        most = Math.max(0, yy + scroll - (foot - 8));
        scrollTo = MathHelper.clamp(scrollTo, 0, most);
        // What's in it for you, and whether it's kept in sight.
        c.fill((int) dx, (int) foot, x + w - 16, (int) foot + 1, Ui.alpha(PAPER, 0.12f * a));
        caps(c, fin ? "GOT" : "REWARD", dx, foot + 10, 0.75f, DIM, a);
        soft(c, e.prize().isEmpty() ? "Nothing but the memory." : e.prize(), dx + (fin ? 24 : 42), foot + 9, 1, GOLD, a);
        if (fin) {
            float t = MathHelper.clamp((secs(turned) - 0.12f) / 0.16f, 0, 1);
            if (t > 0) stamp(c, x + w - 44, y + h - 52, 34, a * t, 1 + 0.7f * (1 - t) * (1 - t));
            return;
        }
        boolean tr = QuestView.tracks(e.title());
        String l = tr ? "TRACKING" : "TRACK";
        float bw = Ui.width(textRenderer, l, 0.65f) + 24, bx = x + w - 18 - bw, by = foot + 6, hv = hover("track", over(bx, by, bw, 15));
        MeditationScreen.slanted(c, bx, by, bw, 15, 4, Ui.alpha(tr ? GOLD : PAPER, (tr ? 0.16f : 0.07f) * a + 0.12f * hv * a));
        Ui.diamond(c, bx + 10, by + 7.5f, 3, tr ? 1 : 0, -1, a, 0xFF000000 | GOLD);
        caps(c, l, bx + 17, by + 5, 0.65f, tr ? GOLD : PAPER, a);
        hots.add(new Hot(bx, by, bw, 15, () -> QuestView.track(e.title())));
    }

    // ---- who there is ----

    private void people(DrawContext c, float a) {
        a *= ease(secs(turned) / 0.25f);
        soft(c, log.people().isEmpty() ? "Nobody yet. Fine by me." : log.people().size() == 1 ? "One person. That's a start." : log.people().size() + " people I know. Somehow.", x + 22, y + 52, 1, SOFT, a);
        float gx = split + 20, gw = (x + w - gx - 18) / 2, yy = y + 20;
        int i = 0;
        c.enableScissor(split, y + 8, x + w - 6, y + h - 10);
        scroll += (scrollTo - scroll) * Math.min(1, dt * 14);
        for (Meeting.Known k : log.people()) {
            float px = gx + (i % 2) * gw, py = yy + (i / 2) * 46 - scroll, q = a * ease((secs(turned) - 0.03f * i) / 0.25f), hv = hover("p" + k.name(), over(px, py, gw - 8, 40));
            int col = k.with() < 0 ? VERMILION : k.with() < 2 ? SOFT : k.with() < 4 ? GOLD : GREEN;
            MeditationScreen.slanted(c, px, py, gw - 8, 40, 5, Ui.alpha(PAPER, (0.04f + 0.03f * hv) * q));
            MeditationScreen.slanted(c, px, py, 3, 40, 5, Ui.alpha(col, 0.9f * q));
            caps(c, k.name(), px + 13, py + 6, 0.9f, PAPER, q);
            soft(c, trim(k.about(), (gw - 26) / 0.8f), px + 12, py + 17, 0.8f, SOFT, q);
            soft(c, k.with() < 0 ? "Can't stand me." : k.with() < 2 ? "Still deciding." : k.with() < 4 ? "We're cool." : k.with() < 6 ? "Got my back." : "Ride or die.", px + 11, py + 28, 0.8f, col, q);
            i++;
        }
        c.disableScissor();
        most = Math.max(0, (i + 1) / 2 * 46 - (h - 32));
        scrollTo = MathHelper.clamp(scrollTo, 0, most);
    }

    // ---- the keys ----

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && closing == 0) for (Hot q : hots) if (mx >= q.x && mx < q.x + q.w && my >= q.y && my < q.y + q.h) {
            client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(SoundEvents.BLOCK_WOODEN_BUTTON_CLICK_ON, 1.6f, 0.25f));
            q.run.run();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scrollTo = MathHelper.clamp(scrollTo - (float) v * 22, 0, most);
        return true;
    }

    @Override
    public boolean keyPressed(int code, int scan, int mods) {
        if (key.matchesKey(code, scan)) {
            close();
            return true;
        }
        return super.keyPressed(code, scan, mods);
    }
}
