package com.bleachmod.mixin.qa;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** During a recording only the script plays: a hand on the real mouse used to turn the camera and hit the targets. */
@Mixin(MouseHandler.class)
public abstract class DeafMouseMixin {
    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void bleachmod$noTurn(CallbackInfo ci) { ci.cancel(); }

    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void bleachmod$noClick(long window, int button, int action, int modifiers, CallbackInfo ci) { ci.cancel(); }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void bleachmod$noScroll(long window, double x, double y, CallbackInfo ci) { ci.cancel(); }
}
