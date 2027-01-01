package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Duel;
import net.pglol.kata.Fighting;
import net.pglol.kata.KataNet;
import net.pglol.kata.WeaponMoves;
import net.pglol.kata.rig.Pose;

import java.util.ArrayList;
import java.util.List;

/**
 * The clash battle on this side (see Duel): the two bodies through it (locked together, then each blow and the getting out of its way, both
 * going the way of the one key), the keys you're to press, and the view of it.
 */
final class Duels {
    private Duels() {}

    private static final class Scene {
        int by, on, round, blows;
        final int[] keys = new int[3], did = new int[3];
        /** What came of each blow: 1 thrown true, 2 got out of the way of; when it was told. */
        final int[] came = new int[3];
        final long[] at = new long[3];
        Vec3d mid;
        float yaw;
        long began, wonAt;
        boolean won, byWon, kick, heard;
        final boolean[] rang = new boolean[3];

        float s() {
            return secs(began);
        }

        float lock() {
            return Duel.lock(round) / 20f;
        }

        float pace() {
            return Duel.pace(round) / 20f;
        }

        /** The blow that's being waited on (3: none left). */
        int now() {
            float t = s() - lock();
            return t < 0 ? 0 : Math.min(3, (int) (t / pace()));
        }
    }

    private static final float LANDS = Duel.LANDS / 20f, LAST = Duel.LAST / 20f;
    private static final List<Scene> SCENES = new ArrayList<>();

    private static float secs(long at) {
        return (Clock.now() - at) / 1e9f;
    }

    static void heard(KataNet.DuelOf m) {
        Scene s = null;
        for (Scene q : SCENES) if (q.by == m.by() && q.on == m.on() || q.by == m.on() && q.on == m.by()) s = q;
        if (m.kind() == Duel.ROUND) {
            SCENES.removeIf(q -> q.by == m.by() || q.on == m.on() || q.by == m.on() || q.on == m.by());
            s = new Scene();
            s.by = m.by();
            s.on = m.on();
            s.round = m.round();
            for (int i = 0; i < 3; i++) s.keys[i] = m.what() >> i * 2 & 3;
            s.mid = new Vec3d(m.x(), m.y(), m.z());
            s.yaw = m.yaw();
            s.began = Clock.now();
            SCENES.add(s);
            for (int i = 0; i < 4; i++) DOWN[i] = true; // (a key still held from before is no answer)
            return;
        }
        if (s == null) return;
        switch (m.kind()) {
            case Duel.BLOW -> {
                int i = m.what() & 3;
                if (i > 2) return;
                s.came[i] = m.what() >> 2 & 3;
                s.at[i] = Clock.now();
                s.blows = i + 1;
            }
            case Duel.WON -> {
                s.won = true;
                s.byWon = (m.what() & 1) != 0;
                s.kick = (m.what() & 2) != 0;
                s.wonAt = Clock.now();
            }
            default -> SCENES.remove(s);
        }
    }

    private static Scene of(int id) {
        for (Scene s : SCENES) {
            if (s.by != id && s.on != id) continue;
            // (Whoever's lost it is off through the air from the moment it lands.)
            if (s.won && secs(s.wonAt) > LAST - 0.02f && (s.by == id) != s.byWon) return null;
            return s;
        }
        return null;
    }

    static boolean on(int id) {
        return of(id) != null;
    }

    private static Scene mine() {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        return p == null ? null : of(p.getId());
    }

    // ---- the keys

    private static final boolean[] DOWN = new boolean[4];

    private static KeyBinding key(int way) {
        var o = MinecraftClient.getInstance().options;
        return way == Duel.HIGH ? o.forwardKey : way == Duel.LEFT ? o.leftKey : way == Duel.LOW ? o.backKey : o.rightKey;
    }

