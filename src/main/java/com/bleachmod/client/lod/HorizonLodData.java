package com.bleachmod.client.lod;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Compact data structures, unified {@code BleachPrototype-G2.5} sun-lit atmospheric mist (Mie forward-scattering
 * + valley height mist), blocklight glow, water Fresnel/glint, and binary cache ({@code BLOD3})
 * for **Bleach Horizon LOD v6 ("Micro-Voxel Atmospheric Mist", Item 23)**.
 *
 * <p>Supports crisp 8x8 (2x2-block micro-voxels!) for near-mid horizon + 4x4 (4x4-block voxels) for outer ring.
 * Pure Java / zero OpenGL dependencies so every math and persistence invariant is unit-testable.
 */
public final class HorizonLodData {
    public static final int REGION_SHIFT = 3; // 8x8 chunks per region (128x128 blocks)
    public static final int REGION_CHUNKS = 1 << REGION_SHIFT;
    public static final int REGION_BLOCKS = REGION_CHUNKS * 16;
    public static final short NO_WATER = Short.MIN_VALUE;

    // Lower 4 bits of flags: surface/feature tags
    public static final byte FLAG_WATER = 1;
    public static final byte FLAG_SNOW = 2;
    public static final byte FLAG_CONIFER = 4; // Pointed spruce/pine conifer tree silhouette
    public static final byte FLAG_SAND = 8;
    // Upper 4 bits of flags: blockLight (0..15) for glowing distant torches, lanterns, villages & lava!

    private static final int FILE_MAGIC = 0x424C4F44; // "BLOD"
    private static final int FILE_VERSION = 3;        // BLOD3: supports 8x8 (2x2-block) micro-voxels + trees + blockLight
    private static final int MAX_PERSISTED_CHUNKS = 24576;

    private HorizonLodData() {}

    public static byte packFlags(int featureBits, int blockLight) {
        int bl = Math.max(0, Math.min(15, blockLight));
        return (byte) ((featureBits & 0x0F) | (bl << 4));
    }

    public static int unpackBlockLight(byte flags) {
        return (flags >>> 4) & 0x0F;
    }

    public static boolean hasFlag(byte flags, byte bit) {
        return (flags & bit) != 0;
    }

    public static long chunkKey(int cx, int cz) {
        return (((long) cx) << 32) | (cz & 0xFFFFFFFFL);
    }

    public static int chunkX(long key) {
        return (int) (key >> 32);
    }

    public static int chunkZ(long key) {
        return (int) key;
    }

    public static long regionKey(int rx, int rz) {
        return (((long) rx) << 32) | (rz & 0xFFFFFFFFL);
    }

    public static int regionX(long key) {
        return (int) (key >> 32);
    }

    public static int regionZ(long key) {
        return (int) key;
    }

    public static int chunkToRegion(int c) {
        return c >> REGION_SHIFT;
    }

    public static int regionBitIndex(int localCx, int localCz) {
        return (localCz << REGION_SHIFT) | localCx;
    }

    /**
     * Compact per-chunk LOD summary.
     * Resolution is 8 (8x8 = 2x2-block micro-voxels for Tier-1 & near Tier-2 up to 14c)
     * or 4 (4x4 = 4x4-block voxels for outer ring 14c..24c).
     */
    public static final class ChunkLod {
        public final int cx;
        public final int cz;
        public final byte res; // 8, 4, 2, or 1
        public final boolean exact;
        public final short[] surfaceY;
        public final short[] waterY;
        public final int[] rgb;
        public final byte[] flags;
        public final byte[] treeHeight;
        public final int[] treeRgb;

        public ChunkLod(int cx, int cz, byte res, boolean exact,
                        short[] surfaceY, short[] waterY, int[] rgb, byte[] flags) {
            this(cx, cz, res, exact, surfaceY, waterY, rgb, flags, new byte[res * res], new int[res * res]);
        }

