package com.bleachmod.entity;

import com.bleachmod.common.network.s2c.AreaWarningS2C;
import com.bleachmod.common.visual.WarningArea;
import com.bleachmod.init.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animation.RawAnimation;

/**
 * Renji at Karakura: a sealed phase (combo, Shunpo) and a Shikai phase (whip, sweep) after a short release.
 * Higa Zekko is intentionally excluded. Numbers are provisional early-campaign tuning at Normal difficulty.
 */
public final class StoryRenjiEntity extends StoryBossEntity {
    public static final String RELEASE_MESSAGE = "message.bleachmod.story.renji_release";
    public static final int COMBO = 1, SHUNPO = 2, WHIP = 3, SWEEP = 4;
    public static final int COMBO_FIRST_HIT_TICK = 8, COMBO_SECOND_HIT_TICK = 16, COMBO_TOTAL_TICKS = 28, COMBO_COOLDOWN = 24;
    public static final double COMBO_REACH = 3.0;
    public static final float COMBO_DAMAGE = 5;
    public static final int SHUNPO_TELEPORT_TICK = 6, SHUNPO_TOTAL_TICKS = 10, SHUNPO_COOLDOWN = 100;
    public static final double SHUNPO_MIN_DISTANCE = 6, SHUNPO_ARRIVAL_DISTANCE = 2;
    public static final int RELEASE_TICKS = 30;
    public static final float RELEASE_HEALTH_FRACTION = .6F;
    public static final int WHIP_IMPACT_TICK = 16, WHIP_TOTAL_TICKS = 36, WHIP_COOLDOWN = 50;
    public static final double WHIP_REACH = 9, WHIP_WIDTH = 1.2;
    public static final float WHIP_DAMAGE = 8;
    public static final int SWEEP_IMPACT_TICK = 22, SWEEP_TOTAL_TICKS = 40, SWEEP_COOLDOWN = 120;
    public static final double SWEEP_RADIUS = 6, SWEEP_ARC_DEGREES = 180;
    public static final float SWEEP_DAMAGE = 7;
    private int releaseTicks;

