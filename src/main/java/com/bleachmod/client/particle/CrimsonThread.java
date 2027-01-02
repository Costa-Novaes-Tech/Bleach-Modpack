package com.bleachmod.client.particle;

import com.bleachmod.client.comfort.VisualComfort;
import static com.bleachmod.common.visual.CrimsonNet.*;

/**
 * The crimson stroke every art of Benihime is made of: a round cord with a dark outline, a crimson body that is brighter along its middle, a pale core and a halo. It always turns its width to whoever looks, so it has the same thickness from every side.
 * Also the solids built the same way: the torn sheet of Nake, a bead of fire, a tongue of flame. Unlit, so it reads the same by day and by night. Everything is relative to the camera.
 */
final class CrimsonThread {
    static final int DARK = 0x26040E, DEEP = 0x8E0A2A, BODY = 0xE3143F, CORE = 0xFFD0D8, HALO = 0xFF2450, FIRE = 0xFF7A24, PALE = 0xFFE9B0;
    /** The points of the stroke that is being drawn: x, y, z, half width. */
    static final double[] P = new double[24 * 4];
    /** Second pass: only what glows. */
    static boolean light; static double glow; static int quads;
    /** Seen by its own user, in first person: nothing gets thick in front of the aim. */
    static boolean aiming; /** How much thicker than usual a stroke may be right by the camera: the shield of who looks is there on purpose. */ static double own = 1; private static double lookX, lookY, lookZ;
    private static final double[] L = new double[24 * 4]; // sideways, and the width after all limits
    private CrimsonThread() { }

    static void begin(boolean second, double x, double y, double z) { light = second; glow = .40 + .45 * VisualComfort.flash(); lookX = x; lookY = y; lookZ = z; }
    static void set(int i, double x, double y, double z, double half) { P[i * 4] = x; P[i * 4 + 1] = y; P[i * 4 + 2] = z; P[i * 4 + 3] = half; }
    /** 0..1: thin by the camera, and thinner still across the aim. */
    static double room(double x, double y, double z) {
        double d = Math.sqrt(x * x + y * y + z * z), k = own > 1 ? 1 : clamp((d - .7) / 2.6); if (!aiming || d < .01) return k; double dot = (x * lookX + y * lookY + z * lookZ) / d; return dot < .97 ? k : k * (.25 + .75 * smooth((Math.acos(Math.min(1, dot)) - .015) / .11));
    }

