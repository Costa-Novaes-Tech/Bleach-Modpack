package com.bleachmod.mixin.client;

import com.bleachmod.client.model.RyujinShikaiPose;
import net.bettercombat.logic.AnimatedHand;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The blows of the Shikai of Ryujin Jakka have a body of their own. Applied after the mixin of Better Combat. */
@Mixin(value = AbstractClientPlayer.class, priority = 1200)
public abstract class FlameSwingMixin {
    @Dynamic("Method supplied by Better Combat 1.9.0 AbstractClientPlayerEntityMixin")
    @ModifyVariable(method = "playAttackAnimation", at = @At("HEAD"), argsOnly = true, remap = false)
    private String bleachmod$noThrust(String clip) { return RyujinShikaiPose.clip((AbstractClientPlayer) (Object) this, clip); }
    @Dynamic("Method supplied by Better Combat 1.9.0 AbstractClientPlayerEntityMixin")
    @Inject(method = "playAttackAnimation", at = @At("TAIL"), remap = false)
    private void bleachmod$body(String clip, AnimatedHand hand, float length, float upswing, CallbackInfo ci) { RyujinShikaiPose.swung((AbstractClientPlayer) (Object) this, clip, length, upswing); }
}
