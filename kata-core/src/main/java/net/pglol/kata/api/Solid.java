package net.pglol.kata.api;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Something solid that isn't blocks and can stand any way round (a car, a cart). An entity that is one is stood on, run over,
 * vaulted, slid along and crashed into as if it were part of the street: it only says what pieces it's made of and what
 * being hit does to it; the rest is the core's (see Solids).
 */
public interface Solid {
    /** Its pieces as they stand now, in the world. Asked very often: made once each time it moves. */
    List<Piece> pieces();

    /** A box round all of them. */
    Box bounds();

    /** Somebody at `at`, stood on it (or lying on it): where they are after how it moved this tick. */
    default Vec3d carry(Vec3d at) {
        return at;
    }

    /** How fast the part of it at `at` is going (blocks a tick). */
    default Vec3d going(Vec3d at) {
        return Vec3d.ZERO;
    }

    /** What it's like to the touch: how it sounds stepped on, struck, or crashed into. */
    default BlockState made() {
        return Blocks.IRON_BLOCK.getDefaultState();
    }

    /** Hit (on the server only). */
    default void struck(Hit h) {}

    /** What met it. */
    enum How { BODY, FEET, BLOW }

    /**
     * Something met it: who, where, which way it was going, and how hard on the scale walls take (0.1 a jab, 0.8 a full heavy, 1.8 a
     * body thrown flat out).
     */
    record Hit(Entity by, Vec3d at, Vec3d way, float amount, How how) { }

    /**
     * A box turned about the upright, its top level or sloping from one end to the other. Its own z runs forwards (a yaw's way),
     * its own x to the left of that.
     */
    final class Piece {
        /** The middle of it, half its width and half its length, its underside, and its top at the front end and at the back. */
        public final double x, z, hx, hz, low, front, back, sin, cos;

        public Piece(double x, double z, double hx, double hz, double low, double front, double back, float yaw) {
            this(x, z, hx, hz, low, front, back, Math.sin(Math.toRadians(yaw)), Math.cos(Math.toRadians(yaw)));
        }

        public Piece(double x, double z, double hx, double hz, double low, double front, double back, double sin, double cos) {
            this.x = x;
            this.z = z;
            this.hx = hx;
            this.hz = hz;
            this.low = low;
            this.front = front;
            this.back = back;
            this.sin = sin;
            this.cos = cos;
        }

        /** A place in the world as the piece has it: to its left, and forwards. */
        public double left(double wx, double wz) {
            return (wx - x) * cos + (wz - z) * sin;
        }

        public double ahead(double wx, double wz) {
            return (wz - z) * cos - (wx - x) * sin;
        }

        /** How much its top rises over a block forwards. */
        public double slope() {
            return (front - back) / (2 * hz);
        }

        /** Its top, that far forwards. */
        public double top(double ahead) {
            double k = Math.max(-1, Math.min(1, ahead / hz));
            return (front + back) / 2 + (front - back) / 2 * k;
        }

        /** The highest of its top under something square to the world, half as wide as (ax, az), at (wx, wz). */
        public double top(double wx, double wz, double ax, double az) {
            if (front == back) return front;
            double l = ahead(wx, wz), r = ax * Math.abs(sin) + az * Math.abs(cos);
            return Math.max(top(l - r), top(l + r));
        }

        /**
         * How far something square to the world (half as wide as ax, az) at (wx, wz) is into it, seen from above: 0 or less, not at all.
         * `out` (if given): the shortest way out of it, x and z.
         */
        public double into(double wx, double wz, double ax, double az, double[] out) {
            double dx = wx - x, dz = wz - z, ac = Math.abs(cos), as = Math.abs(sin);
            double d = ax + hx * ac + hz * as - Math.abs(dx);
            if (d <= 0) return d;
            int way = 0;
            double e = az + hx * as + hz * ac - Math.abs(dz);
            if (e <= 0) return e;
            if (e < d) { d = e; way = 1; }
            double l = left(wx, wz), f = ahead(wx, wz);
            e = hx + ax * ac + az * as - Math.abs(l);
            if (e <= 0) return e;
            if (e < d) { d = e; way = 2; }
            e = hz + ax * as + az * ac - Math.abs(f);
            if (e <= 0) return e;
            if (e < d) { d = e; way = 3; }
            if (out != null) {
                double s = switch (way) { case 0 -> dx; case 1 -> dz; case 2 -> l; default -> f; } < 0 ? -1 : 1;
                out[0] = switch (way) { case 0 -> s; case 1 -> 0; case 2 -> s * cos; default -> -s * sin; };
                out[1] = switch (way) { case 0 -> 0; case 1 -> s; case 2 -> s * sin; default -> s * cos; };
            }
            return d;
        }

        /** Whether that box has any of it inside. */
        public boolean meets(Box b) {
            double ax = b.getLengthX() / 2, az = b.getLengthZ() / 2, wx = b.minX + ax, wz = b.minZ + az;
            return b.maxY > low + 1e-6 && b.minY < Math.max(front, back) - 1e-6 && into(wx, wz, ax, az, null) > 1e-6 && b.minY < top(wx, wz, ax, az) - 1e-6;
        }
    }
}
