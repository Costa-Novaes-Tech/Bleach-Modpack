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
 * the Articulated Humanoid v7 PlayerRenderer and QuestNpcRenderer.
 *
 * Automatically supports standard 64x64 player/NPC skins AND 128x128 SkinCompositor DynamicTextures
 * by scaling overlay sampling proportionally to the image resolution!
 */
public final class SkinLayers3DMeshBuilder {
    public static final ResourceLocation WHITE_TEX = new ResourceLocation("minecraft", "textures/misc/white.png");
    private static final int MAX_CACHE = 96;

    public record VoxelBox(float x0, float y0, float z0, float x1, float y1, float z1,
                           float u0, float v0, float u1, float v1) { }

    public record HeadAccessoryFlags(boolean horns, boolean faceBangs, boolean spikyHair, boolean beard, boolean eyepatch, int hairRgb) {
        public boolean any() {
            return horns || faceBangs || spikyHair || beard || eyepatch;
        }

        public static HeadAccessoryFlags fromAppearance(AppearanceData look) {
            if (look == null) {
                return new HeadAccessoryFlags(false, false, false, false, false, -1);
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

    /**
     * Resolves the effective RGB hair color for 3D Hair/Bangs/Beard accessories so they seamlessly match
     * the equipped mod skin hair piece even when {@code hairColor == PIECE_DEFAULT (-1)}.
     */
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

    private static final Map<String, Map<String, List<VoxelBox>>> ARTICULATED_CACHE = new LinkedHashMap<>(32, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Map<String, List<VoxelBox>>> eldest) {
            return size() > MAX_CACHE;
        }
    };

    private static final Map<String, Map<String, List<VoxelBox>>> VANILLA_CACHE = new LinkedHashMap<>(32, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Map<String, List<VoxelBox>>> eldest) {
            return size() > MAX_CACHE;
        }
    };

    private SkinLayers3DMeshBuilder() { }

    public static void clearCache() {
        ARTICULATED_CACHE.clear();
        VANILLA_CACHE.clear();
    }

    public static Map<String, List<VoxelBox>> getArticulatedMeshes(ResourceLocation tex, boolean slim) {
        if (tex == null) return Map.of();
        String key = tex + "|" + (slim ? "slim" : "classic");
        return ARTICULATED_CACHE.computeIfAbsent(key, k -> buildArticulatedMeshes(tex, slim));
    }

    public static Map<String, List<VoxelBox>> getVanillaNpcMeshes(ResourceLocation tex) {
        if (tex == null) return Map.of();
        return VANILLA_CACHE.computeIfAbsent(tex.toString(), k -> buildVanillaNpcMeshes(tex));
    }

    /** Loads NativeImage either from a live DynamicTexture (SkinCompositor 128x128) or ResourceManager PNG (64x64 / 128x128). */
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

