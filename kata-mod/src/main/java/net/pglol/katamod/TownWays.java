package net.pglol.katamod;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.Direction;

import static net.pglol.katamod.Town.*;

/**
 * The ways about the town: up from the pavement to every roof, and over every main street. Laid down last, on top of what's
 * built. Nothing's marked. It's what a Japanese city has anyway: footbridges over the wide roads, a caged ladder up the back of
 * every big shed, a staff door in the side of a tower with the shaft behind it, fences and ducts across the alleys, and one
 * tower still going up. The whole of it, street by street and with heights, is in docs/KIZUNA_MAP.md: change one, change the other.
 */
final class TownWays {
    private TownWays() {}

    /** Which way a footbridge's steps go at an end: on into the block, or along its edge one way or the other. */
    private static final int IN = 0, ON = 1, BACK = -1;
    /** A footbridge's deck (feet are one above): high enough for a truck. */
    static final int DECK = G + 5;

    /** Over a north-south street: {street (1-3), row of blocks, how far down the block, west end's steps, east end's}. */
    static final int[][] ACROSS = {{1, 0, 65, IN, BACK}, {2, 0, 76, BACK, BACK}, {3, 0, 76, BACK, IN}, {3, 1, 43, ON, IN}, {1, 2, 8, ON, ON}, {2, 2, 8, ON, ON}, {3, 2, 8, ON, ON}};
    /** Over an east-west one: {street, column of blocks, how far along the block, north end's steps, south end's}. */
    static final int[][] DOWN = {{1, 0, 8, IN, ON}, {1, 2, 38, IN, ON}, {1, 3, 62, IN, IN}, {2, 1, 76, IN, ON}, {2, 3, 62, IN, IN}, {3, 1, 8, ON, ON}, {3, 3, 86, ON, ON}};

    static void plan() {
        for (int[] b : ACROSS) JOBS.add(() -> footbridge(true, b));
        for (int[] b : DOWN) JOBS.add(() -> footbridge(false, b));
        JOBS.add(TownWays::ladders);
        // The staff shafts: Kizuna Tower's, and every tower's downtown.
        JOBS.add(() -> shaft(lx(1) + 2, lz(0) + 2, 34, 120));
        int[][] towers = {{2, 2, 24, 56}, {37, 2, 25, 40}, {72, 2, 25, 96}, {2, 37, 24, 56}, {72, 37, 24, 40}, {37, 72, 25, 64}};
        for (int[] t : towers) JOBS.add(() -> shaft(lx(0) + t[0], lz(0) + t[1], t[2], t[3]));
        for (int b = 0; b < 2; b++) {
            int n = b;
            JOBS.add(() -> alleys(n));
        }
        JOBS.add(TownWays::gangway);
        JOBS.add(TownWays::hoist);
    }

    // ------------------------------------------------------------------ over the streets

    /** A block in a footbridge: `a` along it from the street's first block, `c` across it. */
    private static void fb(boolean ns, int a0, int c0, int a, int y, int c, BlockState s) {
        if (ns) set(a0 + a, y, c0 + c, s);
        else set(c0 + c, y, a0 + a, s);
    }

