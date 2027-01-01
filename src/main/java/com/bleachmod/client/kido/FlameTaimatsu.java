package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.common.visual.TaimatsuPath;
import net.minecraft.client.*;
import net.minecraft.world.phys.Vec3;
import static com.bleachmod.client.kido.FlameMaterial.*;
import static com.bleachmod.common.visual.TaimatsuPath.*;

/**
 * The Taimatsu (ep. 226 from outside, ch. 339 from inside): six wide bands in a slow braid, two by two; between them, only for who is outside, a deeper fire; inside, thin lights, a few loose ribbons and a window to aim through; tongues and burning leaves that come loose from the bands and go on with them.
 * Where it all is comes from {@link TaimatsuPath}.
 */
final class FlameTaimatsu {
    private static final double[] ACROSS = {-1, -.80, -.48, -.12, .24, .52, .74, 1}; private static final int C = ACROSS.length;
    private static Minecraft mc; private static double camX, camY, camZ, calm; private static boolean still; private static int bits; private static final double[] P = new double[3], M = new double[3]; private static final Ring R = new Ring();
    private FlameTaimatsu() { }
    static void begin(Minecraft game, Vec3 cam) { mc = game; camX = cam.x; camY = cam.y; camZ = cam.z; still = VisualComfort.reducedMotion(); calm = still ? .5 : 1; inside = FlameArts.eyes(mc) >= 0; var p = mc.options.particles().get(); bits = p == ParticleStatus.ALL ? 3 : p == ParticleStatus.DECREASED ? 2 : 1; }

    private static FlameArts.Turning T; private static double t, end, tall, far; private static float partial;
    private static boolean set(FlameArts.Turning turning, double time, float part) { T = turning; t = time; end = T.end; partial = part; if (T.ticks < 1 || T.over(t) || t < -T.ready) return false; T.middle(0, partial, M); far = Math.sqrt(Math.pow(M[0] - camX, 2) + Math.pow(M[1] + 4 - camY, 2) + Math.pow(M[2] - camZ, 2)); tall = height(t, T.roof); return far < 190; }
    /** From the middle of the fire, at the height q, to the world. */
    private static void put(int i, double x, double y, double z, double q) { T.middle(late(q), partial, M); at(i, M[0] + x, M[1] + y, M[2] + z); double dx = X[i], dy = Y[i], dz = Z[i]; close = inside ? 1 - smooth((Math.sqrt(dx * dx + dy * dy + dz * dz) - 1.5) / 1.3) : 0; }
    /** How much of the last place is right before the eyes of who stands in it: there it is open. */ private static double close; private static boolean inside;

