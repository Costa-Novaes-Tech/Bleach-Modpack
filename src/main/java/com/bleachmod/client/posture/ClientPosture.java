package com.bleachmod.client.posture;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.posture.CombatPosture;
import com.bleachmod.common.posture.PostureService;
import com.bleachmod.common.technique.TechniqueRefusal;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/** Local posture and last refusal, read by input, HUD and pose. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ClientPosture {
    /** Ticks a posture must hold before it shows, so scrolling past the sword does not flash. */
    public static final int GRACE_TICKS = 4;

    public record LastRefusal(int slot, TechniqueRefusal.Reason reason, float value, Component text, long timeMs) { }

    private static CombatPosture current = CombatPosture.NONE, candidate = CombatPosture.NONE;
    private static int held;
    private static long changedAt;
    private static LastRefusal lastRefusal;

    private ClientPosture() { }

    public static CombatPosture current() { return current; }

    /** Without the grace period. */
    public static CombatPosture raw() {
        var player = Minecraft.getInstance().player;
        if (player == null) return CombatPosture.NONE;
        return PlayerCapability.get(player).map(data -> PostureService.of(player, data)).orElse(CombatPosture.NONE);
    }

    public static void tick() {
        CombatPosture raw = raw();
        held = raw == candidate ? Math.min(GRACE_TICKS, held + 1) : 1;
        candidate = raw;
        if (raw == current || current == CombatPosture.NONE && held < GRACE_TICKS) return;
        current = raw;
        changedAt = System.currentTimeMillis();
    }

    /** System.currentTimeMillis() of the last change of current(). */
    public static long changedAt() { return changedAt; }

    public static void onRefusal(int slot, TechniqueRefusal.Reason reason, float value, Component text) {
        lastRefusal = new LastRefusal(slot, reason, value, text, System.currentTimeMillis());
    }

    @Nullable
    public static LastRefusal lastRefusal() { return lastRefusal; }

    public static void clear() {
        current = candidate = CombatPosture.NONE;
        held = 0;
        changedAt = 0;
        lastRefusal = null;
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) tick();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { clear(); }
}
