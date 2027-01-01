package net.pglol.katamod.client.story;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Something made of boxes, each side of each painted pixel by pixel: parts that turn about their joints, with boxes on them. Measured in
 * sixteenths of a block: x to its left, y up, z the way it faces. Plain Java (and JOML), so it can be drawn without the game.
 */
final class Boxy {
    /** Pixels to a sixteenth of a block. */
    private static final int FINE = 4;
    static final int TOP = 0, UNDER = 1, FRONT = 2, BACK = 3, LEFT = 4, RIGHT = 5;

    /** The colour (argb; 0: nothing there) of one side of a box, where it is on the part. */
    interface Brush {
        int at(int side, float x, float y, float z);
    }

    static final class Part {
        final Part on;
        /** Its joint, on the part it's on; how it's turned there (degrees: nose down, to its left, over on its right side), and grown. */
        final float x, y, z;
        float pitch, yaw, roll, dx, dy, dz, size = 1;
        boolean gone;
        final List<Box> boxes = new ArrayList<>();
        final Matrix4f now = new Matrix4f();

        private Part(Part on, float x, float y, float z) {
            this.on = on;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        Part turn(float pitch, float yaw, float roll) {
            this.pitch = pitch;
            this.yaw = yaw;
            this.roll = roll;
            return this;
        }
    }

    static final class Box {
        private final float x, y, z, w, h, d;
        private float fx = 1, fy = 1, tx = 1, tz = 1, lx = 1, lz = 1, rise, pitch, yaw, roll;
        final Brush brush;
        /** Four corners to a side: x, y, z, u, v; and each side's own way out. */
        float[] at;
        float[] out;

        private Box(float x, float y, float z, float w, float h, float d, Brush b) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.w = w;
            this.h = h;
            this.d = d;
            brush = b;
        }

        /** Its front end narrower and lower than its back, by these. */
        Box front(float across, float high) {
            fx = across;
            fy = high;
            return this;
        }

        /** Its front end higher up (or, below 0, lower) than its back. */
        Box rise(float by) {
            rise = by;
            return this;
        }

        Box top(float across, float deep) {
            tx = across;
            tz = deep;
            return this;
        }

        Box foot(float across, float deep) {
            lx = across;
            lz = deep;
            return this;
        }

        /** Turned about its own middle (degrees). */
        Box tilt(float pitch, float yaw, float roll) {
            this.pitch = pitch;
            this.yaw = yaw;
            this.roll = roll;
            return this;
        }
    }

    final int wide;
    /** The picture it's all painted on, argb. */
    final int[] sheet;
    final List<Part> parts = new ArrayList<>();
    private int px, py, row;

    Boxy(int wide) {
        this.wide = wide;
        sheet = new int[wide * wide];
    }

    Part part(Part on, float x, float y, float z) {
        Part p = new Part(on, x, y, z);
        parts.add(p);
        return p;
    }

    /** A box on a part: its middle, and how big. */
    static Box box(Part p, float x, float y, float z, float w, float h, float d, Brush b) {
        Box q = new Box(x, y, z, w, h, d, b);
        p.boxes.add(q);
        return q;
    }

    /** Everything painted and measured up: once, when it's all on. */
    Boxy done() {
        for (Part p : parts) for (Box b : p.boxes) paint(b);
        return this;
    }

