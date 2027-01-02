package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.client.Clock;
import net.pglol.kata.client.Fight;
import net.pglol.kata.client.Hud;
import net.pglol.kata.client.Nametags;
import net.pglol.kata.client.Ui;
import net.pglol.katamod.Party;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Your party while you play: a line each in the top left (their colour, their name, how they're doing), that gives way while the same is
 * to be read over their own head in front of you; and a small mark of their colour over each of them, wherever in the world they are.
 * The colours go by who joined first (Party.slot), and everybody sees the same.
 */
public final class PartyView {
    private PartyView() {}

    /** First in, second in, and so on. */
    private static final int[] COLOURS = {0x62B8F2, 0x7FD67A, 0xF2D05C, 0xBB8FF2, 0xF59B50};
    private static final int INK = 0x0E0C0A, PAPER = 0xF4ECE2, DIM = 0xA79F8E, RED = 0xFF4F45;

    /** One of them: as last told, and how each part of it stands on the screen. */
    private static final class Mate {
        Party.Near is;
        Vec3d from, to;
        long told;
        float row, hp = -1, mark;
    }

    /** (in the order they joined) */
    private static final Map<String, Mate> MATES = new java.util.LinkedHashMap<>();
    private static final Matrix4f SEEN = new Matrix4f();
    private static Vec3d eye = Vec3d.ZERO;
    private static long last;
    private static boolean hosting = true;

    public static int colour(int slot) {
        return COLOURS[Math.floorMod(slot, COLOURS.length)];
    }

    /** Someone in it by name (you as well), or the colour given. */
    static int colour(String name, int otherwise) {
        Mate m = MATES.get(name);
        return m != null ? colour(m.is.slot()) : otherwise;
    }

    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Party.Vitals.ID, (v, ctx) -> heard(v));
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> {
            MATES.clear();
            hosting = true;
        });
        net.pglol.kata.api.client.KataClientApi.talks = () -> hosting;
        WorldRenderEvents.LAST.register(ctx -> {
            if (MATES.isEmpty()) return;
            SEEN.set(ctx.projectionMatrix()).mul(ctx.positionMatrix());
            eye = ctx.camera().getPos();
        });
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying()) hud(c, tick.getTickDelta(false)); });
    }

    private static void heard(Party.Vitals v) {
        hosting = v.hosting() || v.all().size() < 2;
        Map<String, Mate> was = new HashMap<>(MATES);
        Map<Integer, Integer> names = new HashMap<>();
        MATES.clear();
        for (Party.Near n : v.all()) {
            Mate m = was.getOrDefault(n.name(), new Mate());
            m.from = m.to == null || m.to.squaredDistanceTo(n.at()) > 400 ? n.at() : m.to;
            m.to = n.at();
            m.is = n;
            m.told = Clock.now();
            MATES.put(n.name(), m);
            if (n.id() >= 0) names.put(n.id(), colour(n.slot()));
        }
        Fight.colours(names);
    }

    private static float ease(float v, float want, float dt, float over) {
        v += (want - v) * (1 - (float) Math.exp(-dt / over));
        return Math.abs(v - want) < 0.004f ? want : v;
    }

    private static void hud(DrawContext c, float part) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = Clock.now();
        float dt = last == 0 ? 0 : MathHelper.clamp((now - last) / 1e9f, 0, 0.1f);
        last = now;
        if (MATES.size() < 2 || mc.world == null || mc.player == null || mc.options.hudHidden) return;
        boolean marks = mc.currentScreen == null && net.pglol.kata.api.client.KataClientApi.mayHud("marks"), rows = net.pglol.kata.api.client.KataClientApi.mayHud("bars");
        float w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight(), y = 10 + Hud.topBar();
        String me = mc.player.getGameProfile().getName();
        for (Mate m : MATES.values()) {
            if (m.is.name().equals(me)) continue;
            PlayerEntity p = m.is.id() >= 0 && mc.world.getEntityById(m.is.id()) instanceof PlayerEntity q ? q : null;
            float hp = p != null ? MathHelper.clamp(p.getHealth() / Math.max(1, p.getMaxHealth()), 0, 1) : m.is.health();
            m.hp = m.hp < 0 ? hp : ease(m.hp, hp, dt, 0.08f);
            // Where their mark goes: over their tag when that's up, else over their head.
            float tag = p == null ? 0 : Nametags.shown(p);
            Vec3d at = p != null ? Nametags.over(p, part).add(0, 0.16, 0) : m.from.lerp(m.to, MathHelper.clamp((now - m.told) / 1e9f / 0.25f, 0, 1)).add(0, 2.3, 0);
            Vec3d to = at.subtract(eye);
            Vector4f v = SEEN.transform(new Vector4f((float) to.x, (float) to.y, (float) to.z, 1));
            float sx = v.x / Math.max(0.05f, v.w), sy = -v.y / Math.max(0.05f, v.w);
            boolean seen = m.is.here() && v.w > 0.05f && Math.abs(sx) < 0.97f && Math.abs(sy) < 0.96f;
            int col = colour(m.is.slot());
            m.mark = ease(m.mark, seen && marks && (p == null || !p.isInvisible() && !p.isSpectator()) ? 1 : 0, dt, 0.12f);
            if (seen && m.mark > 0.02f) diamond(c, (sx + 1) * w / 2, (sy + 1) * h / 2, (float) MathHelper.clamp(5 - to.length() * 0.03, 2.6, 4.6), col, m.mark);

            // The line: not while it's all there over their head, in front of you.
            boolean over = seen && tag > 0.5f && mc.player.canSee(p);
            m.row = ease(m.row, over || !rows ? 0 : 1, dt, over ? 0.14f : 0.3f);
            if (m.row < 0.02f) continue;
            float a = m.row * m.row * (3 - 2 * m.row), x = 11 - (1 - a) * 8;
            boolean down = m.is.health() <= 0;
            diamond(c, x + 5, y + 8, 6.5f, col, a);
            c.getMatrices().push();
            c.getMatrices().translate(x + 16, y, 0);
            c.getMatrices().scale(1.25f, 1.25f, 1);
            Letters.draw(c, m.is.name(), 0, 0, down || !m.is.here() ? DIM : PAPER, a, true);
            Letters.draw(c, m.is.name(), 0, 0, down || !m.is.here() ? DIM : PAPER, a, false);
            c.getMatrices().pop();
            box(c, x + 15, y + 13, 92, 5, Ui.alpha(INK, a * 0.65f));
            if (m.hp > 0) box(c, x + 16, y + 14, 90 * m.hp, 3, Ui.alpha(m.hp < 0.25f ? 0xFFE04A : m.hp < 0.5f ? 0xFF9A3C : RED, a * (m.is.here() ? 1 : 0.5f)));
            y += 24 * a;
        }
    }

    private static void box(DrawContext c, float x, float y, float w, float h, int argb) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(w, h, 1);
        c.fill(0, 0, 1, 1, argb);
        c.getMatrices().pop();
    }

    /** A small square stood on its corner, with a dark edge: to be seen on anything. */
    static void diamond(DrawContext c, float x, float y, float size, int rgb, float a) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(45));
        float s = size * 0.62f;
        box(c, -s - 0.8f, -s - 0.8f, 2 * s + 1.6f, 2 * s + 1.6f, Ui.alpha(INK, a * 0.6f));
        box(c, -s, -s, 2 * s, 2 * s, Ui.alpha(rgb, a));
        c.getMatrices().pop();
    }
}
