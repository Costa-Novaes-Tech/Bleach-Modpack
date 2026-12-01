package com.bleachmod.client.gui;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Reads, edits, and applies official quality presets & individual shader options for
 * {@code BleachPrototype-G2.5} ({@code shaderpacks/BleachPrototype-G2.5.txt}), and triggers a live
 * Oculus/Iris reload when available without any hard compile-time dependency on Oculus.
 */
public final class ShaderProfileService {
    private static final Logger LOG = LogUtils.getLogger();
    public static final String PACK_CONFIG_FILE = "BleachPrototype-G2.5.txt";

    public enum Preset {
        ULTRA_LEVE("Ultra-Leve", false, false, false, true, true, 3, 1, 512, "48.0", "0.00", "1.03", "1.06", "0.20"),
        LIGHT("Leve (Padrão)", true, false, false, true, true, 3, 1, 512, "48.0", "0.00", "1.03", "1.06", "0.20"),
        BALANCED("Balanceado", true, true, true, true, true, 5, 4, 1024, "64.0", "0.45", "1.06", "1.10", "0.35"),
        HIGH("Alto", true, true, true, true, true, 8, 9, 1536, "96.0", "0.65", "1.10", "1.15", "0.50");

        public final String displayName;
        public final boolean shadows;
        public final boolean bloom;
        public final boolean godrays;
        public final boolean clouds;
        public final boolean windAnim;
        public final int cloudSteps;
        public final int shadowTaps;
        public final int shadowMapResolution;
        public final String shadowDistance;
        public final String bloomStrength;
        public final String exposure;
        public final String saturation;
        public final String tintStrength;

        Preset(String displayName, boolean shadows, boolean bloom, boolean godrays, boolean clouds, boolean windAnim,
               int cloudSteps, int shadowTaps, int shadowMapResolution, String shadowDistance, String bloomStrength,
               String exposure, String saturation, String tintStrength) {
            this.displayName = displayName;
            this.shadows = shadows;
            this.bloom = bloom;
            this.godrays = godrays;
            this.clouds = clouds;
            this.windAnim = windAnim;
            this.cloudSteps = cloudSteps;
            this.shadowTaps = shadowTaps;
            this.shadowMapResolution = shadowMapResolution;
            this.shadowDistance = shadowDistance;
            this.bloomStrength = bloomStrength;
            this.exposure = exposure;
            this.saturation = saturation;
            this.tintStrength = tintStrength;
        }

        public Map<String, String> toOptionMap() {
            Map<String, String> map = new LinkedHashMap<>();
            map.put("COLOR_EFFECT", "true");
            map.put("BLEACH_WARM_LIGHTS", "true");
            map.put("BLEACH_WATER_EFFECT", "true");
            map.put("BLEACH_ATMOS_FOG", "true");
            map.put("BLEACH_PROCEDURAL_SKY", "true");
            map.put("BLEACH_SHADOWS", Boolean.toString(shadows));
            map.put("BLEACH_BLOOM", Boolean.toString(bloom));
            map.put("BLEACH_GODRAYS", Boolean.toString(godrays));
            map.put("BLEACH_VOLUMETRIC_CLOUDS", Boolean.toString(clouds));
            map.put("BLEACH_WIND_ANIM", Boolean.toString(windAnim));
            map.put("BLEACH_CLOUD_STEPS", Integer.toString(cloudSteps));
            map.put("BLEACH_SHADOW_TAPS", Integer.toString(shadowTaps));
            map.put("shadowMapResolution", Integer.toString(shadowMapResolution));
            map.put("shadowDistance", shadowDistance);
            map.put("BLEACH_BLOOM_STRENGTH", bloomStrength);
            map.put("BLEACH_EXPOSURE", exposure);
            map.put("BLEACH_SATURATION", saturation);
            map.put("BLEACH_TINT_STRENGTH", tintStrength);
            return map;
        }
    }

    private ShaderProfileService() { }

    public static Path configPath() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("shaderpacks").resolve(PACK_CONFIG_FILE);
    }

    public static Properties load(Path path) {
        Properties props = new Properties();
        // Seed defaults matching LIGHT profile so missing keys report real baseline values
        Preset.LIGHT.toOptionMap().forEach(props::setProperty);
        if (path != null && Files.isRegularFile(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                props.load(in);
            } catch (IOException e) {
                LOG.warn("Failed to read shader config {}: {}", path, e.getMessage());
            }
        }
        return props;
    }

    public static boolean save(Path path, Properties props) {
        if (path == null || props == null) return false;
        try {
            if (path.getParent() != null) Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) {
                props.store(out, "Bleach Graphics Pack — saved via in-game Bleach Graphics Menu");
            }
            return true;
        } catch (IOException e) {
            LOG.warn("Failed to save shader config {}: {}", path, e.getMessage());
            return false;
        }
    }

    public static void applyPreset(Properties props, Preset preset) {
        if (props == null || preset == null) return;
        preset.toOptionMap().forEach(props::setProperty);
    }

    public static boolean getBool(Properties props, String key, boolean fallback) {
        if (props == null) return fallback;
        String v = props.getProperty(key);
        return v == null ? fallback : Boolean.parseBoolean(v.trim());
    }

    public static void toggleBool(Properties props, String key, boolean fallback) {
        boolean next = !getBool(props, key, fallback);
        props.setProperty(key, Boolean.toString(next));
        if ("BLEACH_BLOOM".equals(key)) {
            props.setProperty("BLEACH_BLOOM_STRENGTH", next ? "0.45" : "0.00");
        }
    }

    public static String detectPresetLabel(Properties props) {
        for (Preset p : Preset.values()) {
            if (getBool(props, "BLEACH_SHADOWS", true) == p.shadows
                    && getBool(props, "BLEACH_BLOOM", false) == p.bloom
                    && getBool(props, "BLEACH_GODRAYS", false) == p.godrays
                    && Integer.toString(p.shadowMapResolution).equals(props.getProperty("shadowMapResolution", "512"))) {
                return p.displayName;
            }
        }
        return "Personalizado";
    }

    /** Safely reloads Oculus/Iris shaders in-game if Oculus is installed; returns true on live reload. */
    public static boolean reloadOculusLive() {
        for (String className : new String[]{"net.irisshaders.iris.Iris", "net.coderbot.iris.Iris"}) {
            try {
                Class<?> iris = Class.forName(className);
                var reload = iris.getMethod("reload");
                reload.invoke(null);
                LOG.info("Bleach Graphics Menu: live shader reload triggered via {}", className);
                return true;
            } catch (ClassNotFoundException ignored) {
                // Try next package name
            } catch (Throwable t) {
                LOG.warn("Bleach Graphics Menu: Oculus live reload failed via {}: {}", className, t.toString());
            }
        }
        return false;
    }
}
