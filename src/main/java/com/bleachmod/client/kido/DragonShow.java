package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.kido.DragonArts.*;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.common.visual.IceDragonPath;
import com.bleachmod.common.visual.IceDragonPath.*;
import net.minecraft.client.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import java.lang.Math;
import java.util.*;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.client.kido.SteelArts.out;
import static com.bleachmod.common.visual.IceDragonPath.*;

/**
 * How the ice dragon of the Shikai looks, tick by tick (ch. 132 and -16, ep. 48 and 104): a stream of ice with long bands that run, laid with leaves, a mane of blades, red eyes; it bites, stops, whitens for a moment and comes apart in long splinters that still draw it, while points rise from the ground.
 * Numbers are those of the approved drawing: places are blocks from the feet of who cast (x right, y ahead, z up); pieces of the body are measured in units of {@link IceDragonPath#BIG} blocks. {@link Dragon#wx} and {@link Dragon#wz} take them to the world.
 */
final class DragonShow {
    private static final KidoMesh BODY = KidoMesh.of("dr_body"), SCUTE = KidoMesh.of("dr_scute"), SKULL = KidoMesh.of("dr_skull"), JAW = KidoMesh.of("dr_jaw"), GULLET = KidoMesh.of("ice_gullet"), EYE = KidoMesh.of("dr_eye"), EYE_HOT = KidoMesh.of("dr_eye_hot"), EYE_INK = KidoMesh.of("dr_eye_ink"), STAIN = KidoMesh.of("ice_stain"), SPARKLE = KidoMesh.of("ice_spark"), CLOUD = KidoMesh.of("cloud"), LINE = KidoMesh.of("line");
    private static final KidoMesh[] LEAF = KidoMesh.of("dr_leaf", 3), SPLINT = KidoMesh.of("dr_splint", 4), BLADE = KidoMesh.of("dr_blade", 2), CRYSTAL = KidoMesh.of("ice_crystal", 4), STUMP = KidoMesh.of("ice_stump", 2), FLOE = KidoMesh.of("ice_floe", 5);
    /** Farther than this only half of the small pieces are drawn, and farther than that nothing is. */
    private static final double FAR = 40, NOTHING = 110;
    private static final int RINGS = 48; private static final Rail R = new Rail(); private static final double[] Q = new double[14];
    private DragonShow() { }

    // ---- what is found out once ----
    private record Floe(double x, double y, double size, double tall, double edge, int i) { }
    private record Blade(double x, double y, double z, double dx, double dy, double dz, double length, double width, double heat, int seed) { }
    private record Splinter(double[] at, double[] way, double[] off, double length, double width, double b, int i) { }
    private record Point(double[] at, double[] way, double length, double width, double late, double end, int i) { }
    /** Of one dragon: the heights of its ground by half blocks, the plates that found a place, and what it broke into. */
    static final class Kept {
        final Map<Long, Double> ground = new HashMap<>(); final double[] plate = new double[FLOES.size()], room = new double[FLOES.size()]; int plates; List<Splinter> splinters; List<Point> crown; double[] base; int sounded; SimpleSoundInstance rush;
    }
    private static final List<Floe> FLOES = new ArrayList<>(); private static final List<Blade> MANE = new ArrayList<>();
    static {
        int i = 0; for (double y = 1.1; y < 16.2; y += .50) {
            double w = .95 + .55 * Math.pow(Math.sin(y * .75 + .6), 2) + .95 * smooth((y - 12.2) / 2.8), c = .30 * Math.sin(y * .75 + 2.2) - 1.15 * (1 - smooth((y - 1.5) / 6));
            for (double x = -w; x < w + .01; x += .62) { i++; double e = Math.abs(x) / (w + .1); if (chance(i * 37L) > .90 - .34 * e) continue; FLOES.add(new Floe(c + x + .30 * (chance(i * 3L) - .5), y + .34 * (chance(i * 5L) - .5), .28 + .34 * Math.pow(chance(i * 7L), 1.4), .016 + .040 * Math.pow(chance(i * 9L), 2), e, i)); }
        }
        double[][] rows = {{11, -.26, .36, .02, .62}, {13, -.50, .40, 0, .92}, {13, -.76, .42, -.02, 1.22}, {12, -1.02, .40, -.05, 1.18}};
        for (int r = 0; r < 4; r++) for (int k = 0; k < rows[r][0]; k++) {
            double a = -2.75 + 5.50 * k / (rows[r][0] - 1) + .10 * (chance(r * 50L + k) - .5), s = Math.sin(a), c = Math.cos(a), rise = c > 0 ? (.44 - .07 * r) * Math.min(1, Math.abs(s) * 1.1 + .30) : .45, l = rows[r][4] * (.70 + .55 * chance(r * 31L + k * 3L)) * (.45 < Math.abs(s) && c > .1 ? 1.10 : .85);
            MANE.add(new Blade(s * rows[r][2] * .92, rows[r][1], rows[r][3] + c * (c > 0 ? .31 : .24), s * (.52 - .10 * r), -1, c > 0 ? c * rise : c * .42, l, .105 + .055 * chance(r * 7L + k), (k + r) % 3 != 0 ? .92 : .55, r * 100 + k));
        }
    }

    // ---- one frame ----
    private static Minecraft mc; private static boolean still, far; private static int bits; private static double white, camX, camY, camZ;
    static void begin(Minecraft game, Vec3 cam) { mc = game; camX = cam.x; camY = cam.y; camZ = cam.z; still = VisualComfort.reducedMotion(); var p = mc.options.particles().get(); bits = p == ParticleStatus.ALL ? 3 : p == ParticleStatus.DECREASED ? 2 : 1; pinch = along = bendX = bendY = bendZ = 0; open = false; }
    /** Ice has a light of its own: it is a little dimmer at night, never dark. */
    static double shine(Vec3 cam) { return .88 + .12 * SealedArts.light(mc, cam.x, cam.y, cam.z); }
    private static boolean own(Dragon d) { return mc.player != null && mc.player.getId() == d.owner && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson(); }

