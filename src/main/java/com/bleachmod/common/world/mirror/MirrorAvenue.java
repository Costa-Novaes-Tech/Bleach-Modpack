package com.bleachmod.common.world.mirror;

import com.bleachmod.init.ModBlocks;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

/**
 * The avenue as a list of blocks around the middle of its floor: cherry trees above, and under each one, upside down, the blade it really is.
 * The same list every time. Looking down the avenue is looking to +z.
 */
public final class MirrorAvenue {
    /** Half the width of the floor, and where it begins and ends; the trees stand {@link #SIDE} blocks to each side, one every {@link #STEP}. */
    public static final int HALF = 30, BACK = -14, SIDE = 19, STEP = 14, FIRST = 6, PAIRS = 3;
    public static final int FRONT = FIRST + (PAIRS - 1) * STEP + 12, TOP = 18, DEEP = 16, LOWEST_LEAF = 6;
    public record Part(BlockPos at, BlockState state) { }
    private MirrorAvenue() { }

    public static List<Part> build(boolean reflection) {
        var all = new LinkedHashMap<BlockPos, BlockState>(); var floor = ModBlocks.INNER_MIRROR.get().defaultBlockState().setValue(MirrorBlock.REFLECT, reflection);
        for (int z = BACK; z <= FRONT; z++) for (int x = -HALF; x <= HALF; x++) all.put(new BlockPos(x, 0, z), floor);
        for (int pair = 0; pair < PAIRS; pair++) for (int side = -1; side <= 1; side += 2) { var foot = new BlockPos(side * SIDE, 0, FIRST + pair * STEP); all.putAll(tree(foot, side, 40 + pair * 7 + side)); if (reflection) all.putAll(blade(foot, side)); }
        // The floor first, from the middle outwards: somebody is about to stand there.
        return all.entrySet().stream().sorted(Comparator.comparingInt(e -> e.getKey().getY() == 0 ? e.getKey().getX() * e.getKey().getX() + e.getKey().getZ() * e.getKey().getZ() : Integer.MAX_VALUE)).map(e -> new Part(e.getKey(), e.getValue())).toList();
    }
    /** A trunk of two by two that forks under a broad, layered crown leaning over the avenue. */
    public static Map<BlockPos, BlockState> tree(BlockPos foot, int side, long seed) {
        var all = new LinkedHashMap<BlockPos, BlockState>(); var random = RandomSource.create(seed); var log = Blocks.CHERRY_LOG.defaultBlockState(); var leaves = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true).setValue(LeavesBlock.DISTANCE, 1);
        double[][] clouds = {{-side * 1.0, 13.2, 0, 5.2, 3.7, 5.2}, {-side * 4.0, 10.2, 2.4, 3.7, 2.5, 3.6}, {side * 3.6, 10.8, -2.2, 3.7, 2.6, 3.6}, {side * .6, 16.0, .8, 3.0, 2.2, 3.0}, {-side * 1.8, 10.0, -3.8, 3.0, 2.2, 2.8}};
        for (var c : clouds) for (int x = (int) (c[0] - c[3] - 1); x <= c[0] + c[3] + 1; x++) for (int y = Math.max(LOWEST_LEAF, (int) (c[1] - c[4] - 1)); y <= Math.min(TOP, c[1] + c[4] + 1); y++) for (int z = (int) (c[2] - c[5] - 1); z <= c[2] + c[5] + 1; z++) {
            double far = Math.pow((x - c[0]) / c[3], 2) + Math.pow((y - c[1]) / c[4], 2) + Math.pow((z - c[2]) / c[5], 2);
            // Hollow inside, where nobody looks, and uneven outside.
            if (far <= .84 + random.nextDouble() * .3 && (far > .42 || y <= c[1] - c[4] * .55)) all.put(foot.offset(x, y, z), leaves);
        }
        for (int y = 1; y <= 8; y++) for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) all.put(foot.offset(x, y, z), log);
        int[][] limbs = {{-side * 4, 10, 2}, {side * 4, 11, -2}, {-side, 14, 0}, {-side * 2, 10, -4}};
        for (var limb : limbs) for (int i = 0; i <= 6; i++) { double k = i / 6.0; all.put(foot.offset((int) Math.round(limb[0] * k), (int) Math.round(8 + (limb[1] - 8) * k), (int) Math.round(limb[2] * k)), log); }
        return all;
    }
    /**
     * Three wide and one thick, its flat side to whoever walks the avenue and its edge towards the middle, with a slanted point far below.
     * It starts inside the floor, under the trunk, so that the tree and its blade are one thing.
     */
    public static Map<BlockPos, BlockState> blade(BlockPos foot, int side) {
        var all = new LinkedHashMap<BlockPos, BlockState>(); var edge = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState(); var flat = Blocks.SMOOTH_QUARTZ.defaultBlockState(); var back = Blocks.CALCITE.defaultBlockState();
        for (int x = 0; x < 2; x++) all.put(foot.offset(x, 0, 0), flat);
        // Counted from the back of the blade to its edge; like in a katana, the edge comes over to the back to make the point.
        for (int y = 1; y <= DEEP; y++) for (int k = 0; k < 3; k++) { int last = Math.min(2, (DEEP + 1 - y) / 2); if (k > last) continue; all.put(foot.offset(side < 0 ? k : 1 - k, -y, 0), k == last ? edge : k == 0 ? back : flat); }
        return all;
    }
}
