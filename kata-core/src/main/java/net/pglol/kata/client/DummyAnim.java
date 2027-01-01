package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Dummy;
import net.pglol.kata.Fighting;
import net.pglol.kata.Fighting.Move;
import net.pglol.kata.Fighting.Path;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * How a training dummy's body moves, from what the server says it's doing:
 *  - squared up when someone's close, a tight guard when it blocks
 *  - its jabs, straights and kicks
 *  - jolted by a block, snapping a parry, catching a kick, reeling when staggered
 *  - knocked down, a real ragdoll that gets back up
 * Springs smooth everything so it moves like a body.
 */
public final class DummyAnim {
    /** The last knock each dummy's trace line was written for. */
    private static final java.util.Map<Integer, Integer> NOTED_KNOCKS = new java.util.HashMap<>();

    private DummyAnim() {}

    private static final class State {
        /** How much its legs are in a planted stride this frame. */
        float stepping, running;
        /** How hard it's turning (-1 left .. 1 right), evened out. */
        private float turning, facing = Float.NaN;
        private long turnedAt;

        float bank(float yaw) {
            long t = Clock.now();
            float dt = turnedAt == 0 ? 1 : (t - turnedAt) / 1e9f;
            turnedAt = t;
            if (dt > 0.3f || Float.isNaN(facing)) facing = yaw;
            if (dt > 0) turning += ((float) Math.tanh(MathHelper.wrapDegrees(yaw - facing) / Math.max(dt, 0.004f) / 150) - turning) * Math.min(1, dt * 8);
            facing = yaw;
            return turning;
        }

        private float going;
        private long goingAt;

        /** How fast it's really going (blocks a second), evened out: it's told where it is in steps. */
        float going(Dummy d) {
            long t = Clock.now();
            float now = (float) Math.hypot(d.getX() - d.prevX, d.getZ() - d.prevZ) * 20, dt = goingAt == 0 ? 1 : (t - goingAt) / 1e9f;
            goingAt = t;
            return going += (now - going) * Math.min(1, dt * 12);
        }

        long ranAt;
        final float[][] ang = new float[Bone.values().length][3], vel = new float[Bone.values().length][3];
        long last;
        boolean ragdoll, wasDown;
        Pose prev;
        int knocks;
        Pose shown = new Pose();
        // Flying: where its body was, how fast it was going (blocks a second), and that the wall it met was told.
        Vec3d lastPel, pelV = Vec3d.ZERO;
        long ragSince;
        long splatSent = -1;
        // Stuck to a wall: since when, and how far it's slumped down it.
        long splatSince;
        float sit;
        boolean stuckDone;
        // How far into this flight it is (s); the last of it told; since when it's been shown as told.
        float flight, shownAs;
        long toldAt;
    }

    /** What the one game that works out a fall says of the body: how far into which flight, where every point is, and how far up it's got. */
    private record Told(long at, int knock, float flight, int up, double[] pts) { }
    private static final Map<Integer, java.util.ArrayDeque<Told>> TOLD = new HashMap<>();
    /** Shown this far behind what's told (s), so there's always a next moment to move towards. */
    private static final float BEHIND = 0.055f;

    static void told(net.pglol.kata.KataNet.Corpse c) {
        short[] p = c.points();
        int n = Ragdoll.N * 3;
        if (p.length < n + 3) return;
        double[] at = new double[n];
        for (int i = 0; i < n; i++) at[i] = p[i] / 256.0 + (i % 3 == 0 ? c.ax() : i % 3 == 1 ? c.ay() : c.az());
        if (TOLD.size() > 128) TOLD.clear();
        var q = TOLD.computeIfAbsent(c.dead(), k -> new java.util.ArrayDeque<>());
        q.addLast(new Told(Clock.now(), p[n + 1], p[n + 2] / 1000f, p[n], at));
        while (q.size() > 24) q.removeFirst();
    }

    /** This game works out its fall (the one who sent it flying does; anyone, if they've gone). */
    static boolean mine(Dummy d) {
        if (Clock.replaying()) return false; // (it's all happened)
        var me = net.minecraft.client.MinecraftClient.getInstance().player;
        return me != null && (d.fallOf() == me.getId() || d.getWorld().getEntityById(d.fallOf()) == null);
    }

    /** The newest word on this flight, or null. */
    private static Told newest(Dummy d, State s) {
        var q = TOLD.get(d.getId());
        Told t = q == null ? null : q.peekLast();
        return t != null && t.knock == (short) s.knocks ? t : null;
    }

    /** How fast to run someone else's fall here: a touch slow at first, until there's word of it to go by, then level with that. */
    private static float pace(State s, Told t, long now) {
        if (t == null) return s.flight < 0.4f ? 0.75f : 1;
        // (a replay hands its words out a frame's worth at a time: further behind, or it runs out of them every other frame)
        float there = t.flight + Math.min(0.25f, (now - t.at) / 1e9f) - (Clock.replaying() ? 0.13f : BEHIND);
        return MathHelper.clamp(1 + (there - s.flight) * 8, 0.4f, 2);
    }

    /** The body as it was told to be at this moment of the flight. */
    private static void playBack(Dummy d, State s, Ragdoll r, Told last, float dt, long now) {
        r.followsOwner = now - last.at < 1_500_000_000L; // (not a word in a while: it finishes its own way)
        if (!r.followsOwner) return;
        Told a = null, b = null;
        for (Told t : TOLD.get(d.getId())) {
            if (t.knock != last.knock) continue;
            if (t.flight <= s.flight) a = t;
            else {
                b = t;
                break;
            }
        }
        if (a == null) return; // (nothing that early: its own few frames, the same start and the same push)
        double[] at = a.pts, v = new double[a.pts.length];
        if (b != null) {
            double span = Math.max(1e-3, b.flight - a.flight), k = (s.flight - a.flight) / span;
            at = new double[v.length];
            for (int i = 0; i < v.length; i++) {
                at[i] = a.pts[i] + (b.pts[i] - a.pts[i]) * k;
                v[i] = (b.pts[i] - a.pts[i]) / span;
            }
        }
        // In someone's hand (or swung by it in a slam): the same body, hung from where the hand is on this screen.
        Vec3d pin = r.pinHead != null ? r.pinHead : r.pinHips;
        if (pin != null) {
            int i = (r.pinHead != null ? Ragdoll.HEAD : Ragdoll.PELVIS) * 3;
            double dx = pin.x - at[i], dy = pin.y - at[i + 1], dz = pin.z - at[i + 2];
            at = at.clone();
            for (int n = 0; n < at.length; n += 3) {
                at[n] += dx;
                at[n + 1] += dy;
                at[n + 2] += dz;
            }
        }
        s.shownAs += dt;
        r.playAs(at, v, s.shownAs > 0.15f ? 1 : Math.min(1, dt * 25));
        if (a.up >= 0) r.upAs(a.up); // up it gets, the way it does there
    }

