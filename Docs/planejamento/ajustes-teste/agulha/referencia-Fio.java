package agulha;
import com.bleachmod.client.world.sewn.*;
import com.bleachmod.common.world.sewn.SewnScene;
import org.joml.*;
import java.lang.Math;
import static com.bleachmod.common.world.sewn.SewnScene.*;

/**
 * Reference of the proposal, as pure numbers (room space: x east, y up from the feet, z south; ticks). One thread, one knot: the knot is on the south side of
 * the hole, the thread goes through the hole from south to north, and what is north of it is the seam. Nothing here moves without the thread moving first.
 */
final class Fio {
    /** Half of the thread, half of the knot, and how far from the middle of the needle both strands turn. */
    static final double R = .05, KNOT = .17, OUT = .36;
    /** Height of the thread in the hole: lying on its lower end, or pulled against its upper end. */
    static final double LOW = 16.05, HIGH = 18.45;
    /** Name: she opens her hand; the knot hits the eye; the pull climbs over the needle; the point is out of the cloth. */
    static final double LET = 14.5, HIT = 20, RISE = 34, FREE = 40.5;
    /** Arrival: the knot goes down behind the curtain, and is in her hand. */
    static final double TAKEN = 28, HERS = 36;
    static final double[] TOP = {0, 85.3, -24}; static final double HANG_Y = 4.7, HANG_Z = -24;
    static final int STITCHES = SewnRoom.STITCHES; static final double[] FIRST = {2.62, 0, SewnRoom.stitch(0)[2] + .5 * (.7 + .6 * SewnMesh.dice(0, 22))};

    // ---- needle ----
    static double seat(double t) { return LOW + (HIGH - LOW) * smooth((t - 33.5) / 4); }
    /** {@code t}: ticks into the name, 0 before, NAME after. {@code clock}: any clock that keeps running, for the sway. */
    static Matrix4d needle(double t, double clock) {
        double held = 1 - smooth((t - HIT) / (RISE - HIT)), tap = t > HIT ? 1.1 * Math.exp(-(t - HIT) / 2.2) * Math.sin(2.0 * (t - HIT)) : 0;
        double lean = 3 + 5.5 * held + tap * .5, tip = -3 - 11 * (1 - held) - tap; double sway = smooth((t - 60) / 20);
        // Stuck: it only turns where the cloth holds it.
        var stuck = new Matrix4d().translation(-.192, 0, -13.067).rotateZ(Math.toRadians(lean)).rotateX(Math.toRadians(tip)).translate(0, -1.3, 0); if (t <= RISE) return stuck;
        // Hanging: the eye goes where the thread takes it, the rest swings under it and dies out.
        double s = seat(t), l = lift(t), swing = t < FREE ? 1 : Math.exp(-(t - FREE) / 11) * Math.cos((t - FREE) * 2 * Math.PI / 26) * (1 - smooth((t - 62) / 18)); Vector3d eye = stuck.transformPosition(new Vector3d(0, s, 0));
        double side = .28 * Math.sin(clock * .020) * sway; eye.set(eye.x + (side - eye.x) * l, eye.y + (HANG_Y + HIGH - eye.y) * l, eye.z + (HANG_Z - eye.z) * l * l);
        double kick = t < FREE ? 0 : -6.5 * Math.exp(-(t - FREE) / 13) * Math.sin((t - FREE) * 2 * Math.PI / 28) * (1 - smooth((t - 62) / 18));
        double twist = -(30 + 8 * Math.sin(clock * .017)) * smooth((t - FREE) / 34); // the thread unwinds: a darker side of the steel is seen against the pale silk
        return new Matrix4d().translation(eye).rotateZ(Math.toRadians(3 * swing + kick + .55 * Math.sin(clock * .034) * sway)).rotateX(Math.toRadians(-14 * swing)).rotateY(Math.toRadians(twist)).translate(0, -s, 0);
    }

    // ---- where the seam pulls ----
    /** The end of the seam strand: the hole of the first stitch, then the stitch that is coming out, and at last the closed cloth at the top. */
    static double[] pull(double t) {
        double i = clamp((t - 21.5) / 23) * (STITCHES - 1); int n = (int) i; double[] a = mid(n), b = mid(Math.min(STITCHES - 1, n + 1)), p = mix(a, b, i - n); double out = smooth((t - 20) / 2.5), u = 1 - out, bow = 1 - u * u;
        double[] first = {FIRST[0] * u, -.03 + .66 * bow + 1.4 * out * bow, SewnRoom.stitch(0)[2] + (FIRST[2] - SewnRoom.stitch(0)[2]) * u}; p = mix(first, p, smooth((t - 21.5) / 2)); return mix(p, TOP, smooth((t - 43) / 8));
    }
    private static double[] mid(int i) { double[] s = SewnRoom.stitch(i).clone(); if (i < SewnRoom.FLOOR_STITCHES) s[1] = 1.3; return s; }
    static double[] mix(double[] a, double[] b, double k) { return new double[]{a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k}; }
    static double[] at(Matrix4d m, double x, double y, double z) { var v = m.transformPosition(new Vector3d(x, y, z)); return new double[]{v.x, v.y, v.z}; }

