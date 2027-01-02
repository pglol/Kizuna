package net.pglol.katamod.story;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Dummy;
import net.pglol.kata.Fighting;
import net.pglol.kata.Grapple;
import net.pglol.kata.KataCore;
import net.pglol.kata.Looks;
import net.pglol.katamod.Cast;
import net.pglol.katamod.story.Meeting.Opt;
import net.pglol.katamod.story.Meeting.Way;
import net.pglol.katamod.story.Outing.Play;

import java.util.List;

/**
 * The rest of the first evening. Genji comes by the park with his two friends, to talk to Nao, whom he likes. He used to play here. He's no
 * bully: he wants to look good in front of her, and he's been taught by somebody who tells him never to hold back on anyone. It comes to one
 * clean round with you, or to him showing off on his own friend, and then his teacher wants him for a job. What's done and said is kept, for
 * the threads that come of it (END, and said.genji.meet, .round, .stop, .teacher). Nobody dies of it, and losing goes on as well. Then everybody sits down on the sand for the real welcome party; and then it's home for dinner
 * (see Home). It's all the host's, as the walk is (see Outing): walk off in the middle and it's there again when they're back.
 */
final class Welcome {
    private Welcome() {}

    private static final Vec3d FROM = Cast.at(236.4, 5, 188), RING = Cast.at(245.5, 5, 157.4), LEADS = Cast.at(242.2, 5, 160.6), GATE = Cast.at(243.8, 5, 175.8), TURN = Cast.at(235.8, 5, 179), BY = Cast.at(238.5, 5, 172.2), PAST = Cast.at(238.5, 5, 167.5), ROUND = Cast.at(239.5, 5, 164.5); // (round the end of the slide, and between the octopus and the frame)
    private static final int COMING = 0, TALK = 1, FIGHT = 2, AFTER = 3, OVER = 4;
    /** How it ended, kept with the character: 1 they won the round, 2 they lost it, 3 there wasn't one. */
    static final String END = "welcome.end";

    static final class Crash {
        Cast.Actor genji, doba, pin;
        int stage, since;
        boolean hard;

        List<Cast.Actor> three() {
            return java.util.stream.Stream.of(genji, doba, pin).filter(java.util.Objects::nonNull).toList();
        }
    }

