package net.pglol.katamod.story;

import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.pglol.kata.KataCore;
import net.pglol.katamod.Cast;
import net.pglol.katamod.Characters;
import net.pglol.katamod.Spoken;
import net.pglol.katamod.Talk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Meeting people, and what's said. The first time, they're introduced (their name, and a few words of who they are); what you answer is
 * kept with the character (Characters.Sheet.story), for the story to turn on later:
 *
 *  - "met.nao": you've met. "said.nao.ball": which of the answers you gave (1 on).
 *  - "way.warm", "way.cool", "way.bold": what sort of person you've been about it, one more each time. "with.nao": how you stand with them.
 */
public final class Meeting {
    private Meeting() {}

    /** The kinds of thing there are to say: friendly; quiet, keeping it to yourself; or with a bit of an edge. */
    public enum Way { WARM, COOL, BOLD }

    /** Something you might say back. In brackets, it's something you do. They answer with `reply` (empty: nothing), and it's worth this much to them. */
    public record Opt(String label, Way way, int likes, String reply) { }

    private record Who(String name, String about) { }

    private static final Map<String, Who> PEOPLE = new LinkedHashMap<>();

    static {
        PEOPLE.put("kanda", new Who("Mrs. Kanda", "Across the road. Knows everyone."));
        PEOPLE.put("riku", new Who("Riku", "Always one short of a team."));
        PEOPLE.put("nao", new Who("Nao", "Plays like there's a crowd watching."));
        PEOPLE.put("sota", new Who("Sota", "The smallest, and the loudest."));
        PEOPLE.put("taiga", new Who("Taiga", "Big feet. Says sorry a lot."));
        PEOPLE.put("kaito", new Who("Kaito", "Was here first."));
        PEOPLE.put("mum", new Who("", ""));
        PEOPLE.put("dad", new Who("", ""));
        PEOPLE.put("mei", new Who("Mei", "Says what she's thinking."));
    }

    public static boolean met(ServerPlayerEntity p, String who) {
        return Story.at(p, "met." + who) > 0;
    }

    /** Which answer they gave, from 1 (0: never asked; -1: said nothing). */
    public static int said(ServerPlayerEntity p, String who, String about) {
        return Story.at(p, "said." + who + "." + about);
    }

    /** How they stand with somebody. */
    public static int with(ServerPlayerEntity p, String who) {
        return Story.at(p, "with." + who);
    }

    private static void more(ServerPlayerEntity p, String what, int by) {
        if (by != 0) Story.set(p, what, Story.at(p, what) + by);
    }

    /** The name they go by in the story. */
    private static String name(ServerPlayerEntity p) {
        Characters.Sheet s = Characters.of(p);
        return s == null || s.persona.name.isBlank() ? p.getName().getString() : s.persona.name;
    }

    /** To everyone who's in on it, near enough to hear. */
    private static void aloud(List<ServerPlayerEntity> all, Entity by, String who, String what) {
        for (ServerPlayerEntity q : all) if (q.squaredDistanceTo(by) < 26 * 26) Spoken.as(q, by, who, what);
    }

    /** A first meeting and nothing to answer: kept for whose walk it is, and everybody near is told who it is. */
    static void meet(ServerPlayerEntity p, String who, Entity body, List<ServerPlayerEntity> all) {
        if (met(p, who)) return;
        Who w = PEOPLE.get(who);
        meet(p, who, body);
        if (!w.name.isEmpty()) for (ServerPlayerEntity q : all) if (q != p && q.squaredDistanceTo(body) < 20 * 20) Talk.soft(q, body, w.name, w.about, List.of(), 20 * 5, i -> { });
    }

    private static void meet(ServerPlayerEntity p, String who, Entity body) {
        if (met(p, who)) return;
        Story.set(p, "met." + who, 1);
        Who w = PEOPLE.get(who);
        if (w.name.isEmpty()) return; // (they've met)
        Talk.soft(p, body, w.name, w.about, List.of(), 20 * 5, i -> { });
    }

    /**
     * Somebody's said something to you, and you could say something back while you go on with what you're doing. `all`: who else hears it.
     * `then` always comes, with what they've to say to it (null: nothing was said).
     */
    static void ask(ServerPlayerEntity p, String who, Entity body, String about, int ticks, List<ServerPlayerEntity> all, Consumer<Opt> then, Opt... opts) {
        boolean first = !met(p, who);
        Who w = PEOPLE.get(who);
        if (first) Story.set(p, "met." + who, 1);
        List<String> labels = new ArrayList<>();
        for (Opt o : opts) labels.add(o.label);
        Talk.soft(p, body, first ? w.name : "", first ? w.about : "", labels, ticks, i -> {
            keep(p, who, about, i < 0 ? null : opts[i], i);
            if (i >= 0 && !opts[i].label.startsWith("(")) aloud(all, p, name(p), opts[i].label);
            then.accept(i < 0 ? null : opts[i]);
        });
    }

    private static void keep(ServerPlayerEntity p, String who, String about, Opt o, int i) {
        Story.set(p, "said." + who + "." + about, i < 0 ? -1 : i + 1);
        if (o == null) return;
        more(p, "way." + o.way.name().toLowerCase(), 1);
        more(p, "with." + who, o.likes);
        KataCore.LOG.info("[talk] {} to {} ({}): {}", p.getName().getString(), who, about, o.label);
    }

    // ---- stopped to talk to (right-click) ----

    private static Talk.Choice topic(String who, String about, Opt o, int i, Talk.Line next) {
        return new Talk.Choice(o.label, p -> {
            if (said(p, who, about) == 0) keep(p, who, about, o, i);
            return new Talk.Line(o.reply, next == null ? new Talk.Choice[] {bye()} : next.choices());
        });
    }

