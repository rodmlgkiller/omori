package com.omori.omorimod.deepwell;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The DEEP WELL's ground (DeepWellTerrain): sand on rock, rocks standing out of it; nothing above it but the sea (air:
 * DeepWell swims it). No caves, no ores, nothing else: its things are drawn by the client (client/DeepWellDecor).
 */
public class DeepWellGenerator extends ChunkGenerator {

    public static final MapCodec<DeepWellGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)).apply(i, i.stable(DeepWellGenerator::new)));

    /** How deep its sand lies on its rock (blocks). */
    private static final int SAND_DEEP = 3;

    public DeepWellGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    /** What is at height y of the column whose floor is {@code floor} and whose top is {@code top}. */
    private static BlockState at(int y, int floor, int top) {
        if (y > top) {
            return Blocks.AIR.defaultBlockState();
        }
        if (y > floor) {
            return DeepWellBlocks.ROCK.get().defaultBlockState();
        }
        return y > floor - SAND_DEEP ? DeepWellBlocks.SAND.get().defaultBlockState() : DeepWellBlocks.ROCK.get().defaultBlockState();
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), min = chunk.getMinBuildHeight();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int floor = DeepWellTerrain.floor(x0 + dx, z0 + dz), top = floor + DeepWellTerrain.rock(x0 + dx, z0 + dz);
                for (int y = min; y <= top; y++) {
                    BlockState state = at(y, floor, top);
                    chunk.setBlockState(p.set(dx, y, dz), state, false);
                    ocean.update(dx, y, dz, state);
                    surface.update(dx, y, dz, state);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk,
                             GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
    }

    @Override
    public int getGenDepth() {
        return 256;
    }

    @Override
    public int getSeaLevel() {
        return DeepWellTerrain.BOTTOM;
    }

    @Override
    public int getMinY() {
        return DeepWellTerrain.BOTTOM;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        return DeepWellTerrain.top(x, z) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        int floor = DeepWellTerrain.floor(x, z), top = floor + DeepWellTerrain.rock(x, z);
        BlockState[] states = new BlockState[level.getHeight()];
        for (int i = 0; i < states.length; i++) {
            states[i] = at(level.getMinBuildHeight() + i, floor, top);
        }
        return new NoiseColumn(level.getMinBuildHeight(), states);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("DEEP WELL floor " + DeepWellTerrain.floor(pos.getX(), pos.getZ()) + " rock " + DeepWellTerrain.rock(pos.getX(), pos.getZ()));
    }
}