        public ChunkLod(int cx, int cz, byte res, boolean exact,
                        short[] surfaceY, short[] waterY, int[] rgb, byte[] flags,
                        byte[] treeHeight, int[] treeRgb) {
            this.cx = cx;
            this.cz = cz;
            this.res = res;
            this.exact = exact;
            this.surfaceY = surfaceY;
            this.waterY = waterY;
            this.rgb = rgb;
            this.flags = flags;
            int n = res * res;
            this.treeHeight = (treeHeight != null && treeHeight.length == n) ? treeHeight : new byte[n];
            this.treeRgb = (treeRgb != null && treeRgb.length == n) ? treeRgb : new int[n];
        }

        public int cellCount() {
            return res * res;
        }

        public int visualY(int gx, int gz) {
            int sx = Math.max(0, Math.min(res - 1, gx));
            int sz = Math.max(0, Math.min(res - 1, gz));
            int idx = sz * res + sx;
            short wy = waterY[idx];
            short sy = surfaceY[idx];
            return (wy != NO_WATER && wy > sy) ? wy : sy;
        }

        public boolean isWaterAt(int gx, int gz) {
            int sx = Math.max(0, Math.min(res - 1, gx));
            int sz = Math.max(0, Math.min(res - 1, gz));
            int idx = sz * res + sx;
            short wy = waterY[idx];
            return wy != NO_WATER && wy > surfaceY[idx];
        }
    }

    /**
     * Precomputed atmospheric state synchronized 1:1 with {@code BleachPrototype-G2.5}
     * ({@code lib/bleach_time.glsl}, {@code gbuffers_terrain.fsh}, {@code gbuffers_water.fsh}, {@code composite.fsh})
     * including sun-lit Mie forward-scattering color through distant mist!
     */
    public static final class AtmosphereState {
        public final int worldTime;
        public final float rain;
        public final float heat;
        public final boolean shadersActive;
        public final float sunset;
        public final float night;
        public final float lightX, lightY, lightZ;
        public final float skyR, skyG, skyB;
        public final float dirR, dirG, dirB;
        public final float fogR, fogG, fogB;
        public final float horizonR, horizonG, horizonB;
        public final float scatterR, scatterG, scatterB;
        public final float waterReflR, waterReflG, waterReflB;
        public final float specR, specG, specB;
        public final float fogDensity;

        public AtmosphereState(int worldTime, float rainStrength, float heatFactor) {
            this(worldTime, rainStrength, heatFactor, true, 0.58f, 0.79f, 0.98f);
        }

