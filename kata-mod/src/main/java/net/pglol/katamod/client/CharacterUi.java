package net.pglol.katamod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.client.Ui;
import net.pglol.katamod.Characters;
import net.pglol.katamod.wear.Garment;
import net.pglol.katamod.wear.Persona;
import net.pglol.katamod.wear.Slot;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * What the creator, the wardrobe and the clothes shop share: whoever it is, large, lit and alive on the left (drag to turn them, the wheel to come
 * closer), and a panel of ink on the right with a slanted edge. It's laid out on a canvas of its own, W by H, about 736 by 414 whatever the
 * GUI scale, so nothing's ever too big to fit. Everything that can be clicked can be got to with the arrow keys as well.
 */
abstract class CharacterUi extends Screen {
    static final int PAPER = 0xF2ECE0, SOFT = 0xB4AC9C, DIM = 0x7A7368, GOLD = 0xE0A64A, RED = 0xD9472B, INK = 0x0F1013;
    /** Small type, and smaller: as near to three quarters and five eighths as comes out in whole pixels of the screen (see measure). */
    static float TEXT = 0.75f, SMALL = 0.625f;
    /** The order clothes are shown in: from what's seen first. */
    static final Slot[] RAIL = {Slot.TOP, Slot.OUTER, Slot.BOTTOM, Slot.SOCKS, Slot.SHOES, Slot.HEAD, Slot.EYES, Slot.EARS, Slot.NECK, Slot.HANDS, Slot.BAG};

    private static final class Hot {
        String id, scroll;
        int x, y, w, h;
        int[] clip;
        Runnable run;
        /** Left and right with the keys; held and dragged, to this far across and down (0..1). */
        java.util.function.IntConsumer step;
        java.util.function.BiConsumer<Float, Float> drag;

        boolean at(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h && (clip == null || mx >= clip[0] && mx < clip[0] + clip[2] && my >= clip[1] && my < clip[1] + clip[3]);
        }
    }

    private static final class Scroll {
        /** Of a row that slides: which of it was chosen when it was last drawn. */
        int now = -1;
        float at, to;
        int most, x, y, w, h;
        long seen;
    }

    // ---- what's drawn on ----
    protected DrawContext c;
    /** The canvas, how big one of its pixels is in the GUI's, and how many of the screen's. */
    protected int W, H;
    protected float px = 1;
    private float k = 1;
    protected int mx, my;
    protected float dt;
    /** How much of everything is there, as it comes and goes. */
    protected float fade = 1;
    /** Whether what's drawn now can be clicked. */
    protected boolean live = true;

    private final long openedAt = System.nanoTime();
    private long lastFrame, closingAt;
    private List<Hot> hots = new ArrayList<>();
    private final Map<String, Float> eased = new HashMap<>();
    private final Map<String, Scroll> scrolls = new HashMap<>();
    private Scroll scrolling;
    private String scrollId;
    private Hot dragged;
    private String focus;
    private boolean keys;

    protected final CharacterPortraits portraits = new CharacterPortraits();
    private Identifier glow;

    // ---- the one on the left ----
    /** Who's shown. After altering them: changed(). */
    protected Persona shown = new Persona();
    private float turn = 26, turnTo = 26, tilt, tiltTo, near = 1, nearTo = 1, focusY = 1.08f, zoom, aimY = 1.08f, aimZoom = 0.34f;
    private boolean turning;
    protected int panelX, panelW;
    private String backSeal = "", backWas = "";
    private long backAt = System.nanoTime();

    // ---- asked before something's thrown away ----
    private String askTitle, askText, askYes;
    private Runnable askRun;
    private long askAt;

    CharacterUi(String title) {
        super(Text.literal(title));
    }

    /** What's in the panel. */
    abstract void panel();

    /** Escape. */
    abstract void leave();

    /** Enter, with nothing in particular chosen. */
    abstract void enter();

    /** Drawn over the person, on the left. */
    void stage() { }

    /** A key nothing here wanted. */
    boolean key(int key) {
        return false;
    }

    /** They look different now: seen on the big one. */
    void changed() {
        // (how tall they are and what they're called is nothing to their skin: it needn't be drawn again for that)
        Persona p = CharacterPortraits.copy(shown);
        p.name = "";
        p.height = 0.3f;
        WearView.trying = p;
        WearView.touch();
    }

    /** Where the camera looks: how high up (in blocks, on somebody of the middling size), and how much of the screen's height a block fills. */
    void aim(float high, float much) {
        aimY = high;
        aimZoom = much;
    }

    /** Turned to face this way again (degrees; the panel's to the right). */
    void face(float degrees) {
        turnTo = degrees + 360 * Math.round((turnTo - degrees) / 360);
        tiltTo = 0;
        nearTo = 1;
    }

    /** The big faint character behind them. */
    void seal(String s) {
        if (s.equals(backSeal)) return;
        backWas = backSeal;
        backSeal = s;
        backAt = System.nanoTime();
    }

    void ask(String title, String text, String yes, Runnable run) {
        askTitle = title;
        askText = text;
        askYes = yes;
        askRun = run;
        askAt = System.nanoTime();
        focus = "stay";
    }

