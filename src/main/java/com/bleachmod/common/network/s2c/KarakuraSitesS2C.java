package com.bleachmod.common.network.s2c;

import com.bleachmod.client.network.ClientPacketHandler;
import com.bleachmod.common.world.SiteInfo;
import com.bleachmod.common.world.StorySite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The placed story sites (ids, dimensions, markers) and the Karakura anchor, for the client's locator. */
public record KarakuraSitesS2C(@Nullable BlockPos anchor, ResourceLocation anchorDimension, List<SiteInfo> sites) {
    private static final int MAX_MARKERS = 64;

    public static void encode(KarakuraSitesS2C msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.anchor != null);
        if (msg.anchor != null) buf.writeBlockPos(msg.anchor);
        buf.writeResourceLocation(msg.anchorDimension);
        buf.writeVarInt(msg.sites.size());
        for (SiteInfo info : msg.sites) {
            buf.writeUtf(info.site().id(), 64);
            buf.writeResourceLocation(info.dimension());
            buf.writeBlockPos(info.origin());
            buf.writeBoolean(info.fallback());
            buf.writeVarInt(info.markers().size());
            info.markers().forEach((name, pos) -> {
                buf.writeUtf(name, 64);
                buf.writeBlockPos(pos);
            });
        }
    }

    public static KarakuraSitesS2C decode(FriendlyByteBuf buf) {
        BlockPos anchor = buf.readBoolean() ? buf.readBlockPos() : null;
        ResourceLocation anchorDimension = buf.readResourceLocation();
        int count = buf.readVarInt();
        List<SiteInfo> sites = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            StorySite site = StorySite.byId(buf.readUtf(64));
            ResourceLocation dimension = buf.readResourceLocation();
            BlockPos origin = buf.readBlockPos();
            boolean fallback = buf.readBoolean();
            int markerCount = buf.readVarInt();
            Map<String, BlockPos> markers = new LinkedHashMap<>();
            for (int j = 0; j < markerCount; j++) {
                String name = buf.readUtf(64);
                BlockPos pos = buf.readBlockPos();
                if (j < MAX_MARKERS) markers.put(name, pos);
            }
            if (site != null) sites.add(new SiteInfo(site, dimension, origin, markers, fallback));
        }
        return new KarakuraSitesS2C(anchor, anchorDimension, sites);
    }

    public static void handle(KarakuraSitesS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleKarakuraSites(msg)));
        ctx.get().setPacketHandled(true);
    }
}
