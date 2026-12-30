package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;

/**
 * The shapes of moving on foot: the sprint's stride, digging in to stop, planting to turn round, the jump from
 * push-off to reaching for the ground, and coming down hard. Worked out where the feet are, so the hips ride as
 * high as the legs under them hold them (a leg swung is a leg that carries, not one paddling behind).
 * Angles in degrees, forward and up negative; a knee's bend positive.
 */
final class MoveForm {
    private MoveForm() {}

    /** Someone's digging in: how fast they've been going (fades), how much it shows, how much of it is a turn; and a hard landing. */
    static final class Dig {
        float quick, peak, show, turn, slam, slamT, airT, digT;
        double top = -1e9;
        boolean right, ran;
    }

    // One leg through a sprint's stride, from its foot coming down: thigh (against the ground's upright) and knee.
    private static final float[] AT = {0, 0.14f, 0.30f, 0.46f, 0.64f, 0.80f, 0.92f, 1};
    private static final float[] THIGH = {-38, 4, 44, 32, -34, -78, -62, -38}, KNEE = {12, 32, 8, 92, 118, 84, 28, 12};
    /** The foot's down for this much of those. */
    private static final float DOWN = 0.30f;

    private static float along(float[] v, float u) {
        u -= MathHelper.floor(u);
        int n = AT.length - 1, i = 0;
        while (i < n - 1 && u > AT[i + 1]) i++;
        float h = AT[i + 1] - AT[i], x = (u - AT[i]) / h;
        float a = AT[i] - (i > 0 ? AT[i - 1] : AT[n - 1] - 1), b = (i < n - 1 ? AT[i + 2] : 1 + AT[1]) - AT[i + 1];
        float d0 = (v[i + 1] - (i > 0 ? v[i - 1] : v[n - 1])) / (h + a), d1 = ((i < n - 1 ? v[i + 2] : v[1]) - v[i]) / (h + b);
        float x2 = x * x, x3 = x2 * x;
        return (2 * x3 - 3 * x2 + 1) * v[i] + (x3 - 2 * x2 + x) * h * d0 + (3 * x2 - 2 * x3) * v[i + 1] + (x3 - x2) * h * d1;
    }

    /** One leg of the sprint's stride (u: how far through it, a whole number each time its foot comes down): thigh and knee. */
    static float[] stride(float u) {
        return new float[] {along(THIGH, u), Math.max(2, along(KNEE, u))};
    }

    /** How far under the hips a foot is (pixels), its leg hanging thigh and knee degrees from upright. */
    private static float under(float thigh, float knee) {
        return 6 * MathHelper.cos((float) Math.toRadians(thigh)) + 6 * MathHelper.cos((float) Math.toRadians(thigh + knee));
    }

    private static float cosd(float a) { return MathHelper.cos((float) Math.toRadians(a)); }
    private static float sind(float a) { return MathHelper.sin((float) Math.toRadians(a)); }
    static float ease(float x) { x = MathHelper.clamp(x, 0, 1); return x * x * (3 - 2 * x); }

    // The scrappy run's: a full stride, badly made. The foot slapped down out in front on a nearly straight leg, the back leg
    // dragged through late with the heel hardly picked up.
    private static final float[] LOW_THIGH = {-40, -8, 38, 38, 8, -34, -56, -40}, LOW_KNEE = {10, 30, 10, 34, 72, 74, 40, 10};
    /** How much quicker its steps come. */
    static final float QUICK = 1.06f;

    // The walk's: the heel out in front, rolled over, the knee only as high as it needs.
    private static final float[] WALK_THIGH = {-32, 2, 36, 26, -12, -36, -40, -32}, WALK_KNEE = {8, 18, 8, 44, 60, 42, 14, 8};

    /**
     * How much of a stride a foot's down for, so that it stays where it's put: at this speed (blocks a second), this many
     * strides a second, the body goes as far over it as the leg reaches (out in front to pushed off behind).
     */
    private static float down(float speed, float strides, float[] th, float[] kn) {
        float over = 6 * (sind(th[2]) + sind(th[2] + kn[2]) - sind(th[0]) - sind(th[0] + kn[0])) * 0.9375f / 16;
        return MathHelper.clamp(over * strides / Math.max(0.5f, speed), 0.11f, 0.48f);
    }

