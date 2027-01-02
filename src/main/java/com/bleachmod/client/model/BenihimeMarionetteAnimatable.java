package com.bleachmod.client.model;

import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Canonical GeckoLib 4.8.4 GeoAnimatable for Kannonbiraki Benihime Aratame (Marionette v2 / Pass 7).
 *
 * Drives all 8 authored animations exported from ag_benihime_marionete_v7.bbmodel:
 *   - entrance_560t      (28.0s / 560 ticks, one-shot held at final manga close-up pose)
 *   - idle_living        (4.0s loop — grounded manga posture, breathing, hair follow-through, 10-finger wave)
 *   - crawl_walk         (1.6s loop — active grounded crawling with alternating weight shift & flat palm plants)
 *   - skill_dissection   (1.5s — Slot 1: diagonal surgical scalpel slash)
 *   - skill_suture_heal  (2.0s — Slot 2: low meticulous healing suture with 3D crimson thread)
 *   - skill_open_path    (1.2s — Slot 3: imperial two-arm space parting)
 *   - skill_final_stitch (3.0s — Slot 4: two-phase grand dome weave + slam stitch)
 *   - dismiss            (2.5s — organic retraction back behind the closing dark curtain)
 */
public final class BenihimeMarionetteAnimatable implements GeoAnimatable {
    public static final String CLIP_ENTRANCE = "entrance_560t";
    public static final String CLIP_IDLE = "idle_living";
    public static final String CLIP_CRAWL = "crawl_walk";
    public static final String CLIP_SKILL_DISSECTION = "skill_dissection";
    public static final String CLIP_SKILL_SUTURE_HEAL = "skill_suture_heal";
    public static final String CLIP_SKILL_OPEN_PATH = "skill_open_path";
    public static final String CLIP_SKILL_FINAL_STITCH = "skill_final_stitch";
    public static final String CLIP_DISMISS = "dismiss";

    private static final RawAnimation ANIM_ENTRANCE = RawAnimation.begin().thenPlayAndHold("animation.benihime." + CLIP_ENTRANCE);
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.benihime." + CLIP_IDLE);
    private static final RawAnimation ANIM_CRAWL = RawAnimation.begin().thenLoop("animation.benihime." + CLIP_CRAWL);
    private static final RawAnimation ANIM_DISSECTION = RawAnimation.begin().thenPlayAndHold("animation.benihime." + CLIP_SKILL_DISSECTION);
    private static final RawAnimation ANIM_SUTURE_HEAL = RawAnimation.begin().thenPlayAndHold("animation.benihime." + CLIP_SKILL_SUTURE_HEAL);
    private static final RawAnimation ANIM_OPEN_PATH = RawAnimation.begin().thenPlayAndHold("animation.benihime." + CLIP_SKILL_OPEN_PATH);
    private static final RawAnimation ANIM_FINAL_STITCH = RawAnimation.begin().thenPlayAndHold("animation.benihime." + CLIP_SKILL_FINAL_STITCH);
    private static final RawAnimation ANIM_DISMISS = RawAnimation.begin().thenPlayAndHold("animation.benihime." + CLIP_DISMISS);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private String currentClip = CLIP_IDLE;
    private double currentTick = 0.0;
    private boolean forceRestart = false;
    /** Ticks one clip takes to blend into the next. */
    private static final int BLEND = 3;
    private boolean posed = false;

    public void setClip(String clip) {
        String normalized = normalizeClip(clip);
        if (!normalized.equals(this.currentClip)) {
            this.currentClip = normalized;
            this.forceRestart = true;
        }
    }

    public void triggerClip(String clip) {
        this.currentClip = normalizeClip(clip);
        this.forceRestart = true;
    }

    public void setTick(double tick) {
        this.currentTick = Math.max(0.0, tick);
    }

    /**
     * The model at rest has its curtain closed at full size, and the clips of combat only keep it at no size: while a clip blends in, or a bone goes
     * back to rest, the curtain would be seen shut in front of her. It belongs to the entrance and to the farewell, once this has drawn it open.
     */
    public boolean curtainShown() {
        return CLIP_ENTRANCE.equals(currentClip) || CLIP_DISMISS.equals(currentClip) && currentTick >= BLEND;
    }

    public String getClip() {
        return currentClip;
    }

    /** Maps each Bankai combat variant (1..4) to its own dedicated surgical animation. */
    public static String clipForBankaiVariant(int variant) {
        return switch (variant) {
            case 1 -> CLIP_SKILL_DISSECTION;
            case 2 -> CLIP_SKILL_SUTURE_HEAL;
            case 3 -> CLIP_SKILL_OPEN_PATH;
            case 4 -> CLIP_SKILL_FINAL_STITCH;
            default -> CLIP_IDLE;
        };
    }

    private static String normalizeClip(String clip) {
        if (clip == null) {
            return CLIP_IDLE;
        }
        return switch (clip) {
            case CLIP_ENTRANCE, CLIP_IDLE, CLIP_CRAWL,
                 CLIP_SKILL_DISSECTION, CLIP_SKILL_SUTURE_HEAL,
                 CLIP_SKILL_OPEN_PATH, CLIP_SKILL_FINAL_STITCH,
                 CLIP_DISMISS -> clip;
            default -> CLIP_IDLE;
        };
    }

    private static RawAnimation animationFor(String clip) {
        return switch (clip) {
            case CLIP_ENTRANCE -> ANIM_ENTRANCE;
            case CLIP_CRAWL -> ANIM_CRAWL;
            case CLIP_SKILL_DISSECTION -> ANIM_DISSECTION;
            case CLIP_SKILL_SUTURE_HEAL -> ANIM_SUTURE_HEAL;
            case CLIP_SKILL_OPEN_PATH -> ANIM_OPEN_PATH;
            case CLIP_SKILL_FINAL_STITCH -> ANIM_FINAL_STITCH;
            case CLIP_DISMISS -> ANIM_DISMISS;
            default -> ANIM_IDLE;
        };
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "marionette", BLEND, state -> {
            // Nothing to blend from the first time: she is born in her pose, not in the one of the model at rest.
            state.getController().transitionLength(posed || CLIP_ENTRANCE.equals(currentClip) ? BLEND : 0);
            posed = true;
            if (forceRestart) {
                forceRestart = false;
                state.getController().forceAnimationReset();
            }
            return state.setAndContinue(animationFor(currentClip));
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
