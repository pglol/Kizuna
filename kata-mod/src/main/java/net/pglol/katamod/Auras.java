package net.pglol.katamod;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.argument.GameProfileArgumentType;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.pglol.kata.KataCore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who may let their aura out, and in which styles. Nobody, until an op gives it to them: /kata aura give|take &lt;players&gt; &lt;style|all&gt;,
 * /kata aura list &lt;players&gt;. Kept with the world (kata_auras.json). The server has the say: a style someone hasn't been given is never
 * shown to anyone, whatever their game asks for.
 */
public final class Auras {
    private Auras() {}

    private static final String[] STYLES = {"blaze", "shroud", "night", "cinder", "storm"};
    private static final int ALL = (1 << STYLES.length) - 1;

    /** To a player: the styles they've been given, a bit each. */
    public record May(int styles) implements CustomPayload {
        public static final Id<May> ID = new Id<>(Identifier.of(KataMod.ID, "aura_may"));
        public static final PacketCodec<RegistryByteBuf, May> CODEC = PacketCodec.of((v, b) -> b.writeVarInt(v.styles), b -> new May(b.readVarInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** From a player: put away (0), let out (1), or out and still pushing (2); in which style. */
    public record Let(int on, int style) implements CustomPayload {
        public static final Id<Let> ID = new Id<>(Identifier.of(KataMod.ID, "aura_let"));
        public static final PacketCodec<RegistryByteBuf, Let> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.on);
            b.writeVarInt(v.style);
        }, b -> new Let(b.readVarInt(), b.readVarInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Someone's, to everyone who can see them (and them). */
    public record Of(int entity, int on, int style) implements CustomPayload {
        public static final Id<Of> ID = new Id<>(Identifier.of(KataMod.ID, "aura_of"));
        public static final PacketCodec<RegistryByteBuf, Of> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.entity);
            b.writeVarInt(v.on);
            b.writeVarInt(v.style);
        }, b -> new Of(b.readVarInt(), b.readVarInt(), b.readVarInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    private static final Map<UUID, Integer> GIVEN = new HashMap<>();
    private static final Map<UUID, Let> OUT = new HashMap<>();

    /** Whether they've been given that style (0 blaze, 1 shroud, 2 night, 3 cinder, 4 storm). */
    public static boolean may(UUID who, int style) {
        return style >= 0 && style < STYLES.length && (GIVEN.getOrDefault(who, 0) >> style & 1) != 0;
    }

    static void register() {
        PayloadTypeRegistry.playS2C().register(May.ID, May.CODEC);
        PayloadTypeRegistry.playS2C().register(Of.ID, Of.CODEC);
        PayloadTypeRegistry.playC2S().register(Let.ID, Let.CODEC);
        ServerLifecycleEvents.SERVER_STARTED.register(Auras::load);
        ServerPlayConnectionEvents.JOIN.register((h, to, s) -> tell(h.player));
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> OUT.remove(h.player.getUuid()));
        EntityTrackingEvents.START_TRACKING.register((e, p) -> {
            Let l = OUT.get(e.getUuid());
            if (l != null && ServerPlayNetworking.canSend(p, Of.ID)) ServerPlayNetworking.send(p, new Of(e.getId(), l.on, l.style));
        });
        ServerPlayNetworking.registerGlobalReceiver(Let.ID, (l, ctx) -> {
            ServerPlayerEntity p = ctx.player();
            boolean ok = may(p.getUuid(), l.style) && !p.isSpectator();
            show(p, new Let(ok ? Math.max(0, Math.min(2, l.on)) : 0, Math.max(0, Math.min(STYLES.length - 1, l.style))));
        });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").then(CommandManager.literal("aura")
            .requires(src -> src.hasPermissionLevel(2))
            .then(CommandManager.literal("give").then(CommandManager.argument("players", GameProfileArgumentType.gameProfile()).then(style(true))))
            .then(CommandManager.literal("take").then(CommandManager.argument("players", GameProfileArgumentType.gameProfile()).then(style(false))))
            .then(CommandManager.literal("list").then(CommandManager.argument("players", GameProfileArgumentType.gameProfile()).executes(c -> {
                for (GameProfile g : GameProfileArgumentType.getProfileArgument(c, "players")) c.getSource().sendFeedback(() -> Text.literal(g.getName() + ": " + names(g.getId())), false);
                return 1;
            }))))));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<ServerCommandSource, String> style(boolean give) {
        return CommandManager.argument("style", StringArgumentType.word()).suggests((c, b) -> {
            for (String n : STYLES) b.suggest(n);
            return b.suggest("all").buildFuture();
        }).executes(c -> change(c, give));
    }