    /** Three wide, rails you can go over, steps down at both ends just inside the blocks. */
    private static void footbridge(boolean ns, int[] b) {
        int a0 = MIN + b[0] * P, c0 = (ns ? lz(b[1]) : lx(b[1])) + b[2];
        BlockState edge = s(Blocks.WAXED_OXIDIZED_CUT_COPPER), floor = s(Blocks.SMOOTH_STONE), rail = s(Blocks.IRON_BARS), leg = s(Blocks.LIGHT_GRAY_CONCRETE);
        for (int a = -2; a <= R + 1; a++) {
            for (int c = -1; c <= 3; c++) for (int y = 0; y <= 4; y++) fb(ns, a0, c0, a, DECK + y, c, AIR);
            for (int c = 0; c <= 2; c++) fb(ns, a0, c0, a, DECK, c, floor);
            for (int c : new int[] {-1, 3}) {
                fb(ns, a0, c0, a, DECK, c, edge);
                fb(ns, a0, c0, a, DECK + 1, c, rail);
            }
            if (a % 6 == 3) for (int c : new int[] {-1, 3}) fb(ns, a0, c0, a, DECK - 1, c, lantern(true));
        }
        for (int end = 0; end < 2; end++) {
            int how = b[3 + end], out = end == 0 ? -1 : 1, a = end == 0 ? -2 : R + 1; // (the deck's last block; the one before it's the street side)
            int in = a - out;
            for (int c : new int[] {-1, 3}) for (int y = G; y < DECK; y++) fb(ns, a0, c0, how == IN ? a : in, y, c, leg);
            Direction far = ns ? Direction.EAST : Direction.SOUTH, on = ns ? Direction.SOUTH : Direction.EAST;
            if (how == IN) {
                Direction up = end == 0 ? far : far.getOpposite();
                for (int k = 0; k < 5; k++) for (int c = -1; c <= 3; c++) {
                    boolean side = c < 0 || c > 2;
                    for (int y = G; y <= DECK + 3; y++) {
                        int step = DECK - 1 - k;
                        fb(ns, a0, c0, a + out * (k + 1), y, c, y > step + (side ? 1 : 0) ? AIR : side ? y == step + 1 ? rail : leg : y == step ? stair(Blocks.STONE_BRICK_STAIRS, up, false) : leg);
                    }
                }
            } else {
                // Closed at the far end, open at the side the steps go down.
                for (int c = 0; c <= 2; c++) fb(ns, a0, c0, a + out, DECK + 1, c, AIR);
                for (int c = -1; c <= 3; c++) fb(ns, a0, c0, a, DECK + 1, c, c >= 0 && c <= 2 ? AIR : rail);
                int from = how > 0 ? 3 : -1;
                Direction up = how > 0 ? on.getOpposite() : on;
                for (int w = 0; w < 2; w++) {
                    int aa = w == 0 ? a : in;
                    fb(ns, a0, c0, aa, DECK, from, floor);
                    fb(ns, a0, c0, aa, DECK + 1, from, AIR);
                    for (int k = 0; k < 5; k++) for (int y = G; y <= DECK + 3; y++) {
                        int step = DECK - 1 - k;
                        fb(ns, a0, c0, aa, y, from + how * (k + 1), y > step ? AIR : y == step ? stair(Blocks.STONE_BRICK_STAIRS, up, false) : leg);
                    }
                }
                if (how > 0) for (int y = G; y < DECK; y++) fb(ns, a0, c0, a, y, 3, leg);
            }
        }
    }

    // ------------------------------------------------------------------ service ladders

    /** Up the back of the big ones: {wall x, wall z, which way it faces, its top block}. */
    private static void ladders() {
        int bx = ox(1) + 8, bz = oz(2) + 10;
        caged(bx + 58, bz, Direction.NORTH, G + 20);                                 // the Budokan, by the fighters' door
        caged(bx + 70, bz + 12, Direction.EAST, G + 20);                             // and toward the shops
        caged(ox(3) + 74, oz(0) + 24, Direction.EAST, G + 17);                       // Ishikawa's warehouse
        caged(ox(3) + 48, oz(1) + 26, Direction.EAST, G + 13);                       // Onoda's
        caged(ox(3) + 26, oz(2) + 42, Direction.WEST, G + 11);                       // the rail yard sheds
        caged(ox(3) + 28, oz(2) + 70, Direction.WEST, G + 13);
        caged(ox(1) + 112, oz(1) + 10, Direction.WEST, G + 10);                      // the school gym
        caged(ox(1) + 4, oz(1) + 44, Direction.WEST, G + 16);                        // and the school, round the back
        caged(lx(0) + 44, lz(0) + 61, Direction.SOUTH, G + 20);                      // the parking garage
    }