    // ---- time ----

    static float since(long t) {
        return (System.nanoTime() - t) / 1e9f;
    }

    static float ease(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return 1 - (1 - x) * (1 - x) * (1 - x);
    }

    /** Towards it, quickly then slowly, however many frames there are. */
    private float to(float v, float want, float fast) {
        return v + (want - v) * (1 - (float) Math.exp(-dt * fast));
    }

    /** A value of this name that glides after what it's told. */
    float glide(String name, float want, float fast) {
        float v = to(eased.getOrDefault(name, want), want, fast);
        eased.put(name, v);
        return v;
    }

    private float hover(String id, boolean on) {
        float v = MathHelper.clamp(eased.getOrDefault("h" + id, 0f) + (on ? dt * 9 : -dt * 6), 0, 1);
        eased.put("h" + id, v);
        return v * v * (3 - 2 * v);
    }

    // ---- drawing ----

    int ink(int rgb, float a) {
        return Ui.alpha(rgb, a * fade);
    }

    void box(int x, int y, int w, int h, int rgb, float a) {
        if (a * fade > 0.003f) c.fill(x, y, x + w, y + h, ink(rgb, a));
    }

    void edge(int x, int y, int w, int h, int rgb, float a) {
        box(x, y, w, 1, rgb, a);
        box(x, y + h - 1, w, 1, rgb, a);
        box(x, y + 1, 1, h - 2, rgb, a);
        box(x + w - 1, y + 1, 1, h - 2, rgb, a);
    }

    void text(String s, float x, float y, float size, int rgb, float a) {
        if (a * fade > 0.03f) Ui.text(c, textRenderer, s, x, y, size, ink(rgb, a)); // (Minecraft draws the very faintest text solid)
    }

    float wide(String s, float size) {
        return Ui.width(textRenderer, s, size);
    }

    void middle(String s, float cx, float y, float size, int rgb, float a) {
        text(s, cx - wide(s, size) / 2, y, size, rgb, a);
    }

    void right(String s, float x, float y, float size, int rgb, float a) {
        text(s, x - wide(s, size), y, size, rgb, a);
    }

    /** As much of it as fits. */
    String fit(String s, float w, float size) {
        if (wide(s, size) <= w) return s;
        while (!s.isEmpty() && wide(s + "...", size) > w) s = s.substring(0, s.length() - 1);
        return s.trim() + "...";
    }

    void spaced(String s, float cx, float y, float size, float gap, int rgb, float a) {
        if (a * fade > 0.03f) BoutHud.spaced(c, textRenderer, s, cx, y, size, gap, ink(rgb, a));
    }

    private void image(Identifier id, int x, int y, int w, int h, int rgb, float a) {
        if (a * fade <= 0.003f) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, a * fade);
        c.drawTexture(id, x, y, w, h, 0, 0, 16, 16, 16, 16);
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    /** Soft light. */
    void light(float cx, float cy, float rx, float ry, int rgb, float a) {
        if (glow == null) {
            NativeImage img = new NativeImage(128, 128, true);
            for (int y = 0; y < 128; y++) for (int x = 0; x < 128; x++) {
                float d = (float) Math.hypot(x - 63.5, y - 63.5) / 63.5f, v = Math.max(0, 1 - d);
                img.setColor(x, y, Math.round(255 * v * v * (3 - 2 * v)) << 24 | 0xFFFFFF);
            }
            NativeImageBackedTexture t = new NativeImageBackedTexture(img);
            t.setFilter(true, false);
            glow = Identifier.of("kata", "portrait/glow");
            MinecraftClient.getInstance().getTextureManager().registerTexture(glow, t);
        }
        image(glow, Math.round(cx - rx), Math.round(cy - ry), Math.round(rx * 2), Math.round(ry * 2), rgb, a);
    }

    private void clip(int x, int y, int w, int h) {
        c.enableScissor((int) Math.floor(x * k), (int) Math.floor(y * k), (int) Math.ceil((x + w) * k), (int) Math.ceil((y + h) * k));
    }

    // ---- things that can be clicked ----

    /** Somewhere to click. True with the mouse over it, or chosen with the keys. */
    boolean hot(String id, int x, int y, int w, int h, Runnable run) {
        return add(id, x, y, w, h, run) != null && (chosen(id) || mouseOn(x, y, w, h));
    }

    private Hot add(String id, int x, int y, int w, int h, Runnable run) {
        if (!live) return null;
        Hot o = new Hot();
        o.id = id;
        o.x = x;
        o.y = y;
        o.w = w;
        o.h = h;
        o.run = run;
        if (scrolling != null) {
            o.clip = new int[] {scrolling.x, scrolling.y, scrolling.w, scrolling.h};
            o.scroll = scrollId;
        }
        hots.add(o);
        return o;
    }

    boolean mouseOn(int x, int y, int w, int h) {
        return !keys && !turning && mx >= x && mx < x + w && my >= y && my < y + h
            && (scrolling == null || mx >= scrolling.x && mx < scrolling.x + scrolling.w && my >= scrolling.y && my < scrolling.y + scrolling.h);
    }

