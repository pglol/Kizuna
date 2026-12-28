package net.pglol.katamod;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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

/**
 * Talking to people: a line of theirs, and what you can say back. The server holds the conversation
 * (the screen only shows a line and sends which answer was picked), so an answer can do anything:
 * start a fight, a quest, a friendship.
 */
public final class Talk {
    private Talk() {}

    /** Something said, and the answers to it (none: just goodbye). */
    record Line(String text, Choice... choices) { }

    /** An answer: what it says, and what comes of it (the next line, or null: they're done). */
    record Choice(String label, Function<ServerPlayerEntity, Line> then) { }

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
        ServerPlayNetworking.registerGlobalReceiver(Answer.ID, (a, ctx) -> answered(ctx.player(), a));
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> CONVOS.remove(h.getPlayer().getUuid()));
    }

    static void open(ServerPlayerEntity p, Dummy who, String role, Line line) {
        Convo c = new Convo(who, role);
        CONVOS.put(p.getUuid(), c);
        say(p, c, line);
    }

    /** Is this player still talking to them (and still there)? */
    static boolean with(ServerPlayerEntity p, Dummy who) {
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
