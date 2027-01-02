package net.pglol.katamod.story;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.pglol.kata.KataCore;
import net.pglol.katamod.Characters;
import net.pglol.katamod.KataMod;
import net.pglol.katamod.Money;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static net.minecraft.server.command.CommandManager.literal;

/**
 * The quests there are, and how far a character's own story has got in each (kept with the character, see Characters.Sheet.story).
 * Somebody with no character has no story: nothing's kept for them, and nothing here minds.
 */
public final class Story {
    private Story() {}

    /** The opening, by step: 0 not begun, 1 the dream, 2 waking up in the car, 3 inside with the box in, 4 headphones on, 5 nearly at the park, 6 met who's there, 7 Genji comes by, 8 the welcome party, 9 home for dinner. */
    public static final String OPENING = "opening";
    public static final int DREAM = 1, WAKING = 2, HOME = 3, WORN = 4, PARK = 5, MET = 6, CRASH = 7, PARTY = 8, BACK = 9;

    /** Told when somebody begins a quest, gets to another step of it, or is done with it (step: the one they're at now). */
    public interface Heard {
        void quest(ServerPlayerEntity p, Quest q, int step);
    }

    public static final List<Heard> STARTED = new ArrayList<>(), ADVANCED = new ArrayList<>(), FINISHED = new ArrayList<>();
    private static final Map<String, Quest> QUESTS = new LinkedHashMap<>();

    /** One more quest there is. */
    public static Quest add(Quest q) {
        QUESTS.put(q.id(), q);
        return q;
    }

    public static Quest quest(String id) {
        return QUESTS.get(id);
    }

