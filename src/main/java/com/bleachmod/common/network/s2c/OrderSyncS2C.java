package com.bleachmod.common.network.s2c;

import com.bleachmod.client.order.ClientOrderState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** The player's {@code OrderData} (its save tag), replaced as a whole on the client. */
public record OrderSyncS2C(CompoundTag ordersNbt) {
    public static void encode(OrderSyncS2C msg, FriendlyByteBuf buf) { buf.writeNbt(msg.ordersNbt); }

    public static OrderSyncS2C decode(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return new OrderSyncS2C(tag == null ? new CompoundTag() : tag);
    }

    public static void handle(OrderSyncS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientOrderState.replace(msg.ordersNbt)));
        ctx.get().setPacketHandled(true);
    }
}
