package net.pglol.katamod.story;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.KataCore;
import net.pglol.kata.Looks;
import net.pglol.katamod.Cast;
import net.pglol.katamod.Characters;
import net.pglol.katamod.Party;
import net.pglol.katamod.Spoken;
import net.pglol.katamod.Town;
import net.pglol.katamod.story.Meeting.Opt;
import net.pglol.katamod.wear.Garment;
import net.pglol.katamod.wear.Persona;
import net.pglol.katamod.wear.Rail;
import net.pglol.katamod.wear.Slot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The first walk: headphones off the desk, out of the door, over the road and up the lane to the park, where some kids have a ball. Nothing
 * ever takes the keys: people do what they do as you come by, and it goes as fast as you walk. A party that's out together has one walk
 * between them, and it's the host's: the same people, the same ball. They wait for the host, and it's the host they ask; the others can say
 * what they'd say (Talk.share).
 */
public final class Outing {
    private Outing() {}

    /** Your headphones on their stand, and the places along the way. */
    public static final Vec3d PHONES = Cast.at(224.47, 11.31, 237.5), LANE = Cast.at(236.5, 5, 203), CROSSING = Cast.at(236.5, 5, 179), PARK_IN = Cast.at(244.5, 5, 172.5), FIELD = Cast.at(245.5, 5, 157);
    /** The open sand: nothing on it anywhere between these (the octopus lies south of it, the swings and the frame west). Everything that goes on here goes on in it. */
    static final Vec3d SAND = Cast.at(239.5, 5, 152.6), SAND_END = Cast.at(252.6, 5, 161.5);

