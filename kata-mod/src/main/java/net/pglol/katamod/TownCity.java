package net.pglol.katamod;

import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.util.math.Direction;

import java.util.Random;

import static net.pglol.katamod.Town.*;

/**
 * The old town centre north of the school: two blocks of Japanese city, shops at street
 * level, homes and offices over them, a covered shopping street through the middle, alleys behind, and one
 * running ground over the roofs. Nothing here is marked: the way is the ducts, tanks, boards, hoardings,
 * wires and scaffolds a city has anyway. Neighbouring roofs are a storey or two apart at most, seven or eight across, with
 * something built out over most of that.
 *
 * All of this is in the plan's own offsets (0 to 86), as if the lanes were four or five wide; x() and z() say where that is, with the lanes
 * between the buildings opened out (see SX, SZ). A block on the plan is four rows (z from its north edge): A 2-17 facing the street, B 22-37 and C 48-63
 * facing the arcade (38-47), D 68-84 facing the school road; five columns, see COL.
 */
final class TownCity {
    private TownCity() {}

    static final int[][] ROW = {{2, 17}, {22, 37}, {48, 63}, {68, 84}};
    static final int[][] COL = {{2, 14}, {19, 32}, {38, 49}, {54, 67}, {73, 84}};
    private static final Direction[] FACES = {Direction.NORTH, Direction.SOUTH, Direction.NORTH, Direction.SOUTH};
    /** Storeys, by block, row and column (0: something else stands there). */
    static final int[][][] FLOORS = {
        {{0, 0, 6, 7, 6}, {0, 0, 5, 6, 4}, {6, 5, 6, 5, 4}, {5, 6, 7, 5, 4}},
        {{6, 5, 7, 6, 7}, {5, 5, 6, 7, 5}, {4, 4, 5, 0, 6}, {6, 4, 5, 4, 5}}};
    static final int BASE = G - 1;
    /** The arcade's glass roof (you can run along it). */
    static final int GLASS = G + 9;

    /** The run from home to school goes over these: clear roofs, nothing built up on them but what's on the way. */
    private static boolean onRun(int b, int row, int col) {
        return b == 1 ? row == 0 && col >= 1 && col <= 3 || row == 1 && col == 1 || row == 2 && col <= 1 : row >= 2 && col == 4;
    }

    /** Where feet stand on that building's roof. */
    static int stand(int b, int row, int col) {
        return BASE + 4 * FLOORS[b][row][col] + 1;
    }

    /** The lanes on the plan, {first, last}, and how much wider each is built than it's drawn. */
    private static final int[][] LX = {{15, 18}, {33, 37}, {50, 53}, {68, 72}}, LZ = {{18, 21}, {38, 47}, {64, 67}};
    private static final int SX = 3, SZ = 4;

    private static int spread(int off, int[][] lanes, int by) {
        int add = 0;
        for (int[] l : lanes) {
            if (off >= l[1]) add += by;
            else if (off > l[0]) add += Math.round(by * (off - l[0]) / (float) (l[1] - l[0]));
        }
        return off + add;
    }

    static int x(int b, int off) { return lx(b + 1) + spread(off, LX, SX); }
    static int z(int off) { return lz(0) + spread(off, LZ, SZ); }
    /** The same, for somewhere in the middle of a block. */
    static double x(int b, double off) { return x(b, (int) Math.floor(off)) + off - Math.floor(off); }
    static double z(double off) { return z((int) Math.floor(off)) + off - Math.floor(off); }

    static void plan() {
        for (int b = 0; b < 2; b++) {
            int bb = b;
            JOBS.add(() -> ground(bb));
            for (int row = 0; row < 4; row++)
                for (int col = 0; col < 5; col++) {
                    if (FLOORS[b][row][col] == 0) continue;
                    int r = row, c = col;
                    JOBS.add(() -> building(bb, r, c));
                }
            JOBS.add(() -> arcade(bb));
            JOBS.add(() -> life(bb));
        }
        JOBS.add(() -> TownWorks.landmark(x(0, 2), z(2)));
        JOBS.add(TownCity::shrine);
        JOBS.add(TownCity::ways);
        JOBS.add(TownCity::run);
    }

    /** After the school's up: the gantry over the road onto its roof. */
    static void planLate() {
        JOBS.add(TownCity::gantry);
    }

    // ------------------------------------------------------------------ the ground

    private static void ground(int b) {
        int x0 = x(b, 0), z0 = z(0);
        for (int dx = 0; dx < LOT; dx++)
            for (int dz = 0; dz < LOT; dz++) {
                int zz = z0 + dz;
                boolean arcade = zz >= z(38) && zz <= z(47);
                BlockState st = arcade ? (dx + dz) % 4 == 0 ? s(Blocks.POLISHED_GRANITE) : zz == z(42) || zz == z(42) + 1 ? s(Blocks.SMOOTH_SANDSTONE) : s(Blocks.POLISHED_DIORITE)
                    : dz % 6 == 0 && dx % 6 == 0 ? s(Blocks.POLISHED_ANDESITE) : s(Blocks.SMOOTH_STONE);
                boolean alley = zz >= z(18) && zz <= z(21) || zz >= z(64) && zz <= z(67);
                if (alley) st = (dx * 7 + dz * 13) % 11 == 0 ? s(Blocks.CRACKED_STONE_BRICKS) : dz % 4 == 3 ? s(Blocks.GRAVEL) : s(Blocks.ANDESITE);
                set(x0 + dx, BASE, z0 + dz, st);
            }
    }

    // ------------------------------------------------------------------ a building

    /** wall, band (slab edges and rim), roof. */
    private record Look(Block wall, Block band, Block roof, Block rim) { }

    /** What city buildings here are faced with: small tiles, white, cream, buff, brown or slate, or plain concrete; the floor lines only a shade off it. */
    private static final Look[] LOOKS = {
        new Look(Blocks.QUARTZ_BRICKS, Blocks.SMOOTH_QUARTZ, Blocks.SMOOTH_QUARTZ, Blocks.SMOOTH_QUARTZ_SLAB),
        new Look(Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_STONE, Blocks.WHITE_CONCRETE, Blocks.SMOOTH_STONE_SLAB),
        new Look(Blocks.END_STONE_BRICKS, Blocks.SMOOTH_SANDSTONE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_SANDSTONE_SLAB),
        new Look(Blocks.BRICKS, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.SMOOTH_STONE_SLAB),
        new Look(Blocks.WHITE_CONCRETE, Blocks.SMOOTH_QUARTZ, Blocks.SMOOTH_QUARTZ, Blocks.SMOOTH_QUARTZ_SLAB),
        new Look(Blocks.MUD_BRICKS, Blocks.PACKED_MUD, Blocks.WHITE_CONCRETE, Blocks.MUD_BRICK_SLAB),
        new Look(Blocks.TUFF_BRICKS, Blocks.POLISHED_TUFF, Blocks.LIGHT_GRAY_CONCRETE, Blocks.POLISHED_TUFF_SLAB),
        new Look(Blocks.GRAY_CONCRETE, Blocks.POLISHED_DEEPSLATE, Blocks.WHITE_CONCRETE, Blocks.SMOOTH_STONE_SLAB)};

