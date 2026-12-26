package com.bleachmod.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.Optional;

/** Immutable view of one placed site: origin, dimension and absolute marker positions. */
public record SiteInfo(StorySite site, ResourceLocation dimension, BlockPos origin,
                       Map<String, BlockPos> markers, boolean fallback) {
    public SiteInfo {
        markers = Map.copyOf(markers);
    }

    public ResourceKey<Level> dimensionKey() {
        return ResourceKey.create(Registries.DIMENSION, dimension);
    }

    /** Absolute position of a marker, or empty if the template did not provide it. */
    public Optional<BlockPos> marker(String name) {
        return Optional.ofNullable(markers.get(name));
    }

    public Optional<GlobalPos> globalMarker(String name) {
        return marker(name).map(pos -> GlobalPos.of(dimensionKey(), pos));
    }
}
