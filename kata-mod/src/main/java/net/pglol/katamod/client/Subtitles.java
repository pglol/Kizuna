package net.pglol.katamod.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.KataCore;
import net.pglol.kata.client.Clock;
import net.pglol.kata.client.Nametags;
import net.pglol.katamod.Spoken;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * What people say. Near you and in view, it's over their head and stays there: their name, the line under it, and their bar (if it's up) under
 * that. Too far off, or out of view, it's low in the middle of the screen. Nothing behind the words but their own shadow; each speaker's are
 * tinted a little with a colour of their own. The words ease in one after another and stay as long as it takes to read without hurrying.
 */
public final class Subtitles {
    private Subtitles() {}

    private static final int PAPER = 0xF6F1E7, INK = 0x0B0C0E;
    /** Soft ones, all light enough to read by: gold, rose, sky, sage, lilac, peach, sea. */
    private static final int[] TINTS = {0xE8B765, 0xE79A9A, 0x93BCE0, 0xA9CC93, 0xC0A6DE, 0xEBAE84, 0x8CCDC2};
    private static final int MOST = 2, WIDE = 250, WIDE_OVER = 165;
    /** Over their head from this near, and until this far (blocks). */
    private static final double NEAR = 13, FAR = 15;
    /** In and out (s), and how long one that had to wait its turn is still worth saying. */
    private static final float IN = 0.4f, OUT = 0.7f, STALE = 5;
    /** The words come this far apart (s), each easing in over this long. */
    private static final float NAME = 0.84f; // (a name's smaller than what's said)
    private static final float APART = 0.07f, WORD = 0.32f;

    private static final class Sub {
        final int id;
        final String who, text;
        long at = Clock.now();
        /** Over their head (1) or at the foot of the screen (0): it fades out of the one and into the other, never flies across. */
        float over = -1;
        boolean wants;
        /** How far up it's been moved out of another's way, drawn towards where it should be. */
        float up;
        float x, y;

        Sub(int id, String who, String text) {
            this.id = id;
            this.who = who;
            this.text = text;
        }
    }

