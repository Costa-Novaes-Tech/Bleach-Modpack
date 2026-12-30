package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;
import java.util.List;

/** Sword gestures only: no attack scheduling, reach, damage, movement or release changes. */
public final class BenihimeChoreography {
    public static final List<String> TECHNIQUES=List.of("cane_draw","byakurai","six_rods","gigai","senju_koten_taiho","nake","shield","shibari","hiasobi","dissection","reconstruction","final_stitch","path");
    private record Key(float phase,Vec3 arm,Vec3 support,Vec3 body,Vec3 leg,Vec3 hand,Vec3 rotation) { }
    private BenihimeChoreography() { }
    private static Vec3 v(double x,double y,double z){return new Vec3(x,y,z);}
    private static Key neutral(float t){return new Key(t,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO);}
    private static Key k(float t,double ax,double ay,double az,double torso,Vec3 support,Vec3 hand,Vec3 rotation){
        return new Key(t,v(ax,ay,az),support,v(.04,torso,0),v(.06,0,.025),hand,rotation);
    }
    private static double smooth(double t){t=Math.max(0,Math.min(1,t));return t*t*(3-2*t);}
    private static Vec3 mirror(Vec3 p,float sign){return p.multiply(1,sign,sign);}
    private static RyujinChoreography.Pose curve(float age,int duration,float sign,Key... keys){
        if(!Float.isFinite(age)||duration<1||age<=0||age>=duration)return new RyujinChoreography.Pose(Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,0);
        float t=age/duration;int i=1;while(i<keys.length-1&&t>keys[i].phase)i++;
        var a=keys[i-1];var b=keys[i];double f=smooth((t-a.phase)/(b.phase-a.phase));
        float w=(float)(smooth(age/1.25)*smooth((duration-age)/1.75));
        return new RyujinChoreography.Pose(mirror(a.arm.lerp(b.arm,f),sign),mirror(a.support.lerp(b.support,f),sign),
                mirror(a.body.lerp(b.body,f),sign),mirror(a.leg.lerp(b.leg,f),sign),Vec3.ZERO,
                a.hand.lerp(b.hand,f).multiply(sign,1,1),mirror(a.rotation.lerp(b.rotation,f),sign),w);
    }
    /** Three short cuts replace ability gestures reused on vanilla swings. */
    public static RyujinChoreography.Pose melee(int combo,float age,int duration,float sign){
        Vec3 support=v(-.45,.12,.10),grip=v(-.035,.015,-.07);
        return switch(Math.floorMod(combo,3)){
            case 0->curve(age,duration,sign,neutral(0),
                    k(.18F,-.85,.65,-.42,-.18,support,grip,v(-.12,-.35,-.28)),
                    k(.48F,-.25,-.45,.28,.18,support,grip,v(.16,.32,.20)),
                    k(.72F,-.35,-.55,.20,.20,support,grip,v(.10,.28,.12)),neutral(1));
            case 1->curve(age,duration,sign,neutral(0),
                    k(.18F,-.35,-.65,.35,.18,support,grip,v(.08,.35,.24)),
                    k(.48F,-.65,.50,-.30,-.18,support,grip,v(-.14,-.30,-.20)),
                    k(.72F,-.65,.55,-.20,-.20,support,grip,v(-.08,-.26,-.10)),neutral(1));
            default->curve(age,duration,sign,neutral(0),
                    k(.18F,-.75,.12,-.12,-.10,v(-.65,.12,.18),v(-.05,-.03,.03),v(-.15,.08,0)),
                    k(.48F,-.28,-.10,-.05,.14,v(-.55,.12,.16),v(-.02,-.015,-.22),v(.12,0,-.03)),
                    k(.70F,-.35,-.12,-.06,.12,support,v(-.025,-.01,-.15),v(.08,0,-.02)),neutral(1));
        };
    }
    /** Eight existing techniques, same server leases; redirection belongs to presentation only. */
    public static RyujinChoreography.Pose technique(String kind,float age,int duration,float sign){
        Vec3 support=v(-.6,.18,.16),grip=v(-.04,.02,-.07);
        return switch(kind){
            // Raised and cut on the ticks the crescent leaves.
            case "nake"->curve(age,duration,sign,neutral(0),
                    k(.10F,-1.95,.75,-.36,-.24,support,grip,v(-.35,-.4,-.25)),
                    k(.25F,-.35,-.55,.26,.20,support,v(-.02,-.04,-.18),v(.25,.3,.12)),
                    k(.60F,-.45,-.48,.14,.16,support,grip,v(.12,.22,.08)),neutral(1));
            case "dissection"->curve(age,duration,sign,neutral(0),
                    k(.22F,-.65,.65,-.30,-.24,support,grip,v(-.35,-.4,-.25)),
                    k(.48F,-.35,-.40,.20,.20,support,v(-.02,-.04,-.18),v(.25,.3,.12)),
                    k(.76F,-.45,-.48,.14,.16,support,grip,v(.12,.22,.08)),neutral(1));
            case "shield"->curve(age,duration,sign,neutral(0),
                    k(.25F,-1.15,-.30,-.30,-.12,v(-1.0,.30,.24),v(-.12,.04,-.1),v(-.10,-.15,.4)),
                    k(.72F,-1.12,-.30,-.28,-.10,v(-1.0,.30,.24),v(-.12,.04,-.1),v(-.08,-.15,.36)),neutral(1));
            // The net gathers over the shoulder and is thrown on the fourth tick.
            case "shibari"->curve(age,duration,sign,neutral(0),
                    k(.17F,-2.3,.45,-.35,-.18,v(-1.05,-.55,.30),grip,v(-.30,.3,.20)),
                    k(.36F,-1.0,-.35,.10,.18,v(-1.05,.25,.12),v(-.06,.02,-.17),v(.12,-.22,.05)),
                    k(.8F,-.75,-.10,-.02,.08,v(-.75,.1,.10),grip,v(.05,-.1,0)),neutral(1));
            // Over a net the point goes down into it at once.
            case "hiasobi"->duration<=16?curve(age,duration,sign,neutral(0),
                    k(.09F,-1.25,.15,-.16,-.08,v(-1.0,-.25,.20),grip,v(-.2,.2,.12)),
                    k(.20F,-.62,-.12,-.05,.30,v(-.75,.1,.12),v(-.02,-.06,-.22),v(.62,-.08,-.12)),
                    k(.86F,-.64,-.12,-.05,.28,v(-.75,.1,.12),v(-.02,-.06,-.20),v(.58,-.08,-.10)),neutral(1)):curve(age,duration,sign,neutral(0),
                    k(.10F,-1.25,.30,-.24,-.12,v(-1.0,-.25,.20),grip,v(-.16,.2,.12)),
                    k(.24F,-.62,-.14,.02,.16,v(-.55,.1,.12),v(-.02,-.06,-.20),v(.20,-.08,-.12)),
                    k(.50F,-.78,.10,-.12,.06,v(-.6,.05,.12),grip,v(.02,.06,.02)),
                    k(.64F,-.60,-.16,.04,.14,v(-.55,.1,.12),v(-.02,-.05,-.17),v(.18,-.08,-.10)),
                    k(.86F,-.74,.08,-.08,.06,support,grip,v(.04,.04,0)),neutral(1));
            case "reconstruction"->curve(age,duration,sign,neutral(0),
                    k(.22F,-.85,.35,-.20,-.1,v(-1.1,-.25,.25),grip,v(-.12,.22,-.1)),
                    k(.5F,-.75,.12,-.10,0,v(-.95,-.10,.15),v(-.07,.04,-.1),v(-.08,.06,-.16)),
                    k(.78F,-.8,.22,-.16,.08,v(-1.0,-.2,.20),grip,v(-.1,.12,-.08)),neutral(1));
            case "final_stitch"->curve(age,duration,sign,neutral(0),
                    k(.20F,-1.8,.55,-.45,-.14,v(-1.8,-.55,.45),grip,v(-.25,.3,-.2)),
                    k(.48F,-2.4,.3,-.3,0,v(-2.4,-.3,.3),v(-.05,.08,-.1),v(-.4,.1,0)),
                    k(.80F,-.5,-.3,.12,.18,v(-.5,.3,-.12),v(-.03,-.04,-.18),v(.3,-.2,.1)),
                    k(.92F,-.55,-.2,.1,.1,support,grip,v(.1,-.1,0)),neutral(1));
            case "gigai","path"->curve(age,duration,sign,neutral(0),
                    k(.2F,-.80,.10,-.12,-.1,support,v(-.04,-.03,.04),v(-.2,.1,0)),
                    k(.5F,-.35,-.1,-.06,.16,support,v(-.03,-.02,-.22),v(.08,0,-.08)),
                    k(.75F,-.50,-.1,-.06,.1,support,grip,v(.04,0,-.04)),neutral(1));
            default->curve(age,duration,sign,neutral(0),neutral(1));
        };
    }
    // ---- the four sealed arts: their own timelines, one key per beat of the ficha, in ticks ----

