package net.pglol.kata.client;

import net.minecraft.block.BlockState;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A physical body: fifteen points (head, neck, pelvis, shoulders, elbows, hands, hips, knees, feet)
 * held at their lengths by constraints, thrown about by gravity and their own momentum, and stopped by
 * the real block shapes they land on, with friction. Nothing is animated: it falls the way it falls.
 *
 * It starts from the body's pose at that moment and carries on with the speed it had, so a fall from
 * height hits feet first and crumples, tumbles or slides depending on how it came in and what it hit.
 * Once it has come to rest the player gets up from wherever and however they ended up.
 *
 * Every client runs it for the players it sees, so everyone sees the same kind of fall. The rig is
 * then posed from the points: the torso from pelvis, neck and shoulders, arms and legs reach for where
 * their hands and feet are.
 */
public final class Ragdoll {
    // Points.
    public static final int PELVIS = 0, NECK = 1, HEAD = 2, RS = 3, RE = 4, RH = 5, LS = 6, LE = 7, LH = 8,
        RHIP = 9, RK = 10, RF = 11, LHIP = 12, LK = 13, LF = 14, N = 15;
    private static final int[][] LINKS = {
        {PELVIS, NECK}, {NECK, HEAD}, {NECK, RS}, {NECK, LS}, {RS, LS}, {PELVIS, RHIP}, {PELVIS, LHIP}, {RHIP, LHIP},
        // Torso braces (keep it a box, not a noodle).
        {RS, RHIP}, {LS, LHIP}, {RS, LHIP}, {LS, RHIP}, {HEAD, RS}, {HEAD, LS},
        // Limbs.
        {RS, RE}, {RE, RH}, {LS, LE}, {LE, LH}, {RHIP, RK}, {RK, RF}, {LHIP, LK}, {LK, LF},
    };
    /** Limbs that may not fold flat: shoulder-hand and hip-foot keep at least this share of full length. */
    private static final int[][] SPANS = {{RS, RH}, {LS, LH}, {RHIP, RF}, {LHIP, LF}};
    /** Keep-apart distances between limbs and the torso (metres), so legs can't fold up under the body
     *  and arms can't fold into it: {point, point, at least}. */
    private static final double[][] CLEAR = {
        {RF, NECK, 0.78}, {LF, NECK, 0.78}, {RK, NECK, 0.62}, {LK, NECK, 0.62},
        {RF, RS, 0.72}, {RF, LS, 0.72}, {LF, RS, 0.72}, {LF, LS, 0.72},
        {RK, RS, 0.5}, {RK, LS, 0.5}, {LK, RS, 0.5}, {LK, LS, 0.5},
        {RF, LF, 0.14}, {RK, LK, 0.14},
        {RH, PELVIS, 0.3}, {LH, PELVIS, 0.3}, {RH, LS, 0.3}, {LH, RS, 0.3}, {RE, LS, 0.25}, {LE, RS, 0.25},
    };
    private static final float RADIUS = 0.09f, GRAVITY = 28.8f, MU = 0.6f; // MU: friction against the ground and walls
    private static final float MIN_TIME = 0.45f, MAX_TIME = 3.0f, GET_UP = 0.8f;

    private static final Map<Integer, Ragdoll> ACTIVE = new HashMap<>();

    final double[] x = new double[N], y = new double[N], z = new double[N];
    final double[] px = new double[N], py = new double[N], pz = new double[N];
    final double[] rest = new double[LINKS.length], span = new double[SPANS.length];
    float age, still, getUp = -1, acc;
    /** Get up now (someone else's body whose own game has them up already). */
    boolean comeRound;
    /** Someone else's body: it only gets up when their game says theirs is (not on its own). */
    boolean followsOwner;
    /** A dead body (see layOut): limbs go long and loose, and it moves as one heavy thing. */
    private boolean dead, frozen;
    private double[] spanFrom;
    /** Got up on purpose (space): up quicker. */
    boolean quickUp;
    /** One of the town's (or a dummy): nobody's at its keys to bring it round in water, and it's as long getting up as the server has it down. */
    boolean npc;
    /** Out cold: it lies there. */
    boolean stays;
    private float floated;
    /** Knocked down in a fight (not a fall): air slows it across, and it's up again quickly. */
    boolean combat;
    /** The next body to go limp was knocked down in a fight. */
    static boolean nextCombat;
    /** Which points are under water (for the smack on the way in), and when it last splashed. */
    final boolean[] wet = new boolean[N];
    /** Hands caught on a ledge while limp (world points they're held to), or null. */
    Vec3d pinR, pinL;
    /** Held up by the head (a grapple's drag): the head kept there, the body hanging and trailing from it. */
    Vec3d pinHead;
    /** Floating in water it lies there until told to come round (a movement key). */
    boolean wake;
    float lastSplash = -1;
    /** Which way the body lay when it started getting up (degrees, like a player's yaw). */
    float lieYaw;
    boolean faceUp;

    // Getting up: face down push up onto the hands; face up sit up; then onto a knee and stand.
    static final Pose PUSH = new Pose(), SIT = new Pose();

    static {
        PUSH.set(Bone.ROOT, 58, 0, 0);
        PUSH.set(Bone.CHEST, -12, 0, 0);
        PUSH.set(Bone.HEAD, -30, 0, 0);
        PUSH.set(Bone.RIGHT_ARM, -62, 0, 8).set(Bone.RIGHT_FOREARM, 12, 0, 0);
        PUSH.set(Bone.LEFT_ARM, -62, 0, -8).set(Bone.LEFT_FOREARM, 12, 0, 0);
        PUSH.set(Bone.RIGHT_LEG, -15, 0, 3).set(Bone.RIGHT_SHIN, 75, 0, 0);
        PUSH.set(Bone.LEFT_LEG, -5, 0, -3).set(Bone.LEFT_SHIN, 60, 0, 0);
        PUSH.offset[1] = 9;

        SIT.set(Bone.ROOT, -12, 0, 0);
        SIT.set(Bone.CHEST, 18, 0, 0);
        SIT.set(Bone.RIGHT_ARM, 35, 0, 18).set(Bone.RIGHT_FOREARM, 10, 0, 0);
        SIT.set(Bone.LEFT_ARM, 35, 0, -18).set(Bone.LEFT_FOREARM, 10, 0, 0);
        SIT.set(Bone.RIGHT_LEG, -80, 0, 6).set(Bone.RIGHT_SHIN, 40, 0, 0);
        SIT.set(Bone.LEFT_LEG, -88, 0, -6).set(Bone.LEFT_SHIN, 15, 0, 0);
        SIT.offset[1] = 11;
    }

    /** The ways up, by how it lies and which way it means to face: never turned round on the ground, it picks the one that comes up nearest that way. */
    static final int SIT_UP = 0, KIP_UP = 1, OVER_AND_UP = 2, PUSH_UP = 3, SPRING_UP = 4, BACK_AND_UP = 5, RIGHTED = 6; // (the last: in water, nothing to push off)
    private static final Pose TUCKED = new Pose(), SNAPPED = new Pose(), CROUCHED = new Pose(), HOPPED = new Pose();
    /** Each one's shapes after lying there (then standing), and when it's in them. */
    private static final Pose[][] UPS;
    private static final float[][] UP_AT = {{0.34f, 0.68f}, {0.3f, 0.54f, 0.74f}, {0.38f, 0.7f}, {0.32f, 0.68f}, {0.28f, 0.54f, 0.72f}, {0.4f, 0.7f}, {}};

    static {
        // Rolled back onto the shoulders, knees to the chest, hands by the ears...
        TUCKED.set(Bone.ROOT, -128, 0, 0).set(Bone.CHEST, 28, 0, 0).set(Bone.HEAD, 25, 0, 0);
        TUCKED.set(Bone.RIGHT_ARM, -160, 0, 14).set(Bone.RIGHT_FOREARM, 105, 0, 0).set(Bone.LEFT_ARM, -160, 0, -14).set(Bone.LEFT_FOREARM, 105, 0, 0);
        TUCKED.set(Bone.RIGHT_LEG, -112, 0, 5).set(Bone.RIGHT_SHIN, 85, 0, 0).set(Bone.LEFT_LEG, -118, 0, -5).set(Bone.LEFT_SHIN, 95, 0, 0);
        // ...the legs whipped over and down, off the ground, hips leading, the back arched...
        SNAPPED.set(Bone.ROOT, -38, 0, 0).set(Bone.CHEST, -20, 0, 0).set(Bone.HEAD, 12, 0, 0);
        SNAPPED.set(Bone.RIGHT_ARM, -135, 0, 26).set(Bone.RIGHT_FOREARM, 25, 0, 0).set(Bone.LEFT_ARM, -135, 0, -26).set(Bone.LEFT_FOREARM, 25, 0, 0);
        SNAPPED.set(Bone.RIGHT_LEG, 14, 0, 8).set(Bone.RIGHT_SHIN, 62, 0, 0).set(Bone.LEFT_LEG, 4, 0, -8).set(Bone.LEFT_SHIN, 70, 0, 0);
        // ...and down on both feet, low.
        CROUCHED.set(Bone.ROOT, 22, 0, 0).set(Bone.CHEST, 14, 0, 0).set(Bone.HEAD, -20, 0, 0);
        CROUCHED.set(Bone.RIGHT_ARM, -48, 0, 24).set(Bone.RIGHT_FOREARM, 50, 0, 0).set(Bone.LEFT_ARM, -34, 0, -28).set(Bone.LEFT_FOREARM, 45, 0, 0);
        CROUCHED.set(Bone.RIGHT_LEG, -88, 0, 9).set(Bone.RIGHT_SHIN, 100, 0, 0).set(Bone.LEFT_LEG, -62, 0, -9).set(Bone.LEFT_SHIN, 96, 0, 0);
        // Face down, off the hands: the feet hopped in under it.
        HOPPED.set(Bone.ROOT, 52, 0, 0).set(Bone.CHEST, 16, 0, 0).set(Bone.HEAD, -34, 0, 0);
        HOPPED.set(Bone.RIGHT_ARM, -78, 0, 10).set(Bone.RIGHT_FOREARM, 8, 0, 0).set(Bone.LEFT_ARM, -78, 0, -10).set(Bone.LEFT_FOREARM, 8, 0, 0);
        HOPPED.set(Bone.RIGHT_LEG, -108, 0, 7).set(Bone.RIGHT_SHIN, 104, 0, 0).set(Bone.LEFT_LEG, -98, 0, -7).set(Bone.LEFT_SHIN, 108, 0, 0);
        for (Pose p : new Pose[] {TUCKED, SNAPPED, CROUCHED, HOPPED}) stand(p, 0);
        stand(SNAPPED, 5);
        UPS = new Pose[][] {{SIT, Presets.KNEEL}, {TUCKED, SNAPPED, CROUCHED}, {PUSH, Presets.KNEEL}, {PUSH, Presets.KNEEL}, {PUSH, HOPPED, CROUCHED}, {SIT, Presets.KNEEL}, {}};
    }

    /** Set down with its lowest point on the ground (or that many pixels off it). */
    private static void stand(Pose p, float up) {
        double low = Double.MAX_VALUE, was = Animator.size;
        Animator.size = 1;
        for (Vector3f m : joints(p)) low = Math.min(low, toWorld(m, Vec3d.ZERO, 0).y);
        Animator.size = (float) was;
        p.offset[1] += (float) ((low - RADIUS) * 16 / 0.9375) - up;
    }

    /** Which of them this is, the one another game says it is (-1: not said), and the way it means to face (degrees). */
    private int way = PUSH_UP, told = -1;
    float toward = Float.NaN;
    /** What it comes up into (null: stood easy). */
    Pose onto;

    /** Getting up now, as its own game has it (what `pack` sent). */
    void upAs(int sent) {
        told = sent / 2000;
        comeRound = true;
    }

    /** Getting up, as shown this frame: up the way it lies, turned to where it faces only on the last step, on its feet. */
    Pose rise(LivingEntity p, Vec3d at, float bodyYaw, float td, float lookPitch, float lookYaw) {
        float frame = lieYaw + MathHelper.wrapDegrees(bodyYaw - lieYaw) * turnShare();
        Pose shown = getUpPose(pose(p, at, frame, td), getUp, lookPitch, MathHelper.wrapDegrees(lookYaw - frame));
        turn(shown, MathHelper.wrapDegrees(frame - bodyYaw));
        keepAbove(shown, at, bodyYaw, at.y);
        return shown;
    }

    /** Turns a whole pose about the vertical through the feet by deg (model space), offset and all. */
    static void turn(Pose p, float deg) {
        if (Math.abs(deg) < 0.01f) return;
        Quaternionf y = new Quaternionf().rotationY((float) Math.toRadians(deg));
        setRot(p, Bone.ROOT, new Quaternionf(y).mul(rot(p, Bone.ROOT)));
        Vector3f o = y.transform(new Vector3f(p.offset[0], p.offset[1], p.offset[2]));
        p.offset[0] = o.x;
        p.offset[1] = o.y;
        p.offset[2] = o.z;
    }

    /** How far through getting up the body has turned from the way it lay to the way you face. */
    float turnShare() {
        float from = UP_AT[way].length == 0 ? 0 : UP_AT[way][UP_AT[way].length - 1] - 0.06f, u = MathHelper.clamp((getUp - from) / (1 - from), 0, 1);
        return u * u * (3 - 2 * u);
    }