    static void draw(FlameArts.Turning turning, double time, float part) {
        if (!set(turning, time, part)) return; if (t < 0) { gather(); return; }
        double off = Math.hypot(M[0] - camX, M[2] - camZ); hidden = t > 8 && t < end && off > 11 && camY < M[1] + tall ? (float) (M[1] + tall * .74 - camY) : 1e9F; // from outside the near side covers the far one, but for its top
        for (int i = 0; i < BANDS; i++) band(i, far > 70 ? 36 : far > 36 ? 56 : 84); for (int k = 0; k < 3; k++) shell(k); hidden = 1e9F; sea(); if (bits > 1 || far < 30) { threads(); loose(); } tongues(); crown(); if (bits > 1) { leaves(still || bits < 3 || far > 60 ? 24 : 54); sparks(still || bits < 3 ? 12 : 34); if (t > 3) { T.middle(3, partial, M); FlameEmbers.climb(M[0], M[1], M[2], 2.6, 10.5, Math.min(13, T.roof - .5), far > 60 ? 36 : 90, 7, time, t > end ? 1 - gone(t, end) : 1, .045); } }
    }
    private static void band(int i, int n) {
        double run = 0, bx = 0, by = 0, bz = 0; boolean over = end < t;
        for (int a = 0; a < n; a++) {
            double s = a / (n - 1.0); ring(s, i, t, calm, end, T.roof, R); TaimatsuPath.at(R, 0, 0, t, end, P); if (a > 0) run += Math.sqrt(Math.pow(P[0] - bx, 2) + Math.pow(P[1] - by, 2) + Math.pow(P[2] - bz, 2)); bx = P[0]; by = P[1]; bz = P[2];
            double low = Math.min(1, tall / 7), env = Math.pow(Math.max(.02, Math.min(1, s / .07)), .7) * Math.pow(Math.max(.004, Math.min(1, (1 - s) / .20)), .8) * (.35 + .65 * low), w = (1.14 + .32 * Math.sin(s * 8 + i * 2.1)) * env, tip = .55 * clamp((s - .80) / .20), gone = over ? torn(R.q, t, end) : 0, lit = .95 + .30 * Math.sin(run * .55 - t * .10 * calm + i * 1.7), u = run - .34 * t * calm;
            for (int j = 0; j < C; j++) {
                double v = ACROSS[j], teeth = (v > 0 ? .62 : 1.10) * env, dv = v * (w + teeth * 1.05); TaimatsuPath.at(R, dv, .55 * (1 - v * v) * Math.min(1, w), t, end, P); int k = a * C + j; put(k, P[0], P[1], P[2], P[1] / Math.max(1, tall)); U[k] = (float) u; V[k] = (float) dv;
                double lead = Math.exp(-Math.pow((v - .48) / .34, 2)) * lit * Math.min(1, s / .1); look(k).set(lead + wave(P[1], tall, t), .86, 0, window(P[1], tall), Math.max(close, tip + gone * (1 - tip)), w, teeth);
            }
        }
        T.middle(3, partial, M); sheet(n, C, BAND, 11 + i, M[0], M[2]);
    }
    /** What is seen between the bands from outside: red and orange, deeper. From inside it does not exist. */
    private static void shell(int k) {
        int n = 9, c = 26; double lean = Math.cos(Math.toRadians(25)), turn = Math.sin(Math.toRadians(25));
        for (int a = 0; a < n; a++) { double q = -.02 + .98 * a / (n - 1), y = q * tall, gone = gone(t, end), up = y * (1 + .35 * gone) + 8 * Math.pow(gone, 1.5), r = radius(q, tall, t, end) - .95 - .10 * (k % 2), lost = Math.max(torn(q, t, end) * (t > end ? 1 : 0), .5 * clamp((q - .82) / .15));
            for (int j = 0; j < c; j++) { double v = -1 + 2.0 * j / (c - 1), th = 2 * Math.PI * (k / 3.0 + t * calm / 30) + v * Math.toRadians(68) + q * 2.2; int i = a * c + j; put(i, r * Math.cos(th), up, -r * Math.sin(th), q); double x = th * 7.6; U[i] = (float) (x * lean + y * turn - .30 * t * calm); V[i] = (float) (y * lean - x * turn); look(i).set(wave(y, tall, t), .10, 0, 2, lost, Math.min(1.2, (1 - Math.abs(v)) * 9), 0); } }
        T.middle(3, partial, M); sheet(n, c, SHELL, 23 + k, M[0], M[2]);
    }

