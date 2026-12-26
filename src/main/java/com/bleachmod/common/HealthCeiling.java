package com.bleachmod.common;

import com.bleachmod.mixin.RangedAttributeAccessor;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

/** Mission bosses have far more health than vanilla allows. Run on both sides, or the client would clip it again. */
public final class HealthCeiling {
    public static final double MAX_HEALTH = 1_000_000;

    private HealthCeiling() {}

    public static void raise() {
        if (Attributes.MAX_HEALTH instanceof RangedAttribute health && health.getMaxValue() < MAX_HEALTH)
            ((RangedAttributeAccessor) health).bleachmod$setMaxValue(MAX_HEALTH);
    }
}
