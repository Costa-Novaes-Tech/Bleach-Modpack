package com.bleachmod.common.visual;

/** The chain and the body of the Shikai of Hyorinmaru: the same sums as the picture. */
public final class CrescentRegression {
    private CrescentRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }
    private static void whole(CrescentChain c, double floor, double bx, double bz, String when) {
        for (int i = 0; i < CrescentChain.NODES; i++) { double[] p = c.at[i]; yes(Double.isFinite(p[0] + p[1] + p[2]), "Not a place at " + when); if (i == 0) continue; double[] q = c.at[i - 1]; double l = Math.sqrt((p[0] - q[0]) * (p[0] - q[0]) + (p[1] - q[1]) * (p[1] - q[1]) + (p[2] - q[2]) * (p[2] - q[2])); yes(Math.abs(l - c.length(i - 1)) < .012, "A link stretched " + l + " at " + when); yes(p[1] > floor - .03, "Under the ground by " + (floor - p[1]) + " at " + when); }
    }
    /** Standing, walking, running, turning, in a blow, after a Shunpo and with a low and a high frame rate: it is always as long as it is, over the ground and never lost. */
    public static void chain() {
        for (double dt : new double[]{.08, .33, 1, 2.5}) for (double pace : new double[]{0, .11, .28}) {
            var c = new CrescentChain(); double floor = 64, now = 0; for (int k = 0; now < 160; k++, now += dt) {
                double bx = now * pace, turn = now > 60 ? Math.sin((now - 60) * .2) * 1.4 : 0, swing = now > 100 ? Math.sin((now - 100) * .9) : 0, r = .42 + .9 * Math.abs(swing), x = bx + Math.sin(turn + swing * 2.2) * r, z = Math.cos(turn + swing * 2.2) * r, y = floor + .78 + .55 * swing; c.step(x, y, z, bx, floor, 0, .03, -.03, .003, now * .09, k == 0 ? 0 : dt, (a, b, d) -> floor); whole(c, floor, bx, 0, "tick " + now + ", step " + dt + ", pace " + pace);
            }
            c.step(900, 80, 900, 900, 79.2, 900, 0, 0, 0, 0, dt, (a, b, d) -> 79.2); yes(Math.abs(c.at[CrescentChain.NODES - 1][0] - 900) < 1.5, "It stayed behind after a jump");
        }
        var still = new CrescentChain(); for (int k = 0; k < 400; k++) still.step(.5, 65.6, 0, 0, 64, 0, 0, 0, 0, 0, .5, (a, b, d) -> 64); double[] end = still.at[CrescentChain.NODES - 1]; yes(Math.abs(end[0] - .5) < .05 && Math.abs(end[2]) < .05 && end[1] < 65.6 - CrescentChain.LINKS * CrescentChain.PITCH, "At rest it does not hang straight down");
        still.out = 0; for (int k = 0; k < 60; k++) still.step(.5, 65.6, 0, 0, 64, 0, 0, 0, 0, 0, .5, (a, b, d) -> Double.NaN); yes(still.at[CrescentChain.NODES - 2][1] > 65.55, "It does not go back into the grip");
    }
    /** The sword is upright before his face while the sky closes, up when the form changes, and his body is his again at the end. */
    public static void pose() {
        for (float sign : new float[]{1, -1}) for (double t = 0; t <= CrescentPose.LENGTH + 1; t += .25) { var s = CrescentPose.release(t, sign); yes(Double.isFinite(s.arm().lengthSqr() + s.free().lengthSqr() + s.item().lengthSqr() + s.body().lengthSqr() + s.down()) && s.weight() >= 0 && s.weight() <= 1, "Broken pose at " + t); }
        yes(CrescentPose.release(CrescentPose.LENGTH, 1).weight() == 0 && CrescentPose.release(-1, 1).weight() == 0, "He does not get his body back"); yes(CrescentPose.release(CrescentPose.COMMIT, 1).head() < -.3, "He does not look up when it bursts");
        double[] rest = {.56, -.5, -.7, -.3, .6, -.7}; for (double t = 0; t < CrescentPose.HAND_LENGTH; t += .25) for (double v : CrescentPose.firstPerson(t, rest)) yes(Double.isFinite(v), "Broken hand at " + t); double[] up = CrescentPose.firstPerson(10, rest); yes(up[4] > .9 && up[0] > .1, "Through his eyes the blade is not upright and to the side");
    }
    private static double far(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }
    private static CrescentPath thrown(double side, double away, double wide, double tall) {
        var p = new CrescentPath(); double floor = 64; p.ground = (x, y, z) -> floor; p.side = side; p.feet[1] = floor; double[] ring = {-.5 * side, floor + .85, .2}, fist = {.35 * side, floor + 1.25, .55}; System.arraycopy(ring, 0, p.ring, 0, 3); System.arraycopy(fist, 0, p.fist, 0, 3);
        for (int i = 0; i < CrescentChain.NODES; i++) { p.rest[i][0] = ring[0]; p.rest[i][1] = ring[1] - Math.min(i, CrescentChain.NODES - 2) * CrescentChain.PITCH - (i == CrescentChain.NODES - 1 ? .3 : 0); p.rest[i][2] = ring[2]; }
        p.body = away > 0; p.at[0] = .2 * away; p.at[1] = floor; p.at[2] = Math.abs(away); p.wide = wide; p.tall = tall; p.turned = 1.1; p.to[0] = 0; p.to[1] = floor + 1; p.to[2] = Math.abs(away); return p;
    }
    /** The chain of the attack is the one of the grip before and after, goes to whom it takes and around him, is straight on every pull and only then, and never goes under the ground or out of sight. */
    public static void thrown() {
        for (double side : new double[]{1, -1}) for (double away : new double[]{1.3, 4, 9, 12, -3, -12}) for (double wide : new double[]{.6, 1.4}) {
            double tall = wide < 1 ? 1.8 : 2.9; var p = thrown(side, away, wide, tall); p.loose = away > 0 ? CrescentPath.LOOSE : CrescentPath.CATCH + 1; double[] last = null; String who = "side " + side + ", away " + away + ", wide " + wide;
            for (double t = 0; t <= CrescentPath.over(p.loose) + 1; t += .125) {
                p.pulled = away < 0 || t < CrescentPath.FIRST ? Double.NaN : Math.min(CrescentPath.LAST, Math.floor(t / CrescentPath.EVERY) * CrescentPath.EVERY); p.step(t); String when = " at " + t + ", " + who; double[] moon = p.line[CrescentPath.NODES - 1]; var ghost = new CrescentPath(); ghost.as(p); ghost.step(t); yes(far(ghost.line[CrescentPath.NODES - 1], moon) < 1e-9 && far(ghost.line[3], p.line[3]) < 1e-9, "The trail is of another throw" + when);
                for (double[] q : p.line) { yes(Double.isFinite(q[0] + q[1] + q[2]), "Not a place" + when); yes(q[1] > 64, "Under the ground" + when); } yes(far(p.line[0], p.ring) < 1e-6, "It does not start at the grip" + when); double w = p.way[0] * p.flat[0] + p.way[1] * p.flat[1] + p.way[2] * p.flat[2]; yes(Math.abs(w) < 1e-6 && Math.abs(far(p.way, new double[3]) - 1) < 1e-6 && Math.abs(far(p.flat, new double[3]) - 1) < 1e-6, "The crescent is bent" + when);
                if (last != null) yes(far(last, moon) < 1.4, "The crescent jumps " + far(last, moon) + when); last = moon.clone();
                if (away > 0 && t >= CrescentPath.CATCH && t < p.loose) { double r = Math.hypot(moon[0] - p.at[0], moon[2] - p.at[2]); yes(r < wide * .5 + .8 && moon[1] > p.at[1] + tall * .2 && moon[1] < p.at[1] + tall * .8, "It does not hold him" + when); }
                if (away > 0 && t >= CrescentPath.FIRST && t < p.loose) { double x = t - p.pulled; if (x < .5) yes(p.sag < .02, "It hangs on a pull" + when); if (x > 1.9 && x < 2.9 && p.pulled < CrescentPath.LAST && away > 2) yes(p.sag > .05, "It does not hang between two pulls" + when); }
            }
            for (int i = 0; i < CrescentPath.NODES; i++) { double r = (double) i / (CrescentPath.NODES - 1) * (CrescentChain.NODES - 2), y = p.ring[1] - r * CrescentChain.PITCH; yes(Math.abs(p.line[i][1] - y) < 1e-3 && Math.abs(p.line[i][0] - p.ring[0]) < 1e-3, "It is not home, " + who); }
        }
        yes(CrescentPath.slack(20, 12) > 1.5, "A chain that did not pull looks as if it did"); yes(CrescentPath.pose(30, 20) == CrescentPath.LOOSE + 10 && CrescentPath.pose(30, CrescentPath.LOOSE) == 30, "His body does not go with the chain");
        for (float sign : new float[]{1, -1}) for (double t = 0; t < 61; t += .25) { var s = FrostChoreography.chain(t, CrescentPath.tug(t, 12), sign); yes(Double.isFinite(s.arm().lengthSqr() + s.free().lengthSqr() + s.item().lengthSqr() + s.body().lengthSqr() + s.down()) && s.weight() >= 0 && s.weight() <= 1, "Broken pose at " + t); }
    }
    /** What is told about the chain goes there and back whole. */
    public static void told() {
        var at = new net.minecraft.world.phys.Vec3(1, 64, -3); for (int task : new int[]{com.bleachmod.common.network.s2c.BladeArtS2C.CHAIN, com.bleachmod.common.network.s2c.BladeArtS2C.PULL}) { var m = new com.bleachmod.common.network.s2c.BladeArtS2C(9, 4, task, 12, at, at.add(0, 0, 9), 30, 58, java.util.List.of(8)); yes(m.valid() && m.state() == (task == com.bleachmod.common.network.s2c.BladeArtS2C.CHAIN), "Refused " + task); var b = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer()); com.bleachmod.common.network.s2c.BladeArtS2C.encode(m, b); yes(m.equals(com.bleachmod.common.network.s2c.BladeArtS2C.decode(b)) && b.readableBytes() == 0, "Changed on the way"); b.release(); }
    }
}
