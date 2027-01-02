package net.pglol.katamod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.pglol.kata.KataCore;
import net.pglol.katamod.wear.Garment;
import net.pglol.katamod.wear.Persona;
import net.pglol.katamod.wear.Rail;
import net.pglol.katamod.wear.Slot;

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
import java.util.function.Consumer;

/**
 * The characters a player has made: who each is to look at (see wear.Persona), what they own to wear, and how far their own story
 * has got. One of them is being played, or none: then the player's as they came, in their own Minecraft skin. Kept a file to a
 * player in the world's kata_characters folder. Nobody's asked for one on joining yet: /kata character.
 */
public final class Characters {
    private Characters() {}

    public static final int MOST = 4;

    /** One character. Everything that's theirs and not the player's. */
    public static final class Sheet {
        public Persona persona = new Persona();
        /** What's in the wardrobe: "id:which colour". */
        public Set<String> owned = new LinkedHashSet<>();
        /** How far along they are, by name ("opening" -> 3): anything the story wants kept. */
        public Map<String, Integer> story = new LinkedHashMap<>();

        public int story(String what) {
            return story.getOrDefault(what, 0);
        }
    }

    static final class Book {
        int playing = -1;
        List<Sheet> sheets = new ArrayList<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create(), LINE = new Gson();
    private static final Map<UUID, Book> BOOKS = new HashMap<>();

    /** Told when somebody's character is made, picked, changed or put away. */
    public static final List<Consumer<ServerPlayerEntity>> CHANGED = new ArrayList<>();
    /** Told when somebody's just made a new one (the story starts here). */
    public static final List<Consumer<ServerPlayerEntity>> MADE = new ArrayList<>();

    // ---- told to clients ----

