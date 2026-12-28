package net.pglol.kata;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fighting several at once, the same for a player and an NPC. Outnumbered, everything done well builds
 * flow: a strike landed (more on someone new than on the same one again), a counter, a parry, a strike
 * slipped. Flow is what carries you: the more of it, the further a strike takes you across to the next of
 * them, and it gives breath back. Being hit costs some of it, not all; a few seconds of nothing, and it's gone.
 *
 * Full, the next heavy that lands is the breaker: it goes through whoever it hits and into everyone round
 * them. And badly hurt with several on you, the first strike met or slipped is the turn: they're thrown off
 * you, your breath is back, and flow with it. Once a fight.
 */
public final class Flow {
    private Flow() {}

    /** Flow at which the breaker's ready, and what a turn gives. */
    public static final int FULL = 8, TURNED = 6;
    /** How long it lasts with nothing done (ticks); how long before another turn. */
    private static final int LASTS = 80, AGAIN = 20 * 60;
    private static final double ABOUT = 10;

    private static final class State {
        final LivingEntity who;
        int n, until, last = -1, turnedAt = -AGAIN, carriedTo;

        State(LivingEntity who) {
            this.who = who;
        }
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
    /** Players who've struck each body lately: victim, striker, when (an NPC's foe says it for itself). */
    private static final Map<UUID, Map<Integer, Integer>> STRUCK = new HashMap<>();

    public static int count(LivingEntity e) {
        State s = STATES.get(e.getUuid());
        return s == null ? 0 : s.n;
    }

    /** How far a strike can carry them across to someone (centre to centre). */
    public static double reach(int flow) {
        return Math.min(5, 3.7 + 0.17 * flow);
    }

    /** Going across to the next of them, or well into their flow: a light doesn't stop them (they still feel it). */
    static boolean carried(LivingEntity e) {
        State s = STATES.get(e.getUuid());
        return s != null && s.carriedTo >= now(e);
    }

    /** Set off across to one of them (see Fight.cross and Dummy.cross). */
    static void carry(LivingEntity e) {
        if (foes(e).size() >= 2) of(e).carriedTo = now(e) + 9;
    }

    /** Is this one fighting them (not a friend of theirs, not someone passing by)? */
    static boolean against(LivingEntity e, Entity o) {
        if (o == e || !(o instanceof LivingEntity l) || !l.isAlive() || o.isSpectator()) return false;
        if (e instanceof Dummy d && d.friendly(l)) return false;
        if (o instanceof Dummy d) return !d.friendly(e) && d.foe() == e;
        if (o instanceof PlayerEntity) {
            Integer at = STRUCK.getOrDefault(e.getUuid(), Map.of()).get(o.getId());
            return at != null && now(e) - at < 160;
        }
        return false;
    }

    /** Everyone close who's on them. */
    static List<LivingEntity> foes(LivingEntity e) {
        return e.getWorld().getEntitiesByClass(LivingEntity.class, e.getBoundingBox().expand(ABOUT, 4, ABOUT), o -> against(e, o));
    }

    private static int now(LivingEntity e) {
        return e.getServer() == null ? 0 : e.getServer().getTicks();
    }

    private static State of(LivingEntity e) {
        State s = STATES.get(e.getUuid());
        if (s == null || s.who != e) STATES.put(e.getUuid(), s = new State(e));
        return s;
    }

    private static void set(State s, int n) {
        n = Math.max(0, Math.min(FULL, n));
        if (n == s.n) return;
        if (n > s.n) Fighting.setPoise(s.who, Math.min(1, Fighting.poise(s.who) + 0.03f * (n - s.n)));
        s.n = n;
        Fighting.relayAround(s.who, KataNet.FLOW, n);
    }

    /** A strike of theirs landed. True if it was the breaker. */
    static boolean landed(LivingEntity by, LivingEntity t, Fighting.Move m, float power, boolean counter, Vec3d look) {
        if (by.getWorld().isClient) return false;
        int now = now(by);
        if (by instanceof PlayerEntity) STRUCK.computeIfAbsent(t.getUuid(), k -> new HashMap<>()).put(by.getId(), now);
        // Struck: some of theirs goes, more to a heavy.
        State hurt = STATES.get(t.getUuid());
        if (hurt != null && hurt.n > 0) set(hurt, hurt.n - (m.heavy() ? Math.max(1, hurt.n / 2) : hurt.n > 2 ? Math.max(1, hurt.n / 4) : 0));
        State s = of(by);
        if (s.n == 0 && foes(by).size() < 2) return false;
        s.until = now + LASTS;
        if (s.n >= FULL && m.heavy() && power >= 0.4f && m.from() != Fighting.From.AIR) {
            breaker(by, t, look);
            set(s, 2);
            s.last = t.getId();
            return true;
        }
        set(s, s.n + (t.getId() != s.last ? 2 : 1) + (counter ? 1 : 0));
        s.last = t.getId();
        if (s.n >= 3) s.carriedTo = now + 7;
        return false;
    }

