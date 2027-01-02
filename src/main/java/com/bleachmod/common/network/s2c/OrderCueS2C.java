package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Visual cue of an order scene that particles and entity events cannot carry. {@code entityId} is the player of a
 * Konso pose; a duration of 0 stops the cue.
 */
public record OrderCueS2C(Cue cue, int entityId, int durationTicks) {
    public enum Cue { PRESSURE, SHAKE, KONSO }

    public static void encode(OrderCueS2C msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.cue);
        buf.writeVarInt(msg.entityId);
        buf.writeVarInt(msg.durationTicks);
    }

    public static OrderCueS2C decode(FriendlyByteBuf buf) {
        return new OrderCueS2C(buf.readEnum(Cue.class), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(OrderCueS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.bleachmod.client.order.arrival.ArrivalClient.cue(msg)));
        ctx.get().setPacketHandled(true);
    }
}
