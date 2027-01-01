package net.pglol.katamod;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.command.CommandSource;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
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

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Those who live in the city, or come in to work or shop: each with a home, a week of their own (kata_people.txt) and a place in it
 * for every hour. Where someone is follows from the day and the time, whether or not anyone's there to see; they're only really
 * there while a player's near. Then they walk it: out of bed, down the stairs, through the doors and along the pavement.
 */
final class Residents {
    private Residents() {}

    private static final double NEAR = 48, GONE = 66;
    private static final int MOST = 110;
    /** Blocks a tick, at a stroll. */
    private static final double PACE = 0.105;
    private static final String[] DAYS = {"mon", "tue", "wed", "thu", "fri", "sat", "sun"};
    private static final String[] DAY = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};

    /** What someone does on some days of the week (a bit each), between these hours, where. */
    record Entry(int days, double from, double to, String what, String where) { }

    /** Something to be at, in one place, for so long. */
    private record Step(Spot spot, int doing, int ticks) { }

    static final class Resident {
        final Person who;
        final String home, line;
        final int seed;
        final List<Entry> week = new ArrayList<>();
        Entry now;
        Step step;
        /** When they last had to be somewhere else, with someone about to see them come. */
        int changed = -99999, backAt;
        /** Which part of a meal or a round of the shops they're on. */
        int part;
        Dummy body;

        Resident(Person who, String home, String line, int seed) {
            this.who = who;
            this.home = home;
            this.line = line;
            this.seed = seed;
        }

        String given() {
            return who.name().substring(who.name().indexOf(' ') + 1);
        }
    }

    static final List<Resident> ALL = new ArrayList<>();
    private static final Entry HOME = new Entry(127, 0, 24, "home", ""), OUT = new Entry(127, 0, 24, "away", "out of town");
    private static final Map<BlockPos, Integer> OPENED = new HashMap<>();
    private static int budget;

    static void register() {
        read();
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (net.pglol.kata.Stage.closed) return;
            budget = 420;
            if (s.getTicks() % 10 == 0) keep(s);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            OPENED.clear();
            for (Resident r : ALL) {
                r.body = null;
                r.now = null;
                r.step = null;
                r.changed = -99999;
                r.backAt = 0;
            }
        });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").then(CommandManager.literal("home").requires(s -> s.hasPermissionLevel(2))
            .executes(c -> homes(c.getSource(), null))
            .then(CommandManager.argument("family", StringArgumentType.word()).suggests((c, b) -> CommandSource.suggestMatching(FAMILIES.values().stream().map(Family::name), b))
                .executes(c -> homes(c.getSource(), StringArgumentType.getString(c, "family")))))));
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").then(CommandManager.literal("who").requires(s -> s.hasPermissionLevel(2))
            .executes(c -> who(c.getSource(), null))
            .then(CommandManager.argument("name", StringArgumentType.greedyString()).suggests((c, b) -> CommandSource.suggestMatching(ALL.stream().map(r -> r.who.name()), b))
                .executes(c -> who(c.getSource(), StringArgumentType.getString(c, "name")))))));
    }

    // ---- whose house is whose

    /** A family: the one surname in the one house. `zone` is where they live (Resident.home), `door` where you'd stand to call on them. */
    record Family(String name, String zone, BlockPos door, String address) {
        /** Everyone in it. */
        List<Resident> people() {
            return ALL.stream().filter(r -> r.home.equals(zone)).toList();
        }
    }

    private static final Map<String, Family> FAMILIES = new java.util.LinkedHashMap<>();

    /** Every family in town with a house of its own, by surname (for quests: send someone to one and it's the right door). */
    static java.util.Collection<Family> families() {
        return FAMILIES.values();
    }

    static Family family(String surname) {
        return FAMILIES.get(surname.toLowerCase(java.util.Locale.ROOT));
    }

    /** The family this person's one of, or null (a lodger, someone from out of town). */
    static Family family(Resident r) {
        Family f = family(r.who.name().substring(0, r.who.name().indexOf(' ')));
        return f != null && f.zone.equals(r.home) ? f : null;
    }

    private static void homes() {
        try (var in = Residents.class.getResourceAsStream("/city/homes.txt")) {
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\r?\n")) {
                if (line.isBlank()) continue;
                String[] a = line.split("; ", 4), at = a[2].split(" ");
                FAMILIES.put(a[0].toLowerCase(java.util.Locale.ROOT), new Family(a[0], a[1], Town.in(Integer.parseInt(at[0]), Integer.parseInt(at[1]), Integer.parseInt(at[2])), a[3]));
            }
        } catch (Exception e) {
            throw new IllegalStateException("The town's homes (city/homes.txt) can't be read", e);
        }
        // (one house to a name: nobody else in town may have it)
        for (Resident r : ALL) {
            Family f = family(r.who.name().substring(0, r.who.name().indexOf(' ')));
            if (f != null && !f.zone.equals(r.home)) net.pglol.kata.KataCore.LOG.warn("{} has the {} family's name, and doesn't live with them", r.who.name(), f.name);
        }
    }

    private static int homes(ServerCommandSource s, String name) {
        if (name == null) {
            for (Family f : FAMILIES.values()) s.sendFeedback(() -> Text.literal(f.name + ": " + f.address + " (" + f.people().size() + ")"), false);
            return FAMILIES.size();
        }
        Family f = family(name);
        if (f == null) {
            s.sendError(Text.literal("There's no family called " + name + " here."));
            return 0;
        }
        s.sendFeedback(() -> Text.literal("The " + f.name + " family, " + f.address + ": " + String.join(", ", f.people().stream().map(Resident::given).toList()) + ". The door's at " + f.door.toShortString() + "."), false);
        return f.people().size();
    }

    // ---- the week

    private static void read() {
        for (String file : new String[] {"/kata_people.txt", "/kata_people_more.txt"}) try (var in = Residents.class.getResourceAsStream(file)) {
            Resident r = null;
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\r?\n")) {
                if (line.isBlank() || line.startsWith("#")) continue;
                if (line.startsWith(" ")) {
                    String[] a = line.trim().split(" ", 4), h = a[1].split("-");
                    r.week.add(new Entry(days(a[0]), Double.parseDouble(h[0]), Double.parseDouble(h[1]), a[2], a[3]));
                    continue;
                }
                String[] a = line.split("; ", 5);
                int[] l = java.util.Arrays.stream(a[1].split(" ")).mapToInt(Integer::parseInt).toArray();
                r = new Resident(new Person(a[0], Looks.of(l[0], l[1], l[2], l[3], l[4], l[5]), Float.parseFloat(a[2]), 0, null), a[3], a[4], a[0].hashCode() & 0xffff);
                ALL.add(r);
            }
        } catch (Exception e) {
            throw new IllegalStateException("The city's people (" + file + ") can't be read", e);
        }
        visitors();
        homes();
    }

    /** Everyone else who comes in: the same faces every week, on their own days. */
    private static void visitors() {
        Random r = Random.create(20270104L);
        String[] stalls = {"noodles", "tako", "curry", "burger", "crepe"}, shops = {"sora", "roku", "hall", "sora"}, lines = {
            "The queue's half the fun. That's what I tell myself.", "I come in on the same train every week. Same seat, too.", "Don't mind me, I'm only looking.",
            "Is it always this busy? I suppose I'm part of it.", "I said I'd be ten minutes. That was an hour ago.", "You train at the lake dojo? I can hear them from the road."};
        for (int i = 0; i < 34; i++) {
            Person p;
            do p = People.anyone(r, i % 6 == 5);
            while (known(p.name()) != null);
            Resident v = new Resident(p, "out", lines[i % lines.length], r.nextInt(65536));
            int days = 0;
            while (Integer.bitCount(days) < 3) days |= 1 << r.nextInt(7);
            double t = i % 6 == 5 ? 16 : 10 + r.nextInt(8);
            if (i % 3 == 2) { // the street: the convenience store, then something to eat
                boolean late = t > 15;
                v.week.add(new Entry(days, t, t + 1, "shop", "mart"));
                v.week.add(new Entry(days, t + 1, t + 2.5, late ? "eat" : i % 2 == 0 ? "eat" : "hang", late ? "izakaya" : i % 2 == 0 ? "ramen" : "street"));
            } else { // the mall
                v.week.add(new Entry(days, t, t + 1.5, "meal", stalls[r.nextInt(stalls.length)]));
                v.week.add(new Entry(days, t + 1.5, t + 3, "shop", shops[r.nextInt(shops.length)]));
            }
            ALL.add(v);
        }
        // And whoever's on the train, sat there till it goes: on to work or school and home again, some of them in the middle of the day.
        String[] rides = {"It goes when it goes. I've got a seat, that's all I ask.", "This one's the slow one. I like the slow one.", "Mind the gap. Nobody ever says it, so I do.",
            "I always end up missing my stop if I stand.", "Two more stops and I'm asleep. Wake me up, would you?", "The old train's seats are softer. Don't tell anyone."};
        for (int i = 0; i < 38; i++) {
            Person p;
            do p = People.anyone(r, i % 9 == 8);
            while (known(p.name()) != null);
            Resident v = new Resident(p, "out", rides[i % rides.length], r.nextInt(65536));
            double t = 5 + i * 12 / 38.0;
            v.week.add(new Entry(127, t, t + 4, "ride", "train"));
            if (t + 7.5 < 20) v.week.add(new Entry(127, t + 7.5, Math.min(23.5, t + 11.5), "ride", "train"));
            ALL.add(v);
        }
    }

    private static int days(String s) {
        int out = 0;
        List<String> all = List.of(DAYS);
        for (String part : s.split(",")) {
            String[] a = part.split("-");
            int from = all.indexOf(a[0]), to = all.indexOf(a[a.length - 1]);
            for (int d = from; ; d = (d + 1) % 7) {
                out |= 1 << d;
                if (d == to) break;
            }
        }
        return out;
    }

    /** Monday is 0. A day starts at midnight. */
    static int day(ServerWorld w) {
        return (int) Math.floorMod(Math.floorDiv(w.getTimeOfDay() + 6000, 24000L), 7L);
    }

    static double hour(ServerWorld w) {
        return Math.floorMod(w.getTimeOfDay() + 6000, 24000L) / 1000.0;
    }

    private static Entry at(Resident r, int day, double hour) {
        for (Entry e : r.week) if ((e.days >> day & 1) != 0 && hour >= e.from && hour < e.to) return e;
        return r.home.equals("out") ? OUT : HOME;
    }

    static Resident known(String name) {
        for (Resident r : ALL) if (r.who.name().equalsIgnoreCase(name)) return r;
        return null;
    }

    /** Where someone is right now, as you'd say it (for quests, and for whoever's asked). */
    static String where(Resident r, ServerWorld w) {
        double h = hour(w);
        Entry e = at(r, day(w), h);
        return switch (e.what) {
            case "home" -> h < 6.5 || h >= 22.5 ? "asleep at home" : "at home";
            case "away" -> r.home.equals("out") && e == OUT ? "out of town" : "off at " + e.where;
            case "work", "desk", "teach", "hold" -> "working at " + place(e.where);
            case "class" -> "in class";
            case "meal" -> "in the food court";
            default -> "at " + place(e.where);
        };
    }

    private static String place(String zone) {
        return switch (zone) {
            case "curry" -> "the curry counter in the mall";
            case "tako" -> "the takoyaki counter in the mall";
            case "noodles" -> "the noodle counter in the mall";
            case "burger" -> "the burger counter in the mall";
            case "crepe" -> "the crepe counter in the mall";
            case "sora" -> "Sora Threads, at the mall";
            case "roku" -> "the shoe shop, at the mall";
            case "hall", "front" -> "the mall";
            case "mart" -> "the convenience store";
            case "ramen" -> "the ramen shop";
            case "bikes" -> "Mori Cycles";
            case "izakaya" -> "the izakaya";
            case "street" -> "the shopping street";
            case "works" -> "the works";
            case "soko" -> "the warehouse";
            case "yard" -> "the works yard";
            case "dojo" -> "the lake dojo";
            case "dojo_kurogane" -> "the Kurogane dojo";
            case "dojo_shirasagi" -> "the Shirasagi dojo";
            case "dojo_tengu" -> "the Tengu dojo";
            case "dojo_chikurin" -> "the dojo at the end of the lane";
            case "office_block" -> "the offices";
            case "building_site" -> "the building site";
            case "harbour" -> "the harbour";
            case "station_yard" -> "the station";
            case "train" -> "the train";
            case "neon_gate" -> "the neon streets";
            case "festival" -> "the shrine stalls";
            case "old_slope" -> "the old slope";
            case "canal_side" -> "the canal";
            case "bath_park" -> "the bath house";
            case "school_grounds", "school_wing", "school_corner" -> "the school";
            default -> zone.startsWith("school") ? "class" : zone.replace('_', ' ');
        };
    }

    private static String clock(double h) {
        int q = (int) h, m = (int) Math.round((h - q) * 60), x = q % 12 == 0 ? 12 : q % 12;
        return x + (m == 0 ? "" : ":" + (m < 10 ? "0" : "") + m) + (q % 24 < 12 ? " in the morning" : q < 17 ? " in the afternoon" : " at night");
    }

    // ---- who's really there

    private static ServerWorld world(MinecraftServer s, Spot spot) {
        return s.getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.of(spot.world())));
    }

    private static boolean near(ServerWorld w, Vec3d at, double far) {
        for (ServerPlayerEntity p : w.getPlayers()) if (p.squaredDistanceTo(at) < far * far) return true;
        return false;
    }

    private static void keep(MinecraftServer s) {
        List<Spot> spots = CityPlan.spots();
        if (spots.isEmpty()) return;
        ServerWorld w = world(s, spots.get(0));
        if (w == null) return;
        int now = s.getTicks(), day = day(w), bodies = 0;
        for (Resident r : ALL) if (r.body != null) bodies++;
        for (Resident r : ALL) {
            Entry e = at(r, day, hour(w) + (r.seed % 16 - 8) / 60.0); // (nobody's to the minute)
            if (e != r.now) {
                r.changed = r.now == null ? -99999 : now;
                r.now = e;
                r.step = null;
                r.part = 0;
            }
            if (r.body != null && (r.body.isRemoved() || r.body.isDead())) {
                if (r.body.isDead()) r.backAt = now + 20 * 180;
                r.body = null;
            }
            if (r.body != null) {
                if (!near(w, r.body.getPos(), GONE)) {
                    r.body.discard();
                    r.body = null;
                }
                continue;
            }
            if (now < r.backAt || bodies >= MOST || w.getPlayers().isEmpty()) continue;
            if (r.step == null) r.step = choose(r, w);
            if (r.step == null || !near(w, r.step.spot.at(), NEAR) || !w.shouldTickEntity(r.step.spot.stand())) continue;
            // Someone was here when they set off: seen coming, from the edge of the place. Otherwise they've been here a while.
            Spot edge = now - r.changed < 900 ? edge(r.step.spot.at(), r.step.spot.plan()) : null;
            if (edge != null && w.shouldTickEntity(edge.stand())) born(r, w, edge, false);
            else born(r, w, r.step.spot, true);
            bodies++;
        }
        doors(w, now);
    }

    private static void born(Resident r, ServerWorld w, Spot at, boolean there) {
        BlockPos b = at.stand();
        var shape = w.getBlockState(b).getCollisionShape(w, b);
        Vec3d p = new Vec3d(b.getX() + .5, b.getY() + (shape.isEmpty() ? 0 : Math.min(1, shape.getMax(net.minecraft.util.math.Direction.Axis.Y))), b.getZ() + .5);
        Dummy d = People.make(w, p, at.yaw(), r.who);
        d.setLook(dressed(r, w));
        Townsfolk.Folk f = new Townsfolk.Folk(role(r), null, 0, false, (x, by) -> says(r, by), r.seed);
        Routine go = new Routine(r);
        f.routine = go;
        go.in = at.plan();
        d.life = f;
        d.mortal = false;
        d.ways(true, true);
        w.spawnEntity(d);
        r.body = d;
        if (there) go.arrive(d);
    }

    /** What they've put on today: for the work they're at (or a job they're known by), for an evening in, or for the rain. */
    private static int dressed(Resident r, ServerWorld w) {
        int look = r.who.look(), age = Looks.hairColour(look) == Looks.GREY ? Folk.OLD : student(r) ? Folk.YOUNG : Folk.GROWN, job = Folk.NONE;
        Entry e = r.now;
        double h = hour(w);
        if (e != null) switch (e.what) {
            case "work" -> job = job(e.where);
            case "teach" -> job = Folk.TEACHER;
            case "desk" -> job = Folk.OFFICE;
            case "home" -> job = h < 6.5 || h >= 22 ? Folk.BEDTIME : h >= 19 ? Folk.AT_HOME : Folk.NONE;
            case "visit" -> {
                if (e.where.equals("festival")) job = Folk.FESTIVAL;
                else if (e.from < 8.5) job = job(e.where); // (they're at work there, by the look of them)
            }
            default -> {
                if (w.isRaining() && r.seed % 3 == 0 && List.of("hang", "visit", "walk").contains(e.what)) job = Folk.RAIN;
            }
        }
        return Folk.with(look, job, age, Folk.EITHER);
    }

    private static boolean student(Resident r) {
        for (Entry e : r.week) if (e.what.equals("class") || e.what.equals("away") && e.where.contains("school")) return true;
        return false;
    }

    private static int job(String zone) {
        return switch (zone) {
            case "ramen", "noodles" -> Folk.RAMEN;
            case "curry", "burger", "izakaya" -> Folk.CHEF;
            case "crepe" -> Folk.BARISTA;
            case "mart" -> Folk.KONBINI;
            case "sora", "roku", "tako" -> Folk.SHOP;
            case "bikes", "works" -> Folk.MECHANIC;
            case "soko" -> Folk.DELIVERY;
            case "building_site" -> Folk.BUILDER;
            case "harbour" -> Folk.FISHER;
            case "station_yard" -> Folk.STATION;
            default -> Folk.NONE;
        };
    }

    private static String role(Resident r) {
        for (Entry e : r.week) if (e.what.equals("work")) return switch (e.where) {
            case "dojo" -> "Sensei";
            case "works", "soko" -> "Works hand";
            case "mart" -> "Shop clerk";
            case "bikes" -> "Bike mechanic";
            case "sora", "roku" -> "Shop assistant";
            default -> "Cook";
        };
        for (Entry e : r.week) switch (e.what) {
            case "class" -> { return "Student"; }
            case "teach" -> { return "Teacher"; }
            case "hold" -> { return "Sensei"; }
            case "desk" -> { return "Office worker"; }
            case "visit" -> {
                if (List.of("harbour", "building_site", "station_yard").contains(e.where) && e.from < 8.5) return "Works hand";
            }
            default -> { }
        }
        return "";
    }

    /** Where someone comes in or goes out by, nearest here, in the same place. */
    private static Spot edge(Vec3d here, String plan) {
        Spot best = null;
        for (Spot s : CityPlan.spots()) if (s.kind().equals("edge") && s.plan().equals(plan) && (best == null || s.at().squaredDistanceTo(here) < best.at().squaredDistanceTo(here))) best = s;
        if (best != null && best.at().squaredDistanceTo(here) < 80 * 80) return best;
        // Nowhere's marked: off down the street.
        best = null;
        double b = 0;
        for (Spot s : CityPlan.spots("town", "walk")) {
            double d = s.at().distanceTo(here);
            if (d < 24 || d > 60 || Math.abs(s.at().y - here.y) > 9) continue;
            double q = 1 / (1 + Math.abs(d - 38)) + Math.floorMod(s.stand().hashCode(), 97) / 400.0;
            if (q > b) {
                b = q;
                best = s;
            }
        }
        return best;
    }

    // ---- what to do next

    private static Step choose(Resident r, ServerWorld w) {
        Entry e = r.now;
        Random n = w.random;
        double h = hour(w);
        int part = r.part++;
        return switch (e.what) {
            case "away" -> null;
            case "work" -> step(r, w, e.where, "work", e.where.equals("dojo") ? 0 : Dummy.WORK, 500 + n.nextInt(900));
            case "train" -> step(r, w, e.where, "train", Dummy.TRAIN, 2400);
            case "ride" -> step(r, w, "train", "seat", n.nextInt(3) == 0 ? Dummy.PHONE : Dummy.SIT, 99999);
            case "eat" -> or(step(r, w, e.where, "seat", Dummy.EAT, 99999), step(r, w, "street", "seat", Dummy.PHONE, 1200));
            case "meal" -> part == 0 ? or(step(r, w, e.where, "buy", 0, 140 + n.nextInt(80)), step(r, w, "court", "seat", Dummy.EAT, 99999)) : step(r, w, "court", "seat", Dummy.EAT, 99999);
            case "shop" -> part % 5 == 4 ? or(step(r, w, e.where, "buy", 0, 160 + n.nextInt(80)), step(r, w, e.where, "browse", Dummy.BROWSE, 300)) : or(step(r, w, e.where, "browse", Dummy.BROWSE, 200 + n.nextInt(360)), step(r, w, e.where, "buy", 0, 200));
            case "class" -> or(step(r, w, e.where, "pupil", Dummy.SIT, 99999), step(r, w, "school_grounds", "seat", Dummy.SIT, 2400));
            case "teach" -> or(step(r, w, e.where, part % 3 == 2 ? "podium" : "teach", part % 3 == 2 ? 0 : Dummy.WORK, 400 + n.nextInt(500)), step(r, w, e.where, "teach", 0, 600));
            case "desk" -> part % 5 == 4 ? or(step(r, w, e.where, "browse", Dummy.BROWSE, 200 + n.nextInt(200)), step(r, w, e.where, "seat", Dummy.SIT, 1800))
                : or(step(r, w, e.where, "seat", Dummy.SIT, 1800 + n.nextInt(1800)), step(r, w, e.where, "stand", Dummy.PHONE, 600));
            case "drill" -> or(step(r, w, e.where, "train", Dummy.TRAIN, 2400), step(r, w, e.where, "stand", 0, 800));
            case "hold" -> or(step(r, w, e.where, "stand", 0, 600 + n.nextInt(600)), step(r, w, e.where, "browse", 0, 600));
            case "visit" -> switch (n.nextInt(5)) {
                case 0, 1 -> or(step(r, w, e.where, "seat", n.nextInt(3) == 0 ? Dummy.EAT : Dummy.SIT, 900 + n.nextInt(1500)), step(r, w, e.where, "stand", Dummy.PHONE, 500 + n.nextInt(500)));
                case 2 -> or(step(r, w, e.where, "stand", n.nextBoolean() ? Dummy.PHONE : Dummy.POCKETS, 400 + n.nextInt(600)), step(r, w, e.where, "seat", Dummy.SIT, 1200));
                default -> or(step(r, w, e.where, "browse", role(r).equals("Works hand") ? Dummy.WORK : Dummy.BROWSE, 250 + n.nextInt(400)), step(r, w, e.where, "seat", Dummy.SIT, 1200));
            };
            case "hang" -> or(part % 2 == 0 ? step(r, w, e.where, "seat", Dummy.SIT, 1200 + n.nextInt(1200)) : null,
                or(step(r, w, e.where, "browse", Dummy.PHONE, 300 + n.nextInt(400)), step(r, w, e.where, "stand", Dummy.PHONE, 500 + n.nextInt(600))));
            default -> h < 6.5 || h >= 22.5 ? step(r, w, r.home, "bed", Dummy.LIE, 99999)
                : (h < 8 || h >= 18 && h < 20) && part % 2 == 0 ? or(step(r, w, r.home, "cook", Dummy.WORK, 500 + n.nextInt(500)), rest(r, w, n)) : rest(r, w, n);
        };
    }

    private static Step rest(Resident r, ServerWorld w, Random n) {
        boolean floor = n.nextBoolean();
        return or(step(r, w, r.home, floor ? "floor" : "seat", floor ? Dummy.FLOOR : Dummy.SIT, 900 + n.nextInt(1500)), or(step(r, w, r.home, floor ? "seat" : "floor", floor ? Dummy.SIT : Dummy.FLOOR, 1200), step(r, w, r.home, "browse", Dummy.BROWSE, 500)));
    }

    private static Step or(Step a, Step b) {
        return a != null ? a : b;
    }

    /** A free place of that kind there (null: it isn't built, or they're all taken). */
    private static Step step(Resident r, ServerWorld w, String zone, String kind, int doing, int ticks) {
        List<Spot> free = new ArrayList<>();
        for (Spot s : CityPlan.spots(zone, kind)) if (!taken(r, w, s)) free.add(s);
        if (free.isEmpty()) return null;
        // (their own bed every night)
        return new Step(kind.equals("bed") ? free.get(0) : free.get(w.random.nextInt(free.size())), doing, ticks);
    }

    private static boolean taken(Resident r, ServerWorld w, Spot s) {
        for (Resident o : ALL) if (o != r && o.step != null && o.step.spot == s) return true;
        return w.isChunkLoaded(s.stand().getX() >> 4, s.stand().getZ() >> 4) && !w.getEntitiesByClass(Seats.Seat.class, new Box(BlockPos.ofFloored(s.at())).expand(0, .6, 0), x -> true).isEmpty();
    }

    // ---- doing it

    /** One body's way through its day: there, at it, and on to the next. */
    static final class Routine implements Townsfolk.Day {
        private final Resident r;
        private Step at;
        private int until, stuck, fails, pauseUntil, movedAt;
        private Footpath look;
        private List<Vec3d> way;
        private int i;
        private Vec3d movedFrom = Vec3d.ZERO;
        private boolean leaving;
        private Spot going;
        /** The place they're in. */
        private String in = "";

        Routine(Resident r) {
            this.r = r;
        }

        /** Something's come up: they'll pick up where they left off. */
        @Override
        public void broken() {
            at = null;
            look = null;
            way = null;
        }

        private void arrive(Dummy d) {
            at = r.step;
            in = at.spot.plan();
            until = d.age + at.ticks;
            fails = 0;
            Spot s = at.spot;
            if (at.doing == Dummy.SIT || at.doing == Dummy.EAT || at.doing == Dummy.FLOOR || at.doing == Dummy.LIE) d.settle(at.doing, s.at(), s.yaw());
            else d.busyWith(at.doing);
        }

        @Override
        public void tick(Dummy d) {
            ServerWorld w = (ServerWorld) d.getWorld();
            if (at != null && at == r.step) {
                if (d.age < until) {
                    if (!d.seated()) {
                        d.stand();
                        d.busyWith(at.doing);
                        turn(d, at.spot.yaw());
                        if (at.doing == 0 || at.doing == Dummy.WORK) glance(d);
                    } else if (at.doing != Dummy.LIE && at.doing != Dummy.EAT) glance(d);
                    return;
                }
                r.step = null;
            }
            if (at != null) {
                at = null;
                d.rise();
            }
            if (d.age < pauseUntil) {
                d.stand();
                return;
            }
            // Where next: somewhere of theirs, or off the edge of the place if that's a long way or out of town.
            if (r.step == null && !r.now.what.equals("away")) {
                r.step = choose(r, w);
                if (r.step == null) {
                    pauseUntil = d.age + 60;
                    return;
                }
            }
            boolean off = r.step == null || r.step.spot.at().squaredDistanceTo(d.getPos()) > 75 * 75;
            Spot to = off ? leaving && going != null ? going : edge(d.getPos(), going == null && leaving ? "" : in) : r.step.spot;
            if (to == null) {
                gone(d);
                return;
            }
            if (to != going) {
                going = to;
                look = null;
                way = null;
            }
            leaving = off;
            if (way == null) {
                seek(d, w, to);
                return;
            }
            if (i >= way.size()) {
                way = null;
                d.stand();
                if (off) {
                    if (!Walks.seen(w, d.getPos(), 12, 48)) gone(d);
                    else going = null; // (not in front of anyone: a bit further on first)
                } else arrive(d);
                return;
            }
            Vec3d next = way.get(i);
            if (d.getPos().subtract(next).horizontalLengthSquared() < (i == way.size() - 1 ? .02 : .06) || i < way.size() - 1 && d.past(next, way.get(i + 1))) {
                i++;
                return;
            }
            if (door(d, w, next)) {
                d.stand();
                return;
            }
            if (Traffic.waits(d, next)) { // (a car's coming)
                d.stand();
                movedAt = d.age;
                return;
            }
            d.busyWith(0);
            d.through(i < way.size() - 1).stroll(next, PACE * (0.92 + (r.seed % 9) * 0.02));
            if (d.age - movedAt > 40) {
                if (d.getPos().squaredDistanceTo(movedFrom) < .25 && ++stuck > 1) {
                    way = null;
                    stuck = 0;
                    failed(d);
                }
                movedAt = d.age;
                movedFrom = d.getPos();
            }
        }

        private void seek(Dummy d, ServerWorld w, Spot to) {
            d.stand();
            if (look == null) look = new Footpath(w, d.getPos(), to.stand());
            if (budget <= 0) return;
            budget -= look.look(budget);
            if (!look.over) return;
            way = look.way;
            look = null;
            i = 0;
            movedAt = d.age;
            movedFrom = d.getPos();
            if (way == null) {
                net.pglol.kata.KataCore.LOG.info("{} finds no way from {} to {} {} at {}", r.who.name(), d.getBlockPos().toShortString(), to.zone(), to.kind(), to.stand().toShortString());
                failed(d);
            }
        }

        /** No getting there: somewhere else, and in the end out of sight and back where they should be. */
        private void failed(Dummy d) {
            pauseUntil = d.age + 40;
            r.step = null;
            if (++fails < 3) return;
            boolean seen = d.getWorld().getPlayers().stream().anyMatch(p -> p.squaredDistanceTo(d) < 24 * 24 && p.canSee(d));
            if (!seen || fails > 8) gone(d);
        }

        private void gone(Dummy d) {
            d.discard();
            r.body = null;
        }

        /** A shut door on the way: opened, and waited for. */
        private boolean door(Dummy d, ServerWorld w, Vec3d next) {
            Vec3d dir = next.subtract(d.getPos()).multiply(1, 0, 1);
            double far = Math.min(1.1, dir.length());
            dir = dir.normalize();
            for (double t = 0; t <= far; t += .35) {
                BlockPos p = BlockPos.ofFloored(d.getX() + dir.x * t, d.getY() + .3, d.getZ() + dir.z * t);
                for (int k = 0; k < 3; k++) {
                    BlockState s = w.getBlockState(p.down(k));
                    if (!(s.getBlock() instanceof CityDoor c)) continue;
                    if (s.get(CityDoor.OPEN)) {
                        OPENED.computeIfPresent(p.down(k), (a, b) -> w.getServer().getTicks());
                        return d.age < pauseUntil;
                    }
                    if (!c.how.equals("auto")) {
                        c.move(w, p.down(k), s, true);
                        OPENED.put(p.down(k).toImmutable(), w.getServer().getTicks());
                        pauseUntil = d.age + (int) (c.takes() * .6);
                    }
                    return true;
                }
            }
            return false;
        }

        private static void glance(Dummy d) {
            var p = d.getWorld().getClosestPlayer(d, 4.5);
            if (p == null) return;
            // (sat down, only at someone they could turn their head to)
            if (d.seated() && Math.abs(MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(d.getX() - p.getX(), p.getZ() - d.getZ())) - d.getYaw())) > 75) return;
            d.getLookControl().lookAt(p, 12, 30);
        }

        private static void turn(Dummy d, float to) {
            float y = MathHelper.stepUnwrappedAngleTowards(d.getYaw(), to, 9);
            d.setYaw(y);
            d.setBodyYaw(y);
        }
    }

    // ---- doors behind them, and the shop's shutter up while someone's in

    private static final Map<Spot, List<BlockPos>> SHUTTERS = new java.util.IdentityHashMap<>();
    private static final Map<BlockPos, Boolean> UP = new HashMap<>();

    private static void doors(ServerWorld w, int now) {
        for (Iterator<Map.Entry<BlockPos, Integer>> it = OPENED.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            BlockPos p = e.getKey();
            if (now - e.getValue() < 30) continue;
            if (!w.isChunkLoaded(p.getX() >> 4, p.getZ() >> 4)) {
                it.remove();
                continue;
            }
            BlockState s = w.getBlockState(p);
            boolean shutter = Boolean.TRUE.equals(UP.get(p));
            if (!shutter && s.getBlock() instanceof CityDoor c && s.get(CityDoor.OPEN)) {
                if (!w.getEntitiesByClass(LivingEntity.class, new Box(p).expand(1.1, .5, 1.1), x -> !x.isSpectator()).isEmpty()) continue;
                c.move(w, p, s, false);
            }
            it.remove();
        }
        if (now % 40 != 0) return;
        Map<BlockPos, Boolean> want = new HashMap<>();
        for (Spot s : CityPlan.spots()) {
            if (!s.kind().equals("work") || !w.isChunkLoaded(s.stand().getX() >> 4, s.stand().getZ() >> 4) || !near(w, s.at(), GONE)) continue;
            List<BlockPos> all = SHUTTERS.computeIfAbsent(s, x -> shutters(w, x));
            if (all.isEmpty()) continue;
            boolean in = false;
            for (Resident r : ALL) in |= r.now != null && r.now.what.equals("work") && r.now.where.equals(s.zone()) && (r.body == null || r.body.squaredDistanceTo(s.at()) < 14 * 14);
            for (BlockPos p : all) want.merge(p, in, Boolean::logicalOr);
        }
        want.forEach((p, up) -> {
            if (up.equals(UP.put(p, up))) return; // (only as it changes: whoever's there may do as they like with it between)
            BlockState s = w.getBlockState(p);
            if (s.getBlock() instanceof CityDoor c && s.get(CityDoor.OPEN) != up) c.move(w, p, s, up);
        });
    }

    /** A shop's shutter, and nobody in to put it up. */
    static boolean closed(net.minecraft.world.World w, BlockPos p) {
        return w == Town.w && Boolean.FALSE.equals(UP.get(p));
    }

    private static List<BlockPos> shutters(ServerWorld w, Spot s) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos o = s.stand();
        for (BlockPos p : BlockPos.iterate(o.add(-9, -1, -9), o.add(9, 1, 9)))
            if (w.isChunkLoaded(p.getX() >> 4, p.getZ() >> 4) && w.getBlockState(p).getBlock() instanceof CityDoor c && c.how.equals("garage")) out.add(p.toImmutable());
        return out;
    }

    /** The places have been built again: nothing that was known about them holds. */
    static void moved() {
        SHUTTERS.clear();
        UP.clear();
        for (Resident r : ALL) {
            r.step = null;
            if (r.body != null) r.body.discard();
            r.body = null;
        }
    }

    // ---- what they say

    private static Line says(Resident r, ServerPlayerEntity by) {
        ServerWorld w = by.getServerWorld();
        if (r.body != null && r.body.doing() == Dummy.LIE) return new Line("Mm? ...What time is it?", new Choice("Sorry. Go back to sleep.", p -> null));
        return new Line(r.line, new Choice("What are you up to today?", p -> new Line(today(r, w), new Choice("Thanks.", x -> null))),
            new Choice("I'm looking for someone.", p -> ask(r, w)), new Choice("See you.", p -> null));
    }

    private static String today(Resident r, ServerWorld w) {
        int day = day(w);
        double h = hour(w);
        List<String> plans = new ArrayList<>();
        for (Entry e : r.week) {
            if ((e.days >> day & 1) == 0 || e.to <= h) continue;
            String till = e.from <= h ? "till " + clock(e.to) : "from " + clock(e.from);
            plans.add((switch (e.what) {
                case "work", "desk", "teach", "hold" -> "work, " + place(e.where);
                case "class" -> "school";
                case "drill" -> "training at " + place(e.where);
                case "train" -> "training at the dojo";
                case "meal" -> "something to eat at the mall";
                case "ride" -> "my train";
                case "eat" -> "a meal at " + place(e.where);
                case "away" -> "I'm at " + e.where;
                case "shop" -> "a look round " + place(e.where);
                default -> "nothing much, round " + place(e.where);
            }) + " " + till);
        }
        if (plans.isEmpty()) return DAY[day] + "? Nothing left on today. Home, and feet up.";
        return "It's " + DAY[day] + ", so... " + String.join(". Then ", plans) + ".";
    }

    /** Three people they'd know: their own household first, then whoever they work with, then anyone with a name about town. */
    private static Line ask(Resident r, ServerWorld w) {
        List<Resident> know = new ArrayList<>();
        for (int pass = 0; pass < 3; pass++) for (int k = 0; k < ALL.size() && know.size() < 3; k++) {
            Resident o = ALL.get(pass < 2 ? k : (k + r.seed + day(w) * 7) % ALL.size());
            if (o == r || know.contains(o) || o.week.stream().noneMatch(e -> e.what.equals("work")) && o.home.equals("out")) continue;
            boolean kin = !r.home.equals("out") && o.home.equals(r.home), mate = r.week.stream().anyMatch(a -> a.what.equals("work") && o.week.stream().anyMatch(b -> b.what.equals("work") && b.where.equals(a.where)));
            if (pass == 0 ? kin : pass == 1 ? mate : true) know.add(o);
        }
        List<Choice> out = new ArrayList<>();
        for (Resident o : know) out.add(new Choice(o.who.name(), p -> new Line(o.given() + "? On a " + DAY[day(w)] + ", this time of day... " + where(o, w) + ", I should think.", new Choice("Thanks.", x -> null))));
        out.add(new Choice("Never mind.", p -> null));
        return new Line("Who are you after?", out.toArray(Choice[]::new));
    }

    private static int who(ServerCommandSource s, String name) {
        List<Spot> spots = CityPlan.spots();
        ServerWorld w = spots.isEmpty() ? s.getWorld() : world(s.getServer(), spots.get(0));
        if (name != null) {
            Resident r = known(name);
            if (r == null) {
                s.sendError(Text.literal("Nobody called " + name + "."));
                return 0;
            }
            s.sendFeedback(() -> Text.literal(tell(r, w)), false);
            return 1;
        }
        long there = ALL.stream().filter(r -> r.body != null).count();
        s.sendFeedback(() -> Text.literal(DAY[day(w)] + String.format(java.util.Locale.ROOT, " %.1f", hour(w)) + ": " + there + " about, of " + ALL.size()), false);
        for (Resident r : ALL) if (r.body != null) s.sendFeedback(() -> Text.literal(tell(r, w)), false);
        return (int) there;
    }

    private static String tell(Resident r, ServerWorld w) {
        return r.who.name() + ": " + where(r, w) + (r.body == null ? "" : ", " + (r.body.doing() == 0 ? "on their feet" : "doing " + r.body.doing()) + " at " + r.body.getBlockPos().toShortString()
            + (r.step == null ? "" : " (" + r.step.spot.zone() + " " + r.step.spot.kind() + " " + r.step.spot.stand().toShortString() + ")"));
    }
}
