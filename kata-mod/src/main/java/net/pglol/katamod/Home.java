package net.pglol.katamod;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Dummy;
import net.pglol.kata.KataCore;
import net.pglol.kata.Looks;
import net.pglol.katamod.story.Parents;
import net.pglol.katamod.story.Story;
import net.pglol.katamod.story.Waking;
import net.pglol.katamod.wear.Persona;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Who's in at 2 Playground Lane, once you've moved in: Mum, Dad and the dog. Everybody's own, till they're in a party: then it's the host's
 * house, and the host's parents and the host's dog that all of them see. The dog goes about after the host, in the house and out to the
 * front; when they go off it suits itself, and it knows them when they come back.
 */
public final class Home {
    private Home() {}

    /** What the dog's doing when it isn't on its way somewhere: stood, sat, or making a fuss of somebody. */
    public static final int STAND = 0, SIT = 1, GREET = 2;

    /** Server -> you: where the dog is, which way it's facing, what it's at, and whom it has its eyes on (-1: nobody). */
    public record Dog(Vec3d at, float yaw, int doing, int eyes) implements CustomPayload {
        public static final Id<Dog> ID = new Id<>(Identifier.of(KataMod.ID, "home_dog"));
        public static final PacketCodec<RegistryByteBuf, Dog> CODEC = PacketCodec.of((v, b) -> {
            b.writeVec3d(v.at);
            b.writeFloat(v.yaw);
            b.writeVarInt(v.doing);
            b.writeInt(v.eyes);
        }, b -> new Dog(b.readVec3d(), b.readFloat(), b.readVarInt(), b.readInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    private static final Vec3d MUM = Cast.at(236.4, 5, 242.5), DAD = Cast.at(226.5, 5, 246.4);
    /** The dog's places: its corner and a few more about the living room; out on the front; just in from the door; and by the gate. */
    private static final Vec3d[] ROOM = {Cast.at(225.5, 5, 241.5), Cast.at(228.5, 5, 239.5), Cast.at(231.5, 5, 244.5), Cast.at(233.5, 5, 241.5)},
        FRONT = {Cast.at(226.5, 5, 232.5), Cast.at(232.5, 5, 233.5), Cast.at(229.5, 5, 233.5)};
    private static final Vec3d HALL = Cast.at(229.5, 5, 238.5), GATE = Cast.at(229.5, 5, 231.5);
    private static final double WALK = 0.1, RUN = 0.25;
    private static final Random DICE = new Random();

    /** FOLLOW the host; or, they being out: CHILL out on the front for a bit; WAIT at the gate for them; or IN the house about its own business. */
    private enum Mood { FOLLOW, CHILL, WAIT, IN }

    private static final class House {
        final UUID host;
        ServerWorld w;
        Cast.Actor mum, dad;
        int age, empty;
        boolean bye, late;
        // the dog
        Vec3d dog = ROOM[0];
        float yaw = -130;
        Mood mood = Mood.IN;
        Vec3d goal, asked;
        Footpath look;
        List<Vec3d> way;
        int i, askedAt, until, greet, still, seenAt;
        boolean run, moved;
        final Map<BlockPos, Integer> doors = new HashMap<>();

        House(UUID host) {
            this.host = host;
        }
    }

    private static final Map<UUID, House> ON = new HashMap<>();

    static void register() {
        PayloadTypeRegistry.playS2C().register(Dog.ID, Dog.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(Home::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            for (House h : ON.values()) gone(h);
            ON.clear();
            LATER.clear();
        });
    }

    private static boolean lives(ServerPlayerEntity p) {
        return p != null && Characters.of(p) != null && Story.at(p, Story.OPENING) >= Story.HOME;
    }

    /** Whose home it is to this player: their party's host's, if the host's moved in and is about; else their own. Null: nobody's. */
    private static UUID whose(MinecraftServer s, UUID who) {
        UUID host = Party.host(who);
        if (lives(s.getPlayerManager().getPlayer(host))) return host;
        return lives(s.getPlayerManager().getPlayer(who)) ? who : null;
    }

    private static List<ServerPlayerEntity> about(MinecraftServer s, House h, double far) {
        List<ServerPlayerEntity> l = new ArrayList<>();
        for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList())
            if (p.getWorld() == h.w && !Waking.in(p) && p.getPos().squaredDistanceTo(Waking.DOOR) < far * far && h.host.equals(whose(s, p.getUuid()))) l.add(p);
        return l;
    }

    /** The box is in, and these two are where they'd got to: it goes on from there. */
    public static void from(ServerPlayerEntity p, Cast.Actor mum, Cast.Actor dad) {
        UUID host = whose(p.server, p.getUuid());
        if (!p.getUuid().equals(host) || ON.containsKey(host)) {
            mum.gone();
            dad.gone();
            return;
        }
        House h = new House(host);
        h.w = p.getServerWorld();
        h.mum = mum;
        h.dad = dad;
        settle(h);
        mum.watch(p);
        dad.watch(p);
        h.mood = Mood.FOLLOW;
        ON.put(host, h);
    }

    private static void settle(House h) {
        net.pglol.katamod.story.Meeting.talks(h.mum, "mum");
        net.pglol.katamod.story.Meeting.talks(h.dad, "dad");
        MinecraftServer s = h.w.getServer();
        h.mum.seen = h.dad.seen = u -> h.host.equals(whose(s, u));
    }

    private static void gone(House h) {
        if (h.mum != null) h.mum.gone();
        if (h.dad != null) h.dad.gone();
        for (BlockPos b : h.doors.keySet()) Cast.door(h.w, b.toCenterPos(), false);
    }

    private static void tick(MinecraftServer s) {
        for (Later l : new ArrayList<>(LATER)) if (l.at <= s.getTicks()) {
            LATER.remove(l);
            l.what.run();
        }
        if (s.getTicks() % 20 == 7 && Cast.ready()) for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
            if (Waking.in(p) || !p.getWorld().getRegistryKey().equals(Town.WORLD) || p.getPos().squaredDistanceTo(Waking.DOOR) > 40 * 40 || !Cast.loaded(p.getServerWorld(), MUM)) continue;
            UUID host = whose(s, p.getUuid());
            if (host == null || ON.containsKey(host) || Waking.in(s.getPlayerManager().getPlayer(host)) || Waking.busy(host)) continue;
            open(s, p, host);
        }
        for (House h : new ArrayList<>(ON.values())) {
            h.age++;
            boolean any = !about(s, h, 56).isEmpty() && lives(s.getPlayerManager().getPlayer(h.host));
            h.empty = any ? 0 : h.empty + 1;
            if (h.empty > 40) {
                gone(h);
                ON.remove(h.host);
                continue;
            }
            if (!any) continue;
            parents(s, h);
            dog(s, h);
        }
    }

