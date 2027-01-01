package net.pglol.kata.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Grapple;
import net.pglol.kata.KataNet;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Grappling, on this side (see Grapple): G grabs whoever's in front (and, holding, drags them once
 * they're worn down, or lets go); holding, left click strikes their side or leg (in a drag, slams them)
 * and right click throws; held, every left click fights the grip. The bodies: an arm locked round the
 * neck, the free hand driving into the ribs; the one held clawing at the arm, head forced up; in a drag,
 * held up by the head, the body hanging limp and trailing, slammed down. The grip bar shows both of them
 * how the fight for it is going.
 */
public final class Grip {
    private Grip() {}

    public static KeyBinding grabKey;

    private record Hold(int held, int phase) { }

    /** Who holds whom (by the holder's id), as the server says. */
    private static final Map<Integer, Hold> HOLDS = new HashMap<>();
    /** When each holder last struck, slammed or threw (for the swing), and which (1 strike, 2 slam, 3 throw). */
    private static final Map<Integer, Long> HITS = new HashMap<>();
    private static final Map<Integer, Integer> HIT_KIND = new HashMap<>();
    /** The held one's last pull at the arm round their neck: when, and to which side (each the other way from the last). */
    private static final Map<Integer, long[]> TUGS = new HashMap<>();
    /** Whose last throw was out of a drag. */
    private static final Map<Integer, Boolean> THREW = new HashMap<>();
    /** Holders winding up a throw (since when). */
    private static final Map<Integer, Long> AIMS = new HashMap<>();
    private static float grip = 0.6f, drag = 1, gripShown = 0.6f;
    private static int phase, slams;
    private static long hurtAt;
    /** This side's throw: right click held again (the wind-up), then a left click held to charge it. */
    private static boolean aiming, charging;
    private static long chargeAt;
    private static final float CHARGE_FULL = 0.8f;

