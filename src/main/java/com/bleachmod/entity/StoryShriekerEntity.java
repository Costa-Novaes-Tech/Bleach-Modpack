package com.bleachmod.entity;

import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animation.RawAnimation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Chad's Shrieker: claw, leech bombs and a shriek. Numbers are provisional early-campaign tuning at Normal difficulty. */
public final class StoryShriekerEntity extends StoryBossEntity {
    public static final int CLAW = 1, LEECH_BOMBS = 2, SHRIEK = 3;
    public static final int CLAW_IMPACT_TICK = 10, CLAW_TOTAL_TICKS = 20, CLAW_COOLDOWN = 30;
    public static final double CLAW_REACH = 2.5;
    public static final float CLAW_DAMAGE = 6;
    public static final double BOMB_RANGE = 12, BOMB_RADIUS = 2.0, BOMB_SCATTER = 2.5;
    public static final int BOMB_COUNT = 3, BOMB_LOCK_TICK = 16, BOMB_DETONATE_TICK = 46, BOMB_TOTAL_TICKS = 60, BOMB_COOLDOWN = 120;
    public static final float BOMB_DAMAGE = 5;
    public static final int SHRIEK_IMPACT_TICK = 20, SHRIEK_TOTAL_TICKS = 32, SHRIEK_SLOW_TICKS = 40, SHRIEK_COOLDOWN = 160;
    public static final double SHRIEK_RADIUS = 5;
    public static final float SHRIEK_DAMAGE = 3;
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.hollow.flying.idle");
    private static final RawAnimation WALK_ANIMATION = RawAnimation.begin().thenLoop("animation.hollow.flying.walk");
    private static final RawAnimation ATTACK_ANIMATION = RawAnimation.begin().thenPlay("animation.hollow.flying.attack");
    private final List<Vec3> bombs = new ArrayList<>();
    private final Set<UUID> bombVictims = new HashSet<>();

