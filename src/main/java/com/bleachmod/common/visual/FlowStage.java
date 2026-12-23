package com.bleachmod.common.visual;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a flow is staged: the anchors its knots hang from, the direction of the cast, and the bodies the choreography adds.
 * Free of client classes, so the tests walk the same curves the player sees.
 */
public final class FlowStage {
    /** One body: thickness and length in blocks, and how many pieces ride on it. */
    public record Body(FlowPath path, double radius, double length, int pieces) { }

    /** x y z of the caster's feet, of the target's chest, and of the hilt. The owner of the stage moves the first two and calls {@link #hilt()}. */
    public final double[] anchor = new double[9];
    /** Flat distance from the caster to the aim, never under four blocks. */
    public final double distance;
    /** The viewer is the caster, in first person: gather low and in front. */
    public final boolean firstPerson;
    public final List<Body> bodies = new ArrayList<>(3);
    private final double fx, fz, lx, lz;

    public FlowStage(double ox, double oy, double oz, double tx, double ty, double tz, boolean firstPerson) {
        anchor[0] = ox; anchor[1] = oy; anchor[2] = oz; anchor[3] = tx; anchor[4] = ty; anchor[5] = tz; this.firstPerson = firstPerson;
        double dx = tx - ox, dz = tz - oz, l = Math.sqrt(dx * dx + dz * dz);
        if (l < .03) { fx = 0; fz = 1; } else { fx = dx / l; fz = dz / l; }
        lx = fz; lz = -fx; distance = Math.max(4, l); hilt();
    }
    public void hilt() { anchor[6] = anchor[0] + fx * .55 - lx * .36; anchor[7] = anchor[1] + 1.12; anchor[8] = anchor[2] + fz * .55 - lz * .36; }

    public FlowPath body(double radius, double length, int pieces, double born) { var path = new FlowPath(born, anchor); bodies.add(new Body(path, radius, length, pieces)); return path; }
    /** Offsets are ahead, to the caster's left, and up. */
    public void owner(FlowPath p, double t, double ahead, double left, double up) { p.knot(t, FlowPath.OWNER, fx * ahead + lx * left, up, fz * ahead + lz * left); }
    public void target(FlowPath p, double t, double ahead, double left, double up) { p.knot(t, FlowPath.TARGET, fx * ahead + lx * left, up, fz * ahead + lz * left); }
    public void hilt(FlowPath p, double t) { p.knot(t, FlowPath.HILT, 0, 0, 0); }
}
