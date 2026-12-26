package com.bleachmod.common.visual;

/**
 * Where the drawn weapon of a story boss is at every moment of its attack, in logical attack ticks. The damage, its tick and its area belong to the entity; this only follows them.
 * No client class here: the tests walk the same arithmetic the player sees. Bearings are degrees from the locked facing, positive to the right hand of the boss.
 */
public final class BossStrike {
    /** Length of Zabimaru closed, in blocks. */
    public static final double CLOSED = 1.25;
    private BossStrike() { }

    /** Length of the segmented blade in a straight lash: it creeps, then snaps to the end of the strip on the tick of the damage, rings, and comes back. */
    public static double whip(double t, double hit, double reach) {
        if (t < hit) { double u = clamp((t - hit + 2) / 2); return CLOSED + (reach - CLOSED) * Math.pow(u, 2.8); }
        return CLOSED + (reach - CLOSED) * (1 - smooth((t - hit - 2.5) / 9));
    }
    /** While the point flies out it leaves a streak: from the moment the blade has left the raised sword until it stops at the end of the strip. */
    public static boolean lashing(double t, double hit) { return t > hit - .9 && t <= hit + .1; }
    /** Sideways swing of the blade so far along it (0 hand, 1 tip), in blocks: slack while it flies, straight on the hit, loose again on the way home. */
    public static double wave(double t, double hit, double along) {
        double out = t < hit ? .55 * clamp(t - hit + 2) * clamp((hit - t) / 1.2) : .5 * smooth((t - hit) / 5) * (1 - smooth((t - hit - 7) / 5));
        return out * Math.sin(along * 9 - (t - hit) * 1.1) * Math.sin(Math.PI * Math.min(1, along * 1.1));
    }

    /** Half a circle in less than two ticks around the damage, so nobody in it is ever more than a tick away from the blade. */
    private static final double SWING = .9;
    /** Length in a sweep: it opens beside the boss, on the edge of the area, and never behind him. */
    public static double reach(double t, double hit, double radius) { return CLOSED + (radius - CLOSED) * (t < hit ? smooth((t - hit + 3.2) / 2.2) : 1 - smooth((t - hit - 2.5) / 8)); }
    /** Bearing of the blade so far along it. The far end is dragged a little behind the hand. */
    public static double bearing(double t, double hit, double degrees, double along) {
        double half = degrees / 2, u = clamp((t - .12 * along - hit + SWING) / (2 * SWING)); return half - degrees * (u + (smooth(u) - u) * .5);
    }

    public static final int CLAWS = 4;
    /** Bearing of the hand, and of its four claw marks, through a rake. */
    public static double claw(double t, double hit, double degrees) { return bearing(t, hit, degrees, 0); }
    /** Outer end of each claw mark; the last one is on the edge of the area. */
    public static double clawRadius(int claw, double reach) { return reach * (.40 + .60 * claw / (CLAWS - 1)); }
    /** Height of the claws: they come down across the body. */
    public static double clawHeight(double t, double hit) { return 1.75 - 1.05 * clamp((t - hit + SWING) / (2 * SWING)); }
    /** From which tick to which the weapon cuts, around the damage. */
    public static boolean cutting(double t, double hit) { return t > hit - SWING - .1 && t < hit + SWING + .25; }

    /**
     * The attack clock of the entity advances in whole ticks and reaches the client a little early or late. This one never jumps nor goes back: it runs on its own and leans towards the synced value.
     * {@code since}: ticks since that value was first seen.
     */
    public static double follow(double t, double dt, int synced, double since) {
        double off = synced + Math.min(1, since) - t; if (Math.abs(off) > 3) return Math.max(t, synced); return t + dt * Math.max(.25, Math.min(1.75, 1 + off * .6));
    }

    public static double smooth(double u) { u = clamp(u); return u * u * (3 - 2 * u); }
    private static double clamp(double u) { return Math.max(0, Math.min(1, u)); }
}
