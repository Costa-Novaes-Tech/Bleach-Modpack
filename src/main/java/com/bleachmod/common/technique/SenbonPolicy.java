package com.bleachmod.common.technique;

/** Prototype values. Costs/cooldowns live exclusively in TechniqueDefinitions. */
public final class SenbonPolicy {
    public static final double CUT_RANGE=8, STREAM_RANGE=14, CONVERGENCE_RANGE=11, CONVERGENCE_RADIUS=5,
            FIELD_RADIUS=35, FIELD_VERTICAL_REACH=5.0, FIELD_PRISON_MAX_RISE=2.5, IKKA_RANGE=14, HAKU_RANGE=16, HAKU_HOVER_HEIGHT=.5, SCENE_RADIUS=7, WARD_RADIUS=3.5, REACH_BONUS=1.5, HAKU_REACH_BONUS=1.5;
    public static final int WARD_TICKS=60, BLOOM_WINDUP=16, BLOOM_MIN_WINDUP=10, FIELD_OPEN_TICKS=10, HAKU_RISE_TICKS=10, HAKU_WINDUP=30, HAKU_DASH_TICKS=10, HAKU_FORM_TICKS=1800, MAX_TARGETS=32, FIELD_PRISON_MAX_TARGETS=16, VISUAL_BUDGET=256;
    public static final double HAKU_STEP=HAKU_RANGE/HAKU_DASH_TICKS, HAKU_SUBSTEP=.2;
    /** Of the strip where the dash hurts whoever stands on the ground, going along an axis of the world: the reach of the box to both sides and half a body. And the lowest and highest feet it still hurts. */
    public static final double HAKU_REACH_ASIDE=1.25, HAKU_WIDTH=2*HAKU_REACH_ASIDE+.6, HAKU_LOW=-1.2, HAKU_HIGH=1.4;
    public static final int PRISON_TICKS=60, PRISON_PULSE=20, CONTROL_LEASE=8;
    public static final float CUT_DAMAGE=7, BANKAI_CUT_DAMAGE=5, STREAM_DAMAGE=4, CONVERGENCE_DAMAGE=3,
            FIELD_OPEN_DAMAGE=6, FIELD_BLOOM_DAMAGE=14, FIELD_BLOOM_BURST_DAMAGE=5, FIELD_PRISON_PULSE_DAMAGE=3, IKKA_DAMAGE=18, HAKU_DAMAGE=20, WARD_REDUCTION=.45F, SENKEI_BONUS=.25F, HAKU_OFFENSIVE_BONUS=.35F, HAKU_DRAIN_PER_TICK=.25F;
    private SenbonPolicy() { }
}
