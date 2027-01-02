package com.bleachmod.common.visual;

import static com.bleachmod.common.visual.FrostChoreography.*;

/**
 * What his own body does when the Shikai of Hyorinmaru is released, in both views. Written as the other sheets of this sword ({@link FrostChoreography}): right hand, directions as (right, ahead, up).
 * Ep. 104 (103 s) and the anime of today against Cang Du (38 s): the sword upright before his face, both hands on it, feet apart, and his eyes on the other one past the blade. Ep. 239: one arm takes it up to the sky and his face goes with it. Then it comes down at his side, with its point to the ground, as he stands with it in the anime of today.
 */
public final class CrescentPose {
    /** Ticks of the rule: the form changes, and he has his body back. */ public static final int COMMIT = 16, BUSY = 24;
    /** Ticks of the picture: he stays as he ended while he does nothing else. */ public static final double LENGTH = 44;
    private CrescentPose() { }
    private static double[] rest(double tick) { return row(tick, SOFT, v(.30, .34, -.89), v(-.16, .10, -1), v(-.10, .86, -.36), -.10, .05, -.22, .05, .20, .05, 0, .02); }
    // tick, ease | sword arm | free arm | blade | trunk turn, lean | sword leg, splay | free leg, splay | head down | hips down
    private static final double[][] RELEASE;
    static {
        double[] hilt = v(-.40, .88, -.24), other = v(.42, .86, -.30), up = v(0, .05, 1), sky = v(-.10, .22, .97), low = v(-.56, .02, -.82);
        RELEASE = new double[][]{rest(0),
            row(3.2, OUT, hilt, other, up, 0, .05, -.30, .20, .34, .20, .02, .10),
            row(11.5, SOFT, v(-.40, .89, -.18), v(.42, .87, -.24), up, 0, .02, -.32, .22, .36, .22, 0, .12),
            row(14.2, SOFT, v(-.38, .80, -.44), v(.40, .78, -.48), v(0, .12, .99), .04, .20, -.36, .24, .42, .24, .06, .20), // he gathers
            row(COMMIT, IN, sky, low, v(.02, .04, 1), -.06, -.12, -.22, .20, .24, .20, -.34, .03),
            row(18.6, SOFT, sky, low, v(.02, .04, 1), -.06, -.13, -.22, .20, .24, .20, -.36, .03),
            row(22.6, OUT, v(.84, .34, -.42), v(-.54, -.06, -.84), v(.66, .50, -.56), -.22, .10, -.44, .22, .44, .20, .02, .18),
            row(36, SOFT, v(.80, .36, -.48), v(-.50, -.02, -.87), v(.62, .52, -.60), -.20, .07, -.40, .20, .40, .18, 0, .15),
            rest(LENGTH)};
    }
    /** {@code sign}: 1 for the right hand, -1 for the left. */
    public static Stance release(double age, float sign) { var s = stance(keys(RELEASE, age), 5, 10, sign); return new Stance(s.arm(), s.free(), s.body(), s.item(), s.legSword(), s.legFree(), s.splaySword(), s.splayFree(), s.head(), s.down(), age < 0 || age >= LENGTH ? 0 : (float) (smooth(age / 1.6) * (1 - smooth((age - 37) / (LENGTH - 37))))); }

    // Through his own eyes: upright to the right of the middle, so that whom he looks at stays in sight; over the edge of the screen; and down at his side.
    private static final double[][] HAND = {idle(0),
        hand(3.2, OUT, .20, .78, -.30, -.04, .10, 1), hand(11.5, SOFT, .20, .76, -.27, -.03, .08, 1), hand(14.2, SOFT, .22, .70, -.40, -.04, .16, .98), hand(COMMIT, IN, .30, .66, .10, .02, .02, 1), hand(18.6, SOFT, .31, .66, .12, .02, .02, 1),
        hand(22.6, OUT, .66, .82, -.34, .52, .76, .12), hand(30, SOFT, .64, .80, -.34, .30, .72, .40), idle(36)};
    private static final double[][] OTHER = {{0, SOFT, -.40, -1.1, -.55}, {3.2, OUT, .13, -.44, -.72}, {11.5, SOFT, .13, -.41, -.70}, {14.2, SOFT, .14, -.54, -.64}, {16.5, IN, -.30, -1.1, -.50}, {40, SOFT, -.30, -1.1, -.50}};
    /** Grip and way of the blade for a right hand; {@code rest}: where the hand waits, in the same six numbers. */
    public static double[] firstPerson(double age, double[] rest) { var now = filled(HAND, age, rest); var out = new double[6]; System.arraycopy(now, 2, out, 0, 6); return out; }
    /** The other hand, on the grip under the first one until he lifts it. */
    public static double[] otherHand(double age) { var now = keys(OTHER, age); return new double[]{now[2], now[3], now[4]}; }
    /** Ticks after which the hand waits again as always. */ public static final double HAND_LENGTH = 36;
}
