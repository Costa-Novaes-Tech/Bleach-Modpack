package com.bleachmod.common;

import com.bleachmod.client.lod.HorizonLodData;
import com.bleachmod.client.lod.HorizonLodRegionMesh;
import com.bleachmod.client.lod.HorizonLodSampler;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit regression suite for Item 23 — Authorial Bleach Horizon LOD v5 ("Voxel-Crisp Medium-Range LOD").
 * Verifies BLOD2 persistence (with trees & blocklight), BleachPrototype-G2.5 atmospheric/blocklight/water-glint math,
 * extended-far projection matrices, stepped voxel cliff & tree geometry, river carving, and vanilla cutout masking.
 */
public final class Item23HorizonLodRegression {
    private Item23HorizonLodRegression() {}

    public static void runAll() throws Exception {
        testRegionBitKeysAndMasking();
        testBleachAtmosphereBlocklightAndWaterGlint();
        testExtendedProjectionPreservesFovAndExtendsFar();
        testBlod2PersistenceRoundtrip();
        testVoxelStepCliffTreeAndVanillaCutout();
        testRiverCarvingAndForestTreePrediction();
        testPredictedBiomePaletteInvariants();
    }

    private static void testRegionBitKeysAndMasking() {
        long ck = HorizonLodData.chunkKey(-17, 42);
        assertEq(-17, HorizonLodData.chunkX(ck), "negative chunkX roundtrip");
        assertEq(42, HorizonLodData.chunkZ(ck), "chunkZ roundtrip");

        assertEq(-3, HorizonLodData.chunkToRegion(-17), "floor shift regionX for -17");
        assertEq(5, HorizonLodData.chunkToRegion(42), "regionZ for 42");

        long rk = HorizonLodData.regionKey(-3, 5);
        assertEq(-3, HorizonLodData.regionX(rk), "regionX roundtrip");
        assertEq(5, HorizonLodData.regionZ(rk), "regionZ roundtrip");
        assertEq(63, HorizonLodData.regionBitIndex(7, 7), "max region bit index = 63");

        byte packed = HorizonLodData.packFlags(HorizonLodData.FLAG_CONIFER | HorizonLodData.FLAG_SNOW, 14);
        assertEq(14, HorizonLodData.unpackBlockLight(packed), "blockLight upper nibble roundtrip");
        assertTrue(HorizonLodData.hasFlag(packed, HorizonLodData.FLAG_CONIFER), "conifer flag preserved");
        assertTrue(HorizonLodData.hasFlag(packed, HorizonLodData.FLAG_SNOW), "snow flag preserved");
        assertTrue(!HorizonLodData.hasFlag(packed, HorizonLodData.FLAG_WATER), "water flag stays clear");
    }

