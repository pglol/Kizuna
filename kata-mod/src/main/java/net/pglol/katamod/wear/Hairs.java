package net.pglol.katamod.wear;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;

final class Hairs {
    private Hairs() {}

    static void hang() {
        Rail.hair("windswept", "Windswept", "japanese boys straight short", Hairs::windswept);
        Rail.hair("wolf_cut", "Wolf cut", "japanese wavy long", Hairs::wolf);
        Rail.hair("two_block", "Two-block curtain", "japanese boys straight short", Hairs::twoBlock);
        Rail.hair("over_one_eye", "Over one eye", "japanese straight short", Hairs::overOneEye);
        Rail.hair("curly_mop", "Curly mop", "american curly short", Hairs::curlyMop);
        Rail.hair("undercut", "Undercut", "american boys straight short", Hairs::undercut);
        Rail.hair("pompadour", "Pompadour", "american japanese boys straight short", Hairs::pompadour);
        Rail.hair("buzz_cut", "Buzz cut", "american boys straight short", Hairs::buzz);
        Rail.hair("middle_part", "Middle part", "japanese american boys straight short", Hairs::middlePart);
        Rail.hair("textured_crop", "Textured crop", "american boys straight short", Hairs::crop);
        Rail.hair("side_part", "Side part", "american boys straight short", Hairs::sidePart);
        Rail.hair("mullet", "Mullet", "american japanese boys wavy long", Hairs::mullet);
        Rail.hair("wolf_tail", "Wolf tail", "japanese straight long", Hairs::wolfTail);
        Rail.hair("top_knot", "Top knot", "japanese boys straight long", Hairs::topKnot);
        Rail.hair("man_bun", "Loose bun", "american boys wavy long", Hairs::manBun);
        Rail.hair("hime_cut", "Hime cut", "japanese girls straight long", Hairs::hime);
        Rail.hair("long_waves", "Long waves", "american girls wavy long", Hairs::longWaves);
        Rail.hair("long_curls", "Long curls", "american girls curly long", Hairs::longCurls);
        Rail.hair("high_ponytail", "High ponytail", "japanese american girls straight long", Hairs::ponytail);
        Rail.hair("low_twin_tails", "Low twin tails", "japanese girls straight long", Hairs::lowTwins);
        Rail.hair("high_twin_tails", "High twin tails", "japanese girls straight long", Hairs::highTwins);
        Rail.hair("bob", "Bob", "japanese american girls straight short", Hairs::bob);
        Rail.hair("flipped_bob", "Flipped bob", "american girls straight short", Hairs::flipped);
        Rail.hair("slanted_bob", "Slanted bob", "japanese american girls straight short", Hairs::slanted);
        Rail.hair("pixie_cut", "Pixie cut", "american girls straight short", Hairs::pixie);
        Rail.hair("space_buns", "Space buns", "american japanese girls straight short", Hairs::spaceBuns);
        Rail.hair("side_braid", "Side braid", "american girls straight braids long", Hairs::sideBraid);
        Rail.hair("crown_braid", "Crown braid", "american girls straight braids short", Hairs::crownBraid);
        Rail.hair("half_up_ribbon", "Half up, ribbon", "japanese girls straight long", Hairs::halfUp);
        Rail.hair("shaggy", "Shaggy", "american japanese wavy long", Hairs::shaggy);
        // spikes
        Rail.hair("tall_spikes", "Tall spikes", "japanese boys straight short spiky", Hairs::tallSpikes);
        Rail.hair("soft_spikes", "Soft spikes", "japanese straight short spiky", Hairs::softSpikes);
        Rail.hair("straight_up_spikes", "Straight-up spikes", "japanese american boys straight short spiky", Hairs::straightUp);
        Rail.hair("swept_back_spikes", "Swept-back spikes", "japanese boys straight short spiky", Hairs::sweptBack);
        Rail.hair("side_swept_spikes", "Side-swept spikes", "japanese straight short spiky", Hairs::sideSwept);
        Rail.hair("wild_spikes", "Wild spikes", "japanese boys straight short spiky", Hairs::wild);
        Rail.hair("faded_spikes", "Faded spikes", "american boys straight short spiky", Hairs::fadedSpikes);
        Rail.hair("front_spikes", "Front spikes", "american boys straight short spiky", Hairs::frontSpikes);
        Rail.hair("long_spikes", "Long spikes", "japanese straight long spiky", Hairs::longSpikes);
        Rail.hair("spiked_mohawk", "Spiked mohawk", "american straight short spiky", Hairs::mohawk);
        Rail.hair("spiky_bob", "Spiky bob", "japanese girls straight short spiky", Hairs::spikyBob);
        Rail.hair("spiky_pigtails", "Spiky pigtails", "japanese girls straight short spiky", Hairs::spikyTails);
        Rail.hair("flame_spikes", "Flame spikes", "japanese straight short spiky", Hairs::flame);
    }

    /**
     * What every head of hair starts from: the scalp painted, and a solid cap under the locks so no skin shows between them. sides,
     * back, brow: how far down it comes (0 the crown .. 16 the chin, half pixels).
     */
    static void cap(Paint p, Tone t, int sides, int back, int brow) {
        for (boolean over : new boolean[] {UNDER, OVER}) for (int f = 0; f < 5; f++) {
            int down = f == FRONT ? brow : f == BACK ? back : f == TOP ? 16 : sides;
            for (int y = 0; y < down; y++) for (int x = 0; x < 16; x++) {
                if ((f == RIGHT || f == LEFT) && y > 7 && (f == RIGHT ? x > 6 && x < 12 : x > 3 && x < 9)) continue; // (round the ear)
                p.px(Area.HEAD, over, f, x, y, mix(mul(t.root(), 0.86f + ((x * 7 + f * 3) % 5) * 0.06f), t.deep(), over ? 0.25f : 0.5f));
            }
        }
    }

