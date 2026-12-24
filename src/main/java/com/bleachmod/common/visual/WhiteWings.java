package com.bleachmod.common.visual;

import com.bleachmod.common.technique.SenbonPolicy;

/**
 * Shape and rhythm of the light of the Hakuteiken: two wings made of loose lances of light, two long tails from the waist, a breast in V and a golden arc behind the head. Pure numbers, without Minecraft.
 * A place is right, up and back of the base of the neck, in blocks. Two poses are mixed: spread in the preparation, and swept back in the dash, where they are the wings of the {@link LightBird}.
 */
public final class WhiteWings {
    /** Lances per wing, by kind: long ones, a shorter layer over their roots, loose ones between the ends, and a few by the head. Points along each one. */
    public static final int LONG = 10, SHORT = 9, LOOSE = 8, CROWN = 3, STREAKS = LONG + SHORT + LOOSE + CROWN, JOINTS = 5, TAILS = 4, TAIL_JOINTS = 8;
    /** Ticks from the cast: the wings start to unfold, the last lance is whole, the arc closes, the tails and the breast. All of it stands before the dash. */
    public static final double OPENS = 13, /** The blade lights up, from the guard to the point. */ KINDLE = 10, WHITE = 16, STREAK = 5, ARC = 19, WAIST = 17, WHOLE = 27; public static final int DASH = SenbonPolicy.HAKU_WINDUP;
    private WhiteWings() { }
    /** With less detail far away: one lance of each so many, one point of each so many, strands per tail and points of the arc. */
    public static int step(int detail) { return detail == 2 ? 5 : detail + 1; }
    public static int joint(int detail) { return detail == 2 ? 2 : 1; }
    public static int tails(int detail) { return detail == 0 ? TAILS : 1; }
    public static int arcs(int detail) { return detail == 0 ? 33 : detail == 1 ? 17 : 7; }

