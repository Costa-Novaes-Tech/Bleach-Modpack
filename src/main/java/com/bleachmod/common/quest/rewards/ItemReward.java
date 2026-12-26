package com.bleachmod.common.quest.rewards;

import com.bleachmod.common.data.PlayerData;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import com.bleachmod.common.util.ResourceIds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public class ItemReward extends QuestReward {
    private final String itemId;
    private final int count;

    public ItemReward(String itemId, int count) {
        this.itemId = itemId;
        this.count = Math.max(1, count);
    }

    private Item resolve() {
        Item item = ForgeRegistries.ITEMS.getValue(ResourceIds.parse(itemId));
        if (item == null || item == net.minecraft.world.item.Items.AIR) {
            throw new IllegalArgumentException("Unknown reward item: " + itemId);
        }
        return item;
    }

    /** True when the whole stack fits in the main inventory; never drops anything. */
    @Override
    public boolean canGive(ServerPlayer player) {
        return fits(player, new ItemStack(resolve(), count));
    }

    public static boolean fits(ServerPlayer player, ItemStack stack) {
        int left = stack.getCount();
        for (ItemStack slot : player.getInventory().items) {
            if (slot.isEmpty()) {
                left -= stack.getMaxStackSize();
            } else if (ItemStack.isSameItemSameTags(slot, stack)) {
                left -= Math.max(0, Math.min(slot.getMaxStackSize(), player.getInventory().getMaxStackSize()) - slot.getCount());
            }
            if (left <= 0) return true;
        }
        return false;
    }

    @Override
    public void give(ServerPlayer player, PlayerData data) {
        ItemStack stack = new ItemStack(resolve(), count);
        if (!fits(player, stack) || !player.getInventory().add(stack)) {
            // Callers check canGive first; anything that still does not fit is a bug, never a drop.
            throw new IllegalStateException("No inventory space for reward " + itemId);
        }
    }

    @Override
    public Component describe() {
        return Component.translatable("bleachmod.reward.item", count, itemId);
    }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", "ITEM");
        json.addProperty("item", itemId);
        json.addProperty("count", count);
        return json;
    }
}
