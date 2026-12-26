package com.bleachmod.common.technique;

public final class BenihimePolicy {
    public static final double AREA=18,SHOT_RANGE=14,NET_RANGE=12,NET_RADIUS=10,HEAL_RANGE=12,AURA_RADIUS=8,PATH_RANGE=12,FINAL_RADIUS=12,
            HADO91_RANGE=24,HADO91_RADIUS=4;
    public static final int SHIELD_TICKS=80,NET_TICKS=100,BUFF_TICKS=100,PATH_TICKS=60,LEASE=8,MAX_TARGETS=64,FINAL_TICKS=60,
            HADO91_TICKS=24,HADO91_MAX_TARGETS=8,HADO91_SPEARS=6;
    public static final float SHIELD_CAPACITY=24,SHIELD_REDUCTION=.85F,SHOT_DAMAGE=8,BLAST_DAMAGE=14,INCISION_DAMAGE=12,
            SELF_REGEN=1,ALLY_REGEN=1,HEAL_PULSE=2,EXPOSURE=.2F,MELEE_BONUS=.3F,HADO91_DAMAGE=16;
    /** Blocks the crescent of Nake does per tick. */
    public static final double SHOT_STEP=1.2;
    /** Radius of the net, so many ticks after it bound. */
    public static double netRadius(double age){return Math.max(1.4,NET_RADIUS*(1-age/NET_TICKS));}
    private BenihimePolicy() { }
}
