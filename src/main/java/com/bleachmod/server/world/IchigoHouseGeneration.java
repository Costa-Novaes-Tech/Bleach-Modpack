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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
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
    /** Candidates that get a full inspection (it loads every chunk of the lot), best first. */
    private static final int MAX_INSPECTIONS = 4;
    /** Suitable candidates collected from the generator's noise before the flattest ones are inspected. */
    private static final int CANDIDATE_POOL = 12;
    /** The house prepares its own ground, so only extreme relief is refused. */
    private static final int MAX_RELIEF = 22;
    /** Width of the graded border around the lot; its slope never exceeds one block per block. */
    private static final int RAMP = 20;
    /** The front street: leveled to the house floor, centered on the approach used by the opening Rukia. */
    private static final int STREET_HALF_WIDTH = 8;
    private static final int STREET_LENGTH = 16;
    private static final int MAX_FILL_DEPTH = 64;
    private static final String PROBE_FLAG = "bleachmod.houseProbe";
    private static final Set<MinecraftServer> NEW_WORLDS = Collections.newSetFromMap(new WeakHashMap<>());

    private IchigoHouseGeneration() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void markNewWorld(LevelEvent.CreateSpawnPosition event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD
                && !BleachDimensions.isHistoryMode(level.getServer())
                // The GameTest world is regenerated with a random seed and many tests assume it has no Karakura anchor.
                && !(level.getServer() instanceof net.minecraft.gametest.framework.GameTestServer)
                && level.getServer().getWorldData().worldGenOptions().generateStructures()) {
            NEW_WORLDS.add(level.getServer());
        }
    }

    @SubscribeEvent
    public static void generate(ServerStartedEvent event) {
        if (!NEW_WORLDS.remove(event.getServer())) return;
        long started = System.nanoTime();
        String result = place(event.getServer());
        if (probing()) {
            // Development only: measure the generation of a fresh world and leave without playing.
            BleachMod.LOGGER.info("HOUSEPROBE seed={} result={} ms={}", event.getServer().overworld().getSeed(), result,
                    (System.nanoTime() - started) / 1_000_000L);
            event.getServer().halt(false);
        }
    }

    private static boolean probing() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production
                && (Boolean.getBoolean(PROBE_FLAG) || "1".equals(System.getenv("BLEACHMOD_HOUSE_PROBE")));
    }

    /** Returns "placed", "no terrain" or another short reason. */
    private static String place(MinecraftServer server) {
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        var index = QuestNpcLocations.get(server);
        if (index.resolveContext("rukia", CONTEXT, Level.OVERWORLD.location(), null,
                spawn.getX(), spawn.getY(), spawn.getZ()) != null) return "already present";

        var template = level.getStructureManager().get(Reference.id("ichigo_house")).orElse(null);
        if (template == null || !TEMPLATE_SIZE.equals(template.getSize())) {
            BleachMod.LOGGER.warn("Could not load the Ichigo house template");
            return "no template";
        }
        Plot plot = findPlot(level, spawn);
        if (plot == null) {
            BleachMod.LOGGER.info("No suitable terrain for Ichigo's house {}–{} blocks from world spawn",
                    MIN_DISTANCE, MAX_DISTANCE);
            return "no terrain";
        }
        var rukia = ModEntities.NPC_RUKIA.get().create(level);
        if (rukia == null) return "no rukia";
        plot.prepare(level);
        if (!template.placeInWorld(level, plot.origin(), plot.origin(), new StructurePlaceSettings()
                .setIgnoreEntities(true).setKeepLiquids(false), level.random, Block.UPDATE_CLIENTS)) return "template refused";
        // Register the house and the Karakura anchor for the story-site index (does not change placement).
        var sites = com.bleachmod.common.world.KarakuraSites.get(server);
        sites.setAnchor(plot.origin());
        sites.record(server, com.bleachmod.common.world.StorySite.ICHIGO_HOUSE, Level.OVERWORLD,
                plot.origin(), java.util.Map.of(), false);

        RukiaHouseEncounter.placeRukia(rukia, plot.origin());
        rukia.setQuestContext(CONTEXT);
        if (level.addFreshEntity(rukia)) {
            BleachMod.LOGGER.info("Ichigo's house placed at {}; opening Rukia at {}", plot.origin(), rukia.blockPosition());
        } else {
            index.remove(rukia.getUUID(), Level.OVERWORLD.location());
            BleachMod.LOGGER.warn("Could not spawn opening Rukia at Ichigo's house at {}", rukia.blockPosition());
        }
        return "placed";
    }

    private record Candidate(BlockPos corner, int relief) {}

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
        // Cheap pass: only the generator's noise, no chunk is loaded. Keep the flattest of the first few that pass.
        var pool = new ArrayList<Candidate>();
        for (BlockPos candidate : candidates) {
            int relief = sampledRelief(level, candidate);
            if (relief >= 0) pool.add(new Candidate(candidate, relief));
            if (pool.size() >= CANDIDATE_POOL) break;
        }
        pool.sort(Comparator.comparingInt(Candidate::relief)); // stable: ties keep the shuffled order
        if (probing()) BleachMod.LOGGER.info("HOUSEPROBE pool={} reliefs={}", pool.size(), pool.stream().map(Candidate::relief).toList());
        int remaining = MAX_INSPECTIONS;
        for (Candidate candidate : pool) {
            Plot plot = inspect(level, candidate.corner());
            if (plot != null) return plot;
            if (--remaining == 0) break;
        }
        return null;
    }

    /**
     * Check the generator's terrain before asking the server to generate any remote chunks.
     * Returns the sampled relief of the lot, or -1 when it is refused (border, water or ocean, or too steep).
     */
    private static int sampledRelief(ServerLevel level, BlockPos corner) {
        int width = TEMPLATE_SIZE.getX();
        int depth = TEMPLATE_SIZE.getZ();
        int streetX = RukiaHouseEncounter.RUKIA_OFFSET.getX();
        if (!level.getWorldBorder().isWithinBounds(corner.offset(-RAMP, 0, -RAMP))
                || !level.getWorldBorder().isWithinBounds(corner.offset(width - 1 + RAMP, 0, depth + STREET_LENGTH + RAMP))) return -1;

        var generator = level.getChunkSource().getGenerator();
        var randomState = level.getChunkSource().randomState();
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int sampleX = 0; sampleX <= 4; sampleX++) {
            for (int sampleZ = 0; sampleZ <= 5; sampleZ++) {
                int x = corner.getX() + (width - 1) * sampleX / 4;
                // The last row samples the far end of the front street, which must be dry too.
                int z = sampleZ == 5 ? corner.getZ() + depth + STREET_LENGTH - 1 : corner.getZ() + (depth - 1) * sampleZ / 4;
                if (sampleZ == 5) x = corner.getX() + streetX;
                int floor = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
                if (floor <= level.getMinBuildHeight()
                        || (floor <= generator.getSeaLevel()
                        && generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, randomState) > floor)) {
                    return -1;
                }
                if (sampleZ == 5) continue;
                lowest = Math.min(lowest, floor);
                highest = Math.max(highest, floor);
                if (highest - lowest > MAX_RELIEF) return -1;
            }
        }
        return highest - lowest;
    }

    /**
     * Loads the lot and decides whether the house fits it once the ground is prepared.
     * Exposed for GameTests, which build their own terrain.
     */
    public static Plot inspect(ServerLevel level, BlockPos corner) {
        int width = TEMPLATE_SIZE.getX();
        int depth = TEMPLATE_SIZE.getZ();
        var firstChunk = new ChunkPos(corner);
        var lastChunk = new ChunkPos(corner.offset(width - 1, 0, depth + STREET_LENGTH - 1));
        // These sites are outside the initial spawn chunks. Vanilla loads them with temporary tickets.
        for (int cx = firstChunk.x; cx <= lastChunk.x; cx++) {
            for (int cz = firstChunk.z; cz <= lastChunk.z; cz++) {
                level.getChunk(cx, cz);
            }
        }

        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int z = 0; z < depth + STREET_LENGTH; z++) {
            for (int x = 0; x < width; x++) {
                boolean street = z >= depth;
                if (street && !inStreet(x)) continue;
                BlockPos column = corner.offset(x, 0, z);
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 1;
                int floor = dryGround(level, column, top);
                if (floor < level.getMinBuildHeight()) return reject(corner, "wet or unsupported at " + column.toShortString() + " top=" + top + " " + level.getBlockState(column.atY(top)).getBlock()); // water, lava or no ground in the middle of the lot
                if (street) continue;
                lowest = Math.min(lowest, floor);
                highest = Math.max(highest, floor);
                if (highest - lowest > MAX_RELIEF) return reject(corner, "relief");
            }
        }
        int base = (lowest + highest) >> 1;
        if (base + TEMPLATE_SIZE.getY() > level.getMaxBuildHeight()) return reject(corner, "too high");

        var origin = new BlockPos(corner.getX(), base, corner.getZ());
        var bounds = BoundingBox.fromCorners(origin.atY(lowest),
                origin.offset(width - 1, TEMPLATE_SIZE.getY() - 1, depth + STREET_LENGTH - 1));
        for (int cx = firstChunk.x; cx <= lastChunk.x; cx++) {
            for (int cz = firstChunk.z; cz <= lastChunk.z; cz++) {
                for (var start : level.structureManager().startsForStructure(new ChunkPos(cx, cz), structure -> true)) {
                    if (start.getBoundingBox().intersects(bounds)) return reject(corner, "structure");
                }
            }
        }
        return new Plot(origin);
    }

    private static Plot reject(BlockPos corner, String why) {
        if (probing()) BleachMod.LOGGER.info("HOUSEPROBE rejected {}: {}", corner.toShortString(), why);
        else BleachMod.LOGGER.debug("Ichigo house lot {} refused: {}", corner.toShortString(), why);
        return null;
    }

    private static boolean inStreet(int x) {
        return Math.abs(x - RukiaHouseEncounter.RUKIA_OFFSET.getX()) <= STREET_HALF_WIDTH;
    }

    /** Height of the first solid block under the vegetation (trees included); below the world when wet or unsupported. */
    private static int dryGround(ServerLevel level, BlockPos column, int top) {
        int limit = Math.max(level.getMinBuildHeight(), top - 48);
        for (int y = top; y >= limit; y--) {
            BlockPos pos = column.atY(y);
            var state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty()) break;
            if (state.isFaceSturdy(level, pos, Direction.UP) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)) return y;
            // Anything else natural that is not a full floor (plants, bamboo, roots, vines) is cleared with the trees.
        }
        return level.getMinBuildHeight() - 1;
    }

    /** Plants, snow layers, logs and leaves: whatever sits on the ground and is cleared with it (filling stops at solid ground). */
    private static boolean vegetation(ServerLevel level, BlockPos pos, BlockState state) {
        return state.isAir() || state.canBeReplaced() || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)
                || state.is(Blocks.SNOW) || state.getCollisionShape(level, pos).isEmpty();
    }

    private static boolean loose(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.getFluidState().isEmpty() || vegetation(level, pos, state);
    }

    /**
     * The house floor is the template's layer zero at {@code origin.y}. Preparing the lot: fill under the lot down to
     * solid ground, clear everything above (trees too), level the front street and grade a border of at most one
     * block of slope per block so the house sits neither in a pit nor on a cut plateau.
     */
    public record Plot(BlockPos origin) {
        public void prepare(ServerLevel level) {
            int width = TEMPLATE_SIZE.getX();
            int depth = TEMPLATE_SIZE.getZ();
            int base = origin.getY();
            var pos = new BlockPos.MutableBlockPos();
            for (int z = -RAMP; z < depth + STREET_LENGTH + RAMP; z++) {
                for (int x = -RAMP; x < width + RAMP; x++) {
                    double outside = distanceOutside(x, z);
                    if (outside > RAMP) continue;
                    int wx = origin.getX() + x;
                    int wz = origin.getZ() + z;
                    int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1;
                    if (outside == 0) {
                        levelCore(level, pos, wx, wz, top, z >= depth);
                        continue;
                    }
                    pos.set(wx, top, wz);
                    int ground = dryGround(level, pos, top);
                    if (ground < level.getMinBuildHeight()) continue; // keep water and ocean as they are
                    int reach = (int) Math.ceil(outside);
                    int target = base + Math.max(-reach, Math.min(reach, ground - base));
                    grade(level, pos, wx, wz, top, ground, target);
                }
            }
        }

        private void levelCore(ServerLevel level, BlockPos.MutableBlockPos pos, int wx, int wz, int top, boolean street) {
            int base = origin.getY();
            for (int y = top; y > base; y--) clear(level, pos.set(wx, y, wz));
            level.setBlock(pos.set(wx, base, wz), (street ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int y = base - 1; y >= level.getMinBuildHeight() && y > base - MAX_FILL_DEPTH; y--) {
                if (!loose(level, pos.set(wx, y, wz), level.getBlockState(pos))) break;
                level.setBlock(pos, Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        /** Moves one border column to {@code target}: grass on top, dirt under, nothing above. */
        private static void grade(ServerLevel level, BlockPos.MutableBlockPos pos, int wx, int wz, int top, int ground, int target) {
            for (int y = top; y > target; y--) clear(level, pos.set(wx, y, wz));
            if (target == ground) return;
            level.setBlock(pos.set(wx, target, wz), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (target > ground) {
                for (int y = target - 1; y > ground; y--) {
                    level.setBlock(pos.set(wx, y, wz), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            } else {
                for (int y = target - 1; y >= target - 3 && y >= level.getMinBuildHeight(); y--) {
                    level.setBlock(pos.set(wx, y, wz), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }

        private static void clear(ServerLevel level, BlockPos pos) {
            if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        /** Distance from a lot-relative column to the leveled area (house footprint plus front street); 0 inside. */
        private static double distanceOutside(int x, int z) {
            int width = TEMPLATE_SIZE.getX();
            int depth = TEMPLATE_SIZE.getZ();
            double house = rectDistance(x, z, 0, width - 1, 0, depth - 1);
            int streetX = RukiaHouseEncounter.RUKIA_OFFSET.getX();
            double street = rectDistance(x, z, Math.max(0, streetX - STREET_HALF_WIDTH),
                    Math.min(width - 1, streetX + STREET_HALF_WIDTH), depth, depth + STREET_LENGTH - 1);
            return Math.min(house, street);
        }

        private static double rectDistance(int x, int z, int minX, int maxX, int minZ, int maxZ) {
            int dx = Math.max(Math.max(minX - x, x - maxX), 0);
            int dz = Math.max(Math.max(minZ - z, z - maxZ), 0);
            return Math.sqrt((double) dx * dx + (double) dz * dz);
        }

        /** Width of the leveled front street, for tests. */
        public static int streetLength() { return STREET_LENGTH; }
    }
}
