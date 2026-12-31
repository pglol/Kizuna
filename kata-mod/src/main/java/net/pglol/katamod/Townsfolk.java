package net.pglol.katamod;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.pglol.kata.Dummy;
import net.pglol.kata.Looks;
import net.pglol.katamod.People.Crew;
import net.pglol.katamod.People.Person;
import net.pglol.katamod.Talk.Choice;
import net.pglol.katamod.Talk.Line;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/**
 * The people of the town. Walkers keep to the pavements and the crossings, going about their day; the
 * rest have a place of their own (behind a counter, in the school yard, wherever their crew hangs out).
 * Only those near a player exist at all. They look up at someone passing, stand and talk, stop to watch
 * a fight from a distance, and run if they're hit; a crew doesn't run.
 */
final class Townsfolk {
    private Townsfolk() {}

    /** How many walk near each player, and at most in all; how far off they come and go. */
    private static final int EACH = 14, MOST = 44;
    private static final double NEAR = 30, FAR = 62, GONE = 84;

    /** Someone with a place: who, what they are, where, which way they face, what they say. */
    private static final class Post {
        final Person who;
        final String role;
        final Vec3d at;
        final float yaw;
        final BiFunction<Folk, ServerPlayerEntity, Line> says;
        Dummy here;
        int backAt;

        Post(Person who, String role, Vec3d at, float yaw, BiFunction<Folk, ServerPlayerEntity, Line> says) {
            this.who = who;
            this.role = role;
            this.at = at;
            this.yaw = yaw;
            this.says = says;
        }
    }