    public StoryRenjiEntity(EntityType<? extends StoryRenjiEntity> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED);
        if (!level.isClientSide) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.ASAUCHI.get()));
            setDropChance(EquipmentSlot.MAINHAND, 0F);
        }
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 380).add(Attributes.ATTACK_DAMAGE, COMBO_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, .30).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, .4);
    }
    public static float maxSingleHitDamage() { return Math.max(COMBO_DAMAGE, Math.max(WHIP_DAMAGE, SWEEP_DAMAGE)); }

    public boolean isReleasing() { return releaseTicks > 0; }
    @Override protected int maxPhase() { return 2; }
    @Override public boolean retreatsOnDefeat() { return true; }
    @Override protected boolean isBusy() { return releaseTicks > 0; }

    @Override protected void tickBoss() {
        if (releaseTicks > 0) {
            if (--releaseTicks == 0) setPhase(2);
            else if (releaseTicks % 6 == 0) particles(ParticleTypes.FLAME, getX(), getY() + 1, getZ(), 8, .5, .8, .5, .03);
            return;
        }
        if (getPhase() == 1 && getHealth() <= getMaxHealth() * RELEASE_HEALTH_FRACTION) {
            cancelAttack();
            getNavigation().stop();
            releaseTicks = RELEASE_TICKS;
            var victim = currentVictim();
            if (victim instanceof ServerPlayer player) player.displayClientMessage(Component.translatable(RELEASE_MESSAGE), false);
            playSound(SoundEvents.BLAZE_SHOOT, 1.5F, .6F);
        }
    }

    @Override protected int maxCooldown(int attack) {
        return switch (attack) { case COMBO -> COMBO_COOLDOWN; case SHUNPO -> SHUNPO_COOLDOWN; case WHIP -> WHIP_COOLDOWN; case SWEEP -> SWEEP_COOLDOWN; default -> 0; };
    }
    @Override protected int totalTicks(int attack) {
        return switch (attack) { case COMBO -> COMBO_TOTAL_TICKS; case SHUNPO -> SHUNPO_TOTAL_TICKS; case WHIP -> WHIP_TOTAL_TICKS; default -> SWEEP_TOTAL_TICKS; };
    }
    @Override protected int windupTicks(int attack) {
        return switch (attack) { case COMBO -> COMBO_FIRST_HIT_TICK; case SHUNPO -> SHUNPO_TELEPORT_TICK; case WHIP -> WHIP_IMPACT_TICK; case SWEEP -> SWEEP_IMPACT_TICK; default -> 0; };
    }
    @Override protected boolean canBegin(int attack, LivingEntity target) {
        double distance = flatDistance(target);
        return switch (attack) {
            case COMBO -> getPhase() == 1 && distance <= COMBO_REACH && hasLineOfSight(target);
            case SHUNPO -> getPhase() == 1 && distance > SHUNPO_MIN_DISTANCE;
            case WHIP -> getPhase() == 2 && distance <= WHIP_REACH && hasLineOfSight(target);
            case SWEEP -> getPhase() == 2 && distance <= SWEEP_RADIUS;
            default -> false;
        };
    }

    @Override protected void onAttackStart(int attack, LivingEntity target) {
        if (attack == WHIP) warn(WarningArea.capsule(WHIP_REACH, WHIP_WIDTH + WarningArea.PLAYER, attackYaw()).between(-2.3, getBbHeight()), position(), WHIP_IMPACT_TICK, WHIP_IMPACT_TICK, 1.2F, WarningArea.BODY);
        if (attack == SWEEP) warn(WarningArea.arc(SWEEP_RADIUS, SWEEP_ARC_DEGREES, attackYaw()).between(-2.3, getBbHeight()), position(), SWEEP_IMPACT_TICK, SWEEP_IMPACT_TICK, getEyeHeight(), 1.62F);
    }

    @Override protected void onAttackTick(int attack, int tick) {
        switch (attack) {
            case COMBO -> {
                if (tick == COMBO_FIRST_HIT_TICK || tick == COMBO_SECOND_HIT_TICK) comboHit();
            }
            case SHUNPO -> {
                if (tick == SHUNPO_TELEPORT_TICK) shunpo();
            }
            case WHIP -> {
                if (tick < WHIP_IMPACT_TICK && tick % 4 == 0) particles(ParticleTypes.CRIT, getX(), getY() + 1.4, getZ(), 4, .4, .4, .4, .02);
                if (tick == WHIP_IMPACT_TICK) whip();
            }
            case SWEEP -> {
                if (tick == SWEEP_IMPACT_TICK) sweep();
            }
            default -> { }
        }
    }

    private void comboHit() {
        var target = attackTarget();
        // The second hit lands inside the first one's invulnerability window, so it ignores it.
        if (reaches(target, COMBO_REACH) && facingDot(target.position()) >= .25)
            strike(target, COMBO_DAMAGE, .35, true);
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, .9F, .8F);
    }

    private void shunpo() {
        var target = attackTarget();
        Vec3 away = position().subtract(target.position()).multiply(1, 0, 1);
        double base = away.lengthSqr() < 1.0E-4 ? 0 : Math.atan2(away.z, away.x);
        double[] offsets = {0, .6, -.6, 1.2, -1.2, 1.9, -1.9, Math.PI};
        for (double offset : offsets) {
            Vec3 spot = target.position().add(Math.cos(base + offset) * SHUNPO_ARRIVAL_DISTANCE, 0, Math.sin(base + offset) * SHUNPO_ARRIVAL_DISTANCE);
            AABB box = getBoundingBox().move(spot.subtract(position()));
            if (!level().noCollision(this, box) || level().containsAnyLiquid(box)
                    || !isNoGravity() && level().noCollision(this, box.expandTowards(0, -4, 0))) continue;
            particles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 12, .3, .6, .3, .05);
            moveTo(spot.x, spot.y, spot.z, getYRot(), getXRot());
            setDeltaMovement(Vec3.ZERO);
            faceToward(target.position());
            particles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 12, .3, .6, .3, .05);
            playSound(SoundEvents.ENDERMAN_TELEPORT, 1F, 1.5F);
            return;
        }
    }

    private void whip() {
        Vec3 start = position().add(0, 1.2, 0), end = start.add(forward().scale(WHIP_REACH));
        for (var victim : level().getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(WHIP_WIDTH + 1, 2, WHIP_WIDTH + 1), this::canTarget)) {
            Vec3 center = victim.position().add(0, victim.getBbHeight() / 2, 0);
            double flat = StoryMenosEntity.distanceToSegment(new Vec3(center.x, start.y, center.z), start, end);
            if (flat > WHIP_WIDTH / 2 + victim.getBbWidth() / 2 || !verticalOverlap(victim) || blocked(start, center)) continue;
            strike(victim, WHIP_DAMAGE, .7);
        }
        for (double d = 1; d <= WHIP_REACH; d += .75) {
            Vec3 at = start.add(forward().scale(d));
            particles(ParticleTypes.CRIT, at.x, at.y, at.z, 2, .1, .1, .1, .05);
            particles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.2F, .7F);
    }

    private void sweep() {
        double minDot = Math.cos(Math.toRadians(SWEEP_ARC_DEGREES / 2));
        for (var victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SWEEP_RADIUS, 1, SWEEP_RADIUS), this::canTarget)) {
            if (!reaches(victim, SWEEP_RADIUS) || facingDot(victim.position()) < minDot - 1.0E-6) continue;
            strike(victim, SWEEP_DAMAGE, .9);
        }
        ring(ParticleTypes.SWEEP_ATTACK, position(), SWEEP_RADIUS * .8, 10);
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, .6F);
    }

    @Override protected boolean combatTick(LivingEntity target) {
        double distance = flatDistance(target);
        if (getPhase() == 1) {
            if (distance > SHUNPO_MIN_DISTANCE && beginAttack(SHUNPO, target)) return true;
            if (distance <= COMBO_REACH && beginAttack(COMBO, target)) return true;
            return distance <= COMBO_REACH - .5;
        }
        if (distance <= SWEEP_RADIUS - 1 && beginAttack(SWEEP, target)) return true;
        if (distance > 2 && beginAttack(WHIP, target)) return true;
        return distance <= 3;
    }
    @Override protected RawAnimation animation(int attack, boolean moving) { return null; }
    // The provisional humanoid renderer is not GeckoLib driven; no controller is needed.
    @Override public void registerControllers(software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar controllers) { }
}
