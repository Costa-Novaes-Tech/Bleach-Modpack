package com.bleachmod.client.order;

import com.bleachmod.Reference;
import com.bleachmod.entity.order.PlusSoulEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import javax.annotation.Nullable;

/** The Plus soul: translucent skin, and a Chain of Fate that loses a link per quarter of its time. */
public final class PlusSoulRenderer extends GeoEntityRenderer<PlusSoulEntity> {
    public PlusSoulRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = .4F;
    }

    @Override
    public RenderType getRenderType(PlusSoulEntity soul, ResourceLocation texture, @Nullable MultiBufferSource buffers,
                                    float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    private static final class Model extends GeoModel<PlusSoulEntity> {
        @Override public ResourceLocation getModelResource(PlusSoulEntity soul) {
            return Reference.id("geo/entity/plus_soul.geo.json");
        }
        @Override public ResourceLocation getTextureResource(PlusSoulEntity soul) {
            return Reference.id("textures/entity/plus_soul.png");
        }
        @Override public ResourceLocation getAnimationResource(PlusSoulEntity soul) {
            return Reference.id("animations/entity/plus_soul.animation.json");
        }

        @Override public void setCustomAnimations(PlusSoulEntity soul, long instanceId, AnimationState<PlusSoulEntity> state) {
            // The tail link goes first. The baked model is shared, so every soul sets every link each frame.
            for (int link = 2; link <= 4; link++) {
                CoreGeoBone bone = getAnimationProcessor().getBone("chain_" + link);
                if (bone != null) bone.setHidden(soul.chain() <= (5 - link) * .25F);
            }
        }
    }
}
