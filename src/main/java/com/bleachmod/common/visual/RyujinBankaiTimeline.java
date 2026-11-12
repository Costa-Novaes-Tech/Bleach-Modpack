package com.bleachmod.common.visual;

import net.minecraft.util.Mth;

/**
 * Authored presentation timeline for Ryūjin Jakka / Zanka no Tachi Bankai transformation.
 * Real presentation: 320 ticks (16 seconds), including the smoke-skull climax and camera handoff.
 * Curves below use a separate 0..140 authored beat clock.
 *
 * Preserves the existing 60/40 gameplay contract (release 60, commit 40).
 * Presentation is a separate visual/camera layer.
 */
public final class RyujinBankaiTimeline {
    public static final int DURATION = 320;
    public static final int SKULL_FORMATION_TICK = 112;
    public static final int SKULL_FACE_START_TICK = 116;
    public static final int SKULL_FULL_TICK = 172;
    public static final int SKULL_OPEN_TICK = 188;
    public static final int SKULL_BITE_TICK = 194;
    public static final int SKULL_CONTACT_TICK = 199;
    // Eight real ticks to read the closed face before the existing weapon cut.
    public static final int SEAL_CUT_TICK = 207;
    public static final int SEALED_TICK = 210;
    // Keep the persisted client preference compatible; both paths share the revised score.
    public static final int COMPACT_DURATION = DURATION;
    public static final int AUTHORED_END = 140;
    private static final double[] REAL_BEATS={0,40,70,84,112,176,188,194,199,207,210,220,270,290,320};
    private static final double[] STORY_BEATS={0,12,20,24,30,32,34,36,40,48,52,60,110,112,140};

    /** Real scene ticks -> authored beats. Linear intervals preserve continuous motion;
     * the individual pose/camera curves apply their own easing. Never used for gameplay. */
    public static double storyAge(double elapsed, int duration) {
        if (!Double.isFinite(elapsed) || duration <= 0) return 0;
        double t = Math.max(0, Math.min(1, elapsed / duration)) * DURATION;
        double[] real=REAL_BEATS, beat=STORY_BEATS;
        for (int i=1;i<real.length;i++) if(t<=real[i])
            return beat[i-1]+(beat[i]-beat[i-1])*(t-real[i-1])/(real[i]-real[i-1]);
        return AUTHORED_END;
    }
    public static double realAge(double beat, int duration) {
        double[] real=REAL_BEATS, beats=STORY_BEATS;
        for(int i=1;i<beats.length;i++) if(beat<=beats[i])
            return (real[i-1]+(real[i]-real[i-1])*(beat-beats[i-1])/(beats[i]-beats[i-1]))*duration/DURATION;
        return duration;
    }
    public static final int CUE_BANKAI = 12;
    public static final int FLAME_BURST = 20;
    public static final int SUN_FULL = 30;
    public static final int CUE_NAME = 60;
    public static final int ABSORPTION_START = 48;
    public static final int ABSORPTION_END = 52;
    public static final int RETURN_START = 112;

    /** Speech windows are real ticks, so slow scenic beats cannot stretch subtitles. */
    public static float speechAlpha(double elapsed,int duration,int cue,int length){
        double since=elapsed-realAge(cue,duration);
        return (float)(smooth(since/4)*(1-smooth((since-length+6)/6)));
    }

    public enum Phase {
        GROWTH(0),
        SUSTAINED_SUN(SUN_FULL),
        ABSORPTION(ABSORPTION_START),
        CARBONIZATION_HOLD(52),
        NAME_PRONUNCIATION(60),
        RETURN(RETURN_START);

        private final int start;
        Phase(int start) { this.start = start; }
        public int start() { return start; }
    }

    private RyujinBankaiTimeline() { }

    public static double clamp(double ticks) {
        return Double.isFinite(ticks) ? Math.max(0, Math.min(AUTHORED_END, ticks)) : 0;
    }

    public static Phase phase(double ticks) {
        Phase result = Phase.GROWTH;
        for (Phase p : Phase.values()) {
            if (clamp(ticks) >= p.start) result = p;
        }
        return result;
    }

    /** Smooth cubic Hermite interpolation (smoothstep). */
    public static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    public static double progress(double ticks, double from, double to) {
        if (to <= from) return 1.0;
        double t = Math.max(0, Math.min(1, (clamp(ticks) - from) / (to - from)));
        return smooth(t);
    }

    /** Scenic sun scale radius: ~9 blocks maximum (18 blocks diameter). */
    public static double sunRadius(double ticks) {
        double age = clamp(ticks);
        if (age < FLAME_BURST) {
            return 0;
        } else if (age < SUN_FULL) {
            return 9.0 * progress(age, FLAME_BURST, SUN_FULL);
        } else if (age < ABSORPTION_END) {
            // The jaw clips the disk. Its world-space radius stays fixed during the bite.
            return 9.0;
        }
        return 0.0;
    }

    /** 0.0 to 1.0 intensity of flame absorption into the sword blade. */
    public static double absorption(double ticks) {
        double age = clamp(ticks);
        if (age < ABSORPTION_START || age > ABSORPTION_END) return 0.0;
        return progress(age, ABSORPTION_START, 49) * (1.0 - progress(age, 50, ABSORPTION_END));
    }

    /** 0.0 to 1.0 carbonization level of the katana blade. */
    public static float carbonization(double ticks) {
        double age = (double) clamp(ticks);
        if (age < ABSORPTION_START) return 0.0F;
        if (age < ABSORPTION_END) return (float) progress(age, ABSORPTION_START, ABSORPTION_END);
        if (age < 124) return 1.0F;
        return (float) (1.0 - progress(age, 124, 140));
    }

    /** Player pose layer weight (0.0 to 1.0). */
    public static float poseWeight(double ticks) {
        double age = (double) clamp(ticks);
        if (age < 8) return (float) progress(age, 0, 8);
        if (age < 120) return 1.0F;
        return (float) (1.0 - progress(age, 120, 140));
    }

    /** Subtitle alpha for on-screen cinematic text. */
    public static float bankaiSubtitleAlpha(double ticks) {
        double age = clamp(ticks);
        if (age < 14 || age > 42) return 0.0F;
        if (age < 18) return (float) progress(age, 14, 18);
        if (age < 35) return 1.0F;
        return (float) (1.0 - progress(age, 35, 42));
    }

    public static float nameSubtitleAlpha(double ticks) {
        double age = clamp(ticks);
        if (age < 64 || age > 106) return 0.0F;
        if (age < 68) return (float) progress(age, 64, 68);
        if (age < 102) return 1.0F;
        return (float) (1.0 - progress(age, 102, 106));
    }
}
