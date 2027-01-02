package com.bleachmod.client.particle;

import com.bleachmod.Reference;
import com.bleachmod.init.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Placeholder particles of the Denreishinki order system (dark reiatsu, rift line, shock ring, soul light, lure ring). */
public final class OrderParticle extends TextureSheetParticle {
    private final float baseSize;
    private final float growth;

    private OrderParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
                          SpriteSet sprites, int life, float size, float growth, float gravity) {
        super(level, x, y, z, dx, dy, dz);
        xd = dx; yd = dy; zd = dz;
        lifetime = life + random.nextInt(Math.max(1, life / 4));
        quadSize = size;
        baseSize = size;
        this.growth = growth;
        this.gravity = gravity;
        hasPhysics = false;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float t = (float) age / lifetime;
        alpha = 1.0F - t;
        quadSize = baseSize * (1.0F + growth * t);
    }

    @Override public int getLightColor(float partial) { return 0xF000F0; }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    @Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class OrderRegistration {
        @SubscribeEvent
        public static void register(RegisterParticleProvidersEvent e) {
            reg(e, ModParticles.DARK_REIATSU.get(), 30, 0.18F, 0.4F, -0.01F);
            reg(e, ModParticles.RIFT_LINE.get(), 20, 0.5F, 0.0F, 0.0F);
            reg(e, ModParticles.SHOCK_RING.get(), 14, 0.5F, 6.0F, 0.0F);
            reg(e, ModParticles.SOUL_LIGHT.get(), 40, 0.12F, -0.3F, -0.02F);
            reg(e, ModParticles.LURE_RING.get(), 24, 0.6F, 4.0F, 0.0F);
        }

        private static void reg(RegisterParticleProvidersEvent e, SimpleParticleType type, int life, float size, float growth, float gravity) {
            e.registerSpriteSet(type, sprites -> (t, level, x, y, z, dx, dy, dz) ->
                    new OrderParticle(level, x, y, z, dx, dy, dz, sprites, life, size, growth, gravity));
        }
    }
}