    private void paint(Box b) {
        b.at = new float[6 * 4 * 5];
        b.out = new float[18];
        Matrix4f m = new Matrix4f().translate(b.x, b.y, b.z).rotate(turn(b.pitch, b.yaw, b.roll));
        for (int s = 0; s < 6; s++) {
            // Along the side's own across and down.
            float across = s < 4 ? b.w : b.d, down = s < 2 ? b.d : b.h;
            int w = Math.max(1, Math.round(across * FINE)), h = Math.max(1, Math.round(down * FINE));
            if (px + w > wide) {
                px = 0;
                py += row;
                row = 0;
            }
            row = Math.max(row, h);
            if (py + h > wide) throw new IllegalStateException("the sheet's full");
            for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
                Vector3f q = on(b, s, (i + .5f) / w, (j + .5f) / h, false);
                sheet[(py + j) * wide + px + i] = b.brush.at(s, q.x + b.x, q.y + b.y, q.z + b.z);
            }
            Vector3f[] c = new Vector3f[4];
            for (int k = 0; k < 4; k++) {
                float u = k == 1 || k == 2 ? 1 : 0, v = k > 1 ? 1 : 0;
                c[k] = m.transformPosition(on(b, s, u, v, true));
                int o = (s * 4 + k) * 5;
                b.at[o] = c[k].x;
                b.at[o + 1] = c[k].y;
                b.at[o + 2] = c[k].z;
                b.at[o + 3] = (px + u * w) / wide;
                b.at[o + 4] = (py + v * h) / wide;
            }
            Vector3f n = new Vector3f(c[2]).sub(c[0]).cross(new Vector3f(c[3]).sub(c[1]));
            if (n.lengthSquared() < 1e-9f) n.set(0, 1, 0);
            n.normalize();
            Vector3f mid = new Vector3f(c[0]).add(c[1]).add(c[2]).add(c[3]).div(4).sub(b.x, b.y, b.z);
            if (n.dot(mid) < 0) n.negate();
            b.out[s * 3] = n.x;
            b.out[s * 3 + 1] = n.y;
            b.out[s * 3 + 2] = n.z;
            px += w;
        }
    }

    /** A place on a side, from the box's middle: across from its left (a flank: from its front), down from its top (the top and underneath: from the front). */
    private static Vector3f on(Box b, int s, float u, float v, boolean shaped) {
        float x = s < 4 ? .5f - u : s == LEFT ? .5f : -.5f, y = s == TOP ? .5f : s == UNDER ? -.5f : .5f - v, z = s < 2 ? .5f - v : s == FRONT ? .5f : s == BACK ? -.5f : .5f - u;
        Vector3f q = new Vector3f(x * b.w, y * b.h, z * b.d);
        if (!shaped) return q;
        float f = z + .5f, t = y + .5f;
        q.x *= (1 + (b.fx - 1) * f) * (b.lx + (b.tx - b.lx) * t);
        q.y = q.y * (1 + (b.fy - 1) * f) + b.rise * f;
        q.z *= b.lz + (b.tz - b.lz) * t;
        return q;
    }

    private static Quaternionf turn(float pitch, float yaw, float roll) {
        return new Quaternionf().rotationYXZ((float) Math.toRadians(yaw), (float) Math.toRadians(pitch), (float) Math.toRadians(roll));
    }

    /** Where every part is, for how they're all turned at the moment. */
    void pose() {
        for (Part p : parts) {
            if (p.on == null) p.now.identity();
            else p.now.set(p.on.now);
            p.now.translate(p.x + p.dx, p.y + p.dy, p.z + p.dz).rotate(turn(p.pitch, p.yaw, p.roll)).scale(p.size);
        }
    }

    static boolean hidden(Part p) {
        for (Part q = p; q != null; q = q.on) if (q.gone) return true;
        return false;
    }

    // ---- colours ----

    /** The same speck in the same place every time, -1 to 1. */
    static float speck(float x, float y, float z, int seed) {
        int h = (int) Math.floor(x * 2) * 374761393 + (int) Math.floor(y * 2) * 668265263 + (int) Math.floor(z * 2) * 1274126177 + seed * 974711;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 1023) / 511.5f - 1;
    }

    static int mix(int a, int b, float k) {
        k = Math.max(0, Math.min(1, k));
        int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * k), g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * k), l = Math.round((a & 255) + ((b & 255) - (a & 255)) * k);
        return 0xFF000000 | r << 16 | g << 8 | l;
    }

    static int lit(int c, float k) {
        return 0xFF000000 | Math.min(255, Math.round((c >> 16 & 255) * k)) << 16 | Math.min(255, Math.round((c >> 8 & 255) * k)) << 8 | Math.min(255, Math.round((c & 255) * k));
    }
}