    private static int change(CommandContext<ServerCommandSource> c, boolean give) throws CommandSyntaxException {
        String n = StringArgumentType.getString(c, "style").toLowerCase();
        int bits = n.equals("all") ? ALL : 0;
        for (int i = 0; i < STYLES.length; i++) if (STYLES[i].equals(n)) bits = 1 << i;
        if (bits == 0) {
            c.getSource().sendError(Text.literal("One of: " + String.join(", ", STYLES) + ", all"));
            return 0;
        }
        for (GameProfile g : GameProfileArgumentType.getProfileArgument(c, "players")) {
            int had = GIVEN.getOrDefault(g.getId(), 0), has = give ? had | bits : had & ~bits;
            if (has == 0) GIVEN.remove(g.getId());
            else GIVEN.put(g.getId(), has);
            ServerPlayerEntity p = c.getSource().getServer().getPlayerManager().getPlayer(g.getId());
            if (p != null) {
                tell(p);
                Let l = OUT.get(p.getUuid());
                if (l != null && l.on > 0 && !may(p.getUuid(), l.style)) show(p, new Let(0, l.style)); // (taken off them while it's out)
            }
            c.getSource().sendFeedback(() -> Text.literal(g.getName() + "'s auras: " + names(g.getId())), true);
        }
        save(c.getSource().getServer());
        return 1;
    }

    private static String names(UUID who) {
        List<String> has = new ArrayList<>();
        for (int i = 0; i < STYLES.length; i++) if (may(who, i)) has.add(STYLES[i]);
        return has.isEmpty() ? "none" : String.join(", ", has);
    }

    private static void tell(ServerPlayerEntity p) {
        if (ServerPlayNetworking.canSend(p, May.ID)) ServerPlayNetworking.send(p, new May(GIVEN.getOrDefault(p.getUuid(), 0)));
    }

    private static void show(ServerPlayerEntity p, Let l) {
        OUT.put(p.getUuid(), l);
        Of of = new Of(p.getId(), l.on, l.style);
        for (ServerPlayerEntity o : PlayerLookup.tracking(p)) if (o != p && ServerPlayNetworking.canSend(o, Of.ID)) ServerPlayNetworking.send(o, of);
        if (ServerPlayNetworking.canSend(p, Of.ID)) ServerPlayNetworking.send(p, of);
    }

    private static Path file(MinecraftServer s) {
        return s.getSavePath(WorldSavePath.ROOT).resolve("kata_auras.json");
    }

    private static void load(MinecraftServer s) {
        GIVEN.clear();
        OUT.clear();
        try {
            if (!Files.exists(file(s))) return;
            for (var en : JsonParser.parseString(Files.readString(file(s))).getAsJsonObject().entrySet()) {
                int bits = 0;
                for (var v : en.getValue().getAsJsonArray()) for (int i = 0; i < STYLES.length; i++) if (STYLES[i].equals(v.getAsString())) bits |= 1 << i;
                GIVEN.put(UUID.fromString(en.getKey()), bits);
            }
        } catch (Exception e) {
            KataCore.LOG.error("The auras given out couldn't be read: {}", file(s), e);
        }
    }

    private static void save(MinecraftServer s) {
        JsonObject o = new JsonObject();
        for (var en : GIVEN.entrySet()) {
            var a = new com.google.gson.JsonArray();
            for (int i = 0; i < STYLES.length; i++) if ((en.getValue() >> i & 1) != 0) a.add(STYLES[i]);
            o.add(en.getKey().toString(), a);
        }
        try {
            Path f = file(s), tmp = f.resolveSibling("kata_auras.json.tmp");
            Files.writeString(tmp, new GsonBuilder().setPrettyPrinting().create().toJson(o));
            Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            KataCore.LOG.error("The auras given out couldn't be saved", e);
        }
    }
}
