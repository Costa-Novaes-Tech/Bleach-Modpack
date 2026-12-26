package com.bleachmod.gametest;

import com.bleachmod.client.order.OrderAlertQueue;
import com.bleachmod.client.order.OrderSignal;
import com.bleachmod.common.network.s2c.OrderAlertS2C.Kind;
import com.bleachmod.common.order.OrderType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Pure logic of the order HUD: alert queue, signal fan and pulse, countdown. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class OrderHudLogicGameTests {
    private static final OrderAlertQueue.Context CALM = new OrderAlertQueue.Context(false, false, false);
    private static final OrderAlertQueue.Context COMBAT = new OrderAlertQueue.Context(true, false, false);
    private static final OrderAlertQueue.Context MENU = new OrderAlertQueue.Context(false, true, false);
    private static final OrderAlertQueue.Context DND = new OrderAlertQueue.Context(false, false, true);

    /** One queue with its own clock and order table. */
    private static final class Run {
        final OrderAlertQueue queue = new OrderAlertQueue();
        final Map<UUID, Long> orders = new HashMap<>();
        long now;
        int beeps;

        UUID offer(long expiresAt) {
            UUID id = UUID.randomUUID();
            orders.put(id, expiresAt);
            queue.add(Kind.OFFER, id, OrderType.PURIFICATION, now);
            return id;
        }

        void run(int ticks, OrderAlertQueue.Context context) {
            for (int i = 0; i < ticks; i++)
                if (queue.tick(++now, context, a -> orders.getOrDefault(a.orderId, OrderAlertQueue.GONE))) beeps++;
        }

        boolean is(OrderAlertQueue.Mode mode) { return queue.mode() == mode; }
    }

    @GameTest(template = "empty")
    public static void orderAlertExploringBeepsOnceThenEnds(GameTestHelper helper) {
        Run r = new Run();
        r.offer(5000);
        r.run(1, CALM);
        helper.assertTrue(r.is(OrderAlertQueue.Mode.TOAST) && r.beeps == 1, "toast and beep at once");
        r.run(OrderAlertQueue.TOAST_TICKS - 1, CALM);
        helper.assertTrue(r.is(OrderAlertQueue.Mode.TOAST) && r.beeps == 1, "toast lasts 6 s with one beep");
        r.run(1, CALM);
        helper.assertTrue(r.is(OrderAlertQueue.Mode.NONE) && r.queue.size() == 0, "then collapses");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderAlertWaitsForCombatAndBuilding(GameTestHelper helper) {
        Run r = new Run();
        r.offer(5000);
        r.run(40, COMBAT);
        helper.assertTrue(r.is(OrderAlertQueue.Mode.PILL_PULSE) && r.beeps == 0, "combat only pulses the pill");
        r.run(OrderAlertQueue.COMBAT_DELAY - 1, CALM);
        helper.assertTrue(r.is(OrderAlertQueue.Mode.PILL_PULSE), "still quiet right after the fight");
        r.run(1, CALM);
        helper.assertTrue(r.is(OrderAlertQueue.Mode.TOAST) && r.beeps == 1, "toast 3 s after combat");

        Run b = new Run();
        b.queue.blockPlaced(b.now);
        b.offer(5000);
        b.run(OrderAlertQueue.BUILD_DELAY - 1, CALM);
        helper.assertTrue(b.is(OrderAlertQueue.Mode.ICON) && b.beeps == 0, "building shows the icon only");
        b.run(1, CALM);
        helper.assertTrue(b.is(OrderAlertQueue.Mode.TOAST) && b.beeps == 1, "toast 5 s after the last block");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderAlertMenuAndDoNotDisturb(GameTestHelper helper) {
        Run r = new Run();
        r.offer(5000);
        r.run(300, MENU);
        helper.assertTrue(r.is(OrderAlertQueue.Mode.ICON) && r.beeps == 0, "a screen keeps the icon only");
        r.run(1, CALM);
        helper.assertTrue(r.is(OrderAlertQueue.Mode.TOAST) && r.beeps == 1, "toast when the screen closes");

        Run d = new Run();
        d.offer(5000);
        d.run(1, DND);
        helper.assertTrue(d.is(OrderAlertQueue.Mode.ICON), "do not disturb shows the icon");
        d.run(OrderAlertQueue.TOAST_TICKS, DND);
        d.run(5, CALM);
        helper.assertTrue(d.is(OrderAlertQueue.Mode.NONE) && d.beeps == 0, "and never the toast nor the beep");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderAlertUrgencyAndDroppedOrders(GameTestHelper helper) {
        Run r = new Run();
        UUID late = r.offer(9000);
        UUID soon = r.offer(2000);
        r.run(1, CALM);
        helper.assertTrue(r.queue.current().orderId.equals(soon), "soonest expiry first");
        r.run(OrderAlertQueue.TOAST_TICKS, CALM);
        helper.assertTrue(r.queue.current().orderId.equals(late), "then the next one");
        r.orders.remove(late);
        r.run(1, CALM);
        helper.assertTrue(r.queue.current() == null && r.queue.size() == 0, "an alert of a gone order is dropped");

        UUID early = UUID.randomUUID();
        r.queue.add(Kind.OFFER, early, OrderType.PACK, r.now);
        r.run(5, CALM);
        helper.assertTrue(r.queue.size() == 1, "an alert ahead of its sync waits");
        r.orders.put(early, 100L);
        r.run(1, CALM);
        helper.assertTrue(r.queue.current() != null, "and shows once the order arrives");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderSignalFanPulseAndCountdown(GameTestHelper helper) {
        double fan = 0;
        int period = 0;
        for (int distance = 0; distance <= 200; distance++) {
            double nextFan = OrderSignal.fanHalfAngle(distance);
            int nextPeriod = OrderSignal.pulsePeriod(distance);
            helper.assertTrue(nextFan >= fan && nextFan <= OrderSignal.MAX_HALF_ANGLE, "fan is monotonic at " + distance);
            helper.assertTrue(nextPeriod >= period, "pulse is faster when closer, at " + distance);
            fan = nextFan;
            period = nextPeriod;
        }
        helper.assertTrue(OrderSignal.fanHalfAngle(OrderSignal.POINT_RANGE) == 0 && OrderSignal.fanHalfAngle(60) > 0, "a point near");
        helper.assertTrue(OrderSignal.pulsePeriod(5) < OrderSignal.pulsePeriod(100), "pulse rate changes");
        helper.assertTrue("1:30".equals(OrderSignal.countdown(1800)) && "0:01".equals(OrderSignal.countdown(1))
                && "0:00".equals(OrderSignal.countdown(-5)) && "5:00".equals(OrderSignal.countdown(6000)), "stopwatch format");
        helper.assertTrue(OrderSignal.chainTicks(100, 30) == 70 && OrderSignal.chainTicks(10, 30) == 0, "chain interpolation");
        helper.succeed();
    }
}
