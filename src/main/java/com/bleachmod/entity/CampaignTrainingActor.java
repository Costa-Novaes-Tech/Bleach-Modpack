package com.bleachmod.entity;

import com.bleachmod.Reference;
import com.bleachmod.registry.ModEntities;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;

/** Personal, bounded exercise actor. The persistent service NPC remains separate. */
public final class CampaignTrainingActor extends PathfinderMob {
    public CampaignTrainingActor(EntityType<? extends CampaignTrainingActor> type, Level level) { super(type, level); }

    public boolean isUruru() { return getType() == ModEntities.TRAINING_URURU.get(); }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.3D).add(Attributes.ATTACK_DAMAGE).add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1D, true));
    }

    @Override public boolean isInvulnerableTo(DamageSource source) {
        var tag = getPersistentData();
        return isUruru() || source.getEntity() == null || !tag.hasUUID(Reference.TAG_QUEST_OWNER)
                || !tag.getUUID(Reference.TAG_QUEST_OWNER).equals(source.getEntity().getUUID()) || super.isInvulnerableTo(source);
    }
}
