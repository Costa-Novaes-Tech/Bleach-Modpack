package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.*;
import java.util.function.Supplier;

/**
 * One art of the sealed Nozarashi, told when it changes and never while it only moves. A number under 32 is what it is, with the {@code age} since it began, and is enough for who arrives in the middle. Presentation only.
 * CUT, KENDO: a blow that lands on a later tick, {@link #lands}. Until then it goes wherever its owner looks; told again on that tick, {@code from} and {@code yaw} are where it landed, and stay. {@code size} of KENDO: the share of his breath that went into it.
 * PRESSURE: his weight, around {@code from}. BARE: the eyepatch comes off. COVERED: it goes back on. Whether it is off right now is not told here but with the looks of the player, which reach who comes later too.
 * {@code bare}: the eyepatch was off when it was used, or when it landed.
 * HIT happens on its own tick: this art reached {@code targets}. END: it was cut short; an art that runs to its end says nothing.
 */
public record NozarashiArtS2C(int id, int owner, int task, int age, Vec3 from, float yaw, float size, boolean bare, List<Integer> targets) {
    public static final int CUT = 0, PRESSURE = 1, BARE = 2, COVERED = 3, KENDO = 4, HIT = 32, END = 33, MAX_AGE = 200, MAX_TARGETS = 64;
    /** Ages of the rule: when the two cuts hurt, and how long the pressure holds who it reached. */
    public static final int CUT_LANDS = 5, KENDO_LANDS = 12, PRESSURE_LASTS = 60;
    /** What it is, and not something that happened. */
    public boolean state() { return task < 32; }
    /** The age on which this art hurts; 0 when it acts at once. */
    public static int lands(int task) { return task == CUT ? CUT_LANDS : task == KENDO ? KENDO_LANDS : 0; }
    public boolean valid() {
        return id > 0 && owner >= 0 && (task >= CUT && task <= KENDO || task == HIT || task == END) && age >= 0 && age <= MAX_AGE && Double.isFinite(from.x) && Double.isFinite(from.y) && Double.isFinite(from.z) && Float.isFinite(yaw) && size >= 0 && size <= 1
                && targets.size() <= (state() ? 0 : MAX_TARGETS) && targets.stream().allMatch(t -> t >= 0) && new HashSet<>(targets).size() == targets.size();
    }
    public static void encode(NozarashiArtS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.id); b.writeVarInt(m.owner); b.writeByte(m.task); b.writeVarInt(m.age); b.writeDouble(m.from.x); b.writeDouble(m.from.y); b.writeDouble(m.from.z); b.writeFloat(m.yaw); b.writeFloat(m.size); b.writeBoolean(m.bare); b.writeByte(m.targets.size()); for (int t : m.targets) b.writeVarInt(t);
    }
    public static NozarashiArtS2C decode(FriendlyByteBuf b) {
        int id = b.readVarInt(), owner = b.readVarInt(), task = b.readUnsignedByte(), age = b.readVarInt(); var from = new Vec3(b.readDouble(), b.readDouble(), b.readDouble()); float yaw = b.readFloat(), size = b.readFloat(); boolean bare = b.readBoolean(); int n = b.readUnsignedByte(); if (n > MAX_TARGETS) throw new io.netty.handler.codec.DecoderException("Too many targets");
        var targets = new ArrayList<Integer>(n); for (int i = 0; i < n; i++) targets.add(b.readVarInt()); return new NozarashiArtS2C(id, owner, task, age, from, yaw, size, bare, List.copyOf(targets));
    }
    public static void handle(NozarashiArtS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get(); c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.kido.NozarashiArts.accept(m)); }); c.setPacketHandled(true);
    }
}
