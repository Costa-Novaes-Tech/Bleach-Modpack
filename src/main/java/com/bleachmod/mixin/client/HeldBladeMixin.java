package com.bleachmod.mixin.client;

import com.bleachmod.client.impact.BladeTrail;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The trail follows the blade where it was really drawn, in both views. */
@Mixin(ItemInHandRenderer.class)
public abstract class HeldBladeMixin {
    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
    private void bleachmod$blade(LivingEntity entity, ItemStack item, ItemDisplayContext context, boolean left, PoseStack stack, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (com.bleachmod.client.kido.SteelHands.hidden(entity, item, context)) { ci.cancel(); return; }
        BladeTrail.capture(entity, item, context, left, stack); com.bleachmod.client.kido.KidoHands.item(entity, item, context, left, stack); com.bleachmod.client.particle.HakuteikenLight.kindle(entity, item, context, left, stack, buffers); com.bleachmod.client.kido.FrostBlade.item(entity, item, context, left, stack, buffers, light); com.bleachmod.client.kido.DaigurenBody.item(entity, item, context, left, stack); com.bleachmod.client.kido.CrescentBody.item(entity, item, context, left, stack);
    }
}
