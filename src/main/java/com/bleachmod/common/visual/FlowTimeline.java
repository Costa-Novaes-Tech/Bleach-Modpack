package com.bleachmod.common.visual;

/**
 * Beats of every flow, in ticks from the cast. The server deals damage on the hits and the client makes a head arrive on them,
 * so both sides read this table and neither sends times. The order of the constants is part of the network protocol.
 */
public enum FlowTimeline {
    PETAL_STREAM(37, 57, 88, 14, 25, 36);

    /** Vanilla ignores equal damage inside ten ticks: hits on the same target are never closer than this. */
    public static final int MIN_HIT_GAP = 11;
    private static final FlowTimeline[] ALL = values();
    /** Last tick that holds the attack, last tick of the body pose, and tick when nothing is left on screen. */
    public final int lock, pose, end;
    private final int[] hits;

    FlowTimeline(int lock, int pose, int end, int... hits) { this.lock = lock; this.pose = pose; this.end = end; this.hits = hits; }
    public int hits() { return hits.length; }
    public int hit(int index) { return hits[index]; }
    /** Index of the hit that lands on this tick, or -1. */
    public int hitAt(int age) { for (int i = 0; i < hits.length; i++) if (hits[i] == age) return i; return -1; }
    /** Null for an unknown id. */
    public static FlowTimeline byId(int id) { return id < 0 || id >= ALL.length ? null : ALL[id]; }
}
