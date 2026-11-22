package com.labd.spearqa;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gate E — Opt-In Articulated Skin Layers 3D Prototype for the 20-Bone Humanoid Rig (v7).
 *
 * Reads standard 64x64 Minecraft player skin overlay regions (Hat, Jacket, Sleeves, Pants)
 * and extrudes opaque pixels into real 3D voxel quads (0.45 px depth) segmented per articulated bone:
 *   - head             -> Hat (32,0)
 *   - chest / spine    -> Jacket (16,32) split cleanly at mid-torso (y=0..5 chest, y=6..11 spine)
 *   - arm_upper/lower  -> Sleeves (40,32 / 48,48) split cleanly at elbow (supports Classic 4px & Slim 3px!)
 *   - leg_upper/lower  -> Pants (0,32 / 0,48) split cleanly at knee
 *
 * Zero compile-time dependency on `skinlayers3d` (safe when mod is absent), respects per-piece toggles,
 * automatically hides pieces covered by equipped vanilla armor (0 z-fighting), and re-binds the entity's
 * active GeckoLib BufferBuilder before returning!
 */
public class ArticulatedSkinLayers3DLayer extends GeoRenderLayer<HumanoidDummyEntity> {
    public static volatile boolean ENABLED = false;
    public static volatile boolean ENABLE_HEAD = true;
    public static volatile boolean ENABLE_TORSO = true;
    public static volatile boolean ENABLE_ARMS = true;
    public static volatile boolean ENABLE_LEGS = true;
    public static volatile boolean SLIM_ARMS = false;
    public static volatile ResourceLocation OVERLAY_TEX =
            new ResourceLocation(LabDSpearQaMod.MOD_ID, "textures/entity/ag_d_gate_e_skin_classic_64.png");

    private record VoxelBox(float x0, float y0, float z0, float x1, float y1, float z1, float u0, float v0, float u1, float v1) {}

    private static final Map<String, Map<String, List<VoxelBox>>> CACHE = new HashMap<>();

    public ArticulatedSkinLayers3DLayer(GeoRenderer<HumanoidDummyEntity> renderer) {
        super(renderer);
    }

    private static Map<String, List<VoxelBox>> getOrBuildMeshes(ResourceLocation tex, boolean slim) {
        String key = tex.toString() + "|" + (slim ? "slim" : "classic");
        return CACHE.computeIfAbsent(key, k -> buildMeshes(tex, slim));
    }

