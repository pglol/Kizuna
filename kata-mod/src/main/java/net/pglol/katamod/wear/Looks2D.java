package net.pglol.katamod.wear;

import net.pglol.katamod.wear.Paint.Area;

import java.util.Arrays;

import static net.pglol.katamod.wear.Paint.*;

/** Faces, drawn on the front of the head (16 x 16). */
public final class Looks2D {
    private Looks2D() {}

    /**
     * Eyes. Every kind is drawn in the very same place and size (EYE_W by EYE_H half pixels, from EYE_X and EYE_MIRROR across, EYE_Y
     * down), so the lids that blink, and anything an aura does to them later, fit them all. Drawn as the body's right eye, the outer corner
     * first; the left's the same, mirrored. L lash, l a soft lash, W white, w white in shadow, I iris, D iris in the lid's shadow, R its dark
     * edge, B the bright of it, P pupil, H the light in it, h a second, softer light, s shaded skin, k the crease of the lid, u the line
     * under it, b a shadow from too little sleep, . skin.
     */
    public record Eye(String name, String... rows) { }

    public static final int EYE_X = 2, EYE_MIRROR = 9, EYE_Y = 7, EYE_W = 5, EYE_H = 5;
    public static final Eye[] EYES = {
        new Eye("Bright", "LLLLL", "LHPDW", "WIPIW", "WIBBW", ".uuu."),
        new Eye("Sharp", "LL...", "LLLLL", "LHPDw", ".IBBW", "..uu."),
        new Eye("Sleepy", ".....", "kkkk.", "LLLLL", "WHPDw", ".IBBu"),
        new Eye("Gentle", ".LLL.", "LHPDL", "LIPIW", ".BBBW", "..uu."),
        new Eye("Big and round", "LLLLL", "LHHDL", "WHPDW", "WIPIW", "uBBBu"),
        new Eye("Narrow", ".....", "LLLL.", "LHPDL", ".uuu.", "....."),
        new Eye("Fierce", "L....", "LLLL.", "WHPLL", "wIBDw", "..uu."),
        new Eye("Cat", "L....", "LLLLL", "LHPIL", ".LBPB", "..LL."),
        new Eye("Tired", "kkkk.", "LLLLL", "WHPDw", "uIBIu", "bbbb."),
        new Eye("Half-lidded", ".kkk.", "sssss", "LLLLL", "WHPDW", "uBBBu"),
        new Eye("Long-lashed", "L.L..", "LLLLL", "LHPDW", "LIPBW", ".uBu."),
        new Eye("Downturned", "..LLL", ".LLDL", "LLHPW", "LWIBW", "l.uu."),
        new Eye("Hollow", "LLLLL", "wRRRw", "WRIRW", "WRRRW", ".uuu."),
        new Eye("Sparkling", "LLLLL", "LHHDL", "WHPDW", "WIPhW", "uhBBu"),
        new Eye("Slit", "LLLLL", "LHPBL", "WIPIW", "WBPBW", ".uuu."),
        new Eye("Calm", ".....", "lLLLL", "WHPDW", "uIBIu", "....."),
        new Eye("Button", ".....", ".LLL.", ".HPP.", ".PPB.", "....."),
    };

    /** A pair of brows: three rows over the eyes (from BROW_Y down, a clear row under them), the outer end first. # the brow, + where it thins out. */
    public record Brow(String name, String... rows) { }

    public static final int BROW_Y = 3;
    private static final Brow[] BROW = {
        new Brow("Level", ".....", ".....", "+####"),
        new Brow("Arched", ".....", ".###.", "+...+"),
        new Brow("Stern", ".....", "+##..", "..###"),
        new Brow("Worried", ".....", "...##", "+##+."),
        new Brow("Thick", ".....", "+####", "#####"),
        new Brow("Thin", ".....", ".....", ".++++"),
        new Brow("Notched", ".....", "#.##+", "#.###"),
        new Brow("Short", ".....", "..##.", "..##."),
        new Brow("Raised", "+###.", "....+", "....."),
    };

    /** A mouth: two rows from (MOUTH_X, MOUTH_Y). m the line of it, n a softer one, i lip, o inside, T teeth. */
    public record Mouth(String name, String... rows) { }

    public static final int MOUTH_X = 5, MOUTH_Y = 13;
    private static final Mouth[] MOUTH = {
        new Mouth("Small", "......", "..mm.."),
        new Mouth("Smile", ".m..m.", "..mm.."),
        new Mouth("Grin", "mTTTTm", ".mmmm."),
        new Mouth("Cheerful", ".mmmm.", "..oo.."),
        new Mouth("Pout", "..mm..", "..ii.."),
        new Mouth("Straight", "......", ".mmmm."),
        new Mouth("Frown", "..mm..", ".n..n."),
        new Mouth("Smirk", "....m.", ".mmm.."),
        new Mouth("Snaggletooth", ".mmmm.", "...T.."),
        new Mouth("Full", ".immi.", "..ii.."),
    };

