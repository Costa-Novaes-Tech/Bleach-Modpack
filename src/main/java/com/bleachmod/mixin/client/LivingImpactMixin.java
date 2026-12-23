package com.bleachmod.mixin.client;

import com.bleachmod.client.impact.ImpactClock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Who was hit leans with the blow and holds the pose during the hit pause. The entity itself is never touched. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingImpactMixin {
    @Inject(method = "setupRotations", at = @At("HEAD"))
    private void bleachmod$lean(LivingEntity entity, PoseStack stack, float age, float yaw, float partial, CallbackInfo ci) {
        float[] lean = ImpactClock.lean(entity.getId(), partial); if (lean != null) stack.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(lean[0]), lean[1], lean[2], lean[3]));
    }
    // One argument at a time: the holder class of @ModifyArgs is not visible across Forge's modules.
    @ModifyArg(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"), index = 1)
    private float bleachmod$holdWalk(Entity entity, float walk, float amount, float age, float yaw, float pitch) { return walk - ImpactClock.lag(entity.getId(), Minecraft.getInstance().getFrameTime()) * amount; }
    @ModifyArg(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"), index = 3)
    private float bleachmod$holdAge(Entity entity, float walk, float amount, float age, float yaw, float pitch) { return age - ImpactClock.lag(entity.getId(), Minecraft.getInstance().getFrameTime()); }
}
