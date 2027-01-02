package com.bleachmod.mixin.qa;

import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** See DeafMouseMixin. The script presses the game's own keys, not the keyboard. */
@Mixin(KeyboardHandler.class)
public abstract class DeafKeyboardMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void bleachmod$noKey(long window, int key, int scan, int action, int modifiers, CallbackInfo ci) { ci.cancel(); }
}