    private static void testBleachAtmosphereBlocklightAndWaterGlint() {
        HorizonLodData.AtmosphereState day = new HorizonLodData.AtmosphereState(6000, 0.0f, 0.0f);
        HorizonLodData.AtmosphereState sunset = new HorizonLodData.AtmosphereState(12500, 0.0f, 0.0f);
        HorizonLodData.AtmosphereState night = new HorizonLodData.AtmosphereState(18000, 0.0f, 0.0f);

        assertTrue(day.night < 0.01f && day.sunset < 0.01f, "noon should be pure day");
        assertTrue(sunset.sunset > 0.85f, "12500 should be strong sunset");
        assertTrue(night.night > 0.95f, "18000 should be full night");
        assertTrue(day.differsMaterially(sunset), "day vs sunset should trigger refresh");
        assertTrue(!day.differsMaterially(new HorizonLodData.AtmosphereState(6040, 0.0f, 0.0f)),
                "small 40-tick delta should not force VBO rebuild");

        // Near vs far horizon melt
        int grass = 0x5D903E;
        int nearCol = HorizonLodData.shadeFace(grass, false, 0, 1, 0, 120.0f, 384.0f, day);
        int farCol = HorizonLodData.shadeFace(grass, false, 0, 1, 0, 380.0f, 384.0f, day);
        int farB = farCol & 0xFF;
        int nearB = nearCol & 0xFF;
        assertTrue(farB > nearB + 40, "far horizon must blend strongly toward sky blue horizon (farB=" + farB + ", nearB=" + nearB + ")");
        int nearA = (nearCol >>> 24) & 0xFF;
        int farA = (farCol >>> 24) & 0xFF;
        assertEq(255, nearA, "near LOD alpha must be opaque 255");
        assertTrue(farA < 25, "far edge LOD alpha must dissolve cleanly into sky (got " + farA + ")");

        // Unlit snow must stay <= 0.76 luma to avoid accidental daytime bloom
        int snowShaded = HorizonLodData.shadeFace(0xFFFFFF, false, 0, 1, 0, 140.0f, 384.0f, day);
        float snowLuma = (((snowShaded >> 16) & 0xFF) * 0.2126f
                + ((snowShaded >> 8) & 0xFF) * 0.7152f
                + (snowShaded & 0xFF) * 0.0722f) / 255.0f;
        assertTrue(snowLuma <= 0.76f, "unlit distant snow luma must stay <= 0.76 (got " + snowLuma + ")");

        // Lit night village/lantern blocklight (15) must glow warmly & pierce darkness!
        int darkNight = HorizonLodData.shadeVoxelFace(0x6B5842, false, 0, 1.0f, 0, 1, 0,
                160, -20, 0, 160.0f, 128.0f, 384.0f, night);
        int litNight = HorizonLodData.shadeVoxelFace(0x6B5842, false, 15, 1.0f, 0, 1, 0,
                160, -20, 0, 160.0f, 128.0f, 384.0f, night);
        int litR = (litNight >> 16) & 0xFF;
        int litB = litNight & 0xFF;
        int darkR = (darkNight >> 16) & 0xFF;
        assertTrue(litR > darkR + 140 && litR > litB + 70,
                "lit night blocklight=15 must glow warm amber-gold (litR=" + litR + ", litB=" + litB + ", darkR=" + darkR + ")");

        // Near water must stay opaque so translucent vanilla ocean chunks NEVER leak sky void behind the seam!
        int waterUnderCollar = HorizonLodData.shadeVoxelFace(0x285688, true, 0, 1.0f, 62.0f, 0, 1, 0,
                108, -20, 0, 108.0f, 128.0f, 288.0f, day);
        int waterBeyondCollar = HorizonLodData.shadeVoxelFace(0x285688, true, 0, 1.0f, 62.0f, 0, 1, 0,
                148, -20, 0, 148.0f, 128.0f, 288.0f, day);
        assertEq(255, (waterUnderCollar >>> 24) & 0xFF, "near LOD water must stay opaque to prevent sky void leak through translucent vanilla water");
        assertEq(255, (waterBeyondCollar >>> 24) & 0xFF, "water beyond vanilla edge must be fully opaque");

        // Sun-lit Mie forward-scattering: mist looking toward the sun must glow noticeably warmer than looking away!
        int dayTowardSun = HorizonLodData.shadeVoxelFace(0x4B752E, false, 0, 1.0f, 66.0f, 0, 1, 0,
                day.lightX * 190.0f, day.lightY * 190.0f, day.lightZ * 190.0f, 190.0f, 128.0f, 288.0f, day);
        int dayAwaySun = HorizonLodData.shadeVoxelFace(0x4B752E, false, 0, 1.0f, 66.0f, 0, 1, 0,
                -day.lightX * 190.0f, -day.lightY * 190.0f, -day.lightZ * 190.0f, 190.0f, 128.0f, 288.0f, day);
        int dayWarmDelta = ((dayTowardSun >> 16) & 0xFF) - ((dayAwaySun >> 16) & 0xFF);
        assertTrue(dayWarmDelta >= 12, "Mie sun-lit day mist toward sun must be warmer than away (deltaR=" + dayWarmDelta + ")");
        int sunsetTowardSun = HorizonLodData.shadeVoxelFace(0x4B752E, false, 0, 1.0f, 66.0f, 0, 1, 0,
                sunset.lightX * 190.0f, sunset.lightY * 190.0f, sunset.lightZ * 190.0f, 190.0f, 128.0f, 288.0f, sunset);
        int sunsetAwaySun = HorizonLodData.shadeVoxelFace(0x4B752E, false, 0, 1.0f, 66.0f, 0, 1, 0,
                -sunset.lightX * 190.0f, -sunset.lightY * 190.0f, -sunset.lightZ * 190.0f, 190.0f, 128.0f, 288.0f, sunset);
        int sunsetWarmDelta = ((sunsetTowardSun >> 16) & 0xFF) - ((sunsetAwaySun >> 16) & 0xFF);
        assertTrue(sunsetWarmDelta >= 5, "Mie sun-lit sunset mist toward sun must be warmer than away (deltaR=" + sunsetWarmDelta + ")");

        // Valley height mist: low valley (Y=64) must blend stronger mist than high mountain peak (Y=120) at same distance!
        int valleyCol = HorizonLodData.shadeVoxelFace(0x3B5E26, false, 0, 1.0f, 64.0f, 0, 1, 0,
                180, -20, 0, 180.0f, 128.0f, 288.0f, day);
        int peakCol = HorizonLodData.shadeVoxelFace(0x3B5E26, false, 0, 1.0f, 120.0f, 0, 1, 0,
                180, 10, 0, 180.0f, 128.0f, 288.0f, day);
        assertTrue((valleyCol & 0xFF) > (peakCol & 0xFF) + 6,
                "valley height mist (Y=64) must be denser/bluer than high peak (Y=120) (valleyB=" + (valleyCol & 0xFF) + ", peakB=" + (peakCol & 0xFF) + ")");

        // Night heat detection mirrors lib/bleach_time.glsl
        assertTrue(HorizonLodData.bleachHeatFactor(0.35f, 0.12f, 0.05f, 18000) > 0.9f, "Ryujin night heat must trigger");
        assertTrue(HorizonLodData.bleachHeatFactor(0.08f, 0.12f, 0.22f, 18000) < 0.05f, "normal night fog must not trigger heat");
    }

