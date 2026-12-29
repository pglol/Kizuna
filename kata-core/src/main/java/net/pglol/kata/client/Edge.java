package net.pglol.kata.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A drawn outline round a body or a limb, as a cel has: the shape swollen a little along every face and only the far side
 * of it drawn, so it shows as a line round the edge and never over the body itself. It takes whatever is given it to draw
 * (a limb, the whole model, bent by the rig), so the line bends with it. The line can wobble like one drawn again every
 * few frames, be dragged out behind a movement, or climb the body from the feet.
 */
public final class Edge implements VertexConsumer {
    /** What a strike's line looks like: none (the old glow), ink, a flash, a smear. */
    static final int GLOW = 0, INK = 1, FLASH = 2, SMEAR = 3;
    static final String[] LINES = {"glow", "ink", "flash", "smear"};
    static int line = FLASH;

    private record Quad(Vector3f[] p, Vector3f n) { }

    private final List<Quad> quads = new ArrayList<>();
    private final Vector3f[] four = new Vector3f[4];
    private int at;

    /** Draw something (its quads are taken from it, not drawn) and put a line round it: wide in blocks. */
    public static void round(VertexConsumerProvider vcp, float wide, int argb, float wobble, Vector3f drag, float from, float to, Consumer<VertexConsumer> draw) {
        Edge e = new Edge();
        draw.accept(e);
        e.out(vcp.getBuffer(RenderLayer.getDebugQuads()), wide, argb, wobble, drag, from, to);
    }

    public static void round(VertexConsumerProvider vcp, float wide, int argb, float wobble, Vector3f drag, Consumer<VertexConsumer> draw) {
        round(vcp, wide, argb, wobble, drag, Float.NaN, Float.NaN, draw);
    }

    @Override
    public void vertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        four[at++] = new Vector3f(x, y, z);
        if (at < 4) return;
        at = 0;
        Vector3f n = new Vector3f(nx, ny, nz);
        if (n.lengthSquared() > 1e-8f) quads.add(new Quad(four.clone(), n.normalize()));
    }

    private static long key(Vector3f p) {
        return (Math.round(p.x * 2000) & 0x1FFFFFL) << 42 | (Math.round(p.y * 2000) & 0x1FFFFFL) << 21 | Math.round(p.z * 2000) & 0x1FFFFFL;
    }

    private void out(VertexConsumer vc, float wide, int argb, float wobble, Vector3f drag, float from, float to) {
        // Each corner pushed out along all the faces that meet there (so the swollen shape stays shut).
        Map<Long, List<Vector3f>> faces = new HashMap<>();
        for (Quad q : quads) for (Vector3f p : q.p) {
            List<Vector3f> l = faces.computeIfAbsent(key(p), k -> new ArrayList<>(3));
            boolean had = false;
            for (Vector3f o : l) had |= o.dot(q.n) > 0.85f;
            if (!had) l.add(q.n);
        }
        long beat = System.nanoTime() / 83_000_000L; // (drawn again twelve times a second)
        Map<Long, Vector3f> pushed = new HashMap<>();
        for (Quad q : quads) for (Vector3f p : q.p) pushed.computeIfAbsent(key(p), k -> {
            Vector3f d = new Vector3f();
            for (Vector3f n : faces.get(k)) d.add(n);
            float r = noise(k * 31 + beat), w = wide * (1 + wobble * (r * 2 - 1));
            Vector3f o = new Vector3f(p).add(d.mul(w));
            if (drag != null) {
                float back = -d.dot(drag);
                if (back > 0) o.add(new Vector3f(drag).mul(-(0.35f + 0.65f * noise(k * 17 + beat))));
            }
            return o;
        });
        int a = argb >>> 24, rgb = argb & 0xFFFFFF;
        for (Quad q : quads) {
            Vector3f[] o = new Vector3f[4];
            Vector3f mid = new Vector3f();
            for (int i = 0; i < 4; i++) mid.add(o[i] = pushed.get(key(q.p[i])));
            mid.mul(0.25f);
            if (mid.dot(q.n) <= 0) continue; // (facing us: that's the body's own, not its line)
            for (Vector3f v : o) {
                float k = 1;
                if (!Float.isNaN(from)) k = MathHelper.clamp((v.y - from) / 0.12f, 0, 1) * MathHelper.clamp((to - v.y) / 0.12f, 0, 1);
                vc.vertex(v.x, v.y, v.z).color((int) (a * k) << 24 | rgb);
            }
        }
    }

    private static float noise(long k) {
        k = (k ^ k >>> 30) * 0xBF58476D1CE4E5B9L;
        k = (k ^ k >>> 27) * 0x94D049BB133111EBL;
        return ((k ^ k >>> 31) & 0xFFFF) / 65535f;
    }

    /** Just one limb. */
    static Consumer<VertexConsumer> limb(ModelPart part, MatrixStack ms) {
        return vc -> part.render(ms, vc, 0xF000F0, OverlayTexture.DEFAULT_UV, -1);
    }

    @Override
    public VertexConsumer vertex(float x, float y, float z) {
        return this;
    }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) {
        return this;
    }

    @Override
    public VertexConsumer texture(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer overlay(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer light(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        return this;
    }
}
