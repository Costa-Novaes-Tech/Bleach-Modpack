package com.labd.spearqa;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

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
    }
}
