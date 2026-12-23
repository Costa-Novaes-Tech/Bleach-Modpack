package com.bleachmod.client.comfort;

/** Height of the reduced motion caption: above the HUD, clear of the crosshair. */
public final class ReducedCaptionRegression {
    private ReducedCaptionRegression() { }

    public static void captionClearsHudAndCrosshair() {
        // 1280x720 and 854x480 with automatic GUI scale are both 427x240.
        check(ReducedCaption.textY(240, 49, false) == 140, "above refusal messages and item name");
        check(ReducedCaption.textY(240, 50, true) == 136, "above the posture bar names");
        check(ReducedCaption.textY(240, 70, true) == 98, "a tall HUD on a short screen moves above the crosshair");
        check(ReducedCaption.textY(360, 70, true) == 236, "a tall HUD on a tall screen stays below");
        for (int height = 240; height <= 540; height += 10)
            for (int reserved = 39; reserved <= 120; reserved++)
                for (boolean bar : new boolean[]{false, true}) {
                    int top = ReducedCaption.textY(height, reserved, bar) - 3, bottom = top + 15;
                    boolean below = top >= height / 2 + 13;
                    check(below || bottom <= height / 2 - 8, "never on the crosshair");
                    if (below) check(bottom <= height - reserved - (bar ? 40 : 4), "never on the HUD");
                }
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
