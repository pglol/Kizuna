package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.pglol.kata.Looks;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * The people's skins, drawn here from their look (see Looks): skin, hair, eyes and clothes, a 64 x 64
 * slim-armed skin each. Drawn once per look and kept (the ones not seen for longest let go).
 */
final class Faces {
    private Faces() {}

    private static final int MOST = 192;
    private static final Map<Integer, Identifier> DRAWN = new LinkedHashMap<>(64, 0.75f, true);

    private static final int[] SKIN = {0xF3D3B8, 0xE8BD98, 0xD3A077, 0xA9744F, 0x7A4E34};
    private static final int[] HAIR = {0x17151A, 0x2A211F, 0x4A3123, 0x7A4F2C, 0xB9803C, 0xE4C878, 0x8C2F2A, 0xB9B7B3, 0x3C4C7A, 0xD98AA6};
    private static final int[] ACCENT = {0xB8322B, 0x2F4E8C, 0x2F7A4C, 0xE0A64A, 0x6B3F8C, 0x2B8C8C, 0xD9713A, 0xD98AA6, 0xECE6DA, 0x25242A, 0x7A6A55, 0x8FA6B8};
    private static final int[] EYES = {0x3A2A20, 0x2E4A6B, 0x3B5A3A, 0x6B4A20};

    static Identifier of(int look) {
        Identifier id = DRAWN.get(look);
        if (id != null) return id;
        id = Identifier.of("kata_core", "faces/" + Integer.toHexString(look));
        var tm = MinecraftClient.getInstance().getTextureManager();
        NativeImage img = new NativeImage(64, 64, true);
        new Painter(img, look).paint();
        tm.registerTexture(id, new NativeImageBackedTexture(img));
        DRAWN.put(look, id);
        if (DRAWN.size() > MOST) {
            var it = DRAWN.entrySet().iterator();
            Identifier old = it.next().getValue();
            it.remove();
            tm.destroyTexture(old);
        }
        return id;
    }

    /** One face of a box: its corner on the skin, and its size. */
    private record Side(int x, int y, int w, int h) { }

    private static final int RIGHT = 0, FRONT = 1, LEFT = 2, BACK = 3, TOP = 4, BOTTOM = 5;

    private static final class Painter {
        final NativeImage img;
        final Random r;
        final int skin, hair, eyes, accent, outfit, style;

        Painter(NativeImage img, int look) {
            this.img = img;
            r = new Random(look * 31L);
            skin = SKIN[Looks.skin(look) % SKIN.length];
            hair = HAIR[Looks.hairColour(look) % HAIR.length];
            eyes = EYES[Looks.eyes(look) % EYES.length];
            accent = ACCENT[Looks.accent(look) % ACCENT.length];
            outfit = Looks.outfit(look);
            style = Looks.hair(look);
        }

        // The boxes: where each part starts on the skin, and its width, height and depth.
        static final int[] HEAD = {0, 0, 8, 8, 8}, HAT = {32, 0, 8, 8, 8}, BODY = {16, 16, 8, 12, 4}, COAT = {16, 32, 8, 12, 4},
            ARM_R = {40, 16, 3, 12, 4}, ARM_L = {32, 48, 3, 12, 4}, SLEEVE_R = {40, 32, 3, 12, 4}, SLEEVE_L = {48, 48, 3, 12, 4},
            LEG_R = {0, 16, 4, 12, 4}, LEG_L = {16, 48, 4, 12, 4}, TROUSER_R = {0, 32, 4, 12, 4}, TROUSER_L = {0, 48, 4, 12, 4};
        static final int[][] ARMS = {ARM_R, ARM_L}, LEGS = {LEG_R, LEG_L}, SLEEVES = {SLEEVE_R, SLEEVE_L}, SKIRTS = {TROUSER_R, TROUSER_L};

        static Side side(int[] b, int f) {
            int u = b[0], v = b[1], w = b[2], h = b[3], d = b[4];
            return switch (f) {
                case RIGHT -> new Side(u, v + d, d, h);
                case FRONT -> new Side(u + d, v + d, w, h);
                case LEFT -> new Side(u + d + w, v + d, d, h);
                case BACK -> new Side(u + d + w + d, v + d, w, h);
                case TOP -> new Side(u + d, v, w, d);
                default -> new Side(u + d + w, v, w, d);
            };
        }

