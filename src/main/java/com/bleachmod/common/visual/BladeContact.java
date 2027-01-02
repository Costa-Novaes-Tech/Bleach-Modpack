package com.bleachmod.common.visual;

/**
 * When a drawn blade reaches who it hit (RV-1). A blade is six numbers, guard then tip; the target is a box {minX, minY, minZ, maxX, maxY, maxZ}.
 * No client class here: the tests walk the same arithmetic the player sees.
 */
public final class BladeContact {
    /** In a sweep the blade counts as a little longer than the metal, since the trail runs ahead of it. In a thrust only the metal counts: the tip waits in front of the body before the arm drives it in. */
    public static final double REACH = .25; private static final int STEPS = 24;
    /** Longest wait for a drawn blade, in ticks since the blow was confirmed; and how far into the body the blade is when the picture holds. */
    public static final double WAIT = 3, DEPTH = .15;
    private BladeContact() { }

    /** Ticks from the confirmed blow to the contact when nobody sees the blade; measured per swing in the third person. */
    public static double unseen(String animation) {
        return animation == null ? 1.2 : switch (animation.substring(animation.indexOf(':') + 1)) {
            case "two_handed_slash_vertical_right", "benihime_thrust_2" -> 1; case "one_handed_slash_horizontal_left" -> 1.5; case "benihime_slash" -> 1.3; default -> 1.2; };
    }
    /** When the picture holds: just inside the body, never later than the frame being drawn, and never so far behind it that the blade is seen going back. */
    public static double hold(double contact, double frame) { return Math.max(frame - .5, Math.min(frame, contact + DEPTH)); }
    /** A blow only lands with the blade going towards the target; pulling it back through the box is the wind-up. Asked at the moment it enters: between two slow frames the whole front may already be behind. */
    public static boolean forward(double[] a, double[] b, double wayX, double wayZ) { return (b[3] - a[3]) * wayX + (b[5] - a[5]) * wayZ > 0; }

    /** Blade between two samples. A fast one crosses half a circle from one frame to the next: the tip goes around the guard, not straight through the body. */
    public static void between(double[] a, double[] b, double f, double[] out) {
        for (int i = 0; i < 6; i++) out[i] = a[i] + (b[i] - a[i]) * f;
        double ax = a[3] - a[0], ay = a[4] - a[1], az = a[5] - a[2], bx = b[3] - b[0], by = b[4] - b[1], bz = b[5] - b[2], la = Math.sqrt(ax * ax + ay * ay + az * az), lb = Math.sqrt(bx * bx + by * by + bz * bz); if (la < .05 || lb < .05) return;
        double angle = Math.acos(Math.max(-1, Math.min(1, (ax * bx + ay * by + az * bz) / (la * lb)))), sin = Math.sin(angle); if (angle < .05 || sin < .02) return;
        double from = Math.sin((1 - f) * angle) / sin / la, to = Math.sin(f * angle) / sin / lb, length = la + (lb - la) * f;
        out[3] = out[0] + (ax * from + bx * to) * length; out[4] = out[1] + (ay * from + by * to) * length; out[5] = out[2] + (az * from + bz * to) * length;
    }
    /** Fraction of the way from {@code a} to {@code b} where the blade first enters the box; -1 when it does not, was inside already, or was being pulled back. */
    public static double enters(double[] a, double[] b, double[] box, double reach, double wayX, double wayZ) {
        if (touches(a, box, reach)) return -1; double[] c = new double[6], was = a.clone();
        for (int i = 1; i <= STEPS; i++) { between(a, b, i / (double) STEPS, c); if (touches(c, box, reach)) return forward(was, c, wayX, wayZ) ? (i - .5) / STEPS : -1; System.arraycopy(c, 0, was, 0, 6); }
        return -1;
    }
    /** Horizontal distance from the blade to the middle of the box: Better Combat hits a whole area, and the metal may pass beside who was hit. */
    public static double beside(double[] blade, double[] box) {
        double cx = (box[0] + box[3]) / 2 - blade[0], cz = (box[2] + box[5]) / 2 - blade[2], dx = blade[3] - blade[0], dz = blade[5] - blade[2], f = Math.max(0, Math.min(1.2, (cx * dx + cz * dz) / Math.max(1e-6, dx * dx + dz * dz))); return Math.hypot(cx - dx * f, cz - dz * f);
    }
    /** The closest moment of a whole strike. Feed it every movement; it is {@link #over} once the blade is clearly leaving. */
    public static final class Pass {
        private static final double LEAVING = .12, NEAR = 1.4; private final double[] c = new double[6]; public double best = Double.MAX_VALUE, time; private double last = Double.MAX_VALUE;
        public void move(double[] a, double[] b, double[] box, double from, double to) { for (int i = 1; i <= 8; i++) { between(a, b, i / 8.0, c); last = beside(c, box); if (last < best) { best = last; time = from + (to - from) * i / 8; } } }
        public boolean over() { return best < NEAR && last > best + LEAVING; }
        public boolean near() { return best < NEAR; }
    }
    public static boolean touches(double[] blade, double[] box, double reach) {
        double from = 0, to = 1, dx = blade[3] - blade[0], dy = blade[4] - blade[1], dz = blade[5] - blade[2], length = Math.sqrt(dx * dx + dy * dy + dz * dz); if (length > 1e-6) to += reach / length;
        for (int k = 0; k < 3; k++) {
            double p = blade[k], d = k == 0 ? dx : k == 1 ? dy : dz; if (Math.abs(d) < 1e-9) { if (p < box[k] || p > box[k + 3]) return false; continue; }
            double u = (box[k] - p) / d, v = (box[k + 3] - p) / d; from = Math.max(from, Math.min(u, v)); to = Math.min(to, Math.max(u, v)); if (from > to) return false;
        }
        return true;
    }
}