    /** Who's upstairs: a board each on the sign out over the street. */
    private static final String[][] TENANTS = {{"歯科", "Dental"}, {"カラオケ", "Karaoke"}, {"学習塾", "Cram School"}, {"法律事務所", "Law Office"}, {"整体", "Bodywork"}, {"麻雀", "Mahjong"},
        {"不動産", "Realty"}, {"英会話", "English"}, {"美容室", "Hair"}, {"空手", "Karate"}, {"内科", "Clinic"}, {"質屋", "Pawn"}};
    private static final int RIBBON = 0, OFFICE = 1, FLATS = 2, TILED = 3;

    /** Is that a window, on a front W wide (u along it, fy up the storey)? The same from both ends in, always. */
    private static boolean window(int kind, int u, int W, int fy) {
        int e = Math.min(u, W - 1 - u);
        boolean middle = Math.abs(2 * u - (W - 1)) <= 1;
        return switch (kind) {
            case RIBBON -> fy >= 2 && e >= 1;                       // one long band of glass a floor
            case OFFICE -> fy >= 1 && e % 3 != 0;                   // glass floor to ceiling between piers
            case FLATS -> fy >= 1 && fy <= 2 && e >= 2 && !middle;  // sliding doors onto the balcony, a pair of flats a floor
            default -> fy >= 2 && (e == 2 || e == 3 || e >= 5);     // windows two by two in the tiles
        };
    }