    private static Map<String, List<VoxelBox>> buildMeshes(ResourceLocation tex, boolean slim) {
        Map<String, List<VoxelBox>> byBone = new HashMap<>();
        try {
            var opt = Minecraft.getInstance().getResourceManager().getResource(tex);
            if (opt.isEmpty()) return byBone;
            try (InputStream is = opt.get().open(); NativeImage img = NativeImage.read(is)) {
                float d = 0.45f; // 3D voxel extrusion thickness (in model pixels)
                // 1. HEAD (Hat overlay at u=32, v=0, box 8x8x8 centered on head pivot [0,24,0] -> y=[0..8] above pivot)
                List<VoxelBox> headBoxes = new ArrayList<>();
                extrudeFace(img, headBoxes, 40, 8, 8, 8, -4f, 8f, -4f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d); // Front (-Z)
                extrudeFace(img, headBoxes, 56, 8, 8, 8,  4f, 8f,  4f, -1, 0, 0, 0, -1, 0, 0, 0,  1, d); // Back (+Z)
                extrudeFace(img, headBoxes, 32, 8, 8, 8, -4f, 8f,  4f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d); // Right (-X geo)
                extrudeFace(img, headBoxes, 48, 8, 8, 8,  4f, 8f, -4f, 0, 0,  1, 0, -1, 0,  1, 0, 0, d); // Left (+X geo)
                extrudeFace(img, headBoxes, 40, 0, 8, 8, -4f, 8f,  4f, 1, 0, 0, 0,  0, -1, 0,  1, 0, d); // Top (+Y)
                byBone.put("head", headBoxes);

                // 2. CHEST (upper 6 rows of Jacket 16,32 -> y=[0..6] relative to chest pivot [0,18,0], width 8.8 -> scaleX 1.1, depth 4.6 -> z=±2.35)
                List<VoxelBox> chestBoxes = new ArrayList<>();
                extrudeFaceScaled(img, chestBoxes, 20, 36, 8, 6, -4.4f, 6.0f, -2.35f, 1.1f, 1.0f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d);
                extrudeFaceScaled(img, chestBoxes, 32, 36, 8, 6,  4.4f, 6.0f,  2.35f, 1.1f, 1.0f, -1, 0, 0, 0, -1, 0, 0, 0,  1, d);
                extrudeFaceScaled(img, chestBoxes, 16, 36, 4, 6, -4.4f, 6.0f,  2.35f, 1.175f, 1.0f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d);
                extrudeFaceScaled(img, chestBoxes, 28, 36, 4, 6,  4.4f, 6.0f, -2.35f, 1.175f, 1.0f, 0, 0,  1, 0, -1, 0,  1, 0, 0, d);
                byBone.put("chest", chestBoxes);

                // 3. SPINE (lower 6 rows of Jacket -> y=[0..6] relative to spine pivot [0,12,0])
                List<VoxelBox> spineBoxes = new ArrayList<>();
                extrudeFaceScaled(img, spineBoxes, 20, 42, 8, 6, -4.1f, 6.0f, -2.25f, 1.025f, 1.0f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d);
                extrudeFaceScaled(img, spineBoxes, 32, 42, 8, 6,  4.1f, 6.0f,  2.25f, 1.025f, 1.0f, -1, 0, 0, 0, -1, 0, 0, 0,  1, d);
                extrudeFaceScaled(img, spineBoxes, 16, 42, 4, 6, -4.1f, 6.0f,  2.25f, 1.125f, 1.0f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d);
                extrudeFaceScaled(img, spineBoxes, 28, 42, 4, 6,  4.1f, 6.0f, -2.25f, 1.125f, 1.0f, 0, 0,  1, 0, -1, 0,  1, 0, 0, d);
                byBone.put("spine", spineBoxes);

                // 4. ARMS (Right sleeve 40,32 & Left sleeve 48,48; split at elbow: rows 0..5 upper, rows 6..11 lower!)
                int aw = slim ? 3 : 4;
                float hw = aw * 0.5f;
                addLimbOverlay(img, byBone, "arm_upper_right", "arm_lower_right", 40, 32, aw, hw, 1.6f, 0.0f, d);
                addLimbOverlay(img, byBone, "arm_upper_left",  "arm_lower_left",  48, 48, aw, hw, 1.6f, 0.0f, d);

                // 5. LEGS (Right pants 0,32 & Left pants 0,48; split at knee: rows 0..5 upper, rows 6..11 lower!)
                addLimbOverlay(img, byBone, "leg_upper_right", "leg_lower_right", 0, 32, 4, 2.0f, 0.0f, 0.0f, d);
                addLimbOverlay(img, byBone, "leg_upper_left",  "leg_lower_left",  0, 48, 4, 2.0f, 0.0f, 0.0f, d);
            }
        } catch (Exception ignored) {
        }
        return byBone;
    }

