package com.bleachmod.common.network.s2c;

import com.bleachmod.client.network.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Opens the Inner World choice screen. Only {@code FirstZanpakutoChoice.openInnerWorld} sends it. */
public record OpenFirstZanpakutoScreenS2C() {
    public static void encode(OpenFirstZanpakutoScreenS2C msg, FriendlyByteBuf buf) { }

    public static OpenFirstZanpakutoScreenS2C decode(FriendlyByteBuf buf) { return new OpenFirstZanpakutoScreenS2C(); }

    public static void handle(OpenFirstZanpakutoScreenS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> ClientPacketHandler::handleOpenFirstZanpakutoScreen));
        ctx.get().setPacketHandled(true);
    }
}
