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
 * Compact data structures, BleachPrototype-G2.5 / Vanilla atmospheric lighting math, and binary cache (BLOD1)
 * for the authorial Bleach Horizon LOD v2 prototype (Item 23).
 *
 * <p>Pure Java / zero OpenGL dependencies so every math and persistence invariant is unit-testable.
 */
public final class HorizonLodData {
    public static final int REGION_SHIFT = 3; // 8x8 chunks per region (128x128 blocks)
    public static final int REGION_CHUNKS = 1 << REGION_SHIFT;
    public static final int REGION_BLOCKS = REGION_CHUNKS * 16;
    public static final short NO_WATER = Short.MIN_VALUE;

    public static final byte FLAG_WATER = 1;
    public static final byte FLAG_SNOW = 2;
    public static final byte FLAG_FOLIAGE = 4;
    public static final byte FLAG_SAND = 8;

    private static final int FILE_MAGIC = 0x424C4F44; // "BLOD"
    private static final int FILE_VERSION = 1;
    private static final int MAX_PERSISTED_CHUNKS = 32768;

    private HorizonLodData() {}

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
     * Resolution is 4 (4x4 Tier-1 exact), 2 (2x2 mid Tier-2), or 1 (1x1 far Tier-2).
     */
    public static final class ChunkLod {
        public final int cx;
        public final int cz;
        public final byte res; // 1, 2, or 4
        public final boolean exact;
        public final short[] surfaceY;
        public final short[] waterY;
        public final int[] rgb;
        public final byte[] flags;

        public ChunkLod(int cx, int cz, byte res, boolean exact,
                        short[] surfaceY, short[] waterY, int[] rgb, byte[] flags) {
            this.cx = cx;
            this.cz = cz;
            this.res = res;
            this.exact = exact;
            this.surfaceY = surfaceY;
            this.waterY = waterY;
            this.rgb = rgb;
            this.flags = flags;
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
     * Precomputed atmospheric state synchronized with BleachPrototype-G2.5 (when Oculus shaders are active)
     * or live Minecraft fog/sky colors (when running pure Embeddium/Vanilla without shaders).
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
        public final float waterReflR, waterReflG, waterReflB;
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

            // Ambient sky tint (lib/bleach_time.glsl)
            float sR = mix(mix(0.94f, 1.10f, sunset), 0.54f, night);
            float sG = mix(mix(0.98f, 0.80f, sunset), 0.70f, night);
            float sB = mix(mix(1.04f, 0.72f, sunset), 1.08f, night);
            this.skyR = mix(sR, 0.68f, rain * 0.58f);
            this.skyG = mix(sG, 0.76f, rain * 0.58f);
            this.skyB = mix(sB, 0.92f, rain * 0.58f);

            // Direct sun/moon light color (lib/bleach_time.glsl)
            float dR = mix(mix(1.06f, 1.24f, sunset), 0.68f, night);
            float dG = mix(mix(1.02f, 0.78f, sunset), 0.82f, night);
            float dB = mix(mix(0.94f, 0.46f, sunset), 1.16f, night);
            this.dirR = mix(dR, 0.78f, rain * 0.72f);
            this.dirG = mix(dG, 0.84f, rain * 0.72f);
            this.dirB = mix(dB, 0.94f, rain * 0.72f);

            if (shadersActive) {
                // Exact BleachPrototype-G2.5 fog & sky horizon colors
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
                // Pure Vanilla/Embeddium mode: match Minecraft's live sky fog seamlessly!
                this.fogR = clamp01(liveFogR);
                this.fogG = clamp01(liveFogG);
                this.fogB = clamp01(liveFogB);
                this.horizonR = this.fogR;
                this.horizonG = this.fogG;
                this.horizonB = this.fogB;
            }

            // Water sky reflection (calibrated to match gbuffers_water.fsh at mid-view angles including Sunset lavender-amber)
            float wR = shadersActive ? mix(mix(0.32f, 0.64f, sunset), 0.07f, night) : mix(0.28f, this.horizonR, 0.55f);
            float wG = shadersActive ? mix(mix(0.54f, 0.44f, sunset), 0.13f, night) : mix(0.42f, this.horizonG, 0.55f);
            float wB = shadersActive ? mix(mix(0.84f, 0.52f, sunset), 0.28f, night) : mix(0.66f, this.horizonB, 0.55f);
            wR = mix(wR, 0.16f, rain * 0.55f);
            wG = mix(wG, 0.22f, rain * 0.55f);
            wB = mix(wB, 0.32f, rain * 0.55f);
            if (heat > 0.005f) {
                wR = mix(wR, 0.80f, heat * 0.80f);
                wG = mix(wG, 0.32f, heat * 0.80f);
                wB = mix(wB, 0.10f, heat * 0.80f);
            }
            this.waterReflR = wR;
            this.waterReflG = wG;
            this.waterReflB = wB;

            this.fogDensity = 0.00210f + 0.00120f * night + 0.00090f * sunset + 0.00280f * rain + 0.00120f * heat;
        }

        public boolean differsMaterially(AtmosphereState other) {
            if (other == null || this.shadersActive != other.shadersActive) return true;
            int dt = Math.abs(this.worldTime - other.worldTime);
            if (dt > 12000) dt = 24000 - dt;
            return dt >= 160
                    || Math.abs(this.rain - other.rain) >= 0.08f
                    || Math.abs(this.heat - other.heat) >= 0.08f
                    || Math.abs(this.horizonR - other.horizonR) >= 0.05f
                    || Math.abs(this.horizonB - other.horizonB) >= 0.05f;
        }
    }

