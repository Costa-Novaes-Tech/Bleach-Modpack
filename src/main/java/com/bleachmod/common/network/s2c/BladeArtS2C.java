package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.*;
import java.util.function.Supplier;

/**
 * One art of a blade, told when it changes and never while it only moves. A number under 32 is what it is, with the {@code age} since it began, and is enough for who arrives in the middle. Presentation only.
 * {@code size} is always an absolute age of the art, the tick it is good until, never ticks that are left.
 * DRAW, SWEEP: a cut around {@code yaw}, from the feet {@code from}. Told again when the blade leaves, with where its owner stands and looks then.
 * COAT: the frost over the body of its owner, good until {@code size}.
 * SHOVE: a blow on one body. Once it holds, {@code targets} is that body and it stays cold until {@code size}.
 * DRAGON: the ice dragon of the Shikai, sent from {@code from} along {@code yaw}; its entity is what hurts, and END is that it stopped before its time.
 * CHAIN: the crescent chain of the Shikai. {@code targets} is whom it goes for, and from the tick of the catch whom it holds, cold until {@code size}; without anybody, {@code to} is where it stops.
 * The others happen on their own tick. HIT: this blow reached {@code targets}; on a SHOVE, {@code size} is as above and 0 means it pushed and did not chill. TOUCH: the frost held a blow that came from {@code to}.
 * PULL: the chain pulled {@code targets} on this tick.
 * END: it was cut short; an art that runs to its end says nothing.
 */
public record BladeArtS2C(int id, int owner, int task, int age, Vec3 from, Vec3 to, float yaw, float size, List<Integer> targets) {
    public static final int DRAW = 0, SWEEP = 1, COAT = 2, SHOVE = 3, DRAGON = 8, CHAIN = 16, HIT = 32, TOUCH = 33, END = 34, PULL = 48, MAX_AGE = 200, MAX_TARGETS = 32;
    /** What it is, and not something that happened. */
    public boolean state() { return task < 32; }
    public boolean valid() {
        return id > 0 && owner >= 0 && (task >= DRAW && task <= SHOVE || task == DRAGON || task == CHAIN || task == PULL || task >= HIT && task <= END) && age >= 0 && age <= MAX_AGE && finite(from) && finite(to) && from.distanceToSqr(to) <= 64 * 64 && Float.isFinite(yaw) && Float.isFinite(size) && size >= 0 && size <= 200
                && targets.size() <= MAX_TARGETS && targets.stream().allMatch(t -> t >= 0) && new HashSet<>(targets).size() == targets.size();
    }
    private static boolean finite(Vec3 p) { return Double.isFinite(p.x) && Double.isFinite(p.y) && Double.isFinite(p.z); }
    public static void encode(BladeArtS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.id); b.writeVarInt(m.owner); b.writeByte(m.task); b.writeVarInt(m.age); write(b, m.from); write(b, m.to); b.writeFloat(m.yaw); b.writeFloat(m.size); b.writeByte(m.targets.size()); for (int t : m.targets) b.writeVarInt(t);
    }
    public static BladeArtS2C decode(FriendlyByteBuf b) {
        int id = b.readVarInt(), owner = b.readVarInt(), task = b.readUnsignedByte(), age = b.readVarInt(); Vec3 from = read(b), to = read(b); float yaw = b.readFloat(), size = b.readFloat(); int n = b.readUnsignedByte(); if (n > MAX_TARGETS) throw new io.netty.handler.codec.DecoderException("Too many targets");
        var targets = new ArrayList<Integer>(n); for (int i = 0; i < n; i++) targets.add(b.readVarInt()); return new BladeArtS2C(id, owner, task, age, from, to, yaw, size, List.copyOf(targets));
    }
    private static void write(FriendlyByteBuf b, Vec3 v) { b.writeDouble(v.x); b.writeDouble(v.y); b.writeDouble(v.z); }
    private static Vec3 read(FriendlyByteBuf b) { return new Vec3(b.readDouble(), b.readDouble(), b.readDouble()); }
    public static void handle(BladeArtS2C m, Supplier<NetworkEvent.Context> s) {
        var c = s.get(); c.enqueueWork(() -> { if (m.valid()) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.bleachmod.client.kido.FrostArts.accept(m)); }); c.setPacketHandled(true);
    }
}
