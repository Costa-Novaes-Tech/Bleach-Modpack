package com.bleachmod.common.network.s2c;

import com.bleachmod.client.order.ClientOrderState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** State of the hollow lure event for the HUD. */
public record LureStateS2C(boolean active, int kills, int remainingTicks, Phase phase) {
    public enum Phase { NONE, WAVES, SKY_CRACK, MENOS }

    public static void encode(LureStateS2C msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.active);
        buf.writeVarInt(msg.kills);
        buf.writeVarInt(msg.remainingTicks);
        buf.writeEnum(msg.phase);
    }

    public static LureStateS2C decode(FriendlyByteBuf buf) {
        return new LureStateS2C(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readEnum(Phase.class));
    }

    public static void handle(LureStateS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientOrderState.applyLure(msg)));
        ctx.get().setPacketHandled(true);
    }
}
