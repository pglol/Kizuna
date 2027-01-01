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
        long began, wonAt, when;
        boolean won, byWon, kick, heard;
        final boolean[] rang = new boolean[3];
        /** Pressed while the one before was still going: it's for the next. */
        int next = -1, beat;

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
            return Math.min(3, blows);
        }

        /** How long that one's been open (below 0: not yet), and how far through its time it is. */
        float open() {
            return blows == 0 ? s() - lock() : secs(at[blows - 1]);
        }

        float in() {
            return MathHelper.clamp(open() / pace(), 0, 1);
        }

        /** They go round each other as they're at it, and drive each other to and fro. */
        float turned() {
            return yaw + 17 * MathHelper.sin(s() * 1.9f + round * 1.3f) * smooth(s() / 0.4f) * (won ? 1 - smooth(secs(wonAt) / 0.3f) : 1);
        }

        float drive() {
            float t = s(), lock = lock(), d = blows == 0 && t < lock ? 0.26f * MathHelper.sin(t / lock * 6.28f) : 0.1f * MathHelper.sin(t * 5.3f);
            return won ? d * (1 - smooth(secs(wonAt) / 0.2f)) : d;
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
        SCENES.removeIf(s -> s.won ? secs(s.wonAt) > LAST + 0.75f : (s.blows == 0 ? s.s() : secs(s.at[s.blows - 1])) > 5);
        for (Scene s : SCENES) {
            for (int i = 0; i < s.blows; i++) if (!s.rang[i] && secs(s.at[i]) > LANDS - 0.05f) {
                s.rang[i] = true;
                mc.world.playSound(s.mid.x, s.mid.y + 1.2, s.mid.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.8f, 0.95f + 0.07f * s.round, false);
                if (s == mine() && s.came[i] == 1) ImpactFrames.jolt(s.keys[i] == Duel.LEFT ? 2.4f : s.keys[i] == Duel.RIGHT ? -2.4f : 0, s.keys[i] == Duel.LOW ? 2 : -1.6f, 0.8f);
            }
            // Hands on arms and sleeves the whole while, and the thump as they come together.
            int beat = s.won ? s.beat : s.s() < s.lock() ? 1 : 2 + (int) ((s.s() - s.lock()) / BEAT);
            if (beat != s.beat) {
                s.beat = beat;
                float v = beat == 1 ? 0.9f : 0.34f;
                mc.world.playSound(s.mid.x, s.mid.y + 1.2, s.mid.z, beat == 1 ? SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK : SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, SoundCategory.PLAYERS, v, beat == 1 ? 0.75f + 0.05f * s.round : 0.95f + 0.25f * (beat % 3) / 3f, false);
                if (beat == 1 && s == mine()) ImpactFrames.jolt(0, -1.6f, 0.7f);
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
                float y = MathHelper.lerpAngleDegrees(smooth(s.s() / 0.12f), e.bodyYaw, id == s.on ? s.turned() + 180 : s.turned());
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
        for (int k = 0; k < 5; k++) {
            int i = s.now();
            boolean fresh;
            if (k == 4) { // (the one that was pressed early)
                if (s.next < 0 || i > 2 || s.did[i] != 0) continue;
                fresh = true;
            } else {
                boolean down = key(k).isPressed() && mc.currentScreen == null;
                fresh = down && !DOWN[k];
                DOWN[k] = down;
            }
            if (!fresh || i > 2) continue;
            if (s.did[i] != 0) {
                if (i < 2 && s.next < 0) s.next = k;
                continue;
            }
            if (s.blows == 0 && s.s() < s.lock() - 0.15f) continue;
            int way = k == 4 ? s.next : k;
            s.next = -1;
            s.did[i] = way == s.keys[i] ? 1 : -1;
            s.when = Clock.now();
            Fight.send(KataNet.CLASH_KEY, s.round << 2 | i, way);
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
        return s.mid.add(Vec3d.fromPolar(0, s.turned()).multiply((by ? -Duel.GAP / 2 : Duel.GAP / 2) + s.drive()));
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
        "f.02 z-.38 c12,-22,-24 h2,18 a-64,12,8,108 l-72,-12,-8,96 r12,0,16,30 k-44,0,-22,62",
        "f-.62 u.3 c26,0,0 h-14,0 a-58,10,30,40 l-58,-10,-30,40 r-46,0,8,66 k-62,0,-8,84",
        "f.02 z.38 c12,22,24 h2,-18 a-72,12,8,96 l-64,-12,-8,108 r-44,0,22,62 k12,0,-16,30"
    };
    private static final String[] GUARD = {"f-.1 c16,0,0 h-16,0 a-112,-20,6,104 l-112,20,-6,104 r22,0,8,22 k-26,0,-8,40", "f-.06 u.02 c22,0,0 h-10,0 a-62,10,8,108 l-62,-10,-8,108 r6,0,7,22 k-74,0,2,92"};
    private static final String READY = "c10,14,0 h0,-12 a-60,12,6,106 l-72,-12,-6,88 r14,0,7,28 k-28,0,-7,32", LOOSE = "c14,0,0 h-4,0 a-52,16,8,96 l-52,-16,-8,96 r-20,0,9,46 k-16,0,-9,42",
        LOCK = "f.2 c30,-10,0 h-22,10 a-78,-34,10,64 l-78,34,-10,60 r30,0,8,24 k-52,0,-8,50", LOCK2 = "f.24 c36,12,0 h-26,-12 a-84,-30,10,58 l-74,36,-10,66 r26,0,8,26 k-56,0,-8,56",
        CAUGHT = "f-.16 c-20,26,8 h-34,30 a-30,0,34,40 l-24,0,-34,40 r16,0,8,20 k-16,0,-8,26", WINDED = "f-.2 c44,-6,0 h14,6 a-50,20,0,92 l-50,-20,0,92 r-10,0,8,32 k-24,0,-8,40",
        OPEN = "f-.12 c-14,20,10 h-14,16 a-10,0,50,30 l-16,0,-46,34 r18,0,8,26 k-12,0,-8,34",
        FIST0 = "f-.2 c0,60,-4 h2,-52 a22,0,34,118 l-84,-10,0,30 r30,0,8,36 k-40,0,-8,54", FIST1 = "f.62 c24,-60,2 h-8,50 a-94,-42,0,0 l20,0,-34,70 r48,0,8,6 k-62,0,-6,62",
        FOOT0 = "f-.1 y-30 c-8,24,0 h4,8 a-40,10,20,80 l-60,-12,-8,90 r-112,0,8,116 k6,0,-8,14", FOOT1 = "f.5 y-54 c-30,10,-14 h16,42 a10,0,46,30 l-50,-10,-20,70 r-98,0,10,0 k14,0,-6,10",
        PROUD = "f.3 c6,-14,0 h2,12 a-30,0,14,50 l-36,-8,-10,66 r14,0,8,16 k-20,0,-8,22";

    /** In between: a hand out and it's knocked aside, a grab at the collar and that's turned, a shoulder in and it's braced against. In step, each
     *  of the one throwing's with the other's answer to it. */
    private static final String[] TRADE = {
        "f.24 c12,26,0 h0,-22 a-52,10,8,112 l-88,14,0,18 r26,0,8,12 k-34,0,-7,36", "f.02 c10,6,2 h0,-6 a-66,10,8,98 l-74,-10,-6,90 r6,0,8,38 k-18,0,-8,30",
        "f.28 z.06 c14,-30,0 h0,26 a-86,-16,0,22 l-58,-10,-6,106 r36,0,7,10 k-24,0,-8,34", "f.36 u-.05 c34,-10,6 h-22,8 a-70,-22,10,72 l-70,22,-10,72 r44,0,8,20 k-46,0,-8,46"
    }, ANSWER = {
        "f.06 c4,-24,5 h-2,22 a-56,12,8,112 l-84,28,-4,54 r-16,0,9,40 k-22,0,-9,42", "f-.06 u-.05 c16,0,0 h-10,0 a-64,14,8,106 l-64,-14,-8,106 r-32,0,9,60 k-10,0,-9,46",
        "f.06 z-.05 c4,24,-5 h-2,-22 a-84,-28,4,54 l-56,-12,-8,112 r-26,0,9,46 k-12,0,-9,36", "f.2 u-.04 c30,12,-6 h-20,-10 a-72,-18,10,70 l-72,18,-10,70 r20,0,8,34 k-56,0,-8,40"
    };
    private static final float BEAT = 0.17f;

    private static float[] trade(Scene s, boolean by) {
        float t = Math.max(0, s.s() - s.lock()) / BEAT * (1 + 0.05f * s.round);
        int i = (int) t;
        String[] of = by ? TRADE : ANSWER;
        return mix(shape(of[i % 4]), shape(of[(i + 1) % 4]), smooth((t - i) / 0.72f)); // (there quickly, and a touch held)
    }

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
        float sway = MathHelper.sin(t * 21) * 0.5f + 0.5f;
        float[] ready = trade(s, by);
        if (s.blows == 0 && t < lock) { // arm against arm, neither giving; then a step apart out of it
            float[] v = mix(shape(LOCK), shape(LOCK2), by ? sway : 1 - sway);
            v = mix(shape(by ? TRADE[3] : ANSWER[3]), v, FinishForm.ease(t / 0.14f));
            return mix(v, ready, FinishForm.ease((t - lock + 0.16f) / 0.16f));
        }
        int next = s.blows;
        // Hand against hand till one of them goes for it: loaded up as soon as it's pressed (it shows in the shoulders before that).
        boolean me = MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().player.getId() == (by ? s.by : s.on);
        float go = next > 2 ? 0 : me && s.did[next] != 0 ? smooth(secs(s.when) / 0.09f) : 0;
        float[] wait = next > 2 ? ready : mix(ready, shape(by ? LOAD[s.keys[next]] : AWAY[s.keys[next]]), by ? Math.max(0.22f + 0.3f * s.in(), go) : 0.1f * go);
        if (next == 0) return wait;
        int i = next - 1, way = s.keys[i];
        float x = secs(s.at[i]), back = 0.42f;
        boolean thrown = (s.came[i] & 1) != 0, away = (s.came[i] & 2) != 0;
        if (x > back) return wait;
        if (by) {
            // Straight at them, whatever's been pressed: it's they who aren't there any more, or who have caught it on the arms.
            float[] full = shape(THROW[way]), past = full.clone();
            if (away) { // nothing stopped it
                past[0] += 0.14f;
                past[6] += 9;
                past[7] += way == Duel.RIGHT ? 12 : -12;
            }
            return key(x, 0, mix(ready, shape(LOAD[way]), 0.5f), LANDS * 0.45, LOAD[way], LANDS, full, LANDS + 0.08, past, LANDS + 0.13, past, back, wait);
        }
        // Stood there till it's all but on them.
        if (away) return key(x, 0, ready, LANDS * 0.55, ready, LANDS * 1.05, AWAY[way], LANDS + 0.13, AWAY[way], back, wait);
        if (!thrown) return key(x, 0, ready, LANDS * 0.45, ready, LANDS * 0.95, GUARD[way == Duel.LOW ? 1 : 0], LANDS + 0.05, GUARD[way == Duel.LOW ? 1 : 0], LANDS + 0.12, GUARD[way == Duel.LOW ? 1 : 0], back, wait);
        return key(x, 0, ready, LANDS, ready, LANDS + 0.05, way == Duel.LOW ? WINDED : CAUGHT, LANDS + 0.13, way == Duel.LOW ? WINDED : CAUGHT, back, wait);
    }

    /** With a weapon it's the weapon's own blows: which of its moves goes this way (the file's "clash": high, left, low, right). */
    private static Fighting.Move move(WeaponMoves.Set set, int way) {
        if (set == null || !set.json().has("clash")) return null;
        var of = set.json().getAsJsonArray("clash");
        String id = set.id() + ":" + of.get(Math.min(way, of.size() - 1)).getAsString(); // (the fifth's the one that wins it)
        for (Fighting.Move m : Fighting.MOVES) if (m.id().equals(id)) return m;
        return null;
    }

    private static void arm(Scene s, LivingEntity e) {
        WeaponMoves.Set set = ArmsForm.set(e);
        if (set == null) return;
        if (s.won) { // it's won with what it was fought with: wound right up, through them, and held there
            Fighting.Move m = e.getId() == (s.byWon ? s.by : s.on) ? move(set, 4) : null;
            float x = secs(s.wonAt);
            if (m != null) ArmsForm.strike(e, m, x < LAST ? m.contact() * (0.3f + 0.7f * x / LAST) : Math.min(m.contact() + (x - LAST) * 0.8f, m.length() - 0.02f), 0, 0);
            return;
        }
        if (e.getId() != s.by) return;
        int next = s.blows;
        float x = next == 0 ? 9 : secs(s.at[next - 1]);
        if (next > 0 && x < 0.42f) {
            Fighting.Move m = move(set, s.keys[next - 1]);
            if (m == null) return;
            // From wound up to its contact as it lands, and on through.
            float at = x < LANDS ? m.contact() * (0.62f + 0.38f * x / LANDS) : m.contact() + (x - LANDS);
            ArmsForm.strike(e, m, at, 0, 0);
        } else if (next < 3 && s.s() > s.lock() - 0.2f) {
            Fighting.Move m = move(set, s.keys[next]);
            if (m != null) ArmsForm.strike(e, m, 0, MathHelper.clamp(0.42f + 0.3f * s.in() + 0.34f * MathHelper.sin(s.s() * 3.14f / BEAT * 0.9f), 0.05f, 1), 0);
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
        else {
            // (A blow with the weapon is all the weapon's; waiting for one, only the feet and the lean are theirs, and it feints by itself: arm().)
            boolean whole = !by || s.won || s.blows == 0 && s.s() < s.lock(), striking = s.won ? by == s.byWon : by && s.blows > 0 && secs(s.at[s.blows - 1]) < 0.42f; // the weapon stays in the hands as its stance has it: the rest of the body does it
            Pose full = out.copy();
            FinishForm.pose(full, v, striking ? 0 : whole ? w : 0.8f * w * smooth((s.blows == 0 ? 1 : secs(s.at[s.blows - 1]) - 0.42f) / 0.1f), false);
            for (var b : new net.pglol.kata.rig.Bone[] {net.pglol.kata.rig.Bone.ROOT, net.pglol.kata.rig.Bone.CHEST, net.pglol.kata.rig.Bone.HEAD, net.pglol.kata.rig.Bone.RIGHT_LEG, net.pglol.kata.rig.Bone.RIGHT_SHIN,
                net.pglol.kata.rig.Bone.LEFT_LEG, net.pglol.kata.rig.Bone.LEFT_SHIN}) if (!striking && (whole || b != net.pglol.kata.rig.Bone.CHEST && b != net.pglol.kata.rig.Bone.HEAD)) out.set(b, full.get(b, Pose.PITCH), full.get(b, Pose.YAW), full.get(b, Pose.ROLL));
            if (!striking) System.arraycopy(full.offset, 0, out.offset, 0, 3);
            if (whole) out.headFollow = full.headFollow;
        }
        float yaw = MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw);
        Vec3d is = e.getLerpedPos(td);
        put(s, by, v, is, yaw, w, out);
        if (!armed) aim(s, by, is, yaw, w, out);
        else if (!s.won && s.blows == 0 && ArmsForm.grips(ArmsForm.set(e))) { // weapon against weapon, till one of them gives
            Vec3d mid = stood(s, true).add(stood(s, false)).multiply(0.5);
            Clashes.weapon(e, out, Animator.toModel(new Vec3d(mid.x, is.y + 1.4 + 0.015 * MathHelper.sin(s.s() * 61), mid.z), is, yaw), w * (1 - FinishForm.ease((s.s() - s.lock() + 0.16f) / 0.16f)));
        }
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

    /** Where the scene has them, with what the shape adds to it. */
    private static void put(Scene s, boolean by, float[] v, Vec3d is, float yaw, float w, Pose out) {
        Vec3d way = Vec3d.fromPolar(0, by ? s.turned() : s.turned() + 180), right = new Vec3d(-way.z, 0, way.x);
        Vec3d want = stood(s, by).add(way.multiply(v[0])).add(right.multiply(v[2]));
        var a = Animator.toModel(new Vec3d(want.x, is.y + v[1], want.z), is, yaw);
        var b = Animator.toModel(is, is, yaw);
        out.offset[0] += (a.x - b.x) * w;
        out.offset[1] += (a.y - b.y) * w;
        out.offset[2] += (a.z - b.z) * w;
    }

    /** Every blow goes right at where the other stands (not at where they've got to): the body's taken over by as much as the fist or foot would
     *  have been off it. */
    private static void aim(Scene s, boolean by, Vec3d is, float yaw, float w, Pose out) {
        float x, lands;
        String thrown;
        int joint;
        double high;
        if (s.won) {
            if (by != s.byWon) return;
            x = secs(s.wonAt);
            lands = LAST;
            thrown = s.kick ? FOOT1 : FIST1;
            joint = s.kick ? Ragdoll.RF : Ragdoll.RH;
            high = s.kick ? 1.0 : 1.3;
        } else {
            if (!by || s.blows == 0) return;
            int way = s.keys[s.blows - 1];
            x = secs(s.at[s.blows - 1]);
            lands = LANDS;
            thrown = THROW[way];
            joint = way == Duel.LOW ? Ragdoll.RF : way == Duel.RIGHT ? Ragdoll.LH : Ragdoll.RH;
            high = way == Duel.LOW ? 0.5 : 1.58;
        }
        float k = smooth((x - lands * 0.3f) / (lands * 0.7f)) * (1 - smooth((x - lands - 0.12f) / 0.2f)) * w;
        if (k <= 0.001f) return;
        Pose at = out.copy();
        java.util.Arrays.fill(at.offset, 0);
        float[] v = shape(thrown);
        FinishForm.pose(at, v, 1, false);
        put(s, by, v, is, yaw, 1, at);
        Vec3d them = stood(s, !by), to = them.subtract(stood(s, by)).normalize();
        var want = Animator.toModel(new Vec3d(them.x, is.y + high, them.z).subtract(to.multiply(0.1)), is, yaw).sub(Ragdoll.joints(at)[joint]);
        out.offset[0] += MathHelper.clamp(want.x, -12, 12) * k;
        out.offset[1] += MathHelper.clamp(want.y, -2.5f, 2.5f) * k;
        out.offset[2] += MathHelper.clamp(want.z, -12, 12) * k;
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
        float a = smooth(shown), w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight(), y = h * 0.76f, t = s.open();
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
            float in = next ? s.in() : 0, r = next ? 19 : 14.5f;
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
            float look = s.yaw + 0.5f * (s.turned() - s.yaw);
            Vec3d way = Vec3d.fromPolar(0, by ? look : look + 180), right = new Vec3d(-way.z, 0, way.x), mid = s.mid.add(0, 1.2, 0);
            float in = Math.min(1, (s.blows + s.in()) / 3), far = 3.5f - 0.45f * in;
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
