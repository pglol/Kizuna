package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Dummy;
import net.pglol.kata.Kit;
import net.pglol.kata.KataNet;
import net.pglol.kata.api.Arms;
import net.pglol.kata.client.mixin.ModelPartAccessor;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * What somebody has on them and in their hands (the four carried: see Kit.CARRY and api.Arms): worn on the back, at the hip or tucked in
 * the belt till it's drawn; the hand going to where it is, taking hold, bringing it round; how the body has it walking about and
 * squared up; put back the same way. And seeing to a hurt: a bandage wound round whatever's broken, stood still (down on a knee for
 * a leg) or on the move.
 */
public final class Worn<T extends LivingEntity> extends FeatureRenderer<T, PlayerEntityModel<T>> {
    private static final float DEG = (float) Math.PI / 180;
    private static final int HEAL = 0, WEAPON = 1, EXTRA = 2, TOOL = 3;

    /** Somebody's, as last heard and as shown. */
    static final class Has {
        ItemStack[] four = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
        int out = -1, was = -1;
        ItemStack wasOf = ItemStack.EMPTY;
        long at, last;
        /** When it was got out of their hand, or they got it out of somebody else's. */
        long snatched;
        /** Hands free for it; squared up with it; how far round the wrist's turned. */
        float free = 1, guard, wrist;
        // the last strike with an arm
        float strike;
        boolean strikeRight;
        long strikeAt;
        // seeing to something
        int kind = -1, part;
        long wrapAt, wrapEnd;
        float wrapW;
        /** The cloth from the hand to where it goes on (the body's own space, pixels), while it's being wound. */
        Vector3f from, to;
        final long[] band = new long[5];
        // the loose end of something on a chain (in the world)
        Vec3d end, endWas;
        long swung;
    }

    private static final Map<Integer, Has> ALL = new HashMap<>();

    static Has of(int id) {
        return ALL.get(id);
    }

    static void heard(KataNet.ArmsOf m) {
        Has h = ALL.get(m.entity());
        if (h == null) {
            if (ALL.size() > 256) ALL.clear();
            ALL.put(m.entity(), h = new Has());
            h.out = m.out();
        } else if (h.out != m.out()) {
            h.was = h.out;
            h.wasOf = h.out < 0 ? ItemStack.EMPTY : h.four[h.out];
            h.out = m.out();
            h.at = Clock.now();
            var e = MinecraftClient.getInstance().world == null ? null : MinecraftClient.getInstance().world.getEntityById(m.entity());
            Arms.Weapon w = Arms.of(h.out >= 0 ? m.four().get(h.out) : h.wasOf);
            if (e != null && (h.snatched == 0 || Fight.secs(h.snatched) >= 1)) e.getWorld().playSound(e.getX(), e.getY() + 1, e.getZ(), net.minecraft.sound.SoundEvent.of(Identifier.of(w == null ? "minecraft:item.armor.equip_leather" : w.sound())),
                net.minecraft.sound.SoundCategory.PLAYERS, 0.5f, h.out >= 0 ? 1.15f : 0.9f, false);
        }
        for (int i = 0; i < 4 && i < m.four().size(); i++) h.four[i] = m.four().get(i);
        if (h.snatched != 0 && Fight.secs(h.snatched) < 1) {
            h.at = h.snatched = 0;
            h.was = -1;
            h.wasOf = ItemStack.EMPTY;
        }
    }

    /** What an NPC carries: worn till it's in a fight, out while it is. */
    private static void theirs(Dummy d) {
        Has h = ALL.get(d.getId());
        ItemStack s = d.getMainHandStack();
        if (Arms.of(s) == null) s = ItemStack.EMPTY;
        if (h == null && s.isEmpty()) return;
        int out = !s.isEmpty() && d.inFight() ? WEAPON : -1;
        if (h == null || h.out != out || !ItemStack.areItemsEqual(h.four[WEAPON], s)) heard(new KataNet.ArmsOf(d.getId(), java.util.List.of(ItemStack.EMPTY, s.copy(), ItemStack.EMPTY, ItemStack.EMPTY), out));
    }

    /** KataNet.DISARM: straight out of one hand (and into another's), nothing put away and nothing drawn. */
    static void snatched(int id, int a) {
        Has h = ALL.computeIfAbsent(id, k -> new Has());
        h.snatched = Clock.now();
        var w = MinecraftClient.getInstance().world;
        if (a < 0 && w != null && w.getEntityById(-a) instanceof LivingEntity from)
            KitClient.grabbed(id, from.getPos().add(0, from.getHeight() * 0.62, 0));
    }

    /** Seeing to something: begun, let go, done (KataNet.WRAP). */
    static void wrap(int id, int v) {
        Has h = ALL.computeIfAbsent(id, k -> new Has());
        long now = Clock.now();
        if ((v & 3) == 1) {
            h.kind = v >> 2 & 3;
            h.part = (v >> 4) - 1;
            h.wrapAt = now;
            h.wrapEnd = 0;
        } else if (h.kind >= 0) {
            if ((v & 3) == 2 && h.kind == 0 && h.part >= 0) h.band[h.part] = now + 90_000_000_000L;
            h.wrapEnd = now;
        }
        if (MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().player.getId() == id) KitClient.wrapped(v & 3);
    }