    private static final Block[] NEON = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.LIME_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.BLUE_CONCRETE};
    private static final Block[] CLOTH = {Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.GREEN_WOOL, Blocks.ORANGE_WOOL, Blocks.WHITE_WOOL, Blocks.PURPLE_WOOL};
    /** What's at street level: its name on the sign, and which room it is. */
    private static final String[][] TRADES = {{"ラーメン", "Ramen Tora"}, {"コンビニ", "Hinode Mart"}, {"ゲーム", "Game Zero"}, {"居酒屋", "Izakaya Oni"}, {"洗濯", "Coin Laundry"},
        {"本", "Used Books"}, {"喫茶", "Kissa Luna"}, {"薬", "Drugs"}, {"寿司", "Sushi Maru"}, {"靴", "Shoes"}};

    static void building(int b, int row, int col) {
        long seed = 9001L + b * 1009L + row * 131L + col * 17L;
        Random r = new Random(seed);
        r.nextInt();
        int x0 = x(b, COL[col][0]), x1 = x(b, COL[col][1]), z0 = z(ROW[row][0]), z1 = z(ROW[row][1]);
        frame(FACES[row], x0, z0, x1, z1);
        int W = x1 - x0 + 1, D = z1 - z0 + 1, F = FLOORS[b][row][col], top = BASE + 4 * F;
        Look k = LOOKS[Math.floorMod(b * 3 + row * 5 + col * 3, LOOKS.length)];
        boolean home = b == 1 && row == 0 && col == 4, run = onRun(b, row, col), street = row == 0 || row == 3;
        boolean house = home || !run && r.nextInt(5) < 4;
        int faces = home ? FLATS : house ? r.nextBoolean() ? FLATS : TILED : r.nextBoolean() ? RIBBON : OFFICE;
        BlockState wall = s(k.wall), band = s(k.band), clear = s(house ? Blocks.LIGHT_GRAY_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS), drawn = s(Blocks.WHITE_STAINED_GLASS);
        // The shell. All of it flush: glass, floor lines and wall in one plane, so there's nothing to catch a foot on from the roof to the street.
        lbox(0, BASE, 0, W - 1, BASE, D - 1, s(Blocks.SMOOTH_STONE));
        for (int y = BASE + 1; y <= top; y++) {
            int fy = (y - BASE) % 4, L = (y - BASE) / 4;
            for (int u = 0; u < W; u++) {
                boolean shut = Math.floorMod(seed + L * 7L + (u < W / 2 ? 0 : 3), house ? 3 : 6) == 0; // (curtains across, or the blinds down)
                ls(u, y, 0, fy == 0 ? band : window(faces, u, W, fy) ? shut ? drawn : clear : wall);
                // Behind: the kitchens' and bathrooms' windows, frosted; the stairs' one long slot of glass.
                boolean slot = u == W - 4 && y > BASE + 4 && y < top;
                ls(u, y, D - 1, slot ? clear : fy == 0 ? band : fy >= 2 && (u == 2 || u == 3 || u == W - 9 && W > 12 || u == W - 8 && W > 12) ? drawn : wall);
            }
            // The sides: blank, as they are with next door that close, but for one window by the front corner where people live.
            for (int v = 1; v < D - 1; v++) {
                BlockState f = fy == 0 ? band : house && L > 0 && fy >= 2 && (v == 2 || v == 3) ? clear : wall;
                ls(0, y, v, f);
                ls(W - 1, y, v, f);
            }
        }
        // Floors, lights, the wall between the front room and the back, and the stairs' own walls.
        for (int L = 0; L <= F; L++) {
            int y = BASE + 4 * L;
            lbox(1, y, 1, W - 2, y, D - 2, L == F ? s(k.roof) : L == 0 ? s(Blocks.POLISHED_ANDESITE) : s(Blocks.SMOOTH_STONE));
            if (L > 0) for (int[] at : new int[][] {{3, 4}, {W - 4, 4}, {3, D - 4}}) ls(at[0], y, at[1], s(Blocks.SEA_LANTERN));
            if (L == F) break;
            lbox(1, y + 1, D - 8, W - 2, y + 3, D - 8, s(Blocks.WHITE_CONCRETE));
            lbox(W - 6, y + 1, D - 8, W - 6, y + 3, D - 2, s(Blocks.WHITE_CONCRETE));
            lbox(2, y + 1, D - 8, 3, y + 2, D - 8, AIR);
        }
        int levels = house ? F : F - 1;
        if (levels > 0) stairs(W, D, levels, house, k);
        for (int L = 0; L < F; L++) {
            int y = BASE + 4 * L, v = L % 2 == 0 ? D - 7 : D - 2;
            if (L <= levels) lbox(W - 6, y + 1, v, W - 6, y + 2, v, AIR);
        }
        // The way in from behind.
        lbox(W - 3, BASE + 1, D - 1, W - 3, BASE + 2, D - 1, AIR);
        shopfront(W, F, r, b * 7 + row * 3 + col, street, faces == FLATS ? 0 : run ? 1 : 2);
        for (int L = 0; L < F; L++) {
            int y = BASE + 4 * L;
            if (home && L == F - 1) homeRoom(y, W, D);
            else if (L == 0) shop(Math.floorMod(home ? 0 : b * 7 + row * 3 + col, TRADES.length), y, W, D, r);
            else rooms(house ? r.nextInt(2) : 2 + r.nextInt(6), y, W, D, r);
            kitchen(L == 0, y, W, D, r);
        }
        // Balconies up the front, one long one a floor: solid fronts, a board between next door's and yours, bedding out over the edge to air.
        if (faces == FLATS) {
            BlockState rail = s(new Block[] {Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_STAINED_GLASS}[r.nextInt(3)]);
            Block[] futon = {Blocks.WHITE_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.PINK_WOOL};
            for (int L = 1; L < F; L++) {
                int y = BASE + 4 * L;
                lbox(1, y, -1, W - 2, y, -1, band);
                lbox(1, y + 1, -1, W - 2, y + 1, -1, rail);
                for (int u = 1; u < W - 1; u++) if (Math.abs(2 * u - (W - 1)) <= 1) lbox(u, y + 1, -1, u, y + 3, -1, wall);
                if (r.nextInt(3) == 0) {
                    int u = r.nextBoolean() ? 2 : W - 4;
                    lbox(u, y + 1, -1, u + 1, y + 1, -1, s(futon[r.nextInt(3)]));
                }
            }
        }
        // Services keep to the back corner of each side (air conditioners on their brackets, a foot on the way up); the rest of the wall's bare.
        for (int L = 1; L < F; L++)
            for (int side : new int[] {-1, W}) {
                if (r.nextInt(3) == 0) continue;
                int y = BASE + 4 * L + 1;
                ls(side, y, D - 2, s(Blocks.WHITE_CONCRETE));
                ls(side, y, D - 1, s(Blocks.LIGHT_GRAY_CONCRETE));
            }
        if (r.nextInt(2) == 0) for (int y = G; y <= top; y++) ls(W, y, D - 3, axis(Blocks.CHAIN, Direction.Axis.Y));
        rim(W, D, top, k, !run && faces == FLATS);
        if (!run) roof(W, D, top, house, home, (row + col) % 2 == 0, r);
    }

    /** The stairs up the back corner, and (house) the little house they come out of on the roof. */
    private static void stairs(int W, int D, int levels, boolean house, Look k) {
        int u = W - 5, v0 = D - 6, top = BASE + 4 * levels;
        TownWorks.stairwell(u, v0, BASE, levels, 4, Blocks.STONE_BRICK_STAIRS, s(Blocks.SMOOTH_STONE));
        if (!house) {
            lbox(u, top + 4, D - 7, W - 2, top + 4, D - 2, s(k.roof)); // (the roof goes on over them)
            return;
        }
        lwalls(W - 6, top + 1, D - 8, W - 1, top + 3, D - 1, s(k.wall));
        lbox(W - 6, top + 4, D - 8, W - 1, top + 4, D - 1, s(k.band));
        int v = levels % 2 == 0 ? D - 7 : D - 2;
        lbox(W - 6, top + 1, v, W - 6, top + 2, v, AIR);
        ls(W - 7, top + 3, v, s(Blocks.SEA_LANTERN));
    }

    /** The shop's open front: the shutter up, an awning or split curtains, its name over it, and (out: how far) the building's sign, end on over the street, a board for everyone upstairs. */
    private static void shopfront(int W, int F, Random r, int n, boolean street, int out) {
        String[] name = TRADES[Math.floorMod(n, TRADES.length)];
        Block neon = NEON[Math.floorMod(n, NEON.length)], cloth = CLOTH[Math.floorMod(n * 5, CLOTH.length)];
        lbox(1, BASE + 1, 0, W - 2, BASE + 3, 0, s(Blocks.GLASS));
        lbox(1, BASE + 1, 0, 1, BASE + 3, 0, s(Blocks.STRIPPED_DARK_OAK_LOG));
        lbox(W - 2, BASE + 1, 0, W - 2, BASE + 3, 0, s(Blocks.STRIPPED_DARK_OAK_LOG));
        int m = W / 2;
        lbox(m - 2, BASE + 1, 0, m + 1, BASE + 2, 0, AIR);
        lbox(m - 2, BASE + 3, 0, m + 1, BASE + 3, 0, s(cloth)); // the curtain over the door
        lbox(1, BASE + 4, 0, W - 2, BASE + 4, 0, s(neon));
        for (int u = 1; u < W - 1; u++) if (r.nextInt(6) > 0) ls(u, BASE + 4, -1, slab(u % 2 == 0 ? Blocks.SMOOTH_QUARTZ_SLAB : Blocks.CUT_RED_SANDSTONE_SLAB, false));
        sign(fx(m - 1, -1), BASE + 3, fz(m - 1, -1), Blocks.DARK_OAK_WALL_SIGN, front, "", name[0], name[1]);
        ls(m - 3, BASE + 3, -1, lantern(true));
        ls(m + 2, BASE + 3, -1, lantern(true));
        // The sign.
        int from = street ? BASE + 7 : GLASS + 3, to = BASE + 4 * F - 1;
        if (out == 0 || to - from < 4) return;
        int su = r.nextBoolean() ? 1 : W - 2, boards = Math.min(4, (to - from) / 2), h = from + boards * 2;
        for (int d = 1; d <= out; d++) {
            for (int y = from; y < h; y++) ls(su, y, -d, s(Blocks.SMOOTH_QUARTZ));
            ls(su, h, -d, s(neon));
            ls(su, from - 1, -d, s(neon));
        }
        for (int i = 0; i < boards; i++) {
            String[] who = TENANTS[Math.floorMod(n * 3 + i * 5, TENANTS.length)];
            int y = from + i * 2 + 1;
            for (int s = -1; s <= 1; s += 2) sign(fx(su + s, -out), y, fz(su + s, -out), i % 2 == 0 ? Blocks.CRIMSON_WALL_SIGN : Blocks.WARPED_WALL_SIGN, s > 0 ? right : left(), who[0], who[1], "", (i + 2) + "F");
        }
    }

    // ------------------------------------------------------------------ rooms (the front one: u 1..W-2, v 1..D-9)

    private static void shop(int kind, int y, int W, int D, Random r) {
        int V = D - 9, y1 = y + 1, y2 = y + 2;
        switch (kind) {
            case 0, 8 -> { // a counter with stools, the kitchen behind it
                lbox(1, y1, V - 2, W - 4, y1, V - 2, s(Blocks.SPRUCE_PLANKS));
                lbox(1, y2, V - 2, W - 4, y2, V - 2, slab(kind == 0 ? Blocks.SPRUCE_SLAB : Blocks.BIRCH_SLAB, false));
                for (int u = 1; u <= W - 4; u += 2) ls(u, y1, V - 3, s(Blocks.OAK_FENCE));
                for (int u = 1; u <= W - 4; u += 2) ls(u, y1, V - 3, stair(Blocks.DARK_OAK_STAIRS, front, false));
                for (int u = 1; u < W - 4; u++) ls(u, y1, V, u % 3 == 0 ? s(Blocks.CAULDRON) : u % 3 == 1 ? facing(Blocks.SMOKER, front) : s(Blocks.SMOOTH_STONE));
                for (int u = 2; u < W - 4; u += 3) ls(u, y + 3, V - 2, lantern(true));
                for (int u = 2; u < W - 2; u += 4) table(u, y1, 2, Blocks.SPRUCE_FENCE);
            }
            case 1, 7 -> { // shelves in rows, fridges down the side, the till by the door
                for (int u = 3; u < W - 4; u += 3) lbox(u, y1, 3, u, y2, V - 1, r.nextBoolean() ? s(Blocks.CHISELED_BOOKSHELF) : s(Blocks.BARREL));
                lbox(W - 2, y1, 2, W - 2, y2, V, s(Blocks.LIGHT_BLUE_STAINED_GLASS));
                lbox(1, y1, 1, 1, y1, 3, s(Blocks.WHITE_CONCRETE));
                ls(1, y2, 2, s(Blocks.OBSERVER));
            }
            case 2 -> { // two rows of machines
                for (int u = 2; u < W - 2; u += 2)
                    for (int v : new int[] {3, V}) {
                        ls(u, y1, v, s(NEON[r.nextInt(NEON.length)]));
                        ls(u, y2, v, s(r.nextBoolean() ? Blocks.VERDANT_FROGLIGHT : Blocks.PEARLESCENT_FROGLIGHT));
                        ls(u, y + 3, v, s(Blocks.BLACK_CONCRETE));
                        ls(u, y1, v - 1, stair(Blocks.CRIMSON_STAIRS, front, false));
                    }
            }
            case 3 -> { // low tables on a straw floor
                lbox(1, y, 3, W - 2, y, V, s(Blocks.BAMBOO_MOSAIC));
                for (int u = 2; u < W - 2; u += 4)
                    for (int v = 4; v <= V; v += 3) {
                        lbox(u, y1, v, u + 1, y1, v, slab(Blocks.DARK_OAK_SLAB, false));
                        ls(u, y + 3, v, lantern(true));
                    }
                lbox(W - 2, y1, 1, W - 2, y1, 5, s(Blocks.DARK_OAK_PLANKS));
                for (int v = 1; v <= 5; v++) ls(W - 2, y2, v, v % 2 == 0 ? s(Blocks.DECORATED_POT) : s(Blocks.BREWING_STAND));
            }
            case 4 -> { // washers down both sides, a bench between
                for (int v = 2; v <= V; v++) for (int u : new int[] {1, W - 2}) {
                    ls(u, y1, v, facing(Blocks.BLAST_FURNACE, u == 1 ? right : left()));
                    ls(u, y2, v, s(Blocks.WHITE_CONCRETE));
                }
                lbox(4, y1, 4, W - 5, y1, 4, slab(Blocks.BIRCH_SLAB, false));
            }
            case 5 -> { // walls of books
                for (int u = 2; u < W - 2; u += 3) lbox(u, y1, 3, u, y + 3, V, s(Blocks.BOOKSHELF));
                ls(W - 2, y1, 1, s(Blocks.LECTERN));
            }
            case 6 -> { // a cafe
                for (int u = 2; u < W - 2; u += 4) for (int v = 2; v < V; v += 3) table(u, y1, v, Blocks.DARK_OAK_FENCE);
                lbox(1, y1, V, W - 4, y1, V, s(Blocks.DARK_OAK_PLANKS));
                for (int u = 1; u < W - 4; u += 2) ls(u, y2, V, u % 4 == 1 ? s(Blocks.BREWING_STAND) : s(Blocks.FLOWER_POT));
            }
            default -> { // racks and a bench
                for (int u : new int[] {1, W - 2}) lbox(u, y1, 2, u, y2, V, s(Blocks.CHISELED_BOOKSHELF));
                lbox(4, y1, 3, W - 5, y1, 3, s(Blocks.GRAY_WOOL));
                lbox(4, y1, V - 1, W - 5, y1, V - 1, s(Blocks.WHITE_CONCRETE));
            }
        }
    }

    private static void table(int u, int y, int v, Block leg) {
        ls(u, y, v, s(leg));
        ls(u, y + 1, v, s(Blocks.SPRUCE_PRESSURE_PLATE));
        ls(u - 1, y, v, stair(Blocks.SPRUCE_STAIRS, left(), false));
        ls(u + 1, y, v, stair(Blocks.SPRUCE_STAIRS, right, false));
    }

    private static void bed(int u, int y, int v, Block bed, Direction head) {
        BlockState st = bed.getDefaultState().with(BedBlock.FACING, head);
        setExact(fx(u, v), y, fz(u, v), st.with(BedBlock.PART, BedPart.FOOT));
        setExact(fx(u, v) + head.getOffsetX(), y, fz(u, v) + head.getOffsetZ(), st.with(BedBlock.PART, BedPart.HEAD));
    }

    private static void rooms(int kind, int y, int W, int D, Random r) {
        int V = D - 9, y1 = y + 1, y2 = y + 2, m = W / 2;
        switch (kind) {
            case 0, 1 -> { // two small homes: straw floors, a low table, bedding, a television, a kitchen
                lbox(1, y, 1, W - 2, y, V, s(kind == 0 ? Blocks.BAMBOO_MOSAIC : Blocks.BIRCH_PLANKS));
                lbox(m, y1, 1, m, y + 3, V, s(Blocks.WHITE_CONCRETE));
                lbox(m, y1, V - 1, m, y2, V - 1, AIR);
                for (int a : new int[] {1, m + 1}) {
                    int e = a == 1 ? m - 1 : W - 2;
                    lbox(a + 1, y1, 3, a + 2, y1, 3, slab(Blocks.SPRUCE_SLAB, false));
                    bed(e, y1, V - 2, r.nextBoolean() ? Blocks.WHITE_BED : Blocks.LIGHT_BLUE_BED, back());
                    ls(a, y1, V, s(Blocks.BOOKSHELF));
                    ls(a, y1, V - 1, s(Blocks.SMOOTH_STONE));
                    ls(a, y2, V - 1, s(Blocks.BLACK_CONCRETE));
                    ls(e, y1, 1, s(Blocks.POTTED_BAMBOO));
                }
            }
            case 2, 3 -> { // an office
                lbox(1, y, 1, W - 2, y, V, s(Blocks.GRAY_CONCRETE));
                for (int v = 2; v <= V - 1; v += 3) for (int u = 2; u < W - 2; u++) {
                    ls(u, y1, v, slab(Blocks.BIRCH_SLAB, true));
                    if (u % 2 == 0) {
                        ls(u, y2, v, s(Blocks.BLACK_STAINED_GLASS_PANE));
                        ls(u, y1, v + 1, stair(Blocks.DARK_OAK_STAIRS, back(), false));
                    }
                }
            }
            case 4 -> { // an evening school: desks facing a board
                lbox(1, y, 1, W - 2, y, V, s(Blocks.OAK_PLANKS));
                lbox(1, y2, 2, 1, y + 3, V - 1, s(Blocks.GREEN_TERRACOTTA));
                for (int u = 4; u < W - 2; u += 2) for (int v = 2; v < V; v += 2) {
                    ls(u, y1, v, slab(Blocks.BIRCH_SLAB, true));
                    ls(u + 1, y1, v, stair(Blocks.OAK_STAIRS, right, false));
                }
            }
            case 5 -> { // karaoke: a sofa round the wall, a screen, coloured light
                lbox(1, y, 1, W - 2, y, V, s(Blocks.PURPLE_CONCRETE));
                for (int u = 2; u < W - 2; u++) ls(u, y1, V, stair(Blocks.CRIMSON_STAIRS, back(), false));
                lbox(m - 1, y2, 1, m + 1, y2, 1, s(Blocks.BLACK_CONCRETE));
                lbox(m - 1, y1, 4, m + 1, y1, 4, slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
                ls(2, y + 3, 3, s(Blocks.PEARLESCENT_FROGLIGHT));
                ls(W - 3, y + 3, 3, s(Blocks.VERDANT_FROGLIGHT));
            }
            case 6 -> { // a small dojo: a mat, a rack, a bag on a chain
                lbox(1, y, 1, W - 2, y, V, s(Blocks.OAK_PLANKS));
                lbox(2, y, 2, W - 3, y, V - 1, s(Blocks.BAMBOO_MOSAIC));
                ls(W - 3, y + 3, V - 1, s(Blocks.CHAIN));
                ls(W - 3, y2, V - 1, s(Blocks.RED_WOOL));
                lbox(1, y1, 2, 1, y1, 4, s(Blocks.CHISELED_BOOKSHELF));
            }
            default -> { // moving in, or out
                for (int n = 0; n < 7; n++) {
                    int u = 1 + r.nextInt(W - 2), v = 1 + r.nextInt(V);
                    ls(u, y1, v, s(Blocks.BARREL));
                    if (r.nextInt(3) == 0) ls(u, y2, v, s(Blocks.BARREL));
                }
            }
        }
    }

    /** Behind: a kitchen or a storeroom on one side, clear to the stairs. */
    private static void kitchen(boolean shop, int y, int W, int D, Random r) {
        for (int v = D - 6; v <= D - 3; v++) ls(1, y + 1, v, shop ? s(Blocks.BARREL) : v == D - 5 ? s(Blocks.CAULDRON) : s(Blocks.SMOOTH_STONE));
        if (!shop) {
            ls(1, y + 2, D - 3, s(Blocks.WHITE_CONCRETE));
            ls(1, y + 2, D - 4, facing(Blocks.SMOKER, right));
        }
    }

    /** Home: the top floor over the ramen shop. One room: a bed, a desk by the window, a punch bag, a school bag by the door. */
    private static void homeRoom(int y, int W, int D) {
        int V = D - 9, y1 = y + 1, y2 = y + 2;
        lbox(1, y, 1, W - 2, y, V, s(Blocks.BAMBOO_MOSAIC));
        lbox(1, y, 1, W - 2, y, 1, s(Blocks.OAK_PLANKS));
        bed(1, y1, V - 1, Blocks.RED_BED, back());
        lbox(1, y1, 2, 1, y1, 3, slab(Blocks.SPRUCE_SLAB, true));
        ls(1, y2, 2, s(Blocks.BLACK_STAINED_GLASS_PANE));
        ls(2, y1, 2, stair(Blocks.SPRUCE_STAIRS, right, false));
        lbox(5, y1, 4, 6, y1, 5, slab(Blocks.SPRUCE_SLAB, false));
        for (int v = 4; v <= V; v++) ls(W - 2, y1, v, s(Blocks.BOOKSHELF));
        ls(W - 2, y2, 5, s(Blocks.POTTED_BAMBOO));
        ls(W - 4, y + 3, 2, s(Blocks.CHAIN));
        ls(W - 4, y2, 2, s(Blocks.RED_WOOL));
        ls(5, y + 3, 4, lantern(true));
        ls(4, y1, V, s(Blocks.DECORATED_POT));
        sign(fx(6, V), y2, fz(6, V), Blocks.SPRUCE_WALL_SIGN, front, "Late again?", "Stairs. Roof.", "Run.");
    }

    // ------------------------------------------------------------------ roofs

    /** A low edge all round (a step, not a wall: you can go straight off it, and down), or a rail along the front where there are balconies under it. */
    private static void rim(int W, int D, int top, Look k, boolean rail) {
        lwalls(0, top + 1, 0, W - 1, top + 1, D - 1, slab(k.rim, false));
        for (int u = 1; u < W - 1; u++) for (int v = 1; v < D - 1; v++) if ((u + v * 3) % 23 == 0) ls(u, top, v, s(Blocks.SMOOTH_STONE));
        if (rail) lbox(1, top + 1, 0, W - 2, top + 1, 0, s(Blocks.IRON_BARS));
    }

    private static void roof(int W, int D, int top, boolean house, boolean home, boolean open, Random r) {
        int y = top + 1, V = house ? D - 9 : D - 3;
        if (home) {
            // Washing out, a crate to sit on, a bag to hit.
            washing(2, y, 2, W - 4);
            ls(W - 3, y, 5, s(Blocks.BARREL));
            return;
        }
        // Every other roof's left open, the width of it, to fight on or just to stand and look; the rest have one thing on them, two at the most.
        if (open) return;
        for (int n = 0, v = 2; n < 2 && v < V; n++, v += 5) {
            switch (r.nextInt(7)) {
                case 0 -> { // a bank of air conditioners: over it
                    for (int u = 2; u < W - 4; u += 3) {
                        lbox(u, y, v, u + 1, y, v, s(Blocks.LIGHT_GRAY_CONCRETE));
                        ls(u, y, v + 1, s(Blocks.GRAY_CONCRETE));
                        ls(u + 1, y, v + 1, s(Blocks.GRAY_CONCRETE));
                    }
                }
                case 1 -> { // a duct from side to side: over it
                    lbox(1, y, v, W - 3, y, v, s(Blocks.WAXED_CUT_COPPER));
                    ls(1, y + 1, v, s(Blocks.WAXED_CUT_COPPER));
                }
                case 2 -> tank(3 + r.nextInt(Math.max(1, W - 8)), y, v);
                case 3 -> hoarding(2, W - 3, y, v, r);
                case 4 -> washing(2, y, v, W - 4);
                case 5 -> { // a skylight
                    lbox(3, y, v, W - 5, y, v + 1, s(Blocks.LIGHT_BLUE_STAINED_GLASS));
                }
                default -> { // somebody's garden
                    for (int u = 2; u < W - 3; u += 2) {
                        ls(u, y, v, s(Blocks.COMPOSTER));
                        ls(u, y + 1, v, leaves(r.nextBoolean() ? Blocks.AZALEA_LEAVES : Blocks.FLOWERING_AZALEA_LEAVES));
                    }
                }
            }
        }
        if (r.nextInt(3) == 0) lbox(1, y, D - 2, 1, y + 3 + r.nextInt(3), D - 2, s(Blocks.IRON_BARS)); // an aerial
    }

    /** A water tank on legs: under it, or up it. */
    private static void tank(int u, int y, int v) {
        for (int du : new int[] {0, 3}) for (int dv : new int[] {0, 3}) lbox(u + du, y, v + dv, u + du, y + 1, v + dv, s(Blocks.POLISHED_BLACKSTONE_WALL));
        lbox(u, y + 2, v, u + 3, y + 4, v + 3, s(Blocks.WAXED_OXIDIZED_CUT_COPPER));
        lbox(u, y + 5, v, u + 3, y + 5, v + 3, slab(Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB, false));
    }

    /** A lit hoarding on a frame, a block clear of the roof. */
    private static void hoarding(int u0, int u1, int y, int v, Random r) {
        Block a = NEON[r.nextInt(NEON.length)];
        ls(u0, y, v, s(Blocks.IRON_BARS));
        ls(u1, y, v, s(Blocks.IRON_BARS));
        for (int u = u0; u <= u1; u++) for (int k = 1; k <= 4; k++) ls(u, y + k, v, k == 1 || k == 4 ? s(Blocks.WHITE_CONCRETE) : (u - u0) % 4 == 2 ? s(Blocks.WHITE_CONCRETE) : s(a));
    }

    private static void washing(int u0, int y, int v, int u1) {
        for (int u : new int[] {u0, u1}) lbox(u, y, v, u, y + 2, v, s(Blocks.BIRCH_FENCE));
        Block[] c = {Blocks.WHITE_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.WHITE_WOOL, Blocks.PINK_WOOL};
        for (int u = u0 + 1; u < u1; u++) ls(u, y + 2, v, u % 2 == 0 ? s(c[u % c.length]) : s(Blocks.BIRCH_FENCE));
    }

    // ------------------------------------------------------------------ the arcade

    private static void arcade(int b) {
        int x0 = x(b, 0), x1 = x(b, 86), za = z(38), zb = z(47);
        for (int x = x0; x <= x1; x++) {
            boolean rib = (x - x0) % 6 == 0;
            for (int z = za; z <= zb; z++) set(x, GLASS, z, rib || z == za || z == zb ? s(Blocks.WHITE_CONCRETE) : (x + z) % 9 == 0 ? s(Blocks.LIGHT_BLUE_STAINED_GLASS) : s(Blocks.GLASS));
            if (rib) for (int z : new int[] {za + 2, zb - 2}) {
                set(x, GLASS - 1, z, s(Blocks.CHAIN));
                set(x, GLASS - 2, z, s((x - x0) % 12 == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.RED_WOOL));
            }
        }
        // A gate at each end with its name on it.
        for (int x : new int[] {x0, x1}) {
            box(x, G, za, x, GLASS, za, s(Blocks.RED_CONCRETE));
            box(x, G, zb, x, GLASS, zb, s(Blocks.RED_CONCRETE));
            box(x, GLASS - 2, za, x, GLASS + 1, zb, s(Blocks.RED_CONCRETE));
            box(x, GLASS - 1, za + 2, x, GLASS, zb - 2, s(Blocks.WHITE_CONCRETE));
            Direction out = x == x0 ? Direction.WEST : Direction.EAST;
            sign(x + out.getOffsetX(), GLASS - 1, za + 4, Blocks.CRIMSON_WALL_SIGN, out, "日の出商店街", "Hinode", "Shopping Street");
        }
        // Up off the roof again: pipes on the walls both sides.
        for (int c : new int[] {1, 3}) for (int row : new int[] {1, 2}) {
            if (FLOORS[b][row][c] == 0) continue;
            int px = x(b, COL[c][0] + 2), pz = row == 1 ? za : zb;
            for (int y = GLASS + 1; y <= stand(b, row, c) - 1; y++) set(px, y, pz, axis(Blocks.CHAIN, Direction.Axis.Y));
        }
        Random r = new Random(77 + b);
        for (int x = x0 + 9; x < x1 - 6; x += 13) {
            TownWorks.vending(x, za, Direction.SOUTH, r);
            // (against the shops, never down the middle: the whole width of it's for running, or for a fight)
            TownWorks.bench(x + 5, zb, Direction.NORTH);
        }
    }

    /** Alleys and corners: bins, crates, bicycles' worth of clutter, lamps, lanterns on wires. */
    private static void life(int b) {
        Random r = new Random(501 + b);
        for (int az : new int[] {19, 65})
            for (int dx = 4; dx < 83; dx += 5 + r.nextInt(5)) {
                int x = x(b, dx), z = z(az - 1) + 1, far = z(az + 2); // (against the walls, both sides: down the middle's clear)
                switch (r.nextInt(4)) {
                    case 0 -> {
                        box(x, G, z - 1, x + 1, G, z - 1, s(Blocks.GREEN_TERRACOTTA));
                        box(x, G + 1, z - 1, x + 1, G + 1, z - 1, slab(Blocks.DARK_OAK_SLAB, false));
                    }
                    case 1 -> {
                        set(x, G, far, s(Blocks.BARREL));
                        set(x + 1, G, far, s(Blocks.BARREL));
                        set(x, G + 1, far, s(Blocks.BARREL));
                    }
                    case 2 -> TownWorks.postLamp(x, far);
                    default -> TownWorks.vending(x, z - 1, Direction.SOUTH, r);
                }
            }
        // Lanterns on a line over the alleys (too low to be in a runner's way).
        for (int az : new int[] {18, 64})
            for (int dx = 10; dx < 82; dx += 16) {
                int x = x(b, dx);
                for (int z = z(az); z <= z(az + 3); z++) set(x, G + 6, z, axis(Blocks.CHAIN, Direction.Axis.Z));
                set(x, G + 5, z(az) + 2, lantern(true));
                set(x, G + 5, z(az + 3) - 2, lantern(true));
            }
        // Ways up from the street (a pipe and whatever sticks out of the wall).
        for (int[] at : new int[][] {{1, 1}, {3, 1}, {2, 3}, {0, 3}}) {
            int row = at[1], col = at[0];
            if (FLOORS[b][row][col] == 0) continue;
            int cx = x(b, COL[col][1]), cz = z(ROW[row][0] + 5);
            TownWorks.climb(cx, cz, Direction.EAST, stand(b, row, col), 4);
        }
    }

    private static void shrine() {
        int x0 = x(1, 54), z0 = z(48), xm = x0 + 7;
        Random r = new Random(33);
        box(x0, BASE, z0, x0 + 13, BASE, z0 + 15, s(Blocks.GRASS_BLOCK));
        box(xm - 1, BASE, z0, xm + 1, BASE, z0 + 9, s(Blocks.STONE_BRICKS));
        for (int side : new int[] {-3, 3}) box(xm + side, G, z0 + 1, xm + side, G + 5, z0 + 1, s(Blocks.RED_CONCRETE));
        box(xm - 3, G + 4, z0 + 1, xm + 3, G + 4, z0 + 1, s(Blocks.RED_CONCRETE));
        box(xm - 5, G + 6, z0 + 1, xm + 5, G + 6, z0 + 1, s(Blocks.POLISHED_BLACKSTONE));
        // The hall.
        box(xm - 3, G, z0 + 10, xm + 3, G, z0 + 14, s(Blocks.SPRUCE_PLANKS));
        for (int dx : new int[] {-3, 3}) for (int dz : new int[] {10, 14}) box(xm + dx, G + 1, z0 + dz, xm + dx, G + 3, z0 + dz, s(Blocks.STRIPPED_MANGROVE_LOG));
        box(xm - 2, G + 1, z0 + 14, xm + 2, G + 3, z0 + 14, s(Blocks.WHITE_TERRACOTTA));
        for (int k = 0; k <= 3; k++) box(xm - 5 + k, G + 4 + k, z0 + 9 + Math.min(k, 2), xm + 5 - k, G + 4 + k, z0 + 15 - Math.min(k, 2), s(k == 3 ? Blocks.POLISHED_BLACKSTONE : Blocks.DARK_PRISMARINE));
        set(xm, G + 1, z0 + 12, s(Blocks.BELL));
        for (int dz : new int[] {4, 8}) for (int side : new int[] {-3, 3}) {
            set(xm + side, G, z0 + dz, s(Blocks.STONE_BRICK_WALL));
            set(xm + side, G + 1, z0 + dz, lantern(false));
        }
        TownWorks.tree(x0 + 2, z0 + 6, 2, r);
        TownWorks.tree(x0 + 12, z0 + 6, 2, r);
    }

    // ------------------------------------------------------------------ ways across

    /** A chain strung from a to b along an axis at height y, on a post at each end standing on what's under it. */
    private static void strung(int x0, int z0, int x1, int z1, int y, int foot) {
        boolean alongX = z0 == z1;
        box(x0, y, z0, x1, y, z1, axis(Blocks.CHAIN, alongX ? Direction.Axis.X : Direction.Axis.Z));
        box(x0, foot, z0, x0, y, z0, s(Blocks.LIGHT_GRAY_CONCRETE));
        box(x1, foot, z1, x1, y, z1, s(Blocks.LIGHT_GRAY_CONCRETE));
    }

    /** Off the run to school: more of the same, for whoever's roaming. */
    private static void ways() {
        // Chains strung over the arcade between roofs of much the same height.
        for (int[] c : new int[][] {{0, 2}, {0, 3}, {0, 4}, {1, 2}, {1, 4}}) {
            int lo = Math.min(stand(c[0], 1, c[1]), stand(c[0], 2, c[1]));
            strung(x(c[0], COL[c[1]][0]), z(42), x(c[0], COL[c[1]][1]), z(42), lo + 3, GLASS + 1);
        }
        // Over the middle street at its north end: a beam, and chains hanging off it, one to the next.
        int st = stand(1, 0, 0), zc = z(9);
        box(-17, st + 12, zc, 17, st + 12, zc, s(Blocks.YELLOW_CONCRETE));
        for (int x : new int[] {-17, 17}) for (int dz : new int[] {-4, 4}) box(x, st, zc + dz, x, st + 12, zc + dz, s(Blocks.YELLOW_CONCRETE));
        for (int x : new int[] {-17, 17}) box(x, st + 12, zc - 4, x, st + 12, zc + 4, s(Blocks.YELLOW_CONCRETE));
        for (int x : new int[] {-11, -4, 4, 11}) box(x, st + 1, zc, x, st + 11, zc, axis(Blocks.CHAIN, Direction.Axis.Y));
        // The lanes: from every roof to the next one along, and over the alleys, unless the run goes that way.
        for (int b = 0; b < 2; b++) for (int row = 0; row < 4; row++) for (int col = 0; col < 5; col++) {
            if (col < 4 && !(onRun(b, row, col) && (onRun(b, row, col + 1) || col == 3))) join(b, row, col, row, col + 1);
            if (row % 2 == 0 && !(onRun(b, row, col) && onRun(b, row + 1, col))) join(b, row, col, row + 1, col);
        }
    }

    /**
     * Two roofs either side of a lane. The lanes are too wide to just jump, so there's always something built out over them: planks laid right
     * across, a grating walkway, or a jetty out from each side with a jump left in the middle. Two storeys down, the higher one's jetty is enough.
     */
    private static void join(int b, int row, int col, int row2, int col2) {
        if (FLOORS[b][row][col] == 0 || FLOORS[b][row2][col2] == 0) return;
        int a = stand(b, row, col), c = stand(b, row2, col2), low = Math.min(a, c), kind = Math.floorMod(b * 5 + row * 3 + col * 7 + row2, 3);
        if (Math.abs(a - c) > 8) return;
        boolean alongX = row == row2;
        // (clear of the little houses the stairs come out of: those are at the back, over the alleys)
        int at = alongX ? row % 2 == 0 ? z(ROW[row][0] + 5) : z(ROW[row][1] - 6) : x(b, COL[col][0] + 3);
        int e1 = alongX ? x(b, COL[col][1]) : z(ROW[row][1]), e2 = alongX ? x(b, COL[col2][0]) : z(ROW[row2][0]);
        if (Math.abs(a - c) == 8) jetty(alongX, a > c ? e1 : e2, a > c ? 1 : -1, 3, at, at + 2, Math.max(a, c));
        else if (kind == 1) {
            jetty(alongX, e1, 1, 2, at, at + 2, a);
            jetty(alongX, e2, -1, e2 - e1 - 7, at, at + 2, c);
        } else {
            boolean planks = kind == 0;
            for (int p = e1; p <= e2; p++) for (int w = 0; w < (planks ? 2 : 3); w++) {
                boolean edge = p == e1 || p == e2;
                if (edge && (p == e1 ? a : c) == low) lay(alongX, p, low, at + w, AIR);
                if (!edge) lay(alongX, p, low - 1, at + w, planks ? s(Blocks.SPRUCE_PLANKS) : grate());
            }
        }
    }

    private static void lay(boolean alongX, int p, int y, int w, BlockState st) {
        if (alongX) set(p, y, w, st);
        else set(w, y, p, st);
    }

    /** Boards out from the roof edge e (stood on at y), `out` blocks the way `dir` goes, from wa to wb across, on brackets; the edge itself open behind them. */
    private static void jetty(boolean alongX, int e, int dir, int out, int wa, int wb, int y) {
        for (int w = wa; w <= wb; w++) {
            lay(alongX, e, y, w, AIR);
            for (int k = 1; k <= out; k++) lay(alongX, e + dir * k, y - 1, w, s(Blocks.SPRUCE_PLANKS));
        }
        Direction in = alongX ? dir > 0 ? Direction.WEST : Direction.EAST : dir > 0 ? Direction.NORTH : Direction.SOUTH;
        for (int w : new int[] {wa, wb}) lay(alongX, e + dir, y - 2, w, stair(Blocks.SPRUCE_STAIRS, in, true));
    }

    /** What's on the roofs from home to school (see TownStory for the run itself). */
    private static void run() {
        // Home to A3, a storey down: boards out over the lane.
        jetty(true, x(1, 73), -1, 3, z(9), z(16), stand(1, 0, 4));
        // A3: ducts across it, one low, one longer. Boards to the next wall.
        int y = stand(1, 0, 3);
        box(x(1, 62), y, z(3), x(1, 62), y, z(16), s(Blocks.WAXED_CUT_COPPER));
        box(x(1, 56), y, z(3), x(1, 57), y, z(16), s(Blocks.LIGHT_GRAY_CONCRETE));
        for (int dz = 4; dz <= 16; dz += 4) box(x(1, 56), y, z(dz), x(1, 57), y, z(dz), s(Blocks.GRAY_CONCRETE));
        box(x(1, 50), y - 1, z(7), x(1, 53), y - 1, z(12), s(Blocks.SPRUCE_PLANKS));
        box(x(1, 54), y, z(7), x(1, 54), y, z(12), AIR);
        // A2, a storey up: no edge where you come up it; a hoarding right across, clear of the roof by one.
        y = stand(1, 0, 2);
        box(x(1, 49), y, z(7), x(1, 49), y, z(12), AIR);
        for (int dz = 2; dz <= 17; dz++) for (int k = 1; k <= 4; k++) set(x(1, 43), y + k, z(dz), k == 1 || k == 4 ? s(Blocks.WHITE_CONCRETE) : dz % 4 == 1 ? s(Blocks.WHITE_CONCRETE) : s(Blocks.CYAN_CONCRETE));
        for (int dz : new int[] {2, 6, 13, 17}) set(x(1, 43), y, z(dz), s(Blocks.IRON_BARS));
        jetty(true, x(1, 38), -1, 3, z(6), z(13), y);
        // A1, two storeys down: crates, then over the alley.
        y = stand(1, 0, 1);
        jetty(false, z(17), 1, 2, x(1, 24), x(1, 31), y);
        jetty(false, z(22), -1, 2, x(1, 24), x(1, 31), stand(1, 1, 1));
        box(x(1, 21), y, z(12), x(1, 30), y, z(12), s(Blocks.LIGHT_GRAY_CONCRETE));
        // B1 to C1: the sign on the arcade's side is long enough to run along.
        y = stand(1, 1, 1);
        for (int zz = z(35); zz <= z(48); zz++) for (int k = -1; k <= 5; k++) set(x(1, 29), y + k, zz, k == -1 || k == 5 ? s(Blocks.WHITE_CONCRETE) : (zz - z(35)) % 5 == 2 ? s(Blocks.WHITE_CONCRETE) : s(Blocks.RED_CONCRETE));
        for (int dz : new int[] {39, 46}) box(x(1, 29), GLASS + 1, z(dz), x(1, 29), y - 2, z(dz), s(Blocks.LIGHT_GRAY_CONCRETE));
        jetty(false, z(37), 1, 2, x(1, 24), x(1, 28), y);
        jetty(false, z(48), -1, 2, x(1, 24), x(1, 28), stand(1, 2, 1));
        // C1 to C0.
        jetty(true, x(1, 19), -1, 2, z(50), z(60), stand(1, 2, 1));
        jetty(true, x(1, 14), 1, 1, z(50), z(60), stand(1, 2, 0));
        // C0 over the middle street: boards out either side, two steel beams across and a chain strung between them.
        y = stand(1, 2, 0);
        for (int sd : new int[] {-1, 1}) {
            box(Math.min(sd * 14, sd * 5), y - 1, z(52), Math.max(sd * 14, sd * 5), y - 1, z(59), s(Blocks.SPRUCE_PLANKS));
            for (int dz : new int[] {52, 59}) { // (on steel, stood in the strip along the kerb)
                box(Math.min(sd * 14, sd * 5), y - 2, z(dz), Math.max(sd * 14, sd * 5), y - 2, z(dz), s(Blocks.POLISHED_DEEPSLATE));
                box(sd * 8, G, z(dz), sd * 8, y - 3, z(dz), s(Blocks.POLISHED_DEEPSLATE));
            }
            box(sd * 15, y, z(52), sd * 15, y, z(59), AIR);
            for (int dz : new int[] {50, 61}) box(sd * 15, y, z(dz), sd * 15, y + 3, z(dz), s(Blocks.LIGHT_GRAY_CONCRETE));
        }
        for (int dz : new int[] {50, 61}) box(-15, y + 3, z(dz), 15, y + 3, z(dz), s(Blocks.LIGHT_GRAY_CONCRETE));
        box(0, y + 3, z(51), 0, y + 3, z(60), axis(Blocks.CHAIN, Direction.Axis.Z));
        // C4 to D4 of the west block, over the alley; and on D4 one more duct, with room either side of it.
        jetty(false, z(63), 1, 2, x(0, 75), x(0, 82), stand(0, 2, 4));
        jetty(false, z(68), -1, 2, x(0, 75), x(0, 82), stand(0, 3, 4));
        y = stand(0, 3, 4);
        box(x(0, 74), y, z(74), x(0, 83), y, z(74), s(Blocks.WAXED_CUT_COPPER));
    }

    /** Building work over the school road: a yellow gantry from D4's roof to the pavement, two chains off it, the school roof beyond. */
    private static void gantry() {
        int y = stand(0, 3, 4), xm = x(0, 79), za = z(82), zb = oz(1) + 2, end = oz(1) - 14, top = y + 12;
        BlockState yel = s(Blocks.YELLOW_CONCRETE);
        // Boards out over the pavement and half the road, on steel; the chains take it from there.
        box(xm - 1, y - 1, z(85), xm + 2, y - 1, end, s(Blocks.SPRUCE_PLANKS));
        for (int x : new int[] {xm - 1, xm + 2}) {
            box(x, y - 2, z(85), x, y - 2, end, s(Blocks.POLISHED_DEEPSLATE));
            box(x, G, lz(0) + LOT + TownWorks.STRIP, x, y - 3, lz(0) + LOT + TownWorks.STRIP, s(Blocks.POLISHED_DEEPSLATE));
        }
        box(xm - 1, y, z(84), xm + 2, y, z(84), AIR);
        for (int side : new int[] {-4, 4}) {
            box(xm + side, y, za, xm + side, top, za, yel);
            box(xm + side, G, zb, xm + side, top, zb, yel);
            for (int k = G + 3; k < top; k += 4) set(xm + side, k, zb + 1, s(Blocks.IRON_BARS));
        }
        box(xm - 4, top, za, xm + 4, top, za, yel);
        box(xm - 4, top, zb, xm + 4, top, zb, yel);
        box(xm, top, za, xm, top, zb, yel);
        box(xm, top + 1, za, xm, top + 1, zb, s(Blocks.IRON_BARS));
        for (int z : new int[] {oz(1) - 9, oz(1) - 1}) box(xm, y + 1, z, xm, top - 1, z, axis(Blocks.CHAIN, Direction.Axis.Y));
        // The fence round the school's roof is down here.
        box(xm - 5, G + 15, oz(1) + 5, xm + 5, G + 16, oz(1) + 5, AIR);
    }
}
