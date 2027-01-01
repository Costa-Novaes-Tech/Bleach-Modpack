package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.bleachmod.common.visual.FrostChoreography.*;

/**
 * Body and hands of the arts of the sealed Nozarashi: which they are, how long each one is seen on the body, and the poses on those ticks. He carries it on the shoulder, and everything leaves from there.
 * No damage, reach or movement lives here. The sheets are written as those of {@link FrostChoreography}, from the approved drawing (gerador/artes.py of its ficha).
 */
public final class NozarashiSealedChoreography {
    /** In the order of the tasks of NozarashiArtS2C. */
    public static final String CUT = "brutal_cut", PRESSURE = "spiritual_pressure", BARE = "eyepatch_off", COVERED = "eyepatch_on", KENDO = "kendo";
    public static final List<String> KINDS = List.of(CUT, PRESSURE, BARE, COVERED, KENDO);
    /** The eyepatch is in his hand from the first of these ticks to the second, and not on his face; putting it back, until the third it is in the hand. */
    public static final double OFF_FACE = 4.1, LET_GO = 5.4, ON_FACE = 3.4;
    private NozarashiSealedChoreography() { }
    /** Ticks of the picture only. 0 for what is not one of them. */
    public static int length(String kind) { return switch (kind) { case CUT -> 20; case PRESSURE, KENDO -> 38; case BARE -> 25; case COVERED -> 10; default -> 0; }; }
    /** From this tick on any action takes the body back. */
    public static int busy(String kind) { return switch (kind) { case CUT -> 11; case PRESSURE -> 7; case BARE -> 9; case COVERED -> 5; case KENDO -> 22; default -> 0; }; }

    // ---- third person ----

    private static final double[] ARM = v(.30, .62, -.42), FREE = v(-.16, -.02, -1), BLADE = v(.10, -.80, .60);
    private static double[] rest(double tick) { return row(tick, SOFT, ARM, FREE, BLADE, 0, .02, -.12, .06, .12, .06, 0, .01); }

    // 1. One hand: the trunk winds up, the blade goes behind the shoulder, and the whole body falls after it.
    private static final double[][] CUTTING;
    static {
        double[] wound = v(.62, -.30, .72), cocked = v(.42, -.80, .42), held = v(-.55, .55, -.62), spent = v(-.62, .72, -.50), thrown = v(-.75, -.75, .15), low = v(-.66, .52, -.55);
        CUTTING = new double[][]{rest(0),
            row(3, SOFT, wound, held, cocked, -.62, -.12, -.46, .10, .50, .08, .10, .08),
            row(3.7, SOFT, wound, held, cocked, -.68, -.12, -.46, .10, .50, .08, .10, .08),
            row(4.7, LINEAR, v(.05, .90, .30), v(-.66, -.16, -.20), v(-.05, .80, .60), .05, .20, .11, .10, -.08, .09, 0, .01),
            row(5.8, LINEAR, spent, thrown, low, .62, .46, .62, .10, -.62, .10, -.12, .14),
            row(11, SOFT, v(-.66, .68, -.54), thrown, low, .62, .46, .62, .10, -.62, .10, -.12, .14),
            rest(20)};
    }

    // 2. He hardly moves: the sword comes down from the shoulder, the chest opens, and the weight is out.
    private static final double[][] WEIGHING;
    static {
        double[] blade = v(.42, .34, -.84), arm = v(.60, -.06, -.80), free = v(-.68, -.14, -.74);
        WEIGHING = new double[][]{rest(0),
            row(3.4, OUT, v(.52, .02, -.86), v(-.55, -.08, -.84), blade, 0, -.02, -.24, .22, .20, .22, -.16, .05),
            row(6.5, SOFT, arm, free, blade, 0, -.13, -.24, .22, .20, .22, .10, .05),
            row(26, SOFT, arm, free, blade, 0, -.10, -.24, .22, .20, .22, .10, .05),
            rest(38)};
    }

