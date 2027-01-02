package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;

/**
 * Body and hands of the four arts of the sealed Hyorinmaru, and of who sends the ice dragon of its Shikai: which they are, how long each one is seen on the body, and the poses on those ticks.
 * No damage, reach or movement lives here. Sheets are written for a right hand, with directions as (right, ahead, up): the arms in the trunk, the blade
 * over the hips. Trunk turn positive to the left, lean forward; legs positive forward, splay outward. The left hand is the mirror image.
 */
public final class FrostChoreography {
    /** Ticks of the draw on which the blade is still inside the scabbard on the back. */
    public static final double SHEATHED_TO = 4.4;
    /** How long a blow held by the frost moves the body. */
    public static final double FLINCH_TICKS = 3;

    /** The thrust that sends the ice dragon: the only one here that belongs to the Shikai. */
    public static final String DRAGON = "ice_dragon";
    /** The chain of the Shikai: taken, swung, thrown, pulled and taken back. */
    public static final String CHAIN = "crescent_chain";

    private FrostChoreography() { }

    public static boolean frost(String kind) { return length(kind) > 0; }
    /** Ticks of the picture only; how long the technique holds its owner stays with the server. 0 for what is not one of them. */
    public static int length(String kind) {
        return switch (kind) { case "front_cut", "wide_cut", "duel_control" -> 18; case "frost_armor", DRAGON -> 19; case CHAIN -> 60; default -> 0; };
    }
    public static boolean sheathed(String kind, double age) { return kind.equals("front_cut") && age < SHEATHED_TO; }
    /** How far the trunk gives to a held blow, in radians; {@code since} is in ticks after it, NaN or negative for none. */
    public static double flinch(double since) { return since >= 0 && since < FLINCH_TICKS ? .14 * Math.exp(-Math.pow((since - .7) / 1.3, 2)) * smooth(FLINCH_TICKS - since) : 0; }

    static double clamp(double t) { return Math.max(0, Math.min(1, t)); }
    static double smooth(double t) { t = clamp(t); return t * t * (3 - 2 * t); }
    static double phase(double t, double a, double b) { return clamp((t - a) / (b - a)); }

    /** How one row is reached from the one before. */
    static final int SOFT = 0, IN = 1, OUT = 2, LINEAR = 3;

    /** Between rows, each with its own way in; holds the ends. */
    static double[] keys(double[][] rows, double t) {
        if (t <= rows[0][0]) return rows[0].clone();
        for (int i = 1; i < rows.length; i++) {
            var a = rows[i - 1]; var b = rows[i];
            if (t >= b[0]) continue;
            double k = (t - a[0]) / (b[0] - a[0]);
            k = b[1] == IN ? k * k * k : b[1] == OUT ? 1 - (1 - k) * (1 - k) * (1 - k) : b[1] == LINEAR ? k : smooth(k);
            var out = new double[a.length]; out[0] = t;
            for (int c = 2; c < a.length; c++) out[c] = a[c] + (b[c] - a[c]) * k;
            return out;
        }
        return rows[rows.length - 1].clone();
    }

    // ---- third person ----

    // tick, ease | sword arm | free arm | blade | trunk turn, lean | sword leg, splay | free leg, splay | head down | hips down
    static double[] row(double tick, int ease, double[] arm, double[] free, double[] blade, double turn, double lean, double legSword, double splaySword, double legFree, double splayFree, double head, double down) {
        return new double[]{tick, ease, arm[0], arm[1], arm[2], free[0], free[1], free[2], blade[0], blade[1], blade[2], turn, lean, legSword, splaySword, legFree, splayFree, head, down};
    }
    static double[] v(double r, double f, double u) { return new double[]{r, f, u}; }
    private static final double[] ARM = v(.30, .34, -.89), FREE = v(-.16, .10, -1), BLADE = v(-.10, .86, -.36);
    private static double[] rest(double tick) { return row(tick, SOFT, ARM, FREE, BLADE, -.10, .05, -.22, .05, .20, .05, 0, .02); }