    /** What the creator lists, in order. */
    public static final String[] BROWS = Arrays.stream(BROW).map(Brow::name).toArray(String[]::new), MOUTHS = Arrays.stream(MOUTH).map(Mouth::name).toArray(String[]::new);
    public static final String[] MARKS = {"None", "Freckles", "Beauty spot", "Spot by the mouth", "Blush", "Plaster on the cheek", "Plaster on the nose", "Scar on the cheek", "Scar through the brow"};

    /** The plain underthings everybody has on, so nobody's ever bare. */
    static void under(Paint p) {
        p.wrap(Area.BODY, UNDER, 0, 23, 0xE9E6E0);
        for (Area l : LEGS) p.wrap(l, UNDER, 0, 9, 0x3A3D46);
        p.wrap(Area.BODY, UNDER, 20, 23, 0x3A3D46);
    }

    private static void px(Paint p, int x, int y, int rgb) {
        p.px(Area.HEAD, UNDER, FRONT, x, y, rgb);
    }

    static void face(Paint p, int kind, int eyes, int brows, int mouth, int mark) {
        int f = p.flesh, line = mul(mix(p.hair, 0x201820, 0.6f), 0.8f), white = mix(0xF8F5F0, f, 0.05f), blush = mix(f, 0xD86A5A, 0.22f), shade = mul(f, 0.86f);
        int under = mix(f, line, 0.4f), tired = mix(f, 0x5A3A58, 0.32f), crease = mul(f, 0.74f), iris = mix(eyes, 0xFFFFFF, 0.06f);
        Eye eye = EYES[Math.floorMod(kind, EYES.length)];
        Brow brow = BROW[Math.floorMod(brows, BROW.length)];
        for (int m = 0; m < 2; m++) {
            int s = m == 0 ? 1 : -1, o = m == 0 ? EYE_X : EYE_MIRROR + EYE_W - 1; // from the outer corner inwards
            for (int y = 0; y < EYE_H; y++) {
                String row = eye.rows()[y];
                if (m == 1) row = lit(row);
                for (int i = 0; i < EYE_W; i++) px(p, o + s * i, EYE_Y + y, switch (row.charAt(i)) {
                    case 'L' -> line;
                    case 'l' -> mix(line, f, 0.45f);
                    case 'W' -> white;
                    case 'w' -> mul(white, 0.84f);
                    case 'I' -> iris;
                    case 'D' -> mul(eyes, 0.58f);
                    case 'R' -> mul(mix(eyes, 0x50505A, 0.35f), 0.75f);
                    case 'B' -> mix(eyes, 0xFFFFFF, 0.36f);
                    case 'P' -> mul(eyes, 0.3f);
                    case 'H' -> 0xFFFFFF;
                    case 'h' -> mix(eyes, 0xFFFFFF, 0.72f);
                    case 's' -> shade;
                    case 'k' -> crease;
                    case 'u' -> under;
                    case 'b' -> tired;
                    default -> f;
                });
            }
            int hair = mix(line, p.hair, 0.5f);
            for (int y = 0; y < 3; y++) for (int i = 0; i < EYE_W; i++) {
                char c = brow.rows()[y].charAt(i);
                if (c != '.') px(p, o + s * i, BROW_Y + y, c == '#' ? hair : mix(hair, f, 0.45f));
            }
            px(p, o, 13, blush);
            px(p, o + s, 13, blush);
            lids(p, eye, m, f, line, tired);
        }
        px(p, 8, 11, mul(f, 0.88f));
        px(p, 8, 12, mul(f, 0.78f));
        px(p, 7, 12, mul(f, 0.92f));
        // the ears, and the shadow the jaw throws
        for (int side : new int[] {RIGHT, LEFT}) for (int y = 8; y <= 11; y++) for (int x = 7; x <= 8; x++) p.px(Area.HEAD, UNDER, side, x, y, y == 8 || x == 8 ? mul(f, 1.04f) : blush);
        for (int x = 0; x < 16; x++) px(p, x, 15, shade);
        int lip = mul(mix(f, 0x8C3A34, 0.5f), bright(f) > 110 ? 0.72f : 0.55f);
        Mouth say = MOUTH[Math.floorMod(mouth, MOUTH.length)];
        for (int y = 0; y < 2; y++) for (int x = 0; x < 6; x++) switch (say.rows()[y].charAt(x)) {
            case 'm' -> px(p, MOUTH_X + x, MOUTH_Y + y, lip);
            case 'n' -> px(p, MOUTH_X + x, MOUTH_Y + y, mix(lip, f, 0.5f));
            case 'i' -> px(p, MOUTH_X + x, MOUTH_Y + y, mix(f, 0xB0504C, 0.42f));
            case 'o' -> px(p, MOUTH_X + x, MOUTH_Y + y, 0xA8484A);
            case 'T' -> px(p, MOUTH_X + x, MOUTH_Y + y, white);
            default -> { }
        }
        mark(p, Math.floorMod(mark, MARKS.length), f, blush);
    }

