package com.bleachmod.mixin.client;

import com.bleachmod.client.kido.FlameBlade;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The fire on the blade of the Shikai of Ryujin Jakka is where the blade was really drawn. */
@Mixin(ItemInHandRenderer.class)
public abstract class FlameHandMixin {
    @ModifyVariable(method = "renderItem", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int bleachmod$lit(int light, LivingEntity entity, ItemStack item) { return FlameBlade.light(entity, item, light); }
    @Inject(method = "renderItem", at = @At("HEAD"))
    private void bleachmod$flame(LivingEntity entity, ItemStack item, ItemDisplayContext context, boolean left, PoseStack stack, MultiBufferSource buffers, int light, CallbackInfo ci) { FlameBlade.item(entity, item, context, left, stack); }
}