    static void register() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, amount) -> {
            Play y = of(e);
            if (y == null) return true;
            e.setHealth(1);
            beaten(y, e, src.getAttacker());
            return false;
        });
        // (one against one: nobody else's blows count, on either of them)
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, amount) -> {
            Play y = of(e);
            if (y == null || !(src.getAttacker() instanceof LivingEntity by) || by == e) return true;
            ServerPlayerEntity c = Outing.chief(y);
            return e == c ? by == y.crash.genji.body : e != y.crash.genji.body || by == c;
        });
        var spare = Fighting.spare;
        Fighting.spare = e -> of(e) != null || spare.test(e);
    }

    /** Whose evening it is, if they're in the middle of that fight. */
    private static Play of(LivingEntity e) {
        for (Play y : Outing.ON) {
            if (y.crash == null || y.crash.stage != FIGHT) continue;
            if (e instanceof ServerPlayerEntity p ? y.in.contains(p.getUuid()) && p.squaredDistanceTo(Outing.FIELD) < 30 * 30 : y.crash.genji != null && y.crash.genji.body == e) return y;
        }
        return null;
    }

    static void tick(Play y) {
        ServerPlayerEntity c = Outing.chief(y);
        if (c == null || y.riku == null) return;
        int at = Story.at(c, Story.OPENING);
        double far = c.getPos().distanceTo(Outing.FIELD);
        if (y.crash != null && y.crash.stage < OVER && (far > 34 || at != Story.CRASH)) { // (walked off on it: it'll keep)
            stop(y);
            y.crash.three().forEach(Cast.Actor::gone);
            y.crash = null;
        }
        if (at == Story.MET && y.done.contains("met") && far < 14) {
            if (y.stayed++ > 20 * 11 && y.holds != null) Story.set(c, Story.OPENING, Story.CRASH);
        } else if (at == Story.CRASH) {
            if (y.crash != null) crash(y, c);
            else if (far < 15 && y.riku.there()) come(y, c);
        } else if (at == Story.PARTY && far < 26) ring(y, c);
        else if (at > Story.PARTY && y.crash == null) y.still = false;
        if (y.crash != null && y.crash.stage == OVER) y.crash.three().stream().filter(a -> a.there() && a.body.getPos().squaredDistanceTo(FROM) < 9).toList().forEach(a -> {
            a.gone();
            if (a == y.crash.genji) y.crash.genji = null;
            else if (a == y.crash.doba) y.crash.doba = null;
            else y.crash.pin = null;
        });
        if (y.crash != null && y.crash.stage == OVER && y.crash.three().isEmpty() && at != Story.CRASH) y.crash = null;
    }

    // ---- Genji, and the two who talked him into it ----

    private static Cast.Actor tough(Play y, String name, int seed, int skin, float height, int look, float health, double dx, double dz) {
        Cast.Actor a = Outing.actor(y, name, seed, false, skin, height, "street", look, FROM.add(dx, 0, dz), 180);
        Dummy d = a.body;
        d.skill = 1;
        d.respawn = false;
        d.might = .7f;
        d.side = "welcome" + y.first;
        d.ring = new Box(Outing.SAND.add(0, -2, 0), Outing.SAND_END.add(0, 8, 0));
        var hp = d.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (hp != null) hp.setBaseValue(health);
        d.setHealth(health);
        return a;
    }

    private static void come(Play y, ServerPlayerEntity c) {
        Crash k = y.crash = new Crash();
        y.done.remove("uh");
        k.genji = tough(y, "Genji", 71, 1, .62f, Looks.of(1, Looks.SWEPT, 4, 0, Looks.BOMBER, Looks.RED), 36, 0, 0);
        k.doba = tough(y, "Doba", 73, 2, .78f, Looks.of(2, Looks.SHAVED, 0, 0, Looks.TRACKSUIT, Looks.INK), 30, -.8, 1.6);
        k.pin = tough(y, "Pin", 79, 0, .4f, Looks.of(0, Looks.SPIKY, 5, 0, Looks.HOODIE, Looks.SLATE), 30, 0, 3.2);
        k.genji.go(List.of(TURN, GATE, BY, PAST, ROUND, LEADS), 180, 0);
        k.doba.go(List.of(TURN, GATE, BY, PAST, ROUND, LEADS.add(-1.9, 0, .7)), 180, 16);
        k.pin.go(List.of(TURN, GATE, BY, PAST, ROUND, LEADS.add(1.8, 0, .8)), 180, 32);
        k.since = y.age;
        KataCore.LOG.info("[welcome] they're on their way to {}", c.getName().getString());
    }

    private static void crash(Play y, ServerPlayerEntity c) {
        Crash k = y.crash;
        int t = y.age - k.since;
        switch (k.stage) {
            case COMING -> {
                if (k.genji.body.squaredDistanceTo(LEADS) > 1.5 && t < 20 * 25) {
                    if (k.genji.body.squaredDistanceTo(LEADS) < 11 * 11 && y.once("uh")) {
                        Outing.say(y, y.riku, "Oh no. He did his hair.");
                        then(y, k, 40, () -> Outing.say(y, y.nao, "...Be nice."));
                    }
                    return;
                }
                k.stage = TALK;
                y.still = true;
                for (Cast.Actor a : List.of(k.genji, k.doba, k.pin)) a.watch(y.nao.body);
                for (Cast.Actor a : List.of(y.riku, y.nao, y.taiga, y.sota, y.kaito, y.mei)) a.watch(k.genji.body);
                if (y.ball != null) {
                    y.holds = null;
                    y.yours = null;
                    Outing.go(y, Outing.foot(y.nao), .4, 0);
                }
                hello(y, k);
            }
            case FIGHT -> {
                if (t % 30 == 0 && k.genji.body.foe() == null) k.genji.body.engage(c, 20 * 90);
                if (!k.hard && k.genji.body.getHealth() < k.genji.body.getMaxHealth() * .5f) hard(y, k);
                // (what would've finished either of them may only have left them on their last legs)
                if (k.genji.body.getHealth() <= 1.1f) beaten(y, k.genji.body, c);
                else if (c.getHealth() <= 1.1f) beaten(y, c, k.genji.body);
            }
            default -> { }
        }
    }

    /** In a bit, if it's still going on. */
    private static void then(Play y, Crash k, int ticks, Runnable what) {
        y.in(ticks, () -> {
            if (y.crash == k && Outing.chief(y) != null) what.run();
        });
    }

    /** It's her he's come to talk to. It doesn't come out how he practised it. */
    private static void hello(Play y, Crash k) {
        Outing.frame(y, k.genji, 30);
        Outing.say(y, k.genji, "Hey, Nao.");
        then(y, k, 40, () -> Outing.say(y, y.nao, "Hey, Genji."));
        then(y, k, 80, () -> Outing.say(y, k.genji, "...Hey."));
        then(y, k, 122, () -> Outing.say(y, k.doba, "Psst. Say the thing."));
        then(y, k, 166, () -> Outing.say(y, k.genji, "So I, uh. I train now. Like, a lot."));
        then(y, k, 222, () -> Outing.say(y, k.pin, "He broke a DOOR!"));
        then(y, k, 262, () -> {
            k.genji.watch(k.pin.body);
            Outing.say(y, k.genji, "Pin.");
        });
        then(y, k, 300, () -> {
            k.genji.watch(y.nao.body);
            Outing.act(y, y.nao.body, "thumb", Outing.chief(y));
            Outing.say(y, y.nao, "Cool. We found our fifth, by the way. They're actually good.");
        });
        then(y, k, 366, () -> {
            ServerPlayerEntity c = Outing.chief(y);
            for (Cast.Actor a : k.three()) a.watch(c);
            Outing.say(y, k.genji, "...Who, this one?");
            then(y, k, 24, () -> Outing.ask(y, k.genji, c, "genji", "meet", 20 * 11, () -> round(y, k),
                new Opt("Heard about the door. Respect.", Way.WARM, 2, "Yeah? ...Yeah. It was a big door."),
                new Opt("You practice that on the way here?", Way.BOLD, -1, "What? No. ...Who told you that?"),
                new Opt("Play with us. We need bodies.", Way.WARM, 1, "I don't really... do that anymore."),
                new Opt("(Nod at him.)", Way.COOL, 1, "...Okay. Quiet. I can work with quiet.")));
        });
    }

    private static void round(Play y, Crash k) {
        then(y, k, 10, () -> Outing.say(y, k.genji, "Nao says you're good. Show me. One round. Clean."));
        then(y, k, 40, () -> {
            ServerPlayerEntity c = Outing.chief(y);
            Outing.ask(y, k.genji, c, "genji", "round", 20 * 11, () -> {
                int said = Meeting.said(c, "genji", "round");
                if (said == 1 || said == 2) fight(y, k);
                else show(y, k);
            },
                new Opt("Bet. One round.", Way.BOLD, 1, "Say less."),
                new Opt("Loser buys juice.", Way.WARM, 2, "Deal. ...I've got like two hundred yen."),
                new Opt("Nah. I'm good.", Way.COOL, 0, "No? That's cool. That's... Okay. Doba. C'mere."),
                new Opt("You don't gotta do all this for her.", Way.WARM, 1, "Lower your voice. Lower. Your. Voice. ...Doba! C'mere!"));
        });
    }

    /** One against one, and everybody else well out of it. */
    private static void fight(Play y, Crash k) {
        if (y.crash != k || k.stage != TALK) return;
        Outing.say(y, y.kaito, "Nobody jumps in. I mean it.");
        back(y, k, true);
        y.mei.busy = Dummy.PHONE;
        then(y, k, 34, () -> {
            ServerPlayerEntity p = Outing.chief(y);
            k.stage = FIGHT;
            k.since = y.age;
            k.genji.fights = true;
            k.genji.body.setInvulnerable(false);
            k.genji.body.engage(p, 20 * 90);
            KataCore.LOG.info("[welcome] {} and Genji, one round", p.getName().getString());
        });
        then(y, k, 20 * 7, () -> {
            if (k.stage == FIGHT) Outing.say(y, y.sota, "GET HIM! Wait. Who are we rooting for?!");
        });
        then(y, k, 20 * 14, () -> {
            if (k.stage == FIGHT) Outing.say(y, k.pin, "She's looking! Bro! She's LOOKING!");
        });
    }

    /** Out to the edges of the sand. */
    private static void back(Play y, Crash k, boolean doba) {
        Outing.go(y, Cast.at(240.2, 5, 153.4), .4, 0); // (the ball's out of it too)
        y.riku.dash(Cast.at(240.8, 5, 155), -30, 0);
        y.nao.dash(Cast.at(242.2, 5, 153.8), -20, 4);
        y.taiga.dash(Cast.at(243.8, 5, 153.4), 0, 8);
        y.sota.dash(Cast.at(241.6, 5, 153.2), -20, 2);
        y.kaito.go(Cast.at(252.4, 5, 157.6), 90, 0);
        y.mei.go(Cast.at(252.4, 5, 155.8), 80, 4);
        if (doba) k.doba.go(Cast.at(240, 5, 161), 180, 4);
        k.pin.go(Cast.at(241.6, 5, 161.4), 180, 8);
    }

    /** Half beaten, he stops going easy: it's how he's been taught. */
    private static void hard(Play y, Crash k) {
        k.hard = true;
        k.genji.body.might = 1.05f;
        Outing.say(y, k.genji, "Don't hold back. Not on anyone.");
        then(y, k, 50, () -> {
            if (k.stage == FIGHT) Outing.say(y, y.kaito, "...That's not him talking.");
        });
    }

    private static void beaten(Play y, LivingEntity e, Entity by) {
        Crash k = y.crash;
        ServerPlayerEntity c = Outing.chief(y);
        if (k == null || k.stage != FIGHT || c == null) return;
        if (e == c) {
            c.setHealth(Math.max(4, c.getMaxHealth() * .25f));
            over(y, k, c, 2);
        } else if (e == k.genji.body) {
            down(k.genji, by);
            over(y, k, c, 1);
        }
    }

    private static void down(Cast.Actor a, Entity by) {
        Dummy d = a.body;
        Vec3d way = by == null ? Vec3d.fromPolar(0, d.getYaw() + 180) : d.getPos().subtract(by.getPos()).multiply(1, 0, 1);
        way = way.lengthSquared() < 1e-3 ? new Vec3d(1, 0, 0) : way.normalize();
        Grapple.letGo(d);
        Fighting.settle(d);
        Fighting.knockdown(d, way.multiply(.45).add(0, .22, 0));
        d.setHealth(1);
        d.out(true, true);
        d.through(true);
    }

    private static void up(Cast.Actor a) {
        a.body.out(false, false);
        a.body.through(false);
        a.body.setHealth(a.body.getMaxHealth());
    }

    /** No round, then: he'll show her on Doba. Lightly. */
    private static void show(Play y, Crash k) {
        if (y.crash != k || k.stage != TALK) return;
        back(y, k, false);
        Vec3d he = Outing.FIELD.add(-.9, 0, .6), other = Outing.FIELD.add(1, 0, .6);
        k.genji.go(he, Outing.yaw(he, other), 0);
        k.doba.go(other, Outing.yaw(other, he), 0);
        then(y, k, 70, () -> {
            k.genji.watch(y.nao.body);
            Outing.say(y, k.genji, "Nao. Watch this. Light one, Doba.");
        });
        then(y, k, 124, () -> Outing.say(y, k.doba, "Light. Yeah?"));
        then(y, k, 156, () -> {
            k.doba.watch(k.genji.body);
            k.genji.watch(k.doba.body);
        });
        then(y, k, 168, () -> Outing.act(y, k.genji.body, "kick", k.doba.body));
        then(y, k, 173, () -> {
            down(k.doba, k.genji.body);
            KataCore.LOG.info("[welcome] Doba is down, and that wasn't a light one");
        });
        then(y, k, 212, () -> Outing.say(y, y.sota, "...Is he okay?"));
        then(y, k, 250, () -> {
            ServerPlayerEntity c = Outing.chief(y);
            Outing.say(y, k.genji, "He's fine. You don't hold back. That's the whole... He's fine.");
            then(y, k, 26, () -> Outing.ask(y, k.genji, c, "genji", "stop", 20 * 11, () -> over(y, k, Outing.chief(y), 3),
                new Opt("He's DOWN. Back up.", Way.BOLD, 2, "...I know. I know he's down."),
                new Opt("Go help your friend up.", Way.WARM, 2, "...Yeah. Yeah. Doba. Hey. C'mon."),
                new Opt("(Step in front of Doba.)", Way.COOL, 2, "...You'd do that? You don't even know him."),
                new Opt("Clean kick, though.", Way.BOLD, 1, "Right? ...Nobody else said that.")));
        });
    }

    /** Everybody leaves off. */
    private static void stop(Play y) {
        if (y.mei != null) y.mei.busy = 0;
        if (y.crash != null) for (Cast.Actor a : y.crash.three()) {
            a.fights = false;
            a.busy = 0;
            a.body.calm();
            a.body.setInvulnerable(true);
        }
        y.still = false;
        if (y.ball != null && y.riku != null) y.holds = y.riku;
    }

    private static void over(Play y, Crash k, ServerPlayerEntity c, int end) {
        if (y.crash != k || c == null || k.stage >= AFTER) return;
        k.stage = AFTER;
        stop(y);
        y.still = true;
        Outing.rest(y);
        Story.set(c, END, end);
        KataCore.LOG.info("[welcome] {}: {}", c.getName().getString(), end == 1 ? "won" : end == 2 ? "lost" : "no round");
        k.genji.go(Outing.on(k.genji.body.getPos()), k.genji.body.getYaw(), 0); // (where he was off to before it's long past)
        for (Cast.Actor a : k.three()) a.watch(c);
        if (end == 1) {
            then(y, k, 30, () -> Outing.say(y, y.nao, "Genji! You alive?"));
            then(y, k, 66, () -> up(k.genji));
            then(y, k, 96, () -> Outing.say(y, k.genji, "...You're real. Okay. You're actually real."));
            then(y, k, 158, () -> Outing.say(y, y.nao, "That was kinda cool. Both of you."));
            then(y, k, 212, () -> Outing.say(y, k.genji, "...She said both."));
            then(y, k, 262, () -> phone(y, k));
        } else if (end == 2) {
            then(y, k, 24, () -> Outing.say(y, y.nao, "Genji. They're down. STOP."));
            then(y, k, 70, () -> Outing.say(y, k.genji, "I wasn't gonna... He says you always finish it. That's just how he says it."));
            then(y, k, 150, () -> Outing.say(y, k.genji, "You kept getting up. For real. Respect."));
            then(y, k, 212, () -> phone(y, k));
        } else {
            then(y, k, 10, () -> up(k.doba));
            then(y, k, 44, () -> Outing.say(y, k.doba, "Ow. Dude. You said LIGHT."));
            then(y, k, 94, () -> Outing.say(y, k.genji, "I know what I said. ...My bad. For real."));
            then(y, k, 156, () -> phone(y, k));
        }
    }

    /** His teacher wants him. */
    private static void phone(Play y, Crash k) {
        k.genji.watch(null);
        k.genji.busy = Dummy.PHONE;
        Outing.frame(y, k.genji, 30);
        then(y, k, 24, () -> Outing.say(y, k.genji, "...It's him."));
        then(y, k, 66, () -> Outing.say(y, k.doba, "Your teacher? Again?"));
        then(y, k, 124, () -> {
            ServerPlayerEntity c = Outing.chief(y);
            k.genji.watch(c);
            Outing.say(y, k.genji, "He's got a job for me tonight. It's whatever.");
            then(y, k, 26, () -> Outing.ask(y, k.genji, c, "genji", "teacher", 20 * 12, () -> off(y, k),
                new Opt("What kind of teacher gives you jobs?", Way.COOL, 1, "The kind that made me strong. ...I think."),
                new Opt("Don't go.", Way.WARM, 2, "Ha. You don't know him. Nobody tells him no."),
                new Opt("Want backup?", Way.BOLD, 3, "Don't say stuff like that. I might say yes."),
                new Opt("Not my business.", Way.COOL, -1, "...Yeah. It's not.")));
        });
    }

    private static void off(Play y, Crash k) {
        then(y, k, 10, () -> {
            k.genji.busy = 0;
            k.genji.watch(y.nao.body);
            Outing.say(y, y.nao, "You could stay, you know. There's juice.");
        });
        then(y, k, 66, () -> Outing.say(y, k.genji, "...Save me one?"));
        then(y, k, 112, () -> {
            k.stage = OVER;
            Outing.act(y, y.nao.body, "wave", k.genji.body);
            int n = 0;
            for (Cast.Actor a : k.three()) {
                a.watch(null);
                a.go(List.of(ROUND, PAST, BY, GATE, TURN, FROM), 0, 6 + 18 * n++);
            }
        });
        y.in(150, () -> {
            if (k.pin != null) Outing.say(y, k.pin, "She said STAY! Bro! Why are we LEAVING?");
        });
        y.in(196, () -> {
            if (k.genji != null) Outing.say(y, k.genji, "Walk, Pin.");
        });
        y.in(236, () -> why(y));
    }

    /** What Kaito knows about it. */
    private static void why(Play y) {
        ServerPlayerEntity p = Outing.chief(y);
        if (p == null) return;
        y.kaito.watch(p);
        y.kaito.go(Outing.on(p.getPos().add(y.kaito.body.getPos().subtract(p.getPos()).multiply(1, 0, 1).normalize().multiply(2.2))), 0, 0);
        Outing.frame(y, y.kaito, 30);
        Outing.say(y, y.kaito, "He used to play here. Before that teacher.");
        y.in(26, () -> Outing.ask(y, y.kaito, p, "kaito", "genji", 20 * 10, () -> {
                y.still = false;
                Outing.on(Outing.chief(y), Story.CRASH, Story.PARTY);
            },
            new Opt("What happened?", Way.COOL, 1, "He wanted to be strong. Somebody told him how."),
            new Opt("He's alright.", Way.WARM, 2, "...Yeah. That's the annoying part."),
            new Opt("You miss him.", Way.BOLD, 2, "Shut up."),
            new Opt("He's gonna get hurt.", Way.WARM, 2, "I know.")));
    }

    // ---- the real one ----

    private static void ring(Play y, ServerPlayerEntity c) {
        if (y.crash != null && y.crash.stage < OVER) return;
        if (y.once("ring")) {
            y.still = true;
            Cast.Actor[] all = {y.riku, y.sota, y.nao, y.taiga, y.mei, y.kaito};
            double[][] at = {{-2.1, -.7}, {-1.2, -1.9}, {.3, -2.3}, {1.7, -1.7}, {2.5, -.4}, {3.3, 1}};
            for (int i = 0; i < all.length; i++) {
                Vec3d to = RING.add(at[i][0], 0, at[i][1]);
                all[i].busy = 0;
                all[i].watch(null);
                all[i].go(to, Outing.yaw(to, RING.add(0, 0, .8)), i * 5);
            }
            y.since = y.age;
            if (y.ball != null) Outing.go(y, RING.add(-2.9, 0, .6), .3, 0);
            y.in(14, () -> Outing.say(y, y.riku, "Yo! Get over here. Sit, sit."));
        }
        for (Cast.Actor a : List.of(y.riku, y.sota, y.nao, y.taiga, y.mei)) if (a.there() && a.busy == 0) a.busy = Dummy.FLOOR;
        if (!(y.nao.there() && y.riku.there()) || c.getPos().distanceTo(RING) > 4.5 || !y.once("toast")) return;
        for (Cast.Actor a : List.of(y.riku, y.sota, y.nao, y.taiga, y.mei, y.kaito)) a.watch(c);
        Outing.frame(y, y.nao, 30);
        Outing.say(y, y.riku, "Okay. So that was NOT the welcome party.");
        y.in(56, () -> Outing.say(y, y.sota, "THIS is! Surprise!"));
        y.in(104, () -> Outing.say(y, y.taiga, "I got juice. It's warm. My bad. One's for Genji."));
        y.in(160, () -> {
            ServerPlayerEntity p = Outing.chief(y);
            if (p == null) return;
            Outing.say(y, y.nao, "So what do we call you?");
            String own = Meeting.name(p);
            y.in(20, () -> Outing.ask(y, y.nao, p, "nao", "name", 20 * 12, () -> jacket(y),
                new Opt(own + ".", Way.WARM, 1, own + ". Yeah. Suits you."),
                new Opt("Number Two.", Way.COOL, 1, "Like the house? Ha! Kaito, you named them."),
                new Opt("Trouble.", Way.BOLD, 2, "After today? Approved.")));
        });
    }

    private static void jacket(Play y) {
        ServerPlayerEntity c = Outing.chief(y);
        if (c == null) return;
        Outing.say(y, y.kaito, "Welcome to the street, " + Meeting.call(c) + ". ...I'm not saying it twice.");
        y.in(84, () -> {
            ServerPlayerEntity p = Outing.chief(y);
            if (p == null) return;
            Outing.say(y, y.mei, "Left a jacket on your step. My brother's old one. Don't make it weird.");
            y.in(30, () -> Outing.ask(y, y.mei, p, "mei", "jacket", 20 * 10, () -> home(y),
                new Opt("For real? Thanks.", Way.WARM, 2, "It's a jacket. Breathe."),
                new Opt("I wasn't cold.", Way.COOL, 1, "Sure. Your teeth were just clapping."),
                new Opt("I'm gonna make it weird.", Way.BOLD, 2, "...Okay, that was funny. Don't tell anyone.")));
        });
    }

    private static void home(Play y) {
        Outing.say(y, y.nao, "It's nearly seven. Go eat. Text when you're home, dummy.");
        y.in(40, () -> {
            for (Cast.Actor a : List.of(y.riku, y.sota, y.nao, y.taiga, y.mei)) a.busy = 0;
            Outing.act(y, y.nao.body, "wave", Outing.chief(y));
            Outing.act(y, y.sota.body, "jump", Outing.chief(y));
            Outing.on(Outing.chief(y), Story.PARTY, Story.BACK);
            y.riku.go(Outing.home(y, y.riku), 20, 30);
            y.nao.go(Outing.home(y, y.nao), 60, 36);
            y.taiga.go(Outing.home(y, y.taiga), 0, 42);
            y.sota.go(Outing.home(y, y.sota), -90, 30);
            y.holds = y.riku;
            y.still = false;
        });
    }
}