    boolean chosen(String id) {
        return keys && id.equals(focus);
    }

    /** A part of the panel that scrolls: gives where its top is now. Then end(). */
    int scroll(String id, int x, int y, int w, int h) {
        Scroll s = scrolls.computeIfAbsent(id, q -> new Scroll());
        if (since(s.seen) > 0.3f) s.at = s.to;
        s.seen = System.nanoTime();
        s.x = x;
        s.y = y;
        s.w = w;
        s.h = h;
        s.to = MathHelper.clamp(s.to, 0, s.most);
        s.at = to(s.at, s.to, 16);
        scrolling = s;
        scrollId = id;
        clip(x, y, w, h);
        return y - Math.round(s.at);
    }

    /** bottom: where what was drawn in it ends. */
    void end(int bottom) {
        Scroll s = scrolling;
        scrolling = null;
        c.disableScissor();
        s.most = Math.max(0, bottom + Math.round(s.at) - s.y - s.h);
        if (s.most <= 0) return;
        // (more that way: it goes off into the dark)
        float up = Math.min(1, s.at / 12), down = Math.min(1, (s.most - s.at) / 12);
        c.fillGradient(s.x, s.y, s.x + s.w, s.y + 10, ink(INK, 0.9f * up), ink(INK, 0));
        c.fillGradient(s.x, s.y + s.h - 14, s.x + s.w, s.y + s.h, ink(INK, 0), ink(INK, 0.95f * down));
        int tall = Math.max(14, s.h * s.h / (s.h + s.most)), at = s.y + Math.round((s.h - tall) * s.at / s.most), x = s.x + s.w + 3;
        box(x, s.y, 2, s.h, PAPER, 0.07f);
        box(x, at, 2, tall, PAPER, 0.4f);
        Hot o = live ? new Hot() : null;
        if (o == null) return;
        o.x = x - 2;
        o.y = s.y;
        o.w = 7;
        o.h = s.h;
        o.drag = (a, b) -> s.to = MathHelper.clamp((b * s.h - tall / 2f) / Math.max(1, s.h - tall), 0, 1) * s.most;
        hots.add(o);
    }

    void top(String scroll) {
        Scroll s = scrolls.get(scroll);
        if (s != null) s.at = s.to = 0;
    }

    /** True if that much of what scrolls is anywhere near being seen. */
    boolean inView(int y, int h) {
        return scrolling == null || y + h > scrolling.y - 20 && y < scrolling.y + scrolling.h + 20;
    }

    /** A line over a group of things: what it is, and which it is now. Gives the y under it. */
    int head(int x, int y, int w, String what, String now) {
        text(what, x, y, SMALL, SOFT, 1);
        if (now != null) right(now, x + w, y, SMALL, GOLD, 1);
        return y + 10;
    }

    static final int PLAIN = 0, MAIN = 1;

    void button(String id, int x, int y, int w, int h, String label, int kind, boolean can, Runnable run) {
        boolean on = can && hot(id, x, y, w, h, run);
        float v = hover(id, on), a = can ? 1 : 0.35f;
        if (kind == MAIN) {
            int col = Ui.alpha(MathHelper.lerp(v, 0.88f, 1) > 0.94f ? 0xE65236 : RED, a * fade * (0.9f + 0.1f * v));
            BoutHud.para(c, x, y, w, h, 5, col);
        } else {
            BoutHud.para(c, x, y, w, h, 5, ink(PAPER, (0.07f + 0.09f * v) * a));
            if (v > 0) BoutHud.para(c, x, y + h - 1, w, 1, 0, ink(RED, v));
        }
        if (chosen(id)) BoutHud.para(c, x - 1, y + h + 1, w, 1, 0, ink(GOLD, 1));
        middle(label, x + w / 2f, y + h / 2f - 4 * TEXT + 0.5f, TEXT, PAPER, a);
    }

    /** One of a few words, side by side: on, or not. Gives how wide it was. */
    int chip(String id, int x, int y, String label, boolean now, Runnable run) {
        int w = Math.round(wide(label, TEXT)) + 12;
        boolean on = hot(id, x, y, w, 14, run);
        float v = hover(id, on), s = glide("c" + id, now ? 1 : 0, 16);
        box(x, y, w, 14, PAPER, 0.06f + 0.06f * v);
        box(x, y, w, 14, RED, 0.92f * s);
        if (chosen(id)) edge(x - 1, y - 1, w + 2, 16, GOLD, 1);
        text(label, x + 6, y + 4, TEXT, now || v > 0.5f ? PAPER : SOFT, 1);
        return w;
    }

