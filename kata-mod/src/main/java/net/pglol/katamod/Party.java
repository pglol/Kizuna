package net.pglol.katamod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.pglol.kata.Dummy;
import net.pglol.kata.KataCore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Friends and parties, kept by the server everybody's playing on: nothing else has to be running for them to work. Friends are kept with
 * the world (each has to add the other); a party is up to five, lasts till its last leaves, and nobody in it can hurt another, nor their
 * allies. What each player is told is in the same shape as the launcher's own party.json (client SocialPanel reads either).
 */
public final class Party {
    private Party() {}

    /** You -> server: "add", "remove", "invite", "accept", "decline", "leave", "kick", "promote", and whom. */
    public record Act(String what, String name) implements CustomPayload {
        public static final Id<Act> ID = new Id<>(Identifier.of(KataMod.ID, "party_act"));
        public static final PacketCodec<RegistryByteBuf, Act> CODEC = PacketCodec.of((v, b) -> {
            b.writeString(v.what, 16);
            b.writeString(v.name, 16);
        }, b -> new Act(b.readString(16), b.readString(16)));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Server -> you: how it all stands (json), who of your party is near by entity id, and something to say ("" nothing). */
    public record State(String json, List<Integer> mates, String say) implements CustomPayload {
        public static final Id<State> ID = new Id<>(Identifier.of(KataMod.ID, "party_state"));
        public static final PacketCodec<RegistryByteBuf, State> CODEC = PacketCodec.of((v, b) -> {
            b.writeString(v.json, 65536);
            b.writeCollection(v.mates, (x, i) -> x.writeVarInt(i));
            b.writeString(v.say, 128);
        }, b -> new State(b.readString(65536), b.readCollection(ArrayList::new, x -> x.readVarInt()), b.readString(128)));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** What's kept: everybody who's been here, by name, and who each of them has added. */
    private static final class Book {
        Map<UUID, String> names = new HashMap<>();
        Map<UUID, Set<UUID>> added = new HashMap<>();
    }

    private static final class Group {
        UUID leader;
        final LinkedHashSet<UUID> in = new LinkedHashSet<>();
        /** Asked, and till when (server ticks). */
        final Map<UUID, Integer> asked = new LinkedHashMap<>();
    }

    private static final int MOST = 5, ASKED = 20 * 120, FRIENDS = 200;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<Group> GROUPS = new ArrayList<>();
    private static Book book = new Book();
    private static MinecraftServer server;

