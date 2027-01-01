package net.pglol.katamod.story;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.pglol.katamod.CityKit;

/** The school yard in the dream: small, walled in, the school along one side and the backs of houses over the walls, and past them nothing but white. */
final class DreamYard {
    /** Ground level (the first block above the white floor; see Tutorial), and half the yard's width and depth inside the walls. */
    static final int G = 41, W = 15, D = 12;
    private static final int TALL = 15, OUT = 8;

    private final ServerWorld w;
    private final int cx;

    private DreamYard(ServerWorld w, int cx) {
        this.w = w;
        this.cx = cx;
    }

    /** Everything it stands on is loaded (nothing's put where it isn't). */
    static boolean loaded(ServerWorld w, int cx) {
        for (int x = cx - W - OUT >> 4; x <= cx + W + OUT >> 4; x++)
            for (int z = -D - OUT >> 4; z <= D + OUT >> 4; z++) if (!w.getChunkManager().isChunkLoaded(x, z)) return false;
        return true;
    }

    static void build(ServerWorld w, int cx) {
        new DreamYard(w, cx).all();
    }

    private static BlockState s(String name) {
        Block b = CityKit.ALL.get(name);
        return b == null ? Blocks.SMOOTH_STONE.getDefaultState() : b.getDefaultState();
    }

    private void put(int x, int y, int z, BlockState s) {
        BlockPos p = new BlockPos(cx + x, y, z);
        if (w.getBlockState(p) != s) w.setBlockState(p, s, 2 | 16);
    }

    private void thing(int x, int z, String name, Direction to) {
        if (!CityKit.ALL.containsKey(name)) return;
        BlockState t = s(name);
        put(x, G, z, t.contains(Properties.HORIZONTAL_FACING) ? t.with(Properties.HORIZONTAL_FACING, to) : t);
    }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int y = y1; y <= y2; y++) for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) put(x, y, z, s);
    }

    private void all() {
        int ox = W + OUT, oz = D + OUT;
        fill(-ox, G, -oz, ox, G + TALL, oz, Blocks.AIR.getDefaultState());
        // The ground: bare earth inside, a paved strip along the school, a road's worth of asphalt outside.
        fill(-ox, G - 1, -oz, ox, G - 1, oz, s("asphalt"));
        fill(-W, G - 1, -D, W, G - 1, D, s("soil"));
        fill(-W, G - 1, -D, W, G - 1, -D + 1, s("paving"));
        // A ring and a line worn into it, for games nobody's playing.
        for (int a = 0; a < 48; a++) put((int) Math.round(Math.cos(a * Math.PI / 24) * 5), G - 1, (int) Math.round(Math.sin(a * Math.PI / 24) * 5) + 1, s("gravel"));
        fill(-W + 2, G - 1, 1, W - 2, G - 1, 1, s("gravel"));
        // Walls round the other three sides, capped.
        for (int x = -W - 1; x <= W + 1; x++) wall(x, D + 1);
        for (int z = -D - 1; z <= D + 1; z++) {
            wall(-W - 1, z);
            wall(W + 1, z);
        }
        // (the gate, shut)
        fill(-2, G, D + 1, 2, G + 2, D + 1, s("metal_grey"));
        for (int x : new int[] {-3, 3}) fill(x, G, D + 1, x, G + 3, D + 1, s("concrete"));
        school();
        house(-ox, 3, -W - 5, oz, 6, "plaster_cream", "kawara_grey");
        house(-ox, -oz, -W - 4, 0, 8, "siding", "kawara_blue");
        house(W + 4, -oz, ox, -2, 7, "plaster_grey", "kawara_brown");
        house(W + 5, 1, ox, oz, 9, "tile_cream", "concrete");
        house(-W + 2, D + 5, -5, oz, 6, "plaster_white", "kawara_blue");
        house(-2, D + 4, 12, oz, 10, "tile_brown", "concrete");
        // (chimneys on the roofs: a tree out there is only a block of leaves over the wall)
        chimney(-W - 6, 7, 6);
        chimney(-W - 6, -8, 8);
        chimney(W + 7, -7, 7);
        chimney(-10, D + 7, 6);
        // What's left lying about, all of it along the sides.
        thing(-W, -4, "bench", Direction.EAST);
        thing(-W, -6, "vend", Direction.EAST);
        thing(-W, -7, "trash", Direction.EAST);
        thing(W, -5, "bike", Direction.WEST);
        thing(W, -6, "bike_blue", Direction.WEST);
        thing(W, 5, "crate_stack", Direction.WEST);
        thing(W - 1, D, "cone", Direction.NORTH);
        thing(-W + 1, D, "shrub", Direction.NORTH);
        thing(-W + 3, D, "shrub", Direction.NORTH);
        thing(8, D, "shrub", Direction.NORTH);
        // Nobody climbs out of a dream.
        BlockState no = Blocks.BARRIER.getDefaultState();
        for (int x = -W - 1; x <= W + 1; x++) for (int y = G + 4; y <= G + TALL; y++) put(x, y, D + 1, no);
        for (int z = -D - 1; z <= D + 1; z++) for (int y = G + 4; y <= G + TALL; y++) {
            put(-W - 1, y, z, no);
            put(W + 1, y, z, no);
        }
        for (int x = -W - 1; x <= W + 1; x++) for (int y = G + 12; y <= G + TALL; y++) put(x, y, -D - 1, no);
    }

    private void wall(int x, int z) {
        fill(x, G, z, x, G + 2, z, s("garden_wall"));
        put(x, G + 3, z, s("kawara_grey_slab"));
    }

    /** Three floors of windows along the far side, the doors in the middle. */
    private void school() {
        int z = -D - 1;
        fill(-W - 1, G, z - 3, W + 1, G + 11, z, s("plaster_cream"));
        for (int f = 0; f < 3; f++) {
            int y = G + f * 4;
            fill(-W - 1, y + 3, z, W + 1, y + 3, z, s("concrete"));
            for (int x = -W; x <= W; x++) if (Math.floorMod(x, 4) != 2) fill(x, y + 1, z, x, y + 2, z, s((x * 7 + f * 5 & 7) == 0 ? "window_lit" : "window"));
        }
        fill(-W - 1, G, z, W + 1, G, z, s("concrete_dark"));
        fill(-2, G, z, 2, G + 3, z, s("concrete"));
        fill(-1, G, z, 1, G + 2, z, s("shopfront"));
    }

    private void house(int x1, int z1, int x2, int z2, int high, String walls, String top) {
        fill(x1, G, z1, x2, G + high - 1, z2, s(walls));
        fill(x1, G + high, z1, x2, G + high, z2, s(top));
        for (int y = G + 1; y + 1 < G + high; y += 3) {
            for (int x = x1 + 1; x < x2; x += 3) for (int z : new int[] {z1, z2}) fill(x, y, z, x, y + 1, z, s("window"));
            for (int z = z1 + 1; z < z2; z += 3) for (int x : new int[] {x1, x2}) fill(x, y, z, x, y + 1, z, s("window"));
        }
    }

    /** On a roof that's this high. */
    private void chimney(int x, int z, int high) {
        fill(x, G + high + 1, z, x, G + high + 2, z, s("concrete"));
        put(x, G + high + 3, z, s("kawara_grey_slab"));
    }
}
