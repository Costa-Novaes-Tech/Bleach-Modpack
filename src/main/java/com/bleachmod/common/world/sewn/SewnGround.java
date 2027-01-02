package com.bleachmod.common.world.sewn;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.blending.Blender;
import java.util.List;
import java.util.concurrent.*;

/** Makes the floor of the sewn world and nothing else: one layer of blocks as far as anyone looks, so no place has to be built before a visit. */
public final class SewnGround extends ChunkGenerator {
    public static final Codec<SewnGround> CODEC = RecordCodecBuilder.create(i -> i.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)).apply(i, i.stable(SewnGround::new)));
    public SewnGround(BiomeSource biomes) { super(biomes); }
    @Override protected Codec<? extends ChunkGenerator> codec() { return CODEC; }

    @Override public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        var at = new BlockPos.MutableBlockPos(); int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) chunk.setBlockState(at.set(x0 + x, SewnLayout.FLOOR, z0 + z), SewnLayout.floor(x0 + x, z0 + z), false);
        Heightmap.primeHeightmaps(chunk, java.util.EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG)); return CompletableFuture.completedFuture(chunk);
    }
    @Override public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) { return SewnLayout.FLOOR + 1; }
    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        var column = new BlockState[SewnLayout.FLOOR + 1 - level.getMinBuildHeight()]; java.util.Arrays.fill(column, Blocks.AIR.defaultBlockState()); column[column.length - 1] = SewnLayout.floor(x, z); return new NoiseColumn(level.getMinBuildHeight(), column);
    }
    @Override public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) { }
    @Override public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) { }
    /** The empty biome would put its stone platform here. */
    @Override public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) { }
    @Override public void spawnOriginalMobs(WorldGenRegion region) { }
    @Override public int getMinY() { return 0; }
    @Override public int getGenDepth() { return 128; }
    @Override public int getSeaLevel() { return -63; }
    @Override public void addDebugScreenInfo(List<String> lines, RandomState random, BlockPos pos) { }
}
