package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;

/**
 * Body and hands of the four sword arts of the sealed Senbonzakura: poses only, on the ticks of the rule. No damage, reach or movement lives here.
 * Sheets are written for a right hand, as in the ficha: arm x (negative lifts forward), arm yaw and trunk turn positive to the left of who attacks,
 * blade as (right, ahead, up). The left hand is the mirror image.
 */
public final class SteelChoreography {
    /** Ticks of the Senka on which the sword rests in the scabbard: the hand shows nothing and the waist shows the hilt. */
    public static final double SHEATHED_FROM = 14, SHEATHED_TO = 42;
    /** The body stands with its back to who was crossed until this tick, and has turned round by the other. */
    public static final double BACK_UNTIL = 39, BACK_GONE = 44;
    /** From this tick of the Senka the server lets its owner strike again. */
    public static final double SENKA_FREE = 38;
    /** How long the held blow moves the standing blade. */
    public static final double TOUCH_TICKS = 3;

    private SteelChoreography() { }

    public static boolean steel(String kind) { return kind.equals("single_cut") || kind.equals("senka") || kind.equals("tendon_cut") || kind.equals("still_blade"); }
    public static boolean sheathed(String kind, double age) { return kind.equals("senka") && age >= SHEATHED_FROM && age < SHEATHED_TO; }
    /** How much of the turn of the back is left, 0 to 1. */
    public static double back(double age) { return age < SHEATHED_FROM || age >= BACK_GONE ? 0 : 1 - smooth((age - BACK_UNTIL) / (BACK_GONE - BACK_UNTIL)); }
    /** 0 at rest, 1 at the deepest of the recoil; {@code since} is in ticks after the blow was held. */
    public static double recoil(double since) { return since < 0 || since >= TOUCH_TICKS ? 0 : since < .8 ? smooth(since / .8) : 1 - smooth((since - .8) / (TOUCH_TICKS - .8)); }

    private static double clamp(double t) { return Math.max(0, Math.min(1, t)); }
    private static double smooth(double t) { t = clamp(t); return t * t * (3 - 2 * t); }
    private static double phase(double t, double a, double b) { return clamp((t - a) / (b - a)); }

    /** How one row is reached from the one before. */
    private static final int SOFT = 0, IN = 1, OUT = 2, LINEAR = 3;

    // ---- third person ----

    // tick, ease | sword arm x, yaw | blade right, ahead, up | trunk turn, lean | free arm x, yaw | sword leg, free leg (positive is back)
    private static final double[] REST = {0, SOFT, -.35, -.20, .10, .72, -.68, 0, 0, -.06, .15, 0, 0};

    private static double[] row(double tick, int ease, double armX, double armY, double r, double f, double u, double turn, double lean, double freeX, double freeY, double legSword, double legFree) {
        return new double[]{tick, ease, armX, armY, r, f, u, turn, lean, freeX, freeY, legSword, legFree};
    }
    private static double[] rest(double tick) { var out = REST.clone(); out[0] = tick; return out; }

