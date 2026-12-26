package com.bleachmod.common;

/** Initial playtest values; unrelated to the pending attribute migration. */
public final class StaminaPolicy {
    public static final float MAX = 100, SPRINT_PER_TICK = .25F, REGEN_PER_TICK = 1, RESUME = 10;
    public static final int REST_TICKS = 20;
    public static final float BASIC_SWORD_ATTACK = 4;
    public static float maximum(int resistance) {
        double rank = CombatBalance.level(resistance);
        return (float) (100 + 100 * rank / (rank + 20));
    }
    private StaminaPolicy() { }
}
