package com.bleachmod.client.kido;

import com.bleachmod.common.visual.IceDragonPath;
import net.minecraft.client.Minecraft;
import org.joml.*;
import java.lang.Math;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.common.visual.IceDragonPath.*;

/**
 * Lays pieces of thick ice anywhere in the world, for what hangs from a body and for a dragon on any way: {@link DragonShow} does the same for the one of the Shikai, in the axes of its cast.
 * Places and directions are of the world, in blocks; a direction need not be of length 1 unless it says so.
 */
final class IceBrush {
    static final KidoMesh BODY = KidoMesh.of("ice_body"), /** For a short one, an arm: that of a whole dragon would be all rings there. */ LIMB = KidoMesh.of("bk_bone"), SKULL = KidoMesh.of("ice_skull"), JAW = KidoMesh.of("ice_jaw"), GULLET = KidoMesh.of("ice_gullet"), EYE = KidoMesh.of("ice_eye"), EYE_HOT = KidoMesh.of("ice_eye_hot"), EYE_INK = KidoMesh.of("ice_eye_ink"), STAIN = KidoMesh.of("ice_stain"), SPARKLE = KidoMesh.of("ice_spark"), CLOUD = KidoMesh.of("cloud"), SCUTE = KidoMesh.of("ice_scute");
    static final KidoMesh[] LEAF = KidoMesh.of("ice_leaf", 3), SPLINT = KidoMesh.of("ice_splint", 4), BLADE = KidoMesh.of("ice_blade", 2), CRYSTAL = KidoMesh.of("ice_crystal", 4), FLOE = KidoMesh.of("ice_floe", 5);
    /** Of the frame being drawn. {@code add}: heat of all. {@code white}: how white it may get. {@code time}: ticks, for what runs inside. */
    static double time, white = 1, add; static boolean far; /** No outlines at all. */ static boolean bare; /** What a body along a line is made of: cut ice, or ice that ran. */ static int skin = SHARD;
    private IceBrush() { }

    static double ink(double width, double away, double flash) { return width * Math.min(1, Math.max(.12, (away - .2) / 2.6)) * Math.max(0, 1 - 1.35 * flash) + (away > 6 ? (away - 6) * .0005 : 0) * (1 - flash); }
    /** What was placed last. {@code phase}: ticks its inside is ahead of the others, so that no two pieces show the same bands. */
    static void ice(KidoMesh m, int tint, double heat, double flash, double torn, double phase, double ink, double away) {
        flash = Math.min(flash, white); put(m, ICE, tint, torn, (time + phase) / 4, 0, (heat + add) / 2, flash, 0); if (torn < .3 && !far && !bare && ink > 0 && (ink = ink(ink, away, flash)) > .001) put(m, INK, tint, 0, 0, ink, 0, 1, 0);
    }
    static final double[] W = new double[9];
    /** Two directions across a way: W 0-2 is the way itself, of length 1, 3-5 and 6-8 the others. */
    static void across(double x, double y, double z, double ux, double uy, double uz) {
        double l = 1 / Math.max(1e-9, Math.sqrt(x * x + y * y + z * z)); x *= l; y *= l; z *= l; double ax = y * uz - z * uy, ay = z * ux - x * uz, az = x * uy - y * ux, m = Math.sqrt(ax * ax + ay * ay + az * az); if (m < .1) { ax = z; ay = 0; az = -x; m = Math.max(1e-6, Math.sqrt(x * x + z * z)); if (m < .1) { ax = 1; az = 0; m = 1; } }
        W[0] = x; W[1] = y; W[2] = z; W[3] = ax /= m; W[4] = ay /= m; W[5] = az /= m; W[6] = y * az - z * ay; W[7] = z * ax - x * az; W[8] = x * ay - y * ax;
    }
    /** A splinter, a blade or a crystal from a place along a way; {@code back} of its length is behind that place. */
    static void spike(KidoMesh m, double x, double y, double z, double wx, double wy, double wz, double length, double wide, double back, double roll, double heat, double flash, double torn, int seed, double ink) {
        if (length <= .002 || wide <= .0005) return; across(wx, wy, wz, .22, .97, .13); double c = Math.cos(roll), s = Math.sin(roll), off = away(x, y, z); if (near > 0 && off < near) return;
        at(x - W[0] * length * back, y - W[1] * length * back, z - W[2] * length * back); axes(W[0] * length, W[1] * length, W[2] * length, (W[3] * c + W[6] * s) * wide, (W[4] * c + W[7] * s) * wide, (W[5] * c + W[8] * s) * wide, (W[6] * c - W[3] * s) * wide, (W[7] * c - W[4] * s) * wide, (W[8] * c - W[5] * s) * wide); ice(m, skin, heat, flash, torn, chance(seed * 7L) * 60, ink, Math.max(0, off - length * .5));
    }
    /** A small cross of light. */
    static void sparkle(double x, double y, double z, double size, double power) { power *= clamp((away(x, y, z) - 1.6) / 4); if (power < .03) return; at(x, y, z); nearer(.15); face(size, size, 0); open = true; put(SPARKLE, FLAT_HALO, ICY, 0, 0, 0, 0, power, 0); open = false; }
    /** A puff of cold air that takes the light of the place. */
    static void puff(double x, double y, double z, double wide, double tall, double left, int seed, double lit) { left *= clamp((away(x, y, z) - 1.2) / 2.5); if (left < .03) return; at(x, y, z); face(wide, tall, 0); put(CLOUD, DUST, FROST, .92 - .84 * left, seed * .61 + time * .004, 0, 0, lit, 0); }

