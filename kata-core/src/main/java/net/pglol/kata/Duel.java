package net.pglol.kata;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The clash battle. Two heavies meet (or two people have gone blow for blow long enough), and the two of them lock up: rounds of three
 * blows, one of them throwing and the other getting out of the way. Each blow has a way it goes, and that's a movement key: the one throwing
 * has to press it to throw it true, the other to be out of its path. Whoever has all three when the other's missed at least two has won it,
 * and sends them flying; anything else is a stalemate, the sides change over, and the next round's quicker.
 */
public final class Duel {
    private Duel() {}

    /** The ways a blow can go (forward: high; left; back: low; right), as they're sent. */
    public static final int HIGH = 0, LEFT = 1, LOW = 2, RIGHT = 3;
    /** Ticks: locked together before the first blow of a round (of the first round), how long a press is waited for past its time (it has a
     *  way to come), from the word to the blow landing, the least there is between two blows, from the last blow to what comes of it, to the
     *  last one of all landing. */
    public static final int LOCK = 11, FIRST = 17, GRACE = 3, LANDS = 4, LEAST = 7, AFTER = 8, LAST = 8;
    public static final double GAP = 1.5;
    /** What a message is about. */
    public static final int ROUND = 0, BLOW = 1, WON = 2, OFF = 3;
    private static final int[] PACE = {16, 14, 12, 11, 10, 9, 8};
    private static final int MOST = 9, AGAIN = 20 * 14;

    public static int pace(int round) {
        return PACE[Math.min(round, PACE.length - 1)];
    }

    private static final class Scene {
        /** Throwing, and getting out of the way (this round). */
        LivingEntity by, on;
        Vec3d at;
        float yaw;
        int round, start, blow, idle;
        /** When the blow that's waited on was open to be pressed for, and when an NPC on either side will have made its mind up. */
        int open, byAt, onAt;
        final int[] keys = new int[3];
        /** What each has pressed, blow by blow: 0 nothing yet, 1 right, -1 wrong. */
        int[] byDid = new int[3], onDid = new int[3];
        int over = -1;
        LivingEntity won;
    }

    public static int lock(int round) {
        return round == 0 ? FIRST : LOCK;
    }

    private static final List<Scene> SCENES = new ArrayList<>();
    private static final Map<Integer, Integer> LET_BE = new HashMap<>();
    /** Every one goes this way (to look at it): 1 the first to throw wins, 2 the other, 3 nobody; 0 as it falls. */
    public static int forced;

    public static boolean on(LivingEntity e) {
        for (Scene s : SCENES) if (s.by == e || s.on == e) return true;
        return false;
    }

    private static boolean fit(LivingEntity e) {
        return e.isAlive() && e.isOnGround() && !e.isTouchingWater() && !e.hasVehicle() && !Finisher.busy(e) && !Grapple.busy(e) && !Pummel.giving(e) && !Pummel.under(e) && !Fighting.juggled(e)
            && !Meditation.untouchable(e) && (e instanceof ServerPlayerEntity p ? !p.isSpectator() && !Fighting.limp(p, 400) : e instanceof Dummy d && d.down() <= 0 && d.splatted() <= 0);
    }

    /** These two could, here, now. */
    static boolean can(LivingEntity a, LivingEntity b) {
        if (a == b || a.getServer() == null || a.getWorld() != b.getWorld() || !fit(a) || !fit(b)) return false;
        int now = a.getServer().getTicks();
        if (now < LET_BE.getOrDefault(a.getId(), 0) || now < LET_BE.getOrDefault(b.getId(), 0)) return false;
        return Math.abs(a.getY() - b.getY()) < 0.7 && a.squaredDistanceTo(b) < 3.6 * 3.6 && a.squaredDistanceTo(b) > 0.05;
    }

    /** Whether two blows meeting like this lock them up (n: how many in a row have met). */
    static boolean starts(LivingEntity a, LivingEntity b, boolean heavies, int n) {
        boolean player = a instanceof ServerPlayerEntity || b instanceof ServerPlayerEntity;
        float odds = heavies ? player ? 1 : 0.15f : player ? n >= 2 ? 0.2f : 0.15f : 0; // (lights meet all the time: now and then it comes to this)
        return a.getRandom().nextFloat() < odds && can(a, b);
    }

    /** Locked up: `by` throws first. */
    public static boolean begin(LivingEntity by, LivingEntity on) {
        if (by.getServer() == null) return false;
        Scene s = new Scene();
        s.by = by;
        s.on = on;
        Vec3d way = on.getPos().subtract(by.getPos()).multiply(1, 0, 1);
        way = way.lengthSquared() < 1e-4 ? Vec3d.fromPolar(0, by.getYaw()) : way.normalize();
        s.at = by.getPos().add(on.getPos()).multiply(0.5);
        s.yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        for (LivingEntity e : new LivingEntity[] {by, on}) {
            Fighting.settle(e);
            Meditation.combat(e);
            if (e instanceof Dummy d) d.staged();
        }
        SCENES.add(s);
        round(s);
        return true;
    }

