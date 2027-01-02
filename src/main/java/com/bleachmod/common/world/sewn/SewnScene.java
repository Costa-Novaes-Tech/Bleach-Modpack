package com.bleachmod.common.world.sewn;

/** The two scenes of the sewn world as numbers over time, in ticks, the same for the server and for what is drawn. */
public final class SewnScene {
    /** Two cloths fall out of the dark, a hand takes the edge of one of them, and she comes out. */
    public static final int ARRIVAL = 124;
    /** The needle leaves, the thread runs out of its holes and the sky opens. */
    public static final int NAME = 80;
    /** Nobody sees her being put there: the cloths are closed. */
    public static final int BORN = 28;
    /** From here on she stands at her place and holds the thread. */
    public static final int THERE = 98;
    /** Her hand has the edge of the cloth, and lets it go when she comes out. */
    public static final int HELD = 50, OUT = 64;
    /** Where the cloths stand and where she stops, from the middle of the place. */
    public static final double CLOTH_X = 0, CLOTH_Z = -9.6, SPOT_X = -2.2, SPOT_Z = -5;
    /** From the middle of the cloths to their front, and to where she waits behind it. */
    public static final double CLOTH_DEEP = 1.6, WAIT = 1.12, ASIDE = -.15;
    /** How far each half of the sky goes to its side, in radians. */
    public static final double DOOR = .74;
    private SewnScene() { }

    public static double clamp(double t) { return t < 0 ? 0 : t > 1 ? 1 : t; }
    public static double smooth(double t) { t = clamp(t); return t * t * (3 - 2 * t); }

    // ---- arrival ----
    /** 0..1: how far down the cloths have come. At the end they are drawn up again. */
    public static double tall(double t) { double fall = clamp(t / 20); return fall * fall * (2 - fall) * (1 - smooth((t - 98) / 24)); }
    /** Half of the opening at the floor, in blocks: a line of light, wide enough for a hand, pulled a little, and then room for her. */
    public static double slit(double t) { return .40 * smooth((t - 32) / 9) + .22 * smooth((t - 52) / 10) + .73 * smooth((t - 61) / 9); }
    /** 0..1: how far she has come from behind the cloth to her place. */
    public static double way(double t) { return smooth((t - OUT) / (double) (THERE - OUT - 2)); }
    /** Where she is, from the middle of the place: close behind the cloth first, straight out of it, then to her side of the seam. */
    public static double x(double t) { double w = way(t), wait = CLOTH_X + ASIDE * smooth((t - 32) / 9); return wait + (SPOT_X - wait) * w * w; }
    public static double z(double t) { double wait = CLOTH_Z + .3 + (WAIT - .3) * smooth((t - 32) / 9); return wait + (SPOT_Z - wait) * way(t); }

    // ---- the name ----
    /** 0..1: how far the needle is out of the floor and up. Nothing lifts it before the thread does. */
    public static double lift(double t) { return smooth((t - 34) / 26); }
    /** 0..1: how much of the stitch {@code i} of {@code n} has been pulled out, one after the other from the needle to the top of the sky. */
    public static double loose(int i, int n, double t) { return smooth((t - 20 - 23.0 * i / Math.max(1, n)) / 2.5); }
    /** 0..1: how open the sky is at that height: 0 at the floor, 1 at the top. It opens from below. */
    public static double door(double height, double t) { return smooth((t - 28 - 16 * height) / 34); }
}
