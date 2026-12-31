package com.bleachmod.common.visual;

import com.bleachmod.common.network.s2c.BladeArtS2C;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.stream.IntStream;

/** The wire of the arts of a blade. */
public final class BladeArtRegression {
    private BladeArtRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }

    public static void packets() {
        var at = new Vec3(1.5, 64, -3); var to = at.add(3, 0, 9);
        for (int task : new int[]{BladeArtS2C.DRAW, BladeArtS2C.SWEEP, BladeArtS2C.COAT, BladeArtS2C.SHOVE, BladeArtS2C.HIT, BladeArtS2C.TOUCH, BladeArtS2C.END}) {
            var m = new BladeArtS2C(9, 4, task, 12, at, to, -97.5F, 66, List.of(3, 8)); yes(m.valid(), "Refused " + task);
            var b = new FriendlyByteBuf(Unpooled.buffer()); try { BladeArtS2C.encode(m, b); yes(m.equals(BladeArtS2C.decode(b)) && b.readableBytes() == 0, "Changed on the way " + task); } finally { b.release(); }
            yes(m.state() == task < 32, "State or event " + task);
        }
        var many = IntStream.range(0, BladeArtS2C.MAX_TARGETS).boxed().toList();
        yes(new BladeArtS2C(1, 4, BladeArtS2C.SHOVE, 12, at, at, 0, 200, many).valid() && new BladeArtS2C(1, 0, BladeArtS2C.END, BladeArtS2C.MAX_AGE, at, at.add(64, 0, 0), 180, 0, List.of()).valid(), "Refused the limits");
        for (var bad : List.of(new BladeArtS2C(0, 4, 0, 0, at, at, 0, 0, List.of()), new BladeArtS2C(1, -1, 0, 0, at, at, 0, 0, List.of()), new BladeArtS2C(1, 4, -1, 0, at, at, 0, 0, List.of()),
                new BladeArtS2C(1, 4, BladeArtS2C.SHOVE + 1, 0, at, at, 0, 0, List.of()), new BladeArtS2C(1, 4, BladeArtS2C.HIT - 1, 0, at, at, 0, 0, List.of()), new BladeArtS2C(1, 4, BladeArtS2C.END + 1, 0, at, at, 0, 0, List.of()),
                new BladeArtS2C(1, 4, 0, -1, at, at, 0, 0, List.of()), new BladeArtS2C(1, 4, 0, BladeArtS2C.MAX_AGE + 1, at, at, 0, 0, List.of()),
                new BladeArtS2C(1, 4, 0, 0, at, at.add(65, 0, 0), 0, 0, List.of()), new BladeArtS2C(1, 4, 0, 0, at, new Vec3(Double.NaN, 0, 0), 0, 0, List.of()), new BladeArtS2C(1, 4, 0, 0, new Vec3(0, Double.POSITIVE_INFINITY, 0), at, 0, 0, List.of()),
                new BladeArtS2C(1, 4, 0, 0, at, at, Float.NaN, 0, List.of()), new BladeArtS2C(1, 4, 0, 0, at, at, 0, -1, List.of()), new BladeArtS2C(1, 4, 0, 0, at, at, 0, 201, List.of()), new BladeArtS2C(1, 4, 0, 0, at, at, 0, Float.NaN, List.of()),
                new BladeArtS2C(1, 4, 0, 0, at, at, 0, 0, List.of(-1)), new BladeArtS2C(1, 4, 0, 0, at, at, 0, 0, List.of(5, 5)), new BladeArtS2C(1, 4, 0, 0, at, at, 0, 0, IntStream.range(0, BladeArtS2C.MAX_TARGETS + 1).boxed().toList())))
            yes(!bad.valid(), "Accepted " + bad);
        var tooMany = new FriendlyByteBuf(Unpooled.buffer());
        try {
            BladeArtS2C.encode(new BladeArtS2C(1, 4, 0, 0, at, at, 0, 0, IntStream.range(0, BladeArtS2C.MAX_TARGETS + 1).boxed().toList()), tooMany);
            boolean refused = false; try { BladeArtS2C.decode(tooMany); } catch (io.netty.handler.codec.DecoderException e) { refused = true; } yes(refused, "Read more targets than the limit");
        } finally { tooMany.release(); }
    }
}
