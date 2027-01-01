package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Kit;
import net.pglol.kata.api.Arms;

/**
 * The four things carried ready to hand (Kit.CARRY): a small cross of them always at the bottom left, and, the wheel key held, a wheel of
 * them that comes up over the middle: push the mouse towards one and let go, and it's out. What it is and what it does is in the middle.
 */
public final class Wheel {
    private Wheel() {}

    private static final String[] NAMES = {"HEALING", "WEAPON", "EXTRA", "TOOL"};
    private static final int VERMILION = 0xFFD9472B, GOLD = 0xFFE0A64A, PAPER = 0xFFF0E9DC, SOFT = 0xFFA79F8E, FAINT = 0xFF655F55, INK = 0xFF100E0D;

    /** The one the draw key brings out. */
    static int chosen = 1;
    private static boolean open;
    private static float shown, mx, my;
    private static int over = -1;
    /** Chosen with the mouse's wheel, not by pushing. */
    private static boolean turned;
    private static final float[] LIT = new float[4], CROSS = new float[4];
    private static long last;

    static boolean open() {
        return open;
    }

    /** The mouse, while it's up: which way it's been pushed. */
    static void steer(double dx, double dy) {
        mx += (float) dx * 0.5f;
        my += (float) dy * 0.5f;
        float far = MathHelper.sqrt(mx * mx + my * my);
        if (far > 46) {
            mx *= 46 / far;
            my *= 46 / far;
            far = 46;
        }
        int was = over;
        // The middle's nothing: pushed out of it to choose, back into it (or never out of it) and what you have stays as it is.
        if (far > 19 || far > 13 && over >= 0 && !turned) {
            over = Math.abs(mx) > Math.abs(my) ? mx > 0 ? 1 : 3 : my > 0 ? 2 : 0;
            turned = false;
        } else if (!turned || far > 6) {
            over = -1;
            turned = false;
        }
        if (over != was && over >= 0) sound(1.5f, 0.25f);
    }

    static boolean scroll(double by) {
        if (!open) return false;
        over = Math.floorMod((over < 0 ? chosen : over) + (by > 0 ? -1 : 1), 4);
        mx = my = 0;
        turned = true;
        sound(1.5f, 0.25f);
        return true;
    }

