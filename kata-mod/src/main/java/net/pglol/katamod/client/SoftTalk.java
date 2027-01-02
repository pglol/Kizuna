package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.api.client.KataClientApi;
import net.pglol.kata.client.Clock;
import net.pglol.katamod.Talk;

/**
 * What you could say back, softly in the bottom right while you go on walking (or whatever it is): 1 to 4 says it, nothing at all says
 * nothing. In somebody's party it's the host who's asked: the same words, and 1 to 4 is what you'd say, which they see beside it. The first time you meet somebody, who they are is over it. Words and nothing else: no box, and it's gone again as quietly.
 */
final class SoftTalk {
    private SoftTalk() {}

    private static final int PAPER = 0xF2ECE0, DIM = 0xB9B2A4, GOLD = 0xE9B45C;
    private static final float IN = 0.45f, OUT = 0.5f, ROW = 13, RIGHT = 18, FOOT = 34;

    private static Talk.Soft now;
    private static long at, over;
    private static int picked = -1;
    private static boolean done;

    /** What the others in the party would say, by name; and to which line. */
    private static final java.util.Map<String, Integer> HINTS = new java.util.LinkedHashMap<>();
    private static int hinted;

    /** Whoever would say this one, their mark and name, going left from x (or right). */
    static void hints(DrawContext c, int seq, int choice, float x, float y, float a, boolean right) {
        if (seq != hinted) return;
        for (var e : HINTS.entrySet()) {
            if (e.getValue() != choice) continue;
            int rgb = PartyView.colour(e.getKey(), DIM);
            float w = Letters.width(e.getKey()) * 0.75f + 9;
            if (!right) x -= w;
            PartyView.diamond(c, x + 3, y + 4, 3.4f, rgb, a);
            write(c, e.getKey(), x + 8, y + 0.8f, 0.75f, rgb, a);
            x += right ? w + 5 : -5;
        }
    }

    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Talk.Hint.ID, (m, ctx) -> {
            if (Clock.replaying()) return;
            if (m.seq() != hinted) HINTS.clear();
            hinted = m.seq();
            HINTS.remove(m.by());
            if (m.choice() >= 0) HINTS.put(m.by(), m.choice());
        });
        ClientPlayNetworking.registerGlobalReceiver(Talk.Soft.ID, (m, ctx) -> {
            if (Clock.replaying()) return;
            if (m.name().isEmpty() && m.answers().isEmpty()) {
                if (now != null && now.seq() == m.seq() && !done) {
                    if (!now.asked().isEmpty()) picked = m.ticks() - 1;
                    end();
                }
                return;
            }
            now = m;
            at = Clock.now();
            picked = -1;
            done = false;
            KataClientApi.numbers = m.answers().isEmpty() ? null : SoftTalk::pick;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> {
            now = null;
            KataClientApi.numbers = null;
        }));
    }

    private static void end() {
        if (done) return;
        done = true;
        over = Clock.now();
        KataClientApi.numbers = null;
    }

    private static void pick(int n) {
        if (now == null || done || n < 1 || n > now.answers().size() || secs(at) < 0.25f) return;
        boolean mine = now.asked().isEmpty();
        if (mine) picked = n - 1;
        if (ClientPlayNetworking.canSend(Talk.Answer.ID)) ClientPlayNetworking.send(new Talk.Answer(now.seq(), n - 1));
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.playSound(net.minecraft.sound.SoundEvents.BLOCK_WOOL_PLACE, 0.35f, 1.5f);
        if (mine) end(); // (what you'd say, you can think better of)
    }

    private static float secs(long since) {
        return (Clock.now() - since) / 1e9f;
    }

    private static float ease(float v) {
        v = MathHelper.clamp(v, 0, 1);
        return v * v * (3 - 2 * v);
    }

    static void hud(DrawContext c) {
        if (now == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        float t = secs(at), all = now.ticks() / 20f;
        if (!done && t > all) end();
        // (the one that's said stays a moment after the rest)
        float gone = done ? secs(over) : 0;
        if (done && gone > OUT + 0.5f) {
            now = null;
            return;
        }
        if (mc.options.hudHidden || mc.currentScreen != null || Clock.replaying()) return;
        int n = now.answers().size();
        float wide = now.name().isEmpty() ? 0 : Math.max(Letters.width(now.name()) * 1.25f, Letters.width(now.about()) * 0.8f);
        for (String s : now.answers()) wide = Math.max(wide, 14 + Letters.width(s) * 0.92f);
        float x = c.getScaledWindowWidth() - RIGHT - wide, y = c.getScaledWindowHeight() - FOOT - n * ROW, leaves = 1 - ease(gone / OUT);
        // A soft dark out of the corner behind it, no edge to it: it's to be read over sand and snow as well.
        float dark = ease(t / IN) * (1 - ease((gone - 0.3f) / OUT)) * 0.1f, top = y - (now.name().isEmpty() ? 4 : 32), sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        for (int i = 0; i < 7; i++) {
            int out = (HINTS.isEmpty() || now.seq() != hinted ? 44 : 84) - i * 6; // (and over whoever's marked beside them)
            glow(c, x - out, top - out, sw, sh, dark);
        }
        if (!now.name().isEmpty()) {
            float a = ease(t / IN) * leaves, head = y - 27 + (1 - ease(t / IN)) * 4;
            write(c, now.name(), x, head, 1.25f, PAPER, a);
            write(c, now.about(), x, head + 12.5f, 0.8f, DIM, a * 0.95f);
        }
        for (int i = 0; i < n; i++) {
            float in = ease((t - 0.25f - i * 0.09f) / IN), a = in * (i == picked ? 1 - ease((gone - 0.45f) / OUT) : 1 - ease(gone / (OUT * 0.6f)));
            float left = x + (1 - in) * 7 + (i == picked ? ease(gone / 0.2f) * -4 : 0), ry = y + i * ROW;
            write(c, String.valueOf(i + 1), left, ry, 0.92f, GOLD, a * 0.95f);
            write(c, now.answers().get(i), left + 14, ry, 0.92f, i == picked ? PAPER : 0xDED7C9, a * 0.92f);
            hints(c, now.seq(), i, left - 7, ry, a, false);
        }
        if (n > 0 && !done && all < 60) {
            // How long there is, as a hair of light running down under them.
            float left = MathHelper.clamp(1 - t / all, 0, 1), a = ease(t / IN) * 0.4f;
            MatrixStack m = c.getMatrices();
            m.push();
            m.translate(x, y + n * ROW + 1, 0);
            m.scale(0.25f, 0.25f, 1);
            c.fill(0, 0, Math.round(wide * 4 * left), 2, Math.round(a * 255) << 24 | GOLD);
            m.pop();
        }
    }

    private static void glow(DrawContext c, float l, float t, float r, float b, float a) {
        // (each fades in from its left, one over another: that's what takes the edge off the top)
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        var buf = c.getVertexConsumers().getBuffer(net.minecraft.client.render.RenderLayer.getGui());
        var m = c.getMatrices().peek().getPositionMatrix();
        int on = Math.round(a * 255) << 24 | 0x0A0B0E, off = 0x0A0B0E;
        float mid = Math.min(r, l + 44), low = Math.min(b, t + 22);
        buf.vertex(m, l, t, 0).color(off).vertex(m, l, low, 0).color(off).vertex(m, mid, low, 0).color(on).vertex(m, mid, t, 0).color(off);
        buf.vertex(m, mid, t, 0).color(off).vertex(m, mid, low, 0).color(on).vertex(m, r, low, 0).color(on).vertex(m, r, t, 0).color(off);
        buf.vertex(m, l, low, 0).color(off).vertex(m, l, b, 0).color(off).vertex(m, mid, b, 0).color(on).vertex(m, mid, low, 0).color(on);
        buf.vertex(m, mid, low, 0).color(on).vertex(m, mid, b, 0).color(on).vertex(m, r, b, 0).color(on).vertex(m, r, low, 0).color(on);
        c.draw();
    }

    private static void write(DrawContext c, String s, float x, float y, float size, int rgb, float a) {
        if (a < 0.02f) return;
        MatrixStack m = c.getMatrices();
        m.push();
        m.translate(x, y, 0);
        m.scale(size, size, 1);
        Letters.draw(c, s, 0, 0, rgb, a, true);
        Letters.draw(c, s, 0, 0, rgb, a, false);
        m.pop();
    }
}
