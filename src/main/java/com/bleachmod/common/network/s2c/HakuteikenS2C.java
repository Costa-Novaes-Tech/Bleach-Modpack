package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/**
 * Beats of the Hakuteiken, told on the tick they happen. The form itself is not here: it lasts for as long as the white blade of the synced appearance.
 * PREPARE: {@code age} ticks ago. DASH: from {@code at}, towards {@code yaw}, down to the height {@code ground}. HIT: {@code target} was really hurt, and stood at {@code at}. STOP: it ended at {@code at}. Presentation only.
 */
public record HakuteikenS2C(int owner, int task, int age, Vec3 at, float yaw, float ground, int target) {
    public static final int PREPARE = 0, DASH = 1, HIT = 2, STOP = 3, MAX_AGE = 100;
    public boolean valid() {
        return owner >= 0 && task >= PREPARE && task <= STOP && age >= 0 && age <= MAX_AGE && target >= 0 && Float.isFinite(yaw) && Float.isFinite(ground)
                && Double.isFinite(at.x) && Double.isFinite(at.y) && Double.isFinite(at.z);
    }
    public static void encode(HakuteikenS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.owner); b.writeByte(m.task); b.writeVarInt(m.age); b.writeDouble(m.at.x); b.writeDouble(m.at.y); b.writeDouble(m.at.z); b.writeFloat(m.yaw); b.writeFloat(m.ground); b.writeVarInt(m.target);
    }
    public static HakuteikenS2C decode(FriendlyByteBuf b) {
        return new HakuteikenS2C(b.readVarInt(), b.readUnsignedByte(), b.readVarInt(), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), b.readFloat(), b.readFloat(), b.readVarInt());
    }
    public static void handle(HakuteikenS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get(); c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.particle.HakuteikenLight.accept(m)); }); c.setPacketHandled(true);
    }
}