    /** Whose eyes the picture is seen through, or -1. */
    private static int eyes() { return DragonArts.through >= 0 ? DragonArts.through : mc.getCameraEntity() != null && mc.options.getCameraType().isFirstPerson() ? mc.getCameraEntity().getId() : -1; }
    private static Dragon D; private static double time; /** No outlines on the dragon: who looks is inside it, where they are all there would be to see. */ private static boolean bare;
    static void draw(Dragon d, double t) {
        if (t < 0) return; D = d; time = t; double middle = away(d.wx(0, 7), d.from.y + 1, d.wz(0, 7)) - 8; if (middle > NOTHING) return; far = middle > FAR; boolean own = own(d), inside = DragonArts.through >= 0 || !own && mc.options.getCameraType().isFirstPerson(); var c = d.course; double ex = camX - d.from.x, ez = camZ - d.from.z; int eyes = eyes();
        // Nothing at all right before the eyes of others, and nothing white for who is in it or was caught by it: he would see only that. Who watches from outside sees it white.
        boolean within = inside && IceDragonPath.inside((-d.fz * ex + d.fx * ez) * d.side, d.fx * ex + d.fz * ez, camY - d.from.y, t, c), caught = inside && d.bites.stream().anyMatch(b -> b.target == eyes);
        near = inside ? 1.2 : 0; white = within || caught || VisualComfort.flash() < 1 ? .42 : 1; sounds(d, t);
        ground(t); if (t < c.end()) { near = inside && t < 15.6 ? .6 : near; bare = within; skin = WYRM; dragon(t, own); skin = SHARD; bare = false; near = inside ? 1.2 : 0; } else { skin = WYRM; shatter(t); skin = SHARD; crown(t); }
        for (int i = 0; i < d.bites.size(); i++) bite(d.bites.get(i), t, 31 + i * 40, d.bites.get(i).target == eyes);
        near = 0; open = false;
    }
    /** The cold air, apart: it takes light and gives none. */
    static void air(Dragon d, double t) { if (t < 0 || bits < 2) return; D = d; time = t; double middle = away(d.wx(0, 7), d.from.y + 1, d.wz(0, 7)) - 8; far = middle > FAR; if (middle < NOTHING) fog(t); }
    /** Lights along the body while it flies, and where it broke; they gather and burst with it. */
    static void lamps(Dragon d, double t) {
        if (t < 0 || !OwnLight.lights()) return; D = d; var c = d.course; double end = c.end();
        if (t < end) { var body = new Body(t, c, null); double k = Math.min(1, t / 2 + .3) * (1 + 1.3 * Math.min(white, light(t, 0, c))); for (int i = 0; i < 6; i++) { double b = .2 + i * 1.75; if (b >= body.length) break; body.at(b, Q); lamp(Q[0], Q[1], Q[2] + .15, i == 0 ? 7 : 5.5, (i == 0 ? 1.25 : .75) * k); } return; }
        if (d.cut || d.kept.base == null) return; double a = t - end, y = d.kept.base[1], up = d.kept.base[2]; lamp(0, y - .4, up + 1.7, 9, (white < 1 ? 1.6 : 3.4) * Math.exp(-a / 4.5) + .9 * (1 - phase(t, 40, 70))); lamp(0, y - 6, up + 1, 7, 1.6 * Math.exp(-a / 9));
    }
    private static void lamp(double x, double y, double z, double reach, double power) { OwnLight.lamp(wx(x, y), wy(z), wz(x, y), .561F, .816F, .925F, reach, power * (.60 + .40 * night())); }

    // ---- laying a piece ----
    private static double wx(double x, double y) { return D.wx(x, y); }
    private static double wy(double z) { return D.from.y + z; }
    private static double wz(double x, double y) { return D.wz(x, y); }
    private static double dx(double x, double y) { return -D.fz * x * D.side + D.fx * y; }
    private static double dz(double x, double y) { return D.fx * x * D.side + D.fz * y; }
    private static void place(double x, double y, double z) { at(wx(x, y), wy(z), wz(x, y)); }
    /** Three axes of the drawing, each with its length. */
    private static void turn(double ax, double ay, double az, double a, double bx, double by, double bz, double b, double cx, double cy, double cz, double c) { axes(dx(ax, ay) * a, az * a, dz(ax, ay) * a, dx(bx, by) * b, bz * b, dz(bx, by) * b, dx(cx, cy) * c, cz * c, dz(cx, cy) * c); }
    private static double ink(double width, double away, double flash) { return width * Math.min(1, Math.max(.12, (away - .2) / 2.6)) * Math.max(0, 1 - 1.35 * flash) + (away > 6 ? (away - 6) * .0005 : 0) * (1 - flash); }
    /** The crystal of the anime of today is darker than the ice this dragon was sculpted for: all of it goes so much down the scale, and its edges stay white. */ private static final double DEEPER = .30; /** Less for whom it comes at, who sees its shaded side: he would be in the dark; and not at all from inside it. */ private static double deeper() { return bare ? 0 : near > 0 ? .08 : DEEPER; }
    /** What the next pieces are made of: the dragon and what it breaks into are painted, what stands on the ground is cut crystal. */ private static int skin = SHARD; /** From inside it, and for whom it comes at, its shade is lighter. */ private static double lift() { return bare ? .30 : near > 0 ? .12 : 0; }
    /** {@code phase}: ticks its inside is ahead of the others, so that no two pieces show the same bands. */
    private static void ice(KidoMesh m, double heat, double flash, double torn, double phase, double ink, double away) {
        flash = Math.min(flash, white); put(m, ICE, skin, torn, (time + phase) / 4, 0, skin == WYRM ? (heat + lift()) / 2 : (heat * .90 - deeper()) / 2, flash, 0); if (torn < .3 && !far && !bare && (ink = ink(ink, away, flash)) > .001) put(m, INK, skin, 0, 0, ink, 0, 1, 0);
    }
    private static final double[] W = new double[9];
    /** Two directions across a way: W 0-2 is the way itself, 3-5 and 6-8 the others. */
    private static void across(double x, double y, double z, double ux, double uy, double uz) {
        double l = 1 / Math.max(1e-9, Math.sqrt(x * x + y * y + z * z)); x *= l; y *= l; z *= l; double ax = y * uz - z * uy, ay = z * ux - x * uz, az = x * uy - y * ux, m = Math.sqrt(ax * ax + ay * ay + az * az); if (m < .1) { ax = 0; ay = z; az = -y; m = Math.max(1e-6, Math.sqrt(y * y + z * z)); }
        W[0] = x; W[1] = y; W[2] = z; W[3] = ax /= m; W[4] = ay /= m; W[5] = az /= m; W[6] = y * az - z * ay; W[7] = z * ax - x * az; W[8] = x * ay - y * ax;
    }
    /** A long splinter around a place: {@code back} of its length is behind it. */
    private static void splinter(KidoMesh m, double x, double y, double z, double wx, double wy, double wz, double length, double width, double back, double roll, double heat, double flash, double torn, int seed, double ink) {
        across(wx, wy, wz, .13, .22, .97); double c = Math.cos(roll), s = Math.sin(roll); place(x - W[0] * length * back, y - W[1] * length * back, z - W[2] * length * back); double off = away(D.wx(x, y), wy(z), D.wz(x, y)); if (near > 0 && off < near) return;
        turn(W[0], W[1], W[2], length, W[3] * c + W[6] * s, W[4] * c + W[7] * s, W[5] * c + W[8] * s, width, W[6] * c - W[3] * s, W[7] * c - W[4] * s, W[8] * c - W[5] * s, width); ice(m, heat, flash, torn, chance(seed * 7L) * 60, ink, Math.max(0, off - length * .5));
    }
    private static void crystal(KidoMesh m, double x, double y, double z, double wx, double wy, double wz, double length, double width, double heat, double flash, double torn, int seed, double ink) {
        across(wx, wy, wz, .11, .97, .2); double q = chance(seed * 31L) * 6.2832, c = Math.cos(q), s = Math.sin(q), off = away(D.wx(x, y), wy(z), D.wz(x, y)); place(x, y, z);
        turn(W[0], W[1], W[2], length, W[3] * c + W[6] * s, W[4] * c + W[7] * s, W[5] * c + W[8] * s, width, W[6] * c - W[3] * s, W[7] * c - W[4] * s, W[8] * c - W[5] * s, width); ice(m, heat, flash, torn, chance(seed * 7L) * 60, ink, Math.max(0, off - length * .5));
    }

