package com.bleachmod.client.model;

import com.bleachmod.Reference;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/**
 * Canonical GeckoLib 4.8.4 GeoModel for Quincy Manifestation (Vollständig).
 * Loads exported quincy_manifestation assets with dedicated diffuse and emissive layers.
 */
public final class QuincyManifestationModel extends GeoModel<QuincyManifestationAnimatable> {
    public static final ResourceLocation GEO = Reference.id("geo/quincy_manifestation.geo.json");
    public static final ResourceLocation TEX = Reference.id("textures/entity/quincy_manifestation.png");
    public static final ResourceLocation GLOW = Reference.id("textures/entity/quincy_manifestation_glow.png");
    public static final ResourceLocation ANIM = Reference.id("animations/quincy_manifestation.animation.json");

    @Override
    public ResourceLocation getModelResource(QuincyManifestationAnimatable animatable) {
        return GEO;
    }

    @Override
    public ResourceLocation getTextureResource(QuincyManifestationAnimatable animatable) {
        return TEX;
    }

    @Override
    public ResourceLocation getAnimationResource(QuincyManifestationAnimatable animatable) {
        return ANIM;
    }

    @Override
    public RenderType getRenderType(QuincyManifestationAnimatable animatable, ResourceLocation texture) {
        return RenderType.entityTranslucent(texture);
    }
}
