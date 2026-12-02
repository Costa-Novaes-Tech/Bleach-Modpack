package com.bleachmod.client.lod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.material.MapColor;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * High-detail 2-tier micro-voxel terrain, coherent woodland, river & blocklight sampler for
 * **Bleach Horizon LOD v6 (Item 23)**:
 * <ul>
 *   <li><b>Tier 1 (Exact 8x8 = 2x2-block micro-voxels):</b> Captures real loaded chunks with 4x finer detail
 *       (real tree silhouettes, houses, cliffs, narrow rivers & real {@link LightLayer#BLOCK}).</li>
 *   <li><b>Tier 2 (Crisp 8x8 up to 14c -> 4x4 up to 28c):</b> Reuses Minecraft's native 4x4 noise-biome grid
 *       across each 2x2 micro-voxel quartet (75% fewer biome lookups!), using {@code OCEAN_FLOOR_WG} for exact
 *       seabed depth & river carving, plus coherent woodland grove clustering (no scattered lollipop pins!).</li>
 * </ul>
 */
public final class HorizonLodSampler {
    private static final int[] OFFSETS_8 = {1, 3, 5, 7, 9, 11, 13, 15};
    private static final int[] OFFSETS_4 = {2, 6, 10, 14};

    private final ConcurrentHashMap<Long, HorizonLodData.ChunkLod> chunkMap;
    private final ConcurrentHashMap<Long, Boolean> dirtyRegions;
    // 2-stage progressive queues: fast 4x4 fills 100% of circular horizon first (<0.4s, zero square corners!),
    // then refineQueue8x8 silently upgrades inner chunks (<=14c) to ultra-crisp 2x2-block micro-voxels!
    private final ConcurrentLinkedQueue<Long> fastQueue4x4 = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<Long> refineQueue8x8 = new ConcurrentLinkedQueue<>();
    private final ConcurrentHashMap<Long, Boolean> queuedFast = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Boolean> queuedRefine = new ConcurrentHashMap<>();
    private final AtomicBoolean running = new AtomicBoolean(false);

    private volatile ServerLevel activeServerLevel;
    private volatile int generationId = 0;
    private Thread[] workerThreads;

    public HorizonLodSampler(ConcurrentHashMap<Long, HorizonLodData.ChunkLod> chunkMap,
                             ConcurrentHashMap<Long, Boolean> dirtyRegions) {
        this.chunkMap = chunkMap;
        this.dirtyRegions = dirtyRegions;
    }

    /** Tier-1 exact 8x8 (2x2-block micro-voxel!) sampler on a real loaded client chunk. */
    public HorizonLodData.ChunkLod sampleLoadedChunk(ClientLevel level, LevelChunk chunk) {
        int cx = chunk.getPos().x;
        int cz = chunk.getPos().z;
        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight() - 1;
        BlockColors colors = Minecraft.getInstance().getBlockColors();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        short[] surfaceY = new short[64];
        short[] waterY = new short[64];
        int[] rgb = new int[64];
        byte[] flags = new byte[64];
        byte[] treeHeight = new byte[64];
        int[] treeRgb = new int[64];

        for (int gz = 0; gz < 8; gz++) {
            int lz = OFFSETS_8[gz];
            int wz = (cz << 4) + lz;
            for (int gx = 0; gx < 8; gx++) {
                int lx = OFFSETS_8[gx];
                int wx = (cx << 4) + lx;
                int idx = (gz << 3) | gx;

                int topY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, lx, lz);
                if (topY < minY) topY = minY;
                if (topY > maxY) topY = maxY;

                pos.set(wx, topY, wz);
                BlockState state = chunk.getBlockState(pos);
                for (int step = 0; step < 5 && topY > minY && (state.isAir() || (!state.blocksMotion() && state.getFluidState().isEmpty())); step++) {
                    topY--;
                    pos.set(wx, topY, wz);
                    state = chunk.getBlockState(pos);
                }

                pos.set(wx, Math.min(maxY, topY + 1), wz);
                int blockLight = level.getBrightness(LightLayer.BLOCK, pos);
                pos.set(wx, topY, wz);

                int featBits = 0;
                short wy = HorizonLodData.NO_WATER;
                int sy = topY;
                int col;
                byte th = 0;
                int tRgb = 0;

                if (state.is(BlockTags.LEAVES)) {
                    int canopyTopY = topY;
                    tRgb = resolveBlockSurfaceRgb(level, colors, state, pos);
                    if (state.is(Blocks.SPRUCE_LEAVES)) {
                        featBits |= HorizonLodData.FLAG_CONIFER;
                    }
                    int gY = topY - 1;
                    BlockState gState = state;
                    for (int step = 0; step < 16 && gY > minY; step++) {
                        pos.set(wx, gY, wz);
                        gState = chunk.getBlockState(pos);
                        if (!gState.isAir() && !gState.is(BlockTags.LEAVES) && !gState.is(BlockTags.LOGS)
                                && (gState.blocksMotion() || !gState.getFluidState().isEmpty())) {
                            break;
                        }
                        gY--;
                    }
                    sy = gY;
                    int hDiff = canopyTopY - sy;
                    if (hDiff >= 2) {
                        th = (byte) Math.max(2, Math.min(11, hDiff));
                    }
                    pos.set(wx, sy, wz);
                    blockLight = Math.max(blockLight, level.getBrightness(LightLayer.BLOCK, pos.above()));
                    if (!gState.getFluidState().isEmpty() && gState.getFluidState().is(FluidTags.WATER)) {
                        featBits |= HorizonLodData.FLAG_WATER;
                        wy = (short) sy;
                        int floorY = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, lx, lz);
                        sy = Math.max(minY, Math.min(wy - 1, floorY));
                        int waterColor = level.getBiome(pos).value().getWaterColor();
                        col = tintWaterByDepth(waterColor, Math.max(1, wy - sy), false);
                    } else {
                        col = resolveBlockSurfaceRgb(level, colors, gState, pos);
                    }
                } else if (!state.getFluidState().isEmpty() && state.getFluidState().is(FluidTags.WATER)) {
                    featBits |= HorizonLodData.FLAG_WATER;
                    wy = (short) topY;
                    int floorY = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, lx, lz);
                    sy = Math.max(minY, Math.min(topY - 1, floorY));
                    int waterColor = level.getBiome(pos).value().getWaterColor();
                    int depth = Math.max(1, topY - sy);
                    col = tintWaterByDepth(waterColor, depth, depth <= 5);
                } else if (!state.getFluidState().isEmpty() && state.getFluidState().is(FluidTags.LAVA)) {
                    col = 0xFF6A1A;
                    blockLight = 15;
                } else {
                    col = resolveBlockSurfaceRgb(level, colors, state, pos);
                    if (state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.ICE)) {
                        featBits |= HorizonLodData.FLAG_SNOW;
                    } else if (state.is(Blocks.SAND) || state.is(Blocks.RED_SAND) || state.is(Blocks.SANDSTONE)) {
                        featBits |= HorizonLodData.FLAG_SAND;
                    }
                    if (state.getLightEmission() >= 10) {
                        blockLight = Math.max(blockLight, state.getLightEmission());
                    }
                }

                surfaceY[idx] = (short) sy;
                waterY[idx] = wy;
                rgb[idx] = HorizonLodData.applyMicroVariation(col, wx, wz);
                flags[idx] = HorizonLodData.packFlags(featBits, blockLight);
                treeHeight[idx] = th;
                treeRgb[idx] = th > 0 ? HorizonLodData.applyMicroVariation(tRgb, wx ^ 0x55, wz) : 0;
            }
        }

        HorizonLodData.ChunkLod lod = new HorizonLodData.ChunkLod(
                cx, cz, (byte) 8, true, surfaceY, waterY, rgb, flags, treeHeight, treeRgb);
        chunkMap.put(HorizonLodData.chunkKey(cx, cz), lod);
        markRegionAndNeighborsDirty(cx, cz);
        return lod;
    }

    private static int resolveBlockSurfaceRgb(ClientLevel level, BlockColors colors, BlockState state, BlockPos pos) {
        int tint = -1;
        if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.GRASS)
                || state.is(BlockTags.LEAVES)) {
            tint = colors.getColor(state, level, pos, 0);
        }
        if (tint != -1 && (tint & 0xFFFFFF) != 0) {
            if (!state.is(Blocks.GRASS_BLOCK)) {
                return scaleRgb(tint & 0xFFFFFF, 0.78f);
            }
            return scaleRgb(tint & 0xFFFFFF, 0.88f);
        }
        MapColor mc = state.getMapColor(level, pos);
        int col = (mc != null && mc.col != 0) ? mc.col : 0x557B32;
        return col & 0xFFFFFF;
    }

    /** Queues concentric unvisited rings from (vanillaRd - 3) out to lodRadiusChunks. */
    public void scheduleDistantHorizon(ClientLevel clientLevel, int centerCx, int centerCz, int vanillaRd, int lodRadiusChunks) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) {
            activeServerLevel = null;
            return;
        }
        ResourceKey<Level> dim = clientLevel.dimension();
        ServerLevel sLevel = server.getLevel(dim);
        if (sLevel == null || sLevel.dimensionType().hasCeiling()) {
            activeServerLevel = null;
            return;
        }
        activeServerLevel = sLevel;
        ensureWorkerStarted();

        if (fastQueue4x4.size() + refineQueue8x8.size() > 4500) return;

        int minRing = Math.max(1, vanillaRd - 3);
        int maxR = Math.min(32, lodRadiusChunks);
        int maxR2 = maxR * maxR;
        int minR2 = Math.max(0, (minRing - 1) * (minRing - 1));

        // Stage 1: Fill 100% of the entire circular horizon at fast 4x4 first (zero incomplete square edges!)
        int queuedThisCall = 0;
        for (int r = minRing; r <= maxR && queuedThisCall < 2400; r++) {
            for (int dx = -r; dx <= r && queuedThisCall < 2400; dx++) {
                if (Math.abs(dx) == r) {
                    for (int dz = -r; dz <= r && queuedThisCall < 2400; dz++) {
                        queuedThisCall += tryQueueFast(centerCx + dx, centerCz + dz, dx * dx + dz * dz, minR2, maxR2);
                    }
                } else {
                    queuedThisCall += tryQueueFast(centerCx + dx, centerCz - r, dx * dx + r * r, minR2, maxR2);
                    queuedThisCall += tryQueueFast(centerCx + dx, centerCz + r, dx * dx + r * r, minR2, maxR2);
                }
            }
        }

        // Stage 2: Queue ultra-crisp 8x8 (2x2-block micro-voxel) refinement for the near-mid ring (<=14c)
        int maxRefine = Math.min(14, maxR);
        int refineR2 = maxRefine * maxRefine;
        int refinedQueued = 0;
        for (int r = minRing; r <= maxRefine && refinedQueued < 900; r++) {
            for (int dx = -r; dx <= r && refinedQueued < 900; dx++) {
                if (Math.abs(dx) == r) {
                    for (int dz = -r; dz <= r && refinedQueued < 900; dz++) {
                        refinedQueued += tryQueueRefine(centerCx + dx, centerCz + dz, dx * dx + dz * dz, minR2, refineR2);
                    }
                } else {
                    refinedQueued += tryQueueRefine(centerCx + dx, centerCz - r, dx * dx + r * r, minR2, refineR2);
                    refinedQueued += tryQueueRefine(centerCx + dx, centerCz + r, dx * dx + r * r, minR2, refineR2);
                }
            }
        }
    }

    private int tryQueueFast(int cx, int cz, int d2, int minR2, int maxR2) {
        if (d2 < minR2 || d2 > maxR2) return 0;
        long key = HorizonLodData.chunkKey(cx, cz);
        if (chunkMap.containsKey(key)) return 0;
        if (queuedFast.putIfAbsent(key, Boolean.TRUE) == null) {
            fastQueue4x4.offer(key);
            return 1;
        }
        return 0;
    }

    private int tryQueueRefine(int cx, int cz, int d2, int minR2, int maxR2) {
        if (d2 < minR2 || d2 > maxR2) return 0;
        long key = HorizonLodData.chunkKey(cx, cz);
        HorizonLodData.ChunkLod existing = chunkMap.get(key);
        if (existing != null && (existing.exact || existing.res >= 8)) return 0;
        if (queuedRefine.putIfAbsent(key, Boolean.TRUE) == null) {
            refineQueue8x8.offer(key);
            return 1;
        }
        return 0;
    }

    private void ensureWorkerStarted() {
        if (running.compareAndSet(false, true)) {
            int count = Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors() / 2));
            workerThreads = new Thread[count];
            for (int i = 0; i < count; i++) {
                Thread t = new Thread(this::workerLoop, "Bleach-HorizonLOD-Sampler-" + i);
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY);
                t.start();
                workerThreads[i] = t;
            }
        }
    }

    private void workerLoop() {
        while (running.get()) {
            ServerLevel sLevel = activeServerLevel;
            if (sLevel == null) {
                sleepQuietly(60);
                continue;
            }
            int myGen = generationId;
            int processed = 0;
            try {
                ChunkGenerator gen = sLevel.getChunkSource().getGenerator();
                RandomState randomState = sLevel.getChunkSource().randomState();
                BiomeSource biomeSource = gen.getBiomeSource();
                int seaLevel = gen.getSeaLevel();
                int minY = sLevel.getMinBuildHeight();

                while (processed < 112 && running.get() && generationId == myGen) {
                    // Always drain fast 4x4 queue FIRST so 100% of circular horizon seals before 8x8 refinement!
                    Long fastKey = fastQueue4x4.poll();
                    boolean isRefine = false;
                    Long keyObj = fastKey;
                    if (keyObj != null) {
                        queuedFast.remove(keyObj);
                    } else {
                        keyObj = refineQueue8x8.poll();
                        if (keyObj == null) break;
                        queuedRefine.remove(keyObj);
                        isRefine = true;
                    }

                    long key = keyObj;
                    HorizonLodData.ChunkLod existing = chunkMap.get(key);
                    if (!isRefine && existing != null) continue;
                    if (isRefine && existing != null && (existing.exact || existing.res >= 8)) continue;

                    int cx = HorizonLodData.chunkX(key);
                    int cz = HorizonLodData.chunkZ(key);
                    HorizonLodData.ChunkLod lod = isRefine
                            ? samplePredictedChunk8x8(sLevel, gen, biomeSource, randomState, seaLevel, minY, cx, cz)
                            : samplePredictedChunk4x4(sLevel, gen, biomeSource, randomState, seaLevel, minY, cx, cz);
                    if (generationId == myGen && lod != null) {
                        chunkMap.compute(key, (k, cur) -> (cur != null && (cur.exact || cur.res >= lod.res)) ? cur : lod);
                        markRegionAndNeighborsDirty(cx, cz);
                    }
                    processed++;
                }
            } catch (Throwable ignored) {
                sleepQuietly(100);
            }
            sleepQuietly(processed > 0 ? 1 : 40);
        }
    }

    /**
     * Ultra-crisp 8x8 (2x2-block micro-voxel) predicted sampler.
     * Reuses Minecraft's native 4-block biome grid (16 biome lookups instead of 64 => 4x faster biome pass!).
     */
    private static HorizonLodData.ChunkLod samplePredictedChunk8x8(
            ServerLevel sLevel, ChunkGenerator gen, BiomeSource biomeSource, RandomState randomState,
            int seaLevel, int minY, int cx, int cz) {
        short[] surfaceY = new short[64];
        short[] waterY = new short[64];
        int[] rgb = new int[64];
        byte[] flags = new byte[64];
        byte[] treeHeight = new byte[64];
        int[] treeRgb = new int[64];

        for (int bz = 0; bz < 4; bz++) {
            int bWz = (cz << 4) + OFFSETS_4[bz];
            for (int bx = 0; bx < 4; bx++) {
                int bWx = (cx << 4) + OFFSETS_4[bx];
                // Sample biome once per native 4x4 block biome cell!
                Holder<Biome> biomeHolder = biomeSource.getNoiseBiome(bWx >> 2, seaLevel >> 2, bWz >> 2, randomState.sampler());
                Biome biome = biomeHolder.value();
                String biomeId = biomeHolder.unwrapKey().map(k -> k.location().getPath()).orElse("plains");

                for (int sz = 0; sz < 2; sz++) {
                    int gz = (bz << 1) | sz;
                    int wz = (cz << 4) + OFFSETS_8[gz];
                    for (int sx = 0; sx < 2; sx++) {
                        int gx = (bx << 1) | sx;
                        int wx = (cx << 4) + OFFSETS_8[gx];
                        int idx = (gz << 3) | gx;

                        int h = Math.max(minY, gen.getBaseHeight(wx, wz, Heightmap.Types.OCEAN_FLOOR_WG, sLevel, randomState) - 1);
                        surfaceY[idx] = (short) h;
                        waterY[idx] = HorizonLodData.NO_WATER;
                        fillPredictedCell(biomeId, biome, h, seaLevel, wx, wz, idx,
                                surfaceY, waterY, rgb, flags, treeHeight, treeRgb);
                    }
                }
            }
        }
        return new HorizonLodData.ChunkLod(cx, cz, (byte) 8, false, surfaceY, waterY, rgb, flags, treeHeight, treeRgb);
    }

    private static HorizonLodData.ChunkLod samplePredictedChunk4x4(
            ServerLevel sLevel, ChunkGenerator gen, BiomeSource biomeSource, RandomState randomState,
            int seaLevel, int minY, int cx, int cz) {
        short[] surfaceY = new short[16];
        short[] waterY = new short[16];
        int[] rgb = new int[16];
        byte[] flags = new byte[16];
        byte[] treeHeight = new byte[16];
        int[] treeRgb = new int[16];

        for (int gz = 0; gz < 4; gz++) {
            int wz = (cz << 4) + OFFSETS_4[gz];
            for (int gx = 0; gx < 4; gx++) {
                int wx = (cx << 4) + OFFSETS_4[gx];
                int idx = (gz << 2) | gx;

                int h = Math.max(minY, gen.getBaseHeight(wx, wz, Heightmap.Types.OCEAN_FLOOR_WG, sLevel, randomState) - 1);
                Holder<Biome> biomeHolder = biomeSource.getNoiseBiome(wx >> 2, h >> 2, wz >> 2, randomState.sampler());
                String biomeId = biomeHolder.unwrapKey().map(k -> k.location().getPath()).orElse("plains");

                surfaceY[idx] = (short) h;
                waterY[idx] = HorizonLodData.NO_WATER;
                fillPredictedCell(biomeId, biomeHolder.value(), h, seaLevel, wx, wz, idx,
                        surfaceY, waterY, rgb, flags, treeHeight, treeRgb);
            }
        }
        return new HorizonLodData.ChunkLod(cx, cz, (byte) 4, false, surfaceY, waterY, rgb, flags, treeHeight, treeRgb);
    }

    /** Coherent 2D woodland grove clustering [0..1] so distant forests form organic layered groves + clearings! */
    private static float groveNoise(int wx, int wz) {
        float x = wx * 0.085f;
        float z = wz * 0.085f;
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        float fx = x - ix;
        float fz = z - iz;
        fx = fx * fx * (3.0f - 2.0f * fx);
        fz = fz * fz * (3.0f - 2.0f * fz);
        float n00 = hash01(ix, iz);
        float n10 = hash01(ix + 1, iz);
        float n01 = hash01(ix, iz + 1);
        float n11 = hash01(ix + 1, iz + 1);
        float a = n00 + (n10 - n00) * fx;
        float b = n01 + (n11 - n01) * fx;
        return a + (b - a) * fz;
    }

    private static float hash01(int x, int z) {
        int h = (x * 374761393) ^ (z * 668265263);
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h >>> 16) & 0xFFFF) / 65535.0f;
    }

    /** Pure deterministic cell classification (rivers, shorelines, ground, organic clustered woodland). */
    public static void fillPredictedCell(String biomeId, Biome biome, int h, int seaLevel,
                                         int wx, int wz, int idx,
                                         short[] surfaceY, short[] waterY, int[] rgb, byte[] flags,
                                         byte[] treeHeight, int[] treeRgb) {
        String p = biomeId == null ? "" : biomeId;
        boolean isRiverBiome = p.contains("river");
        boolean isFrozenRiver = p.contains("frozen_river");

        if (isFrozenRiver && h <= seaLevel + 1) {
            surfaceY[idx] = (short) (seaLevel - 1);
            waterY[idx] = HorizonLodData.NO_WATER;
            flags[idx] = HorizonLodData.packFlags(HorizonLodData.FLAG_SNOW, 0);
            rgb[idx] = HorizonLodData.applyMicroVariation(0x9EC3DB, wx, wz);
            return;
        }
        if (h < seaLevel || (isRiverBiome && h <= seaLevel + 1)) {
            int bedY = isRiverBiome ? Math.min(h, seaLevel - 3) : h;
            surfaceY[idx] = (short) bedY;
            waterY[idx] = (short) (seaLevel - 1);
            flags[idx] = HorizonLodData.packFlags(HorizonLodData.FLAG_WATER, 0);
            int depth = Math.max(1, seaLevel - bedY);
            int biomeWater = (biome != null) ? biome.getWaterColor() : 0x3F76E4;
            rgb[idx] = HorizonLodData.applyMicroVariation(tintWaterByDepth(biomeWater, depth, isRiverBiome), wx, wz);
            return;
        }

        int col = resolvePredictedBiomeRgb(p, h, seaLevel, biome);
        int featBits = 0;

        if (h <= seaLevel + 1 && (isRiverBiome || p.contains("beach") || p.contains("ocean"))) {
            col = 0xC6BC92;
            featBits |= HorizonLodData.FLAG_SAND;
        } else if (h >= 134 || p.contains("snow") || p.contains("frozen") || p.contains("ice")) {
            featBits |= HorizonLodData.FLAG_SNOW;
        } else if (p.contains("desert") || p.contains("beach")) {
            featBits |= HorizonLodData.FLAG_SAND;
        }

        // Organic clustered woodland canopies (coherent groves with natural grassy clearings — never awkward pins!)
        if (h >= seaLevel + 1 && h < 112 && !p.contains("desert") && !p.contains("badlands")
                && !p.contains("ocean") && !p.contains("beach") && !isRiverBiome) {
            int densityPct = treeDensityPercent(p);
            if (densityPct > 0) {
                float grove = groveNoise(wx, wz);
                int hash = ((wx * 374761393) ^ (wz * 668265263)) * 1274126177;
                float fine = ((hash >>> 16) & 0xFFFF) / 65535.0f;
                // Blend coherent grove cluster (72%) + fine organic edge breakup (28%)
                float combined = grove * 0.72f + fine * 0.28f;
                float threshold = 1.0f - (densityPct / 100.0f);
                if (combined > threshold) {
                    boolean conifer = isConiferBiome(p);
                    if (conifer) {
                        featBits |= HorizonLodData.FLAG_CONIFER;
                    }
                    int baseH = conifer ? 5 : (p.contains("jungle") ? 6 : 3);
                    float crownPeak = HorizonLodData.clamp01((combined - threshold) / Math.max(1.0f - threshold, 0.15f));
                    int th = baseH + Math.round(crownPeak * 3.0f) + ((hash >>> 12) & 1);
                    treeHeight[idx] = (byte) Math.max(3, Math.min(9, th));
                    treeRgb[idx] = HorizonLodData.applyMicroVariation(resolveTreeFoliageRgb(p, hash), wx ^ 0x5A, wz);
                }
            }
        }

        flags[idx] = HorizonLodData.packFlags(featBits, 0);
        rgb[idx] = HorizonLodData.applyMicroVariation(col, wx, wz);
    }

    public static int treeDensityPercent(String p) {
        if (p == null) return 0;
        if (p.contains("dark_forest") || p.contains("jungle") || p.contains("bamboo")) return 70;
        if (p.contains("forest") || p.contains("birch") || p.contains("taiga") || p.contains("spruce")
                || p.contains("grove") || p.contains("cherry") || p.contains("mangrove")) return 58;
        if (p.contains("swamp") || p.contains("windswept_forest")) return 38;
        if (p.contains("savanna") || p.contains("meadow") || p.contains("plains")) return 12;
        return 0;
    }

    public static boolean isConiferBiome(String p) {
        return p != null && (p.contains("taiga") || p.contains("spruce") || p.contains("grove") || p.contains("snowy"));
    }

    public static int resolveTreeFoliageRgb(String p, int hash) {
        if (p == null) return 0x315D1E;
        if (p.contains("cherry")) return 0xDD8BB0;
        if (p.contains("birch")) return ((hash & 1) == 0) ? 0x52782E : 0x456924;
        if (p.contains("dark_forest")) return 0x223E16;
        if (p.contains("taiga") || p.contains("spruce") || p.contains("grove")) return 0x294B33;
        if (p.contains("jungle") || p.contains("bamboo")) return 0x296B1A;
        if (p.contains("swamp") || p.contains("mangrove")) return 0x3E5228;
        if (p.contains("savanna")) return 0x727C32;
        return ((hash >>> 12) & 3) == 0 ? 0x486B27 : 0x2E581B;
    }

    /** Natural Minecraft ground palette aligned with foreground grass & canopy tones. */
    public static int resolvePredictedBiomeRgb(String biomePath, int y, int seaLevel, Biome biome) {
        String p = biomePath == null ? "" : biomePath;
        if (p.contains("desert")) {
            return y > 86 ? 0xC6B27D : 0xD2C191;
        }
        if (p.contains("badlands") || p.contains("eroded")) {
            return ((y / 4) & 1) == 0 ? 0xA85735 : 0xBC7B42;
        }
        if (p.contains("beach") && y <= seaLevel + 4) {
            return 0xD1C798;
        }
        if (p.contains("stony_shore") || p.contains("stony_peaks")) {
            return y >= 136 ? 0xD4DCE2 : 0x72777C;
        }
        if (p.contains("snowy") || p.contains("frozen") || p.contains("ice") || p.contains("jagged_peaks") || p.contains("grove")) {
            return y >= 102 ? 0xDDE5EC : 0xC4D2DC;
        }
        if (y >= 136) {
            return 0xDAE2E8;
        }
        if (y >= 112) {
            return 0x70757A;
        }
        if (p.contains("savanna")) {
            return 0x7E8240;
        }
        if (p.contains("swamp") || p.contains("mangrove")) {
            return 0x465730;
        }
        if (p.contains("cherry")) {
            return 0x679444;
        }
        if (p.contains("dark_forest")) {
            return 0x355025;
        }
        if (p.contains("taiga") || p.contains("spruce")) {
            return 0x43623F;
        }
        if (p.contains("jungle") || p.contains("bamboo")) {
            return 0x3C7428;
        }
        if (p.contains("forest") || p.contains("birch")) {
            return 0x4B752E;
        }
        if (p.contains("mushroom")) {
            return 0x6F6270;
        }
        if (biome != null) {
            try {
                return scaleRgb(biome.getGrassColor(0.0, 0.0) & 0xFFFFFF, 0.78f);
            } catch (Throwable ignored) {
            }
        }
        return 0x527C31;
    }

    /** Realistic shallow-river vs deep-ocean water palette matching BleachPrototype-G2.5 & Vanilla ocean tone. */
    private static int tintWaterByDepth(int biomeWaterRgb, int depth, boolean shallowRiver) {
        float deepT = HorizonLodData.clamp01((depth - 1.0f) / 14.0f);
        int r = (biomeWaterRgb >> 16) & 0xFF;
        int g = (biomeWaterRgb >> 8) & 0xFF;
        int b = biomeWaterRgb & 0xFF;
        float shallowScaleR = shallowRiver ? 0.72f : 0.64f;
        float shallowScaleG = shallowRiver ? 0.80f : 0.70f;
        float shallowScaleB = shallowRiver ? 0.82f : 0.74f;
        int nr = (int) HorizonLodData.mix(r * shallowScaleR, 36.0f, deepT);
        int ng = (int) HorizonLodData.mix(g * shallowScaleG, 62.0f, deepT);
        int nb = (int) HorizonLodData.mix(b * shallowScaleB, 100.0f, deepT);
        return (Math.max(0, Math.min(255, nr)) << 16)
                | (Math.max(0, Math.min(255, ng)) << 8)
                | Math.max(0, Math.min(255, nb));
    }

    private static int scaleRgb(int rgb, float s) {
        int r = Math.max(0, Math.min(255, Math.round(((rgb >> 16) & 0xFF) * s)));
        int g = Math.max(0, Math.min(255, Math.round(((rgb >> 8) & 0xFF) * s)));
        int b = Math.max(0, Math.min(255, Math.round((rgb & 0xFF) * s)));
        return (r << 16) | (g << 8) | b;
    }

    private void markRegionAndNeighborsDirty(int cx, int cz) {
        int rx = HorizonLodData.chunkToRegion(cx);
        int rz = HorizonLodData.chunkToRegion(cz);
        dirtyRegions.put(HorizonLodData.regionKey(rx, rz), Boolean.TRUE);
        int lx = cx & (HorizonLodData.REGION_CHUNKS - 1);
        int lz = cz & (HorizonLodData.REGION_CHUNKS - 1);
        if (lx == 0) dirtyRegions.put(HorizonLodData.regionKey(rx - 1, rz), Boolean.TRUE);
        if (lx == HorizonLodData.REGION_CHUNKS - 1) dirtyRegions.put(HorizonLodData.regionKey(rx + 1, rz), Boolean.TRUE);
        if (lz == 0) dirtyRegions.put(HorizonLodData.regionKey(rx, rz - 1), Boolean.TRUE);
        if (lz == HorizonLodData.REGION_CHUNKS - 1) dirtyRegions.put(HorizonLodData.regionKey(rx, rz + 1), Boolean.TRUE);
    }

    public void resetWorld() {
        generationId++;
        activeServerLevel = null;
        fastQueue4x4.clear();
        refineQueue8x8.clear();
        queuedFast.clear();
        queuedRefine.clear();
    }

    public void shutdown() {
        resetWorld();
        running.set(false);
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}