    private static void testExtendedProjectionPreservesFovAndExtendsFar() {
        float[] m = new float[16];
        HorizonLodData.buildExtendedProjection(1.25f, 2.22f, 16.0f, 2048.0f, m);
        assertTrue(Math.abs(m[0] - 1.25f) < 1e-5f, "m00 preserved");
        assertTrue(Math.abs(m[5] - 2.22f) < 1e-5f, "m11 preserved");
        assertTrue(Math.abs(m[11] + 1.0f) < 1e-5f, "perspective divide m32 = -1");
        assertTrue(m[10] < -1.0f && m[14] < -31.0f, "valid OpenGL depth range terms");
    }

    private static void testBlod2PersistenceRoundtrip() throws Exception {
        ConcurrentHashMap<Long, HorizonLodData.ChunkLod> src = new ConcurrentHashMap<>();
        short[] sy = new short[64];
        short[] wy = new short[64];
        int[] rgb = new int[64];
        byte[] fl = new byte[64];
        byte[] th = new byte[64];
        int[] trgb = new int[64];
        for (int i = 0; i < 64; i++) {
            sy[i] = (short) (64 + (i % 16));
            wy[i] = (i % 4 == 0) ? (short) 70 : HorizonLodData.NO_WATER;
            rgb[i] = 0x448833 + i * 7;
            fl[i] = HorizonLodData.packFlags((i % 4 == 0) ? HorizonLodData.FLAG_WATER : (i == 5 ? HorizonLodData.FLAG_CONIFER : 0),
                    i == 3 ? 15 : 0);
            if (i == 5) {
                th[i] = 7;
                trgb[i] = 0x2D5037;
            }
        }
        src.put(HorizonLodData.chunkKey(12, -9),
                new HorizonLodData.ChunkLod(12, -9, (byte) 8, true, sy, wy, rgb, fl, th, trgb));
        // Non-exact predicted chunk must NOT be written to disk cache
        src.put(HorizonLodData.chunkKey(99, 99), new HorizonLodData.ChunkLod(99, 99, (byte) 4, false,
                new short[16], new short[16], new int[16], new byte[16]));

        Path tmp = Files.createTempFile("bleach_lod_v6_test_", ".blod");
        try {
            int saved = HorizonLodData.saveCache(tmp, src);
            assertEq(1, saved, "only exact explored chunks should persist");

            ConcurrentHashMap<Long, HorizonLodData.ChunkLod> dst = new ConcurrentHashMap<>();
            int loaded = HorizonLodData.loadCache(tmp, dst);
            assertEq(1, loaded, "exact chunk count loaded");
            HorizonLodData.ChunkLod restored = dst.get(HorizonLodData.chunkKey(12, -9));
            assertTrue(restored != null && restored.exact && restored.res == 8, "8x8 micro-voxel chunk metadata restored");
            assertEq(70, restored.visualY(0, 0), "water visualY restored");
            assertEq(65, restored.visualY(1, 0), "land visualY restored");
            assertEq(15, HorizonLodData.unpackBlockLight(restored.flags[3]), "blockLight restored");
            assertEq(7, restored.treeHeight[5], "treeHeight restored");
            assertEq(0x2D5037, restored.treeRgb[5], "treeRgb restored");
            assertTrue(HorizonLodData.hasFlag(restored.flags[5], HorizonLodData.FLAG_CONIFER), "conifer flag restored");
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static void testVoxelStepCliffTreeAndVanillaCutout() {
        ConcurrentHashMap<Long, HorizonLodData.ChunkLod> map = new ConcurrentHashMap<>();
        // 2x2 flat chunks at Y=64 -> zero cliff walls, exactly 16 top quads!
        for (int cz = 0; cz < 2; cz++) {
            for (int cx = 0; cx < 2; cx++) {
                short[] sy = {64, 64, 64, 64};
                short[] wy = {HorizonLodData.NO_WATER, HorizonLodData.NO_WATER, HorizonLodData.NO_WATER, HorizonLodData.NO_WATER};
                int[] rgb = {0x668844, 0x668844, 0x668844, 0x668844};
                byte[] fl = {0, 0, 0, 0};
                map.put(HorizonLodData.chunkKey(cx, cz), new HorizonLodData.ChunkLod(cx, cz, (byte) 2, false, sy, wy, rgb, fl));
            }
        }
        assertEq(16, HorizonLodRegionMesh.estimateQuadCount(map, 0, 0, 0L),
                "flat 2x2 chunks must cull all interior side walls (16 top quads)");
        assertEq(0, HorizonLodRegionMesh.estimateQuadCount(map, 0, 0, -1L),
                "fully vanilla-covered region must emit 0 quads");
        long maskOne = 1L << HorizonLodData.regionBitIndex(0, 0);
        assertEq(12, HorizonLodRegionMesh.estimateQuadCount(map, 0, 0, maskOne),
                "masking 1 flat chunk reduces emitted quads from 16 to 12");

        // Raise cell (0,0) by +5 blocks and add a 3D tree -> must emit stratified cliff walls + canopy quads!
        HorizonLodData.ChunkLod raised = map.get(HorizonLodData.chunkKey(0, 0));
        raised.surfaceY[0] = 69;
        raised.treeHeight[0] = 6;
        raised.treeRgb[0] = 0x3A6B24;
        int raisedQuads = HorizonLodRegionMesh.estimateQuadCount(map, 0, 0, 0L);
        assertTrue(raisedQuads >= 28, "elevated voxel + 3D tree must emit stratified cliff walls & canopy quads (got " + raisedQuads + ")");
    }

    private static void testRiverCarvingAndForestTreePrediction() {
        short[] sy = new short[1];
        short[] wy = {HorizonLodData.NO_WATER};
        int[] rgb = new int[1];
        byte[] fl = new byte[1];
        byte[] th = new byte[1];
        int[] trgb = new int[1];

        // River biome at sea level must carve crisp shallow water, NOT flat grass!
        HorizonLodSampler.fillPredictedCell("river", null, 63, 63, 100, 200, 0, sy, wy, rgb, fl, th, trgb);
        assertTrue(HorizonLodData.hasFlag(fl[0], HorizonLodData.FLAG_WATER), "river at seaLevel must become water");
        assertEq(62, wy[0], "river waterY must sit at seaLevel-1");
        assertTrue(sy[0] < wy[0], "riverbed must be carved below waterY");

        // Taiga biome across a 16x16 grid must spawn spaced conifer trees while keeping true ground Y!
        int treesSpawned = 0;
        int conifers = 0;
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                sy[0] = 74;
                wy[0] = HorizonLodData.NO_WATER;
                fl[0] = 0;
                th[0] = 0;
                trgb[0] = 0;
                HorizonLodSampler.fillPredictedCell("taiga", null, 74, 63, x * 4, z * 4, 0, sy, wy, rgb, fl, th, trgb);
                assertEq(74, sy[0], "ground surfaceY must stay true terrain height (never lumpy canopy noise)");
                if (th[0] > 0) {
                    treesSpawned++;
                    if (HorizonLodData.hasFlag(fl[0], HorizonLodData.FLAG_CONIFER)) conifers++;
                }
            }
        }
        assertTrue(treesSpawned >= 60 && treesSpawned <= 170, "taiga should spawn realistic spaced trees (got " + treesSpawned + "/256)");
        assertEq(treesSpawned, conifers, "every taiga tree must carry FLAG_CONIFER");
    }

    private static void testPredictedBiomePaletteInvariants() {
        int desert = HorizonLodSampler.resolvePredictedBiomeRgb("desert", 70, 63, null);
        int alpineSnow = HorizonLodSampler.resolvePredictedBiomeRgb("plains", 145, 63, null);
        int plains = HorizonLodSampler.resolvePredictedBiomeRgb("plains", 70, 63, null);
        assertTrue(((desert >> 16) & 0xFF) > 180, "desert must be warm sandy tone");
        assertTrue(((alpineSnow >> 16) & 0xFF) > 200 && (alpineSnow & 0xFF) > 200, "high peaks >=136 must transition to snowline");
        assertTrue(((plains >> 8) & 0xFF) > ((plains >> 16) & 0xFF), "plains must be verdant green");
    }

    private static void assertEq(int expected, int actual, String msg) {
        if (expected != actual) {
            throw new AssertionError("Item23HorizonLodRegression failed [" + msg + "]: expected=" + expected + " actual=" + actual);
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("Item23HorizonLodRegression failed: " + msg);
        }
    }
}
