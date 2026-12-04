package com.bleachmod.client.model;

import com.bleachmod.common.appearance.AppearanceData;
import com.bleachmod.common.visual.HumanoidClipResolver;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Per-player GeckoLib 4.8.4 animatable backing the Articulated Humanoid v7 renderer.
 * Maintains a real full-duration attack timer decoupled from vanilla's 6-tick swing flag so
 * 5-hit Yari combos (0.8-1.2s), 3-hit Katana combos (0.55s), Dual-Wield, and tool swings
 * complete cleanly without cutting off mid-motion.
 */
public final class ArticulatedPlayerAnimatable implements GeoAnimatable {
    private static final int[] YARI_DURATIONS = {14, 15, 15, 18, 20};
    private static final int[] KATANA_DURATIONS = {14, 15, 17};
    private static final int[] DUAL_WIELD_DURATIONS = {12, 13, 13, 14, 16};
    private int lastSlashTrailSerial = -1;
    private boolean bowReleaseJustTriggered = false;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private AbstractClientPlayer player;
    private ResourceLocation skinTexture;
    private AppearanceData appearance;
    private boolean slim;
    private String clipName = "animation.humanoid.humanoid_idle";
    private boolean clipLoop = true;
    private int transitionTicks = 4;
    private boolean restartSameClip = false;
    private double tick = 0.0;
    private float headPitchDeg = 0.0F;
    private float headYawDeg = 0.0F;
    private float bowDrawPull = -1.0F;

    // Full-duration attack, combo, landing & bow release trackers
    private boolean wasSwinging = false;
    private int lastSwingTime = -1;
    private int comboStep = 0;
    private int swingSerial = 0;
    private int lastConsumedSwingSerial = 0;
    private long lastSwingMs = 0L;
    private int attackTicksRemaining = 0;
    private int lastGameTick = Integer.MIN_VALUE;
    private HumanoidClipResolver.WeaponKind lastWeapon = HumanoidClipResolver.WeaponKind.NONE;
    private boolean lastDualWield = false;

    private boolean wasOnGround = true;
    private int airTicks = 0;
    private int landHoldTicks = 0;
    private boolean wasUsingBow = false;
    private int bowReleaseHoldTicks = 0;
    private String timedSkillKind = "";
    private int timedSkillTicksRemaining = 0;
    private int lastSkillGameTick = Integer.MIN_VALUE;
    private int skillSerial = 0;
    private int lastConsumedSkillSerial = 0;

    public void triggerSkill(String kind, int durationTicks) {
        if (kind == null || kind.isEmpty() || durationTicks <= 0) return;
        this.timedSkillKind = kind;
        this.timedSkillTicksRemaining = durationTicks;
        this.skillSerial++;
    }

    public String pollTimedSkill(int playerTickCount, boolean cancel) {
        if (cancel) {
            timedSkillTicksRemaining = 0;
            timedSkillKind = "";
            return "";
        }
        if (playerTickCount != lastSkillGameTick) {
            lastSkillGameTick = playerTickCount;
            if (timedSkillTicksRemaining > 0) {
                timedSkillTicksRemaining--;
                if (timedSkillTicksRemaining == 0) {
                    timedSkillKind = "";
                }
            }
        }
        return timedSkillTicksRemaining > 0 ? timedSkillKind : "";
    }

    public void syncFrame(AbstractClientPlayer player, ResourceLocation skinTexture, AppearanceData appearance,
                          boolean slim, double tick, float headYawDeg, float headPitchDeg) {
        this.player = player;
        this.skinTexture = skinTexture;
        this.appearance = appearance;
        this.slim = slim;
        this.tick = tick;
        this.headYawDeg = headYawDeg;
        this.headPitchDeg = headPitchDeg;
    }

    /**
     * Updates combo step and real attack playback duration (decoupled from vanilla's 6-tick swinging flag).
     * Returns true while the full articulated attack animation should stay active.
     */
    public boolean updateAttackWindow(boolean swingingNow, HumanoidClipResolver.WeaponKind weapon,
                                      boolean dualWield, boolean cancelAttack, int playerTickCount, long nowMs) {
        return updateAttackWindow(swingingNow, -1, weapon, dualWield, cancelAttack, playerTickCount, nowMs);
    }

