package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;
import static com.bleachmod.common.visual.FrostChoreography.*;

/**
 * What the body of its owner does in the Shikai of Ryujin Jakka: the release, the Taimatsu and the three common blows. The sheets are written as those of {@link FrostChoreography}: directions as (right, ahead, up), for a right hand.
 * He is old and heavy: few movements, all of them whole, and then he stands still while the fire does the rest. No damage, reach or time of the rule lives here.
 */
public final class RyujinShikaiChoreography {
    public static final String RELEASE = "release", TAIMATSU = "taimatsu", DOWN = "down", ACROSS = "across", RISING = "rising";
    /** In the sheets of the blows the blade arrives on this tick, and they end on that one; the swing of the game is laid over them. */
    public static final double LANDS = 6, BLOW = 16;
    private RyujinShikaiChoreography() { }

    /** Ticks of the picture only. The release goes on after the rule gives the body back, and the Taimatsu as long as it turns, while he does nothing else. */
    public static int length(String kind) { return switch (kind) { case RELEASE -> 46; case TAIMATSU -> TaimatsuPath.LASTS + 14; default -> (int) BLOW; }; }
    /** Ticks the rule keeps him. */ public static int busy(String kind) { return kind.equals(RELEASE) ? RyujinReleasePose.LASTS : kind.equals(TAIMATSU) ? 18 : 0; }
    /** Which of the sheets goes with a swing of Better Combat, or null. */
    public static String blow(String clip) { return clip == null ? null : clip.contains("vertical") || clip.contains("slam") ? DOWN : clip.contains("uppercut") ? RISING : clip.contains("horizontal") || clip.contains("swipe") ? ACROSS : null; }
    /** Where a swing that is {@code since} ticks old is in its sheet, when it lands after {@code lands} of its {@code all} ticks. */
    public static double beat(double since, double lands, double all) { lands = Math.max(.5, Math.min(all - .5, lands)); return since < lands ? LANDS * since / lands : LANDS + (BLOW - LANDS) * (since - lands) / (all - lands); }

    private static final double[] ARM = v(.24, .24, -.94), FREE = v(-.14, .04, -1), BLADE = v(.14, .66, -.74);
    private static double[] rest(double tick) { return row(tick, SOFT, ARM, FREE, BLADE, 0, 0, -.05, .05, .05, .05, 0, 0); }

    // Ep. 55. 73 s: he stands with his feet together and raises it upright before his shoulder. 81 s: he lays it before his face, the other palm under it. 84 s: nothing moves. 129 s: both arms thrown open, the chest to the fire. 131 s: he stands.
    private static final double[][] RELEASING;
    static {
        double[] up = v(.02, .10, .995), flat = v(-.98, .12, .03), open = v(.93, .10, -.34), wide = v(-.95, .08, -.30);
        RELEASING = new double[][]{rest(0),
            row(3.6, OUT, v(-.10, .84, -.02), v(-.10, -.02, -1), up, -.05, 0, -.03, .02, .03, .02, 0, 0),
            row(11.5, SOFT, v(-.10, .84, .10), v(-.10, -.02, -1), up, -.05, -.02, -.03, .02, .03, .02, -.03, 0),
            row(14, SOFT, v(-.04, .84, .02), v(.10, .90, -.02), flat, 0, .02, -.03, .02, .03, .02, .04, 0),
            row(16.4, SOFT, v(-.04, .84, .02), v(.10, .90, -.02), flat, 0, .02, -.03, .02, .03, .02, .04, 0),
            row(18.4, OUT, open, wide, v(.80, .18, -.56), 0, -.12, -.16, .16, .16, .16, -.10, .04),
            row(33, SOFT, v(.88, .12, -.46), v(-.90, .10, -.42), v(.66, .22, -.72), 0, -.09, -.16, .16, .16, .16, -.08, .04),
            rest(46)};
    }

