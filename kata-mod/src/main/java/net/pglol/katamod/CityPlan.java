package net.pglol.katamod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.DoorHinge;
import net.minecraft.block.enums.SlabType;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds the places laid out in tools/city (city/NAME.txt: the names used, a blank line, then runs of them, `y z x how-many which`).
 * What stands is exactly what was drawn there.
 */
public final class CityPlan {
    private CityPlan() {}

    static final String[] PLANS = {"home_tiled", "home_modern", "home_corner", "dojo_lake", "street_asahina", "mall_hinata", "works_higashi"};
    private static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    static void register() {
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").then(CommandManager.literal("place").requires(s -> s.hasPermissionLevel(2))
            .then(CommandManager.argument("plan", StringArgumentType.word()).suggests((c, b) -> CommandSource.suggestMatching(PLANS, b))
                .then(CommandManager.argument("at", BlockPosArgumentType.blockPos()).executes(c -> place(c.getSource(), StringArgumentType.getString(c, "plan"), BlockPosArgumentType.getBlockPos(c, "at"), 0))
                    .then(CommandManager.argument("turn", IntegerArgumentType.integer(0, 3)).executes(c -> place(c.getSource(), StringArgumentType.getString(c, "plan"), BlockPosArgumentType.getBlockPos(c, "at"), IntegerArgumentType.getInteger(c, "turn")))))))));
    }

    private static int place(ServerCommandSource src, String plan, BlockPos at, int turn) {
        try {
            int n = build(src.getWorld(), plan, at, turn);
            src.sendFeedback(() -> Text.literal("Built " + plan + ": " + n + " blocks."), true);
            return n;
        } catch (IOException | IllegalArgumentException e) {
            src.sendError(Text.literal(e.getMessage()));
            return 0;
        }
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
                    of.add(state(line.trim()).rotate(BlockRotation.values()[turn]));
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
                }
            }
        }
        return n;
    }

    /** `name`, or `name[facing/part]`: part is top or bottom of a slab or stairs, left or right of a door. */
    private static BlockState state(String key) {
        int b = key.indexOf('[');
        String name = b < 0 ? key : key.substring(0, b);
        if (name.equals("water")) return Blocks.WATER.getDefaultState();
        Block block = CityKit.ALL.get(name);
        if (block == null) throw new IllegalArgumentException("The plan wants a block there isn't: " + name);
        BlockState s = block.getDefaultState();
        if (b < 0) return s;
        String[] in = key.substring(b + 1, key.length() - 1).split("/");
        if (!in[0].isEmpty()) s = s.with(Properties.HORIZONTAL_FACING, Direction.byName(in[0]));
        if (in.length < 2) return s;
        if (s.contains(Properties.SLAB_TYPE)) return s.with(Properties.SLAB_TYPE, in[1].equals("top") ? SlabType.TOP : SlabType.BOTTOM);
        if (s.contains(Properties.BLOCK_HALF)) return s.with(Properties.BLOCK_HALF, in[1].equals("top") ? BlockHalf.TOP : BlockHalf.BOTTOM);
        return s.contains(CityDoor.SIDE) ? s.with(CityDoor.SIDE, in[1].equals("right") ? DoorHinge.RIGHT : DoorHinge.LEFT) : s;
    }
}