    private static int bright(int rgb) {
        return ((rgb >> 16 & 255) * 3 + (rgb >> 8 & 255) * 6 + (rgb & 255)) / 10;
    }

    /** The light falls on both eyes from the same side: the other eye's iris is turned back round. */
    private static String lit(String row) {
        int a = 0, b = EYE_W - 1;
        while (a < EYE_W && "IDRBPHh".indexOf(row.charAt(a)) < 0) a++;
        while (b > a && "IDRBPHh".indexOf(row.charAt(b)) < 0) b--;
        if (a >= b || !row.substring(a, b + 1).chars().allMatch(c -> "IDRBPHh".indexOf(c) >= 0)) return row;
        return row.substring(0, a) + new StringBuilder(row.substring(a, b + 1)).reverse() + row.substring(b + 1);
    }

    /** The lids, over any kind of eye: half down (in the middle of what's open of this one), and shut, on a dark line that dips to the outer corner. */
    private static void lids(Paint p, Eye eye, int m, int f, int line, int tired) {
        int top = 0;
        while (top < EYE_H - 1 && eye.rows()[top + 1].chars().filter(c -> c == 'L').count() > 2) top++;
        while (top < EYE_H - 1 && eye.rows()[top].chars().filter(c -> c == 'L').count() < 3) top++;
        for (int shut = 1; shut <= 2; shut++) {
            Box lid = p.box(Limb.HEAD, (m == 0 ? EYE_X : EYE_MIRROR) / 2.0 - 4, EYE_Y / 2.0 - 8, -4.03, EYE_W / 2.0, EYE_H / 2.0, 0.02);
            int at = shut == 1 ? Math.min(3, Math.max(2, top + 1)) : 3;
            for (int y = 0; y < (shut == 1 ? at + 1 : EYE_H); y++) for (int i = 0; i < EYE_W; i++) {
                int c = y == at ? line : y == at - 1 ? mul(f, 0.88f) : y < at ? mul(f, 0.96f) : i == 0 ? mix(line, f, 0.35f) : eye.rows()[y].charAt(i) == 'b' ? tired : f;
                lid.px(FRONT, m == 0 ? i : EYE_W - 1 - i, y, c);
            }
            lid.when = shut;
        }
    }

    /** Something about a face that's only theirs. Never on the eyes. */
    private static void mark(Paint p, int mark, int f, int blush) {
        int spot = mix(mul(f, 0.5f), 0x2A1410, 0.4f), fleck = mix(mul(f, 0.78f), 0xA85A30, 0.25f), tape = 0xE3BE94, pad = 0xF3E2CB, scar = bright(f) > 150 ? mix(f, 0xB8524A, 0.5f) : mix(f, 0xE8A898, 0.55f);
        switch (mark) {
            case 1 -> {
                for (int[] q : new int[][] {{2, 12}, {4, 12}, {3, 13}, {5, 13}, {6, 12}, {9, 12}, {11, 12}, {13, 12}, {12, 13}, {10, 13}}) px(p, q[0], q[1], fleck);
            }
            case 2 -> px(p, 12, 12, spot);
            case 3 -> px(p, 11, 14, spot);
            case 4 -> {
                int hot = mix(f, 0xE0584E, 0.42f);
                for (int x : new int[] {2, 3, 4, 11, 12, 13}) px(p, x, 12, x == 2 || x == 13 ? blush : hot);
                for (int x : new int[] {2, 3, 4, 11, 12, 13}) px(p, x, 13, x == 4 || x == 11 ? blush : hot);
            }
            case 5 -> {
                Box b = p.box(Limb.HEAD, 1.35, -1.85, -4.14, 2.2, 1, 0.14).fill(tape);
                b.rect(FRONT, 1, 0, 2, 1, pad).turn(0, 0, -14).small();
            }
            case 6 -> {
                Box b = p.box(Limb.HEAD, -1.5, -2.2, -4.16, 3, 0.9, 0.16).fill(tape);
                b.rect(FRONT, 2, 0, 3, 1, pad).small();
            }
            case 7 -> {
                px(p, 2, 12, scar);
                px(p, 3, 13, scar);
                px(p, 4, 13, scar);
                px(p, 5, 14, mix(scar, f, 0.4f));
            }
            case 8 -> {
                px(p, 11, 2, mix(scar, f, 0.4f));
                px(p, 11, 3, scar);
                px(p, 11, 4, scar);
                px(p, 12, 5, scar);
                px(p, 12, 6, scar);
            }
            default -> { }
        }
    }
}