    public static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    public static double hash(int i, int salt) { long h = i * 374761393L + salt * 668265263L; h = (h ^ (h >> 13)) * 1274126177L; return ((h ^ (h >> 16)) & 1023) / 1023.0; }
    /** Angle over the horizontal, distance of the root, length, half width and depth of each lance, open; then the same lance in the bird: its way and its root. */
    private static final double[] ANGLE = new double[STREAKS], FROM = new double[STREAKS], LENGTH = new double[STREAKS], HALF = new double[STREAKS], DEEP = new double[STREAKS], WAY_R = new double[STREAKS], WAY_U = new double[STREAKS], ROOT_R = new double[STREAKS], ROOT_U = new double[STREAKS], ROOT_B = new double[STREAKS], FLY = new double[STREAKS], WIDER = new double[STREAKS];
    static {
        for (int i = 0; i < STREAKS; i++) {
            int kind = kind(i), n = kind == 0 ? LONG : kind == 1 ? SHORT : kind == 2 ? LOOSE : CROWN, k = kind == 0 ? i : kind == 1 ? i - LONG : kind == 2 ? i - LONG - SHORT : i - LONG - SHORT - LOOSE; double v = k / (n - 1.0), a = hash(i, 5) - .5, b = hash(i, 7), c = hash(i, 9) - .5; boolean high;
            ANGLE[i] = kind == 0 ? 10 + 50 * v + 3 * a : kind == 1 ? 17 + 52 * v + 4 * a : kind == 2 ? 12 + 46 * ((k * 5 % n) / (n - 1.0)) + 4 * a : 66 + 13 * v;
            FROM[i] = kind == 0 ? .42 + .22 * b : kind == 1 ? .30 + .25 * b : kind == 2 ? 2.2 + 1.5 * ((k * 3 % n) / (n - 1.0)) + .3 * a : .34;
            LENGTH[i] = kind == 0 ? 2.75 + 1.0 * Math.sin(Math.PI * (.15 + .62 * v)) + .7 * a : kind == 1 ? 1.35 + .85 * b : kind == 2 ? .75 + .6 * b : 1.0 + .5 * b;
            HALF[i] = kind == 0 ? .160 + .035 * b : kind == 1 ? .135 + .03 * b : kind == 2 ? .065 + .035 * b : .065; DEEP[i] = (kind == 1 ? .26 : .34) + .22 * c;
            // in the bird: a low group, long, and over a gap a high one, short
            double w = kind == 2 ? (k * 5 % n) / (n - 1.0) : v; high = w > .60; double side = high ? .62 - .25 * (w - .60) / .40 : .92 - .22 * w / .60, up = high ? .92 + .26 * (w - .60) / .40 : .20 + .42 * w / .60; WAY_R[i] = kind == 3 ? .30 : side + .08 * a; WAY_U[i] = kind == 3 ? .95 : up + .06 * c; WIDER[i] = kind == 3 ? 1 : high ? 1.2 : 1.4;
            FLY[i] = kind == 0 ? (high ? 3.0 + .4 * a : 4.9 - 1.0 * v + .7 * a) : kind == 1 ? (high ? 1.6 : 2.5) + .8 * b : kind == 2 ? .8 + .5 * b : 1.0; double slip = kind == 2 ? (high ? 2.0 : 3.0) + .9 * b : 0, l = Math.sqrt(WAY_R[i] * WAY_R[i] + WAY_U[i] * WAY_U[i] + 1);
            ROOT_R[i] = (kind == 3 ? .16 : .26) + WAY_R[i] / l * slip; ROOT_U[i] = (kind == 3 ? .30 : .12 + .16 * w) + WAY_U[i] / l * slip; ROOT_B[i] = (kind == 3 ? -.40 : kind == 1 ? -.05 + .25 * (1 - v) : .05 + .55 * (1 - w)) + slip / l;
        }
    }
    /** 0..1: how far up the wings are: first the petals, and the light in the same place. */
    public static double raised(double age) { return smooth((age - OPENS + 4) / 9); }
    /** 0: long, 1: short, 2: loose, 3: by the head. */
    public static int kind(int i) { return i < LONG ? 0 : i < LONG + SHORT ? 1 : i < LONG + SHORT + LOOSE ? 2 : 3; }
    /** 0..1: how much of this lance is out. From the breast outwards: the ones by the head, the short ones, the long ones, the loose ones. */
    public static double opened(int i, double age) { int kind = kind(i); double first = kind == 3 ? .1 : kind == 1 ? .15 : kind == 0 ? .30 : .70; return smooth((age - OPENS - (first + .30 * hash(i, 3)) * (WHOLE - OPENS - STREAK)) / STREAK); }
    /**
     * One lance as a chain of points, each with its half width: {@code out} holds {@link #JOINTS} times right, up, back, half width.
     * {@code unfold}: 0 low, 1 raised. {@code grown}: 0..1 of its length. {@code sway}: in radians, how far the end is from its place.
     */
    public static void streak(int i, double unfold, double sweep, double grown, double sway, double[] out) {
        boolean loose = kind(i) == 2; double a = Math.toRadians(ANGLE[i] - 46 * (1 - unfold)), cos = Math.cos(a), sin = Math.sin(a), open = 1 - sweep, l = Math.sqrt(WAY_R[i] * WAY_R[i] + WAY_U[i] * WAY_U[i] + 1), wr = WAY_R[i] / l, wu = WAY_U[i] / l, wb = 1 / l;
        double r0 = cos * FROM[i] * open + ROOT_R[i] * sweep, u0 = (-.42 + sin * FROM[i]) * open + ROOT_U[i] * sweep, b0 = (.20 + DEEP[i] * FROM[i]) * open + ROOT_B[i] * sweep, length = (LENGTH[i] + (FLY[i] - LENGTH[i]) * sweep) * grown, half = HALF[i] * (.5 + .5 * grown) * (1 + (WIDER[i] - 1) * sweep), bend = (loose ? .10 : .22) * open;
        for (int j = 0; j < JOINTS; j++) {
            double s = j / (JOINTS - 1.0), d = length * s, curl = bend * (s * s - .35 * s) + sway * s, x = cos + sin * curl, y = sin - cos * curl, z = DEEP[i] + .10 * s;
            out[j * 4] = r0 + (x * open + wr * sweep) * d; out[j * 4 + 1] = u0 + (y * open + (wu + sway * s * .5 - .05 * s * sweep) * sweep) * d; out[j * 4 + 2] = b0 + (z * open + wb * sweep) * d;
            out[j * 4 + 3] = half * (loose ? Math.pow(Math.sin(Math.PI * (.06 + .94 * Math.pow(s, .8))), .8) : j == 0 ? .35 : j == JOINTS - 1 ? 0 : 1 - Math.pow((s - .25) / .75, 1.7));
        }
    }
    /** One strand of a tail, from the waist down and outwards, or straight behind the bird: the first is the thick one. {@link #TAIL_JOINTS} points. {@code floor}: the lowest place allowed. */
    public static void tail(int i, double unfold, double sweep, double grown, double wave, double floor, double[] out) {
        double off = i == 0 ? 0 : hash(i, 33) - .5, from = i == 0 ? 0 : .10 + .20 * i, reach = (i == 0 ? 1 : .55 + .14 * i) * (.72 + .28 * unfold), half = i == 0 ? .125 : .05 + .02 * hash(i, 35), open = 1 - sweep;
        for (int j = 0; j < TAIL_JOINTS; j++) {
            double s = j / (TAIL_JOINTS - 1.0), t = (from + s * (reach - from)) * grown, h = 1 - t, x = 2 * h * t * 1.30 + t * t * 3.35, y = h * h * -.55 + 2 * h * t * -.62 + t * t * -1.62, z = h * h * .20 + 2 * h * t * .55 + t * t * 1.15, thin = i == 0 ? 0 : .16 * off * Math.sin(Math.PI * s) + .10 * off;
            double sway = wave * t * Math.sin(3.4 * t + i); out[j * 4] = (.16 + x + thin * .5) * open + (.13 + .20 * t + .5 * off * t + sway * .5) * sweep; out[j * 4 + 1] = Math.max(floor, (y + thin + sway) * open + (-.06 - .42 * t + .5 * off * t * t + sway * .5) * sweep); out[j * 4 + 2] = z * open + (1.35 + 5.2 * t) * sweep;
            out[j * 4 + 3] = half * (j == 0 ? (i == 0 ? .8 : .1) : j == TAIL_JOINTS - 1 ? 0 : 1 - .75 * s * s) * (.4 + .6 * grown);
        }
    }
    /** The breast in V, one side: from the root of the wing to a point under the waist. Three points; {@code front}: before or behind the body. */
    public static void breast(boolean front, int layer, double grown, double[] out) {
        for (int j = 0; j < 3; j++) { double s = j / 2.0 * grown; out[j * 4] = (.46 - layer * .13) * (1 - s) + .02; out[j * 4 + 1] = (-.12 - .20 * layer) + (-1.06 + .16 * layer) * s; out[j * 4 + 2] = (front ? -.30 : .24) * (1 - .15 * s); out[j * 4 + 3] = (j == 0 ? .06 : j == 1 ? .13 : .03) * (1 - .25 * layer) * grown; }
    }
    /** The arc behind the head: from both ends to the top. {@code f}: 0..1 along it. Result: right, up, back, half width; a negative width where it is not drawn yet. */
    public static final double ARC_RADIUS = .80;
    public static void arc(double f, double closed, double[] out, int at) {
        double way = (f - .5) * 2, a = Math.toRadians(90 - way * 146); out[at] = Math.cos(a) * ARC_RADIUS; out[at + 1] = .30 + Math.sin(a) * ARC_RADIUS; out[at + 2] = .30; out[at + 3] = Math.abs(way) < 1 - closed ? -1 : .029 * Math.pow(Math.max(0, 1 - way * way), .4);
    }
    /** Fraction of the way of the dash that the body has done on screen, so many ticks after it began. */
    public static double travelled(double ticks) { return Math.max(0, Math.min(1, ticks / SenbonPolicy.HAKU_DASH_TICKS)); }
}
