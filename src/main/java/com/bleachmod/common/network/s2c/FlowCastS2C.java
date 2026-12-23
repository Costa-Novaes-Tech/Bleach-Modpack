package com.bleachmod.common.network.s2c;

import com.bleachmod.common.visual.FlowTimeline;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** One packet per cast: who, which style, what the server aimed at. The beats come from FlowTimeline; age lets a late viewer rebuild the path. */
public record FlowCastS2C(int owner, int style, int target, Vec3 aim, int seed, int age) {
    public static final int NO_TARGET = -1;
    public FlowTimeline timeline() { return FlowTimeline.byId(style); }
    public boolean valid() {
        return owner >= 0 && target >= NO_TARGET && timeline() != null && age >= 0 && age <= timeline().end
                && Double.isFinite(aim.x) && Double.isFinite(aim.y) && Double.isFinite(aim.z);
    }
    public static void encode(FlowCastS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.owner); b.writeByte(m.style); b.writeVarInt(m.target + 1);
        b.writeDouble(m.aim.x); b.writeFloat((float) m.aim.y); b.writeDouble(m.aim.z); b.writeInt(m.seed); b.writeVarInt(m.age);
    }
    public static FlowCastS2C decode(FriendlyByteBuf b) {
        return new FlowCastS2C(b.readVarInt(), b.readUnsignedByte(), b.readVarInt() - 1,
                new Vec3(b.readDouble(), b.readFloat(), b.readDouble()), b.readInt(), b.readVarInt());
    }
    public static void handle(FlowCastS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get();
        c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.flow.FlowClient.cast(m)); });
        c.setPacketHandled(true);
    }
}
