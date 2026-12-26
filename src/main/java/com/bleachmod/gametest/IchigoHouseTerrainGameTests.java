package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.quest.RukiaHouseEncounter;
import com.bleachmod.server.world.IchigoHouseGeneration;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.Set;

/** Ichigo's house prepares its own ground: uneven stone and dirt, trees included. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class IchigoHouseTerrainGameTests {
    private static final int WIDTH = 72;
    private static final int HEIGHT = 27;
    private static final int DEPTH = 63;
    private static final int MARGIN = 24;
    private static final int SURFACE = 200;

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void houseLevelsUnevenTerrainAndFrontStreet(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = new BlockPos(14_000, 0, 14_000);
        // The test world has natural terrain, so build everything in the empty sky: a stone slab with hills on top.
        buildHills(level, corner, SURFACE);

        var plot = IchigoHouseGeneration.inspect(level, corner);
        helper.assertTrue(plot != null, "Uneven terrain with trees must still be accepted");
        var template = level.getStructureManager().get(Reference.id("ichigo_house")).orElse(null);
        helper.assertTrue(template != null, "ichigo_house template missing");
        plot.prepare(level);
        helper.assertTrue(template.placeInWorld(level, plot.origin(), plot.origin(), new StructurePlaceSettings()
                .setIgnoreEntities(true).setKeepLiquids(false), level.random, Block.UPDATE_CLIENTS), "Template was not placed");
        int base = plot.origin().getY();
        BlockPos origin = plot.origin();

        // 1. Filled below layer zero: no air or liquid under the house down to the old lowest ground.
        int deepest = SURFACE - 10;
        for (int z = 0; z < DEPTH; z++) {
            for (int x = 0; x < WIDTH; x++) {
                for (int y = deepest; y < base; y++) {
                    BlockState state = level.getBlockState(origin.offset(x, y - base, z));
                    helper.assertTrue(!state.isAir() && state.getFluidState().isEmpty(),
                            "Hole under the house (base-surface=" + (base - SURFACE) + ") at " + x + "," + (y - base) + "," + z + ": " + state.getBlock());
                }
            }
        }

        // 2. Above layer zero only the template remains: no terrain, no trees.
        Set<BlockPos> templateBlocks = templatePositions(template.save(new CompoundTag()));
        for (int z = 0; z < DEPTH; z++) {
            for (int x = 0; x < WIDTH; x++) {
                for (int y = 1; y < HEIGHT; y++) {
                    if (templateBlocks.contains(new BlockPos(x, y, z))) continue;
                    BlockState state = level.getBlockState(origin.offset(x, y, z));
                    helper.assertTrue(state.isAir(),
                            "Leftover " + state.getBlock() + " inside the house volume at " + x + "," + y + "," + z);
                }
            }
        }
        // Nothing above the volume, and no tree or leaf anywhere in the graded area around it.
        for (int z = -MARGIN; z < DEPTH + IchigoHouseGeneration.Plot.streetLength() + MARGIN; z++) {
            for (int x = -MARGIN; x < WIDTH + MARGIN; x++) {
                boolean insideBox = x >= 0 && x < WIDTH && z >= 0 && z < DEPTH;
                boolean graded = Math.max(Math.max(-x, x - (WIDTH - 1)), Math.max(-z, z - (DEPTH + IchigoHouseGeneration.Plot.streetLength() - 1))) <= 12;
                if (!graded) continue;
                for (int y = base + (insideBox ? HEIGHT : 1); y < base + HEIGHT + 24; y++) {
                    BlockState state = level.getBlockState(origin.offset(x, y - base, z));
                    helper.assertTrue(insideBox ? state.isAir() : (!state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)),
                            "Tree or terrain left at " + x + "," + (y - base) + "," + z + ": " + state.getBlock());
                }
            }
        }
        // The border meets the lot at no more than one block of height.
        for (int z = 4; z < DEPTH - 4; z += 3) {
            int west = groundY(level, origin.offset(-1, 0, z), base + 40);
            int east = groundY(level, origin.offset(WIDTH, 0, z), base + 40);
            helper.assertTrue(Math.abs(west - base) <= 1 && Math.abs(east - base) <= 1,
                    "Border not graded at z=" + z + ": west " + (west - base) + ", east " + (east - base));
        }

        // 3. The front street (the approach used by the opening Rukia) is leveled and walkable.
        int streetX = RukiaHouseEncounter.RUKIA_OFFSET.getX();
        int previous = base;
        for (int z = DEPTH - 1; z < DEPTH + IchigoHouseGeneration.Plot.streetLength() + 6; z++) {
            BlockPos column = origin.offset(streetX, 0, z);
            int ground = groundY(level, column, base + 40);
            helper.assertTrue(Math.abs(ground - previous) <= 1, "Step of " + (ground - previous) + " blocks on the street at z=" + z);
            helper.assertTrue(level.getBlockState(column.atY(ground + 1)).getCollisionShape(level, column.atY(ground + 1)).isEmpty()
                            && level.getBlockState(column.atY(ground + 2)).getCollisionShape(level, column.atY(ground + 2)).isEmpty(),
                    "No headroom on the street at z=" + z);
            if (z < DEPTH + IchigoHouseGeneration.Plot.streetLength()) {
                helper.assertTrue(ground == base, "Street not level with the house floor at z=" + z + ": " + (ground - base));
            }
            previous = ground;
        }
        helper.succeed();
    }

    /** y of the highest block that has a full top face, scanning down from {@code from}. */
    private static int groundY(ServerLevel level, BlockPos column, int from) {
        for (int y = from; y > level.getMinBuildHeight(); y--) {
            BlockPos pos = column.atY(y);
            if (level.getBlockState(pos).isFaceSturdy(level, pos, net.minecraft.core.Direction.UP)) return y;
        }
        return level.getMinBuildHeight();
    }

    private static Set<BlockPos> templatePositions(CompoundTag saved) {
        Set<BlockPos> out = new HashSet<>();
        ListTag blocks = saved.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < blocks.size(); i++) {
            ListTag pos = blocks.getCompound(i).getList("pos", Tag.TAG_INT);
            out.add(new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2)));
        }
        return out;
    }

    /** Rolling stone and dirt hills with a pit under the house, a tree inside the lot, one on the street and one in the border. */
    private static void buildHills(ServerLevel level, BlockPos corner, int surface) {
        for (int z = -MARGIN - 4; z < DEPTH + IchigoHouseGeneration.Plot.streetLength() + MARGIN + 4; z++) {
            for (int x = -MARGIN - 4; x < WIDTH + MARGIN + 4; x++) {
                int bump = (int) Math.round(8 + 6 * Math.sin(x / 9.0) * Math.cos(z / 11.0));
                if (x >= 10 && x < 20 && z >= 10 && z < 20) bump = -6; // a pit with vertical walls
                BlockPos column = corner.offset(x, 0, z);
                int top = surface + bump;
                // A reused test world still holds the previous run's house: clear the sky above the new surface first.
                for (int y = top + 1; y < surface + 70; y++) {
                    if (!level.getBlockState(column.atY(y)).isAir()) level.setBlock(column.atY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
                for (int y = surface - 12; y <= top; y++) {
                    BlockState state = y < top - 3 ? Blocks.STONE.defaultBlockState()
                            : y < top ? Blocks.DIRT.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
                    level.setBlock(column.atY(y), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
        tree(level, corner.offset(30, 0, 30), surface);
        tree(level, corner.offset(RukiaHouseEncounter.RUKIA_OFFSET.getX(), 0, DEPTH + 7), surface);
        tree(level, corner.offset(-6, 0, 30), surface);
        tree(level, corner.offset(WIDTH + 5, 0, 40), surface);
    }

    private static void tree(ServerLevel level, BlockPos column, int surface) {
        int bump = (int) Math.round(8 + 6 * Math.sin((column.getX() - 14_000) / 9.0) * Math.cos((column.getZ() - 14_000) / 11.0));
        int top = surface + bump;
        for (int y = 1; y <= 7; y++) level.setBlock(column.atY(top + y), Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 5; dy <= 9; dy++) {
                    if (dx == 0 && dz == 0 && dy < 8) continue;
                    if (Math.abs(dx) + Math.abs(dz) + Math.abs(dy - 7) > 4) continue;
                    level.setBlock(column.offset(dx, 0, dz).atY(top + dy), Blocks.OAK_LEAVES.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }
}
