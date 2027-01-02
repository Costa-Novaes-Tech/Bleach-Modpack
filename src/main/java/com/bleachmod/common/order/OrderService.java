package com.bleachmod.common.order;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.c2s.OrderActionC2S;
import com.bleachmod.common.network.s2c.ActionFeedbackS2C;
import com.bleachmod.common.network.s2c.OrderAlertS2C;
import com.bleachmod.common.quest.MissionDifficultyService;
import com.bleachmod.common.quest.QuestProgress;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.spawn.HollowSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Order lifecycle on the server. Time is the server gameTime; the overloads that take it (and a site supplier) exist
 * so tests can drive the rules without waiting and without loaded terrain.
 */
public final class OrderService {
    public static final int MAX_OFFERED = 2;
    public static final int AUTO_MIN_TICKS = 9600;
    public static final int AUTO_MAX_TICKS = 14400;
    public static final int RETRY_TICKS = 1200;
    public static final int REQUEST_WAIT_TICKS = 3600;
    /** Share of an order Hollow's max health another Shinigami must deal to earn the order's SP. */
    public static final float CREDIT_SHARE = 0.20F;

    /** Why a request for an order was answered or refused. */
    public enum RequestResult { OFFERED, STAGE, WAIT, LIMIT, BUSY, NO_SITE }

    private static final class Credit {
        ServerPlayer player;
        float share;
    }

    /** Damage dealt by other players, per order; memory only. */
    private static final Map<UUID, Map<UUID, Credit>> CREDITS = new HashMap<>();

    private OrderService() {}

    // ---- offers ----

    /** Offers one order now (null type = weighted draw). Returns null when nothing can be offered. */
    @Nullable
    public static OrderInstance offer(ServerPlayer player, @Nullable OrderType type) {
        return offer(player, type, player.level().getGameTime(), () -> OrderSitePicker.pick(player, player.getRandom()));
    }

    /** {@link #offer(ServerPlayer, OrderType)} with an explicit clock and site source. */
    @Nullable
    public static OrderInstance offer(ServerPlayer player, @Nullable OrderType type, long now, Supplier<BlockPos> site) {
        PlayerData data = data(player);
        if (data == null || OrderEligibility.stage(data) == OrderDeviceStage.NONE) return null;
        OrderData orders = data.getOrders();
        if (orders.pending().size() >= MAX_OFFERED || player.level().dimension() != Level.OVERWORLD) return null;
        if (orders.rollDay(now)) SyncHelper.orders(player);
        List<OrderTemplate> pool = new ArrayList<>(OrderTemplateRegistry.all());
        pool.removeIf(template -> template.dailyLimit() > 0
                && orders.limitedToday.getOrDefault(template.id(), 0) >= template.dailyLimit());
        while (true) {
            OrderTemplate template = draw(pool, data.getCharacter().getPersonalEra(),
                    MissionDifficultyService.isPeaceful(player.level()), type, player.getRandom());
            if (template == null) return null;
            BlockPos center = siteFor(player, template, site);
            if (center != null) return offer(player, data, template, center, now);
            // Nowhere for this one. An ordinary order fits wherever a site exists, so only a tall enemy is worth another draw.
            if (!isTall(template)) return null;
            pool.remove(template);
        }
    }

    /** One given template, whatever its era, weight and daily limit (developer command). */
    @Nullable
    public static OrderInstance offerTemplate(ServerPlayer player, OrderTemplate template, long now, Supplier<BlockPos> site) {
        PlayerData data = data(player);
        if (data == null || OrderEligibility.stage(data) == OrderDeviceStage.NONE || data.getOrders().pending().size() >= MAX_OFFERED
                || player.level().dimension() != Level.OVERWORLD || MissionDifficultyService.isPeaceful(player.level()) && !template.peacefulAllowed()) return null;
        BlockPos center = siteFor(player, template, site);
        return center == null ? null : offer(player, data, template, center, now);
    }

    /** Enemies above this height need a site with that much open air. */
    private static final float TALL = 4;
    private static final int TALL_SITE_TRIES = 4;

    private static boolean isTall(OrderTemplate template) {
        return template.enemies().stream().anyMatch(enemy -> typeOf(enemy).getHeight() > TALL);
    }

    private static net.minecraft.world.entity.EntityType<?> typeOf(OrderTemplate.EnemySpec enemy) {
        return net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(net.minecraft.resources.ResourceLocation.tryParse(enemy.entity()));
    }

