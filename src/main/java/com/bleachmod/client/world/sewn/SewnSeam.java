package com.bleachmod.client.world.sewn;

import com.bleachmod.common.world.sewn.SewnLayout;

/**
 * The thread that holds the two cloths of the floor together: stitches sewn by hand, slanted, none like the one before, some of them crossed. The cloth
 * under them is painted on the blocks (tools/models/sewn/build_sewn_floor.py), which reads {@link #STITCHES} from this file to pull the hems in at the
 * same places.
 */
public final class SewnSeam extends SewnMesh {
    /** Along sixteen blocks, then again: where its middle is, half of its length across, how far each end leans north or south, half of its thickness. All in blocks. */
    public static final double[][] STITCHES = {
            {0.55, .62, .26, .036}, {1.50, .78, -.20, .042}, {2.62, .55, .34, .034}, {3.30, .70, -.31, .038}, {4.72, .84, .16, .044}, {5.60, .66, .40, .034}, {5.66, .64, -.36, .034},
            {7.02, .58, -.24, .038}, {7.80, .80, .30, .040}, {9.15, .60, -.42, .036}, {10.05, .74, .12, .042}, {10.98, .56, -.28, .034}, {12.40, .72, .38, .038}, {12.46, .76, -.30, .036}, {13.85, .62, -.14, .042}, {14.90, .82, .33, .038}};
    private static final int SEGMENTS = 6;
    public SewnSeam(Sink sink) { super(sink); }

    /** All of them from the south of the room to where the curtain ends it. */
    public void build() { int n = (int) (SewnLayout.ROOM / 16) + 1; for (int k = -n; k < n; k++) for (int i = 0; i < STITCHES.length; i++) { var s = STITCHES[i]; double z = k * 16 + s[0] - .5; if (Math.abs(z) < SewnLayout.ROOM - 1) stitch(z, s[1], s[2], s[3], i > 0 && STITCHES[i][0] - STITCHES[i - 1][0] < .2 ? .03 : 0); } }
    /** A low arch from one hole to the other, with a lit back, two sides and a pale line. */
    private void stitch(double z, double half, double lean, double thick, double over) {
        double long0 = Math.hypot(half, lean), ax = -lean / long0, az = half / long0; double[][] p = null; for (int j = 0; j <= SEGMENTS; j++) {
            double u = -1 + 2.0 * j / SEGMENTS, bow = 1 - u * u, w = thick * (.55 + .45 * Math.sqrt(bow)), y = .004 + (.062 + over) * bow, x = u * half, m = z + u * lean; double[][] q = {{x - ax * w * 1.5, .004, m - az * w * 1.5}, {x - ax * w, y + w * .6, m - az * w}, {x - ax * w * .3, y + w, m - az * w * .3}, {x + ax * w * .3, y + w, m + az * w * .3}, {x + ax * w, y + w * .6, m + az * w}, {x + ax * w * 1.5, .004, m + az * w * 1.5}};
            if (p != null) { int[] tone = {SewnRoom.DARK, mix(SewnRoom.BODY, SewnRoom.DEEP, .25), mix(SewnRoom.BODY, SewnRoom.CORE, .45), mix(SewnRoom.BODY, SewnRoom.DEEP, .45), SewnRoom.DARK}; for (int s = 0; s < 5; s++) quad(p[s], q[s], q[s + 1], p[s + 1], tone[s] | 0xFF000000); } p = q; }
    }
}