    /** Server -> you: how far it's got round you, in the opening. yours: it's your own (not your party's host's). */
    public record At(int step, boolean yours) implements CustomPayload {
        public static final Id<At> ID = new Id<>(Identifier.of("kata", "outing"));
        public static final PacketCodec<RegistryByteBuf, At> CODEC = PacketCodec.of((v, b) -> b.writeVarInt(v.step).writeBoolean(v.yours), b -> new At(b.readVarInt(), b.readBoolean()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Server -> you: somebody does something (client WalkView has what each looks like), to or at somebody else (-1: nobody). */
    public record Act(int who, String what, int at) implements CustomPayload {
        public static final Id<Act> ID = new Id<>(Identifier.of("kata", "outing_act"));
        public static final PacketCodec<RegistryByteBuf, Act> CODEC = PacketCodec.of((v, b) -> {
            b.writeInt(v.who);
            b.writeString(v.what);
            b.writeInt(v.at);
        }, b -> new Act(b.readInt(), b.readString(16), b.readInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Server -> you: the ball goes from one place to another in so many ticks, this high on the way (0: along the ground). ticks -1: it's gone. */
    public record Ball(Vec3d from, Vec3d to, int ticks, float high) implements CustomPayload {
        public static final Id<Ball> ID = new Id<>(Identifier.of("kata", "outing_ball"));
        public static final PacketCodec<RegistryByteBuf, Ball> CODEC = PacketCodec.of((v, b) -> {
            b.writeVec3d(v.from);
            b.writeVec3d(v.to);
            b.writeVarInt(v.ticks + 1);
            b.writeFloat(v.high);
        }, b -> new Ball(b.readVec3d(), b.readVec3d(), b.readVarInt() - 1, b.readFloat()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** You -> server: "phones" (taken off the stand), "kick". */
    public record Did(String what) implements CustomPayload {
        public static final Id<Did> ID = new Id<>(Identifier.of("kata", "outing_did"));
        public static final PacketCodec<RegistryByteBuf, Did> CODEC = PacketCodec.of((v, b) -> b.writeString(v.what), b -> new Did(b.readString(16)));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    // ---- who's out ----

    /** Something that's to happen, and when (by the walk's own clock). */
    private record Later(int at, Runnable what) { }

    static final class Play {
        /** Whose it is. */
        final UUID first;
        final Set<UUID> in = new LinkedHashSet<>();
        ServerWorld w;
        int age;
        final List<Later> later = new ArrayList<>();
        final Set<String> done = new java.util.HashSet<>();
        /** On the street. */
        Cast.Actor neighbour, tall, small;
        /** At the park: who has the ball about, and the two who'd sooner you hadn't come. */
        Cast.Actor riku, nao, taiga, sota, kaito, mei;
        Vec3d ball;
        /** When it gets there; whose it is then (a kid, or a player); how many times it's come back from one of you; whom it last came from. */
        int lands;
        Cast.Actor holds;
        UUID yours;
        int kicks, passes;
        /** The ones after a welcome fee (see Welcome); how long they've stayed on since; when they sat down; and the ball's let be. */
        Welcome.Crash crash;
        int stayed, since;
        boolean still;
        Cast.Actor last;

        Play(UUID first) {
            this.first = first;
        }

        void in(int ticks, Runnable what) {
            later.add(new Later(age + ticks, what));
        }

        boolean once(String what) {
            return done.add(what);
        }

        List<Cast.Actor> playing() {
            return java.util.stream.Stream.of(riku, nao, taiga, sota).filter(a -> a != null).toList();
        }

        List<Cast.Actor> all() {
            return java.util.stream.Stream.of(neighbour, tall, small, riku, nao, taiga, sota, kaito, mei, crash == null ? null : crash.genji, crash == null ? null : crash.doba, crash == null ? null : crash.pin).filter(a -> a != null).toList();
        }
    }

    static final List<Play> ON = new ArrayList<>();
    /** What each was last told of how far they are; and who's got their hands up to their ears (till when). */
    private static final Map<UUID, At> TOLD = new HashMap<>();
    private static final Map<UUID, Integer> PUTTING = new HashMap<>();
    private static final Random DICE = new Random();

    static void register() {
        PayloadTypeRegistry.playS2C().register(At.ID, At.CODEC);
        PayloadTypeRegistry.playS2C().register(Act.ID, Act.CODEC);
        PayloadTypeRegistry.playS2C().register(Ball.ID, Ball.CODEC);
        PayloadTypeRegistry.playC2S().register(Did.ID, Did.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Did.ID, (m, ctx) -> did(ctx.player(), m.what()));
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> {
            TOLD.remove(h.player.getUuid());
            PUTTING.remove(h.player.getUuid());
        });
        Welcome.register();
        ServerTickEvents.END_SERVER_TICK.register(Outing::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            for (Play y : ON) y.all().forEach(Cast.Actor::gone);
            ON.clear();
            TOLD.clear();
            PUTTING.clear();
        });
    }

    /** Out on it: nobody's to pick a fight with them till they've met everyone. */
    public static boolean in(ServerPlayerEntity p) {
        int at = Story.seen(p, Story.OPENING);
        return at >= Story.HOME && (at < Story.MET || at <= Story.BACK && of(p.getUuid()) != null);
    }

    private static Play of(UUID who) {
        for (Play y : ON) if (y.in.contains(who)) return y;
        return null;
    }

    static List<ServerPlayerEntity> here(Play y) {
        List<ServerPlayerEntity> l = new ArrayList<>();
        for (UUID u : y.in) {
            ServerPlayerEntity p = y.w.getServer().getPlayerManager().getPlayer(u);
            if (p != null && p.getWorld() == y.w && !p.isSpectator()) l.add(p);
        }
        return l;
    }

    /** Whose walk it is, if they're about. */
    static ServerPlayerEntity chief(Play y) {
        for (ServerPlayerEntity p : here(y)) if (p.getUuid().equals(y.first)) return p;
        return null;
    }

    /** The same, if they're that near. */
    private static ServerPlayerEntity chief(Play y, Vec3d to, double within) {
        ServerPlayerEntity p = chief(y);
        return p != null && p.getPos().squaredDistanceTo(to) < within * within ? p : null;
    }

    static void act(Play y, Entity who, String what, Entity at) {
        Act m = new Act(who.getId(), what, at == null ? -1 : at.getId());
        for (ServerPlayerEntity p : here(y)) if (ServerPlayNetworking.canSend(p, Act.ID)) ServerPlayNetworking.send(p, m);
    }

    static void say(Play y, Cast.Actor who, String what) {
        for (ServerPlayerEntity p : here(y)) if (p.squaredDistanceTo(who.body) < 26 * 26) {
            Spoken.say(p, who.body, what);
            if (ServerPlayNetworking.canSend(p, Act.ID)) ServerPlayNetworking.send(p, new Act(p.getId(), "look", who.id())); // (your head goes round to them)
        }
    }

    /**
     * Somebody's said something, and whose walk it is could answer (any of theirs who are near can say what they'd say). It goes on (`then`,
     * or nothing) once they have, and they've been answered; or once it's plain they won't.
     */
    static void ask(Play y, Cast.Actor who, ServerPlayerEntity to, String person, String about, int ticks, Runnable then, Opt... opts) {
        List<ServerPlayerEntity> all = here(y);
        if (!all.contains(to)) {
            if (then != null) then.run();
            return;
        }
        Meeting.ask(to, person, who.body, about, ticks, all, o -> {
            boolean reply = o != null && !o.reply().isEmpty();
            if (o != null && o.label().startsWith("(")) act(y, to, o.label().startsWith("(Shrug") ? "shrug" : o.label().startsWith("(Wave") ? "wave" : "nod", who.body);
            if (reply) y.in(26, () -> say(y, who, o.reply()));
            if (then != null) y.in(reply ? 26 + Math.min(80, 20 + o.reply().length()) : 8, then);
        }, opts);
    }

    private static ServerPlayerEntity nearest(Play y, Vec3d to, double within) {
        ServerPlayerEntity best = null;
        double d = within * within;
        for (ServerPlayerEntity p : here(y)) {
            double q = p.getPos().squaredDistanceTo(to);
            if (q < d) {
                d = q;
                best = p;
            }
        }
        return best;
    }

    static float yaw(Vec3d from, Vec3d to) {
        return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z));
    }

    // ---- what you do ----

    private static void did(ServerPlayerEntity p, String what) {
        if (what.equals("phones")) {
            if (Story.lead(p) != p || Story.at(p, Story.OPENING) != Story.HOME || PUTTING.containsKey(p.getUuid()) || p.getPos().squaredDistanceTo(PHONES) > 16) return;
            PUTTING.put(p.getUuid(), p.server.getTicks() + 60);
            Act m = new Act(p.getId(), "don", -1);
            for (ServerPlayerEntity o : p.getServerWorld().getPlayers(q -> q.squaredDistanceTo(p) < 48 * 48)) if (ServerPlayNetworking.canSend(o, Act.ID)) ServerPlayNetworking.send(o, m);
            return;
        }
        Play y = of(p.getUuid());
        if (!what.equals("kick") || y == null || y.ball == null || y.still || y.holds != null || y.age < y.lands || p.getPos().squaredDistanceTo(y.ball) > 2.7 * 2.7) return;
        kicked(y, p);
    }

    private static final String ON_EARS = "ex_headphones", ON_NECK = "ex_neck_headphones";

    /** The headphones are the story's, not clothes: on their ears, round their neck, or (null) put away. What they wear is as it was under them. */
    private static void have(ServerPlayerEntity p, String id) {
        Characters.Sheet s = Characters.of(p);
        Garment g = id == null ? null : Rail.of(id);
        if (s == null || g == null && s.persona.having.isEmpty()) return;
        s.persona.having.clear();
        if (g != null) s.persona.having.put(g.slot(), id + ":0");
        Characters.changed(p);
    }

    /** Put away once the walk's done with, or begun again; and out of the wardrobe of whoever was given them as clothes, as it was at first. */
    private static void things(ServerPlayerEntity p) {
        Characters.Sheet s = Characters.of(p);
        if (s == null) return;
        int at = s.story(Story.OPENING);
        if (s.story("had.phones") == 0) {
            s.story.put("had.phones", 1);
            boolean had = false;
            for (String id : List.of(ON_EARS + ":0", ON_NECK + ":0")) had |= s.owned.remove(id) | s.persona.wearing.values().removeIf(id::equals);
            if (had && at >= Story.WORN && at < Story.MET) s.persona.having.put(Slot.HEAD, ON_EARS + ":0");
            if (had) Characters.changed(p);
            else Characters.kept(p);
        }
        if (!s.persona.having.isEmpty() && !PUTTING.containsKey(p.getUuid()) && (at < Story.WORN || at >= Story.MET && of(p.getUuid()) == null)) have(p, null);
    }

    // ---- as it goes ----

    private static void tick(MinecraftServer s) {
        for (var it = PUTTING.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            ServerPlayerEntity p = s.getPlayerManager().getPlayer(e.getKey());
            if (p == null) {
                it.remove();
                continue;
            }
            int left = e.getValue() - s.getTicks();
            if (left == 17) have(p, ON_EARS);
            if (left > 0) continue;
            it.remove();
            if (Story.at(p, Story.OPENING) == Story.HOME) Story.set(p, Story.OPENING, Story.WORN);
        }
        for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
            int at = Story.seen(p, Story.OPENING);
            At now = new At(at, Story.lead(p) == p);
            if (!now.equals(TOLD.get(p.getUuid())) && ServerPlayNetworking.canSend(p, At.ID)) {
                TOLD.put(p.getUuid(), now);
                ServerPlayNetworking.send(p, now);
            }
            if (s.getTicks() % 10 == 3) things(p);
            if (s.getTicks() % 10 == 3 && at >= Story.WORN) out(p);
        }
        for (Play y : new ArrayList<>(ON)) {
            y.age++;
            for (Later l : new ArrayList<>(y.later)) if (l.at <= y.age) {
                y.later.remove(l);
                l.what.run();
            }
            step(y);
        }
    }

    /** Somebody who's got that far, in town and near any of it: on a walk of their own, or on their party's host's. */
    private static void out(ServerPlayerEntity p) {
        if (of(p.getUuid()) != null || !Cast.ready() || p.isSpectator() || !p.getWorld().getRegistryKey().equals(Town.WORLD)) return;
        boolean met = Story.seen(p, Story.OPENING) >= Story.MET;
        UUID whose = Story.lead(p).getUuid();
        Vec3d at = p.getPos();
        if (met ? at.squaredDistanceTo(FIELD) > 44 * 44 : at.squaredDistanceTo(Waking.DOOR) > 130 * 130) return;
        for (Play y : ON) if (y.first.equals(whose)) {
            y.in.add(p.getUuid());
            if (y.ball != null && ServerPlayNetworking.canSend(p, Ball.ID)) ServerPlayNetworking.send(p, new Ball(y.ball, y.ball, 0, 0));
            KataCore.LOG.info("[outing] {} joins", p.getName().getString());
            return;
        }
        Play y = new Play(whose);
        y.w = p.getServerWorld();
        y.in.add(p.getUuid());
        if (met) y.done.addAll(List.of("neighbour", "girls", "hail", "lead", "nearly", "told", "met", "away"));
        ON.add(y);
        KataCore.LOG.info("[outing] {} is out{}", p.getName().getString(), met ? " (they've met)" : "");
    }

    static Cast.Actor actor(Play y, String name, int seed, boolean girl, int skin, float height, String kind, int look, Vec3d at, float yaw) {
        ServerPlayerEntity p = here(y).get(0);
        Cast.Actor a = Cast.actor(p, name, somebody(name, seed, girl, skin, height, kind), look, .94f, at, yaw);
        a.seen = u -> y.in.contains(u) || y.in.stream().anyMatch(v -> Party.same(u, v));
        return a;
    }

    /** Somebody off the rail: what they'd wear for that, and hair that suits. */
    private static Persona somebody(String name, int seed, boolean girl, int skin, float height, String kind) {
        Random r = new Random(seed * 7919L);
        String their = girl ? "girls" : "boys", other = girl ? "boys" : "girls";
        Persona p = new Persona();
        p.name = name;
        p.build = girl ? 0 : r.nextInt(2);
        p.height = height;
        p.skin = skin;
        p.face = r.nextInt(4);
        p.eyes = r.nextInt(3);
        p.brows = r.nextInt(3);
        p.hairColour = r.nextInt(5);
        List<Rail.Hair> hair = Rail.hairs().stream().filter(h -> h.tags().contains(their)).toList();
        if (!hair.isEmpty()) p.hair = hair.get(r.nextInt(hair.size())).id();
        for (Slot s : new Slot[] {Slot.SOCKS, Slot.BOTTOM, Slot.TOP, Slot.SHOES, Slot.OUTER}) {
            if (s == Slot.OUTER && r.nextInt(3) > 0) continue;
            List<Garment> all = Rail.all(s).stream().filter(g -> g.tags().contains(kind) && !g.tags().contains(other) && !g.tags().contains("night") && !g.tags().contains("formal")).toList();
            if (all.isEmpty()) all = Rail.all(s).stream().filter(g -> g.tags().contains("street") && !g.tags().contains(other)).toList();
            if (all.isEmpty()) {
                if (s == Slot.TOP || s == Slot.BOTTOM) return null;
                continue;
            }
            Garment g = all.get(r.nextInt(all.size()));
            p.wear(g.id(), r.nextInt(Math.max(1, g.colours().size())));
        }
        return p;
    }

    private static void step(Play y) {
        y.in.removeIf(u -> {
            ServerPlayerEntity p = y.w.getServer().getPlayerManager().getPlayer(u);
            if (p != null && p.getWorld() == y.w && Story.lead(p).getUuid().equals(y.first) && Story.seen(p, Story.OPENING) >= Story.WORN) return false;
            if (p != null && ServerPlayNetworking.canSend(p, Ball.ID)) ServerPlayNetworking.send(p, new Ball(Vec3d.ZERO, Vec3d.ZERO, -1, 0)); // (theirs goes with them)
            return true;
        });
        List<ServerPlayerEntity> all = here(y);
        boolean met = y.done.contains("met");
        if (all.isEmpty() || all.stream().allMatch(p -> p.getPos().squaredDistanceTo(FIELD) > (met ? 62 * 62 : 150 * 150) && p.getPos().squaredDistanceTo(Waking.DOOR) > (met ? 1 : 150 * 150))) {
            for (ServerPlayerEntity p : all) if (ServerPlayNetworking.canSend(p, Ball.ID)) ServerPlayNetworking.send(p, new Ball(Vec3d.ZERO, Vec3d.ZERO, -1, 0));
            y.all().forEach(Cast.Actor::gone);
            ON.remove(y);
            KataCore.LOG.info("[outing] over");
            return;
        }
        street(y, all);
        park(y, all);
        Welcome.tick(y);
    }

    /** Out of the gate and over the road: an old lady with her watering, and two girls going the other way. */
    private static void street(Play y, List<ServerPlayerEntity> all) {
        if (y.done.contains("neighbour") && y.done.contains("girls") && y.neighbour == null && y.tall == null) return;
        if (y.neighbour == null && !y.done.contains("neighbour") && Cast.loaded(y.w, Cast.at(233.5, 5, 227.5))) {
            y.neighbour = actor(y, "Mrs. Kanda", 11, true, 1, .12f, "home", Looks.of(1, Looks.BOB, 8, 0, Looks.CARDIGAN, Looks.CREAM), Cast.at(234.5, 5, 228.5), 110);
            y.neighbour.busy = net.pglol.kata.Dummy.WORK;
            Meeting.talks(y.neighbour, "kanda");
        }
        if (y.neighbour != null) {
            ServerPlayerEntity p = chief(y, y.neighbour.body.getPos(), 6.5);
            if (p != null && p.getPos().z < Waking.DOOR.z - 2 && y.once("neighbour")) {
                y.neighbour.busy = 0;
                y.neighbour.watch(p);
                y.in(14, () -> {
                    act(y, y.neighbour.body, "bow", p);
                    say(y, y.neighbour, "Oh! The new family. Finally. I've been watering this one bush for an hour.");
                    ask(y, y.neighbour, p, "kanda", "welcome", 20 * 8, null,
                        new Opt("Hey. Nice garden.", Meeting.Way.WARM, 2, "Manners! On this street! Come by, I've got persimmons."),
                        new Opt("Hey.", Meeting.Way.COOL, 1, "One word. My eldest was the same. He's a lawyer now."),
                        new Opt("You spying on us?", Meeting.Way.BOLD, 1, "Of course, dear. Somebody has to."));
                    frame(y, y.neighbour, 10);
                });
                for (ServerPlayerEntity q : all) if (q.squaredDistanceTo(y.neighbour.body) < 100) y.in(34, () -> act(y, q, "nod", y.neighbour.body));
                y.in(20 * 15, () -> {
                    y.neighbour.watch(null);
                    y.neighbour.busy = net.pglol.kata.Dummy.WORK;
                });
            }
        }
        if (!y.done.contains("girls") && nearest(y, Cast.at(233, 5, 222), 9) != null && y.once("girls")) {
            y.tall = actor(y, "Girl", 23, true, 2, .3f, "school", Looks.of(0, Looks.LONG, 1, 0, Looks.SAILOR, Looks.BLUE), Cast.at(224.5, 5, 207.5), -90);
            y.small = actor(y, "Girl", 29, true, 4, .1f, "school", Looks.of(3, Looks.BOB, 0, 0, Looks.SAILOR, Looks.RED), Cast.at(223.6, 5, 206.5), -90);
            y.tall.go(Cast.at(248.5, 5, 207.5), -90, 0);
            y.small.go(Cast.at(247.5, 5, 206.5), -90, 2);
        }
        if (y.tall != null) {
            ServerPlayerEntity p = nearest(y, y.tall.body.getPos(), 8);
            if (p != null && y.once("whisper")) {
                act(y, y.small.body, "whisper", y.tall.body);
                act(y, y.tall.body, "glance", p);
                y.in(16, () -> say(y, y.small, "(That's them. Moving van kid.)"));
                y.in(44, () -> act(y, y.small.body, "glance", p));
                y.in(66, () -> {
                    act(y, y.tall.body, "wave", p);
                    say(y, y.tall, "Hey! Headphones are fire, by the way!");
                });
            }
            if (y.tall.there() && y.small.there() && nearest(y, y.tall.body.getPos(), 20) == null) {
                y.tall.gone();
                y.small.gone();
                y.tall = y.small = null;
            }
        }
        if (y.neighbour != null && y.done.contains("neighbour") && nearest(y, y.neighbour.body.getPos(), 48) == null) {
            y.neighbour.gone();
            y.neighbour = null;
        }
    }

    /** The view gives a little, to have the two of you in it (client: it eases out and up, and nothing's taken out of your hands). */
    static void frame(Play y, Cast.Actor who, double within) {
        for (ServerPlayerEntity p : here(y)) if (p.squaredDistanceTo(who.body) < within * within && ServerPlayNetworking.canSend(p, Act.ID)) ServerPlayNetworking.send(p, new Act(p.getId(), "frame", who.id()));
    }

    private static final Vec3d RIKU = Cast.at(246.5, 5, 160.8), NAO = Cast.at(250.4, 5, 157), TAIGA = Cast.at(245.5, 5, 153.6), SOTA = Cast.at(241, 5, 156.6), WAITS = Cast.at(243.6, 5, 176.5), HAILS = Cast.at(236.6, 5, 179.5);

    private static void park(Play y, List<ServerPlayerEntity> all) {
        boolean met = y.done.contains("met");
        if (y.riku == null) {
            if (nearest(y, FIELD, met ? 44 : 34) == null && (met || nearest(y, LANE, 16) == null) || !Cast.loaded(y.w, FIELD) || !Cast.loaded(y.w, HAILS)) return;
            y.riku = actor(y, "Riku", 41, false, 2, .2f, "sport", Looks.of(1, Looks.SPIKY, 2, 0, Looks.TEE, Looks.RED), met ? RIKU : HAILS, 0);
            y.nao = actor(y, "Nao", 47, true, 5, .22f, "sport", Looks.of(4, Looks.LONG, 0, 0, Looks.HOODIE, Looks.TEAL), NAO, 60);
            y.taiga = actor(y, "Taiga", 53, false, 1, .5f, "street", Looks.of(0, Looks.SHAVED, 1, 0, Looks.TEE, Looks.BLUE), TAIGA, 0);
            y.sota = actor(y, "Sota", 59, false, 3, 0, "street", Looks.of(2, Looks.SHORT, 1, 0, Looks.TEE, Looks.GOLD), SOTA, -90);
            y.kaito = actor(y, "Kaito", 61, false, 0, .55f, "street", Looks.of(0, Looks.UNDERCUT, 0, 0, Looks.BOMBER, Looks.INK), Cast.at(252.6, 5, 161), 70);
            y.mei = actor(y, "Mei", 67, true, 1, .25f, "street", Looks.of(0, Looks.FRINGE, 5, 0, Looks.BLAZER, Looks.PINK), Cast.at(252.6, 5, 159.4), 80);
            Meeting.talks(y.riku, "riku");
            Meeting.talks(y.nao, "nao");
            Meeting.talks(y.taiga, "taiga");
            Meeting.talks(y.sota, "sota");
            Meeting.talks(y.kaito, "kaito");
            Meeting.talks(y.mei, "mei");
            y.holds = y.taiga;
            y.ball = foot(y.taiga);
            send(y, new Ball(y.ball, y.ball, 0, 0));
            act(y, y.kaito.body, "arms", null);
            KataCore.LOG.info("[outing] the park's set");
            return;
        }
        if (!met) lead(y, all);
        ball(y, all);
    }

    /** Riku, at the top of the lane: he sees you, and runs on ahead, waiting for you where you'd turn. */
    private static void lead(Play y, List<ServerPlayerEntity> all) {
        if (!y.done.contains("hail")) {
            ServerPlayerEntity p = chief(y, HAILS, 17);
            if (p != null && y.once("hail")) {
                y.riku.watch(p);
                act(y, y.riku.body, "wave", p);
                say(y, y.riku, "Yo! New kid! You any good with a ball?");
                frame(y, y.riku, 20);
                Runnable off = () -> {
                    if (y.done.contains("lead") || !y.once("ahead")) return;
                    act(y, y.riku.body, "beckon", p);
                    y.in(16, () -> {
                        if (!y.done.contains("lead")) y.riku.dash(WAITS, -20, 0);
                    });
                };
                y.in(24, () -> ask(y, y.riku, p, "riku", "ball", 20 * 9, off,
                    new Opt("I'm decent.", Meeting.Way.WARM, 2, "Decent's plenty. We're desperate. C'mon!"),
                    new Opt("Nah.", Meeting.Way.COOL, 1, "Perfect, neither's Taiga. C'mon!"),
                    new Opt("Better than you.", Meeting.Way.BOLD, 1, "Oh, it's like THAT? Bet. Prove it!"),
                    new Opt("(Shrug.)", Meeting.Way.COOL, 0, "That's a yes. I speak shrug. C'mon!")));
            }
        }
        if (!y.done.contains("nearly") && chief(y, HAILS, 7) != null && y.once("nearly")) on(chief(y), Story.WORN, Story.PARK);
        if (!y.done.contains("lead")) {
            // (however they come in)
            ServerPlayerEntity p = chief(y, WAITS, y.done.contains("hail") ? 7.5 : 4);
            if (p == null) p = chief(y, FIELD, 12);
            if (p != null && y.once("lead")) {
                y.done.add("hail");
                ServerPlayerEntity q = p;
                say(y, y.riku, "In here! We're one short!");
                act(y, y.riku.body, "beckon", q);
                y.in(16, () -> y.riku.dash(RIKU, 20, 0));
                on(q, Story.WORN, Story.PARK);
            }
        }
    }

    /** Whose walk it is has got that far (from anywhere between). */
    static void on(ServerPlayerEntity p, int from, int to) {
        int at = p == null ? 0 : Story.at(p, Story.OPENING);
        if (at >= from && at < to) Story.set(p, Story.OPENING, to);
    }

    // ---- the ball ----

    /** It's let be where it lies, and nobody's offered it, while there's something else going on (until it's next kicked). */
    static void rest(Play y) {
        if (y.ball != null) send(y, new Ball(y.ball, y.ball, 0, -1));
    }

    private static void send(Play y, Ball b) {
        for (ServerPlayerEntity p : here(y)) if (ServerPlayNetworking.canSend(p, Ball.ID)) ServerPlayNetworking.send(p, b);
    }

    static Vec3d foot(Cast.Actor a) {
        return a.body.getPos().add(Vec3d.fromPolar(0, a.body.getYaw()).multiply(0.55)).withAxis(net.minecraft.util.math.Direction.Axis.Y, FIELD.y);
    }

    /** On the sand, and clear of what's round it. */
    static Vec3d on(Vec3d v) {
        return new Vec3d(MathHelper.clamp(v.x, SAND.x, SAND_END.x), FIELD.y, MathHelper.clamp(v.z, SAND.z, SAND_END.z));
    }

    static void go(Play y, Vec3d to, double speed, float high) {
        int t = Math.max(8, (int) (to.distanceTo(y.ball) / speed));
        send(y, new Ball(y.ball, to, t, y.still ? -1 : high)); // (-1: let be)
        y.ball = to;
        y.lands = y.age + t;
    }

    /** From a kid to somebody: a player (to just in front of them), or another of them. */
    private static void pass(Play y, Cast.Actor by, Cast.Actor to, ServerPlayerEntity p) {
        y.holds = null;
        y.last = by;
        Vec3d at = to != null ? to.body.getPos() : p.getPos();
        by.face(yaw(by.body.getPos(), at));
        if (to != null) for (Cast.Actor a : y.playing()) a.watch(a == to ? by.body : to.body); // (eyes on it)
        act(y, by.body, "kick", to != null ? to.body : p);
        y.in(5, () -> {
            if (to != null) {
                Vec3d d = y.ball.subtract(to.body.getPos()).multiply(1, 0, 1);
                go(y, on(to.body.getPos().add(d.lengthSquared() < .01 ? Vec3d.ZERO : d.normalize().multiply(.6))), .42, DICE.nextInt(4) == 0 ? .9f : 0);
                y.in(Math.max(1, y.lands - y.age), () -> y.holds = to);
                y.yours = null;
            } else {
                // (to where they'll be, and a step short of them)
                Vec3d lead = p.getPos().add(p.getVelocity().multiply(10, 0, 10)), d = y.ball.subtract(lead).multiply(1, 0, 1);
                go(y, on(lead.add(d.lengthSquared() < .01 ? Vec3d.ZERO : d.normalize().multiply(1.1))), .36, 0);
                y.yours = p.getUuid();
                for (Cast.Actor a : y.playing()) a.watch(p);
            }
        });
    }

    private static boolean onField(ServerPlayerEntity p) {
        return on(p.getPos()).subtract(p.getPos()).horizontalLengthSquared() < 1.6 * 1.6 && Math.abs(p.getY() - FIELD.y) < 3;
    }

    private static void ball(Play y, List<ServerPlayerEntity> all) {
        if (y.ball == null || y.still) return;
        boolean met = y.done.contains("met");
        List<ServerPlayerEntity> on = all.stream().filter(Outing::onField).toList();
        // The first of you in off the lane: it runs away from them, to your feet.
        if (!on.isEmpty() && y.holds != null && y.age - y.lands > 8 && y.once("loose")) {
            ServerPlayerEntity p = on.get(0);
            Cast.Actor by = y.holds;
            pass(y, by, null, p);
            y.in(10, () -> say(y, by, met ? "Look who's back! Yours!" : "Uh. Heads up!"));
            y.in(26, () -> {
                for (ServerPlayerEntity q : here(y)) if (onField(q) || q.squaredDistanceTo(p) < 15 * 15) down(y, q);
                y.kaito.watch(p);
                y.mei.watch(p);
                frame(y, y.nao, 30);
            });
            return;
        }
        if (y.holds != null) {
            if (y.holds == y.kaito || y.age < y.lands + 16 + Math.floorMod(y.passes * 13, 17) || !y.holds.there()) return;
            y.passes++;
            // Round to one of you every second or third time, whoever's gone longest without first; or on to one of the others.
            if (!on.isEmpty() && y.done.contains("loose") && y.passes % 2 == 0) {
                ServerPlayerEntity p = on.get(Math.floorMod(y.passes / 2, on.size()));
                pass(y, y.holds, null, p);
                return;
            }
            List<Cast.Actor> to = y.playing().stream().filter(a -> a != y.holds && a != y.last && a.there()).toList();
            if (!to.isEmpty()) pass(y, y.holds, to.get(DICE.nextInt(to.size())), null);
            return;
        }
        // Lying there for one of you, and nobody's come for it.
        if (y.yours != null && y.age == y.lands + 20 * 7 && !on.isEmpty()) {
            say(y, y.riku, y.kicks == 0 ? "Any day now!" : "Yo, over here!");
            act(y, y.riku.body, "beckon", on.get(0));
        }
        if (y.yours != null && y.age > y.lands + 20 * 22 || y.yours != null && on.isEmpty() && y.age > y.lands + 20 * 5) {
            // (one of them fetches it)
            Cast.Actor a = y.playing().stream().min(java.util.Comparator.comparingDouble(q -> q.body.getPos().squaredDistanceTo(y.ball))).orElse(null);
            if (a == null) return;
            y.yours = null;
            Vec3d home = home(y, a);
            a.dash(y.ball, a.body.getYaw(), 0);
            int[] tries = {0};
            Runnable[] r = new Runnable[1];
            r[0] = () -> {
                if (y.yours != null || y.holds != null) return;
                if (!a.there() && tries[0]++ < 20) {
                    y.in(10, r[0]);
                    return;
                }
                go(y, home, .2, 0);
                a.go(home, yaw(home, FIELD), 2);
                y.in(Math.max(1, y.lands - y.age), () -> y.holds = a);
            };
            y.in(10, r[0]);
        }
    }

    static Vec3d home(Play y, Cast.Actor a) {
        return a == y.riku ? RIKU : a == y.nao ? NAO : a == y.taiga ? TAIGA : SOTA;
    }

    /** One of you puts a foot through it: to whoever you're looking at, or near enough. */
    private static void kicked(Play y, ServerPlayerEntity p) {
        Vec3d look = Vec3d.fromPolar(0, p.getYaw()), me = p.getPos();
        Cast.Actor to = null;
        double best = -2;
        List<Cast.Actor> may = new ArrayList<>(y.playing());
        boolean grumps = y.kicks > 0 && y.kaito != null && !y.done.contains("away");
        if (grumps) may.add(y.kaito);
        for (Cast.Actor a : may) {
            double c = a.body.getPos().subtract(me).multiply(1, 0, 1).normalize().dotProduct(look) - (a == y.kaito ? .06 : 0);
            if (c > best) {
                best = c;
                to = a;
            }
        }
        // (a friend who's playing too, if that's who you're looking at)
        ServerPlayerEntity friend = null;
        for (ServerPlayerEntity q : here(y)) if (q != p && onField(q)) {
            double c = q.getPos().subtract(me).multiply(1, 0, 1).normalize().dotProduct(look);
            if (c > Math.max(best, .8)) {
                best = c;
                friend = q;
            }
        }
        y.yours = null;
        y.kicks++;
        y.lands = y.age + 200; // (not kicked twice)
        act(y, p, "kick", null);
        ServerPlayerEntity f = friend;
        Cast.Actor a = to;
        y.in(4, () -> {
            if (f != null) {
                Vec3d d = y.ball.subtract(f.getPos()).multiply(1, 0, 1).normalize();
                go(y, on(f.getPos().add(d.multiply(1.1))), .45, .5f);
                y.yours = f.getUuid();
                return;
            }
            Vec3d d = y.ball.subtract(a.body.getPos()).multiply(1, 0, 1).normalize();
            Vec3d at = a.body.getPos().add(d.multiply(.6));
            go(y, on(at), .48, y.kicks % 3 == 0 ? 1.1f : .35f);
            int n = y.kicks;
            y.in(Math.max(1, y.lands - y.age), () -> {
                y.holds = a;
                a.face(yaw(a.body.getPos(), p.getPos()));
                if (a == y.kaito) sour(y, p);
                else if (n > 1 && DICE.nextInt(3) == 0) act(y, a.body, "thumb", p);
            });
        });
        ServerPlayerEntity of = chief(y, FIELD, 16);
        if (of != null && !y.done.contains("met") && y.once("talk")) talk(y, of);
        else if (of != null && y.kicks >= 3) bye(y, of);
    }

    /** It went to the one who isn't playing. He lets it lie a moment, and sends it back harder than it came. */
    private static void sour(Play y, ServerPlayerEntity p) {
        y.in(14, () -> say(y, y.kaito, "Tch. Do I look like I'm playing?"));
        y.in(40, () -> {
            act(y, y.kaito.body, "kick", p);
            y.in(5, () -> {
                y.holds = null;
                Vec3d d = y.ball.subtract(p.getPos()).multiply(1, 0, 1).normalize();
                go(y, on(p.getPos().add(d.multiply(.9))), .8, .3f);
                y.yours = p.getUuid();
                act(y, y.kaito.body, "arms", null);
            });
        });
    }

    /** What they make of you, while the ball goes on round. */
    private static void talk(Play y, ServerPlayerEntity p) {
        y.in(30, () -> {
            act(y, y.nao.body, "wave", p);
            say(y, y.nao, "Okay, wait. They can actually play. Who taught you?");
            frame(y, y.nao, 30);
            y.in(24, () -> ask(y, y.nao, p, "nao", "ball", 20 * 9, () -> small(y, p),
                new Opt("Nobody. I'm just built different.", Meeting.Way.BOLD, 1, "Ha! Okay, ego. I'm Nao."),
                new Opt("My old crew. I miss 'em.", Meeting.Way.WARM, 2, "...Yeah. Well. Miss them here, with us. I'm Nao."),
                new Opt("Lucky kick.", Meeting.Way.COOL, 1, "Be lucky again, then. I'm Nao."),
                new Opt("(Just nod.)", Meeting.Way.COOL, 0, "Quiet one. Good. Sota talks for three. I'm Nao.")));
        });
    }

    private static void small(Play y, ServerPlayerEntity p) {
        act(y, y.sota.body, "jump", p);
        say(y, y.sota, "I'm Sota! That's Taiga! Pass it! Me! ME!");
        Meeting.meet(p, "sota", y.sota.body, here(y));
        y.in(100, () -> {
            act(y, y.kaito.body, "arms", null);
            frame(y, y.kaito, 30);
            say(y, y.kaito, "Great. Another stray.");
            y.in(24, () -> ask(y, y.kaito, p, "kaito", "here", 20 * 10, () -> after(y, p),
                new Opt("Number two. Moved in today.", Meeting.Way.COOL, 1, "...The van. Right. It blocked my bike."),
                new Opt("We good?", Meeting.Way.WARM, 0, "We're not anything."),
                new Opt("(Say nothing.)", Meeting.Way.COOL, 2, "...Huh. This one knows when to shut up."),
                new Opt("Who's this guy?", Meeting.Way.BOLD, 1, "The guy who was here first.")));
        });
    }

    private static void after(Play y, ServerPlayerEntity p) {
        act(y, y.mei.body, "shrug", y.kaito.body);
        say(y, y.mei, Meeting.with(p, "kaito") >= 1 ? "Careful, Kaito. You almost smiled." : "He's like this with everyone. It's not special.");
        Meeting.meet(p, "mei", y.mei.body, here(y));
        y.in(90, () -> {
            act(y, y.nao.body, "shrug", p);
            say(y, y.nao, "Ignore them. Took a whole year before they said hi to me.");
        });
        y.in(170, () -> {
            y.done.add("told");
            if (y.kicks >= 3) bye(y, p);
        });
    }

    /** They've seen enough: the two of them go off down the far end, and the rest would have you back. */
    private static void bye(Play y, ServerPlayerEntity p) {
        if (!y.done.contains("told") || y.done.contains("met") || !y.once("away")) return;
        y.in(20, () -> {
            say(y, y.kaito, "Mei. Let's go. It got loud.");
            act(y, y.kaito.body, "", null);
            y.kaito.watch(null);
            y.mei.watch(null);
            y.kaito.go(Cast.at(252.5, 5, 154.9), 60, 14);
            y.mei.go(Cast.at(249.7, 5, 153), 20, 26);
        });
        y.in(40, () -> act(y, y.mei.body, "glance", p));
        y.in(20 * 9, () -> act(y, y.kaito.body, "arms", null));
        y.in(110, () -> {
            act(y, y.riku.body, "thumb", p);
            say(y, y.riku, "You're solid. We're here every day, pretty much.");
            frame(y, y.riku, 30);
        });
        y.in(200, () -> {
            act(y, y.nao.body, "wave", p);
            say(y, y.nao, "You're not leaving, right? One more round.");
            y.done.add("met");
            on(chief(y), Story.WORN, Story.MET);
        });
    }

    /** Headphones down round the neck, to hear what's being said. */
    private static void down(Play y, ServerPlayerEntity p) {
        Characters.Sheet s = Characters.of(p);
        if (s == null || !(ON_EARS + ":0").equals(s.persona.having.get(Slot.HEAD))) return;
        act(y, p, "doff", null);
        y.in(8, () -> have(p, null)); // (in their hands)
        y.in(27, () -> have(p, ON_NECK));
    }
}
