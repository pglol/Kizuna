package net.pglol.katamod;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.pglol.kata.Dummy;
import net.pglol.kata.Looks;
import net.pglol.katamod.CityPlan.Spot;
import net.pglol.katamod.People.Person;
import net.pglol.katamod.Talk.Choice;
import net.pglol.katamod.Talk.Line;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Whoever's waiting down the alleys. One to three of them against the wall, not in every alley and not every night the same.
 * Go by and they only look. Go in where they are and now and then, not often, they come at you for what's in your pocket. And sometimes one just strolls out, hands in
 * his, slow, right up to you; those hands stay there till he shoves you or you walk into him.
 * What they take they run with. Put them down and it's all on the ground, with whatever else they had.
 * They come after you together and give it up together: when you're down, when you're well away, or when they haven't got near you
 * for a while. Then it's back to their alley on foot. Nobody's ever taken away where they could be seen (Walks.mayGo).
 */
final class Muggers {
    private Muggers() {}

    private static final double NEAR = 46, GONE = 74;

    /** One alley's lot. */
    private static final class Gang {
        final Spot at;
        final List<Mugger> all = new ArrayList<>();
        int backAt;
        /** Who they're all after (null: nobody), when one of them last got near, and since when he's been too far off. */
        ServerPlayerEntity after;
        int contact, farSince;
        /** One of them's been put down: others take the alley over, once it's been quiet and there's nobody by. */
        boolean fewer;
        /** How many lots there have been before these: never the same faces straight back. */
        int lot;

        Gang(Spot at) {
            this.at = at;
        }
    }

