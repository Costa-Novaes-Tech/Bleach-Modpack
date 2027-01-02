package com.bleachmod.client.sphere;

import com.bleachmod.Reference;
import com.bleachmod.common.quest.ReishukakuItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/**
 * The faceted orb with its crane. In third person it stays upright whatever the arm does, and moves between the two
 * hands while it is used; the inventory keeps the flat icon (see models/item/reishukaku.json).
 */
public final class SphereItemRenderer extends GeoItemRenderer<ReishukakuItem> {
    public SphereItemRenderer() {
        super(new GeoModel<ReishukakuItem>() {
            @Override public ResourceLocation getModelResource(ReishukakuItem item) { return Reference.id("geo/item/reishukaku.geo.json"); }
            @Override public ResourceLocation getTextureResource(ReishukakuItem item) { return Reference.id("textures/item/geo/reishukaku.png"); }
            @Override public ResourceLocation getAnimationResource(ReishukakuItem item) { return Reference.id("animations/item/reishukaku.animation.json"); }
        });
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        boolean left = context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        if (!left && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
            super.renderByItem(stack, context, pose, buffers, light, overlay);
            return;
        }
        boolean used = used(stack);
        float side = left ? -1 : 1;
        // The arm angles of the pose: the item pose when carried, the two-handed one when used.
        float pitch = used ? -52 : -18, yaw = used ? -9 * side : 0;
        Quaternionf arm = Axis.YP.rotationDegrees(yaw).mul(Axis.XP.rotationDegrees(pitch));
        Quaternionf hand = Axis.XP.rotationDegrees(-90).mul(Axis.YP.rotationDegrees(180));
        Quaternionf upright = hand.conjugate(new Quaternionf()).mul(arm.conjugate(new Quaternionf())).mul(Axis.XP.rotationDegrees(180));
        pose.pushPose();
        pose.translate(.5F, .5F, .5F);
        if (used) pose.translate(-4.69F / 16 * side, -1.62F / 16, -.72F / 16);
        else pose.translate(0, .5F / 16, -1.6F / 16);
        pose.mulPose(upright);
        float scale = used ? 1F : .8F;
        pose.scale(scale, scale, scale);
        pose.translate(-.5F, -.5F, -.5F);
        super.renderByItem(stack, context, pose, buffers, used ? LightTexture.FULL_BRIGHT : light, overlay);
        pose.popPose();
    }

    private static boolean used(ItemStack stack) {
        var level = Minecraft.getInstance().level;
        if (level != null) for (var player : level.players()) if (player.isUsingItem() && player.getUseItem() == stack) return true;
        return false;
    }
}
