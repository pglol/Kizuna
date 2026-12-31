package net.pglol.katamod;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The way on foot from one place to another, over what things are really shaped like (half steps, stair treads, rails along one
 * side of a block), through doors that aren't open yet, by the pavement rather than the road. Looked for a little at a time.
 */
final class Footpath {
    private static final double STEP = 0.6, DROP = 1.05, TALL = 1.8;
    private static final int MOST = 14000;
    private static final double[][] NOTHING = {}, SOLID = {{0, 0, 0, 1, 1, 1}};

    private static final class Node {
        final int x, z;
        final double h;
        double g = Double.MAX_VALUE, f;
        Node from;
        boolean done;

        Node(int x, int z, double h) {
            this.x = x;
            this.z = z;
            this.h = h;
        }
    }

    private record Open(Node n, double f) { }

    private final ServerWorld w;
    private final BlockPos to;
    private final Long2ObjectOpenHashMap<double[][]> shapes = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<Node> nodes = new Long2ObjectOpenHashMap<>();
    private final PriorityQueue<Open> open = new PriorityQueue<>((a, b) -> Double.compare(a.f, b.f));
    private final Vec3d start;
    /** Running: a block hopped up, a few dropped down, where that's the way. */
    private final boolean runs;
    /** Where somebody's just found they can't get by (or null). */
    java.util.Set<Long> shut;
    private int seen;
    boolean over;
    /** The way, once it's over (null: there's none). */
    List<Vec3d> way;

    Footpath(ServerWorld w, Vec3d from, BlockPos to) {
        this(w, from, to, false);
    }

