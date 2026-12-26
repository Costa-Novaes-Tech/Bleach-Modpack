package com.bleachmod.client.world.sewn;

import com.bleachmod.common.world.sewn.*;
import static com.bleachmod.common.world.sewn.SewnScene.*;

/**
 * The curtain that closes the sewn world: a round room of black cloth in pleats that leans in and meets over the head, cut in the north by the seam that
 * climbs from the floor to the top. In the scene of the name both halves are drawn aside, and light silk is behind them.
 */
public final class SewnRoom extends SewnMesh {
    static final double WIDE = SewnLayout.ROOM, TALL = 86;
    /** Pleats on each half. */
    private static final int PLEATS = 27;
    /** Heights where the cloth is bent, as angles from the floor to the top. */
    private static final double[] ROWS = {0, 7, 15, 24, 33, 42, 51, 60, 69, 78, 85, 89.5};
    /** Stitches that climb the curtain, and those on the floor between it and the needle. */
    public static final int FLOOR_STITCHES = (int) ((WIDE + SewnLayout.NEEDLE - 2) / SewnLayout.STITCH), SKY_STITCHES = 19, STITCHES = FLOOR_STITCHES + SKY_STITCHES;
    private static final int CLOTH = 0x100C14, CLOTH_LIT = 0x231B28, CLOTH_DARK = 0x040305, HEM = 0x3A111D, HEM_LIT = 0x74273C, HEM_DARK = 0x18070D, UNDER_DARK = 0x16060B, UNDER = 0x4A0D1E, UNDER_LIT = 0x8A1230, LINE = 0xD8294A, LINE_LIT = 0xFF9FAE;
    static final int DARK = 0x26040E, DEEP = 0x8E0A2A, BODY = 0xE3143F, CORE = 0xFFD0D8;

    /** Ticks into the scene of the name: 0 closed, {@link SewnScene#NAME} open. */
    private final double t; private final double[] door = new double[ROWS.length];
    public SewnRoom(Sink sink, double t) { super(sink); this.t = t; for (int r = 0; r < ROWS.length; r++) door[r] = opening(Math.toRadians(ROWS[r]), t); }

    /** Angle each half has gone aside at that height: an arch, closed at the very top. */
    public static double opening(double tilt, double t) { double h = Math.toDegrees(tilt) / 84; return DOOR * door(Math.min(1, h), t) * Math.sqrt(Math.max(0, 1 - Math.pow(Math.min(1, h), 2.4))); }
    /** Distance from the axis of the room, and height, of the curtain at an angle from the floor. */
    public static double radius(double tilt) { return WIDE * Math.pow(Math.max(0, Math.cos(tilt)), .42); }
    public static double height(double tilt) { return TALL * Math.sin(tilt) - .6; }
    /** {@code turn}: 0 is north, positive to the east. {@code in}: blocks towards the axis. */
    private static double[] at(double turn, double tilt, double in) { double r = Math.max(0, radius(tilt) - in * Math.cos(tilt)), y = height(tilt) - in * Math.sin(tilt); return new double[]{Math.sin(turn) * r, y, -Math.cos(turn) * r}; }
    /** Half of the gap between both hems, in radians. */
    private static double gap(double tilt) { double d = Math.toDegrees(tilt), w = d < 45 ? 2.3 + 3.2 * d / 45 : 5.5 * (90 - d) / 45; return Math.min(.6, w / Math.max(3, radius(tilt))); }

    public void build() { floor(); if (t > 28) silk(); under(); curtain(-1); curtain(1); hem(-1); hem(1); if (t < NAME) stitches(); }

    /** Under the real floor, and seen only where the blocks are not sent or not drawn that far. */
    private void floor() { int n = 48; double[] m = {0, -1.12, 0}; for (int i = 0; i < n; i += 2) quad(m, ring(i, n), ring(i + 1, n), ring(i + 2, n), 0xFFDCD0C2); }
    private static double[] ring(int i, int n) { double a = i * 2 * Math.PI / n; return new double[]{Math.sin(a) * (WIDE + 1), -1.12, -Math.cos(a) * (WIDE + 1)}; }

