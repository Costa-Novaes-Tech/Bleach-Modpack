package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.events.BleachEvents;
import com.bleachmod.common.order.*;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestStatus;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Denreishinki progression: device stages, the M4 hand-over, Urahara's replacement and the lure trade. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class OrderProgressionGameTests {
    private static final String BATCH = "order_progression";

    /** A player high above the test plot, on its own floor, so no other test's Urahara is in reach. */
    private static ServerPlayer player(GameTestHelper helper, boolean shinigami) {
        var level = helper.getLevel();
        ServerPlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "order_progression"));
        BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos feet = new BlockPos(base.getX(), level.getMaxBuildHeight() - 30, base.getZ());
        GameTestStage.around(helper, net.minecraft.world.phys.Vec3.atCenterOf(feet), 16);
        level.setBlockAndUpdate(feet.below(), Blocks.STONE.defaultBlockState());
        player.moveTo(feet.getX() + .5, feet.getY(), feet.getZ() + .5);
        if (shinigami) data(player).initializeShinigami();
        return player;
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerCapability.get(player).orElseThrow(IllegalStateException::new);
    }

    private static void complete(ServerPlayer player, String key) {
        data(player).getPlayerQuestData().getOrCreateProgress(key).setStatus(QuestStatus.SUCCESS);
    }

    private static int count(ServerPlayer player, net.minecraft.world.item.Item item) {
        return OrderProgression.count(player.getInventory(), item);
    }

    private static QuestNpcEntity urahara(GameTestHelper helper, ServerPlayer player) {
        QuestNpcEntity npc = ModEntities.NPC_URAHARA.get().create(helper.getLevel());
        npc.moveTo(player.getX() + 2, player.getY(), player.getZ());
        helper.getLevel().addFreshEntity(npc);
        return npc;
    }

    private static void fill(ServerPlayer player) {
        var items = player.getInventory().items;
        for (int i = 0; i < items.size(); i++) items.set(i, new ItemStack(Items.DIRT, 64));
        player.getInventory().offhand.set(0, new ItemStack(Items.DIRT, 64));
    }

    private static int dropped(GameTestHelper helper, ServerPlayer player, net.minecraft.world.item.Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(2),
                e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void stagesAndM4HandOver(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        PlayerData data = data(player);
        helper.assertTrue(OrderEligibility.stage(data) == OrderDeviceStage.NONE, "No stage before M1");
        complete(player, OrderEligibility.M1_KEY);
        helper.assertTrue(OrderEligibility.stage(data) == OrderDeviceStage.RUKIA_RELAY, "Rukia relays after M1");
        helper.assertFalse(OrderProgression.unlockIfEarned(player, data), "No device before M4");
        MinecraftForge.EVENT_BUS.post(new BleachEvents.QuestCompletedEvent(player, OrderEligibility.M4_KEY,
                QuestRegistry.getQuest(OrderEligibility.M4_KEY)));
        complete(player, OrderEligibility.M4_KEY);
        helper.assertTrue(data.getOrders().ownDevice, "M4 grants the own device");
        helper.assertTrue(OrderEligibility.stage(data) == OrderDeviceStage.OWN_DEVICE, "Own device stage");
        helper.assertTrue(count(player, ModItems.DENREISHINKI.get()) == 1, "Exactly one device");
        helper.assertFalse(OrderProgression.unlockIfEarned(player, data), "Login must not grant twice");
        helper.assertTrue(count(player, ModItems.DENREISHINKI.get()) == 1, "Still one device");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void oldSaveGetsDeviceOnceAndFullInventoryDropsIt(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        complete(player, OrderEligibility.M1_KEY);
        complete(player, OrderEligibility.M4_KEY);
        fill(player);
        PlayerData reloaded = data(player);
        reloaded.load(reloaded.save());
        helper.assertTrue(OrderProgression.unlockIfEarned(player, reloaded), "Old save with M4 receives it on login");
        helper.assertFalse(OrderProgression.unlockIfEarned(player, reloaded), "Only once");
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(dropped(helper, player, ModItems.DENREISHINKI.get()) == 1, "Dropped at the feet");
            var drop = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(2),
                    e -> e.getItem().is(ModItems.DENREISHINKI.get())).get(0);
            helper.assertTrue(drop.getOwner() == null || drop.getOwner().getUUID().equals(player.getUUID()), "Owned by the player");
            drop.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void otherRacesGetNothing(GameTestHelper helper) {
        ServerPlayer player = player(helper, false);
        data(player).getCharacter().setRace("quincy");
        complete(player, OrderEligibility.M1_KEY);
        complete(player, OrderEligibility.M4_KEY);
        complete(player, OrderEligibility.LURE_UNLOCK_KEY);
        player.getInventory().add(new ItemStack(ModItems.MASK_FRAGMENT.get(), 6));
        QuestNpcEntity npc = urahara(helper, player);
        helper.assertFalse(OrderProgression.unlockIfEarned(player, data(player)), "No device for a Quincy");
        helper.assertFalse(OrderProgression.replaceIfLost(player, npc), "No replacement for a Quincy");
        helper.assertTrue(OrderProgression.tradeLure(player) == OrderProgression.TradeResult.NOT_SHINIGAMI, "No trade");
        helper.assertTrue(count(player, ModItems.MASK_FRAGMENT.get()) == 6 && count(player, ModItems.DENREISHINKI.get()) == 0,
                "Inventory untouched");
        npc.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + "_replace")
    public static void uraharaReplacesALostDeviceWithCooldown(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        QuestNpcEntity npc = urahara(helper, player);
        helper.assertFalse(OrderProgression.replaceIfLost(player, npc), "Nothing before owning one");
        OrderProgression.grantDevice(player, data(player));
        helper.assertFalse(OrderProgression.replaceIfLost(player, npc), "Nothing while carrying one");
        player.getInventory().clearContent();
        helper.assertTrue(data(player).getOrders().ownDevice, "Losing the item keeps the orders");
        helper.assertTrue(OrderProgression.replaceIfLost(player, npc), "Free replacement");
        helper.assertTrue(count(player, ModItems.DENREISHINKI.get()) == 1, "One replacement");
        player.getInventory().clearContent();
        helper.assertFalse(OrderProgression.replaceIfLost(player, npc), "Cooldown of one day");
        npc.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + "_trade")
    public static void lureTradeValidatesAndConsumesExactlySix(GameTestHelper helper) {
        ServerPlayer player = player(helper, true);
        var fragment = ModItems.MASK_FRAGMENT.get();
        var lure = ModItems.HOLLOW_LURE.get();
        player.getInventory().add(new ItemStack(fragment, 4));
        player.getInventory().items.set(10, new ItemStack(fragment, 4));
        helper.assertTrue(OrderProgression.tradeLure(player) == OrderProgression.TradeResult.LOCKED, "Mission gate");
        complete(player, OrderEligibility.LURE_UNLOCK_KEY);
        helper.assertTrue(OrderProgression.tradeLure(player) == OrderProgression.TradeResult.NO_URAHARA, "Urahara gate");
        helper.assertTrue(count(player, fragment) == 8 && count(player, lure) == 0, "Refusals consume nothing");
        QuestNpcEntity npc = urahara(helper, player);
        OrderHooks.TRADE.tradeLure(player);
        helper.assertTrue(count(player, fragment) == 2 && count(player, lure) == 1, "Six fragments for one lure");
        helper.assertTrue(OrderProgression.tradeLure(player) == OrderProgression.TradeResult.NOT_ENOUGH, "Too few");
        helper.assertTrue(count(player, fragment) == 2 && count(player, lure) == 1, "Nothing consumed when short");
        fill(player);
        player.getInventory().items.set(0, new ItemStack(fragment, 7));
        helper.assertTrue(OrderProgression.tradeLure(player) == OrderProgression.TradeResult.TRADED, "Full inventory trade");
        helper.assertTrue(count(player, fragment) == 1, "Exactly six consumed");
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(dropped(helper, player, lure) == 1, "Lure dropped at the feet");
            helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(2))
                    .forEach(ItemEntity::discard);
            npc.discard();
            helper.succeed();
        });
    }
}
