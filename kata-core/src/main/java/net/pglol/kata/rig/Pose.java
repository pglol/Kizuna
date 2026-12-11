package net.pglol.kata.rig;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A pose: for each bone, a rotation in degrees (pitch about X, yaw about Y, roll about Z), added on
 * top of whatever Minecraft is already doing (walking, swinging). Elbows and knees use pitch as their
 * bend. Shared by client and server (the server will use the same numbers for hitboxes).
 */
public final class Pose {
    public static final int PITCH = 0, YAW = 1, ROLL = 2;
    private final float[][] deg = new float[Bone.values().length][3];
    /** The whole body's offset in model pixels: x sideways, y down, z back. */
    public final float[] offset = new float[3];
    /** True when this pose drives the walk cycle itself (Minecraft's stick-leg swing is taken out). */
    public boolean gait;
    /** How much the head turns over with the body (0: it keeps its own look, 1: a flip or roll carries it round). */
    public float headFollow;

    public float get(Bone b, int axis) {
        return deg[b.ordinal()][axis];
    }

    public Pose set(Bone b, int axis, float degrees) {
        deg[b.ordinal()][axis] = degrees;
        return this;
    }

    public Pose set(Bone b, float pitch, float yaw, float roll) {
        float[] d = deg[b.ordinal()];
        d[0] = pitch;
        d[1] = yaw;
        d[2] = roll;
        return this;
    }

    public float rad(Bone b, int axis) {
        return (float) Math.toRadians(deg[b.ordinal()][axis]);
    }

    public boolean shifted() {
        return offset[0] != 0 || offset[1] != 0 || offset[2] != 0 || moves(Bone.ROOT);
    }

    public boolean moves(Bone b) {
        float[] d = deg[b.ordinal()];
        return d[0] != 0 || d[1] != 0 || d[2] != 0;
    }

    public void clear() {
        for (float[] d : deg) java.util.Arrays.fill(d, 0);
        java.util.Arrays.fill(offset, 0);
        gait = false;
        headFollow = 0;
    }

    public Pose copy() {
        Pose p = new Pose();
        for (int i = 0; i < deg.length; i++) System.arraycopy(deg[i], 0, p.deg[i], 0, 3);
        System.arraycopy(offset, 0, p.offset, 0, 3);
        p.gait = gait;
        p.headFollow = headFollow;
        return p;
    }

    /** In place: this pose eased back towards before, keeping t (0..1) of what changed since. */
    public void keep(Pose before, float t) {
        for (int i = 0; i < deg.length; i++) blend(before.deg[i], deg[i], t, HINGE[i], deg[i]);
        for (int k = 0; k < 3; k++) offset[k] = before.offset[k] + (offset[k] - before.offset[k]) * t;
        headFollow = before.headFollow + (headFollow - before.headFollow) * t;
    }

    /** Blends a towards b by t (0..1), each bone as one rotation the short way round (CHG-003). */
    public static Pose lerp(Pose a, Pose b, float t) {
        Pose p = new Pose();
        for (int i = 0; i < p.deg.length; i++) blend(a.deg[i], b.deg[i], t, HINGE[i], p.deg[i]);
        for (int k = 0; k < 3; k++) p.offset[k] = a.offset[k] + (b.offset[k] - a.offset[k]) * t;
        p.gait = t < 0.5f ? a.gait : b.gait;
        p.headFollow = a.headFollow + (b.headFollow - a.headFollow) * t;
        return p;
    }

    /** Elbows and knees only bend one way: they're just their bend, blended as a number. */
    private static final boolean[] HINGE = new boolean[Bone.values().length];
    static {
        HINGE[Bone.RIGHT_FOREARM.ordinal()] = HINGE[Bone.LEFT_FOREARM.ordinal()] = true;
        HINGE[Bone.RIGHT_SHIN.ordinal()] = HINGE[Bone.LEFT_SHIN.ordinal()] = true;
    }

    /**
     * One bone part way (t) from a to b, into out (which may be a or b). A bone's three angles are one
     * rotation, and the same rotation can be written two ways; blending the numbers between two ways
     * swings the limb through its other side. So the bone turns as one rotation, the short way round,
     * and is written back as the angles nearest to where the numbers alone would have put it (no 360s
     * added or lost), so the layers after it read on smoothly. At either end it's exactly that end.
     */
    private static void blend(float[] a, float[] b, float t, boolean hinge, float[] out) {
        float np = a[0] + (b[0] - a[0]) * t, ny = a[1] + (b[1] - a[1]) * t, nr = a[2] + (b[2] - a[2]) * t;
        if (hinge || t <= 0 || t >= 1 || (a[0] == b[0] && a[1] == b[1] && a[2] == b[2])) {
            if (t <= 0) {
                np = a[0];
                ny = a[1];
                nr = a[2];
            } else if (t >= 1) {
                np = b[0];
                ny = b[1];
                nr = b[2];
            }
            out[0] = np;
            out[1] = ny;
            out[2] = nr;
            return;
        }
        Quaternionf qa = rot(a), qb = rot(b);
        if (qa.dot(qb) < 0) qb.mul(-1); // the short way round
        Vector3f e = new Matrix3f().set(qa.slerp(qb, t)).getEulerAnglesZYX(new Vector3f());
        float pd = (float) Math.toDegrees(e.x), yd = (float) Math.toDegrees(e.y), rd = (float) Math.toDegrees(e.z);
        float ap = pd + 180, ay = 180 - yd, ar = rd + 180; // the other way of writing the same turn
        if (Math.abs(wrap(ap - np)) + Math.abs(wrap(ay - ny)) + Math.abs(wrap(ar - nr))
            < Math.abs(wrap(pd - np)) + Math.abs(wrap(yd - ny)) + Math.abs(wrap(rd - nr))) {
            pd = ap;
            yd = ay;
            rd = ar;
        }
        out[0] = np + wrap(pd - np);
        out[1] = ny + wrap(yd - ny);
        out[2] = nr + wrap(rd - nr);
    }

    /** The rotation a bone's angles stand for (the order the model is drawn in: roll, yaw, pitch). */
    private static Quaternionf rot(float[] d) {
        return new Quaternionf().rotationZYX((float) Math.toRadians(d[2]), (float) Math.toRadians(d[1]), (float) Math.toRadians(d[0]));
    }

    /** An angle brought into -180..180. */
    private static float wrap(float deg) {
        deg %= 360;
        if (deg >= 180) deg -= 360;
        if (deg < -180) deg += 360;
        return deg;
    }
}
