package net.pglol.katamod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.pglol.kata.Dummy;
import net.pglol.kata.KataEntities;
import net.pglol.kata.Looks;

import java.util.ArrayList;
import java.util.List;

/**
 * Kizuna's people: names, faces, heights, and the crews some of them run with (see TownLore). Kata
 * Core draws and moves them, and knows about sides and friends; who's on which side is decided here.
 */
final class People {
    private People() {}

    /** size: 1 is a player's height. skill: 0 to 3. crew: null for none. */
    record Person(String name, int look, float size, int skill, Crew crew) { }

    /** A crew: its id (also the side its members fight on), its name, its colour, and whoever runs it. */
    record Crew(String id, String name, int accent, int[] clothes, Person[] leaders) {
        @Override
        public boolean equals(Object o) {
            return o instanceof Crew c && c.id.equals(id);
        }

        @Override
        public int hashCode() {
            return id.hashCode();
        }
    }

    private static Person kid(String name, int skin, int hair, int hairColour, int outfit, int accent, float size, int skill) {
        return new Person(name, Looks.of(skin, hair, hairColour, 0, outfit, accent), size, skill, null);
    }

    static final Crew TETSU = new Crew("tetsu", "Tetsu", Looks.ORANGE, new int[] {Looks.GAKURAN_OPEN, Looks.BOMBER, Looks.HOODIE}, new Person[] {
        kid("Onoda Daiki", 2, Looks.SHAVED, 0, Looks.GAKURAN_OPEN, Looks.ORANGE, 1.18f, 3)});
    static final Crew SABI = new Crew("sabi", "Sabi", Looks.RED, new int[] {Looks.BOMBER, Looks.GAKURAN_OPEN, Looks.BLAZER}, new Person[] {
        kid("Ishikawa Kaito", 0, Looks.SWEPT, 5, Looks.BOMBER, Looks.RED, 1.08f, 3)});
    /** His twin. She doesn't fight: she runs the rest of it. */
    static final Person RINA = kid("Ishikawa Rina", 0, Looks.LONG, 5, Looks.BOMBER, Looks.RED, 1.02f, 0);
    static final Crew LILIES = new Crew("lilies", "the Lilies", Looks.PINK, new int[] {Looks.SAILOR}, new Person[] {
        kid("Fujimoto Aya", 0, Looks.BOB, 0, Looks.SAILOR, Looks.PINK, 0.98f, 3)});
    static final Crew KAZE = new Crew("kaze", "Kaze Runners", Looks.TEAL, new int[] {Looks.TRACKSUIT, Looks.HOODIE}, new Person[] {
        kid("Nakamura Sho", 1, Looks.SPIKY, 3, Looks.TRACKSUIT, Looks.TEAL, 1.0f, 3)});
    static final Crew[] CREWS = {TETSU, SABI, LILIES, KAZE}, FIGHTERS = {TETSU, SABI, KAZE};

    /** The Lilies talk; it's only the boys' crews that come at anybody. */
    static boolean fights(Crew c) {
        return c != null && c != LILIES;
    }

    static final Person REN = kid("Kurosawa Ren", 0, Looks.UNDERCUT, 0, Looks.BLAZER, Looks.INK, 1.1f, 2);
    static final Person KENTA = kid("Hoshino Kenta", 1, Looks.SPIKY, 2, Looks.GAKURAN, Looks.GOLD, 0.94f, 1);
    static final Person MIO = kid("Tachibana Mio", 0, Looks.FRINGE, 8, Looks.SAILOR, Looks.BLUE, 0.92f, 1);

    static Crew crew(String id) {
        for (Crew c : CREWS) if (c.id().equals(id)) return c;
        return null;
    }

