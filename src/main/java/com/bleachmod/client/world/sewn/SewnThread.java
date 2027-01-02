package com.bleachmod.client.world.sewn;

import org.joml.*;
import java.lang.Math;
import static com.bleachmod.common.world.sewn.SewnScene.*;

/**
 * The one thread of the sewn world and the needle it goes through, as numbers: room space (x east, y up from the feet, z south), ticks. The knot is on the
 * south side of the hole, the thread goes through the hole from south to north, and what is north of it is the seam. Everything follows from the tick, the
 * needle and her hand: nothing is kept from one frame to the next. Free of the game, so tests can look at it. One instance keeps its own buffers.
 */
public final class SewnThread {
    public static final double RADIUS = .05, KNOT_HALF = .17, OUT = .36;
    /** Height of the thread in the hole: lying on its lower end, or pulled against its upper end. */
    public static final double LOW = 16.05, HIGH = 18.45;
    /** Name: she opens her hand; the knot hits the eye; the pull climbs over the needle; the point is out of the cloth. */
    public static final double LET = 14.5, HIT = 20, RISE = 34, FREE = 40.5;
    /** Arrival: the knot goes down behind the curtain, and is in her hand. */
    public static final double TAKEN = 28, HERS = 36;
    public static final double HANG_Y = 4.7, HANG_Z = -24;
    /** Where the needle goes into the cloth. */
    public static final double STUCK_X = -.192, STUCK_Z = -13.067;
    public static final int POINTS = 24, KNOT_POINTS = 12;
    private static final double TOP_Y = 85.3, TOP_Z = -24;
    private static final double[][] MIDS = new double[SewnRoom.STITCHES][];
    static { for (int i = 0; i < MIDS.length; i++) { MIDS[i] = SewnRoom.stitch(i).clone(); if (i < SewnRoom.FLOOR_STITCHES) MIDS[i][1] = 1.3; } }
    private static final double FIRST_X = 2.62, FIRST_Z = MIDS[0][2] + .5 * (.7 + .6 * SewnMesh.dice(0, 22));

    /** x, y, z of each point. The tail runs from the middle of the hole to the knot, the seam from the same place to where it is sewn. */
    public final double[] tail = new double[POINTS * 3], seam = new double[POINTS * 3], knot = new double[KNOT_POINTS * 3];
    public int tailPoints;
    /** Half width of the knot's stroke. */
    public double knotHalf;
    public final Matrix4d needle = new Matrix4d();
    private final double[] way = new double[POINTS * 3], in = new double[3], lip = new double[3], hole = new double[3], end = new double[3], c = new double[3], from = new double[3], w = new double[3];
    private final double[][] corner = new double[4][3]; private final double[] along = new double[4];
    private final Vector3d v = new Vector3d(), a = new Vector3d(), b = new Vector3d();

    /**
     * {@code t}: ticks into the name, 0 before it. {@code clock}: any clock that keeps running, for the sway. {@code still}: reduced motion, no sway. {@code arrival}: ticks into
     * the arrival, or -1. {@code hand}: her fingers, or null when she is not there. {@code held}: she has it, or had it until this name: the seam is not as loose.
     */
    public void update(double t, double clock, boolean still, double arrival, double[] hand, boolean held) {
        needle(needle, t, clock, still);
        double left = hers(hand != null, arrival, t);
        if (left > 0) way(hand, arrival);
        tail(left, t); seam(t, slack(held, arrival, t)); knot(left, t);
    }