    private static final Map<BlockPos, Gang> GANGS = new HashMap<>();
    /** When someone last had a fight picked with them, by anyone: nobody else does for a while. */
    private static final Map<UUID, Integer> PICKED = new HashMap<>();
    private static final int BREATHER = 20 * 240;
    /** When someone was last come at out of an alley, and how long it is before anyone else tries: it's a thing that happens now and then. */
    private static final Map<UUID, Integer> MUGGED = new HashMap<>();
    private static final int AGAIN = 20 * 60 * 15, AGAIN_DARK = 20 * 60 * 9;

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (net.pglol.kata.Stage.closed) return;
            if (Town.w != null && Town.ready() && s.getTicks() % 10 == 0) keep(Town.w, s.getTicks());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            GANGS.clear();
            PICKED.clear();
            MUGGED.clear();
        });
        // Where they are; and the nearest of them sent at you, to see how it goes.
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").then(CommandManager.literal("muggers").requires(s -> s.hasPermissionLevel(2)).executes(c -> {
            int n = 0;
            for (Gang g : GANGS.values()) for (Mugger m : g.all) {
                n++;
                c.getSource().sendFeedback(() -> Text.literal(m.tell()), false);
            }
            int all = n;
            c.getSource().sendFeedback(() -> Text.literal(all + " in the alleys near anyone."), false);
            return n;
        }).then(CommandManager.literal("stroll").executes(c -> send(c.getSource().getPlayerOrThrow(), STROLL)))
            .then(CommandManager.literal("solo").executes(c -> { // (the next lot to come at you, if there's one of them strong enough)
                Solo.sure(c.getSource().getPlayerOrThrow());
                return 1;
            }))
            .then(CommandManager.literal("rob").executes(c -> send(c.getSource().getPlayerOrThrow(), RUN)))
            .then(CommandManager.literal("rush").executes(c -> send(c.getSource().getPlayerOrThrow(), RUSH))))));
        // Down, and robbed where they lie.
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            if (e instanceof ServerPlayerEntity p && source.getAttacker() instanceof Dummy d && d.life instanceof Mugger m) m.rob(d, p);
        });
    }

    private static int send(ServerPlayerEntity p, int how) {
        Mugger best = null;
        for (Gang g : GANGS.values()) for (Mugger m : g.all) if (best == null || m.d.squaredDistanceTo(p) < best.d.squaredDistanceTo(p)) best = m;
        if (best == null || best.d.squaredDistanceTo(p) > 22 * 22) return 0;
        if (how == RUN) {
            best.rob(best.d, p);
            return 1;
        }
        for (Mugger m : how == RUSH ? best.gang.all : List.of(best)) m.go(how, p);
        return 1;
    }

    // ---- fair game (for everyone who picks fights in town, not only these)

    /** Someone a fight can be picked with, just now. */
    static boolean fair(ServerPlayerEntity p) {
        if (!p.isAlive() || p.isCreative() || p.isSpectator() || p.age < 20 * 40 || Tutorial.in(p) || net.pglol.katamod.story.Waking.in(p) || p.isSleeping() || p.hasVehicle()) return false;
        if (p.server.getTicks() - PICKED.getOrDefault(p.getUuid(), -99999) < BREATHER) return false;
        return p.getWorld().getEntitiesByClass(Dummy.class, p.getBoundingBox().expand(24), d -> d.foe() == p).isEmpty();
    }

    static void picked(ServerPlayerEntity p) {
        PICKED.put(p.getUuid(), p.server.getTicks());
    }

    /** Said to one person, by someone near them. */
    static void say(ServerPlayerEntity to, Dummy by, String what) {
        to.sendMessage(Text.literal(by.getName().getString() + "  ").formatted(Formatting.GRAY).append(Text.literal(what).withColor(0xF2ECE0)), false);
    }

    // ---- who's down there

    private static void keep(ServerWorld w, int now) {
        List<ServerPlayerEntity> ps = w.getPlayers();
        if (ps.isEmpty()) return;
        double hour = Residents.hour(w);
        boolean dark = hour < 6 || hour >= 18.5;
        long shift = Math.floorDiv(w.getTimeOfDay() + 6000, 12000L);
        for (Spot s : Walks.all(w, "alley")) {
            Gang g = GANGS.computeIfAbsent(s.stand(), k -> new Gang(s));
            g.all.removeIf(m -> {
                if (m.d.isDead()) {
                    g.backAt = now + 20 * 60 * 6; // (beaten: that alley's quiet for a bit)
                    g.fewer = true;
                } else if (!m.d.isRemoved() && (Walks.left(w, m.d, GONE) || g.fewer && g.after == null && now >= g.backAt && m.what == LURK && Walks.mayGo(w, m.d))) m.d.discard(); // (and with whatever they'd taken)
                if (m.d.isRemoved() || m.d.isDead()) m.square();
                return m.d.isRemoved() || m.d.isDead();
            });
            Random r = Random.create(s.stand().asLong() * 31 + shift);
            r.nextInt();
            if (!g.all.isEmpty() || now < g.backAt || r.nextFloat() > (dark ? 0.45f : 0.2f) || !near(w, s.at(), NEAR) || near(w, s.at(), 15)
                || !w.shouldTickEntity(s.stand()) || Walks.seen(w, s.at(), 15, 32)) continue;
            if (g.fewer) g.lot++;
            g.fewer = false;
            if (g.lot > 0) r = Random.create(s.stand().asLong() * 31 + shift + g.lot * 7919L);
            int n = 1 + r.nextInt(dark ? 3 : 2);
            for (int i = 0; i < n; i++) {
                Vec3d side = Vec3d.fromPolar(0, s.yaw() + 90).multiply((i + 1) / 2 * (i % 2 == 0 ? 1.4 : -1.4));
                Vec3d at = s.at().add(side);
                BlockPos b = BlockPos.ofFloored(at);
                if (i > 0 && (!w.getBlockState(b).getCollisionShape(w, b).isEmpty() || !w.getBlockState(b.up()).getCollisionShape(w, b.up()).isEmpty() || w.getBlockState(b.down()).getCollisionShape(w, b.down()).isEmpty())) continue;
                int accent = new int[] {Looks.INK, Looks.SLATE, Looks.EARTH, Looks.INK}[r.nextInt(4)];
                Person who = People.rough(r, accent);
                Dummy d = People.make(w, at, s.yaw(), who);
                d.side = "alley" + s.stand().asLong();
                d.together = 2;
                Mugger m = new Mugger(g, d, at, s.yaw(), i, 90 + r.nextInt(420));
                d.life = m;
                Finds.maybe(d, r, i == 0 ? 0.35f : 0.12f);
                d.ways(true, true);
                w.spawnEntity(d);
                g.all.add(m);
            }
        }
        for (Gang g : GANGS.values()) {
            if (g.all.isEmpty()) continue;
            for (Mugger m : g.all) m.mind(w);
            chase(w, g, now);
            look(w, g, now, dark);
        }
    }

    /** This far off, for this long, and they let it go; or this long without any of them getting near. */
    private static final double LOST = 40;
    private static final int LOST_FOR = 60, COLD = 20 * 30;

    /** All of them after the one person: kept up together, and over for all of them at once. */
    private static void chase(ServerWorld w, Gang g, int now) {
        ServerPlayerEntity p = null;
        for (Mugger m : g.all) if (m.what == RUSH && m.on != null) p = m.on;
        if (p != null && p != g.after) {
            g.after = p;
            g.contact = now;
            g.farSince = 0;
        }
        if (g.after == null) return;
        ServerPlayerEntity q = g.after;
        boolean over = p == null || q.isRemoved() || !q.isAlive() || q.isCreative() || q.isSpectator();
        if (!over) {
            double near = 1e9;
            for (Mugger m : g.all) if (m.what == RUSH) {
                double far = m.d.distanceTo(q);
                near = Math.min(near, far);
                if (m.d.foe() == q && far < 12 || far < 9 && m.d.canSee(q)) g.contact = now;
            }
            if (near < LOST) g.farSince = 0;
            else if (g.farSince == 0) g.farSince = now;
            over = g.farSince > 0 && now - g.farSince >= LOST_FOR || now - g.contact > COLD;
        }
        if (!over) return;
        for (Mugger m : g.all) if (m.what == RUSH) {
            if (m.d.foe() == q) m.d.calm();
            m.go(BACK, null);
        }
        g.after = null;
        g.backAt = Math.max(g.backAt, now + 20 * 150); // (they've had enough for now)
        picked(q); // (and it's a while from here, not from when it started, till anyone else tries)
    }

    private static boolean near(ServerWorld w, Vec3d at, double far) {
        for (ServerPlayerEntity p : w.getPlayers()) if (p.squaredDistanceTo(at) < far * far) return true;
        return false;
    }

    /** Someone going by: what they'll do about it, made up once and stuck to. */
    private static void look(ServerWorld w, Gang g, int now, boolean dark) {
        Mugger a = g.all.get(0);
        if (a.what != LURK || a.d.inFight() || now < g.backAt) return;
        for (ServerPlayerEntity p : w.getPlayers()) {
            // (out on the street's nothing to them: it's whoever comes in where they are)
            if (p.squaredDistanceTo(a.d) > 6 * 6 || Math.abs(p.getY() - a.d.getY()) > 3 || !fair(p) || !a.d.canSee(p)) continue;
            g.backAt = now + 20 * 150; // (whatever it is, that's their mind made up about this one)
            float roll = w.random.nextFloat();
            if (roll < (dark ? 0.5f : 0.65f) || now - MUGGED.getOrDefault(p.getUuid(), -99999) < (dark ? AGAIN_DARK : AGAIN)) return; // just looks
            picked(p);
            MUGGED.put(p.getUuid(), now);
            if (roll < 0.78f) { // out they come, the lot of them
                say(p, a.d, new String[] {"Wallet. Now.", "Empty your pockets.", "Nobody's coming. Hand it over.", "That's a toll road you're on."}[w.random.nextInt(4)]);
                for (Mugger m : g.all) m.go(RUSH, p);
            } else a.go(STROLL, p); // one of them, in no hurry
            return;
        }
    }

    /** This far from whoever they robbed, nobody's catching them. */
    private static final double AWAY = 48;
    private static final int LURK = 0, STROLL = 1, RUSH = 2, RUN = 3, BACK = 4;

    static final class Mugger implements Dummy.Life, Money.Purse {
        final Gang gang;
        final Dummy d;
        final Vec3d at;
        final float yaw;
        final int n;
        int purse, what = LURK;
        private ServerPlayerEntity on;
        private int since, close, shoved = -1, waits, lost, rest;
        private float whole;
        private boolean robbed, broke, away;
        private final java.util.Set<java.util.UUID> robbedOf = new java.util.HashSet<>();
        private final Walks.Way way = new Walks.Way();
        private Spot to;
        private ServerPlayerEntity with;
        private Vec3d was = Vec3d.ZERO;

        Mugger(Gang gang, Dummy d, Vec3d at, float yaw, int n, int purse) {
            this.gang = gang;
            this.d = d;
            this.at = at;
            this.yaw = yaw;
            this.n = n;
            this.purse = purse;
        }

        @Override
        public int purse() {
            return purse;
        }

        @Override
        public void emptied() {
            purse = 0;
            square();
        }

        /** Nobody's money on him any more. */
        void square() {
            for (java.util.UUID u : robbedOf) Thief.tell(d.getServer() == null ? null : d.getServer().getPlayerManager().getPlayer(u), d.getId(), false);
            robbedOf.clear();
        }

        String tell() {
            return d.getName().getString() + " " + d.getBlockPos().toShortString() + " " + (d.inFight() ? "fighting" : new String[] {"waiting", "strolling out", "coming at someone", "getting away", "going back"}[what]) + ", " + Money.yen(purse);
        }

        void go(int how, ServerPlayerEntity p) {
            what = how;
            on = p;
            since = d.age;
            close = 0;
            shoved = -1;
            waits = 60 + d.getRandom().nextInt(90);
            lost = rest = 0;
            to = null;
            way.drop();
            if (p != null) was = p.getPos();
        }

        /** Seen the best of them go down: he's not coming back at anybody. */
        void scared() {
            go(BACK, null);
        }

        /** Hands out of his pockets. */
        private void hands(ServerPlayerEntity p) {
            whole = p.getHealth();
            picked(p);
            for (Mugger m : gang.all) if (m.what != RUN) {
                m.go(RUSH, p);
                m.whole = whole;
            }
            d.engage(p, 20 * 90);
        }

        @Override
        public boolean provoked(Dummy d, LivingEntity by) {
            if (with != null) Talk.end(with);
            with = null;
            if (by instanceof ServerPlayerEntity p && on != p) {
                on = p;
                whole = p.getHealth();
            }
            if (what != RUN) what = RUSH;
            return true; // (caught running with it, too: they've no choice then)
        }

        @Override
        public boolean talk(Dummy d, ServerPlayerEntity by) {
            if (what == RUN || what == RUSH) return false;
            with = by;
            d.stand();
            int ask = 200 + Math.floorMod(d.getId(), 5) * 50;
            Talk.open(by, d, "", new Line(what == STROLL ? "You're in my way. That costs." : "What're you looking at?",
                new Choice("Here. " + Money.yen(ask) + ".", p -> {
                    int got = Money.take(p, ask);
                    purse += got;
                    go(BACK, null);
                    return new Line(got == 0 ? "That's nothing. You've got nothing. Go home." : "See? Easy. Off you go.", new Choice("...", x -> null));
                }),
                new Choice("Make me.", p -> {
                    Talk.end(p);
                    hands(p);
                    return null;
                }),
                new Choice("I'm going.", p -> null)));
            return true;
        }

        /** Watched over even in the middle of a fight: when there's enough in it, they take it and go. */
        void mind(ServerWorld w) {
            // Too far off from whoever it was: they've got away with it, for good.
            if (!robbedOf.isEmpty() && !d.inFight()) {
                boolean near = false;
                for (java.util.UUID u : robbedOf) near |= w.getPlayerByUuid(u) instanceof ServerPlayerEntity p && p.squaredDistanceTo(d) < AWAY * AWAY;
                if (!near) {
                    for (java.util.UUID u : robbedOf) if (w.getServer().getPlayerManager().getPlayer(u) instanceof ServerPlayerEntity p) p.sendMessage(Text.literal("They got away.").withColor(0x8E887C), true);
                    square();
                    away = true;
                    go(BACK, null);
                }
            }
            if (Solo.one(d)) return; // (on his own, with the rest of them watching: he sees it through)
            if (d.foe() instanceof ServerPlayerEntity p && !robbed && p.squaredDistanceTo(d) < 2.4 * 2.4 && d.down() <= 0 && whole - p.getHealth() > p.getMaxHealth() * 0.4f && Money.of(p) > 0 && d.getRandom().nextInt(3) == 0) rob(d, p);
            else if (d.inFight() && !broke && d.getHealth() < d.getMaxHealth() * 0.22f) { // had enough
                broke = true;
                if (d.getRandom().nextInt(3) > 0) {
                    d.calm();
                    go(RUN, on);
                }
            }
        }

        void rob(Dummy d, ServerPlayerEntity p) {
            if (robbed) return;
            robbed = true;
            int got = Money.take(p, (int) MathHelper.clamp(Money.of(p) * 2 / 5, 60, 1500));
            purse += got;
            if (got > 0) {
                say(p, d, "Pleasure.");
                robbedOf.add(p.getUuid());
                Thief.tell(p, d.getId(), true);
            }
            for (Mugger m : gang.all) {
                m.d.calm();
                m.go(RUN, p);
            }
        }

        @Override
        public void tick(Dummy d) {
            d.fallDistance = 0;
            if (with != null) {
                if (Talk.with(with, d) && with.isAlive() && with.squaredDistanceTo(d) < 6 * 6) {
                    Townsfolk.Folk.face(d, with);
                    return;
                }
                if (Talk.with(with, d)) Talk.end(with);
                with = null;
            }
            if (on != null && (on.isRemoved() || !on.isAlive() || on.isCreative() || on.isSpectator() || on instanceof ServerPlayerEntity q && net.pglol.katamod.story.Waking.in(q)) && what != RUN) go(BACK, null);
            switch (what) {
                case STROLL -> stroll(d);
                case RUSH -> {
                    if (on == null) { // (when to give it up's for all of them: see chase)
                        go(BACK, null);
                        return;
                    }
                    d.busyWith(0);
                    if (d.squaredDistanceTo(on) < 4.5 * 4.5) {
                        if (whole <= 0) whole = on.getHealth();
                        d.engage(on, 20 * 90);
                    } else if (way.after(d, on.getBlockPos(), 0.3) < 0) { // (up where he can't get to: he waits for them to come down)
                        d.stand();
                        Townsfolk.Folk.face(d, on);
                    }
                }
                case RUN -> {
                    d.busyWith(0);
                    ServerWorld w = (ServerWorld) d.getWorld();
                    if (to == null) to = Walks.on(w, d.getPos(), on == null ? null : d.getPos().subtract(on.getPos()).multiply(1, 0, 1), 20, 48);
                    if (to == null || way.step(d, to.stand(), 0.31, true) != 0) to = null;
                    if (d.age - since > 20 * (on == null || !on.isAlive() ? 10 : robbedOf.isEmpty() ? 40 : 100)) go(BACK, null); // got away with it
                }
                case BACK -> {
                    d.busyWith(Dummy.POCKETS);
                    if (d.squaredDistanceTo(at) < 1.2) {
                        what = LURK;
                        robbed = broke = away = false;
                        whole = 0;
                    } else home(d);
                }
                default -> {
                    d.stand();
                    d.busyWith(n % 2 == 0 ? Dummy.POCKETS : Dummy.PHONE);
                    var p = d.getWorld().getClosestPlayer(d, 11);
                    if (p != null) d.getLookControl().lookAt(p, 10, 30); // (only the head: he doesn't move)
                    Townsfolk.Folk.turn(d, yaw);
                    if (d.age % 40 == 0 && d.getHealth() < d.getMaxHealth()) d.heal(1);
                }
            }
        }

        /** Back to where they stand: at a jog while it's far, a street at a time if there's no one way there, down off whatever they're up on. */
        private void home(Dummy d) {
            if (d.age < rest) {
                d.stand();
                return;
            }
            ServerWorld w = (ServerWorld) d.getWorld();
            boolean far = d.squaredDistanceTo(at) > 18 * 18;
            if (far) d.busyWith(0);
            BlockPos there = to != null ? to.stand() : BlockPos.ofFloored(at);
            int how = lost % 2 == 1 ? way.after(d, there, far ? 0.24 : 0.12) : way.step(d, there, far ? 0.24 : 0.09, far);
            if (how == 0 || how == 2) return;
            way.drop();
            if (how > 0 && to != null) { // (a street nearer)
                to = null;
                lost = 0;
                return;
            }
            lost++;
            to = lost % 4 < 2 ? null : Walks.on(w, d.getPos(), at.subtract(d.getPos()).multiply(1, 0, 1), 8, 40);
            rest = d.age + 20;
            if (lost > 8 && Walks.mayGo(w, d)) d.discard(); // (no way home at all: gone, but only when there's nobody to see it)
        }

        /** Slow, hands in his pockets, right up to you. They stay there unless somebody shoves somebody. */
        private void stroll(Dummy d) {
            ServerPlayerEntity p = on;
            Vec3d step = p.getPos().subtract(was).multiply(1, 0, 1);
            was = p.getPos();
            double far = Math.sqrt(d.squaredDistanceTo(p));
            if (shoved >= 0) { // it's landed: a beat, and then it's a fight
                Townsfolk.Folk.face(d, p);
                if (d.age - shoved > 11) hands(p);
                return;
            }
            if (far > 17 || Math.abs(p.getY() - d.getY()) > 3 || d.age - since > 20 * 30) {
                go(BACK, null);
                return;
            }
            d.busyWith(Dummy.POCKETS);
            Vec3d to = d.getPos().subtract(p.getPos()).multiply(1, 0, 1).normalize();
            if (far < 1.05 && step.length() > 0.07 && step.normalize().dotProduct(to) > 0.6) { // walked into
                say(p, d, "You want to try that again?");
                hands(p);
                return;
            }
            if (far > 1.5) {
                way.step(d, p.getBlockPos(), 0.055, false);
                if (d.age % 20 == 0 && far < 3) way.drop(); // (as they move)
                return;
            }
            Townsfolk.Folk.face(d, p);
            d.stand();
            if (close++ == 8) say(p, d, new String[] {"Evening.", "You dropped something?", "Lost?", "Nice shoes.", "Going somewhere?"}[Math.floorMod(d.getId(), 5)]);
            if (close < waits) return;
            if (d.getRandom().nextInt(5) < 3) { // he does the shoving
                d.busyWith(0);
                d.shove(p);
                shoved = d.age;
            } else {
                say(p, d, "Heh.");
                go(BACK, null);
            }
        }
    }
}
