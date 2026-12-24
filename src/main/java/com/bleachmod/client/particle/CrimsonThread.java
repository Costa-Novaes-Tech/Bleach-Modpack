package com.bleachmod.client.particle;

import com.bleachmod.client.comfort.VisualComfort;
import static com.bleachmod.common.visual.CrimsonNet.*;

/**
 * The crimson stroke every art of Benihime is made of: a round cord with a dark outline, a crimson body that is brighter along its middle, a pale core and a halo. It always turns its width to whoever looks, so it has the same thickness from every side.
 * Also the solids built the same way: a crescent with a real edge and thickness, a bead of fire, a tongue of flame. Unlit, so it reads the same by day and by night. Everything is relative to the camera.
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
    static boolean ink; static final int INK = 0x0E0309; private static int edge = 0x3C0716;
    /** By day ink reads by itself; in the dark its crimson edge does it. {@code light}: 0..1, where the camera is. */
    static void lit(double light) { edge = SenkeiSwords.mix(0xD01640, 0x3C0716, clamp((light - .25) / .45)); }
    static int border() { return edge; }
    static void cord(int n, double away) { if (ink) cord(n, away, INK, INK); else cord(n, away, BODY, CORE); }
    /** {@code away}: distance to the whole drawing, which decides how much of it is drawn. */
    static void cord(int n, double away, int body, int core) {
        double least = away * .0012, rim = .026 + away * .0016; boolean far = away > 34, near = away < 18;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1) * 4, b = Math.min(n - 1, i + 1) * 4, o = i * 4; double x = P[o], y = P[o + 1], z = P[o + 2], tx = P[b] - P[a], ty = P[b + 1] - P[a + 1], tz = P[b + 2] - P[a + 2], lx = ty * z - tz * y, ly = tz * x - tx * z, lz = tx * y - ty * x, l = Math.sqrt(lx * lx + ly * ly + lz * lz), room = room(x, y, z);
            if (l < 1e-7) { if (i > 0) { L[o] = L[o - 4]; L[o + 1] = L[o - 3]; L[o + 2] = L[o - 2]; } else { L[o] = 1; L[o + 1] = L[o + 2] = 0; } } else { L[o] = lx / l; L[o + 1] = ly / l; L[o + 2] = lz / l; } L[o + 3] = P[o + 3] <= 0 ? 0 : Math.max(least, P[o + 3] * room) * (room < .03 ? 0 : 1);
        }
        for (int i = 1; i < n; i++) {
            int p = i * 4 - 4, q = i * 4; double w0 = L[p + 3], w1 = L[q + 3]; if (w0 <= 0 && w1 <= 0) continue;
            if (light && ink) return; if (light) { double h0 = w0 * 2.4 + .09 * Math.min(1, w0 * 40), h1 = w1 * 2.4 + .09 * Math.min(1, w1 * 40); int c = (int) (78 * glow); for (int k = -1; k <= 1; k += 2) { at(p, 0, 1, HALO, c); at(p, h0 * k, 1, HALO, 0); at(q, h1 * k, 1, HALO, 0); at(q, 0, 1, HALO, c); quads++; } continue; }
            double d0 = far(p), d1 = far(q), back = .05 + away * .006, k0 = 1 + (back + w0) / d0, k1 = 1 + (back + w1) / d1; if (away < 44) strip(p, (w0 + rim * Math.min(1, w0 * 30)) * k0, k0, q, (w1 + rim * Math.min(1, w1 * 30)) * k1, k1, body == INK ? edge : DARK, body == INK ? edge : DARK);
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

    /** A dark ball with a crimson rim and fire inside. {@code heat}: 0 just lit, 1 about to go. */
    static void bead(double x, double y, double z, double r, double heat, double away) {
        double room = room(x, y, z); r = Math.max(r * room, away * .002) * (room < .03 ? 0 : 1); if (r <= 0) return; if (light) { shine(x, y, z, r * (2.3 + heat), FIRE, .55 * glow * (.5 + .5 * heat)); return; }
        face(x, y, z); if (away > 38) { solid(x, y, z, r * 1.24, r * .3, HALO, 0, 0); solid(x, y, z, r * .8, 0, FIRE, 0, 0); return; } /* a dot, from there */ solid(x, y, z, r * 1.24, r * .3, HALO, 0, 0); solid(x, y, z, r, 0, SenkeiSwords.mix(0x2C0508, 0x9A1A08, heat), 0, 0); double low = r * .22; solid(x - ux * low, y - uy * low, z - uz * low, r * (.55 + .28 * heat), -r * .3, FIRE, .35, x + z); solid(x - ux * low, y - uy * low, z - uz * low, r * (.26 + .28 * heat), -r * .5, PALE, .2, 1); if (away < 18) solid(x + ux * r * .52 - sx * r * .3, y + uy * r * .52, z + uz * r * .52 - sz * r * .3, r * .16, -r * .6, 0xFFFFFF, 0, 0);
    }
    /** A tongue of flame from a place, leaning: outline, crimson, orange and a pale heart. {@code bend}: how much its point is behind. */
    static void flame(double x, double y, double z, double tall, double wide, double leanX, double leanZ, double bend, double away) {
        double room = room(x, y + tall * .5, z); tall *= .35 + .65 * room; wide *= room; if (tall < .04 || wide < .01) return; if (light) { shine(x, y + tall * .45, z, tall * .62, FIRE, .30 * glow); return; }
        boolean far = away > 34; for (int k = far ? 1 : 0; k < (far ? 3 : 4); k++) { double grow = k == 0 ? 1.05 : k == 1 ? 1 : k == 2 ? .66 : .36, w = wide * (k == 0 ? .95 : k == 1 ? .80 : k == 2 ? .52 : .26), front = 1 - (k - 1) * (wide * .35 + .02) / Math.max(1, Math.sqrt(x * x + y * y + z * z)); int c = k == 0 ? DARK : k == 1 ? BODY : k == 2 ? FIRE : PALE;
            double px = 0, py = 0, pz = 0, pw = 0; double l = Math.max(.01, Math.hypot(x, z)), ax = -z / l, az = x / l;
            for (int i = 0; i <= 4; i++) { double s = i / 4.0, h = tall * grow * s, q = s * grow, lean = q * q * tall, curl = Math.sin(q * 4.2 + bend) * wide * .55 * q, qx = (x + leanX * lean + ax * curl) * front, qy = (y + h) * front, qz = (z + leanZ * lean + az * curl) * front, qw = w * (s < .25 ? .62 + 1.52 * s : (1 - Math.pow((s - .25) / .75, 1.35)));
                if (i > 0) { int deep = k == 1 ? SenkeiSwords.mix(c, DEEP, .8 * (1 - s)) : c; vertex(px - ax * pw, py, pz - az * pw, deep, 255); vertex(px + ax * pw, py, pz + az * pw, deep, 255); vertex(qx + ax * qw, qy, qz + az * qw, c, 255); vertex(qx - ax * qw, qy, qz - az * qw, c, 255); quads++; } px = qx; py = qy; pz = qz; pw = qw; } }
    }

    // ---- the crescent ----
    private static final int SECTIONS = 17; private static final double[][] RING = new double[SECTIONS][12]; private static final double[] MID = new double[SECTIONS * 3];
    /**
     * A blade of energy with a real edge: a lens in section, pale where it cuts and dark behind. {@code s}: along the cut; {@code o}: where its belly points. Both are unit and square to each other. {@code half}: half of its span. {@code cracks}: how many places already gave way.
     */
    static void crescent(double x, double y, double z, double[] s, double[] o, double half, double thin, int cracks, double away) {
        double nx = s[1] * o[2] - s[2] * o[1], ny = s[2] * o[0] - s[0] * o[2], nz = s[0] * o[1] - s[1] * o[0], rim = .035 + away * .0022;
        for (int i = 0; i < SECTIONS; i++) {
            double u = i / (SECTIONS - 1.0) * 2 - 1, belly = .74 * half * (1 - u * u), full = Math.pow(1 - Math.pow(Math.abs(u), 1.9), .85), crack = i == 5 && cracks > 0 || i == 11 && cracks > 1 || i == 8 && cracks > 2 ? .22 : 1, w = .40 * half * full * thin * crack, t = Math.max(.12 * half * Math.sqrt(full) * thin * crack, away * .0016 * full);
            double ex = x + s[0] * half * u + o[0] * belly, ey = y + s[1] * half * u + o[1] * belly, ez = z + s[2] * half * u + o[2] * belly, mx = ex - o[0] * w * .45, my = ey - o[1] * w * .45, mz = ez - o[2] * w * .45; double[] r = RING[i];
            r[0] = ex; r[1] = ey; r[2] = ez; r[3] = mx + nx * t; r[4] = my + ny * t; r[5] = mz + nz * t; r[6] = ex - o[0] * w; r[7] = ey - o[1] * w; r[8] = ez - o[2] * w; r[9] = mx - nx * t; r[10] = my - ny * t; r[11] = mz - nz * t; MID[i * 3] = mx; MID[i * 3 + 1] = my; MID[i * 3 + 2] = mz;
        }
        if (light) { for (int i = 0; i < SECTIONS; i++) set(i, MID[i * 3], MID[i * 3 + 1], MID[i * 3 + 2], .17 * half * (1 - Math.pow(Math.abs(i / (SECTIONS - 1.0) * 2 - 1), 2)) * thin); cord(SECTIONS, away); return; }
        int[] tone = {CORE, BODY, DEEP, SenkeiSwords.mix(BODY, DEEP, .45)};
        for (int i = 1; i < SECTIONS; i++) for (int f = 0; f < 4; f++) {
            int a = f * 3, b = (f + 1) % 4 * 3; double[] p = RING[i - 1], q = RING[i]; vertex(p[a], p[a + 1], p[a + 2], tone[f], 255); vertex(p[b], p[b + 1], p[b + 2], tone[(f + 1) % 4], 255); vertex(q[b], q[b + 1], q[b + 2], tone[(f + 1) % 4], 255); vertex(q[a], q[a + 1], q[a + 2], tone[f], 255); quads++;
            out(p, i - 1, a, rim); out(p, i - 1, b, rim); out(q, i, b, rim); out(q, i, a, rim); quads++; // the same shape, a little larger and behind: the outline
        }
    }
    private static void out(double[] r, int i, int a, double rim) {
        double mx = (r[0] + r[6]) / 2, my = (r[1] + r[7]) / 2, mz = (r[2] + r[8]) / 2, dx = r[a] - mx, dy = r[a + 1] - my, dz = r[a + 2] - mz, l = Math.sqrt(dx * dx + dy * dy + dz * dz), k = l < 1e-4 ? 0 : rim / l, x = r[a] + dx * k, y = r[a + 1] + dy * k, z = r[a + 2] + dz * k, back = 1 + .55 / Math.max(1, Math.sqrt(x * x + y * y + z * z)); vertex(x * back, y * back, z * back, DARK, 255);
    }
}