    public boolean updateAttackWindow(boolean swingingNow, int swingTime, HumanoidClipResolver.WeaponKind weapon,
                                      boolean dualWield, boolean cancelAttack, int playerTickCount, long nowMs) {
        if (weapon != lastWeapon || dualWield != lastDualWield || cancelAttack) {
            attackTicksRemaining = 0;
            if (weapon != lastWeapon || dualWield != lastDualWield) {
                comboStep = 0;
                lastSwingMs = 0L;
            }
            lastWeapon = weapon;
            lastDualWield = dualWield;
        }
        boolean newTick = playerTickCount != lastGameTick;
        if (newTick) {
            lastGameTick = playerTickCount;
            if (attackTicksRemaining > 0) attackTicksRemaining--;
        }

        int mod = dualWield
                ? DUAL_WIELD_DURATIONS.length
                : (weapon == HumanoidClipResolver.WeaponKind.SHINIGAMI_YARI ? YARI_DURATIONS.length : KATANA_DURATIONS.length);
        boolean restartedDuringSwing = swingingNow && swingTime >= 0 && lastSwingTime > 0 && swingTime < lastSwingTime;
        if (swingingNow && (!wasSwinging || restartedDuringSwing) && !cancelAttack) {
            if (nowMs - lastSwingMs <= 1650L) {
                comboStep = (comboStep + 1) % mod;
            } else {
                comboStep = 0;
            }
            lastSwingMs = nowMs;
            swingSerial++;
            attackTicksRemaining = durationFor(weapon, dualWield, comboStep);
        }
        wasSwinging = swingingNow;
        lastSwingTime = swingingNow ? swingTime : -1;
        return attackTicksRemaining > 0;
    }

    private static int durationFor(HumanoidClipResolver.WeaponKind weapon, boolean dualWield, int step) {
        if (dualWield) return DUAL_WIELD_DURATIONS[Math.floorMod(step, DUAL_WIELD_DURATIONS.length)];
        return switch (weapon) {
            case SHINIGAMI_YARI -> YARI_DURATIONS[Math.floorMod(step, YARI_DURATIONS.length)];
            case SWORD -> KATANA_DURATIONS[Math.floorMod(step, KATANA_DURATIONS.length)];
            case TRIDENT -> 12;
            default -> 9;
        };
    }

    public int getComboStep() { return comboStep; }

    /** Returns true exactly once per fresh swing trigger so client slash trails fire without duplicates. */
    public boolean consumeFreshSwingForTrail() {
        if (swingSerial != lastSlashTrailSerial && attackTicksRemaining > 0) {
            lastSlashTrailSerial = swingSerial;
            return true;
        }
        return false;
    }

    public boolean consumeFreshBowRelease() {
        if (bowReleaseJustTriggered) {
            bowReleaseJustTriggered = false;
            return true;
        }
        return false;
    }

    /** Only flags a true landing after >= 7 ticks airborne, preventing sprint-hop / 1-block stutter. */
    public boolean updateLanding(boolean onGroundNow) {
        if (!onGroundNow) {
            airTicks = Math.min(200, airTicks + 1);
            landHoldTicks = 0;
        } else {
            if (!wasOnGround && airTicks >= 7) {
                landHoldTicks = 4;
            } else if (landHoldTicks > 0) {
                landHoldTicks--;
            }
            airTicks = 0;
        }
        wasOnGround = onGroundNow;
        return landHoldTicks > 0;
    }

    public boolean updateBowRelease(boolean usingBowNow) {
        if (!usingBowNow && wasUsingBow) {
            bowReleaseHoldTicks = 9;
            bowReleaseJustTriggered = true;
        } else if (bowReleaseHoldTicks > 0) {
            bowReleaseHoldTicks--;
        }
        wasUsingBow = usingBowNow;
        return bowReleaseHoldTicks > 0;
    }

    public void setClip(String name, boolean loop, int transitionTicks) {
        boolean sameClip = name.equals(this.clipName) && loop == this.clipLoop;
        this.transitionTicks = Math.max(1, Math.min(8, transitionTicks));
        if (!sameClip) {
            this.clipName = name;
            this.clipLoop = loop;
            this.restartSameClip = false;
            this.lastConsumedSwingSerial = this.swingSerial;
            this.lastConsumedSkillSerial = this.skillSerial;
        } else if (!loop && (this.swingSerial != this.lastConsumedSwingSerial || this.skillSerial != this.lastConsumedSkillSerial)) {
            this.restartSameClip = true;
            this.lastConsumedSwingSerial = this.swingSerial;
            this.lastConsumedSkillSerial = this.skillSerial;
        }
    }

    public AbstractClientPlayer getPlayer() { return player; }
    public ResourceLocation getSkinTexture() { return skinTexture; }
    public AppearanceData getAppearance() { return appearance; }
    public boolean isSlim() { return slim; }
    public String getClipName() { return clipName; }
    public float getHeadYawDeg() { return headYawDeg; }
    public float getHeadPitchDeg() { return headPitchDeg; }
    public float getBowDrawPull() { return bowDrawPull; }
    public void setBowDrawPull(float pull) { this.bowDrawPull = pull; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "humanoid_v7", 4, state -> {
            state.getController().setTransitionLength(transitionTicks);
            if (restartSameClip) {
                restartSameClip = false;
                state.getController().forceAnimationReset();
            }
            RawAnimation raw = clipLoop
                    ? RawAnimation.begin().thenLoop(clipName)
                    : RawAnimation.begin().thenPlayAndHold(clipName);
            return state.setAndContinue(raw);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public double getTick(Object o) {
        return tick;
    }
}