    /** Every tick: a body whose fall is worked out here goes on falling while this player looks away, and everyone's told how it lies. */
    static void tick(net.minecraft.client.MinecraftClient mc) {
        if (mc.world == null || mc.player == null) {
            TOLD.clear();
            return;
        }
        if (mc.isPaused()) return;
        long now = Clock.now();
        for (net.minecraft.entity.Entity e : mc.world.getEntities()) {
            if (!(e instanceof Dummy d) || !d.isAlive() || d.down() <= 0 || !mine(d)) continue;
            State s = STATES.get(d.getId());
            if (s == null || now - s.last > 60_000_000L) {
                pose(d, 1);
                s = STATES.get(d.getId());
            }
            Ragdoll r = Ragdoll.of(d);
            if (s != null && s.ragdoll && r != null && !r.finished()) tell(d, s, r);
        }
    }

    /** Where the body is (the spot it would stand on) and how every point of it lies: for the server, and through it for everyone near. */
    private static void tell(Dummy d, State s, Ragdoll r) {
        if (!net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(net.pglol.kata.KataNet.Corpse.ID)) return;
        Vec3d at = r.pelvis().add(0, -0.7, 0);
        short[] p = java.util.Arrays.copyOf(r.pack(at), Ragdoll.N * 3 + 3);
        p[Ragdoll.N * 3 + 1] = (short) s.knocks;
        p[Ragdoll.N * 3 + 2] = (short) Math.min(32000, Math.round(s.flight * 1000));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new net.pglol.kata.KataNet.Corpse(d.getId(), at.x, at.y, at.z, p));
    }

    private static final Map<Integer, State> STATES = new HashMap<>();

    static void forget() {
        STATES.clear();
        TOLD.clear();
    }

    /** Where their feet would be if they were stood where their body is (limp, or on its way up); null: they're on them. */
    static Vec3d lyingAt(Dummy d, float td) {
        State s = STATES.get(d.getId());
        Ragdoll r = s != null && s.ragdoll ? Ragdoll.of(d) : null;
        if (r == null || r.finished()) return null;
        // (the tag's as high over a body on the ground as over one that's stood, less how much lower it is)
        Vec3d at = r.pelvis().add(0, -1.05, 0);
        return r.resting() ? at.lerp(d.getLerpedPos(td), r.getUp) : at;
    }

    /** How near they are to being back up (0..1), or -1: they're not down. */
    static float upShare(Dummy d) {
        State s = STATES.get(d.getId());
        Ragdoll r = s != null && s.ragdoll ? Ragdoll.of(d) : null;
        return r == null || r.finished() ? -1 : r.upShare();
    }

    /** Any angle (or offset) that came out not a number goes back to what it was before; the rest stays. */
    static void heal(Pose p, Pose before) {
        for (Bone b : Bone.values())
            for (int a = 0; a < 3; a++) if (!Float.isFinite(p.get(b, a))) p.set(b, a, Float.isFinite(before.get(b, a)) ? before.get(b, a) : 0);
        for (int a = 0; a < 3; a++) if (!Float.isFinite(p.offset[a])) p.offset[a] = Float.isFinite(before.offset[a]) ? before.offset[a] : 0;
    }

    static boolean broken(Pose p) {
        for (Bone b : Bone.values()) for (int a = 0; a < 3; a++) if (!Float.isFinite(p.get(b, a))) return true;
        for (float o : p.offset) if (!Float.isFinite(o)) return true;
        return false;
    }

    /** The pose it's showing (for its hitboxes), without moving its animation on. */
    /**
     * Turn bone b of `out` part way (f) from how it was last frame, as one rotation (never angle by angle:
     * the same turn can be written two ways, and easing each angle separately between the two swings the
     * limb through poses it never had). Written back as plain angles.
     */
    private static void blendTurn(Pose out, Pose prev, Bone b, float f) {
        org.joml.Quaternionf qa = new org.joml.Quaternionf().rotationZYX(prev.rad(b, Pose.ROLL), prev.rad(b, Pose.YAW), prev.rad(b, Pose.PITCH));
        org.joml.Quaternionf qb = new org.joml.Quaternionf().rotationZYX(out.rad(b, Pose.ROLL), out.rad(b, Pose.YAW), out.rad(b, Pose.PITCH));
        if (qa.dot(qb) < 0) qb.mul(-1);
        Vector3f e = net.pglol.kata.rig.Turns.angles(new org.joml.Matrix3f().set(qa.slerp(qb, f)));
        float pd = (float) Math.toDegrees(e.x), yd = (float) Math.toDegrees(e.y), rd = (float) Math.toDegrees(e.z);
        // Always the plain form (yaw within a quarter turn). The same turn written the other way round
        // (pitch and roll half a turn over, yaw mirrored) looks the same this frame, but it stuck: every
        // reaction and strike added on top of it next frame bent the wrong way (the head pinned looking
        // down, the body twisted off where it stood) until a knockdown reset the body.
        // Nor wound round by whole turns frame on frame (that drifted too): plain angles, every frame.
        out.set(b, pd, yd, rd);
    }

    static Pose current(Dummy d, float td) {
        State s = STATES.get(d.getId());
        return s != null ? s.shown : new Pose();
    }

    public static Pose pose(Dummy d, float td) {
        float before = Animator.sized(d);
        try {
            Pose out = posed(d, td);
            Contact.record(d, out, td); // (limp ones too: see Animator)
            return out;
        } finally {
            Animator.size = before;
        }
    }

    private static Pose posed(Dummy d, float td) {
        if (!Telemetry.on) return poseInner(d, td);
        int was = Telemetry.begin(d.getId());
        Pose out;
        try {
            out = poseInner(d, td);
        } finally {
            Telemetry.end(was);
        }
        Telemetry.pose(d, out, td); // (live tracking: /ktrace)
        return out;
    }

    private static Pose poseInner(Dummy d, float td) {
        if (Corpses.is(d.getId())) return Corpses.pose(d, td); // a body left by a death: only its ragdoll
        State s = STATES.computeIfAbsent(d.getId(), k -> new State());
        if (STATES.size() > 128) STATES.clear();
        long now = Clock.now();
        float dt = s.last == 0 ? 0 : MathHelper.clamp((now - s.last) / 1e9f, 0, 0.1f);
        // Out of this player's sight for a while: what's shown now is how it is now, never the fall from where it was left.
        boolean unseen = now - s.last > 250_000_000L, away = unseen && !mine(d);
        s.last = now;
        if (unseen && s.ragdoll && d.down() <= 0) {
            Ragdoll.stop(d);
            s.ragdoll = false;
            s.shown = s.prev = null;
            for (float[] v : s.vel) java.util.Arrays.fill(v, 0);
        }
        if (s.shown != null && !s.ragdoll && s.prev != null && (Fight.frozen(d) || Fight.heldStruck(d.getId()))) { // the hit-stop
            Physique.held(d.getId());
            return Fight.shaken(d.getId(), s.shown);
        }
        float by = MathHelper.lerpAngleDegrees(td, d.prevBodyYaw, d.bodyYaw);

        if (d.copying() && !s.ragdoll && d.down() <= 0 && d.splatted() <= 0) { // going a friend's way after them: as they went
            Pose out = StandIn.pose(d, td);
            s.prev = out.copy();
            return s.shown = out;
        }

        // Stuck against a wall it was knocked into: the limp body stays stuck there as it hit, sliding
        // slowly down it, until it comes off (then down, and up again as from any knockdown).
        if (d.splatted() > 0) {
            if (s.splatSince == 0) {
                s.splatSince = now;
                s.sit = 0;
                s.stuckDone = false;
            }
            // Stuck the moment the body is against what it was driven into (a wall, the ground).
            Ragdoll r0 = Ragdoll.of(d);
            if (!s.stuckDone && s.ragdoll && r0 != null) {
                Vec3d pel = r0.pelvis();
                boolean against = r0.stuck > 0 || !d.getWorld().isSpaceEmpty(new net.minecraft.util.math.Box(pel.x - 0.45, pel.y - 0.45, pel.z - 0.45, pel.x + 0.45, pel.y + 0.3, pel.z + 0.45));
                if (against) {
                    var wall = d.splatWall();
                    if (r0.stuck > 0) r0.stuck = Math.max(r0.stuck, d.splatted() / 20f); // (already in the dent it made: no deeper)
                    else r0.stick(d.splatted() / 20f, new Vec3d(wall.getOffsetX() * 0.1, 0, wall.getOffsetZ() * 0.1));
                    s.stuckDone = true;
                }
            }
        } else s.splatSince = 0;
        // Knocked down: limp, then up again.
        boolean fresh = d.down() > 0 && (!s.wasDown || d.knocks() != s.knocks);
        s.wasDown = d.down() > 0;
        // (Thrown while its body had been put away: a new flight needs a body to fly.)
        if (s.ragdoll && Ragdoll.of(d) == null && d.down() > 0 && d.knocks() != s.knocks) s.ragdoll = false;
        // The trace: each knock it takes, and whether the body goes limp for it (a new fall, or the one it's in sent on).
        if (NOTED_KNOCKS.getOrDefault(d.getId(), -1) != d.knocks()) {
            NOTED_KNOCKS.put(d.getId(), d.knocks());
            if (NOTED_KNOCKS.size() > 256) NOTED_KNOCKS.clear();
            Vec3d kv = d.knockVelocity();
            Telemetry.note(d.getId(), "RAGDOLL", String.format(java.util.Locale.ROOT, "knocked (down %d, sent %.2f at %.0f deg): %s", d.down(),
                kv.horizontalLength(), Math.toDegrees(Math.atan2(-kv.x, kv.z)),
                d.down() <= 0 ? "not down, no fall shown" : fresh && !s.ragdoll ? "falls limp" : Ragdoll.of(d) != null ? "already limp, sent on" : "down but no body to show it"));
        }
        if (fresh && !s.ragdoll) {
            s.ragdoll = true;
            Ragdoll.nextCombat = true;
            Ragdoll.start(d, s.shown, by, d.knockVelocity().multiply(20)); // the knock's own speed (the velocity can arrive a tick late)
            if (Ragdoll.of(d) != null) Ragdoll.of(d).npc = true;
            s.knocks = d.knocks();
            s.ragSince = now;
            s.lastPel = null;
            s.flight = s.shownAs = 0;
            // (word of this very fall is kept: seen only now, part way through it, it's shown from there and not from standing)
            var told = TOLD.get(d.getId());
            if (told != null) told.removeIf(t -> t.knock != (short) s.knocks);
        }
        if (s.ragdoll) {
            Ragdoll r = Ragdoll.of(d);
            if (r != null && d.knocks() != s.knocks) {
                r.impulse(d.knockVelocity()); // hit again while down (or thrown out of a hold)
                s.ragSince = now; // a new flight: it can be stuck to a wall by this one
                s.lastPel = null;
                s.flight = s.shownAs = 0;
                }
            s.knocks = d.knocks();
            // On its feet, and its body still lying there: up now, quick; and too far off it to be the same one, it's simply where it is.
            // (A body and whoever it is are never left apart.)
            if (r != null && !r.finished() && d.down() <= 0 && !r.inHand()) {
                Vec3d off = r.pelvis().subtract(d.getLerpedPos(td));
                if (off.horizontalLength() > 2.2 || Math.abs(off.y) > 2.5) {
                    Ragdoll.stop(d);
                    r = null;
                    s.prev = null;
                } else if (!r.resting()) r.comeRound = r.quickUp = true;
            }
            if (r != null && !r.finished()) {
                boolean mine = mine(d), held = Grip.isDragged(d.getId());
                Told word = mine ? null : newest(d, s);
                if (word != null && (away || word.flight - s.flight > 0.35f && s.flight < 0.05f)) {
                    s.flight = Math.max(0, word.flight + Math.min(0.25f, (now - word.at) / 1e9f) - BEHIND);
                    s.shownAs = 1;
                }
                float step = mine ? dt : dt * pace(s, word, now);
                s.flight += step;
                r.toward = by;
                r.stays = d.cold();
                r.step(d.getWorld(), step);
                if (mine) r.followsOwner = false;
                else if (word != null) playBack(d, s, r, word, dt, now);
                // (a recording from before it held your own word on a fall: the server had them where their body was all the
                // way, so along that it goes, the limbs its own)
                else if (Clock.replaying() && !held) r.along(d.getLerpedPos(td).add(0, 0.7, 0), step);
                // Flung into a wall (in the first couple of seconds of the flight): stopped dead against it,
                // a wall right there the way it was going. The server's told; it sticks it there.
                Vec3d pel = r.pelvis();
                if (mine && s.lastPel != null && dt > 0) {
                    Vec3d v = pel.subtract(s.lastPel).multiply(1 / dt);
                    double is = Math.hypot(v.x, v.z), was = Math.hypot(s.pelV.x, s.pelV.z);
                    // Thrown (or knocked) this way: a wall right there at the body that way, and the body
                    // no longer flying on at the speed it was sent (however close it was thrown from).
                    Vec3d kv = d.knockVelocity();
                    double kh = Math.hypot(kv.x, kv.z);
                    if (s.splatSent != s.ragSince && r.stuck <= 0 && !Grip.isDragged(d.getId()) && !Grip.slammed(d.getId()) && kh > 0.1 && now - s.ragSince < 2_000_000_000L
                        && is < Math.max(0.8, kh * 20 * 0.4)) {
                        Vec3d way = new Vec3d(kv.x, 0, kv.z).normalize();
                        boolean wall = false;
                        for (double reach = 0.2; reach <= 0.55 && !wall; reach += 0.175) {
                            Vec3d probe = pel.add(way.multiply(reach));
                            // (a wall, not a kerb or a step it's rolled up against: there at the hips and well above them)
                            wall = !d.getWorld().isSpaceEmpty(new net.minecraft.util.math.Box(probe.x - 0.08, pel.y - 0.1, probe.z - 0.08, probe.x + 0.08, pel.y + 0.2, probe.z + 0.08))
                                && !d.getWorld().isSpaceEmpty(new net.minecraft.util.math.Box(probe.x - 0.08, pel.y + 0.7, probe.z - 0.08, probe.x + 0.08, pel.y + 0.9, probe.z + 0.08));
                        }
                        if (wall) {
                            s.splatSent = s.ragSince;
                            r.stick(1.5f, way.multiply(0.1)); // stuck there now, as it hit, dented into it (the server's word follows)
                            int dir = net.minecraft.util.math.Direction.getFacing(way.x, 0, way.z).getHorizontal();
                            int speed = MathHelper.clamp((int) Math.round(Math.max(was, kh * 20)), 0, 255);
                            if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(net.pglol.kata.KataNet.Fight.ID))
                            {
                                tell(d, s, r); // (where it really is first: at this speed the last word on it is a good way back)
                                net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new net.pglol.kata.KataNet.Fight(net.pglol.kata.KataNet.DUMMY_SPLAT, d.getId(), dir | speed << 2));
                            }
                        }
                    }
                    s.pelV = v;
                }
                s.lastPel = pel;
                Pose limp = r.pose(d, d.getLerpedPos(td), by, td);
                r.onto = r.resting() ? target(d, td) : null; // (straight up into its guard)
                s.shown = r.resting() ? r.rise(d, d.getLerpedPos(td), by, td, MathHelper.lerp(td, d.prevPitch, d.getPitch()), MathHelper.lerpAngleDegrees(td, d.prevHeadYaw, d.headYaw)) : limp;
                HeadTurn.ease(d, td, by, s.shown, !r.resting());
                if (Telemetry.on) {
                    Vec3d gap = r.pelvis().subtract(d.getLerpedPos(td));
                    Telemetry.note(d.getId(), "BODY", String.format(java.util.Locale.ROOT, "%.2f s, down %d, up %.2f, %.2f across and %.2f over where they are%s", s.flight, d.down(), r.getUp, gap.horizontalLength(), gap.y, r.inWater() ? ", in water" : ""));
                }
                s.prev = s.shown.copy(); // getting up carries on from where the body lies
                return s.shown;
            }
            Ragdoll.stop(d);
            s.ragdoll = false;
            for (float[] v : s.vel) java.util.Arrays.fill(v, 0);
        }

        s.stepping = s.running = 0;
        Pose want = target(d, td);
        // Springs (stiffer for arms in a strike).
        boolean striking = d.move() >= 0;
        int steps = Math.max(1, (int) Math.ceil(dt / (1 / 240f)));
        float h = dt / Math.max(1, steps);
        for (int i = 0; i < steps && dt > 0; i++) {
            for (Bone b : Bone.values()) {
                int bi = b.ordinal();
                float k = striking ? 420 : 200, c = 2 * 0.9f * (float) Math.sqrt(k);
                for (int a = 0; a < 3; a++) {
                    float acc = k * (want.get(b, a) - s.ang[bi][a]) - c * s.vel[bi][a];
                    s.vel[bi][a] += acc * h;
                    s.ang[bi][a] += s.vel[bi][a] * h;
                }
            }
        }
        Pose out = new Pose();
        for (Bone b : Bone.values()) for (int a = 0; a < 3; a++) out.set(b, a, dt > 0 ? s.ang[b.ordinal()][a] : want.get(b, a));
        System.arraycopy(want.offset, 0, out.offset, 0, 3);
        out.gait = want.gait;
        if (!Daily.off(d)) Worn.carry(d, td, out); // a weapon, if it has one
        Pose before = out.copy();
        StrikeGlow.clear(d.getId());
        strike(d, td, by, out);
        Worn.over(d, td, out);
        heal(out, before); // a solve that went wrong in one place: only that place falls back (the strike still shows)
        // Never a jump between frames: each angle (and the body's offset) moves the short way round, fast
        // but continuously, from what was shown last frame.
        if (dt > 0 && s.prev != null) {
            float f = Math.min(1, dt * 28);
            net.pglol.kata.Fighting.Move thrown = striking && d.move() < net.pglol.kata.Fighting.MOVES.length ? net.pglol.kata.Fighting.MOVES[d.move()] : null;
            if (thrown != null && (thrown.turns() || net.pglol.kata.Fighting.flip(thrown) != 0)) f = Math.max(f, Math.min(1, (d.moveAge() + td) / 3)); // (smoothed, a spin trails a quarter of a turn behind the blow)
            if (Fight.justStruck(d.getId())) f = Math.max(f, 0.8f);
            if (Fight.blowNow(d)) f = 1;
            for (Bone b : Bone.values()) blendTurn(out, s.prev, b, f);
            for (int a = 0; a < 3; a++) out.offset[a] = s.prev.offset[a] + (out.offset[a] - s.prev.offset[a]) * f;
        }
        if (s.stepping > 0.01f && !striking) {
            // (The legs exactly where the stride has them: smoothed, the planted foot would lag, and slide.)
            for (Bone b : new Bone[] {Bone.RIGHT_LEG, Bone.LEFT_LEG, Bone.RIGHT_SHIN, Bone.LEFT_SHIN})
                out.set(b, Pose.PITCH, MathHelper.lerp(s.stepping, out.get(b, Pose.PITCH), want.get(b, Pose.PITCH)));
            out.offset[1] = MathHelper.lerp(s.stepping, out.offset[1], want.offset[1]);
            // (and a run's arms and shoulders go with its legs, or they'd trail them)
            if (s.running > 0.01f) {
                for (Bone b : new Bone[] {Bone.ROOT, Bone.CHEST, Bone.RIGHT_ARM, Bone.LEFT_ARM, Bone.RIGHT_FOREARM, Bone.LEFT_FOREARM})
                    for (int a = 0; a < 3; a++) out.set(b, a, MathHelper.lerp(s.running, out.get(b, a), want.get(b, a)));
                out.offset[2] = want.offset[2];
            }
            if (s.stepping > 0.8f) Fluid.striding(d.getId());
        }
        s.prev = out.copy();
        if (!Daily.off(d) && d.down() <= 0 && d.splatted() <= 0) ArmsForm.apply(d, td, out, d.inFight() || Duels.on(d.getId()), d.guarding(), s.stepping > 0.2f);
        Clips.pose(d, out); // authored animations an addon plays on it
        net.pglol.kata.api.client.KataClientApi.runLayers(d, td, out);
        Fight.react(d, out); // a hit landing on it
        boolean armed = ArmsForm.dir(d) != null; // (their guard's the weapon's, not the arms')
        if (!armed) Contact.track(d, td, out); // guard up: the arm out to what's coming in
        if (!armed) Contact.apply(d, td, out); // a block: met where the strike really is
        Contact.deflect(d, out); // its own strike met: pushed off its line
        Contact.slip(d, td, out); // a slip: off the line of what's coming
        Grip.pose(d, out); // caught in a hold
        Bow.pose(d, out);
        Finish.pose(d, td, out);
        Pummels.pose(d, td, out);
        Duels.pose(d, td, out);
        Clashes.pose(d, td, out);
        ArmsForm.past(d, td, out);
        if (!Finish.on(d.getId()) && !Pummels.giving(d.getId())) Physique.apply(d, td, out); // its weight: sway, blows, contact
        if (d.down() <= 0 && d.splatted() <= 0 && (d.doing() == 0 || d.doing() >= Dummy.WORK && d.doing() != Dummy.DAZED)) Stoop.pose(d, out);
        Animator.ground(d, td, dt, out, d.down() <= 0 && d.splatted() <= 0 && !Daily.off(d) && !Fight.kicking(d) && !Finish.on(d.getId()) && !Pummels.giving(d.getId())); // its feet on the real ground under them
        Fluid.settle(d.getId(), out); // last: nothing jumps from one frame to the next
        HeadTurn.ease(d, td, by, out, false);
        Animator.sound(d.getId(), out);
        Contact.record(d, out, td);
        Afterimages.record(d, out, td);
        s.shown = out;
        return out;
    }

    /**
     * Its stride, a player's: the legs swing with how fast it's really going, the knees fold through the
     * swing (more running); running (sprinting) it's a player's run altogether: arms
     * driving, shoulders going, tipped into it. Squared up and stepping (fighting), only the legs: the hands stay up.
     */
    private static void gait(Dummy d, float td, Pose o, boolean squared) {
        float speed = MathHelper.clamp(d.limbAnimator.getSpeed(td), 0, 1.2f);
        if (!squared) o.gait = true; // (Minecraft's own swing off: it's a different step, and the two together are neither)
        if (!squared && !d.isOnGround() && running(d, STATES.get(d.getId()))) { // off an edge, or over something: a leap, not a stand
            float vy = (float) (d.getY() - d.prevY);
            float[] knees = {o.get(Bone.RIGHT_SHIN, Pose.PITCH), o.get(Bone.LEFT_SHIN, Pose.PITCH)};
            MoveForm.air(o, 1, (d.getId() + d.age / 16 & 1) == 0, vy, 0.2f, MathHelper.clamp((speed - 0.5f) * 2, 0, 1), knees);
            o.set(Bone.RIGHT_SHIN, Pose.PITCH, knees[0]).set(Bone.LEFT_SHIN, Pose.PITCH, knees[1]);
            return;
        }
        if (speed < 0.05f || !d.isOnGround()) return;
        float w = Math.min(1, speed * 1.4f);
        // (Running only while it really goes at a run: a walk is a walk, whatever was last set.)
        float run = running(d, STATES.get(d.getId())) && speed > 0.55f ? MathHelper.clamp((speed - 0.55f) / 0.25f, 0, 1) : 0;
        State st = STATES.get(d.getId());
        float going = st == null ? speed * 5 : st.going(d);
        float rate = squared && run == 0 ? 1 : MathHelper.lerp(run, Cadence.WALK, Cadence.run(going)), phase = Cadence.phase(d, td, rate);
        float c = MathHelper.cos(phase), sn = MathHelper.sin(phase);
        // Which way it's really going against the way it faces: squared up and going sideways (circling,
        // stepping off the line), the feet side-step (the leading one out, the other closing to it), never a
        // forward stride sliding sideways across the floor.
        float by = MathHelper.lerpAngleDegrees(td, d.prevBodyYaw, d.bodyYaw);
        net.minecraft.util.math.Vec3d fw = net.minecraft.util.math.Vec3d.fromPolar(0, by);
        double vx = d.getX() - d.prevX, vz = d.getZ() - d.prevZ;
        double along = vx * fw.x + vz * fw.z, side = vx * -fw.z + vz * fw.x; // + to its right
        float sideK = squared && run == 0 ? (float) MathHelper.clamp(Math.abs(side) / (Math.abs(along) + Math.abs(side) + 1e-4), 0, 1) : 0;
        float stride = ((squared && run == 0 ? 22 : 32) + 26 * run) * (1 - 0.9f * sideK);
        o.set(Bone.RIGHT_LEG, Pose.PITCH, o.get(Bone.RIGHT_LEG, Pose.PITCH) * (1 - w) + c * stride * w);
        o.set(Bone.LEFT_LEG, Pose.PITCH, o.get(Bone.LEFT_LEG, Pose.PITCH) * (1 - w) - c * stride * w);
        if (sideK > 0.05f) {
            float sgn = side > 0 ? 1 : -1, out = Math.max(0, sn), in = Math.max(0, -sn), k = sideK * w;
            // (+roll takes the right leg out to its right; the left mirrors.)
            float rRoll = sgn > 0 ? 15 * out : -6 * in, lRoll = sgn > 0 ? 6 * in : -15 * out;
            o.set(Bone.RIGHT_LEG, Pose.ROLL, o.get(Bone.RIGHT_LEG, Pose.ROLL) + rRoll * k);
            o.set(Bone.LEFT_LEG, Pose.ROLL, o.get(Bone.LEFT_LEG, Pose.ROLL) + lRoll * k);
            float rLift = sgn > 0 ? out : in, lLift = sgn > 0 ? in : out;
            o.set(Bone.RIGHT_SHIN, Pose.PITCH, o.get(Bone.RIGHT_SHIN, Pose.PITCH) + 22 * rLift * k);
            o.set(Bone.LEFT_SHIN, Pose.PITCH, o.get(Bone.LEFT_SHIN, Pose.PITCH) + 22 * lLift * k);
            o.set(Bone.RIGHT_LEG, Pose.PITCH, o.get(Bone.RIGHT_LEG, Pose.PITCH) - 10 * rLift * k);
            o.set(Bone.LEFT_LEG, Pose.PITCH, o.get(Bone.LEFT_LEG, Pose.PITCH) - 10 * lLift * k);
        }
        float fold = 30 + 62 * run;
        o.set(Bone.RIGHT_SHIN, Pose.PITCH, MathHelper.lerp(w, o.get(Bone.RIGHT_SHIN, Pose.PITCH), Math.max(0, sn) * fold + (1 - Math.abs(sn)) * 9));
        o.set(Bone.LEFT_SHIN, Pose.PITCH, MathHelper.lerp(w, o.get(Bone.LEFT_SHIN, Pose.PITCH), Math.max(0, -sn) * fold + (1 - Math.abs(sn)) * 9));
        o.offset[1] += w * (0.5f + 1.2f * run * Math.abs(c));
        if (!squared) {
            // A planted foot stays where it's put, as a player's does.
            float strides = strides(rate, speed);
            float[] knees = {o.get(Bone.RIGHT_SHIN, Pose.PITCH), o.get(Bone.LEFT_SHIN, Pose.PITCH)};
            MoveForm.walk(o, phase, w * (1 - run), knees, going, strides);
            o.set(Bone.RIGHT_SHIN, Pose.PITCH, knees[0]);
            o.set(Bone.LEFT_SHIN, Pose.PITCH, knees[1]);
            if (st != null) st.stepping = w;
        }
        if (run > 0) {
            // The run, a player's own: tipped into it from the feet, the shoulders thrown round against the hips, the arms
            // driving. Leaning into its turns, and no two of them quite alike.
            float k = w * run, own = (float) Pixels.hash(d.getId() * 31L), loose = 0.85f + 0.3f * (float) Pixels.hash(d.getId() * 7L), pace = MathHelper.clamp((going - 3) / 4, 0, 1);
            float bank = st == null ? 0 : st.bank(by) * k;
            o.set(Bone.ROOT, o.get(Bone.ROOT, Pose.PITCH) * (1 - k) + (15 + 6 * own + 5 * pace) * k, o.get(Bone.ROOT, Pose.YAW), o.get(Bone.ROOT, Pose.ROLL) - 9 * bank);
            float[] knees = {o.get(Bone.RIGHT_SHIN, Pose.PITCH), o.get(Bone.LEFT_SHIN, Pose.PITCH)};
            MoveForm.run(o, phase, k, knees, Look.SCRAPPY, going, strides(rate, speed));
            o.set(Bone.RIGHT_SHIN, Pose.PITCH, knees[0]);
            o.set(Bone.LEFT_SHIN, Pose.PITCH, knees[1]);
            o.set(Bone.CHEST, Pose.YAW, MathHelper.lerp(k, o.get(Bone.CHEST, Pose.YAW), o.get(Bone.CHEST, Pose.YAW) * loose) - 8 * bank);
            o.set(Bone.CHEST, Pose.ROLL, o.get(Bone.CHEST, Pose.ROLL) - 10 * bank);
            o.set(Bone.HEAD, Pose.ROLL, o.get(Bone.HEAD, Pose.ROLL) + 11 * bank);
            o.set(Bone.HEAD, Pose.PITCH, o.get(Bone.HEAD, Pose.PITCH) - 12 * k); // (eyes up, on where it's going)
            if (st != null) st.running = k;
        } else if (!squared) {
            float amp = 30 * w;
            o.set(Bone.RIGHT_ARM, Pose.PITCH, -c * amp);
            o.set(Bone.LEFT_ARM, Pose.PITCH, c * amp);
        }
    }

    /** Strides a second. */
    private static float strides(float rate, float speed) {
        return rate * speed * 20 * 0.6662f / (MathHelper.PI * 2);
    }

    /** Really running (and for a moment after, so a hop or a change of mind on the way doesn't flick the hands up and down). */
    private static boolean running(Dummy d, State s) {
        boolean now = d.isSprinting() && Math.hypot(d.getX() - d.prevX, d.getZ() - d.prevZ) > 0.2;
        if (s == null) return now;
        long t = Clock.now();
        if (now) s.ranAt = t;
        return s.ranAt != 0 && t - s.ranAt < 220_000_000L;
    }

    private static Pose target(Dummy d, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        State st = STATES.get(d.getId());
        if (d.splatted() > 0 && st != null && st.splatSince != 0 && !st.ragdoll) {
            st.sit += ((d.isOnGround() ? 1 : 0) - st.sit) * 0.05f;
            return Animator.splatShape((Clock.now() - st.splatSince) / 1e9f, st.sit * st.sit * (3 - 2 * st.sit));
        }
        // Hands up whenever it's in a fight (anyone it's after, seen from any distance), or it's seen someone square up to
        // it (the server's word, the same on every screen: see Awareness); otherwise at ease, whoever else is near.
        boolean near = d.inFight() || d.wary();
        Pose o;
        if (d.guarding()) {
            o = Presets.GUARD.copy();
            o.set(Bone.RIGHT_FOREARM, Pose.PITCH, 118).set(Bone.LEFT_FOREARM, Pose.PITCH, 122);
            o.set(Bone.RIGHT_ARM, Pose.PITCH, o.get(Bone.RIGHT_ARM, Pose.PITCH) - 14);
            o.set(Bone.LEFT_ARM, Pose.PITCH, o.get(Bone.LEFT_ARM, Pose.PITCH) - 14);
            o.set(Bone.CHEST, Pose.PITCH, o.get(Bone.CHEST, Pose.PITCH) + 8);
            switch (d.blockKind()) {
                // Meeting the strike: the arm on its side goes out to it, forearm up to take it.
                case 1 -> o.set(Bone.RIGHT_ARM, -75, -10, 38).set(Bone.RIGHT_FOREARM, 70, 0, 0).set(Bone.CHEST, 6, -10, 0);
                case 2 -> o.set(Bone.LEFT_ARM, -75, 10, -38).set(Bone.LEFT_FOREARM, 70, 0, 0).set(Bone.CHEST, 6, 10, 0);
                // Checking a kick: the knee comes up and out to take it on the shin.
                case 3 -> o.set(Bone.LEFT_LEG, -62, 0, -18).set(Bone.LEFT_SHIN, 85, 0, 0).set(Bone.RIGHT_SHIN, 12, 0, 0);
                default -> { }
            }
        } else if (near && !running(d, st) || d.move() >= 0) { // (running: out of the stance, into the run)
            o = Pose.lerp(new Pose(), Presets.GUARD, 0.65f);
            o.set(Bone.RIGHT_FOREARM, Pose.PITCH, 75).set(Bone.LEFT_FOREARM, Pose.PITCH, 80);
            Fight.styleStance(Look.BRAWLER, o); // a sparring partner squares up the way it fights
        } else {
            // At ease: weight on one leg, arms loose, a slow breath.
            float t = (d.age + td) / 20f;
            o = new Pose();
            o.set(Bone.CHEST, 2 + MathHelper.sin(t * 1.3f) * 1.2f, 0, 0);
            o.set(Bone.RIGHT_ARM, 0, 0, 4).set(Bone.LEFT_ARM, 0, 0, -4);
            o.set(Bone.RIGHT_FOREARM, 8, 0, 0).set(Bone.LEFT_FOREARM, 8, 0, 0);
            o.set(Bone.LEFT_LEG, -4, 0, -3).set(Bone.LEFT_SHIN, 8, 0, 0);
            gait(d, td, o, false);
            return d.doing() == 0 || running(d, st) && !Daily.off(d) ? o : Daily.pose(d, td, o); // (nobody runs with their hands in their pockets)
        }
        if (!d.guarding() && d.move() < 0) gait(d, td, o, true);

        // Reactions.
        int ra = d.reactionAge();
        float rk = ra < 3 ? 1 : MathHelper.clamp(1 - (ra - 3 + td) / 8f, 0, 1);
        if (rk > 0) {
            switch (d.reaction()) {
                case Dummy.BLOCK_R, Dummy.BLOCK_L -> {
                    float side = d.reaction() == Dummy.BLOCK_R ? 1 : -1;
                    o.set(Bone.CHEST, o.get(Bone.CHEST, Pose.PITCH) - 14 * rk, o.get(Bone.CHEST, Pose.YAW) - 16 * rk * side, 6 * rk * side);
                    o.set(Bone.HEAD, -10 * rk, 0, 0);
                }
                case Dummy.PARRY -> o.set(Bone.LEFT_ARM, -70 * rk, 0, -55 * rk).set(Bone.CHEST, 4, 18 * rk, 0);
                case Dummy.CATCH -> o.set(Bone.RIGHT_ARM, -55 - 60 * (1 - rk), 10, 0).set(Bone.LEFT_ARM, -55 - 60 * (1 - rk), -10, 0)
                    .set(Bone.RIGHT_FOREARM, 35, 0, 0).set(Bone.LEFT_FOREARM, 35, 0, 0);
                default -> { }
            }
        }
        o = Fight.blockShape(o, d); // met with the limb that takes it, as a player's block is
        if (d.staggered() > 0) {
            o.set(Bone.CHEST, -16, 0, 0).set(Bone.HEAD, -20, 0, 0);
            o.set(Bone.RIGHT_ARM, -25, 0, 38).set(Bone.LEFT_ARM, -25, 0, -38);
            o.set(Bone.RIGHT_FOREARM, 25, 0, 0).set(Bone.LEFT_FOREARM, 25, 0, 0);
            o.offset[2] = 1.5f;
        }
        return o;
    }

    /**
     * Its strike, solved like a player's: the fist (or foot) travels from its guard to the nearest
     * player and stops on whatever part of them it meets first (a raised forearm, say).
     */
    private static void strike(Dummy d, float td, float by, Pose out) {
        int id = d.move();
        if (id < 0 || id >= Fighting.MOVES.length) return;
        Move m = Fighting.MOVES[id];
        float own = (d.moveAge() + td) / 20f, s = Fight.struckClock(d, m, own);
        if (net.pglol.kata.WeaponMoves.of(m) != null) { // (its weapon's: drawn from the weapon's own shapes, over all of this)
            float x = s / m.contact(), glow = x < 1 ? 0.35f + 0.65f * x : 1 - MathHelper.clamp((s - m.contact()) / 0.25f, 0, 1);
            StrikeGlow.set(d.getId(), m.lead() ? StrikeGlow.LEFT_ARM : StrikeGlow.RIGHT_ARM, m.heavy(), glow, 0, 1);
            ArmsForm.strike(d, m, s == own ? s + 0.055f : s, 0, 0); // (word of the blow landing gets here a tick ahead of the swing: a hair early, and they meet)
            Fight.weaponTrail(d, m, s);
            return;
        }
        int hit = m.hits() > 1 && m.interval() > 0 ? Math.min(m.hits() - 1, (int) (s / m.interval())) : 0;
        float u = s - hit * m.interval();
        float end = hit < m.hits() - 1 ? m.interval() : m.length() - hit * m.interval();
        float c = m.contact(), hold = Math.min(m.leg() ? 0.12f : 0.09f, Math.max(0.04f, (end - c) * 0.5f)), k; // (held out as long as a player's)
        if (u < c) {
            float x = u / c;
            k = x * x * (1.4f - 0.4f * x);
        } else if (u < c + hold) k = 1;
        else k = 1 - MathHelper.clamp((u - c - hold) / Math.max(0.05f, end - c - hold), 0, 1);
        k = k * k * (3 - 2 * k);
        if (m.turns() && u < c) k = Math.max(0, u / c); // (out as the turn brings it round)
        k = Contact.stopK(d.getId(), k, Contact.guardNear(d, m.leg())); // blocked: stopped where it met the block, then drawn back
        if (k > 0.86f && Contact.guardNear(d, m.leg())) k = 0.86f; // never drawn through a raised arm
        boolean right = Fighting.rightLimb(m, Fighting.TR, hit);
        if (m.leg()) Fluid.striking(d.getId(), right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, right ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN, s, c);
        else Fluid.striking(d.getId(), right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, s, c);
        if (!m.leg() && !CloseForm.axe(m)) Worn.struck(d.getId(), right, u < 0.6f * c ? -Math.min(0.4f, u / c) : k); // (cocked, then whipped through)
        float out_ = right ? -1 : 1, sign = right ? -1 : 1;
        // The striking limb glows as it comes (the same as a player's).
        // The wind-up, plain to read: the limb drawn back and the body coiled away before it goes, lit up
        // from the start.
        float cock = u < c ? MathHelper.sin(MathHelper.PI * Math.min(1, u / (c * 0.6f))) * (1 - u / c * 0.7f) : 0;
        float glowK = u < c ? 0.35f + 0.65f * (u / c) : k;
        StrikeGlow.set(d.getId(), m.leg() ? (right ? StrikeGlow.RIGHT_LEG : StrikeGlow.LEFT_LEG) : (right ? StrikeGlow.RIGHT_ARM : StrikeGlow.LEFT_ARM), m.heavy(), glowK, 0, 1);
        Vec3d pos = d.getLerpedPos(td);
        MinecraftClient mc = MinecraftClient.getInstance();
        Vec3d aimW = null;
        // At whoever it's really fighting (the same on every screen), else whoever is nearest.
        net.minecraft.entity.LivingEntity foe = d.foe();
        if (foe == null && mc.player != null && mc.player.squaredDistanceTo(d) < 5 * 5) foe = mc.player;
        if (foe != null && foe.squaredDistanceTo(d) < 5 * 5) {
            Vec3d from = d.getEyePos().add(0, (m.leg() ? -0.85 : -0.3) * Animator.size, 0);
            Vec3d want = foe.getLerpedPos(td).add(0, foe.getHeight() * (m.leg() ? 0.55 : 0.86), 0);
            // Guarding: it lands on the forearms in front of their face.
            boolean up = foe == mc.player ? Fight.guard : foe instanceof net.minecraft.entity.player.PlayerEntity pl && Fight.guardUpOf(pl);
            if (up && !m.leg()) want = foe.getCameraPosVec(td).add(Vec3d.fromPolar(0, foe.getYaw(td)).multiply(0.38)).add(0, -0.15, 0);
            Vec3d dd = want.subtract(from);
            Vec3d face = Vec3d.fromPolar(0, by);
            // Only in front of it (an aim behind it would wrench the arm round).
            if ((dd.x * face.x + dd.z * face.z) > 0.2 * dd.horizontalLength()) {
                double max = (m.leg() ? 1.3 : 1.2) * Animator.size;
                aimW = dd.length() > max ? from.add(dd.normalize().multiply(max)) : want;
            }
        }
        if (aimW == null) aimW = d.getEyePos().add(Vec3d.fromPolar(0, by).multiply(1.0)).add(0, m.leg() ? -0.75 : -0.2, 0);
        Vector3f aim = Animator.toModel(aimW, pos, by);
        if (m.turns()) {
            float from = out.get(Bone.ROOT, Pose.YAW);
            out.set(Bone.ROOT, Pose.YAW, Fight.spun(m, right, from, s)); // the turn it's thrown with, as a player's
        }
        if (Fighting.flip(m) != 0) {
            FlipForm.pose(out, m, s, right);
            if (m.from() != Fighting.From.AIR) FlipForm.lift(out, m, s, Fight.above(d, pos));
            return;
        }
        if (CloseForm.fits(m)) {
            CloseForm.pose(out, m, u, c, k, 0, right, aim);
            return;
        }
        if (HookForm.fits(m)) {
            HookForm.pose(out, m, u, c, k, 0, right, aim);
            return;
        }
        if (m.path() == Path.UPPER) {
            UpperForm.pose(out, m, u, c, k, 0, right, aim, d.isOnGround()); // the same body behind it as a player's
            return;
        }
        if (cock > 0 && !m.turns()) {
            out.set(Bone.CHEST, Pose.YAW, out.get(Bone.CHEST, Pose.YAW) - sign * 22 * cock);
            out.set(Bone.ROOT, Pose.YAW, out.get(Bone.ROOT, Pose.YAW) - sign * 10 * cock);
            if (m.leg()) {
                out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) - 10 * cock);
                Bone lg = right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, sh = right ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN;
                out.set(lg, Pose.PITCH, out.get(lg, Pose.PITCH) - 40 * cock);
                out.set(sh, Pose.PITCH, out.get(sh, Pose.PITCH) + 60 * cock);
            } else {
                Bone ar = right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, fa = right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM;
                out.set(ar, Pose.PITCH, out.get(ar, Pose.PITCH) + 28 * cock);
                out.set(fa, Pose.PITCH, out.get(fa, Pose.PITCH) + 30 * cock);
            }
        }
        if (m.leg() && KickForm.fits(m)) {
            KickForm.pose(out, m, k, u < c ? u / c : 0, right, aim); // the same body behind it as a player's
        } else if (m.leg()) {
            Bone leg = right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, shin = right ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN;
            Vector3f hip = new Vector3f(right ? -1.9f : 1.9f, 12, 0);
            boolean round = m.path() == Path.ROUNDHOUSE;
            out.set(Bone.ROOT, Pose.YAW, out.get(Bone.ROOT, Pose.YAW) + sign * (round ? 40 : 8) * k);
            out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) - 14 * k);
            Vector3f chamber = new Vector3f(hip.x + (round ? out_ * 3 : 0), 16, -3);
            Vector3f foot = k < 0.4f ? new Vector3f(hip.x, 24, 0).lerp(chamber, k / 0.4f) : new Vector3f(chamber).lerp(aim, (k - 0.4f) / 0.6f);
            Animator.kickLeg(out, leg, shin, hip, foot, Ragdoll.rootFrame(out).invert(), 1, round ? new Vector3f(out_, -0.2f, -0.4f) : new Vector3f(0, 0, -1));
        } else {
            out.set(Bone.CHEST, Pose.YAW, out.get(Bone.CHEST, Pose.YAW) + sign * (m.lead() ? 12 : 28) * k);
            out.set(Bone.ROOT, Pose.YAW, out.get(Bone.ROOT, Pose.YAW) + sign * (m.lead() ? 5 : 11) * k);
            out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + 5 * k);
            out.offset[2] -= 2 * k;
            Vector3f guard = Ragdoll.joints(out)[right ? Ragdoll.RH : Ragdoll.LH];
            Vector3f fist = new Vector3f(guard).lerp(aim, k);
            if (m.path() == Path.HOOK) fist.add(out_ * 6 * MathHelper.sin(MathHelper.PI * k), 0, 0);
            Animator.reach(out, right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM,
                new Vector3f(right ? -5 : 5, 2, 0), fist, Animator.armFrame(out).invert(), 1, new Vector3f(out_ * 0.3f, 1, 0.45f));
        }
    }

    /** The world-space spot a dummy's ragdoll pelvis is at (for following it), or null. */
    static Vec3d pelvis(Dummy d) {
        Ragdoll r = Ragdoll.of(d);
        return r == null ? null : r.pelvis();
    }
}
