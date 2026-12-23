package com.bleachmod.entity;

import com.bleachmod.common.network.s2c.AreaWarningS2C;
import com.bleachmod.common.visual.WarningArea;
import com.bleachmod.Reference;
import com.bleachmod.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animation.RawAnimation;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Grand Fisher: sweep, charge and a human lure. Numbers are provisional early-campaign tuning at Normal difficulty. */
public final class StoryGrandFisherEntity extends StoryBossEntity {
    public static final int SWEEP = 1, CHARGE = 2, LURE = 3;
    public static final int SWEEP_IMPACT_TICK = 14, SWEEP_TOTAL_TICKS = 30, SWEEP_COOLDOWN = 40;
    public static final double SWEEP_REACH = 4.5, SWEEP_ARC_DEGREES = 120;
    public static final float SWEEP_DAMAGE = 7;
    public static final int CHARGE_WINDUP_TICKS = 18, CHARGE_DASH_END_TICK = 30, CHARGE_TOTAL_TICKS = 50, CHARGE_COOLDOWN = 140;
    public static final double CHARGE_MIN_RANGE = 4, CHARGE_MAX_RANGE = 10, CHARGE_SPEED = .75;
    public static final float CHARGE_DAMAGE = 8;
    public static final int LURE_SPAWN_TICK = 12, LURE_TOTAL_TICKS = 24, LURE_COOLDOWN = 200, LURE_COOLDOWN_ENRAGED = 140, STUN_TICKS = 40;
    public static final double LURE_DISTANCE = 6, LURE_PULL_BLOCKS = 3;
    public static final float LURE_DAMAGE = 6;
    public static final int LURE_SLOW_TICKS = 40;
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.boss.idle");
    private static final RawAnimation WALK_ANIMATION = RawAnimation.begin().thenLoop("animation.boss.walk");
    private static final RawAnimation SWEEP_ANIMATION = RawAnimation.begin().thenPlay("animation.boss.melee");
    private static final RawAnimation CHARGE_ANIMATION = RawAnimation.begin().thenPlay("animation.boss.charge");
    private static final RawAnimation LURE_ANIMATION = RawAnimation.begin().thenPlay("animation.boss.slam");
    private final Set<UUID> chargeVictims = new HashSet<>();
    private Vec3 chargeDirection = Vec3.ZERO;
    private GrandFisherLureEntity lure;
    private int stunTicks;

