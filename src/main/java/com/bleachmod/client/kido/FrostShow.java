package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.kido.FrostArts.*;
import com.bleachmod.common.network.s2c.BladeArtS2C;
import net.minecraft.client.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.client.kido.SealedShow.*;
import static com.bleachmod.client.kido.SteelArts.out;

/**
 * How the four of the sealed Hyorinmaru look, tick by tick: cold, never ice. Thin frost on what is already there, white air, breath, and green slivers where the scabbard was. Nothing stands up from the ground and nothing is a strong blue: that is the Shikai.
 * The draw follows ch. 130 and 131; the wide cut ch. 593 and ep. 48; the coat ch. -16 and ep. 48; the shove ch. 200 and 593. Every white line has a dark border, and whatever comes close to the eyes gets thin there: its width times the distance over {@link #ROOM}.
 * The frost on the bodies is in {@code client.frost}; the one on the blade in {@link FrostBlade}.
 */
final class FrostShow {
    private static final KidoMesh LINE = KidoMesh.of("line"), LINE_FAR = KidoMesh.of("line_far"), AIR = KidoMesh.of("air"), SLIT = KidoMesh.of("slit"), CLOUD = KidoMesh.of("cloud"), GALE = KidoMesh.of("gale"), GALE_FAR = KidoMesh.of("gale_far"), GUST_FAR = KidoMesh.of("gust_far"), FLAKE = KidoMesh.of("flake"),
            PLUME = KidoMesh.of("plume"), PLUME_FAR = KidoMesh.of("plume_far"), COMB_FAR = KidoMesh.of("comb_far"), BLOOM = KidoMesh.of("bloom"), BLOOM_COMB = KidoMesh.of("bloom_comb");
    private static final KidoMesh[] GUST = KidoMesh.of("gust", 2), COMB = KidoMesh.of("comb", 2), SLIVER = KidoMesh.of("sliver", 3);
    private static final double MIDDLE = 22, FAR = 44, NOTHING = 64, ROOM = 2.2; private static final Rail R = new Rail();
    private FrostShow() { }

    private static double ph(double t, double a, double b) { return clamp((t - a) / (b - a)); }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    private static double hash(int i, double k) { double v = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453; return v - Math.floor(v); }

    private static boolean still; private static int bits; private static float partial; private static Minecraft mc;
    static void begin(Minecraft game, float at) { mc = game; partial = at; still = VisualComfort.reducedMotion(); var p = mc.options.particles().get(); bits = p == ParticleStatus.ALL ? 3 : p == ParticleStatus.DECREASED ? 2 : 1; pinch = along = bendX = bendY = bendZ = 0; open = false; }
    private static boolean own(Art a) { return mc.player != null && mc.player.getId() == a.owner && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson(); }
    static void draw(Art a, double t) { if (t < 0) return; switch (a.task) { case BladeArtS2C.DRAW -> cut(a, t); case BladeArtS2C.SWEEP -> sweep(a, t); case BladeArtS2C.COAT -> coat(a, t); default -> shove(a, t); } open = false; }
    /** Of so many pieces of powder, how many these options and this distance leave. */
    private static int some(int all, double away) { return bits < 2 ? 0 : (int) Math.ceil(all * (away > MIDDLE ? .34 : 1) * (still ? .5 : 1) * (bits == 2 ? .6 : 1)); }

