package com.bleachmod.client.world;

/** The outline of the great blade, on the left of the avenue: +x is towards whoever walks there. */
public final class MirrorBladeRegression {
    private MirrorBladeRegression() { }

    public static void blade() {
        double last = Double.MAX_VALUE;
        for (double h = 0; h <= MirrorBlade.HIGH; h += .25) {
            double wide = MirrorBlade.back(h) - MirrorBlade.edge(h);
            check(wide >= 0 && wide <= last + 1e-6, "it only narrows upwards");
            check(h > MirrorBlade.POINT || Math.abs(wide - MirrorBlade.WIDE) < 1e-6, "the body keeps its width");
            last = wide;
        }
        check(last < 1e-6, "it ends in a point and not in a flat top");
        check(MirrorBlade.back(MirrorBlade.HIGH) - MirrorBlade.back(0) > .5, "the point leans over the avenue");
        check(MirrorBlade.HIGH / MirrorBlade.WIDE > 7, "slender, not a post");
        // Even a player at the edge of the free ground does not meet it.
        check(MirrorBlade.back(MirrorBlade.HIGH) < 3, "it stays out of the free ground");
    }

    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