    /** Whole body of a sealed art. Arms and legs are already local to the turned and leaning body. Right handed; mirrored for the left. */
    public record Stance(Vec3 arm, Vec3 support, Vec3 body, double legSword, double legFree, Vec3 item, double reach, float weight) { }
    /** The hand that strains before the Senju leaves: a shake from tick eighteen that grows to the blow, -1 to 1. Comfort options may leave it out. */
    public static double tremor(String kind, double age) {
        if (!kind.equals("senju_koten_taiho") || age <= 18 || age >= 24) return 0;
        double grown = (age - 18) / (24 - 18);
        return grown * grown * Math.sin((age - 18) * 2.7);
    }
    /** Ticks on which the sword hand holds the closed cane: handle and wood, no blade. */
    public static final double CANE_DRAW_CLOSED = 1.7, CANE_DRAWN = 3.8, SHEATH_BACK = 12, SENJU_CLOSED = 1.9, SENJU_OPEN = 34;
    public static boolean sealed(String kind) { return kind.equals("cane_draw") || kind.equals("byakurai") || kind.equals("six_rods") || kind.equals("senju_koten_taiho"); }
    public static boolean caneClosed(String kind, double age) {
        return kind.equals("cane_draw") && age >= CANE_DRAW_CLOSED && age < CANE_DRAWN || kind.equals("senju_koten_taiho") && age >= SENJU_CLOSED && age < SENJU_OPEN;
    }
    /** The wood is not at the waist: it is on the blade or in the free hand. */
    public static boolean sheathAway(String kind, double age) { return kind.equals("cane_draw") && age >= CANE_DRAW_CLOSED && age < SHEATH_BACK || caneClosed(kind, age); }
    /** The blade is out and the free hand still carries the empty wood. */
    public static boolean sheathInHand(String kind, double age) { return kind.equals("cane_draw") && age >= CANE_DRAWN && age < SHEATH_BACK; }
    /** The free hand points two fingers. */
    public static boolean fingers(String kind) { return kind.equals("byakurai") || kind.equals("six_rods"); }

