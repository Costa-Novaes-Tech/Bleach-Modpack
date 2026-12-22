package com.bleachmod.entity.order;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** The Shinigami who arrives before the player in an already-resolved order: passive, persistent and unharmed. */
public class OrderShinigamiEntity extends PathfinderMob {
    public OrderShinigamiEntity(EntityType<? extends OrderShinigamiEntity> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setPersistenceRequired();
    }

    private int leaveTicks = -1;

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0D).add(Attributes.MOVEMENT_SPEED, 0.2D);
    }

    public boolean isLeaving() { return leaveTicks >= 0; }

    /** Stays for {@code ticks} more, then fades into soul light. */
    public void leave(int ticks) { leaveTicks = Math.max(1, ticks); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof net.minecraft.server.level.ServerLevel server) || leaveTicks < 0) return;
        if (leaveTicks <= 30 && leaveTicks % 3 == 0) {
            server.sendParticles(com.bleachmod.init.ModParticles.SOUL_LIGHT.get(), getX(), getY() + 1, getZ(), 6, .3, .7, .3, .01);
        }
        if (--leaveTicks <= 0) discard();
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) { return false; }
}
