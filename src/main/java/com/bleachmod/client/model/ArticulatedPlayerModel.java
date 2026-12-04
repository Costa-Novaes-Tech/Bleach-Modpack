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

    private static final float[] BOW_HIPS_Y  = { 14.0F,  17.5F,  21.0F,  24.5F,  28.0F};
    private static final float[] BOW_SPINE_Y = {  6.0F,   8.0F,  10.0F,  12.0F,  14.0F};
    private static final float[] BOW_CHEST_Y = {  8.0F,  10.0F,  12.0F,  14.0F,  16.0F};
    // Exact Bedrock degrees (verified against GeckoLib 4.8.4: rotX=-rad(rx), rotY=-rad(ry), rotZ=-rad(rz))!
    // Left arm points DEAD STRAIGHT forward (-Z) holding the vertical Quincy bow; right hand draws straight back along +Z to right jaw!
    private static final float[][] BOW_L_ARM = {
            {-80.0F, -24.0F, -6.0F},
            {-83.0F, -32.0F, -5.0F},
            {-85.0F, -40.0F, -4.0F},
            {-87.0F, -48.0F, -3.0F},
            {-88.0F, -56.0F, -2.0F}
    };
    private static final float[] BOW_L_ELBOW = {-26.0F, -18.0F, -12.0F, -8.0F, -6.0F};
    // Empirically verified Olympic/Quincy archery elbow pull (negative rz rolls elbow out-high so forearm bends
    // horizontally INWARD along the arrow line from bowstring nock at 0% straight to the right cheek/jaw at 100%):
    private static final float[][] BOW_R_ARM = {
            {-82.0F, -52.0F, -18.0F},
            {-83.0F, -26.0F, -36.0F},
            {-84.0F,   4.0F, -56.0F},
            {-84.0F,  34.0F, -72.0F},
            {-82.0F,  58.0F, -84.0F}
    };
    private static final float[] BOW_R_ELBOW = {-14.0F, -38.0F, -66.0F, -94.0F, -116.0F};

    private static float sample1D(float[] arr, float p) {
        float x = Mth.clamp(p, 0.0F, 1.0F) * (arr.length - 1);
        int i0 = Math.min(arr.length - 2, (int) Math.floor(x));
        return Mth.lerp(x - i0, arr[i0], arr[i0 + 1]);
    }

    private static void setBedrockDeg(CoreGeoBone b, float rx, float ry, float rz) {
        if (b == null) return;
        // GeckoLib 4.8.4 negates X, Y, Z relative to Bedrock JSON animation degrees!
        b.setRotX((float) Math.toRadians(-rx));
        b.setRotY((float) Math.toRadians(-ry));
        b.setRotZ((float) Math.toRadians(-rz));
    }

    @Override
    public void setCustomAnimations(ArticulatedPlayerAnimatable animatable, long instanceId,
                                    AnimationState<ArticulatedPlayerAnimatable> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);
        if (animatable == null) return;

        // Progressive Quincy / Archery Bow Draw (pull 0.0 -> 1.0 linear!):
        // Smoothly pulls the right elbow back & up to shoulder level from the bowstring nock to the right cheek/jaw!
        float bowPull = animatable.getBowDrawPull();
        if (bowPull >= 0.0F) {
            float p = Mth.clamp(bowPull, 0.0F, 1.0F);
            // Smooth linear-to-S-curve draw so every 25% of charge shows clear, natural archery elbow travel!
            float eased = p * p * (3.0F - 2.0F * p) * 0.35F + p * 0.65F;
            float tension = p >= 0.90F ? Mth.sin((float) (animatable.getTick(animatable) * 0.45)) * 0.55F : 0.0F;

            float hy = sample1D(BOW_HIPS_Y, eased);
            float sy = sample1D(BOW_SPINE_Y, eased);
            float cy = sample1D(BOW_CHEST_Y, eased);
            setBedrockDeg(getAnimationProcessor().getBone("hips"), 4.0F, hy, 0.0F);
            setBedrockDeg(getAnimationProcessor().getBone("spine"), 2.0F, sy, 0.0F);
            setBedrockDeg(getAnimationProcessor().getBone("chest"), 2.0F, cy, 0.0F);

            float idxF = eased * (BOW_L_ARM.length - 1);
            int i0 = Math.min(BOW_L_ARM.length - 2, (int) Math.floor(idxF));
            float a = idxF - i0;
            setBedrockDeg(getAnimationProcessor().getBone("arm_upper_left"),
                    Mth.lerp(a, BOW_L_ARM[i0][0], BOW_L_ARM[i0 + 1][0]),
                    Mth.lerp(a, BOW_L_ARM[i0][1], BOW_L_ARM[i0 + 1][1]),
                    Mth.lerp(a, BOW_L_ARM[i0][2], BOW_L_ARM[i0 + 1][2]));
            setBedrockDeg(getAnimationProcessor().getBone("arm_lower_left"), sample1D(BOW_L_ELBOW, eased), 0.0F, 0.0F);
            setBedrockDeg(getAnimationProcessor().getBone("socket_weapon_left"), 0.0F, 0.0F, 0.0F);

            setBedrockDeg(getAnimationProcessor().getBone("arm_upper_right"),
                    Mth.lerp(a, BOW_R_ARM[i0][0], BOW_R_ARM[i0 + 1][0]) + tension * 0.4F,
                    Mth.lerp(a, BOW_R_ARM[i0][1], BOW_R_ARM[i0 + 1][1]),
                    Mth.lerp(a, BOW_R_ARM[i0][2], BOW_R_ARM[i0 + 1][2]));
            setBedrockDeg(getAnimationProcessor().getBone("arm_lower_right"), sample1D(BOW_R_ELBOW, eased) - tension, 0.0F, 0.0F);
            setBedrockDeg(getAnimationProcessor().getBone("hand_right"), 0.0F, 0.0F, 0.0F);

            // Counter-rotate head straight down the arrow line!
            setBedrockDeg(getAnimationProcessor().getBone("head"), -8.0F, -(hy + sy + cy), 0.0F);
        }

        // Non-accumulating head look pitch/yaw layered cleanly over any clip (even clips without head keyframes!)
        CoreGeoBone head = getAnimationProcessor().getBone("head");
        if (head != null) {
            float curX = head.getRotX();
            float curY = head.getRotY();
            float baseX = (bowPull >= 0.0F || Math.abs(curX - lastHeadRotX) >= 1e-4F) ? curX : lastBaseHeadX;
            float baseY = (bowPull >= 0.0F || Math.abs(curY - lastHeadRotY) >= 1e-4F) ? curY : lastBaseHeadY;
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
