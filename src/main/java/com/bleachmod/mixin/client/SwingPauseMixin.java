package com.bleachmod.mixin.client;

import com.bleachmod.client.impact.ImpactClock;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hit pause of the vanilla arm swing, the one Nozarashi uses in first person. Only read by the renderers. */
@Mixin(LivingEntity.class)
public abstract class SwingPauseMixin {
    @Inject(method = "getAttackAnim", at = @At("RETURN"), cancellable = true)
    private void bleachmod$hold(float partial, CallbackInfoReturnable<Float> cir) {
        var self = (LivingEntity) (Object) this; if (!self.level().isClientSide || cir.getReturnValueF() <= 0) return;
        float lag = ImpactClock.lag(self.getId(), partial); if (lag != 0) cir.setReturnValue(Math.max(0, cir.getReturnValueF() - lag / 6));
    }
}
