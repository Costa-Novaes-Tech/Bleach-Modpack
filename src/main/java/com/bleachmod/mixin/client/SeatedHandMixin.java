package com.bleachmod.mixin.client;

import com.bleachmod.client.model.JinzenSeat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A seated player's sword lies across the lap, so it is not also drawn in the hand. */
@Mixin(ItemInHandLayer.class)
public abstract class SeatedHandMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void bleachmod$onLap(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm,
                                 PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (stack.getItem() instanceof SwordItem && arm == entity.getMainArm() && JinzenSeat.drawingSeated(entity)) ci.cancel();
    }
}
