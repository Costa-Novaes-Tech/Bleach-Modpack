package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.MissionDifficulty;
import com.bleachmod.common.quest.MissionDifficultyService;
import com.bleachmod.common.quest.MissionDifficultyService.ChangeResult;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestService;
import com.bleachmod.common.quest.QuestStatus;
import com.bleachmod.common.quest.rewards.ExperienceReward;
import com.bleachmod.common.quest.rewards.ItemReward;
import com.bleachmod.common.quest.rewards.TpsReward;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.UUID;

/** M14-05B/D: mission difficulty in the save, the seal on completion, and rewards that wait in the journal. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class MissionDifficultyGameTests {
    private static final String KEY = "shinigami_substitute:3";
    private static final String ORDER_KEY = "shinigami_substitute:4";

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "DifficultyTest"));
        data(player).initializeShinigami();
        return player;
    }

    private static PlayerData data(FakePlayer player) {
        return PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Capability missing"));
    }

    @GameTest(template = "empty")
    public static void schema12SaveLoadsNormalAndKeepsAttemptNormal(GameTestHelper helper) {
        var player = player(helper);
        var data = data(player);
        Quest quest = QuestRegistry.getQuest(KEY);
        data.getPlayerQuestData().acceptQuest(KEY, quest);
        CompoundTag saved = data.save();
        saved.putInt("schemaVersion", 12);
        CompoundTag questTag = saved.getCompound("playerQuestData");
        questTag.remove("missionDifficulty");
        questTag.remove("difficultyChosen");
        ListTag list = questTag.getList("quests", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) list.getCompound(i).remove("missionDifficulty");
        PlayerData loaded = new PlayerData();
        loaded.load(saved);
        var quests = loaded.getPlayerQuestData();
        helper.assertTrue(quests.getMissionDifficulty() == MissionDifficulty.NORMAL, "Old save must read NORMAL");
        helper.assertTrue(!quests.isDifficultyChosen(), "Old save must read as not chosen");
        var progress = quests.getProgress(KEY);
        helper.assertTrue(progress != null && progress.getStatus() == QuestStatus.ACCEPTED, "Accepted mission lost on load");
        helper.assertTrue(progress.getAttemptDifficulty() == MissionDifficulty.NORMAL, "Old attempt must stay NORMAL");
        helper.assertTrue(loaded.save().getInt("schemaVersion") == 14, "Reload must write schema 14");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void firstChoiceWithAcceptedMissionDoesNotChangeRunningAttempt(GameTestHelper helper) {
        var player = player(helper);
        var quests = data(player).getPlayerQuestData();
        Quest quest = QuestRegistry.getQuest(KEY);
        quests.acceptQuest(KEY, quest);
        helper.assertTrue(quests.hasDifficultyLockingQuest(), "A non-repeatable accepted quest must lock");
        helper.assertTrue(MissionDifficultyService.trySet(quests, MissionDifficulty.HARD) == ChangeResult.CHANGED,
                "The first choice must be accepted even with a mission accepted");
        helper.assertTrue(quests.getMissionDifficulty() == MissionDifficulty.HARD && quests.isDifficultyChosen(), "Choice not stored");
        helper.assertTrue(quests.getProgress(KEY).getAttemptDifficulty() == MissionDifficulty.NORMAL, "Running attempt must keep NORMAL");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void changeAfterChoiceIsBlockedOnlyByNonRepeatableMission(GameTestHelper helper) {
        var player = player(helper);
        var quests = data(player).getPlayerQuestData();
        Quest quest = QuestRegistry.getQuest(KEY);
        Quest order = QuestRegistry.getQuest(ORDER_KEY);
        boolean repeatable = order.isRepeatable();
        try {
            helper.assertTrue(MissionDifficultyService.trySet(quests, MissionDifficulty.EASY) == ChangeResult.CHANGED, "First choice refused");
            order.setRepeatable(true);
            quests.acceptQuest(ORDER_KEY, order);
            helper.assertTrue(!quests.hasDifficultyLockingQuest(), "A repeatable order must not lock");
            helper.assertTrue(MissionDifficultyService.trySet(quests, MissionDifficulty.HARD) == ChangeResult.CHANGED,
                    "A repeatable order must not block the change");
            quests.acceptQuest(KEY, quest);
            helper.assertTrue(MissionDifficultyService.trySet(quests, MissionDifficulty.EASY) == ChangeResult.MISSION_ACCEPTED,
                    "A non-repeatable accepted mission must block the change");
            helper.assertTrue(quests.getMissionDifficulty() == MissionDifficulty.HARD, "Refused change altered the stored difficulty");
            helper.assertTrue(MissionDifficultyService.trySet(quests, MissionDifficulty.HARD) == ChangeResult.UNCHANGED, "Same value must be UNCHANGED");
        } finally { order.setRepeatable(repeatable); }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void infernalIsRefused(GameTestHelper helper) {
        var player = player(helper);
        var quests = data(player).getPlayerQuestData();
        helper.assertTrue(MissionDifficultyService.trySet(quests, MissionDifficulty.INFERNAL) == ChangeResult.LOCKED_LEVEL, "INFERNAL must be refused");
        helper.assertTrue(!quests.isDifficultyChosen() && quests.getMissionDifficulty() == MissionDifficulty.NORMAL, "Refused INFERNAL altered the data");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void completionWritesTheDifficultySeal(GameTestHelper helper) {
        var player = player(helper);
        var quests = data(player).getPlayerQuestData();
        Quest quest = QuestRegistry.getQuest(KEY);
        MissionDifficultyService.trySet(quests, MissionDifficulty.HARD);
        quests.acceptQuest(KEY, quest);
        helper.assertTrue(quests.getProgress(KEY).getDifficultySeal() == null, "Seal exists before completion");
        quests.completeQuest(KEY);
        helper.assertTrue(quests.getProgress(KEY).getDifficultySeal() == MissionDifficulty.HARD, "Seal must be the attempt difficulty");
        var reloaded = new PlayerData();
        reloaded.load(data(player).save());
        helper.assertTrue(reloaded.getPlayerQuestData().getProgress(KEY).getDifficultySeal() == MissionDifficulty.HARD, "Seal lost on save/load");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void itemRewardWithFullInventoryStaysPendingWhileOtherRewardsArrive(GameTestHelper helper) {
        var player = player(helper);
        var data = data(player);
        Quest quest = QuestRegistry.getQuest(KEY);
        var original = new ArrayList<>(quest.getRewards());
        boolean repeatable = quest.isRepeatable();
        try {
            quest.setRepeatable(true);
            quest.getRewards().clear();
            quest.getRewards().add(new ItemReward("minecraft:diamond", 2));
            quest.getRewards().add(new TpsReward(50));
            quest.getRewards().add(new ExperienceReward(30));
            for (int i = 0; i < player.getInventory().items.size(); i++)
                player.getInventory().items.set(i, new ItemStack(Items.DIRT, 64));
            data.getPlayerQuestData().acceptQuest(KEY, quest);
            data.getPlayerQuestData().completeQuest(KEY);
            float sp = data.getResources().getTrainingPoints();
            int xp = player.totalExperience;
            var area = player.getBoundingBox().inflate(6);
            QuestService.claimReward(player, KEY, -1);
            var progress = data.getPlayerQuestData().getProgress(KEY);
            helper.assertTrue(!progress.isRewardClaimed(0), "Item reward must stay pending with a full inventory");
            helper.assertTrue(progress.isRewardClaimed(1) && progress.isRewardClaimed(2), "SP and XP of the same click must be delivered");
            helper.assertTrue(data.getResources().getTrainingPoints() == sp + 50, "SP not delivered exactly once");
            helper.assertTrue(player.totalExperience > xp, "XP not delivered");
            helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 0, "Diamond delivered into a full inventory");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area,
                    e -> e.getItem().is(Items.DIAMOND)).isEmpty(), "Nothing may fall to the ground");
            player.getInventory().items.set(0, ItemStack.EMPTY);
            QuestService.claimReward(player, KEY, -1);
            QuestService.claimReward(player, KEY, -1);
            helper.assertTrue(progress.isRewardClaimed(0), "Item reward not marked after space appeared");
            helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 2, "Diamonds must arrive exactly once");
            helper.assertTrue(data.getResources().getTrainingPoints() == sp + 50, "SP duplicated by the later claim");
        } finally { quest.setRepeatable(repeatable); quest.getRewards().clear(); quest.getRewards().addAll(original); }
        helper.succeed();
    }
}