    // Ep. 226. 232 s: both hands on the hilt. 233 s: bent over the blow, the sword far out, in the middle of the sea of fire. Ch. 339 and the end of ep. 226: he stands quite still in the clean circle, arms low and open, the point to the ground, and looks ahead.
    private static final double[][] TURNING; private static final int STANDS;
    static {
        double[] hilt = v(-.66, .46, -.60), other = v(.26, .52, -.81), behind = v(-.66, -.70, -.28), still = v(.44, .14, -.89), blade = v(.46, .34, -.82), loose = v(-.44, .12, -.89);
        TURNING = new double[][]{rest(0),
            row(1.3, OUT, hilt, other, behind, .52, .34, .42, .12, -.50, .12, -.04, .20),
            row(1.9, SOFT, hilt, other, behind, .58, .36, .42, .12, -.50, .12, -.04, .22),
            row(3, LINEAR, v(.16, .92, -.36), v(-.20, .50, -.84), v(.10, .98, -.16), .06, .36, .10, .16, -.20, .16, -.04, .24),
            row(4.4, OUT, v(.96, .22, -.14), v(-.78, -.10, -.60), v(.90, .16, -.40), -.50, .32, -.52, .20, .56, .20, -.06, .26),
            row(7.5, SOFT, v(.96, .18, -.18), v(-.80, -.14, -.58), v(.88, .10, -.46), -.54, .30, -.52, .20, .56, .20, -.06, .26),
            row(13.5, SOFT, still, loose, blade, 0, -.05, -.10, .13, .10, .13, -.07, .02),
            row(TaimatsuPath.LASTS, SOFT, still, loose, blade, 0, -.05, -.10, .13, .10, .13, -.07, .02),
            rest(TaimatsuPath.LASTS + 14)}; STANDS = 14;
    }

    // Both hands over the head and straight down, with all his weight.
    private static final double[][] FALLING = {rest(0),
        row(3.7, OUT, v(-.44, .22, .87), v(.44, .28, .85), v(.06, -.72, .69), -.06, -.10, -.34, .08, .34, .08, 0, .05),
        row(4.5, SOFT, v(-.44, .18, .88), v(.44, .24, .87), v(.06, -.80, .60), -.06, -.13, -.34, .08, .34, .08, 0, .05),
        row(6, IN, v(-.48, .86, -.12), v(.48, .86, -.16), v(0, .97, -.10), .04, .28, -.58, .08, .62, .08, -.02, .19),
        row(7, OUT, v(-.46, .68, -.58), v(.46, .66, -.60), v(-.02, .80, -.60), .04, .36, -.62, .08, .66, .08, -.02, .24),
        row(10.5, SOFT, v(-.46, .66, -.60), v(.46, .64, -.62), v(-.02, .78, -.62), .04, .34, -.62, .08, .66, .08, -.02, .24), rest(BLOW)};
    // Ep. 371, 352 s: one arm, from across the chest to its whole length on the other side; the other arm is thrown away from it.
    private static final double[][] OPENING = {rest(0),
        row(3.7, OUT, v(-.82, .50, -.22), v(-.30, .34, -.89), v(-.78, -.58, .06), .60, .14, .34, .10, -.38, .12, 0, .12),
        row(4.5, SOFT, v(-.84, .46, -.22), v(-.30, .34, -.89), v(-.74, -.64, .06), .68, .15, .34, .10, -.38, .12, 0, .13),
        row(5.3, LINEAR, v(-.42, .90, -.10), v(-.52, .22, -.82), v(-.62, .78, .02), .30, .15, .16, .13, -.10, .15, 0, .14),
        row(6, LINEAR, v(.34, .93, 0), v(-.74, .02, -.66), v(.38, .92, .05), -.08, .14, -.06, .18, .18, .19, 0, .15),
        row(7.2, OUT, v(.98, .10, .14), v(-.96, -.22, -.14), v(.96, -.05, .26), -.46, .09, -.28, .26, .42, .24, 0, .17),
        row(10.5, SOFT, v(.98, .06, .16), v(-.96, -.24, -.12), v(.95, -.10, .29), -.48, .08, -.28, .26, .42, .24, 0, .17), rest(BLOW)};
    // Ours: it takes the place of a thrust, which he does not do anywhere that was seen. Out of the low side, straight up before him.
    private static final double[][] CLIMBING = {rest(0),
        row(3.7, OUT, v(-.50, .28, -.82), v(-.40, -.16, -.90), v(-.42, -.62, -.66), .40, .26, .42, .08, -.44, .10, 0, .18),
        row(4.5, SOFT, v(-.50, .24, -.83), v(-.40, -.16, -.90), v(-.38, -.68, -.63), .46, .28, .42, .08, -.44, .10, 0, .20),
        row(5.3, LINEAR, v(-.20, .70, -.68), v(-.48, -.22, -.85), v(-.14, .62, -.77), .24, .24, .20, .09, -.18, .11, 0, .16),
        row(6, LINEAR, v(.02, .98, -.10), v(-.56, -.28, -.78), v(0, .99, .10), .02, .12, -.06, .10, .14, .12, 0, .10),
        row(7.2, OUT, v(.30, .46, .84), v(-.66, -.36, -.66), v(.16, .10, .98), -.26, -.06, -.30, .10, .38, .12, -.04, .04),
        row(10.5, SOFT, v(.32, .40, .86), v(-.66, -.38, -.65), v(.17, .02, .98), -.28, -.07, -.30, .10, .38, .12, -.04, .04), rest(BLOW)};

