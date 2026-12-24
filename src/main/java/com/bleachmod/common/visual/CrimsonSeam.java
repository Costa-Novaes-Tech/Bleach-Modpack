package com.bleachmod.common.visual;

import static com.bleachmod.common.visual.CrimsonNet.*;

/**
 * Times and places of the sewing of the Bankai of Benihime: a clean cut opens like cloth, is laced, and is pulled shut on the tick that hurts or heals. Nothing here decides a rule; the ticks are the ones the technique already has.
 * The last stitch: a needle tears a seam across the whole area while the ground warns, and each pulse pulls one of its five sections together. The last pulse pulls all of it.
 */
public final class CrimsonSeam {
    public static final int SECTIONS = 5, PULSE = 12, FINAL = 60, FIRST_CUT = 12, SECOND_CUT = 24, MEND_PULSE = 10, TEAR = 6, EXPOSED = 60;
    /** Half of the length of the last seam, half of its opening and the height of its cloth. */
    public static final double HALF = 11.3, WIDE = 1.2, TALL = 1.7;
    /** On which tick the needle has crossed: just before the first pulse. */
    public static final double TORN = 10.5; private static final double AWAY = 1.5;
    /** How far a section goes before the last pull: its lace stays, a little loose. */
    private static final double KEPT = .74;
    private CrimsonSeam() { }

    /** Where along the seam the needle is, 0..1. */
    public static double needle(double t) { return clamp((t - AWAY) / (TORN - AWAY)); }
    public static double torn(double u, double t) { return smooth((t - AWAY - u * (TORN - AWAY)) / 1.5); }
    /** Slack, slack, and then all at once: 1 exactly on its tick. */
    public static double pull(double t, double at, double takes) { double x = clamp((t - at + takes) / takes); return x * x * x; }
    private static double section(int k, double t) { return k < 0 || k >= SECTIONS ? 0 : KEPT * pull(t, PULSE * (k + 1), 5); }
    /** 0 open, 1 closed. Beside a section that is still open the cloth gives a little. */
    public static double shut(double u, double t) {
        double q = clamp(u) * SECTIONS; int k = (int) Math.min(SECTIONS - 1, q); q -= k; double own = section(k, t), next = q > .8 && k < SECTIONS - 1 ? section(k + 1, t) : q < .2 && k > 0 ? section(k - 1, t) : own, mix = .5 * (q > .8 ? smooth((q - .8) / .2) : q < .2 ? smooth((.2 - q) / .2) : 0);
        double s = own + (next - own) * mix; return s + (1 - s) * pull(t, FINAL, 5);
    }
    /** Pointed at both ends, as a cut is, and full in between. */
    public static double full(double u) { return Math.pow(Math.sin(Math.PI * clamp(u)), .5); }
    /** Half of the opening. */
    public static double open(double u, double t) { return WIDE * full(u) * torn(u, t) * (1 - shut(u, t)); }
    /** A soft S through the middle of the area: along and across, into {@code out}. */
    public static void curve(double u, double[] out) { double s = u * 2 - 1; out[0] = s * HALF; out[1] = 1.0 * Math.sin(s * 2.5); }

    /** The cut on a body, {@code t} ticks after it was made: it springs open, is laced, and stays laced while the body is exposed. 0..1.1. */
    public static double gash(double t) { return t < 0 ? 0 : t < 2 ? 1.12 * smooth((t + .7) / 2.2) : (1.12 - .12 * smooth((t - 2) / 2)) * (1 - .72 * smooth((t - 5) / 6)); }
    /** How much of its lace is in. */
    public static double laced(double t) { return smooth((t + 1) / 4); }
    /** The lace comes out over the last ticks, one stitch after the other. */
    public static double unpicked(double t) { return clamp((t - EXPOSED + 9) / 9); }
    /** A slit of who is being sewn up: open from the start, shut on its pulse. */
    public static double wound(int k, double t) { return smooth(t / 4) * (1 - pull(t, MEND_PULSE * (k + 1), 5)); }
}
