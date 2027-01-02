package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.kido.SteelArts.*;
import com.bleachmod.common.visual.SteelChoreography;
import net.minecraft.client.*;
import net.minecraft.util.Mth;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.client.kido.SealedShow.*;
import static com.bleachmod.client.kido.SteelArts.out;

/**
 * How the four of the sealed Senbonzakura look, tick by tick: white steel, dry ink, and one wide shape where a blade or a body went by. No petal, no pink, no flash.
 * The flat cut follows ch. 299 and 300; the Senka ch. 55, 56 and 140 and ep. 17; the tendon ch. 300; the standing blade ch. 117 and 152 and ep. 41 and 241.
 * Whatever comes close to the eyes gets thin there: its width times the distance over {@link #ROOM}.
 */
final class SteelShow {
    private static final KidoMesh LINE = KidoMesh.of("line"), LINE_FAR = KidoMesh.of("line_far"), SLIT = KidoMesh.of("slit"), FIGURE = KidoMesh.of("figure_ink"), FIGURE_WHITE = KidoMesh.of("figure_white"), SCRATCH = KidoMesh.of("scratch"), SCRATCH_ONE = KidoMesh.of("scratch_one"), CLOUD = KidoMesh.of("cloud"), GLINT = KidoMesh.of("glint"), BLUR = KidoMesh.of("sb_blur"), BLUR_FAR = KidoMesh.of("sb_blur_far"), BRUSH = KidoMesh.of("sb_brush"), BRUSH_FAR = KidoMesh.of("sb_brush_far"), FAN = KidoMesh.of("sb_fan"), STAR = KidoMesh.of("sb_star"), CROSS = KidoMesh.of("sb_cross"); private static final KidoMesh[] GUST = KidoMesh.of("sb_gust", 2);
    private static final KidoMesh[] SPRAY = KidoMesh.of("spray", 3), LOW = KidoMesh.of("low", 2), SHARD = KidoMesh.of("shard", 3);
    private static final double NEAR = 15, MIDDLE = 22, FAR = 40, NOTHING = 64, ROOM = 2.4, REACH = 7.92, PLANE = 1.2; private static final Rail R = new Rail();
    private SteelShow() { }

    static double length(Art a) { return a.task == SteelArts.CUT ? SteelArts.CLICK + 11 : a.task == SteelArts.SENKA ? 49 : a.task == SteelArts.STILL ? (Double.isNaN(a.until) ? 60 : a.until) + 6 : Double.isNaN(a.until) ? 20 : a.until + 6; }
    private static double ph(double t, double a, double b) { return clamp((t - a) / (b - a)); }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    private static double hash(int i, double k) { double v = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453; return v - Math.floor(v); }

    private static boolean still, calm; private static int bits; private static Minecraft mc;
    static void begin(Minecraft game, float at) { mc = game; calm = VisualComfort.flash() <= 0; still = VisualComfort.reducedMotion(); var p = mc.options.particles().get(); bits = p == ParticleStatus.ALL ? 3 : p == ParticleStatus.DECREASED ? 2 : 1; pinch = along = bendX = bendY = bendZ = 0; open = false; }
    private static boolean own(Art a) { return mc.player != null && mc.player.getId() == a.owner && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson(); }
    static void draw(Art a, double t) { if (t < 0) return; if (a.task == SteelArts.CUT) cut(a, t); else if (a.task == SteelArts.SENKA) senka(a, t); else if (a.task == SteelArts.TENDON) tendon(a, t); else guard(a, t); open = false; }

