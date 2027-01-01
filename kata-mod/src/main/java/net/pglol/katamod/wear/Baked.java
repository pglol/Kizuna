package net.pglol.katamod.wear;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A drawn body made ready to be shown: the skin as it is, and every solid piece's faces laid out on one sheet, with the quads that use them. */
public final class Baked {
    /** How wide the sheet is; it's as tall as it has to be. */
    public static final int SHEET = 256, TALLEST = 1024;
    public final int[] skin, sheet;
    public final int tall;

    /** One box's faces: 4 corners of x y z u v to each, and its normal. */
    public record Mesh(Limb limb, float[] corners, float[] normals, float hang, float hx, float hy, float hz, boolean small, int when) { }

    public final List<Mesh> meshes = new ArrayList<>();
    private int sx, sy, row;

    public Baked(Paint p) {
        skin = p.skin;
        int[] sheet = new int[SHEET * TALLEST];
        for (Box b : p.boxes) {
            float[][] c = b.corners();
            float[] corners = new float[6 * 20], normals = new float[6 * 3];
            int n = 0;
            for (int f = 0; f < 6; f++) {
                int w = b.across(f), h = b.down(f);
                boolean any = false;
                for (int v : b.faces[f]) any |= v != 0;
                if (!any || !room(w, h)) continue;
                for (int j = 0; j < h; j++) System.arraycopy(b.faces[f], j * w, sheet, (sy + j) * SHEET + sx, w);
                float[][] q = new float[4][];
                for (int k = 0; k < 4; k++) q[k] = c[Box.FACE[f][k]];
                float[] nn = normal(q);
                float[][] uv = {{sx, sy}, {sx + w, sy}, {sx + w, sy + h}, {sx, sy + h}};
                for (int k = 0; k < 4; k++) {
                    int i = n * 20 + k * 5;
                    corners[i] = q[k][0];
                    corners[i + 1] = q[k][1];
                    corners[i + 2] = q[k][2];
                    corners[i + 3] = uv[k][0] / SHEET;
                    corners[i + 4] = uv[k][1];
                }
                System.arraycopy(nn, 0, normals, n * 3, 3);
                n++;
                sx += w;
                row = Math.max(row, h);
            }
            if (n > 0) meshes.add(new Mesh(b.limb, Arrays.copyOf(corners, n * 20), Arrays.copyOf(normals, n * 3), b.hang, b.px, b.py, b.pz, b.small, b.when));
        }
        tall = Math.max(16, (sy + row + 15) / 16 * 16);
        this.sheet = Arrays.copyOf(sheet, SHEET * tall);
        for (Mesh m : meshes) for (int i = 4; i < m.corners.length; i += 5) m.corners[i] /= tall;
    }

    private boolean room(int w, int h) {
        if (sx + w > SHEET) {
            sx = 0;
            sy += row;
            row = 0;
        }
        return sy + h <= TALLEST;
    }

    /** Straight out of the box (its corners go round as they're seen from outside, with y down). */
    private static float[] normal(float[][] q) {
        float ax = q[2][0] - q[0][0], ay = q[2][1] - q[0][1], az = q[2][2] - q[0][2], bx = q[3][0] - q[1][0], by = q[3][1] - q[1][1], bz = q[3][2] - q[1][2];
        float x = az * by - ay * bz, y = ax * bz - az * bx, z = ay * bx - ax * by, l = (float) Math.sqrt(x * x + y * y + z * z);
        return l < 1e-6 ? new float[] {0, -1, 0} : new float[] {x / l, y / l, z / l};
    }
}
