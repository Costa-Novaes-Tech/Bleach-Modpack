package com.bleachmod.client.world.sewn;

import com.bleachmod.common.world.sewn.*;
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
}
