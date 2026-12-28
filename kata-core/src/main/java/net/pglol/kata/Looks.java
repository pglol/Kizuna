package net.pglol.kata;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

/**
 * What someone looks like, in one number: skin, hair, eyes, clothes and a colour of their own. The
 * screens draw the skin from it (client Faces). 0 is the plain karateka in a white gi. A look says
 * nothing about how they fight.
 */
public final class Looks {
    private Looks() {}

    /** Hair. */
    public static final int SHORT = 0, SPIKY = 1, LONG = 2, BOB = 3, UNDERCUT = 4, SHAVED = 5, FRINGE = 6, SWEPT = 7;
    /** Clothes: the school's (a gakuran, worn open, a blazer, a sailor top and skirt), then everyone else's. */
    public static final int GAKURAN = 0, GAKURAN_OPEN = 1, BLAZER = 2, SAILOR = 3, SUIT = 4, BLOUSE = 5, HOODIE = 6, TEE = 7,
        TRACKSUIT = 8, OVERALLS = 9, APRON = 10, CARDIGAN = 11, BOMBER = 12, GI = 13, DRESS = 14;
    /** Colours of their own (a tie, a hoodie, a crew's jacket). */
    public static final int RED = 0, BLUE = 1, GREEN = 2, GOLD = 3, PURPLE = 4, TEAL = 5, ORANGE = 6, PINK = 7, CREAM = 8, INK = 9, EARTH = 10, SLATE = 11;
    /** Hair colours: near black first, grey is 7. */
    public static final int GREY = 7;

    public static int of(int skin, int hair, int hairColour, int eyes, int outfit, int accent) {
        return 1 << 30 | skin & 7 | (hair & 7) << 3 | (hairColour & 15) << 6 | (eyes & 3) << 10 | (outfit & 15) << 12 | (accent & 15) << 16;
    }

    public static int skin(int l) { return l & 7; }
    public static int hair(int l) { return l >> 3 & 7; }
    public static int hairColour(int l) { return l >> 6 & 15; }
    public static int eyes(int l) { return l >> 10 & 3; }
    public static int outfit(int l) { return l >> 12 & 15; }
    public static int accent(int l) { return l >> 16 & 15; }

    /** Someone at random, in these clothes and this colour (-1: any). */
    public static int any(Random r, int outfit, int accent) {
        int hair = switch (outfit) {
            case SAILOR, BLOUSE, DRESS -> new int[] {LONG, BOB, FRINGE, LONG, BOB}[r.nextInt(5)];
            case CARDIGAN -> new int[] {SHORT, SHAVED, BOB, SWEPT}[r.nextInt(4)];
            case GAKURAN_OPEN, BOMBER -> new int[] {SPIKY, UNDERCUT, SWEPT, SHAVED, LONG, FRINGE}[r.nextInt(6)];
            default -> r.nextInt(8);
        };
        int colour = outfit == CARDIGAN ? GREY : r.nextInt(10) < 7 ? r.nextInt(3) : outfit == SUIT ? 1 : r.nextInt(10);
        int skin = r.nextInt(10) < 7 ? r.nextInt(3) : r.nextInt(5);
        return of(skin, hair, colour, r.nextInt(8) < 5 ? 0 : r.nextInt(4), outfit < 0 ? r.nextInt(15) : outfit, accent < 0 ? r.nextInt(12) : accent);
    }

    /** A height as a size: 1 is a player's. Kept to what a body can be and still fight fair. */
    public static float height(float size) {
        return MathHelper.clamp(size, 0.8f, 1.25f);
    }
}
