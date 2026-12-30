package com.bleachmod.common.visual;

import com.bleachmod.common.network.s2c.BenihimeArtS2C;
import com.bleachmod.common.technique.BenihimePolicy;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Rules of the crimson arts of Benihime that do not need a client. */
public final class CrimsonNetRegression {
    private CrimsonNetRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }
    private static double far(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }

    /** One mesh in one piece, with a round rim as wide as the area. */
    public static void meshIsWholeAndAsWideAsTheArea() {
        for (int i = 0; i < CrimsonNet.NODES; i++) yes(CrimsonNet.R[i] <= 1 && Math.abs(Math.hypot(CrimsonNet.X[i], CrimsonNet.Z[i]) - CrimsonNet.R[i]) < 1e-9 && (i < CrimsonNet.RIM || CrimsonNet.R[i] == 1), "Node " + i);
        yes(CrimsonNet.EDGES.length < 140, "Too many cords"); for (double at : CrimsonNet.lights(CrimsonNet.RIM)) yes(at >= CrimsonNet.FIRST && at <= CrimsonNet.LAST, "A knot is out of reach of the others");
    }
    /** It starts on the point of the blade, never jumps, stays inside the area and is on the ground, everywhere, on the tick that binds. */
    public static void netFallsOnTheTickThatBinds() {
        double[] tip = {-3, 2.6, -8, 0, 0, 0}, center = {0, 0, 0}, p = new double[3], last = new double[3];
        for (int i = 0; i < CrimsonNet.NODES; i++) for (boolean still : new boolean[]{false, true}) {
            double x = CrimsonNet.X[i], z = CrimsonNet.Z[i], r = CrimsonNet.R[i], ground = i % 3 * .5; CrimsonNet.place(x, z, r, 0, tip, center, 5.5, ground, still, last); yes(far(last, tip) < .6, "Node " + i + " does not leave the blade");
            for (double t = .1; t <= CrimsonNet.FALL + 1e-9; t += .1) { CrimsonNet.place(x, z, r, t, tip, center, 5.5, ground, still, p); yes(far(p, last) < .45, "Node " + i + " jumps " + far(p, last) + " at " + t); System.arraycopy(p, 0, last, 0, 3); }
            yes(Math.abs(p[1] - ground) < 1e-6 && Math.abs(p[0] - x * BenihimePolicy.NET_RADIUS) < 1e-6 && Math.abs(p[2] - z * BenihimePolicy.NET_RADIUS) < 1e-6, "Node " + i + " is not in its place");
        }
        double[] rim = new double[3], middle = new double[3]; CrimsonNet.place(1, 0, 1, 16, tip, center, 5.5, 0, true, rim); CrimsonNet.place(0, 0, 0, 16, tip, center, 5.5, 0, true, middle); yes(middle[1] > rim[1] + 1, "The rim does not go first");
        yes(BenihimePolicy.netRadius(0) == 10 && BenihimePolicy.netRadius(50) == 5 && BenihimePolicy.netRadius(100) == 1.4, "The net tightens at another pace");
    }
    /** Beads light up one after the other, not in one go, from where the point touched to the far side, and all before the blast. */
    public static void fireRunsAlongTheCords() {
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI / 8; int entry = CrimsonNet.entry(Math.cos(a), Math.sin(a)); yes(entry >= CrimsonNet.RIM && CrimsonNet.X[entry] * Math.cos(a) + CrimsonNet.Z[entry] * Math.sin(a) > .95, "It enters from the wrong side"); double[] lit = CrimsonNet.lights(entry);
            var moments = new TreeSet<Double>(); for (double t : lit) moments.add(t); yes(lit[entry] == CrimsonNet.FIRST && moments.last() == CrimsonNet.LAST && moments.size() > CrimsonNet.NODES * .8, "They light up together"); double before = moments.first(); for (double t : moments) { yes(t - before < 2, "The fire stops on the way"); before = t; }
            yes(CrimsonNet.LAST < CrimsonNet.FIRE_TICKS, "Beads after the blast");
        }
    }
    /** The crescent is where the damage is: it does the same blocks per tick from the same tick. */
    public static void crescentFliesWithTheDamage() {
        for (int tick = 0; tick < 20; tick++) yes(Math.abs(CrimsonNet.flown(tick, 14) - Math.min(BenihimePolicy.SHOT_RANGE, (tick + 1) * 1.2)) < 1e-9, "Tick " + tick); yes(CrimsonNet.flown(9, 5) == 5, "It goes through a wall");
    }
    /** The shield covers the directions the rule stops, no more and no less, and a blow lands on the side it came from. */
    public static void shieldIsAsWideAsItsRule() {
        double edge = Math.toDegrees(Math.atan2(CrimsonWard.REACH, CrimsonWard.depth(CrimsonWard.REACH))); yes(Math.abs(edge - 60) < .01, "Its corners are at " + edge); double[] at = new double[2];
        for (int turn = -90; turn <= 90; turn += 2) { double a = Math.toRadians(turn); boolean stops = com.bleachmod.common.GuardPolicy.inFront(0, new Vec3(-Math.sin(a) * 3, 0, Math.cos(a) * 3)); if (Math.abs(Math.abs(turn) - 60) > 1) yes(stops == Math.abs(turn) < edge, "Rule and shape disagree at " + turn); if (!stops) continue;
            CrimsonWard.contact(Math.sin(a) * 3, 1.4, Math.cos(a) * 3, at); yes(CrimsonWard.edge(at[0], at[1]) <= .861 && Math.signum(Math.round(at[0] * 100)) == Math.signum(turn), "A blow from " + turn + " lands at " + at[0]); if (Math.abs(turn) < 40) yes(Math.abs(Math.toDegrees(Math.atan2(at[0], CrimsonWard.depth(at[0]))) - turn) < 1.5, "A blow from " + turn + " is off"); }
        yes(CrimsonWard.edge(CrimsonWard.REACH, 0) == 1 && CrimsonWard.edge(0, 0) == 0, "Edge");
    }
    public static void packets() {
        var at = new Vec3(1.5, 64, -3); for (int task = BenihimeArtS2C.NAKE; task <= BenihimeArtS2C.SENJU; task++) {
            var m = new BenihimeArtS2C(9, 4, task, 12, at, at.add(3, 0, 9), 7.5F, List.of(3, 8)); yes(m.valid(), "Refused " + task); var b = new FriendlyByteBuf(Unpooled.buffer()); try { BenihimeArtS2C.encode(m, b); yes(m.equals(BenihimeArtS2C.decode(b)) && b.readableBytes() == 0, "Changed on the way " + task); } finally { b.release(); } }
        yes(new BenihimeArtS2C(1, 4, BenihimeArtS2C.HELD, 0, at, at, 60, List.of()).valid() && new BenihimeArtS2C(1, 4, BenihimeArtS2C.END, 60, at, at, 60, List.of()).valid(), "Refused the sixty ticks of the six rods");
        for (var bad : List.of(new BenihimeArtS2C(0, 4, 0, 0, at, at, 1, List.of()), new BenihimeArtS2C(1, -1, 0, 0, at, at, 1, List.of()), new BenihimeArtS2C(1, 4, 22, 0, at, at, 1, List.of()), new BenihimeArtS2C(1, 4, 0, 201, at, at, 1, List.of()), new BenihimeArtS2C(1, 4, 0, 0, at, at.add(65, 0, 0), 1, List.of()),
                new BenihimeArtS2C(1, 4, 0, 0, at, new Vec3(Double.NaN, 0, 0), 1, List.of()), new BenihimeArtS2C(1, 4, 0, 0, at, at, Float.NaN, List.of()), new BenihimeArtS2C(1, 4, 0, 0, at, at, 25, List.of()), new BenihimeArtS2C(1, 4, BenihimeArtS2C.HELD, 0, at, at, 61, List.of()), new BenihimeArtS2C(1, 4, 2, 0, at, at, 1, List.of(2, 2)), new BenihimeArtS2C(1, 4, 2, 0, at, at, 1, List.of(-2)))) yes(!bad.valid(), "Accepted " + bad);
    }
}
