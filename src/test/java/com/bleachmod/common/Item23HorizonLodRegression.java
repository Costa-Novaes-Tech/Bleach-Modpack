package com.bleachmod.common;

import com.bleachmod.client.lod.HorizonLodData;
import com.bleachmod.client.lod.HorizonLodRegionMesh;
import com.bleachmod.client.lod.HorizonLodSampler;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit regression suite for Item 23 — Authorial Bleach Horizon LOD v1.
 * Verifies BLOD1 persistence, BleachPrototype-G2.5 atmospheric/horizon melt math,
 * extended-far projection matrices, 64-bit vanilla cutout masking, and skirt culling.
 */
public final class Item23HorizonLodRegression {
    private Item23HorizonLodRegression() {}

    public static void runAll() throws Exception {
        testRegionBitKeysAndMasking();
        testBleachAtmosphereAndHorizonMelt();
        testExtendedProjectionPreservesFovAndExtendsFar();
        testBlod1PersistenceRoundtrip();
        testSkirtCullingAndVanillaCutout();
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
    }

    private static void testBleachAtmosphereAndHorizonMelt() {
        HorizonLodData.AtmosphereState day = new HorizonLodData.AtmosphereState(6000, 0.0f, 0.0f);
        HorizonLodData.AtmosphereState sunset = new HorizonLodData.AtmosphereState(12500, 0.0f, 0.0f);
        HorizonLodData.AtmosphereState night = new HorizonLodData.AtmosphereState(18000, 0.0f, 0.0f);

        assertTrue(day.night < 0.01f && day.sunset < 0.01f, "noon should be pure day");
        assertTrue(sunset.sunset > 0.85f, "12500 should be strong sunset");
        assertTrue(night.night > 0.95f, "18000 should be full night");
        assertTrue(day.differsMaterially(sunset), "day vs sunset should trigger refresh");
        assertTrue(!day.differsMaterially(new HorizonLodData.AtmosphereState(6040, 0.0f, 0.0f)),
                "small 40-tick delta should not force VBO rebuild");

        // Near vs far horizon melt: at dist == maxLodBlocks, land color must converge closely to sky horizon tint!
        int grass = 0x5D903E;
        int nearCol = HorizonLodData.shadeFace(grass, false, 0, 1, 0, 120.0f, 640.0f, day);
        int farCol = HorizonLodData.shadeFace(grass, false, 0, 1, 0, 635.0f, 640.0f, day);
        int farB = farCol & 0xFF;
        int nearB = nearCol & 0xFF;
        assertTrue(farB > nearB + 40, "far horizon must blend strongly toward sky blue horizon (farB=" + farB + ", nearB=" + nearB + ")");
        int nearA = (nearCol >>> 24) & 0xFF;
        int farA = (farCol >>> 24) & 0xFF;
        assertEq(255, nearA, "near LOD alpha must be opaque 255");
        assertTrue(farA < 25, "far edge LOD alpha must dissolve cleanly into sky (got " + farA + ")");

        // Bright snow must stay below gbuffers_basic.fsh's 0.78 bloom threshold so distant mountains don't glow!
        int snowShaded = HorizonLodData.shadeFace(0xFFFFFF, false, 0, 1, 0, 160.0f, 640.0f, day);
        float luma = (((snowShaded >> 16) & 0xFF) * 0.2126f
                + ((snowShaded >> 8) & 0xFF) * 0.7152f
                + (snowShaded & 0xFF) * 0.0722f) / 255.0f;
        assertTrue(luma <= 0.76f, "distant snow luma must stay <= 0.76 to avoid accidental gbuffers_basic bloom (got " + luma + ")");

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

    private static void testBlod1PersistenceRoundtrip() throws Exception {
        ConcurrentHashMap<Long, HorizonLodData.ChunkLod> src = new ConcurrentHashMap<>();
        short[] sy = new short[16];
        short[] wy = new short[16];
        int[] rgb = new int[16];
        byte[] fl = new byte[16];
        for (int i = 0; i < 16; i++) {
            sy[i] = (short) (64 + i);
            wy[i] = (i % 4 == 0) ? (short) 70 : HorizonLodData.NO_WATER;
            rgb[i] = 0x448833 + i * 7;
            fl[i] = (i % 4 == 0) ? HorizonLodData.FLAG_WATER : 0;
        }
        src.put(HorizonLodData.chunkKey(12, -9), new HorizonLodData.ChunkLod(12, -9, (byte) 4, true, sy, wy, rgb, fl));
        // Non-exact predicted chunk must NOT be written to disk cache
        src.put(HorizonLodData.chunkKey(99, 99), new HorizonLodData.ChunkLod(99, 99, (byte) 2, false,
                new short[4], new short[]{HorizonLodData.NO_WATER, HorizonLodData.NO_WATER, HorizonLodData.NO_WATER, HorizonLodData.NO_WATER},
                new int[4], new byte[4]));

        Path tmp = Files.createTempFile("bleach_lod_test_", ".blod");
        try {
            int saved = HorizonLodData.saveCache(tmp, src);
            assertEq(1, saved, "only exact explored chunks should persist");

            ConcurrentHashMap<Long, HorizonLodData.ChunkLod> dst = new ConcurrentHashMap<>();
            int loaded = HorizonLodData.loadCache(tmp, dst);
            assertEq(1, loaded, "exact chunk count loaded");
            HorizonLodData.ChunkLod restored = dst.get(HorizonLodData.chunkKey(12, -9));
            assertTrue(restored != null && restored.exact && restored.res == 4, "chunk metadata restored");
            assertEq(70, restored.visualY(0, 0), "water visualY restored");
            assertEq(65, restored.visualY(1, 0), "land visualY restored");
            assertEq(0x448833 + 5 * 7, restored.rgb[5], "rgb restored");
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static void testSkirtCullingAndVanillaCutout() {
        ConcurrentHashMap<Long, HorizonLodData.ChunkLod> map = new ConcurrentHashMap<>();
        // Fill 2x2 flat chunks at Y=64 in region (0, 0)
        for (int cz = 0; cz < 2; cz++) {
            for (int cx = 0; cx < 2; cx++) {
                short[] sy = {64, 64, 64, 64};
                short[] wy = {HorizonLodData.NO_WATER, HorizonLodData.NO_WATER, HorizonLodData.NO_WATER, HorizonLodData.NO_WATER};
                int[] rgb = {0x668844, 0x668844, 0x668844, 0x668844};
                byte[] fl = {0, 0, 0, 0};
                map.put(HorizonLodData.chunkKey(cx, cz), new HorizonLodData.ChunkLod(cx, cz, (byte) 2, false, sy, wy, rgb, fl));
            }
        }
        int fullQuads = HorizonLodRegionMesh.estimateQuadCount(map, 0, 0, 0L);
        assertEq(16, fullQuads, "4 smooth 2x2 chunks must emit exactly 16 continuous quads (zero boxy skirts)");
        // Completely covered region (loadedMask == -1L) must emit 0 quads!
        assertEq(0, HorizonLodRegionMesh.estimateQuadCount(map, 0, 0, -1L), "fully vanilla-covered region must emit 0 quads");
        // Masking out 1 of the 4 chunks must reduce quad count cleanly
        long maskOne = 1L << HorizonLodData.regionBitIndex(0, 0);
        int partialQuads = HorizonLodRegionMesh.estimateQuadCount(map, 0, 0, maskOne);
        assertEq(12, partialQuads, "masking 1 chunk reduces emitted quads from 16 to 12");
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
