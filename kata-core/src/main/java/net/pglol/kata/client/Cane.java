package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * A long weapon and the ground. Walking with a staff or a spear, the foot of it's put down as the left foot is, stays where it was put
 * while they go by it, and is picked up and swung on to the next (stood still, it rests there). And nothing long that's only being carried
 * ever goes through the floor: the end of it's tipped up as far as it has to be. Lengths are the model's pixels, y down.
 */
final class Cane {
    /** How much of the stride (both feet) it's down for, at most; and how far they can go by it meanwhile. */
    private static final float DOWN = 0.56f, BY = 21;
    /** How far up from its foot the hand has hold of it, whatever it is; how far the arm goes; and how much of the way by is ahead of its place. */
    private static final float HELD = 15.6f, ARM = 9.9f, FORE = 0.36f;
    /** Where it's stood, beside them and a little ahead. */
    private static final float SIDE = -8.2f, AHEAD = -5.4f;

    /** How much it's a cane now, and how far it's tipped up off the ground (radians). */
    float w, tip;
    /** Where the foot of it is this frame, and how much of it there is under the hand. */
    final Vector3f foot = new Vector3f();
    float under;
    private final Vector3f from = new Vector3f();
    private Vec3d at;
    private boolean down;
    private float swung, far, phase, rate, off;
    private long last;

