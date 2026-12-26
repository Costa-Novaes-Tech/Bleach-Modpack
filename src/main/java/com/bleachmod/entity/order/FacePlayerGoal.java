package com.bleachmod.entity.order;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/** Stands still and turns head and body to the nearest player. */
final class FacePlayerGoal extends Goal {
    private final Mob mob;
    private final double range;
    private Player player;

    FacePlayerGoal(Mob mob, double range) {
        this.mob = mob;
        this.range = range;
        setFlags(EnumSet.of(Flag.LOOK, Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        player = mob.level().getNearestPlayer(mob, range);
        return player != null;
    }

    @Override public boolean canContinueToUse() { return player.isAlive() && mob.distanceToSqr(player) <= range * range; }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void tick() {
        mob.getLookControl().setLookAt(player, 20, 30);
        mob.setYRot(mob.getYHeadRot());
        mob.setYBodyRot(mob.getYHeadRot());
    }
}