    private static final double[][] DRAW = {
        rest(0),
        row(1.9, OUT, v(.22, -.46, .86), v(-.62, .52, -.60), v(-.60, -.12, -.79), -.36, .20, -.55, .16, .52, .14, 0, .15),
        row(4.4, SOFT, v(.22, -.46, .86), v(-.62, .52, -.60), v(-.60, -.12, -.79), -.50, .26, -.55, .16, .52, .14, 0, .18),
        row(6.3, IN, v(.22, -.46, .86), v(-.86, -.40, -.30), v(-.60, -.12, -.79), .34, .42, -.86, .10, .62, .12, 0, .27),
        row(12.5, SOFT, v(.22, -.46, .86), v(-.86, -.40, -.30), v(-.60, -.12, -.79), .34, .38, -.86, .10, .62, .12, 0, .27),
        rest(18)};

    /** A direction on the upright circle that goes over the shoulder, {@code side} to the right of it. */
    private static double[] arc(double angle, double side) { return v(side, Math.cos(angle), Math.sin(angle)); }
    private static void put(double[] row, int at, double[] way) { System.arraycopy(way, 0, row, at, 3); }

    /** The draw: from behind the head, over the shoulder, down to the ground in front. */
    private static double[] drawn(double t) {
        var now = keys(DRAW, t);
        if (t >= SHEATHED_TO && t < 12.5) {
            double k = phase(t, SHEATHED_TO, 6.3); k = k * k * (2.2 - 1.2 * k);
            double settle = 5 * smooth(phase(t, 6.3, 7.2)), blade = Math.toRadians(244 - 270 * k - settle), arm = Math.toRadians(118 - 146 * k - settle);
            put(now, 2, arc(arm, .22 - .42 * k)); put(now, 8, arc(blade, -.45 * (1 - k) * (1 - k) - .10 * k));
        } else if (t >= 12.5) {
            double z = smooth(phase(t, 12.5, 18)), e = Math.toRadians(-31);
            double[] arm = arc(e, -.20), blade = arc(e, -.10);
            for (int c = 0; c < 3; c++) { now[2 + c] = arm[c] + (ARM[c] - arm[c]) * z; now[8 + c] = blade[c] + (BLADE[c] - blade[c]) * z; }
        }
        return now;
    }

    /** Degrees of the wide cut: from the left, where it winds up, to the right. */
    private static double sweep(double t) { return 82 - 172 * smooth(phase(t, 3.9, 6.7)); }
    private static final double[][] WIDE_WIND = {
        rest(0),
        row(2.9, OUT, v(-.66, .52, -.54), v(-.02, .42, -.90), v(-.56, -.80, -.22), .62, .24, .50, .12, -.42, .14, 0, .19),
        row(3.9, SOFT, v(-.66, .52, -.54), v(-.02, .42, -.90), v(-.56, -.80, -.22), .74, .27, .50, .12, -.42, .14, 0, .21)};

    private static double[] sweeping(double t) {
        double a = sweep(t), turn = .74 - 1.36 * smooth(phase(t, 4.0, 7.6)), w = Math.toRadians(a) - turn, k = smooth(phase(t, 4.8, 7.0)), legs = smooth(phase(t, 3.9, 6.5));
        double blade = Math.toRadians(a - 16 * Math.sin(Math.PI * phase(t, 3.9, 7.4)) + 6);
        return row(t, SOFT, v(-Math.sin(w), Math.cos(w), -.34 + .28 * k), v(-.02 - .76 * k, .42 - .72 * k, -.90 + .35 * k), v(-Math.sin(blade), Math.cos(blade), -.22 + .34 * k),
                turn, .27 - .06 * k, .50 - 1.14 * legs, .12 + .02 * legs, -.42 + 1.08 * legs, .14 - .04 * legs, 0, .21 - .02 * k);
    }

    private static final double[][] COAT;
    static {
        double[] arm = v(1, .10, -.10), free = v(-.34, .06, -.94), blade = v(.98, .10, .10);
        COAT = new double[][]{rest(0),
            row(2.6, OUT, arm, free, blade, -.08, .10, -.16, .16, .16, .16, .40, .05),
            row(10, SOFT, arm, free, blade, -.08, .10, -.16, .16, .16, .16, .34, .05),
            row(13, SOFT, arm, free, blade, -.08, .10, -.16, .16, .16, .16, 0, .05),
            rest(19)};
    }