    @Nullable
    private static BlockPos siteFor(ServerPlayer player, OrderTemplate template, Supplier<BlockPos> site) {
        if (!isTall(template)) return site.get();
        for (int i = 0; i < TALL_SITE_TRIES; i++) {
            BlockPos center = site.get();
            if (center != null && hasRoom(player, template, center)) return center;
        }
        return null;
    }

    private static boolean hasRoom(ServerPlayer player, OrderTemplate template, BlockPos center) {
        for (OrderTemplate.EnemySpec enemy : template.enemies()) {
            if (typeOf(enemy).getHeight() <= TALL || !(typeOf(enemy).create(player.serverLevel()) instanceof Mob probe)) continue;
            boolean room = HollowSpawner.placeActor(player, probe, center, 0, 14, List.of());
            probe.discard();
            if (!room) return false;
        }
        return true;
    }

    private static OrderInstance offer(ServerPlayer player, PlayerData data, OrderTemplate template, BlockPos center, long now) {
        OrderData orders = data.getOrders();
        orders.rollDay(now);
        if (template.dailyLimit() > 0) orders.limitedToday.merge(template.id(), 1, Integer::sum);
        OrderInstance order = new OrderInstance();
        order.templateId = template.id();
        order.type = template.type();
        order.dimension = player.level().dimension().location();
        order.center = center.immutable();
        order.areaRadius = template.areaRadius();
        order.offeredAt = now;
        order.expiresAt = now + template.offerTicks();
        order.arrivalDayTime = player.level().getDayTime();
        order.plusChainTicks = template.plusChainTicks();
        order.plusChainTotal = Math.max(1, template.plusChainTicks());
        // D3: follow the new offer only when nothing else is being followed.
        if (data.getPlayerQuestData().getTrackedQuestId() == null
                && (orders.trackedOrder == null || orders.find(orders.trackedOrder) == null)) orders.trackedOrder = order.id;
        orders.add(order);
        alert(player, OrderAlertS2C.Kind.OFFER, order);
        SyncHelper.orders(player);
        return order;
    }

    /** Weighted draw over the templates open to this era and world; null when none fits. */
    @Nullable
    public static OrderTemplate draw(java.util.Collection<OrderTemplate> templates, int era, boolean peaceful,
                                     @Nullable OrderType type, RandomSource random) {
        List<OrderTemplate> open = new ArrayList<>();
        int total = 0;
        for (OrderTemplate template : templates) {
            if (era < template.minEra() || era > template.maxEra() || template.weight() <= 0) continue;
            if (peaceful && !template.peacefulAllowed() || type != null && template.type() != type) continue;
            open.add(template);
            total += template.weight();
        }
        if (total <= 0) return null;
        // Stable order: the registry map has none.
        open.sort(java.util.Comparator.comparing(OrderTemplate::id));
        int roll = random.nextInt(total);
        for (OrderTemplate template : open) if ((roll -= template.weight()) < 0) return template;
        return null;
    }

    /** True while a fight or a running combat mission holds new offers back. */
    public static boolean isBusy(PlayerData data) {
        if (data.getStatus().isInCombat()) return true;
        var quests = data.getPlayerQuestData();
        for (String key : quests.getAcceptedQuestIds()) {
            QuestProgress progress = quests.getProgress(key);
            if (progress != null && progress.isEncounterStarted()
                    && MissionDifficultyService.isCombatMission(QuestRegistry.getQuest(key))) return true;
        }
        return false;
    }

    /** The "request order" button: own device only, with a wait. */
    public static RequestResult request(ServerPlayer player, long now, Supplier<BlockPos> site) {
        PlayerData data = data(player);
        if (data == null) return RequestResult.STAGE;
        OrderDeviceStage stage = OrderEligibility.stage(data);
        if (stage != OrderDeviceStage.OWN_DEVICE && stage != OrderDeviceStage.SUBSTITUTE_BADGE) return RequestResult.STAGE;
        OrderData orders = data.getOrders();
        if (now < orders.requestReadyAt) return RequestResult.WAIT;
        if (orders.pending().size() >= MAX_OFFERED) return RequestResult.LIMIT;
        if (isBusy(data)) return RequestResult.BUSY;
        // The wait is set before the offer so its sync carries it.
        long previous = orders.requestReadyAt;
        orders.requestReadyAt = now + REQUEST_WAIT_TICKS;
        if (offer(player, null, now, site) == null) {
            orders.requestReadyAt = previous;
            return RequestResult.NO_SITE;
        }
        return RequestResult.OFFERED;
    }

    // ---- client actions ----