    /** Between rows, each with its own way in; holds the ends. */
    private static double[] keys(double[][] rows, double t) {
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

    /** The one flat cut: the blade runs from seventy degrees on the sword side to seventy on the other between ticks 8 and 14, and settles a little further. */
    private static double[] sweeping(double t) {
        double a = -70 + 140 * phase(t, 8, 14) + 16 * smooth(phase(t, 13, 17)), turn = -.42 + 1.02 * smooth(phase(t, 8, 15)), open = smooth(phase(t, 9, 14));
        double blade = Math.toRadians(a - 14 * (1 - phase(t, 10, 16))); // the point trails the wrist
        return row(t, SOFT, -1.51, Math.toRadians(a) - turn, -Math.sin(blade), Math.cos(blade), -.05, turn, .07, -.24 - .58 * open, 1.14 + .98 * open, .50, -.52);
    }
    private static final double[][] CUT_WIND = {
        rest(0),
        row(3.6, SOFT, -1.06, -2.01, .55, -.80, -.26, -.50, .05, -.24, 1.14, .42, -.46),
        row(6.6, SOFT, -1.06, -2.01, .55, -.80, -.26, -.56, .05, -.24, 1.14, .42, -.46),
        sweeping(8)};
    static { CUT_WIND[3][1] = IN; }
    private static final double[][] CUT_HOME = {sweeping(21), rest(28)};
    private static final double[][] SENKA = {
        rest(0),
        row(4, SOFT, -.73, -2.25, .18, .93, -.30, -.34, .10, -.32, .90, .24, -.28),
        row(11, SOFT, -.73, -2.25, .18, .93, -.30, -.38, .14, -.32, .90, .24, -.28),
        row(12.4, IN, -.64, -.95, .18, .93, -.30, -.05, .34, -.32, .90, .45, -.50),
        row(14, SOFT, -.14, -.20, .10, .85, -.50, 0, -.02, -.14, .20, .05, -.05), // gone: what is left is the sword in the scabbard
        row(39, SOFT, -.14, -.20, .10, .85, -.50, 0, -.02, -.14, .20, .05, -.05),
        row(42, SOFT, -.80, .69, -.55, .80, -.20, .05, 0, -.14, .20, .05, -.05),
        row(45, SOFT, -.93, .59, -.55, .80, .10, .05, 0, -.10, .18, .03, -.03),
        rest(52)};
    private static final double[][] TENDON = {
        rest(0),
        row(4.6, SOFT, -2.46, -1.73, .62, -.55, .56, -.55, -.06, -.40, .94, .30, -.34),
        row(6.4, SOFT, -2.46, -1.73, .70, -.60, .40, -.55, -.06, -.40, .94, .30, -.34),
        row(9, IN, -1.41, .10, -.10, .84, -.54, .30, .20, -1.09, 2.06, -.62, .70),
        row(10, SOFT, -1.32, .18, -.22, .80, -.58, .30, .20, -1.09, 2.06, -.62, .70),
        row(17, SOFT, -1.34, .16, -.22, .79, -.57, .30, .20, -1.09, 2.06, -.62, .70),
        rest(27)};
    private static final double[][] STILL = {
        rest(0),
        row(2.4, OUT, -1.37, .68, .03, .08, 1.0, .10, -.02, -.14, 2.30, .07, -.07),
        row(58, SOFT, -1.37, .68, .03, .08, 1.0, .10, -.02, -.14, 2.30, .07, -.07),
        rest(65)};

    private static double[] sheet(String kind, double t) {
        return switch (kind) {
            case "single_cut" -> t < 8 ? keys(CUT_WIND, t) : t > 21 ? keys(CUT_HOME, t) : sweeping(t);
            case "senka" -> keys(SENKA, t);
            case "tendon_cut" -> keys(TENDON, t);
            default -> keys(STILL, t);
        };
    }

    /**
     * The whole body, in the same form as the sealed arts of the Benihime. {@code since} is the ticks after a held blow, negative for none.
     * Legs stay on the ground whatever the trunk does: the whole player leans and turns, and they take it back.
     */
    public static BenihimeChoreography.Stance stance(String kind, double age, int duration, float sign, double since) {
        if (!(age > 0) || duration < 1 || age >= duration) return new BenihimeChoreography.Stance(Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, 0, 0, Vec3.ZERO, 0, 0);
        var now = sheet(kind, age);
        double armX = now[2], armY = now[3], turn = now[7], lean = now[8];
        var blade = new Vec3(now[4], now[5], now[6]).normalize();
        double j = kind.equals("still_blade") ? recoil(since) : 0;
        if (j > 0) { blade = blade.lerp(new Vec3(.20, -.20, .96), j).normalize(); armX += .28 * j; lean -= .05 * j; }
        float w = (float) (smooth(age / 1.25) * smooth((duration - age) / 2));
        // Model space: arm yaw positive is to the right, the other way round from the sheet.
        return new BenihimeChoreography.Stance(mirror(new Vec3(armX, -armY, 0), sign), mirror(new Vec3(now[9], -now[10], -.08), sign),
                mirror(new Vec3(-lean, turn, 0), sign), now[11] - lean, now[12] - lean, mirror(item(blade, armX, -armY, turn, lean), sign), 0, w);
    }
    /** Turn of the legs that takes back the turn of the whole body. */
    public static double legTurn(BenihimeChoreography.Stance s) { return s.body().y; }
    private static Vec3 mirror(Vec3 p, float sign) { return p.multiply(1, sign, sign); }

    /** The item bone that points the blade along (right, ahead, up) of the hips; see the same work in BenihimeChoreography. */
    private static Vec3 item(Vec3 blade, double rx, double ry, double turn, double lean) {
        double az = Math.atan2(blade.x, blade.y) + turn, el = Math.asin(Math.max(-1, Math.min(1, blade.z))) + lean;
        var wanted = new Vec3(-Math.cos(el) * Math.sin(az), -Math.sin(el), -Math.cos(el) * Math.cos(az));
        double x = wanted.x * Math.cos(ry) - wanted.z * Math.sin(ry), z = wanted.x * Math.sin(ry) + wanted.z * Math.cos(ry), y = wanted.y;
        double ay = y * Math.cos(rx) + z * Math.sin(rx), az2 = -y * Math.sin(rx) + z * Math.cos(rx);
        return BenihimeChoreography.turn(new Vec3(0, .995, .101).normalize(), new Vec3(-x, -az2, -ay).normalize());
    }

    // ---- first person: view space in blocks (x right, y up, z towards the eye) ----

    // tick, ease | grip x, y, z | blade x, y, z. A row of NaN is the hand at rest.
    private static final double N = Double.NaN;
    private static double[] hand(double tick, int ease, double right, double ahead, double up, double r, double f, double u) { return new double[]{tick, ease, right, up, -ahead, r, u, -f}; }
    private static double[] idle(double tick) { return new double[]{tick, SOFT, N, N, N, N, N, N}; }

    /** Across at chest height, under the aim: from the right edge to the left corner between ticks 8 and 14, and there it stays until tick 21. */
    private static final double[][] CUT_HAND = {
        idle(0), hand(3.6, SOFT, .72, .66, -.44, .60, .62, .20), hand(8, IN, .66, .80, -.27, .80, .58, .14), hand(9.5, LINEAR, .46, .84, -.22, .20, .97, .07),
        hand(11, LINEAR, .20, .84, -.20, -.92, .39, .05), hand(12.5, LINEAR, -.14, .82, -.21, -.97, .22, .08), hand(14, OUT, -.48, .76, -.25, -.62, .55, .55),
        hand(21, SOFT, -.48, .76, -.25, -.62, .55, .55), hand(24, SOFT, .10, .62, -.54, -.15, .95, -.25), idle(27)}; // home under the view, not across it
    private static final double[][] SENKA_HAND = {
        idle(0), hand(4, SOFT, .62, .60, -.54, -.10, .86, .16), hand(11, SOFT, .60, .58, -.55, -.10, .86, .16), hand(12.4, IN, .34, .86, -.40, -.22, .97, .10),
        hand(14, SOFT, .34, .86, -.40, -.22, .97, .10), hand(42, SOFT, -.42, .50, -.62, .50, .80, .20), hand(45, OUT, .10, .80, -.42, -.30, .90, .40), idle(50)};
    private static final double[][] TENDON_HAND = {
        idle(0), hand(4.6, SOFT, .56, .80, -.10, .16, .22, .95), hand(6.4, SOFT, .60, .78, -.06, .30, .10, .93), hand(9, IN, .28, .85, -.20, -.34, .80, -.50),
        hand(10, SOFT, .25, .85, -.22, -.52, .66, -.55), hand(17, SOFT, .25, .85, -.22, -.52, .66, -.55), hand(21.5, SOFT, .40, .66, -.62, -.40, .84, .08), idle(26)};
    private static final double[][] STILL_HAND = {idle(0), hand(2.4, OUT, .30, .74, -.46, -.03, .12, 1), hand(58, SOFT, .30, .74, -.46, -.03, .12, 1), idle(65)};

    /** Grip and blade direction of the sword hand, right handed; {@code rest} is where the game holds it, in the same six numbers. */
    public static double[] firstPerson(String kind, double age, double since, double[] rest) {
        double[][] rows = switch (kind) {
            case "single_cut" -> CUT_HAND;
            case "senka" -> SENKA_HAND;
            case "tendon_cut" -> TENDON_HAND;
            default -> STILL_HAND;
        };
        var full = new double[rows.length][];
        for (int i = 0; i < rows.length; i++) {
            full[i] = rows[i].clone();
            if (Double.isNaN(full[i][2])) System.arraycopy(rest, 0, full[i], 2, 6);
        }
        var now = keys(full, age);
        double j = kind.equals("still_blade") ? recoil(since) : 0;
        now[4] += .09 * j; now[5] += .11 * j; now[7] += .18 * j;
        var out = new double[6]; System.arraycopy(now, 2, out, 0, 6); return out;
    }
}
