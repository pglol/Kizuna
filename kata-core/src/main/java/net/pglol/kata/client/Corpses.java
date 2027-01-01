package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Dummy;
import net.pglol.kata.rig.Pose;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Deaths that look like deaths: no red flash, no tipping over sideways. The moment a fighter (a player or an
 * NPC) dies, the one who died is hidden and a body is left in their place, limp from the pose they were in,
 * carried on by the blow that killed them (a ragdoll, never getting up). It lies where it falls a while,
 * then fades away into the ground in a drift of ash. Every screen does the same from the same moment and the
 * same blow, so everyone sees much the same fall.
 */
public final class Corpses {
    private Corpses() {}

    /** How long a body lies (s), and how long its fade takes at the end. */
    static final float LIE = 14, FADE = 3;
    /** A player's lies there for as long as they've not got up (nobody knows when, out of sight: so long at most), and this long after. */
    private static final float WAITING = 120, UP = 5;

    private static final class Body {
        final Entity e;
        final long born = Clock.now();
        long last = Clock.now();
        /** Who died; where the body's points are told about (the same for every screen); whether this game is
         *  the one that tells (the one who died, or who killed a fighter), and what it last heard if not. */
        int dead;
        Vec3d anchor = Vec3d.ZERO;
        boolean owner;
        short[] heard;
        long heardAt;
        Vec3d heardAnchor;
        int sendTicks;
        /** How long it's to lie, all told (s). */
        float lie = LIE;
        boolean player;
        Body(Entity e) {
            this.e = e;
        }
    }

    /** A body's points told before this screen had made the body (dead id -> {anchor, points}). */
    private static final Map<Integer, Object[]> EARLY = new HashMap<>();

    /** Another game's word on where a dead body lies and how. */
    static void heard(int dead, Vec3d anchor, short[] pts) {
        for (Body b : BODIES.values()) {
            if (b.dead != dead || b.owner) continue;
            b.heard = pts;
            b.heardAnchor = anchor;
            b.heardAt = Clock.now();
            return;
        }
        EARLY.put(dead, new Object[] {anchor, pts, Clock.now()});
        if (EARLY.size() > 32) EARLY.clear();
    }

    private static final Map<Integer, Body> BODIES = new HashMap<>();
    /** The ones who died, hidden (their bodies stand in for them) until they're gone or back. */
    private static final Set<Integer> HIDDEN = new HashSet<>();
    private static int nextId = -1_000_000;

    /** Whose body that is, if its fall is worked out here (0: it isn't). */
    static int mine(int id) {
        Body b = BODIES.get(id);
        return b != null && b.owner ? b.dead : 0;
    }

    public static boolean is(int id) {
        return BODIES.containsKey(id);
    }

    public static boolean hidden(int id) {
        return HIDDEN.contains(id);
    }

    static void forget() {
        for (Body b : BODIES.values()) if (!b.e.isRemoved()) b.e.discard();
        BODIES.clear();
        HIDDEN.clear();
        EARLY.clear();
    }

