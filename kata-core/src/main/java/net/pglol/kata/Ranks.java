package net.pglol.kata;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Several on one, as people who fight together stand: all on their own side of it, not strung out in a ring. Two stand side
 * by side; three or four make a line, bent round a little; from five there's a front rank, one out wide on each hand to
 * cut off the way round, and the rest behind the gaps, who step up when someone in front goes down. Who has which place is
 * settled between them twice a second, so nobody crosses anybody; when the one they're on breaks through, they turn and
 * form up again on whichever side most of them are.
 */
final class Ranks {
    private Ranks() {}

    /** A place: how far round from the middle of the line (radians), how far off (blocks), which rank (0: they go in; 1: they wait behind). */
    private record Spot(double round, double far, int rank) { }

    private static final class Line {
        double facing = Double.NaN;
        int at = -99;
        final Map<Integer, Spot> places = new HashMap<>();
    }

    private static final Map<LivingEntity, Line> LINES = new WeakHashMap<>();

    /** The places for so many, the middle of the front first. */
    private static List<Spot> shape(int n) {
        List<Spot> s = new ArrayList<>();
        if (n <= 2) {
            double a = Math.toRadians(n == 1 ? 0 : 27);
            s.add(new Spot(-a, 3.1, 0));
            if (n == 2) s.add(new Spot(a, 3.3, 0));
        } else if (n == 3) {
            s.add(new Spot(0, 3.2, 0));
            for (int k = -1; k <= 1; k += 2) s.add(new Spot(Math.toRadians(40 * k), 3.4, 0));
        } else if (n == 4) {
            for (int k = -1; k <= 1; k += 2) s.add(new Spot(Math.toRadians(20 * k), 3.2, 0));
            for (int k = -1; k <= 1; k += 2) s.add(new Spot(Math.toRadians(58 * k), 3.7, 0));
        } else {
            s.add(new Spot(0, 3.2, 0));
            for (int k = -1; k <= 1; k += 2) s.add(new Spot(Math.toRadians(35 * k), 3.3, 0));
            for (int k = -1; k <= 1; k += 2) s.add(new Spot(Math.toRadians(80 * k), 4.2, 0));
            // (the second rank stands in the gaps of the first; a third behind that)
            int left = n - 5;
            for (int row = 0; left > 0; row++) {
                int in = Math.min(left, 4 + row);
                for (int k = 0; k < in; k++) s.add(new Spot(Math.toRadians((k - (in - 1) / 2.0) * (26 - 4 * row)), 5.4 + 1.6 * row, 1));
                left -= in;
            }
        }
        return s;
    }

    private static Line line(LivingEntity foe) {
        Line l = LINES.computeIfAbsent(foe, k -> new Line());
        int now = foe.getServer() == null ? 0 : foe.getServer().getTicks();
        if (now - l.at < 10 && now >= l.at) return l;
        boolean fresh = now - l.at > 60 || now < l.at || Double.isNaN(l.facing);
        l.at = now;
        List<Dummy> on = new ArrayList<>(foe.getWorld().getEntitiesByClass(Dummy.class, foe.getBoundingBox().expand(16, 6, 16), d -> d.isAlive() && d.foe() == foe && d.down() <= 0));
        l.places.clear();
        if (on.isEmpty()) return l;
        double x = 0, z = 0;
        for (Dummy d : on) {
            Vec3d to = d.getPos().subtract(foe.getPos()).multiply(1, 0, 1);
            double far = Math.max(0.5, to.length());
            x += to.x / far;
            z += to.z / far;
        }
        // Their side of it: where most of them are; it swings round no faster than they can walk.
        if (x * x + z * z > 0.05) {
            double want = Math.atan2(z, x);
            if (fresh) l.facing = want;
            else l.facing += MathHelper.clamp(MathHelper.wrapDegrees(Math.toDegrees(want - l.facing)), -14, 14) * Math.PI / 180;
        } else if (Double.isNaN(l.facing)) l.facing = 0;
        // The nearest are the front rank; along each rank, everyone takes the place they're already nearest to.
        List<Spot> shape = shape(on.size());
        on.sort(Comparator.comparingDouble(d -> d.distanceTo(foe) - 0.6 * d.skill + (d.getHealth() < d.getMaxHealth() * 0.25f ? 1.5 : 0)));
        int front = (int) shape.stream().filter(s -> s.rank == 0).count();
        for (int part = 0; part < 2; part++) {
            List<Dummy> who = new ArrayList<>(part == 0 ? on.subList(0, front) : on.subList(front, on.size()));
            List<Spot> spots = new ArrayList<>(part == 0 ? shape.subList(0, front) : shape.subList(front, shape.size()));
            who.sort(Comparator.comparingDouble(d -> MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(d.getZ() - foe.getZ(), d.getX() - foe.getX()) - l.facing))));
            spots.sort(Comparator.comparingDouble(Spot::round));
            for (int i = 0; i < who.size(); i++) l.places.put(who.get(i).getId(), spots.get(i));
        }
        return l;
    }

    /** Whether it's one of those in front (or there are too few of them for it to matter). */
    static boolean front(Dummy d, LivingEntity foe) {
        Spot s = line(foe).places.get(d.getId());
        return s == null || s.rank == 0;
    }

    /** Where it stands, waiting: somewhere it can stand. */
    static Vec3d spot(Dummy d, LivingEntity foe) {
        Line l = line(foe);
        Spot s = l.places.get(d.getId());
        if (s == null) return d.getPos();
        // (never quite still: each shifts about its place, in its own time)
        double t = d.age * 0.05 + d.getId() * 1.7, round = l.facing + s.round + 0.05 * Math.sin(t), far = s.far + 0.22 * Math.sin(t * 0.77 + 1);
        for (double f = far; f > 2.2; f -= 0.8) {
            Vec3d at = foe.getPos().add(Math.cos(round) * f, 0, Math.sin(round) * f);
            if (d.getWorld().isSpaceEmpty(d, d.getBoundingBox().offset(at.x - d.getX(), at.y - d.getY() + 0.6, at.z - d.getZ()))) return at;
        }
        return d.getPos();
    }

    static void clear() {
        LINES.clear();
    }
}
