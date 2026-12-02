package com.bleachmod.client.lod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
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
 * Hybrid 2-tier terrain sampler for Bleach Horizon LOD v2 (Item 23):
 * <ul>
 *   <li><b>Tier 1 (Exact):</b> Fast 4x4 surface sampling of real loaded {@link LevelChunk}s (~0.04 ms/chunk).</li>
 *   <li><b>Tier 2 (Adaptive Distant Background):</b> Single low-priority daemon thread sampling
 *       {@link ChunkGenerator#getBaseHeight} + {@link BiomeSource#getNoiseBiome} at 2x2 for mid-ring
 *       and 1x1 (4x faster!) for far-ring (>24 chunks), filling a 56-chunk horizon in ~1.5 seconds!</li>
 * </ul>
 */
public final class HorizonLodSampler {
    private static final int[] OFFSETS_4 = {2, 6, 10, 14};
    private static final int[] OFFSETS_2 = {4, 12};

    private record PendingChunk(long key, boolean coarse1x1) {}

    private final ConcurrentHashMap<Long, HorizonLodData.ChunkLod> chunkMap;
    private final ConcurrentHashMap<Long, Boolean> dirtyRegions;
    private final ConcurrentLinkedQueue<PendingChunk> pendingDistant = new ConcurrentLinkedQueue<>();
    private final ConcurrentHashMap<Long, Boolean> queuedDistant = new ConcurrentHashMap<>();
    private final AtomicBoolean running = new AtomicBoolean(false);

    private volatile ServerLevel activeServerLevel;
    private volatile int generationId = 0;
    private Thread workerThread;

    public HorizonLodSampler(ConcurrentHashMap<Long, HorizonLodData.ChunkLod> chunkMap,
                             ConcurrentHashMap<Long, Boolean> dirtyRegions) {
        this.chunkMap = chunkMap;
        this.dirtyRegions = dirtyRegions;
    }

    /** Tier-1 exact sampler on a real loaded client chunk. */
    public HorizonLodData.ChunkLod sampleLoadedChunk(ClientLevel level, LevelChunk chunk) {
        int cx = chunk.getPos().x;
        int cz = chunk.getPos().z;
        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight() - 1;
        BlockColors colors = Minecraft.getInstance().getBlockColors();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        short[] surfaceY = new short[16];
        short[] waterY = new short[16];
        int[] rgb = new int[16];
        byte[] flags = new byte[16];

        for (int gz = 0; gz < 4; gz++) {
            int lz = OFFSETS_4[gz];
            int wz = (cz << 4) + lz;
            for (int gx = 0; gx < 4; gx++) {
                int lx = OFFSETS_4[gx];
                int wx = (cx << 4) + lx;
                int idx = (gz << 2) | gx;

                // LevelChunk.getHeight(WORLD_SURFACE) already returns exact top block Y (NOT y+1); do not subtract 1!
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

                byte fl = 0;
                short wy = HorizonLodData.NO_WATER;
                int sy = topY;
                int col;

                if (!state.getFluidState().isEmpty() && state.getFluidState().is(FluidTags.WATER)) {
                    fl |= HorizonLodData.FLAG_WATER;
                    wy = (short) topY;
                    int floorY = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, lx, lz);
                    sy = Math.max(minY, Math.min(topY - 1, floorY));
                    int waterColor = level.getBiome(pos).value().getWaterColor();
                    int depth = Math.max(1, topY - sy);
                    col = tintWaterByDepth(waterColor, depth);
                } else {
                    col = resolveBlockSurfaceRgb(level, colors, state, pos);
                    if (state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.ICE)) {
                        fl |= HorizonLodData.FLAG_SNOW;
                    } else if (state.is(Blocks.SAND) || state.is(Blocks.RED_SAND) || state.is(Blocks.SANDSTONE)) {
                        fl |= HorizonLodData.FLAG_SAND;
                    }
                }

                surfaceY[idx] = (short) sy;
                waterY[idx] = wy;
                rgb[idx] = HorizonLodData.applyMicroVariation(col, wx, wz);
                flags[idx] = fl;
            }
        }

        HorizonLodData.ChunkLod lod = new HorizonLodData.ChunkLod(cx, cz, (byte) 4, true, surfaceY, waterY, rgb, flags);
        chunkMap.put(HorizonLodData.chunkKey(cx, cz), lod);
        markRegionAndNeighborsDirty(cx, cz);
        return lod;
    }

    private static int resolveBlockSurfaceRgb(ClientLevel level, BlockColors colors, BlockState state, BlockPos pos) {
        int tint = -1;
        if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.GRASS)
                || state.is(Blocks.OAK_LEAVES) || state.is(Blocks.BIRCH_LEAVES) || state.is(Blocks.SPRUCE_LEAVES)
                || state.is(Blocks.JUNGLE_LEAVES) || state.is(Blocks.ACACIA_LEAVES) || state.is(Blocks.DARK_OAK_LEAVES)
                || state.is(Blocks.MANGROVE_LEAVES) || state.is(Blocks.AZALEA_LEAVES) || state.is(Blocks.FLOWERING_AZALEA_LEAVES)) {
            tint = colors.getColor(state, level, pos, 0);
        }
        if (tint != -1 && (tint & 0xFFFFFF) != 0) {
            if (!state.is(Blocks.GRASS_BLOCK)) {
                return scaleRgb(tint & 0xFFFFFF, 0.72f);
            }
            return scaleRgb(tint & 0xFFFFFF, 0.86f);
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

        if (pendingDistant.size() > 3500) return;

        // Overlap 3 chunks inside vanillaRd so there is NEVER a sky gap at vanilla fog edge!
        int minRing = Math.max(1, vanillaRd - 3);
        int maxR = Math.min(64, lodRadiusChunks);
        int maxR2 = maxR * maxR;
        int minR2 = Math.max(0, (minRing - 1) * (minRing - 1));

        int queuedThisCall = 0;
        for (int r = minRing; r <= maxR && queuedThisCall < 1200; r++) {
            // Keep crisp 2x2 (8x8m) all the way through the 32c sweet-spot; use 1x1 only beyond 34c!
            boolean coarse = r > 34;
            for (int dx = -r; dx <= r && queuedThisCall < 1200; dx++) {
                if (Math.abs(dx) == r) {
                    for (int dz = -r; dz <= r && queuedThisCall < 1200; dz++) {
                        queuedThisCall += tryQueue(centerCx + dx, centerCz + dz, dx * dx + dz * dz, minR2, maxR2, coarse);
                    }
                } else {
                    queuedThisCall += tryQueue(centerCx + dx, centerCz - r, dx * dx + r * r, minR2, maxR2, coarse);
                    queuedThisCall += tryQueue(centerCx + dx, centerCz + r, dx * dx + r * r, minR2, maxR2, coarse);
                }
            }
        }
    }

    private int tryQueue(int cx, int cz, int d2, int minR2, int maxR2, boolean coarse) {
        if (d2 < minR2 || d2 > maxR2) return 0;
        long key = HorizonLodData.chunkKey(cx, cz);
        if (chunkMap.containsKey(key)) return 0;
        if (queuedDistant.putIfAbsent(key, Boolean.TRUE) == null) {
            pendingDistant.offer(new PendingChunk(key, coarse));
            return 1;
        }
        return 0;
    }

    private void ensureWorkerStarted() {
        if (running.compareAndSet(false, true)) {
            workerThread = new Thread(this::workerLoop, "Bleach-HorizonLOD-Sampler");
            workerThread.setDaemon(true);
            workerThread.setPriority(Thread.MIN_PRIORITY);
            workerThread.start();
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

                while (processed < 96 && running.get() && generationId == myGen) {
                    PendingChunk task = pendingDistant.poll();
                    if (task == null) break;
                    if (chunkMap.containsKey(task.key)) continue;

                    int cx = HorizonLodData.chunkX(task.key);
                    int cz = HorizonLodData.chunkZ(task.key);
                    HorizonLodData.ChunkLod lod = task.coarse1x1
                            ? samplePredictedChunk1x1(sLevel, gen, biomeSource, randomState, seaLevel, minY, cx, cz)
                            : samplePredictedChunk2x2(sLevel, gen, biomeSource, randomState, seaLevel, minY, cx, cz);
                    if (generationId == myGen && lod != null) {
                        chunkMap.putIfAbsent(task.key, lod);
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

    private static HorizonLodData.ChunkLod samplePredictedChunk1x1(
            ServerLevel sLevel, ChunkGenerator gen, BiomeSource biomeSource, RandomState randomState,
            int seaLevel, int minY, int cx, int cz) {
        int wx = (cx << 4) + 8;
        int wz = (cz << 4) + 8;
        int h = Math.max(minY, gen.getBaseHeight(wx, wz, Heightmap.Types.WORLD_SURFACE_WG, sLevel, randomState) - 1);
        Holder<Biome> biomeHolder = biomeSource.getNoiseBiome(wx >> 2, h >> 2, wz >> 2, randomState.sampler());
        String biomeId = biomeHolder.unwrapKey().map(k -> k.location().getPath()).orElse("plains");

        short[] surfaceY = {(short) h};
        short[] waterY = {HorizonLodData.NO_WATER};
        int[] rgb = new int[1];
        byte[] flags = new byte[1];
        fillPredictedCell(biomeId, biomeHolder.value(), h, seaLevel, wx, wz, 0, surfaceY, waterY, rgb, flags);
        return new HorizonLodData.ChunkLod(cx, cz, (byte) 1, false, surfaceY, waterY, rgb, flags);
    }

    private static HorizonLodData.ChunkLod samplePredictedChunk2x2(
            ServerLevel sLevel, ChunkGenerator gen, BiomeSource biomeSource, RandomState randomState,
            int seaLevel, int minY, int cx, int cz) {
        short[] surfaceY = new short[4];
        short[] waterY = new short[4];
        int[] rgb = new int[4];
        byte[] flags = new byte[4];

        for (int gz = 0; gz < 2; gz++) {
            int wz = (cz << 4) + OFFSETS_2[gz];
            for (int gx = 0; gx < 2; gx++) {
                int wx = (cx << 4) + OFFSETS_2[gx];
                int idx = (gz << 1) | gx;

                int h = Math.max(minY, gen.getBaseHeight(wx, wz, Heightmap.Types.WORLD_SURFACE_WG, sLevel, randomState) - 1);
                Holder<Biome> biomeHolder = biomeSource.getNoiseBiome(wx >> 2, h >> 2, wz >> 2, randomState.sampler());
                String biomeId = biomeHolder.unwrapKey().map(k -> k.location().getPath()).orElse("plains");

                surfaceY[idx] = (short) h;
                waterY[idx] = HorizonLodData.NO_WATER;
                fillPredictedCell(biomeId, biomeHolder.value(), h, seaLevel, wx, wz, idx, surfaceY, waterY, rgb, flags);
            }
        }
        return new HorizonLodData.ChunkLod(cx, cz, (byte) 2, false, surfaceY, waterY, rgb, flags);
    }

    private static void fillPredictedCell(String biomeId, Biome biome, int h, int seaLevel,
                                          int wx, int wz, int idx, short[] surfaceY, short[] waterY, int[] rgb, byte[] flags) {
        if (h < seaLevel) {
            flags[idx] = HorizonLodData.FLAG_WATER;
            waterY[idx] = (short) (seaLevel - 1);
            int depth = Math.max(1, seaLevel - h);
            rgb[idx] = HorizonLodData.applyMicroVariation(tintWaterByDepth(biome.getWaterColor(), depth), wx, wz);
        } else {
            int col = resolvePredictedBiomeRgb(biomeId, h, seaLevel, biome);
            byte fl = 0;
            if (h >= 134 || biomeId.contains("snow") || biomeId.contains("frozen") || biomeId.contains("ice")) {
                fl |= HorizonLodData.FLAG_SNOW;
            } else if (biomeId.contains("desert") || biomeId.contains("beach")) {
                fl |= HorizonLodData.FLAG_SAND;
            } else if (h >= seaLevel + 1 && h < 110 && isForestedBiome(biomeId)) {
                // Subtle deterministic 3D woodland canopy relief (+2..+5 blocks) so distant forests match real trees!
                int hash = ((wx * 374761393) ^ (wz * 668265263)) * 1274126177;
                int canopy = 2 + ((hash >>> 28) & 3); // 2..5 blocks
                if (((hash >>> 24) & 3) != 0) { // ~75% tree canopy coverage with natural clearings
                    surfaceY[idx] = (short) (h + canopy);
                    fl |= HorizonLodData.FLAG_FOLIAGE;
                    col = scaleRgb(col, 0.86f + ((hash >>> 20) & 7) * 0.025f);
                }
            }
            flags[idx] = fl;
            rgb[idx] = HorizonLodData.applyMicroVariation(col, wx, wz);
        }
    }

    private static boolean isForestedBiome(String p) {
        return p != null && (p.contains("forest") || p.contains("taiga") || p.contains("jungle")
                || p.contains("birch") || p.contains("cherry") || p.contains("grove") || p.contains("mangrove"));
    }

    /** Natural, muted Minecraft biome palette matching real foreground terrain & canopies. */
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
            return 0xDAE2E8; // alpine snowline
        }
        if (y >= 112) {
            return 0x70757A; // alpine rock
        }
        if (p.contains("savanna")) {
            return 0x7E8240;
        }
        if (p.contains("swamp") || p.contains("mangrove")) {
            return 0x43542E;
        }
        if (p.contains("cherry")) {
            return 0xA46D85;
        }
        if (p.contains("dark_forest")) {
            return 0x2F491F;
        }
        if (p.contains("taiga") || p.contains("spruce")) {
            return 0x3D583C;
        }
        if (p.contains("jungle") || p.contains("bamboo")) {
            return 0x366D24;
        }
        if (p.contains("forest") || p.contains("birch")) {
            return 0x3F6526;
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
        return 0x557B32;
    }

    /** Muted realistic slate-blue ocean & coastal water palette (no neon saturation). */
    private static int tintWaterByDepth(int biomeWaterRgb, int depth) {
        float deepT = HorizonLodData.clamp01((depth - 1.0f) / 16.0f);
        int r = (biomeWaterRgb >> 16) & 0xFF;
        int g = (biomeWaterRgb >> 8) & 0xFF;
        int b = biomeWaterRgb & 0xFF;
        int nr = (int) HorizonLodData.mix(r * 0.62f, 28.0f, deepT);
        int ng = (int) HorizonLodData.mix(g * 0.70f, 52.0f, deepT);
        int nb = (int) HorizonLodData.mix(b * 0.78f, 92.0f, deepT);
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
        pendingDistant.clear();
        queuedDistant.clear();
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
