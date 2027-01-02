package com.bleachmod.common.technique;

import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.TechniqueResultS2C;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

/** Why a technique did not happen, told only to its owner. */
public final class TechniqueRefusal {
    private TechniqueRefusal() { }

    public enum Reason {
        ENERGY, COOLDOWN, GUARD, GUARD_BROKEN, DODGING, BUSY, CHARGING, NOT_DRAWN, FORM_LOCKED, NO_TECHNIQUE,
        MASTERY, PURCHASE, ASAUCHI, NO_KIDO, OTHER, ERA;

        public static Reason byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : OTHER;
        }
    }

    /**
     * value: missing energy, cooldown seconds, price, mastery, era or slot number, by reason.
     * For NOT_DRAWN, {@link #BOW} means the Quincy bow.
     */
    public record Refusal(Reason reason, float value) { }
    public static final float BOW = 1;

    public static boolean retryable(Reason reason) {
        return reason == Reason.DODGING || reason == Reason.BUSY;
    }

    /** Key names are keybind components, so each client reads its own binding. */
    public static Component text(Refusal refusal, int slot) {
        String key = "message.bleachmod.refusal." + refusal.reason().name().toLowerCase(Locale.ROOT);
        int value = (int) Math.ceil(refusal.value());
        return switch (refusal.reason()) {
            case ENERGY, COOLDOWN, MASTERY -> Component.translatable(key, value);
            case NO_TECHNIQUE -> Component.translatable(key, value > 0 ? value : slot);
            case ERA -> Component.translatable(key, value, com.bleachmod.common.progression.BankaiEraGate.arcName(value));
            case PURCHASE -> Component.translatable(key, Component.keybind("key.bleachmod.status"), value);
            case GUARD -> Component.translatable(key, Component.keybind("key.bleachmod.guard"));
            case NOT_DRAWN -> refusal.value() == BOW ? Component.translatable(key + "_quincy")
                    : Component.translatable(key, Component.keybind("key.bleachmod.posture"));
            default -> Component.translatable(key);
        };
    }

    public static void send(ServerPlayer player, int slot, Reason reason, float value) {
        NetworkHandler.sendToPlayer(new TechniqueResultS2C(slot, reason, value, null), player);
    }

    /** A message of its own (reason OTHER). */
    public static void send(ServerPlayer player, int slot, Component message) {
        NetworkHandler.sendToPlayer(new TechniqueResultS2C(slot, Reason.OTHER, 0, Component.Serializer.toJson(message)), player);
    }
}
