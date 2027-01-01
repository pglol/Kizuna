package net.pglol.kata.client;

import net.minecraft.block.BlockState;
import net.minecraft.block.ChainBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;

/**
 * In the air and going for something to swing or hang from: where the jump's taking the hands is looked at ahead of time, and if it's near
 * enough to a hold, the body keeps itself together for it (no going limp on the way: see Parkour's brace), is drawn in to it a little, and
 * the hands go out to where they'll take it (see SwingForm).
 */
final class Reach {
    private Reach() {}

    /** Where the hands will have it, and how many ticks from now. */
    record Goal(Vec3d at, int ticks, Vec3d off) { }

    /** How far ahead it's looked for (ticks), and how wide of it a jump can be and still be brought to it. */
    private static final int AHEAD = 36;
    private static final double WIDE = 2.6;
    private static final Map<Integer, Goal> GOALS = new HashMap<>();
    private static final Map<Integer, Integer> AT = new HashMap<>();

    /** What they're going for, or null (looked for once a tick). */
    static Goal of(PlayerEntity p) {
        Integer at = AT.put(p.getId(), p.age);
        if (at == null || at != p.age) {
            if (GOALS.size() > 128) GOALS.clear();
            GOALS.put(p.getId(), look(p));
        }
        return GOALS.get(p.getId());
    }

    /** Testing: where they are and what they're about, every tick (-Dkata.air=true). */
    static final boolean TELL = Boolean.getBoolean("kata.air");

    static void tell(ClientPlayerEntity p) {
        Goal g = of(p);
        Object on = Parkour.mode == Parkour.Mode.NONE ? Rigging.of(p) : Parkour.mode;
        net.pglol.kata.KataCore.LOG.info(String.format(java.util.Locale.ROOT, "[air] %d %s%s at %.2f %.2f %.2f going %.2f up %.2f %s", p.age, on, p.isOnGround() ? "_GROUND" : "", p.getX(), p.getY(), p.getZ(),
            p.getVelocity().horizontalLength(), p.getVelocity().y, g == null ? "" : "for it in " + g.ticks + String.format(java.util.Locale.ROOT, ", out by %.2f", g.off.length())));
    }

    private static Goal look(PlayerEntity p) {
        boolean mine = p == MinecraftClient.getInstance().player;
        if (p.isOnGround() || p.isTouchingWater() || p.isSneaking() || p.isSpectator() || p.getAbilities().flying || p.hasVehicle() || p.isDead() || p.isFallFlying()) return null;
        if (Rigging.of(p) != Rigging.Mode.NONE || Ragdoll.of(p) != null) return null;
        Vec3d v = mine ? p.getVelocity() : new Vec3d(p.getX() - p.prevX, p.getY() - p.prevY, p.getZ() - p.prevZ);
        if (v.horizontalLength() < 0.1) return null;
        if (!mine && p.squaredDistanceTo(MinecraftClient.getInstance().player) > 48 * 48) return null;
        World w = p.getWorld();
        Vec3d feet = p.getPos();
        Goal best = null;
        double score = 99;
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int t = 1; t <= AHEAD; t++) {
            v = new Vec3d(v.x * 0.993, (v.y - 0.08) * 0.98, v.z * 0.993);
            feet = feet.add(v);
            BlockPos in = BlockPos.ofFloored(feet);
            if (!w.getBlockState(in).getCollisionShape(w, in).isEmpty() || !w.getBlockState(in.up()).getCollisionShape(w, in.up()).isEmpty()) break; // (something's in the way: that's as far as it goes)
            if ((t & 1) == 1 && t > 4) continue;
            Vec3d hands = feet.add(0, Swing.REACH, 0);
            double most = Math.min(WIDE, 0.8 + 0.14 * t);
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    for (int dy = -1; dy <= 1; dy++) {
                        m.set(MathHelper.floor(hands.x) + dx, MathHelper.floor(hands.y) + dy, MathHelper.floor(hands.z) + dz);
                        BlockState s = Span.state(w, m);
                        if (!(s.getBlock() instanceof ChainBlock) || mine && Rigging.justLeft(w, m)) continue;
                        Direction.Axis a = s.get(Properties.AXIS);
                        Vec3d to;
                        if (a == Direction.Axis.Y) {
                            double off = Math.hypot(m.getX() + 0.5 - hands.x, m.getZ() + 0.5 - hands.z);
                            if (off > most || off + t * 0.05 >= score) continue;
                            Swing.Chain c = Swing.at(w, m.toImmutable());
                            if (c == null) continue; // (made fast at both ends, or a post: taken hold of if it's run into, not gone for)
                            to = new Vec3d(m.getX() + 0.5, MathHelper.clamp(hands.y, c.low().getY() + 0.7, Math.max(c.low().getY() + 0.7, c.high().getY() - 1.0)), m.getZ() + 0.5);
                        } else {
                            // (One strung across: met from under it, at where the way there crosses it.)
                            if (v.y > 0 && hands.y < m.getY() - 0.4) continue;
                            to = a == Direction.Axis.X ? new Vec3d(hands.x, m.getY() + 0.5, m.getZ() + 0.5) : new Vec3d(m.getX() + 0.5, m.getY() + 0.5, hands.z);
                            if (dx != 0 && a == Direction.Axis.X || dz != 0 && a == Direction.Axis.Z) continue;
                        }
                        Vec3d miss = to.subtract(hands);
                        double far = miss.length();
                        if (far > most || far + t * 0.05 >= score) continue;
                        score = far + t * 0.05;
                        best = new Goal(to, t, miss);
                    }
        }
        return best;
    }

    /** A tick of being drawn in to it: the way there bent a little, never stopped or turned round. Not when the keys say otherwise. */
    static void draw(ClientPlayerEntity p, Vec3d wish) {
        Goal g = of(p);
        if (g == null) return;
        Vec3d to = g.at.subtract(p.getPos()).multiply(1, 0, 1);
        if (wish.lengthSquared() > 0.04 && to.lengthSquared() > 0.25 && wish.normalize().dotProduct(to.normalize()) < -0.1) return;
        // (All of what it's out by, made up over the time there is; most of it early, when it takes least.)
        Vec3d by = g.off.multiply(0.32 / Math.max(1, g.ticks));
        double flat = Math.hypot(by.x, by.z), k = flat > 0.06 ? 0.06 / flat : 1;
        p.addVelocity(by.x * k, MathHelper.clamp(by.y, -0.03, 0.045), by.z * k);
    }
}
