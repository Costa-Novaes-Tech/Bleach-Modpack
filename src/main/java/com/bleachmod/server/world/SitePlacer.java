package com.bleachmod.server.world;

import com.bleachmod.BleachMod;
import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.StorySite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Places story-site templates in the world without ever damaging what a player (or the History Mode city) built:
 * a spot is refused unless every non-air block it would overwrite is natural terrain.
 * Markers (structure blocks in DATA mode) are read from the template, recorded as absolute positions and removed.
 */
public final class SitePlacer {
    private static final int CANDIDATE_STEP = 16;
    /** Plots whose real blocks are read before giving up; History Mode (a built city under a flat generator) asks for more. */
    public static final int DEFAULT_PLOTS_TO_INSPECT = 6;
    private static final int MAX_RELIEF = 6;

    private SitePlacer() {}

    /** A placed site: the template origin (lowest corner) and the absolute position of each marker. */
    public record Result(BlockPos origin, Map<String, BlockPos> markers) {
        /** Saves the site in {@link KarakuraSites} and syncs it to the players. */
        public void register(ServerLevel level, StorySite site) {
            KarakuraSites.get(level.getServer()).record(level.getServer(), site, level.dimension(), origin, markers, false);
        }
    }

    /**
     * Searches terrain on a ring around {@code center} (between {@code minDist} and {@code maxDist} blocks, horizontal)
     * and places the site there, centered on the chosen spot. Candidate order depends on {@code seed}.
     * Does not register the site; call {@link Result#register}. Returns null if the template is missing or no
     * natural terrain fits (the caller should {@link KarakuraSites#markAttemptFailed} and retry later).
     */
    public static Result place(ServerLevel level, StorySite site, BlockPos center, int minDist, int maxDist, long seed) {
        return place(level, site, center, minDist, maxDist, seed, DEFAULT_PLOTS_TO_INSPECT);
    }

    /** {@link #place(ServerLevel, StorySite, BlockPos, int, int, long)} reading up to {@code maxPlots} candidate plots. */
    public static Result place(ServerLevel level, StorySite site, BlockPos center, int minDist, int maxDist, long seed, int maxPlots) {
        return place(level, site, center, minDist, maxDist, seed, maxPlots, origin -> true);
    }

    /** Same, but a natural plot is only used when {@code accept} agrees with its template origin (it counts as inspected otherwise). */
    public static Result place(ServerLevel level, StorySite site, BlockPos center, int minDist, int maxDist, long seed, int maxPlots,
                               java.util.function.Predicate<BlockPos> accept) {
        StructureTemplate template = level.getStructureManager().get(site.template()).orElse(null);
        if (template == null) {
            BleachMod.LOGGER.warn("Story site template {} is missing", site.template());
            return null;
        }
        Vec3i size = template.getSize();
        var candidates = new ArrayList<BlockPos>();
        for (int dx = -maxDist; dx <= maxDist; dx += CANDIDATE_STEP) {
            for (int dz = -maxDist; dz <= maxDist; dz += CANDIDATE_STEP) {
                long distance = (long) dx * dx + (long) dz * dz;
                if (distance >= (long) minDist * minDist && distance <= (long) maxDist * maxDist) {
                    candidates.add(center.offset(dx - size.getX() / 2, 0, dz - size.getZ() / 2));
                }
            }
        }
        Collections.shuffle(candidates, new Random(seed ^ ((long) site.ordinal() * 0x9E3779B97F4A7C15L)));
        int remaining = maxPlots;
        for (BlockPos corner : candidates) {
            if (!looksSuitable(level, corner, size)) continue;
            Plot plot = inspect(level, corner, size);
            if (plot != null && accept.test(plot.origin())) {
                plot.prepare(level, size);
                return placeTemplate(level, template, plot.origin());
            }
            if (--remaining == 0) break;
        }
        return null;
    }