    /**
     * What a list's narrowed by: always over it, never scrolled off with it. In rows where there's the height for them; on a low screen
     * one row, slid along under the wheel, with what's chosen kept in sight.
     */
    int filters(String id, int x, int y, int w, List<String> labels, int now, java.util.function.IntConsumer pick) {
        int all = -3;
        for (String l : labels) all += Math.round(wide(l, TEXT)) + 15;
        if (H >= 300 || all <= w) return chips(id, x, y, w, labels, now, pick);
        Scroll s = scrolls.computeIfAbsent(id, q -> new Scroll());
        s.x = x;
        s.y = y - 1;
        s.w = w;
        s.h = 18;
        s.most = all - w;
        int at = 0, mid = 0;
        for (int i = 0; i <= now && i < labels.size(); i++) {
            int cw = Math.round(wide(labels.get(i), TEXT)) + 12;
            mid = at + cw / 2;
            at += cw + 3;
        }
        if (s.now != now) s.to = mid - w / 2f;
        s.now = now;
        s.to = MathHelper.clamp(s.to, 0, s.most);
        s.at = since(s.seen) > 0.3f ? s.to : to(s.at, s.to, 14);
        s.seen = System.nanoTime();
        Scroll was = scrolling;
        String wasId = scrollId;
        scrolling = s;
        scrollId = id;
        clip(s.x, s.y, s.w, s.h);
        at = x - Math.round(s.at);
        for (int i = 0; i < labels.size(); i++) {
            int n = i, cw = Math.round(wide(labels.get(i), TEXT)) + 12;
            if (at + cw > x && at < x + w) chip(id + i, at, y, labels.get(i), i == now, () -> pick.accept(n));
            at += cw + 3;
        }
        // (more that way)
        for (int i = 0; i < 14; i++) {
            float dark = 0.9f * (1 - i / 14f);
            box(x + i, y - 1, 1, 18, INK, dark * Math.min(1, s.at / 12));
            box(x + w - 1 - i, y - 1, 1, 18, INK, dark * Math.min(1, (s.most - s.at) / 12));
        }
        scrolling = was;
        scrollId = wasId;
        c.disableScissor();
        return y + 17;
    }

    /** Words in rows, as many as fit to each. Gives the y under them. */
    int chips(String id, int x, int y, int w, List<String> labels, int now, java.util.function.IntConsumer pick) {
        int at = x;
        for (int i = 0; i < labels.size(); i++) {
            int n = i, cw = Math.round(wide(labels.get(i), TEXT)) + 12;
            if (at > x && at + cw > x + w) {
                at = x;
                y += 17;
            }
            chip(id + i, at, y, labels.get(i), i == now, () -> pick.accept(n));
            at += cw + 3;
        }
        return y + 14;
    }

    /** What's said on the line over the swatches while the mouse is on one of them. */
    private final Map<String, String> named = new HashMap<>();

    /** Colours to pick from, in rows; each one or two colours. Gives the y under them. names: shown with the heading. */
    int swatches(String id, int x, int y, int w, String title, int[][] colours, String[] names, int now, java.util.function.IntConsumer pick) {
        String over = named.remove(id);
        y = head(x, y, w, title, over != null ? over : now >= 0 && now < names.length ? names[now] : null);
        int s = 16, gap = 4, per = Math.max(1, (w + gap) / (s + gap));
        for (int i = 0; i < colours.length; i++) {
            int n = i, sx = x + i % per * (s + gap), sy = y + i / per * (s + gap);
            boolean on = hot(id + i, sx, sy, s, s, () -> pick.accept(n));
            if (on) named.put(id, i < names.length ? names[i] : "");
            float v = hover(id + i, on), sel = glide("s" + id + i, i == now ? 1 : 0, 16);
            int in = Math.round(2 * sel);
            if (sel > 0.02f) edge(sx - 1, sy - 1, s + 2, s + 2, PAPER, sel);
            if (chosen(id + i)) edge(sx - 2, sy - 2, s + 4, s + 4, GOLD, 1);
            box(sx + in, sy + in, s - 2 * in, s - 2 * in, colours[i][0], 1);
            if (colours[i].length > 1) for (int r = 0; r < s - 2 * in; r++) box(sx + s - in - r, sy + in + r, r, 1, colours[i][1], 1); // (cut across the corner)
            edge(sx + in, sy + in, s - 2 * in, s - 2 * in, PAPER, 0.14f + 0.5f * v);
        }
        return y + (colours.length + per - 1) / per * (s + gap) - gap;
    }

    int slider(String id, int x, int y, int w, float at, float step, java.util.function.Consumer<Float> set) {
        boolean on = hot(id, x - 4, y, w + 8, 14, null);
        Hot o = live ? hots.get(hots.size() - 1) : null;
        if (o != null) {
            o.drag = (a, b) -> set.accept(MathHelper.clamp((a * (w + 8) - 4) / w, 0, 1));
            o.step = d -> set.accept(MathHelper.clamp(at + d * step, 0, 1));
        }
        boolean held = dragged != null && id.equals(dragged.id);
        float v = hover(id, on || held);
        int kx = x + Math.round(w * at);
        box(x, y + 6, w, 2, PAPER, 0.16f);
        box(x, y + 6, kx - x, 2, RED, 1);
        for (int i = 0; i <= 4; i++) box(x + Math.round((w - 1) * i / 4f), y + 10, 1, 2, PAPER, 0.25f);
        int r = 4 + Math.round(v);
        box(kx - r, y + 7 - r, 2 * r, 2 * r, v > 0.3f ? 0xFFFFFF : PAPER, 1);
        box(kx - 2, y + 5, 4, 4, RED, 1);
        if (chosen(id)) edge(kx - r - 2, y + 5 - r, 2 * r + 4, 2 * r + 4, GOLD, 1);
        return y + 14;
    }