    // ---- ribbons on a path ----
    private static final double[][] W = new double[64][4];
    /** Lays a ribbon over the places of {@link #W} (x, height, z, half its width), its flat side to the middle. */
    private static void ribbon(int n, double run, double grain, double lead, double full, double torn, double inner, double teeth, int seed, boolean upright) {
        double u = 0; for (int a = 0; a < n; a++) {
            double[] p = W[a], b = W[Math.max(0, a - 1)], d = W[Math.min(n - 1, a + 1)]; if (a > 0) u += Math.sqrt(Math.pow(p[0] - b[0], 2) + Math.pow(p[1] - b[1], 2) + Math.pow(p[2] - b[2], 2)); double tx = d[0] - b[0], ty = d[1] - b[1], tz = d[2] - b[2], l = 1 / Math.max(1e-6, Math.sqrt(tx * tx + ty * ty + tz * tz)), rl = 1 / Math.max(1e-6, Math.hypot(p[0], p[2])), rx = p[0] * rl, rz = p[2] * rl; tx *= l; ty *= l; tz *= l;
            double sx = -rz * ty, sy = rz * tx - rx * tz, sz = rx * ty; l = Math.sqrt(sx * sx + sy * sy + sz * sz); if (l < 1e-5 || upright) { sx = sz = 0; sy = 1; } else { l = (sy < 0 ? -1 : 1) / l; sx *= l; sy *= l; sz *= l; } double w = p[3], tooth = w > .18 ? teeth * Math.min(1, w / .4) : 0;
            for (int j = 0; j < 5; j++) { double v = (j - 2) / 2.0, dv = v * (w + tooth * 1.05), o = .35 * (1 - v * v) * w; int k = a * 5 + j; put(k, p[0] + sx * dv + rx * o, p[1] + sy * dv, p[2] + sz * dv + rz * o, p[1] / Math.max(1, tall)); U[k] = (float) ((u - run) * grain); V[k] = (float) (dv * grain); look(k).set(lead * (1 - Math.abs(v)), full, 0, inner, Math.max(close, torn), w * grain, tooth * grain); }
        }
        T.middle(3, partial, M); sheet(n, 5, BAND, seed, M[0], M[2]);
    }
    /** At the birth, a sea of fire that opens on the ground from the clean circle (ep. 226, 232.9 s). */
    private static void sea() {
        if (t > 20) return; double g = out((t + 1.5) / 5), lost = smooth((t - 7) / 12); for (int j = 0; j < 9; j++) { int n = 20; double len = .7 + .3 * chance(j); for (int a = 0; a < n; a++) { double s = a / (n - 1.0), r = 3.1 + 6.2 * s * g * len, th = j * .698 + s * 1.5 + t * .16 * calm + chance(j * 3); W[a][0] = r * Math.cos(th); W[a][1] = .30 + (.35 + .5 * chance(j * 7)) * Math.sin(Math.PI * s) * g; W[a][2] = -r * Math.sin(th); W[a][3] = (.34 + .34 * chance(j * 5)) * Math.pow(Math.sin(Math.PI * s), .7) * (.5 + .5 * g) + .002; } ribbon(n, .5 * t * calm, 1, .8, .7, lost, .35, .7, 40 + j, true); }
    }
    /** Thin lights that climb near him: they pass by the eyes in less than a second. */
    private static void threads() {
        if (t < 3 || t > end + 4) return; for (int j = 0; j < (still ? 3 : 5); j++) { double per = (26 + 8 * chance(j)) / calm, at = t + per * chance(j * 7), a = at % per / per; int k = (int) (at / per), n = 18; for (int b = 0; b < n; b++) { double s = b / (n - 1.0), y = -.3 + (a * 1.35 - .25 + s * .28) * Math.min(9, tall), th = 6.2832 * (chance(j * 11 + k * 5) + t * calm / 30 * .9) + s * .75, r = 3.45 + .16 * Math.sin(s * 5 + j); y += .16 * Math.sin(s * 9 + j * 2 - t * .3); W[b][0] = r * Math.cos(th); W[b][1] = Math.max(y, .02); W[b][2] = -r * Math.sin(th); W[b][3] = (.030 + .05 * chance(j * 3)) * Math.pow(Math.sin(Math.PI * s), .8) * Math.pow(Math.sin(Math.PI * clamp(a)), .4) + .002; } ribbon(n, .3 * t, 1.2, 1.5, 1, 0, 0, 0, 60 + j, false); }
    }
    private static void loose() {
        if (t < 4) return; double k = gone(t, end); for (int j = 0; j < 5; j++) { int n = 30; for (int b = 0; b < n; b++) { double s = b / (n - 1.0), th = 6.2832 * (j / 5.0 + t * calm / 25) + s * 1.15, r = (5.9 + .5 * Math.sin(s * 3 + j * 2 + t * .05)) * (1 - .6 * k); W[b][0] = r * Math.cos(th); W[b][1] = (.9 + 1.9 * j + 1.3 * s + .25 * Math.sin(t * .11 + j * 2)) * tall / 10.6 + 8 * Math.pow(k, 1.5); W[b][2] = -r * Math.sin(th); W[b][3] = .28 * Math.pow(Math.sin(Math.PI * Math.pow(s, .7)), .9) + .003; } boolean sight = W[n / 2][1] > .6 && W[n / 2][1] < 3.2; ribbon(n, .45 * t * calm, 1.2, .9, .65, t > end ? torn(.3, t, end) : 0, sight ? .74 : .40, .25, 80 + j, false); }
    }
    /** Tongues that let go of the top and the sides. */
    private static void tongues() {
        if (t < 8 || t > end + 16) return; for (int j = 0; j < 10; j++) { double per = 20 / calm, at = t + per * chance(j * 3), a = at % per / per; int k = (int) (at / per), i = (j + k) % BANDS, n = 18; double s1 = .55 + .42 * chance(j * 5 + k); for (int b = 0; b < n; b++) { double s = b / (n - 1.0), q = clamp(s1 - .12 * (1 - s)); ring(q, i, t, calm, end, T.roof, R); TaimatsuPath.at(R, 1.2 * Math.pow(s, 1.2) * (.4 + a), 1.5 * Math.pow(s, 1.5) * (.3 + a), t, end, P); double y = P[1] + 1.3 * a * s; if (T.roof < 90) y = Math.min(y, T.roof - .1); W[b][0] = P[0]; W[b][1] = y; W[b][2] = P[2]; W[b][3] = .40 * Math.pow(1 - s, .8) * Math.pow(s + .12, .3) * Math.pow(Math.sin(Math.PI * a), .5) + .003; } ribbon(n, .4 * t * calm, 1.5, .5, .5, .75 * a * a, .3, .3, 100 + j, false); }
    }
    /** Over its border the fire goes on as a torch: that is what Taimatsu means. High tongues that lean with the turn, each with its own life; from inside, the ring of points against the sky of ch. 339. */
    private static void crown() {
        if (t < 9 || t > end + 15 || T.roof < tall + 4) return; double k = smooth((t - 9) / 8), gone = gone(t, end), lift = 8 * Math.pow(gone, 1.5); int n = far > 60 ? 12 : 20;
        for (int j = 0; j < 15; j++) { double per = (22 + 12 * chance(j * 3)) / calm, f = t + per * chance(j * 7), a = f % per / per; int gen = (int) (f / per); double th0 = 6.2832 * (j + .6 * chance(gen * 5 + j)) / 15 + t * calm * .2094 * .55, high = (2.4 + 3.2 * chance(gen * 11 + j)) * Math.pow(Math.sin(Math.PI * clamp(a * .96 + .02)), .7) * k * (1 - gone), q0 = .74 + .10 * chance(j), r0 = radius(q0, tall, t, end) - .15, curl = .30 + .30 * chance(gen * 13 + j);
            for (int b = 0; b < n; b++) { double s = b / (n - 1.0), hook = Math.max(0, s - .5) / .5, r = r0 + .7 * s - 1.5 * s * s - .5 * hook * hook, th = th0 + .12 * Math.sin(s * 5 - t * .25 + j) * s + curl * s * s, y = (q0 * tall) * (1 + .35 * gone) + lift + high * (s - .16 * hook * hook); W[b][0] = r * Math.cos(th); W[b][1] = y; W[b][2] = -r * Math.sin(th); W[b][3] = (.62 + .40 * chance(gen * 7 + j)) * Math.pow(1 - s, .85) * (1 + .18 * Math.sin(s * 8 - t * .45 + j)) * Math.min(1, high / 1.5) * k + .002; }
            ribbon(n, .46 * t * calm, 1.15, .75, .62, .62 * a * a + gone * .5, .22, .55, 200 + j, false); }
    }
    /** Burning leaves: each is born on the border of a band and goes on with it, then climbs and goes out. */
    private static void leaves(int m) {
        for (int j = 0; j < m; j++) { double per = (24 + 10 * chance(j)) / calm, f = t + per * chance(j * 7), a = f % per / per; int n = (int) (f / per); double born = t - a * per; if (born < 1 || t > end + 22) continue; double h = j * 13 + n * 31; ring(.05 + .9 * chance(h), (int) h % BANDS, t, calm, end, T.roof, R); TaimatsuPath.at(R, (chance(h + 1) > .4 ? 1.5 : -1.7) + 1.4 * a, .5 + 3.4 * a * chance(h + 2), t, end, P); double y = P[1] + 1.6 * a * a; if (y > T.roof) continue; T.middle(3, partial, M); leaf(M[0] + P[0], M[1] + y, M[2] + P[2], h + t * (still ? 0 : .10), (.11 + .15 * chance(h + 4)) * (1 - a * a), a < .55 ? 1 : a < .8 ? .6 : .3, j); }
    }
    /** Sparks that it throws far beyond its border and that fall there (ep. 226, 234 to 238 s): who is outside is warned before he is touched. */
    private static void sparks(int m) {
        for (int j = 0; j < m; j++) { double per = 34 + 20 * chance(j * 3), f = t + per * chance(j * 7), a = f % per / per; int n = (int) (f / per); double born = t - a * per, h = j * 17 + n * 29; if (born < 1 || born > end) continue; double th = 6.2832 * chance(h) - a * .9, r = 8 + (3 + 8 * chance(h + 1)) * out(a), y0 = Math.min(T.roof - .2, 3 + 8 * chance(h + 2)), y = y0 + 3.2 * a - (y0 + 3.4) * a * a; if (y > T.roof) continue; T.middle(3, partial, M); leaf(M[0] + Math.cos(th) * r, M[1] + y, M[2] + Math.sin(th) * r, h + t * (still ? 0 : .22), (.05 + .09 * chance(h + 4)) * (1 - .6 * a), a < .5 ? 1 : a < .8 ? .6 : .3, j); }
    }
    /** One burning leaf that faces whoever looks. {@code turn}: where its point is on the screen. */
    static void leaf(double x, double y, double z, double turn, double size, double hot, int seed) {
        double ex = camX - x, ey = camY - y, ez = camZ - z, l = Math.sqrt(ex * ex + ey * ey + ez * ez); if (l < .7 || size < .004) return; size = Math.max(Math.min(size, l * .022), l * .0016); double rx = ez, rz = -ex, rl = 1 / Math.max(1e-5, Math.hypot(rx, rz)); rx *= rl; rz *= rl; double ux = ey * rz / l, uy = (ez * rx - ex * rz) / l, uz = -ey * rx / l, c = Math.cos(turn), s = Math.sin(turn), ax = rx * c + ux * s, ay = uy * s, az = rz * c + uz * s, bx = ux * c - rx * s, by = uy * c, bz = uz * c - rz * s, w = size * .42;
        for (int k = 0; k < 4; k++) { double a = k == 0 || k == 3 ? -1 : 1, b = k < 2 ? -1 : 1; at(k, x + ax * a * size + bx * b * w, y + ay * a * size + by * b * w, z + az * a * size + bz * b * w); U[k] = (float) a; V[k] = (float) b; look(k).set(0, 1, hot, 0, 0, 1, 0); } quad(0, 1, 2, 3, LEAF, seed);
    }
    /** R-1, while it is being tried: before it hurts the fire runs in from the border and climbs the blade: everything gets small. */
    private static void gather() {
        double g = clamp((t + T.ready) / Math.max(1, T.ready)); tall = 2; for (int j = 0; j < 7; j++) { int n = 20; for (int a = 0; a < n; a++) { double s = a / (n - 1.0), r = (1 - g) * 6 * s + .5 + .6 * s, th = j * .8976 + s * 1.9 + g * 2.4; W[a][0] = r * Math.cos(th); W[a][1] = .12 + .5 * g * (1 - s); W[a][2] = -r * Math.sin(th); W[a][3] = .16 * Math.pow(Math.sin(Math.PI * s), .7) + .002; } ribbon(n, .6 * t, 1.2, 1.4, 1, .6 * g * g, 0, .1, 40 + j, true); }
    }

