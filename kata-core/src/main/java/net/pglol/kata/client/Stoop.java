package net.pglol.kata.client;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;

import java.util.HashMap;
import java.util.Map;

/** Somebody taller than a door stoops to go through it: a bend at the waist and the knees, a step before the frame, and up again past it. */
final class Stoop {
    private Stoop() {}

    private static final class Bend {
        int age = -1;
        float want, now;
        long last;
    }

    private static final Map<Integer, Bend> BENDS = new HashMap<>();
    /** The top of the head (and the hair on it) of somebody of size 1. */
    private static final float CROWN = 1.95f;

    static void pose(LivingEntity e, Pose out) {
        float size = e.getScale();
        if (size < 1.03f || net.pglol.kata.api.client.KataClientApi.mirror) return;
        Bend b = BENDS.computeIfAbsent(e.getId(), k -> new Bend());
        if (BENDS.size() > 256) BENDS.clear();
        if (b.age != e.age) {
            b.age = e.age;
            b.want = free(e) ? low(e, CROWN * size) : 0;
        }
        long now = Clock.now();
        float dt = MathHelper.clamp((now - b.last) / 1e9f, 0, 0.1f);
        b.last = now;
        b.now += (b.want - b.now) * (1 - (float) Math.exp(-dt * (b.want > b.now ? 14 : 8)));
        if (b.now < 0.004f) return;
        float px = b.now * 16 / (0.9375f * size), lean = Math.min(32, px * 9);
        float legs = Math.max(0, px - 12 * (1 - MathHelper.cos(lean * MathHelper.RADIANS_PER_DEGREE)));
        float knee = (float) Math.toDegrees(Math.acos(MathHelper.clamp(1 - legs / 12, 0.4f, 1)));
        out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + lean);
        for (Bone l : new Bone[] {Bone.RIGHT_LEG, Bone.LEFT_LEG}) out.set(l, Pose.PITCH, out.get(l, Pose.PITCH) - knee);
        for (Bone l : new Bone[] {Bone.RIGHT_SHIN, Bone.LEFT_SHIN}) out.set(l, Pose.PITCH, out.get(l, Pose.PITCH) + 2 * knee);
        out.offset[1] += legs;
        out.offset[2] += lean * 0.05f; // (the hips go back as the chest goes forward)
    }

    private static boolean free(LivingEntity e) {
        return !e.hasVehicle() && !e.isInSneakingPose() && !e.isSwimming() && Ragdoll.of(e) == null && !Grip.isDragged(e.getId()) && !(e instanceof PlayerEntity p && Parkour.view(p).mode() != Parkour.Mode.NONE);
    }

    /** How much too tall they are for what's over them, or just ahead the way they're going. */
    private static float low(LivingEntity e, float tall) {
        Vec3d at = e.getPos(), v = new Vec3d(e.getX() - e.prevX, 0, e.getZ() - e.prevZ);
        double far = v.length() < 0.02 ? 0 : 0.35 + v.length() * 5;
        Vec3d n = far > 0 ? v.normalize() : Vec3d.ZERO, side = new Vec3d(-n.z, 0, n.x).multiply(0.22);
        float most = 0;
        for (double k = far > 0 ? -0.35 : 0; k <= far + 1e-6; k += 0.25)
            for (int s = far > 0 ? -1 : 0; s <= (far > 0 ? 1 : 0); s += 2) {
                most = Math.max(most, under(e, at.add(n.multiply(k)).add(side.multiply(s)), tall));
                if (far <= 0) break;
            }
        return most;
    }

    private static float under(LivingEntity e, Vec3d p, float tall) {
        var w = e.getWorld();
        float most = 0;
        for (int y = MathHelper.floor(p.y + 1.7); y <= MathHelper.floor(p.y + tall); y++) {
            BlockPos b = BlockPos.ofFloored(p.x, y, p.z);
            var shape = w.getBlockState(b).getCollisionShape(w, b);
            if (shape.isEmpty()) continue;
            for (Box q : shape.getBoundingBoxes()) {
                double foot = y + q.minY - p.y;
                // (something over their head; what's lower than that is in their way, not over it)
                if (foot < 1.75 || foot > tall || p.x - b.getX() < q.minX - 0.05 || p.x - b.getX() > q.maxX + 0.05 || p.z - b.getZ() < q.minZ - 0.05 || p.z - b.getZ() > q.maxZ + 0.05) continue;
                most = Math.max(most, (float) (tall - foot));
            }
        }
        return Math.min(most, 0.5f);
    }
}
