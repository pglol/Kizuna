package net.pglol.kata.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.KataNet;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;

import java.util.HashMap;
import java.util.Map;

/**
 * The jump. Space tapped: up, as it's let go. Held: the body coils (running, without losing any of the run), and let go
 * it goes up as high as it was coiled. Still held where a run comes to an edge or a wall, it goes there by itself.
 * What a coil gives is height and time in the air, hardly any distance: a full one never carries past the roof it's for.
 */
public final class Charge {
    private Charge() {}

    /** Let go sooner than this is a plain jump; held this long is all of it (seconds). */
    private static final float TAP = 0.16f, FULL = 0.6f;
    /** What a full coil adds to the way up (blocks a tick; Minecraft's jump is 0.42), and what a tap has less than that (still up a whole block). */
    private static final double UP = 0.19, LESS = 0.025;

    /** When the coil began (0: none). */
    private static long since;
    /** Let go of without a jump (hit, a strike took it): nothing more until space is up. */
    private static boolean spent, bypass, down;
    /** Ticks since the feet were last down, and whether it was a jump that took them off. */
    private static int off = 99;
    private static boolean jumped, full;
    private static long firedAt;
    private static float power;
    /** Where the feet left, and how far below that a coiled jump still comes down ready for it (further is a fall). */
    private static double from;
    private static boolean sprung;
    private static final double READY = 5.5;

    /** What's seen of anyone's: coiling since, went when, with how much. */
    private static final class Seen {
        long since, went;
        float power, coil;
        long at;
    }

    private static final Map<Integer, Seen> SEEN = new HashMap<>();

    private static Seen seen(int id) {
        if (SEEN.size() > 256) SEEN.clear();
        return SEEN.computeIfAbsent(id, k -> new Seen());
    }

    private static float secs(long t) {
        return t == 0 ? 99 : (System.nanoTime() - t) / 1e9f;
    }

    private static float power(float held) {
        return MathHelper.clamp((held - TAP) / (FULL - TAP), 0, 1);
    }

    /** This jump just went (this tick or the last), and how much was in it (0: a plain one). */
    static boolean fired() {
        return secs(firedAt) < 0.09f;
    }

    static float force() {
        return secs(firedAt) < 0.3f ? power : 0;
    }

    /** Up from a coil and coming down not too far under where it began: the landing's caught (rolled out of, at a run). */
    static boolean meant(ClientPlayerEntity p) {
        return sprung && from - p.getY() < READY;
    }

    /** Space, feet down, and nothing else has a use for it: true if the jump waits for it to be let go. */
    public static boolean hold(ClientPlayerEntity p) {
        if (bypass) return false;
        if (spent) return true;
        if (since != 0) return true;
        if (!p.isOnGround() || busy(p) || p.isTouchingWater() || p.isInLava() || p.isClimbing()) return false;
        // Something in front to go up: at once, as ever.
        if (p.input.movementForward > 0.1f && faced(p, 1.7)) return false;
        since = System.nanoTime();
        full = false;
        tell(KataNet.COIL, 1);
        Seen s = seen(p.getId());
        s.since = since;
        return true;
    }

    private static boolean busy(ClientPlayerEntity p) {
        return p.getAbilities().flying || p.isSpectator() || p.hasVehicle() || p.isDead() || p.isFallFlying() || Fight.drivesMovement()
            || Fight.striking() || Grip.involved() || Rigging.active() || Meditate.local || Parkour.view(p).mode() != Parkour.Mode.NONE;
    }

    /** A wall (more than a step) this close, the way they're going or looking. */
    private static boolean faced(ClientPlayerEntity p, double reach) {
        Vec3d f = Vec3d.fromPolar(0, p.getYaw());
        for (double d = 0.4; d <= reach; d += 0.2) {
            Vec3d a = p.getPos().add(f.multiply(d));
            if (!p.getWorld().isSpaceEmpty(p, new Box(a.x - 0.1, a.y + 0.65, a.z - 0.1, a.x + 0.1, a.y + 2.6, a.z + 0.1))) return true;
        }
        return false;
    }

    /** Running, and the next step is off the edge. */
    private static boolean edge(ClientPlayerEntity p) {
        Vec3d go = new Vec3d(p.getX() - p.prevX, 0, p.getZ() - p.prevZ);
        if (go.length() < 0.2) return false;
        Vec3d a = p.getPos().add(go.multiply(1.15)); // (the feet's middle: they stand on it till then)
        return p.getWorld().isSpaceEmpty(p, new Box(a.x - 0.05, a.y - 1.05, a.z - 0.05, a.x + 0.05, a.y - 0.02, a.z + 0.05));
    }

