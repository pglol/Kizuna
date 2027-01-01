package net.pglol.katamod.client.story;

import org.joml.Vector3f;

/** The family's dog: a small rust and cream one with its tail curled over its back, a red collar and a brass tag. What it's made of, and how it moves. */
final class Dog {
    private static final int RUST = 0xC9793B, DEEP = 0xA2582A, PALE = 0xE3A766, CREAM = 0xF6EAD4, SHADE = 0xDCC9AB, DARK = 0x2A2022, PINK = 0xD98A86, TONGUE = 0xE07F86, RED = 0xB23A37, BRASS = 0xE0AE4E;
    /** How big it's drawn: its shoulder's a bit under a player's knee. */
    static final float SIZE = 0.8f;

    final Boxy model = new Boxy(512);
    private final Boxy.Part root, spine, chest, hips, neck, head, jaw, tongue, lids, tag;
    private final Boxy.Part[] ears = new Boxy.Part[2], tail = new Boxy.Part[6], upper = new Boxy.Part[4], lower = new Boxy.Part[4], paw = new Boxy.Part[4];

    // ---- how it is this moment: set, then pose() ----

    /** Blocks a second, and how far through a stride (turns). */
    float speed, stride;
    /** 0 stood .. 1 sat; 0 up .. 1 crouched down in front, to play. */
    float sit, bow;
    /** Degrees: its head to its left, down, over on its right. */
    float look, nod, cock;
    /** 0 still .. 1 its whole back end goes; tongue out; a bark (1 as it's let out); eyes shut. */
    float wag, pant, bark, blink;
    /** Off the ground: how high (blocks), and its nose up or down with it (degrees). */
    float up, lean;
    /** Seconds, for everything that goes on by itself. */
    float time;