    /** Getting up from limp at k (0..1): through the keyframes for how it lies, rotations blended as
     *  rotations (no spinning through odd angles), the head easing back to where the player looks. */
    Pose getUpPose(Pose limp, float k, float lookPitch, float lookYaw) {
        Pose[] mid = UPS[way];
        float[] at = UP_AT[way];
        int seg = 0;
        while (seg < at.length && k >= at[seg]) seg++;
        float t0 = seg == 0 ? 0 : at[seg - 1], t1 = seg == at.length ? 1 : at[seg], u = MathHelper.clamp((k - t0) / (t1 - t0), 0, 1);
        u = u * u * (3 - 2 * u);
        Pose a = seg == 0 ? limp : mid[seg - 1], b = seg == at.length ? onto != null ? onto : new Pose() : mid[seg];
        Pose out = Pose.lerp(a, b, u);
        Quaternionf qa = rot(a, Bone.ROOT), qb = rot(b, Bone.ROOT);
        setRot(out, Bone.ROOT, qa.slerp(qb, u));
        // Head: the whole head's turn, from the body's (limp) to the player's look.
        float hk = MathHelper.clamp(k / 0.5f, 0, 1);
        Quaternionf limpHead = rot(limp, Bone.ROOT).mul(rot(limp, Bone.CHEST)).mul(new Quaternionf().rotationZYX((float) Math.toRadians(tilt), 0, (float) Math.toRadians(nod)));
        Quaternionf look = new Quaternionf().rotationZYX(0, (float) Math.toRadians(lookYaw), (float) Math.toRadians(lookPitch));
        Vector3f he = net.pglol.kata.rig.Turns.angles(new Matrix3f().set(limpHead.slerp(look, hk * hk * (3 - 2 * hk))));
        out.set(Bone.HEAD, (float) Math.toDegrees(he.x) - lookPitch, (float) Math.toDegrees(he.y) - lookYaw, (float) Math.toDegrees(he.z));
        out.gait = true;
        return out;
    }

    private static Quaternionf rot(Pose p, Bone b) {
        return new Quaternionf().rotationZYX(p.rad(b, Pose.ROLL), p.rad(b, Pose.YAW), p.rad(b, Pose.PITCH));
    }

    private static void setRot(Pose p, Bone b, Quaternionf q) {
        Vector3f e = net.pglol.kata.rig.Turns.angles(new Matrix3f().set(q));
        p.set(b, (float) Math.toDegrees(e.x), (float) Math.toDegrees(e.y), (float) Math.toDegrees(e.z));
    }

    public static Ragdoll of(LivingEntity p) {
        return ACTIVE.get(p.getId());
    }

    /** Where a limp body's head lies, or null (they're on their feet). */
    public static Vec3d headOf(LivingEntity e) {
        Ragdoll r = of(e);
        return r == null ? null : r.head();
    }

    static void forget() {
        ACTIVE.clear();
        HEARD.clear();
        SWEPT.clear();
    }

    public static void stop(LivingEntity p) {
        ACTIVE.remove(p.getId());
    }

    /** The next one to go limp pitches over this fast as it falls (radians a second; a long fall tumbles, it doesn't drop standing). */
    static double nextTopple = 0.5;

    private static final java.util.Map<Integer, Long> SWEPT = new java.util.HashMap<>();
    private static final java.util.Map<Integer, Integer> TAKEN = new java.util.HashMap<>();

    /** Their feet are going out from under them: the fall about to start turns them right over. (How: 0 slipped, 1 a takedown, 2 a heavy one; and for those, above it, which way (degrees, + 180).) */
    static void sweep(int id, int how) {
        if (TAKEN.size() > 64) TAKEN.clear();
        TAKEN.put(id, how);
        if (SWEPT.size() > 64) SWEPT.clear();
        SWEPT.put(id, Clock.now());
    }

    /** Go limp from the pose last shown, carrying on at velocity v (blocks per second). */
    public static void start(LivingEntity p, Pose from, float bodyYaw, Vec3d v) {
        float before = Animator.sized(p);
        try {
            begin(p, from, bodyYaw, v);
        } finally {
            Animator.size = before;
        }
    }

    /** Once over everything that holds the body together: limbs their length, nothing folded into anything else, joints the right way. */
    private void joints() {
        for (int k = 0; k < LINKS.length; k++) keep(LINKS[k][0], LINKS[k][1], rest[k], false);
        for (int k = 0; k < SPANS.length; k++) keep(SPANS[k][0], SPANS[k][1], span[k], true);
        for (int a = 0; a < N; a++)
            for (int b = a + 1; b < N; b++) if (!JOINED[a][b]) keep(a, b, 0.2, true);
        for (double[] c : CLEAR) keep((int) c[0], (int) c[1], c[2], true);
        volume();
        hinges();
    }

    private static void begin(LivingEntity p, Pose from, float bodyYaw, Vec3d v) {
        Ragdoll r = new Ragdoll();
        Vec3d pos = p.getPos();
        // Never from a number that isn't one: a body thrown from nowhere took the whole game down (CHG-099).
        Pose sound = from == null ? new Pose() : from.copy();
        DummyAnim.heal(sound, new Pose());
        if (!finite(v)) v = Vec3d.ZERO;
        Vector3f[] m = joints(sound);
        for (int i = 0; i < N; i++) {
            Vec3d w = toWorld(m[i], pos, bodyYaw);
            r.x[i] = w.x;
            r.y[i] = w.y;
            r.z[i] = w.z;
        }
        for (int k = 0; k < LINKS.length; k++) r.rest[k] = r.dist(LINKS[k][0], LINKS[k][1]);
        for (int k = 0; k < SPANS.length; k++) r.span[k] = r.full(SPANS[k]) * 0.62;
        // Arms folded in a guard are tighter than a limp body's go: eased apart here, before it's given any speed. (Left to the first
        // step of the fall, that shove alone threw anyone knocked down out of a stance over forwards, whichever way they were hit.)
        for (int i = 0; i < 12; i++) r.joints();
        // Keep everything just above whatever it's standing on.
        r.settleOut(p.getWorld());
        double h = 1 / 240.0; // one physics step: the body starts exactly as fast as you were falling
        // A little forward topple and spin so no two falls come out alike.
        double yaw = Math.toRadians(bodyYaw);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double topple = nextTopple;
        nextTopple = 0.5;
        double spin = (new java.util.Random(p.getId() * 31L + Math.round(v.x * 4) * 7 + Math.round(v.z * 4)).nextDouble() - 0.5) * 0.8; // (the same on every screen)
        for (int i = 0; i < N; i++) {
            double up = r.y[i] - pos.y;
            double vx = v.x + fx * up * topple + fz * up * spin * 0.4, vz = v.z + fz * up * topple - fx * up * spin * 0.4;
            r.px[i] = r.x[i] - vx * h;
            r.py[i] = r.y[i] - v.y * h;
            r.pz[i] = r.z[i] - vz * h;
        }
        r.combat = nextCombat;
        nextCombat = false;
        r.flung = r.combat && v.length() > 12;
        // Knocked off its feet it goes over the way it's sent, head first or feet first (the same for everyone
        // watching), it doesn't sail off standing; and the guard it had falls open.
        double go = Math.hypot(v.x, v.z);
        Long sw = SWEPT.remove(p.getId());
        int how = sw == null || Clock.now() - sw >= 1_000_000_000L ? 0 : TAKEN.getOrDefault(p.getId(), 0);
        if (how > 0) {
            // Taken down: over backwards, away from whoever did it, whichever way they happened to be stepping.
            Vec3d d = Vec3d.fromPolar(0, (how >> 2) - 180);
            r.measure();
            double w = 9.5 / 240, on = Math.max(1.6, v.dotProduct(d)) / 240;
            r.solid(d.x * on, r.mvy, d.z * on, d.z * w, 0, -d.x * w, 1);
            r.takenTo = d;
            r.stayDown = (how & 3) == 2 ? 0.9f : 0.55f;
            r.loose = true;
        } else if (sw != null && Clock.now() - sw < 1_000_000_000L && go > 0.5) {
            // Slipped: the head goes the way the blow went, the feet up the other way, clean over in the air.
            r.measure();
            double w = 9.5 / 240;
            r.solid(r.mvx, r.mvy, r.mvz, v.z / go * w, 0, -v.x / go * w, 1);
            r.loose = true;
        } else if (r.combat && go > 2.5) {
            r.measure();
            double w = (2.6 + Math.min(2.2, go * 0.16)) / 240 * (spin > -0.12 ? 1 : -1);
            r.solid(r.mvx, r.mvy, r.mvz, v.z / go * w, spin * 2 / 240, -v.x / go * w, 0.9);
            r.loose = true;
        }
        r.who = p.getId();
        ACTIVE.put(p.getId(), r);
        if (ACTIVE.size() > 64) ACTIVE.clear();
    }

    /** A limb's full length: shoulder to elbow to hand (or hip to knee to foot). */
    private double full(int[] span) {
        int a = span[0], c = span[1], b = a == RS ? RE : a == LS ? LE : a == RHIP ? RK : LK;
        return dist(a, b) + dist(b, c);
    }

    /** Pairs that aren't joined keep apart (no part of the body passes into another). */
    private static final boolean[][] JOINED = new boolean[N][N];

    static {
        for (int[] l : LINKS) JOINED[l[0]][l[1]] = JOINED[l[1]][l[0]] = true;
        for (int i = 0; i < N; i++) JOINED[i][i] = true;
    }

    private double dist(int a, int b) {
        return Math.sqrt((x[a] - x[b]) * (x[a] - x[b]) + (y[a] - y[b]) * (y[a] - y[b]) + (z[a] - z[b]) * (z[a] - z[b]));
    }

    /** True once it has got back up (done with). */
    boolean finished() {
        return getUp >= 1;
    }

    /** At rest and ready to get up (or out of time). */
    /** Seconds left stuck against a wall it slammed into (see step). */
    float stuck;

    /** Stuck where it is, as it is, for this long (a wall it was thrown into). */
    void stick(float secs) {
        stick(secs, Vec3d.ZERO);
    }

    private static final int[] TRUNK = {PELVIS, NECK, RS, LS, RHIP, LHIP};
    /** Where the trunk is held while it's stuck, and for how long it has been. */
    private Vec3d[] trunk;
    private float stuckFor;
    /** The way into the wall it's stuck to. */
    private Vec3d into = Vec3d.ZERO;

    /** Stuck as it is, driven a little way into what it hit (push: how far, which way). */
    void stick(float secs, Vec3d push) {
        stuck = secs;
        stuckFor = 0;
        // Flat against it, along the way it went in: whatever's not there yet carries on to it.
        Vec3d n = push.lengthSquared() < 1e-6 ? null : push.normalize();
        into = n == null ? Vec3d.ZERO : n;
        double deep = -1e9;
        if (n != null) for (int i : TRUNK) deep = Math.max(deep, x[i] * n.x + y[i] * n.y + z[i] * n.z);
        trunk = new Vec3d[TRUNK.length];
        for (int k = 0; k < TRUNK.length; k++) {
            int i = TRUNK[k];
            Vec3d at = new Vec3d(x[i], y[i], z[i]);
            if (n != null) at = at.add(n.multiply((deep - at.dotProduct(n)) * 0.6)).add(push);
            trunk[k] = at;
        }
    }

    boolean resting() {
        return getUp >= 0;
    }

    /** In someone's hands. */
    boolean inHand() {
        return pinHead != null || pinHips != null;
    }

    /** How near it is to being back on its feet (0..1): a little of it's lying there, the rest's getting up. */
    float upShare() {
        return getUp >= 0 ? 0.2f + 0.8f * getUp : 0.2f * MathHelper.clamp(Math.max(still / Math.max(0.05f, stayDown), floated / 1.4f), 0, 1);
    }

    // ---- physics ----

    private static boolean finite(Vec3d v) {
        return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
    }

    /** Where every joint was when they were last all somewhere. */
    private final double[][] good = new double[3][];

    /** Every joint somewhere: if one isn't (a solve gone wrong), the body's back where it last was, at rest. */
    private void whole() {
        boolean ok = true;
        for (int i = 0; i < N && ok; i++) ok = Double.isFinite(x[i]) && Double.isFinite(y[i]) && Double.isFinite(z[i]) && Double.isFinite(px[i]) && Double.isFinite(py[i]) && Double.isFinite(pz[i]);
        if (ok) {
            good[0] = x.clone();
            good[1] = y.clone();
            good[2] = z.clone();
        } else if (good[0] != null) {
            for (int i = 0; i < N; i++) {
                x[i] = px[i] = good[0][i];
                y[i] = py[i] = good[1][i];
                z[i] = pz[i] = good[2][i];
            }
        }
    }

    /** The solid it's lying on (a truck, say), and for how long since it last touched it. */
    private net.pglol.kata.api.Solid under;
    private float offIt;

    /** Getting up on something that's going: it goes with it. */
    private void ride(float dt) {
        if (under == null || under instanceof net.minecraft.entity.Entity e && e.isRemoved()) return;
        Vec3d g = under.going(pelvis()).multiply(20 * dt);
        for (int i = 0; i < N; i++) {
            x[i] += g.x; px[i] += g.x;
            y[i] += g.y; py[i] += g.y;
            z[i] += g.z; pz[i] += g.z;
        }
    }

    /** Taken down: the way they're going over backwards, till their back's level (or it's been long enough, or something's in the way); null: not. */
    private Vec3d takenTo;

    /** The turn of a takedown carried through: whatever a foot still on the floor takes out of it is put back, never more than it was given. */
    private void carryOver() {
        measure();
        double ux = x[NECK] - x[PELVIS], uy = y[NECK] - y[PELVIS], uz = z[NECK] - z[PELVIS], ul = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1e-6;
        if (age > 0.32f || uy / ul < 0.25 && ux * takenTo.x + uz * takenTo.z > 0) {
            takenTo = null;
            return;
        }
        double spin = (wx * takenTo.z - wz * takenTo.x) * 240, lacks = 8 - spin;
        if (lacks > 0) solid(mvx, mvy, mvz, wx + takenTo.z * lacks / 240, wy, wz - takenTo.x * lacks / 240, 0.15);
    }

