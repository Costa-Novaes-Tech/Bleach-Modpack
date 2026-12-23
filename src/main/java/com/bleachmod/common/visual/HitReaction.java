package com.bleachmod.common.visual;

/** How far the body of who was hit leans, as a fraction of the full lean. The lean is complete while the pause holds, then settles in four ticks. */
public final class HitReaction {
    public static final double SETTLE = 4, SNAP = .5; public static final float LIGHT_DEGREES = 11, HEAVY_DEGREES = 19;
    private HitReaction() { }
    /** @param real ticks since the blow; @param seen the same after the hit pause */
    public static double lean(double real, double seen) {
        if (real <= 0 || seen >= SETTLE) return 0; double k = Math.max(0, seen) / SETTLE; return Math.min(1, real / SNAP) * (1 - k * k * (3 - 2 * k));
    }
    /** A giant hardly moves. */
    public static float degrees(boolean heavy, float height) { return (heavy ? HEAVY_DEGREES : LIGHT_DEGREES) * Math.min(1, 2 / Math.max(.1F, height)); }
}
