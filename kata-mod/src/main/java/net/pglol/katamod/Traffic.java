package net.pglol.katamod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.RaycastContext;
import net.pglol.kata.Dummy;
import net.pglol.kata.Fighting;
import net.pglol.kata.KataCore;
import net.pglol.kata.KataFx;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The street's few cars. They keep to lanes, come and go where nobody's looking, and see who's about: what they do about it is TrafficMind's.
 *
 * Lanes are read from city/NAME.lanes, one thing to a line, in the plan's own blocks (they turn and move with the plan; block 4's middle is 4.5):
 *   lane NAME SPEED x,y,z x,y,z ...   one way, down the middle of where a car goes; y is what the wheels stand on (1 on ground laid at y 0);
 *                                     SPEED in blocks a tick, .3 at most; corners are rounded off
 *   cross x0 z0 x1 z1 y               a crossing, corner to corner
 * A lane leads on to every lane that starts where it ends (within a block and a half), in its own plan or the next one along. One that leads nowhere
 * is where cars leave, and one nothing leads to is where they come in; # starts a remark.
 */
final class Traffic {
    private Traffic() {}

    /** What Car.put knows, but for the show car, which only stands parked. */
    private static final String[] MODELS = {"van", "van", "kei", "sedan", "van", "taxi", "truck"}, COLOURS = {"cream", "white", "silver", "grey", "navy", "teal", "olive", "maroon", "mustard", "orange"};
    private static final double NEAR = 34, FAR = 112, GONE = 124, SEEN = 80;
    private static final int MOST = 36;
    private static int each = 11;

    static final class Lane {
        final String name;
        final double speed;
        final double[] x, y, z, at;
        final List<Lane> next = new ArrayList<>();

