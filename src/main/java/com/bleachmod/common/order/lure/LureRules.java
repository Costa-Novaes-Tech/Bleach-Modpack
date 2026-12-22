package com.bleachmod.common.order.lure;

import com.bleachmod.common.quest.MissionDifficulty;
import com.bleachmod.entity.HollowVariant;

import java.util.List;

/** Numbers of the Hollow lure (provisional, to be tuned in play). */
public final class LureRules {
    private LureRules() {}

    /** A wave: from {@code minKills} kills on, {@code size} Hollows drawn in turn from {@code variants}. */
    public record Wave(int minKills, int size, double healthBonus, List<HollowVariant> variants) {}

    private static final List<Wave> WAVES = List.of(
            new Wave(0, 2, 0.0, List.of(HollowVariant.SWIFT)),
            new Wave(3, 3, 0.0, List.of(HollowVariant.SWIFT, HollowVariant.BRUTE)),
            new Wave(6, 4, 0.1, List.of(HollowVariant.BRUTE, HollowVariant.SWIFT, HollowVariant.FLYING)),
            new Wave(10, 5, 0.25, List.of(HollowVariant.BRUTE, HollowVariant.FLYING, HollowVariant.BRUTE)));

    public static final int MENOS_MIN_KILLS = 6;

    public static Wave wave(int kills) {
        Wave result = WAVES.get(0);
        for (Wave wave : WAVES) if (kills >= wave.minKills()) result = wave;
        return result;
    }

    /** 0 below {@link #MENOS_MIN_KILLS} or on Easy; then 20% growing by 5% per kill up to 60%. */
    public static double menosChance(int kills, MissionDifficulty difficulty) {
        if (difficulty == MissionDifficulty.EASY || kills < MENOS_MIN_KILLS) return 0;
        return Math.min(0.6, 0.2 + (kills - MENOS_MIN_KILLS) * 0.05);
    }
}
