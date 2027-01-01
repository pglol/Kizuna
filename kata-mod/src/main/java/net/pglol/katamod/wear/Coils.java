package net.pglol.katamod.wear;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;

/** Black hair, for boys and girls: afros, tapers and fades, waves, twists, braids, cornrows, puffs, locs. All of it in square blocks, joined up. */
final class Coils {
    private Coils() {}

    private static final int GOLD = 0xC9A24E, WOOD = 0x9A6238, IVORY = 0xE9DFC8, TEAL = 0x3F7F7C, PLUM = 0x8A4560;

    static void hang() {
        Rail.hair("locs_short_fade", "Short locs, faded", "black boys locs coily short", (p, h, t) -> locsShortFade(p, h, 0.88, 6));
        Rail.hair("locs_short_thin", "Short locs, faded, thin", "black boys locs coily short", (p, h, t) -> locsShortFade(p, h, 0.66, 7));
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
        Rail.hair("rows_back", "Cornrows, straight back", "black braids coily short", (p, h, t) -> rowsBack(p, h, 0.6, 8));
        Rail.hair("rows_back_thick", "Cornrows, straight back, thick", "black braids coily short", (p, h, t) -> rowsBack(p, h, 0.84, 6));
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
        double[][] last;

        Strand(Paint p, Kind kind, int hair, double w, int seed) {
            this.p = p;
            this.kind = kind;
            this.hair = hair;
            this.seed = seed;
            this.w = high = w;
            if (kind == Kind.LOC) piece = 3.4;
            if (kind == Kind.CURL) piece = 2;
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
                if (i > 0) last = new double[][] {{q[i * 3 - 3], q[i * 3 - 2], q[i * 3 - 1]}, b};
                if (i == lie) free = at.size() - 1;
            }
            int n = at.size() - 1;
            if (kind == Kind.CURL) for (int i = 1; i <= n; i++) { // it winds as it goes
                int k = (i + seed) % 4;
                double[] c = at.get(i).clone();
                c[0] += k == 0 ? 0.26 : k == 2 ? -0.26 : 0;
                c[2] += k == 1 ? 0.26 : k == 3 ? -0.26 : 0;
                at.set(i, c);
            }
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
                case BRAID -> Math.floorMod(r + u * 2 + (seed * 0x9E3779B9 >>> 29), 4) == 0 ? -0.07 : 0.03; // lobes, left and right in turn, no two braids in step
                case TWIST -> of(r + u + seed % 3, 0.06, 0.03, -0.08);
                case CURL -> of(r / 2 + u, 0.07, -0.03, 0, -0.07);
                case LOC -> (u == 0 ? 0.03 : -0.03) - (Math.floorMod(r + seed * 3, 11) == 8 ? 0.09 : 0);
                default -> u == 0 ? 0.04 : -0.04;
            };
        }

        /** Little loops standing off its hanging length, to either side by turns. */
        Strand loops() {
            double[] a = last[0], b = last[1];
            int n = (int) Math.round(dist(a, b) / 2.5);
            boolean flank = Math.abs(a[0]) > Math.abs(a[2]);
            for (int i = 0; i < n; i++) {
                double k = (i + 0.6) / n, o = (i + seed) % 2 == 0 ? 0.42 : -0.42, out = 0.12;
                block(p, hair, a[0] + (b[0] - a[0]) * k + (flank ? Math.signum(a[0]) * out : o), a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k + (flank ? o : out), 0.66, 0.72, 0.66, (f, x, y, z, g, j) -> (f == TOP ? 0.66 : f == BOTTOM ? 0.3 : 0.56) - shade)
                    .about((float) pivot[0], (float) pivot[1], (float) pivot[2]).hang((float) hang).small();
            }
            return this;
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
        int patch = mix(scalp(p), tint(hair, 0.35), 0.86f), skin = mix(scalp(p), tint(hair, 0.35), 0.08f);
        for (int f = 0; f < 5; f++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (grows(f, x, y, nape)) {
            int row = f == TOP ? y : y + 1, shift = row / 4 % 2 * 2;
            boolean line = f == FRONT ? y == 0 && (x == at || x == 3 || x == 12 || x == 6) : f == TOP && y > 2 && x == at || row % 4 == 0 || Math.floorMod(x - at + shift, 4) == 0;
            if (f == TOP || f == BACK || y < (f == FRONT ? 2 : 8)) p.px(Area.HEAD, UNDER, f, x, y, line ? skin : patch);
        }
    }

    /** A head that's braided flat: the skin of it all over, a clean edge at the brow, nothing else. */
    private static void clean(Paint p, int hair) {
        for (int f = 0; f < 5; f++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (grows(f, x, y, 13)) p.px(Area.HEAD, UNDER, f, x, y, mix(scalp(p), tint(hair, 0.35), f == FRONT ? 0.06f : 0.12f));
    }

    // ---- how it's worn ----

    /** Let down from a parting (px across) all round, each to its own length: lows at the sides and the back. flare: how far out it stands by its ends. */
    private static void letDown(Paint p, Kind kind, int hair, double w, double step, double px, double side, double back, double flare, double hang, boolean under) {
        int n = 0;
        for (int s = -1; s <= 1; s += 2) {
            for (double z = -3.1; z <= 3.8; z += step, n++) {
                double root = n % 2 == 0 ? px + s * 0.7 : s * 2.5, lean = of(n, 0.15, -0.2, 0.05, 0.25);
                strand(p, kind, hair, w * of(n, 1, 0.92, 1.06), n).hang(hang).go(3, root, -8.3, z * 0.93, s * 3.7, -8.35, z, s * 4.3, -7.9, z, s * (4.45 + flare * 0.5), -6, z, s * (4.6 + n % 3 * 0.1 + flare), side + of(n, 0, -0.5, 0.2, -0.9, -0.3), z * (1 + flare * 0.06) + lean);
            }
            if (under) for (double z = -3.1 + step / 2; z <= 3.6; z += step, n++) // a shorter row behind, in the gaps
                strand(p, kind, hair, w * 0.85, n).hang(hang * 0.9).shade(0.13).go(1, s * 4.05, -6.3, z, s * 4.2, -5.8, z, s * 4.25, side - 0.9 + of(n, 0, 0.4, -0.3), z);
            for (int i = 0; i < 2; i++, n++) { // from the hairline itself, and forward past the temple
                double z = -4.25 - i * 0.05, x = s * (i == 0 ? 4.5 : 3.75);
                strand(p, kind, hair, w * (i == 0 ? 0.95 : 0.85), n).hang(hang).go(3, px * 0.6 + s * (0.55 + i * 1.1), -7.5 + i * 0.15, -4.12, (px * 0.6 + x) / 2 + s * 0.4, -8.1 + i * 0.5, z - 0.1, x - s * 0.3, -7.3 + i * 0.3, z - 0.15, x, -5.6, z - 0.15, x + s * 0.15, side + (i == 0 ? -0.3 : -1.7), z);
            }
        }
        for (double x = -3.5; x <= 3.6; x += step, n++) {
            double lean = of(n, 0.2, -0.15, 0.1, -0.25);
            strand(p, kind, hair, w * of(n, 1, 0.92, 1.06), n).hang(hang).go(3, x, -8.3, n % 2 == 0 ? 1.2 : 2.7, x, -8.35, 3.7, x, -7.9, 4.3, x, -6, 4.45 + flare * 0.5, x * (1 + flare * 0.06) + lean, back + of(n, 0.2, -0.4, 0.5, -0.7, 0), 4.6 + flare);
        }
        if (under) for (double x = -3.5 + step / 2; x <= 3.2; x += step, n++) // the lower rows at the back, seen in the gaps
            strand(p, kind, hair, w * 0.9, n).hang(hang * 0.9).shade(0.16).go(1, x, -4.6, 4.05, x, -4.1, 4.3, x, back + of(n, -0.3, -0.9, 0.1), 4.4);
    }

    /** Short ones, each in its own square on the crown: up, and flopped over from the root. Lows: how far the outer ones come down. */
    private static void flop(Paint p, Kind kind, int hair, double w, int across, double high, double side, double front, double back) {
        double step = 6.5 / (across - 1);
        for (int i = 0; i < across; i++) for (int j = 0; j < across; j++) {
            int n = i * across + j;
            double x = -3.25 + i * step + (j % 2 - 0.5) * 0.35, z = -3.25 + j * step + of(n, 0.2, -0.15, 0, 0.1);
            boolean flank = (i == 0 || i == across - 1) && j > 0, edge = flank || j == 0 || j == across - 1;
            double dx = flank ? Math.signum(x) : x * 0.12 + of(n, 0.25, -0.3, 0.1, -0.1), dz = flank ? of(n, 0.3, -0.3, 0.1) : z > 0.9 ? 1 : -1;
            double up = -8.25 - high * of(n * 2, 0.55, 0.95, 0.7, 1.1, 0.8) * (flank ? 0.6 : 1), reach = of(n, 1.1, 1.5, 1.25, 1.6), low = flank ? side : j == 0 ? front : back;
            double ex = flank ? Math.signum(x) * 4.55 : x + dx * reach, ez = flank ? z + dz : j == 0 ? -4.55 : j == across - 1 ? 4.55 : z + dz * reach;
            Strand l = strand(p, kind, hair, w * of(n, 1, 0.9, 1.06), n);
            if (edge) l.go(9, x, -8, z, x + (ex - x) * 0.2, up, z + (ez - z) * 0.2, x + (ex - x) * 0.75, up - 0.05, z + (ez - z) * 0.75, ex, up + 0.75, ez, ex + (flank ? 0 : dx * 0.3), low + (j == 0 && !flank ? of(i, 0.1, 1, -0.1, 1.5, 0.4, 0.9) : of(n * 3, 0, 0.5, -0.4, 0.3, 0.9)), ez);
            else l.go(9, x, -8, z, x + dx * 0.25, up - 0.1, z + dz * 0.2, ex, up + 0.1, ez, ex + dx * 0.2, up + 1, ez + dz * 0.2);
        }
    }

    /** One that stands up by itself and comes to a blunt point. d: which way it points. */
    private static void spike(Paint p, Kind kind, int hair, double w, int n, double x, double y, double z, double size, double dx, double dy, double dz) {
        double[] d = unit(dx, dy, dz);
        Strand s = strand(p, kind, hair, w, n).tip(0.42);
        s.piece = 99;
        s.go(9, x, y, z, x + d[0] * size * 0.45, y + d[1] * size * 0.5, z + d[2] * size * 0.45, x + d[0] * size, y + d[1] * size * 0.95, z + d[2] * size);
    }

    /** All of it drawn up tight over the scalp from the hairline to one place on the crown. side, nape: where it starts there. */
    private static void drawn(Paint p, Kind kind, int hair, double w, double step, double tz, double side, double nape) {
        int n = 0, across = (int) Math.round(7 / step), deep = (int) Math.round(6.4 / step);
        for (int i = 0; i <= across; i++, n += 2) {
            double x = -3.5 + 7.0 * i / across, t = x * 0.2;
            strand(p, kind, hair, w, n).high(0.42).go(9, x * 0.95, Math.abs(x) > 3 ? -6.4 : -6.9, -4.13, x * 0.97, -8.13, -4.12, t, -8.3, tz - 0.8);
            strand(p, kind, hair, w, n + 1).high(0.42).go(9, x * 0.9, nape, 4.15, x * 0.95, -8.13, 4.12, t, -8.3, tz + 0.8);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i <= deep; i++, n++) {
            double z = -3.2 + 6.4 * i / deep;
            strand(p, kind, hair, w, n).high(0.42).go(9, s * 4.14, z > 1.5 ? nape - 0.5 : z < -2 ? side - 0.6 : side, z, s * 4.12, -8.13, z * 0.9 + tz * 0.1, s * 0.8, -8.3, tz + z * 0.18);
        }
    }

    /** The same, parted down the middle, half of it to each side. */
    private static void drawnHalf(Paint p, Kind kind, int hair, double w, int s, double tx, double tz) {
        for (int i = 0; i < 4; i++) {
            double x = s * (0.62 + i * 0.98), t = s * (tx + (i - 1.5) * 0.35);
            strand(p, kind, hair, w, i).high(0.42).go(9, x, i == 3 ? -6.4 : -6.9, -4.13, x, -8.13, -4.12, t, -8.3, tz - 0.7);
            strand(p, kind, hair, w, i + 4).high(0.42).go(9, x * 0.95, -2.3, 4.15, x, -8.13, 4.12, t, -8.3, tz + 0.7);
        }
        for (int i = 0; i < 6; i++) {
            double z = -3.2 + i * 1.28;
            strand(p, kind, hair, w, i + 8).high(0.42).go(9, s * 4.14, z > 1.5 ? -2.8 : z < -2 ? -5.6 : -5, z, s * 4.12, -8.13, z * 0.9, s * (tx + 0.6), -8.3, tz + z * 0.18);
        }
        for (int i = 0; i < 2; i++) strand(p, kind, hair, w, i + 14).high(0.42).go(9, s * 0.5, -8.13, tz - 1.2 + i * 2.4, s * (tx - 0.7), -8.3, tz - 0.3 + i * 0.6);
    }

    /** Hair brushed flat to the head and up to a tie: fine streaks that all run to it. Two ties if tx isn't 0, with a parting between. */
    private static void slick(Paint p, int hair, double tx, double tz) {
        cap(p, hair, 13);
        for (int f = 0; f < 5; f++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (grows(f, x, y, 13)) {
            double a = (x + 0.5) / 2 - 4, h = (y + 0.5) / 2 - 4, wx = f == FRONT || f == TOP ? a : f == BACK ? -a : f == RIGHT ? -4 : 4, wz = f == FRONT ? -4 : f == BACK ? 4 : f == TOP ? h : f == RIGHT ? -a : a;
            if (tx != 0 && Math.abs(wx) < 0.5) {
                p.clear(Area.HEAD, OVER, f, x, y);
                p.px(Area.HEAD, UNDER, f, x, y, scalp(p));
                continue;
            }
            int streak = (int) Math.floor(Math.atan2(wz - tz, wx - Math.signum(wx) * tx) / Math.PI * 15 + 40);
            p.px(Area.HEAD, OVER, f, x, y, tint(hair, (f == TOP ? 0.6 : 0.5 - y * 0.013) + of(streak, 0.08, -0.07, 0.02, -0.1, 0.05)));
        }
    }

    /** A bun: a strand wound round and round, each turn smaller than the last. */
    private static void bun(Paint p, Kind kind, int hair, double x, double y, double z, double r, double w) {
        for (int t = 0; t < 3; t++) {
            double rr = r * (1 - t * 0.3) - w / 2, yy = y - w * 0.45 - t * w * 0.78, c = rr * 0.48;
            strand(p, kind, hair, w, t * 5 + 2).tip(0.95).go(9, x - c, yy, z - rr, x + c, yy, z - rr, x + rr, yy, z - c, x + rr, yy, z + c, x + c, yy, z + rr, x - c, yy, z + rr, x - rr, yy, z + c, x - rr, yy, z - c, x - c, yy - 0.02, z - rr);
            if (rr > 0.5) block(p, hair, x, yy + 0.1, z, rr * 1.7, w * 0.7, rr * 1.7, (f, a, b, d, i, j) -> 0.3);
        }
    }

    /** Three strands really plaited, over and under one another, from y down to low. way: how far back it lies, at which heights. */
    private static void plait(Paint p, int hair, double y, double low, double w, double[]... way) {
        int n = (int) Math.round((low - y) / 0.62);
        for (int k = 0; k < 3; k++) {
            double[] q = new double[(n + 1) * 3];
            for (int i = 0; i <= n; i++) {
                double a = i * Math.PI / 3 + k * Math.PI * 2 / 3, t = (double) i / n, thin = 1 - 0.35 * t, yy = y + (low - y) * t, z = way[0][1];
                for (int j = 1; j < way.length; j++) if (yy > way[j - 1][0]) z = way[j - 1][1] + (way[j][1] - way[j - 1][1]) * Math.min(1, (yy - way[j - 1][0]) / (way[j][0] - way[j - 1][0]));
                q[i * 3] = Math.sin(a) * w * 0.68 * thin;
                q[i * 3 + 1] = yy;
                q[i * 3 + 2] = z + Math.sin(a * 2) * w * 0.3 * thin;
            }
            strand(p, Kind.LOC, hair, w, k * 4).shade(k == 1 ? 0.07 : k == 2 ? -0.05 : 0).tip(0.6).hang(0.4).go(0, q);
        }
    }

    // ---- coils ----

    /** The light on coils: a soft one from above, and whole pixels of it lighter and darker by turns, for the clusters. */
    private static double coil(int f, double y, double top, double low, int i, int j, int seed) {
        double k = Math.max(0, Math.min(1, (y - top) / (low - top))), l = f == TOP ? 0.6 : f == BOTTOM ? 0.14 : 0.58 - 0.26 * k - (f == FRONT ? 0 : 0.03);
        return l + of(i * 3 + j * 5 + seed * 2, 0.05, -0.02, 0.02, -0.06, 0, 0.03, -0.04);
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
            block(p, hair, cx, (up + down) / 2 + q[0] * 0.3, (front + back) / 2, rx * 2 * q[0] * k, down - up, back - front, (f, x, y, z, i, j) -> coil(f, y, top, low, i, j, 1) - 0.03);
        }
        for (int i = 0; i < 4; i++) { // and its upper corners
            double sx = i % 2 == 0 ? -1 : 1, sz = i > 1 ? 1 : -1;
            block(p, hair, cx + sx * rx * 0.53, cy - ry * 0.4, cz + sz * rz * 0.53, rx * 0.4, ry * 0.6, rz * 0.4, (f, x, y, z, g, h) -> coil(f, y, top, low, g, h, 2));
            block(p, hair, cx + sx * rx * 0.65, cy - ry * 0.31, cz + sz * rz * 0.65, rx * 0.4, ry * 0.42, rz * 0.4, (f, x, y, z, g, h) -> coil(f, y, top, low, g, h, 4));
        }
        int seed = 0;
        for (int a = 0; a < 3; a++) for (int s = -1; s <= 1; s += 2) {
            int u = (a + 1) % 3, v = (a + 2) % 3, nu = (int) Math.ceil(r[u] * 1.7 / size), nv = (int) Math.ceil(r[v] * 1.7 / size);
            for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) {
                double du = (i - (nu - 1) / 2.0) * size, dv = (j - (nv - 1) / 2.0) * size, fu = du / r[u], fv = dv / r[v], left = 1 - Math.pow(Math.abs(fu), 2.3) - Math.pow(Math.abs(fv), 2.3);
                if (left < 0.02 || Math.pow(left, 1 / 2.3) < Math.max(Math.abs(fu), Math.abs(fv)) * 0.35) continue; // (another side has that)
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
                if ((i * 2 + j) % 5 != 0) continue;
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

    private static Strand curled(Paint p, int hair, double w, int seed) {
        return strand(p, Kind.CURL, hair, w, seed * 3 + 1).shade(0.1);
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
                (f, a, b, c, g, j) -> (f == TOP ? 0.6 + (g == 0 ? 0.05 : -0.04) : f == BOTTOM ? 0.15 : 0.4 + 0.14 * k + of(j + g + s, 0.05, 0, -0.07)));
        }
    }

    // ---- locs ----

    /** A solid pad of hair on the crown over a fade, for the locs or curls to stand in. */
    private static void pad(Paint p, int hair, double out, double high, double low) {
        block(p, hair, 0, (-8 - high + low) / 2, 0, 8 + 2 * out, low + 8 + high, 8 + 2 * out, (f, x, y, z, i, j) -> 0.3);
    }

    private static void locsShortFade(Paint p, int hair, double w, int across) {
        fade(p, hair, 2, 9, false);
        squares(p, hair);
        flop(p, Kind.LOC, hair, w, across, 1, -6.4, -6.5, -6.4);
    }

    /** The same squares on the top only, over a fade. */
    private static void squares(Paint p, int hair) {
        int line = mix(scalp(p), tint(hair, 0.35), 0.35f);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (y % 3 == 0 || (x + y / 3 % 2) % 3 == 0) p.px(Area.HEAD, UNDER, TOP, x, y, line);
    }

    private static void locsFringe(Paint p, int hair, int tip) {
        squares(p, hair, 8, 11);
        letDown(p, Kind.LOC, hair, 0.85, 1.4, 0, -3, -2.2, 0, 0.1, true);
        for (int i = 0; i < 6; i++) { // over the brow, the longer ones at the sides of it
            double x = (i - 2.5) * 1.25;
            strand(p, Kind.LOC, hair, 0.85 * of(i, 1, 0.9, 1.05), i + 3).go(9, x * 0.9, -8.3, i % 2 == 0 ? -0.6 : -1.9, x, -8.5, -3.7, x, -8, -4.7, x * 1.03, -6.6, -4.95, x * 1.05 + of(i, 0.1, -0.15), of(i, -4.2, -5, -5.6, -5.2, -5.8, -4.5), -4.9);
        }
    }

    private static void locsShoulder(Paint p, int hair, double w) {
        squares(p, hair, 8, 13);
        letDown(p, Kind.LOC, hair, w, w > 0.8 ? 1.4 : 1.05, 0, -0.5, 0.6, 0, 0.35, true);
    }

    private static void fauxLocs(Paint p, int hair, int tip) {
        squares(p, hair, 10, 10);
        longOnes(p, Kind.LOC, hair, 0.78, 9.4, 7.4, 1, (l, i) -> {
            if (i % 4 == 1 && l.shade == 0) l.bead(1, 0.5, i % 8 == 1 ? 2.2 : 3.4, GOLD);
        });
    }

    private static void locsTied(Paint p, int hair, int tip) {
        squares(p, hair, 8, 13);
        // back off the brow, over the crown and round the sides, all to the tie behind
        for (int i = 0; i < 7; i++) {
            double x = (i - 3) * 1.12;
            strand(p, Kind.LOC, hair, 0.8, i).high(0.6).go(9, x, Math.abs(x) > 3 ? -6.4 : -6.9, -4.18, x, -8.2, -4.15, x, -8.25, 0.5, x * 0.95, -8.15, 4.15, x * 0.5, -6, 4.3, x * 0.22, -4.9, 4.7);
        }
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 3; i++) strand(p, Kind.LOC, hair, 0.8, i + 9).high(0.6).go(9, s * 4.18, -6.9 + i * 1.1, -3.7 + i * 0.5, s * 4.2, -7 + i * 1.1, 0, s * 4.15, -6 + i * 0.8, 4.1, s * 2.2, -5.3 + i * 0.6, 4.25, s * 0.6, -4.8 + i * 0.35, 4.7);
            strand(p, Kind.LOC, hair, 0.75, s + 5).high(0.6).go(9, s * 2.9, -2, 4.2, s * 1.7, -3, 4.3, s * 0.5, -3.9, 4.7);
            strand(p, Kind.LOC, hair, 0.7, s + 3).hang(0.3).go(2, s * 1, -8.2, -3.6, s * 3.7, -8.2, -4.1, s * 4.3, -7.6, -4.2, s * 4.4, -4.5, -4.25, s * 4.5, -0.9, -4.1);
        }
        thing(p, PLUM, 0, -4.4, 5, 2.4, 1, 1.2);
        for (int i = 0; i < 11; i++) {
            double x = (i - 5) * 0.72, z = i % 2 == 0 ? 5 : 4.5;
            strand(p, Kind.LOC, hair, 0.8 * of(i, 1, 0.9, 1.05), i).shade(i % 2 == 0 ? 0 : 0.1).hang(0.5).go(0, x * 0.25, -4.2, z + 0.2, x * 0.45, -3.2, z + 0.7, x * 0.85, -0.8, z + 0.3, x, 1.5, z - 0.2, x * 1.05, of(i * 3, 6.6, 7.6, 7, 8.2, 7.3), z - 1);
        }
    }

    private static void locsHalfBun(Paint p, int hair, int tip) {
        squares(p, hair, 8, 13);
        drawn(p, Kind.LOC, hair, 0.75, 1.15, 1, -6.3, -6.2);
        under(p, hair, 0.85, 1.3, 0.9, -0.7, l -> { });
        tie(p, 0, -8.6, 1, 1.9, 0.8, TEAL);
        bun(p, Kind.LOC, hair, 0, -8.9, 1, 1.9, 0.8);
        strand(p, Kind.LOC, hair, 0.75, 4).go(9, 1.2, -9.6, 1.4, 2, -9.9, 1.8, 2.7, -9.3, 2.1, 2.9, -8.5, 2.2);
        strand(p, Kind.LOC, hair, 0.7, 6).go(9, -0.8, -9.8, 2, -1, -10, 2.9, -1.1, -9.3, 3.5);
    }

    /** The lower half of a head of locs let down, from under what's tied up. */
    private static void under(Paint p, int hair, double w, double step, double back, double side, java.util.function.Consumer<Strand> then) {
        int n = 0;
        for (double x = -3.6; x <= 3.7; x += step, n++) then.accept(strand(p, Kind.LOC, hair, w * of(n, 1, 0.92, 1.05), n).hang(0.4).go(1, x, -5.9, 4.1, x, -5.4, 4.45, x, Math.min(0, back - 1), 4.55, x * 1.03 + of(n, 0.15, -0.1, 0), back + of(n, 0, -0.6, 0.4, -0.3), back > 1.5 ? 3.7 : 4.5));
        for (double x = -3.6 + step / 2; x <= 3.4; x += step, n++) then.accept(strand(p, Kind.LOC, hair, w * 0.9, n).hang(0.35).shade(0.16).go(0, x, -4, 4.15, x, Math.min(0, back - 1.5), 4.2, x, back - 0.5 + of(n, 0, 0.4, -0.3), back > 1.5 ? 3.3 : 4.2));
        for (int s = -1; s <= 1; s += 2) {
            for (double z = 3.5; z > -2.4; z -= step, n++) then.accept(strand(p, Kind.LOC, hair, w, n).hang(0.35).go(1, s * 4.1, -5.9, z, s * 4.45, -5.4, z, s * 4.6, side + of(n, 0, -0.4, 0.2), z + 0.1));
            then.accept(strand(p, Kind.LOC, hair, w * 0.9, n++).hang(0.35).go(1, s * 4.1, -6.1, -3.5, s * 4.4, -5.6, -3.8, s * 4.5, side - 0.2, -3.9));
        }
    }

    private static void locsHighTop(Paint p, int hair, int tip) {
        fade(p, hair, 2, 9, false);
        squares(p, hair);
        // long on top, standing straight up out of their squares; only the ends bend over, and a few come down at the front
        for (int i = 0; i < 7; i++) for (int j = 0; j < 7; j++) {
            int n = i * 7 + j;
            double x = (i - 3) * 1.12, z = (j - 3) * 1.12, h = of(n * 3, 3.2, 3.8, 3.5, 4.1, 3) - Math.max(Math.abs(i - 3), Math.abs(j - 3)) * 0.2, w = 0.86 * of(n, 1, 0.9, 1.05);
            double dx = (i - 3) * 0.2 + of(n, 0.12, -0.12), dz = (j - 3) * 0.2;
            if (j == 0) strand(p, Kind.LOC, hair, w, n).go(9, x, -8, z, x, -8 - h * 0.75, z - 0.1, x + dx * 0.3, -8.2 - h * 0.8, z - 0.9, x + dx * 0.4, -7.6 - h * 0.6, -4.55, x + dx * 0.4, of(i, -7.7, -6.6, -8.4, -7, -8.1, -6.8, -7.4), -4.6);
            else if ((i % 6 == 0 || j == 6) && n % 3 != 0) strand(p, Kind.LOC, hair, w, n).go(9, x, -8, z, x + dx * 0.4, -8 - h * 0.85, z + dz * 0.4, x + dx * 1.1, -7.9 - h * 0.9, z + dz * 1.1, x + dx * 1.4, -7.4 - h * 0.65, z + dz * 1.4);
            else strand(p, Kind.LOC, hair, w, n).go(9, x, -8, z, x + dx * 0.4, -8 - h, z + dz * 0.4);
        }
    }

    private static void locsSpiky(Paint p, int hair, int tip) {
        squares(p, hair, 8, 8);
        int n = 0;
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++, n++) {
            double x = (i - 2) * 1.65, z = (j - 2) * 1.65;
            spike(p, Kind.LOC, hair, 1, n, x, -7.9, z, of(n * 2, 3, 3.7, 3.3, 4, 2.8), x * 0.24, -1, z * 0.24 + of(n, 0.1, -0.1));
        }
        for (int i = 0; i < 6; i++) for (int l = 0; l < 3; l++, n++) {
            double a = (i - 2.5) * 1.3 + l % 2 * 0.35, y = -7.2 + l * 1.35, h = of(n, 2.3, 2.8, 2.5) - l * 0.4;
            spike(p, Kind.LOC, hair, 0.95, n, a, y, 3.9, h, a * 0.1, -0.5 + l * 0.35, 1);
            for (int q = -1; q <= 1; q += 2) if (l == 0 || i > l) spike(p, Kind.LOC, hair, 0.95, n + q + 1, q * 3.9, y, a, h, q, -0.5 + l * 0.35, a * 0.1);
        }
        for (int i = 0; i < 5; i++) { // and a few that have dropped over the brow
            double x = (i - 2) * 1.5;
            strand(p, Kind.LOC, hair, 0.85, i).tip(0.5).go(9, x, -8.1, -3.2, x, -8.7, -4.1, x * 1.03, -7.9, -4.7, x * 1.05, of(i, -5.3, -6.4, -5.8, -6.6, -5), -4.7);
        }
    }

    private static void butterfly(Paint p, int hair, int tip) {
        squares(p, hair, 8, 13);
        drawn(p, Kind.LOC, hair, 0.7, 1.4, 1.4, -6.3, -6.2);
        under(p, hair, 0.78, 1.7, 5.4, 2.2, l -> { if (l.shade == 0) l.loops(); });
        tie(p, 0, -8.8, 1.4, 1.9, 0.9, GOLD);
        for (int i = 0; i < 8; i++) { // the top half: up out of the tie, and over all round
            double a = (i + 0.5) * Math.PI / 4, x = Math.cos(a), z = Math.sin(a), h = of(i, -10.5, -11, -10.7), out = z < -0.3 ? 2.2 : 2.9;
            strand(p, Kind.LOC, hair, 0.7, i).hang(0.3).go(1, x * 0.4, -9, 1.4 + z * 0.4, x * 0.9, h, 1.4 + z * 0.9, x * out * 0.8, h + 0.3, 1.4 + z * out * 0.8, x * out * 1.1, of(i, -8.9, -8.2, -7.6, -8.5) + (z < -0.3 ? -0.3 : 0), 1.4 + z * out * 1.1).loops();
        }
    }

    // ---- twists ----

    private static void twistsShort(Paint p, int hair, int tip) {
        squares(p, hair, 8, 11);
        for (int i = 0; i < 7; i++) { // the lower rows
            double a = (i - 3) * 1.1;
            strand(p, Kind.TWIST, hair, 0.65, i).shade(0.1).go(9, a, -5.6, 4.1, a, -5.1, 4.35, a, of(i, -2.9, -3.3, -2.6), 4.4);
            if (i > 0) for (int s = -1; s <= 1; s += 2) strand(p, Kind.TWIST, hair, 0.65, i + s + 1).shade(0.1).go(9, s * 4.1, -6.2, a, s * 4.35, -5.8, a, s * 4.4, of(i + s, -4.2, -4.7, -3.9), a);
        }
        flop(p, Kind.TWIST, hair, 0.7, 6, 1.2, -5.6, -6.6, -4.9);
    }

    private static void twistsFade(Paint p, int hair, int tip) {
        fade(p, hair, 2, 9.5, false);
        squares(p, hair);
        // all brought forward from the crown, row over row, the first to hang over the brow
        for (int i = 0; i < 7; i++) {
            double x = (i - 3) * 1.12, lean = of(i, 0.1, -0.15, 0.05);
            strand(p, Kind.TWIST, hair, 0.72, i).go(9, x, -8, -1.8, x, -8.5, -2.4, x, -8.5, -3.9, x, -7.9, -4.5, x + lean, of(i, -5, -5.9, -5.4, -6.1, -5.6, -6, -4.8), -4.6);
            strand(p, Kind.TWIST, hair, 0.72, i + 2).go(9, x + 0.3, -8, 0.9, x + 0.3, -9, 0.3, x + 0.35, -9.1, -3, x + 0.3 + lean, -8.5, -4.6, x + 0.3, of(i, -7.6, -7.1, -7.9, -7.3), -5);
            strand(p, Kind.TWIST, hair, 0.72, i + 4).go(9, x, -8, 3, x, -9.3, 2.4, x + lean, -9.6, 0.4, x + lean, -9.3, of(i, -1.2, -0.6, -1.6));
            strand(p, Kind.TWIST, hair, 0.72, i + 1).go(9, x, -8, 2.6, x, -8.6, 3.2, x, -8.2, 4.2, x, of(i, -6.6, -6.1, -6.9), 4.45);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 5; i++) strand(p, Kind.TWIST, hair, 0.7, i + s + 1).go(9, s * 3.1, -8, (i - 1.6) * 1.35, s * 3.6, -8.5, (i - 1.8) * 1.35, s * 4.3, -8, (i - 2) * 1.35, s * 4.45, of(i, -6.9, -6.4, -7.1), (i - 2.1) * 1.35);
    }

    private static void twistsSpiky(Paint p, int hair, int tip) {
        fade(p, hair, 2, 9, false);
        squares(p, hair);
        for (int i = 0; i < 7; i++) for (int j = 0; j < 7; j++) {
            int n = i * 7 + j;
            double x = (i - 3) * 1.15, z = (j - 3) * 1.15, e = Math.max(Math.abs(x), Math.abs(z)) / 3.45;
            spike(p, Kind.TWIST, hair, 0.78, n, x, -7.9, z, of(n * 3, 3, 2.5, 3.4, 2.7, 3.2) - e * 0.8, x * 0.2, -1, z * 0.2);
        }
    }

    // ---- cornrows and braids ----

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
            strand(p, Kind.BRAID, hair, Math.min(w, 0.74), i + 9).high(0.42).go(9, s * 4.12, y + 0.35, -3.75 + i * 0.25, s * 4.13, y, -1.6, s * 4.13, y + 0.1, 1.2, s * 4.13, y + 0.8, 2.9, s * 4.1, y + 1.7, 4.1, s * (3.5 - i * 0.1), Math.min(-2.6, y + 2.9), 4.14, s * (2.35 + i * 0.5), -1.9 - i * 0.15, 4.16);
            ends.add(new double[] {s * (2.35 + i * 0.5), -1.9 - i * 0.15});
        }
        return ends;
    }

    private static void rowsBack(Paint p, int hair, double w, int across) {
        clean(p, hair);
        int n = 0;
        for (double[] q : rows(p, hair, w, across)) strand(p, Kind.BRAID, hair, w * 0.7, n).tip(0.6).hang(0.2).go(0, q[0], q[1] - 0.1, 4.25, q[0] * 0.97, q[1] + of(n++, 1.4, 1.9, 1.6), 4.35);
    }

    private static void rowsBraids(Paint p, int hair, int tip) {
        clean(p, hair);
        int n = 0;
        for (double[] q : rows(p, hair, 0.6, 8)) {
            Strand r = strand(p, Kind.BRAID, hair, 0.52, n).hang(0.45).go(1, q[0], q[1] - 0.1, 4.25, q[0] * 1.1, q[1] + 1.2, 4.5, q[0] * 1.25, of(n, 2.4, 3.1, 2.7, 3.4), 4.3);
            if (n % 4 == 1) r.bead(0.75, 0.5, 0.6, GOLD);
            n++;
        }
    }

    private static void rowsLongBraid(Paint p, int hair, int tip) {
        clean(p, hair);
        // thick and thin by turns, all of them fed in to one place at the back
        for (int i = 0; i < 9; i++) {
            double x = (i - 4) * 0.88, w = i % 2 == 0 ? 0.42 : 0.72;
            strand(p, Kind.BRAID, hair, w, i).high(0.45).go(9, x * 0.95, Math.abs(x) > 3 ? -6.4 : -6.9, -4.14, x, -8.14, -4.12, x, -8.16, 1, x * 0.93, -8.14, 4.13, x * 0.55, -6, 4.2, x * 0.15, -4.5, 4.5);
        }
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 3; i++) strand(p, Kind.BRAID, hair, i % 2 == 0 ? 0.68 : 0.45, i + 9).high(0.45).go(9, s * 4.14, -6.8 + i * 1.05, -3.7 + i * 0.4, s * 4.15, -7 + i * 1.05, -1, s * 4.13, -6.1 + i * 0.85, 4, s * 2.4, -5.2 + i * 0.6, 4.2, s * 0.4, -4.5 + i * 0.3, 4.5);
            for (int i = 0; i < 4; i++) strand(p, Kind.BRAID, hair, 0.5, i + 3).high(0.45).go(9, s * (3.6 - i * 0.9), -1.9, 4.14, s * (3.3 - i * 0.82), -3 + i * 0.1, 4.16, s * (0.9 - i * 0.2), -4.1, 4.5);
        }
        tie(p, 0, -4.1, 4.85, 1.7, 0.7, GOLD);
        plait(p, hair, -4, 8.4, 0.95, new double[] {-4, 4.9}, new double[] {-0.4, 5}, new double[] {1, 4.4}, new double[] {8.4, 3.8});
        thing(p, GOLD, 0, 8.4, 3.8, 1.1, 0.6, 1.1).about(0, -4, 4.9f).hang(0.4f);
        strand(p, Kind.LOC, hair, 0.7, 1).hang(0.4).go(0, 0, 8.5, 3.8, 0, 9.8, 3.8);
    }

    private static void braidsLong(Paint p, int hair, double w) {
        squares(p, hair, 8, 10);
        longOnes(p, Kind.BRAID, hair, w, 8.2, 7, 0, (r, i) -> { });
    }

    /**
     * Long braids let down from a parting: two at each side to frame the face, the next drawn back over the ear and tucked behind it,
     * the rest down the back, in front of the shoulders or behind them as they'd really lie.
     */
    private static void longOnes(Paint p, Kind kind, int hair, double w, double low, double front, double px, java.util.function.BiConsumer<Strand, Integer> then) {
        boolean big = w > 0.8;
        int n = 0;
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 2; i++, n++) {
                double z = -3.9 + i * (w + 0.3), x = s * 4.35;
                then.accept(strand(p, kind, hair, w, n).hang(0.45).go(3, px + s * 0.55, -8.25, -3.3 + i * 1.2, s * 3.6, -8.28, -3.6 + i * 1.1, s * 4.25, -7.8, z, x, -5, z, s * (4.5 + i * 0.15), -0.8, z - 0.1, s * (4.1 + i * (w + 0.15)), front + of(n, 0, -0.5, 0.5), -3.5), n);
            }
            for (int i = 0; i < 3; i++, n++) { // tucked
                double y = -7.4 + i * 1.1, z = 2.6 - i * 0.85;
                then.accept(strand(p, kind, hair, w, n).hang(0.4).go(3, s * 4.2, y - 0.2, -3.2 + i * 0.5, s * 4.28, y, -1, s * 4.3, y + 0.5, z - 0.8, s * 4.35, y + 1.7, z, s * 4.5, -0.6, 3.5 - i * 0.7, s * (4.7 - i * 0.4), low - 0.6 + of(n, 0, -0.5, 0.5), 3.9 - i * 0.3), n);
            }
            for (int i = 0; i < 1; i++, n++) {
                double z = 3.9;
                then.accept(strand(p, kind, hair, w, n).hang(0.4).go(3, px * 0.5 + s * 1, -8.25, z - 0.6, s * 3.6, -8.28, z - 0.3, s * 4.25, -7.8, z, s * 4.35, -5, z, s * 4.5, -0.7, 3.9 + i * 0.2, s * (3.9 + i * 0.6), low + of(n, 0, 0.5, -0.5), 3.7), n);
            }
        }
        double step = w + (big ? 0.5 : 0.42);
        int across = (int) Math.floor(7.4 / step);
        for (int i = 0; i < across; i++, n++) {
            double x = (i - (across - 1) / 2.0) * step;
            then.accept(strand(p, kind, hair, w, n).hang(0.45).go(3, x, -8.25, n % 2 == 0 ? 1.3 : 2.8, x, -8.28, 3.7, x, -7.8, 4.25, x, -5, 4.35, x * 1.02, 0.2, 4.35, x * 1.03 + of(n, 0.1, -0.1, 0), low + of(n * 3, 0, 0.5, -0.5, 1), 3.7), n);
        }
        for (int i = 0; i < across - 1; i++, n++) { // from the lower rows, seen in the gaps
            double x = (i - (across - 2) / 2.0) * step;
            then.accept(strand(p, kind, hair, w * 0.9, n).shade(0.24).hang(0.4).go(1, x, -4.8, 4.05, x, -4.3, 4.25, x, 0.2, 4, x, low - 0.8 + of(n, 0, 0.5, -0.5), 3.3), n);
        }
    }

    private static void braidsBeads(Paint p, int hair, int tip) {
        squares(p, hair, 5, 10);
        int[][] set = {{IVORY, WOOD, IVORY}, {WOOD, GOLD, WOOD}, {TEAL, IVORY, TEAL}};
        longOnes(p, Kind.BRAID, hair, 0.55, 3.8, 1.4, -1.5, (l, i) -> {
            if (l.shade == 0 && i % 4 != 3) for (int b = 0; b < 3; b++) l.bead(b == 1 ? 0.8 : 0.9, 0.5, b * 0.52 - 0.2, set[i % 3][b]);
        });
    }

    private static void braidsBob(Paint p, int hair, int tip) {
        squares(p, hair, 8, 12);
        letDown(p, Kind.BRAID, hair, 0.62, 0.98, 0, -1, -1, 0, 0.15, true);
        for (int i = 0; i < 8; i++) { // a full fringe, cut straight above the eyes
            double x = (i - 3.5) * 0.92;
            strand(p, Kind.BRAID, hair, 0.6, i).go(9, x, -8.25, i % 2 == 0 ? -0.8 : -2, x, -8.3, -3.7, x, -7.8, -4.7, x, of(i, -5, -5.1), -4.8);
        }
    }

    private static void braidsPony(Paint p, int hair, int tip) {
        clean(p, hair);
        drawn(p, Kind.BRAID, hair, 0.5, 0.88, 1.2, -5.6, -2.3);
        tie(p, 0, -8.9, 1.2, 1.9, 1, GOLD);
        for (int i = 0; i < 15; i++) { // up out of the tie, over, and down behind
            int c = i % 8, l = i / 8;
            double x = (c - 3.5) * 0.88 + l * 0.44, h = -10.3 - l * 0.6 + Math.abs(c - 3.5) * 0.12, z = 4.9 + l * 0.65;
            strand(p, Kind.BRAID, hair, 0.58, i).shade(l == 0 ? 0.16 : 0).hang(0.5).go(2, x * 0.2, -9.2, 1.2 + l * 0.3, x * 0.35, h, 1.7 + l * 0.2, x * 0.7, h, 3.2 + l * 0.3, x, h + 1.6, z, x, 0, z, x, of(i * 3, 5, 6.2, 7, 6.6, 5.6), z - 1.3);
        }
        for (int s = -1; s <= 1; s += 2) strand(p, Kind.BRAID, hair, 0.5, 3).hang(0.3).go(1, s * 3.5, -7.2, -4.1, s * 4.1, -6.6, -4.2, s * 4.35, -3, -4.1, s * 4.4, 0.6, -4).bead(0.8, 0.5, 0.5, GOLD);
    }

    private static void braidsBuns(Paint p, int hair, int tip) {
        clean(p, hair);
        for (int s = -1; s <= 1; s += 2) {
            drawnHalf(p, Kind.BRAID, hair, 0.52, s, 2.4, 0.3);
            tie(p, s * 2.4, -8.6, 0.3, 1.6, 0.7, TEAL);
            bun(p, Kind.BRAID, hair, s * 2.4, -8.85, 0.3, 1.65, 0.65);
            for (int i = 0; i < 2; i++) strand(p, Kind.BRAID, hair, 0.55, i).hang(0.4).go(2, s * 3.3, -9.2, 1 + i * 0.9, s * 4.1, -9.1, 1.2 + i * 0.9, s * 4.6, -8.3, 1.3 + i * 0.9, s * 4.6, of(i, -1.6, -0.8), 1.5 + i * 0.9);
            strand(p, Kind.BRAID, hair, 0.5, 3).hang(0.3).go(1, s * 3.5, -7.2, -4.1, s * 4.1, -6.6, -4.2, s * 4.35, -3, -4.1, s * 4.4, -0.6, -4);
        }
    }

    // ---- afros, puffs, curls ----

    private static void afroMedium(Paint p, int hair, int tip) {
        cap(p, hair, 12);
        mass(p, hair, 0, -5.9, 0.4, 5.8, 4.9, 5.4, 1.75, -2.9);
        brow(p, hair, 1.5, 1);
    }

    private static void afroBig(Paint p, int hair, int tip) {
        cap(p, hair, 13);
        mass(p, hair, 0, -6.9, 0.6, 8, 7, 6.6, 2.3, -1.4);
        brow(p, hair, 2, 1.5);
    }

    private static void afroSidePart(Paint p, int hair, int tip) {
        cap(p, hair, 13);
        edges(p, hair);
        // from a parting on the left: low on that side, high and full over the other, loose curls down to the jaw
        mass(p, hair, -1.1, -6.2, 0.6, 6.4, 5.4, 5.6, 2.3, -2.6);
        mass(p, hair, 4.1, -5, 0.6, 2.7, 4.3, 5.2, 2.3, -2.4);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) curled(p, hair, 1, i).hang(0.15).go(9, s * (s < 0 ? 6.1 : 5.7), -2.9, 3.9 - i * 2, s * (s < 0 ? 6.1 : 5.7), of(i + s, -0.9, -0.3, -1.3), 3.9 - i * 2);
        for (int i = 0; i < 5; i++) curled(p, hair, 1, i).hang(0.15).go(9, (i - 2) * 2, -2.7, 5.7, (i - 2) * 2, of(i, 0.1, 0.7, -0.3), 5.5);
        double[] low = {-3.6, -4.9, -5.6, -6.2, -6.7};
        for (int i = 0; i < 5; i++) { // swept over the brow away from the parting
            double x = -4.3 + i * 1.5;
            curled(p, hair, 1, i).go(9, x + 0.6, -9.6 + Math.abs(i - 1) * 0.15, -4.6, x + 0.3, -8.4, -5.6, x, low[i], -5.5);
        }
        curled(p, hair, 1, 2).go(9, 4.3, -8.6, -4.6, 4.6, -7.6, -5.2, 4.7, -3.2, -5);
    }

    private static void puffsTwo(Paint p, int hair, int tip) {
        slick(p, hair, 2.7, 0.3);
        edges(p, hair);
        for (int s = -1; s <= 1; s += 2) {
            tie(p, s * 2.9, -8.9, 0.3, 2.6, 0.9, PLUM);
            mass(p, hair, s * 4, -11, 0.3, 2.9, 2.5, 2.8, 1.6, 0);
        }
    }

    private static void puffHigh(Paint p, int hair, int tip) {
        slick(p, hair, 0, 0.6);
        edges(p, hair);
        tie(p, 0, -8.9, 0.6, 4.2, 1, GOLD);
        mass(p, hair, 0, -12, 0.6, 4.5, 3.1, 4.2, 1.75, 0);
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
            block(p, hair, (i - 2) * 1.72, top + (i % 4 == 0 && j % 4 == 0 ? 0.03 : 0) - of(i * 3 + j * 2, 0, 0.12, 0.06), (j - 2) * 1.72, 1.74, 1.4, 1.74, (f, x, y, z, g, h) -> coil(f, y, top - 0.8, -6, g, h, q));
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
        mass(p, hair, 0, -8.3, 0, 5.2, 2.7, 5.2, 1.75, -6.9);
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
            double x = (i - 1.5) * 1.8 + (j % 2 - 0.5) * 0.4, z = (j - 1.5) * 1.8;
            curl(p, hair, x, -10, z, of(i * 3 + j * 2, 1.8, 2.4, 1.5, 2.1), 1.5, x * 0.3, z * 0.3, i * 2 + j);
        }
        curl(p, hair, 0, -10.4, 0, 2.4, 1.5, 0.4, -0.3, 1);
        for (int i = 0; i < 5; i++) // and the ones that drop over the brow
            curled(p, hair, 1, i).go(9, (i - 2) * 1.75, -9.2, -4, (i - 2) * 1.75, -8.6, -5.2, (i - 2) * 1.75 + 0.2, of(i, -6.4, -5.3, -6.1, -5.7, -6.7), -5.4);
    }

    private static void burstMohawk(Paint p, int hair, int tip) {
        fade(p, hair, 0, 0, true);
        block(p, hair, 0, -8.2, 0, 5.4, 1.4, 8.4, (f, x, y, z, i, j) -> 0.26);
        block(p, hair, 0, -5.2, 4.1, 4.4, 6, 0.9, (f, x, y, z, i, j) -> 0.26);
        for (int j = 0; j < 6; j++) for (int i = 0; i < 4; i++) { // over the top: highest just behind the brow
            double x = (i - 1.5) * 1.5, z = -3.6 + j * 1.5;
            curl(p, hair, x, -8.5, z, of(j, 3.1, 4.2, 4.5, 4.2, 3.7, 3) - (Math.abs(x) > 2 ? 1.1 : 0) + of(i * 2 + j, 0, 0.4, 0.15), 1.5, x * 0.45, j == 0 ? -0.9 : 0.2, i + j * 3);
        }
        for (int i = 0; i < 3; i++) curled(p, hair, 1, i).go(9, (i - 1) * 1.6, -9, -3.8, (i - 1) * 1.6, -8.9, -4.9, (i - 1) * 1.6 + 0.2, of(i, -6, -6.9, -6.4), -5.1);
        for (int j = 0; j < 4; j++) for (int i = 0; i < 3; i++) for (int l = 0; l < 2; l++) { // and down the back to the nape
            double x = (i - 1) * 1.55 + (l == 0 ? 0 : of(i + j, 0.2, -0.2)), y = -7.6 + j * 1.55 + l * 0.2, out = of(j, 2.3, 2, 1.6, 1.1) - (i == 1 ? 0 : 0.45), w = l == 0 ? 1.5 : 1;
            int q = l;
            block(p, hair, x, y, 4.4 + (l == 0 ? out * 0.3 : out * 0.8), w, w + 0.05, out * 0.6 + 0.3, (f, a, b, c, g, h) -> (f == TOP ? 0.62 : f == BOTTOM ? 0.15 : 0.45) + of(g + h + q, 0.06, 0, -0.08));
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
            Lit lit = (f, x, yy, z, g, h) -> (f == TOP ? 0.66 : f == BOTTOM ? 0.15 : 0.42) + (g == 0 ? 0.05 : -0.04);
            block(p, hair, a, y, s * o, w, w, 0.8, lit);
            block(p, hair, s * o, y, a, 0.8, w, w, lit);
        }
    }

    private static void bantuKnots(Paint p, int hair, int tip) {
        clean(p, hair);
        // each knot in its own square, the hair smoothed up into it, the partings clean between them
        int flat = mix(scalp(p), tint(hair, 0.35), 0.8f);
        for (int f = 0; f < 5; f++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++)
            if (grows(f, x, y, f == BACK ? 13 : 7) && (x != 5 && x != 10 || f == FRONT && y > 0) && (f == TOP ? y != 5 && y != 10 : f != BACK || y != 7) && (f == TOP || f == FRONT || y > 0)) p.px(Area.HEAD, UNDER, f, x, y, flat);
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) knot(p, hair, (i - 1) * 2.65, -8, (j - 1) * 2.65, 0, -1, 0);
        for (int i = 0; i < 3; i++) {
            knot(p, hair, (i - 1) * 2.65, -6, 4, 0, 0, 1);
            knot(p, hair, (i - 1) * 2.4, -2.9, 4, 0, 0, 1);
            for (int s = -1; s <= 1; s += 2) knot(p, hair, s * 4, -6, (i - 1) * 2.65, s, 0, 0);
        }
    }

    /** A knot wound up on itself: three turns, smaller as it goes out, each a little past the last. */
    private static void knot(Paint p, int hair, double x, double y, double z, double nx, double ny, double nz) {
        double[] size = {1.5, 1.14, 0.72};
        for (int i = 0; i < 3; i++) {
            double h = 0.5, m = i * 0.44 + h / 2, o = i == 1 ? 0.1 : i == 2 ? -0.06 : 0, w = size[i];
            int q = i;
            block(p, hair, x + nx * m + (nx == 0 ? o : 0), y + ny * m + (ny == 0 ? o * 0.6 : 0), z + nz * m + (nz == 0 ? o : 0), nx != 0 ? h : w, ny != 0 ? h : w, nz != 0 ? h : w,
                (f, a, b, c, g, j) -> (f == TOP ? 0.62 : f == BOTTOM ? 0.3 : 0.46) + q * 0.07 + of(g + j + q, 0.05, 0, -0.07));
        }
    }

    private static void twistOut(Paint p, int hair, int tip) {
        cap(p, hair, 13);
        part(p, 0, 3);
        edges(p, hair);
        // twists shaken loose: soft coils off the parting, wider the further down they come
        letDown(p, Kind.CURL, hair, 1.05, 1.7, 0, -0.9, 0.4, 0.6, 0.2, false);
        letDown(p, Kind.CURL, hair, 1, 2.2, 0, -2.4, -1.6, 1.4, 0.25, false);
    }

    private static void silkPress(Paint p, int hair, int tip) {
        Tone t = Tone.of(hair, hair);
        cap(p, hair, 13);
        part(p, 1.5, 4);
        // pressed smooth, all one length to the jaw, a step longer towards the front, the ends turned under
        for (int layer = 0; layer < 2; layer++) {
            double out = layer == 0 ? 0.45 : 0.85, top = layer == 0 ? -7.5 : -8, w = layer == 0 ? 1.5 : 2;
            p.comb(t, BACK, out, top, -0.5 - layer * 0.5, w, 0, 0, 0.1, layer == 0 ? new double[] {-1.1, -1.1, -1.1, -1.1, -1.1, -1.1} : new double[] {-1.4, -1.5, -1.5, -1.5, -1.4});
            p.comb(t, RIGHT, out, top, -0.5, w, 0, 0, 0.1, layer == 0 ? new double[] {-1.1, -1, -0.9, -0.8, -0.6, -0.5} : new double[] {-1.5, -1.3, -1.1, -0.9});
            p.comb(t, LEFT, out, top, layer == 0 ? -0.5 : 0.5, w, 0, 0, 0.1, layer == 0 ? new double[] {-0.5, -0.6, -0.8, -0.9, -1, -1.1} : new double[] {-0.9, -1.1, -1.3, -1.5});
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) for (int l = 0; l < 2; l++) { // over the crown from the parting, in broad flat steps
            double z = -3.3 + i * 2.25, a = 1.5 + s * 0.45, e = s * 4.55, h = 0.6 - Math.abs(i - 1.5) * 0.15;
            double x0 = l == 0 ? a : a + (e - a) * 0.5, x1 = l == 0 ? a + (e - a) * 0.56 : e, y = -8.05 - h + l * 0.4;
            p.strands(p.box(Limb.HEAD, Math.min(x0, x1), y, z - 1.13, Math.abs(x1 - x0), h + 0.2, 2.27), t, -10, -5, i + l);
        }
        p.comb(t, FRONT, 0.55, -8, -0.75, 1, 0, 0, 0.1, -0.5, -2.2);
        p.comb(t, FRONT, 0.65, -8.2, 1, 1.25, -1, 0, 0, -5, -5.8, -6.3);
        p.comb(t, FRONT, 0.55, -8, 6.9, 1, 0, 0, 0.1, -4.2, -0.5);
    }
}