    /**
     * Places a site whose terrain is its own (the Dangai corridor in its void dimension): no search, no checks.
     */
    public static Result placeFixed(ServerLevel level, StorySite site, BlockPos origin) {
        StructureTemplate template = level.getStructureManager().get(site.template()).orElse(null);
        if (template == null) {
            BleachMod.LOGGER.warn("Story site template {} is missing", site.template());
            return null;
        }
        var size = template.getSize();
        for (int cx = origin.getX() >> 4; cx <= (origin.getX() + size.getX()) >> 4; cx++) {
            for (int cz = origin.getZ() >> 4; cz <= (origin.getZ() + size.getZ()) >> 4; cz++) level.getChunk(cx, cz);
        }
        return placeTemplate(level, template, origin);
    }

    /**
     * Buries a template below {@code top}: its ceiling ends {@code depth} blocks under {@code top.getY()} and it is
     * centered on top's x/z. The whole volume plus a one-block shell must be natural (cave air and water are fine: the
     * template's own walls seal the room) and the volume must hold no lava; a built block or lava refuses it, returning null and
     * changing nothing. Does not register the site.
     */
    public static boolean undergroundFits(ServerLevel level, StorySite site, BlockPos top, int depth) {
        StructureTemplate template = level.getStructureManager().get(site.template()).orElse(null);
        if (template == null) return false;
        Vec3i size = template.getSize();
        BlockPos origin = new BlockPos(top.getX() - size.getX() / 2, top.getY() - depth - size.getY() + 1,
                top.getZ() - size.getZ() / 2);
        if (origin.getY() - 1 < level.getMinBuildHeight()) return false;
        BoundingBox shell = BoundingBox.fromCorners(origin.offset(-1, -1, -1),
                origin.offset(size.getX(), size.getY(), size.getZ()));
        if (!level.getWorldBorder().isWithinBounds(new BlockPos(shell.minX(), 0, shell.minZ()))
                || !level.getWorldBorder().isWithinBounds(new BlockPos(shell.maxX(), 0, shell.maxZ()))) return false;
        for (int cx = shell.minX() >> 4; cx <= shell.maxX() >> 4; cx++) {
            for (int cz = shell.minZ() >> 4; cz <= shell.maxZ() >> 4; cz++) level.getChunk(cx, cz);
        }
        return onlyNatural(level, shell) && !hasLava(level, volume(origin, size));
    }

    public static Result placeUnderground(ServerLevel level, StorySite site, BlockPos top, int depth) {
        StructureTemplate template = level.getStructureManager().get(site.template()).orElse(null);
        if (template == null) {
            BleachMod.LOGGER.warn("Story site template {} is missing", site.template());
            return null;
        }
        Vec3i size = template.getSize();
        BlockPos origin = new BlockPos(top.getX() - size.getX() / 2, top.getY() - depth - size.getY() + 1,
                top.getZ() - size.getZ() / 2);
        if (origin.getY() - 1 < level.getMinBuildHeight()) return null;
        BoundingBox shell = BoundingBox.fromCorners(origin.offset(-1, -1, -1),
                origin.offset(size.getX(), size.getY(), size.getZ()));
        if (!level.getWorldBorder().isWithinBounds(new BlockPos(shell.minX(), 0, shell.minZ()))
                || !level.getWorldBorder().isWithinBounds(new BlockPos(shell.maxX(), 0, shell.maxZ()))) return null;
        for (int cx = shell.minX() >> 4; cx <= shell.maxX() >> 4; cx++) {
            for (int cz = shell.minZ() >> 4; cz <= shell.maxZ() >> 4; cz++) level.getChunk(cx, cz);
        }
        if (!onlyNatural(level, shell) || hasLava(level, volume(origin, size))) {
            BleachMod.LOGGER.info("Underground {} refused at {}: {}", site.id(), origin, refusal(level, shell, volume(origin, size)));
            return null;
        }
        return placeTemplate(level, template, origin);
    }

