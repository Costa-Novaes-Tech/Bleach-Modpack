package com.bleachmod.client.gui;

import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutScreen;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.Properties;

/**
 * Native in-game Bleach Graphics, Shaders & RPG Camera Menu built on {@link LayoutScreen}.
 * Layout: {@code assets/bleachmod/gui_layouts/graphics_menu.json}.
 */
public final class BleachGraphicsScreen extends LayoutScreen {
    private final Path shaderConfigPath;
    private final Properties shaderProps;
    private boolean shaderDirty = false;
    private String statusMessage = "";

    public BleachGraphicsScreen() {
        super(Component.translatable("screen.bleachmod.graphics"), "graphics_menu");
        this.shaderConfigPath = ShaderProfileService.configPath();
        this.shaderProps = ShaderProfileService.load(shaderConfigPath);
        this.statusMessage = "Perfil atual: " + ShaderProfileService.detectPresetLabel(shaderProps);
    }

    @Override
    protected LayoutContext context() {
        LayoutContext ctx = new LayoutContext();
        ctx.text("title", title);
        ctx.text("preset_status", statusMessage);
        ctx.text("sec_presets", "Perfis de Shaders (Bleach G3-Proto v7)");
        ctx.text("sec_shader_toggles", "Recursos do Shaderpack (Oculus)");
        ctx.text("sec_camera_vfx", "Câmera RPG, Clima & Combate");

        // 4 Shader Profile Presets
        String currentPreset = ShaderProfileService.detectPresetLabel(shaderProps);
        ctx.text("preset_ultra_label", ShaderProfileService.Preset.ULTRA_LEVE.displayName);
        ctx.flag("preset_ultra_ok", !currentPreset.equals(ShaderProfileService.Preset.ULTRA_LEVE.displayName));
        ctx.text("preset_light_label", ShaderProfileService.Preset.LIGHT.displayName);
        ctx.flag("preset_light_ok", !currentPreset.equals(ShaderProfileService.Preset.LIGHT.displayName));
        ctx.text("preset_bal_label", ShaderProfileService.Preset.BALANCED.displayName);
        ctx.flag("preset_bal_ok", !currentPreset.equals(ShaderProfileService.Preset.BALANCED.displayName));
        ctx.text("preset_high_label", ShaderProfileService.Preset.HIGH.displayName);
        ctx.flag("preset_high_ok", !currentPreset.equals(ShaderProfileService.Preset.HIGH.displayName));

        // Left column: Individual Shader Toggles
        ctx.text("sh_shadows_label", "Sombras: " + onOff(ShaderProfileService.getBool(shaderProps, "BLEACH_SHADOWS", true)));
        ctx.text("sh_shadows_btn", toggleWord(ShaderProfileService.getBool(shaderProps, "BLEACH_SHADOWS", true)));
        ctx.text("sh_clouds_label", "Nuvens Vol.: " + onOff(ShaderProfileService.getBool(shaderProps, "BLEACH_VOLUMETRIC_CLOUDS", true)));
        ctx.text("sh_clouds_btn", toggleWord(ShaderProfileService.getBool(shaderProps, "BLEACH_VOLUMETRIC_CLOUDS", true)));
        ctx.text("sh_bloom_label", "Bloom: " + onOff(ShaderProfileService.getBool(shaderProps, "BLEACH_BLOOM", false)));
        ctx.text("sh_bloom_btn", toggleWord(ShaderProfileService.getBool(shaderProps, "BLEACH_BLOOM", false)));
        ctx.text("sh_godrays_label", "Godrays: " + onOff(ShaderProfileService.getBool(shaderProps, "BLEACH_GODRAYS", false)));
        ctx.text("sh_godrays_btn", toggleWord(ShaderProfileService.getBool(shaderProps, "BLEACH_GODRAYS", false)));
        ctx.text("sh_wind_label", "Vento Shader: " + onOff(ShaderProfileService.getBool(shaderProps, "BLEACH_WIND_ANIM", true)));
        ctx.text("sh_wind_btn", toggleWord(ShaderProfileService.getBool(shaderProps, "BLEACH_WIND_ANIM", true)));

        boolean lodOn = ClientVisualConfig.DISTANT_HORIZON_LOD.get();
        int lodChunks = ClientVisualConfig.DISTANT_HORIZON_RADIUS.get();
        ctx.text("sh_lod_label", "Horizonte LOD: " + (lodOn ? (lodChunks + "c") : "OFF"));
        ctx.text("sh_lod_btn", "Trocar");

        // Right column: RPG Camera, Biome Weather, Combat Feel, Photon
        ClientVisualConfig.RpgCameraMode camMode = ClientVisualConfig.RPG_CAMERA_MODE.get();
        String camText = switch (camMode) {
            case OTS -> "Ombro 360";
            case CENTERED -> "Central";
            case VANILLA -> "Vanilla";
        };
        ctx.text("cam_mode_label", "Câmera: " + camText);
        ctx.text("cam_mode_btn", "Trocar");

        boolean lockOn = ClientVisualConfig.RPG_LOCK_ON.get();
        ctx.text("cam_lock_label", "Lock-On: " + onOff(lockOn));
        ctx.text("cam_lock_btn", toggleWord(lockOn));

        boolean stormWind = ClientVisualConfig.ATMOSPHERIC_WIND.get();
        ctx.text("vfx_wind_label", "Clima/Ventos: " + onOff(stormWind));
        ctx.text("vfx_wind_btn", toggleWord(stormWind));

        boolean combatFeel = ClientVisualConfig.COMBAT_FEEL.get();
        ctx.text("vfx_combat_label", "Combat Feel: " + onOff(combatFeel));
        ctx.text("vfx_combat_btn", toggleWord(combatFeel));

        boolean photon = ClientVisualConfig.PHOTON_PILOT.get();
        ctx.text("vfx_photon_label", "Photon VFX: " + onOff(photon));
        ctx.text("vfx_photon_btn", toggleWord(photon));

        boolean humanoidV7 = ClientVisualConfig.ARTICULATED_HUMANOID.get();
        ctx.text("vfx_v7_label", "Modelo 3D v7: " + onOff(humanoidV7));
        ctx.text("vfx_v7_btn", toggleWord(humanoidV7));

        ctx.flag("apply_ok", true);
        ctx.text("apply_label", shaderDirty
                ? "Aplicar e Recarregar Shaders (Alterações pendentes)"
                : "Aplicar e Recarregar Shaders Agora");
        return ctx;
    }

