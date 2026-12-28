package net.pglol.kata.client;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Flowing trails behind a striking fist or foot, along the path it took, in the look of its style (see StyleForm):
 * a short hot streak, long strands of wind, or one wide golden cut. Bigger for heavies.
 */
public final class Trails {
    private Trails() {}

    private record Point(Vec3d at, long time, boolean heavy, int style) { }

    private static final Map<Integer, ArrayDeque<Point>> TRAILS = new HashMap<>();
    private static final long LIFE = 420_000_000L; // (the longest: see life)

    /** How long each style's hangs in the air: the brawler's gone at once, the wind's lingers. */
    private static float life(Point p) {
        return switch (p.style) {
            case StyleForm.TAIJUTSU -> 0.17e9f;
            case StyleForm.SENPU -> 0.42e9f;
            case StyleForm.TENKYAKU -> 0.3e9f;
            default -> 0.25e9f;
        };
    }

    /** Where a striking limb is this frame. */
    static void add(int entity, Vec3d at, boolean heavy, int style) {
        ArrayDeque<Point> q = TRAILS.computeIfAbsent(entity, k -> new ArrayDeque<>());
        long now = System.nanoTime();
        if (!q.isEmpty() && q.peekLast().at.squaredDistanceTo(at) < 0.0004) return;
        q.addLast(new Point(at, now, heavy, style));
        while (q.size() > 24) q.removeFirst();
        if (TRAILS.size() > 64) TRAILS.clear();
    }

    static void render(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam) {
        if (TRAILS.isEmpty()) return;
        long now = System.nanoTime();
        Matrix4f m = ms.peek().getPositionMatrix();
        List<Point[]> curves = new ArrayList<>();
        for (var it = TRAILS.values().iterator(); it.hasNext(); ) {
            ArrayDeque<Point> q = it.next();
            while (!q.isEmpty() && now - q.peekFirst().time > LIFE) q.removeFirst();
            if (q.isEmpty()) it.remove();
            else if (q.size() > 1) curves.add(smooth(q.toArray(new Point[0])));
        }
        // Its colour first, laid over what's behind it (light added to a bright sky only turns white), then the hot line of it.
        VertexConsumer body = vcp.getBuffer(RenderLayer.getDebugQuads());
        for (Point[] p : curves) draw(body, m, p, cam, now, false);
        VertexConsumer hot = vcp.getBuffer(RenderLayer.getLightning());
        for (Point[] p : curves) draw(hot, m, p, cam, now, true);
    }

    /** A smooth curve through the points (Catmull-Rom): the arc the limb swept, however the frames fell. */
    private static Point[] smooth(Point[] raw) {
        List<Point> sm = new ArrayList<>();
        for (int i = 0; i < raw.length - 1; i++) {
            Point p0 = raw[Math.max(0, i - 1)], p1 = raw[i], p2 = raw[i + 1], p3 = raw[Math.min(raw.length - 1, i + 2)];
            if (p2.time - p1.time > 90_000_000L || p1.style != p2.style) sm.add(null); // (a new strike: not joined to the last one's)
            for (int k = 0; k < 4; k++) {
                double t = k / 4.0, t2 = t * t, t3 = t2 * t;
                Vec3d at = p0.at.multiply(-0.5 * t3 + t2 - 0.5 * t).add(p1.at.multiply(1.5 * t3 - 2.5 * t2 + 1))
                    .add(p2.at.multiply(-1.5 * t3 + 2 * t2 + 0.5 * t)).add(p3.at.multiply(0.5 * t3 - 0.5 * t2));
                sm.add(new Point(at, p1.time + (long) ((p2.time - p1.time) * t), p2.heavy, p2.style));
            }
        }
        sm.add(raw[raw.length - 1]);
        return sm.toArray(new Point[0]);
    }