    /** Before the game moves anyone this tick. */
    static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) {
            since = 0;
            return;
        }
        boolean space = mc.options.jumpKey.isPressed() && mc.currentScreen == null, press = space && !down;
        down = space;
        if (!space) spent = false;
        if (sprung && (off > 200 || p.isOnGround() && secs(firedAt) > 0.3f || p.isTouchingWater() || Rigging.active())) sprung = false;
        else if (sprung && p.getVelocity().y < -0.3 && off % 4 == 0 && from - p.getY() < READY) tell(KataNet.BRACE, 0);
        if (p.isOnGround()) {
            off = 0;
            jumped = false;
        } else {
            off++;
            if (p.getVelocity().y > 0.1) jumped = true;
        }
        if (since == 0) {
            // A moment late off an edge: still a jump.
            if (press && !spent && off > 0 && off <= 3 && !jumped && p.getVelocity().y <= 0 && !busy(p) && !p.isClimbing() && !p.isTouchingWater()
                && !Fight.locked()) go(p, 0);
            return;
        }
        if (busy(p) || p.hurtTime > 0 && p.hurtTime == p.maxHurtTime - 1 || p.isTouchingWater() || p.isClimbing() || mc.currentScreen != null) {
            since = 0;
            spent = space;
            seen(p.getId()).since = 0;
            tell(KataNet.COIL, 0);
            return;
        }
        float held = secs(since);
        if (!full && held >= FULL) {
            full = true;
            p.getWorld().playSound(p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_WOOL_STEP, SoundCategory.PLAYERS, 0.5f, 0.6f, false);
        }
        if (!space || off > 0 || edge(p) || p.input.movementForward > 0.1f && Move.mode == Move.Mode.RUN && faced(p, 1.2)) go(p, power(held));
    }

    private static void go(ClientPlayerEntity p, float with) {
        since = 0;
        power = with;
        firedAt = System.nanoTime();
        jumped = true;
        from = p.getY();
        sprung = with > 0.25f;
        bypass = true;
        try {
            p.jump();
        } finally {
            bypass = false;
        }
        Vec3d v = p.getVelocity();
        p.setVelocity(v.x, v.y - LESS + (UP + LESS) * with, v.z);
        if (with > 0) Fight.launched(1.2f + with);
        Seen s = seen(p.getId());
        s.since = 0;
        s.went = firedAt;
        s.power = with;
        show(p, with);
        tell(KataNet.SPRING, Math.round(with * 60));
    }

    /** The push off: a kick of air and the feet, by how much was in it. */
    private static void show(PlayerEntity p, float with) {
        if (with < 0.2f) return;
        Vec3d go = new Vec3d(p.getX() - p.prevX, 0.45, p.getZ() - p.prevZ);
        Wind.spring(p, go, with);
        p.getWorld().playSound(p.getX(), p.getY(), p.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.25f + 0.3f * with, 0.75f, false);
        p.getWorld().playSound(p.getX(), p.getY(), p.getZ(), SoundEvents.ENTITY_PLAYER_SMALL_FALL, SoundCategory.PLAYERS, 0.4f + 0.3f * with, 0.7f, false);
    }

    private static void tell(int what, int much) {
        if (ClientPlayNetworking.canSend(KataNet.Act.ID)) ClientPlayNetworking.send(new KataNet.Act(what, much));
    }

    /** Someone else's. */
    static void remote(int id, int what, int much) {
        Seen s = seen(id);
        if (what == KataNet.COIL) s.since = much > 0 ? System.nanoTime() : 0;
        else {
            s.since = 0;
            s.went = System.nanoTime();
            s.power = much / 60f;
            var w = MinecraftClient.getInstance().world;
            if (w != null && w.getEntityById(id) instanceof PlayerEntity p) show(p, s.power);
        }
    }

    /** How far down into it they are (0..1), for the view as well. */
    public static float coil(PlayerEntity p) {
        Seen s = SEEN.get(p.getId());
        if (s == null) return 0;
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - s.at) / 1e9f), want = s.since == 0 || secs(s.since) > 20 ? 0 : 0.35f * MoveForm.ease(secs(s.since) / 0.12f) * Math.min(1, secs(s.since) / 0.12f) + 0.65f * power(secs(s.since));
        s.at = now;
        s.coil += (want - s.coil) * Math.min(1, dt * (want > s.coil ? 22 : 30));
        return s.coil;
    }

    // ---- the shapes ----

    /** Over whatever the body was doing. speed: along the ground (blocks a second); right: which leg leads. */
    static void pose(PlayerEntity p, Pose o, float speed, boolean right, boolean plain) {
        float c = coil(p);
        if (c > 0.01f && plain) {
            float still = 1 - MathHelper.clamp((speed - 0.8f) / 2.5f, 0, 1), shake = c > 0.97f ? MathHelper.sin(System.nanoTime() / 1e9f * 55) * 0.8f : 0;
            // Down into it over the feet: the back flat, the arms drawn back behind, eyes up on where it's going.
            to(o, Bone.CHEST, 34 + 6 * still + shake, 0, 0, c);
            to(o, Bone.HEAD, -20 - 8 * still, 0, 0, c * 0.8f);
            to(o, Bone.RIGHT_ARM, 58 + shake, -8, 20, c);
            to(o, Bone.LEFT_ARM, 58 - shake, 8, -20, c);
            to(o, Bone.RIGHT_FOREARM, 26, 0, 0, c);
            to(o, Bone.LEFT_FOREARM, 26, 0, 0, c);
            if (still > 0) {
                float k = c * still, sink = 5.2f, a = (float) Math.toDegrees(Math.acos(1 - sink / 12));
                // (Thigh and shin alike either side of upright: the foot stays under the hip, flat on the floor.)
                to(o, Bone.RIGHT_LEG, -a, 0, 5, k);
                to(o, Bone.LEFT_LEG, -a, 0, -5, k);
                to(o, Bone.RIGHT_SHIN, 2 * a, 0, 0, k);
                to(o, Bone.LEFT_SHIN, 2 * a, 0, 0, k);
                o.offset[1] = MathHelper.lerp(k, o.offset[1], sink);
            }
        }
        Seen s = SEEN.get(p.getId());
        if (s == null || s.power < 0.15f || p.isOnGround() && secs(s.went) > 0.12f) {
            if (s != null && p.isOnGround() && secs(s.went) > 0.12f) s.power = 0;
            return;
        }
        float t = secs(s.went), vy = (float) p.getVelocity().y;
        // Until it's well on its way down (then the fall and the landing have the body).
        float w = MathHelper.clamp(0.55f + s.power, 0, 1) * MoveForm.ease(t / 0.07f) * (1 - MoveForm.ease((-vy - 0.22f) / 0.3f));
        if (w < 0.01f) return;
        // Off: one long line from the back toes to the fist thrown up, the other knee driven through.
        Pose off = new Pose();
        off.set(Bone.ROOT, 10, 0, 0).set(Bone.CHEST, -8, -16, 0).set(Bone.HEAD, -16, 10, 0);
        off.set(Bone.RIGHT_LEG, -96, 0, 3).set(Bone.RIGHT_SHIN, 98, 0, 0);
        off.set(Bone.LEFT_LEG, 16, 0, -2).set(Bone.LEFT_SHIN, 4, 0, 0);
        off.set(Bone.LEFT_ARM, -172, 0, -10).set(Bone.LEFT_FOREARM, 10, 0, 0);
        off.set(Bone.RIGHT_ARM, 44, 0, 24).set(Bone.RIGHT_FOREARM, 34, 0, 0);
        // The top: hung there, opened right out, a knee up, the other leg folded behind.
        Pose top = new Pose();
        top.set(Bone.ROOT, 14, 0, 0).set(Bone.CHEST, 12, 10, 0).set(Bone.HEAD, -14, -6, 0);
        top.set(Bone.RIGHT_LEG, -82, 0, 8).set(Bone.RIGHT_SHIN, 84, 0, 0);
        top.set(Bone.LEFT_LEG, 26, 0, -8).set(Bone.LEFT_SHIN, 72, 0, 0);
        top.set(Bone.RIGHT_ARM, 30, 0, 78).set(Bone.RIGHT_FOREARM, 22, 0, 0);
        top.set(Bone.LEFT_ARM, -30, 0, -84).set(Bone.LEFT_FOREARM, 26, 0, 0);
        Pose at = Pose.lerp(off, top, MoveForm.ease((0.42f - vy) / 0.4f));
        if (!right) at = Animator.mirror(at);
        for (Bone b : Bone.values()) for (int a = 0; a < 3; a++) o.set(b, a, MathHelper.lerp(w, o.get(b, a), at.get(b, a)));
    }

    private static void to(Pose o, Bone b, float pitch, float yaw, float roll, float w) {
        o.set(b, Pose.PITCH, MathHelper.lerp(w, o.get(b, Pose.PITCH), pitch));
        o.set(b, Pose.YAW, MathHelper.lerp(w, o.get(b, Pose.YAW), yaw));
        o.set(b, Pose.ROLL, MathHelper.lerp(w, o.get(b, Pose.ROLL), roll));
    }
}
