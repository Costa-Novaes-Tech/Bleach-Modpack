package com.bleachmod.client.model;

import net.minecraft.world.phys.Vec3;

/**
 * Deterministic two-scale wind and localized desynchronized gust sampler.
 * Driven strictly by absolute scene age (ticks + partialTicks) and actorSeed.
 * Zero per-frame random calls; supports exact late-observer state reconstruction.
 */
public final class RyujinSmokeV21Wind {
    // Non-harmonic prime periods in ticks per region so sides never pulse in sync
    private static final double[] REGION_PERIODS = {41.0, 47.0, 53.0, 59.0, 67.0, 71.0, 43.0, 61.0};
    private static final double[] REGION_PHASES = {0.13, 0.41, 0.77, 0.29, 0.63, 0.89, 0.52, 0.07};

    private RyujinSmokeV21Wind() {}

    public static double smoothstep(double e0, double e1, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - e0) / (e1 - e0)));
        return t * t * (3.0 - 2.0 * t);
    }

    /**
     * Asymmetric gust pulse in [0, 1] for a specific anatomical region:
     * fast acceleration (~2.5 ticks) followed by smooth relaxation (~6.5 ticks).
     */
    public static double regionGust(double ageTicks, int actorSeed, int regionId, boolean gustEnabled) {
        if (!gustEnabled || !Double.isFinite(ageTicks) || ageTicks < 0.0) return 0.0;
        int idx = Math.floorMod(regionId, REGION_PERIODS.length);
        double period = REGION_PERIODS[idx];
        double seedOffset = (Math.floorMod(actorSeed, 97) * 0.371 + REGION_PHASES[idx]) * period;
        double localTick = (ageTicks + seedOffset) % period;
        if (localTick < 0.0) localTick += period;
        if (localTick > 10.5) return 0.0;
        double attack = smoothstep(0.0, 2.5, localTick);
        double decay = 1.0 - smoothstep(2.5, 10.5, localTick);
        return attack * decay;
    }

    /**
     * Evaluates deterministic 3D displacement in pixel-units of the skull/patch.
     * Scale 1: slow continuous laminar updraft curving backward & up over the crown.
     * Scale 2: localized gust expansion & shear lateral deflection.
     */
    public static Vec3 displacement(double ageTicks, int actorSeed, int regionId, double u, double v, boolean driftOn, boolean gustOn) {
        double tSec = ageTicks * 0.05;
        double seed = Math.floorMod(actorSeed, 97) * 0.317 + regionId * 1.43;

        Vec3 drift = Vec3.ZERO;
        if (driftOn) {
            double swirlX = Math.sin(tSec * 1.15 + v * 3.1 + seed) * 1.15 + Math.cos(tSec * 0.65 + u * 2.4) * 0.55;
            double riseY = 0.85 * Math.sin(tSec * 0.95 + u * 2.8 + seed) + 1.35 * v;
            double sweepZ = Math.cos(tSec * 0.85 + v * 2.6 + seed * 0.8) * 1.10 + 0.95 * v;
            drift = new Vec3(swirlX, riseY, sweepZ);
        }

        Vec3 gust = Vec3.ZERO;
        double g = regionGust(ageTicks, actorSeed, regionId, gustOn);
        if (g > 0.001) {
            double dirSign = (regionId % 2 == 0) ? 1.0 : -1.0;
            double burstOut = g * (2.6 + 1.2 * Math.sin(v * Math.PI));
            double burstUp = g * (2.2 + 1.4 * v);
            double burstShear = g * dirSign * (1.8 * Math.cos(u * Math.PI + seed));
            gust = new Vec3(burstShear, burstUp, burstOut);
        }

        return drift.add(gust);
    }
}
