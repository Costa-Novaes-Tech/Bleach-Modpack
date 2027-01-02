package com.bleachmod.mixin.client;

import com.bleachmod.common.posture.SheathedWeapon;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A sheathed weapon leaves the hand visually empty, in both views and for every observer. */
@Mixin(ItemInHandRenderer.class)
public abstract class SheathedHandMixin {
    /** First person: an empty stack makes the game draw the bare arm. */
    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true)
    private ItemStack bleachmod$bareArm(ItemStack stack) {
        return SheathedWeapon.is(stack) ? ItemStack.EMPTY : stack;
    }

    /** Held item of the body model (third person). */
    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
    private void bleachmod$hideSheathed(LivingEntity entity, ItemStack item, ItemDisplayContext context,
            boolean left, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (SheathedWeapon.is(item) && (context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)) ci.cancel();
    }
}