    static void frame(MinecraftClient mc) {
        if (mc.world == null || SCENES.isEmpty()) return;
        SCENES.removeIf(s -> s.won ? secs(s.wonAt) > LAST + 0.75f : s.s() > s.lock() + 3 * s.pace() + 4);
        for (Scene s : SCENES) {
            for (int i = 0; i < s.blows; i++) if (!s.rang[i] && secs(s.at[i]) > LANDS - 0.05f) {
                s.rang[i] = true;
                mc.world.playSound(s.mid.x, s.mid.y + 1.2, s.mid.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.8f, 0.95f + 0.07f * s.round, false);
                if (s == mine() && s.came[i] == 1) ImpactFrames.jolt(s.keys[i] == Duel.LEFT ? 2.4f : s.keys[i] == Duel.RIGHT ? -2.4f : 0, s.keys[i] == Duel.LOW ? 2 : -1.6f, 0.8f);
            }
            if (s.won && !s.heard && secs(s.wonAt) > LAST) {
                s.heard = true;
                Vec3d way = Vec3d.fromPolar(0, s.byWon ? s.yaw : s.yaw + 180);
                if (s == mine() || mc.player != null && (mc.player.getId() == s.by || mc.player.getId() == s.on)) {
                    ImpactFrames.jolt(3.5f, -4, 1.5f);
                    ImpactFrames.hit(s.mid.add(way.multiply(0.3)).add(0, 1.2, 0), 1.5f, mc.player.getId() == (s.byWon ? s.by : s.on) ? ImpactFrames.ATTACKER : ImpactFrames.VICTIM);
                }
            }
            for (int id : new int[] {s.by, s.on}) if (of(id) == s && mc.world.getEntityById(id) instanceof LivingEntity e) {
                float y = MathHelper.lerpAngleDegrees(smooth(s.s() / 0.12f), e.bodyYaw, id == s.on ? s.yaw + 180 : s.yaw);
                e.bodyYaw = e.prevBodyYaw = e.headYaw = e.prevHeadYaw = y;
                if (e != mc.player) {
                    e.setPitch(0);
                    e.prevPitch = 0;
                }
                arm(s, e);
            }
        }
        Scene s = mine();
        if (s == null || s.won || Clock.replaying()) return;
        for (int k = 0; k < 4; k++) {
            boolean down = key(k).isPressed() && mc.currentScreen == null, fresh = down && !DOWN[k];
            DOWN[k] = down;
            int i = s.now();
            if (!fresh || i > 2 || s.did[i] != 0 || s.s() < s.lock() - 0.12f) continue;
            s.did[i] = k == s.keys[i] ? 1 : -1;
            Fight.send(KataNet.CLASH_KEY, s.round << 2 | i, k);
            mc.player.playSound(s.did[i] > 0 ? SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value() : SoundEvents.BLOCK_WOOL_HIT, 0.7f, s.did[i] > 0 ? 1.5f + 0.15f * i : 0.6f);
        }
    }

    /** Your own feet kept where the scene has them. */
    static void tick(MinecraftClient mc) {
        if (mc.world == null) {
            SCENES.clear();
            return;
        }
        Scene s = mine();
        if (s == null) return;
        ClientPlayerEntity p = mc.player;
        Vec3d off = stood(s, p.getId() == s.by).subtract(p.getPos());
        p.setVelocity(off.x * 0.6, Math.min(0, p.getVelocity().y), off.z * 0.6);
        p.setSprinting(false);
        p.fallDistance = 0;
    }

    private static Vec3d stood(Scene s, boolean by) {
        return s.mid.add(Vec3d.fromPolar(0, s.yaw).multiply(by ? -Duel.GAP / 2 : Duel.GAP / 2));
    }

    // ---- the bodies. By way: high, left, low, right (the way it goes for whoever's throwing; the other's gone to their own left from one to
    // the left, their right from one to the right, down under a high one, and back off a low one)

    private static float[] shape(String is) {
        return FinishForm.at(0, "", is).v();
    }