    public StoryGrandFisherEntity(EntityType<? extends StoryGrandFisherEntity> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE);
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 320).add(Attributes.ATTACK_DAMAGE, SWEEP_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, .24).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, .6);
    }
    public static float maxSingleHitDamage() { return Math.max(SWEEP_DAMAGE, Math.max(CHARGE_DAMAGE, LURE_DAMAGE)); }

    public boolean isStunned() { return stunTicks > 0; }
    public int getStunTicks() { return stunTicks; }
    public GrandFisherLureEntity getLure() { return lure != null && !lure.isRemoved() ? lure : null; }
    /** Called by the lure when the owner strikes it first. */
    public void stun() {
        stunTicks = STUN_TICKS;
        cancelAttack();
        getNavigation().stop();
        particles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + getBbHeight(), getZ(), 6, 1, .5, 1, 0);
    }

    @Override public boolean retreatsOnDefeat() { return true; }
    @Override protected boolean isBusy() { return stunTicks > 0; }
    @Override protected void tickBoss() {
        if (stunTicks > 0) stunTicks--;
        if (lure != null && lure.isRemoved()) lure = null;
    }
    @Override protected int maxCooldown(int attack) {
        return switch (attack) { case SWEEP -> SWEEP_COOLDOWN; case CHARGE -> CHARGE_COOLDOWN; case LURE -> LURE_COOLDOWN; default -> 0; };
    }
    @Override protected int cooldownFor(int attack) { return attack == LURE && enraged() ? LURE_COOLDOWN_ENRAGED : super.cooldownFor(attack); }
    @Override protected int totalTicks(int attack) {
        return switch (attack) { case SWEEP -> SWEEP_TOTAL_TICKS; case CHARGE -> CHARGE_TOTAL_TICKS; default -> LURE_TOTAL_TICKS; };
    }
    @Override protected int windupTicks(int attack) {
        return switch (attack) { case SWEEP -> SWEEP_IMPACT_TICK; case CHARGE -> CHARGE_WINDUP_TICKS; case LURE -> LURE_SPAWN_TICK; default -> 0; };
    }
    @Override protected boolean canBegin(int attack, LivingEntity target) {
        double distance = flatDistance(target);
        return switch (attack) {
            case SWEEP -> distance <= SWEEP_REACH && hasLineOfSight(target);
            case CHARGE -> distance >= CHARGE_MIN_RANGE && distance <= CHARGE_MAX_RANGE && hasLineOfSight(target);
            case LURE -> getLure() == null && distance <= 16;
            default -> false;
        };
    }
    @Override protected boolean movementLocked() {
        boolean dashing = getAttackId() == CHARGE && getAttackTick() >= CHARGE_WINDUP_TICKS && getAttackTick() <= CHARGE_DASH_END_TICK;
        return isBusy() || isAttacking() && !dashing;
    }
    @Override protected void onAttackStart(int attack, LivingEntity target) {
        chargeVictims.clear();
        Vec3 direction = target.position().subtract(position()).multiply(1, 0, 1);
        chargeDirection = direction.lengthSqr() < 1.0E-4 ? forward() : direction.normalize();
        if (attack == SWEEP) warn(WarningArea.arc(SWEEP_REACH, SWEEP_ARC_DEGREES, attackYaw()).between(-2.3, getBbHeight()), position(), SWEEP_IMPACT_TICK, SWEEP_IMPACT_TICK, getEyeHeight(), 1.62F);
        if (attack == CHARGE) warn(WarningArea.dash(CHARGE_SPEED, chargeSteps(), getBbWidth() + .5 + WarningArea.PLAYER, attackYaw()).between(-2.3, getBbHeight()), position(), CHARGE_WINDUP_TICKS, CHARGE_DASH_END_TICK, AreaWarningS2C.NO_WALLS, 0);
        playSound(attack == CHARGE ? SoundEvents.RAVAGER_ROAR : SoundEvents.IRON_GOLEM_ATTACK, 1.2F, .5F);
    }
    @Override protected void onAttackEnd(int attack) { chargeVictims.clear(); }

    @Override protected void onAttackTick(int attack, int tick) {
        switch (attack) {
            case SWEEP -> {
                if (tick == SWEEP_IMPACT_TICK) sweep();
            }
            case CHARGE -> {
                if (tick < CHARGE_WINDUP_TICKS && tick % 4 == 0)
                    particles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + .2, getZ(), 6, 1.2, .1, 1.2, .02);
                if (tick >= CHARGE_WINDUP_TICKS && tick <= CHARGE_DASH_END_TICK) dash();
            }
            case LURE -> {
                if (tick == LURE_SPAWN_TICK) spawnLure();
            }
            default -> { }
        }
    }

    private void sweep() {
        double minDot = Math.cos(Math.toRadians(SWEEP_ARC_DEGREES / 2));
        for (var victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SWEEP_REACH, 1, SWEEP_REACH), this::canTarget)) {
            if (!reaches(victim, SWEEP_REACH) || facingDot(victim.position()) < minDot) continue;
            strike(victim, SWEEP_DAMAGE, .9);
        }
        Vec3 front = position().add(forward().scale(SWEEP_REACH * .6));
        particles(ParticleTypes.SWEEP_ATTACK, front.x, getY() + 1.6, front.z, 3, 1.2, .4, 1.2, 0);
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, .5F);
    }
    /** How many steps the dash will hurt: it stops at the first step that does not fit, and that step still hurts. */
    private int chargeSteps() {
        Vec3 step = chargeDirection.scale(CHARGE_SPEED); int steps = CHARGE_DASH_END_TICK - CHARGE_WINDUP_TICKS + 1; for (int i = 1; i < steps; i++) if (!level().noCollision(this, getBoundingBox().move(step.scale(i)))) return i; return steps;
    }
    private void dash() {
        Vec3 step = chargeDirection.scale(CHARGE_SPEED);
        var swept = getBoundingBox().expandTowards(step).inflate(.25, 0, .25);
        for (var victim : level().getEntitiesOfClass(LivingEntity.class, swept, this::canTarget)) {
            if (verticalOverlap(victim) && chargeVictims.add(victim.getUUID())) {
                strike(victim, CHARGE_DAMAGE, 1.1);
                playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.2F, .6F);
            }
        }
        if (!level().noCollision(this, getBoundingBox().move(step))) { cancelAttack(); return; }
        setDeltaMovement(step.x, getDeltaMovement().y, step.z);
        if (getAttackTick() % 3 == 0) particles(ParticleTypes.CLOUD, getX(), getY() + .2, getZ(), 6, .8, .1, .8, .02);
    }
    private void spawnLure() {
        if (!(level() instanceof ServerLevel server) || getLure() != null || !canTarget(attackTarget())) return;
        GrandFisherLureEntity created = ModEntities.GRAND_FISHER_LURE.get().create(server);
        if (created == null) return;
        Vec3 direction = attackTarget().position().subtract(position()).multiply(1, 0, 1);
        direction = direction.lengthSqr() < 1.0E-4 ? forward() : direction.normalize();
        Vec3 at = position().add(direction.scale(LURE_DISTANCE));
        created.moveTo(at.x, getY(), at.z, attackYaw() + 180, 0);
        created.setNoGravity(isNoGravity()); // Test fixtures float; in play the lure settles on the ground.
        var from = getPersistentData();
        if (from.contains(Reference.TAG_QUEST_KEY)) created.getPersistentData().putString(Reference.TAG_QUEST_KEY, from.getString(Reference.TAG_QUEST_KEY));
        if (from.hasUUID(Reference.TAG_QUEST_OWNER)) created.getPersistentData().putUUID(Reference.TAG_QUEST_OWNER, from.getUUID(Reference.TAG_QUEST_OWNER));
        created.bind(this);
        if (server.addFreshEntity(created)) lure = created;
    }

    /** The victim the lure may snap: the quest owner, or the current target of an unbound fixture. */
    public LivingEntity lureVictim() { return currentVictim(); }

    /** Lure snap: damage, slowness and a pull of up to three blocks toward the boss. */
    public void snapOn(LivingEntity victim) {
        if (!strike(victim, LURE_DAMAGE, 0)) return;
        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LURE_SLOW_TICKS, 1));
        Vec3 toBoss = position().subtract(victim.position()).multiply(1, 0, 1);
        double room = toBoss.length() - getBbWidth() / 2 - victim.getBbWidth() / 2 - .4;
        if (room <= 0) return;
        Vec3 direction = toBoss.normalize();
        for (double pull = Math.min(LURE_PULL_BLOCKS, room); pull >= 1; pull -= 1) {
            Vec3 delta = direction.scale(pull);
            if (level().noCollision(victim, victim.getBoundingBox().move(delta))) {
                forceMove(victim, victim.position().add(delta));
                return;
            }
        }
    }

    @Override protected boolean combatTick(LivingEntity target) {
        double distance = flatDistance(target);
        if (distance <= SWEEP_REACH - .5 && beginAttack(SWEEP, target)) return true;
        if (distance >= CHARGE_MIN_RANGE && distance <= CHARGE_MAX_RANGE && beginAttack(CHARGE, target)) return true;
        if (beginAttack(LURE, target)) return true;
        return distance <= SWEEP_REACH - 1.5;
    }
    @Override protected RawAnimation animation(int attack, boolean moving) {
        return switch (attack) {
            case SWEEP -> SWEEP_ANIMATION;
            case CHARGE -> CHARGE_ANIMATION;
            case LURE -> LURE_ANIMATION;
            default -> moving ? WALK_ANIMATION : IDLE_ANIMATION;
        };
    }
    @Override public void die(net.minecraft.world.damagesource.DamageSource source) {
        if (lure != null) lure.discard();
        super.die(source);
    }
    @Override public void remove(RemovalReason reason) {
        if (lure != null && !lure.isRemoved()) lure.discard();
        super.remove(reason);
    }
}