    private static void addLimbOverlay(NativeImage img, Map<String, List<VoxelBox>> byBone,
                                       String upperBone, String lowerBone, int u0, int v0,
                                       int w, float hw, float upperTopY, float lowerTopY, float d) {
        // Upper 6 rows (y = upperTopY down to upperTopY - 6)
        List<VoxelBox> up = new ArrayList<>();
        extrudeFace(img, up, u0 + 4, v0 + 4, w, 6, -hw, upperTopY, -2.0f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d);
        extrudeFace(img, up, u0 + 4 + w + 4, v0 + 4, w, 6, hw, upperTopY, 2.0f, -1, 0, 0, 0, -1, 0, 0, 0, 1, d);
        extrudeFace(img, up, u0, v0 + 4, 4, 6, -hw, upperTopY, 2.0f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d);
        extrudeFace(img, up, u0 + 4 + w, v0 + 4, 4, 6, hw, upperTopY, -2.0f, 0, 0, 1, 0, -1, 0, 1, 0, 0, d);
        byBone.put(upperBone, up);

        // Lower 6 rows (y = lowerTopY down to lowerTopY - 6)
        List<VoxelBox> lo = new ArrayList<>();
        extrudeFace(img, lo, u0 + 4, v0 + 10, w, 6, -hw, lowerTopY, -2.0f, 1, 0, 0, 0, -1, 0, 0, 0, -1, d);
        extrudeFace(img, lo, u0 + 4 + w + 4, v0 + 10, w, 6, hw, lowerTopY, 2.0f, -1, 0, 0, 0, -1, 0, 0, 0, 1, d);
        extrudeFace(img, lo, u0, v0 + 10, 4, 6, -hw, lowerTopY, 2.0f, 0, 0, -1, 0, -1, 0, -1, 0, 0, d);
        extrudeFace(img, lo, u0 + 4 + w, v0 + 10, 4, 6, hw, lowerTopY, -2.0f, 0, 0, 1, 0, -1, 0, 1, 0, 0, d);
        byBone.put(lowerBone, lo);
    }

    private static void extrudeFace(NativeImage img, List<VoxelBox> out,
                                    int uStart, int vStart, int cols, int rows,
                                    float ox, float oy, float oz,
                                    float ux, float uy, float uz,
                                    float vx, float vy, float vz,
                                    float nx, float ny, float nz, float depth) {
        extrudeFaceScaled(img, out, uStart, vStart, cols, rows, ox, oy, oz, 1.0f, 1.0f, ux, uy, uz, vx, vy, vz, nx, ny, nz, depth);
    }

