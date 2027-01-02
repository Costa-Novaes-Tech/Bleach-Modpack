package com.bleachmod.client.world;

import java.util.function.Consumer;

/**
 * When and where one body moves the still water: a wave for each foot that comes down, a great one for a fall, and one at each end of a leap too fast to
 * see. Only what every client already knows of a body, and free of Minecraft types so that it can be tested.
 */
public final class MirrorSteps {
    /** Half a turn of the legs, in the units of the walk animation: one foot comes down. */
    public static final double STRIDE = Math.PI / .6662;
    /** Blocks in a single tick that nobody walks nor falls sideways. */
    public static final double BLINK = 1.1;
    private static final double AHEAD = .32, ASIDE = .13;
    /** {@code reach} in blocks, {@code life} in ticks. {@code dx, dz} is the way of the body, of length one, or nothing. */
    public record Wave(double x, double z, double reach, int life, double dx, double dz) { }

    private boolean known, grounded = true, leaping; private double x, z, top; private long steps; private int count;
    public int still;

    /** One tick. {@code walk} is the position of the walk animation and {@code yaw} where the body faces, in degrees; {@code calm} asks for half of the steps. */
    public void tick(double nx, double y, double nz, boolean onGround, double walk, double yaw, boolean sneaking, boolean calm, Consumer<Wave> out) {
        if (!known) { known = true; x = nx; z = nz; top = y; steps = (long) Math.floor(walk / STRIDE); grounded = onGround; still = 0; return; }
        double mx = nx - x, mz = nz - z, far = Math.sqrt(mx * mx + mz * mz), dx = far > 1e-4 ? mx / far : 0, dz = far > 1e-4 ? mz / far : 0; long now = (long) Math.floor(walk / STRIDE);
        if (far > BLINK) { if (!leaping && grounded) out.accept(new Wave(x, z, 3, 36, 0, 0)); leaping = true; }
        else {
            if (leaping && onGround) { out.accept(new Wave(nx, nz, 3.4, 40, 0, 0)); leaping = false; top = y; }
            else if (onGround && !grounded) { double fall = top - y; if (fall > .3) out.accept(new Wave(nx, nz, 2.4 + Math.min(2.6, fall * .9), 38 + (int) Math.min(14, fall * 4), dx, dz)); }
            else if (onGround && now != steps && far > .02) {
                // The left foot on the even turns, as the model moves its legs.
                double side = (now & 1) == 0 ? 1 : -1, a = Math.toRadians(yaw), ahead = AHEAD * Math.min(1, far / .2), reach = reach(far, sneaking);
                if (!calm || (count++ & 1) == 0) out.accept(new Wave(nx + dx * ahead + Math.cos(a) * ASIDE * side, nz + dz * ahead + Math.sin(a) * ASIDE * side, reach, (int) Math.round(17 + reach * 8), dx, dz));
            }
        }
        steps = now; still = far > .02 || !onGround ? 0 : still + 1; top = onGround ? y : Math.max(top, y); grounded = onGround; x = nx; z = nz;
    }
    /** Wider the faster the body goes. Crouching is under one block, walking near two and running well over it. */
    public static double reach(double speed, boolean sneaking) { return sneaking ? .8 : Math.min(3, .7 + speed * 5.4 + Math.max(0, speed - .24) * 6); }

    // ---- the shape of a wave, from its birth (0) to its end (1) ----

    /** Born small and wider and slower to the end. With reduced motion it is nearly at its size from the start. */
    public static double size(double t, boolean calm) { double grown = 1 - (1 - t) * (1 - t); return calm ? .6 + .18 * t : .05 + .95 * grown; }
    /** Thins out to nothing: neither the line nor its strength ends at once. */
    public static double strength(double t, boolean calm) { double left = 1 - t; return Math.min(1, t * (calm ? 4 : 9)) * left * Math.sqrt(left); }
    public static double line(double t) { return .35 + .65 * (1 - t); }
}