    static void register() {
        PayloadTypeRegistry.playC2S().register(Act.ID, Act.CODEC);
        PayloadTypeRegistry.playS2C().register(State.ID, State.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Act.ID, (m, ctx) -> act(ctx.player(), m.what(), m.name()));
        // (the same by typing it: /party invite NAME, accept, leave ...)
        net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register((d, reg, env) -> {
            var root = net.minecraft.server.command.CommandManager.literal("party");
            for (String w : List.of("add", "remove", "invite", "accept", "decline", "kick", "promote"))
                root.then(net.minecraft.server.command.CommandManager.literal(w).then(net.minecraft.server.command.CommandManager.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word())
                    .suggests((c, b) -> net.minecraft.command.CommandSource.suggestMatching(c.getSource().getPlayerNames(), b))
                    .executes(c -> {
                        act(c.getSource().getPlayerOrThrow(), w, com.mojang.brigadier.arguments.StringArgumentType.getString(c, "name"));
                        return 1;
                    })));
            root.then(net.minecraft.server.command.CommandManager.literal("leave").executes(c -> {
                act(c.getSource().getPlayerOrThrow(), "leave", "");
                return 1;
            }));
            d.register(root);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            GROUPS.clear();
            load();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            GROUPS.clear();
            book = new Book();
            server = null;
        });
        ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> {
            String n = h.player.getGameProfile().getName();
            if (!n.equals(book.names.put(h.player.getUuid(), n))) save();
            s.execute(Party::tellAll);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> s.execute(Party::tellAll));
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (s.getTicks() % 20 != 0) return;
            boolean any = false;
            for (Group g : GROUPS) any |= g.asked.values().removeIf(t -> t < s.getTicks());
            any |= GROUPS.removeIf(g -> g.in.stream().noneMatch(u -> s.getPlayerManager().getPlayer(u) != null) || g.in.size() < 2 && g.asked.isEmpty());
            if (any) tellAll();
        });
        // Nobody in it hurts another (on the mat, its own sides decide), nor anybody's allies.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, src, amount) -> !(src.getAttacker() instanceof LivingEntity a) || a == victim || !together(a, victim));
        Dummy.party = Party::same;
    }

    /** The two are in one party. */
    public static boolean same(UUID a, UUID b) {
        if (a.equals(b)) return true;
        Group g = of(a);
        return g != null && g.in.contains(b);
    }

    private static boolean together(LivingEntity a, LivingEntity b) {
        if (GROUPS.isEmpty() || Tournament.boutOf(a) != null || Tournament.boutOf(b) != null) return false;
        UUID x = whose(a), y = whose(b);
        return x != null && y != null && !x.equals(y) && same(x, y);
    }

    private static UUID whose(LivingEntity e) {
        return e instanceof PlayerEntity ? e.getUuid() : e instanceof Dummy d && d.friend() instanceof PlayerEntity p ? p.getUuid() : null;
    }

    private static Group of(UUID who) {
        for (Group g : GROUPS) if (g.in.contains(who)) return g;
        return null;
    }

    private static boolean added(UUID by, UUID whom) {
        return book.added.getOrDefault(by, Set.of()).contains(whom);
    }

    private static UUID named(String name) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) if (p.getGameProfile().getName().equalsIgnoreCase(name)) return p.getUuid();
        for (var e : book.names.entrySet()) if (e.getValue().equalsIgnoreCase(name)) return e.getKey();
        return null;
    }

    private static void act(ServerPlayerEntity p, String what, String name) {
        UUID me = p.getUuid(), who = name.isEmpty() ? null : named(name);
        Group g = of(me);
        if (what.equals("leave")) {
            if (g != null) out(g, me);
            tellAll();
            return;
        }
        if (who == null || who.equals(me)) {
            tell(p, who == null ? name + " hasn't been on this server" : "That's you");
            return;
        }
        String shown = book.names.getOrDefault(who, name), say = "";
        ServerPlayerEntity them = server.getPlayerManager().getPlayer(who);
        switch (what) {
            case "add" -> {
                Set<UUID> mine = book.added.computeIfAbsent(me, k -> new LinkedHashSet<>());
                if (mine.size() >= FRIENDS) say = "Your friends list is full";
                else {
                    mine.add(who);
                    say = added(who, me) ? "You and " + shown + " are friends" : "Request sent to " + shown;
                    if (added(who, me) && them != null) tell(them, p.getGameProfile().getName() + " added you back");
                    save();
                }
            }
            case "remove" -> {
                // (both ways: gone from theirs too, and not back as a request)
                if (book.added.containsKey(me)) book.added.get(me).remove(who);
                if (book.added.containsKey(who)) book.added.get(who).remove(me);
                save();
            }
            case "invite" -> {
                if (them == null) say = shown + " isn't on just now";
                else if (!added(me, who) || !added(who, me)) say = "You and " + shown + " aren't friends yet";
                else if (of(who) != null) say = of(who) == g ? shown + " is with you already" : shown + " is in a party already";
                else if (g != null && g.in.size() + g.asked.size() >= MOST) say = "The party's full";
                else {
                    if (g == null) {
                        g = new Group();
                        g.leader = me;
                        g.in.add(me);
                        GROUPS.add(g);
                    }
                    g.asked.put(who, server.getTicks() + ASKED);
                    say = "Invited " + shown;
                }
            }
            case "accept" -> {
                Group to = of(who);
                if (to == null || !to.asked.containsKey(me)) say = "That invite's gone";
                else if (to.in.size() >= MOST) say = "The party's full";
                else {
                    if (g != null) out(g, me);
                    to.asked.remove(me);
                    to.in.add(me);
                    for (UUID u : to.in) if (!u.equals(me) && server.getPlayerManager().getPlayer(u) instanceof ServerPlayerEntity o) tell(o, p.getGameProfile().getName() + " joined the party");
                    say = "You're in " + shown + "'s party";
                }
            }
            case "decline" -> {
                for (Group o : GROUPS) if (o.in.contains(who)) o.asked.remove(me);
            }
            case "kick" -> {
                if (g != null && g.leader.equals(me)) {
                    g.asked.remove(who);
                    if (g.in.contains(who)) out(g, who);
                }
            }
            case "promote" -> {
                if (g != null && g.leader.equals(me) && g.in.contains(who)) g.leader = who;
            }
            default -> {
                return;
            }
        }
        tellAll();
        if (!say.isEmpty()) tell(p, say);
    }

    private static void out(Group g, UUID who) {
        g.in.remove(who);
        if (g.in.isEmpty()) GROUPS.remove(g);
        else if (g.leader.equals(who)) g.leader = g.in.iterator().next();
    }

    private static void tellAll() {
        if (server != null) for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) tell(p, "");
    }

    private static JsonObject person(UUID u) {
        JsonObject o = new JsonObject();
        boolean on = server.getPlayerManager().getPlayer(u) != null;
        o.addProperty("name", book.names.getOrDefault(u, "?"));
        o.addProperty("online", on);
        o.addProperty("state", on ? "playing" : "offline");
        o.addProperty("game", on ? "town" : "");
        return o;
    }

    private static void tell(ServerPlayerEntity p, String say) {
        if (!ServerPlayNetworking.canSend(p, State.ID)) return;
        UUID me = p.getUuid();
        JsonObject j = new JsonObject();
        JsonArray members = new JsonArray(), friends = new JsonArray(), requests = new JsonArray(), invited = new JsonArray(), invites = new JsonArray();
        List<Integer> mates = new ArrayList<>();
        Group g = of(me);
        if (g != null) {
            if (g.in.size() > 1) for (UUID u : g.in) {
                JsonObject o = person(u);
                o.addProperty("leader", u.equals(g.leader));
                o.addProperty("you", u.equals(me));
                members.add(o);
                if (!u.equals(me) && server.getPlayerManager().getPlayer(u) instanceof ServerPlayerEntity o2) mates.add(o2.getId());
            }
            for (UUID u : g.asked.keySet()) invited.add(book.names.getOrDefault(u, "?"));
        }
        for (UUID u : book.added.getOrDefault(me, Set.of())) {
            JsonObject o = person(u);
            o.addProperty("pending", !added(u, me));
            friends.add(o);
        }
        for (var e : book.added.entrySet()) if (e.getValue().contains(me) && !added(me, e.getKey())) requests.add(book.names.getOrDefault(e.getKey(), "?"));
        for (Group o : GROUPS) if (o.asked.containsKey(me)) {
            JsonObject i = new JsonObject();
            i.addProperty("from", book.names.getOrDefault(o.leader, "?"));
            invites.add(i);
        }
        j.addProperty("you", p.getGameProfile().getName());
        j.add("members", members);
        j.add("friends", friends);
        j.add("requests", requests);
        j.add("invited", invited);
        j.add("invites", invites);
        ServerPlayNetworking.send(p, new State(j.toString(), mates, say));
    }

    /** Somebody's body is another one now (back up after dying, another world): the others are told which. */
    static {
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> {
            if (!GROUPS.isEmpty()) now.getServer().execute(Party::tellAll);
        });
    }

    private static Path file() {
        return server.getSavePath(WorldSavePath.ROOT).resolve("kata_friends.json");
    }

    private static void load() {
        book = new Book();
        try {
            if (!Files.exists(file())) return;
            Book b = GSON.fromJson(Files.readString(file()), Book.class);
            if (b != null && b.names != null && b.added != null) book = b;
        } catch (Exception e) {
            KataCore.LOG.warn("Couldn't read who's friends with whom: kept aside", e);
            try {
                Files.move(file(), file().resolveSibling("kata_friends.json.broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ignored) {
            }
        }
    }

    private static void save() {
        try {
            Path t = file().resolveSibling("kata_friends.json.part");
            Files.writeString(t, GSON.toJson(book));
            Files.move(t, file(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            KataCore.LOG.warn("Couldn't keep who's friends with whom", e);
        }
    }
}
