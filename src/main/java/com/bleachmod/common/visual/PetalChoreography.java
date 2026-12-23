package com.bleachmod.common.visual;

/** Paths of Senbonzakura's flows. Every hit of the timeline has a head on the target at that tick. */
public final class PetalChoreography {
    /** The server's step covers what comes after it and hurts as soon as the front touches the body: the head starts this much before the first step to be there on the same tick. */
    private static final double LEAD = 1;
    /** The wall stays up for as long as the ward protects. */
    private static final int WALL = 60;
    private PetalChoreography() { }

    /** Which body lands this hit. */
    public static int striker(FlowTimeline flow, int hit) { return switch (flow) { case PETAL_STREAM, PETAL_CONVERGENCE -> hit == 1 ? 1 : 0; case PETAL_CUT, PETAL_GUARD -> 0; }; }
    public static void plan(FlowTimeline flow, FlowStage s) { switch (flow) { case PETAL_STREAM -> stream(flow, s); case PETAL_CUT -> cut(s); case PETAL_CONVERGENCE -> convergence(flow, s); case PETAL_GUARD -> guard(s); } }

    /** Three bodies with their own beats: a high right arm, a low left one, and a thin accent over the top. */
    private static void stream(FlowTimeline t, FlowStage s) {
        double d = s.distance; boolean first = s.firstPerson;
        var a = s.body(.56, 10, 470, 0); gather(s, a, 9.4, -1);
        s.owner(a, 11.8, d * .36, -3.3, first ? 1.3 : 1.35); s.target(a, t.hit(0), 0, 0, 0); s.target(a, 17, 2.7, 1.6, .5); s.target(a, 21, 2.6, 4.4, 1.9); s.target(a, 26, -1.0, 4.9, 3.3); s.target(a, 31, -3.6, 1.9, 2.9);
        s.target(a, t.hit(2), 0, 0, 0); s.target(a, 38.8, 1.1, -2.3, -.2); s.target(a, 43, -2.4, -3.6, .8); s.owner(a, 48.5, 2.6, -2.2, first ? .9 : 1.5); s.hilt(a, 53);
        var b = s.body(.5, 8.5, 400, 1.4); gather(s, b, 11.6, 1);
        s.owner(b, 15.4, d * (first ? .42 : .3), 3.9, .9); s.owner(b, 20, d * .66, 3.9, 1.1); s.target(b, t.hit(1), 0, 0, 0); s.target(b, 28, 1.8, -2.8, 1.5); s.target(b, 33, .1, -4.2, 3.3); s.target(b, 39, -3.0, -1.2, 3.1);
        s.owner(b, 46, 3.3, 2.1, first ? .9 : 1.6); s.hilt(b, 54);
        var e = s.body(.24, 5.5, 130, 3); s.hilt(e, 3); s.owner(e, 6, .9, -1.1, 1.9); s.owner(e, 9.4, first ? 2.4 : 1.0, -1.5, 3.0);
        s.owner(e, 13, d * .42, -.6, 3.7); s.target(e, 18, .4, .6, .8); s.target(e, 22, 1.9, -1.7, 1.1); s.target(e, 27, -.8, -1.6, -.2); s.target(e, 31.5, -1.0, 1.8, .9); s.owner(e, 39, d * .5, .9, 2.5); s.hilt(e, 48);
    }
    /**
     * Anticipation: a loop of its own at each side of the caster, never one ring around the waist. From behind the legs stay in sight between
     * the two, and in first person both stay low and out of the middle.
     */
    private static void gather(FlowStage s, FlowPath p, double until, int side) {
        double from = p.t0, ahead = s.firstPerson ? 2.7 : .35, out = s.firstPerson ? 2.25 : 1.55, up = s.firstPerson ? .28 : 1.0, r = s.firstPerson ? .52 : .62; int n = 6; s.hilt(p, from);
        for (int i = 1; i <= n; i++) {
            double k = i / (double) n, angle = -Math.PI * .5 + Math.PI * 2 * 1.15 * k, open = Math.min(1, k * 2);
            s.owner(p, from + (until - from) * Math.pow(k, .84), .55 + (ahead - .55) * open + Math.cos(angle) * r * 1.15, side * (.36 + (out - .36) * open + .2 * Math.sin(angle * 2)), up + Math.sin(angle) * r * open);
        }
    }
    /** Wind-up behind the right shoulder, then one wide sweep from right to left. Two fronts share the angle, so whatever stands in the range is crossed when it is hurt. */
    private static void cut(FlowStage s) {
        boolean first = s.firstPerson; double from = FlowTimeline.CUT_SWEEP - LEAD;
        var a = s.body(.5, 8.5, 430, 0); s.hilt(a, 0); s.owner(a, 2.6, first ? 1.9 : .2, -1.5, first ? .7 : .8); s.owner(a, 4.8, first ? 1.5 : -.9, -2.1, first ? .5 : 1.4); sweep(s, a, from, false);
        s.sweep(a, from + 7.2, false, 96, .8, 1.7); s.owner(a, from + 10, first ? 2.4 : 1.4, 2.9, first ? .8 : 2.0); s.owner(a, from + 13.5, 2.0, 1.4, first ? .35 : 1.5); s.hilt(a, from + 17);
        var b = s.body(.4, 7, 330, .8); s.hilt(b, .8); s.owner(b, 3.2, first ? 2.2 : .9, -1.3, .45); s.owner(b, 5.4, first ? 1.9 : -.2, -2.4, .6); sweep(s, b, from + .35, true);
        s.sweep(b, from + 7.6, true, 98, .75, .9); s.owner(b, from + 11, 2.2, 3.2, .8); s.owner(b, from + 14.5, 2.0, 1.7, .4); s.hilt(b, from + 18.5);
    }
    private static void sweep(FlowStage s, FlowPath p, double from, boolean far) {
        for (int i = 0; i <= 4; i++) s.sweep(p, from + 6 * i / 4.0, far, SenbonGeometry.CUT_FROM + (SenbonGeometry.CUT_TO - SenbonGeometry.CUT_FROM) * i / 4.0, 1, far ? .95 + .1 * i : .9 + .1 * i);
    }
    /** The petals leave at once, open around the place, and close on each hit; between hits they keep turning around whoever is held. */
    private static void convergence(FlowTimeline t, FlowStage s) {
        double d = s.distance; boolean first = s.firstPerson;
        var a = s.body(.44, 8.5, 400, 0); s.hilt(a, 0); s.owner(a, 2.6, first ? 2.0 : .5, -1.6, first ? .8 : 1.0); s.owner(a, 5, d * .3, -2.9, 1.3); cage(s, a, 8, t.hit(0), -2.2, 2.9, 1); cage(s, a, t.hit(0) + 2.4, t.hit(2), .6, 1.9, 1); cage(s, a, t.hit(2) + 2.4, 64, .6, 1.9, 1); back(s, a, 64, d, -1);
        var b = s.body(.38, 7.5, 340, .8); s.hilt(b, .8); s.owner(b, 3.4, first ? 2.2 : .6, 1.7, first ? .7 : .8); s.owner(b, 6, d * .34, 2.7, .9); cage(s, b, 9.2, t.hit(1), .9, 2.0, -1); cage(s, b, t.hit(1) + 2.4, 66, 2.4, 2.0, -1); back(s, b, 66, d, 1);
        var e = s.body(.2, 5, 110, 2); s.hilt(e, 2); s.owner(e, 4.6, d * .25, -.7, 2.6); s.owner(e, 7.4, d * .7, .2, 3.2); cage(s, e, 10.5, 60, 0, 1.4, 1); back(s, e, 60, d, -1);
    }
    /** Turns around the target from one moment to a hit, tilted, narrowing at the end so the head arrives through the side. Without a hit at the end it just keeps turning. */
    private static void cage(FlowStage s, FlowPath p, double from, double to, double phase, double radius, int turn) {
        boolean hit = to < 60; double last = hit ? to - 1.6 : to - 1.5; int n = Math.max(1, (int) Math.round((last - from) / 2.4));
        for (int i = 0; i <= n; i++) { double t = from + (last - from) * i / n, angle = phase + turn * .42 * (t - from), r = radius * (hit && i == n ? .8 : 1); s.target(p, t, Math.cos(angle) * r, Math.sin(angle) * r, .55 * Math.sin(angle * .73 + phase)); }
        if (hit) s.target(p, to, 0, 0, 0);
    }
    private static void back(FlowStage s, FlowPath p, double from, double d, int side) { s.owner(p, from + 3, d * .62, side * 1.9, 2.2); s.owner(p, from + 7, 2.8, side * 1.8, s.firstPerson ? .8 : 1.5); s.hilt(p, from + 11); }
    /** A ring held in front of the caster, open in the middle: two bodies chase each other and a thin one turns the other way. It is carried, so it stays in front whatever the caster does. */
    private static void guard(FlowStage s) {
        wall(s, s.carried(.34, 5.2, 300, 0), 0, 1, 1); wall(s, s.carried(.34, 5.2, 300, 1), Math.PI, 1, 1); wall(s, s.carried(.17, 4, 90, 2), .8, -1, .74);
    }
    private static void wall(FlowStage s, FlowPath p, double phase, int turn, double size) {
        boolean first = s.firstPerson; double wide = (first ? 2.25 : 1.3) * size, high = (first ? 1.25 : 1.08) * size, ahead = first ? 2.5 : 1.35, up = first ? 1.55 : 1.12, until = WALL + p.t0; s.hilt(p, p.t0);
        for (double t = p.t0 + 1.4; t <= until; t += t < p.t0 + 5 ? 1 : 2) { double angle = phase + turn * (.56 * t + 1.7 * (1 - Math.exp((p.t0 - t) / 1.8))), // the ring closes fast, then keeps its pace
                 side = Math.cos(angle), open = Math.min(1, .7 + (t - p.t0) * .05); s.owner(p, t, ahead - .45 * side * side, side * wide * open, up + Math.sin(angle) * high * open); }
        s.owner(p, until + 3.5, 1.2, -1.2, first ? .5 : .9); s.hilt(p, until + 7);
    }
}
