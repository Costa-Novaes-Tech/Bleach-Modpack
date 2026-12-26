package com.bleachmod.gametest;

import com.bleachmod.common.world.StorySite;
import com.bleachmod.server.world.CemeteryGeneration;
import com.bleachmod.server.world.CemeteryGeneration.Spot;
import com.bleachmod.server.world.SitePlacer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Terrain fixes of the Substituto arc in a normal world: the buried field accepts cave air (the template's own walls
 * seal it) but still refuses a build or a fluid, and the cemetery search goes past rugged hilltops.
 * Rock is laid in a remote, force-loaded box and cleared again, so the persistent test world stays clean.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class ArcWorldFixGameTests {
    private static final int DEPTH = 18;

    /** A stone block around the buried field (volume plus shell and some margin); closed to leave the world clean. */
    private static final class Rock implements AutoCloseable {
        private final ServerLevel level;
        private final BoundingBox box;
        private final BlockPos top;
        private final BlockPos origin;

        Rock(ServerLevel level, BlockPos top) {
            this.level = level;
            this.top = top;
            var size = level.getStructureManager().get(StorySite.URAHARA_UNDERGROUND.template()).orElseThrow().getSize();
            this.origin = new BlockPos(top.getX() - size.getX() / 2, top.getY() - DEPTH - size.getY() + 1, top.getZ() - size.getZ() / 2);
            this.box = BoundingBox.fromCorners(origin.offset(-3, -3, -3), origin.offset(size.getX() + 2, size.getY() + 2, size.getZ() + 2));
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) level.setChunkForced(cx, cz, true);
            }
            fill(Blocks.STONE);
        }

        void fill(net.minecraft.world.level.block.Block block) {
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                level.setBlock(pos, block.defaultBlockState(), 2);
            }
        }

        BlockPos origin() { return origin; }

        SitePlacer.Result place() { return SitePlacer.placeUnderground(level, StorySite.URAHARA_UNDERGROUND, top, DEPTH); }

        @Override public void close() {
            fill(Blocks.AIR);
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) level.setChunkForced(cx, cz, false);
            }
        }
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void undergroundFieldAcceptsCaveAirAndSealsItWithItsWalls(GameTestHelper helper) {
        var level = helper.getLevel();
        try (var rock = new Rock(level, new BlockPos(41000, 100, 41000))) {
            BlockPos o = rock.origin();
            // A cave that swallows part of the volume and opens into the shell on one side.
            for (BlockPos pos : BlockPos.betweenClosed(o.offset(-1, 2, -1), o.offset(12, 8, 12))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            for (BlockPos pos : BlockPos.betweenClosed(o.offset(15, 0, 15), o.offset(25, 12, 25))) level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), 2);
            var result = rock.place();
            helper.assertTrue(result != null, "A cave in the volume must not refuse the underground field");
            for (String name : StorySite.URAHARA_UNDERGROUND.requiredMarkers()) {
                helper.assertTrue(result.markers().containsKey(name), "Marker not recorded: " + name);
            }
            helper.assertTrue(!level.getBlockState(o.offset(0, 5, 5)).isAir() && !level.getBlockState(o.offset(5, 13, 5)).isAir(),
                    "The template's wall and ceiling must seal the field where the cave was");
            helper.assertTrue(!level.getBlockState(o.offset(20, 0, 20)).isAir(), "The floor must be laid over the cave");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void undergroundFieldAcceptsAquiferWaterAndWaterloggedCaveGrowth(GameTestHelper helper) {
        var level = helper.getLevel();
        try (var rock = new Rock(level, new BlockPos(41200, 100, 41200))) {
            BlockPos o = rock.origin();
            for (BlockPos pos : BlockPos.betweenClosed(o.offset(10, 4, 10), o.offset(16, 8, 16))) level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
            level.setBlock(o.offset(-1, 4, 5), Blocks.GLOW_LICHEN.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true)
                    .setValue(net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(net.minecraft.core.Direction.DOWN), true), 2);
            level.setBlock(o.offset(-1, 4, 8), Blocks.CALCITE.defaultBlockState(), 2);
            helper.assertTrue(rock.place() != null, "Aquifer water and cave growth must not refuse the field");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void undergroundFieldIsRefusedByBuildingsAndLava(GameTestHelper helper) {
        var level = helper.getLevel();
        try (var rock = new Rock(level, new BlockPos(41100, 100, 41100))) {
            BlockPos o = rock.origin();
            level.setBlock(o.offset(10, 5, 10), Blocks.OAK_PLANKS.defaultBlockState(), 2);
            helper.assertTrue(rock.place() == null, "A plank inside the volume must refuse the field");
            level.setBlock(o.offset(10, 5, 10), Blocks.STONE.defaultBlockState(), 2);
            level.setBlock(o.offset(-1, 5, 10), Blocks.CHEST.defaultBlockState(), 2);
            helper.assertTrue(rock.place() == null, "A chest in the shell must refuse the field");
            level.setBlock(o.offset(-1, 5, 10), Blocks.STONE.defaultBlockState(), 2);
            level.setBlock(o.offset(30, 4, 30), Blocks.LAVA.defaultBlockState(), 2);
            helper.assertTrue(rock.place() == null, "Lava inside the volume must refuse the field");
            helper.assertTrue(level.getBlockState(o.offset(20, 0, 20)).is(Blocks.STONE), "A refused field must change nothing");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cemeterySearchGoesPastRuggedHilltops(GameTestHelper helper) {
        var spots = new ArrayList<Spot>();
        for (int i = 0; i < 80; i++) {
            boolean hill = i < 20; // the 20 highest are all rugged (relief 12 > the placer's 6)
            spots.add(new Spot(new BlockPos(i * 32, 0, 0), 200 - i, hill ? 12 : 2 + i % 3));
        }
        Collections.shuffle(spots, new Random(7));
        spots.sort((a, b) -> Integer.compare(b.height(), a.height()));
        var order = CemeteryGeneration.order(spots);
        helper.assertTrue(order.size() > 10 && order.size() <= 40, "The search must try more than the ten highest spots, within a cap: " + order.size());
        helper.assertTrue(order.subList(0, 10).equals(spots.subList(0, 10)), "The highest spots stay first");
        helper.assertTrue(order.stream().skip(10).allMatch(s -> s.relief() <= 4), "After the hills the flattest spots follow");

        var calls = new AtomicInteger();
        var result = CemeteryGeneration.firstFit(order, (center, index) -> {
            calls.incrementAndGet();
            return spots.stream().filter(s -> s.center().equals(center)).findFirst().orElseThrow().relief() > 6 ? null
                    : new SitePlacer.Result(center, java.util.Map.of());
        });
        helper.assertTrue(result != null, "A flat spot behind rugged hilltops must still be found");
        helper.assertTrue(calls.get() == 11, "The first flat spot after the ten highest is tried eleventh: " + calls.get());

        calls.set(0);
        helper.assertTrue(CemeteryGeneration.firstFit(order, (center, index) -> { calls.incrementAndGet(); return null; }) == null
                && calls.get() == order.size(), "With no fit the search stops at the cap");
        helper.succeed();
    }

    /**
     * Mission 06B in a world with no house (no authored anchor): Uryu stands in a pit whose rim is seven blocks higher
     * than his feet, so nothing within the anchor's own height band fits a Menos; the encounter must still start,
     * on the rim, with the Menos clear of ceilings.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void missionSixBStartsOnUnevenGroundWithoutAnAnchor(GameTestHelper helper) {
        var level = helper.getLevel();
        final int cx = 43000, cz = 43000, floorY = 100, rim = 7, half = 40;
        for (int x = (cx - half) >> 4; x <= (cx + half) >> 4; x++) {
            for (int z = (cz - half) >> 4; z <= (cz + half) >> 4; z++) level.setChunkForced(x, z, true);
        }
        GameTestStage.await(level, net.minecraft.world.level.ChunkPos.rangeClosed(
                new net.minecraft.world.level.ChunkPos((cx - half) >> 4, (cz - half) >> 4),
                new net.minecraft.world.level.ChunkPos((cx + half) >> 4, (cz + half) >> 4)).toList());
        var stone = Blocks.STONE.defaultBlockState();
        var air = Blocks.AIR.defaultBlockState();
        for (int x = cx - half; x <= cx + half; x++) {
            for (int z = cz - half; z <= cz + half; z++) {
                boolean pit = (x - cx) * (x - cx) + (z - cz) * (z - cz) < 25;
                int top = pit ? floorY : floorY + rim;
                for (int y = floorY - 2; y <= floorY + rim + 12; y++) level.setBlock(new BlockPos(x, y, z), y <= top ? stone : air, 2);
            }
        }
        var player = new net.minecraftforge.common.util.FakePlayer(level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "UnevenQA"));
        var data = com.bleachmod.common.data.PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        data.initializeShinigami();
        for (int i = 1; i <= 6; i++) data.getPlayerQuestData().completeQuest("shinigami_substitute:" + i);
        var uryu = com.bleachmod.registry.ModEntities.NPC_URYUU.get().create(level);
        uryu.moveTo(cx + .5, floorY + 1, cz + .5);
        uryu.setQuestContext("karakura_menos");
        level.addFreshEntity(uryu);
        player.setPos(uryu.position());
        String key = "shinigami_substitute:7";
        var quest = com.bleachmod.common.quest.QuestRegistry.getQuest(key);
        try {
            com.bleachmod.common.quest.QuestService.startQuest(player, key);
            com.bleachmod.common.quest.CampaignMission.begin(player, quest, -1);
            var progress = data.getPlayerQuestData().getProgress(key);
            helper.assertTrue(progress != null && progress.isEncounterStarted() && progress.getObjectiveProgress(0) == 1,
                    "06B must start on uneven ground without an anchor: " + (progress == null ? "no progress" : "started " + progress.isEncounterStarted() + ", stage " + progress.getObjectiveProgress(0) + ", "
                            + progress.getStatus() + ", same catalog " + progress.matchesDefinition(quest)) + ", difficulty " + level.getDifficulty() + ", Uryu known " + (level.getEntity(uryu.getUUID()) == uryu)
                            + ", ground " + (level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(cx + 12, 0, cz)).getY() - floorY));
            var menos = level.getEntitiesOfClass(com.bleachmod.entity.StoryMenosEntity.class,
                    new net.minecraft.world.phys.AABB(cx - 40, floorY - 5, cz - 40, cx + 40, floorY + 40, cz + 40)).stream().findFirst().orElse(null);
            helper.assertTrue(menos != null && menos.getY() >= floorY + rim + 1 - 1e-6
                    && com.bleachmod.entity.StoryMenosEntity.hasHeadroom(level, menos.blockPosition()),
                    "The Menos must stand on the rim with nine blocks of headroom");
        } finally {
            com.bleachmod.common.quest.StoryQuestService.cleanup(player, key);
            uryu.discard();
            for (int x = cx - half; x <= cx + half; x++) {
                for (int z = cz - half; z <= cz + half; z++) {
                    for (int y = floorY - 2; y <= floorY + rim + 12; y++) level.setBlock(new BlockPos(x, y, z), air, 2);
                }
            }
            for (int x = (cx - half) >> 4; x <= (cx + half) >> 4; x++) {
                for (int z = (cz - half) >> 4; z <= (cz + half) >> 4; z++) level.setChunkForced(x, z, false);
            }
        }
        helper.succeed();
    }
}