    private static void open(MinecraftServer s, ServerPlayerEntity near, UUID host) {
        ServerPlayerEntity of = s.getPlayerManager().getPlayer(host);
        House h = new House(host);
        h.w = near.getServerWorld();
        Persona you = Characters.of(of).persona;
        int skin = Math.min(4, you.skin);
        h.mum = Cast.actor(near, "Mum", Parents.mum(you), Looks.of(skin, Looks.BOB, 2, 0, Looks.CARDIGAN, Looks.CREAM), .99f, MUM, -90);
        h.dad = Cast.actor(near, "Dad", Parents.dad(you), Looks.of(skin, Looks.SHORT, 1, 0, Looks.TEE, Looks.SLATE), 1.1f, DAD, 0);
        settle(h);
        h.age = 20 * 12;
        // It's been on its own a while: out at the front, waiting at the gate, or indoors.
        boolean inside = home(of, h);
        int n = DICE.nextInt(3);
        h.mood = inside ? Mood.FOLLOW : n == 0 ? Mood.CHILL : n == 1 ? Mood.WAIT : Mood.IN;
        h.dog = h.mood == Mood.CHILL ? FRONT[DICE.nextInt(FRONT.length)] : h.mood == Mood.WAIT ? GATE : ROOM[DICE.nextInt(ROOM.length)];
        h.until = h.age + 20 * (30 + DICE.nextInt(60));
        ON.put(host, h);
        KataCore.LOG.info("[home] {}'s: Mum and Dad are in, the dog's {}", of.getName().getString(), h.mood);
    }

