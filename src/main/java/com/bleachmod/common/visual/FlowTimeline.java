package com.bleachmod.common.visual;

/**
 * Beats of every flow, in ticks from the cast. The server deals damage on the hits and the client makes a head arrive on them,
 * so both sides read this table and neither sends times. The order of the constants is part of the network protocol.
 */
public enum FlowTimeline {
    PETAL_STREAM(37, 57, 88, 14, 25, 36),
    /** The sweep takes six ticks and hurts each target when it gets there; the hit of this table is the one straight ahead. */
    PETAL_CUT(14, 28, 50, 10),
    PETAL_CONVERGENCE(12, 26, 98, 12, 32, 52),
    /** No hit: it protects from the first tick, and the petals close the wall as fast as they can. */
    PETAL_GUARD(0, 20, 84),
    /** Bankai: five sweeps of six ticks, twelve apart, after one wind-up. The hits of this table are the ones straight ahead. */
    PETAL_FIVE(62, 78, 124, 10, 22, 34, 46, 58),
    /** The garden: arms of petals run over the ground with the front of the warning, and who is hurt has a spring under the feet. The carpet stays until the server sends it home. */
    PETAL_GARDEN(11, 16, 260, 10),
    /** The garden blooms: a sphere closes around each captive on the first blow and shrinks on the others. A bloom with less time to wind up starts later in this table. */
    PETAL_BLOOM(77, 77, 114, 16, 36, 56, 76);

    /** Tick when the cut starts to sweep, after its wind-up. Up to here it follows the look of the caster. */
    public static final int CUT_SWEEP = 8;

    /** The petals of the Bankai belong to the ground: they rise from it and rest on it, and never go to the hand. */
    public boolean settles() { return this == PETAL_FIVE; }
    /** The blow comes out of the ground under each one, wherever they are: there is no head that lands it. */
    public boolean area() { return this == PETAL_GARDEN || this == PETAL_BLOOM; }
    /** Vanilla ignores equal damage inside ten ticks: hits on the same target are never closer than this. */
    public static final int MIN_HIT_GAP = 11;
    private static final FlowTimeline[] ALL = values();
    /** Last tick that holds the attack, last tick of the body pose, and tick when nothing is left on screen. */
    public final int lock, pose, end;
    private final int[] hits;

    FlowTimeline(int lock, int pose, int end, int... hits) { this.lock = lock; this.pose = pose; this.end = end; this.hits = hits; }
    /** Index of the last hit due by this tick, or -1: a service tick that comes late still owes it. */
    public int due(int age) { int k = -1; for (int i = 0; i < hits.length; i++) if (hits[i] <= age) k = i; return k; }
    public int hits() { return hits.length; }
    public int hit(int index) { return hits[index]; }
    /** Index of the hit that lands on this tick, or -1. */
    public int hitAt(int age) { for (int i = 0; i < hits.length; i++) if (hits[i] == age) return i; return -1; }
    /** Null for an unknown id. */
    public static FlowTimeline byId(int id) { return id < 0 || id >= ALL.length ? null : ALL[id]; }
}
