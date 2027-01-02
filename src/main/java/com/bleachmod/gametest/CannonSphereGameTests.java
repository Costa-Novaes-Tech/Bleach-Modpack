package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.quest.*;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.events.QuestEvents;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** The cannon orb as an item: gesture, rates, safety and that it never leaves its player. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class CannonSphereGameTests {
    private static final String KEY = CampaignMission.Activity.CANNON.key();

    /** Holds the use button for some server ticks, through the item itself. */
    static void use(FakePlayer player, int ticks) {
        for (int i = 0; i < ticks; i++) {
            if (!player.isUsingItem()) {
                InteractionHand hand = CannonSphere.isSphere(player.getOffhandItem()) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                if (!player.getCooldowns().isOnCooldown(ModItems.REISHUKAKU.get()))
                    player.getItemInHand(hand).use(player.level(), player, hand);
            }
            CampaignActivities.tick(player);
        }
    }

    static void release(FakePlayer player, int ticks) {
        player.stopUsingItem();
        for (int i = 0; i < ticks; i++) CampaignActivities.tick(player);
    }

    private static int orbs(FakePlayer player) {
        int count = CannonSphere.isSphere(player.containerMenu.getCarried()) ? 1 : 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++)
            if (CannonSphere.isSphere(player.getInventory().getItem(i))) count += player.getInventory().getItem(i).getCount();
        return count;
    }

    private interface Scenario {
        void run(Scene scene) throws Exception;
    }

    private record Scene(FakePlayer player, QuestNpcEntity kukaku, Quest quest, QuestProgress progress) {
        void talk() { CampaignMission.begin(player, quest, kukaku.getId()); }
        double force() { return CannonSphere.reading(player).force(); }
        int held() { return CannonSphere.reading(player).held(); }
    }

    /** Accepted mission beside the bound Kūkaku, with the default band, rates and times. */
    private static void scene(GameTestHelper helper, Scenario scenario) throws Exception {
        var arrival = helper.absolutePos(new BlockPos(12, 3, 1));
        var config = JsonParser.parseString("{\"" + KEY + "\":{\"arena_radius\":5,\"arrival\":"
                + CampaignMissionGameTests.coordinates(arrival, 0) + "}}").getAsJsonObject();
        helper.getLevel().setBlockAndUpdate(arrival.below(), Blocks.STONE.defaultBlockState());
        try (var fixture = CampaignMissionGameTests.fixture(helper, config, KEY)) {
            var player = player(helper);
            var kukaku = CampaignMissionGameTests.npc(helper, ModEntities.NPC_KUKAKU.get(), "ss_canhao", 1);
            try {
                player.setPos(kukaku.position());
                QuestService.startQuest(player, KEY, kukaku);
                var progress = CampaignMissionGameTests.data(player).getPlayerQuestData().getProgress(KEY);
                scenario.run(new Scene(player, kukaku, QuestRegistry.getQuest(KEY), progress));
            } finally {
                CampaignActivities.interrupt(player);
                kukaku.discard();
            }
        }
        helper.succeed();
    }

    private static FakePlayer player(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "OrbQA"));
        var data = CampaignMissionGameTests.data(player);
        data.initializeShinigami();
        data.getPlayerQuestData().completeQuest("shinigami_substitute:10");
        data.getPlayerQuestData().completeQuest("shinigami_soul_society:2");
        return player;
    }

    @GameTest(template = "campaign_arena")
    public static void orbRisesAndFallsAtItsRatesAndOnlyTheBandCounts(GameTestHelper helper) throws Exception {
        scene(helper, scene -> {
            scene.talk();
            helper.assertTrue(orbs(scene.player) == 1, "No orb was handed over");
            use(scene.player, 1);
            helper.assertTrue(scene.player.isUsingItem() && CannonSphere.isSphere(scene.player.getUseItem()), "Not using: " + scene.player.getMainHandItem());
            helper.assertTrue(scene.force() == 1.25, "No force: " + scene.player.blockPosition() + " " + scene.kukaku.blockPosition() + " " + scene.progress.getSphereGauge());
            use(scene.player, 19);
            helper.assertTrue(scene.force() == 25 && scene.held() == 0, "One second of use is not 25%: " + scene.force());
            release(scene.player, 20);
            helper.assertTrue(scene.force() == 10, "One second without use is not -15%: " + scene.force());
            use(scene.player, 40); // 60%
            helper.assertTrue(scene.force() == 60 && scene.held() == 9, "The band did not count from 50%: " + scene.held());
            use(scene.player, 9);
            helper.assertTrue(scene.force() == 71.25 && scene.held() == 0, "Leaving the band kept the count: " + scene.held());
            release(scene.player, 4);
            helper.assertTrue(scene.force() == 68.25 && scene.held() == 3, "The count did not start over inside the band: " + scene.held());
        });
    }

    @GameTest(template = "campaign_arena")
    public static void orbNeedsTwoHundredTicksInARow(GameTestHelper helper) throws Exception {
        scene(helper, scene -> {
            scene.talk();
            for (int i = 0; i < 1000 && scene.held() < 199; i++) {
                if (scene.force() < 60) use(scene.player, 1);
                else release(scene.player, 1);
            }
            helper.assertTrue(scene.held() == 199 && scene.progress.getObjectiveProgress(0) == 0, "199 ticks already passed");
            if (scene.force() < 60) use(scene.player, 1);
            else release(scene.player, 1);
            helper.assertTrue(scene.progress.getObjectiveProgress(0) == 1 && scene.progress.getStatus() == QuestStatus.ACCEPTED
                    && !scene.progress.isEncounterStarted(), "200 ticks did not stabilise the orb");
        });
    }

    @GameTest(template = "campaign_arena")
    public static void orbLeavingOrLoggingOutLosesOnlyTheForce(GameTestHelper helper) throws Exception {
        scene(helper, scene -> {
            scene.talk();
            use(scene.player, 48);
            var home = scene.player.position();
            scene.player.setPos(home.x + 8, home.y, home.z);
            use(scene.player, 2);
            helper.assertTrue(scene.force() == 0 && scene.held() == 0 && scene.progress.getSphereGauge().value() == 0
                    && scene.progress.getStatus() == QuestStatus.ACCEPTED && scene.progress.getFailureCount() == 0
                    && orbs(scene.player) == 1, "Walking away failed the mission or kept the force");
            scene.player.setPos(home);
            use(scene.player, 20);
            helper.assertTrue(scene.force() == 25, "Coming back did not resume the practice");
            CampaignActivities.interrupt(scene.player); // What logging out does.
            scene.player.stopUsingItem();
            helper.assertTrue(scene.force() == 0 && orbs(scene.player) == 1 && scene.progress.getFailureCount() == 0,
                    "Logging out lost the orb or counted a failure");
            use(scene.player, 4); // No new talk needed.
            helper.assertTrue(scene.force() == 5, "The orb did not work again without talking");
        });
    }

    @GameTest(template = "campaign_arena")
    public static void orbHeldTooLongBurstsWithoutHarm(GameTestHelper helper) throws Exception {
        scene(helper, scene -> {
            scene.talk();
            float health = scene.player.getHealth();
            var motion = scene.player.getDeltaMovement();
            use(scene.player, 80 + 58);
            helper.assertTrue(scene.force() == 100, "The barrier burst too early: " + scene.force());
            use(scene.player, 1);
            helper.assertTrue(scene.force() == 0 && !scene.player.isUsingItem() && scene.player.getHealth() == health
                    && scene.player.getDeltaMovement().equals(motion) && orbs(scene.player) == 1
                    && scene.player.getCooldowns().isOnCooldown(ModItems.REISHUKAKU.get())
                    && scene.progress.getStatus() == QuestStatus.ACCEPTED, "The burst hurt, pushed or kept the force");
        });
    }

    @GameTest(template = "campaign_arena")
    public static void orbNeverLeavesThePlayerNorDuplicates(GameTestHelper helper) throws Exception {
        scene(helper, scene -> {
            var player = scene.player;
            var level = helper.getLevel();
            var around = new AABB(player.blockPosition()).inflate(8);
            scene.talk();
            scene.talk();
            helper.assertTrue(orbs(player) == 1 && player.getMainHandItem().getMaxStackSize() == 1
                    && !player.getMainHandItem().getItem().canFitInsideContainerItems(), "Not a single orb, or it fits a shulker");
            player.drop(false);
            player.drop(true);
            player.drop(player.getMainHandItem().copy(), true); // Thrown out of a screen.
            helper.assertTrue(orbs(player) == 1 && level.getEntitiesOfClass(ItemEntity.class, around,
                    item -> CannonSphere.isSphere(item.getItem())).isEmpty(), "The orb was dropped");

            var chest = new SimpleContainer(27);
            var menu = ChestMenu.threeRows(7, player.getInventory(), chest);
            player.containerMenu = menu;
            int hotbar = 27 + 27; // First hotbar slot of a three row chest.
            menu.clicked(hotbar, 0, ClickType.QUICK_MOVE, player);
            menu.clicked(0, 0, ClickType.SWAP, player); // Number key over a chest slot.
            menu.clicked(0, 40, ClickType.SWAP, player);
            menu.clicked(hotbar, 0, ClickType.PICKUP, player);
            menu.clicked(3, 0, ClickType.PICKUP, player);
            helper.assertTrue(chest.isEmpty() && orbs(player) == 1, "The orb went into a chest");
            menu.clicked(-999, 0, ClickType.PICKUP, player); // Clicked outside with the orb on the cursor.
            helper.assertTrue(orbs(player) == 1, "Throwing the cursor lost or doubled the orb");
            player.containerMenu = player.inventoryMenu;

            var frame = new ItemFrame(level, player.blockPosition().above(), Direction.SOUTH);
            var stand = new ArmorStand(level, player.getX(), player.getY(), player.getZ());
            level.addFreshEntity(frame);
            level.addFreshEntity(stand);
            try {
                int slot = player.getInventory().findSlotMatchingItem(new ItemStack(ModItems.REISHUKAKU.get()));
                var held = slot < 0 ? null : player.getInventory().getItem(slot);
                if (held == null) for (int i = 0; i < 41; i++) if (CannonSphere.isSphere(player.getInventory().getItem(i))) held = player.getInventory().getItem(i);
                player.getInventory().clearContent();
                player.setItemInHand(InteractionHand.MAIN_HAND, held);
                player.interactOn(frame, InteractionHand.MAIN_HAND);
                stand.interactAt(player, stand.position(), InteractionHand.MAIN_HAND);
                net.minecraftforge.common.ForgeHooks.onInteractEntityAt(player, stand, stand.position(), InteractionHand.MAIN_HAND);
                helper.assertTrue(frame.getItem().isEmpty() && orbs(player) == 1, "The orb went into an item frame");
            } finally { frame.discard(); stand.discard(); }

            player.getInventory().offhand.set(0, player.getMainHandItem().copy());
            player.getInventory().setItem(player.getInventory().selected, ItemStack.EMPTY);
            use(player, 20);
            helper.assertTrue(scene.force() == 25 && orbs(player) == 1, "The orb in the left hand did not work once");
            release(player, 1);
            player.getInventory().add(new ItemStack(ModItems.REISHUKAKU.get())); // A command.
            CampaignActivities.tick(player);
            helper.assertTrue(orbs(player) == 1, "A second orb stayed");

            QuestEvents.handlePlayerQuestFailure(player); // Death: the force goes, the item is handled by the drops.
            helper.assertTrue(scene.force() == 0 && scene.progress.getStatus() == QuestStatus.ACCEPTED, "Death failed the practice");
            player.getInventory().dropAll();
            helper.assertTrue(orbs(player) == 0 && level.getEntitiesOfClass(ItemEntity.class, around,
                    item -> CannonSphere.isSphere(item.getItem())).isEmpty(), "Death left an orb on the ground");
            var topics = NpcTalk.topics(CampaignMissionGameTests.data(player), scene.kukaku, new NpcTalk.Pockets(0, false, true));
            helper.assertTrue(topics.stream().anyMatch(t -> t.action() != null && t.action().enabled()
                    && t.action().label().getString().equals(net.minecraft.network.chat.Component
                    .translatable("screen.bleachmod.campaign.take_sphere_again").getString())), "Kūkaku does not offer another orb");
            scene.talk();
            helper.assertTrue(orbs(player) == 1, "Talking did not give another orb");

            CampaignMissionGameTests.data(player).getPlayerQuestData().failQuest(KEY); // Abandoned.
            CampaignActivities.tick(player);
            helper.assertTrue(orbs(player) == 0, "The orb outlived the mission");
            player.getInventory().add(new ItemStack(ModItems.REISHUKAKU.get()));
            CampaignActivities.tick(player);
            helper.assertTrue(orbs(player) == 0, "An orb without a mission stayed");
        });
    }

    @GameTest(template = "campaign_arena")
    public static void orbNeedsAFreeSlot(GameTestHelper helper) throws Exception {
        scene(helper, scene -> {
            var inventory = scene.player.getInventory();
            for (int i = 0; i < 36; i++) inventory.items.set(i, new ItemStack(Items.STONE, 64));
            scene.talk();
            helper.assertTrue(orbs(scene.player) == 0 && scene.progress.getSphereGauge() == null, "A full inventory received the orb");
            var topic = NpcTalk.topics(CampaignMissionGameTests.data(scene.player), scene.kukaku, new NpcTalk.Pockets(0, false, false))
                    .stream().filter(t -> t.quest() != null && t.quest().getQuestKey().equals(KEY)).findFirst().orElseThrow();
            helper.assertTrue(!topic.action().enabled() && topic.action().detail().getString().equals(net.minecraft.network.chat.Component
                    .translatable("screen.bleachmod.npc_talk.reason.no_room").getString()), "The reply is not locked for room");
            inventory.items.set(20, ItemStack.EMPTY);
            scene.talk();
            helper.assertTrue(orbs(scene.player) == 1 && CannonSphere.isSphere(inventory.items.get(20)), "The free slot was not used");
        });
    }

    @GameTest(template = "campaign_arena")
    public static void orbOfAnotherPlayerNeverAdvancesTheOwnersMission(GameTestHelper helper) throws Exception {
        scene(helper, scene -> {
            scene.talk();
            var stranger = player(helper);
            var far = CampaignMissionGameTests.npc(helper, ModEntities.NPC_KUKAKU.get(), "ss_canhao", 11);
            try {
                stranger.setPos(scene.kukaku.position());
                stranger.getInventory().setItem(0, new ItemStack(ModItems.REISHUKAKU.get()));
                use(stranger, 40); // No mission: the orb goes away.
                helper.assertTrue(orbs(stranger) == 0 && CannonSphere.reading(stranger).force() == 0, "A stranger used an orb");
                stranger.stopUsingItem();
                stranger.setPos(far.position());
                QuestService.startQuest(stranger, KEY, far);
                stranger.setPos(scene.kukaku.position().add(-4, 0, 0)); // Near the owner's Kūkaku, away from their own.
                stranger.getInventory().setItem(0, new ItemStack(ModItems.REISHUKAKU.get()));
                stranger.getInventory().selected = 0;
                use(stranger, 60);
                helper.assertTrue(CannonSphere.reading(stranger).force() == 0, "Somebody else's Kūkaku counted");
                helper.assertTrue(scene.progress.getObjectiveProgress(0) == 0 && scene.progress.getSphereGauge().value() == 0
                        && scene.force() == 0, "Another player's orb moved the owner's mission");
            } finally {
                CampaignActivities.interrupt(stranger);
                far.discard();
            }
        });
    }

    @GameTest(template = "campaign_arena")
    public static void orbOldSavesAndOldSiteFilesStillLoad(GameTestHelper helper) throws Exception {
        var tag = new CompoundTag();
        tag.putString("questId", KEY);
        tag.putString("status", QuestStatus.ACCEPTED.name());
        tag.putIntArray("sphere", new int[]{30, 25, 45, 10, 30});
        var loaded = QuestProgress.load(tag);
        helper.assertTrue(new QuestProgress.SphereGauge(30, 25, 45, 10, 30).equals(loaded.getSphereGauge())
                && loaded.save().getIntArray("sphere").length == 5, "The old gauge did not load");
        var arrival = helper.absolutePos(new BlockPos(12, 3, 1));
        helper.getLevel().setBlockAndUpdate(arrival.below(), Blocks.STONE.defaultBlockState());
        var config = JsonParser.parseString("{\"" + KEY + "\":{\"arena_radius\":5,\"arrival\":" + CampaignMissionGameTests.coordinates(arrival, 0) + ","
                + "\"sphere\":{\"low\":25,\"high\":45,\"step\":10,\"hold_ticks\":30,\"drift_ticks\":40}}}").getAsJsonObject();
        try (var fixture = CampaignMissionGameTests.fixture(helper, config, KEY)) {
            var player = player(helper);
            var kukaku = CampaignMissionGameTests.npc(helper, ModEntities.NPC_KUKAKU.get(), "ss_canhao", 1);
            try {
                player.setPos(kukaku.position());
                QuestService.startQuest(player, KEY, kukaku);
                CampaignMission.begin(player, QuestRegistry.getQuest(KEY), kukaku.getId());
                var progress = CampaignMissionGameTests.data(player).getPlayerQuestData().getProgress(KEY);
                use(player, 20); // The old band starts at 25, with the default rise.
                helper.assertTrue(CannonSphere.reading(player).force() == 25 && CannonSphere.reading(player).held() == 1,
                        "The old band or the default rise changed");
                for (int i = 0; i < 29; i++) {
                    if (CannonSphere.reading(player).force() < 35) use(player, 1);
                    else release(player, 1);
                }
                helper.assertTrue(progress.getObjectiveProgress(0) == 1, "The old hold time was ignored");
            } finally {
                CampaignActivities.interrupt(player);
                kukaku.discard();
            }
        }
        helper.succeed();
    }
}