    /** Light of the room on the cloth: some at eye level, almost nothing at the top. */
    private static double lit(int row) { double d = ROWS[row]; return d < 15 ? .62 + .38 * d / 15 : Math.max(.22, 1 - .78 * (d - 15) / 60); }
    private void curtain(int side) {
        for (int p = 0; p < PLEATS; p++) {
            // Each pleat: a broad front, a fold that goes in, and the fold that comes back out.
            double a0 = p / (double) PLEATS, w = 1.0 / PLEATS * (.82 + .3 * dice(p, side)), k0 = .85 + .35 * dice(p, 3 + side); double[] u = {a0, a0 + w * .56, a0 + w * .74, (p + 1.0) / PLEATS}, in = {.9, 1.3, -.7, .9}; int[] tone = {mix(CLOTH, CLOTH_LIT, .30 * dice(p, 9 + side)), CLOTH_DARK, mix(CLOTH, CLOTH_LIT, .75)};
            for (int r = 0; r + 1 < ROWS.length; r++) for (int f = 0; f < 3; f++) {
                double k = k0 * lit(r), l = k0 * lit(r + 1); int c0 = near(shade(tone[f], k), u[f], r), c1 = near(shade(tone[f], k), u[f + 1], r), d0 = near(shade(tone[f], l), u[f], r + 1), d1 = near(shade(tone[f], l), u[f + 1], r + 1); if (f == 0) { c1 = shade(c1, .8); d1 = shade(d1, .8); }
                quad(cloth(side, u[f], r, in[f]), cloth(side, u[f + 1], r, in[f + 1]), cloth(side, u[f + 1], r + 1, in[f + 1]), cloth(side, u[f], r + 1, in[f]), c0, c1, d1, d0);
            }
        }
    }
    /** The crimson of the seam reaches the first pleats, and more of it when silk is behind. */
    private int near(int c, double u, int row) { double k = Math.exp(-u * Math.PI / .24) * (.42 + .3 * SewnScene.clamp(door[row] / DOOR)) * (.35 + .65 * lit(row)); return mix(c, 0x5A1424, k); }
    /** {@code u}: 0 at the seam, 1 in the south. The cloth is pushed together by the door, most of all near it. */
    private double[] cloth(int side, double u, int row, double in) { double tilt = Math.toRadians(ROWS[row]); return at(side * turn(u, tilt, door[row]), tilt, in * Math.min(1, radius(tilt) / 40)); }
    public static double turn(double u, double tilt, double door) { double from = gap(tilt) + 1.4 / Math.max(6, radius(tilt)), a = from + u * (Math.PI - from), rest = 1 - u; return a + door * rest * rest; }

    /** The edge of each half, folded back: a thick roll with small stitches of its own. */
    private void hem(int side) {
        double[] across = {-.35, 0, .55, 1.0, 1.9, 2.5}, in = {1.2, 2.3, 2.5, 1.9, 1.8, 1.1}; int[] tone = {HEM_DARK, HEM_LIT, shade(HEM_LIT, .72), HEM, shade(HEM, .7), HEM_DARK};
        for (int r = 0; r + 1 < ROWS.length; r++) for (int i = 0; i + 1 < across.length; i++) { double k = .55 + .45 * lit(r), l = .55 + .45 * lit(r + 1); quad(edge(side, across[i], r, in[i]), edge(side, across[i + 1], r, in[i + 1]), edge(side, across[i + 1], r + 1, in[i + 1]), edge(side, across[i], r + 1, in[i]), shade(tone[i], k), shade(tone[i + 1], k), shade(tone[i + 1], l), shade(tone[i], l)); }
        for (int i = 0; i < 62; i++) { double s = i / 62.0 * 78, a = Math.toRadians(s), b = Math.toRadians(s + .62); double[] p = mark(side, 1.42, a), q = mark(side, 1.66, a), v = mark(side, 1.66, b), w = mark(side, 1.42, b); quad(p, q, v, w, shade(0xB01B38, .55 + .45 * Math.max(.3, 1 - s / 90))); }
    }
    private double[] edge(int side, double across, int row, double in) { double tilt = Math.toRadians(ROWS[row]), k = Math.min(1, radius(tilt) / 40); return at(side * (gap(tilt) + across * k / Math.max(6, radius(tilt)) + door[row]), tilt, in * k); }
    private double[] mark(int side, double across, double tilt) { double k = Math.min(1, radius(tilt) / 40); return at(side * (gap(tilt) + across * k / Math.max(6, radius(tilt)) + opening(tilt, t)), tilt, 2.15 * k); }