    /** The walk: a planted step, like the sprint's but smaller. */
    static void walk(Pose o, float phase, float w, float[] knees, float speed, float strides) {
        if (w <= 0.001f) return;
        legs(o, (phase - MathHelper.PI) / (MathHelper.PI * 2), w, knees, WALK_THIGH, WALK_KNEE, down(speed, strides, WALK_THIGH, WALK_KNEE), 0.3f, 0.5f);
    }

    /** The sprint's legs alone (an NPC's run). */
    static void sprint(Pose o, float phase, float w, float[] knees, float speed, float strides) {
        if (w <= 0.001f) return;
        legs(o, (phase - MathHelper.PI) / (MathHelper.PI * 2), w, knees, THIGH, KNEE, down(speed, strides, THIGH, KNEE), 0.8f, 1.7f);
    }

    /** Both legs through the stride, and the hips held up on them. Gives back: thighs, how hard each foot's just come down. */
    private static float[] legs(Pose o, float u, float w, float[] knees, float[] th, float[] kn, float down, float give, float spring) {
        float lean = o.get(Bone.ROOT, Pose.PITCH), rq = shaped(u, down), lq = shaped(u + 0.5f, down), rl = load(rq), ll = load(lq);
        float[] r = rq < DOWN ? planted(th, kn, rq, give * rl) : new float[] {along(th, rq), Math.max(2, along(kn, rq))};
        float[] l = lq < DOWN ? planted(th, kn, lq, give * ll) : new float[] {along(th, lq), Math.max(2, along(kn, lq))};
        mix(o, Bone.RIGHT_LEG, Pose.PITCH, r[0] - lean, w);
        mix(o, Bone.LEFT_LEG, Pose.PITCH, l[0] - lean, w);
        knees[0] = MathHelper.lerp(w, knees[0], r[1]);
        knees[1] = MathHelper.lerp(w, knees[1], l[1]);
        // The hips: as high as the leg that's down holds them; between steps, off the one and over to where the next will.
        float step = u * 2 - MathHelper.floor(u * 2), off = Math.min(1, down * 2), air = off < 1 ? Math.max(0, (step - off) / (1 - off)) : 0;
        float high = rq < DOWN ? under(r[0], r[1]) : lq < DOWN ? under(l[0], l[1])
            : MathHelper.lerp(air, under(th[2], kn[2]), under(th[0], kn[0])) + spring * MathHelper.sin(air * MathHelper.PI);
        o.offset[1] = MathHelper.lerp(w, o.offset[1], 12 * cosd(lean) - high);
        return new float[] {r[0], l[0], rl, ll};
    }

    /** Through the stride as it's shaped above, from how far through it is and how much of it the foot's down for. */
    private static float shaped(float u, float down) {
        u -= MathHelper.floor(u);
        return u < down ? u / down * DOWN : DOWN + (u - down) / (1 - down) * (1 - DOWN);
    }

    /** A planted leg: the foot going back under the hips at an even pace (it's the body that moves), the knee giving as the weight comes on. */
    private static float[] planted(float[] th, float[] kn, float q, float give) {
        float x = q / DOWN, t0 = th[0], k0 = kn[0], t1 = th[2], k1 = kn[2];
        float back = MathHelper.lerp(x, 6 * sind(t0) + 6 * sind(t0 + k0), 6 * sind(t1) + 6 * sind(t1 + k1));
        float high = MathHelper.lerp(x, under(t0, k0), under(t1, k1)) + 3.2f * x * (1 - x) - give;
        float far = Math.min(11.95f, (float) Math.sqrt(back * back + high * high));
        float knee = 2 * (float) Math.toDegrees(Math.acos(far / 12));
        return new float[] {(float) Math.toDegrees(Math.atan2(back, high)) - knee / 2, knee};
    }

    /** How hard a step's just come down (u: how far through its stride): in at once, let back up through the push. */
    private static float load(float u) {
        u -= MathHelper.floor(u);
        return u < 0.08f ? ease(u / 0.08f) : 1 - ease((u - 0.08f) / 0.22f);
    }

