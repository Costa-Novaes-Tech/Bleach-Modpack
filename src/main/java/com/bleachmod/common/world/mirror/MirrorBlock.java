package com.bleachmod.common.world.mirror;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;

/**
 * Still water one can stand on: the floor of the inner world of Senbonzakura. It reflects nothing by itself. What is seen in it is a second
 * building hanging under it, upside down, so it never flickers and is never left behind.
 */
public final class MirrorBlock extends HalfTransparentBlock {
    /** Whether whoever stands on it may have an image below: off in the floor that is measured without the reflection. */
    public static final BooleanProperty REFLECT = BooleanProperty.create("reflect");
    public MirrorBlock() {
        super(BlockBehaviour.Properties.of().strength(-1, 3_600_000).noLootTable().noOcclusion().sound(SoundType.AMETHYST).pushReaction(PushReaction.BLOCK)
                .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));
        registerDefaultState(stateDefinition.any().setValue(REFLECT, true));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(REFLECT); }
    @Override public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) { return true; }
    @Override public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) { return 0; }
    @Override public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1; }
}