    // ---- the dragon ----
    private static final int[] ROWS = {24, -24, 60, -60, 97, -97, 134, -134}; private static final double[] SHIFT = {0, .5, .25, .75, .5, 0, .8, .3};
    private static void dragon(double t, boolean own) {
        var c = D.course; Vector3d eye = null; if (own) { double x = camX - D.from.x, z = camZ - D.from.z; eye = new Vector3d((-D.fz * x + D.fx * z) * D.side, D.fx * x + D.fz * z, camY - D.from.y); }
        var body = new Body(t, c, eye); double halo = 1 - .5 * night(), dim = dim(t, c), length = body.length; double[] q = Q; R.clear();
        for (int i = 0; i < RINGS; i++) { double b = LENGTH * i / (RINGS - 1); body.at(Math.min(b, length), q); double w = b > length ? .0005 : q[12], lit = Math.min(white, light(t, b, c)); R.add(wx(q[0], q[1]), wy(q[2]), wz(q[0], q[1]), w, w, q[13] * Math.max(.05, 1 - 1.35 * lit), dx(q[6], q[7]), q[8], dz(q[6], q[7]), dx(q[9], q[10]), q[11], dz(q[9], q[10])); R.lit[R.n - 1] = (float) lit; }
        along(R); put(BODY, ICE, WYRM, 0, t / 4, 0, (dim + lift()) / 2, 0, 0); if (!far && !bare) put(BODY, INK, WYRM, 0, 0, .018, 0, 1, 0); if (!bare) put(BODY, HALO, ICY, 0, 0, .14, 0, .46 * halo, 0);
        double step = far ? .70 : .44, bold = far ? 1.43 : 1;
        for (int k = 0; k < ROWS.length; k++) for (int i = 0, n = (int) (LENGTH / step); i < n; i++) { // leaves, from the head to the tail
            double b = .10 + (i + SHIFT[k]) * step; int sd = k * 100 + i; if (b > length - .15) break; if (chance(sd * 11L) < (Math.abs(ROWS[k]) > 120 ? .70 : .22)) continue; body.at(b, q); double r = q[12], g = (.62 + .5 * chance(sd * 3L)) * Math.min(1.06, r / BIG / .46 + .18) * (.30 + .70 * q[13]) * BIG * bold, lift = chance(sd * 5L), a = Math.toRadians(ROWS[k] + 9 * (chance(sd) - .5)), ca = Math.cos(a), sa = Math.sin(a); boolean side = Math.abs(ROWS[k]) > 80;
            double nx = q[6] * ca + q[9] * sa, ny = q[7] * ca + q[10] * sa, nz = q[8] * ca + q[11] * sa, sx = q[9] * ca - q[6] * sa, sy = q[10] * ca - q[7] * sa, sz = q[11] * ca - q[8] * sa, x = q[0] + nx * r * .9, y = q[1] + ny * r * .9, z = q[2] + nz * r * .9; if (near > 0 && away(wx(x, y), wy(z), wz(x, y)) < near) continue; place(x, y, z);
            turn(q[3], q[4], q[5], .80 * g, nx, ny, nz, .170 * g, sx, sy, sz, .170 * g); ice(LEAF[lift > .82 ? 2 : sd & 1], (chance(sd * 9L) > .40 ? .80 : .50) - (side ? .10 : 0) + dim, light(t, b, c), 0, chance(sd * 7L) * 60, .009, away(wx(x, y), wy(z), wz(x, y)));
        }
        for (int i = 0, n = (int) (LENGTH / step); i < n; i++) { // the crest
            double b = .25 + i * step; if (b > length - .2) break; body.at(b, q); double r = q[12] / BIG, h = (.15 + .10 * Math.pow(chance(i * 7L), 1.5)) * Math.min(1.1, r / .44 + .12) * BIG, lean = .10 * (chance(i) - .5) * q[12], w = .3 * (chance(i * 3L) - .5);
            splinter(SPLINT[i & 3], q[0] + q[6] * q[12] * .8 + q[9] * lean, q[1] + q[7] * q[12] * .8 + q[10] * lean, q[2] + q[8] * q[12] * .8 + q[11] * lean, q[3] * 1.5 + q[6] * .72 + q[9] * w, q[4] * 1.5 + q[7] * .72 + q[10] * w, q[5] * 1.5 + q[8] * .72 + q[11] * w, h * 2.3 * q[13], .075 * Math.min(1, r / .3) * BIG * q[13], .22, 0, .78 + dim, light(t, b, c), 0, i + 500, .014);
        }
        double plate = far ? .6 : .34; for (int i = 0, n = (int) (LENGTH * .82 / plate); i < n; i++) { // plates in V under it, as in the portrait of ch. -16
            double b = .30 + i * plate; if (b > length - .3) break; body.at(b, q); double r = q[12], l = BIG * Math.min(1, r / BIG / .3) * plate / .34; place(q[0], q[1], q[2]); turn(q[3], q[4], q[5], l, q[6], q[7], q[8], r, q[9], q[10], q[11], r); ice(SCUTE, dim, light(t, b, c), 0, b * 5, .014, away(wx(q[0], q[1]), wy(q[2]), wz(q[0], q[1])));
        }
        for (int i = 0; i < 11; i++) { // blocks of ice caught in the stream
            double b = 1.0 + i * .74 + .3 * chance(i); if (b > length - .8) break; body.at(b, q); if (q[13] <= .75) continue; double a = Math.toRadians((chance(i * 7L) - .5) * 210), ca = Math.cos(a), sa = Math.sin(a), nx = q[6] * ca + q[9] * sa, ny = q[7] * ca + q[10] * sa, nz = q[8] * ca + q[11] * sa, r = q[12] * .72, l = chance(i * 5L) - .2;
            crystal(CRYSTAL[i & 1], q[0] + nx * r - q[3] * .18, q[1] + ny * r - q[4] * .18, q[2] + nz * r - q[5] * .18, nx * .75 + q[3] * l, ny * .75 + q[4] * l, nz * .75 + q[5] * l, (.34 + .22 * chance(i * 3L)) * BIG, .12 * BIG * Math.min(1, q[12] / BIG / .3), 1, light(t, b, c), 0, i + 40, .017);
        }
        head(body, t, eye, halo, dim); if (!far) for (int side = -1; side < 2; side += 2) thread(body, t, side);
        if (!OwnLight.lights()) stains(body, t, c); // where light falls by itself there is no need to paint it on the ground
    }
    private static final Vector3d V = new Vector3d(), V2 = new Vector3d();
    private static void set(Matrix4d m) { place(m.m30(), m.m31(), m.m32()); turn(m.m00(), m.m01(), m.m02(), 1, m.m10(), m.m11(), m.m12(), 1, m.m20(), m.m21(), m.m22(), 1); }
    private static void head(Body body, double t, Vector3d eye, double halo, double dim) {
        var c = D.course; var skull = skull(t, c); double open = jaw(t, D.snaps, D.bites.size(), c), flash = light(t, 0, c), size = skull.getScale(V).x, away = Math.max(0, away(wx(skull.m30(), skull.m31()), wy(skull.m32()), wz(skull.m30(), skull.m31())) - 1.2);
        var up = upper(open).mulLocal(skull); var low = lower(open).mulLocal(skull); set(up); if (bare) { halo = 0; dim += .55; } ice(SKULL, dim, flash, 0, 0, .020, away); put(SKULL, HALO, ICY, 0, 0, .12, 0, .52 * halo, 0); double hide = Math.min(white, flash) * .9;
        KidoMaterial.open = true; put(EYE_INK, ICE, ICY_INK, 0, 0, 0, 0, 0, 0); if (hide < .6) { put(EYE, ICE, ICY_EYE, 0, 0, 0, 0, 0, 0); put(EYE_HOT, ICE, ICY_HOT, 0, 0, 0, 0, 0, 0); } KidoMaterial.open = false;
        set(low); ice(JAW, dim, flash, 0, 9, .020, away); put(JAW, HALO, ICY, 0, 0, .10, 0, .45 * halo, 0);
        up.transformPosition(V.set(0, -.40, -.12)); low.transformPosition(V2.set(0, -.24, .02)).sub(V); double h = V2.length(); place(V.x, V.y, V.z); var x = up.transformDirection(new Vector3d(1, 0, 0)).normalize(); var n = new Vector3d(x).cross(V2).normalize();
        KidoMaterial.open = true; turn(x.x, x.y, x.z, .24 * size, V2.x / h, V2.y / h, V2.z / h, h, n.x, n.y, n.z, .1); ice(GULLET, dim - .5, flash * .5, 0, 0, 0, away); KidoMaterial.open = false;
        // The mane is short while it is by the eyes of who sent it, and leaves its middle free: he looks through it.
        double left = eye == null ? 1 : Math.max(.28, Math.min(1, (V.set(skull.m30(), skull.m31(), skull.m32()).distance(eye) - 1.2) / 6.5)), at = Math.min(t, c.stop());
        for (var m : MANE) { if (far && m.seed % 2 != 0) continue; double sway = still ? 0 : .10 * Math.sin(at * .9 + m.seed * .7); skull.transformPosition(V.set(m.x, m.y, m.z)); skull.transformDirection(V2.set(m.dx + sway, m.dy, m.dz + sway * .5)); splinter(BLADE[m.seed & 1], V.x, V.y, V.z, V2.x, V2.y, V2.z, m.length * size * left, m.width * size * (.4 + .6 * left) * (far ? 1.5 : 1), .10, 0, m.heat + dim, flash, 0, m.seed + 200, .014); }
        double by = night(), calm = 1 - Math.min(1, hide * 1.6); for (int s = -1; s < 2; s += 2) { up.transformPosition(V.set(s * .30, .12, .16)); place(V.x, V.y, V.z); nearer(.08); face(.42, .24, 0); KidoMaterial.open = true; put(STAIN, FLAT_HALO, RED, 0, 0, 0, 0, (.45 + .35 * by) * calm, 0); }
        // Light at the bottom of the throat.
        if (bare) { KidoMaterial.open = false; return; } up.transformPosition(V.set(0, -.12, -.16)); place(V.x, V.y, V.z); face(.62 * size * .85, .62 * size * .85, 0); put(STAIN, FLAT_HALO, ICY, 0, 0, 0, 0, Math.min(1, .20 + .5 * Math.min(white, flash)), 0); KidoMaterial.open = false;
    }
    /** The two threads of light that leave the muzzle and follow the body (ep. 48). */
    private static void thread(Body body, double t, int side) {
        if (body.length < 2.4) return; var m = upper(jaw(t, D.snaps, D.bites.size(), D.course)).mulLocal(skull(t, D.course)); m.transformPosition(V.set(side * .17, .60, -.02)); int n = 40; double[] q = Q; double[][] p = new double[n][3];
        for (int i = 0; i < n; i++) { double u = i / (n - 1.0), b = u * Math.min(3.4, body.length - .6); body.at(b, q); double a = side * (1.25 + .40 * Math.sin(b * 1.3 - Math.min(t, D.course.stop()) * .9)), r = q[12] + (.10 + .16 * Math.sin(u * 3.1)) * BIG, w = Math.exp(-u * 7), ca = Math.cos(a) * r, sa = Math.sin(a) * r; p[i][0] = (q[0] + q[6] * ca + q[9] * sa) * (1 - w) + (V.x + side * u * .9) * w; p[i][1] = (q[1] + q[7] * ca + q[10] * sa) * (1 - w) + (V.y - u * 1.85) * w; p[i][2] = (q[2] + q[8] * ca + q[11] * sa) * (1 - w) + (V.z + u * .37) * w; }
        R.clear(); for (int i = 0; i < n; i++) { double u = i / (n - 1.0); double[] a = p[Math.max(0, i - 1)], b = p[Math.min(n - 1, i + 1)]; double x = wx(p[i][0], p[i][1]), y = wy(p[i][2]), z = wz(p[i][0], p[i][1]), off = clamp((away(x, y, z) - 2.2) / 4), w = .019 * Math.sin(.35 + u * 2.75) * off; across(b[0] - a[0], b[1] - a[1], b[2] - a[2], 0, 0, 1); R.add(x, y, z, w, w, off, dx(W[3], W[4]), W[5], dz(W[3], W[4]), dx(W[6], W[7]), W[8], dz(W[6], W[7])); }
        along(R); put(LINE, STEEL, FROST, 0, 0, 0, .3, 1, 0); put(LINE, HALO, FROST, 0, 0, .08, 0, .45 * (still ? .6 : 1), 0);
    }
    /** Its light on the ground: it dies before its border, so it is never a ring. */
    private static void stains(Body body, double t, Course c) {
        double[][] all = {{.1, 2.6, .34}, {1.7, 2.6, .30}, {3.4, 2.4, .26}, {5.2, 2.1, .20}, {7, 1.7, .14}}; double k = (.55 + .45 * night()) * Math.min(1, t / 1.5 + .4), lit = Math.min(white, light(t, 0, c));
        for (var s : all) if (s[0] < body.length) { body.at(s[0], Q); stain(Q[0], Q[1], s[1], (s[2] + (s[0] < 3 ? .30 * lit : 0)) * k); }
    }
    private static void stain(double x, double y, double size, double power) { double h = level(x, y); if (Double.isNaN(h) || Math.abs(level(x + size * .5, y) - h) > .1 || Math.abs(level(x - size * .5, y) - h) > .1 || Math.abs(level(x, y + size * .6) - h) > .1) return; place(x, y, h + .022); turn(1, 0, 0, size, 0, 1, 0, size * 1.35, 0, 0, 1, 1); open = true; put(STAIN, FLAT_HALO, ICY, 0, 0, 0, 0, power, 0); open = false; }
    static double night() { return 1 - SealedArts.light(mc, camX, camY, camZ); }

