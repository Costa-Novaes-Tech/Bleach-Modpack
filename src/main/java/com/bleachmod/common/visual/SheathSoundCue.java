package com.bleachmod.common.visual;

/** Pure: when an observed carry state change deserves a draw or sheathe sound. */
public final class SheathSoundCue {
    /** A new state must hold this long, so server packets in flight or a scrolling wheel stay silent. */
    public static final int SETTLE_TICKS = 2;

    public enum Cue { NONE, DRAW, SHEATHE }

    private int state = -1, candidate = -1, held;
    private String identity = "";

    /** Call once per tick. Never cues on first sight, identity change or gaining/losing the weapon. */
    public Cue update(int next, String id) {
        if (state < 0 || !identity.equals(id)) {
            state = candidate = next;
            identity = id;
            return Cue.NONE;
        }
        held = next == candidate ? held + 1 : 1;
        candidate = next;
        if (next == state || held < SETTLE_TICKS) return Cue.NONE;
        int previous = state;
        state = next;
        if (previous == 1 && next >= 2) return Cue.DRAW;
        if (previous >= 2 && next == 1) return Cue.SHEATHE;
        return Cue.NONE;
    }
}
