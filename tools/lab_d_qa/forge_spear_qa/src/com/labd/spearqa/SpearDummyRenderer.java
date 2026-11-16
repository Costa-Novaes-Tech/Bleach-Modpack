package com.labd.spearqa;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SpearDummyRenderer extends GeoEntityRenderer<SpearDummyEntity> {
    public SpearDummyRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GeoModel<>() {
            private final ResourceLocation model = new ResourceLocation(LabDSpearQaMod.MOD_ID, "geo/ag_d_v6_spear.geo.json");
            private final ResourceLocation tex = new ResourceLocation(LabDSpearQaMod.MOD_ID, "textures/entity/ag_d_combatant_v6_spear.png");
            private final ResourceLocation anim = new ResourceLocation(LabDSpearQaMod.MOD_ID, "animations/ag_d_v6_spear.animation.json");

            @Override
            public ResourceLocation getModelResource(SpearDummyEntity animatable) {
                return model;
            }

            @Override
            public ResourceLocation getTextureResource(SpearDummyEntity animatable) {
                return tex;
            }

            @Override
            public ResourceLocation getAnimationResource(SpearDummyEntity animatable) {
                return anim;
            }
        });
        this.shadowRadius = 0.45f;
    }
}