    static void init() {
        grabKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.grab", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.kata_core"));
    }

    /** From the server: a hold (holder, the held one's id | phase << 28, or -1), a grip update, a strike in a hold. */
    static void heard(int holder, int kind, int a) {
        if (kind == KataNet.HOLD) {
            if (a < 0) {
                HOLDS.remove(holder);
                AIMS.remove(holder);
                FACING.remove(holder);
                TURNS.remove(holder);
            } else {
                Hold was = HOLDS.put(holder, new Hold(a & 0x0FFFFFFF, a >>> 28));
                if (was != null && was.phase == Grapple.CHOKE && a >>> 28 == Grapple.DRAG) TURNS.put(holder, Clock.now());
            }
            if (HOLDS.size() > 128) HOLDS.clear();
        } else if (kind == KataNet.GRIP) {
            float g = (a & 0xFF) / 100f;
            if (g < grip - 0.05f) hurtAt = Clock.now();
            grip = g;
            drag = ((a >> 8) & 0xFF) / 100f;
            phase = (a >> 16) & 0xF;
            slams = (a >> 20) & 0xF;
        } else if (kind == KataNet.CLINCH_TRY) {
            tried(holder);
        } else if (kind == KataNet.THROW_AIM) {
            if (a == 1) AIMS.put(holder, Clock.now());
            else AIMS.remove(holder);
        } else if (kind == KataNet.CLINCH_HIT && a == Grapple.TUG) {
            if (TUGS.size() > 128) TUGS.clear();
            long[] was = TUGS.get(holder);
            TUGS.put(holder, new long[] {Clock.now(), was == null ? 1 : -was[1]});
        } else if (kind == KataNet.CLINCH_HIT) {
            HITS.put(holder, Clock.now());
            HIT_KIND.put(holder, a);
            if (a == 3) AIMS.remove(holder);
            Hold hd = HOLDS.get(holder);
            THREW.put(holder, a == 3 && hd != null && hd.phase == Grapple.DRAG);
            Slam was = SLAMS.get(holder);
            boolean again = was != null && Clock.now() - was.at < 4_000_000_000L;
            if (a == Grapple.DRAG && hd != null) SLAMS.put(holder, new Slam(hd.held, again));
            if (SLAMS.size() > 64) SLAMS.clear();
            // The view takes the size of it in: back for a slam, further for the next one, and a throw off the back of one.
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null && (mc.player.getId() == holder || hd != null && hd.held == mc.player.getId())) {
                if (a == Grapple.DRAG) SlamCam.slam(again);
                else if (a == 3 && hd != null && hd.phase == Grapple.DRAG) SlamCam.hurl(hd.held, again);
            } else if (a == 3 && hd != null && hd.phase == Grapple.DRAG) SlamCam.trail(hd.held, again);
            if (HITS.size() > 128) {
                HITS.clear();
                HIT_KIND.clear();
            }
        }
    }

    static int heldBy(int id) {
        for (var en : HOLDS.entrySet()) if (en.getValue().held == id) return en.getKey();
        return -1;
    }

    /** The local player is holding someone. */
    public static boolean holding() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && HOLDS.containsKey(mc.player.getId());
    }

    private static boolean dragging() {
        MinecraftClient mc = MinecraftClient.getInstance();
        Hold h = mc.player == null ? null : HOLDS.get(mc.player.getId());
        return h != null && h.phase == Grapple.DRAG;
    }

    /** Choking someone, or choked: what lands on them there is shown by the hold itself (see shape), not by the flinch of somebody stood free. */
    public static boolean choke(int id) {
        Hold h = HOLDS.get(id);
        if (h == null) {
            int by = heldBy(id);
            h = by < 0 ? null : HOLDS.get(by);
        }
        return h != null && h.phase == Grapple.CHOKE;
    }

    /** The local player is held. */
    public static boolean held() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && heldBy(mc.player.getId()) >= 0;
    }

    /** Being slammed, or just driven into the ground by one: it's going down, whatever wall it's beside (never stuck to that). */
    static boolean slammed(int id) {
        long now = Clock.now();
        for (Slam s : SLAMS.values()) if (s.body == id && (now - s.at) / 1e9f < (s.second ? 2.5f : SLAM_END)) return true;
        return false;
    }

    /** Someone (by entity id) is being dragged. */
    public static boolean isDragged(int id) {
        return dragger(id) >= 0;
    }

    /** The local player is being dragged (their body hangs from someone's hand). */
    public static boolean dragged() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && dragger(mc.player.getId()) >= 0;
    }

    public static boolean involved() {
        return holding() || held();
    }

    // ---- the grab: guard held, then a click: both hands reach in (quicker than any strike) ----

    /** Reaching for a grab, by whose id, since when (for the arms, everyone's). */
    private static final Map<Integer, Long> TRIES = new HashMap<>();
    private static long tryAt, nextTry;
    /** Between one grab and the next (the server holds to a little less): after a reach, and after letting go of someone. */
    private static final long AGAIN = 2_200_000_000L, AFTER = 3_200_000_000L;
    private static boolean tryDone = true;
    private static final float TRY_CONTACT = 0.14f, TRY_LEN = 0.32f;

    static void tried(int entity) {
        TRIES.put(entity, Clock.now());
        if (TRIES.size() > 128) TRIES.clear();
    }

    /** Left click: with the guard up, a grab; in a hold, the hold's (a strike, a slam, the throw's charge); held, fighting it. */
    static boolean click(ClientPlayerEntity p) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (holding()) {
            if (aiming) {
                // Wound up: the click is the throw, held for power and let go to throw.
                if (!charging) {
                    charging = true;
                    chargeAt = Clock.now();
                }
                return true;
            }
            // Looking down at them: the leg; otherwise the side.
            Fight.send(KataNet.CLINCH_HIT, p.getPitch() > 25 ? 1 : 0, 0);
            return true;
        }
        if (held()) {
            Fight.send(KataNet.STRUGGLE, 0, 0);
            return true;
        }
        if (mc.options.useKey.isPressed() && KitClient.kata(p) && Fight.fists(p) && Clock.now() > nextTry) {
            tryAt = Clock.now();
            nextTry = tryAt + AGAIN;
            tryDone = false;
            tried(p.getId());
            Fight.send(KataNet.CLINCH_TRY, 0, 0);
            return true;
        }
        return false;
    }

    /** The reach lands: if the hands really met a body, that's the grab. */
    private static void reach(MinecraftClient mc, ClientPlayerEntity p) {
        tryDone = true;
        Pose pose = Animator.pose(p, 1);
        Vector3f[] j = Ragdoll.joints(pose);
        float yaw = p.bodyYaw;
        var pos = p.getPos();
        java.util.List<Entity> near = new java.util.ArrayList<>();
        for (Entity e : p.getWorld().getOtherEntities(p, p.getBoundingBox().expand(4)))
            if (e instanceof LivingEntity && e.isAlive() && !Fight.sitsOut(e) && !(e instanceof net.minecraft.entity.decoration.ArmorStandEntity)) near.add(e);
        Hitbox.Contact c = Hitbox.sweep(near, 1, Ragdoll.toWorld(j[Ragdoll.RS], pos, yaw), Ragdoll.toWorld(j[Ragdoll.RH], pos, yaw), 0.2);
        if (c == null) c = Hitbox.sweep(near, 1, Ragdoll.toWorld(j[Ragdoll.LS], pos, yaw), Ragdoll.toWorld(j[Ragdoll.LH], pos, yaw), 0.2);
        if (c != null) {
            Fight.send(KataNet.CLINCH, c.entity().getId(), 0);
            return;
        }
        // The hands went out and someone's right there in front within arm's length: that's them.
        Vec3d face = Vec3d.fromPolar(0, p.getYaw());
        Entity best = null;
        double bd = 2.3 * 2.3;
        for (Entity e : near) {
            // Down: where the body really lies (its ragdoll), not its box.
            Vec3d at = e.getPos();
            Ragdoll rd = e instanceof LivingEntity le ? Ragdoll.of(le) : null;
            if (rd != null) at = rd.pelvis();
            Vec3d to = at.subtract(pos).multiply(1, 0, 1);
            double d2 = to.lengthSquared();
            if (d2 < bd && d2 > 1e-4 && to.normalize().dotProduct(face) > 0.45) {
                bd = d2;
                best = e;
            }
        }
        if (best != null) Fight.send(KataNet.CLINCH, best.getId(), 0);
    }

    private static boolean useWas = true;

    static float charge() {
        return charging ? MathHelper.clamp((Clock.now() - chargeAt) / 1e9f / CHARGE_FULL, 0, 1) : 0;
    }

    static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) {
            HOLDS.clear();
            return;
        }
        if (holding()) nextTry = Clock.now() + AFTER;
        if (!tryDone && (Clock.now() - tryAt) / 1e9f >= TRY_CONTACT) reach(mc, p);
        // G holding someone: drag them (worn down) or let go.
        while (grabKey.wasPressed()) if (mc.currentScreen == null && holding()) Fight.send(KataNet.CLINCH, -1, 0);
        boolean use = mc.options.useKey.isPressed() && mc.currentScreen == null;
        if (holding()) {
            // Dragging someone you're not squared up to anybody: no lock, free to turn and run.
            if (dragging()) Fight.target = -1;
            // Right click pressed again (not the hold left over from the grab): the wind-up. Let go of it
            // without throwing and it's back to the hold.
            if (use && !useWas && !aiming) {
                aiming = true;
                AIMS.put(p.getId(), Clock.now());
                Fight.send(KataNet.THROW_AIM, 1, 0);
            }
            if (aiming && !use && !charging) {
                aiming = false;
                AIMS.remove(p.getId());
                Fight.send(KataNet.THROW_AIM, 0, 0);
            }
            // The charge let go: the throw, as hard as it was wound.
            if (charging && !mc.options.attackKey.isPressed()) {
                Fight.send(KataNet.CLINCH_THROW, Math.round(p.getPitch()), Math.round(charge() * 100));
                charging = false;
                aiming = false;
            }
        } else {
            aiming = false;
            charging = false;
        }
        useWas = use;
        gripShown += (grip - gripShown) * 0.35f;
    }

    // ---- where things are ----

    private static final double PX = 0.9375 / 16;

    /** Holders' bodies as last drawn (the way the body really faces, which trails the head's turn). */
    private static final Map<Integer, Float> FACING = new HashMap<>();

    private static float face(LivingEntity e, float td) {
        Float f = FACING.get(e.getId());
        return f != null ? f : MathHelper.lerpAngleDegrees(td, e.prevHeadYaw, e.headYaw);
    }

    /** A point by someone, in blocks: to their right, up from their feet, forward, along where they face. */
    private static Vec3d by(LivingEntity e, float td, double right, double up, double fwd) {
        Vec3d f = Vec3d.fromPolar(0, face(e, td)), r = new Vec3d(-f.z, 0, f.x);
        return e.getLerpedPos(td).add(r.multiply(right)).add(0, up, 0).add(f.multiply(fwd));
    }

    /** The same from model pixels (x to the left, y down from the top of the body (24 at the feet), z back). */
    private static Vec3d byPx(LivingEntity e, float td, float x, float y, float z) {
        return by(e, td, -x * PX, (24 - y) * PX, -z * PX);
    }

    /** A world point in someone's model space (as their pose is posed). */
    private static Vector3f model(LivingEntity e, float td, Vec3d w) {
        return Animator.toModel(w, e.getLerpedPos(td), MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw));
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static Vec3d mix(Vec3d a, Vec3d b, float k) {
        return a.add(b.subtract(a).multiply(k));
    }

    private static float since(Map<Integer, Long> m, int id) {
        Long t = m.get(id);
        return t == null ? 99 : (Clock.now() - t) / 1e9f;
    }

    /** The slam's arc, from its start (seconds): lifted overhead, brought down hard in front, the arm back. */
    static final float SLAM_UP = 0.4f, SLAM_DOWN = 0.55f, SLAM_REACH = 0.74f, SLAM_TAKE = 0.92f, SLAM_END = 1.16f;

    /** A slam under way: whose body, when it began, whether it's been let go into the ground yet; where its hips were as it was lifted. */
    private static final class Slam {
        final int body;
        final long at = Clock.now();
        final boolean second;
        boolean down;
        Vec3d hips, head;

        Slam(int body, boolean second) {
            this.body = body;
            this.second = second;
        }
    }

    private static final Map<Integer, Slam> SLAMS = new HashMap<>();

    /** When each holder went from choking theirs to dragging them, and how long that takes: swung round the side, not there at once. */
    private static final Map<Integer, Long> TURNS = new HashMap<>();
    private static final float ROUND = 0.4f;

    /** Where the holder's dragging hand is (world): low at the side and behind; overhead and down in a slam; back and up winding a throw. */
    private static Vec3d hand(LivingEntity holder, float td) {
        Vec3d rest = by(holder, td, 0.62, 0.8, -0.32);
        int id = holder.getId();
        float turn = since(TURNS, id) / ROUND;
        if (turn < 1) {
            // From the throat, out round the right of them, down to the side.
            Vec3d throat = by(holder, td, 0.05, 1.45, 0.75), out = by(holder, td, 1.0, 1.15, 0.45);
            float k = smooth(turn);
            rest = mix(mix(throat, out, k), mix(out, rest, k), k);
        }
        float s = HIT_KIND.getOrDefault(id, 0) == 2 ? since(HITS, id) : 99;
        if (s < SLAM_END) {
            Vec3d top = by(holder, td, 0.15, 2.45, -0.1), ground = by(holder, td, 0.15, 0.22, 1.25);
            if (s < SLAM_UP) return mix(rest, top, smooth(s / SLAM_UP));
            if (s < SLAM_DOWN) {
                double th = (s - SLAM_UP) / (SLAM_DOWN - SLAM_UP) * Math.PI / 2;
                return by(holder, td, 0.15, 0.22 + 2.23 * Math.cos(th), -0.1 + 1.35 * Math.sin(th));
            }
            // Down there with it as it comes back up off the ground, then to its head again and up with it.
            Slam sl = SLAMS.get(id);
            Vec3d on = sl != null && sl.head != null && !sl.second ? sl.head.add(0, 0.12, 0) : ground;
            if (s < SLAM_TAKE) return mix(ground, on, smooth((s - SLAM_REACH) / (SLAM_TAKE - SLAM_REACH)));
            return mix(on, rest, smooth((s - SLAM_TAKE) / (SLAM_END - SLAM_TAKE)));
        }
        if (AIMS.containsKey(id)) {
            float a = smooth(since(AIMS, id) / 0.3f);
            MinecraftClient mc = MinecraftClient.getInstance();
            float c = mc.player != null && mc.player.getId() == id ? charge() : MathHelper.clamp((since(AIMS, id) - 0.3f) / CHARGE_FULL, 0, 1);
            float sh = c * (float) Math.sin(Clock.now() / 1e9 * 40) * 0.03f;
            return mix(rest, by(holder, td, 0.5 + sh, 1.6 + 0.3 * c, -0.6 - 0.35 * c), a);
        }
        return rest;
    }

    /** Every frame: anyone dragged hangs by the head from the holder's hand (their ragdoll pinned there). */
    static void frame(MinecraftClient mc, float td) {
        if (mc.world == null) return;
        for (var en : HOLDS.entrySet()) {
            if (en.getValue().phase != Grapple.DRAG) continue;
            Entity by = mc.world.getEntityById(en.getKey()), t = mc.world.getEntityById(en.getValue().held);
            if (!(by instanceof LivingEntity lb) || !(t instanceof LivingEntity lt)) continue;
            Ragdoll r = Ragdoll.of(lt);
            Slam sl = SLAMS.get(en.getKey());
            float s = sl == null ? 99 : (Clock.now() - sl.at) / 1e9f;
            if (r != null && (s < SLAM_DOWN || s >= SLAM_TAKE)) r.headAt(hand(lb, td).add(0, -0.12, 0));
        }
        // Slams: swung right up over the holder, feet over the top, and whipped down flat in front; there it's let
        // go of, to hit the ground with all of its own weight and spring back up off it.
        for (var it = SLAMS.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            Slam sl = en.getValue();
            float s = (Clock.now() - sl.at) / 1e9f;
            if (s > 4) {
                it.remove();
                continue;
            }
            Entity by = mc.world.getEntityById(en.getKey()), t = mc.world.getEntityById(sl.body);
            if (!(by instanceof LivingEntity lb) || !(t instanceof LivingEntity lt)) continue;
            Ragdoll r = Ragdoll.of(lt);
            if (r == null || sl.down && s > SLAM_END) continue;
            if (s < SLAM_DOWN) {
                Vec3d head = hand(lb, td).add(0, -0.12, 0);
                r.headAt(head);
                if (sl.hips == null) sl.hips = r.pelvis().subtract(head);
                // The hips' way round from hanging under the hand: out behind, over the top, down in front.
                float k = s < SLAM_UP ? 0.62f * smooth(s / SLAM_UP) : 0.62f + 0.38f * (s - SLAM_UP) / (SLAM_DOWN - SLAM_UP);
                double a = -Math.PI / 2 - k * 1.5 * Math.PI, len = Math.max(0.5, sl.hips.length());
                Vec3d f = Vec3d.fromPolar(0, face(lb, td)), round = f.multiply(Math.cos(a) * len).add(0, Math.sin(a) * len, 0);
                Vec3d from = mix(sl.hips, round, smooth(s / 0.16f));
                Vec3d to = head.add(from.normalize().multiply(len));
                boolean free = mc.world.raycast(new net.minecraft.world.RaycastContext(head, to, net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, lb)).getType() == net.minecraft.util.hit.HitResult.Type.MISS;
                r.pinHips = free ? to : null;
            } else if (!sl.down) {
                sl.down = true;
                r.drive(Vec3d.fromPolar(0, face(lb, td)).multiply(sl.second ? 2.6 : 1.2).add(0, sl.second ? -13 : -10.5, 0));
                r.stayDown = sl.second ? 0.9f : 0.3f;
                SlamCam.landed(lb.getId(), lt.getId(), r.pelvis(), sl.second);
            }
            sl.head = r.head();
        }
        // Let go (or thrown): no longer pinned.
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity l)) continue;
            Ragdoll r = Ragdoll.of(l);
            if (r != null && r.pinHead != null && dragger(e.getId()) < 0) r.headAt(null);
        }
    }

    private static int dragger(int id) {
        var w = MinecraftClient.getInstance().world;
        // (one who's gone from here holds nobody)
        for (var en : HOLDS.entrySet()) if (en.getValue().held == id && en.getValue().phase == Grapple.DRAG && w != null && w.getEntityById(en.getKey()) != null) return en.getKey();
        return -1;
    }

    // ---- the bodies ----

    private static final Vector3f R_SHOULDER = new Vector3f(-5, 2, 0), L_SHOULDER = new Vector3f(5, 2, 0);

    static void handTo(Pose out, boolean right, Vector3f target, Vector3f pole) {
        org.joml.Matrix4f inv = Animator.armFrame(out).invert();
        if (right) Animator.reach(out, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, R_SHOULDER, target, inv, 1, pole);
        else Animator.reach(out, Bone.LEFT_ARM, Bone.LEFT_FOREARM, L_SHOULDER, target, inv, 1, pole);
    }

    /** Going from one shape to the next (into a hold, out of it, from a choke to a drag): what from, facing where, and since when. */
    private static final class Mix {
        int shape;
        long at;
        Pose from, last;
        float yaw;
    }

    private static final Map<Integer, Mix> MIXES = new HashMap<>();
    /** How long that takes (seconds): taken hold of, there's a turn in it. */
    private static final float SHIFT = 0.2f, TURNED = 0.3f;

    /** Holding someone, held, or reaching for a grab: the pose over whatever the body was doing, and never a jump from one to the next. */
    static void pose(LivingEntity e, Pose out) {
        int id = e.getId();
        if (choke(id)) {
            // (Being hurt sets anyone's legs striding on the spot, the game's own doing: only as fast as they're really going.)
            float going = (float) Math.min(1, Math.hypot(e.getX() - e.prevX, e.getZ() - e.prevZ) * 4);
            if (e.limbAnimator.getSpeed() > going + 0.1f) e.limbAnimator.setSpeed(going);
        }
        Mix x = MIXES.get(id);
        Pose free = out.copy();
        int shape = shape(e, out);
        if (shape < 0) { // (limp: the body's own)
            MIXES.remove(id);
            return;
        }
        if (x == null) {
            if (shape == 0) return;
            if (MIXES.size() > 128) MIXES.clear();
            MIXES.put(id, x = new Mix());
            x.last = free;
            x.yaw = e.bodyYaw;
        }
        if (shape != x.shape) {
            x.from = x.last;
            x.at = Clock.now();
            x.shape = shape;
        }
        float k = smooth((Clock.now() - x.at) / 1e9f / (shape == 3 ? TURNED : SHIFT));
        if (k < 1) {
            // (What they were facing then, whichever way the hold has them stood since.)
            float td = MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false), yaw = MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw);
            Pose from = x.from.copy();
            from.set(Bone.ROOT, Pose.YAW, from.get(Bone.ROOT, Pose.YAW) + MathHelper.wrapDegrees(x.yaw - yaw));
            out.keep(from, k);
            x.last = out.copy();
            x.last.set(Bone.ROOT, Pose.YAW, x.last.get(Bone.ROOT, Pose.YAW) + MathHelper.wrapDegrees(yaw - x.yaw));
        } else {
            if (shape == 0) {
                MIXES.remove(id);
                return;
            }
            x.last = out.copy();
            x.yaw = e.bodyYaw;
        }
    }

    /** A blow in a hold, s seconds in: drawn back (-1), in to the hilt (1) by `at`, held there a moment, and out. */
    private static float dig(float s, float at) {
        float load = at * 0.5f;
        if (s < 0 || s > at + 0.3f) return 0;
        if (s < load) return -smooth(s / load);
        if (s < at) return -1 + 2 * smooth((s - load) / (at - load));
        return 1 - smooth((s - at - 0.06f) / 0.24f);
    }

    /** What a blow does to whoever it lands in, s seconds after it lands: there at once, gone slower. */
    private static float felt(float s) {
        return s < 0 || s > 0.45f ? 0 : s < 0.05f ? s / 0.05f : 1 - smooth((s - 0.05f) / 0.4f);
    }

    /** When a fist or a knee gets there, and an elbow (seconds). */
    private static final float FIST = 0.11f, ELBOW = 0.16f;

    /** A point between two of somebody's joints where they were last drawn, moved so far (to a side's right, up, forward, as `as` faces); or null. */
    private static Vec3d between(int id, int a, int b, double k, LivingEntity as, float td, double right, double up, double fwd) {
        Vec3d p = Contact.joint(id, a), q = Contact.joint(id, b);
        if (p == null || q == null) return null;
        Vec3d f = Vec3d.fromPolar(0, face(as, td));
        return p.lerp(q, k).add(-f.z * right, up, f.x * right).add(f.multiply(fwd));
    }

    /** The shape itself. Which: 0 none of them, 1 choking, 2 dragging, 3 choked, 4 reaching; -1 limp in somebody's hand. */
    private static int shape(LivingEntity e, Pose out) {
        int id = e.getId();
        Hold mine = HOLDS.get(id);
        int byId = heldBy(id);
        MinecraftClient mc = MinecraftClient.getInstance();
        float td = mc.getRenderTickCounter().getTickDelta(false);
        float t = (Clock.now() % 62_831_853_000L) / 1e9f;
        // A second slam, a throw: the hold's over the moment it lands or leaves the hand, the swing of it isn't.
        int last = HIT_KIND.getOrDefault(id, 0);
        if (mine == null && byId < 0 && (last == 2 && since(HITS, id) < SLAM_END || last == 3 && THREW.getOrDefault(id, false) && since(HITS, id) < 0.5f)) mine = new Hold(-1, Grapple.DRAG);
        if (mine == null && byId < 0) {
            Long tr = TRIES.get(id);
            if (tr == null) return 0;
            float u = (Clock.now() - tr) / 1e9f / TRY_LEN;
            if (u >= 1) {
                TRIES.remove(id);
                return 0;
            }
            // Both hands shoot out low and wide to take hold, and come back.
            float k = MathHelper.sin(MathHelper.PI * Math.min(1, u * 1.3f));
            out.set(Bone.RIGHT_ARM, MathHelper.lerp(k, out.get(Bone.RIGHT_ARM, Pose.PITCH), -88), MathHelper.lerp(k, out.get(Bone.RIGHT_ARM, Pose.YAW), 14), MathHelper.lerp(k, out.get(Bone.RIGHT_ARM, Pose.ROLL), 4));
            out.set(Bone.LEFT_ARM, MathHelper.lerp(k, out.get(Bone.LEFT_ARM, Pose.PITCH), -88), MathHelper.lerp(k, out.get(Bone.LEFT_ARM, Pose.YAW), -14), MathHelper.lerp(k, out.get(Bone.LEFT_ARM, Pose.ROLL), -4));
            out.set(Bone.RIGHT_FOREARM, Pose.PITCH, MathHelper.lerp(k, out.get(Bone.RIGHT_FOREARM, Pose.PITCH), 18));
            out.set(Bone.LEFT_FOREARM, Pose.PITCH, MathHelper.lerp(k, out.get(Bone.LEFT_FOREARM, Pose.PITCH), 18));
            out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + 14 * k);
            out.offset[2] -= 2.5f * k;
            return 4;
        }
        if (mine != null) {
            // Everything in a hold is placed off the way this body faces as drawn.
            FACING.put(id, MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw) + out.get(Bone.ROOT, Pose.YAW));
            int kind = HIT_KIND.getOrDefault(id, 0);
            float hs = since(HITS, id);
            if (mine.phase == Grapple.CHOKE) {
                // Leaning back to take their weight. The right arm round their throat, the hand clamped on
                // their far shoulder; the left cocked at your side by their ribs, and on each strike driven
                // into them in a short hook and drawn back.
                out.set(Bone.CHEST, 14, 0, 0); // over them a little: they're leaned back against you
                out.set(Bone.RIGHT_ARM, -95, 30, 0).set(Bone.RIGHT_FOREARM, 90, 0, 0);
                out.set(Bone.LEFT_ARM, -40, 0, -20).set(Bone.LEFT_FOREARM, 90, 0, 0);
                // (They're leaned back against you, their neck just in front of your shoulder.)
                float fist = kind == Grapple.CHOKE ? dig(hs, FIST) : 0, knee = kind == Grapple.KNEE ? dig(hs, FIST) : 0;
                // Their elbow in your ribs: folded over it, the hips knocked back, the free hand down to it.
                float ow = HIT_KIND.getOrDefault(mine.held, 0) == Grapple.ELBOW ? felt(since(HITS, mine.held) - ELBOW) : 0;
                long[] tug = TUGS.get(mine.held);
                float pulled = tug == null ? 0 : felt((Clock.now() - tug[0]) / 1e9f) * tug[1];
                float idle = MathHelper.sin(t * 2.2f);
                // The whole of the body's behind the arm: turned away as it's drawn back, round and down into it as it goes.
                out.set(Bone.CHEST, 14 + idle * 0.8f + 7 * Math.max(0, fist) + 20 * ow - 8 * Math.max(0, knee), (fist < 0 ? 16 : 24) * -fist + 5 * pulled, 4 * pulled - 7 * Math.max(0, fist) - 9 * ow);
                out.set(Bone.HEAD, 14 + 12 * ow - 6 * Math.max(0, fist), 0, -4 * pulled);
                out.offset[1] += 0.9f * Math.max(0, fist) + 1.4f * ow;
                out.offset[2] += 2.2f * ow;
                if (fist != 0) Fluid.striking(id, Bone.LEFT_ARM, Bone.LEFT_FOREARM, hs, FIST);
                if (knee != 0) {
                    Fluid.striking(id, Bone.LEFT_LEG, Bone.LEFT_SHIN, hs, FIST);
                    // The knee: back, and up into the back of their thigh.
                    float in = Math.max(0, knee), back = Math.max(0, -knee), w = Math.min(1, Math.abs(knee) * 1.4f);
                    out.set(Bone.LEFT_LEG, MathHelper.lerp(w, out.get(Bone.LEFT_LEG, Pose.PITCH), 26 * back - 74 * in), 0, -4);
                    out.set(Bone.LEFT_SHIN, Pose.PITCH, MathHelper.lerp(w, out.get(Bone.LEFT_SHIN, Pose.PITCH), 40 * back + 82 * in));
                }
                Vec3d neck = between(mine.held, Ragdoll.NECK, Ragdoll.HEAD, 0.12, e, td, -0.17, 0, 0.17);
                handTo(out, true, model(e, td, neck != null ? neck : byPx(e, td, 3.2f, 0.6f, -10.2f)), new Vector3f(-1, 0.1f, -0.9f));
                // The fist: cocked by the hip, and into the ribs where they are.
                Vec3d ribs = between(mine.held, Ragdoll.PELVIS, Ragdoll.NECK, 0.52, e, td, -0.24, 0, -0.08);
                Vector3f rest = model(e, td, byPx(e, td, 7.2f, 7.5f + idle * 0.4f, -3.5f)), cocked = model(e, td, byPx(e, td, 8.4f, 9.5f, 3.5f)), in = model(e, td, ribs != null ? ribs : byPx(e, td, 4.6f, 7.0f, -11.0f));
                Vector3f to = fist <= 0 ? new Vector3f(rest).lerp(cocked, -fist) : new Vector3f(hs < FIST ? cocked : rest).lerp(in, fist);
                if (fist < 0 && hs > FIST * 0.5f) to = new Vector3f(cocked).lerp(in, (fist + 1) / 2);
                else if (fist > 0 && hs < FIST) to = new Vector3f(cocked).lerp(in, (fist + 1) / 2);
                if (ow > 0) to.lerp(model(e, td, byPx(e, td, 3.4f, 9.5f, -3.2f)), ow);
                handTo(out, false, to, new Vector3f(1, 0.3f, 0.7f));
            } else {
                // Their head in your right hand. A slam: up on the toes lifting them overhead, then the
                // whole body brought down after them, knees bending into it. A throw wound up: turned
                // away, the arm back; let go, it whips through.
                float lift = kind == 2 && hs < SLAM_UP ? smooth(hs / SLAM_UP) : 0;
                float down = kind == 2 && hs >= SLAM_UP && hs < SLAM_END ? (hs < SLAM_DOWN ? smooth((hs - SLAM_UP) / (SLAM_DOWN - SLAM_UP)) : 1 - smooth((hs - SLAM_TAKE) / (SLAM_END - SLAM_TAKE))) : 0; // (stays down over them till it's got them again)
                boolean aim = AIMS.containsKey(id);
                float thrown = kind == 3 && hs < 0.5f ? 1 - smooth((hs - 0.12f) / 0.38f) : 0, whip = smooth(hs / 0.13f);
                // Running with them, the legs and the free arm keep the run; only a slam, a throw's wind-up or its
                // follow-through takes the body over.
                float busy = Math.max(Math.max(lift, down), Math.max(aim ? 1 : 0, thrown));
                out.set(Bone.CHEST, out.get(Bone.CHEST, Pose.PITCH) * (1 - busy) + (10 - 26 * lift + 48 * down + (thrown > 0 ? -10 + 34 * whip : 0)) * busy,
                    out.get(Bone.CHEST, Pose.YAW) * (1 - busy) + ((aim ? 22 : 0) + (thrown > 0 ? 40 - 82 * whip : 0)) * busy, out.get(Bone.CHEST, Pose.ROLL) - 6);
                if (lift > 0) { // under the weight, legs driving it up
                    out.set(Bone.RIGHT_LEG, MathHelper.lerp(lift, out.get(Bone.RIGHT_LEG, Pose.PITCH), 14), 0, 5).set(Bone.LEFT_LEG, MathHelper.lerp(lift, out.get(Bone.LEFT_LEG, Pose.PITCH), -16), 0, -5);
                }
                if (down > 0 || thrown > 0) {
                    // Stepped right into it: the front leg bent deep under the chest, the back one long behind.
                    float in = Math.max(down, 0.75f * thrown * whip);
                    out.offset[1] += 5f * in;
                    out.set(Bone.RIGHT_LEG, MathHelper.lerp(in, out.get(Bone.RIGHT_LEG, Pose.PITCH), 34), 0, 4).set(Bone.RIGHT_SHIN, MathHelper.lerp(in, out.get(Bone.RIGHT_SHIN, Pose.PITCH), 34), 0, 0);
                    out.set(Bone.LEFT_LEG, MathHelper.lerp(in, out.get(Bone.LEFT_LEG, Pose.PITCH), -66), 0, -4).set(Bone.LEFT_SHIN, MathHelper.lerp(in, out.get(Bone.LEFT_SHIN, Pose.PITCH), 72), 0, 0);
                }
                out.set(Bone.RIGHT_ARM, 10, 0, 20).set(Bone.RIGHT_FOREARM, 20, 0, 0);
                if (thrown > 0) {
                    // The throw's follow-through: the arm whipped round and out in front.
                    out.set(Bone.RIGHT_ARM, MathHelper.lerp(thrown, 10, -165 + 95 * whip), -28 * whip * thrown, 10).set(Bone.RIGHT_FOREARM, 34 - 26 * whip, 0, 0);
                    out.set(Bone.LEFT_ARM, 38 * thrown * whip, 0, -28 * thrown).set(Bone.LEFT_FOREARM, 40 * thrown, 0, 0);
                } else {
                    Vector3f grip = model(e, td, hand(e, td));
                    handTo(out, true, grip, new Vector3f(-1, 0.4f, 0.5f));
                    // Overhead and down, both hands on them.
                    if (lift + down > 0.05f) handTo(out, false, new Vector3f(grip).add(3.5f, 1, 0), new Vector3f(1, 0.4f, 0.5f));
                }
            }
            return mine.phase == Grapple.CHOKE ? 1 : 2;
        }
        Hold h = HOLDS.get(byId);
        if (h == null || h.phase != Grapple.CHOKE) return -1; // a drag: the ragdoll does it
        // Choked: hauled back against the holder's chest by the neck, leaning back off their own feet, both
        // hands clawing at the arm round the throat; the heels drag out in front along the ground, and the
        // legs flop about as they're pulled along.
        Entity holder = mc.world == null ? null : mc.world.getEntityById(byId);
        if (!(holder instanceof LivingEntity hl)) return 0;
        float vy = MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw);
        // Their head clear in front of the holder's, their throat in the holder's arm.
        final float LEAN = 22;
        Vec3d at = e.getLerpedPos(td), want = by(hl, td, 0, 0, 1.15);
        Vector3f a = Animator.toModel(want, at, vy), b = Animator.toModel(at, at, vy);
        out.offset[0] = a.x - b.x;
        out.offset[1] = a.y - b.y;
        out.offset[2] = a.z - b.z;
        // What's done to them, and what they do about it.
        int theirs = HIT_KIND.getOrDefault(byId, 0);
        float ribs = theirs == Grapple.CHOKE ? felt(since(HITS, byId) - FIST) : 0, thigh = theirs == Grapple.KNEE ? felt(since(HITS, byId) - FIST) : 0;
        float es = since(HITS, id), elbow = HIT_KIND.getOrDefault(id, 0) == Grapple.ELBOW ? dig(es, ELBOW) : 0;
        long[] tug = TUGS.get(id);
        float pull = tug == null ? 0 : felt((Clock.now() - tug[0]) / 1e9f) * tug[1], pulling = Math.abs(pull);
        out.offset[1] += 1.6f * thigh + 0.6f * ribs;
        out.set(Bone.ROOT, -LEAN + 7 * ribs + 5 * pulling, MathHelper.wrapDegrees(face(hl, td) - vy) + 7 * pull, 5 * pull);
        // (A fist in the ribs folds them over that side; an elbow back is the whole of the shoulders turned with it.)
        out.set(Bone.CHEST, -4 + 17 * ribs + 9 * pulling, (elbow < 0 ? 15 : 27) * -elbow + 10 * ribs + 11 * pull, -11 * ribs + 6 * pull);
        out.set(Bone.HEAD, 12 + 10 * ribs - 14 * thigh + 6 * pulling, 0, 8 * ribs - 7 * pull);
        // Pulled along: the faster, the more the legs flop (knees buckling, feet scuffing side to side).
        double sp = Math.min(1, new Vec3d(hl.getX() - hl.prevX, 0, hl.getZ() - hl.prevZ).length() * 5);
        float f = (float) sp;
        float a1 = MathHelper.sin(t * 7.3f) * (3 + 14 * f), a2 = MathHelper.sin(t * 6.1f + 1.7f) * (3 + 14 * f);
        float r1 = MathHelper.sin(t * 4.7f + 0.6f) * (2 + 9 * f), r2 = MathHelper.sin(t * 5.3f + 2.2f) * (2 + 9 * f);
        // Legs out in front (the body leans back over them), heels on the ground.
        out.set(Bone.RIGHT_LEG, -LEAN * 0.25f + a1, 0, 5 + r1).set(Bone.RIGHT_SHIN, 8 + Math.abs(a1) * 0.8f, 0, 0);
        out.set(Bone.LEFT_LEG, -LEAN * 0.25f + a2, 0, -5 + r2).set(Bone.LEFT_SHIN, 10 + Math.abs(a2) * 0.8f, 0, 0);
        out.set(Bone.RIGHT_ARM, -120, -15, 10).set(Bone.RIGHT_FOREARM, 90, 0, 0);
        out.set(Bone.LEFT_ARM, -120, 15, -10).set(Bone.LEFT_FOREARM, 90, 0, 0);
        // Their forearm across the throat, where these hands claw at it.
        float claw = MathHelper.sin(t * 9) * 0.8f;
        // On the arm itself, wherever it is, hauling it down when they pull.
        double haul = -0.07 * pulling + claw * 0.012;
        Vec3d r = between(byId, Ragdoll.RE, Ragdoll.RH, 0.35, hl, td, 0, haul, 0.12), l = between(byId, Ragdoll.RE, Ragdoll.RH, 0.8, hl, td, 0, haul, 0.12);
        Vector3f onR = model(e, td, r != null ? r : byPx(hl, td, -1.5f, 1.2f, -11.0f)), onL = model(e, td, l != null ? l : byPx(hl, td, 1.8f, 0.8f, -11.0f));
        handTo(out, true, onR, new Vector3f(-1, 0.6f, 0));
        handTo(out, false, onL, new Vector3f(1, 0.6f, 0));
        if (elbow != 0) {
            Fluid.striking(id, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, es, ELBOW);
            // The right arm comes off it: out in front, then the elbow driven straight back past the hip into them.
            float k = es < ELBOW * 0.5f ? smooth(es / (ELBOW * 0.5f)) : es < ELBOW + 0.06f ? 1 : 1 - smooth((es - ELBOW - 0.06f) / 0.24f), back = es < ELBOW ? (elbow + 1) / 2 : 1;
            if (es < ELBOW * 0.5f) back = 0;
            Fluid.toward(out, Bone.RIGHT_ARM, k, MathHelper.lerp(back, -72, 62), 0, MathHelper.lerp(back, 4, 14));
            Fluid.toward(out, Bone.RIGHT_FOREARM, k, MathHelper.lerp(back, 30, 112), 0, 0);
        }
        if (thigh > 0) { // that leg gone from under them
            out.set(Bone.LEFT_LEG, Pose.PITCH, out.get(Bone.LEFT_LEG, Pose.PITCH) - 34 * thigh);
            out.set(Bone.LEFT_SHIN, Pose.PITCH, out.get(Bone.LEFT_SHIN, Pose.PITCH) + 58 * thigh);
        }
        out.headFollow = 0;
        out.gait = false;
        return 3;
    }

    // ---- the bar ----

    static void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.player == null || !involved()) return;
        var tr = mc.textRenderer;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight(), bw = 150, x = w / 2 - bw / 2, y = (int) (h * 0.68f);
        boolean me = held();
        if (holding() && aiming) {
            // The throw winding: how hard it'll go.
            float k = charge();
            Ui.text(c, tr, charging ? "THROW" : "THROW  ·  HOLD LEFT CLICK", x, y + 12, 0.6f, 0xFFF0E9DC);
            c.fill(x, y + 21, x + bw, y + 24, 0x9A0E0F11);
            c.fill(x, y + 21, x + (int) (bw * k), y + 24, k >= 1 ? 0xFFD9472B : 0xFFF0E9DC);
        }
        if (phase == Grapple.DRAG && holding()) {
            Ui.text(c, tr, "DRAG", x, y - 9, 0.6f, 0xFFE0A64A);
            c.fill(x, y, x + bw, y + 4, 0x9A0E0F11);
            c.fill(x, y, x + (int) (bw * drag), y + 4, 0xFFE0A64A);
            Ui.text(c, tr, "SLAMS " + (2 - slams), x + bw - 40, y - 9, 0.6f, 0xFFF0E9DC);
            return;
        }
        float hurt = MathHelper.clamp(1 - (Clock.now() - hurtAt) / 1e9f / 0.4f, 0, 1);
        String label = me ? "BREAK FREE" : "THEIR GRIP";
        Ui.text(c, tr, label, x, y - 9, 0.6f, me ? 0xFFF0E9DC : 0xFFA79F8E);
        c.fill(x - 1, y - 1, x + bw + 1, y + 6, 0xAA0E0F11);
        int col = gripShown < Grapple.SUBMIT ? 0xFFD9472B : 0xFFF0E9DC;
        c.fill(x, y, x + (int) (bw * gripShown), y + 5, col);
        if (hurt > 0) c.fill(x, y, x + (int) (bw * gripShown), y + 5, Ui.alpha(0xD9472B, 0.8f * hurt));
        // The line it has to stay above.
        int sx = x + (int) (bw * Grapple.SUBMIT);
        c.fill(sx, y - 2, sx + 1, y + 7, 0xFFE0A64A);
        if (!me && gripShown < Grapple.SUBMIT) Ui.text(c, tr, "G", sx + 4, y + 8, 0.6f, 0xFFE0A64A);
        // The ways out, under your bar.
        if (me) Ui.text(c, tr, "CLICK  struggle   ·   GUARD  elbow   ·   DODGE  slip" + (gripShown >= 0.5f ? " (now!)" : ""), x, y + 9, 0.5f, gripShown >= 0.5f ? 0xFFE0A64A : 0xFFA79F8E);
    }
}
