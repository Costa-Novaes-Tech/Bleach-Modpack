package com.bleachmod.common.order;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Pure presentation rules of the journal's Orders tab: ordering, labels, rewards, report and seals. */
public final class OrderCards {
    public enum Tag { NOW, SOON, CLAIM, MISSED }

    /** Total completed orders needed for each cosmetic seal. */
    public static final int[] SEAL_THRESHOLDS = {5, 25, 100};
    private static final String[] DIRECTIONS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};

    private OrderCards() {}

    public static Tag tag(OrderInstance order) {
        return switch (order.state) {
            case ACTIVE -> Tag.NOW;
            case OFFERED -> Tag.SOON;
            case CLAIMABLE -> Tag.CLAIM;
            case MISSED -> Tag.MISSED;
        };
    }

    /** Ticks left until the offer or the time limit ends; -1 when there is no limit. */
    public static long remaining(OrderInstance order, long now) {
        return order.expiresAt <= 0 ? -1 : Math.max(0, order.expiresAt - now);
    }

    /** Sort key inside a tag: an endangered soul's chain is a limit too. */
    private static long urgency(OrderInstance order, long now) {
        long left = remaining(order, now);
        long limit = left < 0 ? Long.MAX_VALUE : left;
        if (order.state == OrderState.ACTIVE && order.type == OrderType.PLUS_RESCUE && order.arrived && !order.plusTurned)
            limit = Math.min(limit, order.plusChainTicks);
        return limit;
    }

    /** Most urgent first: active, then offers, then rewards to claim, then missed. */
    public static List<OrderInstance> sorted(List<OrderInstance> orders, long now) {
        List<OrderInstance> list = new ArrayList<>(orders);
        list.sort(Comparator.<OrderInstance, Tag>comparing(OrderCards::tag)
                .thenComparingLong(o -> urgency(o, now))
                .thenComparingLong(o -> o.offeredAt)
                .thenComparing(o -> o.id));
        return list;
    }

    public static int activeCount(OrderData data) { return data.active().size(); }

    /** An "already resolved" order looks like a purification until the player arrives. */
    public static OrderType displayType(OrderInstance order) {
        if (order.type == OrderType.RESOLVED && !order.arrived && order.state != OrderState.CLAIMABLE) return OrderType.PURIFICATION;
        return order.type;
    }

    public static String typeKey(OrderType type) { return "bleachmod.order.type." + type.id(); }

    /** The order's kind, or the name of its rare enemy. */
    public static Component name(OrderInstance order) {
        String foe = foe(order);
        return Component.translatable(foe == null ? typeKey(displayType(order)) : "bleachmod.order.foe." + foe);
    }

    /** The rare, dangerous enemy this order warns about, or null. */
    @javax.annotation.Nullable
    public static String foe(OrderInstance order) {
        OrderTemplate template = OrderTemplateRegistry.get(order.templateId);
        return template == null || displayType(order) != order.type ? null : template.foe();
    }

    /** {@link #name} with the danger spelled out, for the order's sheet. */
    public static Component classText(OrderInstance order) {
        return foe(order) == null ? name(order) : Component.translatable("bleachmod.order.danger", name(order));
    }

    /** "m:ss", rounding partial seconds up. */
    public static String countdown(long ticks) {
        long seconds = (Math.max(0, ticks) + 19) / 20;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    public static Component tagLabel(OrderInstance order, long now) {
        long left = remaining(order, now);
        return switch (tag(order)) {
            case NOW -> left < 0
                    ? Component.translatable("bleachmod.order.label.now", "").copy()
                    : Component.translatable("bleachmod.order.label.now", countdown(left));
            case SOON -> Component.translatable("bleachmod.order.label.in", countdown(left));
            case CLAIM -> Component.translatable("bleachmod.order.label.claim");
            case MISSED -> Component.translatable("bleachmod.order.label.missed");
        };
    }

    /** Horizontal distance rounded to the nearest 10 blocks. */
    public static int roundedDistance(double dx, double dz) {
        return (int) Math.round(Math.sqrt(dx * dx + dz * dz) / 10.0) * 10;
    }

    /** Eight-point compass id of an offset (+x east, +z south). */
    public static String direction(double dx, double dz) {
        double degrees = Math.toDegrees(Math.atan2(dx, -dz));
        return DIRECTIONS[Math.floorMod((int) Math.round(degrees / 45.0), 8)];
    }

    public static Component directionName(double dx, double dz) {
        return Component.translatable("bleachmod.order.journal.dir." + direction(dx, dz));
    }

    /** Degrees from the player's facing to the offset: 0 = ahead, positive = to the right. */
    public static float relativeBearing(double dx, double dz, float playerYaw) {
        return Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - playerYaw);
    }

    /** In-game clock ("HH:MM") of a level dayTime. */
    public static String clock(long dayTime) {
        long inDay = Math.floorMod(dayTime, OrderData.DAY_TICKS);
        long hour = (inDay / 1000 + 6) % 24, minute = inDay % 1000 * 60 / 1000;
        return (hour < 10 ? "0" : "") + hour + ":" + (minute < 10 ? "0" : "") + minute;
    }

    /** Fraction of the Chain of Fate left, 0 once the soul turned. */
    public static float chainRatio(OrderInstance order) {
        if (order.plusTurned) return 0F;
        return Mth.clamp(order.plusChainTicks / (float) Math.max(1, order.plusChainTotal), 0F, 1F);
    }

    /**
     * {sp, fragments} to show: the real award once claimable, else the template values. A disguised order shows the
     * purification template so the reward does not give it away.
     * Template SP follows the viewer's point price, as at settlement (repetition and daily rules apply there).
     */
    public static int[] reward(OrderInstance order, Function<String, OrderTemplate> byId, Function<OrderType, List<OrderTemplate>> byType) {
        return reward(order, byId, byType, OrderRewards.BASE_POINT_PRICE);
    }

    public static int[] reward(OrderInstance order, Function<String, OrderTemplate> byId, Function<OrderType, List<OrderTemplate>> byType,
                               int pointPrice) {
        if (order.state == OrderState.CLAIMABLE) return new int[]{order.spAward, order.fragmentAward};
        OrderTemplate template = byId.apply(order.templateId);
        if (displayType(order) != order.type) {
            List<OrderTemplate> list = byType.apply(displayType(order));
            template = list.isEmpty() ? null : list.get(0);
        }
        return template == null ? new int[]{order.spAward, order.fragmentAward} : new int[]{OrderRewards.scaledBase(template.sp(), pointPrice), template.fragments()};
    }

    /** Completed counts per type, in the enum's order, only the types with at least one. */
    public static Map<OrderType, Integer> report(OrderData data) {
        Map<OrderType, Integer> lines = new LinkedHashMap<>();
        for (OrderType type : OrderType.values()) {
            int count = data.report.getOrDefault(type.id(), 0);
            if (count > 0) lines.put(type, count);
        }
        return lines;
    }

    public static int total(OrderData data) {
        return report(data).values().stream().mapToInt(Integer::intValue).sum();
    }

    /** How many seals the total has earned. */
    public static int seals(int total) {
        int earned = 0;
        for (int threshold : SEAL_THRESHOLDS) if (total >= threshold) earned++;
        return earned;
    }
}