    /**
     * A caged ladder, one run from the ground to the roof (you climb onto what it's fixed to, so nothing may stand on that): bars down
     * both sides, a landing of grating round it every nine blocks to drop onto. (x, z) is a block of the wall, `top` its last.
     */
    static void caged(int x, int z, Direction out, int top) {
        Direction along = out.rotateYClockwise();
        int ox = out.getOffsetX(), oz = out.getOffsetZ(), ax = along.getOffsetX(), az = along.getOffsetZ();
        for (int k = -1; k <= 1; k++) for (int d = 1; d <= 2; d++) for (int y = G; y <= top + 3; y++) set(x + ax * k + ox * d, y, z + az * k + oz * d, AIR);
        for (int y = G; y <= top; y++) {
            set(x, y, z, s(Blocks.LIGHT_GRAY_CONCRETE));
            set(x + ox, y, z + oz, facing(Blocks.LADDER, out));
            if (y > G + 2 && y < top) for (int k = -1; k <= 1; k += 2) set(x + ax * k + ox, y, z + az * k + oz, s(Blocks.IRON_BARS));
        }
        for (int y = G + 8; y < top - 5; y += 9) for (int k = -1; k <= 1; k++) {
            if (k != 0) set(x + ax * k + ox, y, z + az * k + oz, grate());
            set(x + ax * k + ox * 2, y, z + az * k + oz * 2, grate());
        }
        for (int k = -1; k <= 1; k++) for (int y = top + 1; y <= top + 3; y++) set(x + ax * k, y, z + az * k, AIR);
    }

    // ------------------------------------------------------------------ staff doors

    /**
     * A tower's staff way: a door in the north end of its west side, a small plant room behind it (meters, a boiler, pipes), and the shaft off
     * that, a ladder and a landing at each floor with a door through to the offices, up to a hut on the roof.
     */
    private static void shaft(int x0, int z0, int wz, int h) {
        int base = G - 1, floors = h / 4, top = base + 4 * floors, xa = x0 + 2, xb = x0 + 6, za = z0 + 2, zb = z0 + 5;
        BlockState wall = s(Blocks.LIGHT_GRAY_CONCRETE), floor = s(Blocks.SMOOTH_STONE);
        for (int f = 0; f <= floors; f++) {
            int y = base + 4 * f;
            boolean roof = f == floors;
            box(xa, y, za, xb, y, zb, floor);
            box(xa, y + 1, za, xb, y + 3, zb, AIR);
            walls(xa - 1, y + 1, za - 1, xb + 1, y + (roof ? 3 : 4), zb + 1, wall);
            if (roof) box(xa - 1, y + 4, za - 1, xb + 1, y + 4, zb + 1, slab(Blocks.SMOOTH_STONE_SLAB, false));
            // The way through to the floor; on the roof, out onto it.
            box(xb + 1, y + 1, zb - 1, xb + 1, y + 2, zb - 1, AIR);
            set(xa, y + 3, zb, s(f % 2 == 0 ? Blocks.SEA_LANTERN : Blocks.OCHRE_FROGLIGHT));
            // Pipes up the wall, a meter or two.
            box(xb, y + 1, za, xb, y + (roof ? 1 : 4), za, axis(Blocks.CHAIN, Direction.Axis.Y));
            if (f % 3 == 1) set(xb - 1, y + 2, za, facing(Blocks.TRIPWIRE_HOOK, Direction.SOUTH));
        }
        // One ladder all the way (off it backwards at any landing). At the top the wall it's on is where you climb out, and the hut's a block deeper for it.
        for (int y = base + 1; y <= top; y++) set(xa, y, za + 1, facing(Blocks.LADDER, Direction.EAST));
        box(x0, top + 1, za - 1, x0, top + 3, zb + 1, wall);
        box(x0, top + 4, za - 1, x0, top + 4, zb + 1, slab(Blocks.SMOOTH_STONE_SLAB, false));
        box(xa - 1, top + 1, za, xa - 1, top + 3, zb, AIR);
        // The plant room at the bottom, and its door to the street.
        set(xb, base + 1, zb, facing(Blocks.BLAST_FURNACE, Direction.NORTH));
        set(xb, base + 2, zb, s(Blocks.WAXED_COPPER_BLOCK));
        set(xb - 2, base + 1, zb, s(Blocks.BARREL));
        box(x0 - 1, base + 1, zb - 1, x0 + 1, base + 2, zb - 1, AIR);
        door(x0 + 1, base + 1, zb - 1, Blocks.SPRUCE_DOOR, Direction.EAST);
        sign(x0 - 1, base + 3, zb - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.WEST, "関係者以外", "立入禁止", "", "Staff only");
        set(x0, base + 3, zb - 1, wall);
    }