    void step(World w, float dt) {
        age += dt;
        if (frozen) return; // a dead body that's come to rest: it lies exactly as it lies, for good
        if (getUp >= 0) {
            ride(dt);
            getUp = Math.min(1, getUp + dt / (quickUp ? 0.38f : npc ? net.pglol.kata.Dummy.UP_TICKS[way] / 20f : combat ? 0.68f : GET_UP));
            return;
        }
        if (stuck > 0) {
            // Slammed into a wall and stuck there: the trunk held in the dent it made, the head and limbs
            // thrown on by the blow and dropping, all of it sliding down, slowly and then faster, until it
            // comes away (or the floor stops it).
            stuck -= dt;
            stuckFor += dt;
            double slide = (0.12 + 0.7 * stuckFor * stuckFor) * dt;
            for (int i : TRUNK) {
                net.minecraft.util.math.BlockPos b = net.minecraft.util.math.BlockPos.ofFloored(x[i] - into.x * 0.8, y[i] - slide - RADIUS, z[i] - into.z * 0.8); // (the floor in front of the wall: it's a little way into that)
                if (y[i] < y[PELVIS] + 0.05 && !w.getBlockState(b).getCollisionShape(w, b).isEmpty() && w.getBlockState(b.up()).getCollisionShape(w, b.up()).isEmpty()) slide = 0;
            }
            if (trunk != null) for (int k = 0; k < TRUNK.length; k++) trunk[k] = trunk[k].add(into.multiply(stuck < 0.35f ? -0.7 * dt : 0)).add(0, -slide, 0); // (and it peels off it at the end)
            if (stuck <= 0) {
                stuck = 0;
                trunk = null;
            }
        }
        // Fixed steps (Verlet keeps speed as distance per step, so the step can't change size).
        acc = Math.min(acc + dt, 0.1f);
        int steps = (int) (acc * 240);
        if (steps == 0) return;
        near(w);
        acc -= steps / 240f;
        double h = 1 / 240.0;
        double moved = 0;
        // The same air drag a falling player has (0.98 a tick), so the body and the camera fall as one.
        double drag = Math.pow(0.98, 20 * h);
        // Knocked down: it doesn't sail. Across, the air slows it hard (a couple of body lengths at most).
        double across = combat ? drag * Math.exp(-(flung ? 0.35 : 1.4) * h) : drag; // (thrown, it keeps what it was thrown with)
        if (dead && spanFrom != null) {
            // the limbs fall out long: arms nearly straight, legs straight, over about half a second
            float f = Math.min(1, age / 0.5f);
            // Down, and not come to rest: it's up on an arm or a leg under it. That gives way.
            if (sinceTouch < 0.16f && goes >= 0 && goes < 1.8 && age > 0.6f && still < 0.2f) slump = Math.min(1, slump + dt / 0.7f);
            for (int k = 0; k < SPANS.length; k++) {
                double full = spanFrom[k] / 0.62, want = full * MathHelper.lerp(slump, k < 2 ? 0.9 : 0.97, 0.45);
                span[k] = MathHelper.lerp(f, spanFrom[k], want);
            }
        }
        for (int s = 0; s < steps; s++) {
            // Dead: one body, one weight (until it's lying still, when the parts settle where they lie).
            // Living, there's still some hold in it: it flies as one body, limbs trailing, not each on its own.
            body(still < 0.25f && pinHead == null && pinR == null && trunk == null ? dead ? MathHelper.lerp(slump, 0.12, 0.012) : 0.022 : 0);
            if (takenTo != null) carryOver();
            touched = 0;
            tx = ty = tz = tnx = tny = tnz = 0;
            for (int i = 0; i < N; i++) {
                double vx = (x[i] - px[i]) * across, vy = (y[i] - py[i]) * drag, vz = (z[i] - pz[i]) * across;
                double sp = Math.sqrt(vx * vx + vy * vy + vz * vz), cap = 45 * h; // (never so fast a step goes through a wall)
                if (sp > cap) {
                    vx *= cap / sp;
                    vy *= cap / sp;
                    vz *= cap / sp;
                }
                px[i] = x[i];
                py[i] = y[i];
                pz[i] = z[i];
                x[i] += vx;
                y[i] += vy - GRAVITY * h * h;
                z[i] += vz;
                moved += Math.abs(vx) + Math.abs(vy) + Math.abs(vz);
            }
            for (int i = 0; i < N; i++) water(w, i, h);
            for (int it = 0; it < 4; it++) joints();
            for (int i = 0; i < N; i++) collide(w, i);
            if (near != null) for (int i = 0; i < N; i++) meet(i);
            if (trunk != null) for (int k = 0; k < TRUNK.length; k++) hold(TRUNK[k], trunk[k]);
            else if (pinHead == null && pinR == null) land(h);
            if (pinHips != null) hold(PELVIS, pinHips);
            if (pinR != null) hold(RH, pinR);
            if (pinL != null) hold(LH, pinL);
            if (pinHead != null) {
                hold(HEAD, pinHead);
                collide(w, HEAD); // held by the head, never through a wall
            }
        }
        whole();
        if (trunk == null && pinHead == null && pinHips == null && pinR == null) free(w, dt);
        crash(w);
        flex(dt);
        // (on something that's going, how fast it is over that)
        if (under != null && (offIt += dt) > 0.25f) under = null;
        double speed = moved / N / (steps * h);
        if (under != null) {
            Vec3d g = under.going(pelvis());
            speed = Math.max(0, speed - (Math.abs(g.x) + Math.abs(g.y) + Math.abs(g.z)) * 20);
        }
        still = speed < 0.35 ? still + dt : 0;
        // In water the body floats up and lies there a while (about 3 s) before it comes round.
        boolean afloat = inWater();
        // Never up while it's still falling or flying: only lying on something (the floor, a roof it landed
        // on) counts as still, and the time limits only run once it's down on something (or after a long
        // while, whatever happened).
        // (Hung over the side of a truck an NPC would never be lying on anything: there it's enough that it's come to rest.)
        boolean lying = afloat || supported(w) || npc && under != null && still > 0 && age > 1.2f;
        if (lying && still > 0) lain += dt;
        else lain = 0;
        if (!lying) still = 0;
        if (dead && lying && still > 0.35f && age > 0.6f) {
            frozen = true;
            for (int i = 0; i < N; i++) {
                px[i] = x[i];
                py[i] = y[i];
                pz[i] = z[i];
            }
        }
        boolean settled = age > (combat ? 0.3f : MIN_TIME) && still > (combat ? stayDown : 0.12);
        boolean longDown = age > MAX_TIME && lain > 0; // (never up out of a roll that's still going)
        floated = afloat ? floated + dt : 0;
        boolean ready = afloat ? (npc ? floated > 1.4f : wake && age > 1.0f) : (lying && (settled || longDown)) || npc && under != null && age > 2.5f || age > 12; // (nor does one hang folded over a car's edge for long)
        if (!stays && (comeRound || (!followsOwner && ready))) {
            getUp = 0;
            // Which way up it ended: chest towards the sky (on its back) or not.
            double ux = x[NECK] - x[PELVIS], uy = y[NECK] - y[PELVIS], uz = z[NECK] - z[PELVIS];
            double rx = x[RS] - x[LS], ry = y[RS] - y[LS], rz = z[RS] - z[LS];
            // Front = up x right (world, y up): pointing up means lying on the back.
            double fy = uz * rx - ux * rz;
            faceUp = fy > 0.25 * Math.sqrt(ux * ux + uy * uy + uz * uz) * Math.sqrt(rx * rx + ry * ry + rz * rz);
            // Two ways it can come up facing: down its legs (sitting up) or where its head was (pushing up). It takes the
            // one nearer where it means to face, rolling over onto its front or its back for it if need be.
            double lx = faceUp ? (x[RF] + x[LF]) / 2 - x[PELVIS] : -ux, lz = faceUp ? (z[RF] + z[LF]) / 2 - z[PELVIS] : -uz;
            if (lx * lx + lz * lz < 0.04) { lx = -ux; lz = -uz; }
            if (lx * lx + lz * lz < 1e-4) { lx = rz; lz = -rx; } // (folded up: square to the shoulders)
            float legs = (float) Math.toDegrees(Math.atan2(-lx, lz)), head = ux * ux + uz * uz < 1e-4 ? legs + 180 : (float) Math.toDegrees(Math.atan2(-ux, uz));
            float offLegs = Float.isNaN(toward) ? 0 : Math.abs(MathHelper.wrapDegrees(toward - legs)), offHead = Float.isNaN(toward) ? 0 : Math.abs(MathHelper.wrapDegrees(toward - head));
            boolean springy = combat && !afloat && Math.random() < 0.45;
            if (told >= 0 && told < UPS.length) way = told;
            else if (npc && afloat) way = RIGHTED;
            else if (faceUp) way = offHead + 40 < offLegs ? OVER_AND_UP : springy ? KIP_UP : SIT_UP;
            else way = offLegs + 40 < offHead ? BACK_AND_UP : springy ? SPRING_UP : PUSH_UP;
            lieYaw = way == SIT_UP || way == KIP_UP || way == BACK_AND_UP ? legs : head;
        }
    }

    /**
     * Knees only bend forward and elbows only bend back, like real ones: a joint that has been folded
     * the wrong way is mirrored across its limb's line (lengths stay the same, no speed is added).
     */
    private void hinges() {
        double ux = x[NECK] - x[PELVIS], uy = y[NECK] - y[PELVIS], uz = z[NECK] - z[PELVIS];
        double rx = x[RS] - x[LS] + x[RHIP] - x[LHIP], ry = y[RS] - y[LS] + y[RHIP] - y[LHIP], rz = z[RS] - z[LS] + z[RHIP] - z[LHIP];
        // Front = up x right.
        double fx = uy * rz - uz * ry, fy = uz * rx - ux * rz, fz = ux * ry - uy * rx;
        double fn = Math.sqrt(fx * fx + fy * fy + fz * fz);
        if (fn < 1e-6) return;
        fx /= fn;
        fy /= fn;
        fz /= fn;
        hinge(RHIP, RK, RF, fx, fy, fz, 1);
        hinge(LHIP, LK, LF, fx, fy, fz, 1);
        hinge(RS, RE, RH, fx, fy, fz, -1);
        hinge(LS, LE, LH, fx, fy, fz, -1);
    }

    /**
     * Dead: no one's holding the arms and legs bent any more, so they fall out long (over the first moments,
     * not in a snap), and the body flies, hits and bounces as one weight rather than a bag of loose parts.
     */
    /** As another game has this dead body: put there exactly and left lying (no more of its own physics). */
    void settleAs(short[] s, Vec3d pos) {
        match(s, pos, 1);
        frozen = true;
        for (int i = 0; i < N; i++) {
            px[i] = x[i];
            py[i] = y[i];
            pz[i] = z[i];
        }
    }

    boolean frozen() {
        return frozen;
    }

    /** Exactly as another of them lies and moves right now (the one who's just died was limp already). */
    void from(Ragdoll o) {
        if (o.getUp >= 0) return;
        for (int i = 0; i < N; i++) {
            x[i] = o.x[i];
            y[i] = o.y[i];
            z[i] = o.z[i];
            px[i] = o.px[i];
            py[i] = o.py[i];
            pz[i] = o.pz[i];
        }
        System.arraycopy(o.rest, 0, rest, 0, rest.length);
        System.arraycopy(o.span, 0, span, 0, span.length);
        sinceTouch = o.sinceTouch;
        loose = o.loose;
        flung = o.flung;
    }

    void layOut() {
        dead = true;
        spanFrom = span.clone();
    }

    // ---- the body has volume ----

    /** Arm and leg pieces: {from, to}. */
    private static final int[][] SEGS = {{RS, RE}, {RE, RH}, {LS, LE}, {LE, LH}, {RHIP, RK}, {RK, RF}, {LHIP, LK}, {LK, LF}};
    private static final double PXM = 0.9375 / 16;

    /**
     * Solid parts: no arm or leg passes into the torso (an 8 x 12 x 4 pixel block, the limb's own thickness
     * around it), and no limb through another (two 4-pixel limbs can only lie side by side). A limb pushed
     * out of the torso is moved most of the way itself; the torso gives a little.
     */
    private void volume() {
        double ox = (x[NECK] + x[PELVIS]) / 2, oy = (y[NECK] + y[PELVIS]) / 2, oz = (z[NECK] + z[PELVIS]) / 2;
        double ux = x[NECK] - x[PELVIS], uy = y[NECK] - y[PELVIS], uz = z[NECK] - z[PELVIS];
        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (ul < 1e-4) return;
        ux /= ul; uy /= ul; uz /= ul;
        double rx = x[LS] - x[RS] + x[LHIP] - x[RHIP], ry = y[LS] - y[RS] + y[LHIP] - y[RHIP], rz = z[LS] - z[RS] + z[LHIP] - z[RHIP];
        double t = rx * ux + ry * uy + rz * uz;
        rx -= ux * t; ry -= uy * t; rz -= uz * t;
        double rl = Math.sqrt(rx * rx + ry * ry + rz * rz);
        if (rl < 1e-4) return;
        rx /= rl; ry /= rl; rz /= rl;
        double fx = uy * rz - uz * ry, fy = uz * rx - ux * rz, fz = ux * ry - uy * rx;
        double hu = ul / 2, hr = 4 * PXM + 1.6 * PXM, hf = 2 * PXM + 1.8 * PXM;
        double[] ax = {rx, ry, rz}, ay = {ux, uy, uz}, az = {fx, fy, fz};
        for (int[] sg : SEGS) {
            boolean rooted = sg[0] == RS || sg[0] == LS || sg[0] == RHIP || sg[0] == LHIP;
            // the end of the piece, and its middle (a forearm across the chest with both ends out still counts)
            for (int k = 0; k < 2; k++) {
                if (k == 1 && rooted) continue; // (the upper half starts at the torso's own corner)
                double px0 = k == 0 ? x[sg[1]] : (x[sg[0]] + x[sg[1]]) / 2, py0 = k == 0 ? y[sg[1]] : (y[sg[0]] + y[sg[1]]) / 2, pz0 = k == 0 ? z[sg[1]] : (z[sg[0]] + z[sg[1]]) / 2;
                double dx = px0 - ox, dy = py0 - oy, dz = pz0 - oz;
                double a = dx * rx + dy * ry + dz * rz, b = dx * ux + dy * uy + dz * uz, c = dx * fx + dy * fy + dz * fz;
                double pa = hr - Math.abs(a), pb = hu - Math.abs(b), pc = hf - Math.abs(c);
                if (pa <= 0 || pb <= 0 || pc <= 0) continue;
                // out the shortest way (never out past the neck or hips: those are where limbs join it)
                double[] dir;
                double depth;
                if (pa < pc) { dir = ax; depth = pa * Math.signum(a == 0 ? (sg[0] == RS || sg[0] == RE || sg[0] == RHIP || sg[0] == RK ? -1 : 1) : a); }
                else { dir = az; depth = pc * Math.signum(c == 0 ? 1 : c); }
                double mx = dir[0] * depth, my = dir[1] * depth, mz = dir[2] * depth;
                if (k == 0) shove(sg[1], mx * 0.85, my * 0.85, mz * 0.85);
                else {
                    shove(sg[0], mx * 0.85, my * 0.85, mz * 0.85);
                    shove(sg[1], mx * 0.85, my * 0.85, mz * 0.85);
                }
                for (int q : new int[] {NECK, PELVIS, RS, LS, RHIP, LHIP}) shove(q, -mx * 0.15 / 3, -my * 0.15 / 3, -mz * 0.15 / 3);
            }
        }
        // limb through limb
        for (int i = 0; i < SEGS.length; i++)
            for (int j = i + 1; j < SEGS.length; j++) {
                if (i / 2 == j / 2) continue; // same limb
                apart(SEGS[i][0], SEGS[i][1], SEGS[j][0], SEGS[j][1], 3.6 * PXM, SEGS[i][0] == RS || SEGS[i][0] == LS || SEGS[i][0] == RHIP || SEGS[i][0] == LHIP,
                    SEGS[j][0] == RS || SEGS[j][0] == LS || SEGS[j][0] == RHIP || SEGS[j][0] == LHIP);
            }
    }

