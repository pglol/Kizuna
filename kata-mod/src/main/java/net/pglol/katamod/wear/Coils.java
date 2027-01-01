package net.pglol.katamod.wear;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;

/** Black hair, for boys and girls: afros, tapers and fades, waves, twists, braids, cornrows, puffs, locs. All of it in square blocks, joined up. */
final class Coils {
    private Coils() {}

    private static final int GOLD = 0xC9A24E, WOOD = 0x9A6238, IVORY = 0xE9DFC8, TEAL = 0x3F7F7C, PLUM = 0x8A4560;

    static void hang() {
        Rail.hair("locs_short_fade", "Short locs, faded", "black boys locs coily short", Coils::locsShortFade);
        Rail.hair("locs_fringe", "Locs over the brow", "black boys locs coily short", Coils::locsFringe);
        Rail.hair("locs_shoulder", "Shoulder-length locs", "black locs coily long", (p, h, t) -> locsShoulder(p, h, 0.95));
        Rail.hair("locs_shoulder_thin", "Shoulder-length locs, thin", "black locs coily long", (p, h, t) -> locsShoulder(p, h, 0.7));
        Rail.hair("locs_tied", "Long locs, tied back", "black locs coily long", Coils::locsTied);
        Rail.hair("locs_half_bun", "Locs, half up in a bun", "black locs coily long", Coils::locsHalfBun);
        Rail.hair("locs_high_top", "High-top locs", "black boys locs coily short", Coils::locsHighTop);
        Rail.hair("locs_spiky", "Spiky locs", "black locs coily short spiky", Coils::locsSpiky);
        Rail.hair("twists_short", "Two-strand twists", "black coily short", Coils::twistsShort);
        Rail.hair("twists_fade", "Twists, faded", "black boys coily short", Coils::twistsFade);
        Rail.hair("twists_spiky", "Spiky twists", "black coily short spiky", Coils::twistsSpiky);
        Rail.hair("rows_back", "Cornrows, straight back", "black braids coily short", Coils::rowsBack);
        Rail.hair("rows_braids", "Cornrows to short braids", "black braids coily", Coils::rowsBraids);
        Rail.hair("afro_medium", "Afro", "black coily short", Coils::afroMedium);
        Rail.hair("afro_big", "Big round afro", "black coily", Coils::afroBig);
        Rail.hair("flat_top", "High-top flat top", "black boys coily short", (p, h, t) -> flatTop(p, h, 4));
        Rail.hair("flat_top_low", "Low flat top", "black boys coily short", (p, h, t) -> flatTop(p, h, 2));
        Rail.hair("waves_360", "360 waves, lined up", "black boys coily short", Coils::waves);
        Rail.hair("taper_curls", "Low taper, curls on top", "black boys curly coily short", Coils::taperCurls);
        Rail.hair("burst_mohawk", "Burst fade, curly mohawk", "black boys curly coily short", Coils::burstMohawk);
        Rail.hair("sponge_curls", "Sponge curls", "black boys coily short", Coils::spongeCurls);
        Rail.hair("braids_long", "Long box braids", "black girls braids coily long", (p, h, t) -> braidsLong(p, h, 0.6));
        Rail.hair("braids_jumbo", "Long box braids, chunky", "black girls braids coily long", (p, h, t) -> braidsLong(p, h, 1));
        Rail.hair("braids_pony", "Box braids, high ponytail", "black girls braids coily long", Coils::braidsPony);
        Rail.hair("braids_buns", "Box braids, two buns", "black girls braids coily", Coils::braidsBuns);
        Rail.hair("braids_beads", "Knotless braids with beads", "black girls braids coily long", Coils::braidsBeads);
        Rail.hair("braids_bob", "Braided bob", "black girls braids coily short", Coils::braidsBob);
        Rail.hair("puffs_two", "Two afro puffs", "black girls coily", Coils::puffsTwo);
        Rail.hair("puff_high", "High puff", "black girls coily", Coils::puffHigh);
        Rail.hair("afro_side_part", "Curly afro, side part", "black girls curly coily", Coils::afroSidePart);
        Rail.hair("locs_faux_long", "Long faux locs", "black girls locs coily long", Coils::fauxLocs);
        Rail.hair("locs_butterfly", "Butterfly locs, half up", "black girls locs coily long", Coils::butterfly);
        Rail.hair("rows_long_braid", "Cornrows into a long braid", "black girls braids coily long", Coils::rowsLongBraid);
        Rail.hair("bantu_knots", "Bantu knots", "black girls coily short", Coils::bantuKnots);
        Rail.hair("silk_press_bob", "Silk-press bob", "black girls straight short", Coils::silkPress);
        Rail.hair("twist_out", "Twist-out", "black girls curly coily", Coils::twistOut);
    }

    // ---- colour ----

    /** The hair's colour in this much light: 0 deep shade, 0.5 its own, 1 the light on it. Only ever one of a dozen tones. */
    private static int tint(int c, double lit) {
        int l = ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10;
        float k = Math.round(Math.max(0, Math.min(1, lit)) * 12) / 12f;
        int own = l < 50 ? mix(c, 0x9A8FA8, 0.1f) : c; // (black hair isn't a hole: there's always some light on it)
        if (k < 0.5f) return mix(mix(mul(c, 0.5f), 0x120E18, 0.3f), own, k * 2);
        return mix(own, l < 70 ? mix(c, 0x9A8FA8, 0.58f) : mix(c, 0xFFE6C4, 0.5f), k * 2 - 1);
    }

    /** One of these, always the same one for the same i: uneven, but never noise. */
    private static double of(int i, double... from) {
        return from[Math.floorMod(i, from.length)];
    }

    // ---- the scalp ----

    /** Where hair grows on a face of the head: a hairline that turns down at the temples, round the ear, down to the nape. */
    private static boolean grows(int f, int x, int y, int nape) {
        if (f == TOP || f == BOTTOM) return f == TOP;
        if (f == FRONT) return y < 3 || (x == 0 || x == 15) && y < 6;
        if (f == BACK) return y < nape;
        int front = f == RIGHT ? 15 - x : x; // (from the face backwards)
        return y < (front < 2 ? 8 : front < 5 ? 9 : front < 10 ? 7 : nape);
    }

