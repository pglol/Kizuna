package net.pglol.kata.client;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Flowing trails behind a striking fist or foot, along the path it took, in the look picked for it (see Look):
 * a smear, long strands of wind, or one wide golden cut. Bigger for heavies. All of them drawn the way the hit marks
 * and the outline are: flat colour, a white hot line in it, ink round it, and gone by thinning out, never by fading.
 */
public final class Trails {
    private Trails() {}

    private record Point(Vec3d at, long time, boolean heavy, int look) { }

    private static final Map<Integer, ArrayDeque<Point>> TRAILS = new HashMap<>();
    private static final long LIFE = 420_000_000L; // (the longest: see life)

    /** How long each look's hangs in the air: the brawler's gone at once, the wind's lingers. */
    private static float life(Point p) {
        return switch (p.look) {
            case Look.BRAWLER -> 0.17e9f;
            case Look.WHIRLWIND -> 0.42e9f;
            case Look.HEAVENLY -> 0.3e9f;
            default -> 0.19e9f;
        };
    }

    /** Where a striking limb is this frame. */
    static void add(int entity, Vec3d at, boolean heavy, int look) {
        ArrayDeque<Point> q = TRAILS.computeIfAbsent(entity, k -> new ArrayDeque<>());
        long now = System.nanoTime();
        if (!q.isEmpty() && q.peekLast().at.squaredDistanceTo(at) < 0.0004) return;
        q.addLast(new Point(at, now, heavy, look));
        while (q.size() > 24) q.removeFirst();
        if (TRAILS.size() > 64) TRAILS.clear();
    }

    static void render(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam) {
        if (TRAILS.isEmpty()) return;
        long now = System.nanoTime();
        Matrix4f m = ms.peek().getPositionMatrix();
        List<Point[]> curves = new ArrayList<>();
        List<Integer> whose = new ArrayList<>();
        for (var it = TRAILS.entrySet().iterator(); it.hasNext(); ) {
            var one = it.next();
            ArrayDeque<Point> q = one.getValue();
            while (!q.isEmpty() && now - q.peekFirst().time > LIFE) q.removeFirst();
            if (q.isEmpty()) it.remove();
            else if (q.size() > 1) {
                curves.add(smooth(q.toArray(new Point[0])));
                whose.add(one.getKey());
            }
        }
        // Its colour first, laid over what's behind it (light added to a bright sky only turns white), then the hot line of it.
        VertexConsumer body = vcp.getBuffer(RenderLayer.getDebugQuads());
        for (int i = 0; i < curves.size(); i++) draw(body, m, curves.get(i), whose.get(i), cam, now, false);
        for (int i = 0; i < curves.size(); i++) draw(body, m, curves.get(i), whose.get(i), cam, now, true);
    }

    /** A smooth curve through the points (Catmull-Rom): the arc the limb swept, however the frames fell. */
    private static Point[] smooth(Point[] raw) {
        List<Point> sm = new ArrayList<>();
        for (int i = 0; i < raw.length - 1; i++) {
            Point p0 = raw[Math.max(0, i - 1)], p1 = raw[i], p2 = raw[i + 1], p3 = raw[Math.min(raw.length - 1, i + 2)];
            if (p2.time - p1.time > 90_000_000L || p1.look != p2.look) sm.add(null); // (a new strike: not joined to the last one's)
            for (int k = 0; k < 4; k++) {
                double t = k / 4.0, t2 = t * t, t3 = t2 * t;
                Vec3d at = p0.at.multiply(-0.5 * t3 + t2 - 0.5 * t).add(p1.at.multiply(1.5 * t3 - 2.5 * t2 + 1))
                    .add(p2.at.multiply(-1.5 * t3 + 2 * t2 + 0.5 * t)).add(p3.at.multiply(0.5 * t3 - 0.5 * t2));
                sm.add(new Point(at, p1.time + (long) ((p2.time - p1.time) * t), p2.heavy, p2.look));
            }
        }
        sm.add(raw[raw.length - 1]);
        return sm.toArray(new Point[0]);
    }