    // ---- what it leaves on the ground ----
    /** Height of the ground there, from the feet of who cast, looked up once for each half block; not a number where there is none. */
    private static double level(double x, double y) {
        double px = wx(x, y), pz = wz(x, y); long a = (long) Math.floor(px * 2), b = (long) Math.floor(pz * 2); return D.kept.ground.computeIfAbsent(a << 32 ^ b & 0xFFFFFFFFL, k -> SteelArts.floor(mc, a / 2.0 + .25, D.from.y, b / 2.0 + .25) - D.from.y);
    }
    /** Ice runs under the dragon and only as far as it went: plates that lean on one another, thin at the border, where some break upward. A plate that would hang from a step gets smaller, or is not there. */
    private static void ground(double t) {
        var kept = D.kept; double went = START + Math.min(travelled(D.course.stop()), RUN) + 1.1; if (D.wall != null) went = Math.min(went, START + D.course.stop() * SPEED - .1);
        for (int k = 0; k < FLOES.size(); k++) {
            var f = FLOES.get(k); double a = t - (f.y - START) / SPEED - .6 - 1.3 * f.edge; if (a < 0 || f.y > went || far && f.i % 2 != 0) continue; int i = f.i; double gone = phase(t, 46 + 22 * (1 - f.edge) + 6 * chance(i * 11L), 60 + 24 * (1 - f.edge) + 6 * chance(i * 11L)); if (gone >= 1) continue;
            if (k >= kept.plates) { for (int j = kept.plates; j <= k; j++) { var o = FLOES.get(j); double h = level(o.x, o.y); kept.plate[j] = h; kept.room[j] = Double.isNaN(h) ? 0 : fits(o, h, 1) ? 1 : fits(o, h, .5) ? .5 : 0; } kept.plates = k + 1; }
            double room = kept.room[k], h = kept.plate[k]; if (room <= 0) continue; double g = out(a / 2.4), size = f.size * (.3 + .7 * g) * room * (far ? 1.35 : 1), tall = Math.max(.012, f.tall * g * (1 - .8 * gone)), flash = .85 * Math.exp(-a / 1.6), turn = (chance(i * 41L) - .5) * .9, c = Math.cos(turn), s = Math.sin(turn);
            place(f.x, f.y, h + .004); turn(s, c, 0, size, 0, 0, 1, tall, c, -s, 0, size); ice(FLOE[i % 5], 0, flash, 1.2 * gone, chance(i * 7L) * 60, .010, away(wx(f.x, f.y), wy(h), wz(f.x, f.y)));
            if (f.edge > .58 && i % 5 < 3 && a > .8 && room == 1) { double way = f.x > 0 ? 1 : -1, g2 = out((a - .8) / 2) * (1 - gone); crystal(CRYSTAL[i & 1], f.x + way * .10, f.y, h - .02, way * (.55 + .4 * chance(i * 23L)), .85, .9, (.34 + .85 * Math.pow(chance(i * 25L), 1.6)) * g2 + .001, .085 + .065 * chance(i * 27L), .8, flash, 1.1 * gone, i + 900, .009); }
        }
    }
    private static boolean fits(Floe f, double h, double k) { double r = f.size * k; for (int j = 0; j < 4; j++) { double o = level(f.x + (j == 0 ? r : j == 1 ? -r : 0), f.y + (j == 2 ? r * 1.3 : j == 3 ? -r * 1.3 : 0)); if (!(Math.abs(o - h) < .1)) return false; } return true; }

