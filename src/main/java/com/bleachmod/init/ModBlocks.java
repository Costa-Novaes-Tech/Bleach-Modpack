package com.bleachmod.init;

import com.bleachmod.Reference;
import com.bleachmod.common.technique.SpiritFlameService;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Reference.MOD_ID);
    public static final RegistryObject<Block> SPIRIT_FLAME = BLOCKS.register("spirit_flame", () -> new Block(
            BlockBehaviour.Properties.of().noCollission().noOcclusion().instabreak().lightLevel(state -> 15)
                    .sound(SoundType.WOOL).noLootTable().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)) {
        @Override public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            SpiritFlameService.contact(level, pos, entity);
        }
    });
    /** Floor of the inner world of Senbonzakura. No item: it is placed only by its own place. */
    public static final RegistryObject<Block> INNER_MIRROR = BLOCKS.register("inner_mirror", com.bleachmod.common.world.mirror.MirrorBlock::new);
    /** The blossom of the cherry trees of the inner world: whole and pink, without the green of the common leaf, and with no petals of its own. */
    public static final RegistryObject<Block> INNER_BLOSSOM = BLOCKS.register("inner_blossom", () -> new Block(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(-1, 3_600_000).noLootTable().sound(net.minecraft.world.level.block.SoundType.CHERRY_LEAVES).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK).isValidSpawn((state, level, pos, type) -> false)));
    /** Floor of the inner world of Benihime: porcelain plates and the seam of cloth between them. No items either. */
    public static final RegistryObject<Block> SEWN_FLOOR = BLOCKS.register("sewn_floor", com.bleachmod.common.world.sewn.SewnFloorBlock::new);
    public static final RegistryObject<Block> SEWN_SEAM = BLOCKS.register("sewn_seam", com.bleachmod.common.world.sewn.SewnSeamBlock::new);
    private ModBlocks() { }
}
