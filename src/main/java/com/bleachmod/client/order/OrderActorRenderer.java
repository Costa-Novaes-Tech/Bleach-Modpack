package com.bleachmod.client.order;

import com.bleachmod.Reference;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.PathfinderMob;

/** Humanoid renderer of the order Shinigami, with the sword in hand. */
public final class OrderActorRenderer extends MobRenderer<PathfinderMob, PlayerModel<PathfinderMob>> {
    private final ResourceLocation texture;

    public OrderActorRenderer(EntityRendererProvider.Context context, String textureName) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.texture = Reference.id("textures/entity/" + textureName + ".png");
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(PathfinderMob entity) { return texture; }
}
