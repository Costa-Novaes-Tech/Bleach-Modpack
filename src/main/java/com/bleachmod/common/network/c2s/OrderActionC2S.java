package com.bleachmod.common.network.c2s;

import com.bleachmod.common.order.OrderHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.Supplier;

/** Journal, HUD and device requests about orders. The server never trusts the id: hooks re-validate. */
public record OrderActionC2S(Action action, @Nullable UUID orderId) {
    public enum Action { ACCEPT, TRACK, REQUEST, CLAIM, DISMISS, TOGGLE_DND, KONSO_START, KONSO_FINISH, LURE_CONFIRM, TRADE_LURE }

    public static void encode(OrderActionC2S msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeBoolean(msg.orderId != null);
        if (msg.orderId != null) buf.writeUUID(msg.orderId);
    }

    public static OrderActionC2S decode(FriendlyByteBuf buf) {
        Action action = buf.readEnum(Action.class);
        return new OrderActionC2S(action, buf.readBoolean() ? buf.readUUID() : null);
    }

    public static void handle(OrderActionC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !player.isAlive()) return;
            switch (msg.action) {
                case KONSO_START -> { if (msg.orderId != null) OrderHooks.KONSO.start(player, msg.orderId); }
                case KONSO_FINISH -> { if (msg.orderId != null) OrderHooks.KONSO.finish(player, msg.orderId); }
                case LURE_CONFIRM -> OrderHooks.LURE.confirm(player);
                case TRADE_LURE -> OrderHooks.TRADE.tradeLure(player);
                default -> OrderHooks.ORDERS.handle(player, msg.action, msg.orderId);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
