package com.bleachmod.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

/**
 * The human bait Grand Fisher dangles. It never attacks and is never saved: if the owner stays close it snaps at
 * {@link #SNAP_AGE}; if the owner strikes it first the boss is stunned. Anyone else, and the environment, cannot hurt it.
 */
public final class GrandFisherLureEntity extends Mob {
    public static final int SNAP_AGE = 40;
    public static final double SNAP_RADIUS = 4;
    private static final int FAILSAFE_AGE = 400;
    private StoryGrandFisherEntity boss;
    private int age;

    public GrandFisherLureEntity(EntityType<? extends GrandFisherLureEntity> type, Level level) {
        super(type, level);
        xpReward = 0;
        setNoAi(true);
        setPersistenceRequired();
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0);
    }
    public void bind(StoryGrandFisherEntity owner) { boss = owner; }
    public int getLureAge() { return age; }

    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeLeashed(Player player) { return false; }
    @Override public boolean isInvulnerableTo(DamageSource source) { return false; }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || boss == null || !(source.getEntity() instanceof Player player) || !boss.canTarget(player)) return false;
        var stunned = boss;
        discard();
        stunned.stun();
        return true;
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (boss == null || boss.isRemoved() || !boss.isAlive() || ++age > FAILSAFE_AGE) { discard(); return; }
        if (age % 4 == 0 && level() instanceof ServerLevel server)
            server.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1, getZ(), 2, .3, .5, .3, .01);
        if (age < SNAP_AGE) return;
        LivingEntity victim = boss.lureVictim();
        var owner = boss;
        discard();
        if (victim != null && Math.hypot(victim.getX() - getX(), victim.getZ() - getZ()) <= SNAP_RADIUS
                && Math.abs(victim.getY() - getY()) <= 3) owner.snapOn(victim);
    }
}
