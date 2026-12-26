package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.*;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.entity.CampaignTrainingActor;
import com.bleachmod.entity.HollowBossEntity;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * M14-05E: on a Peaceful world combat missions do not start and a running encounter is paused without a failure.
 * Every test is synchronous (no delays) and restores the world difficulty in a finally block; the batch hooks restore it
 * once more in case a test died before its own finally ran.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class PeacefulMissionGameTests {
    private static final String BATCH = "peaceful_missions";
    private static final String OPENING = RukiaOpeningQuest.KEY;
    private static final String PREP = FirstZanpakutoChoice.OPENING_QUEST;
    private static final String PREP_CONFIG = "{\"" + PREP + "\":{\"arena_radius\":15}}";
    private static final String TALK_ONLY = "shinigami_substitute:10";

    private static volatile Difficulty savedDifficulty;

    @BeforeBatch(batch = BATCH)
    public static void rememberDifficulty(ServerLevel level) {
        savedDifficulty = level.getServer().getWorldData().getDifficulty();
    }

    @AfterBatch(batch = BATCH)
    public static void restoreDifficulty(ServerLevel level) {
        Difficulty saved = savedDifficulty;
        if (saved != null) level.getServer().setDifficulty(saved, true);
    }

    // ---- 1. Blocked at the start ------------------------------------------------------------------------------------

    @GameTest(template = "empty", batch = BATCH)
    public static void peacefulBlocksTheOpeningEncounterStart(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        Difficulty original = server.getWorldData().getDifficulty();
        Opening o = null;
        try {
            server.setDifficulty(Difficulty.PEACEFUL, true);
            o = new Opening(helper);
            int[] before = o.objectives();
            int failures = o.progress.getFailureCount();
            RukiaOpeningQuest.dialogue(o.player, o.npc);
            o.assertBlocked(before, failures);
            // A second attempt is refused the same way and never counts as a failure.
            RukiaOpeningQuest.dialogue(o.player, o.npc);
            o.assertBlocked(before, failures);
        } finally {
            if (o != null) o.close();
            server.setDifficulty(original, true);
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena", batch = BATCH)
    public static void peacefulBlocksThePrepTrainingStart(GameTestHelper helper) throws Exception {
        var server = helper.getLevel().getServer();
        Difficulty original = server.getWorldData().getDifficulty();
        try (var c = new Prep(helper)) {
            server.setDifficulty(Difficulty.PEACEFUL, true);
            c.progress.setObjectiveProgress(0, 1);
            int failures = c.progress.getFailureCount();
            helper.assertTrue(MissionDifficultyService.blockedByPeaceful(c.player, c.quest), "PREP-01 is not a blocked combat mission");
            CampaignMission.begin(c.player, c.quest, c.service.getId());
            c.assertBlocked(failures);
        } finally {
            server.setDifficulty(original, true);
        }
        helper.succeed();
    }

    // ---- 3. Interrupted in the middle -------------------------------------------------------------------------------

    @GameTest(template = "empty", batch = BATCH)
    public static void switchingToPeacefulInterruptsTheOpeningWithoutAFailure(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        Difficulty original = server.getWorldData().getDifficulty();
        Opening o = null;
        try {
            server.setDifficulty(Difficulty.NORMAL, true);
            o = new Opening(helper);
            RukiaOpeningQuest.dialogue(o.player, o.npc);
            helper.assertTrue(o.progress.isEncounterStarted() && o.actors().size() == 1
                    && o.actors().get(0) instanceof HollowBossEntity, "The opening encounter did not start on Normal");
            int[] before = o.objectives();
            int failures = o.progress.getFailureCount();
            helper.assertTrue(!MissionDifficultyService.interruptIfPeaceful(o.player), "Normal world interrupted the encounter");
            helper.assertTrue(o.progress.isEncounterStarted() && o.actors().size() == 1, "Normal world removed the encounter");

            server.setDifficulty(Difficulty.PEACEFUL, true);
            helper.assertTrue(MissionDifficultyService.interruptIfPeaceful(o.player), "Peaceful did not interrupt the encounter");
            o.assertPaused(before, failures);
            helper.assertTrue(!MissionDifficultyService.interruptIfPeaceful(o.player), "A paused encounter was interrupted twice");
            o.assertPaused(before, failures);
        } finally {
            if (o != null) o.close();
            server.setDifficulty(original, true);
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena", batch = BATCH)
    public static void switchingToPeacefulInterruptsThePrepDuelAndItResumes(GameTestHelper helper) throws Exception {
        var server = helper.getLevel().getServer();
        Difficulty original = server.getWorldData().getDifficulty();
        try (var c = new Prep(helper)) {
            server.setDifficulty(Difficulty.NORMAL, true);
            var duel = c.startDuel();
            int failures = c.progress.getFailureCount();
            server.setDifficulty(Difficulty.PEACEFUL, true);
            helper.assertTrue(MissionDifficultyService.interruptIfPeaceful(c.player), "Peaceful did not interrupt the duel");
            helper.assertTrue(duel.isRemoved(), "The duel actor stayed after the interruption");
            helper.assertTrue(c.progress.getObjectiveProgress(0) == 1 && c.progress.getObjectiveProgress(1) == 0, "Objective progress changed");
            c.assertBlocked(failures);

            // 4. Back to normal: the released run lets the same start work again.
            server.setDifficulty(Difficulty.NORMAL, true);
            var again = c.start();
            helper.assertTrue(again.isAlive() && !again.isRemoved() && c.progress.getFailureCount() == failures,
                    "The duel did not resume cleanly");
        } finally {
            server.setDifficulty(original, true);
        }
        helper.succeed();
    }

    // ---- 4. Back to normal ------------------------------------------------------------------------------------------

    @GameTest(template = "empty", batch = BATCH)
    public static void openingStartsAfterABlockedAttemptWhenTheWorldIsNormalAgain(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        Difficulty original = server.getWorldData().getDifficulty();
        Opening o = null;
        try {
            server.setDifficulty(Difficulty.PEACEFUL, true);
            o = new Opening(helper);
            int[] before = o.objectives();
            int failures = o.progress.getFailureCount();
            RukiaOpeningQuest.dialogue(o.player, o.npc);
            o.assertBlocked(before, failures);

            server.setDifficulty(Difficulty.NORMAL, true);
            RukiaOpeningQuest.dialogue(o.player, o.npc);
            helper.assertTrue(o.progress.isEncounterStarted() && o.actors().size() == 1
                    && o.actors().get(0) instanceof HollowBossEntity, "The opening did not start after the world went back to Normal");
            helper.assertTrue(o.progress.getFailureCount() == failures && o.progress.getStatus() == QuestStatus.ACCEPTED,
                    "The blocked attempt left a failure behind");
        } finally {
            if (o != null) o.close();
            server.setDifficulty(original, true);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void openingResumesAfterAnInterruptionWhenTheWorldIsNormalAgain(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        Difficulty original = server.getWorldData().getDifficulty();
        Opening o = null;
        try {
            server.setDifficulty(Difficulty.NORMAL, true);
            o = new Opening(helper);
            RukiaOpeningQuest.dialogue(o.player, o.npc);
            helper.assertTrue(o.progress.isEncounterStarted(), "The opening encounter did not start on Normal");
            int failures = o.progress.getFailureCount();
            server.setDifficulty(Difficulty.PEACEFUL, true);
            helper.assertTrue(MissionDifficultyService.interruptIfPeaceful(o.player), "Peaceful did not interrupt the encounter");
            // The interrupted attempt is a pending retry, so the gate (and the talk prompt) stays open for it.
            helper.assertTrue(RukiaOpeningQuest.isRetryPending(o.progress), "The interrupted opening is not a pending retry");

            server.setDifficulty(Difficulty.NORMAL, true);
            RukiaOpeningQuest.dialogue(o.player, o.npc);
            helper.assertTrue(o.progress.isEncounterStarted() && o.actors().size() == 1
                    && o.actors().get(0) instanceof HollowBossEntity, "The opening did not resume after the world went back to Normal");
            helper.assertTrue(o.progress.getFailureCount() == failures && o.progress.getStatus() == QuestStatus.ACCEPTED,
                    "The interruption left a failure behind");
        } finally {
            if (o != null) o.close();
            server.setDifficulty(original, true);
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena", batch = BATCH)
    public static void prepTrainingStartsAfterABlockedAttemptWhenTheWorldIsNormalAgain(GameTestHelper helper) throws Exception {
        var server = helper.getLevel().getServer();
        Difficulty original = server.getWorldData().getDifficulty();
        try (var c = new Prep(helper)) {
            server.setDifficulty(Difficulty.PEACEFUL, true);
            c.progress.setObjectiveProgress(0, 1);
            int failures = c.progress.getFailureCount();
            CampaignMission.begin(c.player, c.quest, c.service.getId());
            c.assertBlocked(failures);

            server.setDifficulty(Difficulty.NORMAL, true);
            var duel = c.start();
            helper.assertTrue(duel.isAlive() && c.progress.getFailureCount() == failures
                    && c.progress.getStatus() == QuestStatus.ACCEPTED, "The training did not start after the world went back to Normal");
        } finally {
            server.setDifficulty(original, true);
        }
        helper.succeed();
    }

    // ---- 5. Non-combat missions are untouched -----------------------------------------------------------------------

    @GameTest(template = "empty", batch = BATCH)
    public static void dialogueAndTravelMissionsIgnorePeaceful(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        Difficulty original = server.getWorldData().getDifficulty();
        try {
            server.setDifficulty(Difficulty.PEACEFUL, true);
            var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "PeacefulQA"));
            var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
            data.initializeShinigami();

            Quest talk = QuestRegistry.getQuest(TALK_ONLY);
            helper.assertTrue(talk != null && !talk.hasKillObjective(), "Fixture: " + TALK_ONLY + " should have no kill objective");
            helper.assertTrue(!MissionDifficultyService.isCombatMission(talk), "A story-only mission counts as combat");
            helper.assertTrue(!MissionDifficultyService.blockedByPeaceful(player, talk), "A story-only mission is blocked on Peaceful");
            helper.assertTrue(!MissionDifficultyService.isCombatMission(null), "null counts as combat");

            // The combat ones are combat, so the check is not vacuous.
            // PREP-01 counts as combat only with its training site installed; the Prep tests above cover it.
            helper.assertTrue(MissionDifficultyService.isCombatMission(QuestRegistry.getQuest(OPENING)), "The opening is not a combat mission");

            // A dialogue step advances on Peaceful and nothing is interrupted.
            // The mission is an expedition placeholder, so its encounter is marked started by hand; a running
            // non-combat encounter must survive the Peaceful interruption check and still take its step.
            data.getPlayerQuestData().acceptQuest(TALK_ONLY, talk);
            var progress = data.getPlayerQuestData().getProgress(TALK_ONLY);
            progress.setEncounterStarted(true);
            helper.assertTrue(!MissionDifficultyService.interruptIfPeaceful(player) && progress.isEncounterStarted(),
                    "Peaceful interrupted a mission without combat");
            QuestService.incrementObjective(player, data, TALK_ONLY, talk, 0, 1);
            helper.assertTrue(progress.getObjectiveProgress(0) == 1 && data.getPlayerQuestData().isCompleted(TALK_ONLY),
                    "A dialogue step did not advance on Peaceful");
        } finally {
            server.setDifficulty(original, true);
        }
        helper.succeed();
    }

    // ---- Fixtures ---------------------------------------------------------------------------------------------------

    /** Accepted opening mission (Rukia at karakura_inicio) on a stone platform. */
    private static final class Opening {
        final GameTestHelper helper;
        final FakePlayer player;
        final QuestNpcEntity npc;
        final PlayerData data;
        final QuestProgress progress;

        Opening(GameTestHelper helper) {
            this.helper = helper;
            this.player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "PeacefulQA"));
            this.data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
            data.initializeShinigami();
            this.npc = ModEntities.NPC_RUKIA.get().create(helper.getLevel());
            var pos = helper.absolutePos(new BlockPos(1, 3, 1));
            npc.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
            npc.setQuestContext("karakura_inicio");
            helper.getLevel().addFreshEntity(npc);
            player.setPos(npc.position());
            for (int x = 4; x <= 10; x++) for (int z = -2; z <= 4; z++) helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
            QuestService.startQuest(player, OPENING, npc);
            this.progress = data.getPlayerQuestData().getProgress(OPENING);
            helper.assertTrue(progress != null && progress.getStatus() == QuestStatus.ACCEPTED && !progress.isEncounterStarted(),
                    "Fixture: the opening was not accepted cleanly");
        }

        int[] objectives() {
            return new int[]{progress.getObjectiveProgress(0), progress.getObjectiveProgress(1), progress.getObjectiveProgress(2)};
        }

        List<Entity> actors() {
            var list = new ArrayList<Entity>();
            for (var entity : helper.getLevel().getAllEntities()) {
                var tag = entity.getPersistentData();
                if (OPENING.equals(tag.getString(Reference.TAG_QUEST_KEY)) && tag.hasUUID(Reference.TAG_QUEST_OWNER)
                        && player.getUUID().equals(tag.getUUID(Reference.TAG_QUEST_OWNER))) list.add(entity);
            }
            return list;
        }

        void assertBlocked(int[] objectives, int failures) {
            helper.assertTrue(actors().isEmpty(), "A blocked start still created an actor");
            helper.assertTrue(!progress.isEncounterStarted(), "A blocked start marked the encounter as started");
            helper.assertTrue(progress.getStatus() == QuestStatus.ACCEPTED && progress.getFailureCount() == failures,
                    "A blocked start changed the status or counted a failure");
            helper.assertTrue(java.util.Arrays.equals(objectives, objectives()), "A blocked start changed the objectives");
        }

        void assertPaused(int[] objectives, int failures) {
            helper.assertTrue(actors().isEmpty(), "The interruption left an actor behind");
            helper.assertTrue(!progress.isEncounterStarted(), "The interruption left the encounter started");
            helper.assertTrue(progress.getStatus() == QuestStatus.ACCEPTED && progress.getFailureCount() == failures,
                    "The interruption changed the status or counted a failure");
            helper.assertTrue(java.util.Arrays.equals(objectives, objectives()), "The interruption changed the objectives");
        }

        void close() {
            StoryQuestService.cleanup(player, OPENING);
            npc.discard();
        }
    }

    /** Accepted PREP-01 with a bound service Urahara and the temporary campaign_sites.json installed. */
    private static final class Prep implements AutoCloseable {
        final GameTestHelper helper;
        final AutoCloseable fixture;
        final FakePlayer player;
        final QuestNpcEntity service;
        final Quest quest;
        final PlayerQuestData quests;
        final QuestProgress progress;

        Prep(GameTestHelper helper) throws IOException {
            this.helper = helper;
            this.fixture = fixtureFor(PREP_CONFIG, helper);
            this.quest = QuestRegistry.getQuest(PREP);
            this.service = ModEntities.NPC_URAHARA.get().create(helper.getLevel());
            var pos = helper.absolutePos(new BlockPos(1, 3, 1));
            service.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
            service.setQuestContext("karakura_campo");
            helper.getLevel().addFreshEntity(service);
            for (int x = -3; x <= 12; x++) for (int z = -3; z <= 5; z++) helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
            this.player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "PeacefulQA"));
            var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
            data.initializeShinigami();
            data.getPlayerQuestData().completeQuest("shinigami_substitute:8");
            this.quests = data.getPlayerQuestData();
            player.setPos(service.position());
            QuestService.startQuest(player, PREP, service);
            this.progress = quests.getProgress(PREP);
        }

        /** Pursuit credited, the Urahara duel actor live. */
        CampaignTrainingActor startDuel() {
            progress.setObjectiveProgress(0, 1);
            return start();
        }

        CampaignTrainingActor start() {
            CampaignMission.begin(player, quest, service.getId());
            var waypoint = quests.getWaypoint(PREP);
            helper.assertTrue(progress.isEncounterStarted() && waypoint != null
                    && helper.getLevel().getEntity(waypoint.entityId()) instanceof CampaignTrainingActor, "Training actor did not spawn");
            return (CampaignTrainingActor) helper.getLevel().getEntity(waypoint.entityId());
        }

        void assertBlocked(int failures) {
            var waypoint = quests.getWaypoint(PREP);
            helper.assertTrue(!progress.isEncounterStarted(), "The training is still marked as started");
            helper.assertTrue(waypoint == null || !(helper.getLevel().getEntity(waypoint.entityId()) instanceof CampaignTrainingActor),
                    "A training actor exists");
            for (var entity : helper.getLevel().getAllEntities()) {
                var tag = entity.getPersistentData();
                helper.assertTrue(!(PREP.equals(tag.getString(Reference.TAG_QUEST_KEY)) && tag.hasUUID(Reference.TAG_QUEST_OWNER)
                        && player.getUUID().equals(tag.getUUID(Reference.TAG_QUEST_OWNER))), "A mission actor of PREP-01 is still in the world");
            }
            helper.assertTrue(progress.getStatus() == QuestStatus.ACCEPTED && progress.getFailureCount() == failures && !quests.isCompleted(PREP),
                    "The training status or failure count changed");
        }

        @Override public void close() throws Exception {
            CampaignActivities.interrupt(player);
            service.discard();
            fixture.close();
        }
    }

    private static AutoCloseable fixtureFor(String config, GameTestHelper helper) throws IOException {
        MinecraftServer server = helper.getLevel().getServer();
        var restore = QuestRegistry.prepare(server);
        Path root = Path.of("qa-campaign-sites", UUID.randomUUID().toString());
        Files.createDirectories(root);
        StoryQuestDefaults.writeIfMissing(root);
        Files.writeString(root.resolve("campaign_sites.json"), config);
        QuestRegistry.installServer(QuestRegistry.prepare(root));
        return () -> QuestRegistry.installServer(restore);
    }
}
