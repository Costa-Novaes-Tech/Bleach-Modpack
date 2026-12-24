package com.bleachmod.common.network.s2c;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** How a place of the sewn world stands for whoever is in it. {@code elapsed}: ticks since that began; {@code spirit}: entity id of the doll, or -1. */
public record SewnSceneS2C(Kind kind, BlockPos center, int elapsed, int spirit) {
    /** CLOSED: as found, needle in the floor. OPEN: after the name. */
    public enum Kind { CLOSED, ARRIVAL, NAME, OPEN }
    public static void encode(SewnSceneS2C m, FriendlyByteBuf b) { b.writeEnum(m.kind); b.writeBlockPos(m.center); b.writeVarInt(m.elapsed); b.writeVarInt(m.spirit + 1); }
    public static SewnSceneS2C decode(FriendlyByteBuf b) { return new SewnSceneS2C(b.readEnum(Kind.class), b.readBlockPos(), b.readVarInt(), b.readVarInt() - 1); }
    public static void handle(SewnSceneS2C m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.world.sewn.SewnWorldClient.accept(m))); ctx.get().setPacketHandled(true);
    }
}
