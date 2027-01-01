package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.bleachmod.common.visual.FrostChoreography.*;

/**
 * Body and hands of the four arts of the sealed Ryujin Jakka: which they are, how long each one is seen on the body, and the poses on those ticks.
 * No damage, reach or movement lives here. The sheets are written as those of {@link FrostChoreography}.
 */
public final class RyujinSealedChoreography {
    /** In the order of the tasks of RyujinArtS2C. */
    public static final List<String> KINDS = List.of("sealed_cut", "sealed_sweep", "ikkotsu", "sokotsu");
    private RyujinSealedChoreography() { }
    public static boolean sealed(String kind) { return KINDS.contains(kind); }
    /** Ticks of the picture only; how long the technique holds its owner stays with the server. 0 for what is not one of them. */
    public static int length(String kind) { return switch (kind) { case "sealed_cut" -> 23; case "sealed_sweep" -> 24; case "ikkotsu" -> 30; case "sokotsu" -> 36; default -> 0; }; }
    /** Ticks the rule keeps its owner; after them any action takes the body back. */
    public static int busy(String kind) { return switch (kind) { case "sealed_cut", "sealed_sweep" -> 16; case "ikkotsu" -> 18; case "sokotsu" -> 24; default -> 0; }; }
    /** While the hands are bare the sword is at the waist. */
    public static boolean sheathed(String kind, double age) { return age >= 2.4 && (kind.equals("ikkotsu") && age < 22 || kind.equals("sokotsu") && age < 28); }

    // ---- third person: the sheets of the approved drawing, in gerador/artes.py of its ficha ----

    private static final double[] ARM = v(.26, .20, -.94), FREE = v(-.12, .02, -1), BLADE = v(.10, .72, -.68);
    private static double[] rest(double tick) { return row(tick, SOFT, ARM, FREE, BLADE, 0, .03, -.08, .03, .08, .03, 0, 0); }

    // Nadegiri: one hand, the body almost still, the blade comes down upright.
    private static final double[][] CUT;
    static {
        double[] free = v(-.16, -.10, -.98), arm = v(-.12, .86, -.50), blade = v(-.05, .80, -.60);
        CUT = new double[][]{rest(0),
            row(3.4, SOFT, v(.30, .34, .92), free, v(.06, -.52, .86), -.10, -.03, .20, .04, -.22, .04, -.04, .02),
            row(4.7, SOFT, v(.30, .34, .92), free, v(.05, -.60, .80), -.10, -.03, .20, .04, -.22, .04, -.04, .02),
            row(6.3, IN, v(-.10, .93, -.36), free, v(-.04, .90, -.42), .10, .10, .20, .04, -.30, .05, -.10, .05),
            row(7.2, SOFT, arm, free, blade, .10, .10, .20, .04, -.30, .05, -.10, .05),
            row(15, SOFT, arm, free, blade, .10, .10, .20, .04, -.30, .05, -.10, .05),
            rest(23)};
    }

    // Rebuff: wound across the hip, then one stretched arm sweeps on a very wide base.
    private static final double[][] REBUFF;
    static {
        double[] wound = v(-.66, .62, -.42), held = v(-.38, .30, -.88), cocked = v(-.86, -.30, -.42), out = v(.99, -.02, .34), swung = v(-.80, .16, -.58), spent = v(.76, -.30, .58);
        REBUFF = new double[][]{rest(0),
            row(3.4, SOFT, wound, held, cocked, .62, .20, -.34, .10, .40, .12, 0, .10),
            row(4.4, SOFT, wound, held, cocked, .70, .20, -.34, .10, .40, .12, 0, .10),
            row(7.2, IN, v(1, .12, .30), swung, v(.80, -.16, .58), -.34, .10, .12, .62, -.16, .58, 0, .22),
            row(8.4, SOFT, out, swung, spent, -.40, .10, .12, .62, -.16, .58, 0, .22),
            row(16, SOFT, out, swung, spent, -.40, .10, .12, .62, -.16, .58, 0, .22),
            rest(24)};
    }