    /*
     * Columns: tick | sword arm x,y | free arm x,y | lean forward, turn to the free side | sword leg, free leg | cane azimuth (to the sword side), elevation | cane along the arm 0..1.
     * Arm angles are absolute, as in the ficha; the cane direction only matters for the item bone.
     */
    private static final double[][] CANE = {
        {0,     -.35, 0,     0, 0,          0, 0,        0, 0,         .00, -.10, 0},
        {1.1,   -.72, -.38,  -.42, .08,     .10, .30,    -.25, .22,    -1.7, -.30, 0},
        {2.4,   -.90, -.90,  -.52, .06,     .24, .66,    -.58, .52,    -2.55, -.22, 0},
        {3.7,   -.86, -.84,  -.49, .04,     .22, .62,    -.55, .50,    -2.50, -.26, 0},
        {4.5,   -.98, -.70,  -.42, -.12,    .25, .70,    -.62, .54,    -2.10, -.45, 0},
        {5.3,  -1.36, -.22,  -.34, -.78,    .22, .31,    -.70, .57,    -1.00, -.12, 0},
        {6,    -1.79, .31,   -.30, -1.39,   .18, -.12,   -.75, .60,    .05, .28, 0},
        {7.1,  -2.68, 1.18,  -.48, -1.92,   .04, -.50,   -.67, .62,    .75, 1.20, 0},
        {8.4,  -2.50, 1.05,  -.46, -1.80,   .06, -.42,   -.65, .60,    .70, 1.05, 0},
        {10,   -2.47, 1.03,  -.45, -1.76,   .06, -.40,   -.64, .59,    .68, 1.02, 0},
        {13,   -1.20, .45,   -.22, -.70,    .04, -.16,   -.30, .28,    .30, .35, 0},
        {16,    -.35, 0,     0, 0,          0, 0,        0, 0,         .00, -.10, 0}};
    private static final double[][] BYAKURAI = {
        {0,     -.35, 0,     0, 0,          0, 0,        0, 0,         .00, -.10, 0},
        {1.8,   -.28, .60,   -.95, -.50,   .06, .08,     -.08, .08,    .30, -.30, 0},
        {4.5,   -.37, 1.55,  -1.64, -.12,  -.03, -.50,   .30, -.37,    .70, -.55, 0},
        {6,     -.40, 1.73,  -1.81, -.19,  -.06, -.59,   .36, -.43,    .75, -.60, 0},
        {7,     -.39, 1.70,  -1.76, -.20,  -.05, -.55,   .35, -.42,    .75, -.60, 0},
        {8.2,   -.46, 1.91,  -2.04, -.30,  -.17, -.46,   .42, -.42,    .95, -.65, 0},
        {9.6,   -.39, 1.73,  -1.68, -.18,  -.02, -.56,   .35, -.42,    .75, -.60, 0},
        {11,    -.40, 1.72,  -1.76, -.20,  -.05, -.55,   .36, -.42,    .75, -.60, 0},
        {13,    -.39, 1.55,  -1.60, -.18,  -.03, -.48,   .31, -.36,    .70, -.55, 0},
        {15.5,  -.37, .70,   -.76, -.08,   -.01, -.20,   .14, -.16,    .35, -.30, 0},
        {18,    -.35, 0,     0, 0,          0, 0,        0, 0,         .00, -.10, 0}};
    private static final double[][] RODS = {
        {0,     -.35, 0,     0, 0,          0, 0,        0, 0,         .00, -.10, 0},
        {2.6,   -.32, 1.20,  -1.25, .20,   -.03, -.12,   .12, -.14,    .50, -.40, 0},
        {5.4,   -.37, 1.63,  -2.10, -.02,  -.10, -.24,   .25, -.30,    .70, -.50, 0},
        {6.0,   -.35, 1.56,  -2.26, .04,   -.15, -.16,   .21, -.26,    .65, -.45, 0},
        {7.0,   -.46, 2.03,  -1.56, -.26,  .15, -.64,    .50, -.55,    1.00, -.60, 0},
        {8.4,   -.44, 1.92,  -1.74, -.20,  .09, -.56,    .44, -.49,    .90, -.58, 0},
        {10.6,  -.44, 1.93,  -1.69, -.20,  .11, -.58,    .46, -.50,    .90, -.58, 0},
        {12.2,  -.44, 1.93,  -1.54, -.20,  .15, -.60,    .50, -.52,    .90, -.58, 0},
        {13.4,  -.44, 1.93,  -1.46, -.20,  .17, -.62,    .52, -.53,    .90, -.58, 0},
        {16,    -.40, 1.40,  -1.38, -.16,  .09, -.42,    .36, -.38,    .60, -.45, 0},
        {20,    -.35, 0,     0, 0,          0, 0,        0, 0,         .00, -.10, 0}};
    private static final double[][] SENJU = {
        {0,     -.35, 0,     0, 0,          0, 0,        0, 0,         .00, -.10, 0},
        {1.9,   -.80, -.50,  -.90, .28,    .12, .16,     -.16, .16,    -1.20, -.20, 0},
        {3.0,   -.72, -.42,  -.74, -.40,   .14, .06,     -.20, .18,    -.60, -.35, .3},
        {4.6,  -1.65, -.10,  -.40, -1.80,  -.04, .44,    -.47, .44,    -.10, .08, 1},
        {5.6,  -1.76, -.06,  -.37, -1.91,  -.07, .48,    -.50, .46,    -.08, .15, 1},
        {7.0,  -1.64, -.10,  -.40, -1.79,  -.04, .44,    -.47, .44,    -.10, .08, 1},
        {12.5, -1.67, -.10,  -.42, -1.82,  -.04, .45,    -.47, .44,    -.10, .08, 1},
        {15,   -2.16, -.02,  -.56, -1.95,  -.14, .36,    -.45, .42,    -.02, .60, 1},
        {15.9, -2.24, -.02,  -.58, -1.97,  -.17, .34,    -.43, .40,    -.02, .68, 1},
        {17.2, -1.46, -.14,  -.68, -2.27,  .15, .65,     -.73, .62,    -.12, -.10, 1},
        {18.6, -1.62, -.12,  -.60, -2.12,  .08, .56,     -.65, .57,    -.12, .06, 1},
        {21,   -1.55, -.12,  -.66, -2.22,  .17, .64,     -.73, .62,    -.12, .01, 1},
        {23.8, -1.45, -.12,  -.72, -2.32,  .28, .73,     -.82, .68,    -.12, -.06, 1},
        {25,   -1.92, -.09,  -.56, -1.98,  -.05, .50,    -.56, .52,    -.10, .34, 1},
        {26.4, -1.55, -.11,  -.62, -2.10,  .12, .59,     -.66, .57,    -.11, .02, 1},
        {28,   -1.60, -.10,  -.55, -1.85,  .08, .52,     -.60, .52,    -.10, .05, 1},
        {31,    -.90, -.04,  -.28, -.90,   .04, .24,     -.28, .25,    -.05, -.10, .5},
        {34,    -.35, 0,     0, 0,          0, 0,        0, 0,         .00, -.10, 0}};
    private static double[][] sheet(String kind) { return switch (kind) { case "cane_draw" -> CANE; case "byakurai" -> BYAKURAI; case "six_rods" -> RODS; default -> SENJU; }; }