    // ---- light, dust and smoke ----
    static void lamps(FlameArts.Turning turning, double time, float part) {
        if (!OwnLight.lights() || !set(turning, time, part)) return; T.middle(3, partial, M); if (t < 0) { OwnLight.lamp(M[0], M[1] + 1, M[2], 1, .60F, .24F, 7, 1.2); return; } double day = SealedArts.light(mc, M[0], M[1] + 12, M[2]), k = (5 - 4 * day) * Math.min(1, .5 + t / 8) * (t > end ? 1 - gone(t, end) : 1) * (.92 + .08 * Math.sin(t * .9) * calm), up = t > end ? 8 * Math.pow(gone(t, end), 1.5) : 0, beat = 1 + .25 * wave(0, tall, t);
        for (int i = 0; i < 4; i++) { double a = i * 1.5708 - t * calm * .2094; OwnLight.lamp(M[0] + Math.cos(a) * 7.2, M[1] + Math.min(2.6, tall * .5) + up, M[2] + Math.sin(a) * 7.2, 1, .58F, .24F, 21 - 6 * day, 1.05 * k * beat); } OwnLight.lamp(M[0], M[1] + Math.min(9, tall) + up, M[2], 1, .66F, .32F, 34 - 10 * day, 1.3 * k);
    }
    private static final KidoMesh CLOUD = KidoMesh.of("cloud");
    static void puff(double x, double y, double z, double wide, double high, double left, double turn, double lit) { left *= clamp((KidoMaterial.away(x, y, z) - 1.4) / 2.5); if (left < .03) return; KidoMaterial.at(x, y, z); KidoMaterial.face(wide, high, 0); KidoMaterial.put(CLOUD, KidoMaterial.DUST, KidoMaterial.WHITE, .92 - .84 * left, turn, 0, 0, lit, 0); }
    /** Dust that the birth throws out along the ground, hot dust that the wind of it keeps dragging around its foot, and dark smoke over its top. */
    static void air(FlameArts.Turning turning, double time, float part) {
        if (bits < 2 || !set(turning, time, part) || t < 0) return; T.middle(3, partial, M); double mx = M[0], my = M[1], mz = M[2], day = SealedArts.light(mc, mx, my + 1, mz); int half = still || far > 50 || bits < 3 ? 2 : 1;
        for (int i = 0; i < 34; i += half) { double life = 20 + 18 * chance(i * 3), a = (t - .6 * chance(i)) / life; if (a <= 0 || a >= 1) continue; double th = i * .1848 + chance(i * 5) * .2, r = 8.2 + (5.5 + 4 * chance(i * 7)) * out(a); puff(mx + Math.cos(th) * r, my + .5 + 1.1 * chance(i * 9) * a, mz + Math.sin(th) * r, 1.3 + 2.2 * a, .9 + 1.2 * a, .85 * Math.min(1, a * 9) * (1 - a), i * .37, .30 + .55 * day); }
        if (t > 14) for (int i = 0; i < 16; i += half) { double per = 46, f = t + per * i / 16.0, a = f % per / per; int n = (int) (f / per); double th = 6.2832 * chance(i * 3 + n * 7) - a * 1.5, r = 9.3 + 1.6 * a; double k = t > end ? 1 - gone(t, end) : 1; puff(mx + Math.cos(th) * r, my + .45 + .8 * a, mz + Math.sin(th) * r, 1.2 + 1.3 * a, .6 + .5 * a, .55 * Math.sin(Math.PI * a) * k, i * .61, .30 + .45 * day); }
        if (T.roof > 14) for (int i = 0; i < 26; i += half) { double per = 64, f = t + per * i / 26.0, a = f % per / per; int n = (int) (f / per); if (t - a * per < 6 || t - a * per > end + 14) continue; double th = 6.2832 * chance(i * 3 + n * 5) - a * 2, r = 3 + 4.5 * chance(i * 9 + n); puff(mx + Math.cos(th) * r * (1 - .3 * a), my + 10 + 11 * a, mz + Math.sin(th) * r * (1 - .3 * a), 2.8 + 3.4 * a, 2.2 + 2.6 * a, .90 * Math.sin(Math.PI * Math.sqrt(a)) * (t > end ? 1 - smooth((t - end) / 9) : 1), i * .43, .10 + .09 * day); }
    }
}