    private void shove(int i, double dx, double dy, double dz) {
        x[i] += dx;
        y[i] += dy;
        z[i] += dz;
    }

    /** Two limb pieces (a-b, c-d) at least `min` apart at their closest; a rooted piece's root stays put. */
    private void apart(int a, int b, int c, int d, double min, boolean rootAB, boolean rootCD) {
        double d1x = x[b] - x[a], d1y = y[b] - y[a], d1z = z[b] - z[a];
        double d2x = x[d] - x[c], d2y = y[d] - y[c], d2z = z[d] - z[c];
        double rx = x[a] - x[c], ry = y[a] - y[c], rz = z[a] - z[c];
        double A = d1x * d1x + d1y * d1y + d1z * d1z, E = d2x * d2x + d2y * d2y + d2z * d2z, F = d2x * rx + d2y * ry + d2z * rz;
        if (A < 1e-8 || E < 1e-8) return;
        double C = d1x * rx + d1y * ry + d1z * rz, B = d1x * d2x + d1y * d2y + d1z * d2z;
        double den = A * E - B * B;
        double s = den > 1e-9 ? MathHelper.clamp((B * F - C * E) / den, 0, 1) : 0;
        double t = (B * s + F) / E;
        if (t < 0) { t = 0; s = MathHelper.clamp(-C / A, 0, 1); }
        else if (t > 1) { t = 1; s = MathHelper.clamp((B - C) / A, 0, 1); }
        double qx = x[a] + d1x * s - (x[c] + d2x * t), qy = y[a] + d1y * s - (y[c] + d2y * t), qz = z[a] + d1z * s - (z[c] + d2z * t);
        double dist = Math.sqrt(qx * qx + qy * qy + qz * qz);
        if (dist >= min) return;
        if (dist < 1e-5) { qx = 0; qy = 1; qz = 0; dist = 1; }
        double k = (min - (dist >= 1 ? 0 : dist)) / dist * 0.5;
        if (dist == 1 && qy == 1) k = min * 0.5;
        // each piece moves its share, split between its ends by where along it the contact is
        double wa = rootAB ? 0 : 1 - s, wb = s * (rootAB ? 1.6 : 1), wc = rootCD ? 0 : 1 - t, wd = t * (rootCD ? 1.6 : 1);
        shove(a, qx * k * wa, qy * k * wa, qz * k * wa);
        shove(b, qx * k * wb, qy * k * wb, qz * k * wb);
        shove(c, -qx * k * wc, -qy * k * wc, -qz * k * wc);
        shove(d, -qx * k * wd, -qy * k * wd, -qz * k * wd);
    }

    // ---- landing: the whole body bounces, tumbles and rolls out ----

    /** Thrown (not just knocked over): it keeps its speed through the air. */
    private boolean flung;
    /** How long it stays lying once it's come to rest in a fight (s): longer after a slam. */
    float stayDown = 0.12f;
    private float lain;
    /** What it's touching this step: how many points, the middle of them and which way out of the surface (summed). */
    private int touched, bounces;
    private double tx, ty, tz, tnx, tny, tnz;
    /** Since it last came down on something, and since it last sprang off it (s of its own time). */
    private float sinceTouch = 9, sinceBounce = 9;
    /** The body as one thing, as of this step's start: its middle, how that's going, how it turns (all a step), its inertia. */
    private double mx, my, mz, mvx, mvy, mvz, wx, wy, wz, inert;

    private void measure() {
        mx = my = mz = mvx = mvy = mvz = 0;
        for (int i = 0; i < N; i++) {
            mx += x[i]; my += y[i]; mz += z[i];
            mvx += x[i] - px[i]; mvy += y[i] - py[i]; mvz += z[i] - pz[i];
        }
        mx /= N; my /= N; mz /= N; mvx /= N; mvy /= N; mvz /= N;
        double lx = 0, ly = 0, lz = 0, in = 0;
        for (int i = 0; i < N; i++) {
            double rx = x[i] - mx, ry = y[i] - my, rz = z[i] - mz;
            double ux = x[i] - px[i] - mvx, uy = y[i] - py[i] - mvy, uz = z[i] - pz[i] - mvz;
            lx += ry * uz - rz * uy;
            ly += rz * ux - rx * uz;
            lz += rx * uy - ry * ux;
            in += rx * rx + ry * ry + rz * rz;
        }
        inert = Math.max(1e-4, in / N);
        wx = lx / N / inert; wy = ly / N / inert; wz = lz / N / inert;
    }

    /** Every point's speed drawn k of the way to what it'd be if the body were one solid thing going (v) and turning (w). */
    private void solid(double vx, double vy, double vz, double ox, double oy, double oz, double k) {
        solid(vx, vy, vz, ox, oy, oz, k, false);
    }

    /** How much of what the trunk's told each part is told with it: the further out, the more it's left to be thrown about. */
    private static final double[] GIVE = new double[N];

    static {
        java.util.Arrays.fill(GIVE, 1);
        GIVE[HEAD] = 0.7;
        GIVE[RE] = GIVE[LE] = 0.4;
        GIVE[RH] = GIVE[LH] = 0.15;
        GIVE[RK] = GIVE[LK] = 0.5;
        GIVE[RF] = GIVE[LF] = 0.22;
    }

    /** As that; slack: the trunk's told, the limbs only part of it (they follow late, by what they hang from). */
    private void solid(double vx, double vy, double vz, double ox, double oy, double oz, double all, boolean slack) {
        for (int i = 0; i < N; i++) {
            double k = slack && !dead ? all * GIVE[i] : all;
            double rx = x[i] - mx, ry = y[i] - my, rz = z[i] - mz;
            double ux = x[i] - px[i], uy = y[i] - py[i], uz = z[i] - pz[i];
            ux += (vx + oy * rz - oz * ry - ux) * k;
            uy += (vy + oz * rx - ox * rz - uy) * k;
            uz += (vz + ox * ry - oy * rx - uz) * k;
            px[i] = x[i] - ux;
            py[i] = y[i] - uy;
            pz[i] = z[i] - uz;
        }
    }

    /** The step's start: measured, held together (k), limbs streaming out behind it when it flies fast. */
    private void body(double k) {
        measure();
        if (k <= 0) return;
        solid(mvx, mvy, mvz, wx, wy, wz, k, true);
        if (loose && age < 0.45f) sprawl(0.03);
        double sp = Math.sqrt(mvx * mvx + mvy * mvy + mvz * mvz) * 240;
        if (sinceTouch > 0.1f && sp > 3 && !dead) {
            double pull = Math.min(1, (sp - 3) / 9) * 2.6 / 240 / (sp / 240);
            for (int i : new int[] {RE, LE, RK, LK}) nudge(i, -mvx * pull * 0.5, -mvy * pull * 0.5, -mvz * pull * 0.5);
            for (int i : new int[] {RH, LH, RF, LF}) nudge(i, -mvx * pull, -mvy * pull, -mvz * pull);
        }
    }

    /** Knocked down out of a stance: for the first moments the arms and legs come open. */
    private boolean loose;

    /** Moved without any speed given to it. */
    private void nudge(int i, double dx, double dy, double dz) {
        x[i] += dx; y[i] += dy; z[i] += dz;
        px[i] += dx; py[i] += dy; pz[i] += dz;
    }

    /**
     * Coming down on something: one blow on the whole body where it hit, so it springs back up off it (less each
     * time) and turns over the way that corner of it was stopped; then, down for good with speed left, it rolls it
     * off along the ground, tucked in, like a body does; and the last of it settles without a shiver.
     */
    private void land(double h) {
        sinceTouch += h;
        sinceBounce += h;
        if (touched > 0) {
            double cx = tx / touched - mx, cy = ty / touched - my, cz = tz / touched - mz;
            double nl = Math.sqrt(tnx * tnx + tny * tny + tnz * tnz);
            if (nl > 1e-6) {
                double nx = tnx / nl, ny = tny / nl, nz = tnz / nl;
                double vx = mvx + wy * cz - wz * cy, vy = mvy + wz * cx - wx * cz, vz = mvz + wx * cy - wy * cx;
                double vn = vx * nx + vy * ny + vz * nz, hard = -vn / h;
                double whole = -(mvx * nx + mvy * ny + mvz * nz) / h; // (how hard the body itself is coming in)
                if (hard > 2.4 && whole > 1.6 && sinceBounce > 0.09f && bounces < 5) {
                    // Feet first the legs take it (they fold); on the back, a shoulder, the hips, it bounces.
                    double ux = x[NECK] - x[PELVIS], uy = y[NECK] - y[PELVIS], uz = z[NECK] - z[PELVIS], ul = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1e-6;
                    boolean legs = ny > 0.7 && uy / ul > 0.6;
                    double e = Math.min(0.46, 0.22 + (hard - 2.4) * 0.024) * (legs ? 0.25 : 1) * Math.pow(0.82, bounces);
                    double[] a = {cy * nz - cz * ny, cz * nx - cx * nz, cx * ny - cy * nx};
                    double in = inert * 0.67, j = -(1 + e) * vn / (1 + (a[0] * a[0] + a[1] * a[1] + a[2] * a[2]) / in);
                    double sx = vx - vn * nx, sy = vy - vn * ny, sz = vz - vn * nz, sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
                    double jx = nx * j, jy = ny * j, jz = nz * j;
                    if (sl > 1e-9) {
                        double[] b = {(cy * sz - cz * sy) / sl, (cz * sx - cx * sz) / sl, (cx * sy - cy * sx) / sl};
                        double f = Math.min(0.32 * j, sl / (1 + (b[0] * b[0] + b[1] * b[1] + b[2] * b[2]) / in));
                        jx -= sx / sl * f; jy -= sy / sl * f; jz -= sz / sl * f;
                    }
                    double ox = wx + (cy * jz - cz * jy) / in, oy = wy + (cz * jx - cx * jz) / in, oz = wz + (cx * jy - cy * jx) / in;
                    double ol = Math.sqrt(ox * ox + oy * oy + oz * oz), most = 8.5 * h;
                    if (ol > most) { ox *= most / ol; oy *= most / ol; oz *= most / ol; }
                    double gx = mvx + jx, gy = mvy + jy, gz = mvz + jz, go = Math.sqrt(gx * gx + gz * gz), fast = go / h;
                    if (!legs && ny > 0.7 && whole > 2 && fast > 4) {
                        // Going fast it skips up off the ground (lower each time), turning over the way it's going, and swung
                        // round on the way so it comes down across it, ready to roll.
                        gy = Math.max(gy, Math.min(4.4, 1.4 + 0.2 * fast) * Math.pow(0.6, bounces) * h);
                        double dx = gx / go, dz = gz / go, lie = Math.min(1, Math.abs((ux * dz - uz * dx) / ul));
                        double over = Math.min(8, fast * 0.6) * (0.45 + 0.55 * lie) * h - (ox * dz - oz * dx);
                        if (over > 0) { ox += dz * over; oz -= dx * over; }
                        oy += (ux * dx + uz * dz) / ul * (ux * dz - uz * dx >= 0 ? 1 : -1) * 2 * h * (1 - lie * lie);
                    }
                    oy = MathHelper.clamp(oy, -SWIRL * h, SWIRL * h);
                    solid(gx, gy, gz, ox, oy, oz, legs ? 0.35 : 0.85, true);
                    sinceBounce = 0;
                    if (!legs) bounces++;
                }
            }
            if (tny > 0.3 * nl) sinceTouch = 0;
        }
        if (sinceTouch > 0.16f || sinceBounce < 0.05f) {
            goes = -1;
            return;
        }
        spent(h);
        // On the ground. Rolling: turning over as fast as it's going along, no faster.
        measure();
        double sp = Math.sqrt(mvx * mvx + mvz * mvz), ms = sp / h;
        if (ms > 1.5) {
            double dx = mvx / sp, dz = mvz / sp;
            double ux = x[NECK] - x[PELVIS], uy = y[NECK] - y[PELVIS], uz = z[NECK] - z[PELVIS], ul = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1e-6;
            ux /= ul; uy /= ul; uz /= ul;
            // Lying across the way it goes it rolls over its side; lying along it, it's swung round to (or, fast, goes over its shoulders).
            double across = ux * dz - uz * dx, side = Math.min(1, Math.abs(across));
            double radius = MathHelper.lerp(side, 0.95, 0.33), turn = Math.min(sp / radius, 10.5 * h) * (side > 0.55 || ms > 7 ? 1 : 0.25);
            double flat = 1 - Math.min(1, Math.abs(uy) * 1.4);
            double yaw = (ux * dx + uz * dz) * (across >= 0 ? 1 : -1) * 2.6 * h * flat * (1 - side * side);
            double ease = 1 - 5.5 * h * h / sp; // (what the ground takes off it, rolling)
            double fresh = 1 - sinceTouch / 0.16;
            solid(mvx * ease, mvy, mvz * ease, dz * turn, yaw, -dx * turn, 0.05 * fresh * Math.min(1, (ms - 1.5) / 1.5 + 0.3), true);
            if (!dead) tuck(0.009); // (drawn in, loosely: they still flop over with it; a dead one's limbs are long, and fold for nothing)
        } else if (onEdge(h)) {
            // (going over, see there)
        } else if (still < 0.25f) {
            // The last of it: whatever's still swinging about dies down together, it doesn't wobble.
            // Left sitting up (or on its feet) it goes over, the way it's leaning.
            double ux = x[NECK] - x[PELVIS], uy = y[NECK] - y[PELVIS], uz = z[NECK] - z[PELVIS], ul = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1e-6, ll = Math.sqrt(ux * ux + uz * uz);
            double tip = uy / ul > 0.35 && ll > 1e-3 ? 3.2 * h : 0, tipX = tip == 0 ? 0 : uz / ll * tip, tipZ = tip == 0 ? 0 : -ux / ll * tip;
            solid(mvx * 0.985, mvy, mvz * 0.985, tip > 0 ? tipX : wx * 0.985, wy * 0.985, tip > 0 ? tipZ : wz * 0.985, 0.08);
        }
    }