        static int mul(int rgb, float k) {
            int a = Math.min(255, Math.round((rgb >> 16 & 255) * k)), b = Math.min(255, Math.round((rgb >> 8 & 255) * k)), c = Math.min(255, Math.round((rgb & 255) * k));
            return a << 16 | b << 8 | c;
        }

        void px(int x, int y, int rgb) {
            img.setColor(x, y, 0xFF000000 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16 & 255);
        }

        /** A pixel on a face (from its top left), if it's on it. */
        void on(int[] b, int f, int x, int y, int rgb) {
            Side s = side(b, f);
            if (x >= 0 && y >= 0 && x < s.w && y < s.h) px(s.x + x, s.y + y, rgb);
        }

        /** Rows y0 to y1 of a box all round, softly shaded (lighter in the middle of a face, darker behind and at the hem). */
        void wrap(int[] b, int y0, int y1, int rgb) {
            for (int f = RIGHT; f <= BACK; f++) {
                Side s = side(b, f);
                for (int y = y0; y <= y1 && y < s.h; y++)
                    for (int x = 0; x < s.w; x++) {
                        float k = (f == BACK ? 0.94f : f == FRONT ? 1.02f : 0.97f) - (x == 0 || x == s.w - 1 ? 0.05f : 0) - 0.06f * y / s.h + (r.nextFloat() - 0.5f) * 0.05f;
                        px(s.x + x, s.y + y, mul(rgb, k));
                    }
            }
            if (y0 == 0) cap(b, TOP, rgb);
            if (y1 >= b[3] - 1) cap(b, BOTTOM, mul(rgb, 0.8f));
        }

        void cap(int[] b, int f, int rgb) {
            Side s = side(b, f);
            for (int y = 0; y < s.h; y++) for (int x = 0; x < s.w; x++) px(s.x + x, s.y + y, mul(rgb, 0.98f + (r.nextFloat() - 0.5f) * 0.05f));
        }

        void paint() {
            wrap(HEAD, 0, 7, skin);
            for (int[] a : ARMS) wrap(a, 0, 11, skin);
            for (int[] l : LEGS) wrap(l, 0, 11, skin);
            wrap(BODY, 0, 11, skin);
            face();
            hair();
            clothes();
        }

        void face() {
            // Eyes two high with a lid over them, white to the outside; brows; a hint of nose and mouth.
            int lid = mul(hair, 0.75f), white = 0xF4F1EA;
            for (int m = 0; m < 2; m++) {
                int in = m == 0 ? 2 : 5, outX = m == 0 ? 1 : 6;
                on(HEAD, FRONT, in, 3, lid);
                on(HEAD, FRONT, outX, 3, lid);
                on(HEAD, FRONT, in, 4, eyes);
                on(HEAD, FRONT, outX, 4, white);
                on(HEAD, FRONT, in, 5, mul(eyes, 1.5f));
                on(HEAD, FRONT, outX, 5, mul(white, 0.92f));
            }
            on(HEAD, FRONT, 3, 6, mul(skin, 0.86f));
            on(HEAD, FRONT, 3, 7, mul(skin, 0.72f));
            on(HEAD, FRONT, 4, 7, mul(skin, 0.76f));
        }

        /** Hair on the head itself: a cap down to a row on the sides and the back, a fringe in front. */
        void crop(int sides, int back, int fringe, int rgb) {
            cap(HEAD, TOP, rgb);
            for (int f : new int[] {RIGHT, LEFT})
                for (int x = 0; x < 8; x++) {
                    int behind = f == RIGHT ? 7 - x : x; // 0 by the face .. 7 at the back
                    for (int y = 0; y < Math.min(8, sides + (behind + 1) / 3); y++) on(HEAD, f, f == RIGHT ? 7 - behind : behind, y, strand(rgb));
                }
            for (int x = 0; x < 8; x++) {
                for (int y = 0; y < back; y++) on(HEAD, BACK, x, y, strand(rgb));
                for (int y = 0; y < fringe + (r.nextInt(3) == 0 ? 1 : 0) && y < 3; y++) on(HEAD, FRONT, x, y, strand(rgb));
            }
        }

