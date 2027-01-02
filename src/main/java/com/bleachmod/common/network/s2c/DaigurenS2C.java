package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.*;
import java.util.function.Supplier;

/**
 * What everybody around sees of a Bankai of Hyorinmaru and cannot know by himself. Presentation only.
 * PETALS: {@code value} of the twelve are left. TAIL: the third blow called the tail {@code value} ticks ago, and it runs around {@code yaw}. HIT: it reached {@code targets}. STOP: it was cut short.
 */
public record DaigurenS2C(int owner, int task, int value, float yaw, List<Integer> targets) {
    public static final int PETALS = 0, TAIL = 1, HIT = 2, STOP = 3, MAX_TARGETS = 32;
    public static DaigurenS2C petals(int owner, int left) { return new DaigurenS2C(owner, PETALS, left, 0, List.of()); }
    public boolean valid() { return owner >= 0 && task >= PETALS && task <= STOP && value >= 0 && value <= (task == PETALS ? 12 : 40) && Float.isFinite(yaw) && targets.size() <= MAX_TARGETS && targets.stream().allMatch(t -> t >= 0); }
    public static void encode(DaigurenS2C m, FriendlyByteBuf b) { b.writeVarInt(m.owner); b.writeByte(m.task); b.writeVarInt(m.value); b.writeFloat(m.yaw); b.writeByte(m.targets.size()); for (int t : m.targets) b.writeVarInt(t); }
    public static DaigurenS2C decode(FriendlyByteBuf b) {
        int owner = b.readVarInt(), task = b.readUnsignedByte(), value = b.readVarInt(); float yaw = b.readFloat(); int n = b.readUnsignedByte(); if (n > MAX_TARGETS) throw new io.netty.handler.codec.DecoderException("Too many targets");
        var targets = new ArrayList<Integer>(n); for (int i = 0; i < n; i++) targets.add(b.readVarInt()); return new DaigurenS2C(owner, task, value, yaw, List.copyOf(targets));
    }
    public static void handle(DaigurenS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get(); c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.kido.DaigurenBody.accept(m)); }); c.setPacketHandled(true);
    }
}