    /** As fast as anything turns about the upright coming down (radians a second): it tips and rolls, it doesn't spin like a top. */
    private static final double SWIRL = 2.2;
    /** What it still has to go on along the ground (blocks a second; -1: in the air), and how high its middle was then. */
    private double goes = -1, goesY;

    /** Down on the ground nothing sets it going again but a drop: it only ever loses speed there, across and round. */
    private void spent(double h) {
        measure();
        double sp = Math.sqrt(mvx * mvx + mvz * mvz) / h;
        if (goes < 0) goes = sp;
        else {
            double drop = Math.max(0, goesY - my);
            goes = Math.max(0, Math.sqrt(goes * goes + 2 * GRAVITY * 0.5 * drop) - 1.6 * h);
        }
        goesY = my;
        double k = sp > goes ? goes / Math.max(1e-6, sp) : 1, most = Math.min(SWIRL, 0.3 + goes * 0.8) * h, less = Math.abs(wy) > most ? wy - Math.signum(wy) * most : 0;
        goes = Math.min(goes, sp);
        if (k == 1 && less == 0) return;
        for (int i = 0; i < N; i++) { // (as a whole: how its parts move about it is left alone)
            double qx = x[i] - mx, qz = z[i] - mz;
            px[i] += mvx * (1 - k) + less * qz;
            pz[i] += mvz * (1 - k) - less * qx;
        }
    }

    /** A dead one's limbs giving way under it (0..1, see step). */
    private float slump;
    /** How long it's been down on its side (s): held there by what it's lying against, it's let be in the end. */
    private float edge;
    /** Which way it's going over, and whether that was into a wall (or a kerb, or somebody) and it's going the other. */
    private double over;
    private boolean back;

    /** Down on its side, slow: nobody lies balanced on a shoulder and a hip. It goes over onto its front or its back, whichever it's nearer. */
    private boolean onEdge(double h) {
        double ux = x[NECK] - x[PELVIS], uy = y[NECK] - y[PELVIS], uz = z[NECK] - z[PELVIS], ul = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1e-6;
        ux /= ul; uy /= ul; uz /= ul;
        double rx = x[RS] - x[LS] + x[RHIP] - x[LHIP], ry = y[RS] - y[LS] + y[RHIP] - y[LHIP], rz = z[RS] - z[LS] + z[RHIP] - z[LHIP], t = rx * ux + ry * uy + rz * uz;
        rx -= ux * t; ry -= uy * t; rz -= uz * t;
        double rl = Math.sqrt(rx * rx + ry * ry + rz * rz), fy = (uz * rx - ux * rz) / (rl + 1e-6); // (the way the chest looks: how far up)
        if (Math.abs(uy) > 0.6 || rl < 1e-4 || Math.abs(fy) > 0.88 || edge > 3.2f) {
            if (Math.abs(fy) > 0.88) {
                edge = 0;
                back = false;
            }
            return false;
        }
        edge += h;
        still = 0;
        double spin = wx * ux + wy * uy + wz * uz, way = Math.abs(fy) > 0.12 ? -Math.signum(fy * ry) : spin != 0 ? Math.signum(spin) : 1;
        if (edge < 0.1f && !back) over = way;
        else if (!back && edge > 0.7f) { // (no way over there: it slides down off that and goes over on this side of it)
            back = true;
            over = -over;
        }
        if (back) way = over;
        double turn = way * Math.min(back ? 6.5 : 4.5, 1.5 + edge * 9) * h;
        // Turned about its own length, its weight left to come down with it, and hardly going anywhere.
        double ox = ux * turn, oy = uy * turn, oz = uz * turn;
        for (int i = 0; i < N; i++) {
            double k = 0.12 * GIVE[i], qx = x[i] - mx, qy = y[i] - my, qz = z[i] - mz, vx = x[i] - px[i], vy = y[i] - py[i], vz = z[i] - pz[i];
            px[i] = x[i] - (vx + (mvx * 0.985 + oy * qz - oz * qy - vx) * k);
            py[i] = y[i] - (vy + (mvy + oz * qx - ox * qz - vy) * k);
            pz[i] = z[i] - (vz + (mvz * 0.985 + ox * qy - oy * qx - vz) * k);
        }
        return true;
    }

    /** The back and neck give: how far the chest's bent forward and leant to its left off the hips, and the head off that (degrees), and how fast. */
    private double bow, lean, nod, tilt, bowV, leanV, nodV, tiltV;
    private Vec3d hipsAt, hipsV;

    /** The hips are stopped or thrown and what's above them carries on, whips over and comes back; rolling, the back rounds. */
    private void flex(float dt) {
        Vec3d at = pelvis();
        if (dt < 1e-4f) return;
        Vec3d was = hipsV, v = hipsAt == null || at.squaredDistanceTo(hipsAt) > 4 ? null : at.subtract(hipsAt).multiply(1 / dt);
        hipsAt = at;
        if (v != null && was != null) v = was.lerp(v, 1 - Math.exp(-dt / 0.025)); // (frames don't fall evenly)
        hipsV = v;
        Vec3d a = v == null || was == null ? Vec3d.ZERO : v.subtract(was);
        if (sinceTouch > 0.1f && a != Vec3d.ZERO) a = a.add(0, GRAVITY * dt, 0); // (falling, all of it falls alike)
        if (a.length() > 9) a = a.normalize().multiply(9);
        Vec3d up = new Vec3d(x[NECK] - x[PELVIS], y[NECK] - y[PELVIS], z[NECK] - z[PELVIS]).normalize();
        Vec3d right = new Vec3d(x[RS] - x[LS], y[RS] - y[LS], z[RS] - z[LS]).normalize(), front = up.crossProduct(right);
        double f = a.dotProduct(front), s = a.dotProduct(right);
        boolean rolling = sinceTouch < 0.16f && Math.hypot(mvx, mvz) * 240 > 1.5;
        double round = stuck > 0 ? 16 : rolling ? 24 : 0;
        bowV -= f * 85; leanV += s * 70; nodV -= f * 130; tiltV += s * 100;
        for (int n = Math.max(1, (int) Math.ceil(dt * 240)), i = 0; i < n; i++) {
            double h = dt / n;
            bowV += ((round - bow) * 150 - bowV * 11) * h;
            leanV += (-lean * 170 - leanV * 12) * h;
            nodV += ((round * 0.7 - nod) * 120 - nodV * 9) * h;
            tiltV += (-tilt * 130 - tiltV * 10) * h;
            bow = bent(bow + bowV * h, -22, 42); lean = bent(lean + leanV * h, -24, 24);
            nod = bent(nod + nodV * h, -35, 40); tilt = bent(tilt + tiltV * h, -28, 28);
            if (bow == -22 || bow == 42) bowV = 0;
            if (Math.abs(lean) == 24) leanV = 0;
            if (nod == -35 || nod == 40) nodV = 0;
            if (Math.abs(tilt) == 28) tiltV = 0;
        }
    }

    private static double bent(double v, double low, double high) {
        return Double.isFinite(v) ? MathHelper.clamp(v, low, high) : 0;
    }

    /** Rolling, it's drawn in: elbows by the ribs, hands to the chest, legs nearly together. */
    private void tuck(double k) {
        double ux = x[NECK] - x[PELVIS], uy = y[NECK] - y[PELVIS], uz = z[NECK] - z[PELVIS], ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        double rx = x[RS] - x[LS], ry = y[RS] - y[LS], rz = z[RS] - z[LS], rl = Math.sqrt(rx * rx + ry * ry + rz * rz);
        if (ul < 1e-4 || rl < 1e-4) return;
        ux /= ul; uy /= ul; uz /= ul; rx /= rl; ry /= rl; rz /= rl;
        double fx = uy * rz - uz * ry, fy = uz * rx - ux * rz, fz = ux * ry - uy * rx;
        for (int q = 0; q < 2; q++) {
            double o = q == 0 ? 1 : -1;
            int sh = q == 0 ? RS : LS, el = q == 0 ? RE : LE, ha = q == 0 ? RH : LH, hi = q == 0 ? RHIP : LHIP, kn = q == 0 ? RK : LK, fo = q == 0 ? RF : LF;
            toward(el, sh, -0.22, 0.05 * o, 0.04, ux, uy, uz, rx, ry, rz, fx, fy, fz, k);
            toward(ha, sh, -0.24, -0.1 * o, 0.26, ux, uy, uz, rx, ry, rz, fx, fy, fz, k);
            toward(kn, hi, -0.33, 0.01 * o, 0.1, ux, uy, uz, rx, ry, rz, fx, fy, fz, k);
            toward(fo, hi, -0.62, 0.01 * o, -0.04, ux, uy, uz, rx, ry, rz, fx, fy, fz, k);
        }
    }

    /** Thrown open: arms out and up off the shoulders, elbows and knees loosely bent, legs apart. */
    private void sprawl(double k) {
        double ux = x[NECK] - x[PELVIS], uy = y[NECK] - y[PELVIS], uz = z[NECK] - z[PELVIS], ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        double rx = x[RS] - x[LS], ry = y[RS] - y[LS], rz = z[RS] - z[LS], rl = Math.sqrt(rx * rx + ry * ry + rz * rz);
        if (ul < 1e-4 || rl < 1e-4) return;
        ux /= ul; uy /= ul; uz /= ul; rx /= rl; ry /= rl; rz /= rl;
        double fx = uy * rz - uz * ry, fy = uz * rx - ux * rz, fz = ux * ry - uy * rx;
        toward(RE, RS, 0.04, 0.22, 0.05, ux, uy, uz, rx, ry, rz, fx, fy, fz, k);
        toward(RH, RS, 0.16, 0.46, 0.2, ux, uy, uz, rx, ry, rz, fx, fy, fz, k);
        toward(LE, LS, -0.08, -0.21, 0.08, ux, uy, uz, rx, ry, rz, fx, fy, fz, k);
        toward(LH, LS, -0.12, -0.42, 0.26, ux, uy, uz, rx, ry, rz, fx, fy, fz, k);
        toward(RK, RHIP, -0.28, 0.08, 0.2, ux, uy, uz, rx, ry, rz, fx, fy, fz, k);
        toward(RF, RHIP, -0.55, 0.12, 0.06, ux, uy, uz, rx, ry, rz, fx, fy, fz, k);
        toward(LK, LHIP, -0.33, -0.05, 0.08, ux, uy, uz, rx, ry, rz, fx, fy, fz, k);
        toward(LF, LHIP, -0.62, -0.1, -0.1, ux, uy, uz, rx, ry, rz, fx, fy, fz, k);
    }

    private void toward(int i, int from, double up, double right, double front, double ux, double uy, double uz, double rx, double ry, double rz, double fx, double fy, double fz, double k) {
        nudge(i, (x[from] + ux * up + rx * right + fx * front - x[i]) * k, (y[from] + uy * up + ry * right + fy * front - y[i]) * k, (z[from] + uz * up + rz * right + fz * front - z[i]) * k);
    }

    /** Held by the hips as well as the head (lifted and swung over in a slam), or null. */
    Vec3d pinHips;

    /** Driven down out of a slam: let go of, all of it going this way (blocks a second). */
    /** Where one of its points is. */
    Vec3d at(int i) {
        return new Vec3d(x[i], y[i], z[i]);
    }

    /** Kept down: somebody's on top of it. */
    void hold() {
        still = 0;
        if (getUp < 0) return;
        getUp = told = -1;
        comeRound = quickUp = false;
    }

    /** How far through getting up it is (0 while it's limp). */
    float risen() {
        return Math.max(0, getUp);
    }

