package com.bleachmod.common.posture;

/** Pure rules of the combat bar: slot state, cooldown interpolation, refusal repeat, flip timing and geometry. */
public final class SlotStatus {
    /** Declared in priority order: the first that applies wins. */
    public enum State { EMPTY, LOCKED, BUY, CONTINUATION, IN_USE, COOLDOWN, NO_ENERGY, BUSY, READY }

    public record Input(boolean defined, boolean available, boolean bought, boolean formUnlocked, int cooldownTicks,
                        float reiatsu, float cost, boolean inUse, boolean continuation, boolean busy) { }

    private SlotStatus() { }

    public static State of(Input in) {
        if (!in.defined()) return State.EMPTY;
        if (!in.formUnlocked() || !in.available()) return State.LOCKED;
        if (!in.bought()) return State.BUY;
        if (in.continuation()) return State.CONTINUATION;
        if (in.inUse()) return State.IN_USE;
        if (in.cooldownTicks() > 0) return State.COOLDOWN;
        if (in.reiatsu() < in.cost()) return State.NO_ENERGY;
        return in.busy() ? State.BUSY : State.READY;
    }

    /** Smooths a cooldown that the server only sends every few ticks. Time is in client ticks. */
    public static final class Cooldown {
        public static final int SYNC_TICKS = 4;
        private int raw, peak;
        private double at;

        /** True when the cooldown has just ended. */
        public boolean update(int ticks, double now) {
            ticks = Math.max(0, ticks);
            if (ticks == raw) return false;
            boolean finished = raw > 0 && ticks == 0;
            raw = ticks;
            at = now;
            peak = ticks == 0 ? 0 : Math.max(peak, ticks);
            return finished;
        }

        public double remaining(double now) {
            return raw == 0 ? 0 : Math.max(1, raw - Math.max(0, Math.min(SYNC_TICKS, now - at)));
        }

        /** Whole seconds, with a tenth in the last one; null when over. */
        public String label(double now) {
            double left = remaining(now);
            if (left <= 0) return null;
            return left > 20 ? Integer.toString((int) Math.ceil(left / 20)) : String.format(java.util.Locale.ROOT, "%.1f", left / 20);
        }

        /** Share of the curtain still down, against the largest value seen since the cooldown began. */
        public float fraction(double now) {
            return peak == 0 ? 0 : (float) Math.min(1, remaining(now) / peak);
        }
    }

    /** Whole seconds, with one decimal in the last one. */
    public static String cooldownLabel(double ticks) {
        return ticks >= 20 ? Integer.toString((int) Math.ceil(ticks / 20))
                : String.format(java.util.Locale.ROOT, "%.1f", Math.ceil(ticks / 2) / 10);
    }

    public static final long REPEAT_MS = 500;

    /** The same refusal again too soon: no new sound nor text. */
    public static boolean repeats(int lastSlot, Object lastReason, long lastMs, int slot, Object reason, long ms) {
        return lastSlot == slot && lastReason == reason && ms - lastMs < REPEAT_MS;
    }

    public static final long FLIP_MS = 600, FADE_MS = 150;

    /** showNew: which face is up; width: horizontal squash (1 = flat); turning: this slot is mid-flip. */
    public record Flip(boolean showNew, float width, boolean turning) { }

    /** One slot every 0.1 s, left to right, or right to left when sealing. */
    public static Flip flip(long elapsedMs, int index, boolean reverse) {
        float p = (elapsedMs - 50 - 100L * (reverse ? 3 - index : index)) / 100F;
        if (p <= 0) return new Flip(false, 1, false);
        if (p >= 1) return new Flip(true, 1, false);
        return new Flip(p >= .5F, Math.max(.08F, Math.abs(1 - 2 * p)), true);
    }

    /** Horizontal geometry in GUI pixels; the F slot only takes room once a spell exists. */
    public record Layout(int screenWidth, boolean kido) {
        public static final int SLOT = 28, STEP = 34;

        /** Size of the drawn bar: with room for the Kido slot it takes at most 56% of the screen, never below 80%. */
        public float scale() {
            return Math.max(.8F, Math.min(1F, screenWidth * .56F / (new Layout(screenWidth, true).right() - left())));
        }

        /** Left edge of slot 1: slots and items are centred together. */
        public int slotsLeft() { return (screenWidth - span()) / 2; }
        public int slotX(int index) { return slotsLeft() + index * STEP; }
        public int left() { return slotsLeft(); }
        public int kidoX() { return slotsLeft() + 143; }
        public boolean beltShown() { return screenWidth >= 340; }
        public boolean beltFramed() { return screenWidth >= 400; }
        public int beltX() { return slotsLeft() + beltOffset(); }
        private int beltOffset() { return 143 + (kido ? STEP + 4 : 0); }
        public int beltStep() { return beltFramed() ? 18 : 14; }
        public int right() { return slotsLeft() + span(); }
        private int span() {
            if (beltShown()) return beltOffset() + 5 * beltStep() - (beltFramed() ? 1 : 2);
            return kido ? 143 + SLOT : 3 * STEP + SLOT;
        }
    }
}