    /** Degrees of the rebuff: from the left, where it winds up, to the right. */
    private static double sweep(double t) { return 58 - 136 * phase(t, 4.4, 7.2); }
    private static void put(double[] row, int at, double[] way) { System.arraycopy(way, 0, row, at, 3); }
    private static void toward(double[] row, int from, int to, double[] way, double k) { for (int c = from; c < to; c++) row[c] = way[c] + (row[c] - way[c]) * k; }

    /** The arm and the blade of the sweep on the circle of the blow, over a body that goes evenly from wound to spent. */
    private static double[] arc(double t) {
        var now = keys(REBUFF, 4.4); var end = keys(REBUFF, 7.2);
        double k = phase(t, 4.4, 7.2), s = smooth(k);
        for (int c = 2; c < now.length; c++) now[c] += (end[c] - now[c]) * s;
        now[0] = t;
        double a = Math.toRadians(sweep(t)), w = a - now[11];
        put(now, 2, v(-Math.sin(w), Math.cos(w), -.35 + .62 * k));
        put(now, 8, v(-Math.sin(a - .12), Math.cos(a - .12), -.2 + .75 * k));
        return now;
    }

    private static double[] sweeping(double t) {
        if (t <= 4.4 || t >= 8) return keys(REBUFF, t);
        // The drawing snaps into the circle and out of it between two of its frames; the game has frames in between, so each way takes 0.8 tick.
        if (t < 7.2) {
            var now = arc(t); var wound = keys(REBUFF, 4.4); double in = smooth(phase(t, 4.4, 5.2));
            toward(now, 2, 5, wound, in); toward(now, 8, 11, wound, in);
            return now;
        }
        var now = keys(REBUFF, t); var end = arc(7.2); double out = smooth(phase(t, 7.2, 8));
        toward(now, 2, 5, end, out); toward(now, 8, 11, end, out);
        return now;
    }

    // Ikkotsu: the sword goes to the waist, the fist is drawn back, one step and a blow that stays in the air.
    private static final double[][] IKKOTSU;
    static {
        double[] draw = v(-.55, .42, -.72), blade = v(-.7, .5, -.5), back = v(.50, -.74, -.44), guard = v(-.20, .88, -.30),
                punch = v(-.50, .86, .04), pulled = v(-.42, -.62, -.66), home = v(-.5, .4, -.75), out = v(-.6, .75, -.2);
        IKKOTSU = new double[][]{rest(0),
            row(2.2, SOFT, draw, FREE, blade, .34, .06, -.08, .03, .08, .03, 0, 0),
            row(5.4, SOFT, back, guard, blade, -.72, .10, -.44, .10, .50, .08, 0, .09),
            row(6, SOFT, back, guard, blade, -.76, .10, -.44, .10, .50, .08, 0, .09),
            row(8, IN, punch, pulled, blade, .62, .14, -.62, .08, .58, .08, -.04, .12),
            row(18, SOFT, punch, pulled, blade, .62, .14, -.62, .08, .58, .08, -.04, .12),
            // The blade turns while it is still in the scabbard, so that it does not jump when the sword is seen again.
            row(22, SOFT, home, pulled, out, .30, .14, -.62, .08, .58, .08, -.04, .12),
            rest(30)};
    }

    // Sokotsu: both fists drawn back, one step, both strike and nothing moves while the foe cracks.
    private static final double[][] SOKOTSU;
    static {
        double[] draw = v(-.55, .42, -.72), blade = v(-.7, .5, -.5), low = v(-.45, -.20, -.87), high = v(-.10, .97, .17), under = v(.12, .95, -.30),
                home = v(-.5, .4, -.75), out = v(-.6, .75, -.2);
        SOKOTSU = new double[][]{rest(0),
            row(2.2, SOFT, draw, FREE, blade, .30, .06, -.08, .03, .08, .03, 0, 0),
            row(6, SOFT, v(.72, -.68, .12), low, blade, -.46, -.04, -.38, .10, .42, .10, 0, .09),
            row(7.8, SOFT, v(.72, -.70, .20), low, blade, -.52, -.04, -.38, .10, .42, .10, 0, .09),
            row(10, IN, high, under, blade, 0, .26, -.50, .10, .46, .10, .06, .09),
            row(13.9, SOFT, high, under, blade, 0, .26, -.50, .10, .46, .10, .06, .09),
            row(14.6, OUT, high, under, blade, 0, .32, -.50, .10, .46, .10, .06, .12),
            row(24, SOFT, high, under, blade, 0, .32, -.50, .10, .46, .10, .06, .12),
            row(28, SOFT, home, FREE, out, .30, .08, -.50, .10, .46, .10, .06, .12),
            rest(36)};
    }

