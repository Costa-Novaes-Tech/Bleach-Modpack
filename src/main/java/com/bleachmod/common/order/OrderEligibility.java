package com.bleachmod.common.order;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerData;

/** Who receives Denreishinki orders, and through which device. */
public final class OrderEligibility {
    public static final String M1_KEY = "shinigami_substitute:1";
    public static final String M4_KEY = "shinigami_substitute:4";
    public static final String LURE_UNLOCK_KEY = "shinigami_substitute:6";

    private OrderEligibility() {}

    public static OrderDeviceStage stage(PlayerData data) {
        if (data == null || !Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())) return OrderDeviceStage.NONE;
        if (isBornShinigami(data)) return OrderDeviceStage.OWN_DEVICE;
        if (data.getOrders().ownDevice) return OrderDeviceStage.OWN_DEVICE;
        if (data.getPlayerQuestData().isCompleted(M1_KEY)) return OrderDeviceStage.RUKIA_RELAY;
        return OrderDeviceStage.NONE;
    }

    /**
     * Born Shinigami (Soul Society origin) get {@link OrderDeviceStage#OWN_DEVICE} from the start. The code has no
     * origin field yet, so this is always false until the character origin lands.
     */
    public static boolean isBornShinigami(PlayerData data) { return false; }
}
