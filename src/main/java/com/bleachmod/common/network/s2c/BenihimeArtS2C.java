package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.*;
import java.util.function.Supplier;

/**
 * One crimson art of Benihime, told when it changes and never while it only moves. The first six are what it is doing now, for {@code age} ticks, and are enough for who arrives in the middle; the others happen on their own tick. Presentation only.
 * NAKE: the crescent flies {@code from} there {@code to} there. NET: thrown by its owner, it will be on the ground at {@code to}. HELD: it is there and holds {@code targets}. FIRE: the point touched it, and it stopped at the radius {@code size}.
 * SHIELD: it stands in front of its owner and can still take {@code size}. LASH: a thread with three beads, {@code from} there {@code to} there.
 * HIT: the crescent, or the bead whose turn it is, really hurt {@code targets}. BLAST: so did the fire, and the net is gone. END: it stopped at {@code to}, whatever it was doing.
 * TOUCH: the shield took a blow that came from {@code to}, and {@code size} is left. BREAK: that was more than it could take.
 * The Bankai. CUT: needles go {@code from} there to open {@code to}. EXPOSED: those {@code targets} stay opened, by {@code size} cuts, for sixty ticks. MEND: its owner sews up {@code targets}; with {@code size} 0 it is one stitch, already over. PATH: the way {@code to} there is being torn open. WAY: it is open, {@code from} there; {@code size} 1 is through the air. STITCH: the last stitch, around {@code to}.
 * There a HIT is a cut, a pulse of the cure or a pulse of the last stitch, with whoever it reached, and BLAST is the last of them. PASS: {@code targets} went through the way.
 * The sealed cane. DRAW: the blade leaves it and cuts {@code from} there {@code to} there. BEAM: the red Byakurai, the same way. RODS: a spark goes to {@code targets}; with none, there was nobody to bind and it only goes out on the finger.
 * On that id HELD means they are bound, for {@code size} ticks. SENJU: ten bolts close in on {@code to}, and BLAST is the blow.
 */
public record BenihimeArtS2C(int id, int owner, int task, int age, Vec3 from, Vec3 to, float size, List<Integer> targets) {
    public static final int NAKE = 0, NET = 1, HELD = 2, FIRE = 3, SHIELD = 4, LASH = 5, HIT = 6, BLAST = 7, END = 8, TOUCH = 9, BREAK = 10, CUT = 11, EXPOSED = 12, MEND = 13, PATH = 14, WAY = 15, STITCH = 16, PASS = 17, DRAW = 18, BEAM = 19, RODS = 20, SENJU = 21, MAX_TARGETS = 64, MAX_AGE = 200;
    /** What it is doing, and not something that happened. */
    public boolean state() { return task <= LASH || task >= CUT && task <= STITCH || task >= DRAW; }
    public boolean valid() {
        return id > 0 && owner >= 0 && task >= NAKE && task <= SENJU && age >= 0 && age <= MAX_AGE && finite(from) && finite(to) && from.distanceToSqr(to) <= 64 * 64 && Float.isFinite(size) && size >= 0 && size <= (task == HELD || task == END ? 60 : 24) // the six rods say how long they hold, and their end repeats it
                && targets.size() <= MAX_TARGETS && targets.stream().allMatch(t -> t >= 0) && new HashSet<>(targets).size() == targets.size();
    }
    private static boolean finite(Vec3 p) { return Double.isFinite(p.x) && Double.isFinite(p.y) && Double.isFinite(p.z); }
    public static void encode(BenihimeArtS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.id); b.writeVarInt(m.owner); b.writeByte(m.task); b.writeVarInt(m.age); write(b, m.from); write(b, m.to); b.writeFloat(m.size); b.writeByte(m.targets.size()); for (int t : m.targets) b.writeVarInt(t);
    }
    public static BenihimeArtS2C decode(FriendlyByteBuf b) {
        int id = b.readVarInt(), owner = b.readVarInt(), task = b.readUnsignedByte(), age = b.readVarInt(); Vec3 from = read(b), to = read(b); float size = b.readFloat(); int n = b.readUnsignedByte(); if (n > MAX_TARGETS) throw new io.netty.handler.codec.DecoderException("Too many targets");
        var targets = new ArrayList<Integer>(n); for (int i = 0; i < n; i++) targets.add(b.readVarInt()); return new BenihimeArtS2C(id, owner, task, age, from, to, size, List.copyOf(targets));
    }
    private static void write(FriendlyByteBuf b, Vec3 v) { b.writeDouble(v.x); b.writeDouble(v.y); b.writeDouble(v.z); }
    private static Vec3 read(FriendlyByteBuf b) { return new Vec3(b.readDouble(), b.readDouble(), b.readDouble()); }
    public static void handle(BenihimeArtS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get(); c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.particle.BenihimeArts.accept(m)); }); c.setPacketHandled(true);
    }
}