    /** How far through it you are (0..1), or -1. */
    static float wrapping(int id) {
        Has h = ALL.get(id);
        if (h == null || h.kind < 0 || h.wrapEnd != 0) return -1;
        return MathHelper.clamp(Fight.secs(h.wrapAt) * 20 / Kit.USE_TICKS[h.kind], 0, 1);
    }

    static void struck(int id, boolean right, float k) {
        Has h = ALL.get(id);
        if (h == null) return;
        h.strike = k;
        h.strikeRight = right;
        h.strikeAt = Clock.now();
    }

    static void forget() {
        ALL.clear();
    }

    // ---- where it's got to ----

    /** This moment of something coming out or going back: what's in the hand, how far it's come round from where it's worn, the hand's reach for that. */
    private record Now(int slot, ItemStack stack, float round, float reach, int reachFor, ItemStack reachOf) { }

    private static float seconds(int slot, ItemStack s) {
        Arms.Weapon w = Arms.of(s);
        return w != null ? w.seconds() : slot == TOOL ? 0.5f : 0.42f;
    }

    private static float grab(ItemStack s) {
        Arms.Weapon w = Arms.of(s);
        return w != null ? w.grab() : 0.45f;
    }

    private static Now now(Has h) {
        ItemStack in = h.out < 0 ? ItemStack.EMPTY : h.four[h.out];
        if (h.at == 0) return new Now(h.out, in, 1, 0, -1, ItemStack.EMPTY);
        float s = Fight.secs(h.at), put = h.was < 0 || h.wasOf.isEmpty() ? 0 : seconds(h.was, h.wasOf) * 0.8f;
        if (s < put) {
            float u = s / put, let = 0.6f;
            return new Now(u < let ? h.was : -1, u < let ? h.wasOf : ItemStack.EMPTY, 1 - smooth((u - 0.2f) / 0.38f), u < let ? smooth(u / (let - 0.05f)) : 1 - smooth((u - let) / (1 - let)), h.was, h.wasOf);
        }
        if (h.out < 0 || in.isEmpty()) return new Now(-1, ItemStack.EMPTY, 1, 0, -1, ItemStack.EMPTY);
        float u = (s - put) / seconds(h.out, in), g = grab(in);
        if (u >= 1) return new Now(h.out, in, 1, 0, -1, ItemStack.EMPTY);
        return new Now(u < g ? -1 : h.out, u < g ? ItemStack.EMPTY : in, smooth((u - g) / ((1 - g) * 0.8f)), u < g ? smooth(u / (g * 0.9f)) : 1 - smooth((u - g) / (1 - g)), h.out, in);
    }

    /** Where a thing's worn: a weapon's own word, a tool through the back of the belt, the rest in a pocket. */
    private static final Arms.Spot TOOL_AT = new Arms.Spot("belt", new float[] {2.6f, 9.4f, 2.8f}, new float[] {0, 0, 45}, 0.8f), POCKET = new Arms.Spot("pocket", new float[] {-4.4f, 11.2f, -0.8f}, new float[3], 1);

    private static Arms.Spot worn(int slot, ItemStack s) {
        Arms.Weapon w = Arms.of(s);
        return w != null ? w.worn() : slot == TOOL ? TOOL_AT : POCKET;
    }

    private static boolean shows(Arms.Spot s) {
        return !s.on().equals("pocket") && !s.on().equals("none");
    }

    static boolean handsFree(LivingEntity e) {
        if (!(e instanceof PlayerEntity p)) return !(e instanceof Dummy d) || d.down() <= 0 && d.splatted() <= 0;
        Parkour.Mode m = Parkour.view(p).mode();
        return Rigging.of(p) == Rigging.Mode.NONE && !net.pglol.kata.api.Seated.on(p) && switch (m) {
            case HANG, PULL, MANTLE, HOP, CORNER, RAGDOLL, FACEPLANT -> false;
            default -> true;
        };
    }

    /** It's drawn by this, not by Minecraft: anything carried, from the first of it coming out to the last of it going back. */
    static boolean draws(int id) {
        Has h = ALL.get(id);
        return h != null && (h.out >= 0 || h.at != 0 && Fight.secs(h.at) < 2 && now(h).slot >= 0);
    }

    // ---- the body ----

    private static void to(Pose out, Bone b, float w, float p, float y, float r) {
        Fluid.toward(out, b, w, p, y, r);
    }

    private static final Vector3f RIGHT = new Vector3f(-5, 2, 0), LEFT = new Vector3f(5, 2, 0);

    /** A hand to somewhere on the chest's own frame (pixels), the elbow towards `pole`. */
    private static void hand(Pose out, boolean right, Vector3f at, float w, Vector3f pole) {
        if (w > 0.005f) Animator.reach(out, right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, right ? RIGHT : LEFT, at, new Matrix4f(), w, pole);
    }