    private static void draw(VertexConsumer vc, Matrix4f m, Point[] p, int entity, Vec3d cam, long now, boolean hot) {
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
            int[] c = Spirit.it.tint(entity, StyleForm.light(b.look, b.heavy));
            float big = b.heavy ? 1.35f : 1;
            switch (b.look) {
                case Look.WHIRLWIND -> { // wind: three long strands turning slowly round each other, spreading as they fade
                    for (int k = 0; k < 3; k++) {
                        Vec3d oa = strand(a, k, ka, side[i - 1], cam, big), ob = strand(b, k, kb, side[i], cam, big);
                        double wa = 0.05 * big * blade(ka), wb = 0.05 * big * blade(kb);
                        if (hot) ribbon(vc, m, cam, a.at.add(oa), b.at.add(ob), side[i - 1], side[i], wa * 0.35, wb * 0.35, WHITE, 0.9f, 0.9f, 0.998);
                        else {
                            ribbon(vc, m, cam, a.at.add(oa), b.at.add(ob), side[i - 1], side[i], wa + 0.014 * Math.min(1, ka * 4), wb + 0.014 * Math.min(1, kb * 4), INK, 0.85f, 0.85f, 1.004);
                            ribbon(vc, m, cam, a.at.add(oa), b.at.add(ob), side[i - 1], side[i], wa, wb, c, 0.95f, 0.95f, 1);
                        }
                    }
                }
                case Look.HEAVENLY -> { // one clean cut: a bright edge where the foot went, a hard crescent filled in towards the middle of the arc
                    if (hot) ribbon(vc, m, cam, a.at, b.at, side[i - 1], side[i], 0.035 * big * blade(ka), 0.035 * big * blade(kb), WHITE, 0.95f, 0.95f, 0.998);
                    else {
                        Vec3d ia = mid.subtract(a.at).multiply(0.5 * blade(ka)), ib = mid.subtract(b.at).multiply(0.5 * blade(kb));
                        ribbon(vc, m, cam, a.at, b.at, side[i - 1], side[i], 0.075 * big * blade(ka) + 0.016 * Math.min(1, ka * 4), 0.075 * big * blade(kb) + 0.016 * Math.min(1, kb * 4), INK, 0.85f, 0.85f, 1.004);
                        ribbon(vc, m, cam, a.at, b.at, side[i - 1], side[i], 0.07 * big * blade(ka), 0.07 * big * blade(kb), c, 0.95f, 0.95f, 1);
                        // Two flat steps of it, the inner one thinner: painted, not blurred.
                        for (int k = 0; k < 2; k++) {
                            float in = k == 0 ? 0.45f : 1, al = k == 0 ? 0.6f : 0.28f;
                            vertex(vc, m, a.at.subtract(cam).multiply(1.002 + k * 0.001), c[0], c[1], c[2], al);
                            vertex(vc, m, a.at.add(ia.multiply(in)).subtract(cam).multiply(1.002 + k * 0.001), c[0], c[1], c[2], al);
                            vertex(vc, m, b.at.add(ib.multiply(in)).subtract(cam).multiply(1.002 + k * 0.001), c[0], c[1], c[2], al);
                            vertex(vc, m, b.at.subtract(cam).multiply(1.002 + k * 0.001), c[0], c[1], c[2], al);
                        }
                    }
                }
                default -> { // a smear: one flat stroke right behind the limb, tearing into points further back, white hot down its leading side
                    // (thinner the nearer the eye: one coming back past the camera is a slash there too, not a beam)
                    double full = (b.look == Look.BRAWLER ? 0.14 : 0.11) * big * MathHelper.clamp(b.at.distanceTo(cam) / 3.6, 0.18, 1);
                    if (hot) ribbon(vc, m, cam, a.at.add(side[i - 1].multiply(full * 0.35 * ka)), b.at.add(side[i].multiply(full * 0.35 * kb)), side[i - 1], side[i], full * 0.2 * tear(ka, 1), full * 0.2 * tear(kb, 1), WHITE, 0.95f, 0.95f, 0.997);
                    else for (int k = -2; k <= 2; k++) {
                        Vec3d pa = a.at.add(side[i - 1].multiply(full * 0.5 * k * (0.35 + 0.65 * ka))), pb = b.at.add(side[i].multiply(full * 0.5 * k * (0.35 + 0.65 * kb)));
                        double own = 0.13 + 0.12 * Math.abs(Math.sin(k * 1.9 + 0.8)), wa = full * own * tear(ka, k), wb = full * own * tear(kb, k);
                        if (wa <= 0 && wb <= 0) continue;
                        ribbon(vc, m, cam, pa, pb, side[i - 1], side[i], wa * 1.35 + (wa > 0 ? 0.004 : 0), wb * 1.35 + (wb > 0 ? 0.004 : 0), INK, 0.85f, 0.85f, 1.004);
                        ribbon(vc, m, cam, pa, pb, side[i - 1], side[i], wa, wb, c, 0.95f, 0.95f, 1);
                    }
                }
            }
        }
    }

    /** A strip of the smear's share of its width: whole near the limb, then each strip running out to a point at its own length. */
    private static double tear(float k, int strip) {
        double ends = 0.04 + 0.34 * Math.abs(Math.sin(strip * 2.3 + 1)) + 0.06 * Math.abs(strip);
        return Math.max(0, Math.min(1, (k - ends) / (0.97 - ends))) * Math.min(1, (1.02 - k) * 9 + 0.25);
    }

    private static final int[] INK = {16, 14, 22};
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

    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3d cam, Vec3d a, Vec3d b, Vec3d sa, Vec3d sb, double wa, double wb, int[] c, float aa, float ab, double far) { // (far: a hair nearer or further than it is, to lie over or under the rest)
        vertex(vc, m, a.add(sa.multiply(wa)).subtract(cam).multiply(far), c[0], c[1], c[2], aa);
        vertex(vc, m, a.subtract(sa.multiply(wa)).subtract(cam).multiply(far), c[0], c[1], c[2], aa);
        vertex(vc, m, b.subtract(sb.multiply(wb)).subtract(cam).multiply(far), c[0], c[1], c[2], ab);
        vertex(vc, m, b.add(sb.multiply(wb)).subtract(cam).multiply(far), c[0], c[1], c[2], ab);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Vec3d p, int r, int g, int b, float a) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, (int) (Math.max(0, a) * 255));
    }
}