    /** Short and messy, blown to one side: a stepped layer over a shorter one, a fringe that parts over one eye, blocks kicked up at the crown. */
    private static void windswept(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 9, 13, 4);
        // the under layer, close to the head
        p.comb(t, BACK, 0.5, -6, 0, 1, 0, 0, 0, -1.5, -0.5, -1, 0.5, -0.5, 0, -1, -2);
        p.comb(t, RIGHT, 0.5, -6, 0, 1, -1, 0, 0, -0.5, -1.5, -1, -2.5, -3.5, -2.5, -1);
        p.comb(t, LEFT, 0.5, -6, 1, 1, 1, 0, 0, -1, -2.5, -3.5, -2.5, -1, -1.5, -0.5);
        // the one over it: starts a step in from the top, longer, cut ragged, its ends turned out
        p.comb(t, BACK, 1, -8, -0.5, 1.5, 0, 3, 0, -3.5, -1.5, -3, -1, -2.5, -3.5);
        p.comb(t, RIGHT, 1, -8, -0.5, 1.5, -1, 3, 0, -1.5, -3.5, -2, -4, -2.5, -4);
        p.comb(t, LEFT, 1, -8, -0.5, 1.5, 1, 3, 0, -4, -2.5, -4, -1.5, -3, -2);
        p.comb(t, BACK, 1.5, -7.5, 0.5, 2, 1, 4, 0, -4.5, -3, -5, -4);
        p.comb(t, RIGHT, 1.5, -7.5, 0.5, 2, -1, 4, 0, -4, -5, -3.5);
        p.comb(t, LEFT, 1.5, -7.5, 1, 2, 1, 4, 0, -3.5, -5, -4);
        // the fringe: two sweeps from a parting over the right eye, a heavier one across the top of them
        p.comb(t, FRONT, 0.6, -8, -0.5, 1, -1, 0, 0, -1.5, -3, -4);
        p.comb(t, FRONT, 0.6, -8, 2.5, 1, 1, 0, 0, -4.5, -3, -3.5, -4.5, -3, -1);
        p.comb(t, FRONT, 1.1, -8, -0.5, 1.5, -1, 2, 0, -4, -5.5);
        p.comb(t, FRONT, 1.1, -8, 2.5, 1.5, 1, 2, 0, -5.5, -4, -5, -3);
        p.top(t, 0.5, new double[] {0.5, 0.8, 1, 0.6}, new double[] {0.9, 1.4, 1.3, 0.9}, new double[] {1.2, 2, 1.7, 1.1}, new double[] {1.1, 1.6, 2.2, 1.4}, new double[] {1, 1.5, 1.4, 0.9}, new double[] {0.5, 1, 0.8, 0.5});
        p.tuft(t, 2.2, -9, -1.5, 2, 2.6, 24, 52);
        p.tuft(t, -2, -8.8, 0, 2, 2.3, -6, -50);
        p.tuft(t, 1, -9, 2.5, 2, 2.6, -52, 16);
        p.tuft(t, 0, -9.3, 0, 1.5, 2.2, 8, 24);
    }

    /** Full at the crown in steps, blocks that frame the face, thinning to long loose ends down the neck. */
    private static void wolf(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 4);
        p.comb(t, BACK, 0.4, -4, 0, 1, 0, 2, 0.5, 1.5, 4, 3, 6, 4.5, 6.5, 3, 2);
        p.comb(t, BACK, 0.8, -6, -0.5, 1.5, 0, 4, 0.25, 0.5, 2.5, 1, 3, 2, 0);
        p.comb(t, BACK, 1.2, -8, -0.5, 1.5, 0, 5, 0, -2.5, -0.5, -2, 0, -1.5, -3);
        p.comb(t, BACK, 1.7, -7.5, 0.5, 2, 1, 6, 0, -4, -2.5, -4.5, -3);
        p.comb(t, RIGHT, 0.7, -6, -0.5, 1.5, -1, 3, 0, 1.5, -0.5, 0.5, -2.5);
        p.comb(t, LEFT, 0.7, -6, 2.5, 1.5, 1, 3, 0, -2.5, 0.5, -0.5, 1.5);
        p.comb(t, RIGHT, 1.1, -8, -0.5, 1.5, -1, 5, 0, -0.5, -2.5, -1, -3.5, -2, -3);
        p.comb(t, LEFT, 1.1, -8, -0.5, 1.5, 1, 5, 0, -3, -2, -3.5, -1, -2.5, -0.5);
        p.comb(t, RIGHT, 1.6, -7.5, 0.5, 2, -1, 6, 0, -3.5, -5, -4);
        p.comb(t, LEFT, 1.6, -7.5, 1.5, 2, 1, 6, 0, -4, -5, -3.5);
        // strands that frame the face, down past the chin
        p.comb(t, FRONT, 0.8, -8, -1, 1, 0, 1, 0.2, 3.5, 0.5);
        p.comb(t, FRONT, 0.8, -8, 7, 1, 0, 1, 0.2, 0, 4);
        p.comb(t, FRONT, 0.6, -8, 1, 1, 1, 0, 0, -3, -4, -3, -4.5, -2.5, -3.5);
        p.comb(t, FRONT, 1.2, -8, -0.5, 1.5, -1, 2, 0, -3.5, -5, -5.5);
        p.comb(t, FRONT, 1.2, -8, 4, 1.5, 1, 2, 0, -5.5, -4.5, -3.5);
        p.top(t, 0.6, new double[] {0.5, 0.9, 1, 0.6}, new double[] {1, 1.7, 1.5, 1}, new double[] {1, 1.9, 2.1, 1.3}, new double[] {1.1, 1.8, 2.2, 1.3}, new double[] {1, 1.6, 1.6, 1}, new double[] {0.5, 1, 0.9, 0.5});
        p.tuft(t, 2.2, -9.2, 0, 2, 2.4, -6, 54);
        p.tuft(t, -2.2, -9.2, 0.4, 2, 2.4, -8, -56);
        p.tuft(t, 0, -9.4, 2.6, 2, 2.4, -56, 4);
    }

    // ---- what the rest are made with, besides comb, top and tuft ----

    /** The same layer on both sides of the head, its ends from the front (u: where it starts, back from the face) to the back. lean: 1 back, -1 forward. */
    private static void pair(Paint p, Tone t, double out, double top, double u, double w, double lean, double kick, double hang, double... ends) {
        double[] other = new double[ends.length];
        for (int i = 0; i < ends.length; i++) other[i] = ends[ends.length - 1 - i];
        p.comb(t, LEFT, out, top, u, w, lean, kick, hang, ends);
        p.comb(t, RIGHT, out, top, 8 - u - w * ends.length, w, -lean, kick, hang, other);
    }

    /** Columns cut off square, side by side: for a blunt edge. */
    private static void blunt(Paint p, Tone t, int face, double out, double top, double u, double w, double hang, double... ends) {
        out += 0.06 + face * 0.01;
        for (int i = 0; i < ends.length; i++) if (ends[i] < 90) {
            double o = out + (i % 2) * 0.2;
            p.strands(p.on(face, u + i * w, top, w, ends[i] - top, out - 1, o), t, top, ends[i], i + face * 11)
                .about(face == RIGHT ? -3.5f : face == LEFT ? 3.5f : 0, (float) top, face == FRONT ? -3.5f : face == BACK ? 3.5f : 0).hang((float) hang);
        }
    }

    /** Everything made since there were this many pieces swings as one, from here. */
    private static void swing(Paint p, int since, double x, double y, double z, double hang) {
        for (Box b : p.boxes.subList(since, p.boxes.size())) {
            if (b.rx == 0 && b.rz == 0) b.about((float) x, (float) y, (float) z);
            b.hang((float) hang);
        }
    }

    /**
     * Spikes: each a square column that narrows block by block to its end. x y z where it grows, w how wide, its length, then degrees:
     * pitch (forward +, back -), roll (to the body's left +, right -), and how much further each of those has turned by its end.
     */
    private static void spikes(Paint p, Tone t, double[]... all) {
        for (double[] q : all) {
            double x = q[0], y = q[1], z = q[2], w = q[3], len = q[4];
            int n = len < 2.4 ? 2 : len < 5 ? 3 : 4, c = p.boxes.size();
            for (int i = 0; i < n; i++) {
                double k = i / (n - 1.0), l = len * (n == 2 ? 0.5 : i == 0 ? 1.25 / n : (1 - 1.25 / n) / (n - 1)), ww = Math.max(0.5, Math.round(w * (1 - 0.72 * k) * 2) / 2.0);
                double a = Math.toRadians(q[5] + (q.length > 7 ? q[7] * k : 0)), b = Math.toRadians(q[6] + (q.length > 8 ? q[8] * k : 0)), root = i == 0 ? 0.6 : 0.25;
                Box g = p.box(Limb.HEAD, x - ww / 2, y - l, z - ww / 2, ww, l + root, ww);
                for (int f = 0; f < 6; f++) for (int j = 0; j < g.down(f); j++) for (int s = 0; s < g.across(f); s++) {
                    double at = f == TOP ? (i + 1.0) / n : f == BOTTOM ? i / (double) n : (i + 1 - (j + 0.5) / g.down(f)) / n;
                    int h = (s + c * 3 + f) * 0x45D9F3B;
                    int v = mix(t.root(), t.tip(), (float) Math.max(0, Math.min(1, (at - 0.5) * 2)));
                    if (at < 0.16) v = mix(v, t.deep(), 0.4f);
                    double off = Math.abs(at - 0.52 - (h >>> 9 & 3) * 0.05);
                    if (f < BOTTOM && off < 0.08) v = mix(v, t.sheen(), 0.8f);
                    else if (f < BOTTOM && off < 0.17) v = mix(v, t.sheen(), 0.3f);
                    if (f == BOTTOM) v = mix(v, t.deep(), 0.8f);
                    else if (f < TOP && g.across(f) > 2 && s == g.across(f) - 1) v = mix(v, t.deep(), 0.35f); // (one edge in shadow)
                    g.px(f, s, j, mul(v, 0.94f + (h >>> 13 & 3) * 0.035f));
                }
                g.hair = true;
                g.about((float) x, (float) y, (float) z).turn((float) Math.toDegrees(a), 0, (float) Math.toDegrees(b));
                x += Math.cos(a) * Math.sin(b) * l;
                y -= Math.cos(a) * Math.cos(b) * l;
                z -= Math.sin(a) * l;
            }
        }
    }

    /**
     * A tied tail: blocks one under another, each a core with narrower columns down its sides, the last splitting into ends of different
     * lengths. Each of parts: the middle of it x and z, its top and bottom, how wide. It all swings from the first.
     */
    private static void tail(Paint p, Tone t, double hang, double[]... parts) {
        int since = p.boxes.size();
        double top = parts[0][2], end = parts[parts.length - 1][3];
        for (int i = 0; i < parts.length; i++) {
            double x = parts[i][0], z = parts[i][1], y = parts[i][2], h = parts[i][3] - y, w = parts[i][4], c = w * 0.5;
            if (i == parts.length - 1) { // (the ends)
                double[][] e = {{-0.5, -0.5, 0.7}, {0, -0.5, 1}, {-0.5, 0, 0.85}, {0, 0, 0.55}};
                for (int k = 0; k < 4; k++) p.strands(p.box(Limb.HEAD, x + e[k][0] * w, y - 0.2, z + e[k][1] * w, c, h * e[k][2] + 0.2, c), t, top, end, i + k * 2);
                continue;
            }
            p.strands(p.box(Limb.HEAD, x - w / 2, y - 0.2, z - w / 2, w, h + 0.3, w), t, top, end, i);
            double a = i % 2 == 0 ? -0.35 : 0.35;
            p.strands(p.box(Limb.HEAD, x - c / 2 + a, y + 0.4, z - w / 2 - 0.35, c, h + 0.2, 0.6), t, top, end, i + 3);
            p.strands(p.box(Limb.HEAD, x - c / 2 - a, y + 0.1, z + w / 2 - 0.25, c, h + 0.6, 0.6), t, top, end, i + 5);
            p.strands(p.box(Limb.HEAD, x - w / 2 - 0.35, y + 0.2, z - c / 2 - a, 0.6, h + 0.5, c), t, top, end, i + 7);
            p.strands(p.box(Limb.HEAD, x + w / 2 - 0.25, y + 0.6, z - c / 2 + a, 0.6, h, c), t, top, end, i + 9);
        }
        swing(p, since, parts[0][0], parts[0][2], parts[0][1], hang);
    }

    /** A hair tie, or a ribbon wound round: its middle and its size. Not hair, so no dye takes to it. */
    private static Box tie(Paint p, double x, double y, double z, double w, double h, double d, int rgb) {
        Box b = p.box(Limb.HEAD, x - w / 2, y - h / 2, z - d / 2, w, h, d).cloth(rgb, 0);
        for (int f = 0; f < 4; f++) for (int i = 0; i < b.across(f); i += 2) for (int j = 0; j < b.down(f); j++) b.px(f, i, j, mul(rgb, 0.8f));
        return b;
    }

    /** A round bun in blocks, r from its middle to its side. */
    private static void bun(Paint p, Tone t, double x, double y, double z, double r) {
        double a = r * 0.62, b = r * 0.86;
        double[][] s = {{r, a, a}, {a, r, a}, {a, a, r}, {b, b, a * 0.8}, {b, a * 0.8, b}, {a * 0.8, b, b}};
        for (int i = 0; i < 6; i++) p.strands(p.box(Limb.HEAD, x - s[i][0], y - s[i][1], z - s[i][2], s[i][0] * 2, s[i][1] * 2, s[i][2] * 2), t, y - r - 0.5, y + r, i * 2 + 1);
        // the twist it's wound in: a band over it and its end tucked in
        p.strands(p.box(Limb.HEAD, x - r * 0.3, y - r - 0.25, z - r * 0.7, r * 0.6, r * 1.3, r * 1.4), t, y - r - 1, y + r, 4);
        p.strands(p.box(Limb.HEAD, x - r * 0.8, y - r * 0.1, z - r * 0.8, r * 1.6, r * 0.5, r * 1.6), t, y - r, y + r * 0.6, 6);
    }

    /** A plait: two rows of blocks, each turned in over the one before, from the first point to the second. links: how many, w: how wide. */
    private static void plait(Paint p, Tone t, double hang, double x0, double y0, double z0, double x1, double y1, double z1, int links, double w) {
        for (int i = 0; i < links * 2; i++) {
            double k = i / (links * 2.0), s = i % 2 == 0 ? -1 : 1, g = w * (1 - 0.3 * k), h = (y1 - y0) / links * 0.95, x = x0 + (x1 - x0) * k, y = y0 + (y1 - y0) * k, z = z0 + (z1 - z0) * k;
            Box b = p.box(Limb.HEAD, x + s * g * 0.27 - g * 0.3, y, z - g * 0.35, g * 0.6, h, g * 0.7);
            p.strands(b, t, y - 0.6, y + h + 1.5, i);
            b.turn(0, 0, (float) (s * 24)).hang((float) hang);
        }
    }

    /** One column that bends from side to side on its way down, block by block: a wave, or a ringlet if it's narrow. */
    private static void ripple(Paint p, Tone t, int face, double out, double u, double w, double step, double amp, double hang, double top, double end) {
        int n = (int) Math.max(2, Math.round((end - top) / step)), at = (int) Math.round(u * 2);
        double h = (end - top) / n;
        out += 0.06 + face * 0.01;
        for (int i = 0; i < n; i++) {
            double way = (i + at & 1) == 0 ? 1 : -1, g = i == n - 1 ? Math.max(0.5, w * 0.6) : w, o = out + (way > 0 ? 0.3 : 0);
            p.strands(p.on(face, u + (w - g) / 2 + way * amp, top + i * h, g, h + 0.25, out - 1, o), t, top + i * h - 0.9 + (i % 2) * 0.5, top + i * h + h * 2.2, at + i)
                .about(0, (float) top, face == BACK ? 3.5f : face == FRONT ? -3.5f : 0).hang((float) hang);
        }
    }

    /** One curl: a block with a smaller one standing out of it, drawn round on itself. (x y z): its middle; (nx ny nz) which way is out. */
    private static void curl(Paint p, Tone t, double x, double y, double z, double w, double nx, double ny, double nz) {
        for (int i = 0; i < 2; i++) {
            double g = i == 0 ? w : w * 0.62, o = i == 0 ? 0 : w * 0.34, a = i == 0 ? 0 : w * 0.16;
            Box b = p.box(Limb.HEAD, x + nx * o - g / 2 + a, y + ny * o - g / 2 - a, z + nz * o - g / 2, g, g, g);
            b.hair = true;
            for (int f = 0; f < 6; f++) {
                int n = b.across(f), m = b.down(f);
                for (int j = 0; j < m; j++) for (int s = 0; s < n; s++) {
                    boolean edge = j == 0 || s == 0 || j == m - 1 || s == n - 1;
                    int c = edge ? j == 0 || s == 0 && j < m - 1 ? mix(t.root(), t.sheen(), i == 1 ? 0.55f : 0.25f) : mix(t.root(), t.deep(), 0.25f) : s == 1 && j == 1 ? mix(t.root(), t.deep(), 0.75f) : t.root();
                    if (f == BOTTOM) c = mix(c, t.deep(), 0.6f);
                    b.px(f, s, j, mul(c, 0.95f + ((s * 3 + j * 5 + f) % 4) * 0.03f));
                }
            }
        }
    }

    /** Clipped at the sides and behind: thin plates, closer the lower they are, the skin showing through. top: where it starts. */
    private static void clipped(Paint p, double top) {
        double[][] side = {{0.2, top, 7.9, -5.4 - top, 0.5}, {0.5, -5.4, 7.3, 1.3, 0.36}, {0.9, -4.1, 1.7, 1.6, 0.24}, {5, -4.1, 2.7, 1.5, 0.28}, {5.6, -2.6, 2.1, 1.1, 0.16}}; // (from the face back)
        for (double[] q : side) {
            clip(p, p.on(LEFT, q[0], q[1], q[2], q[3], -0.1, q[4]));
            clip(p, p.on(RIGHT, 8 - q[0] - q[2], q[1], q[2], q[3], -0.1, q[4]));
        }
        double[][] back = {{0.1, top, 7.8, -4.6 - top, 0.5}, {0.4, -4.6, 7.2, 1.6, 0.36}, {0.9, -3, 6.2, 1.2, 0.22}};
        for (double[] q : back) clip(p, p.on(BACK, q[0], q[1], q[2], q[3], -0.1, q[4]));
        for (int f : ROUND) if (f != FRONT) for (int y = 0; y < (f == BACK ? 13 : 9); y++) for (int x = 0; x < 16; x++) {
            if (f == BACK || !(y > 7 && (f == RIGHT ? x > 6 && x < 12 : x > 3 && x < 9))) p.px(Area.HEAD, UNDER, f, x, y, fuzz(p, x, y, y / 2.0 - 8));
        }
    }

    private static int fuzz(Paint p, int i, int j, double y) {
        float skin = (float) Math.max(0.05, Math.min(0.66, (y + 7.4) * 0.115)) + ((i + j & 1) == 0 ? 0.06f : 0);
        return mul(mix(p.hair, p.flesh, skin), (i * 3 + j) % 4 == 0 ? 0.9f : 1);
    }

    private static void clip(Paint p, Box b) {
        for (int f = 0; f < 6; f++) for (int j = 0; j < b.down(f); j++) for (int i = 0; i < b.across(f); i++) b.px(f, i, j, fuzz(p, i, j, f == TOP ? b.y : b.y + (j + 0.5) / 2));
        b.hair = true;
    }

    /** Drawn back close to the head: bars along the sides, each stepping up (rise) as it goes back, and flat columns up the back. low: where the nape is. */
    private static void slick(Paint p, Tone t, double rise, double low) {
        for (int s = 0; s < 2; s++) for (int i = 0; i < 6; i++) {
            double y = -7.9 + i * 1.25, from = i < 2 ? -0.3 : i == 2 ? 0.4 : i == 3 ? 4.6 : 5;
            if (y > low) break;
            for (int j = 0; j < 3; j++) {
                double w = (8.4 - from) / 3, u = from + j * w;
                p.strands(p.on(s == 0 ? LEFT : RIGHT, s == 0 ? u : 8 - u - w - 0.1, y - j * rise, w + 0.1, 1.35, -0.3, 0.55 + (i + j) % 2 * 0.15 + j * 0.08), t, -7 - j * 0.4, 0, i + j * 2);
            }
        }
        blunt(p, t, BACK, 0.5, -7.9, 0, 1, 0, low, low + 0.5, low, low + 0.5, low + 0.5, low, low + 0.5, low);
    }

    /** A bow: two loops, a knot, two ends. Cloth, not hair. */
    private static void bow(Paint p, double x, double y, double z, int rgb) {
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, x + (s < 0 ? -1.6 : 0.4), y - 0.7, z, 1.2, 1.4, 1).cloth(rgb, 0);
            Box b = p.box(Limb.HEAD, x + (s < 0 ? -3.4 : 1.4), y - 1.4, z - 0.1, 2, 2.4, 1.2).cloth(rgb, 0.3);
            b.rect(BACK, 1, 2, 2, 2, mul(rgb, 0.62f)).rect(s < 0 ? RIGHT : LEFT, 0, 1, 1, 3, mul(rgb, 0.55f));
            p.box(Limb.HEAD, x + (s < 0 ? -1.5 : 0.3), y + 0.5, z + 0.1, 1.2, 2.4, 0.5).cloth(rgb, 0.3);
            p.box(Limb.HEAD, x + (s < 0 ? -2 : 0.8), y + 2.8, z + 0.15, 1.2, 1.5, 0.5).cloth(mul(rgb, 0.94f), 0);
        }
        p.box(Limb.HEAD, x - 0.6, y - 0.8, z + 0.2, 1.2, 1.5, 1.2).cloth(mul(rgb, 1.1f), 0);
    }

    /** The crown of the head itself painted, for a top with nothing else under it. */
    private static void scalpTop(Paint p, Tone t) {
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            p.px(Area.HEAD, UNDER, TOP, x, y, mix(t.root(), t.deep(), 0.4f));
            if (y < 2) p.px(Area.HEAD, UNDER, FRONT, x, y, mix(t.root(), t.deep(), 0.3f));
        }
    }

    /** Takes the hair off the layer that stands off the head: for styles that lie close. */
    private static void bare(Paint p) {
        for (int f = 0; f < 5; f++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) p.clear(Area.HEAD, OVER, f, x, y);
    }

    /** The top of a head parted down the middle; peak: how high it stands each side of the parting. */
    private static void parted(Paint p, Tone t, double peak) {
        p.top(t, 0.4, row(0.6, 0.8, 0.8, 0.6), row(1, 1.2, 1.1, 0.8), row(peak, peak + 0.2, peak, 1), row(0.35, 0.35, 0.35, 0.35), row(peak, peak + 0.2, peak, 1), row(1, 1.2, 1.1, 0.8), row(0.6, 0.8, 0.8, 0.6));
    }

    private static double[] row(double... h) {
        return h;
    }

    // ---- the heads of hair ----

    /** Clipped close at the sides; long and heavy above, falling in two curtains from a parting. */
    private static void twoBlock(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        clipped(p, -7.5);
        p.comb(t, BACK, 1, -8, -0.5, 1.5, 0, 2, 0, -4.5, -5, -4, -5, -4.5, -5);
        p.comb(t, BACK, 1.5, -7.8, 0, 2, 0, 3, 0, -5.5, -5, -5.5, -5);
        pair(p, t, 1.1, -8, -0.5, 1.5, 0, 2, 0, -4, -4.5, -5, -4.5, -5, -4.5);
        pair(p, t, 1.7, -7.8, 0, 2, 0, 3, 0, -5, -5.5, -5, -5.5);
        // the curtains: longer the further from the parting
        p.comb(t, FRONT, 0.7, -8, 5, 1, 1, 0, 0, -5, -4, -3, -2);
        p.comb(t, FRONT, 0.7, -8, -1, 1, -1, 0, 0, -2, -2.5, -3, -4, -5);
        p.comb(t, FRONT, 1.3, -8.4, 5.5, 1.5, 1, 2, 0, -5.5, -4);
        p.comb(t, FRONT, 1.3, -8.4, -0.5, 1.5, -1, 2, 0, -4, -4.5, -5.5);
        p.top(t, 0.9, row(0.6, 1, 1, 0.6), row(1.2, 1.9, 1.6, 1), row(1.7, 2.2, 2, 1.2), row(1.4, 2, 2, 1.2), row(0.5, 0.9, 1.9, 1.2), row(1.6, 2.1, 1.8, 1), row(0.8, 1.2, 1, 0.6));
    }

    /** A long fringe stepping down across one eye, close at the other side, longer behind. */
    private static void overOneEye(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 15, 3);
        p.comb(t, BACK, 0.4, -5, 0, 1, 0, 1, 0.2, 1, 2.5, 1.5, 3, 2, 3, 1, 2);
        p.comb(t, BACK, 0.9, -7, -0.5, 1.5, 0, 2, 0, -1.5, 0, -1, 0.5, -0.5, -1);
        p.comb(t, BACK, 1.3, -8, 0, 2, 0, 3, 0, -4, -3, -3.5, -4);
        p.comb(t, RIGHT, 0.7, -7.5, -0.5, 1.5, -1, 2, 0, -0.5, -1.5, -3, -2, -1, 0);
        p.comb(t, RIGHT, 1.2, -8, 0, 2, 0, 3, 0, -3.5, -4.5, -3.5, -2.5);
        p.comb(t, LEFT, 0.6, -7.5, 0, 1, 1, 1, 0, -3, -4, -4.5, -3, -3.5, -2, -1.5, -0.5);
        p.comb(t, LEFT, 1, -8, 0, 2, 1, 2, 0, -5, -5.5, -4.5, -3.5);
        p.comb(t, FRONT, 0.6, -8, -1, 1, -1, 0, 0, 1, 0, -1, -2, -3, -4, -4.5, -5.5, -5.5);
        p.comb(t, FRONT, 1.1, -8.5, -0.5, 1.5, -1, 1, 0, -1.5, -2.5, -4, -5, -6);
        p.comb(t, FRONT, 1.5, -8.8, 0.5, 2, -1, 2, 0, -4.5, -6);
        p.top(t, 0.6, row(0.6, 0.9, 1, 0.6), row(1.4, 1.5, 1.4, 0.9), row(1.9, 2, 1.8, 1.1), row(2, 2.2, 1.9, 1.1), row(1.3, 1.9, 1.7, 1), row(0.5, 0.8, 0.9, 0.5));
        spikes(p, t, new double[] {1.8, -9.3, 2.5, 2, 2.4, -50, 30}, new double[] {-1.4, -9.6, 1, 2, 2.2, -12, -48});
    }

    /** Curls piled all over and tumbling onto the brow. */
    private static void curlyMop(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 9, 13, 5);
        for (int r = 0; r < 4; r++) for (int i = 0; i < 5; i++) {
            double u = -4.05 + i * 1.9 + (r % 2) * 0.5, y = -7.6 + r * 1.75, o = 4.9 + (r == 1 ? 0.6 : r == 2 ? 0.4 : 0) + ((i * 7 + r * 3) % 3) * 0.3, w = 2.1 + ((i + r) % 3) * 0.3;
            if (r < 3 || i % 2 == 0) curl(p, t, u, y + (i % 2) * 0.5, o, w, 0, 0, 1);
            if (r == 3 && u < 1.5 || r == 2 && u < -2.5) continue;
            for (int s = -1; s <= 1; s += 2) curl(p, t, s * o, y + ((i + (s > 0 ? 1 : 0)) % 2) * 0.5, u, w, s, 0, 0);
        }
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
            double x = -3.9 + i * 1.95, z = -4 + j * 2, far = Math.max(Math.abs(x), Math.abs(z));
            curl(p, t, x + (j % 2) * 0.4 - 0.2, -8.7 - (far < 1 ? 1.5 : far < 3 ? 1.1 : 0.1) - ((i * 5 + j * 3) % 3) * 0.3, z, 2.3, 0, -1, 0);
        }
        double[][] brow = {{-4.3, -5.6, 2.2}, {-2.6, -6.3, 2.2}, {-0.9, -5.9, 2}, {0.9, -6.5, 2.2}, {2.6, -6, 2.1}, {4.3, -5.3, 2.2}, {-3.4, -7.9, 2.4}, {-1.2, -8, 2.4}, {1.2, -8.1, 2.4}, {3.5, -7.8, 2.4}, {-4.7, -3.7, 1.5}, {4.7, -3.3, 1.5}};
        for (double[] q : brow) curl(p, t, q[0], q[1], -4.9, q[2], 0, 0, -1);
    }

    /** Clipped sides; the top long, pushed up off the brow and back. */
    private static void undercut(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        clipped(p, -7.6);
        scalpTop(p, t);
        // steps that rise behind the brow and fall back over the crown
        double[][] at = {{-4.6, 1.2, 2}, {-3, 2.4, 2.2}, {-1, 2.9, 2}, {0.8, 2.3, 2}, {2.6, 1.7, 2}};
        for (int i = 0; i < 6; i++) for (int j = 0; j < 5; j++) {
            double x = -4.5 + i * 1.5, side = i == 0 || i == 5 ? 0.9 : i == 1 || i == 4 ? 0.3 : 0, h = at[j][1] - side + ((i * 3 + j) % 3) * 0.25;
            p.strands(p.box(Limb.HEAD, x, -8 - h, at[j][0] - (i % 2) * 0.3, 1.5, h + 0.7, at[j][2] + 0.2), t, -10.6, -6, i * 3 + j);
        }
        for (int i = 0; i < 5; i++) spikes(p, t, new double[] {-3.4 + i * 1.7, -8.6, 3.4, 1.8, 2.8 + (i % 2) * 0.9, -98 - (i % 3) * 9, (i - 2) * 6, -24, 0});
        spikes(p, t, new double[] {-4.2, -8.6, 1, 1.6, 2, -70, -40}, new double[] {4.2, -8.6, 1, 1.6, 2, -70, 40});
        p.comb(t, FRONT, 1, -9, 1.5, 1, -1, 2, 0, -5.2);
        p.comb(t, FRONT, 0.8, -8.6, 2.5, 0.5, -1, 0, 0, -6.2);
    }

    /** A high roll over the brow, the sides slicked back to meet behind. */
    private static void pompadour(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 2);
        bare(p);
        slick(p, t, 0.1, -1.4);
        for (int i = 0; i < 7; i++) {
            double x = -4.55 + i * 1.3, c = new double[] {1.5, 0.5, 0.1, 0, 0.1, 0.5, 1.5}[i], o = (i % 2) * 0.2;
            double[][] q = {{-5.6 + c * 0.4, -9 + c * 0.2, 1.3, 2}, {-6.7 + c * 0.7 - o, -11 + c, 2.3, 2.6}, {-6 + c * 0.5, -12.2 + c + o, 2.2, 3}, {-3.6, -12 + c * 1.1 - o, 4, 2.3}, {-1.6, -11.1 + c + o, 3.2, 2.3}, {0.5, -10 + c * 0.6, 2.2, 2.2}, {2.4, -9.2 + c * 0.3 - o * 0.5, 1.6, 2.4}};
            for (double[] b : q) p.strands(p.box(Limb.HEAD, x, b[1], b[0], 1.3, b[2], b[3]), t, -12, -7.5, i * 2 + (int) (b[0] + 8));
        }
        p.comb(t, FRONT, 2.4, -9.4, 5, 0.5, -1, 0, 0, -6.2); // (one strand that won't stay up)
    }

    /** Clipped short all over, its edges sharp: a low dome, stepping in, two lines cut over each ear. */
    private static void buzz(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        clipped(p, -8.3);
        scalpTop(p, t);
        double[][] dome = {{-4.3, -8.55, -4.3, 8.6, 1, 8.6}, {-3.8, -8.9, -3.7, 7.6, 0.6, 7.6}, {-2.7, -9.15, -2.5, 5.4, 0.5, 5.6}, {-4.3, -7.6, -4.35, 1.6, 1.7, 0.6}, {2.7, -7.6, -4.35, 1.6, 1.7, 0.6}, {-2.8, -7.6, -4.3, 5.6, 0.9, 0.5}};
        for (double[] q : dome) clip(p, p.box(Limb.HEAD, q[0], q[1], q[2], q[3], q[4], q[5]));
        for (int i = 0; i < 7; i++) for (int j = 0; j < 7; j++) if ((i + j) % 2 == 0) { // the nap of it
            double x = -3.9 + i * 1.3, z = -3.9 + j * 1.3, far = Math.max(Math.abs(x), Math.abs(z));
            clip(p, p.box(Limb.HEAD, x - 0.5, far > 3.5 ? -8.75 : far > 2 ? -9.1 : -9.35, z - 0.5, 1, 0.6, 1));
        }
        for (int i = 0; i < 2; i++) for (int f : new int[] {LEFT, RIGHT}) p.on(f, f == LEFT ? 2.5 + i * 0.5 : 2.5 - i * 0.5, -6.6 + i, 3, 0.5, 0.1, 0.52).fill(mix(p.flesh, p.hair, 0.15f));
    }

    /** Parted down the middle, two smooth wings to the jaw. */
    private static void middlePart(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 14, 2);
        p.comb(t, BACK, 0.6, -7, 0, 1, 0, 0, 0, -0.5, -1, 0, -0.5, 0, -0.5, -1, -0.5);
        p.comb(t, BACK, 1, -8, -0.5, 1.5, 0, 1, 0, -2.5, -2, -3, -2, -3, -2.5);
        pair(p, t, 0.7, -8, 0, 1, -1, 0, 0, -1, -1.5, -2, -3, -2.5, -2, -1, -0.5);
        pair(p, t, 1.2, -8, -0.5, 1.5, -1, 2, 0, -2, -3, -4, -3.5, -3, -2.5);
        for (int s = 0; s < 2; s++) { // each wing steps out and down from the parting
            double[] in = {-6.5, -5.5, -3.5, -1.5, -0.5}, o = {-6.5, -4, -2};
            for (int i = 0; i < 5; i++) p.comb(t, FRONT, 0.6 + i * 0.05, -8, s == 0 ? 4 + i : 3 - i, 1, s == 0 ? 1 : -1, 0, 0, in[i]);
            for (int i = 0; i < 3; i++) p.comb(t, FRONT, 1.2, -8.3, s == 0 ? 4.5 + i * 1.5 : 2 - i * 1.5, 1.5, s == 0 ? 1 : -1, 2, 0, o[i]);
        }
        p.top(t, 0.6, row(0.5, 0.8, 0.9, 0.6), row(1.2, 1.5, 1.4, 1), row(1.7, 1.9, 1.7, 1.1), row(0.4, 0.5, 1, 1.1), row(1.7, 1.9, 1.7, 1.1), row(1.2, 1.5, 1.4, 1), row(0.5, 0.8, 0.9, 0.6));
    }

    /** Faded sides, a choppy top brushed forward to a short rough edge. */
    private static void crop(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        clipped(p, -7.3);
        scalpTop(p, t);
        p.comb(t, BACK, 0.8, -8, 0, 1.5, 0, 0, 0, -6.5, -6, -6.5, -6, -6.5);
        pair(p, t, 0.8, -8, 0, 1.5, -1, 0, 0, -6, -6.5, -6, -6.5, -6.5);
        p.comb(t, FRONT, 0.7, -8, 0, 1, 0, 0, 0, -6, -5.5, -6, -5, -5.5, -6, -5, -6);
        p.comb(t, FRONT, 1.2, -8.4, 0.25, 1.5, 0, 3, 0, -7, -6.3, -7, -6.5, -6.8);
        p.top(t, 0.4, row(0.6, 1, 0.7, 1, 0.6), row(1.2, 0.8, 1.5, 0.9, 1), row(0.9, 1.7, 1, 1.5, 0.8), row(1.5, 1, 1.8, 1, 1.1), row(0.9, 1.6, 1, 1.4, 0.8), row(1.3, 0.9, 1.4, 0.9, 0.9), row(0.6, 1, 0.6, 0.9, 0.5));
        for (int i = 0; i < 7; i++) spikes(p, t, new double[] {-3.3 + (i % 4) * 2.1 + (i > 3 ? 1 : 0), -8.9, i > 3 ? 0.4 : -2.4, 1.5, 1.7, 48, (i % 3 - 1) * 14}); // (tipped forward)
    }

    /** A neat low parting, the long side combed over in a smooth step. */
    private static void sidePart(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 7, 12, 2);
        bare(p);
        blunt(p, t, BACK, 0.5, -7.5, 0, 1, 0, -2.5, -2, -2, -1.5, -1.5, -2, -2, -2.5);
        blunt(p, t, BACK, 0.9, -8, 0, 2, 0, -5, -4, -4, -5);
        pair(p, t, 0.5, -7.5, 0.2, 1.5, 1, 0, 0, -3, -4.5, -4.5, -3, -2.5);
        // the long side: bars laid across from the parting, over the edge and down
        for (int j = 0; j < 6; j++) {
            double z = -5 + j * 1.6, k = j < 2 ? 0.5 : j < 4 ? 0.2 : -0.3, o = (j % 2) * 0.2;
            double[][] q = {{0.9, -9.7 - k * 0.6, 1.9, 1.9}, {-1.6, -10.5 - k - o, 2.7, 2.7}, {-3.9, -10 - k - o, 2.5, 2.3}, {-5.1, -9 - k * 0.5, 1.6, 2.9}, {-5.3, -6.9, 1.3, 1.4 - j * 0.1}};
            for (double[] b : q) p.strands(p.box(Limb.HEAD, b[0], b[1], z, b[2], b[3], 1.65), t, -10.4, -5, j * 3 + (int) (b[0] + 6));
        }
        for (int j = 0; j < 5; j++) { // the short side
            p.strands(p.box(Limb.HEAD, 3.1, -8.8 + (j % 2) * 0.15, -4.4 + j * 1.8, 1.5, 1.4, 1.8), t, -8.8, -5, j);
            p.strands(p.box(Limb.HEAD, 4, -8.2, -4.2 + j * 1.75, 0.95, 2.6 - (j % 2) * 0.4, 1.75), t, -8.4, -4, j + 3);
        }
        p.comb(t, FRONT, 0.9, -8.8, -0.7, 1.2, -1, 2, 0, -5.8, -6.8, -7);
    }

    /** Short and spiky on top, close at the sides, long and flicked out behind. */
    private static void mullet(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 7, 16, 4);
        p.comb(t, BACK, 0.4, -5, -0.5, 1.5, 0, 3, 0.3, 4, 5.5, 4.5, 6, 5, 4);
        p.comb(t, BACK, 0.9, -6.5, 0, 1, 0, 5, 0.2, 1.5, 3, 2, 3.5, 2.5, 3, 2, 1);
        p.comb(t, BACK, 1.3, -8, -0.5, 1.5, 0, 6, 0, -2, -0.5, -1.5, 0, -1, -2);
        pair(p, t, 0.6, -8, 0, 1, 1, 1, 0, -3, -4.5, -5, -4.5, -3.5, -2, -1, 0);
        pair(p, t, 1, -8, 0, 2, 1, 2, 0, -5.5, -6, -5.5, -4);
        p.comb(t, FRONT, 0.6, -8, 0, 1, 0, 0, 0, -4.5, -5.5, -5, -6, -5, -5.5, -5, -4.5);
        p.top(t, 0.5, row(0.6, 0.9, 1, 0.6), row(1.1, 1.5, 1.4, 1), row(1.2, 1.7, 1.7, 1), row(1.1, 1.5, 1.4, 1), row(0.6, 0.9, 1, 0.6));
        spikes(p, t, new double[] {-3, -8.6, -2.6, 2, 2.6, 28, -34}, new double[] {-0.6, -9, -3, 2.2, 3, 30, -6}, new double[] {2.2, -8.8, -2.8, 2, 2.7, 28, 26},
            new double[] {-2, -9.2, 0, 2.2, 3, 2, -22}, new double[] {1, -9.4, -0.3, 2.4, 3.3, 4, 8}, new double[] {3.4, -8.6, 0, 2, 2.6, 0, 44}, new double[] {-1, -9, 2.6, 2.2, 2.8, -34, -10}, new double[] {2, -9, 2.6, 2.2, 2.8, -34, 20});
    }

    /** The wolf cut, tied: rough layers on top, one long tail from the nape down the back. */
    private static void wolfTail(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 15, 4);
        p.comb(t, BACK, 0.5, -6, 0, 1, 0, 0, 0, -1, -0.5, 0, 0, 0, 0, -0.5, -1);
        p.comb(t, BACK, 1.1, -8, -0.5, 1.5, 0, 5, 0, -3.5, -2.5, -3.5, -2, -3, -4);
        p.comb(t, BACK, 1.6, -7.8, 0.5, 2, 1, 6, 0, -5, -4, -5.5);
        tie(p, 0, -0.9, 5.3, 2.2, 1.1, 2, 0x8C3B3B);
        tail(p, t, 0.5, new double[] {0, 5.5, -0.5, 2, 2.2}, new double[] {0.2, 5.2, 2, 5, 2.6}, new double[] {-0.1, 5, 5, 8, 2.4}, new double[] {0.2, 4.9, 8, 10.4, 2}, new double[] {0.1, 4.9, 10.4, 13, 1.6});
        pair(p, t, 0.7, -7, -0.5, 1.5, 1, 3, 0, 0, -1.5, -3, -2.5, -1.5, -1);
        pair(p, t, 1.1, -8, -0.5, 1.5, 1, 5, 0, -2.5, -3.5, -4.5, -3, -4, -3);
        pair(p, t, 1.6, -7.6, 0.5, 2, 1, 6, 0, -5, -4, -5);
        p.comb(t, FRONT, 0.8, -8, -1, 1, 0, 1, 0.2, 2.5, -1);
        p.comb(t, FRONT, 0.8, -8, 7, 1, 0, 1, 0.2, -1, 2);
        p.comb(t, FRONT, 0.6, -8, 1, 1, -1, 0, 0, -3.5, -4, -5, -4, -5.5, -4.5);
        p.comb(t, FRONT, 1.2, -8, -0.5, 1.5, -1, 2, 0, -3.5, -5, -6);
        p.comb(t, FRONT, 1.2, -8, 4, 1.5, 1, 2, 0, -6, -5, -4);
        p.top(t, 0.6, row(0.5, 0.9, 1, 0.6), row(1, 1.7, 1.5, 1), row(1.2, 2.1, 1.8, 1.2), row(1.1, 1.8, 2.1, 1.2), row(1, 1.6, 1.6, 1), row(0.5, 1, 0.9, 0.5));
        spikes(p, t, new double[] {2.4, -9.2, 0, 2, 2.6, -6, 52}, new double[] {-2.4, -9.2, 1, 2, 2.6, -14, -54}, new double[] {0.4, -9.4, 2.4, 2.2, 2.6, -54, 8});
    }

    /** Drawn up tight to a knot on the crown, its ends standing like a brush; strands loose at the temples. */
    private static void topKnot(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 2);
        bare(p);
        slick(p, t, 0.5, -0.9);
        p.top(t, 0.35, row(0.6, 0.8, 0.9, 0.9, 0.6), row(0.8, 1, 1.3, 1.3, 0.8), row(0.9, 1.3, 1.8, 1.8, 1), row(0.8, 1, 1.3, 1.3, 0.8), row(0.6, 0.8, 0.9, 0.9, 0.6));
        p.strands(p.box(Limb.HEAD, -1.4, -10.6, -0.2, 2.8, 2, 2.8), t, -11, -7, 2);
        tie(p, 0, -11, 1.2, 2.4, 1.1, 2.4, 0xD8D2C4);
        spikes(p, t, new double[] {0, -11.3, 1.2, 2, 3.8, -8, 0}, new double[] {-0.7, -11.3, 1, 1.5, 3.2, 8, -32}, new double[] {0.7, -11.3, 1, 1.5, 3, 4, 34}, new double[] {0, -11.3, 0.6, 1.5, 2.8, 38, 6}, new double[] {0.2, -11.3, 1.8, 1.5, 3.2, -46, -6});
        p.comb(t, FRONT, 0.6, -7.6, -0.7, 1, -1, 0, 0.2, 1.5);
        p.comb(t, FRONT, 0.6, -7.6, 7.7, 1, 1, 0, 0.2, 0.5);
        p.comb(t, FRONT, 0.5, -8, 2, 1, -1, 1, 0, -5);
        pair(p, t, 0.9, -6.5, 0.6, 1, 0, 2, 0.1, -1.5);
    }

    /** Loosely pulled back to a soft round bun behind, a few pieces fallen out of it. */
    private static void manBun(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 2);
        slick(p, t, 0.35, -1);
        pair(p, t, 1, -8, 0, 1.5, 1, 0, 0, -5.5, -5, -5.5, -5, -5.5);
        p.comb(t, BACK, 1, -8, 0, 1.6, 0, 1, 0, -3, -2.5, -2, -2.5, -3);
        p.top(t, 0.7, row(0.6, 1, 1.1, 0.8), row(1.3, 1.8, 1.5, 1.1), row(1.5, 2.1, 1.9, 1.5), row(1.2, 1.7, 1.6, 1.2), row(0.6, 1, 1.1, 0.8));
        tie(p, 0, -6.7, 5.4, 2.6, 2.6, 1, 0x2B2C33);
        bun(p, t, 0, -7.1, 7, 2.2);
        spikes(p, t, new double[] {1, -8.8, 7, 1, 1.9, -30, 40}, new double[] {-1.2, -8.6, 7.6, 1, 1.6, -50, -40});
        for (int s = -1; s <= 1; s += 2) { // what's come loose
            ripple(p, t, FRONT, 0.9, s < 0 ? -0.7 : 7.5, 1.2, 1.5, 0.25, 0.1, -8, s < 0 ? 0 : -1);
            ripple(p, t, BACK, 0.5, s < 0 ? 1.6 : 5.6, 0.9, 1.2, 0.2, 0.2, -1.5, s < 0 ? 1.8 : 1.2);
        }
    }

    /** Long and dead straight: a fringe cut level, locks cut level at the jaw, the rest level at the small of the back. */
    private static void hime(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 4);
        blunt(p, t, BACK, 0.4, -5, -0.5, 1, 0.25, 9, 9, 9, 9, 9, 9, 9, 9, 9);
        blunt(p, t, BACK, 0.9, -8, 0, 1.333, 0.15, 7.5, 7.5, 7.5, 7.5, 7.5, 7.5);
        for (int s = 0; s < 2; s++) {
            int f = s == 0 ? LEFT : RIGHT;
            blunt(p, t, f, 0.5, -8, 0, 1, 0, -1, -1, -1, -1, -1, -1, -1, -1);
            blunt(p, t, f, 1, -8, s == 0 ? -0.6 : 5.6, 1, 0, 0, 0, 0);
            blunt(p, t, f, 0.9, -8, s == 0 ? 2.5 : 0, 1.1, 0, -2.5, -2.5, -2.5, -2.5, -2.5);
            blunt(p, t, FRONT, 0.8, -8, s == 0 ? 7.4 : -0.4, 1, 0, 0);
        }
        blunt(p, t, FRONT, 0.6, -8, 0.5, 1, 0, -4.9, -4.9, -4.9, -4.9, -4.9, -4.9, -4.9);
        blunt(p, t, FRONT, 1, -8.3, 0.2, 1.52, 0, -6.1, -6.1, -6.1, -6.1, -6.1);
        p.top(t, 0.5, row(0.6, 0.7, 0.7, 0.6), row(0.9, 1.1, 1.1, 0.9), row(0.9, 1.3, 1.3, 1), row(0.9, 1.3, 1.3, 1), row(0.9, 1.1, 1.1, 0.9), row(0.6, 0.7, 0.7, 0.6));
    }

    /** Parted to one side and falling in big loose waves, before the shoulders and down the back. */
    private static void longWaves(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 2);
        double[] a = {6, 7.5, 7, 8.5, 7, 6.5}, b = {2.5, 4.5, 3.5, 4.5, 2.5};
        for (int i = 0; i < 6; i++) ripple(p, t, BACK, 0.5, -0.9 + i * 1.6, 1.75, 2, 0.4, 0.25, -5, a[i]);
        for (int i = 0; i < 5; i++) ripple(p, t, BACK, 1.1, -0.5 + i * 1.8, 2, 2, 0.45, 0.15, -7.9, b[i]);
        for (int s = 0; s < 2; s++) {
            int f = s == 0 ? LEFT : RIGHT;
            for (int i = 0; i < 4; i++) ripple(p, t, f, 0.9, s == 0 ? -0.4 + i * 2.1 : 6.3 - i * 2.1, 2.2, 2, 0.35, 0, -8, i == 0 ? -0.5 : -0.9);
            for (int i = 0; i < 3; i++) ripple(p, t, f, 1.5, s == 0 ? 0.4 + i * 2.3 : 5.3 - i * 2.3, 2.3, 2, 0.35, 0, -7.6, -3 + (i % 2) * 0.8);
            ripple(p, t, FRONT, 0.8, s == 0 ? 6.9 : -0.9, 2, 2, 0.4, 0.2, -8, s == 0 ? 6 : 5.2);
            ripple(p, t, FRONT, 1.2, s == 0 ? 7.2 : -0.9, 1.7, 2, 0.4, 0.15, -8.2, s == 0 ? 2.8 : 3.6);
        }
        p.comb(t, FRONT, 0.9, -8.4, 0, 1.5, -1, 2, 0, -3.5, -5, -6.5);
        p.comb(t, FRONT, 0.9, -8.4, 5, 1.2, 1, 2, 0, -6.5, -5);
        p.top(t, 0.8, row(0.6, 0.9, 1, 0.6), row(1.5, 1.7, 1.6, 1.1), row(2, 2.2, 2, 1.3), row(1.8, 2, 2, 1.3), row(0.5, 0.8, 1.9, 1.3), row(1.5, 1.7, 1.6, 1.1), row(0.6, 0.9, 1, 0.6));
    }

    /** A great soft cloud of ringlets down to the shoulder blades. */
    private static void longCurls(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 4);
        double[] a = {3.5, 5, 4.2, 5.6, 4.6, 5.2, 3.6}, b = {1, 2.4, 1.4, 2.8, 1.6, 1};
        for (int i = 0; i < 7; i++) ripple(p, t, BACK, 0.7, -1.2 + i * 1.5, 1.3, 1.2, 0.3, 0.2, -5, a[i]);
        for (int i = 0; i < 6; i++) ripple(p, t, BACK, 1.6, -0.9 + i * 1.65, 1.4, 1.2, 0.3, 0.1, -7.2, b[i]);
        for (int s = 0; s < 2; s++) {
            int f = s == 0 ? LEFT : RIGHT;
            for (int i = 0; i < 5; i++) ripple(p, t, f, 1.2 + (i % 2) * 0.5, s == 0 ? -0.6 + i * 1.8 : 7.2 - i * 1.8, 1.4, 1.2, 0.3, 0, -7.6, -0.4 - (i % 2) * 0.9);
            for (int i = 0; i < 3; i++) ripple(p, t, f, 2.2, s == 0 ? 0.6 + i * 2.2 : 6 - i * 2.2, 1.5, 1.2, 0.3, 0, -6.6, -1.6 - (i % 2));
            ripple(p, t, FRONT, 0.9, s == 0 ? 7.4 : -0.8, 1.4, 1.2, 0.3, 0.2, -7.4, 3.2);
            ripple(p, t, FRONT, 1.5, s == 0 ? 8.4 : -1.8, 1.4, 1.2, 0.3, 0.1, -7, 1.4);
        }
        for (int i = 0; i < 5; i++) for (int j = 0; j < 4; j++) {
            double x = -4 + i * 2, z = -3.6 + j * 2.5, far = Math.max(Math.abs(x), Math.abs(z) - 0.6);
            curl(p, t, x + (j % 2) * 0.5 - 0.25, -8.6 - (far < 1 ? 1.2 : far < 3.2 ? 0.9 : 0), z, 2.6, 0, -1, 0);
        }
        double[][] brow = {{-3.6, -6.4}, {-1.9, -7}, {0, -6.6}, {1.9, -7}, {3.6, -6.3}};
        for (double[] q : brow) curl(p, t, q[0], q[1], -4.8, 2, 0, 0, -1);
    }

    /** Swept up smooth and tied high, a long full tail; a light fringe and a strand each side. */
    private static void ponytail(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 3);
        bare(p);
        slick(p, t, 0.6, -0.9);
        p.top(t, 0.35, row(0.5, 0.7, 0.9, 1, 0.9), row(0.8, 1, 1.3, 1.6, 1.6), row(0.9, 1.2, 1.6, 2, 2), row(0.8, 1, 1.3, 1.6, 1.6), row(0.5, 0.7, 0.9, 1, 0.9));
        p.strands(p.box(Limb.HEAD, -1.5, -10.3, 3.6, 3, 2.6, 2), t, -11, -7, 1);
        tie(p, 0, -9.6, 5.8, 2.7, 2.5, 1, 0x3E5A78);
        tail(p, t, 0.5, new double[] {0, 7.2, -10.8, -8, 2.4}, new double[] {0.1, 7.7, -9.2, -5, 2.9}, new double[] {-0.1, 7.4, -5, -1, 3}, new double[] {0.1, 6.8, -1, 3, 2.8}, new double[] {-0.2, 6.2, 3, 6.4, 2.4}, new double[] {0, 5.8, 6.4, 9.6, 2});
        p.comb(t, FRONT, 0.6, -8, 0.5, 1, -1, 0, 0, -4, -5, -4.5, -5.5);
        p.comb(t, FRONT, 0.6, -8, 4.5, 1, 1, 0, 0, -5.5, -4.5, -5);
        p.comb(t, FRONT, 0.9, -8.3, 1, 1.5, 0, 1, 0, -6, -6.5, -6, -6.5);
        p.comb(t, FRONT, 0.7, -8, -0.6, 1, 0, 0, 0.15, 1);
        p.comb(t, FRONT, 0.7, -8, 7.6, 1, 0, 0, 0.15, 1);
    }

    /** Parted down the back and tied low each side, the tails brought forward over the shoulders. */
    private static void lowTwins(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 14, 4);
        parted(p, t, 1.4);
        blunt(p, t, BACK, 0.5, -7.9, 0, 1, 0, -1.5, -1, -0.8, -2.2, -2.2, -0.8, -1, -1.5);
        blunt(p, t, BACK, 0.9, -8, -0.3, 1.3, 0, -3, -3.5, -4.5);
        blunt(p, t, BACK, 0.9, -8, 4.4, 1.3, 0, -4.5, -3.5, -3);
        pair(p, t, 0.6, -8, 0, 1, 1, 0, 0, -2.5, -2.5, -3, -2, -2, -1.5, -1.5, -1.5);
        pair(p, t, 1, -8, -0.3, 1.5, 1, 1, 0, -4.5, -5, -4, -4.5, -4);
        for (int s = -1; s <= 1; s += 2) {
            p.strands(p.box(Limb.HEAD, s < 0 ? -6 : 3.8, -2.9, -0.6, 2.2, 1.8, 2.8), t, -4, 0, 3);
            tie(p, s * 5.3, -1.2, -0.3, 2.3, 1, 2.3, 0x3E5A78);
            tail(p, t, 0.3, new double[] {s * 5.6, -1.6, -1, 0.6, 2.2}, new double[] {s * 5.2, -4, -0.3, 2.4, 2.4}, new double[] {s * 4.8, -4.6, 2.2, 5, 2.5}, new double[] {s * 4.6, -4.7, 5, 7.6, 2.2}, new double[] {s * 4.5, -4.6, 7.6, 10, 1.8});
        }
        p.comb(t, FRONT, 0.6, -8, 0, 1, 0, 0, 0, -4, -4.5, -5, -4.5, -5, -4.5, -5, -4);
        p.comb(t, FRONT, 1, -8.3, 0.2, 1.5, 0, 1, 0, -5.8, -6.3, -5.8, -6.3, -5.8);
    }

    /** Tied high at both sides, and long: they spring out and fall past the elbows. */
    private static void highTwins(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 9, 14, 4);
        bare(p);
        parted(p, t, 1.5);
        slick(p, t, 0.5, -1);
        for (int s = -1; s <= 1; s += 2) {
            p.strands(p.box(Limb.HEAD, s < 0 ? -5.6 : 3.4, -9.6, 0.6, 2.2, 2.8, 2.8), t, -10, -6, 2);
            tie(p, s * 6, -8.4, 2, 1, 2.6, 2.6, 0xA8434E);
            tail(p, t, 0.45, new double[] {s * 7.3, 2, -9.9, -7, 2.3}, new double[] {s * 7.9, 2.1, -8.6, -4, 2.9}, new double[] {s * 7.8, 2.4, -4, 0.5, 3}, new double[] {s * 8, 2.8, 0.5, 4.5, 2.8}, new double[] {s * 7.8, 3, 4.5, 7.5, 2.4}, new double[] {s * 8, 3.1, 7.5, 10.4, 2});
        }
        p.comb(t, FRONT, 0.7, -8, -0.6, 1, 0, 0, 0.1, 0.5);
        p.comb(t, FRONT, 0.7, -8, 7.6, 1, 0, 0, 0.1, 0.5);
        p.comb(t, FRONT, 0.6, -8, 0.5, 1, 0, 0, 0, -4, -4.5, -5, -4, -5, -4.5, -4);
        p.comb(t, FRONT, 1, -8.3, 0.2, 1.5, 0, 1, 0, -6, -5.6, -6.2, -5.6, -6);
    }

    /** Rounded and full, to the jaw, its edge level and turned in; a soft full fringe. */
    private static void bob(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 15, 4);
        for (int f : new int[] {BACK, LEFT, RIGHT}) {
            blunt(p, t, f, 0.6, -6, -0.3, 1.08, 0, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2);
            blunt(p, t, f, 1.2, -7.8, -0.6, 1.53, 0, -0.9, -0.6, -0.9, -0.6, -0.9, -0.6);
            blunt(p, t, f, 1.7, -7.2, 0, 1.6, 0, -2, -1.6, -2, -1.6, -2);
        }
        for (int s = 0; s < 2; s++) {
            blunt(p, t, FRONT, 0.9, -8, s == 0 ? 7.2 : -1, 1.8, 0, -0.4);
            blunt(p, t, FRONT, 1.3, -7.8, s == 0 ? 7.8 : -1.2, 1.4, 0, -1.8);
        }
        p.comb(t, FRONT, 0.6, -8, 0.5, 1, 0, 0, 0, -4.5, -5, -4.5, -5, -4.5, -5, -4.5);
        blunt(p, t, FRONT, 1.1, -8.3, 0.4, 1.44, 0, -5.8, -6, -5.8, -6, -5.8);
        p.top(t, 0.9, row(0.5, 0.7, 0.7, 0.5), row(1.1, 1.4, 1.4, 1), row(1.4, 1.9, 1.8, 1.2), row(1.4, 1.9, 1.8, 1.2), row(1.1, 1.4, 1.4, 1), row(0.5, 0.7, 0.7, 0.5));
    }

    /** Off the brow under a band, full over the crown, and flicked up all round at the neck. */
    private static void flipped(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 15, 2);
        for (int f : new int[] {BACK, LEFT, RIGHT}) {
            blunt(p, t, f, 0.7, -7.8, -0.2, 1.05, 0, -0.5, -0.3, -0.5, -0.3, -0.5, -0.3, -0.5, -0.3);
            for (int i = 0; i < 5; i++) { // the flick: out, and a step up
                double u = -0.9 + i * 1.96, w = 1.9;
                p.strands(p.on(f, u, -1.6 + (i % 2) * 0.2, w, 1.5, 0.2, 1.9), t, -3, 1, i * 2 + f);
                p.strands(p.on(f, u + 0.2, -2.5 + (i % 2) * 0.2, w - 0.4, 1.7, 1.5, 2.9), t, -3.2, 0.4, i * 2 + f + 1);
                p.strands(p.on(f, u + 0.5, -3.3 + (i % 2) * 0.2, w - 1, 1.3, 2.3, 3.1), t, -4, 0, i + f);
            }
        }
        for (int s = 0; s < 2; s++) blunt(p, t, FRONT, 0.7, -8, s == 0 ? 7.1 : -0.3, 1.2, 0, -1.2);
        p.top(t, 0.6, row(0.6, 0.9, 1.3, 1.1, 0.6), row(0.9, 1.2, 2.2, 1.9, 1.1), row(1, 1.3, 2.6, 2.3, 1.3), row(1, 1.3, 2.6, 2.3, 1.3), row(0.9, 1.2, 2.2, 1.9, 1.1), row(0.6, 0.9, 1.3, 1.1, 0.6));
        int band = 0xB8894A;
        p.box(Limb.HEAD, -3.4, -9.75, -2.2, 6.8, 1, 1.1).cloth(band, 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -5 : 3.3, -9.3, -2.2, 1.7, 1, 1.1).cloth(band, 0);
            p.box(Limb.HEAD, s < 0 ? -5.15 : 4.65, -8.6, -2.2, 0.5, 4.2, 1.1).cloth(band, 0);
        }
    }

    /** Close behind and at one side, slanting down in steps to a long point at the other. */
    private static void slanted(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 9, 12, 3);
        blunt(p, t, BACK, 0.5, -7.5, 0, 1, 0, -2.5, -2.5, -2.3, -2.1, -1.9, -1.7, -1.5, -1.2);
        blunt(p, t, BACK, 1, -8, -0.3, 1.45, 0, -4, -3.8, -3.6, -3.3, -3, -2.6);
        blunt(p, t, RIGHT, 0.6, -7.8, 0, 1, 0, -1, -0.6, -0.1, 0.3, 0.8, 1.3, 1.9, 2.6);
        blunt(p, t, RIGHT, 1.1, -8, -0.3, 1.5, 0, -2.5, -1.9, -1.3, -0.6, 0.3, 1.2);
        blunt(p, t, LEFT, 0.6, -7.8, 0, 1, 0, -2, -3, -4.6, -4.6, -4.4, -3, -2.6, -2.5);
        blunt(p, t, LEFT, 1, -8, -0.2, 1.4, 0, -4, -5, -5.5, -5.2, -4.6, -4.2);
        blunt(p, t, FRONT, 0.8, -8, -0.9, 1, 0.1, 3.4, 2.6);
        p.comb(t, FRONT, 0.6, -8, 1, 1, -1, 0, 0, -1.5, -3, -4, -4.5, -5.5, -6);
        p.comb(t, FRONT, 1.2, -8.4, -1, 1.5, -1, 1, 0, 0.5, -3.5, -5, -6, -6.5);
        blunt(p, t, FRONT, 0.7, -8, 7.3, 1, 0, -3);
        p.top(t, 0.7, row(0.6, 0.8, 0.8, 0.5), row(1.5, 1.6, 1.4, 1), row(2, 2.2, 1.9, 1.1), row(1.9, 2.1, 1.9, 1.1), row(1.2, 1.6, 1.7, 1), row(0.35, 0.5, 1, 0.8), row(0.7, 0.8, 0.8, 0.5));
    }

    /** Cropped close round the ears and neck, feathered forward, the fringe swept across. */
    private static void pixie(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 3);
        bare(p);
        p.comb(t, BACK, 0.35, -5, 0.5, 1, 0, 0, 0, -1.5, -1, -0.5, -0.5, -1, -1, -1.5);
        p.comb(t, BACK, 0.7, -7, 0, 1.33, 0, 2, 0, -3.5, -3, -2.5, -3, -3.5, -3.5);
        p.comb(t, BACK, 1.3, -8, 0, 2, 0, 3, 0, -5, -4.5, -5, -5);
        pair(p, t, 0.5, -7.5, 0, 1, -1, 0, 0, -1.5, -3, -4, -4.5, -4, -3, -2.5, -2);
        pair(p, t, 1, -8, -0.3, 1.5, -1, 2, 0, -4, -4.5, -5.5, -5, -4.5, -4.5);
        p.comb(t, FRONT, 0.6, -8, 0, 1, 1, 0, 0, -6.5, -6, -5.5, -5, -5, -4.5, -4, -2.5);
        p.comb(t, FRONT, 1.2, -8.5, 0.5, 1.5, 1, 2, 0, -7, -6.5, -6, -5.5, -4.5);
        p.top(t, 0.5, row(0.5, 0.7, 0.8, 0.6), row(0.9, 1.3, 1.3, 1), row(1.4, 1.8, 1.9, 1.1), row(1.9, 2.2, 1.9, 1.1), row(1.7, 1.8, 1.4, 0.9), row(0.8, 0.9, 0.8, 0.5));
        spikes(p, t, new double[] {1, -9.6, -1, 2, 2.4, 30, 50}, new double[] {-0.4, -9.4, 2, 1.8, 2, -40, 20}, new double[] {2.2, -9.2, 1.4, 1.8, 2.2, -12, 58});
    }

    /** A parting, a round bun high on each side, short soft ends about the face and neck. */
    private static void spaceBuns(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 9, 14, 4);
        bare(p);
        parted(p, t, 1.4);
        slick(p, t, 0.5, -1);
        for (int s = -1; s <= 1; s += 2) {
            tie(p, s * 4, -9.1, 0.6, 2.8, 0.9, 2.8, 0xD9B8C0);
            bun(p, t, s * 4.5, -11.2, 0.6, 2.3);
            spikes(p, t, new double[] {s * 5.8, -12.4, 0.6, 1, 1.8, 10, s * 50}, new double[] {s * 4.2, -13, 1.6, 1, 1.6, -40, s * -12});
        }
        p.comb(t, FRONT, 0.7, -8, -0.6, 1, 0, 0, 0.1, 0.5, -2.5);
        p.comb(t, FRONT, 0.7, -8, 6.6, 1, 0, 0, 0.1, -2.5, 0.5);
        p.comb(t, FRONT, 0.6, -8, 1.4, 1, -1, 0, 0, -4.5, -5.5, -6.3);
        p.comb(t, FRONT, 0.6, -8, 3.7, 1, 1, 0, 0, -6.3, -5.5, -4.5);
        p.comb(t, BACK, 0.45, -2, 1, 1, 0, 2, 0.1, 1, 99, 0.5, 99, 99, 1);
    }

    /** Swept across from a side parting into one thick plait over the shoulder. */
    private static void sideBraid(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 15, 2);
        blunt(p, t, BACK, 0.6, -7.8, -0.3, 1.08, 0, 0.6, 0.4, 0.1, -0.2, -0.5, -0.8, -1.1, -1.5);
        for (int i = 0; i < 5; i++) for (int j = 0; j < 4; j++) // swept round behind, stepping down towards the plait
            p.strands(p.on(BACK, 6.3 - j * 2.3, -7.2 + i * 1.3 + (j - 3) * 0.5 + 0.6, 2.4, 1.3, 0.4, 1.1 + (i + j) % 2 * 0.25), t, -7.6, 0, i * 2 + j);
        pair(p, t, 0.6, -8, 0, 1, 1, 0, 0, -2, -3, -3.5, -3, -2, -1.5, -1, -1);
        pair(p, t, 1.1, -8, -0.3, 1.5, 1, 1, 0, -4, -4.5, -4, -3.5, -3, -3);
        p.strands(p.box(Limb.HEAD, 3.6, -3, -1.5, 2.3, 2.6, 4), t, -4, 0, 3);
        p.strands(p.box(Limb.HEAD, 3.8, -1.9, -4, 2.2, 2.2, 3), t, -4, 1, 5);
        int since = p.boxes.size();
        plait(p, t, 0.3, 4.6, -0.6, -4.5, 3.9, 8.2, -4.7, 7, 2.8);
        tie(p, 3.9, 8.9, -4.6, 1.6, 0.9, 1.6, 0xC4A468);
        double[][] ends = {{3.2, 1.6}, {3.9, 2.3}, {4.1, 1.2}};
        for (int i = 0; i < 3; i++) p.strands(p.box(Limb.HEAD, ends[i][0], 9.2, -5.2 + i % 2 * 0.5, 0.8, ends[i][1], 1), t, 7, 12, i);
        for (Box b : p.boxes.subList(since, p.boxes.size())) b.hang(0); // (it lies on the shoulder)
        p.comb(t, FRONT, 0.6, -8, 2.5, 1, 1, 0, 0, -6.5, -5.5, -5, -4, -3, -1.5);
        p.comb(t, FRONT, 1.1, -8.4, 2.5, 1.5, 1, 2, 0, -6.5, -5.5, -5, -3.5);
        p.comb(t, FRONT, 0.7, -8, -0.6, 1, -1, 0, 0.1, 0.5, -4, -6);
        p.top(t, 0.6, row(0.6, 0.8, 0.9, 0.6), row(1, 1.3, 1.3, 1), row(0.4, 0.6, 1.5, 1.1), row(1.8, 2, 1.8, 1.2), row(1.6, 1.9, 1.7, 1.1), row(0.8, 1, 1, 0.6));
    }

    /** A thick plait laid round the head like a crown, wisps at the temples and nape. */
    private static void crownBraid(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 2);
        bare(p);
        slick(p, t, 0.2, -0.9);
        p.top(t, 0.1, row(0.5, 0.7, 0.7, 0.5), row(0.7, 1, 1, 0.7), row(0.4, 0.5, 1, 0.8), row(0.7, 1, 1, 0.7), row(0.5, 0.7, 0.7, 0.5));
        for (int side = 0; side < 4; side++) for (int i = 0; i < 6; i++) { // leaves of it, in and out by turns
            double u = -4.9 + i * 1.64, o = 4.3, x = side == 0 ? u : side == 1 ? o : side == 2 ? -u - 1.64 : -o, z = side == 0 ? -o : side == 1 ? u : side == 2 ? o : -u - 1.64, y = -9.1 + (z + 4) * 0.16;
            boolean along = side % 2 == 0;
            for (int k = 0; k < 2; k++) {
                Box b = along ? p.box(Limb.HEAD, x, y - 0.1 + k * 1.05, z - 0.95, 1.75, 1.25, 1.9) : p.box(Limb.HEAD, x - 0.95, y - 0.1 + k * 1.05, z, 1.9, 1.25, 1.75);
                p.strands(b, t, y - 0.9 + k, y + 2.4 + k, i * 2 + k + side);
                float r = k == 0 ? 20 : -20;
                b.about(b.x + b.w / 2, b.y + 0.6f, b.z + b.d / 2).turn(along ? 0 : side == 1 ? r : -r, 0, along ? side == 0 ? r : -r : 0);
            }
        }
        p.comb(t, FRONT, 0.5, -6.8, -0.5, 1, -1, 0, 0.1, 0.5);
        p.comb(t, FRONT, 0.5, -6.8, 7.5, 1, 1, 0, 0.1, 0);
        p.comb(t, FRONT, 0.4, -7, 1, 1, -1, 0, 0, -4.5);
        p.comb(t, FRONT, 0.4, -7, 6, 1, 1, 0, 0, -5);
        p.comb(t, BACK, 0.45, -2, 1.5, 1, 0, 2, 0.1, 1.2, 99, 99, 0.6, 1.4);
    }

    /** Long and loose, the top half drawn back and tied with a broad ribbon. */
    private static void halfUp(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 4);
        p.comb(t, BACK, 0.4, -5, -0.5, 1, 0, 0, 0.25, 7, 8, 7.5, 8.5, 8, 8.5, 7.5, 8, 7);
        p.comb(t, BACK, 0.9, -6, 0, 1.33, 0, 1, 0.2, 4.5, 6, 5, 6, 5.5, 4.5);
        pair(p, t, 0.6, -7.5, 0, 1, 1, 0, 0, 0, -0.5, -1, -0.5, -1, -0.5, 0, 0);
        for (int s = 0; s < 2; s++) for (int i = 0; i < 2; i++) for (int j = 0; j < 3; j++) { // drawn back over the ears
            double u = -0.5 + j * 3;
            p.strands(p.on(s == 0 ? LEFT : RIGHT, s == 0 ? u : 8 - u - 3.1, -8 + i * 1.5 + j * 0.25, 3.1, 1.7, 0.2, 1.1 + (i + j) % 2 * 0.2), t, -7.8, -3, i + j * 2);
        }
        for (int s = 0; s < 2; s++) p.strands(p.on(BACK, s == 0 ? -0.8 : 5, -7.6, 3.8, 1.9, 0.4, 1.6), t, -8, -3, s * 3);
        p.strands(p.on(BACK, 2.4, -7.8, 3.2, 2.6, 0.4, 1.9), t, -8.4, -3, 2);
        tail(p, t, 0.25, new double[] {0, 6.1, -5.4, -3, 2.4}, new double[] {0, 6, -3, 0, 2.2}, new double[] {0, 5.7, 0, 3, 1.8});
        bow(p, 0, -6.2, 6, 0x9C3F4B);
        p.comb(t, FRONT, 0.8, -8, -0.7, 1, 0, 0, 0.15, 3.5, -0.5);
        p.comb(t, FRONT, 0.8, -8, 6.7, 1, 0, 0, 0.15, -0.5, 3.5);
        p.comb(t, FRONT, 0.6, -8, 1.2, 1, 0, 0, 0, -4.5, -5, -4, -5, -4.5, -5);
        p.comb(t, FRONT, 1, -8.3, 0.5, 1.4, 0, 1, 0, -6, -5.6, -6.2, -5.6, -6);
        p.top(t, 0.6, row(0.6, 0.8, 0.9, 0.6), row(1, 1.4, 1.5, 1.1), row(1.1, 1.7, 1.8, 1.4), row(1.1, 1.7, 1.8, 1.4), row(1, 1.4, 1.5, 1.1), row(0.6, 0.8, 0.9, 0.6));
    }

    /** Choppy steps to the shoulder, each kicked out, a long parted fringe. */
    private static void shaggy(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 3);
        p.comb(t, BACK, 0.5, -5, -0.5, 1.5, 0, 6, 0.1, 1, 2.5, 1.5, 2.5, 2, 1);
        p.comb(t, BACK, 1, -7, 0, 1.33, 0, 9, 0, -1, 0, -1.5, 0, -0.5, -1.5);
        p.comb(t, BACK, 1.5, -8, 0, 2, 0, 10, 0, -4, -3, -4, -3.5);
        pair(p, t, 0.7, -6, -0.5, 1.5, 1, 7, 0, 0, -0.8, -0.3, -1, 0, 0);
        pair(p, t, 1.1, -7.5, 0, 1.33, 1, 10, 0, -2.5, -1.8, -3, -2, -2.5, -1.8);
        pair(p, t, 1.6, -8, 0, 2, 1, 12, 0, -5, -4, -5, -4);
        for (int s = -1; s <= 1; s += 2) {
            spikes(p, t, new double[] {s * 5.2, -2, -3, 1.8, 2.8, 12, s * 124, 0, -26 * s}, new double[] {s * 5.2, -2.4, 0.4, 2, 2.8, 0, s * 122, 0, -26 * s}, new double[] {s * 4.6, -1.6, 3.6, 1.8, 2.8, -30, s * 124, 0, -26 * s});
            p.comb(t, FRONT, 0.8, -8, s < 0 ? -1 : 7, 1, s, 1, 0.1, s < 0 ? new double[] {2.5, 0} : new double[] {0, 2.5});
        }
        p.comb(t, FRONT, 0.6, -8, 1, 1, -1, 0, 0, -3, -4.5, -6);
        p.comb(t, FRONT, 0.6, -8, 4, 1, 1, 0, 0, -6, -5, -4, -3);
        p.comb(t, FRONT, 1.2, -8.4, -0.5, 1.5, -1, 3, 0, -3.5, -5, -6.5);
        p.comb(t, FRONT, 1.2, -8.4, 4.2, 1.5, 1, 3, 0, -6.5, -5, -3.5);
        p.top(t, 0.7, row(0.6, 1, 1, 0.6), row(1.3, 1.8, 1.6, 1), row(1.7, 2.1, 1.9, 1.3), row(0.5, 0.9, 2, 1.3), row(1.7, 2.1, 1.9, 1.2), row(1.3, 1.7, 1.6, 1), row(0.6, 1, 1, 0.6));
    }

    // ---- spikes ----

    /** Short hair for spikes to stand out of: two close layers round the sides and behind. low: how far down it comes. */
    private static void shortBack(Paint p, Tone t, double low) {
        cap(p, t, 7, 12, 4);
        p.comb(t, BACK, 0.5, -7, 0, 1, 0, 1, 0, low, low + 0.5, low + 1, low + 0.5, low + 1, low + 0.5, low + 1, low);
        p.comb(t, BACK, 1, -8, -0.3, 1.5, 0, 3, 0, low - 2, low - 1.5, low - 2.5, low - 1.5, low - 2, low - 2);
        pair(p, t, 0.6, -8, 0, 1, 1, 1, 0, -3, -4, -5, -4.5, -5, -3, -2, low - 0.5);
        pair(p, t, 1, -8, -0.3, 1.5, 1, 3, 0, -5, -6, -5.5, -6, -4.5, -4);
    }

    /** A low mound of blocks over the crown; k: how high. */
    private static void mound(Paint p, Tone t, double k) {
        p.top(t, 0.5, row(0.6 * k, 0.9 * k, k, 0.6 * k), row(k, 1.4 * k, 1.3 * k, k), row(1.2 * k, 1.7 * k, 1.6 * k, 1.1 * k), row(k, 1.4 * k, 1.3 * k, k), row(0.6 * k, 0.9 * k, k, 0.6 * k));
    }

    /** Great spikes up off the brow and over to one side, tallest in front. */
    private static void tallSpikes(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        shortBack(p, t, -2.5);
        mound(p, t, 1);
        spikes(p, t, new double[] {-3, -8.5, -3, 2.5, 3.6, 18, -24, 0, 30}, new double[] {-0.8, -8.6, -3.2, 3, 5.4, 20, -4, -10, 36}, new double[] {1.8, -8.6, -3, 3, 6, 14, 12, -14, 38}, new double[] {3.6, -8, -1.6, 2.5, 4.6, 6, 38, 0, 34},
            new double[] {-2.2, -8.8, 0, 3, 4.4, -6, -14, 0, 30}, new double[] {1, -9, -0.2, 3, 5, -6, 10, -8, 34}, new double[] {3.6, -8.2, 1.6, 2.5, 4, -16, 44, 0, 30},
            new double[] {-3, -8.4, 2.8, 2.5, 3.2, -34, -20, -20, 20}, new double[] {0.2, -8.7, 2.8, 3, 4, -40, 6, -24, 20});
        p.comb(t, FRONT, 0.6, -8, 0, 1, -1, 0, 0, -4, -5, -6, -6.5);
        p.comb(t, FRONT, 0.6, -8, 4, 1, 1, 0, 0, -6.5, -6, -5, -4);
    }

    /** Short all over and standing up softly in small steps, some of it over the brow. */
    private static void softSpikes(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        shortBack(p, t, -2);
        mound(p, t, 1.1);
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
            double x = -3.4 + i * 2.27, z = -3.4 + j * 2.27, edge = Math.max(Math.abs(x), Math.abs(z));
            spikes(p, t, new double[] {x + (j % 2) * 0.5 - 0.25, edge > 3 ? -8.5 : -9.2, z, 2, 2 + (i * 3 + j) % 3 * 0.35, -z * 9, x * 10 + 6});
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) spikes(p, t, new double[] {s * 4.4, -6.6 + (i % 2) * 0.8, -2.4 + i * 2.5, 1.8, 1.9, -i * 10, s * 78});
        for (int i = 0; i < 3; i++) spikes(p, t, new double[] {-2.6 + i * 2.6, -6.2 - (i % 2), 4.5, 1.8, 1.9, -84, (i - 1) * 16});
        p.comb(t, FRONT, 0.6, -8, 0, 1, 0, 0, 0, -4.5, -5.5, -4.5, -5.5, -5, -5.5, -4.5, -5);
        p.comb(t, FRONT, 1.1, -8.2, 0.3, 1.5, 0, 4, 0, -6, -6.5, -6, -6.5, -6);
    }

    /** All of it standing straight up, off a bare brow. */
    private static void straightUp(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        shortBack(p, t, -3);
        scalpTop(p, t);
        blunt(p, t, FRONT, 0.4, -8.2, 0, 1, 0, -7, -6.8, -7, -7.2, -7.2, -7, -6.8, -7);
        mound(p, t, 1);
        double[][] tall = {{3.4, 4.4, 3.8}, {4.6, 5.6, 4.6}, {4.3, 5.2, 4.4}, {3.2, 4, 3.4}};
        for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) {
            double x = -3.3 + i * 2.2;
            spikes(p, t, new double[] {x, -8.3, -3 + j * 2.9 + (i % 2) * 0.4, 2.5, tall[i][j], 4 - j * 5, x * 3.2});
        }
    }

    /** Swept straight back off the brow, spikes behind the crown like the wind's in them. */
    private static void sweptBack(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 7, 12, 2);
        slick(p, t, 0.3, -2);
        p.top(t, 0.5, row(0.7, 1.2, 1.4, 1.2), row(1.3, 2, 2.2, 1.7), row(1.6, 2.4, 2.5, 2), row(1.3, 2, 2.2, 1.7), row(0.7, 1.2, 1.4, 1.2));
        for (int i = 0; i < 3; i++) {
            double x = -2.8 + i * 2.8;
            spikes(p, t, new double[] {x, -9, 2.6, 3, 5.2 - Math.abs(i - 1) * 0.6, -62, (i - 1) * 16, -14, 0}, new double[] {x * 0.9, -9.3, -0.8, 2.5, 4.4, -52, (i - 1) * 14, -18, 0}, new double[] {x, -7, 4, 2.5, 3.8, -96, (i - 1) * 14, -10, 0}, new double[] {x * 0.9, -4.8, 4.2, 2, 2.8, -106, (i - 1) * 16, -10, 0});
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 2; i++) spikes(p, t, new double[] {s * 4.4, -7.4 + i * 2.2, 1.6 + i, 2, 3.2, -74, s * 52, -12, 0});
        for (int i = 0; i < 4; i++) spikes(p, t, new double[] {-3 + i * 2, -8.2, -3.6, 2, 2.8, -28, (i - 1.5) * 8, -40, 0});
    }

    /** Everything blown to one side: low spikes one above another past the ear, the other side close. */
    private static void sideSwept(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        shortBack(p, t, -2);
        p.top(t, 0.5, row(0.6, 0.8, 0.8, 0.6), row(1.1, 1.3, 1.2, 0.9), row(1.5, 1.8, 1.6, 1.1), row(1.9, 2.2, 2, 1.3), row(1.9, 2.1, 1.9, 1.2));
        for (int j = 0; j < 3; j++) {
            double z = -3 + j * 2.9;
            spikes(p, t, new double[] {3.4, -9, z, 2.5, 4.6 - j * 0.5, 8 - j * 12, 62, 0, 26}, new double[] {4.2, -7, z + 0.5, 2.5, 4 - j * 0.3, 4 - j * 12, 88, 0, 20}, new double[] {0.6, -9.4, z + 0.3, 2.5, 4.2, 4 - j * 12, 48, 0, 30}, new double[] {-2.2, -8.8, z, 2.5, 3.8, 4 - j * 10, 30, 0, 36});
        }
        spikes(p, t, new double[] {4.3, -4.8, 1.6, 2, 3, -20, 104, 0, 10}, new double[] {4.3, -4.8, 3.6, 2, 2.8, -50, 100, 0, 10});
        p.comb(t, FRONT, 0.6, -8, 0, 1, 1, 0, 0, -6, -5.5, -6, -5, -4.5, -5, -3.5, -2.5);
        p.comb(t, FRONT, 1.1, -8.3, 0.5, 1.5, 1, 3, 0, -6.8, -6.2, -5.8, -5.5, -4);
        spikes(p, t, new double[] {3.6, -7, -4.4, 2, 3.4, 26, 112, 0, 10});
    }

    /** Big spikes out in every direction, a great star round the head. */
    private static void wild(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        shortBack(p, t, -1);
        mound(p, t, 1.2);
        for (int s = -1; s <= 1; s += 2) spikes(p, t, new double[] {s * 3.4, -8.6, -2, 3, 5, 10, s * 44, 0, 8 * s}, new double[] {s * 4.2, -6.8, 0, 3, 5, -6, s * 82, 0, 10 * s}, new double[] {s * 3.4, -8.6, 2.4, 3, 4.8, -26, s * 46, -6, 6 * s},
            new double[] {s * 4, -4, 2, 2.5, 4.2, -26, s * 108}, new double[] {s * 4.4, -4.6, -2.8, 2, 2.8, 16, s * 116}, new double[] {s * 2, -6.4, 4, 3, 4.6, -84, s * 22}, new double[] {s * 2.2, -3.2, 4, 2.5, 3.6, -112, s * 20});
        spikes(p, t, new double[] {0.4, -9, -2.4, 3, 5.2, 22, 8}, new double[] {-1, -9.2, 0.6, 3, 5.4, -8, -12}, new double[] {1, -9, 3, 3, 5, -42, 6});
        p.comb(t, FRONT, 0.6, -8, 0, 1, 0, 0, 0, -3, -4.5, -5.5, -4, -5.5, -4.5, -5, -3.5);
        p.comb(t, FRONT, 1.2, -8.2, 0, 1.6, 0, 5, 0, -5, -6, -5, -6, -5);
    }

    /** Clipped sides, short sharp spikes on top in rows. */
    private static void fadedSpikes(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        clipped(p, -7.6);
        scalpTop(p, t);
        blunt(p, t, FRONT, 0.35, -8.3, 0.3, 1.06, 0, -7.2, -7, -7.2, -7, -7.2, -7, -7.2);
        p.top(t, 0, row(0.6, 0.7, 0.7, 0.5), row(0.8, 0.9, 0.9, 0.7), row(0.8, 0.9, 0.9, 0.7), row(0.6, 0.7, 0.7, 0.5));
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
            double x = -3 + i * 2, side = i == 0 || i == 3 ? 0.7 : 0;
            spikes(p, t, new double[] {x, -8.5, -3.1 + j * 2.05, 2, 2.9 - side - j * 0.25 + (i + j) % 2 * 0.3, 16 - j * 11, x * 5});
        }
    }

    /** A row of spikes up off the brow, and behind them hair that lies flat. */
    private static void frontSpikes(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 13, 2);
        bare(p);
        scalpTop(p, t);
        blunt(p, t, BACK, 0.5, -8, 0, 1, 0, -2, -1.6, -1.4, -1.4, -1.4, -1.4, -1.6, -2);
        blunt(p, t, LEFT, 0.5, -8, 0, 1, 0, -3, -4.5, -5, -5, -4.5, -3, -2.5, -2.2);
        blunt(p, t, RIGHT, 0.5, -8, 0, 1, 0, -2.2, -2.5, -3, -4.5, -5, -5, -4.5, -3);
        p.top(t, 0.35, row(0.6, 0.5, 0.5, 0.4, 0.4), row(1, 0.8, 0.7, 0.6, 0.5), row(1.1, 0.9, 0.7, 0.6, 0.5), row(1.1, 0.9, 0.7, 0.6, 0.5), row(1, 0.8, 0.7, 0.6, 0.5), row(0.6, 0.5, 0.5, 0.4, 0.4));
        double[] tall = {3.2, 4.2, 4.6, 4.2, 3.2};
        for (int i = 0; i < 5; i++) spikes(p, t, new double[] {-3.6 + i * 1.8, -8, -3.6, 2, tall[i], 26 + (i % 2) * 8, (i - 2) * 9, -26, 0});
        for (int i = 0; i < 4; i++) spikes(p, t, new double[] {-2.7 + i * 1.8, -8.3, -2, 2, 2.9, 10, (i - 1.5) * 9, -20, 0});
    }

    /** Spikes that lie back and fall, one over another, down past the neck. */
    private static void longSpikes(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 16, 4);
        p.comb(t, BACK, 0.5, -6, 0, 1, 0, 0, 0, 0, 0.5, 0, 0.5, 0, 0.5, 0, 0);
        mound(p, t, 1.3);
        int since = p.boxes.size();
        for (int i = 0; i < 4; i++) spikes(p, t, new double[] {-3.3 + i * 2.2, -1.4, 4, 2.5, 7.6 - Math.abs(i - 1.5) * 0.9 + (i % 2), -160, (i - 1.5) * -5, -16, 0});
        for (int i = 0; i < 3; i++) spikes(p, t, new double[] {-2.8 + i * 2.8, -4.2, 4.6, 3, 6, -148, (i - 1) * -9, -24, 0});
        for (Box b : p.boxes.subList(since, p.boxes.size())) b.hang(0);
        for (int i = 0; i < 3; i++) spikes(p, t, new double[] {-3 + i * 3, -7.4, 4, 3, 5, -128, (i - 1) * -14, -14, 0});
        pair(p, t, 0.6, -8, 0, 1, 1, 0, 0, -2, -3, -4, -3.5, -2.5, -1.5, -1, 0);
        for (int s = -1; s <= 1; s += 2) spikes(p, t, new double[] {s * 4.3, -7.4, -2, 2.5, 4.6, -24, s * 142, 0, 14 * s}, new double[] {s * 4.4, -7, 0.8, 3, 5.4, -36, s * 140, 0, 14 * s}, new double[] {s * 4, -6, 3.2, 3, 6, -44, s * 146, 0, 14 * s},
            new double[] {s * 4.3, -5, -3.4, 2, 5, 6, s * 168, 0, 0}, new double[] {s * 3, -8.8, 1, 2.5, 3.6, -44, s * 62, 0, 16 * s});
        spikes(p, t, new double[] {0, -9.2, 1.6, 3, 4, -62, 0, -20, 0}, new double[] {0.8, -9.3, -1, 2.5, 2.8, -28, 24, -20, 0}, new double[] {-1.4, -9.2, -0.6, 2.5, 2.8, -28, -24, -20, 0});
        p.comb(t, FRONT, 0.6, -8, 0, 1, -1, 0, 0, -2, -3.5, -4.5, -5.5);
        p.comb(t, FRONT, 0.6, -8, 4, 1, 1, 0, 0, -6, -4.5, -3.5, -2);
        p.comb(t, FRONT, 1.1, -8.3, 0.5, 1.5, 0, 3, 0, -5, -6, -6.5, -6, -5);
    }

    /** One tall row of spikes from the brow to the nape, the sides clipped to nothing much. */
    private static void mohawk(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        clipped(p, -8.2);
        scalpTop(p, t);
        double[][] ridge = {{-4.8, -8.8, 1.9}, {-3, -9.2, 2.1}, {-1, -9.3, 2.1}, {1, -9.2, 2.1}, {3, -8.8, 1.9}};
        for (double[] q : ridge) p.strands(p.box(Limb.HEAD, -1.6, q[1], q[0], 3.2, -7.8 - q[1], q[2]), t, -9.6, -7, (int) q[0] + 6);
        for (int i = 0; i < 3; i++) p.strands(p.box(Limb.HEAD, -1.5, -8 + i * 2, 4, 3, 2.1, 1.1 - i * 0.2), t, -8, 0, i * 2);
        for (int s = -1; s <= 1; s += 2) for (int j = 0; j < 4; j++) { // the steps from it down to the clipped sides
            clip(p, p.box(Limb.HEAD, s < 0 ? -4 : 1.5, -8.45, -4 + j * 2, 2.5, 0.6, 2));
            p.strands(p.box(Limb.HEAD, s < 0 ? -2.3 : 1.4, -8.8, -3.8 + j * 2, 0.9, 0.9, 1.9), t, -9.4, -7, j);
        }
        double[][] q = {{-4.2, -8.2, 42, 4.2}, {-2.6, -8.8, 20, 5.2}, {-0.6, -9, 2, 5.8}, {1.6, -8.8, -18, 5.6}, {3.6, -8, -42, 5}, {4.4, -6, -70, 4.2}, {4.5, -3.8, -92, 3.2}, {4.4, -1.8, -106, 2.2}};
        for (double[] k : q) spikes(p, t, new double[] {0, k[1], k[0], k[3] > 4 ? 3 : 2.5, k[3], k[2], 0, -10, 0});
    }

    /** To the jaw, every end a spike kicked out, short ones standing at the crown. */
    private static void spikyBob(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 15, 4);
        p.comb(t, BACK, 0.6, -7, 0, 1, 0, 0, 0, -0.5, 0, -0.5, 0, -0.5, 0, -0.5, 0);
        p.comb(t, BACK, 1.2, -8, -0.5, 1.5, 0, 3, 0, -3, -2.5, -3, -2.5, -3, -2.5);
        pair(p, t, 0.7, -8, 0, 1, 1, 0, 0, -1, -1.5, -1, -2, -1.5, -1, -0.5, -0.5);
        pair(p, t, 1.3, -8, -0.4, 1.5, 1, 3, 0, -3.5, -3, -3.5, -3, -3.5, -3);
        for (int i = 0; i < 3; i++) {
            double z = -3 + i * 3;
            for (int s = -1; s <= 1; s += 2) spikes(p, t, new double[] {s * 4.6, -3.6, z, 2.5, 4, -z * 5, s * 128, 0, -34 * s});
            spikes(p, t, new double[] {-3 + i * 3, -3.4, 4.6, 2.5, 4, -132, (i - 1) * 12, 36, 0});
        }
        mound(p, t, 1.4);
        spikes(p, t, new double[] {-2.6, -9.2, 1, 2.5, 3, -18, -44}, new double[] {2.6, -9.2, 1, 2.5, 3, -18, 44}, new double[] {0, -9.6, 2.6, 2.5, 3, -48, 0}, new double[] {0.6, -9.8, -0.6, 2, 2.4, 0, 16});
        p.comb(t, FRONT, 0.9, -8, -1, 1.2, -1, 1, 0, 0);
        p.comb(t, FRONT, 0.9, -8, 7.8, 1.2, 1, 1, 0, 0);
        p.comb(t, FRONT, 0.6, -8, 0.5, 1, 0, 0, 0, -4, -5.5, -4.5, -6, -4.5, -5.5, -4);
        p.comb(t, FRONT, 1.2, -8.3, 0.3, 1.5, 0, 4, 0, -5.5, -6.5, -5.5, -6.5, -5.5);
    }

    /** Tied high each side, and every tail a burst of spikes. */
    private static void spikyTails(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 9, 14, 4);
        bare(p);
        parted(p, t, 1.5);
        slick(p, t, 0.4, -1);
        for (int s = -1; s <= 1; s += 2) {
            p.strands(p.box(Limb.HEAD, s < 0 ? -5.4 : 3.4, -8.8, 0.2, 2, 2.8, 2.8), t, -9.4, -5, 2);
            tie(p, s * 5.7, -7.4, 1.6, 1, 2.6, 2.6, 0x2F7377);
            spikes(p, t, new double[] {s * 6, -7.9, 1.6, 2.5, 4.4, -4, s * 42, 0, 20 * s}, new double[] {s * 6, -7.4, 1.6, 2.5, 5, 0, s * 82, 0, 16 * s}, new double[] {s * 6, -6.8, 1.6, 2.5, 4.8, 0, s * 122, 0, 20 * s},
                new double[] {s * 6, -7.2, 0.9, 2, 3.8, 42, s * 84, 0, 20 * s}, new double[] {s * 6, -7.2, 2.3, 2, 3.8, -46, s * 84, 0, 20 * s}, new double[] {s * 6, -6.4, 1.6, 2, 4.2, -14, s * 156, 0, 10 * s});
        }
        p.comb(t, FRONT, 0.7, -8, -0.6, 1, -1, 0, 0.1, 0);
        p.comb(t, FRONT, 0.7, -8, 7.6, 1, 1, 0, 0.1, 0);
        p.comb(t, FRONT, 0.6, -8, 0.5, 1, 0, 0, 0, -3.5, -5, -4.5, -6, -4.5, -5, -3.5);
        p.comb(t, FRONT, 1.1, -8.3, 0.3, 1.5, 0, 4, 0, -5.5, -6.5, -5.5, -6.5, -5.5);
    }

    /** Swept up from the sides and behind to one leaning peak, like a flame. */
    private static void flame(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 7, 12, 2);
        slick(p, t, 0.6, -2);
        mound(p, t, 1.8);
        spikes(p, t, new double[] {0, -9, 0, 4.5, 7.6, -4, -6, -16, 34}, new double[] {-1.8, -9, -1.6, 3.5, 5.6, 6, -12, -10, 34}, new double[] {1.9, -9, -1.4, 3.5, 5.8, 6, 12, -10, -18}, new double[] {0.2, -9, 2.4, 3.5, 5.8, -22, 2, 14, 24});
        for (int s = -1; s <= 1; s += 2) spikes(p, t, new double[] {s * 4, -6.6, -2.4, 2.5, 4.6, 4, s * 40, 0, -36 * s}, new double[] {s * 4.2, -5.4, 0.4, 2.5, 5, -4, s * 42, 0, -38 * s}, new double[] {s * 3.8, -6, 3.2, 2.5, 5, -24, s * 32, 20, -30 * s});
        for (int i = 0; i < 3; i++) spikes(p, t, new double[] {-2.4 + i * 2.4, -5.6 - (i % 2), 4.2, 2.5, 4.8, -40, (i - 1) * 8, 36, 0});
        for (int i = 0; i < 4; i++) spikes(p, t, new double[] {-2.9 + i * 1.95, -7.8, -4, 2, 3.4 + (i % 2) * 0.9, 22, (i - 1.5) * 8, -30, 10});
        p.comb(t, FRONT, 0.8, -8, 1.5, 1, -1, 1, 0, -5);
        p.comb(t, FRONT, 0.6, -7.6, -0.5, 1, 0, 0, 0, -3.5);
        p.comb(t, FRONT, 0.6, -7.6, 7.5, 1, 0, 0, 0, -3.5);
    }
}
