package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.events.BleachEvents;
import com.bleachmod.common.quest.*;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.entity.CampaignTrainingActor;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.events.QuestEvents;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Integration of the authored campaign activities with the phase 1.4 checkpoint, era and first Zanpakuto rules. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class CampaignIntegrationGameTests {
    private static final String PREP = FirstZanpakutoChoice.OPENING_QUEST;

    /** Records completions that went through QuestService.checkAndComplete (the only poster of QuestCompletedEvent). */
    public static final class CompletionProbe {
        final List<String> completed = new ArrayList<>();
        @SubscribeEvent public void onCompleted(BleachEvents.QuestCompletedEvent event) { completed.add(event.getQuestKey()); }
    }

    @GameTest(template = "campaign_arena")
    public static void preparationActivityCompletesThroughQuestServiceAndOpensInnerWorld(GameTestHelper helper) throws Exception {
        try (var fixture = fixture(helper)) {
            var player = player(helper, "shinigami_substitute:8");
            var data = data(player);
            var quests = data.getPlayerQuestData();
            var service = npc(helper);
            floor(helper);
            player.setPos(service.position());
            Quest quest = QuestRegistry.getQuest(PREP);
            helper.assertTrue(CampaignMission.Activity.forQuest(quest) == CampaignMission.Activity.PREPARATION,
                    "Checkpoint flag broke the PREP-01 activity match");
            var probe = new CompletionProbe();
            MinecraftForge.EVENT_BUS.register(probe);
            try {
                QuestService.startQuest(player, PREP, service);
                helper.assertTrue(!FirstZanpakutoChoice.isOpen(data), "Inner World open before PREP-01");
                CampaignMission.begin(player, quest, service.getId());
                var ururu = actor(helper, quests);
                helper.assertTrue(ururu != null && ururu.isUruru(), "Ururu did not spawn");
                player.setPos(ururu.getX(), ururu.getY(), ururu.getZ() + 2);
                for (int i = 0; i < 1200 && quests.getProgress(PREP).getObjectiveProgress(0) == 0; i++) CampaignActivities.tick(player);
                helper.assertTrue(quests.getProgress(PREP).getObjectiveProgress(0) == 1, "Pursuit stage not credited");
                player.setPos(service.position());
                CampaignMission.begin(player, quest, service.getId());
                var duel = actor(helper, quests);
                helper.assertTrue(duel != null && !duel.isUruru(), "Duel actor did not spawn");
                var before = player.position();
                String formBefore = data.getCharacter().getActiveForm();
                duel.enterOpeningForTest(); // A hit only counts in Urahara's opening or from outside his guard cone.
                duel.hurt(helper.getLevel().damageSources().playerAttack(player), 2);
                helper.assertTrue(quests.isCompleted(PREP), "Valid hit did not complete PREP-01");
                helper.assertTrue(probe.completed.contains(PREP), "Completion bypassed QuestService.checkAndComplete");
                helper.assertTrue(FirstZanpakutoChoice.isOpen(data) && FirstZanpakutoChoice.isPending(data),
                        "PREP-01 completion did not open the first Zanpakuto choice");
                helper.assertTrue(player.position().distanceTo(before) < .01, "Completion teleported the player");
                helper.assertTrue(java.util.Objects.equals(formBefore, data.getCharacter().getActiveForm()), "Completion changed the form");
            } finally {
                MinecraftForge.EVENT_BUS.unregister(probe);
                CampaignActivities.interrupt(player); service.discard();
            }
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void deathDuringLiveDuelRetainsPursuitOnce(GameTestHelper helper) throws Exception {
        try (var fixture = fixture(helper)) {
            var player = player(helper, "shinigami_substitute:8");
            var quests = data(player).getPlayerQuestData();
            var service = npc(helper);
            floor(helper);
            player.setPos(service.position());
            Quest quest = QuestRegistry.getQuest(PREP);
            try {
                QuestService.startQuest(player, PREP, service);
                var progress = quests.getProgress(PREP);
                progress.setObjectiveProgress(0, 1);
                CampaignMission.begin(player, quest, service.getId());
                helper.assertTrue(progress.isEncounterStarted() && actor(helper, quests) != null, "Duel did not start");
                int failures = progress.getFailureCount();
                QuestEvents.handlePlayerQuestFailure(player);
                helper.assertTrue(progress.getStatus() == QuestStatus.ACCEPTED && progress.getObjectiveProgress(0) == 1
                        && progress.getObjectiveProgress(1) == 0 && !progress.isEncounterStarted(), "Death did not return to the pursuit checkpoint");
                helper.assertTrue(progress.getFailureCount() == failures + 1, "Death was handled more than once");
            } finally { CampaignActivities.interrupt(player); service.discard(); }
        }
        helper.succeed();
    }

    /** Quest progress saved before the campaign merge has no encounter actor or sphere gauge; it loads leniently. */
    @GameTest(template = "empty")
    public static void preMergeQuestProgressLoadsWithoutCampaignFields(GameTestHelper helper) {
        Quest quest = QuestRegistry.getQuest(PREP);
        QuestProgress fresh = new QuestProgress(PREP);
        fresh.initializeRequirements(quest);
        fresh.setStatus(QuestStatus.ACCEPTED);
        fresh.setObjectiveProgress(0, 1);
        var old = fresh.save();
        old.remove("encounterActor"); old.remove("encounterPos"); old.remove("sphere");
        var loaded = QuestProgress.load(old);
        helper.assertTrue(loaded.getEncounterActor() == null && loaded.getEncounterPos() == null && loaded.getSphereGauge() == null,
                "Missing campaign fields did not load as empty");
        helper.assertTrue(loaded.getStatus() == QuestStatus.ACCEPTED && loaded.getObjectiveProgress(0) == 1
                && loaded.matchesDefinition(quest) && loaded.bindDefinition(quest), "Pre-merge progress was not preserved");
        var bad = old.copy(); bad.putIntArray("sphere", new int[]{500, 0, 0});
        helper.assertTrue(QuestProgress.load(bad).getSphereGauge() == null, "Malformed sphere gauge was accepted");
        helper.succeed();
    }

    private static CampaignTrainingActor actor(GameTestHelper helper, PlayerQuestData quests) {
        var waypoint = quests.getWaypoint(PREP);
        return waypoint != null && helper.getLevel().getEntity(waypoint.entityId()) instanceof CampaignTrainingActor a ? a : null;
    }

    private static FakePlayer player(GameTestHelper helper, String... completed) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "CampaignIntegrationQA"));
        var data = data(player);
        data.initializeShinigami();
        for (String key : completed) data.getPlayerQuestData().completeQuest(key);
        return player;
    }

    private static PlayerData data(FakePlayer player) {
        return PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
    }

    private static QuestNpcEntity npc(GameTestHelper helper) {
        var npc = ModEntities.NPC_URAHARA.get().create(helper.getLevel());
        var pos = helper.absolutePos(new BlockPos(1, 3, 1));
        npc.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        npc.setQuestContext("karakura_campo");
        helper.getLevel().addFreshEntity(npc);
        return npc;
    }

    private static void floor(GameTestHelper helper) {
        for (int x = -3; x <= 12; x++) for (int z = -3; z <= 5; z++) helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
    }

    private static AutoCloseable fixture(GameTestHelper helper) throws IOException {
        JsonObject config = JsonParser.parseString("{\"" + PREP + "\":{\"arena_radius\":15,\"ururu_damage\":1,\"urahara_damage\":1}}").getAsJsonObject();
        var restore = QuestRegistry.prepare(helper.getLevel().getServer());
        Path root = Path.of("qa-campaign-sites", UUID.randomUUID().toString());
        Files.createDirectories(root);
        StoryQuestDefaults.writeIfMissing(root);
        Files.writeString(root.resolve("campaign_sites.json"), config.toString());
        QuestRegistry.installServer(QuestRegistry.prepare(root));
        return () -> QuestRegistry.installServer(restore);
    }
}
