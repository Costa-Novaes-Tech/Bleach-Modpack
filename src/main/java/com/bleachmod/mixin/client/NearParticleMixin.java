package com.bleachmod.mixin.client;

import com.bleachmod.client.cinematic.RyujinBankaiEntranceClient;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** With reduced motion the camera stays with the player, in the middle of the flames of the entrance: those next to the eye would fill the screen. */
@Mixin(SingleQuadParticle.class)
public abstract class NearParticleMixin extends Particle {
    private NearParticleMixin() { super(null, 0, 0, 0); }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void bleachmod$keepClear(VertexConsumer out, Camera camera, float partial, CallbackInfo ci) {
        if (RyujinBankaiEntranceClient.keepsEyeClear() && camera.getPosition().distanceToSqr(x, y, z) < RyujinBankaiEntranceClient.CLEAR * RyujinBankaiEntranceClient.CLEAR) ci.cancel();
    }
}
