package net.pglol.katamod;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.FlatChunkGenerator;
import net.minecraft.world.gen.chunk.FlatChunkGeneratorConfig;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.pglol.kata.KataCore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.concurrent.CompletableFuture;

/**
 * What the town stands on, and what's round it: an island as wide as the plan (bare ground, for the plan to be laid on) in a
 * shallow sea with no end to it. Where a world has the endless grass there used to be, that goes under water as it's come to.
 */
public final class TownLand extends FlatChunkGenerator {
    public static final MapCodec<TownLand> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(FlatChunkGeneratorConfig.CODEC.fieldOf("settings").forGetter(FlatChunkGenerator::getConfig)).apply(i, TownLand::new));
    /** The plan's own bounds (tools/city/town.py: X0, Z0, X1, Z1). */
    private static final int X0 = Town.AT.getX() - 130, Z0 = Town.AT.getZ() - 150, X1 = Town.AT.getX() + 466, Z1 = Town.AT.getZ() + 610;
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.getDefaultState(), DIRT = Blocks.DIRT.getDefaultState(), AIR = Blocks.AIR.getDefaultState(), SAND = Blocks.SAND.getDefaultState(), WATER = Blocks.WATER.getDefaultState();

    public TownLand(FlatChunkGeneratorConfig config) {
        super(config);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }

    static boolean land(int x, int z) {
        return x >= X0 && x < X1 && z >= Z0 && z < Z1;
    }

    /** What's at this height (G - 5 and up) with nothing built. */
    static BlockState bare(int x, int y, int z) {
        if (land(x, z)) return y == Town.G - 1 ? GRASS : y < Town.G - 1 ? DIRT : AIR;
        return y == Town.G - 5 ? SAND : y == Town.G - 4 || y == Town.G - 3 ? WATER : AIR;
    }

    /** All of this chunk's sea. */
    private static boolean sea(ChunkPos c) {
        return c.getEndX() < X0 || c.getStartX() >= X1 || c.getEndZ() < Z0 || c.getStartZ() >= Z1;
    }

    @Override
    public CompletableFuture<Chunk> populateNoise(Blender blender, NoiseConfig noise, StructureAccessor structures, Chunk chunk) {
        return super.populateNoise(blender, noise, structures, chunk).thenApply(c -> {
            BlockPos.Mutable at = new BlockPos.Mutable();
            Heightmap floor = c.getHeightmap(Heightmap.Type.OCEAN_FLOOR_WG), top = c.getHeightmap(Heightmap.Type.WORLD_SURFACE_WG);
            int x0 = c.getPos().getStartX(), z0 = c.getPos().getStartZ();
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                if (land(x0 + x, z0 + z)) continue;
                for (int y = Town.G - 1; y >= Town.G - 5; y--) {
                    BlockState s = bare(x0 + x, y, z0 + z);
                    c.setBlockState(at.set(x, y, z), s, false);
                    floor.trackUpdate(x, y, z, s);
                    top.trackUpdate(x, y, z, s);
                }
            }
            return c;
        });
    }

    /** Chunks of the old grass, waiting to go under. */
    private static final ArrayDeque<ChunkPos> OLD = new ArrayDeque<>();

    static void register() {
        Registry.register(Registries.CHUNK_GENERATOR, Identifier.of(KataCore.ID, "town"), CODEC);
        ServerChunkEvents.CHUNK_LOAD.register((w, c) -> {
            if (w.getRegistryKey() == Town.WORLD && sea(c.getPos()) && c.getBlockState(c.getPos().getBlockPos(8, Town.G - 1, 8)).isOf(Blocks.GRASS_BLOCK)) OLD.add(c.getPos());
        });
        ServerTickEvents.END_WORLD_TICK.register(w -> {
            if (w.getRegistryKey() != Town.WORLD) return;
            for (int n = 0; n < 6 && !OLD.isEmpty(); n++) flood(w, OLD.poll());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> OLD.clear());
    }

    private static void flood(ServerWorld w, ChunkPos p) {
        Chunk c = w.getChunkManager().getWorldChunk(p.x, p.z);
        if (c == null) return; // (gone again: it's seen to the next time it's come to)
        BlockPos.Mutable at = new BlockPos.Mutable();
        for (int y = Town.G - 1; y >= Town.G - 5; y--) for (int x = p.getStartX(); x <= p.getEndX(); x++) for (int z = p.getStartZ(); z <= p.getEndZ(); z++) {
            BlockState had = c.getBlockState(at.set(x, y, z));
            if (had.isOf(Blocks.GRASS_BLOCK) || had.isOf(Blocks.DIRT)) w.setBlockState(at, bare(x, y, z), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }

    /** Distant Horizons' own pictures of the town as it was before (and only those): it draws them past the real thing until each bit's been walked up to again. */
    public static void forget(Path town) {
        if (!Files.isDirectory(town)) return;
        try (var all = Files.walk(town, 3)) {
            for (Path p : all.filter(q -> q.getFileName().toString().startsWith("DistantHorizons.sqlite")).toList()) {
                Files.deleteIfExists(p);
                KataCore.LOG.info("Distant Horizons' pictures of the old town are gone: {}", p);
            }
        } catch (Exception e) {
            KataCore.LOG.warn("Distant Horizons' pictures of the old town couldn't be cleared", e);
        }
    }
}
