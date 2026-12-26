package com.bleachmod.common.visual;

/**
 * Path of one flow body, with plain numbers and no client class. The head follows timed knots (C1 cubic); every other point is a place where the head already was.
 * Knots are offsets (ahead, left, up) from an anchor that is read while the head walks, together with the direction of the cast: a moving target is followed, and so is a caster who turns.
 */
public final class FlowPath {
    /** REACH and FAR hang from the caster too, but ahead and left are multiples of {@link #SCALE} and of {@link #SCALE} + 1. */
    public static final int OWNER = 0, TARGET = 1, HILT = 2, REACH = 3, FAR = 4;
    /** Layout of the anchors: three places (x, y, z), the flat direction (x, z), and the two reaches. */
    public static final int FACE = 9, SCALE = 11, ANCHORS = 13;
    /** Height of the ground a head has to stay above, or negative infinity. */
    public interface Ground { double above(double x, double y, double z); }
    public static final double STEP = .2;
    private double[] kt = new double[24], kx = new double[24], ky = new double[24], kz = new double[24]; private int[] base = new int[24]; private int knots;
    private double[] x = new double[320], y = new double[320], z = new double[320], arc = new double[320]; private int n;
    private int cursor;
    public final double t0; private double stopped = Double.POSITIVE_INFINITY;
    /** Carried by the caster: the trace is kept in the caster's own space and turns with it. Otherwise it stays in the world. */
    public final boolean carried; private Ground ground; private double lift;
    private final double[] anchor;
    public FlowPath(double t0, double[] anchor, boolean carried) { this.t0 = t0; this.anchor = anchor; this.carried = carried; }
    public void ground(Ground g) { ground = g; }
    /** Instead of only climbing what is in the way, the head keeps its height over the ground, up and down. The ground is not a number where there is none. */
    public void hug(Ground g) { ground = g; hugs = true; } private boolean hugs;

    public void knot(double t, int on, double ahead, double left, double up) {
        if (knots == kt.length) { int c = knots * 2; kt = java.util.Arrays.copyOf(kt, c); kx = java.util.Arrays.copyOf(kx, c); ky = java.util.Arrays.copyOf(ky, c); kz = java.util.Arrays.copyOf(kz, c); base = java.util.Arrays.copyOf(base, c); }
        kt[knots] = t; base[knots] = on; kx[knots] = ahead; ky[knots] = up; kz[knots++] = left;
    }
    public double end() { return Math.min(stopped, kt[knots - 1]); }
    /** The head stays where it is; the rest of the body keeps flowing into it. Used when the server cancels. */
    public void stop(double t) { stopped = Math.max(t0 + STEP, Math.min(stopped, t)); }
    /** A new task from here on: what was planned after this moment is forgotten and the head goes home in so many ticks, without a jump. */
    public void home(double t, double ticks) {
        if (stopped < t || t >= kt[knots - 1] || t <= t0 + 1) return; advance(t);
        double[] at = new double[6], next = new double[6]; double arc = headArc(t), speed = arc - headArc(t - 1); sample(arc, at, 0); int k = 0; while (k < knots && kt[k] < t) k++;
        n = Math.min(n, (int) Math.floor((t - t0) / STEP) + 1); knots = k; at[1] -= lift; for (int i = 0; i < 3; i++) next[i] = at[i] + at[i + 3] * speed * 1.5;
        free(t, at); free(t + 1.5, next); if (carried) knot(t + ticks, OWNER, HILT_AHEAD, HILT_LEFT, HILT_UP); else knot(t + ticks, HILT, 0, 0, 0);
    }
    /** Like {@link #home}, but it drops where it is and slides to a stop on the ground: for petals that never go to the hand. */
    public void fall(double t, double ticks) {
        if (stopped < t || t >= kt[knots - 1] || t <= t0 + 1) return; advance(t);
        double[] at = new double[6], next = new double[6]; double arc = headArc(t), speed = Math.min(1.6, arc - headArc(t - 1)); sample(arc, at, 0); int k = 0; while (k < knots && kt[k] < t) k++;
        n = Math.min(n, (int) Math.floor((t - t0) / STEP) + 1); knots = k; at[1] -= lift; double floor = anchor[1] + .18, high = Math.max(0, at[1] - floor); free(t, at);
        double[][] way = {{.18, 1.5, 0}, {.6, 3.2, .62}, {1, 4.2, 1}}; for (double[] w : way) { next[0] = at[0] + at[3] * speed * w[1]; next[1] = Math.max(floor, floor + high * (1 - w[2]) + (w[2] == 0 ? at[4] * speed * .8 : 0)); next[2] = at[2] + at[5] * speed * w[1]; free(t + ticks * w[0], next); }
    }
    public static final double HILT_AHEAD = .55, HILT_LEFT = -.36, HILT_UP = 1.12;
    private void free(double t, double[] p) { // the place now, written as an offset from where the caster stands
        double fx = anchor[FACE], fz = anchor[FACE + 1], x = p[0] - anchor[0], z = p[2] - anchor[2]; knot(t, OWNER, fx * x + fz * z, fz * x - fx * z, p[1] - anchor[1]);
    }
    public int size() { return n; }