    /**
     * The sprint. Swept back: knees driven up in front, pushed off long behind, both feet off the ground between. Scrappy:
     * nobody ever showed them how: upright, flat-footed, the shoulders thrown about and the arms each doing their own thing. Either way each step takes the body's weight: the leg gives
     * under it, the shoulders come down over it, and it's pushed back up.
     */
    static void run(Pose o, float phase, float w, float[] knees, int look, float speed, float strides) {
        if (w <= 0.001f) return;
        boolean low = look == Look.SCRAPPY;
        float u = (low ? phase * QUICK - MathHelper.PI : phase - MathHelper.PI) / (MathHelper.PI * 2);
        if (low) add(o, Bone.ROOT, Pose.PITCH, -9 * w);
        float lean = o.get(Bone.ROOT, Pose.PITCH);
        float[] th = low ? LOW_THIGH : THIGH, kn = low ? LOW_KNEE : KNEE;
        float[] at = legs(o, u, w, knees, th, kn, down(speed, strides * (low ? QUICK : 1), th, kn), low ? 1.1f : 0.8f, low ? 1.0f : 1.7f);
        float rt = at[0], lt = at[1], rl = at[2], ll = at[3], hit = Math.max(rl, ll);
        o.offset[2] += w * 9 * sind(lean); // (tipped from the feet, the hips would run ahead of them)
        float k = MathHelper.clamp((lt - rt) / 80, -1, 1); // (1: the right leg right out in front)
        if (low) {
            // One arm pumps too hard and across the body; the other hangs looser, out wide, a beat behind.
            float late = MathHelper.cos((u - 0.09f) * MathHelper.PI * 2), sway = MathHelper.sin(u * MathHelper.PI * 2);
            set(o, Bone.CHEST, 9, 27 * k, 6 * sway, w);
            set(o, Bone.RIGHT_ARM, 2 + 52 * k, 10 - 12 * k, 10, w);
            set(o, Bone.LEFT_ARM, 10 - 34 * late, 0, -24 - 7 * late, w);
            set(o, Bone.RIGHT_FOREARM, 82 - 22 * k, 0, 0, w);
            set(o, Bone.LEFT_FOREARM, 44 + 16 * late, 0, 0, w);
            add(o, Bone.ROOT, Pose.ROLL, -4 * sway * w); // rocked from foot to foot
            add(o, Bone.HEAD, Pose.ROLL, -2 * sway * w);
            add(o, Bone.HEAD, Pose.YAW, -9 * k * w);
        }
        // The weight coming down through the shoulders, over the foot that's taking it.
        add(o, Bone.CHEST, Pose.PITCH, 6 * hit * w);
        add(o, Bone.CHEST, Pose.ROLL, (ll - rl) * 4 * w);
        add(o, Bone.HEAD, Pose.PITCH, -4 * hit * w);
    }

    /** The run on its own, on the spot (the menu's preview). */
    static void show(Pose o, float s, int look) {
        for (Bone b : Bone.values()) o.set(b, 0, 0, 0);
        o.offset[0] = o.offset[1] = o.offset[2] = 0;
        float phase = s * 11;
        o.set(Bone.ROOT, Pose.PITCH, 16);
        o.set(Bone.CHEST, 16, -17 * MathHelper.cos(phase), 0);
        o.set(Bone.RIGHT_ARM, 34 + 9 * MathHelper.cos(phase), 12, 15).set(Bone.LEFT_ARM, 34 - 9 * MathHelper.cos(phase), -12, -15);
        o.set(Bone.RIGHT_FOREARM, 4, 0, 0).set(Bone.LEFT_FOREARM, 4, 0, 0);
        float[] knees = {0, 0};
        run(o, phase, 1, knees, look, 9, 1.7f);
        o.set(Bone.RIGHT_SHIN, knees[0], 0, 0).set(Bone.LEFT_SHIN, knees[1], 0, 0);
    }

    /** Kept up to date each frame: how fast they were, against how fast they are. */
    static void dig(Dig d, float dt, float speed, boolean ground, boolean free, boolean stillRunning, float now) {
        // (Still running: only the steady speed counts, someone else's comes in uneven steps. Let go: at once.)
        d.quick += (Math.min(now, 14) - d.quick) * Math.min(1, dt * 24);
        if (!stillRunning) speed = Math.min(speed, d.quick);
        if (speed > 14) speed = d.peak = 0; // (moved, not run)
        d.peak = Math.max(speed, d.peak - dt * 11);
        d.ran = d.peak > 6 || d.ran && d.peak > 1.5f;
        float want = ground && free && d.ran ? MathHelper.clamp((d.peak - speed - 0.24f * d.peak) / 2.2f, 0, 1) : 0;
        d.digT = want > 0 ? d.digT + dt : Math.max(0, d.digT - dt * 3);
        want *= 1 - ease((d.digT - 0.2f) / 0.22f); // (a beat of it, then up)
        if (d.show < 0.05f) d.turn = stillRunning ? 1 : 0;
        else d.turn += ((stillRunning ? 1 : 0) - d.turn) * Math.min(1, dt * 12);
        d.show += (want - d.show) * Math.min(1, dt * (want > d.show ? 26 : 9));
        if (!free) d.show = 0;
        d.airT = ground ? 0 : d.airT + dt;
        d.slamT += dt;
        d.slam = d.slam <= 0 || !free || !ground ? 0 : Math.max(0, 1 - ease((d.slamT - 0.2f) / 0.34f));
    }