        public AtmosphereState(int worldTime, float rainStrength, float heatFactor,
                               boolean shadersActive, float liveFogR, float liveFogG, float liveFogB) {
            int wt = Math.floorMod(worldTime, 24000);
            this.worldTime = wt;
            this.rain = clamp01(rainStrength);
            this.heat = clamp01(heatFactor);
            this.shadersActive = shadersActive;
            this.sunset = bleachSunsetFactor(wt);
            this.night = bleachNightFactor(wt);

            float angle = ((wt / 24000.0f) - 0.25f) * (float) (Math.PI * 2.0);
            float sx = (float) -Math.sin(angle);
            float sy = (float) Math.cos(angle);
            float sz = 0.24f;
            if (night > 0.5f) {
                sx = -sx;
                sy = -sy;
            }
            float invLen = 1.0f / (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
            this.lightX = sx * invLen;
            this.lightY = Math.max(0.18f, sy * invLen);
            this.lightZ = sz * invLen;

            float effSunset = shadersActive ? sunset : sunset * 0.30f;
            float sR = mix(mix(0.95f, 1.16f, effSunset), 0.56f, night);
            float sG = mix(mix(0.99f, 0.80f, effSunset), 0.72f, night);
            float sB = mix(mix(1.06f, 0.72f, effSunset), 1.12f, night);
            this.skyR = mix(sR, 0.68f, rain * 0.58f);
            this.skyG = mix(sG, 0.76f, rain * 0.58f);
            this.skyB = mix(sB, 0.92f, rain * 0.58f);

            float dR = mix(mix(1.12f, 1.36f, effSunset), 0.72f, night);
            float dG = mix(mix(1.06f, 0.76f, effSunset), 0.86f, night);
            float dB = mix(mix(0.96f, 0.42f, effSunset), 1.24f, night);
            this.dirR = mix(dR, 0.78f, rain * 0.72f);
            this.dirG = mix(dG, 0.84f, rain * 0.72f);
            this.dirB = mix(dB, 0.94f, rain * 0.72f);

            // Sun/Moon Mie forward-scattering light color streaming through distant mist (matches composite.fsh!)
            float scR = mix(mix(0.96f, 0.98f, sunset), 0.34f, night);
            float scG = mix(mix(0.92f, 0.60f, sunset), 0.48f, night);
            float scB = mix(mix(0.84f, 0.38f, sunset), 0.78f, night);
            this.scatterR = mix(scR, 0.24f, rain * 0.75f);
            this.scatterG = mix(scG, 0.29f, rain * 0.75f);
            this.scatterB = mix(scB, 0.38f, rain * 0.75f);

            this.specR = mix(mix(1.00f, 1.00f, sunset), 0.76f, night);
            this.specG = mix(mix(0.94f, 0.62f, sunset), 0.88f, night);
            this.specB = mix(mix(0.76f, 0.26f, sunset), 1.00f, night);

            if (shadersActive) {
                float fR = mix(mix(0.64f, 0.92f, sunset), 0.08f, night);
                float fG = mix(mix(0.80f, 0.48f, sunset), 0.13f, night);
                float fB = mix(mix(0.98f, 0.34f, sunset), 0.24f, night);
                fR = mix(fR, 0.14f, rain * 0.68f);
                fG = mix(fG, 0.19f, rain * 0.68f);
                fB = mix(fB, 0.28f, rain * 0.68f);
                if (heat > 0.005f) {
                    fR = mix(fR, 0.13f, heat * 0.62f);
                    fG = mix(fG, 0.042f, heat * 0.62f);
                    fB = mix(fB, 0.014f, heat * 0.62f);
                }
                this.fogR = fR;
                this.fogG = fG;
                this.fogB = fB;

                float hR = mix(mix(0.58f, 0.84f, sunset), 0.068f, night);
                float hG = mix(mix(0.79f, 0.46f, sunset), 0.118f, night);
                float hB = mix(mix(0.98f, 0.34f, sunset), 0.215f, night);
                float rainDim = 1.0f - night * 0.65f;
                hR = mix(hR, 0.20f * rainDim, rain * 0.78f);
                hG = mix(hG, 0.24f * rainDim, rain * 0.78f);
                hB = mix(hB, 0.32f * rainDim, rain * 0.78f);
                if (heat > 0.005f) {
                    hR = mix(hR, 0.175f, heat * 0.62f);
                    hG = mix(hG, 0.052f, heat * 0.62f);
                    hB = mix(hB, 0.014f, heat * 0.62f);
                }
                this.horizonR = hR;
                this.horizonG = hG;
                this.horizonB = hB;
            } else {
                this.fogR = clamp01(liveFogR);
                this.fogG = clamp01(liveFogG);
                this.fogB = clamp01(liveFogB);
                this.horizonR = this.fogR;
                this.horizonG = this.fogG;
                this.horizonB = this.fogB;
            }

            // Calibrated to match gbuffers_water.fsh blended appearance over ocean floor
            float wR = shadersActive ? mix(mix(0.32f, 0.56f, sunset), 0.08f, night) : mix(0.28f, this.horizonR, 0.55f);
            float wG = shadersActive ? mix(mix(0.56f, 0.44f, sunset), 0.16f, night) : mix(0.42f, this.horizonG, 0.55f);
            float wB = shadersActive ? mix(mix(0.84f, 0.52f, sunset), 0.30f, night) : mix(0.66f, this.horizonB, 0.55f);
            wR = mix(wR, 0.16f, rain * 0.55f);
            wG = mix(wG, 0.22f, rain * 0.55f);
            wB = mix(wB, 0.32f, rain * 0.55f);
            if (heat > 0.005f) {
                wR = mix(wR, 0.86f, heat * 0.85f);
                wG = mix(wG, 0.34f, heat * 0.85f);
                wB = mix(wB, 0.10f, heat * 0.85f);
            }
            this.waterReflR = wR;
            this.waterReflG = wG;
            this.waterReflB = wB;

            // Richer cinematic aerial perspective mist so distant low-detail voxels soften into painterly layers!
            this.fogDensity = 0.0046f + 0.0020f * night + 0.0018f * sunset + 0.0042f * rain + 0.0018f * heat;
        }

        public boolean differsMaterially(AtmosphereState other) {
            if (other == null || this.shadersActive != other.shadersActive) return true;
            int dt = Math.abs(this.worldTime - other.worldTime);
            if (dt > 12000) dt = 24000 - dt;
            return dt >= 120
                    || Math.abs(this.rain - other.rain) >= 0.08f
                    || Math.abs(this.heat - other.heat) >= 0.08f
                    || Math.abs(this.horizonR - other.horizonR) >= 0.05f
                    || Math.abs(this.horizonB - other.horizonB) >= 0.05f;
        }
    }

