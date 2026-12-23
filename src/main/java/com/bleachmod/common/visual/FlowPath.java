package com.bleachmod.common.visual;

/**
 * Path of one flow body, with plain numbers and no client class. The head follows timed knots (C1 cubic); every other point is a place where the head already was.
 * Knots are offsets from an anchor (owner, target or hilt) that is read while the head walks, so a moving target is followed.
 */
public final class FlowPath {
    public static final int OWNER = 0, TARGET = 1, HILT = 2;
    public static final double STEP = .2;
    private double[] kt = new double[24], kx = new double[24], ky = new double[24], kz = new double[24]; private int[] base = new int[24]; private int knots;
    private double[] x = new double[320], y = new double[320], z = new double[320], arc = new double[320]; private int n;
    private int cursor;
    public final double t0; private double stopped = Double.POSITIVE_INFINITY;
    /** World anchors for this frame: owner, target, hilt (x, y, z each). */
    private final double[] anchor;
    public FlowPath(double t0, double[] anchor) { this.t0 = t0; this.anchor = anchor; }

    public void knot(double t, int on, double dx, double dy, double dz) {
        if (knots == kt.length) { int c = knots * 2; kt = java.util.Arrays.copyOf(kt, c); kx = java.util.Arrays.copyOf(kx, c); ky = java.util.Arrays.copyOf(ky, c); kz = java.util.Arrays.copyOf(kz, c); base = java.util.Arrays.copyOf(base, c); }
        kt[knots] = t; base[knots] = on * 3; kx[knots] = dx; ky[knots] = dy; kz[knots++] = dz;
    }
    public double end() { return Math.min(stopped, kt[knots - 1]); }
    /** The head stays where it is; the rest of the body keeps flowing into it. Used when the server cancels. */
    public void stop(double t) { stopped = Math.max(t0 + STEP, Math.min(stopped, t)); }
    public int size() { return n; }

    private double p(int i, int axis) { return anchor[base[i] + axis] + (axis == 0 ? kx[i] : axis == 1 ? ky[i] : kz[i]); }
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
    }
    private static double cr(double a, double b, double c, double d, double f) { return .5 * (2 * b + f * ((c - a) + f * ((2 * a - 5 * b + 4 * c - d) + f * (3 * b - a - 3 * c + d)))); }
    private static double dcr(double a, double b, double c, double d, double f) { return .5 * ((c - a) + f * (2 * (2 * a - 5 * b + 4 * c - d) + f * 3 * (3 * b - a - 3 * c + d))); }
}
