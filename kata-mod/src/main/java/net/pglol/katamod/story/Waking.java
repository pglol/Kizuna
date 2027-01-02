package net.pglol.katamod.story;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.KataCore;
import net.pglol.kata.Looks;
import net.pglol.katamod.Car;
import net.pglol.katamod.Cast;
import net.pglol.katamod.Characters;
import net.pglol.katamod.wear.Persona;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Waking up by the car outside the new house: Mum and Dad on the step, the dog, and the last box to bring in. What's seen of it is the
 * client's (see client WakingView), which says how far it's got; the people, the doors and the car are here. Each player has a
 * scene of their own: nobody else sees their parents. Left in the middle, it starts from waking again.
 */
public final class Waking {
    private Waking() {}

    /** The places (2 Playground Lane): where they wake, the box, where it goes, the step, and the dog's corner. */
    public static final Vec3d WAKE = Cast.at(219.6, 5, 232.5), BOX = Cast.at(219.35, 5, 234.35), DOWN = Cast.at(225.2, 5, 238.2), DOOR = Cast.at(229.5, 5, 235.5);
    private static final Vec3d MUM = Cast.at(229.0, 5, 233.55), DAD = Cast.at(230.6, 5, 233.3), MUM_IN = Cast.at(228.5, 5, 239.0), DAD_IN = Cast.at(227.0, 5, 238.3);
    private static final Vec3d CAR = Cast.at(217.1, 5, 234.35), PLATE = Cast.at(227.5, 6, 234.5);
    private static final String FAMILY_CAR = "kata_family_car";

