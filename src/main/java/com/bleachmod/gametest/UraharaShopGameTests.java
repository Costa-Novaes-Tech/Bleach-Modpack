package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.quest.*;
import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.StorySite;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.events.RukiaOpeningEvents;
import com.bleachmod.server.events.UraharaShopEvents;
import com.bleachmod.server.world.SitePlacer;
import com.bleachmod.server.world.UraharaShopGeneration;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.phys.AABB;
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
 * Urahara's shop and field: placement bookkeeping, the underground-refused fallback, NPC staffing without
 * duplicates, lazy placement for old saves, the PREP-01 site entry and the Kon route without a shop.
 * Sites are placed with {@code placeFixed} in a remote, force-loaded area and recorded in a throwaway
 * {@link KarakuraSites}, so the world's real index is never touched.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class UraharaShopGameTests {
    private static final String PREP = CampaignMission.Activity.PREPARATION.key();

    /** Stub placer: the shop and the field are put at fixed spots; the underground can be refused or the surface blocked. */
    private record FixedPlacer(BlockPos shop, boolean undergroundOk, boolean surfaceOk) implements UraharaShopGeneration.Placer {
        @Override public SitePlacer.Result shop(ServerLevel level, BlockPos anchor, long seed) {
            return SitePlacer.placeFixed(level, StorySite.URAHARA_SHOP, shop);
        }

        @Override public SitePlacer.Result underground(ServerLevel level, BlockPos top, int depth) {
            if (!undergroundOk) return null;
            var size = level.getStructureManager().get(StorySite.URAHARA_UNDERGROUND.template()).orElseThrow().getSize();
            return SitePlacer.placeFixed(level, StorySite.URAHARA_UNDERGROUND,
                    new BlockPos(top.getX() - size.getX() / 2, top.getY() - depth - size.getY() + 1, top.getZ() - size.getZ() / 2));
        }

        @Override public SitePlacer.Result surface(ServerLevel level, BlockPos shopOrigin, long seed) {
            return surfaceOk ? SitePlacer.placeFixed(level, StorySite.URAHARA_UNDERGROUND, shopOrigin.offset(60, 0, -10)) : null;
        }
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void placementRegistersShopFieldAndNpcs(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos base = new BlockPos(20000, 100, 20000);
        try (var area = new Area(level, base)) {
            var sites = new KarakuraSites();
            var placer = new FixedPlacer(base, true, true);
            helper.assertTrue(UraharaShopGeneration.place(level, sites, base, placer), "Nothing was placed");
            var shop = sites.site(StorySite.URAHARA_SHOP).orElse(null);
            var field = sites.site(StorySite.URAHARA_UNDERGROUND).orElse(null);
            helper.assertTrue(shop != null && field != null && !field.fallback(), "Shop and underground field must both be recorded");
            for (String name : StorySite.URAHARA_SHOP.requiredMarkers())
                helper.assertTrue(shop.marker(name).isPresent(), "Shop marker " + name + " was not recorded");
            for (String name : StorySite.URAHARA_UNDERGROUND.requiredMarkers())
                helper.assertTrue(field.marker(name).isPresent(), "Field marker " + name + " was not recorded");

            // The shaft runs from the shop's ladder_top down to the field's ceiling layer.
            BlockPos top = shop.marker("ladder_top").orElseThrow();
            BlockPos bottom = field.marker("ladder_bottom").orElseThrow();
            helper.assertTrue(level.getBlockState(top).getBlock() instanceof LadderBlock, "No ladder at the shop's ladder_top");
            helper.assertTrue(level.getBlockState(top.atY(field.origin().getY() + 13)).getBlock() instanceof LadderBlock,
                    "The shaft does not reach the field's ceiling");
            helper.assertTrue(bottom.getX() - 1 == top.getX() && bottom.getZ() == top.getZ(),
                    "Ladder column of the field is not under the shop's shaft");

            UraharaShopEvents.staffShop(level.getServer(), sites);
            UraharaShopEvents.staffField(level.getServer(), sites);
            expectAt(helper, level, "urahara", "karakura_loja", shop.marker("npc:urahara").orElseThrow());
            expectAt(helper, level, "tessai", UraharaShopEvents.SHOP_AMBIENT, shop.marker("npc:tessai").orElseThrow());
            expectAt(helper, level, "ururu", UraharaShopEvents.SHOP_AMBIENT, shop.marker("npc:ururu").orElseThrow());
            expectAt(helper, level, "jinta", UraharaShopEvents.SHOP_AMBIENT, shop.marker("npc:jinta").orElseThrow());
            expectAt(helper, level, "urahara", "karakura_campo", field.marker("npc:urahara").orElseThrow());
            expectAt(helper, level, "ururu", UraharaShopEvents.FIELD_AMBIENT, field.marker("npc:ururu").orElseThrow());
            helper.succeed();
        }
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void refusedUndergroundBecomesSurfaceFallback(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos base = new BlockPos(20400, 100, 20000);
        try (var area = new Area(level, base)) {
            var sites = new KarakuraSites();
            helper.assertTrue(UraharaShopGeneration.place(level, sites, base, new FixedPlacer(base, false, true)),
                    "The fallback was not placed");
            var field = sites.site(StorySite.URAHARA_UNDERGROUND).orElse(null);
            helper.assertTrue(field != null && field.fallback(), "A refused underground must be recorded with fallback=true");
            helper.assertTrue(field.origin().getY() == base.getY(), "The fallback field must sit on the surface beside the shop");
            // The wall that faces the shop (north here) has a doorway so the field can be entered.
            for (int y = 1; y <= 3; y++)
                helper.assertTrue(level.getBlockState(field.origin().offset(20, y, 0)).isAir(), "Fallback doorway is closed");

            // Neither the underground nor the surface works: the field stays unplaced and waits for a retry.
            var blocked = new KarakuraSites();
            var shop = sites.site(StorySite.URAHARA_SHOP).orElseThrow();
            blocked.put(StorySite.URAHARA_SHOP, level.dimension(), shop.origin(), shop.markers(), false);
            helper.assertFalse(UraharaShopGeneration.place(level, blocked, base, new FixedPlacer(base, false, false)),
                    "Nothing should have been registered");
            helper.assertTrue(blocked.site(StorySite.URAHARA_UNDERGROUND).isEmpty() && blocked.attempts(StorySite.URAHARA_UNDERGROUND) == 1,
                    "A failed field must count one attempt and stay unplaced");
            helper.assertFalse(blocked.canAttempt(StorySite.URAHARA_UNDERGROUND, level.getGameTime()), "The retry delay was not set");
            helper.succeed();
        }
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void npcsStayAtMarkersAndDoNotDuplicate(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos base = new BlockPos(20800, 100, 20000);
        var strays = new ArrayList<QuestNpcEntity>();
        try (var area = new Area(level, base)) {
            var sites = new KarakuraSites();
            UraharaShopGeneration.place(level, sites, base, new FixedPlacer(base, true, true));
            var shop = sites.site(StorySite.URAHARA_SHOP).orElseThrow();

            // An older save already has an indexed Urahara in karakura_loja somewhere else: he stays, none is added.
            var old = ModEntities.NPC_URAHARA.get().create(level);
            old.moveTo(base.getX() + 100.5, base.getY(), base.getZ() + .5);
            old.setQuestContext("karakura_loja");
            level.addFreshEntity(old);
            strays.add(old);

            for (int pass = 0; pass < 3; pass++) UraharaShopEvents.staffShop(level.getServer(), sites);
            BlockPos urahara = shop.marker("npc:urahara").orElseThrow();
            helper.assertTrue(count(level, "urahara", urahara) == 0, "Urahara was duplicated next to an indexed one");
            for (String name : List.of("tessai", "ururu", "jinta")) {
                BlockPos marker = shop.marker("npc:" + name).orElseThrow();
                helper.assertTrue(count(level, name, marker) == 1, name + " must be present exactly once after three passes");
                var found = level.getEntitiesOfClass(QuestNpcEntity.class, new AABB(marker).inflate(1), n -> name.equals(n.getNpcId())).get(0);
                helper.assertTrue(found.blockPosition().equals(marker), name + " is not at its marker");
            }
            helper.succeed();
        } finally {
            strays.forEach(net.minecraft.world.entity.Entity::discard);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void oldSaveWithoutShopGetsItWhenKonMissionAppears(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos base = new BlockPos(21200, 100, 20000);
        try (var area = new Area(level, base)) {
            var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "ShopQA"));
            var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
            data.initializeShinigami();
            var sites = new KarakuraSites();
            var placer = new FixedPlacer(base, true, true);

            UraharaShopEvents.serve(player, data, sites, placer, false);
            helper.assertTrue(sites.site(StorySite.URAHARA_SHOP).isEmpty(), "The shop appeared before the Kon mission was visible");

            data.getPlayerQuestData().completeQuest(RukiaOpeningQuest.CHAD_KEY);
            helper.assertTrue(QuestAvailabilityChecker.isVisible(data, QuestRegistry.getQuest(KonSchoolQuest.KEY)),
                    "Kon mission should be visible after Chad");
            UraharaShopEvents.serve(player, data, sites, placer, false);
            var shop = sites.site(StorySite.URAHARA_SHOP).orElse(null);
            helper.assertTrue(shop != null, "The shop was not placed when the Kon mission became visible");
            helper.assertTrue(sites.anchor() != null, "The anchor was not decided");
            expectAt(helper, level, "urahara", KonSchoolQuest.SHOP, shop.marker("npc:urahara").orElseThrow());
            helper.assertTrue(sites.site(StorySite.URAHARA_UNDERGROUND).isPresent(), "The field was not placed with the shop");
            helper.assertTrue(QuestNpcLocations.get(level.getServer()).resolveContext("tessai", UraharaShopEvents.SHOP_AMBIENT,
                    level.dimension().location(), null, 0, 0, 0) != null, "Tessai was not staffed");
            helper.succeed();
        }
    }

    @GameTest(template = "empty", batch = "uraharaCampaignSites", timeoutTicks = 200)
    public static void prepLeavesPendingAfterFieldAndKeepsExistingEntry(GameTestHelper helper) throws IOException {
        var level = helper.getLevel();
        var server = level.getServer();
        BlockPos base = new BlockPos(21600, 100, 20000);
        Path file = CampaignSitesFile.path(server);
        byte[] original = Files.exists(file) ? Files.readAllBytes(file) : null;
        try (var area = new Area(level, base)) {
            // Start from a save with no campaign_sites.json: PREP-01 waits for its site.
            Files.deleteIfExists(file);
            CampaignSitesFile.reloadAndSync(server);
            var quest = QuestRegistry.getQuest(PREP);
            helper.assertTrue(!QuestRegistry.getQuest(PREP).getStory().pendingContent().isBlank(), "PREP-01 should be pending without a site");

            var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "PrepSiteQA"));
            var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
            data.initializeShinigami();
            data.getPlayerQuestData().completeQuest("shinigami_substitute:8");
            helper.assertTrue(QuestAvailabilityChecker.isVisible(data, quest), "PREP-01 should be visible after quest 8");
            var sites = new KarakuraSites();
            UraharaShopEvents.serve(player, data, sites, new FixedPlacer(base, true, true), false);

            helper.assertTrue(sites.site(StorySite.URAHARA_UNDERGROUND).isPresent(), "The field was not placed");
            helper.assertTrue(Files.exists(file) && Files.readString(file).contains(PREP), "campaign_sites.json got no preparation entry");
            helper.assertTrue(QuestRegistry.getQuest(PREP).getStory().pendingContent().isBlank(), "PREP-01 is still pending");
            expectAt(helper, level, "urahara", "karakura_campo", sites.site(StorySite.URAHARA_UNDERGROUND).orElseThrow().marker("npc:urahara").orElseThrow());

            // An entry somebody already wrote is never overwritten.
            String authored = "{\"" + PREP + "\":{\"arena_radius\":33}}";
            Files.writeString(file, authored);
            var entry = new com.google.gson.JsonObject();
            entry.addProperty("arena_radius", 20);
            helper.assertTrue(CampaignSitesFile.ensureEntry(server, PREP, entry), "ensureEntry refused an existing entry");
            helper.assertTrue(authored.equals(Files.readString(file)), "An existing preparation entry was altered");
            UraharaShopEvents.ensurePrepSite(server, sites);
            helper.assertTrue(authored.equals(Files.readString(file)), "The event path altered an existing preparation entry");
            helper.succeed();
        } finally {
            if (original == null) Files.deleteIfExists(file); else Files.write(file, original);
            CampaignSitesFile.reloadAndSync(server);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void konRouteWithoutShopKeepsTheOriginalBehavior(GameTestHelper helper) {
        var level = helper.getLevel();
        // The test structure is buried in a normal world, so the plate goes high above the terrain in a remote area:
        // its top is then the highest motion-blocking block, which is what provision() looks for.
        BlockPos base = new BlockPos(22000, 200, 20000);
        var area = new Area(level, base);
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) level.setBlock(base.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "KonRouteQA"));
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        data.initializeShinigami();
        var spot = base.above();
        player.setPos(spot.getX() + .5, spot.getY(), spot.getZ() + .5);
        var sites = new KarakuraSites();
        // No terrain for the shop: provisionKonRoute must behave as before (Urahara near the player, no shop recorded).
        var refusing = new UraharaShopGeneration.Placer() {
            @Override public com.bleachmod.server.world.SitePlacer.Result shop(ServerLevel l, BlockPos a, long s) { return null; }
            @Override public com.bleachmod.server.world.SitePlacer.Result underground(ServerLevel l, BlockPos t, int d) { return null; }
            @Override public com.bleachmod.server.world.SitePlacer.Result surface(ServerLevel l, BlockPos o, long s) { return null; }
        };
        var index = QuestNpcLocations.get(level.getServer());
        try {
            RukiaOpeningEvents.provisionKonRoute(player, sites, refusing, false);
            helper.assertTrue(sites.site(StorySite.URAHARA_SHOP).isEmpty(), "A shop was recorded although none could be placed");
            var urahara = index.resolveContext("urahara", KonSchoolQuest.SHOP, level.dimension().location(), null,
                    spot.getX(), spot.getY(), spot.getZ());
            helper.assertTrue(urahara != null, "Urahara was not provisioned in karakura_loja");
            helper.assertTrue(urahara.pos().distSqr(spot) <= 30 * 30, "Urahara is not near the player");
            helper.succeed();
        } finally {
            for (String[] pair : new String[][]{{"urahara", KonSchoolQuest.SHOP}, {"kon", KonSchoolQuest.SCHOOL}}) {
                var found = index.resolveContext(pair[0], pair[1], level.dimension().location(), null, spot.getX(), spot.getY(), spot.getZ());
                if (found != null && level.getEntity(found.entityId()) != null) level.getEntity(found.entityId()).discard();
            }
            for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) level.setBlock(base.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
            area.close();
        }
    }

    // ---- helpers ----

    private static void expectAt(GameTestHelper helper, ServerLevel level, String npcId, String context, BlockPos marker) {
        var found = QuestNpcLocations.get(level.getServer()).resolveContext(npcId, context, level.dimension().location(), null,
                marker.getX(), marker.getY(), marker.getZ());
        helper.assertTrue(found != null && found.pos().equals(marker),
                npcId + " (" + context + ") is not at its marker " + marker + ", found " + (found == null ? "none" : found.pos()));
        helper.assertTrue(count(level, npcId, marker) == 1, npcId + " (" + context + ") is not unique at " + marker);
    }

    private static int count(ServerLevel level, String npcId, BlockPos marker) {
        return level.getEntitiesOfClass(QuestNpcEntity.class, new AABB(marker).inflate(3), n -> npcId.equals(n.getNpcId())).size();
    }

    /** Force-loads the chunks around a remote test spot and discards the NPCs that were added there on close. */
    private static final class Area implements AutoCloseable {
        private final ServerLevel level;
        private final List<ChunkPos> chunks = new ArrayList<>();
        private final BlockPos base;

        Area(ServerLevel level, BlockPos base) {
            this.level = level;
            this.base = base;
            for (int cx = (base.getX() >> 4) - 6; cx <= (base.getX() >> 4) + 8; cx++) {
                for (int cz = (base.getZ() >> 4) - 6; cz <= (base.getZ() >> 4) + 8; cz++) {
                    level.setChunkForced(cx, cz, true);
                    chunks.add(new ChunkPos(cx, cz));
                }
            }
            GameTestStage.await(level, chunks);
            clear();
            // A leftover Urahara/Tessai from an earlier run would be found by context before the one under test.
            TestWorldReset.clearNpcContexts(level, KonSchoolQuest.SHOP, KonSchoolQuest.SCHOOL, "karakura_campo",
                    UraharaShopEvents.SHOP_AMBIENT, UraharaShopEvents.FIELD_AMBIENT);
            TestWorldReset.discardNpcs(level, new AABB(base).inflate(160, 80, 160));
        }

        /** Earlier runs leave blocks in this persistent test world: start (and end) with clean air. */
        private void clear() {
            var air = Blocks.AIR.defaultBlockState();
            for (BlockPos pos : BlockPos.betweenClosed(base.offset(-2, -36, -12), base.offset(110, 16, 46))) {
                if (!level.getBlockState(pos).isAir()) level.setBlock(pos, air, 2);
            }
        }

        @Override public void close() {
            clear();
            level.getEntitiesOfClass(QuestNpcEntity.class, new AABB(base).inflate(160, 80, 160)).forEach(net.minecraft.world.entity.Entity::discard);
            chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
        }
    }
}
