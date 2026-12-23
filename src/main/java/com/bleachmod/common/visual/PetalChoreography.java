package com.bleachmod.common.visual;

/** Paths of Senbonzakura's flows. Every hit of the timeline has a head on the target at that tick. */
public final class PetalChoreography {
    private PetalChoreography() { }

    /** Which body lands this hit. */
    public static int striker(FlowTimeline flow, int hit) { return switch (flow) { case PETAL_STREAM -> hit == 1 ? 1 : 0; }; }
    public static void plan(FlowTimeline flow, FlowStage s) { switch (flow) { case PETAL_STREAM -> stream(flow, s); } }

    /** Three bodies with their own beats: a high right arm, a low left one, and a thin accent over the top. */
    private static void stream(FlowTimeline t, FlowStage s) {
        double d = s.distance; boolean first = s.firstPerson;
        var a = s.body(.68, 10.5, 600, 0); spiral(s, a, 0, 1.55, 9.6, -1);
        s.owner(a, 11.8, d * .3, -3.8, first ? 1.5 : 1.25); s.target(a, t.hit(0), 0, 0, 0); s.target(a, 17, 2.7, 1.6, .5); s.target(a, 21, 2.6, 4.4, 1.9); s.target(a, 26, -1.0, 4.9, 3.3); s.target(a, 31, -3.6, 1.9, 2.9);
        s.target(a, t.hit(2), 0, 0, 0); s.target(a, 38.8, 1.1, -2.3, -.2); s.target(a, 43, -2.4, -3.6, .8); s.owner(a, 48.5, 2.4, -1.9, first ? 1.0 : 1.7); s.hilt(a, 53);
        var b = s.body(.6, 9, 520, 1.4); spiral(s, b, Math.PI, 1.3, 10.8, first ? 1 : -1); // first person: mirrored, so it leaves to its own side without crossing the eyes
        s.owner(b, 15, d * (first ? .34 : .2), 3.8, .75); s.owner(b, 20, d * .64, 3.9, 1.0); s.target(b, t.hit(1), 0, 0, 0); s.target(b, 28, 1.8, -2.8, 1.5); s.target(b, 33, .1, -4.2, 3.3); s.target(b, 39, -3.0, -1.2, 3.1);
        s.owner(b, 46, 3.3, 1.9, first ? 1.1 : 1.9); s.hilt(b, 54);
        var e = s.body(.28, 6, 180, 3); spiral(s, e, Math.PI * .5, 1.0, 9.2, -1);
        s.owner(e, 12.6, d * .3, .5, 3.6); s.target(e, 18, .4, .6, .8); s.target(e, 22, 1.9, -1.7, 1.1); s.target(e, 27, -.8, -1.6, -.2); s.target(e, 31.5, -1.0, 1.8, .9); s.owner(e, 39, d * .5, .9, 2.5); s.hilt(e, 48);
    }
    /** Anticipation: from the hilt, turns at waist height that open and speed up, so the caster's head and the view stay free. */
    private static void spiral(FlowStage s, FlowPath p, double phase, double radius, double until, int turn) {
        double from = p.t0; int n = 7; s.hilt(p, from);
        for (int i = 1; i <= n; i++) {
            double k = i / (double) n, angle = phase + turn * Math.PI * 2 * 1.35 * Math.pow(k, 1.2), r = .5 + (radius - .5) * k, open = Math.min(1, k * 2.2), ahead = s.firstPerson ? 2.5 * open * open * (3 - 2 * open) : 0;
            double y = s.firstPerson ? .75 - .5 * Math.sin(k * Math.PI) : 1.0 - .8 * Math.sin(Math.min(1, k * 1.6) * Math.PI) + .1 * k * k;
            s.owner(p, from + (until - from) * Math.pow(k, .82), ahead - Math.sin(angle) * r, -Math.cos(angle) * r, y);
        }
    }
}
