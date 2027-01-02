package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.Util;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * The third-person camera (it replaces Minecraft's): over one shoulder, so you and whoever you're
 * fighting are both in view. Up in third person (behind) and whenever you're locked on; the swap key
 * moves it to the other shoulder. It rides a critically damped spring (it never snaps), trails your
 * speed a little, pulls in off walls instead of clipping, and looks at exactly what you're aiming at
 * so the middle of the screen is where your strike goes. (The same camera as the AoT mod's.)
 */
public final class KataCam {
    private KataCam() {}

    public record Cam(double x, double y, double z, float yaw, float pitch) { }

    /** The player's settings (the Camera screen), kept in config/kizuna/kata_camera.json. */
    public static final class Settings {
        public boolean thirdPerson = true, onLockOn = true;
        public float distance = 3.2f, side = 0.75f, height = 0.2f;
        /** 0 snappy .. 1 floaty. */
        public float smoothing = 0.45f;
        /** How far it trails your speed (0 none .. 1 a lot). */
        public float lag = 0.45f;
        /** Which set the fights' sounds come from (see Sounds.SETS). */
        public String sounds = "deep";
    }

    public static Settings cfg = new Settings();
    private static boolean loaded;

    private static java.nio.file.Path file() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("kizuna").resolve("kata_camera.json");
    }

    static void load() {
        if (loaded) return;
        loaded = true;
        try {
            if (java.nio.file.Files.exists(file())) {
                Settings s = new com.google.gson.Gson().fromJson(java.nio.file.Files.readString(file()), Settings.class);
                if (s != null) cfg = s;
            }
        } catch (Exception ignored) { }
    }

    public static void save() {
        try {
            java.nio.file.Files.createDirectories(file().getParent());
            java.nio.file.Files.writeString(file(), new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(cfg));
        } catch (Exception ignored) { }
    }

    private static float sideNow = 1, sideWant = 1, weight;

    /** Which side of the fighter the camera sits (1: over the right shoulder, so they're on the left of the screen). */
    static float shoulderSign() {
        float s = cfg.side * sideNow;
        return s < 0 ? -1 : 1;
    }
    private static Vec3d offset, offsetVel = Vec3d.ZERO, velNow;
    private static double aimDist;
    private static long lastFrame;

    private static boolean want(MinecraftClient mc) {
        if (mc.player == null || mc.player.isSpectator() || mc.player.isSleeping()) return false;
        load();
        if (Finish.local()) return true; // (seen from outside, whatever you play in)
        Perspective per = mc.options.getPerspective();
        if (per == Perspective.THIRD_PERSON_FRONT) return false;
        return (cfg.thirdPerson && per == Perspective.THIRD_PERSON_BACK) || (cfg.onLockOn && Fight.locked());
    }

    public static boolean active() {
        return weight > 0.001f;
    }

    static void tick(MinecraftClient mc) {
        if (KataClient.shoulderKey == null) return;
        while (KataClient.shoulderKey.wasPressed()) if (active()) sideWant = -sideWant;
    }

    /** This frame's camera, or null to leave Minecraft's. */
    /** The camera this frame: the shoulder camera, or the meditation framing over it while the menu's open. */
    private static float eyeNow = Float.NaN;
    /** How far back the camera's eased for momentum (blocks), and its lean off a wall. */
    static float zoomNow;
    private static Vec3d leanNow = Vec3d.ZERO;
    private static double camLen = Double.NaN;
    /** Holding on: the eye the view rides (smoothed), and how far the camera has dipped under what's held. */
    private static Vec3d calmEye;
    private static double dodgeNow;
    /** How far the view's slid out past the shoulder for want of room behind (0..1). */
    private static float squeeze;

    public static Cam camera(float td) {
        long now = Util.getMeasuringTimeMs();
        float dt = lastFrame == 0 ? 0.016f : MathHelper.clamp((now - lastFrame) / 1000f, 0.001f, 0.1f);
        lastFrame = now;
        momentum(MinecraftClient.getInstance().player, dt);
        return net.pglol.kata.api.client.KataClientApi.runCamera(td, Corpses.camera(Meditate.camera(Duels.camera(Finish.camera(shoulder(td, dt), MinecraftClient.getInstance().player, td, dt), MinecraftClient.getInstance().player, td, dt), td, dt), dt));
    }

    /** How far back the view eases for the move you're in (and, first person, how much wider it opens). */
    private static void momentum(net.minecraft.client.network.ClientPlayerEntity p, float dt) {
        // Momentum: the camera eases back (and leans off a wall you run along) the faster and bigger the move.
        float zoomWant = 0;
        Vec3d leanWant = Vec3d.ZERO;
        if (p == null) return;
        var pm = Parkour.view(p).mode();
        float rollWant = 0;
        if (Fight.wallRunning()) {
            zoomWant = Fight.runningDown() ? 0.4f : 0.7f; // (down it has a framing of its own: see fall)
            leanWant = Fight.runWall().multiply(0.3);
            // The view tilts away from the wall you run along (which side it's on, as you face).
            float yr = p.getYaw() * MathHelper.RADIANS_PER_DEGREE;
            Vec3d right = new Vec3d(-MathHelper.cos(yr), 0, -MathHelper.sin(yr));
            rollWant = (float) (-Fight.runWall().dotProduct(right)) * 9f;
        } else if (Rigging.mode() == Rigging.Mode.SWING) zoomWant = 0.9f + (float) Math.min(0.7, Swing.velocity().length() * 0.8);
        else if (Rigging.swinging() > 0.16) zoomWant = 0.8f + (float) Math.min(0.7, Rigging.swinging() * 0.8);
        else if (Fight.clinging() || Fight.needling()) zoomWant = 1.1f;
        else if (pm == Parkour.Mode.VAULT) zoomWant = 0.8f;
        else if (pm == Parkour.Mode.SLIDE) zoomWant = 0.45f;
        else if (!p.isOnGround() && Move.mode == Move.Mode.RUN && p.getVelocity().horizontalLength() > 0.25) zoomWant = 0.8f;
        zoomNow += (zoomWant - zoomNow) * (1 - (float) Math.exp(-dt * (zoomWant > zoomNow ? 3.5f : 2f)));
        leanNow = leanNow.lerp(leanWant, 1 - Math.exp(-dt * 3));
        rollNow += (rollWant - rollNow) * (1 - (float) Math.exp(-dt * 4));
    }

    /** The camera's tilt (degrees), running along a wall. */
    private static float rollNow;

    public static float roll() {
        return rollNow + wallTilt;
    }

    private static Cam shoulder(float td, float dt) {
        MinecraftClient mc = MinecraftClient.getInstance();
        weight = MathHelper.clamp(weight + (want(mc) ? dt : -dt) / 0.32f, 0, 1);
        if (weight <= 0.001f || mc.player == null || mc.world == null) {
            offset = null;
            return null;
        }
        var p = mc.player;
        // The eye's height eased (crouching, sliding, crawling, getting up: the view drops and rises
        // smoothly, never in a step). A slide keeps it a little higher than a crawl.
        float eyeWant = Parkour.view(p).mode() == Parkour.Mode.SLIDE ? 0.95f : Cover.low() ? 1.05f + 0.45f * Cover.rise() : p.getStandingEyeHeight() + Cover.PULL * Cover.rise();
        if (Float.isNaN(eyeNow)) eyeNow = eyeWant;
        eyeNow += (eyeWant - eyeNow) * (1 - (float) Math.exp(-dt * 7));
        Vec3d eye = p.getLerpedPos(td).add(0, eyeNow - Steps.offset(p, td), 0); // (eased over each step, not popped up it)
        // Holding on (a chain, bars, a rope): the view rides a calm average of the body, not every sway of
        // it back and forth under the hands.
        boolean holding = Rigging.active();
        // (Only hanging, where the body swings under the hands: on the move along it, running on it, the
        // view stays with you.)
        if (Rigging.of(p) == Rigging.Mode.HANG) {
            if (calmEye == null) calmEye = eye;
            calmEye = calmEye.lerp(eye, 1 - Math.exp(-dt * 4));
            Vec3d lag = calmEye.subtract(eye);
            if (lag.length() > 0.35) calmEye = eye.add(lag.normalize().multiply(0.35)); // trailing a little, never left behind
            eye = calmEye;
        } else calmEye = null;
        float yaw = p.getYaw(td), pitch = p.getPitch(td);
        Vec3d fwd = Vec3d.fromPolar(pitch, yaw);
        float yr = yaw * MathHelper.RADIANS_PER_DEGREE;
        Vec3d right = new Vec3d(-MathHelper.cos(yr), 0, -MathHelper.sin(yr));
        Vec3d up = right.crossProduct(fwd).normalize();
        // Running along a wall on the camera's side: it pans over to the other shoulder (where the view is
        // open) for the run, and back after.
        float sideEff = sideWant;
        if (Fight.wallRunning() && right.multiply(cfg.side * sideWant).dotProduct(Fight.runWall().multiply(-1)) > 0.3) sideEff = -sideWant;
        // In cover: over the shoulder on the side the wall opens to (where there's something to see).
        float cs = Cover.cameraSide(right);
        if (cs != 0) sideEff = cs * Math.signum(cfg.side == 0 ? 1 : cfg.side);
        else if (inside > 0.5f && !Fight.wallRunning()) sideEff *= open(p, eye, right.multiply(Math.signum(cfg.side == 0 ? 1 : cfg.side) * sideWant));
        sideNow += (sideEff - sideNow) * (1 - (float) Math.exp(-dt * (sideEff != sideWant || Math.abs(sideNow - sideWant) > 0.05f ? 4 : 10)));
        indoors(p, eye, yaw, pitch, dt);
        double back = MathHelper.lerp(inside, cfg.distance, Math.min(cfg.distance, roomBack)), near = cfg.distance <= 0 ? 1 : Math.max(0.85, back / cfg.distance);
        // No further out to the side than there's room for (walking along a wall, it's straight behind you and not in the wall), and a little higher in a room.
        double out = cfg.side * sideNow * near, outMost = Math.max(0, clear(p, eye, right.multiply(Math.signum(out) * 1.2)) - 0.1);
        sideRoom += (outMost - sideRoom) * (1 - Math.exp(-dt * (outMost < sideRoom ? 9 : 3)));
        out = MathHelper.clamp(out, -sideRoom, sideRoom);
        Vec3d want = up.multiply(cfg.height * near + 0.2 * inside).add(right.multiply(out)).add(up.multiply(0.22 * SlamCam.back())).subtract(fwd.multiply(back + zoomNow + SlamCam.back())).add(leanNow)
            .add(Cover.cameraLean(right)); // peeking round an end: the view leans out with you
        // Trailing your speed (smoothed, so a knock or a boost doesn't jerk the view).
        Vec3d vel = p.getVelocity();
        velNow = velNow == null ? vel : velNow.lerp(vel, 1 - Math.exp(-dt * 8));
        Vec3d trail = velNow.multiply(-cfg.lag * 2.2);
        if (trail.length() > 1.4) trail = trail.normalize().multiply(1.4);
        want = want.add(trail);
        // In a room it isn't behind you at whatever's left: it's wherever in the room there's a good view of you from (see indoors).
        if (inside > 0.001f) want = want.lerp(spot(yaw, pitch, seenSwing, seenHigh, seenBack).add(up.multiply(0.22 * SlamCam.back())).subtract(fwd.multiply(Math.max(0, zoomNow) * 0.35)).add(trail.multiply(0.5)), smooth(inside));
        if (offset == null) {
            offset = want;
            offsetVel = Vec3d.ZERO;
        }
        float omega = MathHelper.lerp(cfg.smoothing, 28f, 7f);
        int steps = Math.max(1, (int) Math.ceil(dt * omega / 0.25f));
        float h = dt / steps;
        for (int i = 0; i < steps; i++) {
            Vec3d acc = offset.subtract(want).multiply(-omega * omega).subtract(offsetVel.multiply(2 * omega));
            offsetVel = offsetVel.add(acc.multiply(h));
            offset = offset.add(offsetVel.multiply(h));
        }
        Vec3d off = offset.subtract(want);
        if (off.lengthSquared() > 4) {
            offset = want.add(off.normalize().multiply(2));
            offsetVel = offsetVel.multiply(0.3);
        }
        if (!Double.isFinite(offset.x) || !Double.isFinite(offset.y) || !Double.isFinite(offset.z)) {
            offset = want;
            offsetVel = Vec3d.ZERO;
        }
        // Off walls (and chains, bars, anything thin): pull in along the line from your head to the camera,
        // far enough that nothing is ever inside the view; in at once (no clipping), back out gently.
        Vec3d pivot = eye.add(up.multiply(Math.max(0, cfg.height) * 0.5));
        Vec3d target = eye.add(offset);
        // Hanging under a chain looking down, the camera behind and above would have the chain between it
        // and you: it dips under it instead (eased) rather than being pulled into your head.
        double dodgeWant = 0;
        if (holding && pivot.squaredDistanceTo(target) < 64 * 64) {
            for (double drop = 0; drop <= 1.6; drop += 0.2) {
                Vec3d t2 = target.add(0, -drop, 0);
                var h2 = see(p, pivot, t2);
                if (h2.getType() == HitResult.Type.MISS) {
                    dodgeWant = drop;
                    break;
                }
            }
        }
        dodgeNow += (dodgeWant - dodgeNow) * (1 - Math.exp(-dt * 5));
        target = target.add(0, -dodgeNow, 0);
        // Never a look for walls along a line to nowhere: it has no end, and the whole game stops on it (CHG-099).
        if (!(pivot.squaredDistanceTo(target) < 64 * 64) || !(eye.lengthSquared() < 1e16)) {
            offset = calmEye = velNow = null;
            offsetVel = leanNow = Vec3d.ZERO;
            dodgeNow = squeeze = sideNow = 0;
            zoomNow = 0;
            eyeNow = Float.NaN;
            camLen = Double.NaN;
            return null;
        }
        Vec3d d = target.subtract(pivot);
        double len = Math.max(0.01, d.length());
        double ok = len;
        var hit = see(p, pivot, target);
        if (hit.getType() != HitResult.Type.MISS) ok = Math.max(0.2, hit.getPos().distanceTo(pivot) - 0.3);
        ok = Math.min(ok, Math.max(0.2, clear(p, pivot, d)));
        // And what it would meet, turned a little further either way: it's on its way in already by the time it's there, and never jumps.
        double soft = ok;
        for (int i = 1; i <= 2; i++) for (int s = -1; s <= 1; s += 2) {
            var turned = see(p, pivot, pivot.add(d.rotateY(s * i * 0.24f)));
            double met = turned.getType() != HitResult.Type.MISS ? Math.max(0.2, turned.getPos().distanceTo(pivot) - 0.3) : len;
            soft = Math.min(soft, MathHelper.lerp(i == 1 ? 0.55 : 0.3, ok, Math.min(ok, met)));
        }
        // Nothing within a hand of the lens either (a chain passing right by it).
        for (int i = 0; i < 8; i++) {
            Vec3d c = pivot.add(d.multiply(ok / len));
            if (mc.world.isSpaceEmpty(new net.minecraft.util.math.Box(c.x - 0.18, c.y - 0.18, c.z - 0.18, c.x + 0.18, c.y + 0.18, c.z + 0.18))) break;
            ok = Math.max(0.2, ok - 0.25);
        }
        camLen = Double.isNaN(camLen) ? ok : Math.min(ok, camLen + (Math.min(ok, soft) - camLen) * (1 - Math.exp(-dt * (soft < camLen ? 11 : 3))));
        target = pivot.add(d.multiply(camLen / len));
        // Your back to something, no room behind you: rather than into your head, the view slides out along it, past
        // your shoulder and a little up, and back in behind as the room comes back.
        float tight = (1 - inside) * (1 - (float) MathHelper.clamp((ok - 0.9) / 1.3, 0, 1));
        squeeze += (tight - squeeze) * (1 - (float) Math.exp(-dt * (tight > squeeze ? 9 : 3.5f)));
        if (squeeze > 0.003f) {
            float q = squeeze * squeeze * (3 - 2 * squeeze);
            double behind = offset.dotProduct(fwd);
            double way = Math.signum(sideNow * cfg.side == 0 ? 1 : sideNow * cfg.side);
            Vec3d flatRight = right.multiply(way * 1.25).add(0, 0.55, 0);
            if (room(p, eye, flatRight) < room(p, eye, right.multiply(-way * 1.25).add(0, 0.55, 0)) - 0.4) flatRight = right.multiply(-way * 1.25).add(0, 0.55, 0);
            Vec3d beside = eye.add(flatRight.multiply(Math.min(1, room(p, eye, flatRight) / flatRight.length())));
            Vec3d rear = fwd.multiply(Math.min(behind, -0.05));
            beside = beside.add(rear.multiply(Math.min(1, Math.max(0, room(p, beside, rear) - 0.1) / rear.length())));
            target = target.lerp(beside, q);
        }
        float k = weight * weight * (3 - 2 * weight);
        Vec3d pos = eye.lerp(target, k);
        // Last, whatever brought it here: nothing inside the lens.
        for (int i = 0; i < 10 && !mc.world.isSpaceEmpty(new net.minecraft.util.math.Box(pos.x - LENS, pos.y - LENS, pos.z - LENS, pos.x + LENS, pos.y + LENS, pos.z + LENS)); i++) pos = pos.lerp(eye, 0.2);
        double head = pos.distanceTo(eye);
        onTop = k > 0.9f && head < (onTop ? 0.85 : 0.68);
        // Looking at exactly what you're aiming at (only the depth eases).
        var aimHit = p.raycast(64, td, false);
        double hitDist = aimHit.getType() == HitResult.Type.MISS ? 64 : aimHit.getPos().distanceTo(eye);
        if (mc.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult eh) hitDist = Math.min(hitDist, eh.getPos().distanceTo(eye));
        aimDist = aimDist <= 0 ? hitDist : aimDist + (hitDist - aimDist) * (1 - (float) Math.exp(-dt * (hitDist < aimDist ? 14 : 5)));
        Vec3d aim = eye.add(fwd.multiply(Math.max(3, aimDist)));
        Vec3d to = aim.subtract(pos);
        float camYaw = yaw, camPitch = pitch;
        if (to.lengthSquared() > 4) {
            double hz = Math.sqrt(to.x * to.x + to.z * to.z);
            camYaw = MathHelper.lerpAngleDegrees(k, yaw, (float) (MathHelper.atan2(to.z, to.x) * MathHelper.DEGREES_PER_RADIAN) - 90f);
            camPitch = MathHelper.lerp(k, pitch, (float) -(MathHelper.atan2(to.y, hz) * MathHelper.DEGREES_PER_RADIAN));
        }
        return wall(fall(new Cam(pos.x, pos.y, pos.z, camYaw, camPitch), p, td, dt, k), p, td, dt, k);
    }

    /** Thrown into a wall: how far into its framing (0..1), out from that wall, and which side of it it's from. */
    private static float wallNow;
    private static Vec3d wallOut = new Vec3d(0, 0, 1);
    private static int wallSide = 1;
    private static double wallLen = Double.NaN;
    private static Vec3d wallMid;
    /** Where you hit it, till that's been drawn. */
    static Vec3d wallHit;
    private static boolean wallLost;
    private static long wallAt;
    private static float wallTilt;

    /**
     * Stuck to a wall you were thrown into: the view comes round to stand off it, a little to one side, you
     * against it in the middle of the shot, and goes home as you drop off it.
     */
    private static Cam wall(Cam c, net.minecraft.client.network.ClientPlayerEntity p, float td, float dt, float k) {
        Ragdoll limp = Ragdoll.of(p);
        boolean down = limp != null && Parkour.view(p).mode() == Parkour.Mode.RAGDOLL;
        Vec3d mid = limp != null && (down || Parkour.splatted()) ? limp.pelvis().add(0, 0.35, 0) : p.getLerpedPos(td).add(0, 0.95, 0);
        Vec3d real = mid;
        wallMid = wallMid == null || wallMid.squaredDistanceTo(mid) > 9 ? mid : wallMid.lerp(mid, 1 - Math.exp(-dt * 10));
        mid = wallMid;
        // Stuck to it, or gone limp against it (kept to till they're up, wherever they've slid).
        var d = Parkour.splatted() ? Parkour.splatWall(p) : down && wallNow <= 0 ? wallBeside(p, mid) : null;
        if (!down && !Parkour.splatted()) wallLost = false;
        boolean on = !wallLost && (d != null || down && wallNow > 0);
        if (on && wallNow <= 0) {
            wallOut = new Vec3d(-d.getOffsetX(), 0, -d.getOffsetZ());
            // From the side the camera's already on, unless there's no room there.
            Vec3d across = new Vec3d(-wallOut.z, 0, wallOut.x);
            wallSide = new Vec3d(c.x, c.y, c.z).subtract(mid).dotProduct(across) < 0 ? -1 : 1;
            if (room(p, mid, off(wallSide)) < room(p, mid, off(-wallSide)) - 0.4) wallSide = -wallSide;
            wallLen = Double.NaN;
            // The hit itself: the world holds its breath, the view's thrown in at them, tipped over, lines closing on them.
            wallAt = Clock.now();
            wallMid = mid = real;
            Fight.slowDown();
            wallHit = real;
            ImpactFrames.jolt(wallSide * 5, -4, 1.6f);
        }
        // Gone on through it (or somewhere there's no seeing them from out there): the usual view has them again.
        if (on && wallNow > 0 && room(p, real, off(wallSide)) < 1.3) {
            if (room(p, real, off(-wallSide)) > 2) wallSide = -wallSide;
            else {
                wallLost = true;
                on = false;
            }
        }
        if (on && !Parkour.splatted() && wallNow > 0 && Clock.now() - wallAt > 1_500_000_000L) { // the moment's gone: yours to see from again
            wallLost = true;
            on = false;
        }
        wallNow = MathHelper.clamp(wallNow + (on ? dt / 0.07f : -dt / 0.45f), 0, 1);
        if (wallHit != null && wallNow > 0.85f) { // (drawn once the view's round to it)
            Frames.next = null; // (the wall, before the floor under it)
            Frames.crash(wallHit, wallOut.multiply(-1), 1.4f, false);
            wallHit = null;
        }
        if (wallNow <= 0) {
            wallHit = null;
            wallTilt = 0;
            return c;
        }
        float s = wallNow * wallNow * wallNow * (wallNow * (wallNow * 6 - 15) + 10) * k;
        // In tight and low at the hit, drawn back and round as it hangs there.
        float since = (Clock.now() - wallAt) / 1e9f, ease = 1 - (float) Math.exp(-since * 2.6f);
        wallTilt = -wallSide * s * (4 + 15 * (float) Math.exp(-since * 2.2f));
        Vec3d o = off(wallSide).multiply(0.5 + 0.5 * ease).add(0, -0.85 * (1 - ease), 0);
        double len = o.length(), ok = room(p, mid, o);
        wallLen = Double.isNaN(wallLen) || ok < wallLen ? ok : wallLen + (ok - wallLen) * (1 - Math.exp(-dt * 4));
        Vec3d at = mid.add(o.multiply(wallLen / len)), to = mid.subtract(at);
        float yaw = (float) (MathHelper.atan2(to.z, to.x) * MathHelper.DEGREES_PER_RADIAN) - 90f;
        float pitch = (float) -(MathHelper.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * MathHelper.DEGREES_PER_RADIAN);
        Vec3d pos = new Vec3d(c.x, c.y, c.z).lerp(at, s);
        return new Cam(pos.x, pos.y, pos.z, MathHelper.lerpAngleDegrees(s, c.yaw, yaw), MathHelper.lerp(s, c.pitch, pitch));
    }

    /** The nearest wall beside a body lying or thrown there (a step away at most), or null. */
    private static net.minecraft.util.math.Direction wallBeside(net.minecraft.client.network.ClientPlayerEntity p, Vec3d mid) {
        net.minecraft.util.math.Direction best = null;
        double near = 0.95;
        for (var d : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
            Vec3d from = mid.add(0, 0.5, 0);
            var h = p.getWorld().raycast(new RaycastContext(from, from.add(d.getOffsetX() * near, 0, d.getOffsetZ() * near), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
            if (h.getType() == HitResult.Type.MISS) continue;
            near = h.getPos().distanceTo(from);
            best = d;
        }
        return best;
    }

    private static Vec3d off(int side) {
        return wallOut.multiply(2.1).add(new Vec3d(-wallOut.z, 0, wallOut.x).multiply(2.5 * side)).add(0, 0.75, 0);
    }

    /** Running down a wall: how far into its own framing (0..1, even in time), since when it's been off the wall, and from which side. */
    private static float fallNow, offFor, fallFast;
    private static int fallSide = 1;
    private static Vec3d fallOut = new Vec3d(0, 0, 1);
    private static double fallLen = Double.NaN;

    /**
     * The view down a wall: swung out to one side and above, the feet on the wall and the ground coming up
     * both in it, further back the faster it goes. Held through the kick-off, and eased home once landed.
     */
    private static Cam fall(Cam c, net.minecraft.client.network.ClientPlayerEntity p, float td, float dt, float k) {
        boolean on = Fight.runningDown();
        Vec3d mid = p.getLerpedPos(td).add(0, 1, 0);
        if (on) {
            offFor = 0;
            if (fallNow <= 0) {
                Vec3d n = Fight.runWall();
                fallOut = new Vec3d(n.x, 0, n.z).normalize();
                // The side the shoulder's on, unless something's in the way there and not on the other.
                fallSide = shoulderSign() < 0 ? -1 : 1;
                if (room(p, mid, shot(fallSide, 1)) < room(p, mid, shot(-fallSide, 1)) - 0.4) fallSide = -fallSide;
                fallLen = Double.NaN;
            }
        } else offFor = p.isOnGround() ? 9 : offFor + dt;
        boolean hold = on || fallNow > 0 && offFor < 1.3f;
        fallNow = MathHelper.clamp(fallNow + (hold ? dt / 0.55f : -dt / 0.8f), 0, 1);
        fallFast += ((on ? (float) MathHelper.clamp(-p.getVelocity().y / 0.95, 0, 1) : 0.5f) - fallFast) * (1 - (float) Math.exp(-dt * 3));
        if (fallNow <= 0) return c;
        float s = fallNow * fallNow * fallNow * (fallNow * (fallNow * 6 - 15) + 10) * k; // (no start or stop to be felt in it)
        Vec3d off = shot(fallSide, 1 + 0.3 * fallFast);
        double len = off.length(), ok = room(p, mid, off);
        fallLen = Double.isNaN(fallLen) || ok < fallLen ? ok : fallLen + (ok - fallLen) * (1 - Math.exp(-dt * 4));
        Vec3d at = mid.add(off.multiply(fallLen / len));
        Vec3d to = mid.add(fallOut.multiply(2.6)).add(0, -3.6, 0).subtract(at);
        float yaw = (float) (MathHelper.atan2(to.z, to.x) * MathHelper.DEGREES_PER_RADIAN) - 90f;
        float pitch = (float) -(MathHelper.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * MathHelper.DEGREES_PER_RADIAN);
        Vec3d pos = new Vec3d(c.x, c.y, c.z).lerp(at, s);
        return new Cam(pos.x, pos.y, pos.z, MathHelper.lerpAngleDegrees(s, c.yaw, yaw), MathHelper.lerp(s, c.pitch, pitch));
    }

    /** Where that view sits, from the middle of the body. */
    private static Vec3d shot(int side, double back) {
        Vec3d across = new Vec3d(-fallOut.z, 0, fallOut.x); // (to the right, facing out from the wall)
        return fallOut.multiply(0.8).add(across.multiply(2.4 * side)).add(0, 2.8, 0).multiply(back);
    }

    /** What the lens can't go through on the way there: anything with a body to it (chains and bars too), not grass, a curtain or a door that's open. */
    private static net.minecraft.util.hit.BlockHitResult see(net.minecraft.client.network.ClientPlayerEntity p, Vec3d from, Vec3d to) {
        var w = p.getWorld();
        var c = net.minecraft.block.ShapeContext.of(p);
        return net.minecraft.world.BlockView.raycast(from, to, c, (x, at) -> {
            var s = w.getBlockState(at);
            if (s.isAir() || s.getCollisionShape(w, at, x).isEmpty() && !(s.getBlock() instanceof net.minecraft.block.ChainBlock)) return null;
            return s.getOutlineShape(w, at, x).raycast(from, to, at);
        }, x -> net.minecraft.util.hit.BlockHitResult.createMissed(to, net.minecraft.util.math.Direction.UP, net.minecraft.util.math.BlockPos.ofFloored(to)));
    }

    /** How far in a room you are (0 outdoors .. 1), eased, and how far back the view stands in one that size. */
    private static float inside, insideWant;
    private static double roomBack = 3, roomWant = 3;
    private static long looked = -99;

    /** What sort of place it is: a room (close, and looking a little down on it), a passage or a stair (straight behind), a hall (low and wide). */
    private enum Place { ROOM, PASSAGE, HALL }

    private static Place place = Place.ROOM;
    /** From straight behind you round to the side (degrees), up, and how far off: where the view's to go in here, and where it is. */
    private static double swingWant, highWant = 20, backWant = 2.4, seenSwing, seenHigh = 20, seenBack = 2.4;
    /** How high it likes to be in this sort of place, eased. */
    private static double highBase = 20;
    private static long searched;
    private static final boolean TELL = Boolean.getBoolean("kata.cam");
    private static long toldAt;

    private static float smooth(float k) {
        return k * k * (3 - 2 * k);
    }

    /** From the eye to there. Looking down takes it up over you and looking up brings it down behind, but by less than you look. */
    private static Vec3d spot(float yaw, float pitch, double swing, double high, double back) {
        double e = Math.toRadians(MathHelper.clamp(high + pitch * 0.55, -28, 74)), a = Math.toRadians(yaw + 180 + swing);
        return new Vec3d(-Math.sin(a) * Math.cos(e), Math.sin(e), Math.cos(a) * Math.cos(e)).multiply(back);
    }

    /**
     * A ceiling over you and walls most ways round: the view belongs to the room then, not to what's left behind your back. Every so often it looks at the
     * places it could stand (behind, round to either side, higher up), and glides to the one with the most room that isn't far from where it is.
     */
    private static void indoors(net.minecraft.client.network.ClientPlayerEntity p, Vec3d eye, float yaw, float pitch, float dt) {
        long now = p.getWorld().getTime();
        if (Math.abs(now - looked) >= 4) {
            looked = now;
            // (from a step or so ahead, the way you're going: it's on its way in as you come to the door)
            Vec3d ahead = p.getVelocity().multiply(7, 0, 7), from = eye;
            if (ahead.length() > 0.2) from = eye.add(ahead.normalize().multiply(Math.min(Math.min(ahead.length(), 1.6), Math.max(0, room(p, eye, ahead.normalize().multiply(2)) - 0.2))));
            var above = see(p, from, from.add(0, 10, 0));
            boolean over = above.getType() != HitResult.Type.MISS;
            int walls = 0;
            double all = 0;
            double[] far = new double[8];
            for (int i = 0; over && i < 8; i++) {
                double a = Math.PI / 4 * i;
                var h = see(p, from, from.add(Math.cos(a) * 15, 0, Math.sin(a) * 15));
                boolean hit = h.getType() != HitResult.Type.MISS;
                if (hit) walls++;
                all += far[i] = hit ? h.getPos().distanceTo(from) : 15;
            }
            // (in by five walls, out by three: standing in a doorway doesn't have it going back and forth)
            insideWant = over && walls >= (insideWant > 0 ? 4 : 5) ? 1 : 0;
            if (insideWant > 0) {
                double mean = all / 8, high = above.getPos().y - from.y, narrow = 99, wide = 0;
                for (int i = 0; i < 4; i++) {
                    narrow = Math.min(narrow, far[i] + far[i + 4]);
                    wide = Math.max(wide, far[i] + far[i + 4]);
                }
                Place was = place;
                if (narrow < (was == Place.PASSAGE ? 3.9 : 3.3) && wide > narrow * 1.9) place = Place.PASSAGE;
                else if (mean > (was == Place.HALL ? 6.2 : 7.2) && high > 2.6) place = Place.HALL;
                else place = Place.ROOM;
                roomWant = switch (place) {
                    case PASSAGE -> 2.5;
                    case HALL -> 3.5;
                    case ROOM -> MathHelper.clamp(mean * 0.45 + 1.15, 2.2, 3.0);
                };
            }
        }
        inside += (insideWant - inside) * (1 - (float) Math.exp(-dt * 2.6));
        if (inside < 0.001f) inside = insideWant == 0 ? 0 : inside;
        roomBack += (roomWant - roomBack) * (1 - Math.exp(-dt * 2));
        highBase += ((place == Place.HALL ? 9 : place == Place.PASSAGE ? 17 : 22) - highBase) * (1 - Math.exp(-dt * 2));
        if (inside <= 0 && insideWant == 0) {
            seenSwing = swingWant = shoulderSign() * -12;
            seenHigh = highWant = highBase;
            seenBack = backWant = roomBack;
            return;
        }
        long ms = Util.getMeasuringTimeMs();
        if (ms - searched > 80) {
            searched = ms;
            double mine = (place == Place.PASSAGE ? 4 : 13) * -shoulderSign(), best = -99, sum = 0, a = 0, e = 0, b = 0;
            double[][] got = new double[21][];
            int n = 0;
            for (int i = -3; i <= 3; i++) for (int j = 0; j < 3; j++) {
                double s = mine + i * (place == Place.PASSAGE ? 8 : 17), h = highBase + j * 19;
                double open = Math.min(roomBack, clear(p, eye, spot(yaw, pitch, s, h, roomBack)));
                double good = open / roomBack * 1.5 - Math.abs(i) / 3.0 * 0.4 - j * 0.15 - (Math.abs(s - swingWant) / 60 + Math.abs(h - highWant) / 60) * 0.28;
                if (open < 1.1) good -= (1.1 - open) * 2;
                got[n++] = new double[] {good, s, h, open};
                best = Math.max(best, good);
            }
            // (the best few shared between, so that it drifts from one to the next and doesn't pick)
            for (double[] g : got) {
                double w = Math.exp((g[0] - best) * 22);
                sum += w;
                a += w * g[1];
                e += w * g[2];
                b += w * g[3];
            }
            swingWant = a / sum;
            highWant = e / sum;
            backWant = Math.max(0.9, b / sum);
        }
        double k = 1 - Math.exp(-dt * 4.2);
        seenSwing += (swingWant - seenSwing) * k;
        seenHigh += (highWant - seenHigh) * k;
        seenBack += (backWant - seenBack) * (1 - Math.exp(-dt * (backWant < seenBack ? 9 : 3)));
        if (TELL && ms - toldAt > 200) {
            toldAt = ms;
            net.pglol.kata.KataCore.LOG.info(String.format(java.util.Locale.ROOT, "[cam] %s in %.2f swing %.0f high %.0f back %.2f of %.2f, stands off %.2f, feet %.1f %.1f %.1f yaw %.0f", place, inside, seenSwing, seenHigh, seenBack, roomBack, camLen, p.getX(), p.getY(), p.getZ(), yaw));
        }
    }

    /** So near your own head that it'd be all there is to see: it's left out, till there's room again. */
    private static boolean onTop;

    public static boolean tooNear() {
        return onTop && active();
    }

    /** Half of what the view takes up where it is (its near edge, and a bit). */
    private static final double LENS = 0.14;
    /** How much room there is beside you for the view to be out to the side in. */
    private static double sideRoom = 1;
    private static int openSide = 1;
    private static long openAt;

    /** How much wider the view opens in a room, so that a small one doesn't feel it. */
    static float roomy() {
        return 1 + (place == Place.HALL ? 0.05f : 0.13f) * smooth(inside) * weight;
    }

    /** Which shoulder there's room over (1 the one you have it on, -1 the other), changing its mind only when it's plainly better. */
    private static int open(net.minecraft.client.network.ClientPlayerEntity p, Vec3d eye, Vec3d side) {
        long now = Util.getMeasuringTimeMs();
        if (now - openAt > 350) {
            double a = clear(p, eye, side.multiply(1.1)), b = clear(p, eye, side.multiply(-1.1));
            int was = openSide;
            if (openSide > 0 && a < 0.4 && b > 0.8) openSide = -1;
            else if (openSide < 0 && a > 0.95) openSide = 1;
            openAt = was != openSide ? now + 900 : now - 200;
        }
        return openSide;
    }

    /** How far something the size of the lens gets, that way. */
    private static double clear(net.minecraft.client.network.ClientPlayerEntity p, Vec3d from, Vec3d off) {
        double len = off.length(), far = len;
        if (len < 1e-4) return 0;
        Vec3d n = off.multiply(1 / len), u = Math.abs(n.y) > 0.9 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0), a = n.crossProduct(u).normalize().multiply(0.2), b = n.crossProduct(a).normalize().multiply(0.2);
        for (int i = 0; i < 4; i++) {
            Vec3d to = from.add(off).add(a.multiply((i & 1) == 0 ? 1 : -1)).add(b.multiply((i & 2) == 0 ? 1 : -1));
            var hit = see(p, from, to);
            if (hit.getType() != HitResult.Type.MISS) far = Math.min(far, hit.getPos().subtract(from).dotProduct(n) - 0.15);
        }
        return Math.max(0, far);
    }

    private static double room(net.minecraft.client.network.ClientPlayerEntity p, Vec3d from, Vec3d off) {
        var hit = see(p, from, from.add(off));
        return hit.getType() == HitResult.Type.MISS ? off.length() : Math.max(0.2, hit.getPos().distanceTo(from) - 0.3);
    }
}
