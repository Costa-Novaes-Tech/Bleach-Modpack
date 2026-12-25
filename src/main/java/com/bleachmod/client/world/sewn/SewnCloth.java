package com.bleachmod.client.world.sewn;

import static com.bleachmod.common.world.sewn.SewnScene.*;

/**
 * The two cloths of her arrival. They stand around the place she comes out of, meet in front and open from the slit, narrow at the top and wide at the
 * floor, as the curtain of the Bankai does. Black outside; inside, the light she comes from. Counted from the middle of the cloths, the front to +z.
 */
public final class SewnCloth extends SewnMesh {
    private static final int FOLDS = 13, ROWS = 7; public static final double TALL = 6.4, WIDE = 2.5;
    /** One fold across: a broad front, in, and out again. */
    private static final double[] ALONG = {0, .54, .74, 1}, DEEP = {.10, .14, -.16, .10};
    private static final int OUT = 0x221A29, OUT_LIT = 0x453850, OUT_DARK = 0x0B080F, IN = 0xB4142F, IN_LIT = 0xF6C2BC, IN_DARK = 0x5E0A1C, HEM = 0x74273C;
    private final double tall, slit, alpha, time, eyeX, eyeZ;
    /** {@code eyeX, eyeZ}: who looks, from the middle of the cloths, to know which side is seen. */
    public SewnCloth(Sink sink, double tall, double slit, double alpha, double time, double eyeX, double eyeZ) { super(sink); this.tall = tall; this.slit = slit; this.alpha = alpha; this.time = time; this.eyeX = eyeX; this.eyeZ = eyeZ; }

    /** Half of the opening at a height, 0 floor to 1 top, in radians from the front. */
    public static double open(double slit, double height) { return -.05 + 1.09 * slit * (1 - .93 * Math.pow(height, .9)); }
    public void build() { if (tall <= .01 || alpha <= .01) return; for (int side = -1; side <= 1; side += 2) for (int f = 0; f < FOLDS; f++) for (int part = 0; part < 3; part++) for (int r = 0; r < ROWS; r++) piece(side, f, part, r); }

    private double[] at(int side, int f, int corner, double v) {
        double u = (f + ALONG[corner]) / FOLDS, open = open(slit, v), a = open + u * (Math.PI - open), deep = DEEP[corner], ragged = v >= 1 ? .07 * dice(f * 3 + corner, 5 + side) - .03 : 0, sway = Math.sin(time * .11 + u * 9 + side) * .05 * v * (1 - u), r = WIDE * (1.05 - .09 * v + .16 * Math.pow(1 - v, 3)) + deep * (1.2 - .5 * v) + (1 - tall) * .35 * (1 - v) + (side > 0 ? .07 : 0);
        return new double[]{side * Math.sin(a) * r + sway, Math.max(.02, (v + ragged) * TALL * tall), Math.cos(a) * r};
    }
    private void piece(int side, int f, int part, int r) {
        double u0 = (f + ALONG[part]) / FOLDS, v0 = r / (double) ROWS, v1 = (r + 1.0) / ROWS; double[] a = at(side, f, part, v0), b = at(side, f, part + 1, v0), c = at(side, f, part + 1, v1), d = at(side, f, part, v1);
        // Outside or inside, by where it is seen from; folds at the sides still show their outside.
        double mx = (a[0] + c[0]) / 2, mz = (a[2] + c[2]) / 2; boolean outside = (eyeX - mx) * mx + (eyeZ - mz) * mz > -.22 * Math.hypot(eyeX - mx, eyeZ - mz) * Math.hypot(mx, mz); double low = .75 + .35 * v0, high = .75 + .35 * v1; int c0, c1;
        if (outside) { int base = part == 0 ? mix(OUT, OUT_LIT, .3 + .4 * dice(f, side + 2)) : part == 1 ? OUT_DARK : mix(OUT, OUT_LIT, .9); c0 = c1 = base; { double warm = Math.exp(-f * .45) * (.10 + .75 * slit) * (1.1 - .7 * v0); c0 = mix(c0, 0x7A1A36, warm); c1 = mix(c1, 0x7A1A36, warm); } if (f == 0) { double glow = clamp(slit * 2); c0 = mix(c0, HEM, part == 0 ? .35 + .5 * glow : .3); c1 = mix(c1, HEM, .25 * glow); } }
        else { double middle = 1 - Math.abs(u0 - .82) * 2.2; int base = mix(IN, IN_LIT, clamp(middle) * .85); c0 = part == 0 ? base : mix(base, IN_DARK, part == 1 ? .5 : .15); c1 = mix(c0, IN_DARK, .15); }
        quad(a, b, c, d, alpha(shade(c0, low), alpha), alpha(shade(c1, low), alpha), alpha(shade(c1, high), alpha), alpha(shade(c0, high), alpha));
    }
}