    private static void sound(float pitch, float loud) {
        MinecraftClient.getInstance().getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(net.minecraft.sound.SoundEvents.BLOCK_BAMBOO_WOOD_BUTTON_CLICK_ON, pitch, loud));
    }

    /** Since when it's been down (ns), whether that's been the wheel's, and whether the list of who's on is up. A tap turns that on and off; held past this, it's the wheel. */
    private static long since;
    private static boolean used;
    private static boolean list;
    private static final float HOLD = 0.13f;

    /** (asked of the keyboard itself: it shares Tab with Minecraft's own list, and a key only ever reaches one of the two) */
    private static boolean down(MinecraftClient mc) {
        InputUtil.Key key = InputUtil.fromTranslationKey(KitClient.wheelKey.getBoundKeyTranslationKey());
        return mc.player != null && KitClient.kata(mc.player) && mc.player.isAlive() && mc.currentScreen == null && (key.getCategory() == InputUtil.Type.KEYSYM ? key.getCode() >= 0 && InputUtil.isKeyPressed(mc.getWindow().getHandle(), key.getCode()) : KitClient.wheelKey.isPressed());
    }

    /** Let go of: what it was on starts coming out this very moment. */
    private static void close(MinecraftClient mc) {
        if (!open) return;
        open = false;
        if (mc.player != null && KitClient.kata(mc.player) && mc.player.isAlive() && mc.currentScreen == null && over >= 0) pick(mc, over);
    }

    static void tick(MinecraftClient mc) {
        keys(mc);
        boolean kata = mc.player != null && KitClient.kata(mc.player) && mc.player.isAlive();
        if (mc.player == null) list = false;
        boolean shared = mc.options.playerListKey.getBoundKeyTranslationKey().equals(KitClient.wheelKey.getBoundKeyTranslationKey());
        if (kata && (shared || list)) mc.options.playerListKey.setPressed(list && !open);
    }

    /** The key, every frame: nothing waits for the next tick. */
    private static void keys(MinecraftClient mc) {
        long now = System.nanoTime();
        if (down(mc)) {
            if (since == 0) {
                since = now;
                used = false;
                mx = my = 0;
            } else if (!used && (now - since) / 1e9f > HOLD) up();
        } else {
            if (since != 0 && !used && mc.player != null && KitClient.kata(mc.player) && mc.player.isAlive() && mc.currentScreen == null) list = !list;
            since = 0;
            close(mc);
        }
    }

    private static void up() {
        open = used = true;
        over = -1;
        turned = false;
        sound(1.1f, 0.3f);
    }

    /** The mouse, the key only just down: pushed already, it's the wheel that's wanted. */
    static boolean early(double dx, double dy) {
        if (since == 0 || used) return false;
        mx += (float) dx * 0.5f;
        my += (float) dy * 0.5f;
        if (mx * mx + my * my < 14 * 14) return false;
        up();
        steer(0, 0);
        return true;
    }

    private static void pick(MinecraftClient mc, int i) {
        chosen = i;
        KitClient.draw(i); // (what's out already goes back)
    }

    private static float ease(float x) {
        return x * x * (3 - 2 * x);
    }

    // ---- drawn ----

    static void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = Clock.now();
        float dt = last == 0 ? 0 : MathHelper.clamp((now - last) / 1e9f, 0, 0.1f);
        last = now;
        keys(mc);
        shown = MathHelper.clamp(shown + (open ? dt / 0.12f : -dt / 0.09f), 0, 1);
        if (mc.player == null || mc.options.hudHidden || !KitClient.kata(mc.player) || mc.currentScreen != null) return;
        if (shown > 0) wheel(c, mc, ease(shown), dt);
    }

    /** The cross, its middle at x, y. */
    static void cross(DrawContext c, MinecraftClient mc, int x, int y, float dt) {
        Worn.Has h = Worn.of(mc.player.getId());
        int out = h == null ? -1 : h.out;
        for (int i = 0; i < 4; i++) {
            int cx = x + (i == 1 ? 17 : i == 3 ? -17 : 0), cy = y + (i == 0 ? -17 : i == 2 ? 17 : 0);
            CROSS[i] += ((out == i ? 1 : 0) - CROSS[i]) * (1 - (float) Math.exp(-dt * 12));
            ItemStack s = KitClient.doll(mc.player, Kit.CARRY[i]);
            float k = CROSS[i], r = 13 + 1.5f * k;
            plate(c, cx, cy, r + 1, Ui.alpha(INK, 0.55f));
            plate(c, cx, cy, r, Ui.alpha(0xFF1C1917, 0.62f));
            rim(c, cx, cy, r, k > 0.02f ? mix(FAINT, VERMILION, k) : i == chosen ? GOLD : FAINT, i == chosen || k > 0.02f ? 0.95f : 0.45f);
            if (s.isEmpty()) {
                glyph(c, i, cx, cy, 1, Ui.alpha(FAINT, 0.8f));
                continue;
            }
            item(c, mc.textRenderer, s, cx, cy, 0.86f + 0.08f * k, 0.6f);
        }
    }

    private static int mix(int a, int b, float k) {
        int o = 0xFF000000;
        for (int sh = 0; sh <= 16; sh += 8) o |= Math.round(MathHelper.lerp(k, a >> sh & 255, b >> sh & 255)) << sh;
        return o;
    }

    static void plate(DrawContext c, float x, float y, float r, int col) {
        Ui.tri(c, x, y - r, x - r, y, x + r, y, col);
        Ui.tri(c, x - r, y, x, y + r, x + r, y, col);
    }

    static void line(DrawContext c, float x0, float y0, float x1, float y1, float w, int col) {
        float dx = x1 - x0, dy = y1 - y0, l = MathHelper.sqrt(dx * dx + dy * dy);
        if (l < 0.01f) return;
        float nx = -dy / l * w / 2, ny = dx / l * w / 2;
        Ui.tri(c, x0 + nx, y0 + ny, x0 - nx, y0 - ny, x1 + nx, y1 + ny, col);
        Ui.tri(c, x1 + nx, y1 + ny, x0 - nx, y0 - ny, x1 - nx, y1 - ny, col);
    }

    static void rim(DrawContext c, float x, float y, float r, int col, float a) {
        int k = Ui.alpha(col, a);
        line(c, x, y - r, x + r, y, 0.9f, k);
        line(c, x + r, y, x, y + r, 0.9f, k);
        line(c, x, y + r, x - r, y, 0.9f, k);
        line(c, x - r, y, x, y - r, 0.9f, k);
    }

    /** What goes there, when nothing does: a cross, a blade, a dot in a ring, a pick. */
    private static void glyph(DrawContext c, int i, float x, float y, float s, int col) {
        switch (i) {
            case 0 -> {
                line(c, x - 4 * s, y, x + 4 * s, y, 2 * s, col);
                line(c, x, y - 4 * s, x, y + 4 * s, 2 * s, col);
            }
            case 1 -> {
                line(c, x - 4 * s, y + 4 * s, x + 4 * s, y - 4 * s, 1.6f * s, col);
                line(c, x - 3.6f * s, y + 0.6f * s, x - 0.6f * s, y + 3.6f * s, 1.2f * s, col);
            }
            case 2 -> {
                for (int k = -1; k <= 1; k++) plate(c, x + 4 * k * s, y, 1.4f * s, col);
            }
            default -> {
                line(c, x - 3.4f * s, y + 4 * s, x + 2 * s, y - 2 * s, 1.4f * s, col);
                line(c, x - 2 * s, y - 4 * s, x + 2.6f * s, y - 3 * s, 1.4f * s, col);
                line(c, x + 2.6f * s, y - 3 * s, x + 4 * s, y + 1.6f * s, 1.4f * s, col);
            }
        }
    }

    private static void item(DrawContext c, TextRenderer tr, ItemStack s, float x, float y, float sc, float text) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().push();
        c.getMatrices().scale(sc, sc, 1);
        c.drawItem(s, -8, -8);
        c.getMatrices().pop();
        c.getMatrices().translate(0, 0, 200);
        if (s.getCount() > 1) {
            String n = String.valueOf(s.getCount());
            Ui.text(c, tr, n, 8 * sc - Ui.width(tr, n, text), 4 * sc, text, PAPER);
        }
        if (s.isDamaged()) {
            float k = 1 - s.getDamage() / (float) s.getMaxDamage();
            int w = Math.round(12 * sc);
            c.fill(-w / 2, Math.round(7 * sc), -w / 2 + w, Math.round(7 * sc) + 1, 0xA0000000);
            c.fill(-w / 2, Math.round(7 * sc), -w / 2 + Math.round(w * k), Math.round(7 * sc) + 1, k < 0.25f ? VERMILION : GOLD);
        }
        c.getMatrices().pop();
    }

    /** A piece of the ring, from one angle to another (degrees, 0 up, clockwise). */
    private static void arc(DrawContext c, float x, float y, float in, float out, float from, float to, int inner, int outer) {
        int n = Math.max(2, Math.round((to - from) / 6)), rings = inner == outer || out - in < 6 ? 1 : 7;
        for (int q = 0; q < rings; q++) {
            float r0 = MathHelper.lerp(q / (float) rings, in, out), r1 = MathHelper.lerp((q + 1) / (float) rings, in, out);
            int col = rings == 1 ? inner : net.minecraft.util.math.ColorHelper.Argb.lerp(q / (rings - 1f), inner, outer);
            for (int i = 0; i < n; i++) {
                double a = Math.toRadians(MathHelper.lerp(i / (float) n, from, to)), b = Math.toRadians(MathHelper.lerp((i + 1) / (float) n, from, to));
                float ax = (float) Math.sin(a), ay = (float) -Math.cos(a), bx = (float) Math.sin(b), by = (float) -Math.cos(b);
                Ui.tri(c, x + ax * r0, y + ay * r0, x + ax * r1, y + ay * r1, x + bx * r1, y + by * r1, col);
                if (r0 > 0) Ui.tri(c, x + ax * r0, y + ay * r0, x + bx * r1, y + by * r1, x + bx * r0, y + by * r0, col);
            }
        }
    }

    private static void wheel(DrawContext c, MinecraftClient mc, float a, float dt) {
        TextRenderer tr = mc.textRenderer;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        Worn.Has has = Worn.of(mc.player.getId());
        int out = has == null ? -1 : has.out, look = over;
        float R = Math.min(104, h * 0.36f), in = R * 0.56f;
        c.getMatrices().push();
        c.getMatrices().translate(0, 0, 300);
        c.fillGradient(0, 0, w, h / 2, Ui.alpha(0xFF0A0908, 0.30f * a), Ui.alpha(0xFF0A0908, 0.52f * a));
        c.fillGradient(0, h / 2, w, h, Ui.alpha(0xFF0A0908, 0.52f * a), Ui.alpha(0xFF0A0908, 0.30f * a));
        c.getMatrices().translate(w / 2f, h / 2f, 0);
        float grow = 0.9f + 0.1f * a;
        c.getMatrices().scale(grow, grow, 1);
        for (int i = 0; i < 4; i++) {
            LIT[i] += ((over == i ? 1 : 0) - LIT[i]) * (1 - (float) Math.exp(-dt * 16));
            float k = LIT[i], mid = i * 90, half = 42.5f, off = 3.5f * k;
            float ox = (float) Math.sin(Math.toRadians(mid)) * off, oy = (float) -Math.cos(Math.toRadians(mid)) * off;
            ItemStack s = KitClient.doll(mc.player, Kit.CARRY[i]);
            arc(c, ox, oy, in, R, mid - half, mid + half, Ui.alpha(INK, 0.86f * a), Ui.alpha(0xFF1D1916, 0.74f * a));
            if (k > 0.01f) arc(c, ox, oy, in, R, mid - half, mid + half, Ui.alpha(VERMILION, 0.12f * k * a), Ui.alpha(VERMILION, 0.5f * k * a));
            // The edge: a brush line, heavier where it's lit, gold under what's out.
            arc(c, ox, oy, R + 1.5f, R + 2.5f + 2 * k, mid - half, mid + half, Ui.alpha(k > 0.3f ? VERMILION : 0xFFF0E9DC, (0.28f + 0.72f * k) * a), Ui.alpha(k > 0.3f ? VERMILION : 0xFFF0E9DC, (0.16f + 0.7f * k) * a));
            if (out == i) arc(c, ox, oy, in - 3.5f, in - 1.5f, mid - half + 6, mid + half - 6, Ui.alpha(GOLD, a), Ui.alpha(GOLD, a));
            float m = (in + R) / 2, x = ox + (float) Math.sin(Math.toRadians(mid)) * m, y = oy - (float) Math.cos(Math.toRadians(mid)) * m;
            if (s.isEmpty()) glyph(c, i, x, y, 2, Ui.alpha(FAINT, 0.9f * a));
            else if (a > 0.25f) item(c, tr, s, x, y, (1.75f + 0.3f * k) * Math.min(1, a * 1.1f), 0.8f);
        }
        // The middle: what it is, and what it's good for.
        arc(c, 0, 0, 0, in - 5, 0, 360, Ui.alpha(INK, 0.62f * a), Ui.alpha(INK, 0.62f * a));
        c.getMatrices().translate(0, 0, 250);
        if (look < 0) { // nothing chosen: only what's in hand now, and letting go changes none of it
            String has1 = out >= 0 ? KitClient.doll(mc.player, Kit.CARRY[out]).getName().getString() : "Empty hands";
            middle(c, tr, has1, 9, Math.min(0.8f, in * 1.5f / Math.max(1, tr.getWidth(has1))), Ui.alpha(SOFT, a));
            if (open) plate(c, mx * (in - 7) / 46, my * (in - 7) / 46, 2.2f, Ui.alpha(SOFT, a));
            c.getMatrices().pop();
            return;
        }
        ItemStack s = KitClient.doll(mc.player, Kit.CARRY[look]);
        middle(c, tr, NAMES[look], -26, 0.5f, Ui.alpha(over >= 0 ? VERMILION : SOFT, a));
        String name = s.isEmpty() ? "Nothing here" : s.getName().getString();
        float room = in * 1.5f, sc = Math.min(1, room / Math.max(1, tr.getWidth(name)));
        middle(c, tr, name, -16 + 4 * (1 - sc), sc, Ui.alpha(s.isEmpty() ? FAINT : PAPER, a));
        c.fill(-13, -3, 13, -2, Ui.alpha(VERMILION, 0.9f * a));
        String[] says = over >= 0 && over == out && !s.isEmpty() ? new String[] {"Let go to put it away"} : says(s, look, mc.player);
        for (int i = 0; i < says.length; i++) middle(c, tr, says[i], 4 + i * 9, Math.min(0.65f, room / Math.max(1, tr.getWidth(says[i]))), Ui.alpha(i == 0 ? PAPER : SOFT, a));
        // Where the mouse has it pushed to.
        if (open) plate(c, mx * (in - 7) / 46, my * (in - 7) / 46, 2.2f, Ui.alpha(VERMILION, a));
        c.getMatrices().pop();
    }

    private static void middle(DrawContext c, TextRenderer tr, String s, float y, float sc, int col) {
        Ui.text(c, tr, s, -Ui.width(tr, s, sc) / 2, y, sc, col);
    }

    private static String[] says(ItemStack s, int slot, net.minecraft.entity.player.PlayerEntity p) {
        if (s.isEmpty()) return new String[] {"Put one here in the menu"};
        Arms.Weapon w = Arms.of(s);
        if (w != null) return new String[] {w.kind(), "Hits " + Math.round((w.damage() - 1) * 100) + "% harder" + (w.reach() >= 0.2f ? "  ·  reaches further" : "")};
        int kind = Kit.useKind(s);
        if (kind == 0) {
            int hurt = Integer.bitCount(Fight.myInjuries());
            return new String[] {"Sets a broken limb, mends a little", hurt == 0 ? "Nothing broken" : hurt == 1 ? "One thing broken" : hurt + " things broken"};
        }
        var food = s.get(DataComponentTypes.FOOD);
        if (food != null) return new String[] {"Heals " + Math.max(1, food.nutrition()) / 2f + " hearts"};
        if (kind == 2) return new String[] {"To drink"};
        if (s.isDamageable()) return new String[] {(s.getMaxDamage() - s.getDamage()) + " of " + s.getMaxDamage() + " uses left"};
        return new String[] {s.getCount() > 1 ? s.getCount() + " of them" : "The one"};
    }
}
