package com.bleachmod.common;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;

/** What counts as an enemy that fights. */
public final class CombatFoes {
    private CombatFoes() {}

    /**
     * True for hostile creatures, the mod's mission enemies and bosses included. Players, animals, allies, armor stands,
     * training actors and player summons (ice dragons, ash soldiers, owned creatures) are not.
     */
    public static boolean fights(Entity entity) {
        if (!(entity instanceof Enemy) || entity instanceof Animal) return false;
        if (entity instanceof com.bleachmod.entity.IceDragonEntity) return false;
        if (entity.getPersistentData().getBoolean("bleachmod_ash_soldier")) return false;
        return !(entity instanceof OwnableEntity owned && owned.getOwnerUUID() != null);
    }
}
