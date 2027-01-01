package net.pglol.kata.client;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A body coming together, or coming apart, out of itself: whatever's drawn of it (skin, clothes, armour, what's in its hands) goes through here
 * cut into pieces a pixel of skin across, and each piece has its own way in. They come up out of the ground and round, white hot, and cool as
 * they set; a piece that's home is exactly the body's own, so there's nothing to change over to when it's done.
 */
final class Forming implements VertexConsumerProvider {
    /** How much of the wave a piece takes to come in, and to cool after. */
    private static final float SPAN = 0.36f, COOL = 0.2f, LAST = 0.84f, PIECE = 0.0586f;

    private final VertexConsumerProvider to;
    private final Matrix4f at, back;
    private final float wave;
    private final boolean leaving;

    /** through: 0..1 of the whole of it. ms: stood at the body's feet. */
    Forming(VertexConsumerProvider to, MatrixStack ms, float through, boolean leaving) {
        this.to = to;
        at = new Matrix4f(ms.peek().getPositionMatrix());
        back = new Matrix4f(at).invert();
        this.leaving = leaving;
        wave = (leaving ? 1 - through : through) * (LAST + SPAN + COOL);
    }

    @Override
    public VertexConsumer getBuffer(RenderLayer layer) {
        VertexConsumer vc = to.getBuffer(layer);
        return layer.getDrawMode() == VertexFormat.DrawMode.QUADS && layer.getVertexFormat() == VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL ? new Pieces(vc) : vc;
    }

    private static float noise(int a, int b) {
        int x = a * 0x9E3779B1 ^ b * 0x85EBCA6B;
        x ^= x >>> 15;
        x *= 0xC2B2AE35;
        x ^= x >>> 13;
        return (x & 0xFFFF) / 65535f;
    }

    private final class Pieces implements VertexConsumer {
        final VertexConsumer vc;
        final float[] x = new float[4], y = new float[4], z = new float[4], u = new float[4], v = new float[4];
        final int[] color = new int[4];
        int n, overlay, light, quad;
        final Vector3f p = new Vector3f(), c = new Vector3f();

        Pieces(VertexConsumer vc) {
            this.vc = vc;
        }

        @Override
        public VertexConsumer vertex(float a, float b, float d) {
            back.transformPosition(p.set(a, b, d));
            x[n] = p.x;
            y[n] = p.y;
            z[n] = p.z;
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            color[n] = a << 24 | r << 16 | g << 8 | b;
            return this;
        }

        @Override
        public VertexConsumer texture(float a, float b) {
            u[n] = a;
            v[n] = b;
            return this;
        }

        @Override
        public VertexConsumer overlay(int a, int b) {
            overlay = a | b << 16;
            return this;
        }

        @Override
        public VertexConsumer light(int a, int b) {
            light = a | b << 16;
            return this;
        }

        @Override
        public VertexConsumer normal(float a, float b, float d) {
            if (++n == 4) {
                n = 0;
                cut(a, b, d);
            }
            return this;
        }

        private float across(float[] q, float s, float t) {
            return (q[0] * (1 - s) + q[1] * s) * (1 - t) + (q[3] * (1 - s) + q[2] * s) * t;
        }

        private int many(int a, int b) {
            return MathHelper.clamp(Math.round(MathHelper.sqrt((x[a] - x[b]) * (x[a] - x[b]) + (y[a] - y[b]) * (y[a] - y[b]) + (z[a] - z[b]) * (z[a] - z[b])) / PIECE), 1, 14);
        }

        private void cut(float nx, float ny, float nz) {
            int id = quad++, w = many(0, 1), h = many(1, 2);
            for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) {
                float s0 = i / (float) w, s1 = (i + 1f) / w, t0 = j / (float) h, t1 = (j + 1f) / h;
                piece(id * 196 + i * 14 + j, s0, s1, t0, t1, nx, ny, nz);
            }
        }

        private void piece(int id, float s0, float s1, float t0, float t1, float nx, float ny, float nz) {
            float sm = (s0 + s1) / 2, tm = (t0 + t1) / 2, cx = across(x, sm, tm), cy = across(y, sm, tm), cz = across(z, sm, tm);
            float r1 = noise(id, 1), r2 = noise(id, 2), r3 = noise(id, 3);
            float rad = MathHelper.sqrt(cx * cx + cz * cz), ang = (float) MathHelper.atan2(cz, cx), up = MathHelper.clamp(cy / 1.9f, 0, 1);
            // From the feet up, in two arms winding round; a body that's lying goes all over at once.
            float when = leaving ? 0.16f + 0.3f * up + 0.38f * r1 : 0.05f + 0.6f * up + 0.07f * (1 + MathHelper.sin(ang * 2 - cy * 5)) + 0.05f * r1;
            float k = (wave - when) / SPAN;
            if (k <= 0) return;
            float cool = MathHelper.clamp((k - 1) * SPAN / COOL, 0, 1), on = MathHelper.clamp(k, 0, 1), off = (1 - on) * (1 - on) * (1 - on), size = MathHelper.clamp(on * 2.2f, 0, 1);
            size = size * size * (3 - 2 * size);
            float a = ang, r = rad, hy = cy;
            if (off > 0) {
                if (leaving) { // let go of: up and away on a slow draught
                    a += off * (0.5f + 0.7f * r1);
                    r += off * (0.15f + 0.55f * r2);
                    hy += off * (0.5f + 1.1f * r3);
                } else { // up out of the ground and round
                    a -= off * (2.1f + 0.5f * r1);
                    r += off * (0.28f + 0.45f * r2);
                    hy = Math.max(0.03f + 0.25f * r3, cy - off * (0.5f + 0.55f * r3));
                    hy = MathHelper.lerp(MathHelper.clamp(off * 20, 0, 1), cy, hy);
                }
            }
            float px = off > 0 ? MathHelper.cos(a) * r : cx, pz = off > 0 ? MathHelper.sin(a) * r : cz;
            float turn = off * (1.5f + 3 * r1), tc = MathHelper.cos(turn), ts = MathHelper.sin(turn), tilt = off * 2.2f * (r2 - 0.5f), ic = MathHelper.cos(tilt), is = MathHelper.sin(tilt);
            // White hot on the way, cooling once it's home.
            float hot = on < 1 ? 1 : (1 - cool) * (1 - cool);
            int over = hot > 0.02f ? Math.round(hot * (leaving ? 9 : 15)) | 10 << 16 : overlay;
            int lit = hot > 0.02f ? Math.max(light & 0xFFFF, (int) (hot * 240)) & 0xF0 | light & 0xFFFF0000 : light;
            for (int q = 0; q < 4; q++) {
                float s = q == 0 || q == 3 ? s0 : s1, t = q < 2 ? t0 : t1, dx = across(x, s, t), dy = across(y, s, t), dz = across(z, s, t);
                if (off > 0 || size < 1) {
                    dx = (dx - cx) * size;
                    dy = (dy - cy) * size;
                    dz = (dz - cz) * size;
                    float ex = dx * tc - dz * ts, ez = dx * ts + dz * tc, ey = dy * ic - ex * is;
                    ex = dy * is + ex * ic;
                    dx = px + ex;
                    dy = hy + ey;
                    dz = pz + ez;
                }
                at.transformPosition(c.set(dx, dy, dz));
                vc.vertex(c.x, c.y, c.z).color(color[q]).texture(across(u, s, t), across(v, s, t)).overlay(over).light(lit).normal(nx, ny, nz);
            }
        }
    }

}
