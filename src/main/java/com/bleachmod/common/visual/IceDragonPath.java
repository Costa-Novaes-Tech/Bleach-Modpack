package com.bleachmod.common.visual;

import org.joml.Matrix4d;
import org.joml.Vector3d;

/**
 * Where the ice dragon of the Shikai is at each tick: its head, the body behind it, the mouth and the light that runs through it. Picture only: what hurts is {@code IceDragonEntity}, and from tick {@link #JOIN} on the head is where that one is.
 * Ticks are the ticks of that entity. Places are blocks from the feet of who cast: x to his right, y ahead, z up. {@code b} is a distance behind the head in units of the drawing, that is, {@link #BIG} blocks.
 * It gathers around him, the head comes from behind by his left shoulder, and leaves in a straight line (ep. 48 and 104).
 */
public final class IceDragonPath {
    /** The rule: where the head begins, how far it goes each tick, how far in all, and the tick on which it is gone. */
    public static final double START = 1.5, SPEED = .7, RUN = 13.5; public static final int LIFE = 23;
    /** The head stops, all of it is white, it breaks. */
    public static final double ARRIVE = RUN / SPEED, WHITE = 21.4, BREAK = 22.6;
    /** Body and head against the drawing, and how high the head flies. */
    public static final double BIG = 1.85, HEAD = 2.25, HIGH = 1.58, LENGTH = 17.5 / BIG;
    /** From here on the head is on the line of the rule. */
    public static final double JOIN = 4.8;
    private static final double SIDE = 2.05 * .55;
    private IceDragonPath() { }

    /** When it stops, when it is white and when it breaks. {@code white} after {@code end}: it breaks without the light. */
    public record Course(double stop, double white, double end) {
        public static final Course WHOLE = new Course(ARRIVE, WHITE, BREAK);
        /** A wall in the way: one white tick, and it breaks there. */
        public static Course wall(double at) { return at >= ARRIVE ? WHOLE : new Course(at, at, at + 1); }
        /** Who sent it is gone, or let go of the form: it breaks where it is. */
        public static Course cut(double at) { return at >= BREAK ? WHOLE : new Course(Math.min(at, ARRIVE), at < WHITE ? 1e9 : WHITE, at); }
    }

