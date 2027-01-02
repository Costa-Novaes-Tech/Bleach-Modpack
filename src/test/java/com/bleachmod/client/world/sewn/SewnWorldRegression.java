package com.bleachmod.client.world.sewn;

import com.bleachmod.common.world.sewn.*;
import org.joml.*;
import java.lang.Math;
import java.util.*;

/** The shapes and the clock of the sewn world, without the game. */
public final class SewnWorldRegression {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    /** The room stays finite and light at every moment, and never comes near a place the player can reach. */
    public static void roomIsWholeAndFarAway() {
        for (int t = 0; t <= SewnScene.NAME; t += 4) { double[] near = {1e9}; int[] n = {0}; var room = new SewnRoom((x, y, z, c) -> { check(Double.isFinite(x + y + z), "Not a number"); n[0]++; if (y > .5 && y < 12) near[0] = Math.min(near[0], Math.hypot(Math.max(0, Math.abs(x) - 48), Math.max(0, Math.abs(z) - 48))); }, t); room.build(); check(n[0] == room.quads * 4 && room.quads < 6500, "Too many sides: " + room.quads); check(near[0] > 8, "The curtain is " + near[0] + " blocks from the player at " + t); }
    }
    /** The halves are pushed together, never through each other or over the south. */
    public static void doorNeverFoldsOver() {
        for (int t = 0; t <= SewnScene.NAME; t++) for (int d = 0; d < 89; d += 3) { double tilt = Math.toRadians(d), before = -1; double door = SewnRoom.opening(tilt, t); check(door >= 0, "Closed too far"); for (int i = 0; i <= 200; i++) { double a = SewnRoom.turn(i / 200.0, tilt, door); check(a > before && a <= Math.PI + 1e-9, "Folded over at " + t + " " + d); before = a; } }
        check(SewnRoom.opening(0, 0) == 0 && SewnRoom.opening(0, SewnScene.NAME) == SewnScene.DOOR, "Not closed before or not open after");
    }
    /** No stitch holds what is already open, and nothing jumps: no flash. */
    public static void stitchesLeaveBeforeTheDoor() {
        for (int i = SewnRoom.FLOOR_STITCHES; i < SewnRoom.STITCHES; i++) { var at = SewnRoom.stitch(i); double h = Math.asin(Math.min(1, (at[1] + .6) / SewnRoom.TALL)); for (int t = 0; t <= SewnScene.NAME; t++) check(SewnScene.loose(i, SewnRoom.STITCHES, t) >= .99 || SewnRoom.opening(h, t) < .06, "Stitch " + i + " holds an open sky at " + t); }
        for (int t = 0; t < SewnScene.NAME; t++) check(SewnScene.door(0, t + 1) - SewnScene.door(0, t) < .06 && SewnScene.lift(t + 1) - SewnScene.lift(t) < .06, "A jump at " + t);
        check(SewnScene.door(1, SewnScene.NAME) >= 1 && SewnScene.loose(SewnRoom.STITCHES - 1, SewnRoom.STITCHES, SewnScene.NAME) >= 1, "Not finished in four seconds");
    }
    /** At most 24, five seconds each, only for walking on the ground. */
    public static void stepsAreFewAndGo() {
        var s = new SewnSteps(); double x = 0; int t = 0; for (; t < 400; t++) { s.walk(1, x += .28, 0, true, t); s.walk(2, 0, x, true, t); s.expire(t); check(s.all().size() <= SewnSteps.MOST, "Too many"); } check(s.all().size() == SewnSteps.MOST, "Too few: " + s.all().size()); final int stop = t; for (var one : s.all()) check(one.left(stop + 100) == 0, "Lasts too long");
        s.expire(t + 101); check(s.all().isEmpty(), "Still there after five seconds"); s.walk(1, x + 200, 0, true, t + 102); check(s.all().isEmpty(), "Carried away is not walked"); for (int i = 0; i < 20; i++) s.walk(1, x + 200 + i, 0, false, t + 103 + i); check(s.all().isEmpty(), "Stitches in the air");
    }
    /** The cloths are closed when she is put there, she never touches them, and they are gone at the end. */
    public static void clothsHideHerBirth() {
        check(SewnScene.tall(SewnScene.BORN) >= 1 && SewnCloth.open(SewnScene.slit(SewnScene.BORN), 0) < 0, "Open at her birth");
        for (double t = SewnScene.BORN; t < SewnScene.THERE; t += .5) {
            double x = SewnScene.x(t) - SewnScene.CLOTH_X, z = SewnScene.z(t) - SewnScene.CLOTH_Z, at = t; double[] near = {9}; int[] n = {0}; double[] q = new double[12]; // every edge of the real cloth against her body, up to her head
            new SewnCloth((cx, cy, cz, c) -> { int k = n[0]++ % 4; q[k * 3] = cx; q[k * 3 + 1] = cy; q[k * 3 + 2] = cz; if (k < 3) return; for (int a = 0; a < 4; a++) { int b = (a + 1) % 4; for (int s = 0; s <= 4; s++) { double m = s / 4.0, y = q[a * 3 + 1] + (q[b * 3 + 1] - q[a * 3 + 1]) * m; if (y < 2.1) near[0] = Math.min(near[0], Math.hypot(q[a * 3] + (q[b * 3] - q[a * 3]) * m - x, q[a * 3 + 2] + (q[b * 3 + 2] - q[a * 3 + 2]) * m - z)); } } }, SewnScene.tall(t), SewnScene.slit(t), 1, 0, 1, 0, 9).build();
            check(n[0] > 0 && near[0] > .36, "She goes through the cloth at " + at + ": " + near[0]);
        }
        // Straight down: as wide at the floor as at the top, and far above her head.
        double[] foot = {0}, head = {0}, top = {0}; new SewnCloth((x, y, z, c) -> { top[0] = Math.max(top[0], y); if (y < .2) foot[0] = Math.max(foot[0], x); if (y > SewnCloth.TALL * .9) head[0] = Math.max(head[0], x); }, 1, 0, 1, 0, 1, 0, 9).build(); check(top[0] > 10 && Math.abs(foot[0] - head[0]) < .1, "Not a straight tall curtain");
        check(SewnScene.tall(SewnScene.ARRIVAL) == 0 && SewnScene.way(SewnScene.THERE) >= 1, "Not finished");
    }
    /** Sewn by hand: every stitch leans, no two gaps are alike and none is as long as the one before. */
    public static void stitchesOfTheFloorAreUneven() {
        var all = SewnSeam.STITCHES; double before = all[all.length - 1][0] - 16; var gaps = new java.util.TreeSet<Long>(); for (int i = 0; i < all.length; i++) { var s = all[i]; check(Math.abs(s[2]) / s[1] > .15 && Math.abs(s[2]) / s[1] < .75, "Stitch " + i + " is a sleeper of a track"); check(s[1] < .95 && s[0] >= 0 && s[0] < 16, "Stitch " + i + " leaves the cloth"); gaps.add(Math.round((s[0] - before) * 20)); before = s[0]; } check(gaps.size() >= 9, "Too regular: " + gaps);
    }
    // ---- the needle and the thread ----
    private static final int REST = 0, ARRIVING = 1, NAMING = 2, AFTER = 3;
    private static final double[] LENGTH = {130, SewnScene.ARRIVAL, SewnScene.NAME, 130};
    /** Her fingers from where she stands, as drawn: tick of the arrival, east, up, south. The last one is how she holds it from then on. */
    private static final double[][] FINGERS = {{28, .44, .72, .26}, {40, .45, .72, .26}, {44, .27, 1.40, .69}, {52, .46, 1.37, .80}, {60, .74, 1.32, .64}, {68, .44, .87, .36}, {92, .51, .72, .08}, {100, .18, .92, .51}, {104, .27, 1.07, .49}, {108, .61, 1.74, .10}, {124, .60, 1.69, .19}};
    private static double[] fingers(double arrival) {
        if (arrival >= 0 && arrival < SewnScene.BORN) return null; double at = arrival < 0 ? SewnScene.ARRIVAL : arrival, s = arrival < 0 ? SewnScene.THERE : Math.min(arrival, SewnScene.THERE); int i = 1; while (i < FINGERS.length - 1 && at > FINGERS[i][0]) i++; double[] a = FINGERS[i - 1], b = FINGERS[i]; double k = SewnScene.clamp((at - a[0]) / (b[0] - a[0]));
        return new double[]{SewnScene.x(s) + a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k, SewnScene.z(s) + a[3] + (b[3] - a[3]) * k};
    }
    private static SewnThread thread(int scene, double age) {
        var made = new SewnThread(); double arrival = scene == ARRIVING ? age : -1, t = scene == NAMING ? age : scene == AFTER ? SewnScene.NAME : 0; var hand = fingers(arrival); made.update(t, age, false, arrival, hand, hand != null && scene != AFTER); return made;
    }
    /** The thread lies in the eye and goes through it, never through the steel; both strands start at the same place, and hers ends in her fingers while she holds it. */
    public static void threadGoesThroughTheEyeAndNeverThroughTheSteel() {
        for (int scene = REST; scene <= AFTER; scene++) for (double age = 0; age <= LENGTH[scene]; age += .5) {
            var th = thread(scene, age); check(th.tailPoints <= SewnThread.POINTS && SewnThread.POINTS <= 24 && SewnThread.KNOT_POINTS <= 24, "Too many points");
            int bad = steel(th.tail, th.tailPoints, th.needle) + steel(th.seam, SewnThread.POINTS, th.needle); check(bad == 0, "Thread in the steel, scene " + scene + " at " + age + ": " + bad);
            for (int i = 0; i < 3; i++) check(Math.abs(th.tail[i] - th.seam[i]) < 1e-9, "Two threads, scene " + scene + " at " + age);
            if (scene == REST || scene == NAMING && age <= SewnThread.LET || scene == ARRIVING && age >= SewnThread.HERS) { var hand = fingers(scene == ARRIVING ? age : -1); int e = (th.tailPoints - 1) * 3; double d = Math.sqrt(sq(th.tail[e] - hand[0]) + sq(th.tail[e + 1] - hand[1]) + sq(th.tail[e + 2] - hand[2])); check(d < .05, "Not in her hand, scene " + scene + " at " + age + ": " + d); }
        }
    }
    /** Nothing of it goes through the cloths of her arrival; only her own fist holds the edge. */
    public static void threadStaysOutOfTheCloths() {
        for (double age = 0; age < SewnScene.ARRIVAL; age += .5) {
            var th = thread(ARRIVING, age); var quads = new java.util.ArrayList<double[][]>(); var q = new double[4][]; int[] n = {0};
            new SewnCloth((x, y, z, c) -> { q[n[0]++] = new double[]{x + SewnScene.CLOTH_X, y, z + SewnScene.CLOTH_Z}; if (n[0] == 4) { n[0] = 0; quads.add(q.clone()); } }, SewnScene.tall(age), SewnScene.slit(age), 1, age, 1, 0, 9).build();
            var fist = fingers(age);
            for (int strand = 0; strand < 2; strand++) { var p = strand == 0 ? th.tail : th.seam; int count = strand == 0 ? th.tailPoints : SewnThread.POINTS;
                for (int i = 1; i < count; i++) { double[] a = {p[i * 3 - 3], p[i * 3 - 2], p[i * 3 - 1]}, b = {p[i * 3], p[i * 3 + 1], p[i * 3 + 2]}; if (fist != null && Math.sqrt(sq(b[0] - fist[0]) + sq(b[1] - fist[1]) + sq(b[2] - fist[2])) <= .35) continue; for (var f : quads) check(!through(a, b, f[0], f[1], f[2]) && !through(a, b, f[0], f[2], f[3]), "Thread through the cloth at " + age + ", strand " + strand); }
            }
        }
    }
    /** The needle never moves before the thread pulls it, and never jumps. */
    public static void needleWaitsForTheThread() {
        var first = SewnThread.needle(new Matrix4d(), 0, 0, false); for (double t = 0; t <= SewnThread.HIT; t += .5) check(SewnThread.needle(new Matrix4d(), t, t, false).equals(first, 1e-12), "The needle moves before the knot hits it, at " + t);
        Vector3d before = null; for (double t = 0; t <= SewnScene.NAME + 130; t += .5) { var eye = SewnThread.needle(new Matrix4d(), Math.min(SewnScene.NAME, t), t, false).transformPosition(new Vector3d(0, SewnNeedle.EYE, 0)); if (before != null) check(eye.distance(before) <= .35, "The eye jumps " + eye.distance(before) + " at " + t); before = eye; }
        for (int i = 0; i < SewnRoom.STITCHES; i++) check(SewnScene.loose(i, SewnRoom.STITCHES, SewnThread.HIT) == 0, "Stitch " + i + " leaves before the pull");
    }
    private static double sq(double x) { return x * x; }
    /** Samples of a round thread, a little thicker than the real one, that are inside the steel. */
    private static int steel(double[] p, int count, Matrix4d m) {
        var inv = new Matrix4d(m).invert(); var middle = m.transformPosition(new Vector3d(0, 9, 0)); int bad = 0; double r = SewnThread.RADIUS + .005;
        for (int i = 1; i < count; i++) {
            var from = new Vector3d(p[i * 3 - 3], p[i * 3 - 2], p[i * 3 - 1]); var to = new Vector3d(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]); double d = from.distance(to); if (to.distance(middle) > 14 && from.distance(middle) > 14 && d < 5) continue;
            var way = inv.transformDirection(new Vector3d(to).sub(from)).normalize(); var a = new Vector3d(way).cross(Math.abs(way.y) < .9 ? new Vector3d(0, 1, 0) : new Vector3d(1, 0, 0)).normalize(); var b = new Vector3d(way).cross(a); int n = Math.max(1, (int) Math.ceil(d / .02));
            for (int k = 0; k <= n; k++) { var v = inv.transformPosition(new Vector3d(from).lerp(to, k / (double) n)); boolean in = inSteel(v.x, v.y, v.z); for (int j = 0; j < 8 && !in; j++) { double c = Math.cos(j * Math.PI / 4) * r, e = Math.sin(j * Math.PI / 4) * r; in = inSteel(v.x + a.x * c + b.x * e, v.y + a.y * c + b.y * e, v.z + a.z * c + b.z * e); } if (in) bad++; }
        }
        return bad;
    }
    /** Whether a point in the space of the needle is inside it. */
    private static boolean inSteel(double x, double y, double z) {
        for (double[][] s : new double[][][]{SewnNeedle.BODY, SewnNeedle.CAP}) for (int i = 0; i + 1 < s.length; i++) if (y >= s[i][0] && y <= s[i + 1][0]) { double k = (y - s[i][0]) / (s[i + 1][0] - s[i][0]); if (Math.abs(x) <= s[i][1] + (s[i + 1][1] - s[i][1]) * k && Math.abs(z) <= s[i][2] + (s[i + 1][2] - s[i][2]) * k) return true; }
        var loop = SewnNeedle.LOOP; for (int i = 0; i + 1 < loop.length; i++) if (y >= loop[i][0] && y <= loop[i + 1][0]) { double k = (y - loop[i][0]) / (loop[i + 1][0] - loop[i][0]), a = Math.abs(x); if (a >= loop[i][1] + (loop[i + 1][1] - loop[i][1]) * k && a <= loop[i][2] + (loop[i + 1][2] - loop[i][2]) * k && Math.abs(z) <= .20) return true; }
        return false;
    }
    private static boolean through(double[] o, double[] e, double[] a, double[] b, double[] c) {
        var d = new Vector3d(e[0] - o[0], e[1] - o[1], e[2] - o[2]); var u = new Vector3d(b[0] - a[0], b[1] - a[1], b[2] - a[2]); var v = new Vector3d(c[0] - a[0], c[1] - a[1], c[2] - a[2]); var h = new Vector3d(d).cross(v); double k = u.dot(h); if (Math.abs(k) < 1e-12) return false;
        var s = new Vector3d(o[0] - a[0], o[1] - a[1], o[2] - a[2]); double m = s.dot(h) / k; if (m < 0 || m > 1) return false; var q = new Vector3d(s).cross(u); double w = d.dot(q) / k; if (w < 0 || m + w > 1) return false; double t = v.dot(q) / k; return t > 0 && t < 1;
    }
}
