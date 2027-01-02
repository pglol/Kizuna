package net.pglol.katamod;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** What's said to somebody with nothing to answer, and the odd thing they should know: subtitles (client.Subtitles), never chat. */
public final class Spoken {
    private Spoken() {}

    /** Who says it (which of those about, or -1; their name, "" for nobody: a note), and what. */
    public record Line(int id, String who, String text) implements CustomPayload {
        public static final Id<Line> ID = new Id<>(Identifier.of(KataMod.ID, "spoken"));
        public static final PacketCodec<RegistryByteBuf, Line> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.id);
            b.writeString(v.who);
            b.writeString(v.text);
        }, b -> new Line(b.readVarInt(), b.readString(), b.readString()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    static void register() {
        PayloadTypeRegistry.playS2C().register(Line.ID, Line.CODEC);
    }

    public static void say(ServerPlayerEntity to, Entity by, String what) {
        send(to, new Line(by.getId(), by.getName().getString(), what));
    }

    /** The same, by whoever it is under the name they go by. */
    public static void as(ServerPlayerEntity to, Entity by, String who, String what) {
        send(to, new Line(by.getId(), who, what));
    }

    static void note(ServerPlayerEntity to, String what) {
        tell(to, "", what);
    }

    static void tell(ServerPlayerEntity to, String who, String what) {
        send(to, new Line(-1, who, what));
    }

    private static void send(ServerPlayerEntity to, Line line) {
        if (ServerPlayNetworking.canSend(to, Line.ID)) ServerPlayNetworking.send(to, line);
    }
}
