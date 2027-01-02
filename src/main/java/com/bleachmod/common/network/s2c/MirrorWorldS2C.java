package com.bleachmod.common.network.s2c;

import com.bleachmod.client.network.ClientPacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** The inner world of Senbonzakura, told to whoever is in it: {@code floor} is the block of water in the middle of the place. */
public record MirrorWorldS2C(byte kind, BlockPos floor) {
    /** The player has just come in; the name begins to be heard; the place is as it was before the name. */
    public static final byte ARRIVED = 0, NAME = 1, TREES = 2;
    public static void encode(MirrorWorldS2C m, FriendlyByteBuf b) { b.writeByte(m.kind); b.writeBlockPos(m.floor); }
    public static MirrorWorldS2C decode(FriendlyByteBuf b) { return new MirrorWorldS2C(b.readByte(), b.readBlockPos()); }
    public static void handle(MirrorWorldS2C m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleMirrorWorld(m))); c.get().setPacketHandled(true);
    }
}
