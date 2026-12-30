package com.bleachmod.common.quest;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * Base strength of mission enemies by the story's height (saga era), never by the player's level. Era 1 keeps each
 * creature's own numbers; the difficulty multiplier goes on top of these. Damage is before Resistance.
 */
public final class MissionPower {
    private MissionPower() {}

    public record Strength(double health, float light, float heavy, float special) {}

    public static final int FIRST_ERA = 2, LAST_ERA = 10;
    /** From era 2: common health, chapter boss health, light, heavy, special. */
    private static final int[][] ERAS = {
            {73, 2_200, 7, 12, 18},
            {100, 3_000, 8, 14, 21},
            {140, 4_000, 9, 16, 25},
            {550, 24_000, 12, 21, 32},
            {730, 32_000, 13, 24, 37},
            {1_000, 45_000, 17, 31, 48},
            {1_400, 61_000, 22, 40, 60},
            {1_900, 80_000, 27, 50, 75},
            {2_400, 100_000, 33, 61, 93}};

    /** Health of a rare order enemy (Gillian): about eight common enemies of the arc, 600 in era 2. Era 1 keeps the creature's own. */
    public static double rareHealth(int era) {
        return era < FIRST_ERA ? 0 : Math.round(ERAS[Math.min(era, LAST_ERA) - FIRST_ERA][0] * 600 / 73.0);
    }

    private record Boss(String entity, int health) {}
    private static final Map<String, Boss> BOSSES = Map.ofEntries(
            boss(1, "story_jidanbo", 550), boss(2, "story_ganju", 500), boss(4, "story_ikkaku", 900),
            boss(5, "story_yumichika", 850), boss(6, "story_jirobo", 800), boss(8, "story_renji_soul_society", 1_500),
            boss(9, "story_shunsui", 1_700), boss(10, "story_kenpachi_soul_society", 2_100), boss(12, "story_mayuri", 1_900),
            boss(14, "story_tosen", 2_100), boss(15, "story_komamura", 2_300), boss(16, "story_soifon", 2_200),
            boss(18, "story_byakuya", 2_800));

    private static Map.Entry<String, Boss> boss(int quest, String entity, int health) {
        return Map.entry("shinigami_soul_society:" + quest, new Boss("bleachmod:" + entity, health));
    }

    /**
     * What this mission asks of this enemy, or null to leave it as it is. A Soul Society boss has its own health;
     * any other boss takes the arc's chapter value and everything else the common one.
     */
    @Nullable
    public static Strength of(int era, String questKey, String entityId, boolean boss) {
        if (era < FIRST_ERA) return null;
        int[] row = ERAS[Math.min(era, LAST_ERA) - FIRST_ERA];
        Boss own = BOSSES.get(questKey);
        int health = own != null && own.entity().equals(entityId) ? own.health() : boss ? row[1] : row[0];
        return new Strength(health, row[2], row[3], row[4]);
    }
}
