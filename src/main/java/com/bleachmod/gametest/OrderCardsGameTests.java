package com.bleachmod.gametest;

import com.bleachmod.common.order.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Presentation rules of the journal's Orders tab. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class OrderCardsGameTests {
    private static OrderInstance order(OrderType type, OrderState state, long expiresAt) {
        OrderInstance o = new OrderInstance();
        o.type = type;
        o.state = state;
        o.templateId = type.id() + "_01";
        o.expiresAt = expiresAt;
        return o;
    }

    private static String key(Component c) {
        return c.getContents() instanceof TranslatableContents t ? t.getKey() : c.getString();
    }

    private static String arg(Component c) {
        return String.valueOf(((TranslatableContents) c.getContents()).getArgs()[0]);
    }

    @GameTest(template = "empty")
    public static void orderCardsSortByUrgency(GameTestHelper helper) {
        OrderInstance missed = order(OrderType.PACK, OrderState.MISSED, 100);
        OrderInstance claim = order(OrderType.PURIFICATION, OrderState.CLAIMABLE, 0);
        OrderInstance offerLate = order(OrderType.PURIFICATION, OrderState.OFFERED, 5000);
        OrderInstance offerSoon = order(OrderType.FLEEING, OrderState.OFFERED, 2000);
        OrderInstance open = order(OrderType.PACK, OrderState.ACTIVE, 0);
        OrderInstance timed = order(OrderType.FLEEING, OrderState.ACTIVE, 3000);
        OrderInstance chain = order(OrderType.PLUS_RESCUE, OrderState.ACTIVE, 0);
        chain.arrived = true;
        chain.plusChainTicks = 100;
        List<OrderInstance> sorted = OrderCards.sorted(List.of(missed, claim, offerLate, open, offerSoon, timed, chain), 1000);
        helper.assertTrue(sorted.equals(List.of(chain, timed, open, offerSoon, offerLate, claim, missed)), "Wrong urgency order");
        OrderData data = new OrderData();
        sorted.forEach(data::add);
        helper.assertTrue(OrderCards.activeCount(data) == 3, "Badge counts only active orders");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderCardsLabelsAndCountdown(GameTestHelper helper) {
        helper.assertTrue("1:30".equals(OrderCards.countdown(1800)) && "0:40".equals(OrderCards.countdown(781))
                && "0:00".equals(OrderCards.countdown(-5)) && "10:05".equals(OrderCards.countdown(12100)), "Countdown text");
        Component now = OrderCards.tagLabel(order(OrderType.PACK, OrderState.ACTIVE, 2800), 1000);
        helper.assertTrue("bleachmod.order.label.now".equals(key(now)) && "1:30".equals(arg(now)), "Active tag");
        helper.assertTrue(arg(OrderCards.tagLabel(order(OrderType.PACK, OrderState.ACTIVE, 0), 1000)).isEmpty(), "No limit: just NOW");
        Component in = OrderCards.tagLabel(order(OrderType.PACK, OrderState.OFFERED, 1800), 1000);
        helper.assertTrue("bleachmod.order.label.in".equals(key(in)) && "0:40".equals(arg(in)), "Offer tag");
        helper.assertTrue("bleachmod.order.label.claim".equals(key(OrderCards.tagLabel(order(OrderType.PACK, OrderState.CLAIMABLE, 0), 0))), "Claim tag");
        helper.assertTrue("bleachmod.order.label.missed".equals(key(OrderCards.tagLabel(order(OrderType.PACK, OrderState.MISSED, 0), 0))), "Missed tag");
        helper.assertTrue("ne".equals(OrderCards.direction(10, -10)) && "s".equals(OrderCards.direction(0, 5))
                && "w".equals(OrderCards.direction(-5, 0)), "Compass direction");
        helper.assertTrue(OrderCards.roundedDistance(96, 96) == 140, "Distance rounds to 10");
        helper.assertTrue(Math.abs(OrderCards.relativeBearing(0, 10, 0)) < 0.01F
                && Math.abs(OrderCards.relativeBearing(-10, 0, 0) - 90F) < 0.01F, "Yaw 0 faces south, west is on the right");
        helper.assertTrue("06:00".equals(OrderCards.clock(0)) && "11:40".equals(OrderCards.clock(24000 + 5667)), "Game clock");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderCardsDisguiseResolvedUntilArrival(GameTestHelper helper) {
        OrderInstance o = order(OrderType.RESOLVED, OrderState.ACTIVE, 0);
        helper.assertTrue(OrderCards.displayType(o) == OrderType.PURIFICATION
                && "bleachmod.order.type.purification".equals(key(OrderCards.name(o))), "Resolved must look like purification");
        int[] hidden = OrderCards.reward(o, OrderTemplateRegistry::get, OrderTemplateRegistry::byType);
        OrderTemplate purification = OrderTemplateRegistry.byType(OrderType.PURIFICATION).get(0);
        helper.assertTrue(hidden[0] == purification.sp() && hidden[1] == purification.fragments(), "Reward must not reveal it");
        o.arrived = true;
        helper.assertTrue(OrderCards.displayType(o) == OrderType.RESOLVED, "Arrival reveals it");
        o.state = OrderState.CLAIMABLE;
        o.spAward = 5;
        int[] award = OrderCards.reward(o, OrderTemplateRegistry::get, OrderTemplateRegistry::byType);
        helper.assertTrue(award[0] == 5 && award[1] == 0, "Claimable shows the real award");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderCardsReportAndSeals(GameTestHelper helper) {
        OrderData data = new OrderData();
        helper.assertTrue(OrderCards.report(data).isEmpty() && OrderCards.total(data) == 0, "Empty report");
        data.report.put("pack", 3);
        data.report.put("purification", 22);
        data.report.put("fleeing", 0);
        helper.assertTrue(List.copyOf(OrderCards.report(data).keySet()).equals(List.of(OrderType.PURIFICATION, OrderType.PACK)), "Report order");
        helper.assertTrue(OrderCards.total(data) == 25, "Report total");
        helper.assertTrue(OrderCards.seals(4) == 0 && OrderCards.seals(5) == 1 && OrderCards.seals(25) == 2
                && OrderCards.seals(99) == 2 && OrderCards.seals(100) == 3, "Seal thresholds");
        helper.succeed();
    }
}
