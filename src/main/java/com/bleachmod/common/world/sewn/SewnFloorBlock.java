package com.bleachmod.common.world.sewn;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;

/** Ivory porcelain, the floor of the inner world of Benihime. The joint between two plates is drawn on the edge of the block, much thinner than a block. */
public final class SewnFloorBlock extends Block {
    public enum Joint implements StringRepresentable { NONE, NORTH, WEST, BOTH; @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); } }
    public static final EnumProperty<Joint> JOINT = EnumProperty.create("joint", Joint.class);
    public SewnFloorBlock() { super(ground(SoundType.CALCITE)); registerDefaultState(stateDefinition.any().setValue(JOINT, Joint.NONE)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(JOINT); }
    static BlockBehaviour.Properties ground(SoundType sound) { return BlockBehaviour.Properties.of().strength(-1, 3_600_000).noLootTable().sound(sound).pushReaction(PushReaction.BLOCK).isValidSpawn((state, level, pos, type) -> false); }
}
