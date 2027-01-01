package net.pglol.katamod.wear;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;

final class Hairs {
    private Hairs() {}

    static void hang() {
        cut("windswept", "Windswept", "japanese boys straight short", Hairs::windswept);
        cut("wolf_cut", "Wolf cut", "japanese wavy long", Hairs::wolf);
        cut("two_block", "Two-block curtain", "japanese boys straight short", Hairs::twoBlock);
        cut("over_one_eye", "Over one eye", "japanese straight short", Hairs::overOneEye);
        cut("curly_mop", "Curly mop", "american curly short", Hairs::curlyMop);
        cut("undercut", "Undercut", "american boys straight short", Hairs::undercut);
        cut("pompadour", "Pompadour", "american japanese boys straight short", Hairs::pompadour);
        cut("buzz_cut", "Buzz cut", "american boys straight short", Hairs::buzz);
        cut("middle_part", "Middle part", "japanese american boys straight short", Hairs::middlePart);
        cut("textured_crop", "Textured crop", "american boys straight short", Hairs::crop);
        cut("side_part", "Side part", "american boys straight short", Hairs::sidePart);
        cut("mullet", "Mullet", "american japanese boys wavy long", Hairs::mullet);
        cut("wolf_tail", "Wolf tail", "japanese straight long", Hairs::wolfTail);
        cut("top_knot", "Top knot", "japanese boys straight long", Hairs::topKnot);
        cut("man_bun", "Loose bun", "american boys wavy long", Hairs::manBun);
        cut("hime_cut", "Hime cut", "japanese girls straight long", Hairs::hime);
        cut("long_waves", "Long waves", "american girls wavy long", Hairs::longWaves);
        cut("long_curls", "Long curls", "american girls curly long", Hairs::longCurls);
        cut("high_ponytail", "High ponytail", "japanese american girls straight long", Hairs::ponytail);
        cut("low_twin_tails", "Low twin tails", "japanese girls straight long", Hairs::lowTwins);
        cut("high_twin_tails", "High twin tails", "japanese girls straight long", Hairs::highTwins);
        cut("bob", "Bob", "japanese american girls straight short", Hairs::bob);
        cut("flipped_bob", "Flipped bob", "american girls straight short", Hairs::flipped);
        cut("slanted_bob", "Slanted bob", "japanese american girls straight short", Hairs::slanted);
        cut("pixie_cut", "Pixie cut", "american girls straight short", Hairs::pixie);
        cut("space_buns", "Space buns", "american japanese girls straight short", Hairs::spaceBuns);
        cut("side_braid", "Side braid", "american girls straight braids long", Hairs::sideBraid);
        cut("crown_braid", "Crown braid", "american girls straight braids short", Hairs::crownBraid);
        cut("half_up_ribbon", "Half up, ribbon", "japanese girls straight long", Hairs::halfUp);
        cut("shaggy", "Shaggy", "american japanese wavy long", Hairs::shaggy);
        // spikes
        cut("tall_spikes", "Tall spikes", "japanese boys straight short spiky", Hairs::tallSpikes);
        cut("soft_spikes", "Soft spikes", "japanese straight short spiky", Hairs::softSpikes);
        cut("straight_up_spikes", "Straight-up spikes", "japanese american boys straight short spiky", Hairs::straightUp);
        cut("swept_back_spikes", "Swept-back spikes", "japanese boys straight short spiky", Hairs::sweptBack);
        cut("side_swept_spikes", "Side-swept spikes", "japanese straight short spiky", Hairs::sideSwept);
        cut("wild_spikes", "Wild spikes", "japanese boys straight short spiky", Hairs::wild);
        cut("faded_spikes", "Faded spikes", "american boys straight short spiky", Hairs::fadedSpikes);
        cut("front_spikes", "Front spikes", "american boys straight short spiky", Hairs::frontSpikes);
        cut("long_spikes", "Long spikes", "japanese straight long spiky", Hairs::longSpikes);
        cut("spiked_mohawk", "Spiked mohawk", "american straight short spiky", Hairs::mohawk);
        cut("spiky_bob", "Spiky bob", "japanese girls straight short spiky", Hairs::spikyBob);
        cut("spiky_pigtails", "Spiky pigtails", "japanese girls straight short spiky", Hairs::spikyTails);
        cut("flame_spikes", "Flame spikes", "japanese straight short spiky", Hairs::flame);
        // the same ideas another way
        cut("two_block_long", "Two-block, long", "japanese boys straight short", Hairs::twoBlockLong);
        cut("undercut_forward", "Undercut, fallen forward", "american japanese straight short", Hairs::undercutForward);
        cut("slick_back", "Slicked back", "american boys straight short", Hairs::slickBack);
        cut("quiff", "Quiff", "american boys straight short", Hairs::quiff);
        cut("buzz_cut_plain", "Buzz cut, plain", "american straight short", Hairs::buzzPlain);
        cut("curly_fade", "Curly top, faded", "american boys curly short", Hairs::curlyFade);
        cut("wolf_tail_short", "Wolf tail, short", "japanese straight short", Hairs::wolfTailShort);
        cut("long_straight", "Long and straight", "japanese american straight long", Hairs::longStraight);
        cut("hime_short", "Hime cut, short", "japanese girls straight short", Hairs::himeShort);
        cut("low_ponytail", "Low ponytail", "japanese american straight long", Hairs::lowTail);
        cut("braided_ponytail", "Braided ponytail", "american girls straight braids long", Hairs::braidedTail);
        cut("short_twin_tails", "Short twin tails", "japanese girls straight short", Hairs::shortTwins);
        cut("twin_braids", "Twin braids", "japanese american girls straight braids long", Hairs::twinBraids);
        cut("parted_bob", "Parted bob", "japanese american girls straight short", Hairs::partedBob);
        cut("half_up_bun", "Half up, bun", "japanese american girls straight long", Hairs::halfUpBun);
        cut("curly_bob", "Curly bob", "american girls curly short", Hairs::curlyBob);
        cut("wild_spikes_long", "Wild spikes, long", "japanese straight long spiky", Hairs::wildLong);
        cut("soft_mohawk", "Soft mohawk", "american straight short spiky", Hairs::softMohawk);
        cut("cropped_spikes", "Cropped spikes", "american boys straight short spiky", Hairs::closeSpikes);
    }