    private static void round(Scene s) {
        s.start = s.by.getServer().getTicks();
        s.blow = 0;
        s.byDid = new int[3];
        s.onDid = new int[3];
        int packed = 0;
        for (int i = 0; i < 3; i++) {
            do s.keys[i] = s.by.getRandom().nextInt(4); while (i == 2 && s.keys[0] == s.keys[1] && s.keys[1] == s.keys[2]); // (never the same three times)
            packed |= s.keys[i] << i * 2;
        }
        open(s, s.start + lock(s.round));
        tell(s, ROUND, packed);
    }

    /** The next blow's there to be pressed for, as from `at`. */
    private static void open(Scene s, int at) {
        s.open = at;
        s.byAt = at + quick(s.by, s);
        s.onAt = at + quick(s.on, s);
    }

    /** How long an NPC takes over it: the better, the sooner. */
    private static int quick(LivingEntity e, Scene s) {
        float k = e instanceof Dummy d ? MathHelper.clamp(0.95f - 0.07f * d.skill, 0.4f, 0.95f) : 1;
        return Math.round(pace(s.round) * k * (0.6f + 0.4f * e.getRandom().nextFloat()));
    }

    /** KataNet.CLASH_KEY: the way they pressed (b), for this blow (a: the round, and which of the three). */
    static void press(ServerPlayerEntity p, int a, int way) {
        int i = a & 3;
        for (Scene s : SCENES) if ((s.by == p || s.on == p) && s.won == null) {
            if (i > 2 || i != s.blow || a >> 2 != s.round) return;
            if (p.getServer().getTicks() < s.open - 4) return;
            int[] did = s.by == p ? s.byDid : s.onDid;
            if (did[i] == 0) did[i] = way == s.keys[i] ? 1 : -1;
            return;
        }
    }

    /** An NPC's go at it: the better it is the oftener it's right, and it gets harder as it quickens. */
    private static boolean knack(LivingEntity e, Scene s) {
        if (!(e instanceof Dummy d)) return false;
        return d.getRandom().nextFloat() < MathHelper.clamp(0.6f + 0.075f * d.skill - 0.045f * s.round, 0.3f, 0.92f);
    }

    static void tick(MinecraftServer server) {
        int now = server.getTicks();
        for (Scene s : new ArrayList<>(SCENES)) {
            LivingEntity a = s.by, b = s.on;
            if (a.isRemoved() || b.isRemoved() || !a.isAlive() || !b.isAlive() || a.getWorld() != b.getWorld() || Grapple.busy(a) || Grapple.busy(b)
                || a.squaredDistanceTo(s.at) > 9 || b.squaredDistanceTo(s.at) > 9) {
                off(s);
                continue;
            }
            stand(a, s, -GAP / 2, s.yaw);
            stand(b, s, GAP / 2, s.yaw + 180);
            if (s.won != null) {
                if (now - s.over >= LAST) end(s);
                continue;
            }
            if (s.blow < 3) {
                // As soon as they've both made their minds up: the quicker they are, the quicker it goes.
                int been = now - s.open;
                boolean both = (a instanceof ServerPlayerEntity ? s.byDid[s.blow] != 0 : now >= s.byAt) && (b instanceof ServerPlayerEntity ? s.onDid[s.blow] != 0 : now >= s.onAt);
                if (been < pace(s.round) + GRACE && (!both || been < (s.blow == 0 ? 2 : LEAST))) continue;
                blow(s, s.blow++);
                open(s, now);
                continue;
            }
            if (now < s.open + AFTER) continue;
            settle(s, now);
        }
    }

    /** Kept where the scene has them (a player's own game does it for them: see client Duels). */
    private static void stand(LivingEntity e, Scene s, double along, float yaw) {
        e.fallDistance = 0;
        if (e instanceof ServerPlayerEntity) return;
        e.setYaw(yaw);
        e.setBodyYaw(yaw);
        e.setHeadYaw(yaw);
        Vec3d off = s.at.add(Vec3d.fromPolar(0, s.yaw).multiply(along)).subtract(e.getPos());
        e.setVelocity(off.x * 0.5, e.isOnGround() ? 0 : -0.1, off.z * 0.5);
    }

    private static void blow(Scene s, int i) {
        for (boolean first : new boolean[] {true, false}) {
            LivingEntity e = first ? s.by : s.on;
            int[] did = first ? s.byDid : s.onDid;
            if (did[i] == 0) did[i] = knack(e, s) ? 1 : -1;
            // (To look at: the one that's to win gets all of them, the other none; or both do.)
            if (forced == 3) did[i] = 1;
            else if (forced > 0) did[i] = first == (forced == 1) ? 1 : -1;
        }
        boolean hit = s.byDid[i] > 0, away = s.onDid[i] > 0;
        tell(s, BLOW, i | (hit ? 4 : 0) | (away ? 8 : 0));
        if (hit && !away) {
            LivingEntity by = s.by, on = s.on;
            float power = 0.022f * on.getMaxHealth();
            int part = s.keys[i] == LOW ? 1 : 0;
            LATER.add(new Later(on.getServer().getTicks() + LANDS, () -> hurt(s, by, on, power, part)));
        }
    }

