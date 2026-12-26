package com.bleachmod.common.visual;

import com.bleachmod.common.technique.SenbonPolicy;

/**
 * The petals of the Hakuteiken, each one a function of the time: the tide that comes from the ground and from both sides and takes the shape of the wings, what the bird of light leaves on its way, and what falls when it comes apart. Pure numbers, without Minecraft.
 */
public final class WhitePetals {
    /** Of the tide, of each block of the way, and ticks they last there. */
    public static final int TIDE = 760, WAY = 40; public static final double LIFE = 34, SHED = 40;
    /** Of each petal of the tide: the lance it goes to (from {@link WhiteWings#STREAKS} on, a tail) and its side, where along it, how far from it, where it leaves the ground, when, for how long, how large it is. */
    public static final int[] LANCE = new int[TIDE]; public static final double[] ALONG = new double[TIDE], LARGE = new double[TIDE]; private static final double[] OFF_R = new double[TIDE], OFF_U = new double[TIDE], OFF_B = new double[TIDE], FROM_R = new double[TIDE], FROM_B = new double[TIDE], LEAVES = new double[TIDE], TAKES = new double[TIDE];
    static {
        for (int k = 0; k < TIDE; k++) {
            double a = WhiteWings.hash(k, 71), b = WhiteWings.hash(k, 72), c = WhiteWings.hash(k, 73), wide = .30 * Math.sqrt(WhiteWings.hash(k, 74)), turn = 2 * Math.PI * WhiteWings.hash(k, 75); LANCE[k] = k % 8 == 7 ? WhiteWings.STREAKS : (int) (a * (WhiteWings.STREAKS - .01)); ALONG[k] = Math.min(.995, Math.pow(b, .8));
            OFF_R[k] = Math.cos(turn) * wide; OFF_U[k] = Math.sin(turn) * wide; OFF_B[k] = (WhiteWings.hash(k, 76) - .5) * .5; FROM_R[k] = 1.2 + 6.3 * c; FROM_B[k] = (WhiteWings.hash(k, 77) - .45) * 7; LEAVES[k] = 1.5 + 6.5 * WhiteWings.hash(k, 78) + 1.5 * ALONG[k]; TAKES[k] = 7 + 2 * WhiteWings.hash(k, 79); LARGE[k] = k % 23 == 0 ? .20 : .070 + .062 * WhiteWings.hash(k, 80);
        }
    }
    private WhitePetals() { }
    /** How many at most, near, further and far; fewer of them are larger. */
    public static int tideAt(int detail) { return detail == 0 ? TIDE : TIDE / (detail == 1 ? 4 : 16); }
    /** At the end, one of each so many. */
    public static int shedStep(int detail) { return detail == 0 ? 1 : detail == 1 ? 2 : 8; }
    public static int wayAt(int detail) { return detail == 0 ? WAY : detail == 1 ? 10 : 2; }

    /**
     * One petal of the tide. {@code goal}: its place on the wing, as right, up, back of the neck, already on the right side; {@code side}: 1 or -1; {@code floor}: the ground, as up of the neck. Result: right, up, back and 0..1 of its size, zero before and after.
     * It slides over the ground, rises as a wave, stays on the wing until the light gets there, and then one of each four floats away.
     */
    public static void tide(int k, int side, double age, double lit, double gx, double gy, double gz, double floor, double[] out) {
        double t = (age - LEAVES[k]) / TAKES[k]; if (t <= 0) { out[3] = 0; return; } double s = WhiteWings.smooth(t), low = Math.min(1, t) * Math.min(1, t), curl = Math.sin(Math.PI * Math.min(1, t));
        double tx = gx + OFF_R[k] * side, ty = Math.max(floor + .05, gy + OFF_U[k]), tz = gz + OFF_B[k]; out[0] = side * FROM_R[k] * (1 - s) + tx * s; out[1] = floor + .05 + (ty - floor - .05) * low * (1.7 - .7 * low) + .25 * curl; out[2] = FROM_B[k] * (1 - s) + tz * s + curl * .9 * (k % 2 == 0 ? 1 : -.4); out[3] = Math.min(1, t * 4);
        if (lit > ALONG[k]) { double gone = age - 21 - 5 * ALONG[k]; if (k % 4 != 0) out[3] *= Math.max(0, 1 - (lit - ALONG[k]) / Math.min(1 / 6.0, 1 - ALONG[k])); else if (gone > 0) { out[0] += side * .07 * gone; out[1] = Math.max(floor + .05, out[1] + .05 * gone - .008 * gone * gone); out[3] *= Math.max(0, 1 - gone / 13); } }
    }
    /** One petal of the way of the dash, so many ticks after the bird went by: aside, over the ground, and further along the way than where it was left; the last number is its size, 0..1. */
    public static void way(int k, double t, double[] out) {
        double life = LIFE * (.62 + .38 * WhiteWings.hash(k, 81)); if (t <= 0 || t >= life) { out[3] = 0; return; } double a = 2 * Math.PI * WhiteWings.hash(k, 82), r = .25 + 1.1 * Math.sqrt(WhiteWings.hash(k, 83)), slow = (1 - Math.exp(-.30 * t)) / .30, down = Math.max(0, t - 3 - 4 * WhiteWings.hash(k, 84));
        out[0] = Math.cos(a) * (r + .11 * slow) + .12 * Math.sin(t * .21 + a); out[1] = Math.max(.04, 1.05 + Math.sin(a) * r * .72 + .035 * slow - (.055 + .035 * WhiteWings.hash(k, 85)) * down * Math.min(1, down / 7)); out[2] = (.10 + .30 * WhiteWings.hash(k, 86)) * slow; out[3] = Math.min(1, t * 1.5) * Math.min(1, (life - t) / 7);
    }
    /** One petal of a wing that falls apart, from its place: aside to both sides, and down; {@code push}: how fast the whole was going, along the way. Result: along, across, down from its place (up is positive), and size 0..1. */
    public static void shed(int k, double since, double push, double[] out) {
        double t = since - 4 * WhiteWings.hash(k, 61), life = SHED * (.60 + .40 * WhiteWings.hash(k, 62)); if (t <= 0 || t >= life) { out[3] = since >= 0 && t <= 0 && push == 0 ? .8 * Math.min(1, since) : 0; out[0] = out[1] = out[2] = 0; return; }
        double a = WhiteWings.hash(k, 63) * Math.PI * 2, slow = (1 - Math.exp(-.22 * t)) / .22, sway = .22 * Math.sin(t * .22 + a) - .22 * Math.sin(a); out[0] = Math.cos(a) * (.05 * slow + sway) + push * (.35 + .65 * WhiteWings.hash(k, 65)) * slow; out[1] = Math.sin(a) * (.05 * slow + sway); out[2] = .06 * slow - (.05 + .03 * WhiteWings.hash(k, 64)) * t * Math.min(1, t / 9); out[3] = Math.min(1, .6 + t) * Math.min(1, (life - t) / 7);
    }
    /** When the body passed by this place of the way, from the times at which it got to each block. */
    public static double passed(double[] at, double way) { int i = (int) Math.min(SenbonPolicy.HAKU_RANGE - 1, way); return at[i] + (at[i + 1] - at[i]) * (way - i); }
}