    /**
     * Shades a vertex/face with normalized Bleach G3-Proto (or Vanilla) directional lighting,
     * water sky reflection, gentle aerial perspective, and seamless far-horizon melt.
     */
    public static int shadeFace(int baseRgb, boolean isWater,
                                float nx, float ny, float nz,
                                float distBlocks, float maxLodBlocks,
                                AtmosphereState atm) {
        return shadeFace(baseRgb, isWater, nx, ny, nz, distBlocks, 0.0f, maxLodBlocks, atm);
    }

    /**
     * Shades a vertex/face with normalized Bleach G3-Proto (or Vanilla) directional lighting,
     * water sky reflection, gentle aerial perspective, soft near-water fade (preventing translucent
     * double-darkening over vanilla ocean edges), and seamless far-horizon alpha dissolve.
     */
    public static int shadeFace(int baseRgb, boolean isWater,
                                float nx, float ny, float nz,
                                float distBlocks, float vanillaEdgeBlocks, float maxLodBlocks,
                                AtmosphereState atm) {
        float r = ((baseRgb >> 16) & 0xFF) / 255.0f;
        float g = ((baseRgb >> 8) & 0xFF) / 255.0f;
        float b = (baseRgb & 0xFF) / 255.0f;

        // Normalized daylight curve so distant LOD brightness matches foreground terrain (never brighter!)
        float dayLight = mix(0.92f, 0.22f, atm.night);
        dayLight = mix(dayLight, 0.72f, atm.sunset * 0.45f);
        dayLight = mix(dayLight, dayLight * 0.74f, atm.rain);

        float ndl = clamp01(nx * atm.lightX + ny * atm.lightY + nz * atm.lightZ);
        float upFace = clamp01(ny);
        float directFactor = smoothstep(0.0f, 0.35f, ndl);

        float shadowDark = mix(0.50f, 0.46f, atm.night);
        shadowDark = mix(shadowDark, 0.66f, atm.rain);
        float fillScale = mix(shadowDark, shadowDark + 0.10f, upFace);
        float dirScale = (0.36f + 0.16f * atm.sunset + 0.12f * atm.night) * directFactor;

        float multR = (atm.skyR * fillScale + atm.dirR * dirScale) * dayLight;
        float multG = (atm.skyG * fillScale + atm.dirG * dirScale) * dayLight;
        float multB = (atm.skyB * fillScale + atm.dirB * dirScale) * dayLight;

        float cr = r * multR;
        float cg = g * multG;
        float cb = b * multB;

        if (isWater) {
            float fresnel = 0.28f + 0.42f * clamp01(distBlocks / Math.max(maxLodBlocks, 128.0f));
            cr = mix(cr * 0.78f, atm.waterReflR, fresnel);
            cg = mix(cg * 0.86f, atm.waterReflG, fresnel);
            cb = mix(cb * 0.94f, atm.waterReflB, fresnel);
        } else if (atm.heat > 0.005f) {
            cr *= mix(1.0f, 1.22f, atm.heat * 0.50f);
            cg *= mix(1.0f, 0.86f, atm.heat * 0.50f);
            cb *= mix(1.0f, 0.58f, atm.heat * 0.50f);
        }

        // Smooth exponential aerial perspective
        float hazeDist = Math.max(distBlocks - 64.0f, 0.0f);
        float aerial = 1.0f - (float) Math.exp(-hazeDist * atm.fogDensity);
        aerial = clamp01(aerial * (0.68f - 0.08f * atm.heat));
        cr = mix(cr, atm.fogR, aerial);
        cg = mix(cg, atm.fogG, aerial);
        cb = mix(cb, atm.fogB, aerial);

        // Seamless far-edge dissolve into exact sky horizon color (eliminates hard geometric horizon cutoff)
        float fadeStart = maxLodBlocks * 0.60f;
        float fadeEnd = maxLodBlocks * 0.96f;
        float horizonMelt = smoothstep(fadeStart, fadeEnd, distBlocks);
        cr = mix(cr, atm.horizonR, horizonMelt);
        cg = mix(cg, atm.horizonG, horizonMelt);
        cb = mix(cb, atm.horizonB, horizonMelt);

        // Keep land luminance gently below gbuffers_basic.fsh's 0.78 bloom threshold
        float luma = cr * 0.2126f + cg * 0.7152f + cb * 0.0722f;
        if (luma > 0.75f && !isWater) {
            float cap = 0.75f / luma;
            cr *= cap;
            cg *= cap;
            cb *= cap;
        }

        // Smooth far-edge alpha dissolve + near-water fade so translucent vanilla ocean never double-darkens over LOD collar!
        float alphaFade = 1.0f - smoothstep(maxLodBlocks * 0.72f, maxLodBlocks * 0.98f, distBlocks);
        if (isWater && vanillaEdgeBlocks > 32.0f) {
            float nearWaterFade = smoothstep(vanillaEdgeBlocks - 22.0f, vanillaEdgeBlocks - 2.0f, distBlocks);
            alphaFade *= nearWaterFade;
        }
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

    /** Persists all exact (explored) chunks to a compact binary cache file ({@code BLOD1}). */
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
                }
                written++;
                if (written >= count) break;
            }
        }
        Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        return count;
    }

    /** Loads previously cached exact chunks from a {@code BLOD1} binary file. */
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
                if (res != 1 && res != 2 && res != 4) return loaded;
                int n = res * res;
                short[] sy = new short[n];
                short[] wy = new short[n];
                int[] rgb = new int[n];
                byte[] fl = new byte[n];
                for (int j = 0; j < n; j++) {
                    sy[j] = in.readShort();
                    wy[j] = in.readShort();
                    rgb[j] = in.readInt();
                    fl[j] = in.readByte();
                }
                target.put(chunkKey(cx, cz), new ChunkLod(cx, cz, res, true, sy, wy, rgb, fl));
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