    /** The scalp under hair that's worn full, and a flat layer of it off the head, so that no skin shows between the blocks. */
    private static void cap(Paint p, int hair, int nape) {
        for (int f = 0; f < 5; f++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (grows(f, x, y, nape)) {
            p.px(Area.HEAD, UNDER, f, x, y, tint(hair, 0.25));
            p.px(Area.HEAD, OVER, f, x, y, tint(hair, 0.25));
        }
    }

    /** A parting down to the skin, this far across the top (-4 .. 4), from the brow back to z. */
    private static void part(Paint p, double x, double z) {
        int c = (int) Math.round(x * 2 + 8);
        for (int i = c - 1; i <= c; i++) {
            for (int y = (int) Math.round(8 - z * 2); y < 16; y++) {
                p.clear(Area.HEAD, OVER, TOP, i, y);
                p.px(Area.HEAD, UNDER, TOP, i, y, scalp(p));
            }
            for (int y = 0; y < 3; y++) {
                p.clear(Area.HEAD, OVER, FRONT, i, y);
                p.px(Area.HEAD, UNDER, FRONT, i, y, scalp(p));
            }
        }
    }

    /** The skin where it's parted: a shade deeper than the face. */
    private static int scalp(Paint p) {
        return mul(p.flesh, 0.86f);
    }

    /** A head that's braided to the scalp: skin all over, the faintest shadow of hair, a low rise on top so the crown isn't flat. */
    private static void bare(Paint p, int hair, boolean edges) {
        for (int f = 0; f < 5; f++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++)
            if (grows(f, x, y, 13)) p.px(Area.HEAD, UNDER, f, x, y, mix(scalp(p), tint(hair, 0.35), 0.1f));
        if (edges) edges(p, hair);
        p.box(Limb.HEAD, -3, -8.3, -3, 6, 0.4, 6).fill(mix(scalp(p), tint(hair, 0.35), 0.1f));
    }

    /** Laid edges: the soft little hairs swept along the hairline at the temples. */
    private static void edges(Paint p, int hair) {
        int c = tint(hair, 0.4), soft = mix(p.flesh, c, 0.55f);
        int[][] q = {{1, 3}, {2, 3}, {1, 4}, {0, 5}, {0, 6}, {3, 3}};
        for (int i = 0; i < q.length; i++) for (int m = 0; m < 2; m++) p.px(Area.HEAD, UNDER, FRONT, m == 0 ? q[i][0] : 15 - q[i][0], q[i][1], i == 1 || i > 3 ? soft : c);
    }

    /**
     * A fade: full at row `full`, cut closer row by row down to the bare skin at row `bare`, with the brow and the temples lined up sharp.
     * burst: it goes round the ear like a sun instead, and the nape keeps its hair.
     */
    private static void fade(Paint p, int hair, double full, double bare, boolean burst) {
        int c = tint(hair, 0.34);
        for (int f = 0; f < 5; f++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double k = 1;
            if (f == FRONT) {
                if (y >= 3 && !((x == 0 || x == 15) && y < 5)) continue;
            } else if (f != TOP) {
                int front = f == RIGHT ? 15 - x : f == LEFT ? x : 99;
                k = (bare - y / 2 * 2) / (bare - full);
                if (burst) k = f == BACK ? Math.abs(x - 7.5) < 4 ? 1 : (Math.abs(x - 7.5) < 6 ? 8.5 - y : 7 - y) / 5 : (Math.hypot(front - 7.5, y - 9.5) - 3.6) / 4.6;
                if (burst && f != BACK && y > 9) k = Math.min(k, (front - 11) / 5.0);
                if (f != BACK && front < 2 && y < 7) k = Math.max(k, 0.6); // (the corner of the line-up)
                if (y > 13) k = 0;
                k = Math.ceil(Math.max(0, Math.min(1, k)) * 4) / 4; // (in crisp rows, the way a clipper's guards leave them)
                if (k <= 0) continue;
            }
            p.px(Area.HEAD, UNDER, f, x, y, mix(p.flesh, c, (float) k * 0.97f));
        }
    }

    // ---- blocks ----

    private enum Kind { LOC, TWIST, BRAID, CURL }

    private interface Lit {
        /** How light a pixel is: which face, where it is on the head, and which pixel of that face. */
        double at(int f, double x, double y, double z, int i, int j);
    }

    /** A block of hair from its middle and its size, painted pixel by pixel. */
    private static Box block(Paint p, int hair, double x, double y, double z, double w, double h, double d, Lit lit) {
        if (Math.abs(x) < 0.3 && w > 3) { // (a wide one is made in two halves, so that each side can be dyed by itself)
            block(p, hair, x / 2 - w / 4, y, z, w / 2 + x, h, d, lit);
            return block(p, hair, x / 2 + w / 4, y, z, w / 2 - x, h, d, lit);
        }
        Box b = p.box(Limb.HEAD, x - w / 2, y - h / 2, z - d / 2, w, h, d);
        b.hair = true;
        for (int f = 0; f < 6; f++) {
            int n = b.across(f), m = b.down(f);
            for (int j = 0; j < m; j++) for (int i = 0; i < n; i++) {
                double u = (i + 0.5) / n - 0.5, v = (j + 0.5) / m - 0.5;
                double px = f == RIGHT ? -w / 2 : f == LEFT ? w / 2 : f == BACK ? -u * w : u * w, py = f == TOP ? -h / 2 : f == BOTTOM ? h / 2 : v * h;
                double pz = f == RIGHT ? -u * d : f == LEFT ? u * d : f == FRONT ? -d / 2 : f == BACK ? d / 2 : f == TOP ? -v * d : v * d;
                b.px(f, i, j, tint(hair, lit.at(f, x + px, y + py, z + pz, i, j)));
            }
        }
        return b;
    }

    /** Something that isn't hair: a bead, a cuff, a tie. */
    private static Box thing(Paint p, int rgb, double x, double y, double z, double w, double h, double d) {
        Box b = p.box(Limb.HEAD, x - w / 2, y - h / 2, z - d / 2, w, h, d);
        for (int f = 0; f < 6; f++) for (int j = 0; j < b.down(f); j++) for (int i = 0; i < b.across(f); i++)
            b.px(f, i, j, mul(rgb, f == TOP ? 1.12f : f == BOTTOM ? 0.65f : i == 0 && j == 0 ? 1.2f : j > 0 && j == b.down(f) - 1 ? 0.8f : i % 2 == 0 ? 0.98f : 0.9f));
        return b;
    }

    /** One loc, twist or braid: square blocks end to end along straight lines, square to the head. */
    private static final class Rope {
        final Paint p;
        final Kind kind;
        final int hair;
        final double w;
        double hang, piece, shade, end = 0.86;
        double x, y, z;
        double[] from;

        Rope(Paint p, Kind kind, int hair, double w) {
            this.p = p;
            this.kind = kind;
            this.hair = hair;
            this.w = w;
            piece = kind == Kind.LOC ? 2.5 : kind == Kind.BRAID ? 2.5 : 1.5;
        }

        /** hang: see Box.hang. */
        Rope hang(double k) { hang = k; return this; }
        /** How long each block of it is. */
        Rope piece(double k) { piece = k; return this; }
        /** How much darker it is, for one that lies under others. */
        Rope shade(double k) { shade = k; return this; }
        /** How thick its last block is against the rest. */
        Rope end(double k) { end = k; return this; }

        /** Through these places. From each to the next it runs straight along whichever way is furthest, and steps over the rest of it. */
        Rope go(double... q) {
            from = new double[] {q[0], q[1], q[2]};
            int legs = q.length / 3 - 1, way = -1, n = 0;
            double run = 0;
            for (int l = 0; l < legs; l++) {
                double[] a = {q[l * 3], q[l * 3 + 1], q[l * 3 + 2]}, b = {q[l * 3 + 3], q[l * 3 + 4], q[l * 3 + 5]};
                int axis = 0, was = way;
                for (int i = 1; i < 3; i++) if (Math.abs(b[i] - a[i]) > Math.abs(b[axis] - a[axis])) axis = i;
                way = axis;
                double s = Math.signum(b[axis] - a[axis]), start = a[axis] - (l == 0 ? 0 : was == axis ? 0.1 : w * 0.45) * s, stop = b[axis] + (l == legs - 1 ? 0 : w * 0.45) * s, len = Math.abs(stop - start);
                int blocks = Math.max(1, (int) Math.round(len / piece));
                for (int i = 0; i < blocks; i++, n++) {
                    boolean last = l == legs - 1 && i == blocks - 1;
                    double side = kind == Kind.TWIST || kind == Kind.CURL ? w * (last ? 0.84 : 0.94) : w * (last ? end : n % 2 == 0 ? 1 : 0.88), o = kind == Kind.TWIST ? w * 0.09 * (n % 2 == 0 ? 1 : -1) : kind == Kind.CURL ? w * 0.16 * (n % 2 == 0 ? 1 : -1) : 0;
                    double t0 = start + s * len * i / blocks - (i > 0 ? 0.04 * s : 0), t1 = start + s * len * (i + 1) / blocks, along = run + len * i / blocks;
                    side += p.boxes.size() % 11 * 0.007; // (no two quite in the same plane, or they'd flicker)
                    double[] c = b.clone(), size = {side, side, side};
                    c[axis] = (t0 + t1) / 2;
                    size[axis] = Math.abs(t1 - t0);
                    c[(axis + 1) % 3] += o;
                    c[(axis + 2) % 3] += kind == Kind.CURL && n % 4 > 1 ? -o : o;
                    int ax = axis;
                    boolean bent = l > 0 && i == 0 && was != axis;
                    Box x = block(p, hair, c[0], c[1], c[2], size[0], size[1], size[2], (f, px, py, pz, u, v) -> {
                        double at = (ax == 0 ? px : ax == 1 ? py : pz), r = along + Math.abs(at - t0);
                        boolean flat = ax == 0 ? f == RIGHT || f == LEFT : ax == 1 ? f >= TOP : f == FRONT || f == BACK;
                        boolean upright = ax == 1 || ax == 2 && f >= TOP;
                        int nn = Math.max(1, (int) Math.round(size[(ax + 1) % 3] * 2)), across = Math.min(nn - 1, upright ? u : v);
                        double light = (f == TOP ? 0.6 : f == BOTTOM ? 0.16 : f == FRONT ? 0.5 : 0.46) - shade;
                        if (flat) return light + (f >= TOP ? -0.06 : weave(v, upright ? u : Math.min(u, nn - 1), nn)); // (the end of it, where it turns)
                        // (the light rests where it turns over the edge of the crown)
                        if (f < TOP && py < -6.2 && py > -8) light += 0.1;
                        return light + weave((int) Math.floor(r * 2 + 0.01), across, nn) - (bent && Math.abs(at - t0) < 0.5 ? 0.06 : 0);
                    });
                    x.about((float) q[0], (float) q[1], (float) q[2]).hang((float) hang);
                }
                run += len;
            }
            x = q[legs * 3];
            y = q[legs * 3 + 1];
            z = q[legs * 3 + 2];
            return this;
        }

        /** The pattern of it: r pixels along, q of n across. */
        private double weave(int r, int q, int n) {
            switch (kind) {
                case LOC: // round: light down one side, shade down the other, and here and there a turn where it's wound
                    return (n < 3 ? q == 0 ? 0.13 : -0.12 : q == 0 ? 0.03 : q == n - 1 ? -0.16 : 0.15) - (Math.floorMod(r + q, 6) == 5 ? 0.1 : 0);
                case BRAID: // the plait: stitches that slant in from either side by turns
                    if (n < 3) return of(r / 2 + q, 0.2, -0.14);
                    return q == n / 2 && n % 2 == 1 ? 0.02 : of(r / 2 + (q < n / 2 ? 0 : 1), 0.22, -0.18);
                case TWIST: // two strands, one round the other
                    return of((r + q) / 2, 0.16, -0.18);
                default: // a wave: the light on it goes from side to side on its way down
                    return q == Math.min(n - 1, (int) of(r / 2 + (int) Math.abs(from[0] * 3 + from[2] * 5), 0, 1, 2, 1)) ? 0.2 : -0.06;
            }
        }

        /** Something threaded on it, this far up from its very end. */
        Rope bead(double wide, double high, double up, int rgb) {
            thing(p, rgb, x, y - up - high / 2, z, wide, high, wide).about((float) from[0], (float) from[1], (float) from[2]).hang((float) hang);
            return this;
        }
    }

    /**
     * One braid, loc, twist or cornrow, as it lies and falls: a thin square strand from its root along the scalp, over the edge and down.
     * Straight pieces, joined without gaps, flat side to the head.
     */
    private static final class Strand {
        final Paint p;
        final Kind kind;
        final int hair, seed;
        double w, high, hang, shade, tip = 0.85, piece = 99;
        double x, y, z;
        double[] pivot;

        Strand(Paint p, Kind kind, int hair, double w, int seed) {
            this.p = p;
            this.kind = kind;
            this.hair = hair;
            this.seed = seed;
            this.w = high = w;
            if (kind == Kind.LOC) piece = 2.6;
        }

        /** How far it stands off the scalp, if that's less than it's wide. */
        Strand high(double k) { high = k; return this; }
        Strand hang(double k) { hang = k; return this; }
        Strand shade(double k) { shade = k; return this; }
        /** How thick its end is against the rest. */
        Strand tip(double k) { tip = k; return this; }

        /** Through these places; the first `lie` of them lie still on the scalp, and it hangs from the one after. */
        Strand go(int lie, double... q) {
            java.util.List<double[]> at = new java.util.ArrayList<>();
            int free = 0;
            for (int i = 0; i * 3 < q.length; i++) {
                double[] b = {q[i * 3], q[i * 3 + 1], q[i * 3 + 2]};
                if (i > 0) {
                    double[] a = at.get(at.size() - 1);
                    int n = Math.max(1, (int) Math.round(dist(a, b) / piece));
                    for (int j = 1; j < n; j++) at.add(new double[] {a[0] + (b[0] - a[0]) * j / n, a[1] + (b[1] - a[1]) * j / n, a[2] + (b[2] - a[2]) * j / n});
                }
                at.add(b);
                if (i == lie) free = at.size() - 1;
            }
            int n = at.size() - 1;
            double[][][] ring = new double[n + 1][4][];
            for (int i = 0; i <= n; i++) {
                double[] c = at.get(i), d1 = way(at.get(Math.max(0, i - 1)), at.get(Math.max(1, i))), d2 = way(at.get(Math.min(n - 1, i)), at.get(Math.min(n, i + 1)));
                double[] t = unit(d1[0] + d2[0], d1[1] + d2[1], d1[2] + d2[2]), e = unit(d2[0] - d1[0], d2[1] - d1[1], d2[2] - d1[2]);
                double half = Math.min(1.42, 1 / Math.max(0.1, t[0] * d1[0] + t[1] * d1[1] + t[2] * d1[2]));
                // out from the side of the head it's on
                double oy = Math.min(0, c[1] + 4), o = Math.pow(Math.abs(oy) / 4, 11), ox = Math.signum(c[0]) * Math.pow(Math.abs(c[0]) / 4, 11), oz = Math.signum(c[2]) * Math.pow(Math.abs(c[2]) / 4, 11), dot = ox * t[0] - o * t[1] + oz * t[2];
                double[] m = unit(ox - dot * t[0], -o - dot * t[1], oz - dot * t[2]), s = unit(m[1] * t[2] - m[2] * t[1], m[2] * t[0] - m[0] * t[2], m[0] * t[1] - m[1] * t[0]);
                double k = (i == 0 ? 0.8 : i == n ? tip : 1) * (kind == Kind.LOC ? of(seed * 3 + i, 1, 0.9, 1.04, 0.95) : 1);
                double wide = w / 2 * k * (1 + (half - 1) * Math.pow(s[0] * e[0] + s[1] * e[1] + s[2] * e[2], 2)), deep = high / 2 * k * (1 + (half - 1) * Math.pow(m[0] * e[0] + m[1] * e[1] + m[2] * e[2], 2));
                for (int v = 0; v < 4; v++) {
                    double a = (v & 1) == 0 ? -wide : wide, b = (v & 2) == 0 ? deep : -deep;
                    ring[i][v] = new double[] {c[0] + s[0] * a + m[0] * b, c[1] + s[1] * a + m[1] * b, c[2] + s[2] * a + m[2] * b};
                }
            }
            double run = 0;
            pivot = at.get(free);
            for (int i = 0; i < n; i++) {
                double[] a = at.get(i), b = at.get(i + 1);
                double len = dist(a, b), from = run;
                int rows = Math.max(1, (int) Math.round(len * 2));
                Box x = p.box(Limb.HEAD, 0, 0, 0, 1, rows / 2.0, high < 0.45 ? 0.5 : 1);
                x.hair = true;
                x.free = new float[8][];
                for (int v = 0; v < 4; v++) for (int l = 0; l < 2; l++) {
                    double[] g = ring[i + l][v];
                    x.free[(v & 1) + (v & 2) * 2 + l * 2] = new float[] {(float) g[0], (float) g[1], (float) g[2]};
                }
                for (int f = 0; f < 6; f++) {
                    if (f == TOP && i > 0 || f == BOTTOM && i < n - 1) { x.open(f); continue; }
                    for (int j = 0; j < x.down(f); j++) for (int u = 0; u < x.across(f); u++) {
                        int r = (int) Math.round(from * 2) + (f == TOP ? 0 : f == BOTTOM ? rows : j);
                        double y = a[1] + (b[1] - a[1]) * (j + 0.5) / x.down(f);
                        x.px(f, u, j, tint(hair, light(f, r, u, y) - shade));
                    }
                }
                x.about((float) pivot[0], (float) pivot[1], (float) pivot[2]).hang(i < free ? 0 : (float) hang);
                run += len;
            }
            this.x = q[q.length - 3];
            this.y = q[q.length - 2];
            this.z = q[q.length - 1];
            return this;
        }

        /** r half pixels along it, u across. Close tones: what tells one from the next is the gap between them. */
        private double light(int f, int r, int u, double y) {
            double l = 0.52 + (f == RIGHT || f == LEFT ? -0.1 : f == BACK ? -0.2 : 0) + (y < -6.4 ? 0.12 : y < -5 ? 0.06 : 0) - (r == 0 ? 0.14 : 0) + of(seed, 0, 0.05, -0.04);
            return l + switch (kind) {
                case BRAID -> Math.floorMod(r + u * 2, 4) == 0 ? -0.12 : Math.floorMod(r + u * 2, 4) == 1 ? 0.1 : 0.03; // lobes, left and right in turn
                case TWIST -> of(r + u, 0.1, 0.02, -0.12);
                case LOC -> (u == 0 ? 0.03 : -0.03) - (Math.floorMod(r + seed * 3, 11) == 8 ? 0.09 : 0);
                default -> u == 0 ? 0.04 : -0.04;
            };
        }

        /** Something threaded on it, this far up from its very end. */
        Strand bead(double wide, double tall, double up, int rgb) {
            thing(p, rgb, x, y - up - tall / 2, z, wide, tall, wide).about((float) pivot[0], (float) pivot[1], (float) pivot[2]).hang((float) hang);
            return this;
        }
    }

    private static double dist(double[] a, double[] b) {
        return Math.sqrt(Math.pow(a[0] - b[0], 2) + Math.pow(a[1] - b[1], 2) + Math.pow(a[2] - b[2], 2));
    }

    private static double[] way(double[] a, double[] b) {
        return unit(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
    }

    private static double[] unit(double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        return l < 1e-6 ? new double[] {0, 0, 0} : new double[] {x / l, y / l, z / l};
    }

    private static Strand strand(Paint p, Kind kind, int hair, double w, int seed) {
        return new Strand(p, kind, hair, w, seed);
    }

    /** A scalp parted into squares, a strand growing from each: clean lines of skin, the hair drawn flat between them. at: where the main parting is, pixels across the top. */
    private static void squares(Paint p, int hair, int at, int nape) {
        int patch = mix(scalp(p), tint(hair, 0.35), 0.86f), line = mix(scalp(p), tint(hair, 0.35), 0.08f);
        for (int f = 0; f < 5; f++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (grows(f, x, y, nape)) {
            boolean main = (f == TOP && y > 3 || f == FRONT) && x == at;
            int row = f == TOP ? y : y + 1, shift = row / 4 % 2 * 2;
            p.px(Area.HEAD, UNDER, f, x, y, main || row % 4 == 0 && !(f == FRONT && y < 2) || Math.floorMod(x - at + (f == FRONT ? 0 : shift), 4) == 0 ? line : patch);
        }
    }

    /** A head that's braided flat: the skin of it all over, a clean edge at the brow, nothing else. */
    private static void clean(Paint p, int hair, boolean edges) {
        for (int f = 0; f < 5; f++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (grows(f, x, y, 13)) p.px(Area.HEAD, UNDER, f, x, y, mix(scalp(p), tint(hair, 0.35), f == FRONT ? 0.06f : 0.12f));
        if (edges) edges(p, hair);
    }

    private static Rope rope(Paint p, Kind kind, int hair, double w) {
        return new Rope(p, kind, hair, w);
    }

    // ---- how it falls ----

    /** The way from a parting (px across) out over the side of the head (s -1 the right, 1 the left) at z, and down to low. out: how far it stands off. */
    private static double[] side(int s, double z, double px, double out, double low) {
        double x = s * (4 + out), up = out * 0.35;
        return new double[] {px + s * 0.75, -8.75 - up, z * 0.97, s * 2.5, -8.95 - up, z * 0.97, s * (3.3 + out * 0.5), -8.45 - up, z, x, -7.7 - up, z, x, low, z};
    }

    /** The same over the back, at x. */
    private static double[] back(double x, double out, double low) {
        double up = out * 0.35;
        double[] q = {x * 0.95, -8.8 - up, 1.6, x, -8.5 - up, 3.3 + out * 0.5, x, -7.7 - up, 4 + out, x, low, 4 + out};
        if (low < 1.5) return q;
        // (long ones step in to lie on the back)
        q[10] = 0.2;
        return join(q, x * 0.98, low, 3.3 + out * 0.45);
    }

    private static double[] join(double[] a, double... b) {
        double[] q = java.util.Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, q, a.length, b.length);
        return q;
    }

    /**
     * A full head of hanging ropes in two layers from a parting: w how wide each is, gap between them. low: how long they are at the
     * back; those at the sides rest on the shoulders if they're longer than that, those in front hang to `front`.
     */
    private static void fall(Paint p, Kind kind, int hair, double w, double gap, double px, double low, double front, double hang, double piece, java.util.function.BiConsumer<Rope, Integer> then) {
        double step = w + gap;
        int count = 0;
        for (int layer = 0; layer < 2; layer++) {
            double out = layer == 0 ? 0.65 : 0.75 + w * 0.8, shade = layer == 0 ? 0.1 : 0;
            int across = (int) Math.floor((8 + 2 * out) / step), deep = (int) Math.floor((layer == 0 ? 7.6 : 8.2) / step);
            if (layer == 1) across -= (across - (int) Math.floor(9.3 / step)) % 2 == 0 ? 1 : 2; // (over the gaps of the layer under it)
            for (int i = 0; i < across; i++) {
                double x = (i - (across - 1) / 2.0) * step;
                then.accept(rope(p, kind, hair, w).hang(hang).piece(piece).shade(shade).go(back(x, out, low - (layer == 1 ? 0.9 : 0) + of(i * 3 + layer, 0, 0.6, -0.5, 0.3, -0.2))), count++);
            }
            for (int s = -1; s <= 1; s += 2) { // off the parting, across the hairline, and down beside the face
                double e = s * (layer == 0 ? 4.25 : 4.95), y = layer == 0 ? -7 : -7.9, z = -4.5 - layer * 0.55;
                then.accept(rope(p, kind, hair, w).hang(hang).piece(piece).shade(shade).go(px + s * 0.55, y - 0.3, z, (px + e) / 2, y - 0.25, z, e - s * w * 0.3, y, z, e, y + 0.4, z, e, front + of(layer, 0.3, -0.4), z), count++);
            }
            for (int s = -1; s <= 1; s += 2) for (int i = 0; i < deep; i++) {
                double z = (layer == 0 ? 3.9 : 3.6) - (i + 0.5) * step, end = Math.min(low, -0.35) - (layer == 1 ? 0.5 : 0) - of(i * 2 + layer, 0, 0.5, 0.25);
                if (z < -2.6 && z > -3.6) z = -3.6;
                if (z < -3.2) end = front + of(i + layer, 0, -0.5);
                if (z > 2.4 && low > 1.5) { // (behind the shoulder, as long as the back)
                    z = 3.5 + layer * 0.7;
                    end = low - 0.8 - layer * 0.5;
                }
                then.accept(rope(p, kind, hair, w).hang(hang).piece(piece).shade(shade).go(side(s, z, px, out, end)), count++);
            }
        }
    }

    /** Ropes drawn up over the scalp from the hairline all round to one place on the crown (0, z0). lift: how far off it they lie. */
    private static void gather(Paint p, Kind kind, int hair, double w, double step, double z0, double lift, double sides, double nape) {
        double o = 4 + lift, top = -8 - lift - 0.15;
        for (double x = -Math.floor(3.9 / step) * step; x <= 3.95; x += step) {
            double in = Math.max(0.9, Math.abs(x) * 0.96);
            rope(p, kind, hair, w).go(x, -6.5 + (Math.abs(x) > 3.2 ? 0.7 : 0), -o, x, top + 0.45, -o, x, top, z0 - in);
            rope(p, kind, hair, w).go(x, nape, o, x, top + 0.45, o, x, top, Math.min(z0 + in, 3.6));
        }
        for (int s = -1; s <= 1; s += 2) for (double z = -3.3; z <= 3.5; z += step) {
            double in = Math.max(0.9, Math.abs(z - z0) * 0.96), low = z < -2 ? sides + 0.6 : z > 1.8 ? Math.max(nape - 0.5, sides) : sides;
            if (in < 3.4) rope(p, kind, hair, w).go(s * o, low, z, s * o, top + 0.45, z, s * in, top + 0.02, z);
            else rope(p, kind, hair, w).go(s * o, low, z, s * o, top + 0.3, z);
        }
    }

    /** A bun: a rope wound into a square with its corners off, and again, smaller, on top of that. r how big. */
    private static void bun(Paint p, Kind kind, int hair, double x, double y, double z, double r, double w) {
        for (int t = 0; t < 2; t++) {
            double rr = t == 0 ? r : r * 0.62, yy = y - w * 0.5 - t * w * 0.85, c = rr - w * 0.5, a = Math.max(0.3, rr * 1.15);
            for (int s = -1; s <= 1; s += 2) {
                double hi = s * 0.06;
                rope(p, kind, hair, w).piece(a).go(x - a, yy + hi, z + s * c, x + a, yy + hi, z + s * c);
                rope(p, kind, hair, w).piece(a * 2).go(x + s * c, yy - hi, z - a, x + s * c, yy - hi, z + a);
            }
            double f = rr * 0.72;
            block(p, hair, x, yy + 0.08, z, f * 2, w * 0.9, f * 2, (g, px, py, pz, i, j) -> 0.34);
        }
        rope(p, kind, hair, w).go(x - r * 0.3, y - w * 2.15, z, x + r * 0.35, y - w * 2.15, z);
    }

    // ---- coils ----

    /** The light on coils: a soft one from above, and whole pixels of it lighter and darker by turns, for the clusters. */
    private static double coil(int f, double y, double top, double low, int i, int j, int seed) {
        double k = Math.max(0, Math.min(1, (y - top) / (low - top))), l = f == TOP ? 0.6 : f == BOTTOM ? 0.14 : 0.58 - 0.26 * k - (f == FRONT ? 0 : 0.03);
        return l + of(i / 2 + j / 2 * 2 + seed, 0.13, 0, -0.13, 0);
    }

    /** A rounded mass of coils: square blocks stepped round an egg (its middle, and how far it goes each way), smaller clusters built on them. None below floor, none in the face. */
    private static void mass(Paint p, int hair, double cx, double cy, double cz, double rx, double ry, double rz, double size, double floor) {
        double[] c = {cx, cy, cz}, r = {rx, ry, rz};
        double top = cy - ry, low = Math.min(floor, cy + ry), to = Math.min(low, cy + ry * 0.6);
        // the inside of it, hair as well, for wherever two sides don't quite meet
        double[][] inner = {{0.72, 0.72}, {0.9, 0.45}, {0.45, 0.9}};
        for (double[] q : inner) for (int s = 0; s < 2; s++) {
            double k = s == 0 ? 1 : 0.8, up = s == 0 ? cy - ry * 0.55 : cy - ry * 0.78, down = s == 0 ? to : cy, back = cz + rz * q[1] * k, front = Math.max(low > -6.4 ? -3.9 : -99, cz - rz * q[1] * k);
            if (s == 1 && q[0] != 0.72) continue;
            block(p, hair, cx, (up + down) / 2 + q[0] * 0.3, (front + back) / 2, rx * 2 * q[0] * k, down - up, back - front, (f, x, y, z, i, j) -> coil(f, y, top, low, i, j, 1) - 0.1);
        }
        int seed = 0;
        for (int a = 0; a < 3; a++) for (int s = -1; s <= 1; s += 2) {
            int u = (a + 1) % 3, v = (a + 2) % 3, nu = (int) Math.ceil(r[u] * 1.7 / size), nv = (int) Math.ceil(r[v] * 1.7 / size);
            for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) {
                double du = (i - (nu - 1) / 2.0) * size, dv = (j - (nv - 1) / 2.0) * size, fu = du / r[u], fv = dv / r[v], left = 1 - Math.pow(Math.abs(fu), 2.3) - Math.pow(Math.abs(fv), 2.3);
                if (left < 0.05 || Math.pow(left, 1 / 2.3) < Math.max(Math.abs(fu), Math.abs(fv)) * 0.5) continue; // (another side has that)
                seed++;
                double out = Math.round((Math.pow(left, 1 / 2.3) * r[a] + of(i * 3 + j * 5, 0, 0.25, -0.15, 0.1, 0.3)) * 2) / 2.0 + a * 0.03 + (s > 0 ? 0.015 : 0), in = Math.max(0, out - 2.6);
                double[] m = c.clone(), w = new double[3];
                m[u] += du;
                m[v] += dv;
                m[a] += s * (out + in) / 2;
                w[u] = w[v] = size + 0.02 + a * 0.05;
                w[a] = out - in;
                if (m[1] > floor || face(m, w)) continue;
                int k = seed;
                block(p, hair, m[0], m[1], m[2], w[0], w[1], w[2], (f, x, y, z, g, h) -> coil(f, y, top, low, g, h, k));
                if ((i * 2 + j) % 3 != 0) continue;
                double[] m2 = m.clone(), w2 = new double[3];
                m2[a] = c[a] + s * (out - 0.35);
                m2[u] += (i % 2 == 0 ? 0.25 : -0.25) * size;
                m2[v] += (j % 2 == 0 ? -0.25 : 0.25) * size;
                w2[u] = w2[v] = 1 + seed % 7 * 0.012 + a * 0.02;
                w2[a] = 1.2;
                if (!face(m2, w2)) block(p, hair, m2[0], m2[1], m2[2], w2[0], w2[1], w2[2], (f, x, y, z, g, h) -> coil(f, y, top, low, g, h, k + 1) + (f == TOP ? -0.06 : 0.05)).small();
            }
        }
    }

    /** Would a block there come down over the face? */
    private static boolean face(double[] m, double[] w) {
        return m[2] - w[2] / 2 < -3.8 && m[1] + w[1] / 2 > -5.9 && Math.abs(m[0]) - w[0] / 2 < 3.9;
    }

    /** Small clusters along the hairline, so that it's soft and rounded at the brow. */
    private static void brow(Paint p, int hair, double size, double out) {
        for (int i = 0; i < 6; i++) {
            double x = (i - 2.5) * 1.5, y = -6.5 + (i == 0 || i == 5 ? 0.5 : i % 2 == 0 ? 0.25 : -0.25);
            int k = i;
            block(p, hair, x, y - size / 2, -4 - out / 2 + 0.2, 1.52, size, out + 0.4, (f, a, b, c, g, h) -> coil(f, b, -9, -4, g, h, k));
        }
    }

    /** A hair tie round something that stands up or hangs down. */
    private static void tie(Paint p, double x, double y, double z, double w, double h, int rgb) {
        thing(p, rgb, x, y, z, w, h, w);
    }

    /** A curl that stands up from the scalp in steps, bending over this way. */
    private static void curl(Paint p, int hair, double x, double y, double z, double h, double w, double dx, double dz, int n) {
        int blocks = Math.max(2, (int) Math.round(h / (w * 0.72)));
        double each = h / blocks;
        for (int i = 0; i < blocks; i++) {
            double k = (i + 0.5) / blocks, turn = w * 0.2, q = (i + n) % 4, ww = w * (i == blocks - 1 ? 0.76 : 1);
            int s = i;
            block(p, hair, x + dx * k * k + (q == 0 ? turn : q == 2 ? -turn : 0), y - each * (i + 0.5), z + dz * k * k + (q == 1 ? turn : q == 3 ? -turn : 0), ww, each + 0.06, ww,
                (f, a, b, c, g, j) -> (f == TOP ? 0.6 + ((g + j) % 2 == 0 ? 0.12 : -0.1) : f == BOTTOM ? 0.15 : 0.36 + 0.16 * k + of(j + g + s, 0.16, -0.02, -0.18)));
        }
    }

    // ---- locs ----

    private static Rope loc(Paint p, int hair, double w) {
        return rope(p, Kind.LOC, hair, w);
    }

    /** A solid pad of hair on the crown over a fade, for the locs or curls to stand in. */
    private static void pad(Paint p, int hair, double out, double high, double low) {
        block(p, hair, 0, (-8 - high + low) / 2, 0, 8 + 2 * out, low + 8 + high, 8 + 2 * out, (f, x, y, z, i, j) -> 0.3);
    }

    private static void locsShortFade(Paint p, int hair, int tip) {
        fade(p, hair, 2, 9, false);
        squares(p, hair);
        // from the crown each flops its own way: forward over the brow, out over the sides, back behind
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
            int n = i * 5 + j;
            double x = (i - 2) * 1.6 + (j % 2 - 0.5) * 0.3, z = (j - 2) * 1.6 + of(n, 0.15, -0.1, 0);
            boolean side = Math.abs(i - 2) == 2 && j > 0;
            double dx = side ? Math.signum(x) : x * 0.12 + of(n, 0.2, -0.25, 0.1, -0.1), dz = side ? of(n, 0.3, -0.3, 0.1) : j > 2 ? 1 : -1;
            double up = -8.35 - of(n * 2, 0.5, 0.9, 0.65, 1.1) * (side ? 0.6 : 1), reach = of(n, 1.1, 1.5, 1.25, 1.6);
            double ex = side ? Math.signum(x) * 4.55 : x + dx * reach, ez = side ? z + dz : j == 0 ? -4.55 : j == 4 ? 4.55 : z + dz * reach;
            boolean edge = side || j == 0 || j == 4;
            strand(p, Kind.LOC, hair, of(n, 0.9, 0.8, 0.95), n).go(9, x, -8, z, x + (ex - x) * 0.2, up, z + (ez - z) * 0.2, x + (ex - x) * 0.75, up - 0.05, z + (ez - z) * 0.75, ex, up + 0.75, ez,
                ex + (side ? 0 : dx * 0.3), edge ? of(n * 3, -6.6, -6.1, -7, -6.3, -5.7) : up + 1.2, ez + (edge ? 0 : dz * 0.2));
        }
    }

    /** The same squares on the top only, over a fade. */
    private static void squares(Paint p, int hair) {
        int line = mix(scalp(p), tint(hair, 0.35), 0.35f);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (y % 3 == 0 || (x + y / 3 % 2) % 3 == 0) p.px(Area.HEAD, UNDER, TOP, x, y, line);
    }

    private static void locsFringe(Paint p, int hair, int tip) {
        cap(p, hair, 10);
        for (int i = 0; i < 6; i++) {
            double x = (i - 2.5) * 1.6;
            loc(p, hair, 1.5).shade(0.1).go(back(x, 0.6, of(i, -2.6, -2.1, -3)));
            loc(p, hair, 1.5).go(back(x, 1.6, of(i, -4.4, -3.6, -4, -4.8)));
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 5; i++) {
            double z = 3 - i * 1.6;
            loc(p, hair, 1.5).shade(0.1).go(side(s, z, 0, 0.6, of(i, -2.6, -3.3, -3.9, -3.5, -2.7)));
            if (i < 4) loc(p, hair, 1.5).go(side(s, z - 0.5, 0, 1.6, of(i + s, -4.6, -5.2, -4.2)));
        }
        // over the brow: parted a little to one side, down to the lashes
        double[] low = {-3, -4.6, -5.2, -4.5, -5.3, -4.2};
        for (int i = 0; i < 6; i++) {
            double x = (i - 2.5) * 1.55;
            loc(p, hair, 1.5).go(x * 0.9, -9.5, 0.8, x, -9.6, -3.2, x, -9, -4.5, x, -8.2, -5.3, x, low[i], -5.3);
        }
        for (int i = 0; i < 3; i++) {
            double x = (i - 1) * 2 + 0.25;
            loc(p, hair, 1.5).go(x, -10.2, 1.8, x, -10.3, -2.2, x, -9.9, -4.4, x, -8.9, -6, x, of(i, -6.5, -6, -7), -6);
        }
    }

    private static void locsShoulder(Paint p, int hair, double w) {
        squares(p, hair, 8, 13);
        double step = w > 0.8 ? 1.4 : 1.05;
        int n = 0;
        for (int s = -1; s <= 1; s += 2) {
            // off the parting and over the side, each to its own length, resting on the shoulder
            for (double z = -3.5; z <= 3.7; z += step, n++) {
                double root = n % 2 == 0 ? 0.7 : 2.3, low = z < -3 ? of(n, -0.6, -1.1) : of(n, -0.5, -1, -0.3, -1.4, -0.8), lean = of(n, 0.15, -0.2, 0.05, 0.25);
                strand(p, Kind.LOC, hair, w * of(n, 1, 0.92, 1.06), n).hang(0.35).go(3, s * root, -8.3, z * 0.93, s * 3.7, -8.35, z, s * 4.3, -7.9, z, s * 4.45, -6, z, s * (4.6 + n % 3 * 0.1), low, z + lean);
            }
        }
        for (double x = -3.5; x <= 3.6; x += step, n++) {
            double root = n % 2 == 0 ? 1.2 : 2.7, lean = of(n, 0.2, -0.15, 0.1, -0.25);
            strand(p, Kind.LOC, hair, w * of(n, 1, 0.92, 1.06), n).hang(0.35).go(3, x, -8.3, root, x, -8.35, 3.7, x, -7.9, 4.3, x, -6, 4.45, x + lean, of(n, 0.9, 0.3, 1.2, 0, 0.7), 4.6);
        }
        for (double x = -3.5 + step / 2; x <= 3.2; x += step, n++) // the lower rows at the back, seen in the gaps
            strand(p, Kind.LOC, hair, w * 0.9, n).hang(0.3).shade(0.16).go(1, x, -4.6, 4.05, x, -4.1, 4.3, x, of(n, 0.4, -0.2, 0.8), 4.4);
    }

    private static void fauxLocs(Paint p, int hair, int tip) {
        cap(p, hair, 16);
        part(p, 1, 4);
        fall(p, Kind.LOC, hair, 1, 0.14, 1, 9, 6.5, 0.5, 4, (r, i) -> {
            if (i % 5 == 2 && r.shade == 0) r.bead(1.3, 0.5, Math.max(1, (r.y + 6) * 0.3), GOLD);
        });
    }

    private static void locsTied(Paint p, int hair, int tip) {
        cap(p, hair, 11);
        // back off the brow in rows, over the top and round the sides to the tie
        for (int i = 0; i < 6; i++) {
            double x = (i - 2.5) * 1.55, a = Math.abs(x);
            loc(p, hair, 1.5).go(x, -6.5 + (a > 3 ? 0.5 : 0), -4.8, x, -8.2, -4.8, x, -8.9, -3.6, x, -9.2, 2.4, x, -8.8, 3.9, x, -8, 4.9, x, -4.9 - a * 0.55, 4.9);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) {
            double y = -7.1 + i * 1.55;
            loc(p, hair, 1.5).go(s * 4.75, y, -4 + i * 0.5, s * 4.85, y, 3.6, s * 4.3, y, 4.75, s * (1 + Math.abs(i - 2) * 0.4), y, 4.75);
        }
        for (int i = 0; i < 3; i++) loc(p, hair, 1.5).shade(0.06).go((i - 1) * 2, -1.6, 4.6, (i - 1) * 2, -3.6, 4.6);
        thing(p, PLUM, 0, -4.2, 6, 3.5, 1.5, 1.5);
        for (int i = 0; i < 9; i++) {
            double x = (i % 5 - 2) * 1.55 + (i > 4 ? 0.77 : 0), z = i > 4 ? 5.9 : 4.9;
            loc(p, hair, 1.5).shade(i > 4 ? 0 : 0.1).hang(0.55).piece(3).go(x * 0.35, -3.9, z + 0.8 + i * 0.03, x * 0.45, -2.6, z + 0.9 + i * 0.03, x * 0.75, -1, z + 0.6, x, 1, z, x, of(i, 7.2, 8.4, 9, 8, 6.8, 6.6, 7.6, 7.2, 6), z - 0.9);
        }
        for (int s = -1; s <= 1; s += 2) loc(p, hair, 1).hang(0.3).go(s * 3.3, -8.9, -4, s * 4.4, -8.6, -4.9, s * 4.5, -1.4, -4.9);
    }

    private static void locsHalfBun(Paint p, int hair, int tip) {
        cap(p, hair, 13);
        half(p, Kind.LOC, hair, 1.5, 0.1, 1.9, -0.6, (r, i) -> { });
        gather(p, Kind.LOC, hair, 1.5, 1.6, 1, 0.75, -6, -6);
        tie(p, 0, -9.6, 1, 3.5, 1, TEAL);
        bun(p, Kind.LOC, hair, 0, -10, 1, 2.2, 1.5);
        loc(p, hair, 1).go(1.5, -11, 2, 3, -11.1, 2, 3.6, -10.6, 2, 3.6, -8.7, 2);
        loc(p, hair, 1).go(-1, -11.4, 1.6, -1, -11.6, 3.4, -1, -10.8, 4, -1, -8.6, 4);
    }

    /** The lower half of a head of hair let down, from under what's tied up: two layers at the back, one at the sides. */
    private static void half(Paint p, Kind kind, int hair, double w, double gap, double low, double front, java.util.function.BiConsumer<Rope, Integer> then) {
        double step = w + gap;
        int n = (int) Math.floor(9.6 / step), m = (int) Math.floor(8 / step), count = 0;
        for (int layer = 0; layer < 2; layer++) for (int i = 0; i < n - layer; i++) {
            double x = (i - (n - 1 - layer) / 2.0) * step, z = layer == 0 ? 4.6 : 5.5, end = low - layer * 1.1 + of(i * 3 + layer, 0, 0.6, -0.5, 0.3);
            double[] q = {x, -6.2 + layer * 0.5, z, x, Math.min(end, 0), z};
            then.accept(rope(p, kind, hair, w).hang(0.4).piece(2.8).shade(layer == 0 ? 0.1 : 0).go(end > 1 ? join(q, x, end, z - 0.9) : q), count++);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < m; i++) {
            double z = i == m - 1 ? -3.75 : 3.7 - (i + 0.5) * step;
            then.accept(rope(p, kind, hair, w).hang(0.35).piece(2.8).go(s * 4.9, -6.1, z, s * 4.9, i == m - 1 ? front : -0.5 - of(i, 0, 0.5, 0.2), z), count++);
        }
    }

    private static void locsHighTop(Paint p, int hair, int tip) {
        fade(p, hair, 2, 9, false);
        pad(p, hair, 0.14, 1.6, -7);
        block(p, hair, 0, -11, 0, 6.4, 3.2, 6.4, (f, x, y, z, i, j) -> 0.2);
        for (int i = 0; i < 6; i++) for (int s = -1; s <= 1; s += 2) { // a wall of them, up and over the edge
            double a = (i - 2.5) * 1.65, h = of(i + s, -12.2, -12.8, -12.4, -13);
            boolean front = s < 0;
            loc(p, hair, 1.5).go(a, -8.1, s * 3.6, a, h, s * 3.6, a, h - 0.3, s * 4.4, a, h + 0.3, s * 5.2, a, front ? of(i, -7.4, -6.7, -7.7, -6.9, -7.2) : of(i, -7, -7.6, -6.6), s * 5.2);
            a += 0.82;
            if (i < 5) loc(p, hair, 1.5).go(s * 3.7, -8.1, a, s * 3.7, h - 0.2, a, s * 4.5, h - 0.4, a, s * 5.3, h + 0.2, a, s * 5.3, of(i, -7.2, -7.8, -6.8, -7.5), a);
        }
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
            double x = (i - 1.5) * 1.75, z = (j - 1.5) * 1.75;
            if ((i * 2 + j) % 3 == 0) loc(p, hair, 1.5).end(0.9).go(x, -9, z, x, -13.4, z, x + Math.signum(x) * 1.3, -13.7, z);
            else loc(p, hair, 1.5).end(0.9).go(x, -9, z, x, of(i * 3 + j, -14, -13.4, -14.6), z);
        }
    }

