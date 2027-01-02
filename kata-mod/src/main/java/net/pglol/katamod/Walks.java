package net.pglol.katamod;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.pglol.kata.Dummy;
import net.pglol.katamod.CityPlan.Spot;

import java.util.ArrayList;
import java.util.List;

/** Getting about on foot: where the pavements are, one body's way along them (at a stroll or a run), and where someone can come round a corner from without being seen to appear. */
final class Walks {
    private Walks() {}

    /** Places looked at a tick by everyone out walking, between them. */
    private static int budget;

    static void register() {
        Dummy.guides = Way::new;
        net.pglol.kata.Dummy.ASHORE = (w, at) -> {
            if (!(w instanceof ServerWorld sw) || !Town.WORLD.equals(w.getRegistryKey())) return null;
            Vec3d best = null;
            for (String kind : new String[] {"pave", "walk"}) for (Spot s : all(sw, kind)) if (best == null || s.at().squaredDistanceTo(at) < best.squaredDistanceTo(at)) best = s.at();
            return best;
        };
        ServerTickEvents.START_SERVER_TICK.register(s -> budget = 420);
    }

    private static final ChunkTicketType<ChunkPos> GOING = ChunkTicketType.create("kata_going", java.util.Comparator.comparingLong(ChunkPos::toLong), 40);

    /** Someone on their way keeps going however far off it is: past where the world stands still round the players, it goes on round them. */
    static void on(Dummy d) {
        if ((d.age + d.getId()) % 10 != 0 || !(d.getWorld() instanceof ServerWorld w)) return;
        double edge = (w.getServer().getPlayerManager().getSimulationDistance() - 2) * 16;
        for (ServerPlayerEntity p : w.getPlayers()) if (Math.max(Math.abs(p.getX() - d.getX()), Math.abs(p.getZ() - d.getZ())) < edge) return;
        w.getChunkManager().addTicket(GOING, d.getChunkPos(), 3, d.getChunkPos());
    }

    static List<Spot> all(ServerWorld w, String kind) {
        List<Spot> s = CityPlan.spots("town", kind);
        return s.isEmpty() || !s.get(0).world().equals(w.getRegistryKey().getValue().toString()) ? List.of() : s;
    }

    /** Somewhere on from here, `near` to `far` off: the way they're headed if there is one (null: any way). */
    static Spot on(ServerWorld w, Vec3d from, Vec3d headed, double near, double far) {
        Spot best = null;
        double b = -9;
        Random r = w.random;
        for (Spot s : all(w, "walk")) {
            double d = s.at().distanceTo(from);
            if (d < near || d > far || Math.abs(s.at().y - from.y) > 9 || !w.isChunkLoaded(s.stand().getX() >> 4, s.stand().getZ() >> 4)) continue;
            double q = r.nextDouble() * 1.4 + (s.kind().equals("pave") ? 0.45 : 0) + (headed == null || headed.lengthSquared() < 1e-3 ? 0 : s.at().subtract(from).multiply(1, 0, 1).normalize().dotProduct(headed.normalize()));
            if (q > b) {
                b = q;
                best = s;
            }
        }
        return best;
    }

    /** Whether anyone's looking that way, near enough to see someone turn up there. */
    static boolean seen(ServerWorld w, Vec3d at, double near, double clear) {
        for (ServerPlayerEntity p : w.getPlayers()) {
            double far = p.getPos().distanceTo(at);
            if (far < near) return true;
            if (far < clear && at.add(0, 1, 0).subtract(p.getEyePos()).normalize().dotProduct(p.getRotationVector()) > 0.2) return true;
        }
        return false;
    }

    /**
     * Whether someone can be taken out of the town without anybody seeing them go. The one rule for it: never in a fight or just
     * after one, never close by, and never anywhere a player has a clear line to, whichever way they're facing.
     */
    static boolean mayGo(ServerWorld w, Dummy d) {
        if (d.inFight() || d.sinceFight() < 200) return false;
        for (ServerPlayerEntity p : w.getPlayers()) {
            double far = p.squaredDistanceTo(d);
            if (far < 32 * 32 || far < 110 * 110 && p.canSee(d)) return false;
        }
        return true;
    }

    /** Left behind: this far from everybody, and nobody to see them go. */
    static boolean left(ServerWorld w, Dummy d, double gone) {
        for (ServerPlayerEntity p : w.getPlayers()) if (p.squaredDistanceTo(d) < gone * gone) return false;
        return mayGo(w, d);
    }