    private static Talk.Choice bye() {
        return new Talk.Choice("See you.", p -> null);
    }

    /** A line of theirs, and things to say to it; each has an answer, and then that's that. */
    private static Talk.Line chat(String who, String about, String line, Opt... opts) {
        List<Talk.Choice> l = new ArrayList<>();
        for (int i = 0; i < opts.length; i++) l.add(topic(who, about, opts[i], i, null));
        l.add(bye());
        return new Talk.Line(line, l.toArray(Talk.Choice[]::new));
    }

    /** Somebody with a name, there to be talked to. */
    public static void talks(Cast.Actor a, String who) {
        a.talks(p -> {
            ServerPlayerEntity of = Story.lead(p);
            if (of == p) meet(p, who, a.body);
            return line(of, who);
        });
    }

    /** What they've got to say to somebody, by what's gone between them. */
    private static Talk.Line line(ServerPlayerEntity p, String who) {
        int w = with(p, who);
        boolean met = Story.at(p, Story.OPENING) >= Story.MET;
        return switch (who) {
            case "kanda" -> chat(who, "town", said(p, who, "welcome") == 1 ? "My polite new neighbour. What can I tell you?" : "Settling in, are you? Ask away, I've been here forty years.",
                new Opt("What's good around here?", Way.WARM, 1, "The bath house, when your legs ache. And the noodle counter down by the bars, but not too late, mind."),
                new Opt("Anywhere I should stay out of?", Way.COOL, 0, "Nowhere by day. At night, if a street's gone quiet, take another one."),
                new Opt("Who lives round here?", Way.WARM, 1, "Oh, everyone! And none of them water their plants."));
            case "riku" -> chat(who, "place", !met ? "Come on, we're one short!" : w >= 2 ? "There they are! Good timing." : "Hey. You playing?",
                new Opt("Are you here every day?", Way.WARM, 1, "Every day after school. If it rains we stand under the slide and argue."),
                new Opt("What's with those two?", Way.COOL, 0, "Kaito and Mei? They used to play. Ask them why they stopped. Actually, don't."),
                new Opt("I'd beat all four of you.", Way.BOLD, 1, "Ha! Get in line behind Nao."));
            case "nao" -> chat(who, "game", said(p, who, "ball") == 1 ? "Okay, show-off. What is it?" : "You've got a decent touch, you know.",
                new Opt("Teach me that kick?", Way.WARM, 2, "Lock your ankle and look where it's going, not at the ball. That's all it is. That and two years."),
                new Opt("You're the good one, aren't you?", Way.WARM, 1, "I'm the one who practises. Same thing, in the end."),
                new Opt("You're not that good.", Way.BOLD, 1, "Ha! Say that again when you've got the ball off me."));
            case "sota" -> chat(who, "age", "Did you see it? Did you see my kick?",
                new Opt("Best one yet.", Way.WARM, 2, "I KNEW it! Riku! They said best one yet!"),
                new Opt("I was looking the other way.", Way.COOL, -1, "Aww. Okay, watch the next one. Really watch."),
                new Opt("Do a harder one.", Way.BOLD, 1, "Harder? HARDER? Stand back."));
            case "taiga" -> chat(who, "sorry", "Oh, sorry. Am I in your way?",
                new Opt("Not at all.", Way.WARM, 1, "Oh. Good. Sorry. I mean, good."),
                new Opt("You kick hard.", Way.WARM, 2, "I broke a window once. I still write to them."),
                new Opt("Stop saying sorry.", Way.BOLD, 1, "Sor... right. Okay."));
            case "kaito" -> chat(who, "trouble", w >= 2 ? "You again. Fine. What?" : "What do you want?",
                new Opt("Just saying hello.", Way.WARM, 1, "You've said it."),
                new Opt("Nothing. Just standing here.", Way.COOL, 2, "...Hm. Free country."),
                new Opt("Do you own this park?", Way.BOLD, w < 0 ? -1 : 1, "I was here before the swings were. So, nearly."));
            case "mei" -> chat(who, "honest", w >= 2 ? "You're less boring than you look." : "Are you lost?",
                new Opt("I like your jacket.", Way.WARM, 1, "Everybody does. You can stay."),
                new Opt("I live here now.", Way.COOL, 1, "I know. Everybody knows. It's a small street."),
                new Opt("Are you always like this?", Way.BOLD, 2, "Ha. Yes. Ask anyone."));
            case "mum" -> chat(who, "day", met ? "There you are! Did you meet anybody?" : "How's the room? Your dad carried that desk up twice.",
                met ? new Opt("Some kids at the park.", Way.WARM, 1, "Oh, good. Oh, I'm so glad. Bring them round!") : new Opt("It's great. Thanks, Mum.", Way.WARM, 1, "Good. Then it was worth his back."),
                met ? new Opt("Not really.", Way.COOL, 0, "Give it a week. It's always a week.") : new Opt("It's fine.", Way.COOL, 0, "Fine, they say. I'll take fine."),
                new Opt("When's dinner?", Way.BOLD, 0, "Seven. Same as the last house."));
            case "dad" -> chat(who, "day", met ? "So? What's it like out there?" : "Mind the boxes. I know where everything is. Roughly.",
                met ? new Opt("Good. Loud. I like it.", Way.WARM, 1, "Ha! That's what I said about your mother.") : new Opt("Need a hand?", Way.WARM, 2, "You've done yours. Go on out, have a look about."),
                met ? new Opt("It's not home yet.", Way.COOL, 1, "No. It takes a bit. It'll get there without you noticing.") : new Opt("Are we staying this time?", Way.COOL, 1, "That's the plan. I mean it, this time."),
                new Opt("You've got box on your face.", Way.BOLD, 1, "That's called hard work."));
            default -> null;
        };
    }
}
