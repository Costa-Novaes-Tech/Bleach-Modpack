package com.bleachmod.mixin.client;

import com.bleachmod.client.kido.FlameBody;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Who burns with the fire of Ryujin Jakka shows that fire, and not the one of a block; and who stands inside of it is dark against it (ep. 371). */
@Mixin(EntityRenderDispatcher.class)
public abstract class FlameBodyMixin {
    @Inject(method = "renderFlame", at = @At("HEAD"), cancellable = true)
    private void bleachmod$ours(PoseStack pose, MultiBufferSource buffers, Entity who, CallbackInfo ci) { if (FlameBody.burning(who.getId())) ci.cancel(); }
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int bleachmod$dark(int light, Entity who) { return FlameBody.light(who, light); }
}
