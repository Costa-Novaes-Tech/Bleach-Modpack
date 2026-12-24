package com.bleachmod.common.visual;

import com.bleachmod.common.technique.SenbonPolicy;

/**
 * Shape and rhythm of the light of the Hakuteiken: two wings of energy, an arc behind the head and a flame around the waist. Pure numbers, without Minecraft.
 * A place is right, up and back of the base of the neck, in blocks. Two poses are mixed: spread in the preparation, and swept back like a diving bird in the dash.
 */
public final class WhiteWings {
    /** Streaks of light per wing, and points along each one. */
    public static final int STREAKS = 26, JOINTS = 5;
    /** Ticks from the cast: the wings start to unfold, the last streak is whole, the arc closes, the waist burns. All of it stands before the dash. */
    public static final double OPENS = 13, /** The blade lights up, from the guard to the point. */ KINDLE = 10, WHITE = 16, STREAK = 4.5, ARC = 19, WAIST = 18, WHOLE = 27; public static final int DASH = SenbonPolicy.HAKU_WINDUP;
    private static final double[][] FOLDED = {{.10, -.22, .20}, {.22, .42, .42}, {.48, .52, .52}, {.62, -.10, .46}}, SPREAD = {{.10, -.25, .20}, {.62, .85, .55}, {1.55, 1.30, .58}, {2.45, 1.52, .22}}, SWEPT = {{.10, -.10, .10}, {.78, .42, .22}, {1.12, .50, .95}, {1.22, .34, 1.75}};
    private WhiteWings() { }

    public static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    public static double hash(int i, int salt) { long h = i * 374761393L + salt * 668265263L; h = (h ^ (h >> 13)) * 1274126177L; return ((h ^ (h >> 16)) & 1023) / 1023.0; }
    /** Where along the wing this streak is born: 0 at the back, 1 at the wrist. */
    public static double along(int i) { return (i + .25 + .5 * hash(i, 3)) / STREAKS; }
    /** 0..1: how much of this streak is out. One after another, from the back outwards. */
    public static double opened(int i, double age) { return smooth((age - OPENS - along(i) * (WHOLE - OPENS - STREAK)) / STREAK); }
    /** The arm of the wing. {@code out}: right, up, back. */
    public static void arm(double u, double unfold, double sweep, double[] out) {
        double v = 1 - u, a = v * v * v, b = 3 * v * v * u, c = 3 * v * u * u, d = u * u * u;
        for (int k = 0; k < 3; k++) { double f = a * FOLDED[0][k] + b * FOLDED[1][k] + c * FOLDED[2][k] + d * FOLDED[3][k], s = a * SPREAD[0][k] + b * SPREAD[1][k] + c * SPREAD[2][k] + d * SPREAD[3][k], w = a * SWEPT[0][k] + b * SWEPT[1][k] + c * SWEPT[2][k] + d * SWEPT[3][k]; s = f + (s - f) * unfold; out[k] = s + (w - s) * sweep; }
    }
    /**
     * One streak as a chain of points, each with its half width: {@code out} holds {@link #JOINTS} times right, up, back, half width. They fan from straight down, by the body, to outwards, at the wrist; their lengths are uneven, and they bend like a flame.
     * {@code grown}: 0..1 of its length. {@code sway}: in radians, how far the end is from its place.
     */
    public static void streak(int i, double unfold, double sweep, double grown, double sway, double[] out) {
        double u = along(i), turn = Math.toRadians(-86 + 110 * Math.pow(u, 1.25) + 7 * (hash(i, 5) - .5)) - (1 - grown) * .7, uneven = .74 + .42 * hash(i, 7), open = (.95 + 1.75 * Math.sin(Math.PI * (.08 + .80 * u))) * uneven, swept = (1.35 + 1.15 * u) * (.70 + .55 * hash(i, 7));
        double length = (open + (swept - open) * sweep) * grown, thick = (.13 + .06 * Math.sin(Math.PI * u)) * (.6 + .4 * grown); arm(u, unfold, sweep, out); double r = out[0], y = out[1], b = out[2];
        double down = -.42 + .50 * u + .16 * (hash(i, 9) - .5), side = .10 + .16 * u, l = Math.sqrt(down * down + side * side + 1);
        for (int j = JOINTS - 1; j >= 0; j--) {
            double s = j / (double) (JOINTS - 1), a = turn - .34 * s * s + sway * s, x1 = Math.cos(a), y1 = Math.sin(a), z1 = .10 + .10 * s; double x = x1 + (side / l - x1) * sweep, up = y1 + ((down + .10 * s * s + sway * s * .5) / l - y1) * sweep, back = z1 + (1 / l - z1) * sweep;
            out[j * 4] = r + x * length * s; out[j * 4 + 1] = y + up * length * s; out[j * 4 + 2] = b + back * length * s; out[j * 4 + 3] = thick * (s < .3 ? .7 + s : 1 - Math.pow((s - .3) / .7, 1.5));
        }
    }
    /** The arc behind the head: from both ends to the top. {@code f}: 0..1 along it. Result: right, up, back, half width; a negative width where it is not drawn yet. */
    public static final double ARC_RADIUS = .66;
    public static void arc(double f, double closed, double[] out, int at) {
        double way = (f - .5) * 2, a = Math.toRadians(90 - way * 124); out[at] = Math.cos(a) * ARC_RADIUS; out[at + 1] = .40 + Math.sin(a) * ARC_RADIUS; out[at + 2] = .30; out[at + 3] = Math.abs(way) < 1 - closed ? -1 : .052 * Math.pow(Math.max(0, 1 - way * way), .45);
    }
    /** Fraction of the way of the dash that the body has done on screen, so many ticks after it began. */
    public static double travelled(double ticks) { return Math.max(0, Math.min(1, ticks / SenbonPolicy.HAKU_DASH_TICKS)); }
}