    /** Server -> you. what: "black" (stay dark), "wake" (it begins; mum and dad by entity id), "home" (it's been done: the dog's at home), "none". */
    public record Scene(String what, int mum, int dad) implements CustomPayload {
        public static final Id<Scene> ID = new Id<>(Identifier.of("kata", "waking"));
        public static final PacketCodec<RegistryByteBuf, Scene> CODEC = PacketCodec.of((v, b) -> {
            b.writeString(v.what);
            b.writeVarInt(v.mum);
            b.writeVarInt(v.dad);
        }, b -> new Scene(b.readString(16), b.readVarInt(), b.readVarInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** You -> server: how far it's got. "awake", "in" (they go in), "free" (the keys are yours), "up" (the box), "down" (put down inside). */
    public record Beat(String what) implements CustomPayload {
        public static final Id<Beat> ID = new Id<>(Identifier.of("kata", "waking_beat"));
        public static final PacketCodec<RegistryByteBuf, Beat> CODEC = PacketCodec.of((v, b) -> b.writeString(v.what), b -> new Beat(b.readString(16)));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    private static final int DARK = 0, SEEN = 1, INSIDE = 2, FREE = 3, CARRIED = 4, DONE = 5;

    private static final class Play {
        int stage, age, since;
        boolean brought;
        Characters.Sheet as;
        Cast.Actor mum, dad;
        Car car;

        void to(ServerPlayerEntity p, int s, String what) {
            stage = s;
            since = age;
            KataCore.LOG.info("[waking] {}: {} ({} ticks in)", p.getName().getString(), what, age);
        }
    }

    private static final Map<UUID, Play> ON = new HashMap<>();
    /** Just come in: looked at once they're properly here. */
    private static final Map<UUID, Integer> COME = new HashMap<>();
    /** Waiting for the town to be built. */
    private static final java.util.Set<UUID> WAIT = new java.util.HashSet<>();

    static void register() {
        PayloadTypeRegistry.playS2C().register(Scene.ID, Scene.CODEC);
        PayloadTypeRegistry.playC2S().register(Beat.ID, Beat.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Beat.ID, (m, ctx) -> beat(ctx.player(), m.what()));
        ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> COME.put(h.player.getUuid(), 10));
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> {
            COME.remove(h.player.getUuid());
            if (ON.containsKey(h.player.getUuid())) end(h.player, "left");
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> {
            Play y = ON.get(now.getUuid());
            if (y != null && y.stage < DONE) COME.put(now.getUuid(), 5);
        });
        Characters.CHANGED.add(p -> {
            Play y = ON.get(p.getUuid());
            if (y != null && y.as == Characters.of(p)) return; // (the same one, dressed otherwise)
            if (y != null) end(p, "playing somebody else");
            COME.put(p.getUuid(), 5);
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, by, much) -> {
            Play y = e instanceof ServerPlayerEntity p ? ON.get(p.getUuid()) : null;
            return y == null || y.stage == DONE || by.isOf(net.minecraft.entity.damage.DamageTypes.GENERIC_KILL);
        });
        ServerTickEvents.END_SERVER_TICK.register(Waking::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            for (Play y : ON.values()) leave(y);
            ON.clear();
            COME.clear();
        });
    }

    /** As soon as there's a town to wake up in (it's laid again after an update: till then they're up and about). */
    static void when(ServerPlayerEntity p) {
        if (Cast.ready()) begin(p);
        else COME.put(p.getUuid(), 20);
    }

    /** From a black screen, wherever they are. */
    public static void begin(ServerPlayerEntity p) {
        if (!ServerPlayNetworking.canSend(p, Scene.ID)) return;
        if (ON.containsKey(p.getUuid())) end(p, "from the top");
        COME.remove(p.getUuid());
        Play y = new Play();
        y.as = Characters.of(p);
        ON.put(p.getUuid(), y);
        Story.set(p, Story.OPENING, Story.WAKING);
        send(p, "black", y);
        y.to(p, DARK, "dark");
    }

    private static void send(ServerPlayerEntity p, String what, Play y) {
        if (ServerPlayNetworking.canSend(p, Scene.ID)) ServerPlayNetworking.send(p, new Scene(what, y == null || y.mum == null ? 0 : y.mum.id(), y == null || y.dad == null ? 0 : y.dad.id()));
    }

    private static void leave(Play y) {
        if (y.mum != null) y.mum.gone();
        if (y.dad != null) y.dad.gone();
        y.mum = y.dad = null;
    }

    private static void end(ServerPlayerEntity p, String why) {
        Play y = ON.remove(p.getUuid());
        if (y == null) return;
        leave(y);
        Cast.away(p, false);
        KataCore.LOG.info("[waking] {}: over, {}", p.getName().getString(), why);
    }

    /** In the middle of it, till the box is in the house: nobody's to pick a fight with them. */
    public static boolean in(ServerPlayerEntity p) {
        Play y = ON.get(p.getUuid());
        return y != null && y.stage < DONE;
    }

    /** Any of it still going on, if it's only the car's boot coming down. */
    public static boolean busy(UUID who) {
        return ON.containsKey(who);
    }

    /** Out of it, wherever they've got to (it starts again the next time they come). */
    static boolean stop(ServerPlayerEntity p) {
        if (!in(p)) return false;
        end(p, "stopped");
        send(p, "off", null);
        return true;
    }

    private static void beat(ServerPlayerEntity p, String what) {
        Play y = ON.get(p.getUuid());
        if (y == null || y.mum == null) return;
        switch (what) {
            case "awake" -> {
                if (y.stage == DARK) y.to(p, SEEN, "awake");
            }
            case "in" -> {
                if (y.stage != SEEN) return;
                y.dad.watch(null);
                y.mum.watch(null);
                y.dad.go(DAD_IN, -148, 0);
                y.mum.go(MUM_IN, 134, 18);
                y.to(p, INSIDE, "they go in");
            }
            case "free" -> {
                if (y.stage == SEEN || y.stage == INSIDE) y.to(p, FREE, "the keys are theirs");
            }
            case "up" -> {
                if (y.stage >= SEEN && y.stage < CARRIED && p.getPos().squaredDistanceTo(BOX) < 25) y.to(p, CARRIED, "has the box");
            }
            case "down" -> {
                if (y.stage < SEEN || y.stage >= DONE || p.getPos().squaredDistanceTo(DOWN) > 16) return;
                Story.set(p, Story.OPENING, Story.HOME);
                Cast.away(p, false);
                y.to(p, DONE, "the box is in: home");
            }
            default -> { }
        }
    }

    private static void tick(MinecraftServer s) {
        if (!WAIT.isEmpty() && Cast.ready()) {
            for (UUID u : WAIT) COME.put(u, 10);
            WAIT.clear();
        }
        for (var it = COME.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (e.getValue() > 0) {
                e.setValue(e.getValue() - 1);
                continue;
            }
            it.remove();
            ServerPlayerEntity p = s.getPlayerManager().getPlayer(e.getKey());
            if (p == null) continue;
            int at = Story.at(p, Story.OPENING);
            if (at == Story.WAKING && !Cast.ready()) {
                send(p, "none", null);
                WAIT.add(e.getKey());
                continue;
            }
            if (at == Story.WAKING) {
                s.execute(() -> begin(p));
                continue;
            }
            send(p, at >= Story.HOME ? "home" : "none", null);
        }
        if (ON.isEmpty()) return;
        boolean going = false;
        for (UUID id : new java.util.ArrayList<>(ON.keySet())) {
            ServerPlayerEntity p = s.getPlayerManager().getPlayer(id);
            Play y = ON.get(id);
            if (p == null) {
                leave(y);
                ON.remove(id);
            } else {
                step(p, y);
                going |= y.stage > SEEN && y.stage < DONE && ON.get(id) == y;
            }
        }
        // The front door's held open from when they go in until the box is; then it's shut, once nobody's in it.
        ServerWorld w = s.getWorld(net.pglol.katamod.Town.WORLD);
        if (w == null || s.getTicks() % 5 != 0 || !Cast.loaded(w, DOOR)) return;
        if (going) held = Cast.door(w, DOOR, true);
        else if (held && w.getPlayers(q -> q.getPos().squaredDistanceTo(DOOR) < 4).isEmpty()) {
            Cast.door(w, DOOR, false);
            held = false;
        }
    }

    private static boolean held;

    private static void step(ServerPlayerEntity p, Play y) {
        y.age++;
        if (y.stage == DARK) {
            if (y.age < 8 || !Cast.ready()) return;
            if (!y.brought) {
                y.brought = true;
                if (p.hasVehicle()) p.stopRiding();
                Cast.away(p, true);
                p.setHealth(p.getMaxHealth());
                p.extinguish();
                Cast.bring(p, WAKE, 0, 40);
                KataCore.LOG.info("[waking] {}: brought to the drive", p.getName().getString());
                return;
            }
            if (y.mum == null && Cast.loaded(p.getServerWorld(), CAR) && Cast.loaded(p.getServerWorld(), DOOR) && Cast.loaded(p.getServerWorld(), WAKE)) {
                set(p, y);
                send(p, "wake", y);
                KataCore.LOG.info("[waking] {}: set ({} ticks in)", p.getName().getString(), y.age);
            }
            if (y.age == 20 * 40) { // (somewhere never came in: not left in the dark for it)
                KataCore.LOG.warn("[waking] {}: still dark after 40 s, let go (it's tried again the next time they come)", p.getName().getString());
                send(p, "none", null);
                end(p, "never got going");
            }
            return;
        }
        if (!p.getWorld().getRegistryKey().equals(net.pglol.katamod.Town.WORLD)) {
            send(p, "none", null);
            end(p, "gone to another world");
            return;
        }
        double off = p.getPos().squaredDistanceTo(DOOR);
        if (y.stage == DONE) {
            if (y.car != null && y.age - y.since == 100) y.car.boot(false);
            // (from here on they're only at home: see Home)
            if (y.age - y.since == 30) {
                net.pglol.katamod.Home.from(p, y.mum, y.dad);
                y.mum = y.dad = null;
            }
            if (y.age - y.since > 120) {
                end(p, "done");
                return;
            }
            if (off > 48 * 48) end(p, "gone out");
            return;
        }
        if (y.stage >= INSIDE && y.age % 20 == 0) {
            if (y.mum.there()) y.mum.watch(p);
            if (y.dad.there()) y.dad.watch(p);
        }
        if (off > 64 * 64) { // (the box is still there to bring in)
            Cast.bring(p, WAKE, 0, 0);
            KataCore.LOG.info("[waking] {}: too far off, brought back", p.getName().getString());
        }
    }

    /** The car with its boot up, and the two of them out on the step. */
    private static void set(ServerPlayerEntity p, Play y) {
        ServerWorld w = p.getServerWorld();
        Cast.unname(w, PLATE);
        y.car = Cast.car(w, FAMILY_CAR, "van", "cream", CAR, 0);
        if (y.car != null) y.car.boot(true);
        Cast.door(w, DOOR, true);
        held = true;
        Persona you = y.as == null ? null : y.as.persona;
        int skin = you == null ? 1 : Math.min(4, you.skin);
        y.mum = Cast.actor(p, "Mum", Parents.mum(you), Looks.of(skin, Looks.BOB, 2, 0, Looks.CARDIGAN, Looks.CREAM), .99f, MUM, 80);
        y.dad = Cast.actor(p, "Dad", Parents.dad(you), Looks.of(skin, Looks.SHORT, 1, 0, Looks.TEE, Looks.SLATE), 1.1f, DAD, 80);
        y.mum.watch(p);
        y.dad.watch(p);
    }
}