    Dog() {
        root = model.part(null, 0, 0, 0);
        spine = model.part(root, 0, 7.4f, 0);
        chest = model.part(spine, 0, 0, 0);
        hips = model.part(spine, 0, 0, 0);

        Boxy.Brush coat = (s, x, y, z) -> {
            float edge = -1.0f + .7f * Boxy.speck(x + s, 0, z, 3) + (z > 4 ? (z - 4) * .9f : 0);
            if (y < edge || s == Boxy.UNDER) return fur(Math.abs(x) < 1.6 ? CREAM : SHADE, x, y, z, .06f);
            int c = y < edge + 1.1f ? Boxy.mix(PALE, RUST, (y - edge) / 1.1f) : RUST;
            if (Math.abs(x) < 1.3f + .5f * Boxy.speck(0, y, z, 5) && s == Boxy.TOP) c = Boxy.mix(c, DEEP, .6f); // (darker down its back)
            return fur(c, x, y, z, .07f);
        };
        Boxy.box(chest, 0, .1f, 2.5f, 5.2f, 5.6f, 5.8f, coat).foot(.8f, 1).top(.84f, 1);
        Boxy.box(chest, 0, .6f, 4.7f, 5.6f, 5.4f, 2.6f, coat).foot(.72f, .9f).top(.86f, .9f).tilt(-14, 0, 0);
        Boxy.Brush bib = (s, x, y, z) -> fur(s == Boxy.TOP ? PALE : Math.abs(x) > 1.9f + .5f * Boxy.speck(0, y, 0, 9) ? PALE : CREAM, x, y, z, .06f);
        Boxy.box(chest, 0, .5f, 6.1f, 4.2f, 4.6f, 1.6f, bib).foot(.55f, .7f).tilt(-18, 0, 0);
        for (int i = 0; i < 3; i++) Boxy.box(chest, (i - 1) * 1.15f, -1.7f - (i == 1 ? .5f : 0), 5.9f, 1.3f, 1.8f, 1.2f, bib).foot(.3f, .5f).tilt(-12, 0, (i - 1) * 12);
        for (int f = -1; f <= 1; f += 2) Boxy.box(chest, f * 2.35f, .1f, 3.3f, 1.2f, 4.2f, 3.2f, coat).foot(.8f, .8f).top(.6f, .8f);

        Boxy.box(hips, 0, .1f, -1.4f, 4.8f, 4.9f, 4.2f, coat).foot(.8f, 1).top(.85f, 1);
        Boxy.box(hips, 0, .2f, -3.9f, 5.2f, 5.3f, 3.6f, coat).foot(.78f, .9f).top(.84f, .9f);
        Boxy.Brush seat = (s, x, y, z) -> fur(Math.abs(x) < 1.5f + .4f * Boxy.speck(0, y, 0, 11) || y < 0 ? CREAM : PALE, x, y, z, .06f);
        Boxy.box(hips, 0, -.2f, -5.9f, 3.9f, 3.9f, 1, seat).foot(.7f, .8f).top(.8f, .8f);

        // its legs: front left, front right, back left, back right
        for (int i = 0; i < 4; i++) {
            int f = i % 2 == 0 ? 1 : -1;
            boolean fore = i < 2;
            upper[i] = model.part(fore ? chest : hips, f * 1.65f, fore ? -1.6f : -1.1f, fore ? 3.6f : -3.9f);
            float len = fore ? 2.7f : 3;
            lower[i] = model.part(upper[i], 0, -len, 0);
            paw[i] = model.part(lower[i], 0, fore ? -2.35f : -2.55f, 0);
            Boxy.Brush leg = (s, x, y, z) -> {
                float in = s == (f > 0 ? Boxy.RIGHT : Boxy.LEFT) ? 1.2f : 0, e = -2.1f + in + .5f * Boxy.speck(x + s, 0, z, 13);
                return fur(y < e ? CREAM : y < e + .7f ? PALE : RUST, x, y, z, .07f);
            };
            if (fore) Boxy.box(upper[i], 0, -1.3f, 0, 2.1f, 4, 2.5f, leg).foot(.8f, .74f);
            else {
                Boxy.box(upper[i], f * .2f, -.7f, .1f, 2.3f, 4.6f, 3.9f, leg).foot(.78f, .56f).top(.8f, .8f);
                Boxy.box(upper[i], f * .5f, -1.2f, -1.1f, 1.6f, 3.2f, 1.9f, leg).foot(.5f, .5f).tilt(14, 0, 0);
            }
            Boxy.Brush sock = (s, x, y, z) -> fur(y > -.3f + .4f * Boxy.speck(x + s, 0, z, 17) && s != Boxy.FRONT ? PALE : CREAM, x, y, z, .05f);
            Boxy.box(lower[i], 0, -1.15f, 0, 1.65f, 2.9f, 1.75f, sock).foot(.94f, .94f);
            Boxy.Brush foot = (s, x, y, z) -> {
                if (s == Boxy.UNDER) return fur(0x4A3636, x, y, z, .05f);
                boolean toe = s == Boxy.FRONT || s == Boxy.TOP && z > .7f; // (the lines between them)
                if (toe && Math.abs(Math.abs(x) - .36f) < .13f) return 0xFF000000 | 0xBDA88C;
                return s == Boxy.FRONT && y < -.45f && Math.abs(Math.abs(x) % .72f - .05f) < .14f ? 0xFF3A2C2C : fur(CREAM, x, y, z, .04f);
            };
            Boxy.box(paw[i], 0, -.28f, .4f, 2, .95f, 2.6f, foot).top(.88f, .84f);
        }

        // its neck and the collar round it
        neck = model.part(chest, 0, 2, 4.6f);
        Boxy.Brush ruff = (s, x, y, z) -> {
            float e = 1.2f + .6f * Boxy.speck(0, y, 0, 19);
            return fur(s == Boxy.FRONT || s != Boxy.BACK && s != Boxy.TOP && z > e ? CREAM : s == Boxy.BACK && Math.abs(x) < 1.1f ? DEEP : RUST, x, y, z, .07f);
        };
        Boxy.box(neck, 0, .9f, .5f, 4.7f, 4.8f, 4.5f, ruff).top(.9f, .9f);
        Boxy.Brush band = (s, x, y, z) -> s == Boxy.TOP || s == Boxy.UNDER ? 0xFF7E2826 : Boxy.lit(RED, y > 1.45f || y < .75f ? .78f : Boxy.speck(x + z, 0, 0, 23) > .75f ? 1.2f : 1);
        Boxy.box(neck, 0, 1.1f, .5f, 5.1f, 1.1f, 4.9f, band);
        Boxy.box(neck, 1.5f, 1.1f, 2.98f, .9f, 1.2f, .25f, (s, x, y, z) -> s == Boxy.FRONT && Math.abs(x - 1.5f) < .2f && Math.abs(y - 1.1f) < .35f ? 0xFF5E1E1C : 0xFFC9CDD2);
        tag = model.part(neck, 0, .7f, 3.05f);
        Boxy.box(tag, 0, -.15f, 0, .35f, .5f, .2f, (s, x, y, z) -> 0xFFB9BDC4);
        Boxy.box(tag, 0, -.95f, 0, 1.25f, 1.25f, .28f, (s, x, y, z) -> {
            double r = Math.hypot(x, y + .95f);
            return s < Boxy.FRONT || s > Boxy.BACK ? 0xFFB98734 : r > .72 ? 0 : r > .5 ? 0xFFC18F3A : x + y > -.75f ? 0xFFF6D583 : Boxy.lit(BRASS, 1);
        });

        // its head
        head = model.part(neck, 0, 3, .9f);
        Boxy.Brush skull = (s, x, y, z) -> {
            float ax = Math.abs(x);
            if (s == Boxy.UNDER) return fur(CREAM, x, y, z, .05f);
            if (s == Boxy.FRONT) {
                if (Math.hypot(ax - 1.75f, (y - 3.75f) * 1.2f) < .62f) return fur(CREAM, x, y, z, .04f); // the spots over its eyes
                if (y < 1.5f + .35f * Boxy.speck(x, 0, 0, 29) && ax > 1.2f) return fur(CREAM, x, y, z, .04f);
                if (ax < .5f && y > 2.4f) return fur(DEEP, x, y, z, .05f); // the crease down its brow
            }
            if ((s == Boxy.LEFT || s == Boxy.RIGHT) && y < .9f + .5f * Boxy.speck(0, 0, z, 31) + (z > 1 ? .6f : 0)) return fur(y < .2f ? CREAM : PALE, x, y, z, .05f);
            return fur(s == Boxy.TOP && ax < 1 ? DEEP : RUST, x, y, z, .07f);
        };
        Boxy.box(head, 0, 2.1f, .5f, 6, 4.8f, 4.9f, skull).top(.86f, .88f).front(.94f, 1);
        Boxy.Brush cheek = (s, x, y, z) -> fur(s == Boxy.BACK || y > 1.9f ? RUST : y > 1.3f ? PALE : CREAM, x, y, z, .05f);
        for (int f = -1; f <= 1; f += 2) {
            Boxy.box(head, f * 2.75f, 1, .7f, 1.5f, 2.9f, 3.2f, cheek).top(.5f, .8f).foot(.7f, .8f).tilt(0, 0, f * 6);
            Boxy.box(head, f * 3, .2f, .1f, 1, 1.9f, 1.6f, cheek).foot(.35f, .4f).tilt(8, 0, f * 16);
            Boxy.box(head, f * 2.9f, 1.2f, -1, .9f, 1.9f, 1.4f, cheek).foot(.35f, .4f).tilt(14, 0, f * 14);
        }
        Boxy.Brush muzzle = (s, x, y, z) -> {
            float ax = Math.abs(x);
            if (s == Boxy.TOP) return fur(ax < .75f ? z > 4.6f ? PALE : RUST : CREAM, x, y, z, .05f);
            if (s == Boxy.FRONT && ax < .14f && y < 1.3f) return 0xFF5C4440;
            if (s != Boxy.BACK && y < -.02f) return 0xFF6A4E48; // its lip
            if ((s == Boxy.LEFT || s == Boxy.RIGHT) && y < .9f && Boxy.speck(0, y * 2, z * 2, 37) > .82f) return 0xFFC9B394; // whiskers' roots
            return fur(CREAM, x, y, z, .035f);
        };
        Boxy.box(head, 0, .95f, 3.9f, 3.3f, 2.1f, 3, muzzle).front(.78f, .86f).top(.84f, 1);
        Boxy.box(head, 0, 1.75f, 5.35f, 1.35f, .95f, .8f, (s, x, y, z) -> s == Boxy.TOP && Math.abs(x) < .4f ? 0xFF6F6468 : s == Boxy.FRONT && Math.abs(Math.abs(x) - .38f) < .15f && y < 1.75f ? 0xFF0E0A0C : 0xFF000000 | DARK).foot(.7f, .9f);
        jaw = model.part(head, 0, 0, 2.2f);
        Boxy.box(jaw, 0, -.25f, 1.45f, 2.5f, .75f, 2.7f, (s, x, y, z) -> s == Boxy.TOP ? 0xFF7A4044 : fur(CREAM, x, y, z, .04f)).front(.8f, .8f);
        tongue = model.part(jaw, 0, .16f, 1);
        Boxy.box(tongue, 0, 0, 1.2f, 1.4f, .28f, 2.6f, (s, x, y, z) -> Math.abs(x) < .14f ? 0xFFC9636C : Boxy.lit(TONGUE, 1 + .05f * Boxy.speck(x, y, z, 41)));
        for (int f = -1; f <= 1; f += 2) {
            // Dark, with a warm rim low down and a light in it; its eyelids are their own.
            float at = f * 1.65f;
            Boxy.box(head, f * 1.65f, 2.3f, 2.92f, 1.25f, 1.35f, .3f, (s, x, y, z) -> {
                float ax = x - at, ay = y - 2.3f;
                if (s != Boxy.FRONT) return 0xFF1B1416;
                if (ax > .02f && ax < .36f && ay > .12f && ay < .46f) return 0xFFFFFFFF;
                if (ax < -.15f && ax > -.4f && ay < -.2f && ay > -.45f) return 0xFF9A6A44;
                return Math.abs(ax) + Math.abs(ay) > 1.06f ? 0xFF7A4526 : ay < -.3f ? 0xFF4B2E22 : 0xFF21181A;
            });
        }
        lids = model.part(head, 0, 2.95f, 3.05f);
        for (int f = -1; f <= 1; f += 2) Boxy.box(lids, f * 1.65f, -.66f, .06f, 1.4f, 1.45f, .22f, (s, x, y, z) -> y < -1.15f ? 0xFF5A3420 : fur(RUST, x, y, z, .05f));
        for (int i = 0; i < 2; i++) {
            int f = i == 0 ? 1 : -1;
            ears[i] = model.part(head, f * 2, 4.1f, .1f);
            Boxy.box(ears[i], f * .05f, 1.1f, 0, 2.5f, 2.9f, 1.3f, (s, x, y, z) -> {
                if (s == Boxy.FRONT) return Math.abs(x - f * .05f) < .72f - (y - .2f) * .05f && y < 2 ? fur(y < .5f ? CREAM : PINK, x, y, z, .05f) : fur(RUST, x, y, z, .06f);
                return fur(y > 1.9f ? DEEP : RUST, x, y, z, .07f);
            }).top(.26f, .45f).tilt(4, 0, -f * 5);
            Boxy.box(ears[i], -f * .35f, .35f, .62f, .8f, 1.2f, .4f, (s, x, y, z) -> fur(CREAM, x, y, z, .05f)).top(.3f, .5f); // (the tuft in it)
        }

        // its tail, curled up and over
        float[] thick = {1.9f, 2.5f, 2.9f, 2.8f, 2.3f, 1.5f};
        for (int i = 0; i < 6; i++) {
            tail[i] = model.part(i == 0 ? hips : tail[i - 1], 0, i == 0 ? 2 : 1.45f, i == 0 ? -5.3f : 0);
            int n = i;
            Boxy.box(tail[i], 0, .75f, 0, thick[i], 2.1f, thick[i], (s, x, y, z) -> {
                float e = -.2f + n * .12f + .4f * Boxy.speck(x, y + n * 3, 0, 43);
                return fur(s == Boxy.BACK || s < Boxy.FRONT && z < e || s > Boxy.BACK && z < e ? n > 3 ? CREAM : RUST : CREAM, x, y + n * 2, z, .07f);
            }).foot(i == 0 ? 1 : .94f, i == 0 ? 1 : .94f).top(i == 5 ? .5f : .92f, i == 5 ? .5f : .92f);
        }
        model.done();
    }