    // ---- it breaks ----
    /** What it turns into: long splinters that still draw its body for a moment (ep. 104). */
    private static List<Splinter> splinters() {
        var c = D.course; double at = c.end() - .01; var body = new Body(at, c, null); var all = new ArrayList<Splinter>(); int i = 0; double[] q = new double[14];
        for (double b = 0; b < body.length; b += .16) { body.at(b, q); double r = q[12] / BIG; for (int k = 0, n = r > .3 ? 4 : 2; k < n; k++, i++) { double a = 6.2832 * chance(i * 3L + 1), ca = Math.cos(a), sa = Math.sin(a), l = .25 * (chance(i * 7L) - .2), o = q[12] * (.35 + .65 * chance(i * 5L)); double[] off = {q[6] * ca + q[9] * sa, q[7] * ca + q[10] * sa, q[8] * ca + q[11] * sa}; all.add(new Splinter(new double[]{q[0] + off[0] * o, q[1] + off[1] * o, q[2] + off[2] * o}, unit(off[0] * l - q[3], off[1] * l - q[4], off[2] * l - q[5]), off, (.34 + .75 * Math.pow(chance(i * 11L), 1.5)) * Math.min(1, r / .4 + .25) * BIG, (.050 + .075 * chance(i * 13L)) * Math.min(1, r / .4 + .2) * BIG, b, i)); } }
        var m = skull(at, c); double size = m.getScale(V).x; for (var h : MANE) { m.transformPosition(V.set(h.x, h.y, h.z)); m.transformDirection(V2.set(h.dx, h.dy, h.dz)); all.add(new Splinter(new double[]{V.x, V.y - .55, V.z}, unit(V2.x, V2.y, V2.z), unit(h.dx, .1, h.dz), h.length * .8 * size, h.width * size, 0, i++)); }
        for (int k = 0; k < 26; k++) { double x = (chance(k) - .5) * .6, y = (chance(k * 3L) - .4) * 1.1, z = (chance(k * 5L) - .5) * .7; m.transformPosition(V.set(x, y, z)); all.add(new Splinter(new double[]{V.x, V.y, V.z}, unit(x, y + .3, z + .1), unit(x, y, z + .01), (.28 + .4 * chance(k * 7L)) * BIG, .09 * BIG, 0, i++)); }
        return all;
    }
    private static double[] unit(double x, double y, double z) { double l = 1 / Math.max(1e-9, Math.sqrt(x * x + y * y + z * z)); return new double[]{x * l, y * l, z * l}; }
    private static void shatter(double t) {
        var kept = D.kept; if (kept.splinters == null) kept.splinters = splinters(); double a = t - D.course.end(), keep = bits < 2 ? .30 : still || far ? .45 : 1; if (a > 42) return;
        for (var s : kept.splinters) {
            int i = s.i; if (keep < 1 && chance(i * 19L) > keep) continue; double life = (bits < 2 ? 6 : 15 + 21 * chance(i * 23L) + s.b * .5); if (a > life) continue; double run = (1 - Math.exp(-a * .34)) / .34 * BIG * (still ? .5 : 1), by = Math.exp(-s.b / 1.6), v = (.055 + .10 * chance(i * 29L)) * (1 + 1.3 * by), fall = Math.max(0, a - 2.2 - 3 * chance(i * 37L));
            double x = s.at[0] + s.off[0] * v * run, y = s.at[1] + (s.off[1] * v + .05 + .10 * by) * run, z = s.at[2] + (s.off[2] * v + .030 * chance(i * 31L)) * run - .0231 * fall * fall, h = fall > 0 ? level(x, y) : Double.NaN; boolean lies = z < h + .055; if (lies) z = h + .055;
            double turn = still ? 0 : (chance(i * 41L) - .5) * .42 * (lies ? Math.min(a, 9) : a); double[] w = spin(s.way, unit(s.off[1] * s.way[2] - s.off[2] * s.way[1] + .01, s.off[2] * s.way[0] - s.off[0] * s.way[2] + .02, s.off[0] * s.way[1] - s.off[1] * s.way[0] + .03), turn); if (lies) w[2] *= .15;
            double g = 1 - smooth((a - life + 7) / 7), flash = .90 * Math.exp(-a / 1.5); splinter(SPLINT[i & 3], x, y, z, w[0], w[1], w[2], s.length * (.45 + .55 * g), s.width * g + .001, .4, i + (still ? 0 : a * .06), .62 + .42 * chance(i * 43L), flash, .55 * (1 - g), i, .014);
        }
        if (D.cut || D.wall != null && D.course.stop() < 6) return; double k = .55 + .45 * night(); if (Double.isNaN(D.kept.base == null ? Double.NaN : D.kept.base[2])) return; if (D.wall == null && !OwnLight.lights()) stain(D.kept.base[0], D.kept.base[1], 4.4, .62 * k * Math.exp(-a / 5));
        if (!still && bits > 1 && !far) for (int i = 0; i < 12; i++) { var s = kept.splinters.get(i * 23 % kept.splinters.size()); double q = (a - 1.6 - 5 * chance(i * 3L)) / 1.1; sparkle(s.at[0] + s.off[0] * .3, s.at[1] + s.off[1] * .3, s.at[2] + s.off[2] * .3, .42 + .3 * chance(i), .9 * Math.exp(-q * q)); }
    }
    private static double[] spin(double[] v, double[] n, double a) { double c = Math.cos(a), s = Math.sin(a), d = (v[0] * n[0] + v[1] * n[1] + v[2] * n[2]) * (1 - c); return new double[]{v[0] * c + (n[1] * v[2] - n[2] * v[1]) * s + n[0] * d, v[1] * c + (n[2] * v[0] - n[0] * v[2]) * s + n[1] * d, v[2] * c + (n[0] * v[1] - n[1] * v[0]) * s + n[2] * d}; }
    /** A small cross of light on the ice. */
    private static void sparkle(double x, double y, double z, double size, double power) { double px = wx(x, y), py = wy(z), pz = wz(x, y); power *= clamp((away(px, py, pz) - 2.5) / 5); if (power < .03) return; at(px, py, pz); nearer(.15); face(size, size, 0); open = true; put(SPARKLE, FLAT_HALO, ICY, 0, 0, 0, 0, power, 0); open = false; }