    // ------------------------------------------------------------------ the alleys

    /** Behind the shops: something across the way every fifteen blocks or so. Over it, up it, or under it; never round it. */
    private static void alleys(int b) {
        int n = b;
        for (int az : new int[] {18, 64}) for (int dx : new int[] {8, 25, 44, 61, 78}) {
            int x = TownCity.x(b, dx), za = TownCity.z(az), zb = TownCity.z(az + 3);
            box(x - 2, G, za, x + 2, G + 4, zb, AIR);
            switch (n++ % 4) {
                case 0 -> { // chain-link, and the bins left against both sides of it
                    box(x, G, za, x, G + 1, zb, s(Blocks.IRON_BARS));
                    box(x - 1, G, za, x - 1, G, za + 1, s(Blocks.GREEN_TERRACOTTA));
                    box(x + 1, G, zb - 1, x + 1, G, zb, s(Blocks.BLUE_TERRACOTTA));
                }
                case 1 -> { // roadworks: a barrier
                    for (int z = za; z <= zb; z++) set(x, G, z, s((z - za) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE));
                    set(x + 1, G, za, s(Blocks.BARREL));
                }
                case 2 -> { // a duct from wall to wall, clear of the ground by one
                    box(x, G + 1, za, x + 1, G + 2, zb, s(Blocks.WAXED_CUT_COPPER));
                    box(x, G + 3, za, x + 1, G + 3, za, s(Blocks.WAXED_CUT_COPPER));
                }
                default -> { // deliveries: crates, one row, then two
                    box(x, G, za, x, G, zb, s(Blocks.BARREL));
                    box(x + 1, G, za, x + 1, G + 1, za + 1, s(Blocks.STRIPPED_SPRUCE_WOOD));
                    box(x + 1, G, zb - 1, x + 1, G, zb, s(Blocks.BARREL));
                }
            }
        }
    }

    // ------------------------------------------------------------------ the building site

    private static final int LEVELS = 10;

    /** The first block of the tower going up: downtown's south-east corner, on the street to the old centre. */
    static int siteX() { return lx(0) + 72; }
    static int siteZ() { return lz(0) + 72; }

    /** What's under foot on level n of it. */
    static int deck(int n) { return G - 1 + 4 * n; }

