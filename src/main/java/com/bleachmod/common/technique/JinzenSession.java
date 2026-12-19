package com.bleachmod.common.technique;

import java.util.Random;

/**
 * Phase 1.4 g2: the timing of one Jinzen (meditation) attempt. Pure server logic: no Minecraft world access, the caller
 * passes the current tick and the {@link Random}, so GameTests drive it deterministically.
 * <p>
 * A plain meditation only has to be held for {@link #HOLD_TICKS}. The focus test (first entry) lasts {@link #TEST_TICKS}
 * and brings {@link #NOISE_COUNT} noises; each opens a {@link #WINDOW_TICKS} window in which exactly one response
 * (a left click) is expected. A missed window or a click outside a window breaks the concentration.
 */
public final class JinzenSession {
    /** Plain meditation: 5 s. */
    public static final int HOLD_TICKS = 100;
    /** Focus test: 11 s. */
    public static final int TEST_TICKS = 220;
    public static final int NOISE_COUNT = 3;
    /** Response window after a noise: 0.7 s. */
    public static final int WINDOW_TICKS = 14;
    /** Extra ticks the server accepts after the window, so network latency never fails an honest click. */
    public static final int LATENCY_SLACK_TICKS = 4;
    /** Quiet time at the start (before the first noise) and at the end (after the last window). */
    public static final int QUIET_TICKS = 30;
    /** Damage taken within this many ticks blocks the start (3 s). */
    public static final int DAMAGE_GRACE_TICKS = 60;
    /** Horizontal displacement (blocks, squared) from the start position that cancels the meditation. */
    public static final double MOVE_LIMIT_SQ = 0.35 * 0.35;
    /** Horizontal speed (blocks per tick, squared) above which the player counts as moving at the start. */
    public static final double START_SPEED_SQ = 0.0025;

    public enum State { RUNNING, PASSED, BROKEN, CANCELLED }

    private final boolean focusTest;
    private final long startTick;
    private final int duration;
    private final int[] noiseTicks;
    private final boolean[] answered;
    private State state = State.RUNNING;

    public JinzenSession(boolean focusTest, long startTick, Random random) {
        this.focusTest = focusTest;
        this.startTick = startTick;
        this.duration = focusTest ? TEST_TICKS : HOLD_TICKS;
        this.noiseTicks = new int[focusTest ? NOISE_COUNT : 0];
        this.answered = new boolean[noiseTicks.length];
        // One noise per equal slice of the loud part of the test, at a random offset inside its slice.
        int loud = duration - 2 * QUIET_TICKS;
        int slice = noiseTicks.length == 0 ? 0 : loud / noiseTicks.length;
        for (int i = 0; i < noiseTicks.length; i++)
            noiseTicks[i] = QUIET_TICKS + i * slice + random.nextInt(Math.max(1, slice - WINDOW_TICKS - LATENCY_SLACK_TICKS));
    }

    public boolean focusTest() { return focusTest; }
    public long startTick() { return startTick; }
    public int duration() { return duration; }
    public State state() { return state; }
    public boolean running() { return state == State.RUNNING; }
    public int noiseCount() { return noiseTicks.length; }
    public int noiseTick(int index) { return noiseTicks[index]; }
    public boolean answered(int index) { return answered[index]; }

    public int elapsed(long now) { return (int) Math.max(0, now - startTick); }

    public float progress(long now) { return Math.min(1.0F, elapsed(now) / (float) duration); }

    /** Index of the noise whose response window is open at {@code now}, or -1. */
    public int openWindow(long now) {
        int t = elapsed(now);
        for (int i = 0; i < noiseTicks.length; i++) if (t >= noiseTicks[i] && t <= noiseTicks[i] + WINDOW_TICKS) return i;
        return -1;
    }

    /** True exactly on the tick a noise starts (the warning: sound, subtitle and ring pulse). */
    public int noiseStartingAt(long now) {
        int t = elapsed(now);
        for (int i = 0; i < noiseTicks.length; i++) if (t == noiseTicks[i]) return i;
        return -1;
    }

    /** Advances the session to {@code now}: breaks on an unanswered window, passes when the time is up. */
    public State tick(long now) {
        if (state != State.RUNNING) return state;
        int t = elapsed(now);
        for (int i = 0; i < noiseTicks.length; i++)
            if (!answered[i] && t > noiseTicks[i] + WINDOW_TICKS + LATENCY_SLACK_TICKS) { state = State.BROKEN; return state; }
        if (t >= duration) state = State.PASSED;
        return state;
    }

    /** The player clicked at {@code now}. Inside an open window it answers it; anywhere else it breaks the concentration. */
    public State respond(long now) {
        if (state != State.RUNNING || !focusTest) return state; // A plain meditation ignores clicks.
        int t = elapsed(now);
        for (int i = 0; i < noiseTicks.length; i++) {
            if (t >= noiseTicks[i] && t <= noiseTicks[i] + WINDOW_TICKS + LATENCY_SLACK_TICKS) {
                answered[i] = true; // A second click inside the same window is harmless.
                return state;
            }
        }
        state = State.BROKEN;
        return state;
    }

    public void cancel() { if (state == State.RUNNING) state = State.CANCELLED; }
}
