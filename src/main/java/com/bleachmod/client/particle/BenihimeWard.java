package com.bleachmod.client.particle;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.*;
import com.bleachmod.common.network.s2c.BenihimeArtS2C;
import com.bleachmod.common.technique.BenihimePolicy;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import java.util.*;
import static com.bleachmod.client.particle.CrimsonThread.*;
import static com.bleachmod.common.visual.CrimsonNet.*;
import static com.bleachmod.common.visual.CrimsonWard.*;

/**
 * Chikasumi no Tate: mist closes into a full crimson plate in front of its user, a tall uneven hexagon with no frame and nothing drawn inside. Every blow it stops bites pieces off its edge and leaves cracks, more the more it took. Out of time it goes back to mist; with nothing left it bursts in pieces.
 * Drawn by {@link BenihimeArts}, in its passes. The server says when it is up, what touches it and what is left.
 */
final class BenihimeWard {
    private static final int MAX = 12, TOUCHES = 12; private static final double RING = 9;
    private static final class Ward {
        final int owner; final double start; double left, end = Double.NaN; boolean broke; /** x, y, when, how much it took. */ final List<double[]> touches = new ArrayList<>(); double shut; double seen; /** Where it stood when it ended. */ final double[] last = new double[12]; boolean placed, own;
        Ward(int owner, double start, double left) { this.owner = owner; this.start = start; this.left = left; }
    }
    private static final Map<Integer, Ward> WARDS = new LinkedHashMap<>();
    private BenihimeWard() { }

    static void clear() { WARDS.clear(); }
    static boolean idle() { return WARDS.isEmpty(); }
    /** True when this message was about a shield. */
    static boolean accept(BenihimeArtS2C m, double now) {
        var w = WARDS.get(m.id()); if (m.task() == BenihimeArtS2C.SHIELD) {
            if (w != null) return true; if (WARDS.size() >= MAX) WARDS.remove(WARDS.keySet().iterator().next()); w = new Ward(m.owner(), now - m.age(), m.size()); WARDS.put(m.id(), w);
            double gone = BenihimePolicy.SHIELD_CAPACITY - m.size(); for (int i = 0; i < 3 && gone > .5; i++) w.touches.add(new double[]{(hash(m.id(), i) - .5) * 1.8, (hash(m.id(), i + 5) - .5) * 1.6, now - 99, gone / 3}); return true; // who arrives late finds it as cracked as it is
        }
        if (w == null) return false; if (!Double.isNaN(w.end)) return true;
        if (m.task() == BenihimeArtS2C.END) { w.end = now; return true; }
        var who = Minecraft.getInstance().level.getEntity(w.owner); double yaw = Math.toRadians(who == null ? 0 : who.getYRot()); var way = m.to().subtract(m.from()); double[] at = new double[2]; contact(-way.x * Math.cos(yaw) - way.z * Math.sin(yaw), way.y, -way.x * Math.sin(yaw) + way.z * Math.cos(yaw), at);
        if (w.touches.size() >= TOUCHES) w.touches.remove(0); w.touches.add(new double[]{at[0], at[1], now, Math.max(1, w.left - m.size())}); w.left = m.size(); if (m.task() == BenihimeArtS2C.BREAK) { w.end = now; w.broke = true; } if (BenihimeArts.QA) BenihimeArts.log("touch left=%.1f x=%.2f y=%.2f broke=%s", w.left, at[0], at[1], w.broke); return true;
    }
    static void step(double now) { WARDS.values().removeIf(w -> !Double.isNaN(w.end) ? now - w.end > (w.broke ? BREAK : FADE + 3) : now - w.start > BenihimePolicy.SHIELD_TICKS + 6); }

