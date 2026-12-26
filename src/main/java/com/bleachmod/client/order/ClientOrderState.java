package com.bleachmod.client.order;

import com.bleachmod.common.network.s2c.LureStateS2C;
import com.bleachmod.common.network.s2c.OrderAlertS2C;
import com.bleachmod.common.order.OrderData;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.util.function.Consumer;

/** Client copy of the player's orders and of the lure event. The HUD slice sets {@link #ALERTS}. */
public final class ClientOrderState {
    /** Listener for one-shot alerts; no-op until the HUD installs its own. */
    public static volatile Consumer<OrderAlertS2C> ALERTS = alert -> { };

    /** Lure event state mirrored from {@link LureStateS2C}. */
    public static final class Lure {
        public boolean active;
        public int kills;
        public int remainingTicks;
        public LureStateS2C.Phase phase = LureStateS2C.Phase.NONE;
    }

    public static final Lure lure = new Lure();

    private static OrderData data = new OrderData();
    private static long lastSyncGameTime = -1L;

    private ClientOrderState() {}

    public static OrderData get() { return data; }

    /** Device stage of the local player (Rukia's relay, own device...), from the synced data. */
    public static com.bleachmod.common.order.OrderDeviceStage stage() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return com.bleachmod.common.order.OrderDeviceStage.NONE;
        return mc.player.getCapability(com.bleachmod.common.data.PlayerCapability.INSTANCE).resolve()
                .map(player -> com.bleachmod.common.order.OrderEligibility.stage(player, data))
                .orElse(com.bleachmod.common.order.OrderDeviceStage.NONE);
    }

    /** Client level gameTime of the last {@link com.bleachmod.common.network.s2c.OrderSyncS2C}, -1 before any. */
    public static long lastSyncGameTime() { return lastSyncGameTime; }

    public static void replace(CompoundTag tag) {
        OrderData fresh = new OrderData();
        fresh.load(tag);
        data = fresh;
        Minecraft mc = Minecraft.getInstance();
        lastSyncGameTime = mc.level == null ? -1L : mc.level.getGameTime();
    }

    public static void applyLure(LureStateS2C msg) {
        lure.active = msg.active();
        lure.kills = msg.kills();
        lure.remainingTicks = msg.remainingTicks();
        lure.phase = msg.phase();
    }

    public static void clear() {
        data = new OrderData();
        lastSyncGameTime = -1L;
        applyLure(new LureStateS2C(false, 0, 0, LureStateS2C.Phase.NONE));
    }
}
