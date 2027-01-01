package net.pglol.katamod.client.story;

/** The last box from the move: brown card, soft at the corners, taped down the middle, with something scribbled on it to say which room. */
final class Carton {
    /** Sixteenths of a block: across, high and deep. */
    static final float W = 9.4f, H = 7.6f, D = 7.6f;
    private static final int CARD = 0xB98A58, EDGE = 0xD3A979, INK = 0x2E2A33, TAPE = 0xD9BE8C;

    final Boxy model = new Boxy(256);

    /** `seed`: no two scuffed alike. Written on, or plain. */
    Carton(int seed, float w, float h, float d, boolean written) {
        Boxy.Part b = model.part(null, 0, 0, 0);
        Boxy.Brush card = (s, x, y, z) -> {
            float across = s < 4 ? x : z, up = s < 2 ? z : y - h / 2, hw = (s < 4 ? w : d) / 2, hh = (s < 2 ? d : h) / 2;
            float k = 1 + .035f * (float) Math.sin(across * 6.2) + .03f * Boxy.speck(across, up, s, seed); // the ridges in it
            int c = Boxy.lit(CARD, k * (s == Boxy.TOP ? 1.07f : s == Boxy.UNDER ? .7f : 1 - .1f * (hh - up) / (2 * hh)));
            float in = Math.min(hw - Math.abs(across), hh - Math.abs(up));
            if (in < .26f) c = Boxy.mix(c, EDGE, .75f);                                     // worn pale along the edges
            else if (in < .8f && Boxy.speck(across, up, s, seed + 5) > .55f) c = Boxy.mix(c, EDGE, .45f);
            if (Math.hypot(hw - Math.abs(across), hh - Math.abs(up)) < 1 + .5 * Boxy.speck(Math.signum(across), Math.signum(up), s, seed + 7)) c = Boxy.lit(c, .84f); // and crushed at the corners
            // The flaps' seam along the top and a little way down each end, and the tape over it.
            boolean end = s == Boxy.LEFT || s == Boxy.RIGHT, over = s == Boxy.TOP || s == Boxy.UNDER || end && y > h - 2.4f - .25f * Boxy.speck(z, 0, 0, seed + 9);
            if (s < 2 && Math.abs(z) < .15f) c = Boxy.lit(c, .62f);
            if (over && Math.abs(z) < 1.05f) {
                c = Boxy.mix(c, TAPE, Math.abs(z) < .13f && s < 2 ? .55f : .8f);
                if (Math.abs(z) > .85f) c = Boxy.lit(c, 1.1f);
                else if (Boxy.speck(x * .6f, 0, z * 2, seed + 13) > .7f) c = Boxy.lit(c, 1.12f); // (a crease in it, shining)
            }
            if (!written) return c;
            if (s == Boxy.FRONT || s == Boxy.BACK) {
                float sx = s == Boxy.FRONT ? -x : x;
                if (scrawl(sx, y - h / 2)) return 0xFF000000 | INK;
                // this way up: two arrows
                float ax = Math.abs(sx - (hw - 1.6f)) - .55f, ay = y - h / 2 + 1.9f;
                if (Math.abs(ax) < .14f && ay > -1 && ay < .9f || ay > .3f && ay < 1.1f && Math.abs(Math.abs(ax) - (1.1f - ay) * .6f) < .14f) return Boxy.mix(c, 0x8C3B34, .85f);
            }
            if (s == Boxy.RIGHT && y < 4.6f && y > 2.2f && Math.abs(z) < 2.1f) { // a paper label, written over
                float ly = y - 3.4f;
                if (Math.abs(z) > 1.95f || Math.abs(ly) > 1.06f) return Boxy.lit(0xEFE8D8, .86f);
                boolean line = Math.abs(ly - .45f - .12f * (float) Math.sin(z * 7)) < .12f && z < 1.4f && z > -1.5f || Math.abs(ly + .3f - .14f * (float) Math.sin(z * 9 + 1)) < .12f && z < .6f && z > -1.5f;
                return line ? 0xFF3A3F5C : Boxy.lit(0xEFE8D8, 1);
            }
            return c;
        };
        Boxy.box(b, 0, h / 2, 0, w, h, d, card);
        // The lids, not quite flat, their ends standing a hair off the top.
        for (int f = -1; f <= 1; f += 2) Boxy.box(b, 0, h + .09f, f * d * .25f, w - .1f, .22f, d / 2 - .1f, (s, x, y, z) -> s == Boxy.TOP ? card.at(Boxy.TOP, x, h, z) : Boxy.lit(EDGE, s == Boxy.UNDER ? .6f : .92f)).tilt(f * 1.6f, 0, 0);
        Boxy.box(b, 0, h + .2f, 0, w + .06f, .1f, 2, (s, x, y, z) -> Boxy.lit(TAPE, .98f + .05f * Boxy.speck(x * .7f, 0, z, seed + 17)));
        for (int f = -1; f <= 1; f += 2) Boxy.box(b, f * (w / 2 + .03f), h - 1.1f, 0, .1f, 2.6f, 2, (s, x, y, z) -> Boxy.lit(TAPE, .94f + .05f * Boxy.speck(0, y, z, seed + 19)));
        model.done();
        model.pose();
    }

    /** A marker, in a hurry: a loop, a few ups and downs, and a line under it. Nothing anyone could read. */
    private static boolean scrawl(float x, float y) {
        float r = .17f;
        if (Math.abs(Math.hypot(x + 2.9f, (y - 1.1f) * .8f) - .62f) < r) return true;
        if (x > -2.3f && x < 1.9f && Math.abs(y - 1.05f - .6f * (float) Math.sin(x * 4.1 + Math.sin(x * 1.7)) * (1 - .12f * (x + 2.3f))) < r + .05f) return true;
        return x > -3.4f && x < 1.5f && Math.abs(y + .15f - .1f * (float) Math.sin(x * 1.3) - .03f * x) < r - .03f;
    }
}