    private static void cut(String id, String name, String tags, Rail.Cut cut) {
        Rail.hair(id, name, tags, (p, root, tip) -> {
            cut.cut(p, root, tip);
            plain(p);
            brim(p);
        });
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

    /** Moved a hair's breadth, if it's just where the head's side is, or the layer off it. */
    private static double clear(double u) {
        for (double at : new double[] {0, 8}) if (Math.abs(u - at) < 0.06) return at == 0 ? -0.04 : 8.04;
        return Math.abs(u + 0.5) < 0.02 ? -0.46 : Math.abs(u - 8.5) < 0.02 ? 8.46 : u;
    }

    /** Paint.comb, but never quite level with the sides of the head itself (they'd flicker). */
    private static void comb(Paint p, Tone t, int face, double out, double top, double u, double w, double lean, double kick, double hang, double... ends) {
        double end = clear(u + w * ends.length);
        u = clear(u);
        w = (end - u) / ends.length;
        p.comb(t, face, out, top, u, w, lean, kick, hang, ends);
    }

    /** Drawn the way Minecraft draws: whole pixels, each one tone. Every style ends with it. */
    private static void plain(Paint p) {
        for (Box b : p.boxes) if (b.hair) for (int f = 0; f < 6; f++) {
            int n = b.across(f), m = b.down(f);
            for (int j = 0; j < m; j++) for (int i = 0; i < n; i++) b.faces[f][j * n + i] = b.faces[f][j / 2 * 2 * n + i / 2 * 2];
        }
    }

    /** Long columns in two where a hat's edge comes, so a hat presses away the top of them and leaves the rest hanging below it. */
    private static void brim(Paint p) {
        for (int i = p.boxes.size() - 1; i >= 0; i--) {
            Box b = p.boxes.get(i);
            if (!b.hair || b.limb != Limb.HEAD || b.free != null || b.taper != 1 || b.taperDeep != 1 || b.y > -5.5 || b.y + b.h < -3) continue;
            int rows = Math.round((-4.5f - b.y) * 2);
            float h = rows / 2f;
            Box up = part(p, b, b.y, h, 0), down = part(p, b, b.y + h, b.h - h, rows);
            p.boxes.set(i, down);
            p.boxes.add(i, up);
        }
    }

    /** As much of a column as this, painted and turned as it was. */
    private static Box part(Paint p, Box b, float y, float h, int from) {
        Box c = p.box(b.limb, b.x, y, b.z, b.w, h, b.d);
        p.boxes.remove(p.boxes.size() - 1);
        for (int f = 0; f < 6; f++) {
            int n = b.across(f), m = c.down(f);
            for (int j = 0; j < m; j++) for (int i = 0; i < n; i++) c.faces[f][j * n + i] = b.faces[f][(f < TOP ? Math.min(b.ph - 1, j + from) : j) * n + i];
        }
        c.about(b.px, b.py, b.pz).turn(b.rx, b.ry, b.rz).hang(b.hang);
        c.hair = true;
        c.small = b.small;
        return c;
    }

    /** The same layer on both sides of the head, its ends from the front (u: where it starts, back from the face) to the back. lean: 1 back, -1 forward. */
    private static void pair(Paint p, Tone t, double out, double top, double u, double w, double lean, double kick, double hang, double... ends) {
        double[] other = new double[ends.length];
        for (int i = 0; i < ends.length; i++) other[i] = ends[ends.length - 1 - i];
        comb(p, t, LEFT, out, top, u, w, lean, kick, hang, ends);
        comb(p, t, RIGHT, out, top, 8 - u - w * ends.length, w, -lean, kick, hang, other);
    }

    /** Columns cut off square, side by side: for a blunt edge. */
    private static void blunt(Paint p, Tone t, int face, double out, double top, double u, double w, double hang, double... ends) {
        out += 0.06 + face * 0.01;
        double end = clear(u + w * ends.length);
        u = clear(u);
        w = (end - u) / ends.length;
        for (int i = 0; i < ends.length; i++) if (ends[i] < 90) {
            double o = out + (i % 2) * 0.2;
            p.strands(p.on(face, u + i * w, top, w, ends[i] - top, Math.max(0, out - 1), o), t, top, ends[i], i + face * 11)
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
                double k = i / (n - 1.0), l = len * (n == 2 ? 0.5 : i == 0 ? 1.25 / n : (1 - 1.25 / n) / (n - 1)), ww = Math.max(1, Math.round(w * (1 - 0.72 * k) * 2) / 2.0);
                double a = Math.toRadians(q[5] + (q.length > 7 ? q[7] * k : 0)), b = Math.toRadians(q[6] + (q.length > 8 ? q[8] * k : 0)), root = i == 0 ? 0.6 : 0.25;
                Box g = p.box(Limb.HEAD, x - ww / 2, y - l, z - ww / 2, ww, l + root, ww);
                int v = mix(mix(t.root(), t.tip(), (float) k), t.sheen(), i == 0 ? 0.02f : i == n - 1 ? 0.5f : 0.24f); // (lighter block by block)
                for (int f = 0; f < 6; f++) for (int j = 0; j < g.down(f); j++) for (int s = 0; s < g.across(f); s++) {
                    int m = f == BOTTOM ? mix(v, t.deep(), 0.7f) : f == LEFT || f == BACK ? mix(v, t.deep(), 0.25f) : v;
                    if (i == 0 && f < TOP && j >= g.down(f) - 2) m = mix(m, t.deep(), 0.35f);
                    g.px(f, s, j, c % 2 == 0 ? m : mul(m, 0.91f));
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

    /** One column that bends from side to side on its way down, block by block: a wave, or a ringlet if it's narrow. */
    private static void ripple(Paint p, Tone t, int face, double out, double u, double w, double step, double amp, double hang, double top, double end) {
        int n = (int) Math.max(2, Math.round((end - top) / step)), at = (int) Math.round(u * 2);
        double h = (end - top) / n;
        out += 0.06 + face * 0.01;
        for (int i = 0; i < n; i++) {
            double way = (i + at & 1) == 0 ? 1 : -1, g = i == n - 1 ? Math.max(0.5, w * 0.6) : w, o = out + (way > 0 ? 0.3 : 0);
            Box b = p.strands(p.on(face, u + (w - g) / 2 + way * amp, top + i * h, g, h + 0.25, out - 1, o), t, top, end, at)
                .about(0, (float) top, face == BACK ? 3.5f : face == FRONT ? -3.5f : 0).hang((float) hang);
            if (way < 0) for (int[] q : b.faces) for (int k = 0; k < q.length; k++) q[k] = 0xFF000000 | mix(q[k] & 0xFFFFFF, t.deep(), 0.3f); // (the hollows of the wave)
        }
    }

    /** One curl: a block with a smaller one standing out of it, the light on the nearer one. (x y z): its middle; (nx ny nz) which way is out. */
    private static void curl(Paint p, Tone t, double x, double y, double z, double w, double nx, double ny, double nz) {
        for (int i = 0; i < 2; i++) {
            double g = (i == 0 ? w : w * 0.62) + Math.abs(x + y * 1.7) % 0.07, o = i == 0 ? 0 : w * 0.34, a = i == 0 ? 0 : w * 0.16;
            Box b = p.box(Limb.HEAD, x + nx * o - g / 2 + a * (1 - Math.abs(nx)), y + ny * o - g / 2 - a * (1 - Math.abs(ny)), z + nz * o - g / 2 + a * Math.abs(nx), g, g, g);
            b.hair = true;
            for (int f = 0; f < 6; f++) {
                int n = b.across(f), m = b.down(f);
                for (int j = 0; j < m; j++) for (int s = 0; s < n; s++) {
                    int c = i == 0 ? mix(t.root(), t.deep(), j / 2 * 2 >= m - 2 && f < TOP ? 0.45f : 0.15f) : mix(t.root(), t.sheen(), f == TOP || j < 2 ? 0.45f : 0.12f);
                    if (f == BOTTOM) c = mix(c, t.deep(), 0.6f);
                    b.px(f, s, j, c);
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
        float skin = (float) Math.max(0.05, Math.min(0.66, (Math.floor(y) + 7.4) * 0.115));
        return mul(mix(p.hair, p.flesh, skin), (i / 2 + j / 2) % 2 == 0 ? 0.93f : 1);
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
        comb(p, t, BACK, 1, -8, -0.5, 1.5, 0, 2, 0, -4.5, -5, -4, -5, -4.5, -5);
        comb(p, t, BACK, 1.5, -7.8, 0, 2, 0, 3, 0, -5.5, -5, -5.5, -5);
        pair(p, t, 1.1, -8, -0.5, 1.5, 0, 2, 0, -4, -4.5, -5, -4.5, -5, -4.5);
        pair(p, t, 1.7, -7.8, 0, 2, 0, 3, 0, -5, -5.5, -5, -5.5);
        // the curtains: longer the further from the parting
        comb(p, t, FRONT, 0.7, -8, 5, 1, 1, 0, 0, -5, -4, -3, -2);
        comb(p, t, FRONT, 0.7, -8, -1, 1, -1, 0, 0, -2, -2.5, -3, -4, -5);
        comb(p, t, FRONT, 1.3, -8.4, 5.5, 1.5, 1, 2, 0, -5.5, -4);
        comb(p, t, FRONT, 1.3, -8.4, -0.5, 1.5, -1, 2, 0, -4, -4.5, -5.5);
        p.top(t, 0.9, row(0.6, 1, 1, 0.6), row(1.2, 1.9, 1.6, 1), row(1.7, 2.2, 2, 1.2), row(1.4, 2, 2, 1.2), row(0.5, 0.9, 1.9, 1.2), row(1.6, 2.1, 1.8, 1), row(0.8, 1.2, 1, 0.6));
    }

    /** A long fringe stepping down across one eye, close at the other side, longer behind. */
    private static void overOneEye(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 15, 3);
        comb(p, t, BACK, 0.4, -5, 0, 1, 0, 1, 0.2, 1, 2.5, 1.5, 3, 2, 3, 1, 2);
        comb(p, t, BACK, 0.9, -7, -0.5, 1.5, 0, 2, 0, -1.5, 0, -1, 0.5, -0.5, -1);
        comb(p, t, BACK, 1.3, -8, 0, 2, 0, 3, 0, -4, -3, -3.5, -4);
        comb(p, t, RIGHT, 0.7, -7.5, -0.5, 1.5, -1, 2, 0, -0.5, -1.5, -3, -2, -1, 0);
        comb(p, t, RIGHT, 1.2, -8, 0, 2, 0, 3, 0, -3.5, -4.5, -3.5, -2.5);
        comb(p, t, LEFT, 0.6, -7.5, 0, 1, 1, 1, 0, -3, -4, -4.5, -3, -3.5, -2, -1.5, -0.5);
        comb(p, t, LEFT, 1, -8, 0, 2, 1, 2, 0, -5, -5.5, -4.5, -3.5);
        comb(p, t, FRONT, 0.6, -8, -1, 1, -1, 0, 0, 1, 0, -1, -2, -3, -4, -4.5, -5.5, -5.5);
        comb(p, t, FRONT, 1.1, -8.5, -0.5, 1.5, -1, 1, 0, -1.5, -2.5, -4, -5, -6);
        comb(p, t, FRONT, 1.5, -8.8, 0.5, 2, -1, 2, 0, -4.5, -6);
        p.top(t, 0.6, row(0.6, 0.9, 1, 0.6), row(1.4, 1.5, 1.4, 0.9), row(1.9, 2, 1.8, 1.1), row(2, 2.2, 1.9, 1.1), row(1.3, 1.9, 1.7, 1), row(0.5, 0.8, 0.9, 0.5));
    }

    /** Clipped sides; the top long, pushed up off the brow and back. */
    private static void undercut(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        clipped(p, -7.6);
        scalpTop(p, t);
        // steps that rise behind the brow and fall back over the crown
        double[][] at = {{-4.8, 1.7, 2}, {-3, 3.3, 2.2}, {-1, 3.3, 2}, {0.8, 2.6, 2}, {2.6, 1.9, 2}};
        for (int i = 0; i < 6; i++) for (int j = 0; j < 5; j++) {
            double x = -4.5 + i * 1.5, side = i == 0 || i == 5 ? 0.9 : i == 1 || i == 4 ? 0.3 : 0, h = at[j][1] - side + ((i * 3 + j) % 3) * 0.25;
            p.strands(p.box(Limb.HEAD, x, -8 - h, at[j][0] - (i % 2) * 0.3, 1.5, h + 0.7, at[j][2] + 0.2), t, -10.6, -6, i * 3 + j);
        }
        for (int i = 0; i < 5; i++) spikes(p, t, new double[] {-3.4 + i * 1.7, -9, 3, 2, 2.8 + (i % 2) * 0.9, -98 - (i % 3) * 9, (i - 2) * 6, -24, 0});
        comb(p, t, FRONT, 1, -9, 1.5, 1, -1, 2, 0, -5.2);
        comb(p, t, FRONT, 0.8, -8.6, 2.5, 0.5, -1, 0, 0, -6.2);
    }

    /** A high roll over the brow, the sides slicked back to meet behind. */
    private static void pompadour(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 2);
        bare(p);
        slick(p, t, 0.1, -1.4);
        for (int i = 0; i < 7; i++) {
            double x = -4.64 + i * 1.326, c = new double[] {1.5, 0.5, 0.1, 0, 0.1, 0.5, 1.5}[i], o = (i % 2) * 0.2;
            double[][] q = {{-5.6 + c * 0.4, -9 + c * 0.2, 1.3, 2}, {-6.7 + c * 0.7 - o, -11 + c, 2.3, 2.6}, {-6 + c * 0.5, -12.2 + c + o, 2.2, 3}, {-3.6, -12 + c * 1.1 - o, 4, 2.3}, {-1.6, -11.1 + c + o, 3.2, 2.3}, {0.5, -10 + c * 0.6, 2.2, 2.2}, {2.4, -9.2 + c * 0.3 - o * 0.5, 1.6, 2.4}};
            for (double[] b : q) p.strands(p.box(Limb.HEAD, x, b[1], b[0], 1.326, b[2], b[3]), t, -12, -7.5, i * 2 + (int) (b[0] + 8));
        }
        comb(p, t, FRONT, 2.4, -9.4, 5, 0.5, -1, 0, 0, -6.2); // (one strand that won't stay up)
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
        comb(p, t, BACK, 0.6, -7, 0, 1, 0, 0, 0, -0.5, -1, 0, -0.5, 0, -0.5, -1, -0.5);
        comb(p, t, BACK, 1, -8, -0.5, 1.5, 0, 1, 0, -2.5, -2, -3, -2, -3, -2.5);
        pair(p, t, 0.7, -8, 0, 1, -1, 0, 0, -1, -1.5, -2, -3, -2.5, -2, -1, -0.5);
        pair(p, t, 1.2, -8, -0.5, 1.5, -1, 2, 0, -2, -3, -4, -3.5, -3, -2.5);
        for (int s = 0; s < 2; s++) { // each wing steps out and down from the parting
            double[] in = {-6.5, -5.5, -3.5, -1.5, -0.5}, o = {-6.5, -4, -2};
            for (int i = 0; i < 5; i++) comb(p, t, FRONT, 0.6 + i * 0.05, -8, s == 0 ? 4 + i : 3 - i, 1, s == 0 ? 1 : -1, 0, 0, in[i]);
            for (int i = 0; i < 3; i++) comb(p, t, FRONT, 1.2, -8.3, s == 0 ? 4.5 + i * 1.5 : 2 - i * 1.5, 1.5, s == 0 ? 1 : -1, 2, 0, o[i]);
        }
        p.top(t, 0.6, row(0.5, 0.8, 0.9, 0.6), row(1.2, 1.5, 1.4, 1), row(1.7, 1.9, 1.7, 1.1), row(0.4, 0.5, 1, 1.1), row(1.7, 1.9, 1.7, 1.1), row(1.2, 1.5, 1.4, 1), row(0.5, 0.8, 0.9, 0.6));
    }

    /** Faded sides, a choppy top brushed forward to a short rough edge. */
    private static void crop(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        clipped(p, -7.3);
        scalpTop(p, t);
        comb(p, t, BACK, 0.8, -8, 0, 1.5, 0, 0, 0, -6.5, -6, -6.5, -6, -6.5);
        pair(p, t, 0.8, -8, 0, 1.5, -1, 0, 0, -6, -6.5, -6, -6.5, -6.5);
        comb(p, t, FRONT, 0.7, -8, 0, 1, 0, 0, 0, -6, -5.5, -6, -5, -5.5, -6, -5, -6);
        comb(p, t, FRONT, 1.2, -8.4, 0.25, 1.5, 0, 3, 0, -7, -6.3, -7, -6.5, -6.8);
        p.top(t, 0.4, row(0.6, 1, 0.7, 1, 0.6), row(1.2, 0.8, 1.5, 0.9, 1), row(0.9, 1.7, 1, 1.5, 0.8), row(1.5, 1, 1.8, 1, 1.1), row(0.9, 1.6, 1, 1.4, 0.8), row(1.3, 0.9, 1.4, 0.9, 0.9), row(0.6, 1, 0.6, 0.9, 0.5));
        for (int i = 0; i < 7; i++) spikes(p, t, new double[] {-3.3 + (i % 4) * 2.1 + (i > 3 ? 1 : 0), -8.9, i > 3 ? 0.4 : -2.4, 1.5, 1.7, 48, (i % 3 - 1) * 14}); // (tipped forward)
    }

    /** Short and spiky on top, close at the sides, long and flicked out behind. */
    private static void mullet(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 7, 16, 4);
        comb(p, t, BACK, 0.4, -5, -0.5, 1.5, 0, 3, 0.3, 4, 5.5, 4.5, 6, 5, 4);
        comb(p, t, BACK, 0.9, -6.5, 0, 1, 0, 5, 0.2, 1.5, 3, 2, 3.5, 2.5, 3, 2, 1);
        comb(p, t, BACK, 1.3, -8, -0.5, 1.5, 0, 6, 0, -2, -0.5, -1.5, 0, -1, -2);
        pair(p, t, 0.6, -8, 0, 1, 1, 1, 0, -3, -4.5, -5, -4.5, -3.5, -2, -1, 0);
        pair(p, t, 1, -8, 0, 2, 1, 2, 0, -5.5, -6, -5.5, -4);
        comb(p, t, FRONT, 0.6, -8, 0, 1, 0, 0, 0, -4.5, -5.5, -5, -6, -5, -5.5, -5, -4.5);
        p.top(t, 0.5, row(0.6, 0.9, 1, 0.6), row(1.1, 1.5, 1.4, 1), row(1.2, 1.7, 1.7, 1), row(1.1, 1.5, 1.4, 1), row(0.6, 0.9, 1, 0.6));
        spikes(p, t, new double[] {-3, -8.6, -2.6, 2, 2.6, 28, -34}, new double[] {-0.6, -9, -3, 2.2, 3, 30, -6}, new double[] {2.2, -8.8, -2.8, 2, 2.7, 28, 26},
            new double[] {-2, -9.2, 0, 2.2, 3, 2, -22}, new double[] {1, -9.4, -0.3, 2.4, 3.3, 4, 8}, new double[] {3.4, -8.6, 0, 2, 2.6, 0, 44}, new double[] {-1, -9, 2.6, 2.2, 2.8, -34, -10}, new double[] {2, -9, 2.6, 2.2, 2.8, -34, 20});
    }

    /** The wolf cut, tied: rough layers on top, one long tail from the nape down the back. */
    private static void wolfTail(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 15, 4);
        comb(p, t, BACK, 0.5, -6, 0, 1, 0, 0, 0, -1, -0.5, 0, 0, 0, 0, -0.5, -1);
        comb(p, t, BACK, 1.1, -8, -0.5, 1.5, 0, 5, 0, -3.5, -2.5, -3.5, -2, -3, -4);
        comb(p, t, BACK, 1.6, -7.8, 0.5, 2, 1, 6, 0, -5, -4, -5.5);
        tie(p, 0, -0.9, 5.3, 2.2, 1.1, 2, 0x8C3B3B);
        tail(p, t, 0.5, new double[] {0, 5.5, -0.5, 2, 2.2}, new double[] {0.2, 5.2, 2, 5, 2.6}, new double[] {-0.1, 5, 5, 8, 2.4}, new double[] {0.2, 4.9, 8, 10.4, 2}, new double[] {0.1, 4.9, 10.4, 13, 1.6});
        pair(p, t, 0.7, -7, -0.5, 1.5, 1, 3, 0, 0, -1.5, -3, -2.5, -1.5, -1);
        pair(p, t, 1.1, -8, -0.5, 1.5, 1, 5, 0, -2.5, -3.5, -4.5, -3, -4, -3);
        pair(p, t, 1.6, -7.6, 0.5, 2, 1, 6, 0, -5, -4, -5);
        comb(p, t, FRONT, 0.8, -8, -1, 1, 0, 1, 0.2, 2.5, -1);
        comb(p, t, FRONT, 0.8, -8, 7, 1, 0, 1, 0.2, -1, 2);
        comb(p, t, FRONT, 0.6, -8, 1, 1, -1, 0, 0, -3.5, -4, -5, -4, -5.5, -4.5);
        comb(p, t, FRONT, 1.2, -8, -0.5, 1.5, -1, 2, 0, -3.5, -5, -6);
        comb(p, t, FRONT, 1.2, -8, 4, 1.5, 1, 2, 0, -6, -5, -4);
        p.top(t, 0.6, row(0.5, 0.9, 1, 0.6), row(1, 1.7, 1.5, 1), row(1.2, 2.1, 1.8, 1.2), row(1.1, 1.8, 2.1, 1.2), row(1, 1.6, 1.6, 1), row(0.5, 1, 0.9, 0.5));
        spikes(p, t, new double[] {2.4, -9.2, 0, 2, 2.6, -6, 52}, new double[] {-0.8, -9.4, 2.2, 2.2, 2.8, -52, -10});
    }

    /** Drawn up tight to a knot on the crown, its ends standing like a brush; strands loose at the temples. */
    private static void topKnot(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 2);
        bare(p);
        slick(p, t, 0.5, -0.9);
        p.top(t, 0.35, row(0.6, 0.8, 0.9, 0.9, 0.6), row(0.8, 1, 1.3, 1.3, 0.8), row(0.9, 1.3, 1.8, 1.8, 1), row(0.8, 1, 1.3, 1.3, 0.8), row(0.6, 0.8, 0.9, 0.9, 0.6));
        p.strands(p.box(Limb.HEAD, -1.4, -10.6, -0.2, 2.8, 2, 2.8), t, -11, -7, 2);
        tie(p, 0, -11, 1.2, 3.2, 1.1, 3.2, 0xD8D2C4);
        spikes(p, t, new double[] {0, -11.9, 1.2, 2, 3.8, -8, 0}, new double[] {-0.5, -11.9, 1, 1.5, 3.2, 8, -32}, new double[] {0.5, -11.9, 1, 1.5, 3, 4, 34}, new double[] {0, -11.9, 0.8, 1.5, 2.8, 38, 6}, new double[] {0.2, -11.9, 1.6, 1.5, 3.2, -46, -6});
        comb(p, t, FRONT, 0.6, -7.6, -0.7, 1, -1, 0, 0.2, 1.5);
        comb(p, t, FRONT, 0.6, -7.6, 7.7, 1, 1, 0, 0.2, 0.5);
        comb(p, t, FRONT, 0.5, -8, 2, 1, -1, 1, 0, -5);
        pair(p, t, 0.9, -6.5, 0.6, 1, 0, 2, 0.1, -1.5);
    }

    /** Loosely pulled back to a soft round bun behind, a few pieces fallen out of it. */
    private static void manBun(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 2);
        slick(p, t, 0.35, -1);
        pair(p, t, 1, -8, 0, 1.5, 1, 0, 0, -5.5, -5, -5.5, -5, -5.5);
        comb(p, t, BACK, 1, -8, 0, 1.6, 0, 1, 0, -3, -2.5, -2, -2.5, -3);
        p.top(t, 0.7, row(0.6, 1, 1.1, 0.8), row(1.3, 1.8, 1.5, 1.1), row(1.5, 2.1, 1.9, 1.5), row(1.2, 1.7, 1.6, 1.2), row(0.6, 1, 1.1, 0.8));
        tie(p, 0, -6.7, 5, 2.6, 2.6, 1, 0x2B2C33);
        bun(p, t, 0, -7.1, 6.5, 2.2);
        for (int s = -1; s <= 1; s += 2) { // what's come loose
            ripple(p, t, FRONT, 0.9, s < 0 ? -0.7 : 7.5, 1.2, 1.5, 0.25, 0.1, -8, s < 0 ? 0 : -1);
            ripple(p, t, BACK, 0.5, s < 0 ? 1.6 : 5.6, 0.9, 1.2, 0.2, 0.2, -1.5, s < 0 ? 1.8 : 1.2);
        }
    }

    /** Swept up smooth and tied high, a long full tail; a light fringe and a strand each side. */
    private static void ponytail(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 3);
        bare(p);
        slick(p, t, 0.6, -0.9);
        p.top(t, 0.35, row(0.5, 0.7, 0.9, 1, 0.9), row(0.8, 1, 1.3, 1.6, 1.6), row(0.9, 1.2, 1.6, 2, 2), row(0.8, 1, 1.3, 1.6, 1.6), row(0.5, 0.7, 0.9, 1, 0.9));
        p.strands(p.box(Limb.HEAD, -1.5, -10.3, 3.6, 3, 2.6, 2), t, -11, -7, 1);
        tie(p, 0, -9.6, 5.7, 3.3, 2.9, 1, 0x3E5A78);
        tail(p, t, 0.5, new double[] {0, 7.1, -10.8, -8, 2.4}, new double[] {0.1, 7.2, -9.2, -5, 2.9}, new double[] {-0.1, 6.6, -5, -1, 3}, new double[] {0.1, 6, -1, 3, 2.8}, new double[] {-0.2, 5.5, 3, 6.4, 2.4}, new double[] {0, 5.2, 6.4, 9.6, 2});
        comb(p, t, FRONT, 0.6, -8, 0.5, 1, -1, 0, 0, -4, -5, -4.5, -5.5);
        comb(p, t, FRONT, 0.6, -8, 4.5, 1, 1, 0, 0, -5.5, -4.5, -5);
        comb(p, t, FRONT, 0.9, -8.3, 1, 1.5, 0, 1, 0, -6, -6.5, -6, -6.5);
        comb(p, t, FRONT, 0.7, -8, -0.6, 1, 0, 0, 0.15, 1);
        comb(p, t, FRONT, 0.7, -8, 7.6, 1, 0, 0, 0.15, 1);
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
        comb(p, t, FRONT, 0.6, -8, 0, 1, 0, 0, 0, -4, -4.5, -5, -4.5, -5, -4.5, -5, -4);
        comb(p, t, FRONT, 1, -8.3, 0.2, 1.5, 0, 1, 0, -5.8, -6.3, -5.8, -6.3, -5.8);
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
        comb(p, t, FRONT, 0.7, -8, -0.6, 1, 0, 0, 0.1, 0.5);
        comb(p, t, FRONT, 0.7, -8, 7.6, 1, 0, 0, 0.1, 0.5);
        comb(p, t, FRONT, 0.6, -8, 0.5, 1, 0, 0, 0, -4, -4.5, -5, -4, -5, -4.5, -4);
        comb(p, t, FRONT, 1, -8.3, 0.2, 1.5, 0, 1, 0, -6, -5.6, -6.2, -5.6, -6);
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
        comb(p, t, FRONT, 0.6, -8, 1, 1, -1, 0, 0, -1.5, -3, -4, -4.5, -5.5, -6);
        comb(p, t, FRONT, 1.2, -8.4, -1, 1.5, -1, 1, 0, 0.5, -3.5, -5, -6, -6.5);
        blunt(p, t, FRONT, 0.7, -8, 7.3, 1, 0, -3);
        p.top(t, 0.7, row(0.6, 0.8, 0.8, 0.5), row(1.5, 1.6, 1.4, 1), row(2, 2.2, 1.9, 1.1), row(1.9, 2.1, 1.9, 1.1), row(1.2, 1.6, 1.7, 1), row(0.35, 0.5, 1, 0.8), row(0.7, 0.8, 0.8, 0.5));
    }

