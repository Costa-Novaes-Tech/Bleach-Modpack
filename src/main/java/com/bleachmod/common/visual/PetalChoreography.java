package com.bleachmod.common.visual;

/** Paths of Senbonzakura's flows. Every hit of the timeline has a head on the target at that tick. */
public final class PetalChoreography {
    /** The server's step covers what comes after it and hurts as soon as the front touches the body: the head starts this much before the first step to be there on the same tick. */
    private static final double LEAD = 1;
    /** The wall stays up for as long as the ward protects. */
    private static final int WALL = 60;
    private PetalChoreography() { }

    /** Radius of the garden, the same as the damage. */
    public static final double GARDEN = 35;
    public static final int ARMS = 8;
    /** Curved arms, low over the ground, from the caster to the edge. Every head is on the front of the warning. */
    private static void garden(FlowStage s) {
        for (int arm = 0; arm < ARMS; arm++) {
            double turn = arm * Math.PI * 2 / ARMS + .2 * PetalGarden.hash(arm, 5); var p = s.body(.5 + .12 * PetalGarden.hash(arm, 9), 14, 110, 0); double hit = FlowTimeline.PETAL_GARDEN.hit(0);
            for (double t = 0; t <= hit; t += 1) { double r = Math.max(.8, PetalGarden.front(GARDEN, t)), a = turn + .5 * Math.log(r / .8); s.owner(p, t, Math.cos(a) * r, Math.sin(a) * r, .34 + .16 * Math.sin(t * 1.3 + arm)); }
            double a = turn + .5 * Math.log(GARDEN / .8); for (int i = 1; i <= 3; i++) { double k = a + .055 * i, r = GARDEN - .3 * (i - 1); s.owner(p, hit + i * (.25 + .25 * i), Math.cos(k) * r, Math.sin(k) * r, .3 - .08 * i); } // turns along the edge and lies down
        }
    }
    /** Which body lands this hit, or -1 when none does: the petals come out of the ground under everybody. */
    public static int striker(FlowTimeline flow, int hit) { return switch (flow) { case PETAL_STREAM, PETAL_CONVERGENCE -> hit == 1 ? 1 : 0; case PETAL_CUT, PETAL_GUARD, PETAL_FIVE -> 0; case PETAL_GARDEN, PETAL_BLOOM -> -1; }; }
    public static void plan(FlowTimeline flow, FlowStage s) { switch (flow) { case PETAL_STREAM -> stream(flow, s); case PETAL_CUT -> cut(s); case PETAL_CONVERGENCE -> convergence(flow, s); case PETAL_GUARD -> guard(s); case PETAL_FIVE -> five(s); case PETAL_GARDEN -> garden(s); case PETAL_BLOOM -> { } } }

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
    /**
     * Bankai: the petals leave the ground at both sides of the caster, join, and never stop. Each cut follows the sweep of the server; where it ends the mass goes on, turns
     * in an open loop at the side of the caster, and comes back in as the next one. After the last it opens to both sides, falls and rests on the ground.
     */
    private static void five(FlowStage s) {
        five(s, s.body(.62, 13, 520, 0), 0, false, -1, 1); five(s, s.body(.5, 11, 400, .5), .3, true, 1, 1); five(s, s.body(.2, 7, 100, 1.4), .45, false, 1, .56); // the thin one takes who is closer than the aim
    }
    /** Height the petals skim the ground at. */
    private static final double LOW = .38;
    private static void five(FlowStage s, FlowPath p, double late, boolean far, int side, double part) {
        double near = Math.max(1.8, Math.min(7.2, s.distance)), r = (!far ? near : near < 5.5 ? near + 2.3 : near - 2.3) * part, t = p.t0; int on = far ? FlowPath.FAR : FlowPath.REACH; double[] a = new double[6], b = new double[6];
        double first = FlowTimeline.CUT_SWEEP - LEAD + late; arc(0, 0, b); // out of the ground, back and around, and into the first cut already at its speed
        double lead = side < 0 ? 1.8 : 1.4, qa = (b[0] - b[3] * lead) * r, ql = Math.min(-4.4 * part, (b[1] - b[4] * lead) * r), span = first - lead - t; boolean eyes = s.firstPerson; double[] born = eyes ? BORN_IN_SIGHT : BORN; s.owner(p, t, born[0], side * born[1], .05); // in first person they come up where the eyes see them
        if (side < 0) { double turn = .5 * Math.hypot(qa + .9, ql + 2.6); s.owner(p, t + span * (eyes ? .36 : .3), eyes ? 2.6 : -.9, eyes ? -4.0 : -2.6, eyes ? 1.5 : .9); s.owner(p, t + span * .66, (qa - .9) * .5 - .94 * turn, (ql - 2.6) * .5 - .34 * turn, 1.6); }
        else { s.owner(p, t + span * (eyes ? .33 : .25), eyes ? 2.0 : -1.2, eyes ? 3.6 : 1.7, eyes ? 1.7 : .8); s.owner(p, t + span * (eyes ? .6 : .52), -2.6, eyes ? .8 : -.6, eyes ? 1.6 : 1.3); s.owner(p, t + span * .78, Math.min(-2.8, qa - 1.3), ql * .62, 1.7); }
        s.owner(p, first - lead, qa, ql, 1.5);
        for (int c = 0; c < 5; c++) {
            double from = first + SenbonGeometry.CUT_SPACING * c;
            if (c < 4) for (int i = 0; i <= 4; i++) { arc(c, i / 4.0, a); p.knot(from + 1.5 * i, on, a[0] * part, a[1] * part, height(a[2], r)); }
            else { double[] ahead = {.86, .95, 1, 1.02, .93, .74, .42}, left = {-.3, -.09, 0, .03, .03, .02, .02}, up = {0, 0, 0, .2, .47, .76, .97}; // along the ground, up through the target, and over
                for (int i = 0; i < ahead.length; i++) p.knot(from + 1.5 + .75 * i, on, ahead[i] * part, left[i] * part, i == 0 ? LOW : i == 1 ? .55 : 1.1 + up[i] * r); break; }
            arc(c, 1, a); double y0 = height(a[2], r);
            if (c == 0) { // back to the same place the other way: a lens, down and out, around, and in from above
                double[] when = {.143, .286, .393, .5, .607, .714, .857}, away = {.866, 1.732, 2.439, 2.732, 2.439, 1.732, .866}, rise = {-.5, -1, -.707, 0, .707, 1, .5}; double w = Math.max(.95, Math.min(1.35, r * .28)), v = Math.hypot(a[3], a[4]);
                for (int i = 0; i < 7; i++) p.knot(from + 6 + 6 * when[i], on, (a[0] + a[3] / v * away[i] * w / r) * part, (a[1] + a[4] / v * away[i] * w / r) * part, Math.max(LOW, y0 + rise[i] * w + .6 * Math.sin(when[i] * Math.PI)));
            } else if (c < 3) { // up and over, into the next one that starts high above
                arc(c + 1, 0, b); double y1 = height(b[2], r), push = Math.max(1.05, Math.min(2.4, 5.2 / r)), crest = Math.max(0, 3.4 - (y1 - y0)) * .9; // aimed close, it still needs room to turn
                for (int i = 1; i < 6; i++) { double k = i / 6.0, k2 = k * k, k3 = k2 * k, h1 = 3 * k2 - 2 * k3, h0 = 1 - h1, v0 = (k3 - 2 * k2 + k) * 6 * push, v1 = (k3 - k2) * 6 * push;
                    p.knot(from + 6 + i, on, (a[0] * h0 + b[0] * h1 + a[3] * v0 + b[3] * v1) * part, (a[1] * h0 + b[1] * h1 + a[4] * v0 + b[4] * v1) * part, y0 + (y1 - y0) * h1 + crest * k * Math.sin(k * Math.PI)); }
            } else { // around on the outside, close to the ground, and across the front to where the last one rises
                double v = Math.hypot(a[3], a[4]), da = a[3] / v, dl = a[4] / v, w = Math.max(.28, Math.min(.6, 1.35 / r)), ca = a[0] - dl * w, cl = a[1] + da * w, whole = 4.01 * w + 1; double[] turn = {55, 112, 170, 228};
                for (double degrees : turn) { double g = Math.toRadians(degrees), sin = Math.sin(g), cos = Math.cos(g); p.knot(from + 6 + 7.5 * g * w / whole, on, (ca + dl * w * cos + da * w * sin) * part, (cl - da * w * cos + dl * w * sin) * part, LOW + .5 * Math.sin(g * .75)); }
            }
        }
        double done = first + SenbonGeometry.CUT_SPACING * 4 + 6, top = 1.1 + .97 * r, x = .42 * r, out = far ? 1.25 : 1; if (part < 1) out = .7;
        s.owner(p, done + 1.6, x - 1.9, side * .8 * out, top + .7); s.owner(p, done + 3.6, x - 2.2, side * 2.5 * out, top + .3); s.owner(p, done + 6, x - .8, side * 4.1 * out, top * .78); s.owner(p, done + 8.6, x + 1.2, side * 4.7 * out, top * .4);
        s.owner(p, done + 11.2, x + 2.8, side * 4.1 * out, .6); s.owner(p, done + 14, x + 3.7, side * 2.8 * out, .22); s.owner(p, done + 18, x + 3.9, side * 1.3 * out, .16);
    }
    /** Where the petals leave the ground: ahead, and to each side. */
    public static final double[] BORN = {.5, 2.3}, BORN_IN_SIGHT = {4.2, 2.6};
    private static double height(double up, double r) { return Math.max(LOW, 1.1 + up * r); }
    /** A point of {@link SenbonGeometry#cut} and how it moves there, per tick: ahead, left and up, as parts of the reach. */
    private static void arc(int pattern, double t, double[] out) {
        boolean back = pattern == 1 || pattern == 3; double wide = Math.toRadians(SenbonGeometry.CUT_TO - SenbonGeometry.CUT_FROM), a = Math.toRadians(SenbonGeometry.CUT_FROM) + wide * (back ? 1 - t : t), v = (back ? -wide : wide) / SenbonGeometry.CUT_TICKS;
        double sin = Math.sin(a), cos = Math.cos(a), side = pattern == 4 ? 0 : pattern >= 2 ? .76 : 1, up = pattern == 2 ? -.65 : pattern == 3 ? .65 : pattern == 4 ? 1 : 0;
        out[0] = cos; out[1] = sin * side; out[2] = sin * up; out[3] = -sin * v; out[4] = cos * side * v; out[5] = cos * up * v;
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
