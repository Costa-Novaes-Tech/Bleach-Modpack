package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.common.visual.BleachWindModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

/**
 * Canonical GeckoLib 4.8.4 GeoModel for Kannonbiraki Benihime Aratame (Marionette v2 / Pass 7).
 * Includes procedural secondary hair physics & chest/shoulder clearance so her long hair locks
 * flow organically with wind gusts and never clip through her forward-leaning kimono torso.
 */
public final class BenihimeMarionetteModel extends GeoModel<BenihimeMarionetteAnimatable> {
    public static final ResourceLocation GEO = Reference.id("geo/benihime_marionete.geo.json");
    public static final ResourceLocation TEX = Reference.id("textures/entity/benihime_marionete.png");
    public static final ResourceLocation ANIM = Reference.id("animations/benihime_marionete.animation.json");

    @Override
    public ResourceLocation getModelResource(BenihimeMarionetteAnimatable animatable) {
        return GEO;
    }

    @Override
    public ResourceLocation getTextureResource(BenihimeMarionetteAnimatable animatable) {
        return TEX;
    }

    @Override
    public ResourceLocation getAnimationResource(BenihimeMarionetteAnimatable animatable) {
        return ANIM;
    }

    @Override
    public RenderType getRenderType(BenihimeMarionetteAnimatable animatable, ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public void setCustomAnimations(BenihimeMarionetteAnimatable animatable, long instanceId,
                                    AnimationState<BenihimeMarionetteAnimatable> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);
        Minecraft mc = Minecraft.getInstance();
        double timeSec = mc.level != null
                ? (mc.level.getGameTime() + animationState.getPartialTick()) / 20.0
                : animatable.getTick(animatable) / 20.0;
        float rain = mc.level != null ? mc.level.getRainLevel(animationState.getPartialTick()) : 0.0F;
        float thunder = mc.level != null ? mc.level.getThunderLevel(animationState.getPartialTick()) : 0.0F;
        BleachWindModel.Sample wind = BleachWindModel.sample(timeSec, rain, thunder);

        // Read actual live head cumulative world pitch so hair ALWAYS follows gravity & body posture
        // across idle, crawl, entrance, skills, and dismiss without ever poking out like rigid antennas!
        CoreGeoBone torsoLow = getAnimationProcessor().getBone("torso_lower");
        CoreGeoBone torsoUp = getAnimationProcessor().getBone("torso_upper");
        CoreGeoBone head = getAnimationProcessor().getBone("head");
        float headWorldRotX = (torsoLow != null ? torsoLow.getRotX() : -0.899F)
                + (torsoUp != null ? torsoUp.getRotX() : -0.384F)
                + (head != null ? head.getRotX() : 0.524F);
        // To hang vertically straight down, root needs -headWorldRotX (~ +0.76 rad in idle_living).
        float gravityCancelX = -headWorldRotX;

        // Motion & wind inertia: crawling/moving trails hair softly back; turning swings hair sideways.
        float motionBack = Math.min(0.28F, animatable.getMotionSpeed() * 0.55F);
        float turnSway = Math.max(-0.24F, Math.min(0.24F, animatable.getYawVelocity() * 0.018F));
        float waveBoost = 1.0F + wind.strength() * 0.55F + animatable.getMotionSpeed() * 0.45F;

        // Expressive, fluid multi-harmonic traveling silk wave propagating from root -> mid -> tip.
        // Slight phase offset (0.65 rad) between left & right locks prevents robotic mirror symmetry.
        applySilkFrontChain("hair_lock_front_left", "hair_lock_front_left_mid", "hair_lock_front_left_tip",
                +1.0F, gravityCancelX, timeSec, 0.0, waveBoost, motionBack, turnSway);
        applySilkFrontChain("hair_lock_front_right", "hair_lock_front_right_mid", "hair_lock_front_right_tip",
                -1.0F, gravityCancelX, timeSec, 0.65, waveBoost, motionBack, turnSway);

        // Back hair curtain: soft billowing wave trailing gracefully behind her back
        CoreGeoBone back = getAnimationProcessor().getBone("hair_back_flow");
        if (back != null) {
            float bw1 = (float) Math.sin(timeSec * 1.95 - 0.6);
            float bw2 = (float) Math.sin(timeSec * 3.65 + 0.4);
            float bSide = (float) Math.cos(timeSec * 1.55 - 0.9);
            back.setRotX(back.getRotX() - 0.14F - motionBack * 0.65F + (bw1 * 0.14F + bw2 * 0.05F) * waveBoost);
            back.setRotZ(back.getRotZ() + turnSway * 0.7F + bSide * 0.11F * waveBoost);
        }
    }

