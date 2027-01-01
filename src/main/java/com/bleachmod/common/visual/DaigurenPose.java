package com.bleachmod.common.visual;

import static com.bleachmod.common.visual.FrostChoreography.*;

/**
 * What his own body does in the Bankai of Hyorinmaru, and not the ice: how he stands when the rings open, and how he goes through the blow that the tail closes. Written as the other sheets of this sword ({@link FrostChoreography}): right hand, directions as (right, ahead, up), trunk turn positive to the left, lean forward.
 * The body of the game has no waist, elbow or knee: a low stance is legs apart and a trunk that leans, and a twist turns him whole.
 */
public final class DaigurenPose {
    private DaigurenPose() { }

    // ---- the release ----
    /** Until here both hands hold the sword down before him ({@link HyorinmaruPlayerPose}); the rings open and throw his arms apart. */
    private static final double BORN = HyorinmaruTimeline.COMMIT - 1;
    /**
     * Ch. 170 and ep. 60: feet wide apart, trunk low over them, the arm of the dragon out at his side with the point of the sword to the ground, the claw open and low at the other, and his eyes on the one ahead.
     * tick, ease | sword arm | free arm | blade | trunk turn, lean | sword leg, splay | free leg, splay | head down | hips down
     */
    private static final double[][] RELEASE = {
        row(BORN, SOFT, v(-.22, .78, -.58), v(.22, .78, -.58), v(0, .20, -.98), 0, .30, -.10, .06, .12, .06, .10, .03),
        row(BORN + 5, OUT, v(.93, .12, -.16), v(-.93, -.04, -.20), v(.80, .30, -.20), -.06, -.04, -.26, .52, .30, .52, -.06, .22),
        row(BORN + 15, SOFT, v(.76, .40, -.50), v(-.68, .34, -.66), v(.54, .34, -.77), -.24, .34, -.40, .54, .50, .52, .02, .33),
        row(BORN + 92, SOFT, v(.76, .40, -.50), v(-.68, .34, -.66), v(.54, .34, -.77), -.24, .31, -.40, .54, .50, .52, .02, .31),
        row(HyorinmaruTimeline.DURATION, SOFT, v(.30, .34, -.89), v(-.16, .10, -1), v(-.10, .86, -.36), -.10, .05, -.22, .05, .20, .05, 0, .02)};
    /** How far he has let go of the grip with both hands, 0 to 1. */
    public static float open(double age) { return (float) smooth((age - BORN) / 2.5); }
    /** {@code sign}: 1 for the right hand, -1 for the left. */
    public static Stance release(double age, float sign) {
        var now = keys(RELEASE, age); double held = age - BORN; if (held > 12 && age < 345) { double breath = Math.sin(held * .11); now[12] += .012 * breath; now[18] += .006 * breath; }
        return with(now, sign, open(age) * (float) (1 - smooth((age - 345) / (HyorinmaruTimeline.DURATION - 345.0))));
    }

    // ---- the blow: the blade first and then the tail ----
    /** The last tick of it. */ public static final double LENGTH = 27;
    /**
     * Ch. 208 and ep. 104: the blade has gone by and he goes with it, low, one foot far ahead; he ends with his shoulder to the one he struck, the sword out behind him, the other arm across his chest, looking back at him over that shoulder while the tail comes around. Ticks from the moment of the blade; the tail is ahead of him at about 13.
     */
    private static final double[][] BLOW = {
        row(0, SOFT, v(.50, .84, -.10), v(-.50, .30, -.80), v(.72, .68, -.06), -.08, .16, -.34, .10, .38, .08, 0, .08),
        row(5, OUT, v(.88, .16, -.42), v(.34, .78, -.50), v(.66, -.60, -.42), -.62, .36, -.66, .14, .74, .12, 0, .26),
        row(7.5, SOFT, v(.88, .12, -.44), v(.40, .78, -.46), v(.64, -.64, -.42), -.70, .38, -.66, .14, .74, .12, 0, .27),
        row(13, IN, v(.86, -.10, -.42), v(.52, .76, -.36), v(.46, -.80, -.34), -1.08, .32, -.72, .16, .80, .14, -.04, .29),
        row(18, SOFT, v(.84, -.04, -.50), v(.44, .72, -.52), v(.50, -.74, -.42), -.96, .28, -.66, .14, .72, .12, 0, .25),
        row(LENGTH, SOFT, v(.30, .34, -.89), v(-.16, .10, -1), v(-.10, .86, -.36), -.10, .05, -.22, .05, .20, .05, 0, .02)};
    /** {@code t}: ticks since the blade. */
    public static Stance blow(double t, float sign) { return with(keys(BLOW, t), sign, t < 0 || t >= LENGTH ? 0 : (float) (smooth(t / 2.5) * (1 - smooth((t - 19.5) / (LENGTH - 19.5))))); }

    private static Stance with(double[] now, float sign, float weight) { var s = stance(now, 5, 10, sign); return new Stance(s.arm(), s.free(), s.body(), s.item(), s.legSword(), s.legFree(), s.splaySword(), s.splayFree(), s.head(), s.down(), weight); }
}