    /**
     * Nakamura Construction's tower, and since the old centre was built over, the Kaze Runners' ground. Four ways up, in and out of each other:
     * the bare concrete stairs (to 5), the scaffold on the west side (to 7), the hoist shaft (all the way, ladder or chain),
     * and from 5 up the steel itself: columns with rungs, beams a block wide, boards over the gaps.
     */
    static void site() {
        int x0 = siteX(), z0 = siteZ(), x1 = x0 + 24, z1 = z0 + 23, base = G - 1;
        BlockState steel = s(Blocks.POLISHED_DEEPSLATE), slab = s(Blocks.SMOOTH_STONE), ply = s(Blocks.SPRUCE_PLANKS), bar = s(Blocks.IRON_BARS);
        java.util.Random r = new java.util.Random(4400);
        for (int x = x0 - 2; x <= x1 + 2; x++) for (int z = z0 - 2; z <= z1 + 3; z++) set(x, base, z, r.nextInt(3) == 0 ? s(Blocks.GRAVEL) : s(Blocks.COARSE_DIRT));
        int[] cx = {x0, x0 + 6, x0 + 12, x0 + 18, x1}, cz = {z0, z0 + 6, z0 + 12, z0 + 18, z1};
        for (int n = 1; n <= LEVELS; n++) {
            int y = deck(n);
            if (n <= 5) box(x0, y, z0, x1, y, z1, slab);
            else if (n <= 7) { // (boarded, half of it)
                for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) if ((i + j + n) % 2 == 0) box(cx[i], y, cz[j], cx[i + 1], y, cz[j + 1], ply);
            }
            for (int x : cx) box(x, y, z0, x, y, z1, steel);
            for (int z : cz) box(x0, y, z, x1, y, z, steel);
        }
        for (int x : cx) for (int z : cz) {
            box(x, G, z, x, deck(LEVELS), z, steel);
            // (reinforcing left sticking up out of the last of them)
            if ((x + z) % 4 == 0 && x != x1) box(x, deck(LEVELS) + 1, z, x, deck(LEVELS) + 2, z, bar);
        }
        // Edges: a rail round the poured floors, gaps in it where the ways go through; blue sheeting on the weather side.
        for (int n = 1; n <= 5; n++) {
            walls(x0, deck(n) + 1, z0, x1, deck(n) + 1, z1, bar);
            for (int x = x0 + 1; x < x1; x++) if ((x - x0) % 6 != 0 && n > 1 && (x - x0) / 6 != n % 4) box(x, deck(n) + 1, z0, x, deck(n) + 3, z0, s(Blocks.BLUE_WOOL));
        }
        // 1. The stairs: north-west bay, no walls to them yet.
        frame(Direction.NORTH, x0 + 1, z0 + 6, x0 + 4, z0 + 12);
        TownWorks.stairwell(0, 1, base, 5, 4, Blocks.STONE_BRICK_STAIRS, slab);
        for (int n = 0; n <= 5; n++) box(x0 + 5, deck(n) + 1, z0 + 6, x0 + 5, deck(n) + 3, z0 + 12, AIR);
        // 2. The hoist shaft: north-east bay, open from top to bottom; a ladder on the one side, the chain down the middle.
        box(x1 - 5, G, z0 + 1, x1 - 1, deck(LEVELS), z0 + 5, AIR);
        for (int n = 1; n <= LEVELS; n++) {
            box(x1 - 5, deck(n), z0 + 1, x1 - 5, deck(n), z0 + 5, n <= 7 ? s(Blocks.YELLOW_CONCRETE) : steel);
            box(x1 - 6, deck(n), z0, x1 - 6, deck(n), z0 + 6, steel);
        }
        box(x1 - 6, G, z0 + 3, x1 - 6, G + 2, z0 + 4, AIR);
        box(x1, G, z0 + 3, x1, deck(LEVELS), z0 + 3, steel);
        for (int y = G; y <= deck(LEVELS); y++) set(x1 - 1, y, z0 + 3, facing(Blocks.LADDER, Direction.WEST));
        for (int n = 1; n <= LEVELS; n++) box(x1 - 4, deck(n), z0 + 1, x1 - 1, deck(n), z0 + 1, grate()); // (a ledge round to it at each floor)
        for (int n = 1; n <= LEVELS; n++) set(x1 - 1, deck(n), z0 + 2, grate());
        box(x1 - 3, deck(LEVELS) + 5, z0 + 3, x1 - 3, deck(LEVELS) + 5, z0 + 3, s(Blocks.YELLOW_CONCRETE));
        for (int k : new int[] {0, 6}) box(x1 - 6 + k, deck(LEVELS) + 1, z0 + 3, x1 - 6 + k, deck(LEVELS) + 5, z0 + 3, s(Blocks.YELLOW_CONCRETE));
        box(x1 - 6, deck(LEVELS) + 5, z0 + 3, x1, deck(LEVELS) + 5, z0 + 3, s(Blocks.YELLOW_CONCRETE));
        box(x1 - 3, G + 4, z0 + 3, x1 - 3, deck(LEVELS) + 4, z0 + 3, axis(Blocks.CHAIN, Direction.Axis.Y));
        // 3. The scaffold up the west side: two boards wide, a ladder from each lift to the next, end about.
        for (int n = 1; n <= 7; n++) {
            int y = deck(n), hole = n % 2 == 1 ? z0 + 16 : z0 + 20;
            box(x0 - 2, y, z0 + 14, x0 - 1, y, z0 + 22, ply);
            box(x0 - 3, y + 1, z0 + 14, x0 - 3, y + 1, z0 + 22, bar);
            for (int z : new int[] {z0 + 13, z0 + 23}) box(x0 - 2, y + 1, z, x0 - 1, y + 1, z, bar);
            for (int yy = deck(n - 1) + 1; yy <= y; yy++) {
                set(x0 - 1, yy, hole, facing(Blocks.LADDER, Direction.WEST));
                set(x0, yy, hole, steel);
            }
            box(x0, y + 1, hole, x0, y + 3, hole, AIR);
            box(x0, y + 1, z0 + 18, x0, y + 2, z0 + 19, AIR); // (in through the edge, on every lift)
        }
        for (int z : new int[] {z0 + 13, z0 + 18, z0 + 23}) box(x0 - 3, G, z, x0 - 3, deck(7) + 1, z, s(Blocks.LIGHT_GRAY_CONCRETE));
        // 4. The steel, from 5: rungs up a column at each level, never the one below's; boards out over the open bays.
        int[][] rungs = {{6, 6}, {12, 18}, {6, 12}, {18, 12}, {12, 6}};
        for (int k = 0; k < 5; k++) {
            int n = 5 + k, x = x0 + rungs[k][0], z = z0 + rungs[k][1];
            // (on a post of their own beside the column, no higher than the beam they come up to)
            for (int y = deck(n) + 1; y <= deck(n + 1); y++) {
                set(x + 1, y, z, steel);
                set(x + 2, y, z, facing(Blocks.LADDER, Direction.EAST));
            }
            box(x + 1, deck(n), z, x + 3, deck(n), z, n == 5 ? slab : steel);
        }
        for (int n = 8; n <= LEVELS; n++) {
            int y = deck(n);
            box(x0 + 7, y, z0 + 8 + n % 3, x0 + 11, y, z0 + 9 + n % 3, ply);
            box(x0 + 13, y, z0 + 14, x0 + 14, y, z0 + 17, ply);
        }
        // Slung between two columns near the top: a chain to go across on.
        box(x0 + 7, deck(9) + 3, z0 + 18, x0 + 17, deck(9) + 3, z0 + 18, axis(Blocks.CHAIN, Direction.Axis.X));
        // About the floors: bags, bricks, boards, a mixer, the odd light.
        for (int n = 0; n <= 5; n++) for (int k = 0; k < 6; k++) {
            int x = x0 + 8 + r.nextInt(9), z = z0 + 2 + r.nextInt(19);
            if ((x - x0) % 6 == 0 || (z - z0) % 6 == 0) continue;
            switch (r.nextInt(4)) {
                case 0 -> set(x, deck(n) + 1, z, s(Blocks.WHITE_CONCRETE_POWDER));
                case 1 -> box(x, deck(n) + 1, z, x + 1, deck(n) + 1, z, s(Blocks.BRICKS));
                case 2 -> box(x, deck(n) + 1, z, x, deck(n) + 1, z + 1, slab(Blocks.SPRUCE_SLAB, false));
                default -> {
                    set(x, deck(n) + 1, z, s(Blocks.SPRUCE_FENCE));
                    set(x, deck(n) + 2, z, lantern(false));
                }
            }
        }
        // The hoarding round it, white, two high and a cap; the gate on the pavement side; the office, a box with a flat roof you can use.
        for (int x = x0 - 4; x <= x1 + 2; x++) for (int z : new int[] {z0 - 3, z1 + 3}) {
            box(x, G, z, x, G + 1, z, s((x - x0) % 6 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE));
            set(x, G + 2, z, slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        for (int z = z0 - 3; z <= z1 + 3; z++) for (int x : new int[] {x0 - 4, x1 + 2}) {
            box(x, G, z, x, G + 1, z, s((z - z0) % 6 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE));
            set(x, G + 2, z, slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        box(x1 + 2, G, z0 + 7, x1 + 2, G + 2, z0 + 11, AIR);
        box(x1, G, z0 + 7, x1, G + 2, z0 + 11, AIR);
        box(x0 - 4, G, z0 + 9, x0 - 4, G + 2, z0 + 10, AIR);
        for (int y = G; y <= G + 4; y++) for (int z : new int[] {z0 + 6, z0 + 12}) set(x1 + 2, y, z, s(Blocks.YELLOW_CONCRETE));
        sign(x1 + 3, G + 2, z0 + 6, Blocks.DARK_OAK_WALL_SIGN, Direction.EAST, "中村建設", "NAKAMURA", "CONSTRUCTION", "Hard hats");
        sign(x1 + 3, G + 2, z0 + 12, Blocks.DARK_OAK_WALL_SIGN, Direction.EAST, "工事中", "", "Keep out", "");
        post(x0 + 2, deck(LEVELS) + 1, z0, 0, "", "KAZE", "RUNNERS", "");
        // The crane, over the street and the old centre's roofs.
        crane(x1 - 3, z1 - 3, deck(LEVELS) + 13, 54);
    }

    /** A tower crane, its jib out east: mast with a ladder, cab, counterweight, a load hanging just over the nearest roof and a bare chain past it. */
    private static void crane(int mx, int mz, int y, int jib) {
        BlockState yel = s(Blocks.YELLOW_CONCRETE), bar = s(Blocks.IRON_BARS);
        for (int k = G; k < y; k++) {
            boolean brace = (k - G) % 4 == 0;
            set(mx, k, mz, yel);
            set(mx + 1, k, mz + 1, yel);
            set(mx + 1, k, mz, brace ? yel : bar);
            set(mx, k, mz + 1, brace ? yel : bar);
            set(mx - 1, k, mz, facing(Blocks.LADDER, Direction.WEST));
        }
        box(mx - 9, y, mz, mx + jib, y, mz + 1, yel);
        for (int x = mx - 9; x <= mx + jib; x++) if (x < mx - 2 || x > mx + 1) set(x, y + 1, mz, bar);
        set(mx - 1, y, mz, facing(Blocks.LADDER, Direction.WEST));
        box(mx - 9, y - 2, mz, mx - 6, y - 1, mz + 1, s(Blocks.GRAY_CONCRETE));
        box(mx + 2, y - 3, mz, mx + 3, y - 1, mz + 1, yel);
        box(mx + 3, y - 2, mz, mx + 3, y - 2, mz + 1, s(Blocks.GLASS));
        for (int k = 1; k <= 5; k++) set(mx + 1, y + k, mz + 1, yel);
        set(mx + 1, y + 6, mz + 1, s(Blocks.SHROOMLIGHT));
        // The load: a pallet of steel, over the first roof across the way.
        int hx = mx + 44, ly = G + 24;
        box(hx, ly + 1, mz, hx, y - 1, mz, axis(Blocks.CHAIN, Direction.Axis.Y));
        box(hx - 2, ly, mz - 1, hx + 2, ly, mz + 1, s(Blocks.POLISHED_DEEPSLATE));
    }

    /** Site level 5 to the old centre's first roof, over the street, both at the same height: a steel bridge half built, a chain down the middle of what's missing. */
    private static void gangway() {
        int x0 = siteX() + 24, x1 = TownCity.x(0, 2), z0 = siteZ() + 14, y = deck(5), top = y + 8;
        BlockState yel = s(Blocks.YELLOW_CONCRETE), ply = s(Blocks.SPRUCE_PLANKS);
        int mid = (x0 + x1) / 2;
        for (int x = x0 + 1; x < x1; x++) {
            boolean gap = x >= mid - 3 && x <= mid + 3;
            if (!gap) {
                box(x, y, z0, x, y, z0 + 2, ply);
                for (int z : new int[] {z0 - 1, z0 + 3}) {
                    set(x, y, z, yel);
                    set(x, y + 1, z, s(Blocks.IRON_BARS));
                }
            }
            box(x, top, z0 + 1, x, top, z0 + 1, yel);
        }
        for (int x : new int[] {x0 + 1, mid - 4, mid + 4, x1 - 1}) for (int z : new int[] {z0 - 1, z0 + 3}) box(x, y + 1, z, x, top, z, yel);
        for (int x : new int[] {x0 + 1, mid - 4, mid + 4, x1 - 1}) box(x, top, z0 - 1, x, top, z0 + 3, yel);
        box(mid, y + 1, z0 + 1, mid, top - 1, z0 + 1, axis(Blocks.CHAIN, Direction.Axis.Y));
        // Open at both ends.
        box(x0, y + 1, z0, x0, y + 3, z0 + 2, AIR);
        box(x1, y + 1, z0, x1, y + 2, z0 + 2, AIR);
    }

    /** The old centre's east end to Ishikawa's: a loading hoist over the street, three chains off it, a platform on the warehouse side, its roof below. */
    private static void hoist() {
        int from = TownCity.x(1, 84), to = ox(3) + 11, z = TownCity.z(50) - 4, y = TownCity.stand(1, 2, 4), top = y + 9;
        BlockState yel = s(Blocks.YELLOW_CONCRETE), steel = s(Blocks.POLISHED_DEEPSLATE);
        box(from - 1, top, z, to - 2, top, z, yel);
        for (int zz : new int[] {z - 1, z + 1}) {
            box(from - 1, y, zz == z - 1 ? z - 1 : z + 1, from - 1, top, zz, yel);
            box(to - 3, G, zz, to - 3, top, zz, yel);
        }
        for (int k = G + 3; k < y - 6; k += 4) set(to - 3, k, z, s(Blocks.IRON_BARS));
        box(from, y, z - 1, from, y, z + 1, AIR);
        for (int x : new int[] {from + 6, from + 13, from + 20}) box(x, y + 1, z, x, top - 1, z, axis(Blocks.CHAIN, Direction.Axis.Y));
        // The platform, a drop below, and steps of it down to the roof.
        box(from + 24, y - 3, z - 2, to - 1, y - 3, z + 1, grate());
        box(from + 24, y - 4, z, to - 1, y - 4, z, steel);
        box(to - 3, y - 3, z - 1, to - 3, y - 1, z + 1, AIR);
        for (int zz : new int[] {z - 3, z + 2}) box(from + 24, y - 2, zz, to - 1, y - 2, zz, s(Blocks.IRON_BARS));
        for (int zz : new int[] {z - 3, z + 2}) box(from + 24, y - 3, zz, to - 1, y - 3, zz, steel);
        for (int zz : new int[] {z - 3, z + 2}) box(from + 28, G, zz, from + 28, y - 4, zz, steel);
    }
}
