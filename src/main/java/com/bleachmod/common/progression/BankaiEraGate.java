package com.bleachmod.common.progression;

import com.bleachmod.common.data.CharacterData;

/**
 * Phase 1.4 e: a Bankai is only discovered and bought once the character's personal era reaches the minimum era of
 * that Zanpakuto (prices.json, {@code bankaiMinEra}), unless the character already had it before the gate existed.
 * Never applied to a Bankai already purchased, and dev kits ({@code grantOwnedKit}) bypass it.
 */
public final class BankaiEraGate {
    private BankaiEraGate() {}

    public static int minEra(String identity) { return PriceTable.bankaiMinEra(identity); }

    public static boolean allows(CharacterData character, String zanpakutoId) {
        return character.isBankaiExempt(zanpakutoId) || character.getPersonalEra() >= minEra(zanpakutoId);
    }
}
