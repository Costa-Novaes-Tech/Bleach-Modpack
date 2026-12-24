package com.bleachmod.common.visual;

/**
 * Shapes of the garden of the Bankai, as plain functions of time in ticks: the carpet, the spring under who is hurt when it opens, and the sphere that closes around
 * each captive and shrinks with every blow. No client class, so the tests read the same numbers the player sees.
 */
public final class PetalGarden {
    private PetalGarden() { }
    public static final double GOLDEN = 2.399963229728653;
    private static double clamp(double t) { return t < 0 ? 0 : t > 1 ? 1 : t; }
    private static double smooth(double t) { t = clamp(t); return t * t * (3 - 2 * t); }
    /** The same number for the same petal, from 0 to 1. */
    public static double hash(int i, int salt) { int h = i * 374761393 + salt * 668265263; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFF) / 65535.0; }

    // ---- carpet ----
    /** How far from the middle the petal lies, from the middle out: crowded around the caster, thin at the edge. */
    public static double lies(double radius, int index, int count) { return .5 + (radius - .5) * Math.pow((index + .5) / count, 1.05); }
    /** Where the front of the opening is. The outline on the ground fills at the same pace. */
    public static double front(double radius, double t) { return radius * clamp(t / FlowTimeline.PETAL_GARDEN.hit(0)); }

    // ---- spring: the petals leave the ground under whoever was hurt ----
    public static final int SPRING_END = 34; private static final double SPRING_LAND = 1 / .35;
    /** Ticks after the blow on which this petal leaves the ground. A third of them leave on the blow itself. */
    public static double springBorn(int i, int count) { return 5 * Math.max(0, i / (double) count - .3) / .7; }
    /** Height over the ground {@code age} ticks after it left, for a body of 1.8 blocks. It falls back and lies there. */
    public static double springHeight(double age) { return age <= 0 ? 0 : Math.max(0, 1.3 * SPRING_LAND * (1 - Math.exp(-.35 * age)) - .021 * age * age); }

    // ---- sphere ----
    /** How much of its first size the sphere keeps after each blow. */
    private static final double[] LEVEL = {1, .87, .74, .62};
    /** At the blow itself it goes in this much more, and springs back to its new size. */
    public static final double SQUEEZE = .7; private static final double IN = 4, OUT = 5;
    /** Radius of the sphere around a body of this size, before the first shrink. */
    public static double size(double height, double width) { return Math.max(height * .5, width * .6) + .72; }
    /** Part of {@link #size}, by the time of the bloom: it closes on the first blow and is tightest exactly on each of them. */
    public static double radius(double t) {
        var flow = FlowTimeline.PETAL_BLOOM; int done = 0; while (done < flow.hits() && t >= flow.hit(done)) done++; if (done == 0) return LEVEL[0] * SQUEEZE + LEVEL[0] * (1 - SQUEEZE) * smooth((flow.hit(0) - t) / IN);
        double now = LEVEL[done - 1], since = t - flow.hit(done - 1), r = now * (SQUEEZE + (1 - SQUEEZE) * smooth(since / OUT)); if (done == flow.hits()) return r;
        double left = flow.hit(done) - t; return left >= IN ? r : now + (LEVEL[done] * SQUEEZE - now) * (1 - smooth(left / IN));
    }
    /** How far a petal is on its way from the ground to its place on the sphere: 0 lying, 1 there. The low ones get there first, and all are there on the first blow, however late the bloom began. */
    public static double risen(double t, double from, double high) { double span = Math.max(1, FlowTimeline.PETAL_BLOOM.hit(0) - from); return smooth((t - from - high * .38 * span) / (.62 * span)); }
}
