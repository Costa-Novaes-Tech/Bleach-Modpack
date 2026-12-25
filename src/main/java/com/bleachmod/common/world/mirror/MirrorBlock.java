package com.bleachmod.common.world.mirror;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;

/**
 * Still water one can stand on: the floor of the inner world of Senbonzakura. It reflects nothing by itself. What is seen in it is a second
 * building hanging under it, upside down, so it never flickers and is never left behind.
 */
public final class MirrorBlock extends HalfTransparentBlock {
    /** Whether whoever stands on it may have an image below: off in the floor that is measured without the reflection. */
    public static final BooleanProperty REFLECT = BooleanProperty.create("reflect");
    /** How much of the water a block draws: its own top; that of a square of two by two, being its north-west corner; or none, being the rest of one. A whole horizon of water then costs a quarter. */
    public static final IntegerProperty TILE = IntegerProperty.create("tile", 0, 2);
    /** The block of an endless floor that belongs at this column. */
    public static BlockState endless(BlockState water, int x, int z) { return water.setValue(TILE, (x & 1) == 0 && (z & 1) == 0 ? 1 : 2); }
    public MirrorBlock() {
        super(BlockBehaviour.Properties.of().strength(-1, 3_600_000).noLootTable().noOcclusion().sound(SoundType.AMETHYST).pushReaction(PushReaction.BLOCK)
                .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));
        registerDefaultState(stateDefinition.any().setValue(REFLECT, true).setValue(TILE, 0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(REFLECT, TILE); }
    @Override public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) { return true; }
    @Override public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) { return 0; }
    @Override public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1; }
    /** Whoever runs or lands on water raises waves, which the client draws, and no crumbs of a block. */
    @Override public boolean addRunningEffects(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.Entity entity) { return true; }
    @Override public boolean addLandingEffects(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, BlockState under, net.minecraft.world.entity.LivingEntity entity, int count) { return true; }
}