    /** In the house or out on the front of it, as far as the gate. */
    private static boolean home(ServerPlayerEntity p, House h) {
        if (p == null || p.getWorld() != h.w || p.isSpectator()) return false;
        Vec3d a = Cast.at(221, 4, 230), b = Cast.at(241, 16, 250);
        return p.getX() > a.x && p.getX() < b.x && p.getZ() > a.z && p.getZ() < b.z && p.getY() > a.y && p.getY() < b.y;
    }

    /** They get on with things; and look up when you go by, or go out. */
    private static void parents(MinecraftServer s, House h) {
        if (h.age == 20 * 12) {
            h.mum.go(MUM, -90, 0);
            h.dad.go(DAD, 0, 30);
        }
        if (h.age <= 20 * 12 || h.age % 10 != 0) return;
        List<ServerPlayerEntity> l = about(s, h, 24);
        for (Cast.Actor a : new Cast.Actor[] {h.mum, h.dad}) {
            ServerPlayerEntity by = null;
            if (a.there()) for (ServerPlayerEntity p : l) if (p.squaredDistanceTo(a.body) < 9) by = p;
            if (a.talking()) continue;
            a.watch(by);
            a.busy = by != null ? 0 : a == h.mum ? Dummy.WORK : Dummy.BROWSE;
        }
        ServerPlayerEntity host = s.getPlayerManager().getPlayer(h.host);
        if (!h.late && host != null && Story.at(host, Story.OPENING) == Story.BACK && home(host, h) && host.getZ() > HALL.z - 1) {
            h.late = true;
            late(s, h, host);
        }
        if (!h.bye) for (ServerPlayerEntity p : l) if (Story.seen(p, Story.OPENING) == Story.WORN && p.getPos().squaredDistanceTo(Waking.DOOR) < 9) {
            h.bye = true;
            for (ServerPlayerEntity q : l) Spoken.say(q, h.mum.body, "Dinner's at seven. Take a jacket. ...Nobody listens.");
            break;
        }
    }

    private static void all(MinecraftServer s, House h, Cast.Actor by, String what) {
        for (ServerPlayerEntity p : about(s, h, 30)) Spoken.say(p, by.body, what);
    }

    /** In at the end of the first day, with that face. */
    private static void late(MinecraftServer s, House h, ServerPlayerEntity p) {
        h.mum.watch(p);
        boolean clean = Story.at(p, "welcome.end") == 3; // (nobody's hit them today)
        all(s, h, h.mum, clean ? "There you are. You're late. And you're bringing the whole park in with you." : "There you are. You're late, and... what happened to your face?");
        after(s, 30, () -> net.pglol.katamod.story.Meeting.ask(p, "mum", h.mum.body, "late", 20 * 12, about(s, h, 30), o -> {
            if (o != null) after(s, 26, () -> all(s, h, h.mum, o.reply()));
            after(s, 100, () -> all(s, h, h.dad, "Someone left a jacket for you. And here. For snacks. Don't tell your mum."));
            after(s, 190, () -> all(s, h, h.mum, "I'm standing right here."));
            after(s, 220, () -> {
                if (s.getPlayerManager().getPlayer(h.host) instanceof ServerPlayerEntity q && Story.at(q, Story.OPENING) == Story.BACK) Story.finish(q, Story.OPENING);
            });
        }, new net.pglol.katamod.story.Meeting.Opt("Made some friends.", net.pglol.katamod.story.Meeting.Way.WARM, 1, clean ? "Already? ...Sit. Eat. Tell me their names." : "With your FACE? ...Sit. Eat. Tell me their names."),
            new net.pglol.katamod.story.Meeting.Opt(clean ? "It's just sand." : "I fell.", net.pglol.katamod.story.Meeting.Way.COOL, 0, clean ? "It was just sand at the beach, too. Shoes. Off." : "Mm. And did the ground say sorry?"),
            new net.pglol.katamod.story.Meeting.Opt(clean ? "Dad does it too." : "You should see the other guy.", net.pglol.katamod.story.Meeting.Way.BOLD, 1, clean ? "And look at him. Wash your hands." : "I'd rather not. Wash your hands.")));
    }

