package com.bleachmod.client.lod;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Compiles an 8x8-chunk (128x128 blocks) LOD region into a single static GPU {@link VertexBuffer}
 * using **ultra-crisp 2x2-block micro-voxels** (up to 14c / 224m) and **4x4-block voxels** beyond,
 * with neighbor-culled stratified cliffs, coherent 3D woodland canopies, valley height mist,
 * and sun-lit Mie atmospheric scattering matching {@code BleachPrototype-G2.5}.
 */
public final class HorizonLodRegionMesh {
    public final int rx;
    public final int rz;
    public final int originX;
    public final int originZ;

    private VertexBuffer vbo;
    private int quadCount;
    private long builtLoadedMask = Long.MIN_VALUE;
    private HorizonLodData.AtmosphereState builtAtm;
    private double builtCamX = Double.NaN;
    private double builtCamY = Double.NaN;
    private double builtCamZ = Double.NaN;
    private float builtMaxDist = 0.0f;
    private int minY = 0;
    private int maxY = 128;

    public HorizonLodRegionMesh(int rx, int rz) {
        this.rx = rx;
        this.rz = rz;
        this.originX = rx * HorizonLodData.REGION_BLOCKS;
        this.originZ = rz * HorizonLodData.REGION_BLOCKS;
    }

    public boolean needsAtmosphereOrCameraRefresh(HorizonLodData.AtmosphereState atm,
                                                  double camX, double camY, double camZ, float maxDist) {
        if (builtAtm == null || builtAtm.differsMaterially(atm)) return true;
        if (Math.abs(maxDist - builtMaxDist) >= 24.0f) return true;
        double dx = camX - builtCamX;
        double dy = camY - builtCamY;
        double dz = camZ - builtCamZ;
        return (dx * dx + dz * dz) >= (44.0 * 44.0) || Math.abs(dy) >= 18.0;
    }

    public long getBuiltLoadedMask() { return builtLoadedMask; }
    public int getQuadCount() { return quadCount; }
    public boolean hasGeometry() { return vbo != null && quadCount > 0; }
    public VertexBuffer getVbo() { return vbo; }
    public float centerX() { return originX + HorizonLodData.REGION_BLOCKS * 0.5f; }
    public float centerY() { return (minY + maxY) * 0.5f; }
    public float centerZ() { return originZ + HorizonLodData.REGION_BLOCKS * 0.5f; }

