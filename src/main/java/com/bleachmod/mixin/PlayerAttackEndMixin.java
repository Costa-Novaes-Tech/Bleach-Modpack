package com.bleachmod.mixin;

import com.bleachmod.common.ImpactService;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The basic attack is over: damage dealt later in the same tick belongs to something else. */
@Mixin(Player.class)
public abstract class PlayerAttackEndMixin {
    @Inject(method = "attack", at = @At("RETURN"))
    private void bleachmod$closeSwing(Entity target, CallbackInfo ci) { ImpactService.finish((Player) (Object) this); }
    /** Minecraft's white arc comes out on the click, before Nozarashi's blade is down, and its own trail already shows the cut. The damage of the sweep is untouched. */
    @Inject(method = "sweepAttack", at = @At("HEAD"), cancellable = true)
    private void bleachmod$noArc(CallbackInfo ci) { if (((Player) (Object) this).getMainHandItem().is(com.bleachmod.init.ModItems.NOZARASHI.get())) ci.cancel(); }
}