    private static double lit(double x, double y, double z) { return .40 + .60 * SealedArts.light(mc, x, y + .5, z); }
    private static double thin(double x, double y, double z) { return Math.max(.08, Math.min(1, away(x, y, z) / ROOM)); }
    private static double pen(double width, double away) { return width + away * .0011; }
    private static void body(KidoMesh m, int tint, double torn, double flow, double ink, double heat, double lit) { put(m, STEEL, tint, torn, flow, 0, heat, lit, 0); if (ink > 0) put(m, INK, tint, torn, flow, ink, 0, lit, 0); }
    /** The next place of a round line that looks the same from everywhere. */
    private static void round(double x, double y, double z, double size, double dx, double dy, double dz) {
        double l = Math.sqrt(dx * dx + dz * dz), k = thin(x, y, z), sx = l < 1e-4 ? 1 : -dz / l, sz = l < 1e-4 ? 0 : dx / l, d = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz)); dx /= d; dy /= d; dz /= d; R.add(x, y, z, size * k, size * k, k, -sz * dy, sz * dx - sx * dz, sx * dy, sx, 0, sz);
    }
    private static void straight(double x0, double y0, double z0, double x1, double y1, double z1, double size, int n) { R.clear(); for (int i = 0; i < n; i++) { double s = i / (n - 1.0); round(lerp(x0, x1, s), lerp(y0, y1, s), lerp(z0, z1, s), size, x1 - x0, y1 - y0, z1 - z0); } along(R); }
    /** A flake torn from somewhere: it slows down, falls and turns. */
    private static void flake(int i, double age, double life, double x, double y, double z, double vx, double vy, double vz, double size, double fall, double floor, double lit) {
        if (age <= 0 || age >= life || bits < 2) return; double run = still ? age * .3 : (1 - Math.exp(-.28 * age)) / .28, k = Math.min(1, (life - age) / 2); x += vx * run; y = Math.max(floor, y + vy * run - fall * age * age); z += vz * run; double near = thin(x, y, z), q = i * 2.4 + (still ? 0 : age * .55), c = Math.cos(q); size *= 1.15 * k * near;
        at(x, y, z); aim(c * Math.cos(i), Math.sin(q), c * Math.sin(i), size, size, size, i + age * .3); body(FLAKE, FROST, 0, 0, away(x, y, z) < MIDDLE ? .0035 * near * k : 0, i % 4 == 0 ? -.4 : 0, Math.max(lit, .6));
    }
    /** Cold air: a shade below and white above it, so that it has a shape against the sky too. {@code left}: how much of it there still is. */
    private static void air(int i, double x, double y, double z, double wide, double tall, double left, double lit) {
        if (left <= .02) return; double torn = .92 - .84 * left; at(x, y - wide * .16, z); face(wide * 1.12, tall * 1.08, i); put(CLOUD, DUST, FROST, Math.min(1, torn + .10), i * .37, 0, 0, .70 * lit, 0); at(x, y, z); nearer(.03); face(wide, tall, i * 1.7); put(CLOUD, DUST, FROST, torn, i * .61, 0, 0, lit, 0);
    }
    /** The line a blade left on a body: it opens on the tick of the blow and closes. */
    private static void wound(Hit h, double high, double tilt, double half, double age, double gone, double lit) {
        double k = ph(age, -.4, .8) * (1 - ph(age, 7, 12)) * (1 - gone); if (k <= .02 || Double.isNaN(h.x)) return; var cam = mc.gameRenderer.getMainCamera().getPosition(); double x = cam.x - h.x, z = cam.z - h.z, l = Math.max(.05, Math.sqrt(x * x + z * z)), off = Math.min(l * .5, h.wide * .5 + .10); x /= l; z /= l;
        double px = h.x + x * off, py = h.y + high, pz = h.z + z * off, c = Math.cos(tilt), s = Math.sin(tilt), thick = .020 * k * thin(px, py, pz); half *= 2 * out(age + .5); at(px, py, pz); axes(z * c * half, s * half, -x * c * half, -z * s * thick, c * thick, x * s * thick, x * thick, 0, z * thick); body(SLIT, FROST, 0, 0, pen(.012, away(px, py, pz)) * k * thin(px, py, pz), 0, Math.max(lit, .6));
    }
    /** What the blow tears from a body: chips, and none of it in front of the face for long. */
    private static void torn(Hit h, double age, double wx, double wz, int many, double gone, double lit) { if (gone > 0 || Double.isNaN(h.x)) return; double c = Math.min(1.15, h.tall * .62); for (int i = 0; i < many; i++) { double a = (hash(i, 5) - .5) * 2.6, v = .05 + .10 * hash(i, 7), ca = Math.cos(a), sa = Math.sin(a); flake(i, age - .1 * (i % 3), 5 + 5 * hash(i, 3), h.x - wx * h.wide * .5, h.y + c + (hash(i, 9) - .5) * h.tall * .3, h.z - wz * h.wide * .5, (wx * ca - wz * sa) * v, .02 + .14 * hash(i, 11), (wz * ca + wx * sa) * v, .022 + .030 * hash(i, 13), .009, h.y + .02, lit); } }
    /** What the point of the blade leaves, for a tick: only its thread. */
    private static void thread(Art a, double t, double from, double to, double size, double lit, double gone) {
        if (t < from || t > to + 1.6 || a.tipCount < 3) return; int n = 0; double moved = 0; double[] p = null; for (int i = 0; i < a.tipCount; i++) { double[] q = a.tips[(a.tip - i + 40) % 20]; if (t - q[0] > 1.5 || q[0] < from) break; if (p != null) moved += Math.sqrt((p[1] - q[1]) * (p[1] - q[1]) + (p[2] - q[2]) * (p[2] - q[2]) + (p[3] - q[3]) * (p[3] - q[3])); p = q; n++; } if (n < 3 || moved < .35) return; double k = 1 - ph(t, to, to + 1.6);
        R.clear(); for (int i = n - 1; i >= 0; i--) { double[] q = a.tips[(a.tip - i + 40) % 20], o = a.tips[(a.tip - Math.min(n - 1, i + 1) + 40) % 20], e = a.tips[(a.tip - Math.max(0, i - 1) + 40) % 20]; double u = (n - 1 - i) / (n - 1.0); round(q[1], q[2], q[3], size * k * Math.pow(.15 + .85 * u, 1.3), e[1] - o[1], e[2] - o[2], e[3] - o[3]); }
        along(R); body(LINE, FROST, Math.max(gone, .12 + .5 * (1 - k)), t * .1, .014 * k, 0, lit);
    }
    /** Frost on the ground, settled up to {@code front} and melted so much. */
    private static void frost(FrostGround g, Art a, double front, double melt, double loose, double pale, double haze, double lit) {
        if (g == null || front <= 0 || melt >= 1) return; g.settle(front); at(a.from.x, a.from.y, a.from.z); axes(1, 0, 0, 0, 1, 0, 0, 0, 1); double torn = loose + (.90 - loose) * melt + .12 * Math.pow(melt, 8); if (plain()) FrostSheet.add(g, g.like, a.from, torn, pale); else { open = true; put(g.sheet, STEEL, FLOOR, torn, 0, 0, pale, lit, 0); open = false; } if (haze > .02) put(g.bloom, DUST, FROST, .30 + .70 * (1 - haze), a.seed, 0, 0, lit, 0);
    }

    // ---- 1. the draw from the back ----
    private static void cut(Art a, double t) {
        double yaw = Math.toRadians(a.yaw), fx = -Math.sin(yaw), fz = Math.cos(yaw), x = a.from.x, y = a.from.y, z = a.from.z, away = Math.max(0, away(x + fx * 3, y + .5, z + fz * 3) - 2.5), gone = a.gone(t), lit = lit(x + fx * 2, y, z + fz * 2); if (away > NOTHING || gone >= 1) return; boolean far = away > MIDDLE;
        if (away < FAR) slivers(a, t, away, gone); if (t < 4.7) return; thread(a, t, 4.7, 6.4, own(a) ? .030 : .055, lit, gone); if (t < 5.7) return;
        if (a.ground[0] == null && t >= 6 || a.ground[1] == null) { FrostGround.Way way = (d, s, o) -> { o[0] = fx * (d + 1.3) + fz * s; o[1] = fz * (d + 1.3) - fx * s; }; if (a.ground[1] == null) a.ground[1] = new FrostGround(mc, a.from, way, 4.7, KidoMesh.of("none"), KidoMesh.of("none")); if (t >= 6) a.ground[0] = new FrostGround(mc, a.from, way, 4.7, far ? PLUME_FAR : PLUME, BLOOM); } // told again on the tick of the blow, from where he is then
        var g = t >= 6 ? a.ground[0] : a.ground[1]; double age = t - 5.7, whole = Math.max(.3, g.reach);
        if (age < 9) { // the cut goes on: one line of cold wind, low, straight ahead
            double run = out(age / 1.9), left = ph(age, 2.2, 8.4), tail = Math.min(.93, Math.pow(left, 1.1) * .9), last = Math.max(gone, .13 + .85 * left); int n = far ? 9 : 22; var cam = mc.gameRenderer.getMainCamera().getPosition(); double ex = cam.x - x - fx * 3.5, ez = cam.z - z - fz * 3.5, beside = smooth(Math.abs(ex * fz - ez * fx) / Math.max(.1, Math.sqrt(ex * ex + ez * ez)) / .5 - .3); // how much of its side one sees
            for (int lies = far || beside < .05 ? 1 : 0; lies < 2; lies++) { R.clear(); // one sheet stands and one lies under it: it has a body from above and from the side, and the one seen on its edge is not drawn
            for (int i = 0; i < n; i++) { double s = lerp(tail, 1, i / (n - 1.0)), d = whole * run * s, px = x + fx * (1.35 + d), pz = z + fz * (1.35 + d), py = y + (g.height(d - .45) + g.height(d) + g.height(d + .45)) / 3 + (lies > 0 && !far ? .07 : .15) + .10 * Math.sin(s * 3), k = thin(px, py, pz) * Math.min(1, .4 + run), w = (far ? .25 : lies > 0 ? .27 - .05 * beside : .25 * beside) * k * (1 - .4 * left); if (lies > 0 && !far) R.add(px, py, pz, w, w, k, fz, 0, -fx, 0, -1, 0); else R.add(px, py, pz, w, w, k, 0, 1, 0, fz, 0, -fx); }
            along(R); body(far ? GALE_FAR : GALE, FROST, last, t * .02 + a.seed + lies, pen(.016, away) * (1 - .5 * left), 0, Math.max(lit, .5)); }
        }
        if (away < FAR) frost(a.ground[0], a, 5.4 * out(ph(t, 6, 9.5)), Math.max(gone, ph(t, 26, 46)), .56, 0, ph(t, 6.5, 10) * (1 - ph(t, 16, 38)) * .8 * (1 - gone), lit);
        if (away < MIDDLE && gone <= 0) for (int i = 0, n = some(14, away); i < n; i++) { double u = (i + .5) / n, side = i % 2 == 0 ? 1 : -1, v = .03 + .05 * hash(i, 3); double d = whole * u; flake(i, t - 5.8 - 1.7 * u, 6 + 4 * hash(i, 1), x + fx * (1.4 + d), y + g.height(d) + .06, z + fz * (1.4 + d), fz * side * v + fx * .05, .05 + .06 * hash(i, 5), -fx * side * v + fz * .05, .018 + .022 * hash(i, 7), .008, y + g.height(d) + .02, lit); }
        for (var h : a.hits) { double light = lit(h.x, h.y, h.z); wound(h, Math.min(1.12, h.tall * .6), 1.42, .56, t - h.t, gone, light); if (away < FAR) torn(h, t - h.t, fx, fz, some(9, away), gone, light); }
    }
    /** The scabbard comes apart where it was, on his back. Its mouth and its way are those of the body on that tick. */
    private static void slivers(Art a, double t, double away, double gone) {
        if (t < 4.5 || t > 21 || !a.there && a.scabbard == null) return; boolean own = own(a); double hand = left(a) ? -1 : 1;
        if (a.scabbard == null) {
            if (own) { double q = Math.toRadians(a.look), fx = -Math.sin(q), fz = Math.cos(q), s = hand; var eye = mc.gameRenderer.getMainCamera().getPosition(); a.scabbard = new double[]{eye.x + fx * .80 - fz * .74 * s, eye.y + .34, eye.z + fz * .80 + fx * .74 * s, -fz * .12 * s, -1.0, fx * .12 * s}; } // beside his shoulder, for who draws
            else { double[] m = torso(a, -3.9 * hand, -1.2, 3.5, hand), e = torso(a, (-3.9 + .56 * 23) * hand, -1.2 + .83 * 23, 3.5 + .03 * 23, hand); a.scabbard = new double[]{m[0], m[1], m[2], e[0] - m[0], e[1] - m[1], e[2] - m[2]}; }
        }
        double[] s = a.scabbard; double yaw = Math.toRadians(a.yaw), fx = -Math.sin(yaw), fz = Math.cos(yaw), lit = lit(s[0], s[1] - .5, s[2]), big = own ? .45 : 1; int n = own ? still ? 6 : 15 : still ? 16 : away > MIDDLE ? 15 : 44;
        for (int i = 0; i < n; i++) {
            double u = own ? hash(i, 1) : (i + .5) / n, age = t - 4.5 - .7 * u, life = 11 + 5 * hash(i, 5); if (age <= 0 || age >= life) continue; double run = still ? age * .4 : (1 - Math.exp(-.30 * age)) / .30, side = (hash(i, 11) - .5) * .30, back = -.08 - .20 * hash(i, 13), up = .06 + .22 * hash(i, 17), j = (hash(i, 7) - .5) * .10;
            double x = s[0] + s[3] * u + fz * (j + side * run * big) + fx * back * run * big, z = s[2] + s[5] * u - fx * (j + side * run * big) + fz * back * run * big, y = s[1] + s[4] * u + up * run * big - .006 * age * age, floor = a.y + .02 + .01 * hash(i, 3), k = Math.min(1, Math.min((life - age) / 3, age * 2.5)) * (1 - gone), long_ = (.055 + .10 * hash(i, 19)) * big * k, q = i * 2.1 + (still ? .1 : .55) * age, az = i * 1.7; if (y < floor && !own) { y = floor; q = 0; }
            double c = Math.cos(q), near = thin(x, y, z); at(x, y, z); aim(c * Math.cos(az), Math.sin(q), c * Math.sin(az), long_, long_ * near, long_ * near, i + age * .35); body(SLIVER[i % 3], LACQUER, 0, 0, away < MIDDLE ? pen(.010, away) * big * k : 0, i % 3 == 0 ? -.4 : 0, lit);
        }
    }
    private static boolean left(Art a) { return mc.level.getEntity(a.owner) instanceof LivingEntity who && who.getMainArm() == HumanoidArm.LEFT; }
    /** A place of the model of a player who bows and turns to draw, in the world. Pixels from the neck: x to his left, y down, z to his back. */
    private static double[] torso(Art a, double x, double y, double z, double hand) {
        double lean = .28, turn = .41 * hand, px = 15 / 256.0; y -= 12; double up = y * Math.cos(lean) - z * Math.sin(lean), b = z * Math.cos(lean) + y * Math.sin(lean), l = x * Math.cos(turn) + b * Math.sin(turn); b = b * Math.cos(turn) - x * Math.sin(turn);
        double yaw = Math.toRadians(a.body), c = Math.cos(yaw), s = Math.sin(yaw); return new double[]{a.x + (c * l + s * b) * px, a.y + 12 * px - .17 - up * px, a.z + (s * l - c * b) * px};
    }

    // ---- 2. the wide cut ----
    private static final double[] ENDS = {39, 26, 13, 0, -13, -27, -40}, COMBS = {31, 11, -11, -33};
    /** Where a stroke that ends at this angle is, so far from him: it was swept, not shot, and comes from the left. */
    private static double swept(double end, double r) { return Math.toRadians(end) + Math.toRadians(62 - 32 * (end + 40) / 79) * Math.pow(1 - Math.min(1, (r - 1) / 5), 1.25); }
    private static void sweep(Art a, double t) {
        double hand = left(a) ? -1 : 1, yaw = Math.toRadians(a.yaw), fx = -Math.sin(yaw), fz = Math.cos(yaw), lx = fz * hand, lz = -fx * hand, x = a.from.x, y = a.from.y, z = a.from.z, away = Math.max(0, away(x + fx * 3, y + .5, z + fz * 3) - 3), gone = a.gone(t), lit = lit(x + fx * 2, y, z + fz * 2); if (away > NOTHING || gone >= 1 || t < 4) return; boolean far = away > MIDDLE, own = own(a);
        thread(a, t, 4, 6.9, own ? .016 : .036, lit, gone);
        for (int i = 0; i < 7; i++) {
            double age = t - 4.4 - .15 * i; if (age <= 0 || age >= 7.8) continue; double run = out(age / 2.4), left = ph(age, 2.0, 7.5), tail = Math.pow(left, 1.2) * .82, whole = 6 * (.93 + .07 * hash(i, 7)) - 1, high = .24 + .14 * hash(i, 3), rise = .10 + .22 * hash(i, 5), wide = (.17 + .05 * (i % 2)) * (1 - .45 * left); int n = far ? 9 : 18; R.clear();
            for (int k = 0; k < n; k++) {
                double s = lerp(tail, 1, k / (n - 1.0)), r = 1 + whole * run * s, q = swept(ENDS[i], r), c = Math.cos(q), d = Math.sin(q), dx = fx * c + lx * d, dz = fz * c + lz * d, px = x + dx * r, pz = z + dz * r, py = y + ground(a, i, r) + high + rise * Math.sin(s * 2.6), near = thin(px, py, pz) * Math.min(1, .35 + run);
                R.add(px, py, pz, wide * near, wide * near, near, (lx * c - fx * d) * -.35, .94, (lz * c - fz * d) * -.35, (lx * c - fx * d) * .94, .35, (lz * c - fz * d) * .94);
            }
            along(R); body(far ? GUST_FAR : GUST[i % 2], FROST, Math.max(gone, .10 + .88 * left), t * .02 + i, pen(.014, away) * (1 - .4 * left), i % 3 == 1 ? -.08 : 0, Math.max(lit, .5));
        }
        boolean settled = false; if (t >= 6 && away < FAR) for (int i = 0; i < 4; i++) { // one of them finds its ground in each frame
            double b = 5.0 + .3 * i, end = COMBS[i]; if (t < b || settled && a.ground[i] == null) continue; if (a.ground[i] == null && (settled = true)) a.ground[i] = new FrostGround(mc, a.from, (d, s, o) -> { double r = 1 + Math.max(0, d), q = swept(end, r), c = Math.cos(q), e = Math.sin(q), ux = fx * c + lx * e, uz = fz * c + lz * e, vx = lx * c - fx * e, vz = lz * c - fz * e; o[0] = ux * (1 + d) + vx * s; o[1] = uz * (1 + d) + vz * s; }, 4.75, far ? COMB_FAR : COMB[i % 2], BLOOM_COMB);
            frost(a.ground[i], a, 5.6 * out(ph(t, b, b + 3.8)), Math.max(gone, ph(t, 24 + i, 43)), .65, -.10, ph(t, b + 1, b + 4) * (1 - ph(t, 13, 32)) * .6 * (1 - gone), lit);
        }
        if (away < MIDDLE && gone <= 0) for (int i = 0, n = some(14, away); i < n; i++) { double u = hash(i, 2), r = 1.6 + 2.6 * u, q = swept(ENDS[i % 7] + 5 * (hash(i, 9) - .5), r), c = Math.cos(q), d = Math.sin(q), dx = fx * c + lx * d, dz = fz * c + lz * d, floor = y + ground(a, i % 7, r) + .02; flake(i, t - 4.9 - .13 * (i % 7) - 1.2 * u, 6 + 4 * hash(i, 1), x + dx * r, floor + .08, z + dz * r, dx * .09, .04 + .05 * hash(i, 5), dz * .09, .016 + .020 * hash(i, 7), .007, floor, lit); } // low, and short of whoever stands there
        for (var h : a.hits) { double light = lit(h.x, h.y, h.z), wx = h.x - x, wz = h.z - z, l = Math.max(.1, Math.sqrt(wx * wx + wz * wz)); wound(h, Math.min(.95, h.tall * .5), -.20 * hand, .46, t - h.t, gone, light); if (away < FAR) torn(h, t - h.t, wx / l, wz / l, some(6, away), gone, light); }
    }
    private static double ground(Art a, int stroke, double r) { var g = a.ground[Math.min(3, stroke * 4 / 7)]; return g == null ? 0 : g.height(r - 1); }

    // ---- 3. the frost coat ----
    /** He lets out the cold he keeps: pale light, first from his back and shoulders, then frost on what he wears; and from there on only his breath and the air that falls from him. */
    private static void coat(Art a, double t) {
        if (!a.there) return; double x = a.x, y = a.y, z = a.z, away = away(x, y + 1, z), gone = a.gone(t), lit = lit(x, y, z), yaw = Math.toRadians(a.body), fx = -Math.sin(yaw), fz = Math.cos(yaw); if (away > FAR || gone >= 1) return; boolean own = own(a), far = away > MIDDLE; var who = mc.level.getEntity(a.owner); if (who == null || who.isInvisible()) return;
        if (t < 11.5) { // strokes of light: those of the back begin, the others follow
            for (int i = 0, n = far ? 5 : 11; i < n; i++) {
                boolean back = i < 5; double from = back ? 0 : 2.2 + .3 * (i % 3), k = Math.sin(Math.PI * ph(t, from - .8, 11.4)) * (1 - gone); if (k <= .02) continue; double q = back ? Math.PI + (i - 2) * .62 : (i - 5) * 1.05 + .5, r = own ? 1.35 + .5 * hash(i, 3) : back ? .26 + .06 * hash(i, 3) : .46 + .20 * hash(i, 3), c = Math.cos(q), s = Math.sin(q), px = x + (fx * c + fz * s) * r, pz = z + (fz * c - fx * s) * r;
                double u = still ? hash(i, 5) : (t * .055 + hash(i, 5)) % 1, low = back && !own ? .95 + .45 * u : .05 + .75 * u, long_ = (back ? .55 : .9) + .75 * hash(i, 7); straight(px, y + low, pz, px, y + low + long_ * Math.min(1, .3 + k), pz, (own ? .011 : .013) * k, 7); put(AIR, STEEL, FROST, 0, 0, 0, i % 2 == 0 ? 0 : -.45, 1, 0); put(AIR, INK, FROST, 0, 0, pen(.004, away) * k, 0, 1, 0); put(AIR, HALO, FROST, 0, 0, .05, 0, .55 * k, 0);
            }
            if (a.bladeSeen && !own) { double[] b = a.blade; double k = Math.sin(Math.PI * ph(t, .2, 11.4)) * (1 - gone); straight(b[3], b[4], b[5], b[0], b[1], b[2], .03 * k, 7); put(AIR, HALO, FROST, 0, 0, .05, 0, .8 * k, 0); }
        }
        if (bits > 1 && away < MIDDLE + 6) { // breath: at the start, and then every 26 ticks
            for (int b : new int[]{3, 26, 52, 78, 104}) breath(a, who, t - b, b, own, gone, lit);
            if (!own) for (int i = 0, n = some(11, away); i < n; i++) { double per = 30 + 14 * hash(i, 1), age = (t - 2 + per * hash(i, 5)) % per, born = t - age; if (born < 4 || born > 108 || age > 24) continue; double f = age / 24, q = 6.283 * hash(i, 7), h = (.45 + .75 * hash(i, 3)) * (1 - f * 1.25), far_ = .30 + .22 * f + .55 * Math.max(0, f - .6); air(i, x + Math.cos(q) * far_, y + Math.max(.06, h), z + Math.sin(q) * far_, .10 + .13 * f, .08 + .07 * f, .60 * Math.min(1, f * 5) * (1 - f * f) * (1 - gone), lit); } // it falls: it is colder than the air
        }
        if (t > 112.5 && !far) for (int i = 0, n = own ? 0 : some(26, away); i < n; i++) flake(i, t - 112.5 - 4 * hash(i, 13), 5 + 3 * hash(i, 1), x + (hash(i, 5) - .5) * .66, y + .45 + 1.25 * hash(i, 11), z + (hash(i, 7) - .5) * .5, (hash(i, 2) - .5) * .04, 0, (hash(i, 4) - .5) * .04, .022 + .020 * hash(i, 3), .010, y + .02, lit);
        for (var h : a.touches) { double age = t - h.t; if (age < 0 || age > 12 || gone > 0) continue; double dx = h.from.x - x, dz = h.from.z - z, l = Math.sqrt(dx * dx + dz * dz); if (l < .2) { dx = fx; dz = fz; l = 1; } dx /= l; dz /= l; double off = own ? .85 : .34, high = own ? who.getEyeHeight() - .55 : 1.2, big = own ? .6 : 1; // the frost cracks where it fell
            for (int i = 0, n = some(20, away); i < n; i++) { double q = (hash(i, 5) - .5) * 2.8, c = Math.cos(q), s = Math.sin(q), v = (.05 + .13 * hash(i, 7)) * big; flake(i, age + .2 - .1 * (i % 3), 5 + 6 * hash(i, 3), x + dx * off, y + high + (hash(i, 9) - .5) * .35 * big, z + dz * off, (dx * c - dz * s) * v, .03 + .13 * hash(i, 11), (dz * c + dx * s) * v, (.022 + .032 * hash(i, 13)) * big, .010, y + .02, lit); } }
    }
    /** White breath: a few lumps that leave the mouth, slow down, and sink a little. */
    private static void breath(Art a, Entity who, double age, int seed, boolean own, double gone, double lit) {
        if (age < 0 || age > 22) return; var look = who.getViewVector(partial); double f = age / 22, big = own ? .62 : 1.15, up = who.getEyeHeight() - (own ? .33 : .20), from = own ? .55 : .30, x = a.x + look.x * from, y = a.y + up + look.y * from, z = a.z + look.z * from, sx = look.z, sz = -look.x;
        for (int i = 0; i < 4; i++) { double b = age - i * 1.1; if (b < 0) continue; double run = .62 * (1 - Math.exp(-b * .16)) * (.5 + .2 * i), side = (hash(i + seed, 1) - .5) * .12, size = (.050 + .095 * Math.pow(f, .6)) * (1.25 - .15 * i) * big; air(i + seed, x + look.x * run + sx * side, y + look.y * run - .00035 * b * b + (hash(i + seed, 3) - .5) * .05, z + look.z * run + sz * side, size * 1.25, size, (own ? .55 : .88) * (1 - Math.pow(f, 1.6)) * (1 - gone), Math.max(lit, .5)); }
    }

    // ---- 4. the cold shove ----
    private static void shove(Art a, double t) {
        double yaw = Math.toRadians(a.yaw), fx = -Math.sin(yaw), fz = Math.cos(yaw), hand = left(a) ? -1 : 1, x = a.from.x, y = a.from.y, z = a.from.z, away = Math.max(0, away(x + fx * 2.5, y + 1, z + fz * 2.5) - 2), gone = a.gone(t), lit = lit(x + fx * 2, y, z + fz * 2); if (away > NOTHING || t < 5.2) return; boolean far = away > MIDDLE; Hit hit = a.hits.isEmpty() ? null : a.hits.get(0);
        double dx = fx, dz = fz, to = 4.4, high = 1.2, rise = 0; Vec3 aim = hit != null && !Double.isNaN(hit.x) ? new Vec3(hit.x, hit.y, hit.z) : nearest(a, fx, fz); double tall = hit != null ? hit.tall : 1.8;
        if (aim != null) { dx = aim.x - x; dz = aim.z - z; double l = Math.sqrt(dx * dx + dz * dz); if (l > .5) { dx /= l; dz /= l; } else { dx = fx; dz = fz; } to = Math.max(1.1, l - (hit != null ? hit.wide * .5 : .3)); rise = aim.y - y + Math.min(1.2, tall * .62) - high; }
        double rx = -dz * hand, rz = dx * hand, a0 = Math.min(.95, to * .6);
        if (gone < 1 && t < 12) {
            for (int i = 0; i < 3; i++) { // bows of cold air, laid like the blade that pushed them: only their thread
                double age = t - 5.2 - .45 * i; if (age <= 0 || age > 6) continue; double g = out(age / 1.3), left = ph(age, 1.3, 5.7), ahead = a0 + (to - a0) * g - .30 * i * g, wide = (.72 + .34 * g) * (1 - .16 * i) * .86; for (int twin = 0; twin < (far ? 1 : 2); twin++) { // beside each one a hair of it, shorter
                    int n = far ? 9 : 20; double half = twin == 0 ? 1 : .55, size = (twin == 0 ? .028 - .006 * i : .010) * (1 - .55 * left) + (far ? away * .0006 : 0); R.clear();
                    for (int k = 0; k < n; k++) { double u = (k / (n - 1.0) * 2 - 1) * half + twin * .12, d = ahead - .42 * u * u * (.6 + .4 * g) - twin * .10, h = high + rise * g - u * wide * .53 - twin * .02; round(x + dx * d + rx * u * wide, y + h, z + dz * d + rz * u * wide, size, rx * wide - dx * .84 * u, -wide * .53, rz * wide - dz * .84 * u); }
                    along(R); body(far ? LINE_FAR : LINE, FROST, Math.max(gone, .04 + .96 * left), i * .3, pen(twin == 0 ? .013 : .006, away) * (1 - .4 * left), twin == 0 ? 0 : -.2, Math.max(lit, .55)); }
            }
            if (!far) for (int i = 0, n = still ? 6 : 12; i < n; i++) { double age = t - 5.2 - .8 * hash(i, 1); if (age <= 0 || age > 4.6) continue; double g = out(age / 1.6), left = ph(age, 1.2, 4.6), side = (hash(i, 3) - .5) * 1.1, up = 1.2 + rise * g + (hash(i, 5) - .5) * .8, d0 = a0 + (to - a0) * Math.max(0, g - .4), d1 = a0 + (to - a0) * g; if (d1 - d0 < .1) continue; straight(x + dx * d0 + rx * side, y + up, z + dz * d0 + rz * side, x + dx * d1 + rx * side, y + up, z + dz * d1 + rz * side, .010 * (1 - left), 6); body(AIR, FROST, 0, 0, .005 * (1 - left), i % 3 == 0 ? -.4 : 0, Math.max(lit, .5)); }
        }
        if (hit == null || Double.isNaN(hit.x)) return; double age = t - hit.t, cx = hit.x - dx * (hit.wide * .5 + .12), cy = hit.y + Math.min(1.2, hit.tall * .62), cz = hit.z - dz * (hit.wide * .5 + .12), light = lit(hit.x, hit.y, hit.z);
        if (age >= 0 && age < 4.5 && !far) for (int i = 0; i < 9; i++) { double q = 6.283 * (i + .3 * hash(i, 1)) / 9, g = out((age + .3) / 1.4), left = ph(age, .8, 4.2), l = .26 + .30 * hash(i, 3), r0 = .10 + l * g * (.25 + .7 * left), r1 = .12 + l * g, c = Math.cos(q), s = Math.sin(q); if (r1 - r0 < .03) continue; straight(cx + rx * c * r0 - dx * .10 * g, cy + s * r0, cz + rz * c * r0 - dz * .10 * g, cx + rx * c * r1 - dx * .24 * g, cy + s * r1, cz + rz * c * r1 - dz * .24 * g, .016 * (1 - left), 5); body(AIR, FROST, 0, 0, .008 * (1 - .6 * left), 0, Math.max(light, .6)); } // the blow itself: a few short strokes that open
        if (away < FAR) torn(hit, age, dx, dz, some(16, away), 0, light);
        double until = Double.isNaN(a.until) ? 0 : a.until; if (until > 0 && bits > 1 && away < MIDDLE + 6) for (int i = 0, n = some(8, away); i < n; i++) { double per = 28 + 12 * hash(i, 1), b = (t - 8 + per * hash(i, 5)) % per, born = t - b; if (born < 8 || born > until - 10 || b > 22) continue; double f = b / 22, q = 6.283 * hash(i, 7), off = hit.wide * .5 + .06 + .24 * f, h = hit.tall * (.14 + .22 * hash(i, 3)) * (1 - f * 1.25); air(i, hit.x + Math.cos(q) * off, hit.y + Math.max(.05, h), hit.z + Math.sin(q) * off, .09 + .12 * f, .06 + .06 * f, .5 * Math.min(1, f * 5) * (1 - f * f) * (1 - gone), light); } // the cold that falls from who is frozen, by the feet: the chest is for the frost
    }
    /** Whom it will reach, as this client sees it, until the server says so: the bows need somewhere to go. */
    private static Vec3 nearest(Art a, double fx, double fz) {
        Vec3 found = null; double best = 25; for (var e : mc.level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(a.from, a.from).inflate(5.5), e -> e.isAlive() && e.getId() != a.owner && !e.isSpectator())) { double x = e.getX() - a.from.x, y = e.getY() - a.from.y, z = e.getZ() - a.from.z, d = x * x + y * y + z * z; if (d < best && (x * fx + z * fz) > .88 * Math.sqrt(d)) { best = d; found = e.getPosition(partial); } } return found;
    }
}