    /** Somewhere for someone to come from, near this player and out of their sight (and everybody else's), or null. */
    static Spot from(ServerWorld w, ServerPlayerEntity p, List<Spot> of, double near, double far) {
        if (of.isEmpty()) return null;
        for (int tries = 0; tries < 60; tries++) {
            Spot s = of.get(w.random.nextInt(of.size()));
            double d = s.at().distanceTo(p.getPos());
            if (d < near || d > far || !w.shouldTickEntity(s.stand()) || seen(w, s.at(), near, Math.min(far, 46))) continue;
            return s;
        }
        return null;
    }

    /** One body's way to somewhere. */
    static final class Way implements Dummy.Guide {
        private Footpath look;
        private List<Vec3d> way;
        private BlockPos goal;
        private int i, movedAt, stuck;
        private Vec3d movedFrom = Vec3d.ZERO;

        void drop() {
            look = next = null;
            way = null;
            goal = null;
            stuck = 0;
        }

        private static final boolean LOUD = Boolean.getBoolean("kata.ways");
        private Footpath next;
        private java.util.Map<Vec3d, double[]> leaps = java.util.Map.of();
        private final java.util.Set<Long> shut = new java.util.HashSet<>();
        private int shutAt;
        private BlockPos nextGoal;
        private int askedAt = -99, noneUntil;

        /**
         * A tick on after somebody who's moving: the way there's looked for again as they go, the old one kept to meanwhile.
         * 0 on the way, 1 there, 2 still looking, -1 there's none on foot.
         */
        @Override
        public int after(Dummy d, BlockPos to, double speed) {
            on(d);
            if (d.age < noneUntil && goal != null && goal.getSquaredDistance(to) < 9) return -1;
            if (next == null && d.isOnGround() && d.age - askedAt > 12 && (way == null || goal.getSquaredDistance(to) > 3 || i >= way.size())) {
                next = new Footpath((ServerWorld) d.getWorld(), d.getPos(), to, true);
                if (d.age - shutAt > 400) shut.clear();
                next.shut = shut;
                next.agile = true;
                nextGoal = to;
                askedAt = d.age;
            }
            if (next != null && budget > 0) {
                budget -= next.look(Math.min(budget, 500));
                if (next.over) {
                    way = next.way;
                    leaps = next.leaps;
                    goal = nextGoal;
                    next = null;
                    i = 0;
                    movedAt = d.age;
                    movedFrom = d.getPos();
                    stuck = 0;
                    if (LOUD) net.pglol.kata.KataCore.LOG.info("{} after {}: {}", d.getName().getString(), goal, way == null ? "no way" : way.stream().map(v -> String.format("%.1f,%.1f,%.1f", v.x, v.y, v.z)).toList());
                    if (way == null) {
                        noneUntil = d.age + 50;
                        return -1;
                    }
                    // (They've gone on a bit since it was asked for.)
                    for (int k = Math.min(way.size() - 1, 3); k > 0; k--)
                        if (Math.abs(way.get(k).y - d.getY()) < .6 && way.get(k).squaredDistanceTo(d.getPos()) < way.get(k - 1).squaredDistanceTo(d.getPos())) {
                            i = k;
                            break;
                        }
                }
            }
            if (way == null) return next != null || d.age - askedAt <= 12 ? 2 : -1;
            while (i < way.size() && Math.abs(d.getY() - way.get(i).y) < 1.3) {
                double near = d.getPos().subtract(way.get(i)).horizontalLengthSquared();
                // (Right to the corner before it turns, unless the next can be gone straight to from here.)
                if (leaps.containsKey(way.get(i))) break;
                if (near > .5 || near > .06 && i + 1 < way.size() && !Footpath.straight((ServerWorld) d.getWorld(), d.getPos(), way.get(i + 1))) break;
                i++;
            }
            if (i >= way.size()) return 1;
            double[] leap = leaps.get(way.get(i));
            if (leap != null) { // (over it in one, from right where it starts)
                if (!d.isOnGround()) return 0;
                Vec3d to0 = way.get(i++);
                movedAt = d.age;
                movedFrom = d.getPos();
                if (to0.subtract(d.getPos()).horizontalLengthSquared() > 36 || i > 1 && way.get(i - 2).squaredDistanceTo(d.getPos()) > 2) way = null;
                else d.clear(to0, (int) leap[0], leap[1]);
                return 0;
            }
            d.runOn(way.get(i), speed);
            if (d.age - movedAt > 30) {
                if (d.getPos().squaredDistanceTo(movedFrom) < .5 && !d.scaling()) {
                    Vec3d n = way.get(i); // (something's in the way: some other way than by there)
                    shut.add(BlockPos.asLong((int) Math.floor(n.x), 0, (int) Math.floor(n.z)));
                    shutAt = d.age;
                    way = null;
                    if (++stuck > 2) noneUntil = d.age + 60;
                }
                movedAt = d.age;
                movedFrom = d.getPos();
            }
            return 0;
        }

