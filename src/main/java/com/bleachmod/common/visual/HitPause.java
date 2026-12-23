package com.bleachmod.common.visual;

/** Hit pause of RV-1, in ticks of presentation time only: hold, then catch up with real time. The server never waits. */
public final class HitPause {
    /** 65 ms, 100 ms and 135 ms. */
    public static final double LIGHT = 1.3, HEAVY = 2, CATCH_UP = 2.7;
    /** At most one pause every eight ticks. */
    public static final int MIN_GAP = 8;
    private HitPause() { }

    /** What the eye sees {@code since} ticks after the hit: 0 while held, equal to {@code since} once caught up. Never goes back. */
    public static double warp(double since, double hold) {
        if (since <= 0 || since >= hold + CATCH_UP) return since;
        if (since < hold) return 0;
        double k = (since - hold) / CATCH_UP;
        return (hold + CATCH_UP) * (k * k * (2 - k) * .35 + k * .65);
    }
    /** The same for a whole timeline. */
    public static double warp(FlowTimeline flow, double t, double hold) {
        for (int i = flow.hits() - 1; i >= 0; i--) if (t >= flow.hit(i)) return flow.hit(i) + warp(t - flow.hit(i), hold);
        return t;
    }
}
