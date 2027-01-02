package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.quest.*;
import com.bleachmod.server.events.QuestEvents;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Saved quest milestones: a failed quest returns to its last completed checkpoint objective. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class QuestCheckpointGameTests {
    private static final String PREP = "shinigami_substitute:9";

    private static FakePlayer player(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "CheckpointQA"));
        PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability")).initializeShinigami();
        return player;
    }

    private static JsonObject bundledQuest(int id) throws java.io.IOException {
        for (var entry : StoryQuestDefaults.bundled().getAsJsonArray("quests")) {
            var json = entry.getAsJsonObject().deepCopy();
            if ("shinigami_substitute".equals(json.get("sagaId").getAsString()) && json.get("id").getAsInt() == id) return json;
        }
        throw new IllegalStateException("Missing bundled quest " + id);
    }

    @GameTest(template = "empty")
    public static void losingToUraharaKeepsUruru(GameTestHelper helper) {
        var player = player(helper);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        Quest quest = QuestRegistry.getQuest(PREP);
        helper.assertTrue(quest != null && quest.hasCheckpoints() && quest.getObjectives().get(0).isCheckpoint()
                && !quest.getObjectives().get(1).isCheckpoint(), "PREP-01 checkpoint not loaded");
        data.getPlayerQuestData().acceptQuest(PREP, quest);
        var progress = data.getPlayerQuestData().getProgress(PREP);
        progress.setObjectiveProgress(0, 1); progress.setObjectiveProgress(1, 1);
        progress.setEncounterStarted(true);
        var attempt = progress.getAttemptId();
        QuestService.failQuest(player, data, PREP);
        helper.assertTrue(progress.getStatus() == QuestStatus.ACCEPTED, "Checkpoint failure changed status");
        helper.assertTrue(progress.getObjectiveProgress(0) == 1 && progress.getObjectiveProgress(1) == 0, "Milestone not kept");
        helper.assertTrue(progress.getFailureCount() == 1 && !progress.isEncounterStarted(), "Attempt not reset");
        helper.assertTrue(!attempt.equals(progress.getAttemptId()), "Attempt id not renewed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deathBeforeMilestoneRestartsWithoutFailing(GameTestHelper helper) {
        var player = player(helper);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        data.getPlayerQuestData().acceptQuest(PREP, QuestRegistry.getQuest(PREP));
        var progress = data.getPlayerQuestData().getProgress(PREP);
        progress.setEncounterStarted(true);
        QuestService.failQuest(player, data, PREP);
        helper.assertTrue(progress.getStatus() == QuestStatus.ACCEPTED, "Restart marked the quest failed");
        helper.assertTrue(progress.getObjectiveProgress(0) == 0 && progress.getObjectiveProgress(1) == 0, "Objectives not reset");
        helper.assertTrue(progress.getFailureCount() == 1 && !progress.isEncounterStarted(), "Attempt not reset");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void playerDeathTriggersCheckpoint(GameTestHelper helper) {
        var player = player(helper);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        data.getPlayerQuestData().acceptQuest(PREP, QuestRegistry.getQuest(PREP));
        var progress = data.getPlayerQuestData().getProgress(PREP);
        progress.setObjectiveProgress(0, 1); progress.setObjectiveProgress(1, 1); progress.setEncounterStarted(true);
        QuestEvents.handlePlayerQuestFailure(player);
        helper.assertTrue(progress.getStatus() == QuestStatus.ACCEPTED, "Death failed the checkpoint quest");
        helper.assertTrue(progress.getObjectiveProgress(0) == 1 && progress.getObjectiveProgress(1) == 0, "Death did not return to milestone");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deathOutsideEncounterLeavesCheckpointQuestAlone(GameTestHelper helper) {
        var player = player(helper);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        data.getPlayerQuestData().acceptQuest(PREP, QuestRegistry.getQuest(PREP));
        var progress = data.getPlayerQuestData().getProgress(PREP);
        progress.setObjectiveProgress(0, 1);
        var attempt = progress.getAttemptId();
        QuestEvents.handlePlayerQuestFailure(player);
        helper.assertTrue(progress.getStatus() == QuestStatus.ACCEPTED && progress.getObjectiveProgress(0) == 1, "Death outside the encounter touched progress");
        helper.assertTrue(progress.getFailureCount() == 0 && attempt.equals(progress.getAttemptId()), "Death outside the encounter counted as a failure");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oldSavedDefinitionStillMatches(GameTestHelper helper) {
        try {
            Quest quest = QuestRegistry.getQuest(PREP);
            JsonObject old = bundledQuest(9);
            old.remove("sagaId");
            old.getAsJsonArray("objectives").forEach(o -> o.getAsJsonObject().remove("checkpoint"));
            Quest legacy = QuestParser.parseQuest(old, "shinigami_substitute");
            helper.assertTrue(!legacy.hasCheckpoints() && quest.hasCheckpoints(), "Fixture does not differ by checkpoint");
            helper.assertTrue(quest.toJson().getAsJsonArray("objectives").get(0).getAsJsonObject().has("checkpoint"), "toJson omits true flag");
            helper.assertTrue(!quest.toJson().getAsJsonArray("objectives").get(1).getAsJsonObject().has("checkpoint"), "toJson emits false flag");
            helper.assertTrue(legacy.progressDefinition().equals(quest.progressDefinition()), "Checkpoint changed the fingerprint");
            QuestProgress saved = new QuestProgress(PREP);
            saved.initializeRequirements(legacy);
            saved.setStatus(QuestStatus.ACCEPTED); saved.setObjectiveProgress(0, 1);
            QuestProgress reloaded = QuestProgress.load(saved.save());
            helper.assertTrue(reloaded.matchesDefinition(quest) && reloaded.bindDefinition(quest), "Old definition no longer binds");
            helper.assertTrue(reloaded.getObjectiveProgress(0) == 1 && reloaded.getStatus() == QuestStatus.ACCEPTED, "Progress lost");
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void untouchedWorldCatalogReceivesCheckpointAndEditedOneSurvives(GameTestHelper helper) {
        try {
            var pretty = new com.google.gson.GsonBuilder().setPrettyPrinting().create();
            java.nio.file.Path root = java.nio.file.Files.createTempDirectory("bleach-checkpoint");
            java.nio.file.Path dir = java.nio.file.Files.createDirectories(root.resolve("quests").resolve("shinigami_substitute"));
            JsonObject bundled = bundledQuest(9); bundled.remove("sagaId");
            JsonObject oldUntouched = bundled.deepCopy();
            oldUntouched.getAsJsonArray("objectives").forEach(o -> o.getAsJsonObject().remove("checkpoint"));
            JsonObject oldEdited = oldUntouched.deepCopy(); oldEdited.addProperty("title", "custom.title");
            java.nio.file.Files.writeString(dir.resolve("09.json"), pretty.toJson(oldUntouched));
            java.nio.file.Files.writeString(dir.resolve("10.json"), pretty.toJson(oldEdited));
            // Restrict the run to the two fixtures; the other catalog quests are simply created.
            StoryQuestDefaults.writeIfMissing(root);
            var updated = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(dir.resolve("09.json"))).getAsJsonObject();
            helper.assertTrue(updated.equals(bundled), "Untouched world copy did not receive the checkpoint");
            helper.assertTrue(java.nio.file.Files.exists(dir.resolve("09.json.pre-checkpoints.bak")), "Backup missing");
            // 10.json holds an edited copy of quest 9, so it differs from bundled quest 10 in more than additions.
            var kept = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(dir.resolve("10.json"))).getAsJsonObject();
            helper.assertTrue(kept.equals(oldEdited) && !java.nio.file.Files.exists(dir.resolve("10.json.pre-checkpoints.bak")), "Edited world copy was overwritten");
            // Same quest, edited in place: stays untouched.
            java.nio.file.Files.writeString(dir.resolve("09.json"), pretty.toJson(oldEdited));
            StoryQuestDefaults.writeIfMissing(root);
            var again = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(dir.resolve("09.json"))).getAsJsonObject();
            helper.assertTrue(again.equals(oldEdited), "Edited copy of the checkpoint quest was overwritten");
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void questWithoutCheckpointsStillFails(GameTestHelper helper) {
        var player = player(helper);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        String key = "shinigami_substitute:5";
        Quest quest = QuestRegistry.getQuest(key);
        helper.assertTrue(quest != null && !quest.hasCheckpoints(), "Fixture quest has checkpoints");
        data.getPlayerQuestData().acceptQuest(key, quest);
        var progress = data.getPlayerQuestData().getProgress(key);
        progress.setObjectiveProgress(0, 1);
        QuestService.failQuest(player, data, key);
        helper.assertTrue(progress.getStatus() == QuestStatus.FAILED, "Quest without checkpoints did not fail");
        helper.assertTrue(progress.getObjectiveProgress(0) == 0 && progress.getFailureCount() == 1, "markFailed behaviour changed");
        helper.succeed();
    }
}
