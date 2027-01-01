package net.pglol.katamod;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.DoorHinge;
import net.minecraft.block.enums.SlabType;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the places laid out in tools/city (city/NAME.txt: the names used, a blank line, then runs of them, `y z x how-many which`).
 * What stands is exactly what was drawn there.
 */
public final class CityPlan {
    private CityPlan() {}

    /** What there is to build (tools/city writes the list). */
    static final String[] PLANS = index();
    private static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    private static String[] index() {
        try (var in = CityPlan.class.getResourceAsStream("/city/index.txt")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).trim().split("\\s+");
        } catch (IOException e) {
            throw new IllegalStateException("The city's list of places can't be read", e);
        }
    }

    /** What's left to do of a whole town, a piece every few ticks so the server's never held up long. */
    private static final java.util.ArrayDeque<Runnable> TOWN = new java.util.ArrayDeque<>();
    private static int beat;
    /** Every upright link laid, till it's known which of them hang (see Hung). */
    private static final List<BlockPos> LINES = new ArrayList<>();
    private static final List<BlockPos> WET = new ArrayList<>();

    private static int pieces;

    /** Still going up. */
    static boolean laying() {
        return !TOWN.isEmpty();
    }

    static int percent() {
        return pieces == 0 ? 0 : 100 - TOWN.size() * 100 / pieces;
    }

    /** The whole of it, at `at`, in this source's world. */
    static void lay(ServerCommandSource src, BlockPos at) {
        PLACED.clear();
        SPOTS = null;
        town(src, at);
    }

    /** /kata town: everything in city/town.map, `at` being its 0 0 0. */
    private static int town(ServerCommandSource src, BlockPos at) {
        if (!TOWN.isEmpty()) {
            src.sendError(Text.literal("It's being built already."));
            return 0;
        }
        ServerWorld w = src.getWorld();
        try (var in = CityPlan.class.getResourceAsStream("/city/town.map")) {
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] a = line.trim().split(" ");
                if (a[0].equals("clear")) TOWN.add(() -> {
                    for (BlockPos p : BlockPos.iterate(at.add(num(a[1]), num(a[2]), num(a[3])), at.add(num(a[4]), num(a[5]), num(a[6])))) w.setBlockState(p, Blocks.AIR.getDefaultState(), FLAGS);
                });
                else if (a[0].equals("car")) TOWN.add(() -> {
                    var stand = at.toBottomCenterPos().add(Double.parseDouble(a[3]) - .5, Double.parseDouble(a[4]), Double.parseDouble(a[5]) - .5);
                    w.getChunk(BlockPos.ofFloored(stand));
                    w.getEntitiesByClass(Car.class, net.minecraft.util.math.Box.of(stand, 3, 3, 3), c -> !c.driven()).forEach(net.minecraft.entity.Entity::discard); // (the one from last time)
                    Car.put(w, a[1], a[2], stand, Float.parseFloat(a[6]), false);
                });
                else if (a[0].equals("place")) TOWN.add(() -> place(src, a[1], at.add(num(a[2]), a.length > 5 ? num(a[5]) : 0, num(a[3])), num(a[4])));
            }
        } catch (IOException e) {
            src.sendError(Text.literal(e.getMessage()));
            return 0;
        }
        TOWN.add(() -> { // (what hangs, once everything it might hang from is there)
            Hung.settle(w, LINES);
            LINES.clear();
            CityKit.Wet.fill(w, WET);
            WET.clear();
        });
        TOWN.add(() -> src.sendFeedback(() -> Text.literal("The town stands."), true));
        return pieces = TOWN.size();
    }

    private static int num(String s) {
        return Integer.parseInt(s);
    }

    static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(CityPlan::load);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> TOWN.clear());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (!TOWN.isEmpty() && ++beat % 4 == 0) laid(TOWN.poll());
        });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").then(CommandManager.literal("town").requires(s -> s.hasPermissionLevel(2))
            .then(CommandManager.argument("at", BlockPosArgumentType.blockPos()).executes(c -> town(c.getSource(), BlockPosArgumentType.getBlockPos(c, "at")))))));
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").then(CommandManager.literal("place").requires(s -> s.hasPermissionLevel(2))
            .then(CommandManager.argument("plan", StringArgumentType.word()).suggests((c, b) -> CommandSource.suggestMatching(PLANS, b))
                .then(CommandManager.argument("at", BlockPosArgumentType.blockPos()).executes(c -> place(c.getSource(), StringArgumentType.getString(c, "plan"), BlockPosArgumentType.getBlockPos(c, "at"), 0))
                    .then(CommandManager.argument("turn", IntegerArgumentType.integer(0, 3)).executes(c -> place(c.getSource(), StringArgumentType.getString(c, "plan"), BlockPosArgumentType.getBlockPos(c, "at"), IntegerArgumentType.getInteger(c, "turn")))))))));
    }

    /** What's laid by a plan isn't something a player built. */
    private static void laid(Runnable r) {
        boolean was = TownEdits.ours;
        TownEdits.ours = true;
        try {
            r.run();
        } finally {
            TownEdits.ours = was;
        }
    }

    private static int place(ServerCommandSource src, String plan, BlockPos at, int turn) {
        boolean was = TownEdits.ours;
        TownEdits.ours = true;
        try {
            int n = build(src.getWorld(), plan, at, turn);
            src.sendFeedback(() -> Text.literal("Built " + plan + ": " + n + " blocks."), true);
            return n;
        } catch (IOException | IllegalArgumentException e) {
            src.sendError(Text.literal(e.getMessage()));
            return 0;
        } finally {
            TownEdits.ours = was;
        }
    }

    /** A tube with others run into its side: which sides is in its name (n e s w, as it stands upright). */
    private static final java.util.regex.Pattern ARMED = java.util.regex.Pattern.compile("((?:bar_steel|bar_bamboo|bar_red|office_pipe_hot|office_pipe)_)([nesw]+)\\[([xyz])]");
    /** For each way a tube runs, where its n, e, s and w really are. */
    private static final java.util.Map<String, String> SIDES = java.util.Map.of("y", "nesw", "x", "dsun", "z", "dwue");

    /** The same tube turned with its building: turning the block alone would leave its arms where they were. */
    private static String turnArms(java.util.regex.Matcher m, int turn) {
        String was = SIDES.get(m.group(3)), axis = turn % 2 == 0 || m.group(3).equals("y") ? m.group(3) : m.group(3).equals("x") ? "z" : "x", now = SIDES.get(axis);
        boolean[] on = new boolean[4];
        for (char c : m.group(2).toCharArray()) {
            char way = was.charAt("nesw".indexOf(c));
            int k = "nesw".indexOf(way);
            on[now.indexOf(k < 0 ? way : "nesw".charAt((k + turn) % 4))] = true;
        }
        StringBuilder s = new StringBuilder(m.group(1));
        for (int i = 0; i < 4; i++) if (on[i]) s.append("nesw".charAt(i));
        return s + "[" + axis + "]";
    }

    /** Stands a plan with its own 0 0 0 at `at`, turned so many quarters clockwise. How many blocks it took. */
    static int build(ServerWorld world, String plan, BlockPos at, int turn) throws IOException {
        List<BlockState> of = new ArrayList<>();
        int n = 0;
        var pos = new BlockPos.Mutable();
        try (var in = plan.matches("[a-z0-9_]+") ? CityPlan.class.getResourceAsStream("/city/" + plan + ".txt") : null) {
            if (in == null) throw new IllegalArgumentException("No plan called " + plan + ".");
            boolean names = true;
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                if (line.isBlank()) {
                    names = false;
                    continue;
                }
                if (names) {
                    java.util.regex.Matcher armed = ARMED.matcher(line.trim());
                    of.add(armed.matches() ? state(turnArms(armed, turn)) : state(line.trim()).rotate(BlockRotation.values()[turn]));
                    continue;
                }
                String[] a = line.trim().split(" ");
                int y = Integer.parseInt(a[0]), z = Integer.parseInt(a[1]), x = Integer.parseInt(a[2]);
                BlockState s = of.get(Integer.parseInt(a[4]));
                for (int i = 0, k = Integer.parseInt(a[3]); i < k; i++, n++) {
                    int px = x + i, pz = z;
                    for (int t = 0; t < turn; t++) {
                        int w = px;
                        px = -pz;
                        pz = w;
                    }
                    world.setBlockState(pos.set(at.getX() + px, at.getY() + y, at.getZ() + pz), s, FLAGS);
                    if (Hung.loose(s)) LINES.add(pos.toImmutable());
                    if (s.getBlock() instanceof CityKit.Wet) WET.add(pos.toImmutable());
                }
            }
        }
        if (!laying()) {
            Hung.settle(world, LINES);
            LINES.clear();
            CityKit.Wet.fill(world, WET);
            WET.clear();
        }
        PLACED.put(plan, new Placed(world.getRegistryKey().getValue().toString(), at.getX(), at.getY(), at.getZ(), turn));
        SPOTS = null;
        Residents.moved();
        Finds.moved();
        save(world.getServer());
        return n;
    }

    // ---- what stands where, and the places in it that people use

    /** Where a plan was last built. */
    record Placed(String world, int x, int y, int z, int turn) { }

    /** A place someone can be: a seat, a bed, behind a counter, before one. `stand`: the block their feet are in when they've walked up to it. */
    record Spot(String plan, String world, String zone, String kind, Vec3d at, float yaw, BlockPos stand) { }

    static final Map<String, Placed> PLACED = new LinkedHashMap<>();
    private static List<Spot> SPOTS;
    private static final Gson GSON = new Gson();

    private static java.nio.file.Path file(MinecraftServer s) {
        return s.getSavePath(WorldSavePath.ROOT).resolve("kata").resolve("city.json");
    }

    private static void save(MinecraftServer s) {
        try {
            Files.createDirectories(file(s).getParent());
            Files.writeString(file(s), GSON.toJson(PLACED));
        } catch (IOException e) {
            net.pglol.kata.KataCore.LOG.warn("Where the city's places stand couldn't be saved", e);
        }
    }

    static void load(MinecraftServer s) {
        PLACED.clear();
        SPOTS = null;
        try {
            if (Files.exists(file(s))) PLACED.putAll(GSON.fromJson(Files.readString(file(s)), new TypeToken<LinkedHashMap<String, Placed>>() { }.getType()));
        } catch (IOException | RuntimeException e) {
            net.pglol.kata.KataCore.LOG.warn("Where the city's places stand couldn't be read", e);
        }
    }

    /** Every spot in every place that stands. */
    static List<Spot> spots() {
        if (SPOTS != null) return SPOTS;
        List<Spot> all = new ArrayList<>();
        PLACED.forEach((plan, o) -> {
            try (var in = CityPlan.class.getResourceAsStream("/city/" + plan + ".spots")) {
                if (in == null) return;
                for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                    String[] a = line.trim().split(" ");
                    if (a.length < 10) continue;
                    BlockPos at = turned(o, a, 2), stand = turned(o, a, 7);
                    Direction f = BlockRotation.values()[o.turn].rotate(Direction.byName(a[5]));
                    Vec3d p = new Vec3d(at.getX() + .5, at.getY() + Double.parseDouble(a[6]), at.getZ() + .5);
                    if (a[1].equals("bed")) p = p.add(f.getOffsetX() * .45, 0, f.getOffsetZ() * .45); // (their feet at the foot of it)
                    all.add(new Spot(plan, o.world, a[0], a[1], p, f.asRotation(), stand));
                }
            } catch (IOException e) {
                net.pglol.kata.KataCore.LOG.warn("The spots of {} can't be read", plan, e);
            }
        });
        return SPOTS = all;
    }

    private static Map<String, List<Spot>> BY;
    private static List<Spot> byOf;

    /** Those of one kind in one zone. */
    static List<Spot> spots(String zone, String kind) {
        List<Spot> all = spots();
        if (byOf != all) {
            BY = new java.util.HashMap<>();
            for (Spot s : all) {
                BY.computeIfAbsent(s.zone + '/' + s.kind, k -> new ArrayList<>()).add(s);
                if (s.kind.equals("pave")) BY.computeIfAbsent(s.zone + "/walk", k -> new ArrayList<>()).add(s); // (a pavement's somewhere to walk, too)
            }
            byOf = all;
        }
        return BY.getOrDefault(zone + '/' + kind, List.of());
    }

    private static BlockPos turned(Placed o, String[] a, int i) {
        int x = Integer.parseInt(a[i]), z = Integer.parseInt(a[i + 2]);
        for (int t = 0; t < o.turn; t++) {
            int w = x;
            x = -z;
            z = w;
        }
        return new BlockPos(o.x + x, o.y + Integer.parseInt(a[i + 1]), o.z + z);
    }

    /** `name`, or `name[facing/part]`: part is top or bottom of a slab or stairs, left or right of a door (and _locked). */
    private static BlockState state(String key) {
        int b = key.indexOf('[');
        String name = b < 0 ? key : key.substring(0, b);
        if (name.equals("water")) return Blocks.WATER.getDefaultState();
        Block block = CityKit.ALL.get(name);
        if (block == null) throw new IllegalArgumentException("The plan wants a block there isn't: " + name);
        BlockState s = block.getDefaultState();
        if (b < 0) return s;
        String[] in = key.substring(b + 1, key.length() - 1).split("/");
        if (in[0].length() == 1) { // (a line or a bar: the way it runs)
            Direction.Axis a = Direction.Axis.fromName(in[0]);
            return s.contains(Properties.AXIS) ? s.with(Properties.AXIS, a) : s.with(Properties.FACING, Direction.from(a, Direction.AxisDirection.POSITIVE));
        }
        if (!in[0].isEmpty()) s = s.with(Properties.HORIZONTAL_FACING, Direction.byName(in[0]));
        if (in.length < 2) return s;
        if (s.contains(Properties.SLAB_TYPE)) return s.with(Properties.SLAB_TYPE, in[1].equals("top") ? SlabType.TOP : SlabType.BOTTOM);
        if (s.contains(Properties.BLOCK_HALF)) return s.with(Properties.BLOCK_HALF, in[1].equals("top") ? BlockHalf.TOP : BlockHalf.BOTTOM);
        return s.contains(CityDoor.SIDE) ? s.with(CityDoor.SIDE, in[1].startsWith("right") ? DoorHinge.RIGHT : DoorHinge.LEFT).with(CityDoor.LOCKED, in[1].endsWith("_locked")) : s;
    }
}
