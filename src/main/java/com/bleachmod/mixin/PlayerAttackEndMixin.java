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
}