    /** Stopping: sat back on a bent leg, the other dug in ahead. Turning round: down over the front knee, a hand to the floor. */
    static void dug(Pose o, Dig d, float[] knees) {
        float w = ease(d.show);
        if (w <= 0.001f) return;
        float t = d.turn, q = d.right ? 1 : -1;
        float lean = MathHelper.lerp(t, -18, 24);
        Bone fl = d.right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, bl = d.right ? Bone.LEFT_LEG : Bone.RIGHT_LEG;
        Bone fa = d.right ? Bone.RIGHT_ARM : Bone.LEFT_ARM, ba = d.right ? Bone.LEFT_ARM : Bone.RIGHT_ARM;
        Bone ff = d.right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM, bf = d.right ? Bone.LEFT_FOREARM : Bone.RIGHT_FOREARM;
        float ft = MathHelper.lerp(t, -60, -76), fk = MathHelper.lerp(t, 10, 108), bt = MathHelper.lerp(t, -48, 50), bk = MathHelper.lerp(t, 90, 16);
        mix(o, Bone.ROOT, Pose.PITCH, lean, w);
        mix(o, Bone.ROOT, Pose.YAW, q * MathHelper.lerp(t, 34, 12), w);
        mix(o, Bone.ROOT, Pose.ROLL, 0, w);
        set(o, Bone.CHEST, MathHelper.lerp(t, 20, 32), -q * MathHelper.lerp(t, 22, -14), 0, w);
        set(o, fl, ft - lean, 0, q * 5, w);
        set(o, bl, bt - lean, 0, -q * 7, w);
        set(o, fa, MathHelper.lerp(t, -58, 62), 0, q * MathHelper.lerp(t, 34, 30), w);
        set(o, ba, MathHelper.lerp(t, 48, -58), 0, -q * MathHelper.lerp(t, 48, 8), w);
        set(o, ff, 26, 0, 0, w);
        set(o, bf, MathHelper.lerp(t, 30, 6), 0, 0, w);
        int f = d.right ? 0 : 1;
        knees[f] = MathHelper.lerp(w, knees[f], fk);
        knees[1 - f] = MathHelper.lerp(w, knees[1 - f], bk);
        o.offset[0] *= 1 - w;
        o.offset[1] = MathHelper.lerp(w, o.offset[1], 12 * cosd(lean) - Math.max(under(ft, fk), under(bt, bk)));
        o.offset[2] = MathHelper.lerp(w, o.offset[2], 12 * sind(lean) * 0.8f);
    }