    private double p(int i, int axis) {
        int on = base[i]; double k = on >= REACH ? anchor[SCALE + on - REACH] : 1, ahead = kx[i] * k, left = kz[i] * k;
        if (carried) return axis == 0 ? left : axis == 1 ? ky[i] : ahead;
        int a = on >= REACH ? 0 : on * 3; return axis == 1 ? anchor[a + 1] + ky[i] : axis == 0 ? anchor[a] + anchor[FACE] * ahead + anchor[FACE + 1] * left : anchor[a + 2] + anchor[FACE + 1] * ahead - anchor[FACE] * left;
    }
    private double tangent(int i, int axis) {
        if (i == 0 || i == knots - 1) { int j = i == 0 ? 0 : knots - 2; return (p(j + 1, axis) - p(j, axis)) / (kt[j + 1] - kt[j]); }
        double h0 = kt[i] - kt[i - 1], h1 = kt[i + 1] - kt[i];
        return ((p(i, axis) - p(i - 1, axis)) / h0 * h1 + (p(i + 1, axis) - p(i, axis)) / h1 * h0) / (h0 + h1);
    }
    private double head(int i, double s, double d, int axis) {
        double s2 = s * s, s3 = s2 * s;
        return p(i, axis) * (2 * s3 - 3 * s2 + 1) + tangent(i, axis) * d * (s3 - 2 * s2 + s) + p(i + 1, axis) * (-2 * s3 + 3 * s2) + tangent(i + 1, axis) * d * (s3 - s2);
    }
    /** Walks in fixed steps: the same curve at 30 or 144 frames per second. */
    public void advance(double t) {
        double limit = Math.min(t, end()) + STEP;
        while (t0 + n * STEP <= limit) {
            if (n == x.length) { int c = n * 2; x = java.util.Arrays.copyOf(x, c); y = java.util.Arrays.copyOf(y, c); z = java.util.Arrays.copyOf(z, c); arc = java.util.Arrays.copyOf(arc, c); }
            double at = Math.min(t0 + n * STEP, kt[knots - 1]); int i = 0; while (i < knots - 2 && at > kt[i + 1]) i++;
            double d = kt[i + 1] - kt[i], s = Math.max(0, Math.min(1, (at - kt[i]) / d));
            x[n] = head(i, s, d, 0); y[n] = head(i, s, d, 1); z[n] = head(i, s, d, 2);
            if (hugs) { double floor = ground.above(x[n], anchor[1] + lift, z[n]); if (!Double.isNaN(floor)) lift += (floor - anchor[1] - lift) * .35; y[n] += lift; }
            else if (ground != null && !carried) { double want = Math.max(0, ground.above(x[n], y[n], z[n]) - y[n]); lift += (want - lift) * .3; y[n] += lift; }
            if (n == 0) arc[n] = 0; else { double a = x[n] - x[n - 1], b = y[n] - y[n - 1], c = z[n] - z[n - 1]; arc[n] = arc[n - 1] + Math.sqrt(a * a + b * b + c * c); }
            n++;
        }
    }
    public double headArc(double t) {
        double v = Math.max(0, (Math.min(t, end()) - t0) / STEP); int i = Math.min(n - 2, (int) v); if (i < 0) return 0;
        return arc[i] + (arc[i + 1] - arc[i]) * Math.min(1, v - i);
    }
    /** Position and tangent at an absolute arc length: out[o..o+5]. The cursor makes a head-to-tail sweep linear, not a search per sample. */
    public void sample(double s, double[] out, int o) {
        int i = Math.min(cursor, n - 2); while (i > 0 && arc[i] > s) i--; while (i < n - 2 && arc[i + 1] < s) i++; cursor = i;
        double d = arc[i + 1] - arc[i], f = d < 1e-6 ? 0 : Math.max(0, Math.min(1, (s - arc[i]) / d)); int a = Math.max(0, i - 1), e = Math.min(n - 1, i + 2);
        out[o] = cr(x[a], x[i], x[i + 1], x[e], f); out[o + 1] = cr(y[a], y[i], y[i + 1], y[e], f); out[o + 2] = cr(z[a], z[i], z[i + 1], z[e], f);
        double tx = dcr(x[a], x[i], x[i + 1], x[e], f), ty = dcr(y[a], y[i], y[i + 1], y[e], f), tz = dcr(z[a], z[i], z[i + 1], z[e], f), l = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (l < 1e-7) { tx = 0; ty = 0; tz = 1; l = 1; }
        out[o + 3] = tx / l; out[o + 4] = ty / l; out[o + 5] = tz / l;
        if (carried) turn(out, o);
    }
    private void turn(double[] out, int o) {
        double fx = anchor[FACE], fz = anchor[FACE + 1], left = out[o], ahead = out[o + 2]; out[o] = anchor[0] + fx * ahead + fz * left; out[o + 1] += anchor[1]; out[o + 2] = anchor[2] + fz * ahead - fx * left;
        left = out[o + 3]; ahead = out[o + 5]; out[o + 3] = fx * ahead + fz * left; out[o + 5] = fz * ahead - fx * left;
    }
    private static double cr(double a, double b, double c, double d, double f) { return .5 * (2 * b + f * ((c - a) + f * ((2 * a - 5 * b + 4 * c - d) + f * (3 * b - a - 3 * c + d)))); }
    private static double dcr(double a, double b, double c, double d, double f) { return .5 * ((c - a) + f * (2 * (2 * a - 5 * b + 4 * c - d) + f * 3 * (3 * b - a - 3 * c + d))); }
}