    private static final String[] LOAD = {
        "f-.12 c-4,50,6 h4,-44 a-34,64,20,72 l-72,-12,-6,82 r4,0,8,30 k-32,0,-8,36",
        "f-.14 c8,42,0 h-2,-36 a14,0,34,112 l-76,-14,-4,72 r24,0,6,34 k-28,0,-6,38",
        "f-.1 c18,34,-6 h-10,-28 a-46,14,10,96 l-60,-20,-6,88 r34,0,8,50 k-22,0,-6,40",
        "f-.14 c8,-42,0 h-2,36 a-76,14,4,72 l14,0,-34,112 r-28,0,6,38 k24,0,-6,34"
    }, THROW = {
        "f.3 z-.1 c6,-52,-10 h2,42 a-104,-34,14,34 l-54,-10,-6,116 r34,0,8,14 k-40,0,-6,48",
        "f.36 z-.22 c18,-60,4 h-6,50 a-92,-40,0,0 l-42,-10,-6,122 r42,0,6,8 k-50,0,-5,54",
        "f.26 y-40 c-4,26,-14 h8,16 a26,0,40,34 l-74,-10,-6,92 r-52,0,24,4 k12,0,-10,30",
        "f.36 z.22 c18,60,-4 h-6,-50 a-42,10,6,122 l-92,40,0,0 r-50,0,5,54 k42,0,-6,8"
    }, AWAY = {
        "f.06 c52,14,4 h-40,-8 a-70,16,8,112 l-76,-16,-8,108 r-78,0,14,112 k-24,0,-14,96",
        "f-.02 z-.46 c14,-26,-26 h2,20 a-64,12,8,108 l-72,-12,-8,96 r12,0,16,30 k-44,0,-22,62",
        "f-.62 u.3 c26,0,0 h-14,0 a-58,10,30,40 l-58,-10,-30,40 r-46,0,8,66 k-62,0,-8,84",
        "f-.02 z.46 c14,26,26 h2,-20 a-72,12,8,96 l-64,-12,-8,108 r-44,0,22,62 k12,0,-16,30"
    };
    private static final String READY = "c10,14,0 h0,-12 a-60,12,6,106 l-72,-12,-6,88 r14,0,7,28 k-28,0,-7,32", LOOSE = "c14,0,0 h-4,0 a-52,16,8,96 l-52,-16,-8,96 r-20,0,9,46 k-16,0,-9,42",
        LOCK = "f.2 c30,-10,0 h-22,10 a-78,-34,10,64 l-78,34,-10,60 r30,0,8,24 k-52,0,-8,50", LOCK2 = "f.24 c36,12,0 h-26,-12 a-84,-30,10,58 l-74,36,-10,66 r26,0,8,26 k-56,0,-8,56",
        CAUGHT = "f-.16 c-20,26,8 h-34,30 a-30,0,34,40 l-24,0,-34,40 r16,0,8,20 k-16,0,-8,26", WINDED = "f-.2 c44,-6,0 h14,6 a-50,20,0,92 l-50,-20,0,92 r-10,0,8,32 k-24,0,-8,40",
        OPEN = "f-.12 c-14,20,10 h-14,16 a-10,0,50,30 l-16,0,-46,34 r18,0,8,26 k-12,0,-8,34",
        FIST0 = "f-.2 c0,60,-4 h2,-52 a22,0,34,118 l-84,-10,0,30 r30,0,8,36 k-40,0,-8,54", FIST1 = "f.62 c24,-60,2 h-8,50 a-94,-42,0,0 l20,0,-34,70 r48,0,8,6 k-62,0,-6,62",
        FOOT0 = "f-.1 y-30 c-8,24,0 h4,8 a-40,10,20,80 l-60,-12,-8,90 r-112,0,8,116 k6,0,-8,14", FOOT1 = "f.5 y-54 c-30,10,-14 h16,42 a10,0,46,30 l-50,-10,-20,70 r-98,0,10,0 k14,0,-6,10",
        PROUD = "f.3 c6,-14,0 h2,12 a-30,0,14,50 l-36,-8,-10,66 r14,0,8,16 k-20,0,-8,22";

    private static float[] mix(float[] a, float[] b, float k) {
        float[] o = new float[a.length];
        for (int i = 0; i < o.length; i++) o[i] = MathHelper.lerp(k, a[i], b[i]);
        return o;
    }

    private static float[] key(float t, Object... k) {
        FinishForm.At[] run = new FinishForm.At[k.length / 2];
        for (int i = 0; i < run.length; i++) run[i] = new FinishForm.At(((Number) k[2 * i]).floatValue(), k[2 * i + 1] instanceof float[] v ? v : shape((String) k[2 * i + 1]));
        return FinishForm.value(run, t);
    }

