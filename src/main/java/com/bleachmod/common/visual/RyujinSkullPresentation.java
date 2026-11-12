package com.bleachmod.common.visual;

/** Deterministic smoke-skull cues shared by the caster and observers. */
public final class RyujinSkullPresentation {
    public record Frame(float opacity, float jawOpen, float solarAperture, float sealPulse) { }

    private static final Frame HIDDEN = new Frame(0, 0, 1, 0);

    private RyujinSkullPresentation() { }

    public static Frame sample(double tick) {
        if (!Double.isFinite(tick) || tick < RyujinBankaiTimeline.SKULL_FORMATION_TICK
                || tick >= RyujinBankaiTimeline.SEALED_TICK) return HIDDEN;

        double opacity = .94 * smooth(tick,RyujinBankaiTimeline.SKULL_FACE_START_TICK,
                RyujinBankaiTimeline.SKULL_FULL_TICK);
        opacity *= 1 - smooth(tick, RyujinBankaiTimeline.SEAL_CUT_TICK, RyujinBankaiTimeline.SEALED_TICK);

        double jaw = smooth(tick, 187, 193) * (1 - smooth(tick, 194, 199));
        int cut=RyujinBankaiTimeline.SEAL_CUT_TICK;
        // Visibility only: the jaw texture/depth masks the intact circular disk.
        // Keep it present in the mouth until the immediate weapon cut.
        double aperture = tick>=cut?0:1;
        double pulse = smooth(tick, cut, cut+1) * (1 - smooth(tick, cut+1, RyujinBankaiTimeline.SEALED_TICK));
        return new Frame((float) opacity, (float) jaw, (float) aperture, (float) pulse);
    }

    /** Fume rises before any face exists. Continuous, deterministic, and camera-independent. */
    public static double smoke(double tick){
        if(!Double.isFinite(tick)||tick<70||tick>=RyujinBankaiTimeline.SEALED_TICK)return 0;
        return smooth(tick,70,104)*(1-smooth(tick,RyujinBankaiTimeline.SEAL_CUT_TICK,RyujinBankaiTimeline.SEALED_TICK));
    }
    /** Cheeks condense before the brow/crown. Values are world coordinates relative to the caster. */
    public static float reveal(double tick,double height,double lateral){
        if(!Double.isFinite(tick)||!Double.isFinite(height)||!Double.isFinite(lateral))return 0;
        if(tick>=RyujinBankaiTimeline.SKULL_FULL_TICK)return 1;
        // Condense the original irregular smoke silhouette, without a horizontal
        // clipping front that would reveal the texture as rectangular panels.
        double settle=.70+.30*smooth(tick,116+Math.max(0,Math.min(30,height))*.35,162.5);
        double billow=.94+.06*Math.sin(lateral*.19+tick*.045);
        double gathered=smooth(tick,116,RyujinBankaiTimeline.SKULL_FULL_TICK);
        return (float)(settle*(billow*(1-gathered)+gathered));
    }
    private static double smooth(double tick, double start, double end) {
        return RyujinBankaiTimeline.smooth((tick - start) / (end - start));
    }
}