    // ---- what is long and bends: a tail, a neck, a whole dragon ----
    /** A line of places with two directions across each: filled by {@link #add} from the head end to the other, closed by {@link #close}, asked by {@link #at}. */
    static final class Spine {
        static final int MOST = 48; int n; final double[][] p = new double[MOST][3], t = new double[MOST][3], u = new double[MOST][3], v = new double[MOST][3]; final double[] r = new double[MOST], lit = new double[MOST], s = new double[MOST]; double length;
        void clear() { n = 0; }
        void add(double x, double y, double z, double radius, double light) { if (n >= MOST) return; p[n][0] = x; p[n][1] = y; p[n][2] = z; lit[n] = light; r[n++] = radius; }
        /** {@code ux, uy, uz}: where its back looks at the first place; from there it turns no more than the line does. */
        void close(double ux, double uy, double uz) {
            length = 0; for (int i = 0; i < n; i++) { double[] a = p[Math.max(0, i - 1)], b = p[Math.min(n - 1, i + 1)]; double x = b[0] - a[0], y = b[1] - a[1], z = b[2] - a[2], l = Math.max(1e-6, Math.sqrt(x * x + y * y + z * z)); t[i][0] = x /= l; t[i][1] = y /= l; t[i][2] = z /= l;
                if (i > 0) { double dx = p[i][0] - p[i - 1][0], dy = p[i][1] - p[i - 1][1], dz = p[i][2] - p[i - 1][2]; length += Math.sqrt(dx * dx + dy * dy + dz * dz); } s[i] = length;
                double d = ux * x + uy * y + uz * z; ux -= x * d; uy -= y * d; uz -= z * d; l = Math.sqrt(ux * ux + uy * uy + uz * uz); if (l < 1e-4) { ux = y; uy = z; uz = x; d = ux * x + uy * y + uz * z; ux -= x * d; uy -= y * d; uz -= z * d; l = Math.max(1e-6, Math.sqrt(ux * ux + uy * uy + uz * uz)); } u[i][0] = ux /= l; u[i][1] = uy /= l; u[i][2] = uz /= l; v[i][0] = y * uz - z * uy; v[i][1] = z * ux - x * uz; v[i][2] = x * uy - y * ux; }
        }
        /** At a distance from its first place: 0-2 the place, 3-5 along, 6-8 its back, 9-11 its side, 12 how thick, 13 how white. */
        void at(double b, double[] q) {
            b = Math.max(0, Math.min(length, b)); int i = 0; while (i < n - 2 && s[i + 1] < b) i++; int j = Math.min(n - 1, i + 1); double f = s[j] > s[i] ? (b - s[i]) / (s[j] - s[i]) : 0, g = 1 - f;
            for (int k = 0; k < 3; k++) { q[k] = p[i][k] * g + p[j][k] * f; q[3 + k] = t[i][k] * g + t[j][k] * f; q[6 + k] = u[i][k] * g + u[j][k] * f; q[9 + k] = v[i][k] * g + v[j][k] * f; } q[12] = r[i] * g + r[j] * f; q[13] = lit[i] * g + lit[j] * f;
        }
    }
    private static final Rail RAIL = new Rail(); private static final double[] Q = new double[14];
    private static final int[] ROWS = {24, -24, 60, -60, 97, -97, 134, -134}; private static final double[] SHIFT = {0, .5, .25, .75, .5, 0, .8, .3};
    /**
     * A body of ice along a line, laid with leaves and with a crest on its back. {@code scale}: blocks of a leaf where the body is as thick as half of that. {@code rows}: how many lines of leaves, 8 all around. {@code crest}: how high, in blocks; 0 none. {@code from}: where leaves begin.
     */
    static void serpent(Spine s, double scale, int rows, double crest, double from, int seed, double torn) {
        if (s.n < 2) return; RAIL.clear(); for (int i = 0; i < s.n; i++) { double lit = Math.min(white, s.lit[i]); RAIL.add(s.p[i][0], s.p[i][1], s.p[i][2], s.r[i], s.r[i], Math.max(.05, 1 - 1.35 * lit), s.u[i][0], s.u[i][1], s.u[i][2], s.v[i][0], s.v[i][1], s.v[i][2]); RAIL.lit[RAIL.n - 1] = (float) lit; }
        double old = near, thick = 0; for (int i = 0; i < s.n; i++) thick += s.r[i] / s.n; float all = .01F; var body = s.length < 1.6 ? LIMB : BODY; for (int i = 0; i < body.vertices; i++) all = Math.max(all, body.uv[i * 2]); wrapAlong = (float) Math.min(1, s.length * 1.1 / all); wrapAcross = (float) Math.min(1, thick * 2.2); along(RAIL); put(body, ICE, skin, torn, time / 4 + seed, 0, add / 2, 0, 0); if (!far && !bare && torn < .3) put(body, INK, skin, 0, 0, Math.min(.028, scale * .016), 0, 1, 0); near = old; wrapAlong = wrapAcross = 1;
        double step = scale * (far ? .40 : .245), bold = far ? 1.43 : 1; double[] q = Q;
        for (int k = 0; k < rows; k++) for (int i = 0, n = (int) (s.length / step); i < n; i++) {
            double b = from + (i + SHIFT[k]) * step; int sd = seed * 977 + k * 100 + i; if (b > s.length - step * .4) break; if (chance(sd * 11L) < .26) continue; s.at(b, q); double r = q[12], g = (.62 + .5 * chance(sd * 3L)) * Math.min(1.06, r / scale / .46 + .18) * scale * bold, a = Math.toRadians(ROWS[k] + 9 * (chance(sd) - .5)), ca = Math.cos(a), sa = Math.sin(a), lift = chance(sd * 5L);
            double nx = q[6] * ca + q[9] * sa, ny = q[7] * ca + q[10] * sa, nz = q[8] * ca + q[11] * sa, sx = q[9] * ca - q[6] * sa, sy = q[10] * ca - q[7] * sa, sz = q[11] * ca - q[8] * sa, x = q[0] + nx * r * .9, y = q[1] + ny * r * .9, z = q[2] + nz * r * .9, off = away(x, y, z); if (near > 0 && off < near) continue;
            at(x, y, z); axes(q[3] * .80 * g, q[4] * .80 * g, q[5] * .80 * g, nx * .17 * g, ny * .17 * g, nz * .17 * g, sx * .17 * g, sy * .17 * g, sz * .17 * g); ice(LEAF[lift > .82 ? 2 : sd & 1], skin, (chance(sd * 9L) > .40 ? .93 : .44) - (Math.abs(ROWS[k]) > 80 ? .14 : 0), q[13], torn, chance(sd * 7L) * 60, scale * .0065, off);
        }
        if (crest > 0) for (int i = 0, n = (int) (s.length / step / 1.15); i < n; i++) {
            double b = from + i * step * 1.15; if (b > s.length - .1 * scale) break; s.at(b, q); double r = q[12], h = crest * (.60 + .70 * Math.pow(chance(seed + i * 7L), 1.4)) * Math.min(1, r / scale / .30 + .25), w = .34 * (chance(seed + i * 3L) - .5);
            spike(i % 3 == 0 ? BLADE[i & 1] : SPLINT[i & 3], q[0] + q[6] * r * .8, q[1] + q[7] * r * .8, q[2] + q[8] * r * .8, q[3] * 1.25 + q[6] * .95 + q[9] * w, q[4] * 1.25 + q[7] * .95 + q[10] * w, q[5] * 1.25 + q[8] * .95 + q[11] * w, h, Math.min(.16 * scale, h * .17), .14, 0, .80, q[13], torn, seed + i + 500, scale * .0075);
        }
    }

