package com.bleachmod.common.progression;

import com.bleachmod.common.CombatBalance;
import com.bleachmod.common.StaminaPolicy;
import com.bleachmod.common.data.AttributeData;
import com.bleachmod.common.data.PlayerData;
import net.minecraft.network.chat.Component;

/** What going from some points of an attribute to another changes, in the numbers the game really uses. */
public final class AttributeEffects {
    private AttributeEffects() {}

    public static Component describe(String id, int from, int to) {
        String key = "screen.bleachmod.character.effect." + id;
        return switch (id) {
            case AttributeData.ZANJUTSU, AttributeData.HAKUDA, AttributeData.KIDOU ->
                    Component.translatable(key, gain((CombatBalance.growth(to) - CombatBalance.growth(from)) * 100.0));
            case AttributeData.VITALITY -> Component.translatable(key, gain(CombatBalance.vitalityHealth(to) - CombatBalance.vitalityHealth(from)));
            case AttributeData.RESERVE -> Component.translatable(key, gain(CombatBalance.level(to - from) * PlayerData.REIATSU_PER_RESERVE));
            case AttributeData.RESISTANCE -> {
                float before = CombatBalance.incomingPhysicalDamage(100, from), after = CombatBalance.incomingPhysicalDamage(100, to);
                int decimals = apart(before, after);
                yield Component.translatable(key, number(before, decimals), number(after, decimals),
                        gain(StaminaPolicy.maximum(to) - StaminaPolicy.maximum(from)));
            }
            case AttributeData.CONTROL -> {
                float before = CombatBalance.formDrain(100, from), after = CombatBalance.formDrain(100, to);
                int decimals = apart(before, after);
                yield Component.translatable(key, number(before, decimals), number(after, decimals));
            }
            default -> Component.empty();
        };
    }

    /** One decimal where there is one, two when one would read as nothing: a purchase never shows "+0". */
    private static Component gain(double value) {
        return number(value, value != 0 && Math.round(value * 10) == 0 ? 2 : 1);
    }

    /** The fewest decimals, up to two, at which the two ends of a change read differently. */
    private static int apart(double before, double after) {
        for (int decimals = 0; decimals < 2; decimals++) {
            double unit = Math.pow(10, decimals);
            if (Math.round(before * unit) != Math.round(after * unit)) return decimals;
        }
        return 2;
    }

    /** Trailing zeros are dropped; the decimal mark comes from the language. */
    private static Component number(double value, int decimals) {
        String text = java.math.BigDecimal.valueOf(value).setScale(decimals, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        int dot = text.indexOf('.');
        return dot < 0 ? Component.literal(text)
                : Component.translatable("screen.bleachmod.decimal", text.substring(0, dot), text.substring(dot + 1));
    }
}
