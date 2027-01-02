package com.bleachmod.common.visual;

import org.joml.*;
import java.lang.Math;
import static com.bleachmod.common.visual.IceDragonPath.*;

/**
 * Where each blade of the wings and each bit of the tail of the Bankai of Hyorinmaru is, without drawing any of it: the picture is laid on this, and the test measures on it that the tail never goes through a wing.
 * In ch. 170 the tail is born at his back, goes up BEHIND the wing, comes out over it and closes a ring around the flower there. Shapes are in blocks: x out to that side, y ahead, z up.
 */
public final class DaigurenShape {
    private DaigurenShape() { }

    // ---- the wing ----
    private static final double[] AT = {0, .22, .45, .72, 1};
    /** The bone, from the shoulder blade to its point, and below it the angle and the length of the blades along it. Close to the body, as when he runs; the mantle he stands in; wide open; and high over the tail that runs under it (ch. 208). */
    private static final double[][][] KEYS = {
        {{0, 0, 0}, {.26, -.40, .70}, {.50, -.92, 1.10}, {.66, -1.42, 1.06}, {.78, -1.84, .70}, {.84, -2.12, .26}},
        {{0, 0, 0}, {.54, -.34, .80}, {1.16, -.56, 1.66}, {2.04, -.62, 2.02}, {2.86, -.56, 1.66}, {3.34, -.40, .88}},
        {{0, 0, 0}, {.52, -.22, .84}, {1.26, -.44, 1.66}, {2.24, -.64, 2.06}, {3.22, -.80, 1.86}, {3.92, -.90, 1.34}},
        {{0, 0, 0}, {.40, -.24, 1.02}, {1.02, -.46, 2.02}, {1.94, -.66, 2.74}, {2.92, -.82, 3.02}, {3.76, -.92, 2.90}}};
    private static final double[][] ANGLE = {{-78, -72, -64, -54, -44}, {-48, -64, -70, -64, -50}, {-40, -54, -50, -30, -4}, {24, 20, 16, 14, 18}}, REACH = {{.80, 1.40, 1.80, 1.75, 1.35}, {.60, 1.42, 2.40, 2.66, 1.95}, {.60, 1.50, 2.60, 2.95, 2.30}, {.60, 1.40, 2.50, 2.90, 2.35}};
    /** {@code off}: how far before (+) or behind (-) the bone. {@code kind}: 0 a long one, 1 one that covers their roots. */
    public record Row(int many, double long_, double half, double off, double from, double to, double heat, double droop, int kind) { }
    /** Long bundles of crystal that run from the bone to their points, deep blue, and a few short ones over their roots on both faces, which take the light. */
    public static final Row[] ROWS = {new Row(11, 1, .56, 0, .06, 1, -.10, .24, 0), new Row(6, .62, .56, -.11, .05, .93, .22, .17, 1), new Row(5, .50, .48, .11, .05, .86, .14, .13, 1)};
    public static final int SEGMENTS = 25; /** Half of how thick a blade is. */ public static final double THICK = .13; /** How far its point leans back in, in halves of its width. */ private static final double CLAW = .92;
    private static double key(double[][] table, double p, double s) { int i = 0; while (i < 3 && AT[i + 1] < s) i++; double f = (s - AT[i]) / (AT[i + 1] - AT[i]), a = blend(p); double[] x = table[from(p)], y = table[from(p) + 1]; return (x[i] * (1 - f) + x[i + 1] * f) * (1 - a) + (y[i] * (1 - f) + y[i + 1] * f) * a; }
    /** How open a wing is, -1 to 2, as two of the sheets above and how much of the second. */
    private static int from(double p) { return p < 0 ? 0 : p < 1 ? 1 : 2; }
    private static double blend(double p) { return p < 0 ? p + 1 : p < 1 ? p : p - 1; }

    /** One blade, which is a bundle of crystals: where it starts, which way it goes, across it and out of its face, all of length 1. */
    public static final class Feather { public final double[] at = new double[3], way = new double[3], wide = new double[3], face = new double[3]; public double length, half, along; public int seed; }