    /**
     * True if every non-air block in the box is natural terrain or vegetation (stone, dirt, sand, logs, leaves,
     * flowers, replaceable plants, grass, gravel, snow, clay, ores, still water). Unloaded space counts as not natural.
     */
    public static boolean onlyNatural(LevelReader level, BoundingBox box) {
        var pos = new BlockPos.MutableBlockPos();
        for (int y = box.minY(); y <= box.maxY(); y++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                for (int x = box.minX(); x <= box.maxX(); x++) {
                    pos.set(x, y, z);
                    if (!level.hasChunkAt(pos)) return false;
                    if (!isNatural(level.getBlockState(pos))) return false;
                }
            }
        }
        return true;
    }

    /** One block's verdict for {@link #onlyNatural}. */
    public static boolean isNatural(BlockState state) {
        if (state.isAir()) return true;
        var fluid = state.getFluidState();
        if (!fluid.isEmpty() && !fluid.is(FluidTags.WATER)) return false; // lava
        if (state.is(Blocks.WATER) || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS)
                || state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT)) return true;
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS)
                || state.canBeReplaced() || state.is(BlockTags.ICE) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)
                || state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES) || state.is(BlockTags.COPPER_ORES)
                || state.is(BlockTags.GOLD_ORES) || state.is(BlockTags.REDSTONE_ORES) || state.is(BlockTags.LAPIS_ORES)
                || state.is(BlockTags.DIAMOND_ORES) || state.is(BlockTags.EMERALD_ORES)
                || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY)
                || state.is(Blocks.BEDROCK) || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE)
                || state.is(Blocks.CACTUS) || state.is(Blocks.SUGAR_CANE) || state.is(Blocks.BAMBOO)
                || state.is(Blocks.VINE) || state.is(Blocks.MOSS_CARPET) || state.is(Blocks.SNOW)
                || state.is(Blocks.PUMPKIN) || state.is(Blocks.MELON) || state.is(Blocks.BROWN_MUSHROOM)
                || state.is(Blocks.RED_MUSHROOM)
                // Cave decoration and rare natural blocks of the underground.
                || state.is(Blocks.GLOW_LICHEN) || state.is(Blocks.CALCITE) || state.is(Blocks.DRIPSTONE_BLOCK)
                || state.is(Blocks.POINTED_DRIPSTONE) || state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.BUDDING_AMETHYST)
                || state.is(Blocks.AMETHYST_CLUSTER) || state.is(Blocks.LARGE_AMETHYST_BUD) || state.is(Blocks.MEDIUM_AMETHYST_BUD)
                || state.is(Blocks.SMALL_AMETHYST_BUD) || state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT)
                || state.is(Blocks.SPORE_BLOSSOM) || state.is(Blocks.HANGING_ROOTS) || state.is(Blocks.BIG_DRIPLEAF)
                || state.is(Blocks.BIG_DRIPLEAF_STEM) || state.is(Blocks.SMALL_DRIPLEAF) || state.is(Blocks.AZALEA)
                || state.is(Blocks.FLOWERING_AZALEA) || state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.MUD)
                || state.is(Blocks.SMOOTH_BASALT) || state.is(Blocks.BASALT) || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.OBSIDIAN) || state.is(Blocks.INFESTED_STONE) || state.is(Blocks.INFESTED_DEEPSLATE)
                || state.is(Blocks.COBWEB);
    }

    /** Marker name to absolute position for every structure block (DATA mode) of the template placed at origin. */
    public static Map<String, BlockPos> readMarkers(StructureTemplate template, BlockPos origin) {
        var markers = new LinkedHashMap<String, BlockPos>();
        for (var info : template.filterBlocks(origin, new StructurePlaceSettings(), Blocks.STRUCTURE_BLOCK)) {
            if (info.nbt() == null) continue;
            String name = info.nbt().getString("metadata");
            if (!name.isEmpty()) markers.put(name, info.pos());
        }
        return markers;
    }

    // ---- internals ----

    private static Result placeTemplate(ServerLevel level, StructureTemplate template, BlockPos origin) {
        var settings = new StructurePlaceSettings().setIgnoreEntities(true).setKeepLiquids(false);
        var markers = readMarkers(template, origin);
        if (!template.placeInWorld(level, origin, origin, settings, level.random, Block.UPDATE_CLIENTS)) return null;
        for (BlockPos pos : markers.values()) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return new Result(origin, markers);
    }

    /** Which block refused an underground volume, for the log. */
    private static String refusal(LevelReader level, BoundingBox shell, BoundingBox volume) {
        for (BlockPos pos : BlockPos.betweenClosed(shell.minX(), shell.minY(), shell.minZ(), shell.maxX(), shell.maxY(), shell.maxZ())) {
            if (!level.hasChunkAt(pos)) return "unloaded " + pos;
            var state = level.getBlockState(pos);
            if (!isNatural(state)) return state + " at " + pos.immutable();
        }
        for (BlockPos pos : BlockPos.betweenClosed(volume.minX(), volume.minY(), volume.minZ(), volume.maxX(), volume.maxY(), volume.maxZ())) {
            if (level.getBlockState(pos).getFluidState().is(FluidTags.LAVA)) return "lava " + level.getBlockState(pos) + " at " + pos.immutable();
        }
        return "unknown";
    }

    private static BoundingBox volume(BlockPos origin, Vec3i size) {
        return BoundingBox.fromCorners(origin, origin.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1));
    }

    /** True if any block in the box holds lava. Water (aquifers) is fine: the template replaces it and its walls hold it out. */
    static boolean hasLava(LevelReader level, BoundingBox box) {
        var pos = new BlockPos.MutableBlockPos();
        for (int y = box.minY(); y <= box.maxY(); y++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                for (int x = box.minX(); x <= box.maxX(); x++) {
                    if (level.getBlockState(pos.set(x, y, z)).getFluidState().is(FluidTags.LAVA)) return true;
                }
            }
        }
        return false;
    }

    /** Check the generator's terrain before asking the server to generate any remote chunks. */
    private static boolean looksSuitable(ServerLevel level, BlockPos corner, Vec3i size) {
        int width = size.getX();
        int depth = size.getZ();
        if (!level.getWorldBorder().isWithinBounds(corner)
                || !level.getWorldBorder().isWithinBounds(corner.offset(width - 1, 0, depth - 1))) return false;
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

    private static Plot inspect(ServerLevel level, BlockPos corner, Vec3i size) {
        int width = size.getX();
        int depth = size.getZ();
        var firstChunk = new ChunkPos(corner);
        var lastChunk = new ChunkPos(corner.offset(width - 1, 0, depth - 1));
        for (int cx = firstChunk.x; cx <= lastChunk.x; cx++) {
            for (int cz = firstChunk.z; cz <= lastChunk.z; cz++) level.getChunk(cx, cz);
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
        if (base + size.getY() > level.getMaxBuildHeight()) return null;

        // Everything the placement clears, fills or overwrites in each column must be natural.
        var pos = new BlockPos.MutableBlockPos();
        for (int z = 0; z < depth; z++) {
            for (int x = 0; x < width; x++) {
                int i = z * width + x;
                int from = Math.min(base, ground[i] + 1);
                int to = Math.max(surface[i], base + size.getY() - 1);
                for (int y = from; y <= to; y++) {
                    if (!isNatural(level.getBlockState(pos.set(corner.getX() + x, y, corner.getZ() + z)))) return null;
                }
            }
        }

        var origin = new BlockPos(corner.getX(), base, corner.getZ());
        var bounds = BoundingBox.fromCorners(origin.atY(lowest), origin.offset(width - 1, size.getY() - 1, depth - 1));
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
        void prepare(ServerLevel level, Vec3i size) {
            int width = size.getX();
            for (int z = 0; z < size.getZ(); z++) {
                for (int x = 0; x < width; x++) {
                    BlockPos column = origin.offset(x, 0, z);
                    int i = z * width + x;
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
