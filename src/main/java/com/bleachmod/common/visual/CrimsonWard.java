package com.bleachmod.common.visual;

import static com.bleachmod.common.visual.CrimsonNet.*;

/**
 * Shape of the shield of Benihime, free of Minecraft types. A hexagon that bends around the front of its user and covers exactly the directions the rule stops: sixty degrees to each side of where he looks, nothing behind.
 * Places on it are {@code x} to his right and {@code y} up from its middle.
 */
public final class CrimsonWard {
    /** Reach of its corners, height of its middle, blocks in front of him in the middle and at the sides, and how thick it is. */
    public static final double REACH = 1.65, MIDDLE = 1.45, FRONT = 1.35, SIDE = REACH / Math.tan(Math.toRadians(60)), THICK = .15;
    /** Ticks for the mist to close; for it to go when its time is over; and for its pieces when it breaks. */
    public static final double FORM = 5, FADE = 9, BREAK = 16;
    private CrimsonWard() { }
    /** Blocks in front of him at this distance from the middle. */
    public static double depth(double x) { double u = Math.min(1, Math.abs(x) / REACH); return FRONT - (FRONT - SIDE) * u * u; }
    /** 1 on the edge, less inside. */
    public static double edge(double x, double y) { double flat = REACH * Math.sqrt(3) / 2; return Math.max(Math.abs(y) / flat, (Math.abs(x) * Math.sqrt(3) / 2 + Math.abs(y) / 2) / flat); }
    /** Where a blow lands: {@code right}, {@code up} and {@code ahead} say where it comes from, from the feet of the user. */
    public static void contact(double right, double up, double ahead, double[] out) {
        double x = 0, far = Math.max(.01, Math.hypot(right, ahead)), slope = right / Math.max(.05, ahead); for (int i = 0; i < 24; i++) x += (Math.max(-REACH, Math.min(REACH, slope * depth(x))) - x) * .5;
        double y = (Math.max(.3, Math.min(2.6, up)) - MIDDLE) * Math.min(1, depth(x) / far + .35), k = edge(x, y); if (k > .86) { x *= .86 / k; y *= .86 / k; } out[0] = x; out[1] = y;
    }
}
