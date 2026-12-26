package com.bleachmod.client.order;

/** Pure numbers of the weak Reiatsu signal and of the order HUD. */
public final class OrderSignal {
    /** Within this many blocks the fan closes into a point. */
    public static final double POINT_RANGE = 12;
    public static final double MAX_HALF_ANGLE = 50;

    private OrderSignal() {}

    /** Half angle (degrees) of the direction fan; 0 means a point. Never shrinks as the distance grows. */
    public static double fanHalfAngle(double distance) {
        if (distance <= POINT_RANGE) return 0;
        return Math.min(MAX_HALF_ANGLE, 6 + (distance - POINT_RANGE) * 0.3);
    }

    /** "Hot and cold": ticks per pulse, shorter the closer the player is. */
    public static int pulsePeriod(double distance) {
        return (int) Math.max(8, Math.min(40, 8 + distance / 4));
    }

    /** Stopwatch text of a remaining time in ticks, never a clock time: 1800 -> "1:30". */
    public static String countdown(long ticks) {
        long seconds = (Math.max(0, ticks) + 19) / 20;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    /** Plus chain interpolated between syncs. */
    public static int chainTicks(int synced, long sinceSync) {
        return (int) Math.max(0, synced - Math.max(0, sinceSync));
    }
}
