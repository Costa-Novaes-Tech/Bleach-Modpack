package com.bleachmod.mixin.client;

import com.bleachmod.client.model.JinzenSeat;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Straight armor legs stay off a seated player; the seat layer draws them crossed. */
@Mixin(HumanoidArmorLayer.class)
public abstract class SeatedArmorMixin<T extends LivingEntity, A extends HumanoidModel<T>> {
    @Inject(method = "setPartVisibility", at = @At("TAIL"))
    private void bleachmod$crossed(A model, EquipmentSlot slot, CallbackInfo ci) {
        if (JinzenSeat.drawingSeated()) model.rightLeg.visible = model.leftLeg.visible = false;
    }
}