    public static double clamp(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    public static double smooth(double v) { v = clamp(v); return v * v * (3 - 2 * v); }
    public static double phase(double t, double a, double b) { return clamp((t - a) / (b - a)); }
    /** The same number for the same piece, always: 0 to 1. */
    public static double chance(long n) { n = n * 1103515245L + 12345 & 0x7fffffff; n ^= n >> 11; n = n * 1597334677L & 0x7fffffff; return n % 100003 / 100003.0; }

    public static double travelled(double t) { return Math.min(RUN, SPEED * Math.max(0, t)); }

    private static final double[] AT = {-1.2, 0, 1, 2, 3, 4, JOIN, 7};
    private static final double[][] BY = {{-1.55, -2.55, 1.35}, {-2.45, -1.0, 1.65}, {-2.45, .95, 1.90}, {-2.0, 2.45, 1.92}, {-1.15, 3.55, 1.78}, {-.35, 4.35, 1.64}, {0, START + SPEED * JOIN, HIGH}, {0, START + SPEED * 7, HIGH}};
    /** Where the middle of the mouth is. */
    public static Vector3d head(double t) {
        if (t >= JOIN) return new Vector3d(0, START + travelled(t), HIGH);
        int n = 0; while (n < AT.length - 2 && t >= AT[n + 1]) n++;
        double h = AT[n + 1] - AT[n], u = clamp((t - AT[n]) / h), a = u * u * (2 * u - 3) + 1, b = u * u * (u - 2) + u, c = u * u * (3 - 2 * u), d = u * u * (u - 1); var out = new double[3];
        for (int k = 0; k < 3; k++) out[k] = a * BY[n][k] + b * h * slope(n, k) + c * BY[n + 1][k] + d * h * slope(n + 1, k);
        return new Vector3d(out[0], out[1], out[2]);
    }
    private static double slope(int i, int k) { int a = Math.max(i - 1, 0), b = Math.min(i + 1, AT.length - 1); return (BY[b][k] - BY[a][k]) / (AT[b] - AT[a]); }

    // ---- the way the body follows: a turn and a bit around him, already there when the head shows, and then every place the head was ----
    private static final int RING = 90, STEPS = 252; private static final double FIRST = -1.2, EVERY = .1;
    private static final double[][] WAY = new double[RING + STEPS - 1][3]; private static final double[] FAR = new double[WAY.length];
    static {
        var e = head(FIRST); double turn = Math.atan2(e.y, e.x), r = Math.hypot(e.x, e.y);
        for (int i = 0; i < RING; i++) { double u = i / (RING - 1.0), a = turn + 6.9 * (1 - u), q = r + .55 * Math.sin(Math.PI * u) + .5 * (1 - u); WAY[i] = new double[]{q * Math.cos(a), q * Math.sin(a), .36 + (e.z - .36) * Math.pow(u, .8)}; }
        for (int i = 1; i < STEPS; i++) { var h = head(FIRST + EVERY * i); WAY[RING - 1 + i] = new double[]{h.x, h.y, h.z}; }
        for (int i = 1; i < WAY.length; i++) { double[] a = WAY[i - 1], b = WAY[i]; FAR[i] = FAR[i - 1] + Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }
    }
    private static double gone(double t) { double p = Math.max(0, Math.min(STEPS - 1.001, (t - FIRST) / EVERY)); int i = (int) p; return FAR[RING - 1 + i] + (FAR[RING + i] - FAR[RING - 1 + i]) * (p - i); }
    /** A place so far behind the head. The body sways from side to side and low in the middle; near the head and near who cast it keeps still, and leaves by his left so that he sees where he aims. */
    public static Vector3d spine(double b, double t, Course c) {
        double at = Math.min(t, c.stop), after = Math.max(0, t - c.stop), k = 1 - .05 * smooth(after / 1.6), wave = at + .55 * (1 - Math.exp(-after / .9)); b = Math.max(0, b) * BIG * k;
        double q = Math.max(0, gone(at) - b); int lo = 0, hi = FAR.length - 1; while (hi - lo > 1) { int mid = lo + hi >> 1; if (FAR[mid] <= q) lo = mid; else hi = mid; }
        double f = clamp((q - FAR[lo]) / Math.max(1e-9, FAR[hi] - FAR[lo])), x = WAY[lo][0] + (WAY[hi][0] - WAY[lo][0]) * f, y = WAY[lo][1] + (WAY[hi][1] - WAY[lo][1]) * f, z = WAY[lo][2] + (WAY[hi][2] - WAY[lo][2]) * f;
        double ahead = Math.max(0, y - START), loose = smooth(phase(at, 12.2, 15.5)), near = smooth(ahead / 4.2) * (1 - loose) + loose * smooth((y + 3) / 3), sway = smooth(b / 5) * near, w = .78 * b - .43 * wave + .9, s = Math.sin(w);
        return new Vector3d(x + 1.35 * sway * s - SIDE * smooth(b / 4.5) * smooth(ahead / 2) * (1 - smooth(ahead / 7.5)), y, z + 1.05 * sway * s * s - (HIGH - 1.24) * smooth((b - .3) / 2) * near);
    }
    /** How much of the body is out of the turn. */
    public static double length(double t) { return Math.min(LENGTH, 2.4 + 2.6 * Math.max(0, t)); }
    private static final double[] THICK_AT = {0, .06, .17, .32, .50, .70, .88, 1}, THICK = {.37, .43, .50, .51, .43, .30, .16, .05};
    /** Half of its width, in units. */
    static double thick(double b, double length) {
        double u = clamp(b / LENGTH); int i = 0; while (i < THICK.length - 2 && u > THICK_AT[i + 1]) i++;
        return (THICK[i] + (THICK[i + 1] - THICK[i]) * (u - THICK_AT[i]) / (THICK_AT[i + 1] - THICK_AT[i])) * Math.max(.06, Math.min(1, (length - b) / .8));
    }

    /** The light gathers: once the head stops it runs from the tail to the head, and then all of it is white for a moment (ep. 104). 0 to 1. */
    public static double light(double t, double b, Course c) {
        if (t < c.stop) return 0; double run = 0, k = c.white > c.stop ? phase(t, c.stop, Math.min(c.white, c.end)) : 1;
        if (k < 1 && c.white < 1e8) run = .85 * Math.exp(-Math.pow((b - LENGTH * (1 - k * 1.12)) / .75, 2));
        return Math.max(run, t < c.white ? 0 : .74 * smooth((t - c.white) / .5));
    }
    /** How much colder its colour is while the light runs. */
    public static double dim(double t, Course c) { return t < c.stop || c.white > 1e8 || c.white <= c.stop ? 0 : -.20 * smooth(2 * phase(t, c.stop, c.white)) * (1 - smooth((t - c.white) / .5)); }

    /** The mouth: it opens as it is born, stays wide, and snaps on whoever it meets, at those ticks. */
    public static double jaw(double t, double[] bites, int many, Course c) {
        double at = Math.min(t, c.stop), j = .12 + .88 * smooth(phase(at, .4, 3.2)) + .10 * Math.sin(at * 1.1);
        for (int i = 0; i < many; i++) j *= 1 - .80 * Math.exp(-Math.pow((t - bites[i] - .4) / .8, 2));
        return Math.max(.04, j * (1 - .85 * smooth(phase(t, c.stop + .3, c.stop + 1.6))));
    }
    /** Whether a place is within the dragon, or was when it broke: in its open mouth, or in its body. */
    public static boolean inside(double x, double y, double z, double t, Course c) {
        if (t < 0) return false; double at = Math.min(t, c.end()), young = smooth(phase(at, 0, 2.6)), big = .30 + .70 * young, length = length(Math.min(at, c.stop())); var h = head(Math.min(at, c.stop()));
        if (Math.abs(x - h.x) < 1.15 * big && y > h.y - 2.2 * big && y < h.y + 2.4 * big && z > h.z - 1.7 * big && z < h.z + 1.2 * big) return true;
        for (double b = .4; b < length; b += .3) { double r = thick(b, length) * BIG * (.45 + .55 * young) + .3; if (spine(b, at, c).distanceSquared(x, y, z) < r * r) return true; }
        return false;
    }
    /**
     * Which of the dragons on screen makes room for one more, or -1: {@code broken} is how long ago each one broke, the first to come first, negative while it still flies. With {@code most} of them the one that broke longest ago goes;
     * one that flies only goes when there are {@code all} and none has broken.
     */
    public static int leaves(double[] broken, int most, int all) {
        if (broken.length < most) return -1; int old = -1; for (int i = 0; i < broken.length; i++) if (broken[i] >= 0 && (old < 0 || broken[i] > broken[old])) old = i; return old >= 0 ? old : broken.length < all ? -1 : 0;
    }
    /** The axes of the head, in blocks: the muzzle goes along the line of the rule and only a little of the sway reaches it. */
    public static Matrix4d skull(double t, Course c) {
        double at = Math.min(t, c.stop), still = Math.min(t, c.stop + .4), big = (.30 + .70 * smooth(phase(t, 0, 2.6)) + .08 * Math.sin(Math.PI * phase(t, 1.2, 4.2))) * HEAD; var h = head(at); var d = head(at + .15).sub(head(at - .15));
        double yaw = -Math.atan2(d.x, d.y), pitch = at < JOIN + .3 ? Math.atan2(d.z, Math.hypot(d.x, d.y)) : 0; if (at >= ARRIVE - .15) yaw = pitch = 0;
        return new Matrix4d().translation(h).rotateZ(yaw).rotateX(pitch).rotateZ(.055 * Math.sin(still * .60 + .6)).rotateX(.045 * Math.cos(still * .5)).rotateY(.10 * Math.sin(still * .60 + 1.4)).scale(big);
    }
    /** From the skull to its upper half and to the jaw, with the mouth so open. */
    public static Matrix4d upper(double jaw) { return new Matrix4d().translation(0, -.45, -.05).rotateX(.27 * jaw).translate(0, .45, .05); }
    public static Matrix4d lower(double jaw) { return new Matrix4d().translation(0, -.34, -.14).rotateX(-.06 - .46 * jaw).translate(0, .34, 0); }

    /** The whole body on one tick, so that each piece only asks where it lies. */
    public static final class Body {
        public static final int N = 96; public final double t, length; public final Course course;
        /** Place, way to the tail, up and side, and half width in blocks; {@code near} is what is left of the width by the eyes of who cast. */
        final double[][] at = new double[N][3], back = new double[N][3], up = new double[N][3], side = new double[N][3]; final double[] wide = new double[N], near = new double[N];
        /** {@code eye}: the eyes of who cast, when the picture is his own; null otherwise. */
        public Body(double t, Course c, Vector3d eye) {
            this.t = t; course = c; length = length(Math.min(t, c.stop)); double grown = BIG * (.45 + .55 * smooth(phase(t, 0, 2.6)));
            for (int i = 0; i < N; i++) { double b = length * i / (N - 1); var p = spine(b, t, c); at[i][0] = p.x; at[i][1] = p.y; at[i][2] = p.z; near[i] = eye == null ? 1 : Math.max(.16, Math.min(1, (p.distance(eye) - .45) / 2.4)); wide[i] = thick(b, length) * grown * near[i]; }
            double[] u = null;
            for (int i = 0; i < N; i++) {
                double[] a = at[Math.max(0, i - 1)], z = at[Math.min(N - 1, i + 1)], d = back[i]; for (int k = 0; k < 3; k++) d[k] = z[k] - a[k]; unit(d);
                double[] w = {-d[0] * d[2], -d[1] * d[2], 1 - d[2] * d[2]}; if (u == null) { u = w.clone(); unit(u); }
                double dot = u[0] * d[0] + u[1] * d[1] + u[2] * d[2]; double[] v = {u[0] - d[0] * dot, u[1] - d[1] * dot, u[2] - d[2] * dot}; unit(v); for (int k = 0; k < 3; k++) v[k] = v[k] * .72 + w[k] * .28; unit(v); up[i] = u = v;
                side[i] = new double[]{d[1] * v[2] - d[2] * v[1], d[2] * v[0] - d[0] * v[2], d[0] * v[1] - d[1] * v[0]};
            }
        }
        /** At {@code b}: place 0-2, to the tail 3-5, up 6-8, side 9-11, half width 12, what is left by the eyes 13. */
        public double[] at(double b, double[] out) {
            double p = Math.max(0, Math.min(N - 1.0001, b / length * (N - 1))); int i = (int) p; double f = p - i, g = 1 - f;
            for (int k = 0; k < 3; k++) { out[k] = at[i][k] * g + at[i + 1][k] * f; out[3 + k] = back[i][k] * g + back[i + 1][k] * f; out[6 + k] = up[i][k] * g + up[i + 1][k] * f; out[9 + k] = side[i][k] * g + side[i + 1][k] * f; }
            for (int k = 3; k < 12; k += 3) { double l = 1 / Math.max(1e-9, Math.sqrt(out[k] * out[k] + out[k + 1] * out[k + 1] + out[k + 2] * out[k + 2])); out[k] *= l; out[k + 1] *= l; out[k + 2] *= l; }
            out[12] = wide[i] * g + wide[i + 1] * f; out[13] = near[i] * g + near[i + 1] * f; return out;
        }
    }
    private static void unit(double[] v) { double l = 1 / Math.max(1e-9, Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])); v[0] *= l; v[1] *= l; v[2] *= l; }
}
