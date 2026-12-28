package net.pglol.kata.client;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * What a body or a blow leaves in a wall or the ground, drawn the way fighting anime draws it: the surface
 * itself punched in, a bowl of flat broken faces in the block's own colour, clean ink cracks racing out from
 * its edge, and slabs of the surface heaved up round it. The bowl really goes in: its faces are laid on the
 * wall where the eye would see them through it, so it turns with you as a hole does, and whoever stands in
 * front of it is in front of it.
 */
public final class Dents {
    private Dents() {}

    private static final class Dent {
        Vec3d c, n, u, v;
        BlockPos in;
        long born, seen;
        /** (from: the share of it that was there already, when it's grown out of another.) */
        float size, life, from;
        boolean hole;
        int rgb;
        /** The mouth: angle and reach of each corner; the bowl's rings (share of the reach, depth) jittered per corner. */
        float[] ang, rim, mid, low, lift;
        List<float[][]> cracks = new ArrayList<>();
    }

    /** The mouth's reach for a dent of size 1, about. */
    private static final double MOUTH = 0.55;
    private static final List<Dent> ALL = new ArrayList<>();

    /** Heard from the server: hit there, out of that face, this big. */
    static void add(double x, double y, double z, int face, float size, int seed, boolean hole) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        Vec3d n = Vec3d.of(Direction.byId(face).getVector()), at = new Vec3d(x, y, z);
        // Right on the surface, wherever the word of it was a little out.
        if (!hole) {
            var h = mc.world.raycast(new RaycastContext(at.add(n.multiply(0.7)), at.subtract(n.multiply(0.9)), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, net.minecraft.block.ShapeContext.absent()));
            if (h.getType() == HitResult.Type.MISS || h.getSide() != Direction.byId(face)) return;
            at = h.getPos();
        }
        // Never two of them cutting through each other: a blow on or by another's crater breaks both into one, wider
        // and deeper, taking in the old one's ground and lying most under the new blow.
        float grown = 0;
        if (!hole) for (int i = 0; i < ALL.size(); i++) {
            Dent o = ALL.get(i);
            Vec3d to = o.c.subtract(at);
            double apart = to.length();
            if (o.hole || o.n.dotProduct(n) < 0.9 || Math.abs(to.dotProduct(n)) > 0.2 || apart > 0.95 * (size + o.size)) continue;
            double both = Math.max((apart + MOUTH * (size + o.size)) / 2, MOUTH * Math.sqrt(size * size + o.size * o.size));
            float big = (float) Math.min(Math.max(1.6, size), both / MOUTH);
            if (apart > 1e-3) {
                Vec3d c = at.add(to.multiply(Math.min(0.5, Math.max(0, MOUTH * (big - size)) / apart)));
                if (solid(mc.world, c.subtract(n.multiply(0.03))) && !solid(mc.world, c.add(n.multiply(0.03)))) at = c;
            }
            grown = Math.max(grown, o.size);
            size = big;
            ALL.remove(i);
            i = -1; // (that one may reach others now)
        }
        Dent d = make(mc.world, at, n, size, seed, hole);
        if (d == null) return;
        d.from = Math.min(0.9f, grown / size);
        if (ALL.size() >= 48) ALL.remove(0);
        ALL.add(d);
    }

    private static Dent make(World w, Vec3d at, Vec3d n, float size, int seed, boolean hole) {
        Random r = new Random(seed);
        Dent d = new Dent();
        d.c = at;
        d.n = n;
        d.u = Math.abs(n.y) > 0.5 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0).crossProduct(n);
        d.v = n.crossProduct(d.u);
        d.in = BlockPos.ofFloored(at.subtract(n.multiply(0.1)));
        d.born = System.nanoTime();
        d.size = size;
        d.hole = hole;
        d.life = hole ? 7 : 6 + 5 * size;
        BlockState st = w.getBlockState(d.in);
        d.rgb = colour(w, st, d.in, Direction.getFacing(n));
        int k = 9 + Math.round(5 * size);
        d.ang = new float[k];
        d.rim = new float[k];
        d.mid = new float[k];
        d.low = new float[k];
        d.lift = new float[k];
        float turn = r.nextFloat() * 6.28f;
        for (int i = 0; i < k; i++) {
            d.ang[i] = turn + (i + (r.nextFloat() - 0.5f) * 0.55f) * MathHelper.TAU / k;
            d.rim[i] = reach(w, d, d.ang[i], size * (i % 2 == 0 ? 0.62f : 0.46f) * (0.85f + 0.3f * r.nextFloat()));
            d.mid[i] = 0.56f + 0.2f * r.nextFloat();
            d.low[i] = 0.2f + 0.16f * r.nextFloat();
            d.lift[i] = size > 0.45f && r.nextFloat() < 0.55f ? 0.05f + 0.13f * r.nextFloat() * size : 0;
        }
        int lines = 4 + Math.round(6 * size);
        for (int i = 0; i < lines; i++) {
            float a = turn + (i + 0.25f + 0.5f * r.nextFloat()) * MathHelper.TAU / lines;
            float from = hole ? 0.45f / Math.max(Math.abs(MathHelper.cos(a)), Math.abs(MathHelper.sin(a))) : size * 0.42f;
            line(w, d, r, a, from, size * (1.0f + 1.5f * r.nextFloat() * r.nextFloat() + 0.25f), 0.018f + 0.03f * size, 0);
        }
        return d;
    }

    /** One crack: out from the edge in short straight runs, thinner all the way, a branch or two off it. */
    private static void line(World w, Dent d, Random r, float a, float from, float len, float wide, float start) {
        int n = 3 + (int) (len * 3.2f);
        float[][] p = new float[n + 1][];
        double x = Math.cos(a) * from, y = Math.sin(a) * from;
        int got = 0;
        float head = a;
        for (int i = 0; i <= n; i++) {
            float u = i / (float) n;
            if (!open(w, d, x, y)) break;
            p[i] = new float[] {(float) x, (float) y, wide * (1 - u) * (0.75f + 0.5f * r.nextFloat()), start + u * len};
            got = i + 1;
            head = a + (i % 2 == 0 ? 1 : -1) * (0.2f + 0.5f * r.nextFloat());
            float step = len / n * (0.7f + 0.6f * r.nextFloat());
            x += Math.cos(head) * step;
            y += Math.sin(head) * step;
            if (start == 0 && i > 0 && i < n - 1 && r.nextFloat() < 0.38f)
                line(w, d, r, a + (r.nextBoolean() ? 1 : -1) * (0.6f + 0.5f * r.nextFloat()), 0, len * (0.25f + 0.25f * r.nextFloat()), wide * (1 - u) * 0.6f, u * len, x, y);
        }
        if (got > 1) d.cracks.add(java.util.Arrays.copyOf(p, got));
    }

    private static void line(World w, Dent d, Random r, float a, float from, float len, float wide, float start, double x, double y) {
        float[][] p = new float[3][];
        int got = 0;
        for (int i = 0; i < 3; i++) {
            if (!open(w, d, x, y)) break;
            p[i] = new float[] {(float) x, (float) y, wide * (1 - i / 2f), start + i / 2f * len};
            got = i + 1;
            float h = a + (r.nextFloat() - 0.5f) * 0.7f;
            x += Math.cos(h) * len / 2;
            y += Math.sin(h) * len / 2;
        }
        if (got > 1) d.cracks.add(java.util.Arrays.copyOf(p, got));
    }

    /** As far out that way as there's still bare surface, at most `want`. */
    private static float reach(World w, Dent d, float a, float want) {
        float got = 0.04f;
        for (float q = 0.08f; q <= want; q += 0.06f) {
            if (!open(w, d, Math.cos(a) * q, Math.sin(a) * q)) return got;
            got = q;
        }
        return want;
    }

    /** Is the face there (something solid just behind it, nothing in front, no other's crater)? */
    private static boolean open(World w, Dent d, double x, double y) {
        Vec3d p = d.c.add(d.u.multiply(x)).add(d.v.multiply(y));
        for (Dent o : ALL) if (o != d && !o.hole && o.n.dotProduct(d.n) > 0.9 && o.c.squaredDistanceTo(p) < o.size * o.size * MOUTH * MOUTH) return false;
        return solid(w, p.subtract(d.n.multiply(0.03))) && !solid(w, p.add(d.n.multiply(0.03)));
    }

    private static boolean solid(World w, Vec3d p) {
        BlockPos b = BlockPos.ofFloored(p);
        for (Box q : w.getBlockState(b).getCollisionShape(w, b).getBoundingBoxes()) if (q.offset(b).contains(p)) return true;
        return false;
    }

    /** The block's own colour on that face, averaged. */
    private static int colour(World w, BlockState st, BlockPos at, Direction face) {
        MinecraftClient mc = MinecraftClient.getInstance();
        try {
            var quads = mc.getBlockRenderManager().getModel(st).getQuads(st, face, net.minecraft.util.math.random.Random.create(0));
            var sprite = quads.isEmpty() ? mc.getBlockRenderManager().getModel(st).getParticleSprite() : quads.get(0).getSprite();
            var img = ((net.pglol.kata.client.mixin.SpriteContentsAccessor) sprite.getContents()).kata$image();
            long r = 0, g = 0, b = 0, n = 0;
            int side = Math.min(img.getWidth(), img.getHeight());
            for (int x = 0; x < side; x++)
                for (int y = 0; y < side; y++) {
                    int c = img.getColor(x, y); // (alpha, blue, green, red)
                    if ((c >>> 24) < 128) continue;
                    r += c & 255; g += c >> 8 & 255; b += c >> 16 & 255; n++;
                }
            if (n > 0) {
                int rgb = (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
                if (!quads.isEmpty() && quads.get(0).hasColor()) {
                    int t = mc.getBlockColors().getColor(st, w, at, quads.get(0).getColorIndex());
                    rgb = (rgb >> 16 & 255) * (t >> 16 & 255) / 255 << 16 | (rgb >> 8 & 255) * (t >> 8 & 255) / 255 << 8 | (rgb & 255) * (t & 255) / 255;
                }
                return rgb;
            }
        } catch (RuntimeException | LinkageError ignored) { }
        return st.getMapColor(w, at).color;
    }

    // ---- drawing ----

    /** Where the light in them comes from (fixed, as it's drawn, not as it is). */
    private static final Vec3d LIGHT = new Vec3d(-0.42, 0.78, -0.46).normalize();

    static void render(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) ALL.clear();
        if (ALL.isEmpty()) return;
        long now = System.nanoTime();
        ALL.removeIf(d -> (now - d.born) / 1e9f > d.life || !d.hole && now - d.seen > 250_000_000L && gone(mc.world, d, now));
        Matrix4f m = ms.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getDebugQuads());
        for (Dent d : ALL) {
            Vec3d e = cam.subtract(d.c);
            double h = e.dotProduct(d.n);
            if (h < 0.02 || e.lengthSquared() > 64 * 64) continue;
            draw(vc, m, d, cam, e.dotProduct(d.u), e.dotProduct(d.v), h, (now - d.born) / 1e9f, light(mc.world, d));
        }
    }

    private static boolean gone(World w, Dent d, long now) {
        d.seen = now;
        return !solid(w, d.c.subtract(d.n.multiply(0.03)));
    }

    /** How bright it is there, the way that face is shaded. */
    private static float light(World w, Dent d) {
        BlockPos b = BlockPos.ofFloored(d.c.add(d.n.multiply(0.3)));
        float sky = w.getLightLevel(LightType.SKY, b) * MathHelper.clamp(MathHelper.cos(w.getSkyAngle(1) * MathHelper.TAU) * 2 + 0.5f, 0.2f, 1), l = Math.max(sky, w.getLightLevel(LightType.BLOCK, b)) / 15f;
        float side = d.n.y > 0.5 ? 1 : d.n.y < -0.5 ? 0.5f : Math.abs(d.n.z) > 0.5 ? 0.8f : 0.6f;
        return (0.16f + 0.84f * l * l * (3 - 2 * l)) * side;
    }

    private static void draw(VertexConsumer vc, Matrix4f m, Dent d, Vec3d cam, double eu, double ev, double h, float s, float lit) {
        float fade = MathHelper.clamp((d.life - s) / 1.4f, 0, 1), punch = 1 - (float) Math.pow(1 - MathHelper.clamp(s / 0.09f, 0, 1), 3);
        punch = d.from + (1 - d.from) * punch;
        double off = 0.004 + 0.0009 * Math.sqrt(eu * eu + ev * ev + h * h); // (clear of the wall's own face, however far off)
        int k = d.ang.length, ink = shade(d.rgb, 0.13f * lit);
        // The cracks first, under the slabs: racing out from the edge, a lit lip along their lower side.
        float gone = d.from + (1 - d.from) * MathHelper.clamp(s / 0.16f, 0, 1), run = gone * d.size * 3.2f * (1.6f - 0.6f * gone);
        for (float[][] c : d.cracks) {
            for (int i = 1; i < c.length; i++) {
                if (c[i - 1][3] > run) break;
                float cut = c[i][3] > run ? (run - c[i - 1][3]) / Math.max(1e-4f, c[i][3] - c[i - 1][3]) : 1;
                float x0 = c[i - 1][0], y0 = c[i - 1][1], x1 = MathHelper.lerp(cut, x0, c[i][0]), y1 = MathHelper.lerp(cut, y0, c[i][1]);
                float w0 = c[i - 1][2] * (0.4f + 0.6f * fade), w1 = MathHelper.lerp(cut, c[i - 1][2], c[i][2]) * (0.4f + 0.6f * fade);
                stroke(vc, m, d, cam, x0 + 0.012f, y0 - w0 * 0.75f, x1 + 0.012f, y1 - w1 * 0.75f, w0 * 0.8f, w1 * 0.8f, off, shade(d.rgb, 1.3f * lit), 0.75f * fade);
                stroke(vc, m, d, cam, x0, y0, x1, y1, w0, w1, off * 1.25, ink, fade);
            }
        }
        if (d.hole) return;
        float deep = 0.42f * d.size * punch;
        float white = s < 0.07f && d.from == 0 ? 1 - s / 0.07f : 0;
        float[][] rim = new float[k][], mid = new float[k][], low = new float[k][];
        for (int i = 0; i < k; i++) {
            float r = d.rim[i] * punch, cx = MathHelper.cos(d.ang[i]), cy = MathHelper.sin(d.ang[i]);
            rim[i] = new float[] {cx * r, cy * r, 0};
            mid[i] = new float[] {cx * r * d.mid[i], cy * r * d.mid[i], deep * 0.62f};
            low[i] = new float[] {cx * r * d.low[i], cy * r * d.low[i], deep};
        }
        // Slabs heaved up round the mouth, standing out of the wall.
        for (int i = 0; i < k; i++) {
            float up = d.lift[i] * punch * fade;
            int j = (i + 1) % k;
            if (up <= 0.004f || d.rim[i] < 0.2f || d.rim[j] < 0.2f) continue;
            float o = 1.3f + 0.25f * (i % 3) * 0.5f;
            if (!room(d, i, o) || !room(d, j, o)) continue;
            Vec3d a = on(d, rim[i][0] * 0.98f, rim[i][1] * 0.98f, up), b = on(d, rim[j][0] * 0.98f, rim[j][1] * 0.98f, up * 0.8f);
            Vec3d p = on(d, rim[i][0] * o, rim[i][1] * o, off * 1.3), q = on(d, rim[j][0] * o * 0.94f, rim[j][1] * o * 0.94f, off * 1.3);
            Vec3d a0 = on(d, rim[i][0], rim[i][1], off), b0 = on(d, rim[j][0], rim[j][1], off);
            float t = tone(b.subtract(a).crossProduct(p.subtract(a)), d.n);
            quad(vc, m, cam, a, b, q, p, shade(d.rgb, (0.92f + 0.4f * t) * lit), fade);
            quad(vc, m, cam, a0, b0, b, a, shade(d.rgb, 0.34f * lit), fade);
            quad(vc, m, cam, a0, a, p, p, shade(d.rgb, 0.45f * lit), fade);
            quad(vc, m, cam, b0, b, q, q, shade(d.rgb, 0.45f * lit), fade);
        }
        // The bowl, from the edge in: each face one flat tone, seen through the wall's face.
        for (int i = 0; i < k; i++) {
            int j = (i + 1) % k;
            face(vc, m, d, cam, eu, ev, h, off * 1.5, rim[i], rim[j], mid[j], mid[i], lit, white, fade, i % 3 * 0.05f);
        }
        for (int i = 0; i < k; i++) {
            int j = (i + 1) % k;
            face(vc, m, d, cam, eu, ev, h, off * 1.6, mid[i], mid[j], low[j], low[i], lit, white, fade, -0.05f + i % 2 * 0.05f);
        }
        float[] mean = {0, 0, deep * 1.04f};
        for (int i = 0; i < k; i++) {
            int j = (i + 1) % k;
            face(vc, m, d, cam, eu, ev, h, off * 1.7, low[i], low[j], mean, mean, lit, white, fade, -0.09f);
        }
        // Its broken edge, and the seams in towards the middle, in ink.
        float edge = 0.014f + 0.016f * d.size;
        for (int i = 0; i < k; i++) {
            int j = (i + 1) % k;
            stroke(vc, m, d, cam, rim[i][0], rim[i][1], rim[j][0], rim[j][1], edge, edge, off * 1.9, ink, fade);
            if (i % 2 == 0) {
                float[] a = seen(d, rim[i], eu, ev, h), b = seen(d, mid[i], eu, ev, h), c = seen(d, low[i], eu, ev, h);
                stroke(vc, m, d, cam, a[0], a[1], b[0], b[1], edge * 0.8f, edge * 0.55f, off * 1.9, ink, fade);
                stroke(vc, m, d, cam, b[0], b[1], c[0], c[1], edge * 0.55f, 0, off * 1.9, ink, fade);
            }
        }
        // The blow going out across the surface: one hard thin ring, gone in a blink.
        float t = s / 0.26f;
        if (d.size > 0.6f && t < 1) {
            float e = 1 - (1 - t) * (1 - t) * (1 - t), r = d.size * (0.7f + 2.1f * e), th = 0.2f * (1 - t) * (1 - t) + 0.01f;
            for (int i = 0; i < 40; i++) {
                float a = i * MathHelper.TAU / 40, b = (i + 1) * MathHelper.TAU / 40;
                quad(vc, m, cam, on(d, MathHelper.cos(a) * r, MathHelper.sin(a) * r, 0.03), on(d, MathHelper.cos(b) * r, MathHelper.sin(b) * r, 0.03),
                    on(d, MathHelper.cos(b) * (r - th), MathHelper.sin(b) * (r - th), 0.03), on(d, MathHelper.cos(a) * (r - th), MathHelper.sin(a) * (r - th), 0.03), 0xFFF8EC, 0.85f * (1 - t));
            }
        }
    }

    private static boolean room(Dent d, int i, float o) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return open(mc.world, d, MathHelper.cos(d.ang[i]) * d.rim[i] * o, MathHelper.sin(d.ang[i]) * d.rim[i] * o);
    }

    /** A point of the bowl as it's seen on the wall's face from the eye: slid towards under the eye by its depth, never out past the mouth. */
    private static float[] seen(Dent d, float[] p, double eu, double ev, double h) {
        if (p[2] <= 0) return p;
        double k = h / (h + p[2]), x = eu + (p[0] - eu) * k, y = ev + (p[1] - ev) * k, r = Math.sqrt(x * x + y * y);
        double most = mouth(d, Math.atan2(y, x)) * 0.97 * (p[2] > 0 ? 1 : 1);
        if (r > most) {
            x *= most / r;
            y *= most / r;
        }
        return new float[] {(float) x, (float) y, 0};
    }

    /** How far out the mouth's edge is at this angle (straight between its corners). */
    private static double mouth(Dent d, double a) {
        int k = d.ang.length;
        for (int i = 0; i < k; i++) {
            int j = (i + 1) % k;
            double w = Math.floorMod((long) ((d.ang[j] - d.ang[i]) * 1e6), (long) (Math.PI * 2e6)) / 1e6, q = Math.floorMod((long) ((a - d.ang[i]) * 1e6), (long) (Math.PI * 2e6)) / 1e6;
            if (q > w) continue;
            double r0 = d.rim[i], r1 = d.rim[j];
            return r0 * r1 * Math.sin(w) / Math.max(1e-5, r0 * Math.sin(q) + r1 * Math.sin(w - q));
        }
        return d.size * 0.4;
    }

    private static void face(VertexConsumer vc, Matrix4f m, Dent d, Vec3d cam, double eu, double ev, double h, double off, float[] a, float[] b, float[] c, float[] e, float lit, float white, float fade, float vary) {
        Vec3d n = on(d, b[0], b[1], -b[2]).subtract(on(d, a[0], a[1], -a[2])).crossProduct(on(d, e[0], e[1], -e[2]).subtract(on(d, a[0], a[1], -a[2])));
        float t = tone(n, d.n), deep = (a[2] + b[2] + c[2] + e[2]) / 4 / Math.max(0.05f, d.size);
        int rgb = mix(shade(d.rgb, (0.42f + 0.62f * t - 0.55f * deep + vary) * lit), 0xFFFDF4, white);
        float[] pa = seen(d, a, eu, ev, h), pb = seen(d, b, eu, ev, h), pc = seen(d, c, eu, ev, h), pe = seen(d, e, eu, ev, h);
        quad(vc, m, cam, on(d, pa[0], pa[1], off), on(d, pb[0], pb[1], off), on(d, pc[0], pc[1], off), on(d, pe[0], pe[1], off), rgb, fade);
    }

    /** A face's tone, in three flat steps: turned from the light, side on, into it. */
    private static float tone(Vec3d n, Vec3d out) {
        if (n.lengthSquared() < 1e-9) return 0.5f;
        n = n.normalize();
        if (n.dotProduct(out) < 0) n = n.multiply(-1);
        double l = n.dotProduct(LIGHT.add(out.multiply(0.35)).normalize());
        return l > 0.62 ? 1 : l > 0.3 ? 0.55f : 0.12f;
    }

    private static Vec3d on(Dent d, double x, double y, double z) {
        return d.c.add(d.u.multiply(x)).add(d.v.multiply(y)).add(d.n.multiply(z));
    }

    private static void stroke(VertexConsumer vc, Matrix4f m, Dent d, Vec3d cam, float x0, float y0, float x1, float y1, float w0, float w1, double off, int rgb, float a) {
        float dx = x1 - x0, dy = y1 - y0, l = MathHelper.sqrt(dx * dx + dy * dy);
        if (l < 1e-4f) return;
        float nx = -dy / l / 2, ny = dx / l / 2;
        quad(vc, m, cam, on(d, x0 + nx * w0, y0 + ny * w0, off), on(d, x1 + nx * w1, y1 + ny * w1, off), on(d, x1 - nx * w1, y1 - ny * w1, off), on(d, x0 - nx * w0, y0 - ny * w0, off), rgb, a);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Vec3d cam, Vec3d a, Vec3d b, Vec3d c, Vec3d d, int rgb, float al) {
        for (Vec3d p : new Vec3d[] {a, b, c, d})
            vc.vertex(m, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (MathHelper.clamp(al, 0, 1) * 255));
    }

    private static int shade(int rgb, float k) {
        return MathHelper.clamp((int) ((rgb >> 16 & 255) * k), 0, 255) << 16 | MathHelper.clamp((int) ((rgb >> 8 & 255) * k), 0, 255) << 8 | MathHelper.clamp((int) ((rgb & 255) * k), 0, 255);
    }

    private static int mix(int a, int b, float k) {
        if (k <= 0) return a;
        return (int) MathHelper.lerp(k, a >> 16 & 255, b >> 16 & 255) << 16 | (int) MathHelper.lerp(k, a >> 8 & 255, b >> 8 & 255) << 8 | (int) MathHelper.lerp(k, a & 255, b & 255);
    }
}