    private record Later(int at, Runnable what) { }

    private static final List<Later> LATER = new ArrayList<>();

    private static void after(MinecraftServer s, int ticks, Runnable what) {
        LATER.add(new Later(s.getTicks() + ticks, what));
    }

    // ---- the dog ----

    private static void dog(MinecraftServer s, House h) {
        ServerPlayerEntity host = s.getPlayerManager().getPlayer(h.host);
        boolean in = home(host, h) && !Waking.in(host);
        double far = host.getWorld() == h.w ? host.getPos().distanceTo(h.dog) : 999;
        int doing = STAND, eyes = -1;
        if (in && h.mood != Mood.FOLLOW) {
            // They're back.
            h.mood = Mood.FOLLOW;
            h.greet = h.age + 60;
            h.goal = null;
            say(h, "they're home: to them");
        } else if (!in && h.mood == Mood.FOLLOW) {
            int n = DICE.nextInt(100);
            h.mood = n < 45 ? Mood.CHILL : n < 75 ? Mood.WAIT : Mood.IN;
            h.until = h.age + 20 * (h.mood == Mood.CHILL ? 20 + DICE.nextInt(45) : 90 + DICE.nextInt(120));
            h.goal = h.mood == Mood.CHILL ? FRONT[DICE.nextInt(FRONT.length)] : h.mood == Mood.WAIT ? GATE : ROOM[DICE.nextInt(ROOM.length)];
            h.run = false;
            h.seenAt = h.age + 200; // (they've only just gone: nothing to run about)
            say(h, "they've gone out");
        }
        switch (h.mood) {
            case FOLLOW -> {
                // Up to a step behind them, and no nearer: it isn't to be fallen over.
                if (far > 2.6 && (h.goal == null || h.goal.squaredDistanceTo(host.getPos()) > 2.2) && host.isOnGround()) {
                    h.goal = host.getPos();
                    h.run = far > 5 || host.isSprinting() && far > 3.4;
                } else if (far < 1.7) h.goal = null;
                eyes = host.getId();
                doing = h.age < h.greet && far < 3 ? GREET : h.still > 30 ? SIT : STAND;
            }
            case CHILL, WAIT, IN -> {
                boolean seen = far < 15 && h.age > h.seenAt && host.getPos().z < GATE.z + 3;
                if (h.goal == null) doing = h.still > 20 ? SIT : STAND;
                if (h.mood == Mood.WAIT && far < 40) eyes = host.getId();
                if (seen) {
                    h.seenAt = Integer.MAX_VALUE;
                    eyes = host.getId();
                    if (h.mood != Mood.IN && DICE.nextInt(5) < 2) { // (in ahead of them, to have them come in to it)
                        h.mood = Mood.IN;
                        h.goal = HALL;
                        h.until = h.age + 20 * 60;
                        say(h, "sees them coming, goes in ahead");
                    } else if (h.mood == Mood.CHILL) {
                        h.mood = Mood.WAIT;
                        h.goal = GATE;
                        h.until = h.age + 20 * 60;
                        say(h, "sees them coming, goes to the gate");
                    }
                    h.run = true;
                } else if (far > 22 && h.seenAt == Integer.MAX_VALUE) h.seenAt = h.age;
                if (h.age > h.until) {
                    h.run = false;
                    if (h.mood != Mood.IN) say(h, "had enough, goes in");
                    h.mood = Mood.IN;
                    h.goal = ROOM[DICE.nextInt(ROOM.length)];
                    h.until = h.age + 20 * (30 + DICE.nextInt(60));
                }
            }
        }
        Vec3d was = h.dog;
        step(h);
        h.moved = h.dog.squaredDistanceTo(was) > 1e-5;
        h.still = h.moved ? 0 : h.still + 1;
        if (h.moved) h.yaw = (float) Math.toDegrees(Math.atan2(was.x - h.dog.x, h.dog.z - was.z));
        if (h.age % (h.moved ? 2 : 10) != 0) return;
        Dog m = new Dog(h.dog, h.yaw, h.moved ? STAND : doing, eyes);
        for (ServerPlayerEntity p : about(s, h, 64)) if (ServerPlayNetworking.canSend(p, Dog.ID)) ServerPlayNetworking.send(p, m);
    }

