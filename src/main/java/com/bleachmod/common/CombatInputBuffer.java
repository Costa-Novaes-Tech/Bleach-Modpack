package com.bleachmod.common;

/**
 * Deterministic 1-slot selective Action-RPG input buffer.
 * Queues a single player action pressed during the tail end of a recovery/busy window (up to 220 ms)
 * and consumes it on the very first ready frame so combos, dodges, and techniques never feel dropped.
 */
public final class CombatInputBuffer {
    public static final long BUFFER_WINDOW_MS = 220L;

    public enum Action {
        NONE,
        DODGE,
        TECHNIQUE_1,
        TECHNIQUE_2,
        TECHNIQUE_3,
        TECHNIQUE_4
    }

    public record Buffered(Action action, int forward, int left) {
        public static final Buffered EMPTY = new Buffered(Action.NONE, 0, 0);
        public boolean present() { return action != Action.NONE; }
    }

    private Action pending = Action.NONE;
    private int pendingForward = 0;
    private int pendingLeft = 0;
    private long expiresAtMs = 0L;

    public void queue(Action action, int forward, int left, long nowMs) {
        if (action == null || action == Action.NONE) return;
        this.pending = action;
        this.pendingForward = Integer.compare(forward, 0);
        this.pendingLeft = Integer.compare(left, 0);
        this.expiresAtMs = nowMs + BUFFER_WINDOW_MS;
    }

    public void clear() {
        this.pending = Action.NONE;
        this.pendingForward = 0;
        this.pendingLeft = 0;
        this.expiresAtMs = 0L;
    }

    public boolean hasPending(long nowMs) {
        if (pending == Action.NONE) return false;
        if (nowMs > expiresAtMs) {
            clear();
            return false;
        }
        return true;
    }

    /** Consumes and returns the buffered action when {@code readyNow} is true and within the buffer window. */
    public Buffered pollIfReady(boolean readyNow, long nowMs) {
        if (!hasPending(nowMs) || !readyNow) {
            return Buffered.EMPTY;
        }
        Buffered result = new Buffered(pending, pendingForward, pendingLeft);
        clear();
        return result;
    }
}