    /**
     * Where the hand goes for it, in the chest's frame (easy: where it'd be otherwise). k: how much they're just walking about with it.
     */
    Vector3f hand(LivingEntity e, float td, Pose out, ItemStack s, float k, Vector3f easy) {
        long now = Clock.now();
        float dt = last == 0 ? 0 : MathHelper.clamp((now - last) / 1e9f, 0, 0.1f);
        boolean fresh = last == 0 || (now - last) / 1e9f > 0.3f;
        last = now;
        boolean on = k > 0.5f && stood(e);
        w += ((on ? 1 : 0) - w) * (fresh ? 1 : 1 - (float) Math.exp(-dt * (on ? 9 : 16)));
        under = -ends(s)[0];
        if (w < 0.01f || under < 6) {
            w = 0;
            down = false;
            at = null;
            return easy;
        }
        Vec3d pos = e.getLerpedPos(td);
        float yaw = MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw), step = e instanceof PlayerEntity p ? Steps.offset(p, td) * Animator.PX : 0;
        // Where in the stride they are, and how long one takes (the left foot comes down at a whole turn).
        float ph = Cadence.phase(e, td) / (MathHelper.PI * 2);
        if (dt > 0) rate += (MathHelper.clamp((ph - phase) / dt, 0, 4) - rate) * Math.min(1, dt * 10);
        phase = ph;
        float q = ph - MathHelper.floor(ph);
        Vec3d go = new Vec3d(e.getX() - e.prevX, 0, e.getZ() - e.prevZ).multiply(20);
        boolean walking = go.length() > 0.7 && rate > 0.25f;
        pace += ((walking ? 1 : 0) - pace) * Math.min(1, dt * 7);
        float speed = (float) go.length() * Animator.PX, share = walking ? Math.min(DOWN, BY * rate / speed) : DOWN;
        // Where it'd be put down next: as far out ahead of its place as it'll be left behind it.
        Vector3f stand = new Vector3f(SIDE, 24, AHEAD), to = new Vector3f(stand);
        if (walking) {
            Vector3f way = Animator.toModel(pos.add(go), pos, yaw).sub(Animator.toModel(pos, pos, yaw)).mul(share / rate * FORE);
            way.y = 0;
            if (way.length() > BY * FORE) way.normalize(BY * FORE);
            to.add(way);
        }
        if (at == null) {
            at = pos;
            down = false;
            swung = 0;
            from.set(stand).sub(0, 2, 0);
        }
        if (down) {
            foot.set(Animator.toModel(at, pos, yaw));
            far = MathHelper.sqrt((foot.x - stand.x) * (foot.x - stand.x) + (foot.z - stand.z) * (foot.z - stand.z));
            off = walking || far < 2 ? 0 : off + dt; // (stopped with it left behind, or turned away from it: brought back beside them)
            if (walking && q > share && q < 0.93f || off > 0.15f || far > 16 || Math.abs(foot.y - step - 24) > 11) {
                down = false;
                swung = off = 0;
                from.set(foot);
            }
        }
        if (!down) {
            float left = walking ? Math.max(q > share ? (1 - q) / rate : 0, 0.17f * (1 - swung)) : 0.26f * (1 - swung); // (never snatched forward)
            swung = Math.min(1, swung + (1 - swung) * Math.min(1, dt / Math.max(left, 1e-3f)));
            if (swung > 0.985f) swung = 1;
            float x = swung * swung * (3 - 2 * swung);
            foot.set(from).lerp(to, x);
            Vec3d over = Ragdoll.toWorld(foot, pos, yaw);
            double g = ground(e, over, pos.y);
            float floor = Double.isNaN(g) ? 24 : Animator.toModel(new Vec3d(over.x, g, over.z), pos, yaw).y;
            foot.y = Math.min(MathHelper.lerp(x, from.y, floor) - 2.6f * MathHelper.sin(x * MathHelper.PI), floor);
            if (swung >= 1) {
                down = true;
                foot.y = floor;
                at = Ragdoll.toWorld(foot, pos, yaw);
                if (!Double.isNaN(g) && w > 0.6f) tap(e, at, walking ? 1 : 0.6f);
            }
        }
        // The hand has one place on it and keeps it: so far up from the foot, and no further from the shoulder than the arm goes.
        Matrix4f frame = Animator.armFrame(out);
        Vector3f h = frame.transformPosition(new Vector3f(easy)), arm = frame.transformPosition(new Vector3f(-5, 2, 0)), stood = new Vector3f(foot).sub(0, step, 0);
        float lean = (foot.z - stand.z) * 0.45f, side = h.x + MathHelper.clamp((foot.x - stand.x) * 0.25f, -1.5f, 1.5f);
        h.z += MathHelper.clamp(lean, -2.6f, 5) - 0.8f * pace;
        for (int i = 0; i < 7; i++) {
            h.x = side;
            Vector3f r = new Vector3f(h).sub(arm);
            if (r.length() > ARM) h.set(arm).add(r.normalize(ARM));
            h.sub(stood);
            if (h.y > -4) h.y = -4;
            h.normalize(Math.min(HELD, under)).add(stood);
        }
        return new Vector3f(easy).lerp(frame.invert().transformPosition(h), w);
    }

    /** Held here (blocks, the model's), turned so: stood on its foot, and always had hold of in the same place. */
    void stand(Vector3f pos, Quaternionf turn, Quaternionf upright) {
        if (w < 0.01f) return;
        turn.slerp(upright, w);
        pos.add(up(pos).mul(Math.max(0, under - HELD) * w / 16));
    }

    /** Which way it goes up from its foot to a hand here. */
    Vector3f up(Vector3f pos) {
        return new Vector3f(pos).mul(16).sub(foot).normalize();
    }

    /** Neither end of it through the floor: turned about the hand, as far as it has to be. */
    void clear(LivingEntity e, float td, Matrix4f held, float scale, ItemStack s) {
        long now = Clock.now();
        Vector3f pos = held.getTranslation(new Vector3f()).mul(16), up = held.transformDirection(new Vector3f(0, 1, 0)).normalize(), axis = null;
        float want = 0;
        if (e.isOnGround() && !e.hasVehicle() && !e.isSleeping() && Ragdoll.of(e) == null) {
            Vec3d is = e.getLerpedPos(td);
            float yaw = MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw);
            float[] n = ends(s);
            for (float end : n) {
                float len = Math.abs(end) * scale;
                Vector3f d = new Vector3f(up).mul(Math.signum(end)), p = new Vector3f(d).mul(len).add(pos);
                if (len < 5 || p.y < 15) continue;
                Vec3d in = Ragdoll.toWorld(p, is, yaw);
                double g = ground(e, in, is.y);
                if (Double.isNaN(g)) continue;
                float floor = Animator.toModel(new Vec3d(in.x, g, in.z), is, yaw).y - 0.25f;
                if (p.y <= floor || pos.y >= floor) continue;
                float a = (float) (Math.asin(MathHelper.clamp(d.y, -1, 1)) - Math.asin(MathHelper.clamp((floor - pos.y) / len, -1, 1)));
                Vector3f flat = new Vector3f(d.x, 0, d.z);
                if (flat.lengthSquared() < 1e-4f) flat.set(0, 0, -1); // (straight down: out in front)
                if (a > want) {
                    want = a;
                    axis = new Vector3f(d).cross(flat.normalize()).normalize();
                }
            }
        }
        float dt = MathHelper.clamp((now - cleared) / 1e9f, 0, 0.1f);
        cleared = now;
        tip = want > tip ? Math.min(want, tip + dt * 9) : tip + (want - tip) * (1 - (float) Math.exp(-dt * 10));
        if (axis != null && axis.isFinite()) about.set(axis);
        if (tip < 1e-3f || about.lengthSquared() < 0.5f) return;
        Quaternionf t = new Quaternionf().rotationAxis(tip, about);
        Matrix4f m = new Matrix4f().translate(pos.x / 16, pos.y / 16, pos.z / 16).rotate(t).translate(-pos.x / 16, -pos.y / 16, -pos.z / 16);
        held.set(m.mul(held));
    }

    private long cleared;
    /** How much they're walking, and not stood with it. */
    private float pace;
    private final Vector3f about = new Vector3f();

    private static boolean stood(LivingEntity e) {
        return e.isOnGround() && !e.hasVehicle() && !e.isSwimming() && !e.isTouchingWater() && !e.isClimbing() && !e.isSleeping() && Ragdoll.of(e) == null
            && !(e instanceof PlayerEntity p && (Parkour.view(p).mode() != Parkour.Mode.NONE || Rigging.of(p) != Rigging.Mode.NONE));
    }

    private static double ground(LivingEntity e, Vec3d at, double feet) {
        return Animator.groundAt(e.getWorld(), at.x, at.z, feet + 0.62, feet - 0.8);
    }

    /** It coming down: a small knock, and what it's come down on. */
    private static void tap(LivingEntity e, Vec3d at, float k) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (e.isInvisible() || e.isSneaking() || mc.player == null || mc.player.squaredDistanceTo(at) > 14 * 14) return;
        var on = e.getWorld().getBlockState(BlockPos.ofFloored(at.x, at.y - 0.1, at.z));
        Random r = e.getRandom();
        if (!on.isAir()) e.getWorld().playSound(at.x, at.y, at.z, on.getSoundGroup().getHitSound(), SoundCategory.PLAYERS, 0.09f * k, 1.25f + 0.1f * r.nextFloat(), false);
        e.getWorld().playSound(at.x, at.y, at.z, net.minecraft.sound.SoundEvents.BLOCK_WOOD_HIT, SoundCategory.PLAYERS, 0.07f * k, 1.45f + 0.12f * r.nextFloat(), false);
    }

    private static final Map<Item, float[]> ENDS = new HashMap<>();
    private static BakedModel of;

    /** How far the model of it goes under the grip (less than 0) and over it, as it's drawn in a hand. */
    private static float[] ends(ItemStack s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        BakedModel none = mc.getBakedModelManager().getMissingModel();
        if (of != none) { // (the resources have been read again)
            ENDS.clear();
            of = none;
        }
        float[] raw = ENDS.computeIfAbsent(s.getItem(), i -> {
            float[] n = {8, 8};
            BakedModel m = mc.getItemRenderer().getModel(s, null, null, 0);
            Random r = Random.create(0);
            for (int f = -1; f < 6; f++) for (var quad : m.getQuads(null, f < 0 ? null : Direction.byId(f), r)) {
                int[] v = quad.getVertexData();
                for (int c = 0; c < 4; c++) {
                    float y = Float.intBitsToFloat(v[c * v.length / 4 + 1]) * 16;
                    n[0] = Math.min(n[0], y);
                    n[1] = Math.max(n[1], y);
                }
            }
            n[0] -= 8;
            n[1] -= 8;
            return n;
        });
        var w = net.pglol.kata.api.Arms.of(s);
        float k = w == null ? 1 : w.scale() * w.hold().scale();
        return new float[] {raw[0] * k, raw[1] * k};
    }
}