    /** What the body's doing now. */
    private static float[] body(Scene s, boolean by) {
        float t = s.s(), lock = s.lock();
        if (s.won) {
            float x = secs(s.wonAt);
            if (by != s.byWon) return key(x, 0, OPEN, 0.3, mix(shape(OPEN), shape(LOOSE), 0.3f), 0.45, OPEN);
            return s.kick ? key(x, 0, READY, 0.24, FOOT0, 0.34, FOOT0, LAST, FOOT1, LAST + 0.16, FOOT1, LAST + 0.5, PROUD, LAST + 0.75, PROUD)
                : key(x, 0, READY, 0.24, FIST0, 0.36, FIST0, LAST, FIST1, LAST + 0.18, FIST1, LAST + 0.5, PROUD, LAST + 0.75, PROUD);
        }
        float sway = MathHelper.sin(t * 13) * 0.5f + 0.5f;
        float[] ready = shape(by ? READY : LOOSE);
        if (s.blows == 0 && t < lock) { // arm against arm, neither giving; then a step apart out of it
            float[] v = mix(shape(LOCK), shape(LOCK2), by ? sway : 1 - sway);
            float out = FinishForm.ease((t - lock + 0.24f) / 0.22f);
            return mix(v, by ? shape(LOAD[s.keys[0]]) : ready, out);
        }
        int next = s.blows;
        // Loaded up for the one that's coming, further as its time comes.
        float[] wait = next > 2 ? ready : by ? mix(ready, shape(LOAD[s.keys[next]]), 0.72f + 0.28f * MathHelper.clamp((t - lock - next * s.pace()) / s.pace(), 0, 1)) : ready;
        if (next == 0) return wait;
        int i = next - 1, way = s.keys[i];
        float x = secs(s.at[i]), back = Math.min(0.5f, s.pace() * 0.9f);
        boolean thrown = (s.came[i] & 1) != 0, away = (s.came[i] & 2) != 0;
        if (x > back) return wait;
        if (by) {
            float[] full = shape(THROW[way]);
            if (!thrown) { // wide of it, and pulled off their feet after it
                full[2] += way == Duel.LEFT ? -0.3f : way == Duel.RIGHT ? 0.3f : 0.12f;
                full[0] += 0.1f;
                full[6] += 16;
                full[9] += 14;
            }
            return key(x, 0, LOAD[way], LANDS * 0.35, LOAD[way], LANDS, full, LANDS + 0.09, full, back, wait);
        }
        if (away) return key(x, 0, ready, LANDS * 0.25, ready, LANDS * 0.85, AWAY[way], LANDS + 0.1, AWAY[way], back, wait);
        if (!thrown) return key(x, 0, ready, LANDS, mix(ready, shape(AWAY[(way + 2) % 4]), 0.4f), back, wait); // the wrong way out of the way of nothing
        return key(x, 0, ready, LANDS, ready, LANDS + 0.05, way == Duel.LOW ? WINDED : CAUGHT, LANDS + 0.13, way == Duel.LOW ? WINDED : CAUGHT, back, wait);
    }

    /** With a weapon it's the weapon's own blows: which of its moves goes this way (the file's "clash": high, left, low, right). */
    private static Fighting.Move move(WeaponMoves.Set set, int way) {
        if (set == null || !set.json().has("clash")) return null;
        String id = set.id() + ":" + set.json().getAsJsonArray("clash").get(way).getAsString();
        for (Fighting.Move m : Fighting.MOVES) if (m.id().equals(id)) return m;
        return null;
    }

    private static void arm(Scene s, LivingEntity e) {
        WeaponMoves.Set set = ArmsForm.set(e);
        if (set == null || e.getId() != s.by || s.won) return;
        int next = s.blows;
        float x = next == 0 ? 9 : secs(s.at[next - 1]);
        if (next > 0 && x < Math.min(0.5f, s.pace() * 0.9f)) {
            Fighting.Move m = move(set, s.keys[next - 1]);
            if (m == null) return;
            // From wound up to its contact as it lands, and on through.
            float at = x < LANDS ? m.contact() * (0.62f + 0.38f * x / LANDS) : m.contact() + (x - LANDS);
            ArmsForm.strike(e, m, at, 0, (s.came[next - 1] & 1) == 0 ? 20 : 0);
        } else if (next < 3 && s.s() > s.lock() - 0.2f) {
            Fighting.Move m = move(set, s.keys[next]);
            if (m != null) ArmsForm.strike(e, m, 0, 0.5f + 0.5f * MathHelper.clamp((s.s() - s.lock() - next * s.pace()) / s.pace(), 0.05f, 1), 0);
        }
    }

