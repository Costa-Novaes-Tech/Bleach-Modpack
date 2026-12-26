package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.*;
import com.bleachmod.entity.CampaignTrainingActor;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.events.QuestNavigationEvents;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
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

@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class CampaignMissionGameTests {
    private static final String BAIT = "shinigami_substitute:6";
    private static final String MENOS = "shinigami_substitute:7";

    @GameTest(template = "campaign_arena")
    public static void quincyBaitStartsExplicitlyAndTracksRemainingRealHollows(GameTestHelper helper) {
        var player = player(helper, "shinigami_substitute:5");
        var quests = data(player).getPlayerQuestData();
        var uryu = npc(helper, ModEntities.NPC_URYUU.get(), "karakura_isca", 1);
        var wrong = npc(helper, ModEntities.NPC_URYUU.get(), "karakura_menos", 2);
        var copy = npc(helper, ModEntities.NPC_URYUU.get(), "karakura_isca", 3);
        floor(helper);
        player.setPos(uryu.position());
        Quest quest = QuestRegistry.getQuest(BAIT);
        try {
            QuestService.startQuest(player, BAIT, wrong);
            helper.assertTrue(!quests.isAccepted(BAIT), "The wrong Uryu context accepted the bait");
            QuestService.startQuest(player, BAIT, uryu);
            var progress = quests.getProgress(BAIT);
            helper.assertTrue(progress != null && !progress.isEncounterStarted() && wave(helper, player).isEmpty()
                    && uryu.getUUID().equals(quests.getWaypoint(BAIT).entityId()), "Acceptance spawned the wave or targeted another NPC");
            CampaignMission.begin(player, quest, copy.getId());
            CampaignMission.begin(player, quest, -1);
            helper.assertTrue(!progress.isEncounterStarted() && !StoryQuestService.visibleObjective(quest, progress, 1), "Another UUID or the panel started the wave");
            CampaignMission.begin(player, quest, uryu.getId());
            var firstWave = wave(helper, player);
            helper.assertTrue(firstWave.size() == 3 && StoryQuestService.visibleObjective(quest, progress, 1)
                    && firstWave.stream().anyMatch(actor -> actor.getUUID().equals(quests.getWaypoint(BAIT).entityId())), "Wave did not activate the real targets");
            var first = firstWave.get(0);
            first.hurt(helper.getLevel().damageSources().playerAttack(player), 10000);
            QuestNavigationEvents.refresh(player);
            helper.assertTrue(progress.getObjectiveProgress(1) == 1 && !first.getUUID().equals(quests.getWaypoint(BAIT).entityId()),
                    "The compass did not move to a remaining Hollow");
            firstWave.get(1).discard();
            CampaignMission.recoverCombat(player, quest, progress);
            helper.assertTrue(!progress.isEncounterStarted() && progress.getObjectiveProgress(1) == 0
                    && uryu.getUUID().equals(quests.getWaypoint(BAIT).entityId()), "Losing an actor did not reset the wave at Uryu");
            CampaignMission.begin(player, quest, uryu.getId());
            var retry = wave(helper, player);
            helper.assertTrue(retry.size() == 3, "Retry did not restore the full wave");
            for (var actor : retry) actor.hurt(helper.getLevel().damageSources().playerAttack(player), 10000);
            helper.assertTrue(quests.isCompleted(BAIT) && quests.getWaypoint(BAIT) == null
                    && QuestAvailabilityChecker.isVisible(data(player), QuestRegistry.getQuest(MENOS))
                    && !quests.isAccepted(MENOS), "Wave victory did not unlock Menos separately");
            helper.assertTrue(StoryQuestService.pendingReason(QuestRegistry.getQuest(MENOS)) == null, "The registered Menos is still reported as a missing boss");
            // The pending mechanism is proven with a catalog copy whose Menos is replaced by an unregistered id.
            try (var unregistered = UnregisteredBossFixture.install("MAIN-SUB-06B")) {
                helper.assertTrue(StoryQuestService.pendingReason(QuestRegistry.getQuest(MENOS)) != null, "Unregistered Menos actor was bypassed");
                QuestService.startQuest(player, MENOS, wrong);
                var pending = quests.getProgress(MENOS);
                CampaignMission.begin(player, QuestRegistry.getQuest(MENOS), -1);
                helper.assertTrue(pending != null && pending.getStatus() == QuestStatus.ACCEPTED && !pending.isEncounterStarted()
                        && pending.getEncounterActor() == null && !quests.isCompleted(MENOS)
                        && !QuestAvailabilityChecker.isVisible(data(player), QuestRegistry.getQuest("shinigami_substitute:8")),
                        "Unregistered Menos spawned, completed or unlocked the next mission");
            }
        } finally { StoryQuestService.cleanup(player, BAIT); uryu.discard(); wrong.discard(); copy.discard(); }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void prisonAndExecutionUseSeparateContextUuids(GameTestHelper helper) throws Exception {
        String prison = "shinigami_soul_society:11";
        String execution = "shinigami_soul_society:17";
        try (var fixture = fixture(helper, new JsonObject(), prison, execution)) {
            var player = player(helper, "shinigami_substitute:10", "shinigami_soul_society:10", "shinigami_soul_society:16");
            var quests = data(player).getPlayerQuestData();
            var contact = npc(helper, ModEntities.NPC_RUKIA.get(), "ss_prisao", 1);
            var rescue = npc(helper, ModEntities.NPC_RUKIA.get(), "ss_execucao_rukia", 2);
            player.setPos(contact.position());
            try {
                QuestService.startQuest(player, prison);
                helper.assertTrue(!StoryQuestService.interact(player, contact) && !quests.getProgress(prison).isEncounterStarted(),
                        "Accepting or talking skipped the panel start");
                CampaignMission.begin(player, QuestRegistry.getQuest(prison), -1);
                helper.assertTrue(!StoryQuestService.interact(player, rescue) && contact.getUUID().equals(quests.getWaypoint(prison).entityId()),
                        "Execution Rukia substituted the prison contact");
                helper.assertTrue(StoryQuestService.interact(player, contact) && quests.isCompleted(prison), "Prison contact did not conclude");
                QuestService.startQuest(player, execution);
                CampaignMission.begin(player, QuestRegistry.getQuest(execution), -1);
                helper.assertTrue(!StoryQuestService.interact(player, contact) && rescue.getUUID().equals(quests.getWaypoint(execution).entityId()),
                        "Prison Rukia substituted the rescue");
                helper.assertTrue(StoryQuestService.interact(player, rescue) && quests.isCompleted(execution)
                        && contact.isAlive() && rescue.isAlive(), "Rescue did not conclude or modified shared NPCs");
            } finally { contact.discard(); rescue.discard(); }
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void authoredTrailsRequireOrderedPointsAndRealFinalUse(GameTestHelper helper) throws Exception {
        String gallery = CampaignMission.Activity.GALLERIES.key();
        String circuit = CampaignMission.Activity.RESCUE_DRILL.key();
        var first = helper.absolutePos(new BlockPos(5, 3, 1));
        var second = helper.absolutePos(new BlockPos(9, 3, 1));
        var target = helper.absolutePos(new BlockPos(10, 2, 1));
        var config = JsonParser.parseString("{\"" + gallery + "\":{\"points\":[" + coordinates(first, 1) + "," + coordinates(second, 1) + "]},"
                + "\"" + circuit + "\":{\"points\":[" + coordinates(first, 1) + "," + coordinates(second, 1) + "],"
                + "\"finish_block\":" + coordinates(target, 0) + ",\"time_ticks\":5}} ").getAsJsonObject();
        try (var fixture = fixture(helper, config, gallery, circuit)) {
            var player = player(helper, "shinigami_substitute:10", "shinigami_soul_society:4", "shinigami_soul_society:5",
                    "shinigami_soul_society:6", "shinigami_soul_society:12");
            var quests = data(player).getPlayerQuestData();
            var hanataro = npc(helper, ModEntities.NPC_HANATARO.get(), "ss_galerias", 1);
            var yoruichi = npc(helper, ModEntities.questNpcs().get("yoruichi").get(), "ss_treino", 2);
            helper.getLevel().setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
            try {
                player.setPos(hanataro.position());
                QuestService.startQuest(player, gallery, hanataro);
                CampaignMission.begin(player, QuestRegistry.getQuest(gallery), hanataro.getId());
                helper.assertTrue(first.equals(quests.getWaypoint(gallery).pos()), "Compass did not point to first gallery checkpoint");
                at(player, second); CampaignActivities.tick(player);
                helper.assertTrue(!quests.isCompleted(gallery), "Skipping a checkpoint completed the galleries");
                at(player, first); CampaignActivities.tick(player);
                helper.assertTrue(second.equals(quests.getWaypoint(gallery).pos()), "Compass did not move to next checkpoint");
                at(player, second); CampaignActivities.tick(player);
                helper.assertTrue(quests.isCompleted(gallery), "Walking the gallery route did not complete it");

                player.setPos(yoruichi.position());
                QuestService.startQuest(player, circuit, yoruichi);
                CampaignMission.begin(player, QuestRegistry.getQuest(circuit), yoruichi.getId());
                for (int i = 0; i < 6; i++) CampaignActivities.tick(player);
                helper.assertTrue(quests.isAccepted(circuit) && !quests.getProgress(circuit).isEncounterStarted(), "Circuit did not time out into a retry");
                CampaignMission.begin(player, QuestRegistry.getQuest(circuit), yoruichi.getId());
                at(player, second); CampaignActivities.useBlock(player, target);
                helper.assertTrue(!quests.isCompleted(circuit), "Circuit accepted an early target click");
                at(player, first); CampaignActivities.tick(player);
                at(player, second); CampaignActivities.tick(player);
                helper.assertTrue(!quests.isCompleted(circuit) && target.equals(quests.getWaypoint(circuit).pos()), "Circuit skipped the final action");
                CampaignActivities.useBlock(player, target);
                helper.assertTrue(quests.isCompleted(circuit), "Ordered circuit and target click did not count");
            } finally { CampaignActivities.interrupt(player); hanataro.discard(); yoruichi.discard(); }
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void sphereRequiresAdjustmentAndExplicitSafeLaunch(GameTestHelper helper) throws Exception {
        String key = CampaignMission.Activity.CANNON.key();
        var arrival = helper.absolutePos(new BlockPos(12, 3, 1));
        var config = JsonParser.parseString("{\"" + key + "\":{\"arena_radius\":5,\"arrival\":" + coordinates(arrival, 0)
                + ",\"sphere\":{\"low\":20,\"high\":40,\"step\":10,\"hold_ticks\":5,\"drift_ticks\":2}}}").getAsJsonObject();
        try (var fixture = fixture(helper, config, key)) {
            var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "CannonQA")) {
                // Forge's fake connection deliberately drops teleport packets. Model only the local landing in this fixture.
                @Override public void teleportTo(ServerLevel level, double x, double y, double z, float yaw, float pitch) {
                    if (level != serverLevel()) throw new AssertionError("Unexpected dimension in cannon fixture");
                    moveTo(x, y, z, yaw, pitch);
                }
            };
            data(player).initializeShinigami();
            var quests = data(player).getPlayerQuestData();
            quests.completeQuest("shinigami_substitute:10");
            quests.completeQuest("shinigami_soul_society:2");
            var kukaku = npc(helper, ModEntities.NPC_KUKAKU.get(), "ss_canhao", 1);
            var other = npc(helper, ModEntities.NPC_KUKAKU.get(), "ss_canhao", 2);
            helper.getLevel().setBlockAndUpdate(arrival.below(), Blocks.STONE.defaultBlockState());
            player.setPos(kukaku.position());
            Quest quest = QuestRegistry.getQuest(key);
            try {
                QuestService.startQuest(player, key, kukaku);
                var progress = quests.getProgress(key);
                CampaignMission.begin(player, quest, kukaku.getId());
                helper.assertTrue(CannonSphere.isSphere(player.getMainHandItem()), "Kūkaku did not hand the orb over");
                for (int i = 0; i < 8; i++) CampaignActivities.tick(player);
                helper.assertTrue(progress.getObjectiveProgress(0) == 0 && progress.getSphereGauge().value() == 0, "Waiting passed the exercise");
                // The other Kūkaku stays next to the player while the bound one is away: holding the orb there does nothing.
                var home = kukaku.position();
                kukaku.setPos(home.x + 10, home.y, home.z);
                CannonSphereGameTests.use(player, 30);
                helper.assertTrue(progress.getSphereGauge().value() == 0 && CannonSphere.reading(player).force() == 0
                        && progress.getObjectiveProgress(0) == 0, "The wrong Kūkaku UUID counted the practice");
                CannonSphereGameTests.release(player, 1);
                kukaku.setPos(home.x, home.y, home.z);
                CannonSphereGameTests.use(player, 20);
                helper.assertTrue(progress.getObjectiveProgress(0) == 1 && !progress.isEncounterStarted()
                        && !quests.isCompleted(key) && !player.blockPosition().equals(arrival), "Sphere stability skipped the deliberate launch");
                CannonSphereGameTests.release(player, 40);
                helper.assertTrue(!quests.isCompleted(key) && !player.blockPosition().equals(arrival), "The stable sphere fired by itself");
                helper.getLevel().setBlockAndUpdate(arrival, Blocks.STONE.defaultBlockState());
                CampaignMission.begin(player, quest, kukaku.getId());
                helper.assertTrue(!quests.isCompleted(key) && !player.blockPosition().equals(arrival) && progress.getObjectiveProgress(0) == 1,
                        "Obstructed launch moved the player or lost the sphere checkpoint");
                helper.getLevel().setBlockAndUpdate(arrival, Blocks.AIR.defaultBlockState());
                CampaignMission.begin(player, quest, kukaku.getId());
                helper.assertTrue(quests.isCompleted(key) && player.blockPosition().equals(arrival), "Explicit launch did not reach the authored arrival");
            } finally { CampaignActivities.interrupt(player); kukaku.discard(); other.discard(); }
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void stageMigrationKeepsFullWaveCompletionsAndConfiguredMapsAreValidated(GameTestHelper helper) throws Exception {
        Path root = Path.of("qa-campaign-sites", UUID.randomUUID().toString());
        Files.createDirectories(root);
        StoryQuestDefaults.writeIfMissing(root);
        var path = root.resolve("quests/shinigami_substitute/06.json");
        var old = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        old.remove("version"); old.getAsJsonArray("objectives").remove(0);
        Files.writeString(path, old.toString());
        var original = QuestParser.parseQuest(old, "shinigami_substitute");
        var progress = new QuestProgress(BAIT);
        progress.initializeRequirements(original);
        progress.setStatus(QuestStatus.SUCCESS);
        var prepared = QuestRegistry.prepare(root);
        helper.assertTrue(progress.bindDefinition(prepared.quests().get(BAIT)) && progress.getObjectiveProgress(1) == 3
                && Files.readString(path.resolveSibling("06.json.pre-stages.bak")).equals(old.toString()), "Wave migration lost historic victory or backup");
        var gallery = CampaignMission.Activity.GALLERIES.key();
        helper.assertTrue(!prepared.quests().get(gallery).getStory().pendingContent().isBlank(), "Unconfigured galleries appeared ready");
        Files.writeString(root.resolve("campaign_sites.json"), "{\"" + gallery + "\":{\"points\":[[0,64,0,2],[1,64,0,2]]}}");
        try { QuestRegistry.prepare(root); throw new AssertionError("Overlapping route markers were accepted"); }
        catch (IOException expected) { helper.assertTrue(expected.getMessage().contains("overlap"), "Unexpected config validation error"); }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void ururuUsesTheInitialLifeFloorAndUraharaNeedsAnOwnedHit(GameTestHelper helper) throws Exception {
        String key = CampaignMission.Activity.PREPARATION.key();
        var config = JsonParser.parseString("{\"" + key + "\":{\"arena_radius\":15,\"ururu_damage\":1,\"urahara_damage\":1}}").getAsJsonObject();
        try (var fixture = fixture(helper, config)) {
            var player = player(helper, "shinigami_substitute:8");
            var quests = data(player).getPlayerQuestData();
            var service = npc(helper, ModEntities.NPC_URAHARA.get(), "karakura_campo", 1);
            floor(helper);
            player.setPos(service.position());
            Quest quest = QuestRegistry.getQuest(key);
            try {
                QuestService.startQuest(player, key, service);
                var progress = quests.getProgress(key);
                float initial = player.getMaxHealth();
                player.setHealth(initial * .30F);
                CampaignMission.begin(player, quest, service.getId());
                helper.assertTrue(!progress.isEncounterStarted(), "Pursuit started at the Health threshold");
                player.setHealth(initial);
                CampaignMission.begin(player, quest, service.getId());
                var first = trainingActor(helper, quests, key);
                helper.assertTrue(first != null && first.isUruru(), "A distinct Ururu actor did not spawn");
                player.setHealth(initial * .30F);
                CampaignActivities.tick(player);
                helper.assertTrue(first.isRemoved() && !progress.isEncounterStarted() && progress.getObjectiveProgress(0) == 0,
                        "Crossing the Health threshold did not stop the attempt");
                player.setHealth(initial);
                CampaignMission.begin(player, quest, service.getId());
                var second = trainingActor(helper, quests, key);
                helper.assertTrue(second != null && !first.getUUID().equals(second.getUUID()), "Retry reused Ururu");
                player.setPos(second.getX(), second.getY(), second.getZ() + 2);
                for (int i = 0; i < 1199; i++) CampaignActivities.tick(player);
                helper.assertTrue(progress.getObjectiveProgress(0) == 0 && progress.isEncounterStarted(), "Pursuit credited before 60 seconds");
                CampaignActivities.tick(player);
                helper.assertTrue(progress.getObjectiveProgress(0) == 1 && !progress.isEncounterStarted() && second.isRemoved(), "Pursuit did not advance to the duel checkpoint");
                player.setPos(service.position());
                CampaignMission.begin(player, quest, service.getId());
                var duel = trainingActor(helper, quests, key);
                helper.assertTrue(duel != null && !duel.isUruru(), "The separate Urahara duel actor did not spawn");
                duel.discard(); CampaignActivities.tick(player);
                helper.assertTrue(progress.getObjectiveProgress(0) == 1 && !progress.isEncounterStarted(), "Losing the duel erased Ururu's stage");
                CampaignMission.begin(player, quest, service.getId());
                duel = trainingActor(helper, quests, key);
                helper.assertTrue(duel != null, "Urahara retry did not spawn");
                duel.hurt(helper.getLevel().damageSources().playerAttack(player(helper)), 2);
                helper.assertTrue(!quests.isCompleted(key), "Another player's hit counted for the duel");
                duel.enterOpeningForTest(); // A hit only counts in Urahara's opening or from outside his guard cone.
                duel.hurt(helper.getLevel().damageSources().playerAttack(player), 2);
                helper.assertTrue(quests.isCompleted(key) && service.isAlive(), "One valid hit did not conclude the duel");
            } finally { CampaignActivities.interrupt(player); service.discard(); }
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void expeditionCannotStartInAWorldWithoutTheSoulSociety(GameTestHelper helper) throws Exception {
        String key = CampaignMission.Activity.EXPEDITION.key();
        var config = JsonParser.parseString("{\"" + key + "\":{\"points\":[[10,64,10,1],[20,64,20,1]],"
                + "\"arrival\":[30,64,30],\"return_gate\":[31,64,30],\"return_arrival\":[0,64,0]}}").getAsJsonObject();
        try (var fixture = fixture(helper, config)) {
            var player = player(helper, "shinigami_substitute:8", "shinigami_substitute:9");
            var quests = data(player).getPlayerQuestData();
            var service = npc(helper, ModEntities.NPC_URAHARA.get(), "karakura_passagem", 1);
            player.setPos(service.position());
            try {
                QuestService.startQuest(player, key, service);
                CampaignMission.begin(player, QuestRegistry.getQuest(key), service.getId());
                helper.assertTrue(quests.isAccepted(key) && !quests.getProgress(key).isEncounterStarted()
                        && player.position().equals(service.position()), "Invalid expedition moved the player or awarded progress");
            } finally { CampaignActivities.interrupt(player); service.discard(); }
        }
        helper.succeed();
    }

    private static List<HollowEntity> wave(GameTestHelper helper, FakePlayer player) {
        var wave = new ArrayList<HollowEntity>();
        for (var entity : helper.getLevel().getAllEntities()) {
            var tag = entity.getPersistentData();
            if (entity instanceof HollowEntity hollow && hollow.isAlive() && BAIT.equals(tag.getString(Reference.TAG_QUEST_KEY))
                    && tag.hasUUID(Reference.TAG_QUEST_OWNER) && player.getUUID().equals(tag.getUUID(Reference.TAG_QUEST_OWNER))) wave.add(hollow);
        }
        return wave;
    }

    private static CampaignTrainingActor trainingActor(GameTestHelper helper, PlayerQuestData quests, String key) {
        var waypoint = quests.getWaypoint(key);
        return waypoint != null && helper.getLevel().getEntity(waypoint.entityId()) instanceof CampaignTrainingActor actor ? actor : null;
    }

    static FakePlayer player(GameTestHelper helper, String... completed) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "CampaignQA"));
        var data = data(player);
        data.initializeShinigami();
        for (String key : completed) data.getPlayerQuestData().completeQuest(key);
        return player;
    }

    static PlayerData data(FakePlayer player) {
        return PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
    }

    static QuestNpcEntity npc(GameTestHelper helper, EntityType<QuestNpcEntity> type, String context, int x) {
        var npc = type.create(helper.getLevel());
        var pos = helper.absolutePos(new BlockPos(x, 3, 1));
        npc.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        npc.setQuestContext(context);
        helper.getLevel().addFreshEntity(npc);
        return npc;
    }

    private static void floor(GameTestHelper helper) {
        for (int x = -3; x <= 12; x++) for (int z = -3; z <= 5; z++) helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
    }

    static String coordinates(BlockPos pos, int radius) {
        return "[" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + (radius == 0 ? "" : "," + radius) + "]";
    }

    private static void at(FakePlayer player, BlockPos pos) { player.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5); }

    static AutoCloseable fixture(GameTestHelper helper, JsonObject config, String... localQuests) throws IOException {
        var restore = QuestRegistry.prepare(helper.getLevel().getServer());
        Path root = Path.of("qa-campaign-sites", UUID.randomUUID().toString());
        Files.createDirectories(root);
        StoryQuestDefaults.writeIfMissing(root);
        Files.writeString(root.resolve("campaign_sites.json"), config.toString());
        // Default GameTests have a flat Overworld only. Keep the mechanics and UUID checks, and author these fixtures there.
        for (String key : localQuests) {
            var parts = key.split(":");
            var path = root.resolve("quests").resolve(parts[0]).resolve(String.format("%02d.json", Integer.parseInt(parts[1])));
            var json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            json.getAsJsonObject("story").addProperty("dimension", helper.getLevel().dimension().location().toString());
            Files.writeString(path, json.toString());
        }
        QuestRegistry.installServer(QuestRegistry.prepare(root));
        return () -> QuestRegistry.installServer(restore);
    }
}
