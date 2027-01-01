package net.pglol.kata;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The ground pummel. Someone down, and you right by them: a strike isn't a swing at the air over them, it's down onto your
 * knees over the body, where it really lies, and into them: hammer fists, a rain of punches, a hand in the collar, and a
 * last big one that cracks the floor under them. A different one from the last each time. The one under it rolls out
 * (which throws the other off balance); anyone else hitting the one on top ends it too. Never two in a row on the same body.
 */
public final class Pummel {
    private Pummel() {}

    /** Hits and lengths in ticks; what each does; the last is the big one. (Drawn: client PummelForm, by id.) */
    public record Kind(String id, boolean quick, int length, int[] hits, float each, float last) { }

    public static final Kind[] KINDS = {
        new Kind("hammers", false, 45, new int[] {9, 16, 32}, 0.9f, 2.2f),
        new Kind("rain", false, 38, new int[] {7, 10, 13, 16, 27}, 0.5f, 2.0f),
        new Kind("collar", false, 43, new int[] {10, 18, 32}, 0.9f, 2.2f),
        new Kind("one_two", true, 32, new int[] {9, 21}, 0.9f, 1.6f),
        new Kind("slams", false, 52, new int[] {17, 37}, 0.9f, 2.2f), // (a scene's: both hands, twice, each of them taking its time. Never in a fight)
    };
    /** The one that's only for scenes. */
    public static final int SLAMS = 4;

    /** How near the body has to be to go down onto it, and how long a body's let be after one (ticks). */
    public static final double REACH = 2.5;
    private static final int AGAIN = 55;

    private static final class Scene {
        LivingEntity by, t;
        Kind k;
        int which, start;
        Vec3d at, chest;
        float yaw;
        /** Arranged: nobody rolls out of it. */
        boolean sure;
    }

    private static final List<Scene> SCENES = new ArrayList<>();
    private static final Map<Integer, Integer> LET_BE = new HashMap<>(), LAST = new HashMap<>();
    /** Only ever this one (to look at them one by one); -1 any. */
    public static int forced = -1;

    /** On top, giving it. */
    public static boolean giving(LivingEntity e) {
        for (Scene s : SCENES) if (s.by == e) return true;
        return false;
    }

    /** Underneath, taking it. */
    public static boolean under(LivingEntity e) {
        for (Scene s : SCENES) if (s.t == e) return true;
        return false;
    }

    /** By is right by t's body, which is down (not flying, not nearly up again), and free to go down onto it. */
    public static boolean can(LivingEntity by, LivingEntity t) {
        if (by == t || by.getServer() == null || !by.isAlive() || !t.isAlive() || by.getWorld() != t.getWorld() || !by.isOnGround()) return false;
        if (giving(by) || under(by) || under(t) || giving(t) || Finisher.busy(by) || Finisher.busy(t) || Grapple.busy(by) || Grapple.busy(t) || Meditation.untouchable(t)) return false;
        if (t instanceof ServerPlayerEntity p && (p.isCreative() || p.isSpectator()) || by instanceof Dummy d && (d.down() > 0 || d.staggered() > 0)) return false;
        if (by.getServer().getTicks() < LET_BE.getOrDefault(t.getId(), 0)) return false;
        if (t instanceof Dummy d ? d.down() <= 8 || d.splatted() > 0 : !Fighting.limp(t, 420)) return false;
        Vec3d c = Fighting.chest(t);
        return Math.abs(c.y - by.getY()) < 0.9 && c.subtract(by.getPos()).horizontalLength() < REACH && Fighting.slowBody(t);
    }

    /** Where the one on top is, this many ticks in: over them, and up off them backwards at the end (room behind allowing), so nobody gets up through anybody. */
    public static Vec3d spot(LivingEntity by, Vec3d at, float yaw, int which, float ticks) {
        float k = MathHelper.clamp((ticks - KINDS[which].length + 11) / 9, 0, 1);
        if (k <= 0) return at;
        Vec3d back = Vec3d.fromPolar(0, yaw).multiply(-1.15 * k * k * (3 - 2 * k));
        return by.getWorld().isSpaceEmpty(by, by.getBoundingBox().contract(0.05).offset(at.add(back).subtract(by.getPos())).offset(0, 0.1, 0)) ? at.add(back) : at;
    }

    static void ask(ServerPlayerEntity by, int target) {
        if (by.getWorld().getEntityById(target) instanceof LivingEntity t && !Fighting.limp(by, 1000)) begin(by, t);
    }

    /** In a scene: this one of them (see KINDS), and there's no getting out from under it. way: which way they face, knelt over them (null: as they lie). */
    public static boolean mount(LivingEntity by, LivingEntity t, int kind, Vec3d way) {
        LET_BE.remove(t.getId());
        int was = forced;
        forced = kind;
        try {
            if (!begin(by, t, way)) return false;
        } finally {
            forced = was;
        }
        for (Scene s : SCENES) if (s.by == by) s.sure = true;
        return true;
    }

