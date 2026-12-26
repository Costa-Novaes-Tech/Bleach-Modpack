package com.bleachmod.common.progression;

import com.bleachmod.common.data.CharacterData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Phase 1.4 e, two stage Bankai: the form opens at the minimum personal era of its Zanpakuto (prices.json,
 * {@code bankaiMinEra}) still incomplete, and each technique slot has its own era ({@code bankaiSlotMinEra}), the
 * strongest one arriving with the complete form. Gates discovery and purchase only, unless the character already had
 * the Bankai before the gate existed. Never applied to anything already discovered or bought, and dev kits
 * ({@code grantOwnedKit}) bypass it.
 */
public final class BankaiEraGate {
    /** Last arc of the campaign that has a name in the language files. */
    private static final int NAMED_ARCS = 10;

    private BankaiEraGate() {}

    public static int minEra(String identity) { return PriceTable.bankaiMinEra(identity); }

    /** Era in which a Bankai technique slot (1 to 4) opens; never before the form itself. */
    public static int slotEra(String identity, int slot) { return Math.max(minEra(identity), PriceTable.bankaiSlotMinEra(identity, slot)); }

    public static boolean allows(CharacterData character, String zanpakutoId) {
        return character.isBankaiExempt(zanpakutoId) || character.getPersonalEra() >= minEra(zanpakutoId);
    }

    public static boolean allowsSlot(CharacterData character, String zanpakutoId, int slot) {
        return character.isBankaiExempt(zanpakutoId) || character.getPersonalEra() >= slotEra(zanpakutoId, slot);
    }

    public static Component arcName(int era) {
        return era >= 1 && era <= NAMED_ARCS ? Component.translatable("bleachmod.arc." + era) : Component.literal(Integer.toString(era));
    }

    /** "Opens in arc 7: Blood War". */
    public static MutableComponent opensIn(int era) {
        return Component.translatable("screen.bleachmod.path.short.era", era, arcName(era));
    }
}
