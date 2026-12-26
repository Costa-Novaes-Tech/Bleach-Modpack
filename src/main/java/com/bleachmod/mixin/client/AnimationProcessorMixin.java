package com.bleachmod.mixin.client;

import com.bleachmod.client.impact.*;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.impl.AnimationProcessor;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** The part of the hit pause between two ticks. */
@Mixin(value = AnimationProcessor.class, remap = false)
public abstract class AnimationProcessorMixin {
    @Shadow @Final private IAnimation animation;

    @ModifyVariable(method = "setTickDelta", at = @At("HEAD"), argsOnly = true)
    private float bleachmod$hold(float partial) {
        if (!(animation instanceof AnimationPause pause) || pause.bleachmod$owner() < 0) return partial;
        float lag = ImpactClock.lag(pause.bleachmod$owner(), partial); while (pause.bleachmod$debt() > 0 && partial + pause.bleachmod$debt() - lag > 1) pause.bleachmod$repay();
        return lag == 0 && pause.bleachmod$debt() == 0 ? partial : Math.max(0, Math.min(1, partial + pause.bleachmod$debt() - lag));
    }
}
