package com.bleachmod.common.order;

import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.rewards.TpsReward;
import com.bleachmod.init.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** SP and material rules of the Denreishinki (system doc 3.4). */
public final class OrderRewards {
    /** Each order of the same type in a row is worth this much less, down to {@link #REPEAT_FLOOR}. */
    public static final float REPEAT_STEP = 0.25F;
    public static final float REPEAT_FLOOR = 0.40F;
    /** Orders per Minecraft day paid in full; later ones pay {@link #OVER_LIMIT_FACTOR}. */
    public static final int DAILY_FULL_ORDERS = 6;
    public static final float OVER_LIMIT_FACTOR = 0.5F;
    public static final float PLUS_TURNED_FACTOR = 0.5F;
    public static final int LURE_KILL_SP = 3;
    /** This many lure kills count as one order of the day. */
    public static final int LURE_KILLS_PER_ORDER = 8;
    /** Lure kills that pay per day (six orders' worth); later ones pay nothing. */
    public static final int LURE_DAILY_KILL_CAP = 48;
    private static final String LURE_TAG = "bleachmod_lure_day";
    /** Point price the template values were written for: the first arc. */
    public static final int BASE_POINT_PRICE = 25;

    private OrderRewards() {}

    /** Base SP of an order for a player whose next point costs {@code pointPrice}; never below the template value. */
    public static int scaledBase(int templateSp, int pointPrice) {
        return (int) Math.round(templateSp * (double) Math.max(BASE_POINT_PRICE, pointPrice) / BASE_POINT_PRICE);
    }

    /** Settles the SP of a finished order and advances the repetition and daily counters. Call once per order. */
    public static int settleSp(OrderData orders, OrderInstance order, int baseSp) {
        String type = order.type.id();
        orders.streak = type.equals(orders.lastType) ? orders.streak + 1 : 1;
        orders.lastType = type;
        orders.ordersToday++;
        // A presence prize: flat, never decayed.
        if (order.type == OrderType.RESOLVED) return baseSp;
        float sp = baseSp * Math.max(REPEAT_FLOOR, 1F - REPEAT_STEP * (orders.streak - 1));
        if (orders.ordersToday > DAILY_FULL_ORDERS) sp *= OVER_LIMIT_FACTOR;
        if (order.plusTurned) sp *= PLUS_TURNED_FACTOR;
        return Math.round(sp);
    }

    /** A campaign mission breaks the repetition chain. */
    public static void resetStreak(OrderData orders) {
        orders.streak = 0;
        orders.lastType = "";
    }

    /** Pays a claimable order: SP through the quest reward path, fragments into the inventory (overflow drops). */
    static void pay(ServerPlayer player, PlayerData data, OrderInstance order) {
        if (order.spAward > 0) new TpsReward(order.spAward).give(player, data);
        if (order.fragmentAward > 0) {
            ItemStack stack = new ItemStack(ModItems.MASK_FRAGMENT.get(), order.fragmentAward);
            player.getInventory().add(stack);
            if (!stack.isEmpty()) player.drop(stack, false);
        }
        data.getOrders().report.merge(order.type.id(), 1, Integer::sum);
    }

    /**
     * SP for one lure kill. The per-day kill count lives in the player's persisted tag (it survives death and relog).
     * The caller has already rolled the order day.
     */
    static int lureKill(ServerPlayer player, PlayerData data) {
        OrderData orders = data.getOrders();
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag lure = persisted.getCompound(LURE_TAG);
        int kills = lure.getLong("day") == orders.dayIndex ? lure.getInt("kills") : 0;
        if (kills >= LURE_DAILY_KILL_CAP) return 0;
        int sp = orders.ordersToday >= DAILY_FULL_ORDERS ? (int) (LURE_KILL_SP * OVER_LIMIT_FACTOR) : LURE_KILL_SP;
        kills++;
        if (kills % LURE_KILLS_PER_ORDER == 0) orders.ordersToday++;
        lure.putLong("day", orders.dayIndex);
        lure.putInt("kills", kills);
        persisted.put(LURE_TAG, lure);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        if (sp > 0) new TpsReward(sp).give(player, data);
        return sp;
    }
}
