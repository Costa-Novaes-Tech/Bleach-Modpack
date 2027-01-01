package com.bleachmod.common.visual;

import com.bleachmod.common.network.s2c.DaigurenS2C;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import java.util.List;
import java.util.stream.IntStream;

/** The wire of the Bankai of Hyorinmaru and the way of its tail. */
public final class DaigurenRegression {
    private DaigurenRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }

    public static void packets() {
        for (var m : List.of(DaigurenS2C.petals(4, 12), DaigurenS2C.petals(4, 0), new DaigurenS2C(4, DaigurenS2C.TAIL, 3, -97.5F, List.of()), new DaigurenS2C(4, DaigurenS2C.HIT, 13, 0, List.of(8, 3)), new DaigurenS2C(4, DaigurenS2C.STOP, 0, 0, List.of()))) {
            yes(m.valid(), "Refused " + m); var b = new FriendlyByteBuf(Unpooled.buffer()); try { DaigurenS2C.encode(m, b); yes(m.equals(DaigurenS2C.decode(b)) && b.readableBytes() == 0, "Changed on the way " + m); } finally { b.release(); }
        }
        for (var bad : List.of(DaigurenS2C.petals(4, 13), DaigurenS2C.petals(-1, 3), DaigurenS2C.petals(4, -1), new DaigurenS2C(4, 4, 0, 0, List.of()), new DaigurenS2C(4, DaigurenS2C.TAIL, 0, Float.NaN, List.of()), new DaigurenS2C(4, DaigurenS2C.HIT, 0, 0, List.of(-2)), new DaigurenS2C(4, DaigurenS2C.HIT, 0, 0, IntStream.range(0, DaigurenS2C.MAX_TARGETS + 1).boxed().toList()))) yes(!bad.valid(), "Accepted " + bad);
        var b = new FriendlyByteBuf(Unpooled.buffer()); try { DaigurenS2C.encode(new DaigurenS2C(4, DaigurenS2C.HIT, 0, 0, IntStream.range(0, DaigurenS2C.MAX_TARGETS + 1).boxed().toList()), b); boolean refused = false; try { DaigurenS2C.decode(b); } catch (io.netty.handler.codec.DecoderException e) { refused = true; } yes(refused, "Read more targets than the limit"); } finally { b.release(); }
    }
    /** It winds back, goes once around without ever stopping or turning back, ends where it began, and is where the rule says when it wounds. */
    public static void tail() {
        double before = DaigurenTail.angle(0), least = before; yes(before == DaigurenTail.REST, "It begins at rest");
        for (double t = .05; t <= DaigurenTail.LIFE; t += .05) { double a = DaigurenTail.angle(t); yes(Double.isFinite(a) && Math.abs(a - before) < 4, "It jumps at " + t); if (t > DaigurenTail.GATHER + 1) yes(a >= before - 1e-9, "It turns back at " + t); least = Math.min(least, a); before = a; }
        yes(least < DaigurenTail.REST - 15, "It never gathers"); yes(Math.abs(before - DaigurenTail.REST - 360) < 1e-6, "It does not close the circle: " + before);
        double last = 0; for (double a = DaigurenTail.FROM; a <= DaigurenTail.TO; a += 5) { double t = DaigurenTail.passes(a, 2.5); yes(t > last, "It passes backwards at " + a); yes(Math.abs(DaigurenTail.angle(t, 2.5 / DaigurenTail.REACH) - a) < .1, "It is not there when it wounds: " + a); last = t; }
        yes(DaigurenTail.passes(0, 2.2) > 10, "The one ahead is still shielded by the wound of the blade"); yes(DaigurenTail.passes(180, 2) < 0 && DaigurenTail.passes(DaigurenTail.TO + 1, 2) < 0 && DaigurenTail.passes(DaigurenTail.FROM - 1, 2) < 0, "It wounds behind him"); yes(DaigurenTail.passes(DaigurenTail.TO, DaigurenTail.REACH) < DaigurenTail.LIFE, "It wounds after it is over");
    }
    // ---- the tail and the wings ----
    /** Everything he may do while he wears them, each from the moment before it until he stands again. */
    enum Doing { STANDS, WALKS, RUNS, BACKS, LEFT, RIGHT, TURNS, SPINS, JUMPS, BLOW, BLOW_WALKING, BLOW_AND_ON, STABS, RYUSENKA, HYDRA, ERUPTION, ZONE, BORN }
    /** How far the tail is inside a blade of a wing at the worst moment, in blocks; not more than 0 when it never touches one. {@code frame}: ticks between two pictures. {@code closed}: how the owner sees them over his shoulder. */
    static double worst(Doing what, int hand, double frame, double closed, StringBuilder told) { return play(what, hand, frame, closed, told)[0]; }
    /** The sharpest turn the tail makes from one link to the next, in degrees. */
    static double sharpest(Doing what, int hand) { return play(what, hand, 1 / 3.0, 0, null)[1]; }
    private static double[] play(Doing what, int hand, double frame, double closed, StringBuilder told) {
        var m = new DaigurenMotion(); m.hand = hand; var d = new DaigurenMotion.Drive(); d.closed = closed; double x = 0, y = 0, z = 0, yaw = .4, seen = yaw, tilt = 0, most = -1e9, sharp = 0; var f = new DaigurenShape.Feather(); var p = new double[3]; var q = new double[3];
        for (double t = 0; t < 130; t += frame) {
            double a = t - 30, go = 0, aside = 0, rise = 0; boolean on = a >= 0 && a < 45; d.runs = false; d.act = null; d.scene = -1; d.falls = false; d.ground = true;
            switch (what) { case WALKS, BLOW_WALKING -> go = on ? .2159 : 0; case RUNS -> { go = on ? .2806 : 0; d.runs = on; } case BACKS -> go = on ? -.2159 : 0; case LEFT -> aside = on ? -.2159 : 0; case RIGHT -> aside = on ? .2159 : 0;
                case TURNS -> yaw = .4 + (a < 0 ? 0 : Math.min(a, 40) * .09) - (a < 50 ? 0 : Math.min(a - 50, 20) * .18); case SPINS -> yaw = .4 + 2.6 * Math.min(1, Math.max(0, a / 7)) - 2.6 * Math.min(1, Math.max(0, (a - 30) / 7));
                case JUMPS -> { rise = a >= 0 && a < 30 ? .42 - .05 * a : 0; d.falls = a >= 0 && a < 30; d.ground = !d.falls; } case STABS -> { m.swung = a < 0 ? -1e9 : 30 + 12 * Math.floor(a / 12); if (a > 60) m.swung = -1e9; }
                case RYUSENKA -> { d.act = a >= 0 && a < 24 ? "ryusenka" : null; d.acting = a; } case HYDRA -> { d.act = a >= 0 && a < 20 ? "hydra_assault" : null; d.acting = a; } case ERUPTION -> { d.act = a >= 0 && a < 24 ? "ice_eruption" : null; d.acting = a; } case ZONE -> { d.act = a >= 0 && a < 24 ? "glacial_zone" : null; d.acting = a; } case BORN -> d.scene = t < 100 ? 300 + t * .999 : -1; default -> { } }
            if (what.name().startsWith("BLOW")) { m.swung = a < -6 ? -1e9 : -6 + 30; if (a >= 0 && Double.isNaN(m.tail)) { m.tail = 30; m.tailYaw = yaw; } if (what == Doing.BLOW_AND_ON && a > 6.5) m.swung = 30 + 6.5 + 12.5 * Math.floor((a - 6.5) / 12.5); }
            double strike = m.strike(t), twist = 0, lean = .05; if (strike >= 0) { var s = DaigurenPose.blow(strike, hand); twist = s.body().y * s.weight() * (what == Doing.BLOW_AND_ON ? .6 : 1); lean = -s.body().x * s.weight(); }
            d.speed = Math.hypot(go, aside); d.forward = go; d.rise = rise; x += (-Math.sin(yaw) * go - Math.cos(yaw) * aside) * frame; z += (Math.cos(yaw) * go - Math.sin(yaw) * aside) * frame; y = Math.max(0, y + rise * frame);
            double k = t == 0 ? 1 : 1 - Math.exp(-frame / 1.5); seen += (yaw - twist * .42 - seen) * k; tilt += (lean * .42 - tilt) * k; double tx = -Math.sin(seen), tz = Math.cos(seen), c = Math.cos(tilt), s = Math.sin(tilt); double[] axes = {-tz, 0, tx, tx * c, -s, tz * c, tx * s, c, tz * s}; System.arraycopy(axes, 0, m.hung, 0, 9);
            double bx = -Math.sin(yaw - twist), bz = Math.cos(yaw - twist), up = 1.26 - .6 * (1 - Math.cos(lean)); for (int i = 0; i < 2; i++) { double o = i == 0 ? .12 : -.12; m.root[i][0] = x - bz * o - bx * .125 + bx * lean * .5; m.root[i][1] = y + up; m.root[i][2] = z + bx * o - bz * .125 + bz * lean * .5; } m.hip[0] = x - bx * .12; m.hip[1] = y + .80; m.hip[2] = z - bz * .12; m.stand[0] = x; m.stand[1] = y; m.stand[2] = z;
            m.step(d, t, t == 0 ? 0 : frame, t == 0); for (int i = 2; i < DaigurenShape.NODES - 1; i++) { double dot = 0, la = 0, lb = 0; for (int e = 0; e < 3; e++) { double b0 = m.node[i][e] - m.node[i - 1][e], b1 = m.node[i + 1][e] - m.node[i][e]; dot += b0 * b1; la += b0 * b0; lb += b1 * b1; } sharp = Math.max(sharp, Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot / Math.sqrt(la * lb)))))); } double heavy = DaigurenShape.heavy(m.strike(t));
            for (int i = 0; i <= 66; i++) { double u = Math.min(1, .07 + i / 64.0), r = DaigurenShape.radius(u, heavy) + .05; DaigurenShape.spine(m.node, u, p); if (i > 60) { DaigurenShape.spine(m.node, .96, q); double l = Math.sqrt(Math.pow(p[0] - q[0], 2) + Math.pow(p[1] - q[1], 2) + Math.pow(p[2] - q[2], 2)), g = (i - 60) / 6.0 * .72 / l; for (int e = 0; e < 3; e++) p[e] += (p[e] - q[e]) * g; r = .16; } // and the spear at its end
                for (int side = -1; side < 2; side += 2) for (int row = 0; row < DaigurenShape.ROWS.length; row++) for (int j = 0; j < DaigurenShape.Wing.many(row, false); j++) { var w = m.wing(side); if (!w.feather(m, row, j, false, 1e3, t, f)) continue; double deep = w.deep(f, p[0], p[1], p[2], r); if (deep > most) { most = deep; if (told != null) { told.setLength(0); told.append(String.format("%s hand %d frame %.2f tick %.1f u %.2f wing %d row %d blade %d, at %.2f %.2f %.2f and the blade at %.2f %.2f %.2f", what, hand, frame, a, u, side * hand, row, j, p[0] - x, p[1] - y, p[2] - z, f.at[0] - x, f.at[1] - y, f.at[2] - z)); } } } }
        } return new double[]{most, sharp};
    }
    /** Ch. 170: it is born at his back and passes behind the wings. Whatever he does, and for either hand, no blade of them is crossed by it, and it bends without folding. */
    public static void behindTheWings() {
        for (var what : Doing.values()) for (int hand = -1; hand < 2; hand += 2) for (double frame : new double[]{1 / 3.0, 1}) for (double closed : new double[]{0, .30}) { var told = new StringBuilder(); double in = worst(what, hand, frame, closed, told); yes(in <= 0, "The tail is " + Math.round(in * 100) / 100.0 + " blocks inside a wing: " + told); }
        for (var what : Doing.values()) for (int hand = -1; hand < 2; hand += 2) { double turn = sharpest(what, hand); yes(turn < 60, "The tail folds on itself, " + Math.round(turn) + " degrees from one link to the next: " + what + " hand " + hand); }
    }
}
