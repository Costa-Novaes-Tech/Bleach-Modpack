package com.labd.spearqa;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

import javax.annotation.Nullable;

public class HumanoidDummyRenderer extends GeoEntityRenderer<HumanoidDummyEntity> {
    public HumanoidDummyRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GeoModel<>() {
            private final String modelVer = System.getProperty("labd.humanoidQa.version", "gate_b_humanoid_v1");
            private final ResourceLocation model = new ResourceLocation(LabDSpearQaMod.MOD_ID, "geo/ag_d_" + modelVer + ".geo.json");
            private final ResourceLocation tex = new ResourceLocation(LabDSpearQaMod.MOD_ID, "textures/entity/ag_d_" + modelVer + ".png");
            private final ResourceLocation anim = new ResourceLocation(LabDSpearQaMod.MOD_ID, "animations/ag_d_" + modelVer + ".animation.json");

            @Override
            public ResourceLocation getModelResource(HumanoidDummyEntity animatable) {
                return model;
            }

            @Override
            public ResourceLocation getTextureResource(HumanoidDummyEntity animatable) {
                return tex;
            }

            @Override
            public ResourceLocation getAnimationResource(HumanoidDummyEntity animatable) {
                return anim;
            }
        });
        this.shadowRadius = 0.42f;

        // Native GeckoLib 4.8.4 BlockAndItemGeoLayer attaching real vanilla Minecraft Items & Blocks to hand sockets
        addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Nullable
            @Override
            protected ItemStack getStackForBone(GeoBone bone, HumanoidDummyEntity animatable) {
                if ("socket_weapon_right".equals(bone.getName())) {
                    ItemStack st = animatable.getMainHandItem();
                    return st.isEmpty() ? null : st;
                }
                if ("socket_weapon_left".equals(bone.getName())) {
                    ItemStack st = animatable.getOffhandItem();
                    return st.isEmpty() ? null : st;
                }
                return null;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, HumanoidDummyEntity animatable) {
                return "socket_weapon_left".equals(bone.getName())
                        ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                        : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            }

            @Override
            protected void renderStackForBone(
                    PoseStack poseStack,
                    GeoBone bone,
                    ItemStack stack,
                    HumanoidDummyEntity animatable,
                    MultiBufferSource bufferSource,
                    float partialTick,
                    int packedLight,
                    int packedOverlay
            ) {
                poseStack.pushPose();
                // Align Minecraft vanilla third-person item orientation cleanly to articulated hand socket (-Z forward)
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0f));
                if (stack.is(Items.TRIDENT)) {
                    // Vanilla trident_in_hand points +Y (same upright axis as iron_sword); -90 XP aligns prongs forward!
                    poseStack.translate(0.0, 0.14, -0.04);
                } else if (stack.is(Items.POTION)) {
                    // Keep Healing Potion upright in palm & rotated 35 deg Y so glass + red liquid stay wide & clearly visible in BOTH 3/4 and profile!
                    poseStack.translate(0.0, 0.11, -0.04);
                    poseStack.mulPose(Axis.XP.rotationDegrees(18.0f));
                    poseStack.mulPose(Axis.YP.rotationDegrees(35.0f));
                } else if (stack.isEdible()) {
                    // Angle flat food sprite (Apple/Steak) 35 deg Y so the icon itself is readable from BOTH 3/4 and profile right at the mouth!
                    poseStack.translate(0.0, 0.08, -0.02);
                    poseStack.mulPose(Axis.YP.rotationDegrees(35.0f));
                } else if (stack.getItem() instanceof BlockItem) {
                    poseStack.translate(0.0, 0.08, -0.05);
                } else {
                    poseStack.translate(0.0, 0.06, -0.04);
                }
                super.renderStackForBone(poseStack, bone, stack, animatable, bufferSource, partialTick, packedLight, packedOverlay);
                poseStack.popPose();
            }
        });
    }
}
