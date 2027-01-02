package com.bleachmod.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Optional;

/** Read-only access to the placed story sites; implemented by the server data and the client cache. */
public interface SitesView {
    /** The placed site, or empty if it was never placed (or is still waiting for a retry). */
    Optional<SiteInfo> site(StorySite site);

    /** Center of Karakura, or null while it is not known yet. */
    @Nullable BlockPos anchor();

    /** Dimension of {@link #anchor()}; the overworld unless the world says otherwise. */
    default ResourceKey<Level> anchorDimension() {
        return Level.OVERWORLD;
    }

    default Optional<BlockPos> marker(StorySite site, String name) {
        return site(site).flatMap(info -> info.marker(name));
    }

    default Optional<GlobalPos> globalMarker(StorySite site, String name) {
        return site(site).flatMap(info -> info.globalMarker(name));
    }

    default Optional<GlobalPos> anchorGlobal() {
        BlockPos pos = anchor();
        return pos == null ? Optional.empty() : Optional.of(GlobalPos.of(anchorDimension(), pos));
    }
}