    static void pose(LivingEntity e, float td, Pose out) {
        Scene s = of(e.getId());
        if (s == null) return;
        boolean by = e.getId() == s.by;
        float w = smooth((s.round == 0 && !s.won ? s.s() : 1) / 0.12f);
        if (s.won) w *= 1 - smooth((secs(s.wonAt) - LAST - 0.45f) / 0.3f);
        float[] v = body(s, by);
        boolean armed = ArmsForm.set(e) != null;
        if (!armed) FinishForm.pose(out, v, w, false);
        else if (!by || s.won || s.blows == 0 && s.s() < s.lock()) { // the weapon stays in the hands as its stance has it: the rest of the body does it
            Pose full = out.copy();
            FinishForm.pose(full, v, w, false);
            for (var b : new net.pglol.kata.rig.Bone[] {net.pglol.kata.rig.Bone.ROOT, net.pglol.kata.rig.Bone.CHEST, net.pglol.kata.rig.Bone.HEAD, net.pglol.kata.rig.Bone.RIGHT_LEG, net.pglol.kata.rig.Bone.RIGHT_SHIN,
                net.pglol.kata.rig.Bone.LEFT_LEG, net.pglol.kata.rig.Bone.LEFT_SHIN}) out.set(b, full.get(b, Pose.PITCH), full.get(b, Pose.YAW), full.get(b, Pose.ROLL));
            System.arraycopy(full.offset, 0, out.offset, 0, 3);
            out.headFollow = full.headFollow;
        }
        Vec3d way = Vec3d.fromPolar(0, by ? s.yaw : s.yaw + 180), right = new Vec3d(-way.z, 0, way.x), is = e.getLerpedPos(td);
        Vec3d want = stood(s, by).add(way.multiply(v[0])).add(right.multiply(v[2])).add(0, v[1], 0);
        float yaw = MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw);
        var a = Animator.toModel(new Vec3d(want.x, is.y + v[1], want.z), is, yaw);
        var b = Animator.toModel(is, is, yaw);
        out.offset[0] += (a.x - b.x) * w;
        out.offset[1] += (a.y - b.y) * w;
        out.offset[2] += (a.z - b.z) * w;
        // The blow lights up as any does.
        int limb = -1;
        float d = 9;
        boolean end = false;
        if (s.won && by == s.byWon) {
            d = secs(s.wonAt) - LAST;
            limb = s.kick ? StrikeGlow.RIGHT_LEG : StrikeGlow.RIGHT_ARM;
            end = true;
        } else if (!s.won && by && s.blows > 0 && (s.came[s.blows - 1] & 1) != 0) {
            d = secs(s.at[s.blows - 1]) - LANDS;
            int k = s.keys[s.blows - 1];
            limb = k == Duel.LOW ? StrikeGlow.RIGHT_LEG : k == Duel.RIGHT ? StrikeGlow.LEFT_ARM : StrikeGlow.RIGHT_ARM;
        }
        if (limb >= 0 && !armed && d > (end ? -0.3f : -0.12f) && d < (end ? 0.22f : 0.08f)) StrikeGlow.set(e.getId(), limb, end, d < 0 ? 0.35f + d : 1 - d / (end ? 0.22f : 0.08f), 0, 1);
        else StrikeGlow.clear(e.getId());
    }

    // ---- on the screen: the three ways of it, the one that's next closing in

    private static final int VERMILION = 0xFFD8432B, PAPER = 0xFFEDE8DC, INK = 0xFF15120F, FAINT = 0xFF8D867A;
    private static float shown;
    private static Scene last;
    private static long drawnAt;

    static void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float dt = MathHelper.clamp(secs(drawnAt), 0, 0.1f);
        drawnAt = Clock.now();
        Scene s = mine();
        boolean want = s != null && !s.won && !mc.options.hudHidden;
        shown = MathHelper.clamp(shown + (want ? dt / 0.12f : -dt / 0.18f), 0, 1);
        if (want) last = s;
        if (shown <= 0 || last == null || mc.player == null) return;
        s = last;
        float a = smooth(shown), w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight(), y = h * 0.76f, t = s.s() - s.lock();
        boolean by = mc.player.getId() == s.by;
        int now = s.now();
        String word = Ui.caps(by ? "Strike" : "Evade");
        float wide = Ui.width(mc.textRenderer, word, 1) / 2;
        c.fill((int) (w / 2 - wide - 7), (int) y - 44, (int) (w / 2 + wide + 7), (int) y - 30, Ui.alpha(INK, 0.75f * a));
        c.fill((int) (w / 2 - wide - 7), (int) y - 31, (int) (w / 2 + wide + 7), (int) y - 30, Ui.alpha(by ? VERMILION : PAPER, a));
        Ui.text(c, mc.textRenderer, word, w / 2 - wide, y - 41, 1, Ui.alpha(PAPER, a));
        for (int i = 0; i < 3; i++) {
            float x = w / 2 + (i - 1) * 46;
            boolean next = i == now, done = i < now || s.did[i] != 0;
            float in = next ? MathHelper.clamp((t - i * s.pace()) / s.pace(), 0, 1) : 0, r = next ? 19 : 14.5f;
            int col = s.did[i] > 0 ? PAPER : done ? FAINT : next ? VERMILION : FAINT;
            float dim = done && s.did[i] <= 0 ? 0.35f : next || s.did[i] > 0 ? 1 : 0.7f;
            Wheel.plate(c, x, y, r + 1.5f, Ui.alpha(INK, 0.6f * a * dim));
            Wheel.plate(c, x, y, r, Ui.alpha(s.did[i] > 0 ? PAPER : 0xFF1C1917, (s.did[i] > 0 ? 0.95f : 0.8f) * a * dim));
            Wheel.rim(c, x, y, r, col, a * dim);
            // How long there is: an edge closing in on it.
            if (next && !done && t > -0.35f) Wheel.rim(c, x, y, r + 2 + 17 * (1 - in), PAPER, a * (0.35f + 0.65f * in));
            String k = name(s.keys[i]);
            float z = k.length() > 1 ? 0.8f : next ? 1.5f : 1.2f;
            Ui.text(c, mc.textRenderer, k, x - Ui.width(mc.textRenderer, k, z) / 2 + 0.4f, y - 3.6f * z, z, Ui.alpha(s.did[i] > 0 ? INK : PAPER, a * dim));
            if (done && s.did[i] <= 0) Wheel.line(c, x - r * 0.6f, y + r * 0.6f, x + r * 0.6f, y - r * 0.6f, 1.6f, Ui.alpha(VERMILION, a * 0.9f)); // struck out: missed
        }
    }

    private static String name(int way) {
        String s = key(way).getBoundKeyLocalizedText().getString();
        return s.length() <= 2 ? s.toUpperCase() : new String[] {"UP", "LEFT", "DOWN", "RIGHT"}[way];
    }

    // ---- the view: over your own shoulder and round to the side a little, so left's left and right's right

    private static float into;
    private static Scene seen;
    private static double lens = Double.NaN;
    private static KataCam.Cam held;
    private static int side = 1;

    static KataCam.Cam camera(KataCam.Cam c, ClientPlayerEntity p, float td, float dt) {
        Scene s = p == null ? null : mine();
        into = MathHelper.clamp(into + (s != null ? dt / 0.25f : -dt / 0.45f), 0, 1);
        if (into <= 0) {
            seen = null;
            held = null;
            lens = Double.NaN;
            return c;
        }
        if (s != null) {
            boolean by = p.getId() == s.by;
            Vec3d way = Vec3d.fromPolar(0, by ? s.yaw : s.yaw + 180), right = new Vec3d(-way.z, 0, way.x), mid = s.mid.add(0, 1.2, 0);
            float in = Math.min(1, s.s() / (s.lock() + 3 * s.pace())), far = 3.5f - 0.3f * in;
            if (seen == null) {
                side = KataCam.shoulderSign() < 0 ? -1 : 1;
                if (Finish.room(p, mid, way.multiply(-2.6).add(right.multiply(side * 2.0))) < 2) side = -side;
            }
            seen = s;
            Vec3d o = way.multiply(-0.79 * far).add(right.multiply(side * 0.61 * far)).add(0, 0.5, 0);
            double len = o.length(), ok = Finish.room(p, mid, o);
            lens = Double.isNaN(lens) || ok < lens ? ok : lens + (ok - lens) * (1 - Math.exp(-dt * 5));
            Vec3d at = mid.add(o.multiply(lens / len)), to = mid.subtract(at);
            held = new KataCam.Cam(at.x, at.y, at.z, (float) (MathHelper.atan2(to.z, to.x) * MathHelper.DEGREES_PER_RADIAN) - 90f,
                (float) -(MathHelper.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * MathHelper.DEGREES_PER_RADIAN));
        }
        if (held == null) return c;
        if (c == null) {
            Vec3d eye = p.getCameraPosVec(td);
            c = new KataCam.Cam(eye.x, eye.y, eye.z, p.getYaw(td), p.getPitch(td));
        }
        float k = smooth(into);
        Vec3d pos = new Vec3d(c.x(), c.y(), c.z()).lerp(new Vec3d(held.x(), held.y(), held.z()), k);
        return new KataCam.Cam(pos.x, pos.y, pos.z, MathHelper.lerpAngleDegrees(k, c.yaw(), held.yaw()), MathHelper.lerp(k, c.pitch(), held.pitch()));
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
