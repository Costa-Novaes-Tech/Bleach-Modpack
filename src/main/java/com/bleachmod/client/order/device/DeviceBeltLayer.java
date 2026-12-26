package com.bleachmod.client.order.device;

import com.bleachmod.init.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The closed device on the belt while it sits in the hotbar and is not held. Only the local player: other players'
 * hotbars are not synced to the client.
 */
public final class DeviceBeltLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public DeviceBeltLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    private static ItemStack stowed(AbstractClientPlayer player) {
        if (player != Minecraft.getInstance().player || player.isInvisible() || player.isSpectator()) return ItemStack.EMPTY;
        if (player.getMainHandItem().is(ModItems.DENREISHINKI.get())
                || player.getOffhandItem().is(ModItems.DENREISHINKI.get())) return ItemStack.EMPTY;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ModItems.DENREISHINKI.get())) return stack;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        ItemStack stack = stowed(player);
        if (stack.isEmpty()) return;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        // Front right of the waist: the hanging arm would hide the side of the hip.
        pose.translate(-2.4F / 16.0F, 13.0F / 16.0F, -2.6F / 16.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        pose.scale(0.55F, 0.55F, 0.55F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light,
                OverlayTexture.NO_OVERLAY, pose, buffers, player.level(), player.getId());
        pose.popPose();
    }
}
