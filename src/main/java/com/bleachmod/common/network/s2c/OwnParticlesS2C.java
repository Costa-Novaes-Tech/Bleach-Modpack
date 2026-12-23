package com.bleachmod.common.network.s2c;

import net.minecraft.core.particles.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Minecraft's particle packet, for the effects of whoever receives it. */
public record OwnParticlesS2C(ParticleOptions particle, double x, double y, double z, int count, float dx, float dy, float dz, float speed) {
    public static final int MAX_COUNT = 4000;
    public boolean valid() { return particle != null && count > 0 && count <= MAX_COUNT && Double.isFinite(x + y + z) && Float.isFinite(dx + dy + dz + speed); }
    public static void encode(OwnParticlesS2C m, FriendlyByteBuf b) {
        b.writeId(BuiltInRegistries.PARTICLE_TYPE, m.particle.getType()); b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z); b.writeVarInt(m.count); b.writeFloat(m.dx); b.writeFloat(m.dy); b.writeFloat(m.dz); b.writeFloat(m.speed); m.particle.writeToNetwork(b);
    }
    public static OwnParticlesS2C decode(FriendlyByteBuf b) {
        ParticleType<?> type = b.readById(BuiltInRegistries.PARTICLE_TYPE); double x = b.readDouble(), y = b.readDouble(), z = b.readDouble(); int count = b.readVarInt(); float dx = b.readFloat(), dy = b.readFloat(), dz = b.readFloat(), speed = b.readFloat();
        return new OwnParticlesS2C(type == null ? null : read(type, b), x, y, z, count, dx, dy, dz, speed);
    }
    private static <T extends ParticleOptions> T read(ParticleType<T> type, FriendlyByteBuf b) { return type.getDeserializer().fromNetwork(type, b); }
    public static void handle(OwnParticlesS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get(); c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.comfort.OwnParticles.spawn(m)); }); c.setPacketHandled(true);
    }
}
