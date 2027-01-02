package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.*;
import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.StorySite;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.events.QuestEvents;
import com.bleachmod.server.world.BleachDimensions;
import com.bleachmod.server.world.DangaiPassageService;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * MAIN-SUB-08, Dangai version. Forge's fake players cannot change dimension, so these tests swap the teleport for a
 * model that moves the fake player's level and position, and index the sites in a private KarakuraSites.
 * Not covered: the History Mode arrival itself (the map manifest is only loaded in a History Mode world); its ground
 * search, {@link DangaiPassageService#findSafe}, is tested with a fake predicate.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class DangaiPassageGameTests {
    private static final String KEY = "shinigami_substitute:10";
    private static final BlockPos TEST_CORRIDOR = new BlockPos(4000, 64, 4000);

    // ---- activation ----

    @GameTest(template = "empty")
    public static void pendingLeavesOnlyWithUndergroundCorridorAndEntry(GameTestHelper helper) throws Exception {
        try (var env = new Env(helper)) {
            helper.assertTrue(env.server.getLevel(BleachDimensions.DANGAI) != null, "bleachmod:dangai is missing in this world");
            env.clearUrahara();
            Path root = env.newRoot();
            helper.assertTrue(pending(root), "Fresh catalog is not pending");

            // No underground: nothing is created and the entry is never written.
            var written = new HashSet<String>();
            boolean ready = DangaiPassageService.activate(env.server, env.sites, TEST_CORRIDOR, (k, entry) -> written.add(k));
            helper.assertTrue(!ready && written.isEmpty() && DangaiPassageService.route(env.sites).isEmpty()
                    && env.sites.site(StorySite.DANGAI).isEmpty(), "Activated without the shop underground");
            helper.assertTrue(pending(root), "Mission left pending before anything existed");

            // Underground present: Urahara (once), the corridor and then the entry.
            env.putUnderground();
            ready = DangaiPassageService.activate(env.server, env.sites, TEST_CORRIDOR, (k, entry) -> {
                helper.assertTrue(entry.get("mode").getAsString().equals("dangai"), "Entry is not the dangai mode");
                helper.assertTrue(DangaiPassageService.route(env.sites).isPresent() && env.urahara() == 1,
                        "The entry was written before the corridor and Urahara existed");
                try { Files.writeString(root.resolve("campaign_sites.json"), "{\"" + k + "\":" + entry + "}"); }
                catch (IOException e) { throw new IllegalStateException(e); }
                return true;
            });
            helper.assertTrue(ready && env.urahara() == 1, "Activation did not finish");
            helper.assertTrue(!pending(root) && QuestRegistry.prepare(root).sites().get(KEY) instanceof CampaignSites.DangaiPassage,
                    "Pending stayed after the entry was written");
            DangaiPassageService.activate(env.server, env.sites, TEST_CORRIDOR, (k, entry) -> true);
            helper.assertTrue(env.urahara() == 1, "A second activation duplicated the indexed Urahara");
        }
        helper.succeed();
    }

    // ---- the run ----

    @GameTest(template = "empty")
    public static void fullRunInTheNormalWorldCompletesTheMissionAndTheSaga(GameTestHelper helper) throws Exception {
        try (var env = new Env(helper).withCorridor()) {
            var player = env.player();
            var quests = player.data.getPlayerQuestData();
            var npc = env.passageNpc();
            player.setPos(npc.position());
            helper.assertTrue(player.data.getCharacter().getPersonalEra() == 1, "The era started above 1");
            QuestService.startQuest(player, KEY, npc);
            var progress = quests.getProgress(KEY);
            CampaignMission.begin(player, QuestRegistry.getQuest(KEY), npc.getId());
            var route = DangaiPassageService.route(env.sites).orElseThrow();
            helper.assertTrue(progress.isEncounterStarted() && CampaignActivities.isRunning(player)
                    && player.level().dimension() == BleachDimensions.DANGAI
                    && player.blockPosition().distManhattan(route.entry()) <= 1, "Talking to Urahara did not send the player to the entry");
            // Points are ordered: standing at the third before the first counts for nothing.
            player.at(route.points().get(2).pos());
            CampaignActivities.tick(player);
            helper.assertTrue(CampaignActivities.isRunning(player) && !quests.isCompleted(KEY), "A skipped checkpoint advanced the run");
            for (var point : route.points()) {
                helper.assertTrue(!quests.isCompleted(KEY), "The mission finished before the exit gate");
                player.at(point.pos());
                CampaignActivities.tick(player);
            }
            helper.assertTrue(quests.isCompleted(KEY) && !CampaignActivities.isRunning(player) && !progress.isEncounterStarted(),
                    "Reaching the exit gate did not complete the mission");
            helper.assertTrue(player.level().dimension() == BleachDimensions.DANGAI
                    && player.blockPosition().distManhattan(route.arrival()) <= 1, "The player did not arrive on the provisional platform");
            helper.assertTrue(player.data.getCharacter().getPersonalEra() == 2, "Closing the saga did not advance the era");
            // The platform is a place to stay: upkeep must not throw the player out.
            DangaiPassageService.tickPlayer(player);
            helper.assertTrue(player.level().dimension() == BleachDimensions.DANGAI, "The platform expelled a player who had completed the mission");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void returnGateLeadsToTheUndergroundOrTheRespawn(GameTestHelper helper) throws Exception {
        // With the underground: walking into the frame and right clicking both return to the Senkaimon.
        try (var env = new Env(helper).withCorridor().withUnderground()) {
            var player = env.player();
            env.finishRun(player);
            var route = DangaiPassageService.route(env.sites).orElseThrow();
            player.at(route.returnGate());
            DangaiPassageService.tickPlayer(player);
            helper.assertTrue(player.level().dimension() == Level.OVERWORLD && player.blockPosition().distManhattan(env.gate) <= 6,
                    "The return gate did not lead to the underground Senkaimon");
            player.back(env.server.getLevel(BleachDimensions.DANGAI), route.arrival());
            helper.assertTrue(CampaignActivities.useBlock(player, route.returnGate()) && player.level().dimension() == Level.OVERWORLD
                    && player.blockPosition().distManhattan(env.gate) <= 6, "Right clicking the gate did not return the player");
        }
        // Without it: the respawn (world spawn for a player with no bed).
        try (var env = new Env(helper).withCorridor()) {
            var player = env.player();
            env.finishRun(player);
            var route = DangaiPassageService.route(env.sites).orElseThrow();
            player.at(route.returnGate());
            DangaiPassageService.tickPlayer(player);
            var spawn = env.server.overworld().getSharedSpawnPos();
            helper.assertTrue(player.level().dimension() == Level.OVERWORLD
                    && Math.abs(player.blockPosition().getX() - spawn.getX()) <= 3 && Math.abs(player.blockPosition().getZ() - spawn.getZ()) <= 3,
                    "Without an underground the return gate did not lead to the respawn: " + player.blockPosition());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deathInTheDangaiClearsTheRunAndAllowsAnotherTry(GameTestHelper helper) throws Exception {
        try (var env = new Env(helper).withCorridor().withUnderground()) {
            var player = env.player();
            var quests = player.data.getPlayerQuestData();
            var npc = env.passageNpc();
            player.setPos(npc.position());
            QuestService.startQuest(player, KEY, npc);
            var progress = quests.getProgress(KEY);
            CampaignMission.begin(player, QuestRegistry.getQuest(KEY), npc.getId());
            helper.assertTrue(CampaignActivities.isRunning(player) && player.level().dimension() == BleachDimensions.DANGAI, "The run did not start");
            QuestEvents.handlePlayerQuestFailure(player);
            helper.assertTrue(!CampaignActivities.isRunning(player) && !progress.isEncounterStarted() && quests.isAccepted(KEY)
                    && !quests.isCompleted(KEY), "Dying in the Dangai left the run or lost the mission");
            // A player still in the corridor with no run (e.g. a failed run) is taken out by the upkeep.
            DangaiPassageService.tickPlayer(player);
            helper.assertTrue(player.level().dimension() == Level.OVERWORLD, "A stranded player stayed in the corridor");
            player.setPos(npc.position());
            CampaignMission.begin(player, QuestRegistry.getQuest(KEY), npc.getId());
            helper.assertTrue(CampaignActivities.isRunning(player) && progress.isEncounterStarted(), "The mission cannot be tried again");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void loginInTheDangaiWithoutARunLeavesIt(GameTestHelper helper) throws Exception {
        try (var env = new Env(helper).withCorridor().withUnderground()) {
            var player = env.player();
            var route = DangaiPassageService.route(env.sites).orElseThrow();
            player.back(env.server.getLevel(BleachDimensions.DANGAI), route.points().get(1).pos());
            DangaiPassageService.onLogin(new PlayerEvent.PlayerLoggedInEvent(player));
            helper.assertTrue(player.level().dimension() == Level.OVERWORLD && player.blockPosition().distManhattan(env.gate) <= 6,
                    "Logging in inside the Dangai did not lead to the underground");
            // A live run keeps the player in the corridor.
            var npc = env.passageNpc();
            player.setPos(npc.position());
            QuestService.startQuest(player, KEY, npc);
            CampaignMission.begin(player, QuestRegistry.getQuest(KEY), npc.getId());
            DangaiPassageService.onLogin(new PlayerEvent.PlayerLoggedInEvent(player));
            helper.assertTrue(CampaignActivities.isRunning(player) && player.level().dimension() == BleachDimensions.DANGAI,
                    "The login hook removed a player in a live run");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void peacefulDoesNotBlockTheExpedition(GameTestHelper helper) throws Exception {
        var server = helper.getLevel().getServer();
        Difficulty original = server.getWorldData().getDifficulty();
        try (var env = new Env(helper).withCorridor()) {
            server.setDifficulty(Difficulty.PEACEFUL, true);
            var player = env.player();
            var npc = env.passageNpc();
            player.setPos(npc.position());
            QuestService.startQuest(player, KEY, npc);
            var quest = QuestRegistry.getQuest(KEY);
            helper.assertTrue(!MissionDifficultyService.blockedByPeaceful(player, quest), "The expedition counts as a combat mission");
            CampaignMission.begin(player, quest, npc.getId());
            helper.assertTrue(CampaignActivities.isRunning(player), "Peaceful blocked the expedition");
            helper.assertTrue(!MissionDifficultyService.interruptIfPeaceful(player) && CampaignActivities.isRunning(player),
                    "Peaceful paused the expedition");
        } finally {
            server.setDifficulty(original, true);
        }
        helper.succeed();
    }

    // ---- compatibility and pure parts ----

    @GameTest(template = "empty")
    public static void authoredPassageKeepsWorkingNextToTheDangaiMode(GameTestHelper helper) throws Exception {
        Path root = Path.of("qa-campaign-sites", UUID.randomUUID().toString());
        Files.createDirectories(root);
        StoryQuestDefaults.writeIfMissing(root);
        Files.writeString(root.resolve("campaign_sites.json"), "{\"" + KEY + "\":{\"points\":[[10,64,10,1],[20,64,20,1]],"
                + "\"arrival\":[30,64,30],\"return_gate\":[31,64,30],\"return_arrival\":[0,64,0]}}");
        var passage = QuestRegistry.prepare(root).sites().get(KEY);
        helper.assertTrue(passage instanceof CampaignSites.Passage p && p.points().size() == 2 && p.arrival().equals(new BlockPos(30, 64, 30))
                && p.returnGate().equals(new BlockPos(31, 64, 30)), "The authored passage changed shape");
        Files.writeString(root.resolve("campaign_sites.json"), "{\"" + KEY + "\":{\"mode\":\"dangai\"}}");
        helper.assertTrue(QuestRegistry.prepare(root).sites().get(KEY) instanceof CampaignSites.DangaiPassage, "mode dangai was not read");
        Files.writeString(root.resolve("campaign_sites.json"), "{\"" + KEY + "\":{\"mode\":\"elsewhere\"}}");
        try { QuestRegistry.prepare(root); throw new AssertionError("An unknown mode was accepted"); }
        catch (IOException expected) { /* rejected as a whole, like any malformed entry */ }

        // The authored passage still needs the Soul Society dimension and does not touch the corridor.
        try (var env = new Env(helper).withCorridor()) {
            Files.writeString(root.resolve("campaign_sites.json"), "{\"" + KEY + "\":{\"points\":[[10,64,10,1],[20,64,20,1]],"
                    + "\"arrival\":[30,64,30],\"return_gate\":[31,64,30],\"return_arrival\":[0,64,0]}}");
            QuestRegistry.installServer(QuestRegistry.prepare(root));
            var player = new Traveller(helper.getLevel());
            var npc = env.passageNpc();
            player.setPos(npc.position());
            QuestService.startQuest(player, KEY, npc);
            CampaignMission.begin(player, QuestRegistry.getQuest(KEY), npc.getId());
            helper.assertTrue(!CampaignActivities.isRunning(player) && player.level().dimension() == Level.OVERWORLD,
                    "The authored passage ran without a Soul Society");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void arrivalSearchAndRouteRequirementsArePure(GameTestHelper helper) {
        BlockPos base = new BlockPos(100, 64, 100);
        helper.assertTrue(DangaiPassageService.findSafe(base, 0, 6, 3, 6, p -> true).orElse(null).equals(base), "A safe spawn must be used as is");
        BlockPos only = base.offset(3, 2, -1);
        helper.assertTrue(only.equals(DangaiPassageService.findSafe(base, 0, 6, 3, 6, p -> p.equals(only)).orElse(null)),
                "Nearby safe ground was not found");
        BlockPos near = base.offset(1, 0, 0), far = base.offset(5, 0, 0);
        helper.assertTrue(near.equals(DangaiPassageService.findSafe(base, 0, 6, 3, 6, p -> p.equals(near) || p.equals(far)).orElse(null)),
                "The nearest ground was not preferred");
        helper.assertTrue(DangaiPassageService.findSafe(base, 0, 6, 3, 6, p -> p.equals(base.offset(9, 0, 0))).isEmpty(), "Ground beyond the radius was used");
        helper.assertTrue(DangaiPassageService.findSafe(base, 2, 6, 1, 1, p -> p.distManhattan(base) <= 1).isEmpty(), "The minimum radius was ignored");

        var sites = new KarakuraSites();
        helper.assertTrue(DangaiPassageService.route(sites).isEmpty(), "A route exists with no corridor");
        sites.put(StorySite.DANGAI, BleachDimensions.DANGAI, TEST_CORRIDOR, Map.of("entry", TEST_CORRIDOR), false);
        helper.assertTrue(DangaiPassageService.route(sites).isEmpty(), "A route exists with markers missing");
        helper.succeed();
    }

    // ---- fixture ----

    /** A fake player with a model teleport. {@code data} is its capability. */
    private static final class Traveller extends FakePlayer {
        final PlayerData data;

        Traveller(ServerLevel level) {
            super(level, new GameProfile(UUID.randomUUID(), "DangaiQA"));
            data = PlayerCapability.get(this).orElseThrow(() -> new IllegalStateException("Missing capability"));
            data.initializeShinigami();
            data.getPlayerQuestData().completeQuest("shinigami_substitute:8");
            data.getPlayerQuestData().completeQuest("shinigami_substitute:9");
        }

        void at(BlockPos pos) { setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5); }

        void back(ServerLevel level, BlockPos pos) { setLevel(level); at(pos); }

        void relocate(ServerLevel level, net.minecraft.world.phys.Vec3 where) { setLevel(level); setPos(where); }
    }

    private static boolean pending(Path root) throws IOException {
        return !QuestRegistry.prepare(root).quests().get(KEY).getStory().pendingContent().isBlank();
    }

    private static final class Env implements AutoCloseable {
        final GameTestHelper helper;
        final net.minecraft.server.MinecraftServer server;
        final KarakuraSites sites = new KarakuraSites();
        final BlockPos gate, ladder;
        final QuestRegistry.Snapshot restore;
        final java.util.List<QuestNpcEntity> npcs = new java.util.ArrayList<>();

        Env(GameTestHelper helper) throws IOException {
            this.helper = helper;
            this.server = helper.getLevel().getServer();
            this.restore = QuestRegistry.prepare(server);
            this.gate = helper.absolutePos(new BlockPos(3, 2, 3));
            this.ladder = helper.absolutePos(new BlockPos(9, 2, 3));
            for (int x = -4; x <= 14; x++) for (int z = -4; z <= 14; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                for (int y = 2; y <= 6; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            }
            DangaiPassageService.useForTest((player, level, at, yaw) -> ((Traveller) player).relocate(level, at), sites);
        }

        Env withCorridor() {
            helper.assertTrue(DangaiPassageService.ensureCorridor(server, sites, TEST_CORRIDOR), "The Dangai corridor could not be placed");
            return this;
        }

        Env withUnderground() { putUnderground(); return this; }

        void putUnderground() {
            sites.put(StorySite.URAHARA_UNDERGROUND, Level.OVERWORLD, gate.offset(-3, -2, -3),
                    Map.of("senkaimon", gate, "ladder_bottom", ladder), false);
        }

        /** A config that makes the 08 a dangai mission, installed for the test. */
        Path newRoot() throws IOException {
            Path root = Path.of("qa-campaign-sites", UUID.randomUUID().toString());
            Files.createDirectories(root);
            StoryQuestDefaults.writeIfMissing(root);
            return root;
        }

        Traveller player() throws IOException {
            Path root = newRoot();
            Files.writeString(root.resolve("campaign_sites.json"), JsonParser.parseString("{\"" + KEY + "\":{\"mode\":\"dangai\"}}").toString());
            QuestRegistry.installServer(QuestRegistry.prepare(root));
            return new Traveller(helper.getLevel());
        }

        QuestNpcEntity passageNpc() {
            var npc = ModEntities.NPC_URAHARA.get().create(helper.getLevel());
            var pos = helper.absolutePos(new BlockPos(1, 2, 9));
            npc.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
            npc.setQuestContext(DangaiPassageService.URAHARA_CONTEXT);
            helper.getLevel().addFreshEntity(npc);
            npcs.add(npc);
            return npc;
        }

        /** Runs the whole mission: Urahara, corridor points, arrival. */
        void finishRun(Traveller player) {
            var npc = passageNpc();
            player.setPos(npc.position());
            QuestService.startQuest(player, KEY, npc);
            CampaignMission.begin(player, QuestRegistry.getQuest(KEY), npc.getId());
            for (var point : DangaiPassageService.route(sites).orElseThrow().points()) {
                player.at(point.pos());
                CampaignActivities.tick(player);
            }
            helper.assertTrue(player.data.getPlayerQuestData().isCompleted(KEY), "The fixture run did not complete");
        }

        /** Urahara entities of the passage context standing near the Senkaimon (indexed ones included). */
        int urahara() {
            Set<UUID> seen = new HashSet<>();
            var level = helper.getLevel();
            for (var npc : level.getEntitiesOfClass(QuestNpcEntity.class, new net.minecraft.world.phys.AABB(gate).inflate(12),
                    n -> n.getNpcId().equals("urahara") && n.getQuestContext().equals(DangaiPassageService.URAHARA_CONTEXT))) seen.add(npc.getUUID());
            return seen.size();
        }

        /** Removes any Urahara of the passage context left in the index by earlier tests. */
        void clearUrahara() {
            var index = QuestNpcLocations.get(server);
            QuestWaypoint stale;
            while ((stale = index.resolveContext("urahara", DangaiPassageService.URAHARA_CONTEXT, Level.OVERWORLD.location(), null,
                    gate.getX(), gate.getY(), gate.getZ())) != null) {
                if (helper.getLevel().getEntity(stale.entityId()) instanceof QuestNpcEntity old) old.discard();
                index.remove(stale.entityId(), stale.dimension());
            }
        }

        @Override public void close() {
            DangaiPassageService.useForTest(null, null);
            QuestRegistry.installServer(restore);
            for (var npc : npcs) npc.discard();
            var index = QuestNpcLocations.get(server);
            for (var npc : helper.getLevel().getEntitiesOfClass(QuestNpcEntity.class, new net.minecraft.world.phys.AABB(gate).inflate(12),
                    n -> n.getQuestContext().equals(DangaiPassageService.URAHARA_CONTEXT))) {
                npc.discard();
                index.remove(npc.getUUID(), Level.OVERWORLD.location());
            }
        }
    }
}