    // 3. The free hand goes to the right eye, pulls, and lets go; then the head goes back and the arms open. The left shoulder comes across with the hand, or the arm of a body without elbows would not get there.
    private static final double[] EYE = v(.52, .40, .74);
    private static final double[][] BARING = {rest(0),
        row(2.6, SOFT, ARM, EYE, BLADE, .08, .12, -.16, .16, .16, .16, -.22, .01),
        row(3.6, SOFT, ARM, EYE, BLADE, .08, .12, -.16, .16, .16, .16, -.26, .01),
        row(5.2, OUT, ARM, v(-.86, .30, .34), BLADE, .20, -.06, -.16, .16, .16, .16, .06, .01),
        row(8.5, SOFT, v(.72, .10, -.62), v(-.80, -.10, -.42), v(.62, .30, -.66), 0, -.20, -.18, .20, .18, .20, -.42, .03),
        row(17, SOFT, v(.72, .10, -.62), v(-.80, -.10, -.42), v(.62, .30, -.66), 0, -.17, -.18, .20, .18, .20, -.36, .03),
        rest(25)};
    private static final double[][] COVERING = {rest(0),
        row(3.4, SOFT, ARM, EYE, BLADE, .06, .08, -.12, .06, .12, .06, -.20, .01),
        row(5, SOFT, ARM, EYE, BLADE, .06, .08, -.12, .06, .12, .06, -.20, .01),
        rest(10)};

    // 4. Two hands over the head, a silence, and one straight line down; then he has no breath left.
    private static final double[][] SPLITTING;
    static {
        double[] up = v(-.58, .10, .82), behind = v(0, -.93, .30), down = v(-.55, .80, -.46), low = v(0, .74, -.67), none = v(.5, .7, -.4);
        SPLITTING = new double[][]{rest(0),
            row(3.4, SOFT, v(-.52, .78, -.36), none, v(0, .70, .71), 0, .02, .22, .05, -.26, .05, 0, .01),
            row(7.4, SOFT, up, none, behind, 0, -.13, .30, .05, -.40, .05, 0, .05),
            row(10.8, SOFT, up, none, behind, 0, -.17, .30, .05, -.40, .05, 0, .05),
            row(11.2, IN, v(-.57, .36, .74), none, v(0, -.52, .85), 0, -.06, .34, .05, -.44, .05, 0, .06),
            row(11.5, LINEAR, v(-.56, .62, .54), none, v(0, .30, .95), 0, .06, .40, .05, -.50, .05, 0, .09),
            row(12.5, LINEAR, down, none, low, 0, .42, .66, .06, -.72, .06, -.16, .18),
            row(22, SOFT, down, none, low, 0, .46, .66, .06, -.72, .06, -.16, .19),
            row(25, SOFT, down, none, low, 0, .40, .66, .06, -.72, .06, -.16, .17),
            row(28, SOFT, down, none, low, 0, .44, .66, .06, -.72, .06, -.16, .18),
            rest(38)};
    }
    /** How much of the other hand is on the grip. */
    public static double both(String kind, double t) { return kind.equals(KENDO) ? smooth(t / 3.4) * (1 - smooth(phase(t, 28, 30.5))) : 0; }

    private static double[] sheet(String kind, double t) {
        var now = keys(switch (kind) { case CUT -> CUTTING; case PRESSURE -> WEIGHING; case BARE -> BARING; case COVERED -> COVERING; default -> SPLITTING; }, t);
        double k = both(kind, t);
        if (k > 0) { // the other arm points at the grip, under the first hand; before and after, it hangs
            var to = grip(now); double l = Math.sqrt(to[0] * to[0] + to[1] * to[1] + to[2] * to[2]);
            for (int c = 0; c < 3; c++) now[5 + c] = FREE[c] + (to[c] / l - FREE[c]) * k;
        }
        return now;
    }

    // ---- where the hands and the blade are: skin pixels, as (right, ahead, up) ----

