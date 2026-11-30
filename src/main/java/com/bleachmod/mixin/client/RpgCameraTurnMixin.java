package com.bleachmod.mixin.client;

import com.bleachmod.client.cinematic.RpgCameraController;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Decouples mouse camera orbit from player body yaw while in 3rd-person RPG exploration,
 * enabling full 360-degree free camera freedom without spinning the character in place.
 */
@Mixin(Entity.class)
public abstract class RpgCameraTurnMixin {
    @Inject(method = "turn(DD)V", at = @At("HEAD"), cancellable = true)
    private void bleachmod$decoupleRpgCameraTurn(double yRotDelta, double xRotDelta, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if ((Object) this == mc.player && RpgCameraController.handleFreeLookTurn(yRotDelta, xRotDelta)) {
            ci.cancel();
        }
    }
}
