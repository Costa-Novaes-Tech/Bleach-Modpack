package com.bleachmod.common.network.s2c;

import com.bleachmod.common.visual.SenkeiFormation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.*;
import java.util.function.Supplier;

/** What the swords of the Senkei are doing. {@code age}: ticks since that began. {@code center} and {@code targets} only matter to AIM and HIT. Presentation only. */
public record SenkeiS2C(int owner, int task, int age, Vec3 center, List<Integer> targets) {
    /** STAND: they form around the caster. AIM: Ikka began at that age, and these are the ones it would hurt now; it may come again when they change. HIT: these were really hurt. END: whatever is left falls apart. */
    public static final int STAND = 0, AIM = 1, HIT = 2, END = 3, MAX_TARGETS = 32, MAX_AGE = 400;
    public static SenkeiS2C end(int owner) { return new SenkeiS2C(owner, END, 0, Vec3.ZERO, List.of()); }
    public boolean valid() {
        return owner >= 0 && task >= STAND && task <= END && age >= 0 && age <= MAX_AGE && (task != AIM && task != HIT || age <= SenkeiFormation.HIT + 20) && Double.isFinite(center.x) && Double.isFinite(center.y) && Double.isFinite(center.z)
                && targets.size() <= MAX_TARGETS && targets.stream().allMatch(id -> id >= 0) && new HashSet<>(targets).size() == targets.size();
    }
    public static void encode(SenkeiS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.owner); b.writeByte(m.task); b.writeVarInt(m.age); if (m.task != AIM && m.task != HIT) return;
        b.writeDouble(m.center.x); b.writeDouble(m.center.y); b.writeDouble(m.center.z); b.writeByte(m.targets.size()); for (int id : m.targets) b.writeVarInt(id);
    }
    public static SenkeiS2C decode(FriendlyByteBuf b) {
        int owner = b.readVarInt(), task = b.readUnsignedByte(), age = b.readVarInt(); if (task != AIM && task != HIT) return new SenkeiS2C(owner, task, age, Vec3.ZERO, List.of());
        var center = new Vec3(b.readDouble(), b.readDouble(), b.readDouble()); int n = b.readUnsignedByte(); if (n > MAX_TARGETS) throw new io.netty.handler.codec.DecoderException("Too many targets"); var ids = new ArrayList<Integer>(n); for (int i = 0; i < n; i++) ids.add(b.readVarInt());
        return new SenkeiS2C(owner, task, age, center, List.copyOf(ids));
    }
    public static void handle(SenkeiS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get(); c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.particle.SenkeiSwords.accept(m)); }); c.setPacketHandled(true);
    }
}
