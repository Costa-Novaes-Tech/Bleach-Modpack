package com.bleachmod.client.comfort;

/** First run only: what the player already asked Minecraft for becomes the starting choice of the mod. */
public final class ComfortImport {
    public record Choices(VisualComfort.FlashMode flashes, int shake, boolean reducedMotion) { }

    private ComfortImport() { }

    /** Pure conversion; {@code current} holds the values kept wherever Minecraft says nothing. */
    public static Choices convert(boolean hideLightningFlash, double screenEffectScale,
                                  double damageTiltStrength, Choices current) {
        int tilt = (int) Math.round(Math.max(0, Math.min(1, damageTiltStrength)) * 100);
        return new Choices(hideLightningFlash ? VisualComfort.FlashMode.OFF : current.flashes(),
                Math.min(50, tilt),
                current.reducedMotion() || screenEffectScale <= 0);
    }
}