    /** Where it broke the ground opens into points, and they branch; before a wall they come out of the wall. In the air there is nothing to come out of. */
    private static void crown(double t) {
        var kept = D.kept; if (kept.crown == null) { kept.crown = new ArrayList<>(); if (!D.cut) root(); } double a0 = t - D.course.end();
        for (var p : kept.crown) {
            int i = p.i; if (far && i % 3 == 2) continue; double a = a0 - p.late; if (a < 0) continue; double g = Math.min(1, a / 1.5), end = p.end - BREAK, flash = Math.max(.95 * Math.exp(-a / 1.7), .35 * Math.exp(-Math.pow((a0 - end + 1.2) / .7, 2))), cut = .48; g = (1 - Math.pow(1 - g, 3)) * (1 + .12 * Math.sin(Math.PI * clamp((a - 1) / 2.5))); double[] d = p.way, o = p.at; double l = p.length;
            if (a0 < end) {
                crystal(CRYSTAL[2 + i % 2], o[0], o[1], o[2], d[0], d[1], d[2], l * g, p.width, .70, flash, 0, i + 300, .016); put(CRYSTAL[2 + i % 2], HALO, ICY, 0, 0, .08, 0, .40 * (1 - .5 * night()), 0);
                for (int j = 0, n = l > 2.4 ? 2 : i % 2; j < n; j++) { across(d[0], d[1], d[2], .2, .1, 1); double q = 6.28 * chance(i * 19L + j), c = Math.cos(q) * .8, s = Math.sin(q) * .8, h = l * g * (.30 + .22 * j + .1 * chance(i * 17L + j)), bx = d[0] * .75 + W[3] * c + W[6] * s, by = d[1] * .75 + W[4] * c + W[7] * s, bz = d[2] * .75 + W[5] * c + W[8] * s; crystal(CRYSTAL[j & 1], o[0] + d[0] * h, o[1] + d[1] * h, o[2] + d[2] * h, bx, by, bz, l * (.40 - .07 * j) * out((a - .9 - .4 * j) / 1.8) + .001, p.width * .48, .86, flash, 0, i * 7 + j + 400, .011); }
                continue;
            }
            double b = a0 - end, gone = phase(b, 5 + 6 * chance(i * 21L), 17 + 8 * chance(i * 21L)); if (gone < 1) crystal(STUMP[i % 2], o[0], o[1], o[2], d[0], d[1], d[2], l, p.width * (1 - .25 * gone), .70, 0, 1.2 * gone, i + 300, .014); // it cracks where it is thin: the top falls in pieces, the foot goes last
            for (int j = 0, n = bits < 2 ? 0 : still ? 2 : 5; j < n; j++) {
                double life = 11 + 7 * chance(i * 23L + j); if (b > life) break; double u = l * (cut + (1 - cut) * (j + .5) / 5), x = o[0] + d[0] * u + ((chance(i * 25L + j) - .5) * .06 + d[0] * .012) * b, y = o[1] + d[1] * u + (.02 + (chance(i * 27L + j) - .5) * .05 + d[1] * .012) * b, z = o[2] + d[2] * u + (.01 + d[2] * .012) * b - .017 * b * b, h = level(x, y); boolean lies = z < h + .05; if (lies) z = h + .05;
                double[] w = spin(d, unit(chance(i + j) - .5, chance(i * 2L + j) - .5, .2), still ? 0 : .13 * Math.min(b, 9)); if (lies) w[2] *= .15; double k = 1 - smooth((b - life + 5) / 5); splinter(SPLINT[(i + j) & 3], x, y, z, w[0], w[1], w[2], l * (1 - cut) * .34 * (.5 + .5 * k), p.width * .72 * k + .001, .5, 0, .85, 0, .5 * (1 - k), i * 9 + j + 600, .012);
            }
        }
    }
    private static void root() {
        var kept = D.kept; double y0 = START + travelled(D.course.stop()) + .05, base = level(0, y0 - .3); boolean wall = D.wall != null; double nx = 0, ny = 0;
        if (wall) { nx = (-D.fz * D.out.x + D.fx * D.out.z) * D.side; ny = D.fx * D.out.x + D.fz * D.out.z; y0 = (D.wall.x - D.from.x) * D.fx + (D.wall.z - D.from.z) * D.fz; kept.base = new double[]{0, y0, 1.2}; } else { if (Double.isNaN(base) || base < -2.6) return; kept.base = new double[]{0, y0, base}; }
        for (int i = 0; i < 34; i++) {
            double a = 6.2832 * (i * .381966), f = Math.cos(a), s = Math.sin(a), k = .5 + .5 * f, r = .75 + 1.05 * chance(i * 3L), lean = .62 + .75 * chance(i * 5L), l = (1.5 + 2.3 * Math.pow(chance(i * 7L), 1.3)) * (1 + .85 * Math.pow(k, 1.5)); double[] at, way;
            if (wall) { // the same crown, laid on the wall: what was ahead is up
                r *= .62; l *= .62; at = new double[]{-ny * s * r - nx * .05, y0 + nx * s * r - ny * .05, 1.2 + f * r * .9}; way = unit(nx - ny * s * lean, ny + nx * s * lean, f * lean + .30);
            } else { double x = s * r, y = y0 + f * r * .9 + .1, h = level(x, y); if (Double.isNaN(h) || Math.abs(h - base) > 1.05) continue; at = new double[]{x, y, h - .05}; way = unit(s * lean, f * lean + .30, 1); }
            kept.crown.add(new Point(at, way, l, .23 + .19 * chance(i * 9L) + .10 * k, .9 * chance(i * 11L), 44 + 17 * chance(i * 13L), i));
        }
    }

