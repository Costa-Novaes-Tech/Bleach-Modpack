package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.quest.*;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.events.QuestEvents;
import com.bleachmod.server.events.QuestNavigationEvents;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class KonSchoolQuestGameTests {
    private static final String KEY = KonSchoolQuest.KEY;
    private static final String GRAND_FISHER = "shinigami_substitute:5";

    @GameTest(template = "campaign_arena")
    public static void shopOfferRoutesToKonAndPanelStartsTheOwnedHollow(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "SchoolQA"));
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        data.initializeShinigami();
        var quests = data.getPlayerQuestData();
        Quest quest = QuestRegistry.getQuest(KEY);
        helper.assertTrue(!QuestAvailabilityChecker.isVisible(data, quest), "School opened before Chad");
        quests.completeQuest(RukiaOpeningQuest.CHAD_KEY);

        var shop = npc(helper, ModEntities.NPC_URAHARA.get(), KonSchoolQuest.SHOP, -56);
        var wrongShop = npc(helper, ModEntities.NPC_URAHARA.get(), "", -55);
        var wrongKon = npc(helper, ModEntities.NPC_KON.get(), KonSchoolQuest.SHOP, -54);
        var wrongType = npc(helper, ModEntities.NPC_RUKIA.get(), KonSchoolQuest.SCHOOL, 0);
        var school = npc(helper, ModEntities.NPC_KON.get(), KonSchoolQuest.SCHOOL, 1);
        for (int x = 4; x <= 11; x++) for (int z = -2; z <= 4; z++)
            helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);

        try {
            player.setPos(shop.position());
            QuestService.startQuest(player, KEY, wrongShop);
            QuestService.startQuest(player, KEY, wrongKon);
            helper.assertTrue(!quests.isAccepted(KEY), "Wrong context or NPC type offered the quest");
            QuestService.startQuest(player, KEY, shop);
            var progress = quests.getProgress(KEY);
            helper.assertTrue(progress != null && shop.getUUID().equals(progress.getQuestGiverUuid())
                    && school.getUUID().equals(quests.getWaypoint(KEY).entityId()), "Shop and school were not bound separately");
            helper.assertTrue(!StoryQuestService.visibleObjective(quest, progress, 1), "Combat objective leaked before the panel start");
            StoryQuestService.begin(player, KEY);
            helper.assertTrue(!progress.isEncounterStarted() && progress.getObjectiveProgress(0) == 0, "Panel started combat at the shop");

            player.setPos(school.position());
            StoryQuestService.interact(player, school);
            helper.assertTrue(!progress.isEncounterStarted(), "Kon started combat by interaction");
            StoryQuestService.begin(player, KEY);
            var first = (HollowEntity) helper.getLevel().getEntity(progress.getEncounterActor());
            helper.assertTrue(first != null && progress.getObjectiveProgress(0) == 1
                    && StoryQuestService.visibleObjective(quest, progress, 1), "Local panel start did not advance to the real Hollow");
            StoryQuestService.begin(player, KEY);
            helper.assertTrue(first.getUUID().equals(progress.getEncounterActor()), "Repeated start changed the active encounter");
            first.setPos(first.getX() + 1, first.getY(), first.getZ());
            QuestNavigationEvents.refresh(player);
            helper.assertTrue(first.getUUID().equals(quests.getWaypoint(KEY).entityId())
                    && first.blockPosition().equals(quests.getWaypoint(KEY).pos())
                    && school.getUUID().equals(progress.getStoryTargetUuid()), "Compass did not follow the Hollow separately from Kon");

            var randomHollow = ModEntities.HOLLOW.get().create(helper.getLevel());
            QuestEvents.onEntityKill(new LivingDeathEvent(randomHollow, helper.getLevel().damageSources().playerAttack(player)));
            helper.assertTrue(progress.getObjectiveProgress(1) == 0, "A wild Hollow counted for the encounter");
            UUID oldAttempt = progress.getAttemptId();
            first.discard();
            KonSchoolQuest.recoverMissingEncounter(player);
            helper.assertTrue(quests.isAccepted(KEY) && !progress.isEncounterStarted() && !oldAttempt.equals(progress.getAttemptId())
                    && school.getUUID().equals(quests.getWaypoint(KEY).entityId()), "Missing Hollow did not reset the encounter at the school");
            StoryQuestService.begin(player, KEY);
            var second = helper.getLevel().getEntity(progress.getEncounterActor());
            QuestEvents.onEntityKill(new LivingDeathEvent(player, helper.getLevel().damageSources().generic()));
            helper.assertTrue(second != null && second.isRemoved() && quests.isAccepted(KEY) && progress.getObjectiveProgress(0) == 0,
                    "Death did not preserve acceptance and reset the fight");

            StoryQuestService.begin(player, KEY);
            var third = (HollowEntity) helper.getLevel().getEntity(progress.getEncounterActor());
            helper.assertTrue(third != null, "School retry did not spawn a new Hollow");
            third.hurt(helper.getLevel().damageSources().playerAttack(player), 10000);
            helper.assertTrue(quests.isCompleted(KEY) && quests.getWaypoint(KEY) == null
                    && QuestAvailabilityChecker.isVisible(data, QuestRegistry.getQuest(GRAND_FISHER))
                    && !quests.isAccepted(GRAND_FISHER), "Victory did not conclude and unlock Grand Fisher");
        } finally {
            StoryQuestService.cleanup(player, KEY);
            var index = QuestNpcLocations.get(helper.getLevel().getServer());
            for (var npc : java.util.List.of(shop, wrongShop, wrongKon, wrongType, school)) {
                npc.discard();
                index.remove(npc.getUUID(), helper.getLevel().dimension().location());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void schoolLegacyMigrationRestartsCombatAndPreservesSuccess(GameTestHelper helper) throws Exception {
        var legacy = StoryQuestDefaults.bundled().getAsJsonArray("quests").get(3).getAsJsonObject();
        legacy.remove("version");
        legacy.getAsJsonArray("objectives").remove(0);
        var root = Path.of("qa-kon-migration", UUID.randomUUID().toString());
        var path = root.resolve("quests/shinigami_substitute/04.json");
        Files.createDirectories(path.getParent());
        Files.writeString(path, legacy.toString());
        StoryQuestDefaults.writeIfMissing(root);
        helper.assertTrue(Files.readString(path.resolveSibling("04.json.pre-stages.bak")).equals(legacy.toString())
                && JsonParser.parseString(Files.readString(path)).getAsJsonObject().get("version").getAsInt() == 2,
                "Legacy school file was not backed up and upgraded");

        var previous = QuestParser.parseQuest(legacy, "shinigami_substitute");
        var current = QuestRegistry.getQuest(KEY);
        var progress = new QuestProgress(KEY);
        progress.initializeRequirements(previous);
        progress.setStatus(QuestStatus.ACCEPTED);
        progress.setEncounterStarted(true);
        UUID oldAttempt = progress.getAttemptId();
        helper.assertTrue(progress.bindDefinition(current) && !progress.isEncounterStarted()
                && progress.getObjectiveProgress(0) == 0 && !oldAttempt.equals(progress.getAttemptId()), "Old battle was not reset");
        var completed = new QuestProgress(KEY);
        completed.initializeRequirements(previous);
        completed.setStatus(QuestStatus.SUCCESS);
        helper.assertTrue(completed.bindDefinition(current) && completed.allObjectivesComplete(current), "Old victory was lost");

        legacy.getAsJsonArray("objectives").get(0).getAsJsonObject().addProperty("count", 2);
        Files.writeString(path, legacy.toString());
        StoryQuestDefaults.writeIfMissing(root);
        helper.assertTrue(Files.readString(path).equals(legacy.toString()), "Custom quest file was overwritten");
        helper.succeed();
    }

    private static QuestNpcEntity npc(GameTestHelper helper, EntityType<QuestNpcEntity> type, String context, int x) {
        var pos = helper.absolutePos(new BlockPos(x, 3, 1));
        var level = helper.getLevel();
        level.getChunkAt(pos);
        var npc = type.create(level);
        npc.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        npc.setQuestContext(context);
        level.addFreshEntity(npc);
        return npc;
    }
}
