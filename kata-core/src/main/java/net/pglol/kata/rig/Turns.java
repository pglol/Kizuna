package net.pglol.kata.rig;

import org.joml.Matrix3f;
import org.joml.Vector3f;

/**
 * A rotation written back as our three angles (pitch, yaw, roll, turned in the order roll, yaw, pitch).
 *
 * The maths library's own version takes the root of 1 - m02 * m02, and with a limb or a body turned
 * square to the side (yaw 90) rounding can make that a hair below nothing: the root is then not a number,
 * and whatever was turned (an arm, the whole body) vanished (CHG-099). Here the yaw is worked out from
 * lengths, which can't go below nothing, and right at 90, where pitch and roll are the same turn, it's
 * all given to the pitch.
 */
public final class Turns {
    private Turns() {}

    public static Vector3f angles(Matrix3f m) {
        double flat = Math.sqrt((double) m.m00 * m.m00 + (double) m.m01 * m.m01);
        float yaw = (float) Math.atan2(-m.m02, flat);
        if (flat < 1e-4) return new Vector3f((float) Math.atan2(-m.m21, m.m11), yaw, 0);
        return new Vector3f((float) Math.atan2(m.m12, m.m22), yaw, (float) Math.atan2(m.m01, m.m00));
    }
}
