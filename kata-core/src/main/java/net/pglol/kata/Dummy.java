package net.pglol.kata;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A sparring partner, and the template for Kata's NPC fighters.
 *
 * Left alone it stands easy at its spot. Hit it and it fights back, deciding each tick what to do
 * (see decide): close in, keep its spacing, strike (strings of one to three, countering out of a
 * block), guard, or take it to the air (a jump at them, a second jump with a flip near the top,
 * air strikes in reach). A strike coming at it (anticipate) it reads like a person: guards it on the
 * right side, dodges it (back, or aside from a straight line, with the same i-frames a player gets),
 * or misreads it. Its striking limb glows as it comes, like a player's. Leave it be and it walks back
 * to its spot and settles; it never goes down for good, and heals while it rests.
 */
public class Dummy extends PathAwareEntity {
    private static final TrackedData<Boolean> GUARD = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.BOOLEAN);
    /** The move it's throwing (a Fighting.MOVES id, -1 none), when it started (age), and which limb. */
    private static final TrackedData<Integer> MOVE = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> MOVE_AT = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    /** Knocked down (ticks left), staggered (ticks left), and the last block/parry (age, kind). */
    private static final TrackedData<Integer> DOWN = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    /** Stuck stunned against a wall it was knocked into (ticks left), and which way the wall is. */
    private static final TrackedData<Integer> SPLAT = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> SPLAT_DIR = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> STAGGER = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> REACT_AT = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> REACT = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    /** How it's blocking: 0 a plain high guard, 1 meeting it with the right arm, 2 the left arm, 3 a knee checking a kick. */
    private static final TrackedData<Integer> BLOCK = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    /** Who it's fighting (entity id, -1 for no one): every screen aims its strikes at them. */
    private static final TrackedData<Integer> FOE = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    /** Counts every time it's knocked about while down (the client puts each one into its ragdoll). */
    /** The player (entity id) whose game works out its fall; every other screen shows that one. */
    private static final TrackedData<Integer> FALL = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> KNOCKS = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    /** The last knock's velocity (packed), sent with the knock itself so its body flies with it. */
    private static final TrackedData<Integer> KNOCK_V = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);

    /** Reactions shown on the client: 1 blocked from the right, 2 from the left, 3 parried, 4 caught a kick, 5 guard broken. */
    public static final int BLOCK_R = 1, BLOCK_L = 2, PARRY = 3, CATCH = 4, BROKEN = 5;

    public static final int SIT = 1, EAT = 2, FLOOR = 3, LIE = 4, WORK = 5, BROWSE = 6, PHONE = 7, TRAIN = 8, POCKETS = 9, DAZED = 10;
    private Vec3d seat, seatFrom;
    private float seatYaw;
    /** What they look like (see Looks; 0 the plain gi), and 1: has something to say, 2: comes and goes quietly. */
    private static final TrackedData<Integer> LOOK = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> WAYS = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);

    /** Whose friend it is, for the screens (-1 nobody's). */
    private static final TrackedData<Integer> FRIEND = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);

    /** Going the way their friend went, doing as they did. */
    private static final TrackedData<Boolean> COPY = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.BOOLEAN);
    /** Someone's squared up to it and it's seen them do it: hands up (see Awareness). */
    private static final TrackedData<Boolean> WARY = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.BOOLEAN);
    private int warySeen, waryUntil;

    /** How good it is, for the screens: someone used to fighting carries it in the chest (see Focus). */
    private static final TrackedData<Integer> NERVE = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);
    // (Anything new goes at the end, here: these are numbered in order, and a replay recorded before it holds the old numbers.)
    /** What their body's at, going about their day (see settle). */
    private static final TrackedData<Integer> DOING = DataTracker.registerData(Dummy.class, TrackedDataHandlerRegistry.INTEGER);

    /** How near the surface what's in it is (0..1): nothing in anyone who's never fought, most in someone good who's in a fight. */
    public float nerve() {
        return Math.min(1, dataTracker.get(NERVE) / 3f) * (inFight() ? 1 : wary() ? 0.7f : 0.45f);
    }

    private BlockPos home;
    private LivingEntity foe;

    // ---- who they are (whoever makes them says; the core gives none of it a meaning) ----

    /** Whose side they're on (empty: nobody's). The same side never fights itself, and stands up for its own. */
    public String side = "";
    /** How many of a side go in on someone at once (1: they take turns, as sparring partners do). */
    public int together = 1;
    /** What they do with their day while nobody's fighting them (null: stay where they are). */
    public Life life;
    /** Something that comes before their own life for a while (told to stand back and watch, say): null for nothing. */
    public Life over;
    /** How hard it hits, beside anyone else as good (1). */
    public float might = 1;
    private java.util.UUID friend;

    /** A day of their own, given to them by a game's own mod. Not saved: whoever gives it brings them back. */
    public interface Life {
        /** Every tick they're on their feet and not in a fight. */
        void tick(Dummy d);

        /** Someone speaks to them. True if they answer. */
        default boolean talk(Dummy d, net.minecraft.server.network.ServerPlayerEntity by) {
            return false;
        }

        /** Struck, or about to be. True if they fight back; else what they do about it is up to them. */
        default boolean provoked(Dummy d, LivingEntity by) {
            return true;
        }
    }

    public int look() {
        return dataTracker.get(LOOK);
    }

    public void setLook(int look) {
        dataTracker.set(LOOK, look);
    }

    /** Their height, 1 a player's: the whole body, its reach and its hitbox with it. */
    public void setSize(float size) {
        var a = getAttributeInstance(EntityAttributes.GENERIC_SCALE);
        if (a != null) a.setBaseValue(Looks.height(size));
        calculateDimensions();
    }

    public boolean talks() {
        return (dataTracker.get(WAYS) & 1) != 0;
    }

    public boolean quiet() {
        return (dataTracker.get(WAYS) & 2) != 0;
    }

    public void ways(boolean talks, boolean quiet) {
        dataTracker.set(WAYS, dataTracker.get(WAYS) & 12 | (talks ? 1 : 0) | (quiet ? 2 : 0));
    }

    /** Beaten, and out of it for good: nobody goes for them, and nothing touches them. */
    public boolean out() {
        return (dataTracker.get(WAYS) & 4) != 0;
    }

    /** Out cold: laid out, they stay down. */
    public boolean cold() {
        return (dataTracker.get(WAYS) & 8) != 0;
    }

    public void out(boolean on, boolean cold) {
        dataTracker.set(WAYS, dataTracker.get(WAYS) & 3 | (on ? 4 : 0) | (on && cold ? 8 : 0));
        if (on) {
            setGuard(false);
            calm();
        }
    }

    /** At this one's side: keeps near them, and fights whoever fights them. (null: on their own again) */
    public void befriend(LivingEntity e) {
        friend = e == null ? null : e.getUuid();
        dataTracker.set(FRIEND, e == null ? -1 : e.getId());
    }

    public LivingEntity friend() {
        return friend != null && getWorld() instanceof net.minecraft.server.world.ServerWorld sw && sw.getEntity(friend) instanceof LivingEntity l && l.isAlive() ? l : null;
    }

    /** Whether these two players are together (a party): set by whatever keeps such a thing. */
    public static java.util.function.BiPredicate<java.util.UUID, java.util.UUID> party = (a, b) -> false;

    /** Blows from a player who's nothing against its friend: how many, and when the last was. One that strays isn't a fight. */
    private java.util.UUID strayBy;
    private int strays, strayAt = -999;

    private boolean stray(LivingEntity by) {
        LivingEntity f = friend();
        if (f == null || !(by instanceof PlayerEntity) || meant(f, by)) return false;
        return !by.getUuid().equals(strayBy) || strays < 4 || age - strayAt > 120;
    }

    /** The two of them are really at it: one's struck the other just now. */
    private static boolean meant(LivingEntity f, LivingEntity by) {
        return f.getAttacker() == by && f.age - f.getLastAttackedTime() < 100 || f.getAttacking() == by && f.age - f.getLastAttackTime() < 100;
    }

    /** Never fought: their friend, anyone else with the same friend, and their own side. */
    public boolean friendly(LivingEntity o) {
        if (o == this) return true;
        if (getWorld().isClient) return dataTracker.get(FRIEND) == o.getId();
        if (friend != null && (o.getUuid().equals(friend) || party.test(friend, o.getUuid()) || o instanceof Dummy m && m.friend != null && party.test(friend, m.friend))) return true;
        return o instanceof Dummy d && (!side.isEmpty() && side.equals(d.side) || friend != null && friend.equals(d.friend) || d.friend != null && d.friend.equals(getUuid()));
    }

    /** Finds the way on foot after somebody (whoever built the place knows how it's walked): one for each body. */
    public interface Guide {
        /** A tick on towards there at a run: 0 on the way, 1 there, 2 still looking, -1 there's no way on foot. */
        int after(Dummy d, BlockPos to, double speed);

        double left(Dummy d);

        /** Whether there's nothing in the way of simply walking straight there. */
        boolean straight(Dummy d, Vec3d to);
    }

    /** Set by whatever has such a thing. */
    public static java.util.function.Supplier<Guide> guides;
    private Guide guide;
    private BlockPos foeStood;
    private int climbs, climbedAt = -9999;

    /** After them over the ground, by the way there really is: true if that's what it's doing. Climbing's for where there's none, or it's a long way round. */
    private boolean follow(LivingEntity foe, Vec3d in, double up) {
        if (!guided()) return false;
        stood(foe);
        if (wall != 0) return false;
        int how = guide.after(this, foeStood, 0.36);
        if (age - climbedAt > 400) climbs = 0;
        boolean wild = Math.abs(up) >= 2.4 && climbs < 2 && (how < 0 || how == 0 && guide.left(this) > 34);
        if (wild && wallWay(in, up)) {
            climbs++;
            climbedAt = age;
            return true;
        }
        if (how == 0) return true;
        if (Math.abs(up) < 2.4) return false; // (on the level: straight at them)
        if (how == 2) return true;
        if (climbs < 2 && in.lengthSquared() > 0.5 && distanceTo(foe) > 3 && foe.getPos().subtract(getPos()).horizontalLength() > 2) legs(in, WALK, false); // (to the foot of whatever they're on)
        else legs(Vec3d.ZERO, 0, false); // no getting at them: it waits for them to come down
        return true;
    }

    private boolean guided() {
        if (guide == null && guides != null) guide = guides.get();
        return guide != null;
    }

    private void stood(LivingEntity foe) {
        if (foe.isOnGround() || foeStood == null || solid(foe.getBlockPos().down()) || foeStood.getSquaredDistance(foe.getPos()) > 100) foeStood = foe.getBlockPos();
    }

    private boolean clear = true;
    private int clearAt = -99;

    /**
     * Something's between them that can't be walked through, however near they look over it (a garden wall, a railing, a hedge): round
     * it, by the way there is. True if that's what it's doing.
     */
    private boolean round(LivingEntity foe, double d) {
        if (!guided() || d < 0.9) return false;
        stood(foe);
        if (age - clearAt >= 4) {
            clearAt = age;
            clear = guide.straight(this, foe.isOnGround() ? foe.getPos() : Vec3d.ofBottomCenter(foeStood));
        }
        if (clear) return false;
        int how = guide.after(this, foeStood, 0.36);
        if (how == 0) {
            setSprinting(getVelocity().horizontalLengthSquared() > 0.02);
            return true;
        }
        if (how == 1 || how < 0 && d < POCKET_R) return false; // (right up against it: what it can do from there, it does)
        legs(Vec3d.ZERO, 0, false); // (working out which way; or there's none, and it waits for them to come out)
        return true;
    }

    /** Finding their own way somewhere with nobody to fight (following, getting out of it, going home): round whoever's in the way. */
    @Override
    public void travel(Vec3d input) {
        if (!getWorld().isClient && copied != null) return; // (put where they were: see copyTick)
        if (!getWorld().isClient && foe() == null && down() <= 0 && isOnGround() && input.z > 0 && !getNavigation().isIdle()) {
            Vec3d n = Vec3d.fromPolar(0, getYaw()), by = Room.round(this, n, 2);
            if (by == Vec3d.ZERO) input = Vec3d.ZERO;
            else if (by != n) setYaw((float) Math.toDegrees(Math.atan2(-by.x, by.z)));
        }
        super.travel(input);
    }

    /** On their feet, going there: at a stroll, or running. */
    public void walkTo(Vec3d to, boolean run) {
        setSprinting(run);
        getNavigation().startMovingTo(to.x, to.y, to.z, run ? pace(RUN) : 0.62); // (a run's a player's run)
    }

    public int doing() {
        return dataTracker.get(DOING);
    }

    /** On their feet, busy with something (0: nothing). */
    public void busyWith(int what) {
        if (seat == null) dataTracker.set(DOING, what);
    }

    /** Sat or laid down: on this spot, facing this way, held there (whatever it's made of) until they rise. */
    public void settle(int what, Vec3d at, float yaw) {
        if (seat == null) seatFrom = getPos();
        seat = at;
        seatYaw = yaw;
        dataTracker.set(DOING, what);
        stand();
        noClip = true;
        setNoGravity(true);
        hold();
    }

    @Override
    protected float turnHead(float body, float head) {
        int what = doing();
        if (what != SIT && what != EAT && what != FLOOR && what != LIE && what != DAZED) return super.turnHead(body, head);
        bodyYaw = prevBodyYaw = getYaw();
        headYaw = bodyYaw + MathHelper.clamp(MathHelper.wrapDegrees(headYaw - bodyYaw), -65, 65);
        return head;
    }

    public boolean seated() {
        return seat != null;
    }

    /** Up again, beside it. */
    public void rise() {
        dataTracker.set(DOING, 0);
        if (seat == null) return;
        seat = null;
        noClip = false;
        setNoGravity(false);
        fallDistance = 0;
        setPosition(seatFrom);
    }

    private void hold() {
        setPosition(seat);
        setVelocity(Vec3d.ZERO);
        fallDistance = 0;
        setYaw(seatYaw);
        setBodyYaw(seatYaw);
        if (doing() == LIE) {
            setHeadYaw(seatYaw);
            setPitch(0);
        }
    }

    @Override
    public boolean isPushable() {
        return seat == null && super.isPushable();
    }

    private boolean through;
    private int asideAt = -99;

    /** The next step isn't where they're stopping: whoever's just past it matters as well (said before each stroll or run). */
    public Dummy through(boolean on) {
        through = on;
        return this;
    }

    /** Going round somebody just now: near enough to a place on the way is as good as there. */
    public boolean aside() {
        return age - asideAt < 12;
    }

    /** Past it, going round somebody on it: on to the next place. */
    public boolean past(Vec3d at, Vec3d next) {
        return aside() && getPos().subtract(at).horizontalLengthSquared() < 1.7 && getPos().subtract(next).horizontalLength() < next.subtract(at).horizontalLength() + 0.35;
    }

    private Vec3d round(Vec3d h) {
        Vec3d n = h.normalize(), by = Room.round(this, n, h.length() + (through ? 2 : 0));
        through = false;
        if (by != n) asideAt = age;
        return by;
    }

    /** On their feet, one tick straight towards there at this many blocks a tick (whoever calls knows the way's clear). */
    public void stroll(Vec3d to, double speed) {
        getNavigation().stop();
        setSprinting(false);
        Vec3d h = to.subtract(getPos()).multiply(1, 0, 1);
        if (h.lengthSquared() < 1e-4 || !isOnGround()) return;
        Vec3d by = round(h); // (whoever's in the way gone round)
        if (by == Vec3d.ZERO) {
            setVelocity(0, getVelocity().y, 0);
            velocityModified = true;
            return;
        }
        h = by.multiply(h.length());
        float yaw = (float) Math.toDegrees(Math.atan2(-h.x, h.z));
        setYaw(MathHelper.stepUnwrappedAngleTowards(getYaw(), yaw, 14));
        setBodyYaw(getYaw());
        double turn = Math.abs(MathHelper.wrapDegrees(yaw - getYaw())) > 50 ? 0.3 : 1; // (turns first, then goes)
        h = h.normalize().multiply(Math.min(speed * turn, h.length()));
        setVelocity(h.x, getVelocity().y, h.z);
        velocityModified = true;
    }

    /** On their feet, one tick at a run straight towards there, a player's way: a step hopped, a low wall gone over, a high one climbed if there's somewhere up it. */
    public void run(Vec3d to, double speed) {
        getNavigation().stop();
        if (wall != 0) wallTick();
        else {
            if (rollOut && isOnGround()) {
                rollOut = false;
                Fighting.dodgeOf(this, 80 + 9);
            }
            Vec3d h = to.subtract(getPos()).multiply(1, 0, 1);
            double up = to.y - getY();
            if (!isOnGround() || h.lengthSquared() > 1e-4 && h.lengthSquared() < 9 && up > 2.4 && wallWay(h.normalize(), up)) return;
            if (led != 2 && isOnGround() && h.lengthSquared() > 1e-4) h = round(h).multiply(h.length());
            legs(h, speed, true);
        }
        float yaw = getVelocity().horizontalLengthSquared() > 1e-4 && Float.isNaN(runFacing) ? (float) Math.toDegrees(Math.atan2(-getVelocity().x, getVelocity().z)) : runFacing;
        if (Float.isNaN(yaw)) return;
        setYaw(MathHelper.stepUnwrappedAngleTowards(getYaw(), yaw, 22));
        bodyYaw = MathHelper.stepUnwrappedAngleTowards(bodyYaw, getYaw(), 22);
        headYaw = getYaw();
    }

    /** Away from whatever's right up against it, to the side of the way it's going. */
    private Vec3d off(Vec3d n) {
        Vec3d side = new Vec3d(-n.z, 0, n.x);
        for (double k : new double[] {0.15, 0.3, 0.5}) {
            boolean l = getWorld().isSpaceEmpty(this, getBoundingBox().offset(side.multiply(k)).offset(n.multiply(0.3)).offset(0, 0.61, 0)), r = getWorld().isSpaceEmpty(this, getBoundingBox().offset(side.multiply(-k)).offset(n.multiply(0.3)).offset(0, 0.61, 0));
            if (l != r) return side.multiply(l ? 1 : -1);
        }
        return Vec3d.ZERO;
    }

    /** As run, to the next place on a way that's been worked out: over what it goes over, and nothing else it happens to brush by. */
    public void runOn(Vec3d to, double speed) {
        led = to.y - getY() < 0.6 ? 1 : 2;
        ledFar = to.subtract(getPos()).horizontalLength();
        run(to, speed);
        led = 0;
    }

    private int led;
    private double ledFar;

    /** Up a wall, or down one. */
    public boolean scaling() {
        return wall != 0;
    }

    public void offWalls() {
        offWall();
    }

    /** Off their feet and over to there in one: thrown just as hard as it needs (a roll out of it if it's a way down). */
    public void leap(Vec3d to) {
        if (!isOnGround()) return;
        getNavigation().stop();
        double vy = 0.42, y = 0, down = to.y - getY(), far = 0, keep = 1;
        for (int t = 0; t < 60; t++) { // (how long it's in the air for, and how far a push of 1 goes in that)
            y += vy;
            far += keep;
            keep *= 0.91;
            vy = (vy - 0.08) * 0.98;
            if (vy < 0 && y <= down) break;
        }
        Vec3d h = to.subtract(getPos()).multiply(1, 0, 1);
        h = h.multiply(Math.min(1, 0.95 / Math.max(1e-3, h.length() / far)) / far);
        setSprinting(true);
        setVelocity(h.x, 0.42, h.z);
        velocityModified = true;
        if (down < -3) rollOut = true;
        if (h.lengthSquared() < 1e-6) return;
        setYaw((float) Math.toDegrees(Math.atan2(-h.x, h.z)));
        setBodyYaw(getYaw());
        setHeadYaw(getYaw());
    }

    /** Two hands in the chest: sent back a couple of steps, not hurt. */
    public void shove(LivingEntity e) {
        Vec3d to = e.getPos().subtract(getPos()).multiply(1, 0, 1);
        if (to.lengthSquared() > 1e-4) Fighting.unsettle(this, e, to.normalize(), 1.7, 12);
    }

    public boolean walking() {
        return !getNavigation().isIdle();
    }

    public void stand() {
        getNavigation().stop();
        setSprinting(false);
    }

    @Override
    public boolean shouldSave() {
        return life == null && super.shouldSave();
    }

    @Override
    protected net.minecraft.util.ActionResult interactMob(PlayerEntity p, net.minecraft.util.Hand hand) {
        if (hand != net.minecraft.util.Hand.MAIN_HAND || !talks()) return super.interactMob(p, hand);
        if (getWorld().isClient) return net.minecraft.util.ActionResult.SUCCESS;
        if (foe == null && down() <= 0 && life != null && over == null && p instanceof net.minecraft.server.network.ServerPlayerEntity sp && life.talk(this, sp)) return net.minecraft.util.ActionResult.SUCCESS;
        return net.minecraft.util.ActionResult.PASS;
    }

    /** With a friend: whoever's on them is fought; otherwise kept up with. True if there's a friend to mind. */
    private boolean mindFriend() {
        LivingEntity f = friend();
        dataTracker.set(FRIEND, f == null ? -1 : f.getId());
        if (f == null) return false;
        if (age % 5 == 0) {
            LivingEntity on = null;
            double best = 18 * 18;
            for (Dummy d : getWorld().getEntitiesByClass(Dummy.class, f.getBoundingBox().expand(18), d -> d.isAlive() && d.foe != null && !friendly(d) && friendly(d.foe))) {
                // (One each, rather than all on the nearest: someone another friend is already on counts as further off.)
                double far = d.squaredDistanceTo(this) + pack(d) * 40;
                if (far < best) {
                    best = far;
                    on = d;
                }
            }
            // Or whoever their friend's just gone for.
            if (on == null && f.getAttacking() != null && f.age - f.getLastAttackTime() < 60 && f.getAttacking().isAlive() && !friendly(f.getAttacking())) on = f.getAttacking();
            if (on != null) {
                provoke(on);
                return true;
            }
        }
        keepUp(f);
        return true;
    }

    /** Where their friend's been (the way to them), how they're going, and which side of them this one's on. */
    private Vec3d friendWas, gotTo = Vec3d.ZERO, friendWay = Vec3d.ZERO, friendPace = Vec3d.ZERO;
    private double goes;
    private int friendOff, gotAt, detour, mindedAt, flank = 1, lagged;
    private boolean along, trot;

    /** Of all who are with them, which this one is (0: the first). */
    private int placeWith(LivingEntity f) {
        int n = 0;
        for (Dummy d : getWorld().getEntitiesByClass(Dummy.class, f.getBoundingBox().expand(24), d -> d != this && d.isAlive() && d.foe == null && d.friend() == f)) if (d.getId() < getId()) n++;
        return n;
    }

    /** Somewhere to stand there: room for them, and a floor. */
    private boolean room(Vec3d p) {
        net.minecraft.util.math.Box box = getBoundingBox().offset(p.subtract(getPos()));
        return getWorld().isSpaceEmpty(this, box.offset(0, 0.55, 0)) && !getWorld().isSpaceEmpty(this, box.offset(0, -0.7, 0));
    }

    /**
     * With them, the way anybody walks with a friend: at their shoulder, a moment after they've really set off, at whatever
     * pace they go. Where there's no room abreast (a doorway, an alley, a roof's edge), close behind, the way they went; and where they
     * climbed, vaulted or jumped, it does just what they did, once they're over it. Up where there's no following, it waits below.
     */
    private void keepUp(LivingEntity f) {
        Vec3d at = f.getPos();
        Trail trail = Trail.of(f);
        if (friendWas == null || age - mindedAt > 5 || at.squaredDistanceTo(friendWas) > 16) { // (back from a fight, or they've been put somewhere else)
            mark = -1;
            friendPace = Vec3d.ZERO;
            goes = 0;
            friendWas = at;
            friendWay = Vec3d.fromPolar(0, f.getYaw());
            gotAt = age;
            gotTo = getPos();
        }
        mindedAt = age;
        friendPace = friendPace.lerp(at.subtract(friendWas).multiply(1, 0, 1), 0.22);
        friendWas = at;
        double pace = friendPace.length(), d = distanceTo(f);
        friendOff = pace > 0.05 ? friendOff + 1 : 0;
        // (Where they look counts for more than where they step: beside them is where they see it.)
        Vec3d looks = Vec3d.fromPolar(0, f.getYaw()), to0 = getPos().subtract(at).multiply(1, 0, 1);
        outOfSight = pace <= 0.05 && d < 9 && to0.lengthSquared() > 0.01 && (to0.normalize().dotProduct(looks) < 0.3 || Math.abs(at.y - getY()) < 2.4 && !canSee(f) || f.isOnGround() && Math.abs(at.y - getY()) > 1.2) ? outOfSight + 1 : 0;
        if (pace > 0.05 || outOfSight > 30) {
            Vec3d way = pace > 0.05 ? looks.add(friendPace.normalize().multiply(0.6)) : looks;
            friendWay = friendWay.lerp(way.lengthSquared() < 0.05 ? looks : way.normalize(), 0.16);
            friendWay = friendWay.lengthSquared() < 0.05 ? looks : friendWay.normalize();
        }
        if (trail != null && !trail.has(mark)) mark = trail.newest();
        // Lost them (somewhere it couldn't follow): there again, just behind, where nobody's looking. (Never up beside them on something.)
        lagged = d > 12 ? lagged + 1 : 0;
        if (d > 40 || lagged > 100 && Math.abs(at.y - getY()) < 2.4) {
            Vec3d look = Vec3d.fromPolar(0, f.getYaw());
            boolean seen = d < 24 && getPos().subtract(at).normalize().dotProduct(look) > 0.35 && canSee(f);
            for (double back = 5; !seen && f.isOnGround() && back > 1; back -= 1.2) {
                Vec3d p = at.subtract(look.multiply(back));
                if (!room(p)) continue;
                refreshPositionAndAngles(p.x, p.y + 0.05, p.z, f.getYaw(), 0);
                friendWas = null;
                lagged = 0;
                return;
            }
        }
        // Whichever side of them it's already on; the next one takes the other, and any more a step behind those.
        int place = placeWith(f);
        Vec3d right = new Vec3d(-friendWay.z, 0, friendWay.x), off = getPos().subtract(at);
        double side = off.dotProduct(right);
        if (place > 0) {
            int first = 0;
            for (Dummy o : getWorld().getEntitiesByClass(Dummy.class, f.getBoundingBox().expand(24), o -> o != this && o.isAlive() && o.friend() == f && o.getId() < getId())) if (first == 0 || o.placeWith(f) == 0) first = o.flank;
            flank = place % 2 == 1 ? -first : first;
        } else if (Math.abs(side) > 0.9 && side * flank < 0) flank = side > 0 ? 1 : -1;
        double wide = 1.6, behind = -0.85 + 1.5 * (place / 2);
        Vec3d spot = at.add(right.multiply(wide * flank)).subtract(friendWay.multiply(behind)), ahead = spot.add(friendWay.multiply(Math.min(1.6, pace * 5)));
        boolean abreast = Math.abs(at.y - getY()) < 0.8 && d < 9 && f.isOnGround() && canSee(f) && room(spot) && room(ahead);
        if (abreast && guided()) { // (and it can walk there: nothing knee high between them)
            if (age - clearAt >= 4) {
                clearAt = age;
                clear = guide.straight(this, spot);
            }
            abreast = clear;
        }
        Trail.Step to = trail == null || abreast ? null : trail.at(mark);
        // Nowhere near their way any more (or it isn't theirs to take): the way there is on foot, and if there's none, below them.
        boolean off_ = !abreast && (to == null || Math.abs(to.at().y - getY()) > 1.4 || to.at().subtract(getPos()).horizontalLengthSquared() > 36);
        if (!abreast && !off_ && guided() && to.at().subtract(getPos()).horizontalLengthSquared() > 1.5) { // (something between it and their way: over that, or round)
            if (age - clearAt >= 4) {
                clearAt = age;
                clear = guide.straight(this, to.at());
            }
            off_ = !clear;
        }
        double gap = abreast ? spot.subtract(getPos()).horizontalLength()
            : off_ ? Math.max(0, d - 1.9) : Math.max(0, Math.max(d, trail.at(trail.newest()).far() - to.far() + to.at().distanceTo(getPos())) - 1.9);
        if (!along) {
            if (!(friendOff > 3 && gap > 0.4) && gap < 2.6 && !(outOfSight > 30 && gap > 0.8)) {
                goes = 0;
                if (!getNavigation().isIdle() || isSprinting()) stand();
                return;
            }
            along = true;
            gotAt = age;
            gotTo = getPos();
        }
        if (pace < 0.04 && gap < (abreast ? 0.6 : 0.9) && (abreast || !guided() || at.y - getY() > -1.2)) { // (they've stopped, and so has this one)
            along = trot = false;
            goes = 0;
            stand();
            return;
        }
        if (getPos().squaredDistanceTo(gotTo) > 1 || scaling()) {
            gotAt = age;
            gotTo = getPos();
        } else if (age - gotAt > 30 && gap > 2.5) { // can't get by there: round some other way
            detour = age + 40;
            gotAt = age;
        }
        if (off_ || age < detour) {
            goes = 0;
            bySome(f, d);
            return;
        }
        Vec3d want, next;
        if (abreast) {
            // As they go, and a little of whatever it takes to be where it should be.
            want = friendPace.add(spot.subtract(getPos()).multiply(1, 0, 1).multiply(pace < 0.04 ? 0.12 : 0.1));
            next = getPos().add(want.lengthSquared() < 1e-6 ? friendWay : want.normalize().multiply(2));
            if (trail != null) mark = trail.newest();
        } else {
            Trail.Wild w = trail.after(mark);
            int most = w != null ? w.from() : trail.safe();
            mark = Math.min(mark, most);
            while (mark < most && trail.at(mark).at().subtract(getPos()).horizontalLengthSquared() < 0.8 && Math.abs(trail.at(mark).at().y - getY()) < 1.3) mark++;
            to = trail.at(mark);
            double near = to.at().subtract(getPos()).horizontalLength();
            if (mark >= most && near < 0.45) {
                if (w == null) { // as far as it goes, till they're down off that, or up on it
                    hush(f);
                    return;
                }
                if (isOnGround() && myTurn(f)) copy(f, w);
                else hush(f);
                return;
            }
            next = to.at();
            want = new Vec3d(mark >= most && w != null ? Math.max(0.12, near * 0.3) : pace + (gap - 0.1) * 0.08, 0, 0);
        }
        double most = Math.max(0.6, pace * 1.4);
        goes += MathHelper.clamp(MathHelper.clamp(want.length(), 0, most) - goes, -0.05, 0.035);
        if (goes < 0.03) {
            setSprinting(false);
            return;
        }
        if (abreast) run(next, goes);
        else runOn(next, goes);
        trot = goes > (trot ? 0.2 : 0.27); // (a run stays one till it's plainly a walk again)
        if (isOnGround() && !scaling()) setSprinting(trot);
    }

    /** How long they've stood where they can't see it. */
    private int outOfSight;
    /** How far along their way it's got. */
    private int mark = -1;
    private BlockPos below;
    private int belowAt = -99;

    /** Stood where it is, looking at them. */
    private void hush(LivingEntity f) {
        goes = 0;
        trot = false;
        stand();
        legs(Vec3d.ZERO, 0, false);
        getLookControl().lookAt(f, 20, 30);
    }

    /** To them by whatever way there is on foot; if there's none, to somewhere under them, to wait. */
    private void bySome(LivingEntity f, double d) {
        if (!guided()) {
            if (age % 10 == 0) walkTo(f.getPos(), d > 5);
            return;
        }
        stood(f);
        double speed = d > 6 ? 0.36 : 0.24;
        if (below == null) {
            int how = guide.after(this, foeStood, speed);
            if (how == 0) setSprinting(speed > 0.3);
            else if (how == 1) { // (there: with them again)
                mark = Integer.MIN_VALUE;
                detour = 0;
            } else if (how < 0) {
                below = under(f);
                belowAt = age;
            } else hush(f);
            return;
        }
        if (age - belowAt > 60) { // (and every so often, is there a way now?)
            below = null;
            return;
        }
        if (below.getSquaredDistance(getPos()) < 2 || guide.after(this, below, speed) != 0) hush(f);
        else setSprinting(speed > 0.3);
    }

    /** Somewhere to stand on its own level, as near under them as there is. */
    private BlockPos under(LivingEntity f) {
        BlockPos best = getBlockPos();
        double b = 1e9;
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = -1; y <= 1; y++) {
            BlockPos p = BlockPos.ofFloored(f.getX() + x, getY() + y, f.getZ() + z);
            double q = x * x + z * z + 0.05 * p.getSquaredDistance(getPos());
            if (q < b && !solid(p) && !solid(p.up()) && solid(p.down())) {
                b = q;
                best = p;
            }
        }
        return best;
    }

    // ---- doing as they did ----

    private Trail copied;
    private Trail.Wild copying;
    private int copyAt;
    private Vec3d copyOff = Vec3d.ZERO, copyLast = Vec3d.ZERO;

    public boolean copying() {
        return dataTracker.get(COPY);
    }

    /** One at a time: whoever else is going up after them has got well ahead. */
    private boolean myTurn(LivingEntity f) {
        for (Dummy o : getWorld().getEntitiesByClass(Dummy.class, getBoundingBox().expand(12), o -> o != this && o.copying() && o.friend() == f)) if (o.copyAt - mark < 16 && o.copyAt >= mark) return false;
        return true;
    }

    private void copy(LivingEntity f, Trail.Wild w) {
        copied = Trail.of(f);
        copying = w;
        copyAt = w.from();
        copyOff = getPos().subtract(copied.at(copyAt).at());
        copyLast = Vec3d.ZERO;
        getNavigation().stop();
        offWall();
        noClip = true;
        setNoGravity(true);
        dataTracker.set(COPY, true);
    }

    /** A tick of it: where they were, as they were, and whatever they did just then. */
    private void copyTick() {
        LivingEntity f = friend();
        boolean broken = down() > 0 || Grapple.busy(this) || Fighting.juggled(this) || f == null && !ownWay || !copied.has(copyAt) && copyAt <= copying.to();
        if (broken || copyAt > copying.to()) {
            Trail.Wild on = broken || ownWay ? null : copied.after(copyAt - 1);
            if (on != null && on.from() - copyAt < 12 && f.getPos().squaredDistanceTo(copied.at(on.to()).at()) > 1.2) { // (straight on into the next)
                copying = on;
            } else {
                copyEnd(broken);
                return;
            }
        }
        Trail.Step s = copied.at(copyAt);
        int left = copying.to() - copyAt;
        // Not down right on top of them: beside where they stand.
        if (left == 8 && !ownWay && f.getPos().subtract(copied.at(copying.to()).at()).horizontalLength() < 1.1) {
            Vec3d end = copied.at(copying.to()).at(), way = Vec3d.fromPolar(0, copied.at(copying.to()).yaw());
            for (Vec3d o : new Vec3d[] {new Vec3d(-way.z, 0, way.x), new Vec3d(way.z, 0, -way.x), way.negate()}) if (room(end.add(o))) {
                copyLast = o.multiply(1 / 8.0);
                break;
            }
        }
        copyOff = left < 8 ? copyOff.add(copyLast) : copyOff.multiply(0.7);
        Vec3d p = s.at().add(copyOff);
        setVelocity(p.subtract(getPos()));
        setPosition(p);
        fallDistance = 0;
        setOnGround(s.ground());
        setSprinting(s.sprint());
        setPose(s.pose());
        setYaw(s.yaw());
        setBodyYaw(s.yaw());
        setHeadYaw(s.head());
        setPitch(s.pitch());
        velocityModified = true;
        for (int[] a : s.acts()) if (a[0] == 0) tell(a[1], a[2]);
        else Fighting.dodgeOf(this, a[1]);
        copyAt++;
    }

    /** What it's at is its own, and nobody else's way followed. */
    private boolean ownWay;

    /**
     * Over something, up onto it or across a gap to there, the way a player does it. how: 1 a vault (a hand on top of it), 2 a jump
     * and a second one with a flip in it, 3 a leap in one stride. top: how high the top of what's between is.
     */
    public void clear(Vec3d to, int how, double top) {
        if (copied != null || !isOnGround()) return;
        Vec3d at = getPos(), flat = to.subtract(at).multiply(1, 0, 1);
        if (flat.lengthSquared() < 0.01) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-flat.x, flat.z));
        java.util.List<Trail.Step> all = new java.util.ArrayList<>();
        int first = how == 2 ? 6 : 0;
        double y0 = at.y, v = 0.42;
        for (int t = 0; t < first; t++) {
            y0 += v;
            v = (v - 0.08) * 0.98;
            all.add(own(at.add(flat.multiply(0.24 * (t + 1) / first)).withAxis(net.minecraft.util.math.Direction.Axis.Y, y0), yaw, false, java.util.List.of()));
        }
        double from = first > 0 ? 0.24 : 0, peak = Math.max(Math.max(y0, to.y) + (how == 3 ? 0.55 : 0.4), top + (how == 2 ? 0.2 : 0.06));
        double up = Math.sqrt(2 * (peak - y0) / 0.08), down = Math.sqrt(2 * (peak - to.y) / 0.08);
        int n = Math.max(how == 1 ? 11 : 8, (int) Math.ceil(up + down));
        up = up / (up + down) * n;
        for (int t = 1; t <= n; t++) {
            double k = t <= up ? 1 - t / up : (t - up) / (n - up), y = peak - (peak - (t <= up ? y0 : to.y)) * k * k;
            java.util.List<int[]> acts = t > 1 ? java.util.List.of() : java.util.List.of(how == 2 ? new int[] {1, 16, 0} : new int[] {0, 1, how == 3 ? 5 + random.nextInt(2) : random.nextInt(4) == 0 ? 2 : random.nextInt(2)});
            all.add(own(at.add(flat.multiply(from + (1 - from) * t / n)).withAxis(net.minecraft.util.math.Direction.Axis.Y, y), yaw, t == n, acts));
        }
        copied = Trail.made(all);
        copying = new Trail.Wild(0, all.size() - 1);
        ownWay = true;
        copyAt = 0;
        copyOff = copyLast = Vec3d.ZERO;
        getNavigation().stop();
        offWall();
        noClip = true;
        setNoGravity(true);
        dataTracker.set(COPY, true);
    }

    private static Trail.Step own(Vec3d at, float yaw, boolean ground, java.util.List<int[]> acts) {
        return new Trail.Step(at, yaw, yaw, 0, ground, true, net.minecraft.entity.EntityPose.STANDING, acts, 0);
    }

    private void copyEnd(boolean broken) {
        if (!ownWay) mark = copyAt;
        ownWay = false;
        dataTracker.set(COPY, false);
        noClip = false;
        setNoGravity(false);
        setPose(net.minecraft.entity.EntityPose.STANDING);
        tell(0, 0);
        Trail.Step end = copied.has(copyAt - 1) ? copied.at(copyAt - 1) : null;
        if (!broken && end != null && !room(getPos())) setPosition(end.at());
        copied = null;
        copying = null;
        gotAt = age;
        gotTo = getPos();
        below = null;
    }

    private void tell(int mode, int side) {
        for (net.minecraft.server.network.ServerPlayerEntity p : net.fabricmc.fabric.api.networking.v1.PlayerLookup.tracking(this))
            if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, KataNet.ActOf.ID)) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new KataNet.ActOf(getId(), mode, side));
    }

    public boolean wary() {
        return dataTracker.get(WARY);
    }

    /** Told each time it's looked, and there's someone in front of it squared up to it (every five ticks): it takes a moment to be sure. */
    void facedBy(net.minecraft.server.network.ServerPlayerEntity p) {
        if (foe != null || down() > 0 || friendly(p)) return;
        warySeen = age <= waryUntil ? warySeen + 1 : 1;
        waryUntil = age + 24;
        if (warySeen < 3) return;
        if (!wary()) dataTracker.set(WARY, true);
        getLookControl().lookAt(p, 20, 20);
    }

    /** Has a life of its own to go about (someone in the street): it isn't for squaring up to. */
    boolean living() {
        return life != null;
    }

    /** In a fight with someone (even someone too far off for this screen to have loaded). */
    public boolean inFight() {
        return getWorld().isClient ? dataTracker.get(FOE) >= 0 : foe != null;
    }

    /** Ticks since it last had anyone to fight. */
    public int sinceFight() {
        return foe != null ? 0 : age - foughtAt;
    }

    /** Who it's fighting, on either side (null for no one). */
    public LivingEntity foe() {
        if (!getWorld().isClient) return foe;
        int id = dataTracker.get(FOE);
        return id >= 0 && getWorld().getEntityById(id) instanceof LivingEntity l ? l : null;
    }
    private int calmTill; // (no fight up to then)
    private int calmAt, guardAt = -999, guardUntil, raiseAt = -1, cooldown = 40, contactAt = -1;
    private Fighting.Move swing;
    private int stuck, string, airCooldown, dodgeAt = -1, dodgeDir;
    /** Whose strike it means to get out of the way of. */
    private LivingEntity dodgeOf;
    /** The lunge behind its strike: how far it still carries it in, over how many ticks. */
    private double lungeLeft;
    private int retreatUntil, circle = 1, reelUntil;
    private int lungeTicks;
    private boolean secondJump;

    public Dummy(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        setPersistent();
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return MobEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 40)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
            .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40)
            .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder b) {
        super.initDataTracker(b);
        b.add(GUARD, false);
        b.add(WARY, false);
        b.add(COPY, false);
        b.add(NERVE, 0);
        b.add(MOVE, -1);
        b.add(MOVE_AT, 0);
        b.add(DOWN, 0);
        b.add(SPLAT, 0);
        b.add(SPLAT_DIR, 0);
        b.add(STAGGER, 0);
        b.add(REACT_AT, -999);
        b.add(REACT, 0);
        b.add(KNOCKS, 0);
        b.add(FALL, 0);
        b.add(KNOCK_V, Fighting.packVelocity(Vec3d.ZERO));
        b.add(BLOCK, 0);
        b.add(FOE, -1);
        b.add(LOOK, 0);
        b.add(DOING, 0);
        b.add(WAYS, 0);
        b.add(FRIEND, -1);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 10));
    }

    // ---- what the client shows ----

    public boolean guarding() {
        return dataTracker.get(GUARD);
    }

    public int guardAge() {
        return guarding() ? age - guardAt : 999;
    }

    public int move() {
        return dataTracker.get(MOVE);
    }

    public int moveAge() {
        return getWorld().isClient ? age - cMoveAt : age - dataTracker.get(MOVE_AT);
    }

    // The server's clock isn't this screen's (a body's age starts again from 0 each time this screen
    // loads it: joining, respawning, coming back into range), so on a screen a move's and a reaction's
    // start are taken from when the screen hears of them, not from the server's tick numbers.
    private int cMoveAt, cReactAt = -9999, lastMoveAt = Integer.MIN_VALUE;

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (!getWorld().isClient) return;
        if (MOVE_AT.equals(data)) {
            int v = dataTracker.get(MOVE_AT), d = v - lastMoveAt;
            // A small step on is the same move held a beat (a hit-stop); anything else is a new one, from now.
            cMoveAt = lastMoveAt != Integer.MIN_VALUE && d > 0 && d <= 5 ? cMoveAt + d : age;
            lastMoveAt = v;
        } else if (REACT_AT.equals(data)) {
            cReactAt = dataTracker.get(REACT_AT) == -999 ? -9999 : age;
        }
    }

    public int down() {
        return dataTracker.get(DOWN);
    }

    public int splatted() {
        return dataTracker.get(SPLAT);
    }

    public net.minecraft.util.math.Direction splatWall() {
        return net.minecraft.util.math.Direction.fromHorizontal(dataTracker.get(SPLAT_DIR));
    }

    private int knockedAt = -999, splatAt, splatOf = -1;
    /** Its body (as a player's screen sees it) has come to rest since it went down. */
    private boolean bodyRested = true;
    /** When there was last word of where its body is. */
    private int wordAt = -999;
    /** How long each way up takes (ticks), by Ragdoll's numbers for them: sat up, kipped up, rolled over and up, pushed up, sprung up, back and up,
     *  righted in water. It's down here for just as long as it's seen getting up. */
    public static final int[] UP_TICKS = {21, 15, 23, 21, 16, 22, 18};

    /** Slammed into the ground for good: down, stunned, a while before it can get up. */
    void embed() {
        knockedAt = age;
        dataTracker.set(DOWN, Math.max(down(), 50));
    }

    /**
     * Its body (flying from a knock or a throw) has met a wall: stuck against it, stunned, back to it. It
     * can be hit there (lights keep it there a beat longer; a knockdown sends it flying again) or grabbed off.
     */
    void splat(net.minecraft.util.math.Direction wall, double speed) {
        if (down() <= 0 || splatted() > 0 || age - knockedAt > 60 || splatOf == knockedAt || Grapple.busy(this)) return;
        splatOf = knockedAt; // (once a flight: every screen that sees it says so, some of them late)
        // Still down (its body stays limp, stuck there as it hit; then it drops off and gets up).
        dataTracker.set(DOWN, Math.max(down(), 120));
        dataTracker.set(SPLAT, 30);
        dataTracker.set(SPLAT_DIR, wall.getHorizontal());
        splatAt = age;
        setNoGravity(true);
        setVelocity(Vec3d.ZERO);
        velocityModified = true;
        getNavigation().stop();
        Walls.slam(this, Math.max(0.3, speed), wall);
        if (speed > 0.25) damage(getDamageSources().flyIntoWall(), (float) Math.min(6, speed * 6));
    }

    private int crashedAt = -99;

    /** What crashing into something at that speed does to it: as a wall would (false: it's only just hit something). */
    boolean hurtBy(double speed) {
        if (age - crashedAt < 10) return false;
        crashedAt = age;
        if (speed > 0.25) damage(getDamageSources().flyIntoWall(), (float) Math.min(6, speed * 6));
        return true;
    }

    public int staggered() {
        return dataTracker.get(STAGGER);
    }

    public int blockKind() {
        return dataTracker.get(BLOCK);
    }

    /**
     * Its health really runs down and it can be beaten (every fighter in town). A bout's bot is set
     * up by the bout (respawn off: the bout decides what a knockout means); the rest, put down, come
     * back at their spot a while later.
     */
    public boolean mortal = true;
    /** A sparring partner (/kata spar): gone once it's beaten or left alone. */
    public boolean spar;
    /**
     * A training dummy (/kata dummy): lets a fight go after ten quiet seconds, walks back to its spot and
     * rests. Everyone else is a fighter: it keeps after you until you're down, gone, far off or long out of
     * its sight, and stays where the fight left it.
     */
    public boolean training;
    /** Ticks its foe has been out of its sight. */
    private int unseen;
    public boolean respawn = true;
    /** How good it is: 0 shodan, 1 normal, 2 expert (the town's), 3 master. Reads, reactions, parries, counters. */
    public int skill = 2;
    /** When the one it's fighting last threw heavies at it (to read a string of them). */
    private int heavySeenAt = -999, heavyRun;
    /** Knocked flying again while already down: once per time it's down. */
    private boolean relaunched;

    private static final java.util.List<Object[]> COMING_BACK = new java.util.ArrayList<>();

    @Override
    public void onDeath(DamageSource source) {
        if (!getWorld().isClient) giveFall();
        super.onDeath(source);
        if (!getWorld().isClient && respawn && home != null && getWorld() instanceof net.minecraft.server.world.ServerWorld sw)
            COMING_BACK.add(new Object[] {sw, home, getCustomName(), sw.getServer().getTicks() + 600, look(), getScale(), side, together, skill});
        if (Grapple.busy(this)) Grapple.letGo(this);
    }

    /** Every server tick: the beaten ones come back at their spots (30 seconds on). */
    public static void comeBack(net.minecraft.server.MinecraftServer server) {
        if (COMING_BACK.isEmpty()) return;
        int now = server.getTicks();
        for (var it = COMING_BACK.iterator(); it.hasNext(); ) {
            Object[] c = it.next();
            if (now < (int) c[3]) continue;
            it.remove();
            var sw = (net.minecraft.server.world.ServerWorld) c[0];
            BlockPos at = (BlockPos) c[1];
            Dummy d = new Dummy(KataEntities.DUMMY, sw);
            d.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            d.setHome(at);
            if (c[2] instanceof net.minecraft.text.Text name) d.setCustomName(name);
            d.setLook((int) c[4]);
            d.setSize((float) c[5]);
            d.side = (String) c[6];
            d.together = (int) c[7];
            d.skill = (int) c[8];
            sw.spawnEntity(d);
        }
    }

    public int fallOf() {
        return dataTracker.get(FALL);
    }

    /** Whether that player's word on where its body is counts (anyone's, if the one it's with has gone). */
    boolean fallWith(net.minecraft.server.network.ServerPlayerEntity p) {
        return p.getId() == fallOf() || !(getWorld().getEntityById(fallOf()) instanceof PlayerEntity o) || o.squaredDistanceTo(this) > 48 * 48;
    }

    /** The nearest player with it in sight: one who's in the world if there is one, else somebody only looking on (a spectator's game can work out a fall as well as any). */
    private PlayerEntity watcher() {
        PlayerEntity in = getWorld().getClosestPlayer(this, 64);
        return in != null ? in : getWorld().getClosestPlayer(getX(), getY(), getZ(), 64, e -> true);
    }

    /** Whose fall it is: the player who sent it, else the nearest one. */
    private void giveFall() {
        PlayerEntity o = getAttacker() instanceof PlayerEntity a && a.squaredDistanceTo(this) < 32 * 32 ? a : watcher();
        dataTracker.set(FALL, o == null ? 0 : o.getId());
    }

    public int knocks() {
        return dataTracker.get(KNOCKS);
    }

    public Vec3d knockVelocity() {
        return Fighting.unpackVelocity(dataTracker.get(KNOCK_V));
    }

    public int reaction() {
        return dataTracker.get(REACT);
    }

    public int reactionAge() {
        return getWorld().isClient ? age - cReactAt : age - dataTracker.get(REACT_AT);
    }

    public boolean fighting() {
        return foe != null || move() >= 0 || guarding();
    }

    // ---- being hit ----

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (!getWorld().isClient && out() && !source.isOf(DamageTypes.GENERIC_KILL) && !source.isOf(DamageTypes.OUT_OF_WORLD)) return false;
        if (!getWorld().isClient && doing() != 0) rise();
        if (source.isOf(DamageTypes.GENERIC_KILL) || source.isOf(DamageTypes.OUT_OF_WORLD)) return super.damage(source, amount);
        if (!getWorld().isClient && source.getAttacker() instanceof LivingEntity f && f != this && friendly(f)) return false; // (a friend's stray blow)
        if (!getWorld().isClient && source.getAttacker() instanceof LivingEntity l && l != this) {
            if (l instanceof PlayerEntity && friend != null) {
                if (!l.getUuid().equals(strayBy) || age - strayAt > 120) strays = 0;
                strayBy = l.getUuid();
                strays++;
                strayAt = age;
            }
            provoke(l);
            taken += amount;
            if (down() > 0 && !relaunched) {
                // Hit while it's down: knocked flying again, and it stays down longer (once: it isn't kept
                // on the floor by being hit over and over).
                relaunched = true;
                bodyRested = false; // (flying again: it's up when that's come to rest, not before)
                knockedAt = age;
                Vec3d away = getPos().subtract(l.getPos()).multiply(1, 0, 1);
                away = away.lengthSquared() < 1e-4 ? Vec3d.ZERO : away.normalize();
                setVelocity(getVelocity().add(away.multiply(0.25 + amount * 0.05)).add(0, 0.2, 0));
                velocityModified = true;
                dataTracker.set(KNOCK_V, Fighting.packVelocity(getVelocity()));
                dataTracker.set(DOWN, Math.max(down(), 40));
                dataTracker.set(KNOCKS, dataTracker.get(KNOCKS) + 1);
            }
        }
        if (!getWorld().isClient && Finisher.busy(this) && !Finisher.ending()) return false;
        // Never knocked out: a hit that would finish it resets it instead.
        if (mortal) return super.damage(source, amount); // a real fighter: it can be beaten
        if (Finisher.ending()) { // (worn down and finished, for the practice of it: good as new)
            setHealth(getMaxHealth());
            return super.damage(source, 0.01f);
        }
        if (Fighting.finishing()) return super.damage(source, amount);
        if (amount >= getHealth() - 0.5f) setHealth(getMaxHealth());
        return super.damage(source, Math.min(amount, getMaxHealth() - 1));
    }

    /** Fight this one (a tournament bout): set on them, and stays set for as long as it's told to again within ticks. */
    public void engage(LivingEntity by, int ticks) {
        provoke(by);
        foughtAt = age;
        calmAt = age + ticks;
    }

    /** Kept down (a grapple's drag): limp for at least this long. */
    public void keepDown(int ticks) {
        dataTracker.set(DOWN, Math.max(down(), ticks));
    }

    // ---- on a set (see Stage): it does what it's told on the tick it's told, and nothing of its own ----

    private boolean acting, directed;
    private Vec3d goTo;
    private double goPace;

    public boolean acting() {
        return acting;
    }

    /** Told what to do in the middle of a real fight (and let go again): as on a set, but it can be hurt. */
    public void direct(boolean on) {
        acting = directed = on;
        goTo = null;
        if (on) setGuard(false);
    }

    /** Ticks till the strike it's throwing lands, or -1. */
    public int strikeIn() {
        return swing == null || contactAt < age ? -1 : contactAt - age;
    }

    /** Thrown, now: this, at them, stepping in from as far off as it has to. */
    public void actStrike(LivingEntity on, Fighting.Move m, float power) {
        if (swing != null && foe != null && contactAt == age + 1) hit(foe, swing); // (the one before lands this very tick)
        rise();
        goTo = null;
        setSprinting(false);
        foe = on;
        dataTracker.set(FOE, on.getId());
        calmAt = age + 200;
        setYaw((float) Math.toDegrees(Math.atan2(-(on.getX() - getX()), on.getZ() - getZ())));
        bodyYaw = headYaw = getYaw();
        Fighting.setPoise(this, 1);
        cancelSwing();
        reelUntil = age;
        begin(on, m, distanceTo(on), power);
        lungeLeft = MathHelper.clamp(distanceTo(on) - (m.leg() ? 1.35 : 1.0 + (WeaponMoves.of(m) == null ? 0 : 0.6 * net.pglol.kata.api.Arms.reach(this, true))), 0, 3);
    }

    void actGuard(LivingEntity by, int ticks, int side) {
        rise();
        goTo = null;
        foe = by;
        dataTracker.set(FOE, by.getId());
        dataTracker.set(BLOCK, side);
        setGuard(true);
        guardUntil = age + ticks;
    }

    /** Out of the way: 0 back, 1 under it, 2 left, 3 right. */
    void actDodge(LivingEntity by, int way) {
        rise();
        goTo = null;
        foe = by;
        dataTracker.set(FOE, by.getId());
        dodgeDir = way;
        dodgeNow();
    }

    /** Over to there, at so many blocks a tick (a run from 0.2 on). */
    public void actGo(Vec3d to, double pace) {
        if (pace >= 0.2) rise();
        goTo = to;
        goPace = pace;
    }

    private void act() {
        if (!isAlive()) return; // (finished: it stays that way)
        if (!directed) setHealth(getMaxHealth());
        if (goTo != null) {
            if (goTo.subtract(getPos()).horizontalLength() < Math.max(0.25, goPace)) goTo = null;
            else if (goPace < 0.2) stroll(goTo, goPace);
            else run(goTo, goPace);
        } else if (wall == 0) {
            setSprinting(false);
            runFacing = Float.NaN;
            if (foe != null) face(foe);
            else if (isOnGround() && !Fighting.sliding(this)) setVelocity(getVelocity().multiply(0.5, 1, 0.5));
        }
    }

    /** Leave off whoever it's fighting (a referee's "yame"). */
    public void calm() {
        dealt = taken = 0;
        foe = null;
        dataTracker.set(FOE, -1);
        cancelSwing();
        getNavigation().stop();
    }

    /** Where it walks back to when it's done fighting. */
    public void setHome(BlockPos p) {
        home = p;
    }

    private void provoke(LivingEntity by) {
        if (out() || friendly(by) || stray(by)) return;
        Life now = over != null ? over : life;
        if (now != null && !now.provoked(this, by)) return;
        foughtAt = age;
        // Its own side sees it happen: they're in it too.
        if (foe != by && !side.isEmpty() && !getWorld().isClient) {
            foe = by; // (first, so it doesn't come back round)
            for (Dummy d : getWorld().getEntitiesByClass(Dummy.class, getBoundingBox().expand(14), d -> d != this && d.foe == null && side.equals(d.side) && d.isAlive() && d.canSee(this))) d.provoke(by);
        }
        foe = by;
        dataTracker.set(FOE, by.getId());
        calmAt = age + 200; // ten seconds of nothing and it lets it go
    }

    /** A strike is coming (a player's wind-up): try to get the guard up in time, like a person would. */
    void anticipate(LivingEntity by, Fighting.Move m, int contactTicks, boolean rightLimb) {
        if (friendly(by) || acting) return;
        provoke(by);
        if (foe == null) return; // (not a fighter: see their Life)
        sawStrike(m, contactTicks);
        if (down() > 0 || staggered() > 0 || move() >= 0) return;
        evadeOrGuard(by, m, contactTicks, rightLimb);
    }

    /** Just the two of them in it. */
    private boolean alone(LivingEntity by) {
        return pack(by) == 0 && Flow.foes(this).size() < 2;
    }

    /** Meet it where it's coming: a kick checked with the knee; a hand strike with the arm on that side (their right comes in on its left). */
    private void blockSide(LivingEntity by, Fighting.Move m, boolean rightLimb) {
        boolean lowKick = m.leg() && m.path() != Fighting.Path.FRONT_KICK && m.path() != Fighting.Path.SIDE_KICK && m.path() != Fighting.Path.BACK_KICK && m.path() != Fighting.Path.DROPKICK;
        if (lowKick) dataTracker.set(BLOCK, 3);
        else if (m.leg()) dataTracker.set(BLOCK, 0);
        else {
            double ay = Math.toRadians(by.getYaw());
            Vec3d hand = by.getPos().add(-Math.cos(ay) * (rightLimb ? 0.35 : -0.35), 0, -Math.sin(ay) * (rightLimb ? 0.35 : -0.35));
            double my = Math.toRadians(bodyYaw);
            Vec3d to = hand.subtract(getPos());
            boolean onRight = to.x * -Math.cos(my) + to.z * -Math.sin(my) > 0;
            dataTracker.set(BLOCK, onRight ? 1 : 2);
        }
    }

    /** Where its knocked-down body came to rest (seen on a player's screen): it gets up there. */
    void settleAt(Vec3d at, int rising, int knock) {
        wordAt = age;
        boolean resting = rising >= 0 && knock == (short) knocks(); // (up out of this fall, not word of the one before)
        if (down() <= 0 || getPos().squaredDistanceTo(at) > 12 * 12) return;
        // Never through a wall: where its body is said to be, but no further than the first thing in the way.
        Vec3d from = getPos().add(0, 0.6, 0), to = at.add(0, 0.6, 0);
        var hit = getWorld().raycast(new net.minecraft.world.RaycastContext(from, to, net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, this));
        if (hit.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK && to.squaredDistanceTo(from) > 1e-4) {
            Vec3d back = hit.getPos().subtract(to.subtract(from).normalize().multiply(0.35));
            at = new Vec3d(back.x, at.y, back.z);
        }
        // Stand where the body lies (lifted out of the floor it's lying on, if need be).
        for (double up = 0; up <= 1.5; up += 0.1) {
            Vec3d spot = at.add(0, up, 0);
            if (getWorld().isSpaceEmpty(this, getBoundingBox().offset(spot.subtract(getPos())))) {
                refreshPositionAndAngles(spot.x, spot.y, spot.z, getYaw(), getPitch());
                setVelocity(Vec3d.ZERO);
                break;
            }
        }
        getNavigation().stop();
        // While it's flying the dummy goes with its body; at rest, getting up takes a moment, then it's back on its feet.
        if (resting && Pummel.under(this)) return; // (not while there's somebody on top of it)
        if (resting) bodyRested = true;
        // Exactly as long as is left of what they're seen doing.
        if (resting && (grounded() || isTouchingWater())) dataTracker.set(DOWN, 2 + (int) Math.ceil(UP_TICKS[Math.min(rising / 2000, UP_TICKS.length - 1)] * (1 - Math.min(1000, rising % 2000) / 1000.0)));
    }

    /** Something under it (on the ground, or within a hand's breadth of it). */
    private boolean grounded() {
        return isOnGround() || !getWorld().isSpaceEmpty(this, getBoundingBox().offset(0, -0.15, 0));
    }

    void blocked(int side) {
        heldOff();
        react(side > 0 ? BLOCK_R : BLOCK_L);
        foeStrikeEnd = Math.min(foeStrikeEnd, age + 2); // they're recovering now: a counter's window
        guardUntil = Math.max(guardUntil, age + 10);
        // The better it is, the sooner it hits back off a block.
        if (skill >= 2) cooldown = Math.min(cooldown, 4 - skill);
        else if (unanswered >= 3 && foe != null && alone(foe)) cooldown = Math.min(cooldown, 4 - skill); // (enough of that)
    }

    private void heldOff() {
        held = age - heldAt > 45 ? 1 : held + 1;
        heldAt = age;
    }

    void parried(boolean kick) {
        heldOff();
        react(kick ? CATCH : PARRY);
        // It parried you: straight back in with the riposte (the counter's open for it too).
        cooldown = Math.min(cooldown, 2);
        phase(Phase.EXCHANGE);
        strikeReadyAt = age + 1;
        string = Math.max(string, 1);
    }

    void guardBroken() {
        setGuard(false);
        react(BROKEN);
        stagger(12);
    }

    void stagger(int ticks) {
        dataTracker.set(STAGGER, ticks);
        cancelSwing();
        setGuard(false);
        raiseAt = -1;
    }

    /** Hit: whatever it was throwing is gone, and it can't throw again for a moment (it can still guard). */
    /** Its strike just landed: held where it met for the hit-stop (the swing and the string wait with it). */
    void hitStop(int ticks) {
        if (swing == null) return;
        unanswered = 0; // (one back)
        dataTracker.set(MOVE_AT, dataTracker.get(MOVE_AT) + ticks);
        cooldown += ticks;
        lungeLeft = 0;
        setVelocity(0, getVelocity().y, 0);
        velocityModified = true;
    }

    /** Hits taken on the trot with none of its own in between, one on one: the more, the harder it works to get out of it. */
    private int unanswered;

    /** Its blow went through nothing and it's gone on after it: no strike, no guard, no step out for that long. */
    public void opened(int ticks) {
        cancelSwing();
        setGuard(false);
        raiseAt = dodgeAt = meetAt = -1;
        openTill = age + ticks;
        reelUntil = Math.max(reelUntil, openTill);
        cooldown = Math.max(cooldown, ticks);
        strikeReadyAt = Math.max(strikeReadyAt, openTill);
        string = 0;
        lungeTicks = 0;
    }

    private int openTill, steppedAt = -99;

    void flinch(int ticks) {
        unanswered = age - hurtAt > 50 ? 1 : unanswered + 1;
        hurtAt = age; // rattled: it reads what comes next worse for a moment
        // Reeling: it goes where the hit sent it (its own feet don't cancel the push), a player's way.
        reelUntil = age + Math.min(ticks, 10);
        lungeTicks = 0;
        cancelSwing();
        cooldown = Math.max(cooldown, ticks);
        string = 0;
    }

    /** Taken into a finisher: whatever it was doing is over. */
    void staged() {
        cancelSwing();
        setGuard(false);
        raiseAt = dodgeAt = -1;
        lungeTicks = 0;
        getNavigation().stop();
    }

    /** Nothing more keeping it down: up from where it lies. */
    public void settled() {
        bodyRested = true;
        dataTracker.set(DOWN, 26);
    }

    void knockdown(Vec3d v) {
        giveFall();
        knockedAt = age;
        bodyRested = false;
        if (splatted() > 0) setNoGravity(false);
        dataTracker.set(SPLAT, 0); // off the wall it was stuck to, flying again
        setVelocity(v);
        velocityModified = true;
        dataTracker.set(KNOCK_V, Fighting.packVelocity(v));
        dataTracker.set(KNOCKS, dataTracker.get(KNOCKS) + 1); // (every fall its own number: already down, held or dragged, it's flung again)
        dataTracker.set(DOWN, 200); // down until its body is seen to come to rest (then it gets up), ten seconds at most
        cancelSwing();
        setGuard(false);
        raiseAt = -1;
        getNavigation().stop();
    }

    private void react(int kind) {
        dataTracker.set(REACT, kind);
        dataTracker.set(REACT_AT, age);
    }

    private void setGuard(boolean on) {
        if (on && !guarding()) guardAt = age;
        dataTracker.set(GUARD, on);
    }

    private void cancelSwing() {
        swing = null;
        contactAt = -1;
        dataTracker.set(MOVE, -1);
    }

    // ---- thinking ----

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) return;
        if (seat != null || doing() != 0) {
            if (foe != null || (down() > 0 || staggered() > 0) && doing() != DAZED || Grapple.busy(this)) rise();
            else if (seat != null) hold();
        }
        if (home == null) home = getBlockPos();
        if (age % 20 == 1) dataTracker.set(NERVE, training ? 0 : skill);
        if (wary() && (age > waryUntil || down() > 0)) dataTracker.set(WARY, false);
        if (down() > 0) dataTracker.set(DOWN, down() - 1);
        else relaunched = false;
        // Never up again while still in the air, nor before the body's been seen to come to rest (it may have
        // flown on further than this entity, off a roof, down a slope): the get-up waits for the body.
        // (Nobody watching to say so: up after twelve seconds anyway.)
        if (down() > 0 && down() < 24 && (!grounded() && !isTouchingWater() || !bodyRested && age - knockedAt < 240)) dataTracker.set(DOWN, 24);
        // (Whoever's game was working its fall out has gone quiet: the nearest one's does.)
        if (down() > 0 && !bodyRested && age - Math.max(wordAt, knockedAt) > 30 && age % 20 == 0) {
            PlayerEntity o = watcher();
            dataTracker.set(FALL, o == null ? 0 : o.getId());
        }
        if (staggered() > 0) dataTracker.set(STAGGER, staggered() - 1);
        if (splatted() > 0) {
            // Stuck to the wall: sliding slowly down it; a blow keeps it there a beat longer.
            int left = splatted() - 1;
            if (hurtTime == maxHurtTime && hurtTime > 0 && age - splatAt < 60) left = Math.max(left, 12);
            if (Grapple.busy(this)) left = 0; // grabbed off it
            dataTracker.set(SPLAT, left);
            setVelocity(Vec3d.ZERO);
            fallDistance = 0;
            if (left <= 0) setNoGravity(false); // off it: down it goes
            velocityModified = true;
        }
        boolean busy = down() > 0 || splatted() > 0 || staggered() > 0 || Fighting.juggled(this) || age < openTill;
        if (Fighting.juggled(this) && guarding()) setGuard(false); // helpless in the air

        // The guard: up when it decided to raise it, down again a moment after nothing more comes.
        // Running, the hands are for running: no guard comes up till it's there.
        boolean running = isSprinting() && (phase == Phase.CHASE || leaving());
        if (running) raiseAt = -1;
        if (raiseAt >= 0 && age >= raiseAt && !busy && move() < 0) {
            raiseAt = -1;
            setGuard(true);
            guardUntil = age + 10 + random.nextInt(6);
        }
        if (guarding() && (age > guardUntil || busy || running)) setGuard(false);
        if (dodgeAt >= 0 && age >= dodgeAt) {
            dodgeAt = -1;
            // (Not while still reeling from a blow: the push it took would hold it where it stands, out of
            // reach of nothing yet untouchable.)
            // And only out of the way of something: a strike that's still coming, near enough to reach it.
            if (!busy && swing == null && age >= reelUntil && dodgeOf != null && Fighting.windingUp(dodgeOf) && distanceTo(dodgeOf) < 4) dodgeNow();
        }
        if (meetAt >= 0 && age >= meetAt) {
            if (meetAt == age && !busy && swing == null && foe != null && isOnGround() && age >= reelUntil && distanceTo(foe) < 3.2) begin(foe, meet, distanceTo(foe), 1);
            meetAt = -1;
        }
        if (airCooldown > 0) airCooldown--;

        if (foe == null) calmTill = age;
        // Its own strike: carried in behind it through the startup, then contact, then done.
        if (swing != null && lungeTicks > 0 && foe != null && isOnGround() && !busy) {
            Vec3d to = foe.getPos().subtract(getPos()).multiply(1, 0, 1);
            double dist = to.length();
            if (dist < (swing.leg() ? 1.4 : 1.1)) lungeLeft = 0; // there
            // Front-loaded: a burst in, tailing off into the strike.
            double step = lungeLeft * 2.0 / (lungeTicks + 1);
            lungeLeft -= step;
            lungeTicks--;
            if (dist > 1e-3) {
                Vec3d v = getVelocity();
                setVelocity(v.x * 0.25 + to.x / dist * step, v.y, v.z * 0.25 + to.z / dist * step);
                velocityModified = true;
            }
        } else if (swing == null) lungeTicks = 0;
        if (swing != null) {
            if (age == contactAt && foe != null && !busy) hit(foe, swing);
            // The hit can end the swing (parried, staggered, knocked down by a counter): check again.
            if (swing != null && moveAge() >= Math.round(swing.length() * 20)) cancelSwing();
        }

        // Calm: let it go after a while, or if they're gone or far off.
        if (foe != null && (age + getId()) % 5 == 0) unseen = canSee(foe) ? 0 : unseen + 5; // (a look costs a line through the world: not every tick)
        boolean letGo = training ? age > calmAt || foe != null && foe.squaredDistanceTo(this) > 20 * 20
            : foe != null && (foe.squaredDistanceTo(this) > 40 * 40 || unseen > 600);
        // (An ally's no business with a player who's left it and its friend alone for a few seconds: back to its friend's side.)
        if (foe instanceof PlayerEntity && friend() instanceof LivingEntity f && !meant(f, foe) && age - strayAt > 120) letGo = true;
        if (foe != null && (!foe.isAlive() || foe.isSpectator() || Meditation.untouchable(foe) || letGo
            || (foe instanceof PlayerEntity pl && pl.isCreative() && age > calmAt - 100))) {
            foe = null;
            dealt = taken = 0; // (a new fight starts even)
            dataTracker.set(FOE, -1);
        }

        if (copied != null) { // (half way up something: that first, whatever else there is)
            copyTick();
            return;
        }
        if (busy || Finisher.busy(this) || Pummel.giving(this)) return;
        if (acting) {
            act();
            return;
        }
        holdOn();
        if (life != null && (isTouchingWater() || wet > 0 && !isOnGround()) && !Grapple.busy(this) && !(foe != null && foe.isTouchingWater() && foe.distanceTo(this) < 5)) {
            outOfWater();
            return;
        }
        wet = 0;
        if (Grapple.busy(this)) getNavigation().stop(); // caught in a hold (or holding one): it goes where it's taken
        else if (foe != null) fight(foe);
        else {
            if (over != null) {
                over.tick(this);
                return;
            }
            if (mindFriend()) return;
            if (life != null) {
                life.tick(this);
                return;
            }
            if (spar && age - foughtAt > 200) {
                // The spar's over for it: off it walks, and it's gone only once nobody could see it go.
                PlayerEntity p = getWorld().getClosestPlayer(this, 128);
                if (p == null || p.squaredDistanceTo(this) > 24 * 24 && !p.canSee(this)) discard();
                else if (age % 20 == 0) {
                    Vec3d off = getPos().subtract(p.getPos()).multiply(1, 0, 1);
                    off = off.lengthSquared() < 1e-3 ? new Vec3d(1, 0, 0) : off.normalize();
                    for (float turn : new float[] {0, 0.8f, -0.8f, 1.6f, -1.6f}) {
                        walkTo(getPos().add(off.rotateY(turn).multiply(12)), false);
                        if (walking()) break;
                    }
                }
                return;
            }
            setSprinting(false);
            runFacing = Float.NaN;
            // A training dummy: back to its spot, then stands easy and rests. A fighter stays where it is.
            if (!training) home = getBlockPos();
            if (home != null && home.getSquaredDistance(getPos()) > 2.5) {
                if (age % 20 == 0) getNavigation().startMovingTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0.8);
            } else getNavigation().stop();
            // Rests only once it's been out of any fight a while (a bout's break, a referee's call is no rest).
            if (age % 20 == 0 && hurtTime == 0 && getHealth() < getMaxHealth() && age - foughtAt > (training ? 300 : 1200)) heal(training ? 4 : 1);
        }
    }

    private int wet;
    private Vec3d bank;
    /** Somewhere on dry land near there that people walk (whoever knows the town says). */
    public static java.util.function.BiFunction<World, Vec3d, Vec3d> ASHORE = (w, at) -> null;

    /** In the canal (thrown there, as likely as not): to the side, and hand over hand up out of it. */
    private void outOfWater() {
        if (wet++ == 0) bank = ASHORE.apply(getWorld(), getPos());
        if (bank == null) return;
        getNavigation().stop();
        offWall();
        if (wet > 240) { // no way up it from here
            refreshPositionAndAngles(bank.x, bank.y, bank.z, getYaw(), 0);
            return;
        }
        Vec3d h = bank.subtract(getPos()).multiply(1, 0, 1);
        if (h.lengthSquared() > 0.01) h = h.normalize();
        setVelocity(h.x * 0.14, horizontalCollision ? 0.2 : isSubmergedInWater() ? 0.12 : getVelocity().y, h.z * 0.14);
        velocityModified = true;
        setYaw(MathHelper.stepUnwrappedAngleTowards(getYaw(), (float) Math.toDegrees(Math.atan2(-h.x, h.z)), 18));
        setBodyYaw(getYaw());
        setHeadYaw(getYaw());
    }

    @Override
    protected int getNextAirUnderwater(int air) {
        return air; // (they're on their way up)
    }

    // ---- the mind (follows docs/NPC_FIGHTER_ONTOLOGY.md term for term) ----

    /** Range bands (ontology 2). */
    private enum Band { CLINCH, POCKET, FRINGE, OUTSIDE, GONE }

    /** Phases (ontology 3). */
    /** What to ask Minecraft's path-walking for to really go this fast (blocks a tick; what it's asked for counts twice over there). */
    private double pace(double perTick) {
        return Math.sqrt(perTick * 0.463) / Math.max(0.05, getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED));
    }

    private enum Phase { CHASE, NEUTRAL, ENTER, EXCHANGE, EXIT, PRESS, RECOVER }

    private static final double CLINCH_R = 1.2, POCKET_R = 2.4, FRINGE_R = 4.5, OUTSIDE_R = 14;
    /** Movement speeds, blocks a tick (ontology 6). */
    private static final double WALK = 0.13, JOG = 0.27, RUN = 0.475, DASH = 0.38, BACKSTEP = 0.115, CIRCLE = 0.11; // (backing off facing them is slow, as for a player)

    private Phase phase = Phase.NEUTRAL;
    private int phaseAt, beatAt, lastDist100 = -1;
    /** The last read (ontology 1): taken on a beat, acted on until the next. */
    private double rDist, rClosing;
    private boolean rFoeGuard, rFoeWhiffed, rFoeDown, rFoeAbove, rHurt;
    private int rPack;
    private float rFoeBreath, rOwnBreath;
    /** The foe's last strike seen coming (age it was seen, when it ends), and whether it touched us. */
    /** Whose fight it is, one on one (1 its own, -1 theirs; see Tempo). */
    private float rCommand;
    /** Going in only to see what they'll do about it. */
    private boolean feint;
    /** Where it may fight, if somewhere's marked out for it (a mat): it isn't backed out of that. */
    public net.minecraft.util.math.Box ring;
    /** A strike it's going to meet with its own: with what, when. */
    private Fighting.Move meet;
    private int meetAt = -1;
    private int foeStrikeAt = -999, foeStrikeEnd = -999, hurtAt = -999, guardHolds;
    /** Footwork in neutral: which way round, in or out of the edge of their reach. */
    private int bounce = 1, strikeReadyAt, jumpReadyAt, prevFoeStrikeAt = -999;
    /** The ground speed its feet were last asked for, and the way it faces while running (NaN: at the foe). */
    private Vec3d lastLegs = Vec3d.ZERO;
    /** How hard its heavy was held (lights go at 1). */
    private float swingPower = 1;
    /** This fight's damage dealt and taken (it adapts to how it's going); reset when it calms down. */
    private float dealt, taken;
    /** When it last fought (it only rests a while after). */
    private int foughtAt = -9999;
    private float runFacing = Float.NaN;

    private static Band band(double d) {
        return d < CLINCH_R ? Band.CLINCH : d < POCKET_R ? Band.POCKET : d < FRINGE_R ? Band.FRINGE : d < OUTSIDE_R ? Band.OUTSIDE : Band.GONE;
    }

    private void phase(Phase p) {
        if (phase == p) return;
        phase = p;
        phaseAt = age;
    }

    private int inPhase() {
        return age - phaseAt;
    }

    /** Ontology 4: a beat, shorter the more skilled it is. */
    private int beat() {
        return 9 - skill - random.nextInt(2);
    }

    /** Ontology 1: what it knows of the fight, read now. */
    private void read(LivingEntity foe) {
        double d = Math.sqrt(squaredDistanceTo(foe.getX(), getY(), foe.getZ()));
        rClosing = lastDist100 < 0 ? 0 : (lastDist100 / 100.0 - d) / Math.max(1, beat());
        lastDist100 = (int) Math.round(d * 100);
        rDist = d;
        rFoeGuard = Fighting.guarding(foe);
        rFoeBreath = Fighting.poise(foe);
        rOwnBreath = Fighting.poise(this);
        rFoeDown = Fighting.lying(foe, 40, 20) || foe instanceof Dummy fd && fd.down() > 0;
        rFoeAbove = foe.getY() - getY() > 1.3;
        rFoeWhiffed = age >= foeStrikeEnd - 1 && age <= foeStrikeEnd + 6 && hurtAt < foeStrikeAt;
        rHurt = hurtAt > age - beat() - 1;
        rPack = pack(foe);
        rCommand = rPack > 0 || Flow.foes(this).size() >= 2 ? 0 : Tempo.command(this, foe);
    }

    private void fight(LivingEntity foe) {
        foughtAt = age;
        face(foe);
        if (age < reelUntil || Grapple.busy(this) || Fighting.juggled(this)) {
            offWall();
            getNavigation().stop(); // reeling, caught in a hold, or knocked up in an air string: it goes where it's sent
            return;
        }
        if (hurtTime == maxHurtTime - 1) {
            hurtAt = age;
            if (phase == Phase.ENTER) phase(Phase.EXIT); // its entry was stuffed
        }
        if (crossing(foe) || cross(foe)) return;
        // Ontology 4: decisions on the beat only; the body carries out the last one in between.
        if (age >= beatAt) {
            beatAt = age + beat();
            read(foe);
            decide(foe);
        }
        act(foe);
    }

    /** Ontology 3 and 5: which phase now, from the last read. */
    private void decide(LivingEntity foe) {
        Band b = band(rDist);
        if (swing != null) return; // mid-strike: the strike finishes first
        if (!isOnGround()) return;
        // (Up on something, or down off it: getting to them comes first, however near they look from above.)
        boolean level = Math.abs(foe.getY() - getY()) < 2.4 || !foe.isOnGround();
        if (b == Band.GONE || !level || b == Band.OUTSIDE && phase != Phase.RECOVER) {
            phase(Phase.CHASE);
            return;
        }
        // Low on breath: out of it until it's back (but a gift of an opening is still taken).
        if (rOwnBreath < 0.25f && phase != Phase.RECOVER) {
            phase(Phase.RECOVER);
            return;
        }
        if (phase == Phase.RECOVER) {
            if (rOwnBreath > 0.55f) phase(Phase.NEUTRAL);
            else if (!rFoeWhiffed) return;
        }
        boolean opening = rFoeWhiffed || rFoeBreath < 0.25f || rFoeDown && b != Band.OUTSIDE;
        switch (phase) {
            case CHASE -> {
                if (b == Band.FRINGE || b == Band.POCKET || b == Band.CLINCH) phase(Phase.NEUTRAL);
            }
            case NEUTRAL -> {
                if (opening && b != Band.OUTSIDE) {
                    phase(Phase.ENTER);
                    break;
                }
                // Several on one: they take turns (one goes in at a time, the rest hold the ring and wait their
                // moment), the way a crowd really fights one person. One on one: it fights, it doesn't circle.
                int pack = rPack;
                if (pack > 0 && attackerOf(foe) != getId() && attackerOf(foe) >= 0) break;
                if (pack > 0 && !Ranks.front(this, foe)) break; // (it's for those in front to go)
                // Whoever has the fight takes a moment to pick their moment; whoever hasn't waits for one.
                if (inPhase() < (pack > 0 ? (together > 1 ? 7 : 14) : rCommand > 0.12f ? 7 : rCommand < -0.12f ? 12 : 4)) break; // commitment
                // Initiative: something has to happen, less eagerly into a raised guard.
                float will = (pack > 0 && together <= 1 ? 0.22f : 0.42f) + 0.08f * skill - (rFoeGuard ? 0.08f : 0) + (rClosing < -0.04 ? 0.15f : 0)
                    + (rCommand > 0 ? 0.2f : 0.26f) * rCommand + (inPhase() > 50 ? 0.3f : 0);
                if (random.nextFloat() < will) {
                    phase(Phase.ENTER);
                    // Better than them, it asks first: a step in with nothing behind it, and then the real one into whatever that got.
                    feint = pack == 0 && rCommand > 0.12f && skill >= 2 && age - feintAt > 60 && random.nextFloat() < 0.35f;
                    if (feint) feintAt = age;
                    claim(foe, 50);
                    // Now and then from out at the edge, it comes in through the air: a leap in, the strike thrown
                    // on the way down (one to read and meet, or to step out from under).
                    if (skill >= 1 && rDist > 2.8 && rDist < 5 && isOnGround() && !brawl(foe) && random.nextFloat() < 0.12f + 0.05f * skill) {
                        Vec3d in = new Vec3d(foe.getX() - getX(), 0, foe.getZ() - getZ()).normalize();
                        setVelocity(in.x * 0.42, 0.44, in.z * 0.42);
                        velocityModified = true;
                        airCooldown = 4;
                    }
                }
                else if (random.nextFloat() < 0.2f) circle = -circle;
            }
            case ENTER -> {
                if (feint) break; // (see act)
                if (b == Band.POCKET || b == Band.CLINCH) {
                    phase(Phase.EXCHANGE);
                    strikeReadyAt = age + (opening ? 0 : 1 + random.nextInt(Math.max(1, 5 - skill))); // a breath of hesitation
                    string = rCommand > 0.12f ? 2 + random.nextInt(2) : rCommand < -0.12f ? 1 + random.nextInt(2) : 1 + random.nextInt(2 + Math.min(1, skill));
                    guardHolds = 0;
                } else if (inPhase() > 30) phase(Phase.NEUTRAL); // they kept away: reset
            }
            case EXCHANGE -> {
                if (string <= 0 || guardHolds >= 2 || b == Band.FRINGE || b == Band.OUTSIDE) {
                    // (its fight: it stays in there with them, while it has the breath for it)
                    boolean on = rCommand > 0.12f && rOwnBreath > 0.45f && guardHolds < 2 && random.nextFloat() < 0.45f + 0.5f * rCommand;
                    phase(rFoeDown || rFoeBreath < 0.25f || on ? Phase.PRESS : Phase.EXIT);
                    circle = random.nextBoolean() ? 1 : -1;
                }
            }
            case EXIT -> {
                if (b != Band.POCKET && b != Band.CLINCH && inPhase() > 6) phase(Phase.NEUTRAL);
                else if (opening && inPhase() > 4) phase(Phase.ENTER);
            }
            case PRESS -> {
                if (!opening && inPhase() > 12) phase(Phase.EXIT);
                else if (!rFoeDown && (b == Band.POCKET || b == Band.CLINCH) && cooldown <= 0) {
                    phase(Phase.EXCHANGE);
                    strikeReadyAt = age;
                    string = 1 + random.nextInt(2);
                }
            }
            default -> { }
        }
        // Jumped at from above, or they've gone up on something: after them, a player's way.
        if (rFoeAbove && rDist < 3 && age >= jumpReadyAt && skill >= 1 && foe.getY() - getY() < 4 && random.nextFloat() < 0.5f) {
            jumpAt(foe);
        }
    }

    private int feintAt = -999;
    /** What they threw last, how often running, when; blows held off lately without a rest, and the last of them. */
    private int lastThrown = -1, same, thrownAt = -999, held, heldAt = -999;

    // ---- outnumbered (ontology 9): one line through them, strike to strike, as a player's flow is ----

    private int crossTicks, crossAt, landedAt = -999;

    /**
     * Its strike's landed (or it's just met one) and there's more than one on it: on to the next of them, whoever's
     * coming at it first, else the nearest of the others, as far as its flow carries it.
     */
    private boolean cross(LivingEntity foe) {
        int flow = Flow.count(this);
        if (flow <= 0 || swing != null || age < crossAt || !isOnGround() || down() > 0 || staggered() > 0) return false;
        boolean done = foe instanceof Dummy fd && fd.down() > 0 || !foe.isAlive() || string <= 0 && age - landedAt < 14;
        LivingEntity next = null;
        double best = 1e9;
        for (LivingEntity o : Flow.foes(this)) {
            if (o == foe || o instanceof Dummy od && od.down() > 0 || Math.abs(o.getY() - getY()) > 1.6) continue;
            double d = o.distanceTo(this);
            boolean coming = o instanceof Dummy od && od.move() >= 0;
            if (d > Flow.reach(flow) || !done && !(coming && d < 3.4 && age - landedAt < 10) || !canSee(o)) continue;
            double score = d - (coming ? 3 : 0);
            if (score < best) {
                best = score;
                next = o;
            }
        }
        if (next == null) return false;
        this.foe = next;
        dataTracker.set(FOE, next.getId());
        crossTicks = 12;
        crossAt = age + 14 - 2 * skill;
        phase(Phase.EXCHANGE);
        string = 1 + random.nextInt(2);
        guardHolds = 0;
        cooldown = 0;
        setGuard(false);
        Flow.carry(this);
        return true;
    }

    /** On its way across: fast, slowing into them, and the strike thrown as it gets there. */
    private boolean crossing(LivingEntity foe) {
        if (crossTicks <= 0) return false;
        crossTicks--;
        Vec3d to = new Vec3d(foe.getX() - getX(), 0, foe.getZ() - getZ());
        double d = to.length();
        if (!isOnGround() || down() > 0 || staggered() > 0 || d < 1e-3) {
            crossTicks = 0;
            return false;
        }
        getNavigation().stop();
        if (d <= 2.5) {
            crossTicks = 0;
            runFacing = Float.NaN;
            setYaw((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
            read(foe);
            attack(foe, d, false);
            return true;
        }
        double sp = Math.min(0.46, (d - 1.3) * 0.5);
        setVelocity(to.x / d * sp, getVelocity().y, to.z / d * sp);
        velocityModified = true;
        lastLegs = Vec3d.ZERO;
        return true;
    }

    // ---- turns, when several fight one ----

    /** Who's going in on each foe right now (foe id -> {dummy id, until age-free server tick}). */
    private static final java.util.Map<Integer, int[]> TURN = new java.util.HashMap<>();

    /** In a brawl (one of several on someone, or several on it): feet on the floor, no dashing about. */
    private boolean brawl(LivingEntity foe) {
        return foe != null && (pack(foe) > 0 || Flow.foes(this).size() >= 2);
    }

    /** How many other fighters (NPCs) are on this same foe close by. */
    private int pack(LivingEntity foe) {
        int n = 0;
        for (Dummy d : getWorld().getEntitiesByClass(Dummy.class, getBoundingBox().expand(10), d -> d != this && d.foe == foe && d.isAlive())) n++;
        return n;
    }

    /** The one whose turn it is on this foe (-1 none). */
    private int attackerOf(LivingEntity foe) {
        // (Each place holds who and until when; one free, or its own, and it may go: -1, or its own id.)
        int[] t = TURN.get(foe.getId());
        if (t == null || getServer() == null) return -1;
        int now = getServer().getTicks(), other = -1, on = 0;
        for (int i = 0; i < t.length; i += 2) {
            if (now > t[i + 1]) continue;
            if (t[i] == getId()) return getId();
            other = t[i];
            on++;
        }
        return on < together ? -1 : other;
    }

    private void claim(LivingEntity foe, int ticks) {
        if (getServer() == null) return;
        if (TURN.size() > 256) TURN.clear();
        int now = getServer().getTicks();
        int[] t = TURN.get(foe.getId());
        if (t == null || t.length < together * 2) TURN.put(foe.getId(), t = java.util.Arrays.copyOf(t == null ? new int[0] : t, Math.max(1, together) * 2));
        int at = 0;
        for (int i = 0; i < t.length; i += 2) {
            if (t[i] == getId()) {
                at = i;
                break;
            }
            if (t[i + 1] < t[at + 1]) at = i;
        }
        t[at] = getId();
        t[at + 1] = now + ticks;
    }

    /** Each tick: the body carries out the phase (ontology 3 and 6). */
    private void act(LivingEntity foe) {
        double d = Math.sqrt(squaredDistanceTo(foe.getX(), getY(), foe.getZ()));
        Vec3d to = new Vec3d(foe.getX() - getX(), 0, foe.getZ() - getZ());
        Vec3d in = to.lengthSquared() > 1e-4 ? to.normalize() : Vec3d.fromPolar(0, getYaw());
        Vec3d side = new Vec3d(-in.z, 0, in.x).multiply(circle);
        if (cooldown > 0) cooldown--;
        if (wall != 0) {
            wallTick();
            return;
        }
        if (rollOut && isOnGround()) { // down off a wall: into a roll, on its feet out of it
            rollOut = false;
            Fighting.dodgeOf(this, 80 + 9);
            cooldown = Math.max(cooldown, 12);
        }
        if (dashTicks > 0 && isOnGround()) {
            // The dash carries it (a player's: the same length, the same look).
            double sp = DASHES[DASHES.length - dashTicks--];
            if (dashDir.dotProduct(in) > 0.7) sp = Math.min(sp, Math.max(0, d - 1.5) * 0.7);
            setVelocity(dashDir.x * sp, getVelocity().y, dashDir.z * sp);
            velocityModified = true;
            lastLegs = Vec3d.ZERO;
            return;
        }
        if (!isOnGround()) {
            if (swing == null && d < 2.6 && airCooldown <= 0) attack(foe, d, true);
            legs(Vec3d.ZERO, 0, false);
            return;
        }
        if (swing != null) {
            legs(Vec3d.ZERO, 0, false); // planted while it throws (the lunge carries it)
            return;
        }
        if (Math.abs(foe.getY() - getY()) < 2.4 && round(foe, d)) {
            getNavigation().stop();
            return;
        }
        // (A path it's running along is let be: stopped here and asked for again every so often, it only crept.)
        boolean running = phase == Phase.CHASE && Math.abs(foe.getY() - getY()) < 2.4 && (d > OUTSIDE_R || !canSee(foe));
        if (!running && (phase != Phase.CHASE || age >= roundUntil)) getNavigation().stop();
        switch (phase) {
            case CHASE -> {
                double up = foe.getY() - getY();
                if ((running || Math.abs(up) > 1.1) && follow(foe, in, up)) {
                    getNavigation().stop();
                    setSprinting(getVelocity().horizontalLengthSquared() > 0.02);
                    return;
                }
                if (Math.abs(up) >= 2.4 && age % 20 == 0) {
                    // Making for a wall or an edge and getting nowhere (something's in the way): a way round, for a bit.
                    if (getPos().subtract(lastSpot).horizontalLength() < 0.6) roundUntil = age + 60;
                    lastSpot = getPos();
                }
                if (running || Math.abs(up) >= 2.4 && age < roundUntil && !wallWay(in, up)) {
                    // Out of sight or far: a path to them, at a run.
                    setSprinting(true);
                    if (getNavigation().isIdle() || (age + getId()) % 10 == 0) getNavigation().startMovingTo(foe, pace(RUN)); // a run's pace along the path
                    Vec3d pv = getVelocity();
                    runFacing = pv.horizontalLengthSquared() > 0.004 ? (float) Math.toDegrees(Math.atan2(-pv.x, pv.z)) : Float.NaN;
                } else if (wall == 0 && !wallWay(in, up)) {
                    getNavigation().stop();
                    legs(in, Math.abs(up) > 2.4 ? 0.36 : d > FRINGE_R || leaving() ? arriving(d) : WALK + 0.05, true);
                }
            }
            case NEUTRAL, RECOVER -> {
                if (phase == Phase.NEUTRAL && d > 2.2 && leaving()) { // they've turned and run: after them, not circling where they were
                    legs(in, arriving(d), true);
                    return;
                }
                if (rPack > 0) {
                    form(foe, in, d);
                    return;
                }
                if (rCommand > 0.12f || rCommand < -0.12f) {
                    // Its fight: straight at them, unhurried, cutting off whichever way they go. Theirs: it gives ground, and looks for the way round.
                    boolean mine = rCommand > 0;
                    double want = phase == Phase.RECOVER ? 4.2 : mine ? 2.5 : 3.3, radial = MathHelper.clamp((d - want) * 0.8, -1, 1);
                    if (mine) {
                        double slip = new Vec3d(foe.getX() - foe.prevX, 0, foe.getZ() - foe.prevZ).dotProduct(side);
                        if (slip < -0.02) circle = -circle;
                    }
                    legs(inside(in.multiply(radial).add(side.multiply(mine ? 0.28 : 0.5))), Math.abs(radial) < 0.15 && mine ? CIRCLE * 0.6 : mine ? WALK : BACKSTEP, false);
                    return;
                }
                // In and out of the edge of their reach, round them.
                // One on one it stays close, just outside reach; in a crowd the ones waiting hold a wider ring.
                double want = phase == Phase.RECOVER ? 4.2 : (rPack > 0 && attackerOf(foe) != getId() ? (together > 1 ? 3.2 : 3.8) : 2.6) + 0.3 * bounce;
                if (age % (14 + random.nextInt(6)) == 0) bounce = -bounce;
                double radial = MathHelper.clamp((d - want) * 0.6, -1, 1);
                Vec3d dir = in.multiply(radial).add(side.multiply(0.8));
                // Clear of anybody of its own.
                if (rPack > 0) for (Dummy m : getWorld().getEntitiesByClass(Dummy.class, getBoundingBox().expand(2.6), m -> m != this && m.foe == foe && m.isAlive())) {
                    Vec3d off = getPos().subtract(m.getPos()).multiply(1, 0, 1);
                    if (off.lengthSquared() > 1e-3) dir = dir.add(off.normalize().multiply(0.9));
                    if (side.dotProduct(off) < 0) circle = -circle;
                    break;
                }
                legs(dir, phase == Phase.RECOVER ? CIRCLE + 0.02 : CIRCLE, false);
            }
            case ENTER -> {
                if (feint) {
                    // Half a step in, hard; and it's back where it was, watching what they did.
                    if (inPhase() < 5) legs(in, DASH * 0.8, false);
                    else if (inPhase() < 9) legs(in.negate(), BACKSTEP, false);
                    else {
                        feint = false;
                        phase(Phase.NEUTRAL);
                        phaseAt = age - 8; // (and in, if there's anything there)
                    }
                    if (inPhase() == 3 && foe instanceof Dummy o) o.fooled(this);
                    return;
                }
                // A committed step in: a burst, then walking on in.
                if (inPhase() < 2 && d > 2.7 && dash(in, 0)) return;
                legs(in, inPhase() < 2 ? DASH : WALK + 0.04, false);
                if (d < 1.9) phase(Phase.EXCHANGE);
            }
            case EXCHANGE, PRESS -> {
                if (d < CLINCH_R) {
                    // Chest to chest: grab (now and then), or a half step out.
                    if (cooldown <= 0 && random.nextFloat() < (0.04f + 0.03f * skill) * (brawl(foe) ? 0.25f : 1) && !Grapple.busy(foe) && !Fighting.guarding(foe) && foe.isOnGround()) {
                        Grapple.clinch(this, foe);
                        cooldown = 20;
                        phase(Phase.EXIT);
                        return;
                    }
                    legs(in.negate(), BACKSTEP * 0.6, false);
                } else if (d > 2.2) legs(in, WALK, false);
                else legs(Vec3d.ZERO, 0, false);
                if (phase == Phase.EXCHANGE && age >= strikeReadyAt && cooldown <= 0 && d < 2.6) attack(foe, d, false);
            }
            case EXIT -> {
                if (rPack > 0) { // (back into the line)
                    form(foe, in, d);
                    return;
                }
                // Out of it: walked back at an angle, or now and then a dash clear, straight back or round to a side.
                if (inPhase() == 1 && random.nextFloat() < 0.05f + 0.03f * skill) {
                    int way = random.nextInt(3); // back, or either side of it
                    if (dash(way == 0 ? in.negate() : in.negate().add(new Vec3d(in.z, 0, -in.x).multiply(way == 1 ? 1 : -1)).normalize(), way == 0 ? 4 : way == 1 ? 3 : 5)) return;
                }
                legs(inside(in.negate().add(side.multiply(0.7))), BACKSTEP, false);
            }
        }
    }

    /** With others on the same one, and it isn't going in: to its place in the line, round them, never through. */
    private void form(LivingEntity foe, Vec3d in, double d) {
        Vec3d go = Ranks.spot(this, foe).subtract(getPos()).multiply(1, 0, 1);
        double off = go.length();
        if (off < 0.3) {
            legs(Vec3d.ZERO, 0, false);
            return;
        }
        Vec3d dir = go.multiply(1 / off);
        if (d < 3 && dir.dotProduct(in) > -0.2) { // (they're in the way of it)
            Vec3d round = new Vec3d(-in.z, 0, in.x);
            dir = round.multiply(round.dotProduct(dir) >= 0 ? 1 : -1).add(in.multiply(-(3 - d) * 0.8));
        }
        for (Dummy m : getWorld().getEntitiesByClass(Dummy.class, getBoundingBox().expand(0.9), m -> m != this && m.isAlive() && m.down() <= 0)) {
            Vec3d away = getPos().subtract(m.getPos()).multiply(1, 0, 1);
            if (away.lengthSquared() > 1e-3) dir = dir.add(away.normalize().multiply(0.6));
            break;
        }
        legs(inside(dir), off > 2.6 ? 0.21 : off > 0.9 ? WALK : CIRCLE * 0.55, false);
    }

    /** That way, but not out of where it's fighting. */
    private Vec3d inside(Vec3d dir) {
        if (ring == null || dir.lengthSquared() < 1e-4) return dir;
        Vec3d n = dir.normalize();
        double x = n.x, z = n.z;
        if (getX() < ring.minX && x < 0.2 || getX() > ring.maxX && x > -0.2) x = getX() < ring.minX ? 0.5 : -0.5;
        if (getZ() < ring.minZ && z < 0.2 || getZ() > ring.maxZ && z > -0.2) z = getZ() < ring.minZ ? 0.5 : -0.5;
        return new Vec3d(x, 0, z);
    }

    /** Somebody better stepped in at it and didn't mean it: does it fall for that? */
    void fooled(LivingEntity by) {
        if (foe != by || swing != null || down() > 0 || staggered() > 0 || random.nextFloat() > 0.85f - 0.2f * skill) return;
        raiseAt = age + 1 + random.nextInt(2);
        dataTracker.set(BLOCK, random.nextInt(3));
    }

    /** Their strike and its own met: straight back in, both of them, till somebody's goes through. */
    void clashed(boolean won) {
        phase(Phase.EXCHANGE);
        string = Math.max(string, 2);
        cooldown = won ? 1 : Math.max(2, 5 - skill);
        strikeReadyAt = age + cooldown;
        guardHolds = 0;
    }

    /** Its guard's turned them away on their heels: in after them. */
    void turned() {
        heldOff();
        held++; // (it takes something out of it)
        setGuard(false);
        cooldown = 0;
        phase(Phase.EXCHANGE);
        string = Math.max(string, 1 + Math.min(2, skill));
        strikeReadyAt = age + Math.max(1, 5 - skill);
    }

    private static final String[] MEETING = {"jab", "straight", "lead_hook", "rear_hook", "uppercut", "front_kick", "roundhouse"};

    /** Not blocked, not got out of the way of: hit into. True if it has something that would get there when theirs does. */
    private boolean meet(Fighting.Move theirs, int in) {
        Fighting.Style s = Fighting.style("taijutsu");
        WeaponMoves.Set armed = WeaponMoves.of((LivingEntity) this);
        int from = random.nextInt(MEETING.length);
        for (int i = 0; i < MEETING.length; i++) {
            Fighting.Move m = armed == null ? s.move(s.index(MEETING[(from + i) % MEETING.length])) : armed.pick(i < 3 ? Fighting.TR : Fighting.TL, false, from + i);
            if (m == null || armed == null && m.leg() != theirs.leg() && i < MEETING.length - 2) continue;
            int wait = in - Math.max(1, Math.round(m.contact() * 20)) + 1;
            if (wait < 0 || wait > 7) continue;
            meet = m;
            meetAt = age + wait;
            return true;
        }
        return false;
    }

    /** They're running from it. */
    private boolean leaving() {
        return rClosing < -0.2;
    }

    /** Flat out, easing off over the last few strides unless they're still running. */
    private double arriving(double d) {
        return leaving() ? RUN : MathHelper.clamp(JOG + (d - FRINGE_R) * 0.09, JOG, RUN);
    }

    /**
     * Its feet (ontology 6): set as a player's input sets them (accelerating, not jumping to speed), with a
     * player's parkour: a one-block step up, a two-block climb, a leap over a drop. In the air: its momentum,
     * a little air control.
     */
    private void legs(Vec3d dir, double speed, boolean chasing) {
        if (Fighting.sliding(this)) return; // a blow's carrying it: its feet have no say till that's done
        Vec3d v = getVelocity();
        boolean ground = isOnGround();
        if (ground) setSprinting(speed >= JOG - 1e-3 && dir.lengthSquared() > 1e-4); // (a hop on the way is still the same run)
        runFacing = Float.NaN;
        if (dir.lengthSquared() < 1e-4 || speed <= 0) {
            lastLegs = lastLegs.multiply(0.4);
            if (ground) {
                setVelocity(v.x * 0.5, v.y, v.z * 0.5);
                velocityModified = true;
            }
            return;
        }
        Vec3d h = dir.normalize().multiply(speed);
        if (!ground) {
            setVelocity(MathHelper.lerp(0.08, v.x, h.x), v.y, MathHelper.lerp(0.08, v.z, h.z));
            velocityModified = true;
            return;
        }
        double vy = v.y;
        Vec3d n = dir.normalize();
        BlockPos feet = getBlockPos();
        BlockPos ahead = BlockPos.ofFloored(getX() + n.x * 0.75, getY() + 0.05, getZ() + n.z * 0.75);
        boolean wall1 = solid(ahead) && blockTop(ahead) > 0.55, open1 = blockTop(ahead) < 1.2 && !solid(ahead.up()) && !solid(ahead.up(2)) && !solid(feet.up(2));
        if (led == 1) wall1 = false;
        if (led != 0 && horizontalCollision) h = h.add(off(n).multiply(speed)); // (caught on a post or a corner it's going by: a little wider round it)
        if ((wall1 || horizontalCollision) && led == 0 && age < noHopUntil) { // couldn't get over that: round it instead
            Vec3d along = new Vec3d(-n.z, 0, n.x).multiply(circle);
            h = along.multiply(Math.min(speed, 0.2));
        } else if (wall1 && open1) {
            vy = 0.42; // a step up: a hop onto it
            if (led == 2) lastLegs = h = n.multiply(MathHelper.clamp(ledFar / 6.3, 0.1, speed)); // (to come down on it, not past it)
            else if (getPos().subtract(hopFrom).horizontalLength() > 1) {
                hopFrom = getPos();
                hops = 0;
            } else if (++hops > 2) { // the same hop again, getting nowhere
                hops = 0;
                noHopUntil = age + 50;
                circle = -circle;
            }
        }
        else if (wall1 && solid(ahead.up()) && !solid(ahead.up(2)) && !solid(ahead.up(3)) && !solid(feet.up(2)) && !solid(feet.up(3)) && chasing && led == 0) {
            vy = 0.62; // a wall, chest high: up and over it
            h = n.multiply(Math.min(0.2, speed * 0.6));
        } else if (led == 0 && speed >= JOG - 1e-3 && !solid(ahead.down()) && !solid(ahead.down(2))) {
            // A drop or a gap: if there's ground beyond (level or a little lower), leap it; else it'll drop.
            for (double far = 2; far <= (speed > 0.45 ? 4.5 : 3.5); far += 0.5) {
                BlockPos land = BlockPos.ofFloored(getX() + n.x * far, getY() - 0.5, getZ() + n.z * far);
                if (solid(land) || solid(land.down())) {
                    vy = 0.42;
                    lastLegs = h = n.multiply((far + 0.7) / 7.5); // (as far as it is, no further: it comes down on it)
                    break;
                }
            }
        }
        // Accelerating to the speed it wants (a player's ground acceleration), not snapping to it. (From what
        // it was asked for last tick, not the velocity left after the ground's friction, or it never gets
        // past two thirds of it: running at a walk.)
        lastLegs = new Vec3d(MathHelper.lerp(0.6, lastLegs.x, h.x), 0, MathHelper.lerp(0.6, lastLegs.z, h.z));
        setVelocity(lastLegs.x, vy, lastLegs.z);
        velocityModified = true;
        // Running: the body turns the way it's going (a person runs facing where they run).
        if (speed >= JOG - 1e-3) runFacing = (float) Math.toDegrees(Math.atan2(-n.x, n.z));
    }

    // ---- walls and the dash: a player's, seen the same way ----

    private static final double[] DASHES = {0.98, 0.84, 0.54, 0.27, 0.12};
    private int dashTicks, dashReadyAt;
    private Vec3d dashDir = Vec3d.ZERO;
    private Vec3d lastSpot = Vec3d.ZERO;
    private int roundUntil, caughtAt, launches;
    /** Where it last hopped at something, how often from there, and till when it's given up on that. */
    private Vec3d hopFrom = Vec3d.ZERO;
    private int hops, noHopUntil;
    /** On a wall: 1 going up it (caught, launched off it upward, caught again), 2 running down it (0: not), since when, which way it faces, how fast. */
    private int wall, wallAt;
    private net.minecraft.util.math.Direction wallOut = net.minecraft.util.math.Direction.NORTH;
    private double wallSpeed;
    private boolean rollOut;

    /** A dash this way (way: eighths round to its left from straight at them), if it has the breath for it. */
    private boolean dash(Vec3d dir, int way) {
        if (age < dashReadyAt || rOwnBreath < 0.3f || foe != null && distanceTo(foe) < 5 && brawl(foe)) return false;
        dashReadyAt = age + 24 + random.nextInt(30);
        dashDir = dir;
        dashTicks = DASHES.length;
        Fighting.setPoise(this, Fighting.poise(this) - 0.06f);
        Fighting.dodgeOf(this, 5 + way);
        return true;
    }

    /** They're well above or below: a wall in the way is climbed, an edge is run off and down. True if it's taken it. */
    private boolean wallWay(Vec3d in, double up) {
        var d = net.minecraft.util.math.Direction.getFacing(in.x, 0, in.z);
        BlockPos feet = getBlockPos();
        if (up > 2.4) {
            BlockPos w = BlockPos.ofFloored(getX() + d.getOffsetX() * 0.75, getY() + 0.1, getZ() + d.getOffsetZ() * 0.75);
            int high = 0;
            while (high < 80 && solid(w.up(high))) high++;
            if (high < 3 || Math.abs(high - up) > 2.6) return false; // (lower: a hop up; it doesn't come out about where they are: no use to it)
            for (int k = 2; k <= 4; k++) if (solid(feet.up(k))) return false;
            start(1, d.getOpposite(), 0);
            return true;
        }
        if (up < -2.4) {
            BlockPos out = BlockPos.ofFloored(getX() + d.getOffsetX() * 0.8, getY() - 0.5, getZ() + d.getOffsetZ() * 0.8);
            if (solid(out) || solid(out.up())) return false;
            int drop = 0;
            while (drop < 24 && !solid(out.down(drop))) drop++;
            if (drop < 4 || drop >= 24 || !solid(feet.down()) || !solid(feet.down(2))) return false; // (a hop down, or nothing to run on)
            start(2, d, 0.3);
            return true;
        }
        return false;
    }

    private void start(int how, net.minecraft.util.math.Direction out, double speed) {
        wall = how;
        wallAt = age;
        wallOut = out;
        wallSpeed = speed;
        getNavigation().stop();
        setSprinting(true);
        if (how == 1) { // a jump at it, hands out for it
            caughtAt = -1;
            launches = 0;
            setVelocity(-out.getOffsetX() * 0.12, 0.42, -out.getOffsetZ() * 0.12);
            velocityModified = true;
        }
    }

    private void wallShow() {
        int idx = Math.floorMod((int) Math.round(Math.atan2(wallOut.getOffsetZ(), wallOut.getOffsetX()) / (Math.PI * 2) * 16), 16);
        Fighting.dodgeOf(this, (wall == 1 ? 32 : 96) + idx);
    }

    private void offWall() {
        if (wall == 0) return;
        wall = 0;
        shownDown = false;
        Fighting.dodgeOf(this, KataNet.AIR_END);
    }

    private void wallTick() {
        Vec3d n = new Vec3d(wallOut.getOffsetX(), 0, wallOut.getOffsetZ());
        int t = age - wallAt;
        fallDistance = 0;
        velocityModified = true;
        runFacing = (float) Math.toDegrees(Math.atan2(-n.x, n.z)) + (wall == 1 ? 180 : 0);
        if (wall == 1) {
            BlockPos w = BlockPos.ofFloored(getX() - n.x * 0.75, getY() + 0.05, getZ() - n.z * 0.75);
            if (!solid(w) && !solid(w.up())) { // its feet are over the top: on over it
                offWall();
                setVelocity(-n.x * 0.3, MathHelper.clamp(getVelocity().y, 0.1, 0.3), -n.z * 0.3);
                return;
            }
            Vec3d v = getVelocity();
            if (caughtAt >= 0) { // holding on, gathering itself
                setVelocity(0, 0.0784, 0); // (just what gravity takes: still)
                if (age - caughtAt < 7 - skill) return;
                caughtAt = -1;
                int left = 0;
                while (left < 7 && solid(w.up(left))) left++;
                if (++launches > 16 || solid(getBlockPos().up(2)) || solid(getBlockPos().up(3))) { // no more up from here: let go
                    offWall();
                    roundUntil = age + 60;
                    return;
                }
                // Launched straight up off it, as hard as what's left of it needs (a player's launch at most).
                setVelocity(n.x * 0.05, Math.min(1.1, 0.44 * Math.sqrt(left + 0.8)), n.z * 0.05);
                Fighting.setPoise(this, Fighting.poise(this) - 0.03f);
                Fighting.dodgeOf(this, 64);
                return;
            }
            if (t > 3 && v.y < 0.12) { // the top of the rise: caught again
                caughtAt = age;
                setVelocity(0, 0.0784, 0);
                wallShow();
                return;
            }
            if (isOnGround() && t > 6) {
                offWall();
                return;
            }
            setVelocity(-n.x * 0.05, v.y, -n.z * 0.05);
            return;
        }
        // Down: out over the edge, back in onto the wall, faster and faster, and kicked off it as the ground comes up.
        if (isOnGround()) {
            if (t > 14) offWall();
            else setVelocity(n.x * 0.3, getVelocity().y, n.z * 0.3);
            return;
        }
        double gap = 9;
        for (int k = 0; k < 2 && gap > 8; k++) {
            BlockPos w = BlockPos.ofFloored(getX() - n.x * (0.35 + k), getY() - 0.6, getZ() - n.z * (0.35 + k));
            if (solid(w)) gap = Math.max(0, n.x != 0 ? Math.abs(getX() - (w.getX() + 0.5)) - 0.5 : Math.abs(getZ() - (w.getZ() + 0.5)) - 0.5) - getWidth() / 2;
        }
        if (gap > 8 && t > 4) {
            offWall();
            return;
        }
        if (!shownDown) {
            shownDown = true;
            wallShow();
        }
        double floor = 0;
        while (floor < 6 && !solid(BlockPos.ofFloored(getX(), getY() - floor - 0.05, getZ()))) floor += 0.5;
        if (floor < 1.1 + wallSpeed * 2.4) {
            wall = 0;
            shownDown = false;
            rollOut = true;
            setYaw(runFacing);
            setVelocity(n.x * 0.6, -0.22, n.z * 0.6);
            Fighting.dodgeOf(this, 64 + 7);
            return;
        }
        wallSpeed = Math.min(0.9, wallSpeed + 0.045);
        double pull = gap > 8 ? 0.1 : MathHelper.clamp(gap, 0, 0.34);
        setVelocity(-n.x * pull, -wallSpeed, -n.z * pull);
    }

    private boolean shownDown;

    private boolean solid(BlockPos p) {
        return !getWorld().getBlockState(p).getCollisionShape(getWorld(), p).isEmpty();
    }

    private double blockTop(BlockPos p) {
        var s = getWorld().getBlockState(p).getCollisionShape(getWorld(), p);
        return s.isEmpty() ? 0 : s.getMax(net.minecraft.util.math.Direction.Axis.Y);
    }

    /** Up after them: a jump at them, a player's height. */
    private void jumpAt(LivingEntity foe) {
        Vec3d to = new Vec3d(foe.getX() - getX(), 0, foe.getZ() - getZ());
        Vec3d in = to.lengthSquared() > 1e-4 ? to.normalize() : Vec3d.ZERO;
        setVelocity(in.x * 0.25, 0.48, in.z * 0.25);
        velocityModified = true;
        jumpReadyAt = age + 40;
        airCooldown = 4;
    }

    /** It saw them throw something (ontology 1: foeStriking), so it knows when that strike is over. */
    private void sawStrike(Fighting.Move m, int contactTicks) {
        prevFoeStrikeAt = foeStrikeAt;
        foeStrikeAt = age;
        foeStrikeEnd = age + Math.max(contactTicks + 2, Math.round(m.length() * 20));
    }

    private void face(LivingEntity foe) {
        getLookControl().lookAt(foe, 40, 40);
        double dx = foe.getX() - getX(), dz = foe.getZ() - getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        if (!Float.isNaN(runFacing)) yaw = runFacing; // running: facing where it runs
        setYaw(MathHelper.stepUnwrappedAngleTowards(getYaw(), yaw, 15));
        bodyYaw = MathHelper.stepUnwrappedAngleTowards(bodyYaw, getYaw(), 15);
        headYaw = getYaw();
    }

    /**
     * A strike (ontology 7): one of a player's moves, at a player's cost. Strings are the phase's, not
     * its own: EXCHANGE decides how many and when.
     */
    private void attack(LivingEntity foe, double d, boolean air) {
        getNavigation().stop();
        if (swing != null || cooldown > 0) return;
        if (Pummel.under(foe)) { // one of its own's on top of them: let them have it
            cooldown = 8;
            return;
        }
        // One blow at a time, however many are in there: each to be seen, and met.
        if (pack(foe) > 0) for (Dummy m : getWorld().getEntitiesByClass(Dummy.class, foe.getBoundingBox().expand(5), m -> m != this && m.foe == foe && m.swing != null))
            if (m.contactAt - m.age > -5) {
                cooldown = 3;
                return;
            }
        // Its weapon's still coming out.
        var own = net.pglol.kata.api.Arms.of(getMainHandStack());
        if (own != null && age - calmTill < own.seconds() * 20 + 1) {
            cooldown = 2;
            return;
        }
        Fighting.Style s = Fighting.style("taijutsu");
        String[] picks;
        boolean breaker = !air && Flow.count(this) >= Flow.FULL; // (full: the heavy that goes through all of them)
        if (!air && Fighting.lying(foe, 40, 8)) { // on the floor: a kick down at them, or it waits for them to get up
            if (WeaponMoves.of((LivingEntity) this) == null && random.nextFloat() < 0.35f + 0.1f * skill && Pummel.begin(this, foe)) return;
            if (random.nextFloat() < 0.75f) {
                cooldown = 6;
                return;
            }
            picks = new String[] {"low_kick"};
        } else if (breaker) picks = d > 1.9 ? new String[] {"push_kick", "side_kick", "driving_palm"} : new String[] {"overhand", "spinning_hook_kick", "driving_palm"};
        else if (air) picks = new String[] {"air_jab", "air_hook", "air_knee", "whirl_kick"};
        // A heavy now and then: more into a guard that's holding (to break it), when they're hurt or winded (to
        // finish), and at the end of a string; less when it's low on breath itself. Charged a while (the tell).
        else if (Fighting.poise(this) > 0.35f && random.nextFloat() < 0.14f + 0.12f * guardHolds + (rFoeBreath < 0.35f ? 0.2f : 0) + (string <= 1 ? 0.08f : 0))
            picks = d > 1.9 ? new String[] {"push_kick", "side_kick", "driving_palm"} : new String[] {"overhand", "rising_upper", "driving_palm", "spinning_hook_kick", "spinning_elbow"};
        else if (guardHolds >= 1 && skill >= 1) picks = new String[] {"low_kick", "front_kick", "uppercut"}; // round the guard
        else if (d > 1.9) picks = new String[] {"straight", "front_kick", "roundhouse", "jab"}; // long ones from the edge
        else picks = new String[] {"jab", "jab", "straight", "one_two", "lead_hook", "rear_hook", "uppercut", "low_kick"};
        // With a weapon in its hand: that weapon's moves, a row of them in order, and nothing else.
        WeaponMoves.Set armed = WeaponMoves.of((LivingEntity) this);
        Fighting.Move m = armed == null ? s.move(s.index(picks[random.nextInt(picks.length)])) : armed(armed, air, breaker || Fighting.byId("taijutsu:" + picks[0]) instanceof Fighting.Move f && f.heavy(), Fighting.lying(foe, 40, 8));
        if (m == null) return;
        if (!air && armed == null && brawl(foe)) m = Fighting.planted(m, random.nextInt(6));
        swing = m;
        Fighting.setPoise(this, Fighting.poise(this) - (m.heavy() ? 0.14f : m.from() == Fighting.From.AIR ? 0.04f : 0.05f));
        if (!air && isOnGround()) {
            double stop = m.leg() ? 1.45 : 1.15 + 0.6 * net.pglol.kata.api.Arms.reach(this, true), max = (m.heavy() ? 1.6 : 0.9) * Fighting.lungeScale(m);
            lungeLeft = MathHelper.clamp(d - stop, 0, max);
            lungeTicks = Math.max(2, Math.round(m.contactOf(0) * 20 * 0.7f));
        }
        // A heavy goes with more or less behind it (its own long wind-up is the tell); now and then a full one.
        int hold = 0;
        swingPower = breaker ? 0.95f : m.heavy() ? (random.nextFloat() < 0.2f + 0.05f * skill ? 0.85f : 0.45f + random.nextFloat() * 0.3f) : 1;
        dataTracker.set(MOVE, Fighting.id(m));
        dataTracker.set(MOVE_AT, age);
        contactAt = age + Math.max(1, Math.round(m.contact() * 20));
        if (foe instanceof Dummy o) o.anticipate(this, m, contactAt - age, Fighting.rightLimb(m, Fighting.TR, 0));
        if (air) airCooldown = 12;
        else string--;
        // The next strike of the string follows this one closely; then the phase moves on.
        cooldown = hold + Math.round(m.length() * 20) + (string > 0 ? 1 + random.nextInt(2) : 4);
    }

    /** Where it is in a row of its weapon's moves, and which row. */
    private int armedStep, armedRow;

    private Fighting.Move armed(WeaponMoves.Set set, boolean air, boolean heavy, boolean floor) {
        if (floor) for (Fighting.Move o : set.style().pool()) if (o.path() == Fighting.Path.OVERHAND && !o.heavy() && o.from() != Fighting.From.AIR) return o; // (straight down at them)
        if (armedStep % 3 == 0) armedRow = random.nextBoolean() ? Fighting.TR : Fighting.TL;
        return set.pick(air ? Fighting.AIR : armedRow, heavy, armedStep++);
    }

    /** Thrown: this, at them, with so much behind it. */
    private void begin(LivingEntity foe, Fighting.Move m, double d, float power) {
        getNavigation().stop();
        setGuard(false);
        raiseAt = dodgeAt = -1;
        swing = m;
        Fighting.setPoise(this, Fighting.poise(this) - 0.05f);
        lungeLeft = MathHelper.clamp(d - (m.leg() ? 1.45 : 1.15 + 0.6 * net.pglol.kata.api.Arms.reach(this, true)), 0, 0.9 * Fighting.lungeScale(m));
        lungeTicks = Math.max(2, Math.round(m.contactOf(0) * 20 * 0.7f));
        swingPower = power;
        dataTracker.set(MOVE, Fighting.id(m));
        dataTracker.set(MOVE_AT, age);
        contactAt = age + Math.max(1, Math.round(m.contact() * 20));
        cooldown = Math.round(m.length() * 20) + 2;
    }

    /** Not before then: it holds off (a referee's hajime, a breather). */
    public void rest(int ticks) {
        cooldown = Math.max(cooldown, ticks);
        phase(Phase.NEUTRAL);
        beatAt = age + ticks / 2;
    }

    /**
     * A strike is coming at it: guard it, or dodge it (back out of its reach, or aside from a straight
     * line), or misread it and do nothing, like a person would. Reaction time 100 to 400 ms.
     */
    private void evadeOrGuard(LivingEntity by, Fighting.Move m, int contactTicks, boolean rightLimb) {
        if (age < openTill) return; // (gone after its own blow: it sees it, and can't do a thing about it)
        // Close, and up for it: it doesn't guard at all, it throws into it, and the two meet.
        if (swing == null && skill >= 1 && pack(by) == 0 && isOnGround() && age >= reelUntil && age - hurtAt > 8 && Fighting.poise(this) > 0.3f && distanceTo(by) < 2.9 && m.from() != Fighting.From.AIR
            && random.nextFloat() < (m.heavy() ? 0.2f : 0.1f) + 0.05f * skill + 0.12f * rCommand + (Fighting.rallying(this) ? 0.35f : 0) && meet(m, contactTicks)) return;
        // A string of heavies is read: the second and on are seen coming (and got out of the way of).
        if (m.heavy()) {
            heavyRun = age - heavySeenAt < 70 ? heavyRun + 1 : 1;
            heavySeenAt = age;
        }
        boolean spam = m.heavy() && heavyRun >= 2;
        float roll = random.nextFloat();
        // How well it reads what's coming: better the more skilled; worse just after being hit (rattled, a string
        // gets through), worse low on breath, worse against a string you keep going. A person, not a wall.
        float read = 0.36f + 0.13f * skill;
        // Adapting to the fight like a person does: well ahead, it gets a touch careless; well behind, it
        // sharpens up. Every fight stays a fight.
        float lead = (dealt - taken) / Math.max(12f, dealt + taken);
        read *= MathHelper.clamp(1 - 0.15f * lead, 0.92f, 1.08f) * (1 + 0.3f * rCommand);
        // One of several on someone: it's watching its own too, and not all there for what's coming; less, the more they're
        // on a roll.
        if (pack(by) > 0) read *= Math.max(0.3f, 0.62f - 0.04f * Flow.count(by));
        // Several on it: everything it has goes into reading them, more so as it finds its flow.
        if (Flow.foes(this).size() >= 2) read *= 1.1f + 0.04f * Flow.count(this);
        // Rattled, a string gets through; but one on one the same string going on and on is seen for what it is, and got out of.
        int late = alone(by) ? Math.max(0, unanswered - 1) : 0;
        if (age - hurtAt < 14) read = Math.min(0.92f, read * (0.45f + (0.16f + 0.05f * skill) * late));
        if (Fighting.poise(this) < 0.3f) read *= 0.7f;
        // It gets used to you: the same thing from the same side, over and over, it's waiting for; anything new, it isn't.
        int thrown = m.path().ordinal() * 2 + (rightLimb ? 1 : 0);
        same = thrown == lastThrown && age - thrownAt < 100 ? same + 1 : 0;
        lastThrown = thrown;
        thrownAt = age;
        read *= same > 0 ? 1 + Math.min(0.3f, (0.05f + 0.03f * skill) * same) : 0.94f;
        // And nobody's guard is a wall: kept at, it frays, a good one slower; left alone a couple of seconds, it's whole again.
        if (age - heldAt > 45) held = 0;
        read *= 1 - Math.min(0.5f, (0.17f - 0.025f * skill) * held);
        read = Math.min(read, 0.85f);
        if (age - prevFoeStrikeAt < 12 && late < 2) read *= 0.8f; // strikes coming one on another
        if (!spam && roll > read) return; // didn't read it
        if (spam) roll *= 0.5f;
        // Kicks (flying ones most) are got out of the way of more often than blocked: a step back out of
        // their reach or aside, never a jump.
        float dodge = (m.leg() ? (Fighting.hop(m) > 0 ? 0.55f : 0.4f) : 0.28f) * (0.8f + 0.15f * skill) + (spam ? 0.25f : 0);
        if (roll < dodge && isOnGround() && down() <= 0 && age - steppedAt >= Fighting.DODGE_REST) { // (it has to get its feet back too)
            // Out of the way as it arrives, never before: it goes as the fist or foot's on its last stretch, so the strike goes
            // through where it was. Seen too late for that, it's caught.
            int seen = Math.max(1, 3 - skill) + random.nextInt(Math.max(1, 5 - skill));
            if (seen > contactTicks - 1) return;
            dodgeAt = age + Math.max(seen, contactTicks - (m.heavy() || m.leg() ? 3 : 2));
            dodgeOf = by;
            boolean straight = m.path() == Fighting.Path.STRAIGHT || m.path() == Fighting.Path.PALM || m.path() == Fighting.Path.FRONT_KICK || m.path() == Fighting.Path.SIDE_KICK;
            boolean round = !m.leg() && (m.path() == Fighting.Path.HOOK || m.path() == Fighting.Path.BACKFIST || m.path() == Fighting.Path.OVERHAND);
            // Aside from a straight one, under one coming round, or back from anything.
            dodgeDir = straight && random.nextFloat() < 0.6f ? (random.nextBoolean() ? 2 : 3) : round && random.nextFloat() < 0.6f ? 1 : 0;
            return;
        }
        raiseAt = age + Math.max(1, 3 - skill) + random.nextInt(Math.max(2, 8 - 2 * skill));
        // Now and then it reads the wrong side (and the strike comes in round the guard).
        blockSide(by, m, random.nextFloat() < 0.3f - 0.08f * skill ? !rightLimb : rightLimb);
    }

    /**
     * Holding someone, it works the hold as a player would: digs to the side to wear them down, takes
     * them into a drag once they're worn, slams them once, then throws them.
     */
    private void holdOn() {
        int phase = Grapple.phaseOf(this);
        if (phase == 0) return;
        int t = Grapple.heldFor(this);
        if (phase == Grapple.CHOKE) {
            if (Grapple.gripOf(this) < Grapple.SUBMIT) Grapple.clinch(this, foe);
            else if (t > 8 && age % 12 == 0) Grapple.hit(this, random.nextInt(2));
            else if (t > 140) Grapple.throwThem(this, 0, 0); // it's not giving: shoved off
        } else if (phase == Grapple.DRAG) {
            if (Grapple.slamsOf(this) == 0 && t > 14) Grapple.hit(this, 0);
            else if (Grapple.slamsOf(this) > 0 && t > 46) {
                setYaw(getYaw() + (random.nextFloat() - 0.5f) * 60); // flung off to one side or the other
                Grapple.throwThem(this, 0, 55 + random.nextInt(40));
            }
        }
    }

    private void dodgeNow() {
        Fighting.setPoise(this, Fighting.poise(this) - 0.08f); // (a dodge costs breath too)
        LivingEntity f = foe;
        Vec3d fwd = f != null ? f.getPos().subtract(getPos()).multiply(1, 0, 1) : Vec3d.fromPolar(0, getYaw());
        fwd = fwd.lengthSquared() > 1e-4 ? fwd.normalize() : Vec3d.ZERO;
        Vec3d left = new Vec3d(fwd.z, 0, -fwd.x);
        Vec3d push = switch (dodgeDir) {
            case 1 -> Vec3d.ZERO;
            case 2 -> left.multiply(0.42);
            case 3 -> left.multiply(-0.42);
            default -> fwd.multiply(-0.5);
        };
        setVelocity(push.x, 0.02, push.z); // a step, on its feet (not a hop)
        velocityModified = true;
        Fighting.dodgeOf(this, dodgeDir);
        steppedAt = age;
        // A counter after it, but one you can see coming and get out of (sooner the better it is).
        cooldown = unanswered >= 3 && f != null && alone(f) ? 5 - Math.min(2, skill) : Math.max(cooldown, 14 - 2 * skill);
    }

    private void hit(LivingEntity foe, Fighting.Move m) {
        // Only if the limb really reaches them: from the shoulder (a punch) or the hip (a kick) to the
        // nearest part of their body, no further than an arm or a leg, and in front of it.
        Vec3d fwd = Vec3d.fromPolar(0, getYaw());
        Vec3d from = getPos().add(0, (m.leg() ? 0.8 : 1.4) * getScale(), 0).add(fwd.multiply(0.1));
        // (Down, their body's what's lying there, not the space they stood in.)
        Vec3d to = Fighting.nearest(foe, from).subtract(from);
        double limb = (m.leg() ? 1.38 : 1.05 + net.pglol.kata.api.Arms.reach(this, !m.lead())) * getScale(); // a touch past the drawn limb: a strike that visibly meets counts
        if (to.length() > limb) {
            Fighting.missedBy(this, foe, m); // (stepped clear of it: as good as slipped)
            return;
        }
        Vec3d flat = new Vec3d(to.x, 0, to.z);
        if (flat.lengthSquared() > 0.04 && flat.normalize().dotProduct(fwd) < 0.2) return;
        // Struck where its aim was: the head for hooks, straights and high kicks, the body for the rest,
        // the legs for a low kick.
        Fighting.Part part = m.path() == Fighting.Path.LOW_KICK || WeaponMoves.low(m) ? Fighting.Part.LEG
            : m.path() == Fighting.Path.FRONT_KICK || m.path() == Fighting.Path.KNEE ? Fighting.Part.TORSO
            : random.nextFloat() < 0.6f ? Fighting.Part.HEAD : Fighting.Part.TORSO;
        Vec3d look = foe.getPos().subtract(getPos()).multiply(1, 0, 1);
        look = look.lengthSquared() > 1e-4 ? look.normalize() : Vec3d.fromPolar(0, getYaw());
        // Their guard held it: the exchange learns (ontology 3: two held and it gets out, or goes round it).
        if (Fighting.guarding(foe)) guardHolds++;
        // The limb it's drawn throwing (as every screen draws it): that's the side it comes in on.
        float before = foe.getHealth();
        Fighting.land(this, foe, m, swingPower, part, look, strikeSource(), Fighting.rightLimb(m, Fighting.TR, 0));
        float took = Math.max(0, before - foe.getHealth());
        if (took > 0) landedAt = age;
        dealt += took;
    }

    /** Its own kind of damage: a fighter's strike, the same on every difficulty (mob attacks do nothing on Peaceful). */
    net.minecraft.entity.damage.DamageSource strikeSource() {
        var key = net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.DAMAGE_TYPE, net.minecraft.util.Identifier.of(KataCore.ID, "strike"));
        var type = getWorld().getRegistryManager().get(net.minecraft.registry.RegistryKeys.DAMAGE_TYPE).getEntry(key);
        return type.isPresent() ? new net.minecraft.entity.damage.DamageSource(type.get(), this) : getDamageSources().mobAttack(this);
    }

    @Override
    public boolean canImmediatelyDespawn(double distance) {
        return false;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (home != null) nbt.putLong("Home", home.asLong());
        nbt.putBoolean("Mortal", mortal);
        nbt.putBoolean("Respawn", respawn);
        nbt.putInt("Skill", skill);
        nbt.putBoolean("Training", training);
        nbt.putInt("Look", look());
        nbt.putString("Side", side);
        nbt.putInt("Together", together);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("Home")) home = BlockPos.fromLong(nbt.getLong("Home"));
        if (nbt.contains("Mortal")) mortal = nbt.getBoolean("Mortal");
        if (nbt.contains("Acting")) acting = nbt.getBoolean("Acting");
        if (nbt.contains("Respawn")) respawn = nbt.getBoolean("Respawn");
        setLook(nbt.getInt("Look"));
        side = nbt.getString("Side");
        together = Math.max(1, nbt.getInt("Together"));
        if (nbt.contains("Skill")) skill = nbt.getInt("Skill");
        // (Saved before fighters and dummies were told apart: the ones named as dummies stay dummies.)
        training = nbt.contains("Training") ? nbt.getBoolean("Training") : hasCustomName() && getCustomName().getString().contains("dummy");
    }
}
