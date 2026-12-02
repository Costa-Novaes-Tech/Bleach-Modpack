package com.bleachmod.client.model;

import com.bleachmod.client.appearance.AppearanceClient;
import com.bleachmod.client.compat.OculusShadowState;
import com.bleachmod.common.appearance.AppearanceData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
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

import java.util.Map;

/**
 * Mirrors greedy-meshed Articulated Skin Layers 3D + 5 modular 3D Head Accessories onto the vanilla
 * {@link PlayerModel} during legacy cinematics / when {@code Modelo 3D v7} is OFF.
 * Onda 4A optimized: skips Oculus Shadow Pass and applies 28m/48m distance LOD.
 */
public final class VanillaPlayerSkinLayers3DLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final double SKIN3D_LOD_DIST_SQR = 28.0 * 28.0;
    private static final double ACC3D_LOD_DIST_SQR = 48.0 * 48.0;

    public VanillaPlayerSkinLayers3DLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || player.isSpectator() || OculusShadowState.isShadowPass()) return;
        double distSqr = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .distanceToSqr(player.getX(), player.getY(), player.getZ());
        if (distSqr > ACC3D_LOD_DIST_SQR) return;

        AppearanceData look = AppearanceClient.activeLook(player);
        boolean enable3d = (look == null || look.skinLayers3d()) && distSqr <= SKIN3D_LOD_DIST_SQR;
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
            Map<String, SkinLayers3DMeshBuilder.SkinQuad[]> meshes = SkinLayers3DMeshBuilder.getVanillaNpcMeshes(tex);
            if (!meshes.isEmpty()) {
                VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(tex));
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
                                   SkinLayers3DMeshBuilder.SkinQuad[] quads, int packedLight) {
        if (quads == null || quads.length == 0) return;
        poseStack.pushPose();
        part.translateAndRotate(poseStack);
        Matrix4f m = poseStack.last().pose();
        Matrix3f n = poseStack.last().normal();
        SkinLayers3DMeshBuilder.emitQuads(vc, m, n, quads, packedLight);
        poseStack.popPose();
    }
}
