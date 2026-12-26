package com.bleachmod.mixin.client;

import com.bleachmod.client.model.JinzenSeat;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A meditating player sits down; the render offset keeps the shadow on the ground and leaves no pose to undo. */
@Mixin(PlayerRenderer.class)
public abstract class SeatedOffsetMixin {
    @Inject(method = "getRenderOffset(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;",
            at = @At("HEAD"), cancellable = true)
    private void bleachmod$sit(AbstractClientPlayer player, float partial, CallbackInfoReturnable<Vec3> cir) {
        float amount = JinzenSeat.amount(player, partial);
        if (amount > 0) cir.setReturnValue(new Vec3(0, -JinzenSeat.drop(amount) * .9375 / 16, 0));
    }
}