    private static Map<String, List<VoxelBox>> buildArticulatedMeshes(ResourceLocation tex, boolean slim) {
        Map<String, List<VoxelBox>> byBone = new HashMap<>();
        boolean[] close = new boolean[1];
        NativeImage img = acquireImage(tex, close);
        if (img == null) return byBone;
        try {
            if (img.getWidth() < 64 || img.getHeight() < 64) return byBone;
            float d = 0.45f;
            // 1. HEAD (Hat overlay u=32, v=0)
            List<VoxelBox> head = new ArrayList<>();
            extrudeFace(img, head, 40, 8, 8, 8, -4f, 8f, -4f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d, true);
            extrudeFace(img, head, 56, 8, 8, 8,  4f, 8f,  4f, -1, 0, 0, 0, -1, 0, 0, 0, 1, d, true);
            extrudeFace(img, head, 32, 8, 8, 8, -4f, 8f,  4f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d, true);
            extrudeFace(img, head, 48, 8, 8, 8,  4f, 8f, -4f, 0, 0, 1, 0, -1, 0, 1, 0, 0, d, true);
            extrudeFace(img, head, 40, 0, 8, 8, -4f, 8f,  4f, 1, 0, 0, 0, 0, -1, 0, 1, 0, d, true);
            byBone.put("head", head);

            // 2. CHEST (upper 6 rows of Jacket 16,32)
            List<VoxelBox> chest = new ArrayList<>();
            extrudeFaceScaled(img, chest, 20, 36, 8, 6, -4.4f, 6.0f, -2.35f, 1.1f, 1.0f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d, true);
            extrudeFaceScaled(img, chest, 32, 36, 8, 6,  4.4f, 6.0f,  2.35f, 1.1f, 1.0f, -1, 0, 0, 0, -1, 0, 0, 0, 1, d, true);
            extrudeFaceScaled(img, chest, 16, 36, 4, 6, -4.4f, 6.0f,  2.35f, 1.175f, 1.0f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d, true);
            extrudeFaceScaled(img, chest, 28, 36, 4, 6,  4.4f, 6.0f, -2.35f, 1.175f, 1.0f, 0, 0, 1, 0, -1, 0, 1, 0, 0, d, true);
            byBone.put("chest", chest);

            // 3. SPINE (lower 6 rows of Jacket)
            List<VoxelBox> spine = new ArrayList<>();
            extrudeFaceScaled(img, spine, 20, 42, 8, 6, -4.1f, 6.0f, -2.25f, 1.025f, 1.0f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d, true);
            extrudeFaceScaled(img, spine, 32, 42, 8, 6,  4.1f, 6.0f,  2.25f, 1.025f, 1.0f, -1, 0, 0, 0, -1, 0, 0, 0, 1, d, true);
            extrudeFaceScaled(img, spine, 16, 42, 4, 6, -4.1f, 6.0f,  2.25f, 1.125f, 1.0f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d, true);
            extrudeFaceScaled(img, spine, 28, 42, 4, 6,  4.1f, 6.0f, -2.25f, 1.125f, 1.0f, 0, 0, 1, 0, -1, 0, 1, 0, 0, d, true);
            byBone.put("spine", spine);

            // 4. ARMS (Right sleeve 40,32 & Left sleeve 48,48)
            int aw = slim ? 3 : 4;
            float hw = aw * 0.5f;
            addArticulatedLimb(img, byBone, "arm_upper_right", "arm_lower_right", 40, 32, aw, hw, 1.6f, 0.0f, d);
            addArticulatedLimb(img, byBone, "arm_upper_left",  "arm_lower_left",  48, 48, aw, hw, 1.6f, 0.0f, d);

            // 5. LEGS (Right pants 0,32 & Left pants 0,48)
            addArticulatedLimb(img, byBone, "leg_upper_right", "leg_lower_right", 0, 32, 4, 2.0f, 0.0f, 0.0f, d);
            addArticulatedLimb(img, byBone, "leg_upper_left",  "leg_lower_left",  0, 48, 4, 2.0f, 0.0f, 0.0f, d);
        } finally {
            if (close[0]) img.close();
        }
        return byBone;
    }

    /** Builds 3D voxel overlay meshes in Minecraft vanilla ModelPart local coordinates (Y-down!) for QuestNpcRenderer. */
    private static Map<String, List<VoxelBox>> buildVanillaNpcMeshes(ResourceLocation tex) {
        Map<String, List<VoxelBox>> byPart = new HashMap<>();
        boolean[] close = new boolean[1];
        NativeImage img = acquireImage(tex, close);
        if (img == null) return byPart;
        try {
            if (img.getWidth() < 64 || img.getHeight() < 64) return byPart;
            float d = 0.42f;
            // Vanilla head ModelPart: x=[-4..4], y=[-8..0] (Y-down!), z=[-4..4] (front is -Z)
            List<VoxelBox> head = new ArrayList<>();
            extrudeFace(img, head, 40, 8, 8, 8, -4f, -8f, -4f, 1, 0, 0, 0, 1, 0, 0, 0, -1, d, false);
            extrudeFace(img, head, 56, 8, 8, 8,  4f, -8f,  4f, -1, 0, 0, 0, 1, 0, 0, 0, 1, d, false);
            extrudeFace(img, head, 32, 8, 8, 8, -4f, -8f,  4f, 0, 0, -1, 0, 1, 0, -1, 0, 0, d, false);
            extrudeFace(img, head, 48, 8, 8, 8,  4f, -8f, -4f, 0, 0, 1, 0, 1, 0, 1, 0, 0, d, false);
            extrudeFace(img, head, 40, 0, 8, 8, -4f, -8f,  4f, 1, 0, 0, 0, 0, -1, 0, -1, 0, d, false);
            byPart.put("head", head);

            // Vanilla body ModelPart: x=[-4..4], y=[0..12], z=[-2..2]
            List<VoxelBox> body = new ArrayList<>();
            extrudeFace(img, body, 20, 36, 8, 12, -4f, 0f, -2f, 1, 0, 0, 0, 1, 0, 0, 0, -1, d, false);
            extrudeFace(img, body, 32, 36, 8, 12,  4f, 0f,  2f, -1, 0, 0, 0, 1, 0, 0, 0, 1, d, false);
            extrudeFace(img, body, 16, 36, 4, 12, -4f, 0f,  2f, 0, 0, -1, 0, 1, 0, -1, 0, 0, d, false);
            extrudeFace(img, body, 28, 36, 4, 12,  4f, 0f, -2f, 0, 0, 1, 0, 1, 0, 1, 0, 0, d, false);
            byPart.put("body", body);

            // Right arm (-3..1, -2..10, -2..2) and Left arm (-1..3, -2..10, -2..2)
            byPart.put("rightArm", buildVanillaLimb(img, 40, 32, -3f, -2f, d));
            byPart.put("leftArm",  buildVanillaLimb(img, 48, 48, -1f, -2f, d));
            // Legs (-2..2, 0..12, -2..2)
            byPart.put("rightLeg", buildVanillaLimb(img, 0, 32, -2f, 0f, d));
            byPart.put("leftLeg",  buildVanillaLimb(img, 0, 48, -2f, 0f, d));
        } finally {
            if (close[0]) img.close();
        }
        return byPart;
    }