    /** Where somebody astride them is, facing that way. */
    public static Vec3d astride(LivingEntity t, Vec3d way) {
        Vec3d c = Fighting.chest(t);
        return new Vec3d(c.x - way.x * ASTRIDE, c.y, c.z - way.z * ASTRIDE);
    }

    private static final double ASTRIDE = 0.28;

    public static boolean begin(LivingEntity by, LivingEntity t) {
        return begin(by, t, null);
    }

    private static boolean begin(LivingEntity by, LivingEntity t, Vec3d told) {
        if (!can(by, t) || !(by.getWorld() instanceof ServerWorld w)) return false;
        // Astride them, facing the head, unless that's the far side of the body from here: then by them, from this side.
        Vec3d chest = Fighting.chest(t), head = Fighting.headward(t), here = chest.subtract(by.getPos()).multiply(1, 0, 1);
        Vec3d way = here.lengthSquared() < 1e-3 ? Vec3d.fromPolar(0, by.getYaw()) : here.normalize();
        double gap = 0.6;
        if (told != null || head != null && way.dotProduct(head) > -0.1) {
            way = told != null ? told : head;
            gap = ASTRIDE;
        }
        Vec3d at = new Vec3d(chest.x - way.x * gap, by.getY(), chest.z - way.z * gap);
        var box = by.getDimensions(net.minecraft.entity.EntityPose.STANDING).getBoxAt(at).contract(0.08).offset(0, 0.1, 0);
        if (!w.isSpaceEmpty(by, box) || w.isSpaceEmpty(by, box.offset(0, -0.7, 0))) return false;
        Scene s = new Scene();
        s.by = by;
        s.t = t;
        s.at = at;
        s.chest = chest;
        s.yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        s.start = w.getServer().getTicks();
        boolean quick = Flow.foes(by).size() >= 2; // more of them about: no time for the long ones
        int last = LAST.getOrDefault(by.getId(), -1);
        List<Integer> can = new ArrayList<>();
        for (int i = 0; i < SLAMS; i++) if (i != last && (!quick || KINDS[i].quick || w.random.nextInt(3) == 0)) can.add(i);
        s.which = forced >= 0 ? forced : can.isEmpty() ? SLAMS - 1 : can.get(w.random.nextInt(can.size()));
        s.k = KINDS[s.which];
        if (LAST.size() > 512) LAST.clear();
        LAST.put(by.getId(), s.which);
        SCENES.add(s);
        Fighting.settle(by);
        Meditation.combat(by);
        Meditation.combat(t);
        if (by instanceof Dummy d) d.staged();
        if (t instanceof Dummy d ? d.down() <= 24 : !Fighting.limp(t, 0)) Fighting.knockdown(t, new Vec3d(0, 0.02, 0)); // getting up: not now
        if (t instanceof Dummy d) d.keepDown(s.k.length + 6);
        tell(s, s.which);
        return true;
    }

    private static void tell(Scene s, int which) {
        KataNet.PummelOf msg = new KataNet.PummelOf(s.by.getId(), s.t.getId(), which, s.at.x, s.at.y, s.at.z, s.yaw);
        Set<ServerPlayerEntity> all = new HashSet<>(PlayerLookup.tracking(s.by));
        all.addAll(PlayerLookup.tracking(s.t));
        if (s.by instanceof ServerPlayerEntity p) all.add(p);
        if (s.t instanceof ServerPlayerEntity p) all.add(p);
        for (ServerPlayerEntity p : all) if (ServerPlayNetworking.canSend(p, KataNet.PummelOf.ID)) ServerPlayNetworking.send(p, msg);
    }

    private static void over(Scene s, boolean cut) {
        if (!SCENES.remove(s)) return;
        if (LET_BE.size() > 512) LET_BE.clear();
        LET_BE.put(s.t.getId(), s.t.getServer() == null ? 0 : s.t.getServer().getTicks() + AGAIN);
        if (cut) tell(s, -1);
        if (s.by instanceof Dummy d) d.rest(cut ? 14 : 8);
        if (s.t instanceof Dummy d && d.isAlive() && d.down() > 24 && !cut) d.settled();
    }