    private static final String[] FAMILY = {"Sato", "Suzuki", "Takahashi", "Tanaka", "Ito", "Watanabe", "Yamamoto", "Kobayashi", "Kato", "Yoshida",
        "Yamada", "Sasaki", "Matsumoto", "Inoue", "Kimura", "Fujita", "Shimizu", "Saito", "Abe", "Ikeda", "Hashimoto", "Ishii", "Ogawa", "Okada", "Goto", "Hasegawa"};
    private static final String[] GIVEN = {"Haru", "Riku", "Sora", "Yuta", "Kenji", "Daichi", "Takumi", "Shun", "Kaori", "Yui", "Hina", "Sakura",
        "Emi", "Nana", "Aoi", "Rin", "Makoto", "Akira", "Jun", "Hiro", "Tomo", "Mei", "Yuna", "Kei", "Nao", "Ryo"};

    private static final String[] BOYS = {"Haru", "Riku", "Sora", "Yuta", "Kenji", "Daichi", "Takumi", "Shun", "Makoto", "Akira", "Jun", "Hiro", "Tomo", "Kei", "Ryo", "Shota", "Koji", "Taiga", "Ren", "Goro"},
        GIRLS = {"Kaori", "Yui", "Hina", "Sakura", "Emi", "Nana", "Aoi", "Rin", "Mei", "Yuna", "Nao"};
    private static final int[][] CLASS = {{Looks.HOODIE, Looks.TRACKSUIT, Looks.TEE}, {Looks.GAKURAN_OPEN, Looks.BOMBER, Looks.GAKURAN}, {Looks.BLAZER, Looks.CARDIGAN}};

    /**
     * A boy who fights, and no two alike: his year at school (first years small, third years big, and the odd one who's neither), what his
     * family has (it shows in the clothes), and how good he is, which goes with his year but not always.
     */
    private static Person boy(Random r, int[] clothes, int accent, Crew c) {
        int year = r.nextInt(3);
        float size = 0.86f + 0.09f * year + r.nextFloat() * 0.14f + (r.nextInt(9) == 0 ? 0.07f : 0);
        int[] of = clothes == null || r.nextInt(3) == 0 ? CLASS[new int[] {0, 0, 0, 1, 1, 1, 2, 2}[r.nextInt(8)]] : clothes;
        float good = r.nextFloat() + 0.14f * (year - 1);
        int skill = good < 0.22f ? 0 : good < 0.56f ? 1 : good < 0.82f ? 2 : 3;
        int hair = new int[] {Looks.SHORT, Looks.SPIKY, Looks.UNDERCUT, Looks.SWEPT, Looks.SHAVED, Looks.FRINGE, Looks.SPIKY, Looks.UNDERCUT}[r.nextInt(8)];
        int look = Looks.any(r, of[r.nextInt(of.length)], accent) & ~(7 << 3) | hair << 3;
        if (Looks.hairColour(look) == Looks.GREY) look &= ~(15 << 6);
        return new Person(FAMILY[r.nextInt(FAMILY.length)] + " " + BOYS[r.nextInt(BOYS.length)], Folk.with(look, Folk.NONE, Folk.YOUNG, Folk.BOYS), size, skill, c);
    }

    /** One of no crew in particular, down an alley. */
    static Person rough(Random r, int accent) {
        return boy(r, null, accent, null);
    }

    static String name(Random r) {
        return FAMILY[r.nextInt(FAMILY.length)] + " " + GIVEN[r.nextInt(GIVEN.length)];
    }

    /** Someone who runs with a crew: its colour on them. skill: how good (less than 0: however good they are). */
    static Person member(Random r, Crew c, int skill) {
        if (fights(c)) {
            Person b = boy(r, c.clothes(), c.accent(), c);
            return skill < 0 ? b : new Person(b.name(), b.look(), b.size(), skill, c);
        }
        int look = Looks.any(r, c.clothes()[r.nextInt(c.clothes().length)], c.accent());
        return new Person(FAMILY[r.nextInt(FAMILY.length)] + " " + GIRLS[r.nextInt(GIRLS.length)], Folk.with(look, Folk.NONE, Folk.YOUNG, Folk.GIRLS), 0.9f + r.nextFloat() * 0.12f, 1, c);
    }

