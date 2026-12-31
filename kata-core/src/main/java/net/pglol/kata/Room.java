package net.pglol.kata;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Whoever's in the way is gone round: someone standing there, someone coming the other way, a body on the ground. A person walks at
 * where they're going and gives anyone on that line their own room, on whichever side there's less to go round (nothing in it: the
 * left, so two who meet both know which), as long as there's somewhere to put a foot there.
 */
public final class Room {
    private Room() {}

    /** How far ahead they look, and how much room somebody standing and a part of somebody lying are given (blocks, middle to middle). */
    private static final double AHEAD = 2.6, STANDING = 0.85, LYING = 0.62;

    private record Fallen(World in, double[] at, int first, int last) {}

    /** Bodies on the ground, by whose they are: their head, hips and feet (x, y, z of each). */
    private static final Map<Integer, Fallen> FALLEN = new HashMap<>();
    /** How long a body's there to be gone round, and how long word of a living one holds (ticks). */
    private static final int LIES = 290, WORD = 40;

    /** As the game that's working its fall out tells it (see KataNet.Corpse). */
    static void fell(World w, int whose, double ax, double ay, double az, short[] p) {
        if (w.getServer() == null || p.length < 45) return;
        int now = w.getServer().getTicks();
        double[] at = new double[12];
        int[] of = {2, 0, 11, 14}; // (Ragdoll's points: head, hips, feet)
        for (int i = 0; i < 4; i++) for (int k = 0; k < 3; k++) at[i * 3 + k] = p[of[i] * 3 + k] / 256.0 + (k == 0 ? ax : k == 1 ? ay : az);
        FALLEN.values().removeIf(f -> now - f.first > LIES * 4 || now < f.first);
        Fallen was = FALLEN.get(whose);
        FALLEN.put(whose, new Fallen(w, at, was == null || was.in != w || now - was.last > LIES ? now : was.first, now));
    }

    private static final class Block {
        double near = 9, left = 9, right = -9; // (across the way they're going: + to the right)
        boolean stands;
    }

    private static void part(Block b, Vec3d me, Vec3d n, double x, double y, double z, double r) {
        if (Math.abs(y - me.y) > 1.3) return;
        double dx = x - me.x, dz = z - me.z, on = dx * n.x + dz * n.z, across = dz * n.x - dx * n.z;
        if (on < -r * 0.6 || on > AHEAD + r) return;
        b.near = Math.min(b.near, on);
        b.left = Math.min(b.left, across - r);
        b.right = Math.max(b.right, across + r);
    }

    /** The way to go this tick (flat, one long) for someone who'd go n, with so far left to go. */
    static Vec3d round(Dummy d, Vec3d n, double left) {
        World w = d.getWorld();
        if (w.getServer() == null || left < 0.05) return n;
        int now = w.getServer().getTicks();
        Vec3d me = d.getPos();
        List<Block> all = new ArrayList<>();
        for (Entity e : w.getOtherEntities(d, d.getBoundingBox().expand(AHEAD + 0.6, 0.6, AHEAD + 0.6))) {
            if (!(e instanceof LivingEntity l) || !l.isAlive() || l.isSpectator() || l == d.foe() || l.hasVehicle() || l instanceof Dummy o && (o.seated() || o.down() > 0)) continue;
            Fallen f = FALLEN.get(l.getId());
            if (f != null && now - f.last < WORD) continue;
            Block b = new Block();
            b.stands = true;
            // (Where they'll be by the time they meet.)
            Vec3d v = l instanceof Dummy o ? o.getVelocity().multiply(1, 0, 1) : l.getPos().subtract(l.prevX, l.prevY, l.prevZ).multiply(1, 0, 1), rel = l.getPos().subtract(me);
            double t = v.lengthSquared() < 1e-4 ? 0 : MathHelper.clamp(rel.horizontalLength() / (0.12 + v.length()), 0, 12);
            if (v.normalize().dotProduct(n) > 0.6) t = 0; // (going the same way: just there)
            part(b, me, n, l.getX() + v.x * t, l.getY(), l.getZ() + v.z * t, STANDING);
            if (b.near < 9) all.add(b);
        }
        for (Map.Entry<Integer, Fallen> q : FALLEN.entrySet()) {
            Fallen f = q.getValue();
            if (f.in != w || q.getKey() == d.getId() || Math.abs(f.at[3] - me.x) > 6 || Math.abs(f.at[5] - me.z) > 6) continue;
            Entity e = w.getEntityById(q.getKey());
            if (e != null && e.isAlive() ? now - f.last > WORD || e instanceof Dummy o && o.down() <= 0 : now - f.first > LIES) continue;
            Block b = new Block();
            for (int i = 0; i < 4; i++) part(b, me, n, f.at[i * 3], f.at[i * 3 + 1], f.at[i * 3 + 2], LYING);
            if (b.near < 9) all.add(b);
        }
        // Whatever's on the line, and whatever's right up against that (a gap nobody fits through isn't one).
        Block in = null;
        for (Block b : all) if (b.left < 0 && b.right > 0 && b.near < left + 0.1 && (in == null || b.near < in.near)) in = b;
        if (in == null) return n;
        for (int k = 0; k < all.size(); k++) for (Block b : all) if (b != in && b.near < left + 0.1 && b.left < in.right && b.right > in.left) {
            in.left = Math.min(in.left, b.left);
            in.right = Math.max(in.right, b.right);
            in.near = Math.min(in.near, b.near);
        }
        boolean goLeft = -in.left <= in.right + 0.3;
        for (int k = 0; k < 2; k++, goLeft = !goLeft) {
            double across = goLeft ? in.left - 0.05 : in.right + 0.05, on = Math.max(0.35, in.near);
            Vec3d by = n.multiply(on).add(-n.z * across, 0, n.x * across);
            if (Math.abs(across) < 3.2 && foot(d, by) && foot(d, by.multiply(0.5))) return by.normalize();
        }
        return in.stands && in.near < 1.1 ? Vec3d.ZERO : n; // (no way by: let them past)
    }

    /** Is there floor there, and nothing standing on it? */
    private static boolean foot(Dummy d, Vec3d off) {
        World w = d.getWorld();
        double x = d.getX() + off.x, z = d.getZ() + off.z, y = d.getY();
        if (!w.isSpaceEmpty(d, d.getBoundingBox().offset(off.x, 0.6, off.z).contract(0.05, 0.05, 0.05))) return false;
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (int k = 0; k < 2; k++) {
            p.set(MathHelper.floor(x), MathHelper.floor(y + 0.05) - k, MathHelper.floor(z));
            if (!w.getBlockState(p).getCollisionShape(w, p).isEmpty()) return true;
        }
        return false;
    }
}
