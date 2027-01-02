package com.bleachmod.common.order;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Per-player Denreishinki state (schema 14). Plain mutable fields; the order services own the rules. */
public final class OrderData {
    public static final long DAY_TICKS = 24000L;

    public final List<OrderInstance> orders = new ArrayList<>();
    /** Completed order count per type id. */
    public final Map<String, Integer> report = new LinkedHashMap<>();
    public String lastType = "";
    public int streak;
    /** Server gameTime / 24000 (never dayTime). */
    public long dayIndex;
    public int ordersToday;
    /** Offers made today of the templates that have a daily limit, per template id. */
    public final Map<String, Integer> limitedToday = new LinkedHashMap<>();
    public long nextAutoOfferAt;
    public long requestReadyAt;
    public boolean doNotDisturb;
    public boolean ownDevice;
    public boolean lureConfirmed;
    /** Order shown in the compass and the tracked panel; null = none. */
    @Nullable public UUID trackedOrder;

    @Nullable
    public OrderInstance find(UUID id) {
        for (OrderInstance order : orders) if (order.id.equals(id)) return order;
        return null;
    }

    public List<OrderInstance> pending() { return withState(OrderState.OFFERED); }

    public List<OrderInstance> active() { return withState(OrderState.ACTIVE); }

    private List<OrderInstance> withState(OrderState state) {
        List<OrderInstance> list = new ArrayList<>();
        for (OrderInstance order : orders) if (order.state == state) list.add(order);
        return list;
    }

    public void add(OrderInstance order) { orders.add(order); }

    public boolean remove(UUID id) { return orders.removeIf(order -> order.id.equals(id)); }

    /**
     * Day rollover on the server gameTime: resets the daily counter and drops MISSED orders of previous days.
     * Returns true when anything changed.
     */
    public boolean rollDay(long gameTime) {
        long today = Math.floorDiv(gameTime, DAY_TICKS);
        boolean changed = false;
        if (today != dayIndex) {
            dayIndex = today;
            ordersToday = 0;
            limitedToday.clear();
            changed = true;
        }
        if (orders.removeIf(order -> order.state == OrderState.MISSED && Math.floorDiv(order.offeredAt, DAY_TICKS) < today)) changed = true;
        return changed;
    }

    public void copyFrom(OrderData other) { load(other.save()); }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (OrderInstance order : orders) list.add(order.save());
        tag.put("orders", list);
        CompoundTag counts = new CompoundTag();
        report.forEach(counts::putInt);
        tag.put("report", counts);
        tag.putString("lastType", lastType);
        tag.putInt("streak", streak);
        tag.putLong("dayIndex", dayIndex);
        tag.putInt("ordersToday", ordersToday);
        CompoundTag limited = new CompoundTag();
        limitedToday.forEach(limited::putInt);
        tag.put("limitedToday", limited);
        tag.putLong("nextAutoOfferAt", nextAutoOfferAt);
        tag.putLong("requestReadyAt", requestReadyAt);
        tag.putBoolean("doNotDisturb", doNotDisturb);
        tag.putBoolean("ownDevice", ownDevice);
        tag.putBoolean("lureConfirmed", lureConfirmed);
        if (trackedOrder != null) tag.putUUID("trackedOrder", trackedOrder);
        return tag;
    }

    /** Lenient: missing keys read as defaults and instances with an unknown type are dropped. */
    public void load(CompoundTag tag) {
        orders.clear();
        for (Tag element : tag.getList("orders", Tag.TAG_COMPOUND)) {
            OrderInstance order = OrderInstance.load((CompoundTag) element);
            if (order != null) orders.add(order);
        }
        report.clear();
        CompoundTag counts = tag.getCompound("report");
        for (String key : counts.getAllKeys()) report.put(key, counts.getInt(key));
        lastType = tag.getString("lastType");
        streak = tag.getInt("streak");
        dayIndex = tag.getLong("dayIndex");
        ordersToday = tag.getInt("ordersToday");
        limitedToday.clear();
        CompoundTag limited = tag.getCompound("limitedToday");
        for (String key : limited.getAllKeys()) limitedToday.put(key, limited.getInt(key));
        nextAutoOfferAt = tag.getLong("nextAutoOfferAt");
        requestReadyAt = tag.getLong("requestReadyAt");
        doNotDisturb = tag.getBoolean("doNotDisturb");
        ownDevice = tag.getBoolean("ownDevice");
        lureConfirmed = tag.getBoolean("lureConfirmed");
        trackedOrder = tag.hasUUID("trackedOrder") ? tag.getUUID("trackedOrder") : null;
    }
}
