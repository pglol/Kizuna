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
        PEOPLE.put("kanda", new Who("Mrs. Kanda", "Across the road. Knows everything."));
        PEOPLE.put("riku", new Who("Riku", "Always one short of a team."));
        PEOPLE.put("nao", new Who("Nao", "Best foot on the street."));
        PEOPLE.put("sota", new Who("Sota", "Smallest. Loudest."));
        PEOPLE.put("taiga", new Who("Taiga", "Kicks hard. Sorry about it."));
        PEOPLE.put("kaito", new Who("Kaito", "Was here first."));
        PEOPLE.put("genji", new Who("Genji", "Trying really hard. Ask him about the door."));
        PEOPLE.put("mum", new Who("", ""));
        PEOPLE.put("dad", new Who("", ""));
        PEOPLE.put("mei", new Who("Mei", "Brutally honest. Always filming."));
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
    static String name(ServerPlayerEntity p) {
        Characters.Sheet s = Characters.of(p);
        return s == null || s.persona.name.isBlank() ? p.getName().getString() : s.persona.name;
    }

    /** What the kids on the street call them, since they were asked. */
    public static String call(ServerPlayerEntity p) {
        return switch (said(p, "nao", "name")) {
            case 2 -> "Number Two";
            case 3 -> "Trouble";
            default -> name(p);
        };
    }

    /** Everybody they know by name: who, what's known of them, and how they stand. */
    public record Known(String name, String about, int with) { }

    static List<Known> known(ServerPlayerEntity p) {
        List<Known> l = new ArrayList<>();
        for (var e : PEOPLE.entrySet()) if (!e.getValue().name.isEmpty() && met(p, e.getKey())) l.add(new Known(e.getValue().name, e.getValue().about, with(p, e.getKey())));
        return l;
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
    public static void ask(ServerPlayerEntity p, String who, Entity body, String about, int ticks, List<ServerPlayerEntity> all, Consumer<Opt> then, Opt... opts) {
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
        return new Talk.Choice("Later.", p -> null);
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
        int w = with(p, who), at = Story.at(p, Story.OPENING);
        int end = Story.at(p, Welcome.END);
        boolean met = at >= Story.MET, fought = at >= Story.PARTY;
        String you = call(p);
        return switch (who) {
            case "kanda" -> chat(who, "town", fought ? "I saw the Genji boy go by. He used to carry my shopping, you know." : said(p, who, "welcome") == 1 ? "My favourite neighbour. It's a short list." : "Bored already? Sit. I know things.",
                new Opt("What's good around here?", Way.WARM, 1, "The baths, when it hurts. The noodles, when you're sad. Both, usually."),
                new Opt("Where should I NOT go?", Way.COOL, 0, "If a street goes quiet at night, so do you. Other way."),
                new Opt("You ever get in fights?", Way.BOLD, 2, "I was worse at your age. Ask the fish man. Ask his nose."));
            case "riku" -> chat(who, "place", fought ? (end == 1 ? "Yo, " + you + "! Legend. Actual legend." : "Yo, " + you + "! You good?") : !met ? "C'mon, we're one short!" : w >= 2 ? "There they are! You good?" : "Yo. You playing or what?",
                new Opt("You guys here every day?", Way.WARM, 1, "Every day. Rain too. We just stand under the slide and argue."),
                new Opt("What's Kaito's problem?", Way.COOL, 0, fought ? "He likes you. That's what it looks like. I know." : "Him and Genji used to run this place. Then it was just him. Don't ask. I asked."),
                new Opt("I'd smoke all four of you.", Way.BOLD, 1, "Ha! Get in line. Nao's at the front of it."));
            case "nao" -> chat(who, "game", fought ? "Genji's juice is still in the fridge. I'm not saying anything. It's just there." : said(p, who, "ball") == 1 ? "What's up, ego?" : "Your touch is clean. Annoying, actually.",
                new Opt("Teach me that kick?", Way.WARM, 2, "Lock your ankle. Look where it's going. Then do it nine thousand times."),
                new Opt("You're the good one, huh.", Way.WARM, 1, "I'm the one who shows up. Same thing, later on."),
                new Opt("You're kinda mid.", Way.BOLD, 1, "Say it slower. With the ball. If you can get it."));
            case "sota" -> chat(who, "age", fought ? (end == 3 ? "Doba's okay! I checked! I gave him a sticker!" : "I TOLD everyone. I said you fought TEN guys.") : "Did you see it? Did you SEE it?",
                new Opt("Best one yet.", Way.WARM, 2, "I KNEW IT! Riku! Riku! They said best one yet!"),
                new Opt("I blinked.", Way.COOL, -1, "You BLINKED?! Okay. Okay. Again. Don't breathe."),
                new Opt("Do a harder one.", Way.BOLD, 1, "Harder? ...Stand back. Further. Further."));
            case "taiga" -> chat(who, "sorry", "Oh. My bad. Am I in the way?",
                new Opt("You're good.", Way.WARM, 1, "Oh. Cool. Sorry. I mean, cool."),
                new Opt("You kick crazy hard.", Way.WARM, 2, "Broke a window once. I still send them a card at New Year."),
                new Opt("Stop saying sorry.", Way.BOLD, 1, "Sor... right. Yeah. Sorry."));
            case "kaito" -> chat(who, "trouble", fought ? "..." + you + ". What." : w >= 2 ? "You again. Fine. What." : "What.",
                new Opt("Just saying hey.", Way.WARM, 1, "You said it."),
                new Opt("Nothing.", Way.COOL, 2, "...Good talk."),
                new Opt("You always this fun?", Way.BOLD, w < 0 ? -1 : 1, "This is me in a good mood."));
            case "mei" -> chat(who, "honest", fought ? (end == 3 ? "I filmed him. Then I deleted it. Don't make it a thing." : "Your video's at four thousand. You look okay in it. Okay.") : w >= 2 ? "You're less boring than you look." : "You lost?",
                new Opt("I like your jacket.", Way.WARM, 1, "I know. You can stay."),
                new Opt("I live here now.", Way.COOL, 1, "Everyone knows. It's four houses."),
                new Opt("You always this nice?", Way.BOLD, 2, "Ha. This is nice. Ask anyone."));
            case "mum" -> chat(who, "day", fought ? (end == 3 ? "You've got sand in your hair. Sit. There's rice." : "Let me see your face. ...Mm. Sit. There's rice.") : met ? "There you are. Did you meet anybody?" : "So? The room? Your dad carried that desk up twice.",
                met ? new Opt("Couple of idiots at the park.", Way.WARM, 1, "Oh, good. Bring your idiots round. I'll cook.") : new Opt("It's sick. Thanks, Mum.", Way.WARM, 1, "Sick is good? Sick is good. Okay."),
                met ? new Opt("Not really.", Way.COOL, 0, "It takes a week. It always takes a week.") : new Opt("It's whatever.", Way.COOL, 0, "I'll take 'whatever'. Last house was 'ugh'."),
                new Opt("What's for dinner?", Way.BOLD, 0, "What you get. Seven o'clock."));
            case "dad" -> chat(who, "day", fought ? (end == 3 ? "So you made some friends. Good. Don't tell them about my dancing." : "Your mum's mad. I'm supposed to be mad. ...Did you win?") : met ? "So? What's it like out there?" : "Careful of the boxes. I've got a system. Roughly.",
                met ? new Opt("Loud. I kinda like it.", Way.WARM, 1, "Ha. That's what I said about your mother.") : new Opt("Need a hand?", Way.WARM, 2, "You carried one box. You've earned the day. Go."),
                met ? new Opt("Doesn't feel like home.", Way.COOL, 1, "...No. It sneaks up on you. Give it time.") : new Opt("We staying this time?", Way.COOL, 1, "...Yeah. We're staying. That's on me."),
                new Opt("You've got tape on your face.", Way.BOLD, 1, "That's holding me together."));
            default -> null;
        };
    }
}