    /** Anyone from town, dressed for it (or for school). */
    static Person anyone(Random r, boolean student) {
        int[] clothes = student ? new int[] {Looks.GAKURAN, Looks.SAILOR, Looks.BLAZER, Looks.SAILOR}
            : new int[] {Looks.SUIT, Looks.SUIT, Looks.BLOUSE, Looks.HOODIE, Looks.TEE, Looks.DRESS, Looks.CARDIGAN, Looks.OVERALLS, Looks.TRACKSUIT, Looks.BLOUSE};
        int c = clothes[r.nextInt(clothes.length)];
        float size = 0.9f + (r.nextFloat() + r.nextFloat()) * 0.12f; // most in the middle, a few short, a few tall
        return new Person(name(r), Looks.any(r, c, student ? Looks.RED : -1), size, 0, null);
    }

    /** Made, but not in the world yet (so it can be given a life, or a friend, first). */
    static Dummy make(ServerWorld w, Vec3d at, float yaw, Person who) {
        Dummy d = new Dummy(KataEntities.DUMMY, w);
        d.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0);
        d.setBodyYaw(yaw);
        d.setHeadYaw(yaw);
        d.setCustomName(Text.literal(who.name()));
        d.setLook(who.look());
        d.setSize(who.size());
        d.skill = who.skill();
        d.respawn = false;
        if (who.skill() > 0 || who.crew() != null) {
            // How strong: the big ones mostly, the good ones more, and then there's always somebody small who hits like a door.
            float own = Math.floorMod(who.name().hashCode() * 31 + who.look(), 100) / 100f;
            d.might = net.minecraft.util.math.MathHelper.clamp(0.72f + (who.size() - 0.86f) * 0.7f + 0.05f * who.skill() + own * 0.26f, 0.7f, 1.3f);
            var hp = d.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH);
            if (hp != null) hp.setBaseValue(Math.round(hp.getBaseValue() * d.might));
            d.setHealth(d.getMaxHealth());
            // The best of them have more in them than they can keep in.
            if (who.skill() == 3) Auras.leaks(d, new int[] {0, 2, 3, 4, 5, 6, 8}[Math.floorMod(who.look() >> 3, 7)], Math.floorMod(who.look() >> 5, 9));
        }
        if (who.crew() != null) {
            d.side = who.crew().id();
            d.together = 2; // (a crew doesn't wait its turn)
        }
        d.setHome(BlockPos.ofFloored(at));
        // Whoever runs a crew: a step above the best of it, harder to put down, and there's more in them than they keep in.
        if (who.crew() != null) for (Person l : who.crew().leaders()) if (l.name().equals(who.name())) {
            d.skill = 4;
            var hp = d.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH);
            if (hp != null) hp.setBaseValue(hp.getBaseValue() * 1.5);
            d.setHealth(d.getMaxHealth());
            int[] own = who.crew() == TETSU ? new int[] {3, 6} : who.crew() == SABI ? new int[] {0, 2} : who.crew() == LILIES ? new int[] {8, 5} : new int[] {4, 8};
            Auras.leaks(d, own[0], own[1]);
        }
        return d;
    }

    /** Standing ground near someone, that way from them, near their own level (or right where they are). */
    static Vec3d beside(LivingEntity e, double angle, double far) {
        var w = e.getWorld();
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (double f = far; f > 0.8; f -= 1.5) {
            double x = e.getX() + Math.cos(angle) * f, z = e.getZ() + Math.sin(angle) * f;
            for (int k = 0; k <= 6; k++) {
                m.set((int) Math.floor(x), (int) Math.floor(e.getY()) + (k % 2 == 0 ? k / 2 : -(k + 1) / 2), (int) Math.floor(z));
                BlockPos under = m.down();
                if (w.getBlockState(m).getCollisionShape(w, m).isEmpty() && w.getBlockState(m.up()).getCollisionShape(w, m.up()).isEmpty()
                    && !w.getBlockState(under).getCollisionShape(w, under).isEmpty()) return new Vec3d(x, m.getY(), z);
            }
        }
        return e.getPos();
    }

    static float facing(Vec3d from, Vec3d to) {
        return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
    }

    /** A crew jumps someone: from all round, whoever runs it among them. */
    static int jump(LivingEntity p, Crew c, int count, int skill) {
        ServerWorld w = (ServerWorld) p.getWorld();
        Random r = p.getRandom();
        double a0 = r.nextDouble() * Math.PI * 2, wide = Math.min(Math.PI * 1.1, Math.PI / 4 * (count - 1)); // (down on them from one side, and round the ends of it)
        List<Dummy> all = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Vec3d at = beside(p, a0 + (count < 2 ? 0 : wide * (i / (count - 1.0) - 0.5)), 7);
            Person who = i < c.leaders().length && count > 2 ? in(c.leaders()[i], c) : member(r, c, skill);
            Dummy d = make(w, at, facing(at, p.getPos()), who);
            d.spar = true;
            d.addCommandTag("kata_crew");
            w.spawnEntity(d);
            all.add(d);
        }
        for (Dummy d : all) d.engage(p, 20 * 120);
        return count;
    }

    static Person in(Person who, Crew c) {
        return new Person(who.name(), who.look(), who.size(), who.skill(), c);
    }

    /** Someone at your side, who fights whoever fights you. */
    static Dummy ally(ServerPlayerEntity p, int skill) {
        Random r = p.getRandom();
        Dummy d = make(p.getServerWorld(), beside(p, Math.toRadians(p.getYaw()), 1.8), p.getYaw(),
            new Person(name(r), Looks.any(r, Looks.BLAZER, Looks.BLUE), 0.98f, skill, null));
        d.befriend(p);
        d.addCommandTag("kata_ally");
        p.getWorld().spawnEntity(d);
        return d;
    }

    private static int clear(ServerCommandSource s, String tag) {
        List<Entity> gone = new ArrayList<>();
        for (Entity e : s.getWorld().iterateEntities()) if (e instanceof Dummy && e.getCommandTags().contains(tag)) gone.add(e);
        gone.forEach(Entity::discard);
        s.sendFeedback(() -> Text.literal(gone.size() + " gone."), false);
        return gone.size();
    }

    static void register() {
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").requires(s -> s.hasPermissionLevel(2))
            .then(CommandManager.literal("crew")
                .then(CommandManager.literal("clear").executes(c -> clear(c.getSource(), "kata_crew")))
                .then(CommandManager.argument("name", StringArgumentType.word()).suggests((c, b) -> {
                    for (Crew x : FIGHTERS) b.suggest(x.id());
                    return b.buildFuture();
                }).executes(c -> crewCommand(c.getSource(), StringArgumentType.getString(c, "name"), 4, -1))
                    .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 12)).executes(c -> crewCommand(c.getSource(), StringArgumentType.getString(c, "name"), IntegerArgumentType.getInteger(c, "count"), 2))
                        .then(CommandManager.argument("skill", IntegerArgumentType.integer(0, 3)).executes(c ->
                            crewCommand(c.getSource(), StringArgumentType.getString(c, "name"), IntegerArgumentType.getInteger(c, "count"), IntegerArgumentType.getInteger(c, "skill")))
                            .then(CommandManager.argument("who", net.minecraft.command.argument.EntityArgumentType.entity()).executes(c -> {
                                Crew x = crew(StringArgumentType.getString(c, "name"));
                                return fights(x) && net.minecraft.command.argument.EntityArgumentType.getEntity(c, "who") instanceof LivingEntity l
                                    ? jump(l, x, IntegerArgumentType.getInteger(c, "count"), IntegerArgumentType.getInteger(c, "skill")) : 0;
                            }))))))
            .then(CommandManager.literal("ally").executes(c -> {
                Dummy a = ally(c.getSource().getPlayerOrThrow(), 2);
                c.getSource().sendFeedback(() -> Text.literal(a.getName().getString() + " is with you."), false);
                return 1;
            }).then(CommandManager.literal("clear").executes(c -> clear(c.getSource(), "kata_ally"))))));
    }

    private static int crewCommand(ServerCommandSource s, String id, int count, int skill) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        Crew c = crew(id);
        if (!fights(c)) {
            s.sendError(Text.literal(c != null ? "The Lilies don't fight anybody. There's tetsu, sabi and kaze." : "No crew called that. There's tetsu, sabi and kaze."));
            return 0;
        }
        return jump(s.getPlayerOrThrow(), c, count, skill);
    }
}
