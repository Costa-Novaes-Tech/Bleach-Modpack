package com.bleachmod.common;

import net.minecraftforge.common.ForgeConfigSpec;

/** Server-side configuration ({@code serverconfig/bleachmod-server.toml} of each world). */
public final class BleachServerConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue LURE_ENABLED;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        LURE_ENABLED = builder.comment("Hollow lure item can be used")
                .translation("bleachmod.config.lure_enabled")
                .define("lureEnabled", true);
        SPEC = builder.build();
    }

    private BleachServerConfig() {}

    /** True when the lure may be used; safe before the config loads (defaults to enabled). */
    public static boolean lureEnabled() {
        try {
            return LURE_ENABLED.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }
}