    // ---- its axes: the middle, right, up and ahead ----
    private static double ox, oy, oz, rx, ry, rz, ux, uy, uz, fx, fy, fz, size, deep, away;
    private static boolean place(Minecraft mc, Ward w, float partial, double[] eye) {
        if (Double.isNaN(w.end) || !w.placed) {
            if (!(mc.level.getEntity(w.owner) instanceof Player p)) { if (!w.placed) return false; } else {
                w.own = BenihimeArts.own(w.owner, mc); double[] a = w.last; if (w.own) { System.arraycopy(eye, 0, a, 0, 12); }
                else { double yaw = Math.toRadians(p.getViewYRot(partial)); a[0] = Mth.lerp(partial, p.xo, p.getX()); a[1] = Mth.lerp(partial, p.yo, p.getY()) + MIDDLE - (p.isCrouching() ? .15 : 0); a[2] = Mth.lerp(partial, p.zo, p.getZ()); a[3] = -Math.cos(yaw); a[4] = 0; a[5] = -Math.sin(yaw); a[6] = 0; a[7] = 1; a[8] = 0; a[9] = -Math.sin(yaw); a[10] = 0; a[11] = Math.cos(yaw); }
                w.shut += ((p.isUsingItem() ? 1 : 0) - w.shut) * Math.min(1, .5 * Math.max(0, ImpactClock.now(partial) - w.seen)); w.seen = ImpactClock.now(partial); w.placed = true; }
        }
        double[] a = w.last; boolean flat = w.own; ox = a[0] - BenihimeArts.camX; oy = a[1] - BenihimeArts.camY; oz = a[2] - BenihimeArts.camZ; rx = a[3]; ry = a[4]; rz = a[5]; ux = a[6]; uy = a[7]; uz = a[8]; fx = a[9]; fy = a[10]; fz = a[11]; size = 1; deep = flat ? .25 : 1; away = Math.sqrt(ox * ox + oy * oy + oz * oz); return away < 64;
    }
    /** Seen through its user's eyes it is as large as the screen, whatever its shape, and a blow lands on it where it came from. */
    static double[] eye(RenderLevelStageEventView v) {
        double far = 1.3, tall = v.tall * far * .97 / 1.5, wide = Math.min(v.wide * far * .97 / REACH, tall * 1.45); return new double[]{BenihimeArts.camX + v.look.x * far, BenihimeArts.camY + v.look.y * far, BenihimeArts.camZ + v.look.z * far, -v.left.x() * wide, -v.left.y() * wide, -v.left.z() * wide, v.up.x() * tall, v.up.y() * tall, v.up.z() * tall, v.look.x, v.look.y, v.look.z};
    }
    record RenderLevelStageEventView(Vec3 look, Vector3f left, Vector3f up, double wide, double tall) { }

    private static final double[] Q = new double[3];
    /** From its own places to the world; {@code out}: blocks out of its face. */
    private static void at(Ward w, double x, double y, double out) { double d = w.own ? (depth(x) - FRONT) * deep + out * .5 : depth(x) + out; Q[0] = ox + rx * x + ux * y + fx * d; Q[1] = oy + ry * x + uy * y + fy * d; Q[2] = oz + rz * x + uz * y + fz * d; }
    private static void point(Ward w, int i, double x, double y, double out, double half) { at(w, x, y, out); set(i, Q[0], Q[1], Q[2], half); }

