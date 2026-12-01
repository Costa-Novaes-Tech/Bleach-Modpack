package com.bleachmod.client.model;

import com.bleachmod.Reference;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

/**
 * Production GeckoLib 4.8.4 GeoModel for the 20-bone Articulated Humanoid v7 (Classic 4px & Slim 3px)
 * driving both the 40 base locomotion/tool clips and the 14 Shinigami Yari combat clips.
 */
public final class ArticulatedPlayerModel extends GeoModel<ArticulatedPlayerAnimatable> {
    public static final ResourceLocation GEO_CLASSIC = Reference.id("geo/bleach_humanoid_v7_classic.geo.json");
    public static final ResourceLocation GEO_SLIM = Reference.id("geo/bleach_humanoid_v7_slim.geo.json");
    public static final ResourceLocation ANIM = Reference.id("animations/bleach_humanoid_v7.animation.json");
    private static final ResourceLocation FALLBACK_SKIN = new ResourceLocation("minecraft", "textures/entity/player/wide/steve.png");

    @Override
    public ResourceLocation getModelResource(ArticulatedPlayerAnimatable animatable) {
        return animatable != null && animatable.isSlim() ? GEO_SLIM : GEO_CLASSIC;
    }

    @Override
    public ResourceLocation getTextureResource(ArticulatedPlayerAnimatable animatable) {
        ResourceLocation skin = animatable != null ? animatable.getSkinTexture() : null;
        return skin != null ? skin : FALLBACK_SKIN;
    }

    @Override
    public ResourceLocation getAnimationResource(ArticulatedPlayerAnimatable animatable) {
        return ANIM;
    }

    @Override
    public RenderType getRenderType(ArticulatedPlayerAnimatable animatable, ResourceLocation texture) {
        return RenderType.entityTranslucent(texture);
    }

    private float lastBaseHeadX, lastBaseHeadY;
    private float lastHeadRotX, lastHeadRotY;

    @Override
    public void setCustomAnimations(ArticulatedPlayerAnimatable animatable, long instanceId,
                                    AnimationState<ArticulatedPlayerAnimatable> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);
        if (animatable == null) return;

        // Non-accumulating head look pitch/yaw layered cleanly over any clip (even clips without head keyframes!)
        CoreGeoBone head = getAnimationProcessor().getBone("head");
        if (head != null) {
            float curX = head.getRotX();
            float curY = head.getRotY();
            float baseX = Math.abs(curX - lastHeadRotX) < 1e-4F ? lastBaseHeadX : curX;
            float baseY = Math.abs(curY - lastHeadRotY) < 1e-4F ? lastBaseHeadY : curY;
            lastBaseHeadX = baseX;
            lastBaseHeadY = baseY;
            float yawRad = (float) Math.toRadians(Mth.clamp(animatable.getHeadYawDeg(), -55.0F, 55.0F));
            float pitchRad = (float) Math.toRadians(Mth.clamp(animatable.getHeadPitchDeg(), -42.0F, 42.0F));
            lastHeadRotX = baseX - pitchRad * 0.85F;
            lastHeadRotY = baseY - yawRad * 0.85F;
            head.setRotX(lastHeadRotX);
            head.setRotY(lastHeadRotY);
        }
    }
}
