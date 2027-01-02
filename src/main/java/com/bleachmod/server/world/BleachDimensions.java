package com.bleachmod.server.world;

import com.bleachmod.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

/** Dimensions declared by the History Mode world preset; normal worlds do not have them. */
public final class BleachDimensions {
    public static final ResourceKey<Level> SOUL_SOCIETY = ResourceKey.create(Registries.DIMENSION, Reference.id("soul_society"));
    public static final ResourceKey<Level> HUECO_MUNDO = ResourceKey.create(Registries.DIMENSION, Reference.id("hueco_mundo"));

    /** Datapack dimension for the Dangai corridor; present in every world (it is not part of the History Mode preset). */
    public static final ResourceKey<Level> DANGAI = ResourceKey.create(Registries.DIMENSION, Reference.id("dangai"));

    /** Inner Worlds (B4): one empty flat datapack dimension per sword that has one, present in every world. */
    public static final ResourceKey<Level> INNER_WORLD_SENBONZAKURA = ResourceKey.create(Registries.DIMENSION, Reference.id("inner_world_senbonzakura"));
    public static final ResourceKey<Level> INNER_WORLD_BENIHIME = ResourceKey.create(Registries.DIMENSION, Reference.id("inner_world_benihime"));

    public static boolean isInnerWorld(ResourceKey<Level> dimension) {
        return dimension == INNER_WORLD_SENBONZAKURA || dimension == INNER_WORLD_BENIHIME;
    }

    private BleachDimensions() {
    }

    /** True when the world was created with the History Mode preset (its stems live in level.dat). */
    public static boolean isHistoryMode(MinecraftServer server) {
        return server.registryAccess().registryOrThrow(Registries.LEVEL_STEM).containsKey(SOUL_SOCIETY.location());
    }
}