    @Override
    protected void onAction(String action) {
        switch (action) {
            case "preset:ultra" -> selectPreset(ShaderProfileService.Preset.ULTRA_LEVE);
            case "preset:light" -> selectPreset(ShaderProfileService.Preset.LIGHT);
            case "preset:balanced" -> selectPreset(ShaderProfileService.Preset.BALANCED);
            case "preset:high" -> selectPreset(ShaderProfileService.Preset.HIGH);
            case "toggle:shadows" -> toggleShader("BLEACH_SHADOWS", true);
            case "toggle:clouds" -> toggleShader("BLEACH_VOLUMETRIC_CLOUDS", true);
            case "toggle:bloom" -> toggleShader("BLEACH_BLOOM", false);
            case "toggle:godrays" -> toggleShader("BLEACH_GODRAYS", false);
            case "toggle:wind" -> toggleShader("BLEACH_WIND_ANIM", true);
            case "cycle:lod" -> cycleHorizonLod();
            case "cycle:camera" -> {
                ClientVisualConfig.RpgCameraMode next = switch (ClientVisualConfig.RPG_CAMERA_MODE.get()) {
                    case OTS -> ClientVisualConfig.RpgCameraMode.CENTERED;
                    case CENTERED -> ClientVisualConfig.RpgCameraMode.VANILLA;
                    case VANILLA -> ClientVisualConfig.RpgCameraMode.OTS;
                };
                ClientVisualConfig.RPG_CAMERA_MODE.set(next);
                statusMessage = "Câmera RPG alterada para: " + next.name();
            }
            case "toggle:lockon" -> {
                boolean next = !ClientVisualConfig.RPG_LOCK_ON.get();
                ClientVisualConfig.RPG_LOCK_ON.set(next);
                statusMessage = "Lock-On Híbrido: " + onOff(next);
            }
            case "toggle:stormwind" -> {
                boolean next = !ClientVisualConfig.ATMOSPHERIC_WIND.get();
                ClientVisualConfig.ATMOSPHERIC_WIND.set(next);
                statusMessage = "Clima/Tempestades por bioma: " + onOff(next);
            }
            case "toggle:combatfeel" -> {
                boolean next = !ClientVisualConfig.COMBAT_FEEL.get();
                ClientVisualConfig.COMBAT_FEEL.set(next);
                statusMessage = "Combat Feel (Hitstop/Pulso/Lunge): " + onOff(next);
            }
            case "toggle:photon" -> {
                boolean next = !ClientVisualConfig.PHOTON_PILOT.get();
                ClientVisualConfig.PHOTON_PILOT.set(next);
                statusMessage = "Photon VFX: " + onOff(next);
            }
            case "toggle:humanoidv7" -> {
                boolean next = !ClientVisualConfig.ARTICULATED_HUMANOID.get();
                ClientVisualConfig.ARTICULATED_HUMANOID.set(next);
                statusMessage = "Modelo Articulado v7 + Camadas 3D: " + onOff(next);
            }
            case "apply_shaders" -> applyAndReload();
            default -> { }
        }
    }

