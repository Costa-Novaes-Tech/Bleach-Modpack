package com.bleachmod.common.visual;

import com.bleachmod.common.network.s2c.FlameArtS2C;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import java.util.List;
import java.util.stream.IntStream;

/** The wire, the shape and the poses of the fire of the Shikai of Ryujin Jakka. */
public final class FlameRegression {
    private FlameRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }

    public static void packets() {
        var many = IntStream.range(0, FlameArtS2C.MAX_TARGETS).boxed().toList(); var tooMany = IntStream.range(0, FlameArtS2C.MAX_TARGETS + 1).boxed().toList();
        for (var m : List.of(new FlameArtS2C(4, FlameArtS2C.TAIMATSU, 130, 4, List.of()), new FlameArtS2C(4, FlameArtS2C.END, 12, 0, List.of()), new FlameArtS2C(4, FlameArtS2C.BURN, 80, 0, many))) { yes(m.valid(), "Refused " + m); var b = new FriendlyByteBuf(Unpooled.buffer()); try { FlameArtS2C.encode(m, b); yes(m.equals(FlameArtS2C.decode(b)) && b.readableBytes() == 0, "Changed on the way " + m); } finally { b.release(); } }
        for (var bad : List.of(new FlameArtS2C(-1, 0, 0, 0, List.of()), new FlameArtS2C(4, 3, 0, 0, List.of()), new FlameArtS2C(4, 0, -1, 0, List.of()), new FlameArtS2C(4, 0, FlameArtS2C.MAX_AGE + 1, 0, List.of()), new FlameArtS2C(4, 0, 0, 21, List.of()), new FlameArtS2C(4, FlameArtS2C.TAIMATSU, 0, 0, List.of(3)), new FlameArtS2C(4, FlameArtS2C.BURN, 0, 0, List.of(5, 5)), new FlameArtS2C(4, FlameArtS2C.BURN, 0, 0, List.of(-1)), new FlameArtS2C(4, FlameArtS2C.BURN, 0, 0, tooMany))) yes(!bad.valid(), "Accepted " + bad);
    }
    /** The bands stay between the clean circle and the border of the rule, under the ceiling there is, from the first tick to the last, and leave nothing behind. */
    public static void ring() {
        var r = new TaimatsuPath.Ring(); double[] at = new double[3]; for (double roof : new double[]{99, 2.9}) for (double t = 0; t <= TaimatsuPath.LASTS; t += 1.5) for (int i = 0; i < TaimatsuPath.BANDS; i++) for (double s = 0; s <= 1; s += .05) {
            TaimatsuPath.ring(s, i, t, 1, TaimatsuPath.LASTS, roof, r); TaimatsuPath.at(r, 0, 0, t, TaimatsuPath.LASTS, at); double far = Math.hypot(at[0], at[2]); yes(far > TaimatsuPath.CLEAR - .5 && far < TaimatsuPath.BORDER + .7, "A band at " + far + " on tick " + t); yes(at[1] < Math.min(roof, 12) * 1.06 && at[1] > -1, "A band at the height " + at[1]);
        }
        yes(TaimatsuPath.radius(.3, 4, 2, TaimatsuPath.LASTS) > 6 && TaimatsuPath.radius(.4, 11.3, 20, TaimatsuPath.LASTS) > 8.5 && TaimatsuPath.radius(1, 2.9, 60, TaimatsuPath.LASTS) > 8.5, "It opens late"); yes(TaimatsuPath.torn(1, TaimatsuPath.LASTS + TaimatsuPath.GOES, TaimatsuPath.LASTS) >= 1, "Something stays"); yes(TaimatsuPath.torn(0, TaimatsuPath.LASTS + 10, TaimatsuPath.LASTS) > TaimatsuPath.torn(1, TaimatsuPath.LASTS + 10, TaimatsuPath.LASTS), "It tears everywhere at once");
        for (double y = .6; y < 2.6; y += .2) yes(TaimatsuPath.window(y, 11.3) > .78, "No window at " + y); yes(TaimatsuPath.window(6, 11.3) < .4, "No arch over him"); for (int t = 0; t < 200; t += 10) yes(TaimatsuPath.wave(.5, 11.3, t + .1) > .3 && TaimatsuPath.wave(5, 11.3, t + 7) == 0, "The blow of tick " + t + " is not seen");
    }
    /** The wall of the release: more than four times his height, much wider than tall, closed, behind him and never over him, and gone when the release always was. */
    public static void wall() {
        double wide = RyujinWallPath.side(RyujinWallPath.HALF) * 2; yes(RyujinWallPath.TALL > 4 * 1.8 && wide > 2 * RyujinWallPath.TALL, "The wall is small: " + wide); yes(RyujinWallPath.ahead(0) < -2, "It stands on him"); yes(RyujinWallPath.ahead(RyujinWallPath.HALF) > 0, "Its ends do not come forward");
        for (double a = -RyujinWallPath.OWN; a <= RyujinWallPath.OWN; a += RyujinWallPath.STEP) yes(Math.hypot(RyujinWallPath.side(a), RyujinWallPath.ahead(a)) >= RyujinWallPath.BACK - 1e-9, "It touches him at " + a); for (double a = -50; a <= 50; a += 5) yes(RyujinWallPath.crest(a, RyujinWallPath.HALF) > .85, "A gap at " + a);
        yes(RyujinWallPath.grown(0) == 0 && RyujinWallPath.grown(6) > .99 && RyujinWallPath.lost(17) == 0 && RyujinWallPath.lost(33) >= 1, "It lasts more or less than before");
    }
    /** The fire of the Leque is where its rule hurts: the white roll gets to an angle on the tick that angle is first hurt, never before; over the border and behind him nothing of it is a blow. And he cuts once and stands. */
    public static void fan() {
        for (double a = -56; a < 81; a += 1.5) { int first = -1; for (int age = 6; age <= 20 && first < 0; age++) if (Math.abs(a - (-70 + (age - 6) * 10)) < FanPath.WINDOW) first = age; yes(first > 0, "The rule never gets to " + a); yes(FanPath.edge(first) >= a - 1e-6, "The fire is late at " + a); yes(first == 6 || FanPath.edge(first - 1) < a + 1e-6, "The fire is early at " + a); }
        for (double t = 0; t < 60; t += .5) yes(FanPath.edge(t + .5) >= FanPath.edge(t) - 1e-9, "It goes back on tick " + t); yes(FanPath.edge(2) < -110 && FanPath.edge(5) < -70, "It is not born behind him"); yes(FanPath.edge(40) < 97, "It closes behind him"); yes(FanPath.lost(28) >= 1 && FanPath.wall(2, FanPath.since(80, FanPath.BURNS)) < .02, "It burns for too long");
        double[] p = new double[2]; double top = 0, ahead = -9; for (double s = 0; s <= 1; s += .01) { FanPath.cut(s, p); top = Math.max(top, p[1]); ahead = Math.max(ahead, p[0]); yes(p[1] >= -.01 && p[1] < 1.02, "The roll leaves itself"); } yes(Math.abs(ahead - FanPath.AHEAD) < .05 && top > .98, "The roll is not where it says: " + ahead); yes(FanPath.crest(14) > FanPath.HIGH && FanPath.WALLS[2] > 4 * 1.8, "It is small"); yes(FanPath.WALLS[0] < 1.5 && FanPath.WALLS[1] < 2.2, "He cannot see over the near walls");
        var drawn = RyujinShikaiChoreography.points(RyujinShikaiChoreography.FAN, 4); var swept = RyujinShikaiChoreography.points(RyujinShikaiChoreography.FAN, 10.5); yes(drawn[0].x > .5 && swept[0].x < -.5 && swept[2].normalize().x < -.8, "It is not one cut from his right to his left"); yes(RyujinShikaiChoreography.points(RyujinShikaiChoreography.FAN, 18)[0].distanceTo(swept[0]) < .1, "He does not stand after the blow"); var back = RyujinShikaiChoreography.points(RyujinShikaiChoreography.FAN_BACK, 4); var away = RyujinShikaiChoreography.points(RyujinShikaiChoreography.FAN_BACK, 10.5); yes(back[0].x < -.5 && away[0].x > .8, "The left hand does not go with the fire");
    }
    private static final List<String> KINDS = List.of(RyujinShikaiChoreography.RELEASE, RyujinShikaiChoreography.TAIMATSU, RyujinShikaiChoreography.FAN, RyujinShikaiChoreography.FAN_BACK, RyujinShikaiChoreography.DOWN, RyujinShikaiChoreography.ACROSS, RyujinShikaiChoreography.RISING);
    /** What was seen in the work, as it is written: upright, laid, arms open; both hands on the hilt, and then still, with the point to the ground. And no pose ever breaks or stays after its end. */
    public static void release() {
        double[] rest = {.56, -.5, -.72, -.3, .8, -.5}; for (var kind : KINDS) for (float side = -1; side < 2; side += 2) for (double t = 0; t <= RyujinShikaiChoreography.length(kind); t += .1) { var p = RyujinShikaiChoreography.stance(kind, t, side); for (var v : List.of(p.arm(), p.free(), p.body(), p.item())) yes(Double.isFinite(v.x + v.y + v.z), "Broken " + kind + " at " + t); yes(Double.isFinite(p.legSword() + p.legFree() + p.head() + p.down()) && p.weight() >= 0 && p.weight() <= 1, "Broken legs of " + kind + " at " + t); if (kind.equals(KINDS.get(0)) || kind.equals(KINDS.get(1))) for (double v : RyujinShikaiChoreography.firstPerson(kind, t, rest)) yes(Double.isFinite(v), "Broken hand of " + kind + " at " + t); }
        for (var kind : KINDS) yes(RyujinShikaiChoreography.stance(kind, RyujinShikaiChoreography.length(kind), 1).weight() == 0, "The body is not given back after " + kind);
        var up = RyujinShikaiChoreography.points(KINDS.get(0), 8); yes(up[2].normalize().z > .95, "The sword is not upright"); var laid = RyujinShikaiChoreography.points(KINDS.get(0), 15); yes(laid[2].normalize().x < -.9 && laid[1].y > .8, "The sword is not laid on the other palm"); var open = RyujinShikaiChoreography.points(KINDS.get(0), 24); yes(open[0].normalize().x > .8 && open[1].normalize().x < -.8, "The arms do not open");
        for (double t = 20; t < TaimatsuPath.LASTS; t += 9) { var still = RyujinShikaiChoreography.points(KINDS.get(1), t); yes(still[2].normalize().z < -.6 && still[0].z < 0 && still[1].z < 0, "He does not stand still on tick " + t); } for (double t = 14; t < TaimatsuPath.LASTS; t += 1) { double[] h = RyujinShikaiChoreography.firstPerson(KINDS.get(1), t, rest); yes(h[0] / -h[2] > .6, "The hand comes into the middle of the view on tick " + t); }
        for (double lands : new double[]{3, 6, 9}) { yes(Math.abs(RyujinShikaiChoreography.beat(lands, lands, 14) - RyujinShikaiChoreography.LANDS) < 1e-9, "The blow lands before or after the rule"); yes(Math.abs(RyujinShikaiChoreography.beat(14, lands, 14) - RyujinShikaiChoreography.BLOW) < 1e-9, "The blow ends badly"); }
        yes(RyujinShikaiChoreography.DOWN.equals(RyujinShikaiChoreography.blow("bettercombat:two_handed_slash_vertical_right")) && RyujinShikaiChoreography.ACROSS.equals(RyujinShikaiChoreography.blow("bettercombat:one_handed_slash_horizontal_right")) && RyujinShikaiChoreography.RISING.equals(RyujinShikaiChoreography.blow("bettercombat:one_handed_uppercut_right")) && RyujinShikaiChoreography.blow("bettercombat:one_handed_stab") == null, "A swing has the wrong body");
    }
}
