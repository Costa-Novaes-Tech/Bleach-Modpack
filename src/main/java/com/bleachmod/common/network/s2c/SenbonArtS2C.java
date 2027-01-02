package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.*;
import java.util.function.Supplier;

/**
 * One sword art of the sealed Senbonzakura, told when it changes and never while it only moves. The first four are what it is, with the {@code age} since it began, and are enough for who arrives in the middle. Presentation only.
 * CUT: one flat cut around {@code yaw}, from the feet {@code from}. It is told again when the blade leaves, with where its owner looks then.
 * SENKA: a step {@code from} there {@code to} there, feet both. After the step, {@code size} is 1 when its owner went and 0 when only the image did, and {@code targets} are those it went through.
 * TENDON: a low cut that closes around {@code to}. {@code size} is for how many more ticks it holds {@code targets}; 0 before it closes, when {@code targets} are those inside, for the image of who cuts them.
 * STILL: the standing blade, for {@code size} ticks.
 * The others happen on their own tick. STEP: the step was just made, with the same places, size and targets. HIT: blow number {@code size} of the art, counted from 0, really hurt {@code targets}.
 * TOUCH: the blade held a blow that came from {@code to}. END: it was cut short, or there was nobody to hold; an art that runs to its end says nothing.
 */
public record SenbonArtS2C(int id, int owner, int task, int age, Vec3 from, Vec3 to, float yaw, float size, List<Integer> targets) {
    public static final int CUT = 0, SENKA = 1, TENDON = 2, STILL = 3, STEP = 4, HIT = 5, TOUCH = 6, END = 7, MAX_AGE = 200, MAX_TARGETS = 32;
    /** What it is, and not something that happened. */
    public boolean state() { return task <= STILL; }
    public boolean valid() {
        return id > 0 && owner >= 0 && task >= CUT && task <= END && age >= 0 && age <= MAX_AGE && finite(from) && finite(to) && from.distanceToSqr(to) <= 64 * 64 && Float.isFinite(yaw) && Float.isFinite(size) && size >= 0 && size <= 60
                && targets.size() <= MAX_TARGETS && targets.stream().allMatch(t -> t >= 0) && new HashSet<>(targets).size() == targets.size();
    }
    private static boolean finite(Vec3 p) { return Double.isFinite(p.x) && Double.isFinite(p.y) && Double.isFinite(p.z); }
    public static void encode(SenbonArtS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.id); b.writeVarInt(m.owner); b.writeByte(m.task); b.writeVarInt(m.age); write(b, m.from); write(b, m.to); b.writeFloat(m.yaw); b.writeFloat(m.size); b.writeByte(m.targets.size()); for (int t : m.targets) b.writeVarInt(t);
    }
    public static SenbonArtS2C decode(FriendlyByteBuf b) {
        int id = b.readVarInt(), owner = b.readVarInt(), task = b.readUnsignedByte(), age = b.readVarInt(); Vec3 from = read(b), to = read(b); float yaw = b.readFloat(), size = b.readFloat(); int n = b.readUnsignedByte(); if (n > MAX_TARGETS) throw new io.netty.handler.codec.DecoderException("Too many targets");
        var targets = new ArrayList<Integer>(n); for (int i = 0; i < n; i++) targets.add(b.readVarInt()); return new SenbonArtS2C(id, owner, task, age, from, to, yaw, size, List.copyOf(targets));
    }
    private static void write(FriendlyByteBuf b, Vec3 v) { b.writeDouble(v.x); b.writeDouble(v.y); b.writeDouble(v.z); }
    private static Vec3 read(FriendlyByteBuf b) { return new Vec3(b.readDouble(), b.readDouble(), b.readDouble()); }
    public static void handle(SenbonArtS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get(); c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> { com.bleachmod.client.kido.SenkaView.accept(m); com.bleachmod.client.kido.SteelArts.accept(m); }); }); c.setPacketHandled(true);
    }
}
