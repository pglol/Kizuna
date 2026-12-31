package net.pglol.katamod;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** Told only to whoever was robbed: this one (an entity id) has your money, or hasn't any more. */
public record Thief(int entity, boolean has) implements CustomPayload {
    public static final Id<Thief> ID = new Id<>(Identifier.of(KataMod.ID, "thief"));
    public static final PacketCodec<RegistryByteBuf, Thief> CODEC = PacketCodec.of((v, b) -> b.writeVarInt(v.entity).writeBoolean(v.has), b -> new Thief(b.readVarInt(), b.readBoolean()));

    static void register() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }

    static void tell(ServerPlayerEntity p, int entity, boolean has) {
        if (p != null && !p.isDisconnected() && ServerPlayNetworking.canSend(p, ID)) ServerPlayNetworking.send(p, new Thief(entity, has));
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
