package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** A blow the server already confirmed: who hit, who was hit, how heavy, and where the blow was going. Presentation only. */
public record ImpactS2C(int attacker, int target, int weight, Vec3 direction) {
    public static final int LIGHT = 0, HEAVY = 1;
    public boolean valid() {
        return attacker >= 0 && target >= 0 && weight >= LIGHT && weight <= HEAVY
                && Double.isFinite(direction.x) && Double.isFinite(direction.y) && Double.isFinite(direction.z)
                && direction.lengthSqr() > .5 && direction.lengthSqr() < 1.5;
    }
    public static void encode(ImpactS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.attacker); b.writeVarInt(m.target); b.writeByte(m.weight);
        b.writeFloat((float) m.direction.x); b.writeFloat((float) m.direction.y); b.writeFloat((float) m.direction.z);
    }
    public static ImpactS2C decode(FriendlyByteBuf b) {
        return new ImpactS2C(b.readVarInt(), b.readVarInt(), b.readUnsignedByte(), new Vec3(b.readFloat(), b.readFloat(), b.readFloat()));
    }
    public static void handle(ImpactS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get();
        c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.impact.ImpactClock.accept(m)); });
        c.setPacketHandled(true);
    }
}