    private static double[] sheet(String kind, double t) {
        return switch (kind) {
            case "sealed_cut" -> keys(CUT, t);
            case "sealed_sweep" -> sweeping(t);
            case "ikkotsu" -> keys(IKKOTSU, t);
            default -> keys(SOKOTSU, t);
        };
    }

    /** The whole body, as {@link FrostChoreography#stance} gives it. */
    public static FrostChoreography.Stance stance(String kind, double age, float sign) {
        int duration = length(kind);
        if (!(age > 0) || age >= duration) return new FrostChoreography.Stance(Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, 0, 0, 0, 0, 0, 0, 0);
        var now = sheet(kind, age);
        double turn = now[11], lean = now[12];
        Vec3 arm = limb(now[2], now[3], now[4]), free = limb(now[5], now[6], now[7]);
        var blade = new Vec3(now[8], now[9], now[10]).normalize();
        float w = (float) (smooth(age / 1.25) * smooth((duration - age) / 2));
        double reach = .72 * (1 - Math.cos(Math.max(Math.abs(now[13]), Math.abs(now[15])))), down = .35 * reach + .65 * now[18];
        return new FrostChoreography.Stance(mirror(arm, sign), mirror(free, sign), mirror(new Vec3(-lean, turn, 0), sign), mirror(item(blade, arm.x, arm.y, turn, lean), sign),
                -now[13] - lean, -now[15] - lean, now[14] * sign, -now[16] * sign, now[17], down, w);
    }

    // ---- first person: view space in blocks (x right, y up, z towards the eye) ----

    /** The hand on its way to the scabbard and back: the only rows allowed to pass under the bar at the foot of the screen. */
    private static double[] waist(double tick, double right, double ahead, double up, double r, double f, double u) { return new double[]{tick, SOFT, right, up, -ahead, r, u, -f}; }