    /** Legacy convenience overload (kept for compatibility with tests). */
    public static int shadeFace(int baseRgb, boolean isWater,
                                float nx, float ny, float nz,
                                float distBlocks, float maxLodBlocks,
                                AtmosphereState atm) {
        return shadeVoxelFace(baseRgb, isWater, 0, 1.0f, 70.0f, nx, ny, nz,
                distBlocks, -12.0f, 0.0f, distBlocks, 0.0f, maxLodBlocks, atm);
    }

    /** Legacy convenience overload (kept for compatibility with tests). */
    public static int shadeFace(int baseRgb, boolean isWater,
                                float nx, float ny, float nz,
                                float distBlocks, float vanillaEdgeBlocks, float maxLodBlocks,
                                AtmosphereState atm) {
        return shadeVoxelFace(baseRgb, isWater, 0, 1.0f, 70.0f, nx, ny, nz,
                distBlocks, -12.0f, 0.0f, distBlocks, vanillaEdgeBlocks, maxLodBlocks, atm);
    }

    /** Legacy convenience overload without worldY (defaults to Y=70). */
    public static int shadeVoxelFace(int baseRgb, boolean isWater, int blockLight, float ao,
                                     float nx, float ny, float nz,
                                     float camToVertX, float camToVertY, float camToVertZ,
                                     float distBlocks, float vanillaEdgeBlocks, float maxLodBlocks,
                                     AtmosphereState atm) {
        return shadeVoxelFace(baseRgb, isWater, blockLight, ao, 70.0f, nx, ny, nz,
                camToVertX, camToVertY, camToVertZ, distBlocks, vanillaEdgeBlocks, maxLodBlocks, atm);
    }

