package com.bleachmod.common.world.sewn;

import com.bleachmod.init.ModBlocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The sewn world of Benihime, as numbers: porcelain plates of 13 x 17 with a thin joint, cut from north to south by a seam of cloth three blocks wide.
 * Everything repeats every {@link #SPACING} blocks, so each player's place, their own or a borrowed one, has the seam through its middle.
 */
public final class SewnLayout {
    /** Same as InnerWorldSlots.SPACING (checked by a GameTest); kept here because the ground is made without the server's services. */
    public static final int SPACING = 512;
    /** Height of the floor blocks: feet are one above. */
    public static final int FLOOR = 63;
    public static final int PLATE_X = 13, PLATE_Z = 17;
    /** Radius of the room the curtain closes, from the middle of the place. The player never gets further than 48 on each axis. */
    public static final double ROOM = 84;
    /** Where the needle stands: north of the middle, on the seam. */
    public static final int NEEDLE = -13;
    /** Blocks between two large stitches, all of them beyond the needle. */
    public static final double STITCH = 3.6;
    private SewnLayout() { }

    /** From a coordinate of the world to one counted from the middle of its place: -256..255. */
    public static int local(int world) { return Math.floorMod(world + SPACING / 2, SPACING) - SPACING / 2; }
    /** The middle of the place this coordinate belongs to. */
    public static int middle(int world) { return world - local(world); }
    public static double middle(double world) { return Math.rint(world / SPACING) * SPACING; }

    public static boolean seam(int x) { return Math.abs(x) <= 1; }
    /** Which edges of this block carry a joint, counted from the middle of the place. Every row of plates starts a little further than the one before. */
    public static SewnFloorBlock.Joint joint(int x, int z) {
        int row = Math.floorDiv(z + PLATE_Z / 2, PLATE_Z); boolean north = Math.floorMod(z + PLATE_Z / 2, PLATE_Z) == 0, west = Math.floorMod(x + PLATE_X / 2 + row * 5, PLATE_X) == 0;
        return north ? west ? SewnFloorBlock.Joint.BOTH : SewnFloorBlock.Joint.NORTH : west ? SewnFloorBlock.Joint.WEST : SewnFloorBlock.Joint.NONE;
    }
    /** What the floor is made of there, by world coordinates. */
    public static BlockState floor(int worldX, int worldZ) {
        int x = local(worldX), z = local(worldZ);
        if (seam(x)) return ModBlocks.SEWN_SEAM.get().defaultBlockState().setValue(SewnSeamBlock.PART, x + 1).setValue(SewnSeamBlock.RUN, Math.floorMod(z, 16));
        return ModBlocks.SEWN_FLOOR.get().defaultBlockState().setValue(SewnFloorBlock.JOINT, joint(x, z));
    }
}
