package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.CampaignMission;
import com.bleachmod.common.quest.QuestNpcLocations;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestService;
import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.StoryLocations;
import com.bleachmod.common.world.StorySite;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.entity.StoryGrandFisherEntity;
import com.bleachmod.entity.StoryMenosEntity;
import com.bleachmod.server.events.CampaignNpcEvents;
import com.bleachmod.server.world.CemeteryGeneration;
import com.bleachmod.server.world.SitePlacer;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.UUID;

/**
 * The cemetery of mission 5 and the NPCs that offer missions 5, 06B and 07: lazy placement, no duplicates, the
 * fallbacks, and the Grand Fisher mission from the cemetery's Rukia to the boss kill. Every test builds its own
 * {@link KarakuraSites} and works far from the other tests' structures.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class CemeteryAndCampaignNpcGameTests {
    private static final String GRAND_FISHER = CampaignNpcEvents.GRAND_FISHER;

    // ---- fixtures ----------------------------------------------------------------------------------------------
    private static PlayerData data(FakePlayer p) {
        return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));
    }

    /** A shinigami that has finished the opening missions up to and including {@code completedThrough}. */
    private static FakePlayer player(GameTestHelper h, int completedThrough) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "CampaignNpcQA"));
        data(p).initializeShinigami();
        for (int i = 1; i <= completedThrough; i++) data(p).getPlayerQuestData().completeQuest("shinigami_substitute:" + i);
        p.setPos(h.absolutePos(new BlockPos(1, 2, 1)).getX() + .5, h.absolutePos(new BlockPos(1, 2, 1)).getY(),
                h.absolutePos(new BlockPos(1, 2, 1)).getZ() + .5);
        return p;
    }

    /** Removes every indexed NPC of the context (earlier tests may have leaked one) so dedupe starts clean. */
    private static void clear(GameTestHelper h, String npcId, String context) {
        var index = QuestNpcLocations.get(h.getLevel().getServer());
        for (int guard = 0; guard < 64; guard++) {
            var found = index.resolveContext(npcId, context, Level.OVERWORLD.location(), null, 0, 0, 0);
            if (found == null) return;
            Entity entity = h.getLevel().getEntity(found.entityId());
            if (entity != null) entity.discard();
            index.remove(found.entityId(), found.dimension());
        }
    }

    /**
     * An NPC placed in a chunk loaded this very tick stays invisible to entity lookups until the chunk's pending promotion
     * runs. When the index knows such an NPC, finish that work first; one that never shows up is still counted as missing.
     */
    private static void revealIndexed(GameTestHelper h, String npcId, String context) {
        var level = h.getLevel();
        var indexed = QuestNpcLocations.get(level.getServer()).resolveContext(npcId, context, Level.OVERWORLD.location(), null, 0, 0, 0);
        if (indexed == null) return;
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(10);
        while (level.getEntity(indexed.entityId()) == null && System.nanoTime() < deadline) {
            if (!level.getChunkSource().pollTask()) java.util.concurrent.locks.LockSupport.parkNanos(100_000L);
        }
    }

    private static ArrayList<QuestNpcEntity> npcs(GameTestHelper h, String npcId, String context) {
        revealIndexed(h, npcId, context);
        var list = new ArrayList<QuestNpcEntity>();
        for (var e : h.getLevel().getAllEntities()) {
            if (e instanceof QuestNpcEntity npc && npc.isAlive() && npcId.equals(npc.getNpcId())
                    && context.equals(npc.getQuestContext())) list.add(npc);
        }
        return list;
    }

    /** Ground level (first free block) of a far column, loading its chunk. */
    private static int groundY(GameTestHelper h, int x, int z) {
        h.getLevel().getChunk(x >> 4, z >> 4);
        return h.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /** The GameTest world has no terrain: lay a stone floor (y 64) over the box so NPCs and bosses have ground. */
    private static void floor(GameTestHelper h, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++)
            h.getLevel().setBlock(new BlockPos(x, 64, z), Blocks.STONE.defaultBlockState(), 2);
    }

    /** Removes everything natural above the stone floor (y 64) inside the box. */
    private static void openSky(GameTestHelper h, int x0, int z0, int x1, int z1) {
        var level = h.getLevel();
        var air = Blocks.AIR.defaultBlockState();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            level.getChunk(x >> 4, z >> 4);
            for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1; y > 64; y--) {
                var pos = new BlockPos(x, y, z);
                if (!level.getBlockState(pos).isAir()) level.setBlock(pos, air, 2);
            }
        }
    }

    /** Moves the player to a floored remote spot, so "near the player" has ground to search. */
    private static void remote(FakePlayer p, GameTestHelper h, int x, int z) {
        floor(h, x - 40, z - 40, x + 40, z + 40);
        // The world seed is random per test world: natural hills, trees or water above the floor would hide it from the heightmap.
        var air = Blocks.AIR.defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(x - 30, 65, z - 30, x + 30, 100, z + 30)) {
            if (!h.getLevel().getBlockState(pos).isAir()) h.getLevel().setBlock(pos, air, 2);
        }
        p.setPos(x + .5, 65, z + .5);
    }

    /** Places the cemetery template on far natural ground and records it in the given index. */
    private static BlockPos placeCemetery(GameTestHelper h, KarakuraSites sites, int x, int z) {
        floor(h, x - 30, z - 30, x + 54, z + 54);
        BlockPos origin = new BlockPos(x, groundY(h, x, z) - 1, z);
        var result = SitePlacer.placeFixed(h.getLevel(), StorySite.CEMETERY, origin);
        h.assertTrue(result != null, "The cemetery template did not place");
        sites.put(StorySite.CEMETERY, Level.OVERWORLD, result.origin(), result.markers(), false);
        return origin;
    }

    private static void cleanUp(GameTestHelper h, FakePlayer player) {
        for (var e : h.getLevel().getAllEntities()) {
            var tag = e.getPersistentData();
            if (tag.hasUUID(Reference.TAG_QUEST_OWNER) && player.getUUID().equals(tag.getUUID(Reference.TAG_QUEST_OWNER))) e.discard();
        }
    }

    // ---- the cemetery ------------------------------------------------------------------------------------------
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void placedCemeteryRecordsEveryMarkerAndClearsThem(GameTestHelper h) {
        var sites = new KarakuraSites();
        BlockPos origin = placeCemetery(h, sites, 21000, 21000);
        var site = sites.site(StorySite.CEMETERY).orElse(null);
        h.assertTrue(site != null && origin.equals(site.origin()), "The cemetery is not in the index");
        for (String name : StorySite.CEMETERY.requiredMarkers()) {
            var pos = site.marker(name).orElse(null);
            h.assertTrue(pos != null, "Marker not recorded: " + name);
            h.assertTrue(h.getLevel().getBlockState(pos).isAir(), "Marker block was not removed: " + name);
        }
        h.assertTrue(StoryLocations.locate("karakura_cemiterio", sites)
                .equals(site.globalMarker("npc:rukia")), "karakura_cemiterio must resolve to the npc:rukia marker");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void ensureCemeteryPlacesOnceInTheRingOrBacksOff(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var sites = new KarakuraSites();
        BlockPos anchor = new BlockPos(30000, 70, 30000);
        sites.setAnchor(anchor);
        var first = CemeteryGeneration.ensureCemetery(server, sites, anchor);
        long now = server.overworld().getGameTime();
        if (first.isPresent()) {
            var site = first.get();
            double distance = Math.sqrt(site.origin().distSqr(new BlockPos(anchor.getX(), site.origin().getY(), anchor.getZ())));
            // The ring is 250..400 around the chosen spot; the placer may shift it by its search radius and half the template.
            h.assertTrue(distance >= CemeteryGeneration.MIN_DISTANCE - 40 && distance <= CemeteryGeneration.MAX_DISTANCE + 40,
                    "The cemetery is " + distance + " blocks from the anchor");
            for (String name : StorySite.CEMETERY.requiredMarkers()) h.assertTrue(site.marker(name).isPresent(), "Marker not recorded: " + name);
            var again = CemeteryGeneration.ensureCemetery(server, sites, anchor);
            h.assertTrue(again.isPresent() && again.get().origin().equals(site.origin()), "A second call placed a second cemetery");
        } else {
            h.assertTrue(sites.attempts(StorySite.CEMETERY) == 1 && !sites.canAttempt(StorySite.CEMETERY, now),
                    "A failed search must be counted and wait before retrying");
            h.assertTrue(CemeteryGeneration.ensureCemetery(server, sites, anchor).isEmpty() && sites.attempts(StorySite.CEMETERY) == 1,
                    "A search during the retry delay must not run");
        }
        h.succeed();
    }

    // ---- Rukia (mission 5) -------------------------------------------------------------------------------------
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void rukiaStandsAtTheCemeteryMarkerOnceMissionFourIsDoneWithoutDuplicates(GameTestHelper h) {
        clear(h, "rukia", "karakura_cemiterio");
        var sites = new KarakuraSites();
        sites.setAnchor(h.absolutePos(BlockPos.ZERO));
        BlockPos origin = placeCemetery(h, sites, 21200, 21000);
        BlockPos marker = sites.marker(StorySite.CEMETERY, "npc:rukia").orElseThrow();
        var early = player(h, 3);
        CampaignNpcEvents.provision(early, sites);
        h.assertTrue(npcs(h, "rukia", "karakura_cemiterio").isEmpty(), "Rukia appeared before mission 4 was done");

        var player = player(h, 4);
        CampaignNpcEvents.provision(player, sites);
        CampaignNpcEvents.provision(player, sites);
        CampaignNpcEvents.provision(player, sites);
        var found = npcs(h, "rukia", "karakura_cemiterio");
        h.assertTrue(found.size() == 1, "Expected one cemetery Rukia, found " + found.size());
        h.assertTrue(found.get(0).position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(marker)) <= 4,
                "Rukia is not at the npc:rukia marker: " + found.get(0).blockPosition() + " vs " + marker);
        found.get(0).discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void missionFiveRunsFromTheCemeteryRukiaToTheGrandFisherKill(GameTestHelper h) {
        clear(h, "rukia", "karakura_cemiterio");
        var sites = new KarakuraSites();
        sites.setAnchor(h.absolutePos(BlockPos.ZERO));
        placeCemetery(h, sites, 21400, 21000);
        var player = player(h, 4);
        CampaignNpcEvents.provision(player, sites);
        var rukia = npcs(h, "rukia", "karakura_cemiterio").get(0);
        player.setPos(rukia.position());

        var quest = QuestRegistry.getQuest(GRAND_FISHER);
        var quests = data(player).getPlayerQuestData();
        QuestService.startQuest(player, GRAND_FISHER, rukia);
        CampaignMission.begin(player, quest, rukia.getId());
        var progress = quests.getProgress(GRAND_FISHER);
        h.assertTrue(progress != null && progress.isEncounterStarted() && progress.getObjectiveProgress(0) == 1,
                "NPC_START at the cemetery Rukia did not begin the encounter");
        StoryGrandFisherEntity boss = null;
        for (var e : h.getLevel().getAllEntities()) {
            if (e instanceof StoryGrandFisherEntity fisher && fisher.isAlive() && fisher.getPersistentData().hasUUID(Reference.TAG_QUEST_OWNER)
                    && player.getUUID().equals(fisher.getPersistentData().getUUID(Reference.TAG_QUEST_OWNER))) boss = fisher;
        }
        h.assertTrue(boss != null, "The Grand Fisher did not spawn around the cemetery Rukia");
        double distance = boss.position().distanceTo(rukia.position());
        h.assertTrue(distance >= 5 && distance <= 22, "The Grand Fisher spawned " + distance + " blocks from Rukia");
        boss.hurt(h.getLevel().damageSources().playerAttack(player), 100000);
        h.assertTrue(quests.isCompleted(GRAND_FISHER), "Killing the Grand Fisher did not complete mission 5");
        cleanUp(h, player);
        rukia.discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void oldSaveWithoutCemeteryGainsItWhenMissionFiveBecomesVisible(GameTestHelper h) {
        clear(h, "rukia", "karakura_cemiterio");
        var server = h.getLevel().getServer();
        var sites = new KarakuraSites(); // An old save: an anchor, no cemetery record.
        BlockPos anchor = new BlockPos(30600, 70, 30000);
        sites.setAnchor(anchor);
        h.assertTrue(sites.site(StorySite.CEMETERY).isEmpty(), "The fixture must start without a cemetery");
        var player = player(h, 4);
        remote(player, h, 23200, 21000);
        CampaignNpcEvents.provision(player, sites);
        var found = npcs(h, "rukia", "karakura_cemiterio");
        h.assertTrue(found.size() == 1, "Expected one Rukia for mission 5, found " + found.size());
        var site = sites.site(StorySite.CEMETERY).orElse(null);
        if (site != null) {
            h.assertTrue(found.get(0).position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(site.marker("npc:rukia").orElseThrow())) <= 4,
                    "A newly placed cemetery must hold Rukia");
        } else {
            // No buildable terrain: the attempt is counted and the arc does not stall (Rukia stands near the player).
            h.assertTrue(sites.attempts(StorySite.CEMETERY) == 1 && !sites.canAttempt(StorySite.CEMETERY, server.overworld().getGameTime()),
                    "The failed search was not recorded");
            h.assertTrue(found.get(0).position().distanceTo(player.position()) <= 40, "Fallback Rukia is not near the player");
        }
        found.get(0).discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void rukiaFallsBackToThePlayerWhenTheCemeteryCannotBePlaced(GameTestHelper h) {
        clear(h, "rukia", "karakura_cemiterio");
        var sites = new KarakuraSites();
        sites.setAnchor(new BlockPos(30000, 70, 30600));
        sites.markAttemptFailed(StorySite.CEMETERY, h.getLevel().getGameTime());
        var player = player(h, 4);
        remote(player, h, 23000, 21000);
        CampaignNpcEvents.provision(player, sites);
        var found = npcs(h, "rukia", "karakura_cemiterio");
        h.assertTrue(found.size() == 1 && found.get(0).position().distanceTo(player.position()) <= 40,
                "Without a cemetery Rukia must stand near the player");
        h.assertTrue(sites.site(StorySite.CEMETERY).isEmpty(), "The retry delay was ignored");
        found.get(0).discard();
        h.succeed();
    }

    /** Rukia's fallback and Yoruichi use the same ring around the player; neither may take the other's spot. */
    private static void rukiaAndYoruichiKeepTheirDistance(GameTestHelper h, boolean rukiaFirst, int x, int z) {
        clear(h, "rukia", "karakura_cemiterio");
        for (var e : h.getLevel().getEntitiesOfClass(QuestNpcEntity.class, new AABB(x - 60, 0, z - 60, x + 60, 320, z + 60))) e.discard();
        var sites = new KarakuraSites();
        sites.setAnchor(new BlockPos(30000, 70, 30600));
        sites.markAttemptFailed(StorySite.CEMETERY, h.getLevel().getGameTime());
        var player = player(h, 4);
        remote(player, h, x, z);
        if (rukiaFirst) CampaignNpcEvents.provision(player, sites);
        com.bleachmod.server.events.ShunpoMentorEvents.placeMentor(player);
        if (!rukiaFirst) CampaignNpcEvents.provision(player, sites);
        var rukia = npcs(h, "rukia", "karakura_cemiterio");
        var yoruichi = new ArrayList<QuestNpcEntity>();
        for (var e : h.getLevel().getEntitiesOfClass(QuestNpcEntity.class, new AABB(x - 60, 0, z - 60, x + 60, 320, z + 60))) {
            if (e.isAlive() && "yoruichi".equals(e.getNpcId())) yoruichi.add(e);
        }
        h.assertTrue(rukia.size() == 1 && yoruichi.size() == 1, "Expected one Rukia and one Yoruichi, got "
                + rukia.size() + " and " + yoruichi.size());
        double gap = rukia.get(0).position().distanceTo(yoruichi.get(0).position());
        h.assertTrue(gap >= QuestNpcEntity.MIN_SPACING, "Rukia and Yoruichi stand " + gap + " blocks apart");
        rukia.get(0).discard();
        yoruichi.get(0).discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void rukiaFallbackThenYoruichiKeepTheirDistance(GameTestHelper h) {
        rukiaAndYoruichiKeepTheirDistance(h, true, 23500, 21500);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void yoruichiThenRukiaFallbackKeepTheirDistance(GameTestHelper h) {
        rukiaAndYoruichiKeepTheirDistance(h, false, 24500, 21500);
    }

    // ---- Uryu (06B) and Kon (07) ------------------------------------------------------------------------------
    private static BlockPos farAnchor(GameTestHelper h, KarakuraSites sites, int x, int z) {
        floor(h, x - 15, z - 15, x + 80, z + 100);
        // The world seed is random: a forest or a mountain here can leave no spot for the NPC (Uryu needs a Menos' headroom).
        openSky(h, x, z, x, z);
        openSky(h, x + 25, z + 47, x + 80, z + 100); // Around MENOS_OFFSET and PRISON_OFFSET.
        BlockPos anchor = new BlockPos(x, groundY(h, x, z), z);
        sites.setAnchor(anchor);
        return anchor;
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void uryuWaitsInTheOpenForMissionSixBAndOnlyOnce(GameTestHelper h) {
        clear(h, "uryuu", "karakura_menos");
        var sites = new KarakuraSites();
        BlockPos anchor = farAnchor(h, sites, 22000, 21000);
        var early = player(h, 5);
        CampaignNpcEvents.provision(early, sites);
        h.assertTrue(npcs(h, "uryuu", "karakura_menos").isEmpty(), "Uryu appeared before mission 06A was done");

        var player = player(h, 6);
        CampaignNpcEvents.provision(player, sites);
        CampaignNpcEvents.provision(player, sites);
        var found = npcs(h, "uryuu", "karakura_menos");
        h.assertTrue(found.size() == 1, "Expected one Uryu for 06B, found " + found.size());
        var uryu = found.get(0);
        BlockPos hint = anchor.offset(StoryLocations.MENOS_OFFSET);
        h.assertTrue(Math.hypot(uryu.getX() - hint.getX(), uryu.getZ() - hint.getZ()) <= 14, "Uryu is not at the 06B point: " + uryu.blockPosition());
        h.assertTrue(StoryMenosEntity.hasHeadroom(h.getLevel(), uryu.blockPosition()), "Uryu stands where a Menos has no headroom");
        h.assertTrue(StoryLocations.locate("karakura_menos", sites).equals(java.util.Optional.of(GlobalPos.of(Level.OVERWORLD, hint))),
                "karakura_menos must resolve to the same offset");
        uryu.discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void konWaitsInTheStreetForMissionSevenAndOnlyOnce(GameTestHelper h) {
        clear(h, "kon", "karakura_prisao");
        var sites = new KarakuraSites();
        BlockPos anchor = farAnchor(h, sites, 22200, 21000);
        var player = player(h, 7);
        CampaignNpcEvents.provision(player, sites);
        CampaignNpcEvents.provision(player, sites);
        var found = npcs(h, "kon", "karakura_prisao");
        h.assertTrue(found.size() == 1, "Expected one Kon for mission 07, found " + found.size());
        BlockPos hint = anchor.offset(StoryLocations.PRISON_OFFSET);
        h.assertTrue(Math.hypot(found.get(0).getX() - hint.getX(), found.get(0).getZ() - hint.getZ()) <= 14,
                "Kon is not in the street in front of the house: " + found.get(0).blockPosition());
        h.assertTrue(StoryLocations.locate("karakura_prisao", sites).equals(java.util.Optional.of(GlobalPos.of(Level.OVERWORLD, hint))),
                "karakura_prisao must resolve to the same offset");
        found.get(0).discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void withoutAnAnchorTheNpcsStandNearThePlayer(GameTestHelper h) {
        clear(h, "uryuu", "karakura_menos");
        clear(h, "rukia", "karakura_inicio"); // A leaked opening Rukia would give the index an anchor.
        var sites = new KarakuraSites();
        var player = player(h, 6);
        remote(player, h, 23400, 21000);
        CampaignNpcEvents.provision(player, sites);
        var found = npcs(h, "uryuu", "karakura_menos");
        h.assertTrue(found.size() == 1, "Uryu did not appear without an anchor");
        h.assertTrue(found.get(0).position().distanceTo(player.position()) <= 40, "Uryu is not near the player");
        h.assertTrue(sites.anchor() == null, "The player's position must not become the Karakura anchor here");
        found.get(0).discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void relativeContextsStayAbsentUntilAnAnchorExists(GameTestHelper h) {
        var sites = new KarakuraSites();
        h.assertTrue(StoryLocations.locate("karakura_menos", sites).isEmpty() && StoryLocations.locate("karakura_prisao", sites).isEmpty(),
                "Relative contexts must not resolve without an anchor");
        for (String context : new String[]{"karakura_isca", "karakura_orihime", "karakura_periquito"}) {
            sites.setAnchor(new BlockPos(5, 5, 5));
            h.assertTrue(StoryLocations.locate(context, sites).isEmpty(), context + " has no fixed spot and must stay unresolved");
        }
        h.succeed();
    }
}
