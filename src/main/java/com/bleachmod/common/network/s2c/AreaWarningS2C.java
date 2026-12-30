package com.bleachmod.common.network.s2c;

import com.bleachmod.common.visual.WarningArea;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/**
 * The real damage area of an attack that is still being prepared. The front reaches the edge when {@code fill} ticks have passed, and the outline stays for {@code hold} more when the place goes on hurting.
 * {@code eye} and {@code body}: the attack only hurts who can be seen from this height over the center, at this height of the body; negative when walls do not stop it.
 * {@code risk}: it can hurt who receives this packet.
 */
public record AreaWarningS2C(int id, int source, int motif, WarningArea area, Vec3 center, float eye, float body, int fill, int hold, int age, boolean risk) {
    public static final int PETAL = 0, ICE = 1, FIRE = 2, STITCH = 3, CRACK = 4, STAR = 5, CLAW = 6, SENJU = 7, STEEL = 8;
    /** Below ten ticks there is no time to react, so the attack must not announce itself (IF-14). */
    public static final int MIN_FILL = 10, MAX_FILL = 200;
    public static final float NO_WALLS = -1;
    public boolean valid() {
        return id > 0 && source >= 0 && motif >= PETAL && motif <= STEEL && area.valid() && fill >= MIN_FILL && fill <= MAX_FILL && hold >= 0 && hold <= MAX_FILL && age >= 0 && age <= fill
                && Float.isFinite(eye) && eye <= 32 && Float.isFinite(body) && body <= 4 && Double.isFinite(center.x) && Double.isFinite(center.y) && Double.isFinite(center.z);
    }
    public static void encode(AreaWarningS2C m, FriendlyByteBuf b) {
        var a = m.area; b.writeVarInt(m.id); b.writeVarInt(m.source); b.writeByte(m.motif); b.writeByte(a.shape()); for (float v : new float[]{a.reach(), a.width(), a.yaw(), a.start(), a.slope(), a.low(), a.high(), m.eye, m.body}) b.writeFloat(v);
        b.writeDouble(m.center.x); b.writeDouble(m.center.y); b.writeDouble(m.center.z); b.writeVarInt(m.fill); b.writeVarInt(m.hold); b.writeVarInt(m.age); b.writeBoolean(m.risk);
    }
    public static AreaWarningS2C decode(FriendlyByteBuf b) {
        int id = b.readVarInt(), source = b.readVarInt(), motif = b.readUnsignedByte(), shape = b.readUnsignedByte(); float[] v = new float[9]; for (int i = 0; i < 9; i++) v[i] = b.readFloat();
        return new AreaWarningS2C(id, source, motif, new WarningArea(shape, v[0], v[1], v[2], v[3], v[4], v[5], v[6]), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), v[7], v[8], b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean());
    }
    public static void handle(AreaWarningS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get();
        c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.ground.GroundGlyph.warn(m)); });
        c.setPacketHandled(true);
    }
}