    /** One that stands up by itself: blocks that get narrower, each stepped a little further out. */
    private static void spike(Paint p, Kind kind, int hair, double x, double y, double z, double h, double w, double dx, double dy, double dz) {
        double[] share = {0.45, 0.33, 0.27};
        double at = 0;
        boolean up = dy == -1, along = Math.abs(dx) > Math.abs(dz);
        for (int i = 0; i < 3; i++) {
            double l = h * share[i], m = at + l / 2, ww = w * (1 - i * 0.24), lean = i * 0.42;
            int s = i;
            block(p, hair, x + (up ? dx * lean : dx * m), y + (up ? dy * m : dy * lean * 1.3), z + (up ? dz * lean : dz * m), !up && along ? l + 0.08 : ww, up ? l + 0.08 : ww, !up && !along ? l + 0.08 : ww, (f, a, b, c, g, j) -> {
                double k = f == TOP ? 0.62 : f == BOTTOM ? 0.16 : 0.42 + s * 0.06;
                if (f == TOP && up) return k;
                return k + (kind == Kind.TWIST ? of(g + j + s, 0.2, 0.02, -0.22) : g == 0 ? 0.12 : g > 1 ? -0.14 : j % 4 == 3 ? -0.08 : 0.04);
            });
            at += l * 0.94;
        }
    }

