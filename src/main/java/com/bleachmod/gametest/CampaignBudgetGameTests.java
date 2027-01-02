package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestService;
import com.bleachmod.common.quest.rewards.QuestReward;
import com.bleachmod.common.quest.rewards.SkillReward;
import com.bleachmod.common.quest.rewards.TpsReward;
import com.bleachmod.common.quest.rewards.TransformationReward;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;

/** Campaign SP budget and R-1: quest rewards of capabilities only make them available. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class CampaignBudgetGameTests {
    @GameTest(template = "empty")
    public static void substituteSagaPaysItsSpBudget(GameTestHelper helper) {
        float total = 0;
        for (int id = 1; id <= 10; id++) {
            Quest quest = QuestRegistry.getQuest("shinigami_substitute:" + id);
            helper.assertTrue(quest != null, "Missing quest " + id);
            float sum = 0;
            for (QuestReward reward : quest.getRewards()) {
                if (reward instanceof TpsReward) sum += reward.toJson().get("amount").getAsFloat();
            }
            helper.assertTrue(sum > 0, "Quest " + id + " has no TPS reward");
            total += sum;
        }
        helper.assertTrue(total >= 2480, "Saga SP budget too low: " + total);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void capabilityRewardsOnlyDiscover(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "BudgetTest"));
        PlayerData data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Capability missing"));
        data.initializeShinigami();
        Quest quest = QuestRegistry.getQuest("shinigami_substitute:3");
        boolean repeatable = quest.isRepeatable();
        quest.setRepeatable(true);
        var original = new ArrayList<>(quest.getRewards());
        try {
            data.getCharacter().bindZanpakuto(com.bleachmod.common.data.CharacterData.RYUJIN);
            data.getCharacter().setPersonalEra(7); // phase 1.4 e: the Bankai reward only discovers once the era allows it
            float before = data.getResources().getTrainingPoints();
            quest.getRewards().clear();
            quest.getRewards().add(new TransformationReward("zanpakuto", "shikai", 0));
            quest.getRewards().add(new SkillReward("zanpakuto", 2));
            data.getPlayerQuestData().acceptQuest(quest.getQuestKey(), quest);
            data.getPlayerQuestData().completeQuest(quest.getQuestKey());
            QuestService.claimReward(player, quest.getQuestKey(), -1);
            var character = data.getCharacter();
            helper.assertTrue(character.isFormDiscovered("shikai"), "Shikai not discovered");
            helper.assertTrue(character.isFormDiscovered("bankai"), "Bankai not discovered");
            helper.assertTrue(!character.isFormPurchased("shikai"), "Reward bought Shikai");
            helper.assertTrue(!character.isFormPurchased("bankai"), "Reward bought Bankai");
            helper.assertTrue(data.getResources().getTrainingPoints() == before, "Capability rewards changed SP");
        } finally { quest.setRepeatable(repeatable); quest.getRewards().clear(); quest.getRewards().addAll(original); }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void untouchedWorldCatalogReceivesPrizesAndEditedOneSurvives(GameTestHelper helper) {
        try {
            var pretty = new com.google.gson.GsonBuilder().setPrettyPrinting().create();
            java.nio.file.Path root = java.nio.file.Files.createTempDirectory("bleach-catalog");
            java.nio.file.Path dir = java.nio.file.Files.createDirectories(root.resolve("quests").resolve("shinigami_substitute"));
            com.google.gson.JsonObject untouched = null, edited = null;
            for (var entry : com.bleachmod.common.quest.StoryQuestDefaults.bundled().getAsJsonArray("quests")) {
                var json = entry.getAsJsonObject().deepCopy();
                if (!"shinigami_substitute".equals(json.remove("sagaId").getAsString())) continue;
                if (json.get("id").getAsInt() == 5) untouched = json;
                if (json.get("id").getAsInt() == 6) edited = json;
            }
            var oldUntouched = untouched.deepCopy(); oldUntouched.add("rewards", new com.google.gson.JsonArray());
            var oldEdited = edited.deepCopy(); oldEdited.add("rewards", new com.google.gson.JsonArray()); oldEdited.addProperty("title", "custom.title");
            java.nio.file.Files.writeString(dir.resolve("05.json"), pretty.toJson(oldUntouched));
            java.nio.file.Files.writeString(dir.resolve("06.json"), pretty.toJson(oldEdited));
            com.bleachmod.common.quest.StoryQuestDefaults.writeIfMissing(root);
            var updated = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(dir.resolve("05.json"))).getAsJsonObject();
            helper.assertTrue(updated.equals(untouched), "Untouched world copy did not receive the SP prize");
            helper.assertTrue(java.nio.file.Files.exists(dir.resolve("05.json.pre-rewards.bak")), "Backup missing");
            var kept = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(dir.resolve("06.json"))).getAsJsonObject();
            helper.assertTrue(kept.equals(oldEdited) && !java.nio.file.Files.exists(dir.resolve("06.json.pre-rewards.bak")), "Edited world copy was overwritten");
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        helper.succeed();
    }
}
