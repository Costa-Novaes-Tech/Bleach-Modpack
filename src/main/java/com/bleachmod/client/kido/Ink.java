package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import java.util.Arrays;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.client.kido.SealedShow.clamp;
import static com.bleachmod.client.kido.SteelArts.out;

/**
 * The brush the sealed swords are drawn with: single hairs along a line, the thin edge of a blade, torn earth, pebbles and dust, and the floor under each of them. It began with {@link RyujinShow} and serves {@link NozarashiShow} too.
 * One picture at a time: who draws sets where he stands, how lit the place is and how much of the art is gone, and then asks for strokes. Places are (right, ahead, up) of who strikes.
 */
final class Ink {
    static final KidoMesh HAIR_FAR = KidoMesh.of("ry_hair_far"), EDGE = KidoMesh.of("ry_edge"), EDGE_FAR = KidoMesh.of("ry_edge_far"), PEBBLE = KidoMesh.of("ry_stone");
    static final KidoMesh HAIR = KidoMesh.of("ry_hair");
    private static final KidoMesh[] SPIKE = KidoMesh.of("ry_spike", 3); static final Rail R = new Rail();
    private Ink() { }

    static double ph(double t, double a, double b) { return clamp((t - a) / (b - a)); }
    static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    static double hash(int i, double k) { double v = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453; return v - Math.floor(v); }

    /** What one art finds in the world once and keeps: how high the floor is under each piece, how far each way is free, and the colour of the ground. */
    static class Floor {
        static final double UNKNOWN = -1e9; final double[] floor, free = new double[9]; int color = 0x8A8A8A;
        Floor(Vec3 from) { this(from, 96); }
        Floor(Vec3 from, int places) {
            floor = new double[places]; forget(); Arrays.fill(free, UNKNOWN);
            var at = BlockPos.containing(from.x, from.y - .2, from.z); var state = mc.level.getBlockState(at); if (state.isAir()) state = mc.level.getBlockState(at = at.below()); int c = state.getMapColor(mc.level, at).col; if (c != 0) color = c;
        }
        /** The floor is not what it was: look again. */
        void forget() { Arrays.fill(floor, UNKNOWN); }
    }

    /** Whatever is closer to the eyes than this gets thin in proportion. */ static double room = 2.4;
    /** The colours of the brush, and of the earth it lifts: each sword sets its own after {@link #begin}. */ static int dye = BRUSH, dirt = EARTH;
    /** What a hair is made of: one with more pieces for what goes around in a circle. Set back by {@link #begin}. */ static KidoMesh strand = HAIR;
    static boolean still; static int bits; static float partial; static Minecraft mc; static Vec3 cam;
    static void begin(Minecraft game, float at, double near_) { mc = game; room = near_; dye = BRUSH; dirt = EARTH; strand = HAIR; partial = at; cam = mc.gameRenderer.getMainCamera().getPosition(); still = VisualComfort.reducedMotion(); var p = mc.options.particles().get(); bits = p == ParticleStatus.ALL ? 3 : p == ParticleStatus.DECREASED ? 2 : 1; pinch = along = bendX = bendY = bendZ = near = 0; open = false; }
    /** Whether the picture is seen from inside this body; {@code through}: the one the QA camera stands in, or -1. */
    static boolean eyes(int entity, int through) { return through >= 0 ? through == entity : mc.player != null && mc.player.getId() == entity && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson(); }

    // ---- where he stands, and what is common ----
    static double ox, oy, oz, rx, rz, fx, fz, lit, gone, side; static boolean far, own; static Floor found;
    static void stand(double x, double y, double z, double yaw) { double q = Math.toRadians(yaw); ox = x; oy = y; oz = z; fx = -Math.sin(q); fz = Math.cos(q); rx = -fz * side; rz = fx * side; }
    static double wx(double r, double a) { return ox + rx * r + fx * a; }
    static double wz(double r, double a) { return oz + rz * r + fz * a; }
    static double light(double x, double y, double z) { return .40 + .60 * SealedArts.light(mc, x, y + .5, z); }
    /** The white border of a stroke keeps a little more of itself at night. */
    static double pale() { return Math.min(1, lit * 1.35); }
    static double thin(double x, double y, double z) { return Math.max(.08, Math.min(1, away(x, y, z) / room)); }
    /** Of so many pieces, how many these options and this distance leave. */
    static int some(int all) { return (int) Math.ceil(all * (far ? .5 : 1) * (still ? .45 : 1) * (bits == 3 ? 1 : .7)); }
    /** Dust and pebbles: none with the fewest particles. */
    static int loose(int all) { return bits < 2 ? 0 : some(all); }
    /** Which of {@code all} the i-th of a shorter list is, so that a shorter list still covers everything. */
    static int pick(int i, int n, int all) { return n >= all ? i : (int) ((i + .5) * all / n); }
    static double torn(double v) { return Math.max(v, gone * 1.02); }