    private static final double[][] SHOVE = {
        rest(0),
        row(3.2, OUT, v(.14, .60, -.60), v(.30, .80, .16), v(-.86, .12, .50), -.20, -.04, -.46, .12, .40, .12, 0, .14),
        row(4.6, SOFT, v(.14, .60, -.60), v(.30, .80, .16), v(-.86, .12, .50), -.26, -.10, -.46, .12, .40, .12, 0, .16),
        row(6, IN, v(-.08, .97, -.16), v(.26, .96, .22), v(-.86, .16, .48), .16, .36, -.92, .10, .66, .10, 0, .25),
        row(11.5, SOFT, v(-.08, .97, -.16), v(.26, .96, .22), v(-.86, .16, .48), .16, .32, -.92, .10, .66, .10, 0, .25),
        rest(18)};

    // The thrust: he throws his weight ahead at once, holds it while the body leaves along the blade, and trembles less and less.
    private static final double[][] SEND;
    static {
        double[] arm = v(.50, .86, .03), blade = v(-.10, .99, .05);
        SEND = new double[][]{rest(0),
            row(.8, OUT, arm, v(-.66, -.62, -.42), blade, .55, .27, -.70, .10, .80, .10, 0, .24),
            row(3.2, SOFT, arm, v(-.80, -.52, -.28), blade, .55, .34, -.70, .10, .80, .10, 0, .27),
            row(9.5, SOFT, arm, v(-.80, -.52, -.28), blade, .55, .31, -.70, .10, .80, .10, 0, .27),
            row(12, SOFT, arm, v(-.80, -.52, -.28), v(-.06, .97, .22), .55, .26, -.70, .10, .80, .10, 0, .27),
            rest(18.5)};
    }
    private static double shake(double t, double speed) { return t > 0 && t < 9 ? Math.sin(t * speed) * Math.exp(-t / 5) : 0; }
    private static double[] sending(double t) { var now = keys(SEND, t); now[12] += .018 * shake(t, 5.1); return now; }

    // The chain (ep. 104, 90.7 to 92.3 s; ep. 132, 7.3 to 8.6 s): the free hand holds it up before his chest, goes over his head with it and lets it go with his whole weight; then he stands wide and low, and pulls with that arm.
    private static final double LOOSE = CrescentPath.LOOSE;
    private static final double[][] CAST;
    static {
        double[] arm = v(.52, -.42, -.66), blade = v(.52, -.46, -.62);
        CAST = new double[][]{rest(0),
            row(1.7, OUT, v(.48, -.10, -.80), v(-.16, .80, -.10), v(.40, .10, -.80), -.22, .04, -.34, .12, .36, .12, .10, .07),
            row(3.5, SOFT, arm, v(-.34, -.16, .96), blade, -.52, -.08, -.56, .14, .34, .14, 0, .12),
            row(5.2, IN, arm, v(.06, .98, .14), blade, .46, .26, -.74, .14, .78, .12, 0, .24),
            row(7.4, OUT, arm, v(.10, .97, -.18), blade, .40, .22, -.74, .16, .80, .14, 0, .25),
            row(11, SOFT, arm, v(-.16, .88, -.34), blade, .02, -.04, -.68, .24, .82, .20, 0, .27),
            row(LOOSE, SOFT, arm, v(-.16, .88, -.34), blade, .02, -.06, -.68, .24, .82, .20, 0, .27),
            row(LOOSE + 3, SOFT, v(.46, -.10, -.80), v(-.30, .84, .10), v(.40, .20, -.72), .06, .02, -.46, .14, .52, .14, 0, .13),
            row(LOOSE + 10, SOFT, v(.40, .16, -.86), v(-.22, .84, -.14), v(.14, .60, -.60), -.02, .06, -.30, .08, .30, .08, .06, .06),
            rest(60)};
    }
    /** {@code tug}: how hard he pulls: the arm comes back and the trunk goes with it. */
    private static double[] casting(double t, double tug) { var now = keys(CAST, t); double[] back = v(-.62, .18, -.52); for (int i = 0; i < 3; i++) now[5 + i] += (back[i] - now[5 + i]) * .85 * tug; now[11] += .34 * tug; now[12] -= .14 * tug; now[13] -= .10 * tug; now[18] += .05 * tug; return now; }
    /** His body while he throws and pulls. */
    public static Stance chain(double age, double tug, float sign) { return !(age > 0) || age >= length(CHAIN) ? stance(CHAIN, -1, sign) : stance(casting(age, tug), age, length(CHAIN), sign); }
    /** The rotation of the free arm alone, along (right, ahead, up) of his body for who holds the sword in the right hand. */
    public static Vec3 reach(double right, double ahead, double up, float sign) { return mirror(limb(right, ahead, up), sign); }

