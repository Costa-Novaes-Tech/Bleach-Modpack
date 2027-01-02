package com.bleachmod.common.visual;

/** Pure timeline of the first Zanpakuto scene (ticks after the meditation passes). No client or world dependency. */
public final class FirstZanpakutoTimeline {
    public static final int DARK = 8, SILENCE_END = 24, SLIT_END = 44, FALL_END = 92, ARRIVAL_END = 124, END = 144;
    /** Reduced motion: darken, then the carousel. */
    public static final int REDUCED_DARK = 10, REDUCED_END = 20;
    /** Damage, death, dimension change or disconnect. */
    public static final int INTERRUPT_FADE = 4;
    /** The body goes down into the seated pose, and back up. */
    public static final int SIT_TICKS = 10, STAND_TICKS = 4;

    public enum Phase { SILENCE, SLIT, FALL, ARRIVAL, CARDS, DONE }

    private FirstZanpakutoTimeline() { }

    public static int length(boolean reduced) { return reduced ? REDUCED_END : END; }

    public static Phase phase(float t, boolean reduced) {
        if (t >= length(reduced)) return Phase.DONE;
        if (reduced || t < SILENCE_END) return Phase.SILENCE;
        if (t < SLIT_END) return Phase.SLIT;
        if (t < FALL_END) return Phase.FALL;
        return t < ARRIVAL_END ? Phase.ARRIVAL : Phase.CARDS;
    }

    /** 0..1: how far the world has darkened. */
    public static float darkness(float t, boolean reduced) { return clamp(t / (reduced ? REDUCED_DARK : DARK)); }

    /** 0..1: halo and lit blade. The light takes more than 8 ticks to rise. */
    public static float glow(float t) { return smooth((t - 2) / 16F); }

    /** 0..1: the slit, closed until the silence ends and fully open when its stretch ends. */
    public static float slit(float t) { return smooth((t - SILENCE_END) / (SLIT_END - SILENCE_END - 4F)); }

    /** 1..0 while the scene is being interrupted. */
    public static float interruptAlpha(float ticksSinceInterrupt) { return 1 - clamp(ticksSinceInterrupt / INTERRUPT_FADE); }

    /** Only after the first time, and only Space or Esc (never a click: the click answers the noises). */
    public static boolean maySkip(boolean seenBefore, boolean spaceOrEscape) { return seenBefore && spaceOrEscape; }

    /** Seated amount 0..1 after {@code elapsed} ticks. */
    public static float seat(float amount, boolean seated, float elapsed) {
        float step = Math.max(0, elapsed) / (seated ? SIT_TICKS : STAND_TICKS);
        return clamp(amount + (seated ? step : -step));
    }

    /** 0..1 along the fall, ticks SLIT_END to FALL_END. */
    public static float fall(float t) { return clamp((t - SLIT_END) / (FALL_END - SLIT_END)); }

    /**
     * A value of the fall through its start, middle and end (spec table), {@code p} from 0 to 1: a sine ease on the whole
     * stretch and one curve through the three values, so nothing stops in the middle.
     */
    public static float key(float p, float start, float middle, float end) {
        float s = .5F - .5F * (float) Math.cos(Math.PI * clamp(p));
        return start * 2 * (s - .5F) * (s - 1) - middle * 4 * s * (s - 1) + end * 2 * s * (s - .5F);
    }

    /** 0..1 as the cards rise into place. */
    public static float cardRise(float t) { float p = clamp((t - ARRIVAL_END) / (END - ARRIVAL_END - 2F)); return 1 - (1 - p) * (1 - p) * (1 - p); }

    public static float clamp(float v) { return Math.max(0, Math.min(1, v)); }

    public static float smooth(float v) { float t = clamp(v); return t * t * (3 - 2 * t); }
}
