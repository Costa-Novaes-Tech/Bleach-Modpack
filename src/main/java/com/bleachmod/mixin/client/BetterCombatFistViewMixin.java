package com.bleachmod.mixin.client;

import com.bleachmod.common.posture.SheathedWeapon;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import net.bettercombat.logic.AnimatedHand;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Better Combat hides the arms in first person by default; a punch has nothing else to show. Applied after its own mixin. */
@Mixin(value = AbstractClientPlayer.class, priority = 1100)
public abstract class BetterCombatFistViewMixin {
    @Dynamic("Method supplied by Better Combat 1.9.0 AbstractClientPlayerEntityMixin")
    @Inject(method = "firstPersonConfig", at = @At("HEAD"), cancellable = true, remap = false)
    private void bleachmod$showFists(AnimatedHand hand, CallbackInfoReturnable<FirstPersonConfiguration> cir) {
        if (SheathedWeapon.is(((AbstractClientPlayer) (Object) this).getMainHandItem()))
            cir.setReturnValue(new FirstPersonConfiguration(true, true, true, true));
    }
}
