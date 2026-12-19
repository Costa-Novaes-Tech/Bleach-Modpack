package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.entity.StoryGrandFisherEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Provisional visual: the Hollow boss model scaled to Grand Fisher's 4.2-block collision height. */
public final class StoryGrandFisherRenderer extends GeoEntityRenderer<StoryGrandFisherEntity> {
    public StoryGrandFisherRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = 1.2F;
        withScale(4.2F / 5.4F);
    }
    @Override protected float getDeathMaxRotation(StoryGrandFisherEntity entity) { return 0F; } // Retreats instead of falling over.
    private static final class Model extends GeoModel<StoryGrandFisherEntity> {
        @Override public ResourceLocation getModelResource(StoryGrandFisherEntity entity) { return Reference.id("geo/hollow_boss.geo.json"); }
        @Override public ResourceLocation getTextureResource(StoryGrandFisherEntity entity) { return Reference.id("textures/entity/hollow_boss.png"); }
        @Override public ResourceLocation getAnimationResource(StoryGrandFisherEntity entity) { return Reference.id("animations/hollow_boss.animation.json"); }
    }
}