    /** One skin pixel of a player, in blocks. */
    private static final double PIXEL = .9375 / 16;
    /** From the hand along the blade: the other hand, the far side of the guard and the point, in skin pixels. The model of the sword is built on the same numbers. */
    public static final double SECOND = -3.9, GUARD = 5.7, POINT = 27.3;
    private static final double SHOULDER = 6, HIGH = 10, HIPS = 12, REACH = 10;
    private static double[] unit(double x, double y, double z) { double l = Math.sqrt(x * x + y * y + z * z); return v(x / l, y / l, z / l); }
    /** From the trunk to the hips, and back. */
    private static double[] out(double[] p, double turn, double lean) { double f = p[1] * Math.cos(lean) + p[2] * Math.sin(lean), u = -p[1] * Math.sin(lean) + p[2] * Math.cos(lean); return v(p[0] * Math.cos(turn) - f * Math.sin(turn), p[0] * Math.sin(turn) + f * Math.cos(turn), u); }
    private static double[] in(double[] p, double turn, double lean) { double r = p[0] * Math.cos(turn) + p[1] * Math.sin(turn), f = -p[0] * Math.sin(turn) + p[1] * Math.cos(turn); return v(r, f * Math.cos(lean) - p[2] * Math.sin(lean), f * Math.sin(lean) + p[2] * Math.cos(lean)); }
    /** From the left shoulder to the place of the second hand, in the trunk. */
    private static double[] grip(double[] now) {
        double[] arm = unit(now[2], now[3], now[4]), blade = in(unit(now[8], now[9], now[10]), now[11], now[12]);
        return v(SHOULDER * 2 + arm[0] * REACH + blade[0] * SECOND, arm[1] * REACH + blade[1] * SECOND, arm[2] * REACH + blade[2] * SECOND);
    }
    /** Arms have no elbows: how far the other shoulder comes forward, or gives way, so that its hand closes on the grip. Skin pixels of the trunk, right handed. */
    public static Vec3 shrug(String kind, double age) {
        if (kind.equals(BARE) || kind.equals(COVERED)) { double up = smooth(age / 2.6) * (1 - smooth(kind.equals(BARE) ? phase(age, 3.6, 5.2) : phase(age, 5, 9))); return new Vec3(2.2 * up, 1.2 * up, -.5 * up); }
        double k = both(kind, age); if (k <= 0) return Vec3.ZERO;
        var to = grip(keys(SPLITTING, age)); double l = Math.sqrt(to[0] * to[0] + to[1] * to[1] + to[2] * to[2]), more = (l - REACH) / l * k; return new Vec3(to[0] * more, to[1] * more, to[2] * more);
    }
    /** The guard and the point of the blade at that age, in blocks from his feet, as (right, ahead, up) of where his body is turned. */
    public static double[] edge(String kind, double age, float sign) {
        var now = sheet(kind, age); double[] arm = unit(now[2], now[3], now[4]), blade = unit(now[8], now[9], now[10]);
        var hand = out(v(SHOULDER + arm[0] * REACH, arm[1] * REACH, HIGH + arm[2] * REACH), now[11], now[12]); double low = HIPS - now[18] / PIXEL;
        return new double[]{(hand[0] + blade[0] * GUARD) * PIXEL * sign, (hand[1] + blade[1] * GUARD) * PIXEL, (hand[2] + blade[2] * GUARD + low) * PIXEL, (hand[0] + blade[0] * POINT) * PIXEL * sign, (hand[1] + blade[1] * POINT) * PIXEL, (hand[2] + blade[2] * POINT + low) * PIXEL};
    }

    /** The whole body, as {@link FrostChoreography#stance} gives it. */
    public static FrostChoreography.Stance stance(String kind, double age, float sign) {
        int duration = length(kind);
        if (!(age > 0) || age >= duration) return new FrostChoreography.Stance(Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, 0, 0, 0, 0, 0, 0, 0);
        return FrostChoreography.stance(sheet(kind, age), age, duration, sign);
    }

    // ---- first person: view space in blocks (x right, y up, z towards the eye) ----

    private static final double[][] CUT_HAND = {
        idle(0), hand(3, SOFT, .62, .55, .02, .30, -.25, .92), hand(3.7, SOFT, .62, .52, .04, .30, -.25, .92), hand(4.7, LINEAR, .38, .92, -.08, -.22, .80, .56),
        hand(5.8, LINEAR, -.16, .82, -.46, -.72, .62, -.32), hand(11, SOFT, -.18, .80, -.48, -.72, .62, -.32), idle(19)};
    private static final double[][] PRESSURE_HAND = {
        idle(0), hand(3.4, OUT, .66, .74, -.56, .30, .80, -.42), hand(7, SOFT, .70, .70, -.54, .36, .82, -.30), hand(26, SOFT, .70, .70, -.54, .36, .82, -.30), idle(37)};
    private static final double[][] BARE_HAND = {idle(0), idle(6), hand(12, SOFT, .62, .78, -.48, -.20, .50, .84), hand(15, SOFT, .62, .78, -.48, -.20, .50, .84), idle(23)};
    /** Both hands together are wide: after the blow they sit a little lower than one alone, still over the bar. */
    private static double[] low(double tick, int ease, double right, double ahead, double sink, double r, double f, double u) { return new double[]{tick, ease, right, -.46 * ahead - sink, -ahead, r, u, -f}; }
    private static final double[][] KENDO_HAND = {
        idle(0), hand(3.4, SOFT, .05, .76, -.44, -.02, .42, .90), hand(7.4, SOFT, 0, 1.06, .78, 0, -.42, .91), hand(10.8, SOFT, 0, 1.03, .80, 0, -.42, .91),
        hand(11.5, IN, .02, .92, .14, 0, .62, .78), low(12.5, LINEAR, .02, .82, 0, 0, .93, -.30), low(22, SOFT, .02, .78, .005, 0, .93, -.30),
        low(25, SOFT, .02, .78, -.022, 0, .93, -.30), low(28, SOFT, .02, .78, .005, 0, .93, -.30), low(30.5, SOFT, .10, .78, 0, 0, .90, .10), idle(37)};

