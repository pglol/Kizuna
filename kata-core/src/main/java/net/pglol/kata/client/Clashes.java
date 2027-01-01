package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Fighting;
import net.pglol.kata.WeaponMoves;
import net.pglol.kata.rig.Pose;
import net.pglol.kata.rig.Bone;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Two blows thrown at each other, met (Fighting.clash): both go all the way to the one point between them, whatever each is thrown with: a fist, a
 * foot, a weapon; they're pressed there against each other, neither giving, till the server throws the two of them apart.
 */
final class Clashes {
    private Clashes() {}

    private static final class Meet {
        final int a, b;
        final int[] how = new int[2];
        final long at = Clock.now();
        final Vec3d mid, way;
        final float hold;
        boolean rang;
        int ground;

        Meet(int a, int b, int ha, int hb, Vec3d mid, Vec3d way, float hold) {
            this.a = a;
            this.b = b;
            how[0] = ha;
            how[1] = hb;
            this.mid = mid;
            this.way = way;
            this.hold = hold;
        }

        float t() {
            return (Clock.now() - at) / 1e9f;
        }
    }

    private static final List<Meet> MEETS = new ArrayList<>();
    /** What each of them was throwing, told just before (see KataNet.CLASH_WITH): the move | its right limb << 8 | ticks they're pressed there << 9. */
    private static final Map<Integer, Integer> WITH = new HashMap<>();
    /** Till it meets; and it letting go. */
    private static final float IN = 0.075f, OFF = 0.26f;

    static void with(int id, int how) {
        if (WITH.size() > 64) WITH.clear();
        WITH.put(id, how);
    }

    static void heard(Entity a, Entity b) {
        int ha = WITH.getOrDefault(a.getId(), 1 << 8 | 8 << 9), hb = WITH.getOrDefault(b.getId(), 1 << 8 | 8 << 9);
        Vec3d way = b.getPos().subtract(a.getPos()).multiply(1, 0, 1);
        way = way.lengthSquared() < 1e-4 ? Vec3d.fromPolar(0, a.getYaw()) : way.normalize();
        MEETS.removeIf(m -> m.t() > 3 || m.a == a.getId() || m.b == a.getId() || m.a == b.getId() || m.b == b.getId());
        MEETS.add(new Meet(a.getId(), b.getId(), ha, hb, a.getPos().add(b.getPos()).multiply(0.5).add(0, (high(ha) + high(hb)) / 2, 0), way, (ha >> 9) / 20f));
    }

    private static Meet of(int id) {
        for (Meet m : MEETS) if ((m.a == id || m.b == id) && m.t() < m.hold + OFF) return m;
        return null;
    }

    /** Pressed there: nobody's going anywhere. */
    static boolean on(int id) {
        Meet m = of(id);
        return m != null && m.t() < m.hold;
    }

    private static Fighting.Move move(int how) {
        return Fighting.MOVES[Math.min(how & 255, Fighting.MOVES.length - 1)];
    }

    /** How high up it would have landed. */
    private static double high(int how) {
        return switch (move(how).path()) {
            case UPPER -> 1.2;
            case OVERHAND, SUPERMAN -> 1.5;
            case ELBOW, BACKFIST, HOOK -> 1.42;
            case ROUNDHOUSE, DROPKICK -> 1.15;
            case FRONT_KICK, SIDE_KICK, BACK_KICK, KNEE -> 0.95;
            case LOW_KICK -> 0.6;
            default -> 1.38;
        };
    }

    private static final String FIST = "c20,-52,2 h-6,46 a-92,-36,0,10 l10,10,-30,84 r44,0,8,10 k-50,0,-6,50", FOOT = "y-38 c-20,22,-10 h12,24 a-20,10,34,60 l-60,-12,-14,80 r-96,0,8,6 k10,0,-8,18",
        ARMS = "c20,-12,0 h-10,10 a-70,-10,10,60 l-70,10,-10,60 r38,0,9,26 k-44,0,-9,44", BACK = "c-20,6,4 h10,-4 a-60,20,40,40 l-40,-10,-34,50 r6,0,8,30 k-22,0,-8,34";

    private static float[] shape(String is) {
        return FinishForm.at(0, "", is).v();
    }

    private static boolean armed(LivingEntity e) {
        WeaponMoves.Set s = ArmsForm.set(e);
        return s != null && ArmsForm.grips(s);
    }

