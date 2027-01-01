package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.*;
import java.util.function.Supplier;

/**
 * One art of the sealed Ryujin Jakka, told when it changes and never while it only moves. A number under 32 is what it is, with the {@code age} since it began, and is enough for who arrives in the middle. Presentation only.
 * CUT, REBUFF: a cut around {@code yaw}, from the feet {@code from}: where its owner stood and looked when it was used, which is where the rule cuts.
 * FIST, FISTS: a blow of bare hands. {@code targets} is the body it goes for, none while there is none; told again when it is found, when the fists arrive, and when it got away. {@code from} and {@code yaw} are where the step begins and where it leads.
 * From the age {@link #FISTS_ARRIVE} on, the body of FISTS is held by them.
 * HIT happens on its own tick: this blow hurt {@code targets}. END: it was cut short; an art that runs to its end says nothing.
 */
public record RyujinArtS2C(int id, int owner, int task, int age, Vec3 from, float yaw, List<Integer> targets) {
    public static final int CUT = 0, REBUFF = 1, FIST = 2, FISTS = 3, HIT = 32, END = 33, MAX_AGE = 200, MAX_TARGETS = 64;
    /** Ages of the rule: the cuts hurt, the fist arrives and hurts, both fists arrive, and what they hold breaks. */
    public static final int CUTS = 6, FIST_ARRIVES = 8, FISTS_ARRIVE = 10, FISTS_BREAK = 14;
    /** What it is, and not something that happened. */
    public boolean state() { return task < 32; }
    public boolean valid() {
        return id > 0 && owner >= 0 && (task >= CUT && task <= FISTS || task == HIT || task == END) && age >= 0 && age <= MAX_AGE && Double.isFinite(from.x) && Double.isFinite(from.y) && Double.isFinite(from.z) && Float.isFinite(yaw)
                && targets.size() <= (state() ? 1 : MAX_TARGETS) && targets.stream().allMatch(t -> t >= 0) && new HashSet<>(targets).size() == targets.size();
    }
    public static void encode(RyujinArtS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.id); b.writeVarInt(m.owner); b.writeByte(m.task); b.writeVarInt(m.age); b.writeDouble(m.from.x); b.writeDouble(m.from.y); b.writeDouble(m.from.z); b.writeFloat(m.yaw); b.writeByte(m.targets.size()); for (int t : m.targets) b.writeVarInt(t);
    }
    public static RyujinArtS2C decode(FriendlyByteBuf b) {
        int id = b.readVarInt(), owner = b.readVarInt(), task = b.readUnsignedByte(), age = b.readVarInt(); var from = new Vec3(b.readDouble(), b.readDouble(), b.readDouble()); float yaw = b.readFloat(); int n = b.readUnsignedByte(); if (n > MAX_TARGETS) throw new io.netty.handler.codec.DecoderException("Too many targets");
        var targets = new ArrayList<Integer>(n); for (int i = 0; i < n; i++) targets.add(b.readVarInt()); return new RyujinArtS2C(id, owner, task, age, from, yaw, List.copyOf(targets));
    }
    public static void handle(RyujinArtS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get(); c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.kido.RyujinArts.accept(m)); }); c.setPacketHandled(true);
    }
}
