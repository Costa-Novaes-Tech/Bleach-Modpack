package com.bleachmod.common.network.s2c;

import com.bleachmod.common.order.OrderTemplateRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Order templates (canonical JSON array of {@code OrderTemplateRegistry.serialize()}) for the client. */
public record SyncOrderTemplatesS2C(String json) {
    public static void encode(SyncOrderTemplatesS2C msg, FriendlyByteBuf buf) { buf.writeUtf(msg.json, 262144); }

    public static SyncOrderTemplatesS2C decode(FriendlyByteBuf buf) { return new SyncOrderTemplatesS2C(buf.readUtf(262144)); }

    public static void handle(SyncOrderTemplatesS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> OrderTemplateRegistry.installClient(msg.json)));
        ctx.get().setPacketHandled(true);
    }
}
