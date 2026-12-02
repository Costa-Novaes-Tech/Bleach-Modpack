package com.bleachmod.client.model;

import com.bleachmod.common.appearance.AppearanceCatalog;
import com.bleachmod.common.appearance.AppearanceData;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared 3D Voxel Skin Layers & Modular 3D Head Accessories builder used by BOTH
 * the Articulated Humanoid v7 PlayerRenderer, VanillaPlayerSkinLayers3DLayer, and QuestNpcRenderer.
 *
 * Onda 4A Performance Architecture:
 *  - 2D Greedy Rectangle Meshing on outer visible faces (collapses solid 8x8 pixel patches from 64 quads -> 1 quad
 *    while preserving 100% pixel-exact nearest-neighbor UV mapping even on 128x128 SkinCompositor HD skins!).
 *  - 1D Greedy Strip Merging on exposed 3D side rims ONLY where an opaque pixel borders transparency or UV edges.
 *  - 100% Inner-Face Culling (the hidden back face pressed flush against the solid body cube is never emitted).
 *  - Flat contiguous {@link SkinQuad} arrays for L1-cache-friendly zero-allocation emission.
 */
public final class SkinLayers3DMeshBuilder {
    public static final ResourceLocation WHITE_TEX = new ResourceLocation("minecraft", "textures/misc/white.png");
    private static final int MAX_CACHE = 96;
    private static final int[] HORN_SIDES = {-1, 1};

    /** Pre-baked single quad ready for zero-allocation direct emission into VertexConsumer. */
    public static final class SkinQuad {
        public final float x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3;
        public final float nx, ny, nz;
        public final float u0, v0, u1, v1;

        public SkinQuad(float x0, float y0, float z0, float x1, float y1, float z1,
                        float x2, float y2, float z2, float x3, float y3, float z3,
                        float nx, float ny, float nz,
                        float u0, float v0, float u1, float v1) {
            this.x0 = x0; this.y0 = y0; this.z0 = z0;
            this.x1 = x1; this.y1 = y1; this.z1 = z1;
            this.x2 = x2; this.y2 = y2; this.z2 = z2;
            this.x3 = x3; this.y3 = y3; this.z3 = z3;
            this.nx = nx; this.ny = ny; this.nz = nz;
            this.u0 = u0; this.v0 = v0; this.u1 = u1; this.v1 = v1;
        }
    }

    public record HeadAccessoryFlags(boolean horns, boolean faceBangs, boolean spikyHair, boolean beard, boolean eyepatch, int hairRgb) {
        public static final HeadAccessoryFlags NONE = new HeadAccessoryFlags(false, false, false, false, false, -1);

        public boolean any() {
            return horns || faceBangs || spikyHair || beard || eyepatch;
        }

        public static HeadAccessoryFlags fromAppearance(AppearanceData look) {
            if (look == null) return NONE;
            if (!look.accHorns() && !look.accFaceBangs() && !look.accSpikyHair() && !look.accBeard() && !look.accEyepatch()) {
                return NONE;
            }
            return new HeadAccessoryFlags(
                    look.accHorns(),
                    look.accFaceBangs(),
                    look.accSpikyHair(),
                    look.accBeard(),
                    look.accEyepatch(),
                    resolveHairColor(look)
            );
        }
    }

    public static int resolveHairColor(AppearanceData look) {
        if (look == null) return 0x1C1C24;
        if (look.hairColor() >= 0) return look.hairColor();
        String hairId = look.piece("hair");
        if (hairId != null && !hairId.isEmpty()) {
            var opt = AppearanceCatalog.get().piece(hairId);
            if (opt.isPresent()) {
                int def = opt.get().defaultColor();
                if (def >= 0 && def != 0xFFFFFF) return def;
            }
        }
        return 0x1C1C24;
    }

