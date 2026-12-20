package com.bleachmod.server.world;

import com.bleachmod.BleachMod;
import com.bleachmod.Reference;
import com.bleachmod.common.quest.QuestNpcLocations;
import com.bleachmod.common.quest.RukiaHouseEncounter;
import com.bleachmod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

/** Places the opening quest's house once, after a new Overworld's spawn region is ready. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class IchigoHouseGeneration {
    private static final String CONTEXT = "karakura_inicio";
    private static final Vec3i TEMPLATE_SIZE = new Vec3i(72, 27, 63);
    private static final int MIN_DISTANCE = 500;
    private static final int MAX_DISTANCE = 750;
    private static final int CANDIDATE_STEP = 32;
    private static final int MAX_PLOTS_TO_GENERATE = 4;
    private static final int MAX_RELIEF = 6;
    private static final Set<MinecraftServer> NEW_WORLDS = Collections.newSetFromMap(new WeakHashMap<>());

    private IchigoHouseGeneration() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void markNewWorld(LevelEvent.CreateSpawnPosition event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD
                && !BleachDimensions.isHistoryMode(level.getServer())
                && level.getServer().getWorldData().worldGenOptions().generateStructures()) {
            NEW_WORLDS.add(level.getServer());
        }
    }

    @SubscribeEvent
    public static void generate(ServerStartedEvent event) {
        if (!NEW_WORLDS.remove(event.getServer())) return;
        ServerLevel level = event.getServer().overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        var index = QuestNpcLocations.get(event.getServer());
        if (index.resolveContext("rukia", CONTEXT, Level.OVERWORLD.location(), null,
                spawn.getX(), spawn.getY(), spawn.getZ()) != null) return;

        var template = level.getStructureManager().get(Reference.id("ichigo_house")).orElse(null);
        if (template == null || !TEMPLATE_SIZE.equals(template.getSize())) {
            BleachMod.LOGGER.warn("Could not load the Ichigo house template");
            return;
        }
        Plot plot = findPlot(level, spawn);
        if (plot == null) {
            BleachMod.LOGGER.info("No suitable terrain for Ichigo's house {}–{} blocks from world spawn",
                    MIN_DISTANCE, MAX_DISTANCE);
            return;
        }
        var rukia = ModEntities.NPC_RUKIA.get().create(level);
        if (rukia == null) return;
        plot.prepare(level);
        if (!template.placeInWorld(level, plot.origin(), plot.origin(), new StructurePlaceSettings()
                .setIgnoreEntities(true).setKeepLiquids(false), level.random, Block.UPDATE_CLIENTS)) return;
        // Register the house and the Karakura anchor for the story-site index (does not change placement).
        var sites = com.bleachmod.common.world.KarakuraSites.get(event.getServer());
        sites.setAnchor(plot.origin());
        sites.record(event.getServer(), com.bleachmod.common.world.StorySite.ICHIGO_HOUSE, Level.OVERWORLD,
                plot.origin(), java.util.Map.of(), false);

        RukiaHouseEncounter.placeRukia(rukia, plot.origin());
        rukia.setQuestContext(CONTEXT);
        if (level.addFreshEntity(rukia)) {
            BleachMod.LOGGER.info("Ichigo's house placed at {}; opening Rukia at {}", plot.origin(), rukia.blockPosition());
        } else {
            index.remove(rukia.getUUID(), Level.OVERWORLD.location());
            BleachMod.LOGGER.warn("Could not spawn opening Rukia at Ichigo's house at {}", rukia.blockPosition());
        }
    }

    private static Plot findPlot(ServerLevel level, BlockPos spawn) {
        var candidates = new ArrayList<BlockPos>();
        for (int dx = -MAX_DISTANCE; dx <= MAX_DISTANCE; dx += CANDIDATE_STEP) {
            for (int dz = -MAX_DISTANCE; dz <= MAX_DISTANCE; dz += CANDIDATE_STEP) {
                int distance = dx * dx + dz * dz;
                if (distance >= MIN_DISTANCE * MIN_DISTANCE && distance <= MAX_DISTANCE * MAX_DISTANCE) {
                    candidates.add(spawn.offset(dx, 0, dz).subtract(RukiaHouseEncounter.RUKIA_OFFSET));
                }
            }
        }
        Collections.shuffle(candidates, new Random(level.getSeed() ^ 0x4B55524F53414B49L));
        int remaining = MAX_PLOTS_TO_GENERATE;
        for (BlockPos candidate : candidates) {
            if (!looksSuitable(level, candidate)) continue;
            Plot plot = inspect(level, candidate);
            if (plot != null) return plot;
            if (--remaining == 0) break;
        }
        return null;
    }

    /** Check the generator's terrain before asking the server to generate any remote chunks. */
    private static boolean looksSuitable(ServerLevel level, BlockPos corner) {
        int width = TEMPLATE_SIZE.getX();
        int depth = TEMPLATE_SIZE.getZ();
        if (!level.getWorldBorder().isWithinBounds(corner)
                || !level.getWorldBorder().isWithinBounds(corner.offset(width - 1, 0, depth - 1))
                || !level.getWorldBorder().isWithinBounds(corner.offset(RukiaHouseEncounter.RUKIA_OFFSET.getX(), 0, depth))) return false;

        var generator = level.getChunkSource().getGenerator();
        var randomState = level.getChunkSource().randomState();
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int sampleX = 0; sampleX <= 4; sampleX++) {
            for (int sampleZ = 0; sampleZ <= 4; sampleZ++) {
                int x = corner.getX() + (width - 1) * sampleX / 4;
                int z = corner.getZ() + (depth - 1) * sampleZ / 4;
                int floor = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
                if (floor <= level.getMinBuildHeight()
                        || (floor <= generator.getSeaLevel()
                        && generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, randomState) > floor)) {
                    return false;
                }
                lowest = Math.min(lowest, floor);
                highest = Math.max(highest, floor);
                if (highest - lowest > MAX_RELIEF) return false;
            }
        }
        return true;
    }

    private static Plot inspect(ServerLevel level, BlockPos corner) {
        int width = TEMPLATE_SIZE.getX();
        int depth = TEMPLATE_SIZE.getZ();
        var firstChunk = new ChunkPos(corner);
        var lastChunk = new ChunkPos(corner.offset(width - 1, 0, depth));
        // These sites are outside the initial spawn chunks. Vanilla loads them with temporary tickets.
        for (int cx = firstChunk.x; cx <= lastChunk.x; cx++) {
            for (int cz = firstChunk.z; cz <= lastChunk.z; cz++) {
                level.getChunk(cx, cz);
            }
        }

        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        int[] ground = new int[width * depth];
        int[] surface = new int[ground.length];
        for (int z = 0; z < depth; z++) {
            for (int x = 0; x < width; x++) {
                BlockPos column = corner.offset(x, 0, z);
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 1;
                int floor = dryGround(level, column, top);
                if (floor < level.getMinBuildHeight()) return null;
                lowest = Math.min(lowest, floor);
                highest = Math.max(highest, floor);
                if (highest - lowest > MAX_RELIEF) return null;
                ground[z * width + x] = floor;
                surface[z * width + x] = top;
            }
        }
        int base = (lowest + highest) >> 1;
        if (base + TEMPLATE_SIZE.getY() > level.getMaxBuildHeight()) return null;
        // The street is at the template's lowest layer. Keep it walkable from the front.
        BlockPos approach = corner.offset(RukiaHouseEncounter.RUKIA_OFFSET.getX(), 0, depth);
        level.getChunkAt(approach);
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, approach.getX(), approach.getZ()) - 1;
        if (Math.abs(dryGround(level, approach, top) - base) > 1) return null;

        var origin = new BlockPos(corner.getX(), base, corner.getZ());
        var bounds = BoundingBox.fromCorners(origin.atY(lowest),
                origin.offset(width - 1, TEMPLATE_SIZE.getY() - 1, depth - 1));
        for (int cx = firstChunk.x; cx <= lastChunk.x; cx++) {
            for (int cz = firstChunk.z; cz <= lastChunk.z; cz++) {
                for (var start : level.structureManager().startsForStructure(new ChunkPos(cx, cz), structure -> true)) {
                    if (start.getBoundingBox().intersects(bounds)) return null;
                }
            }
        }
        return new Plot(origin, ground, surface);
    }

    private static int dryGround(ServerLevel level, BlockPos column, int top) {
        int limit = Math.max(level.getMinBuildHeight(), top - 16);
        for (int y = top; y >= limit; y--) {
            BlockPos pos = column.atY(y);
            var state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty()) break;
            if (state.canBeReplaced() || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) continue;
            if (state.isFaceSturdy(level, pos, Direction.UP)) return y;
            break;
        }
        return level.getMinBuildHeight() - 1;
    }

    private record Plot(BlockPos origin, int[] ground, int[] surface) {
        void prepare(ServerLevel level) {
            int width = TEMPLATE_SIZE.getX();
            for (int z = 0; z < TEMPLATE_SIZE.getZ(); z++) {
                for (int x = 0; x < width; x++) {
                    BlockPos column = origin.offset(x, 0, z);
                    int i = z * width + x;
                    // Layer zero is solid across the footprint. Fill small dips below it.
                    for (int y = ground[i] + 1; y < origin.getY(); y++) {
                        level.setBlock(column.atY(y), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    for (int y = surface[i]; y > origin.getY(); y--) {
                        level.setBlock(column.atY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }
}
