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
import com.mojang.authlib.GameProfile;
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
        int droppedAfter = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).size();

        // Exact delta assertions: zero new items in inventory and zero new dropped items
        int countAfterSecond = restoredPlayer.getInventory().countItem(ModItems.ASAUCHI.get());
        helper.assertTrue(countAfterSecond == countInitial, "Inventory Asauchi count delta must be 0 (no duplicate): " + countAfterSecond);
        helper.assertTrue(droppedAfter == droppedBefore, "World dropped Asauchi delta must be 0 (no dropped duplicate): " + (droppedAfter - droppedBefore));

        rukia.discard();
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

        // Add exact 250 SP, purchase Zanjutsu level 1 (costs exactly 100 SP)
        data.getResources().addTrainingPoints(250);
        boolean bought = data.getAttributes().purchase(AttributeData.ZANJUTSU, data.getResources());
        helper.assertTrue(bought, "Purchase of Zanjutsu rank 1 must succeed");
        int expectedSp = 150; // 250 - 100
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
        helper.assertTrue(respawnedData.getAttributes().level(AttributeData.ZANJUTSU) == expectedZanjutsu,
                "Zanjutsu rank must be exactly " + expectedZanjutsu + " after clone, got: " + respawnedData.getAttributes().level(AttributeData.ZANJUTSU));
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
        helper.assertTrue(omittedData.getAttributes().level(AttributeData.ZANJUTSU) == 0,
                "Omitted attributes tag must default safely to 0 without throwing");

        StoryQuestService.cleanup(player, RukiaOpeningQuest.KEY);
        rukia.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullInventoryDropsAsauchiSafely(GameTestHelper helper) {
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

        // Observe ItemEntity before dialogue in 6-block radius
        AABB area = player.getBoundingBox().inflate(6);
        int before = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area,
                e -> e.getItem().is(ModItems.ASAUCHI.get())).size();
        helper.assertTrue(before == 0, "No Asauchi ItemEntity must exist before dialogue");

        // Trigger dialogue with full inventory
        RukiaOpeningQuest.dialogue(player, rukia);

        // Verify ItemEntity was dropped in the world
        var droppedEntities = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area,
                e -> e.getItem().is(ModItems.ASAUCHI.get()));
        helper.assertTrue(droppedEntities.size() == 1,
                "Exactly 1 Asauchi ItemEntity must be dropped on ground, found: " + droppedEntities.size());

        ItemEntity dropped = droppedEntities.get(0);
        helper.assertTrue(dropped.getItem().getCount() == 1, "Dropped Asauchi stack count must be exactly 1");
        helper.assertTrue(dropped.getItem().is(ModItems.ASAUCHI.get()), "Dropped item must be ModItems.ASAUCHI");
        helper.assertTrue(p.isStarterAsauchiGranted(), "Sword marked granted upon drop");

        // Second dialogue call must be idempotent: no extra entity dropped
        RukiaOpeningQuest.dialogue(player, rukia);
        var droppedAfterSecond = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area,
                e -> e.getItem().is(ModItems.ASAUCHI.get()));
        helper.assertTrue(droppedAfterSecond.size() == 1,
                "Second dialogue call must not duplicate dropped Asauchi");

        rukia.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reproduceQuincyFormNormalizationToSealed(GameTestHelper helper) {
        // Lifecycle 1: Form normalization via ProgressionService.normalize
        var quincyPlayer = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "P0_QuincyNorm"));
        var data = PlayerCapability.get(quincyPlayer).orElseThrow(() -> new IllegalStateException("Missing capability"));
        data.initializeQuincy();

        data.getCharacter().setSelectedForm("quincy", "vollstandig");
        data.getCharacter().setActiveForm("quincy", "vollstandig");

        helper.assertTrue("quincy".equals(data.getCharacter().getRace()), "Race must be quincy");
        helper.assertTrue("vollstandig".equals(data.getCharacter().getActiveForm()), "Active form set before normalize");

        // ProgressionService.normalize validates registered forms in FormRegistry.
        // Because FormRegistry only knows 'shinigami', for quincy it returns null -> forces sealed.
        ProgressionService.normalize(data);

        helper.assertTrue("sealed".equals(data.getCharacter().getActiveForm()),
                "DIAGNOSTICO CONFIRMADO: normalize() forca activeForm para 'sealed' por falta de suporte racial no FormRegistry");
        helper.assertTrue("sealed".equals(data.getCharacter().getSelectedForm()),
                "DIAGNOSTICO CONFIRMADO: normalize() forca selectedForm para 'sealed'");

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

        // Diálogo final: entrega da Asauchi
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(data.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Quest completed");
        helper.assertTrue(p.isStarterAsauchiGranted(), "Starter Asauchi marked granted");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Player holds exactly 1 Asauchi");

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
        helper.assertTrue(reopenedData.getResources().getTrainingPoints() == 150.0f, "SP balance (150.0) must survive disk restart");
        helper.assertTrue(reopenedPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Inventory Asauchi count must remain 1 after disk restart");

        // Repetir diálogo final na sessão reaberta: aferir contagem exata e delta zero
        var reopenedRukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        reopenedPlayer.setPos(reopenedRukia.position());
        reopenedProgress.setStoryTargetUuid(reopenedRukia.getUUID()); // Atualiza vínculo do NPC reaberto

        AABB area = reopenedPlayer.getBoundingBox().inflate(6);
        int droppedBefore = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).size();
        RukiaOpeningQuest.dialogue(reopenedPlayer, reopenedRukia);
        int droppedAfter = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).size();

        int countAfterSecond = reopenedPlayer.getInventory().countItem(ModItems.ASAUCHI.get());
        helper.assertTrue(countAfterSecond == 1, "Inventory Asauchi count must remain exactly 1 (delta 0), got: " + countAfterSecond);
        helper.assertTrue(droppedAfter == droppedBefore, "No duplicate Asauchi dropped in world on repeat dialogue (delta 0)");

        tempFile.delete();
        reopenedRukia.discard();
        reopenedPlayer.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void realDiskRestartWithFullInventoryPreservesGroundItemAndPreventsDuplication(GameTestHelper helper) {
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

        // Diálogo final com inventário cheio: deve dropar no chão
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(p.isStarterAsauchiGranted(), "Marked granted upon drop");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Inventory remains without Asauchi (was full)");

        var dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get()));
        helper.assertTrue(dropped.size() == 1, "Exactly 1 Asauchi ItemEntity dropped on ground");
        helper.assertTrue(dropped.get(0).getItem().getCount() == 1, "Dropped Asauchi stack count is 1");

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
        reopenedData.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY).setStoryTargetUuid(reopenedRukia.getUUID());

        // Repete o diálogo com inventário reaberto: não pode dropar outra espada nem alterar inventário
        RukiaOpeningQuest.dialogue(reopenedPlayer, reopenedRukia);
        var droppedAfterSecond = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get()));
        helper.assertTrue(droppedAfterSecond.size() == 1, "Still exactly 1 Asauchi on ground after repeat dialogue (delta 0)");
        helper.assertTrue(reopenedPlayer.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Inventory still 0 Asauchi");

        tempFile.delete();
        reopenedRukia.discard();
        reopenedPlayer.discard();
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

        QuestService.startQuest(playerA, RukiaOpeningQuest.KEY, rukia);
        QuestService.startQuest(playerB, RukiaOpeningQuest.KEY, rukia);

        var dataA = PlayerCapability.get(playerA).orElseThrow(() -> new IllegalStateException("Missing capability A"));
        var dataB = PlayerCapability.get(playerB).orElseThrow(() -> new IllegalStateException("Missing capability B"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);

        // Somente Player A avança e derrota o Hollow Boss
        var pA = dataA.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        var pB = dataB.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        pA.setStoryTargetUuid(rukia.getUUID());
        pA.setEncounterStarted(true);
        QuestService.incrementObjective(playerA, dataA, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(playerA, dataA, RukiaOpeningQuest.KEY, q, 1, 1);

        // Player A conclui diálogo final
        RukiaOpeningQuest.dialogue(playerA, rukia);

        // Verificação de isolamento estrito entre os dois jogadores
        helper.assertTrue(dataA.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Player A must have completed quest");
        helper.assertTrue(pA.isStarterAsauchiGranted(), "Player A must have received Asauchi flag");
        helper.assertTrue(playerA.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Player A must hold 1 Asauchi");

        helper.assertTrue(!dataB.getPlayerQuestData().isCompleted(RukiaOpeningQuest.KEY), "Player B must NOT have completed quest");
        helper.assertTrue(!pB.isStarterAsauchiGranted(), "Player B must NOT have received Asauchi flag");
        helper.assertTrue(RukiaOpeningQuest.stage(pB) == 0, "Player B must remain at Stage 0");
        helper.assertTrue(playerB.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Player B must hold 0 Asauchi");

        rukia.discard();
        playerA.discard();
        playerB.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dropLossDespawnAndCraftingRecoveryRoute(GameTestHelper helper) {
        setupEncounterGround(helper);
        var player = createShinigamiPlayer(helper, "P0_DropLoss");
        var rukia = spawnRukia(helper, new BlockPos(1, 3, 1), "karakura_inicio");
        player.setPos(rukia.position());

        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);

        // Preenche o inventário completamente para forçar drop no chão
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }

        // Avança para o estágio 2 (boss derrotado)
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);

        AABB area = player.getBoundingBox().inflate(6);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get())).isEmpty(),
                "No Asauchi dropped before dialogue");

        // Diálogo final: entrega com inventário cheio -> dropa no chão
        RukiaOpeningQuest.dialogue(player, rukia);
        helper.assertTrue(p.isStarterAsauchiGranted(), "Sword marked granted upon drop");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Inventory has 0 Asauchi (was full)");

        var droppedEntities = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get()));
        helper.assertTrue(droppedEntities.size() == 1, "Exactly 1 Asauchi ItemEntity dropped on ground");
        ItemEntity droppedAsauchi = droppedEntities.get(0);

        // Reprodução de perda do drop: simular despawn / destruição da entidade
        droppedAsauchi.discard();

        // Verificar que o chão não tem mais a espada
        var remainingAfterDespawn = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get()));
        helper.assertTrue(remainingAfterDespawn.isEmpty(), "Ground ItemEntity confirmed removed/despawned");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Player still has 0 Asauchi");

        // Repetir diálogo com Rukia após a perda do drop
        RukiaOpeningQuest.dialogue(player, rukia);

        // Idempotência preserva recompensa única: Rukia NÃO concede nova espada
        helper.assertTrue(p.isStarterAsauchiGranted(), "starterAsauchiGranted flag remains true");
        var afterRepeat = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(ModItems.ASAUCHI.get()));
        helper.assertTrue(afterRepeat.isEmpty(), "Rukia does not drop duplicate Asauchi after loss (delta 0)");
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 0, "Player inventory remains 0 Asauchi");

        // Verificação da rota de crafting da Asauchi
        var recipeLoc = new ResourceLocation("bleachmod", "asauchi");
        var recipeOpt = helper.getLevel().getRecipeManager().byKey(recipeLoc);
        helper.assertTrue(recipeOpt.isPresent(), "Crafting recipe 'bleachmod:asauchi' must be registered in RecipeManager");

        var recipe = recipeOpt.get();
        ItemStack crafted = recipe.getResultItem(helper.getLevel().registryAccess());
        helper.assertTrue(crafted.is(ModItems.ASAUCHI.get()), "Crafting recipe result must be ModItems.ASAUCHI");

        // Simula fabricação pelo jogador liberando 1 slot de terra
        player.getInventory().setItem(0, crafted);
        helper.assertTrue(player.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, "Crafted Asauchi successfully placed in inventory");

        // Comprovar que a Asauchi craftada permite pilotar mecânicas de Shinigami
        helper.assertTrue(com.bleachmod.common.compat.BetterCombatCompat.pilot(crafted), "Crafted Asauchi is valid weapon in BetterCombatCompat");
        helper.assertTrue(CharacterData.knownIdentity(data.getCharacter().getZanpakutoIdentity()), "Zanpakuto identity is valid");

        // Comprovar que MAIN-SUB-02 está desbloqueada e acessível
        var sub02Quest = QuestRegistry.getQuest("shinigami_substitute:2");
        helper.assertTrue(sub02Quest != null, "MAIN-SUB-02 quest must exist in registry");
        helper.assertTrue(QuestAvailabilityChecker.isVisible(data, sub02Quest), "MAIN-SUB-02 must be visible and unlocked for the player");

        rukia.discard();
        player.discard();
        helper.succeed();
    }
}
