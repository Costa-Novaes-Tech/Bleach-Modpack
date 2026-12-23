package com.bleachmod.client.flow.style;

import com.bleachmod.Reference;
import com.bleachmod.client.flow.FlowStyle;
import com.bleachmod.common.visual.*;

/** Senbonzakura: nearly white head, rose body, plum tail. */
public final class PetalStyle extends FlowStyle {
    public PetalStyle() {
        super(Reference.id("textures/entity/flow/petal_flow.png"), Reference.id("textures/entity/flow/petal_glow.png"),
                new double[]{0, .10, .20, .32, .56, 1}, new int[]{0xFFFFFF, 0xFFF3F8, 0xFFC4DB, 0xF486B2, 0xD6629B, 0x9A4182}, 0x78295E, 0xFF9ECC);
    }
    @Override protected void plan(FlowTimeline flow, FlowStage stage) { PetalChoreography.plan(flow, stage); }
    @Override protected int striker(FlowTimeline flow, int hit) { return PetalChoreography.striker(flow, hit); }
}
