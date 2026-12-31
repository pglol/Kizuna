package net.pglol.katamod;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.pglol.kata.Dummy;
import net.pglol.kata.Looks;
import net.pglol.katamod.CityPlan.Spot;
import net.pglol.katamod.People.Person;
import net.pglol.katamod.Talk.Choice;
import net.pglol.katamod.Talk.Line;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * People who are in town the way a player is: running everywhere, over the roofs when there's a way up, stopping for no reason,
 * going after the crews wherever they find them, now and then after each other, and once in a while after a player they see.
 * The same two dozen, by name; put one down and they're about again a couple of minutes later, somewhere else.
 */
final class Rovers {
    private Rovers() {}

    private static final int EACH = 5, MOST = 14;
    private static final double GONE = 92;
    /** People in town going for each other is a rare thing to see: one lot at a time, and then nothing for this long (and up to twice it). */
    private static final int QUIET = 20 * 60 * 9;
    private static int nextBrawl = -1;

    /** One of them, whether or not they're about just now. */
    private static final class One {
        final Person who;
        final String line;
        Rover here;
        int backAt;

        One(Person who, String line) {
            this.who = who;
            this.line = line;
        }
    }

    /** A move over the roofs: from the edge of one (-1: the street) to another. `up`: a wall to go up. */
    private record Run(boolean up, BlockPos a, BlockPos b, int from, int to) { }

    private static final List<One> ALL = new ArrayList<>();
    private static List<Run> RUNS;
    private static CityPlan.Placed laid;