    /** Server -> everyone near: who this is to look at (Persona as json; empty: as they came). */
    public record PersonaOf(int entity, String json) implements CustomPayload {
        public static final Id<PersonaOf> ID = new Id<>(Identifier.of(KataMod.ID, "persona_of"));
        public static final PacketCodec<RegistryByteBuf, PersonaOf> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.entity);
            b.writeString(v.json);
        }, b -> new PersonaOf(b.readVarInt(), b.readString()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Server -> you: open one of the screens. what: "creator" (a new one), "edit" (the one you are), "wardrobe", "shop", or "till" (the shop, if it's still open: how things are after paying); with what you own and your money. */
    public record Open(String what, String persona, List<String> owned, long money) implements CustomPayload {
        public static final Id<Open> ID = new Id<>(Identifier.of(KataMod.ID, "character_open"));
        public static final PacketCodec<RegistryByteBuf, Open> CODEC = PacketCodec.of((v, b) -> {
            b.writeString(v.what);
            b.writeString(v.persona);
            b.writeVarInt(v.owned.size());
            for (String s : v.owned) b.writeString(s);
            b.writeVarLong(v.money);
        }, b -> {
            String what = b.readString(), persona = b.readString();
            int n = b.readVarInt();
            List<String> owned = new ArrayList<>();
            for (int i = 0; i < n; i++) owned.add(b.readString());
            return new Open(what, persona, owned, b.readVarLong());
        });

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** You -> server. what: "make" (arg: Persona json), "edit" (json), "wear" ("SLOT=id:colour", or "SLOT=" for nothing there), "buy" ("id:colour"). */
    public record Act(String what, String arg) implements CustomPayload {
        public static final Id<Act> ID = new Id<>(Identifier.of(KataMod.ID, "character_act"));
        public static final PacketCodec<RegistryByteBuf, Act> CODEC = PacketCodec.of((v, b) -> {
            b.writeString(v.what);
            b.writeString(v.arg);
        }, b -> new Act(b.readString(), b.readString(8192)));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static String json(Persona p) {
        return LINE.toJson(p);
    }

    /** Read, and put right: whatever isn't there any more, or can't be, is left out. Null if it's no character at all. */
    public static Persona read(String json) {
        try {
            Persona p = LINE.fromJson(json, Persona.class);
            if (p == null) return null;
            p.name = p.name == null ? "" : p.name.replaceAll("[^\\p{L}\\p{N} '\\-]", "").trim();
            if (p.name.length() > 24) p.name = p.name.substring(0, 24).trim();
            p.height = Float.isNaN(p.height) ? 0.3f : Math.max(0, Math.min(1, p.height));
            if (Rail.hairOf(p.hair) == null) p.hair = "";
            for (Map<Slot, String> all : List.of(p.wearing, p.having)) {
                Map<Slot, String> on = new HashMap<>(all);
                all.clear();
                on.forEach((s, v) -> {
                    Garment g = v == null ? null : garment(v);
                    if (s != null && g != null && g.slot() == s && colour(v) >= 0) all.put(s, v);
                });
            }
            return p;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Which of its colours "id:colour" is, or -1: it doesn't come in that. */
    static int colour(String v) {
        Garment g = garment(v);
        String n = v.substring(v.indexOf(':') + 1);
        int c = g != null && v.indexOf(':') > 0 && n.matches("0|[1-9]\\d?") ? Integer.parseInt(n) : -1;
        return g != null && c < g.colours().size() ? c : -1;
    }

    /** "id:colour" as a garment, or null. */
    static Garment garment(String v) {
        int c = v.indexOf(':');
        return Rail.of(c < 0 ? v : v.substring(0, c));
    }

    // ---- whose ----

    /** Who they're playing, or null: as they came. */
    public static Sheet of(ServerPlayerEntity p) {
        Book b = book(p);
        return b.playing >= 0 && b.playing < b.sheets.size() ? b.sheets.get(b.playing) : null;
    }

    private static Path file(ServerPlayerEntity p) {
        return p.getServer().getSavePath(WorldSavePath.ROOT).resolve("kata_characters").resolve(p.getUuid() + ".json");
    }

    private static Book book(ServerPlayerEntity p) {
        return BOOKS.computeIfAbsent(p.getUuid(), k -> {
            Path f = file(p);
            if (!Files.exists(f)) return new Book();
            try {
                Book b = GSON.fromJson(Files.readString(f), Book.class);
                return b == null ? new Book() : b;
            } catch (Exception e) {
                KataCore.LOG.error("Couldn't read {}'s characters: kept aside as .broken", p.getName().getString(), e);
                try {
                    Files.move(f, f.resolveSibling(f.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception ignored) {
                }
                return new Book();
            }
        });
    }

    private static void save(ServerPlayerEntity p) {
        try {
            Path f = file(p), t = f.resolveSibling(f.getFileName() + ".new");
            Files.createDirectories(f.getParent());
            Files.writeString(t, GSON.toJson(book(p)));
            Files.move(t, f, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            KataCore.LOG.error("Couldn't keep {}'s characters", p.getName().getString(), e);
        }
    }

    /** Something about the one they're playing is different: kept, and seen by everyone. */
    public static void changed(ServerPlayerEntity p) {
        save(p);
        show(p);
        for (var c : CHANGED) c.accept(p);
    }

    /** Only the story's moved on: kept. */
    public static void kept(ServerPlayerEntity p) {
        save(p);
    }

    private static void show(ServerPlayerEntity p) {
        Sheet s = of(p);
        var size = p.getAttributeInstance(EntityAttributes.GENERIC_SCALE);
        if (size != null) size.setBaseValue(s == null ? 1 : s.persona.size());
        PersonaOf m = new PersonaOf(p.getId(), s == null ? "" : json(s.persona));
        for (ServerPlayerEntity o : PlayerLookup.tracking(p)) if (ServerPlayNetworking.canSend(o, PersonaOf.ID)) ServerPlayNetworking.send(o, m);
        if (ServerPlayNetworking.canSend(p, PersonaOf.ID)) ServerPlayNetworking.send(p, m);
    }

    /** Opens one of the screens (see Open) for them. */
    public static void open(ServerPlayerEntity p, String what) {
        Sheet s = of(p);
        if (s == null && !what.equals("creator")) {
            p.sendMessage(Text.literal("You're not playing a character: /kata character new"), true);
            return;
        }
        if (what.equals("creator") && book(p).sheets.size() >= MOST) {
            full(p);
            return;
        }
        if (!ServerPlayNetworking.canSend(p, Open.ID)) return;
        if (!what.equals("till")) Wardrobe.opened(p, what);
        ServerPlayNetworking.send(p, new Open(what, s == null ? "" : json(s.persona), s == null ? List.of() : new ArrayList<>(s.owned), Money.of(p)));
    }

    private static void full(ServerPlayerEntity p) {
        p.sendMessage(Text.literal("You have " + MOST + " characters already: /kata character remove <number>"), false);
    }

    // ---- asked for by a screen ----

    private static void act(ServerPlayerEntity p, String what, String arg) {
        Sheet s = of(p);
        switch (what) {
            case "make" -> {
                Persona q = read(arg);
                Book b = book(p);
                if (q == null || q.name.isEmpty() || !Wardrobe.in(p, "creator")) return;
                if (b.sheets.size() >= MOST) {
                    full(p);
                    return;
                }
                Wardrobe.left(p); // (one to a visit)
                Sheet n = new Sheet();
                q.having.clear(); // (that's the story's to give)
                // (only what a new one may start in: the rest is bought)
                q.wearing.values().removeIf(v -> !starter(garment(v)));
                n.persona = q;
                n.owned.addAll(q.wearing.values());
                b.sheets.add(n);
                b.playing = b.sheets.size() - 1;
                changed(p);
                for (var c : MADE) c.accept(p);
            }
            case "edit" -> {
                Persona q = read(arg);
                if (q == null || s == null || q.name.isEmpty() || !Wardrobe.in(p, "edit")) return;
                q.wearing.values().removeIf(v -> !s.owned.contains(v));
                q.having.clear();
                q.having.putAll(s.persona.having);
                s.persona = q;
                changed(p);
            }
            case "wear" -> {
                int e = arg.indexOf('=');
                if (s == null || e < 0 || !Wardrobe.in(p, "wardrobe") && !Wardrobe.in(p, "shop")) return;
                Slot slot;
                try {
                    slot = Slot.valueOf(arg.substring(0, e));
                } catch (IllegalArgumentException x) {
                    return;
                }
                String v = arg.substring(e + 1);
                if (v.isEmpty()) s.persona.wearing.remove(slot);
                else if (s.owned.contains(v) && garment(v) != null && garment(v).slot() == slot) s.persona.wearing.put(slot, v);
                else return;
                changed(p);
            }
            case "buy" -> Wardrobe.buy(p, s, arg);
            default -> { }
        }
    }

    /** What somebody new may be dressed in for nothing: what's tagged "starter". */
    public static boolean starter(Garment g) {
        return g != null && g.tags().contains("starter");
    }

    // ---- /kata character ----

    private static int say(ServerCommandSource s, String text) {
        s.sendFeedback(() -> Text.literal(text), false);
        return 1;
    }

    private static int pick(ServerCommandSource src, int n) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity p = src.getPlayerOrThrow();
        Book b = book(p);
        if (n < 1 || n > b.sheets.size()) return say(src, "There's no character " + n);
        b.playing = n - 1;
        changed(p);
        return say(src, "Playing " + b.sheets.get(n - 1).persona.name);
    }

    static void register() {
        PayloadTypeRegistry.playS2C().register(PersonaOf.ID, PersonaOf.CODEC);
        PayloadTypeRegistry.playS2C().register(Open.ID, Open.CODEC);
        PayloadTypeRegistry.playC2S().register(Act.ID, Act.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Act.ID, (m, ctx) -> act(ctx.player(), m.what(), m.arg()));
        ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> show(h.player));
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> BOOKS.remove(h.player.getUuid()));
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> show(now));
        EntityTrackingEvents.START_TRACKING.register((e, to) -> {
            if (!(e instanceof ServerPlayerEntity p)) return;
            Sheet s = of(p);
            if (ServerPlayNetworking.canSend(to, PersonaOf.ID)) ServerPlayNetworking.send(to, new PersonaOf(p.getId(), s == null ? "" : json(s.persona)));
        });
        CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(CommandManager.literal("kata").then(CommandManager.literal("character")
            .executes(c -> {
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                Book b = book(p);
                if (b.sheets.isEmpty()) {
                    open(p, "creator");
                    return 1;
                }
                StringBuilder t = new StringBuilder("Your characters:");
                for (int i = 0; i < b.sheets.size(); i++) t.append("\n  ").append(i + 1).append("  ").append(b.sheets.get(i).persona.name).append(i == b.playing ? "  (playing)" : "");
                return say(c.getSource(), t + "\n/kata character new, play <number>, edit, wardrobe, clear (back to yourself), remove <number>");
            })
            .then(CommandManager.literal("new").executes(c -> {
                open(c.getSource().getPlayerOrThrow(), "creator");
                return 1;
            }))
            .then(CommandManager.literal("edit").executes(c -> {
                open(c.getSource().getPlayerOrThrow(), "edit");
                return 1;
            }))
            .then(CommandManager.literal("wardrobe").executes(c -> {
                open(c.getSource().getPlayerOrThrow(), "wardrobe");
                return 1;
            }))
            .then(CommandManager.literal("shop").requires(s -> s.hasPermissionLevel(2)).executes(c -> {
                open(c.getSource().getPlayerOrThrow(), "shop");
                return 1;
            }))
            .then(CommandManager.literal("play").then(CommandManager.argument("number", IntegerArgumentType.integer(1, MOST)).executes(c -> pick(c.getSource(), IntegerArgumentType.getInteger(c, "number")))))
            .then(CommandManager.literal("clear").executes(c -> {
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                book(p).playing = -1;
                changed(p);
                return say(c.getSource(), "You're yourself again. Your characters are kept: /kata character");
            }))
            .then(CommandManager.literal("remove").then(CommandManager.argument("number", IntegerArgumentType.integer(1, MOST)).executes(c -> {
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                Book b = book(p);
                int n = IntegerArgumentType.getInteger(c, "number") - 1;
                if (n >= b.sheets.size()) return say(c.getSource(), "There's no character " + (n + 1));
                String name = b.sheets.remove(n).persona.name;
                b.playing = b.playing == n ? -1 : b.playing > n ? b.playing - 1 : b.playing;
                changed(p);
                return say(c.getSource(), name + " is gone for good");
            }))))));
    }
}
