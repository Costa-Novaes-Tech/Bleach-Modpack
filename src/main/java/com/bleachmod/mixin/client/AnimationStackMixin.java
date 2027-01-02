package com.bleachmod.mixin.client;

import com.bleachmod.client.impact.*;
import dev.kosmx.playerAnim.api.layered.AnimationStack;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hit pause of body animations: the stack skips ticks while the pose is held and takes them back while it catches up. */
@Mixin(value = AnimationStack.class, remap = false)
public abstract class AnimationStackMixin implements AnimationPause {
    @Unique private Player bleachmod$owner; @Unique private int bleachmod$debt; @Unique private boolean bleachmod$extra;
    @Shadow public abstract void tick();

    @Override public void bleachmod$owner(Player player) { bleachmod$owner = player; }
    @Override public int bleachmod$owner() { return bleachmod$owner == null ? -1 : bleachmod$owner.getId(); }
    @Override public int bleachmod$debt() { return bleachmod$debt; }

    @Override public void bleachmod$repay() { if (bleachmod$debt <= 0) return; bleachmod$debt--; bleachmod$extra = true; tick(); bleachmod$extra = false; }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void bleachmod$hold(CallbackInfo ci) {
        if (bleachmod$extra) return;
        int owed = (int) Math.ceil(ImpactClock.lag(bleachmod$owner(), 1) - 1e-3F); bleachmod$debt++; // entities tick before the world clock moves
        if (bleachmod$debt <= owed) { ci.cancel(); return; }
        bleachmod$extra = true; while (--bleachmod$debt > owed) tick(); bleachmod$extra = false;
    }
}
