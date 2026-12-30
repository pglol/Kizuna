package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Wind, drawn: long pale strands of air that come away with a body as it launches, wind round the way it flies, stream
 * out behind it, and when it lets go of them travel on a little by themselves, curl, thin out and are gone.
 * Off a wall, a ring of it bursts along the wall too. Air only: no smoke, no dust, nothing of Minecraft's.
 */
public final class Wind {
    private Wind() {}

    private static final class Point {
        double x, y, z, vx, vy, vz;
        final long at;

        Point(Vec3d p, Vec3d v, long at) {
            x = p.x; y = p.y; z = p.z; vx = v.x; vy = v.y; vz = v.z;
            this.at = at;
        }
    }

    private static final class Strand {
        final List<Point> pts = new ArrayList<>();
        int entity = -1;
        long born, until; // (drawn out from the body until then)
        float life, wide, ang, spin, far, grow, high, wait, faint = 1;
        Vec3d axis = Vec3d.ZERO, was;
        boolean cool;
    }

    private static final List<Strand> STRANDS = new ArrayList<>();
    private static final Random R = new Random();
    private static long last;

    private static float r(float a, float b) {
        return a + R.nextFloat() * (b - a);
    }

    /** Thrown off a wall (n: out of it; null: into the air from nothing), going this way (blocks a tick). */
    static void launch(Entity e, Vec3d n, Vec3d go) {
        Vec3d axis = go.lengthSquared() < 1e-4 ? new Vec3d(0, 1, 0) : go.normalize();
        for (int i = 0; i < 7; i++) stream(e, axis, i / 7f, r(0.42f, 0.72f), r(0.5f, 0.85f), i % 3 == 0 ? 0.075f : 0.045f, r(0.28f, 0.5f), r(0.25f, 0.7f), r(5, 9), r(0, 0.05f));
        if (n != null) ring(e.getPos().add(0, 0.7, 0).subtract(n.multiply(0.24)), n, go);
    }

    /** Sprung up off the ground: a few drawn up after the body, and the air kicked out flat round the feet. */
    static void spring(Entity e, Vec3d go, float much) {
        int n = 2 + Math.round(3 * much);
        for (int i = 0; i < n; i++) stream(e, go.normalize(), i / (float) n, r(0.2f, 0.36f), r(0.35f, 0.55f), i % 2 == 0 ? 0.045f : 0.028f, r(0.25f, 0.42f), 0.15f, r(1, 3), 0);
        if (much > 0.5f) ring(e.getPos().add(0, 0.12, 0), new Vec3d(0, 1, 0), Vec3d.ZERO);
    }

    /** A quick one along the ground: a few flat strands off the body's edges, gone almost at once. */
    static void dash(Entity e, Vec3d go) {
        for (int i = 0; i < 6; i++) stream(e, go.normalize(), i / 6f, r(0.14f, 0.24f), r(0.26f, 0.42f), i % 2 == 0 ? 0.05f : 0.032f, r(0.3f, 0.5f), 0.1f, r(1, 2.5f), 0);
    }

    /** Thrown out of someone's hands: a sheaf of it torn after the body, more off the back of a slam. */
    static void hurled(Entity e, Vec3d go, boolean hard) {
        int n = hard ? 5 : 3; // (a few light ones: the body's what you watch)
        for (int i = 0; i < n; i++) stream(e, go.normalize(), i / (float) n, r(0.4f, 0.8f), r(0.35f, 0.65f), i == 0 ? (hard ? 0.055f : 0.042f) : 0.026f, r(0.2f, 0.45f), r(0.2f, 0.5f), r(2, 5), r(0, 0.04f)).faint = hard ? 0.65f : 0.5f;
    }

    /** Where a body's wind comes off: its feet, or, limp, where the limp body really is. */
    public static Vec3d body(Entity e, float td) {
        Ragdoll r = e instanceof net.minecraft.entity.LivingEntity l ? Ragdoll.of(l) : null;
        return r == null ? e.getLerpedPos(td) : r.pelvis().subtract(0, 0.9, 0);
    }