    /** At the end the blade leans to the left of the drawing: straight ahead, the arm would hide all of it. */
    private static final double[][] CUT_HAND = {
        idle(0), hand(3.4, SOFT, .50, .80, -.16, -.10, -.06, .99), hand(4.7, SOFT, .50, .78, -.13, -.10, -.18, .97),
        hand(6.3, IN, .24, .92, -.46, -.20, .92, .05), hand(7.2, SOFT, .22, .90, -.52, -.36, .90, .02), hand(15, SOFT, .22, .90, -.52, -.36, .90, .02), idle(22)};
    private static final double[][] REBUFF_WIND = {
        idle(0), hand(3.4, SOFT, -.12, .62, -.50, -.93, .30, .05), hand(4.4, SOFT, -.20, .58, -.50, -.93, .30, .05)};
    /** A hand of the sweep with the blade {@code degrees} round from ahead, positive to the left. */
    private static double[] swept(double tick, double right, double ahead, double up, double degrees, double rise) {
        double a = Math.toRadians(degrees); return hand(tick, SOFT, right, ahead, up, -Math.sin(a), Math.cos(a), rise);
    }
    private static final double[][] REBUFF_REST = {
        swept(7.2, .78, .58, -.26, -84, .40), swept(8.4, .80, .54, -.24, -96, .42), swept(15, .80, .54, -.24, -96, .42), idle(23)};
    private static double[] rebuffHand(double t, double[] rest) {
        if (t < 4.4) return filled(REBUFF_WIND, t, rest);
        if (t >= 7.2) return filled(REBUFF_REST, t, rest);
        double k = phase(t, 4.4, 7.2);
        var now = swept(t, -.20 + .98 * k, .58 + .34 * Math.sin(Math.PI * k), -.50 + .24 * k, sweep(t) - 6, .10 + .30 * k);
        toward(now, 2, 8, filled(REBUFF_WIND, 4.4, rest), smooth(phase(t, 4.4, 5.2)));
        return now;
    }
    private static final double[][] IKKOTSU_HAND = {
        idle(0), waist(2.2, -.10, .50, -.66, -.8, .5, -.3), waist(2.4, -.10, .50, -.66, -.8, .5, -.3),
        hand(5.4, SOFT, .52, .42, -.46, -.8, .5, -.3), hand(6, SOFT, .53, .39, -.46, -.8, .5, -.3),
        hand(8, IN, .145, 1.06, -.235, -.8, .5, -.3), hand(18, SOFT, .145, 1.06, -.235, -.8, .5, -.3),
        waist(22, -.05, .50, -.75, -.8, .5, -.3), waist(22.2, -.05, .50, -.75, -.8, .5, -.3), idle(29)};
    private static final double[][] SOKOTSU_HAND = {
        idle(0), waist(2.2, -.10, .50, -.66, -.8, .5, -.3), waist(2.4, -.10, .50, -.66, -.8, .5, -.3),
        hand(6, SOFT, .52, .56, -.26, -.8, .5, -.3), hand(7.8, SOFT, .54, .50, -.24, -.8, .5, -.3),
        hand(10, IN, .215, .93, -.20, -.8, .5, -.3), hand(13.9, SOFT, .215, .93, -.20, -.8, .5, -.3),
        hand(14.5, OUT, .21, .99, -.19, -.8, .5, -.3), hand(24, SOFT, .21, .99, -.19, -.8, .5, -.3),
        waist(28, -.05, .50, -.75, -.8, .5, -.3), waist(28.2, -.05, .50, -.75, -.8, .5, -.3), idle(35)};

    /** Grip and blade direction of the sword hand, right handed; {@code rest} is where the hand waits, in the same six numbers. */
    public static double[] firstPerson(String kind, double age, double[] rest) {
        double[] now = switch (kind) {
            case "sealed_cut" -> filled(CUT_HAND, age, rest);
            case "sealed_sweep" -> rebuffHand(age, rest);
            case "ikkotsu" -> filled(IKKOTSU_HAND, age, rest);
            default -> filled(SOKOTSU_HAND, age, rest);
        };
        var out = new double[6]; System.arraycopy(now, 2, out, 0, 6); return out;
    }

    // The other hand of the bare blows. tick, ease | x, y, z; it comes from under the view and goes back there.
    private static double[] other(double tick, int ease, double right, double ahead, double up) { return new double[]{tick, ease, right, up, -ahead}; }
    private static double[] seen(double tick, int ease, double right, double ahead, double up) { return other(tick, ease, right, ahead, over(ahead, up)); }
    private static double[] away(double tick, int ease) { return other(tick, ease, -.75, .45, -1.1); }
    private static final double[][] IKKOTSU_OTHER = {
        away(2.4, SOFT), seen(5.4, SOFT, -.26, .74, -.46), seen(6, SOFT, -.26, .74, -.46), away(8, IN)};
    private static final double[][] SOKOTSU_OTHER = {
        away(2.4, SOFT), seen(6, SOFT, -.40, .60, -.46), seen(7.8, SOFT, -.43, .55, -.49), seen(10, IN, -.175, .93, -.40),
        seen(13.9, SOFT, -.175, .93, -.40), seen(14.5, OUT, -.17, .99, -.39), seen(24, SOFT, -.17, .99, -.39), away(28, SOFT)};

    /** Where the free hand is, right handed, or null when this art does not use it. */
    public static double[] otherHand(String kind, double age) {
        var rows = kind.equals("ikkotsu") ? IKKOTSU_OTHER : kind.equals("sokotsu") ? SOKOTSU_OTHER : null;
        if (rows == null || !(age > rows[0][0]) || age >= rows[rows.length - 1][0]) return null;
        var now = keys(rows, age); return new double[]{now[2], now[3], now[4]};
    }
}