    private static List<VoxelBox> buildVanillaLimb(NativeImage img, int u0, int v0, float xMin, float yMin, float d) {
        List<VoxelBox> out = new ArrayList<>();
        float xMax = xMin + 4f;
        extrudeFace(img, out, u0 + 4,  v0 + 4, 4, 12, xMin, yMin, -2f, 1, 0, 0, 0, 1, 0, 0, 0, -1, d, false);
        extrudeFace(img, out, u0 + 12, v0 + 4, 4, 12, xMax, yMin,  2f, -1, 0, 0, 0, 1, 0, 0, 0, 1, d, false);
        extrudeFace(img, out, u0,      v0 + 4, 4, 12, xMin, yMin,  2f, 0, 0, -1, 0, 1, 0, -1, 0, 0, d, false);
        extrudeFace(img, out, u0 + 8,  v0 + 4, 4, 12, xMax, yMin, -2f, 0, 0, 1, 0, 1, 0, 1, 0, 0, d, false);
        return out;
    }

    private static void addArticulatedLimb(NativeImage img, Map<String, List<VoxelBox>> byBone,
                                           String upperBone, String lowerBone, int u0, int v0,
                                           int w, float hw, float upperTopY, float lowerTopY, float d) {
        List<VoxelBox> up = new ArrayList<>();
        extrudeFace(img, up, u0 + 4, v0 + 4, w, 6, -hw, upperTopY, -2.0f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d, true);
        extrudeFace(img, up, u0 + 4 + w + 4, v0 + 4, w, 6, hw, upperTopY, 2.0f, -1, 0, 0, 0, -1, 0, 0, 0, 1, d, true);
        extrudeFace(img, up, u0, v0 + 4, 4, 6, -hw, upperTopY, 2.0f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d, true);
        extrudeFace(img, up, u0 + 4 + w, v0 + 4, 4, 6, hw, upperTopY, -2.0f, 0, 0, 1, 0, -1, 0, 1, 0, 0, d, true);
        byBone.put(upperBone, up);

        List<VoxelBox> lo = new ArrayList<>();
        extrudeFace(img, lo, u0 + 4, v0 + 10, w, 6, -hw, lowerTopY, -2.0f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d, true);
        extrudeFace(img, lo, u0 + 4 + w + 4, v0 + 10, w, 6, hw, lowerTopY, 2.0f, -1, 0, 0, 0, -1, 0, 0, 0, 1, d, true);
        extrudeFace(img, lo, u0, v0 + 10, 4, 6, -hw, lowerTopY, 2.0f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d, true);
        extrudeFace(img, lo, u0 + 4 + w, v0 + 10, 4, 6, hw, lowerTopY, -2.0f, 0, 0, 1, 0, -1, 0, 1, 0, 0, d, true);
        byBone.put(lowerBone, lo);
    }

    private static void extrudeFace(NativeImage img, List<VoxelBox> out,
                                    int uStart, int vStart, int cols, int rows,
                                    float ox, float oy, float oz,
                                    float ux, float uy, float uz,
                                    float vx, float vy, float vz,
                                    float nx, float ny, float nz, float depth, boolean invertX) {
        extrudeFaceScaled(img, out, uStart, vStart, cols, rows, ox, oy, oz, 1.0f, 1.0f, ux, uy, uz, vx, vy, vz, nx, ny, nz, depth, invertX);
    }

