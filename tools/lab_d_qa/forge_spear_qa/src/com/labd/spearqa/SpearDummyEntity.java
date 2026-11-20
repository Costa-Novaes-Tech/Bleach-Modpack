package com.labd.spearqa;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SpearDummyEntity extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<String> CLIP_KEY =
            SynchedEntityData.defineId(SpearDummyEntity.class, EntityDataSerializers.STRING);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final RawAnimation ANIM_GUARD_IDLE = RawAnimation.begin().thenLoop("animation.combatant.spear_guard_idle");
    private static final RawAnimation ANIM_COMBO_1 = RawAnimation.begin().thenPlayAndHold("animation.combatant.spear_combo_1_thrust");
    private static final RawAnimation ANIM_COMBO_2 = RawAnimation.begin().thenPlayAndHold("animation.combatant.spear_combo_2_spin_downcut");
    private static final RawAnimation ANIM_COMBO_3 = RawAnimation.begin().thenPlayAndHold("animation.combatant.spear_combo_3_rising_cut");
    private static final RawAnimation ANIM_COMBO_4 = RawAnimation.begin().thenPlayAndHold("animation.combatant.spear_combo_4_tornado");
    private static final RawAnimation ANIM_COMBO_5 = RawAnimation.begin().thenPlayAndHold("animation.combatant.spear_combo_5_overhead_slam");
    private static final RawAnimation ANIM_COMBO_CHAIN = RawAnimation.begin()
            .thenPlay("animation.combatant.spear_combo_1_thrust")
            .thenPlay("animation.combatant.spear_combo_2_spin_downcut")
            .thenPlay("animation.combatant.spear_combo_3_rising_cut")
            .thenPlay("animation.combatant.spear_combo_4_tornado")
            .thenPlayAndHold("animation.combatant.spear_combo_5_overhead_slam");
    private static final RawAnimation ANIM_RUN_START = RawAnimation.begin().thenPlayAndHold("animation.combatant.run_start");
    private static final RawAnimation ANIM_RUN_LOOP = RawAnimation.begin().thenLoop("animation.combatant.run_loop");
    private static final RawAnimation ANIM_RUN_STOP = RawAnimation.begin().thenPlayAndHold("animation.combatant.run_stop");
    private static final RawAnimation ANIM_JUMP_START = RawAnimation.begin().thenPlayAndHold("animation.combatant.jump_start");
    private static final RawAnimation ANIM_FALL_LOOP = RawAnimation.begin().thenLoop("animation.combatant.fall_loop");
    private static final RawAnimation ANIM_LAND = RawAnimation.begin().thenPlayAndHold("animation.combatant.land");

    public SpearDummyEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setInvulnerable(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(CLIP_KEY, "guard_idle");
    }

    @Override
    protected void registerGoals() {
        // Controlled deterministically by ForgeQaHarness (no random AI goals overriding pose/yaw).
    }

    public void setClipKey(String key) {
        this.entityData.set(CLIP_KEY, key);
    }

    public String getClipKey() {
        return this.entityData.get(CLIP_KEY);
    }

    private static final double QA_ANIM_SPEED = Double.parseDouble(System.getProperty("labd.spearQa.animSpeed", "1.0"));
    private String lastHandledClip = "guard_idle";

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Single isolated controller guaranteeing mutual exclusion across idle, combat, and locomotion clips.
        controllers.add(new AnimationController<>(this, "spear_state_controller", 0, state -> {
            String key = this.getClipKey();
            if (!key.equals(this.lastHandledClip)) {
                this.lastHandledClip = key;
                state.getController().forceAnimationReset();
            }
            RawAnimation target = switch (key) {
                case "combo_1" -> ANIM_COMBO_1;
                case "combo_2" -> ANIM_COMBO_2;
                case "combo_3" -> ANIM_COMBO_3;
                case "combo_4" -> ANIM_COMBO_4;
                case "combo_5" -> ANIM_COMBO_5;
                case "combo_chain" -> ANIM_COMBO_CHAIN;
                case "run_start" -> ANIM_RUN_START;
                case "run_loop" -> ANIM_RUN_LOOP;
                case "run_stop" -> ANIM_RUN_STOP;
                case "jump_start" -> ANIM_JUMP_START;
                case "fall_loop" -> ANIM_FALL_LOOP;
                case "land" -> ANIM_LAND;
                default -> ANIM_GUARD_IDLE;
            };
            return state.setAndContinue(target);
        }).setAnimationSpeed(QA_ANIM_SPEED));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