    // ---- needle ----
    public static double seat(double t) { return LOW + (HIGH - LOW) * smooth((t - 33.5) / 4); }
    private static final Vector3d EYE = new Vector3d();
    /** From the space of the needle (y up from its point) to the room. Only for the thread that draws, or for tests: it has one scratch point. */
    public static Matrix4d needle(Matrix4d to, double t, double clock, boolean still) {
        double held = 1 - smooth((t - HIT) / (RISE - HIT)), tap = t > HIT ? 1.1 * Math.exp(-(t - HIT) / 2.2) * Math.sin(2.0 * (t - HIT)) : 0;
        double lean = 3 + 5.5 * held + tap * .5, tip = -3 - 11 * (1 - held) - tap, sway = still ? 0 : smooth((t - 60) / 20);
        // Stuck: it only turns where the cloth holds it.
        to.translation(STUCK_X, 0, STUCK_Z).rotateZ(Math.toRadians(lean)).rotateX(Math.toRadians(tip)).translate(0, -SewnNeedle.SUNK, 0);
        if (t <= RISE) return to;
        // Hanging: the eye goes where the thread takes it, the rest swings under it and dies out.
        double s = seat(t), l = lift(t), swing = t < FREE ? 1 : Math.exp(-(t - FREE) / 11) * Math.cos((t - FREE) * 2 * Math.PI / 26) * (1 - smooth((t - 62) / 18));
        var eye = to.transformPosition(EYE.set(0, s, 0));
        double side = .28 * Math.sin(clock * .020) * sway; eye.set(eye.x + (side - eye.x) * l, eye.y + (HANG_Y + HIGH - eye.y) * l, eye.z + (HANG_Z - eye.z) * l * l);
        double kick = t < FREE ? 0 : -6.5 * Math.exp(-(t - FREE) / 13) * Math.sin((t - FREE) * 2 * Math.PI / 28) * (1 - smooth((t - 62) / 18));
        double twist = -(30 + (still ? 0 : 8 * Math.sin(clock * .017))) * smooth((t - FREE) / 34); // the thread unwinds: a darker side of the steel is seen against the pale silk
        return to.translation(eye).rotateZ(Math.toRadians(3 * swing + kick + .55 * Math.sin(clock * .034) * sway)).rotateX(Math.toRadians(-14 * swing)).rotateY(Math.toRadians(twist)).translate(0, -s, 0);
    }

    // ---- where the seam pulls ----
    /** The end of the seam strand: the hole of the first stitch, then the stitch that is coming out, and at last the closed cloth at the top. */
    private static void pull(double t, double[] to) {
        double i = clamp((t - 21.5) / 23) * (MIDS.length - 1); int n = (int) i; double[] p = MIDS[n], q = MIDS[Math.min(MIDS.length - 1, n + 1)];
        double out = smooth((t - 20) / 2.5), u = 1 - out, bow = 1 - u * u, go = smooth((t - 21.5) / 2), up = smooth((t - 43) / 8);
        double z0 = MIDS[0][2], fx = FIRST_X * u, fy = -.03 + .66 * bow + 1.4 * out * bow, fz = z0 + (FIRST_Z - z0) * u;
        double x = fx + (p[0] + (q[0] - p[0]) * (i - n) - fx) * go, y = fy + (p[1] + (q[1] - p[1]) * (i - n) - fy) * go, z = fz + (p[2] + (q[2] - p[2]) * (i - n) - fz) * go;
        to[0] = x - x * up; to[1] = y + (TOP_Y - y) * up; to[2] = z + (TOP_Z - z) * up;
    }
    /** How loose the strand of the seam is: 1 hangs, 0 straight. */
    public static double slack(boolean held, double arrival, double t) { double h = held ? arrival < 0 ? 1 : smooth((arrival - TAKEN) / (HERS - TAKEN)) : 0; return (1 - .7 * h) * (1 - smooth((t - LET) / (HIT - LET))); }
    /** From the middle of the hole out of its north side to the seam. */
    private void seam(double t, double slack) {
        double s = seat(t); at(0, s, 0, in); at(0, s, -OUT, lip); at(0, s, -.22, hole); pull(t, end);
        c[0] = (lip[0] + end[0]) / 2 - 1.5 * slack; c[1] = (lip[1] + end[1]) / 2 - 3.0 * slack; c[2] = (lip[2] + end[2]) / 2 - .6 * slack;
        turn(seam, c); for (int i = 0; i < 19; i++) bend(from, c, end, i / 18.0, seam, i + 5);
    }
    /** Points 0 to 4: out of the hole and around its edge, without a corner. {@code from} is where the open strand begins. */
    private void turn(double[] p, double[] to) { double k = Math.min(1, .45 / dist(lip, to)); for (int j = 0; j < 3; j++) from[j] = lip[j] + (to[j] - lip[j]) * k; put(p, 0, in); for (int i = 0; i < 4; i++) bend(hole, lip, from, i / 4.0, p, i + 1); }

