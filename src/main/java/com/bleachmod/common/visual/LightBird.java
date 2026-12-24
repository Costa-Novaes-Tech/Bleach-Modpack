package com.bleachmod.common.visual;

/**
 * The bird of light of the dash of the Hakuteiken: a closed body around the swordsman, with a hooked beak on the blade, eyes, a crest and a rump from which the tails leave. The wings are the ones of {@link WhiteWings}, swept back. Pure numbers, without Minecraft.
 * A place is right, up and back of a point {@link #HEIGHT} over the feet, in blocks: the beak is at negative back.
 */
public final class LightBird {
    /** Cross sections from the point of the beak to the rump, and corners of each one. */
    public static final int RINGS = 12, SIDES = 10; public static final double HEIGHT = .95, BEAK = -1.98, /** How high the point of the beak is. */ POINT = -.24;
    /** The bird is whole when the dash begins, and comes apart as soon as it ends. */
    public static final double BORN = 27, WHOLE = 30.3, GONE = 3.5;
    //                                  point  hook   bridge  brow   eyes   crown  nape   breast  back   belly  thigh  rump
    private static final double[] BACK = {BEAK, -1.86, -1.62, -1.40, -1.14, -.84, -.50, -.10, .36, .84, 1.30, 1.86},
            MID = {POINT, -.11, .03, .12, .17, .17, .10, -.04, -.12, -.12, -.06, .02}, UP = {.0, .06, .10, .17, .27, .30, .27, .40, .47, .40, .25, .02}, DOWN = {.0, .035, .09, .17, .24, .26, .26, .40, .50, .42, .24, .02}, WIDE = {.0, .035, .08, .15, .26, .29, .24, .40, .50, .43, .26, .03};
    /** Corners as right, up, back, and the way out of the body at each one. */
    public static final double[] MESH = new double[RINGS * SIDES * 3], OUT = new double[RINGS * SIDES * 3];
    static {
        for (int i = 0; i < RINGS; i++) for (int j = 0; j < SIDES; j++) { int o = (i * SIDES + j) * 3; place(i, angle(j), 0, MESH, o); }
        for (int i = 0; i < RINGS; i++) for (int j = 0; j < SIDES; j++) {
            int o = (i * SIDES + j) * 3, a = Math.max(0, i - 1) * SIDES, b = Math.min(RINGS - 1, i + 1) * SIDES, p = i * SIDES + (j + 1) % SIDES, q = i * SIDES + (j + SIDES - 1) % SIDES; double[] t = new double[3], s = new double[3];
            for (int k = 0; k < 3; k++) { t[k] = MESH[(b + j) * 3 + k] - MESH[(a + j) * 3 + k]; s[k] = MESH[p * 3 + k] - MESH[q * 3 + k]; }
            double x = s[1] * t[2] - s[2] * t[1], y = s[2] * t[0] - s[0] * t[2], z = s[0] * t[1] - s[1] * t[0], l = Math.sqrt(x * x + y * y + z * z);
            if (i == 0 || l < 1e-9) { x = Math.cos(angle(j)) * .5; y = Math.sin(angle(j)) * .5; z = i == 0 ? -1 : 1; l = Math.sqrt(x * x + y * y + z * z); } OUT[o] = x / l; OUT[o + 1] = y / l; OUT[o + 2] = z / l;
        }
    }
    private LightBird() { }
    /** 0 near, 1 further, 2 far. */
    public static int detail(double away) { return away < 18 ? 0 : away < 36 ? 1 : 2; }
    /** With less detail far away, one ring and one side of the body each so many. */
    public static int coarse(int detail) { return detail == 2 ? 2 : 1; }
    /** Whether the body of the swordsman gives its place to the bird: it is not drawn, because the legs do not fit inside. Only the sword still is. */
    public static boolean hides(double grown) { return grown > .45; }
    /** The most pieces that the wings, the tails, the arc and the bird take together, petals and glow apart: each strip has its outline. */
    public static int most(int detail) {
        int lances = (WhiteWings.STREAKS + WhiteWings.step(detail) - 1) / WhiteWings.step(detail), pieces = (WhiteWings.JOINTS - 1) / WhiteWings.joint(detail), tails = WhiteWings.tails(detail) * (detail == 2 ? 1 : WhiteWings.TAIL_JOINTS - 1), feathers = detail == 2 ? 0 : 2 * (2 * PLUME_COUNT * (PLUME_JOINTS - 1) + 2) + 2 * (EYE - 1); return 2 * 2 * lances * pieces + 2 * 2 * tails + 2 * (WhiteWings.arcs(detail) - 1) + 2 * ((RINGS - 1) / coarse(detail)) * (SIDES / coarse(detail)) + feathers;
    }
    public static double back(int ring) { return BACK[ring]; }
    private static double angle(int j) { return 2 * Math.PI * (j + .5) / SIDES; }
    private static void place(int ring, double a, double more, double[] out, int o) { double s = Math.sin(a); out[o] = Math.cos(a) * (WIDE[ring] + more); out[o + 1] = MID[ring] + s * ((s > 0 ? UP[ring] : DOWN[ring]) + more); out[o + 2] = BACK[ring]; }
    /** A place on the skin: so far back, at this angle around (0: right side, a quarter: top), so far over it. */
    public static void skin(double back, double angle, double over, double[] out, int o) {
        int i = 0; while (i < RINGS - 2 && BACK[i + 1] < back) i++; double f = Math.max(0, Math.min(1, (back - BACK[i]) / (BACK[i + 1] - BACK[i]))), s = Math.sin(angle), r = WIDE[i] + (WIDE[i + 1] - WIDE[i]) * f, m = MID[i] + (MID[i + 1] - MID[i]) * f, u = UP[i] + (UP[i + 1] - UP[i]) * f, d = DOWN[i] + (DOWN[i + 1] - DOWN[i]) * f;
        out[o] = Math.cos(angle) * (r + over); out[o + 1] = m + s * ((s > 0 ? u : d) + over); out[o + 2] = back;
    }
    /** Whether this place is inside the body, so what is there cannot be seen. */
    public static boolean covers(double right, double up, double back) { return back >= BACK[0] && back <= BACK[RINGS - 1] && near(right, up, back, 0); }
    /** Whether this place is inside the body, or closer to it than so much. */
    public static boolean near(double right, double up, double back, double room) {
        if (back < BACK[0] - room || back > BACK[RINGS - 1] + room) return false; double b = Math.max(BACK[0], Math.min(BACK[RINGS - 1], back)); int i = 0; while (i < RINGS - 2 && BACK[i + 1] < b) i++; double f = (b - BACK[i]) / (BACK[i + 1] - BACK[i]), r = WIDE[i] + (WIDE[i + 1] - WIDE[i]) * f + room, y = up - MID[i] - (MID[i + 1] - MID[i]) * f, h = room + (y > 0 ? UP[i] + (UP[i + 1] - UP[i]) * f : DOWN[i] + (DOWN[i + 1] - DOWN[i]) * f); return right * right / (r * r) + y * y / (h * h) <= 1;
    }
    /** How much of it is there. {@code age}: ticks since the cast; {@code after}: since the dash ended, negative while it lasts. */
    public static double born(double age, double after) { return WhiteWings.smooth((age - BORN) / (WHOLE - BORN)) * (after <= 0 ? 1 : 1 - WhiteWings.smooth(after / GONE)); }

