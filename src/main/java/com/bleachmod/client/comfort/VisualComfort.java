package com.bleachmod.client.comfort;

import com.bleachmod.client.ClientVisualConfig;

/** The player's visual comfort choices (RV-6). Local presentation only. */
public final class VisualComfort {
    public enum FlashMode {
        FULL(1F), REDUCED(.4F), OFF(0F);
        private final float strength;
        FlashMode(float strength) { this.strength = strength; }
        public float strength() { return strength; }
    }
    public enum AreaWarning { NORMAL, HIGH_CONTRAST }

    private VisualComfort() { }

    /** Strength of screen flashes: 1, 0.4 or 0. Continuous flashes go through {@link FlashBudget#level}. */
    public static float flash() { return ClientVisualConfig.FLASHES.get().strength(); }
    /** Camera shake multiplier, 0..1; 0 with reduced motion. */
    public static float shake() { return reducedMotion() ? 0F : ClientVisualConfig.SHAKE.get() / 100F; }
    public static boolean reducedMotion() { return ClientVisualConfig.REDUCE_MOTION.get(); }
    public static boolean hitPause() { return ClientVisualConfig.HIT_PAUSE.get(); }
    public static boolean highContrastWarnings() {
        return ClientVisualConfig.AREA_WARNING.get() == AreaWarning.HIGH_CONTRAST;
    }
}
