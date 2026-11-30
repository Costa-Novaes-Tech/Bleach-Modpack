package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;

/**
 * Pure deterministic directional wind & gust model shared conceptually with
 * shaders/lib/bleach_wind.glsl, extended with per-biome storm physics
 * (Temperate Rain, Snowy Blizzard, and Desert/Badlands Sandstorm).
 */
public final class BleachWindModel {
    private BleachWindModel() { }

    public enum BiomeClimate {
        TEMPERATE_RAIN,
        SNOW_BLIZZARD,
        DESERT_SANDSTORM
    }

    public record Sample(Vec3 direction, float gustPeak, float strength, BiomeClimate climate) { }

    /** Slowly drifting compass angle in radians matching bleachWindDir(t) in GLSL. */
    public static double windAngle(double timeSeconds) {
        if (!Double.isFinite(timeSeconds)) return 0.65;
        return 0.65 + 0.55 * Math.sin(timeSeconds * 0.018) + 0.30 * Math.cos(timeSeconds * 0.0073);
    }

    /** Biome-tuned angle: deserts swirl slightly sharper while blizzards blow colder cross-gusts. */
    public static double windAngle(double timeSeconds, BiomeClimate climate) {
        double base = windAngle(timeSeconds);
        if (climate == BiomeClimate.DESERT_SANDSTORM) {
            return base + 0.35 + 0.22 * Math.sin(timeSeconds * 0.09);
        }
        if (climate == BiomeClimate.SNOW_BLIZZARD) {
            return base - 0.28 + 0.14 * Math.cos(timeSeconds * 0.06);
        }
        return base;
    }

    /** Horizontal unit vector pointing downwind (direction wind travels toward). */
    public static Vec3 windDirection(double timeSeconds) {
        double a = windAngle(timeSeconds);
        return new Vec3(Math.cos(a), 0.0, Math.sin(a));
    }

    public static Vec3 windDirection(double timeSeconds, BiomeClimate climate) {
        double a = windAngle(timeSeconds, climate);
        return new Vec3(Math.cos(a), 0.0, Math.sin(a));
    }

    /** 0..1 organic gust peak envelope (quiet lulls punctuated by sweeping gusts). */
    public static float gustPeak(double timeSeconds) {
        if (!Double.isFinite(timeSeconds)) return 0.0F;
        double w1 = 0.5 + 0.5 * Math.sin(timeSeconds * 0.24 + Math.sin(timeSeconds * 0.09) * 1.4);
        double w2 = 0.5 + 0.5 * Math.sin(timeSeconds * 0.53 - 1.2);
        double combined = Math.max(0.0, Math.min(1.0, w1 * 0.68 + w2 * 0.32));
        return (float) Math.pow(combined, 2.1);
    }

    public static Sample sample(double timeSeconds, float rainStrength, float thunderStrength) {
        return sample(timeSeconds, rainStrength, thunderStrength, BiomeClimate.TEMPERATE_RAIN);
    }

    /** Full sample combining biome-specific wind direction, gust peak, and weather-amplified total strength. */
    public static Sample sample(double timeSeconds, float rainStrength, float thunderStrength, BiomeClimate climate) {
        BiomeClimate safeClimate = climate == null ? BiomeClimate.TEMPERATE_RAIN : climate;
        float r = Math.max(0.0F, Math.min(1.0F, rainStrength));
        float th = Math.max(0.0F, Math.min(1.0F, thunderStrength));
        float peak = gustPeak(timeSeconds);
        float biomeBoost = switch (safeClimate) {
            case SNOW_BLIZZARD -> 1.38F;
            case DESERT_SANDSTORM -> 1.52F;
            case TEMPERATE_RAIN -> 1.0F;
        };
        float base = (0.22F + r * 0.48F + th * 0.45F) * biomeBoost;
        float amp = (0.68F + r * 0.75F + th * 0.65F) * biomeBoost;
        return new Sample(windDirection(timeSeconds, safeClimate), peak, base + peak * amp, safeClimate);
    }
}
