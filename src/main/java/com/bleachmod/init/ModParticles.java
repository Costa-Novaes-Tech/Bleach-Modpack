package com.bleachmod.init;

import com.bleachmod.Reference;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.*;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Reference.MOD_ID);
    public static final RegistryObject<SimpleParticleType> SENBON_PETAL = TYPES.register("senbon_petal", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> DARK_REIATSU = TYPES.register("dark_reiatsu", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> RIFT_LINE = TYPES.register("rift_line", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> SHOCK_RING = TYPES.register("shock_ring", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> SOUL_LIGHT = TYPES.register("soul_light", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> LURE_RING = TYPES.register("lure_ring", () -> new SimpleParticleType(false));
    private ModParticles() { }
}
