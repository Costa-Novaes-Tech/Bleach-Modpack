package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.AttributeData;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.*;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.phys.Vec3;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/**
 * P0 Rukia and Save Persistence Audit GameTests.
 *
 * NOTA DE ESCOPO:
 * Esta suíte exercita os fluxos de serialização NBT, idempotência de recompensas,
 * integridade de checkpoints em morte/clone, detecção física de ItemEntity no chão,
 * recuperação de boss ausente sem softlock, persistência em reinício real via disco
 * e isolamento de progresso/recompensas em modo cooperativo no servidor Forge.
 *
 * Distinções de escopo declaradas:
 * - Testes de "sessão restaurada" e "reinício via disco" simulam e exercitam a serialização
 *   e desserialização completa de capability (NBT) e inventário vanilla em nível de servidor.
 * - Duas conexões TCP concorrentes de clientes remotos reais exigem infraestrutura dedicada
 *   multi-cliente fora do escopo headless deste executor.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class P0RukiaPersistenceGameTests {

    /**
     * Starter Asauchi drops live 10 minutes and later GameTest batches reuse these coordinates. A finished test removes
     * the drops inside the same 6-block area it inspects, so a later test's "nothing on the ground yet" check stays meaningful.
     */
    private static void discardLooseAsauchi(GameTestHelper helper) {
        var center = net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 3, 1)));
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(center, center).inflate(7),
                e -> e.getItem().is(ModItems.ASAUCHI.get())).forEach(ItemEntity::discard);
    }

    private static FakePlayer createShinigamiPlayer(GameTestHelper helper, String name) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        data.initializeShinigami();
        return player;
    }

    private static QuestNpcEntity spawnRukia(GameTestHelper helper, BlockPos relPos, String context) {
        var npc = ModEntities.NPC_RUKIA.get().create(helper.getLevel());
        if (npc == null) throw new IllegalStateException("Failed to create Rukia NPC");
        var pos = helper.absolutePos(relPos);
        npc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        npc.setQuestContext(context);
        helper.getLevel().addFreshEntity(npc);
        return npc;
    }

    private static void setupEncounterGround(GameTestHelper helper) {
        for (int x = 4; x <= 10; x++) {
            for (int z = -2; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
            }
        }
    }

    @GameTest(template = "empty")
    public static void saveAndLoadPreservesAllRukiaStagesAndAttemptId(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_Stages");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
        helper.assertTrue(q != null, "Missing MAIN-SUB-01 quest definition");

        // 1. Accept Quest (Stage 0)
        var p0 = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(RukiaOpeningQuest.stage(p0) == 0, "Initial stage must be 0");
        UUID originalAttempt = p0.getAttemptId();

        // Roundtrip Save/Load at Stage 0
        CompoundTag tag0 = data.save();
        PlayerData loaded0 = new PlayerData();
        loaded0.load(tag0);
        var p0Loaded = loaded0.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(p0Loaded != null && RukiaOpeningQuest.stage(p0Loaded) == 0, "Loaded stage must be 0");
        helper.assertTrue(originalAttempt.equals(p0Loaded.getAttemptId()), "AttemptId must survive load at stage 0");
        helper.assertTrue(!p0Loaded.isStarterAsauchiGranted(), "Starter Asauchi must not be granted yet");

        // 2. Begin Encounter (Stage 1)
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(RukiaOpeningQuest.stage(p0) == 1, "After dialogue stage must be 1");
        helper.assertTrue(p0.isEncounterStarted(), "Encounter must be marked started");
        UUID stage1Attempt = p0.getAttemptId();

        // Roundtrip Save/Load at Stage 1
        CompoundTag tag1 = data.save();
        PlayerData loaded1 = new PlayerData();
        loaded1.load(tag1);
        var p1Loaded = loaded1.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(RukiaOpeningQuest.stage(p1Loaded) == 1, "Loaded stage must be 1");
        helper.assertTrue(stage1Attempt.equals(p1Loaded.getAttemptId()), "AttemptId must match at stage 1");
        helper.assertTrue(rukia.getUUID().equals(p1Loaded.getStoryTargetUuid()), "StoryTargetUuid must match Rukia");

        // 3. Complete Boss Kill (Stage 2)
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);
        helper.assertTrue(RukiaOpeningQuest.stage(p0) == 2, "After boss defeat stage must be 2");

        // Roundtrip Save/Load at Stage 2
        CompoundTag tag2 = data.save();
        PlayerData loaded2 = new PlayerData();
        loaded2.load(tag2);
        var p2Loaded = loaded2.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(RukiaOpeningQuest.stage(p2Loaded) == 2, "Loaded stage must be 2");
        helper.assertTrue(!p2Loaded.isStarterAsauchiGranted(), "Asauchi not yet granted before final return");

        // 4. Final Dialogue (Completion & Asauchi Delivery)
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(data.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Quest must be completed");
        helper.assertTrue(!p0.isStarterAsauchiGranted(), "Dialogue alone must not grant the Asauchi");
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(p0.isStarterAsauchiGranted(), "Starter Asauchi flag must be true");

        // Roundtrip Save/Load at Completion
        CompoundTag tagCompleted = data.save();
        PlayerData loadedCompleted = new PlayerData();
        loadedCompleted.load(tagCompleted);
        var pCompLoaded = loadedCompleted.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(loadedCompleted.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Completed status must survive load");
        helper.assertTrue(pCompLoaded.isStarterAsauchiGranted(), "Asauchi granted flag must survive load");

        StoryQuestService.cleanup(player, RukiaOpeningQuest.KEY);
        rukia.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void simulatedSessionRestorationMaintainsSingleAsauchiClaim(GameTestHelper helper) {
        var player = createShinigamiPlayer(helper, "P0_SimulatedSession");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
        data.getPlayerQuestData().acceptQuest(RukiaOpeningQuest.KEY, q);

        // Advance to stage 2 and talk to complete initial delivery
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);
        RukiaOpeningQuest.dialogue(player, rukia);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);

        helper.assertTrue(p.isStarterAsauchiGranted(), "Must have granted starter sword");
        int countInitial = player.getInventory().countItem(ModItems.ASAUCHI.get());
        helper.assertTrue(countInitial == 1, "Player must hold exactly 1 Asauchi after delivery, got: " + countInitial);

        // Capture both capability state (PlayerData) AND vanilla inventory state
        CompoundTag savedCaps = data.save();
        ListTag savedInventory = new ListTag();
        player.getInventory().save(savedInventory);

        // Create restored player session with identical GameProfile
        var restoredPlayer = new FakePlayer(helper.getLevel(), player.getGameProfile());
        restoredPlayer.setPos(rukia.position());
        restoredPlayer.getInventory().load(savedInventory);
        var restoredData = PlayerCapability.get(restoredPlayer).orElseThrow(() -> new IllegalStateException("Missing capability"));
        restoredData.load(savedCaps);
        ProgressionService.normalize(restoredPlayer, restoredData);

        // Verify restored session state before re-dialogue
        helper.assertTrue(restoredPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 1,
                "Restored player inventory must contain exactly 1 Asauchi");
        var restoredProgress = restoredData.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(restoredProgress.isStarterAsauchiGranted(), "Restored capability retains starterAsauchiGranted flag");

        // Execute dialogue again on restored player
        AABB area = restoredPlayer.getBoundingBox().inflate(6);
        int droppedBefore = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).size();
        RukiaOpeningQuest.dialogue(restoredPlayer, rukia);
        QuestService.claimReward(restoredPlayer, RukiaOpeningQuest.KEY, -1);
        int droppedAfter = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).size();

        // Exact delta assertions: zero new items in inventory and zero new dropped items
        int countAfterSecond = restoredPlayer.getInventory().countItem(ModItems.ASAUCHI.get());
        helper.assertTrue(countAfterSecond == countInitial, "Inventory Asauchi count delta must be 0 (no duplicate): " + countAfterSecond);
        helper.assertTrue(droppedAfter == droppedBefore, "World dropped Asauchi delta must be 0 (no dropped duplicate): " + (droppedAfter - droppedBefore));

        rukia.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cloneOnDeathPreservesCheckpointsAndPointsWithoutDataLoss(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_DeathOriginal");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        RukiaOpeningQuest.dialogue(player, rukia); // Stage 1 active
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));

        // Add exact 250 SP, purchase one point of Zanjutsu (costs exactly 5 SP)
        data.getResources().addTrainingPoints(250);
        boolean bought = data.getAttributes().purchase(AttributeData.ZANJUTSU, data.getResources());
        helper.assertTrue(bought, "Purchase of Zanjutsu rank 1 must succeed");
        int expectedSp = 245; // 250 - 5
        int expectedZanjutsu = 1;
        double expectedMastery = 15.5;
        data.getCharacter().setZanpakutoMastery(CharacterData.ASAUCHI, "shikai", expectedMastery);

        // Player dies during boss encounter -> onPlayerDeath rollbacks attempt but keeps checkpoint
        RukiaOpeningQuest.onPlayerDeath(player);
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(RukiaOpeningQuest.isRetryPending(p), "Retry must be pending after death");
        helper.assertTrue(RukiaOpeningQuest.stage(p) == 1, "Stage 1 must be preserved on death checkpoint");
        UUID expectedAttempt = p.getAttemptId();
        UUID expectedTarget = p.getStoryTargetUuid();

        // Simulate Clone event: serialize provider data, deserialize into respawned player, execute resetTransientState
        CompoundTag savedNbt = data.save();
        var respawned = createShinigamiPlayer(helper, "P0_DeathRespawned");
        var respawnedData = PlayerCapability.get(respawned).orElseThrow(() -> new IllegalStateException("Missing capability"));
        respawnedData.load(savedNbt);
        respawnedData.resetTransientState();
        respawnedData.getCharacter().setActiveForm("zanpakuto", "sealed");

        // Verify EXACT equality without loose inequalities
        helper.assertTrue(respawnedData.getResources().getTrainingPoints() == expectedSp,
                "SP must be exactly " + expectedSp + " after clone, got: " + respawnedData.getResources().getTrainingPoints());
        helper.assertTrue(respawnedData.getAttributes().points(AttributeData.ZANJUTSU) == expectedZanjutsu,
                "Zanjutsu rank must be exactly " + expectedZanjutsu + " after clone, got: " + respawnedData.getAttributes().points(AttributeData.ZANJUTSU));
        helper.assertTrue(respawnedData.getCharacter().getZanpakutoMastery(CharacterData.ASAUCHI, "shikai") == expectedMastery,
                "Mastery must be exactly " + expectedMastery + " after clone");

        var pCloned = respawnedData.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(expectedAttempt.equals(pCloned.getAttemptId()), "AttemptId must match exactly after clone");
        helper.assertTrue(expectedTarget.equals(pCloned.getStoryTargetUuid()), "StoryTargetUuid must match Rukia after clone");
        helper.assertTrue(RukiaOpeningQuest.isRetryPending(pCloned), "Retry pending must survive clone");
        helper.assertTrue(RukiaOpeningQuest.stage(pCloned) == 1, "Stage 1 checkpoint must survive clone");

        // Omission safety verification: omit attributes tag on load
        CompoundTag omittedTag = data.save();
        omittedTag.remove("attributes");
        PlayerData omittedData = new PlayerData();
        omittedData.load(omittedTag);
        helper.assertTrue(omittedData.getAttributes().points(AttributeData.ZANJUTSU) == 0,
                "Omitted attributes tag must default safely to 0 without throwing");

        StoryQuestService.cleanup(player, RukiaOpeningQuest.KEY);
        rukia.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullInventoryKeepsAsauchiInJournal(GameTestHelper helper) {
        var player = createShinigamiPlayer(helper, "P0_FullInventory");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
        data.getPlayerQuestData().acceptQuest(RukiaOpeningQuest.KEY, q);

        // Fill all 36 main inventory slots with Dirt
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }

        // Advance to stage 2
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);

        AABB area = player.getBoundingBox().inflate(6);
        int before = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area,
                e -> e.getItem().is(ModItems.ASAUCHI.get())).size();
        helper.assertTrue(before == 0, "No Asauchi ItemEntity must exist before dialogue");

        // Dialogue with full inventory: nothing falls, flag stays false
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(data.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Quest must be completed by the dialogue");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area,
                e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(), "No Asauchi ItemEntity may fall with a full inventory");
        helper.assertTrue(!p.isStarterAsauchiGranted(), "Flag must stay false after dialogue");

        // Claim with a full inventory stays pending
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area,
                e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(), "Claim with a full inventory must not drop the sword");
        helper.assertTrue(!p.isStarterAsauchiGranted(), "Claim with a full inventory must stay pending");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "No Asauchi may be delivered while full");

        // Free one slot: claim delivers exactly one Asauchi and marks the flag
        player.getInventory().setItem(0, ItemStack.EMPTY);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(p.isStarterAsauchiGranted(), "Flag must be true after delivery");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Exactly 1 Asauchi must be delivered");

        // Second claim must not duplicate
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Second claim must not duplicate the Asauchi");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area,
                e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(), "No Asauchi ItemEntity at the end");

        rukia.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void quincyFormSurvivesNormalization(GameTestHelper helper) {
        // Lifecycle 1: Form normalization via ProgressionService.normalize
        var quincyPlayer = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "P0_QuincyNorm"));
        var data = PlayerCapability.get(quincyPlayer).orElseThrow(() -> new IllegalStateException("Missing capability"));
        data.initializeQuincy();

        data.getCharacter().setSelectedForm("quincy", "vollstandig");
        data.getCharacter().setActiveForm("quincy", "vollstandig");

        helper.assertTrue("quincy".equals(data.getCharacter().getRace()), "Race must be quincy");
        helper.assertTrue("vollstandig".equals(data.getCharacter().getActiveForm()), "Active form set before normalize");

        // Normalization must preserve Quincy forms; it only clears Zanpakuto forms
        // accidentally carried across a racial transition.
        ProgressionService.normalize(data);

        helper.assertTrue("quincy".equals(data.getCharacter().getActiveFormGroup())
                        && "vollstandig".equals(data.getCharacter().getActiveForm()),
                "Normalization discarded the active Quincy form");
        helper.assertTrue("quincy".equals(data.getCharacter().getSelectedFormGroup())
                        && "vollstandig".equals(data.getCharacter().getSelectedForm()),
                "Normalization discarded the selected Quincy form");

        discardLooseAsauchi(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void testQuincyTransientResetLifecycle(GameTestHelper helper) {
        // Lifecycle 2: Transient state reset via resetTransientState (called on clone, logout, dimension travel)
        var quincyPlayer = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "P0_QuincyTrans"));
        var data = PlayerCapability.get(quincyPlayer).orElseThrow(() -> new IllegalStateException("Missing capability"));
        data.initializeQuincy();

        data.getQuincy().grantVollstandig();
        data.getQuincy().setVollstandigActive(true);
        helper.assertTrue(data.getQuincy().isVollstandigActive(), "Vollstandig active before reset");
        helper.assertTrue(data.getQuincy().hasVollstandig(), "Vollstandig learned before reset");

        // Executing resetTransientState directly
        data.resetTransientState();

        helper.assertTrue(!data.getQuincy().isVollstandigActive(),
                "resetTransientState() desativa a flag transitiva vollstandigActive com sucesso");
        helper.assertTrue(data.getQuincy().hasVollstandig(),
                "resetTransientState() preserva a concessao permanente de Vollstandig");

        discardLooseAsauchi(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void missingBossEncounterRecoversViaRukiaWithoutSoftlock(GameTestHelper helper) {
        // Segundo caso equivalente proposto pela frente: Recuperacao de boss ausente/despawnado
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_MissingBossRecovery");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        // Inicia o encontro (Stage 1 ativo)
        RukiaOpeningQuest.dialogue(player, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(p.isEncounterStarted(), "Encounter started");
        helper.assertTrue(RukiaOpeningQuest.stage(p) == 1, "Must be at stage 1");
        UUID initialAttempt = p.getAttemptId();

        // Discard any spawned boss to simulate missing/despawned boss in the world
        for (var entity : helper.getLevel().getAllEntities()) {
            if (entity instanceof com.bleachmod.entity.HollowBossEntity boss
                    && entity.getPersistentData().hasUUID(Reference.TAG_QUEST_OWNER)
                    && player.getUUID().equals(entity.getPersistentData().getUUID(Reference.TAG_QUEST_OWNER))) {
                boss.discard();
            }
        }

        // Chamada de recoverMissingEncounter detecta a ausencia do boss e reseta a tentativa:
        RukiaOpeningQuest.recoverMissingEncounter(player, rukia);

        helper.assertTrue(RukiaOpeningQuest.isRetryPending(p), "Retry must become pending after missing boss recovery");
        helper.assertTrue(!initialAttempt.equals(p.getAttemptId()), "AttemptId must be renewed to prevent stale credits");
        helper.assertTrue(!p.isEncounterStarted(), "Encounter must be marked unstarted so dialogue can respawn");
        helper.assertTrue(RukiaOpeningQuest.stage(p) == 1, "Stage 1 checkpoint must be preserved");

        // Interagir novamente com Rukia reinicia o boss sem softlock
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(p.isEncounterStarted(), "Boss encounter successfully restarted after recovery");

        StoryQuestService.cleanup(player, RukiaOpeningQuest.KEY);
        rukia.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void realDiskRestartPreservesStateAndPreventsDuplicateAsauchi(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_DiskRestart");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);

        // Advance to stage 2
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);
        data.getResources().addTrainingPoints(150);

        // Estado antes da entrega
        UUID originalUuid = player.getUUID();
        UUID originalAttempt = p.getAttemptId();
        helper.assertTrue(RukiaOpeningQuest.stage(p) == 2, "Stage must be 2 before final delivery");
        helper.assertTrue(!p.isStarterAsauchiGranted(), "Starter Asauchi not granted yet");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "No Asauchi in inventory before delivery");

        // Diálogo final: conclui a missão mas não entrega a espada (M14-05B)
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(data.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Quest completed");
        helper.assertTrue(!p.isStarterAsauchiGranted(), "Dialogue alone must not mark the Asauchi granted");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Dialogue alone must not deliver the Asauchi");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "Asauchi must be pending in the journal after dialogue");

        // Claim explícito: exatamente 1 espada e flag true
        helper.assertTrue(data.getResources().getTrainingPoints() == 150.0f, "Dialogue alone must not pay quest SP");
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        // The journal claim also pays the opening's catalog rewards; that balance is what must survive the restart.
        final float spBeforeRestart = data.getResources().getTrainingPoints();
        helper.assertTrue(p.isStarterAsauchiGranted(), "Starter Asauchi marked granted after claim");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Player holds exactly 1 Asauchi after claim");
        helper.assertTrue(!RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "Nothing pending after claim");

        // Persistência em disco: gravar em arquivo descartável
        File tempFile;
        try {
            tempFile = File.createTempFile("p0_disk_player_", ".dat");
            tempFile.deleteOnExit();
            CompoundTag diskRoot = new CompoundTag();
            diskRoot.putUUID("UUID", originalUuid);
            diskRoot.put("ForgeCaps", data.save());
            ListTag invTag = new ListTag();
            player.getInventory().save(invTag);
            diskRoot.put("Inventory", invTag);
            NbtIo.writeCompressed(diskRoot, tempFile);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write test player data to disk", e);
        }

        // Simula encerramento completo da sessão descartando objetos em memória
        rukia.discard();
        player.discard();

        // Reabertura a partir do arquivo no disco
        helper.assertTrue(tempFile.exists() && tempFile.length() > 0, "Disk file must exist and be non-empty");
        CompoundTag loadedFromDisk;
        try {
            loadedFromDisk = NbtIo.readCompressed(tempFile);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read test player data from disk", e);
        }

        var reopenedPlayer = new FakePlayer(helper.getLevel(), new GameProfile(originalUuid, "P0_DiskRestart"));
        var reopenedData = PlayerCapability.get(reopenedPlayer).orElseThrow(() -> new IllegalStateException("Missing capability"));
        reopenedData.load(loadedFromDisk.getCompound("ForgeCaps"));
        reopenedPlayer.getInventory().load(loadedFromDisk.getList("Inventory", Tag.TAG_COMPOUND));
        ProgressionService.normalize(reopenedPlayer, reopenedData);

        // Comparação de estados antes e depois do reinício de disco
        var reopenedProgress = reopenedData.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(reopenedPlayer.getUUID().equals(originalUuid), "UUID must match exactly after disk restart");
        helper.assertTrue(reopenedData.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Quest completion must survive disk restart");
        helper.assertTrue(RukiaOpeningQuest.stage(reopenedProgress) == 2, "Stage 2 checkpoint must survive disk restart");
        helper.assertTrue(reopenedProgress.isStarterAsauchiGranted(), "starterAsauchiGranted must survive disk restart");
        helper.assertTrue(originalAttempt.equals(reopenedProgress.getAttemptId()), "attemptId must survive disk restart");
        helper.assertTrue(reopenedData.getResources().getTrainingPoints() == spBeforeRestart, "SP balance (" + spBeforeRestart + ") must survive disk restart");
        helper.assertTrue(reopenedPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Inventory Asauchi count must remain 1 after disk restart");

        // Repetir diálogo final na sessão reaberta: aferir contagem exata e delta zero
        var reopenedRukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        reopenedPlayer.setPos(reopenedRukia.position());
        reopenedProgress.setStoryTargetUuid(reopenedRukia.getUUID()); // Atualiza vínculo do NPC reaberto

        AABB area = reopenedPlayer.getBoundingBox().inflate(6);
        int droppedBefore = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).size();
        RukiaOpeningQuest.dialogue(reopenedPlayer, reopenedRukia);
        QuestService.claimReward(reopenedPlayer, RukiaOpeningQuest.KEY, -1);
        int droppedAfter = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).size();

        int countAfterSecond = reopenedPlayer.getInventory().countItem(ModItems.ASAUCHI.get());
        helper.assertTrue(countAfterSecond == 1, "Inventory Asauchi count must remain exactly 1 (delta 0), got: " + countAfterSecond);
        helper.assertTrue(droppedAfter == droppedBefore, "No duplicate Asauchi dropped in world on repeat dialogue (delta 0)");

        tempFile.delete();
        reopenedRukia.discard();
        reopenedPlayer.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void realDiskRestartWithFullInventoryPreservesPendingAsauchiAndPreventsDuplication(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_DiskFullInv");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);

        // Preenche os 36 slots com Terra
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }

        // Avança para o estágio 2
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);

        AABB area = player.getBoundingBox().inflate(6);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "No dropped Asauchi before dialogue");

        // Diálogo final e claim com inventário cheio: nada cai, a recompensa continua pendente
        RukiaOpeningQuest.dialogue(player, rukia);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(data.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Quest completed");
        helper.assertTrue(!p.isStarterAsauchiGranted(), "Flag stays false while the inventory is full");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "Asauchi pending with a full inventory");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Inventory remains without Asauchi (was full)");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "No Asauchi ItemEntity may fall with a full inventory");

        // Grava no disco
        File tempFile;
        try {
            tempFile = File.createTempFile("p0_disk_full_inv_", ".dat");
            tempFile.deleteOnExit();
            CompoundTag diskRoot = new CompoundTag();
            diskRoot.putUUID("UUID", player.getUUID());
            diskRoot.put("ForgeCaps", data.save());
            ListTag invTag = new ListTag();
            player.getInventory().save(invTag);
            diskRoot.put("Inventory", invTag);
            NbtIo.writeCompressed(diskRoot, tempFile);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write full-inv player data to disk", e);
        }

        UUID originalUuid = player.getUUID();
        rukia.discard();
        player.discard();

        // Reabre do disco
        CompoundTag loadedFromDisk;
        try {
            loadedFromDisk = NbtIo.readCompressed(tempFile);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read full-inv player data from disk", e);
        }

        var reopenedPlayer = new FakePlayer(helper.getLevel(), new GameProfile(originalUuid, "P0_DiskFullInv"));
        var reopenedData = PlayerCapability.get(reopenedPlayer).orElseThrow(() -> new IllegalStateException("Missing capability"));
        reopenedData.load(loadedFromDisk.getCompound("ForgeCaps"));
        reopenedPlayer.getInventory().load(loadedFromDisk.getList("Inventory", Tag.TAG_COMPOUND));
        ProgressionService.normalize(reopenedPlayer, reopenedData);

        var reopenedRukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        reopenedPlayer.setPos(reopenedRukia.position());
        var reopenedProgress = reopenedData.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        reopenedProgress.setStoryTargetUuid(reopenedRukia.getUUID());

        // A pendência sobrevive ao reinício: concluída, flag false, ainda pendente, nada no inventário ou no chão
        helper.assertTrue(reopenedData.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Completion survives disk restart");
        helper.assertTrue(!reopenedProgress.isStarterAsauchiGranted(), "Flag stays false after disk restart");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, reopenedProgress), "Pending Asauchi survives disk restart");
        helper.assertTrue(reopenedPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Inventory still 0 Asauchi after restart");

        // Repete diálogo e claim ainda cheio: não entrega nem dropa
        RukiaOpeningQuest.dialogue(reopenedPlayer, reopenedRukia);
        QuestService.claimReward(reopenedPlayer, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "Still no Asauchi on ground after repeat dialogue and claim");
        helper.assertTrue(reopenedPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Inventory still 0 Asauchi");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, reopenedProgress), "Still pending while full");

        // Libera espaço: o claim entrega exatamente 1 e o seguinte não duplica
        reopenedPlayer.getInventory().setItem(0, ItemStack.EMPTY);
        QuestService.claimReward(reopenedPlayer, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(reopenedProgress.isStarterAsauchiGranted(), "Flag true after delivery");
        helper.assertTrue(reopenedPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Exactly 1 Asauchi delivered");
        QuestService.claimReward(reopenedPlayer, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(reopenedPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Repeated claim must not duplicate");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "No Asauchi ItemEntity at the end");

        tempFile.delete();
        reopenedRukia.discard();
        reopenedPlayer.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coopTwoPlayersIsolatedProgressAndRewards(GameTestHelper helper) {
        setupEncounterGround(helper);
        var playerA = createShinigamiPlayer(helper, "P0_CoopAlice");
        var playerB = createShinigamiPlayer(helper, "P0_CoopBob");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        playerA.setPos(rukia.position());
        playerB.setPos(rukia.position().add(1, 0, 1));

        helper.assertTrue(!playerA.getUUID().equals(playerB.getUUID()), "Alice and Bob must have distinct UUIDs");

        QuestService.startQuest(playerA, RukiaOpeningQuest.KEY, rukia);
        QuestService.startQuest(playerB, RukiaOpeningQuest.KEY, rukia);

        var dataA = PlayerCapability.get(playerA).orElseThrow(() -> new IllegalStateException("Missing capability A"));
        var dataB = PlayerCapability.get(playerB).orElseThrow(() -> new IllegalStateException("Missing capability B"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);

        // Player A preenche o inventario com terra: a entrega precisa ficar pendente
        for (int i = 0; i < 36; i++) {
            playerA.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }

        // Somente Player A avanca e derrota o Hollow Boss
        var pA = dataA.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        var pB = dataB.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        pA.setStoryTargetUuid(rukia.getUUID());
        pA.setEncounterStarted(true);
        QuestService.incrementObjective(playerA, dataA, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(playerA, dataA, RukiaOpeningQuest.KEY, q, 1, 1);

        AABB area = playerA.getBoundingBox().inflate(6);

        // Player A conclui dialogo final e tenta o claim com inventario cheio -> pendente, nada no chao
        RukiaOpeningQuest.dialogue(playerA, rukia);
        QuestService.claimReward(playerA, RukiaOpeningQuest.KEY, -1);

        // Verificacao de isolamento estrito entre os dois jogadores
        helper.assertTrue(dataA.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Player A must have completed quest");
        helper.assertTrue(!pA.isStarterAsauchiGranted(), "Player A flag stays false while the inventory is full");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, pA), "Player A Asauchi is pending");
        helper.assertTrue(playerA.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Player A holds 0 in inventory");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "No Asauchi ItemEntity on the ground for Alice");

        // Player B permanece em estagio inicial e sem progressao
        helper.assertTrue(!dataB.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Player B must NOT have completed quest");
        helper.assertTrue(!pB.isStarterAsauchiGranted(), "Player B must NOT have received Asauchi flag");
        helper.assertTrue(!RukiaOpeningQuest.hasPendingStarterAsauchi(q, pB), "Player B has nothing pending");
        helper.assertTrue(RukiaOpeningQuest.stage(pB) == 0, "Player B must remain at Stage 0");
        helper.assertTrue(playerB.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Player B holds 0 Asauchi");
        helper.assertTrue(dataB.getResources().getTrainingPoints() == 0, "Player B has 0 SP");

        // O claim de Player B nao consome nem entrega a pendencia de Alice
        QuestService.claimReward(playerB, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(playerB.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Player B claim delivers nothing");
        helper.assertTrue(!dataB.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Player B quest progress does NOT leak or complete by claiming");
        helper.assertTrue(!pB.isStarterAsauchiGranted(), "Player B starterAsauchiGranted remains false");
        helper.assertTrue(dataB.getResources().getTrainingPoints() == 0, "Player B SP remains 0");
        helper.assertTrue(RukiaOpeningQuest.stage(pB) == 0, "Player B stage remains 0");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, pA), "Alice pending is unaffected by Bob claim");

        // Player A re-dialoga e re-claima ainda cheio: continua pendente, sem drop
        RukiaOpeningQuest.dialogue(playerA, rukia);
        QuestService.claimReward(playerA, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(playerA.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Alice inventory remains 0 (delta 0)");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "No new Asauchi dropped for Alice (delta 0)");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, pA), "Alice still pending while full");

        // Player B morre em encontro separado
        RukiaOpeningQuest.onPlayerDeath(playerB);
        // O estado de Player A permanece completamente intacto e pendente
        helper.assertTrue(dataA.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Alice completed state preserved after Bob death");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, pA), "Alice pending preserved after Bob death");

        // Alice libera espaco: recebe exatamente 1; Bob continua com 0
        playerA.getInventory().setItem(0, ItemStack.EMPTY);
        QuestService.claimReward(playerA, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(pA.isStarterAsauchiGranted(), "Alice flag true after claim");
        helper.assertTrue(playerA.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Alice holds exactly 1 Asauchi");
        QuestService.claimReward(playerA, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(playerA.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Alice repeated claim does not duplicate");
        helper.assertTrue(playerB.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Bob still holds 0 Asauchi");
        helper.assertTrue(!pB.isStarterAsauchiGranted(), "Bob flag still false");

        rukia.discard();
        playerA.discard();
        playerB.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pendingNeverExpiresAndCraftingRecoveryRoute(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_DropLoss");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);

        // Preenche o inventario completamente com 36 slots de Terra para forcar drop no chao
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }

        // Avanca para o estagio 2 (boss derrotado)
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);

        AABB area = player.getBoundingBox().inflate(6);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "No Asauchi dropped before dialogue");

        // Dialogo final e claim com inventario cheio: nada cai no chao, a recompensa fica pendente
        RukiaOpeningQuest.dialogue(player, rukia);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(!p.isStarterAsauchiGranted(), "Flag stays false while full");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "Asauchi pending in the journal");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Inventory has 0 Asauchi (was full)");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "No Asauchi ItemEntity exists, so there is no ground item to lose");

        // A pendencia nunca expira: nao ha entidade para despawnar; repetir dialogo e claim cheio nao muda nada
        RukiaOpeningQuest.dialogue(player, rukia);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(!p.isStarterAsauchiGranted(), "Flag stays false (pending never expires)");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "Still pending after repeat dialogue and claim");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "Repeat flow does not drop a sword (delta 0)");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Player inventory remains 0 Asauchi (delta 0)");

        // ==================== RECUPERACAO VIA BANCADA DE TRABALHO REAL ====================
        // Coloca um bloco de Bancada de Trabalho no mundo
        BlockPos benchPos = helper.absolutePos(new BlockPos(2, 2, 2));
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.CRAFTING_TABLE);

        // Abre o CraftingMenu (menu real de 3x3) vinculado ao bloco da bancada
        CraftingMenu menu = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), benchPos));

        // Libera slots de terra do inventario para alocar os insumos acessiveis
        player.getInventory().setItem(0, ItemStack.EMPTY);
        player.getInventory().setItem(1, ItemStack.EMPTY);
        player.getInventory().setItem(2, ItemStack.EMPTY);

        // Posiciona os ingredientes na grade 3x3 conforme a receita canonica (" I ", "PIP", " S "):
        // Slot 2: Ferro (linha 0, coluna 1)
        // Slot 4: Papel (linha 1, coluna 0)
        // Slot 5: Ferro (linha 1, coluna 1)
        // Slot 6: Papel (linha 1, coluna 2)
        // Slot 8: Graveto (linha 2, coluna 1)
        menu.getSlot(2).set(new ItemStack(Items.IRON_INGOT, 1));
        menu.getSlot(4).set(new ItemStack(Items.PAPER, 1));
        menu.getSlot(5).set(new ItemStack(Items.IRON_INGOT, 1));
        menu.getSlot(6).set(new ItemStack(Items.PAPER, 1));
        menu.getSlot(8).set(new ItemStack(Items.STICK, 1));

        // Notifica o menu da alteracao da grade (executa a resolucao da receita no container)
        menu.slotsChanged(menu.getSlot(1).container);

        // Slot 0 (ResultSlot) deve conter a Asauchi fabricada
        ItemStack resultStack = menu.getSlot(0).getItem();
        helper.assertTrue(resultStack.is(ModItems.ASAUCHI.get()), "Workbench output must be ModItems.ASAUCHI");
        helper.assertTrue(resultStack.getCount() == 1, "Workbench output count must be 1");

        // Retira o resultado via onTake (consumindo os ingredientes da grade)
        ItemStack crafted = resultStack.copy();
        menu.getSlot(0).onTake(player, resultStack);
        player.getInventory().setItem(0, crafted);

        // Comprova o consumo dos insumos na grade 3x3 da bancada
        helper.assertTrue(menu.getSlot(2).getItem().isEmpty(), "Crafting grid iron slot 2 consumed");
        helper.assertTrue(menu.getSlot(4).getItem().isEmpty(), "Crafting grid paper slot 4 consumed");
        helper.assertTrue(menu.getSlot(5).getItem().isEmpty(), "Crafting grid iron slot 5 consumed");
        helper.assertTrue(menu.getSlot(6).getItem().isEmpty(), "Crafting grid paper slot 6 consumed");
        helper.assertTrue(menu.getSlot(8).getItem().isEmpty(), "Crafting grid stick slot 8 consumed");

        // Jogador agora possui exatamente 1 Asauchi recuperada
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Player holds exactly 1 crafted Asauchi");

        // Com a espada forjada no inventario, o claim pendente so marca a flag e nao duplica
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(p.isStarterAsauchiGranted(), "Claim with a crafted Asauchi only marks the flag");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Claim after crafting must not duplicate the Asauchi");

        // Comprovar compatibilidade com o sistema de combate/personagem
        helper.assertTrue(com.bleachmod.common.compat.BetterCombatCompat.pilot(crafted),
                "Crafted Asauchi is compatible with Shinigami basic attack mechanics");
        helper.assertTrue(!com.bleachmod.common.compat.BetterCombatCompat.pilot(new ItemStack(Items.DIRT)),
                "Control: Dirt block cannot pilot Shinigami combat mechanics");
        helper.assertTrue(!com.bleachmod.common.compat.BetterCombatCompat.pilot(ItemStack.EMPTY),
                "Control: Empty hand cannot pilot Shinigami combat mechanics");
        helper.assertTrue(CharacterData.knownIdentity(data.getCharacter().getZanpakutoIdentity()),
                "Character retains valid Zanpakuto identity");

        // Comprovar avanco e inicio jogavel de MAIN-SUB-02
        var rukiaOrihime = spawnRukia(helper, new BlockPos(1, 3, 2), "karakura_orihime");
        var sub02Quest = QuestRegistry.getQuest("shinigami_substitute:2");
        helper.assertTrue(sub02Quest != null, "MAIN-SUB-02 quest must exist in registry");
        helper.assertTrue(QuestAvailabilityChecker.isVisible(data, sub02Quest), "MAIN-SUB-02 is visible and unlocked for the player");

        QuestService.startQuest(player, "shinigami_substitute:2", rukiaOrihime);
        var sub02Progress = data.getPlayerQuestData().getProgress("shinigami_substitute:2");
        helper.assertTrue(sub02Progress != null && sub02Progress.getStatus() == QuestStatus.ACCEPTED,
                "MAIN-SUB-02 successfully accepted and playable after workbench recovery");

        rukia.discard();
        rukiaOrihime.discard();
        player.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void twoProcessForgeServerRestartLifecycle(GameTestHelper helper) {
        setupEncounterGround(helper);
        File worldDir = helper.getLevel().getServer().getWorldPath(LevelResource.ROOT).toFile();
        File markerFile = new File(worldDir, "p0_server_restart_phase1_marker.json");
        UUID stablePlayerUuid = UUID.fromString("ba5e0001-0000-4000-8000-000000000001");
        UUID controlPlayerUuid = UUID.fromString("ba5e0002-0000-4000-8000-000000000002");
        File playerdataDir = helper.getLevel().getServer().getWorldPath(LevelResource.PLAYER_DATA_DIR).toFile();
        playerdataDir.mkdirs();

        if (!markerFile.exists()) {
            // ==================== PHASE 1 (PID 1) ====================
            long pid1 = ProcessHandle.current().pid();
            var player = new FakePlayer(helper.getLevel(), new GameProfile(stablePlayerUuid, "P0_StableRestartPlayer"));
            var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
            data.initializeShinigami();
            data.getResources().addTrainingPoints(150);

            // Fill all 36 slots with dirt (full inventory scenario)
            for (int i = 0; i < 36; i++) {
                player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
            }

            var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
            player.setPos(rukia.position());

            QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
            var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
            var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
            p.setStoryTargetUuid(rukia.getUUID());
            p.setEncounterStarted(true);
            QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
            QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);

            AABB area = player.getBoundingBox().inflate(6);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                    "Phase 1: No Asauchi on ground before dialogue");

            // Final dialogue and claim with full inventory -> Asauchi stays pending, nothing on the ground
            RukiaOpeningQuest.dialogue(player, rukia);
            QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
            helper.assertTrue(data.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Phase 1: Quest must be completed");
            helper.assertTrue(!p.isStarterAsauchiGranted(), "Phase 1: starterAsauchiGranted must stay false while full");
            helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "Phase 1: Asauchi must be pending");
            helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Phase 1: Inventory has 0 Asauchi (was full)");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                    "Phase 1: No Asauchi ItemEntity on the ground");

            // Control scenario: Player with free slot gets 1 in inventory (after claim), 0 on ground
            var controlPlayer = new FakePlayer(helper.getLevel(), new GameProfile(controlPlayerUuid, "P0_ControlRestartPlayer"));
            var controlData = PlayerCapability.get(controlPlayer).orElseThrow(() -> new IllegalStateException("Missing control capability"));
            controlData.initializeShinigami();
            controlData.getResources().addTrainingPoints(150);
            controlPlayer.setPos(rukia.position());
            QuestService.startQuest(controlPlayer, RukiaOpeningQuest.KEY, rukia);
            var controlProgress = controlData.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
            controlProgress.setStoryTargetUuid(rukia.getUUID());
            controlProgress.setEncounterStarted(true);
            QuestService.incrementObjective(controlPlayer, controlData, RukiaOpeningQuest.KEY, q, 0, 1);
            QuestService.incrementObjective(controlPlayer, controlData, RukiaOpeningQuest.KEY, q, 1, 1);
            RukiaOpeningQuest.dialogue(controlPlayer, rukia);
            helper.assertTrue(controlPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Phase 1: Dialogue alone delivers nothing to the control player");
            QuestService.claimReward(controlPlayer, RukiaOpeningQuest.KEY, -1);
            helper.assertTrue(controlPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Phase 1: Control player holds 1 Asauchi in inventory");
            helper.assertTrue(controlProgress.isStarterAsauchiGranted(), "Phase 1: Control flag true after claim");

            // Save playerdata to disk (world/playerdata/<UUID>.dat)
            try {
                File p1File = new File(playerdataDir, stablePlayerUuid.toString() + ".dat");
                CompoundTag p1Root = new CompoundTag();
                p1Root.putUUID("UUID", stablePlayerUuid);
                p1Root.put("ForgeCaps", data.save());
                ListTag p1Inv = new ListTag();
                player.getInventory().save(p1Inv);
                p1Root.put("Inventory", p1Inv);
                p1Root.putInt("DataVersion", 3465);
                NbtIo.writeCompressed(p1Root, p1File);

                File p2File = new File(playerdataDir, controlPlayerUuid.toString() + ".dat");
                CompoundTag p2Root = new CompoundTag();
                p2Root.putUUID("UUID", controlPlayerUuid);
                p2Root.put("ForgeCaps", controlData.save());
                ListTag p2Inv = new ListTag();
                controlPlayer.getInventory().save(p2Inv);
                p2Root.put("Inventory", p2Inv);
                p2Root.putInt("DataVersion", 3465);
                NbtIo.writeCompressed(p2Root, p2File);

                // Write Phase 1 state marker
                JsonObject marker = new JsonObject();
                marker.addProperty("phase", 1);
                marker.addProperty("pid", pid1);
                marker.addProperty("timestamp", Instant.now().toString());
                marker.addProperty("playerUuid", stablePlayerUuid.toString());
                marker.addProperty("attemptId", p.getAttemptId().toString());
                marker.addProperty("sp", data.getResources().getTrainingPoints());
                marker.addProperty("starterAsauchiGranted", p.isStarterAsauchiGranted());
                marker.addProperty("questCompleted", data.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY));
                marker.addProperty("mainSub02Visible", QuestAvailabilityChecker.isVisible(data, QuestRegistry.getQuest("shinigami_substitute:2")));
                marker.addProperty("inventoryAsauchiCount", player.getInventory().countItem(ModItems.ASAUCHI.get()));
                marker.addProperty("starterAsauchiPending", RukiaOpeningQuest.hasPendingStarterAsauchi(q, p));
                marker.addProperty("controlUuid", controlPlayerUuid.toString());
                marker.addProperty("controlInventoryCount", 1);
                marker.addProperty("groundItemCount", 0);
                marker.addProperty("controlGroundCount", 0);
                marker.addProperty("status", "PHASE_1_SAVED");
                Files.writeString(markerFile.toPath(), marker.toString());
            } catch (IOException e) {
                throw new RuntimeException("Failed to write Phase 1 disk files", e);
            }

            rukia.discard();
            player.discard();
            controlPlayer.discard();
            discardLooseAsauchi(helper);
        helper.succeed();
        } else {
            // ==================== PHASE 2 (PID 2) ====================
            long pid2 = ProcessHandle.current().pid();
            JsonObject marker;
            try {
                marker = JsonParser.parseString(Files.readString(markerFile.toPath())).getAsJsonObject();
            } catch (IOException e) {
                throw new RuntimeException("Failed to read Phase 1 marker file", e);
            }

            long pid1 = marker.get("pid").getAsLong();
            helper.assertTrue(pid2 != pid1, "Phase 2 MUST run in a distinct Java JVM process! PID 1: " + pid1 + ", PID 2: " + pid2);

            File p1File = new File(playerdataDir, stablePlayerUuid.toString() + ".dat");
            helper.assertTrue(p1File.exists() && p1File.length() > 0, "Phase 2: Player data file must exist on disk");

            CompoundTag loadedP1;
            try {
                loadedP1 = NbtIo.readCompressed(p1File);
            } catch (IOException e) {
                throw new RuntimeException("Failed to read player 1 dat file", e);
            }

            var restoredPlayer = new FakePlayer(helper.getLevel(), new GameProfile(stablePlayerUuid, "P0_StableRestartPlayer"));
            var restoredData = PlayerCapability.get(restoredPlayer).orElseThrow(() -> new IllegalStateException("Missing restored capability"));
            restoredData.load(loadedP1.getCompound("ForgeCaps"));
            restoredPlayer.getInventory().load(loadedP1.getList("Inventory", Tag.TAG_COMPOUND));
            ProgressionService.normalize(restoredPlayer, restoredData);

            // Assert restored session matches Phase 1 before state
            helper.assertTrue(restoredPlayer.getUUID().equals(stablePlayerUuid), "Phase 2: UUID matches exactly");
            helper.assertTrue(restoredData.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Phase 2: Quest completion restored from disk");
            var restoredProgress = restoredData.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
            var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
            helper.assertTrue(!restoredProgress.isStarterAsauchiGranted(), "Phase 2: starterAsauchiGranted still false after restart");
            helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, restoredProgress), "Phase 2: pending Asauchi restored from disk");
            helper.assertTrue(marker.get("starterAsauchiPending").getAsBoolean(), "Phase 2: marker recorded the pending Asauchi");
            // Phase 1 claimed from the journal (catalog rewards paid, Asauchi left pending); the recorded balance must come back exactly.
            float recordedSp = marker.get("sp").getAsFloat();
            helper.assertTrue(recordedSp >= 150.0f, "Phase 2: marker SP below the starting balance: " + recordedSp);
            helper.assertTrue(restoredData.getResources().getTrainingPoints() == recordedSp, "Phase 2: SP balance (" + recordedSp + ") restored from disk");
            helper.assertTrue(restoredPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Phase 2: Inventory Asauchi count restored as 0");
            helper.assertTrue(marker.get("attemptId").getAsString().equals(restoredProgress.getAttemptId().toString()), "Phase 2: attemptId matches");

            // Control player restored from disk
            File p2File = new File(playerdataDir, controlPlayerUuid.toString() + ".dat");
            helper.assertTrue(p2File.exists() && p2File.length() > 0, "Phase 2: Control player dat file must exist");
            CompoundTag loadedP2;
            try {
                loadedP2 = NbtIo.readCompressed(p2File);
            } catch (IOException e) {
                throw new RuntimeException("Failed to read control player dat file", e);
            }
            var restoredControl = new FakePlayer(helper.getLevel(), new GameProfile(controlPlayerUuid, "P0_ControlRestartPlayer"));
            var restoredControlData = PlayerCapability.get(restoredControl).orElseThrow(() -> new IllegalStateException("Missing control capability"));
            restoredControlData.load(loadedP2.getCompound("ForgeCaps"));
            restoredControl.getInventory().load(loadedP2.getList("Inventory", Tag.TAG_COMPOUND));
            ProgressionService.normalize(restoredControl, restoredControlData);
            helper.assertTrue(restoredControl.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Phase 2: Control player holds 1 Asauchi from disk");

            // Spawn Rukia and repeat dialogue with restored player
            var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
            restoredPlayer.setPos(rukia.position());
            restoredProgress.setStoryTargetUuid(rukia.getUUID());

            AABB area = restoredPlayer.getBoundingBox().inflate(6);
            int groundBefore = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).size();
            helper.assertTrue(groundBefore == 0, "Phase 2: No Asauchi on ground after restart (nothing is ever dropped)");

            RukiaOpeningQuest.dialogue(restoredPlayer, rukia);
            QuestService.claimReward(restoredPlayer, RukiaOpeningQuest.KEY, -1);

            int groundAfter = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).size();
            int invAfter = restoredPlayer.getInventory().countItem(ModItems.ASAUCHI.get());

            // Exact delta assertions: ZERO delivery while full, ZERO ground items, still pending
            helper.assertTrue(invAfter == 0, "Phase 2: Repeat dialogue and full claim delta is 0 for inventory (count: 0)");
            helper.assertTrue(groundAfter == groundBefore, "Phase 2: Repeat dialogue delta is 0 for ground items (count: 0)");
            helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, restoredProgress), "Phase 2: Asauchi still pending while full");

            // Repeat dialogue and claim with control player: delta 0
            restoredControl.setPos(rukia.position());
            restoredControlData.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY).setStoryTargetUuid(rukia.getUUID());
            RukiaOpeningQuest.dialogue(restoredControl, rukia);
            QuestService.claimReward(restoredControl, RukiaOpeningQuest.KEY, -1);
            helper.assertTrue(restoredControl.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Phase 2: Control player delta 0 in inventory (count: 1)");

            // Free a slot after the restart: claim delivers exactly 1, repeated claim does not duplicate
            restoredPlayer.getInventory().setItem(0, ItemStack.EMPTY);
            QuestService.claimReward(restoredPlayer, RukiaOpeningQuest.KEY, -1);
            helper.assertTrue(restoredProgress.isStarterAsauchiGranted(), "Phase 2: flag true after delivery");
            helper.assertTrue(restoredPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Phase 2: Exactly 1 Asauchi delivered after restart");
            QuestService.claimReward(restoredPlayer, RukiaOpeningQuest.KEY, -1);
            helper.assertTrue(restoredPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Phase 2: repeated claim does not duplicate");

            // Write Phase 2 completion evidence
            try {
                JsonObject complete = new JsonObject();
                complete.addProperty("status", "PHASE_2_COMPLETED_SUCCESS");
                complete.addProperty("phase1_pid", pid1);
                complete.addProperty("phase2_pid", pid2);
                complete.addProperty("phase1_timestamp", marker.get("timestamp").getAsString());
                complete.addProperty("phase2_timestamp", Instant.now().toString());
                complete.addProperty("playerUuid", stablePlayerUuid.toString());
                complete.addProperty("controlUuid", controlPlayerUuid.toString());
                complete.addProperty("inventory_before", 0);
                complete.addProperty("inventory_after", invAfter);
                complete.addProperty("inventory_delta", invAfter - 0);
                complete.addProperty("ground_before", groundBefore);
                complete.addProperty("ground_after", groundAfter);
                complete.addProperty("ground_delta", groundAfter - groundBefore);
                complete.addProperty("control_inventory_delta", 0);
                complete.addProperty("two_processes_verified", pid1 != pid2);
                Files.writeString(Paths.get("p0_server_restart_phase2_complete.json"), complete.toString());
                Files.writeString(new File(worldDir, "p0_server_restart_phase2_complete.json").toPath(), complete.toString());

                // Rename/delete marker so subsequent test runs remain clean
                markerFile.delete();
            } catch (IOException e) {
                throw new RuntimeException("Failed to write Phase 2 completion file", e);
            }

            rukia.discard();
            restoredPlayer.discard();
            restoredControl.discard();
            discardLooseAsauchi(helper);
        helper.succeed();
        }
    }


    // =========================================================================
    // FASE B1: BATERIA DOS CONTRATOS DA ENTREGA PENDENTE DA ASAUCHI (M14-05B)
    // O diálogo final não entrega nem derruba a espada; ela fica pendente no diário e o
    // jogador a recebe com QuestService.claimReward(player, key, -1). Nunca vai para o chão.
    // =========================================================================

    /** Contrato 1: Fluxo normal — o diálogo não entrega; o claim entrega exatamente 1 sem drop nem duplicação. */
    @GameTest(template = "empty")
    public static void contract1_normalFlowClaimGrantsSingleAsauchiInInventoryWithoutDrop(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_C1_Normal");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);

        AABB area = player.getBoundingBox().inflate(6);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "C1: No Asauchi on ground before dialogue");

        // Diálogo final: conclui a missão, mas não entrega nada
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(data.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "C1: Quest completed");
        helper.assertTrue(!p.isStarterAsauchiGranted(), "C1: Dialogue alone leaves starterAsauchiGranted false");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "C1: Dialogue alone delivers nothing");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "C1: Asauchi pending after dialogue");

        // Claim com espaço: exatamente 1 e flag true
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(p.isStarterAsauchiGranted(), "C1: starterAsauchiGranted is true after claim");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "C1: Exactly 1 Asauchi in inventory");
        helper.assertTrue(!RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "C1: Nothing pending after claim");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "C1: Zero ItemEntity dropped on ground in normal flow");

        // Diálogo e claim subsequentes: delta zero absoluto
        RukiaOpeningQuest.dialogue(player, rukia);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "C1: Repeat dialogue and claim delta 0 in inventory");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "C1: Repeat flow leaves zero ground items");

        rukia.discard();
        player.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    /** Contrato 2: Inventário cheio — nada cai no chão e a recompensa continua pendente; liberar espaço entrega 1. */
    @GameTest(template = "empty")
    public static void contract2_fullInventoryKeepsAsauchiPendingWithoutDrop(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_C2_FullInv");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);

        AABB area = player.getBoundingBox().inflate(6);
        RukiaOpeningQuest.dialogue(player, rukia);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);

        helper.assertTrue(data.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "C2: Quest completed");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "C2: Inventory has 0 Asauchi (was full)");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "C2: No Asauchi ItemEntity may exist with a full inventory");
        helper.assertTrue(!p.isStarterAsauchiGranted(), "C2: starterAsauchiGranted stays false");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "C2: Asauchi stays pending");

        // Libera espaço: o claim entrega exatamente 1; claim repetido não duplica
        player.getInventory().setItem(0, ItemStack.EMPTY);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(p.isStarterAsauchiGranted(), "C2: flag true after delivery");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "C2: Exactly 1 Asauchi delivered");
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "C2: Repeated claim does not duplicate");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(), "C2: No ItemEntity at the end");

        rukia.discard();
        player.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    /** Contrato 3: A pendência (flag false + missão concluída) sobrevive a save/reload e ainda entrega 1 depois. */
    @GameTest(template = "empty")
    public static void contract3_pendingAsauchiSurvivesSaveAndReload(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_C3_SaveReload");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);

        AABB area = player.getBoundingBox().inflate(6);
        RukiaOpeningQuest.dialogue(player, rukia);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(), "C3: No Asauchi dropped");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "C3: Pending before save");

        // 1. Grava capability e inventário
        CompoundTag caps = data.save();
        ListTag savedInventory = new ListTag();
        player.getInventory().save(savedInventory);

        // 2. Recarrega em nova instância de jogador
        var reloadedPlayer = new FakePlayer(helper.getLevel(), player.getGameProfile());
        reloadedPlayer.setPos(rukia.position());
        reloadedPlayer.getInventory().load(savedInventory);
        var reloadedData = PlayerCapability.get(reloadedPlayer).orElseThrow(() -> new IllegalStateException("Missing reloaded capability"));
        reloadedData.load(caps);
        ProgressionService.normalize(reloadedPlayer, reloadedData);
        var reloadedProgress = reloadedData.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(reloadedData.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "C3: Completion survives reload");
        helper.assertTrue(!reloadedProgress.isStarterAsauchiGranted(), "C3: Flag false after reload");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, reloadedProgress), "C3: Pending survives save and reload");
        helper.assertTrue(reloadedPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "C3: Reloaded inventory has 0 Asauchi");

        // 3. Segundo ciclo save/reload a partir do estado recarregado: a pendência permanece estável
        PlayerData again = new PlayerData();
        again.load(reloadedData.save());
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, again.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY)),
                "C3: Pending survives a second save and load");

        // 4. Depois de liberar espaço, o claim recarregado entrega exatamente 1
        reloadedPlayer.getInventory().setItem(0, ItemStack.EMPTY);
        QuestService.claimReward(reloadedPlayer, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(reloadedProgress.isStarterAsauchiGranted(), "C3: Flag true after claim on reloaded player");
        helper.assertTrue(reloadedPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "C3: Exactly 1 Asauchi after reload claim");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(), "C3: No ItemEntity at the end");

        rukia.discard();
        player.discard();
        reloadedPlayer.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    /** Contrato 4: Liberar espaço e fazer o claim entrega 1 e encerra a pendência sem duplicar. */
    @GameTest(template = "empty")
    public static void contract4_claimAfterFreeingSpaceDeliversOnceAndPreventsDuplication(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_C4_Claim");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);

        AABB area = player.getBoundingBox().inflate(6);
        RukiaOpeningQuest.dialogue(player, rukia);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(), "C4: No Asauchi dropped");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "C4: Pending while full");

        // Jogador libera o primeiro slot de terra e faz o claim
        player.getInventory().setItem(0, ItemStack.EMPTY);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "C4: Player now holds exactly 1 Asauchi");
        helper.assertTrue(p.isStarterAsauchiGranted(), "C4: Flag true after claim (pending ended)");
        helper.assertTrue(!RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "C4: Nothing pending after claim");

        // Diálogo e claim subsequentes: delta 0 sem duplicação
        RukiaOpeningQuest.dialogue(player, rukia);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "C4: Repeat flow does not duplicate in inventory");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "C4: Repeat flow does not drop new item on ground");

        rukia.discard();
        player.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    /** Contrato 5: Rediálogo e relog com a Asauchi pendente mantêm delta zero e a pendência. */
    @GameTest(template = "empty")
    public static void contract5_repeatDialogueAndRelogWithPendingAsauchiMaintainsDeltaZero(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_C5_RelogZero");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);

        AABB area = player.getBoundingBox().inflate(6);
        RukiaOpeningQuest.dialogue(player, rukia);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(), "C5: No drop with a full inventory");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "C5: Pending after first claim");

        // Diálogo e claim repetidos antes do relog: delta zero no chão e no inventário, ainda pendente
        RukiaOpeningQuest.dialogue(player, rukia);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(), "C5: Ground delta 0 after repeat dialogue");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "C5: Inventory delta 0 after repeat dialogue");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "C5: Still pending after repeat dialogue");

        // Simula relog: serializa capability do jogador e restaura em nova instância (inventário cheio de novo)
        CompoundTag caps = data.save();
        var relogPlayer = createShinigamiPlayer(helper, "P0_C5_RelogPlayer");
        var relogData = PlayerCapability.get(relogPlayer).orElseThrow(() -> new IllegalStateException("Missing relog capability"));
        relogData.load(caps);
        relogPlayer.setPos(rukia.position());
        for (int i = 0; i < 36; i++) {
            relogPlayer.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }
        var relogProgress = relogData.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, relogProgress), "C5: Pending survives relog");

        // Diálogo e claim após relog: delta zero mantido
        RukiaOpeningQuest.dialogue(relogPlayer, rukia);
        QuestService.claimReward(relogPlayer, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(), "C5: Ground delta 0 after relog");
        helper.assertTrue(relogPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "C5: Inventory delta 0 after relog");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, relogProgress), "C5: Still pending after relog flow");

        // Com espaço, o claim pós-relog entrega exatamente 1
        relogPlayer.getInventory().setItem(0, ItemStack.EMPTY);
        QuestService.claimReward(relogPlayer, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(relogProgress.isStarterAsauchiGranted(), "C5: Flag true after post-relog claim");
        helper.assertTrue(relogPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "C5: Exactly 1 Asauchi after post-relog claim");

        rukia.discard();
        player.discard();
        relogPlayer.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    /** Contrato 6: A pendência nunca expira (não há entidade para despawnar) e a rota de bancada continua disponível. */
    @GameTest(template = "empty")
    public static void contract6_pendingNeverExpiresAndLeavesWorkbenchFallback(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_C6_NeverExpires");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);

        AABB area = player.getBoundingBox().inflate(6);
        RukiaOpeningQuest.dialogue(player, rukia);
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(), "C6: No ground item exists, so nothing can despawn");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "C6: Pending right after dialogue");

        // A pendência vive no diário, não numa entidade: não existe janela de expiração. Reler o estado
        // repetidamente (inclusive após save/load) nunca a consome.
        PlayerData reread = new PlayerData();
        reread.load(data.save());
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, reread.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY)),
                "C6: Pending never expires (survives save and load)");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "C6: Pending never expires");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "C6: Still no sword delivered while full");

        // Com espaço livre, o diálogo sozinho não entrega; o claim entrega a espada pendente
        player.getInventory().clearContent();
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "C6: Dialogue alone still does not deliver");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, p), "C6: Still pending after dialogue with free space");
        QuestService.claimReward(player, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "C6: Claim delivers exactly 1");
        helper.assertTrue(p.isStarterAsauchiGranted(), "C6: Flag true after claim");
        player.getInventory().clearContent();

        // Rota de fallback na bancada de trabalho: receita temporária permanece operacional durante Karakura
        var recipeManager = helper.getLevel().getServer().getRecipeManager();
        var asauchiRecipeLoc = new ResourceLocation(Reference.MOD_ID, "asauchi");
        var recipeOpt = recipeManager.byKey(asauchiRecipeLoc);
        helper.assertTrue(recipeOpt.isPresent(), "C6: Workbench fallback recipe 'bleachmod:asauchi' is present");

        BlockPos benchPos = helper.absolutePos(new BlockPos(2, 2, 2));
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.CRAFTING_TABLE);
        CraftingMenu craftingMenu = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), benchPos));
        craftingMenu.getSlot(2).set(new ItemStack(Items.IRON_INGOT, 1));
        craftingMenu.getSlot(4).set(new ItemStack(Items.PAPER, 1));
        craftingMenu.getSlot(5).set(new ItemStack(Items.IRON_INGOT, 1));
        craftingMenu.getSlot(6).set(new ItemStack(Items.PAPER, 1));
        craftingMenu.getSlot(8).set(new ItemStack(Items.STICK, 1));
        craftingMenu.slotsChanged(craftingMenu.getSlot(1).container);

        ItemStack resultStack = craftingMenu.getSlot(0).getItem();
        helper.assertTrue(resultStack.is(ModItems.ASAUCHI.get()), "C6: Workbench crafts Asauchi from 2 iron, 2 paper, 1 stick");

        // Entrega espada forjada e valida desbloqueio normal de MAIN-SUB-02
        player.getInventory().setItem(0, resultStack.copy());
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "C6: Player recovered Asauchi via workbench");
        var sub02Quest = QuestRegistry.getQuest("shinigami_substitute:2");
        helper.assertTrue(sub02Quest != null, "C6: MAIN-SUB-02 quest exists in registry");
        helper.assertTrue(QuestAvailabilityChecker.isVisible(data, sub02Quest), "C6: MAIN-SUB-02 visible and playable after fallback crafting");

        rukia.discard();
        player.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    /** Contrato 7: Drops comuns e de outros jogadores não recebem a regra. */
    @GameTest(template = "empty")
    public static void contract7_commonDropsAndOtherPlayersDoNotReceiveRule(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_C7_CommonDrop");
        var otherPlayer = createShinigamiPlayer(helper, "P0_C7_OtherPlayer");
        player.setPos(helper.absolutePos(new BlockPos(1, 3, 1)).getCenter());
        otherPlayer.setPos(helper.absolutePos(new BlockPos(3, 3, 1)).getCenter());

        // Drop comum de terra pelo jogador
        ItemEntity commonDrop = player.drop(new ItemStack(Items.DIRT, 1), false);
        helper.assertTrue(commonDrop != null, "C7: Common drop created");
        helper.assertTrue(commonDrop.getAge() == 0, "C7: Common drop has standard age 0: not -6000");
        helper.assertTrue(commonDrop.lifespan == 6000, "C7: Common drop has standard lifespan 6000 (5 min)");

        // Drop de outro jogador
        ItemEntity otherDrop = otherPlayer.drop(new ItemStack(Items.IRON_SWORD, 1), false);
        helper.assertTrue(otherDrop != null, "C7: Other player drop created");
        helper.assertTrue(otherDrop.getAge() == 0, "C7: Other player drop has standard age 0: not -6000");

        // Drop manual de Asauchi (não via quest)
        ItemEntity manualAsauchiDrop = player.drop(new ItemStack(ModItems.ASAUCHI.get(), 1), false);
        helper.assertTrue(manualAsauchiDrop != null, "C7: Manual drop created");
        helper.assertTrue(manualAsauchiDrop.getAge() == 0, "C7: Manual drop of Asauchi has standard age 0, rule strictly isolated to quest grant");

        player.discard();
        otherPlayer.discard();
        commonDrop.discard();
        otherDrop.discard();
        manualAsauchiDrop.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    /** Contrato 8: Falha/cancelamento de missão não deixa item com proteção inconsistente. */
    @GameTest(template = "empty")
    public static void contract8_questFailureOrResetDoesNotLeaveInconsistentProtection(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_C8_FailReset");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());

        // Estágio 0 (apenas introdução; boss nem spawnou nem foi derrotado)
        AABB area = player.getBoundingBox().inflate(6);
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(!p.isStarterAsauchiGranted(), "C8: Starter Asauchi NOT granted at stage 0");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "C8: No Asauchi dropped at stage 0");

        // Estágio 1 com retry pendente (boss desvinculado / desconexão)
        p.setEncounterStarted(false);
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(!p.isStarterAsauchiGranted(), "C8: Starter Asauchi NOT granted during retry");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "C8: No Asauchi dropped during retry");

        // Falha / cancelamento da missão
        data.getPlayerQuestData().failQuest(RukiaOpeningQuest.KEY);
        var failedProgress = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        helper.assertTrue(failedProgress != null && failedProgress.getStatus() == QuestStatus.FAILED, "C8: Quest status marked failed");
        helper.assertTrue(!failedProgress.isStarterAsauchiGranted(), "C8: Failed quest leaves no granted state");
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "C8: Dialogue during failed quest leaves zero ground items");

        rukia.discard();
        player.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }

    /** Contrato 9: Auditoria de Multiplayer — a pendência é por jogador; o claim de um não afeta o outro. */
    @GameTest(template = "empty")
    public static void contract9_multiplayerPendingIsolationAndOwnershipAudit(GameTestHelper helper) {
        setupEncounterGround(helper);
        var playerA = createShinigamiPlayer(helper, "P0_C9_Alice");
        var playerB = createShinigamiPlayer(helper, "P0_C9_Bob");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        playerA.setPos(rukia.position());
        playerB.setPos(helper.absolutePos(new BlockPos(3, 3, 1)).getCenter());

        // Preenche inventário de Alice com Terra
        for (int i = 0; i < 36; i++) {
            playerA.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }

        // Alice conclui MAIN-SUB-01
        QuestService.startQuest(playerA, RukiaOpeningQuest.KEY, rukia);
        var dataA = PlayerCapability.get(playerA).orElseThrow(() -> new IllegalStateException("Missing Alice capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
        var pA = dataA.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        pA.setStoryTargetUuid(rukia.getUUID());
        pA.setEncounterStarted(true);
        QuestService.incrementObjective(playerA, dataA, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(playerA, dataA, RukiaOpeningQuest.KEY, q, 1, 1);

        AABB area = playerA.getBoundingBox().inflate(6);
        RukiaOpeningQuest.dialogue(playerA, rukia);
        QuestService.claimReward(playerA, RukiaOpeningQuest.KEY, -1);

        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "C9: No Asauchi ItemEntity exists for Bob to pick up");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, pA), "C9: Alice has her Asauchi pending");
        helper.assertTrue(!pA.isStarterAsauchiGranted(), "C9: Alice flag false while full");

        // 1. Bob (sem a missão) não tem pendência e seu claim não pega a de Alice
        var dataB = PlayerCapability.get(playerB).orElseThrow(() -> new IllegalStateException("Missing Bob capability"));
        helper.assertTrue(dataB.getResources().getTrainingPoints() == 0, "C9: Bob starts with 0 SP");
        helper.assertTrue(dataB.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY) == null, "C9: Bob has not started MAIN-SUB-01");
        QuestService.claimReward(playerB, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(playerB.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "C9: Bob claim delivers nothing");
        helper.assertTrue(dataB.getResources().getTrainingPoints() == 0, "C9: Bob SP remains 0");
        helper.assertTrue(!dataB.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "C9: Bob quest remains uncompleted");
        helper.assertTrue(RukiaOpeningQuest.hasPendingStarterAsauchi(q, pA), "C9: Alice pending unaffected by Bob claim");

        // 2. Alice libera um slot e faz o claim: exatamente 1; Bob continua com 0
        playerA.getInventory().setItem(0, ItemStack.EMPTY);
        QuestService.claimReward(playerA, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(pA.isStarterAsauchiGranted(), "C9: Alice flag true after claim");
        helper.assertTrue(playerA.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "C9: Alice holds exactly 1 Asauchi");
        helper.assertTrue(playerB.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "C9: Bob still holds 0 Asauchi");

        // 3. Propriedade: a flag é por jogador. Alice larga a espada e Bob a recolhe (drop comum, sem regra especial);
        // isso não devolve a pendência a Alice nem dá progresso a Bob.
        playerA.getInventory().setItem(0, ItemStack.EMPTY);
        for (int i = 0; i < 36; i++) {
            if (playerA.getInventory().getItem(i).is(ModItems.ASAUCHI.get())) playerA.getInventory().setItem(i, ItemStack.EMPTY);
        }
        ItemEntity manualDrop = playerA.drop(new ItemStack(ModItems.ASAUCHI.get(), 1), false);
        helper.assertTrue(manualDrop != null, "C9: Manual drop created");
        manualDrop.setNoPickUpDelay();
        manualDrop.playerTouch(playerB);
        helper.assertTrue(playerB.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "C9: Bob collected the manually dropped sword");
        helper.assertTrue(!dataB.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "C9: Bob quest still uncompleted after pickup");
        helper.assertTrue(dataB.getResources().getTrainingPoints() == 0, "C9: Bob SP remains 0 after pickup");
        helper.assertTrue(pA.isStarterAsauchiGranted(), "C9: Alice flag stays true");
        helper.assertTrue(!RukiaOpeningQuest.hasPendingStarterAsauchi(q, pA), "C9: Alice has nothing pending again");

        // Rediálogo e claim de Alice: delta zero (não ganha segunda espada)
        RukiaOpeningQuest.dialogue(playerA, rukia);
        QuestService.claimReward(playerA, RukiaOpeningQuest.KEY, -1);
        helper.assertTrue(playerA.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "C9: Redialogue and claim delta 0 for Alice");

        rukia.discard();
        playerA.discard();
        playerB.discard();
        manualDrop.discard();
        discardLooseAsauchi(helper);
        helper.succeed();
    }
}