    /** Height of the floor under a place, kept under that number; not a number where there is none. */
    static double floor(int slot, double x, double z) { double v = found.floor[slot]; return v != Floor.UNKNOWN ? v : (found.floor[slot] = SteelArts.floor(mc, x, oy, z)); }
    /** How far the air goes free from his chest at so many degrees to the left, up to seven blocks. */
    static double free(double degrees) {
        int slot = (int) Math.round((clamp((degrees + 80) / 160)) * 8); double v = found.free[slot]; if (v != Floor.UNKNOWN) return v; double q = Math.toRadians(slot * 20 - 80); var from = new Vec3(ox, oy + 1, oz); var to = new Vec3(wx(-Math.sin(q) * 7, Math.cos(q) * 7), oy + 1, wz(-Math.sin(q) * 7, Math.cos(q) * 7));
        var hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); return found.free[slot] = hit.getType() == HitResult.Type.MISS ? 7 : hit.getLocation().distanceTo(from);
    }

    // ---- the brush ----
    static final double[][] Q = new double[Rail.MOST][3]; static int n;
    static void pen() { n = 0; }
    static void to(double r, double a, double u) { world(wx(r, a), oy + u, wz(r, a)); }
    static void world(double x, double y, double z) { if (n < Q.length) { Q[n][0] = x; Q[n][1] = y; Q[n++][2] = z; } }
    static final int WHITE_ = 0, PAPER = 1, GREY = 2, BLACK = 3;
    /** One hair of the brush along the places given, always facing who looks. {@code lift}: blocks closer to the eyes. */
    static void hair(double size, int look, double torn, double lift) {
        if (n < 2 || (torn = torn(torn)) >= 1) return; if (plain()) { size *= less(torn); torn = 0; } R.clear(); for (int i = 0; i < n; i++) {
            double[] p = Q[i], a = Q[Math.max(0, i - 1)], b = Q[Math.min(n - 1, i + 1)]; double tx = b[0] - a[0], ty = b[1] - a[1], tz = b[2] - a[2], vx = cam.x - p[0], vy = cam.y - p[1], vz = cam.z - p[2], d = Math.max(.05, Math.sqrt(vx * vx + vy * vy + vz * vz)); vx /= d; vy /= d; vz /= d;
            double ux = ty * vz - tz * vy, uy = tz * vx - tx * vz, uz = tx * vy - ty * vx, l = Math.sqrt(ux * ux + uy * uy + uz * uz); if (l < 1e-6) { ux = 0; uy = 1; uz = 0; l = 1; } double k = Math.max(.08, Math.min(1, d / room)), w = size * k + (d > 8 ? (d - 8) * .0007 : 0); R.add(p[0] + vx * lift, p[1] + vy * lift, p[2] + vz * lift, w, w, k, ux / l, uy / l, uz / l, vx, vy, vz);
        }
        flat(far && strand == HAIR ? HAIR_FAR : strand, look, torn);
    }
    /** In plain colours a stroke has no fibres to lose, only whole pieces, like a dotted line: there it gets thinner instead. */
    static double less(double torn) { return Math.pow(1 - clamp(torn), .8); }
    static void flat(KidoMesh m, int look, double torn) { open = true; along(R); put(m, look == BLACK ? PEN : STEEL, dye, torn, n * .37 + Q[0][0] * .7, 0, look == WHITE_ ? 0 : look == PAPER ? -.45 : -1, look == WHITE_ ? pale() : lit, 0); open = false; }
    /** A hair that lies flat on something: {@code nx, ny, nz} is the way out of it, and it is that much off it. */
    static void laid(KidoMesh m, double size, int look, double torn, double nx, double ny, double nz, double off) {
        if (n < 2 || size <= 0 || (torn = torn(torn)) >= 1) return; if (plain()) { size *= less(torn); torn = 0; } R.clear(); for (int i = 0; i < n; i++) { double[] p = Q[i], a = Q[Math.max(0, i - 1)], b = Q[Math.min(n - 1, i + 1)]; double tx = b[0] - a[0], ty = b[1] - a[1], tz = b[2] - a[2], ux = ty * nz - tz * ny, uy = tz * nx - tx * nz, uz = tx * ny - ty * nx, l = Math.max(1e-6, Math.sqrt(ux * ux + uy * uy + uz * uz)), o = off + away(p[0], p[1], p[2]) * .0012; R.add(p[0] + nx * o, p[1] + ny * o, p[2] + nz * o, size, size, 1, ux / l, uy / l, uz / l, nx, ny, nz); } flat(m, look, torn);
    }
    /** The edge of the blade in the air, with its border of ink; {@code ux..}: out of the curve at each place is worked out from {@code cx..}, its middle. */
    static void edge(double size, double torn, double mx, double my, double mz, double sx, double sy, double sz) {
        if (n < 2 || (torn = torn(torn)) >= 1) return; if (plain()) { size *= less(torn); torn = 0; } R.clear(); double d = 0; for (int i = 0; i < n; i++) { double[] p = Q[i]; double ux = p[0] - mx, uy = p[1] - my, uz = p[2] - mz, l = Math.max(1e-6, Math.sqrt(ux * ux + uy * uy + uz * uz)), k = thin(p[0], p[1], p[2]), w = size * k; d = away(p[0], p[1], p[2]); R.add(p[0], p[1], p[2], w, w * .8, k, ux / l, uy / l, uz / l, sx, sy, sz); }
        along(R); var m = far ? EDGE_FAR : EDGE; put(m, STEEL, dye, torn, 0, 0, 0, pale(), 0); put(m, INK, dye, torn, 0, .016 + d * .0011, 0, lit, 0);
    }
    /** Of a wide dry stroke, hair i of so many: where it is across, from -1 to 1, and the part of the stroke it covers. */
    static double across, first, last; static int dryLook; static double dryWide;
    static void dry(int i, int many, int whole, double seed, double span, double inked) { across = -1 + 2 * (i + .5) / many + .5 * (hash(i, seed) - .5) / many; first = span * hash(i, seed + 1); last = 1 - span * .45 * hash(i, seed + 2); dryLook = hash(i, seed + 3) < inked ? BLACK : hash(i, seed + 4) < .7 ? WHITE_ : PAPER; dryWide = (.55 + .9 * hash(i, seed + 5)) / whole; }

    // ---- earth ----
    /** A torn blade of earth that stands up from the floor, white at the tip, and sinks. */
    static void spike(int i, double x, double y, double z, double dx, double dy, double dz, double tall, double wide, double age, double life) {
        if (age <= 0 || age >= life || Double.isNaN(y)) return; double g = out(age / 2.4), f = ph(age, 2.5, life), l = Math.sqrt(dx * dx + dy * dy + dz * dz), k = thin(x, y, z); dx /= l; dy /= l; dz /= l; dy -= .22 * (g + f * .8) * .5; tall *= g; double vx = cam.x - x, vz = cam.z - z, v = Math.max(.1, Math.sqrt(vx * vx + vz * vz)), ax = vz / v, az = -vx / v; wide *= 1.25 * (.6 + .4 * k) * (1 - .25 * f); double zx = dy * az, zy = dz * ax - dx * az, zz = -dy * ax, zl = Math.max(1e-6, Math.sqrt(zx * zx + zy * zy + zz * zz)) / wide;
        double torn = torn(Math.pow(f, 1.5)); if (plain()) { double left = less(torn); dx *= left; dy *= left; dz *= left; torn = 0; } at(x, y - .02, z); axes(dx * tall, dy * tall, dz * tall, ax * wide, 0, az * wide, zx / zl, zy / zl, zz / zl); var m = SPIKE[i % 3]; put(m, STEEL, dirt, torn, i * .37, 0, 0, lit, 0); if (torn < .75) put(m, INK, dirt, torn, i * .37, (.011 + away(x, y, z) * .0009) * (1 - f) * (.5 + .5 * k), 0, lit, 0);
    }
    /** A lump of dust cut out of paper: see {@link PaperDust}. */
    static void lump(int i, double x, double y, double z, double size, double age, double life) {
        if (age <= 0 || age >= life || Double.isNaN(y)) return; double f = age / life, g = 1 - Math.pow(1 - clamp(age / 4), 2), s = size * (.45 + .95 * g) * 1.15, k = away(x, y, z); if (k < 1) return; y += g * size * .7 + f * .25; double torn = torn(.20 + .80 * Math.pow(f, 1.25)), roll = (hash(i, 31) - .5) * .9; PaperDust.add(i, x, y, z, s * 1.05, roll, torn, ground);
    }
    static void pebble(int i, double x, double y, double z, double vx, double vz, double up, double size, double age, double life, double floor) {
        if (age <= 0 || age >= life || Double.isNaN(floor) || away(x, y, z) < 1.3) return; double run = still ? age * .4 : age, k = Math.min(1, (life - age) / 3); x += vx * run; z += vz * run; y = Math.max(floor + size * .5, y + up * run - .028 * run * run); boolean rests = y <= floor + size * .5 + 1e-4; double q = rests ? i : i + age * .5; at(x, y, z); aim(Math.cos(q) * Math.cos(i), Math.sin(q), Math.cos(q) * Math.sin(i), size * k, size * k * .8, i); put(PEBBLE, STEEL, KidoMaterial.STONE, torn(0), 0, 0, 0, lit, 0); put(PEBBLE, INK, KidoMaterial.STONE, torn(0), 0, .008 * k, 0, lit, 0);
    }
}
