package com.bleachmod.common;

/**
 * Central formulas for attributes, combat and form upkeep. Attributes are bought in points and {@link #POINTS_PER_LEVEL} of them make one level:
 * every formula takes points and grows smoothly in between. Numbers: Docs/planejamento/curva-de-poder-2026-12-26.md.
 */
public final class CombatBalance {
    public static final int POINTS_PER_LEVEL = 10;
    public static final float DAMAGE_PER_LEVEL = 0.10F, GROWTH_PER_LEVEL_SQUARED = 0.008F;
    public static final float BASE_HEALTH = 20.0F;
    public static final float RESISTANCE_PER_LEVEL = 0.05F;
    public static final float CONTROL_PER_LEVEL = 0.10F;
    /** Between players the old, flatter numbers stay until duels have rules of their own. */
    public static final float DUEL_SHIKAI = 0.20F, DUEL_BANKAI = 0.50F;
    /** Reiatsu a plain hit on a real enemy gives back while the Zanpakuto is released. */
    public static final float REIATSU_PER_HIT = 3.0F;
    /** Eras 5 to 10. The ceiling arrives at era 9, in time for the final battle; the post-war era adds no form power. */
    private static final double[] BANKAI_BY_ERA = {10, 12, 14, 16, 20, 20};

    private CombatBalance() {}

    public static double level(int points) { return Math.max(0, points) / (double) POINTS_PER_LEVEL; }

    /** What an attribute multiplies by: 1 with nothing in it, about 4 at level 13, 5 at level 17. */
    public static float growth(int points) {
        double level = level(points);
        return (float) (1 + DAMAGE_PER_LEVEL * level + GROWTH_PER_LEVEL_SQUARED * level * level);
    }

    /** The multiplier of a released form: it rises with the Mastery of that form, up to what the personal era allows. */
    public static float formMultiplier(String form, double mastery, int era) {
        double trained = Double.isFinite(mastery) ? Math.max(0, Math.min(100, mastery)) / 100 : 0;
        if ("shikai".equals(form)) return (float) Math.min(2 + trained, era <= 2 ? 2 : era == 3 ? 2.5 : 3);
        if ("bankai".equals(form)) return (float) Math.min(10 + 10 * trained, BANKAI_BY_ERA[Math.max(0, Math.min(BANKAI_BY_ERA.length - 1, era - 5))]);
        return 1;
    }

    /** {@code bonus}: the sum of the passing bonuses of techniques, on top of everything. */
    public static float outgoingDamage(float baseDamage, int points, float formMultiplier, float bonus) {
        if (!Float.isFinite(baseDamage) || baseDamage <= 0) return baseDamage;
        return (float) Math.min(Float.MAX_VALUE, (double) baseDamage * growth(points) * Math.max(1, formMultiplier) * (1 + Math.max(0, bonus)));
    }

    public static float duelDamage(float baseDamage, int points, String form, float bonus) {
        if (!Float.isFinite(baseDamage) || baseDamage <= 0) return baseDamage;
        float released = "bankai".equals(form) ? DUEL_BANKAI : "shikai".equals(form) ? DUEL_SHIKAI : 0;
        return (float) Math.min(Float.MAX_VALUE, baseDamage * (1.0 + DAMAGE_PER_LEVEL * level(points) + released + Math.max(0, bonus)));
    }

    /** Kido spells use Kido, or half of Zanjutsu when that is more. */
    public static int spellPoints(int kidou, int zanjutsu) { return Math.max(kidou, zanjutsu / 2); }

    /** Health Vitality adds to the {@link #BASE_HEALTH} every player has. */
    public static float vitalityHealth(int points) { return BASE_HEALTH * (growth(points) - 1); }

    /** Diminishing returns keep defense useful without ever reaching damage immunity. */
    public static float incomingPhysicalDamage(float damage, int resistancePoints) {
        if (!Float.isFinite(damage) || damage <= 0) return damage;
        return (float) (damage / (1.0 + RESISTANCE_PER_LEVEL * level(resistancePoints)));
    }

    /** Control has diminishing returns and therefore can never turn upkeep into regeneration. */
    public static float formDrain(float baseDrain, int controlPoints) {
        if (!Float.isFinite(baseDrain) || baseDrain <= 0) return 0;
        return (float) (baseDrain / (1.0 + CONTROL_PER_LEVEL * level(controlPoints)));
    }
}
