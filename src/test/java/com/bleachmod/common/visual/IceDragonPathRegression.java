package com.bleachmod.common.visual;

import com.bleachmod.common.visual.IceDragonPath.*;
import org.joml.Vector3d;

/** The drawn ice dragon: it is one unbroken body on every tick, its light arrives at the head before it breaks, and a wall or a cut stops it where it is. */
public final class IceDragonPathRegression {
    private static void yes(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
    /** Tick, distance behind the head, and the place there in the approved drawing (dragao.py, spine): the fastest quarter of a tick of its head is .524 blocks. */
    private static final double[][] DRAWN = {{0.5, 0.0, -2.5293, -0.0418, 1.7894},
        {0.5, 1.5, -1.5636, -2.5277, 1.3544},
        {3.0, 0.0, -1.1500, 3.5500, 1.7800},
        {3.0, 1.5, -2.4199, 1.1486, 1.9136},
        {3.0, 4.0, -1.0212, -2.8717, 1.3265},
        {3.0, 8.0, 3.5074, 0.9852, 1.0644},
        {7.0, 0.0, 0.0000, 6.4000, 1.5800},
        {7.0, 1.5, -1.3224, 3.9293, 1.5069},
        {7.0, 4.0, -2.5299, -0.1525, 1.7743},
        {7.0, 8.0, 2.7115, -2.0962, 1.1787},
        {13.0, 0.0, 0.0000, 10.6000, 1.5800},
        {13.0, 1.5, -0.5041, 7.8250, 1.4441},
        {13.0, 4.0, -1.2874, 3.6314, 2.0467},
        {13.0, 8.0, -1.1190, -2.8231, 1.3306},
        {20.5, 0.0, 0.0000, 15.0000, 1.5800},
        {20.5, 1.5, 0.5231, 12.3434, 1.5282},
        {20.5, 4.0, -1.2665, 7.9159, 2.0733},
        {20.5, 8.0, -2.7780, 1.6524, 1.7108}};
    private IceDragonPathRegression() { }
    public static void run() {
        var whole = Course.WHOLE; Vector3d before = null;
        for (double t = 0; t <= 23; t += .25) {
            var head = IceDragonPath.head(t); yes(before == null || head.distance(before) < .55, "The head jumps at " + t); before = head; var b = new Body(t, whole, null); double[] a = new double[14], c = new double[14]; b.at(0, a); yes(new Vector3d(a[0], a[1], a[2]).distance(IceDragonPath.head(Math.min(t, whole.stop()))) < .05, "The body leaves the head at " + t);
            for (double d = .1; d < b.length; d += .1) { b.at(d, c); double step = Math.sqrt(Math.pow(a[0] - c[0], 2) + Math.pow(a[1] - c[1], 2) + Math.pow(a[2] - c[2], 2)); yes(step > 0 && step < .4 && Double.isFinite(step), "The body is torn at " + t + ", " + d + ": " + step); yes(Math.abs(c[3] * c[6] + c[4] * c[7] + c[5] * c[8]) < .1, "Its back is not across it at " + t); System.arraycopy(c, 0, a, 0, 14); }
            yes(Math.abs(IceDragonPath.length(t) - Math.min(IceDragonPath.LENGTH, 2.4 + 2.6 * t)) < 1e-9, "Length at " + t);
        }
        for (double t = 5; t <= 23; t++) { var head = IceDragonPath.head(t); yes(Math.abs(head.x) < 1e-9 && Math.abs(head.y - 1.5 - Math.min(13.5, t * .7)) < 1e-9, "Off the line of the rule at " + t); }
        for (double[] p : DRAWN) yes(IceDragonPath.spine(p[1], p[0], whole).distance(p[2], p[3], p[4]) < .02, "Not where it was drawn at " + p[0] + ", " + p[1] + ": " + IceDragonPath.spine(p[1], p[0], whole));
        double tail = 0, front = 0; for (double t = whole.stop(); t < whole.white(); t += .05) { if (IceDragonPath.light(t, IceDragonPath.LENGTH, whole) > .8) tail = t; if (IceDragonPath.light(t, 0, whole) > .5 && front == 0) front = t; }
        yes(tail > 0 && front > tail && front < whole.end(), "The light runs from the tail to the head: " + tail + ", " + front); yes(IceDragonPath.light(18, 3, whole) == 0 && IceDragonPath.light(22.2, 5, whole) > .7, "White only at the end");
        var wall = Course.wall(8); yes(wall.stop() == 8 && wall.end() == 9 && IceDragonPath.light(8.9, 5, wall) > .7 && Course.wall(40).equals(whole), "Wall: " + wall);
        var cut = Course.cut(6); yes(cut.stop() == 6 && cut.end() == 6 && IceDragonPath.light(6.5, 5, cut) == 0 && Course.cut(30).equals(whole), "Cut: " + cut);
        yes(IceDragonPath.jaw(10, new double[]{9.6}, 1, whole) < .45 * IceDragonPath.jaw(10, new double[0], 0, whole), "It does not bite"); yes(new Body(10, wall, new Vector3d(0, 0, 1.62)).at(2, new double[14])[13] <= 1, "Eyes");
        yes(IceDragonPath.inside(0, 14.9, 1.62, 18, whole) && IceDragonPath.inside(0, 14.9, 1.62, 60, whole) && IceDragonPath.inside(0, 9, 1.62, 10, whole), "Who is in the mouth is inside, and was when it broke");
        for (double t = 0; t < 30; t += .5) yes(!IceDragonPath.inside(4.5, 8, 1.62, t, whole) && !IceDragonPath.inside(0, -9, 1.62, t, whole) && !IceDragonPath.inside(0, 19, 1.62, t, whole) && !IceDragonPath.inside(-9.4, 7.6, 2.7, t, whole), "Who watches from the side, from behind the one who sent it or from beyond its reach is not inside, at " + t);
        yes(!IceDragonPath.inside(0, 14.9, 1.62, 60, Course.cut(6)) && !IceDragonPath.inside(0, 12, 1.62, 10, whole), "It had not come so far");
        yes(IceDragonPath.leaves(new double[]{-3, 5, 40, -1, 2}, 6, 16) == -1 && IceDragonPath.leaves(new double[]{-3, 5, 40, -1, 2, -9}, 6, 16) == 2, "The one that broke longest ago goes, and only when there are too many");
        yes(IceDragonPath.leaves(new double[]{-9, -8, -7, -6, -5, -4}, 6, 16) == -1 && IceDragonPath.leaves(new double[]{-9, -8, -7, -6, -5, 0}, 6, 16) == 5, "One that flies does not make room for another");
        var crowd = new double[16]; java.util.Arrays.fill(crowd, -5); yes(IceDragonPath.leaves(crowd, 6, 16) == 0, "There is an end to it");
        for (float side : new float[]{1, -1}) for (double t = .1; t < 19; t += .1) { var s = FrostChoreography.stance(FrostChoreography.DRAGON, t, side); yes(Double.isFinite(s.arm().lengthSqr() + s.item().lengthSqr() + s.body().lengthSqr()) && s.down() >= 0 && s.down() < .4, "Pose at " + t); double[] rest = {.56, -.52, -.72, 0, 1, 0}, hand = FrostChoreography.firstPerson(FrostChoreography.DRAGON, t, rest); yes(Double.isFinite(hand[0] + hand[1] + hand[2]) && (t < .9 || t > 12 || hand[1] >= -.34), "The hand sinks at " + t + ": " + hand[1]); }
    }
}
