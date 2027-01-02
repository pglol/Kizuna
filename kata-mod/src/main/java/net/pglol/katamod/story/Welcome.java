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
import net.pglol.katamod.Money;
import net.pglol.katamod.story.Meeting.Opt;
import net.pglol.katamod.story.Meeting.Way;
import net.pglol.katamod.story.Outing.Play;

import java.util.List;

/**
 * The rest of the first evening. Three older boys come by the park for their welcome fee, and it's settled: won or lost, they're gone (nobody
 * dies of it, and losing it goes on as well). Then everybody sits down on the sand for the real welcome party; and then it's home for dinner
 * (see Home). It's all the host's, as the walk is (see Outing): walk off in the middle and it's there again when they're back.
 */
final class Welcome {
    private Welcome() {}

    private static final Vec3d FROM = Cast.at(236.4, 5, 188), RING = Cast.at(245.5, 5, 157.4), LEADS = Cast.at(242.2, 5, 160.6), GATE = Cast.at(243.8, 5, 175.8), TURN = Cast.at(235.8, 5, 179), BY = Cast.at(238.5, 5, 172.2), PAST = Cast.at(238.5, 5, 167.5), ROUND = Cast.at(239.5, 5, 164.5); // (round the end of the slide, and between the octopus and the frame)
    private static final int COMING = 0, TALK = 1, FIGHT = 2, OVER = 3;
    /** How it ended, kept with the character: 1 they won, 2 they lost. */
    static final String END = "welcome.end";

    static final class Crash {
        Cast.Actor genji, doba, pin;
        int stage, since, paid;

        List<Cast.Actor> three() {
            return java.util.stream.Stream.of(genji, doba, pin).filter(java.util.Objects::nonNull).toList();
        }

        long up() {
            return three().stream().filter(a -> !a.body.out()).count();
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
        var spare = Fighting.spare;
        Fighting.spare = e -> of(e) != null || spare.test(e);
    }

    /** Whose evening it is, if they're in the middle of that fight. */
    private static Play of(LivingEntity e) {
        for (Play y : Outing.ON) {
            if (y.crash == null || y.crash.stage != FIGHT) continue;
            if (e instanceof ServerPlayerEntity p ? y.in.contains(p.getUuid()) && p.squaredDistanceTo(Outing.FIELD) < 30 * 30 : y.kaito != null && y.kaito.body == e || y.crash.three().stream().anyMatch(a -> a.body == e)) return y;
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

    // ---- the ones who want a welcome fee ----

    private static Cast.Actor tough(Play y, String name, int seed, int skin, float height, int look, float health, double dx, double dz) {
        Cast.Actor a = Outing.actor(y, name, seed, false, skin, height, "street", look, FROM.add(dx, 0, dz), 180);
        Dummy d = a.body;
        d.skill = 0;
        d.respawn = false;
        d.might = .7f;
        d.side = "welcome" + y.first;
        d.together = 2;
        d.ring = new Box(Outing.SAND.add(0, -2, 0), Outing.SAND_END.add(0, 8, 0));
        var hp = d.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (hp != null) hp.setBaseValue(health);
        d.setHealth(health);
        return a;
    }

    private static void come(Play y, ServerPlayerEntity c) {
        Crash k = y.crash = new Crash();
        y.done.remove("uh");
        float more = 1 + .35f * (Outing.here(y).size() - 1); // (more of you, more of a fight in them)
        k.genji = tough(y, "Genji", 71, 1, .62f, Looks.of(1, Looks.SWEPT, 4, 0, Looks.BOMBER, Looks.RED), 26 * more, 0, 0);
        k.doba = tough(y, "Doba", 73, 2, .78f, Looks.of(2, Looks.SHAVED, 0, 0, Looks.TRACKSUIT, Looks.INK), 26 * more, -.8, 1.6);
        k.pin = tough(y, "Pin", 79, 0, .4f, Looks.of(0, Looks.SPIKY, 5, 0, Looks.HOODIE, Looks.SLATE), 16 * more, 0, 3.2);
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
                    if (k.genji.body.squaredDistanceTo(LEADS) < 11 * 11 && y.once("uh")) Outing.say(y, y.riku, "Aw, man. Not them.");
                    return;
                }
                k.stage = TALK;
                y.still = true;
                for (Cast.Actor a : k.three()) a.watch(c);
                for (Cast.Actor a : List.of(y.riku, y.nao, y.taiga, y.sota, y.kaito, y.mei)) a.watch(k.genji.body);
                if (y.ball != null) { // (it rolls his way, and he puts a foot on it)
                    y.holds = null;
                    y.yours = null;
                    Outing.go(y, Outing.foot(k.genji), .4, 0);
                }
                Outing.frame(y, k.genji, 30);
                Outing.say(y, k.genji, "Yo. Fresh face.");
                y.in(56, () -> Outing.say(y, k.genji, "New kids pay the welcome fee. Two thousand."));
                y.in(84, () -> {
                    if (y.crash != k) return;
                    Outing.ask(y, k.genji, c, "genji", "fee", 20 * 10, () -> fight(y, k),
                        new Opt("Come get it, then.", Way.BOLD, 1, "Heh. Say less."),
                        new Opt("Bro, we're playing ball.", Way.WARM, 0, "And now you're paying ball."),
                        new Opt("(Just stare.)", Way.COOL, 1, "...What're you looking at? Huh?"),
                        new Opt("(Pay him.)", Way.COOL, -1, "See? Easy. Ball's mine too."));
                });
            }
            case FIGHT -> {
                if (t % 30 == 0) for (Cast.Actor a : k.three()) if (!a.body.out() && a.body.foe() == null) a.body.engage(c, 20 * 90);
                // (what would've finished any of them may only have left them on their last legs)
                for (Cast.Actor a : k.three()) if (!a.body.out() && a.body.getHealth() <= 1.1f) beaten(y, a.body, a.body.foe());
                if (k.stage == FIGHT && c.getHealth() <= 1.1f) beaten(y, c, null);
            }
            default -> { }
        }
    }

