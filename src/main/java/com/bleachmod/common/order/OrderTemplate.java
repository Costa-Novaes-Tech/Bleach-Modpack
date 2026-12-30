package com.bleachmod.common.order;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Data-driven definition of an order (shipped in {@code data/bleachmod/orders}, copied to the save).
 *
 * @param offerTicks    how long an offer waits before it is missed
 * @param durationTicks active time limit, 0 = none
 * @param plusChainTicks PLUS_RESCUE only: ticks before the endangered soul turns Hollow
 * @param foe           names a rare, dangerous enemy ({@code bleachmod.order.foe.<foe>}) and warns in the offer; null = an ordinary order
 * @param dailyLimit    offers of this template per server day, 0 = no limit
 */
public record OrderTemplate(String id, OrderType type, int minEra, int maxEra, int weight, List<EnemySpec> enemies,
                            int sp, int fragments, int offerTicks, int durationTicks, int areaRadius,
                            boolean peacefulAllowed, int plusChainTicks, @Nullable String foe, int dailyLimit) {
    public static final int DEFAULT_OFFER_TICKS = 6000;
    public static final int DEFAULT_AREA_RADIUS = 40;
    public static final int DEFAULT_PLUS_CHAIN_TICKS = 2400;

    /** @param variant nullable hollow variant id ("brute", "swift", "flying"); null = any */
    public record EnemySpec(String entity, @Nullable String variant, int min, int max) {
        public JsonObject toJson() {
            JsonObject json = new JsonObject();
            json.addProperty("entity", entity);
            if (variant != null) json.addProperty("variant", variant);
            json.addProperty("min", min);
            json.addProperty("max", max);
            return json;
        }
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("id", id);
        json.addProperty("type", type.id());
        json.addProperty("minEra", minEra);
        json.addProperty("maxEra", maxEra);
        json.addProperty("weight", weight);
        JsonArray list = new JsonArray();
        for (EnemySpec enemy : enemies) list.add(enemy.toJson());
        json.add("enemies", list);
        json.addProperty("sp", sp);
        json.addProperty("fragments", fragments);
        json.addProperty("offerTicks", offerTicks);
        json.addProperty("durationTicks", durationTicks);
        json.addProperty("areaRadius", areaRadius);
        json.addProperty("peacefulAllowed", peacefulAllowed);
        json.addProperty("plusChainTicks", plusChainTicks);
        if (foe != null) json.addProperty("foe", foe);
        json.addProperty("dailyLimit", dailyLimit);
        return json;
    }
}