    /** Struck where it lies: the chest driven down, the head and limbs jumping off the floor with it (v: blocks a tick). */
    void jar(double v) {
        double k = 20 / 240.0 * v;
        for (int i = 0; i < N; i++) {
            boolean trunk = i == PELVIS || i == NECK || i == RS || i == LS || i == RHIP || i == LHIP;
            py[i] -= trunk ? -k * 0.4 : k * (i == HEAD ? 0.8 : i == RH || i == LH || i == RF || i == LF ? 1.3 : 0.9);
        }
    }

    void drive(Vec3d v) {
        pinHead = pinHips = null;
        for (int i = 0; i < N; i++) {
            px[i] = x[i] - v.x / 240;
            py[i] = y[i] - v.y / 240;
            pz[i] = z[i] - v.z / 240;
        }
        fresh();
        stayDown = 0.5f;
    }

    /** Run into something in the air: on from there at this speed (blocks a tick), turning as it was. */
    void redirect(Vec3d v) {
        if (stuck > 0 || pinHead != null) return;
        measure();
        solid(v.x / 12, v.y / 12, v.z / 12, wx * 1.4, wy, wz * 1.4, 0.9);
        fresh();
    }

    /** A new flight: its bounces and its lying there start over. */
    private void fresh() {
        still = lain = edge = 0;
        back = false;
        bounces = 0;
        sinceTouch = sinceBounce = 9;
        age = Math.min(age, 0.3f);
        getUp = told = -1;
    }

    /** How it's going as a whole (blocks a second). */
    Vec3d speed() {
        measure();
        return new Vec3d(mvx * 240, mvy * 240, mvz * 240);
    }

    /** The head's place now. */
    Vec3d head() {
        return new Vec3d(x[HEAD], y[HEAD], z[HEAD]);
    }