    // ---- whom it met ----
    /** Ice grabs him (Izuru, ch. 132), and pieces of the dragon fly on ahead. {@code own}: seen from inside that body, where only what flies is drawn. */
    private static void bite(Bite b, double t, int seed, boolean own) {
        double a = t - b.t - .2; if (a < 0 || Double.isNaN(b.x)) return; double px = b.x - D.from.x, pz = b.z - D.from.z, x = (-D.fz * px + D.fx * pz) * D.side, y = D.fx * px + D.fz * pz, z = b.y - D.from.y, tall = b.tall / 1.8, wide = b.wide / .6;
        if (!own) for (int i = 0, n = far ? 5 : 9; i < n; i++) {
            double an = 6.2832 * i / 9 + chance(seed + i), s = i % 2 != 0 ? 1 : -1, x1 = x + s * (.18 + .16 * chance(seed * 5L + i)) * wide, y1 = y + (.16 * Math.sin(an) - .05) * wide, z1 = z + (.55 + .75 * chance(seed * 3L + i)) * tall, vx = s * (.7 + .5 * chance(seed * 7L + i)), vy = .15 + .5 * Math.sin(an), vz = .45 * (chance(seed * 9L + i) - .25), g = out((a - .25 * chance(i)) / 1.5), e = 40 + 16 * chance(seed * 11L + i), size = Math.min(2.2, Math.max(.6, (tall + wide) / 2));
            if (a < e) crystal(CRYSTAL[i & 1], x1, y1, z1, vx, vy, vz, (.30 + .34 * chance(seed * 13L + i)) * size * g + .001, .075 * size, .85, .9 * Math.exp(-a / 2), 0, seed + i + 700, .011);
            else if (a < e + 10 && bits > 1) { double f = a - e; splinter(SPLINT[i & 3], x1, y1, Math.max(z + .05, z1 - .017 * f * f), vx, vy, vz, .26 * size * (1 - f / 14), .06 * size * (1 - f / 10.5), .32, 0, .85, 0, f / 22, seed + i, .010); }
        }
        if (bits > 1) for (int i = 0, n = far ? 8 : still ? 10 : 22; i < n; i++) {
            double life = 7 + 7 * chance(seed * 15L + i); if (a > life) continue; double vx = (chance(seed * 17L + i) - .5) * .34, vy = .04 + .20 * chance(seed * 19L + i), vz = .02 + .20 * chance(seed * 21L + i), g = (1 - Math.exp(-a * .25)) / .25;
            splinter(SPLINT[i & 3], x + vx * g, y + vy * g, Math.max(z + .05, z + 1.15 * tall + vz * g - .013 * a * a), vx, vy, vz - .02 * a, .13 + .20 * chance(seed * 23L + i), .035 * (1 - Math.pow(a / life, 3)) + .001, .32, 0, .95, .8 * Math.exp(-a / 2), 0, seed + i, .008);
        }
        if (a < 3 && !own && !still) sparkle(x, y - .3, z + 1.25 * tall, .85 * (1 - a / 3.4), .75 * (1 - a / 3));
    }