    private static void locsSpiky(Paint p, int hair, int tip) {
        cap(p, hair, 9);
        pad(p, hair, 0.55, 0.7, -6.9);
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
            double x = (i - 2) * 1.8, z = (j - 2) * 1.8, e = Math.max(Math.abs(x), Math.abs(z)) / 3.6;
            spike(p, Kind.LOC, hair, x, -8.5, z, of(i * 3 + j * 2, 3.2, 4, 3.6, 4.4, 3) - e * 0.8, 1.5, x * 0.3, -1, z * 0.3);
        }
        for (int i = 0; i < 5; i++) {
            double a = (i - 2) * 1.75;
            spike(p, Kind.LOC, hair, a, -7.5 + of(i, 0, 0.6, -0.4), 4.2, of(i, 2, 2.5, 2.2), 1.5, 0, -0.3, 1);
            spike(p, Kind.LOC, hair, a * 0.95, -5.3 + of(i, 0.3, -0.4, 0.2), 4.1, of(i, 2, 1.6, 2.2), 1.5, 0, 0.2, 1);
            for (int s = -1; s <= 1; s += 2) {
                spike(p, Kind.LOC, hair, s * 4.2, -7.5 + of(i, 0.5, -0.4, 0.1), a, of(i + s, 2.2, 1.8, 2.5), 1.5, s, -0.3, 0);
                if (i != 1) spike(p, Kind.LOC, hair, s * 4, -5.9 + of(i, 0.1, 0.5, -0.3), a, of(i, 1.8, 1.5, 2), 1.5, s, 0.2, 0);
            }
            loc(p, hair, 1.5).go(a, -8.8, -3.4, a, -8.3, -4.9, a, of(i, -6.3, -5.4, -6, -5.2, -6.4), -4.9);
        }
    }

    private static void butterfly(Paint p, int hair, int tip) {
        cap(p, hair, 13);
        half(p, Kind.LOC, hair, 1, 0.33, 5.6, 2.6, (r, i) -> loops(p, hair, r, i));
        gather(p, Kind.LOC, hair, 1.5, 1.6, 1.4, 0.75, -6, -6);
        tie(p, 0, -9.5, 1.4, 3, 1, GOLD);
        for (int i = 0; i < 8; i++) { // the top half: up out of the tie, and over all round
            double x = new double[] {-1, 1, -1, 1, 0, 0, -1, 1}[i], z = new double[] {-0.4, -0.4, 1, 1, 1, 0.2, 0.3, 0.3}[i], h = of(i, -11.1, -11.6, -11.3), m = i == 4 ? -0.8 : 0.8;
            Rope r = loc(p, hair, 1).hang(0.3);
            if (i < 4 || i > 5) r.go(x * 0.8, -9.6, 1.4 + z, x * 0.9, h, 1.4 + z, x * 1.9, h - 0.2, 1.4 + z * 1.6, x * 2.7, h + 0.5, 1.4 + z * 1.9, x * 2.7, of(i, -8.6, -9.2, -7.4, -8), 1.4 + z * 1.9);
            else r.go(m, -9.6, 2, m, h, 2, m, h - 0.2, 4.4, m, h + 0.6, 5.3, m, -7, 5.3);
            loops(p, hair, r, i);
        }
    }

    /** The loops that stand off a butterfly loc: little blocks out to either side of it. */
    private static void loops(Paint p, int hair, Rope r, int n) {
        double high = r.y < -6.6 ? r.y - 2.4 : Math.max(-6.5, r.y - 6.5);
        boolean side = Math.abs(r.x) > Math.abs(r.z);
        int k = 0;
        for (double y = r.y - 0.9; y > high; y -= 1.7, k++) {
            int s = (k + n) % 2 == 0 ? 1 : -1;
            double z = r.y > 1 && r.z > 3 && y < -0.3 ? r.z + 0.9 : r.z, out = 0.3;
            block(p, hair, side ? r.x + Math.signum(r.x) * out : r.x + s * 0.5, y, side ? z + s * 0.5 : z + Math.signum(z) * out, 1, 1, 1, (f, a, b, c, i, j) -> (f == TOP ? 0.62 : f == BOTTOM ? 0.15 : 0.5) + (i + j == 0 ? 0.2 : i + j == 2 ? -0.2 : 0))
                .about((float) r.from[0], (float) r.from[1], (float) r.from[2]).hang((float) r.hang).small();
        }
    }

    // ---- twists ----

    private static Rope twist(Paint p, int hair, double w) {
        return rope(p, Kind.TWIST, hair, w);
    }

    private static void twistsShort(Paint p, int hair, int tip) {
        cap(p, hair, 11);
        for (int i = 0; i < 6; i++) {
            double x = (i - 2.5) * 1.6;
            twist(p, hair, 1.5).shade(0.08).go(x, -6.6, 4.7, x, of(i, -2.9, -3.4, -2.6), 4.9);
            twist(p, hair, 1.5).go(x, -8.9, 2.8, x, -8.7, 4.4, x, -8, 5.4, x, of(i, -5.2, -4.6, -5.6), 5.4);
            twist(p, hair, 1.5).go(x, -8.9, -2.8, x, -8.9, -4.2, x, -8.2, -5, x, of(i, -5.2, -6.2, -5.7, -6.5, -5.9, -5), -5);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 5; i++) {
            double z = (i - 2) * 1.65;
            twist(p, hair, 1.5).shade(0.08).go(s * 4.7, -6.6, z, s * 4.7, of(i, -3.4, -4, -4.3, -3.6, -3), z);
            twist(p, hair, 1.5).go(s * 2.8, -8.9, z, s * 4.4, -8.7, z, s * 5.4, -8, z, s * 5.4, of(i + s, -5.4, -4.9, -5.8), z);
        }
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
            double x = (i - 1.5) * 1.7, z = (j - 1.5) * 1.7, up = of(i * 2 + j, 1.5, 2, 1.7);
            twist(p, hair, 1.5).go(x, -8.5, z, x, -8.6 - up, z, x + Math.signum(x) * 1.3, -8.6 - up, z);
        }
    }

    private static void twistsFade(Paint p, int hair, int tip) {
        fade(p, hair, 2, 9.5, false);
        pad(p, hair, 0.14, 0.8, -7);
        // all brought forward from the crown, in steps, to hang over the brow
        for (int i = 0; i < 6; i++) {
            double x = (i - 2.5) * 1.55;
            twist(p, hair, 1.5).go(x, -8.9, -2, x, -9, -4.2, x, -8.3, -5, x, of(i, -4.6, -5.5, -5, -5.8, -5.2, -4.4), -5);
            twist(p, hair, 1.5).go(x, -9.7, 0.4, x, -9.9, -3.4, x, -9.3, -4.9, x, -8.6, -5.9, x, of(i, -7.2, -6.5, -7.4, -6.8), -5.9);
            twist(p, hair, 1.5).go(x * 0.95, -10.3, 2.6, x * 0.95, -10.8, -1.6, x * 0.95, -10.4, -3.1);
            twist(p, hair, 1.5).go(x, -9.2, 2, x, -9, 3.9, x, -8.3, 4.8, x, of(i, -6.4, -5.8, -6.6), 4.8);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 5; i++) twist(p, hair, 1.5).go(s * 3.4, -9.2, (i - 2) * 1.55, s * 4.7, -8.9, (i - 2) * 1.55, s * 4.7, of(i, -6.9, -6.3), (i - 2) * 1.55);
    }

    private static void twistsSpiky(Paint p, int hair, int tip) {
        fade(p, hair, 2, 9, false);
        pad(p, hair, 0.14, 0.5, -7);
        for (int i = 0; i < 6; i++) for (int j = 0; j < 6; j++) {
            double x = (i - 2.5) * 1.5, z = (j - 2.5) * 1.5, e = Math.max(Math.abs(x), Math.abs(z)) / 3.75;
            spike(p, Kind.TWIST, hair, x, -8.2, z, of(i * 2 + j * 3, 3.4, 2.8, 4, 3.1, 3.7) - e * 1.1, 1.25, x * 0.28, -1, z * 0.28);
        }
        for (int i = 0; i < 5; i++) {
            double a = (i - 2) * 1.55;
            spike(p, Kind.TWIST, hair, a, -7.9, -3.9, of(i, 1.2, 1.6), 1.25, 0, -0.35, -1);
            spike(p, Kind.TWIST, hair, a, -7.9, 3.9, of(i, 1.6, 1.2), 1.25, 0, -0.35, 1);
            for (int s = -1; s <= 1; s += 2) spike(p, Kind.TWIST, hair, s * 3.9, -7.9, a, of(i + s, 1.3, 1.7), 1.25, s, -0.35, 0);
        }
    }

    // ---- cornrows and braids ----

    private static Rope braid(Paint p, int hair, double w) {
        return rope(p, Kind.BRAID, hair, w);
    }

    /** Cornrows lying on the scalp, a line of skin between each and the next: from the brow over the crown, and along the sides, all drawn in towards the nape. Where each of them ends. */
    private static java.util.List<double[]> rows(Paint p, int hair, double w, int across) {
        java.util.List<double[]> ends = new java.util.ArrayList<>();
        double step = 7.1 / (across - 1);
        for (int i = 0; i < across; i++) {
            double x = -3.55 + i * step, end = x * 0.55;
            strand(p, Kind.BRAID, hair, w, i).high(0.42).go(9, x * 0.92, Math.abs(x) > 3 ? -6.4 : -6.9, -4.12, x * 0.95, -8.12, -4.12, x, -8.14, -1.2, x * 1.01, -8.14, 1.5, x * 0.96, -8.12, 4.12, x * 0.84, -6, 4.14, x * 0.66, -3.8, 4.16, end, -2, 4.16);
            ends.add(new double[] {end, -2});
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) {
            double y = -7.25 + i * 1.08, in = 3.5 - i * 0.55;
            strand(p, Kind.BRAID, hair, w, i + 9).high(0.42).go(9, s * 4.12, y + 0.35, -3.75 + i * 0.25, s * 4.13, y, -1.6, s * 4.13, y + 0.1, 1.2, s * 4.13, y + 0.8, 2.9, s * 4.1, y + 1.7, 4.1, s * (3.5 - i * 0.1), Math.min(-2.6, y + 2.9), 4.14, s * (2.35 + i * 0.5), -1.9 - i * 0.15, 4.16);
            ends.add(new double[] {s * (2.35 + i * 0.5), -1.9 - i * 0.15});
        }
        return ends;
    }

    private static void rowsBack(Paint p, int hair, int tip) {
        clean(p, hair, false);
        int n = 0;
        for (double[] q : rows(p, hair, 0.6, 8)) strand(p, Kind.BRAID, hair, 0.42, n).tip(0.6).hang(0.2).go(0, q[0], q[1] - 0.1, 4.25, q[0] * 0.97, q[1] + of(n++, 1.4, 1.9, 1.6), 4.35);
    }

    private static void rowsBraids(Paint p, int hair, int tip) {
        clean(p, hair, false);
        int n = 0;
        for (double[] q : rows(p, hair, 0.6, 8)) {
            Strand r = strand(p, Kind.BRAID, hair, 0.52, n).hang(0.45).go(1, q[0], q[1] - 0.1, 4.25, q[0] * 1.1, q[1] + 1.2, 4.5, q[0] * 1.25, of(n, 2.4, 3.1, 2.7, 3.4), 4.3);
            if (n % 4 == 1) r.bead(0.75, 0.5, 0.6, GOLD);
            n++;
        }
    }

    private static void rowsLongBraid(Paint p, int hair, int tip) {
        bare(p, hair, true);
        // thick and thin by turns, all of them fed in to one place at the back
        for (int i = 0; i < 7; i++) {
            double x = (i - 3) * 1.2, a = Math.abs(x), w = i % 2 == 0 ? 0.8 : 1.05;
            braid(p, hair, w).go(x, a > 3.3 ? -5.9 : -6.5, -4.35, x, -7.9, -4.35, x, -8.35, -3.5, x, -8.7, 2.9, x, -8.3, 4, x, -7.9, 4.45, x, -4.7 - a * 0.75, 4.45);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) {
            double y = -6.9 + i * 1.3, w = i % 2 == 0 ? 1.05 : 0.8;
            braid(p, hair, w).go(s * 4.4, y, i == 2 ? 1.4 : -3.8 + i * 0.3, s * 4.4, y, 3.8, s * 4.2, y + 0.1, 4.45, s * (0.9 + Math.abs(y + 4.6) * 0.7), y + 0.1, 4.45);
        }
        for (int s = -1; s <= 1; s += 2) braid(p, hair, 1).go(s * 2.6, -1.9, 4.4, s * 2.6, -3, 4.45, s, -3.3, 4.45);
        tie(p, 0, -4.3, 5.1, 2.5, 1, GOLD);
        // the braid itself, really plaited: blocks that cross in from either side by turns
        for (int i = 0; i < 12; i++) {
            double k = i / 11.0, s = i % 2 == 0 ? -1 : 1, w = 2 - 0.6 * k, y = -3.4 + i * 1.02, z = y < -0.3 ? 5.2 : y < 0.8 ? 4.7 : 4.1;
            block(p, hair, s * w * 0.34, y, z, w, 2.1, w * 0.85 + (i % 2) * 0.08, (f, a, b, c, g, j) -> (f == TOP ? 0.6 : f == BOTTOM ? 0.15 : 0.48) + (f >= TOP ? 0 : of(s > 0 ? g - j + 9 : g + j, 0.18, 0.02, -0.2))).about(0, -4, 5).hang(0.4f);
        }
        thing(p, GOLD, 0, 8.7, 4.1, 2, 0.5, 1.5).about(0, -4, 5).hang(0.4f);
        block(p, hair, 0, 9.5, 4.1, 1, 1.5, 1, (f, a, b, c, g, j) -> 0.4 + (g % 2) * 0.15).about(0, -4, 5).hang(0.4f);
    }

    private static void braidsLong(Paint p, int hair, double w) {
        squares(p, hair, 8, 10);
        edges(p, hair);
        long0(p, hair, w, 8.2, 7, 0, (r, i) -> { });
    }

    /**
     * Long braids let down from a parting: two at each side to frame the face, the next drawn back over the ear and tucked behind it,
     * the rest down the back, in front of the shoulders or behind them as they'd really lie.
     */
    private static void long0(Paint p, int hair, double w, double low, double front, double px, java.util.function.BiConsumer<Strand, Integer> then) {
        boolean big = w > 0.8;
        int n = 0;
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 2; i++, n++) {
                double z = -3.9 + i * (w + 0.3), x = s * 4.35;
                then.accept(strand(p, Kind.BRAID, hair, w, n).hang(0.45).go(3, px + s * 0.55, -8.25, -3.3 + i * 1.2, s * 3.6, -8.28, -3.6 + i * 1.1, s * 4.25, -7.8, z, x, -5, z, s * (4.5 + i * 0.15), -0.8, z - 0.1, s * (4.1 + i * (w + 0.15)), front + of(n, 0, -0.5, 0.5), -3.5), n);
            }
            for (int i = 0; i < 3; i++, n++) { // tucked
                double y = -7.4 + i * 1.1, z = 2.6 - i * 0.85;
                then.accept(strand(p, Kind.BRAID, hair, w, n).hang(0.4).go(3, s * 4.2, y - 0.2, -3.2 + i * 0.5, s * 4.28, y, -1, s * 4.3, y + 0.5, z - 0.8, s * 4.35, y + 1.7, z, s * 4.5, -0.6, 3.5 - i * 0.7, s * (4.7 - i * 0.4), low - 0.6 + of(n, 0, -0.5, 0.5), 3.9 - i * 0.3), n);
            }
            for (int i = 0; i < 1; i++, n++) {
                double z = 3.9;
                then.accept(strand(p, Kind.BRAID, hair, w, n).hang(0.4).go(3, px * 0.5 + s * 1, -8.25, z - 0.6, s * 3.6, -8.28, z - 0.3, s * 4.25, -7.8, z, s * 4.35, -5, z, s * 4.5, -0.7, 3.9 + i * 0.2, s * (3.9 + i * 0.6), low + of(n, 0, 0.5, -0.5), 3.7), n);
            }
        }
        double step = w + (big ? 0.5 : 0.42);
        int across = (int) Math.floor(7.4 / step);
        for (int i = 0; i < across; i++, n++) {
            double x = (i - (across - 1) / 2.0) * step;
            then.accept(strand(p, Kind.BRAID, hair, w, n).hang(0.45).go(3, x, -8.25, n % 2 == 0 ? 1.3 : 2.8, x, -8.28, 3.7, x, -7.8, 4.25, x, -5, 4.35, x * 1.02, 0.2, 4.35, x * 1.03 + of(n, 0.1, -0.1, 0), low + of(n * 3, 0, 0.5, -0.5, 1), 3.7), n);
        }
        for (int i = 0; i < across - 1; i++, n++) { // from the lower rows, seen in the gaps
            double x = (i - (across - 2) / 2.0) * step;
            then.accept(strand(p, Kind.BRAID, hair, w * 0.9, n).shade(0.16).hang(0.4).go(1, x, -4.8, 4.05, x, -4.3, 4.25, x, 0.2, 4, x, low - 0.8 + of(n, 0, 0.5, -0.5), 3.3), n);
        }
    }

    private static void braidsBeads(Paint p, int hair, int tip) {
        cap(p, hair, 16);
        part(p, -1.5, 4);
        edges(p, hair);
        int[][] set = {{IVORY, WOOD, IVORY}, {WOOD, GOLD, WOOD}, {TEAL, IVORY, TEAL}};
        fall(p, Kind.BRAID, hair, 1, 0.45, -1.5, 3.6, 1.4, 0.5, 3.2, (r, i) -> {
            for (int b = 0; b < 3; b++) r.bead(1.4 - (b % 2) * 0.15, 0.72, 0.9 - b * 0.74, set[i % 3][b]);
        });
    }

    private static void braidsBob(Paint p, int hair, int tip) {
        cap(p, hair, 12);
        fall(p, Kind.BRAID, hair, 1, 0.28, 0, -0.9, -0.9, 0.15, 3.5, (r, i) -> { });
        for (int i = 0; i < 8; i++) { // a full fringe, cut straight above the eyes
            double x = (i - 3.5) * 1.1;
            braid(p, hair, 1).piece(4).go(x, -9.5, 0.4, x, -9.6, -3.6, x, -9, -4.6, x, -8.2, -5.1, x, -4.9, -5.1);
        }
    }

    private static void braidsPony(Paint p, int hair, int tip) {
        bare(p, hair, true);
        gather(p, Kind.BRAID, hair, 0.95, 1.3, 1.2, 0.35, -5.1, -2.2);
        tie(p, 0, -9.4, 1.2, 2.5, 1.5, GOLD);
        for (int i = 0; i < 15; i++) { // up out of the tie, over, and down behind
            int c = i % 5 - 2, l = i / 5;
            double x = c * 1.25 + (l == 1 ? 0.4 : l * 0.05), h = -11.1 - l * 0.85 + Math.abs(c) * 0.3, z = 4.9 + l * 0.9, low = of(i, 5, 6.2, 7.2, 6.6, 5.4);
            braid(p, hair, 1).shade(l == 0 ? 0.1 : 0).hang(0.5).piece(3.6).go(c * 0.5 + l * 0.05, -10, 0.4 + (2 - l) * 0.8, c * 0.5 + l * 0.05, h, 0.4 + (2 - l) * 0.8, x * 0.9, h - 0.1, z - 1.1, x, h + 0.6, z, x, 0.3, z, x, low, z - 1.3);
        }
        for (int s = -1; s <= 1; s += 2) braid(p, hair, 0.85).hang(0.3).go(s * 3.6, -7.4, -4.4, s * 4.5, -7, -4.75, s * 4.5, 0.6, -4.75).bead(1.1, 0.5, 0.8, GOLD);
    }

    private static void braidsBuns(Paint p, int hair, int tip) {
        bare(p, hair, true);
        for (int s = -1; s <= 1; s += 2) {
            twoSides(p, Kind.BRAID, hair, 0.95, s, 0.35);
            tie(p, s * 3.1, -9.1, 0.4, 3, 1, TEAL);
            bun(p, Kind.BRAID, hair, s * 3.1, -9.45, 0.4, 1.95, 1);
            for (int i = 0; i < 2; i++) braid(p, hair, 1).hang(0.4).go(s * 4.2, -9.4, 1.4 + i * 1.1, s * (5.3 + i * 0.1), -9.1, 1.4 + i * 1.1, s * (5.3 + i * 0.1), of(i, -2.2, -1.2), 1.4 + i * 1.1);
            braid(p, hair, 0.85).hang(0.3).go(s * 3.6, -7.4, -4.4, s * 4.5, -7, -4.75, s * 4.5, -0.6, -4.75);
        }
    }

    /** Parted down the middle, and each half drawn up to its own place over the temple (s: which half). */
    private static void twoSides(Paint p, Kind kind, int hair, double w, int s, double lift) {
        double o = 4 + lift, top = -8 - lift - 0.15, cx = 3, z0 = 0.4, step = w * 1.2;
        for (int i = 0; i < 3; i++) {
            double x = s * (0.9 + i * step), in = Math.max(0.8, Math.abs(Math.abs(x) - cx) * 0.9);
            rope(p, kind, hair, w).go(x, -6.5, -o, x, top + 0.45, -o, x, top, z0 - in);
            rope(p, kind, hair, w).go(x, -2.3 - (i == 1 ? 0.3 : 0), o, x, top + 0.45, o, x, top, z0 + in);
        }
        for (double z = -3.4; z <= 3.6; z += step) rope(p, kind, hair, w).go(s * o, z > 1.8 ? -2.7 : z < -2 ? -4.6 : -5.1, z, s * o, top + 0.45, z, s * 3.2, top + 0.02, z);
    }

    // ---- afros, puffs, curls ----

    private static void afroMedium(Paint p, int hair, int tip) {
        cap(p, hair, 12);
        mass(p, hair, 0, -5.9, 0.4, 5.8, 4.9, 5.4, 1.5, -2.9);
        brow(p, hair, 1.5, 1);
    }

    private static void afroBig(Paint p, int hair, int tip) {
        cap(p, hair, 13);
        mass(p, hair, 0, -6.9, 0.6, 8, 7, 6.6, 2, -1.4);
        brow(p, hair, 2, 1.5);
    }

    private static void afroSidePart(Paint p, int hair, int tip) {
        cap(p, hair, 13);
        edges(p, hair);
        // from a parting on the left: low on that side, high and full over the other, loose curls down to the jaw
        mass(p, hair, -1.1, -6.2, 0.6, 6.4, 5.4, 5.6, 2, -2.6);
        mass(p, hair, 4.1, -5, 0.6, 2.7, 4.3, 5.2, 2, -2.4);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) rope(p, Kind.CURL, hair, 1.5).hang(0.15).go(s * (s < 0 ? 6.1 : 5.7), -5, 3.9 - i * 2, s * (s < 0 ? 6.1 : 5.7), of(i + s, -0.9, -0.3, -1.3), 3.9 - i * 2);
        for (int i = 0; i < 5; i++) rope(p, Kind.CURL, hair, 1.5).hang(0.15).go((i - 2) * 2, -5, 5.7, (i - 2) * 2, of(i, 0.1, 0.7, -0.3), 5.5);
        double[] low = {-3.6, -4.9, -5.6, -6.2, -6.7};
        for (int i = 0; i < 5; i++) { // swept over the brow away from the parting
            double x = -4.3 + i * 1.5;
            rope(p, Kind.CURL, hair, 1.5).go(x + 0.6, -9.6 + Math.abs(i - 1) * 0.15, -4.6, x + 0.3, -8.4, -5.6, x, low[i], -5.5);
        }
        rope(p, Kind.CURL, hair, 1.5).go(4.3, -8.6, -4.6, 4.6, -7.6, -5.2, 4.7, -3.2, -5);
    }

    private static void puffsTwo(Paint p, int hair, int tip) {
        cap(p, hair, 13);
        part(p, 0, 4);
        for (int y = 0; y < 13; y++) for (int x = 7; x <= 8; x++) {
            p.clear(Area.HEAD, OVER, BACK, x, y);
            p.px(Area.HEAD, UNDER, BACK, x, y, scalp(p));
        }
        edges(p, hair);
        for (int s = -1; s <= 1; s += 2) {
            twoSides(p, Kind.LOC, hair, 1.15, s, 0.65);
            tie(p, s * 3.7, -9.3, 0.4, 3.5, 1.5, PLUM);
            mass(p, hair, s * 4.9, -12, 0.4, 3.7, 3.2, 3.5, 2, 0);
        }
    }

    private static void puffHigh(Paint p, int hair, int tip) {
        cap(p, hair, 13);
        edges(p, hair);
        gather(p, Kind.LOC, hair, 1.15, 1.2, 0.6, 0.6, -5, -1.9);
        tie(p, 0, -9.6, 0.6, 5.5, 1.5, GOLD);
        mass(p, hair, 0, -13.5, 0.6, 5.4, 3.9, 4.8, 2, 0);
    }

    private static void flatTop(Paint p, int hair, int high) {
        fade(p, hair, 3, 10, false);
        // cut like a hedge: a little wider as it goes up, level on top, its corners stepped in
        int k = 0;
        double top = -7 - high * 1.8;
        block(p, hair, 0, top / 2 - 3.8, 0, 7.8, -7 - top + 0.4, 7.8, (f, x, y, z, i, j) -> 0.2);
        for (int r = 0; r < high; r++) for (int i = 0; i < 5; i++) for (int s = -1; s <= 1; s += 2) {
            double a = (i - 2) * 1.72, y = -7.5 - r * 1.8, out = 3.55 + r * 0.17 + of(i * 2 + r * 3, 0, 0.2, 0.1, 0.28) - (i % 4 == 0 ? 0.22 : 0), low = r == 0 ? 0.6 : 0;
            int q = k++;
            Lit lit = (f, x, yy, z, g, h) -> coil(f, yy, top - 0.8, -6, g, h, q);
            block(p, hair, a, y + (s < 0 ? 0 : low / 2), s * out, 1.74, 1.84 + (s < 0 ? 0 : low), 1.8, lit);
            block(p, hair, s * (out + 0.02), y + low / 2, a, 1.8, 1.84 + low, 1.74, lit);
        }
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
            int q = k++;
            if (i % 4 != 0 || j % 4 != 0) block(p, hair, (i - 2) * 1.72, top - of(i * 3 + j * 2, 0, 0.12, 0.06), (j - 2) * 1.72, 1.74, 1.4, 1.74, (f, x, y, z, g, h) -> coil(f, y, top - 0.8, -6, g, h, q));
        }
    }

    private static void waves(Paint p, int hair, int tip) {
        fade(p, hair, 6, 12.5, false);
        // cut close, in steps to a rounded crown, with rings that ripple out from it
        Lit low = (f, x, y, z, i, j) -> 0.3;
        block(p, hair, 0, -7.45, 0, 8.3, 1.5, 8.3, low);
        block(p, hair, 0, -5.9, 0.9, 8.3, 1.8, 6.5, low);
        block(p, hair, 0, -8.4, 0, 7, 0.8, 7, low);
        double[] r = {0.75, 1.75, 2.75, 3.75}, y = {-8.95, -8.9, -8.75, -8.3};
        for (int i = 0; i < 4; i++) ring(p, hair, r[i], y[i], i, false);
        for (int i = 0; i < 4; i++) ring(p, hair, 4.15, -7.55 + i * 0.75, i + 4, i > 1);
        for (int s = -1; s <= 1; s += 2) block(p, hair, s * 4.02, -6.3, -3.6, 0.3, 1.5, 1, (f, a, b, c, i, j) -> 0.34); // (the corner of the line-up)
    }

    /** One wave: a low ridge right round the head, its corners off, with little steps in and out along it. open: not over the brow. */
    private static void ring(Paint p, int hair, double r, double y, int n, boolean open) {
        int parts = r < 1 ? 1 : r < 2.5 ? 2 : 4;
        double side = r < 1 ? r * 1.5 : r * 1.72, each = side / parts, c = r * 0.9;
        Lit lit = (f, a, b, d, i, j) -> f == TOP ? 0.75 : f == BOTTOM ? 0.1 : 0.62;
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < parts; i++) {
            double a = -side / 2 + (i + 0.5) * each, wave = (i + n) % 2 == 0 ? 0.1 : -0.08, up = r > 4 ? wave : 0, out = s * (r + (r > 4 ? 0 : wave));
            if (!(open && s < 0)) block(p, hair, a, y + up, out, each + 0.02, 0.42, 0.5, lit);
            if (!(open && a < -2.4)) block(p, hair, out, y + up, a, 0.5, 0.42, each + 0.02, lit);
        }
        if (r > 1) for (int i = 0; i < 4; i++) if (!(open && i < 2)) block(p, hair, i % 2 == 0 ? -c : c, y, i > 1 ? c : -c, 0.6, 0.4, 0.6, lit);
    }

    private static void taperCurls(Paint p, int hair, int tip) {
        fade(p, hair, 7, 12.5, false);
        pad(p, hair, 0.14, 0, -6.5);
        mass(p, hair, 0, -8.3, 0, 5.2, 2.7, 5.2, 1.5, -6.9);
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
            double x = (i - 1.5) * 1.8 + (j % 2 - 0.5) * 0.4, z = (j - 1.5) * 1.8;
            curl(p, hair, x, -10, z, of(i * 3 + j * 2, 1.8, 2.4, 1.5, 2.1), 1.5, x * 0.3, z * 0.3, i * 2 + j);
        }
        curl(p, hair, 0, -10.4, 0, 2.4, 1.5, 0.4, -0.3, 1);
        for (int i = 0; i < 5; i++) // and the ones that drop over the brow
            rope(p, Kind.CURL, hair, 1.5).go((i - 2) * 1.75, -9.2, -4, (i - 2) * 1.75, -8.6, -5.2, (i - 2) * 1.75 + 0.2, of(i, -6.4, -5.3, -6.1, -5.7, -6.7), -5.4);
    }

    private static void burstMohawk(Paint p, int hair, int tip) {
        fade(p, hair, 0, 0, true);
        block(p, hair, 0, -8.2, 0, 5.4, 1.4, 8.4, (f, x, y, z, i, j) -> 0.26);
        block(p, hair, 0, -5.2, 4.1, 4.4, 6, 0.9, (f, x, y, z, i, j) -> 0.26);
        for (int j = 0; j < 6; j++) for (int i = 0; i < 4; i++) { // over the top: highest just behind the brow
            double x = (i - 1.5) * 1.5, z = -3.6 + j * 1.5;
            curl(p, hair, x, -8.5, z, of(j, 3.1, 4.2, 4.5, 4.2, 3.7, 3) - (Math.abs(x) > 2 ? 1.1 : 0) + of(i * 2 + j, 0, 0.4, 0.15), 1.5, x * 0.45, j == 0 ? -0.9 : 0.2, i + j * 3);
        }
        for (int i = 0; i < 3; i++) rope(p, Kind.CURL, hair, 1.5).go((i - 1) * 1.6, -9, -3.8, (i - 1) * 1.6, -8.9, -4.9, (i - 1) * 1.6 + 0.2, of(i, -6, -6.9, -6.4), -5.1);
        for (int j = 0; j < 4; j++) for (int i = 0; i < 3; i++) for (int l = 0; l < 2; l++) { // and down the back to the nape
            double x = (i - 1) * 1.55 + (l == 0 ? 0 : of(i + j, 0.2, -0.2)), y = -7.6 + j * 1.55 + l * 0.2, out = of(j, 2.3, 2, 1.6, 1.1) - (i == 1 ? 0 : 0.45), w = l == 0 ? 1.5 : 1;
            int q = l;
            block(p, hair, x, y, 4.4 + (l == 0 ? out * 0.3 : out * 0.8), w, w + 0.05, out * 0.6 + 0.3, (f, a, b, c, g, h) -> (f == TOP ? 0.62 : f == BOTTOM ? 0.15 : 0.45) + of(g + h + q, 0.16, 0, -0.18));
        }
    }

    private static void spongeCurls(Paint p, int hair, int tip) {
        fade(p, hair, 4, 11, false);
        pad(p, hair, 0.16, 0.35, -6.6);
        // tight little coils, each standing by itself in its own square
        for (int i = 0; i < 7; i++) for (int j = 0; j < 7; j++) {
            if (i % 6 == 0 && j % 6 == 0) continue;
            double x = (i - 3) * 1.3, z = (j - 3) * 1.3;
            curl(p, hair, x, -8.25, z, of(i * 3 + j * 2, 1.7, 2.1, 1.5, 1.9) - (i % 6 == 0 || j % 6 == 0 ? 0.5 : 0), 1, x * 0.1, z * 0.1, i + j * 2);
        }
        for (int i = 0; i < 6; i++) for (int s = -1; s <= 1; s += 2) for (int l = 0; l < 2; l++) {
            double a = (i - 2.5) * 1.35, w = l == 0 ? 1 : 0.75, o = 4.3 + l * 0.5, y = -7.6 - l * 0.25 + of(i, 0, 0.2);
            Lit lit = (f, x, yy, z, g, h) -> (f == TOP ? 0.66 : f == BOTTOM ? 0.15 : 0.42) + ((g + h) % 2 == 0 ? 0.14 : -0.12);
            block(p, hair, a, y, s * o, w, w, 0.8, lit);
            block(p, hair, s * o, y, a, 0.8, w, w, lit);
        }
    }

    private static void bantuKnots(Paint p, int hair, int tip) {
        bare(p, hair, true);
        // each knot in its own square patch, smoothed up into it, the partings clean between them
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            double x = (i - 1) * 2.75, z = (j - 1) * 2.75;
            patch(p, hair, x, -8.2, z, 2.4, 0.7, 2.4);
            knot(p, hair, x, -8.5, z, 0, -1, 0);
        }
        for (int i = 0; i < 3; i++) {
            double x = (i - 1) * 2.75;
            patch(p, hair, x, -6.9, -4.1, 2.4, 1.5, 0.6);
            patch(p, hair, x, -5.9, 4.1, 2.4, 2.6, 0.7);
            knot(p, hair, x, -5.9, 4.4, 0, 0, 1);
            if (i == 1) continue;
            patch(p, hair, x * 0.55, -3, 4.1, 2.4, 2, 0.7);
            knot(p, hair, x * 0.55, -3, 4.4, 0, 0, 1);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) {
            patch(p, hair, s * 4.1, -6.1, (i - 1) * 2.7, 0.7, 2.4 - (i == 0 ? 0.3 : 0), 2.4);
            knot(p, hair, s * 4.4, -6.1, (i - 1) * 2.7, s, 0, 0);
        }
    }

    private static void patch(Paint p, int hair, double x, double y, double z, double w, double h, double d) {
        block(p, hair, x, y, z, w, h, d, (f, a, b, c, i, j) -> (f == TOP ? 0.5 : 0.42) + (i % 2 == 0 ? 0.08 : -0.1));
    }

    /** A knot wound up on itself: three squares, smaller as it goes out, each turned a little past the last. */
    private static void knot(Paint p, int hair, double x, double y, double z, double nx, double ny, double nz) {
        double[] size = {2, 1.5, 1};
        double at = 0;
        for (int i = 0; i < 3; i++) {
            double h = i == 2 ? 0.55 : 0.65, o = i == 1 ? 0.14 : i == 2 ? -0.08 : 0, w = size[i], m = at + h / 2;
            int q = i;
            block(p, hair, x + nx * m + (nx == 0 ? o : 0), y + ny * m + (ny == 0 ? o * 0.6 : 0), z + nz * m + (nz == 0 ? o : 0), nx != 0 ? h + 0.04 : w, ny != 0 ? h + 0.04 : w, nz != 0 ? h + 0.04 : w,
                (f, a, b, c, g, j) -> (f == TOP ? 0.62 : f == BOTTOM ? 0.16 : 0.46) + q * 0.04 + of(g + j + q, 0.16, 0, -0.2));
            at += h;
        }
    }

    private static void twistOut(Paint p, int hair, int tip) {
        cap(p, hair, 13);
        part(p, 0, 2);
        edges(p, hair);
        for (int layer = 0; layer < 2; layer++) {
            double out = layer == 0 ? 0.9 : 2.1, shade = layer == 0 ? 0.1 : 0;
            for (int i = 0; i < 6 - layer; i++) {
                double x = (i - (5 - layer) / 2.0) * 1.9;
                rope(p, Kind.CURL, hair, 2).piece(2).shade(shade).hang(0.25).go(back(x, out, layer == 0 ? of(i, 1.1, 0.6, 1.3) : of(i, -1.4, -0.7, -1.9)));
            }
            for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 5 - layer; i++) {
                double z = 3.5 - (i + layer * 0.5) * 1.8;
                rope(p, Kind.CURL, hair, 2).piece(2).shade(shade).hang(0.2).go(side(s, z, 0, out, layer == 0 ? of(i, -0.4, -0.8, -0.3, -0.6, 0.2) : of(i + s, -2.4, -1.8, -3)));
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            rope(p, Kind.CURL, hair, 1.5).go(s * 0.9, -9, -3.6, s * 2.4, -9, -4.4, s * 3.2, -8.4, -5.1, s * 3.3, -6.3, -5.1);
            rope(p, Kind.CURL, hair, 1.5).hang(0.15).go(s * 2.2, -9.2, -3.4, s * 4.4, -8.9, -4.6, s * 4.8, -8, -5.2, s * 4.8, -1.4, -5);
        }
    }

    private static void silkPress(Paint p, int hair, int tip) {
        Tone t = Tone.of(hair, hair);
        cap(p, hair, 13);
        part(p, 1.5, 4);
        // pressed smooth, all one length to the jaw, a step longer towards the front, the ends turned under
        for (int layer = 0; layer < 2; layer++) {
            double out = layer == 0 ? 0.8 : 1.3, top = layer == 0 ? -7.5 : -8, w = layer == 0 ? 1.5 : 2;
            p.comb(t, BACK, out, top, -0.5 - layer * 0.5, w, 0, 0, 0.1, layer == 0 ? new double[] {-1.1, -1.1, -1.1, -1.1, -1.1, -1.1} : new double[] {-1.4, -1.5, -1.5, -1.5, -1.4});
            p.comb(t, RIGHT, out, top, -0.5, w, 0, 0, 0.1, layer == 0 ? new double[] {-1.1, -1, -0.9, -0.8, -0.6, -0.5} : new double[] {-1.5, -1.3, -1.1, -0.9});
            p.comb(t, LEFT, out, top, layer == 0 ? -0.5 : 0.5, w, 0, 0, 0.1, layer == 0 ? new double[] {-0.5, -0.6, -0.8, -0.9, -1, -1.1} : new double[] {-0.9, -1.1, -1.3, -1.5});
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) for (int l = 0; l < 2; l++) { // over the crown from the parting, in broad flat steps
            double z = -3.3 + i * 2.25, a = 1.5 + s * 0.45, e = s * 4.9, h = 0.95 - Math.abs(i - 1.5) * 0.15;
            double x0 = l == 0 ? a : a + (e - a) * 0.5, x1 = l == 0 ? a + (e - a) * 0.56 : e, y = -8.05 - h + l * 0.4;
            p.strands(p.box(Limb.HEAD, Math.min(x0, x1), y, z - 1.13, Math.abs(x1 - x0), h + 0.2, 2.27), t, -10, -5, i + l);
        }
        p.comb(t, FRONT, 0.8, -8, -0.75, 1, 0, 0, 0.1, -0.5, -2.2);
        p.comb(t, FRONT, 0.9, -8.2, 1, 1.25, -1, 0, 0, -5, -5.8, -6.3);
        p.comb(t, FRONT, 0.8, -8, 6.9, 1, 0, 0, 0.1, -4.2, -0.5);
    }
}
