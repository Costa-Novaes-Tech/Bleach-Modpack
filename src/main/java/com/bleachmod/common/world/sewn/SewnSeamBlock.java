package com.bleachmod.common.world.sewn;

import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The seam across the floor: two folded hems of dark cloth and the thread that laces them. A full block to stand on; hems and thread rise one
 * pixel out of it and nobody bumps into them.
 */
public final class SewnSeamBlock extends Block {
    /** 0 the western hem, 1 the middle, 2 the eastern hem. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    /** The pattern repeats every four blocks from north to south. */
    public static final IntegerProperty RUN = IntegerProperty.create("run", 0, 3);
    public SewnSeamBlock() { super(SewnFloorBlock.ground(SoundType.WOOL)); registerDefaultState(stateDefinition.any().setValue(PART, 1).setValue(RUN, 0)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(PART, RUN); }
}
