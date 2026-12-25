package com.bleachmod.common.world.mirror;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

/**
 * A cherry tree of the inner world: a trunk that widens where it meets the water, limbs, and a crown in uneven clumps whose underside hangs in strands.
 * Told for a tree on the left of the avenue: the trunk stands on the columns 0 and 1, and +x is towards the avenue. The other side is its mirror image.
 */
public final class MirrorTree {
    public static final int TOP = 18, LOWEST_LEAF = 6, TRUNK = 8;
    /** The crown never leaves its own stretch of the avenue, so no leaf belongs to two trees. */
    public static final int BACK = -6, FRONT = 7;
    private MirrorTree() { }

    public static Map<BlockPos, BlockState> grow(long seed) {
        var all = new LinkedHashMap<BlockPos, BlockState>(); var random = RandomSource.create(seed); var bark = Blocks.CHERRY_WOOD.defaultBlockState();
        var leaves = com.bleachmod.init.ModBlocks.INNER_BLOSSOM.get().defaultBlockState();
        // Middle and reach of each clump.
        double[][] clumps = {{1.6, 13.4, .5, 5.0, 3.0, 5.0}, {6.2, 11.6, 2.6, 3.9, 2.4, 3.5}, {-4.0, 12.0, -2.2, 3.7, 2.4, 3.6}, {4.4, 11.4, -3.4, 3.4, 2.1, 2.7}, {.2, 16.0, 1.0, 3.3, 2.0, 3.2}, {-2.2, 11.2, 4.4, 3.3, 2.1, 2.7}};
        for (var c : clumps) { c[0] += random.nextDouble() * 1.6 - .8; c[1] += random.nextDouble() * 1.4 - .7; c[2] += random.nextDouble() * 1.6 - .8; }
        double[][] lumps = new double[512][1]; for (var l : lumps) l[0] = random.nextDouble();
        for (int i = 0; i < clumps.length; i++) { var c = clumps[i];
            for (int x = (int) Math.floor(c[0] - c[3] - 1); x <= c[0] + c[3] + 1; x++) for (int z = Math.max(BACK, (int) Math.floor(c[2] - c[5] - 1)); z <= Math.min(FRONT, c[2] + c[5] + 1); z++) for (int y = (int) Math.floor(c[1] - c[4] - 1); y <= Math.min(TOP, c[1] + c[4] + 1); y++) {
                double far = Math.pow((x - c[0]) / c[3], 2) + Math.pow((y - c[1]) / c[4], 2) + Math.pow((z - c[2]) / c[5], 2);
                // Uneven by lumps of two blocks, so the outline is broken and not dusty; hollow where nobody looks.
                double lump = lumps[Math.floorMod((x >> 1) * 73 + (y >> 1) * 151 + (z >> 1) * 283 + i * 19, lumps.length)][0]; if (far <= .56 + lump * .68 && (far > .4 || y <= c[1] - c[4] * .5)) all.put(new BlockPos(x, y, z), leaves);
            }
        }
        // Strands: under half of its clumps the crown hangs lower, each column to its own length, and here and there a single one.
        var under = new HashMap<Long, BlockPos>(); for (var at : all.keySet()) under.merge(BlockPos.asLong(at.getX(), 0, at.getZ()), at, (a, b) -> a.getY() < b.getY() ? a : b);
        for (var at : under.values().stream().sorted(Comparator.comparingLong((BlockPos p) -> p.asLong())).toList()) {
            double lump = lumps[Math.floorMod((at.getX() >> 1) * 97 + (at.getZ() >> 1) * 211 + 7, lumps.length)][0]; int hang = random.nextInt(3) == 0 ? random.nextInt(3) : lump < .5 ? 0 : (int) Math.round(lump * 2.6) + random.nextInt(3) - 1;
            for (int k = 1; k <= hang && at.getY() - k >= LOWEST_LEAF; k++) all.put(at.below(k), leaves);
        }
        for (int y = 1; y <= TRUNK; y++) for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) all.put(new BlockPos(x, y, z), bark);
        // The foot: roots all around, some of them a block higher.
        for (int x = -1; x <= 2; x++) for (int z = -1; z <= 2; z++) { boolean corner = (x == -1 || x == 2) && (z == -1 || z == 2), trunk = x >= 0 && x <= 1 && z >= 0 && z <= 1; if (trunk) continue; if (!corner || random.nextInt(3) == 0) { all.put(new BlockPos(x, 1, z), bark); if (!corner && random.nextInt(3) == 0) all.put(new BlockPos(x, 2, z), bark); } }
        all.put(new BlockPos(-1, 1, random.nextInt(2) == 0 ? -2 : 3), bark);
        for (int i = 1; i < clumps.length; i++) { var c = clumps[i]; int from = i == 4 ? TRUNK : TRUNK - 1 + i % 2; for (int s = 0; s <= 8; s++) { double k = s / 8.0; all.put(new BlockPos((int) Math.round(.5 + (c[0] - .5) * k * .85), (int) Math.round(from + (c[1] - from) * Math.sqrt(k)), (int) Math.round(.5 + (c[2] - .5) * k * .85)), bark); } }
        return all;
    }
}
