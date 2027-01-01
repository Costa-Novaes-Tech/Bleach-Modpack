package com.bleachmod.mixin.client;

import com.bleachmod.client.impact.BladeTrail;
import net.bettercombat.logic.AnimatedHand;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Better Combat swing began for this player, local or remote. */
@Mixin(value = AbstractClientPlayer.class, priority = 900)
public abstract class BetterCombatSwingMixin {
    @Dynamic("Method supplied by Better Combat 1.9.0 AbstractClientPlayerEntityMixin")
    @Inject(method = "playAttackAnimation", at = @At("TAIL"), remap = false)
    private void bleachmod$swing(String animation, AnimatedHand hand, float length, float upswing, CallbackInfo ci) { BladeTrail.swing((AbstractClientPlayer) (Object) this, length * upswing, animation); com.bleachmod.client.kido.DaigurenBody.swung((AbstractClientPlayer) (Object) this, length, upswing); com.bleachmod.client.model.SignatureActionVisuals.attacked((AbstractClientPlayer) (Object) this, length); if (com.bleachmod.client.flow.FluxoQaBootstrap.recording()) com.bleachmod.client.flow.FluxoQaBootstrap.swung((AbstractClientPlayer) (Object) this, animation, hand, length, upswing); }
}
