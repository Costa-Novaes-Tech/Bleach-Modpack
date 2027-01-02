package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Who the blooming garden of this caster holds, nearest to its middle first; while it winds up, who it would hold. Sent only when that changes. Presentation only. */
public record PetalCaptivesS2C(int owner, int[] targets) {
    public static final int MAX = 16;
    public boolean valid() { if (owner < 0 || targets.length > MAX) return false; for (int id : targets) if (id < 0) return false; return true; }
    public static void encode(PetalCaptivesS2C m, FriendlyByteBuf b) { b.writeVarInt(m.owner); b.writeVarIntArray(m.targets); }
    public static PetalCaptivesS2C decode(FriendlyByteBuf b) { return new PetalCaptivesS2C(b.readVarInt(), b.readVarIntArray(MAX)); }
    public static void handle(PetalCaptivesS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get();
        c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.flow.FlowClient.captives(m)); });
        c.setPacketHandled(true);
    }
}
