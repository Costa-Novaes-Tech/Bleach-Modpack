package com.bleachmod.client.impact;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.common.network.s2c.ImpactS2C;
import com.bleachmod.common.visual.HitPause;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Hit pause of the local player (IF-6): only who hit and who was hit see it. It holds poses and the effect of the blow;
 * camera, movement, input, sound and server never wait.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ImpactClock {
    private static int attacker = -1, target = -1; private static long start = Long.MIN_VALUE / 2; private static double hold;
    private ImpactClock() { }

    public static void accept(ImpactS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null || !VisualComfort.hitPause()) return;
        int self = mc.player.getId(); long now = mc.level.getGameTime();
        if (self != m.attacker() && self != m.target() || now - start < HitPause.MIN_GAP) return;
        attacker = m.attacker(); target = m.target(); start = now; hold = m.weight() == ImpactS2C.HEAVY ? HitPause.HEAVY : HitPause.LIGHT;
    }
    /** Ticks the presentation of this entity is behind real time: subtract from its animation age. 0 when it is not paused. */
    public static float lag(int entity, float partial) {
        var level = Minecraft.getInstance().level; if (level == null || entity != attacker && entity != target) return 0;
        double since = level.getGameTime() - start + partial; return (float) (since - HitPause.warp(since, hold));
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { attacker = target = -1; start = Long.MIN_VALUE / 2; }
}
