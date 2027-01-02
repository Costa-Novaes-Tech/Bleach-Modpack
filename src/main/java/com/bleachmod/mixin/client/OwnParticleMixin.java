package com.bleachmod.mixin.client;

import com.bleachmod.client.comfort.OwnParticles;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.*;

/** Remembers whose power a particle came from: it is created while its owner's effect is running. */
@Mixin(Particle.class)
public abstract class OwnParticleMixin implements OwnParticles.Marked {
    @Unique private final boolean bleachmod$own = OwnParticles.marking();
    @Override public boolean bleachmod$own() { return bleachmod$own; }
}
