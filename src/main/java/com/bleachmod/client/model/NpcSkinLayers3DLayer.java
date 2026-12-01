package com.bleachmod.client.model;

import com.bleachmod.entity.QuestNpcEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Adds 3D Voxel Skin Layers (Hat/Jacket/Sleeves/Pants extruded from each NPC's skin texture)
 * and signature 3D Bleach head accessories (eyepatch, beard, Hollow horns, spiky hair, bangs)
 * to all {@link QuestNpcEntity} models for visual unity with the Articulated Player!
 */
public final class NpcSkinLayers3DLayer extends RenderLayer<QuestNpcEntity, PlayerModel<QuestNpcEntity>> {
    public NpcSkinLayers3DLayer(RenderLayerParent<QuestNpcEntity, PlayerModel<QuestNpcEntity>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       QuestNpcEntity entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) return;
        PlayerModel<QuestNpcEntity> model = getParentModel();
        ResourceLocation tex = getTextureLocation(entity);
        Map<String, List<SkinLayers3DMeshBuilder.VoxelBox>> meshes = SkinLayers3DMeshBuilder.getVanillaNpcMeshes(tex);

        // 1. Extruded 3D Voxel Skin Layers on every body part
        if (!meshes.isEmpty()) {
            VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(tex));
            renderPartOverlay(poseStack, vc, model.head, meshes.get("head"), packedLight);
            renderPartOverlay(poseStack, vc, model.body, meshes.get("body"), packedLight);
            renderPartOverlay(poseStack, vc, model.rightArm, meshes.get("rightArm"), packedLight);
            renderPartOverlay(poseStack, vc, model.leftArm, meshes.get("leftArm"), packedLight);
            renderPartOverlay(poseStack, vc, model.rightLeg, meshes.get("rightLeg"), packedLight);
            renderPartOverlay(poseStack, vc, model.leftLeg, meshes.get("leftLeg"), packedLight);
        }

        // 2. Signature 3D Head Accessories for iconic Bleach NPCs
        SkinLayers3DMeshBuilder.HeadAccessoryFlags acc = accessoriesForNpc(entity.getNpcId());
        if (acc.any()) {
            poseStack.pushPose();
            model.head.translateAndRotate(poseStack);
            // Convert vanilla head Y-down space (y = -8..0) into Y-up head-pivot space (y = 0..8)
            poseStack.scale(-1.0F, -1.0F, 1.0F);
            VertexConsumer vcAcc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(SkinLayers3DMeshBuilder.WHITE_TEX));
            SkinLayers3DMeshBuilder.renderHeadAccessories(vcAcc, poseStack.last().pose(), poseStack.last().normal(), acc, packedLight);
            poseStack.popPose();
        }
    }

    private static void renderPartOverlay(PoseStack poseStack, VertexConsumer vc, ModelPart part,
                                          List<SkinLayers3DMeshBuilder.VoxelBox> boxes, int packedLight) {
        if (boxes == null || boxes.isEmpty()) return;
        poseStack.pushPose();
        part.translateAndRotate(poseStack);
        Matrix4f m = poseStack.last().pose();
        Matrix3f n = poseStack.last().normal();
        SkinLayers3DMeshBuilder.emitBoxes(vc, m, n, boxes, packedLight);
        poseStack.popPose();
    }

    /** Maps iconic Bleach NPC IDs to their signature 3D accessories & hair tones. */
    public static SkinLayers3DMeshBuilder.HeadAccessoryFlags accessoriesForNpc(String npcId) {
        if (npcId == null) return new SkinLayers3DMeshBuilder.HeadAccessoryFlags(false, false, false, false, false, -1);
        String id = npcId.toLowerCase(Locale.ROOT);
        return switch (id) {
            case "kenpachi" -> new SkinLayers3DMeshBuilder.HeadAccessoryFlags(false, false, true, false, true, 0x1A1B22);
            case "kyoraku" -> new SkinLayers3DMeshBuilder.HeadAccessoryFlags(false, true, false, true, true, 0x2B201E);
            case "ichigo", "ichigo_bankai", "ichigo_school" -> new SkinLayers3DMeshBuilder.HeadAccessoryFlags(false, false, true, false, false, 0xE67828);
            case "renji" -> new SkinLayers3DMeshBuilder.HeadAccessoryFlags(false, false, true, false, false, 0xB82234);
            case "hitsugaya" -> new SkinLayers3DMeshBuilder.HeadAccessoryFlags(false, false, true, false, false, 0xDCE6F2);
            case "grimmjow" -> new SkinLayers3DMeshBuilder.HeadAccessoryFlags(false, false, true, false, false, 0x3A88E8);
            case "ulquiorra" -> new SkinLayers3DMeshBuilder.HeadAccessoryFlags(true, true, false, false, false, 0x161822);
            case "nel", "nnoitra", "starrk" -> new SkinLayers3DMeshBuilder.HeadAccessoryFlags(true, true, false, false, false, 0x242834);
            case "rukia", "byakuya", "aizen", "aizen_sealed", "aizen_hogyoku", "uryuu" ->
                    new SkinLayers3DMeshBuilder.HeadAccessoryFlags(false, true, false, false, false, 0x1E202C);
            case "yoruichi" -> new SkinLayers3DMeshBuilder.HeadAccessoryFlags(false, true, false, false, false, 0x5A2E7A);
            default -> new SkinLayers3DMeshBuilder.HeadAccessoryFlags(false, false, false, false, false, -1);
        };
    }
}
