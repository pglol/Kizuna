package net.pglol.katamod;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.argument.GameProfileArgumentType;
import net.minecraft.entity.LivingEntity;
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

    private static final String[] STYLES = {"blaze", "shroud", "night", "cinder", "storm", "void", "infinity", "dragon", "bloom", "kotodama", "murmur", "oni"};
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

    /** From a player: put away (0), let out (1), held out, wilder for a while (3), or out and bursting (2); in which style. */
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
    public record Of(int entity, int on, int style, int tint, float power) implements CustomPayload {
        public static final Id<Of> ID = new Id<>(Identifier.of(KataMod.ID, "aura_of"));
        public static final PacketCodec<RegistryByteBuf, Of> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.entity);
            b.writeVarInt(v.on);
            b.writeVarInt(v.style);
            b.writeVarInt(v.tint + 1);
            b.writeFloat(v.power);
        }, b -> new Of(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt() - 1, b.readFloat()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    private static final Map<UUID, Integer> GIVEN = new HashMap<>();
    private static final Map<UUID, Let> OUT = new HashMap<>();
    /** Those who've let go of a burst: no more of it till it's been put away and let out again. */
    private static final java.util.Set<UUID> SPENT = new java.util.HashSet<>();

    /** What gets away from someone with more of it than they can keep in: in which style and colour, and whether they're roused. */
    private static final class Leak {
        final int style, tint;
        boolean roused;

        Leak(int style, int tint) {
            this.style = style;
            this.tint = tint;
        }

        Of of(net.minecraft.entity.Entity e) {
            return new Of(e.getId(), roused ? 5 : 4, style, tint, power(e));
        }
    }

    private static final Map<net.pglol.kata.Dummy, Leak> LEAKS = new java.util.WeakHashMap<>();

    /** This one can't keep all of it in: a lick of it off them where they stand, and more of it in a fight. (Before they're put in the world.) */
    static void leaks(net.pglol.kata.Dummy d, int style, int tint) {
        LEAKS.put(d, new Leak(style, tint));
    }

    static boolean leaking(net.pglol.kata.Dummy d) {
        return LEAKS.containsKey(d);
    }

    /** How far off a burst is felt (blocks). */
    public static final double FEEL = 16;

    /** Someone's forcing their aura out, and someone's near enough to feel it. */
    public interface Felt {
        /** Four times a second for as long as it lasts: `strength` 1 beside them, 0 as far off as it's felt. */
        void felt(ServerPlayerEntity from, LivingEntity by, double strength);
    }

    public static final Event<Felt> FELT = EventFactory.createArrayBacked(Felt.class, on -> (from, by, strength) -> {
        for (Felt f : on) f.felt(from, by, strength);
    });

    /**
     * How strong someone's aura is: 1, as strong as anyone who's only trained hard has it, and that's everyone here. A mod
     * whose people go beyond that puts its own in: it's how hard a burst floods a Focus, and how far off it's felt.
     */
    public static java.util.function.ToDoubleFunction<net.minecraft.entity.Entity> strength = e -> 1;

    private static float power(net.minecraft.entity.Entity e) {
        return (float) Math.max(0, Math.min(10, strength.applyAsDouble(e)));
    }

    /** Whether they're bursting now. */
    public static boolean bursting(ServerPlayerEntity p) {
        Let l = OUT.get(p.getUuid());
        return l != null && l.on == 2 && p.isAlive();
    }

    /** Whether they've been given that style (0 blaze, 1 shroud, 2 night, 3 cinder, 4 storm, 5 void, 6 infinity, 7 dragon, 8 bloom). */
    public static boolean may(UUID who, int style) {
        return style >= 0 && style < STYLES.length && (GIVEN.getOrDefault(who, 0) >> style & 1) != 0;
    }

    static void register() {
        PayloadTypeRegistry.playS2C().register(May.ID, May.CODEC);
        PayloadTypeRegistry.playS2C().register(Of.ID, Of.CODEC);
        PayloadTypeRegistry.playC2S().register(Let.ID, Let.CODEC);
        ServerLifecycleEvents.SERVER_STARTED.register(Auras::load);
        ServerPlayConnectionEvents.JOIN.register((h, to, s) -> tell(h.player));
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> {
            OUT.remove(h.player.getUuid());
            SPENT.remove(h.player.getUuid());
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (s.getTicks() % 5 != 0) return;
            for (var en : LEAKS.entrySet()) {
                boolean on = en.getKey().inFight();
                if (on == en.getValue().roused) continue;
                en.getValue().roused = on;
                Of of = en.getValue().of(en.getKey());
                for (ServerPlayerEntity o : PlayerLookup.tracking(en.getKey())) if (ServerPlayNetworking.canSend(o, Of.ID)) ServerPlayNetworking.send(o, of);
            }
            for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) if (bursting(p))
                for (LivingEntity e : p.getWorld().getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(FEEL), e -> e != p && e.isAlive() && !e.isSpectator())) {
                    double far = e.distanceTo(p);
                    if (far < FEEL) FELT.invoker().felt(p, e, 1 - far / FEEL);
                }
        });
        EntityTrackingEvents.START_TRACKING.register((e, p) -> {
            Let l = OUT.get(e.getUuid());
            if (l != null && ServerPlayNetworking.canSend(p, Of.ID)) ServerPlayNetworking.send(p, new Of(e.getId(), l.on, l.style, -1, power(e)));
            Leak k = e instanceof net.pglol.kata.Dummy d ? LEAKS.get(d) : null;
            if (k != null && ServerPlayNetworking.canSend(p, Of.ID)) ServerPlayNetworking.send(p, k.of(e));
        });
        ServerPlayNetworking.registerGlobalReceiver(Let.ID, (l, ctx) -> {
            ServerPlayerEntity p = ctx.player();
            boolean ok = may(p.getUuid(), l.style) && !p.isSpectator();
            int on = ok ? Math.max(0, Math.min(3, l.on)) : 0;
            Let was = OUT.get(p.getUuid());
            if (on == 0) SPENT.remove(p.getUuid());
            else if (on != 2 && was != null && was.on == 2) SPENT.add(p.getUuid());
            else if (on == 2 && (was == null || was.on == 0 || SPENT.contains(p.getUuid()))) on = 1; // (only once it's out, and once each time)
            show(p, new Let(on, Math.max(0, Math.min(STYLES.length - 1, l.style))));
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
        Of of = new Of(p.getId(), l.on, l.style, -1, power(p));
        for (ServerPlayerEntity o : PlayerLookup.tracking(p)) if (o != p && ServerPlayNetworking.canSend(o, Of.ID)) ServerPlayNetworking.send(o, of);
        if (ServerPlayNetworking.canSend(p, Of.ID)) ServerPlayNetworking.send(p, of);
    }

    private static Path file(MinecraftServer s) {
        return s.getSavePath(WorldSavePath.ROOT).resolve("kata_auras.json");
    }

    /** What it's called now: two of them were something else to begin with. */
    private static String now(String style) {
        return style.equals("resonance") ? "kotodama" : style.equals("lodestone") ? "oni" : style;
    }

    private static void load(MinecraftServer s) {
        GIVEN.clear();
        OUT.clear();
        try {
            if (!Files.exists(file(s))) return;
            for (var en : JsonParser.parseString(Files.readString(file(s))).getAsJsonObject().entrySet()) {
                int bits = 0;
                for (var v : en.getValue().getAsJsonArray()) for (int i = 0; i < STYLES.length; i++) if (STYLES[i].equals(now(v.getAsString()))) bits |= 1 << i;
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
