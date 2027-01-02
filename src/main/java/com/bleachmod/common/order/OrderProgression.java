package com.bleachmod.common.order;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.ActionFeedbackS2C;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.init.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Device progression (ORD-1 c): the reconditioned Denreishinki handed over at M4, its free replacement, and the
 * Urahara trade of mask fragments for a Hollow lure. {@link OrderData#ownDevice} is the rule; the item is only the prop.
 */
public final class OrderProgression {
    public static final int LURE_FRAGMENT_COST = 6;
    public static final double TRADE_RANGE = 6.0D;
    public static final long REPLACEMENT_COOLDOWN = OrderData.DAY_TICKS;
    private static final String URAHARA = "urahara";
    /** gameTime of the last free replacement, per player; memory only. */
    private static final Map<UUID, Long> REPLACED_AT = new ConcurrentHashMap<>();

    public enum TradeResult { TRADED, NOT_SHINIGAMI, LOCKED, NO_URAHARA, NOT_ENOUGH }

    private OrderProgression() {}

    private static boolean isShinigami(PlayerData data) {
        return Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace());
    }

    /** Grants the device when the save already earned it (M4 done, or born Shinigami). Safe to call repeatedly. */
    public static boolean unlockIfEarned(ServerPlayer player, PlayerData data) {
        if (!OrderEligibility.isBornShinigami(data) && !data.getPlayerQuestData().isCompleted(OrderEligibility.M4_KEY)) return false;
        return grantDevice(player, data);
    }

    /** The only writer of {@link OrderData#ownDevice}: one item and one message, once per save. */
    public static boolean grantDevice(ServerPlayer player, PlayerData data) {
        if (!isShinigami(data) || data.getOrders().ownDevice) return false;
        data.getOrders().ownDevice = true;
        give(player, new ItemStack(ModItems.DENREISHINKI.get()));
        ActionFeedbackS2C.refuse(player, Component.translatable("bleachmod.order.device_received"));
        SyncHelper.orders(player);
        return true;
    }

    /** Urahara hands a new device to an owner who carries none, at most once per in-game day. */
    public static boolean replaceIfLost(ServerPlayer player, QuestNpcEntity npc) {
        if (!URAHARA.equals(npc.getNpcId())) return false;
        PlayerData data = PlayerCapability.get(player).orElse(null);
        if (data == null || !isShinigami(data) || !data.getOrders().ownDevice || carriesDevice(player)) return false;
        long now = player.serverLevel().getGameTime();
        Long last = REPLACED_AT.get(player.getUUID());
        if (last != null && now >= last && now - last < REPLACEMENT_COOLDOWN) return false;
        REPLACED_AT.put(player.getUUID(), now);
        give(player, new ItemStack(ModItems.DENREISHINKI.get()));
        ActionFeedbackS2C.refuse(player, Component.translatable("bleachmod.order.device_replaced"));
        return true;
    }

    public static boolean carriesDevice(ServerPlayer player) {
        return count(player.getInventory(), ModItems.DENREISHINKI.get()) > 0
                || player.containerMenu.getCarried().is(ModItems.DENREISHINKI.get());
    }

    /** Server-side validation and execution of TRADE_LURE; nothing is consumed unless the trade goes through. */
    public static TradeResult tradeLure(ServerPlayer player) {
        PlayerData data = PlayerCapability.get(player).orElse(null);
        if (data == null || !isShinigami(data)) return TradeResult.NOT_SHINIGAMI;
        if (!data.getPlayerQuestData().isCompleted(OrderEligibility.LURE_UNLOCK_KEY)) {
            return refuse(player, TradeResult.LOCKED, Component.translatable("bleachmod.lure.locked"));
        }
        if (!uraharaNear(player)) {
            return refuse(player, TradeResult.NO_URAHARA, Component.translatable("bleachmod.lure.trade.no_urahara"));
        }
        Item fragment = ModItems.MASK_FRAGMENT.get();
        Inventory inventory = player.getInventory();
        if (count(inventory, fragment) < LURE_FRAGMENT_COST) {
            return refuse(player, TradeResult.NOT_ENOUGH,
                    Component.translatable("bleachmod.lure.trade.not_enough", LURE_FRAGMENT_COST));
        }
        int left = LURE_FRAGMENT_COST;
        for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.is(fragment)) continue;
            int taken = Math.min(left, stack.getCount());
            stack.shrink(taken);
            left -= taken;
        }
        inventory.setChanged();
        give(player, new ItemStack(ModItems.HOLLOW_LURE.get()));
        ActionFeedbackS2C.refuse(player, Component.translatable("bleachmod.lure.trade.done"));
        return TradeResult.TRADED;
    }

    private static TradeResult refuse(ServerPlayer player, TradeResult result, Component reason) {
        ActionFeedbackS2C.refuse(player, reason);
        return result;
    }

    private static boolean uraharaNear(ServerPlayer player) {
        return !player.serverLevel().getEntitiesOfClass(QuestNpcEntity.class,
                player.getBoundingBox().inflate(TRADE_RANGE),
                npc -> npc.isAlive() && URAHARA.equals(npc.getNpcId())
                        && npc.distanceToSqr(player) <= TRADE_RANGE * TRADE_RANGE).isEmpty();
    }

    public static int count(Inventory inventory, Item item) {
        int total = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    /** Into the inventory; whatever does not fit drops at the feet, reserved for the player. */
    private static void give(ServerPlayer player, ItemStack stack) {
        if (player.getInventory().add(stack) && stack.isEmpty()) return;
        ItemEntity drop = new ItemEntity(player.serverLevel(), player.getX(), player.getY() + 0.2D, player.getZ(), stack);
        drop.setTarget(player.getUUID());
        drop.setThrower(player.getUUID());
        drop.setNoPickUpDelay();
        drop.setDeltaMovement(0.0D, 0.0D, 0.0D);
        player.serverLevel().addFreshEntity(drop);
    }
}