    /** The one underneath rolled out of it: the one on top is left swinging at the floor. */
    static void escaped(LivingEntity t) {
        for (Scene s : new ArrayList<>(SCENES)) if (s.t == t && !s.sure) {
            over(s, true);
            Fighting.stagger(s.by, 12);
            t.getWorld().playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.8f, 1.2f);
        }
    }

    /** The one on top's been hit by somebody. */
    static void broken(LivingEntity by) {
        for (Scene s : new ArrayList<>(SCENES)) if (s.by == by) over(s, true);
    }

    /** To see it from underneath (/kata pummel me): whoever asked put down, and the nearest fighter onto them. */
    static void me(ServerPlayerEntity p) {
        Fighting.knockdown(p, new Vec3d(0.04, 0.1, 0));
        LET_BE.remove(p.getId());
        asked = p;
        askedTill = p.getServer().getTicks() + 60;
    }

    private static ServerPlayerEntity asked;
    private static int askedTill;

    static void tick(MinecraftServer server) {
        if (asked != null) {
            if (server.getTicks() > askedTill || asked.isRemoved()) asked = null;
            else for (Dummy d : asked.getWorld().getEntitiesByClass(Dummy.class, asked.getBoundingBox().expand(3), d -> true)) if (asked != null && begin(d, asked)) asked = null;
        }
        int now = server.getTicks();
        for (Scene s : new ArrayList<>(SCENES)) {
            int age = now - s.start;
            if (s.by.isRemoved() || !s.by.isAlive() || s.t.isRemoved() || !s.t.isAlive() || Grapple.busy(s.by) || Grapple.busy(s.t)
                || s.by.squaredDistanceTo(s.at) > 16 || Fighting.chest(s.t).subtract(s.chest).horizontalLength() > 1.3) {
                over(s, true);
                continue;
            }
            if (!(s.by instanceof ServerPlayerEntity)) { // (a player's own game keeps them there: see client Pummels)
                s.by.setYaw(s.yaw);
                s.by.setBodyYaw(s.yaw);
                s.by.setHeadYaw(s.yaw);
                Vec3d off = spot(s.by, s.at, s.yaw, s.which, age).subtract(s.by.getPos());
                s.by.setVelocity(off.x * 0.5, s.by.isOnGround() ? 0 : -0.1, off.z * 0.5);
            }
            s.by.fallDistance = 0;
            for (int i = 0; i < s.k.hits.length; i++) if (age == s.k.hits[i]) {
                boolean last = i == s.k.hits.length - 1;
                // A fighter works its way out like anyone, the better the likelier.
                if (!s.sure && i > 0 && s.t instanceof Dummy d && d.getRandom().nextFloat() < (last ? 0.16f : 0.07f) + 0.05f * d.skill) {
                    Vec3d f = Vec3d.fromPolar(0, s.yaw);
                    int side = d.getRandom().nextBoolean() ? 1 : -1;
                    escaped(d);
                    Fighting.knockdown(d, new Vec3d(-f.z * side * 0.46, 0.16, f.x * side * 0.46), 0.5, 0.3);
                    break;
                }
                strike(s, last);
                if (!SCENES.contains(s)) break;
            }
            if (age >= s.k.length) over(s, false);
        }
    }

    private static void strike(Scene s, boolean last) {
        LivingEntity t = s.t;
        float dmg = last ? s.k.last : s.k.each;
        Fighting.relayAround(t, KataNet.HIT, (last ? Fighting.Part.TORSO : Fighting.Part.HEAD).ordinal() | Fighting.Path.OVERHAND.ordinal() << 2 | (last ? 1 << 8 | 1 << 9 : 0));
        var src = s.by instanceof ServerPlayerEntity p ? t.getDamageSources().playerAttack(p) : s.by instanceof Dummy d ? d.strikeSource() : t.getDamageSources().mobAttack(s.by);
        t.timeUntilRegen = 0;
        float was = t.getHealth();
        boolean hit = t.damage(src, dmg);
        // (The game's own PvP rules don't get a say in a fight: see Fighting.land.)
        if (!hit && t instanceof ServerPlayerEntity p && s.by instanceof ServerPlayerEntity && !p.isCreative() && !p.isSpectator() && p.isAlive() && p.getHealth() == was) {
            if (was > dmg) p.setHealth(was - dmg);
            else if (Fighting.spare.test(p)) p.setHealth(1);
            else {
                p.setHealth(0);
                p.onDeath(src);
            }
            p.getWorld().sendEntityDamage(p, src);
        }
        t.setVelocity(Vec3d.ZERO); // pinned under it: it goes into the floor, not across it
        t.velocityModified = true;
        t.getWorld().playSound(null, s.chest.x, s.chest.y, s.chest.z, last ? SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK : SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.PLAYERS, 1, last ? 0.6f : 0.9f + t.getRandom().nextFloat() * 0.15f);
        if (last && t.getWorld() instanceof ServerWorld w) {
            Walls.dent(w, new Vec3d(s.chest.x, s.at.y, s.chest.z), Direction.UP, 0.6f, false);
            w.playSound(null, s.chest.x, s.chest.y, s.chest.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.5f, 1.8f);
        }
        if (!t.isAlive()) {
            Fighting.tell(s.by, KataNet.FINISH, t.getId());
            Fighting.tell(t, KataNet.FINISH, t.getId());
            over(s, false);
        }
    }
}
