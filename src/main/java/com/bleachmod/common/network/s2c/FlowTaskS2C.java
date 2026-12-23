package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Only when the server changes what a running flow does; the ordinary path never needs it. */
public record FlowTaskS2C(int owner, int task) {
    /** The bodies gather where they are and fall apart. */
    public static final int CANCEL = 0;
    public boolean valid() { return owner >= 0 && task == CANCEL; }
    public static void encode(FlowTaskS2C m, FriendlyByteBuf b) { b.writeVarInt(m.owner); b.writeByte(m.task); }
    public static FlowTaskS2C decode(FriendlyByteBuf b) { return new FlowTaskS2C(b.readVarInt(), b.readUnsignedByte()); }
    public static void handle(FlowTaskS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get();
        c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.flow.FlowClient.task(m)); });
        c.setPacketHandled(true);
    }
}