    /** Monotone cubic through the keys: eases into every extreme and never overshoots on its own; overshoot is a key. Column 0 is the tick. */
    public static double[] spline(double[][] keys, double age) {
        int n = keys.length, i = 0; while (i < n - 2 && age > keys[i + 1][0]) i++;
        double h = keys[i + 1][0] - keys[i][0], s = Math.max(0, Math.min(1, (age - keys[i][0]) / h)), s2 = s * s, s3 = s2 * s;
        var out = new double[keys[0].length]; out[0] = age;
        for (int k = 1; k < out.length; k++) out[k] = (2 * s3 - 3 * s2 + 1) * keys[i][k] + (s3 - 2 * s2 + s) * slope(keys, i, k) * h + (-2 * s3 + 3 * s2) * keys[i + 1][k] + (s3 - s2) * slope(keys, i + 1, k) * h;
        return out;
    }
    private static double slope(double[][] b, int i, int k) {
        if (i == 0 || i == b.length - 1) return 0;
        double before = (b[i][k] - b[i - 1][k]) / (b[i][0] - b[i - 1][0]), after = (b[i + 1][k] - b[i][k]) / (b[i + 1][0] - b[i][0]);
        return before * after <= 0 ? 0 : 2 * before * after / (before + after);
    }
    /** The trunk and the legs follow the arms this many ticks late. */
    private static final double DRAG = .6;
    public static Stance stance(String kind, double age, int duration, float sign) {
        if (!(age > 0) || duration < 1 || age >= duration) return new Stance(Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, 0, 0, Vec3.ZERO, 0, 0);
        var keys = sheet(kind); var now = spline(keys, age); var late = spline(keys, Math.max(0, age - DRAG));
        double lean = late[5], turn = late[6];
        var item = item(now, lean, turn);
        float w = (float) (smooth(age / 1.5) * smooth((duration - age) / 2.5));
        return new Stance(mirror(v(now[1] - lean, now[2] + turn, 0), sign), mirror(v(now[3] - lean, now[4] + turn, 0), sign),
                mirror(v(-lean, turn, 0), sign), late[7] - lean, late[8] - lean, mirror(item, sign),
                fingers(kind) ? smooth(age / 4) * smooth((duration - age) / 5) : 0, w);
    }
    /**
     * The item bone that points the blade where the sheet asks. The hand holds it along (0, -.1, -.995) of the arm when the bone is at rest;
     * playerAnimator turns the bone Z, Y, X in the frame of the hand, which is the arm frame turned by (x, y, z) -> (-x, -z, -y).
     */
    private static Vec3 item(double[] row, double lean, double turn) {
        double az = row[9] + turn, el = row[10] + lean, along = row[11];
        double rx = row[1] - lean, ry = row[2] + turn;
        Vec3 wanted = v(-Math.cos(el) * Math.sin(az), -Math.sin(el), -Math.cos(el) * Math.cos(az));
        if (along > 0) wanted = wanted.scale(1 - along).add(armAxis(rx, ry).scale(along)).normalize();
        // Out of the body frame into the arm frame: undo the yaw, then the pitch.
        double x = wanted.x * Math.cos(ry) - wanted.z * Math.sin(ry), z = wanted.x * Math.sin(ry) + wanted.z * Math.cos(ry), y = wanted.y;
        double ay = y * Math.cos(rx) + z * Math.sin(rx), az2 = -y * Math.sin(rx) + z * Math.cos(rx);
        return turn(v(0, .995, .101).normalize(), v(-x, -az2, -ay).normalize());
    }
    /**
     * The shortest turn from one direction to the other, as the Z, Y, X angles the bone takes. Shortest, so that the hook never flips
     * over while the blade sweeps across.
     */
    private static Vec3 turn(Vec3 from, Vec3 to) {
        Vec3 axis = from.cross(to); double c = from.dot(to), k = 1 / Math.max(1e-4, 1 + c);
        double m00 = c + axis.x * axis.x * k, m10 = axis.x * axis.y * k + axis.z, m20 = axis.x * axis.z * k - axis.y;
        double m21 = axis.y * axis.z * k + axis.x, m22 = c + axis.z * axis.z * k;
        return v(Math.atan2(m21, m22), Math.asin(Math.max(-1, Math.min(1, -m20))), Math.atan2(m10, m00));
    }
    /** Where an arm with this pitch and yaw points, in model space (y down, -z ahead). */
    private static Vec3 armAxis(double rx, double ry) { return v(Math.sin(ry) * Math.sin(rx), Math.cos(rx), Math.cos(ry) * Math.sin(rx)); }
    /** Direction of the closed cane, seen from the free arm, on the tick the blade leaves it: the wood keeps it while the arm moves on. */
    public static Vec3 sheathInArm(float sign) {
        var row = spline(CANE, CANE_DRAWN - .1); double lean = row[5], turn = row[6], az = row[9] + turn, el = row[10] + lean, rx = row[3] - lean, ry = row[4] + turn;
        Vec3 d = v(-Math.cos(el) * Math.sin(az), -Math.sin(el), -Math.cos(el) * Math.cos(az));
        double x = d.x * Math.cos(ry) - d.z * Math.sin(ry), z = d.x * Math.sin(ry) + d.z * Math.cos(ry);
        return v(x * sign, d.y * Math.cos(rx) + z * Math.sin(rx), -d.y * Math.sin(rx) + z * Math.cos(rx));
    }

}