    /** Steel has no light of its own, but in the dark it stays a little clearer than the place. */
    private static double lit(double x, double y, double z) { return .36 + .64 * SealedArts.light(mc, x, y + .5, z); }
    private static double thin(double x, double y, double z) { return Math.max(.08, Math.min(1, away(x, y, z) / ROOM)); }
    private static double pen(double width, double away) { return width + away * .0010; }
    private static void body(KidoMesh m, int kind, double torn, double flow, double ink, double heat, double lit) { put(m, kind, WHITE, torn, flow, 0, heat, lit, 0); if (ink > 0) put(m, INK, WHITE, torn, flow, ink, 0, lit, 0); }
    /** The next place of a rail that goes over the ground or through the air, standing: {@code sx, sz} to its side. */
    private static void node(double x, double y, double z, double tall, double wide, double sx, double sz) { double k = thin(x, y, z); R.add(x, y, z, tall * k, wide * k, k, 0, 1, 0, sx, 0, sz); }
    /** The next place of a round line that looks the same from everywhere. */
    private static void round(double x, double y, double z, double size, double dx, double dy, double dz) {
        double l = Math.sqrt(dx * dx + dz * dz), k = thin(x, y, z), sx = l < 1e-4 ? 1 : -dz / l, sz = l < 1e-4 ? 0 : dx / l, d = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz)); dx /= d; dy /= d; dz /= d; R.add(x, y, z, size * k, size * k, k, -sz * dy, sz * dx - sx * dz, sx * dy, sx, 0, sz);
    }
    private static void straight(double x0, double y0, double z0, double x1, double y1, double z1, double size, int n) { R.clear(); for (int i = 0; i < n; i++) { double s = i / (n - 1.0); round(lerp(x0, x1, s), lerp(y0, y1, s), lerp(z0, z1, s), size, x1 - x0, y1 - y0, z1 - z0); } along(R); }
    /** A splinter that was thrown: it slows down, falls, turns, and closes. */
    private static void chip(int i, double seed, double age, double life, double x, double y, double z, double vx, double vy, double vz, double long_, double thick, double fall, int kind, double lit) {
        if (age <= 0 || age >= life) return; double slow = Math.exp(-.22 * age), run = still ? age * .3 : (1 - slow) / .22, k = 1 - Math.pow(age / life, 2.5), dx = vx * slow, dy = vy * slow - 2 * fall * age, dz = vz * slow, l = Math.max(1e-4, Math.sqrt(dx * dx + dy * dy + dz * dz)); x += vx * run; y += vy * run - fall * age * age; z += vz * run; double near = thin(x, y, z);
        at(x, y, z); aim(dx / l, dy / l, dz / l, long_ * k * (.7 + 1.1 * slow), thick * k * near, seed + age * .5); body(SHARD[i % 3], kind, 0, 0, kind != SPARK && away(x, y, z) < NEAR ? .009 * near : 0, kind == SPARK ? .1 - .5 * age / life : .25, lit);
    }
    /** Pale dust that swells, drifts and comes apart. */
    private static void puff(int i, double age, double x, double y, double z, double vx, double vz, double size, double lit) {
        double life = 7 + 3 * hash(i, 21); if (age <= 0 || age >= life || bits < 2 || Double.isNaN(y)) return; double u = age / life, run = still ? 0 : (1 - Math.exp(-.35 * age)) / .35, r = size * (.55 + 1.1 * out(u * 1.4)) * (.7 + .7 * hash(i, 22)); at(x + vx * run, y + r * .38 + (still ? 0 : .14 * u), z + vz * run); face(r * 1.35, r * .85, 0); put(CLOUD, DUST, WHITE, .10 + .85 * smooth(u), i * .37 + age * .012, 0, 0, 1.28 * lit - .28, 0);
    }
    private static double near(double x, double z, boolean first) { var cam = mc.gameRenderer.getMainCamera().getPosition(); return first ? cam.x - x : cam.z - z; }
    private static double ahead(double x, double z) { double a = near(x, z, true), b = near(x, z, false); return a * a + b * b; }

    /** Whoever is cut and looks through its own eyes sees it pass right in front of them. */
    private static boolean inside(int id) { return mc.getCameraEntity() != null && mc.getCameraEntity().getId() == id && mc.options.getCameraType().isFirstPerson() || com.bleachmod.client.flow.FluxoQaBootstrap.captive() == id; }
    private static double reach(Wound w, double more) { return inside(w.body.id) ? 1.05 : w.body.wide * .5 + more; }
    /** Which way a cut on this body looks: to the eyes, fixed when it opens, so that it does not turn with the camera. */
    private static void turn(Wound w) { if (!Double.isNaN(w.nx)) return; if (inside(w.body.id)) { var look = mc.gameRenderer.getMainCamera().getLookVector(); double l = Math.max(.05, Math.sqrt(look.x * look.x + look.z * look.z)); w.nx = look.x / l; w.nz = look.z / l; return; } double x = near(w.body.x, w.body.z, true), z = near(w.body.x, w.body.z, false), l = Math.sqrt(x * x + z * z); if (l < .05) { x = 0; z = l = 1; } w.nx = x / l; w.nz = z / l; }
    /** The line a blade left on a body, before it opens: thin, white, and always there for who looks. */
    private static void mark(Wound w, double high, double tilt, double long_, double thick, double left, double lit) {
        if (left <= .02 || Double.isNaN(w.body.x)) return; var b = w.body; double x = near(b.x, b.z, true), z = near(b.x, b.z, false), l = Math.max(.05, Math.sqrt(x * x + z * z)), off = Math.min(l * .5, b.wide * .5 + .06); x /= l; z /= l; if (inside(b.id)) { turn(w); x = w.nx; z = w.nz; off = 1.05; } double px = b.x + x * off, py = b.y + high, pz = b.z + z * off, c = Math.cos(tilt), s = Math.sin(tilt), k = thin(px, py, pz); at(px, py, pz); axes(z * c * long_, s * long_, -x * c * long_, -z * s * thick * k, c * thick * k, x * s * thick * k, x * thick * k, 0, z * thick * k); body(SLIT, STEEL, 0, 0, pen(.016, away(px, py, pz)) * k * Math.min(1, left * 2), 0, Math.max(lit, .55));
    }
    /** A cut that opens late: first the line, then the air that leaves through it, more to one side than to the other. {@code side}: 1 or -1, the way the art went seen from here. */
    private static void opening(Wound w, double age, double high, double tilt, double long_, double big, int seed, double gone, double lit) {
        turn(w); var b = w.body; double away = away(b.x, b.y + high, b.z); if (age < 0 || age > 9.5 || Double.isNaN(b.x) || away > NOTHING) return; double c = Math.cos(tilt), s = Math.sin(tilt), off = reach(w, .08), px = b.x + w.nx * off, py = b.y + high, pz = b.z + w.nz * off, ax = w.nz * c, ay = s, az = -w.nx * c, ux = -w.nz * s, uy = c, uz = w.nx * s, k = thin(px, py, pz); lit = Math.max(lit, .55);
        if (inside(b.id)) { long_ *= .62; big *= .50; } // in his own eyes it stays small
        double open_ = out((age + .25) / 1.0), shut = 1 - smooth((age - .8) / 2.6), left = Math.max(gone, smooth((age - 5) / 3) * 1.02), thick = (.095 * big * shut + .016) * open_ * k; at(px, py, pz); axes(ax * long_ * open_, ay * long_ * open_, az * long_ * open_, ux * thick, uy * thick, uz * thick, w.nx * thick, 0, w.nz * thick); body(SLIT, STEEL, left, 0, pen(.020, away) * k * (.4 + .6 * shut), 0, lit);
        double go = out((age + .2) / 1.7), torn = Math.max(gone, smooth((age - 1.1) / 4.6) * 1.02), out_ = big * go * (1 + (still ? 0 : .05 * age)), drift = still ? 0 : .10 * big * out(age / 5); if (torn < 1 && away < FAR) { at(px + ux * drift, py + uy * drift, pz + uz * drift); axes(ax * out_, ay * out_, az * out_, ux * out_, uy * out_, uz * out_, w.nx * out_, 0, w.nz * out_); body(SPRAY[seed % 3], STEEL, torn, age * .02, away > MIDDLE ? 0 : pen(.017, away) * k, 0, lit); }
        if (away < MIDDLE) for (int i = 0; i < 4 * bits; i++) { double u = (hash(i, seed) - .5) * .8, v = .16 + .20 * hash(i, seed + 1), side = i % 4 == 3 ? -.6 : 1, d = (hash(i, seed + 2) - .4) * .22; chip(i, i + seed, age - .15 * (i % 4), 5 + 4 * hash(i, 8), px + ax * u * long_, py + ay * u * long_, pz + az * u * long_, ux * v * side + ax * u * .3 + w.nx * d, uy * v * side + .03, uz * v * side + az * u * .3 + w.nz * d, .16 + .22 * hash(i, 5), .055, .012, i % 3 == 2 ? PEN : STEEL, lit); }
    }

    // ---- 1. the flat cut ----
    /** A pale fan that hangs from the blade and ends with it; far away only the thin line of where it cut. Nobody opens before the guard meets the scabbard. */
    private static void cut(Art a, double t) {
        double x = a.x, y = a.y + PLANE, z = a.z, away = Math.max(0, away(x, y, z) - 2); if (away > NOTHING || t < 7.4) return; double yaw = Math.toRadians(a.yaw), fx = -Math.sin(yaw), fz = Math.cos(yaw), lx = fz, lz = -fx, lit = lit(x, a.y, z), gone = a.gone(t), head = -70 + 140 * ph(t, 8, 14); boolean far = away > MIDDLE;
        fan(a, t, 7.4, 15, lit, gone); if (t < 8) return;
        double whole = (1 - ph(t, SteelArts.CLICK - .4, SteelArts.CLICK + 2.4)) * (1 - gone); if (whole > 0 && head > -66) { int n = far ? 18 : 40; R.clear(); for (int i = 0; i < n; i++) { double u = i / (n - 1.0), q = Math.toRadians(lerp(-70, head, u)), c = Math.cos(q), s = Math.sin(q), px = x + (fx * c + lx * s) * REACH, pz = z + (fz * c + lz * s) * REACH, hot = t < 15 ? Math.pow(u, 6) * (1 - ph(t, 13, 15)) : 0; round(px, y, pz, (.022 + .030 * hot) * whole, lx * c - fx * s, 0, lz * c - fz * s); } along(R); body(far ? LINE_FAR : LINE, STEEL, .75 * (1 - whole), 0, pen(.011, away) * Math.min(1, whole * 1.5), 0, lit); }
        for (var w : a.wounds) { var b = w.body; double age = t - w.t, open = t - SteelArts.CLICK, high = Mth.clamp(y - b.y, b.tall * .35, b.tall * .85), light = lit(b.x, b.y, b.z), long_ = b.wide * 1.35 + .30; if (age < 0 || Double.isNaN(b.x)) continue;
            mark(w, high, .06, long_ * out((age + .4) / 1.1), .014 + .020 * Math.exp(-age / 1.2), (open < 0 ? 1 : 1 - smooth(open / 2.5)) * (1 - gone), light); if (open < 0 || !Double.isNaN(a.end)) continue;
            opening(w, open, high, .06, long_ * 1.15, .74 * Mth.clamp(b.tall / 1.8, .7, 2.2), 2, gone, light); jet(w, open, high, light); }
    }
    /** What leaves the cut at last: one thin dark stroke that goes straight up, and two drops of the brush (ep. 198, 57.4 s). Ink, never blood. */
    private static void jet(Wound w, double age, double high, double lit) {
        if (age <= 0 || age > 9) return; turn(w); var b = w.body; double big = Mth.clamp(b.tall / 1.8, .7, 2.2) * (inside(b.id) ? .5 : 1), off = reach(w, .02), px = b.x + w.nx * off + w.nz * b.wide * .08, pz = b.z + w.nz * off - w.nx * b.wide * .08, py = b.y + high, away = away(px, py, pz), up = 1.45 * big * out(age / 2.2), foot = .55 * big * smooth((age - 3) / 5), torn = smooth((age - 3.2) / 5.2) * .92; if (away > FAR) return; boolean far = away > MIDDLE;
        R.clear(); for (int i = 0; i < 9; i++) { double u = i / 8.0, h = lerp(foot, up, u), k = thin(px, py + h, pz); R.add(px + w.nz * .05 * big * Math.sin(u * 4), py + h, pz - w.nx * .05 * big * Math.sin(u * 4), .056 * big * k, .056 * big * k, k, w.nz, 0, -w.nx, w.nx, 0, w.nz); } along(R); put(far ? BRUSH_FAR : BRUSH, PEN, KidoMaterial.BRUSH, torn, 0, 0, 0, lit, 0); if (lit < .7) put(far ? BRUSH_FAR : BRUSH, INK, FLOOR, torn, 0, pen(.012, away), 0, lit, 0); // and a pale border at night
        if (!far) for (int i = 0; i < 2; i++) chip(i + 1, i + 3, age - .5 - .5 * i, 7, px, py + up * .7, pz, (i == 0 ? .05 : -.04) * w.nz, .13 + .05 * i, (i == 0 ? -.05 : .04) * w.nx, .13 * big, .05 * big, .016, PEN, lit);
    }
    /** Where the guard and the point of this blade were at a time of the last frames, drawn through them as one curve; false when they are not known. */
    private static boolean was(Art a, double time, double[] out) {
        int n = Math.min(a.tipCount, a.tips.length); for (int i = 0; i + 1 < n; i++) { double[] p = a.tips[(a.tip - i + 40) % 20], q = a.tips[(a.tip - i - 1 + 40) % 20]; if (q[0] > time || p[0] <= q[0]) continue; double[] before = i + 2 < n ? a.tips[(a.tip - i - 2 + 40) % 20] : q, after = i > 0 ? a.tips[(a.tip - i + 1 + 40) % 20] : p; double u = clamp((time - q[0]) / (p[0] - q[0])), u2 = u * u, u3 = u2 * u; for (int k = 0; k < 6; k++) out[k] = .5 * (2 * q[k + 1] + (p[k + 1] - before[k + 1]) * u + (2 * before[k + 1] - 5 * q[k + 1] + 4 * p[k + 1] - after[k + 1]) * u2 + (3 * q[k + 1] - before[k + 1] - 3 * p[k + 1] + after[k + 1]) * u3); return true; } return false;
    }
    private static final double[] WAS = new double[6];
    /** One soft pale fan from the guard to the point, whole at the steel and nothing where it was three ticks ago. */
    private static void fan(Art a, double t, double from, double to, double lit, double gone) {
        if (t < from || t > to || a.tipCount < 3 || gone >= 1) return; double back = Math.max(from - .6, t - (still ? 1.6 : 2.6)), turned = 0, ox = 0, oy = 0, oz = 0; int n = 14; R.clear();
        for (int i = 0; i < n; i++) { double at = lerp(back, a.tips[a.tip][0], i / (n - 1.0)); if (!was(a, at, WAS)) continue; double bx = WAS[0] - WAS[3], by = WAS[1] - WAS[4], bz = WAS[2] - WAS[5], l = Math.sqrt(bx * bx + by * by + bz * bz); if (l < .2) continue; bx /= l; by /= l; bz /= l; if (R.n > 0) turned += Math.acos(Mth.clamp(bx * ox + by * oy + bz * oz, -1, 1)); ox = bx; oy = by; oz = bz; R.add(WAS[3], WAS[4], WAS[5], l * 1.02, 1, 1, bx, by, bz, 0, 0, 0); }
        if (R.n < 4 || turned < .30) return; double k = Math.min(1, turned / 1.1) * (1 - ph(t, to - 1.6, to)) * (1 - gone); if (k <= .02) return; for (int i = 0; i < R.n; i++) { int p = Math.max(0, i - 1), q = Math.min(R.n - 1, i + 1); double sx = R.at[q][0] - R.at[p][0], sy = R.at[q][1] - R.at[p][1], sz = R.at[q][2] - R.at[p][2], ux = R.up[i][0], uy = R.up[i][1], uz = R.up[i][2], nx = sy * uz - sz * uy, ny = sz * ux - sx * uz, nz = sx * uy - sy * ux, l = Math.max(1e-6, Math.sqrt(nx * nx + ny * ny + nz * nz)); R.side[i][0] = (float) (nx / l); R.side[i][1] = (float) (ny / l); R.side[i][2] = (float) (nz / l); }
        along(R); for (int i = 0; i < (plain() ? 3 : 2); i++) put(FAN, DUST, FROST, .62 - (own(a) && a.task == SteelArts.TENDON ? .30 : .62) * k, t * .02 + i * .37, 0, 0, lit, 0);
    }

    // ---- 2. Senka ----
    /** He is already behind them: one wide smear says where he went through, a white line says whom he cut, and only later both cuts open, the last one inside a ring of black brush. */
    private static void senka(Art a, double t) {
        double gone = a.gone(t), lit = lit(a.from.x, a.from.y, a.from.z); if (Double.isNaN(a.step)) { double glint = ph(t, 9.6, 11) * (1 - ph(t, 11.4, 12.6)); if (glint > 0 && gone <= 0 && a.bladeSeen && away(a.blade[0], a.blade[1], a.blade[2]) < FAR) { at(a.blade[0], a.blade[1], a.blade[2]); nearer(.05); double s = (own(a) ? .10 : .22) * glint; face(s, s * 1.6, .3); put(GLINT, STEEL, WHITE, 0, 0, 0, .3, 1, 0); } return; }
        double s = t - a.step, fx = a.from.x, fy = a.from.y, fz = a.from.z, dx = a.to.x - fx, dy = a.to.y - fy, dz = a.to.z - fz, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz)); dx /= l; dz /= l; boolean own = own(a) && a.went; double away = Math.min(away(fx, fy + 1, fz), Math.min(away(a.to.x, a.to.y + 1, a.to.z), away((fx + a.to.x) / 2, fy + 1, (fz + a.to.z) / 2)));
        if (away < NOTHING) {
            trail(fx, fy, fz, dx, dy, dz, own ? l - 1.3 : l - .1, l, s, gone, away, lit, 1);
            if (away < FAR && gone < 1) for (int i = 0, n = away > MIDDLE || still ? 3 : 8; i < n; i++) { double side = (hash(i, 1) - .5) * .9; puff(i, s + .3, fx - dz * side + dx * .3 * hash(i, 2), fy + .02, fz + dx * side + dz * .3 * hash(i, 2), dx * .08, dz * .08, .27, lit); if (!own) puff(i + 20, s - .1, a.to.x - dz * side, a.to.y + .02, a.to.z + dx * side, dx * .06, dz * .06, .27, lit); }
            if (!a.went) { double here = ph(s, .1, 1.3), back = 24.4, left = Math.max(gone, Math.max(1 - here, smooth((s - back) / 1.6))); if (left < 1) { at(a.to.x, a.to.y, a.to.z); axes(dx, 0, dz, 0, 1, 0, -dz, 0, dx); double near = thin(a.to.x, a.to.y + 1, a.to.z); if (near > .5) put(FIGURE, PEN, WHITE, left, 0, 0, 0, lit, 0); if (away < MIDDLE && near > .5) body(FIGURE_WHITE, STEEL, left, 0, .006 * near, 0, lit); } // only his image went, and it comes back
                if (s > back && l > 1) trail(a.to.x, a.to.y, a.to.z, -dx, -dy, -dz, l - (own(a) ? 1.6 : .4), l, s - back, gone, away, lit, 5); }
        }
        for (var w : a.wounds) { double age = t - w.t, tall = w.body.tall, big = Mth.clamp(tall / 1.8, .7, 2.4), light = lit(w.body.x, w.body.y, w.body.z), far = away(w.body.x, w.body.y + 1, w.body.z); if (Double.isNaN(w.body.x) || far > NOTHING) continue; double side = side(w, dx, dz);
            if (w.blow == 0) { boolean opens = false; double cut = 99; for (var o : a.wounds) if (o.body == w.body && o.blow > 0) cut = Math.min(cut, t - o.t); double left = cut < 99 ? 1 - smooth(cut / 2.5) : 1 - smooth((age - 12.5) / 2.5), beat = still ? 0 : .010 * Math.exp(-age / 2.5); mark(w, tall * .655, .10 * side, (w.body.wide * 1.25 + .30) * out((age + .5) / 1.2), .026 + .005 * Math.sin(age * .55) * (still ? 0 : 1) + beat * 3, left * (1 - gone), light); }
            else { double high = tall * (w.blow == 1 ? .53 : .70), tilt = (w.blow == 1 ? -.62 : .72) * side, long_ = (w.blow == 1 ? 1.2 : 1.7) * big; opening(w, age, high, tilt, long_, (w.blow == 1 ? .80 : 1.08) * big, w.blow == 1 ? 0 : 1, gone, light); if (w.blow == 2) ring(w, age, tall * .60, big, side, gone, light); if (w.blow == 1 && age > 5) mark(w, high, tilt, long_ * .8, .012, (1 - smooth((age - 14) / 4)) * (1 - gone), light); } }
    }
    /** 1 when the right of who looks is the right of who went through, -1 from the other side: the cut stays the same on the body. */
    private static double side(Wound w, double dx, double dz) { turn(w); return w.nz * -dz + -w.nx * dx >= 0 ? 1 : -1; }
    /** The cut of ep. 17, 331.4 s: a ring of black brush around the body, thrown in three strokes, that widens, dries and breaks. */
    private static void ring(Wound w, double age, double high, double big, double side, double gone, double lit) {
        if (age < 0 || age > 12) return; var b = w.body; boolean in = inside(b.id); double y = b.y + high, away = away(b.x, y, b.z), size = in ? 1.5 : (b.wide * .5 + .56 * big) * (1 + .30 * out(age / 7)), torn = Math.max(gone, smooth((age - 2.6) / 8) * .98); if (away > NOTHING || torn >= 1) return; turn(w); boolean far = away > MIDDLE;
        double tilt = .34 * side, c = Math.cos(tilt), s = Math.sin(tilt), ax = w.nz * c, ay = s, az = -w.nx * c, bx = w.nx * .84 - w.nz * s * .54, by = .54 * c, bz = w.nz * .84 + w.nx * s * .54, turned = still ? 0 : .035 * age * side, fat = .150 * big * (in ? .5 : 1);
        double[][] arcs = {{2.60, 2.50, 1}, {5.25, 1.80, .86}, {.95, 1.35, .70}}; for (int k = 0; k < 3; k++) { double go = out((age + .5 - .35 * k) / 1.7); if (go <= .05) continue; R.clear(); int n = far ? 9 : 16; for (int i = 0; i < n; i++) { double q = arcs[k][0] + turned + arcs[k][1] * go * i / (n - 1.0), cq = Math.cos(q) * size, sq = Math.sin(q) * size, px = b.x + ax * cq + bx * sq, py = y + ay * cq + by * sq, pz = b.z + az * cq + bz * sq, ux = (ax * cq + bx * sq) / size, uy = (ay * cq + by * sq) / size, uz = (az * cq + bz * sq) / size, near = thin(px, py, pz), l = Math.max(.01, Math.sqrt(ux * ux + uz * uz)); R.add(px, py, pz, fat * arcs[k][2] * near, fat * arcs[k][2] * .55 * near, near, 0, 1, 0, ux / l, 0, uz / l); } along(R); put(far ? BRUSH_FAR : BRUSH, PEN, KidoMaterial.BRUSH, Math.min(1, torn + .05 * k), k * .7, 0, 0, lit, 0); if (lit < .7) put(far ? BRUSH_FAR : BRUSH, INK, FLOOR, Math.min(1, torn + .05 * k), k * .7, pen(.016, away) * (in ? .5 : 1), 0, lit, 0); } // black ink on a black night: a pale border keeps it a ring
    }
    /** His body as one wide smear along the way, whole at the head and thinner behind; the tail runs after the head, and it is gone. */
    private static void trail(double x, double y, double z, double dx, double dy, double dz, double to, double whole, double s, double gone, double away, double lit, int seed) {
        double go = ph(s, -1.2, .7), torn = Math.max(gone, smooth((s - 1.4) / 6) * 1.05); if (torn >= 1 || to < .4) return; double end = to * out(go * .8 + .2), start = lerp(.1, end * .80, Math.pow(ph(s, .8, 7), 1.5)), cx = near(x, z, true), cz = near(x, z, false), eye = cx * dx + cz * dz, aside = Math.abs(cz * dx - cx * dz); boolean within = aside < 1.1 && eye > start - 1.6 && eye < end + 1.6 && away(x + dx * eye, y + dy * eye / whole + 1, z + dz * eye) < 2.4; // it opens around whoever looks from inside it
        if (within) { smear(x, y, z, dx, dy, dz, start, eye - 1.7, whole, torn, away, lit, seed); smear(x, y, z, dx, dy, dz, eye + 1.7, end, whole, torn, away, lit, seed); } else smear(x, y, z, dx, dy, dz, start, end, whole, torn, away, lit, seed);
    }
    private static void smear(double x, double y, double z, double dx, double dy, double dz, double from, double to, double whole, double torn, double away, double lit, int seed) {
        if (to - from < .5) return; boolean far = away > MIDDLE || still; double flow = still ? 0 : seed + torn * .25; rail(x, y + .94, z, dx, dy, dz, from, to, whole, .96, .30); dark = true; put(far ? BLUR_FAR : BLUR, DUST, WHITE, torn * .95, flow, 0, .1, .085 + .05 * lit, 0); dark = false; // the black of his clothes
        rail(x, y + 1.42, z, dx, dy, dz, lerp(from, to, .30), to - .04, whole, .17, .32); put(far ? BLUR_FAR : BLUR, DUST, FROST, .12 + torn, flow + .5, 0, 0, lit, 0); // the white of his scarf
    }
    private static void rail(double x, double y, double z, double dx, double dy, double dz, double from, double to, double whole, double tall, double wide) { R.clear(); for (int i = 0; i < 9; i++) { double at = lerp(from, to, i / 8.0); R.add(x + dx * at, y + dy * at / whole, z + dz * at, tall, wide, 1, 0, 1, 0, -dz, 0, dx); } along(R); }

    // ---- 3. the tendon cut ----
    /** A light runs along the blade and he is gone: something dark and low goes from one to the next close to the ground, and each ankle it goes by opens, one after the other. With the last one he is back where he stood, the blade high. Nothing is thrown: what cuts them is him. */
    private static void tendon(Art a, double t) {
        double cx = a.to.x, cy = a.to.y, cz = a.to.z, gone = a.gone(t), away = Math.min(away(cx, cy, cz), away(a.x, a.y, a.z)), lit = lit(cx, cy, cz); if (away > NOTHING + 8) return; boolean far = away > MIDDLE; glint(a, t, gone); if (!still) run(a, t, lit, gone, far); else fan(a, t, 6.4, 13.2, lit, gone);
        for (var p : a.passes) { double age = t - p.t; var b = p.body; if (age < 0 || age > 8 || Double.isNaN(b.x)) continue; double low = Math.min(.24, b.tall * .13); if (p.cut == null) p.cut = new Wound(b, 0, p.t); low(p.cut, age, low, .14 * p.side, (b.wide + .30) * 1.95, 1.3, gone, lit(b.x, b.y, b.z), away(b.x, b.y, b.z)); if (Double.isNaN(b.held)) mark(p.cut, low, .10 * p.side, (b.wide + .30) * .95, .013, 1 - gone, lit(b.x, b.y, b.z)); }
        if (Double.isNaN(a.until)) return; double spent = ph(t, SteelArts.CLOSE, a.until); // how long it still holds
        for (var b : a.bodies.values()) { if (Double.isNaN(b.x) || Double.isNaN(b.held)) continue; double light = lit(b.x, b.y, b.z), apart = away(b.x, b.y, b.z), low = Math.min(.24, b.tall * .13), left = 1 - Math.max(gone, smooth((t - (Double.isNaN(b.free) ? a.until : b.free)) / 4)); if (apart > NOTHING) continue; Wound now = null; for (var w : a.wounds) if (w.body == b && (now == null || w.t > now.t)) now = w;
            if (now == null) continue; double age = t - now.t, wide = b.wide + .30, tilt = (b.id % 2 == 0 ? .10 : -.10) * (now.blow % 2 == 0 ? 1 : -1); mark(now, low, tilt, wide * .95, .013, left, light); if (apart < MIDDLE && left > 0) { // under the feet, a scratch as long as what is left of the hold
                turn(now); double half = (b.wide * .9 + .45) * (1 - .86 * spent), sx = now.nz, sz = -now.nx, ox = b.x + now.nx * (b.wide * .5 + .10), oz = b.z + now.nz * (b.wide * .5 + .10); open = true; for (int ink = 0; ink < 2; ink++) { R.clear(); for (int i = 0; i < 6; i++) { double u = (i / 2.5 - 1) * half, px = ox + sx * u + now.nx * .10 * u * tilt * 6, pz = oz + sz * u + now.nz * .10 * u * tilt * 6; R.add(px, b.y + .012 + .008 * ink, pz, 1, ink == 0 ? .040 : .018, 1, 0, 1, 0, now.nx, 0, now.nz); } along(R); put(SCRATCH_ONE, ink == 0 ? PEN : STEEL, WHITE, 1 - left, 0, 0, 0, light, 0); } open = false; }
            if (age > 8 || now.blow == 0 && a.passes.stream().anyMatch(p -> p.body == b)) continue; // he was seen cutting this one
            low(now, age, low, tilt, wide * (now.blow == 0 ? 1.95 : 1.65), now.blow == 0 ? 1.3 : 1.1, Math.max(gone, 1 - left), light, apart); }
    }
    private static final double[] SPOT = new double[3], NEXT = new double[3];
    /** Where he is at this moment of the run: he leaves a foot on one side and comes to the next from the other, so the way bends at each of them. */
    static void spot(Art a, double t, double[] out) {
        int n = a.passes.size(); double from = SteelChoreography.GONE, x0 = a.x, y0 = a.y, z0 = a.z, px = a.x, pz = a.z; if (n == 0) { double wx = a.to.x - a.x, wz = a.to.z - a.z, u = ph(t, from, SteelChoreography.BACK), go = Math.sin(Math.PI * u), side = Math.sin(2 * Math.PI * u) * 2.2, l = Math.max(.1, Math.hypot(wx, wz)), k = (l + 2.5) / l * go; out[0] = a.x + wx * k - wz / l * side; out[1] = lerp(a.y, a.to.y, go); out[2] = a.z + wz * k + wx / l * side; return; } // with nobody there he crosses the place and comes back
        for (int i = 0; i <= n; i++) { boolean last = i == n; var p = last ? null : a.passes.get(i); double to = last ? SteelChoreography.BACK : p.t, x1 = last ? a.x : p.body.x, y1 = last ? a.y : p.body.y, z1 = last ? a.z : p.body.z, wx = x1 - px, wz = z1 - pz, l = Math.hypot(wx, wz); if (!last) { double reach = p.body.wide * .5 + .50; if (l < .3) { wx = a.fx; wz = a.fz; l = 1; } x1 += -wz / l * reach * p.side + wx / l * .15; z1 += wx / l * reach * p.side + wz / l * .15; }
            if (t <= to || last) { double u = ph(t, from, to), v = u * u * (3 - 2 * u) * .45 + u * .55, bow = Math.sin(Math.PI * u) * (last ? .2 : .55) * (i % 2 == 0 ? 1 : -1), dx = x1 - x0, dz = z1 - z0, d = Math.max(.1, Math.hypot(dx, dz)); out[0] = lerp(x0, x1, v) - dz / d * bow; out[1] = lerp(y0, y1, v); out[2] = lerp(z0, z1, v) + dx / d * bow; return; }
            from = to; x0 = x1; y0 = y1; z0 = z1; px = p.body.x; pz = p.body.z; }
    }
    /** Where his image stands the smear is only a thread, so that the body is read and not the stain. */
    private static double body(Art a, double at) { double near = 9; for (var p : a.passes) near = Math.min(near, Math.abs(at - p.t)); return .18 + .82 * smooth((near - .12) / .55); }
    /** Low as somebody who runs bent, black, with the pale streak of his scarf, and longest where he is fastest. */
    private static void run(Art a, double t, double lit, double gone, boolean far) {
        double leave = SteelChoreography.GONE, back = SteelChoreography.BACK; if (t < leave || t > back + 2.6 || gone >= 1) return; double head = Math.min(t, back), home = ph(t, SteelChoreography.LAST - .1, SteelChoreography.LAST + .2), tail = Math.max(leave, Math.max(t - 2.3, lerp(leave, SteelChoreography.LAST - .15, home))); if (head - tail < .15) return; int n = far ? 10 : 20; double fade = Math.max(gone, .9 * ph(t, back, back + 2.6));
        for (int k = 0; k < 2; k++) { R.clear(); double since = k == 0 ? tail : lerp(tail, head, .35), high = k == 0 ? .50 : .80, tall = (k == 0 ? .52 : .060) * (1 - .25 * home); for (int i = 0; i < n; i++) { double at = lerp(since, head, i / (n - 1.0)); spot(a, at, SPOT); spot(a, Math.min(back, at + .12), NEXT); double dx = NEXT[0] - SPOT[0], dz = NEXT[2] - SPOT[2], l = Math.hypot(dx, dz); if (l < 1e-4) { dx = a.fx; dz = a.fz; l = 1; } double near = Math.max(own(a) ? .04 : .35, own(a) ? ph(away(SPOT[0], SPOT[1] + .5, SPOT[2]), 1.9, 3.4) : thin(SPOT[0], SPOT[1] + .5, SPOT[2])), rise = .30 * ph(at, back - .35, back), slim = (.20 + .80 * ph(n - 1 - i, 0, n * .22)) * (.12 + .88 * ph(i, 0, n * .22)) * body(a, at); R.add(SPOT[0], SPOT[1] + high + rise, SPOT[2], (tall + rise * (k == 0 ? 1 : .1)) * near * slim, .26 * near * slim, near, 0, 1, 0, -dz / l, 0, dx / l); } along(R);
            if (k == 0) { dark = true; put(far ? BLUR_FAR : BLUR, DUST, WHITE, fade, t * .03, 0, .25, .085 + .05 * lit, 0); dark = false; } else put(far ? BLUR_FAR : BLUR, DUST, FROST, .26 + .18 * home + fade, t * .03 + .5, 0, 0, lit, 0); }
        if (!far) { for (int i = 0; i < 3; i++) { double s = (i - 1) * .5; puff(i, t - leave, a.x + a.fz * s * .4, a.y + .02, a.z - a.fx * s * .4, -a.fx * .05 + a.fz * s * .05, -a.fz * .05 - a.fx * s * .05, .26, lit); puff(i + 30, t - back + .3, a.x + a.fz * s * .5, a.y + .02, a.z - a.fx * s * .5, a.fz * s * .09, -a.fx * s * .09, .24, lit); } for (int i = 0; i < a.passes.size(); i++) { var p = a.passes.get(i); puff(i + 10, t - p.t, p.body.x, p.body.y + .02, p.body.z, .05 * p.side, -.04, .22, lit); } }
    }
    /** Before it falls, a light in the shape of a cross runs along the blade from the guard to the point (ep. 197, 206.2 s). */
    private static void glint(Art a, double t, double gone) {
        double k = ph(t, 1.8, 6.2), shine = Math.sin(Math.PI * Math.min(1, k * 1.02)) * (1 - gone); if (shine <= .02 || !a.bladeSeen) return; double u = .10 + .88 * k * k * (3 - 2 * k), x = lerp(a.blade[3], a.blade[0], u), y = lerp(a.blade[4], a.blade[1], u), z = lerp(a.blade[5], a.blade[2], u), away = away(x, y, z); if (away > FAR) return; double size = (own(a) ? .27 : .40 + away * .008) * (.35 + .65 * shine) * (calm ? .55 : 1);
        at(x, y, z); nearer(.05); face(size, size, .22); put(CROSS, STEEL, WHITE, 0, 0, 0, .55, 1, 0); if (!calm) { nearer(.05); face(size * .42, size * .42, .22 + .785); put(CROSS, STEEL, WHITE, 0, 0, 0, .55, 1, 0); }
    }
    private static void low(Wound w, double age, double high, double tilt, double long_, double big, double gone, double lit, double away) {
        turn(w); var b = w.body; double off = reach(w, .03), px = b.x + w.nx * off, py = b.y + high, pz = b.z + w.nz * off, c = Math.cos(tilt), s = Math.sin(tilt), k = thin(px, py, pz), open_ = out((age + .5) / 1.0), shut = 1 - smooth((age - 1) / 3.5), thick = (.080 * big * shut + .014) * open_ * k, scale = big * Mth.clamp(b.wide / .6, .8, 2.2); lit = Math.max(lit, .55); at(px, py, pz);
        axes(w.nz * c * long_ * open_, s * long_ * open_, -w.nx * c * long_ * open_, -w.nz * s * thick, c * thick, w.nx * s * thick, w.nx * thick, 0, w.nz * thick); body(SLIT, STEEL, Math.max(gone, smooth((age - 4) / 3) * 1.02), 0, pen(.018, away) * k, 0, lit); double go = scale * out((age + .3) / 1.6), torn = Math.max(gone, smooth((age - .9) / 4) * 1.02); if (torn < 1 && away < FAR) { at(px, py, pz); axes(w.nz * go, s * go, -w.nx * go, 0, go, 0, w.nx * go, 0, w.nz * go); body(LOW[(b.id + w.blow & 1)], STEEL, torn, 0, away > MIDDLE ? 0 : pen(.013, away) * k, 0, lit); }
        if (away < MIDDLE) for (int i = 0; i < 2 * bits; i++) { double side = i % 2 == 0 ? 1 : -1, v = .14 + .16 * hash(i, w.blow); chip(i, i, age - .1 * i, 5 + 3 * hash(i, 8), px + w.nz * side * .15, py, pz - w.nx * side * .15, w.nz * side * v + w.nx * .05, .06 + .05 * hash(i, 4), -w.nx * side * v + w.nz * .05, .14 + .14 * hash(i, 5), .05, .014, STEEL, lit); } if (!still) puff(b.id & 7, age, b.x + w.nx * .3, b.y + .02, b.z + w.nz * .3, 0, 0, .22, lit);
    }

    // ---- 4. the standing blade ----
    /** Steel at rest in clean air: only its edge shows, and a scratch on the ground says how far it guards. Whoever strikes it finds the air that bursts and the only colour of the four. */
    private static void guard(Art a, double t) {
        double until = Double.isNaN(a.until) ? 60 : a.until, end = Math.max(a.gone(t), smooth((t - until + 3) / 5)), k = out(ph(t, 1.2, 5)), x = a.x, y = a.y, z = a.z, away = away(x, y + 1, z), lit = lit(x, y, z), hit = 0; if (away > NOTHING || end >= 1) return; for (var h : a.touches) if (t >= h.t) hit = Math.max(hit, Math.exp(-(t - h.t) / 3)); boolean own = own(a), far = away > MIDDLE; double fx = a.fx, fz = a.fz, vis = k * (1 - end);
        if (a.bladeSeen && !own) { double[] b = a.blade; double dx = b[0] - b[3], dy = b[1] - b[4], dz = b[2] - b[5], more = .22 * k, w = .010 + .012 * hit + (far ? .016 : 0); var cam = mc.gameRenderer.getMainCamera().getPosition(); // in first person his own hand is drawn over the world, and the steel would hide it
            straight(b[3] + dx * .04, b[4] + dy * .04, b[5] + dz * .04, b[0] + dx * more, b[1] + dy * more, b[2] + dz * more, w * vis, 8); for (int i = 0; i < R.n; i++) { double[] p = R.at[i]; p[0] += (cam.x - p[0]) * .03; p[1] += (cam.y - p[1]) * .03; p[2] += (cam.z - p[2]) * .03; } along(R); body(LINE_FAR, STEEL, 0, 0, far ? 0 : pen(.004, away) * vis, 0, Math.max(lit, .62)); }
        if (!far && a.ground) { open = true; for (int side = -1; side <= 1; side += 2) { arc(x, y, z, fx, fz, side, 7, 7 + 53 * k, .036, .012); put(SCRATCH, PEN, WHITE, Math.max(end, .12), 0, 0, 0, lit, 0); arc(x, y, z, fx, fz, side, 7, 7 + 53 * k, .017, .020); put(SCRATCH, STEEL, WHITE, Math.max(end, .12), 0, 0, 0, lit, 0);
            double q = Math.toRadians(60) * side, c = Math.cos(q), s = Math.sin(q), ex = fx * c + fz * s, ez = fz * c - fx * s; if (k > .9) for (int ink = 0; ink < 2; ink++) { R.clear(); for (int i = 0; i < 4; i++) { double r = lerp(1.05, 1.62, i / 3.0); R.add(x + ex * r, y + .012 + .008 * ink, z + ez * r, 1, ink == 0 ? .030 : .014, 1, 0, 1, 0, -ez, 0, ex); } along(R); put(SCRATCH, ink == 0 ? PEN : STEEL, WHITE, Math.max(end, .12), 2, 0, 0, lit, 0); } } open = false; }
        for (var h : a.touches) if (t >= h.t && t - h.t < 7 && away < FAR) touch(a, h, t - h.t, lit, own, far);
    }
    private static void arc(double x, double y, double z, double fx, double fz, int side, double from, double to, double wide, double up) { R.clear(); for (int i = 0; i < 16; i++) { double q = Math.toRadians(lerp(from, to, i / 15.0)) * side, c = Math.cos(q), s = Math.sin(q), dx = fx * c + fz * s, dz = fz * c - fx * s; R.add(x + dx * 1.62, y + up, z + dz * 1.62, 1, wide, 1, 0, 1, 0, dx, 0, dz); } along(R); }
    /** The blow meets the edge: a spark of four thick points, and the air bursts there in broad white wedges that turn once. Whoever holds the blade does not move. */
    private static void touch(Art a, Touch h, double age, double lit, boolean own, boolean far) {
        double dx = h.from.x - a.x, dz = h.from.z - a.z, l = Math.sqrt(dx * dx + dz * dz); if (l < .2) { dx = a.fx; dz = a.fz; l = 1; } dx /= l; dz /= l; if (Double.isNaN(h.x)) { boolean seen = a.bladeSeen; h.x = seen ? lerp(a.blade[3], a.blade[0], .42) : a.x + dx * .86; h.y = seen ? lerp(a.blade[4], a.blade[1], .42) : a.y + 1.32; h.z = seen ? lerp(a.blade[5], a.blade[2], .42) : a.z + dz * .86; }
        double front = Math.max(.35, (h.x - a.x) * dx + (h.z - a.z) * dz), px = lerp(h.x, a.x + dx * front, .25) + dx * .05, pz = lerp(h.z, a.z + dz * front, .25) + dz * .05, near = own ? .50 : 1, slim = own ? .36 : 1; lit = Math.max(lit, .55);
        if (age < 7) for (int k = 0; k < (far ? 1 : 2); k++) { double go = out((age + .6 - .5 * k) / 3.2), torn = smooth((age - .8 - .4 * k) / 5.6); if (go <= 0 || torn >= 1) continue; double size = (k == 0 ? 1.70 : 1.05) * go * (own ? .45 : 1); // behind the steel, never over whom he looks at
            at(px, h.y, pz); nearer(own ? -.16 : -.04); face(size, size, (still ? 0 : .07 * age * (k == 0 ? 1 : -1)) + k * .9 + .3); for (int i = 0; i < (plain() ? 2 : 1); i++) put(GUST[k], DUST, FROST, (own ? .26 : .10) + .9 * torn, k * .4 + i * .3, 0, 0, lit, 0); }
        double star = age < 3.2 ? Math.pow(Math.sin(Math.PI * Math.min(1, age / 3.2 * .72 + .28)), .7) : 0; if (star > 0) { at(px, h.y, pz); nearer(.08); if (calm) { face(.34 * slim * star, .34 * slim * star, .6); put(CROSS, STEEL, WHITE, 0, 0, 0, .2, 1, 0); } else { face(.92 * slim * star, .92 * slim * star, .62); put(STAR, SPARK, WHITE, 0, 0, 0, .16, 1, 0); nearer(.03); face(.58 * slim * star, .58 * slim * star, .62); put(STAR, SPARK, WHITE, 0, 0, 0, .72, 1, 0); } }
        if (!calm) for (int i = 0, n = far ? 4 : still ? 4 : 3 * bits + 2; i < n; i++) { double q = (hash(i, 1) - .5) * 2.4, up = -.10 + .42 * hash(i, 5), v = .14 + .24 * hash(i, 7), c = Math.cos(q), s = Math.sin(q); chip(i, i, age + .2, 3.2 + 3.4 * hash(i, 11), px, h.y, pz, (dx * c - dz * s) * v * near, up * near * .7, (dz * c + dx * s) * v * near, (.20 + .28 * hash(i, 3)) * near, .044 * near, .020, SPARK, 1); }
    }
}
