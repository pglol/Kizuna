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
import net.pglol.kata.WeaponMoves;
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
        /** Yours, shown as done before the server's said so: since when, and what it last said. */
        long guessed;
        int said = -1;
        /** When it was got out of their hand, or they got it out of somebody else's. */
        long snatched;
        /** Hands free for it; squared up with it; how far round the wrist's turned. */
        float free = 1, guard, wrist;
        /** Which way it's laid (the chest's frame) whatever the wrist's doing, and how much so: on its way out or back, across a lap. */
        Quaternionf set;
        float setW;
        // the last strike with an arm
        float strike;
        boolean strikeRight;
        long strikeAt;
        // seeing to something
        int kind = -1, part;
        long wrapAt, wrapEnd;
        /** Begun here, the server not heard from yet. */
        boolean ahead;
        float wrapW;
        /** The cloth from the hand to where it goes on (the body's own space, pixels), while it's being wound. */
        Vector3f from, to, along;
        /** The roll itself (its own frame, pixels), how much of it is left, and how many sides of them it's gone round. */
        Matrix4f roll;
        float size, covered;
        final long[] band = new long[5];
        // the loose end of something on a chain (in the world)
        Vec3d end, endWas;
        long swung;
        /** A long one and the ground (see Cane). */
        final Cane cane = new Cane();
        /** Which way that hung when last seen (the model's space). */
        Vector3f hung;
    }

    private static final Map<Integer, Has> ALL = new HashMap<>();

    static Has of(int id) {
        return ALL.get(id);
    }

    /** As it's to be drawn: in a mirror nobody has anything on them but their clothes. */
    private static Has seen(int id) {
        return net.pglol.kata.api.client.KataClientApi.mirror || net.pglol.kata.api.client.KataClientApi.bare.test(id) ? null : ALL.get(id);
    }

    /** You've gone for something (or put it away): it starts now. If the server never agrees, it goes back. */
    static void guess(int id, int out) {
        Has h = ALL.get(id);
        if (h == null || h.out == out) return;
        if (h.guessed == 0) h.said = h.out;
        h.guessed = 0;
        shown(new KataNet.ArmsOf(id, java.util.List.of(h.four), out));
        h.guessed = Clock.now();
    }

    /** Nothing came of it. */
    private static void unguess(int id, Has h) {
        if (h.guessed == 0 || Fight.secs(h.guessed) < 0.8f) return;
        h.guessed = 0;
        if (h.said != h.out) shown(new KataNet.ArmsOf(id, java.util.List.of(h.four), h.said));
    }

    static void heard(KataNet.ArmsOf m) {
        Has h = ALL.get(m.entity());
        if (h != null && h.guessed != 0) {
            // (What you asked for stands a moment: the server may still be telling of the one before. Then its last word goes.)
            h.said = m.out();
            if (Fight.secs(h.guessed) < 0.8f && h.snatched == 0 && (h.out < 0 || h.out < m.four().size() && !m.four().get(h.out).isEmpty())) {
                for (int i = 0; i < 4 && i < m.four().size(); i++) h.four[i] = m.four().get(i);
                return;
            }
            h.guessed = 0;
        }
        shown(m);
    }

    private static void shown(KataNet.ArmsOf m) {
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
        // (no longer theirs, dropped or lost: not seen being put away, and not left where it was worn)
        if (h.was >= 0 && h.four[h.was].isEmpty() && (h.was == WEAPON || h.was == TOOL || h.out < 0 && Fight.secs(h.at) > 1)) {
            h.was = -1;
            h.wasOf = ItemStack.EMPTY;
            if (h.out < 0) h.at = 0;
        }
        if (h.snatched != 0 && Fight.secs(h.snatched) < 1) {
            h.at = h.snatched = 0;
            h.was = -1;
            h.wasOf = ItemStack.EMPTY;
        }
    }

    /** When each of them was last fighting. */
    private static final java.util.Map<Integer, Long> FOUGHT = new java.util.HashMap<>();

    /** What an NPC carries: worn till it's in a fight, out while it is. */
    private static void theirs(Dummy d) {
        Has h = ALL.get(d.getId());
        ItemStack s = d.getMainHandStack();
        if (Arms.of(s) == null) s = ItemStack.EMPTY;
        if (h == null && s.isEmpty()) return;
        // (Still in hand till the last blow's been seen through and there's a breath after it: then it goes back, no hurry.)
        if (d.inFight() || Finish.on(d.getId()) || Duels.on(d.getId()) || Clashes.on(d.getId())) FOUGHT.put(d.getId(), Clock.now());
        Long at = FOUGHT.get(d.getId());
        int out = !s.isEmpty() && at != null && Fight.secs(at) < 1.8f ? WEAPON : -1;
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
        var me = MinecraftClient.getInstance().player;
        if (!Clock.replaying() && me != null && me.getId() == id && KitClient.late(v & 3)) return; // (about one that's been let go of since)
        if ((v & 3) == 1) {
            h.kind = v >> 2 & 3;
            h.part = (v >> 4) - 1;
            if (!h.ahead) h.wrapAt = now; // (already at it: it was begun as the button went down)
            h.ahead = false;
            h.wrapEnd = 0;
        } else if (h.kind >= 0 && (h.wrapEnd == 0 || (v & 3) == 2)) {
            if ((v & 3) == 2 && h.kind == 0 && h.part >= 0) h.band[h.part] = now + 90_000_000_000L;
            h.wrapEnd = now;
            h.ahead = false;
        }
        if (MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().player.getId() == id) KitClient.wrapped(v & 3);
    }

    /** Your own, the moment the button's down: what it is, and what's likely to be seen to (the server's word puts that right). */
    static void wrapGuess(int id, int kind, int part) {
        Has h = ALL.get(id);
        if (h == null || kind < 0) return;
        h.kind = kind;
        h.part = part;
        h.wrapAt = Clock.now();
        h.wrapEnd = 0;
        h.ahead = true;
    }

    /** Let go of before anything was heard, or nothing ever was. */
    static void wrapOff(int id) {
        Has h = ALL.get(id);
        if (h == null || h.kind < 0 || h.wrapEnd != 0) return;
        h.wrapEnd = Clock.now();
        h.ahead = false;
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
        FOUGHT.clear();
        ArmsForm.forget();
    }

    // ---- where it's got to ----

    /** This moment of something coming out or going back: what's in the hand, how far it's come round from where it's worn, the hand's reach for that. */
    private record Now(int slot, ItemStack stack, float round, float reach, int reachFor, ItemStack reachOf) { }

    private static float seconds(int slot, ItemStack s) {
        Arms.Weapon w = Arms.of(s);
        return w != null ? w.seconds() * 0.31f : slot == TOOL ? 0.29f : 0.2f;
    }

    private static float grab(ItemStack s) {
        Arms.Weapon w = Arms.of(s);
        return w != null ? w.grab() : 0.45f;
    }

    private static Now now(Has h) {
        ItemStack in = h.out < 0 ? ItemStack.EMPTY : h.four[h.out];
        if (h.at == 0) return new Now(h.out, in, 1, 0, -1, ItemStack.EMPTY);
        float s = Fight.secs(h.at), put = h.was < 0 || h.wasOf.isEmpty() ? 0 : seconds(h.was, h.wasOf) * (h.out < 0 ? 0.95f : shows(worn(h.was, h.wasOf)) ? 0.68f : 0.4f); // (one for the other: seen back where it goes, then the next)
        if (s < put) {
            float u = s / put, let = h.out < 0 ? 0.72f : 0.86f, x = 1 - smooth(u / let);
            return new Now(u < let ? h.was : -1, u < let ? h.wasOf : ItemStack.EMPTY, x, u < let ? hold(x) : 1 - smooth((u - let) / (1 - let)), h.was, h.wasOf);
        }
        if (h.out < 0 || in.isEmpty()) return new Now(-1, ItemStack.EMPTY, 1, 0, -1, ItemStack.EMPTY);
        float u = (s - put) / seconds(h.out, in), g = grab(in);
        if (u >= 1) return new Now(h.out, in, 1, 0, -1, ItemStack.EMPTY);
        float x = smooth((u - g) / (1 - g));
        return new Now(u < g ? -1 : h.out, u < g ? ItemStack.EMPTY : in, x, u < g ? off(u / (g * 0.9f)) : hold(x), h.out, in);
    }

    /** Gone for: it's off at once, and slows to take hold. */
    private static float off(float x) {
        x = 1 - MathHelper.clamp(x, 0, 1);
        return 1 - x * x * (0.4f + 0.6f * x);
    }

    /** How much the hand's on its way with it (0: the carry has it), so far along (0: where it's worn, 1: out). */
    private static float hold(float x) {
        return 1 - smooth((x - 0.5f) / 0.5f);
    }

    /**
     * The way a weapon comes out, and goes back by: the hand has the grip of it all along, and it's slid clear of where it's worn before it
     * swings round, the end of it following. Where the hand goes, and which way the weapon lies, four of each to bend between (chest's frame).
     */
    private record Way(Vector3f[] at, Quaternionf[] lie) {
        Vector3f at(float x) {
            float y = 1 - x;
            return new Vector3f(at[0]).mul(y * y * y).add(new Vector3f(at[1]).mul(3 * y * y * x)).add(new Vector3f(at[2]).mul(3 * y * x * x)).add(new Vector3f(at[3]).mul(x * x * x));
        }

        Quaternionf lie(float x) {
            Quaternionf a = mix(lie[0], lie[1], x), b = mix(lie[1], lie[2], x), c = mix(lie[2], lie[3], x);
            return mix(mix(a, b, x), mix(b, c, x), x);
        }

        private static Quaternionf mix(Quaternionf a, Quaternionf b, float x) {
            return new Quaternionf(a).slerp(b, x);
        }
    }

    private static Way way(String how, String stance, Vector3f from, Arms.Spot worn) {
        Quaternionf q = stood(worn.rot());
        Vector3f d0 = q.transform(new Vector3f(0, 1, 0)), d1, d2;
        Vector3f[] at;
        switch (how) {
            case "shoulder" -> { // straight up out from behind the shoulder, over it, the far end coming round behind and up
                at = new Vector3f[] {from, new Vector3f(-6.5f, -9, 4), new Vector3f(-10.5f, -8, -5), new Vector3f(-6.8f, 5, -5.5f)};
                if (stance.equals("staff")) { // as long as they are: stood up behind them, then round the outside of the arm, never through
                    at[1].set(-10, -3, 8);
                    at[2].set(-19, 1, 0);
                    at[3].set(-8.5f, 6, -5.5f);
                }
                d1 = stance.equals("staff") ? new Vector3f(-0.12f, -1, 0.1f) : new Vector3f(-0.45f, 0.35f, 0.85f);
                d2 = switch (stance) {
                    case "staff" -> new Vector3f(-0.05f, -1, 0.15f);
                    case "blade" -> new Vector3f(0, -0.7f, -0.7f);
                    default -> new Vector3f(-0.12f, -0.6f, 0.8f);
                };
            }
            case "belt" -> { // out round the side
                at = new Vector3f[] {from, new Vector3f(-8, 10.5f, 5), new Vector3f(-11.5f, 8, -1), new Vector3f(-6.5f, 9, -5)};
                d1 = new Vector3f(-0.6f, 0.75f, 0.3f);
                d2 = new Vector3f(-0.1f, 0.8f, -0.6f);
            }
            default -> { // drawn forward off the hip along its own length, across the front, the point falling and coming round under
                at = new Vector3f[] {from, new Vector3f(3.6f, 7.4f, -10.5f), new Vector3f(-5.5f, 4.5f, -14.5f), new Vector3f(-6.6f, 11, -5)};
                d1 = new Vector3f(0.5f, 0.86f, 0.1f);
                d2 = new Vector3f(0, 0.8f, -0.6f);
            }
        }
        d1.normalize();
        d2.normalize();
        Quaternionf a = new Quaternionf().rotationTo(d0, d1).mul(q), b = new Quaternionf().rotationTo(d1, d2).mul(a);
        return new Way(at, new Quaternionf[] {q, new Quaternionf(stance.equals("staff") ? a : q), a, b});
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

    /** The weapon they have on them, out or not. */
    static ItemStack weapon(LivingEntity e) {
        Has h = seen(e.getId());
        return h == null ? ItemStack.EMPTY : h.four[WEAPON];
    }

    /** The weapon in their hand to fight with, once they have it out (nothing while it's coming out, or going away). */
    static ItemStack inHand(LivingEntity e) {
        Has h = seen(e.getId());
        if (h == null || h.out != WEAPON) return ItemStack.EMPTY;
        Now n = now(h);
        return n.slot == WEAPON && n.reach < 0.3f && h.wrapW < 0.3f ? n.stack : ItemStack.EMPTY;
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
        Has h = seen(p.getId());
        if (h == null) return;
        unguess(p.getId(), h);
        long now = Clock.now();
        float dt = h.last == 0 ? 0 : MathHelper.clamp((now - h.last) / 1e9f, 0, 0.1f);
        h.last = now;
        h.free += ((handsFree(p) ? 1 : 0) - h.free) * (1 - (float) Math.exp(-dt * 14));
        Now n = now(h);
        Arms.Weapon w = Arms.of(n.stack);
        float k = w == null ? 0 : n.round * h.free * (1 - h.guard) * (1 - Meditate.weight(p.getId())), t = (p.age + td) / 20f, sway = MathHelper.sin(p.limbAnimator.getPos(td) * 0.6662f) * Math.min(1, p.limbAnimator.getSpeed(td));
        float turn = 0;
        if (w != null) switch (w.stance()) {
            case "shoulder" -> { // up on the shoulder, easy
                to(out, Bone.RIGHT_ARM, 0.92f * k, -14 + 3 * sway, 4, 10);
                to(out, Bone.RIGHT_FOREARM, 0.92f * k, 112 + MathHelper.sin(t * 1.6f) * 1.5f, 0, 0);
            }
            case "staff" -> { // stood up beside them, a hand round the middle of it
                float[] runs = Animator.running(p);
                boolean at = n.reach < 0.02f && h.wrapW < 0.05f && (runs == null || runs[0] + runs[1] < 0.15f) && !Duels.on(p.getId()) && !Finish.on(p.getId());
                hand(out, true, h.cane.hand(p, td, out, n.stack, at ? k : 0, new Vector3f(-7.4f, 7.6f, -5.8f - 1.1f * sway)), MathHelper.lerp(h.cane.w, 0.95f, 1) * k, new Vector3f(-1, 0.9f, 0.4f).lerp(new Vector3f(-0.3f, 0.9f, 0.8f), h.cane.w)); // (out past the side of them: clear of the body all the way)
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
        Has h = seen(p.getId());
        if (h == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Now n = now(h);
        Arms.Weapon w = Arms.of(n.stack);
        boolean striking = h.strikeAt != 0 && Fight.secs(h.strikeAt) < 0.1f;
        float want = w != null && !w.stance().equals("fists") && !striking && n.reach < 0.3f && (p instanceof PlayerEntity pl ? Fight.engagedOf(pl) : p instanceof Dummy d && d.inFight() && !d.guarding()) && handsFree(p) && h.wrapW < 0.1f && p.isOnGround() ? 1 : 0;
        float dt = Math.min(0.05f, mc.getRenderTickCounter().getLastFrameDuration() / 20f);
        h.guard += (want - h.guard) * (1 - (float) Math.exp(-dt * (striking ? 40 : 11)));
        if (h.guard < 0.004f && want == 0) h.guard = 0;
        boolean own = w != null && net.pglol.kata.WeaponMoves.named(w.moves()) != null; // (its own stance: see ArmsForm)
        if (own) h.guard = ArmsForm.held(p);
        if (w != null && h.guard > 0 && !own) {
            Vector3f[] g = guard(w.stance(), (p.age + td) / 20f);
            hand(out, true, g[0], h.guard, new Vector3f(-0.5f, 1, 0.3f));
            if (w.hands() > 1) hand(out, false, g[2], h.guard, new Vector3f(0.5f, 1, 0.3f));
        }
        h.setW = 0;
        float runs = run(p, out, h, w, n);
        Quaternionf ran = runs > 0 ? h.set : null;
        float sat = w == null || n.round < 1 ? 0 : Meditate.weight(p.getId()) * h.free;
        if (sat > 0.005f && !w.stance().equals("fists")) lap(out, h, w, sat);
        if (n.reach > 0.005f && n.reachFor >= 0) {
            Arms.Spot at = worn(n.reachFor, n.reachOf);
            Arms.Weapon rw = Arms.of(n.reachOf);
            String how = rw == null ? at.on().equals("belt") ? "belt" : "pocket" : rw.draw();
            float r = n.reach * h.free;
            Vector3f where = new Vector3f(at.pos()[0], at.pos()[1], at.pos()[2]);
            if (how.equals("shoulder")) where.set(MathHelper.clamp(where.x, -6.5f, -2.5f), Math.min(where.y, 0.5f), 2.4f);
            else if (how.equals("belt")) where.set(Math.min(-2.4f, where.x), where.y, 3.2f);
            // It's in the hand: along the way it comes out by (in a pocket there's nothing to see of that).
            float x = n.slot >= 0 && !how.equals("pocket") && (rw != null || n.reachFor == TOOL) ? n.round : 0;
            if (x > 0 || n.slot >= 0 && (rw != null || n.reachFor == TOOL) && !how.equals("pocket")) {
                Way way = way(how, rw == null ? "side" : rw.stance(), new Vector3f(where), at);
                where = way.at(x);
                h.set = ran == null ? way.lie(x) : new Quaternionf(ran).slerp(way.lie(x), n.reach);
                h.setW = Math.max(runs, n.reach);
            }
            Vector3f easy = new Vector3f(-0.5f, 1, 0.3f);
            switch (how) {
                case "shoulder" -> { // up over the shoulder, the elbow high, the chest opening for it
                    to(out, Bone.CHEST, 0.45f * r, out.get(Bone.CHEST, Pose.PITCH) - 5, out.get(Bone.CHEST, Pose.YAW) + 16, out.get(Bone.CHEST, Pose.ROLL));
                    hand(out, true, where, r, new Vector3f(-0.9f, -1, -0.45f).lerp(easy, smooth(x * 1.4f)));
                    boolean big = rw != null && rw.seconds() > 1;
                    if (big) { // both hands to a big one, and the body sinks to take the weight of it
                        hand(out, false, x > 0 ? new Vector3f(-1.5f, 3.5f, -4.6f).lerp(new Vector3f(where).add(h.set.transform(new Vector3f(0, -3, 0))), smooth(x * 2.5f)) : new Vector3f(-1.5f, 3.5f, -4.6f), (0.8f + 0.2f * smooth(x * 2.5f)) * r, new Vector3f(0.7f, 0.6f, -0.2f));
                        out.offset[1] += 1.4f * r;
                        out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + 13 * r);
                    }
                }
                case "hip" -> { // across to the far hip, turned into it, the left hand holding it there
                    out.set(Bone.CHEST, Pose.YAW, out.get(Bone.CHEST, Pose.YAW) + 20 * r);
                    out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + 9 * r);
                    hand(out, true, where, r, new Vector3f(-0.6f, 0.6f, -0.8f).lerp(easy, smooth(x * 1.4f)));
                    hand(out, false, new Vector3f(at.pos()).add(0.3f, 0.9f, 2.6f), 0.85f * r * (1 - smooth(x * 1.9f - 0.3f)), new Vector3f(1, 0.2f, 0.8f));
                }
                case "belt" -> { // round behind
                    out.set(Bone.CHEST, Pose.YAW, out.get(Bone.CHEST, Pose.YAW) - 12 * r);
                    hand(out, true, where, r, new Vector3f(-1, 0.1f, 0.9f).lerp(easy, smooth(x * 1.4f)));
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

    /**
     * On the run with it. Low and quick (the swept-back run) it's let trail: out behind, the other arm back beside it. Scrapping along, it's
     * hauled: up on the shoulder, hugged across the front, jogging with every step. The quick run before a sprint has it ready by the side.
     * The heavier it is, the more the body goes with it. Gives back how much of this there is.
     */
    private static float run(LivingEntity p, Pose out, Has h, Arms.Weapon w, Now n) {
        if (w == null || w.stance().equals("fists")) return 0;
        float[] r = Animator.running(p);
        if (r == null) return 0;
        float k = Math.min(1, r[0] + r[1]) * n.round * h.free * (1 - h.guard) * (1 - h.wrapW);
        if (k < 0.01f) return 0;
        boolean low = Look.of(p, Look.RUN) == Look.SCRAPPY, big = w.seconds() > 1;
        float q = r[0] / Math.max(1e-3f, r[0] + r[1]), ph = r[2] * (low ? MoveForm.QUICK : 1), c = MathHelper.cos(ph), jog = Math.abs(MathHelper.sin(ph)), t = smooth(q);
        Vector3f g, d, g1, d1, o = null, o1 = null; // (the sprint's, and the quick run's)
        float heavy = big ? 1 : w.stance().equals("shoulder") ? 0.45f : 0.2f;
        switch (w.stance()) {
            case "shoulder" -> {
                Vector3f up = new Vector3f(-5.6f, 4.2f + 1.1f * jog, -5.2f - 0.5f * c), over = new Vector3f(-0.08f, -0.5f - 0.1f * jog, 0.84f);
                g = low ? up : new Vector3f(-7.4f, 11.2f - 0.6f * jog, 4 + 1.2f * c);
                d = low ? over : new Vector3f(-0.22f, (big ? 0.34f : 0.2f) - 0.08f * jog, 0.92f);
                if (big && low) o = new Vector3f(d).normalize().mul(-3.4f).add(g); // (both hands to hold it there)
                g1 = up;
                d1 = over;
            }
            case "staff" -> {
                // Under the arm, along the way they're going; or carried across in both hands, swung from side to side.
                Vector3f under = new Vector3f(-8, 8.6f - 0.5f * jog, 1.5f + 1.4f * c), line = new Vector3f(0.1f + 0.05f * c, -0.3f, -0.94f);
                g = low ? new Vector3f(-5.2f, 8.2f - 0.7f * jog, -5.6f - 0.8f * c) : under;
                d = low ? new Vector3f(0.93f, -0.3f + 0.1f * c, -0.14f - 0.2f * c) : line;
                if (low) o = new Vector3f(d).normalize().mul(8.5f).add(g);
                g1 = under;
                d1 = line;
            }
            case "chain" -> { // gone slack behind; or bunched up by the chest and pumped with the arm
                g = low ? new Vector3f(-5.8f, 7 - 1.2f * c, -4.6f - 2 * c) : new Vector3f(-7.2f, 10.8f - 0.6f * jog, 4.2f + 1.4f * c);
                d = low ? new Vector3f(-0.12f, -0.84f, 0.3f + 0.2f * c) : new Vector3f(-0.15f, 0.25f, 0.95f);
                g1 = new Vector3f(-6.4f, 9.6f - 0.6f * jog, -2.6f - 2.4f * c);
                d1 = new Vector3f(-0.1f, -0.6f, 0.5f);
            }
            default -> { // a sword: low behind, the edge down; or up by the shoulder, the point back over it
                g = low ? new Vector3f(-6.6f, 6.6f - 0.8f * jog, -4.6f - 1.4f * c) : new Vector3f(-7.4f, 11 - 0.5f * jog, 4.8f + 1.2f * c);
                d = low ? new Vector3f(-0.2f, -0.78f, 0.52f + 0.1f * c) : new Vector3f(-0.16f, 0.16f - 0.06f * jog, 0.96f);
                g1 = new Vector3f(-6.9f, 11.2f - 0.4f * jog, 0.6f - 1.8f * c);
                d1 = new Vector3f(-0.14f, 0.34f, 0.9f);
            }
        }
        g = g1.lerp(g, t);
        d = d1.normalize().lerp(d.normalize(), t).normalize();
        // Thrown about by it: the shoulders the one way, round after it, and down over the heavy ones.
        out.set(Bone.CHEST, Pose.YAW, out.get(Bone.CHEST, Pose.YAW) * (1 - 0.5f * heavy * k) + (low ? 7 : 12) * heavy * k);
        out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + 10 * heavy * k * (low ? 0.6f : 1));
        out.set(Bone.CHEST, Pose.ROLL, out.get(Bone.CHEST, Pose.ROLL) + 5 * heavy * k);
        out.offset[1] += (0.5f + 0.9f * jog) * heavy * k;
        hand(out, true, g, k, new Vector3f(-1.1f, 0.5f, 0.6f));
        if (o != null) hand(out, false, o, k * t, new Vector3f(0.6f, 0.9f, 0.2f));
        h.set = along(d);
        h.setW = k;
        return k;
    }

    /** Sat with it: laid across the knees, a hand round the grip and the other resting on it. */
    private static void lap(Pose out, Has h, Arms.Weapon w, float k) {
        boolean chain = w.stance().equals("chain");
        Vector3f grip = new Vector3f(chain ? -3.6f : -6, 9.6f, -7.4f), dir = new Vector3f(1, chain ? 0 : -0.05f, chain ? -0.25f : 0.04f).normalize();
        hand(out, true, grip, k, new Vector3f(-1, 0.7f, 0.5f));
        hand(out, false, new Vector3f(dir).mul(chain ? 6.6f : 11.5f).add(grip), k, new Vector3f(1, 0.7f, 0.5f));
        h.set = along(dir);
        h.setW = k;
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

    private static void wrapPose(LivingEntity p, Has h, float td, float dt, Pose out) {
        boolean on = h.kind >= 0 && h.wrapEnd == 0;
        h.wrapW += ((on ? 1 : 0) - h.wrapW) * (1 - (float) Math.exp(-dt * (on ? 11 : 8)));
        h.from = h.to = null;
        h.roll = null;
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
        int part = h.part < 0 ? 2 : h.part;
        double going = Math.hypot(p.getX() - p.prevX, p.getZ() - p.prevZ);
        float still = 1 - (float) MathHelper.clamp((going - 0.02) / 0.05, 0, 1);
        Turn t = new Turn(k, part == 3 ? 1 : -1);
        boolean arm = part == 2 || part == 3;
        if (arm) { // held out across the front
            boolean right = part == 3;
            float side = right ? -1 : 1;
            hand(out, right, new Vector3f(side * 0.6f, 6.4f, -9.2f), w, new Vector3f(side, 0.7f, 0.5f));
            out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + 24 * w);
            out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + 5 * w);
        } else if (part == 4) { // round the ribs: the body turns a little to each side as it goes round behind
            float x = MathHelper.sin(t.at);
            out.set(Bone.CHEST, Pose.YAW, out.get(Bone.CHEST, Pose.YAW) + 11 * x * w);
            out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + 7 * w);
            out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + 22 * w);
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
            out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + (still * 34 + (1 - still) * 44) * w);
            out.set(Bone.CHEST, Pose.YAW, out.get(Bone.CHEST, Pose.YAW) + (right ? 10 : -10) * w);
            out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + 4 * w);
        }
        // The roll goes round it on a strip pulled tight: out to one side in one hand, over to the other hand, and round the far side in that.
        Matrix4f limb = limb(out, part), inv = Animator.armFrame(out).invert();
        float hx = part == 4 ? 4 : 2, y = Y0[part] + STEP[part] * t.turns + WIDE / 2 + (part == 4 ? 3.4f * smooth(0.5f - 0.75f * MathHelper.cos(t.at)) : 0); // (round the back it goes low, where the hands can get to it)
        float pull = 3.4f * MathHelper.sin(t.at) * MathHelper.sin(t.at) * (1 - t.tight) + 4.5f * t.tight;
        boolean left = MathHelper.sin(t.at) >= 0; // (the half of the way round that's the left hand's)
        float at = t.at, rx = hx + 2.3f + pull, rz = 4.3f + pull;
        if (arm) {
            // An arm's own hand can't get round itself: it takes the roll at the far side, and turns it on round to where the other picks it up.
            float f = t.in, u = f < 0.6f ? f / 0.6f : 1 - smooth((f - 0.6f) / 0.36f), take = f < 0.6f ? smooth((f - 0.5f) / 0.1f) : 1 - smooth((f - 0.9f) / 0.1f);
            if (t.tight > 0) take = 0;
            y = MathHelper.lerp(take, y, 9.6f);
            rx -= 1.1f * take;
            rz -= 1.1f * take;
            Vector3f roll = round(at, rx, y, rz), free = f < 0.6f || t.tight > 0 ? round(at, rx + HELD, y, rz + HELD) : round(MathHelper.PI * 2 * ARM_ROUND * u, rx + 2.6f, y - 2 * take, rz + 2.6f);
            boolean other = part == 2;
            Animator.reach(out, other ? Bone.RIGHT_ARM : Bone.LEFT_ARM, other ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, other ? RIGHT : LEFT, limb.transformPosition(free), inv, w, new Vector3f(other ? -0.6f : 0.6f, 0.9f, 0.3f));
            wound(h, out, limb, part, t, roll, other ? Ragdoll.RH : Ragdoll.LH, round(at, rx + HELD, y, rz + HELD), t.tight > 0 || f < 0.6f ? w : 0);
            return;
        }
        for (int i = 0; i < 2; i++) {
            boolean r = i == 0, mine = r != left || t.tight > 0;
            float back = smooth(t.in * 2 % 1 / 0.9f); // (let go of: back round its own side to where it comes to it next)
            float a = mine ? at : r ? MathHelper.PI * (2 - back) : MathHelper.PI * (1 - back);
            float o = mine ? HELD : 1 + 2.2f * MathHelper.sin(MathHelper.PI * back);
            Vector3f to = round(a, rx + o, y, rz + o);
            if (part == 4 && !mine) to.y = Y0[part] + STEP[part] * t.turns + WIDE / 2 + 3.4f * smooth(0.5f - 0.75f * MathHelper.cos(a));
            if (t.tight > 0 && !r) to = round(MathHelper.PI * 0.35f, hx + 1.2f, y, 3.2f); // (flat on it while the other pulls it tight)
            Vector3f pole = part == 4 ? new Vector3f(r ? -1.3f : 1.3f, 0.55f + 0.3f * MathHelper.cos(a), 0.4f - 0.4f * MathHelper.cos(a)) : new Vector3f(r ? -0.8f : 0.8f, 0.6f, 0.4f);
            Animator.reach(out, r ? Bone.RIGHT_ARM : Bone.LEFT_ARM, r ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, r ? RIGHT : LEFT, limb.transformPosition(to), inv, w, pole);
        }
        wound(h, out, limb, part, t, round(at, rx, y, rz), left && t.tight <= 0 ? Ragdoll.LH : Ragdoll.RH, round(at, rx + HELD, y, rz + HELD), w);
    }

    /** Where it starts along each part, how much further each turn goes, how wide the strip is, and how many times round (pixels). */
    private static final float[] Y0 = {0.9f, 0.9f, 3.6f, 3.6f, 3.4f}, STEP = {0.8f, 0.8f, 1, 1, 1.25f};
    private static final float WIDE = 2.6f, ARM_ROUND = 0.6f;
    private static final int ROUNDS = 3;
    /** How far past the middle of the roll the hand's end is (the fingers are round it). */
    private static final float HELD = 0.3f;

    /** How far on the winding is: turns so far, how far into this one, the angle the roll's at (from the front, round by the left), pulled tight. */
    private static final class Turn {
        final float turns, in, at, tight;

        Turn(float k, int pulls) {
            float x = MathHelper.clamp(k / 0.86f, 0, 1) * ROUNDS, f = x >= ROUNDS ? 0 : x - MathHelper.floor(x);
            tight = smooth((k - 0.86f) / 0.08f);
            in = f;
            turns = MathHelper.floor(x) + f - 0.05f * MathHelper.sin(f * MathHelper.PI * 4); // (a beat slower where it changes hands)
            at = (turns - MathHelper.floor(x)) * MathHelper.PI * 2 + pulls * tight * 1.1f; // (pulled tight to the side of the hand that has it)
        }
    }

    private static Vector3f round(float a, float rx, float y, float rz) {
        return new Vector3f(rx * MathHelper.sin(a), y, -rz * MathHelper.cos(a));
    }

    /** The part being seen to: its own frame in the model (pixels), down the middle of it. */
    private static Matrix4f limb(Pose p, int part) {
        if (part == 4) return Animator.armFrame(p);
        boolean right = (part & 1) == 1;
        if (part >= 2) return Animator.armFrame(p).translate(right ? -5 : 5, 2, 0).rotate(Rig.euler(p, right ? Bone.RIGHT_ARM : Bone.LEFT_ARM)).translate(right ? -1 : 1, 4, 0)
            .rotateX(-p.rad(right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, Pose.PITCH)).translate(0, -4, 0);
        return new Matrix4f().translate(p.offset[0], p.offset[1], p.offset[2]).translate(0, Rig.FEET_Y, 0).rotate(Rig.euler(p, Bone.ROOT)).translate(0, -Rig.FEET_Y, 0)
            .translate(right ? -1.9f : 1.9f, 12, 0).rotate(Rig.euler(p, right ? Bone.RIGHT_LEG : Bone.LEFT_LEG));
    }

    /** Where the roll and its strip are, for the drawing of them. */
    private static void wound(Has h, Pose out, Matrix4f limb, int part, Turn t, Vector3f roll, int hand, Vector3f held, float w) {
        float hx = (part == 4 ? 4 : 2) + 0.55f, hz = 2.55f, a = (float) Math.atan2(roll.x, -roll.z), lag = 0.85f - 0.35f * t.tight;
        h.covered = Math.max(0, t.turns * 4 + 0.5f - lag / (MathHelper.PI / 2));
        float b = a - lag, sx = MathHelper.sin(b), sz = -MathHelper.cos(b), out1 = Math.min(hx / Math.max(1e-3f, Math.abs(sx)), hz / Math.max(1e-3f, Math.abs(sz)));
        h.to = limb.transformPosition(new Vector3f(sx * out1, Y0[part] + STEP[part] * h.covered / 4 + WIDE / 2, sz * out1));
        h.along = limb.transformDirection(new Vector3f(0, 1, 0)).normalize();
        Vector3f at = limb.transformPosition(new Vector3f(roll));
        if (w > 0) { // (never further out than the hand has got)
            Vector3f short1 = Ragdoll.joints(out)[hand].sub(limb.transformPosition(new Vector3f(held)), new Vector3f());
            at.add(short1.mul(Math.max(0, 1 - 0.6f / Math.max(0.6f, short1.length()))));
        }
        h.size = 1 - 0.42f * MathHelper.clamp(t.turns / ROUNDS, 0, 1);
        h.roll = new Matrix4f().translate(at).rotate(limb.getUnnormalizedRotation(new Quaternionf())).rotateY(-a);
        h.from = at;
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
        if (e.isInvisible() || Rig.current == null) return;
        if (Fight.previewing && e == MinecraftClient.getInstance().player) { // (the deck's: with the weapon the move's for, whatever they've on them)
            ItemStack s = ArmsForm.sample(net.pglol.kata.WeaponMoves.of(Fight.previewMove));
            if (s.isEmpty()) return;
            MatrixStack body = new MatrixStack();
            Rig.root(body, Rig.current);
            Rig.chest(body, Rig.current);
            Has show = new Has();
            show.free = 1;
            show.guard = ArmsForm.held(e);
            held(ms, vcp, light, e, show, new Now(WEAPON, s, 1, 0, -1, ItemStack.EMPTY), getContextModel(), body.peek().getPositionMatrix());
            return;
        }
        Has h = seen(e.getId());
        if (h == null) return;
        PlayerEntityModel<T> model = getContextModel();
        // The chest's own frame (blocks): what's worn goes with it.
        MatrixStack body = new MatrixStack();
        Rig.root(body, Rig.current);
        Rig.chest(body, Rig.current);
        Matrix4f chest = body.peek().getPositionMatrix();
        Now n = now(h);
        for (int i = 0; i < 4; i++) {
            ItemStack s = n.slot == i ? n.stack : i == h.was && h.at != 0 && Fight.secs(h.at) < 1.5f && h.out != i && n.slot != i && h.four[i].isEmpty() ? h.wasOf : h.four[i];
            if (i == WEAPON && !s.isEmpty() && Arms.of(s) instanceof Arms.Weapon w && w.sheath() != null && shows(w.worn()) && (n.slot != i || w.worn().on().equals("hip"))) // (its scabbard: at the hip it's there whether it's in it or not; over a spear's blade it's off while that's out)
                part(ms, vcp, light, w.sheath(), new Matrix4f(chest).mul(wornAt(w.worn())).scale(w.worn().scale() * w.scale()));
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
            if (n.slot == HEAL && h.roll != null && h.wrapW > 0.05f) { // (being wound: wherever it's got to, the strip coming off it)
                ms.push();
                put(ms, blocks(h.roll).scale(h.size, 0.64f, h.size));
                mc.getItemRenderer().renderItem(n.stack, ModelTransformationMode.NONE, light, OverlayTexture.DEFAULT_UV, ms, vcp, e.getWorld(), e.getId());
                ms.pop();
                return;
            }
            if (n.stack.getItem() instanceof net.pglol.kata.BandageItem) { // (in the fist: across the palm in the curl of the fingers, the hand still seen round it)
                MatrixStack arm = new MatrixStack();
                model.setArmAngle(Arm.RIGHT, arm);
                var cubes = ((ModelPartAccessor) (Object) model.rightArm).kata$cuboids();
                arm.translate(cubes.isEmpty() ? 0 : (cubes.get(0).minX + cubes.get(0).maxX) / 32, 9.5f / 16, -1.8f / 16);
                ms.push();
                put(ms, new Matrix4f(arm.peek().getPositionMatrix()).rotateZ(90 * DEG).scale(0.7f));
                mc.getItemRenderer().renderItem(n.stack, ModelTransformationMode.NONE, light, OverlayTexture.DEFAULT_UV, ms, vcp, e.getWorld(), e.getId());
                ms.pop();
                return;
            }
            boolean left = false;
            if (n.slot == TOOL && n.round < 0.999f) { // on its way from the belt, or back to it
                MatrixStack arm = new MatrixStack();
                model.setArmAngle(Arm.RIGHT, arm);
                arm.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90));
                arm.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
                arm.translate(1 / 16f, 0.125f, -0.625f);
                mc.getItemRenderer().getModel(n.stack, e.getWorld(), e, e.getId()).getTransformation().getTransformation(ModelTransformationMode.THIRD_PERSON_RIGHT_HAND).apply(false, arm);
                Matrix4f to = arm.peek().getPositionMatrix(), from = new Matrix4f(chest).mul(wornAt(worn(TOOL, n.stack)));
                float took = smooth(n.round / 0.25f), much = MathHelper.lerp(smooth(n.round), worn(TOOL, n.stack).scale(), to.getScale(new Vector3f()).x);
                draw(ms, vcp, light, e, n.stack, at(from.getTranslation(new Vector3f()).lerp(to.getTranslation(new Vector3f()), took), from.getUnnormalizedRotation(new Quaternionf()).slerp(to.getUnnormalizedRotation(new Quaternionf()), smooth(n.round))), much, null, false);
                return;
            }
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
            arm.translate(mid / 16, (9 - (w.stance().equals("staff") ? 1.1f * h.cane.w : 0)) / 16f, 0); // (a long one well down in the fist, the fingers past it)
            Matrix4f hand = arm.peek().getPositionMatrix();
            Vector3f pos = hand.getTranslation(new Vector3f());
            Quaternionf turn = hand.getUnnormalizedRotation(new Quaternionf()).rotateX((-90 + h.wrist) * DEG);
            float left = w.both() ? 0 : smooth((ArmsForm.left(e) - 0.3f) / 0.4f);
            if (left > 0) { // (stood the other way round: in the other hand, or on its way there)
                MatrixStack other = new MatrixStack();
                model.setArmAngle(Arm.LEFT, other);
                var lc = ((ModelPartAccessor) (Object) model.leftArm).kata$cuboids();
                other.translate(lc.isEmpty() ? 0 : (lc.get(0).minX + lc.get(0).maxX) / 32, 9 / 16f, 0);
                Matrix4f lh = other.peek().getPositionMatrix();
                pos.lerp(lh.getTranslation(new Vector3f()), left);
                turn.slerp(lh.getUnnormalizedRotation(new Quaternionf()).rotateX((-90 + h.wrist) * DEG), left);
            }
            if (w.stance().equals("staff") && h.cane.w > 0) h.cane.stand(pos, turn, along(h.cane.up(pos)));
            if (h.guard > 0.01f) {
                Vector3f own = ArmsForm.dir(e), dir = guard(w.stance(), 0)[1];
                if (own != null) turn.slerp(chest.getUnnormalizedRotation(new Quaternionf()).mul(edge(own)), h.guard);
                else if (net.pglol.kata.WeaponMoves.named(w.moves()) == null) turn.slerp(chest.getUnnormalizedRotation(new Quaternionf()).mul(along(dir)), h.guard);
            }
            if (h.set != null && h.setW > 0) turn.slerp(chest.getUnnormalizedRotation(new Quaternionf()).mul(h.set), h.setW);
            float[] hr = w.hold().rot(), hp = w.hold().pos();
            turn.mul(new Quaternionf().rotationZYX(hr[2] * DEG, hr[1] * DEG, hr[0] * DEG));
            float scale = w.hold().scale();
            if (round < 0.999f && shows(w.worn())) {
                Matrix4f on = new Matrix4f(chest).mul(wornAt(w.worn()));
                float took = smooth(n.round / 0.18f); // (the hand closing on it; from there on it goes where the hand goes)
                pos = on.getTranslation(new Vector3f()).lerp(pos, took * h.free);
                turn = on.getUnnormalizedRotation(new Quaternionf()).slerp(turn, h.free);
                scale = MathHelper.lerp(Math.min(smooth(n.round * 1.6f), h.free), w.worn().scale(), scale);
            }
            Matrix4f is = at(pos, turn).translate(hp[0] / 16, hp[1] / 16, hp[2] / 16);
            if (round > 0.999f && h.cane.w < 0.5f && !w.both() && w.tail() == null && ArmsForm.carried(e) && !Finish.on(e.getId()) && !Duels.on(e.getId())) h.cane.clear(e, MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false), is, scale / w.hold().scale(), n.stack);
            draw(ms, vcp, light, e, n.stack, is, scale, round > 0.2f ? h : null, side == 1);
        }
    }

    /** Pointing this way, its edge leading as it would swung there from straight up. */
    private static Quaternionf edge(Vector3f dir) {
        return new Quaternionf().rotationTo(new Vector3f(0, -1, 0), dir).rotateX((float) Math.PI);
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
        part(ms, vcp, light, t.model(), end);
    }

    /** Something that goes with a weapon and isn't one itself: the other half of it, or what it's kept in. */
    private static void part(MatrixStack ms, VertexConsumerProvider vcp, int light, net.minecraft.util.Identifier model, Matrix4f at) {
        MinecraftClient mc = MinecraftClient.getInstance();
        BakedModel m = ((net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager) mc.getBakedModelManager()).getModel(model);
        if (m == null) return;
        ms.push();
        put(ms, at);
        ms.translate(-0.5f, -0.5f, -0.5f);
        mc.getBlockRenderManager().getModelRenderer().render(ms.peek(), vcp.getBuffer(RenderLayer.getEntityCutout(net.minecraft.client.texture.SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE)), null, m, 1, 1, 1, light, OverlayTexture.DEFAULT_UV);
        ms.pop();
    }

    /** A weapon on the ground: flat where it lies, turning over on its way down (nothing hovers). False: not one. */
    public static boolean lying(ItemEntity e, float td, MatrixStack ms, VertexConsumerProvider vcp, int light) {
        Arms.Weapon w = Arms.of(e.getStack());
        if (w == null) {
            if (Arms.Left.of(e) != Arms.Left.TOP) return false;
            ms.push(); // (something small, left on top of something: it lies there too)
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-e.getYaw()));
            ms.translate(0, 0.04f, -0.95f);
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(Math.floorMod(e.getUuid().hashCode(), 90)));
            boolean roll = e.getStack().getItem() instanceof net.pglol.kata.BandageItem;
            if (roll) ms.translate(0, 0.05f, 0);
            else ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
            ms.scale(0.55f, 0.55f, 0.55f);
            MinecraftClient.getInstance().getItemRenderer().renderItem(e.getStack(), ModelTransformationMode.NONE, light, OverlayTexture.DEFAULT_UV, ms, vcp, e.getWorld(), e.getId());
            ms.pop();
            return true;
        }
        Arms.Left left = Arms.Left.of(e);
        if (left != null) {
            WeaponMoves.Set set = WeaponMoves.of(e.getStack());
            float k = 0.9375f * w.hold().scale(), px = k * w.scale() / 16, tip = (set != null && set.json().has("tip") ? set.json().get("tip").getAsFloat() : 14) * 0.9375f / 16;
            float butt = set != null && set.json().has("both_ends") ? tip : 4 * px;
            Matrix4f at = new Matrix4f().rotateY(-e.getYaw() * DEG);
            switch (left) {
                case TOP -> at.translate(0, 0.07f, -0.95f).rotateY((25 + Math.floorMod(e.getUuid().hashCode(), 50)) * DEG).rotateX(90 * DEG);
                case LEAN -> { // the far end on the floor, the grip up by the wall
                    float lean = 11 * DEG, s = MathHelper.sin(lean), c = MathHelper.cos(lean);
                    at.translate(0.1f, tip * c + 0.01f, -0.42f + (butt * s) + 0.04f).rotateX((float) Math.PI - lean);
                }
                case RACK -> at.translate((tip - butt) * 0.5f, 0.45f + 0.06f, -0.5f - 12.2f / 16).rotateZ(90 * DEG);
            }
            ms.push();
            draw(ms, vcp, light, e, e.getStack(), at, k, null, false);
            ms.pop();
            return true;
        }
        float air = e.isOnGround() ? 0 : (e.age + td) * 31, yaw = Math.floorMod(e.getUuid().hashCode(), 360);
        ms.push();
        draw(ms, vcp, light, e, e.getStack(), new Matrix4f().translate(0, 0.07f, 0).rotateY(yaw * DEG).rotateX((90 + air) * DEG), 0.9375f * w.hold().scale(), null, false);
        ms.pop();
        return true;
    }

    /** A frame in pixels, in blocks. */
    private static Matrix4f blocks(Matrix4f m) {
        Matrix4f b = new Matrix4f(m);
        return b.setTranslation(m.m30() / 16, m.m31() / 16, m.m32() / 16);
    }

    private static void put(MatrixStack ms, Matrix4f m) {
        ms.peek().getPositionMatrix().mul(m);
        ms.peek().getNormalMatrix().mul(new org.joml.Matrix3f().set(m.getUnnormalizedRotation(new Quaternionf())));
    }

    private static final int[][] LIMBS = {{Ragdoll.RS, Ragdoll.RE}, {Ragdoll.RE, Ragdoll.RH}, {Ragdoll.LS, Ragdoll.LE}, {Ragdoll.LE, Ragdoll.LH}, {Ragdoll.NECK, Ragdoll.PELVIS}};

    /** The arms and the body that's drawn now, in the world: from, to. */
    private static Vec3d[][] solid(Matrix4f model, Vec3d cam) {
        Vector3f[] j = Ragdoll.joints(Rig.current);
        Vec3d[][] out = new Vec3d[LIMBS.length][2];
        for (int i = 0; i < out.length; i++) for (int k = 0; k < 2; k++) {
            Vector3f p = model.transformPosition(new Vector3f(j[LIMBS[i][k]]).div(16));
            out[i][k] = cam.add(p.x, p.y, p.z);
        }
        return out;
    }

    /** The loose end lies up against an arm, or slides off round it; never through it. */
    private static void lean(Has h, Vec3d on, float len, Vec3d[][] body) {
        for (int i = 0; i < body.length; i++) {
            Vec3d a = body[i][0], ab = body[i][1].subtract(a);
            double thick = i == 4 ? 0.235 : 0.185, l2 = Math.max(1e-6, ab.lengthSquared()); // (an arm's 4 across, with half the thickness of the stick)
            for (float t = 0.55f; t < 1.7f; t += 0.27f) {
                Vec3d p = on.add(h.end.subtract(on).multiply(t)), off = p.subtract(a.add(ab.multiply(MathHelper.clamp(p.subtract(a).dotProduct(ab) / l2, 0, 1))));
                double d = off.length();
                if (d >= thick || d < 1e-5) continue;
                Vec3d to = h.end.add(off.multiply((thick - d) / d / t)), dir = to.subtract(on);
                Vec3d now = on.add(dir.multiply(len / Math.max(1e-4, dir.length())));
                h.endWas = h.endWas.add(now.subtract(h.end)).lerp(now, 0.06); // (no bounce off it, and it drags a little)
                h.end = now;
            }
        }
    }

    private static java.util.function.BooleanSupplier sun;

    /** Iris (if it's there) is drawing the shadows just now, from where the sun is. */
    static boolean shadows() {
        if (sun == null) {
            sun = () -> false;
            if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris")) try {
                Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object api = c.getMethod("getInstance").invoke(null);
                var is = c.getMethod("isRenderingShadowPass");
                sun = () -> {
                    try {
                        return (boolean) is.invoke(api);
                    } catch (ReflectiveOperationException e) {
                        return false;
                    }
                };
            } catch (ReflectiveOperationException | LinkageError ignored) { }
        }
        return sun.getAsBoolean();
    }

    /** The loose end, on its chain (a weight on a string, in the world): which way it hangs now, in the model's space. */
    private static Vector3f swing(Matrix4f model, Vector3f hinge, Has h, float length) {
        if (shadows()) return h.hung == null ? new Vector3f(0, 1, 0) : new Vector3f(h.hung); // (drawn from the sun: as it was from here)
        Vec3d cam = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
        Vector3f top = model.transformPosition(new Vector3f(hinge));
        Vec3d on = cam.add(top.x, top.y, top.z);
        float len = length * model.getScale(new Vector3f()).x;
        long now = Clock.now();
        float dt = Math.min(0.05f, (now - h.swung) / 1e9f);
        Vec3d[][] body = solid(model, cam);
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
                lean(h, on, len, body);
            }
        }
        Vec3d d = h.end.subtract(on);
        Vector3f out = new Vector3f((float) d.x, (float) d.y, (float) d.z);
        return new Vector3f(h.hung = new org.joml.Matrix3f().set(model).invert().transform(out).normalize());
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
            float q = h.band[part] > now ? ROUNDS * 4 + 0.5f : going && h.roll != null ? h.covered : 0;
            if (q < 0.04f) continue;
            if (vc == null) vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(CLOTH));
            ms.push();
            if (part == 4) {
                put(ms, chest);
                wraps(ms, vc, -4, 4, part, q, light);
            } else {
                boolean right = (part & 1) == 1, arm = part >= 2;
                ModelPart limb = arm ? right ? model.rightArm : model.leftArm : right ? model.rightLeg : model.leftLeg;
                var cubes = ((ModelPartAccessor) (Object) limb).kata$cuboids();
                float x0 = cubes.isEmpty() ? -2 : cubes.get(0).minX, x1 = cubes.isEmpty() ? 2 : cubes.get(0).maxX;
                if (arm) {
                    model.setArmAngle(right ? Arm.RIGHT : Arm.LEFT, ms);
                    wraps(ms, vc, x0, x1, part, q, light);
                } else {
                    Rig.root(ms, Rig.current);
                    limb.rotate(ms);
                    wraps(ms, vc, x0, x1, part, q, light);
                }
            }
            ms.pop();
        }
        if (h.kind == 0 && h.wrapEnd == 0 && h.wrapW > 0.4f && h.roll != null) {
            // Pulled out straight from where it's got to, to the roll; narrower the harder it's pulled.
            Vector3f a = new Vector3f(h.to).div(16), b = new Vector3f(h.from).div(16);
            strip(ms, vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(CLOTH)), a, b, h.along, WIDE / 2 / 16, 0xFFFFFFFF, light);
        }
    }

    /** Wound round something, so many sides of it so far: each time round a little further along, and over the last. */
    private static void wraps(MatrixStack ms, VertexConsumer vc, float x0, float x1, int part, float sides, int light) {
        var e = ms.peek();
        Matrix4f m = e.getPositionMatrix();
        for (int j = 0; j < sides; j++) {
            float f = Math.min(1, sides - j), o = 0.42f + 0.02f * j, y0 = Y0[part] + STEP[part] * j / 4, y1 = y0 + STEP[part] * f / 4;
            float a = x0 - o, b = x1 + o, c = 2 + o, c2 = c + 0.02f;
            float[] p = switch (j & 3) { case 0 -> new float[] {a, -c, b, -c}; case 1 -> new float[] {b, -c, b, c}; case 2 -> new float[] {b, c, a, c2}; default -> new float[] {a, c2, a, -c}; };
            float qx = MathHelper.lerp(f, p[0], p[2]), qz = MathHelper.lerp(f, p[1], p[3]);
            Vector3f n = e.transformNormal(new Vector3f((j & 3) == 1 ? 1 : (j & 3) == 3 ? -1 : 0, 0, (j & 3) == 0 ? -1 : (j & 3) == 2 ? 1 : 0), new Vector3f());
            float u = f * 0.8f, v = WIDE / 8, shade = j / 4 % 2 == 0 ? 1 : 0.93f;
            int col = 0xFF000000 | (int) (255 * shade) * 0x10101;
            vc.vertex(m, p[0] / 16, y0 / 16, p[1] / 16).color(col).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n.x, n.y, n.z);
            vc.vertex(m, qx / 16, y1 / 16, qz / 16).color(col).texture(u, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n.x, n.y, n.z);
            vc.vertex(m, qx / 16, (y1 + WIDE) / 16, qz / 16).color(col).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n.x, n.y, n.z);
            vc.vertex(m, p[0] / 16, (y0 + WIDE) / 16, p[1] / 16).color(col).texture(0, v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n.x, n.y, n.z);
        }
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
