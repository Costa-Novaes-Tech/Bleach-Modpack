package com.bleachmod.common.network.s2c;

import com.bleachmod.common.visual.FlowTimeline;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Only when the server changes what a running flow does; the ordinary path never needs it. {@code target} and {@code aim} only matter to AIM and BLOCK. */
public record FlowTaskS2C(int owner, int style, int task, int target, Vec3 aim) {
    /** CANCEL: every flow of this caster stops where it is and falls apart. HOME: this one goes back to the sword before its time. AIM: it follows another target, or a place when there is none. BLOCK: the wall took a blow that came from there. */
    public static final int CANCEL = 0, HOME = 1, AIM = 2, BLOCK = 3;
    public static FlowTaskS2C cancel(int owner) { return new FlowTaskS2C(owner, 0, CANCEL, FlowCastS2C.NO_TARGET, Vec3.ZERO); }
    public FlowTimeline timeline() { return FlowTimeline.byId(style); }
    public boolean valid() { return owner >= 0 && task >= CANCEL && task <= BLOCK && timeline() != null && target >= FlowCastS2C.NO_TARGET && Double.isFinite(aim.x) && Double.isFinite(aim.y) && Double.isFinite(aim.z); }
    public static void encode(FlowTaskS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.owner); b.writeByte(m.style); b.writeByte(m.task); if (m.task < AIM) return;
        b.writeVarInt(m.target + 1); b.writeDouble(m.aim.x); b.writeFloat((float) m.aim.y); b.writeDouble(m.aim.z);
    }
    public static FlowTaskS2C decode(FriendlyByteBuf b) {
        int owner = b.readVarInt(), style = b.readUnsignedByte(), task = b.readUnsignedByte(); if (task < AIM) return new FlowTaskS2C(owner, style, task, FlowCastS2C.NO_TARGET, Vec3.ZERO);
        return new FlowTaskS2C(owner, style, task, b.readVarInt() - 1, new Vec3(b.readDouble(), b.readFloat(), b.readDouble()));
    }
    public static void handle(FlowTaskS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get();
        c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.flow.FlowClient.task(m)); });
        c.setPacketHandled(true);
    }
}