    /** What is sewn is ink, not light: a black stroke whose edge is barely crimson. */
    static boolean ink; /** The strips of the net: black and flat too, but with a crimson outline by day and by night, and a halo that carries them in the dark. */ static boolean strips; private static double dark; private static final int NET_EDGE = 0xC41638, NET_FAR = 0x5E0A1E;
    static final int INK = 0x0E0309; private static int edge = 0x3C0716;
    /** By day ink reads by itself; in the dark its crimson edge does it. {@code light}: 0..1, where the camera is. */
    static void lit(double light) { dark = 1 - clamp((light - .25) / .45); edge = SenkeiSwords.mix(0xD01640, 0x3C0716, clamp((light - .25) / .45)); }
    static int border() { return edge; }
    static void cord(int n, double away) { if (ink) cord(n, away, INK, INK); else cord(n, away, BODY, CORE); }
    /** {@code away}: distance to the whole drawing, which decides how much of it is drawn. */
    static void cord(int n, double away, int body, int core) {
        if (strips && body == INK && away >= 44) body = NET_FAR; double least = away * .0012, rim = .026 + away * .0016; boolean far = away > 34, near = away < 18;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1) * 4, b = Math.min(n - 1, i + 1) * 4, o = i * 4; double x = P[o], y = P[o + 1], z = P[o + 2], tx = P[b] - P[a], ty = P[b + 1] - P[a + 1], tz = P[b + 2] - P[a + 2], lx = ty * z - tz * y, ly = tz * x - tx * z, lz = tx * y - ty * x, l = Math.sqrt(lx * lx + ly * ly + lz * lz), room = room(x, y, z);
            if (l < 1e-7) { if (i > 0) { L[o] = L[o - 4]; L[o + 1] = L[o - 3]; L[o + 2] = L[o - 2]; } else { L[o] = 1; L[o + 1] = L[o + 2] = 0; } } else { L[o] = lx / l; L[o + 1] = ly / l; L[o + 2] = lz / l; } L[o + 3] = P[o + 3] <= 0 ? 0 : Math.max(least, P[o + 3] * room) * (room < .03 ? 0 : 1);
        }
        for (int i = 1; i < n; i++) {
            int p = i * 4 - 4, q = i * 4; double w0 = L[p + 3], w1 = L[q + 3]; if (w0 <= 0 && w1 <= 0) continue;
            if (light && body == INK && !strips) return; if (light && strips && body == INK) { double h0 = w0 * 1.9 + .10 * Math.min(1, w0 * 30), h1 = w1 * 1.9 + .10 * Math.min(1, w1 * 30); int c = (int) ((46 + 80 * dark) * glow); for (int k = -1; k <= 1; k += 2) { at(p, w0 * .8 * k, 1, HALO, c); at(p, h0 * k, 1, HALO, 0); at(q, h1 * k, 1, HALO, 0); at(q, w1 * .8 * k, 1, HALO, c); quads++; } continue; } if (light) { double h0 = w0 * 2.4 + .09 * Math.min(1, w0 * 40), h1 = w1 * 2.4 + .09 * Math.min(1, w1 * 40); int c = (int) (78 * glow); for (int k = -1; k <= 1; k += 2) { at(p, 0, 1, HALO, c); at(p, h0 * k, 1, HALO, 0); at(q, h1 * k, 1, HALO, 0); at(q, 0, 1, HALO, c); quads++; } continue; }
            double d0 = far(p), d1 = far(q), back = .05 + away * .006, k0 = 1 + (back + w0) / d0, k1 = 1 + (back + w1) / d1; if (away < 44) strip(p, (w0 + rim * Math.min(1, w0 * 30)) * k0, k0, q, (w1 + rim * Math.min(1, w1 * 30)) * k1, k1, body == INK ? strips ? NET_EDGE : edge : DARK, body == INK ? strips ? NET_EDGE : edge : DARK);
            if (far) { strip(p, w0, 1, q, w1, 1, body, body); continue; } int edge = SenkeiSwords.mix(body, DARK, .45); half(p, w0, q, w1, edge, body, 1); half(p, w0, q, w1, SenkeiSwords.mix(body, DARK, .25), body, -1);
            if (near) { double f0 = 1 - Math.min(.3, w0 + .01) / d0, f1 = 1 - Math.min(.3, w1 + .01) / d1; strip(p, w0 * .22, f0, q, w1 * .22, f1, core, core); }
        }
    }
    private static double far(int p) { return Math.max(.3, Math.sqrt(P[p] * P[p] + P[p + 1] * P[p + 1] + P[p + 2] * P[p + 2])); }
    private static void at(int p, double side, double k, int c, int a) { SenkeiSwords.corner(P[p] * k + L[p] * side, P[p + 1] * k + L[p + 1] * side, P[p + 2] * k + L[p + 2] * side, SenkeiSwords.swapped(c) | a << 24); }
    private static void strip(int p, double w0, double k0, int q, double w1, double k1, int c0, int c1) { at(p, -w0, k0, c0, 255); at(p, w0, k0, c0, 255); at(q, w1, k1, c1, 255); at(q, -w1, k1, c1, 255); quads++; }
    private static void half(int p, double w0, int q, double w1, int edge, int middle, int side) { at(p, 0, 1, middle, 255); at(p, w0 * side, 1, edge, 255); at(q, w1 * side, 1, edge, 255); at(q, 0, 1, middle, 255); quads++; }

    static void vertex(double x, double y, double z, int c, int a) { SenkeiSwords.corner(x, y, z, SenkeiSwords.swapped(c) | a << 24); }

    // ---- round things: they face the camera ----
    private static double sx, sy, sz, ux, uy, uz;
    static void face(double x, double y, double z) { double d = Math.max(.01, Math.sqrt(x * x + y * y + z * z)), l = Math.max(.01, Math.hypot(x, z)); sx = -z / l; sy = 0; sz = x / l; ux = -sz * y / d; uy = (sz * x - sx * z) / d; uz = sx * y / d; }
    /** After {@link #face}: a disc of eight sides. {@code push}: blocks away from the camera. {@code jag}: 0 round, 1 a star; {@code seed} turns it. */
    static void disc(double x, double y, double z, double r, double push, int c, int a, int rim, double jag, double seed) {
        if (r <= .003) return; double d = Math.max(.3, Math.sqrt(x * x + y * y + z * z)), k = 1 + push / d; x *= k; y *= k; z *= k; r *= k;
        for (int i = 0; i < 8; i += 2) { vertex(x, y, z, c, a); for (int j = 0; j < 3; j++) { double t = (i + j) * Math.PI / 4 + seed, q = r * (jag <= 0 ? 1 : 1 + jag * ((i + j) % 2 == 0 ? .55 : -.30) + jag * .35 * (hash((i + j) % 8, (int) (seed * 97)) - .5)), cos = Math.cos(t) * q, sin = Math.sin(t) * q; vertex(x + sx * cos + ux * sin, y + uy * sin, z + sz * cos + uz * sin, c, rim); } quads++; }
    }
    /** After {@link #face}: a direction in the plane of the screen. */
    static double[] side(double c, double s) { return new double[]{sx * c + ux * s, uy * s, sz * c + uz * s}; }
    static void solid(double x, double y, double z, double r, double push, int c, double jag, double seed) { disc(x, y, z, r, push, c, 255, 255, jag, seed); }
    static void shine(double x, double y, double z, double r, int c, double power) { face(x, y, z); disc(x, y, z, r, 0, c, (int) Math.min(255, 255 * power), 0, 0, 0); }

    /** A smooth black ball, with a round shine on top and the fire inside it. {@code heat}: 0 just lit, 1 about to go. */
    static void bead(double x, double y, double z, double r, double heat, double away) {
        double room = room(x, y, z); r = Math.max(r * room, away * .002) * (room < .03 ? 0 : 1); if (r <= 0) return; if (light) { shine(x, y, z, r * (1.5 + .5 * heat), FIRE, .34 * glow * (.4 + .6 * heat)); return; }
        face(x, y, z); if (away > 34) { solid(x, y, z, r * 1.12, r * .3, INK, 0, 0); solid(x, y, z, r * .55, 0, FIRE, 0, 0); return; }
        ball(x, y, z, r * 1.10, r * .3, NET_EDGE); ball(x, y, z, r, 0, INK); double low = r * .16, big = .42 + .26 * heat; solid(x - ux * low, y - uy * low, z - uz * low, r * big, -r * .3, 0xC8400E, .30, x + z); solid(x - ux * low * 1.2, y - uy * low * 1.2, z - uz * low * 1.2, r * big * .74, -r * .4, FIRE, .5, x - z); solid(x - ux * low * 1.5, y - uy * low * 1.5, z - uz * low * 1.5, r * big * .42, -r * .5, PALE, .4, 1);
        if (away < 24) solid(x + ux * r * .60 - sx * r * .22, y + uy * r * .60, z + uz * r * .60 - sz * r * .22, r * .17, -r * .6, 0xFFFFFF, 0, 0);
    }
    /** Sixteen sides: smooth. */
    private static void ball(double x, double y, double z, double r, double push, int c) { double d = Math.max(.3, Math.sqrt(x * x + y * y + z * z)), k = 1 + push / d; x *= k; y *= k; z *= k; r *= k; for (int i = 0; i < 16; i += 2) { vertex(x, y, z, c, 255); for (int j = 0; j < 3; j++) { double t = (i + j) * Math.PI / 8, cos = Math.cos(t) * r, sin = Math.sin(t) * r; vertex(x + sx * cos + ux * sin, y + uy * sin, z + sz * cos + uz * sin, c, 255); } quads++; } }
    /** A tongue of flame from a place, leaning: outline, crimson, orange and a pale heart. {@code bend}: how much its point is behind. */
    static void flame(double x, double y, double z, double tall, double wide, double leanX, double leanZ, double bend, double away) {
        double room = room(x, y + tall * .5, z); tall *= .35 + .65 * room; wide *= room; if (tall < .04 || wide < .01) return; if (light) { shine(x, y + tall * .45, z, tall * .62, FIRE, .30 * glow); return; }
        boolean far = away > 34; for (int k = far ? 1 : 0; k < (far ? 3 : 4); k++) { double grow = k == 0 ? 1.05 : k == 1 ? 1 : k == 2 ? .66 : .36, w = wide * (k == 0 ? .95 : k == 1 ? .80 : k == 2 ? .52 : .26), front = 1 - (k - 1) * (wide * .35 + .02) / Math.max(1, Math.sqrt(x * x + y * y + z * z)); int c = k == 0 ? DARK : k == 1 ? BODY : k == 2 ? FIRE : PALE;
            double px = 0, py = 0, pz = 0, pw = 0; double l = Math.max(.01, Math.hypot(x, z)), ax = -z / l, az = x / l;
            for (int i = 0; i <= 4; i++) { double s = i / 4.0, h = tall * grow * s, q = s * grow, lean = q * q * tall, curl = Math.sin(q * 4.2 + bend) * wide * .55 * q, qx = (x + leanX * lean + ax * curl) * front, qy = (y + h) * front, qz = (z + leanZ * lean + az * curl) * front, qw = w * (s < .25 ? .62 + 1.52 * s : (1 - Math.pow((s - .25) / .75, 1.35)));
                if (i > 0) { int deep = k == 1 ? SenkeiSwords.mix(c, DEEP, .8 * (1 - s)) : c; vertex(px - ax * pw, py, pz - az * pw, deep, 255); vertex(px + ax * pw, py, pz + az * pw, deep, 255); vertex(qx + ax * qw, qy, qz + az * qw, c, 255); vertex(qx - ax * qw, qy, qz - az * qw, c, 255); quads++; } px = qx; py = qy; pz = qz; pw = qw; } }
    }

    // ---- the sheet of Nake ----
    static final int RED = 0xAE1024, RED_LIT = 0xC8162C, RED_LOW = 0x7C0A1A, RED_END = 0x560612, VEIN = 0x3E0510;
    /** Its long points, uneven and few: between them it is whole. */
    private static final double[] TEETH = {0, .8, 0, 0, 1.25, 0, .95, 0, 0, 1.1, 0, 0, .9, 1.0, 0};
    private static final int COLUMNS = 15; private static final double[] FRONT = new double[COLUMNS * 3], LONG = new double[COLUMNS], FULL = new double[COLUMNS]; private static final double[] ROW = {0, .32, .70, 1}, SWELL = {0, 1, .6, 0}; private static final double[] M = new double[3];
    /**
     * A sheet of solid red, thick as cloth in the wind: its front edge is smooth and curved, its back edge is torn in long uneven points, and dark veins run back along it. No light, no pale heart.
     * {@code x, y, z}: the middle of its front, which is where it reaches. {@code s}: along the cut; {@code o}: where its belly points; {@code f}: the way it flies. {@code half}: half of its span; {@code tall}: how far back it hangs; {@code torn}: 0 whole, 1 nothing left.
     */
    static void sheet(double x, double y, double z, double[] s, double[] o, double fx, double fy, double fz, double half, double tall, double torn, double wave, int seed, double away) {
        if (light || torn >= 1) return; double nx = s[1] * o[2] - s[2] * o[1], ny = s[2] * o[0] - s[0] * o[2], nz = s[0] * o[1] - s[1] * o[0], rim = .022 + away * .0018; int step = away > 34 ? 2 : 1, rows = away > 34 ? 1 : 3;
        for (int k = 0; k < COLUMNS; k++) { double u = k * 2.0 / (COLUMNS - 1) - 1, belly = -.60 * half * u * u, full = Math.pow(Math.max(0, 1 - Math.pow(Math.abs(u), 2.4)), .7); FULL[k] = full; FRONT[k * 3] = x + s[0] * half * u + o[0] * belly; FRONT[k * 3 + 1] = y + s[1] * half * u + o[1] * belly; FRONT[k * 3 + 2] = z + s[2] * half * u + o[2] * belly;
            LONG[k] = tall * (.22 + .78 * full) * (TEETH[k] > 0 ? TEETH[k] * (.85 + .3 * hash(k, seed)) : .50 + .16 * hash(k, seed)) * (1 - torn * (.75 + .25 * hash(k, seed + 1))); }
        for (int k = 0; k + step < COLUMNS; k += step) {
            int q = k + step; for (int side = -1; side <= 1; side += 2) { for (int r = 0; r < rows; r++) { double t0 = rows == 1 ? 0 : ROW[r], t1 = rows == 1 ? 1 : ROW[r + 1]; int c0 = tone(r, k, rows), c1 = tone(r + 1, k, rows); put(k, t0, side, s, fx, fy, fz, nx, ny, nz, half, wave, c0); put(q, t0, side, s, fx, fy, fz, nx, ny, nz, half, wave, c0); put(q, t1, side, s, fx, fy, fz, nx, ny, nz, half, wave, c1); put(k, t1, side, s, fx, fy, fz, nx, ny, nz, half, wave, c1); quads++; }
                if (away < 18 && k > 0 && q < COLUMNS - 1) { double w = .16 + .16 * hash(k, seed + 2), a = .10 + .25 * hash(k, seed + 3); vein(k, a, 0, side, s, fx, fy, fz, nx, ny, nz, half, wave); vein(k, a + .3, w, side, s, fx, fy, fz, nx, ny, nz, half, wave); vein(k, .93, 0, side, s, fx, fy, fz, nx, ny, nz, half, wave); vein(k, a + .3, -w, side, s, fx, fy, fz, nx, ny, nz, half, wave); quads++; } }
            if (away < 44) { for (int e = 0; e < 2; e++) { double dx = e == 0 ? o[0] : -fx, dy = e == 0 ? o[1] : -fy, dz = e == 0 ? o[2] : -fz, t = e; at(k, t, 0, s, fx, fy, fz, nx, ny, nz, half, wave); double ax = M[0], ay = M[1], az = M[2]; at(q, t, 0, s, fx, fy, fz, nx, ny, nz, half, wave); double r = rim * (e == 0 ? 1 : 1.6); vertex(ax, ay, az, DARK, 255); vertex(M[0], M[1], M[2], DARK, 255); vertex(M[0] + dx * r, M[1] + dy * r, M[2] + dz * r, DARK, 255); vertex(ax + dx * r, ay + dy * r, az + dz * r, DARK, 255); quads++; } }
        }
    }
    private static int tone(int row, int k, int rows) { int c = row == 0 ? RED_LIT : rows == 1 ? RED_LOW : row == 1 ? RED : row == 2 ? RED_LOW : RED_END; return k % 2 == 0 ? c : SenkeiSwords.mix(c, VEIN, .22); }
    /** A place on it: {@code t} from its front to its torn end; {@code side}: which of its faces, 0 between them. */
    private static void at(double k, double t, int side, double[] s, double fx, double fy, double fz, double nx, double ny, double nz, double half, double wave) {
        int a = (int) Math.min(COLUMNS - 2, k), b = a + 1; double m = k - a, u = k * 2.0 / (COLUMNS - 1) - 1, l = (LONG[a] + (LONG[b] - LONG[a]) * m) * t, full = FULL[a] + (FULL[b] - FULL[a]) * m, wild = Math.sin(a * 2.7) * .10 * l * t, thick = (t < .32 ? t / .32 : t < .7 ? 1 - (t - .32) * 1.05 : (1 - t) * 2) * .085 * half * full * side, bow = .11 * half * full * Math.sin(Math.PI * t) + Math.sin(k * 1.9 + wave) * .05 * half * t, out = u * l * .10 + wild;
        M[0] = FRONT[a * 3] + (FRONT[b * 3] - FRONT[a * 3]) * m - fx * l + nx * (thick + bow) + s[0] * out; M[1] = FRONT[a * 3 + 1] + (FRONT[b * 3 + 1] - FRONT[a * 3 + 1]) * m - fy * l + ny * (thick + bow) + s[1] * out; M[2] = FRONT[a * 3 + 2] + (FRONT[b * 3 + 2] - FRONT[a * 3 + 2]) * m - fz * l + nz * (thick + bow) + s[2] * out;
    }
    private static void put(int k, double t, int side, double[] s, double fx, double fy, double fz, double nx, double ny, double nz, double half, double wave, int c) { at(k, t, side, s, fx, fy, fz, nx, ny, nz, half, wave); vertex(M[0], M[1], M[2], c, 255); }
    private static void vein(double k, double t, double w, int side, double[] s, double fx, double fy, double fz, double nx, double ny, double nz, double half, double wave) { at(k + .5 + w, t, side, s, fx, fy, fz, nx, ny, nz, half, wave); double e = .014 * side; vertex(M[0] + nx * e, M[1] + ny * e, M[2] + nz * e, VEIN, 255); }
}