    private static int fur(int c, float x, float y, float z, float much) {
        return Boxy.lit(c, 1 + much * (.65f * Boxy.speck(x, y * .6f, z, 1) + .35f * Boxy.speck(x * 2, y, z * 2, 2)));
    }

    private static float sin(double turns) {
        return (float) Math.sin(turns * Math.PI * 2);
    }

    private static float mix(float a, float b, float k) {
        return a + (b - a) * k;
    }

    private static float ease(float a, float b, float v) {
        float k = Math.max(0, Math.min(1, (v - a) / (b - a)));
        return k * k * (3 - 2 * k);
    }

    /** Every part put where it belongs for how it is. */
    void pose() {
        float go = ease(.1f, .9f, speed), run = ease(2.2f, 4.2f, speed), air = ease(0, .12f, up), breath = sin(time * (pant > .3f ? 2.6 : .45)) * (1 - go);
        root.turn(0, 0, 0);
        root.dy = 0;
        float heave = run * sin(stride + .02);
        spine.turn(-34 * sit + 21 * bow + 7 * run * sin(stride + .06) - lean, 0, 1.5f * (1 - run) * go * sin(stride));
        // At a run its back bends and stretches with each bound.
        float bend = run * (13 * sin(stride + .3));
        chest.turn(bend * .5f - 4 * bow - 4 * sit, 0, 0);
        hips.turn(-bend + 4 * bow + 10 * sit, 6 * wag * sin(time * 3.4) * (1 - sit * .6f), 2.5f * wag * sin(time * 3.4 + .1));
        for (int i = 0; i < 4; i++) {
            boolean fore = i < 2, left = i % 2 == 0;
            // At a trot, corner to corner; at a run, both in front and then both behind, one just ahead of the other.
            double trot = stride + (fore == left ? 0 : .5), bound = stride + (fore ? .5 : 0) + (left ? .07 : -.07);
            float t = sin(trot), tl = Math.max(0, sin(trot + .25)), g = sin(bound), gl = Math.max(0, sin(bound + .25));
            float a = go * mix(-24 * t, -46 * g - (fore ? 4 : -6), run), b = go * mix((fore ? -46 : 42) * tl, (fore ? -76 : 62) * gl, run);
            // (the front one's knee folds its foot back and up; the back one's hock the same)
            b = Math.abs(b);
            if (fore) {
                a = mix(a, 38, sit) - 52 * bow;
                b = mix(b, 0, sit) - 56 * bow;
            } else {
                a = mix(a - 10, -60, sit) - 24 * bow;
                b = mix(b + 18, 156, sit);
            }
            if (air > 0) { // tucked up, then out for the ground
                a = mix(a, fore ? -38 : 30, air * .7f);
                b = mix(b, fore ? 40 : 34, air * .7f);
            }
            upper[i].turn(a, 0, 0);
            lower[i].turn(b, 0, 0);
            float flat = -(a + b) - (fore ? chest.pitch : hips.pitch) - spine.pitch; // (its paw near enough level when it's on it)
            paw[i].turn(mix(flat, 26, Math.max(go * (fore || run > .5f ? (run > .5f ? gl : tl) : tl), air)), 0, 0);
        }
        neck.turn(mix(0, 24, run) + 30 * sit - 22 * bow - 5 * heave - 10 * bark - bend * .3f + lean * .5f + 1.5f * breath, look * .45f, 0);
        head.turn(nod + mix(0, -20, run) + 4 * sit - 9 * bark + 1.2f * (1 - run) * go * sin(stride * 2), look * .55f, cock);
        jaw.turn(Math.max(pant * (13 + 4 * sin(time * 2.6)), bark * 30), 0, 0);
        tongue.gone = pant < .25f;
        tongue.dz = -1 + 1.3f * pant;
        tongue.turn(12 + 7 * sin(time * 2.6 + .1), 0, 3);
        lids.gone = blink < .1f;
        for (int i = 0; i < 2; i++) {
            int f = i == 0 ? 1 : -1;
            float flick = Math.max(0, sin(time * .23 + i * .37) - .96f) * 25 * sin(time * 7);
            ears[i].turn(-58 * run - 6 * bark - 26 * wag * .35f * (1 - run) + 8 * run * heave + 9 * flick, f * (6 + 20 * run), -f * (4 * run) + cock * .25f);
        }
        // Wagged from the root, the end of it a beat behind; let out straighter at a run.
        float[] curl = {-38, 46, 50, 52, 48, 40};
        for (int i = 0; i < 6; i++) {
            float late = i * .07f;
            tail[i].turn(mix(curl[i], i == 0 ? -62 : 19, run * .75f) + 5 * heave, (i < 2 ? 1 : .4f) * (3 + 17 * wag) * sin(time * 3.4 - late), (i == 0 ? 24 : 7) * wag * sin(time * 3.4 - late) + go * 4 * sin(stride - late));
        }
        tag.turn(-spine.pitch - chest.pitch - neck.pitch * .8f + 14 * go * sin(stride * 2), 0, 12 * go * sin(stride + .2) + 8 * wag * sin(time * 3.4));
        model.pose();
        // Down on whatever's lowest (a paw, its seat), and off it in the middle of a bound.
        float low = 99;
        Vector3f v = new Vector3f();
        for (Boxy.Part p : paw) for (int k = -1; k <= 1; k += 2) low = Math.min(low, p.now.transformPosition(v.set(0, -.75f, .4f + k * 1.2f)).y);
        low = Math.min(low, hips.now.transformPosition(v.set(0, -2.3f, -5.4f)).y);
        root.dy = -low + run * 1.5f * Math.max(0, sin(stride + .12)) + up * 16 / SIZE;
        model.pose();
    }
}
