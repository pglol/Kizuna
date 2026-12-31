package net.pglol.kata.client;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.List;

/** What Focus draws that isn't a soul (see Souls) or something lying about. Nothing of the game in it: it can be drawn without one. */
final class FocusArt {
    private FocusArt() { }

    private static final int[][] SIDES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

    /** A body cut out flat in one colour: which of the picture is them. (A touch nearer than it is, so it isn't lost in its own surface.) */
    static void cutout(VertexConsumer vc, Matrix4f m, Vec3d eye, List<Hitbox.Box> of, int argb) {
        for (Hitbox.Box b : of) {
            Vec3d x = b.ax().multiply(b.hx() + 0.008), y = b.ay().multiply(b.hy() + 0.008), z = b.az().multiply(b.hz() + 0.008), c = b.c().subtract(eye);
            c = c.multiply(1 - 0.05 / Math.max(0.5, c.length()));
            for (int[] s : SIDES) for (int i : s) {
                int sx = (i & 4) == 0 ? -1 : 1, sy = (i & 2) == 0 ? -1 : 1, sz = (i & 1) == 0 ? -1 : 1;
                vc.vertex(m, (float) (c.x + x.x * sx + y.x * sy + z.x * sz), (float) (c.y + x.y * sx + y.y * sy + z.y * sz), (float) (c.z + x.z * sx + y.z * sy + z.z * sz)).color(argb);
            }
        }
    }
}
