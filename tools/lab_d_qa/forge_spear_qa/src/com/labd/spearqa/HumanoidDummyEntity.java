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
import software.bernie.geckolib.util.GeckoLibUtil;

public class HumanoidDummyEntity extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<String> CLIP_KEY =
            SynchedEntityData.defineId(HumanoidDummyEntity.class, EntityDataSerializers.STRING);

    private static final double QA_ANIM_SPEED = Double.parseDouble(System.getProperty("labd.humanoidQa.animSpeed", "0.25"));

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final RawAnimation ANIM_CALIB_NEUTRAL = RawAnimation.begin().thenLoop("animation.humanoid.calib_neutral");
    private static final RawAnimation ANIM_CALIB_TORSO = RawAnimation.begin().thenPlayAndHold("animation.humanoid.calib_torso_fwd");
    private static final RawAnimation ANIM_CALIB_KNEE = RawAnimation.begin().thenPlayAndHold("animation.humanoid.calib_knee_bend");
    private static final RawAnimation ANIM_CALIB_ELBOW = RawAnimation.begin().thenPlayAndHold("animation.humanoid.calib_elbow_bend");
    private static final RawAnimation ANIM_CALIB_ABDUCT = RawAnimation.begin().thenPlayAndHold("animation.humanoid.calib_abduct_yaw");

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_walk_loop");
    private static final RawAnimation ANIM_RUN_START = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_run_start");
    private static final RawAnimation ANIM_RUN_LOOP = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_run_loop");
    private static final RawAnimation ANIM_RUN_STOP = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_run_stop");
    private static final RawAnimation ANIM_JUMP_START = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_jump_start");
    private static final RawAnimation ANIM_FALL_LOOP = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_fall_loop");
    private static final RawAnimation ANIM_LAND = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_land");
    private static final RawAnimation ANIM_WATER_TREAD = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_water_tread");
    private static final RawAnimation ANIM_SWIM_LOOP = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_swim_loop");
    private static final RawAnimation ANIM_WALL_PUSH = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_wall_push");
    private static final RawAnimation ANIM_HOLD_ITEM = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_hold_item");
    private static final RawAnimation ANIM_EAT = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_eat");
    private static final RawAnimation ANIM_DRINK_POTION = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_drink_potion");
    private static final RawAnimation ANIM_PUNCH_MINE = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_punch_mine");
    private static final RawAnimation ANIM_PUNCH_BARE = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_punch_bare");
    private static final RawAnimation ANIM_MINE_PICKAXE = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_mine_pickaxe");
    private static final RawAnimation ANIM_CHOP_AXE = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_chop_axe");
    private static final RawAnimation ANIM_DIG_SHOVEL = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_dig_shovel");
    private static final RawAnimation ANIM_TILL_HOE = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_till_hoe");
    private static final RawAnimation ANIM_INTERACT = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_interact");
    private static final RawAnimation ANIM_BASIC_SWORD_IDLE = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_basic_sword_idle");
    private static final RawAnimation ANIM_BASIC_SWORD_SWING = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_basic_sword_swing");
    private static final RawAnimation ANIM_BASIC_SWORD_SWING_2 = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_basic_sword_swing_2");
    private static final RawAnimation ANIM_BASIC_TRIDENT = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_basic_trident");
    private static final RawAnimation ANIM_BASIC_TRIDENT_IDLE = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_basic_trident_idle");
    private static final RawAnimation ANIM_BASIC_TRIDENT_THROW = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_basic_trident_throw");
    private static final RawAnimation ANIM_CROUCH_ENTER = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_crouch_enter");
    private static final RawAnimation ANIM_CROUCH_IDLE = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_crouch_idle");
    private static final RawAnimation ANIM_CROUCH_WALK = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_crouch_walk");
    private static final RawAnimation ANIM_CROUCH_EXIT = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_crouch_exit");
    private static final RawAnimation ANIM_SLIDE_START = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_slide_start");
    private static final RawAnimation ANIM_SLIDE_LOOP = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_slide_loop");
    private static final RawAnimation ANIM_SLIDE_EXIT_CROUCH = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_slide_exit_crouch");
    private static final RawAnimation ANIM_SLIDE_EXIT_RUN = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_slide_exit_run");
    private static final RawAnimation ANIM_SHUNPO_LAUNCH = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_shunpo_launch");
    private static final RawAnimation ANIM_SHUNPO_ARRIVE_FWD = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_shunpo_arrive_fwd");
    private static final RawAnimation ANIM_SHUNPO_ARRIVE_BACK = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_shunpo_arrive_back");
    private static final RawAnimation ANIM_SHUNPO_ARRIVE_LEFT = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_shunpo_arrive_left");
    private static final RawAnimation ANIM_SHUNPO_ARRIVE_RIGHT = RawAnimation.begin().thenPlayAndHold("animation.humanoid.humanoid_shunpo_arrive_right");
    private static final RawAnimation ANIM_ELYTRA_GLIDE = RawAnimation.begin().thenLoop("animation.humanoid.humanoid_elytra_glide");
    // Gate D: Armed Shinigami Yari Spear Clips (13 clips on v7 humanoid base!)
    private static final RawAnimation ANIM_SPEAR_GUARD_IDLE = RawAnimation.begin().thenLoop("animation.humanoid.spear_guard_idle");
    private static final RawAnimation ANIM_SPEAR_WALK_LOOP = RawAnimation.begin().thenLoop("animation.humanoid.spear_walk_loop");
    private static final RawAnimation ANIM_SPEAR_RUN_START = RawAnimation.begin().thenPlayAndHold("animation.humanoid.spear_run_start");
    private static final RawAnimation ANIM_SPEAR_RUN_LOOP = RawAnimation.begin().thenLoop("animation.humanoid.spear_run_loop");
    private static final RawAnimation ANIM_SPEAR_RUN_STOP = RawAnimation.begin().thenPlayAndHold("animation.humanoid.spear_run_stop");
    private static final RawAnimation ANIM_SPEAR_JUMP_START = RawAnimation.begin().thenPlayAndHold("animation.humanoid.spear_jump_start");
    private static final RawAnimation ANIM_SPEAR_FALL_LOOP = RawAnimation.begin().thenLoop("animation.humanoid.spear_fall_loop");
    private static final RawAnimation ANIM_SPEAR_LAND = RawAnimation.begin().thenPlayAndHold("animation.humanoid.spear_land");
    private static final RawAnimation ANIM_SPEAR_COMBO_1 = RawAnimation.begin().thenPlayAndHold("animation.humanoid.spear_combo_1_thrust");
    private static final RawAnimation ANIM_SPEAR_COMBO_2 = RawAnimation.begin().thenPlayAndHold("animation.humanoid.spear_combo_2_sweep_cut");
    private static final RawAnimation ANIM_SPEAR_COMBO_3 = RawAnimation.begin().thenPlayAndHold("animation.humanoid.spear_combo_3_rising_cut");
    private static final RawAnimation ANIM_SPEAR_COMBO_4 = RawAnimation.begin().thenPlayAndHold("animation.humanoid.spear_combo_4_tornado");
    private static final RawAnimation ANIM_SPEAR_COMBO_5 = RawAnimation.begin().thenPlayAndHold("animation.humanoid.spear_combo_5_overhead_slam");

    public HumanoidDummyEntity(EntityType<? extends PathfinderMob> type, Level level) {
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
        this.entityData.define(CLIP_KEY, "calib_neutral");
    }

    @Override
    protected void registerGoals() {
        // Controlled deterministically by HumanoidGateBQaHarness
    }

    public void setClipKey(String key) {
        this.entityData.set(CLIP_KEY, key);
    }

    public String getClipKey() {
        return this.entityData.get(CLIP_KEY);
    }

    private String lastHandledClip = "calib_neutral";

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "humanoid_state_controller", 0, state -> {
            String key = this.getClipKey();
            if (!key.equals(this.lastHandledClip)) {
                this.lastHandledClip = key;
                state.getController().forceAnimationReset();
            }
            RawAnimation target = switch (key) {
                case "calib_torso_fwd" -> ANIM_CALIB_TORSO;
                case "calib_knee_bend" -> ANIM_CALIB_KNEE;
                case "calib_elbow_bend" -> ANIM_CALIB_ELBOW;
                case "calib_abduct_yaw" -> ANIM_CALIB_ABDUCT;
                case "idle" -> ANIM_IDLE;
                case "walk_loop" -> ANIM_WALK;
                case "run_start" -> ANIM_RUN_START;
                case "run_loop" -> ANIM_RUN_LOOP;
                case "run_stop" -> ANIM_RUN_STOP;
                case "jump_start" -> ANIM_JUMP_START;
                case "fall_loop" -> ANIM_FALL_LOOP;
                case "land" -> ANIM_LAND;
                case "water_tread" -> ANIM_WATER_TREAD;
                case "swim_loop" -> ANIM_SWIM_LOOP;
                case "wall_push" -> ANIM_WALL_PUSH;
                case "hold_item" -> ANIM_HOLD_ITEM;
                case "eat" -> ANIM_EAT;
                case "drink_potion" -> ANIM_DRINK_POTION;
                case "punch_mine" -> ANIM_PUNCH_MINE;
                case "punch_bare" -> ANIM_PUNCH_BARE;
                case "mine_pickaxe" -> ANIM_MINE_PICKAXE;
                case "chop_axe" -> ANIM_CHOP_AXE;
                case "dig_shovel" -> ANIM_DIG_SHOVEL;
                case "till_hoe" -> ANIM_TILL_HOE;
                case "interact" -> ANIM_INTERACT;
                case "basic_sword_idle" -> ANIM_BASIC_SWORD_IDLE;
                case "basic_sword_swing" -> ANIM_BASIC_SWORD_SWING;
                case "basic_sword_swing_2" -> ANIM_BASIC_SWORD_SWING_2;
                case "basic_trident" -> ANIM_BASIC_TRIDENT;
                case "basic_trident_idle" -> ANIM_BASIC_TRIDENT_IDLE;
                case "basic_trident_throw" -> ANIM_BASIC_TRIDENT_THROW;
                case "crouch_enter" -> ANIM_CROUCH_ENTER;
                case "crouch_idle" -> ANIM_CROUCH_IDLE;
                case "crouch_walk" -> ANIM_CROUCH_WALK;
                case "crouch_exit" -> ANIM_CROUCH_EXIT;
                case "slide_start" -> ANIM_SLIDE_START;
                case "slide_loop" -> ANIM_SLIDE_LOOP;
                case "slide_exit_crouch" -> ANIM_SLIDE_EXIT_CROUCH;
                case "slide_exit_run" -> ANIM_SLIDE_EXIT_RUN;
                case "shunpo_launch" -> ANIM_SHUNPO_LAUNCH;
                case "shunpo_arrive_fwd" -> ANIM_SHUNPO_ARRIVE_FWD;
                case "shunpo_arrive_back" -> ANIM_SHUNPO_ARRIVE_BACK;
                case "shunpo_arrive_left" -> ANIM_SHUNPO_ARRIVE_LEFT;
                case "shunpo_arrive_right" -> ANIM_SHUNPO_ARRIVE_RIGHT;
                case "elytra_glide" -> ANIM_ELYTRA_GLIDE;
                case "spear_guard_idle" -> ANIM_SPEAR_GUARD_IDLE;
                case "spear_walk_loop" -> ANIM_SPEAR_WALK_LOOP;
                case "spear_run_start" -> ANIM_SPEAR_RUN_START;
                case "spear_run_loop" -> ANIM_SPEAR_RUN_LOOP;
                case "spear_run_stop" -> ANIM_SPEAR_RUN_STOP;
                case "spear_jump_start" -> ANIM_SPEAR_JUMP_START;
                case "spear_fall_loop" -> ANIM_SPEAR_FALL_LOOP;
                case "spear_land" -> ANIM_SPEAR_LAND;
                case "spear_combo_1_thrust" -> ANIM_SPEAR_COMBO_1;
                case "spear_combo_2_sweep_cut" -> ANIM_SPEAR_COMBO_2;
                case "spear_combo_3_rising_cut" -> ANIM_SPEAR_COMBO_3;
                case "spear_combo_4_tornado" -> ANIM_SPEAR_COMBO_4;
                case "spear_combo_5_overhead_slam" -> ANIM_SPEAR_COMBO_5;
                default -> ANIM_CALIB_NEUTRAL;
            };
            return state.setAndContinue(target);
        }).setAnimationSpeed(QA_ANIM_SPEED));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
