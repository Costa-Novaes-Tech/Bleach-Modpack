package com.bleachmod.client.model;

import com.bleachmod.Reference;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/**
 * Canonical GeckoLib 4.8.4 GeoModel for Kannonbiraki Benihime Aratame (Marionette v2 / Pass 6).
 */
public final class BenihimeMarionetteModel extends GeoModel<BenihimeMarionetteAnimatable> {
    public static final ResourceLocation GEO = Reference.id("geo/benihime_marionete.geo.json");
    public static final ResourceLocation TEX = Reference.id("textures/entity/benihime_marionete.png");
    public static final ResourceLocation ANIM = Reference.id("animations/benihime_marionete.animation.json");

    @Override
    public ResourceLocation getModelResource(BenihimeMarionetteAnimatable animatable) {
        return GEO;
    }

    @Override
    public ResourceLocation getTextureResource(BenihimeMarionetteAnimatable animatable) {
        return TEX;
    }

    @Override
    public ResourceLocation getAnimationResource(BenihimeMarionetteAnimatable animatable) {
        return ANIM;
    }

    @Override
    public RenderType getRenderType(BenihimeMarionetteAnimatable animatable, ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }
}
