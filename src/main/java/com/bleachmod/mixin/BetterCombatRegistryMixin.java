package com.bleachmod.mixin;

import java.util.Map;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.ResourceLocation;
import net.bettercombat.api.AttributesContainer;
import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.common.compat.BetterCombatCompat;
import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.logic.WeaponRegistry;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BC's automatic weapon fallback must not silently enable all homologated kits. */
@Mixin(value=WeaponRegistry.class,remap=false)
public abstract class BetterCombatRegistryMixin {
    @Shadow private static Map<ResourceLocation, AttributesContainer> containers;
    @Shadow static WeaponAttributes getAttributes(ResourceLocation id){throw new AssertionError();}
    @Shadow private static void resolveAndRegisterAttributes(ResourceLocation id, AttributesContainer container){throw new AssertionError();}

    /** BC only registers files named after items; the fist profile has none. */
    @Inject(method="loadAttributes",at=@At("TAIL"))
    private static void bleachmod$registerFists(ResourceManager manager,CallbackInfo ci){
        var container=containers.get(BetterCombatCompat.HAKUDA);
        if(container!=null)resolveAndRegisterAttributes(BetterCombatCompat.HAKUDA,container);
    }
    @Inject(method="getAttributes(Lnet/minecraft/world/item/ItemStack;)Lnet/bettercombat/api/WeaponAttributes;",at=@At("HEAD"),cancellable=true)
    private static void bleachmod$pilotOnly(ItemStack stack,CallbackInfoReturnable<WeaponAttributes> cir){
        if(stack!=null && SheathedWeapon.is(stack))cir.setReturnValue(getAttributes(BetterCombatCompat.HAKUDA));
        else if(stack!=null && BetterCombatCompat.excluded(stack))cir.setReturnValue(null);
    }
}
