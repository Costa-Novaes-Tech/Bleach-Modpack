package com.bleachmod.common.quest;

import java.util.Locale;

/**
 * Per-player mission difficulty (M14-05D/E). Mission enemies ignore the world difficulty and use these multipliers.
 * Values are provisional. INFERNAL is reserved: it exists so saves and packets can name it, but it cannot be chosen yet.
 */
public enum MissionDifficulty {
    EASY(0.6F, 1.0F, 1.30F, false),
    NORMAL(1.0F, 1.0F, 1.0F, false),
    HARD(1.4F, 1.3F, 0.85F, false),
    INFERNAL(1.8F, 1.6F, 0.85F, true);

    private final float damage;
    private final float health;
    private final float windup;
    private final boolean locked;

    MissionDifficulty(float damage, float health, float windup, boolean locked) {
        this.damage = damage;
        this.health = health;
        this.windup = windup;
        this.locked = locked;
    }

    /** Multiplier applied to every hit a mission enemy deals to its owner. */
    public float damage() { return damage; }
    /** Multiplier applied to a mission enemy's maximum health. */
    public float health() { return health; }
    /** Multiplier applied to the ticks before an attack lands (the time the player has to read it). */
    public float windup() { return windup; }
    /** Reserved levels exist in data but cannot be selected. */
    public boolean isLocked() { return locked; }

    /** Scales a pre-impact tick count; NORMAL is the identity so existing timings stay exact. */
    public int scaleWindup(int baseTicks) {
        if (this == NORMAL || baseTicks <= 0) return baseTicks;
        return Math.max(1, Math.round(baseTicks * windup));
    }

    public String langKey() { return "bleachmod.mission_difficulty." + name().toLowerCase(Locale.ROOT); }

    public String serialized() { return name().toLowerCase(Locale.ROOT); }

    /** Lenient: unknown or blank names read as NORMAL so old or hand-edited data never breaks. */
    public static MissionDifficulty fromName(String name) {
        if (name == null || name.isBlank()) return NORMAL;
        try { return valueOf(name.trim().toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { return NORMAL; }
    }
}