    /** What is seen between the hems: more cloth, darker, with a thin line of light. It parts with them. */
    private void under() {
        double[] u = {-1.15, -.62, -.24, 0, .24, .62, 1.15}; int[] tone = {UNDER_DARK, UNDER, UNDER_LIT, mix(UNDER_LIT, LINE, .25), UNDER_LIT, UNDER, UNDER_DARK};
        for (int r = 0; r + 1 < ROWS.length; r++) {
            double here = 1 - clamp(door[r] * 9), next = 1 - clamp(door[r + 1] * 9); if (here <= 0 && next <= 0) continue; double k = .5 + .5 * lit(r), l = .5 + .5 * lit(r + 1), a = Math.toRadians(ROWS[r]), b = Math.toRadians(ROWS[r + 1]);
            for (int i = 0; i + 1 < u.length; i++) quad(at(u[i] * gap(a), a, -.4), at(u[i + 1] * gap(a), a, -.4), at(u[i + 1] * gap(b), b, -.4), at(u[i] * gap(b), b, -.4), alpha(shade(tone[i], k), here), alpha(shade(tone[i + 1], k), here), alpha(shade(tone[i + 1], l), next), alpha(shade(tone[i], l), next));
            for (int j = 0; j < 2; j++) { double wide = j == 0 ? .11 : .035; int c = j == 0 ? LINE : LINE_LIT; double ka = wide * gap(a), kb = wide * gap(b); quad(at(-ka, a, -.2 + j * .1), at(ka, a, -.2 + j * .1), at(kb, b, -.2 + j * .1), at(-kb, b, -.2 + j * .1), alpha(shade(c, k), here), alpha(shade(c, k), here), alpha(shade(c, l), next), alpha(shade(c, l), next)); }
        }
    }

    /** Silk behind the curtain, in narrow folds: almost white in the middle, crimson to the sides. */
    private void silk() {
        int n = 46; double span = DOOR + .16; for (int i = 0; i < n; i++) { double a = -span + 2 * span * i / n, b = -span + 2 * span * (i + 1) / n, m = Math.abs((a + b) / 2) / span; int c = m < .10 ? mix(0xFFE6DA, 0xF8B8AE, m / .10) : m < .44 ? mix(0xF8B8AE, 0xF0666A, (m - .10) / .34) : m < .82 ? mix(0xF0666A, 0xC4183A, (m - .44) / .38) : mix(0xC4183A, 0x7A0C24, (m - .82) / .18);
            int fold = mix(c, 0xD0384E, .24 - .1 * m); for (int r = 0; r + 1 < ROWS.length; r++) { double x = Math.toRadians(ROWS[r]), y = Math.toRadians(ROWS[r + 1]), k = 1.02 - .45 * ROWS[r] / 90, l = 1.02 - .45 * ROWS[r + 1] / 90; quad(at(a, x, -3), at(b, x, -3), at(b, y, -3), at(a, y, -3), shade(c, k * 1.03), shade(fold, k * .92), shade(fold, l * .92), shade(c, l * 1.03)); } }
    }

    // ---- the large stitches that climb it ----
    /** Blocks between two of them along the cloth: more than on the floor, because they are seen from so far away. */
    private static final double SKY = 6.8;
    /** Angle from the floor of each stitch. */
    private static final double[] TILT = new double[SKY_STITCHES];
    static { double a = Math.toRadians(1.2); for (int i = 0; i < SKY_STITCHES; i++) { TILT[i] = a; double run = 0; while (run < SKY && a < Math.PI / 2) { double b = a + .002; run += Math.hypot(radius(b) - radius(a), height(b) - height(a)); a = b; } } }
    /** Middle of a stitch, from the needle on: the first ones lie on the floor. */
    public static double[] stitch(int i) { if (i < FLOOR_STITCHES) return new double[]{0, .1, SewnLayout.NEEDLE - 2 - i * SewnLayout.STITCH}; return at(0, TILT[Math.min(SKY_STITCHES - 1, i - FLOOR_STITCHES)], 2); }
    private void stitches() {
        for (int i = 0; i < SKY_STITCHES; i++) {
            double tilt = TILT[i], out = loose(FLOOR_STITCHES + i, STITCHES, t); if (Math.toDegrees(tilt) > 86 || out >= 1) continue; double r = radius(tilt), k = Math.min(1, r / 40), half = gap(tilt) + 3.0 * k / Math.max(6, r), lean = (i % 2 == 0 ? .9 : -.7) * (.7 + .6 * dice(i, 21)), dim = .55 + .45 * (1 - Math.toDegrees(tilt) / 90); int side = i % 2 == 0 ? 1 : -1;
            for (int pass = 0; pass < 3; pass++) { double w = pass == 0 ? .92 : pass == 1 ? .62 : .18; double[] p0 = null, p1 = null; int before = 0;
                for (int j = 0; j <= 8; j++) { double u = (-1 + 2.0 * j / 8) * (1 - out), bow = 1 - u * u, ang = tilt + (lean * u - 1.0 * bow * k) / 86, in = (2.0 + 1.5 * bow + pass * .06 + 2 * out * bow) * k, wide = w * k * (j == 0 || j == 8 ? .55 : 1) / 86; double[] a = at(side * u * half, ang - wide, in), b = at(side * u * half, ang + wide, in); int c = shade(pass == 0 ? DARK : pass == 1 ? mix(BODY, DEEP, .8 * Math.abs(u)) : mix(CORE, BODY, Math.abs(u)), dim); if (p0 != null) quad(p0, a, b, p1, before, c, c, before); p0 = a; p1 = b; before = c; } }
        }
    }
}
