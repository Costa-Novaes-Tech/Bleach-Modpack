package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Isolated v21 material pair; the v20 renderer remains the fallback. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RyujinSmokeV21Material {
    private static ShaderInstance smoke;
    private static ShaderInstance skullBase;
    private static ShaderInstance core;

    private RyujinSmokeV21Material() { }

    public static boolean enabled() { return !"false".equalsIgnoreCase(System.getProperty("bleachmod.ryujinSmokeV21", "true")); }
    public static boolean opaqueCoreExperimentEnabled() { return Boolean.getBoolean("bleachmod.ryujinOpaqueCoreExperiment"); }
    public static boolean ready() { return smoke != null && skullBase != null; }
    public static boolean opaqueCoreExperimentReady() { return opaqueCoreExperimentEnabled() && core != null; }
    public static boolean active() { return enabled() && ready() && !Boolean.getBoolean("bleachmod.ryujinLegacySkull"); }
    public static ShaderInstance smokeShader() { return smoke == null ? RyujinSolarShader.get() : smoke; }
    public static ShaderInstance skullBaseShader() { return skullBase == null ? RyujinSkullMaterial.get() : skullBase; }
    public static ShaderInstance coreShader() { return core; }

    static boolean productionReady(Object smokeShader, Object skullBaseShader) {
        return smokeShader != null && skullBaseShader != null;
    }

    @SubscribeEvent
    public static void register(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), Reference.id("ryujin_smoke_v21"),
                    DefaultVertexFormat.NEW_ENTITY), loaded -> smoke = loaded);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), Reference.id("ryujin_skull_base_v21"),
                    DefaultVertexFormat.NEW_ENTITY), loaded -> skullBase = loaded);
        } catch (java.io.IOException | RuntimeException error) {
            smoke = null;
            skullBase = null;
            LogUtils.getLogger().warn("Ryujin smoke v21 unavailable; retaining v20 rendering", error);
        }
        core = null;
        if (opaqueCoreExperimentEnabled()) {
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), Reference.id("ryujin_smoke_core"),
                        DefaultVertexFormat.POSITION_COLOR), loaded -> core = loaded);
            } catch (java.io.IOException | RuntimeException error) {
                core = null;
                LogUtils.getLogger().warn("Ryujin experimental opaque core shader unavailable; production v21 unaffected", error);
            }
        }
    }
}
