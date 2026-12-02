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

        // Expressive, fluid multi-harmonic traveling silk wave propagating across all 5 segments (root -> upper -> mid -> lower -> tip).
        // Slight phase offset (0.65 rad) between left & right locks prevents robotic mirror symmetry.
        applySilkFrontChain("hair_lock_front_left",
                +1.0F, gravityCancelX, timeSec, 0.0, waveBoost, motionBack, turnSway);
        applySilkFrontChain("hair_lock_front_right",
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
     * Drives a silky 5-segment gravity drape + traveling phase-lagged wave on one front hair lock
     * (root -> upper -> mid -> lower -> tip), eliminating sharp fold kinks at peak curl.
     */
    private void applySilkFrontChain(String baseName,
                                     float sideSign, float gravityCancelX, double t, double phaseOffset,
                                     float waveBoost, float motionBack, float turnSway) {
        String[] names = { baseName, baseName + "_upper", baseName + "_mid", baseName + "_lower", baseName + "_tip" };
        float[] basePitch = { gravityCancelX - 0.30F, -0.07F, -0.10F, -0.14F, -0.21F };
        float[] baseRoll  = { sideSign * 0.045F, sideSign * 0.014F, sideSign * 0.004F, -sideSign * 0.022F, -sideSign * 0.048F };
        float[] wavePitch = { 0.055F, 0.085F, 0.125F, 0.175F, 0.235F };
        float[] waveRoll  = { 0.040F, 0.068F, 0.100F, 0.135F, 0.175F };
        float[] motionMul = { 0.28F, 0.32F, 0.38F, 0.44F, 0.50F };
        float[] turnMul   = { 0.28F, 0.38F, 0.48F, 0.58F, 0.68F };

        for (int i = 0; i < names.length; i++) {
            CoreGeoBone bone = getAnimationProcessor().getBone(names[i]);
            if (bone == null) continue;
            double lagP = i * 0.56;
            double lagS = i * 0.52;
            float p = (float) (Math.sin(t * 2.05 + phaseOffset - lagP) * 0.75
                    + Math.sin(t * 3.85 + phaseOffset * 1.4 - lagP * 1.35) * 0.25);
            float s = (float) Math.cos(t * 1.60 + phaseOffset * 0.7 - lagS);
            bone.setRotX(basePitch[i] - motionBack * motionMul[i] + p * wavePitch[i] * waveBoost);
            bone.setRotY(0.0F);
            bone.setRotZ(baseRoll[i] + turnSway * turnMul[i] + s * waveRoll[i] * waveBoost);
        }
    }
}
