package com.bleachmod.mixin.client;

import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.kido.RyujinArts;
import com.bleachmod.client.kido.SteelArts;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Who was hit leans with the blow and holds the pose during the hit pause; whose tendon was cut bows, and who is under the weight of Zaraki. The entity itself is never touched. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingImpactMixin {
    @Inject(method = "setupRotations", at = @At("HEAD"))
    private void bleachmod$lean(LivingEntity entity, PoseStack stack, float age, float yaw, float partial, CallbackInfo ci) {
        float[] lean = ImpactClock.lean(entity.getId(), partial); if (lean != null) stack.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(lean[0]), lean[1], lean[2], lean[3]));
        float[] tilt = RyujinArts.tilt(entity, partial); if (tilt != null) { stack.translate(tilt[5], tilt[4], tilt[6]); stack.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(tilt[0]), tilt[1], tilt[2], tilt[3])); }
        float[] bow = SteelArts.bow(entity, partial); if (bow == null) bow = com.bleachmod.client.kido.NozarashiArts.bow(entity, partial); if (bow != null) { stack.translate(0, -bow[4], 0); stack.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(bow[0]), bow[1], bow[2], bow[3])); }
    }
    // One argument at a time: the holder class of @ModifyArgs is not visible across Forge's modules.
    @ModifyArg(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"), index = 1)
    private float bleachmod$holdWalk(Entity entity, float walk, float amount, float age, float yaw, float pitch) { return walk - ImpactClock.lag(entity.getId(), Minecraft.getInstance().getFrameTime()) * amount; }
    @ModifyArg(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"), index = 3)
    private float bleachmod$holdAge(Entity entity, float walk, float amount, float age, float yaw, float pitch) { return age - ImpactClock.lag(entity.getId(), Minecraft.getInstance().getFrameTime()); }
    /** Minecraft kicks the legs and paints the body on the damage tick; both wait for the blade. */
    @ModifyArg(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"), index = 2)
    private float bleachmod$holdKick(Entity entity, float walk, float amount, float age, float yaw, float pitch) { return ImpactClock.walk(entity.getId(), amount); }
    @Inject(method = "getOverlayCoords", at = @At("HEAD"), cancellable = true)
    private static void bleachmod$holdRed(LivingEntity entity, float white, CallbackInfoReturnable<Integer> cir) {
        if (entity.deathTime == 0 && ImpactClock.waiting(entity.getId())) cir.setReturnValue(OverlayTexture.pack(OverlayTexture.u(white), OverlayTexture.v(false)));
    }
}