    /** From the middle of the hole out of its north side to the seam: 24 points at most. {@code slack}: 1 hangs, 0 straight. */
    static double[][] seam(Matrix4d m, double t, double slack) {
        double s = seat(t); double[] in = at(m, 0, s, 0), lip = at(m, 0, s, -OUT), end = pull(t); var p = new double[24][]; p[0] = in; double[] c = {(lip[0] + end[0]) / 2 - 1.5 * slack, (lip[1] + end[1]) / 2 - 3.0 * slack, (lip[2] + end[2]) / 2 - .6 * slack};
        double[] from = turn(p, at(m, 0, s, -.22), lip, c); for (int i = 0; i < 19; i++) p[i + 5] = bend(from, c, end, i / 18.0); return p;
    }
    /** Points 1 to 4: around the edge of the hole, without a corner. Where the open strand begins. */
    private static double[] turn(double[][] p, double[] hole, double[] lip, double[] to) { double d = dist(lip, to); double[] from = mix(lip, to, Math.min(1, .45 / d)); for (int i = 0; i < 4; i++) p[i + 1] = bend(hole, lip, from, i / 4.0); return from; }
    /** How loose the strand of the seam is. */
    static double slack(boolean hers, double arrival, double t) { double h = hers ? arrival < 0 ? 1 : smooth((arrival - TAKEN) / (HERS - TAKEN)) : 0; return (1 - .7 * h) * (1 - smooth((t - LET) / (HIT - LET))); }

    // ---- her side ----
    /** The way from the hole to her hand. {@code arrival}: ticks into the arrival or -1. Goes over the rail of the cloths and through their opening while they are there. {@code rope}: how long it is, for the sag. */
    static double[][] way(Matrix4d m, double[] hand, double arrival) {
        double[] in = at(m, 0, LOW, 0), lip = at(m, 0, LOW, OUT); double tall = arrival < 0 ? 0 : tall(arrival), hem = SewnCloth.TALL * (1 - tall); double[] rail = null, gap = null;
        if (tall > .01) {
            double zr = CLOTH_Z - CLOTH_DEEP + .22, k = (zr - lip[2]) / (hand[2] - lip[2]); double[] s = mix(lip, hand, k); s[1] = Math.max(s[1], SewnCloth.TALL + .16); rail = s; // over the rail
            double zf = Math.min(CLOTH_Z + CLOTH_DEEP + .06, hand[2] - .12); if (zf > CLOTH_Z + CLOTH_DEEP - .45) { double kf = (zf - rail[2]) / (hand[2] - rail[2]); double[] g = mix(rail, hand, kf); double low = Math.max(hand[1] + .25, hem - .30), y = Math.min(g[1], low), room = SewnCloth.open(slit(arrival), y / SewnCloth.TALL) - .22, x = Math.max(-room, Math.min(room, g[0])); gap = new double[]{x + (g[0] - x) * smooth((hem - 1.9) / 1.2), y, zf}; }
        }
        double d = dist(lip, hand), sag = Math.sqrt(Math.max(0, 3 * d * (d * .003) / 8)); // three thousandths longer than the way
        var p = new double[24][]; p[0] = in; double[] hole = at(m, 0, LOW, .22); if (rail == null) { double[] c = {(lip[0] + hand[0]) / 2, (lip[1] + hand[1]) / 2 - 2 * sag, (lip[2] + hand[2]) / 2}, from = turn(p, hole, lip, c); for (int i = 0; i < 19; i++) p[i + 5] = bend(from, c, hand, i / 18.0); return p; }
        double[] from = turn(p, hole, lip, rail); double[][] q = gap == null ? new double[][]{from, rail, hand} : new double[][]{from, rail, gap, hand}; double[] at = new double[q.length]; for (int i = 1; i < q.length; i++) at[i] = at[i - 1] + dist(q[i - 1], q[i]); double all = at[q.length - 1];
        for (int i = 0; i < 19; i++) { double l = all * i / 18; int j = 1; while (j < q.length - 1 && l > at[j]) j++; p[i + 5] = mix(q[j - 1], q[j], (l - at[j - 1]) / (at[j] - at[j - 1])); } // corners on points: snap the nearest one
        for (int j = 1; j < q.length - 1; j++) p[5 + (int) Math.round(at[j] / all * 18)] = q[j]; return p;
    }
    /** 0: the knot is against the eye. 1: it is in her hand. */
    static double hers(boolean there, double arrival, double t) { if (!there) return 0; double h = arrival < 0 ? 1 : smooth((arrival - TAKEN) / (HERS - TAKEN)); return h * (1 - Math.pow(clamp((t - LET) / (HIT - LET)), 1.7)); }
    /** The part of the way that is left, with the knot at its end: a loose end whips. The last point is the middle of the knot. */
    static double[][] tail(double[][] way, Matrix4d m, double left, double t) {
        double s = seat(t); double[] rest = at(m, 0, s, .20 + KNOT * .75); if (left <= .001) return new double[][]{at(m, 0, s, 0), at(m, 0, s, .2), rest};
        if (left >= .999) return way; double wild = t > LET ? Math.sin(Math.PI * left) : 0; var p = new double[24][]; for (int i = 0; i < 24; i++) { double u = Math.pow(i / 23.0, 1.6) * left; p[i] = along(way, u); double free = u / Math.max(.05, left); p[i][0] += wild * .55 * free * Math.sin(5.5 * u + t * 1.1); p[i][1] -= wild * .5 * free * free; } p[0] = way[0].clone(); return p;
    }
    static double[] along(double[][] w, double u) { double all = 0; for (int i = 1; i < w.length; i++) all += dist(w[i - 1], w[i]); double l = u * all; for (int i = 1; i < w.length; i++) { double d = dist(w[i - 1], w[i]); if (l <= d || i == w.length - 1) return mix(w[i - 1], w[i], d < 1e-9 ? 0 : Math.min(1, l / d)); l -= d; } return w[w.length - 1].clone(); }
    static double dist(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }
    static double[] bend(double[] a, double[] c, double[] b, double k) { double r = 1 - k; double[] o = new double[3]; for (int i = 0; i < 3; i++) o[i] = r * r * a[i] + 2 * r * k * c[i] + k * k * b[i]; return o; }