    /** Under the fight: how they have it, walking about. */
    static void carry(LivingEntity p, float td, Pose out) {
        if (p instanceof Dummy d) theirs(d);
        Has h = ALL.get(p.getId());
        if (h == null) return;
        long now = Clock.now();
        float dt = h.last == 0 ? 0 : MathHelper.clamp((now - h.last) / 1e9f, 0, 0.1f);
        h.last = now;
        h.free += ((handsFree(p) ? 1 : 0) - h.free) * (1 - (float) Math.exp(-dt * 14));
        Now n = now(h);
        Arms.Weapon w = Arms.of(n.stack);
        float k = w == null ? 0 : n.round * h.free * (1 - h.guard), t = (p.age + td) / 20f, sway = MathHelper.sin(p.limbAnimator.getPos(td) * 0.6662f) * Math.min(1, p.limbAnimator.getSpeed(td));
        float turn = 0;
        if (w != null) switch (w.stance()) {
            case "shoulder" -> { // up on the shoulder, easy
                to(out, Bone.RIGHT_ARM, 0.92f * k, -14 + 3 * sway, 4, 10);
                to(out, Bone.RIGHT_FOREARM, 0.92f * k, 112 + MathHelper.sin(t * 1.6f) * 1.5f, 0, 0);
            }
            case "staff" -> { // stood up beside them, a hand round the middle of it
                to(out, Bone.RIGHT_ARM, 0.85f * k, -30 + 7 * sway, -4, 12);
                to(out, Bone.RIGHT_FOREARM, 0.85f * k, 62, 0, 0);
                turn = 3 * sway;
            }
            case "blade" -> { // low, the point down and ahead
                to(out, Bone.RIGHT_ARM, 0.6f * k, 8 + 8 * sway, 0, 11);
                to(out, Bone.RIGHT_FOREARM, 0.6f * k, 12, 0, 0);
                turn = 44;
            }
            case "chain" -> {
                to(out, Bone.RIGHT_ARM, 0.6f * k, -6 + 14 * sway, 0, 9);
                to(out, Bone.RIGHT_FOREARM, 0.6f * k, 34, 0, 0);
                turn = 34;
            }
            case "fists" -> { }
            default -> {
                to(out, Bone.RIGHT_ARM, 0.4f * k, 2 + 14 * sway, 0, 8);
                turn = 42;
            }
        }
        // A blow with it: cocked back over the wrist, then whipped through as the arm goes out.
        float since = h.strikeAt == 0 ? 9 : Fight.secs(h.strikeAt);
        float quick = 9;
        if (w != null && since < 0.22f && h.strikeRight && !w.stance().equals("fists")) {
            turn = h.strike < 0 ? -48 * Math.min(1, -h.strike * 2.5f) : MathHelper.lerp(smooth(h.strike * 1.15f), -48, w.stance().equals("staff") ? 84 : 66);
            quick = since < 0.12f ? 60 : 9; // (kept up with the arm however few frames there are: at the hit it has to have come round)
        }
        h.wrist += (turn - h.wrist) * (1 - (float) Math.exp(-dt * quick));
    }