    private static void extrudeFaceScaled(NativeImage img, List<VoxelBox> out,
                                          int uStart, int vStart, int cols, int rows,
                                          float ox, float oy, float oz, float su, float sv,
                                          float ux, float uy, float uz,
                                          float vx, float vy, float vz,
                                          float nx, float ny, float nz, float depth) {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int px = uStart + c;
                int py = vStart + r;
                if (px < 0 || py < 0 || px >= img.getWidth() || py >= img.getHeight()) continue;
                int rgba = img.getPixelRGBA(px, py);
                int alpha = (rgba >>> 24) & 0xFF;
                if (alpha < 128) continue;

                float p0x = ox + c * su * ux + r * sv * vx;
                float p0y = oy + c * su * uy + r * sv * vy;
                float p0z = oz + c * su * uz + r * sv * vz;
                float p1x = p0x + su * ux + sv * vx + depth * nx;
                float p1y = p0y + su * uy + sv * vy + depth * ny;
                float p1z = p0z + su * uz + sv * vz + depth * nz;
                // Convert model pixels (1/16 block) and invert X_geo -> X_gl (-X)!
                float ax0 = Math.min(-p0x, -p1x) / 16.0f;
                float ax1 = Math.max(-p0x, -p1x) / 16.0f;
                float ay0 = Math.min(p0y, p1y) / 16.0f;
                float ay1 = Math.max(p0y, p1y) / 16.0f;
                float az0 = Math.min(p0z, p1z) / 16.0f;
                float az1 = Math.max(p0z, p1z) / 16.0f;
                float u0 = (px + 0.1f) / 64.0f;
                float v0 = (py + 0.1f) / 64.0f;
                float u1 = (px + 0.9f) / 64.0f;
                float v1 = (py + 0.9f) / 64.0f;
                out.add(new VoxelBox(ax0, ay0, az0, ax1, ay1, az1, u0, v0, u1, v1));
            }
        }
    }

    @Override
    public void renderForBone(PoseStack poseStack, HumanoidDummyEntity animatable, GeoBone bone,
                              RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                              float partialTick, int packedLight, int packedOverlay) {
        if (!ENABLED) return;
        String name = bone.getName();

        // Per-piece opt-in toggles + automatic suppression when covered by equipped armor (ZERO z-fighting!)
        if ("head".equals(name)) {
            if (!ENABLE_HEAD || !animatable.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) return;
        } else if ("chest".equals(name) || "spine".equals(name)) {
            var chestItem = animatable.getItemBySlot(EquipmentSlot.CHEST);
            if (!ENABLE_TORSO || (!chestItem.isEmpty() && !chestItem.is(Items.ELYTRA))) return;
        } else if (name.startsWith("arm_")) {
            var chestItem = animatable.getItemBySlot(EquipmentSlot.CHEST);
            if (!ENABLE_ARMS || (!chestItem.isEmpty() && !chestItem.is(Items.ELYTRA))) return;
        } else if (name.startsWith("leg_")) {
            if (!ENABLE_LEGS || !animatable.getItemBySlot(EquipmentSlot.LEGS).isEmpty() || !animatable.getItemBySlot(EquipmentSlot.FEET).isEmpty()) return;
        } else {
            return;
        }

        List<VoxelBox> boxes = getOrBuildMeshes(OVERLAY_TEX, SLIM_ARMS).get(name);
        if (boxes == null || boxes.isEmpty()) return;

        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(OVERLAY_TEX));
        poseStack.pushPose();
        // Translate from model origin back to this bone's exact pivot point (GeckoLib 4.8.4 renderForBone convention!)
        poseStack.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
        Matrix4f mat = poseStack.last().pose();
        Matrix3f nrm = poseStack.last().normal();
        for (VoxelBox b : boxes) {
            emitBox(vc, mat, nrm, b, packedLight);
        }
        poseStack.popPose();

        // CRITICAL GeckoLib 4.8.4 rule: re-bind entity renderType so subsequent bones render the character skin!
        bufferSource.getBuffer(renderType);
    }

    private static void emitBox(VertexConsumer vc, Matrix4f m, Matrix3f n, VoxelBox b, int light) {
        int ov = OverlayTexture.NO_OVERLAY;
        // Front (-Z)
        quad(vc, m, n, b.x0, b.y0, b.z0, b.x1, b.y0, b.z0, b.x1, b.y1, b.z0, b.x0, b.y1, b.z0, 0, 0, -1, b.u0, b.v0, b.u1, b.v1, light, ov);
        // Back (+Z)
        quad(vc, m, n, b.x1, b.y0, b.z1, b.x0, b.y0, b.z1, b.x0, b.y1, b.z1, b.x1, b.y1, b.z1, 0, 0, 1, b.u0, b.v0, b.u1, b.v1, light, ov);
        // Left (-X)
        quad(vc, m, n, b.x0, b.y0, b.z1, b.x0, b.y0, b.z0, b.x0, b.y1, b.z0, b.x0, b.y1, b.z1, -1, 0, 0, b.u0, b.v0, b.u1, b.v1, light, ov);
        // Right (+X)
        quad(vc, m, n, b.x1, b.y0, b.z0, b.x1, b.y0, b.z1, b.x1, b.y1, b.z1, b.x1, b.y1, b.z0, 1, 0, 0, b.u0, b.v0, b.u1, b.v1, light, ov);
        // Top (+Y)
        quad(vc, m, n, b.x0, b.y1, b.z0, b.x1, b.y1, b.z0, b.x1, b.y1, b.z1, b.x0, b.y1, b.z1, 0, 1, 0, b.u0, b.v0, b.u1, b.v1, light, ov);
        // Bottom (-Y)
        quad(vc, m, n, b.x0, b.y0, b.z1, b.x1, b.y0, b.z1, b.x1, b.y0, b.z0, b.x0, b.y0, b.z0, 0, -1, 0, b.u0, b.v0, b.u1, b.v1, light, ov);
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