    private static void extrudeFaceScaled(NativeImage img, List<VoxelBox> out,
                                          int uStart, int vStart, int cols, int rows,
                                          float ox, float oy, float oz, float su, float sv,
                                          float ux, float uy, float uz,
                                          float vx, float vy, float vz,
                                          float nx, float ny, float nz, float depth, boolean invertX) {
        int imgW = img.getWidth();
        int imgH = img.getHeight();
        int scaleX = Math.max(1, imgW / 64);
        int scaleY = Math.max(1, imgH / 64);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int px64 = uStart + c;
                int py64 = vStart + r;
                // Sample center of the proportional cell so both 64x64 AND 128x128 SkinCompositor textures work!
                int sampleX = Math.min(imgW - 1, px64 * scaleX + scaleX / 2);
                int sampleY = Math.min(imgH - 1, py64 * scaleY + scaleY / 2);
                if (sampleX < 0 || sampleY < 0) continue;
                int alpha = (img.getPixelRGBA(sampleX, sampleY) >>> 24) & 0xFF;
                if (alpha < 128) continue;

                float p0x = ox + c * su * ux + r * sv * vx;
                float p0y = oy + c * su * uy + r * sv * vy;
                float p0z = oz + c * su * uz + r * sv * vz;
                float p1x = p0x + su * ux + sv * vx + depth * nx;
                float p1y = p0y + su * uy + sv * vy + depth * ny;
                float p1z = p0z + su * uz + sv * vz + depth * nz;
                float xA = invertX ? -p0x : p0x;
                float xB = invertX ? -p1x : p1x;
                float ax0 = Math.min(xA, xB) / 16.0f;
                float ax1 = Math.max(xA, xB) / 16.0f;
                float ay0 = Math.min(p0y, p1y) / 16.0f;
                float ay1 = Math.max(p0y, p1y) / 16.0f;
                float az0 = Math.min(p0z, p1z) / 16.0f;
                float az1 = Math.max(p0z, p1z) / 16.0f;
                float u0 = (px64 + 0.1f) / 64.0f;
                float v0 = (py64 + 0.1f) / 64.0f;
                float u1 = (px64 + 0.9f) / 64.0f;
                float v1 = (py64 + 0.9f) / 64.0f;
                out.add(new VoxelBox(ax0, ay0, az0, ax1, ay1, az1, u0, v0, u1, v1));
            }
        }
    }

    public static void emitBoxes(VertexConsumer vc, Matrix4f m, Matrix3f n, List<VoxelBox> boxes, int light) {
        int ov = OverlayTexture.NO_OVERLAY;
        for (VoxelBox b : boxes) {
            quad(vc, m, n, b.x0, b.y0, b.z0, b.x1, b.y0, b.z0, b.x1, b.y1, b.z0, b.x0, b.y1, b.z0, 0, 0, -1, b.u0, b.v0, b.u1, b.v1, light, ov);
            quad(vc, m, n, b.x1, b.y0, b.z1, b.x0, b.y0, b.z1, b.x0, b.y1, b.z1, b.x1, b.y1, b.z1, 0, 0, 1, b.u0, b.v0, b.u1, b.v1, light, ov);
            quad(vc, m, n, b.x0, b.y0, b.z1, b.x0, b.y0, b.z0, b.x0, b.y1, b.z0, b.x0, b.y1, b.z1, -1, 0, 0, b.u0, b.v0, b.u1, b.v1, light, ov);
            quad(vc, m, n, b.x1, b.y0, b.z0, b.x1, b.y0, b.z1, b.x1, b.y1, b.z1, b.x1, b.y1, b.z0, 1, 0, 0, b.u0, b.v0, b.u1, b.v1, light, ov);
            quad(vc, m, n, b.x0, b.y1, b.z0, b.x1, b.y1, b.z0, b.x1, b.y1, b.z1, b.x0, b.y1, b.z1, 0, 1, 0, b.u0, b.v0, b.u1, b.v1, light, ov);
            quad(vc, m, n, b.x0, b.y0, b.z1, b.x1, b.y0, b.z1, b.x1, b.y0, b.z0, b.x0, b.y0, b.z0, 0, -1, 0, b.u0, b.v0, b.u1, b.v1, light, ov);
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
            for (int side : new int[]{-1, 1}) {
                emitColorBoxPx(vc, m, n, side * 3.8f, 6.0f, -1.6f, side * 5.6f, 7.6f, +0.2f, 206, 198, 180, light);
                emitColorBoxPx(vc, m, n, side * 5.0f, 7.2f, -2.6f, side * 6.4f, 9.2f, -0.8f, 234, 228, 214, light);
                emitColorBoxPx(vc, m, n, side * 5.3f, 8.8f, -4.0f, side * 6.3f, 10.6f, -2.4f, 248, 244, 236, light);
            }
        }
        if (f.faceBangs()) {
            // Swept anime bangs positioned cleanly above the eye band (y=5.4..7.9) and framing temples without colliding with Eyepatch
            emitColorBoxPx(vc, m, n, -3.95f, 5.45f, -4.68f, +3.95f, 7.90f, -4.02f, hr, hg, hb, light);
            emitColorBoxPx(vc, m, n, -3.85f, 2.35f, -4.76f, -0.55f, 5.85f, -4.02f, hrHi, hgHi, hbHi, light);
            emitColorBoxPx(vc, m, n, -2.30f, 1.55f, -4.72f, -0.95f, 3.05f, -4.02f, hrLo, hgLo, hbLo, light);
            emitColorBoxPx(vc, m, n, +3.45f, 2.50f, -4.62f, +4.22f, 6.20f, -3.92f, hr, hg, hb, light);
            emitColorBoxPx(vc, m, n, -4.22f, 2.60f, -4.55f, -3.55f, 6.20f, -3.85f, hrLo, hgLo, hbLo, light);
        }
        if (f.spikyHair()) {
            // Blended crown + sculpted anime spikes that wrap cleanly over the top/back of mod skins
            emitColorBoxPx(vc, m, n, -3.70f, 7.85f, -3.65f, +3.70f, 9.05f, +3.65f, hr, hg, hb, light);
            emitColorBoxPx(vc, m, n, -2.85f, 8.90f, -2.55f, -0.75f, 10.35f, -0.35f, hrHi, hgHi, hbHi, light);
            emitColorBoxPx(vc, m, n, +0.45f, 8.90f, -3.10f, +2.65f, 10.50f, -0.75f, hrHi, hgHi, hbHi, light);
            emitColorBoxPx(vc, m, n, -1.55f, 8.70f, +0.55f, +1.55f, 10.15f, +3.40f, hr, hg, hb, light);
            emitColorBoxPx(vc, m, n, -3.80f, 4.90f, +4.02f, +3.80f, 8.55f, +5.05f, hrLo, hgLo, hbLo, light);
        }
        if (f.beard()) {
            // Sleek anime jawline & tapered chin goatee (leaves eyes/cheeks crisp and readable)
            emitColorBoxPx(vc, m, n, -2.5f, 0.2f, -4.52f, +2.5f, 1.35f, -4.02f, hr, hg, hb, light);
            emitColorBoxPx(vc, m, n, -1.7f, -0.55f, -4.46f, +1.7f, 0.30f, -3.98f, hrLo, hgLo, hbLo, light);
            emitColorBoxPx(vc, m, n, -0.95f, -1.10f, -4.42f, +0.95f, -0.45f, -3.94f, hrHi, hgHi, hbHi, light);
            emitColorBoxPx(vc, m, n, -3.6f, 0.4f, -4.28f, -2.4f, 1.5f, -3.45f, hr, hg, hb, light);
            emitColorBoxPx(vc, m, n, +2.4f, 0.4f, -4.28f, +3.6f, 1.5f, -3.45f, hr, hg, hb, light);
        }
        if (f.eyepatch()) {
            // Slightly proud of bangs/skin so Zaraki eyepatch & gold rim never z-fight with hair or 3D face layers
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
        vc.vertex(m, x0, y0, z0).color(r, g, b, 255).uv(0f, 1f).overlayCoords(ov).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, 255).uv(1f, 1f).overlayCoords(ov).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, 255).uv(1f, 0f).overlayCoords(ov).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, 255).uv(0f, 0f).overlayCoords(ov).uv2(light).normal(n, nx, ny, nz).endVertex();
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float nx, float ny, float nz,
                             float u0, float v0, float u1, float v1, int light, int ov) {
        vc.vertex(m, x0, y0, z0).color(255, 255, 255, 255).uv(u0, v1).overlayCoords(ov).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x1, y1, z1).color(255, 255, 255, 255).uv(u1, v1).overlayCoords(ov).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(255, 255, 255, 255).uv(u1, v0).overlayCoords(ov).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(255, 255, 255, 255).uv(u0, v0).overlayCoords(ov).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
