package com.bleachmod.client.model;

import com.bleachmod.client.compat.OculusShadowState;
import com.bleachmod.entity.QuestNpcEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Adds greedy-meshed 3D Voxel Skin Layers & signature 3D Bleach head accessories to all {@link QuestNpcEntity}.
 * Onda 4A optimized: skips micro-voxel layers during Oculus Shadow Pass & beyond 28m LOD distance,
 * and caches per-NPC accessory flags with zero per-frame allocations.
 */
public final class NpcSkinLayers3DLayer extends RenderLayer<QuestNpcEntity, PlayerModel<QuestNpcEntity>> {
    private static final double SKIN3D_LOD_DIST_SQR = 28.0 * 28.0;
    private static final double ACC3D_LOD_DIST_SQR = 48.0 * 48.0;
    private static final Map<String, SkinLayers3DMeshBuilder.HeadAccessoryFlags> NPC_ACC_CACHE = new HashMap<>();

    public NpcSkinLayers3DLayer(RenderLayerParent<QuestNpcEntity, PlayerModel<QuestNpcEntity>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       QuestNpcEntity entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible() || OculusShadowState.isShadowPass()) return;
        Minecraft mc = Minecraft.getInstance();
        double distSqr = mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(entity.getX(), entity.getY(), entity.getZ());
        if (distSqr > ACC3D_LOD_DIST_SQR) return;

        PlayerModel<QuestNpcEntity> model = getParentModel();

        // 1. Greedy-meshed 3D Skin Layers (sub-pixel beyond 28m, so cull cleanly!)
        if (distSqr <= SKIN3D_LOD_DIST_SQR) {
            ResourceLocation tex = getTextureLocation(entity);
            Map<String, SkinLayers3DMeshBuilder.SkinQuad[]> meshes = SkinLayers3DMeshBuilder.getVanillaNpcMeshes(tex);
            if (!meshes.isEmpty()) {
                VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(tex));
                renderPartOverlay(poseStack, vc, model.head, meshes.get("head"), packedLight);
                renderPartOverlay(poseStack, vc, model.body, meshes.get("body"), packedLight);
                renderPartOverlay(poseStack, vc, model.rightArm, meshes.get("rightArm"), packedLight);
                renderPartOverlay(poseStack, vc, model.leftArm, meshes.get("leftArm"), packedLight);
                renderPartOverlay(poseStack, vc, model.rightLeg, meshes.get("rightLeg"), packedLight);
                renderPartOverlay(poseStack, vc, model.leftLeg, meshes.get("leftLeg"), packedLight);
            }
        }

        // 2. Signature 3D Head Accessories for iconic Bleach NPCs (cached, zero allocations!)
        SkinLayers3DMeshBuilder.HeadAccessoryFlags acc = accessoriesForNpc(entity.getNpcId());
        if (acc.any()) {
            poseStack.pushPose();
            model.head.translateAndRotate(poseStack);
            poseStack.scale(-1.0F, -1.0F, 1.0F);
            VertexConsumer vcAcc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(SkinLayers3DMeshBuilder.WHITE_TEX));
            SkinLayers3DMeshBuilder.renderHeadAccessories(vcAcc, poseStack.last().pose(), poseStack.last().normal(), acc, packedLight);
            poseStack.popPose();
        }
    }

    private static void renderPartOverlay(PoseStack poseStack, VertexConsumer vc, ModelPart part,
                                          SkinLayers3DMeshBuilder.SkinQuad[] quads, int packedLight) {
        if (quads == null || quads.length == 0) return;
        poseStack.pushPose();
        part.translateAndRotate(poseStack);
        Matrix4f m = poseStack.last().pose();
        Matrix3f n = poseStack.last().normal();
        SkinLayers3DMeshBuilder.emitQuads(vc, m, n, quads, packedLight);
        poseStack.popPose();
    }

    public static SkinLayers3DMeshBuilder.HeadAccessoryFlags accessoriesForNpc(String npcId) {
        if (npcId == null || npcId.isEmpty()) return SkinLayers3DMeshBuilder.HeadAccessoryFlags.NONE;
        return NPC_ACC_CACHE.computeIfAbsent(npcId, raw -> {
            String id = raw.toLowerCase(Locale.ROOT);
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
                default -> SkinLayers3DMeshBuilder.HeadAccessoryFlags.NONE;
            };
        });
    }
}
