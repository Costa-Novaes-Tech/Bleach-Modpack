package com.bleachmod.common.visual;

import com.bleachmod.common.network.s2c.*;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import java.util.function.*;

/** Rules of the flow base (RV-1, RV-2, RV-7) that do not need a client. */
public final class FlowRegression {
    private FlowRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }

    public static void timelines() {
        for (var flow : FlowTimeline.values()) {
            yes(FlowTimeline.byId(flow.ordinal()) == flow, "Id of " + flow); if (flow != FlowTimeline.PETAL_GUARD) yes(flow.hits() > 0 && flow.hit(0) >= 8, flow + " needs eight ticks of anticipation"); // a guard never waits, and never hurts
            for (int i = 1; i < flow.hits(); i++) yes(flow.hit(i) - flow.hit(i - 1) >= FlowTimeline.MIN_HIT_GAP, flow + " has hits vanilla would ignore");
            if (flow.hits() == 0) continue; int last = flow.hit(flow.hits() - 1); yes((flow.lock > last || flow == FlowTimeline.PETAL_CONVERGENCE && flow.lock == flow.hit(0)) && flow.pose >= flow.lock && flow.end >= flow.pose, flow + " ends before its last hit");
            for (int t = 0, seen = 0; t <= flow.end; t++) if (flow.hitAt(t) >= 0) yes(flow.hitAt(t) == seen++, flow + " hit order");
        }
        for (var flow : FlowTimeline.values()) for (int t = 0; t <= flow.end; t++) { int due = flow.due(t); yes((due < 0 || flow.hit(due) <= t) && (due + 1 >= flow.hits() || flow.hit(due + 1) > t), flow + " owes the wrong hit at " + t); }
        yes(FlowTimeline.byId(-1) == null && FlowTimeline.byId(FlowTimeline.values().length) == null, "Unknown style accepted");
    }

    private static FlowStage stage(FlowTimeline flow, double distance, boolean first) { var s = new FlowStage(10, 64, -20, 10 + distance * .6, 65.1, -20 + distance * .8, first); PetalChoreography.plan(flow, s); return s; }
    /** On the tick of every hit, the head of its striker is on the target. */
    public static void headsArriveOnTheHits() {
        double[] p = new double[6];
        for (var flow : FlowTimeline.values()) for (boolean first : new boolean[]{false, true}) for (double distance : new double[]{2, 4, 7, 14}) {
            if ((flow == FlowTimeline.PETAL_CUT || flow == FlowTimeline.PETAL_FIVE) && distance > 8) continue; // out of its range
            if (flow.area()) { for (int i = 0; i < flow.hits(); i++) yes(PetalChoreography.striker(flow, i) < 0, flow + " has no head: the garden has its own test"); continue; }
            var s = stage(flow, distance, first);
            for (int i = 0; i < flow.hits(); i++) {
                var path = s.bodies.get(PetalChoreography.striker(flow, i)).path(); path.advance(flow.hit(i)); path.sample(path.headArc(flow.hit(i)), p, 0);
                double off = Math.sqrt(Math.pow(p[0] - s.anchor[3], 2) + Math.pow(p[1] - s.anchor[4], 2) + Math.pow(p[2] - s.anchor[5], 2)); yes(off < .15, flow + " hit " + i + " at " + distance + " blocks misses by " + off);
            }
        }
    }
    /** No jump between samples, and the same body at 30, 60 and 144 frames per second, with a target that walks in steps of one tick. */
    public static void curveIsContinuousAtAnyFrameRate() {
        double[] a = new double[6], b = new double[6];
        for (var flow : FlowTimeline.values()) for (int body = 0; body < stage(flow, 8, false).bodies.size(); body++) {
            var smooth = stage(flow, 8, false).bodies.get(body).path(); double limit = Math.min(flow.end, smooth.end()); smooth.advance(limit); double previous = 0;
            for (double t = smooth.t0 + FlowPath.STEP; t <= limit; t += FlowPath.STEP) { double arc = smooth.headArc(t); yes(arc - previous < .9, flow + " body " + body + " jumps " + (arc - previous) + " at " + t); yes(arc >= previous, "Head went back"); previous = arc; }
            for (int fps : new int[]{30, 144}) {
                var other = stage(flow, 8, false).bodies.get(body).path(); for (double t = 0; t < limit; t += 20.0 / fps) other.advance(t); other.advance(limit);
                yes(other.size() == smooth.size(), "Trace length depends on the frame rate");
                for (double s = 0; s < smooth.headArc(limit); s += .7) { smooth.sample(s, a, 0); other.sample(s, b, 0); for (int k = 0; k < 6; k++) yes(Math.abs(a[k] - b[k]) < 1e-9, "Curve depends on the frame rate"); }
            }
        }
    }
    /** Cancelling holds the head where it is instead of making it jump home. */
    public static void cancelStopsTheHead() {
        var path = stage(FlowTimeline.PETAL_STREAM, 8, false).bodies.get(0).path(); path.advance(20); double arc = path.headArc(20); path.stop(20); path.advance(40);
        yes(Math.abs(path.headArc(40) - arc) < 1e-9 && path.end() == 20, "Head kept moving after the cancel");
    }
    /** Going home early never makes the head jump, and it ends in the hand; a wall turns and walks with who holds it. */
    public static void newTasksDoNotTearTheBody() {
        double[] p = new double[6], q = new double[6];
        for (var flow : FlowTimeline.values()) for (int body = 0; body < stage(flow, 8, false).bodies.size(); body++) for (double at : new double[]{6.3, 13, 21.7}) {
            var s = stage(flow, 8, false); var path = s.bodies.get(body).path(); if (flow.area()) continue; /* it never goes to the hand: it lies down where it is, see FlowCast.home */ path.advance(at); path.home(at, 11); path.advance(at + 11); double was = path.headArc(at - 1);
            for (double t = at - 1 + FlowPath.STEP; t <= at + 11; t += FlowPath.STEP) { double arc = path.headArc(t); yes(arc - was < 1.1, flow + " body " + body + " jumps " + (arc - was) + " going home at " + at); was = arc; }
            path.sample(path.headArc(at + 11), p, 0); yes(Math.sqrt(Math.pow(p[0] - s.anchor[6], 2) + Math.pow(p[1] - s.anchor[7], 2) + Math.pow(p[2] - s.anchor[8], 2)) < .05, flow + " does not end in the hand");
        }
        var s = stage(FlowTimeline.PETAL_GUARD, 8, false); var wall = s.bodies.get(0).path(); wall.advance(30); double arc = wall.headArc(30); wall.sample(arc, p, 0); double ahead = (p[0] - s.anchor[0]) * s.anchor[9] + (p[2] - s.anchor[2]) * s.anchor[10];
        s.anchor[0] += 5; s.face(-1, .2); wall.sample(arc, q, 0); yes(ahead > .5 && Math.abs((q[0] - s.anchor[0]) * s.anchor[9] + (q[2] - s.anchor[2]) * s.anchor[10] - ahead) < 1e-6, "The wall stayed behind");
    }
    /** The head of the cut is where the server's sweep is: at most a tick apart for anyone in the arc. */
    public static void cutHeadFollowsTheDamageSweep() {
        double[] p = new double[6];
        for (boolean first : new boolean[]{false, true}) for (int degrees = -60; degrees <= 60; degrees += 10) {
            var s = stage(FlowTimeline.PETAL_CUT, 5, first); var path = s.bodies.get(0).path(); path.advance(20); double crossed = -1;
            for (double t = 6; t < 16 && crossed < 0; t += .05) { path.sample(path.headArc(t), p, 0); double x = p[0] - s.anchor[0], z = p[2] - s.anchor[2], ahead = x * s.anchor[9] + z * s.anchor[10], left = x * s.anchor[10] - z * s.anchor[9]; if (t > 6.9 && ahead > 0 && Math.toDegrees(Math.atan2(left, ahead)) >= degrees) crossed = t; }
            double touch = 6 * (degrees - 8.5 + 70) / 140, damage = FlowTimeline.CUT_SWEEP + Math.floor(Math.max(0, touch)); yes(crossed > 0 && Math.abs(crossed - damage) <= 1, "At " + degrees + " degrees the head crosses at " + crossed + " and the damage lands at " + damage);
        }
    }
    /** The five cuts of the Bankai: whoever the server's sweep hurts, straight ahead or at the sides, has a head of petals there within a tick; the head never turns tighter than its own body; and it is born and rests on the ground. */
    public static void fiveCutsFollowTheDamageAndNeverKink() {
        for (var pose : SignatureChoreography.LENGTHS.entrySet()) yes(pose.getValue() <= SignatureChoreography.LONGEST, "Both sides refuse the pose of " + pose.getKey()); yes(SignatureChoreography.flow("five_cuts", SignatureChoreography.duration("five_cuts")) == FlowTimeline.PETAL_FIVE, "The body does not follow the five cuts");
        double[] p = new double[6], q = new double[6]; var forward = new Vec3(0, 0, 1); var origin = new Vec3(0, 1.2, 0);
        for (boolean first : new boolean[]{false, true}) for (double distance : new double[]{4, 5, 6, 7}) {
            var s = new FlowStage(0, 0, 0, 0, 1.1, distance, first); PetalChoreography.plan(FlowTimeline.PETAL_FIVE, s); for (var b : s.bodies) b.path().advance(FlowTimeline.PETAL_FIVE.end); int hurt = 0;
            for (double[] at : new double[][]{{0, distance}, {-2.6, distance + 2.2}, {2.4, distance + 1.4}, {-1.5, distance}, {1.5, distance}, {-3, distance * .8}, {3, distance * .8}}) {
                if (Math.hypot(at[0], at[1]) > 8.3) continue; var box = new net.minecraft.world.phys.AABB(at[0] - .3, 0, at[1] - .3, at[0] + .3, 1.95, at[1] + .3).inflate(.45);
                for (int cut = 0; cut < 5; cut++) { int damage = -1;
                    for (int step = 0; step < SenbonGeometry.CUT_TICKS && damage < 0; step++) for (double r = 1; r <= 8 && damage < 0; r += .5) { var a = SenbonGeometry.cut(origin, forward, cut, step / 6.0, r); var b = SenbonGeometry.cut(origin, forward, cut, (step + 1) / 6.0, r); if (box.contains(a) || box.contains(b) || box.clip(a, b).isPresent()) damage = FlowTimeline.CUT_SWEEP + SenbonGeometry.CUT_SPACING * cut + step; }
                    if (damage < 0) continue; hurt++; double best = 99, when = 0; for (var b : s.bodies) for (double t = damage - 2; t <= damage + 2; t += .05) { b.path().sample(b.path().headArc(t), p, 0); double d = Math.hypot(p[0] - at[0], p[2] - at[1]); if (d < best) { best = d; when = t; } }
                    yes(best < 2.1 && Math.abs(when - damage) <= 1.001, "Cut " + cut + " hurts " + at[0] + ", " + at[1] + " at " + damage + " and the petals pass at " + when + ", " + best + " blocks away");
                } }
            yes(hurt >= 15, "Only " + hurt + " blows measured");
            for (var b : s.bodies) { var path = b.path(); double end = path.end();
                for (double t = path.t0 + 6; t < end - 3; t += .1) { double arc = path.headArc(t); path.sample(arc, p, 0); path.sample(arc - .7, q, 0); double turn = Math.acos(Math.max(-1, Math.min(1, p[3] * q[3] + p[4] * q[4] + p[5] * q[5]))); yes(.7 / Math.max(1e-6, turn) > b.radius(), "The body folds at " + t + ", " + distance + " blocks, radius " + .7 / turn); }
                path.sample(0, p, 0); yes(p[1] < .1, "Not born on the ground"); path.sample(path.headArc(end), p, 0); yes(p[1] < .25 && end < FlowTimeline.PETAL_FIVE.end - 30, "Does not rest on the ground"); }
        }
        for (double at : new double[]{9, 30, 50, 60}) { var s = stage(FlowTimeline.PETAL_FIVE, 5, false); for (var b : s.bodies) { var path = b.path(); path.advance(at); path.fall(at, 9); path.advance(at + 9); double was = path.headArc(at - 1); for (double t = at - 1 + FlowPath.STEP; t <= at + 9; t += FlowPath.STEP) { double arc = path.headArc(t); yes(arc - was < 1.1, "Jumps " + (arc - was) + " when it falls at " + at); was = arc; } path.sample(path.headArc(at + 9), p, 0); yes(Math.abs(p[1] - s.anchor[1]) < .25, "Stopped in the air at " + p[1]); } }
    }
    /** The arms run with the front of the warning, the carpet is crowded in the middle, whoever is hurt has petals coming out of the ground on that tick, and the sphere closes on the first blow and is smaller after each one. */
    public static void gardenOpensBloomsAndShrinksOnTheBlows() {
        double[] p = new double[6]; double radius = PetalChoreography.GARDEN, open = FlowTimeline.PETAL_GARDEN.hit(0); var s = new FlowStage(0, 0, 0, 0, 0, 1, false); PetalChoreography.plan(FlowTimeline.PETAL_GARDEN, s); yes(s.bodies.size() == PetalChoreography.ARMS, "Arms");
        for (var b : s.bodies) { var path = b.path(); path.advance(20); double was = 0; for (double t = 1; t <= open; t += .25) { path.sample(path.headArc(t), p, 0); double r = Math.hypot(p[0], p[2]); yes(Math.abs(r - PetalGarden.front(radius, t)) < .5 && r > was && r <= radius + .3, "At " + t + " the arm is at " + r); yes(p[1] > .1 && p[1] < .7, "The arm leaves the ground: " + p[1]); was = r; } path.sample(path.headArc(20), p, 0); yes(Math.hypot(p[0], p[2]) <= radius && p[1] < .2, "The arm does not lie down inside the garden"); }
        int near = 0, count = 1500; double was = 0; for (int i = 0; i < count; i++) { double r = PetalGarden.lies(radius, i, count); yes(r > was && r <= radius, "Carpet order"); was = r; if (r < radius / 3) near++; } yes(near / (double) count > .22, "Only " + near + " petals in the middle third; spread evenly they would be a ninth");
        int out = 0; for (int i = 0; i < 36; i++) { double born = PetalGarden.springBorn(i, 36); yes(born >= 0 && born <= 5, "Spring"); if (born == 0) out++; } yes(out >= 10 && PetalGarden.springHeight(1) > .9 && PetalGarden.springHeight(.5) > .4, "Nothing touches the body on the blow"); double top = 0; for (double a = 0; a < 25; a += .1) top = Math.max(top, PetalGarden.springHeight(a)); yes(top > 1.6 && top < 3 && PetalGarden.springHeight(18) == 0, "Spring reaches " + top);
        var bloom = FlowTimeline.PETAL_BLOOM; double size = PetalGarden.size(1.8, .6), before = 9; yes(size > 1.4 && size < 1.9, "Size " + size);
        for (int k = 0; k < bloom.hits(); k++) { double at = bloom.hit(k), blow = PetalGarden.radius(at); for (double t = at - 4; t < at + 5; t += .05) yes(PetalGarden.radius(t) >= blow - 1e-9, "Tighter at " + t + " than on the blow at " + at); double rest = PetalGarden.radius(k + 1 < bloom.hits() ? at + 10 : at + 5); yes(rest < before - .1 && blow < rest * .8, "Did not shrink on blow " + k); before = rest; yes(blow * size < 1.2, "On the blow the petals are still " + blow * size + " blocks away"); }
        double previous = PetalGarden.radius(0); for (double t = 0; t < 90; t += .05) { double r = PetalGarden.radius(t); yes(Math.abs(r - previous) < .02, "The sphere jumps at " + t); previous = r; }
        for (double from : new double[]{0, 3, 6}) for (double high : new double[]{0, .5, 1}) { yes(PetalGarden.risen(from, from, high) == 0 && PetalGarden.risen(bloom.hit(0), from, high) == 1, "Late bloom: the sphere is not closed on the first blow"); double w = 0; for (double t = from; t < 20; t += .1) { double k = PetalGarden.risen(t, from, high); yes(k >= w, "Petal goes back"); w = k; } }
        var held = new PetalCaptivesS2C(9, new int[]{4, 700, 3}); var back = trip(held, PetalCaptivesS2C::encode, PetalCaptivesS2C::decode); yes(held.valid() && back.owner() == 9 && java.util.Arrays.equals(back.targets(), held.targets()) && new PetalCaptivesS2C(9, new int[0]).valid() && !new PetalCaptivesS2C(9, new int[17]).valid() && !new PetalCaptivesS2C(-1, new int[0]).valid() && !new PetalCaptivesS2C(1, new int[]{-2}).valid(), "Captives");
    }
    /** Holds, never goes back, and is in real time again before the next hit. */
    public static void pauseCatchesUp() {
        for (double hold : new double[]{HitPause.LIGHT, HitPause.HEAVY}) {
            yes(hold + HitPause.CATCH_UP < HitPause.MIN_GAP && HitPause.MIN_GAP < FlowTimeline.MIN_HIT_GAP, "Pause longer than its gap"); double previous = 0;
            for (double t = 0; t < 12; t += .05) { double v = HitPause.warp(t, hold); yes(v >= previous - 1e-9 && v <= t + 1e-9, "Pause goes back or ahead at " + t); if (t < hold) yes(v == 0, "Pause did not hold"); if (t >= hold + HitPause.CATCH_UP) yes(v == t, "Pause never caught up"); previous = v; }
            for (var flow : FlowTimeline.values()) for (int i = 0; i < flow.hits(); i++) yes(HitPause.warp(flow, flow.hit(i), hold) == flow.hit(i) && Math.abs(HitPause.warp(flow, flow.hit(i) - .001, hold) - flow.hit(i)) < .01, "Pause delays the next hit");
        }
    }
    /** The body snaps into the lean, holds it while the pause lasts, settles back without passing the other way, and giants hardly move. */
    public static void reactionHoldsThenSettles() {
        for (double hold : new double[]{0, HitPause.LIGHT, HitPause.HEAVY}) {
            double previous = 1; for (double t = HitReaction.SNAP; t < 12; t += .05) { double k = HitReaction.lean(t, hold == 0 ? t : HitPause.warp(t, hold)); yes(k >= 0 && k <= previous + 1e-9, "Lean grows again at " + t); if (t < hold) yes(k == 1, "Lean let go during the pause"); previous = k; }
            yes(previous == 0, "Body never stood up again");
        }
        yes(HitReaction.lean(0, 0) == 0 && HitReaction.degrees(true, 1.8F) > HitReaction.degrees(false, 1.8F) && HitReaction.degrees(true, 12) < 4, "Lean angle");
    }
    /** The reaction starts with the blade in the body, never on the wind-up, at any frame rate. */
    public static void bladeContactIsWhereTheBladeEnters() {
        double[] box = {-.3, 0, 1.9, .3, 1.95, 2.5}; // a target 2.2 blocks ahead
        for (int side : new int[]{-1, 1}) for (int fps : new int[]{20, 30, 60, 144, 240}) {
            double contact = -1, reaction = -1, dt = 20.0 / fps; double[] was = null;
            for (double t = 0; t < 6 && contact < 0; t += dt) {
                double[] at = swing(t, side); if (was != null) { double f = BladeContact.enters(was, at, box, BladeContact.REACH, 0, 2.2); if (f >= 0) { contact = t - dt * (1 - f); reaction = BladeContact.hold(contact, t); } } was = at;
            }
            double exact = -1; for (double t = 3; t < 6 && exact < 0; t += .002) if (BladeContact.touches(swing(t, side), box, BladeContact.REACH)) exact = t;
            yes(contact > 3 && Math.abs(contact - exact) < .12, "Contact at " + contact + " instead of " + exact + ", " + fps + " fps"); yes(reaction >= contact && reaction - contact <= .5, "Reaction " + (reaction - contact) + " ticks after the contact, " + fps + " fps");
        }
        double[] back = swing(1, 1), before = swing(.8, 1); yes(!BladeContact.forward(before, back, 0, 2.2), "The wind-up counts as a blow");
        double[] a = {0, 1, 0, 1, 1, 0}, b = {0, 1, 0, -1, 1, .1}, c = new double[6]; BladeContact.between(a, b, .5, c); yes(Math.abs(Math.sqrt(c[3] * c[3] + c[5] * c[5]) - 1) < .01 && c[5] > .9, "A fast blade goes around the guard, not through the body");
        yes(BladeContact.enters(new double[]{0, 1, 0, 0, 1, 2.2}, new double[]{0, 1, 0, .1, 1, 2.2}, box, 0, 0, 2.2) < 0, "A blade already inside does not enter again");
        yes(BladeContact.enters(new double[]{0, 1, .5, 0, 1, 1.5}, new double[]{0, 1, .8, 0, 1, 1.8}, box, 0, 0, 2.2) < 0 && BladeContact.enters(new double[]{0, 1, .8, 0, 1, 1.8}, new double[]{0, 1, 1.6, 0, 1, 2.6}, box, 0, 0, 2.2) >= 0, "A thrust lands when the metal goes in, not when the tip is near");
        double[] aside = {1.9, 0, 1.6, 2.5, 1.95, 2.2}; for (int fps : new int[]{30, 60, 144}) { var pass = new BladeContact.Pass(); double dt = 20.0 / fps, over = -1; for (double t = 3 + dt; t < 5 && over < 0; t += dt) { pass.move(swing(t - dt, 1), swing(t, 1), aside, t - dt, t); if (pass.over()) over = t; } yes(over > 0 && pass.near() && Math.abs(pass.time - 4.02) < .12 && over - pass.time < .8, "Closest moment " + pass.time + ", noticed at " + over + ", " + fps + " fps"); }
        for (String s : new String[]{null, "bettercombat:one_handed_stab", "bleachmod:benihime_slash", "bettercombat:one_handed_punch"}) yes(BladeContact.unseen(s) > 0 && BladeContact.unseen(s) <= 3, "Fixed wait of " + s);
    }
    /** Three ticks of wind-up behind the shoulder, then a sweep across the front. */
    private static double[] swing(double t, int side) {
        double angle = side * Math.toRadians(t < 3 ? 40 + 45 * t : 175 - 125 * (t - 3)), gx = .45 * Math.sin(angle), gz = .45 * Math.cos(angle); return new double[]{gx, 1.1, gz, gx + 1.7 * Math.sin(angle), 1, gz + 1.7 * Math.cos(angle)};
    }
    /** The outline is the damage area: same edge ahead, to the sides and behind. */
    public static void warningAreaIsTheDamageArea() {
        var circle = WarningArea.circle(4.5); yes(circle.valid() && circle.contains(3, 3) && !circle.contains(3.3, 3.3) && circle.front(0, 4.5) == 1, "Circle");
        var half = WarningArea.half(6, 90); yes(half.contains(-5, 0) && !half.contains(1, 0) && !half.contains(-6.1, 0), "Half circle at yaw 90 looks at -X");
        var line = WarningArea.line(10, 2, 0); yes(line.contains(.9, 9.9) && !line.contains(1.1, 5) && !line.contains(0, -.1) && !line.contains(0, 10.1) && line.front(.5, 5) == .5, "Line");
        yes(circle.rim(0, 0, 4.4, .2) && !circle.rim(0, 0, 4, .2) && line.rim(.9, 0, 5, .2) && !line.rim(0, 0, 5, .2) && half.rim(-.1, 0, 3, .2) && !half.rim(-2, 0, 0, .2), "Outline");
        var arc = WarningArea.arc(4, 120, 0); yes(arc.contains(0, 3.9) && arc.contains(3, 2) && !arc.contains(3, 1) && !arc.contains(0, -1), "Arc");
        var whip = WarningArea.capsule(9, 1.8, 0); yes(whip.contains(.8, 5) && !whip.contains(1, 5) && whip.contains(0, 9.8) && whip.contains(0, -.8) && !whip.contains(0, 10) && !whip.contains(.8, 9.8), "Capsule");
        var dash = WarningArea.dash(.75, 13, 2, 0); yes(dash.contains(.9, 10.7) && !dash.contains(1.1, 5) && dash.contains(-.9, -.9) && !dash.contains(0, 10.8) && Math.abs(dash.front(0, 5) - 3.75 / 9.75) < 1e-6, "Dash"); var slanted = WarningArea.dash(1, 10, 2, 45); yes(slanted.contains(-1.9, 0) == slanted.contains(0, 1.9) && slanted.contains(-1.9, 0), "A box square to the world is wider along a diagonal");
        var beam = WarningArea.beam(24, 2, 0, 8, -.6); double meets = (8 - WarningArea.BODY) / .6 * .8; yes(beam.contains(0, meets) && !beam.contains(0, 2) && !beam.contains(0, meets + 2.5) && !beam.contains(1.1, meets) && beam.contains(0, 1, meets - 1.3), "The beam is only on the ground where it comes down");
        double[] mouth = beam.axis(0), far = beam.axis(10); yes(mouth[0] == 0 && mouth[1] == 8 && mouth[2] == 0 && Math.abs(far[1] - 2) < 1e-6 && Math.abs(far[2] - 8) < 1e-6 && Math.abs(beam.beam() - 1.4) < 1e-6, "Axis of the beam");
        var cone = WarningArea.cone(32, 1.4, .577, 0, .25); yes(cone.contains(6, 10) && !cone.contains(7, 10) && cone.front(0, 0) == .25 && cone.front(0, 32) == 1, "Cone"); yes(!circle.contains(0, 4, 0) && circle.between(-1, 5).contains(0, 4, 0) && !circle.contains(0, -3, 0), "Height");
        for (var area : new WarningArea[]{circle, half, line, arc, whip, dash, slanted, beam, cone}) { double[] b = area.bounds(); for (double x = -40; x < 40; x += .7) for (double z = -40; z < 40; z += .7) if (area.contains(x, z)) yes(x >= b[0] && z >= b[1] && x <= b[2] && z <= b[3], "Bounds of " + area); }
        for (var bad : new WarningArea[]{WarningArea.circle(0), WarningArea.circle(65), WarningArea.circle(Double.NaN), WarningArea.line(5, 0, 0), new WarningArea(3, 1, 0, 0), new WarningArea(7, 1, 1, 0), new WarningArea(-1, 1, 0, 0), WarningArea.half(3, Float.NaN), WarningArea.arc(3, 361, 0), WarningArea.circle(3).between(2, 1), WarningArea.beam(5, 1, 0, 40, 0), WarningArea.cone(5, 1, .5, 0, 1)}) yes(!bad.valid(), "Accepted " + bad);
    }

    private static <T> T trip(T m, BiConsumer<T, FriendlyByteBuf> encode, Function<FriendlyByteBuf, T> decode) {
        var b = new FriendlyByteBuf(Unpooled.buffer()); try { encode.accept(m, b); T back = decode.apply(b); yes(b.readableBytes() == 0, "Unread bytes in " + m); return back; } finally { b.release(); }
    }
    public static void packets() {
        Vec3 aim = new Vec3(29_999_900.25, 71.5, -1200.125), up = new Vec3(0, 1, 0);
        var cast = new FlowCastS2C(4711, 0, FlowCastS2C.NO_TARGET, aim, -99, 12); yes(cast.valid() && trip(cast, FlowCastS2C::encode, FlowCastS2C::decode).equals(cast), "FlowCast");
        for (var bad : new FlowCastS2C[]{new FlowCastS2C(-1, 0, 1, aim, 0, 0), new FlowCastS2C(1, 200, 1, aim, 0, 0), new FlowCastS2C(1, 0, -2, aim, 0, 0), new FlowCastS2C(1, 0, 1, new Vec3(Double.NaN, 0, 0), 0, 0), new FlowCastS2C(1, 0, 1, aim, 0, 999), new FlowCastS2C(1, 0, 1, aim, 0, -1)}) yes(!bad.valid(), "Accepted " + bad);
        for (var task : new FlowTaskS2C[]{FlowTaskS2C.cancel(8), new FlowTaskS2C(8, 2, FlowTaskS2C.HOME, FlowCastS2C.NO_TARGET, Vec3.ZERO), new FlowTaskS2C(8, 1, FlowTaskS2C.AIM, 77, aim), new FlowTaskS2C(8, 3, FlowTaskS2C.BLOCK, FlowCastS2C.NO_TARGET, aim)}) yes(task.valid() && trip(task, FlowTaskS2C::encode, FlowTaskS2C::decode).equals(task), "FlowTask " + task);
        for (var bad : new FlowTaskS2C[]{new FlowTaskS2C(8, 0, 9, -1, aim), new FlowTaskS2C(-1, 0, 0, -1, aim), new FlowTaskS2C(8, 99, 1, -1, aim), new FlowTaskS2C(8, 0, 2, -2, aim), new FlowTaskS2C(8, 0, 2, 1, new Vec3(0, Double.NaN, 0))}) yes(!bad.valid(), "Accepted " + bad);
        var petals = new ImpactS2C(1, 2, ImpactS2C.FLOW + 2, up); yes(petals.valid() && petals.flow() == FlowTimeline.PETAL_CONVERGENCE && trip(petals, ImpactS2C::encode, ImpactS2C::decode).equals(petals) && !new ImpactS2C(1, 2, ImpactS2C.FLOW + FlowTimeline.PETAL_GUARD.ordinal(), up).valid(), "Blow of a flow");
        var impact = new ImpactS2C(1, 2, ImpactS2C.HEAVY, up); yes(impact.valid() && trip(impact, ImpactS2C::encode, ImpactS2C::decode).equals(impact), "Impact");
        yes(!new ImpactS2C(1, 2, 60, up).valid() && !new ImpactS2C(1, 2, 0, Vec3.ZERO).valid() && !new ImpactS2C(1, -1, 0, up).valid() && !new ImpactS2C(1, 2, 0, new Vec3(0, Double.POSITIVE_INFINITY, 0)).valid(), "Bad impact accepted");
        for (var area : new WarningArea[]{WarningArea.line(20, 3, 45), WarningArea.circle(4.5).between(-1, 2), WarningArea.beam(24, 2, 30, 8, -.5), WarningArea.cone(32, 1.4, .6, 10, .3)}) { var warning = new AreaWarningS2C(7, 3, AreaWarningS2C.CLAW, area, aim, .6F, .9F, 24, 40, 3, true); yes(warning.valid() && trip(warning, AreaWarningS2C::encode, AreaWarningS2C::decode).equals(warning), "AreaWarning " + area); }
        var circle = WarningArea.circle(3); for (var bad : new AreaWarningS2C[]{new AreaWarningS2C(7, 3, 0, circle, aim, -1, 0, AreaWarningS2C.MIN_FILL - 1, 0, 0, true), new AreaWarningS2C(7, 3, AreaWarningS2C.STEEL + 1, circle, aim, -1, 0, 20, 0, 0, true), new AreaWarningS2C(7, 3, 0, WarningArea.circle(-3), aim, -1, 0, 20, 0, 0, true), new AreaWarningS2C(7, 3, 0, circle, aim, -1, 0, 20, 0, 21, true),
                new AreaWarningS2C(0, 3, 0, circle, aim, -1, 0, 20, 0, 0, true), new AreaWarningS2C(7, 3, 0, circle, aim, Float.NaN, 0, 20, 0, 0, true), new AreaWarningS2C(7, 3, 0, circle, aim, -1, 0, 20, 999, 0, true), new AreaWarningS2C(7, 3, 0, circle, new Vec3(0, Double.NaN, 0), -1, 0, 20, 0, 0, true)}) yes(!bad.valid(), "Accepted " + bad);
        var end = new AreaWarningEndS2C(12); yes(end.valid() && trip(end, AreaWarningEndS2C::encode, AreaWarningEndS2C::decode).equals(end) && !new AreaWarningEndS2C(0).valid(), "End of a warning");
    }
    /** The hydra breaks from the head down to the base, and a stake goes past its size once, comes back and rests. */
    public static void iceBreaksAndSettles() {
        for (int head = 0; head < 3; head++) { yes(HydraMotion.breakAge(head, HydraMotion.LINKS - 1) == HydraMotion.impactTick(head) && HydraMotion.breakAge(head, 0) > HydraMotion.impactTick(head) + 9, "First and last links"); for (int link = 1; link < HydraMotion.LINKS; link++) yes(HydraMotion.breakAge(head, link) < HydraMotion.breakAge(head, link - 1), "Link " + link + " breaks after the one under it"); yes(HydraMotion.breakAge(head, 0) + HydraMotion.FALL < HydraMotion.ASSAULT_TICKS, "Pieces outlive the scene"); }
        double top = 0, was = 0; for (double t = 0; t < 30; t += .05) { double v = HydraMotion.stake(t); yes(Math.abs(v - was) < .03, "The stake jumps at " + t); top = Math.max(top, v); if (t > 13) yes(v == 1, "The stake never rests"); was = v; } yes(HydraMotion.stake(0) == 0 && top > 1.15 && top < 1.3, "Overshoot " + top);
    }
}
