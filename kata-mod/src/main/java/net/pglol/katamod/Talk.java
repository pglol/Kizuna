package net.pglol.katamod;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.pglol.kata.Dummy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.IntConsumer;

/**
 * Talking to people: a line of theirs, and what you can say back. The server holds the conversation
 * (the screen only shows a line and sends which answer was picked), so an answer can do anything:
 * start a fight, a quest, a friendship.
 */
public final class Talk {
    private Talk() {}

    /** Something said, and the answers to it (none: just goodbye). */
    public record Line(String text, Choice... choices) { }

    /** An answer: what it says, and what comes of it (the next line, or null: they're done). */
    public record Choice(String label, Function<ServerPlayerEntity, Line> then) { }

    /** To the screen: who (empty text: it's over), what they are, what they say, the answers. seq: which line this is. */
    public record Say(int entity, int seq, String name, String role, String text, List<String> answers) implements CustomPayload {
        public static final Id<Say> ID = new Id<>(Identifier.of(KataMod.ID, "say"));
        public static final PacketCodec<RegistryByteBuf, Say> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.entity);
            b.writeVarInt(v.seq);
            b.writeString(v.name);
            b.writeString(v.role);
            b.writeString(v.text);
            b.writeCollection(v.answers, (x, s) -> x.writeString(s));
        }, b -> new Say(b.readVarInt(), b.readVarInt(), b.readString(), b.readString(), b.readString(), b.readCollection(ArrayList::new, x -> x.readString())));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Back: which answer to which line (-1: walked off). */
    public record Answer(int seq, int choice) implements CustomPayload {
        public static final Id<Answer> ID = new Id<>(Identifier.of(KataMod.ID, "answer"));
        public static final PacketCodec<RegistryByteBuf, Answer> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.seq);
            b.writeVarInt(v.choice);
        }, b -> new Answer(b.readVarInt(), b.readVarInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /**
     * What you could say back to something said out loud, while you go on doing what you're doing (client SoftTalk: quietly in the corner,
     * 1 to 4). name and about: who they are, the first time you meet; no answers and no name: that's over.
     */
    public record Soft(int entity, int seq, String name, String about, List<String> answers, int ticks) implements CustomPayload {
        public static final Id<Soft> ID = new Id<>(Identifier.of(KataMod.ID, "say_soft"));
        public static final PacketCodec<RegistryByteBuf, Soft> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.entity);
            b.writeVarInt(v.seq);
            b.writeString(v.name);
            b.writeString(v.about);
            b.writeCollection(v.answers, (x, s) -> x.writeString(s));
            b.writeVarInt(v.ticks);
        }, b -> new Soft(b.readVarInt(), b.readVarInt(), b.readString(), b.readString(), b.readCollection(ArrayList::new, x -> x.readString()), b.readVarInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** One of those waiting on an answer. which: the answer picked, or -1 (said nothing, walked off, too late). */
    private record Asked(Entity who, int seq, int count, int till, IntConsumer which) { }

    private static final Map<UUID, Asked> ASKED = new HashMap<>();

    /** Asked in passing. `which` always hears, once: unless they leave. Anything asked before it is left unanswered. */
    public static void soft(ServerPlayerEntity p, Entity who, String name, String about, List<String> answers, int ticks, IntConsumer which) {
        hush(p);
        int seq = ++seqs;
        if (!answers.isEmpty()) ASKED.put(p.getUuid(), new Asked(who, seq, answers.size(), p.server.getTicks() + ticks, which));
        if (ServerPlayNetworking.canSend(p, Soft.ID)) ServerPlayNetworking.send(p, new Soft(who.getId(), seq, name, about, answers, ticks));
    }

    /** Whatever they were asked in passing: too late now. */
    public static void hush(ServerPlayerEntity p) {
        Asked a = ASKED.remove(p.getUuid());
        if (a == null) return;
        if (ServerPlayNetworking.canSend(p, Soft.ID)) ServerPlayNetworking.send(p, new Soft(a.who.getId(), a.seq, "", "", List.of(), 0));
        a.which.accept(-1);
    }

    private static void tick(net.minecraft.server.MinecraftServer s) {
        if (ASKED.isEmpty()) return;
        for (UUID u : new ArrayList<>(ASKED.keySet())) {
            Asked a = ASKED.get(u);
            ServerPlayerEntity p = s.getPlayerManager().getPlayer(u);
            if (p == null) ASKED.remove(u);
            else if (a != null && (s.getTicks() > a.till || a.who.isRemoved() || !(a.who instanceof ServerPlayerEntity) && a.who.squaredDistanceTo(p) > 26 * 26)) hush(p);
        }
    }

    private static final class Convo {
        final Dummy who;
        final String role;
        Line line;
        int seq;

        Convo(Dummy who, String role) {
            this.who = who;
            this.role = role;
        }
    }

    private static final Map<UUID, Convo> CONVOS = new HashMap<>();
    private static int seqs;

    static void register() {
        PayloadTypeRegistry.playS2C().register(Say.ID, Say.CODEC);
        PayloadTypeRegistry.playC2S().register(Answer.ID, Answer.CODEC);
        PayloadTypeRegistry.playS2C().register(Soft.ID, Soft.CODEC);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(Talk::tick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(s -> ASKED.clear());
        ServerPlayNetworking.registerGlobalReceiver(Answer.ID, (a, ctx) -> answered(ctx.player(), a));
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> {
            CONVOS.remove(h.getPlayer().getUuid());
            ASKED.remove(h.getPlayer().getUuid());
        });
    }

    public static void open(ServerPlayerEntity p, Dummy who, String role, Line line) {
        Convo c = new Convo(who, role);
        CONVOS.put(p.getUuid(), c);
        say(p, c, line);
    }

    /** Is this player still talking to them (and still there)? */
    public static boolean with(ServerPlayerEntity p, Dummy who) {
        Convo c = CONVOS.get(p.getUuid());
        return c != null && c.who == who;
    }

    /** Cut short (a fight's started, they've run off, you've walked away). */
    static void end(ServerPlayerEntity p) {
        Convo c = CONVOS.remove(p.getUuid());
        if (c != null) ServerPlayNetworking.send(p, new Say(c.who.getId(), ++seqs, "", "", "", List.of()));
    }

    private static void say(ServerPlayerEntity p, Convo c, Line line) {
        c.line = line;
        c.seq = ++seqs;
        List<String> answers = new ArrayList<>();
        for (Choice x : line.choices()) answers.add(x.label());
        ServerPlayNetworking.send(p, new Say(c.who.getId(), c.seq, c.who.getName().getString(), c.role, line.text(), answers));
    }

    private static void answered(ServerPlayerEntity p, Answer a) {
        Asked q = ASKED.get(p.getUuid());
        if (q != null && q.seq == a.seq()) {
            ASKED.remove(p.getUuid());
            q.which.accept(a.choice() >= 0 && a.choice() < q.count ? a.choice() : -1);
            return;
        }
        Convo c = CONVOS.get(p.getUuid());
        if (c == null || a.seq() != c.seq) return; // (an answer to a line that's gone)
        boolean near = c.who.isAlive() && c.who.squaredDistanceTo(p) < 8 * 8;
        if (!near || a.choice() < 0 || a.choice() >= c.line.choices().length) {
            end(p);
            return;
        }
        Line next = c.line.choices()[a.choice()].then().apply(p);
        if (next != null) say(p, c, next);
        else end(p);
    }
}