    // ---- cold air ----
    /** It stays low on the way it went, and rises a little where it broke. */
    private static void fog(double t) {
        double went = START + travelled(Math.min(t, D.course.stop())), lit = .40 + .60 * SealedArts.light(mc, wx(0, 7), wy(1), wz(0, 7)), end = D.course.end();
        for (int i = 0; i < 30; i++) {
            if ((far || still || bits < 3) && i % 2 != 0) continue; double y = 1.2 + 14.2 * (i + .5) / 30, a = t - (y - START) / SPEED - 1.5, life = 44 + 26 * chance(i * 3L) + (y > 12 ? 10 : 0); if (y > went || a <= 0 || a >= life) continue; double f = a / life, x = (chance(i * 5L) - .5) * 2.8 + (chance(i * 7L) - .5) * .8 * f, h = level(x, y); if (Double.isNaN(h)) continue; double size = (.60 + .75 * chance(i * 11L)) * (.6 + .8 * Math.sqrt(f));
            puff(x, y + .5 * f, h + .20 + .16 * chance(i * 9L), size, size * .42, .46 * Math.min(1, a / 5) * (1 - Math.pow(f, 1.6)), i, lit);
        }
        if (t > end && !D.cut && D.kept.base != null && D.wall == null) for (int i = 0; i < (still ? 7 : 16); i++) {
            double a = t - end - 1.2 * chance(i), life = 26 + 24 * chance(i * 13L), f = a / life, q = 6.28 * chance(i * 15L), r = (.6 + 1.5 * chance(i * 17L)) * (1 - Math.exp(-Math.max(0, a) * .28)); if (f <= 0 || f >= 1) continue; double size = .45 + .6 * Math.sqrt(f);
            puff(Math.cos(q) * r, D.kept.base[1] - .15 + Math.sin(q) * r * .8, D.kept.base[2] + .25 + .45 * chance(i * 19L) * (1 - f), size, size * .55, .66 * Math.min(1, a / 2) * (1 - Math.pow(f, 1.5)), i + 50, lit);
        }
    }
    private static void puff(double x, double y, double z, double wide, double tall, double left, int i, double lit) { double px = wx(x, y), py = wy(z), pz = wz(x, y); left *= clamp((away(px, py, pz) - 1.2) / 2.5); if (left < .03) return; at(px, py, pz); face(wide, tall, 0); put(CLOUD, DUST, FROST, .92 - .84 * left, i * .61 + (still ? 0 : time * .004), 0, 0, lit, 0); }

    // ---- what is heard: ice that cracks, a cold rush, silence while the light runs, and one dry break ----
    private static void sounds(Dragon d, double t) {
        var kept = d.kept; double y = START + travelled(Math.min(t, d.course.stop()));
        if (kept.sounded == 0) { kept.sounded = 1; play(SoundEvents.AMETHYST_CLUSTER_BREAK, 0, 1, .9F, .55F); kept.rush = play(SoundEvents.TRIDENT_RIPTIDE_1, 0, 3, .55F, .62F); }
        if (kept.sounded < 2 && kept.rush != null && t >= d.course.stop()) { mc.getSoundManager().stop(kept.rush); kept.rush = null; kept.sounded = 2; }
        if (kept.sounded < 3 && t >= d.course.end()) { kept.sounded = 3; if (kept.rush != null) mc.getSoundManager().stop(kept.rush); kept.rush = null; if (t < d.course.end() + 4) { play(SoundEvents.GLASS_BREAK, 0, y, 1.3F, .58F); play(SoundEvents.AMETHYST_BLOCK_BREAK, 0, y, 1.2F, .70F); } }
    }
    private static SimpleSoundInstance play(SoundEvent what, double x, double y, float volume, float pitch) { var s = new SimpleSoundInstance(what, SoundSource.PLAYERS, volume, pitch, RandomSource.create(), wx(x, y), wy(1.2), wz(x, y)); mc.getSoundManager().play(s); return s; }
}
