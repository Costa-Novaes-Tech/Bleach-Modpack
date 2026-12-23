package com.bleachmod.common.network.s2c;

import com.bleachmod.common.visual.WarningArea;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** The real damage area of an attack that is still being prepared. The front reaches the edge when {@code fill} ticks have passed. */
public record AreaWarningS2C(int source, int motif, WarningArea area, Vec3 center, int fill, int age) {
    public static final int PETAL = 0, ICE = 1, FIRE = 2, STITCH = 3, CRACK = 4, STAR = 5, CLAW = 6;
    /** Below ten ticks there is no time to react, so the attack must not announce itself (IF-14). */
    public static final int MIN_FILL = 10, MAX_FILL = 200;
    public boolean valid() {
        return source >= 0 && motif >= PETAL && motif <= CLAW && area.valid() && fill >= MIN_FILL && fill <= MAX_FILL && age >= 0 && age <= fill
                && Double.isFinite(center.x) && Double.isFinite(center.y) && Double.isFinite(center.z);
    }
    public static void encode(AreaWarningS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.source); b.writeByte(m.motif); b.writeByte(m.area.shape()); b.writeFloat(m.area.reach()); b.writeFloat(m.area.width()); b.writeFloat(m.area.yaw());
        b.writeDouble(m.center.x); b.writeDouble(m.center.y); b.writeDouble(m.center.z); b.writeVarInt(m.fill); b.writeVarInt(m.age);
    }
    public static AreaWarningS2C decode(FriendlyByteBuf b) {
        return new AreaWarningS2C(b.readVarInt(), b.readUnsignedByte(), new WarningArea(b.readUnsignedByte(), b.readFloat(), b.readFloat(), b.readFloat()),
                new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), b.readVarInt(), b.readVarInt());
    }
    public static void handle(AreaWarningS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get();
        c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.ground.GroundGlyph.warn(m)); });
        c.setPacketHandled(true);
    }
}