    private static double[] sheet(String kind, double t) {
        return switch (kind) {
            case DRAGON -> sending(t);
            case CHAIN -> casting(t, 0);
            case "front_cut" -> drawn(t);
            case "wide_cut" -> t < 3.9 ? keys(WIDE_WIND, t) : t > 12 ? keys(new double[][]{sweeping(12), rest(18)}, t) : sweeping(t);
            case "frost_armor" -> keys(COAT, t);
            default -> keys(SHOVE, t);
        };
    }

    /** The whole body in model space, ready to be set on the bones. {@code down} is how far the hips drop, in blocks. */
    public record Stance(Vec3 arm, Vec3 free, Vec3 body, Vec3 item, double legSword, double legFree, double splaySword, double splayFree, double head, double down, float weight) { }

    /**
     * Legs stay on the ground whatever the trunk does: the whole player leans and turns, and they take it back.
     */
    public static Stance stance(String kind, double age, float sign) {
        int duration = length(kind);
        if (!(age > 0) || age >= duration) return new Stance(Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, 0, 0, 0, 0, 0, 0, 0);
        return stance(sheet(kind, age), age, duration, sign);
    }
    /** One row of a sheet as a body, for every sealed sword that writes its sheets this way; it comes in and goes out softly. */
    static Stance stance(double[] now, double age, int duration, float sign) {
        double turn = now[11], lean = now[12];
        Vec3 arm = limb(now[2], now[3], now[4]), free = limb(now[5], now[6], now[7]);
        var blade = new Vec3(now[8], now[9], now[10]).normalize();
        float w = (float) (smooth(age / 1.25) * smooth((duration - age) / 2));
        // How far the feet would lift with the legs apart, and how deep the sheet wants to be: halfway keeps them in the ground.
        double reach = .72 * (1 - Math.cos(Math.max(Math.abs(now[13]), Math.abs(now[15])))), down = .35 * reach + .65 * now[18];
        return new Stance(mirror(arm, sign), mirror(free, sign), mirror(new Vec3(-lean, turn, 0), sign), mirror(item(blade, arm.x, arm.y, turn, lean), sign),
                -now[13] - lean, -now[15] - lean, now[14] * sign, -now[16] * sign, now[17], down, w);
    }
    static Vec3 mirror(Vec3 p, float sign) { return p.multiply(1, sign, sign); }
    /** The rotation that points an arm of the model along (right, ahead, up), always lifting it forward and over. */
    static Vec3 limb(double r, double f, double u) {
        double length = Math.sqrt(r * r + f * f + u * u);
        return new Vec3(-Math.acos(Math.max(-1, Math.min(1, -u / length))), Math.atan2(r, f), 0);
    }