    /** A strike at them met (a parry) or slipped. */
    static void defended(LivingEntity e, Entity by) {
        if (e.getWorld().isClient) return;
        State s = of(e);
        int now = now(e);
        List<LivingEntity> on = foes(e);
        if (s.n == 0 && on.size() < 2) return;
        s.until = now + LASTS;
        s.carriedTo = now + 7;
        if (on.size() >= 2 && e.getHealth() < e.getMaxHealth() * 0.45f && now - s.turnedAt >= AGAIN) {
            s.turnedAt = now;
            turn(e, on);
            set(s, Math.max(TURNED, s.n + 2));
        } else set(s, s.n + 2);
    }

    private record Later(int at, Runnable what) { }
    private static final List<Later> LATER = new java.util.ArrayList<>();

    /** Somebody sent flying: whoever of theirs is standing in the way goes down under them, as they get there. */
    static void bowl(LivingEntity by, LivingEntity t, Vec3d look, int stop) {
        Vec3d way = new Vec3d(look.x, 0, look.z).normalize();
        for (LivingEntity o : foes(by)) {
            if (o == t || o instanceof Dummy d && d.down() > 0) continue;
            Vec3d to = o.getPos().subtract(t.getPos()).multiply(1, 0, 1);
            double d = to.length();
            if (d > 4.5 || d > 0.6 && to.dotProduct(way) / d < 0.72) continue;
            LATER.add(new Later(now(by) + stop + 1 + (int) Math.round(d * 1.6), () -> {
                if (o.isAlive()) Fighting.knockdown(o, way.multiply(0.55).add(0, 0.28, 0), 0.6, 0.32);
            }));
        }
    }

    /** The turn: thrown off them, all at once, and it's their fight now. */
    private static void turn(LivingEntity e, List<LivingEntity> on) {
        Fighting.setPoise(e, 1);
        Fighting.relayAround(e, KataNet.TURN, 0);
        for (LivingEntity o : on) {
            if (o.distanceTo(e) > 4.2 || o instanceof Dummy d && d.down() > 0) continue;
            if (o.distanceTo(e) < 2.8) Fighting.knockdown(o, away(e, o).multiply(0.62).add(0, 0.32, 0), 0.7, 0.36);
            else {
                Fighting.stagger(o, 22);
                Fighting.slide(o, away(e, o), 2.2);
            }
        }
        e.getWorld().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1f, 0.55f);
    }

    /** Through whoever it hit, and into everyone round them: those close by off their feet, the rest rocked back. */
    private static void breaker(LivingEntity by, LivingEntity t, Vec3d look) {
        Fighting.relayAround(by, KataNet.BREAK, t.getId());
        for (LivingEntity o : foes(by)) {
            if (o == t || o instanceof Dummy d && d.down() > 0) continue;
            double far = Math.min(o.distanceTo(t), o.distanceTo(by));
            if (far > 6) continue;
            Vec3d out = away(by, o).multiply(0.75).add(new Vec3d(look.x, 0, look.z).multiply(0.35));
            if (far < 4.4) Fighting.knockdown(o, out.multiply(0.8).add(0, 0.36, 0), 0.85, 0.4);
            else {
                Fighting.stagger(o, 20);
                Fighting.slide(o, out, 2.4);
            }
        }
        by.getWorld().playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.5f, 1.5f);
    }

    private static Vec3d away(LivingEntity from, LivingEntity o) {
        Vec3d d = o.getPos().subtract(from.getPos()).multiply(1, 0, 1);
        return d.lengthSquared() < 1e-4 ? Vec3d.fromPolar(0, from.getYaw()) : d.normalize();
    }

    static void tick(MinecraftServer server) {
        if (!LATER.isEmpty()) {
            List<Later> due = LATER.stream().filter(l -> l.at <= server.getTicks()).toList();
            LATER.removeAll(due);
            due.forEach(l -> l.what.run());
        }
        int now = server.getTicks();
        for (Iterator<State> it = STATES.values().iterator(); it.hasNext(); ) {
            State s = it.next();
            boolean gone = s.who.isRemoved() || !s.who.isAlive();
            if (s.n > 0 && (gone || now > s.until || now % 10 == 0 && foes(s.who).isEmpty())) set(s, 0);
            if (gone || s.n == 0 && now > s.carriedTo && now - s.turnedAt > AGAIN && now > s.until) it.remove();
        }
        if (now % 200 == 0) STRUCK.values().removeIf(m -> {
            m.values().removeIf(at -> now - at > 160);
            return m.isEmpty();
        });
    }

    static void clear() {
        STATES.clear();
        STRUCK.clear();
    }
}