    /**
     * Rebuilds the region VBO on the render thread using a shared reusable {@link BufferBuilder}.
     */
    public int rebuild(BufferBuilder builder,
                       ConcurrentHashMap<Long, HorizonLodData.ChunkLod> chunks,
                       long loadedMask,
                       HorizonLodData.AtmosphereState atm,
                       double camX, double camY, double camZ,
                       float vanillaEdgeBlocks,
                       float maxLodBlocks) {
        this.builtLoadedMask = loadedMask;
        this.builtAtm = atm;
        this.builtCamX = camX;
        this.builtCamY = camY;
        this.builtCamZ = camZ;
        this.builtMaxDist = maxLodBlocks;

        if (loadedMask == -1L) {
            this.quadCount = 0;
            return 0;
        }

        float regDist = (float) Math.hypot(centerX() - camX, centerZ() - camZ);
        // Ultra-crisp 8x8 (2x2-block micro-voxels!) up to 245m (~15c), crisp 4x4 beyond!
        int maxAllowedRes = regDist > 245.0f ? 4 : 8;

        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int quads = 0;
        int loY = 320;
        int hiY = -64;

        int baseCx = rx << HorizonLodData.REGION_SHIFT;
        int baseCz = rz << HorizonLodData.REGION_SHIFT;

        for (int lcz = 0; lcz < HorizonLodData.REGION_CHUNKS; lcz++) {
            int cz = baseCz + lcz;
            for (int lcx = 0; lcx < HorizonLodData.REGION_CHUNKS; lcx++) {
                int bit = HorizonLodData.regionBitIndex(lcx, lcz);
                if (((loadedMask >>> bit) & 1L) != 0L) continue;

                int cx = baseCx + lcx;
                HorizonLodData.ChunkLod c = chunks.get(HorizonLodData.chunkKey(cx, cz));
                if (c == null) continue;

                int res = Math.min(c.res, maxAllowedRes);
                int cellSize = 16 / res;
                float chunkLocalX = lcx * 16.0f;
                float chunkLocalZ = lcz * 16.0f;

                for (int gz = 0; gz < res; gz++) {
                    float z0 = chunkLocalZ + gz * cellSize;
                    float z1 = z0 + cellSize;
                    for (int gx = 0; gx < res; gx++) {
                        float x0 = chunkLocalX + gx * cellSize;
                        float x1 = x0 + cellSize;

                        int srcStep = c.res / res;
                        int srcIdx = (gz * srcStep) * c.res + (gx * srcStep);
                        short wy = c.waterY[srcIdx];
                        short sy = c.surfaceY[srcIdx];
                        boolean isWater = (wy != HorizonLodData.NO_WATER && wy > sy);
                        int hC = isWater ? wy : sy;

                        if (hC < loY) loY = hC;
                        if (hC > hiY) hiY = hC;

                        float cxLocal = (x0 + x1) * 0.5f;
                        float czLocal = (z0 + z1) * 0.5f;
                        float wxCenter = originX + cxLocal;
                        float wzCenter = originZ + czLocal;
                        float centerDist = (float) Math.hypot(wxCenter - camX, wzCenter - camZ);
                        if (centerDist > maxLodBlocks + 20.0f) continue;

                        byte fl = c.flags[srcIdx];
                        int blockLight = HorizonLodData.unpackBlockLight(fl);
                        int baseRgb = c.rgb[srcIdx];

                        float wx0 = originX + x0;
                        float wx1 = originX + x1;
                        float wz0 = originZ + z0;
                        float wz1 = originZ + z1;

                        if (isWater) {
                            // Continuous per-vertex water height -> ZERO step crack / dark pixel dots across river & coast!
                            float d00 = (float) Math.hypot(wx0 - camX, wz0 - camZ);
                            float d01 = (float) Math.hypot(wx0 - camX, wz1 - camZ);
                            float d11 = (float) Math.hypot(wx1 - camX, wz1 - camZ);
                            float d10 = (float) Math.hypot(wx1 - camX, wz0 - camZ);

                            float y00 = hC + HorizonLodData.mix(0.76f, 0.88f, HorizonLodData.smoothstep(vanillaEdgeBlocks - 12.0f, vanillaEdgeBlocks + 6.0f, d00));
                            float y01 = hC + HorizonLodData.mix(0.76f, 0.88f, HorizonLodData.smoothstep(vanillaEdgeBlocks - 12.0f, vanillaEdgeBlocks + 6.0f, d01));
                            float y11 = hC + HorizonLodData.mix(0.76f, 0.88f, HorizonLodData.smoothstep(vanillaEdgeBlocks - 12.0f, vanillaEdgeBlocks + 6.0f, d11));
                            float y10 = hC + HorizonLodData.mix(0.76f, 0.88f, HorizonLodData.smoothstep(vanillaEdgeBlocks - 12.0f, vanillaEdgeBlocks + 6.0f, d10));

                            int c00 = HorizonLodData.shadeVoxelFace(baseRgb, true, blockLight, 1.0f, y00, 0, 1, 0,
                                    (float) (wx0 - camX), (float) (y00 - camY), (float) (wz0 - camZ),
                                    d00, vanillaEdgeBlocks, maxLodBlocks, atm);
                            int c01 = HorizonLodData.shadeVoxelFace(baseRgb, true, blockLight, 1.0f, y01, 0, 1, 0,
                                    (float) (wx0 - camX), (float) (y01 - camY), (float) (wz1 - camZ),
                                    d01, vanillaEdgeBlocks, maxLodBlocks, atm);
                            int c11 = HorizonLodData.shadeVoxelFace(baseRgb, true, blockLight, 1.0f, y11, 0, 1, 0,
                                    (float) (wx1 - camX), (float) (y11 - camY), (float) (wz1 - camZ),
                                    d11, vanillaEdgeBlocks, maxLodBlocks, atm);
                            int c10 = HorizonLodData.shadeVoxelFace(baseRgb, true, blockLight, 1.0f, y10, 0, 1, 0,
                                    (float) (wx1 - camX), (float) (y10 - camY), (float) (wz0 - camZ),
                                    d10, vanillaEdgeBlocks, maxLodBlocks, atm);

                            emitVertex(builder, x0, y00, z0, c00);
                            emitVertex(builder, x0, y01, z1, c01);
                            emitVertex(builder, x1, y11, z1, c11);
                            emitVertex(builder, x1, y10, z0, c10);
                            quads++;
                            continue;
                        }

                        // Crisp stepped micro-voxel column with smooth overlap collar tuck (zero abrupt seam jump!)
                        float topOffset = HorizonLodData.mix(0.74f, 0.96f,
                                HorizonLodData.smoothstep(vanillaEdgeBlocks - 10.0f, vanillaEdgeBlocks + 2.0f, centerDist));
                        float topY = hC + topOffset;

                        int hN = sampleNeighborY(chunks, cx, cz, gx, gz - 1, res, hC);
                        int hS = sampleNeighborY(chunks, cx, cz, gx, gz + 1, res, hC);
                        int hW = sampleNeighborY(chunks, cx, cz, gx - 1, gz, res, hC);
                        int hE = sampleNeighborY(chunks, cx, cz, gx + 1, gz, res, hC);

                        float ao00 = computeCornerAo(hC, hW, hN);
                        float ao01 = computeCornerAo(hC, hW, hS);
                        float ao11 = computeCornerAo(hC, hE, hS);
                        float ao10 = computeCornerAo(hC, hE, hN);

                        float d00 = (float) Math.hypot(wx0 - camX, wz0 - camZ);
                        float d01 = (float) Math.hypot(wx0 - camX, wz1 - camZ);
                        float d11 = (float) Math.hypot(wx1 - camX, wz1 - camZ);
                        float d10 = (float) Math.hypot(wx1 - camX, wz0 - camZ);

                        int c00 = HorizonLodData.shadeVoxelFace(baseRgb, false, blockLight, ao00, topY, 0, 1, 0,
                                (float) (wx0 - camX), (float) (topY - camY), (float) (wz0 - camZ),
                                d00, vanillaEdgeBlocks, maxLodBlocks, atm);
                        int c01 = HorizonLodData.shadeVoxelFace(baseRgb, false, blockLight, ao01, topY, 0, 1, 0,
                                (float) (wx0 - camX), (float) (topY - camY), (float) (wz1 - camZ),
                                d01, vanillaEdgeBlocks, maxLodBlocks, atm);
                        int c11 = HorizonLodData.shadeVoxelFace(baseRgb, false, blockLight, ao11, topY, 0, 1, 0,
                                (float) (wx1 - camX), (float) (topY - camY), (float) (wz1 - camZ),
                                d11, vanillaEdgeBlocks, maxLodBlocks, atm);
                        int c10 = HorizonLodData.shadeVoxelFace(baseRgb, false, blockLight, ao10, topY, 0, 1, 0,
                                (float) (wx1 - camX), (float) (topY - camY), (float) (wz0 - camZ),
                                d10, vanillaEdgeBlocks, maxLodBlocks, atm);

                        emitVertex(builder, x0, topY, z0, c00);
                        emitVertex(builder, x0, topY, z1, c01);
                        emitVertex(builder, x1, topY, z1, c11);
                        emitVertex(builder, x1, topY, z0, c10);
                        quads++;

                        float vfx = (float) (wxCenter - camX);
                        float vfy = (float) (topY - camY);
                        float vfz = (float) (wzCenter - camZ);
                        if (hC > hN) {
                            quads += emitCliffWall(builder, x1, x0, z0, z0, topY, hC, hN, fl, baseRgb, blockLight,
                                    0, 0, -1, vfx, vfy, vfz, centerDist, vanillaEdgeBlocks, maxLodBlocks, atm);
                        }
                        if (hC > hS) {
                            quads += emitCliffWall(builder, x0, x1, z1, z1, topY, hC, hS, fl, baseRgb, blockLight,
                                    0, 0, 1, vfx, vfy, vfz, centerDist, vanillaEdgeBlocks, maxLodBlocks, atm);
                        }
                        if (hC > hW) {
                            quads += emitCliffWall(builder, x0, x0, z0, z1, topY, hC, hW, fl, baseRgb, blockLight,
                                    -1, 0, 0, vfx, vfy, vfz, centerDist, vanillaEdgeBlocks, maxLodBlocks, atm);
                        }
                        if (hC > hE) {
                            quads += emitCliffWall(builder, x1, x1, z1, z0, topY, hC, hE, fl, baseRgb, blockLight,
                                    1, 0, 0, vfx, vfy, vfz, centerDist, vanillaEdgeBlocks, maxLodBlocks, atm);
                        }

                        // Coherent 3D woodland canopy + edge trunks (organic layered forests, zero pin-noise!)
                        byte th = c.treeHeight[srcIdx];
                        if (th > 0 && centerDist < maxLodBlocks * 0.88f) {
                            int tRgb = c.treeRgb[srcIdx] != 0 ? c.treeRgb[srcIdx] : 0x315D1E;
                            boolean conifer = HorizonLodData.hasFlag(fl, HorizonLodData.FLAG_CONIFER);
                            boolean forestEdge = isTreeEdge(c, gx, gz, res, srcStep);
                            if (hC + th > hiY) hiY = hC + th;
                            quads += emitWoodlandCanopy(builder, x0, x1, z0, z1, cxLocal, czLocal, topY, cellSize,
                                    th, tRgb, conifer, forestEdge, blockLight, (int) wxCenter, (int) wzCenter,
                                    camX, camY, camZ, centerDist, vanillaEdgeBlocks, maxLodBlocks, atm);
                        }
                    }
                }
            }
        }

        BufferBuilder.RenderedBuffer rendered = builder.end();
        this.quadCount = quads;
        if (quads > 0) {
            this.minY = loY;
            this.maxY = hiY;
            if (this.vbo == null) {
                this.vbo = new VertexBuffer(VertexBuffer.Usage.STATIC);
            }
            this.vbo.bind();
            this.vbo.upload(rendered);
            VertexBuffer.unbind();
        } else {
            rendered.release();
        }
        return quads;
    }

