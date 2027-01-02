package com.bleachmod.common.visual;

import com.bleachmod.common.network.s2c.NozarashiArtS2C;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.stream.IntStream;
import static com.bleachmod.common.visual.NozarashiSealedChoreography.*;

/** The wire and the poses of the sealed Nozarashi. */
public final class NozarashiArtRegression {
    private NozarashiArtRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }
    private static NozarashiArtS2C message(int id, int owner, int task, int age, Vec3 at, float yaw, float size, List<Integer> targets) { return new NozarashiArtS2C(id, owner, task, age, at, yaw, size, true, targets); }

    public static void packets() {
        var at = new Vec3(1.5, 64, -3);
        for (int task : new int[]{NozarashiArtS2C.CUT, NozarashiArtS2C.PRESSURE, NozarashiArtS2C.BARE, NozarashiArtS2C.COVERED, NozarashiArtS2C.KENDO, NozarashiArtS2C.HIT, NozarashiArtS2C.END}) {
            var m = message(9, 4, task, 12, at, -97.5F, .35F, task == NozarashiArtS2C.HIT ? List.of(8, 3) : List.of()); yes(m.valid(), "Refused " + task);
            var b = new FriendlyByteBuf(Unpooled.buffer()); try { NozarashiArtS2C.encode(m, b); yes(m.equals(NozarashiArtS2C.decode(b)) && b.readableBytes() == 0, "Changed on the way " + task); } finally { b.release(); }
            yes(m.state() == task < 32, "State or event " + task);
        }
        yes(NozarashiArtS2C.lands(NozarashiArtS2C.CUT) == 5 && NozarashiArtS2C.lands(NozarashiArtS2C.KENDO) == 12 && NozarashiArtS2C.lands(NozarashiArtS2C.PRESSURE) == 0, "The ticks of the rule");
        var many = IntStream.range(0, NozarashiArtS2C.MAX_TARGETS).boxed().toList(); var tooMany = IntStream.range(0, NozarashiArtS2C.MAX_TARGETS + 1).boxed().toList();
        yes(message(1, 4, NozarashiArtS2C.HIT, NozarashiArtS2C.MAX_AGE, at, 180, 1, many).valid() && message(1, 0, NozarashiArtS2C.END, 0, at, 0, 0, List.of()).valid(), "Refused the limits");
        for (var bad : List.of(message(0, 4, 0, 0, at, 0, 1, List.of()), message(1, -1, 0, 0, at, 0, 1, List.of()), message(1, 4, -1, 0, at, 0, 1, List.of()), message(1, 4, NozarashiArtS2C.KENDO + 1, 0, at, 0, 1, List.of()), message(1, 4, NozarashiArtS2C.END + 1, 0, at, 0, 1, List.of()),
                message(1, 4, 0, -1, at, 0, 1, List.of()), message(1, 4, 0, NozarashiArtS2C.MAX_AGE + 1, at, 0, 1, List.of()), message(1, 4, 0, 0, new Vec3(0, Double.NaN, 0), 0, 1, List.of()), message(1, 4, 0, 0, at, Float.NaN, 1, List.of()), message(1, 4, 0, 0, at, 0, 1.5F, List.of()), message(1, 4, 0, 0, at, 0, Float.NaN, List.of()),
                message(1, 4, NozarashiArtS2C.CUT, 0, at, 0, 1, List.of(3)), message(1, 4, NozarashiArtS2C.HIT, 0, at, 0, 1, List.of(-1)), message(1, 4, NozarashiArtS2C.HIT, 0, at, 0, 1, List.of(5, 5)), message(1, 4, NozarashiArtS2C.HIT, 0, at, 0, 1, tooMany)))
            yes(!bad.valid(), "Accepted " + bad);
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try { NozarashiArtS2C.encode(message(1, 4, NozarashiArtS2C.HIT, 0, at, 0, 1, tooMany), buffer); boolean refused = false; try { NozarashiArtS2C.decode(buffer); } catch (io.netty.handler.codec.DecoderException e) { refused = true; } yes(refused, "Read more targets than the limit"); } finally { buffer.release(); }
    }

    /** The poses never break nor jump, both hands stay on the grip while the rule of the sheet says so, and the silence before the Kendo is one. */
    public static void poses() {
        double[] rest = {.56, -.5, -.72, -.3, .8, -.5};
        for (var kind : KINDS) for (float side = -1; side < 2; side += 2) { double[] before = null;
            for (double age = .05; age < length(kind); age += .05) {
                var s = stance(kind, age, side); for (var v : List.of(s.arm(), s.free(), s.body(), s.item(), shrug(kind, age))) yes(Double.isFinite(v.x + v.y + v.z), "Broken pose of " + kind + " at " + age); yes(Double.isFinite(s.legSword() + s.legFree() + s.down() + s.head()) && s.weight() >= 0 && s.weight() <= 1, "Broken legs of " + kind + " at " + age);
                double down = .72 * (1 - Math.cos(Math.max(Math.abs(s.legSword() + leanOf(s)), Math.abs(s.legFree() + leanOf(s))))); yes(s.down() - down < .05, "The feet of " + kind + " sink " + (s.down() - down) + " at " + age);
                var edge = edge(kind, age, side); if (before != null) for (int i = 0; i < 6; i++) yes(Math.abs(edge[i] - before[i]) < .45, "The blade of " + kind + " jumps at " + age); before = edge; yes(Math.abs(Math.sqrt(Math.pow(edge[3] - edge[0], 2) + Math.pow(edge[4] - edge[1], 2) + Math.pow(edge[5] - edge[2], 2)) - (POINT - GUARD) * .9375 / 16) < 1e-6, "The blade of " + kind + " changes its length");
                var hand = firstPerson(kind, age, rest); for (double v : hand) yes(Double.isFinite(v), "Broken hand of " + kind + " at " + age); var other = otherHand(kind, age, hand, SECOND * .042); if (other != null) for (double v : other) yes(Double.isFinite(v), "Broken other hand of " + kind + " at " + age); for (double v : shoulder(kind, age)) yes(Double.isFinite(v), "Broken shoulder of " + kind);
            } }
        for (double age = 4; age <= 28; age += .25) yes(both(KENDO, age) > .999 && otherHand(KENDO, age, firstPerson(KENDO, age, rest), SECOND * .042) != null, "One hand at " + age);
        for (double age = 3.4; age <= 28; age += .25) { var far = shrug(KENDO, age); yes(far.length() < 4.5, "The other shoulder would come " + far.length() + " pixels at " + age); }
        var high = firstPerson(KENDO, 8, rest); var still = stance(KENDO, 8, 1); for (double age = 8; age <= 10.8; age += .1) { var now = firstPerson(KENDO, age, rest); for (int i = 0; i < 6; i++) yes(Math.abs(now[i] - high[i]) < .05, "The hands move in the silence"); yes(stance(KENDO, age, 1).body().distanceTo(still.body()) < .05 && stance(KENDO, age, 1).arm().distanceTo(still.arm()) < .05, "The body moves in the silence"); }
        for (double age = 4.7; age <= 11; age += .1) yes(firstPerson(CUT, age, rest)[1] >= -.38 * -firstPerson(CUT, age, rest)[2] - 1e-6, "The hand of the cut sinks behind the bar");
        yes(!holding(BARE, 4) && holding(BARE, 4.2) && !holding(BARE, 5.5) && holding(COVERED, 3) && !holding(COVERED, 3.5), "The eyepatch is in two places");
    }
    private static double leanOf(FrostChoreography.Stance s) { return -s.body().x; }
}