    // ---- is a point inside the steel? ----
    private static final double[][] BODY = {{0, .02, .02}, {1.2, .09, .09}, {3.2, .16, .15}, {6, .22, .20}, {10, .27, .23}, {14.2, .30, .23}, {15.4, .40, .22}}, LOOP = {{15.4, 0, .40}, {16.2, .20, .52}, {17.0, .27, .58}, {17.8, .27, .57}, {18.4, .18, .46}, {18.75, 0, .32}}, CAP = {{18.75, .32, .20}, {19, .16, .14}};
    static boolean steel(double x, double y, double z) {
        for (double[][] s : new double[][][]{BODY, CAP}) for (int i = 0; i + 1 < s.length; i++) if (y >= s[i][0] && y <= s[i + 1][0]) { double k = (y - s[i][0]) / (s[i + 1][0] - s[i][0]); if (Math.abs(x) <= s[i][1] + (s[i + 1][1] - s[i][1]) * k && Math.abs(z) <= s[i][2] + (s[i + 1][2] - s[i][2]) * k) return true; }
        for (int i = 0; i + 1 < LOOP.length; i++) if (y >= LOOP[i][0] && y <= LOOP[i + 1][0]) { double k = (y - LOOP[i][0]) / (LOOP[i + 1][0] - LOOP[i][0]), a = Math.abs(x); if (a >= LOOP[i][1] + (LOOP[i + 1][1] - LOOP[i][1]) * k && a <= LOOP[i][2] + (LOOP[i + 1][2] - LOOP[i][2]) * k && Math.abs(z) <= .20) return true; } return false;
    }
    /** Samples of a round thread of that half width that are inside the steel. */
    static int crossing(double[][] p, Matrix4d m, double r) {
        var inv = new Matrix4d(m).invert(); int bad = 0; for (int i = 1; i < p.length; i++) { double d = dist(p[i - 1], p[i]); int n = Math.max(1, (int) Math.ceil(d / .02)); if (dist(p[i], at(m, 0, 9, 0)) > 14 && d < 5 && dist(p[i - 1], at(m, 0, 9, 0)) > 14) continue; double[] w = {p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1], p[i][2] - p[i - 1][2]}; var way = inv.transformDirection(new Vector3d(w[0], w[1], w[2])).normalize(); var a = new Vector3d(way).cross(Math.abs(way.y) < .9 ? new Vector3d(0, 1, 0) : new Vector3d(1, 0, 0)).normalize(); var b = new Vector3d(way).cross(a);
            for (int k = 0; k <= n; k++) { double[] q = mix(p[i - 1], p[i], k / (double) n); var v = inv.transformPosition(new Vector3d(q[0], q[1], q[2])); boolean in = steel(v.x, v.y, v.z); for (int j = 0; j < 8 && !in; j++) { double c = Math.cos(j * Math.PI / 4) * r, e = Math.sin(j * Math.PI / 4) * r; in = steel(v.x + a.x * c + b.x * e, v.y + a.y * c + b.y * e, v.z + a.z * c + b.z * e); } if (in) bad++; } } return bad;
    }
}