    /**
     * A card with somebody's picture in it. look says what's in the picture, and who makes them only if it has to be drawn. Under the mouse they
     * turn round. True while it's under the mouse (or chosen with the keys).
     */
    boolean card(String id, int x, int y, int w, int h, String look, Supplier<Persona> who, CharacterPicture.View view, boolean now, String label, String under, int underCol, Runnable run) {
        if (!inView(y, h)) {
            hot(id, x, y, w, h, run); // (there, for the keys to go to)
            return false;
        }
        boolean on = hot(id, x, y, w, h, run);
        float v = hover(id, on), sel = glide("k" + id, now ? 1 : 0, 14);
        c.fillGradient(x, y, x + w, y + h, ink(0x4C515C, 0.8f + 0.2f * v), ink(0x2B2E36, 0.9f));
        if (sel > 0.02f) c.fillGradient(x, y, x + w, y + h, ink(RED, 0), ink(RED, 0.34f * sel));
        int foot = label == null ? 0 : Math.round((under == null ? 8 : 17) * SMALL) + (under == null ? 5 : 7), ph = h - foot;
        boolean turns = view.ordinal() < CharacterPicture.View.EYES.ordinal();
        float spin = 0;
        if (turns) {
            spin = on ? eased.getOrDefault("t" + id, 0f) + dt * 80 : 0;
            eased.put("t" + id, spin);
        }
        if (look != null) {
            float fine = Math.min(px, 220f / Math.max(w, ph));
            Identifier pic = portraits.of(id, look, who, view, -28 + Math.round(spin / 6) * 6, Math.round(w * fine), Math.round(ph * fine));
            if (pic != null) image(pic, x, y, w, ph, 0xFFFFFF, ease(portraits.age(id) / 0.25f));
            else box(x + w / 2 - 1 - Math.round(3 * (0.5f + 0.5f * MathHelper.sin(since(openedAt) * 4))), y + ph / 2, 3 + Math.round(6 * (0.5f + 0.5f * MathHelper.sin(since(openedAt) * 4))), 1, PAPER, 0.25f);
        } else { // (nothing there: a line across)
            int m = Math.min(w, ph) / 5;
            for (int i = -m; i <= m; i++) box(x + w / 2 + i, y + ph / 2 - i, 1, 1, PAPER, 0.35f);
        }
        if (label != null) {
            box(x, y + ph, w, foot, INK, 0.72f);
            middle(fit(label, w - 4, SMALL), x + w / 2f, y + ph + 3, SMALL, now || v > 0.5f ? PAPER : SOFT, 1);
            if (under != null) middle(fit(under, w - 4, SMALL), x + w / 2f, y + ph + 4 + 9 * SMALL, SMALL, underCol, 1);
        }
        if (v > 0.01f || sel > 0.01f) edge(x, y, w, h, sel > 0.5f ? RED : PAPER, Math.max(sel, 0.45f * v));
        if (sel > 0.02f) box(x, y + h - 2, Math.round(w * sel), 2, RED, 1);
        if (chosen(id)) edge(x - 1, y - 1, w + 2, h + 2, GOLD, 1);
        return on;
    }

    /** How something's coloured, for a swatch: its main colour, and the next if it has one. */
    static int[][] colours(Garment g, int[] which) {
        int[][] out = new int[which.length][];
        for (int i = 0; i < which.length; i++) {
            int[] q = g.colour(which[i]);
            out[i] = q.length > 1 ? new int[] {q[0], q[1]} : new int[] {q.length == 0 ? 0x808080 : q[0]};
        }
        return out;
    }

    /** What their head looks like, in short: for knowing when a picture of it's out of date. */
    static String faceOf(Persona p) {
        return p.skin + "," + p.face + "," + p.eyes + "," + p.brows + "," + p.mouth + "," + p.mark + "," + p.hairColour + "," + p.tip + "," + p.dye;
    }

    /** The same one with nothing on. */
    static Persona bare(Persona p) {
        Persona q = CharacterPortraits.copy(p);
        q.wearing.clear();
        return q;
    }

    /** A garment on them, by itself: on a head with its hair, or a body without. */
    boolean garment(String id, int x, int y, int w, int h, Persona on, Garment g, int colour, boolean now, String under, int underCol, Runnable run) {
        boolean head = switch (g.slot()) {
            case EYES, EARS, HEAD -> true;
            default -> false;
        };
        String look = "g" + g.id() + ":" + colour + "," + on.build + "," + on.skin + (head ? on.hair + faceOf(on) : "");
        return card(id, x, y, w, h, look, () -> {
            Persona q = bare(on);
            if (!head) q.hair = "";
            return q.wear(g.id(), colour);
        }, head ? CharacterPicture.View.HEAD : CharacterPicture.View.GARMENT, now, g.name(), under, underCol, run);
    }

