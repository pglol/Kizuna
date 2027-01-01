package net.pglol.katamod.wear;

import java.util.Arrays;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;

/** Faces, drawn on the front of the head (16 x 16 half pixels: a whole Minecraft pixel is two each way, and that's what a face is drawn in). */
public final class Looks2D {
    private Looks2D() {}

    /**
     * Eyes. Every kind is drawn in the very same place and size: two by two whole pixels, where Minecraft's own are (EYE_W by EYE_H half
     * pixels, from EYE_X and EYE_MIRROR across, EYE_Y down), so the lids that blink, and anything an aura does to them later, fit them all.
     * Square blocks side by side, a straight line on top, a half pixel only for a glint or a pupil. Drawn as the body's right eye, the
     * outer side first; the left's the same, mirrored. W white, I iris, P pupil, H a glint, R an iris with no light in it, L the line of
     * the lid, k the lid itself, b a shadow from too little sleep, . skin. plain: one of the first family, as Minecraft does them.
     */
    public record Eye(String name, boolean plain, String... rows) { }

    public static final int EYE_X = 2, EYE_MIRROR = 10, EYE_Y = 8, EYE_W = 4, EYE_H = 4;
    public static final Eye[] EYES = {
        new Eye("Classic", true, "....", "....", "WWII", "WWII"),
        new Eye("Classic, tall", true, "WWII", "WWII", "WWII", "WWII"),
        new Eye("Classic, lined", true, "....", "LLLL", "WWII", "WWII"),
        new Eye("Classic, half shut", true, "....", "....", "LLLL", "WWII"),
        new Eye("Classic, dots", true, "....", "....", "..II", "..II"),
        new Eye("Classic, tall dots", true, "..II", "..II", "..II", "..II"),
        new Eye("Bright", false, "LLLL", "WWHI", "WWII", "WWII"),
        new Eye("Sharp", false, "LL..", "LLLL", "WWHI", "WWII"),
        new Eye("Fierce", false, "LL..", "WWLL", "WWPI", "WWII"),
        new Eye("Gentle", false, "..LL", "LLHI", "WWII", "WWII"),
        new Eye("Deep", false, "LLLL", "HIII", "IIII", "IIII"),
        new Eye("Half-lidded", false, "kkkk", "kkkk", "LLLL", "WWHI"),
        new Eye("Tired", false, "LLLL", "WWII", "WWII", "bbbb"),
        new Eye("Long-lashed", false, "LLLL", "LWHI", "LWII", ".WII"),
        new Eye("Sparkling", false, "LLLL", "WWHI", "WWII", "WWIH"),
        new Eye("Slit", false, "LLLL", "IPPI", "IPPI", "IPPI"),
        new Eye("Hollow", false, "LLLL", "WWRR", "WWRR", "WWWW"),
        new Eye("Calm", false, "....", "LLLL", "WWPI", "...."),
    };

    /** A pair of brows: straight bars in three rows (from BROW_Y down, a clear row between them and the eyes), the outer end first. */
    public record Brow(String name, String... rows) { }

    public static final int BROW_Y = 4;
    private static final Brow[] BROW = {
        new Brow("Level", "....", "....", "####"),
        new Brow("Thick", "....", "####", "####"),
        new Brow("Stern", "....", "##..", "..##"),
        new Brow("Thick and stern", "##..", "####", "..##"),
        new Brow("Worried", "....", "..##", "##.."),
        new Brow("Thick and worried", "..##", "####", "##.."),
        new Brow("Short", "....", "....", "..##"),
        new Brow("Short and thick", "....", "..##", "..##"),
        new Brow("Raised", "####", "....", "...."),
        new Brow("Notched", "....", "#.##", "#.##"),
        new Brow("None", "....", "....", "...."),
    };

    /** A mouth: three rows from (MOUTH_X, MOUTH_Y). m the line of it, i lip, o inside, T teeth. */
    public record Mouth(String name, String... rows) { }

    public static final int MOUTH_X = 4, MOUTH_Y = 12;
    private static final Mouth[] MOUTH = {
        new Mouth("Small", "........", "...mm...", "........"),
        new Mouth("Straight", "........", "..mmmm..", "........"),
        new Mouth("Wide", "........", "mmmmmmmm", "........"),
        new Mouth("Smile", "........", ".m....m.", ".mmmmmm."),
        new Mouth("Smirk", "........", "......mm", "..mmmm.."),
        new Mouth("Frown", "........", ".mmmmmm.", ".m....m."),
        new Mouth("Open", "..oooo..", "..oooo..", "........"),
        new Mouth("Grin", "..mmmm..", "..TTTT..", "..mmmm.."),
        new Mouth("Lips", "..iiii..", "..iiii..", "........"),
        new Mouth("One tooth", "........", "..mmmm..", "..T....."),
        new Mouth("None", "........", "........", "........"),
    };