    /** Cropped close round the ears and neck, feathered forward, the fringe swept across. */
    private static void pixie(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 3);
        bare(p);
        comb(p, t, BACK, 0.35, -5, 0.5, 1, 0, 0, 0, -1.5, -1, -0.5, -0.5, -1, -1, -1.5);
        comb(p, t, BACK, 0.7, -7, 0, 1.33, 0, 2, 0, -3.5, -3, -2.5, -3, -3.5, -3.5);
        comb(p, t, BACK, 1.3, -8, 0, 2, 0, 3, 0, -5, -4.5, -5, -5);
        pair(p, t, 0.5, -7.5, 0, 1, -1, 0, 0, -1.5, -3, -4, -4.5, -4, -3, -2.5, -2);
        pair(p, t, 1, -8, -0.3, 1.5, -1, 2, 0, -4, -4.5, -5.5, -5, -4.5, -4.5);
        comb(p, t, FRONT, 0.6, -8, 0, 1, 1, 0, 0, -6.5, -6, -5.5, -5, -5, -4.5, -4, -2.5);
        comb(p, t, FRONT, 1.2, -8.5, 0.5, 1.5, 1, 2, 0, -7, -6.5, -6, -5.5, -4.5);
        p.top(t, 0.5, row(0.5, 0.7, 0.8, 0.6), row(0.9, 1.3, 1.3, 1), row(1.4, 1.8, 1.9, 1.1), row(1.9, 2.2, 1.9, 1.1), row(1.7, 1.8, 1.4, 0.9), row(0.8, 0.9, 0.8, 0.5));
        spikes(p, t, new double[] {1, -9.6, -1, 2, 2.4, 30, 50}, new double[] {2.4, -9, 1.6, 2, 2.2, -20, 58});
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
        comb(p, t, FRONT, 0.7, -8, -0.6, 1, 0, 0, 0.1, 0.5, -2.5);
        comb(p, t, FRONT, 0.7, -8, 6.6, 1, 0, 0, 0.1, -2.5, 0.5);
        comb(p, t, FRONT, 0.6, -8, 1.4, 1, -1, 0, 0, -4.5, -5.5, -6.3);
        comb(p, t, FRONT, 0.6, -8, 3.7, 1, 1, 0, 0, -6.3, -5.5, -4.5);
        comb(p, t, BACK, 0.45, -2, 1, 1, 0, 2, 0.1, 1, 99, 0.5, 99, 99, 1);
    }

    /** Long and loose, the top half drawn back and tied with a broad ribbon. */
    private static void halfUp(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 4);
        comb(p, t, BACK, 0.4, -5, -0.5, 1, 0, 0, 0.25, 7, 8, 7.5, 8.5, 8, 8.5, 7.5, 8, 7);
        comb(p, t, BACK, 0.9, -6, 0, 1.33, 0, 1, 0.2, 4.5, 6, 5, 6, 5.5, 4.5);
        pair(p, t, 0.6, -7.5, 0, 1, 1, 0, 0, 0, -0.5, -1, -0.5, -1, -0.5, 0, 0);
        for (int s = 0; s < 2; s++) for (int i = 0; i < 2; i++) for (int j = 0; j < 3; j++) { // drawn back over the ears
            double u = -0.5 + j * 3;
            p.strands(p.on(s == 0 ? LEFT : RIGHT, s == 0 ? u : 8 - u - 3.1, -8 + i * 1.5 + j * 0.25, 3.1, 1.7, 0.2, 1.1 + (i + j) % 2 * 0.2), t, -7.8, -3, i + j * 2);
        }
        for (int s = 0; s < 2; s++) p.strands(p.on(BACK, s == 0 ? -0.8 : 5, -7.6, 3.8, 1.9, 0.4, 1.6), t, -8, -3, s * 3);
        p.strands(p.on(BACK, 2.4, -7.8, 3.2, 2.6, 0.4, 1.9), t, -8.4, -3, 2);
        tail(p, t, 0.25, new double[] {0, 5.3, -5.4, -3, 2}, new double[] {0, 5.3, -3, 0, 2}, new double[] {0, 5.2, 0, 3, 1.6});
        bow(p, 0, -6.2, 6.3, 0x9C3F4B);
        comb(p, t, FRONT, 0.8, -8, -0.7, 1, 0, 0, 0.15, 3.5, -0.5);
        comb(p, t, FRONT, 0.8, -8, 6.7, 1, 0, 0, 0.15, -0.5, 3.5);
        comb(p, t, FRONT, 0.6, -8, 1.2, 1, 0, 0, 0, -4.5, -5, -4, -5, -4.5, -5);
        comb(p, t, FRONT, 1, -8.3, 0.5, 1.4, 0, 1, 0, -6, -5.6, -6.2, -5.6, -6);
        p.top(t, 0.6, row(0.6, 0.8, 0.9, 0.6), row(1, 1.4, 1.5, 1.1), row(1.1, 1.7, 1.8, 1.4), row(1.1, 1.7, 1.8, 1.4), row(1, 1.4, 1.5, 1.1), row(0.6, 0.8, 0.9, 0.6));
    }

    /** Choppy steps to the shoulder, each kicked out, a long parted fringe. */
    private static void shaggy(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 3);
        comb(p, t, BACK, 0.5, -5, -0.5, 1.5, 0, 6, 0.1, 1, 2.5, 1.5, 2.5, 2, 1);
        comb(p, t, BACK, 1, -7, 0, 1.33, 0, 9, 0, -1, 0, -1.5, 0, -0.5, -1.5);
        comb(p, t, BACK, 1.5, -8, 0, 2, 0, 10, 0, -4, -3, -4, -3.5);
        pair(p, t, 0.7, -6, -0.5, 1.5, 1, 7, 0, 0, -0.8, -0.3, -1, 0, 0);
        pair(p, t, 1.1, -7.5, 0, 1.33, 1, 10, 0, -2.5, -1.8, -3, -2, -2.5, -1.8);
        pair(p, t, 1.6, -8, 0, 2, 1, 12, 0, -5, -4, -5, -4);
        for (int s = -1; s <= 1; s += 2) {
            spikes(p, t, new double[] {s * 5.2, -2, -3, 1.8, 2.8, 12, s * 124, 0, -26 * s}, new double[] {s * 5.2, -2.4, 0.4, 2, 2.8, 0, s * 122, 0, -26 * s}, new double[] {s * 4.6, -1.6, 3.6, 1.8, 2.8, -30, s * 124, 0, -26 * s});
            comb(p, t, FRONT, 0.8, -8, s < 0 ? -1 : 7, 1, s, 1, 0.1, s < 0 ? new double[] {2.5, 0} : new double[] {0, 2.5});
        }
        comb(p, t, FRONT, 0.6, -8, 1, 1, -1, 0, 0, -3, -4.5, -6);
        comb(p, t, FRONT, 0.6, -8, 4, 1, 1, 0, 0, -6, -5, -4, -3);
        comb(p, t, FRONT, 1.2, -8.4, -0.5, 1.5, -1, 3, 0, -3.5, -5, -6.5);
        comb(p, t, FRONT, 1.2, -8.4, 4.2, 1.5, 1, 3, 0, -6.5, -5, -3.5);
        p.top(t, 0.7, row(0.6, 1, 1, 0.6), row(1.3, 1.8, 1.6, 1), row(1.7, 2.1, 1.9, 1.3), row(0.5, 0.9, 2, 1.3), row(1.7, 2.1, 1.9, 1.2), row(1.3, 1.7, 1.6, 1), row(0.6, 1, 1, 0.6));
    }

    // ---- spikes ----

    /** Short hair for spikes to stand out of: two close layers round the sides and behind. low: how far down it comes. */
    private static void shortBack(Paint p, Tone t, double low) {
        cap(p, t, 7, 12, 4);
        comb(p, t, BACK, 0.5, -7, 0, 1, 0, 1, 0, low, low + 0.5, low + 1, low + 0.5, low + 1, low + 0.5, low + 1, low);
        comb(p, t, BACK, 1, -8, -0.3, 1.5, 0, 3, 0, low - 2, low - 1.5, low - 2.5, low - 1.5, low - 2, low - 2);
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
        comb(p, t, FRONT, 0.6, -8, 0, 1, -1, 0, 0, -4, -5, -6, -6.5);
        comb(p, t, FRONT, 0.6, -8, 4, 1, 1, 0, 0, -6.5, -6, -5, -4);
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
        comb(p, t, FRONT, 0.6, -8, 0, 1, 0, 0, 0, -4.5, -5.5, -4.5, -5.5, -5, -5.5, -4.5, -5);
        comb(p, t, FRONT, 1.1, -8.2, 0.3, 1.5, 0, 4, 0, -6, -6.5, -6, -6.5, -6);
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
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 2; i++) spikes(p, t, new double[] {s * 3.9, -7.2 + i * 2.2, 2 + i, 2, 3.4, -82, s * 30, -8, 0});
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
        comb(p, t, FRONT, 0.6, -8, 0, 1, 1, 0, 0, -6, -5.5, -6, -5, -4.5, -5, -3.5, -2.5);
        comb(p, t, FRONT, 1.1, -8.3, 0.5, 1.5, 1, 3, 0, -6.8, -6.2, -5.8, -5.5, -4);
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
        comb(p, t, FRONT, 0.6, -8, 0, 1, 0, 0, 0, -3, -4.5, -5.5, -4, -5.5, -4.5, -5, -3.5);
        comb(p, t, FRONT, 1.2, -8.2, 0, 1.6, 0, 5, 0, -5, -6, -5, -6, -5);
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
        comb(p, t, BACK, 0.6, -7, 0, 1, 0, 0, 0, -0.5, 0, -0.5, 0, -0.5, 0, -0.5, 0);
        comb(p, t, BACK, 1.2, -8, -0.5, 1.5, 0, 3, 0, -3, -2.5, -3, -2.5, -3, -2.5);
        pair(p, t, 0.7, -8, 0, 1, 1, 0, 0, -1, -1.5, -1, -2, -1.5, -1, -0.5, -0.5);
        pair(p, t, 1.3, -8, -0.4, 1.5, 1, 3, 0, -3.5, -3, -3.5, -3, -3.5, -3);
        for (int i = 0; i < 3; i++) {
            double z = -3 + i * 3;
            for (int s = -1; s <= 1; s += 2) spikes(p, t, new double[] {s * 4.9, -3.4, z + 0.6, 2.5, 4, -z * 5, s * 128, 0, -34 * s});
            spikes(p, t, new double[] {-3 + i * 3, -3.4, 4.6, 2.5, 4, -132, (i - 1) * 12, 36, 0});
        }
        mound(p, t, 1.4);
        spikes(p, t, new double[] {-2.6, -9.2, 1, 2.5, 3, -18, -44}, new double[] {2.6, -9.2, 1, 2.5, 3, -18, 44}, new double[] {0, -9.6, 2.6, 2.5, 3, -48, 0}, new double[] {0.6, -9.8, -0.6, 2, 2.4, 0, 16});
        comb(p, t, FRONT, 0.9, -8, -1, 1.2, -1, 1, 0, 0);
        comb(p, t, FRONT, 0.9, -8, 7.8, 1.2, 1, 1, 0, 0);
        comb(p, t, FRONT, 0.6, -8, 0.5, 1, 0, 0, 0, -4, -5.5, -4.5, -6, -4.5, -5.5, -4);
        comb(p, t, FRONT, 1.2, -8.3, 0.3, 1.5, 0, 4, 0, -5.5, -6.5, -5.5, -6.5, -5.5);
    }

    // ---- the same ideas another way ----

    /** The two-block grown out: the curtains down to the cheekbones, tucked back over the clipped sides. */
    private static void twoBlockLong(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        clipped(p, -6.5);
        comb(p, t, BACK, 1, -8, -0.5, 1.5, 0, 1, 0, -3, -2.5, -3, -2.5, -3, -2.5);
        comb(p, t, BACK, 1.5, -7.8, 0, 2, 0, 2, 0, -4.5, -4, -4.5, -4);
        pair(p, t, 1, -8, -0.5, 1.5, 1, 1, 0, -1.5, -2.5, -4, -4, -3.5, -3);
        pair(p, t, 1.6, -7.8, 0, 2, 1, 2, 0, -3.5, -5, -5, -4.5);
        for (int s = 0; s < 2; s++) {
            comb(p, t, FRONT, 0.7, -8, s == 0 ? 5 : -1, 1, s == 0 ? 1 : -1, 0, 0, s == 0 ? new double[] {-5.5, -4, -1, 0} : new double[] {0, -1, -4, -5.5});
            comb(p, t, FRONT, 1.3, -8.4, s == 0 ? 5 : 0, 1.5, s == 0 ? 1 : -1, 1, 0, s == 0 ? new double[] {-5.5, -3} : new double[] {-3, -5.5});
        }
        p.top(t, 0.9, row(0.7, 1, 1, 0.6), row(1.4, 1.8, 1.6, 1), row(1.9, 2.1, 2, 1.2), row(0.4, 0.6, 1.9, 1.2), row(1.9, 2.1, 2, 1.2), row(1.4, 1.8, 1.6, 1), row(0.7, 1, 1, 0.6));
    }

    /** Clipped sides, and the long top left to fall forward over one side of the brow. */
    private static void undercutForward(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        clipped(p, -7.5);
        scalpTop(p, t);
        comb(p, t, BACK, 0.9, -8, 0, 2, 0, 3, 0, -6, -5.5, -6, -5.5);
        comb(p, t, RIGHT, 1, -8, 0, 2, 1, 3, 0, -6, -5.5, -5, -4);
        comb(p, t, LEFT, 0.7, -8, 0, 2, 1, 1, 0, -7, -6.5, -6.5, -6);
        comb(p, t, FRONT, 0.6, -8, -1, 1, -1, 0, 0, -1.5, -2, -3, -4, -5, -5.5, -6.5);
        comb(p, t, FRONT, 1.2, -8.6, -0.8, 2, -1, 2, 0, -3, -4.5, -6);
        p.top(t, 0.6, row(1, 1.2, 1.1, 0.8), row(1.9, 2, 1.7, 1.2), row(2.4, 2.5, 2.1, 1.4), row(2.1, 2.4, 2, 1.3), row(1.2, 1.7, 1.5, 1), row(0.5, 0.7, 0.7, 0.5));
    }

    /** Close sides, the front brushed up and a little over, lower and looser than a pompadour. */
    private static void quiff(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 6, 12, 2);
        bare(p);
        blunt(p, t, BACK, 0.5, -7.8, 0, 1, 0, -2.5, -2, -1.6, -1.6, -1.6, -1.6, -2, -2.5);
        pair(p, t, 0.5, -7.8, 0, 1.6, 1, 0, 0, -4, -5, -5, -3.5, -2.5);
        p.top(t, 0.4, row(1.4, 1, 0.8, 0.6), row(2.4, 1.8, 1.2, 0.8), row(2.9, 2.1, 1.4, 0.9), row(3.2, 2.3, 1.4, 0.9), row(2.8, 2, 1.2, 0.8), row(1.8, 1.2, 0.8, 0.6));
        for (int i = 0; i < 4; i++) spikes(p, t, new double[] {-2.6 + i * 1.9, -9.3 - (i == 0 ? 0 : 0.5), -3.6, 2, 2.6 + (i % 2) * 0.6, 10, 10 + i * 5, -50, 14});
        comb(p, t, FRONT, 0.9, -9.4, 0.6, 1, 0, 0, 0, -7, -6.8, -7, -6.8, -7, -6.8, -7);
    }

    /** Clipped short all over and nothing else. */
    private static void buzzPlain(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        clipped(p, -8);
        scalpTop(p, t);
        double[][] dome = {{-4.2, -8.35, -4.2, 8.4, 0.8, 8.4}, {-3.2, -8.7, -3.2, 6.4, 0.5, 6.4}, {-4.2, -7.7, -4.2, 1.2, 1, 0.5}, {3, -7.7, -4.2, 1.2, 1, 0.5}, {-3.1, -7.7, -4.2, 6.2, 0.7, 0.4}};
        for (double[] q : dome) clip(p, p.box(Limb.HEAD, q[0], q[1], q[2], q[3], q[4], q[5]));
    }

    /** Rough layers on top and a stub of a tail at the nape. */
    private static void wolfTailShort(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 10, 15, 4);
        comb(p, t, BACK, 0.5, -6, 0, 1, 0, 0, 0, -1.5, -1, -0.5, -0.5, -0.5, -0.5, -1, -1.5);
        comb(p, t, BACK, 1.1, -8, -0.5, 1.5, 0, 4, 0, -4, -3, -4, -3, -3.5, -4.5);
        tie(p, 0, -2, 5.3, 3, 2.8, 1, 0x2B2C33);
        spikes(p, t, new double[] {0, -2.2, 6.2, 2, 3, -122, 0, -24, 0}, new double[] {-0.5, -2.1, 6.2, 1.5, 2.6, -118, -28, -24, 0}, new double[] {0.5, -2.1, 6.2, 1.5, 2.7, -118, 26, -24, 0});
        pair(p, t, 0.7, -7, -0.5, 1.5, 1, 2, 0, -1, -3, -4, -3.5, -2, -1.5);
        pair(p, t, 1.2, -8, -0.5, 1.5, 1, 4, 0, -3.5, -4.5, -5, -4.5, -5, -4);
        comb(p, t, FRONT, 0.8, -8, -1, 1, 0, 1, 0.1, 0, -2);
        comb(p, t, FRONT, 0.8, -8, 7, 1, 0, 1, 0.1, -1.5, 0.5);
        comb(p, t, FRONT, 0.6, -8, 1, 1, 1, 0, 0, -5.5, -5, -5.5, -4.5, -4, -3.5);
        comb(p, t, FRONT, 1.2, -8.2, 0, 1.5, 1, 2, 0, -6.5, -6, -5.5, -5, -4);
        p.top(t, 0.6, row(0.5, 0.9, 1, 0.6), row(1.1, 1.7, 1.5, 1), row(1.3, 2, 1.8, 1.2), row(1.3, 2, 1.8, 1.2), row(1.1, 1.6, 1.5, 1), row(0.5, 0.9, 0.9, 0.5));
        spikes(p, t, new double[] {0.8, -8.8, 2, 2.5, 3.4, -56, 14});
    }

    /** A hair slide on the left side: two bars. Not hair. */
    private static void slide(Paint p, double x, double y, double z, int rgb) {
        for (int i = 0; i < 2; i++) p.box(Limb.HEAD, x, y + i * 1.1, z, 0.4, 0.6, 2).cloth(rgb, 0);
    }

    /** Tied loosely at the nape, a long curtain of a fringe left out each side. */
    private static void lowTail(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 10, 14, 2);
        slick(p, t, -0.2, -0.9);
        comb(p, t, BACK, 1, -8, -0.2, 1.4, 0, 0, 0, -4.5, -3.5, -2.5, -2.5, -3.5, -4.5);
        pair(p, t, 0.9, -8, -0.3, 1.5, 1, 0, 0, -3, -4.5, -5, -4.5, -4);
        tie(p, 0, -1.4, 5.4, 2.6, 2.2, 1, 0x6B4A5E);
        tail(p, t, 0.4, new double[] {0, 6, -2.2, 0.6, 2}, new double[] {0.1, 5.5, 0.4, 3, 2.4}, new double[] {-0.1, 5.2, 3, 6, 2.4}, new double[] {0, 5, 6, 9, 2});
        for (int s = 0; s < 2; s++) {
            comb(p, t, FRONT, 0.7, -8, s == 0 ? 4 : 0, 1, s == 0 ? 1 : -1, 0, 0, s == 0 ? new double[] {-6, -5, -3.5, -1.5} : new double[] {-1.5, -3.5, -5, -6});
            comb(p, t, FRONT, 0.9, -8, s == 0 ? 7.5 : -1, 1.5, s == 0 ? 1 : -1, 1, 0.1, 1);
            comb(p, t, FRONT, 1.3, -8.3, s == 0 ? 4.5 : 0.5, 1.5, s == 0 ? 1 : -1, 1, 0, s == 0 ? new double[] {-6, -4.5} : new double[] {-4.5, -6});
        }
        parted(p, t, 1.8);
    }

    /** Two short bunches behind the ears that flick out, a full fringe. */
    private static void shortTwins(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 10, 14, 4);
        bare(p);
        parted(p, t, 1.4);
        slick(p, t, 0, -1);
        for (int s = -1; s <= 1; s += 2) {
            tie(p, s * 5.3, -4.2, 2.2, 1, 3, 3, 0xD08A3E);
            spikes(p, t, new double[] {s * 6.2, -4.4, 2.2, 2.5, 4, 0, s * 112, 0, -22 * s}, new double[] {s * 6.1, -4, 1.7, 2.5, 3.8, 16, s * 138, 0, -26 * s}, new double[] {s * 6.1, -4, 2.7, 2.5, 3.8, -20, s * 136, 0, -26 * s});
        }
        comb(p, t, FRONT, 0.7, -8, -0.7, 1, 0, 0, 0.1, -0.5);
        comb(p, t, FRONT, 0.7, -8, 7.7, 1, 0, 0, 0.1, -0.5);
        comb(p, t, FRONT, 0.6, -8, 0.5, 1, 0, 0, 0, -4.5, -5, -4.5, -5, -4.5, -5, -4.5);
        comb(p, t, FRONT, 1, -8.3, 0.2, 1.5, 0, 1, 0, -6, -5.6, -6.2, -5.6, -6);
    }

    /** Long and loose, the top of it wound into a small bun on the crown. */
    private static void halfUpBun(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 2);
        comb(p, t, BACK, 0.4, -5, -0.5, 1, 0, 0, 0.25, 5, 6, 5.5, 6.5, 6, 6.5, 5.5, 6, 5);
        comb(p, t, BACK, 0.9, -7, 0, 1.33, 0, 1, 0.2, 2.5, 4, 3, 4, 3.5, 2.5);
        pair(p, t, 0.6, -7.5, 0, 1, 1, 0, 0, 0, -0.5, -1, -0.5, -1, -0.5, 0, 0);
        pair(p, t, 1, -8, 0, 2, 1, 0, 0, -4.5, -5, -4.5, -5);
        p.top(t, 0.5, row(0.6, 0.9, 1, 0.7), row(0.9, 1.4, 1.7, 1.2), row(1, 1.7, 2.2, 1.6), row(1, 1.7, 2.2, 1.6), row(0.9, 1.4, 1.7, 1.2), row(0.6, 0.9, 1, 0.7));
        tie(p, 0, -10.2, 1.8, 2.6, 0.9, 2.6, 0x3E5A78);
        bun(p, t, 0, -11.8, 1.8, 2);
        for (int s = 0; s < 2; s++) {
            comb(p, t, FRONT, 0.8, -8, s == 0 ? 7 : -1, 1, s == 0 ? 1 : -1, 0, 0.15, s == 0 ? new double[] {0, 3} : new double[] {3, 0});
            comb(p, t, FRONT, 0.6, -8, s == 0 ? 4.5 : 0.5, 1, s == 0 ? 1 : -1, 0, 0, s == 0 ? new double[] {-6, -5, -3.5} : new double[] {-3.5, -5, -6});
        }
    }

    /** A low mohawk anyone could wear to school: short sides, the middle brushed up in a ridge. */
    private static void softMohawk(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 7, 12, 3);
        bare(p);
        pair(p, t, 0.5, -8, 0, 1, 1, 0, 0, -4, -5, -5.5, -5, -4.5, -3.5, -2.5, -2.5);
        comb(p, t, BACK, 0.5, -8, 0, 1, 0, 0, 0, -2.5, -2, -1.5, -1, -1, -1.5, -2, -2.5);
        p.top(t, 0.4, row(0.6, 0.7, 0.7, 0.6), row(1, 1.1, 1.1, 1), row(1.8, 2, 1.9, 1.6), row(1.8, 2, 1.9, 1.6), row(1, 1.1, 1.1, 1), row(0.6, 0.7, 0.7, 0.6));
        for (int j = 0; j < 5; j++) for (int s = -1; s <= 1; s += 2) spikes(p, t, new double[] {s * 0.8 + (j % 2) * 0.3, -9.4, -3.6 + j * 1.9, 2, 2.6 + (j + s) % 2 * 0.5 - j * 0.15, 30 - j * 17, s * -8, 0, 0});
        for (int i = 0; i < 2; i++) spikes(p, t, new double[] {0, -7 + i * 2.2, 4.2, 2.5, 2.2, -84 - i * 14, 0});
        comb(p, t, FRONT, 0.6, -8, 0, 1, 0, 0, 0, -6.5, -6, -6.5, -6, -5.5, -6, -6.5, -6.5);
    }

    /** Close cropped all over, just long enough on top to stand in small even points. */
    private static void closeSpikes(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 7, 12, 3);
        bare(p);
        pair(p, t, 0.4, -8, 0, 1, 0, 0, 0, -4, -5.5, -5, -5.5, -5, -3.5, -2.5, -2.5);
        comb(p, t, BACK, 0.4, -8, 0, 1, 0, 0, 0, -2.5, -2, -2.5, -2, -2.5, -2, -2.5, -2);
        p.top(t, 0.2, row(0.6, 0.7, 0.7, 0.6), row(0.9, 1, 1, 0.9), row(0.9, 1, 1, 0.9), row(0.6, 0.7, 0.7, 0.6));
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) spikes(p, t, new double[] {-3.3 + i * 2.2, -8.7, -3.3 + j * 2.2, 2, 2, 20 - j * 13, -12 + i * 8});
        for (int i = 0; i < 4; i++) spikes(p, t, new double[] {-3 + i * 2, -7.9, -4, 2, 2.3, 58, (i - 1.5) * 8, -36, 0});
    }

    // ---- close and sleek ----

    /** Hair that falls close: square columns hardly off the head, no two beside each other at the same depth, each cut to its own length (99: a gap). */
    private static void fall(Paint p, Tone t, int face, double out, double top, double u, double w, double hang, double... ends) {
        double[] deep = {0, 0.2, 0.08, 0.26, 0.04, 0.16};
        out += 0.04 + face * 0.01;
        double end = clear(u + w * ends.length);
        u = clear(u);
        w = (end - u) / ends.length;
        for (int i = 0; i < ends.length; i++) if (ends[i] < 90) {
            double o = out + deep[i % 6];
            if (Math.abs(o - 0.5) < 0.03) o = 0.54; // (not level with the layer off the head: they'd flicker)
            p.strands(p.on(face, u + i * w, top, w, ends[i] - top, 0, o), t, top, Math.max(ends[i], top + 3), i * 3 + face * 11)
                .about(face == RIGHT ? -3.5f : face == LEFT ? 3.5f : 0, (float) top, face == FRONT ? -3.5f : face == BACK ? 3.5f : 0).hang((float) hang);
        }
    }

    /** The same down both sides of the head, its ends from the face back. */
    private static void falls(Paint p, Tone t, double out, double top, double u, double w, double... ends) {
        double[] other = new double[ends.length];
        for (int i = 0; i < ends.length; i++) other[i] = ends[ends.length - 1 - i];
        fall(p, t, LEFT, out, top, u, w, 0, ends);
        fall(p, t, RIGHT, out, top, 8 - u - w * ends.length, w, 0, other);
    }

    /** A low crown that follows the head, parted in the middle (side 0) or over the left eye (1). */
    private static void lowCrown(Paint p, Tone t, int side) {
        double[] edge = {0.45, 0.6, 0.55, 0.45}, in = {0.65, 0.85, 0.8, 0.6}, top = {0.8, 1, 0.95, 0.7}, gap = {0.22, 0.22, 0.25, 0.6};
        if (side == 0) p.top(t, 0.28, edge, in, top, gap, top, in, edge);
        else p.top(t, 0.28, edge, in, top, top, in, gap, edge);
    }

    /** A braid, no thicker than a finger or two: a thin core, and links that step to one side and the other in two close tones, narrower towards the end. */
    private static void braid(Paint p, Tone t, double x0, double y0, double z0, double x1, double y1, double z1, double w) {
        int n = (int) Math.round((y1 - y0) / 0.95);
        double h = (y1 - y0) / n;
        for (int i = 0; i < n; i++) {
            double k = (i + 0.5) / n, g = w * (1 - 0.35 * k), s = i % 2 == 0 ? -1 : 1, x = x0 + (x1 - x0) * k, y = y0 + i * h, z = z0 + (z1 - z0) * k;
            Box a = p.box(Limb.HEAD, x - g / 2, y, z - g * 0.36, g, h, g * 0.72), b = p.box(Limb.HEAD, x + s * g * 0.17 - g * 0.36, y - 0.15, z - g / 2, g * 0.72, h - 0.1, g);
            link(a, mix(t.root(), t.deep(), 0.3f), t);
            link(b, mix(t.root(), i % 2 == 0 ? t.sheen() : t.deep(), 0.12f), t);
        }
    }

    private static void link(Box b, int rgb, Tone t) {
        for (int f = 0; f < 6; f++) b.rect(f, 0, 0, b.across(f) - 1, b.down(f) - 1, f == BOTTOM ? mix(rgb, t.deep(), 0.5f) : rgb);
        b.hair = true;
    }

    /** What's left below the tie at the end of a braid. */
    private static void brush(Paint p, Tone t, double x, double y, double z) {
        p.strands(p.box(Limb.HEAD, x - 0.45, y, z - 0.4, 0.5, 1.3, 0.8), t, y - 2, y + 2, 1);
        p.strands(p.box(Limb.HEAD, x, y, z - 0.35, 0.5, 1.8, 0.7), t, y - 2, y + 2, 2);
    }

    /** Small curls over one side of the head (or its top: u across, y from front to back): little blocks of uneven size, some standing further out than others. */
    private static void curls(Paint p, Tone t, int face, double out, double u0, double u1, double y0, double y1) {
        int rows = (int) Math.round((y1 - y0) / 1.25), cols = (int) Math.round((u1 - u0) / 1.25);
        for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
            int h = ((i + 3) * 0x45D9F3B ^ (j + 5) * 0x119DE1F3 ^ (face + 2) * 0x2F1B3D57) >>> 7;
            double w = 1.25 + (h & 3) * 0.13, u = u0 + i * (u1 - u0) / cols + (j % 2) * 0.35 + (h >> 2 & 1) * 0.2 - w * 0.1, y = y0 + (j + 0.5 * (i % 2)) * (y1 - y0) / rows + (h >> 3 & 1) * 0.2;
            double o = out + (h >> 4 & 3) * 0.27 + (i * 5 + j * 3) % 16 * 0.013;
            if (face != TOP && Math.abs(o - 0.5) < 0.03) o = 0.54;
            if (face != TOP && j == rows - 1 && (h >> 6 & 1) == 0) continue; // (the hem goes in and out)
            Box b;
            if (face == TOP) {
                double far = Math.max(Math.abs(u + w / 2), Math.abs(y + w / 2));
                o -= far > 3.6 ? 0.7 : far > 2.4 ? 0.2 : 0;
                b = p.box(Limb.HEAD, u, -8 - o, y, w, o + 0.2, w);
            } else b = p.on(face, u, y, w, w + 0.1, 0, o);
            float lit = (h >> 10 & 3) * 0.1f;
            for (int f = 0; f < 6; f++) for (int r = 0; r < b.down(f); r++) for (int c = 0; c < b.across(f); c++)
                b.px(f, c, r, f == BOTTOM ? mix(t.root(), t.deep(), 0.5f) : r < 2 || f == TOP ? mix(t.root(), t.sheen(), 0.04f + lit) : mix(t.root(), t.deep(), 0.34f - lit));
            b.hair = true;
        }
    }

    /** One ringlet: small blocks stepping from side to side on the way down, thin at the end. */
    private static void ringlet(Paint p, Tone t, int face, double out, double u, double top, double end, double hang) {
        int n = (int) Math.round((end - top) / 1.05);
        for (int i = 0; i < n; i++) {
            double way = i % 2 == 0 ? 0.18 : -0.18, w = i == n - 1 ? 0.8 : 1.15;
            Box b = p.on(face, u - w / 2 + way, top + i * (end - top) / n, w, (end - top) / n + 0.05, Math.max(-0.2, out - 0.9), out + (i % 2) * 0.22);
            link(b, mix(t.root(), i % 2 == 0 ? t.deep() : t.sheen(), 0.16f), t);
            b.about(0, (float) top, face == BACK ? 3.5f : face == FRONT ? -3.5f : 0).hang((float) hang);
        }
    }

    /** Spikes as the others, but each nearly one tone from its root to its point: big clean wedges. */
    private static void wedges(Paint p, Tone t, double[]... all) {
        for (int i = 0; i < all.length; i++) {
            int c = mix(t.root(), i % 2 == 0 ? t.sheen() : t.deep(), 0.12f); // (so that two side by side are told apart)
            spikes(p, new Tone(c, mix(c, t.tip(), 0.5f), mix(c, t.sheen(), 0.3f), mix(c, t.deep(), 0.6f)), all[i]);
        }
    }

    /** Long and dead straight, close to the head: a fringe cut level, a lock cut at the jaw each side, the rest down to the small of the back. */
    private static void hime(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 3);
        fall(p, t, BACK, 0.35, -7.9, -0.5, 1, 0.2, 7.5, 8.5, 9, 8.5, 9, 9, 8.5, 9, 7.5);
        fall(p, t, BACK, 0.62, -7.6, 1.2, 1, 0.2, 4, 99, 6, 99, 99, 5);
        falls(p, t, 0.38, -7.9, 0, 1, 0, 0, -0.5, 99, -1.2, -0.8, -1.2, -0.8);
        for (int s = 0; s < 2; s++) fall(p, t, FRONT, 0.45, -7.9, s == 0 ? 7.5 : -0.5, 1, 0, 0);
        fall(p, t, FRONT, 0.32, -7.9, 0.5, 1, 0, -5, -4.9, -5, -5.4, -5, -4.9, -5);
        lowCrown(p, t, 0);
    }

    /** The hime cut cropped at the collar. */
    private static void himeShort(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 3);
        fall(p, t, BACK, 0.35, -7.9, -0.5, 1, 0.05, 1, 1.5, 1.2, 1.5, 1.5, 1.2, 1.5, 1.5, 1);
        fall(p, t, BACK, 0.62, -7.6, 1.5, 1, 0, -1, 99, 99, -0.5);
        falls(p, t, 0.38, -7.9, 0, 1, -1.6, -1.8, 99, 0, -0.3, 0, 0.3, 0.3);
        for (int s = 0; s < 2; s++) fall(p, t, FRONT, 0.45, -7.9, s == 0 ? 7.5 : -0.5, 1, 0, -1.6);
        fall(p, t, FRONT, 0.32, -7.9, 0.5, 1, 0, -4.9, -5, -4.9, -5, -5.4, -5, -4.9);
        lowCrown(p, t, 1);
        slide(p, 4.6, -6.9, -2.6, 0xD8D2C4); // (over the ear)
    }

    /** To the jaw, close, the hem stepped and a little fuller than the rest; a light fringe swept from a side parting. */
    private static void bob(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 15, 3);
        fall(p, t, BACK, 0.38, -7.9, -0.5, 1, 0, -0.6, -0.2, -0.4, 0, -0.3, -0.1, -0.4, 0, -0.6);
        fall(p, t, BACK, 0.64, -7.4, 0.6, 1, 0, -1.6, 99, -1, 99, 99, -1.4);
        falls(p, t, 0.38, -7.9, 0, 1, 0.3, 0, 0.2, -0.3, 0, -0.4, -0.2, -0.5);
        falls(p, t, 0.64, -7.4, 1.4, 1, -1, 99, 99, -1.6);
        for (int s = 0; s < 2; s++) fall(p, t, FRONT, 0.45, -7.9, s == 0 ? 7.4 : -0.5, 1.1, 0, s == 0 ? 0.3 : 0);
        fall(p, t, FRONT, 0.35, -7.9, 0.6, 1, 0, -3.9, -4.7, -5, -5.4, -5.9, -5.9, -5);
        lowCrown(p, t, 1);
    }

    /** Close and straight off a centre parting, the brow bare, longer in front than behind. */
    private static void partedBob(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 14, 2);
        fall(p, t, BACK, 0.38, -7.9, -0.5, 1, 0, -1.4, -1.6, -1.8, -1.6, -2, -1.7, -1.8, -1.6, -1.4);
        fall(p, t, BACK, 0.64, -7.4, 1.4, 1, 0, -3, 99, -2.6, 99, -3);
        falls(p, t, 0.38, -7.9, 0, 1, 1, 0.5, 0.1, 99, -0.4, -0.8, -1, -1.3);
        falls(p, t, 0.64, -7.4, 1.4, 1, -1, 99, 99, -2);
        for (int s = 0; s < 2; s++) {
            fall(p, t, FRONT, 0.45, -7.9, s == 0 ? 7.4 : -0.5, 1.1, 0, 1.2);
            fall(p, t, FRONT, 0.36, -7.9, s == 0 ? 5.4 : 0.6, 1, 0, s == 0 ? new double[] {-6.6, -5.2} : new double[] {-5.2, -6.6});
        }
        lowCrown(p, t, 0);
    }

    /** Parted in the middle and straight all the way down, before the shoulders and behind; the brow bare. */
    private static void longStraight(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 2);
        fall(p, t, BACK, 0.35, -7.9, -0.5, 1, 0.2, 8, 9.5, 10, 9.5, 10.5, 10, 9.5, 10, 8.5);
        fall(p, t, BACK, 0.62, -7.5, 0.8, 1, 0.2, 5, 99, 99, 7.5, 99, 6);
        falls(p, t, 0.38, -7.9, 0, 1, 0.5, 0, -0.5, 99, -0.8, -0.4, 0, 0);
        for (int s = 0; s < 2; s++) {
            fall(p, t, FRONT, 0.42, -7.9, s == 0 ? 7.1 : -0.6, 0.75, 0.15, s == 0 ? new double[] {4.5, 6.5} : new double[] {6, 5});
            fall(p, t, FRONT, 0.34, -7.9, s == 0 ? 5.1 : 0.9, 1, 0, s == 0 ? new double[] {-6.8, -5.4} : new double[] {-5.4, -6.8});
        }
        lowCrown(p, t, 0);
    }

    /** Parted to one side, straight to the cheek and then in loose waves, before the shoulders and down the back. */
    private static void longWaves(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 2);
        fall(p, t, BACK, 0.35, -7.9, -0.3, 1.08, 0, -3.5, -4, -3.2, -3.8, -3.4, -4, -3.2, -3.8);
        double[] a = {5, 7.5, 6, 8, 6.5, 5.5};
        for (int i = 0; i < 6; i++) ripple(p, t, BACK, 0.4, -0.7 + i * 1.56, 1.7, 1.5, 0.2, 0.2, -4.2, a[i]);
        for (int i = 0; i < 2; i++) ripple(p, t, BACK, 0.75, 1.2 + i * 4, 1.3, 1.5, 0.35, 0.2, -5, 3.5 + i);
        falls(p, t, 0.38, -7.9, 0, 1, -3.5, -4, -3.2, -3.8, -3, -3.6, -3.2, -3.8);
        for (int f : new int[] {LEFT, RIGHT}) for (int i = 0; i < 4; i++) ripple(p, t, f, 0.42, 0.1 + i * 2, 1.7, 1.5, 0.25, 0, -4.2, -0.2 - (i % 2) * 0.8);
        ripple(p, t, FRONT, 0.45, 7, 1.3, 1.5, 0.3, 0.15, -7.9, 5.5);
        ripple(p, t, FRONT, 0.45, -0.6, 1.3, 1.5, 0.3, 0.15, -7.9, 4.5);
        fall(p, t, FRONT, 0.36, -7.9, 0.7, 1, 0, -4.2, -5.3, -6, -6.6, 99, -6.4);
        lowCrown(p, t, 1);
    }

    /** Neat: cut close behind and at the sides, combed across from the parting and a little up off the brow. */
    private static void sidePart(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 7, 12, 2);
        bare(p);
        fall(p, t, BACK, 0.32, -7.9, 0, 1, 0, -2.6, -2, -2.3, -1.8, -2.1, -1.8, -2.4, -2.6);
        fall(p, t, BACK, 0.55, -7.6, 1, 1.5, 0, -4.5, 99, -4, -4.8);
        falls(p, t, 0.32, -7.9, 0, 1, -3, -4.4, -4.9, -4.6, -4.9, -3.6, -3, -2.6);
        fall(p, t, RIGHT, 0.55, -7.9, 1, 1.5, 0, -5, -5.6, 99, -5.5);
        // combed across: three steps down from the parting to the other side, row behind row
        double[] up = {1.3, 1.05, 0.95, 0.9, 0.7};
        for (int j = 0; j < 5; j++) {
            double z = -4.5 + j * 1.78, o = (j % 2) * 0.12;
            double[][] q = {{-0.5, 2.3, up[j] + 0.15}, {-2.6, 2.1, up[j]}, {-4.4 - o, 1.8, up[j] * 0.65}};
            for (double[] b : q) p.strands(p.box(Limb.HEAD, b[0], -8 - b[2] - o, z, b[1], b[2] + o + 0.3, 1.8), t, -9.2, -5, j * 3 + (int) (b[0] + 6));
            p.strands(p.box(Limb.HEAD, 2.2, -8.5 - o, z, 2.2, 0.8, 1.8), t, -9, -5, j + 2);
        }
        fall(p, t, FRONT, 0.5, -8.9, -0.4, 1.2, 0, -5.9, -6.7, -7, -7.2, -7.3);
        fall(p, t, FRONT, 0.3, -8.3, 6.2, 1, 0, -7.1, -6.8);
    }

    /** Combed straight back and flat, close all round, its ends just over the collar. */
    private static void slickBack(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 2);
        bare(p);
        for (int s = 0; s < 2; s++) for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) { // bars back along the sides, above the ear and behind it
            double from = i < 3 ? -0.3 : 4.8, w = (8.3 - from) / 3, u = from + j * w, y = -7.9 + i * 1.3 + j * 0.2;
            p.strands(p.on(s == 0 ? LEFT : RIGHT, s == 0 ? u : 8 - u - w, y, w, 1.4, -0.2, 0.34 + (i + j) % 2 * 0.14), t, -7.4, -2, i + j * 2);
        }
        for (int i = 0; i < 6; i++) for (int j = 0; j < 3; j++) { // and over the crown, with the comb's lines left in it
            double side = i == 0 || i == 5 ? 0.3 : 0, h = new double[] {0.95, 0.85, 0.65}[j] - side + (i % 2) * 0.2;
            p.strands(p.box(Limb.HEAD, -4.38 + i * 1.46, -8 - h, -4.4 + j * 3, 1.46, h + 0.3, 3.01), t, -9, -5, i);
        }
        fall(p, t, BACK, 0.38, -7.9, -0.3, 1.075, 0, -0.5, 0, 0.4, 0.1, 0.5, 0.1, 0.4, -0.3);
        fall(p, t, BACK, 0.62, -7.4, 1.2, 1, 0, -2.5, 99, 99, -1.8, 99, -2.8);
    }

    /** Clipped sides, and small curls on top that stay inside the line of the head, a few let down on the brow. */
    private static void curlyFade(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        clipped(p, -7.8);
        scalpTop(p, t);
        curls(p, t, TOP, 1.15, -4, 3.7, -4.1, 3.7);
        curls(p, t, FRONT, 0.45, 0.2, 7.4, -8.1, -6);
    }

    /** A soft mop of small curls, wider than it's high, over the brow and the ears. */
    private static void curlyMop(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 10, 13, 5);
        curls(p, t, BACK, 0.75, -0.6, 8, -8.2, -1.2);
        curls(p, t, LEFT, 0.75, -0.3, 7.6, -8.2, -2.6);
        curls(p, t, RIGHT, 0.75, 0, 7.9, -8.2, -2.6);
        curls(p, t, FRONT, 0.6, -0.6, 8, -8.2, -5);
        curls(p, t, TOP, 1.6, -4.4, 4.1, -4.3, 4.1);
    }

    /** Small curls to the jaw, parted to one side, its edge uneven. */
    private static void curlyBob(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 15, 3);
        for (int f : new int[] {BACK, LEFT, RIGHT}) {
            curls(p, t, f, 0.5, -0.2, 7.9, -8.1, -4.2);
            for (int i = 0; i < 7; i++) ringlet(p, t, f, 0.75 + (i % 2) * 0.3, 0.1 + i * 1.3, -4.4, 0.2 - (i * 5 % 3) * 0.6, 0);
        }
        for (int s = 0; s < 2; s++) ringlet(p, t, FRONT, 0.55, s == 0 ? 7.8 : 0.2, -7.4, s == 0 ? -0.4 : 0.2, 0);
        curls(p, t, FRONT, 0.5, 0.4, 4.2, -8.1, -5.5);
        curls(p, t, FRONT, 0.5, 5, 7.6, -8.1, -6.8);
        curls(p, t, TOP, 1.2, -4.2, 3.9, -4.2, 3.9);
    }

    /** Ringlets down past the shoulder blades, every one its own length, small curls over the crown. */
    private static void longCurls(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 12, 16, 3);
        double[] a = {2.5, 5, 3.6, 6, 4.4, 5.4, 2.8};
        for (int i = 0; i < 7; i++) ringlet(p, t, BACK, 0.6 + (i % 2) * 0.35, 0.1 + i * 1.3, -5, a[i], 0.2);
        for (int i = 0; i < 3; i++) ringlet(p, t, BACK, 1.25, 1.6 + i * 2.5, -4.2, 1 + (i % 2) * 1.5, 0.15);
        curls(p, t, BACK, 0.5, -0.2, 7.9, -8.1, -4.6);
        for (int f : new int[] {LEFT, RIGHT}) {
            curls(p, t, f, 0.5, -0.2, 7.9, -8.1, -5.4);
            for (int i = 0; i < 6; i++) ringlet(p, t, f, 0.7 + (i % 2) * 0.35, 0.3 + i * 1.5, -5.6, -0.2 - (i * 5 % 3) * 0.7, 0);
        }
        for (int s = 0; s < 2; s++) {
            ringlet(p, t, FRONT, 0.55, s == 0 ? 7.9 : 0.1, -7.4, s == 0 ? 3.4 : 2.4, 0.15);
            ringlet(p, t, FRONT, 0.9, s == 0 ? 8.7 : -0.7, -5.6, s == 0 ? 1 : 2, 0.1);
        }
        curls(p, t, FRONT, 0.5, 0.5, 7.5, -8.1, -6.2);
        curls(p, t, TOP, 1.3, -4.2, 3.9, -4.2, 3.9);
    }

    /** Swept from a side parting into one slim braid over the shoulder. */
    private static void sideBraid(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 14, 2);
        fall(p, t, BACK, 0.38, -7.9, -0.4, 1.1, 0, -0.5, -0.7, -0.9, -1.2, -1.4, -1.7, -2, -2.3);
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) // drawn round behind, stepping down towards the braid
            p.strands(p.on(BACK, 5.6 - j * 2.7, -5.6 + i * 1.4 + j * 0.5, 2.7, 1, 0.3, 0.72 + (i + j) % 2 * 0.14), t, -7.6, 0, i * 2 + j);
        fall(p, t, RIGHT, 0.36, -7.9, 0, 1, 0, -2, -2.3, -3, -3.6, -4, -3.4, -2.6, -2);
        fall(p, t, LEFT, 0.36, -7.9, 0, 1, 0, -2.4, -2, -1.8, -1.6, -1.4, -1.2, -1, -0.8);
        for (int i = 0; i < 3; i++) p.strands(p.box(Limb.HEAD, 4, -2.2 + i * 0.35, 1.4 - i * 2, 1 + i * 0.1, 1.3, 2.1), t, -4, 1, i);
        p.strands(p.box(Limb.HEAD, 3.9, -1.3, -4.3, 1.3, 1.4, 1.9), t, -4, 1, 4);
        int since = p.boxes.size();
        braid(p, t, 4.4, 0, -4.1, 3.9, 7.5, -4.3, 1.45);
        tie(p, 3.9, 7.8, -4.3, 1, 0.7, 1, 0xC4A468);
        brush(p, t, 3.9, 8.1, -4.3);
        for (Box b : p.boxes.subList(since, p.boxes.size())) b.hang(0); // (it lies on the shoulder)
        fall(p, t, FRONT, 0.36, -7.9, 2.5, 1, 0, 99, -6.7, -6.2, -5.4, -4.4);
        fall(p, t, FRONT, 0.45, -7.9, -0.5, 1, 0.1, -0.5, -5.2);
        fall(p, t, FRONT, 0.45, -7.9, 7.5, 1, 0, -1.5);
        p.top(t, 0.28, row(0.45, 0.6, 0.55, 0.45), row(0.65, 0.8, 0.8, 0.6), row(0.22, 0.25, 0.9, 0.7), row(0.9, 1, 0.95, 0.7), row(0.8, 0.95, 0.9, 0.65), row(0.45, 0.6, 0.6, 0.45));
    }

    /** One slim braid laid round the head like a band, the hair close under it, a few wisps let go. */
    private static void crownBraid(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 2);
        bare(p);
        fall(p, t, BACK, 0.3, -7.9, 0, 1, 0, -1.6, -1.2, -1.4, -1, -1.2, -1, -1.4, -1.6);
        falls(p, t, 0.3, -7.9, 0, 1, -4.6, -4.9, -4.9, -4.9, -4.4, -2.6, -2, -1.6);
        fall(p, t, FRONT, 0.25, -7.9, 0, 1, 0, -6.2, -6.5, -6.7, -6.9, -6.9, -6.7, -6.5, -6.2);
        p.top(t, 0.1, row(0.5, 0.65, 0.65, 0.5), row(0.7, 0.9, 0.9, 0.7), row(0.7, 0.95, 1, 0.75), row(0.7, 0.9, 0.9, 0.7), row(0.5, 0.65, 0.65, 0.5));
        for (int f : ROUND) for (int i = 0; i < 8; i++) {
            double way = i % 2 == 0 ? 0.16 : -0.16;
            link(p.on(f, -0.4 + i * 1.1, -8.05 + way, 1.1, 1.1, 0, 0.8 + way + f * 0.01), mix(t.root(), i % 2 == 0 ? t.sheen() : t.deep(), 0.16f), t);
        }
        fall(p, t, FRONT, 0.34, -6.9, -0.4, 0.9, 0.1, 0);
        fall(p, t, FRONT, 0.34, -6.9, 7.5, 0.9, 0.1, -0.8);
        fall(p, t, FRONT, 0.34, -6.9, 1.2, 0.8, 0, -4.9);
        fall(p, t, BACK, 0.34, -2, 2, 0.8, 0.1, 0.8, 99, 99, 0.3);
    }

    /** Swept up close and tied high, one slim braid down the middle of the back. */
    private static void braidedTail(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 8, 14, 2);
        bare(p);
        for (int s = 0; s < 2; s++) for (int i = 0; i < 5; i++) for (int j = 0; j < 3; j++) {
            double from = i < 3 ? -0.3 : 4.8, w = (8.3 - from) / 3, u = from + j * w, y = -7.7 + i * 1.3 - j * 0.3;
            p.strands(p.on(s == 0 ? LEFT : RIGHT, s == 0 ? u : 8 - u - w, y, w, 1.45, -0.2, 0.34 + (i + j) % 2 * 0.14), t, -7.6, -1, i + j * 2);
        }
        fall(p, t, BACK, 0.34, -7.9, 0, 1, 0, -1.4, -1, -0.8, -1, -0.8, -1, -1, -1.4);
        p.top(t, 0.2, row(0.45, 0.6, 0.7, 0.7), row(0.65, 0.85, 1, 1.1), row(0.75, 1, 1.25, 1.5), row(0.65, 0.85, 1, 1.1), row(0.45, 0.6, 0.7, 0.7));
        p.strands(p.box(Limb.HEAD, -1, -9.6, 3.6, 2, 2, 1.5), t, -10, -7, 1);
        tie(p, 0, -8.7, 5.3, 1.9, 1.9, 0.8, 0xC4A468);
        p.strands(p.box(Limb.HEAD, -0.8, -9.5, 5.6, 1.6, 1.8, 1.1), t, -10, -6, 2);
        int since = p.boxes.size();
        braid(p, t, 0, -7.9, 6, 0, 8.5, 4.6, 1.5);
        tie(p, 0, 8.8, 4.6, 1, 0.7, 1, 0xC4A468);
        brush(p, t, 0, 9.1, 4.6);
        for (Box b : p.boxes.subList(since, p.boxes.size())) b.about(0, -8, 5).hang(0.3f);
        fall(p, t, FRONT, 0.34, -7.7, -0.4, 0.9, 0.1, -0.5);
        fall(p, t, FRONT, 0.34, -7.7, 7.5, 0.9, 0.1, -0.5);
        fall(p, t, FRONT, 0.3, -8.2, 0.5, 1, 0, -7.1, -7.3, -7.1, -7.3, -7.1, -7.3, -7.1);
    }

    /** Parted down the middle, a slim braid before each shoulder. */
    private static void twinBraids(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 14, 2);
        fall(p, t, BACK, 0.34, -7.9, 0, 1, 0, -1.2, -1, -1.4, -2, -2, -1.4, -1, -1.2);
        falls(p, t, 0.34, -7.9, 0, 1, -2.8, -2.6, -2.3, -2, -1.8, -1.6, -1.4, -1.2);
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 3; i++) p.strands(p.box(Limb.HEAD, s < 0 ? -5 : 4, -2.4 + i * 0.4, 1.4 - i * 2, 1, 1.2, 2.1), t, -4, 1, i);
            p.strands(p.box(Limb.HEAD, s < 0 ? -5.1 : 3.9, -1.3, -4.3, 1.2, 1.4, 1.9), t, -4, 1, 4);
            int since = p.boxes.size();
            braid(p, t, s * 4.5, 0, -4.1, s * 4, 6.6, -4.3, 1.3);
            tie(p, s * 4, 6.9, -4.3, 1, 0.7, 1, 0x8C3B3B);
            brush(p, t, s * 4, 7.2, -4.3);
            for (Box b : p.boxes.subList(since, p.boxes.size())) b.hang(0);
            fall(p, t, FRONT, 0.4, -7.9, s < 0 ? -0.5 : 7.5, 1, 0, -1.6);
            fall(p, t, FRONT, 0.34, -7.9, s < 0 ? 0.5 : 5.5, 1, 0, s < 0 ? new double[] {-5.2, -6.6} : new double[] {-6.6, -5.2});
        }
        lowCrown(p, t, 0);
    }

    // ---- spikes in big clean wedges ----

    /** A star of a few big spikes, and a mane of three long ones down the back. */
    private static void wildLong(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 16, 4);
        fall(p, t, BACK, 0.45, -7.9, -0.3, 1.08, 0, -0.5, 0, 0.3, 0, 0.3, 0, 0.3, -0.5);
        falls(p, t, 0.45, -7.9, 0, 1, -2, -3.4, -4, -3.6, -3, -2, -1, -0.5);
        mound(p, t, 1);
        for (int s = -1; s <= 1; s += 2) wedges(p, t, new double[] {s * 2.6, -7.8, -1, 3.5, 6.4, 4, s * 42, 0, 10 * s}, new double[] {s * 2.8, -5.4, 1.4, 3.5, 6.6, -14, s * 88, 0, 10 * s});
        wedges(p, t, new double[] {0, -8, -1.4, 3.5, 6.6, 12, -4, 0, 12}, new double[] {0, -7.8, 1.8, 4, 6.4, -42, 4, 0, 0});
        int since = p.boxes.size();
        wedges(p, t, new double[] {-2.6, -4.2, 3, 2.5, 9.5, -160, 8, -12, 0}, new double[] {0, -5, 3.4, 3, 12.5, -156, 0, -16, 0}, new double[] {2.6, -3.6, 3, 2.5, 9.5, -160, -8, -12, 0});
        for (Box b : p.boxes.subList(since, p.boxes.size())) b.hang(0);
        fall(p, t, FRONT, 0.45, -7.9, -0.5, 1, 0.1, 1.5, -3.2);
        fall(p, t, FRONT, 0.45, -7.9, 6.5, 1, 0.1, -3.4, 2);
        comb(p, t, FRONT, 0.5, -8, 1.5, 1.25, 0, 1, 0, -5.2, -4.6, -5.6, -5);
    }

    /** Tied high each side, every tail three big spikes. */
    private static void spikyTails(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 9, 14, 4);
        bare(p);
        fall(p, t, BACK, 0.36, -7.9, 0, 1, 0, -1.4, -1, -1.2, -1.8, -1.8, -1.2, -1, -1.4);
        falls(p, t, 0.36, -7.9, 0, 1, -4, -4.6, -4.8, -4.6, -3, -2, -1.6, -1.4);
        lowCrown(p, t, 0);
        for (int s = -1; s <= 1; s += 2) {
            p.strands(p.box(Limb.HEAD, s < 0 ? -5.2 : 3.6, -8.4, 0.4, 1.6, 2.4, 2.4), t, -9, -5, 2);
            tie(p, s * 5.5, -7.2, 1.6, 0.8, 2.6, 2.6, 0x2F7377);
            wedges(p, t, new double[] {s * 5.8, -7.6, 1.6, 2.5, 5.6, 0, s * 52, 0, 8 * s}, new double[] {s * 5.8, -7.2, 1.4, 2.5, 5.8, 8, s * 88, 0, 8 * s}, new double[] {s * 5.8, -6.8, 1.8, 2.5, 5, -8, s * 124, 0, 6 * s});
        }
        fall(p, t, FRONT, 0.42, -7.9, -0.5, 1, 0.1, 0);
        fall(p, t, FRONT, 0.42, -7.9, 7.5, 1, 0.1, 0);
        comb(p, t, FRONT, 0.45, -8, 0.5, 1, 0, 0, 0, -4, -5.2, -4.8, -6, -4.8, -5.2, -4);
    }

    /** Swept up from the brow, the sides and behind to one leaning peak, like a flame. */
    private static void flame(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 7, 12, 2);
        slick(p, t, 0.6, -2);
        mound(p, t, 1.4);
        wedges(p, t, new double[] {0, -8, 0.6, 5, 9, -6, -6, -12, 32}, new double[] {-1.8, -8, -1.8, 3.5, 6, 8, -10, -12, 30}, new double[] {1.9, -8, -1.6, 3.5, 6.2, 8, 12, -12, -14});
        for (int s = -1; s <= 1; s += 2) wedges(p, t, new double[] {s * 2.9, -6.6, -1.6, 3, 6, 2, s * 42, 0, -38 * s}, new double[] {s * 2.9, -6, 1.8, 3.5, 6.6, -14, s * 38, 10, -34 * s});
        wedges(p, t, new double[] {-1.7, -7, 2.8, 3, 6, -24, -8, 16, 0}, new double[] {1.6, -7, 2.8, 3, 5, -24, 10, 16, 0});
        for (int i = 0; i < 3; i++) wedges(p, t, new double[] {-2.6 + i * 2.6, -7.6, -3.4, 2.5, 4 + (i % 2) * 0.9, 24, (i - 1) * 10, -30, 10});
        comb(p, t, FRONT, 0.6, -8, 1.5, 1, -1, 1, 0, -5);
        fall(p, t, FRONT, 0.4, -7.6, -0.4, 0.9, 0, -3.5);
        fall(p, t, FRONT, 0.4, -7.6, 7.5, 0.9, 0, -3.5);
    }

    /** A few long spikes that lie back from the crown and fall down past the neck. */
    private static void longSpikes(Paint p, int root, int tip) {
        Tone t = Tone.of(root, tip);
        cap(p, t, 11, 16, 4);
        fall(p, t, BACK, 0.45, -7.9, -0.3, 1.08, 0, 0, 0.5, 0.3, 0.6, 0.3, 0.6, 0.3, 0);
        falls(p, t, 0.45, -7.9, 0, 1, -2.4, -3.2, -3.8, -3.4, -2.4, -1.4, -0.8, 0);
        mound(p, t, 1);
        int since = p.boxes.size();
        for (int i = 0; i < 4; i++) wedges(p, i % 2 == 0 ? t : new Tone(mix(t.root(), t.deep(), 0.25f), t.tip(), t.sheen(), t.deep()), new double[] {-3 + i * 2, -4.6 + (i % 2) * 1.5, 3 + (i % 2) * 0.3, 2.5, 11.5 - Math.abs(i - 1.5) - (i % 2), -160 + (i % 2) * 3, (i - 1.5) * -5, -12, 0});
        for (int s = -1; s <= 1; s += 2) wedges(p, t, new double[] {s * 3, -6.4, 0.6, 3, 7.6, -40, s * 136, 0, 16 * s});
        for (Box b : p.boxes.subList(since, p.boxes.size())) b.hang(0);
        wedges(p, t, new double[] {0.4, -8, 1, 3.5, 5.6, -58, 6, -24, 0}, new double[] {-2.2, -8, -0.4, 3, 4.4, -44, -26, -24, 0}, new double[] {2.6, -7.8, 0, 3, 4.4, -44, 34, -24, 0});
        fall(p, t, FRONT, 0.45, -7.9, -0.5, 1, 0.1, 0.5, -3.2);
        fall(p, t, FRONT, 0.45, -7.9, 6.5, 1, 0.1, -3, 1.2);
        comb(p, t, FRONT, 0.5, -8, 1.5, 1.25, 0, 1, 0, -4.8, -5.6, -5.8, -4.8);
    }
}
