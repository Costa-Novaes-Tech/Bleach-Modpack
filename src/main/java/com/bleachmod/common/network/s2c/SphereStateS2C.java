package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Force of one player's cannon orb, for the player and whoever sees them. Display only. */
public record SphereStateS2C(int entityId, float force, int held, int required, int low, int high, int flags) {
    public static final int READY = 1, BURST = 2, LAUNCH = 4;

    public static void encode(SphereStateS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeFloat(msg.force);
        buf.writeVarInt(msg.held);
        buf.writeVarInt(msg.required);
        buf.writeByte(msg.low);
        buf.writeByte(msg.high);
        buf.writeByte(msg.flags);
    }

    public static SphereStateS2C decode(FriendlyByteBuf buf) {
        return new SphereStateS2C(buf.readVarInt(), buf.readFloat(), buf.readVarInt(), buf.readVarInt(),
                buf.readByte(), buf.readByte(), buf.readByte());
    }

    public static void handle(SphereStateS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.bleachmod.client.sphere.SphereClient.accept(msg)));
        ctx.get().setPacketHandled(true);
    }
}