    /** What there is to do now, for the client to say quietly (an empty objective: nothing). */
    public record Now(String title, String objective, boolean high) implements CustomPayload {
        public static final Id<Now> ID = new Id<>(Identifier.of(KataMod.ID, "story_now"));
        public static final PacketCodec<RegistryByteBuf, Now> CODEC = PacketCodec.of((v, b) -> {
            b.writeString(v.title);
            b.writeString(v.objective);
            b.writeBoolean(v.high);
        }, b -> new Now(b.readString(), b.readString(), b.readBoolean()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** You -> server: the log, please. */
    public record Ask() implements CustomPayload {
        public static final Id<Ask> ID = new Id<>(Identifier.of(KataMod.ID, "story_ask"));
        public static final PacketCodec<RegistryByteBuf, Ask> CODEC = PacketCodec.unit(new Ask());

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** One quest in the log: what they wrote about each thing that's done, and what there is to do now (empty: it's all done). */
    public record Entry(String title, String about, boolean high, List<String> notes, String now, String prize) { }

    /** Server -> you: everything in the log. host: whose story it is, if it's your party's host's ("": your own). */
    public record Log(String host, List<Entry> quests, List<Meeting.Known> people) implements CustomPayload {
        public static final Id<Log> ID = new Id<>(Identifier.of(KataMod.ID, "story_log"));
        public static final PacketCodec<RegistryByteBuf, Log> CODEC = PacketCodec.of((v, b) -> {
            b.writeString(v.host);
            b.writeCollection(v.quests, (x, e) -> {
                x.writeString(e.title);
                x.writeString(e.about);
                x.writeBoolean(e.high);
                x.writeCollection(e.notes, (y, s) -> y.writeString(s));
                x.writeString(e.now);
                x.writeString(e.prize);
            });
            b.writeCollection(v.people, (x, k) -> {
                x.writeString(k.name());
                x.writeString(k.about());
                x.writeInt(k.with());
            });
        }, b -> new Log(b.readString(), b.readCollection(ArrayList::new, x -> new Entry(x.readString(), x.readString(), x.readBoolean(), x.readCollection(ArrayList::new, y -> y.readString()), x.readString(), x.readString())),
            b.readCollection(ArrayList::new, x -> new Meeting.Known(x.readString(), x.readString(), x.readInt()))));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Server -> you: that one's done, and what it got you. */
    public record Done(String title, String prize) implements CustomPayload {
        public static final Id<Done> ID = new Id<>(Identifier.of(KataMod.ID, "story_done"));
        public static final PacketCodec<RegistryByteBuf, Done> CODEC = PacketCodec.of((v, b) -> {
            b.writeString(v.title);
            b.writeString(v.prize);
        }, b -> new Done(b.readString(), b.readString()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    private static String prize(Quest.Reward r) {
        List<String> l = new ArrayList<>();
        if (r.yen() > 0) l.add("\u00a5" + String.format(java.util.Locale.ROOT, "%,d", r.yen()));
        for (String s : r.clothes()) {
            var g = net.pglol.katamod.wear.Rail.of(s.split(":")[0]);
            if (g != null) l.add(g.name());
        }
        return String.join("  +  ", l);
    }

    private static Log log(ServerPlayerEntity p) {
        ServerPlayerEntity of = lead(p);
        List<Entry> l = new ArrayList<>();
        for (Quest q : QUESTS.values()) {
            int at = at(of, q.id());
            if (at < 1) continue;
            List<String> notes = new ArrayList<>();
            for (int i = 1; i < Math.min(at, q.over()); i++) notes.add(q.step(i).note());
            l.add(new Entry(q.title(), q.about(), q.impact() == Quest.Impact.HIGH, notes, at >= q.over() ? "" : q.step(at).objective().isEmpty() ? "..." : q.step(at).objective(), prize(q.reward())));
        }
        return new Log(of == p ? "" : of.getGameProfile().getName(), l, Meeting.known(of));
    }

    // ---- how far ----

    public static int at(ServerPlayerEntity p, String what) {
        Characters.Sheet s = Characters.of(p);
        return s == null ? 0 : s.story(what);
    }

    /**
     * Whose story it is that's going on round them: their party's host's, once both are moved in (the dream and the car are everybody's own);
     * else theirs. What's theirs is kept as it was, and there again when they're on their own.
     */
    public static ServerPlayerEntity lead(ServerPlayerEntity p) {
        ServerPlayerEntity h = net.pglol.katamod.Party.head(p);
        return h != p && at(h, OPENING) >= HOME && at(p, OPENING) >= HOME ? h : p;
    }

    /** How far the story round them has got. */
    public static int seen(ServerPlayerEntity p, String what) {
        return at(lead(p), what);
    }

    /** To that step. Of a quest, whoever's listening hears of it (and past its last step, it's done). */
    public static void set(ServerPlayerEntity p, String what, int step) {
        Characters.Sheet s = Characters.of(p);
        if (s == null) return;
        int was = s.story(what);
        if (was == step) return;
        s.story.put(what, step);
        Characters.kept(p);
        Quest q = QUESTS.get(what);
        if (q == null) return;
        KataCore.LOG.info("Story: {} is at step {} of {} (was {})", s.persona.name, step, what, was);
        if (step >= q.over()) {
            if (was < q.over()) {
                reward(p, s, q.reward());
                for (Heard h : FINISHED) h.quest(p, q, step);
            }
        } else if (step > 0) for (Heard h : was == 0 ? STARTED : ADVANCED) h.quest(p, q, step);
        tell(p);
    }

    public static boolean done(ServerPlayerEntity p, String id) {
        Quest q = QUESTS.get(id);
        return q != null && at(p, id) >= q.over();
    }

    /** Could they begin it: not begun yet, and everything it needs done. */
    public static boolean open(ServerPlayerEntity p, String id) {
        Quest q = QUESTS.get(id);
        return q != null && Characters.of(p) != null && at(p, id) == 0 && q.needs().stream().allMatch(n -> done(p, n));
    }

    /** True if it's begun. */
    public static boolean start(ServerPlayerEntity p, String id) {
        if (!open(p, id)) return false;
        set(p, id, 1);
        return true;
    }

    /** On to the next step (after the last: done). */
    public static void advance(ServerPlayerEntity p, String id) {
        Quest q = QUESTS.get(id);
        int at = at(p, id);
        if (q != null && at > 0 && at < q.over()) set(p, id, at + 1);
    }

    public static void finish(ServerPlayerEntity p, String id) {
        Quest q = QUESTS.get(id);
        if (q != null && at(p, id) > 0) set(p, id, q.over());
    }

    private static void reward(ServerPlayerEntity p, Characters.Sheet s, Quest.Reward r) {
        if (r.yen() > 0) Money.add(p, r.yen());
        if (s.owned.addAll(r.clothes())) Characters.changed(p);
    }

    /** What they're in the middle of: the story itself before anything small. */
    public static Quest present(ServerPlayerEntity p) {
        Quest small = null;
        for (Quest q : QUESTS.values()) {
            int at = at(p, q.id());
            if (at < 1 || at >= q.over()) continue;
            if (q.impact() == Quest.Impact.HIGH) return q;
            if (small == null) small = q;
        }
        return small;
    }

    public static void tell(ServerPlayerEntity p) {
        if (!ServerPlayNetworking.canSend(p, Now.ID)) return;
        Now n = now(p);
        LAST.put(p.getUuid(), n);
        ServerPlayNetworking.send(p, n);
    }

    private static final Map<java.util.UUID, Now> LAST = new java.util.HashMap<>();

    private static Now now(ServerPlayerEntity p) {
        ServerPlayerEntity of = lead(p);
        Quest q = present(of);
        return q == null ? new Now("", "", false) : new Now(q.title(), q.step(at(of, q.id())).objective(), q.impact() == Quest.Impact.HIGH);
    }

    /** A party made or left, its host getting on with things: whoever that's different for now hears of it. */
    private static void tick(net.minecraft.server.MinecraftServer s) {
        if (s.getTicks() % 10 == 6) for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) if (!now(p).equals(LAST.get(p.getUuid()))) tell(p);
    }

    private static int say(ServerCommandSource s, String what) {
        s.sendFeedback(() -> Text.literal(what), false);
        return 1;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(Now.ID, Now.CODEC);
        PayloadTypeRegistry.playS2C().register(Log.ID, Log.CODEC);
        PayloadTypeRegistry.playS2C().register(Done.ID, Done.CODEC);
        PayloadTypeRegistry.playC2S().register(Ask.ID, Ask.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Ask.ID, (m, ctx) -> {
            if (ServerPlayNetworking.canSend(ctx.player(), Log.ID)) ServerPlayNetworking.send(ctx.player(), log(ctx.player()));
        });
        add(new Quest(OPENING, "Welcome Party", "New town. Nobody knows me here. Keeping it that way. ...Probably.", Quest.Impact.HIGH, List.of(
            new Quest.Step("dream", "", "Got jumped in my own dream. Rude."),
            new Quest.Step("waking", "Carry your box in", "New house. I carried one box. Basically did everything."),
            new Quest.Step("home", "Grab your headphones from your room", "Headphones on. World off."),
            new Quest.Step("worn", "Go see what this town's about", "The lady across the road already knew my whole life. Wild."),
            new Quest.Step("park", "See who's at the park", "Kids with a ball. One of them hates me. Cool."),
            new Quest.Step("met", "Stick around at the park", "Stayed for one more round. It was four more rounds."),
            new Quest.Step("crash", "See what Genji wants", "Some guy came to impress Nao. I ended up in it. He's not that bad. His teacher is."),
            new Quest.Step("party", "Sit down with everyone", "Sat in the dirt with warm juice. Best party I've been to. Not telling them."),
            new Quest.Step("back", "Get home for dinner", "Mum saw the state of me. Dad slipped me cash. We're good.")), List.of(), new Quest.Reward(2000, List.of("st_varsity:0"))));
        FINISHED.add((p, q, step) -> {
            if (ServerPlayNetworking.canSend(p, Done.ID)) ServerPlayNetworking.send(p, new Done(q.title(), prize(q.reward())));
        });
        Dream.register();
        Waking.register();
        Outing.register();
        Characters.MADE.add(Dream::begin);
        Characters.CHANGED.add(Story::tell);
        ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> tell(h.player));
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> LAST.remove(h.player.getUuid()));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(Story::tick);
        CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(literal("kata").then(literal("story").requires(s -> s.hasPermissionLevel(2))
            .executes(c -> {
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                StringBuilder t = new StringBuilder(Characters.of(p) == null ? "No character: nothing of a story is kept." : "The story so far:");
                for (Quest q : QUESTS.values()) t.append("\n  ").append(q.title()).append(" (").append(q.id()).append(", ").append(q.impact()).append("): ").append(done(p, q.id()) ? "done" : at(p, q.id()) + " of " + q.steps().size());
                return say(c.getSource(), t.toString());
            })
            .then(literal("dream").executes(c -> {
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                Dream.stop(p);
                Dream.begin(p);
                return 1;
            }).then(literal("fight").executes(c -> {
                Dream.skip(c.getSource().getPlayerOrThrow(), false);
                return 1;
            })).then(literal("lost").executes(c -> {
                Dream.lose(c.getSource().getPlayerOrThrow());
                return 1;
            })).then(literal("alldown").requires(s -> s.hasPermissionLevel(2)).executes(c -> { // (to look at: every one of theirs put down at once)
                Dream.allDown(c.getSource().getPlayerOrThrow());
                return 1;
            })).then(literal("ending").executes(c -> {
                Dream.skip(c.getSource().getPlayerOrThrow(), true);
                return 1;
            })))
            .then(literal("waking").executes(c -> {
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                Dream.stop(p);
                Dream.dark(p);
                set(p, OPENING, WAKING);
                Waking.begin(p);
                return 1;
            }))
            .then(literal("step").then(net.minecraft.server.command.CommandManager.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 10)).executes(c -> { // (to look at: straight to there)
                set(c.getSource().getPlayerOrThrow(), OPENING, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "n"));
                return 1;
            })))
            .then(literal("walk").executes(c -> { // (from the box being in)
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                Dream.stop(p);
                Waking.stop(p);
                set(p, OPENING, HOME);
                net.pglol.katamod.Cast.bring(p, Waking.DOOR.add(0, 0, 2), 0, 10);
                return 1;
            }))
            .then(literal("stop").executes(c -> say(c.getSource(), Dream.stop(c.getSource().getPlayerOrThrow()) ? "Out of the dream." : Waking.stop(c.getSource().getPlayerOrThrow()) ? "Left it there." : "There's nothing going on to stop.")))
            .then(literal("reset").executes(c -> {
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                Dream.stop(p);
                Characters.Sheet s = Characters.of(p);
                if (s != null) {
                    s.story.clear();
                    Characters.kept(p);
                }
                tell(p);
                return say(c.getSource(), "The story's back at its beginning.");
            })))));
    }
}
