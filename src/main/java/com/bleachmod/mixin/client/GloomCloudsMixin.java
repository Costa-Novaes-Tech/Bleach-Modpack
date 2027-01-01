package com.bleachmod.mixin.client;

import com.bleachmod.client.kido.DaigurenBody;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The clouds darken with the sky over a release of the Bankai of Hyorinmaru. Only their colour: the weather stays. */
@Mixin(ClientLevel.class)
public abstract class GloomCloudsMixin {
    @Inject(method = "getCloudColor", at = @At("RETURN"), cancellable = true)
    private void bleachmod$gloom(float partial, CallbackInfoReturnable<Vec3> cir) {
        double k = DaigurenBody.gloom(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), partial); if (k < .01) return;
        var c = cir.getReturnValue(); cir.setReturnValue(new Vec3(c.x + (.16 - c.x) * k, c.y + (.23 - c.y) * k, c.z + (.35 - c.z) * k));
    }
}
