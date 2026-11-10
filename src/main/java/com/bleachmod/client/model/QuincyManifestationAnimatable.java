package com.bleachmod.client.model;

import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Canonical GeckoLib 4.8.4 GeoAnimatable for Quincy Manifestation (Vollständig).
 * Drives the 6 manifestation clips: emergence, idle, arsenal_left, arsenal_right, recoil, settle.
 */
public final class QuincyManifestationAnimatable implements GeoAnimatable {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private String currentClip = "idle";
    private double currentTick = 0;

    public void setClip(String clip) {
        this.currentClip = clip;
    }

    public void setTick(double tick) {
        this.currentTick = tick;
    }

    public String getClip() {
        return currentClip;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "manifestation", 0, state -> {
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.quincy_manifestation." + currentClip));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public double getTick(Object o) {
        return currentTick;
    }
}