    static void pose(LivingEntity e, float td, Pose out) {
        Meet m = of(e.getId());
        if (m == null || Duels.on(e.getId())) return; // (a battle out of it has them pressed together itself)
        float t = m.t(), in = ease(t / IN), gone = Math.max(0, t - m.hold), w = in * (1 - ease(gone / OFF));
        if (w < 0.004f) return;
        boolean first = e.getId() == m.a, armed = armed(e);
        Entity o = MinecraftClient.getInstance().world == null ? null : MinecraftClient.getInstance().world.getEntityById(first ? m.b : m.a);
        boolean against = o instanceof LivingEntity l && armed(l);
        int how = m.how[first ? 0 : 1];
        Fighting.Move with = move(how);
        boolean leg = !armed && with.leg(), right = (how >> 8 & 1) != 0;
        Vec3d way = first ? m.way : m.way.negate();
        // Neither giving: a slow heave to and fro, the strain of it shaking through them both.
        float held = ease((t - IN) / 0.08f) * (1 - ease(gone / 0.06f));
        double heave = held * (0.06 * Math.sin(t * 11) + 0.012 * Math.sin(t * 71));
        Vec3d at = m.mid.add(m.way.multiply(heave)).add(0, held * 0.012 * Math.sin(t * 83 + 1), 0);
        float[] v = shape(armed ? ARMS : leg ? FOOT : FIST);
        if (!armed && !right) v = FinishForm.mirror(v);
        if (gone > 0) { // thrown off it
            float[] back = shape(BACK);
            if (!right) back = FinishForm.mirror(back);
            float k = ease(gone / 0.12f);
            for (int i = 0; i < v.length; i++) v[i] = MathHelper.lerp(k, v[i], back[i]);
        }
        FinishForm.pose(out, v, w, false);
        // Each as far back from where they meet as what they've thrown is long.
        float yaw = MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw);
        Vec3d is = e.getLerpedPos(td), stood = at.subtract(way.multiply(armed ? 0.86 : leg ? 0.7 : 0.84));
        float stay = in * (1 - ease(gone / 0.1f));
        Vector3f p = Animator.toModel(new Vec3d(stood.x, is.y, stood.z), is, yaw), q = Animator.toModel(is, is, yaw);
        out.offset[0] += MathHelper.clamp(p.x - q.x, -22, 22) * stay;
        out.offset[2] += MathHelper.clamp(p.z - q.z, -22, 22) * stay;
        float on = in * (1 - ease(gone / 0.07f));
        if (armed) weapon(e, out, Animator.toModel(at, is, yaw), on);
        else {
            Vector3f to = Animator.toModel(at.subtract(way.multiply(against ? 0.08 : leg ? 0.02 : 0.05)), is, yaw);
            if (leg) Animator.kickLeg(out, right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, right ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN, new Vector3f(right ? -1.9f : 1.9f, 12, 0), to, root(out).invert(), on, new Vector3f(0, -0.3f, -1));
            else Animator.reach(out, right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, new Vector3f(right ? -5 : 5, 2, 0), to, Animator.armFrame(out).invert(), on, new Vector3f(right ? -0.8f : 0.8f, 1, 0.3f));
        }
        if (first) sparks(m, at, armed, against, t);
    }

    /** Held in both hands low on their right and laid across to this point (the model's), where the other's crosses it. */
    static void weapon(LivingEntity e, Pose out, Vector3f to, float w) {
        WeaponMoves.Set set = ArmsForm.set(e);
        if (w < 0.01f || set == null) return;
        float[] v = ArmsForm.guard(set);
        Vector3f g = new Vector3f(-3.2f, 6.2f, -7.6f), d = Animator.armFrame(out).invert().transformPosition(new Vector3f(to)).sub(g);
        if (d.z > -1) d.z = -1;
        d.normalize();
        v[FinishForm.G] = g.x;
        v[FinishForm.G + 1] = g.y;
        v[FinishForm.G + 2] = g.z;
        v[FinishForm.D] = d.x;
        v[FinishForm.D + 1] = d.y;
        v[FinishForm.D + 2] = d.z;
        v[FinishForm.G_ON] = v[FinishForm.O_ON] = 1;
        ArmsForm.pressed(e, v, w);
        FinishForm.grip(out, v, w);
    }

    private static Matrix4f root(Pose p) {
        return new Matrix4f().translate(p.offset[0], p.offset[1], p.offset[2]).translate(0, 24, 0).rotate(new Quaternionf().rotationZYX((float) Math.toRadians(p.get(Bone.ROOT, Pose.ROLL)),
            (float) Math.toRadians(p.get(Bone.ROOT, Pose.YAW)), (float) Math.toRadians(p.get(Bone.ROOT, Pose.PITCH)))).translate(0, -24, 0);
    }

    private static void sparks(Meet m, Vec3d at, boolean armed, boolean against, float t) {
        var w = MinecraftClient.getInstance().world;
        if (w == null) return;
        var r = w.random;
        if (!m.rang && t >= IN * 0.8f) { // now: they've met
            m.rang = true;
            for (int i = 0; i < (armed || against ? 26 : 9); i++) w.addParticle(net.pglol.kata.KataFx.SPARK, at.x, at.y, at.z, (r.nextDouble() - 0.5) * 1.1, (r.nextDouble() - 0.3) * 0.7, (r.nextDouble() - 0.5) * 1.1);
            w.addParticle(net.pglol.kata.KataFx.STAR, at.x, at.y, at.z, 0, 0, 0);
            if (armed || against) w.playSound(at.x, at.y, at.z, net.minecraft.sound.SoundEvents.BLOCK_ANVIL_LAND, net.minecraft.sound.SoundCategory.PLAYERS, 0.35f, 1.7f, false);
            w.playSound(at.x, at.y, at.z, net.minecraft.sound.SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, net.minecraft.sound.SoundCategory.PLAYERS, 0.9f, 0.6f, false);
        }
        // Weapon on weapon, ground against each other as long as they're held.
        int n = armed && against && t < m.hold ? (int) ((t - IN) / 0.04f) : 0;
        if (n > m.ground) {
            m.ground = n;
            for (int i = 0; i < 2; i++) w.addParticle(net.pglol.kata.KataFx.SPARK, at.x, at.y, at.z, (r.nextDouble() - 0.5) * 0.5, r.nextDouble() * 0.4, (r.nextDouble() - 0.5) * 0.5);
            if (n % 4 == 1) w.playSound(at.x, at.y, at.z, net.minecraft.sound.SoundEvents.BLOCK_GRINDSTONE_USE, net.minecraft.sound.SoundCategory.PLAYERS, 0.16f, 1.7f, false);
        }
    }

    private static float ease(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
