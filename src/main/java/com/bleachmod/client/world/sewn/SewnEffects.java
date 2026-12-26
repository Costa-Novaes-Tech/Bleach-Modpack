package com.bleachmod.client.world.sewn;

import com.bleachmod.Reference;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.*;

/** Sky, fog color and light of the inner world of Benihime: no sun, no clouds, a clear light that is slightly warm. */
public final class SewnEffects extends DimensionSpecialEffects {
    /** Where the black fog begins and where it is whole. */
    static final float FOG_FROM = 26, FOG_TO = 96;
    private static final Vector3f LIGHT = new Vector3f(1, .95F, .905F), OPEN = new Vector3f(1, .885F, .85F);
    private SewnEffects() { super(Float.NaN, false, SkyType.NONE, false, false); }

    @Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup { @SubscribeEvent public static void effects(RegisterDimensionSpecialEffectsEvent e) { e.register(com.bleachmod.server.world.BleachDimensions.INNER_WORLD_BENIHIME.location(), new SewnEffects()); } }

    @Override public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) { return Vec3.ZERO; }
    @Override public boolean isFoggyAt(int x, int z) { return false; }
    @Override public boolean renderClouds(ClientLevel level, int ticks, float partial, PoseStack pose, double x, double y, double z, Matrix4f projection) { return true; }
    @Override public boolean renderSnowAndRain(ClientLevel level, int ticks, float partial, LightTexture light, double x, double y, double z) { return true; }
    @Override public boolean tickRain(ClientLevel level, int ticks, Camera camera) { return true; }
    @Override public boolean renderSky(ClientLevel level, int ticks, float partial, PoseStack pose, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) { SewnWorldClient.sky(level, partial, pose, camera, projection); return true; }
    /** The same everywhere: nothing here gives light and nothing takes it. */
    @Override public void adjustLightmapColors(ClientLevel level, float partial, float skyDarken, float skyLight, float blockLight, int x, int y, Vector3f colors) { colors.set(LIGHT).lerp(OPEN, SewnWorldClient.opened(partial)); }
}
