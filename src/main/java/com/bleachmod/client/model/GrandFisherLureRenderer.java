package com.bleachmod.client.model;

import com.bleachmod.entity.GrandFisherLureEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Provisional visual: a default player model stands in for the human bait. */
public final class GrandFisherLureRenderer extends HumanoidMobRenderer<GrandFisherLureEntity, PlayerModel<GrandFisherLureEntity>> {
    public GrandFisherLureRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), .5F);
    }
    @Override public ResourceLocation getTextureLocation(GrandFisherLureEntity entity) {
        return new ResourceLocation("minecraft", "textures/entity/player/wide/steve.png");
    }
}
