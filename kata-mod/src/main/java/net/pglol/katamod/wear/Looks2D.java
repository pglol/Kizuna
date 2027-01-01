package net.pglol.katamod.wear;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;

/** Faces, drawn on the front of the head (16 x 16). */
public final class Looks2D {
    private Looks2D() {}

    /**
     * Eyes. Every kind is drawn in the very same place and size (EYE_W by EYE_H half pixels, from EYE_X and EYE_MIRROR across, EYE_Y
     * down), so the lids that blink, and anything an aura does to them later, fit them all. Drawn as the body's right eye, the outer corner
     * first; the left's the same, mirrored. L lash, l a soft lash, W white, w white in shadow, I iris, D iris in shadow, B the bright of
     * it, P pupil, H the light in it, s shaded skin, . skin.
     */
    public record Eye(String name, String... rows) { }

    public static final int EYE_X = 2, EYE_MIRROR = 9, EYE_Y = 7, EYE_W = 5, EYE_H = 5;
    public static final Eye[] EYES = {
        new Eye("Bright", "LLLLL", "LwDDw", "WWHPW", "WWIDW", ".WBBs"),
        new Eye("Sharp", "L....", "LLLLL", "wwHPw", ".WIBs", "....."),
        new Eye("Sleepy", ".....", "lllll", "LLLLL", "WWHPw", ".sIBs"),
    };
    public static final String[] BROWS = {"Level"}, MOUTHS = {"Small"};

    /** The plain underthings everybody has on, so nobody's ever bare. */
    static void under(Paint p) {
        p.wrap(Area.BODY, UNDER, 0, 23, 0xE9E6E0);
        for (Area l : LEGS) p.wrap(l, UNDER, 0, 9, 0x3A3D46);
        p.wrap(Area.BODY, UNDER, 20, 23, 0x3A3D46);
    }

    private static void px(Paint p, int x, int y, int rgb) {
        p.px(Area.HEAD, UNDER, FRONT, x, y, rgb);
    }

    static void face(Paint p, int kind, int eyes, int brows, int mouth) {
        int f = p.flesh, line = mul(mix(p.hair, 0x201820, 0.6f), 0.8f), white = 0xF6F3EE, blush = mix(f, 0xD86A5A, 0.28f), shade = mul(f, 0.86f);
        Eye eye = EYES[Math.floorMod(kind, EYES.length)];
        for (int m = 0; m < 2; m++) {
            int s = m == 0 ? 1 : -1, o = m == 0 ? EYE_X : EYE_MIRROR + EYE_W - 1; // from the outer corner inwards
            for (int y = 0; y < EYE_H; y++) {
                char[] row = eye.rows()[y].toCharArray();
                // (the light's in the same side of both)
                if (m == 1) for (int i = 0; i < EYE_W - 1; i++) if (row[i] == 'H') {
                    row[i] = row[i + 1];
                    row[i + 1] = 'H';
                    break;
                }
                for (int i = 0; i < EYE_W; i++) px(p, o + s * i, EYE_Y + y, switch (row[i]) {
                    case 'L' -> line;
                    case 'l' -> mix(line, f, 0.55f);
                    case 'W' -> white;
                    case 'w' -> mul(white, 0.84f);
                    case 'I' -> eyes;
                    case 'D' -> mul(eyes, 0.55f);
                    case 'B' -> mix(eyes, 0xFFFFFF, 0.38f);
                    case 'P' -> mul(eyes, 0.3f);
                    case 'H' -> 0xFFFFFF;
                    case 's' -> shade;
                    default -> f;
                });
            }
            for (int i = 0; i < 4; i++) px(p, o + s * (i + 1), i == 3 ? 6 : 5, mix(line, p.hair, 0.5f));
            px(p, o, 13, blush);
            px(p, o + s, 13, blush);
            // the lids: half down, and shut on a dark line
            for (int shut = 1; shut <= 2; shut++) {
                Box lid = p.box(Limb.HEAD, (m == 0 ? EYE_X : EYE_MIRROR) / 2.0 - 4, EYE_Y / 2.0 - 8, -4.03, EYE_W / 2.0, EYE_H / 2.0, 0.02);
                int at = shut == 1 ? 2 : 3;
                for (int y = 0; y <= at; y++) for (int i = 0; i < EYE_W; i++) lid.px(FRONT, i, y, y == at ? line : y == at - 1 ? shade : mul(f, 0.95f));
                if (shut == 2) for (int i = 0; i < EYE_W; i++) lid.px(FRONT, i, 4, f);
                lid.when = shut;
            }
        }
        px(p, 8, 11, mul(f, 0.88f));
        px(p, 8, 12, mul(f, 0.8f));
        for (int x = 7; x <= 9; x++) px(p, x, 14, mul(mix(f, 0x8C3A34, 0.45f), x == 9 ? 0.95f : 0.85f));
        // the ears, and the shadow the jaw throws
        for (int side : new int[] {RIGHT, LEFT}) for (int y = 8; y <= 11; y++) for (int x = 7; x <= 8; x++) p.px(Area.HEAD, UNDER, side, x, y, y == 8 || x == 8 ? mul(f, 1.04f) : blush);
        for (int x = 0; x < 16; x++) px(p, x, 15, shade);
    }
}
