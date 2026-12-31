package net.pglol.katamod;

import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.enums.DoorHinge;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * The city's doors: they slide, swing or roll up, and you see them do it (CityDoorView draws the part that moves). One block of
 * door each, with Upper over it for as high as it is; a row of them side by side opens as one.
 */
public final class CityDoor extends CityKit.Turned implements BlockEntityProvider {
    public static final BooleanProperty OPEN = Properties.OPEN;
    /** The way it slides, or the side it's hung on, seen from its front... from behind it, as the plans' x runs. */
    public static final EnumProperty<DoorHinge> SIDE = Properties.DOOR_HINGE;
    /** Locked, or not a door anyone opens: it rattles in its frame and stays shut. */
    public static final BooleanProperty LOCKED = Properties.LOCKED;
    public static BlockEntityType<Leaf> LEAF;

    public final String how;
    private final VoxelShape[] shapes = new VoxelShape[4];

    CityDoor(Settings s, String how, double[] box) {
        super(s);
        this.how = how;
        for (Direction d : Direction.Type.HORIZONTAL) shapes[d.getHorizontal()] = CityKit.turned(box, d);
        setDefaultState(getDefaultState().with(OPEN, false).with(SIDE, DoorHinge.LEFT).with(LOCKED, false));
    }

    static void register() {
        Block[] doors = CityKit.ALL.values().stream().filter(b -> b instanceof CityDoor).toArray(Block[]::new);
        LEAF = Registry.register(Registries.BLOCK_ENTITY_TYPE, Identifier.of(KataMod.ID, "door"), BlockEntityType.Builder.create(Leaf::new, doors).build(null));
        net.pglol.kata.api.KataApi.onLook((st, w, p, who) -> {
            if (st.getBlock() instanceof Upper) {
                BlockPos d = Upper.door(w, p);
                if (d == null) return null;
                st = w.getBlockState(d);
            }
            return !(st.getBlock() instanceof CityDoor c) || c.how.equals("auto") ? null : st.get(OPEN) ? "Close" : "Open";
        });
    }

    public int high() {
        return how.equals("garage") || how.equals("part") ? 3 : 2;
    }

    /** Ticks from shut to open. */
    public float takes() {
        return switch (how) { case "garage" -> 34; case "part" -> 22; case "auto" -> 11; case "swing" -> 9; default -> 8; };
    }

    /** What moves. Where it is belongs to whoever's drawing it: `from` at `since`, on the way to `to`. */
    public static final class Leaf extends BlockEntity {
        public float from, to = -1;
        public double since, shook = -1000;

        public Leaf(BlockPos pos, BlockState state) {
            super(LEAF, pos, state);
        }

