package com.bleachmod.common.visual;

import com.bleachmod.common.technique.SenbonPolicy;

/** Rules of the light of the Hakuteiken that do not need a client. */
public final class HakuteikenRegression {
    private HakuteikenRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }
    /** As drawn in the dash: the size of the bird, the neck behind its beak, and the neck over the ground. */
    private static final double SIZE = 1.25, BEHIND = 1.22, NECK = 1.09;

    /** In the dash his body is not drawn, from the first tick to the last one, and the point of the beak is on the blade. Guard and point of the sword, ahead of the neck, were read from the game. */
    public static void birdHidesTheBody() {
        double tip = -2.32 + .59, guard = -1.30 + .59, beak = LightBird.BEAK * SIZE + BEHIND; yes(beak < guard && beak > tip + .3, "The beak ends at " + beak + ", outside of the blade"); double low = 9; for (int o = 0; o < LightBird.SIDES * 3; o += 3) low = Math.min(low, Math.abs(LightBird.MESH[o + 1] - LightBird.POINT)); yes(low < 1e-9, "The beak is not at the height of the blade");
        for (double t = SenbonPolicy.HAKU_WINDUP; t <= SenbonPolicy.HAKU_WINDUP + SenbonPolicy.HAKU_DASH_TICKS; t += .25) yes(LightBird.hides(LightBird.born(t, t - SenbonPolicy.HAKU_WINDUP - SenbonPolicy.HAKU_DASH_TICKS)), "The body is drawn at " + t); yes(!LightBird.hides(LightBird.born(LightBird.BORN, -1)) && !LightBird.hides(LightBird.born(60, LightBird.GONE)), "The body does not come back");
        yes(!LightBird.covers(0, 0, LightBird.BEAK - .1) && !LightBird.near(0, 2, 0, .3) && LightBird.near(0, .6, 0, .3), "The room around it"); yes(LightBird.born(SenbonPolicy.HAKU_WINDUP, -1) > .9 && LightBird.born(LightBird.BORN - .1, -1) == 0, "It is not there when the dash begins"); yes(LightBird.born(60, -.5) == 1 && LightBird.born(60, LightBird.GONE) == 0, "It outlives the dash");
        double[] e = new double[3]; for (int i = 0; i < LightBird.EYE; i++) { LightBird.eye(i, false, e, 0); double under = e[1]; yes(!LightBird.covers(e[0], e[1], e[2]) && e[0] > 0, "The eye is under the skin"); LightBird.eye(i, true, e, 0); yes(e[1] >= under, "The eye is upside down"); }
        double[] m = LightBird.MESH, out = LightBird.OUT; for (int o = 0; o < m.length; o += 3) { double l = Math.sqrt(out[o] * out[o] + out[o + 1] * out[o + 1] + out[o + 2] * out[o + 2]); yes(Math.abs(l - 1) < 1e-9, "Outline"); if (o >= LightBird.SIDES * 3 && o < m.length - LightBird.SIDES * 3) yes(!LightBird.covers(m[o] + out[o] * .05, m[o + 1] + out[o + 1] * .05, m[o + 2] + out[o + 2] * .05), "The outline goes inwards at " + o / 3); }
    }
    /** From the side, from the front and from above there is a wing on each side of a body, longer than wide; and nothing goes under the ground. */
    public static void wingsFromEverySide() {
        double wide = 0, high = 0, back = 0, low = 9; double[] s = new double[WhiteWings.TAIL_JOINTS * 4]; double floor = (.07 - NECK + LightBird.POINT * SIZE) / SIZE;
        for (int i = 0; i < WhiteWings.STREAKS; i++) { WhiteWings.streak(i, 1, 1, 1, 0, s); for (int j = 0; j < WhiteWings.JOINTS; j++) { wide = Math.max(wide, s[j * 4]); high = Math.max(high, s[j * 4 + 1]); back = Math.max(back, s[j * 4 + 2]); low = Math.min(low, s[j * 4 + 1]); yes(s[j * 4] > 0, "Lance " + i + " crosses to the other side"); } }
        yes(wide > 2 && high > 1.5 && back > 2.5 && low > -.2, "Wings of " + wide + ", " + high + ", " + back); for (int i = 0; i < WhiteWings.TAILS; i++) { WhiteWings.tail(i, 1, 1, 1, .09, floor, s); for (int j = 0; j < WhiteWings.TAIL_JOINTS; j++) yes(s[j * 4 + 1] >= floor, "A tail under the ground"); if (i == 0) yes(s[(WhiteWings.TAIL_JOINTS - 1) * 4 + 2] > back, "The tails do not trail"); }
        for (int o = 1; o < LightBird.MESH.length; o += 3) yes(LightBird.MESH[o] > floor, "The body is under the ground"); for (int i = 0; i < LightBird.PLUME_COUNT; i++) { LightBird.plume(i, -.05, s); for (int j = 0; j < LightBird.PLUME_JOINTS; j++) yes(s[j * 4 + 1] > floor, "A feather under the ground"); }
        double spread = (.07 - 1.9) / .95; for (int i = 0; i < WhiteWings.TAILS; i++) { WhiteWings.tail(i, 1, 0, 1, .09, spread, s); for (int j = 0; j < WhiteWings.TAIL_JOINTS; j++) yes(s[j * 4 + 1] >= spread && s[j * 4] > 0, "An open tail under the ground"); }
    }
    /** Open, the ends are apart from each other, so there is sky between them; and all of it stands when the dash begins. */
    public static void looseLances() {
        double[] s = new double[WhiteWings.JOINTS * 4]; double[][] end = new double[WhiteWings.STREAKS][]; for (int i = 0; i < WhiteWings.STREAKS; i++) { yes(WhiteWings.opened(i, WhiteWings.OPENS) == 0 && WhiteWings.opened(i, WhiteWings.WHOLE) == 1, "Lance " + i + " is late"); WhiteWings.streak(i, 1, 0, 1, 0, s); int o = (WhiteWings.JOINTS - 1) * 4; end[i] = new double[]{s[o], s[o + 1]}; yes(s[o + 3] < 1e-9, "Lance " + i + " has no point"); }
        yes(WhiteWings.WHOLE < SenbonPolicy.HAKU_WINDUP, "The wings are not whole before the dash"); for (int i = 0; i < WhiteWings.LONG; i++) for (int j = 0; j < i; j++) yes(Math.hypot(end[i][0] - end[j][0], end[i][1] - end[j][1]) > .2, "Lances " + i + " and " + j + " are one plate");
        double[] a = new double[4]; WhiteWings.arc(.5, 1, a, 0); yes(a[3] > 0 && a[3] < .035 && a[1] > WhiteWings.ARC_RADIUS, "The arc is not thin");
    }
    public static void petals() {
        double floor = -1.9; double[] p = new double[4], q = new double[4]; int gone = 0; for (int k = 0; k < WhitePetals.TIDE; k++) for (int side = -1; side <= 1; side += 2) {
            WhitePetals.tide(k, side, 1, 0, 1.5 * side, .8, .6, floor, p); yes(p[3] == 0, "It starts before the cast"); double age = 1; while (p[3] == 0) WhitePetals.tide(k, side, age += .05, 0, 1.5 * side, .8, .6, floor, p); yes(p[1] < floor + .2 && p[0] * side > 1, "It does not come from the ground at its side"); yes(age < 11.1, "It leaves too late");
            WhitePetals.tide(k, side, 20, 0, 1.5 * side, .8, .6, floor, p); yes(Math.hypot(Math.hypot(p[0] - 1.5 * side, p[1] - .8), p[2] - .6) < .5 && p[3] == 1, "It is not on the wing"); for (double t = 0; t < 20; t += .5) { WhitePetals.tide(k, side, t, 0, 1.5 * side, .8, .6, floor, q); yes(q[1] >= floor, "Under the ground"); }
            WhitePetals.tide(k, side, 27, 1, 1.5 * side, .8, .6, floor, p); if (p[3] == 0) gone++; WhitePetals.tide(k, side, 42, 1, 1.5 * side, .8, .6, floor, p); yes(p[3] == 0, "It never ends"); }
        yes(gone > WhitePetals.TIDE, "The petals do not become light");
        for (int k = 0; k < 640; k++) { WhitePetals.way(k, 0, p); yes(p[3] == 0, "Ahead of the bird"); WhitePetals.way(k, WhitePetals.LIFE, p); yes(p[3] == 0, "It stays on the way"); WhitePetals.way(k, 2, p); yes(p[3] > .9 && p[1] > .04, "It does not hang"); for (double t = 0; t < WhitePetals.LIFE; t++) { WhitePetals.way(k, t, p); yes(p[1] >= .04, "Under the ground"); } WhitePetals.shed(k, WhitePetals.SHED + 4, 0, p); yes(p[3] == 0, "It never lands"); }
        double[] at = new double[(int) SenbonPolicy.HAKU_RANGE + 1]; for (int i = 0; i < at.length; i++) at[i] = 100 + i * .6; yes(WhitePetals.passed(at, 0) == 100 && Math.abs(WhitePetals.passed(at, 15.99) - 109.594) < 1e-9, "When it passed by");
    }
    public static void ceiling() {
        int[] most = {1035, 680, 120}, tide = {WhitePetals.TIDE, 190, 50}, shed = {560, 280, 70}; for (int d = 0; d < 3; d++) { yes(LightBird.most(d) <= most[d], "Pieces at " + d + ": " + LightBird.most(d)); yes(WhitePetals.tideAt(d) <= tide[d] && WhitePetals.wayAt(d) * SenbonPolicy.HAKU_RANGE <= new int[]{640, 160, 32}[d] && 560 / WhitePetals.shedStep(d) <= shed[d], "Petals at " + d); }
        yes(LightBird.detail(17) == 0 && LightBird.detail(24) == 1 && LightBird.detail(48) == 2, "Detail by distance");
    }
}