    /**
     * Off the ground, one leg leading: pushed off long and straight, arms thrown up; gathered at the top (a leap at a
     * run: split wide open); legs let down and arms out for the ground. far: how much of a leap it is.
     */
    static void air(Pose o, float w, boolean leadRight, float vy, float airT, float far, float[] knees) {
        if (w <= 0.001f) return;
        float up = ease(vy / 0.34f), down = ease((-vy - 0.06f) / 0.34f), top = 1 - up - down, q = leadRight ? 1 : -1;
        Bone ll = leadRight ? Bone.RIGHT_LEG : Bone.LEFT_LEG, tl = leadRight ? Bone.LEFT_LEG : Bone.RIGHT_LEG;
        Bone fa = leadRight ? Bone.LEFT_ARM : Bone.RIGHT_ARM, ba = leadRight ? Bone.RIGHT_ARM : Bone.LEFT_ARM;
        Bone ff = leadRight ? Bone.LEFT_FOREARM : Bone.RIGHT_FOREARM, bf = leadRight ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM;
        float l = MathHelper.lerp(far, up * -62 + top * -86 + down * -30, up * -84 + top * -88 + down * -46);
        float lk = MathHelper.lerp(far, up * 92 + top * 112 + down * 24, up * 84 + top * 30 + down * 12);
        float t = MathHelper.lerp(far, up * 24 + top * -34 + down * -4, up * 46 + top * 56 + down * 14);
        float tk = MathHelper.lerp(far, up * 6 + top * 98 + down * 20, up * 10 + top * 44 + down * 62);
        set(o, ll, l, 0, q * 4, w);
        set(o, tl, t, 0, -q * 4, w);
        int f = leadRight ? 0 : 1;
        knees[f] = MathHelper.lerp(w, knees[f], lk);
        knees[1 - f] = MathHelper.lerp(w, knees[1 - f], tk);
        set(o, fa, MathHelper.lerp(far, up * -158 + top * -70 + down * -46, up * -128 + top * -84 + down * -60), 0, -q * (up * 6 + top * 24 + down * 58), w);
        set(o, ba, MathHelper.lerp(far, up * -112 + top * -34 + down * -30, up * 44 + top * 64 + down * 10), 0, q * (up * 14 + top * 30 + down * 62), w);
        set(o, ff, up * 14 + top * 44 + down * 26, 0, 0, w);
        set(o, bf, up * 22 + top * 40 + down * 26, 0, 0, w);
        mix(o, Bone.CHEST, Pose.PITCH, MathHelper.lerp(far, up * -8 + top * 22 + down * 10, up * 6 + top * 18 + down * 6), w);
        mix(o, Bone.CHEST, Pose.YAW, q * far * (up * 10 + top * 16 + down * 4), w);
        mix(o, Bone.ROOT, Pose.PITCH, MathHelper.lerp(far, up * -4 + top * 6 + down * 3, up * 14 + top * 12 + down * -4), w);
    }

    /** Down from high up: onto one knee, a fist to the floor, the other arm thrown back; then up out of it. */
    static void slam(Pose o, Dig d, float moving, float[] knees) {
        float w = ease(d.slam) * (1 - 0.55f * moving);
        if (w <= 0.001f) return;
        float q = d.right ? 1 : -1, lean = 16, ft = -84, fk = 106, bt = 24, bk = 96;
        Bone fl = d.right ? Bone.RIGHT_LEG : Bone.LEFT_LEG, bl = d.right ? Bone.LEFT_LEG : Bone.RIGHT_LEG;
        Bone down = d.right ? Bone.LEFT_ARM : Bone.RIGHT_ARM, back = d.right ? Bone.RIGHT_ARM : Bone.LEFT_ARM;
        Bone df = d.right ? Bone.LEFT_FOREARM : Bone.RIGHT_FOREARM, kf = d.right ? Bone.RIGHT_FOREARM : Bone.LEFT_FOREARM;
        set(o, Bone.ROOT, lean, q * 14, 0, w);
        set(o, Bone.CHEST, 34, q * 14, 0, w);
        set(o, Bone.HEAD, 0, 0, 0, w);
        set(o, fl, ft - lean, 0, q * 10, w);
        set(o, bl, bt - lean, 0, -q * 8, w);
        set(o, down, -54, 0, -q * 6, w);
        set(o, back, 74, 0, q * 40, w);
        set(o, df, 4, 0, 0, w);
        set(o, kf, 14, 0, 0, w);
        int f = d.right ? 0 : 1;
        knees[f] = MathHelper.lerp(w, knees[f], fk);
        knees[1 - f] = MathHelper.lerp(w, knees[1 - f], bk);
        o.offset[0] *= 1 - w;
        // (On the back knee as much as on the front foot: whichever holds the hips higher.)
        o.offset[1] = MathHelper.lerp(w, o.offset[1], 12 * cosd(lean) - Math.max(under(ft, fk), 6 * cosd(bt) + 1));
        o.offset[2] = MathHelper.lerp(w, o.offset[2], 12 * sind(lean) * 0.8f);
    }

    private static void add(Pose o, Bone b, int axis, float v) {
        o.set(b, axis, o.get(b, axis) + v);
    }

    private static void mix(Pose o, Bone b, int axis, float v, float w) {
        o.set(b, axis, MathHelper.lerp(w, o.get(b, axis), v));
    }

    private static void set(Pose o, Bone b, float p, float y, float r, float w) {
        mix(o, b, Pose.PITCH, p, w);
        mix(o, b, Pose.YAW, y, w);
        mix(o, b, Pose.ROLL, r, w);
    }
}