    /** Hand and blade direction of the sword hand, right handed; {@code rest} is where the hand waits, in the same six numbers. */
    public static double[] firstPerson(String kind, double age, double[] rest) {
        double[] now = switch (kind) { case CUT -> filled(CUT_HAND, age, rest); case PRESSURE -> filled(PRESSURE_HAND, age, rest); case BARE -> filled(BARE_HAND, age, rest); case KENDO -> filled(KENDO_HAND, age, rest); default -> { var still = new double[8]; System.arraycopy(rest, 0, still, 2, 6); yield still; } };
        var out = new double[6]; System.arraycopy(now, 2, out, 0, 6); return out;
    }

    private static double[] other(double tick, int ease, double right, double ahead, double up) { return new double[]{tick, ease, right, up, -ahead}; }
    private static final double[][] BARE_OTHER = {
        other(0, SOFT, -.62, .30, -1.15), other(2.4, OUT, .16, .52, -.10), other(3.6, SOFT, .18, .48, -.08), other(5.2, OUT, -.42, .66, -.10), other(6.4, SOFT, -.74, .74, -.34), other(8, SOFT, -.75, .40, -1.1)};
    private static final double[][] COVERED_OTHER = {other(0, SOFT, -.70, .50, -.9), other(3.4, OUT, .18, .48, -.08), other(5, SOFT, .18, .48, -.08), other(9, SOFT, -.70, .40, -1.1)};
    /** Where the free hand is, right handed, or null when this art does not use it. {@code hand}: what {@link #firstPerson} gave; {@code second}: how far along the blade the other hand holds it, in the size it has on screen. */
    public static double[] otherHand(String kind, double age, double[] hand, double second) {
        if (kind.equals(KENDO)) {
            double k = both(kind, age); if (k <= 0) return null; double l = Math.sqrt(hand[3] * hand[3] + hand[4] * hand[4] + hand[5] * hand[5]) / second;
            var now = new double[]{-.62, -1.15, -.30}; for (int c = 0; c < 3; c++) now[c] += (hand[c] + hand[3 + c] / l - now[c]) * k; return now;
        }
        var rows = kind.equals(BARE) ? BARE_OTHER : kind.equals(COVERED) ? COVERED_OTHER : null; if (rows == null || !(age > 0) || age >= rows[rows.length - 1][0]) return null;
        var now = keys(rows, age); return new double[]{now[2], now[3], now[4]};
    }
    /** From where each arm comes into the picture, for a right hand: over the head they come from above and the sides, and not from below the eyes. */
    private static final double[][] SHOULDERS = {other(0, SOFT, .40, -.08, -.62), other(3.4, SOFT, .44, -.12, -.56), other(7.4, SOFT, 1, .60, .74), other(10.8, SOFT, 1, .60, .74), other(11.5, IN, .50, .10, -.45), other(12.5, SOFT, .44, -.12, -.56)};
    public static double[] shoulder(String kind, double age) { var now = keys(SHOULDERS, kind.equals(KENDO) ? age : 0); return new double[]{now[2], now[3], now[4]}; }
    /** Whether the eyepatch is in the free hand. */
    public static boolean holding(String kind, double age) { return kind.equals(BARE) ? age >= OFF_FACE && age < LET_GO : kind.equals(COVERED) && age < ON_FACE; }
}
