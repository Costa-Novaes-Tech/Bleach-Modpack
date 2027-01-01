package com.bleachmod.common.visual;

/**
 * The blade first and then the tail (ch. 208): in the Bankai of Hyorinmaru the third blow of the plain combo turns the whole body, and the tail of ice that hangs from it closes the circle behind the blade.
 * Every number of this blow is here, and only here: the server hurts by it and the client draws by it, on the same clock. Ticks are counted from the moment of the blade.
 * Angles are seen from above and grow to the right of who strikes: 0 is ahead, -90 his left, 90 his right. All of them are mirrored for who holds the sword in the left hand.
 */
public final class DaigurenTail {
    /** Which blow of the combo calls it, out of how many. */ public static final int BLOW = 2, COMBO = 3;
    // ---- proposal: these wait for the OK of the user ----
    /** Base damage, before the attributes of who strikes, as that of the techniques (the first wound of the Ryusenka is 15.4). */ public static final float DAMAGE = 6;
    /** Blocks from the middle of his body to the point of the tail. A body is touched when any part of it is inside. */ public static final double REACH = 4.7;
    /** From his feet, down and up. */ public static final double LOW = -1, HIGH = 2.2;
    /** What is hurt: from this angle on his left, past the front, to this one on his right. Behind him nobody is. */ public static final double FROM = -130, TO = 110;
    /** Blocks per tick: along the way the tail runs, towards him, and up. */ public static final double SWEEP = .62, PULL = .16, LIFT = .24;
    /** Ticks and level of the cold it leaves. */ public static final int CHILL = 30, CHILL_LEVEL = 0;
    /** One tail cannot start before the other is over. */ public static final int LIFE = 26;

    /** It gathers on his right, behind, until here. */ public static final double GATHER = 6;
    /** And has gone all around here. */ public static final double ROUND = 15.5;
    /** The point comes this many ticks after the root. */ public static final double LATE = 2.2;
    /** At rest it hangs here: behind, a little to the right. */ public static final double REST = -225;
    private DaigurenTail() { }

    private static double clamp(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    private static double smooth(double v) { v = clamp(v); return v * v * (3 - 2 * v); }
    /** Where the root of the tail points at that tick: it winds back a little, runs the circle, and ends where it began. */
    public static double angle(double t) {
        if (t <= 0) return REST; double back = -24 * smooth(t / GATHER) * (1 - smooth((t - GATHER) / 2.5)), u = clamp((t - GATHER) / (ROUND - GATHER));
        return REST + back + 345 * (.25 * u + .75 * u * u * (3 - 2 * u)) + 15 * smooth((t - ROUND) / 7);
    }
    /** The same at a part of its length, 0 the root and 1 the point. */
    public static double angle(double t, double part) { return angle(t - LATE * clamp(part)); }
    /** The tick when it passes by a body at this angle and distance; negative when it never does. */
    public static double passes(double angle, double distance) {
        if (angle < FROM || angle > TO) return -1; double part = clamp(distance / REACH), low = 0, high = ROUND + LATE;
        for (int i = 0; i < 24; i++) { double middle = (low + high) / 2; if (angle(middle, part) < angle) low = middle; else high = middle; } return high;
    }
}
