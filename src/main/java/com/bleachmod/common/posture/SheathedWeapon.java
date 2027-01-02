package com.bleachmod.common.posture;

import com.bleachmod.Reference;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** NBT mark for a weapon that stays in its slot but counts as sheathed (bare fists). */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class SheathedWeapon {
    public static final String TAG = "bleachSheathed";
    private SheathedWeapon() { }

    public static boolean is(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG);
    }

    public static void mark(ItemStack stack) {
        if (!stack.isEmpty()) stack.getOrCreateTag().putBoolean(TAG, true);
    }

    /** Leaves the stack identical to what it was before the mark. */
    public static void clear(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG)) return;
        tag.remove(TAG);
        if (tag.isEmpty()) stack.setTag(null);
    }

    /** The player's own 41 slots and the cursor; never container contents. */
    public static void clearAll(Player player) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) clear(inventory.getItem(slot));
        clear(player.containerMenu.getCarried());
    }

    @SubscribeEvent
    public static void modifiers(ItemAttributeModifierEvent event) {
        if (!is(event.getItemStack())) return;
        event.removeAttribute(Attributes.ATTACK_DAMAGE);
        event.removeAttribute(Attributes.ATTACK_SPEED);
    }
}