    /** Off an edge at a run: a few long thin strands drawn out over the gap behind you. */
    static void leap(Entity e, Vec3d go) {
        for (int i = 0; i < 4; i++) stream(e, go.normalize(), i / 4f, r(0.32f, 0.5f), r(0.4f, 0.65f), i % 2 == 0 ? 0.045f : 0.028f, r(0.3f, 0.5f), 0.15f, r(1, 2.5f), r(0, 0.05f)).faint = 0.8f;
    }

    /** Who had their feet down last tick (by id). */
    private static final java.util.Set<Integer> DOWN = new java.util.HashSet<>();

    /** Everyone running: a hint of air slipping off them flat out, and the leap's own at an edge. */
    static void tick(MinecraftClient mc) {
        if (mc.world == null) {
            DOWN.clear();
            return;
        }
        for (var p : mc.world.getPlayers()) {
            boolean down = p.isOnGround(), was = down ? !DOWN.add(p.getId()) : DOWN.remove(p.getId());
            Vec3d go = new Vec3d(p.getX() - p.prevX, 0, p.getZ() - p.prevZ);
            double sp = go.length();
            if (sp < 0.42 || sp > 3 || p.isSpectator() || p.hasVehicle() || p.getAbilities().flying) continue;
            if (down) {
                if (sp > 0.5 && p.age % 9 == 0) stream(p, go.normalize(), R.nextFloat(), r(0.2f, 0.32f), r(0.22f, 0.36f), r(0.014f, 0.022f), r(0.4f, 0.6f), 0.1f, r(0.5f, 1.5f), 0).faint = 0.3f;
            } else if (was) {
                Vec3d over = p.getPos().add(go.normalize().multiply(1.5));
                if (mc.world.isSpaceEmpty(p, new net.minecraft.util.math.Box(over.x - 0.1, over.y - 2.2, over.z - 0.1, over.x + 0.1, over.y + 0.4, over.z + 0.1))) leap(p, go);
            }
        }
    }

    /** Off a thrown body on its way: hardly there. */
    static void wisp(Entity e, Vec3d go) {
        stream(e, go.normalize(), R.nextFloat(), r(0.25f, 0.4f), r(0.25f, 0.4f), r(0.018f, 0.028f), r(0.3f, 0.5f), 0.15f, r(1, 2.5f), 0).faint = 0.4f;
    }

    /** Running down a wall: one more strand shed behind now and then. */
    static void shed(Entity e, Vec3d go) {
        stream(e, go.normalize(), R.nextFloat(), r(0.3f, 0.5f), r(0.3f, 0.5f), r(0.03f, 0.05f), r(0.35f, 0.6f), 0.2f, r(1, 3), 0);
    }

    private static Strand stream(Entity e, Vec3d axis, float round, float held, float life, float wide, float far, float grow, float spin, float wait) {
        Strand s = new Strand();
        s.entity = e.getId();
        s.axis = axis;
        s.born = System.nanoTime();
        s.wait = wait;
        s.until = s.born + (long) ((wait + held) * 1e9);
        s.life = life;
        s.wide = wide;
        s.far = far;
        s.grow = grow;
        s.ang = round * MathHelper.PI * 2 + r(-0.3f, 0.3f);
        s.spin = spin;
        s.high = r(0.7f, 1.1f);
        s.cool = R.nextInt(3) == 0;
        add(s);
        return s;
    }