    /**
     * Shades a crisp minimized voxel face with unified {@code BleachPrototype-G2.5} lighting,
     * **sun-lit Mie forward-scattering mist** (light streaming realistically through distant fog),
     * **valley/river height mist**, distant silhouette softening, water Fresnel/glint, and glowing blocklight.
     */
    public static int shadeVoxelFace(int baseRgb, boolean isWater, int blockLight, float ao, float worldY,
                                     float nx, float ny, float nz,
                                     float camToVertX, float camToVertY, float camToVertZ,
                                     float distBlocks, float vanillaEdgeBlocks, float maxLodBlocks,
                                     AtmosphereState atm) {
        float r = ((baseRgb >> 16) & 0xFF) / 255.0f;
        float g = ((baseRgb >> 8) & 0xFF) / 255.0f;
        float b = (baseRgb & 0xFF) / 255.0f;

        // Compute normalized ray from camera to vertex (for Mie scattering & water Fresnel)
        float vLen = (float) Math.sqrt(camToVertX * camToVertX + camToVertY * camToVertY + camToVertZ * camToVertZ);
        float invV = vLen > 1e-4f ? (1.0f / vLen) : 1.0f;
        float rayX = camToVertX * invV;
        float rayY = camToVertY * invV;
        float rayZ = camToVertZ * invV;

        // Soften harsh dark facet contrast progressively as distance mist rises -> velvety painterly ridges!
        float distNorm = clamp01(distBlocks / Math.max(maxLodBlocks, 128.0f));
        float softFacet = smoothstep(0.28f, 0.85f, distNorm);

        float dayLight = mix(atm.shadersActive ? 0.84f : 0.76f, 0.20f, atm.night);
        dayLight = mix(dayLight, 0.70f, atm.sunset * 0.42f);
        dayLight = mix(dayLight, dayLight * 0.76f, atm.rain);

        float axisShade;
        if (ny > 0.5f) {
            axisShade = 1.00f;
        } else if (ny < -0.5f) {
            axisShade = 0.62f;
        } else if (Math.abs(nx) > 0.5f) {
            axisShade = mix(0.86f, 0.94f, softFacet);
        } else {
            axisShade = mix(0.78f, 0.92f, softFacet);
        }

        float ndl = clamp01(nx * atm.lightX + ny * atm.lightY + nz * atm.lightZ);
        float upFace = clamp01(ny);
        float directFactor = smoothstep(0.0f, 0.24f, ndl);

        float shadowDark = mix(0.60f, 0.54f, atm.night);
        shadowDark = mix(shadowDark, 0.76f, atm.rain);
        float fillScale = mix(shadowDark, shadowDark + 0.13f, upFace);
        float dirScale = (0.40f + 0.20f * atm.sunset + 0.12f * atm.night) * directFactor;

        float effAo = mix(clamp01(ao), 1.0f, softFacet * 0.65f);
        float shade = axisShade * effAo;
        float multR = (atm.skyR * fillScale + atm.dirR * dirScale) * dayLight * shade;
        float multG = (atm.skyG * fillScale + atm.dirG * dirScale) * dayLight * shade;
        float multB = (atm.skyB * fillScale + atm.dirB * dirScale) * dayLight * shade;

        float cr = r * multR;
        float cg = g * multG;
        float cb = b * multB;

        float bl = clamp01(blockLight / 15.0f);

        if (isWater) {
            float vx = -rayX;
            float vy = -rayY;
            float vz = -rayZ;
            float ndv = clamp01(nx * vx + ny * vy + nz * vz);
            float oneMinusNdv = 1.0f - ndv;
            float fresnel = clamp01(0.08f + 0.86f * (oneMinusNdv * oneMinusNdv * oneMinusNdv * (float) Math.sqrt(oneMinusNdv)));
            float reflMix = clamp01(fresnel * (0.46f + 0.44f * (1.0f - atm.night * 0.22f)));

            cr = mix(cr * 0.44f, atm.waterReflR, reflMix);
            cg = mix(cg * 0.54f, atm.waterReflG, reflMix);
            cb = mix(cb * 0.62f, atm.waterReflB, reflMix);

            float hx = atm.lightX + vx;
            float hy = atm.lightY + vy;
            float hz = atm.lightZ + vz;
            float hLen = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
            if (hLen > 1e-4f) {
                float ndh = clamp01((nx * hx + ny * hy + nz * hz) / hLen);
                float spec = (float) Math.pow(ndh, 42.0) * (1.0f - atm.rain * 0.82f) * (0.48f + 0.42f * atm.sunset);
                cr += atm.specR * spec * 0.45f;
                cg += atm.specG * spec * 0.45f;
                cb += atm.specB * spec * 0.45f;
            }
        } else if (atm.heat > 0.005f) {
            cr *= mix(1.0f, 1.24f, atm.heat * 0.52f);
            cg *= mix(1.0f, 0.86f, atm.heat * 0.52f);
            cb *= mix(1.0f, 0.58f, atm.heat * 0.52f);
        }

        // Distant blocklight glow (torches, lanterns, lit villages & lava)
        if (bl > 0.05f) {
            float warmFactor = (float) Math.pow(bl, 1.35);
            float nightBoost = 0.45f + 0.75f * atm.night + 0.42f * atm.sunset;
            float glowStr = warmFactor * nightBoost;
            cr = Math.max(cr, r * 0.42f) + 0.88f * glowStr * (0.38f + 0.62f * bl);
            cg = Math.max(cg, g * 0.34f) + 0.54f * glowStr * (0.32f + 0.58f * bl);
            cb = Math.max(cb, b * 0.22f) + 0.20f * glowStr * (0.24f + 0.42f * bl);
        }

        // === CINEMATIC SUN-LIT AERIAL MIST + VALLEY HEIGHT FOG (Masks coarse distant LOD organically!) ===
        float sunAlign = clamp01(rayX * atm.lightX + rayY * atm.lightY + rayZ * atm.lightZ);
        float mieWide = sunAlign * sunAlign * sunAlign * 0.44f;
        float mieCore = (float) Math.pow(sunAlign, 9.0) * 0.56f;
        float mie = (mieWide + mieCore) * (1.0f - atm.rain * 0.76f) * (1.0f - atm.heat * 0.80f);

        // Mist color warms toward luminous golden sunlight looking toward the sun, stays cool azure/lavender away!
        float mistTintWeight = mie * mix(0.46f, 0.76f, atm.sunset) * (1.0f - atm.night * 0.42f);
        float mistR = mix(atm.fogR, atm.scatterR, mistTintWeight);
        float mistG = mix(atm.fogG, atm.scatterG, mistTintWeight);
        float mistB = mix(atm.fogB, atm.scatterB, mistTintWeight);

        // Soft height mist hugging valleys, rivers & coasts (Y <= 84) while letting taller peaks poke through!
        float valleyFactor = 1.0f - smoothstep(62.0f, 94.0f, worldY);
        float mistStart = Math.max(36.0f, vanillaEdgeBlocks > 32.0f ? (vanillaEdgeBlocks * 0.70f) : 52.0f);
        float hazeDist = Math.max(distBlocks - mistStart, 0.0f);
        float density = atm.fogDensity * (1.0f + valleyFactor * 0.48f);
        float aerial = 1.0f - (float) Math.exp(-hazeDist * density);
        // Stronger atmospheric veil on distant LOD (up to 0.82) so coarse shapes melt into atmospheric layers!
        aerial = clamp01(aerial * (0.84f - 0.08f * atm.heat));

        // Emissive night lights softly pierce through the mist like distant village lanterns
        float lightPierce = bl > 0.65f ? (1.0f - 0.58f * bl * (0.35f + 0.65f * atm.night)) : 1.0f;
        float effAerial = aerial * lightPierce;
        cr = mix(cr, mistR, effAerial);
        cg = mix(cg, mistG, effAerial);
        cb = mix(cb, mistB, effAerial);

        // Gentle atmospheric desaturation in thick mist so distant green/blue doesn't look neon or flat
        float midLuma = cr * 0.2126f + cg * 0.7152f + cb * 0.0722f;
        float desat = effAerial * 0.22f * (1.0f - bl * 0.8f);
        cr = mix(cr, midLuma, desat);
        cg = mix(cg, midLuma, desat);
        cb = mix(cb, midLuma, desat);

        // Seamless far-edge dissolve into exact sun-lit sky horizon color (starts earlier at 52% -> zero hard outer edge!)
        float fadeStart = maxLodBlocks * 0.52f;
        float fadeEnd = maxLodBlocks * 0.94f;
        float horizonMelt = smoothstep(fadeStart, fadeEnd, distBlocks);
        float horR = mix(atm.horizonR, atm.scatterR, mistTintWeight * 0.55f);
        float horG = mix(atm.horizonG, atm.scatterG, mistTintWeight * 0.55f);
        float horB = mix(atm.horizonB, atm.scatterB, mistTintWeight * 0.55f);
        cr = mix(cr, horR, horizonMelt * lightPierce);
        cg = mix(cg, horG, horizonMelt * lightPierce);
        cb = mix(cb, horB, horizonMelt * lightPierce);

        // Keep unlit terrain/snow below gbuffers_basic.fsh's 0.78 bloom threshold (sunlit mist still looks luminous without artifacts!)
        if (!isWater && blockLight < 10) {
            float luma = cr * 0.2126f + cg * 0.7152f + cb * 0.0722f;
            if (luma > 0.75f) {
                float cap = 0.75f / luma;
                cr *= cap;
                cg *= cap;
                cb *= cap;
            }
        }

        // Smooth far-edge circular alpha dissolve into misty sky (starts at 58% -> zero visible geometric cutoff even in flight!)
        float alphaFade = 1.0f - smoothstep(maxLodBlocks * 0.58f, maxLodBlocks * 0.95f, distBlocks);
        int ia = (int) (clamp01(alphaFade) * 255.0f + 0.5f);
        int ir = (int) (clamp01(cr) * 255.0f + 0.5f);
        int ig = (int) (clamp01(cg) * 255.0f + 0.5f);
        int ib = (int) (clamp01(cb) * 255.0f + 0.5f);
        return (ia << 24) | (ir << 16) | (ig << 8) | ib;
    }