    private void hinge(int a, int m, int b, double fx, double fy, double fz, double sign) {
        double lx = x[b] - x[a], ly = y[b] - y[a], lz = z[b] - z[a];
        double ll = lx * lx + ly * ly + lz * lz;
        if (ll < 1e-6) return;
        // The front, square to the limb's line.
        double t = (fx * lx + fy * ly + fz * lz) / ll;
        double nx = fx - lx * t, ny = fy - ly * t, nz = fz - lz * t;
        double nn = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nn < 0.2) return; // limb points along the front: no clear "wrong way"
        nx /= nn;
        ny /= nn;
        nz /= nn;
        double off = (x[m] - x[a]) * nx + (y[m] - y[a]) * ny + (z[m] - z[a]) * nz;
        if (off * sign >= -0.01) return;
        double mx = -2 * off * nx, my = -2 * off * ny, mz = -2 * off * nz;
        x[m] += mx;
        y[m] += my;
        z[m] += mz;
        px[m] += mx;
        py[m] += my;
        pz[m] += mz;
    }

    /** How much each point floats against its weight (torso and head float, limbs about neutral). */
    private static final double[] FLOAT = new double[N];

    static {
        // A limp body floats all the way up and lies out on the surface: chest and head highest, arms
        // and thighs at the top too, only the hands and feet dipping a little under.
        java.util.Arrays.fill(FLOAT, 1.22);
        for (int i : new int[] {PELVIS, NECK, RS, LS, RHIP, LHIP}) FLOAT[i] = 1.4;
        FLOAT[HEAD] = 1.4;
        for (int i : new int[] {RH, LH}) FLOAT[i] = 1.14;
        for (int i : new int[] {RF, LF}) FLOAT[i] = 1.1;
    }

    /**
     * Water: a point going in fast smacks the surface (most of its speed gone, a splash); under the
     * surface the water drags it and holds it up, more the deeper it is, so the body floats.
     */
    private void water(World w, int i, double h) {
        BlockPos bp = BlockPos.ofFloored(x[i], y[i], z[i]);
        FluidState fs = w.getFluidState(bp);
        double depth = fs.isIn(FluidTags.WATER) ? bp.getY() + fs.getHeight(w, bp) - y[i] : -1;
        // Water above too: fully under, however near the top of its own block it is (else the body would
        // stall under every block's top instead of rising to the surface).
        if (depth > 0 && w.getFluidState(bp.up()).isIn(FluidTags.WATER)) depth = 1;
        boolean in = depth > 0;
        if (in) {
            double vx = x[i] - px[i], vy = y[i] - py[i], vz = z[i] - pz[i];
            if (!wet[i]) {
                double sp = Math.sqrt(vx * vx + vy * vy + vz * vz) / h;
                if (sp > 3) {
                    // The smack: the water doesn't get out of the way.
                    vx *= 0.45;
                    vy *= 0.3;
                    vz *= 0.45;
                    splash(w, x[i], bp.getY() + fs.getHeight(w, bp), z[i], sp);
                }
            }
            double keep = Math.exp(-3.5 * h);
            vx *= keep;
            vy *= Math.exp(-5.5 * h); // water resists going up and down most: a gentle drift to the top
            vz *= keep;
            vy += GRAVITY * FLOAT[i] * Math.min(1, depth / 0.2) * h * h; // full lift a little under the top: it rides at the surface
            px[i] = x[i] - vx;
            py[i] = y[i] - vy;
            pz[i] = z[i] - vz;
        }
        wet[i] = in;
    }

    private void splash(World w, double sx, double sy, double sz, double speed) {
        int n = (int) Math.min(24, 4 + speed * 1.2);
        for (int k = 0; k < n; k++) {
            double a = w.random.nextDouble() * Math.PI * 2, r = w.random.nextDouble() * 0.4;
            w.addParticle(net.pglol.kata.KataFx.DROP, sx + Math.cos(a) * r, sy, sz + Math.sin(a) * r, Math.cos(a) * 0.1, 0.2 + speed * 0.01, Math.sin(a) * 0.1);
            if (k % 3 == 0) w.addParticle(net.pglol.kata.KataFx.DROP, sx, sy - 0.2, sz, 0, -0.05, 0);
        }
        if (lastSplash < 0 || age - lastSplash > 0.3f) {
            lastSplash = age;
            w.playSound(sx, sy, sz, speed > 10 ? SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED : SoundEvents.ENTITY_PLAYER_SPLASH,
                SoundCategory.PLAYERS, (float) Math.min(1, 0.3 + speed * 0.05), 0.9f + w.random.nextFloat() * 0.2f, false);
        }
    }

    /** Is the body in water (any of its torso)? */
    boolean inWater() {
        return wet[PELVIS] || wet[NECK];
    }

    /**
     * Hit while limp (or getting up): the force goes into the body (velocity in blocks a tick, a little
     * more into the upper body) and it's sent flying again; any getting up starts over.
     */
    public void impulse(Vec3d v) {
        if (!finite(v)) return;
        if (v.length() > 0.3) stuck = 0; // a real knock tears it off the wall it was stuck to
        double k = 20 / 240.0; // blocks a tick to distance a physics step
        for (int i = 0; i < N; i++) {
            double s = i == HEAD || i == NECK || i == RS || i == LS ? 1.15 : i == RF || i == LF ? 0.8 : 1;
            px[i] -= v.x * k * s;
            py[i] -= v.y * k * s;
            pz[i] -= v.z * k * s;
        }
        flung = v.length() > 0.6;
        fresh();
        pinR = pinL = null;
        pinHead = pinHips = null;
        // Thrown, it turns over slowly as it goes (headlong), not left hanging in the air the way it was held.
        if (flung) {
            measure();
            double hl = Math.hypot(v.x, v.z), w = 3.4 / 240;
            if (hl > 0.05) solid(mvx, mvy, mvz, v.z / hl * w, 0, -v.x / hl * w, 0.9);
        }
    }

    /** This body's points relative to pos, as shorts in 1/256 blocks (to send). */
    short[] pack(Vec3d pos) {
        short[] s = new short[N * 3 + 1];
        s[N * 3] = (short) (getUp < 0 ? -1 : way * 2000 + Math.round(getUp * 1000)); // getting up yet (which way, and how far)
        for (int i = 0; i < N; i++) {
            s[i * 3] = (short) Math.max(-32000, Math.min(32000, Math.round((x[i] - pos.x) * 256)));
            s[i * 3 + 1] = (short) Math.max(-32000, Math.min(32000, Math.round((y[i] - pos.y) * 256)));
            s[i * 3 + 2] = (short) Math.max(-32000, Math.min(32000, Math.round((z[i] - pos.z) * 256)));
        }
        return s;
    }

    /**
     * Someone else's body: pull every point towards where their own game has it (relative to pos), a
     * share k of the way, without adding speed (so it settles into the same pose: on its back or its
     * front, limbs where they are).
     */
    void match(short[] s, Vec3d pos, float k) {
        if (s == null || s.length < N * 3) return;
        for (int i = 0; i < N; i++) {
            double tx = pos.x + s[i * 3] / 256.0, ty = pos.y + s[i * 3 + 1] / 256.0, tz = pos.z + s[i * 3 + 2] / 256.0;
            double dx = (tx - x[i]) * k, dy = (ty - y[i]) * k, dz = (tz - z[i]) * k;
            x[i] += dx;
            px[i] += dx;
            y[i] += dy;
            py[i] += dy;
            z[i] += dz;
            pz[i] += dz;
        }
    }

    /** The whole body borne along to where its hips are known to be (all but the last of the way, never a jump), falling as it will about them. */
    void along(Vec3d hips, float dt) {
        if (dt <= 0) return;
        Vec3d off = hips.subtract(pelvis());
        double k = off.lengthSquared() > 25 ? 1 : 1 - Math.exp(-14 * dt);
        for (int i = 0; i < N; i++) {
            x[i] += off.x * k; px[i] += off.x * k;
            y[i] += off.y * k; py[i] += off.y * k;
            z[i] += off.z * k; pz[i] += off.z * k;
        }
    }

    /** Shown just as another game has it at this moment: the points (x, y, z in the world) and how fast each is going (m/s). */
    void playAs(double[] at, double[] v, float k) {
        for (int i = 0; i < N; i++) {
            x[i] += (at[i * 3] - x[i]) * k;
            y[i] += (at[i * 3 + 1] - y[i]) * k;
            z[i] += (at[i * 3 + 2] - z[i]) * k;
            px[i] = x[i] - v[i * 3] / 240;
            py[i] = y[i] - v[i * 3 + 1] / 240;
            pz[i] = z[i] - v[i * 3 + 2] / 240;
        }
    }

    /** The points heard for someone else's body lately, each with when it came (oldest first). */
    private record Heard(long at, short[] points) { }
    private static final java.util.Map<Integer, java.util.ArrayDeque<Heard>> HEARD = new java.util.HashMap<>();
    private static int sendTicks;
    /** How far behind their real place another player is drawn (Minecraft eases them along): the body is shown as far behind. */
    private static final long BEHIND = 140_000_000L;

    static void heard(int entity, short[] points) {
        if (points.length < N * 3 + 1) return;
        if (HEARD.size() > 64) HEARD.clear();
        var q = HEARD.computeIfAbsent(entity, k -> new java.util.ArrayDeque<>());
        q.addLast(new Heard(Clock.now(), points));
        while (q.size() > 8) q.removeFirst();
    }

    /** What their game last said of this body, if it's still saying (a quarter of a second). */
    static short[] latest(int entity) {
        var q = HEARD.get(entity);
        return q == null || q.isEmpty() || Clock.now() - q.peekLast().at > 250_000_000L ? null : q.peekLast().points;
    }

    /** Their body's points as of where they're drawn now (between the two heard either side of it), if heard in the last half second. */
    static short[] heardFor(int entity) {
        var q = HEARD.get(entity);
        long now = Clock.now(), t = now - BEHIND;
        if (q == null || q.isEmpty() || now - q.peekLast().at > 500_000_000L) return null;
        Heard a = null, b = null;
        for (Heard h : q) {
            if (h.at <= t) a = h;
            else {
                b = h;
                break;
            }
        }
        if (a == null || t - a.at > 500_000_000L) return b == null ? null : b.points;
        if (b == null || a.points.length != b.points.length || a.points[N * 3] >= 0 != b.points[N * 3] >= 0) return a.points;
        double k = (t - a.at) / (double) Math.max(1, b.at - a.at);
        short[] o = new short[a.points.length];
        for (int i = 0; i < o.length; i++) o[i] = (short) Math.round(a.points[i] + (b.points[i] - a.points[i]) * k);
        return o;
    }

    /** Limp again, from getting up (it was never over for them). */
    void backDown() {
        getUp = -1;
        comeRound = quickUp = false;
        told = -1;
        still = 0;
        age = Math.min(age, 0.3f);
    }

    /** Every other tick while you're limp: send where your body's points are, for everyone else. */
    static void syncOut(net.minecraft.client.network.ClientPlayerEntity p) {
        Ragdoll r = of(p);
        if (r == null || ++sendTicks < 2) return;
        sendTicks = 0;
        if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(net.pglol.kata.KataNet.Rag.ID))
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new net.pglol.kata.KataNet.Rag(r.pack(p.getPos())));
    }

    /** Move the whole body by d (blocks) without changing how it's moving: carried along. */
    public void carry(Vec3d d) {
        for (int i = 0; i < N; i++) {
            x[i] += d.x;
            px[i] += d.x;
            y[i] += d.y;
            py[i] += d.y;
            z[i] += d.z;
            pz[i] += d.z;
        }
    }

    /**
     * Someone else's limp body, seen from here: it goes where their player really is (their own game runs
     * the fall and moves them; this one only flops the limbs). Carried by however far they moved since
     * last frame, then any drift pulled back: across always, up and down only when well off (lying on the
     * ground the pelvis is lower than in flight).
     */
    public void follow(Vec3d at, Vec3d was, float dt) {
        Vec3d want = at.add(0, 0.7, 0), pel = pelvis();
        if (was == null || pel.distanceTo(want) > 4) {
            carry(want.subtract(pel));
            return;
        }
        carry(at.subtract(was));
        Vec3d err = want.subtract(pelvis());
        double k = Math.min(1, dt * 6);
        double ey = Math.abs(err.y) > 1 ? (err.y - Math.signum(err.y)) * k : 0;
        carry(new Vec3d(err.x * k, ey, err.z * k));
    }

    /** Thrown, and flying on its own here till their game's word of it catches up (since when; 0: not), and where they were. */
    private long launched;
    private Vec3d launchedFrom;

    void launch(Vec3d v) {
        impulse(v);
        launched = Clock.now();
        launchedFrom = null;
    }

    /** Someone else's body, theirs now `at`: is it still ahead of what's been heard of it? Once it isn't, it's carried again. */
    boolean ahead(Vec3d at) {
        if (launched == 0) return false;
        if (launchedFrom == null) launchedFrom = at;
        if (at.squaredDistanceTo(launchedFrom) < 0.8 * 0.8 && Clock.now() - launched < 600_000_000L) return true;
        // (what carries it from here is where they go: the speed it had of its own comes off, or it'd go twice as fast)
        launched = 0;
        measure();
        for (int i = 0; i < N; i++) {
            px[i] += mvx;
            py[i] += mvy;
            pz[i] += mvz;
        }
        return false;
    }

    /** Held by the head at this point (null: let go). While held it stays down, however still it lies. */
    public void headAt(Vec3d at) {
        pinHead = at;
        if (at == null) pinHips = null;
        if (at != null) {
            still = 0;
            age = Math.min(age, 0.3f);
            getUp = -1;
            comeRound = false;
            quickUp = false;
        }
    }

    /** Catch the ledge: the hands are held at these points, the body hangs and swings from them. */
    public void pin(Vec3d right, Vec3d left) {
        pinR = right;
        pinL = left;
    }

    public boolean pinned() {
        return pinR != null || pinL != null;
    }

    private void hold(int i, Vec3d at) {
        x[i] = px[i] = at.x;
        y[i] = py[i] = at.y;
        z[i] = pz[i] = at.z;
    }

    /** Hold points a and b at length len (only pushing apart when min). */
    private void keep(int a, int b, double len, boolean min) {
        double dx = x[b] - x[a], dy = y[b] - y[a], dz = z[b] - z[a];
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d < 1e-6 || (min && d >= len)) return;
        double k = (d - len) / d * 0.5;
        x[a] += dx * k;
        y[a] += dy * k;
        z[a] += dz * k;
        x[b] -= dx * k;
        y[b] -= dy * k;
        z[b] -= dz * k;
    }

    /** Push a point out of any block it's in, the shortest way; it loses most of its speed along that
     *  surface (friction) and all of it into it. */
    private static boolean in(World w, double px, double py, double pz) {
        BlockPos p = BlockPos.ofFloored(px, py, pz);
        BlockState st = w.getBlockState(p);
        if (st.isAir()) return false;
        for (Box b : st.getCollisionShape(w, p).getBoundingBoxes()) if (b.offset(p).contains(px, py, pz)) return true;
        return false;
    }

    /** Left inside something (it was driven into a wall and has come loose, or died there): out of it the short way, all of it together, then it can fall. */
    private void free(World w, float dt) {
        if (!in(w, x[PELVIS], y[PELVIS], z[PELVIS]) && !in(w, x[NECK], y[NECK], z[NECK])) {
            // (The trunk's out: an arm or a leg still in there is drawn out after it, or it hangs by that.)
            for (int i = 0; i < N; i++) {
                if (i == PELVIS || i == NECK || !in(w, x[i], y[i], z[i])) continue;
                int to = i == RF || i == LF || i == RK || i == LK || i == RHIP || i == LHIP ? PELVIS : NECK;
                double k = Math.min(1, 4 * dt / Math.max(0.05, dist(i, to)));
                px[i] = x[i] += (x[to] - x[i]) * k;
                py[i] = y[i] += (y[to] - y[i]) * k;
                pz[i] = z[i] += (z[to] - z[i]) * k;
                still = 0;
            }
            return;
        }
        double best = 1.6;
        Vec3d way = null;
        for (net.minecraft.util.math.Direction d : net.minecraft.util.math.Direction.values()) {
            if (d == net.minecraft.util.math.Direction.DOWN) continue;
            for (double s = 0.05; s < best; s += 0.05) {
                double ox = d.getOffsetX() * s, oy = d.getOffsetY() * s, oz = d.getOffsetZ() * s;
                if (in(w, x[PELVIS] + ox, y[PELVIS] + oy, z[PELVIS] + oz) || in(w, x[NECK] + ox, y[NECK] + oy, z[NECK] + oz)) continue;
                best = s;
                way = new Vec3d(d.getOffsetX(), d.getOffsetY(), d.getOffsetZ());
                break;
            }
        }
        still = 0;
        if (way == null) return;
        Vec3d go = way.multiply(Math.min(best + RADIUS, 4 * dt));
        for (int i = 0; i < N; i++) {
            x[i] += go.x;
            y[i] += go.y;
            z[i] += go.z;
            px[i] += go.x;
            py[i] += go.y;
            pz[i] += go.z;
        }
    }

    private void collide(World w, int i) {
        BlockPos.Mutable bp = new BlockPos.Mutable();
        for (int bx = MathHelper.floor(x[i] - RADIUS); bx <= MathHelper.floor(x[i] + RADIUS); bx++) {
            for (int by = MathHelper.floor(y[i] - RADIUS); by <= MathHelper.floor(y[i] + RADIUS); by++) {
                for (int bz = MathHelper.floor(z[i] - RADIUS); bz <= MathHelper.floor(z[i] + RADIUS); bz++) {
                    bp.set(bx, by, bz);
                    BlockState st = w.getBlockState(bp);
                    if (st.isAir()) continue;
                    VoxelShape shape = st.getCollisionShape(w, bp);
                    if (shape.isEmpty()) continue;
                    List<Box> boxes = shape.getBoundingBoxes();
                    hitState = st;
                    if (net.pglol.kata.Glass.is(st) || st.isIn(net.pglol.kata.Glass.OVER)) {
                        BlockPos glass = net.pglol.kata.Glass.at(w, bp);
                        if (glass != null && through(w, i, glass, bp, boxes)) continue;
                    }
                    for (Box b0 : boxes) push(i, b0.offset(bx, by, bz).expand(RADIUS));
                }
            }
        }
    }

    /** Whose body it is. */
    private int who;

    /** Into glass, fast: through it, a little slower for it, the pane gone. (Only where this fall's worked out: everyone else is told.) */
    private boolean through(World w, int i, BlockPos glass, BlockPos at, List<Box> boxes) {
        if (trunk != null || pinHead != null || pinHips != null || pinned() || stuck > 0) return false;
        double vx = (x[i] - px[i]) * 240, vy = (y[i] - py[i]) * 240, vz = (z[i] - pz[i]) * 240;
        if (Math.hypot(vx, vz) < net.pglol.kata.Glass.THROUGH && Math.abs(vy) < net.pglol.kata.Glass.DOWN) return false;
        boolean met = false;
        for (Box b : boxes) met |= b.offset(at).expand(RADIUS).contains(x[i], y[i], z[i]);
        if (!met) return true; // (not into it yet)
        // The way all of it's going, not just that hand.
        measure();
        Vec3d way = new Vec3d(mvx, mvy, mvz).multiply(240);
        if (way.horizontalLength() < net.pglol.kata.Glass.THROUGH * 0.6 && Math.abs(way.y) < net.pglol.kata.Glass.DOWN * 0.7 || !Shards.through(w, who, glass, way)) return false;
        for (int k = 0; k < N; k++) {
            px[k] += (x[k] - px[k]) * 0.14;
            py[k] += (y[k] - py[k]) * 0.14;
            pz[k] += (z[k] - pz[k]) * 0.14;
        }
        return true;
    }

    /** The hardest the body went into anything this frame (m/s), where, and what it hit. */
    private double bump;
    private Vec3d bumpAt, bumpWay = new Vec3d(0, -1, 0);
    private BlockState hitState, bumpState;
    private float lastCrash = -1;

    /** Crashing into a wall or the floor hard: it's heard (the thud of the body on it). */
    private void crash(World w) {
        if (bumpSolid != null && bump > 3) met();
        // (a dead body's settling never thuds: only the real impacts of its fall)
        if (bump > (lastCrash < 0 && !dead ? 3.8 : 6.5) && bumpAt != null && bumpState != null && age - lastCrash > 0.22f && !(dead && age > 2.5f)) {
            lastCrash = age;
            // It's drawn, too, for whoever it happened to, and for whoever sent them (Frames.crash).
            var me = net.minecraft.client.MinecraftClient.getInstance().player;
            boolean own = me != null && ACTIVE.get(me.getId()) == this;
            boolean loose = trunk == null && pinHead == null && pinR == null && pinL == null && pinHips == null; // (getting up, or held: not a crash)
            if (loose && (own && bump > 8 || !own && bump > 10 && Fight.sent() >= 0 && ACTIVE.get(Fight.sent()) == this)) Frames.crash(pelvis(), bumpWay, (float) MathHelper.clamp(bump / 12, 0.75, 1.4), !own);
            float k = (float) MathHelper.clamp((bump - 6.5) / 8, 0, 1);
            if (w instanceof net.minecraft.client.world.ClientWorld cw) {
                cw.playSound(bumpAt.x, bumpAt.y, bumpAt.z, bumpState.getSoundGroup().getHitSound(), net.minecraft.sound.SoundCategory.PLAYERS, 0.45f + 0.35f * k, 0.7f, false);
                cw.playSound(bumpAt.x, bumpAt.y, bumpAt.z, net.pglol.kata.Sfx.of(Math.abs(bumpWay.y) > 0.6 ? bump > 10 ? "body_slam" : "body_fall" : bump > 9 ? "wall_slam" : "body_fall"), net.minecraft.sound.SoundCategory.PLAYERS, 0.7f + 0.3f * k, 1, false);
            }
        }
        bump = 0;
    }

    // ---- solids (a car): whichever way they stand, and whether or not they're moving ----

    /** The ones this body could reach this frame (null: none), the one it hit hardest, and when it last told of hitting one. */
    private List<net.pglol.kata.api.Solid> near;
    private net.pglol.kata.api.Solid bumpSolid;
    private long metAt;

    private void near(World w) {
        near = null;
        if (net.pglol.kata.Solids.in(w).isEmpty()) return;
        Box round = new Box(pelvis(), pelvis()).expand(3);
        for (var s : net.pglol.kata.Solids.in(w)) if (s.bounds().intersects(round)) (near == null ? near = new java.util.ArrayList<>() : near).add(s);
    }

    /** As push, out of the pieces of a solid: against the way each face really looks, and against how it's going itself. */
    private void meet(int i) {
        for (var s : near) for (var p : s.pieces()) {
            double l = p.left(x[i], z[i]), f = p.ahead(x[i], z[i]);
            if (Math.abs(l) > p.hx + RADIUS || Math.abs(f) > p.hz + RADIUS || y[i] < p.low - RADIUS) continue;
            double sl = p.slope(), sq = Math.sqrt(1 + sl * sl), over = (y[i] - p.top(f)) / sq;
            if (over > RADIUS) continue;
            double pl = p.left(px[i], pz[i]), pf = p.ahead(px[i], pz[i]);
            // Out by the face it came in by, else by the nearest.
            double[] deep = {RADIUS - over, p.hx + RADIUS - Math.abs(l), p.hz + RADIUS - Math.abs(f), y[i] - p.low + RADIUS};
            int best = (py[i] - p.top(pf)) / sq >= RADIUS - 1e-4 ? 0 : py[i] <= p.low - RADIUS + 1e-4 ? 3 : Math.abs(pl) >= p.hx + RADIUS - 1e-4 ? 1 : Math.abs(pf) >= p.hz + RADIUS - 1e-4 ? 2 : -1;
            if (best < 0) {
                best = 0;
                for (int k = 1; k < 3; k++) if (deep[k] < deep[best]) best = k;
            }
            double nl = best == 1 ? Math.signum(l) : 0, nf = best == 2 ? Math.signum(f) : best == 0 ? -sl / sq : 0, ny = best == 0 ? 1 / sq : best == 3 ? -1 : 0;
            double nx = nl * p.cos - nf * p.sin, nz = nl * p.sin + nf * p.cos;
            Vec3d g = s.going(new Vec3d(x[i], y[i], z[i])).multiply(1 / 12.0); // (a tick's worth, to a step's)
            double vx = x[i] - px[i] - g.x, vy = y[i] - py[i] - g.y, vz = z[i] - pz[i] - g.z, vn = vx * nx + vy * ny + vz * nz, into = Math.max(0, -vn);
            if (into > 0) {
                under = s;
                offIt = 0;
                if (into * 240 > bump) {
                    bump = into * 240;
                    bumpAt = new Vec3d(x[i], y[i], z[i]);
                    bumpWay = new Vec3d(-nx, -ny, -nz);
                    bumpState = s.made();
                    bumpSolid = s;
                }
                touched++;
                tx += x[i]; ty += y[i]; tz += z[i];
                tnx += nx; tny += ny; tnz += nz;
            }
            vx -= nx * vn; vy -= ny * vn; vz -= nz * vn;
            double vt = Math.sqrt(vx * vx + vy * vy + vz * vz), keep = vt > 1e-9 ? Math.max(0, 1 - (sinceTouch < 0.3f && vt * 240 > 1.2 ? MU * 0.35 : MU) * into / vt) : 0, back = into > 0 ? 0 : vn;
            x[i] += nx * deep[best]; y[i] += ny * deep[best]; z[i] += nz * deep[best];
            px[i] = x[i] - vx * keep - nx * back - g.x;
            py[i] = y[i] - vy * keep - ny * back - g.y;
            pz[i] = z[i] - vz * keep - nz * back - g.z;
        }
    }

    /** It hit one hard enough to feel: whoever works this body's fall out tells the server, once a hit. */
    private void met() {
        if (followsOwner || dead || trunk != null || pinHead != null && bump < 8 || Clock.now() - metAt < 250_000_000L || !(bumpSolid instanceof net.minecraft.entity.Entity s)) return;
        for (var en : ACTIVE.entrySet()) if (en.getValue() == this) {
            metAt = Clock.now();
            net.pglol.kata.Solids.tell.accept(new net.pglol.kata.Solids.Met(en.getKey(), s.getId(), bumpAt, bumpWay, (float) (bump / 20), false));
        }
    }

    private boolean push(int i, Box b) {
        if (!b.contains(x[i], y[i], z[i])) return false;
        // Out through the face it came in by (where it was last step), else the nearest face.
        int best = -1;
        if (py[i] >= b.maxY - 1e-4) best = 3;
        else if (py[i] <= b.minY + 1e-4) best = 2;
        else if (px[i] <= b.minX + 1e-4) best = 0;
        else if (px[i] >= b.maxX - 1e-4) best = 1;
        else if (pz[i] <= b.minZ + 1e-4) best = 4;
        else if (pz[i] >= b.maxZ - 1e-4) best = 5;
        if (best < 0) {
            double[] d = {x[i] - b.minX, b.maxX - x[i], y[i] - b.minY, b.maxY - y[i], z[i] - b.minZ, b.maxZ - z[i]};
            best = 3;
            for (int k = 0; k < 6; k++) if (d[k] < d[best]) best = k;
        }
        // Hard hits rebound some of the speed going into the surface (a body bounces and, struck on one
        // side only, flips over what it hit); soft contacts give it all up so the body settles. Sliding
        // along the surface, friction takes speed in proportion to how hard the point presses into it
        // (real friction): a hand brushing a wall slides freely, a body lying on the ground stops.
        int axis = best / 2;
        double face = switch (best) { case 0 -> b.minX; case 1 -> b.maxX; case 2 -> b.minY; case 3 -> b.maxY; case 4 -> b.minZ; default -> b.maxZ; };
        double[] pos = {x[i], y[i], z[i]};
        double[] v = {x[i] - px[i], y[i] - py[i], z[i] - pz[i]};
        double vn = v[axis];
        boolean inward = best % 2 == 0 ? vn > 0 : vn < 0;
        double into = inward ? Math.abs(vn) : 0;
        if (into * 240 > bump) {
            bump = into * 240;
            bumpAt = new Vec3d(x[i], y[i], z[i]);
            double to = best % 2 == 0 ? 1 : -1;
            bumpWay = new Vec3d(axis == 0 ? to : 0, axis == 1 ? to : 0, axis == 2 ? to : 0);
            bumpState = hitState;
            bumpSolid = null;
        }
        if (inward) {
            touched++;
            tx += x[i]; ty += y[i]; tz += z[i];
            double o = best % 2 == 0 ? -1 : 1;
            if (axis == 0) tnx += o;
            else if (axis == 1) tny += o;
            else tnz += o;
        }
        pos[axis] = face;
        int a1 = (axis + 1) % 3, a2 = (axis + 2) % 3;
        double vt = Math.sqrt(v[a1] * v[a1] + v[a2] * v[a2]);
        double keepT = vt > 1e-9 ? Math.max(0, 1 - (sinceTouch < 0.3f && vt * 240 > 1.2 ? MU * 0.35 : MU) * into / vt) : 0;
        v[a1] *= keepT;
        v[a2] *= keepT;
        if (inward) v[axis] = 0; // (what springs back is the whole body: see land)
        x[i] = pos[0];
        y[i] = pos[1];
        z[i] = pos[2];
        px[i] = pos[0] - v[0];
        py[i] = pos[1] - v[1];
        pz[i] = pos[2] - v[2];
        return true;
    }

    private void settleOut(World w) {
        for (int i = 0; i < N; i++) {
            px[i] = x[i];
            py[i] = y[i];
            pz[i] = z[i];
            collide(w, i);
        }
    }

    /** Where the pelvis lies now (for standing the player up there). */
    /** Sunk into the ground by d (a body fading away): no physics, just down. */
    void sink(double d) {
        for (int i = 0; i < N; i++) {
            y[i] -= d;
            py[i] -= d;
        }
    }

    /** Every point of the body in the world, between the last physics step and this one. */
    Vec3d[] points(float td) {
        Vec3d[] w = new Vec3d[N];
        for (int i = 0; i < N; i++) w[i] = new Vec3d(x[i], y[i], z[i]);
        return w;
    }

        /** Lying on the ground, it doesn't slide on: its speed across bled off (f kept of it). */
    void damp(float f) {
        for (int i = 0; i < N; i++) {
            px[i] = x[i] - (x[i] - px[i]) * f;
            pz[i] = z[i] - (z[i] - pz[i]) * f;
        }
    }

    /** Lying on something: the pelvis, the chest or both feet just above solid ground. */
    boolean supported(World w) {
        // (A point counts only in the open with ground just under it: pressed into a wall it's stuck to, or
        // sliding down one, the wall under it is no floor, and a body pinned mid-air never gets up there.)
        if (stuck > 0) return false;
        int on = 0;
        for (int i : new int[] {PELVIS, NECK, RF, LF, HEAD}) {
            net.minecraft.util.math.BlockPos at = net.minecraft.util.math.BlockPos.ofFloored(x[i], y[i], z[i]);
            if (!w.getBlockState(at).getCollisionShape(w, at).isEmpty()) continue; // in something: not lying on it
            net.minecraft.util.math.BlockPos b = net.minecraft.util.math.BlockPos.ofFloored(x[i], y[i] - RADIUS - 0.12, z[i]);
            if (near != null && !Double.isNaN(net.pglol.kata.Solids.top(w, x[i], z[i], y[i], y[i] - RADIUS - 0.12))) on++;
            else if (!w.getBlockState(b).getCollisionShape(w, b).isEmpty()) on++;
        }
        // And not falling any more (its pelvis barely moving down).
        return on >= 2 && py[PELVIS] - y[PELVIS] < 0.02;
    }

        Vec3d pelvis() {
        return new Vec3d(x[PELVIS], y[PELVIS], z[PELVIS]);
    }

    // ---- the rig from the points ----

    /** The pose for these points, for a player at pos facing bodyYaw. */
    Pose pose(LivingEntity p, Vec3d pos, float bodyYaw, float td) {
        Vector3f[] m = new Vector3f[N];
        for (int i = 0; i < N; i++) m[i] = Animator.toModel(new Vec3d(x[i], y[i], z[i]), pos, bodyYaw);
        Pose out = new Pose();
        out.gait = true;
        // Torso: up from pelvis to neck, right from left shoulder to right (the model's right is -x).
        Vector3f up = new Vector3f(m[NECK]).sub(m[PELVIS]).normalize();
        Vector3f right = new Vector3f(m[RS]).sub(m[LS]);
        right.sub(new Vector3f(up).mul(right.dot(up))).normalize();
        Vector3f c0 = new Vector3f(right).negate(), c1 = new Vector3f(up).negate();
        Vector3f c2 = new Vector3f(c0).cross(c1);
        Vector3f e = net.pglol.kata.rig.Turns.angles(new Matrix3f(c0, c1, c2));
        if (!Float.isFinite(e.x) || !Float.isFinite(e.y) || !Float.isFinite(e.z)) return out;
        out.set(Bone.ROOT, (float) Math.toDegrees(e.x), (float) Math.toDegrees(e.y), (float) Math.toDegrees(e.z));
        Quaternionf q = new Quaternionf().rotationZYX(e.z, e.y, e.x);
        Vector3f feet = new Vector3f(0, Rig.FEET_Y, 0), hipRest = new Vector3f(0, 12, 0);
        Vector3f turned = q.transform(new Vector3f(hipRest).sub(feet)).add(feet);
        Vector3f off = new Vector3f(m[PELVIS]).sub(turned);
        out.offset[0] = off.x;
        out.offset[1] = off.y;
        out.offset[2] = off.z;
        // The head turns with the body (Minecraft's own look is taken back out).
        float look = MathHelper.lerp(td, p.prevPitch, p.getPitch());
        float headYaw = MathHelper.wrapDegrees(MathHelper.lerpAngleDegrees(td, p.prevHeadYaw, p.headYaw) - bodyYaw);
        out.set(Bone.CHEST, (float) bow, 0, (float) lean);
        Quaternionf hq = new Quaternionf(q).mul(rot(out, Bone.CHEST)).mul(new Quaternionf().rotationZYX((float) Math.toRadians(tilt), 0, (float) Math.toRadians(nod)));
        Vector3f he = net.pglol.kata.rig.Turns.angles(new Matrix3f().set(hq));
        out.set(Bone.HEAD, (float) Math.toDegrees(he.x) - look, (float) Math.toDegrees(he.y) - headYaw, (float) Math.toDegrees(he.z));
        // Limbs reach for their hands and feet.
        Matrix4f inv = Animator.armFrame(out).invert();
        Animator.reach(out, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, new Vector3f(-5, 2, 0), m[RH], inv, 1);
        Animator.reach(out, Bone.LEFT_ARM, Bone.LEFT_FOREARM, new Vector3f(5, 2, 0), m[LH], inv, 1);
        Matrix4f invRoot = rootFrame(out).invert();
        Animator.stride(out, Bone.RIGHT_LEG, Bone.RIGHT_SHIN, new Vector3f(-1.9f, 12, 0), m[RF], invRoot);
        Animator.stride(out, Bone.LEFT_LEG, Bone.LEFT_SHIN, new Vector3f(1.9f, 12, 0), m[LF], invRoot);
        return out;
    }

    /** The legs' parent frame: the body's offset and lean about the feet (no chest bend), in pixels. */
    static Matrix4f rootFrame(Pose p) {
        return new Matrix4f().translate(p.offset[0], p.offset[1], p.offset[2])
            .translate(0, Rig.FEET_Y, 0)
            .rotate(new Quaternionf().rotationZYX(p.rad(Bone.ROOT, Pose.ROLL), p.rad(Bone.ROOT, Pose.YAW), p.rad(Bone.ROOT, Pose.PITCH)))
            .translate(0, -Rig.FEET_Y, 0);
    }

    /** Joint positions for a pose, in model pixels. */
    /**
     * Getting up never goes into the ground: if any part of the pose would be below the ground the
     * player stands on, the whole body is lifted just clear of it.
     */
    static void keepAbove(Pose pose, Vec3d pos, float bodyYaw, double ground) {
        double low = Double.MAX_VALUE;
        for (Vector3f m : joints(pose)) low = Math.min(low, toWorld(m, pos, bodyYaw).y);
        double sink = ground - (low - RADIUS);
        if (sink > 0) pose.offset[1] -= (float) (sink * 16 / 0.9375 / Animator.size);
    }

    static Vector3f[] joints(Pose pose) {
        Vector3f[] m = new Vector3f[N];
        Matrix4f root = rootFrame(pose);
        Matrix4f chest = Animator.armFrame(pose);
        m[PELVIS] = root.transformPosition(new Vector3f(0, 12, 0));
        m[NECK] = chest.transformPosition(new Vector3f(0, 0, 0));
        m[HEAD] = chest.transformPosition(new Vector3f(0, -4.5f, 0));
        arm(m, chest, pose, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, new Vector3f(-5, 2, 0), RS, RE, RH);
        arm(m, chest, pose, Bone.LEFT_ARM, Bone.LEFT_FOREARM, new Vector3f(5, 2, 0), LS, LE, LH);
        leg(m, root, pose, Bone.RIGHT_LEG, Bone.RIGHT_SHIN, new Vector3f(-1.9f, 12, 0), RHIP, RK, RF);
        leg(m, root, pose, Bone.LEFT_LEG, Bone.LEFT_SHIN, new Vector3f(1.9f, 12, 0), LHIP, LK, LF);
        return m;
    }

    private static void arm(Vector3f[] m, Matrix4f frame, Pose p, Bone upper, Bone lower, Vector3f s, int a, int b, int c) {
        Quaternionf r = new Quaternionf().rotationZYX(p.rad(upper, Pose.ROLL), p.rad(upper, Pose.YAW), p.rad(upper, Pose.PITCH));
        float bend = p.rad(lower, Pose.PITCH);
        Vector3f elbow = r.transform(new Vector3f(0, 4, 0)).add(s);
        Vector3f hand = r.transform(new Vector3f(0, 4 + 6.5f * MathHelper.cos(bend), -6.5f * MathHelper.sin(bend))).add(s);
        m[a] = frame.transformPosition(new Vector3f(s));
        m[b] = frame.transformPosition(elbow);
        m[c] = frame.transformPosition(hand);
    }

    private static void leg(Vector3f[] m, Matrix4f frame, Pose p, Bone upper, Bone lower, Vector3f s, int a, int b, int c) {
        Quaternionf r = new Quaternionf().rotationZYX(p.rad(upper, Pose.ROLL), p.rad(upper, Pose.YAW), p.rad(upper, Pose.PITCH));
        float bend = p.rad(lower, Pose.PITCH);
        Vector3f knee = r.transform(new Vector3f(0, 6, 0)).add(s);
        Vector3f foot = r.transform(new Vector3f(0, 6 + 6 * MathHelper.cos(bend), 6 * MathHelper.sin(bend))).add(s);
        m[a] = frame.transformPosition(new Vector3f(s));
        m[b] = frame.transformPosition(knee);
        m[c] = frame.transformPosition(foot);
    }

    /** Model pixels to the world, for a player at pos facing bodyYaw (the renderer's own transform). */
    static Vec3d toWorld(Vector3f m, Vec3d pos, float bodyYaw) {
        Vector3f v = new Vector3f(m).div(16);
        v.y -= 1.501f;
        v.mul(0.9375f * Animator.size);
        v.x = -v.x;
        v.y = -v.y;
        new Quaternionf().rotationY((float) Math.toRadians(180 - bodyYaw)).transform(v);
        return new Vec3d(pos.x + v.x, pos.y + v.y, pos.z + v.z);
    }
}