    private static final List<Post> POSTS = new ArrayList<>();
    private static final List<Dummy> WALKERS = new ArrayList<>();

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (Town.w != null && Town.ready() && s.getTicks() % 10 == 0) keep(Town.w, s.getTicks());
        });
        Auras.FELT.register((from, by, strength) -> {
            if (by instanceof Dummy d && d.life instanceof Folk f && !d.inFight()) f.feel(d, from, strength);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            POSTS.clear();
            WALKERS.clear();
        });
    }

    // ---- who's about

    private static void keep(ServerWorld w, int now) {
        if (POSTS.isEmpty()) posts();
        List<ServerPlayerEntity> ps = w.getPlayers(p -> !p.isSpectator() || w.getPlayers().size() == 1);
        for (Post p : POSTS) {
            boolean near = ps.stream().anyMatch(x -> x.squaredDistanceTo(p.at) < FAR * FAR);
            if (p.here != null && p.here.isRemoved()) {
                // Beaten: away a few minutes. (Only out of range: straight back when someone is.)
                if (p.here.isDead()) p.backAt = now + 20 * 180;
                p.here = null;
            }
            if (p.here == null && near && now >= p.backAt && w.shouldTickEntity(BlockPos.ofFloored(p.at))) {
                Folk f = new Folk(p.role, p.at, p.yaw, p.who.crew() != null, p.says, w.random.nextInt());
                p.here = born(w, p.at, p.yaw, p.who, f);
            } else if (p.here != null && !p.here.inFight() && ps.stream().noneMatch(x -> x.squaredDistanceTo(p.at) < GONE * GONE || x.squaredDistanceTo(p.here) < GONE * GONE)) {
                p.here.discard();
                p.here = null;
            }
        }
        WALKERS.removeIf(d -> {
            if (!d.isRemoved() && !d.inFight() && ps.stream().noneMatch(x -> x.squaredDistanceTo(d) < GONE * GONE)) d.discard();
            return d.isRemoved();
        });
        for (ServerPlayerEntity p : ps) {
            if (WALKERS.size() >= MOST) break;
            long about = WALKERS.stream().filter(d -> d.squaredDistanceTo(p) < GONE * GONE).count();
            if (about < EACH) arrive(w, p);
        }
    }

    /** Those with a name and a place, near someone focusing: who they are and what (see TownFocus). */
    static void known(ServerPlayerEntity p, java.util.function.Consumer<net.pglol.kata.api.KataApi.Mark> out) {
        for (Post o : POSTS) {
            if (o.here == null || o.here.isRemoved() || o.role.isEmpty() || o.here.squaredDistanceTo(p) > 40 * 40) continue;
            String what = o.who.crew() != null ? "不良" : switch (o.role) {
                case "Student" -> "生徒";
                case "Teacher" -> "先生";
                case "Budokan steward" -> "道場";
                default -> "店";
            };
            out.accept(new net.pglol.kata.api.KataApi.Mark(net.pglol.kata.api.KataApi.Mark.PERSON, o.here.getPos().add(0, o.here.getHeight() + 0.25, 0), o.who.crew() != null ? 0xE2564A : 0xE0A64A, o.who.name(), what));
        }
    }

    private static Dummy born(ServerWorld w, Vec3d at, float yaw, Person who, Folk f) {
        // On whatever's underfoot there (a pavement's a half step up).
        BlockPos foot = BlockPos.ofFloored(at.x, at.y, at.z);
        var shape = w.getBlockState(foot).getCollisionShape(w, foot);
        at = new Vec3d(at.x, foot.getY() + (shape.isEmpty() ? 0 : shape.getMax(Direction.Axis.Y)), at.z);
        Dummy d = People.make(w, at, yaw, who);
        d.life = f;
        d.mortal = f.fights; // (nobody passing by is ever killed)
        d.ways(true, true);
        w.spawnEntity(d);
        return d;
    }

    /** One more walker, somewhere up the street from someone: far enough, and not right in front of them. */
    private static void arrive(ServerWorld w, ServerPlayerEntity p) {
        Random r = w.random;
        for (int tries = 0; tries < 24; tries++) {
            int i = r.nextInt(4), j = r.nextInt(4), k = r.nextInt(4);
            if (shut(i, j, k)) continue;
            Vec3d a = corner(i, j, k), b = corner(i, j, k + 1 & 3), at = a.lerp(b, 0.08 + r.nextFloat() * 0.84);
            double far = at.distanceTo(p.getPos());
            if (far < NEAR || far > FAR || !w.shouldTickEntity(BlockPos.ofFloored(at))) continue;
            Vec3d to = at.subtract(p.getEyePos()).normalize();
            if (far < 46 && to.dotProduct(p.getRotationVector()) > 0.2) continue;
            if (w.getPlayers().stream().anyMatch(o -> o != p && o.squaredDistanceTo(at) < NEAR * NEAR)) continue;
            BlockPos feet = BlockPos.ofFloored(at);
            if (!w.getBlockState(feet.up()).isAir() || !w.getBlockState(feet.up(2)).isAir()) continue; // (a lamp, a pole)
            boolean student = (i == 1 || i == 2) && j <= 2 && r.nextInt(3) > 0;
            Folk f = new Folk(student ? "Student" : "", null, 0, false, Townsfolk::smallTalk, r.nextInt());
            f.i = i;
            f.j = j;
            f.k = r.nextBoolean() ? k : k + 1 & 3;
            Vec3d go = corner(i, j, f.k);
            WALKERS.add(born(w, at, People.facing(at, go), People.anyone(r, student), f));
            return;
        }
    }

    // ---- the pavements: round each block, corner to corner, and over the crossings

    /** A corner of the pavement round block (i, j): 0 north-west, then clockwise. */
    static Vec3d corner(int i, int j, int k) {
        double x = k == 0 || k == 3 ? Town.lx(i) - 2 : Town.lx(i) + Town.LOT + 2, z = k < 2 ? Town.lz(j) - 2 : Town.lz(j) + Town.LOT + 2;
        return new Vec3d(x, Town.G + 0.5, z);
    }

    /** The side from corner k to the next isn't there: the school's grounds take in the street between its two blocks. */
    private static boolean shut(int i, int j, int k) {
        return j == 1 && (i == 1 && k == 1 || i == 2 && k == 3);
    }

    // ---- a life in town

    static final class Folk implements Dummy.Life {
        final String role;
        final Vec3d post;
        final float yaw;
        final boolean fights;
        final BiFunction<Folk, ServerPlayerEntity, Line> says;
        /** Their own number: what they talk about, how fast they walk. */
        final int seed;
        /** Where a walker's going: a corner of a block, and the steps on the way there. */
        int i, j, k;
        private final ArrayDeque<Vec3d> way = new ArrayDeque<>();
        private int waitUntil, runUntil, stuck, askedAt;
        /** Something in the air: whose it is, how strong it is here (0..1), and till when it holds them. */
        LivingEntity unease;
        double dread;
        private int uneasyUntil, noticed;
        private LivingEntity from, watching;
        private ServerPlayerEntity with;
        Dummy self;
        /** A day of their own to get on with (see Residents): neither a place to stand nor the pavements to walk. */
        Residents.Routine routine;

        Folk(String role, Vec3d post, float yaw, boolean fights, BiFunction<Folk, ServerPlayerEntity, Line> says, int seed) {
            this.role = role;
            this.post = post;
            this.yaw = yaw;
            this.fights = fights;
            this.says = says;
            this.seed = seed;
        }

        @Override
        public boolean provoked(Dummy d, LivingEntity by) {
            if (with != null) Talk.end(with);
            with = null;
            if (fights) return true;
            from = by;
            runUntil = d.age + 160;
            return false;
        }

        /** They couldn't say what it is. They stop, a moment later than it starts, and look; close to, they back away from it. */
        void feel(Dummy d, LivingEntity of, double strength) {
            if (d.age >= uneasyUntil) noticed = d.age + 2 + Math.floorMod(seed, 9);
            unease = of;
            dread = strength;
            uneasyUntil = d.age + 50 + Math.floorMod(seed >> 3, 30); // (and it stays with them a little after)
        }

        @Override
        public boolean talk(Dummy d, ServerPlayerEntity by) {
            if (d.age < runUntil || with != null && with != by && Talk.with(with, d)) return false;
            self = d;
            with = by;
            d.stand();
            Talk.open(by, d, role, says.apply(this, by));
            return true;
        }

        @Override
        public void tick(Dummy d) {
            if (with != null) {
                if (Talk.with(with, d) && with.isAlive() && with.squaredDistanceTo(d) < 6 * 6) {
                    if (d.seated()) d.getLookControl().lookAt(with, 20, 30);
                    else {
                        d.busyWith(0);
                        face(d, with);
                    }
                    return;
                }
                if (Talk.with(with, d)) Talk.end(with);
                with = null;
                waitUntil = d.age + 20;
            }
            if (routine != null && (d.age < runUntil || d.age < uneasyUntil && d.age >= noticed && unease != null || watching != null && d.doing() != Dummy.LIE)) {
                if (d.doing() != 0) d.rise();
                routine.broken();
            }
            if (d.age < runUntil) {
                if (d.age % 8 == 0 && from != null) {
                    Vec3d away = d.getPos().subtract(from.getPos()).multiply(1, 0, 1);
                    away = away.lengthSquared() < 1e-3 ? new Vec3d(1, 0, 0) : away.normalize();
                    // Straight away from them, or slantwise round whatever's in the way.
                    for (float turn : new float[] {0, 0.7f, -0.7f, 1.4f, -1.4f}) {
                        d.walkTo(d.getPos().add(away.rotateY(turn).multiply(9)), true);
                        if (d.walking()) break;
                    }
                }
                way.clear();
                return;
            }
            if (d.age < uneasyUntil && d.age >= noticed && unease != null) {
                boolean close = dread > (fights ? 0.85 : 0.5);
                if (close && d.age % 10 == 0) d.walkTo(d.getPos().add(d.getPos().subtract(unease.getPos()).multiply(1, 0, 1).normalize().multiply(3.5)), false);
                else if (!close) d.stand();
                face(d, unease);
                way.clear();
                return;
            }
            if (d.age % 10 == 0) watching = fights ? null : fightNear(d);
            if (watching != null && d.doing() != Dummy.LIE) {
                double far = watching.distanceTo(d);
                if (far < 5) {
                    if (d.age % 10 == 0) d.walkTo(d.getPos().add(d.getPos().subtract(watching.getPos()).multiply(1, 0, 1).normalize().multiply(5)), false);
                } else {
                    d.stand();
                    face(d, watching);
                }
                way.clear();
                return;
            }
            if (routine != null) routine.tick(d);
            else if (post != null) atPost(d);
            else walk(d);
        }

        private void atPost(Dummy d) {
            double off = d.squaredDistanceTo(post.x, d.getY(), post.z);
            if (off > (d.walking() ? 0.12 : 1.4)) {
                if (d.age % 10 == 0) d.walkTo(post, off > 100);
                return;
            }
            d.stand();
            var p = d.getWorld().getClosestPlayer(d, 5);
            if (p != null) d.getLookControl().lookAt(p, 12, 30);
            else turn(d, yaw);
        }

        private void walk(Dummy d) {
            if (d.age < waitUntil) {
                d.stand();
                return;
            }
            Random r = d.getRandom();
            if (way.isEmpty()) route(d, r);
            Vec3d to = way.peek();
            if (to == null) return;
            if (Traffic.waits(d, to)) { // (a car's coming)
                d.stand();
                askedAt = 0;
                return;
            }
            if (d.squaredDistanceTo(to.x, d.getY(), to.z) < 1.8 * 1.8) {
                way.poll();
                stuck = 0;
                askedAt = 0;
                if (r.nextInt(14) == 0) waitUntil = d.age + 40 + r.nextInt(100); // a moment: the phone, a window, nothing much
                return;
            }
            if (d.age - askedAt >= 30 || !d.walking() && d.age - askedAt >= 8) {
                if (askedAt != 0 && !d.walking() && ++stuck > 4) { // no way there: on to the next
                    way.poll();
                    stuck = 0;
                }
                askedAt = d.age;
                d.walkTo(to, false);
            }
        }

        /** From where they are to the corner they're after, and then the next: along the block, or over a crossing. */
        private void route(Dummy d, Random r) {
            Vec3d at = corner(i, j, k);
            if (d.squaredDistanceTo(at.x, d.getY(), at.z) < 5 * 5) {
                int pick = r.nextInt(3);
                if (pick == 0 && cross(r)) return;
                boolean on = r.nextBoolean();
                for (int t = 0; t < 2; t++, on = !on) {
                    if (shut(i, j, on ? k : k + 3 & 3)) continue;
                    k = on ? k + 1 & 3 : k + 3 & 3;
                    along(at, corner(i, j, k));
                    return;
                }
                cross(r);
            } else along(d.getPos(), at);
        }

        /** Over the street from this corner, by the crossing beside it. */
        private boolean cross(Random r) {
            boolean ew = r.nextBoolean();
            int di = ew ? (k == 0 || k == 3 ? -1 : 1) : 0, dj = ew ? 0 : k < 2 ? -1 : 1;
            if (i + di < 0 || i + di > 3 || j + dj < 0 || j + dj > 3) return false;
            int to = ew ? k ^ 1 : 3 - k; // the same corner seen from the block across (the crossing goes straight over)
            Vec3d b = corner(i + di, j + dj, to);
            way.add(b);
            i += di;
            j += dj;
            k = to;
            return true;
        }

        private void along(Vec3d a, Vec3d b) {
            int n = (int) Math.ceil(a.distanceTo(b) / 9);
            for (int s = 1; s <= n; s++) way.add(a.lerp(b, s / (double) n));
        }

        private static LivingEntity fightNear(Dummy d) {
            LivingEntity best = null;
            double b = 13 * 13;
            for (Dummy o : d.getWorld().getEntitiesByClass(Dummy.class, d.getBoundingBox().expand(13), o -> o != d && o.isAlive() && o.inFight())) {
                double q = o.squaredDistanceTo(d);
                if (q < b) {
                    b = q;
                    best = o;
                }
            }
            return best;
        }

        private static void face(Dummy d, LivingEntity e) {
            d.getLookControl().lookAt(e, 20, 30);
            turn(d, People.facing(d.getPos(), e.getPos()));
        }

        private static void turn(Dummy d, float to) {
            float y = net.minecraft.util.math.MathHelper.stepUnwrappedAngleTowards(d.getYaw(), to, 9);
            d.setYaw(y);
            d.setBodyYaw(y);
        }
    }

    // ---- what they say

    private static Choice bye(String label) {
        return new Choice(label, p -> null);
    }

    private static final String[] CHAT = {
        "Morning. Sorry, can't stop long.",
        "You're from the academy, aren't you? Keep your marks up.",
        "They've been working on that tower downtown for months. I'll believe it when it's finished.",
        "The ramen place in town centre is worth the queue. Trust me.",
        "I saw kids running along the rooftops again last night. Somebody's going to get hurt.",
        "Nice day for it.",
        "If you like fighting, there's always something on at the Budokan.",
        "I walk this way every day. You see the whole town go by."};
    private static final String[] TROUBLE = {
        "Trouble? Keep away from the rail yard after dark. That's all I'll say.",
        "Red jackets. If you see red jackets, cross the street.",
        "The crews? They were just loud kids once. They're not little any more.",
        "Their parents own half the buildings here. Who's going to say anything?"};

    private static Line smallTalk(Folk f, ServerPlayerEntity p) {
        return new Line(CHAT[Math.floorMod(f.seed, CHAT.length)],
            new Choice("Seen any trouble round here?", x -> new Line(TROUBLE[Math.floorMod(f.seed >> 4, TROUBLE.length)], bye("Thanks."))),
            bye("See you."));
    }

    private static BiFunction<Folk, ServerPlayerEntity, Line> says(String first, String ask, String then, String bye) {
        return (f, p) -> new Line(first, new Choice(ask, x -> new Line(then, bye(bye))), bye(bye));
    }

    /** One of a crew: walk on, or don't. */
    private static BiFunction<Folk, ServerPlayerEntity, Line> crewTalk(String first) {
        return (f, p) -> new Line(first,
            new Choice("Make me.", x -> {
                Dummy d = f.self;
                Talk.end(x);
                d.engage(x, 20 * 90); // (and the rest of them with it: see Dummy's side)
                return null;
            }),
            bye("I'm going."));
    }

    // ---- everyone with a place

    private static void put(Person who, String role, double x, double z, float yaw, BiFunction<Folk, ServerPlayerEntity, Line> says) {
        put(who, role, x, Town.G, z, yaw, says);
    }

    private static void put(Person who, String role, double x, double y, double z, float yaw, BiFunction<Folk, ServerPlayerEntity, Line> says) {
        POSTS.add(new Post(who, role, new Vec3d(x, y, z), yaw, says));
    }

    private static void posts() {
        Random r = Random.create(20261228L); // (the same faces in the same places every time)
        school(r);
        shops(r);
        // The Budokan, at its front.
        put(new Person("Abe Jun", Looks.of(1, Looks.SHAVED, Looks.GREY, 0, Looks.GI, Looks.INK), 1.06f, 2, null), "Budokan steward",
            Town.ox(1) + 40.5, Town.lz(2) - 1.5, 180, says("Welcome to the Budokan. Step on the mat and bow, and you can set up a bout.",
                "Who can I fight?", "Whoever lines up. Another person, or one of our own if nobody's about. Bow first.", "Thank you."));
        // The crews, where they hang about.
        crew(r, People.TETSU, Town.lx(3) - 2, Town.lz(1) + 30, 90, "This side of the street's ours. Shift's over, so keep walking.", "You lost?", "Boss, look at this one.");
        crew(r, People.SABI, Town.lx(3) - 2, Town.lz(0) + 50, 90, "Nothing here you need to see.", "Do you know whose street this is?", "Wrong way, friend.");
        crew(r, People.KAZE, Town.lx(2) + 30, Town.lz(0) + Town.LOT + 2, 0, "You run? You don't look like you run.", "Course is closed. Runners only.", "Try and keep up. No, really, try.");
        crew(r, People.LILIES, Town.lx(2) + 49, Town.lz(2) + 55.5, 0, "Did somebody invite you over here?", "She's talking to us. That's funny.", "Go on. Shoo.");
    }

    private static void crew(Random r, Crew c, double x, double z, float yaw, String... lines) {
        // In a loose knot along the pavement (their yaw is the way the street is).
        double a = Math.toRadians(yaw), ax = Math.cos(a), az = Math.sin(a);
        for (int n = 0; n < 4; n++) {
            boolean lead = n < c.leaders().length;
            Person who = lead ? People.in(c.leaders()[n], c) : People.member(r, c, 1 + r.nextInt(2));
            double off = (n - 1.5) * 1.5;
            put(who, lead ? "Runs " + c.name() : c.name(), x + ax * off, z + az * off, yaw + (n < 2 ? -35 : 35) * (n % 2 == 0 ? 1 : 0.5f), crewTalk(lines[Math.min(n, lines.length - 1)]));
        }
    }

    private static void school(Random r) {
        double x = Town.ox(1), z = Town.oz(1);
        put(People.REN, "Student", x + 58.5, z + 37.5, 135, says("Kurosawa Ren. You'll have heard the name. Try not to make a thing of it.",
            "Your family runs this town.", "My family runs meetings. Other people run this town.", "Right."));
        // Kenta waits on the north roof, where the run from home comes down.
        put(People.KENTA, "Student", x + 76.5, Town.G + 15, z + 12.5, 180, says("Over the ROOFS. You're insane. Did any of the Kaze lot see you?",
            "Who are the Kaze?", "Runners. They think everything above the third floor is theirs. Every crew in town has a bit they think is theirs. Learn which, or learn to run. Come on. Bell.", "Let's get to class."));
        put(People.member(r, People.KAZE, 2), "Kaze Runner", TownCity.x(1, 21) + 0.5, TownCity.stand(1, 0, 1), TownCity.z(4) + 0.5, -90, crewTalk("That's a new face. On our roofs. Keep moving, then."));
        put(People.member(r, People.KAZE, 1), "Kaze Runner", TownCity.x(0, 75) + 0.5, TownCity.stand(0, 2, 4), TownCity.z(51) + 0.5, -90, crewTalk("You made the chain. Huh. Sho'll want to hear about you."));
        put(People.MIO, "Student", x + 34.5, z + 44.5, 180, says("One second. Okay. Saved. Hi.",
            "What are you working on?", "A map of every camera in town. For school. Mostly.", "I'll leave you to it."));
        String[] idle = {"First bell's soon.", "Did you do the reading? Please say you did the reading.", "Somebody got jumped by the rail yard. Did you hear?", "I'm joining a dojo this year. Probably.",
            "My brother says the Budokan's open to anyone.", "Don't look now, but the Lilies are by the park again."};
        double[][] pairs = {{28.5, 33.5}, {71.5, 47.5}, {44.5, 56.5}};
        int n = 0;
        for (double[] at : pairs) for (int s = 0; s < 2; s++) {
            String line = idle[n++];
            put(People.anyone(r, true), "Student", x + at[0] + s * 1.6, z + at[1], s == 0 ? -90 : 90, (f, p) -> new Line(line, bye("See you in class.")));
        }
        put(new Person("Shimizu Kaori", Looks.of(0, Looks.BOB, 1, 0, Looks.BLOUSE, Looks.SLATE), 1.0f, 0, null), "Teacher", x + 52.5, z + 62.5, 180,
            says("Good morning. No fighting on school grounds, please.", "And off school grounds?", "Then I didn't see it. But I will hear about it.", "Yes, sensei."));
    }

    private static final String[][] SHOPS = {
        {"24/7 Mart", "Welcome in. Hot food's by the till."}, {"Ramen Ichi", "Sit anywhere. Broth's been on since four."},
        {"Cafe Kumo", "Hi there! The usual, or are you feeling brave?"}, {"Arcade Hoshi", "No food near the machines. And no kicking the machines."},
        {"Books & Maps", "Take your time. The good ones are at the back."}, {"Pharmacy", "Bruises again? You kids."},
        {"Bakery Momo", "Melon bread's just out. Careful, it's hot."}, {"Sports Gear", "New wraps came in. Look after your hands."},
        {"Sushi Nami", "Counter's open. Tuna's good today."}, {"Barber", "Just a trim? They all say just a trim."},
        {"Karaoke Box", "Room three's free. The one next to it isn't very good."}, {"Laundry", "Blood comes out in cold water. Not that I'm asking."},
        {"Flowers", "Sorry, or thank you? It's always one of the two."}, {"Hardware", "Need something fixed or something broken?"},
        {"Tea House", "Come in, come in. Slow down a little."}, {"Iron Gym", "You lift? You will."}};

    /** Behind every counter in the town centre, its keeper (the shops as TownWorks lays them out). */
    private static void shops(Random r) {
        Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        int[] accents = {Looks.GREEN, Looks.RED, Looks.EARTH, Looks.PURPLE, Looks.GREEN, Looks.TEAL, Looks.PINK, Looks.BLUE};
        int n = 0;
        for (Direction sd : sides) for (int a : TownWorks.PLOTS) {
            int[] at = TownWorks.side(Town.lx(2), Town.lz(2), sd, a + 6, a + 6, 12, 12);
            String[] shop = SHOPS[n];
            Person who = new Person(People.name(r), Looks.any(r, Looks.APRON, accents[n % accents.length]), 0.93f + r.nextFloat() * 0.16f, 0, null);
            put(who, shop[0], at[0] + 0.5, at[1] + 0.5, sd.asRotation(), (f, p) -> new Line(shop[1],
                new Choice("How's business?", x -> new Line("Quiet since the crews started hanging about. It'll pass. Things do.", bye("Hope so."))), bye("Just looking.")));
            n++;
        }
    }
}
