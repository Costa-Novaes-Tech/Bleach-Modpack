package com.bleachmod.common.progression;

import com.bleachmod.common.CombatBalance;
import com.bleachmod.common.StaminaPolicy;
import com.bleachmod.common.data.AttributeData;
import com.bleachmod.common.data.PlayerData;
import net.minecraft.network.chat.Component;

/** What going from one level of an attribute to another changes, in the numbers the game really uses. */
public final class AttributeEffects {
    private AttributeEffects() {}

    public static Component describe(String id, int from, int to) {
        String key = "screen.bleachmod.character.effect." + id;
        int levels = to - from;
        return switch (id) {
            case AttributeData.ZANJUTSU, AttributeData.HAKUDA, AttributeData.KIDOU ->
                    Component.translatable(key, Math.round(levels * CombatBalance.DAMAGE_PER_RANK * 100));
            case AttributeData.VITALITY -> Component.translatable(key, Math.round(levels * CombatBalance.HEALTH_PER_VITALITY_RANK));
            case AttributeData.RESERVE -> Component.translatable(key, levels * PlayerData.REIATSU_PER_RESERVE);
            case AttributeData.RESISTANCE -> Component.translatable(key, Math.round(CombatBalance.incomingPhysicalDamage(100, from)),
                    Math.round(CombatBalance.incomingPhysicalDamage(100, to)), Math.round(StaminaPolicy.maximum(to)) - Math.round(StaminaPolicy.maximum(from)));
            case AttributeData.CONTROL -> Component.translatable(key,
                    Math.round(CombatBalance.formDrain(100, from)), Math.round(CombatBalance.formDrain(100, to)));
            default -> Component.empty();
        };
    }
}
