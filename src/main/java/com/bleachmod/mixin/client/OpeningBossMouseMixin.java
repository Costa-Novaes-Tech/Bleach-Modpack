package com.bleachmod.mixin.client;

import com.bleachmod.client.cinematic.RukiaBossCamera;
import com.mojang.blaze3d.Blaze3D;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class OpeningBossMouseMixin {
    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;
    @Shadow private double lastMouseEventTime;

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void bleachmod$holdOpeningLook(CallbackInfo callback) {
        if (!RukiaBossCamera.directing()) return;
        accumulatedDX = 0;
        accumulatedDY = 0;
        lastMouseEventTime = Blaze3D.getTime();
        callback.cancel();
    }
}