    /**
     * Builds an extended-far perspective projection matrix (column-major 16 floats) by preserving
     * exact FOV & aspect scale {@code m00, m11} from Minecraft's active projection matrix.
     */
    public static void buildExtendedProjection(float m00, float m11, float near, float far, float[] out16) {
        for (int i = 0; i < 16; i++) out16[i] = 0.0f;
        float depth = Math.max(far - near, 1.0f);
        out16[0] = m00;
        out16[5] = m11;
        out16[10] = -(far + near) / depth;
        out16[11] = -1.0f;
        out16[14] = -(2.0f * far * near) / depth;
    }

    /** Persists all exact (explored) chunks to a compact binary cache file ({@code BLOD3}). */
    public static int saveCache(Path file, Map<Long, ChunkLod> chunks) throws IOException {
        if (file == null || chunks == null || chunks.isEmpty()) return 0;
        Files.createDirectories(file.getParent());
        int count = 0;
        for (ChunkLod c : chunks.values()) {
            if (c.exact) {
                count++;
                if (count >= MAX_PERSISTED_CHUNKS) break;
            }
        }
        if (count == 0) return 0;

        Path tmp = file.resolveSibling(file.getFileName().toString() + ".tmp");
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp), 16384))) {
            out.writeInt(FILE_MAGIC);
            out.writeInt(FILE_VERSION);
            out.writeInt(count);
            int written = 0;
            for (ChunkLod c : chunks.values()) {
                if (!c.exact) continue;
                out.writeInt(c.cx);
                out.writeInt(c.cz);
                out.writeByte(c.res);
                int n = c.cellCount();
                for (int i = 0; i < n; i++) {
                    out.writeShort(c.surfaceY[i]);
                    out.writeShort(c.waterY[i]);
                    out.writeInt(c.rgb[i]);
                    out.writeByte(c.flags[i]);
                    out.writeByte(c.treeHeight[i]);
                    if (c.treeHeight[i] > 0) {
                        out.writeInt(c.treeRgb[i]);
                    }
                }
                written++;
                if (written >= count) break;
            }
        }
        Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        return count;
    }

    /** Loads previously cached exact chunks from a {@code BLOD3} binary file. */
    public static int loadCache(Path file, ConcurrentHashMap<Long, ChunkLod> target) throws IOException {
        if (file == null || !Files.isRegularFile(file)) return 0;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file), 16384))) {
            int magic = in.readInt();
            int version = in.readInt();
            if (magic != FILE_MAGIC || version != FILE_VERSION) {
                return 0;
            }
            int count = Math.min(Math.max(in.readInt(), 0), MAX_PERSISTED_CHUNKS);
            int loaded = 0;
            for (int i = 0; i < count; i++) {
                int cx = in.readInt();
                int cz = in.readInt();
                byte res = in.readByte();
                if (res != 1 && res != 2 && res != 4 && res != 8) return loaded;
                int n = res * res;
                short[] sy = new short[n];
                short[] wy = new short[n];
                int[] rgb = new int[n];
                byte[] fl = new byte[n];
                byte[] th = new byte[n];
                int[] trgb = new int[n];
                for (int j = 0; j < n; j++) {
                    sy[j] = in.readShort();
                    wy[j] = in.readShort();
                    rgb[j] = in.readInt();
                    fl[j] = in.readByte();
                    th[j] = in.readByte();
                    if (th[j] > 0) {
                        trgb[j] = in.readInt();
                    }
                }
                target.put(chunkKey(cx, cz), new ChunkLod(cx, cz, res, true, sy, wy, rgb, fl, th, trgb));
                loaded++;
            }
            return loaded;
        }
    }

    public static float bleachSunsetFactor(int wt) {
        float t = (float) wt;
        float dusk = smoothstep(11100.0f, 12450.0f, t) * (1.0f - smoothstep(12950.0f, 13950.0f, t));
        float dawn = smoothstep(22400.0f, 23350.0f, t) + (1.0f - smoothstep(100.0f, 950.0f, t)) * (t <= 1200.0f ? 1.0f : 0.0f);
        return clamp01(dusk + dawn * 0.78f);
    }

    public static float bleachNightFactor(int wt) {
        float t = (float) wt;
        return smoothstep(12750.0f, 14100.0f, t) * (1.0f - smoothstep(22000.0f, 23400.0f, t));
    }

    /** Exact Java mirror of {@code bleachHeatFactor(vec3 fCol, int wt)} in {@code lib/bleach_time.glsl}. */
    public static float bleachHeatFactor(float fR, float fG, float fB, int wt) {
        float night = bleachNightFactor(Math.floorMod(wt, 24000));
        float nightHeat = smoothstep(0.03f, 0.14f, fR - fB) * night;
        float dayHeat = smoothstep(0.24f, 0.42f, fR - fB) * smoothstep(0.36f, 0.14f, fB) * (1.0f - night);
        return clamp01(Math.max(nightHeat, dayHeat));
    }

    public static float smoothstep(float edge0, float edge1, float x) {
        float t = clamp01((x - edge0) / Math.max(edge1 - edge0, 1e-5f));
        return t * t * (3.0f - 2.0f * t);
    }

    public static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static float clamp01(float v) {
        return v < 0.0f ? 0.0f : Math.min(v, 1.0f);
    }

    public static int applyMicroVariation(int rgb, int wx, int wz) {
        int h = (wx * 73428767) ^ (wz * 912931);
        h = (h ^ (h >>> 13)) * 1274126177;
        float delta = (((h >>> 24) & 0xFF) / 255.0f - 0.5f) * 0.07f;
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        float s = 1.0f + delta;
        int nr = Math.max(0, Math.min(255, Math.round(r * s)));
        int ng = Math.max(0, Math.min(255, Math.round(g * s)));
        int nb = Math.max(0, Math.min(255, Math.round(b * s)));
        return (nr << 16) | (ng << 8) | nb;
    }
}
