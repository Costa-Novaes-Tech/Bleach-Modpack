package com.bleachmod.common.world.mirror;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

/**
 * The inner world of Senbonzakura as it is laid out around the middle of a place: ten pairs of trees along +z, towards the moon. The floor is
 * the whole dimension and what is seen in it is drawn by the client. Hearing the name, pair by pair, a tree gives way to its blade.
 */
public final class MirrorWorld {
    /** The inner side of a trunk stands {@link #SIDE} columns from the middle one: thirty-five are free between the roots. */
    public static final int PAIRS = 10, FIRST = -15, STEP = 14, SIDE = 20;
    /** Ticks between one pair and the next, and from the start of a pair until its trees are really taken away, already covered by petals. */
    public static final int BEAT = 8, COVER = 3;
    /** Ticks a tree takes to come apart and a blade to stand, and the whole scene. */
    public static final int CHANGE = 14, SCENE = (PAIRS - 1) * BEAT + CHANGE;
    /** The blade: how high it stands, how wide it is, and how many different trees there are. */
    public static final int HIGH = 18, VARIANTS = 5; public static final double WIDE = 2.4;
    public record Part(BlockPos at, BlockState tree, BlockState blade) { }
    private MirrorWorld() { }

    public static int foot(int pair) { return FIRST + pair * STEP; }
    /** Which of the trees stands there: never the same one opposite nor next to itself. */
    public static int variant(int pair, int side) { return Math.floorMod(pair * 2 + (side < 0 ? 0 : 3), VARIANTS); }
    private static final List<Map<BlockPos, BlockState>> GROWN = new ArrayList<>();
    /** Told for the left side; see {@link MirrorTree}. */
    public static synchronized Map<BlockPos, BlockState> tree(int variant) { while (GROWN.size() < VARIANTS) GROWN.add(MirrorTree.grow(41 + GROWN.size() * 13L)); return GROWN.get(variant); }

    /** Everything that changes in one pair: what is there while it is a tree and when it is a blade. The blade itself is drawn; here is only what stops a body. */
    public static List<Part> pair(int pair) {
        var air = Blocks.AIR.defaultBlockState(); var solid = Blocks.BARRIER.defaultBlockState(); var parts = new LinkedHashMap<BlockPos, Part>();
        for (int side = -1; side <= 1; side += 2) { int s = side;
            tree(variant(pair, side)).forEach((at, state) -> { var there = new BlockPos(s * (SIDE - at.getX()), at.getY(), foot(pair) + at.getZ()); parts.put(there, new Part(there, state, air)); });
            for (int y = 1; y <= HIGH - 2; y++) for (int x = 0; x < 2; x++) { var there = new BlockPos(s * (SIDE - x), y, foot(pair)); var old = parts.get(there); parts.put(there, new Part(there, old == null ? air : old.tree(), solid)); }
        }
        return List.copyOf(parts.values());
    }
}