        @Override
        public boolean straight(Dummy d, Vec3d to) {
            return Footpath.straight((ServerWorld) d.getWorld(), d.getPos(), to);
        }

        /** How far there still is to go, on foot. */
        @Override
        public double left(Dummy d) {
            if (way == null) return 0;
            double far = 0;
            Vec3d at = d.getPos();
            for (int k = i; k < way.size(); k++) {
                far += at.distanceTo(way.get(k));
                at = way.get(k);
            }
            return far;
        }

        /** Somebody in the story: not kept waiting behind the whole town for their turn to look for a way. */
        private final boolean first;

        Way() {
            this(false);
        }

        Way(boolean first) {
            this.first = first;
        }

        /** How far along it is, for the log. */
        String how() {
            return look != null ? "still looking" : way == null ? "not begun" : i + " of " + way.size();
        }

        /** A tick on towards there: 0 on the way, 1 there, -1 there's no getting there. */
        int step(Dummy d, BlockPos to, double speed, boolean run) {
            on(d);
            if (goal == null || goal.getSquaredDistance(to) > 2.5) { // (someone who's moving isn't chased afresh every step)
                drop();
                goal = to;
            }
            if (way == null) {
                if (look == null) {
                    if (!d.isOnGround()) return 0;
                    d.stand();
                    look = new Footpath((ServerWorld) d.getWorld(), d.getPos(), to, run);
                }
                if (first) look.look(220);
                else {
                    if (budget <= 0) return 0;
                    budget -= look.look(Math.min(budget, 220));
                }
                if (!look.over) return 0;
                way = look.way;
                look = null;
                i = 0;
                movedAt = d.age;
                movedFrom = d.getPos();
                if (way == null) {
                    drop();
                    return -1;
                }
            }
            if (i >= way.size()) {
                drop();
                return 1;
            }
            Vec3d n = way.get(i);
            double close = i == way.size() - 1 ? run ? .6 : .25 : run ? .95 : .4;
            if (d.getPos().subtract(n).horizontalLengthSquared() < close * close && Math.abs(d.getY() - n.y) < 1.4 || i < way.size() - 1 && d.past(n, way.get(i + 1)) && Math.abs(d.getY() - n.y) < 1.4) {
                i++;
                return 0;
            }
            if (!run && Traffic.waits(d, n)) { // (a car's coming)
                d.stand();
                movedAt = d.age;
                return 0;
            }
            d.through(i < way.size() - 1);
            if (run) d.runOn(n, speed);
            else d.stroll(n, speed);
            if (d.age - movedAt > 40) {
                if (d.getPos().squaredDistanceTo(movedFrom) < .3 && ++stuck > 1) {
                    drop();
                    return -1;
                }
                movedAt = d.age;
                movedFrom = d.getPos();
            }
            return 0;
        }
    }

    /** Someone out for a walk: along the pavements, over the crossings, a stop now and then. */
    static final class Stroll implements Townsfolk.Day {
        private final Way way = new Way();
        private final double pace;
        private final int hands;
        private Spot to;
        private Vec3d headed = Vec3d.ZERO;
        private int until, idle;

        Stroll(int seed) {
            pace = 0.085 + Math.floorMod(seed, 9) * 0.006;
            hands = switch (Math.floorMod(seed >> 5, 7)) {
                case 0, 1 -> Dummy.POCKETS;
                case 2 -> Dummy.PHONE;
                default -> 0;
            };
        }

        @Override
        public void broken() {
            to = null;
            way.drop();
        }

        @Override
        public void tick(Dummy d) {
            if (d.age < until) {
                d.stand();
                d.busyWith(idle);
                return;
            }
            ServerWorld w = (ServerWorld) d.getWorld();
            if (to == null) {
                to = on(w, d.getPos(), headed, 9, 30);
                if (to == null) {
                    until = d.age + 60;
                    return;
                }
            }
            d.busyWith(hands);
            int how = way.step(d, to.stand(), pace, false);
            if (how == 0) return;
            headed = how > 0 ? to.at().subtract(d.getPos().subtract(d.getRotationVector())).multiply(1, 0, 1) : Vec3d.ZERO;
            to = null;
            if (how < 0 || d.getRandom().nextInt(9) == 0) {
                idle = d.getRandom().nextBoolean() ? Dummy.PHONE : hands;
                until = d.age + 40 + d.getRandom().nextInt(120);
            }
        }
    }

    /** Copies, so nobody shuffles the list itself. */
    static List<Spot> within(ServerWorld w, String kind, Vec3d at, double far) {
        List<Spot> out = new ArrayList<>();
        for (Spot s : all(w, kind)) if (s.at().squaredDistanceTo(at) < far * far) out.add(s);
        return out;
    }
}
