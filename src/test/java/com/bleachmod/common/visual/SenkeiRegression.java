package com.bleachmod.common.visual;

import com.bleachmod.common.network.s2c.SenkeiS2C;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Rules of the swords of the Senkei that do not need a client. */
public final class SenkeiRegression {
    private SenkeiRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }
    private static double far(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }

    /** Four full rows, one over the other and each one narrower, points down around the whole reach of Ikka, that form one sword after another and are complete before Ikka can be used. */
    public static void rowsFormInAWave() {
        double[] a = new double[6], b = new double[6]; var born = new TreeSet<Double>(); for (int i = 0; i < SenkeiFormation.COUNT; i++) { born.add(SenkeiFormation.born(i)); yes(SenkeiFormation.grown(i, 0) == 0 && SenkeiFormation.grown(i, SenkeiFormation.FORMED + 1e-6) == 1, "Sword " + i + " is late"); }
        yes(born.size() > SenkeiFormation.COUNT * .8, "They appear all at once"); yes(SenkeiFormation.FORMED < com.bleachmod.common.technique.TechniqueDefinitions.IKKA.readyTicks(), "Ikka before the last sword");
        for (int row = 0; row < SenkeiFormation.ROWS; row++) { SenkeiFormation.stand(row * SenkeiFormation.PER_ROW, 30, 0, a); yes(a[1] >= .4 && Math.abs(Math.hypot(a[0], a[2]) - SenkeiFormation.radius(row)) < 1e-9 && a[4] == -1, "Row " + row); if (row > 0) { yes(a[1] > b[1] + SenkeiFormation.LENGTH, "Rows overlap"); yes(Math.hypot(a[0], a[2]) < Math.hypot(b[0], b[2]) - .5, "Row " + row + " is not a step in"); } System.arraycopy(a, 0, b, 0, 6); }
        double reach = com.bleachmod.common.technique.SenbonPolicy.IKKA_RANGE; yes(SenkeiFormation.PER_ROW >= 40 && SenkeiFormation.radius(0) <= reach && SenkeiFormation.radius(0) > reach - 1 && SenkeiFormation.radius(SenkeiFormation.ROWS - 1) > reach * .7, "The rows do not close the arena");
        for (double t = 0; t < 160; t += .5) { double step = SenkeiFormation.turned(t + .5) - SenkeiFormation.turned(t); yes(step >= 0 && step < .004, "They do not turn slowly at " + t); }
    }
    /** On the tick of the damage every point meant for a body is in it, from wherever it started and wherever the body went; nothing jumps on the way. */
    public static void everyTargetIsReachedOnTheHit() {
        double[] from = new double[6], goal = new double[3], p = new double[6], last = new double[6]; var random = new Random(5);
        for (int n : new int[]{1, 2, 3, 7, 16, 32}) {
            int[] ids = new int[n]; double[][] at = new double[n][]; for (int k = 0; k < n; k++) { ids[k] = 100 + k; double a = k * 2.4, r = 4 + 10 * random.nextDouble(); at[k] = new double[]{Math.cos(a) * r, 0, Math.sin(a) * r}; }
            int[] share = SenkeiFormation.share(ids, null), nth = new int[n], total = new int[n]; for (int s : share) total[s]++; for (int k = 0; k < n; k++) yes(total[k] >= SenkeiFormation.COUNT / n && total[k] <= SenkeiFormation.COUNT / n + 1, "Target " + k + " of " + n + " got " + total[k]);
            for (int i = 0; i < SenkeiFormation.COUNT; i++) {
                int k = share[i], order = nth[k]++; boolean body = order < SenkeiFormation.IN_BODY; SenkeiFormation.stand(i, 40, .1, from); double arrives = SenkeiFormation.arrives(i, body); yes(Math.abs(arrives - SenkeiFormation.HIT) <= .5 && (!body || arrives == SenkeiFormation.HIT), "Arrival of " + i);
                for (double t = 0; t <= SenkeiFormation.HIT + 1; t += .1) { double walk = t * .2; SenkeiFormation.goal(i, order, total[k], at[k][0] + walk, 0, at[k][2], .6, 1.95, from[0], from[2], 0, 0, goal); SenkeiFormation.dive(i, t, arrives, from, goal, p);
                    yes(Math.abs(p[3] * p[3] + p[4] * p[4] + p[5] * p[5] - 1) < 1e-9, "Direction"); if (t > 0) yes(far(p, last) < 2.2, "Sword " + i + " jumps " + far(p, last) + " at " + t); else yes(far(p, from) < 1e-9 && p[4] < -.999, "Ikka moves them before it begins"); System.arraycopy(p, 0, last, 0, 6);
                    if (t >= arrives) yes(far(p, goal) < 1e-9, "Sword " + i + " misses by " + far(p, goal)); }
                double off = Math.hypot(goal[0] - at[k][0] - (SenkeiFormation.HIT + 1) * .2, goal[2] - at[k][2]); yes(body ? off <= .3 && goal[1] > .5 && goal[1] < 1.95 : off > .3 + .5, body ? "The point is not in the body" : "A sword of the ground is in the body");
                if (order >= SenkeiFormation.IN_BODY && order < SenkeiFormation.IN_BODY + SenkeiFormation.IN_GROUND) yes(goal[1] < .1, "A sword of the ground hangs in the air"); if (order >= SenkeiFormation.IN_BODY + SenkeiFormation.IN_GROUND) yes(off < 5.1 && goal[1] > .95, "The ball of light is not around the target");
                if (!body) { double gx = goal[0] - at[k][0] - (SenkeiFormation.HIT + 1) * .2, gz = goal[2] - at[k][2], vx = -at[k][0] - (SenkeiFormation.HIT + 1) * .2, vz = -at[k][2]; yes((gx * vx + gz * vz) / Math.hypot(gx, gz) / Math.hypot(vx, vz) < .82, "A sword stands between the caster and the target"); }
            }
            for (int k = 0; k < n; k++) yes(nth[k] > 0, "Nobody goes to " + k);
        }
    }
    /** One target is attacked from all sides. */
    public static void swordsComeFromEverySide() {
        double[] a = new double[6]; int[] share = SenkeiFormation.share(new int[]{1, 2, 3}, null); for (int k = 0; k < 3; k++) { int sides = 0; for (int i = 0; i < SenkeiFormation.COUNT; i++) if (share[i] == k) { SenkeiFormation.stand(i, 40, 0, a); sides |= 1 << (int) ((Math.atan2(a[2], a[0]) + Math.PI) / (Math.PI * 2 + 1e-9) * 8); } yes(Integer.bitCount(sides) >= 7, "Target " + k + " is attacked from " + Integer.bitCount(sides) + " sides of eight"); }
    }
    /** A target that dies or leaves gives its swords to the others; who arrives gets some; the rest keep their way. */
    public static void changingTargetsMovesOnlyWhatItMust() {
        int[] ids = {7, 8, 9}, share = SenkeiFormation.share(ids, null), before = new int[SenkeiFormation.COUNT]; for (int i = 0; i < before.length; i++) before[i] = ids[share[i]];
        int[] left = {7, 9}, now = SenkeiFormation.share(left, before); int kept = 0; for (int i = 0; i < before.length; i++) if (before[i] == left[now[i]]) kept++; else yes(before[i] == 8, "Sword " + i + " left a target that is still there"); yes(kept >= SenkeiFormation.COUNT * 36 / 56, "Kept " + kept);
        int[] more = {7, 8, 9, 10}, then = SenkeiFormation.share(more, before); int[] load = new int[4]; for (int s : then) load[s]++; for (int k = 0; k < 4; k++) yes(load[k] >= 1, "Target " + more[k] + " got nothing");
        for (int s : SenkeiFormation.share(new int[0], before)) yes(s == -1, "A target out of nobody");
        double[] o = new double[3]; for (int i = 0; i < SenkeiFormation.COUNT; i++) { SenkeiFormation.nobody(i, 0, 1, o); yes(o[2] >= 3 && o[2] <= 11 && Math.hypot(o[0], o[2]) < com.bleachmod.common.technique.SenbonPolicy.IKKA_RANGE, "With nobody there they fall ahead and inside the area"); }
    }
    public static void packets() {
        for (var m : new SenkeiS2C[]{new SenkeiS2C(3, SenkeiS2C.STAND, 40, Vec3.ZERO, List.of()), new SenkeiS2C(3, SenkeiS2C.AIM, 5, new Vec3(1.5, 64, -2), List.of(4, 900000)), new SenkeiS2C(3, SenkeiS2C.HIT, 12, new Vec3(1.5, 64, -2), List.of()), SenkeiS2C.end(3)}) {
            var b = new FriendlyByteBuf(Unpooled.buffer()); SenkeiS2C.encode(m, b); var got = SenkeiS2C.decode(b); yes(got.equals(m) && got.valid() && b.readableBytes() == 0, "Changed on the way: " + m);
        }
        var many = new ArrayList<Integer>(); for (int i = 0; i <= SenkeiS2C.MAX_TARGETS; i++) many.add(i);
        for (var m : new SenkeiS2C[]{new SenkeiS2C(-1, 0, 0, Vec3.ZERO, List.of()), new SenkeiS2C(1, 4, 0, Vec3.ZERO, List.of()), new SenkeiS2C(1, 0, -1, Vec3.ZERO, List.of()), new SenkeiS2C(1, 1, 100, Vec3.ZERO, List.of()), new SenkeiS2C(1, 1, 0, new Vec3(Double.NaN, 0, 0), List.of()), new SenkeiS2C(1, 1, 0, Vec3.ZERO, many), new SenkeiS2C(1, 1, 0, Vec3.ZERO, List.of(5, 5)), new SenkeiS2C(1, 1, 0, Vec3.ZERO, List.of(-2))}) yes(!m.valid(), "Accepted " + m);
    }
}
