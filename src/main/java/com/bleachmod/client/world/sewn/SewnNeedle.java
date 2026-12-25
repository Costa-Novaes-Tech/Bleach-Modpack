package com.bleachmod.client.world.sewn;

import com.bleachmod.common.world.sewn.SewnScene;

/** The needle: nineteen blocks of steel, square in section like everything here, thin to its point, with a long eye at the top. Its point is at the origin. */
public final class SewnNeedle extends SewnMesh {
    public static final double LENGTH = 19, SUNK = 1.3, EYE = 17.3;
    private static final int LIT = 0xF4F6FF, MIDDLE = 0xC3C9DA, SIDE = 0x8D95B0, BACK = 0x5C6483, CHANNEL = 0x747C9A;
    /** Height, half width across the eye, half depth. */
    private static final double[][] BODY = {{0, .02, .02}, {1.2, .09, .09}, {3.2, .16, .15}, {6, .22, .20}, {10, .27, .23}, {14.2, .30, .23}, {15.4, .40, .22}};
    private static final double[][] LOOP = {{15.4, 0, .40}, {16.2, .20, .52}, {17.0, .27, .58}, {17.8, .27, .57}, {18.4, .18, .46}, {18.75, 0, .32}}, CAP = {{18.75, .32, .20}, {19, .16, .14}};
    public SewnNeedle(Sink sink) { super(sink); }

    public void build() {
        for (int i = 0; i + 1 < BODY.length; i++) box(BODY[i], BODY[i + 1], 0, 0);
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i + 1 < LOOP.length; i++) { double[] a = LOOP[i], b = LOOP[i + 1]; box(new double[]{a[0], (a[2] - a[1]) / 2, .20}, new double[]{b[0], (b[2] - b[1]) / 2, .20}, side * (a[1] + a[2]) / 2, side * (b[1] + b[2]) / 2); }
        box(CAP[0], CAP[1], 0, 0); double[] c = CAP[1]; quad(p(-c[1], c[0], -c[2]), p(c[1], c[0], -c[2]), p(c[1], c[0], c[2]), p(-c[1], c[0], c[2]), 0xFF000000 | LIT);
        // The channel the thread lies in, under the eye.
        quad(p(-.07, 12.6, .235), p(.07, 12.6, .235), p(.10, 15.3, .235), p(-.10, 15.3, .235), 0xFF000000 | CHANNEL);
    }
    private static double[] p(double x, double y, double z) { return new double[]{x, y, z}; }
    private void box(double[] a, double[] b, double xa, double xb) {
        double k = .82 + .18 * SewnScene.clamp(b[0] / 14); // it comes out of the shadow of the floor
        for (int s = -1; s <= 1; s += 2) {
            // The front has a bright edge and a softer side, as polished steel does.
            double cut = -.25; int l = shade(s > 0 ? LIT : SIDE, k), m = shade(s > 0 ? MIDDLE : BACK, k); quad(p(xa - a[1], a[0], s * a[2]), p(xa + a[1] * cut, a[0], s * a[2]), p(xb + b[1] * cut, b[0], s * b[2]), p(xb - b[1], b[0], s * b[2]), l); quad(p(xa + a[1] * cut, a[0], s * a[2]), p(xa + a[1], a[0], s * a[2]), p(xb + b[1], b[0], s * b[2]), p(xb + b[1] * cut, b[0], s * b[2]), m);
            quad(p(xa + s * a[1], a[0], -a[2]), p(xa + s * a[1], a[0], a[2]), p(xb + s * b[1], b[0], b[2]), p(xb + s * b[1], b[0], -b[2]), shade(s < 0 ? MIDDLE : SIDE, k));
        }
    }
}