    public StoryShriekerEntity(EntityType<? extends StoryShriekerEntity> type, Level level) {
        super(type, level, BossEvent.BossBarColor.WHITE);
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.ATTACK_DAMAGE, CLAW_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, .26).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, .3);
    }
    public static float maxSingleHitDamage() { return Math.max(CLAW_DAMAGE, Math.max(BOMB_DAMAGE, SHRIEK_DAMAGE)); }

    @Override public boolean retreatsOnDefeat() { return false; }
    @Override protected int maxCooldown(int attack) {
        return switch (attack) { case CLAW -> CLAW_COOLDOWN; case LEECH_BOMBS -> BOMB_COOLDOWN; case SHRIEK -> SHRIEK_COOLDOWN; default -> 0; };
    }
    @Override protected int totalTicks(int attack) {
        return switch (attack) { case CLAW -> CLAW_TOTAL_TICKS; case LEECH_BOMBS -> BOMB_TOTAL_TICKS; default -> SHRIEK_TOTAL_TICKS; };
    }
    @Override protected int windupTicks(int attack) {
        return switch (attack) { case CLAW -> CLAW_IMPACT_TICK; case LEECH_BOMBS -> BOMB_DETONATE_TICK; case SHRIEK -> SHRIEK_IMPACT_TICK; default -> 0; };
    }
    @Override protected boolean canBegin(int attack, LivingEntity target) {
        return switch (attack) {
            case CLAW -> flatDistance(target) <= CLAW_REACH && hasLineOfSight(target);
            case LEECH_BOMBS -> flatDistance(target) <= BOMB_RANGE && hasLineOfSight(target);
            case SHRIEK -> flatDistance(target) <= SHRIEK_RADIUS;
            default -> false;
        };
    }
    @Override protected void onAttackStart(int attack, LivingEntity target) {
        bombs.clear(); bombVictims.clear();
        playSound(attack == SHRIEK ? SoundEvents.PHANTOM_AMBIENT : SoundEvents.SPIDER_AMBIENT, 1F, .55F);
    }
    @Override protected void onAttackEnd(int attack) { bombs.clear(); bombVictims.clear(); }

    @Override protected void onAttackTick(int attack, int tick) {
        switch (attack) {
            case CLAW -> {
                if (tick == CLAW_IMPACT_TICK && reaches(attackTarget(), CLAW_REACH) && facingDot(attackTarget().position()) >= .25) {
                    strike(attackTarget(), CLAW_DAMAGE, .4);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, .9F, .6F);
                }
            }
            case LEECH_BOMBS -> {
                if (tick == BOMB_LOCK_TICK) lockBombs();
                if (tick > BOMB_LOCK_TICK && tick < BOMB_DETONATE_TICK && tick % 4 == 0)
                    for (Vec3 point : bombs) {
                        ring(ParticleTypes.CRIT, point, BOMB_RADIUS, 14);
                        particles(ParticleTypes.SOUL, point.x, point.y + .3, point.z, 2, .2, .1, .2, .01);
                    }
                if (tick == BOMB_DETONATE_TICK) detonate();
            }
            case SHRIEK -> {
                if (tick < SHRIEK_IMPACT_TICK && tick % 5 == 0) ring(ParticleTypes.CLOUD, position(), SHRIEK_RADIUS * tick / SHRIEK_IMPACT_TICK, 16);
                if (tick == SHRIEK_IMPACT_TICK) shriek();
            }
            default -> { }
        }
    }

    private void lockBombs() {
        bombs.clear(); bombVictims.clear();
        Vec3 base = attackTarget().position();
        bombs.add(base); // The first point is always where the target stands when the bombs lock.
        for (int i = 1; i < BOMB_COUNT; i++) {
            double angle = random.nextDouble() * Math.PI * 2, radius = Math.sqrt(random.nextDouble()) * BOMB_SCATTER;
            bombs.add(base.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius));
        }
    }
    private void detonate() {
        for (Vec3 point : bombs) {
            var area = new AABB(point.x - BOMB_RADIUS, point.y - 1.5, point.z - BOMB_RADIUS, point.x + BOMB_RADIUS, point.y + 2.5, point.z + BOMB_RADIUS);
            for (var victim : level().getEntitiesOfClass(LivingEntity.class, area, this::canTarget)) {
                if (Math.hypot(victim.getX() - point.x, victim.getZ() - point.z) > BOMB_RADIUS || bombVictims.contains(victim.getUUID())
                        || blocked(point.add(0, .5, 0), victim.position().add(0, victim.getBbHeight() / 2, 0))) continue;
                bombVictims.add(victim.getUUID());
                strike(victim, BOMB_DAMAGE, 0);
            }
            if (level() instanceof net.minecraft.server.level.ServerLevel server) com.bleachmod.common.visual.GroundBurst.raise(server, point, .7, 26);
        }
        playSound(SoundEvents.GENERIC_EXPLODE, 1F, 1.2F);
    }
    private void shriek() {
        for (var victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SHRIEK_RADIUS, 2, SHRIEK_RADIUS), this::canTarget)) {
            if (flatDistance(victim) > SHRIEK_RADIUS || !verticalOverlap(victim) || !hasLineOfSight(victim)) continue;
            if (strike(victim, SHRIEK_DAMAGE, .9)) victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SHRIEK_SLOW_TICKS, 0));
        }
        particles(ParticleTypes.SONIC_BOOM, getX(), getY() + getBbHeight() * .6, getZ(), 1, 0, 0, 0, 0);
        playSound(SoundEvents.WARDEN_SONIC_BOOM, .8F, 1.4F);
    }

    @Override protected boolean combatTick(LivingEntity target) {
        double distance = flatDistance(target);
        if (distance <= CLAW_REACH && beginAttack(CLAW, target)) return true;
        if (distance <= SHRIEK_RADIUS && beginAttack(SHRIEK, target)) return true;
        if (distance > CLAW_REACH && distance <= BOMB_RANGE && beginAttack(LEECH_BOMBS, target)) return true;
        return distance <= CLAW_REACH - .3;
    }
    @Override protected RawAnimation animation(int attack, boolean moving) {
        return attack != IDLE ? ATTACK_ANIMATION : moving ? WALK_ANIMATION : IDLE_ANIMATION;
    }
}