    private static void say(House h, String what) {
        KataCore.LOG.info("[home] the dog: {} ({})", what, h.mood);
    }

    /** On along the way to where it's going, pushing the doors that are to. */
    private static void step(House h) {
        for (var it = h.doors.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Vec3d at = e.getKey().toCenterPos();
            if (h.age < e.getValue() || h.dog.squaredDistanceTo(at) < 2.5 || !h.w.getPlayers(p -> p.getPos().squaredDistanceTo(at) < 4).isEmpty()) continue;
            Cast.door(h.w, at, false);
            it.remove();
        }
        if (h.goal == null) {
            h.way = null;
            h.look = null;
            h.asked = null;
            return;
        }
        if (h.look == null && (h.asked == null || h.asked.squaredDistanceTo(h.goal) > 1 && h.age - h.askedAt > 8)) {
            h.asked = h.goal;
            h.askedAt = h.age;
            h.look = new Footpath(h.w, h.dog, BlockPos.ofFloored(h.goal.x, h.goal.y + 0.3, h.goal.z));
        }
        if (h.look != null) {
            h.look.look(400);
            if (h.look.over) {
                if (h.look.way != null) {
                    h.way = new ArrayList<>(h.look.way);
                    h.i = 0;
                    // (not back to the middle of the block it's on)
                    if (h.way.size() > 1 && h.way.get(1).squaredDistanceTo(h.dog) < h.way.get(0).squaredDistanceTo(h.way.get(1)) + 0.3) h.i = 1;
                } else if (h.mood == Mood.FOLLOW) h.goal = null;
                else h.dog = h.goal;
                h.look = null;
            }
        }
        if (h.way == null) return;
        double left = h.run ? RUN : WALK;
        while (left > 0 && h.i < h.way.size()) {
            Vec3d n = h.way.get(h.i), d = n.subtract(h.dog);
            double flat = d.horizontalLength();
            push(h, n);
            if (flat <= left) {
                h.dog = n;
                h.i++;
                left -= Math.max(flat, 0.01);
            } else {
                double k = left / flat;
                h.dog = new Vec3d(h.dog.x + d.x * k, h.dog.y + d.y * Math.min(1, k * 1.6), h.dog.z + d.z * k);
                left = 0;
            }
        }
        if (h.i >= h.way.size()) {
            h.way = null;
            h.goal = h.mood == Mood.FOLLOW ? h.goal : null;
            if (h.mood == Mood.FOLLOW && h.asked != null && h.asked.squaredDistanceTo(h.goal) <= 1) h.goal = null;
            h.asked = null;
        }
    }

    private static void push(House h, Vec3d n) {
        BlockPos b = BlockPos.ofFloored(n.x, n.y + 0.2, n.z);
        BlockState q = h.w.getBlockState(b);
        if (!(q.getBlock() instanceof CityDoor) || q.get(CityDoor.LOCKED)) return;
        if (!q.get(CityDoor.OPEN)) {
            Cast.door(h.w, b.toCenterPos(), true);
            h.doors.put(b, h.age + 40);
        } else h.doors.computeIfPresent(b, (k, v) -> h.age + 40);
    }
}
