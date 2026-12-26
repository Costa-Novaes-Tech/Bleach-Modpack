package com.bleachmod.mixin;

import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The ceiling of an attribute, so Max Health can go past the 1024 of vanilla. */
@Mixin(RangedAttribute.class)
public interface RangedAttributeAccessor {
    @Mutable @Accessor("maxValue") void bleachmod$setMaxValue(double maxValue);
}
