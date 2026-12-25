package com.bleachmod.entity;

import com.bleachmod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The spirit of a Zanpakuto: the armored samurai of Senbonzakura or the doll of Benihime, one entity type each.
 * So far only a body with stances: it does not fight, cannot be hurt, never spawns by itself and is never written into a chunk.
 * The server owns the stance and the world time it began at, so whoever arrives in the middle sees the same moment.
 */
public final class ZanpakutoSpiritEntity extends PathfinderMob {
    /** {@code ticks}: how long it lasts, 0 for as long as it is wanted. {@code next}: the stance that follows it. */
    public enum Stance {
        IDLE(0), GUARD(0), WALK(0), ATTACK(28), NAME(60), /** She waits behind a cloth; her hand takes its edge and pulls it aside. */ REACH(47);
        public final int ticks;
        Stance(int ticks) { this.ticks = ticks; }
        public Stance next() { return this == ATTACK ? GUARD : this == NAME || this == REACH ? IDLE : this; }
        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
        public static Stance byId(String id) { for (var s : values()) if (s.id().equals(id)) return s; return null; }
    }
    private static final EntityDataAccessor<Byte> STANCE = SynchedEntityData.defineId(ZanpakutoSpiritEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> SINCE = SynchedEntityData.defineId(ZanpakutoSpiritEntity.class, EntityDataSerializers.LONG);
    private static final String TAG_STANCE = "SpiritStance", TAG_ELAPSED = "SpiritStanceTicks";
    /** The preview walk: slow, along a stretch of so many blocks to each side, turning as somebody who walks. */
    public static final double PACE_SAMURAI = .072, PACE_DOLL = .062, STRETCH = 5;
    private static final float TURN = 6;
    private double homeX, homeZ; private float homeYaw; private boolean back, walking;

    public ZanpakutoSpiritEntity(EntityType<? extends ZanpakutoSpiritEntity> type, Level level) { super(type, level); xpReward = 0; setPersistenceRequired(); setMaxUpStep(1); }
    public static AttributeSupplier.Builder createAttributes() { return createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, .2).add(Attributes.KNOCKBACK_RESISTANCE, 1); }
    /** True for the doll, false for the samurai. */
    public boolean isBenihime() { return getType() == ModEntities.SPIRIT_BENIHIME.get(); }

    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(STANCE, (byte) 0); entityData.define(SINCE, 0L); }
    public Stance getStance() { return Stance.values()[Mth.clamp(entityData.get(STANCE), 0, Stance.values().length - 1)]; }
    /** World time at which the stance began. */
    public long getStanceSince() { return entityData.get(SINCE); }
    public void setStance(Stance stance) { begin(stance, 0); }
    private void begin(Stance stance, long elapsed) { entityData.set(STANCE, (byte) stance.ordinal()); entityData.set(SINCE, level().getGameTime() - elapsed); walking = false; if (stance != Stance.WALK) getNavigation().stop(); }

    @Override protected void customServerAiStep() {
        var stance = getStance(); long t = level().getGameTime() - getStanceSince();
        if (stance.ticks > 0 && t >= stance.ticks) { setStance(stance.next()); return; }
        if (stance == Stance.WALK) stroll();
    }
    /** Back and forth on a line, with round turns. */
    private void stroll() {
        if (!walking) { walking = true; back = false; homeX = getX(); homeZ = getZ(); homeYaw = getYRot(); }
        double dx = -Mth.sin(homeYaw * Mth.DEG_TO_RAD), dz = Mth.cos(homeYaw * Mth.DEG_TO_RAD), along = (getX() - homeX) * dx + (getZ() - homeZ) * dz, off = (getX() - homeX) * dz - (getZ() - homeZ) * dx;
        if (along > STRETCH) back = true; if (along < 0) back = false;
        // Aims at a point of the line a little ahead, so that it comes back to it after each turn.
        double way = back ? -1 : 1; float wish = (float) (Mth.atan2(way * dz + off * dx * .5, way * dx - off * dz * .5) * Mth.RAD_TO_DEG) - 90;
        float yaw = getYRot() + Mth.clamp(Mth.wrapDegrees(wish - getYRot()), -TURN, TURN); setYRot(yaw); yBodyRot = yHeadRot = yaw;
        double pace = isBenihime() ? PACE_DOLL : PACE_SAMURAI; setDeltaMovement(-Mth.sin(yaw * Mth.DEG_TO_RAD) * pace, getDeltaMovement().y, Mth.cos(yaw * Mth.DEG_TO_RAD) * pace); hasImpulse = true;
    }

    /** Only what removes anything (the command to kill, the void) gets through. */
    @Override public boolean isInvulnerableTo(DamageSource source) { return isRemoved() || !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY); }
    @Override public boolean canAttack(LivingEntity target) { return false; }
    @Override public boolean doHurtTarget(Entity target) { return false; }
    @Override public boolean canBeSeenAsEnemy() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) { }
    @Override public boolean canBeLeashed(Player player) { return false; }
    @Override protected boolean canRide(Entity vehicle) { return false; }
    @Override public boolean canChangeDimensions() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean isPersistenceRequired() { return true; }
    @Override public boolean canPickUpLoot() { return false; }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return null; }
    @Override protected SoundEvent getDeathSound() { return null; }

    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putString(TAG_STANCE, getStance().id()); tag.putLong(TAG_ELAPSED, level().getGameTime() - getStanceSince()); }
    @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); var stance = Stance.byId(tag.getString(TAG_STANCE)); begin(stance == null ? Stance.IDLE : stance, Math.max(0, tag.getLong(TAG_ELAPSED))); }
}