        /** Its corners rounded, as wide as five blocks where there's room. */
        Lane(String name, double speed, List<double[]> pts) {
            this.name = name;
            this.speed = Math.max(.05, Math.min(TrafficMind.TOP, speed));
            List<double[]> out = new ArrayList<>();
            for (int i = 0; i < pts.size(); i++) {
                double[] b = pts.get(i);
                if (i == 0 || i == pts.size() - 1) {
                    out.add(b);
                    continue;
                }
                double[] a = pts.get(i - 1), c = pts.get(i + 1);
                double la = Math.hypot(a[0] - b[0], a[2] - b[2]), lc = Math.hypot(c[0] - b[0], c[2] - b[2]), cut = Math.min(5, Math.min(la, lc) / 2);
                if (cut < .1) continue;
                double ax = (a[0] - b[0]) / la, az = (a[2] - b[2]) / la, cx = (c[0] - b[0]) / lc, cz = (c[2] - b[2]) / lc;
                if (ax * cx + az * cz < -.97) {
                    out.add(b);
                    continue;
                }
                for (int k = 0; k <= 8; k++) {
                    double t = k / 8.0, p = (1 - t) * (1 - t) * cut, q = t * t * cut;
                    out.add(new double[] {b[0] + ax * p + cx * q, b[1] + (a[1] - b[1]) / la * p + (c[1] - b[1]) / lc * q, b[2] + az * p + cz * q});
                }
            }
            out.removeIf(new java.util.function.Predicate<>() {
                double[] was;

                @Override
                public boolean test(double[] p) {
                    boolean same = was != null && Math.hypot(p[0] - was[0], p[2] - was[2]) < .01;
                    if (!same) was = p;
                    return same;
                }
            });
            int n = out.size();
            x = new double[n];
            y = new double[n];
            z = new double[n];
            at = new double[n];
            for (int i = 0; i < n; i++) {
                x[i] = out.get(i)[0];
                y[i] = out.get(i)[1];
                z[i] = out.get(i)[2];
                if (i > 0) at[i] = at[i - 1] + Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]);
            }
        }

        double length() {
            return at[at.length - 1];
        }

        /** (before its start and past its end: straight on) */
        Vec3d at(double s) {
            int i = 0;
            while (i < at.length - 2 && at[i + 1] < s) i++;
            double t = (s - at[i]) / (at[i + 1] - at[i]), h = Math.max(0, Math.min(1, t));
            return new Vec3d(x[i] + (x[i + 1] - x[i]) * t, y[i] + (y[i + 1] - y[i]) * h, z[i] + (z[i + 1] - z[i]) * t);
        }
    }

    /** One world's lanes, cars and people. */
    private static final class Net {
        final List<Lane> lanes = new ArrayList<>();
        final List<TrafficMind.Cross> crossings = new ArrayList<>();
        final List<Driver> cars = new ArrayList<>();
        final Map<LivingEntity, Watch> people = new IdentityHashMap<>();
    }

    /** Someone near the road, and how they've been moving. */
    private static final class Watch {
        Vec3d at, v = Vec3d.ZERO;
        int seen, asked = -99;
        TrafficMind.Body body;
    }

    private static final Map<ServerWorld, Net> NETS = new HashMap<>();
    /** Laid by hand (/kata traffic lay), for trying things out: gone when the server stops. */
    private static final Map<ServerWorld, List<Lane>> BY_HAND = new HashMap<>();
    private static final List<double[]> LAYING = new ArrayList<>();
    private static ServerWorld layingIn;
    private static final Map<LivingEntity, Integer> FOUGHT = new WeakHashMap<>();
    private static boolean show;
    private static int read, noneSaid;
    private static int now;

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(Traffic::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            for (Net n : NETS.values()) for (Driver d : n.cars) d.car.discard();
            NETS.clear();
            BY_HAND.clear();
            LAYING.clear();
            FOUGHT.clear();
            layingIn = null;
            read = noneSaid = 0;
            show = false;
        });
        Fighting.LANDED.add((by, t, m, part, power, down) -> {
            if (by instanceof ServerPlayerEntity) FOUGHT.put(by, now);
            if (t instanceof ServerPlayerEntity) FOUGHT.put(t, now);
        });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").then(CommandManager.literal("traffic").requires(s -> s.hasPermissionLevel(2))
            .executes(c -> tell(c.getSource()))
            .then(CommandManager.literal("cars").then(CommandManager.argument("each", IntegerArgumentType.integer(0, 24)).executes(c -> {
                each = IntegerArgumentType.getInteger(c, "each");
                return say(c.getSource(), each + " cars to a player, at the busiest.");
            })))
            .then(CommandManager.literal("show").executes(c -> {
                show = !show;
                return say(c.getSource(), show ? "Lanes shown." : "Lanes hidden.");
            }))
            .then(CommandManager.literal("lay").executes(c -> lay(c.getSource(), false)))
            .then(CommandManager.literal("loop").executes(c -> lay(c.getSource(), true)))
            .then(CommandManager.literal("clear").executes(c -> {
                LAYING.clear();
                BY_HAND.remove(c.getSource().getWorld());
                read = 0;
                return say(c.getSource(), "Lanes laid by hand are gone.");
            })))));
    }

    private static int say(ServerCommandSource s, String what) {
        s.sendFeedback(() -> Text.literal(what), false);
        return 1;
    }

    private static int lay(ServerCommandSource s, boolean close) {
        if (layingIn != s.getWorld()) LAYING.clear();
        layingIn = s.getWorld();
        if (!close) {
            Vec3d p = s.getPosition();
            LAYING.add(new double[] {p.x, p.y, p.z});
            return say(s, "Corner " + LAYING.size() + ". /kata traffic loop joins them up.");
        }
        if (LAYING.size() < 3) return say(s, "It takes three corners at least, ten blocks or more apart: stand at each and /kata traffic lay.");
        // (from the middle of one side round to there again, so there's no corner at the join)
        double[] a = LAYING.get(LAYING.size() - 1), b = LAYING.get(0), mid = {(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2};
        List<double[]> pts = new ArrayList<>();
        pts.add(mid);
        pts.addAll(LAYING);
        pts.add(mid);
        LAYING.clear();
        List<Lane> all = BY_HAND.computeIfAbsent(layingIn, w -> new ArrayList<>());
        all.add(new Lane("hand" + all.size(), .3, pts));
        read = 0;
        return say(s, "A loop, laid.");
    }

    private static int tell(ServerCommandSource s) {
        Net n = NETS.get(s.getWorld());
        if (n == null) return say(s, "No lanes here.");
        say(s, n.lanes.size() + " lanes, " + n.cars.size() + " cars, " + wanted(s.getWorld()) + " to a player just now.");
        String[] why = {"driving", "at the end of the road", "behind a car", "for someone in the way", "careful of someone", "for a fight", "at a crossing"};
        for (Driver d : n.cars) say(s, d.model + " at " + d.car.getBlockPos().toShortString() + ", " + Math.round(d.car.speed() * 72) + " km/h: " + (d.car.wrecked() ? "wrecked" : d.act == null ? "" : why[d.act.why()]));
        return n.cars.size();
    }

    // ---- the lanes

    private static void read(MinecraftServer s) {
        Map<ServerWorld, Net> old = new HashMap<>(NETS);
        NETS.clear();
        java.util.Set<String> instead = new java.util.HashSet<>(); // (places whose streets are part of a bigger plan's)
        for (String n : CityPlan.PLACED.keySet()) try (var in = Traffic.class.getResourceAsStream("/city/" + n + ".lanes")) {
            if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\r?\n")) if (l.startsWith("instead ")) instead.addAll(List.of(l.substring(8).trim().split(" ")));
        } catch (java.io.IOException x) {
            KataCore.LOG.warn("The lanes of {} can't be read", n, x);
        }
        for (var e : CityPlan.PLACED.entrySet()) {
            if (instead.contains(e.getKey())) continue;
            CityPlan.Placed o = e.getValue();
            ServerWorld w = null;
            for (ServerWorld q : s.getWorlds()) if (q.getRegistryKey().getValue().toString().equals(o.world())) w = q;
            if (w == null) continue;
            try (var in = Traffic.class.getResourceAsStream("/city/" + e.getKey() + ".lanes")) {
                if (in == null) continue;
                Net n = NETS.computeIfAbsent(w, k -> new Net());
                for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\r?\n")) {
                    String[] a = line.trim().split("\\s+");
                    if (a[0].equals("lane")) {
                        List<double[]> pts = new ArrayList<>();
                        for (int i = 3; i < a.length; i++) {
                            String[] c = a[i].split(",");
                            pts.add(turned(o, Double.parseDouble(c[0]), Double.parseDouble(c[1]), Double.parseDouble(c[2])));
                        }
                        n.lanes.add(new Lane(e.getKey() + "." + a[1], Double.parseDouble(a[2]), pts));
                    } else if (a[0].equals("cross")) {
                        double y = Double.parseDouble(a[5]);
                        double[] p = turned(o, Double.parseDouble(a[1]), y, Double.parseDouble(a[2])), q = turned(o, Double.parseDouble(a[3]), y, Double.parseDouble(a[4]));
                        n.crossings.add(new TrafficMind.Cross(Math.min(p[0], q[0]), Math.min(p[2], q[2]), Math.max(p[0], q[0]), Math.max(p[2], q[2]), p[1]));
                    }
                }
            } catch (Exception x) {
                KataCore.LOG.warn("The lanes of {} can't be read", e.getKey(), x);
            }
        }
        BY_HAND.forEach((w, l) -> NETS.computeIfAbsent(w, k -> new Net()).lanes.addAll(l));
        for (Net n : NETS.values()) for (Lane a : n.lanes) {
            a.next.clear();
            Vec3d end = a.at(a.length()), way = end.subtract(a.at(a.length() - 1)).normalize();
            for (Lane b : n.lanes) if (b.at(0).squaredDistanceTo(end) < 1.5 * 1.5 && b.at(1).subtract(b.at(0)).normalize().dotProduct(way) > .5) a.next.add(b);
        }
        // Whoever was driving was on lanes that aren't there now.
        for (Net n : old.values()) for (Driver d : n.cars) d.car.discard();
    }

    private static double[] turned(CityPlan.Placed o, double x, double y, double z) {
        for (int t = 0; t < o.turn(); t++) { // (as blocks turn: about the middle of 0 0)
            double w = x;
            x = 1 - z;
            z = w;
        }
        return new double[] {o.x() + x, o.y() + y, o.z() + z};
    }

    // ---- who's about

    private static boolean fights(LivingEntity e) {
        if (e instanceof Dummy d) return d.fighting() || d.inFight();
        if (!(e instanceof ServerPlayerEntity p)) return false;
        Integer hit = FOUGHT.get(p);
        return hit != null && now - hit < 120 || Fighting.guarding(p) || Fighting.lying(p, 60, 10);
    }

    private static void look(ServerWorld w, Net n) {
        if (now % 4 == 0) for (Driver d : n.cars) // (one list for them all; where they are is read off them every tick)
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, d.car.getBoundingBox().expand(36, 24, 36), e -> e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStandEntity)))
                n.people.computeIfAbsent(e, k -> new Watch()).seen = now;
        n.people.entrySet().removeIf(e -> e.getKey().isRemoved() || !e.getKey().isAlive() || e.getKey().getWorld() != w || now - e.getValue().seen > 8);
        n.people.forEach((e, o) -> {
            Vec3d at = e.getPos(), by = o.at == null ? e.getVelocity() : at.subtract(o.at);
            if (by.lengthSquared() > 9) by = Vec3d.ZERO; // (put somewhere else)
            // (A player's steps come in fits and starts: evened out, but never slower than they've just been seen to go.)
            Vec3d even = o.v.lerp(by, .5);
            o.v = by.horizontalLengthSquared() > even.horizontalLengthSquared() ? by : even;
            o.at = at;
        });
        List<LivingEntity> fighters = new ArrayList<>(), players = new ArrayList<>();
        for (LivingEntity e : n.people.keySet()) if (fights(e)) {
            fighters.add(e);
            // Whoever they're on is in it too.
            if (e instanceof Dummy d && d.foe() instanceof ServerPlayerEntity p && n.people.containsKey(p)) fighters.add(p);
        } else if (e instanceof ServerPlayerEntity) players.add(e);
        n.people.forEach((e, o) -> {
            boolean fighter = fighters.contains(e);
            int who = fighter ? TrafficMind.FIGHTER : e instanceof ServerPlayerEntity ? TrafficMind.PLAYER : TrafficMind.CIVILIAN, threat = 0;
            if (who == TrafficMind.CIVILIAN) {
                for (LivingEntity p : players) if (p.squaredDistanceTo(e) < 9) threat = 1;
                for (LivingEntity f : fighters) if (f.squaredDistanceTo(e) < 100) threat = 2;
            }
            boolean flies = e instanceof ServerPlayerEntity p && p.getAbilities().flying;
            o.body = new TrafficMind.Body(e.getX(), e.getY(), e.getZ(), o.v.x, o.v.y, o.v.z, e.getWidth() * .7, who, threat, !e.isOnGround() && !flies && !e.isClimbing() && !e.hasVehicle(), now - o.asked < 10);
        });
    }

    /** Someone out on foot, about to walk that way: should they let a car by first? */
    static boolean waits(Dummy d, Vec3d next) {
        if (NETS.isEmpty() || !(d.getWorld() instanceof ServerWorld w)) return false;
        Net n = NETS.get(w);
        if (n == null) return false;
        for (Driver c : n.cars) {
            if (c.path.n == 0 || c.car.squaredDistanceTo(d) > 34 * 34 || Math.abs(c.car.getY() - d.getY()) > 4) continue;
            if (!TrafficMind.waits(c.path, c.me(), d.getX(), d.getZ(), next.x - d.getX(), next.z - d.getZ(), .115)) continue;
            Watch o = n.people.get(d);
            if (o != null) o.asked = now;
            return true;
        }
        return false;
    }

    // ---- the drivers

    private static final class Driver {
        final Car car;
        final String model;
        final int temper;
        final List<Lane> way = new ArrayList<>();
        final TrafficMind.Path path = new TrafficMind.Path();
        double s;
        TrafficMind.State mind = TrafficMind.State.NEW;
        TrafficMind.Act act;
        int stood, lost, broken;

        Driver(Car car, String model, Lane on, double s, Random r) {
            this.car = car;
            this.model = model;
            this.s = s;
            temper = 100 + r.nextInt(260);
            way.add(on);
        }

        TrafficMind.Me me() {
            return new TrafficMind.Me(Math.max(0, car.speed()), car.halfLength(), car.halfWidth(), TrafficMind.grip(path, TrafficMind.HARD));
        }

        /** Where the way is, so far on from the car's middle. */
        Vec3d on(double far) {
            double q = s + far;
            int i = 0;
            while (i < way.size() - 1 && q > way.get(i).length()) q -= way.get(i++).length();
            return way.get(i).at(q);
        }

        /** How far there's road for, or miles. */
        private double end() {
            double l = -s;
            for (Lane x : way) l += x.length();
            return way.get(way.size() - 1).next.isEmpty() ? l : 99;
        }

        private void place(Random r) {
            while (way.size() > 1 && s > way.get(0).length()) s -= way.remove(0).length();
            double best = Double.MAX_VALUE, to = s;
            for (double q = -1; q <= 2; q += .1) {
                double far = on(q).subtract(car.getPos()).horizontalLengthSquared();
                if (far < best) {
                    best = far;
                    to = s + q;
                }
            }
            s = to;
            lost = best > 9 ? lost + 1 : 0;
            double l = -s;
            for (Lane x : way) l += x.length();
            for (Lane last; l < 34 && !(last = way.get(way.size() - 1)).next.isEmpty(); l += way.get(way.size() - 1).length()) way.add(last.next.get(r.nextInt(last.next.size())));
            path.zero = 3;
            path.n = 36;
            for (int i = 0; i < path.n; i++) {
                Vec3d p = on(i - 3);
                path.x[i] = p.x;
                path.y[i] = p.y;
                path.z[i] = p.z;
            }
        }

        /** The speed for here: the lane's, and slow enough for each bend by the time it comes. */
        private double limit(boolean wet) {
            double v = way.get(0).speed * (wet ? .85 : 1);
            for (int i = path.zero; i < path.zero + 14; i++) {
                double k = Math.abs(turn(i, i + 1));
                if (k > .02) v = Math.min(v, Math.sqrt(.005 / k + 2 * TrafficMind.EASY * Math.max(0, i - path.zero - 1)));
            }
            return v;
        }

        /** How far the way turns between two of its points (to the right is more than 0). */
        private double turn(int i, int j) {
            double ax = path.x[i + 1] - path.x[i], az = path.z[i + 1] - path.z[i], bx = path.x[j + 1] - path.x[j], bz = path.z[j + 1] - path.z[j];
            return Math.atan2(ax * bz - az * bx, ax * bx + az * bz);
        }

        void tick(ServerWorld w, Net n, int id) {
            if (car.wrecked()) {
                broken++;
                if (now % 20 == 0) car.hazards(30);
                return;
            }
            place(w.random);
            if ((now + id) % TrafficMind.LOOK == 0 || act == null) {
                List<TrafficMind.Body> people = new ArrayList<>();
                for (Watch o : n.people.values()) if (o.body != null) people.add(o.body);
                List<TrafficMind.Other> cars = new ArrayList<>();
                for (Driver o : n.cars) if (o != this && o.car.squaredDistanceTo(car) < 40 * 40) {
                    double a = Math.toRadians(o.car.getYaw());
                    cars.add(new TrafficMind.Other(o.car.getX(), o.car.getY(), o.car.getZ(), -Math.sin(a), Math.cos(a), o.car.speed(), o.car.halfLength(), o.car.halfWidth(), o.car.getId() < car.getId()));
                }
                act = TrafficMind.look(path, me(), mind, people, cars, new TrafficMind.Road(limit(w.isRaining()), end() - car.halfLength(), n.crossings));
                mind = act.next();
            }
            double v = Math.max(0, car.speed());
            if (act.hard() || lost > 0) car.brake();
            else car.drive(Math.max(0, Math.min(TrafficMind.TOP, v + act.a())), on(3 + v * 6));
            // What they say with it: blinkers for a fight or a scare, the horn for someone who only stands there.
            boolean fight = act.why() == TrafficMind.FIGHT;
            if ((fight || act.hard() && v > .08) && now % 20 == 0) car.hazards(50);
            stood = v < .01 && act.why() == TrafficMind.PERSON ? stood + 1 : 0;
            if (stood > 0 && stood % temper == 0) car.horn(stood >= temper * 3);
            double bend = turn(path.zero, path.zero + 12);
            if (now % 5 == 0) car.indicate(fight || Math.abs(bend) < .5 ? 0 : bend > 0 ? 1 : -1);
        }
    }

    // ---- coming and going

    /** Fewer at night and in the rain, more as people go to work and home. */
    private static int wanted(ServerWorld w) {
        double h = Residents.hour(w);
        boolean work = Residents.day(w) < 5;
        double k = h < 5 ? .25 : h < 7 ? .6 : h < 9.5 ? work ? 1 : .6 : h < 16.5 ? .75 : h < 19.5 ? work ? 1 : .8 : h < 22 ? .6 : .4;
        return (int) Math.ceil(each * k * (w.isRaining() ? .7 : 1));
    }

    /** Could anyone see a car there? Nobody's to see one come or go. */
    private static boolean seen(ServerWorld w, Vec3d at) {
        for (ServerPlayerEntity p : w.getPlayers()) {
            double far = p.getPos().distanceTo(at);
            if (far > SEEN) continue;
            if (far < NEAR) return true;
            for (double[] o : new double[][] {{0, 1.4, 0}, {1.8, .7, 1.8}, {-1.8, .7, -1.8}, {1.8, .7, -1.8}, {-1.8, .7, 1.8}})
                if (w.raycast(new RaycastContext(p.getEyePos(), at.add(o[0], o[1], o[2]), RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, p)).getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    private static void keep(ServerWorld w, Net n) {
        n.cars.removeIf(d -> {
            if (d.car.isRemoved()) return true;
            Vec3d at = d.car.getPos();
            boolean far = w.getPlayers().stream().noneMatch(p -> p.squaredDistanceTo(at) < GONE * GONE), done = d.end() - d.car.halfLength() < 1.5 || d.broken > 2400 || d.lost > 400;
            if (!far && !done && w.shouldTickEntity(d.car.getBlockPos())) return false;
            if (seen(w, at) && w.shouldTickEntity(d.car.getBlockPos())) return false;
            d.car.discard();
            return true;
        });
        int want = wanted(w);
        for (ServerPlayerEntity p : w.getPlayers()) {
            if (p.isSpectator() || n.cars.size() >= MOST || n.cars.stream().filter(d -> d.car.squaredDistanceTo(p) < GONE * GONE).count() >= want) continue;
            for (int i = 0; i < 24; i++) {
                Lane l = n.lanes.get(w.random.nextInt(n.lanes.size()));
                double s = l.next.isEmpty() ? w.random.nextDouble() * Math.max(0, l.length() - 12) : w.random.nextDouble() * l.length();
                Vec3d at = l.at(s), way = l.at(s + .5).subtract(l.at(s - .5));
                double far = at.distanceTo(p.getPos());
                if (far < NEAR || far > FAR || !w.shouldTickEntity(BlockPos.ofFloored(at)) || n.cars.stream().anyMatch(d -> d.car.squaredDistanceTo(at) < 14 * 14)) continue;
                if (!w.getEntitiesByClass(LivingEntity.class, new net.minecraft.util.math.Box(at, at).expand(6, 3, 6), e -> true).isEmpty() || seen(w, at)) continue;
                String m = MODELS[w.random.nextInt(MODELS.length)];
                Car c = Car.put(w, m, COLOURS[w.random.nextInt(COLOURS.length)], at, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), true);
                if (c == null) {
                    if (noneSaid++ == 0) KataCore.LOG.info("There's no car called {} yet", m);
                    continue;
                }
                n.cars.add(new Driver(c, m, l, s, w.random));
                break;
            }
        }
    }

    private static void tick(MinecraftServer s) {
        now = s.getTicks();
        int is = CityPlan.PLACED.hashCode() | 1; // (something's been built, moved or cleared)
        if (now % 20 == 0 && is != read) {
            read = is;
            read(s);
        }
        NETS.forEach((w, n) -> {
            if (n.lanes.isEmpty()) return;
            if (net.pglol.kata.Stage.closed) n.cars.forEach(d -> d.car.discard());
            n.cars.removeIf(d -> d.car.isRemoved());
            if (net.pglol.kata.Stage.closed) return;
            if (!n.cars.isEmpty() || !n.people.isEmpty()) look(w, n);
            for (int i = 0; i < n.cars.size(); i++) n.cars.get(i).tick(w, n, i);
            if (now % 20 == 0) keep(w, n);
            if (show && now % 10 == 0) for (Lane l : n.lanes) for (double q = 0; q < l.length(); q += 2) {
                Vec3d p = l.at(q);
                w.spawnParticles(KataFx.SPARK, p.x, p.y + .2, p.z, 1, 0, 0, 0, 0);
            }
        });
    }
}
