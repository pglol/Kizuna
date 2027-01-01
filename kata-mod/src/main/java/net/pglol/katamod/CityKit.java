package net.pglol.katamod;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.*;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.pglol.kata.KataCore;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The city's own blocks. What there is comes from kata_city.txt, which tools/city/kit.py writes along with the textures and
 * models: a line each of name, kind, light and (for a thing that isn't a whole block) the box it fills, facing north.
 */
public final class CityKit {
    private CityKit() {}

    public static final Map<String, Block> ALL = new LinkedHashMap<>();
    /** Drawn with holes in it, or seen through. */
    public static final java.util.List<Block> HOLED = new java.util.ArrayList<>(), CLEAR = new java.util.ArrayList<>();

    /** Turned to face one of four ways. */
    public static class Turned extends Block {
        public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

        Turned(Settings s) {
            super(s);
            setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext c) {
            return getDefaultState().with(FACING, c.getHorizontalPlayerFacing().getOpposite());
        }

        @Override
        protected BlockState rotate(BlockState s, BlockRotation r) {
            return s.with(FACING, r.rotate(s.get(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState s, BlockMirror m) {
            return s.rotate(m.getRotation(s.get(FACING)));
        }
    }

    /** A thing with a shape of its own; `walk`: nothing to bump into. */
    static class Thing extends Turned {
        private final VoxelShape[] shapes = new VoxelShape[4];
        private final boolean walk;

        Thing(Settings s, double[] b, boolean walk) {
            super(s);
            this.walk = walk;
            for (Direction d : Direction.Type.HORIZONTAL) shapes[d.getHorizontal()] = turned(b, d);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos p, ShapeContext c) {
            return shapes[s.get(FACING).getHorizontal()];
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockView w, BlockPos p, ShapeContext c) {
            return walk ? VoxelShapes.empty() : getOutlineShape(s, w, p, c);
        }
    }

    /** What stands or floats in the water and doesn't fill its block: the water comes right up to it, round whatever shape it is. */
    static final class Wet extends Thing implements net.minecraft.block.Waterloggable {
        /** (Nothing hollow: an open boat would have the sea in it.) */
        static final String WHICH = "harbour_bow_.*|harbour_tetra.*|borders_tetra.*|canal_(pile|grille|gate|barge|turtle).*|forestarena_(log|stone).*|building_raft|pillar|timber_steel";

        Wet(Settings s, double[] b, boolean walk) {
            super(s, b, walk);
            setDefaultState(getDefaultState().with(Properties.WATERLOGGED, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> b) {
            super.appendProperties(b);
            b.add(Properties.WATERLOGGED);
        }

        @Override
        protected net.minecraft.fluid.FluidState getFluidState(BlockState s) {
            return s.get(Properties.WATERLOGGED) ? net.minecraft.fluid.Fluids.WATER.getStill(false) : super.getFluidState(s);
        }

        /** Lets the water in to those that have it beside them, and on from each to the next. */
        static void fill(net.minecraft.world.World w, java.util.Collection<BlockPos> at) {
            java.util.Set<BlockPos> dry = new java.util.HashSet<>(at);
            for (boolean more = true; more; ) {
                more = false;
                for (var i = dry.iterator(); i.hasNext(); ) {
                    BlockPos p = i.next();
                    BlockState s = w.getBlockState(p);
                    if (!(s.getBlock() instanceof Wet) || s.get(Properties.WATERLOGGED)) {
                        i.remove();
                        continue;
                    }
                    for (Direction d : Direction.Type.HORIZONTAL) {
                        if (!w.getFluidState(p.offset(d)).isStill()) continue;
                        w.setBlockState(p, s.with(Properties.WATERLOGGED, true), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                        i.remove();
                        more = true;
                        break;
                    }
                }
            }
        }
    }

    /** A pipe or a post: gone up hand over hand. */
    static final class Held extends Thing implements net.pglol.kata.api.Upright {
        Held(Settings s, double[] b) {
            super(s, b, false);
        }
    }

    /** A chain, a rope, a vine. Hanging, there's nothing to run into: you go through it or you take hold of it. */
    static final class Line extends net.minecraft.block.ChainBlock implements net.minecraft.block.BlockEntityProvider, net.pglol.kata.api.Hanging {
        /** It dangles when it's hung by the top alone. */
        final boolean loose;

        Line(Settings s, boolean loose) {
            super(s);
            this.loose = loose;
            setDefaultState(getDefaultState().with(Hung.HANG, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> b) {
            super.appendProperties(b);
            b.add(Hung.HANG);
        }

        @Override
        public BlockState still(BlockState s) {
            return s.with(Hung.HANG, false);
        }

        @Override
        public net.minecraft.block.entity.BlockEntity createBlockEntity(BlockPos p, BlockState s) {
            return s.get(Hung.HANG) ? new Hung(p, s) : null;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockView w, BlockPos p, ShapeContext c) {
            return s.get(AXIS) == Direction.Axis.Y ? VoxelShapes.empty() : super.getCollisionShape(s, w, p, c);
        }
    }

    /** A stiff bar: a handrail, a scaffold tube, a laundry pole. */
    static final class Bar extends net.minecraft.block.RodBlock {
        Bar(Settings s) {
            super(s);
            setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.UP));
        }

        @Override
        protected com.mojang.serialization.MapCodec<? extends net.minecraft.block.RodBlock> getCodec() {
            return createCodec(Bar::new);
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext c) {
            return getDefaultState().with(FACING, c.getSide());
        }
    }

    public static boolean isBag(BlockState s) {
        return Hung.bag(s);
    }

    static void register() {
        try (var in = new BufferedReader(new InputStreamReader(CityKit.class.getResourceAsStream("/kata_city.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) if (!line.isBlank()) one(line.trim().split(" "));
        } catch (Exception e) {
            throw new IllegalStateException("The city's blocks (kata_city.txt) can't be read", e);
        }
        CityDoor.register();
        Hung.register();
        CityPlan.register();
        Registry.register(Registries.ITEM_GROUP, Identifier.of(KataMod.ID, "city"), FabricItemGroup.builder().displayName(Text.literal("Kata City"))
            .icon(() -> new ItemStack(ALL.get("vend"))).entries((c, out) -> ALL.values().forEach(b -> out.add(b))).build());
        KataCore.LOG.info("The city's blocks: {}", ALL.size());
    }

    private static double[] box(String[] a) {
        double[] box = new double[a.length - 3]; // (six to a box)
        for (int i = 0; i < box.length; i++) box[i] = Double.parseDouble(a[3 + i]) / 16;
        return box;
    }

    /** A box as it stands facing each of the four ways. */
    static VoxelShape turned(double[] b, Direction d) {
        if (b.length > 6) {
            VoxelShape all = VoxelShapes.empty();
            for (int i = 0; i < b.length; i += 6) all = VoxelShapes.union(all, turned(java.util.Arrays.copyOfRange(b, i, i + 6), d));
            return all.simplify();
        }
        return switch (d) {
            case EAST -> VoxelShapes.cuboid(1 - b[5], b[1], b[0], 1 - b[2], b[4], b[3]);
            case SOUTH -> VoxelShapes.cuboid(1 - b[3], b[1], 1 - b[5], 1 - b[0], b[4], 1 - b[2]);
            case WEST -> VoxelShapes.cuboid(b[2], b[1], 1 - b[3], b[5], b[4], 1 - b[0]);
            default -> VoxelShapes.cuboid(b[0], b[1], b[2], b[3], b[4], b[5]);
        };
    }

    private static void one(String[] a) {
        String name = a[0], kind = a[1];
        Block b;
        if (kind.equals("slab")) b = new SlabBlock(AbstractBlock.Settings.copy(ALL.get(a[2])));
        else if (kind.equals("stairs")) b = new StairsBlock(ALL.get(a[2]).getDefaultState(), AbstractBlock.Settings.copy(ALL.get(a[2])));
        else {
            int light = Integer.parseInt(a[2]);
            var s = AbstractBlock.Settings.create().strength(2, 9).sounds(kind.equals("clear") ? BlockSoundGroup.GLASS : BlockSoundGroup.STONE).luminance(x -> light);
            b = switch (kind) {
                case "part", "slide", "auto", "swing", "garage" -> new CityDoor(s.nonOpaque().suffocates(Blocks::never).blockVision(Blocks::never), kind, box(a));
                case "upper" -> new CityDoor.Upper(s.nonOpaque().suffocates(Blocks::never).blockVision(Blocks::never));
                case "turn" -> new Turned(s);
                case "clear" -> new TransparentBlock(s.nonOpaque().suffocates(Blocks::never).blockVision(Blocks::never));
                case "line" -> new Line(s.nonOpaque().sounds(BlockSoundGroup.CHAIN), !name.matches(".*(swing|sheet|bolt|loom|koi|net|ladder|rainchain).*"));
                case "bag" -> new Hung.PunchBag(s.nonOpaque().suffocates(Blocks::never).blockVision(Blocks::never), box(a));
                case "bar" -> new Bar(s.nonOpaque().sounds(BlockSoundGroup.METAL));
                case "hold" -> new Held(s.nonOpaque().suffocates(Blocks::never).blockVision(Blocks::never), box(a));
                case "prop", "walk" -> name.startsWith("play_") ? new Play(s.nonOpaque().suffocates(Blocks::never).blockVision(Blocks::never), box(a), name) : name.matches(Wet.WHICH) ? new Wet(s.nonOpaque().suffocates(Blocks::never).blockVision(Blocks::never), box(a), kind.equals("walk")) : new Thing(s.nonOpaque().suffocates(Blocks::never).blockVision(Blocks::never), box(a), kind.equals("walk"));
                default -> new Block(s);
            };
            if (kind.equals("clear")) CLEAR.add(b);
            if (kind.equals("line") || kind.equals("bar")) HOLED.add(b);
            if (b instanceof Thing || b instanceof CityDoor) (name.startsWith("shop_glass") || name.contains("_view") || name.startsWith("escalator") || name.equals("slide_glass") || name.equals("clear_roof") || name.equals("rail_glass") ? CLEAR : HOLED).add(b);
        }
        Identifier id = Identifier.of(KataMod.ID, name);
        Registry.register(Registries.BLOCK, id, b);
        Registry.register(Registries.ITEM, id, new BlockItem(b, new Item.Settings()));
        ALL.put(name, b);
    }
}
