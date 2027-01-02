package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.c2s.OrderActionC2S;
import com.bleachmod.common.order.*;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestStatus;
import com.bleachmod.common.spawn.HollowSpawner;
import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.StorySite;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.init.ModItems;
import com.bleachmod.server.events.OrderEvents;
import com.bleachmod.server.world.BleachDimensions;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/** Denreishinki order rules, driven with an explicit clock and site source (no waiting, no far terrain). */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class OrderServiceGameTests {
    /** A clock far past anything a test world reaches, at the start of an order day. */
    private static final long NOW = OrderData.DAY_TICKS * 1000;

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "order_test"));
        data(player).initializeShinigami();
        data(player).getOrders().ownDevice = true;
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        return player;
    }

    private static PlayerData data(FakePlayer player) {
        return PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("no player data"));
    }

    private static BlockPos far(FakePlayer player) { return player.blockPosition().offset(100, 0, 0); }

    private static OrderInstance offer(FakePlayer player, OrderType type, long now) {
        return OrderService.offer(player, type, now, () -> far(player));
    }

    /** Offers, accepts and resolves one order; returns the SP fixed on it. */
    private static int finish(FakePlayer player, OrderType type, long now, boolean turned) {
        OrderInstance order = offer(player, type, now);
        OrderService.accept(player, order);
        order.plusTurned = turned;
        OrderService.resolve(player, order, now);
        data(player).getOrders().remove(order.id);
        return order.spAward;
    }

    private static HollowEntity hollow(GameTestHelper helper, FakePlayer owner, OrderInstance order) {
        HollowEntity hollow = ModEntities.HOLLOW.get().create(helper.getLevel());
        hollow.moveTo(owner.getX() + 2, owner.getY(), owner.getZ());
        HollowSpawner.tagOrder(hollow, owner, order.id);
        return hollow;
    }

    @GameTest(template = "empty")
    public static void orderOffersStopAtTwoAndExpireWithoutPenalty(GameTestHelper helper) {
        FakePlayer player = player(helper);
        PlayerData data = data(player);
        data.getResources().addTrainingPoints(100);
        OrderInstance first = offer(player, OrderType.PURIFICATION, NOW);
        OrderInstance second = offer(player, OrderType.PACK, NOW);
        helper.assertTrue(first != null && second != null && offer(player, null, NOW) == null, "At most two pending offers");
        helper.assertTrue(first.id.equals(data.getOrders().trackedOrder), "D3: only the first offer is followed");
        OrderService.tick(player, first.expiresAt - 1, () -> null);
        helper.assertTrue(first.state == OrderState.OFFERED, "Expired early");
        OrderService.tick(player, first.expiresAt, () -> null);
        helper.assertTrue(first.state == OrderState.MISSED && second.state == OrderState.MISSED, "Offers must be missed");
        helper.assertTrue(data.getOrders().trackedOrder == null && data.getResources().getTrainingPoints() == 100
                && data.getOrders().streak == 0 && data.getOrders().ordersToday == 0, "Missing must not punish");

        FakePlayer timed = player(helper);
        OrderInstance fleeing = offer(timed, OrderType.FLEEING, NOW);
        OrderService.accept(timed, fleeing);
        helper.assertTrue(fleeing.expiresAt > timed.level().getGameTime(), "Fleeing has a time limit");
        OrderService.tick(timed, fleeing.expiresAt, () -> null);
        helper.assertTrue(fleeing.state == OrderState.MISSED, "Active time limit must miss the order");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderTrackingFollowsD3(GameTestHelper helper) {
        FakePlayer player = player(helper);
        data(player).getPlayerQuestData().acceptQuest(OrderEligibility.M1_KEY, QuestRegistry.getQuest(OrderEligibility.M1_KEY));
        data(player).getPlayerQuestData().setTrackedQuestId(OrderEligibility.M1_KEY);
        OrderInstance order = offer(player, OrderType.PURIFICATION, NOW);
        helper.assertTrue(data(player).getOrders().trackedOrder == null, "A tracked quest keeps the compass");
        OrderService.handle(player, OrderActionC2S.Action.TRACK, order.id);
        helper.assertTrue(order.id.equals(data(player).getOrders().trackedOrder) && order.state == OrderState.ACTIVE,
                "TRACK must follow and accept");
        OrderService.handle(player, OrderActionC2S.Action.TRACK, order.id);
        helper.assertTrue(data(player).getOrders().trackedOrder == null && order.state == OrderState.ACTIVE, "TRACK toggles off");
        OrderService.handle(player, OrderActionC2S.Action.CLAIM, order.id);
        helper.assertTrue(data(player).getOrders().find(order.id) != null, "An unfinished order cannot be claimed");
        OrderService.handle(player, OrderActionC2S.Action.DISMISS, order.id);
        helper.assertTrue(data(player).getOrders().orders.isEmpty(), "DISMISS removes the order");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderRequestNeedsOwnDeviceAndWaits(GameTestHelper helper) {
        FakePlayer relay = player(helper);
        data(relay).getOrders().ownDevice = false;
        data(relay).getPlayerQuestData().getOrCreateProgress(OrderEligibility.M1_KEY).setStatus(QuestStatus.SUCCESS);
        helper.assertTrue(OrderService.request(relay, NOW, () -> far(relay)) == OrderService.RequestResult.STAGE, "Relay cannot request");

        FakePlayer player = player(helper);
        helper.assertTrue(OrderService.request(player, NOW, () -> null) == OrderService.RequestResult.NO_SITE
                && data(player).getOrders().requestReadyAt == 0, "A failed request costs no wait");
        helper.assertTrue(OrderService.request(player, NOW, () -> far(player)) == OrderService.RequestResult.OFFERED, "Request");
        helper.assertTrue(OrderService.request(player, NOW + OrderService.REQUEST_WAIT_TICKS - 1, () -> far(player))
                == OrderService.RequestResult.WAIT, "Three minute wait");
        data(player).getStatus().refreshCombat(100);
        helper.assertTrue(OrderService.request(player, NOW + OrderService.REQUEST_WAIT_TICKS, () -> far(player))
                == OrderService.RequestResult.BUSY, "No request in combat");
        data(player).getStatus().clearCombat();
        helper.assertTrue(OrderService.request(player, NOW + OrderService.REQUEST_WAIT_TICKS, () -> far(player))
                == OrderService.RequestResult.OFFERED, "Wait is over");
        helper.assertTrue(OrderService.request(player, NOW + 2L * OrderService.REQUEST_WAIT_TICKS, () -> far(player))
                == OrderService.RequestResult.LIMIT, "Two pending offers at most");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderAutoOfferIsScheduledAndSkipsCombat(GameTestHelper helper) {
        FakePlayer player = player(helper);
        OrderData orders = data(player).getOrders();
        OrderService.tick(player, NOW, () -> far(player));
        long due = orders.nextAutoOfferAt;
        helper.assertTrue(orders.orders.isEmpty() && due >= NOW + OrderService.AUTO_MIN_TICKS
                && due <= NOW + OrderService.AUTO_MAX_TICKS, "First tick only schedules");
        long later = NOW + 20L * 1000;
        data(player).getStatus().refreshCombat(100);
        OrderService.tick(player, later, () -> far(player));
        helper.assertTrue(orders.orders.isEmpty(), "No offer during a fight");
        data(player).getStatus().clearCombat();
        OrderService.tick(player, later, () -> null);
        helper.assertTrue(orders.orders.isEmpty() && orders.nextAutoOfferAt == later + OrderService.RETRY_TICKS, "No site: retry");
        OrderService.tick(player, later + OrderService.RETRY_TICKS, () -> far(player));
        helper.assertTrue(orders.pending().size() == 1, "Automatic offer");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderOtherRacesNeverReceive(GameTestHelper helper) {
        FakePlayer quincy = player(helper);
        data(quincy).getCharacter().setRace(Reference.RACE_QUINCY);
        OrderService.tick(quincy, NOW, () -> far(quincy));
        helper.assertTrue(offer(quincy, null, NOW) == null
                && OrderService.request(quincy, NOW, () -> far(quincy)) == OrderService.RequestResult.STAGE
                && OrderService.awardLureKill(quincy, NOW) == 0, "Only Shinigami get orders");
        helper.assertTrue(data(quincy).getOrders().orders.isEmpty() && data(quincy).getOrders().nextAutoOfferAt == 0, "Nothing scheduled");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderArrivalActivatesAndSuspendRestages(GameTestHelper helper) {
        FakePlayer player = player(helper);
        OrderInstance order = OrderService.offer(player, OrderType.PURIFICATION, NOW, player::blockPosition);
        OrderService.tick(player, NOW + 1, () -> null);
        helper.assertTrue(order.state == OrderState.ACTIVE && order.arrived, "Walking into the area activates");
        order.kills = 1;
        order.actors.add(UUID.randomUUID());
        OrderService.suspend(player);
        helper.assertTrue(order.state == OrderState.ACTIVE && !order.arrived && order.kills == 0 && order.actors.isEmpty(),
                "A suspended order survives and restages");
        OrderService.clear(player);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "order_sites")
    public static void orderSiteRules(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos floor = new BlockPos(origin.getX(), level.getMaxBuildHeight() - 30, origin.getZ());
        BlockPos feet = floor.above();
        level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        BlockPos from = feet.offset(-60, 0, 0);
        List<net.minecraft.world.level.levelgen.structure.BoundingBox> none = List.of();
        helper.assertTrue(OrderSitePicker.acceptable(level, feet, from, none), "A dry open platform must fit");
        helper.assertTrue(!OrderSitePicker.acceptable(level, feet, feet.offset(-47, 0, 0), none)
                && !OrderSitePicker.acceptable(level, feet, feet.offset(-161, 0, 0), none), "48 to 160 blocks");

        level.setBlockAndUpdate(feet, Blocks.WATER.defaultBlockState());
        helper.assertTrue(!OrderSitePicker.acceptable(level, feet, from, none), "Wet spot accepted");
        level.setBlockAndUpdate(feet, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(floor.above(4), Blocks.STONE.defaultBlockState());
        helper.assertTrue(!OrderSitePicker.acceptable(level, feet, from, none), "Roofed spot accepted");
        level.setBlockAndUpdate(floor.above(4), Blocks.AIR.defaultBlockState());

        KarakuraSites sites = new KarakuraSites();
        // Just outside the site's footprint but inside the margin.
        sites.put(StorySite.URAHARA_SHOP, Level.OVERWORLD, feet.offset(OrderSitePicker.SITE_MARGIN - 1, 0, 0), java.util.Map.of(), false);
        helper.assertTrue(!OrderSitePicker.acceptable(level, feet, from, OrderSitePicker.keepOut(level, sites)), "Near a story site");
        sites.put(StorySite.URAHARA_SHOP, Level.OVERWORLD, feet.offset(OrderSitePicker.SITE_MARGIN + 8, 0, 0), java.util.Map.of(), false);
        helper.assertTrue(OrderSitePicker.acceptable(level, feet, from, OrderSitePicker.keepOut(level, sites)), "A far site blocks nothing");
        level.setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());

        ServerLevel dangai = level.getServer().getLevel(BleachDimensions.DANGAI);
        helper.assertTrue(dangai != null, "Dangai missing");
        FakePlayer lost = new FakePlayer(dangai, new GameProfile(UUID.randomUUID(), "order_dangai"));
        helper.assertTrue(OrderSitePicker.pick(lost, lost.getRandom()) == null, "No order in the Dangai");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderPeacefulDrawsOnlyRescue(GameTestHelper helper) {
        var templates = OrderTemplateRegistry.all();
        var random = net.minecraft.util.RandomSource.create(7);
        for (int i = 0; i < 50; i++) {
            OrderTemplate template = OrderService.draw(templates, 1, true, null, random);
            helper.assertTrue(template != null && template.type() == OrderType.PLUS_RESCUE && template.sp() == 30,
                    "Peaceful offers only the rescue, with the same SP");
        }
        helper.assertTrue(OrderService.draw(templates, 1, true, OrderType.PACK, random) == null, "No combat order on Peaceful");
        int total = templates.stream().filter(t -> t.minEra() <= 1).mapToInt(OrderTemplate::weight).sum();
        int resolved = OrderTemplateRegistry.byType(OrderType.RESOLVED).stream().mapToInt(OrderTemplate::weight).sum();
        helper.assertTrue(resolved * 12 == total, "Resolved must be 1 in 12: " + resolved + "/" + total);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theGillianIsRareAndOnlyOfItsArcs(GameTestHelper helper) {
        var random = net.minecraft.util.RandomSource.create(11);
        for (int era : new int[]{1, 2, 4, 5}) {
            int seen = 0;
            for (int i = 0; i < 2000; i++) if (OrderService.draw(OrderTemplateRegistry.all(), era, false, null, random).foe() != null) seen++;
            boolean open = era >= 2 && era <= 4;
            helper.assertTrue(open ? seen > 130 && seen < 270 : seen == 0, "Era " + era + " drew it " + seen + " times in 2000");
        }
        helper.assertTrue(OrderService.draw(OrderTemplateRegistry.all(), 2, true, OrderType.PURIFICATION, random) == null, "Never on Peaceful");
        // No open air for a giant at this unloaded site: the draw always falls back to an ordinary order.
        for (int i = 0; i < 40; i++) {
            FakePlayer player = player(helper);
            data(player).getCharacter().setPersonalEra(2);
            OrderInstance order = offer(player, OrderType.PURIFICATION, NOW);
            helper.assertTrue(order != null && "purification_01".equals(order.templateId), "No room must give the ordinary order");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderRepeatDecayAndResets(GameTestHelper helper) {
        FakePlayer player = player(helper);
        int[] expected = {25, 19, 13, 10, 10};
        for (int i = 0; i < expected.length; i++) {
            int sp = finish(player, OrderType.PURIFICATION, NOW, false);
            helper.assertTrue(sp == expected[i], "Repeat " + i + " paid " + sp);
        }
        // A new day keeps the chain but clears the daily limit.
        long day = NOW + OrderData.DAY_TICKS;
        helper.assertTrue(finish(player, OrderType.PACK, day, false) == 40, "Another type resets");
        helper.assertTrue(finish(player, OrderType.PURIFICATION, day, false) == 25, "Back to full");
        var quest = QuestRegistry.getQuest(OrderEligibility.M1_KEY);
        OrderEvents.campaignCompleted(new com.bleachmod.common.events.BleachEvents.QuestCompletedEvent(player, OrderEligibility.M1_KEY, quest));
        helper.assertTrue(finish(player, OrderType.PURIFICATION, day, false) == 25, "A campaign mission resets");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderDailyLimitTurnedAndResolvedPrizes(GameTestHelper helper) {
        FakePlayer player = player(helper);
        for (int i = 0; i < 6; i++) {
            OrderType type = i % 2 == 0 ? OrderType.PURIFICATION : OrderType.PACK;
            int sp = finish(player, type, NOW, false);
            helper.assertTrue(sp == (i % 2 == 0 ? 25 : 40), "Full prize expected, got " + sp);
        }
        helper.assertTrue(finish(player, OrderType.PURIFICATION, NOW, false) == 13, "Seventh order of the day is halved");
        helper.assertTrue(finish(player, OrderType.PACK, NOW + OrderData.DAY_TICKS - 1, false) == 20, "Same day");
        long next = NOW + OrderData.DAY_TICKS;
        helper.assertTrue(finish(player, OrderType.PURIFICATION, next, false) == 25, "Next day resets by gameTime");
        helper.assertTrue(finish(player, OrderType.PLUS_RESCUE, next, true) == 15, "A turned Plus halves the prize");
        OrderInstance resolved = offer(player, OrderType.RESOLVED, next);
        OrderService.accept(player, resolved);
        OrderService.resolve(player, resolved, next);
        helper.assertTrue(resolved.spAward == 5 && resolved.fragmentAward == 0, "Resolved order: 5 SP, no fragments");

        FakePlayer lure = player(helper);
        helper.assertTrue(OrderService.awardLureKill(lure, NOW) == OrderRewards.LURE_KILL_SP, "Lure kill prize");
        int paid = OrderRewards.LURE_KILL_SP;
        for (int i = 1; i < 100; i++) paid += OrderService.awardLureKill(lure, NOW);
        helper.assertTrue(paid == OrderRewards.LURE_DAILY_KILL_CAP * OrderRewards.LURE_KILL_SP
                && data(lure).getResources().getTrainingPoints() == paid, "Lure daily cap: " + paid);
        helper.assertTrue(data(lure).getOrders().ordersToday == 6, "Eight lure kills count as one order");
        helper.assertTrue(OrderService.awardLureKill(lure, NOW + OrderData.DAY_TICKS) == OrderRewards.LURE_KILL_SP, "New day");
        data(lure).getOrders().ordersToday = 6;
        helper.assertTrue(OrderService.awardLureKill(lure, NOW + OrderData.DAY_TICKS) == 1, "Halved after the order limit");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderClaimPaysOnce(GameTestHelper helper) {
        FakePlayer player = player(helper);
        PlayerData data = data(player);
        OrderInstance order = offer(player, OrderType.PACK, NOW);
        OrderService.accept(player, order);
        OrderService.resolve(player, order, NOW);
        helper.assertTrue(order.state == OrderState.CLAIMABLE && data.getResources().getTrainingPoints() == 0, "Paid on claim only");
        OrderService.handle(player, OrderActionC2S.Action.DISMISS, order.id);
        OrderService.handle(player, OrderActionC2S.Action.CLAIM, order.id);
        OrderService.handle(player, OrderActionC2S.Action.CLAIM, order.id);
        helper.assertTrue(data.getResources().getTrainingPoints() == 40, "Claim must pay exactly once");
        helper.assertTrue(player.getInventory().countItem(ModItems.MASK_FRAGMENT.get()) == 2, "Two mask fragments");
        helper.assertTrue(data.getOrders().report.get("pack") == 1 && data.getOrders().orders.isEmpty()
                && data.getOrders().trackedOrder == null, "Report and cleanup");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderKillsCountByType(GameTestHelper helper) {
        FakePlayer player = player(helper);
        for (OrderType type : new OrderType[]{OrderType.PURIFICATION, OrderType.PACK, OrderType.FLEEING}) {
            OrderInstance order = offer(player, type, NOW);
            OrderService.accept(player, order);
            order.required = 2;
            OrderService.onOrderMobDeath(player, hollow(helper, player, order));
            helper.assertTrue(order.state == OrderState.ACTIVE && order.kills == 1, type + " resolved early");
            OrderService.onOrderMobDeath(player, hollow(helper, player, order));
            helper.assertTrue(order.state == OrderState.CLAIMABLE, type + " must resolve");
        }
        OrderInstance plus = offer(player, OrderType.PLUS_RESCUE, NOW);
        OrderService.accept(player, plus);
        plus.required = 1;
        OrderService.onOrderMobDeath(player, hollow(helper, player, plus));
        helper.assertTrue(plus.state == OrderState.ACTIVE, "A rescue waits for the Konso");
        plus.plusTurned = true;
        plus.required = 2;
        OrderService.onOrderMobDeath(player, hollow(helper, player, plus));
        helper.assertTrue(plus.state == OrderState.CLAIMABLE, "A turned rescue resolves by kills");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderDamageCreditPaidOnce(GameTestHelper helper) {
        FakePlayer owner = player(helper);
        FakePlayer relevant = player(helper);
        FakePlayer minor = player(helper);
        OrderInstance order = offer(owner, OrderType.PURIFICATION, NOW);
        OrderService.accept(owner, order);
        HollowEntity hollow = hollow(helper, owner, order);
        float max = hollow.getMaxHealth();
        OrderService.recordDamage(relevant, hollow, max * .1F);
        OrderService.recordDamage(relevant, hollow, max * .1F);
        OrderService.recordDamage(minor, hollow, max * .19F);
        OrderService.recordDamage(owner, hollow, max);
        OrderService.resolve(owner, order, NOW);
        OrderService.resolve(owner, order, NOW);
        helper.assertTrue(data(relevant).getResources().getTrainingPoints() == order.spAward, "Helper gets the SP once");
        helper.assertTrue(data(minor).getResources().getTrainingPoints() == 0, "Below 20% earns nothing");
        helper.assertTrue(data(owner).getResources().getTrainingPoints() == 0, "Owner is paid on claim");
        helper.assertTrue(relevant.getInventory().countItem(ModItems.MASK_FRAGMENT.get()) == 0, "No fragments for help");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderHollowsNeverAdvanceCampaignQuests(GameTestHelper helper) {
        FakePlayer player = player(helper);
        var quests = data(player).getPlayerQuestData();
        var quest = QuestRegistry.allQuests().stream().filter(q -> q.hasKillObjective()
                && q.getStory() != null && q.getStory().dimension().equals(Level.OVERWORLD.location())).findFirst().orElse(null);
        helper.assertTrue(quest != null, "No overworld kill quest in the catalog");
        String key = quest.getQuestKey();
        quests.acceptQuest(key, quest);
        quests.getProgress(key).setEncounterStarted(true);
        OrderInstance order = offer(player, OrderType.PURIFICATION, NOW);
        OrderService.accept(player, order);
        hollow(helper, player, order).die(helper.getLevel().damageSources().playerAttack(player));
        for (int i = 0; i < quest.getObjectives().size(); i++)
            helper.assertTrue(quests.getProgress(key).getObjectiveProgress(i) == 0, "Order kill advanced " + key);
        helper.succeed();
    }
}
