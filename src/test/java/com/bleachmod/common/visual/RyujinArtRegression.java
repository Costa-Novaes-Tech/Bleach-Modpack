package com.bleachmod.common.visual;

import com.bleachmod.common.network.s2c.RyujinArtS2C;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.stream.IntStream;

/** The wire and the poses of the sealed Ryujin Jakka. */
public final class RyujinArtRegression {
    private RyujinArtRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }

    public static void packets() {
        var at = new Vec3(1.5, 64, -3);
        for (int task : new int[]{RyujinArtS2C.CUT, RyujinArtS2C.REBUFF, RyujinArtS2C.FIST, RyujinArtS2C.FISTS, RyujinArtS2C.HIT, RyujinArtS2C.END}) {
            var m = new RyujinArtS2C(9, 4, task, 12, at, -97.5F, List.of(8)); yes(m.valid(), "Refused " + task);
            var b = new FriendlyByteBuf(Unpooled.buffer()); try { RyujinArtS2C.encode(m, b); yes(m.equals(RyujinArtS2C.decode(b)) && b.readableBytes() == 0, "Changed on the way " + task); } finally { b.release(); }
            yes(m.state() == task < 32, "State or event " + task);
        }
        var many = IntStream.range(0, RyujinArtS2C.MAX_TARGETS).boxed().toList(); var tooMany = IntStream.range(0, RyujinArtS2C.MAX_TARGETS + 1).boxed().toList();
        yes(new RyujinArtS2C(1, 4, RyujinArtS2C.HIT, RyujinArtS2C.MAX_AGE, at, 180, many).valid() && new RyujinArtS2C(1, 0, RyujinArtS2C.END, 0, at, 0, List.of()).valid(), "Refused the limits");
        for (var bad : List.of(new RyujinArtS2C(0, 4, 0, 0, at, 0, List.of()), new RyujinArtS2C(1, -1, 0, 0, at, 0, List.of()), new RyujinArtS2C(1, 4, -1, 0, at, 0, List.of()), new RyujinArtS2C(1, 4, RyujinArtS2C.FISTS + 1, 0, at, 0, List.of()), new RyujinArtS2C(1, 4, RyujinArtS2C.END + 1, 0, at, 0, List.of()),
                new RyujinArtS2C(1, 4, 0, -1, at, 0, List.of()), new RyujinArtS2C(1, 4, 0, RyujinArtS2C.MAX_AGE + 1, at, 0, List.of()), new RyujinArtS2C(1, 4, 0, 0, new Vec3(0, Double.NaN, 0), 0, List.of()), new RyujinArtS2C(1, 4, 0, 0, at, Float.NaN, List.of()),
                new RyujinArtS2C(1, 4, RyujinArtS2C.FISTS, 0, at, 0, List.of(3, 8)), new RyujinArtS2C(1, 4, RyujinArtS2C.HIT, 0, at, 0, List.of(-1)), new RyujinArtS2C(1, 4, RyujinArtS2C.HIT, 0, at, 0, List.of(5, 5)), new RyujinArtS2C(1, 4, RyujinArtS2C.HIT, 0, at, 0, tooMany)))
            yes(!bad.valid(), "Accepted " + bad);
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try { RyujinArtS2C.encode(new RyujinArtS2C(1, 4, RyujinArtS2C.HIT, 0, at, 0, tooMany), buffer); boolean refused = false; try { RyujinArtS2C.decode(buffer); } catch (io.netty.handler.codec.DecoderException e) { refused = true; } yes(refused, "Read more targets than the limit"); } finally { buffer.release(); }
    }

    /** The poses never break, the fist stands still after the blow, and the hand of who looks from inside stays above the bar while it fights. */
    public static void poses() {
        double[] rest = {.56, -.5, -.72, -.3, .8, -.5};
        for (var kind : RyujinSealedChoreography.KINDS) for (float side = -1; side < 2; side += 2) for (double age = 0; age < RyujinSealedChoreography.length(kind); age += .05) {
            var s = RyujinSealedChoreography.stance(kind, age, side); for (var v : List.of(s.arm(), s.free(), s.body(), s.item())) yes(Double.isFinite(v.x + v.y + v.z), "Broken pose of " + kind + " at " + age); yes(Double.isFinite(s.legSword() + s.legFree() + s.down()) && s.weight() >= 0 && s.weight() <= 1, "Broken legs of " + kind + " at " + age);
            for (double v : RyujinSealedChoreography.firstPerson(kind, age, rest)) yes(Double.isFinite(v), "Broken hand of " + kind + " at " + age); var other = RyujinSealedChoreography.otherHand(kind, age); if (other != null) for (double v : other) yes(Double.isFinite(v), "Broken other hand of " + kind + " at " + age);
        }
        for (String kind : List.of("ikkotsu", "sokotsu")) { double from = kind.equals("ikkotsu") ? 8 : 10, to = kind.equals("ikkotsu") ? 18 : 13.9; var first = RyujinSealedChoreography.firstPerson(kind, from, rest); var body = RyujinSealedChoreography.stance(kind, from, 1).arm();
            for (double age = from; age <= to; age += .1) { var now = RyujinSealedChoreography.firstPerson(kind, age, rest); for (int i = 0; i < 3; i++) yes(Math.abs(now[i] - first[i]) < 1e-3, "The fist of " + kind + " moves at " + age); yes(RyujinSealedChoreography.stance(kind, age, 1).arm().distanceTo(body) < 1e-3, "The arm of " + kind + " moves at " + age); yes(now[1] >= -.38 * -now[2] - 1e-6, "The fist of " + kind + " sinks behind the bar at " + age); } }
        for (double age = 0; age < 36; age += .5) yes(!RyujinSealedChoreography.sheathed("sealed_cut", age) && !RyujinSealedChoreography.sheathed("sealed_sweep", age), "A cut with the sword at the waist"); yes(RyujinSealedChoreography.sheathed("ikkotsu", 8) && RyujinSealedChoreography.sheathed("sokotsu", 14) && !RyujinSealedChoreography.sheathed("ikkotsu", 22) && !RyujinSealedChoreography.sheathed("sokotsu", 28), "The sword is not where it should be");
    }
}