    /** What the creator lists, in order. */
    public static final String[] BROWS = Arrays.stream(BROW).map(Brow::name).toArray(String[]::new), MOUTHS = Arrays.stream(MOUTH).map(Mouth::name).toArray(String[]::new);
    public static final String[] MARKS = {"None", "Freckles", "Blush", "Strong blush", "Spot under the eye", "Spot by the mouth", "Plaster on the cheek", "Plaster on the nose", "Scar on the cheek", "Scar over the nose", "Scar through the brow"};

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
        int f = p.flesh, line = mul(mix(p.hair, 0x201820, 0.6f), 0.8f), white = 0xF4F2EE;
        if (Math.abs(bright(eyes) - bright(f)) < 24) eyes = mul(eyes, bright(f) > 110 ? 0.6f : 0.42f); // (or brown eyes are lost in brown skin)
        Eye eye = EYES[Math.floorMod(kind, EYES.length)];
        Brow brow = BROW[Math.floorMod(brows, BROW.length)];
        for (int m = 0; m < 2; m++) {
            int s = m == 0 ? 1 : -1, o = m == 0 ? EYE_X : EYE_MIRROR + EYE_W - 1; // from the outer side inwards
            for (int y = 0; y < EYE_H; y++) {
                String row = m == 0 ? eye.rows()[y] : lit(eye.rows()[y]);
                for (int i = 0; i < EYE_W; i++) {
                    int c = switch (row.charAt(i)) {
                        case 'L' -> line;
                        case 'W' -> white;
                        case 'I' -> eyes;
                        case 'P' -> mix(mul(eyes, 0.4f), 0x101014, 0.3f);
                        case 'H' -> 0xFFFFFF;
                        case 'R' -> mul(mix(eyes, 0x5A5A62, 0.45f), 0.8f);
                        case 'k' -> mul(f, 0.84f);
                        case 'b' -> mix(f, 0x5A3A58, 0.34f);
                        default -> -1;
                    };
                    if (c >= 0) px(p, o + s * i, EYE_Y + y, c);
                }
            }
            for (int y = 0; y < 3; y++) for (int i = 0; i < EYE_W; i++) if (brow.rows()[y].charAt(i) == '#') px(p, o + s * i, BROW_Y + y, mix(line, p.hair, 0.5f));
            lids(p, eye, m, f, line);
        }
        int lip = mul(mix(f, 0x8C3A34, 0.45f), bright(f) > 110 ? 0.7f : 0.52f);
        Mouth say = MOUTH[Math.floorMod(mouth, MOUTH.length)];
        for (int y = 0; y < 3; y++) for (int x = 0; x < 8; x++) {
            char c = say.rows()[y].charAt(x);
            if (c != '.') px(p, MOUTH_X + x, MOUTH_Y + y, c == 'm' ? lip : c == 'i' ? mix(f, 0xA8484A, 0.45f) : c == 'o' ? 0x7E2F33 : white);
        }
        mark(p, Math.floorMod(mark, MARKS.length), f);
    }

    private static int bright(int rgb) {
        return ((rgb >> 16 & 255) * 3 + (rgb >> 8 & 255) * 6 + (rgb & 255)) / 10;
    }

    /** The light falls on both eyes from the same side: the other eye's iris is turned back round. */
    private static String lit(String row) {
        int a = 0;
        while (a < EYE_W && "IPHR".indexOf(row.charAt(a)) < 0) a++;
        return row.substring(0, a) + new StringBuilder(row.substring(a)).reverse();
    }

    /** The lids, over any kind of eye and just as wide as it: half down, and shut, on one straight line. */
    private static void lids(Paint p, Eye eye, int m, int f, int line) {
        boolean low = eye.rows()[1].chars().noneMatch(c -> "WIPR".indexOf(c) >= 0);
        for (int shut = 1; shut <= 2; shut++) {
            // (a hair's breadth over the top of the eye, or its line shows when it's looked down on)
            Box lid = p.box(Limb.HEAD, (m == 0 ? EYE_X : EYE_MIRROR) / 2.0 - 4, EYE_Y / 2.0 - 8.05, -4.03, EYE_W / 2.0, EYE_H / 2.0 + 0.1, 0.02);
            int at = shut == 2 ? 3 : low ? 2 : 1;
            for (int i = 0; i < EYE_W; i++) {
                int col = i;
                if (Arrays.stream(eye.rows()).allMatch(r -> r.charAt(col) == '.')) continue;
                for (int y = 0; y <= at; y++) lid.px(FRONT, m == 0 ? i : EYE_W - 1 - i, y, y == at ? line : f);
            }
            lid.when = shut;
        }
    }

    /** Something about a face that's only theirs. Never on the eyes. */
    private static void mark(Paint p, int mark, int f) {
        boolean pale = bright(f) > 110;
        int spot = mix(mul(f, 0.5f), 0x2A1410, 0.4f), fleck = mul(mix(f, 0xA85A30, 0.25f), pale ? 0.76f : 0.6f), tape = 0xDDB68A, pad = 0xF0E0C8, scar = pale ? mix(f, 0xB8524A, 0.45f) : mix(f, 0xE8A898, 0.5f);
        switch (mark) {
            case 1 -> {
                for (int x : new int[] {2, 4, 11, 13}) px(p, x, 12, fleck);
                for (int x : new int[] {3, 12}) px(p, x, 13, fleck);
            }
            case 2, 3 -> {
                int c = mix(f, 0xD8584C, mark == 2 ? 0.28f : 0.45f);
                for (int y = 12; y <= 13; y++) for (int x = 0; x < (mark == 2 ? 2 : 4); x++) {
                    px(p, (mark == 2 ? 2 : 0) + x, y, c);
                    px(p, 15 - (mark == 2 ? 2 : 0) - x, y, c);
                }
            }
            case 4 -> px(p, 12, 12, spot);
            case 5 -> px(p, 12, 14, spot);
            case 6 -> p.box(Limb.HEAD, 1.5, -2, -4.14, 2, 1, 0.14).fill(tape).rect(FRONT, 1, 0, 2, 1, pad);
            case 7 -> p.box(Limb.HEAD, -1, -3, -4.14, 2, 1, 0.14).fill(tape).rect(FRONT, 1, 0, 2, 1, pad);
            case 8 -> {
                for (int x = 1; x <= 4; x++) px(p, x, 13, scar);
                px(p, 2, 12, scar);
                px(p, 2, 14, scar);
            }
            case 9 -> {
                for (int x = 5; x <= 10; x++) px(p, x, 12, scar);
            }
            case 10 -> {
                for (int y = 3; y <= 7; y++) px(p, 11, y, scar);
            }
            default -> { }
        }
    }
}
