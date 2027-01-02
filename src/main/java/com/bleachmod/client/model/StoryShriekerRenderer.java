package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.entity.StoryShriekerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Provisional visual: the flying Hollow model scaled to the Shrieker's 3.2-block collision height. */
public final class StoryShriekerRenderer extends GeoEntityRenderer<StoryShriekerEntity> {
    public StoryShriekerRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = .8F;
        withScale(3.2F / 2.15F);
    }
    private static final class Model extends GeoModel<StoryShriekerEntity> {
        @Override public ResourceLocation getModelResource(StoryShriekerEntity entity) { return Reference.id("geo/hollow_flying.geo.json"); }
        @Override public ResourceLocation getTextureResource(StoryShriekerEntity entity) { return Reference.id("textures/entity/hollow_flying.png"); }
        @Override public ResourceLocation getAnimationResource(StoryShriekerEntity entity) { return Reference.id("animations/hollow.animation.json"); }
    }
}