    /** Over it: squared up with it in both hands; the hand going for it, or putting it back; a bandage going on. */
    static void over(LivingEntity p, float td, Pose out) {
        Has h = ALL.get(p.getId());
        if (h == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Now n = now(h);
        Arms.Weapon w = Arms.of(n.stack);
        boolean striking = h.strikeAt != 0 && Fight.secs(h.strikeAt) < 0.1f;
        float want = w != null && !w.stance().equals("fists") && !striking && n.reach < 0.3f && (p instanceof PlayerEntity pl ? Fight.engagedOf(pl) : p instanceof Dummy d && d.inFight() && !d.guarding()) && handsFree(p) && h.wrapW < 0.1f && p.isOnGround() ? 1 : 0;
        float dt = Math.min(0.05f, mc.getRenderTickCounter().getLastFrameDuration() / 20f);
        h.guard += (want - h.guard) * (1 - (float) Math.exp(-dt * (striking ? 40 : 11)));
        if (h.guard < 0.004f && want == 0) h.guard = 0;
        if (w != null && h.guard > 0) {
            Vector3f[] g = guard(w.stance(), (p.age + td) / 20f);
            hand(out, true, g[0], h.guard, new Vector3f(-0.5f, 1, 0.3f));
            if (w.hands() > 1) hand(out, false, g[2], h.guard, new Vector3f(0.5f, 1, 0.3f));
        }
        if (n.reach > 0.005f && n.reachFor >= 0) {
            Arms.Spot at = worn(n.reachFor, n.reachOf);
            Arms.Weapon rw = Arms.of(n.reachOf);
            String how = rw == null ? at.on().equals("belt") ? "belt" : "pocket" : rw.draw();
            float r = n.reach * h.free;
            Vector3f where = new Vector3f(at.pos()[0], at.pos()[1], at.pos()[2]);
            switch (how) {
                case "shoulder" -> { // up over the shoulder, the elbow high, the chest opening for it
                    where.set(MathHelper.clamp(where.x, -6.5f, -2.5f), Math.min(where.y, 0.5f), 2.4f);
                    to(out, Bone.CHEST, 0.45f * r, out.get(Bone.CHEST, Pose.PITCH) - 5, out.get(Bone.CHEST, Pose.YAW) + 16, out.get(Bone.CHEST, Pose.ROLL));
                    hand(out, true, where, r, new Vector3f(-0.75f, -1, -0.45f));
                    boolean big = rw != null && rw.seconds() > 0.8f;
                    if (big) { // both hands to a big one, and the body sinks to take the weight of it
                        hand(out, false, new Vector3f(-1.5f, 3.5f, -4.6f), 0.8f * r, new Vector3f(0.7f, 0.6f, -0.2f));
                        out.offset[1] += 1.4f * r;
                        out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + 13 * r);
                    }
                }
                case "hip" -> { // across to the far hip, turned into it, the left hand holding it there
                    out.set(Bone.CHEST, Pose.YAW, out.get(Bone.CHEST, Pose.YAW) + 20 * r);
                    out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + 9 * r);
                    hand(out, true, where, r, new Vector3f(-0.6f, 0.6f, -0.8f));
                    hand(out, false, new Vector3f(where).add(0.3f, 0.9f, 2.6f), 0.85f * r, new Vector3f(1, 0.2f, 0.8f));
                }
                case "belt" -> { // round behind
                    out.set(Bone.CHEST, Pose.YAW, out.get(Bone.CHEST, Pose.YAW) - 12 * r);
                    hand(out, true, new Vector3f(Math.min(-2.4f, where.x), where.y, 3.2f), r, new Vector3f(-1, 0.1f, 0.9f));
                }
                default -> { // down into a pocket (one in each hand: both)
                    out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + 9 * r);
                    hand(out, true, where, r, new Vector3f(-0.8f, 0.3f, 0.8f));
                    if (rw != null && rw.both()) hand(out, false, new Vector3f(-where.x, where.y, where.z), r, new Vector3f(0.8f, 0.3f, 0.8f));
                }
            }
        }
        wrapPose(p, h, td, dt, out);
    }

    /** Squared up: the grip, which way it points, the other hand (the chest's frame). */
    private static Vector3f[] guard(String stance, float t) {
        float b = MathHelper.sin(t * 2.1f) * 0.25f;
        Vector3f grip, dir;
        float other = -3;
        switch (stance) {
            case "shoulder" -> {
                grip = new Vector3f(-3.6f, 3.4f + b, -6.2f);
                dir = new Vector3f(-0.3f, -0.82f, 0.48f);
            }
            case "staff" -> {
                grip = new Vector3f(-4.2f, 8.6f + b, -5.4f);
                dir = new Vector3f(0.5f, -0.38f, -0.78f);
                other = 7;
            }
            case "chain" -> {
                grip = new Vector3f(-5.2f, 4.8f + b, -6);
                dir = new Vector3f(0.1f, -0.75f, -0.65f);
            }
            default -> {
                grip = new Vector3f(-1.4f, 8.4f + b, -8.2f);
                dir = new Vector3f(0.04f, -0.78f, -0.62f);
            }
        }
        dir.normalize();
        return new Vector3f[] {grip, dir, new Vector3f(dir).mul(other).add(grip)};
    }

    /** Where a point on a thigh is, in the model (pixels): it goes with the leg, so hands on it go with it too. */
    private static Vector3f thigh(Pose p, boolean right, float down, float out) {
        Matrix4f m = new Matrix4f().translate(p.offset[0], p.offset[1], p.offset[2]).translate(0, Rig.FEET_Y, 0).rotate(Rig.euler(p, Bone.ROOT)).translate(0, -Rig.FEET_Y, 0);
        m.translate(right ? -1.9f : 1.9f, 12, 0).rotate(Rig.euler(p, right ? Bone.RIGHT_LEG : Bone.LEFT_LEG));
        return m.transformPosition(new Vector3f(0, down, out));
    }

    private static void wrapPose(LivingEntity p, Has h, float td, float dt, Pose out) {
        boolean on = h.kind >= 0 && h.wrapEnd == 0;
        h.wrapW += ((on ? 1 : 0) - h.wrapW) * (1 - (float) Math.exp(-dt * (on ? 11 : 8)));
        h.from = h.to = null;
        if (!on && h.wrapW < 0.01f) {
            h.kind = -1;
            h.wrapW = 0;
        }
        if (h.kind < 0) return;
        float w = h.wrapW * h.free, s = Fight.secs(h.wrapAt), k = MathHelper.clamp(s * 20 / Kit.USE_TICKS[h.kind], 0, 1);
        if (h.kind > 0) { // to the mouth
            boolean drink = h.kind == 2;
            float bite = MathHelper.sin(s * 25) * (drink ? 0.15f : 0.7f);
            hand(out, true, new Vector3f(-1.6f, -2.6f + bite, -6.2f), w * smooth(s / 0.25f), new Vector3f(-0.8f, 0.8f, 0));
            out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + (drink ? -22 * k : 6 + bite * 3) * w);
            return;
        }
        // Round and round it, a little further along each time, pulled tight at the end.
        float a = s * 11.5f, tight = smooth((k - 0.86f) / 0.14f);
        int part = h.part < 0 ? 2 : h.part;
        double going = Math.hypot(p.getX() - p.prevX, p.getZ() - p.prevZ);
        float still = 1 - (float) MathHelper.clamp((going - 0.02) / 0.05, 0, 1);
        Vector3f down = new Vector3f(-0.3f, 1, 0.2f), downL = new Vector3f(0.3f, 1, 0.2f);
        Matrix4f frame = Animator.armFrame(out);
        if (part >= 2 && part <= 3) { // an arm held out across the front, the other hand winding
            boolean hurtRight = part == 3;
            float side = hurtRight ? -1 : 1;
            Vector3f palm = new Vector3f(side * 0.2f, 6.2f, -8.6f), elbow = new Vector3f(side * 6.4f, 7.6f, -3.6f), along = new Vector3f(elbow).sub(palm).normalize();
            hand(out, hurtRight, palm, w, new Vector3f(side, 0.7f, 0.5f));
            Vector3f mid = new Vector3f(palm).add(new Vector3f(along).mul(1.4f + 3.4f * k)), u = new Vector3f(0, 1, 0).sub(new Vector3f(along).mul(along.y)).normalize(), v = new Vector3f(along).cross(u);
            float r = 3.5f + 2.4f * tight;
            Vector3f at = new Vector3f(mid).add(new Vector3f(u).mul(r * MathHelper.cos(a))).add(new Vector3f(v).mul(r * MathHelper.sin(a)));
            hand(out, !hurtRight, at, w, hurtRight ? downL : down);
            out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + 24 * w);
            out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + 5 * w);
            h.from = frame.transformPosition(new Vector3f(at));
            h.to = frame.transformPosition(new Vector3f(mid));
        } else if (part == 4) { // round the ribs, one hand passing it to the other behind
            float x = MathHelper.sin(a * 0.75f), z = MathHelper.cos(a * 0.75f);
            Vector3f r = new Vector3f(-2.6f + 3.4f * x, 5 + 2.4f * k, -4.4f - 1.3f * Math.abs(z)), l = new Vector3f(2.6f + 3.4f * x, 5.4f + 2.2f * k, -4.2f - 1.1f * Math.abs(x));
            hand(out, true, r, w, new Vector3f(-1, 0.5f, 0.4f));
            hand(out, false, l, w, new Vector3f(1, 0.5f, 0.4f));
            out.set(Bone.CHEST, Pose.YAW, out.get(Bone.CHEST, Pose.YAW) + 9 * x * w);
            out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + 9 * w);
            out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + 22 * w);
            h.from = frame.transformPosition(new Vector3f(r));
            h.to = frame.transformPosition(new Vector3f(MathHelper.clamp(r.x, -3.4f, 3.4f), r.y, -2.4f));
        } else { // a leg: down on the other knee to it, or bent to it on the way along
            boolean right = part == 1;
            float down0 = w * still;
            Bone hurt = right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, hurtShin = right ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN, good = right ? Bone.LEFT_LEG : Bone.RIGHT_LEG, goodShin = right ? Bone.LEFT_SHIN : Bone.RIGHT_SHIN;
            if (down0 > 0.01f && p.isOnGround()) {
                to(out, hurt, down0, -84, right ? 8 : -8, 0);
                to(out, hurtShin, down0, 84, 0, 0);
                to(out, good, down0, 6, 0, 0);
                to(out, goodShin, down0, 92, 0, 0);
                out.offset[1] += (6 - out.offset[1]) * down0;
            }
            out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + (still * 16 + (1 - still) * 40) * w);
            out.set(Bone.CHEST, Pose.YAW, out.get(Bone.CHEST, Pose.YAW) + (right ? 10 : -10) * w);
            out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + 14 * w);
            frame = Animator.armFrame(out);
            Matrix4f inv = new Matrix4f(frame).invert();
            float along = 3 + 2.6f * k, r = 3.4f + 2 * tight;
            // (the two hands across from each other, going round it)
            Vector3f mid = thigh(out, right, along, 0), one = thigh(out, right, along, -r * 0.9f).add(r * MathHelper.cos(a), 0, 0), two = thigh(out, right, along, -r * 0.9f).add(-r * MathHelper.cos(a), 1.2f, 0);
            Animator.reach(out, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, RIGHT, one.x < two.x ? one : two, inv, w, down);
            Animator.reach(out, Bone.LEFT_ARM, Bone.LEFT_FOREARM, LEFT, one.x < two.x ? two : one, inv, w, downL);
            h.from = one.x < two.x ? new Vector3f(one) : new Vector3f(two);
            h.to = mid;
        }
    }

    // ---- drawn ----

    public Worn(FeatureRendererContext<T, PlayerEntityModel<T>> ctx) {
        super(ctx);
    }

    /** Which way something lies, from its three turns (0: standing up). */
    private static Quaternionf stood(float[] r) {
        return new Quaternionf().rotationZYX(r[2] * DEG, r[1] * DEG, r[0] * DEG).rotateX((float) Math.PI);
    }

    private static Matrix4f at(Vector3f pos, Quaternionf turn) {
        return new Matrix4f().translate(pos).rotate(turn);
    }

    @Override
    public void render(MatrixStack ms, VertexConsumerProvider vcp, int light, T e, float limbAngle, float limbDistance, float td, float age, float headYaw, float headPitch) {
        if (Fight.previewing && e == MinecraftClient.getInstance().player || e.isInvisible() || Rig.current == null) return;
        Has h = ALL.get(e.getId());
        if (h == null) return;
        PlayerEntityModel<T> model = getContextModel();
        // The chest's own frame (blocks): what's worn goes with it.
        MatrixStack body = new MatrixStack();
        Rig.root(body, Rig.current);
        Rig.chest(body, Rig.current);
        Matrix4f chest = body.peek().getPositionMatrix();
        Now n = now(h);
        for (int i = 0; i < 4; i++) {
            ItemStack s = n.slot == i ? n.stack : i == h.was && h.at != 0 && h.out != i && n.slot != i && h.four[i].isEmpty() ? h.wasOf : h.four[i];
            if (s.isEmpty() || n.slot == i || i == HEAL || i == EXTRA) continue;
            Arms.Spot at = worn(i, s);
            if (shows(at)) draw(ms, vcp, light, e, s, new Matrix4f(chest).mul(wornAt(at)), at.scale(), null, false);
        }
        if (n.slot >= 0) held(ms, vcp, light, e, h, n, model, chest);
        cloth(ms, vcp, light, h, model, chest);
    }

    private static Matrix4f wornAt(Arms.Spot at) {
        return at(new Vector3f(at.pos()).div(16), stood(at.rot()));
    }

    private void held(MatrixStack ms, VertexConsumerProvider vcp, int light, T e, Has h, Now n, PlayerEntityModel<T> model, Matrix4f chest) {
        Arms.Weapon w = Arms.of(n.stack);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (w == null) {
            if (h.free < 0.5f) return;
            // (a roll of bandage is in whichever hand's winding it)
            boolean left = n.slot == HEAL && h.kind == 0 && h.wrapW > 0.5f && h.part == 3;
            ms.push();
            model.setArmAngle(left ? Arm.LEFT : Arm.RIGHT, ms);
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90));
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
            ms.translate((left ? -1 : 1) / 16f, 0.125f, -0.625f);
            mc.getEntityRenderDispatcher().getHeldItemRenderer().renderItem(e, n.stack, left ? ModelTransformationMode.THIRD_PERSON_LEFT_HAND : ModelTransformationMode.THIRD_PERSON_RIGHT_HAND, left, ms, vcp, light);
            ms.pop();
            return;
        }
        float round = n.round * h.free;
        if (round < 0.05f && !shows(w.worn())) return;
        for (int side = 0; side < (w.both() ? 2 : 1); side++) {
            MatrixStack arm = new MatrixStack();
            model.setArmAngle(side == 0 ? Arm.RIGHT : Arm.LEFT, arm);
            var cubes = ((ModelPartAccessor) (Object) (side == 0 ? model.rightArm : model.leftArm)).kata$cuboids();
            float mid = cubes.isEmpty() ? 0 : (cubes.get(0).minX + cubes.get(0).maxX) / 2;
            arm.translate(mid / 16, 9 / 16f, 0);
            Matrix4f hand = arm.peek().getPositionMatrix();
            Vector3f pos = hand.getTranslation(new Vector3f());
            Quaternionf turn = hand.getUnnormalizedRotation(new Quaternionf()).rotateX((-90 + h.wrist) * DEG);
            if (h.guard > 0.01f) {
                Vector3f dir = guard(w.stance(), 0)[1];
                turn.slerp(chest.getUnnormalizedRotation(new Quaternionf()).mul(along(dir)), h.guard);
            }
            float[] hr = w.hold().rot(), hp = w.hold().pos();
            turn.mul(new Quaternionf().rotationZYX(hr[2] * DEG, hr[1] * DEG, hr[0] * DEG));
            float scale = w.hold().scale();
            if (round < 0.999f && shows(w.worn())) {
                Matrix4f on = new Matrix4f(chest).mul(wornAt(w.worn()));
                pos = on.getTranslation(new Vector3f()).lerp(pos, round);
                turn = on.getUnnormalizedRotation(new Quaternionf()).slerp(turn, round);
                scale = MathHelper.lerp(round, w.worn().scale(), scale);
            }
            draw(ms, vcp, light, e, n.stack, at(pos, turn).translate(hp[0] / 16, hp[1] / 16, hp[2] / 16), scale, round > 0.4f ? h : null, side == 1);
        }
    }

    /** Pointing this way, its edge forward and down. */
    private static Quaternionf along(Vector3f dir) {
        Vector3f y = new Vector3f(dir).normalize(), z = new Vector3f(0, 0.6f, -0.8f);
        z.sub(new Vector3f(y).mul(z.dot(y))).normalize();
        Vector3f x = new Vector3f(y).cross(z);
        return new Quaternionf().setFromNormalized(new org.joml.Matrix3f(x, y, z));
    }

    /** The thing itself, its grip at the middle of `at` (the model's space, blocks); swinging: whose it is, if the end of it hangs loose. */
    private static void draw(MatrixStack ms, VertexConsumerProvider vcp, int light, net.minecraft.entity.Entity e, ItemStack s, Matrix4f at, float scale, Has swinging, boolean left) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Arms.Weapon w = Arms.of(s);
        float k = scale * (w == null ? 1 : w.scale());
        ms.push();
        Matrix4f into = new Matrix4f(at).scale(k);
        put(ms, into);
        mc.getItemRenderer().renderItem(s, ModelTransformationMode.NONE, light, OverlayTexture.DEFAULT_UV, ms, vcp, e.getWorld(), e.getId());
        ms.pop();
        if (w == null || w.tail() == null) return;
        Arms.Tail t = w.tail();
        BakedModel m = ((net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager) mc.getBakedModelManager()).getModel(t.model());
        if (m == null) return;
        Vector3f hinge = into.transformPosition(new Vector3f(t.at()).div(16));
        Matrix4f end;
        if (swinging == null) { // folded up beside the other half
            Matrix4f f = new Matrix4f(into).translate(1.7f / 16, t.at()[1] / 16, 0).rotateX((float) Math.PI);
            end = f;
        } else {
            Vector3f d = swing(ms.peek().getPositionMatrix(), hinge, swinging, (t.chain() + 5) * k / 16);
            Vector3f from = new Vector3f(d).mul(t.chain() * k / 16).add(hinge);
            end = at(from, new Quaternionf().rotationTo(new Vector3f(0, 1, 0), d)).scale(k);
        }
        links(ms, vcp, light, hinge, end.transformPosition(new Vector3f()));
        ms.push();
        put(ms, end);
        ms.translate(-0.5f, -0.5f, -0.5f);
        mc.getBlockRenderManager().getModelRenderer().render(ms.peek(), vcp.getBuffer(RenderLayer.getEntityCutout(net.minecraft.client.texture.SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE)), null, m, 1, 1, 1, light, OverlayTexture.DEFAULT_UV);
        ms.pop();
    }

    /** A weapon on the ground: flat where it lies, turning over on its way down (nothing hovers). False: not one. */
    public static boolean lying(ItemEntity e, float td, MatrixStack ms, VertexConsumerProvider vcp, int light) {
        Arms.Weapon w = Arms.of(e.getStack());
        if (w == null) return false;
        float air = e.isOnGround() ? 0 : (e.age + td) * 31, yaw = Math.floorMod(e.getUuid().hashCode(), 360);
        ms.push();
        draw(ms, vcp, light, e, e.getStack(), new Matrix4f().translate(0, 0.07f, 0).rotateY(yaw * DEG).rotateX((90 + air) * DEG), 0.9375f * w.hold().scale(), null, false);
        ms.pop();
        return true;
    }

    private static void put(MatrixStack ms, Matrix4f m) {
        ms.peek().getPositionMatrix().mul(m);
        ms.peek().getNormalMatrix().mul(new org.joml.Matrix3f().set(m.getUnnormalizedRotation(new Quaternionf())));
    }

    /** The loose end, on its chain (a weight on a string, in the world): which way it hangs now, in the model's space. */
    private static Vector3f swing(Matrix4f model, Vector3f hinge, Has h, float length) {
        Vec3d cam = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
        Vector3f top = model.transformPosition(new Vector3f(hinge));
        Vec3d on = cam.add(top.x, top.y, top.z);
        float len = length * model.getScale(new Vector3f()).x;
        long now = Clock.now();
        float dt = Math.min(0.05f, (now - h.swung) / 1e9f);
        if (h.end == null || h.end.squaredDistanceTo(on) > 9 || now - h.swung > 500_000_000L) h.end = h.endWas = on.add(0, -len, 0);
        if (dt > 0.001f) {
            h.swung = now;
            int n = Math.max(1, Math.round(dt / 0.004f));
            double step = dt / n, keep = Math.exp(-1.6 * step);
            for (int i = 0; i < n; i++) {
                Vec3d v = h.end.subtract(h.endWas).multiply(keep);
                h.endWas = h.end;
                Vec3d to = h.end.add(v).add(0, -13 * step * step, 0), d = to.subtract(on);
                double far = d.length();
                h.end = far < 1e-4 ? on.add(0, -len, 0) : on.add(d.multiply(len / far));
            }
        }
        Vec3d d = h.end.subtract(on);
        Vector3f out = new Vector3f((float) d.x, (float) d.y, (float) d.z);
        return new org.joml.Matrix3f().set(model).invert().transform(out).normalize();
    }

    private static final Identifier WHITE = Identifier.ofVanilla("textures/misc/white.png"), CLOTH = Identifier.of("kata_core", "textures/entity/bandage.png");

    /** A bit of chain between two points (the model's space). */
    private static void links(MatrixStack ms, VertexConsumerProvider vcp, int light, Vector3f a, Vector3f b) {
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));
        Vector3f d = new Vector3f(b).sub(a), side = new Vector3f(d).cross(0.3f, 0.1f, 1);
        float len = d.length();
        if (len < 1e-4f || side.lengthSquared() < 1e-8f) return;
        side.normalize();
        Vector3f other = new Vector3f(d).cross(side).normalize();
        int n = Math.max(2, Math.round(len * 16 / 0.8f));
        for (int i = 0; i < n; i++) {
            Vector3f p = new Vector3f(d).mul((i - 0.15f) / n).add(a), q = new Vector3f(d).mul((i + 1.15f) / n).add(a);
            strip(ms, vc, p, q, i % 2 == 0 ? side : other, 0.45f / 16, i % 2 == 0 ? 0xFF7B7F86 : 0xFF565A61, light);
        }
    }

    private static void strip(MatrixStack ms, VertexConsumer vc, Vector3f a, Vector3f b, Vector3f side, float half, int col, int light) {
        var e = ms.peek();
        Matrix4f m = e.getPositionMatrix();
        Vector3f s = new Vector3f(side).mul(half), n = e.transformNormal(new Vector3f(b).sub(a).cross(side).normalize(), new Vector3f());
        vc.vertex(m, a.x - s.x, a.y - s.y, a.z - s.z).color(col).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n.x, n.y, n.z);
        vc.vertex(m, a.x + s.x, a.y + s.y, a.z + s.z).color(col).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n.x, n.y, n.z);
        vc.vertex(m, b.x + s.x, b.y + s.y, b.z + s.z).color(col).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n.x, n.y, n.z);
        vc.vertex(m, b.x - s.x, b.y - s.y, b.z - s.z).color(col).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n.x, n.y, n.z);
    }

    /** The bandage: the strip of it from the hand, and as much as has gone on (which stays on them a while after). */
    private static void cloth(MatrixStack ms, VertexConsumerProvider vcp, int light, Has h, PlayerEntityModel<?> model, Matrix4f chest) {
        long now = Clock.now();
        VertexConsumer vc = null;
        for (int part = 0; part < 5; part++) {
            boolean going = h.kind == 0 && (h.part < 0 ? 2 : h.part) == part && h.wrapEnd == 0;
            float k = h.band[part] > now ? 1 : going ? MathHelper.clamp(Fight.secs(h.wrapAt) * 20 / Kit.USE_TICKS[0], 0, 1) : 0;
            if (k < 0.04f) continue;
            if (vc == null) vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(CLOTH));
            ms.push();
            if (part == 4) {
                put(ms, chest);
                box(ms, vc, -4, 3.2f, -2, 4, 3.2f + 4.4f * k, 2, light);
            } else {
                boolean right = (part & 1) == 1, arm = part >= 2;
                ModelPart limb = arm ? right ? model.rightArm : model.leftArm : right ? model.rightLeg : model.leftLeg;
                var cubes = ((ModelPartAccessor) (Object) limb).kata$cuboids();
                float x0 = cubes.isEmpty() ? -2 : cubes.get(0).minX, x1 = cubes.isEmpty() ? 2 : cubes.get(0).maxX;
                if (arm) {
                    model.setArmAngle(right ? Arm.RIGHT : Arm.LEFT, ms);
                    box(ms, vc, x0, 7.2f - 3.6f * k, -2, x1, 7.2f, 2, light);
                } else {
                    Rig.root(ms, Rig.current);
                    limb.rotate(ms);
                    box(ms, vc, x0, 1.4f, -2, x1, 1.4f + 4.2f * k, 2, light);
                }
            }
            ms.pop();
        }
        if (h.kind == 0 && h.wrapEnd == 0 && h.wrapW > 0.4f && h.from != null) {
            Vector3f a = new Vector3f(h.from).div(16), b = new Vector3f(h.to).div(16), d = new Vector3f(b).sub(a), side = new Vector3f(d).cross(0, 0, 1);
            if (side.lengthSquared() > 1e-7f) strip(ms, vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(CLOTH)), a, b, side.normalize(), 0.9f / 16, 0xFFFFFFFF, light);
        }
    }

    /** Wrapped round a limb (pixels), just proud of the sleeve. */
    private static void box(MatrixStack ms, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int light) {
        float o = 0.42f;
        x0 -= o; z0 -= o; x1 += o; z1 += o;
        float v = (y1 - y0) / 16;
        float[][] c = {{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
        float[][] n = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        var e = ms.peek();
        Matrix4f m = e.getPositionMatrix();
        for (int i = 0; i < 4; i++) {
            float[] a = c[i], b = c[(i + 1) % 4];
            Vector3f nn = e.transformNormal(new Vector3f(n[i][0], 0, n[i][1]), new Vector3f());
            vc.vertex(m, a[0] / 16, y0 / 16, a[1] / 16).color(-1).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nn.x, nn.y, nn.z);
            vc.vertex(m, b[0] / 16, y0 / 16, b[1] / 16).color(-1).texture(0.5f, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nn.x, nn.y, nn.z);
            vc.vertex(m, b[0] / 16, y1 / 16, b[1] / 16).color(-1).texture(0.5f, v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nn.x, nn.y, nn.z);
            vc.vertex(m, a[0] / 16, y1 / 16, a[1] / 16).color(-1).texture(0, v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nn.x, nn.y, nn.z);
        }
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
