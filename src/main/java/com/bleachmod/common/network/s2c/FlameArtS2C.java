package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.*;
import java.util.function.Supplier;

/**
 * The fire of the released Ryujin Jakka, told when it changes. Presentation only.
 * TAIMATSU: it turns around {@code owner} since {@code age} ticks, the last {@code ready} of which come before it hurts; enough for who arrives in the middle. END: it ended before its time.
 * BURN: these bodies burn with this fire for {@code age} ticks.
 */
public record FlameArtS2C(int owner, int task, int age, int ready, List<Integer> targets) {
    public static final int TAIMATSU = 0, END = 1, BURN = 2, MAX_AGE = 400, MAX_TARGETS = 64;
    public boolean valid() { return owner >= 0 && task >= TAIMATSU && task <= BURN && age >= 0 && age <= MAX_AGE && ready >= 0 && ready <= 20 && targets.size() <= (task == BURN ? MAX_TARGETS : 0) && targets.stream().allMatch(t -> t >= 0) && new HashSet<>(targets).size() == targets.size(); }
    public static void encode(FlameArtS2C m, FriendlyByteBuf b) { b.writeVarInt(m.owner); b.writeByte(m.task); b.writeVarInt(m.age); b.writeByte(m.ready); b.writeByte(m.targets.size()); for (int t : m.targets) b.writeVarInt(t); }
    public static FlameArtS2C decode(FriendlyByteBuf b) {
        int owner = b.readVarInt(), task = b.readUnsignedByte(), age = b.readVarInt(), ready = b.readUnsignedByte(), n = b.readUnsignedByte(); if (n > MAX_TARGETS) throw new io.netty.handler.codec.DecoderException("Too many targets");
        var targets = new ArrayList<Integer>(n); for (int i = 0; i < n; i++) targets.add(b.readVarInt()); return new FlameArtS2C(owner, task, age, ready, List.copyOf(targets));
    }
    public static void handle(FlameArtS2C m, Supplier<NetworkEvent.Context> s) { var c = s.get(); c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.kido.FlameArts.accept(m)); }); c.setPacketHandled(true); }
}
