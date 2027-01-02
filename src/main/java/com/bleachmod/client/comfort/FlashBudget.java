package com.bleachmod.client.comfort;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/**
 * Single gate for screen flashes: at most three in any moving one second window, whatever the options
 * (WCAG 2.3.1). The core is free of Minecraft types so it can be tested with an explicit clock.
 */
public final class FlashBudget {
    public static final int LIMIT = 3;
    public static final long WINDOW_MS = 1000;
    /** A continuous flash starts above this level and ends when it falls back to it. */
    public static final float THRESHOLD = .05F;
    /** A key not asked about for this long has ended, even if its caller never reported the fall. */
    private static final long STALE_MS = 500;
    private static final FlashBudget SHARED = new FlashBudget();

    private static final class Episode {
        final boolean admitted;
        long seen;
        Episode(boolean admitted, long seen) { this.admitted = admitted; this.seen = seen; }
    }

    private final ArrayDeque<Long> admitted = new ArrayDeque<>();
    private final Map<Object, Episode> episodes = new HashMap<>();

    /** Takes one of the three places of the current window; false for the fourth flash. */
    public boolean admit(long nowMs) {
        while (!admitted.isEmpty() && nowMs - admitted.peekFirst() >= WINDOW_MS) admitted.removeFirst();
        if (admitted.size() >= LIMIT) return false;
        admitted.addLast(nowMs);
        return true;
    }

    /**
     * Level to draw this frame for the flash identified by {@code key}. One episode asks for a place once
     * and keeps the answer until it ends. Callers report every frame, including the fall to zero.
     */
    public float level(Object key, float raw, long nowMs, float strength) {
        float wanted = Math.max(0F, raw);
        if (wanted <= THRESHOLD) {
            episodes.remove(key);
            return wanted * strength;
        }
        if (strength <= 0F) return 0F;
        Episode episode = episodes.get(key);
        if (episode == null || nowMs - episode.seen > STALE_MS) {
            episodes.values().removeIf(old -> nowMs - old.seen > STALE_MS);
            episode = new Episode(admit(nowMs), nowMs);
            episodes.put(key, episode);
        }
        episode.seen = nowMs;
        return episode.admitted ? wanted * strength : 0F;
    }

    public int tracked() { return episodes.size(); }

    public void clear() {
        admitted.clear();
        episodes.clear();
    }

    /** Shared budget with the player's flash option applied. */
    public static float level(Object key, float raw) {
        return SHARED.level(key, raw, System.nanoTime() / 1_000_000L, VisualComfort.flash());
    }

    static void reset() { SHARED.clear(); }
}
