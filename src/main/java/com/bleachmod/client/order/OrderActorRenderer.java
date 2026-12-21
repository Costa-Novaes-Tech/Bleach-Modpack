package com.bleachmod.client.order;

import com.bleachmod.Reference;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.PathfinderMob;

/** Placeholder humanoid renderer of the order actors (Plus soul, order Shinigami). */
public final class OrderActorRenderer extends MobRenderer<PathfinderMob, PlayerModel<PathfinderMob>> {
    private final ResourceLocation texture;
    private final boolean translucent;

    public OrderActorRenderer(EntityRendererProvider.Context context, String textureName) {
        this(context, textureName, false);
    }

    /** {@code translucent}: the skin has alpha (the Plus soul), so it must render with a translucent type. */
    public OrderActorRenderer(EntityRendererProvider.Context context, String textureName, boolean translucent) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.texture = Reference.id("textures/entity/" + textureName + ".png");
        this.translucent = translucent;
    }

    @Override
    @javax.annotation.Nullable
    protected RenderType getRenderType(PathfinderMob entity, boolean bodyVisible, boolean translucentToPlayer, boolean glowing) {
        if (translucent && bodyVisible) return RenderType.entityTranslucent(getTextureLocation(entity));
        return super.getRenderType(entity, bodyVisible, translucentToPlayer, glowing);
    }

    @Override
    public ResourceLocation getTextureLocation(PathfinderMob entity) { return texture; }
}