    /** pass 0: solid; 1: glass; 2: light. */
    static void draw(Minecraft mc, double now, float partial, int pass, double[] eye, boolean still, int sparks) {
        for (var w : WARDS.values()) {
            if (!place(mc, w, partial, eye)) continue; double age = now - w.start, over = Double.isNaN(w.end) ? -1 : now - w.end, formed = still ? smooth(age / FORM) : clamp(age / FORM); own = w.own ? 6 : 1;
            if (w.broke && over >= 0) { if (pass != 1) burst(w, over, pass == 2, still, sparks); continue; }
            double left = over < 0 ? 1 : 1 - smooth(over / FADE), there = formed * left * (1 - .75 * w.shut), worn = 1 - clamp(w.left / BenihimePolicy.SHIELD_CAPACITY); double grown = over >= 0 ? .55 + .45 * left : formed * (1.12 - .12 * formed); if (pass == 1) { plate(w, now, grown, there, worn, still); continue; }
            if (pass == 0) { side(w, now, grown, there); if (there > .3) cracks(w, now, there); }
            blows(w, now, there, still, sparks); if (!still && away < 30) mist(w, age, over, pass == 2, sparks);
        }
        own = 1;
    }
    /** Four places along each side of it. Where a blow bit off a piece it is no longer where it was. */
    private static final int ROUND = 24; private static final double[] EX = new double[ROUND + 1], EY = new double[ROUND + 1];
    private static int outline(Ward w, double now, double grown) {
        int step = away > 34 ? 4 : away > 18 ? 2 : 1, n = 0; for (int i = 0; i < ROUND; i += step) {
            int c = i / 4, d = (c + 1) % 6; double u = i % 4 / 4.0, x = CX[c] + (CX[d] - CX[c]) * u, y = CY[c] + (CY[d] - CY[c]) * u, lost = i % 4 == 0 ? 0 : .035 * hash(i, 81); if (step < 4) for (double[] t : w.touches) lost += clamp(1 - Math.hypot(x - t[0], y - t[1]) / 2.6) * Math.min(.34, .10 + .025 * t[3]) * (hash(i * 3, (int) (t[3] * 7)) < .45 ? .15 : .5 + .8 * hash(i, (int) (t[3] * 7) + 3)) * smooth((now - t[2]) / 1.5);
            double k = (1 - Math.min(.20, lost)) * grown; EX[n] = x * k; EY[n++] = y * k; } EX[n] = EX[0]; EY[n] = EY[0]; return n;
    }
    /** What gives it body: the cut of the plate all around, dark, and a line where it ends. Its user does not see this. */
    private static void side(Ward w, double now, double grown, double strong) {
        if (w.own || grown <= .02 || strong < .5) return; int n = outline(w, now, grown); double thin = .018 + away * .0016; for (int i = 0; i < n; i++) { corner(w, EX[i], EY[i], 0, RED_LOW); corner(w, EX[i + 1], EY[i + 1], 0, RED_LOW); corner(w, EX[i + 1], EY[i + 1], -THICK, RED_END); corner(w, EX[i], EY[i], -THICK, RED_END); quads++; if (away > 40) continue; double k = 1 + thin; corner(w, EX[i], EY[i], -.01, DARK); corner(w, EX[i + 1], EY[i + 1], -.01, DARK); corner(w, EX[i + 1] * k, EY[i + 1] * k, -.01, DARK); corner(w, EX[i] * k, EY[i] * k, -.01, DARK); quads++; }
    }
    private static void corner(Ward w, double x, double y, double out, int c) { at(w, x, y, out); vertex(Q[0], Q[1], Q[2], c, 255); }

    /** The plate: full crimson. From outside its user is a shadow behind it; he sees through it, darker towards its edge. */
    private static void plate(Ward w, double now, double grown, double there, double worn, boolean still) {
        if (there <= .02 || grown <= .02) return; int n = outline(w, now, grown), rows = away > 34 ? 1 : 3; double fade = Math.min(1, there * 1.4); for (int r = 0; r < rows; r++) { double a = r / (double) rows, b = (r + 1.0) / rows; int in = (int) (255 * fade * (w.own ? .15 + .17 * a * a : .88)), out = (int) (255 * fade * (w.own ? .15 + .17 * b * b : .88)); for (int i = 0; i < n; i++) { pane(w, EX[i] * a, EY[i] * a, tint(EX[i] * a, EY[i] * a, i, w.own), in); pane(w, EX[i + 1] * a, EY[i + 1] * a, tint(EX[i + 1] * a, EY[i + 1] * a, i, w.own), in); pane(w, EX[i + 1] * b, EY[i + 1] * b, tint(EX[i + 1] * b, EY[i + 1] * b, i, w.own), out); pane(w, EX[i] * b, EY[i] * b, tint(EX[i] * b, EY[i] * b, i, w.own), out); quads++; } }
    }
    /** Lit from above, the same on every side of a corner: it is one plate, and nothing meets in its middle. */
    private static int tint(double x, double y, int i, boolean own) { return own ? SenkeiSwords.mix(RED, RED_LIT, .5) : SenkeiSwords.mix(RED_LOW, RED_LIT, clamp(.52 + .26 * y + .10 * x)); }
    private static void pane(Ward w, double x, double y, int c, int alpha) { at(w, x, y, 0); vertex(Q[0], Q[1], Q[2], c, Math.min(255, alpha)); }

