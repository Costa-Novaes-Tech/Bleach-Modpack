package com.bleachmod.client.model;

import com.bleachmod.client.appearance.AppearanceClient;
import com.bleachmod.common.appearance.AppearanceData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Map;

/**
 * Mirrors Articulated Skin Layers 3D + 5 modular 3D Head Accessories onto the vanilla {@link PlayerModel}
 * so the player's 3D hair, horns, eyepatch, beard, and 3D skin layers remain visible during legacy
 * Bankai/Vollständig cinematics and when {@code Modelo 3D v7} is toggled OFF.
 */
public final class VanillaPlayerSkinLayers3DLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public VanillaPlayerSkinLayers3DLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || player.isSpectator()) return;
        AppearanceData look = AppearanceClient.activeLook(player);
        boolean enable3d = look == null || look.skinLayers3d();
        SkinLayers3DMeshBuilder.HeadAccessoryFlags acc = SkinLayers3DMeshBuilder.HeadAccessoryFlags.fromAppearance(look);
        if (!enable3d && !acc.any()) return;

        PlayerModel<AbstractClientPlayer> model = getParentModel();
        ItemStack headSt = player.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack chestSt = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack legsSt = player.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack feetSt = player.getItemBySlot(EquipmentSlot.FEET);
        boolean chestBlocked = !chestSt.isEmpty() && !chestSt.is(Items.ELYTRA);

        if (enable3d) {
            ResourceLocation tex = player.getSkinTextureLocation();
            Map<String, List<SkinLayers3DMeshBuilder.VoxelBox>> meshes = SkinLayers3DMeshBuilder.getVanillaNpcMeshes(tex);
            if (!meshes.isEmpty()) {
                VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(tex));
                // Suppress Hat 3D extrusion when 3D Spiky Hair or Bangs cover the head to avoid z-conflict
                boolean suppressHat = acc.spikyHair() || acc.faceBangs();
                if (headSt.isEmpty() && !suppressHat) renderPart(poseStack, vc, model.head, meshes.get("head"), packedLight);
                if (!chestBlocked) {
                    renderPart(poseStack, vc, model.body, meshes.get("body"), packedLight);
                    renderPart(poseStack, vc, model.rightArm, meshes.get("rightArm"), packedLight);
                    renderPart(poseStack, vc, model.leftArm, meshes.get("leftArm"), packedLight);
                }
                if (legsSt.isEmpty() && feetSt.isEmpty()) {
                    renderPart(poseStack, vc, model.rightLeg, meshes.get("rightLeg"), packedLight);
                    renderPart(poseStack, vc, model.leftLeg, meshes.get("leftLeg"), packedLight);
                }
            }
        }

        if (acc.any() && headSt.isEmpty()) {
            poseStack.pushPose();
            model.head.translateAndRotate(poseStack);
            poseStack.scale(-1.0F, -1.0F, 1.0F);
            VertexConsumer vcAcc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(SkinLayers3DMeshBuilder.WHITE_TEX));
            SkinLayers3DMeshBuilder.renderHeadAccessories(vcAcc, poseStack.last().pose(), poseStack.last().normal(), acc, packedLight);
            poseStack.popPose();
        }
    }

    private static void renderPart(PoseStack poseStack, VertexConsumer vc, ModelPart part,
                                   List<SkinLayers3DMeshBuilder.VoxelBox> boxes, int packedLight) {
        if (boxes == null || boxes.isEmpty()) return;
        poseStack.pushPose();
        part.translateAndRotate(poseStack);
        Matrix4f m = poseStack.last().pose();
        Matrix3f n = poseStack.last().normal();
        SkinLayers3DMeshBuilder.emitBoxes(vc, m, n, boxes, packedLight);
        poseStack.popPose();
    }
}
