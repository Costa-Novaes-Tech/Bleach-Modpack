package com.bleachmod.client.impact;

import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import net.minecraft.world.entity.player.Player;

/** Carried by each player's animation stack (see AnimationStackMixin): whose stack it is, and how many ticks the hit pause made it owe. */
public interface AnimationPause {
    void bleachmod$owner(Player player);
    /** Entity id of the player now, -1 without one. Never keep the number: a player gets its real id only after its stack is built. */
    int bleachmod$owner();
    int bleachmod$debt();
    /** Takes one owed tick back between two world ticks, so that catching up is smooth and not one jump per tick. */
    void bleachmod$repay();

    /** Client setup: every stack learns who it belongs to. */
    static void init() { PlayerAnimationAccess.REGISTER_ANIMATION_EVENT.register((player, stack) -> { if (stack instanceof AnimationPause pause) pause.bleachmod$owner(player); }); }
}