    private static void fight(Play y, Crash k) {
        ServerPlayerEntity c = Outing.chief(y);
        if (y.crash != k || k.stage != TALK || c == null) return;
        if (Meeting.said(c, "genji", "fee") == 4) k.paid = Money.pay(c, 2000);
        Outing.say(y, y.kaito, k.paid > 0 ? "Nah. Give it back." : "Oi. Only I get to be rude to them.");
        y.kaito.dash(Outing.on(c.getPos().add(Outing.FIELD.subtract(c.getPos()).multiply(1, 0, 1).normalize().multiply(1.6))), 0, 0);
        y.riku.dash(Cast.at(240.8, 5, 155), -30, 0);
        y.nao.dash(Cast.at(242.2, 5, 153.8), -20, 4);
        y.taiga.dash(Cast.at(243.8, 5, 153.4), 0, 8);
        y.sota.dash(Cast.at(241.6, 5, 153.2), -20, 2);
        y.mei.busy = Dummy.PHONE;
        y.in(30, () -> {
            ServerPlayerEntity p = Outing.chief(y);
            if (y.crash != k || p == null) return;
            k.stage = FIGHT;
            k.since = y.age;
            y.kaito.fights = true;
            y.kaito.body.setInvulnerable(false);
            y.kaito.body.skill = 0;
            y.kaito.body.befriend(p);
            for (Cast.Actor a : k.three()) {
                a.fights = true;
                a.body.setInvulnerable(false);
            }
            k.pin.body.engage(y.kaito.body, 20 * 90);
            y.kaito.body.engage(k.pin.body, 20 * 90);
            k.genji.body.engage(p, 20 * 90);
            k.doba.body.engage(p, 20 * 90);
            KataCore.LOG.info("[welcome] {} and Kaito against the three of them{}", p.getName().getString(), k.paid > 0 ? ", " + k.paid + " down" : "");
        });
        y.in(20 * 7, () -> {
            if (y.crash == k && k.stage == FIGHT) Outing.say(y, y.sota, "GET HIM! THE TALL ONE! NO, THE OTHER TALL ONE!");
        });
        y.in(20 * 15, () -> {
            if (y.crash == k && k.stage == FIGHT) Outing.say(y, y.mei, "I'm filming. Look cooler.");
        });
    }

    private static void beaten(Play y, LivingEntity e, Entity by) {
        Crash k = y.crash;
        if (k == null || k.stage != FIGHT) return;
        ServerPlayerEntity c = Outing.chief(y);
        if (e == y.kaito.body) e.setHealth(8);
        else if (e instanceof ServerPlayerEntity p) {
            p.setHealth(Math.max(4, p.getMaxHealth() * (p == c ? .25f : .4f)));
            if (p == c) over(y, c, false);
        } else if (e instanceof Dummy d && !d.out()) {
            if (d == k.genji.body && by == y.kaito.body) { // (he's yours)
                d.setHealth(5);
                return;
            }
            Vec3d way = by == null ? Vec3d.fromPolar(0, d.getYaw() + 180) : d.getPos().subtract(by.getPos()).multiply(1, 0, 1);
            way = way.lengthSquared() < 1e-3 ? new Vec3d(1, 0, 0) : way.normalize();
            Grapple.letGo(d);
            Fighting.settle(d);
            Fighting.knockdown(d, way.multiply(.45).add(0, .22, 0));
            d.setHealth(1);
            d.out(true, true);
            d.through(true);
            KataCore.LOG.info("[welcome] {} is down, {} left", d.getName().getString(), k.up());
            if (k.up() == 0 && c != null) over(y, c, true);
        }
    }

