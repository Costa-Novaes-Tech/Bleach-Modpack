package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.entity.StoryRenjiEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Provisional visual: Renji's NPC skin on a player model, holding the sword set by the entity. */
public final class StoryRenjiRenderer extends HumanoidMobRenderer<StoryRenjiEntity, PlayerModel<StoryRenjiEntity>> {
    public StoryRenjiRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), .5F);
    }
    @Override public ResourceLocation getTextureLocation(StoryRenjiEntity entity) { return Reference.id("textures/entity/renji.png"); }
    @Override protected float getFlipDegrees(StoryRenjiEntity entity) { return 0F; } // Retreats instead of falling over.
}
