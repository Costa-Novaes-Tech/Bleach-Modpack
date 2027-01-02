package com.bleachmod.common.visual;

import static com.bleachmod.common.visual.TaimatsuPath.*;

/**
 * Where the lance of the Rajada is (ep. 372, 51.5 to 54.1 s: the point of his sword touches the ground, one line of light is laid before him, and a lance of fire runs along it and bursts). The rule is a front that goes straight ahead, one block on each tick from the 6th to the 14th, and takes whoever is less than a block from it; this follows it and never changes it.
 */
public final class LancePath {
    public static final double FIRST = 6, LAST = 14, REACH = 8, /** How far from its middle the rule takes somebody, to each side and ahead. */ SIDE = 1, HIGH = 2;
    /** The point of the sword is on the ground from here on; the line is laid; the last of it is gone. */ public static final double TOUCHES = 3, LINE = 4.4; public static final int ENDS = 46;
    private LancePath() { }
    /** How far its point is on this tick, or where it stopped. */
    public static double tip(double t, double far) { return Math.min(Math.max(0, t - FIRST) + .9, far); }
    public static double tip(double t) { return tip(t, REACH + .9); }
    /** How far the line has gone: all of its way in little more than a tick. */
    public static double line(double t, double far) { return far * out((t - LINE) / 1.3); }
    /** How long the lance is: it leaves his sword and only then has its whole length. */
    public static double body(double t, double far) { return Math.min(6.6, tip(t, far) + .2) * (1 - .55 * smooth((t - arrives(far)) / 3)); }
    /** The tick on which it gets there. */
    public static double arrives(double far) { return FIRST + Math.max(0, Math.min(REACH + .9, far) - .9); }
    /** How much of the lance is gone. */
    public static double lost(double t, double far) { return smooth((t - arrives(far) - .6) / 4); }
    /** How open the star is, and how much of it is gone, so many ticks after it was struck. */
    public static double star(double since) { return since <= 0 ? 0 : out(since / 3.2); }
    public static double starLost(double since) { return smooth((since - 2.4) / 5); }
}