    /** From every place that was touched, as many and as long as what it took. */
    private static void cracks(Ward w, double now, double there) {
        if (light || away > 30) return; for (int t = 0; t < w.touches.size(); t++) { double[] touch = w.touches.get(t); double grown = smooth((now - touch[2]) / 2.5); int n = 2 + (int) Math.min(5, touch[3] / 1.7);
            for (int i = 0; i < n; i++) { double turn = (i + .7 * hash(i, t + 3)) * 2 * Math.PI / n + t, l = (.35 + .085 * touch[3]) * (.7 + .6 * hash(i, t + 9)) * grown, x = touch[0], y = touch[1]; point(w, 0, x, y, .02, .020 * own() * there); int used = 1;
                for (int j = 1; j < 5; j++) { turn += (hash(i * 5 + j, t + 11) - .5) * 1.3; double nx = x + Math.cos(turn) * l / 4, ny = y + Math.sin(turn) * l / 4; if (edge(nx, ny) > .97) break; x = nx; y = ny; point(w, used++, x, y, .02, .020 * own() * there * (1 - j / 4.4)); } if (used > 1) cord(used, away, VEIN, VEIN); } }
    }
    private static double own() { return own > 1 ? .26 : 1; }
    /** A blow bites pieces off its edge, and the plate shakes once around the place. */
    private static void blows(Ward w, double now, double there, boolean still, int sparks) {
        for (int t = 0; t < w.touches.size(); t++) { double[] touch = w.touches.get(t); double age = now - touch[2]; if (age < 0 || age > 15 || there <= .1) continue;
            if (light) { float power = BenihimeArts.flash("ward" + w.owner, Math.max(0, 1 - age / 3)); if (power > .02F) { at(w, touch[0], touch[1], .05); shine(Q[0], Q[1], Q[2], w.own ? .3 : .6, RED_LIT, .45 * power); } continue; }
            double k = age / RING; if (k < 1 && away < 30) { double r = still ? .4 : .10 + .85 * (1 - (1 - k) * (1 - k)), thin = (1 - k) * .040 * own(); int used = 0; for (int j = 0; j <= 16; j++) { double a = j * Math.PI / 8, x = touch[0] + Math.cos(a) * r, y = touch[1] + Math.sin(a) * r; if (edge(x, y) > .9) { if (used > 1) cord(used, away, RED_LOW, RED_LOW); used = 0; continue; } point(w, used++, x, y, .03, thin); } if (used > 1) cord(used, away, RED_LOW, RED_LOW); }
            double e = Math.max(.15, edge(touch[0], touch[1])), ex = touch[0] / e, ey = touch[1] / e; int n = Math.min(4, 1 + (int) (touch[3] / 3)) * sparks; for (int i = 0; i < n; i++) { double u = (hash(i, t + 41) - .5) * 1.1, x = ex * .93 - ey * u * .35, y = ey * .93 + ex * u * .35; at(w, x, y, .06); double out = .07 + .06 * hash(i, t + 42), sx = (rx * ex + ux * ey) * .06, sy = (ry * ex + uy * ey) * .06 + .07, sz = (rz * ex + uz * ey) * .06; BenihimeArts.splinter(i + t * 13, age, Q[0], Q[1], Q[2], sx + fx * out, sy, sz + fz * out, w.own ? .10 : .30, away); }
        }
    }
    /** What it is made of: drops that swirl in to its edge, and rise from it when its time is over. */
    private static void mist(Ward w, double age, double over, boolean light, int sparks) {
        boolean ending = over >= 0; if (light || !ending && age > FORM + 3) return; int n = 14 * sparks; double scale = w.own ? .22 : 1;
        for (int i = 0; i < n; i++) { double a = hash(i, 61) * 2 * Math.PI, k = ending ? (over - 5 * hash(i, 62)) / (FADE - 2) : (age - 2.5 * hash(i, 62)) / (FORM - .5); if (k <= 0 || k >= 1) continue; double e = 1 / Math.max(.6, edge(Math.cos(a), Math.sin(a))), r = ending ? e : e * (1 + 1.1 * (1 - k) * (1 - k)), turn = ending ? 0 : 1.6 * (1 - k); a += turn; double x = Math.cos(a) * r, y = Math.sin(a) * r + (ending ? .9 * k : 0);
            at(w, Math.max(-REACH * 1.6, Math.min(REACH * 1.6, x)), y, ending ? .1 * k : .5 * (1 - k) * (hash(i, 63) - .3)); double s = .085 * scale * (.6 + .8 * hash(i, 64)) * Math.min(1, k * 5) * Math.min(1, (1 - k) * 3); face(Q[0], Q[1], Q[2]); solid(Q[0], Q[1], Q[2], s * 1.35, .06, DARK, 0, 0); solid(Q[0], Q[1], Q[2], s, 0, i % 3 == 0 ? RED_LIT : RED, 0, 0); }
    }
    /** Broken: thick pieces with a pale edge, thrown from the last blow. */
    private static void burst(Ward w, double t, boolean light, boolean still, int sparks) {
        double[] last = w.touches.isEmpty() ? new double[]{0, 0} : w.touches.get(w.touches.size() - 1); if (light) { float power = BenihimeArts.flash("ward" + w.owner, Math.max(0, 1 - t / 4)); if (power > .02F) { at(w, last[0], last[1], .1); shine(Q[0], Q[1], Q[2], w.own ? .3 : 1.5, RED_LIT, .6 * power); } return; }
        int rows = sparks == 1 ? 1 : 2; for (int c = 0; c < 6; c++) for (int row = 0; row < rows; row++) for (int h = 0; h < rows; h++) {
            int i = c * 4 + row * 2 + h; double life = BREAK * (.6 + .4 * hash(i, 71)), k = t / life; if (k >= 1) continue; double r0 = rows == 1 ? .15 : row == 0 ? .10 : .56, r1 = rows == 1 ? .97 : row == 0 ? .54 : .98, u0 = h / (double) rows, u1 = (h + 1.0) / rows; double[] x = new double[4], y = new double[4]; for (int v = 0; v < 4; v++) { double r = v == 0 || v == 1 ? r0 : r1, u = v == 0 || v == 3 ? u0 : u1; x[v] = r * (CX[c] * (1 - u) + CX[(c + 1) % 6] * u); y[v] = r * (CY[c] * (1 - u) + CY[(c + 1) % 6] * u); }
            double mx = (x[0] + x[1] + x[2] + x[3]) / 4, my = (y[0] + y[1] + y[2] + y[3]) / 4, dx = mx - last[0], dy = my - last[1], d = Math.max(.2, Math.hypot(dx, dy)), run = still ? t * .25 : (1 - Math.exp(-.22 * t)) / .22, push = (.10 + .12 * hash(i, 72)) / Math.sqrt(d + .3);
            double gx = mx + dx / d * push * run, gy = my + dy / d * push * run - (w.own ? .012 : .010) * t * t, out = -(.02 + .10 * hash(i, 73)) * run * (w.own ? .2 : 1), spin = still ? 0 : (hash(i, 74) - .5) * .45 * t, tip = still ? 0 : (hash(i, 75) - .5) * .5 * t, keep = (1 - k * k) * .94;
            double[][] p = new double[4][3]; for (int v = 0; v < 4; v++) { double px = (x[v] - mx) * keep, py = (y[v] - my) * keep, qx = px * Math.cos(spin) - py * Math.sin(spin), qy = px * Math.sin(spin) + py * Math.cos(spin); double x1 = gx + qx * Math.cos(tip), lift = qx * Math.sin(tip) * (w.own ? .3 : 1); double base = w.own ? (depth(mx) - FRONT) * deep : depth(mx); base += out + lift; p[v][0] = ox + rx * x1 + ux * (gy + qy) + fx * base; p[v][1] = oy + ry * x1 + uy * (gy + qy) + fy * base; p[v][2] = oz + rz * x1 + uz * (gy + qy) + fz * base; }
            { vertex(p[0][0], p[0][1], p[0][2], RED, 255); vertex(p[1][0], p[1][1], p[1][2], RED_LIT, 255); vertex(p[2][0], p[2][1], p[2][2], RED, 255); vertex(p[3][0], p[3][1], p[3][2], RED_LOW, 255); quads++; } if (away < 26) { for (int v = 0; v <= 4; v++) set(v, p[v % 4][0], p[v % 4][1], p[v % 4][2], (w.own ? .012 : .030) * (1 - k)); cord(5, away, RED_END, RED_END); }
        }
    }
    /** For {@link BenihimeArts#rehearse}. */
    static void rehearse(double t) { var w = new Ward(-1, 0, 9); w.placed = true; w.end = 0; w.last[2] = 6; w.last[3] = w.last[7] = 1; w.last[11] = 1; w.touches.add(new double[]{.3, .2, 0, 7}); place(null, w, 0, null); if (!light) { side(w, t, 1, 1); cracks(w, t, 1); plate(w, t, 1, 1, .5, false); } blows(w, t, 1, false, 3); mist(w, t % 5, -1, light, 3); burst(w, t, light, false, 3); }
}