        int strand(int rgb) {
            return mul(rgb, 0.86f + r.nextFloat() * 0.3f);
        }

        void hair() {
            switch (style) {
                case Looks.SPIKY -> {
                    crop(3, 6, 1, hair);
                    cap(HAT, TOP, hair);
                    for (int f = RIGHT; f <= BACK; f++)
                        for (int x = 0; x < 8; x++) for (int y = 0; y < (f == FRONT ? 1 + (x * 5 + 1) % 3 : 2 + (x * 3 + f) % 4); y++) on(HAT, f, x, y, strand(hair));
                }
                case Looks.LONG -> {
                    crop(8, 8, 2, hair);
                    for (int x = 0; x < 8; x++) for (int y = 0; y < 8; y++) on(HAT, BACK, x, y, strand(hair));
                    for (int y = 1; y < 8; y++) for (int x = 0; x < 6; x++) {
                        on(HAT, RIGHT, x, y, strand(hair));
                        on(HAT, LEFT, 7 - x, y, strand(hair));
                    }
                    on(HAT, FRONT, 0, 3, strand(hair)); on(HAT, FRONT, 7, 3, strand(hair));
                    on(HAT, FRONT, 0, 4, strand(hair)); on(HAT, FRONT, 7, 4, strand(hair));
                }
                case Looks.BOB -> {
                    crop(6, 7, 2, hair);
                    cap(HAT, TOP, hair);
                    for (int y = 0; y < 6; y++) for (int x = 0; x < 8; x++) {
                        on(HAT, BACK, x, y, strand(hair));
                        if (x < 6) {
                            on(HAT, RIGHT, x, y, strand(hair));
                            on(HAT, LEFT, 7 - x, y, strand(hair));
                        }
                    }
                }
                case Looks.UNDERCUT -> {
                    crop(4, 5, 0, mul(hair, 1.25f));
                    cap(HAT, TOP, hair);
                    for (int f = RIGHT; f <= BACK; f++) for (int x = 0; x < 8; x++) for (int y = 0; y < (f == FRONT ? (x < 5 ? 2 : 1) : 2); y++) on(HAT, f, x, y, strand(hair));
                }
                case Looks.SHAVED -> crop(3, 4, 1, mix(skin, hair, 0.45f));
                case Looks.FRINGE -> {
                    crop(5, 6, 2, hair);
                    cap(HAT, TOP, hair);
                    for (int x = 0; x < 8; x++) for (int y = 0; y < (x < 4 ? 4 - x / 2 : 2); y++) on(HAT, FRONT, x, y, strand(hair));
                }
                case Looks.SWEPT -> {
                    crop(4, 7, 1, hair);
                    cap(HAT, TOP, mul(hair, 1.1f));
                    for (int x = 0; x < 8; x++) for (int y = 0; y < 5; y++) on(HAT, BACK, x, y, strand(hair));
                    for (int x = 0; x < 5; x++) for (int y = 0; y < 3; y++) {
                        on(HAT, RIGHT, x, y, strand(hair));
                        on(HAT, LEFT, 7 - x, y, strand(hair));
                    }
                }
                default -> crop(4, 6, 1, hair);
            }
        }

        static int mix(int a, int b, float k) {
            int x = 0;
            for (int s = 0; s <= 16; s += 8) x |= Math.round((a >> s & 255) * (1 - k) + (b >> s & 255) * k) << s;
            return x;
        }

        void sleeves(int rgb, int to) {
            for (int[] a : ARMS) wrap(a, 0, to, rgb);
        }

        void trousers(int rgb, int to, int shoe) {
            for (int[] l : LEGS) {
                if (to >= 0) wrap(l, 0, to, rgb);
                wrap(l, 10, 11, shoe);
            }
            wrap(BODY, 10, 11, rgb);
        }

