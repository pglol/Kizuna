package net.pglol.kata.client;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Where a strike meets a body, drawn as light, not smoke: a thin, hard shockwave ring that snaps out
 * square to the blow and is gone in a blink, and sharp impact streaks thrown out from the point (anime
 * impact lines). Heavies: a wider, slower ring, a second ring behind it, more and longer streaks, warm.
 */
public final class HitFx {
    private HitFx() {}

    private record Fx(Vec3d at, Vec3d along, long start, boolean heavy, float power, long seed, int style) { }

    private static final List<Fx> FX = new ArrayList<>();

    static void add(Vec3d at, Vec3d along, boolean heavy, float power, int style) {
        if (FX.size() > 32) FX.remove(0);
        long now = System.nanoTime();
        FX.add(new Fx(at, along, now, heavy, power, now ^ (long) (at.x * 1000) ^ (long) (at.z * 7919), style));
    }

    static void render(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam) {
        if (FX.isEmpty()) return;
        long now = System.nanoTime();
        Matrix4f m = ms.peek().getPositionMatrix();
        // The style's mark first, in its own colour laid over what's behind it (added light turns white against the sky).
        VertexConsumer body = vcp.getBuffer(RenderLayer.getDebugQuads());
        for (Fx f : FX) {
            float t = (now - f.start) / 1e9f / (f.heavy ? 0.3f : 0.2f);
            if (t < 1) shape(body, m, f, t, cam, StyleForm.light(f.style, f.heavy));
        }
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getLightning());
        for (var it = FX.iterator(); it.hasNext(); ) {
            Fx f = it.next();
            float life = f.heavy ? 0.3f : 0.2f;
            float t = (now - f.start) / 1e9f / life;
            if (t >= 1) {
                it.remove();
                continue;
            }
            Vec3d u = new Vec3d(-f.along.z, 0, f.along.x), w = new Vec3d(0, 1, 0);
            int[] col = StyleForm.light(f.style, f.heavy);
            int r = col[0], g = col[1], b = col[2];
            // The ring: out fast, thinning as it goes.
            float reach = f.heavy ? 0.7f + 0.7f * f.power : 0.5f;
            float e = 1 - (1 - t) * (1 - t) * (1 - t);
            ring(vc, m, f.at.add(f.along.multiply(0.08 * t)).subtract(cam), u, w, 0.08 + reach * e, 0.05 * (1 - t) + 0.008, r, g, b, (1 - t) * 0.9f);
            if (f.heavy) ring(vc, m, f.at.subtract(f.along.multiply(0.12 * t)).subtract(cam), u, w, 0.05 + reach * 0.6 * e, 0.03 * (1 - t) + 0.006, r, g, b, (1 - t) * 0.55f);
            // The streaks: sharp spikes out from the point, the first half of its life only.
            if (t < 0.6f) {
                Random rnd = new Random(f.seed);
                int n = f.heavy ? 12 : 7;
                float k = t / 0.6f;
                for (int i = 0; i < n; i++) {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    Vec3d dir = u.multiply(Math.cos(a)).add(w.multiply(Math.sin(a))).add(f.along.multiply(0.35 + rnd.nextDouble() * 0.4)).normalize();
                    double len = (f.heavy ? 0.55 : 0.35) * (0.6 + rnd.nextDouble() * 0.6);
                    double in = 0.06 + len * k, outer = in + len * (1 - k) * 0.9 + 0.04;
                    spike(vc, m, f.at.add(dir.multiply(in)).subtract(cam), f.at.add(dir.multiply(outer)).subtract(cam), cam, f.at, r, g, b, (1 - k) * 0.95f);
                }
            }
        }
    }

    /** The style's own mark over it: a jagged star for the brawler, a spiral of wind, one long cut for the kicker. */
    private static void shape(VertexConsumer vc, Matrix4f m, Fx f, float t, Vec3d cam, int[] c) {
        Random rnd = new Random(f.seed * 31);
        double size = f.heavy ? 0.75 + 0.5 * f.power : 0.5;
        float e = 1 - (1 - t) * (1 - t) * (1 - t), a = (1 - t) * (1 - t);
        // Facing whoever's looking, and just in front of the two bodies.
        Vec3d at = f.at.add(f.along.multiply(0.12)).subtract(cam), n0 = at.normalize();
        Vec3d u = n0.crossProduct(new Vec3d(0, 1, 0));
        u = u.lengthSquared() < 1e-6 ? new Vec3d(1, 0, 0) : u.normalize();
        Vec3d w = u.crossProduct(n0);
        at = at.subtract(n0.multiply(Math.min(0.45, at.length() * 0.3)));
        switch (f.style) {
            case StyleForm.TAIJUTSU -> {
                int n = f.heavy ? 11 : 8;
                double turn = rnd.nextDouble() * Math.PI;
                for (int i = 0; i < n; i++) {
                    double mid = turn + Math.PI * 2 * i / n, half = Math.PI / n * 0.9, far = size * (0.55 + rnd.nextDouble() * 0.6) * (0.5 + 0.5 * e);
                    for (int lay = 0; lay < 2; lay++) { // the colour, and a white heart in it
                        double in = 0.13 * size * (1 - t), out = lay == 0 ? far : far * 0.5;
                        int g = lay == 0 ? c[1] : 250, b = lay == 0 ? c[2] : 235;
                        Vec3d l = at.add(on(u, w, mid - half, in)), r = at.add(on(u, w, mid + half, in)), tip = at.add(on(u, w, mid, out));
                        v(vc, m, at, 255, g, b, a);
                        v(vc, m, l, 255, g, b, a);
                        v(vc, m, tip, 255, g, b, a * 0.7f);
                        v(vc, m, r, 255, g, b, a);
                    }
                }
            }
            case StyleForm.SENPU -> {
                double turn = rnd.nextDouble() * Math.PI * 2 + t * 5;
                for (int arm = 0; arm < 3; arm++) for (int i = 0; i < 14; i++) {
                    double p0 = i / 14.0, p1 = (i + 1) / 14.0, r0 = size * 1.25 * e * p0, r1 = size * 1.25 * e * p1, th = 0.11 * size * (1 - t);
                    double a0 = turn + arm * Math.PI * 2 / 3 + p0 * 3.4, a1 = turn + arm * Math.PI * 2 / 3 + p1 * 3.4;
                    v(vc, m, at.add(on(u, w, a0, r0)), c[0], c[1], c[2], a * (float) (1 - p0));
                    v(vc, m, at.add(on(u, w, a0, r0 + th)), c[0], c[1], c[2], a * (float) (1 - p0));
                    v(vc, m, at.add(on(u, w, a1, r1 + th)), c[0], c[1], c[2], a * (float) (1 - p1));
                    v(vc, m, at.add(on(u, w, a1, r1)), c[0], c[1], c[2], a * (float) (1 - p1));
                }
            }
            case StyleForm.TENKYAKU -> {
                double tilt = (rnd.nextBoolean() ? 1 : -1) * (0.35 + rnd.nextDouble() * 0.4), len = size * 1.7 * (0.55 + 0.45 * e), th = 0.13 * size * (1 - t);
                for (int lay = 0; lay < 2; lay++) {
                    double l = lay == 0 ? len : len * 0.75, h = lay == 0 ? th : th * 0.4;
                    int b = lay == 0 ? c[2] : 225, g = lay == 0 ? c[1] : 250;
                    Vec3d along = on(u, w, tilt, 1), over = on(u, w, tilt + Math.PI / 2, 1);
                    v(vc, m, at.add(along.multiply(-l)), c[0], g, b, a);
                    v(vc, m, at.add(over.multiply(h)), c[0], g, b, a);
                    v(vc, m, at.add(along.multiply(l)), c[0], g, b, a);
                    v(vc, m, at.add(over.multiply(-h)), c[0], g, b, a);
                }
            }
            default -> { }
        }
    }

    private static Vec3d on(Vec3d u, Vec3d w, double angle, double far) {
        return u.multiply(Math.cos(angle) * far).add(w.multiply(Math.sin(angle) * far));
    }

    private static void ring(VertexConsumer vc, Matrix4f m, Vec3d c, Vec3d u, Vec3d w, double rad, double thick, int r, int g, int b, float a) {
        int seg = 28;
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
            Vec3d d0 = u.multiply(Math.cos(a0)).add(w.multiply(Math.sin(a0))), d1 = u.multiply(Math.cos(a1)).add(w.multiply(Math.sin(a1)));
            v(vc, m, c.add(d0.multiply(rad - thick)), r, g, b, 0);
            v(vc, m, c.add(d0.multiply(rad)), r, g, b, a);
            v(vc, m, c.add(d1.multiply(rad)), r, g, b, a);
            v(vc, m, c.add(d1.multiply(rad - thick)), r, g, b, 0);
            v(vc, m, c.add(d0.multiply(rad)), r, g, b, a);
            v(vc, m, c.add(d0.multiply(rad + thick * 0.5)), r, g, b, 0);
            v(vc, m, c.add(d1.multiply(rad + thick * 0.5)), r, g, b, 0);
            v(vc, m, c.add(d1.multiply(rad)), r, g, b, a);
        }
    }

    /** A thin tapering spike from a (wide, bright) to b (a point), turned to face the camera. */
    private static void spike(VertexConsumer vc, Matrix4f m, Vec3d a, Vec3d b, Vec3d cam, Vec3d at, int r, int g, int bl, float al) {
        Vec3d seg = b.subtract(a);
        Vec3d side = seg.crossProduct(a.add(b).multiply(0.5)); // relative to the camera already
        if (side.lengthSquared() < 1e-10) return;
        side = side.normalize().multiply(0.018);
        v(vc, m, a.add(side), r, g, bl, al);
        v(vc, m, a.subtract(side), r, g, bl, al);
        v(vc, m, b, r, g, bl, 0);
        v(vc, m, b, r, g, bl, 0);
    }

    private static void v(VertexConsumer vc, Matrix4f m, Vec3d p, int r, int g, int b, float a) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, (int) (Math.max(0, Math.min(1, a)) * 255));
    }
}