    private void selectPreset(ShaderProfileService.Preset preset) {
        ShaderProfileService.applyPreset(shaderProps, preset);
        shaderDirty = true;
        statusMessage = "Perfil selecionado: " + preset.displayName + " (clique em Aplicar para recarregar)";
    }

    private void toggleShader(String key, boolean fallback) {
        ShaderProfileService.toggleBool(shaderProps, key, fallback);
        shaderDirty = true;
        statusMessage = "Ajuste pendente (" + ShaderProfileService.detectPresetLabel(shaderProps) + ") — clique em Aplicar";
    }

    private void cycleHorizonLod() {
        boolean on = ClientVisualConfig.DISTANT_HORIZON_LOD.get();
        int r = ClientVisualConfig.DISTANT_HORIZON_RADIUS.get();
        if (!on) {
            ClientVisualConfig.DISTANT_HORIZON_LOD.set(true);
            ClientVisualConfig.DISTANT_HORIZON_RADIUS.set(14);
            statusMessage = "Horizonte LOD Névoa: 14 chunks (224m — Ultra-Leve)";
        } else if (r < 17) {
            ClientVisualConfig.DISTANT_HORIZON_RADIUS.set(18);
            statusMessage = "Horizonte LOD Névoa: 18 chunks (288m — Padrão Nítido)";
        } else if (r < 22) {
            ClientVisualConfig.DISTANT_HORIZON_RADIUS.set(24);
            statusMessage = "Horizonte LOD Névoa: 24 chunks (384m — Amplo)";
        } else {
            ClientVisualConfig.DISTANT_HORIZON_LOD.set(false);
            statusMessage = "Horizonte LOD Névoa: OFF";
        }
        com.bleachmod.client.lod.HorizonLodRenderer.invalidateAllRegions();
    }

    private void applyAndReload() {
        boolean saved = ShaderProfileService.save(shaderConfigPath, shaderProps);
        if (!saved) {
            statusMessage = "Erro ao salvar arquivo do shaderpack.";
            return;
        }
        shaderDirty = false;
        boolean reloaded = ShaderProfileService.reloadOculusLive();
        statusMessage = reloaded
                ? "Shaders recarregados ao vivo! Perfil: " + ShaderProfileService.detectPresetLabel(shaderProps)
                : "Config salva (" + ShaderProfileService.detectPresetLabel(shaderProps) + ") — Oculus inativo.";
    }

    private static String onOff(boolean v) {
        return v ? "ON" : "OFF";
    }

    private static String toggleWord(boolean v) {
        return v ? "Desligar" : "Ligar";
    }
}
