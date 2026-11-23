package com.labd.spearqa;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeableArmorItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

public class HumanoidDummyRenderer extends GeoEntityRenderer<HumanoidDummyEntity> {
    private static final ResourceLocation ELYTRA_TEX = new ResourceLocation("textures/entity/elytra.png");
    private static final Map<String, ResourceLocation> ARMOR_TEX_CACHE = new HashMap<>();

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

        // 1. Native GeckoLib 4.8.4 BlockAndItemGeoLayer attaching real vanilla Minecraft Items & Blocks to hand sockets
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
                    poseStack.translate(0.0, 0.14, -0.04);
                } else if (stack.is(Items.POTION)) {
                    poseStack.translate(0.0, 0.11, -0.04);
                    poseStack.mulPose(Axis.XP.rotationDegrees(18.0f));
                    poseStack.mulPose(Axis.YP.rotationDegrees(35.0f));
                } else if (stack.isEdible()) {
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

        // 2. Segmented Vanilla Armor (Iron, Diamond, Netherite, Gold, Leather) & Elytra GeoRenderLayer tailored to the 20-bone articulated rig!
        addRenderLayer(new VanillaArmorAndElytraLayer(this));

        // 3. Opt-In Articulated Skin Layers 3D Layer for Gate E (Classic 4px / Slim 3px, per-piece toggles, auto-armor suppression!)
        addRenderLayer(new ArticulatedSkinLayers3DLayer(this));
    }

    private static final class VanillaArmorAndElytraLayer extends GeoRenderLayer<HumanoidDummyEntity> {
        private final HumanoidModel<HumanoidDummyEntity> outerArmor;
        private final HumanoidModel<HumanoidDummyEntity> innerArmor;
        private final ModelPart elytraRoot;
        private final ModelPart elytraLeftWing;
        private final ModelPart elytraRightWing;

        VanillaArmorAndElytraLayer(GeoEntityRenderer<HumanoidDummyEntity> renderer) {
            super(renderer);
            this.outerArmor = new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.65F), 0.0F), 64, 32).bakeRoot());
            this.innerArmor = new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.40F), 0.0F), 64, 32).bakeRoot());
            this.elytraRoot = ElytraModel.createLayer().bakeRoot();
            this.elytraLeftWing = this.elytraRoot.getChild("left_wing");
            this.elytraRightWing = this.elytraRoot.getChild("right_wing");
        }

        private static ResourceLocation armorTex(ArmorItem item, boolean innerLayer, @Nullable String suffix) {
            String mat = item.getMaterial().getName();
            String ns = "minecraft";
            String name = mat;
            int idx = mat.indexOf(':');
            if (idx >= 0) {
                ns = mat.substring(0, idx);
                name = mat.substring(idx + 1);
            }
            String path = ns + ":textures/models/armor/" + name + "_layer_" + (innerLayer ? "2" : "1") + (suffix == null ? "" : "_" + suffix) + ".png";
            return ARMOR_TEX_CACHE.computeIfAbsent(path, ResourceLocation::new);
        }

        private void renderPart(
                PoseStack poseStack,
                MultiBufferSource bufferSource,
                ItemStack stack,
                boolean innerLayer,
                ModelPart part,
                float anchorXPs,
                float anchorY,
                float anchorZ,
                float sx,
                float sy,
                float sz,
                int packedLight
        ) {
            if (!(stack.getItem() instanceof ArmorItem armor)) return;
            poseStack.pushPose();
            poseStack.translate(anchorXPs / 16.0F, anchorY / 16.0F, anchorZ / 16.0F);
            poseStack.scale(-sx, -sy, sz);
            part.setPos(0.0F, 0.0F, 0.0F);
            part.xRot = 0.0F;
            part.yRot = 0.0F;
            part.zRot = 0.0F;

            if (armor instanceof DyeableArmorItem dyeable) {
                int col = dyeable.getColor(stack);
                float r = (float) (col >> 16 & 255) / 255.0F;
                float g = (float) (col >> 8 & 255) / 255.0F;
                float b = (float) (col & 255) / 255.0F;
                VertexConsumer vc = ItemRenderer.getArmorFoilBuffer(bufferSource, RenderType.armorCutoutNoCull(armorTex(armor, innerLayer, null)), false, stack.hasFoil());
                part.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, r, g, b, 1.0F);
                VertexConsumer ov = ItemRenderer.getArmorFoilBuffer(bufferSource, RenderType.armorCutoutNoCull(armorTex(armor, innerLayer, "overlay")), false, stack.hasFoil());
                part.render(poseStack, ov, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            } else {
                VertexConsumer vc = ItemRenderer.getArmorFoilBuffer(bufferSource, RenderType.armorCutoutNoCull(armorTex(armor, innerLayer, null)), false, stack.hasFoil());
                part.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            }
            poseStack.popPose();
        }

        private void renderElytra(PoseStack poseStack, MultiBufferSource bufferSource, ItemStack stack, HumanoidDummyEntity animatable, int packedLight) {
            boolean gliding = "elytra_glide".equals(animatable.getClipKey());
            boolean crouching = animatable.getClipKey().startsWith("crouch_") || animatable.getClipKey().startsWith("slide_");

            poseStack.pushPose();
            // Anchor flush onto the back face of torso_upper (y = 23.4, z = +2.25 back!)
            poseStack.translate(0.0F, 23.4F / 16.0F, 2.25F / 16.0F);
            poseStack.scale(-1.0F, -1.0F, 1.0F);

            float xRot, yRot, zRot, wingY;
            if (gliding) {
                // Wide open aerodynamic V-flight spread flush to shoulders!
                xRot = 0.24F;
                yRot = 0.12F;
                zRot = -1.32F;
                wingY = 0.8F;
            } else if (crouching) {
                // Smooth draped fold following crouched chest lean (no upward plank tilt!)
                xRot = 0.22F;
                yRot = 0.04F;
                zRot = -0.34F;
                wingY = 0.5F;
            } else {
                // Classic vanilla folded resting wings neatly draped down the back!
                xRot = 0.2617994F;
                yRot = 0.0F;
                zRot = -0.2617994F;
                wingY = 0.0F;
            }

            elytraLeftWing.setPos(5.0F, wingY, 0.0F);
            elytraLeftWing.xRot = xRot;
            elytraLeftWing.yRot = yRot;
            elytraLeftWing.zRot = zRot;

            elytraRightWing.setPos(-5.0F, wingY, 0.0F);
            elytraRightWing.xRot = xRot;
            elytraRightWing.yRot = -yRot;
            elytraRightWing.zRot = -zRot;

            VertexConsumer vc = ItemRenderer.getArmorFoilBuffer(bufferSource, RenderType.armorCutoutNoCull(ELYTRA_TEX), false, stack.hasFoil());
            elytraLeftWing.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            elytraRightWing.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            poseStack.popPose();
        }

        @Override
        public void renderForBone(
                PoseStack poseStack,
                HumanoidDummyEntity animatable,
                GeoBone bone,
                RenderType renderType,
                MultiBufferSource bufferSource,
                VertexConsumer buffer,
                float partialTick,
                int packedLight,
                int packedOverlay
        ) {
            String name = bone.getName();
            ItemStack headSt = animatable.getItemBySlot(EquipmentSlot.HEAD);
            ItemStack chestSt = animatable.getItemBySlot(EquipmentSlot.CHEST);
            ItemStack legsSt = animatable.getItemBySlot(EquipmentSlot.LEGS);
            ItemStack feetSt = animatable.getItemBySlot(EquipmentSlot.FEET);

            switch (name) {
                case "head" -> {
                    if (!headSt.isEmpty()) {
                        // Head cube 8x8x8 + hair crown 8.5 -> slight 1.04 scale wraps cleanly with 0 hair bleed
                        renderPart(poseStack, bufferSource, headSt, false, outerArmor.head, 0.0F, 24.0F, 0.0F, 1.04F, 1.04F, 1.04F, packedLight);
                    }
                }
                case "chest" -> {
                    if (chestSt.is(Items.ELYTRA)) {
                        renderElytra(poseStack, bufferSource, chestSt, animatable, packedLight);
                    } else if (!chestSt.isEmpty()) {
                        // Breastplate covers torso_upper + waist (y=24.0 down to ~13.6) tailored to 8.6x4.6 robust chest!
                        renderPart(poseStack, bufferSource, chestSt, false, outerArmor.body, 0.0F, 24.0F, 0.0F, 1.07F, 0.86F, 1.14F, packedLight);
                    }
                }
                case "arm_upper_right" -> {
                    if (!chestSt.isEmpty() && !chestSt.is(Items.ELYTRA)) {
                        // Pauldron/upper sleeve wraps arm_upper_right (+6.20 ps center), leaving articulated elbow free!
                        renderPart(poseStack, bufferSource, chestSt, false, outerArmor.rightArm, 5.15F, 21.8F, 0.0F, 1.02F, 0.96F, 1.05F, packedLight);
                    }
                }
                case "arm_upper_left" -> {
                    if (!chestSt.isEmpty() && !chestSt.is(Items.ELYTRA)) {
                        renderPart(poseStack, bufferSource, chestSt, false, outerArmor.leftArm, -5.15F, 21.8F, 0.0F, 1.02F, 0.96F, 1.05F, packedLight);
                    }
                }
                case "hips" -> {
                    if (!legsSt.isEmpty()) {
                        // Leggings waist belt (bottom 4px of innerArmor.body) aligned snugly around pelvis/obi!
                        renderPart(poseStack, bufferSource, legsSt, true, innerArmor.body, 0.0F, 24.4F, 0.0F, 1.08F, 1.00F, 1.15F, packedLight);
                    }
                }
                case "leg_upper_right" -> {
                    if (!legsSt.isEmpty()) {
                        // Thigh armor covers upper leg cleanly (y=12.2 down to knee ~5.6) without stiffening the knee!
                        renderPart(poseStack, bufferSource, legsSt, true, innerArmor.rightLeg, 2.20F, 12.2F, 0.0F, 1.04F, 0.56F, 1.08F, packedLight);
                    }
                }
                case "leg_upper_left" -> {
                    if (!legsSt.isEmpty()) {
                        renderPart(poseStack, bufferSource, legsSt, true, innerArmor.leftLeg, -2.20F, 12.2F, 0.0F, 1.04F, 0.56F, 1.08F, packedLight);
                    }
                }
                case "leg_lower_right" -> {
                    if (!feetSt.isEmpty()) {
                        // Boots (bottom 5px of outerArmor.rightLeg) wrap lower shin & ankle/foot, bending with every knee flex!
                        renderPart(poseStack, bufferSource, feetSt, false, outerArmor.rightLeg, 2.20F, 12.0F, 0.0F, 1.04F, 1.00F, 1.12F, packedLight);
                    }
                }
                case "leg_lower_left" -> {
                    if (!feetSt.isEmpty()) {
                        renderPart(poseStack, bufferSource, feetSt, false, outerArmor.leftLeg, -2.20F, 12.0F, 0.0F, 1.04F, 1.00F, 1.12F, packedLight);
                    }
                }
                default -> { }
            }
            // CRITICAL GeckoLib 4.8.4 rule (matching ItemArmorGeoLayer line 245):
            // Re-bind the entity's active RenderType buffer so subsequent bones still draw the character's skin/body!
            bufferSource.getBuffer(renderType);
        }
    }
}