    /**
     * Drives a natural body-hugging 3-segment gravity drape + traveling silk wave on one front hair lock.
     * Replaces the stiff +/-22 deg outward tip flare from the raw clip so locks frame Benihime's pale face
     * and sweep smoothly along her leaning crimson kimono (never clipping chest, never poking like antennas).
     */
    private void applySilkFrontChain(String rootName, String midName, String tipName,
                                     float sideSign, float gravityCancelX, double t, double phaseOffset,
                                     float waveBoost, float motionBack, float turnSway) {
        CoreGeoBone root = getAnimationProcessor().getBone(rootName);
        CoreGeoBone mid = getAnimationProcessor().getBone(midName);
        CoreGeoBone tip = getAnimationProcessor().getBone(tipName);

        // Traveling phase-lagged waves (primary gentle flow + subtle secondary silk ripple)
        float p0 = (float) (Math.sin(t * 2.05 + phaseOffset) * 0.75 + Math.sin(t * 3.85 + phaseOffset * 1.4) * 0.25);
        float p1 = (float) (Math.sin(t * 2.05 + phaseOffset - 0.95) * 0.75 + Math.sin(t * 3.85 + phaseOffset * 1.4 - 1.35) * 0.25);
        float p2 = (float) (Math.sin(t * 2.05 + phaseOffset - 1.90) * 0.75 + Math.sin(t * 3.85 + phaseOffset * 1.4 - 2.60) * 0.25);

        float s0 = (float) Math.cos(t * 1.60 + phaseOffset * 0.7);
        float s1 = (float) Math.cos(t * 1.60 + phaseOffset * 0.7 - 0.90);
        float s2 = (float) Math.cos(t * 1.60 + phaseOffset * 0.7 - 1.85);

        // Natural S-curve drape angles (in GeckoLib radians: +rotX = forward, -rotX = curve back along body;
        // sideSign * +rotZ = outward from face, sideSign * -rotZ = gentle inward taper).
        // Cumulative world pitch: root ~ -19 deg (hugs cheek/collar), mid ~ -27 deg (follows torso with ~11px chest clearance),
        // tip ~ -47 deg (drapes gracefully above grass near her kimono hem, inside her arms!).
        if (root != null) {
            float targetX = gravityCancelX - 0.34F - motionBack * 0.35F + p0 * 0.075F * waveBoost;
            float targetZ = sideSign * 0.052F + turnSway * 0.35F + s0 * 0.055F * waveBoost;
            root.setRotX(targetX);
            root.setRotY(0.0F);
            root.setRotZ(targetZ);
        }
        if (mid != null) {
            float targetX = -0.14F - motionBack * 0.45F + p1 * 0.165F * waveBoost;
            float targetZ = sideSign * 0.018F + turnSway * 0.55F + s1 * 0.125F * waveBoost;
            mid.setRotX(targetX);
            mid.setRotY(0.0F);
            mid.setRotZ(targetZ);
        }
        if (tip != null) {
            // Soft inward curl (-0.070 rad) completely eliminates the stiff outward antenna look!
            float targetX = -0.34F - motionBack * 0.55F + p2 * 0.275F * waveBoost;
            float targetZ = -sideSign * 0.070F + turnSway * 0.75F + s2 * 0.195F * waveBoost;
            tip.setRotX(targetX);
            tip.setRotY(0.0F);
            tip.setRotZ(targetZ);
        }
    }
}