    private record Later(int at, Runnable run) { }

    private static final List<Later> LATER = new ArrayList<>();

    private static void hurt(Scene s, LivingEntity by, LivingEntity on, float dmg, int part) {
        if (!SCENES.contains(s) || !on.isAlive()) return;
        Fighting.relayAround(on, KataNet.HIT, (part == 0 ? Fighting.Part.HEAD : Fighting.Part.TORSO).ordinal() | Fighting.Path.HOOK.ordinal() << 2);
        Finisher.deal(by, on, Math.min(dmg, on.getHealth() - 1)); // (nobody dies of the ones on the way)
        on.getWorld().playSound(null, on.getX(), on.getY() + 1.2, on.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.PLAYERS, 1, 0.85f + 0.2f * on.getRandom().nextFloat());
    }

    private static int count(int[] did) {
        int n = 0;
        for (int d : did) if (d > 0) n++;
        return n;
    }

    private static void settle(Scene s, int now) {
        int a = count(s.byDid), b = count(s.onDid);
        LivingEntity won = a == 3 && b <= 1 ? s.by : b == 3 && a <= 1 ? s.on : null;
        // It can't go on for ever: after so many of them, being the better at all is enough.
        if (won == null && s.round >= 5 && a != b) won = a > b ? s.by : s.on;
        s.idle = a == 0 && b == 0 ? s.idle + 1 : 0;
        if (won != null) {
            s.won = won;
            s.over = now;
            tell(s, WON, (won == s.by ? 1 : 0) | (won.getRandom().nextBoolean() ? 2 : 0));
            return;
        }
        if (s.round + 1 >= MOST || s.idle >= 2) { // neither of them will have it: they shove off each other
            Vec3d way = Vec3d.fromPolar(0, s.yaw);
            LivingEntity x = s.by, y = s.on;
            off(s);
            Fighting.unsettle(y, x, way.negate(), 2.2, 12);
            Fighting.unsettle(x, y, way, 2.2, 12);
            return;
        }
        LivingEntity t = s.by;
        s.by = s.on;
        s.on = t;
        s.yaw = MathHelper.wrapDegrees(s.yaw + 180);
        s.round++;
        round(s);
    }

    /** The last one of all: off their feet, and a good way. */
    private static void end(Scene s) {
        LivingEntity won = s.won, lost = won == s.by ? s.on : s.by;
        Vec3d way = Vec3d.fromPolar(0, won == s.by ? s.yaw : s.yaw + 180);
        over(s);
        Fighting.relayAround(lost, KataNet.HIT, Fighting.Part.TORSO.ordinal() | Fighting.Path.STRAIGHT.ordinal() << 2 | 1 << 8 | 2 << 9);
        Finisher.deal(won, lost, 0.085f * lost.getMaxHealth());
        Fighting.setPoise(lost, Fighting.poise(lost) - 0.3f);
        Tempo.swing(won, lost, 0.4f);
        if (lost.isAlive()) Fighting.knockdown(lost, way.multiply(0.86).add(0, 0.36, 0), 0.86, 0.4);
        lost.getWorld().playSound(null, lost.getX(), lost.getY() + 1, lost.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.PLAYERS, 1.2f, 0.55f);
        lost.getWorld().playSound(null, lost.getX(), lost.getY() + 1, lost.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.45f, 1.7f);
        if (won instanceof Dummy d) d.rest(16);
    }

    private static void off(Scene s) {
        if (!SCENES.contains(s)) return;
        tell(s, OFF, 0);
        over(s);
        for (LivingEntity e : new LivingEntity[] {s.by, s.on}) if (e instanceof Dummy d) d.rest(10);
    }

    private static void over(Scene s) {
        SCENES.remove(s);
        if (LET_BE.size() > 512) LET_BE.clear();
        int till = s.by.getServer() == null ? 0 : s.by.getServer().getTicks() + AGAIN;
        LET_BE.put(s.by.getId(), till);
        LET_BE.put(s.on.getId(), till);
    }

    private static void tell(Scene s, int kind, int what) {
        KataNet.DuelOf msg = new KataNet.DuelOf(s.by.getId(), s.on.getId(), kind, s.round, what, s.at.x, s.at.y, s.at.z, s.yaw);
        Set<ServerPlayerEntity> all = new HashSet<>(PlayerLookup.tracking(s.by));
        all.addAll(PlayerLookup.tracking(s.on));
        if (s.by instanceof ServerPlayerEntity p) all.add(p);
        if (s.on instanceof ServerPlayerEntity p) all.add(p);
        for (ServerPlayerEntity p : all) if (ServerPlayNetworking.canSend(p, KataNet.DuelOf.ID)) ServerPlayNetworking.send(p, msg);
    }

    /** What lands a breath after it's told. */
    static void later(MinecraftServer server) {
        int now = server.getTicks();
        for (Later l : new ArrayList<>(LATER)) if (now >= l.at) {
            LATER.remove(l);
            l.run.run();
        }
    }

    static void forget() {
        SCENES.clear();
        LATER.clear();
        LET_BE.clear();
    }
}
