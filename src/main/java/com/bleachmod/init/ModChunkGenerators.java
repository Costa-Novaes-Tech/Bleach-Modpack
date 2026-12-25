package com.bleachmod.init;

import com.bleachmod.Reference;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.registries.DeferredRegister;

public final class ModChunkGenerators {
    public static final DeferredRegister<Codec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, Reference.MOD_ID);
    static { GENERATORS.register("sewn_ground", () -> com.bleachmod.common.world.sewn.SewnGround.CODEC); }
    private ModChunkGenerators() { }
}
