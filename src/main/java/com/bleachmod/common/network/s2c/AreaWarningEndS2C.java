package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** The attack was interrupted, or its place stopped hurting: the drawing falls apart at once, without the flash of a blow. */
public record AreaWarningEndS2C(int id) {
    public boolean valid() { return id > 0; }
    public static void encode(AreaWarningEndS2C m, FriendlyByteBuf b) { b.writeVarInt(m.id); }
    public static AreaWarningEndS2C decode(FriendlyByteBuf b) { return new AreaWarningEndS2C(b.readVarInt()); }
    public static void handle(AreaWarningEndS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get();
        c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.ground.GroundGlyph.end(m.id())); });
        c.setPacketHandled(true);
    }
}
