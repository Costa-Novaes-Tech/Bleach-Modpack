package com.bleachmod.client.network;

import com.bleachmod.Reference;
import com.bleachmod.common.network.s2c.KarakuraSitesS2C;
import com.bleachmod.common.world.SiteInfo;
import com.bleachmod.common.world.SitesView;
import com.bleachmod.common.world.StoryLocations;
import com.bleachmod.common.world.StorySite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** Client cache of the story sites sent by the server; cleared on disconnect. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ClientKarakuraSites {
    private static final SitesView EMPTY = new Snapshot(null, Level.OVERWORLD, Map.of());
    private static volatile SitesView current = EMPTY;

    private ClientKarakuraSites() {}

    /** The cached sites; never null (empty before the first packet). */
    public static SitesView view() {
        return current;
    }

    /** Where the context's NPC stands according to the cached sites. */
    public static Optional<GlobalPos> locate(String context) {
        return StoryLocations.locate(context, current);
    }

    public static void replace(KarakuraSitesS2C msg) {
        Map<StorySite, SiteInfo> map = new EnumMap<>(StorySite.class);
        msg.sites().forEach(info -> map.put(info.site(), info));
        current = new Snapshot(msg.anchor(), ResourceKey.create(Registries.DIMENSION, msg.anchorDimension()), map);
    }

    public static void clear() {
        current = EMPTY;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private record Snapshot(@Nullable BlockPos anchor, ResourceKey<Level> anchorDimension,
                            Map<StorySite, SiteInfo> sites) implements SitesView {
        @Override public Optional<SiteInfo> site(StorySite site) { return Optional.ofNullable(sites.get(site)); }
    }
}