    /** The item bone that points the blade along (right, ahead, up) of the hips; see the same work in BenihimeChoreography. */
    static Vec3 item(Vec3 blade, double rx, double ry, double turn, double lean) {
        double az = Math.atan2(blade.x, blade.y) + turn, el = Math.asin(Math.max(-1, Math.min(1, blade.z))) + lean;
        var wanted = new Vec3(-Math.cos(el) * Math.sin(az), -Math.sin(el), -Math.cos(el) * Math.cos(az));
        double x = wanted.x * Math.cos(ry) - wanted.z * Math.sin(ry), z = wanted.x * Math.sin(ry) + wanted.z * Math.cos(ry), y = wanted.y;
        double ay = y * Math.cos(rx) + z * Math.sin(rx), az2 = -y * Math.sin(rx) + z * Math.cos(rx);
        return BenihimeChoreography.turn(new Vec3(0, .995, .101).normalize(), new Vec3(-x, -az2, -ay).normalize());
    }

    // ---- first person: view space in blocks (x right, y up, z towards the eye) ----

    // tick, ease | grip x, y, z | blade x, y, z. A row of NaN is the hand at rest.
    private static final double N = Double.NaN;
    static double[] hand(double tick, int ease, double right, double ahead, double up, double r, double f, double u) { return new double[]{tick, ease, right, over(ahead, up), -ahead, r, u, -f}; }
    /** A hand of these arts never sinks behind the bar at the foot of the screen, which is the lower the further away. */
    static double over(double ahead, double up) { return Math.max(up, -.38 * ahead); }
    static double[] idle(double tick) { return new double[]{tick, SOFT, N, N, N, N, N, N}; }
    /** Where the sword waits while the frost is on: higher than the resting hand of the game, so that the sleeve is seen above the bar. */
    public static double[] held() { var out = new double[6]; System.arraycopy(hand(0, SOFT, .60, .80, -.40, -.26, .52, .81), 2, out, 0, 6); return out; }

    private static final double[][] DRAW_HAND = {
        idle(0), hand(1.9, OUT, .68, .74, .16, -.30, -.55, -.62), hand(4.4, SOFT, .69, .72, .21, -.30, -.55, -.62), hand(5.1, IN, .46, .70, .30, -.05, .30, .95),
        hand(5.65, LINEAR, .32, .82, 0, -.08, .85, .50), hand(6.3, LINEAR, .26, .84, -.35, -.16, .90, -.10), hand(7, SOFT, .25, .84, -.38, -.18, .90, -.14),
        hand(12.5, SOFT, .26, .84, -.37, -.18, .90, -.14), idle(18)};
    private static final double[][] WIDE_HAND = {
        idle(0), hand(2.9, OUT, -.02, .66, -.40, -.86, .10, .16), hand(3.9, SOFT, -.08, .64, -.40, -.92, -.06, .14)};
    private static double[] wideHand(double t) {
        double a = sweep(t), blade = Math.toRadians(a + 34 * Math.cos(Math.PI * phase(t, 3.9, 8.0)));
        // Once the sweep is over the point tips up and ahead: pointing straight out it would leave the view and only the grip would be seen.
        double k = smooth(phase(t, 6.2, 8.4)), ahead = .44 + .38 * Math.cos(Math.toRadians(a * .8)), x = .20 - .36 * Math.sin(Math.toRadians(a * .72)), r = -Math.sin(blade), f = Math.cos(blade);
        return hand(t, SOFT, x + (.52 - x) * k, ahead + (.80 - ahead) * k, -.36 + .07 * smooth(phase(t, 5, 7)), r + (.55 - r) * k, f + (.66 - f) * k, .14 + .36 * k);
    }
    private static final double[][] COAT_HAND = {
        idle(0), hand(2.6, OUT, .48, .78, -.33, .70, .46, .50), hand(11, SOFT, .48, .78, -.32, .70, .46, .50), hand(18, SOFT, .60, .80, -.40, -.26, .52, .81)};
    private static final double[][] SHOVE_HAND = {
        idle(0), hand(3.2, OUT, .46, .74, -.40, -.95, .06, .32), hand(4.6, SOFT, .47, .69, -.41, -.95, .06, .32), hand(6, IN, .40, .86, -.34, -.95, .06, .30),
        hand(11.5, SOFT, .41, .84, -.35, -.95, .06, .30), idle(18)};
    // The other hand of the shove, behind the steel: it comes from under the view and goes back there. tick, ease | x, y, z
    private static double[] other(double tick, int ease, double right, double ahead, double up) { return new double[]{tick, ease, right, up, -ahead}; }
    private static final double[][] SHOVE_OTHER = {
        other(0, SOFT, -.45, .50, -1.1), other(3.2, OUT, -.22, .66, -.24), other(4.6, SOFT, -.20, .61, -.23), other(6, IN, -.24, .92, -.30),
        other(11.5, SOFT, -.23, .90, -.33), other(14, SOFT, -.45, .50, -.9), other(18, SOFT, -.45, .50, -1.1)};