    // ---- a frame ----

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float d) {
    }

    private void measure() {
        var win = MinecraftClient.getInstance().getWindow();
        int fw = Math.max(1, win.getFramebufferWidth()), fh = Math.max(1, win.getFramebufferHeight());
        px = Math.max(1, Math.min(fw / 736f, fh / 414f)); // (whole pixels or not: only the words have to come out in whole ones)
        TEXT = Math.max(px < 1.3f ? 1 : 1.5f, Math.round(0.72f * px)) / px;
        SMALL = Math.max(px < 1.3f ? 1 : 1.5f, Math.round(0.6f * px)) / px;
        k = px / (float) win.getScaleFactor();
        W = (int) Math.ceil(width / k);
        H = (int) Math.ceil(height / k);
        panelW = MathHelper.clamp(Math.round(W * 0.53f), Math.min(W - 90, 236), 430);
        panelX = W - panelW;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        dt = lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        if (closingAt != 0 && since(closingAt) > 0.18f) {
            super.close();
            return;
        }
        c = context;
        measure();
        int wasX = mx, wasY = my;
        mx = (int) (mouseX / k);
        my = (int) (mouseY / k);
        if (Math.abs(mx - wasX) + Math.abs(my - wasY) > 1) keys = false;
        hots = new ArrayList<>();
        portraits.frame();
        float in = closingAt != 0 ? 1 - MathHelper.clamp(since(closingAt) / 0.18f, 0, 1) : ease(since(openedAt) / 0.45f);
        fade = closingAt != 0 ? in : Math.min(1, since(openedAt) / 0.2f);
        live = closingAt == 0 && askRun == null;
        MatrixStack ms = c.getMatrices();
        ms.push();
        ms.scale(k, k, 1);
        backdrop();
        ms.pop();
        RenderSystem.disableScissor();
        c.draw();
        RenderSystem.clear(256, MinecraftClient.IS_SYSTEM_MAC); // (the depth: they're nearer than what's behind them and further than what's over them)
        person(0.94f + 0.06f * in, delta);
        RenderSystem.clear(256, MinecraftClient.IS_SYSTEM_MAC);
        ms.push();
        ms.scale(k, k, 1);
        fade = in;
        c.fillGradient(0, H - 40, panelX + 20, H, ink(0x08090B, 0), ink(0x08090B, 0.85f));
        stage();
        ms.push();
        ms.translate((1 - in) * 30, 0, 0);
        // The panel: ink, its left edge at a slant with a line of light down it.
        int lean = 22;
        Ui.tri(c, panelX + lean, 0, panelX, H, W + 40, H, ink(INK, 0.95f));
        Ui.tri(c, panelX + lean, 0, W + 40, H, W + 40, 0, ink(INK, 0.95f));
        BoutHud.para(c, panelX - 1, 0, lean + 2, H, lean, ink(PAPER, 0.2f));
        BoutHud.para(c, panelX + lean * 0.8f - 1, 0, lean * 0.2f + 3, H * 0.2f, lean * 0.2f, ink(RED, 1));
        panel();
        ms.pop();
        if (askRun != null) question();
        ms.pop();
        if (focus != null && keys && hots.stream().noneMatch(h -> focus.equals(h.id))) focus = null;
    }

    private void backdrop() {
        c.fillGradient(0, 0, W, H, ink(0x191B21, 1), ink(0x08090B, 1));
        float cx = panelX / 2f + 6, t = since(openedAt);
        light(cx, H * 0.42f, H * 0.62f, H * 0.66f, 0x8A6A48, 0.44f);
        // The big seal, and the last one going.
        float q = ease(since(backAt) / 0.6f), s = H / 11f;
        if (q < 1 && !backWas.isEmpty()) middle(backWas, cx, H * 0.46f - s * 4 - 10 * q, s, PAPER, 0.075f * (1 - q));
        if (!backSeal.isEmpty()) middle(backSeal, cx, H * 0.46f - s * 4 + 10 * (1 - q), s, PAPER, 0.035f + 0.04f * q);
        // Motes in the light.
        for (int i = 0; i < 18; i++) {
            float h = (i * 0.6180339f) % 1, u = (t * (0.018f + 0.02f * h) + i * 0.37f) % 1, x = cx + (h - 0.5f) * panelX * 0.95f + 7 * MathHelper.sin(t * 0.5f + i * 2.1f);
            box(Math.round(x), Math.round(H * (1 - u)), i % 3 == 0 ? 2 : 1, i % 3 == 0 ? 2 : 1, 0xF2C88A, 0.34f * MathHelper.sin(MathHelper.PI * u));
        }
    }

    private void person(float grown, float delta) {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        float size = glide("size", shown.size(), 10);
        turn = to(turn, turnTo, 11);
        tilt = to(tilt, tiltTo, 11);
        near = to(near, nearTo, 11);
        // Closer, it looks a little higher up as well: at what there is to see.
        float want = aimY * (aimY > 1.3f ? size : 1), up = MathHelper.clamp((near - 1) / 1.4f, 0, 1);
        if (aimZoom < 0.5f) want += (1.35f * size - want) * up;
        focusY = to(focusY, want, 6);
        float room = Math.min(aimZoom, panelX * 1.05f / H); // (a narrow window: no closer than they'll fit)
        zoom = zoom == 0 ? room : to(zoom, room, 6);
        float block = zoom * near * H * grown, cx = panelX / 2f + 6, cy = H * 0.5f, feet = cy + focusY * block;
        MatrixStack ms = c.getMatrices();
        ms.push();
        ms.scale(k, k, 1);
        if (feet < H + 60) {
            light(cx, feet, block * 0.95f, block * 0.2f, 0xC99A66, 0.3f);
            light(cx, feet, block * 0.42f, block * 0.085f, 0x000000, 0.85f);
        }
        ms.pop();
        c.draw();
        if (p == null || fade < 0.5f) return;
        RenderSystem.clear(256, MinecraftClient.IS_SYSTEM_MAC);
        float[] was = {p.bodyYaw, p.prevBodyYaw, p.getYaw(), p.prevYaw, p.getPitch(), p.prevPitch, p.headYaw, p.prevHeadYaw};
        p.bodyYaw = p.prevBodyYaw = 180;
        p.setYaw(180);
        p.prevYaw = 180;
        p.setPitch(0);
        p.prevPitch = 0;
        p.headYaw = p.prevHeadYaw = 180;
        // (their real size is the server's to say: drawn here as it would be)
        float s = block * k * size / p.getScale();
        ms.push();
        ms.translate(cx * k, cy * k, 0);
        ms.scale(s, s, -s);
        ms.multiply(new Quaternionf().rotateZ(MathHelper.PI).rotateX((float) Math.toRadians(tilt)).rotateY((float) Math.toRadians(turn)));
        ms.translate(0, -focusY * p.getScale() / size, 0);
        // (from the front and above, and a little from the other side: enough to see dark clothes by)
        RenderSystem.setShaderLights(new org.joml.Vector3f(0.35f, -0.6f, 1).normalize(), new org.joml.Vector3f(-0.6f, -0.5f, 0.55f).normalize());
        var all = MinecraftClient.getInstance().getEntityRenderDispatcher();
        all.setRenderShadows(false);
        net.pglol.kata.api.client.KataClientApi.mirror = true;
        boolean hidden = p.isInvisible();
        p.setInvisible(false);
        try {
            float td = MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(true);
            all.render(p, 0, 0, 0, 0, td, ms, c.getVertexConsumers(), 0xF000F0);
            c.draw();
        } finally {
            net.pglol.kata.api.client.KataClientApi.mirror = false;
            p.setInvisible(hidden);
            all.setRenderShadows(true);
            ms.pop();
            DiffuseLighting.enableGuiDepthLighting();
            p.bodyYaw = was[0];
            p.prevBodyYaw = was[1];
            p.setYaw(was[2]);
            p.prevYaw = was[3];
            p.setPitch(was[4]);
            p.prevPitch = was[5];
            p.headYaw = was[6];
            p.prevHeadYaw = was[7];
        }
    }

    /** Where on the canvas something this high off the ground (in blocks) is now. */
    float highAt(float blocks) {
        return H * 0.5f + (focusY - blocks) * zoom * near * H;
    }

    private void question() {
        float a = ease(since(askAt) / 0.2f), keep = fade;
        live = true;
        fade = a;
        box(0, 0, W, H, 0x000000, 0.62f);
        int w = Math.min(260, W - 30), h = 84, x = W / 2 - w / 2, y = H / 2 - h / 2 + Math.round(8 * (1 - a));
        box(x, y, w, h, 0x16171B, 1);
        box(x, y, w, 1, PAPER, 0.16f);
        box(x, y, 2, h, RED, 1);
        text(fit(askTitle, w - 28, 1), x + 14, y + 13, 1, PAPER, 1);
        text(fit(askText, w - 28, TEXT), x + 14, y + 29, TEXT, SOFT, 1);
        Runnable run = askRun;
        int bw = (w - 36) / 2;
        button("stay", x + 14, y + h - 32, bw, 20, "Stay", PLAIN, true, () -> askRun = null);
        button("go", x + w - 14 - bw, y + h - 32, bw, 20, askYes, MAIN, true, () -> {
            askRun = null;
            run.run();
        });
        fade = keep;
    }

    // ---- hands ----

    void sound(SoundEvent s, float loud, float pitch) {
        if (client != null && client.player != null) client.player.playSound(s, loud, pitch);
    }

    private void press(Hot h) {
        sound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35f, 1.35f);
        if (h.run != null) h.run.run();
    }

    private Hot under(double x, double y) {
        for (int i = hots.size() - 1; i >= 0; i--) if (hots.get(i).at(x, y)) return hots.get(i);
        return null;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        x /= k;
        y /= k;
        keys = false;
        if (closingAt != 0) return true;
        Hot h = under(x, y);
        if (h != null) {
            if (button != 0) return true;
            focus = h.id;
            if (h.drag != null) {
                dragged = h;
                h.drag.accept((float) ((x - h.x) / h.w), (float) ((y - h.y) / h.h));
            } else press(h);
        } else if (askRun == null && x < panelX + 10) turning = true;
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        x /= k;
        y /= k;
        if (dragged != null) dragged.drag.accept((float) MathHelper.clamp((x - dragged.x) / dragged.w, 0, 1), (float) MathHelper.clamp((y - dragged.y) / dragged.h, 0, 1));
        else if (turning) {
            turnTo += (float) (dx / k) * 0.9f;
            tiltTo = MathHelper.clamp(tiltTo - (float) (dy / k) * 0.35f, -35, 25);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        dragged = null;
        turning = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double across, double down) {
        x /= k;
        y /= k;
        if (askRun != null) return true;
        for (Scroll s : scrolls.values()) if (since(s.seen) < 0.2f && x >= s.x && x < s.x + s.w + 8 && y >= s.y && y < s.y + s.h) {
            s.to = MathHelper.clamp(s.to - (float) down * 40, 0, s.most);
            return true;
        }
        if (x < panelX + 10) closer((float) down);
        return true;
    }

    private void closer(float n) {
        nearTo = MathHelper.clamp(nearTo * (float) Math.pow(1.14, n), 0.75f, 3);
    }

    /** To the next thing that way. */
    private void step(int dx, int dy) {
        Hot from = null, best = null;
        for (Hot h : hots) if (h.id != null && h.id.equals(focus)) from = h;
        boolean first = !keys;
        keys = true;
        if (from != null && first) return; // (the first press only shows where you are)
        float least = 1e9f;
        for (Hot h : hots) {
            if (h.id == null || h == from) continue;
            float score;
            if (from == null) score = h.y * 10 + h.x - (h.scroll != null ? 1e5f : 0);
            else {
                // (edge to edge the way it's going, and how far out of line: a neighbour in the same row or column first)
                float ahead = dx != 0 ? dx > 0 ? h.x - (from.x + from.w) : from.x - (h.x + h.w) : dy > 0 ? h.y - (from.y + from.h) : from.y - (h.y + h.h);
                float aside = dx != 0 ? Math.max(0, Math.max(h.y - (from.y + from.h), from.y - (h.y + h.h)) + 1) : Math.max(0, Math.max(h.x - (from.x + from.w), from.x - (h.x + h.w)) + 1);
                float off = dx != 0 ? Math.abs(h.y + h.h / 2f - from.y - from.h / 2f) : Math.abs(h.x + h.w / 2f - from.x - from.w / 2f);
                if (ahead < -2 || dx != 0 && aside > 0) continue;
                score = ahead * 3 + aside * 2 + off * 0.6f;
            }
            if (score < least) {
                least = score;
                best = h;
            }
        }
        choose(best);
    }

    private void choose(Hot h) {
        if (h == null) return;
        focus = h.id;
        keys = true;
        Scroll s = h.scroll == null ? null : scrolls.get(h.scroll);
        if (s == null) return;
        if (s.now >= 0) s.to += h.x + h.w / 2f - s.x - s.w / 2f - (s.to - s.at); // (a row that slides)
        else if (h.y < s.y + 14) s.to += h.y - s.y - 14 - (s.to - s.at);
        else if (h.y + h.h > s.y + s.h - 14) s.to += h.y + h.h - s.y - s.h + 14 - (s.to - s.at);
        // (where it is now is with the scrolling as it is now)
        s.to = MathHelper.clamp(s.to, 0, s.most);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (closingAt != 0) return true;
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (askRun != null) askRun = null;
            else leave();
            return true;
        }
        if (askRun == null && key(key)) return true;
        Hot on = null;
        for (Hot h : hots) if (h.id != null && h.id.equals(focus)) on = h;
        int dx = key == GLFW.GLFW_KEY_RIGHT ? 1 : key == GLFW.GLFW_KEY_LEFT ? -1 : 0, dy = key == GLFW.GLFW_KEY_DOWN ? 1 : key == GLFW.GLFW_KEY_UP ? -1 : 0;
        if (dx != 0 && keys && on != null && on.step != null) on.step.accept(dx);
        else if (dx != 0 || dy != 0) step(dx, dy);
        else if (key == GLFW.GLFW_KEY_TAB) {
            List<Hot> all = hots.stream().filter(h -> h.id != null).toList();
            if (!all.isEmpty()) choose(all.get(Math.floorMod((on == null ? hasShiftDown() ? 0 : -1 : all.indexOf(on)) + (hasShiftDown() ? -1 : 1), all.size())));
        } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE) {
            if (on != null && (keys || askRun != null)) press(on);
            else if (key != GLFW.GLFW_KEY_SPACE && askRun == null) enter();
        } else if (askRun != null) return true;
        else if (key == GLFW.GLFW_KEY_A) turnTo -= 30;
        else if (key == GLFW.GLFW_KEY_D) turnTo += 30;
        else if (key == GLFW.GLFW_KEY_W) closer(1);
        else if (key == GLFW.GLFW_KEY_S) closer(-1);
        return true;
    }

    /** Away, as it came. */
    @Override
    public void close() {
        if (closingAt == 0) closingAt = System.nanoTime();
    }

    /** Whatever takes the screen away: everything made for it goes. */
    @Override
    public void removed() {
        WearView.trying = null;
        WearView.touch();
        portraits.close();
        if (glow != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(glow);
        glow = null;
    }

    static String json(Persona p) {
        return Characters.json(p);
    }
}
