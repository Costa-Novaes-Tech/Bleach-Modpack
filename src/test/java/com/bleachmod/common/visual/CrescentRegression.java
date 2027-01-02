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
}