    /** Every tick: a body for each fighter who's just died; the old ones fade and go. */
    static void tick(MinecraftClient mc) {
        ClientWorld w = mc.world;
        if (w == null) {
            BODIES.clear();
            HIDDEN.clear();
            return;
        }
        // (Listed first, bodied after: a body added to the world while its list is being walked can turn the walk
        // round on itself for good, and the game with it.)
        java.util.List<LivingEntity> fallen = new java.util.ArrayList<>();
        for (Entity e : w.getEntities()) {
            if (!(e instanceof AbstractClientPlayerEntity || e instanceof Dummy) || is(e.getId())) continue;
            LivingEntity l = (LivingEntity) e;
            if (l.isAlive()) {
                HIDDEN.remove(e.getId()); // back (a respawn): seen again
                continue;
            }
            if (HIDDEN.contains(e.getId()) || l.deathTime > 3) continue;
            fallen.add(l);
        }
        for (LivingEntity l : fallen) spawn(w, l);
        long now = Clock.now();
        for (Iterator<Map.Entry<Integer, Body>> it = BODIES.entrySet().iterator(); it.hasNext(); ) {
            Body b = it.next().getValue();
            float age = (now - b.born) / 1e9f;
            Ragdoll r = b.e instanceof LivingEntity le ? Ragdoll.of(le) : null;
            if (b.player && w.getEntityById(b.dead) instanceof LivingEntity back && back.isAlive()) { // (they're up again, somewhere)
                b.player = false;
                b.lie = Math.min(b.lie, Math.max(LIE, age + UP));
            }
            // Its time: it comes apart, pixel by pixel, into embers and ash (see Dissolve), and is gone.
            if (age > b.lie && r != null && !b.e.isRemoved() && b.e instanceof LivingEntity le) {
                if (!Dissolve.gone(le, 1.7f)) continue;
                Ragdoll.stop(le);
                w.removeEntity(b.e.getId(), Entity.RemovalReason.DISCARDED);
                it.remove();
                continue;
            }
            if (age > b.lie + FADE || r == null || b.e.isRemoved()) {
                if (r != null) Ragdoll.stop((LivingEntity) b.e);
                if (!b.e.isRemoved()) w.removeEntity(b.e.getId(), Entity.RemovalReason.DISCARDED);
                it.remove();
                continue;
            }
            if (r != null && age < b.lie && Clock.now() - b.last > 90_000_000L) {
                advance(b, r, (LivingEntity) b.e, age, MathHelper.clamp((Clock.now() - b.last) / 1e9f, 0, 0.1f));
                b.last = Clock.now();
            }
            // The one game that owns this body tells the rest where it is, until it's come to rest.
            if (b.owner && r != null && ++b.sendTicks % 2 == 0 && age < 8 && !r.frozen()
                && net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(net.pglol.kata.KataNet.Corpse.ID))
                net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new net.pglol.kata.KataNet.Corpse(b.dead, b.anchor.x, b.anchor.y, b.anchor.z, r.pack(b.anchor)));
            if (b.owner && r != null && r.frozen() && b.sendTicks >= 0) {
                b.sendTicks = -1000; // (once more, at rest: the last word on it)
                if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(net.pglol.kata.KataNet.Corpse.ID))
                    net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new net.pglol.kata.KataNet.Corpse(b.dead, b.anchor.x, b.anchor.y, b.anchor.z, r.pack(b.anchor)));
            }
            // Keep the body's entity with the body (light, sound and culling go by it).
            Vec3d pel = r.pelvis();
            b.e.setPosition(pel.x, pel.y - 0.7, pel.z);
            // The fade: it settles down into the ground, a drift of ash and dust lifting off it.
            if (age > b.lie) {
                float f = (age - b.lie) / FADE;
                if (w.random.nextFloat() < 0.6f) {
                    Vec3d at = pel.add((w.random.nextDouble() - 0.5) * 0.9, (w.random.nextDouble() - 0.3) * 0.3, (w.random.nextDouble() - 0.5) * 0.9);
                    w.addParticle(w.random.nextBoolean() ? net.pglol.kata.KataFx.FLAKE : net.pglol.kata.KataFx.FLAKE, at.x, at.y, at.z, 0, 0.02 + 0.03 * f, 0);
                    if (w.random.nextFloat() < 0.15f) w.addParticle(net.pglol.kata.KataFx.WISP, at.x, at.y, at.z, 0, 0.01, 0);
                }
            }
        }
        if (BODIES.size() > 16) { // (a battlefield: the oldest go first)
            Body oldest = null;
            for (Body b : BODIES.values()) if (oldest == null || b.born < oldest.born) oldest = b;
            if (oldest != null) {
                if (oldest.e instanceof LivingEntity le) {
                    Dissolve.depart(le, 1, 2.0f);
                    Ragdoll.stop(le);
                }
                w.removeEntity(oldest.e.getId(), Entity.RemovalReason.DISCARDED);
                BODIES.remove(oldest.e.getId());
            }
        }
    }

    /** The body left by one who's just died: dressed as they were, limp from their last pose, flung by the blow. */
    private static void spawn(ClientWorld w, LivingEntity dead) {
        float by = dead.bodyYaw;
        Pose last = dead instanceof AbstractClientPlayerEntity p ? Animator.pose(p, 1) : DummyAnim.current((Dummy) dead, 1);
        LivingEntity body;
        if (dead instanceof AbstractClientPlayerEntity p) {
            // A body of its own (its own id), not a second you: the world doesn't take it for the living
            // player (no name over it, not someone near you to add), dressed in their skin.
            com.mojang.authlib.GameProfile gp = new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), p.getGameProfile().getName());
            net.minecraft.client.util.SkinTextures skin = p.getSkinTextures();
            body = new OtherClientPlayerEntity(w, gp) {
                @Override
                public net.minecraft.client.util.SkinTextures getSkinTextures() {
                    return skin;
                }
            };
        } else {
            Dummy d = new Dummy(net.pglol.kata.KataEntities.DUMMY, w);
            if (dead.hasCustomName()) d.setCustomName(dead.getCustomName());
            d.setLook(((Dummy) dead).look());
            d.setSize(dead.getScale());
            body = d;
        }
        for (EquipmentSlot s : EquipmentSlot.values()) body.equipStack(s, dead.getEquippedStack(s).copy());
        body.setId(nextId--);
        net.pglol.kata.api.client.Dress.lay(body.getId(), net.pglol.kata.api.client.Dress.of(dead));
        body.refreshPositionAndAngles(dead.getX(), dead.getY(), dead.getZ(), dead.getYaw(), dead.getPitch());
        body.setBodyYaw(by);
        body.prevBodyYaw = by;
        body.setHeadYaw(dead.getHeadYaw());
        body.setNoGravity(true);
        w.addEntity(body);
        Body nb = new Body(body);
        nb.dead = dead.getId();
        if (dead instanceof AbstractClientPlayerEntity) {
            nb.player = true;
            nb.lie = WAITING;
        }
        nb.anchor = dead.getPos();
        MinecraftClient mc = MinecraftClient.getInstance();
        nb.owner = dead == mc.player || (dead instanceof Dummy f && f.fallOf() != 0 ? mc.player != null && f.fallOf() == mc.player.getId() : Fight.killedByMe(dead.getId()));
        Object[] early = EARLY.remove(dead.getId());
        if (early != null && !nb.owner) {
            nb.heardAnchor = (Vec3d) early[0];
            nb.heard = (short[]) early[1];
            nb.heardAt = (long) early[2];
        }
        BODIES.put(body.getId(), nb);
        HIDDEN.add(dead.getId());
        // Limp from the last pose, carried on by the blow (its speed, a little more: a body that dies falls hard).
        Vec3d v = dead.getVelocity();
        Vec3d fling = new Vec3d(v.x, Math.max(v.y, 0) + 0.05, v.z).multiply(20 * 1.15);
        Ragdoll limp = null;
        Vec3d sent = Finish.fling(dead.getId()); // (finished: the way that blow sends them, whenever the word of it gets here)
        if (sent != null) fling = sent.multiply(20);
        else {
            // Already flying or tumbling when it died: it goes on just as it was going, and the blow on top of that.
            Ragdoll was = Ragdoll.of(dead);
            if (was != null && !was.finished()) {
                limp = was;
                Vec3d going = was.speed();
                if (going.lengthSquared() > fling.lengthSquared()) fling = going;
            }
        }
        Ragdoll.nextCombat = true;
        Ragdoll.start(body, last == null ? new Pose() : last, by, fling);
        Ragdoll r = Ragdoll.of(body);
        if (r != null) {
            if (limp != null) r.from(limp);
            r.followsOwner = true; // never gets up: only its own physics, until it fades
            r.layOut();
        }
        Ragdoll.stop(dead);
    }

    // ---- the one who died, looking on

    private static Vec3d eye;
    private static float round, drift, tilt;
    private static double lens;
    private static long watched;

    private static double open(MinecraftClient mc, Vec3d out, double want) {
        var hit = mc.world.raycast(new net.minecraft.world.RaycastContext(eye, eye.add(out.multiply(want + 0.3)), net.minecraft.world.RaycastContext.ShapeType.VISUAL, net.minecraft.world.RaycastContext.FluidHandling.NONE, mc.player));
        return hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS ? want : Math.max(0.6, hit.getPos().distanceTo(eye) - 0.3);
    }

    /** Dead: the view goes with your body, from outside and slowly round it, till you're up again. */
    static KataCam.Cam camera(KataCam.Cam was, float dt) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Body mine = null;
        if (mc.player != null && !mc.player.isAlive()) for (Body b : BODIES.values()) if (b.dead == mc.player.getId()) mine = b;
        Ragdoll r = mine != null && mine.e instanceof LivingEntity l ? Ragdoll.of(l) : null;
        if (r == null) {
            eye = null;
            return was;
        }
        Vec3d at = r.pelvis().add(0, 0.25, 0);
        if (eye == null) {
            eye = at;
            var c = mc.gameRenderer.getCamera();
            Vec3d from = c.getPos().subtract(at);
            round = from.horizontalLengthSquared() < 0.3 ? mc.player.getYaw() + 180 : (float) Math.toDegrees(MathHelper.atan2(-from.x, from.z));
            lens = Math.max(1.2, Math.min(4, from.length()));
            watched = Clock.now();
            drift = 0;
            tilt = 12;
        }
        eye = eye.lerp(at, 1 - Math.exp(-dt * 5));
        if (eye.squaredDistanceTo(at) > 1.44) eye = at.add(eye.subtract(at).normalize().multiply(1.2)); // (falling fast, it's still kept up with)
        float t = MathHelper.clamp((Clock.now() - watched) / 2.2e9f, 0, 1), k = t * t * (3 - 2 * t);
        // No room behind it (a corner, an alley): up over it instead, as far as it takes.
        float low = MathHelper.lerp(k, 12, 27), to = low;
        while (to < 78 && open(mc, Vec3d.fromPolar(-to, round), 3) < 2.4) to += 12;
        if (to >= 78 && open(mc, Vec3d.fromPolar(-78, round), 3) < open(mc, Vec3d.fromPolar(-low, round), 3)) to = low;
        tilt += (Math.min(78, to) - tilt) * (1 - (float) Math.exp(-dt * 4));
        Vec3d out = Vec3d.fromPolar(-tilt, round);
        double want = MathHelper.lerp(k, 3.2, 4.6);
        double ok = open(mc, out, want);
        // Something in the way: round to whichever side there's room on. Otherwise a slow drift, on the way it was going.
        if (ok < want - 0.4) {
            float pitch = -tilt;
            double left = 0, right = 0;
            for (int a = 25; a <= 100; a += 25) {
                left += open(mc, Vec3d.fromPolar(pitch, round - a), want);
                right += open(mc, Vec3d.fromPolar(pitch, round + a), want);
            }
            drift += ((right >= left ? 48 : -48) - drift) * (1 - (float) Math.exp(-dt * 4));
        } else drift += ((drift < 0 ? -5 : 5) - drift) * (1 - (float) Math.exp(-dt * 3));
        round += dt * drift;
        lens = ok < lens ? ok : lens + (ok - lens) * (1 - Math.exp(-dt * 2.5));
        Vec3d p = eye.add(out.multiply(lens));
        return new KataCam.Cam(p.x, p.y, p.z, MathHelper.wrapDegrees(round + 180), tilt);
    }

    /** The body's pose this frame: its ragdoll, stepped, sinking into the ground at the end. */
    static Pose pose(LivingEntity e, float td) {
        Body b = BODIES.get(e.getId());
        Ragdoll r = Ragdoll.of(e);
        if (b == null || r == null) return new Pose();
        long now = Clock.now();
        float dt = MathHelper.clamp((now - b.last) / 1e9f, 0, 0.1f);
        b.last = now;
        float age = (now - b.born) / 1e9f;
        if (age < b.lie) advance(b, r, e, age, dt);
        else r.sink(dt * 0.22);
        return r.pose(e, e.getLerpedPos(td), e.bodyYaw, td);
    }

    /** On by that long: as it's drawn, or, nobody looking at it here, from the tick (others may be, and this game may be the one that tells them). */
    private static void advance(Body b, Ragdoll r, LivingEntity e, float age, float dt) {
        r.step(e.getWorld(), dt);
        // Told by the body's own game: drawn towards where it has it; once it stops telling (at rest), put
        // exactly there and left (every screen the same).
        if (!b.owner && b.heard != null) {
            if (Clock.now() - b.heardAt < 600_000_000L) r.match(b.heard, b.heardAnchor, 1 - (float) Math.exp(-dt * 7)); // (eased: what it's told is already a moment old)
            else if (!r.frozen()) r.settleAs(b.heard, b.heardAnchor);
        }
        // It rolls and slides itself out; only what's left at the end of that is taken off it (no slow slide on and on).
        if (age > 0.6f && r.supported(e.getWorld())) {
            double going = r.speed().horizontalLength();
            r.damp((float) Math.pow(going > 2.2 ? 0.55 : MathHelper.lerp(going / 2.2, 0.03, 0.55), dt));
        }
    }
}
