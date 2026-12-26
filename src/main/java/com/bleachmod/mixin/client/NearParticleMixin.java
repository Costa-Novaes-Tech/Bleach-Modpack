package com.bleachmod.mixin.client;

import com.bleachmod.client.cinematic.RyujinBankaiEntranceClient;
import com.bleachmod.client.comfort.OwnParticles;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Two cases of particles stuck to the camera. In first person, those of our own power (OwnParticles). And with reduced motion the camera stays with the player, in the middle of the flames of the entrance: those next to the eye would fill the screen. */
@Mixin(SingleQuadParticle.class)
public abstract class NearParticleMixin extends Particle {
    private NearParticleMixin() { super(null, 0, 0, 0); }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void bleachmod$keepClear(VertexConsumer out, Camera camera, float partial, CallbackInfo ci) {
        if (((OwnParticles.Marked) this).bleachmod$own() && OwnParticles.hides(camera, x, y, z)) { ci.cancel(); return; }
        if (RyujinBankaiEntranceClient.keepsEyeClear() && camera.getPosition().distanceToSqr(x, y, z) < RyujinBankaiEntranceClient.CLEAR * RyujinBankaiEntranceClient.CLEAR) ci.cancel();
    }
}
