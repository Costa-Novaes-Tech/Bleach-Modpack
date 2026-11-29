package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;

/**
 * Pure deterministic directional wind & gust model shared conceptually with
 * shaders/lib/bleach_wind.glsl. Produces coherent wind direction and organic
 * gust swells (lulls punctuated by directional gusts) across foliage, water,
 * rain slant, and client-side wind ribbons.
 */
public final class BleachWindModel {
    private BleachWindModel() { }

    public record Sample(Vec3 direction, float gustPeak, float strength) { }

    /** Slowly drifting compass angle in radians matching bleachWindDir(t) in GLSL. */
    public static double windAngle(double timeSeconds) {
        if (!Double.isFinite(timeSeconds)) return 0.65;
        return 0.65 + 0.55 * Math.sin(timeSeconds * 0.018) + 0.30 * Math.cos(timeSeconds * 0.0073);
    }

    /** Horizontal unit vector pointing downwind (direction wind travels toward). */
    public static Vec3 windDirection(double timeSeconds) {
        double a = windAngle(timeSeconds);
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

    /** Full sample combining wind direction, gust peak, and weather-amplified total strength. */
    public static Sample sample(double timeSeconds, float rainStrength, float thunderStrength) {
        float r = Math.max(0.0F, Math.min(1.0F, rainStrength));
        float th = Math.max(0.0F, Math.min(1.0F, thunderStrength));
        float peak = gustPeak(timeSeconds);
        float base = 0.22F + r * 0.48F + th * 0.45F;
        float amp = 0.68F + r * 0.75F + th * 0.65F;
        return new Sample(windDirection(timeSeconds), peak, base + peak * amp);
    }
}