    /** The hollow of the eye, on the right side: pairs of low and high corners, from the front to the back, as places on the skin. */
    public static final int EYE = 5; private static final double[] EYE_BACK = {-1.45, -1.32, -1.17, -1.02, -.84}, EYE_LOW = {.12, -.02, .02, .16, .40}, EYE_HIGH = {.16, .42, .58, .60, .44};
    public static void eye(int i, boolean high, double[] out, int o) { skin(EYE_BACK[i], high ? EYE_HIGH[i] : EYE_LOW[i], .03, out, o); }

    // ---- feathers of the head and of the body: chains of points with half widths, as in WhiteWings ----
    /** Crest, brow, cheeks, lower jaw and flanks: root, end and half width; all but the jaw come in pairs. */
    private static final double[][] PLUMES = {
            // crest, over the crown
            {.03, .36, -1.02, .10, 1.02, -.20, .085}, {.07, .38, -.80, .26, .92, .30, .080}, {.10, .36, -.55, .34, .70, .62, .075},
            // brow, from the beak over the eye
            {.06, .18, -1.50, .36, .50, -.52, .045},
            // cheeks, under the eye
            {.12, -.06, -1.36, .46, -.10, -.42, .070}, {.12, -.16, -1.20, .40, -.38, -.12, .070},
            // mantle, over the back: seen from behind, feathers and not a dome
            {.05, .38, .10, .10, .02, 2.55, .20}, {.24, .26, .05, .52, -.04, 2.30, .19},
            // belly, and the tail: a fan that opens to both sides and covers the round end of the body
            {.30, -.30, -.30, .44, -.52, .80, .11}, {.05, -.22, .70, .17, -.62, 2.95, .19}, {.16, -.14, .66, .62, -.56, 2.75, .18}, {.28, -.04, .60, 1.08, -.40, 2.40, .16}};
    public static final int PLUME_COUNT = PLUMES.length, PLUME_JOINTS = 4;
    public static void plume(int i, double wave, double[] out) {
        double[] p = PLUMES[i]; for (int j = 0; j < PLUME_JOINTS; j++) { double s = j / (PLUME_JOINTS - 1.0), bow = .12 * Math.sin(Math.PI * s); out[j * 4] = p[0] + (p[3] - p[0]) * s; out[j * 4 + 1] = p[1] + (p[4] - p[1]) * s + (i < 3 ? bow : -bow * .3) + wave * s * s; out[j * 4 + 2] = p[2] + (p[5] - p[2]) * s; out[j * 4 + 3] = p[6] * (j == 0 ? .7 : 1 - Math.pow(s, 1.8)); }
    }
    /** The lower half of the beak, a little open. */
    public static void jaw(double[] out) { for (int j = 0; j < 3; j++) { double s = j / 2.0; out[j * 4] = 0; out[j * 4 + 1] = -.12 - .13 * s - .02 * s * s; out[j * 4 + 2] = -1.22 - .50 * s; out[j * 4 + 3] = .075 * (1 - s * s) + .004; } }
}