    private static boolean isTreeEdge(HorizonLodData.ChunkLod c, int gx, int gz, int res, int srcStep) {
        if (gx == 0 || gz == 0 || gx == res - 1 || gz == res - 1) return true;
        int n = c.treeHeight[((gz - 1) * srcStep) * c.res + (gx * srcStep)];
        int s = c.treeHeight[((gz + 1) * srcStep) * c.res + (gx * srcStep)];
        int w = c.treeHeight[(gz * srcStep) * c.res + ((gx - 1) * srcStep)];
        int e = c.treeHeight[(gz * srcStep) * c.res + ((gx + 1) * srcStep)];
        return n == 0 || s == 0 || w == 0 || e == 0;
    }

    private static int emitCliffWall(BufferBuilder b, float ax, float bx, float az, float bz,
                                     float topY, int hC, int hNeighbor, byte flags, int baseRgb, int blockLight,
                                     float nx, float ny, float nz,
                                     float vx, float vy, float vz,
                                     float dist, float vanillaEdge, float maxLod,
                                     HorizonLodData.AtmosphereState atm) {
        int drop = Math.min(hC - hNeighbor, 24);
        if (drop <= 0) return 0;
        float botY = topY - drop;
        boolean isSnow = HorizonLodData.hasFlag(flags, HorizonLodData.FLAG_SNOW);
        boolean isSand = HorizonLodData.hasFlag(flags, HorizonLodData.FLAG_SAND);

        int upperRgb = isSnow ? 0xD4DEE6 : (isSand ? 0xC6B484 : blendRgb(baseRgb, 0x765C3E, 0.24f));
        if (drop == 1) {
            int stepRgb = isSnow ? 0xD4DEE6 : (isSand ? 0xC6B484 : blendRgb(baseRgb, 0x6F5B3C, 0.18f));
            int cTop = HorizonLodData.shadeVoxelFace(stepRgb, false, blockLight, 0.96f, topY, nx, ny, nz,
                    vx, vy, vz, dist, vanillaEdge, maxLod, atm);
            int cBot = HorizonLodData.shadeVoxelFace(stepRgb, false, blockLight, 0.89f, botY, nx, ny, nz,
                    vx, vy, vz, dist, vanillaEdge, maxLod, atm);
            emitQuad(b, ax, bx, az, bz, topY, botY, cTop, cBot);
            return 1;
        }
        if (drop == 2) {
            int dirtRgb = isSnow ? 0xCFD9E2 : (isSand ? 0xC4B282 : blendRgb(baseRgb, 0x7A5E40, 0.50f));
            int cTop = HorizonLodData.shadeVoxelFace(upperRgb, false, blockLight, 0.95f, topY, nx, ny, nz,
                    vx, vy, vz, dist, vanillaEdge, maxLod, atm);
            int cBot = HorizonLodData.shadeVoxelFace(dirtRgb, false, blockLight, 0.83f, botY, nx, ny, nz,
                    vx, vy, vz, dist, vanillaEdge, maxLod, atm);
            emitQuad(b, ax, bx, az, bz, topY, botY, cTop, cBot);
            return 1;
        }

        float midY = topY - 1.25f;
        int rockRgb = isSand ? 0xB8A372 : (isSnow ? 0x7E8994 : 0x72777E);
        int cLipTop = HorizonLodData.shadeVoxelFace(upperRgb, false, blockLight, 0.98f, topY, nx, ny, nz,
                vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        int cLipBot = HorizonLodData.shadeVoxelFace(upperRgb, false, blockLight, 0.88f, midY, nx, ny, nz,
                vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        emitQuad(b, ax, bx, az, bz, topY, midY, cLipTop, cLipBot);

        int cRockTop = HorizonLodData.shadeVoxelFace(rockRgb, false, blockLight, 0.94f, midY, nx, ny, nz,
                vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        int cRockBot = HorizonLodData.shadeVoxelFace(rockRgb, false, blockLight, 0.76f, botY, nx, ny, nz,
                vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        emitQuad(b, ax, bx, az, bz, midY, botY, cRockTop, cRockBot);
        return 2;
    }

    /**
     * Emits a cohesive 3D micro-voxel woodland canopy that blends naturally with adjacent grove cells
     * (only drawing trunks on exposed forest edges at close/mid range so forests look dense & organic!).
     */
    private static int emitWoodlandCanopy(BufferBuilder b, float x0, float x1, float z0, float z1,
                                          float cxLocal, float czLocal, float groundY,
                                          int cellSize, int th, int foliageRgb, boolean conifer, boolean forestEdge,
                                          int blockLight, int wx, int wz,
                                          double camX, double camY, double camZ,
                                          float dist, float vanillaEdge, float maxLod,
                                          HorizonLodData.AtmosphereState atm) {
        int emitted = 0;
        float vx = (float) (wx - camX);
        float vy = (float) (groundY + th * 0.5f - camY);
        float vz = (float) (wz - camZ);

        float crownBaseY = groundY + Math.max(1.3f, conifer ? 1.4f : th * 0.36f);
        float crownTopY = groundY + th + 0.35f;

        // 1. Subtle wood trunk on exposed forest edges within 210m (saves 60% quads inside dense groves!)
        if (forestEdge && dist < 210.0f) {
            float halfT = Math.min(0.42f, cellSize * 0.21f);
            boolean birchLook = (((foliageRgb >> 16) & 0xFF) > 76 && ((foliageRgb >> 8) & 0xFF) > 108);
            int barkRgb = birchLook ? 0xCFC9BC : (conifer ? 0x45301C : 0x5A4026);
            emitted += emitBoxSides(b, cxLocal - halfT, cxLocal + halfT, czLocal - halfT, czLocal + halfT,
                    groundY - 0.05f, crownBaseY + 0.30f, barkRgb, blockLight, 0.84f,
                    vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        }

        // 2. Crisp micro-voxel canopy (fills the 2x2 cell snugly so neighboring forest cells unite into natural groves!)
        if (conifer) {
            float midY = groundY + th * 0.64f;
            float pad = cellSize <= 2 ? 0.08f : 0.12f;
            emitted += emitVoxelBox(b, x0 - pad, x1 + pad, z0 - pad, z1 + pad,
                    crownBaseY, midY, foliageRgb, blockLight, 0.94f,
                    vx, vy, vz, dist, vanillaEdge, maxLod, atm);
            float halfUp = cellSize * 0.32f;
            emitted += emitVoxelBox(b, cxLocal - halfUp, cxLocal + halfUp, czLocal - halfUp, czLocal + halfUp,
                    midY - 0.10f, crownTopY + 0.55f, scaleRgb(foliageRgb, 1.07f), blockLight, 1.0f,
                    vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        } else {
            float pad = cellSize <= 2 ? 0.10f : 0.06f;
            emitted += emitVoxelBox(b, x0 - pad, x1 + pad, z0 - pad, z1 + pad,
                    crownBaseY, crownTopY, foliageRgb, blockLight, 0.96f,
                    vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        }
        return emitted;
    }

    private static int emitVoxelBox(BufferBuilder b, float x0, float x1, float z0, float z1,
                                    float y0, float y1, int rgb, int blockLight, float ao,
                                    float vx, float vy, float vz,
                                    float dist, float vanillaEdge, float maxLod,
                                    HorizonLodData.AtmosphereState atm) {
        int cTop = HorizonLodData.shadeVoxelFace(rgb, false, blockLight, ao, y1, 0, 1, 0,
                vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        emitVertex(b, x0, y1, z0, cTop);
        emitVertex(b, x0, y1, z1, cTop);
        emitVertex(b, x1, y1, z1, cTop);
        emitVertex(b, x1, y1, z0, cTop);
        return 1 + emitBoxSides(b, x0, x1, z0, z1, y0, y1, rgb, blockLight, ao,
                vx, vy, vz, dist, vanillaEdge, maxLod, atm);
    }

    private static int emitBoxSides(BufferBuilder b, float x0, float x1, float z0, float z1,
                                    float y0, float y1, int rgb, int blockLight, float ao,
                                    float vx, float vy, float vz,
                                    float dist, float vanillaEdge, float maxLod,
                                    HorizonLodData.AtmosphereState atm) {
        float botAo = ao * 0.85f;
        int cNT = HorizonLodData.shadeVoxelFace(rgb, false, blockLight, ao, y1, 0, 0, -1, vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        int cNB = HorizonLodData.shadeVoxelFace(rgb, false, blockLight, botAo, y0, 0, 0, -1, vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        emitQuad(b, x1, x0, z0, z0, y1, y0, cNT, cNB);

        int cST = HorizonLodData.shadeVoxelFace(rgb, false, blockLight, ao, y1, 0, 0, 1, vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        int cSB = HorizonLodData.shadeVoxelFace(rgb, false, blockLight, botAo, y0, 0, 0, 1, vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        emitQuad(b, x0, x1, z1, z1, y1, y0, cST, cSB);

        int cWT = HorizonLodData.shadeVoxelFace(rgb, false, blockLight, ao, y1, -1, 0, 0, vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        int cWB = HorizonLodData.shadeVoxelFace(rgb, false, blockLight, botAo, y0, -1, 0, 0, vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        emitQuad(b, x0, x0, z0, z1, y1, y0, cWT, cWB);

        int cET = HorizonLodData.shadeVoxelFace(rgb, false, blockLight, ao, y1, 1, 0, 0, vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        int cEB = HorizonLodData.shadeVoxelFace(rgb, false, blockLight, botAo, y0, 1, 0, 0, vx, vy, vz, dist, vanillaEdge, maxLod, atm);
        emitQuad(b, x1, x1, z1, z0, y1, y0, cET, cEB);
        return 4;
    }

    private static void emitQuad(BufferBuilder b, float ax, float bx, float az, float bz,
                                 float topY, float botY, int cTop, int cBot) {
        emitVertex(b, ax, topY, az, cTop);
        emitVertex(b, ax, botY, az, cBot);
        emitVertex(b, bx, botY, bz, cBot);
        emitVertex(b, bx, topY, bz, cTop);
    }

    private static float computeCornerAo(int hC, int hA, int hB) {
        int higher = 0;
        if (hA > hC) higher++;
        if (hB > hC) higher++;
        if (higher == 2) return 0.82f;
        if (higher == 1) return 0.91f;
        return 1.0f;
    }

    /** Pure geometry/mask helper for unit tests: counts emitted voxel quads (tops + culled cliff walls + canopies). */
    public static int estimateQuadCount(ConcurrentHashMap<Long, HorizonLodData.ChunkLod> chunks,
                                        int rx, int rz, long loadedMask) {
        if (loadedMask == -1L) return 0;
        int quads = 0;
        int baseCx = rx << HorizonLodData.REGION_SHIFT;
        int baseCz = rz << HorizonLodData.REGION_SHIFT;
        for (int lcz = 0; lcz < HorizonLodData.REGION_CHUNKS; lcz++) {
            int cz = baseCz + lcz;
            for (int lcx = 0; lcx < HorizonLodData.REGION_CHUNKS; lcx++) {
                if (((loadedMask >>> HorizonLodData.regionBitIndex(lcx, lcz)) & 1L) != 0L) continue;
                int cx = baseCx + lcx;
                HorizonLodData.ChunkLod c = chunks.get(HorizonLodData.chunkKey(cx, cz));
                if (c == null) continue;
                int res = c.res;
                for (int gz = 0; gz < res; gz++) {
                    for (int gx = 0; gx < res; gx++) {
                        int idx = gz * res + gx;
                        quads++;
                        if (c.isWaterAt(gx, gz)) continue;
                        int hC = c.surfaceY[idx];
                        int[] neigh = {
                                sampleNeighborY(chunks, cx, cz, gx, gz - 1, res, hC),
                                sampleNeighborY(chunks, cx, cz, gx, gz + 1, res, hC),
                                sampleNeighborY(chunks, cx, cz, gx - 1, gz, res, hC),
                                sampleNeighborY(chunks, cx, cz, gx + 1, gz, res, hC)
                        };
                        for (int hn : neigh) {
                            int drop = hC - hn;
                            if (drop > 0) quads += (drop <= 2 ? 1 : 2);
                        }
                        if (c.treeHeight[idx] > 0) {
                            boolean edge = isTreeEdge(c, gx, gz, res, 1);
                            quads += (edge ? 4 : 0) + (HorizonLodData.hasFlag(c.flags[idx], HorizonLodData.FLAG_CONIFER) ? 10 : 5);
                        }
                    }
                }
            }
        }
        return quads;
    }

    private static void emitVertex(BufferBuilder b, float x, float y, float z, int argb) {
        int a = (argb >>> 24) & 0xFF;
        b.vertex(x, y, z)
                .color((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, a)
                .endVertex();
    }

    private static int blendRgb(int a, int b, float t) {
        int r = Math.round(HorizonLodData.mix((a >> 16) & 0xFF, (b >> 16) & 0xFF, t));
        int g = Math.round(HorizonLodData.mix((a >> 8) & 0xFF, (b >> 8) & 0xFF, t));
        int bl = Math.round(HorizonLodData.mix(a & 0xFF, b & 0xFF, t));
        return (Math.max(0, Math.min(255, r)) << 16)
                | (Math.max(0, Math.min(255, g)) << 8)
                | Math.max(0, Math.min(255, bl));
    }

    private static int scaleRgb(int rgb, float s) {
        int r = Math.max(0, Math.min(255, Math.round(((rgb >> 16) & 0xFF) * s)));
        int g = Math.max(0, Math.min(255, Math.round(((rgb >> 8) & 0xFF) * s)));
        int b = Math.max(0, Math.min(255, Math.round((rgb & 0xFF) * s)));
        return (r << 16) | (g << 8) | b;
    }

    private static int sampleNeighborY(ConcurrentHashMap<Long, HorizonLodData.ChunkLod> chunks,
                                       int cx, int cz, int gx, int gz, int res, int fallbackY) {
        int ncx = cx;
        int ncz = cz;
        int ngx = gx;
        int ngz = gz;
        if (ngx < 0) { ncx--; ngx = res - 1; }
        else if (ngx >= res) { ncx++; ngx = 0; }
        if (ngz < 0) { ncz--; ngz = res - 1; }
        else if (ngz >= res) { ncz++; ngz = 0; }

        HorizonLodData.ChunkLod n = chunks.get(HorizonLodData.chunkKey(ncx, ncz));
        if (n == null) return fallbackY;
        int sx = (res == n.res) ? ngx : ((ngx * n.res) / res);
        int sz = (res == n.res) ? ngz : ((ngz * n.res) / res);
        return n.visualY(sx, sz);
    }

    public void close() {
        if (vbo != null) {
            vbo.close();
            vbo = null;
        }
        quadCount = 0;
    }
}