    /** Air knocked out along a wall: arcs of a ring opening, each a different length, a little of the launch in them. */
    private static void ring(Vec3d c, Vec3d n, Vec3d go) {
        boolean flat = Math.abs(n.y) > 0.9;
        Vec3d u = flat ? new Vec3d(1, 0, 0) : new Vec3d(-n.z, 0, n.x), v = flat ? new Vec3d(0, 0, 1) : new Vec3d(0, 1, 0);
        long now = System.nanoTime();
        for (int k = 0; k < 6; k++) {
            Strand s = new Strand();
            s.born = s.until = now;
            s.life = r(0.34f, 0.55f);
            s.wide = r(0.035f, 0.075f);
            s.cool = k % 3 == 0;
            float a0 = k / 6f * MathHelper.PI * 2 + r(-0.3f, 0.3f), len = r(0.9f, 1.7f), out = r(2.6f, 4.4f), at = r(0.25f, 0.45f);
            for (int i = 0; i <= 14; i++) {
                float a = a0 + len * i / 14, rr = at + 0.12f * i / 14;
                Vec3d d = u.multiply(MathHelper.cos(a)).add(v.multiply(MathHelper.sin(a)));
                // (Its head runs out ahead of its tail, so the arc opens like a curl.)
                Vec3d vel = d.multiply(out * (0.7 + 0.5 * i / 14)).add(n.multiply(r(0.5f, 0.7f))).add(go.multiply(2.2));
                s.pts.add(new Point(c.add(d.multiply(rr)), vel, now));
            }
            add(s);
        }
    }

    private static void add(Strand s) {
        if (STRANDS.size() > 220) STRANDS.remove(0);
        STRANDS.add(s);
    }