        @Override
        public boolean onSyncedBlockEvent(int type, int data) {
            if (type != 1) return super.onSyncedBlockEvent(type, data);
            if (world != null && world.isClient) shook = world.getTime();
            return true;
        }
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> b) {
        super.appendProperties(b);
        b.add(OPEN, SIDE, LOCKED);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new Leaf(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient || !how.equals("auto") || type != LEAF) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<Leaf>) (w, p, s, leaf) -> {
            if ((w.getTime() + p.asLong()) % 4 != 0) return;
            boolean near = !w.getEntitiesByClass(LivingEntity.class, new Box(p).expand(2.4, 1, 2.4), e -> e.isAlive() && !e.isSpectator()).isEmpty();
            if (near != s.get(OPEN)) move(w, p, s, near);
        };
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext c) {
        for (int i = 1; i < high(); i++) if (!c.getWorld().getBlockState(c.getBlockPos().up(i)).canReplace(c)) return null;
        BlockState s = super.getPlacementState(c);
        // (beside one like it, it goes the other way, so the two part in the middle)
        BlockState by = c.getWorld().getBlockState(c.getBlockPos().offset(along(s).getOpposite()));
        return by.isOf(this) && by.get(FACING) == s.get(FACING) ? s.with(SIDE, DoorHinge.RIGHT) : s;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        fill(world, pos);
    }

    void fill(World world, BlockPos pos) {
        for (int i = 1; i < high(); i++) world.setBlockState(pos.up(i), CityKit.ALL.get("upper").getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState now, boolean moved) {
        if (!now.isOf(this)) for (int i = 1; i < high(); i++) if (world.getBlockState(pos.up(i)).getBlock() instanceof Upper) world.removeBlock(pos.up(i), false);
        super.onStateReplaced(state, world, pos, now, moved);
    }

    @Override
    protected BlockState mirror(BlockState s, BlockMirror m) {
        return m == BlockMirror.NONE ? s : super.mirror(s, m).cycle(SIDE);
    }

    /** The way x runs in a plan, for one that faces this way. */
    static Direction along(BlockState s) {
        return s.get(FACING).rotateYClockwise();
    }

    /** How many like it stand beside it, that way. */
    public int run(BlockView w, BlockPos p, BlockState s, boolean right) {
        Direction d = right ? along(s) : along(s).getOpposite();
        int n = 0;
        while (n < 16 && same(w.getBlockState(p.offset(d, n + 1)), s)) n++;
        return n;
    }

    /** How many like it stand between it and the end of the row on the side it goes to. */
    public int beside(BlockView w, BlockPos p, BlockState s) {
        Direction d = s.get(SIDE) == DoorHinge.LEFT ? along(s).getOpposite() : along(s);
        int n = 0;
        while (n < 8 && same(w.getBlockState(p.offset(d, n + 1)), s)) n++;
        return n;
    }

    private boolean same(BlockState o, BlockState s) {
        return o.isOf(this) && o.get(FACING) == s.get(FACING);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (how.equals("auto")) return ActionResult.PASS;
        if (!world.isClient) {
            if (!state.get(OPEN) && stuck(world, pos, state)) rattle(world, pos, state);
            else move(world, pos, state, !state.get(OPEN));
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    protected boolean onSyncedBlockEvent(BlockState state, World world, BlockPos pos, int type, int data) {
        BlockEntity e = world.getBlockEntity(pos);
        return e != null && e.onSyncedBlockEvent(type, data);
    }

    private List<BlockPos> row(World world, BlockPos pos, BlockState state) {
        List<BlockPos> row = new ArrayList<>(List.of(pos));
        for (Direction d : new Direction[] {along(state), along(state).getOpposite()})
            for (int i = 1; i <= 16 && same(world.getBlockState(pos.offset(d, i)), state); i++) row.add(pos.offset(d, i));
        return row;
    }

    /** Nothing will open it: locked, a shop's shutter with nobody in, or a door on the front of something solid. */
    private boolean stuck(World world, BlockPos pos, BlockState state) {
        boolean blind = true;
        for (BlockPos p : row(world, pos, state)) {
            if (world.getBlockState(p).get(LOCKED)) return true;
            BlockPos in = p.offset(state.get(FACING).getOpposite());
            if (how.equals("garage") && Residents.closed(world, p)) return true;
            blind &= world.getBlockState(in).isFullCube(world, in) && world.getBlockState(in.up()).isFullCube(world, in.up());
        }
        return blind;
    }

    /** Tried, and it won't: the whole row of it shakes in its frame. */
    private void rattle(World world, BlockPos pos, BlockState state) {
        for (BlockPos p : row(world, pos, state)) world.addSyncedBlockEvent(p, this, 1, 0);
        world.playSound(null, pos, how.equals("garage") ? SoundEvents.BLOCK_CHAIN_HIT : SoundEvents.BLOCK_CHEST_LOCKED, SoundCategory.BLOCKS, .7f, how.equals("garage") ? .7f : .9f);
        if (how.equals("garage")) world.playSound(null, pos, SoundEvents.BLOCK_COPPER_DOOR_CLOSE, SoundCategory.BLOCKS, .35f, .6f);
    }

    /** Opens or shuts the whole row it's in. */
    public void move(World world, BlockPos pos, BlockState state, boolean open) {
        for (BlockPos p : row(world, pos, state)) world.setBlockState(p, world.getBlockState(p).with(OPEN, open), Block.NOTIFY_LISTENERS);
        var sound = switch (how) {
            case "garage" -> SoundEvents.BLOCK_CHAIN_PLACE;
            case "swing" -> open ? SoundEvents.BLOCK_WOODEN_DOOR_OPEN : SoundEvents.BLOCK_WOODEN_DOOR_CLOSE;
            default -> open ? SoundEvents.BLOCK_BAMBOO_WOOD_DOOR_OPEN : SoundEvents.BLOCK_BAMBOO_WOOD_DOOR_CLOSE;
        };
        world.playSound(null, pos, sound, SoundCategory.BLOCKS, .6f, how.equals("garage") ? .6f : how.equals("auto") ? 1.5f : 1.1f);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos p, ShapeContext c) {
        return shapes[s.get(FACING).getHorizontal()];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockView w, BlockPos p, ShapeContext c) {
        return s.get(OPEN) ? VoxelShapes.empty() : getOutlineShape(s, w, p, c);
    }

    /** Over a door: nothing to see, and whatever the door under it is. */
    static final class Upper extends Block {
        Upper(Settings s) {
            super(s);
        }

        private static BlockPos door(BlockView w, BlockPos p) {
            for (int i = 1; i < 3; i++) if (w.getBlockState(p.down(i)).getBlock() instanceof CityDoor d) return i < d.high() ? p.down(i) : null;
            return null;
        }

        @Override
        protected BlockRenderType getRenderType(BlockState s) {
            return BlockRenderType.INVISIBLE;
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos p, ShapeContext c) {
            BlockPos d = door(w, p);
            return d == null ? VoxelShapes.empty() : w.getBlockState(d).getOutlineShape(w, d, c);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockView w, BlockPos p, ShapeContext c) {
            BlockPos d = door(w, p);
            return d == null ? VoxelShapes.empty() : w.getBlockState(d).getCollisionShape(w, d, c);
        }

        @Override
        protected ActionResult onUse(BlockState s, World w, BlockPos p, PlayerEntity player, BlockHitResult hit) {
            BlockPos d = door(w, p);
            return d == null ? ActionResult.PASS : w.getBlockState(d).onUse(w, player, hit.withBlockPos(d));
        }

        @Override
        public BlockState onBreak(World w, BlockPos p, BlockState s, PlayerEntity player) {
            BlockPos d = door(w, p);
            if (d != null && !w.isClient) w.breakBlock(d, false, player);
            return super.onBreak(w, p, s, player);
        }
    }
}