    private static final Map<ResourceLocation, Map<String, SkinQuad[]>> ARTICULATED_CLASSIC_CACHE = new LinkedHashMap<>(32, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ResourceLocation, Map<String, SkinQuad[]>> eldest) {
            return size() > MAX_CACHE;
        }
    };

    private static final Map<ResourceLocation, Map<String, SkinQuad[]>> ARTICULATED_SLIM_CACHE = new LinkedHashMap<>(32, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ResourceLocation, Map<String, SkinQuad[]>> eldest) {
            return size() > MAX_CACHE;
        }
    };

    private static final Map<ResourceLocation, Map<String, SkinQuad[]>> VANILLA_CACHE = new LinkedHashMap<>(32, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ResourceLocation, Map<String, SkinQuad[]>> eldest) {
            return size() > MAX_CACHE;
        }
    };

    private SkinLayers3DMeshBuilder() { }

    public static void clearCache() {
        ARTICULATED_CLASSIC_CACHE.clear();
        ARTICULATED_SLIM_CACHE.clear();
        VANILLA_CACHE.clear();
    }

    public static Map<String, SkinQuad[]> getArticulatedMeshes(ResourceLocation tex, boolean slim) {
        if (tex == null) return Map.of();
        Map<ResourceLocation, Map<String, SkinQuad[]>> cache = slim ? ARTICULATED_SLIM_CACHE : ARTICULATED_CLASSIC_CACHE;
        return cache.computeIfAbsent(tex, k -> buildArticulatedMeshes(k, slim));
    }

    public static Map<String, SkinQuad[]> getVanillaNpcMeshes(ResourceLocation tex) {
        if (tex == null) return Map.of();
        return VANILLA_CACHE.computeIfAbsent(tex, SkinLayers3DMeshBuilder::buildVanillaNpcMeshes);
    }

    public static int countQuads(Map<String, SkinQuad[]> meshes) {
        int total = 0;
        for (SkinQuad[] arr : meshes.values()) {
            if (arr != null) total += arr.length;
        }
        return total;
    }

    /** Direct unit-testable greedy face meshing entry point (builds quads from a boolean opacity grid). */
    public static int greedyQuadCountForGrid(boolean[][] opaque) {
        int rows = opaque.length;
        int cols = rows > 0 ? opaque[0].length : 0;
        List<SkinQuad> out = new ArrayList<>();
        emitGreedyFace(opaque, cols, rows, out, 0, 0, 0, 0, 0, 1, 1, 1, 0, 0, 0, -1, 0, 0, 0, -1, 0.45f, false);
        return out.size();
    }

    private static NativeImage acquireImage(ResourceLocation tex, boolean[] shouldClose) {
        shouldClose[0] = false;
        Minecraft mc = Minecraft.getInstance();
        AbstractTexture loaded = mc.getTextureManager().getTexture(tex);
        if (loaded instanceof DynamicTexture dyn && dyn.getPixels() != null) {
            return dyn.getPixels();
        }
        try {
            var opt = mc.getResourceManager().getResource(tex);
            if (opt.isPresent()) {
                try (InputStream is = opt.get().open()) {
                    shouldClose[0] = true;
                    return NativeImage.read(is);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static Map<String, SkinQuad[]> buildArticulatedMeshes(ResourceLocation tex, boolean slim) {
        Map<String, SkinQuad[]> byBone = new HashMap<>();
        boolean[] close = new boolean[1];
        NativeImage img = acquireImage(tex, close);
        if (img == null) return byBone;
        try {
            if (img.getWidth() < 64 || img.getHeight() < 64) return byBone;
            float d = 0.45f;
            List<SkinQuad> head = new ArrayList<>();
            extrudeFace(img, head, 40, 8, 8, 8, -4f, 8f, -4f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d, true);
            extrudeFace(img, head, 56, 8, 8, 8,  4f, 8f,  4f, -1, 0, 0, 0, -1, 0, 0, 0, 1, d, true);
            extrudeFace(img, head, 32, 8, 8, 8, -4f, 8f,  4f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d, true);
            extrudeFace(img, head, 48, 8, 8, 8,  4f, 8f, -4f, 0, 0, 1, 0, -1, 0, 1, 0, 0, d, true);
            extrudeFace(img, head, 40, 0, 8, 8, -4f, 8f,  4f, 1, 0, 0, 0, 0, -1, 0, 1, 0, d, true);
            putNonEmpty(byBone, "head", head);

            List<SkinQuad> chest = new ArrayList<>();
            extrudeFaceScaled(img, chest, 20, 36, 8, 6, -4.4f, 6.0f, -2.35f, 1.1f, 1.0f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d, true);
            extrudeFaceScaled(img, chest, 32, 36, 8, 6,  4.4f, 6.0f,  2.35f, 1.1f, 1.0f, -1, 0, 0, 0, -1, 0, 0, 0, 1, d, true);
            extrudeFaceScaled(img, chest, 16, 36, 4, 6, -4.4f, 6.0f,  2.35f, 1.175f, 1.0f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d, true);
            extrudeFaceScaled(img, chest, 28, 36, 4, 6,  4.4f, 6.0f, -2.35f, 1.175f, 1.0f, 0, 0, 1, 0, -1, 0, 1, 0, 0, d, true);
            putNonEmpty(byBone, "chest", chest);

            List<SkinQuad> spine = new ArrayList<>();
            extrudeFaceScaled(img, spine, 20, 42, 8, 6, -4.1f, 6.0f, -2.25f, 1.025f, 1.0f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d, true);
            extrudeFaceScaled(img, spine, 32, 42, 8, 6,  4.1f, 6.0f,  2.25f, 1.025f, 1.0f, -1, 0, 0, 0, -1, 0, 0, 0, 1, d, true);
            extrudeFaceScaled(img, spine, 16, 42, 4, 6, -4.1f, 6.0f,  2.25f, 1.125f, 1.0f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d, true);
            extrudeFaceScaled(img, spine, 28, 42, 4, 6,  4.1f, 6.0f, -2.25f, 1.125f, 1.0f, 0, 0, 1, 0, -1, 0, 1, 0, 0, d, true);
            putNonEmpty(byBone, "spine", spine);

            int aw = slim ? 3 : 4;
            float hw = aw * 0.5f;
            addArticulatedLimb(img, byBone, "arm_upper_right", "arm_lower_right", 40, 32, aw, hw, 1.6f, 0.0f, d);
            addArticulatedLimb(img, byBone, "arm_upper_left",  "arm_lower_left",  48, 48, aw, hw, 1.6f, 0.0f, d);
            addArticulatedLimb(img, byBone, "leg_upper_right", "leg_lower_right", 0, 32, 4, 2.0f, 0.0f, 0.0f, d);
            addArticulatedLimb(img, byBone, "leg_upper_left",  "leg_lower_left",  0, 48, 4, 2.0f, 0.0f, 0.0f, d);
        } finally {
            if (close[0]) img.close();
        }
        return byBone;
    }

    private static Map<String, SkinQuad[]> buildVanillaNpcMeshes(ResourceLocation tex) {
        Map<String, SkinQuad[]> byPart = new HashMap<>();
        boolean[] close = new boolean[1];
        NativeImage img = acquireImage(tex, close);
        if (img == null) return byPart;
        try {
            if (img.getWidth() < 64 || img.getHeight() < 64) return byPart;
            float d = 0.42f;
            List<SkinQuad> head = new ArrayList<>();
            extrudeFace(img, head, 40, 8, 8, 8, -4f, -8f, -4f, 1, 0, 0, 0, 1, 0, 0, 0, -1, d, false);
            extrudeFace(img, head, 56, 8, 8, 8,  4f, -8f,  4f, -1, 0, 0, 0, 1, 0, 0, 0, 1, d, false);
            extrudeFace(img, head, 32, 8, 8, 8, -4f, -8f,  4f, 0, 0, -1, 0, 1, 0, -1, 0, 0, d, false);
            extrudeFace(img, head, 48, 8, 8, 8,  4f, -8f, -4f, 0, 0, 1, 0, 1, 0, 1, 0, 0, d, false);
            extrudeFace(img, head, 40, 0, 8, 8, -4f, -8f,  4f, 1, 0, 0, 0, 0, -1, 0, -1, 0, d, false);
            putNonEmpty(byPart, "head", head);

            List<SkinQuad> body = new ArrayList<>();
            extrudeFace(img, body, 20, 36, 8, 12, -4f, 0f, -2f, 1, 0, 0, 0, 1, 0, 0, 0, -1, d, false);
            extrudeFace(img, body, 32, 36, 8, 12,  4f, 0f,  2f, -1, 0, 0, 0, 1, 0, 0, 0, 1, d, false);
            extrudeFace(img, body, 16, 36, 4, 12, -4f, 0f,  2f, 0, 0, -1, 0, 1, 0, -1, 0, 0, d, false);
            extrudeFace(img, body, 28, 36, 4, 12,  4f, 0f, -2f, 0, 0, 1, 0, 1, 0, 1, 0, 0, d, false);
            putNonEmpty(byPart, "body", body);

            putNonEmpty(byPart, "rightArm", buildVanillaLimb(img, 40, 32, -3f, -2f, d));
            putNonEmpty(byPart, "leftArm",  buildVanillaLimb(img, 48, 48, -1f, -2f, d));
            putNonEmpty(byPart, "rightLeg", buildVanillaLimb(img, 0, 32, -2f, 0f, d));
            putNonEmpty(byPart, "leftLeg",  buildVanillaLimb(img, 0, 48, -2f, 0f, d));
        } finally {
            if (close[0]) img.close();
        }
        return byPart;
    }

    private static void putNonEmpty(Map<String, SkinQuad[]> map, String key, List<SkinQuad> list) {
        if (!list.isEmpty()) {
            map.put(key, list.toArray(new SkinQuad[0]));
        }
    }

    private static List<SkinQuad> buildVanillaLimb(NativeImage img, int u0, int v0, float xMin, float yMin, float d) {
        List<SkinQuad> out = new ArrayList<>();
        float xMax = xMin + 4f;
        extrudeFace(img, out, u0 + 4,  v0 + 4, 4, 12, xMin, yMin, -2f, 1, 0, 0, 0, 1, 0, 0, 0, -1, d, false);
        extrudeFace(img, out, u0 + 12, v0 + 4, 4, 12, xMax, yMin,  2f, -1, 0, 0, 0, 1, 0, 0, 0, 1, d, false);
        extrudeFace(img, out, u0,      v0 + 4, 4, 12, xMin, yMin,  2f, 0, 0, -1, 0, 1, 0, -1, 0, 0, d, false);
        extrudeFace(img, out, u0 + 8,  v0 + 4, 4, 12, xMax, yMin, -2f, 0, 0, 1, 0, 1, 0, 1, 0, 0, d, false);
        return out;
    }

    private static void addArticulatedLimb(NativeImage img, Map<String, SkinQuad[]> byBone,
                                           String upperBone, String lowerBone, int u0, int v0,
                                           int w, float hw, float upperTopY, float lowerTopY, float d) {
        List<SkinQuad> up = new ArrayList<>();
        extrudeFace(img, up, u0 + 4, v0 + 4, w, 6, -hw, upperTopY, -2.0f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d, true);
        extrudeFace(img, up, u0 + 4 + w + 4, v0 + 4, w, 6, hw, upperTopY, 2.0f, -1, 0, 0, 0, -1, 0, 0, 0, 1, d, true);
        extrudeFace(img, up, u0, v0 + 4, 4, 6, -hw, upperTopY, 2.0f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d, true);
        extrudeFace(img, up, u0 + 4 + w, v0 + 4, 4, 6, hw, upperTopY, -2.0f, 0, 0, 1, 0, -1, 0, 1, 0, 0, d, true);
        putNonEmpty(byBone, upperBone, up);

        List<SkinQuad> lo = new ArrayList<>();
        extrudeFace(img, lo, u0 + 4, v0 + 10, w, 6, -hw, lowerTopY, -2.0f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d, true);
        extrudeFace(img, lo, u0 + 4 + w + 4, v0 + 10, w, 6, hw, lowerTopY, 2.0f, -1, 0, 0, 0, -1, 0, 0, 0, 1, d, true);
        extrudeFace(img, lo, u0, v0 + 10, 4, 6, -hw, lowerTopY, 2.0f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d, true);
        extrudeFace(img, lo, u0 + 4 + w, v0 + 10, 4, 6, hw, lowerTopY, -2.0f, 0, 0, 1, 0, -1, 0, 1, 0, 0, d, true);
        putNonEmpty(byBone, lowerBone, lo);
    }

    private static void extrudeFace(NativeImage img, List<SkinQuad> out,
                                    int uStart, int vStart, int cols, int rows,
                                    float ox, float oy, float oz,
                                    float ux, float uy, float uz,
                                    float vx, float vy, float vz,
                                    float nx, float ny, float nz, float depth, boolean invertX) {
        extrudeFaceScaled(img, out, uStart, vStart, cols, rows, ox, oy, oz, 1.0f, 1.0f, ux, uy, uz, vx, vy, vz, nx, ny, nz, depth, invertX);
    }

    private static void extrudeFaceScaled(NativeImage img, List<SkinQuad> out,
                                          int uStart, int vStart, int cols, int rows,
                                          float ox, float oy, float oz, float su, float sv,
                                          float ux, float uy, float uz,
                                          float vx, float vy, float vz,
                                          float nx, float ny, float nz, float depth, boolean invertX) {
        int imgW = img.getWidth();
        int imgH = img.getHeight();
        int scaleX = Math.max(1, imgW / 64);
        int scaleY = Math.max(1, imgH / 64);
        boolean[][] opaque = new boolean[rows][cols];
        boolean anyOpaque = false;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int sampleX = Math.min(imgW - 1, (uStart + c) * scaleX + scaleX / 2);
                int sampleY = Math.min(imgH - 1, (vStart + r) * scaleY + scaleY / 2);
                if (sampleX >= 0 && sampleY >= 0 && ((img.getPixelRGBA(sampleX, sampleY) >>> 24) & 0xFF) >= 128) {
                    opaque[r][c] = true;
                    anyOpaque = true;
                }
            }
        }
        if (!anyOpaque) return;
        emitGreedyFace(opaque, cols, rows, out, uStart, vStart, ox, oy, oz, su, sv, ux, uy, uz, vx, vy, vz, nx, ny, nz, depth, invertX);
    }

    private static void emitGreedyFace(boolean[][] opaque, int cols, int rows, List<SkinQuad> out,
                                       int uStart, int vStart,
                                       float ox, float oy, float oz, float su, float sv,
                                       float ux, float uy, float uz,
                                       float vx, float vy, float vz,
                                       float nx, float ny, float nz, float depth, boolean invertX) {
        float xSign = invertX ? -1.0f : 1.0f;
        float fnx = nx * xSign;
        float inv16 = 1.0f / 16.0f;
        float inv64 = 1.0f / 64.0f;

        // 1. 2D Greedy Rectangle Meshing for the outer visible face (+depth * normal)
        boolean[][] used = new boolean[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!opaque[r][c] || used[r][c]) continue;
                int w = 1;
                while (c + w < cols && opaque[r][c + w] && !used[r][c + w]) w++;
                int h = 1;
                outerH:
                while (r + h < rows) {
                    for (int k = 0; k < w; k++) {
                        if (!opaque[r + h][c + k] || used[r + h][c + k]) break outerH;
                    }
                    h++;
                }
                for (int dr = 0; dr < h; dr++) {
                    for (int dc = 0; dc < w; dc++) {
                        used[r + dr][c + dc] = true;
                    }
                }
                float c0 = c * su, c1 = (c + w) * su;
                float r0 = r * sv, r1 = (r + h) * sv;
                float bx = ox + depth * nx, by = oy + depth * ny, bz = oz + depth * nz;
                float p00x = (bx + c0 * ux + r0 * vx) * xSign * inv16;
                float p00y = (by + c0 * uy + r0 * vy) * inv16;
                float p00z = (bz + c0 * uz + r0 * vz) * inv16;
                float p10x = (bx + c1 * ux + r0 * vx) * xSign * inv16;
                float p10y = (by + c1 * uy + r0 * vy) * inv16;
                float p10z = (bz + c1 * uz + r0 * vz) * inv16;
                float p11x = (bx + c1 * ux + r1 * vx) * xSign * inv16;
                float p11y = (by + c1 * uy + r1 * vy) * inv16;
                float p11z = (bz + c1 * uz + r1 * vz) * inv16;
                float p01x = (bx + c0 * ux + r1 * vx) * xSign * inv16;
                float p01y = (by + c0 * uy + r1 * vy) * inv16;
                float p01z = (bz + c0 * uz + r1 * vz) * inv16;

                // Subtle 0.04px UV inset prevents texture atlas edge bleed while preserving 100% HD sharpness!
                float u0 = (uStart + c + 0.04f) * inv64;
                float v0 = (vStart + r + 0.04f) * inv64;
                float u1 = (uStart + c + w - 0.04f) * inv64;
                float v1 = (vStart + r + h - 0.04f) * inv64;
                out.add(new SkinQuad(p00x, p00y, p00z, p10x, p10y, p10z, p11x, p11y, p11z, p01x, p01y, p01z,
                        fnx, ny, nz, u0, v0, u1, v1));
            }
        }

        // 2. 1D Greedy Merged Exposed Side Rims (ONLY on silhouette borders — zero hidden interior faces!)
        // Top (-v) & Bottom (+v) horizontal rims along each row
        for (int r = 0; r < rows; r++) {
            for (int side = 0; side < 2; side++) {
                int nr = side == 0 ? r - 1 : r + 1;
                float rr = (side == 0 ? r : r + 1) * sv;
                float rimNx = (side == 0 ? -vx : vx) * xSign;
                float rimNy = side == 0 ? -vy : vy;
                float rimNz = side == 0 ? -vz : vz;
                float vA = (vStart + r + (side == 0 ? 0.08f : 0.72f)) * inv64;
                float vB = (vStart + r + (side == 0 ? 0.28f : 0.92f)) * inv64;
                int c = 0;
                while (c < cols) {
                    boolean exposed = opaque[r][c] && (nr < 0 || nr >= rows || !opaque[nr][c]);
                    if (!exposed) { c++; continue; }
                    int c0 = c;
                    while (c < cols && opaque[r][c] && (nr < 0 || nr >= rows || !opaque[nr][c])) c++;
                    float fc0 = c0 * su, fc1 = c * su;
                    float ax0 = (ox + fc0 * ux + rr * vx) * xSign * inv16;
                    float ay0 = (oy + fc0 * uy + rr * vy) * inv16;
                    float az0 = (oz + fc0 * uz + rr * vz) * inv16;
                    float ax1 = (ox + fc1 * ux + rr * vx) * xSign * inv16;
                    float ay1 = (oy + fc1 * uy + rr * vy) * inv16;
                    float az1 = (oz + fc1 * uz + rr * vz) * inv16;
                    float dx = depth * nx * xSign * inv16, dy = depth * ny * inv16, dz = depth * nz * inv16;
                    float u0 = (uStart + c0 + 0.04f) * inv64;
                    float u1 = (uStart + c - 0.04f) * inv64;
                    out.add(new SkinQuad(ax0, ay0, az0, ax1, ay1, az1, ax1 + dx, ay1 + dy, az1 + dz, ax0 + dx, ay0 + dy, az0 + dz,
                            rimNx, rimNy, rimNz, u0, vA, u1, vB));
                }
            }
        }

        // Left (-u) & Right (+u) vertical rims along each column
        for (int c = 0; c < cols; c++) {
            for (int side = 0; side < 2; side++) {
                int nc = side == 0 ? c - 1 : c + 1;
                float fc = (side == 0 ? c : c + 1) * su;
                float rimNx = (side == 0 ? -ux : ux) * xSign;
                float rimNy = side == 0 ? -uy : uy;
                float rimNz = side == 0 ? -uz : uz;
                float uA = (uStart + c + (side == 0 ? 0.08f : 0.72f)) * inv64;
                float uB = (uStart + c + (side == 0 ? 0.28f : 0.92f)) * inv64;
                int r = 0;
                while (r < rows) {
                    boolean exposed = opaque[r][c] && (nc < 0 || nc >= cols || !opaque[r][nc]);
                    if (!exposed) { r++; continue; }
                    int r0 = r;
                    while (r < rows && opaque[r][c] && (nc < 0 || nc >= cols || !opaque[r][nc])) r++;
                    float fr0 = r0 * sv, fr1 = r * sv;
                    float ax0 = (ox + fc * ux + fr0 * vx) * xSign * inv16;
                    float ay0 = (oy + fc * uy + fr0 * vy) * inv16;
                    float az0 = (oz + fc * uz + fr0 * vz) * inv16;
                    float ax1 = (ox + fc * ux + fr1 * vx) * xSign * inv16;
                    float ay1 = (oy + fc * uy + fr1 * vy) * inv16;
                    float az1 = (oz + fc * uz + fr1 * vz) * inv16;
                    float dx = depth * nx * xSign * inv16, dy = depth * ny * inv16, dz = depth * nz * inv16;
                    float v0 = (vStart + r0 + 0.04f) * inv64;
                    float v1 = (vStart + r - 0.04f) * inv64;
                    out.add(new SkinQuad(ax0, ay0, az0, ax1, ay1, az1, ax1 + dx, ay1 + dy, az1 + dz, ax0 + dx, ay0 + dy, az0 + dz,
                            rimNx, rimNy, rimNz, uA, v0, uB, v1));
                }
            }
        }
    }

    /** Ultra-fast zero-allocation emission of pre-baked greedy SkinQuad arrays. */
    public static void emitQuads(VertexConsumer vc, Matrix4f m, Matrix3f n, SkinQuad[] quads, int light) {
        int ov = OverlayTexture.NO_OVERLAY;
        for (int i = 0, len = quads.length; i < len; i++) {
            SkinQuad q = quads[i];
            // Transform normal once per quad instead of 4x per quad!
            float tnx = n.m00() * q.nx + n.m10() * q.ny + n.m20() * q.nz;
            float tny = n.m01() * q.nx + n.m11() * q.ny + n.m21() * q.nz;
            float tnz = n.m02() * q.nx + n.m12() * q.ny + n.m22() * q.nz;
            vc.vertex(m, q.x0, q.y0, q.z0).color(255, 255, 255, 255).uv(q.u0, q.v0).overlayCoords(ov).uv2(light).normal(tnx, tny, tnz).endVertex();
            vc.vertex(m, q.x1, q.y1, q.z1).color(255, 255, 255, 255).uv(q.u1, q.v0).overlayCoords(ov).uv2(light).normal(tnx, tny, tnz).endVertex();
            vc.vertex(m, q.x2, q.y2, q.z2).color(255, 255, 255, 255).uv(q.u1, q.v1).overlayCoords(ov).uv2(light).normal(tnx, tny, tnz).endVertex();
            vc.vertex(m, q.x3, q.y3, q.z3).color(255, 255, 255, 255).uv(q.u0, q.v1).overlayCoords(ov).uv2(light).normal(tnx, tny, tnz).endVertex();
        }
    }

    /** Renders modular 3D Head/Face accessories in Y-up head-pivot space (y = [0..8] above chin). */
    public static void renderHeadAccessories(VertexConsumer vc, Matrix4f m, Matrix3f n, HeadAccessoryFlags f, int light) {
        if (f == null || !f.any()) return;
        int hr = f.hairRgb() >= 0 ? ((f.hairRgb() >> 16) & 0xFF) : 28;
        int hg = f.hairRgb() >= 0 ? ((f.hairRgb() >> 8) & 0xFF) : 32;
        int hb = f.hairRgb() >= 0 ? (f.hairRgb() & 0xFF) : 46;
        int hrHi = Math.min(255, hr + 16), hgHi = Math.min(255, hg + 16), hbHi = Math.min(255, hb + 18);
        int hrLo = Math.max(8, hr - 10), hgLo = Math.max(8, hg - 10), hbLo = Math.max(10, hb - 10);

        if (f.horns()) {
            for (int side : HORN_SIDES) {
                emitColorBoxPx(vc, m, n, side * 3.8f, 6.0f, -1.6f, side * 5.6f, 7.6f, +0.2f, 206, 198, 180, light);
                emitColorBoxPx(vc, m, n, side * 5.0f, 7.2f, -2.6f, side * 6.4f, 9.2f, -0.8f, 234, 228, 214, light);
                emitColorBoxPx(vc, m, n, side * 5.3f, 8.8f, -4.0f, side * 6.3f, 10.6f, -2.4f, 248, 244, 236, light);
            }
        }
        if (f.faceBangs()) {
            emitColorBoxPx(vc, m, n, -3.95f, 5.45f, -4.68f, +3.95f, 7.90f, -4.02f, hr, hg, hb, light);
            emitColorBoxPx(vc, m, n, -3.85f, 2.35f, -4.76f, -0.55f, 5.85f, -4.02f, hrHi, hgHi, hbHi, light);
            emitColorBoxPx(vc, m, n, -2.30f, 1.55f, -4.72f, -0.95f, 3.05f, -4.02f, hrLo, hgLo, hbLo, light);
            emitColorBoxPx(vc, m, n, +3.45f, 2.50f, -4.62f, +4.22f, 6.20f, -3.92f, hr, hg, hb, light);
            emitColorBoxPx(vc, m, n, -4.22f, 2.60f, -4.55f, -3.55f, 6.20f, -3.85f, hrLo, hgLo, hbLo, light);
        }
        if (f.spikyHair()) {
            emitColorBoxPx(vc, m, n, -3.70f, 7.85f, -3.65f, +3.70f, 9.05f, +3.65f, hr, hg, hb, light);
            emitColorBoxPx(vc, m, n, -2.85f, 8.90f, -2.55f, -0.75f, 10.35f, -0.35f, hrHi, hgHi, hbHi, light);
            emitColorBoxPx(vc, m, n, +0.45f, 8.90f, -3.10f, +2.65f, 10.50f, -0.75f, hrHi, hgHi, hbHi, light);
            emitColorBoxPx(vc, m, n, -1.55f, 8.70f, +0.55f, +1.55f, 10.15f, +3.40f, hr, hg, hb, light);
            emitColorBoxPx(vc, m, n, -3.80f, 4.90f, +4.02f, +3.80f, 8.55f, +5.05f, hrLo, hgLo, hbLo, light);
        }
        if (f.beard()) {
            emitColorBoxPx(vc, m, n, -2.5f, 0.2f, -4.52f, +2.5f, 1.35f, -4.02f, hr, hg, hb, light);
            emitColorBoxPx(vc, m, n, -1.7f, -0.55f, -4.46f, +1.7f, 0.30f, -3.98f, hrLo, hgLo, hbLo, light);
            emitColorBoxPx(vc, m, n, -0.95f, -1.10f, -4.42f, +0.95f, -0.45f, -3.94f, hrHi, hgHi, hbHi, light);
            emitColorBoxPx(vc, m, n, -3.6f, 0.4f, -4.28f, -2.4f, 1.5f, -3.45f, hr, hg, hb, light);
            emitColorBoxPx(vc, m, n, +2.4f, 0.4f, -4.28f, +3.6f, 1.5f, -3.45f, hr, hg, hb, light);
        }
        if (f.eyepatch()) {
            emitColorBoxPx(vc, m, n, +0.55f, 2.95f, -4.74f, +3.35f, 5.15f, -4.08f, 24, 24, 30, light);
            emitColorBoxPx(vc, m, n, +0.85f, 3.25f, -4.84f, +3.05f, 4.85f, -4.68f, 186, 150, 56, light);
            emitColorBoxPx(vc, m, n, +1.15f, 3.45f, -4.90f, +2.75f, 4.65f, -4.74f, 20, 20, 26, light);
            emitColorBoxPx(vc, m, n, -4.38f, 4.35f, -4.48f, +4.38f, 5.02f, -4.06f, 28, 28, 34, light);
            emitColorBoxPx(vc, m, n, +4.04f, 4.20f, -4.44f, +4.40f, 4.98f, +4.40f, 28, 28, 34, light);
            emitColorBoxPx(vc, m, n, -4.40f, 4.35f, -4.44f, -4.04f, 5.02f, +4.40f, 28, 28, 34, light);
            emitColorBoxPx(vc, m, n, -4.40f, 4.20f, +4.04f, +4.40f, 4.98f, +4.40f, 28, 28, 34, light);
        }
    }

    private static void emitColorBoxPx(VertexConsumer vc, Matrix4f m, Matrix3f n,
                                       float x0, float y0, float z0, float x1, float y1, float z1,
                                       int r, int g, int b, int light) {
        float ax0 = Math.min(x0, x1) / 16.0f, ax1 = Math.max(x0, x1) / 16.0f;
        float ay0 = Math.min(y0, y1) / 16.0f, ay1 = Math.max(y0, y1) / 16.0f;
        float az0 = Math.min(z0, z1) / 16.0f, az1 = Math.max(z0, z1) / 16.0f;
        int ov = OverlayTexture.NO_OVERLAY;
        quadC(vc, m, n, ax0, ay0, az0, ax1, ay0, az0, ax1, ay1, az0, ax0, ay1, az0, 0, 0, -1, r, g, b, light, ov);
        quadC(vc, m, n, ax1, ay0, az1, ax0, ay0, az1, ax0, ay1, az1, ax1, ay1, az1, 0, 0, 1, r, g, b, light, ov);
        quadC(vc, m, n, ax0, ay0, az1, ax0, ay0, az0, ax0, ay1, az0, ax0, ay1, az1, -1, 0, 0, r, g, b, light, ov);
        quadC(vc, m, n, ax1, ay0, az0, ax1, ay0, az1, ax1, ay1, az1, ax1, ay1, az0, 1, 0, 0, r, g, b, light, ov);
        quadC(vc, m, n, ax0, ay1, az0, ax1, ay1, az0, ax1, ay1, az1, ax0, ay1, az1, 0, 1, 0, r, g, b, light, ov);
        quadC(vc, m, n, ax0, ay0, az1, ax1, ay0, az1, ax1, ay0, az0, ax0, ay0, az0, 0, -1, 0, r, g, b, light, ov);
    }

    private static void quadC(VertexConsumer vc, Matrix4f m, Matrix3f n,
                              float x0, float y0, float z0, float x1, float y1, float z1,
                              float x2, float y2, float z2, float x3, float y3, float z3,
                              float nx, float ny, float nz, int r, int g, int b, int light, int ov) {
        float tnx = n.m00() * nx + n.m10() * ny + n.m20() * nz;
        float tny = n.m01() * nx + n.m11() * ny + n.m21() * nz;
        float tnz = n.m02() * nx + n.m12() * ny + n.m22() * nz;
        vc.vertex(m, x0, y0, z0).color(r, g, b, 255).uv(0f, 1f).overlayCoords(ov).uv2(light).normal(tnx, tny, tnz).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, 255).uv(1f, 1f).overlayCoords(ov).uv2(light).normal(tnx, tny, tnz).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, 255).uv(1f, 0f).overlayCoords(ov).uv2(light).normal(tnx, tny, tnz).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, 255).uv(0f, 0f).overlayCoords(ov).uv2(light).normal(tnx, tny, tnz).endVertex();
    }
}
