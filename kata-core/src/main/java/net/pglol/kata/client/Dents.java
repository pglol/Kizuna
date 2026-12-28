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
 * its edge, thick slabs of it broken loose and tipped up round the pit, their sides hatched in ink. A big one is
 * dark inside with the force of the blow still burning in it, and throws up jagged white spikes and flat chips as
 * it opens. The bowl really goes in: its faces are laid on the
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
        float[] ang, rim, mid, low;
        List<Slab> slabs = new ArrayList<>();
        /** Thrown up as it opens: {angle, how far out, reach, width, lean, a number of its own}. */
        List<float[]> spikes = new ArrayList<>();
        /** Chips off it: {out x, y, up (blocks a second), size, turn, a number of its own}. */
        List<float[]> chips = new ArrayList<>();
        List<float[][]> cracks = new ArrayList<>();
    }

    /** A piece of the surface broken loose: its shape there (the first two corners on the pit's side, the rest away from it), how thick, how far it's tipped up. */
    private static final class Slab {
        float[][] p;
        float thick, tip, tone, wait;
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
        float turn = r.nextFloat() * 6.28f;
        for (int i = 0; i < k; i++) {
            d.ang[i] = turn + (i + (r.nextFloat() - 0.5f) * 0.55f) * MathHelper.TAU / k;
            d.rim[i] = reach(w, d, d.ang[i], size * (i % 2 == 0 ? 0.62f : 0.46f) * (0.85f + 0.3f * r.nextFloat()));
            d.mid[i] = 0.56f + 0.2f * r.nextFloat();
            d.low[i] = 0.2f + 0.16f * r.nextFloat();
        }
        if (!hole && size > 0.45f) slabs(w, d, r);
        if (!hole && size > 0.75f) {
            int many = 5 + Math.round(5 * size);
            for (int i = 0; i < many; i++) d.spikes.add(new float[] {turn + (i + 0.7f * r.nextFloat()) * MathHelper.TAU / many, size * (0.42f + 0.3f * r.nextFloat()),
                size * (0.7f + 1.5f * r.nextFloat() * r.nextFloat()), size * (0.2f + 0.16f * r.nextFloat()), 0.25f + 0.55f * r.nextFloat(), r.nextFloat()});
        }
        if (!hole && size > 0.3f) for (int i = 0, many = Math.round(4 + 9 * size); i < many; i++) {
            float a = r.nextFloat() * MathHelper.TAU, go = 0.8f + 2.4f * r.nextFloat() * size;
            d.chips.add(new float[] {MathHelper.cos(a) * go, MathHelper.sin(a) * go, 2.2f + 3.6f * r.nextFloat() * size, (0.05f + 0.09f * r.nextFloat()) * Math.min(1.1f, 0.4f + size), r.nextFloat() * 6.28f, r.nextFloat()});
        }
        int lines = 4 + Math.round(6 * size);
        for (int i = 0; i < lines; i++) {
            float a = turn + (i + 0.25f + 0.5f * r.nextFloat()) * MathHelper.TAU / lines;
            float from = hole ? 0.45f / Math.max(Math.abs(MathHelper.cos(a)), Math.abs(MathHelper.sin(a))) : size * 0.42f;
            line(w, d, r, a, from, size * (1.0f + 1.5f * r.nextFloat() * r.nextFloat() + 0.25f), 0.018f + 0.03f * size, 0);
        }
        return d;
    }

    /** The surface round the pit in thick loose pieces, one after another round it, each its own width, reach and tilt. */
    private static void slabs(World w, Dent d, Random r) {
        int k = d.ang.length;
        for (int i = 0; i < k; ) {
            int wide = Math.min(k - i, r.nextFloat() < 0.25f ? 3 : r.nextFloat() < 0.75f ? 2 : 1), a = i, b = (i + wide) % k;
            i += wide;
            float a0 = d.ang[a], a1 = d.ang[b];
            while (a1 < a0) a1 += MathHelper.TAU;
            if (a1 - a0 > 2 || a1 - a0 < 0.12f) continue;
            float gap = 0.035f + 0.03f * r.nextFloat(), am = (a0 + a1) / 2;
            float r0 = d.rim[a] * 0.93f, r1 = d.rim[b] * 0.93f, far = d.size * (0.26f + 0.34f * r.nextFloat());
            float o1 = clear(w, d, a1 - gap * 2, r1, r1 + far * (0.7f + 0.5f * r.nextFloat())), om = clear(w, d, am, (r0 + r1) / 2, (r0 + r1) / 2 + far * (1 + 0.35f * r.nextFloat())),
                o0 = clear(w, d, a0 + gap * 2, r0, r0 + far * (0.7f + 0.5f * r.nextFloat()));
            if (Math.min(o0, o1) < 0.12f * d.size || om < 0.12f * d.size) continue; // (no room for it: an edge, a corner)
            Slab q = new Slab();
            q.p = new float[][] {at(a0 + gap, r0), at(a1 - gap, r1), at(a1 - gap * 2, r1 + o1), at(am + (r.nextFloat() - 0.5f) * 0.1f, (r0 + r1) / 2 + om), at(a0 + gap * 2, r0 + o0)};
            q.thick = (0.12f + 0.1f * r.nextFloat()) * Math.min(1.25f, d.size) + 0.02f;
            q.tip = 0.22f + 0.5f * r.nextFloat() * r.nextFloat() + 0.12f * Math.min(1, d.size);
            q.tone = 0.94f + 0.14f * r.nextFloat();
            q.wait = 0.03f * r.nextFloat();
            d.slabs.add(q);
        }
    }

    private static float[] at(float a, float r) {
        return new float[] {MathHelper.cos(a) * r, MathHelper.sin(a) * r};
    }

    /** How much bare surface there is that way between from and to. */
    private static float clear(World w, Dent d, float a, float from, float to) {
        float got = 0;
        for (float q = from; q <= to; q += 0.05f) {
            if (!open(w, d, MathHelper.cos(a) * q, MathHelper.sin(a) * q)) return got;
            got = q - from;
        }
        return to - from;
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
    static int colour(World w, BlockState st, BlockPos at, Direction face) {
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
        if (d.size > 0.8f) burn(vc, m, d, cam, eu, ev, h, off * 1.8, deep, s);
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
        for (Slab q : d.slabs) slab(vc, m, d, q, cam, s, fade, lit, ink, off);
        spikes(vc, m, d, cam, s, lit);
        chips(vc, m, d, cam, s, lit, ink);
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

    /** What the shaded side of broken stone goes to: its own colour gone cold and violet, as it's painted. */
    private static int shadow(int rgb, float k) {
        return mix(shade(rgb, k), shade(0x4A4270, Math.min(1.2f, k * 1.7f)), 0.45f);
    }

    /** One loose piece: tipped up on its far edge, pale on top with a hard band of shade, its broken sides dark and hatched, ink round all of it. */
    private static void slab(VertexConsumer vc, Matrix4f m, Dent d, Slab q, Vec3d cam, float s, float fade, float lit, int ink, double off) {
        float t = MathHelper.clamp((s - q.wait) / 0.11f, 0, 1), up = t < 1 ? 1.35f * (1 - (1 - t) * (1 - t)) : 1 + 0.35f * (float) Math.exp(-(s - q.wait - 0.11f) * 13) * MathHelper.cos((s - q.wait - 0.11f) * 26);
        up = Math.max(d.from, up) * smooth(fade); // (at the end it settles back in)
        float tip = q.tip * up;
        if (tip < 0.01f) return;
        // Its far edge is what it turns on.
        float[] h0 = q.p[4], h1 = q.p[2];
        float ex = h1[0] - h0[0], ey = h1[1] - h0[1], el = MathHelper.sqrt(ex * ex + ey * ey);
        if (el < 1e-4f) return;
        ex /= el;
        ey /= el;
        float cs = MathHelper.cos(tip), sn = MathHelper.sin(tip);
        int n = q.p.length;
        Vec3d[] top = new Vec3d[n], low = new Vec3d[n];
        for (int i = 0; i < n; i++) {
            float x = q.p[i][0] - h0[0], y = q.p[i][1] - h0[1], al = x * ex + y * ey, in = x * -ey + y * ex;
            float side = Math.signum((q.p[0][0] - h0[0]) * -ey + (q.p[0][1] - h0[1]) * ex), deep = Math.max(0, in * side); // (what lies past the edge stays down)
            float ax = h0[0] + ex * al, ay = h0[1] + ey * al, k = in * side > 0 ? cs : 1;
            top[i] = on(d, ax - ey * in * k, ay + ex * in * k, off * 1.4 + deep * sn);
            double th = q.thick * Math.min(1, deep / 0.05f);
            low[i] = on(d, ax - ey * in * k + -ey * side * sn * th, ay + ex * in * k + ex * side * sn * th, Math.max(off * 1.2, off * 1.4 + deep * sn - cs * th));
        }
        // Under it, the dark it came out of.
        quad(vc, m, cam, on(d, q.p[0][0], q.p[0][1], off * 1.3), on(d, q.p[1][0], q.p[1][1], off * 1.3), on(d, h1[0], h1[1], off * 1.3), on(d, h0[0], h0[1], off * 1.3), shade(ink, 0.9f), fade);
        Vec3d up3 = top[1].subtract(top[0]).crossProduct(top[4].subtract(top[0]));
        float tn = tone(up3, d.n);
        int pale = mix(shade(d.rgb, (1.12f + 0.34f * tn) * q.tone * lit), shade(0xFFF6F0, lit), 0.16f + 0.12f * tn), dim = shadow(d.rgb, 0.62f * lit);
        Vec3d mid0 = top[0].lerp(top[4], 0.62), mid1 = top[1].lerp(top[2], 0.38 + 0.3 * (q.tone - 0.94) / 0.14);
        quad(vc, m, cam, top[0], top[1], mid1, mid0, pale, fade);
        quad(vc, m, cam, mid0, mid1, top[2], top[4], dim, fade);
        quad(vc, m, cam, top[4], top[2], top[3], top[3], dim, fade);
        for (int i : new int[] {4, 0, 1}) { // its sides: the broken face over the pit, and the two that run out from it
            int j = (i + 1) % n;
            quad(vc, m, cam, low[i], low[j], top[j], top[i], shadow(d.rgb, (i == 0 ? 0.5f : 0.38f) * lit), fade);
            double len = top[i].distanceTo(top[j]);
            int lines = Math.min(9, (int) (len / 0.055));
            for (int l = 1; l < lines; l++) { // hatched
                double u = (l + 0.35 * Math.sin(l * 7.3 + q.tone * 90)) / lines, dn = 0.35 + 0.55 * Math.abs(Math.sin(l * 3.1 + q.tip * 40));
                Vec3d a = top[i].lerp(top[j], u), b = low[i].lerp(low[j], u + 0.03);
                line3(vc, m, cam, b, b.lerp(a, dn), 0.011f, 0.002f, ink, 0.85f * fade);
            }
        }
        float edge = 0.012f + 0.009f * Math.min(1.4f, d.size);
        for (int i = 0; i < n; i++) line3(vc, m, cam, top[i], top[(i + 1) % n], edge, edge, ink, fade);
        line3(vc, m, cam, low[0], low[1], edge, edge, ink, fade);
        line3(vc, m, cam, low[0], top[0], edge, edge * 0.8f, ink, fade);
        line3(vc, m, cam, low[1], top[1], edge, edge * 0.8f, ink, fade);
        // A short scratch or two on the pale of it.
        Vec3d c = mid0.lerp(top[0], 0.4), e = mid1.lerp(top[1], 0.3);
        line3(vc, m, cam, c.lerp(e, 0.3), c.lerp(e, 0.52), 0.002f, 0.012f, ink, 0.6f * fade);
    }

    /** The blow still burning in the bottom of a big one: tongues of it wound round the dark, licking up the sides and gone. */
    private static void burn(VertexConsumer vc, Matrix4f m, Dent d, Vec3d cam, double eu, double ev, double h, double off, float deep, float s) {
        float life = 1.5f, k = 1 - s / life;
        if (k <= 0) return;
        float beat = (int) (s * 12) / 12f; // (drawn on twos)
        for (int lay = 0; lay < 2; lay++) for (int i = 0; i < 7; i++) {
            float a = i * MathHelper.TAU / 7 + beat * 2.6f + d.ang[0], reach = d.size * (0.17f + 0.13f * Math.abs(MathHelper.sin(i * 2.4f + beat * 9))) * Math.min(1, k * 1.7f);
            float[] was = null;
            float wasW = 0;
            for (int q = 0; q <= 5; q++) {
                float u = q / 5f, r = d.size * 0.05f + reach * u, b = a - u * 1.5f - 0.25f * MathHelper.sin(q * 2.1f + i + beat * 14);
                float[] p = seen(d, new float[] {MathHelper.cos(b) * r, MathHelper.sin(b) * r, deep * (1 - 0.5f * u)}, eu, ev, h);
                float wd = d.size * (lay == 0 ? 0.1f : 0.045f) * (1 - u) * (0.35f + 0.65f * k);
                if (was != null) stroke(vc, m, d, cam, was[0], was[1], p[0], p[1], wasW, wd, off + lay * 0.0004, lay == 0 ? 0xE4163F : 0xFFB9A8, 1);
                was = p;
                wasW = wd;
            }
        }
    }

    /** Force bursting out between the slabs as it opens: jagged white spikes, a cold edge to them, up in a frame or two and gone. */
    private static void spikes(VertexConsumer vc, Matrix4f m, Dent d, Vec3d cam, float s, float lit) {
        float t = s / 0.34f;
        if (t >= 1 || d.from > 0.75f) return;
        float grow = 1 - (float) Math.pow(1 - Math.min(1, t * 3.2f), 3), thin = 1 - t * t;
        int beat = (int) (s * 24);
        for (float[] q : d.spikes) for (int lay = 0; lay < 2; lay++) {
            float cx = MathHelper.cos(q[0]), cy = MathHelper.sin(q[0]);
            Vec3d base = on(d, cx * q[1], cy * q[1], 0.02), way = d.u.multiply(cx * q[4]).add(d.v.multiply(cy * q[4])).add(d.n);
            Vec3d side = way.crossProduct(base.subtract(cam)).normalize(), was = base;
            float wasW = q[3] * thin * (lay == 0 ? 1.7f : 1);
            for (int i = 1; i <= 5; i++) {
                float u = i / 5f, jag = i == 5 ? 0 : (i % 2 == 0 ? 1 : -1) * q[2] * 0.045f * (0.5f + (float) Math.abs(Math.sin(q[5] * 40 + i * 5 + beat * 2)));
                Vec3d p = base.add(way.multiply(q[2] * grow * u + (lay == 0 ? 0.03 : 0))).add(side.multiply(jag));
                float wd = q[3] * thin * (1 - u) * (lay == 0 ? 1.7f : 1);
                Vec3d a = side.multiply(wasW / 2), b = side.multiply(wd / 2), near = cam.subtract(p).normalize().multiply(lay * 0.02);
                quad(vc, m, cam, was.add(a).add(near), p.add(b).add(near), p.subtract(b).add(near), was.subtract(a).add(near), lay == 0 ? 0x7F78C8 : 0xFFFFFF, 1);
                was = p;
                wasW = wd;
            }
        }
    }

    /** Flat chips of it knocked loose: up, over and down again, turning, drawn like the slabs are. */
    private static void chips(VertexConsumer vc, Matrix4f m, Dent d, Vec3d cam, float s, float lit, int ink) {
        if (s > 1.1f || d.from > 0.75f) return;
        for (float[] q : d.chips) {
            double x = q[0] * s, y = q[1] * s, out = q[2] * s;
            Vec3d c = on(d, x * 0.8 + q[0] * 0.12, y * 0.8 + q[1] * 0.12, 0.05 + (d.n.y > 0.5 ? out : out * 0.6)).add(0, -8.5 * s * s, 0);
            if (d.n.y > 0.5 && c.y < d.c.y) continue; // (down again: gone into the rest of it)
            double a = q[4] + s * (5 + 7 * q[5]), b = q[4] * 2 + s * 6;
            Vec3d u = new Vec3d(Math.cos(a), Math.sin(a) * Math.sin(b), Math.sin(a) * Math.cos(b)), v = u.crossProduct(new Vec3d(Math.sin(b), Math.cos(b), 0.3)).normalize();
            float z = q[3] * MathHelper.clamp((1.1f - s) / 0.3f, 0, 1);
            Vec3d[] p = {c.add(u.multiply(z)), c.add(v.multiply(z * 0.75)), c.subtract(u.multiply(z * 0.8)), c.subtract(v.multiply(z * 0.55)).add(u.multiply(z * 0.2))};
            float t = tone(u.crossProduct(v), cam.subtract(c).normalize());
            quad(vc, m, cam, p[0], p[1], p[2], p[3], t > 0.5f ? mix(shade(d.rgb, 1.25f * lit), shade(0xFFF6F0, lit), 0.2f) : shadow(d.rgb, 0.55f * lit), 1);
            for (int i = 0; i < 4; i++) line3(vc, m, cam, p[i], p[(i + 1) % 4], 0.012f, 0.012f, ink, 1);
        }
    }

    private static float smooth(float x) {
        return x * x * (3 - 2 * x);
    }

    /** A line of ink between two places, turned to face whoever's looking, just in front of what it's drawn on. */
    private static void line3(VertexConsumer vc, Matrix4f m, Vec3d cam, Vec3d a, Vec3d b, float wa, float wb, int rgb, float al) {
        Vec3d s = b.subtract(a).crossProduct(a.subtract(cam));
        if (s.lengthSquared() < 1e-10) return;
        s = s.normalize().multiply(0.5);
        Vec3d na = cam.subtract(a).normalize().multiply(0.008), nb = cam.subtract(b).normalize().multiply(0.008);
        a = a.add(na);
        b = b.add(nb);
        quad(vc, m, cam, a.add(s.multiply(wa)), b.add(s.multiply(wb)), b.subtract(s.multiply(wb)), a.subtract(s.multiply(wa)), rgb, al);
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
        float k = 0.4f + 0.55f * t - 0.95f * deep + vary;
        int rgb = mix(t > 0.9f && k > 0.5f ? shade(d.rgb, k * lit) : shadow(d.rgb, Math.max(0.05f, k) * lit), 0xFFFDF4, white);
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
