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
    private static final int EACH = 34, MOST = 90;
    private static final double NEAR = 27, FAR = 60, GONE = 84;

    /** Someone with a place: who, what they are, where, which way they face, what they say. */
    private static final class Post {
        final Person who;
        final String role;
        final Vec3d at;
        final float yaw;
        final BiFunction<Folk, ServerPlayerEntity, Line> says;
        Dummy here;
        int backAt;
        boolean beaten;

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
            if (net.pglol.kata.Stage.closed) return;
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
                if (p.here.isDead()) {
                    p.backAt = now + 20 * 180;
                    p.beaten = true;
                }
                p.here = null;
            }
            if (p.here == null && near && now >= p.backAt && (!p.beaten || !Walks.seen(w, p.at, 20, 46)) && w.shouldTickEntity(BlockPos.ofFloored(p.at))) {
                Folk f = new Folk(p.role, p.at, p.yaw, People.fights(p.who.crew()), p.says, w.random.nextInt());
                p.beaten = false;
                p.here = born(w, p.at, p.yaw, p.who, f);
            } else if (p.here != null && !p.here.inFight() && ps.stream().noneMatch(x -> x.squaredDistanceTo(p.at) < GONE * GONE) && Walks.left(w, p.here, GONE)) {
                p.here.discard();
                p.here = null;
            }
        }
        for (Post p : POSTS) if (p.here != null && p.here.life instanceof Folk f) eye(w, p.here, f);
        for (Dummy d : WALKERS) if (d.life instanceof Folk f) eye(w, d, f);
        WALKERS.removeIf(d -> {
            if (!d.isRemoved() && Walks.left(w, d, GONE)) d.discard();
            return d.isRemoved();
        });
        for (ServerPlayerEntity p : ps) {
            if (WALKERS.size() >= MOST) break;
            long about = WALKERS.stream().filter(d -> d.squaredDistanceTo(p) < GONE * GONE).count();
            for (long n = about; n < Math.min(EACH, about + 3); n++) arrive(w, p);
        }
    }

    /** Those with a name and a place, near someone focusing: who they are and what (see TownFocus). */
    static void known(ServerPlayerEntity p, java.util.function.Consumer<net.pglol.kata.api.KataApi.Mark> out) {
        for (Post o : POSTS) {
            if (o.here == null || o.here.isRemoved() || o.role.isEmpty() || o.here.squaredDistanceTo(p) > 40 * 40) continue;
            String what = People.fights(o.who.crew()) ? "不良" : switch (o.role) {
                case "Student" -> "生徒";
                case "Teacher" -> "先生";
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
        if (f.fights) Finds.maybe(d, w.random, 0.14f);
        d.mortal = f.fights; // (nobody passing by is ever killed)
        d.ways(true, true);
        w.spawnEntity(d);
        return d;
    }

    /** One more walker, come round some corner; one time in ten it's two of a crew, looking for something to do. */
    private static void arrive(ServerWorld w, ServerPlayerEntity p) {
        Random r = w.random;
        CityPlan.Spot s = Walks.from(w, p, Walks.all(w, r.nextInt(4) > 0 ? "pave" : "walk"), NEAR, FAR);
        if (s == null) s = Walks.from(w, p, Walks.all(w, "walk"), NEAR, FAR);
        if (s == null) return;
        double hour = Residents.hour(w);
        boolean late = hour < 6 || hour > 22;
        if (late && r.nextInt(3) > 0) return; // (most people are in bed)
        if (r.nextInt(late ? 4 : 10) == 0) {
            Crew c = People.FIGHTERS[r.nextInt(People.FIGHTERS.length)];
            int seed = r.nextInt();
            for (int n = 0; n < 2; n++) {
                Folk f = new Folk(c.name(), null, 0, true, crewTalk("Keep walking."), r.nextInt());
                f.routine = new Walks.Stroll(seed); // (the same pace)
                WALKERS.add(born(w, s.at().add(n * 0.9, 0, 0), 0, People.member(r, c, -1), f));
            }
            return;
        }
        boolean student = hour > 7.3 && hour < 8.6 || hour > 15.5 && hour < 18 ? r.nextInt(3) == 0 : false;
        Folk f = new Folk(student ? "Student" : "", null, 0, false, Townsfolk::smallTalk, r.nextInt());
        f.routine = new Walks.Stroll(f.seed);
        WALKERS.add(born(w, s.at(), r.nextFloat() * 360, People.anyone(r, student), f));
    }

    /** One of a crew, and somebody hanging about too near them: a look, a word, and then all of them. */
    private static void eye(ServerWorld w, Dummy d, Folk f) {
        if (!f.fights || d.inFight() || !(d.getWorld().getClosestPlayer(d, 7.5) instanceof ServerPlayerEntity p) || Math.abs(p.getY() - d.getY()) > 3) {
            f.near = Math.max(0, f.near - 1);
            return;
        }
        if (f.with != null || !Muggers.fair(p) || !d.canSee(p) || ++f.near < 6) return;
        f.near = -24; // (asked again if they're still there in a while)
        double hour = Residents.hour(w);
        if (w.random.nextFloat() > (hour < 6 || hour > 19 ? 0.55f : 0.3f)) return;
        Muggers.picked(p);
        Muggers.say(p, d, new String[] {"What did I say about this street?", "You've been stood there long enough.", "Get them.", "Wrong place. Wrong face."}[w.random.nextInt(4)]);
        d.engage(p, 20 * 90); // (and the rest of them with it: see Dummy's side)
    }

    // ---- a life in town

    /** What someone gets on with when nothing's the matter. */
    interface Day {
        void tick(Dummy d);

        /** Something's come up: they'll pick up where they left off. */
        void broken();
    }

    static final class Folk implements Dummy.Life, Money.Purse {
        final String role;
        final Vec3d post;
        final float yaw;
        final boolean fights;
        final BiFunction<Folk, ServerPlayerEntity, Line> says;
        /** Their own number: what they talk about, how fast they walk. */
        final int seed;
        private int waitUntil, runUntil;
        /** How long somebody's been hanging about too near (one of a crew's; see eye). */
        int near;
        private int purse;
        /** Something in the air: whose it is, how strong it is here (0..1), and till when it holds them. */
        LivingEntity unease;
        double dread;
        private int uneasyUntil, noticed;
        private LivingEntity from, watching;
        private ServerPlayerEntity with;
        Dummy self;
        /** A day of their own to get on with (see Residents), or a walk (see Walks): not a place to stand. */
        Day routine;

        Folk(String role, Vec3d post, float yaw, boolean fights, BiFunction<Folk, ServerPlayerEntity, Line> says, int seed) {
            this.role = role;
            this.post = post;
            this.yaw = yaw;
            this.fights = fights;
            this.says = says;
            this.seed = seed;
            purse = fights ? 60 + Math.floorMod(seed >> 7, 340) : 0;
        }

        @Override
        public int purse() {
            return purse;
        }

        @Override
        public void emptied() {
            purse = 0;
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
            if (d.age >= runUntil) refuge = null;
            if (d.age < runUntil) {
                if (from != null && d.getWorld() instanceof net.minecraft.server.world.ServerWorld sw) { // by the streets, away from them: not up and over whatever's there
                    if (refuge == null && d.age % 5 == 0) {
                        var s = Walks.on(sw, d.getPos(), d.getPos().subtract(from.getPos()).multiply(1, 0, 1), 12, 34);
                        if (s != null) refuge = s.stand();
                    }
                    if (refuge != null) {
                        int how = off.after(d, refuge, 0.3);
                        if (how == 0 || how == 2) return;
                        refuge = null;
                        off.drop();
                    }
                }
                if (d.age % 8 == 0 && from != null) {
                    Vec3d away = d.getPos().subtract(from.getPos()).multiply(1, 0, 1);
                    away = away.lengthSquared() < 1e-3 ? new Vec3d(1, 0, 0) : away.normalize();
                    // Straight away from them, or slantwise round whatever's in the way.
                    for (float turn : new float[] {0, 0.7f, -0.7f, 1.4f, -1.4f}) {
                        d.walkTo(d.getPos().add(away.rotateY(turn).multiply(9)), true);
                        if (d.walking()) break;
                    }
                }
                return;
            }
            if (d.age < uneasyUntil && d.age >= noticed && unease != null) {
                boolean close = dread > (fights ? 0.85 : 0.5);
                if (close && d.age % 10 == 0) d.walkTo(d.getPos().add(d.getPos().subtract(unease.getPos()).multiply(1, 0, 1).normalize().multiply(3.5)), false);
                else if (!close) d.stand();
                face(d, unease);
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
                return;
            }
            if (routine != null) routine.tick(d);
            else if (post != null) atPost(d);
        }

        private final Walks.Way off = new Walks.Way();
        private net.minecraft.util.math.BlockPos refuge;

        private void atPost(Dummy d) {
            double off = d.squaredDistanceTo(post.x, d.getY(), post.z);
            if (off > (d.walking() ? 0.12 : 1.4)) {
                if (this.off.step(d, net.minecraft.util.math.BlockPos.ofFloored(post.x, post.y + 0.3, post.z), off > 100 ? 0.3 : 0.1, off > 100) < 0 && d.age % 10 == 0) d.walkTo(post, off > 100);
                return;
            }
            d.stand();
            if (d.age % 40 == 0 && d.getHealth() < d.getMaxHealth()) d.heal(1);
            var p = d.getWorld().getClosestPlayer(d, 5);
            if (p != null) d.getLookControl().lookAt(p, 12, 30);
            else turn(d, yaw);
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

        static void face(Dummy d, LivingEntity e) {
            d.getLookControl().lookAt(e, 20, 30);
            turn(d, People.facing(d.getPos(), e.getPos()));
        }

        static void turn(Dummy d, float to) {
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
        "If you like fighting, there's always something on at the arena in the forest.",
        "I walk this way every day. You see the whole town go by."};
    private static final String[] TROUBLE = {
        "Trouble? Keep away from the harbour after dark. That's all I'll say.",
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

    private static void put(Person who, String role, CityPlan.Spot s, BiFunction<Folk, ServerPlayerEntity, Line> says) {
        POSTS.add(new Post(who, role, s.at(), s.yaw(), says));
    }

    private static void posts() {
        Random r = Random.create(20261228L); // (the same faces in the same places every time)
        String[][] says = {
            {"tetsu", "This side of the street's ours. Shift's over, so keep walking.", "You lost?", "Boss, look at this one.", "Not a word. Just go."},
            {"sabi", "Nothing here you need to see.", "Do you know whose street this is?", "Wrong way, friend.", "He's still looking at me."},
            {"kaze", "You run? You don't look like you run.", "Course is closed. Runners only.", "Try and keep up. No, really, try.", "That's a new face."},
            {"lilies", "Did somebody invite you over here?", "She's talking to us. That's funny.", "Go on. Shoo.", "Cute. Leave."}};
        for (String[] a : says) {
            Crew c = People.crew(a[0]);
            int n = 0;
            for (CityPlan.Spot s : CityPlan.spots(a[0], "knot")) { // (in a ring, three or four to a knot: tools/city/people.py)
                boolean lead = n < c.leaders().length;
                if (c == People.SABI && n == 1) { // (beside her brother, and no part of the fighting)
                    put(People.RINA, c.name(), s, says("Talk to my brother if you want trouble. Talk to me if you want something moved.", "Moved?", "Boxes. Don't ask which. Anyway, you don't look like you need anything moved.", "Right."));
                    n++;
                    continue;
                }
                if (!People.fights(c)) {
                    put(lead ? People.in(c.leaders()[n], c) : People.member(r, c, 1), lead ? "Runs " + c.name() : c.name(), s, says(a[1 + n % 4], "And if I don't?", "Then we'll remember your face, and so will everyone we know. It's so much worse than being hit.", "I'm going."));
                    n++;
                    continue;
                }
                put(lead ? People.in(c.leaders()[n], c) : People.member(r, c, -1), lead ? "Runs " + c.name() : c.name(), s, crewTalk(a[1 + n % 4]));
                n++;
            }
        }
        // The school yard, in the mornings and the afternoons and in between.
        List<CityPlan.Spot> yard = CityPlan.spots("yard", "knot");
        String[] idle = {"First bell's soon.", "Did you do the reading? Please say you did the reading.", "Somebody got jumped down by the harbour. Did you hear?", "I'm joining a dojo this year. Probably. Maybe.",
            "My brother says anyone can fight at the arena in the forest.", "Don't look now, but the Lilies are by the baths again.", "They say the alleys behind the neon are worse at night.", "Is that your bag? It's open."};
        for (int n = 0; n < yard.size(); n++) {
            CityPlan.Spot s = yard.get(n);
            String line = idle[n % idle.length];
            switch (n) {
                case 0 -> put(People.REN, "Student", s, says("Kurosawa Ren. You'll have heard the name. Try not to make a thing of it.",
                    "Your family runs this town.", "My family runs meetings. Other people run this town.", "Right."));
                case 1 -> put(People.KENTA, "Student", s, says("There you are! Did any of the Kaze lot see you on the way in?",
                    "Who are the Kaze?", "Runners. They think everything above the third floor is theirs. Every crew in town has a bit they think is theirs. Learn which, or learn to run.", "Let's go."));
                case 2 -> put(People.MIO, "Student", s, says("One second. Okay. Saved. Hi.",
                    "What are you working on?", "A map of every camera in town. For school. Mostly.", "I'll leave you to it."));
                case 3 -> put(new Person("Shimizu Kaori", net.pglol.katamod.Folk.with(Looks.of(0, Looks.BOB, 1, 0, Looks.BLOUSE, Looks.SLATE), net.pglol.katamod.Folk.TEACHER, net.pglol.katamod.Folk.GROWN, net.pglol.katamod.Folk.GIRLS), 1.0f, 0, null), "Teacher", s,
                    says("Good morning. No fighting on school grounds, please.", "And off school grounds?", "Then I didn't see it. But I will hear about it.", "Yes, sensei."));
                default -> put(People.anyone(r, true), "Student", s, (f, p) -> new Line(line, bye("See you in class.")));
            }
        }
    }
}