    // ---- her side ----
    /** 0: the knot is against the eye. 1: it is in her hand. */
    public static double hers(boolean there, double arrival, double t) { if (!there) return 0; double h = arrival < 0 ? 1 : smooth((arrival - TAKEN) / (HERS - TAKEN)); return h * (1 - Math.pow(clamp((t - LET) / (HIT - LET)), 1.7)); }
    /** The way from the hole to her hand. It goes over the rail of the cloths and through their opening while they are there. */
    private void way(double[] hand, double arrival) {
        at(0, LOW, 0, in); at(0, LOW, OUT, lip); at(0, LOW, .22, hole);
        double tall = arrival < 0 ? 0 : tall(arrival), hem = SewnCloth.TALL * (1 - tall);
        double d = dist(lip, hand), sag = Math.sqrt(Math.max(0, 3 * d * (d * .003) / 8)); // a rope three thousandths longer than the way
        if (tall <= .01) {
            c[0] = (lip[0] + hand[0]) / 2; c[1] = (lip[1] + hand[1]) / 2 - 2 * sag; c[2] = (lip[2] + hand[2]) / 2;
            turn(way, c); for (int i = 0; i < 19; i++) bend(from, c, hand, i / 18.0, way, i + 5); return;
        }
        double[] rail = corner[1]; int n = 2;
        double zr = CLOTH_Z - CLOTH_DEEP + .22, k = (zr - lip[2]) / (hand[2] - lip[2]); mix(lip, hand, k, rail); rail[1] = Math.max(rail[1], SewnCloth.TALL + .16); // over the rail
        double zf = Math.min(CLOTH_Z + CLOTH_DEEP + .06, hand[2] - .12);
        if (zf > CLOTH_Z + CLOTH_DEEP - .45) {
            double[] gap = corner[n++]; mix(rail, hand, (zf - rail[2]) / (hand[2] - rail[2]), gap);
            double y = Math.min(gap[1], Math.max(hand[1] + .25, hem - .30)), room = SewnCloth.open(slit(arrival), y / SewnCloth.TALL) - .22, x = Math.max(-room, Math.min(room, gap[0]));
            gap[0] = x + (gap[0] - x) * smooth((hem - 1.9) / 1.2); gap[1] = y; gap[2] = zf;
        }
        turn(way, rail); System.arraycopy(from, 0, corner[0], 0, 3); System.arraycopy(hand, 0, corner[n++], 0, 3);
        along[0] = 0; for (int i = 1; i < n; i++) along[i] = along[i - 1] + dist(corner[i - 1], corner[i]); double all = along[n - 1];
        for (int i = 0, j = 1; i < 19; i++) { double l = all * i / 18; while (j < n - 1 && l > along[j]) j++; double m = (l - along[j - 1]) / (along[j] - along[j - 1]); for (int x = 0; x < 3; x++) way[(i + 5) * 3 + x] = corner[j - 1][x] + (corner[j][x] - corner[j - 1][x]) * m; }
        for (int j = 1; j < n - 1; j++) put(way, Math.min(POINTS - 2, 5 + (int) Math.round(along[j] / all * 18)), corner[j]); // a point on each corner, and the last one stays in her hand
    }
    /** The part of the way that is left, with the knot at its end: a loose end whips. */
    private void tail(double left, double t) {
        if (left <= .001) { double s = seat(t); tailPoints = 3; at(0, s, 0, w); put(tail, 0, w); at(0, s, .2, w); put(tail, 1, w); at(0, s, .20 + KNOT_HALF * .75, w); put(tail, 2, w); return; }
        tailPoints = POINTS; if (left >= .999) { System.arraycopy(way, 0, tail, 0, way.length); return; }
        double wild = t > LET ? Math.sin(Math.PI * left) : 0, all = 0; for (int i = 1; i < POINTS; i++) all += step(way, i);
        for (int i = 0; i < POINTS; i++) {
            double u = Math.pow(i / 23.0, 1.6) * left, l = u * all, free = u / Math.max(.05, left), d = step(way, 1); int j = 1; while (j < POINTS - 1 && l > d) { l -= d; d = step(way, ++j); }
            double m = d < 1e-9 ? 0 : Math.min(1, l / d); for (int x = 0; x < 3; x++) tail[i * 3 + x] = way[j * 3 - 3 + x] + (way[j * 3 + x] - way[j * 3 - 3 + x]) * m;
            tail[i * 3] += wild * .55 * free * Math.sin(5.5 * u + t * 1.1); tail[i * 3 + 1] -= wild * .5 * free * free;
        }
        System.arraycopy(way, 0, tail, 0, 3);
    }
    /** Two turns of a helix around the end of the tail; half as large while it is in her hand. */
    private void knot(double left, double t) {
        int e = (tailPoints - 1) * 3;
        if (left > 0) v.set(tail[e] - tail[e - 3], tail[e + 1] - tail[e - 2], tail[e + 2] - tail[e - 1]).div(Math.max(.01, step(tail, tailPoints - 1)));
        else { needle.transformPosition(a.set(0, 0, 0)); needle.transformPosition(v.set(.5, 1, .1)).sub(a).normalize(); }
        a.set(v).cross(Math.abs(v.y) < .9 ? b.set(0, 1, 0) : b.set(1, 0, 0)).normalize(); b.set(v).cross(a);
        double size = 1 - .5 * smooth((left - .88) / .12); knotHalf = .075 * size;
        for (int i = 0; i < KNOT_POINTS; i++) {
            double g = i * 4 * Math.PI / 11, q = (i == 0 || i == 11 ? .03 : .095) * size, run = (-.15 + .30 * i / 11) * size, f = Math.cos(g) * q, h = Math.sin(g) * q;
            knot[i * 3] = tail[e] + v.x * run + a.x * f + b.x * h; knot[i * 3 + 1] = tail[e + 1] + v.y * run + a.y * f + b.y * h; knot[i * 3 + 2] = tail[e + 2] + v.z * run + a.z * f + b.z * h;
        }
    }

    // ---- small things ----
    private void at(double x, double y, double z, double[] to) { needle.transformPosition(v.set(x, y, z)); to[0] = v.x; to[1] = v.y; to[2] = v.z; }
    private static void put(double[] p, int i, double[] q) { System.arraycopy(q, 0, p, i * 3, 3); }
    private static void mix(double[] a, double[] b, double k, double[] to) { for (int i = 0; i < 3; i++) to[i] = a[i] + (b[i] - a[i]) * k; }
    private static void bend(double[] a, double[] c, double[] b, double k, double[] to, int i) { double r = 1 - k; for (int x = 0; x < 3; x++) to[i * 3 + x] = r * r * a[x] + 2 * r * k * c[x] + k * k * b[x]; }
    private static double dist(double[] a, double[] b) { double x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2]; return Math.sqrt(x * x + y * y + z * z); }
    /** From the point before {@code i} to it. */
    private static double step(double[] p, int i) { double x = p[i * 3] - p[i * 3 - 3], y = p[i * 3 + 1] - p[i * 3 - 2], z = p[i * 3 + 2] - p[i * 3 - 1]; return Math.sqrt(x * x + y * y + z * z); }
}
