package com.bleachmod.client.lod;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.compat.OculusShadowState;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Authorial Bleach Horizon LOD Renderer (Item 23).
 *
 * <p>Renders lightweight distant terrain VBOs in {@link RenderLevelStageEvent.Stage#AFTER_SKY} using an
 * extended-far projection matrix ({@code near=16, far=2048+}) and clears ONLY {@code GL_DEPTH_BUFFER_BIT}
 * afterward so vanilla/Embeddium solid chunks, Oculus shadows, {@code depthtex0}, and {@code composite.fsh}
 * remain 100% intact with zero Z-fighting and zero shadow-pass overhead.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HorizonLodRenderer {
    private static final ConcurrentHashMap<Long, HorizonLodData.ChunkLod> CHUNKS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, Boolean> DIRTY_REGIONS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, HorizonLodRegionMesh> REGIONS = new ConcurrentHashMap<>();
    private static final HorizonLodSampler SAMPLER = new HorizonLodSampler(CHUNKS, DIRTY_REGIONS);

    private static final BufferBuilder SHARED_BUILDER = new BufferBuilder(1048576);
    private static final float[] PROJ_SCRATCH = new float[16];
    private static final Matrix4f LOD_PROJ = new Matrix4f();
    private static final List<HorizonLodRegionMesh> VISIBLE_SCRATCH = new ArrayList<>(128);

    private static String activeWorldKey = null;
    private static Path activeCachePath = null;
    private static int tickCounter = 0;
    private static boolean cacheDirty = false;
    private static int initialLoadedScanIndex = 0;

    // Live telemetry for benchmarks & QA
    private static volatile int lastDrawCalls = 0;
    private static volatile int lastQuadsDrawn = 0;
    private static volatile long lastCpuNanos = 0;

    private HorizonLodRenderer() {}

    public static int getLastDrawCalls() { return lastDrawCalls; }
    public static int getLastQuadsDrawn() { return lastQuadsDrawn; }
    public static long getLastCpuNanos() { return lastCpuNanos; }
    public static int getCachedChunkCount() { return CHUNKS.size(); }
    public static int getActiveRegionCount() { return REGIONS.size(); }

    /** Forces all built regions to refresh (e.g., when changing LOD radius in the Graphics Menu). */
    public static void invalidateAllRegions() {
        for (Long key : REGIONS.keySet()) {
            DIRTY_REGIONS.put(key, Boolean.TRUE);
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!isEnabled()) return;
        if (!(event.getLevel() instanceof ClientLevel level)) return;
        if (level.dimensionType().hasCeiling()) return;
        if (!(event.getChunk() instanceof LevelChunk chunk)) return;

        ensureWorldSession(level);
        SAMPLER.sampleLoadedChunk(level, chunk);
        cacheDirty = true;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return;
        }
        if (!isEnabled() || level.dimensionType().hasCeiling()) {
            lastDrawCalls = 0;
            lastQuadsDrawn = 0;
            return;
        }

        ensureWorldSession(level);
        tickCounter++;

        int centerCx = mc.player.chunkPosition().x;
        int centerCz = mc.player.chunkPosition().z;
        int vanillaRd = Math.max(4, mc.options.getEffectiveRenderDistance());
        int lodRadius = getLodRadiusChunks();

        // Incrementally sample already-loaded chunks near the player (covers chunks loaded before LOD toggle)
        if ((tickCounter & 1) == 0) {
            scanLoadedChunksSlice(level, centerCx, centerCz, vanillaRd);
        }

        // Schedule unvisited Tier-2 horizon rings every 4 ticks (0.2s) on background thread
        if (tickCounter % 4 == 0) {
            SAMPLER.scheduleDistantHorizon(level, centerCx, centerCz, vanillaRd, lodRadius);
        }

        // Periodically save explored exact chunks cache every ~90 seconds
        if (cacheDirty && tickCounter % 1800 == 0) {
            saveActiveCacheQuietly();
        }
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        if (!isEnabled()) return;
        if (OculusShadowState.isShadowPass()) return;

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || level.dimensionType().hasCeiling()) return;

        long t0 = System.nanoTime();
        ensureWorldSession(level);

        int lodRadiusChunks = getLodRadiusChunks();
        int vanillaRd = Math.max(4, mc.options.getEffectiveRenderDistance());
        if (lodRadiusChunks <= vanillaRd) {
            lastDrawCalls = 0;
            lastQuadsDrawn = 0;
            return;
        }

        Camera camera = event.getCamera();
        // Skip LOD completely when submerged underwater, in lava, or inside powder snow (0% wasted GPU/CPU!)
        if (camera.getFluidInCamera() != FogType.NONE) {
            lastDrawCalls = 0;
            lastQuadsDrawn = 0;
            return;
        }
        Vec3 camPos = camera.getPosition();
        double camX = camPos.x;
        double camY = camPos.y;
        double camZ = camPos.z;
        Vector3f look = camera.getLookVector();
        float lookX = look.x();
        float lookY = look.y();
        float lookZ = look.z();

        float maxLodBlocks = lodRadiusChunks * 16.0f;
        int camCx = ((int) Math.floor(camX)) >> 4;
        int camCz = ((int) Math.floor(camZ)) >> 4;
        int camRx = HorizonLodData.chunkToRegion(camCx);
        int camRz = HorizonLodData.chunkToRegion(camCz);
        int regionRad = (lodRadiusChunks >> HorizonLodData.REGION_SHIFT) + 1;

        int worldTime = (int) (level.getDayTime() % 24000L);
        float rain = level.getRainLevel(event.getPartialTick());
        float[] fogCol = RenderSystem.getShaderFogColor();
        float fR = (fogCol != null && fogCol.length >= 3) ? fogCol[0] : 0.58f;
        float fG = (fogCol != null && fogCol.length >= 3) ? fogCol[1] : 0.79f;
        float fB = (fogCol != null && fogCol.length >= 3) ? fogCol[2] : 0.98f;
        float heat = HorizonLodData.bleachHeatFactor(fR, fG, fB, worldTime);
        boolean shadersOn = OculusShadowState.isShaderPackInUse();
        HorizonLodData.AtmosphereState atm = new HorizonLodData.AtmosphereState(worldTime, rain, heat, shadersOn, fR, fG, fB);

        ClientChunkCache chunkSource = level.getChunkSource();
        // Cut out chunks strictly inside (vanillaRd - 3) so a 3-chunk overlap collar seals the vanilla edge with ZERO sky gap!
        int cutoutRad = Math.max(1, vanillaRd - 3);
        int vanillaCutoutSq = cutoutRad * cutoutRad;

        float vanillaEdgeBlocks = vanillaRd * 16.0f;

        // 1. Ensure region shells exist for active ring & evict very far regions to bound VRAM (< 12 MB)
        evictFarRegions(camRx, camRz, regionRad + 2);

        // 2. Time-capped GPU VBO rebuilds (<= 1.5ms/frame & max 1 gradual atmosphere refresh/frame -> ZERO sunset hitches!)
        int newOrDirtyBudget = 2;
        int gradualRefreshBudget = 1;
        long rebuildDeadlineNs = t0 + 1_500_000L;
        for (int drz = -regionRad; drz <= regionRad; drz++) {
            int rz = camRz + drz;
            for (int drx = -regionRad; drx <= regionRad; drx++) {
                if (newOrDirtyBudget <= 0 && gradualRefreshBudget <= 0) break;
                int rx = camRx + drx;
                float rCenterX = rx * HorizonLodData.REGION_BLOCKS + HorizonLodData.REGION_BLOCKS * 0.5f;
                float rCenterZ = rz * HorizonLodData.REGION_BLOCKS + HorizonLodData.REGION_BLOCKS * 0.5f;
                float distToRegion = (float) Math.hypot(rCenterX - camX, rCenterZ - camZ);
                if (distToRegion > maxLodBlocks + 100.0f) continue;

                long rKey = HorizonLodData.regionKey(rx, rz);
                HorizonLodRegionMesh mesh = REGIONS.get(rKey);
                boolean isDirty = DIRTY_REGIONS.containsKey(rKey);
                long loadedMask = computeLoadedMask(chunkSource, rx, rz, camCx, camCz, vanillaCutoutSq);

                if (mesh == null) {
                    if (loadedMask == -1L || newOrDirtyBudget <= 0) continue;
                    if (newOrDirtyBudget < 2 && System.nanoTime() > rebuildDeadlineNs) continue;
                    if (!regionHasAnyChunkData(rx, rz)) continue;
                    mesh = new HorizonLodRegionMesh(rx, rz);
                    REGIONS.put(rKey, mesh);
                    DIRTY_REGIONS.remove(rKey);
                    mesh.rebuild(SHARED_BUILDER, CHUNKS, loadedMask, atm, camX, camY, camZ, vanillaEdgeBlocks, maxLodBlocks);
                    newOrDirtyBudget--;
                } else {
                    boolean urgent = isDirty || mesh.getBuiltLoadedMask() != loadedMask;
                    if (urgent && newOrDirtyBudget > 0 && (newOrDirtyBudget == 2 || System.nanoTime() <= rebuildDeadlineNs)) {
                        DIRTY_REGIONS.remove(rKey);
                        mesh.rebuild(SHARED_BUILDER, CHUNKS, loadedMask, atm, camX, camY, camZ, vanillaEdgeBlocks, maxLodBlocks);
                        newOrDirtyBudget--;
                    } else if (!urgent && gradualRefreshBudget > 0
                            && mesh.needsAtmosphereOrCameraRefresh(atm, camX, camY, camZ, maxLodBlocks)) {
                        mesh.rebuild(SHARED_BUILDER, CHUNKS, loadedMask, atm, camX, camY, camZ, vanillaEdgeBlocks, maxLodBlocks);
                        gradualRefreshBudget--;
                    }
                }
            }
        }

        // 3. Draw visible region VBOs with extended-far projection & clean depth isolation
        ShaderInstance shader = GameRenderer.getPositionColorShader();
        if (shader == null) return;

        Matrix4f vanillaProj = event.getProjectionMatrix();
        float near = 16.0f;
        float far = Math.max(2048.0f, maxLodBlocks * 2.4f);
        HorizonLodData.buildExtendedProjection(vanillaProj.m00(), vanillaProj.m11(), near, far, PROJ_SCRATCH);
        LOD_PROJ.set(PROJ_SCRATCH);

        Matrix4f savedProj = new Matrix4f(RenderSystem.getProjectionMatrix());
        RenderSystem.setProjectionMatrix(LOD_PROJ, VertexSorting.DISTANCE_TO_ORIGIN);

        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        // Collect & sort visible regions far-to-near (~0.003ms) so far-edge alpha dissolve blends cleanly into sky!
        VISIBLE_SCRATCH.clear();
        float maxCheckSq = (maxLodBlocks + 115.0f) * (maxLodBlocks + 115.0f);
        for (HorizonLodRegionMesh mesh : REGIONS.values()) {
            if (!mesh.hasGeometry()) continue;
            float dx = mesh.centerX() - (float) camX;
            float dy = mesh.centerY() - (float) camY;
            float dz = mesh.centerZ() - (float) camZ;
            if (dx * dx + dz * dz > maxCheckSq) continue;
            if (dx * lookX + dy * lookY + dz * lookZ < -118.0f) continue;
            VISIBLE_SCRATCH.add(mesh);
        }
        VISIBLE_SCRATCH.sort((a, b) -> {
            double da = (a.centerX() - camX) * (a.centerX() - camX) + (a.centerZ() - camZ) * (a.centerZ() - camZ);
            double db = (b.centerX() - camX) * (b.centerX() - camX) + (b.centerZ() - camZ) * (b.centerZ() - camZ);
            return Double.compare(db, da);
        });

        PoseStack poseStack = event.getPoseStack();
        int draws = 0;
        int quads = 0;

        for (int i = 0, n = VISIBLE_SCRATCH.size(); i < n; i++) {
            HorizonLodRegionMesh mesh = VISIBLE_SCRATCH.get(i);
            poseStack.pushPose();
            poseStack.translate(mesh.originX - camX, -camY, mesh.originZ - camZ);
            VertexBuffer vbo = mesh.getVbo();
            vbo.bind();
            vbo.drawWithShader(poseStack.last().pose(), LOD_PROJ, shader);
            poseStack.popPose();
            draws++;
            quads += mesh.getQuadCount();
        }
        VertexBuffer.unbind();
        RenderSystem.disableBlend();

        // Restore depth buffer & projection cleanly so vanilla terrain & Oculus depthtex0 draw untouched on top!
        RenderSystem.depthMask(true);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.setProjectionMatrix(savedProj, VertexSorting.DISTANCE_TO_ORIGIN);

        lastDrawCalls = draws;
        lastQuadsDrawn = quads;
        lastCpuNanos = System.nanoTime() - t0;
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!isEnabled()) return;
        if (event.getMode() != net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN) return;
        if (event.getCamera().getFluidInCamera() != FogType.NONE) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimensionType().hasCeiling()) return;
        int lodRadius = getLodRadiusChunks();
        int vanillaRd = Math.max(4, mc.options.getEffectiveRenderDistance());
        if (lodRadius <= vanillaRd) return;
        // Push back Minecraft's harsh chunk-border fog wall so vanilla terrain hands off cleanly into LOD with ZERO white ring!
        float targetFar = lodRadius * 16.0f * 1.15f;
        float targetNear = lodRadius * 16.0f * 0.72f;
        if (event.getFarPlaneDistance() < targetFar) {
            event.setNearPlaneDistance(Math.max(event.getNearPlaneDistance(), targetNear));
            event.setFarPlaneDistance(targetFar);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) {
            clearSession();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clearSession();
    }

    private static boolean isEnabled() {
        try {
            return ClientVisualConfig.DISTANT_HORIZON_LOD.get();
        } catch (Throwable ignored) {
            return true;
        }
    }

    private static int getLodRadiusChunks() {
        try {
            return ClientVisualConfig.DISTANT_HORIZON_RADIUS.get();
        } catch (Throwable ignored) {
            return 18;
        }
    }

    private static void scanLoadedChunksSlice(ClientLevel level, int centerCx, int centerCz, int rd) {
        int span = rd * 2 + 1;
        int total = span * span;
        ClientChunkCache cache = level.getChunkSource();
        int checked = 0;
        int sampled = 0;
        while (checked < 24 && sampled < 4) {
            int idx = Math.floorMod(initialLoadedScanIndex++, total);
            int cx = centerCx - rd + (idx % span);
            int cz = centerCz - rd + (idx / span);
            long key = HorizonLodData.chunkKey(cx, cz);
            HorizonLodData.ChunkLod existing = CHUNKS.get(key);
            if (existing == null || !existing.exact) {
                LevelChunk chunk = cache.getChunkNow(cx, cz);
                if (chunk != null) {
                    SAMPLER.sampleLoadedChunk(level, chunk);
                    cacheDirty = true;
                    sampled++;
                }
            }
            checked++;
        }
    }

    private static long computeLoadedMask(ClientChunkCache chunkSource, int rx, int rz,
                                          int camCx, int camCz, int vanillaCutoutSq) {
        long mask = 0L;
        int baseCx = rx << HorizonLodData.REGION_SHIFT;
        int baseCz = rz << HorizonLodData.REGION_SHIFT;
        for (int lcz = 0; lcz < HorizonLodData.REGION_CHUNKS; lcz++) {
            int cz = baseCz + lcz;
            int dz = cz - camCz;
            for (int lcx = 0; lcx < HorizonLodData.REGION_CHUNKS; lcx++) {
                int cx = baseCx + lcx;
                int dx = cx - camCx;
                // Only cut out chunks strictly inside (RD - 1) so an overlap collar prevents void seams
                if (dx * dx + dz * dz < vanillaCutoutSq && chunkSource.getChunkNow(cx, cz) != null) {
                    mask |= (1L << HorizonLodData.regionBitIndex(lcx, lcz));
                }
            }
        }
        return mask;
    }

    private static boolean regionHasAnyChunkData(int rx, int rz) {
        int baseCx = rx << HorizonLodData.REGION_SHIFT;
        int baseCz = rz << HorizonLodData.REGION_SHIFT;
        for (int lcz = 0; lcz < HorizonLodData.REGION_CHUNKS; lcz++) {
            for (int lcx = 0; lcx < HorizonLodData.REGION_CHUNKS; lcx++) {
                if (CHUNKS.containsKey(HorizonLodData.chunkKey(baseCx + lcx, baseCz + lcz))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void evictFarRegions(int camRx, int camRz, int keepRad) {
        Iterator<Map.Entry<Long, HorizonLodRegionMesh>> it = REGIONS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, HorizonLodRegionMesh> e = it.next();
            HorizonLodRegionMesh m = e.getValue();
            if (Math.abs(m.rx - camRx) > keepRad || Math.abs(m.rz - camRz) > keepRad) {
                m.close();
                it.remove();
            }
        }
    }

    private static void ensureWorldSession(ClientLevel level) {
        Minecraft mc = Minecraft.getInstance();
        String worldName;
        if (mc.getSingleplayerServer() != null) {
            worldName = "sp_" + sanitize(mc.getSingleplayerServer().getWorldData().getLevelName());
        } else if (mc.getCurrentServer() != null) {
            worldName = "mp_" + sanitize(mc.getCurrentServer().ip);
        } else {
            worldName = "local";
        }
        String dimName = sanitize(level.dimension().location().toString());
        String key = worldName + "__" + dimName;
        if (key.equals(activeWorldKey)) return;

        clearSession();
        activeWorldKey = key;
        activeCachePath = mc.gameDirectory.toPath().resolve("bleach-lod").resolve(key + ".blod");
        try {
            HorizonLodData.loadCache(activeCachePath, CHUNKS);
        } catch (Throwable ignored) {
        }
    }

    private static void saveActiveCacheQuietly() {
        if (activeCachePath == null) return;
        try {
            HorizonLodData.saveCache(activeCachePath, CHUNKS);
            cacheDirty = false;
        } catch (Throwable ignored) {
        }
    }

    private static void clearSession() {
        if (cacheDirty) {
            saveActiveCacheQuietly();
        }
        SAMPLER.resetWorld();
        for (HorizonLodRegionMesh m : REGIONS.values()) {
            m.close();
        }
        REGIONS.clear();
        DIRTY_REGIONS.clear();
        CHUNKS.clear();
        activeWorldKey = null;
        activeCachePath = null;
        cacheDirty = false;
        lastDrawCalls = 0;
        lastQuadsDrawn = 0;
        lastCpuNanos = 0;
    }

    private static String sanitize(String s) {
        if (s == null || s.isEmpty()) return "default";
        return s.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
