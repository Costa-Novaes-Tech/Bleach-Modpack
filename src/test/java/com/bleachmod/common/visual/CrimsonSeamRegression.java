package com.bleachmod.common.visual;

import com.bleachmod.common.technique.BenihimePolicy;

/** The sewing of the Bankai of Benihime closes on the ticks of its rules, and only then. */
public final class CrimsonSeamRegression {
    private CrimsonSeamRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }

    /** The seam stays inside the area that hurts, and is torn from one end to the other before the first pulse. */
    public static void lastSeamStaysInsideItsArea() {
        double[] at = new double[2]; for (int i = 0; i <= 40; i++) { double u = i / 40.0; CrimsonSeam.curve(u, at); double edge = Math.hypot(at[0], at[1]) + CrimsonSeam.open(u, 11) + .8 * CrimsonSeam.full(u); if (u > .04 && u < .96) yes(edge <= BenihimePolicy.FINAL_RADIUS + .35, "At " + u + " it is " + edge + " blocks away"); yes(Math.hypot(at[0], at[1]) < BenihimePolicy.FINAL_RADIUS, "Its line leaves the area at " + u); }
        yes(CrimsonSeam.needle(1.5) == 0 && CrimsonSeam.needle(CrimsonSeam.TORN) == 1 && CrimsonSeam.TORN < CrimsonSeam.PULSE, "The needle is late"); for (double u = 0; u <= 1; u += .05) yes(CrimsonSeam.torn(u, 1) == 0 && CrimsonSeam.torn(u, CrimsonSeam.PULSE) > 1 - 1e-9, "Not torn at " + u);
    }
    /** One section per pulse, on its tick; the last pulse closes everything, and no part of it ever opens again. */
    public static void eachPulseClosesItsSection() {
        yes(CrimsonSeam.SECTIONS * CrimsonSeam.PULSE == CrimsonSeam.FINAL && CrimsonSeam.FINAL == BenihimePolicy.FINAL_TICKS, "Its pulses are not the pulses of the rule");
        for (int k = 0; k < CrimsonSeam.SECTIONS; k++) { double u = (k + .5) / CrimsonSeam.SECTIONS; int at = CrimsonSeam.PULSE * (k + 1); yes(CrimsonSeam.shut(u, at - 5) == 0 && CrimsonSeam.shut(u, at - 2) < .4 && CrimsonSeam.shut(u, at) > .73, "Section " + k + " does not close on " + at); }
        for (double u = 0; u <= 1; u += .02) { double last = 0; for (double t = 0; t <= 70; t += .25) { double now = CrimsonSeam.shut(u, t); yes(now >= last - 1e-9 && now <= 1, "It opens again at " + u + ", " + t); last = now; } yes(CrimsonSeam.open(u, CrimsonSeam.FINAL) < 1e-9, "Open after the last pull at " + u); }
        for (double u = .02; u <= .98; u += .01) yes(Math.abs(CrimsonSeam.shut(u, 24) - CrimsonSeam.shut(u + .01, 24)) < .16, "The cloth breaks at " + u);
    }
    /** The slits of who is healed shut on ticks ten, twenty and thirty; the seam of who is exposed stays until the sixtieth. */
    public static void bodiesAreSewnOnTheirTicks() {
        for (int k = 0; k < 3; k++) yes(CrimsonSeam.wound(k, 10 * (k + 1) - 5) == 1 && CrimsonSeam.wound(k, 10 * (k + 1)) == 0, "Slit " + k);
        yes(CrimsonSeam.gash(-.1) == 0 && CrimsonSeam.gash(1.5) > .9, "The cut does not open on its tick"); for (double t = 14; t < 50; t++) yes(CrimsonSeam.gash(t) == 0 && CrimsonSeam.laced(t) == 1 && CrimsonSeam.unpicked(t) == 0, "The seam is not there at " + t); yes(CrimsonSeam.unpicked(CrimsonSeam.EXPOSED) == 1, "The seam outlives the exposure");
    }
}
