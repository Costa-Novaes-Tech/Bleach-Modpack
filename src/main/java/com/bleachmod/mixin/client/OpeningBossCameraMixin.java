package com.bleachmod.mixin.client;

import com.bleachmod.client.cinematic.RukiaBossCamera;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class OpeningBossCameraMixin {
    @Inject(method = {"bobHurt", "bobView"}, at = @At("HEAD"), cancellable = true)
    private void bleachmod$keepOpeningFrameStill(PoseStack pose, float partial, CallbackInfo callback) {
        if (RukiaBossCamera.directing()) callback.cancel();
    }
}