    private static final double[][] SEND_HAND = {
        idle(0), hand(.9, OUT, .27, .86, -.43, -.20, .97, .10), hand(3, SOFT, .29, .78, -.44, -.20, .97, .10), hand(9.5, SOFT, .28, .82, -.43, -.20, .97, .10),
        hand(12, SOFT, .29, .80, -.42, -.22, .94, .26), idle(18.5)};
    private static double[] sendingHand(double t, double[] rest) { var now = filled(SEND_HAND, t, rest); double k = .012 * shake(t, 5.3); now[2] += k; now[3] += k; return now; }

    private static final double[][] CAST_HAND = {
        idle(0), hand(1.7, OUT, .62, .78, -.42, .22, .74, .46), hand(3.5, SOFT, .68, .70, -.40, .46, .60, .50), hand(5.2, IN, .66, .74, -.44, .50, .58, .46),
        hand(LOOSE, SOFT, .64, .76, -.42, .40, .66, .48), idle(56)};
    private static final double[][] CAST_OTHER = {
        other(0, SOFT, -.45, .50, -1.1), other(1.7, OUT, -.36, 1.0, -.36), other(3.5, SOFT, -.62, .86, .20), other(5.2, IN, -.20, .94, 0), other(7.2, OUT, -.22, .92, -.26), other(11, SOFT, -.34, .86, -.33),
        other(LOOSE, SOFT, -.34, .86, -.33), other(LOOSE + 3, SOFT, -.34, .84, -.22), other(LOOSE + 9, SOFT, -.32, .76, -.30), other(LOOSE + 12.5, SOFT, -.45, .50, -1.1)};
    /** His free hand with the chain in it, through his own eyes. */
    public static double[] chainHand(double age, double tug) { var now = keys(CAST_OTHER, age); return new double[]{now[2] - .05 * tug, now[3] - .05 * tug, now[4] + .17 * tug}; }

    static double[] filled(double[][] rows, double t, double[] rest) {
        var full = new double[rows.length][];
        for (int i = 0; i < rows.length; i++) {
            full[i] = rows[i].clone();
            if (Double.isNaN(full[i][2])) System.arraycopy(rest, 0, full[i], 2, 6);
        }
        return keys(full, t);
    }

    /** Grip and blade direction of the sword hand, right handed; {@code rest} is where the hand waits, in the same six numbers. */
    public static double[] firstPerson(String kind, double age, double[] rest) {
        double[] now = switch (kind) {
            case DRAGON -> sendingHand(age, rest);
            case CHAIN -> filled(CAST_HAND, age, rest);
            case "front_cut" -> filled(DRAW_HAND, age, rest);
            case "wide_cut" -> age < 3.9 ? filled(WIDE_HAND, age, rest) : age > 12 ? filled(new double[][]{wideHand(12), idle(18)}, age, rest) : wideHand(age);
            case "frost_armor" -> filled(COAT_HAND, age, rest);
            default -> filled(SHOVE_HAND, age, rest);
        };
        var out = new double[6]; System.arraycopy(now, 2, out, 0, 6); return out;
    }
    /** Where the free hand is, right handed, or null when this art does not use it. */
    public static double[] otherHand(String kind, double age) {
        if (kind.equals(CHAIN)) return age < .3 || age > LOOSE + 12.5 ? null : chainHand(age, 0);
        if (!kind.equals("duel_control") || !(age > 1) || age >= 15) return null;
        var now = keys(SHOVE_OTHER, age); return new double[]{now[2], now[3], now[4]};
    }
}
