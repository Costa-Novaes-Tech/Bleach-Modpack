package com.bleachmod.client.world.sewn;

import java.util.*;

/** The stitches that steps leave in the porcelain. Only numbers, so it can be tested without the game. */
public final class SewnSteps {
    /** Never more than this many, whoever walked; each lasts five seconds. */
    public static final int MOST = 24; public static final double LASTS = 100, GOING = 22, STRIDE = 1.35;
    /** {@code x, z}: its middle; {@code dx, dz}: the way that was walked, one block long; {@code joined}: the step before it belongs to the same walk. */
    public record Step(int who, double x, double z, double dx, double dz, double at, boolean joined) {
        /** 1 whole, 0 gone. */
        public double left(double now) { double age = now - at; return age < 0 || age >= LASTS ? 0 : age > LASTS - GOING ? (LASTS - age) / GOING : Math.min(1, age / 3); }
    }
    private record Last(double x, double z) { }
    private final ArrayDeque<Step> steps = new ArrayDeque<>(); private final Map<Integer, Last> last = new HashMap<>();

    /** Told every tick where somebody is. */
    public void walk(int who, double x, double z, boolean ground, double now) {
        var from = last.get(who); if (from == null) { last.put(who, new Last(x, z)); return; } double dx = x - from.x, dz = z - from.z, d = Math.hypot(dx, dz); if (d > 6) { last.put(who, new Last(x, z)); return; } // carried away, not walked
        if (d < STRIDE || !ground) return; boolean joined = d < STRIDE * 2 && steps.stream().anyMatch(s -> s.who == who && now - s.at < 14); steps.addLast(new Step(who, x, z, dx / d, dz / d, now, joined)); while (steps.size() > MOST) steps.removeFirst(); last.put(who, new Last(x, z));
    }
    public void expire(double now) { steps.removeIf(s -> now - s.at >= LASTS || now < s.at - 5); }
    public Collection<Step> all() { return steps; }
    public void clear() { steps.clear(); last.clear(); }
}
