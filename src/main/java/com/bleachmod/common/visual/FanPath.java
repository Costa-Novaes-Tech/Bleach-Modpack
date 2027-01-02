package com.bleachmod.common.visual;

import static com.bleachmod.common.visual.TaimatsuPath.*;

/**
 * Where the fire of the Leque is (ep. 367, 35 to 37 s: it is born behind him, passes over, curls and takes the whole hall). The rule is a front that goes from his right to his left, ten degrees on each tick from the 6th to the 20th, up to 14 blocks and 3 up and down; this follows it and never changes it.
 * Angles are in degrees from where he looked when he called it: his right is negative. What is over three blocks, and what is behind the front, is only what is left of the flame.
 */
public final class FanPath {
    public static final double FIRST = 6, LAST = 20, FROM = -70, STEP = 10, REACH = 14, HIGH = 3, CLEAN = 1.7; /** The rule takes whoever is this close to its front. */ public static final double WINDOW = Math.toDegrees(Math.acos(.975));
    /** Ticks after which nothing burns any more, and until nothing at all is left of it. */ public static final int BURNS = 42, ENDS = 62; /** The first and the last place that is looked at, in degrees, and how far one is from the next. */ public static final double RIGHT = -140, LEFT = 100, GRID = 5; public static final int COLUMNS = (int) ((LEFT - RIGHT) / GRID) + 1;
    /** The three walls that stay behind the front, each as far and as tall as the last one is not: a fan, and over the low ones he sees whom it took. */ public static final double[] ARC = {6.4, 10.2, 14.2}, WALLS = {1.0, 1.9, 10.0}, HOLD = {3, 4, 9}, FALL = {5, 7, 12};
    private FanPath() { }

    /** The first angle that is hurt on this tick: the white roll is there. Before the 6th tick it comes from behind his shoulder and hurts nobody; after the 20th it closes and tears. */
    public static double edge(double t) {
        double first = FROM + WINDOW, last = first + (LAST - FIRST) * STEP; if (t < FIRST) { double k = clamp((t - 2) / (FIRST - 2)); return first - 78 * (1 - k * k); } return t <= LAST ? first + (t - FIRST) * STEP : last + 13 * out((t - LAST) / 7);
    }
    /** Ticks since the front passed over that angle; less than 0 before it does. */
    public static double since(double angle, double t) { double first = FROM + WINDOW; return angle < first ? t - FIRST + (angle < first - 8 ? -99 : 0) : t - FIRST - (angle - first) / STEP; }
    /** How tall the roll is there: over his head beside him, and at its far end five times as tall as he is (ep. 367: it goes out of the picture). Only its first {@link #HIGH} blocks hurt. */
    public static double crest(double r) { return 2.9 + 6.9 * Math.pow(clamp((r - CLEAN) / (REACH - CLEAN)), 1.15); }
    /** How thick it is there; it does not get as thick as it gets tall, or it would hide what is behind its front. */
    public static double thick(double r) { return 2.5 + 3.3 * clamp((r - CLEAN) / (REACH - CLEAN)); }
    /** How much of the roll there is. */
    public static double grown(double t) { return smooth((t - 2) / 4); }
    public static double lost(double t) { return smooth((t - LAST) / 8); }
    /** How tall a wall is, of its whole height, so many ticks after the front. */
    public static double wall(int i, double since) { return since <= 0 ? 0 : out(Math.min(1, since / 2.6)) * (1 - smooth((since - HOLD[i]) / FALL[i])); }
    /** Cut of the roll, from its foot behind (0) over its top and round into itself (1): how far ahead of its middle and how high, in its own heights. */
    public static void cut(double s, double[] to) {
        if (s < .46) { double u = s / .46; to[0] = -1.30 + 1.22 * Math.pow(u, .78); to[1] = .995 * Math.pow(u, 1.25); return; } double q = (s - .46) / .54, a = Math.toRadians(100 - 300 * q), r = .34 - .17 * q; to[0] = -.02 + r * Math.cos(a); to[1] = .66 + r * Math.sin(a);
    }
    /** The most it goes ahead of its middle, in its own heights. */ public static final double AHEAD = .30;
}
