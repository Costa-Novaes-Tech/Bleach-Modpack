package com.bleachmod.mixin;

import com.bleachmod.common.quest.CannonSphereGuards;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shift click, number keys, drag and the rest all go through here: the cannon orb stays with its player. */
@Mixin(AbstractContainerMenu.class)
public abstract class SphereContainerMixin {
    @Unique private CannonSphereGuards.Snapshot bleachmod$sphereBefore;

    @Inject(method = "clicked", at = @At("HEAD"))
    private void bleachmod$sphereSnapshot(int slot, int button, ClickType type, Player player, CallbackInfo ci) {
        bleachmod$sphereBefore = CannonSphereGuards.beforeClick((AbstractContainerMenu) (Object) this, player);
    }

    @Inject(method = "clicked", at = @At("RETURN"))
    private void bleachmod$sphereRestore(int slot, int button, ClickType type, Player player, CallbackInfo ci) {
        CannonSphereGuards.afterClick((AbstractContainerMenu) (Object) this, player, bleachmod$sphereBefore);
        bleachmod$sphereBefore = null;
    }
}
