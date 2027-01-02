package com.bleachmod.client.world;

import java.util.*;

/** The waves of a body over the still water, walked here by hand towards +z, looking there, so that +x is its left. */
public final class MirrorStepsRegression {
    private MirrorStepsRegression() { }

    private static List<MirrorSteps.Wave> walk(double speed, int ticks, boolean sneaking, boolean calm) {
        var out = new ArrayList<MirrorSteps.Wave>(); var s = new MirrorSteps(); double z = 0, walk = .2; for (int i = 0; i < ticks; i++) { s.tick(0, 64, z, true, walk, 0, sneaking, calm, out::add); z += speed; walk += Math.min(1, speed * 4); } return out;
    }
    public static void steps() {
        var walking = walk(.216, 100, false, false); var running = walk(.28, 100, false, false); var sneaking = walk(.065, 100, true, false);
        check(walking.size() >= 16 && walking.size() <= 20, "walking gives " + walking.size() + " waves in five seconds");
        check(running.size() > walking.size() && sneaking.size() < walking.size() / 2 && sneaking.size() >= 4, "running is not quicker, or crouching not slower");
        check(running.get(5).reach() > walking.get(5).reach() * 1.15 && sneaking.get(2).reach() < walking.get(5).reach() * .6, "size does not follow the pace");
        for (int i = 1; i < walking.size(); i++) { check(walking.get(i).x() * walking.get(i - 1).x() < 0, "the same foot twice"); check(walking.get(i).z() - walking.get(i - 1).z() > .8, "two waves in one place"); }
        check(walk(0, 100, false, false).isEmpty(), "standing makes waves"); int calm = walk(.216, 100, false, true).size(); check(calm >= walking.size() / 2 - 1 && calm <= walking.size() / 2 + 1, "reduced motion keeps " + calm);
        // Sideways and backwards the wave is still where the body goes.
        var out = new ArrayList<MirrorSteps.Wave>(); var s = new MirrorSteps(); double x = 0, w = .2; for (int i = 0; i < 40; i++) { s.tick(x, 64, 0, true, w, 0, false, false, out::add); if (!out.isEmpty()) { check(out.get(0).x() < x + .2, "behind the body"); out.clear(); } x -= .2; w += .8; }
    }
    public static void fallsAndLeaps() {
        var out = new ArrayList<MirrorSteps.Wave>(); var s = new MirrorSteps(); double[] high = {64, 64.42, 64.75, 65, 65.17, 65.25, 65.24, 65.16, 65, 64.77, 64.47, 64.1}; s.tick(0, 64, 0, true, 0, 0, false, false, out::add); for (double y : high) s.tick(0, y, 0, y == 64, 0, 0, false, false, out::add);
        check(out.isEmpty(), "a wave in the air"); s.tick(0, 64, 0, true, 0, 0, false, false, out::add); check(out.size() == 1 && out.get(0).reach() > MirrorSteps.reach(.28, false), "a jump does not land with a great wave"); double jump = out.get(0).reach(); out.clear();
        s.tick(0, 70, 0, false, 0, 0, false, false, out::add); s.tick(0, 64, 0, true, 0, 0, false, false, out::add); check(out.size() == 1 && out.get(0).reach() > jump, "a longer fall is not greater"); out.clear();
        s.tick(0, 64, 7, true, 0, 0, false, false, out::add); check(out.size() == 1 && out.get(0).z() == 0, "no wave where the Shunpo began"); for (int i = 0; i < 5; i++) s.tick(0, 64, 7, true, 0, 0, false, false, out::add); check(out.size() == 2 && out.get(1).z() == 7, "no wave, or more than one, where it ended");
    }
    public static void shape() {
        for (boolean calm : new boolean[]{false, true}) { double last = 0; for (double t = 0; t <= 1; t += .02) { double size = MirrorSteps.size(t, calm); check(size >= last && size <= 1, "it shrinks"); last = size; } check(MirrorSteps.strength(1, calm) == 0 && MirrorSteps.strength(.9, calm) < .05 && MirrorSteps.strength(0, calm) == 0, "it is cut short"); }
        check(MirrorSteps.size(0, false) < .1 && MirrorSteps.size(1, false) > .95, "it is not born small"); check(MirrorSteps.size(1, true) - MirrorSteps.size(0, true) < .25, "reduced motion grows fast"); check(MirrorSteps.line(1) < MirrorSteps.line(0) / 2, "its line does not thin out");
    }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