    static void render(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float dt = last == 0 || mc.isPaused() ? 0 : Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        if (mc.world == null) STRANDS.clear();
        if (STRANDS.isEmpty()) return;
        Matrix4f m = ms.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getDebugQuads());
        STRANDS.removeIf(s -> now > s.until + (long) (s.life * 1e9));
        for (Strand s : STRANDS) {
            grow(mc, s, now, dt, td);
            // What's let go of travels on, slowing, and drifts apart.
            float hold = (float) Math.exp(-3.4f * dt);
            for (Point p : s.pts) {
                p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt;
                p.vx *= hold; p.vy = p.vy * hold + 0.25 * dt; p.vz *= hold;
            }
            s.pts.removeIf(p -> now - p.at > (long) (s.life * 1e9));
            draw(vc, m, s, cam, now);
        }
    }

    private static void grow(MinecraftClient mc, Strand s, long now, float dt, float td) {
        if (s.entity < 0 || now > s.until || now - s.born < (long) (s.wait * 1e9)) return;
        Entity e = mc.world.getEntityById(s.entity);
        if (e == null || e.isRemoved() || e instanceof net.minecraft.entity.LivingEntity l && Ragdoll.of(l) != null && Ragdoll.of(l).stuck > 0) { // (gone, or stopped dead)
            s.until = now;
            return;
        }
        Vec3d at = body(e, td);
        if (s.was != null && dt > 0) {
            Vec3d d = at.subtract(s.was);
            if (d.lengthSquared() > 9) { // (put somewhere else: not flown there)
                s.until = now;
                return;
            }
            if (d.length() / dt > 1) s.axis = s.axis.lerp(d.normalize(), 1 - Math.exp(-dt * 10)).normalize();
        }
        Vec3d moved = s.was == null || dt <= 0 ? Vec3d.ZERO : at.subtract(s.was).multiply(1 / dt);
        s.was = at;
        Vec3d u = s.axis.crossProduct(Math.abs(s.axis.y) > 0.9 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize(), v = u.crossProduct(s.axis);
        s.ang += s.spin * dt;
        s.far += s.grow * dt;
        Vec3d out = u.multiply(MathHelper.cos(s.ang)).add(v.multiply(MathHelper.sin(s.ang)));
        // Round it, at the middle of the body and a little behind; it keeps a share of the speed it's shed at.
        Vec3d p = at.add(0, s.high, 0).add(out.multiply(s.far)).subtract(s.axis.multiply(0.25));
        Point l = s.pts.isEmpty() ? null : s.pts.get(s.pts.size() - 1);
        if (l != null && p.squaredDistanceTo(l.x, l.y, l.z) < 0.0036) return;
        s.pts.add(new Point(p, moved.multiply(0.16).add(out.multiply(0.55)), now));
    }

    private static void draw(VertexConsumer vc, Matrix4f m, Strand s, Vec3d cam, long now) {
        int n = s.pts.size();
        if (n < 3) return;
        Vec3d[] at = new Vec3d[n], side = new Vec3d[n];
        float[] w = new float[n], a = new float[n];
        for (int i = 0; i < n; i++) at[i] = new Vec3d(s.pts.get(i).x, s.pts.get(i).y, s.pts.get(i).z).subtract(cam);
        // Smoothed along itself (frames don't fall evenly).
        for (int k = 0; k < 2; k++) for (int i = 1; i < n - 1; i++) at[i] = at[i].multiply(0.5).add(at[i - 1].multiply(0.25)).add(at[i + 1].multiply(0.25));
        Vec3d lastS = new Vec3d(0, 1, 0);
        for (int i = 0; i < n; i++) {
            Vec3d c = at[Math.min(n - 1, i + 1)].subtract(at[Math.max(0, i - 1)]).crossProduct(at[i]);
            c = c.lengthSquared() < 1e-9 ? lastS : c.normalize();
            if (c.dotProduct(lastS) < 0) c = c.multiply(-1);
            side[i] = lastS = c;
            float u = i / (n - 1f), old = MathHelper.clamp((now - s.pts.get(i).at) / 1e9f / s.life, 0, 1);
            // A point at each end, fullest towards the front; it withers from the tail: thinner, then broken by gaps.
            float body = (float) Math.sin(Math.PI * Math.pow(u, 0.7));
            float gap = MathHelper.clamp(1.5f - old * (1.4f + 0.9f * MathHelper.sin(i * 0.55f + s.ang)), 0, 1);
            w[i] = s.wide * body * (1 - 0.75f * old) * (0.4f + 0.6f * gap);
            a[i] = body * (1 - old) * gap * s.faint;
            double near = at[i].length();
            if (near < 1.6) a[i] *= (float) MathHelper.clamp((near - 0.5) / 1.1, 0, 1); // (never across your own eyes)
        }
        int edge = s.cool ? 0x7FA6CE : 0x9DBBDA;
        for (int i = 1; i < n; i++) {
            if (a[i] <= 0.01f && a[i - 1] <= 0.01f) continue;
            Vec3d p = at[i - 1], q = at[i], ps = side[i - 1].multiply(w[i - 1]), qs = side[i].multiply(w[i]);
            // A cool edge either side, cut clean, a white line down the middle.
            strip(vc, m, p.add(ps.multiply(1.5)), q.add(qs.multiply(1.5)), p.subtract(ps.multiply(1.5)), q.subtract(qs.multiply(1.5)), edge, 0.5f * a[i - 1], 0.5f * a[i], 0.5f * a[i - 1], 0.5f * a[i]);
            Vec3d f = p.multiply(0.998), g = q.multiply(0.998);
            strip(vc, m, f.add(ps.multiply(0.6)), g.add(qs.multiply(0.6)), f.subtract(ps.multiply(0.6)), g.subtract(qs.multiply(0.6)), 0xF6FBFF, 0.9f * a[i - 1], 0.9f * a[i], 0.9f * a[i - 1], 0.9f * a[i]);
        }
    }

    /** Between two edges (each from its back end to its front), every corner its own strength. */
    private static void strip(VertexConsumer vc, Matrix4f m, Vec3d a0, Vec3d a1, Vec3d b0, Vec3d b1, int rgb, float ka0, float ka1, float kb0, float kb1) {
        put(vc, m, a0, rgb, ka0);
        put(vc, m, b0, rgb, kb0);
        put(vc, m, b1, rgb, kb1);
        put(vc, m, a1, rgb, ka1);
    }

    private static void put(VertexConsumer vc, Matrix4f m, Vec3d p, int rgb, float a) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (MathHelper.clamp(a, 0, 1) * 255));
    }
}