    /** One wing at one moment. */
    public static final class Wing {
        /** The bone, and how far along it each of these places is, 0 to 1. */ public final double[][] bone = new double[SEGMENTS][3]; public final double[] at = new double[SEGMENTS];
        /** The plane of the blades: the way the bone goes, seen from above; what is up; and what is ahead of it, which is out to the side when it is closed. */ public final double[] over = new double[3], up = new double[3], ahead = new double[3];
        public double open; public int side; private final double[] x = new double[3], y = new double[3]; private final double[][] k = new double[8][3];
        private final double[] d = new double[3], w = new double[3];
        /** {@code side}: 1 the right one, -1 the left. {@code closed}: how much less open than it wants to be. */
        public void set(DaigurenMotion b, int side, double closed) {
            this.side = side; open = Math.max(-1, Math.min(2, b.open.at + (side == b.hand ? -.10 : .07) - closed)); double sweep = b.sweep.at + (side == b.hand ? .06 : -.04), lift = b.lift.at, c = Math.cos(sweep), s = Math.sin(sweep), cl = Math.cos(lift), sl = Math.sin(lift);
            var r = b.hung; for (int q = 0; q < 3; q++) { double a = r[q] * side, e = r[3 + q]; x[q] = a * c - e * s; y[q] = e * c + a * s; up[q] = r[6 + q]; }
            double a = blend(open); var one = KEYS[from(open)]; var two = KEYS[from(open) + 1]; for (int i = 0; i < 6; i++) { double kx = one[i][0] * (1 - a) + two[i][0] * a, ky = one[i][1] * (1 - a) + two[i][1] * a, kz = one[i][2] * (1 - a) + two[i][2] * a, h = kx * cl - kz * sl, z = kz * cl + kx * sl; for (int q = 0; q < 3; q++) k[i + 1][q] = b.root[side > 0 ? 0 : 1][q] + x[q] * h + y[q] * ky + up[q] * z; }
            for (int q = 0; q < 3; q++) { k[0][q] = 2 * k[1][q] - k[2][q]; k[7][q] = 2 * k[6][q] - k[5][q]; }
            for (int i = 0; i < SEGMENTS; i++) { double u = i * 5.0 / (SEGMENTS - 1); int j = Math.min(4, (int) u); round(k[j], k[j + 1], k[j + 2], k[j + 3], u - j, bone[i]); at[i] = i == 0 ? 0 : at[i - 1] + far(bone[i], bone[i - 1]); }
            double whole = at[SEGMENTS - 1]; for (int i = 0; i < SEGMENTS; i++) at[i] /= whole;
            var last = bone[SEGMENTS - 1]; double hx = last[0] - bone[0][0], hy = last[1] - bone[0][1], hz = last[2] - bone[0][2], t = hx * up[0] + hy * up[1] + hz * up[2]; hx -= up[0] * t; hy -= up[1] * t; hz -= up[2] * t; t = Math.max(1e-6, Math.sqrt(hx * hx + hy * hy + hz * hz)); over[0] = hx / t; over[1] = hy / t; over[2] = hz / t;
            ahead[0] = (up[1] * over[2] - up[2] * over[1]) * side; ahead[1] = (up[2] * over[0] - up[0] * over[2]) * side; ahead[2] = (up[0] * over[1] - up[1] * over[0]) * side;
        }
        /** The place at that part of the bone. */
        public void along(double s, double[] to) { int i = 0; while (i < SEGMENTS - 2 && at[i + 1] < s) i++; double f = at[i + 1] > at[i] ? clamp((s - at[i]) / (at[i + 1] - at[i])) : 0; for (int q = 0; q < 3; q++) to[q] = bone[i][q] * (1 - f) + bone[i + 1][q] * f; }
        /** How many blades of a row are laid; from {@code far} away half of them, twice as wide. */
        public static int many(int row, boolean far) { return far ? (ROWS[row].many + 1) / 2 : ROWS[row].many; }
        /** One blade of a row. {@code grown}: ticks since it began to come out. {@code time}: ticks, for its breath, or NaN when it must not move. False: it is not there yet. */
        public boolean feather(DaigurenMotion b, int w_, int i, boolean far, double grown, double time, Feather f) {
            var row = ROWS[w_]; int many = many(w_, far), sd = f.seed = w_ * 100 + i * 7 + (side > 0 ? 3 : 0); double u = f.along = clamp(row.from + (row.to - row.from) * (i + .46 * (chance(sd) - .5)) / (many - 1.0)), g = smooth(phase(grown, 3 + 7 * u, 8 + 8 * u)); if (g <= .01) return false;
            // No two alike: one in four is short, and they lean on one another in twos and threes, as in the drawing.
            double breath = Double.isNaN(time) ? 0 : Math.toRadians(3.2) * Math.sin(6.2832 * time / 64 - u * 2.1 + side * .5) * (.3 + u), an = Math.toRadians(key(ANGLE, open, u) + 19 * (chance(sd + 1) - .5) + 5 * Math.sin(i * 2.4 + w_)) + breath - b.open.v * 1.5 * u * u, l = key(REACH, open, u) * row.long_ * (chance(sd + 2) < .26 ? .70 + .5 * chance(sd + 6) : .90 + .26 * chance(sd + 6)) * (.3 + .7 * g), ca = Math.cos(an), sa = Math.sin(an), lean = .05 * Math.signum(row.off) - b.sweep.v * 1.6 * u;
            along(u, f.at); double ox = row.off * (1.15 - .5 * u), half = row.half * (1.12 - .24 * u) * (.66 + .34 * smooth(u / .20)) * (.80 + .40 * chance(sd + 3)) * (.35 + .65 * g) * (far ? 1.75 : 1); for (int q = 0; q < 3; q++) { d[q] = over[q] * ca + up[q] * sa + ahead[q] * lean; f.at[q] += ahead[q] * ox - d[q] * .06; }
            w[0] = d[1] * ahead[2] - d[2] * ahead[1]; w[1] = d[2] * ahead[0] - d[0] * ahead[2]; w[2] = d[0] * ahead[1] - d[1] * ahead[0]; double out = w[0] * over[0] + w[1] * over[1] + w[2] * over[2] < 0 ? -1 : 1, roll = .22 * (chance(sd + 4) - .5), cr = Math.cos(roll), sr = Math.sin(roll), face = row.off < 0 ? -1 : 1;
            double droop = row.droop * l * (1 + .8 * clamp(open) - 1.5 * clamp(open - 1)), cup = .11 * l * (1 - .5 * u), hook = .42 * droop; // they curve down and back in, like the claws of a hand
            double sum = 0; for (int q = 0; q < 3; q++) { double e = w[q] * out; f.face[q] = ahead[q] * face * cr + e * sr; f.wide[q] = e * cr - ahead[q] * face * sr; f.way[q] = d[q] * l - up[q] * droop - over[q] * hook + ahead[q] * cup - f.wide[q] * half * CLAW; sum += f.way[q] * f.way[q]; } f.length = Math.sqrt(sum); f.half = half; // crystal is straight: it leans to where the blade would have curved
            for (int q = 0; q < 3; q++) f.way[q] /= f.length; square(f.wide, f.way); cross(f.way, f.wide, w); double turn = w[0] * f.face[0] + w[1] * f.face[1] + w[2] * f.face[2] < 0 ? -1 : 1; for (int q = 0; q < 3; q++) f.face[q] = w[q] * turn; return true;
        }
        /** How far a ball there would have to go back, out through the back of the wing, to leave this blade alone; not more than 0 when it is clear of it. */
        public double into(Feather f, double px, double py, double pz, double r) {
            double x = px - f.at[0], y = py - f.at[1], z = pz - f.at[2], a = x * f.way[0] + y * f.way[1] + z * f.way[2]; if (a < -r || a > f.length + r) return -1;
            double c = aside(f, x * f.wide[0] + y * f.wide[1] + z * f.wide[2], clamp(a / f.length)); if (c > r) return -1; return (x - f.way[0] * a) * ahead[0] + (y - f.way[1] * a) * ahead[1] + (z - f.way[2] * a) * ahead[2] + THICK + (c > 0 ? Math.sqrt(Math.max(0, r * r - c * c)) : r);
        }
        /** How far beyond its border a place across it is, at a part of its length: the crystals of a bundle end one after the other. */
        private static double aside(Feather f, double across, double s) { return Math.abs(across) - f.half * (1.06 - .50 * smooth((s - .55) / .45)); }
        /** How deep a ball there is in this blade, in blocks, by the shortest way out; not more than 0 when they do not touch. */
        public double deep(Feather f, double px, double py, double pz, double r) {
            double x = px - f.at[0], y = py - f.at[1], z = pz - f.at[2], a = x * f.way[0] + y * f.way[1] + z * f.way[2];
            double l = Math.max(-a, a - f.length), w = aside(f, x * f.wide[0] + y * f.wide[1] + z * f.wide[2], clamp(a / f.length)), n = Math.abs(x * f.face[0] + y * f.face[1] + z * f.face[2]) - THICK, lo = Math.max(0, l), wo = Math.max(0, w), no = Math.max(0, n); return r - Math.sqrt(lo * lo + wo * wo + no * no) - Math.min(0, Math.max(l, Math.max(w, n)));
        }
    }
    private static void cross(double[] a, double[] b, double[] to) { double x = a[1] * b[2] - a[2] * b[1], y = a[2] * b[0] - a[0] * b[2], z = a[0] * b[1] - a[1] * b[0]; to[0] = x; to[1] = y; to[2] = z; }
    /** Takes from a direction what of it goes along another, and leaves it of length 1. */
    private static void square(double[] v, double[] n) { double d = v[0] * n[0] + v[1] * n[1] + v[2] * n[2], l = 0; for (int q = 0; q < 3; q++) { v[q] -= n[q] * d; l += v[q] * v[q]; } l = Math.sqrt(l); for (int q = 0; q < 3; q++) v[q] /= l; }
    private static double far(double[] a, double[] b) { double x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2]; return Math.sqrt(x * x + y * y + z * z); }
    /** A round way through four places, between the two in the middle. */
    static void round(double[] q, double[] w, double[] e, double[] h, double u, double[] to) { for (int k = 0; k < 3; k++) to[k] = .5 * (2 * w[k] + (e[k] - q[k]) * u + (2 * q[k] - 5 * w[k] + 4 * e[k] - h[k]) * u * u + (3 * w[k] - q[k] - 3 * e[k] + h[k]) * u * u * u); }

    // ---- the tail ----
    public static final int NODES = 20;
    /** The tail he stands with: from the small of his back out behind the wing of the sword, up along its back, over its top, and around the flower there in a ring whose foot hides behind the wing again (ch. 170). Right, ahead and up from there; and how it streams when he runs, low between the two closed wings. */
    private static final double[][] RING = {{0, -.10, -.04}, {.02, -.62, -.30}, {.16, -1.20, -.40}, {.56, -1.74, -.22}, {1.22, -2.04, .30}, {1.96, -2.16, 1.06}, {2.56, -2.14, 1.92}, {2.88, -2.00, 2.78}, {2.78, -1.82, 3.60}, {2.30, -1.68, 4.22}, {1.60, -1.64, 4.40}, {.94, -1.70, 4.06}, {.62, -1.86, 3.42}, {.78, -2.02, 2.84}, {1.28, -2.16, 2.52}},
        STREAM = {{0, -.10, -.04}, {.01, -.66, -.30}, {.02, -1.3, -.38}, {.04, -2.0, -.40}, {.08, -2.8, -.34}, {.12, -3.6, -.22}, {.14, -4.5, -.06}, {.14, -5.5, .12}, {.12, -6.6, .28}, {.10, -7.8, .42}, {.08, -9.2, .54}, {.08, -10.7, .62}};
    public static final double SEGMENT = length(RING) / (NODES - 1);
    private static double length(double[][] k) { double l = 0; for (int i = 1; i < k.length; i++) l += far(k[i], k[i - 1]); return l; }
    /** As many places as the tail has, at the distance they have in it, whatever the sheet says. */
    private static double[][] even(double[][] k) {
        double step = length(RING) / (NODES - 1); var out = new double[NODES][3]; for (int n = 0; n < NODES; n++) { double at = step * n; int i = 1; while (i < k.length - 1 && at > far(k[i], k[i - 1])) { at -= far(k[i], k[i - 1]); i++; } double f = at / far(k[i], k[i - 1]); for (int c = 0; c < 3; c++) out[n][c] = k[i - 1][c] * (1 - f) + k[i][c] * f; } return out;
    }
    /** A sheet of the tail as the turn it makes at each place instead of where that is: between two of them it curls and uncurls, and never folds on itself. */
    private static Quaterniond[] turns(double[][] k) { var out = new Quaterniond[NODES - 1]; var at = new Vector3d(0, 1, 0); for (int i = 0; i < NODES - 1; i++) { var to = new Vector3d(k[i + 1][0] - k[i][0], k[i + 1][1] - k[i][1], k[i + 1][2] - k[i][2]).normalize(); out[i] = new Quaterniond().rotationTo(at, to); at = to; } var whole = new Quaterniond(); for (int i = 0; i < NODES - 1; i++) { var world = out[i]; var before = new Quaterniond(whole); whole.premul(world); out[i] = before.conjugate().mul(whole); } return out; }
    private static final Quaterniond[] REST = turns(even(RING)), RUN = turns(even(STREAM));
    /** The tail between the one he stands with, 0, and the one that streams behind him, 1: right, ahead and up of each place from the small of his back. */
    static void hang(double k, double[][] to) { var q = new Quaterniond(); var turn = new Quaterniond(); var d = new Vector3d(); var first = k < .5 ? RING[0] : STREAM[0]; System.arraycopy(first, 0, to[0], 0, 3); for (int i = 1; i < NODES; i++) { REST[i - 1].slerp(RUN[i - 1], k, turn); q.mul(turn); q.transform(d.set(0, SEGMENT, 0)); to[i][0] = to[i - 1][0] + d.x; to[i][1] = to[i - 1][1] + d.y; to[i][2] = to[i - 1][2] + d.z; } }
    /** The tail itself at a part of its length, 0 the root and 1 the end: a round line through its places. */
    public static void spine(double[][] node, double u, double[] to) { double w = clamp(u) * (NODES - 1); int j = Math.min(NODES - 2, (int) w); round(node[Math.max(0, j - 1)], node[j], node[j + 1], node[Math.min(NODES - 1, j + 2)], w - j, to); }
    /** How thick it is there: it grows out of his back, and is not a pipe set on it. {@code heavy}: 0 to 1, how much it swells for the blow. */
    public static double radius(double u, double heavy) { return (.215 * Math.pow(1 - u, .55) + .055) * (1 + .30 * heavy) * (.35 + .65 * smooth(u / .08)); }
    /** How much it swells at that tick of the blow. */
    public static double heavy(double strike) { return strike < 0 ? 0 : smooth(phase(strike, 2, 6)) * (1 - smooth(phase(strike, 17, 25))); }
    /** Where the blow has it at a tick and a part of its length: right, ahead and up from his feet, before the mirror of the hand. It runs low, under the raised wings, and its end a little higher, at the waist of whom it meets. */
    public static void circle(double t, double u, double[] to) {
        double a = Math.toRadians(DaigurenTail.angle(t, u)), r = .18 + (DaigurenTail.REACH - .18 - .55) * Math.pow(u, .88) * (.55 + .45 * smooth((t - 3) / 5)), front = clamp((Math.cos(a) + .15) / .8) * smooth((u - .18) / .34); // it rises only once it is out from under a wing
        to[0] = Math.sin(a) * r; to[1] = Math.cos(a) * r; to[2] = .46 + .24 * u + .44 * front * Math.sin(Math.PI * Math.min(1, u * .8)) + .12 * front * u;
    }
}