    /** Newest first. */
    private static final List<Sub> SHOWN = new ArrayList<>();
    private static final ArrayDeque<Sub> WAITING = new ArrayDeque<>();
    private static final Matrix4f SEEN = new Matrix4f();
    private static Vec3d eye = Vec3d.ZERO;
    private static long last;

    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Spoken.Line.ID, (m, ctx) -> {
            KataCore.LOG.info("[said] {}: {}", m.who(), m.text());
            WAITING.add(new Sub(m.id(), m.who(), m.text()));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> {
            SHOWN.clear();
            WAITING.clear();
            Nametags.SPEAKING.clear();
        }));
        WorldRenderEvents.LAST.register(ctx -> {
            if (SHOWN.isEmpty() && WAITING.isEmpty()) return;
            SEEN.set(ctx.projectionMatrix()).mul(ctx.positionMatrix());
            eye = ctx.camera().getPos();
        });
    }

    /** All of it there, from coming to going: the words coming, then an unhurried read of them (about 13 letters a second, and a moment to look). */
    static float lasts(String text) {
        int words = text.split(" ").length;
        return MathHelper.clamp(words * APART + 1.3f + text.length() / 13f, 2.6f, 9) + OUT;
    }

    /** How big it is, of the usual text: a little under it, to be read and not looked at. */
    public static float big() {
        return 0.88f;
    }

    private static float secs(long at) {
        return (Clock.now() - at) / 1e9f;
    }

    private static float ease(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    static void hud(DrawContext c, float part) {
        float dt = MathHelper.clamp(secs(last), 0, 0.1f);
        last = Clock.now();
        SHOWN.removeIf(s -> secs(s.at) > lasts(s.text) || secs(s.at) < -1);
        WAITING.removeIf(s -> secs(s.at) > STALE);
        for (Iterator<Sub> i = WAITING.iterator(); i.hasNext() && SHOWN.size() < MOST; ) {
            Sub s = i.next();
            // (one at a time: the last one's words are all there before the next begins)
            if (!SHOWN.isEmpty() && secs(SHOWN.get(0).at) < Math.min(1.2f, IN + SHOWN.get(0).text.split(" ").length * APART)) break;
            i.remove();
            s.at = Clock.now();
            // (somebody's next line takes over from their last)
            for (Sub o : SHOWN) if (o.id == s.id && o.id >= 0 && o.who.equals(s.who)) o.at = Math.min(o.at, s.at - (long) ((lasts(o.text) - OUT) * 1e9));
            SHOWN.add(0, s);
        }
        Nametags.SPEAKING.clear();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (SHOWN.isEmpty() || mc.options.hudHidden || mc.world == null || mc.player == null) return;
        float w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight(), size = big(), moved = 1 - (float) Math.exp(-dt * 9);
        List<float[]> taken = new ArrayList<>(); // (left, top, right, foot of each so far)
        for (int i = 0; i < SHOWN.size(); i++) {
            Sub s = SHOWN.get(i);
            float half = half(s.who, s.text, WIDE_OVER) * size, tall = tall(s.who, s.text, WIDE_OVER) * size;
            s.wants = over(s, mc, part, w, h, half, tall);
            if (s.over < 0) s.over = s.wants ? 1 : 0;
            s.over = MathHelper.clamp(s.over + (s.wants ? dt : -dt) / 0.45f, 0, 1);
            boolean up = s.over > 0.5f;
            if (!up) {
                s.x = w / 2;
                s.y = h - 62;
                half = half(s.who, s.text, WIDE) * size;
                tall = tall(s.who, s.text, WIDE) * size;
            } else if (s.id >= 0) Nametags.SPEAKING.add(s.id);
            // Clear of any newer one.
            float foot = s.y;
            for (int n = 0; n < taken.size(); n++)
                for (float[] o : taken)
                    if (s.x - half < o[2] && s.x + half > o[0] && foot - tall < o[3] && foot > o[1]) foot = o[1] - 5;
            float lift = s.y - foot, t = secs(s.at);
            s.up = t < 0.05f ? lift : s.up + (lift - s.up) * moved;
            taken.add(new float[] {s.x - half, foot - tall, s.x + half, foot});
            float a = ease(t / IN) * (1 - ease((t - lasts(s.text) + OUT) / OUT)) * ease(Math.abs(s.over - 0.5f) * 2);
            draw(c, s.who, s.text, t, a * (i == 0 ? 0.94f : 0.6f), s.x, s.y - s.up, up ? WIDE_OVER : WIDE, size);
        }
    }

    /** Whether it can be over their head now; where, if so (and if it can't, it's left where it last was, to fade from there). */
    private static boolean over(Sub s, MinecraftClient mc, float part, float w, float h, float half, float tall) {
        Entity e = s.id < 0 ? null : mc.world.getEntityById(s.id);
        if (e == null || e.isInvisible()) return false;
        Vec3d at = Nametags.over(e, part);
        if (at.squaredDistanceTo(mc.player.getPos()) > (s.over > 0.5f ? FAR * FAR : NEAR * NEAR)) return false;
        at = at.subtract(eye);
        Vector4f v = SEEN.transform(new Vector4f((float) at.x, (float) at.y, (float) at.z, 1));
        if (v.w <= 0.1f) return false;
        float x = (v.x / v.w + 1) * w / 2, y = (1 - v.y / v.w) * h / 2;
        if (x < 0 || x > w || y < -h * 0.25f || y > h * 0.95f) return false;
        s.x = MathHelper.clamp(x, half + 6, Math.max(half + 6, w - half - 6)); // (whole, however near the edge they are)
        s.y = Math.max(tall + 8, y - 2);
        return true;
    }

    /** The words in rows no wider than that: first word, one past the last, how wide. */
    private static List<float[]> rows(String[] words, int wide) {
        List<float[]> rows = new ArrayList<>();
        float space = Letters.width(" "), w = 0;
        int from = 0;
        for (int i = 0; i < words.length; i++) {
            float ww = Letters.width(words[i]);
            if (i > from && w + space + ww > wide) {
                rows.add(new float[] {from, i, w});
                from = i;
                w = 0;
            }
            w += (i > from ? space : 0) + ww;
        }
        rows.add(new float[] {from, words.length, w});
        return rows;
    }

    private static float half(String who, String text, int wide) {
        float most = Letters.width(who);
        for (float[] r : rows(text.split(" "), wide)) most = Math.max(most, r[2]);
        return most / 2f;
    }

    private static int tall(String who, String text, int wide) {
        return (who.isEmpty() ? 0 : 11) + rows(text.split(" "), wide).size() * 10;
    }

    /** One speaker's own, always the same. */
    private static int tint(String who) {
        return who.isEmpty() ? TINTS[0] : TINTS[Math.floorMod(who.hashCode() * 31 >>> 3, TINTS.length)];
    }

    private static int mix(int a, int b, float k) {
        int r = 0;
        for (int i = 0; i < 24; i += 8) r |= Math.round((a >> i & 255) + ((b >> i & 255) - (a >> i & 255)) * k) << i;
        return r;
    }

    /**
     * One of them, its foot there, t seconds after it began, and how much of it there is. The story's scenes draw theirs with this too,
     * to their own timing.
     */
    public static void draw(DrawContext c, String who, String text, float t, float a, float x, float foot, int wide, float scale) {
        if (a < 0.04f) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        String[] words = text.split(" ");
        float space = Letters.width(" ");
        int tint = tint(who);
        double px = mc.getWindow().getScaleFactor();
        var m = c.getMatrices();
        m.push();
        m.translate(Math.round(x * px) / px, Math.round((foot - tall(who, text, wide) * scale + 4 * (1 - ease(t / IN))) * px) / px, 0);
        m.scale(scale, scale, 1);
        for (int over = 0; over < 2; over++) { // (the shadow of all of it, then all of it)
            boolean shade = over == 0;
            int y = 0;
            if (!who.isEmpty()) {
                m.push();
                m.translate(-Letters.width(who) * NAME / 2, 1.2f, 0);
                m.scale(NAME, NAME, 1);
                Letters.draw(c, who, 0, 0, shade ? INK : tint, a * 0.85f, shade);
                m.pop();
                y = 11;
            }
            for (float[] r : rows(words, wide)) {
                float wx = -r[2] / 2;
                for (int i = (int) r[0]; i < (int) r[1]; i++) {
                    Letters.draw(c, words[i], wx, y, shade ? INK : mix(PAPER, tint, 0.1f), ease((t - 0.12f - i * APART) / WORD) * a, shade);
                    wx += Letters.width(words[i]) + space;
                }
                y += 10;
            }
        }
        m.pop();
    }
}
