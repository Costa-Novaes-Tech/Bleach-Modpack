package com.bleachmod.client.world.sewn;

import static com.bleachmod.common.world.sewn.SewnScene.*;

/**
 * The two cloths of her arrival: tall stage curtains, straight and flat in front, that fall out of the dark, open in the middle and are drawn up again.
 * Their sides are folded straight back and close behind her, so she is not seen before she comes out. Almost black outside; inside, the light she comes
 * from. Counted from the middle of the cloths, the front to +z.
 */
public final class SewnCloth extends SewnMesh {
    public static final double TALL = 10.6, WIDE = 3.3;
    /** Folds along the front, the side and the back of each cloth. */
    private static final int[] FOLDS = {7, 4, 6}; private static final int ROWS = 8;
    /** One fold across: a broad front, in, and out again. */
    private static final double[] ALONG = {0, .54, .74, 1}, DEPTH = {.04, .10, -.14, .04};
    private static final int OUT = 0x0D0A11, OUT_LIT = 0x342A3E, OUT_DARK = 0x040305, IN = 0xB4142F, IN_LIT = 0xF6C2BC, IN_DARK = 0x4E0818, HEM = 0x5E1C2E;
    private final double tall, slit, alpha, time, eyeX, eyeZ, size;
    /** {@code tall}: how far down they have come. {@code slit}: half of the opening at the floor, in blocks. {@code size}: 1, or less where they stand close to the player. {@code eyeX, eyeZ}: who looks, from the middle of the cloths. */
    public SewnCloth(Sink sink, double tall, double slit, double alpha, double time, double size, double eyeX, double eyeZ) { super(sink); this.tall = tall; this.slit = slit; this.alpha = alpha; this.time = time; this.size = size; this.eyeX = eyeX; this.eyeZ = eyeZ; }

    /** Half of the opening at a height, 0 floor to 1 top: only the edges in the middle lean aside. Closed, one cloth lies over the other. */
    public static double open(double slit, double height) { return -.10 * (1 - Math.min(1, slit * 6)) + slit * (1 - .95 * Math.pow(height, .8)); }
    public void build() { if (tall <= .01 || alpha <= .01) return; for (int side = -1; side <= 1; side += 2) for (int wall = 0; wall < 3; wall++) for (int f = 0; f < FOLDS[wall]; f++) for (int part = 0; part < 3; part++) for (int r = 0; r < ROWS; r++) piece(side, wall, f, part, r); }

    private double[] at(int side, int wall, int f, int corner, double v) {
        int fold = corner == 3 ? f + 1 : f; double u = (f + ALONG[corner] + (corner % 3 == 0 && fold > 0 && fold < FOLDS[wall] ? .36 * (dice(fold, 31 + side + wall * 5) - .5) : 0)) / FOLDS[wall], deep = DEPTH[corner], w = WIDE * size, d = CLOTH_DEEP, y = 1 - tall * (1 - v), sway = Math.sin(time * .09 + u * 7 + side) * .05 * (1 - y), low = y + (v <= 0 ? .006 * dice(f * 3 + corner, 7 + side + wall) : 0); double x, z;
        if (wall == 0) { double edge = open(slit, y); x = edge + u * (w - edge); z = d + deep + sway + (side > 0 ? .10 * (1 - u) : 0); } else if (wall == 1) { x = w - .16 + deep; z = d - .20 - 2 * (d - .10) * u; } else { x = w * (1 - u); z = -d - deep; }
        return new double[]{side * x, Math.max(.02, low * TALL * size), z};
    }
    private void piece(int side, int wall, int f, int part, int r) {
        double v0 = r / (double) ROWS, v1 = (r + 1.0) / ROWS; double[] a = at(side, wall, f, part, v0), b = at(side, wall, f, part + 1, v0), c = at(side, wall, f, part + 1, v1), d = at(side, wall, f, part, v1);
        // Outside or inside, by the wall it belongs to and where it is seen from.
        boolean outside = wall == 0 ? eyeZ > CLOTH_DEEP : wall == 1 ? side * eyeX > WIDE * size : eyeZ < -CLOTH_DEEP; double y = a[1] / (TALL * size), top = d[1] / (TALL * size), low = 1 - .45 * y, high = 1 - .45 * top; int c0, c1;
        if (outside) {
            int base = part == 0 ? mix(OUT, OUT_LIT, .12 + .22 * dice(f + wall * 11, side + 2)) : part == 1 ? OUT_DARK : OUT_LIT; double warm = wall == 0 ? Math.exp(-f * .8) * Math.min(1, slit) * .55 * (1 - .8 * y) : 0; c0 = mix(base, 0x7A1A36, warm); c1 = mix(part == 0 ? shade(base, .72) : base, 0x7A1A36, warm);
            if (wall == 0 && f == 0 && part == 0) { c0 = mix(c0, HEM, .35 + .5 * Math.min(1, slit * 1.5)); c1 = mix(c1, HEM, .15); }
        } else { double middle = wall == 2 ? .35 + .65 * (f + 1.0) / FOLDS[2] : .15; int base = mix(IN, IN_LIT, middle * (1 - .75 * y)); c0 = part == 0 ? base : mix(base, IN_DARK, part == 1 ? .5 : .15); c1 = mix(c0, IN_DARK, .15); double there = Math.min(1, slit * 2.2) * clamp((tall - .55) * 2.4); c0 = mix(OUT_DARK, c0, there); c1 = mix(OUT_DARK, c1, there); } // the light is only there while they are open
        quad(a, b, c, d, alpha(shade(c0, low), alpha), alpha(shade(c1, low), alpha), alpha(shade(c1, high), alpha), alpha(shade(c0, high), alpha));
    }
}