    /** Every journal, HUD and device request; installed on {@link OrderHooks#ORDERS}. Nothing from the client is trusted. */
    public static void handle(ServerPlayer player, OrderActionC2S.Action action, @Nullable UUID id) {
        PlayerData data = data(player);
        if (data == null || !Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())) return;
        OrderData orders = data.getOrders();
        long now = player.level().getGameTime();
        if (action == OrderActionC2S.Action.TOGGLE_DND) {
            orders.doNotDisturb = !orders.doNotDisturb;
            SyncHelper.orders(player);
            return;
        }
        if (action == OrderActionC2S.Action.REQUEST) {
            RequestResult result = request(player, now, () -> OrderSitePicker.pick(player, player.getRandom()));
            if (result != RequestResult.OFFERED) {
                ActionFeedbackS2C.refuse(player, Component.translatable(
                        "message.bleachmod.order.request." + result.name().toLowerCase(java.util.Locale.ROOT)));
            }
            return;
        }
        OrderInstance order = id == null ? null : orders.find(id);
        if (order == null || OrderEligibility.stage(data) == OrderDeviceStage.NONE) return;
        switch (action) {
            case ACCEPT -> {
                if (activate(order, now)) SyncHelper.orders(player);
            }
            case TRACK -> {
                if (id.equals(orders.trackedOrder)) orders.trackedOrder = null;
                else {
                    if (order.state == OrderState.MISSED) return;
                    orders.trackedOrder = id;
                    activate(order, now);
                }
                SyncHelper.orders(player);
            }
            case CLAIM -> claim(player, data, order);
            case DISMISS -> {
                // A finished order still owes its prize: it can only be claimed.
                if (order.state != OrderState.CLAIMABLE) drop(player, orders, order);
            }
            default -> { }
        }
    }

    private static boolean activate(OrderInstance order, long now) {
        if (order.state != OrderState.OFFERED) return false;
        OrderTemplate template = OrderTemplateRegistry.get(order.templateId);
        order.state = OrderState.ACTIVE;
        order.expiresAt = template != null && template.durationTicks() > 0 ? now + template.durationTicks() : 0;
        return true;
    }

    private static void claim(ServerPlayer player, PlayerData data, OrderInstance order) {
        if (order.state != OrderState.CLAIMABLE) return;
        OrderData orders = data.getOrders();
        orders.remove(order.id);
        if (order.id.equals(orders.trackedOrder)) orders.trackedOrder = null;
        OrderRewards.pay(player, data, order);
        SyncHelper.full(player);
        SyncHelper.orders(player);
    }

    private static void drop(ServerPlayer player, OrderData orders, OrderInstance order) {
        boolean staged = order.state == OrderState.ACTIVE && order.arrived;
        orders.remove(order.id);
        order.state = OrderState.MISSED;
        if (order.id.equals(orders.trackedOrder)) orders.trackedOrder = null;
        CREDITS.remove(order.id);
        if (staged) OrderHooks.ARRIVAL.end(player, order);
        SyncHelper.orders(player);
    }

    /** Development: removes every order and what it staged, and resets the offer and request waits. */
    public static void clear(ServerPlayer player) {
        PlayerData data = data(player);
        if (data == null) return;
        OrderData orders = data.getOrders();
        for (OrderInstance order : new ArrayList<>(orders.orders)) drop(player, orders, order);
        orders.trackedOrder = null;
        orders.nextAutoOfferAt = 0;
        orders.requestReadyAt = 0;
        SyncHelper.orders(player);
    }

    /** Development: accepts an offered order right away. */
    public static void accept(ServerPlayer player, OrderInstance order) {
        if (activate(order, player.level().getGameTime())) SyncHelper.orders(player);
    }

    // ---- end states ----

    /** The objective is done: ACTIVE becomes CLAIMABLE, with alert and sync. Does nothing in any other state. */
    public static void resolve(ServerPlayer player, OrderInstance order) {
        resolve(player, order, player.level().getGameTime());
    }

    public static void resolve(ServerPlayer player, OrderInstance order, long now) {
        PlayerData data = data(player);
        if (data == null || order.state != OrderState.ACTIVE) return;
        OrderData orders = data.getOrders();
        orders.rollDay(now);
        OrderTemplate template = OrderTemplateRegistry.get(order.templateId);
        if (template == null) template = OrderTemplateRegistry.byType(order.type).stream().findFirst().orElse(null);
        order.state = OrderState.CLAIMABLE;
        order.expiresAt = 0;
        int price = data.getAttributes().typicalCost();
        order.spAward = OrderRewards.settleSp(orders, order, template == null ? 0 : OrderRewards.scaledBase(template.sp(), price));
        order.fragmentAward = template == null || order.type == OrderType.RESOLVED ? 0 : template.fragments();
        if (order.arrived) OrderHooks.ARRIVAL.end(player, order);
        payHelpers(player, order, price);
        alert(player, order.resolvedByOther ? OrderAlertS2C.Kind.RESOLVED_BY_OTHER : OrderAlertS2C.Kind.COMPLETED, order);
        SyncHelper.orders(player);
    }

    /** The order is lost without punishment (a fleeing Hollow escaped, time ran out): becomes MISSED. */
    public static void miss(ServerPlayer player, OrderInstance order) {
        PlayerData data = data(player);
        if (data == null || order.state != OrderState.OFFERED && order.state != OrderState.ACTIVE) return;
        OrderData orders = data.getOrders();
        boolean staged = order.state == OrderState.ACTIVE && order.arrived;
        order.state = OrderState.MISSED;
        order.expiresAt = 0;
        if (order.id.equals(orders.trackedOrder)) orders.trackedOrder = null;
        CREDITS.remove(order.id);
        if (staged) OrderHooks.ARRIVAL.end(player, order);
        alert(player, OrderAlertS2C.Kind.MISSED, order);
        SyncHelper.orders(player);
    }

    /** SP for one lure kill, under the shared daily limit. Grants it and returns the amount. */
    public static int awardLureKill(ServerPlayer player) {
        return awardLureKill(player, player.level().getGameTime());
    }

    public static int awardLureKill(ServerPlayer player, long now) {
        PlayerData data = data(player);
        if (data == null || !Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())) return 0;
        boolean changed = data.getOrders().rollDay(now);
        int before = data.getOrders().ordersToday;
        int sp = OrderRewards.lureKill(player, data);
        if (sp > 0) SyncHelper.progression(player);
        if (sp > 0) SyncHelper.resources(player);
        if (changed || before != data.getOrders().ordersToday) SyncHelper.orders(player);
        return sp;
    }

    // ---- world ----

    /** Once per server tick for each living player. */
    public static void tick(ServerPlayer player) {
        tick(player, player.level().getGameTime(), () -> OrderSitePicker.pick(player, player.getRandom()));
    }

    public static void tick(ServerPlayer player, long now, Supplier<BlockPos> site) {
        PlayerData data = data(player);
        if (data == null || !player.isAlive()) return;
        OrderData orders = data.getOrders();
        boolean changed = false;
        boolean second = now % 20 == 0;
        if (second && orders.rollDay(now)) changed = true;
        boolean eligible = OrderEligibility.stage(data) != OrderDeviceStage.NONE;

        for (OrderInstance order : new ArrayList<>(orders.orders)) {
            if (order.state != OrderState.OFFERED && order.state != OrderState.ACTIVE) continue;
            if (order.expiresAt > 0 && now >= order.expiresAt) {
                miss(player, order);
                continue;
            }
            if (!eligible || !player.level().dimension().location().equals(order.dimension)) continue;
            // Vanilla removes Hollows on Peaceful: a combat order waits instead of staging.
            OrderTemplate template = OrderTemplateRegistry.get(order.templateId);
            if (MissionDifficultyService.isPeaceful(player.level()) && (template == null || !template.peacefulAllowed())) {
                if (order.arrived) changed |= unstage(player, order);
                continue;
            }
            if (!order.arrived) {
                double x = player.getX() - (order.center.getX() + .5), z = player.getZ() - (order.center.getZ() + .5);
                if (x * x + z * z > (double) order.areaRadius * order.areaRadius) continue;
                activate(order, now);
                order.arrived = true;
                changed = true;
                OrderHooks.ARRIVAL.begin(player, order);
            }
            if (order.state == OrderState.ACTIVE) OrderHooks.ARRIVAL.tick(player, order);
        }

        if (second && eligible && player.level().dimension() == Level.OVERWORLD) {
            if (orders.nextAutoOfferAt <= 0) {
                orders.nextAutoOfferAt = now + nextInterval(player.getRandom());
                changed = true;
            } else if (now >= orders.nextAutoOfferAt && !isBusy(data)) {
                long due = orders.nextAutoOfferAt;
                // Scheduled before the offer so its sync carries the new time.
                orders.nextAutoOfferAt = now + nextInterval(player.getRandom());
                if (offer(player, null, now, site) == null) orders.nextAutoOfferAt = now + RETRY_TICKS;
                changed |= orders.nextAutoOfferAt != due;
            }
        }
        if (changed) SyncHelper.orders(player);
    }

    private static int nextInterval(RandomSource random) {
        return AUTO_MIN_TICKS + random.nextInt(AUTO_MAX_TICKS - AUTO_MIN_TICKS + 1);
    }

    /**
     * Death, logout, login and dimension change: an active order survives, but what was staged is removed and the
     * order restages when its owner returns.
     */
    public static void suspend(ServerPlayer player) {
        PlayerData data = data(player);
        if (data == null) return;
        boolean changed = false;
        for (OrderInstance order : data.getOrders().active()) {
            if (order.arrived) changed |= unstage(player, order);
        }
        if (changed) SyncHelper.orders(player);
    }

    private static boolean unstage(ServerPlayer player, OrderInstance order) {
        OrderHooks.ARRIVAL.end(player, order);
        order.arrived = false;
        order.kills = 0;
        order.actors.clear();
        CREDITS.remove(order.id);
        return true;
    }

    /** A tagged order mob died. Only hostile mobs count. */
    public static void onOrderMobDeath(ServerPlayer owner, Mob mob) {
        PlayerData data = data(owner);
        UUID id = HollowSpawner.orderId(mob);
        OrderInstance order = data == null || id == null ? null : data.getOrders().find(id);
        if (order == null || order.state != OrderState.ACTIVE || !(mob instanceof Enemy)) return;
        order.kills++;
        boolean done = order.required > 0 && order.kills >= order.required && switch (order.type) {
            case PURIFICATION, PACK, FLEEING -> true;
            case PLUS_RESCUE -> order.plusTurned;
            case RESOLVED -> false;
        };
        if (done) resolve(owner, order);
        else SyncHelper.orders(owner);
    }

    /** True for a loaded order mob that no staging owns any more. */
    public static boolean isOrphan(ServerPlayer owner, Entity mob, UUID orderId) {
        PlayerData data = data(owner);
        OrderInstance order = data == null ? null : data.getOrders().find(orderId);
        return order == null || order.state != OrderState.ACTIVE || !order.arrived
                || !order.actors.isEmpty() && !order.actors.contains(mob.getUUID());
    }

    // ---- co-op ----

    /** Damage another Shinigami dealt to an order Hollow (call before it is applied). */
    public static void recordDamage(ServerPlayer helper, Mob mob, float amount) {
        UUID id = HollowSpawner.orderId(mob);
        if (id == null || !(mob instanceof Enemy) || amount <= 0 || mob.getMaxHealth() <= 0) return;
        var tag = mob.getPersistentData();
        if (tag.hasUUID(Reference.TAG_QUEST_OWNER) && tag.getUUID(Reference.TAG_QUEST_OWNER).equals(helper.getUUID())) return;
        PlayerData data = data(helper);
        if (data == null || !Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())) return;
        Credit credit = CREDITS.computeIfAbsent(id, key -> new HashMap<>()).computeIfAbsent(helper.getUUID(), key -> new Credit());
        credit.player = helper;
        credit.share += Math.min(amount, mob.getHealth()) / mob.getMaxHealth();
    }

    private static void payHelpers(ServerPlayer owner, OrderInstance order, int ownerPrice) {
        Map<UUID, Credit> credits = CREDITS.remove(order.id);
        if (credits == null || order.spAward <= 0) return;
        MinecraftServer server = ((ServerLevel) owner.level()).getServer();
        credits.forEach((id, credit) -> {
            // A small tolerance: the shares of several hits are summed in floating point.
            if (id.equals(owner.getUUID()) || credit.share < CREDIT_SHARE - 1.0E-4F) return;
            ServerPlayer helper = server.getPlayerList().getPlayer(id);
            if (helper == null) helper = credit.player;
            PlayerData data = helper.isRemoved() ? null : data(helper);
            if (data == null) return;
            // Same order, but at the helper's own price: a strong friend does not inflate a newcomer's share.
            int sp = Math.round(order.spAward * (float) OrderRewards.scaledBase(100, data.getAttributes().typicalCost())
                    / OrderRewards.scaledBase(100, ownerPrice));
            data.getResources().addTrainingPoints(sp);
            SyncHelper.progression(helper);
            SyncHelper.resources(helper);
            helper.displayClientMessage(Component.translatable("message.bleachmod.order.coop_credit", sp), false);
        });
    }

    /** Server stop: forget the in-memory damage records. */
    public static void reset() {
        CREDITS.clear();
    }

    @Nullable
    private static PlayerData data(ServerPlayer player) {
        return PlayerCapability.get(player).orElse(null);
    }

    private static void alert(ServerPlayer player, OrderAlertS2C.Kind kind, OrderInstance order) {
        NetworkHandler.sendToPlayer(new OrderAlertS2C(kind, order.id, order.type), player);
    }
}
