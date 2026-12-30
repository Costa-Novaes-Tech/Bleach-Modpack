package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.c2s.OrderActionC2S;
import com.bleachmod.common.network.s2c.LureStateS2C;
import com.bleachmod.common.network.s2c.OrderAlertS2C;
import com.bleachmod.common.network.s2c.OrderSyncS2C;
import com.bleachmod.common.order.*;
import com.bleachmod.common.quest.QuestStatus;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.util.UUID;

/** Denreishinki common base: schema 14, order data, templates, eligibility and packets. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class OrderBaseGameTests {
    private static OrderInstance sample(OrderType type, OrderState state, long offeredAt) {
        OrderInstance o = new OrderInstance();
        o.templateId = type.id() + "_01";
        o.type = type;
        o.state = state;
        o.dimension = new ResourceLocation("minecraft", "the_nether");
        o.center = new BlockPos(120, 64, -33);
        o.areaRadius = 33;
        o.offeredAt = offeredAt;
        o.expiresAt = offeredAt + 6000;
        o.arrivalDayTime = 13000;
        o.plusChainTicks = 1234;
        o.plusTurned = true;
        o.kills = 2;
        o.required = 5;
        o.actors.add(UUID.randomUUID());
        o.actors.add(UUID.randomUUID());
        o.spAward = 40;
        o.fragmentAward = 2;
        o.resolvedByOther = true;
        return o;
    }

    private static boolean same(OrderInstance a, OrderInstance b) {
        return a.id.equals(b.id) && a.templateId.equals(b.templateId) && a.type == b.type && a.state == b.state
                && a.dimension.equals(b.dimension) && a.center.equals(b.center) && a.areaRadius == b.areaRadius
                && a.offeredAt == b.offeredAt && a.expiresAt == b.expiresAt && a.arrivalDayTime == b.arrivalDayTime
                && a.plusChainTicks == b.plusChainTicks && a.plusTurned == b.plusTurned && a.kills == b.kills
                && a.required == b.required && a.actors.equals(b.actors) && a.spAward == b.spAward
                && a.fragmentAward == b.fragmentAward && a.resolvedByOther == b.resolvedByOther;
    }

    @GameTest(template = "empty")
    public static void schema13SaveLoadsEmptyOrders(GameTestHelper helper) {
        PlayerData data = new PlayerData();
        data.initializeShinigami();
        data.getResources().addTrainingPoints(77);
        data.getPlayerQuestData().getOrCreateProgress(OrderEligibility.M1_KEY).setStatus(QuestStatus.SUCCESS);
        CompoundTag saved = data.save();
        saved.putInt("schemaVersion", 13);
        saved.remove("orders");
        PlayerData loaded = new PlayerData();
        loaded.load(saved);
        helper.assertTrue(loaded.getOrders().orders.isEmpty() && loaded.getOrders().report.isEmpty(), "Legacy save must read empty OrderData");
        helper.assertTrue(Reference.RACE_SHINIGAMI.equals(loaded.getCharacter().getRace()), "Race lost");
        helper.assertTrue(loaded.getResources().getTrainingPoints() == 77f, "SP lost");
        helper.assertTrue(loaded.getPlayerQuestData().isCompleted(OrderEligibility.M1_KEY), "Quest completion lost");
        helper.assertTrue(loaded.save().getInt("schemaVersion") == 16, "Reload must write schema 16");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orderDataRoundTrip(GameTestHelper helper) {
        OrderData data = new OrderData();
        data.add(sample(OrderType.PACK, OrderState.ACTIVE, 500));
        data.add(sample(OrderType.PLUS_RESCUE, OrderState.CLAIMABLE, 900));
        data.report.put("pack", 3);
        data.lastType = "pack";
        data.streak = 4;
        data.dayIndex = 7;
        data.ordersToday = 2;
        data.nextAutoOfferAt = 111;
        data.requestReadyAt = 222;
        data.doNotDisturb = true;
        data.ownDevice = true;
        data.lureConfirmed = true;
        OrderData copy = new OrderData();
        copy.load(data.save());
        helper.assertTrue(copy.orders.size() == 2, "Instances lost");
        for (int i = 0; i < 2; i++) helper.assertTrue(same(data.orders.get(i), copy.orders.get(i)), "Instance " + i + " changed");
        helper.assertTrue(copy.find(data.orders.get(0).id) != null && copy.active().size() == 1 && copy.pending().isEmpty(), "Lookup helpers wrong");
        helper.assertTrue(copy.report.get("pack") == 3 && "pack".equals(copy.lastType) && copy.streak == 4 && copy.dayIndex == 7
                && copy.ordersToday == 2 && copy.nextAutoOfferAt == 111 && copy.requestReadyAt == 222
                && copy.doNotDisturb && copy.ownDevice && copy.lureConfirmed, "Fields changed");
        OrderInstance net = OrderInstance.read(write(buf -> data.orders.get(0).write(buf)));
        helper.assertTrue(same(data.orders.get(0), net), "Buffer round trip changed the instance");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lenientLoadDropsUnknownType(GameTestHelper helper) {
        OrderData data = new OrderData();
        data.add(sample(OrderType.FLEEING, OrderState.OFFERED, 10));
        CompoundTag tag = data.save();
        ListTag list = tag.getList("orders", Tag.TAG_COMPOUND);
        CompoundTag bad = sample(OrderType.PACK, OrderState.OFFERED, 10).save();
        bad.putString("type", "from_the_future");
        list.add(bad);
        CompoundTag sparse = new CompoundTag();
        sparse.putString("type", "purification");
        list.add(sparse);
        OrderData loaded = new OrderData();
        loaded.load(tag);
        helper.assertTrue(loaded.orders.size() == 2, "Unknown type must be dropped, others kept (got " + loaded.orders.size() + ")");
        OrderInstance defaults = loaded.orders.get(1);
        helper.assertTrue(defaults.state == OrderState.OFFERED && defaults.kills == 0 && defaults.actors.isEmpty()
                && defaults.areaRadius == OrderTemplate.DEFAULT_AREA_RADIUS && defaults.plusChainTicks == OrderTemplate.DEFAULT_PLUS_CHAIN_TICKS, "Missing fields must default");
        OrderData empty = new OrderData();
        empty.load(new CompoundTag());
        helper.assertTrue(empty.orders.isEmpty() && !empty.ownDevice, "Empty tag must load defaults");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shippedTemplatesLoad(GameTestHelper helper) throws IOException {
        var loaded = OrderTemplateRegistry.bundled();
        int[] expected = {25, 30, 40, 30, 5};
        OrderType[] types = OrderType.values();
        int total = 0, resolvedWeight = 0;
        for (int i = 0; i < types.length; i++) {
            OrderTemplate found = null;
            for (OrderTemplate t : loaded.templates().values()) if (t.type() == types[i] && t.foe() == null) found = t;
            helper.assertTrue(found != null, "Missing template for " + types[i]);
            helper.assertTrue(found.sp() == expected[i], types[i] + " SP " + found.sp() + " != " + expected[i]);
            total += found.weight();
            if (types[i] == OrderType.RESOLVED) resolvedWeight = found.weight();
        }
        helper.assertTrue(loaded.templates().size() == 6, "Expected 5 ordinary shipped templates and the Gillian");
        OrderTemplate gillian = loaded.templates().get("gillian_01");
        helper.assertTrue(gillian != null && "gillian".equals(gillian.foe()) && gillian.minEra() == 2 && gillian.maxEra() == 4
                && gillian.dailyLimit() == 1 && gillian.sp() == 40 && !gillian.peacefulAllowed(), "Gillian template wrong");
        helper.assertTrue(gillian.weight() * 10 == total + gillian.weight(), "The Gillian must be 1 order in 10");
        helper.assertTrue(OrderTemplateRegistry.byType(OrderType.PURIFICATION).get(0).foe() == null, "The type's own template comes first");
        helper.assertTrue(resolvedWeight * 12 == total, "Resolved must weigh 1/12 of the total");
        OrderTemplate plus = loaded.templates().get("plus_rescue_01");
        helper.assertTrue(plus != null && plus.peacefulAllowed() && plus.offerTicks() == 6000 && plus.plusChainTicks() == 2400, "plus_rescue defaults wrong");
        // The canonical text must parse back to the same templates (client sync).
        OrderTemplateRegistry.installClient(loaded.json());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void templateWithUnknownEntityIsRejected(GameTestHelper helper) {
        JsonObject bad = JsonParser.parseString("{\"id\":\"x\",\"type\":\"pack\",\"enemies\":[{\"entity\":\"bleachmod:not_a_mob\",\"min\":1,\"max\":1}]}").getAsJsonObject();
        boolean rejected = false;
        try { OrderTemplateRegistry.parseTemplate(bad, "bad.json"); } catch (IOException e) { rejected = e.getMessage().contains("bad.json") && e.getMessage().contains("not_a_mob"); }
        helper.assertTrue(rejected, "Unknown entity must raise IOException naming the file");
        JsonObject badType = JsonParser.parseString("{\"id\":\"x\",\"type\":\"nope\"}").getAsJsonObject();
        rejected = false;
        try { OrderTemplateRegistry.parseTemplate(badType, "type.json"); } catch (IOException e) { rejected = e.getMessage().contains("type.json"); }
        helper.assertTrue(rejected, "Unknown type must raise IOException");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eligibilityStages(GameTestHelper helper) {
        PlayerData none = new PlayerData();
        helper.assertTrue(OrderEligibility.stage(none) == OrderDeviceStage.NONE, "No character must be NONE");
        PlayerData quincy = new PlayerData();
        quincy.initializeQuincy();
        quincy.getPlayerQuestData().getOrCreateProgress(OrderEligibility.M1_KEY).setStatus(QuestStatus.SUCCESS);
        helper.assertTrue(OrderEligibility.stage(quincy) == OrderDeviceStage.NONE, "Non-Shinigami must be NONE");
        PlayerData shinigami = new PlayerData();
        shinigami.initializeShinigami();
        helper.assertTrue(OrderEligibility.stage(shinigami) == OrderDeviceStage.NONE, "Before M1 must be NONE");
        shinigami.getPlayerQuestData().getOrCreateProgress(OrderEligibility.M1_KEY).setStatus(QuestStatus.SUCCESS);
        helper.assertTrue(OrderEligibility.stage(shinigami) == OrderDeviceStage.RUKIA_RELAY, "After M1 must be RUKIA_RELAY");
        shinigami.getOrders().ownDevice = true;
        helper.assertTrue(OrderEligibility.stage(shinigami) == OrderDeviceStage.OWN_DEVICE, "ownDevice must be OWN_DEVICE");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void packetsRoundTrip(GameTestHelper helper) {
        OrderData data = new OrderData();
        data.add(sample(OrderType.FLEEING, OrderState.ACTIVE, 5));
        var sync = OrderSyncS2C.decode(write(b -> OrderSyncS2C.encode(new OrderSyncS2C(data.save()), b)));
        OrderData back = new OrderData();
        back.load(sync.ordersNbt());
        helper.assertTrue(back.orders.size() == 1 && same(data.orders.get(0), back.orders.get(0)), "OrderSyncS2C changed the data");
        UUID id = UUID.randomUUID();
        for (OrderActionC2S.Action action : OrderActionC2S.Action.values()) {
            var withId = OrderActionC2S.decode(write(b -> OrderActionC2S.encode(new OrderActionC2S(action, id), b)));
            var without = OrderActionC2S.decode(write(b -> OrderActionC2S.encode(new OrderActionC2S(action, null), b)));
            helper.assertTrue(withId.action() == action && id.equals(withId.orderId()) && without.action() == action && without.orderId() == null, "OrderActionC2S " + action);
        }
        for (OrderAlertS2C.Kind kind : OrderAlertS2C.Kind.values()) {
            var alert = OrderAlertS2C.decode(write(b -> OrderAlertS2C.encode(new OrderAlertS2C(kind, id, OrderType.PACK), b)));
            helper.assertTrue(alert.kind() == kind && alert.orderId().equals(id) && alert.type() == OrderType.PACK, "OrderAlertS2C " + kind);
        }
        for (LureStateS2C.Phase phase : LureStateS2C.Phase.values()) {
            var lure = LureStateS2C.decode(write(b -> LureStateS2C.encode(new LureStateS2C(true, 7, 900, phase), b)));
            helper.assertTrue(lure.active() && lure.kills() == 7 && lure.remainingTicks() == 900 && lure.phase() == phase, "LureStateS2C " + phase);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rollDayResetsCounterAndDropsOldMissed(GameTestHelper helper) {
        OrderData data = new OrderData();
        data.rollDay(100);
        data.ordersToday = 3;
        data.add(sample(OrderType.PACK, OrderState.MISSED, 100));
        data.add(sample(OrderType.PACK, OrderState.ACTIVE, 100));
        helper.assertTrue(!data.rollDay(200) && data.ordersToday == 3 && data.orders.size() == 2, "Same day must change nothing");
        data.add(sample(OrderType.FLEEING, OrderState.MISSED, 24500));
        helper.assertTrue(data.rollDay(24100), "New day must report a change");
        helper.assertTrue(data.dayIndex == 1 && data.ordersToday == 0, "Counter must reset on the new day");
        helper.assertTrue(data.orders.size() == 2 && data.orders.stream().noneMatch(o -> o.state == OrderState.MISSED && o.offeredAt == 100), "Old MISSED must go, ACTIVE must stay");
        data.rollDay(48100);
        helper.assertTrue(data.orders.stream().noneMatch(o -> o.state == OrderState.MISSED), "MISSED of an earlier day must be removed");
        helper.succeed();
    }

    private static FriendlyByteBuf write(java.util.function.Consumer<FriendlyByteBuf> writer) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        writer.accept(buf);
        return buf;
    }
}
