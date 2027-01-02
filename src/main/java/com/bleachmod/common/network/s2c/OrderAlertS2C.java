package com.bleachmod.common.network.s2c;

import com.bleachmod.client.order.ClientOrderState;
import com.bleachmod.common.order.OrderType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** One-shot order event for the HUD (toast, sound). Forwarded to {@link ClientOrderState#ALERTS}. */
public record OrderAlertS2C(Kind kind, UUID orderId, OrderType type) {
    public enum Kind { OFFER, APPEARED, COMPLETED, MISSED, RESOLVED_BY_OTHER, PLUS_TURNED }

    public static void encode(OrderAlertS2C msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.kind);
        buf.writeUUID(msg.orderId);
        buf.writeEnum(msg.type);
    }

    public static OrderAlertS2C decode(FriendlyByteBuf buf) {
        return new OrderAlertS2C(buf.readEnum(Kind.class), buf.readUUID(), buf.readEnum(OrderType.class));
    }

    public static void handle(OrderAlertS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientOrderState.ALERTS.accept(msg)));
        ctx.get().setPacketHandled(true);
    }
}