    /** Everybody leaves off. */
    private static void stop(Play y) {
        if (y.kaito != null) {
            y.kaito.fights = false;
            y.kaito.body.befriend(null);
            y.kaito.body.calm();
            y.kaito.body.setHealth(y.kaito.body.getMaxHealth());
            y.kaito.body.setInvulnerable(true);
            y.kaito.go(Outing.on(y.kaito.body.getPos()), y.kaito.body.getYaw(), 0); // (where he was off to before it's long past)
        }
        if (y.mei != null) y.mei.busy = 0;
        if (y.crash != null) for (Cast.Actor a : y.crash.three()) {
            a.fights = false;
            a.body.calm();
            a.body.setInvulnerable(true);
        }
        y.still = false;
        if (y.ball != null && y.riku != null) y.holds = y.riku;
    }

    private static void over(Play y, ServerPlayerEntity c, boolean won) {
        Crash k = y.crash;
        k.stage = OVER;
        stop(y);
        y.still = true;
        Story.set(c, END, won ? 1 : 2);
        KataCore.LOG.info("[welcome] {} {}", c.getName().getString(), won ? "won" : "lost");
        for (Cast.Actor a : k.three()) a.watch(c);
        if (won) {
            y.in(30, () -> Outing.say(y, y.mei, "Got all of it. Genji, say hi to your mum."));
            y.in(70, () -> k.three().forEach(a -> {
                a.body.out(false, false);
                a.body.through(false);
                a.body.setHealth(a.body.getMaxHealth());
            }));
            y.in(120, () -> Outing.say(y, k.genji, "Tch... You stayed standing. Huh."));
        } else {
            y.in(24, () -> Outing.say(y, k.genji, "Stay down. You did good, for real."));
            y.in(80, () -> Outing.say(y, y.mei, "Hey, Genji? You're live. Forty people watching."));
            y.in(130, () -> {
                k.three().forEach(a -> {
                    a.body.out(false, false);
                    a.body.through(false);
                });
                Outing.say(y, k.genji, "...Delete that. Mei. MEI.");
            });
        }
        y.in(176, () -> {
            if (k.paid > 0) {
                ServerPlayerEntity p = Outing.chief(y);
                Outing.say(y, k.genji, "Here. Take your money. We're leaving.");
                if (p != null) Money.add(p, k.paid);
                k.paid = 0;
            } else Outing.say(y, k.genji, "Whatever. Not worth the bus fare.");
            int n = 0;
            for (Cast.Actor a : k.three()) {
                a.watch(null);
                a.go(List.of(ROUND, PAST, BY, GATE, TURN, FROM), 0, 6 + 18 * n++);
            }
        });
        y.in(236, () -> {
            ServerPlayerEntity p = Outing.chief(y);
            if (p == null) return;
            y.kaito.watch(p);
            y.kaito.go(Outing.on(p.getPos().add(y.kaito.body.getPos().subtract(p.getPos()).multiply(1, 0, 1).normalize().multiply(2.2))), 0, 0);
            Outing.frame(y, y.kaito, 30);
            Outing.say(y, y.kaito, won ? "You've done that before." : "You got up. Most don't.");
            y.in(22, () -> Outing.ask(y, y.kaito, p, "kaito", "fight", 20 * 9, () -> {
                    y.still = false;
                    Outing.on(Outing.chief(y), Story.CRASH, Story.PARTY);
                },
                won ? new Opt("Couple times.", Way.COOL, 2, "...Yeah. Same.") : new Opt("Barely.", Way.COOL, 2, "Barely counts."),
                new Opt("Thanks for stepping in.", Way.WARM, 2, "I didn't. I was standing there already."),
                new Opt("You were kinda slow.", Way.BOLD, 1, "Tch. Next time I'm holding your coat."),
                new Opt("You good?", Way.WARM, 2, "I'm fine. Quit looking.")));
        });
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
        Outing.say(y, y.riku, "Okay so that was NOT the welcome party.");
        y.in(56, () -> Outing.say(y, y.sota, "THIS is! Surprise!"));
        y.in(104, () -> Outing.say(y, y.taiga, "I got juice. It's warm. My bad."));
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