    private static void draw(VertexConsumer vc, Matrix4f m, Point[] p, Vec3d cam, long now, boolean hot) {
        // Which way each point's edge goes: across the line there (shared by both pieces that meet at it), and in towards the middle of the arc.
        Vec3d mid = Vec3d.ZERO;
        int n = 0;
        for (Point q : p) if (q != null) {
            mid = mid.add(q.at);
            n++;
        }
        mid = mid.multiply(1.0 / n);
        Vec3d[] side = new Vec3d[p.length];
        Vec3d last = new Vec3d(0, 1, 0);
        for (int i = 0; i < p.length; i++) {
            if (p[i] == null) continue;
            Point a = i > 0 && p[i - 1] != null ? p[i - 1] : p[i], b = i + 1 < p.length && p[i + 1] != null ? p[i + 1] : p[i];
            Vec3d s = b.at.subtract(a.at).crossProduct(p[i].at.subtract(cam));
            if (s.lengthSquared() < 1e-8) s = last;
            s = s.normalize();
            if (s.dotProduct(last) < 0) s = s.multiply(-1);
            side[i] = last = s;
        }
        for (int i = 1; i < p.length; i++) {
            Point a = p[i - 1], b = p[i];
            if (a == null || b == null) continue;
            float ka = Math.max(0, 1 - (now - a.time) / life(a)), kb = Math.max(0, 1 - (now - b.time) / life(b));
            if (ka <= 0 && kb <= 0) continue;
            int[] c = StyleForm.light(b.style, b.heavy);
            float big = b.heavy ? 1.35f : 1;
            switch (b.style) {
                case StyleForm.TAIJUTSU -> { // a thick streak, white hot down the middle
                    if (hot) ribbon(vc, m, cam, a.at, b.at, side[i - 1], side[i], 0.05 * big * ka, 0.05 * big * kb, WHITE, ka * 0.8f, kb * 0.8f);
                    else ribbon(vc, m, cam, a.at, b.at, side[i - 1], side[i], 0.15 * big * ka, 0.15 * big * kb, c, ka * 0.75f, kb * 0.75f);
                }
                case StyleForm.SENPU -> { // wind: three long strands turning slowly round each other, spreading as they fade
                    for (int k = 0; k < 3; k++) {
                        Vec3d oa = strand(a, k, ka, side[i - 1], cam, big), ob = strand(b, k, kb, side[i], cam, big);
                        double wide = hot ? 0.014 : 0.05;
                        ribbon(vc, m, cam, a.at.add(oa), b.at.add(ob), side[i - 1], side[i], wide * big * Math.sqrt(ka), wide * big * Math.sqrt(kb), hot ? WHITE : c, ka * (hot ? 0.5f : 0.7f), kb * (hot ? 0.5f : 0.7f));
                    }
                }
                case StyleForm.TENKYAKU -> { // one clean cut: a bright edge where the foot went, filled in towards the middle of the arc
                    if (hot) ribbon(vc, m, cam, a.at, b.at, side[i - 1], side[i], 0.035 * big * blade(ka), 0.035 * big * blade(kb), WHITE, ka * 0.85f, kb * 0.85f);
                    else {
                        Vec3d ia = a.at.add(mid.subtract(a.at).multiply(0.6 * blade(ka))), ib = b.at.add(mid.subtract(b.at).multiply(0.6 * blade(kb)));
                        ribbon(vc, m, cam, a.at, b.at, side[i - 1], side[i], 0.07 * big * blade(ka), 0.07 * big * blade(kb), c, ka * 0.85f, kb * 0.85f);
                        vertex(vc, m, a.at.subtract(cam), c[0], c[1], c[2], ka * 0.7f);
                        vertex(vc, m, ia.subtract(cam), c[0], c[1], c[2], 0);
                        vertex(vc, m, ib.subtract(cam), c[0], c[1], c[2], 0);
                        vertex(vc, m, b.at.subtract(cam), c[0], c[1], c[2], kb * 0.7f);
                    }
                }
                default -> {
                    if (hot) ribbon(vc, m, cam, a.at, b.at, side[i - 1], side[i], 0.09 * Math.pow(ka, 0.7), 0.09 * Math.pow(kb, 0.7), c, ka * 0.55f, kb * 0.55f);
                }
            }
        }
    }

    private static final int[] WHITE = {255, 250, 238};

    /** Widest a third of the way back from the limb, a point at both ends. */
    private static double blade(float k) {
        return Math.sin(Math.PI * Math.pow(k, 1.6));
    }

    private static Vec3d strand(Point p, int n, float k, Vec3d side, Vec3d cam, float big) {
        double a = (p.time % 1_000_000_000_000L) / 1e9 * 9 + n * Math.PI * 2 / 3, far = (0.07 + 0.16 * (1 - k)) * big;
        Vec3d up = p.at.subtract(cam).normalize();
        return side.multiply(Math.cos(a) * far).add(up.multiply(Math.sin(a) * far));
    }

    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3d cam, Vec3d a, Vec3d b, Vec3d sa, Vec3d sb, double wa, double wb, int[] c, float aa, float ab) {
        vertex(vc, m, a.add(sa.multiply(wa)).subtract(cam), c[0], c[1], c[2], aa);
        vertex(vc, m, a.subtract(sa.multiply(wa)).subtract(cam), c[0], c[1], c[2], aa);
        vertex(vc, m, b.subtract(sb.multiply(wb)).subtract(cam), c[0], c[1], c[2], ab);
        vertex(vc, m, b.add(sb.multiply(wb)).subtract(cam), c[0], c[1], c[2], ab);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Vec3d p, int r, int g, int b, float a) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, (int) (Math.max(0, a) * 255));
    }
}