        /** A skirt: over the top of the legs, standing a little off them. */
        void skirt(int rgb, int to) {
            for (int[] l : SKIRTS) {
                wrap(l, 0, to, rgb);
                for (int f = RIGHT; f <= BACK; f++) for (int x = 0; x < 4; x += 2) for (int y = 0; y <= to; y++) on(l, f, x, y, mul(rgb, 0.82f));
            }
            for (int[] l : LEGS) wrap(l, 0, 1, mul(rgb, 0.7f));
            wrap(BODY, 9, 11, rgb);
        }

        void line(int[] b, int x, int y0, int y1, int rgb) {
            for (int y = y0; y <= y1; y++) on(b, FRONT, x, y, rgb);
        }

        /** Open at the front over a shirt: the shirt showing in a V, and a tie down it (or -1). */
        void lapels(int shirt, int tie) {
            for (int y = 0; y < 5; y++) for (int x = 3 - (4 - y) / 2; x <= 4 + (4 - y) / 2; x++) on(BODY, FRONT, x, y, shirt);
            if (tie >= 0) for (int y = 0; y < 6; y++) {
                on(BODY, FRONT, 3, y, tie);
                on(BODY, FRONT, 4, y, mul(tie, 0.85f));
            }
        }

        void clothes() {
            int black = 0x1D1C22, white = 0xF0EDE6, navy = 0x252F4A, grey = 0x5C5F68, brown = 0x4A3226, denim = 0x3B527A;
            switch (outfit) {
                case Looks.GAKURAN, Looks.GAKURAN_OPEN -> {
                    wrap(BODY, 0, 11, black);
                    sleeves(black, 10);
                    trousers(black, 9, 0x2B2420);
                    if (outfit == Looks.GAKURAN) {
                        for (int y = 1; y < 11; y += 3) on(BODY, FRONT, 4, y, 0xE0B64A);
                        for (int x = 2; x < 6; x++) on(BODY, FRONT, x, 0, 0x34333C);
                    } else { // worn open over a shirt of their crew's colour
                        for (int y = 0; y < 11; y++) for (int x = 2; x < 6; x++) on(BODY, FRONT, x, y, mul(accent, 0.92f + 0.02f * (x + y) % 3));
                        wrap(COAT, 11, 11, black);
                        for (int x = 1; x < 7; x++) for (int y = 2; y < 4; y++) on(BODY, BACK, x, y, accent);
                    }
                }
                case Looks.BLAZER -> {
                    wrap(BODY, 0, 11, navy);
                    sleeves(navy, 10);
                    trousers(grey, 9, brown);
                    lapels(white, accent);
                    on(BODY, FRONT, 6, 3, 0xE0B64A);
                }
                case Looks.SAILOR -> {
                    wrap(BODY, 0, 11, white);
                    sleeves(white, 8);
                    skirt(navy, 5);
                    for (int[] l : LEGS) {
                        wrap(l, 6, 9, navy);
                        wrap(l, 10, 11, brown);
                    }
                    for (int f : new int[] {FRONT, BACK}) for (int x = 0; x < 8; x++) for (int y = 0; y < (f == BACK ? 3 : x < 2 || x > 5 ? 3 : 1); y++) on(BODY, f, x, y, navy);
                    on(BODY, FRONT, 3, 3, accent); on(BODY, FRONT, 4, 3, accent); on(BODY, FRONT, 3, 4, accent); on(BODY, FRONT, 4, 4, mul(accent, 0.8f));
                }
                case Looks.SUIT -> {
                    int c = r.nextBoolean() ? 0x2E3038 : 0x3A3A44;
                    wrap(BODY, 0, 11, c);
                    sleeves(c, 10);
                    trousers(c, 9, 0x1A1614);
                    lapels(white, accent);
                }
                case Looks.BLOUSE -> {
                    wrap(BODY, 0, 11, mix(white, accent, 0.25f));
                    sleeves(mix(white, accent, 0.25f), 9);
                    skirt(mul(accent, 0.7f), 4);
                    for (int[] l : LEGS) wrap(l, 10, 11, black);
                }
                case Looks.HOODIE -> {
                    wrap(BODY, 0, 11, accent);
                    sleeves(accent, 10);
                    trousers(denim, 9, white);
                    for (int x = 1; x < 7; x++) on(BODY, FRONT, x, 7, mul(accent, 0.75f));
                    on(BODY, FRONT, 3, 1, white); on(BODY, FRONT, 4, 1, white); on(BODY, FRONT, 3, 2, white); on(BODY, FRONT, 4, 3, white);
                    for (int x = 0; x < 8; x++) for (int y = 0; y < 3; y++) on(COAT, BACK, x, y, mul(accent, 0.85f));
                }
                case Looks.TEE -> {
                    wrap(BODY, 0, 11, accent);
                    sleeves(accent, 3);
                    trousers(0x8C7F66, 5, white);
                    for (int x = 2; x < 6; x++) on(BODY, FRONT, x, 4, mul(accent, 1.4f));
                }
                case Looks.TRACKSUIT -> {
                    wrap(BODY, 0, 11, accent);
                    sleeves(accent, 10);
                    trousers(accent, 9, white);
                    line(BODY, 4, 0, 10, white);
                    for (int[][] set : new int[][][] {ARMS, LEGS}) for (int y = 0; y < 10; y++) {
                        on(set[0], RIGHT, 2, y, white);
                        on(set[1], LEFT, 1, y, white);
                    }
                }
                case Looks.OVERALLS -> {
                    wrap(BODY, 0, 11, mul(accent, 0.9f));
                    sleeves(mul(accent, 0.9f), 9);
                    trousers(denim, 9, brown);
                    wrap(BODY, 5, 11, denim);
                    for (int f : new int[] {FRONT, BACK}) for (int y = 0; y < 5; y++) {
                        on(BODY, f, 1, y, denim);
                        on(BODY, f, 6, y, denim);
                    }
                }
                case Looks.APRON -> {
                    wrap(BODY, 0, 11, white);
                    sleeves(white, 6);
                    trousers(black, 9, black);
                    for (int x = 1; x < 7; x++) for (int y = 2; y < 12; y++) on(BODY, FRONT, x, y, mul(accent, 1 - 0.01f * y));
                    for (int[] l : SKIRTS) for (int x = 0; x < 4; x++) for (int y = 0; y < 5; y++) on(l, FRONT, x, y, mul(accent, 0.9f));
                    for (int x = 0; x < 8; x++) on(BODY, BACK, x, 7, accent);
                }
                case Looks.CARDIGAN -> {
                    wrap(BODY, 0, 11, mix(accent, 0x8C7F66, 0.5f));
                    sleeves(mix(accent, 0x8C7F66, 0.5f), 10);
                    trousers(0x57503F, 9, brown);
                    for (int y = 0; y < 11; y++) for (int x = 3; x < 5; x++) on(BODY, FRONT, x, y, white);
                }
                case Looks.BOMBER -> {
                    wrap(BODY, 0, 11, accent);
                    sleeves(mul(accent, 0.8f), 10);
                    trousers(black, 9, white);
                    line(BODY, 3, 0, 10, black); line(BODY, 4, 0, 10, 0xB9B7B3);
                    for (int f = RIGHT; f <= BACK; f++) for (int x = 0; x < 8; x++) on(BODY, f, x, 11, black);
                    for (int x = 1; x < 7; x++) for (int y = 2; y < 8; y++) if ((x + y) % 4 != 0) on(BODY, BACK, x, y, white); // the crew's mark
                }
                case Looks.GI -> {
                    wrap(BODY, 0, 11, white);
                    sleeves(white, 8);
                    trousers(white, 9, skin);
                    for (int y = 0; y < 6; y++) on(BODY, FRONT, 2 + y / 2, y, mul(white, 0.8f));
                    on(BODY, FRONT, 4, 0, skin); on(BODY, FRONT, 3, 0, skin); on(BODY, FRONT, 4, 1, skin);
                    for (int f = RIGHT; f <= BACK; f++) for (int x = 0; x < 8; x++) on(BODY, f, x, 8, accent);
                    line(BODY, 4, 8, 10, accent);
                }
                default -> { // a dress
                    wrap(BODY, 0, 11, accent);
                    sleeves(accent, 4);
                    skirt(accent, 7);
                    for (int[] l : LEGS) wrap(l, 10, 11, brown);
                }
            }
        }
    }
}
