package com.bleachmod.client.input;

/**
 * Deterministic temporal state machine for directional double-tap Shunpo input.
 * <p>
 * Boundary rule: inclusive 300 ms window ({@code elapsed >= 0 && elapsed <= DOUBLE_TAP_WINDOW_MS}).
 * Independent of Minecraft/GLFW so both {@code ClientForgeEvents} and offline regression tests
 * execute the exact same state machine with an injected clock.
 */
public final class ShunpoInputTracker {
    /**
     * Inclusive maximum elapsed milliseconds between tap 1 and tap 2.
     * At 300 ms, tap 2 triggers once; at 301 ms, tap 1 expires and tap 2 primes a new pair.
     */
    public static final long DOUBLE_TAP_WINDOW_MS = 300L;

    public enum Direction {
        FORWARD,
        BACK,
        LEFT,
        RIGHT
    }

    public record InputVector(int forward, int left) {
        public static final InputVector ZERO = new InputVector(0, 0);

        public boolean isTriggered() {
            return forward != 0 || left != 0;
        }
    }

    private static final class DirectionSlot {
        private boolean primed;
        private long lastTapMs;
        private boolean wasDown;

        boolean sample(boolean isDown, boolean isRepeat, long nowMs) {
            if (!isDown) {
                wasDown = false;
                return false;
            }
            if (isRepeat || wasDown) {
                wasDown = true;
                return false;
            }
            wasDown = true;
            long elapsed = nowMs - lastTapMs;
            if (primed && elapsed >= 0L && elapsed <= DOUBLE_TAP_WINDOW_MS) {
                primed = false;
                lastTapMs = 0L;
                return true;
            }
            primed = true;
            lastTapMs = nowMs;
            return false;
        }

        void cancelOpposite(boolean isDown) {
            primed = false;
            lastTapMs = 0L;
            wasDown = isDown;
        }

        void reset() {
            primed = false;
            lastTapMs = 0L;
            wasDown = false;
        }
    }

    private final DirectionSlot forwardSlot = new DirectionSlot();
    private final DirectionSlot backSlot = new DirectionSlot();
    private final DirectionSlot leftSlot = new DirectionSlot();
    private final DirectionSlot rightSlot = new DirectionSlot();

    /**
     * Polls current directional key states against an injected monotonic millisecond clock.
     */
    public InputVector sample(
            boolean screenOpen,
            boolean windowActive,
            boolean forwardDown,
            boolean backDown,
            boolean leftDown,
            boolean rightDown,
            long nowMs
    ) {
        return sample(
                screenOpen,
                windowActive,
                forwardDown,
                backDown,
                leftDown,
                rightDown,
                false,
                false,
                false,
                false,
                nowMs
        );
    }

    /**
     * Polls directional key states with explicit OS/GLFW repeat flags against an injected clock.
     */
    public InputVector sample(
            boolean screenOpen,
            boolean windowActive,
            boolean forwardDown,
            boolean backDown,
            boolean leftDown,
            boolean rightDown,
            boolean forwardRepeat,
            boolean backRepeat,
            boolean leftRepeat,
            boolean rightRepeat,
            long nowMs
    ) {
        if (screenOpen || !windowActive) {
            reset();
            return InputVector.ZERO;
        }
        int forward = sampleAxis(forwardSlot, backSlot, forwardDown, backDown, forwardRepeat, backRepeat, nowMs);
        int left = sampleAxis(leftSlot, rightSlot, leftDown, rightDown, leftRepeat, rightRepeat, nowMs);
        return (forward == 0 && left == 0) ? InputVector.ZERO : new InputVector(forward, left);
    }

    /**
     * Clears held key states and tap timestamps across all directions.
     */
    public void reset() {
        forwardSlot.reset();
        backSlot.reset();
        leftSlot.reset();
        rightSlot.reset();
    }

    public boolean isPrimed(Direction direction) {
        return slot(direction).primed;
    }

    public long lastTapMs(Direction direction) {
        return slot(direction).lastTapMs;
    }

    public boolean isDown(Direction direction) {
        return slot(direction).wasDown;
    }

    private static int sampleAxis(
            DirectionSlot positiveSlot,
            DirectionSlot negativeSlot,
            boolean positiveDown,
            boolean negativeDown,
            boolean positiveRepeat,
            boolean negativeRepeat,
            long nowMs
    ) {
        if (positiveDown && negativeDown) {
            positiveSlot.cancelOpposite(true);
            negativeSlot.cancelOpposite(true);
            return 0;
        }
        boolean positiveTriggered = positiveSlot.sample(positiveDown, positiveRepeat, nowMs);
        boolean negativeTriggered = negativeSlot.sample(negativeDown, negativeRepeat, nowMs);
        return (positiveTriggered ? 1 : 0) - (negativeTriggered ? 1 : 0);
    }

    private DirectionSlot slot(Direction direction) {
        return switch (direction) {
            case FORWARD -> forwardSlot;
            case BACK -> backSlot;
            case LEFT -> leftSlot;
            case RIGHT -> rightSlot;
        };
    }
}