    Footpath(ServerWorld w, Vec3d from, BlockPos to, boolean runs) {
        this.runs = runs;
        this.w = w;
        this.to = to;
        start = from;
        // From where they stand to the middle of their block, or of the one beside it they can get to.
        int bx = (int) Math.floor(from.x), bz = (int) Math.floor(from.z);
        for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            double h = walk(from.x, from.z, from.y, bx + d[0] + .5, bz + d[1] + .5, .12);
            if (Double.isNaN(h)) continue;
            Node n = node(bx + d[0], bz + d[1], h);
            n.g = Math.abs(d[0]) + Math.abs(d[1]);
            n.f = n.g + guess(n);
            open.add(new Open(n, n.f));
        }
    }

    private double guess(Node n) {
        return Math.abs(n.x - to.getX()) + Math.abs(n.z - to.getZ()) + Math.abs(n.h - to.getY()) * .5;
    }

    private Node node(int x, int z, double h) {
        return nodes.computeIfAbsent(BlockPos.asLong(x, (int) Math.round(h * 4), z), k -> new Node(x, z, h));
    }

    /** Looks at up to this many more places. How many it took. */
    int look(int budget) {
        int n = 0;
        while (!over && n < budget) {
            Open o = open.poll();
            if (o == null || seen > MOST) {
                over = true;
                break;
            }
            Node a = o.n;
            if (a.done) continue;
            a.done = true;
            n++;
            seen++;
            if (a.x == to.getX() && a.z == to.getZ() && Math.abs(a.h - to.getY()) < .95) {
                way = smooth(a);
                over = true;
                break;
            }
            for (int d = 0; d < 4; d++) {
                int x = a.x + (d == 0 ? 1 : d == 1 ? -1 : 0), z = a.z + (d == 2 ? 1 : d == 3 ? -1 : 0);
                double h = walk(a.x + .5, a.z + .5, a.h, x + .5, z + .5, runs ? .29 : .24);
                double more = shut != null && shut.contains(BlockPos.asLong(x, 0, z)) ? 40 : 0;
                if (Double.isNaN(h) && runs) {
                    h = over(a, x, z);
                    more += h > a.h ? 9 : 2;
                }
                if (Double.isNaN(h)) continue;
                Node b = node(x, z, h);
                double g = a.g + 1 + more + Math.abs(h - a.h) * .5 + (!runs && road(x, h, z) ? 2.5 : 0);
                if (b.done || g >= b.g) continue;
                b.g = g;
                b.from = a;
                b.f = g + guess(b);
                open.add(new Open(b, b.f));
            }
        }
        return n;
    }

    /** Onto the next block with a hop, or off this one down to it: how high it's stood on there, or NaN. */
    private double over(Node a, int x, int z) {
        double on = Double.NaN;
        for (int y = (int) Math.floor(a.h - 3.3); y <= Math.floor(a.h + 1.2); y++)
            for (double[] b : at(x, y, z)) {
                double top = y + b[4];
                if (b[0] < .79 && b[3] > .21 && b[2] < .79 && b[5] > .21 && top <= a.h + 1.2 && top >= a.h - 3.2 && !(on >= top)) on = top;
            }
        if (Double.isNaN(on)) return on;
        double high = Math.max(on, a.h); // (room for them there, over whatever's between, and over their head as they hop)
        return room(x, z, on + .02, high + TALL) && room(a.x, a.z, a.h + .62, high + TALL) ? on : Double.NaN;
    }

    private boolean room(int x, int z, double from, double to) {
        for (int y = (int) Math.floor(from - 1); y <= Math.floor(to); y++)
            for (double[] b : at(x, y, z)) if (b[0] < .79 && b[3] > .21 && b[2] < .79 && b[5] > .21 && y + b[4] > from && y + b[1] < to) return false;
        return true;
    }

    private boolean road(int x, double h, int z) {
        String on = Registries.BLOCK.getId(w.getBlockState(BlockPos.ofFloored(x, h - .05, z)).getBlock()).getPath();
        return on.startsWith("asphalt") || on.startsWith("road_") || on.startsWith("lane_");
    }

    /** Corners cut where there's a straight way. */
    private List<Vec3d> smooth(Node end) {
        List<Vec3d> all = new ArrayList<>(), out = new ArrayList<>();
        for (Node n = end; n != null; n = n.from) all.add(0, new Vec3d(n.x + .5, n.h, n.z + .5));
        Vec3d at = start;
        for (int i = 0; i < all.size(); ) {
            int best = i;
            for (int j = Math.min(all.size() - 1, i + 7); j > i; j--) {
                Vec3d b = all.get(j);
                if (Math.abs(b.y - at.y) > .3) continue; // (stairs are taken straight up)
                double h = walk(at.x, at.z, at.y, b.x, b.z, .34);
                if (!Double.isNaN(h) && Math.abs(h - b.y) < .1 && !crosses(at, b)) {
                    best = j;
                    break;
                }
            }
            at = all.get(best);
            out.add(at);
            i = best + 1;
        }
        return out;
    }

    /** Over the road where the way it stands for kept off it. */
    private boolean crosses(Vec3d a, Vec3d b) {
        if (road((int) Math.floor(a.x), a.y, (int) Math.floor(a.z))) return false;
        for (double t = 0; t <= 1; t += .2) {
            Vec3d p = a.lerp(b, t);
            if (road((int) Math.floor(p.x), p.y, (int) Math.floor(p.z))) return true;
        }
        return false;
    }

    /** A straight line on foot, for a body this much either side of it: how high it comes out, or NaN if it can't be walked. */
    private double walk(double x0, double z0, double h, double x1, double z1, double half) {
        double far = Math.hypot(x1 - x0, z1 - z0);
        int n = Math.max(1, (int) Math.ceil(far / .125)), up = 0;
        for (int i = 1; i <= n; i++) {
            double x = x0 + (x1 - x0) * i / n, z = z0 + (z1 - z0) * i / n, on = Double.NaN;
            for (int bx = (int) Math.floor(x - half); bx <= Math.floor(x + half); bx++)
                for (int bz = (int) Math.floor(z - half); bz <= Math.floor(z + half); bz++)
                    for (int by = (int) Math.floor(h - DROP); by <= Math.floor(h + TALL); by++)
                        for (double[] b : at(bx, by, bz)) {
                            if (bx + b[0] >= x + half || bx + b[3] <= x - half || bz + b[2] >= z + half || bz + b[5] <= z - half) continue;
                            double top = by + b[4], foot = by + b[1];
                            if (top > h + STEP) {
                                if (foot < h + TALL - (runs ? 0 : .05)) return Double.NaN;
                            } else if (top >= h - DROP && !(on >= top)) on = top;
                        }
            if (Double.isNaN(on)) return on;
            if (on > h + .01) { // (stepped up: is there room to stand there, that high? And only the one step)
                if (up == i) return Double.NaN;
                up = i--;
            }
            h = on;
        }
        return h;
    }

    private double[][] at(int x, int y, int z) {
        long k = BlockPos.asLong(x, y, z);
        double[][] s = shapes.get(k);
        if (s != null) return s;
        BlockPos p = new BlockPos(x, y, z);
        if (!w.isChunkLoaded(x >> 4, z >> 4)) s = SOLID;
        else {
            var state = w.getBlockState(p);
            if (state.isAir() || state.getBlock() instanceof CityDoor && !state.get(CityDoor.LOCKED) || state.getBlock() instanceof CityDoor.Upper) s = NOTHING;
            else {
                var shape = state.getCollisionShape(w, p);
                if (shape.isEmpty()) s = NOTHING;
                else {
                    List<Box> boxes = shape.getBoundingBoxes();
                    boolean table = Seats.furniture(state);
                    s = new double[boxes.size()][];
                    for (int i = 0; i < s.length; i++) {
                        Box b = boxes.get(i);
                        s[i] = new double[] {b.minX, b.minY, b.minZ, b.maxX, table ? b.maxY + 1 : b.maxY, b.maxZ}; // (a table's gone round, never over by way of a chair)
                    }
                }
            }
        }
        shapes.put(k, s);
        return s;
    }
}
