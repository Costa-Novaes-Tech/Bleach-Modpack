package com.bleachmod.common.world.sewn;

/** The two scenes of the sewn world as numbers over time, in ticks, the same for the server and for what is drawn. */
public final class SewnScene {
    /** Two cloths rise out of nothing, close, open in front, and she comes out. */
    public static final int ARRIVAL = 112;
    /** The needle leaves, the thread runs out of its holes and the sky opens. */
    public static final int NAME = 80;
    /** Nobody sees her being put there: the cloths are closed. */
    public static final int BORN = 28;
    /** From here on she stands at her place and holds the thread. */
    public static final int THERE = 88;
    /** Where the cloths stand and where she stops, from the middle of the place. */
    public static final double CLOTH_X = 0, CLOTH_Z = -9.6, SPOT_X = -2.4, SPOT_Z = -6.2;
    /** How far each half of the sky goes to its side, in radians. */
    public static final double DOOR = .74;
    private SewnScene() { }

    public static double clamp(double t) { return t < 0 ? 0 : t > 1 ? 1 : t; }
    public static double smooth(double t) { t = clamp(t); return t * t * (3 - 2 * t); }

    // ---- arrival ----
    /** 0..1: how tall the cloths are. They go back into the floor at the end. */
    public static double tall(double t) { return smooth(t / 24) * (1 - smooth((t - 86) / 24)); }
    /** 0..1: how open they are in front. First a slit, as long as a breath, then all of it. */
    public static double slit(double t) { return .10 * smooth((t - 32) / 6) + .90 * smooth((t - 42) / 20); }
    /** 0..1: how far she has come. */
    public static double way(double t) { return smooth((t - 50) / 36); }

    // ---- the name ----
    /** 0..1: how far the needle is out of the floor and up. */
    public static double lift(double t) { return smooth(t / 40); }
    /** 0..1: how much of the stitch {@code i} of {@code n} has been pulled out, one after the other from the needle to the top of the sky. */
    public static double loose(int i, int n, double t) { return smooth((t - 8 - 38.0 * i / Math.max(1, n)) / 7); }
    /** 0..1: how open the sky is at that height: 0 at the floor, 1 at the top. It opens from below. */
    public static double door(double height, double t) { return smooth((t - 28 - 16 * height) / 34); }
}
