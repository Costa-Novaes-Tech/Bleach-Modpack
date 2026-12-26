package com.bleachmod.common.visual;

/** The crack of a long strip and the red light that runs down it when the blow lands. Shared by the warning and by the blow, so both are the same crack. */
public final class CrackLine {
    /** Blocks of each stretch between two corners. */
    public static final double STRETCH = 4;
    /** Ticks the light takes to the far end, half of them before the damage: nobody on the line is more than a tick away from it. */
    public static final double RUN = 1.6; private static final double LIT = 3, DRAIN = 8;
    /** From the damage until the last of it is gone. */
    public static final double LIFE = RUN / 2 + LIT + DRAIN;
    private CrackLine() { }

    /** Distance from the axis of the strip, to the side, at so many blocks from its start. */
    public static double middle(double along, double half) { double k = Math.floor(along / STRETCH), u = along / STRETCH - k; return ((long) k & 1) == 0 ? (u - .5) * half * .5 : (.5 - u) * half * .5; }
    /** The same for the branch that leaves the corner before this place; it goes on for the first {@code BRANCH} of the stretch. */
    public static double branch(double along, double half) { double k = Math.floor(along / STRETCH), u = along / STRETCH - k; int sign = ((long) k & 1) == 0 ? 1 : -1; return -sign * half * (.25 + 1.6 * u); }
    public static final double BRANCH = .45;
    /** When the light gets here, counted from the damage. {@code share}: 0 at the start of the strip, 1 at its end. */
    public static double passes(double share) { return RUN * (Math.sqrt(Math.max(0, share)) - .5); }
    /** Strength of the light here: 0 before it passes, then 1, then it drains away in the direction it ran. */
    public static double glow(double sinceDamage, double share) {
        double t = sinceDamage - passes(share); if (t < 0) return 0; return 1 - BossStrike.smooth((t - LIT) / (DRAIN * (.55 + .45 * share)));
    }
}
