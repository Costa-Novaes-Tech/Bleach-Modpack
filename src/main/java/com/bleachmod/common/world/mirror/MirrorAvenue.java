package com.bleachmod.common.world.mirror;

import com.bleachmod.init.ModBlocks;
import net.minecraft.core.*;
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
    /** The tree of {@link MirrorTree}, leaning over the avenue from this side of it. */
    public static Map<BlockPos, BlockState> tree(BlockPos foot, int side, long seed) {
        var all = new LinkedHashMap<BlockPos, BlockState>(); MirrorTree.grow(seed).forEach((at, state) -> all.put(foot.offset(-side * at.getX(), at.getY(), at.getZ()), state)); return all;
    }
    /**
     * Three wide and one thick, its flat side to whoever walks the avenue and its edge towards the middle, with a slanted point far below.
     * It starts inside the floor, under the trunk, so that the tree and its blade are one thing.
     */
    public static Map<BlockPos, BlockState> blade(BlockPos foot, int side) {
        var all = new LinkedHashMap<BlockPos, BlockState>(); var edge = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState(); var flat = Blocks.SMOOTH_QUARTZ.defaultBlockState(); var back = Blocks.CALCITE.defaultBlockState();
        for (int x = 0; x < 2; x++) all.put(foot.offset(-side * x, 0, 0), flat);
        // Counted from the back of the blade to its edge; like in a katana, the edge comes over to the back to make the point.
        for (int y = 1; y <= DEEP; y++) for (int k = 0; k < 3; k++) { int last = Math.min(2, (DEEP + 1 - y) / 2); if (k > last) continue; all.put(foot.offset(-side * k, -y, 0), k == last ? edge : k == 0 ? back : flat); }
        return all;
    }
}