    static void register() {
        String[] names = {"Fujii Ren", "Mizuno Kai", "Hamada Yuki", "Ishida Tsukasa", "Nakagawa Mio", "Morimoto Dai", "Aoyama Ritsu", "Shibata Goro", "Okamoto Hina", "Miura Sena", "Kanda Itsuki", "Matsui Rei",
            "Yamashita Kou", "Ohno Sayaka", "Nakano Shin", "Sugimoto Aki", "Takagi Hayate", "Kudo Mei", "Hori Subaru", "Uchiyama Eito", "Kinoshita Ran", "Otani Jiro", "Kuroda Tama", "Baba Kosuke"};
        String[] lines = {"Can't stop. Racing someone. They don't know yet.", "You on the roofs much? Best way across town.", "Tetsu lot are by the works again. I might go and say hello.",
            "I'm getting better. Ask anyone. Actually don't ask Sho.", "There's a way up behind the baths. Try it.", "If I run at you later, it's nothing personal.", "Somebody took my money by the canal. I'm going to get it back.",
            "You want to go a round? Say so and I'll put my hands up."};
        Random r = Random.create(20261230L);
        int[] clothes = {Looks.HOODIE, Looks.TRACKSUIT, Looks.TEE, Looks.BOMBER, Looks.GI, Looks.TRACKSUIT, Looks.HOODIE, Looks.GAKURAN_OPEN};
        for (int i = 0; i < names.length; i++)
            ALL.add(new One(new Person(names[i], Looks.any(r, clothes[i % clothes.length], r.nextInt(12)), 0.95f + r.nextFloat() * 0.12f, new int[] {1, 2, 2, 3, 1, 2}[i % 6], null), lines[i % lines.length]));
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (net.pglol.kata.Stage.closed) return;
            if (Town.w != null && Town.ready() && s.getTicks() % 10 == 0) keep(Town.w, s.getTicks());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> ALL.forEach(o -> {
            o.here = null;
            o.backAt = 0;
            nextBrawl = -1;
        }));
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").then(CommandManager.literal("rovers").requires(s -> s.hasPermissionLevel(2)).executes(c -> {
            int n = 0;
            for (One o : ALL) if (o.here != null) {
                n++;
                c.getSource().sendFeedback(() -> Text.literal(o.here.tell()), false);
            }
            int all = n;
            c.getSource().sendFeedback(() -> Text.literal(all + " of " + ALL.size() + " about."), false);
            return n;
        }).then(CommandManager.argument("name", StringArgumentType.greedyString()).executes(c -> { // (set on whoever asked, to see how it goes)
            ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
            for (One o : ALL) if (o.here != null && o.who.name().equalsIgnoreCase(StringArgumentType.getString(c, "name"))) {
                o.here.hunt(p);
                return 1;
            }
            return 0;
        })))));
    }

    private static List<Run> runs() {
        CityPlan.Placed p = CityPlan.PLACED.get("town_ground");
        if (p == null) return List.of();
        if (RUNS != null && p.equals(laid)) return RUNS;
        List<Run> out = new ArrayList<>();
        try (var in = Rovers.class.getResourceAsStream("/city/town_ground.runs")) {
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] a = l.trim().split(" ");
                if (a.length < 9) continue;
                int[] n = new int[8];
                for (int i = 0; i < 8; i++) n[i] = Integer.parseInt(a[i + 1]);
                out.add(new Run(a[0].equals("up"), new BlockPos(p.x() + n[0], p.y() + n[1], p.z() + n[2]), new BlockPos(p.x() + n[3], p.y() + n[4], p.z() + n[5]), n[6], n[7]));
            }
        } catch (IOException e) {
            net.pglol.kata.KataCore.LOG.warn("The ways over the roofs can't be read", e);
        }
        laid = p;
        return RUNS = out;
    }

    private static void keep(ServerWorld w, int now) {
        List<ServerPlayerEntity> ps = w.getPlayers(p -> !p.isSpectator() || w.getPlayers().size() == 1);
        int about = 0;
        for (One o : ALL) {
            if (o.here == null) continue;
            Dummy d = o.here.d;
            if (d.isDead()) o.backAt = now + 20 * 100;
            else if (!d.isRemoved() && ps.stream().noneMatch(p -> p.squaredDistanceTo(d) < GONE * GONE)) d.discard();
            if (d.isRemoved() || d.isDead()) {
                o.here = null;
                continue;
            }
            about++;
            o.here.mind();
        }
        if (now % 40 != 0) return;
        for (ServerPlayerEntity p : ps) {
            if (about >= MOST) return;
            if (ALL.stream().filter(o -> o.here != null && o.here.d.squaredDistanceTo(p) < GONE * GONE).count() >= EACH) continue;
            Spot s = Walks.from(w, p, Walks.all(w, w.random.nextBoolean() ? "pave" : "walk"), 34, 70);
            List<One> free = ALL.stream().filter(o -> o.here == null && now >= o.backAt).toList();
            if (s == null || free.isEmpty()) continue;
            One o = free.get(w.random.nextInt(free.size()));
            Dummy d = People.make(w, s.at(), w.random.nextFloat() * 360, o.who);
            Rover r = new Rover(d, o.line, 50 + w.random.nextInt(260));
            d.life = r;
            d.ways(true, true);
            w.spawnEntity(d);
            o.here = r;
            about++;
        }
    }

    static final class Rover implements Dummy.Life, Money.Purse {
        final Dummy d;
        private final String line;
        int purse;
        private final Walks.Way way = new Walks.Way();
        private BlockPos to;
        private Run run;
        /** Which part of a move over the roofs: 0 to the edge, 1 at it (up the wall, or in the air). */
        private int part, partAt;
        /** The roof they're on (-1: the street), and how many more they mean to cross. */
        private int roof = -1, more;
        private LivingEntity quarry;
        private int since, idle, pose, fleeing, stuck;
        private Vec3d last = Vec3d.ZERO;
        private double speed = 0.3;
        private ServerPlayerEntity with;

        Rover(Dummy d, String line, int purse) {
            this.d = d;
            this.line = line;
            this.purse = purse;
        }

        @Override
        public int purse() {
            return purse;
        }

        @Override
        public void emptied() {
            purse = 0;
        }

        String tell() {
            return d.getName().getString() + " " + d.getBlockPos().toShortString() + (d.inFight() ? " fighting " + d.foe().getName().getString() : quarry != null ? " after " + quarry.getName().getString()
                : fleeing > d.age ? " getting away" : run != null ? (run.up ? " going up" : " over the roofs") : to != null ? " running" : " standing about") + (roof >= 0 ? " (up on " + roof + ")" : "");
        }

        void hunt(LivingEntity e) {
            drop();
            quarry = e;
            since = d.age;
        }

        private void drop() {
            way.drop();
            to = null;
            run = null;
        }

        @Override
        public boolean provoked(Dummy d, LivingEntity by) {
            if (with != null) Talk.end(with);
            with = null;
            drop();
            quarry = null;
            return true;
        }

        @Override
        public boolean talk(Dummy d, ServerPlayerEntity by) {
            if (quarry != null || fleeing > d.age || !d.isOnGround()) return false;
            with = by;
            d.stand();
            Talk.open(by, d, "", new Line(line, new Choice("Fight me.", p -> {
                Talk.end(p);
                Muggers.picked(p);
                d.engage(p, 20 * 90);
                return null;
            }), new Choice("See you around.", p -> null)));
            return true;
        }

        /** Looked in on even in a fight: badly hurt, some of them know when to go. */
        void mind() {
            if (!d.inFight() || d.getHealth() > d.getMaxHealth() * 0.25f || fleeing != 0 || d.down() > 0) return;
            if (d.getRandom().nextBoolean()) {
                fleeing = -1; // (this one sees it out)
                return;
            }
            LivingEntity by = d.foe();
            d.calm();
            fleeing = d.age + 20 * 12;
            quarry = null;
            Spot s = Walks.on((ServerWorld) d.getWorld(), d.getPos(), by == null ? null : d.getPos().subtract(by.getPos()).multiply(1, 0, 1), 20, 50);
            drop();
            to = s == null ? null : s.stand();
            speed = 0.36;
        }

        @Override
        public void tick(Dummy d) {
            d.fallDistance = 0;
            ServerWorld w = (ServerWorld) d.getWorld();
            Random r = d.getRandom();
            if (d.age % 25 == 0 && d.getHealth() < d.getMaxHealth()) d.heal(1);
            if (fleeing > 0 && d.age > fleeing || fleeing < 0 && d.getHealth() > d.getMaxHealth() * 0.6f) fleeing = 0;
            if (with != null) {
                if (Talk.with(with, d) && with.isAlive() && with.squaredDistanceTo(d) < 6 * 6) {
                    Townsfolk.Folk.face(d, with);
                    return;
                }
                if (Talk.with(with, d)) Talk.end(with);
                with = null;
            }
            if (fleeing <= 0 && quarry == null && (d.age + d.getId()) % 20 == 0 && d.isOnGround() && (run == null || part == 0)) spot(w, r);
            // Getting nowhere: whatever it was, something else.
            if (d.age % 100 == 0) {
                if ((to != null || run != null) && d.getPos().squaredDistanceTo(last) < 1) {
                    drop();
                    roof = -1;
                    idle = d.age + 20 + r.nextInt(40);
                    if (++stuck > 2 && !Walks.seen(w, d.getPos(), 12, 60)) d.discard(); // (nobody'll miss them)
                } else stuck = 0;
                last = d.getPos();
            }
            if (run != null && part == 0 && roof >= 0 && run.a.getY() - d.getY() > 3) { // came off it
                drop();
                roof = -1;
            }
            if (quarry != null) {
                hunting();
                return;
            }
            if (run != null) {
                over(r);
                return;
            }
            if (to != null) {
                int how = way.step(d, to, speed, true);
                if (how == 0) return;
                to = null;
                if (how < 0 && roof >= 0) down(w);
                if (how > 0 && r.nextInt(4) == 0) {
                    idle = d.age + 50 + r.nextInt(160);
                    pose = r.nextInt(3) == 0 ? Dummy.PHONE : r.nextBoolean() ? Dummy.POCKETS : 0;
                }
                return;
            }
            if (d.age < idle) {
                d.stand();
                d.busyWith(pose);
                return;
            }
            d.busyWith(0);
            next(w, r);
        }

        /** Somebody in sight worth a fight? */
        private void spot(ServerWorld w, Random r) {
            int now = w.getServer().getTicks();
            if (nextBrawl < 0) nextBrawl = now + QUIET / 2 + r.nextInt(QUIET);
            if (now >= nextBrawl && d.getHealth() >= d.getMaxHealth() * 0.7f)
                for (Dummy o : w.getEntitiesByClass(Dummy.class, d.getBoundingBox().expand(20, 5, 20), o -> o != d && o.isAlive() && o.down() <= 0 && !o.inFight() && !o.friendly(d))) {
                    boolean crew = o.life instanceof Townsfolk.Folk f && f.fights || o.life instanceof Muggers.Mugger;
                    if (!crew && !(o.life instanceof Rover x && x.fleeing <= 0) || r.nextFloat() > 0.1f || !d.canSee(o)) continue;
                    nextBrawl = now + QUIET + r.nextInt(QUIET);
                    hunt(o);
                    return;
                }
            for (ServerPlayerEntity p : w.getPlayers()) {
                if (p.squaredDistanceTo(d) > 18 * 18 || Math.abs(p.getY() - d.getY()) > 5 || r.nextFloat() > 0.012f || !Muggers.fair(p) || !d.canSee(p)) continue;
                Muggers.picked(p);
                Muggers.say(p, d, new String[] {"You. Right now.", "I've been looking for a fight all day.", "Let's see what you've got.", "Hands up. Come on."}[r.nextInt(4)]);
                hunt(p);
                return;
            }
        }

        private void hunting() {
            LivingEntity q = quarry;
            if (!q.isAlive() || q.isRemoved() || q.isSpectator() || d.age - since > 20 * 12 || q.squaredDistanceTo(d) > 34 * 34) {
                quarry = null;
                way.drop();
                return;
            }
            if (q.squaredDistanceTo(d) < 5 * 5 && d.isOnGround()) {
                quarry = null;
                way.drop();
                d.engage(q, 20 * 60);
                if (q instanceof Dummy o) o.engage(d, 20 * 60);
                return;
            }
            if (way.after(d, q.getBlockPos(), 0.34) < 0) quarry = null;
        }

        /** Where to now: along the street, up onto the roofs if there's a way by, or on over them. */
        private void next(ServerWorld w, Random r) {
            speed = 0.27 + r.nextFloat() * 0.09;
            if (roof >= 0) {
                List<Run> on = new ArrayList<>();
                if (more-- > 0) for (Run x : runs()) if (!x.up && x.from == roof && w.isChunkLoaded(x.b.getX() >> 4, x.b.getZ() >> 4)) on.add(x);
                if (on.isEmpty()) down(w);
                else begin(on.get(r.nextInt(on.size())));
                return;
            }
            if (r.nextInt(5) < 2) {
                List<Run> up = new ArrayList<>();
                if (d.age > upAgain) for (Run x : runs()) if (x.up && x.to != wasOn && onward(x.to) && x.a.getSquaredDistance(d.getPos()) < 36 * 36 && w.isChunkLoaded(x.b.getX() >> 4, x.b.getZ() >> 4)) up.add(x);
                if (!up.isEmpty()) {
                    more = 2 + r.nextInt(7);
                    upAgain = d.age + 20 * (50 + r.nextInt(70)); // (up there now and then: not up and down all day)
                    begin(up.get(r.nextInt(up.size())));
                    return;
                }
            }
            Spot s = Walks.on(w, d.getPos(), d.getRotationVector().multiply(1, 0, 1), 22, 55);
            if (s == null) idle = d.age + 60;
            else to = s.stand();
        }

        private int upAgain = 20 * 15, wasOn = -1;

        /** Somewhere to go on to from there (or it's up one side and straight down again). */
        private static boolean onward(int roof) {
            for (Run x : runs()) if (!x.up && x.from == roof && x.to != roof) return true;
            return false;
        }

        private void begin(Run x) {
            run = x;
            part = 0;
            way.drop();
        }

        /** Off the roof: the way somebody goes up onto this one, the other way round; or just over the edge. */
        private void down(ServerWorld w) {
            Run best = null;
            for (Run x : runs()) if (x.up && x.to == roof && (best == null || x.b.getSquaredDistance(d.getPos()) < best.b.getSquaredDistance(d.getPos()))) best = x;
            if (best != null && more > -4) begin(new Run(false, best.b, best.a, roof, -1));
            else {
                Spot s = Walks.on(w, d.getPos(), null, 6, 40);
                if (s != null) d.leap(d.getPos().add(s.at().subtract(d.getPos()).multiply(1, 0, 1).normalize().multiply(4)).subtract(0, 3, 0));
                roof = -1;
                idle = d.age + 30;
            }
        }

        private void over(Random r) {
            Walks.on(d);
            if (part == 0) {
                int how = way.step(d, run.a, speed, true);
                if (how == 0) return;
                if (how < 0) {
                    run = null;
                    if (roof >= 0) down((ServerWorld) d.getWorld());
                    else idle = d.age + 20;
                    return;
                }
                part = 1;
                partAt = d.age;
                if (!run.up && run.b.getY() - run.a.getY() <= 1) d.leap(run.b.toBottomCenterPos());
                return;
            }
            Vec3d b = run.b.toBottomCenterPos();
            boolean wall = run.up || run.b.getY() - run.a.getY() > 1;
            if (d.isOnGround() && d.age - partAt > 4 && Math.abs(d.getY() - b.y) < 1.1 && d.getPos().subtract(b).horizontalLengthSquared() < 3 * 3 && !d.scaling()) {
                roof = run.to;
                if (roof >= 0) wasOn = roof;
                run = null;
                if (r.nextInt(8) == 0) idle = d.age + 30 + r.nextInt(70);
                return;
            }
            if (d.age - partAt > (wall ? 160 : 60)) { // didn't come off: wherever this is, it isn't there
                run = null;
                roof = d.getY() - 1.2 > b.y || d.getY() < b.y - 1.2 ? -1 : roof;
                d.offWalls();
                return;
            }
            if (wall) d.run(b, 0.3);
            else if (d.isOnGround() && d.age - partAt > 8) d.run(b, 0.25);
        }
    }
}
