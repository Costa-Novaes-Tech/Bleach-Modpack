package com.bleachmod.common.visual;

/**
 * Where the fire of the Taimatsu is on each tick (ep. 226, 232 to 239 s, from outside; ch. 339, from inside): it stands up as a wall that opens from the clean circle to its border, closes in a ball of bands, turns as a barrel, and at the end lets go of the ground and climbs as a cone.
 * The rule is a ring from {@link #CLEAR} to {@link #BORDER} blocks around its owner, {@link #TALL} high, for {@link #LASTS} ticks, and hurts from the first: this only draws it. One function moves all of it: bands, tongues and embers ask it where they are. No client here.
 */
public final class TaimatsuPath {
    public static final double CLEAR = 3, BORDER = 9, TALL = 10;
    public static final int LASTS = 200, GOES = 24, EVERY = 10, BANDS = 6;
    /** Turns from the ground to the top, ticks of one turn, and blocks it climbs as it goes. */
    private static final double RISE = .50, TURN = 30, CLIMB = 8;
    private TaimatsuPath() { }

    public static double clamp(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    public static double smooth(double v) { v = clamp(v); return v * v * (3 - 2 * v); }
    public static double out(double v) { v = 1 - clamp(v); return 1 - v * v * v; }
    public static double chance(double k) { double q = Math.sin(k * 12.9898 + 4.1) * 43758.5453; return q - Math.floor(q); }
    private static double line(double t, double[] at, double[] to) { if (t <= at[0]) return to[0]; for (int i = 1; i < at.length; i++) if (t <= at[i]) return to[i - 1] + (to[i] - to[i - 1]) * (t - at[i - 1]) / (at[i] - at[i - 1]); return to[to.length - 1]; }

    /** How high it is, under this ceiling (from the feet; more than it needs when there is none). */
    public static double height(double t, double roof) { return Math.min(Math.max(1.2, roof), line(t, new double[]{0, 1, 4, 12}, new double[]{2.2, 3.3, 5.2, 11.3})); }
    /** 0 while it stands, 1 when nothing is left. */
    public static double gone(double t, double end) { return clamp((t - end) / GOES); }
    /** Distance from the middle at the height q, 0 ground and 1 top, when it is so {@code tall}: under a low ceiling there is no room for a ball, and it is a wall from the ground to it. */
    public static double radius(double q, double tall, double t, double end) {
        double ball = 8.8 * Math.sqrt(Math.max(.10, Math.min(1, 1 - Math.pow((q - .46) / .62, 2)))), barrel = q < .4 ? 8.8 - 1.9 * Math.pow((.4 - q) / .4, 2) : 8.8 - 1.5 * Math.pow((q - .4) / .6, 2), m = smooth((t - 9) / 7), wall = Math.max(1 - smooth((t - 5) / 8), smooth((7 - tall) / 3)), r = (ball * (1 - m) + barrel * m) * (1 - wall) + (7.9 + .9 * clamp(q)) * wall, g = .48 + .52 * out(t / 4), k = gone(t, end);
        return (3.3 + (r - 3.3) * g) * (1 - .90 * Math.pow(k, .65) * (1 - .52 * clamp(q)));
    }
    /** What one band needs to know of a place along it; then {@link #at} gives any point across it. */
    public static final class Ring { public double q, height, turn, sway; double cos, sin, k; }
    /** The middle of the band i at s (0 ground, 1 top). {@code calm}: how fast time goes, for who asked for less motion. */
    public static void ring(double s, int i, double t, double calm, double end, double roof, Ring o) {
        int pair = i / 2, half = i % 2; double spin = t * calm, psi = 2 * Math.PI * (1.1 * s + spin / 90) + Math.PI * half + pair * 1.9, h = height(t, roof), a = Math.atan2(h * 1.1, 2 * Math.PI * RISE * 8.3);
        o.height = h; o.q = -.05 + 1.10 * s; o.turn = 2 * Math.PI * (pair / 3.0 + RISE * s + spin / TURN) + Math.toRadians(29) * Math.cos(psi); o.sway = .60 * Math.sin(psi); o.cos = Math.cos(a); o.sin = Math.sin(a); o.k = gone(t, end);
    }
    /** x, height and z from the middle, {@code across} blocks up the band and {@code away} blocks outwards. The bands climb to the right of who looks from outside, as on screen. */
    public static void at(Ring o, double across, double away, double t, double end, double[] to) {
        double z = o.q * o.height + across * o.cos, r = radius(z / o.height, o.height, t, end) + o.sway + away, a = o.turn - across * o.sin / Math.max(1, r); to[0] = r * Math.cos(a); to[1] = z * (1 + .35 * o.k) + CLIMB * Math.pow(o.k, 1.5); to[2] = -r * Math.sin(a);
    }
    /** The blow, on the tick of the rule: a lighter tone that climbs from the ground to the top in 4 ticks. */
    public static double wave(double y, double height, double t) { double f = t % EVERY; return t < 0 || t >= LASTS || f > 4.5 ? 0 : .62 * Math.exp(-Math.pow((y - height * (f + .3) / 4.3) / (.11 * height + .25), 2)); }
    /** How open it is for who is inside: a window at the height of what he aims at, and over it the fire closes in an arch, as in ch. 339. */
    public static double window(double y, double height) { double tall = Math.min(3.6, height * .62); return .30 + .52 * smooth((tall + .9 - y) / 1.6) * smooth((y + .5) / .6); }
    /** How far it has torn at the height q: the foot goes first. */
    public static double torn(double q, double t, double end) { return clamp(Math.pow(gone(t, end), 1.25) * 1.50 - .50 * clamp(q)); }
    /** Ticks the place q of it comes after the feet of its owner: the foot follows at once, the top leans behind. */
    public static double late(double q) { return 2 + 4 * clamp(q); }
}
