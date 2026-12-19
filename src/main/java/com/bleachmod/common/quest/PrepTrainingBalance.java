package com.bleachmod.common.quest;

/** Tuning values of the MAIN-SUB-PREP-01 training (Ururu pursuit = stage 0, Urahara duel = stage 1). */
public final class PrepTrainingBalance {
    /** Pursuit length that must be spent reachable by Ururu. */
    public static final int PURSUIT_TICKS = 1200;
    /** Pursuit ends as a failure at or below this fraction of the stage's reference max Health. */
    public static final float PURSUIT_FLOOR = 0.30F;
    /** A blow from Urahara that would leave the player at or below this fraction interrupts the duel instead. */
    public static final float DUEL_FLOOR = 0.20F;
    public static final int URURU_DAMAGE_PCT = 10;
    public static final int URAHARA_DAMAGE_PCT = 12;
    public static final int URURU_ATTACK_INTERVAL = 30;
    public static final int URAHARA_WINDUP_TICKS = 12;
    public static final int URAHARA_OPENING_TICKS = 25;
    public static final int URAHARA_GUARD_DEGREES = 120;
    public static final float URAHARA_TURN_DEGREES_PER_TICK = 12F;
    public static final double URAHARA_REACH = 3.0D;
    /** Consecutive ticks Ururu may be unable to reach the player before the exercise restarts without a failure. */
    public static final int HIDE_LIMIT_TICKS = 200;
    /** Distance to the bound Urahara within which the pre-start limit hint is shown. */
    public static final int PREVIEW_RADIUS = 8;

    private PrepTrainingBalance() {}
}
