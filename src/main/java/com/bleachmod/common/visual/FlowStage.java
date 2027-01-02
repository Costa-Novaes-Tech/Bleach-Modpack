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

    /** See {@link FlowPath#FACE}. The owner of the stage moves the first two places, turns the direction, and calls {@link #hilt()}. */
    public final double[] anchor = new double[FlowPath.ANCHORS];
    /** Flat distance from the caster to the aim when it was cast, never under four blocks. */
    public final double distance;
    /** The viewer is the caster, in first person: gather low, to the sides and in front. */
    public final boolean firstPerson;
    public final List<Body> bodies = new ArrayList<>(3);

    public FlowStage(double ox, double oy, double oz, double tx, double ty, double tz, boolean firstPerson) {
        anchor[0] = ox; anchor[1] = oy; anchor[2] = oz; anchor[3] = tx; anchor[4] = ty; anchor[5] = tz; this.firstPerson = firstPerson; anchor[FlowPath.FACE + 1] = 1;
        double dx = tx - ox, dz = tz - oz; face(dx, dz); distance = Math.max(4, Math.sqrt(dx * dx + dz * dz)); reach(Math.sqrt(dx * dx + dz * dz)); hilt();
    }
    /** Turns the stage. A direction too short to mean anything keeps the last one. */
    public void face(double dx, double dz) { double l = Math.sqrt(dx * dx + dz * dz); if (l < .03) return; anchor[FlowPath.FACE] = dx / l; anchor[FlowPath.FACE + 1] = dz / l; }
    /** How far the sweeps go: one through the target, the other through the rest of the range. */
    public void reach(double distance) { double r = Math.max(1.8, Math.min(7.2, distance)); anchor[FlowPath.SCALE] = r; anchor[FlowPath.SCALE + 1] = r < 5.5 ? r + 2.3 : r - 2.3; }
    public void hilt() {
        double fx = anchor[FlowPath.FACE], fz = anchor[FlowPath.FACE + 1];
        anchor[6] = anchor[0] + fx * FlowPath.HILT_AHEAD + fz * FlowPath.HILT_LEFT; anchor[7] = anchor[1] + FlowPath.HILT_UP; anchor[8] = anchor[2] + fz * FlowPath.HILT_AHEAD - fx * FlowPath.HILT_LEFT;
    }

    public FlowPath body(double radius, double length, int pieces, double born) { return add(new FlowPath(born, anchor, false), radius, length, pieces); }
    /** A body that moves and turns with the caster. */
    public FlowPath carried(double radius, double length, int pieces, double born) { return add(new FlowPath(born, anchor, true), radius, length, pieces); }
    private FlowPath add(FlowPath path, double radius, double length, int pieces) { bodies.add(new Body(path, radius, length, pieces)); return path; }
    /** Offsets are ahead, to the caster's left, and up. */
    public void owner(FlowPath p, double t, double ahead, double left, double up) { p.knot(t, FlowPath.OWNER, ahead, left, up); }
    public void target(FlowPath p, double t, double ahead, double left, double up) { p.knot(t, FlowPath.TARGET, ahead, left, up); }
    public void hilt(FlowPath p, double t) { if (p.carried) p.knot(t, FlowPath.OWNER, FlowPath.HILT_AHEAD, FlowPath.HILT_LEFT, FlowPath.HILT_UP); else p.knot(t, FlowPath.HILT, 0, 0, 0); }
    /** On the sweep: an angle from straight ahead, positive to the left, at the reach of the target or at the other one. */
    public void sweep(FlowPath p, double t, boolean far, double degrees, double part, double up) { double a = Math.toRadians(degrees); p.knot(t, far ? FlowPath.FAR : FlowPath.REACH, Math.cos(a) * part, Math.sin(a) * part, up); }
}
