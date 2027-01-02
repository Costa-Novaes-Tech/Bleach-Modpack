package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.entity.StoryMenosEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Provisional visual: the Hollow boss model scaled to the Menos Grande's 9-block collision height. */
public final class StoryMenosRenderer extends GeoEntityRenderer<StoryMenosEntity> {
    public StoryMenosRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = 2.2F;
        withScale(9.0F / 5.4F);
    }
    @Override public boolean shouldRender(StoryMenosEntity entity, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(entity.getBoundingBox().inflate(6));
    }
    @Override protected float getDeathMaxRotation(StoryMenosEntity entity) { return 0F; } // Retreats instead of falling over.
    private static final class Model extends GeoModel<StoryMenosEntity> {
        @Override public ResourceLocation getModelResource(StoryMenosEntity entity) { return Reference.id("geo/hollow_boss.geo.json"); }
        @Override public ResourceLocation getTextureResource(StoryMenosEntity entity) { return Reference.id("textures/entity/hollow_boss.png"); }
        @Override public ResourceLocation getAnimationResource(StoryMenosEntity entity) { return Reference.id("animations/hollow_boss.animation.json"); }
    }
}
