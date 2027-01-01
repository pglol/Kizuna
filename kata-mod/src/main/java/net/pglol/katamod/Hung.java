package net.pglol.katamod;

import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.pglol.kata.Bag;
import net.pglol.kata.KataEntities;

import java.util.List;

/**
 * What hangs by its top alone (a chain, a vine, a rope, and what's on the end of it) isn't part of the wall it's on: it's drawn
 * every frame, by where it's swung to (client: HungView). The block's still there to be taken hold of. `HANG` says which: it's
 * worked out from what's above and below once a place is laid ({@link #settle}).
 */
public final class Hung extends BlockEntity {
    public static final BooleanProperty HANG = BooleanProperty.of("hang");
    public static BlockEntityType<Hung> TYPE;
    /** (Client) the top of what it's part of, and when that was last looked for. */
    public BlockPos top;
    public long looked = -999;

    public Hung(BlockPos pos, BlockState state) {
        super(TYPE, pos, state);
    }

    static void register() {
        TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE, Identifier.of(KataMod.ID, "hung"), BlockEntityType.Builder.create(Hung::new, CityKit.ALL.values().stream().filter(b -> b instanceof CityKit.Line || b instanceof PunchBag).toArray(Block[]::new)).build(null));
        Bag.THERE = b -> bag(b.getWorld().getBlockState(BlockPos.ofFloored(b.getX(), b.getY() + 0.6, b.getZ())));
    }

    static boolean bag(BlockState s) {
        return s.getBlock() instanceof PunchBag;
    }

    /** One that swings about when it's touched (cloth, streamers, nets and a swing's own two chains go their own way: they stay as they're drawn). */
    static boolean loose(BlockState s) {
        if (!(s.getBlock() instanceof CityKit.Line l) || s.get(Properties.AXIS) != Direction.Axis.Y) return false;
        return l.loose;
    }

    /** Hanging or not, for each of these (every upright link that's been laid). */
    static void settle(World w, List<BlockPos> laid) {
        for (BlockPos p : laid) {
            BlockState s = w.getBlockState(p);
            if (!loose(s)) continue;
            BlockPos hi = p, lo = p;
            while (loose(w.getBlockState(hi.up()))) hi = hi.up();
            while (loose(w.getBlockState(lo.down()))) lo = lo.down();
            BlockState under = w.getBlockState(lo.down());
            boolean free = !w.getBlockState(hi.up()).isAir() && (bag(under) || under.getCollisionShape(w, lo.down()).isEmpty() && !(under.getBlock() instanceof CityKit.Line));
            if (s.get(HANG) != free) w.setBlockState(p, s.with(HANG, free), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }

    /** A punching bag: what's there to run into and to hit is the bag itself (see Kata Core's Bag), wherever somebody's near. */
    static final class PunchBag extends CityKit.Thing implements BlockEntityProvider, net.pglol.kata.api.OnLine {
        PunchBag(Settings s, double[] b) {
            super(s, b, true);
        }

        @Override
        protected BlockRenderType getRenderType(BlockState s) {
            return BlockRenderType.ENTITYBLOCK_ANIMATED;
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new Hung(pos, state);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
            if (world.isClient || type != TYPE) return null;
            return (w, p, s, e) -> {
                if ((w.getTime() + p.asLong()) % 20 != 0 || !(w instanceof ServerWorld sw)) return;
                Vec3d at = Vec3d.ofBottomCenter(p).add(0, -0.375, 0);
                if (w.getClosestPlayer(at.x, at.y, at.z, 40, false) == null || !w.getEntitiesByClass(Bag.class, new net.minecraft.util.math.Box(p), b -> true).isEmpty()) return;
                Bag b = new Bag(KataEntities.BAG, w);
                b.refreshPositionAndAngles(at.x, at.y, at.z, 0, 0);
                sw.spawnEntity(b);
            };
        }
    }
}
