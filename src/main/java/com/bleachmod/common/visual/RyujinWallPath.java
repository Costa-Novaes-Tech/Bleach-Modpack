package com.bleachmod.common.visual;

import static com.bleachmod.common.visual.TaimatsuPath.*;

/**
 * The wall of fire that stands up behind who releases Ryujin Jakka (ep. 371, 364 to 369 s; ep. 55, 127 to 130 s): one closed curtain on an arc, six times as tall as he is and more than twice as wide as it is tall, whose ends come a little forward. Only a drawing: it touches nothing.
 * Angles go from right behind him (0) to his sides, in degrees.
 */
public final class RyujinWallPath {
    public static final double RADIUS = 13, BACK = 2.6, HALF = 66, TALL = 11; /** For his own eyes it goes on until it is seen at both borders of the picture. */ public static final double OWN = 112, STEP = 4; public static final int COLUMNS = (int) (2 * OWN / STEP) + 1;
    private RyujinWallPath() { }
    /** How far to his right, and how far ahead of him. */
    public static double side(double a) { return RADIUS * Math.sin(Math.toRadians(a)); }
    public static double ahead(double a) { return RADIUS - BACK - RADIUS * Math.cos(Math.toRadians(a)); }
    /** How tall it is there, of its whole height, before it moves. It sinks at its ends. */
    public static double crest(double a, double half) { double q = Math.abs(a) / half; return q >= 1 ? 0 : Math.pow(1 - Math.pow(q, 6), .6); }
    public static double grown(double t) { return t <= 0 ? 0 : out(Math.min(1, t / 6)); }
    /** From whole to nothing, in the time that the release always had. */
    public static double lost(double t) { return smooth((t - 17) / 16); }
}