    private static double[] sheet(String kind, double t) {
        var now = keys(switch (kind) { case RELEASE -> RELEASING; case TAIMATSU -> TURNING; case DOWN -> FALLING; case ACROSS -> OPENING; default -> CLIMBING; }, t);
        if (kind.equals(TAIMATSU) && t > STANDS && t < TaimatsuPath.LASTS) { double breath = Math.sin((t - STANDS) * .105); now[12] += .012 * breath; now[4] += .010 * breath; now[7] += .010 * breath; } // he only breathes
        return now;
    }
    public static Stance stance(String kind, double age, float sign) {
        int duration = length(kind); if (!(age > 0) || age >= duration) return new Stance(Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, 0, 0, 0, 0, 0, 0, 0); return FrostChoreography.stance(sheet(kind, age), age, duration, sign);
    }
    /** For tests: where the arm, the other arm and the blade point on that tick, as they are written. */
    public static Vec3[] points(String kind, double age) { var r = sheet(kind, age); return new Vec3[]{new Vec3(r[2], r[3], r[4]), new Vec3(r[5], r[6], r[7]), new Vec3(r[8], r[9], r[10])}; }

    // ---- first person: view space in blocks. The blows are seen as the game moves them ----
    /** As {@link FrostChoreography#hand}, but it may sink behind the bar: it makes room. */ private static double[] low(double tick, int ease, double right, double ahead, double up, double r, double f, double u) { return new double[]{tick, ease, right, up, -ahead, r, u, -f}; }
    /** Upright at his side and out of the middle; laid low across the foot of the view; out to the side with the arm; and then where it rests. */
    private static final double[][] RELEASE_HAND = {idle(0),
        hand(3.6, OUT, .50, .86, -.36, -.02, .06, 1), hand(11.5, SOFT, .50, .84, -.33, -.02, .05, 1), low(12.7, LINEAR, .52, .80, -.50, -.62, .30, .62), low(14, SOFT, .48, .80, -.47, -.98, .20, .03), low(16.4, SOFT, .48, .80, -.47, -.98, .20, .03),
        hand(18.6, OUT, .80, .74, -.34, .62, .40, .52), hand(26, SOFT, .78, .76, -.35, .50, .46, .60), idle(38)};
    /** Both hands at the other hip, one cut across the foot of the view, and then low and to the side: while the fire turns the whole view is free to aim. */
    private static final double[][] TAIMATSU_HAND = {idle(0),
        hand(1.3, OUT, -.10, .62, -.44, -.80, -.36, -.20), hand(1.9, SOFT, -.13, .60, -.44, -.80, -.40, -.20), hand(3, LINEAR, .22, .92, -.42, -.12, .98, .02), hand(4.4, OUT, .74, .72, -.36, .82, .50, .16), hand(7.5, SOFT, .76, .70, -.36, .84, .44, .18),
        low(14, SOFT, .74, .84, -.52, .34, .78, .30), low(TaimatsuPath.LASTS, SOFT, .74, .84, -.52, .34, .78, .30), idle(TaimatsuPath.LASTS + 12)};
    private static double[] other(double tick, int ease, double right, double ahead, double up) { return new double[]{tick, ease, right, up, -ahead}; }
    private static final double[][] RELEASE_OTHER = {other(11.6, SOFT, -.60, .50, -1.0), other(14, SOFT, -.30, .80, -.55), other(16.4, SOFT, -.30, .80, -.55), other(18.4, OUT, -1.0, .60, -.60), other(20, SOFT, -1.1, .5, -1.1)};
    private static final double[][] TAIMATSU_OTHER = {other(0, SOFT, -.50, .50, -.95), other(1.3, OUT, -.20, .60, -.50), other(1.9, SOFT, -.22, .58, -.50), other(3.4, SOFT, -.70, .50, -.80), other(5, SOFT, -.9, .5, -1.1)};
    public static double[] firstPerson(String kind, double age, double[] rest) { var now = filled(kind.equals(RELEASE) ? RELEASE_HAND : TAIMATSU_HAND, age, rest); var out = new double[6]; System.arraycopy(now, 2, out, 0, 6); return out; }
    /** Where the free hand is, right handed, or null while it is out of the view. */
    public static double[] otherHand(String kind, double age) { var rows = kind.equals(RELEASE) ? RELEASE_OTHER : TAIMATSU_OTHER; if (!(age > rows[0][0]) || age >= rows[rows.length - 1][0]) return null; var now = keys(rows, age); return new double[]{now[2], now[3], now[4]}; }
}
