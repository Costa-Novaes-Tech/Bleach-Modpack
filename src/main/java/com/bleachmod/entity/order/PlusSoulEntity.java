package com.bleachmod.entity.order;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Optional;
import java.util.UUID;

/** A Plus (wandering soul) of a rescue order: passive, persistent and unharmed by players. */
public class PlusSoulEntity extends PathfinderMob implements GeoEntity {
    public static final int ASCEND_TICKS = 40;
    /** Length of the chain decay animation, played over the last ticks of the chain. */
    private static final int DECAY_TICKS = 60;
    private static final EntityDataAccessor<Optional<UUID>> ORDER =
            SynchedEntityData.defineId(PlusSoulEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Float> CHAIN =
            SynchedEntityData.defineId(PlusSoulEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DECAYING =
            SynchedEntityData.defineId(PlusSoulEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ASCENDING =
            SynchedEntityData.defineId(PlusSoulEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.plus_soul.idle");
    private static final RawAnimation DECAY = RawAnimation.begin().thenPlayAndHold("animation.plus_soul.chain_decay");
    private static final RawAnimation ASCEND = RawAnimation.begin().thenPlayAndHold("animation.plus_soul.ascend");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int ascendTicks;

    public PlusSoulEntity(EntityType<? extends PlusSoulEntity> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0D).add(Attributes.MOVEMENT_SPEED, 0.2D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ORDER, Optional.empty());
        entityData.define(CHAIN, 1F);
        entityData.define(DECAYING, false);
        entityData.define(ASCENDING, false);
    }

    public Optional<UUID> orderId() { return entityData.get(ORDER); }

    public void setOrderId(UUID id) { entityData.set(ORDER, Optional.of(id)); }

    /** Share of the Chain of Fate still left, 0..1. */
    public float chain() { return entityData.get(CHAIN); }

    public void setChain(int ticksLeft, int total) {
        entityData.set(CHAIN, Math.max(0F, Math.min(1F, ticksLeft / (float) total)));
        entityData.set(DECAYING, ticksLeft <= DECAY_TICKS);
    }

    public boolean isAscending() { return entityData.get(ASCENDING); }

    /** The Konso went through: the soul rises and leaves on its own. */
    public void ascend() {
        entityData.set(ASCENDING, true);
        setNoAi(true);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAscending() && ++ascendTicks >= ASCEND_TICKS) discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    /** A blade held on the soul starts the Konso, not the item's own use. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return player.getMainHandItem().getItem() instanceof com.bleachmod.common.item.ZanpakutoItem
                ? InteractionResult.CONSUME : super.mobInteract(player, hand);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        orderId().ifPresent(id -> tag.putUUID("OrderId", id));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("OrderId")) setOrderId(tag.getUUID("OrderId"));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) { return false; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "soul", 4, state -> state.setAndContinue(
                isAscending() ? ASCEND : entityData.get(DECAYING) ? DECAY : IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
