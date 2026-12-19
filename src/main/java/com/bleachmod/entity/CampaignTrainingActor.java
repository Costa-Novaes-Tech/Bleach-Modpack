package com.bleachmod.entity;

import com.bleachmod.Reference;
import com.bleachmod.common.quest.MissionDifficultyService;
import com.bleachmod.common.quest.PrepTrainingBalance;
import com.bleachmod.registry.ModEntities;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

/** Personal, bounded exercise actor. The persistent service NPC remains separate. */
public final class CampaignTrainingActor extends PathfinderMob {
    /** Urahara's duel cycle. Only {@link #OPENING} leaves his guard down. */
    public enum DuelState { APPROACH, WINDUP, OPENING }

    private DuelState duelState = DuelState.APPROACH;
    private int stateTicks;
    /** Yaw at the end of the previous tick; Urahara's turn rate is limited against it. */
    private float turnYaw;
    private boolean yawKnown;

    public CampaignTrainingActor(EntityType<? extends CampaignTrainingActor> type, Level level) { super(type, level); }

    /**
     * Ururu's blow is a mission attack (no world-difficulty scaling, owner's mission multiplier). Urahara's duel blow
     * is left on the old path on purpose: it goes through armor, a registered pending item.
     */
    @Override public boolean doHurtTarget(Entity target) {
        if (!isUruru() || !(target instanceof LivingEntity victim)) return super.doHurtTarget(target);
        boolean hurt = MissionDifficultyService.hurt(this, victim, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (hurt) setLastHurtMob(victim);
        return hurt;
    }

    public boolean isUruru() { return getType() == ModEntities.TRAINING_URURU.get(); }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.3D).add(Attributes.ATTACK_DAMAGE).add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        if (isUruru()) goalSelector.addGoal(1, new UruruMelee(this));
        else goalSelector.addGoal(1, new DuelGoal(this));
    }

    /** Damage dealt per blow, already resolved for the stage's reference max Health. */
    public void setBlowDamage(double damage) { getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage); }

    public DuelState getDuelState() { return duelState; }

    /** True when {@code point} lies inside the frontal guard cone (horizontal angle) of this actor. */
    public boolean isInFrontalCone(Entity point) {
        double dx = point.getX() - getX(), dz = point.getZ() - getZ();
        if (dx * dx + dz * dz < 1.0E-6) return true;
        float toPoint = (float) (Mth.atan2(dz, dx) * (180D / Math.PI)) - 90F;
        return Math.abs(Mth.wrapDegrees(toPoint - getYRot())) <= PrepTrainingBalance.URAHARA_GUARD_DEGREES / 2.0F;
    }

    /** Test hook: sets body, head and turn-limit yaw at once, without ticking. */
    public void faceYaw(float yaw) {
        setYRot(yaw); setYHeadRot(yaw); setYBodyRot(yaw);
        yRotO = yaw; yBodyRotO = yaw; yHeadRotO = yaw;
        turnYaw = yaw; yawKnown = true;
    }

    /** Test hook: puts Urahara straight into the guard-down window. */
    public void enterOpeningForTest() { enter(DuelState.OPENING); }

    private void enter(DuelState next) { duelState = next; stateTicks = 0; }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide || isUruru()) return;
        // After vanilla movement and look controls: only the duel logic decides where he faces, at a limited rate.
        if (!yawKnown) { turnYaw = getYRot(); yawKnown = true; }
        float desired = turnYaw;
        var target = getTarget();
        if (target != null && duelState != DuelState.OPENING) {
            desired = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * (180D / Math.PI)) - 90F;
        }
        float step = Mth.clamp(Mth.wrapDegrees(desired - turnYaw), -PrepTrainingBalance.URAHARA_TURN_DEGREES_PER_TICK,
                PrepTrainingBalance.URAHARA_TURN_DEGREES_PER_TICK);
        turnYaw = Mth.wrapDegrees(turnYaw + step);
        setYRot(turnYaw); setYBodyRot(turnYaw); setYHeadRot(turnYaw);
    }

    @Override public boolean isInvulnerableTo(DamageSource source) {
        var tag = getPersistentData();
        return isUruru() || source.getEntity() == null || !tag.hasUUID(Reference.TAG_QUEST_OWNER)
                || !tag.getUUID(Reference.TAG_QUEST_OWNER).equals(source.getEntity().getUUID()) || super.isInvulnerableTo(source);
    }

    /** Ururu keeps vanilla melee, at the slower training cadence and without any lunge. */
    private static final class UruruMelee extends MeleeAttackGoal {
        UruruMelee(CampaignTrainingActor actor) { super(actor, 1.1D, true); }
        @Override protected int getAttackInterval() { return adjustedTickDelay(PrepTrainingBalance.URURU_ATTACK_INTERVAL); }
    }

    /** Approach, wind up, strike, then stand open. */
    private static final class DuelGoal extends Goal {
        private final CampaignTrainingActor actor;

        DuelGoal(CampaignTrainingActor actor) {
            this.actor = actor;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override public boolean canUse() { return actor.getTarget() != null && actor.getTarget().isAlive(); }
        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public void stop() { actor.getNavigation().stop(); }

        @Override public void tick() {
            LivingEntity target = actor.getTarget();
            if (target == null) return;
            double reach = PrepTrainingBalance.URAHARA_REACH;
            switch (actor.duelState) {
                case APPROACH -> {
                    if (actor.distanceTo(target) <= reach && actor.isInFrontalCone(target)) {
                        actor.getNavigation().stop();
                        actor.enter(DuelState.WINDUP);
                        actor.level().playSound(null, actor.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1F, 1F);
                    } else actor.getNavigation().moveTo(target, 1.1D);
                }
                case WINDUP -> {
                    if (++actor.stateTicks >= PrepTrainingBalance.URAHARA_WINDUP_TICKS) {
                        if (actor.distanceTo(target) <= reach && actor.isInFrontalCone(target)) {
                            target.hurt(actor.damageSources().mobAttack(actor), (float) actor.getAttributeValue(Attributes.ATTACK_DAMAGE));
                            actor.level().playSound(null, actor.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1F, 1F);
                        }
                        actor.enter(DuelState.OPENING);
                    }
                }
                case OPENING -> {
                    actor.getNavigation().stop();
                    if (++actor.stateTicks >= PrepTrainingBalance.URAHARA_OPENING_TICKS) actor.enter(DuelState.APPROACH);
                }
            }
        }
    }
}