    // ---- the head ----
    private static final double[][] MANE = new double[30][];
    static { for (int i = 0; i < 30; i++) { int row = i / 10, k = i % 10; double a = -2.6 + 5.2 * k / 9 + .14 * (chance(row * 50L + k) - .5), s = Math.sin(a), c = Math.cos(a); MANE[i] = new double[]{s * (.33 + .03 * row), -.28 - .25 * row, .01 + c * (c > 0 ? .30 : .22), s * (.55 - .11 * row), -1, c > 0 ? c * .40 : c * .42, (.66 + .27 * row) * (.72 + .5 * chance(row * 31L + k * 3L)), .115 + .055 * chance(row * 7L + k), (k + row) % 3 != 0 ? .92 : .55}; } }
    private static final Vector3d V = new Vector3d(), V2 = new Vector3d();
    private static void set(Matrix4d m) { at(m.m30(), m.m31(), m.m32()); axes(m.m00(), m.m01(), m.m02(), m.m10(), m.m11(), m.m12(), m.m20(), m.m21(), m.m22()); }
    /** {@code skull}: to the world, from its own axes: x to its right, y out of the muzzle, z up, and a length of 2.1 from the nape to the nose. {@code jaw}: how open, 0 to 1. {@code mane}: how long, 0 to 1. {@code eye}: how lit, 0 to 1. */
    static void head(Matrix4d skull, double jaw, double flash, double mane, double eye, double ink, int seed) {
        double size = skull.getScale(V).x, off = Math.max(0, away(skull.m30(), skull.m31(), skull.m32()) - .7 * size); var up = upper(jaw).mulLocal(skull); var low = lower(jaw).mulLocal(skull);
        set(up); ice(SKULL, skin, 0, flash, 0, seed, ink, off); if (eye > .02 && flash < .7) { open = true; put(EYE_INK, ICE, ICY_INK, 0, 0, 0, 0, 0, 0); put(EYE, ICE, ICY_EYE, 0, 0, 0, 0, (1 - eye) * .8, 0); if (eye > .5) put(EYE_HOT, ICE, ICY_HOT, 0, 0, 0, 0, 0, 0); open = false; }
        set(low); ice(JAW, skin, 0, flash, 0, seed + 9, ink, off);
        up.transformPosition(V.set(0, -.40, -.12)); low.transformPosition(V2.set(0, -.24, .02)).sub(V); double h = Math.max(1e-6, V2.length()); at(V.x, V.y, V.z); var x = up.transformDirection(new Vector3d(1, 0, 0)).normalize(); var n = new Vector3d(x).cross(V2).normalize(); open = true; axes(x.x * .24 * size, x.y * .24 * size, x.z * .24 * size, V2.x, V2.y, V2.z, n.x * .1, n.y * .1, n.z * .1); ice(GULLET, skin, 0, flash * .5, 0, 0, 0, off); open = false;
        for (int i = 0; i < 30; i++) { if (far && i % 2 != 0) continue; var m = MANE[i]; skull.transformPosition(V.set(m[0], m[1], m[2])); skull.transformDirection(V2.set(m[3] + .07 * Math.sin(time * .11 + i), m[4], m[5] + .04 * Math.sin(time * .09 + i * 2))); spike(BLADE[i & 1], V.x, V.y, V.z, V2.x, V2.y, V2.z, m[6] * size * mane, m[7] * size, .10, 0, m[8], flash, 0, seed + i + 200, ink * .45); }
        if (eye > .1 && flash < .5) for (int s = -1; s < 2; s += 2) { up.transformPosition(V.set(s * .30, .12, .16)); at(V.x, V.y, V.z); nearer(.05 * size); face(.30 * size, .17 * size, 0); open = true; put(STAIN, FLAT_HALO, RED, 0, 0, 0, 0, .55 * eye, 0); open = false; }
    }
}
