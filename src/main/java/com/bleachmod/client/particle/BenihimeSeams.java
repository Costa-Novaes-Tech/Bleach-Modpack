package com.bleachmod.client.particle;

import com.bleachmod.client.impact.*;
import com.bleachmod.common.network.s2c.BenihimeArtS2C;
import com.bleachmod.common.technique.BenihimePolicy;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import java.util.*;
import static com.bleachmod.client.particle.CrimsonThread.*;
import static com.bleachmod.common.visual.CrimsonNet.*;
import static com.bleachmod.common.visual.CrimsonSeam.*;

/**
 * The Bankai of Benihime sews: whatever it opens is a clean cut in cloth, with a hem and an ivory edge, dark inside, and pale thread that comes from the hands of the giant doll laces it up again. No blood and no glow inside.
 * Dissection: a needle for each of its two cuts; who was cut keeps the laced seam while exposed. Reconstruction: three slits, one sewn shut on each pulse. The way: two curtains in the air and a seam between them. The last stitch: a seam across the whole area, pulled shut one section per pulse, and all of it on the last.
 * Drawn by {@link BenihimeArts}, in its passes. The server says what begins and what it reached; every place is a function of the time.
 */
final class BenihimeSeams {
    private static final int MAX = 32, CLOTH = 0xC21238, SHADE = 0x7E0C28, LINING = 0x4E0A20, IVORY = 0xF4E4D6, FOLD = 0x2C0713, THREAD = 0xEDE6E0, WHITE = 0xFFFFFF; private static final double FAR = 34, LAST_FAR = 38, LEFT = 10, AFTER = 24;
    private static final class Body { final int id; final double[] at = new double[5]; boolean seen; double gone = Double.NaN; Body(int id) { this.id = id; } }
    private static final class Seam {
        final int id, owner; int task; double start; Vec3 from, to; double size; List<Body> bodies = new ArrayList<>(); double done = Double.NaN, end = Double.NaN; boolean finished;
        /** When, and whom. */ final List<double[]> times = new ArrayList<>(); final List<List<Body>> caught = new ArrayList<>(); double tore = Double.NaN;
        // the last stitch: its axis, and the ground along it
        double ax, az; final float[] ground = new float[STEPS + 1]; int sounded; double lift = 1, floor = Double.NaN;
        Seam(BenihimeArtS2C m, double start) { id = m.id(); owner = m.owner(); task = m.task(); this.start = start; from = m.from(); to = m.to(); size = m.size(); }
        double over() { return !Double.isNaN(done) ? done : end; }
    }
    private static final int STEPS = 40;
    private static final Map<Integer, Seam> SEAMS = new LinkedHashMap<>();
    private BenihimeSeams() { }
    static void clear() { SEAMS.clear(); }
    static boolean idle() { return SEAMS.isEmpty(); }

    /** True when this message was about something sewn. */
    static boolean accept(Minecraft mc, BenihimeArtS2C m, double now) {
        var a = SEAMS.get(m.id()); int task = m.task(); double began = now - m.age(); boolean ours = m.state() && task >= BenihimeArtS2C.CUT;
        if (a == null) { if (!ours) return false; if (SEAMS.size() >= MAX && task == BenihimeArtS2C.MEND && m.size() == 0) return true; /* one stitch never takes the place of an art */ if (SEAMS.size() >= MAX) SEAMS.remove(SEAMS.keySet().iterator().next()); a = new Seam(m, began); SEAMS.put(m.id(), a); a.bodies = bodies(m.targets()); if (task == BenihimeArtS2C.STITCH) lay(mc, a); else if (task == BenihimeArtS2C.CUT) aim(mc, a); return true; }
        if (ours) { // the same art, somewhere else or with fewer
            if (task == BenihimeArtS2C.WAY && a.task == BenihimeArtS2C.PATH) { a.tore = began; a.from = m.from(); a.to = m.to(); a.size = m.size(); } a.task = task;
            if (task == BenihimeArtS2C.EXPOSED || task == BenihimeArtS2C.MEND) { var left = bodies(m.targets()); for (var b : left) for (var old : a.bodies) if (old.id == b.id && old.seen) { System.arraycopy(old.at, 0, b.at, 0, 5); b.seen = true; } a.bodies = left; } if (task == BenihimeArtS2C.EXPOSED && a.bodies.isEmpty()) SEAMS.remove(a.id); return true;
        }
        switch (task) {
            case BenihimeArtS2C.HIT, BenihimeArtS2C.BLAST -> {
                a.start = Math.min(a.start, began); boolean last = task == BenihimeArtS2C.BLAST; var who = bodies(m.targets()); for (var b : who) track(mc, b, now); a.times.add(new double[]{now}); a.caught.add(who); if (last) a.done = now; if (BenihimeArts.QA) BenihimeArts.log("seam %d age=%.2f reached=%d", a.task, now - a.start, who.size());
                if (a.task == BenihimeArtS2C.MEND) return true; for (var b : who) if (mc.level.getEntity(b.id) instanceof LivingEntity body) { var way = a.to.subtract(body.position()).multiply(1, 0, 1); ImpactClock.struck(body, way.lengthSqr() < 1e-3 ? new Vec3(0, 0, 1) : way.normalize()); }
                if (a.task == BenihimeArtS2C.STITCH && last && mc.player != null) { int me = mc.player.getId(); boolean mine = me == a.owner; for (int id : m.targets()) mine |= id == me; if (mine) { if (!who.isEmpty()) ImpactClock.hold(a.owner, who.get(0).id); ImpactFrame.start("last stitch" + a.id, now); } }
            }
            case BenihimeArtS2C.PASS -> { a.times.add(new double[]{now}); a.caught.add(bodies(m.targets())); }
            case BenihimeArtS2C.END -> { if (Double.isNaN(a.over())) a.end = now; }
            default -> { return false; }
        }
        return true;
    }
    private static List<Body> bodies(List<Integer> ids) { var out = new ArrayList<Body>(ids.size()); for (int id : ids) out.add(new Body(id)); return out; }
    private static void track(Minecraft mc, Body b, double now) {
        if (!Double.isNaN(b.gone)) return; if (mc.level.getEntity(b.id) instanceof LivingEntity e && e.isAlive()) { float p = partial; b.at[0] = Mth.lerp(p, e.xo, e.getX()); b.at[1] = Mth.lerp(p, e.yo, e.getY()); b.at[2] = Mth.lerp(p, e.zo, e.getZ()); b.at[3] = e.getBbWidth(); b.at[4] = e.getBbHeight(); b.seen = true; } else b.gone = now;
    }
    /** Left to right for its owner, a little aslant. */
    private static void lay(Minecraft mc, Seam a) { var d = a.to.subtract(a.from).multiply(1, 0, 1); if (d.lengthSqr() < .5) { var who = mc.level.getEntity(a.owner); double yaw = Math.toRadians(who == null ? 0 : who.getYRot()); d = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)); } double turn = Math.atan2(d.z, d.x) + Math.PI / 2 - .33; a.ax = Math.cos(turn); a.az = Math.sin(turn); Arrays.fill(a.ground, (float) a.to.y); }
    /** The middle of the body that stands there, or a little over the floor. */
    private static void aim(Minecraft mc, Seam a) {
        a.lift = 0; for (var e : mc.level.getEntitiesOfClass(LivingEntity.class, new AABB(a.to, a.to).inflate(.8, 1, .8), e -> e.getId() != a.owner)) a.lift = Math.max(a.lift, e.getBbHeight() * .56);
        var hit = mc.level.clip(new ClipContext(a.to.add(0, .3, 0), a.to.add(0, -2.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); if (hit.getType() != HitResult.Type.MISS) { a.floor = hit.getLocation().y; if (a.lift == 0) a.lift = Math.max(0, a.floor + 1.1 - a.to.y); }
    }
    private static void sound(Minecraft mc, Seam a) { for (int k = 0; k < 6 && a.sounded <= STEPS; k++) { int i = a.sounded++; place(a, i / (double) STEPS, 0); double x = C[0], z = C[1]; var hit = mc.level.clip(new ClipContext(new Vec3(x, a.to.y + 2.6, z), new Vec3(x, a.to.y - 3.5, z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); a.ground[i] = (float) (hit.getType() == HitResult.Type.MISS || hit.isInside() ? a.to.y - .1 : hit.getLocation().y); } }

    // ---- one frame ----
    private static float partial; private static boolean still; private static int sparks; private static final double[] LOOK = new double[3], SIDE = new double[3], UP = new double[3]; private static double tall, wide;
    static void step(Minecraft mc, double now, net.minecraft.client.Camera cam, double wide0, double tall0, float partial0, boolean still0, int sparks0) {
        partial = partial0; still = still0; sparks = sparks0; tall = tall0; wide = wide0; if (cam != null) { put(LOOK, cam.getLookVector()); put(SIDE, cam.getLeftVector()); put(UP, cam.getUpVector()); }
        SEAMS.values().removeIf(a -> {
            double over = a.over(), t = now - a.start; if (Double.isNaN(over)) { double most = switch (a.task) { case BenihimeArtS2C.CUT -> SECOND_CUT; case BenihimeArtS2C.EXPOSED -> EXPOSED; case BenihimeArtS2C.MEND -> MEND_PULSE * 3; case BenihimeArtS2C.PATH -> TEAR; case BenihimeArtS2C.WAY -> BenihimePolicy.PATH_TICKS; default -> FINAL; }; if (t > most + 6) a.end = over = now; } // the last word never came
            if (!Double.isNaN(over) && now - over > (a.task == BenihimeArtS2C.STITCH && !Double.isNaN(a.done) ? AFTER : a.task == BenihimeArtS2C.MEND ? 16 : LEFT) || single(a) && t > 14) return true;
            if (a.task == BenihimeArtS2C.STITCH) sound(mc, a); for (var b : a.bodies) track(mc, b, now); for (int k = 0; k < a.caught.size(); k++) if (now - a.times.get(k)[0] < 14) for (var b : a.caught.get(k)) track(mc, b, now); return false;
        });
    }
    private static boolean single(Seam a) { return a.task == BenihimeArtS2C.MEND && a.size == 0; }
    private static void put(double[] to, org.joml.Vector3f v) { to[0] = v.x(); to[1] = v.y(); to[2] = v.z(); }
    static void draw(Minecraft mc, double now) { ink = true; for (var a : SEAMS.values()) draw(mc, a, now); ink = false; }
    private static void draw(Minecraft mc, Seam a, double now) {
        switch (a.task) { case BenihimeArtS2C.CUT -> cut(mc, a, now); case BenihimeArtS2C.EXPOSED -> exposed(mc, a, now); case BenihimeArtS2C.MEND -> mend(mc, a, now); case BenihimeArtS2C.STITCH -> last(mc, a, now); default -> way(mc, a, now); }
    }
    private static double away(double x, double y, double z) { return Math.sqrt(x * x + y * y + z * z); }
    /** Whoever looks out of this body does not see it. */
    private static boolean inside(Minecraft mc, int id) { return com.bleachmod.client.flow.FluxoQaBootstrap.captive() == id || mc.getCameraEntity() != null && mc.getCameraEntity().getId() == id && mc.options.getCameraType().isFirstPerson(); }
    /** Where a hand of the doll is while it works, relative to the camera. */
    private static final double[] H = new double[3];
    private static void hand(Minecraft mc, Seam a, int side) {
        var who = mc.level == null ? null : mc.level.getEntity(a.owner); double x = a.from.x, y = a.from.y - 1, z = a.from.z, yaw = 0; if (who != null) { x = Mth.lerp(partial, who.xo, who.getX()); y = Mth.lerp(partial, who.yo, who.getY()); z = Mth.lerp(partial, who.zo, who.getZ()); yaw = Math.toRadians(who.getYRot()); }
        double fx = -Math.sin(yaw), fz = Math.cos(yaw), s = side == 0 ? 1.15 : -1.15; H[0] = x - fx * 1.65 + fz * s - BenihimeArts.camX; H[1] = y + 1.75 - BenihimeArts.camY; H[2] = z - fz * 1.65 - fx * s - BenihimeArts.camZ;
    }

    // ---- thread ----
    /** From one place to another: {@code slack} 0 is straight, more hangs and winds in the air. */
    private static void thread(double x0, double y0, double z0, double x1, double y1, double z1, double slack, double half, double t, int seed, double away) {
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, l = Math.max(.05, Math.sqrt(dx * dx + dy * dy + dz * dz)), h = Math.max(.05, Math.hypot(dx, dz)); int n = away > FAR ? 5 : slack < .05 ? 4 : 22; slack *= Math.min(1.2, l / 8);
        for (int i = 0; i < n; i++) { double u = i / (n - 1.0), k = Math.sin(Math.PI * u) * slack, turn = u * 7 + seed * 1.7 + (still ? 0 : t * .22), side = Math.cos(turn) * k * .55, up = Math.sin(turn) * k * .35 + k * .45, px = x0 + dx * u - dz / h * side, py = y0 + dy * u + up, pz = z0 + dz * u + dx / h * side; set(i, px, py, pz, half * (i == 0 || i == n - 1 ? .7 : 1) * Math.min(1, .12 + away(px, py, pz) / 7)); /* thread, not rope, by the eyes of its owner */ } cord(n, away, THREAD, WHITE);
    }
    /** Steel, thin, with an eye: its point is at x, y, z and it comes from the direction d. */
    private static void pin(double x, double y, double z, double dx, double dy, double dz, double tall, double away) { double l = Math.max(.01, away(dx, dy, dz)); dx /= l; dy /= l; dz /= l; for (int i = 0; i < 5; i++) { double u = i / 4.0; set(i, x - dx * tall * u, y - dy * tall * u, z - dz * tall * u, tall * .034 * (i == 0 ? .1 : i == 4 ? .6 : i == 3 ? 1.25 : .9)); } cord(5, away, 0xD8D2DA, WHITE); }
    /** One stitch: a short pale bar with a dark edge, nothing else. */
    private static void bar(double x0, double y0, double z0, double x1, double y1, double z1, double half, double away, int c) {
        if (light) return; double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, lx = dy * z0 - dz * y0, ly = dz * x0 - dx * z0, lz = dx * y0 - dy * x0, l = Math.sqrt(lx * lx + ly * ly + lz * lz); if (l < 1e-7) return; half = Math.max(half, away * .0011); double e = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (away < 44) { double r = (half + .012 + away * .0011) / l, k = 1 + .03 / Math.max(.5, away), ex = dx / e * .018, ey = dy / e * .018, ez = dz / e * .018; int e0 = c == INK ? border() : DARK; vertex((x0 - ex - lx * r) * k, (y0 - ey - ly * r) * k, (z0 - ez - lz * r) * k, e0, 255); vertex((x0 - ex + lx * r) * k, (y0 - ey + ly * r) * k, (z0 - ez + lz * r) * k, e0, 255); vertex((x1 + ex + lx * r) * k, (y1 + ey + ly * r) * k, (z1 + ez + lz * r) * k, e0, 255); vertex((x1 + ex - lx * r) * k, (y1 + ey - ly * r) * k, (z1 + ez - lz * r) * k, e0, 255); quads++; }
        double r = half / l; vertex(x0 - lx * r, y0 - ly * r, z0 - lz * r, c, 255); vertex(x0 + lx * r, y0 + ly * r, z0 + lz * r, c, 255); vertex(x1 + lx * r, y1 + ly * r, z1 + lz * r, c, 255); vertex(x1 - lx * r, y1 - ly * r, z1 - lz * r, c, 255); quads++;
    }

    // ---- a slit in cloth ----
    /** Middle, along the cut, across it, and the radius of what it lies on (0 is flat). */
    private static double mx, my, mz, ux, uy, uz, vx, vy, vz, round;
    private static double qx, qy, qz;
    /** A place on it; {@code push}: blocks nearer to the camera, which changes nothing but what covers what. */
    private static void on(double along, double across, double push) {
        double x = ux * along + vx * across, y = uy * along + vy * across, z = uz * along + vz * across; if (round > 0) { double d = Math.max(.01, Math.hypot(mx, mz)), h = (-mz * x + mx * z) / d, in = round - Math.sqrt(Math.max(0, round * round - h * h)); x += mx / d * in; z += mz / d * in; }
        x += mx; y += my; z += mz; double k = 1 - push / Math.max(.4, away(x, y, z)); qx = x * k; qy = y * k; qz = z * k;
    }
    private static void corner(double along, double across, double push, int c) { on(along, across, push); vertex(qx, qy, qz, c, 255); }
    /**
     * {@code half}: of its length; {@code open}: half of its opening; {@code hem}: how wide the cloth is folded back. {@code from}..{@code to}: the part of the lace that is in, 0..1. {@code detail}: 2 near, 1 plain, 0 a line and two stitches.
     */
    private static void slit(double half, double open, double hem, int stitches, double from, double to, double push, int seed, int detail, double away) {
        if (light) return; double rim = .014 + away * .0013; boolean closed = open < half * .05; if (closed) hem *= .55; int stitch = closed ? INK : IVORY; /* pulled it is pale; sewn it is ink */
        if (detail == 0) { corner(-half, 0, push, DARK); corner(0, Math.max(open, .02) + rim, push, DARK); corner(half, 0, push, DARK); corner(0, -Math.max(open, .02) - rim, push, DARK); quads++; stitches = Math.min(2, stitches); }
        else {
            int n = detail == 2 ? 8 : 5; for (int i = 0; i < n; i++) {
                double a = i * 2.0 / n - 1, b = (i + 1) * 2.0 / n - 1, oa = open * lens(a), ob = open * lens(b), ha = oa + hem * edge(a), hb = ob + hem * edge(b); a *= half; b *= half; double la = i == 0 ? rim * 2 : 0, lb = i == n - 1 ? rim * 2 : 0;
                corner(a - la, ha + rim, push, DARK); corner(a - la, -ha - rim, push, DARK); corner(b + lb, -hb - rim, push, DARK); corner(b + lb, hb + rim, push, DARK); quads++; int c = (i & 1) == 0 ? CLOTH : SenkeiSwords.mix(CLOTH, SHADE, .55);
                for (int s = -1; s <= 1; s += 2) { corner(a, oa * s, push + .012, SHADE); corner(b, ob * s, push + .012, SHADE); corner(b, hb * s, push + .012, c); corner(a, ha * s, push + .012, c); quads++; if (detail == 2 && !closed) { double w = .22 * hem; corner(a, (ha - w * edge(a / half)) * s, push + .02, IVORY); corner(b, (hb - w * edge(b / half)) * s, push + .02, IVORY); corner(b, hb * s, push + .02, IVORY); corner(a, ha * s, push + .02, IVORY); quads++; } }
                if (closed) { double w = .010 + half * .012 + away * .0008; corner(a, w, push + .03, INK); corner(a, -w, push + .03, INK); corner(b, -w, push + .03, INK); corner(b, w, push + .03, INK); quads++; } else { corner(a, oa, push + .024, INK); corner(a, -oa, push + .024, INK); corner(b, -ob, push + .024, INK); corner(b, ob, push + .024, INK); quads++; }
            }
        }
        for (int i = 0; i < stitches; i++) { double u = (i + .5) / stitches; if (u < from || u > to && !(basted && (i == stitches / 2 || i == stitches - 1))) continue; double v = u * 2 - 1, w = open * lens(v) + hem * edge(v) * .85 + half * (closed ? .10 : .028), lean = ((hash(i, seed) - .5) * .10 + (i % 2 == 0 ? .045 : -.045)) * half, w0 = w * (.92 + .22 * hash(i, seed + 1)), w1 = w * (.92 + .22 * hash(i, seed + 2)); on(v * half - lean, -w0, push + .05); double x = qx, y = qy, z = qz; on(v * half + lean, w1, push + .05); bar(x, y, z, qx, qy, qz, detail == 0 ? .02 : half * .021, away, stitch); }
    }
    /** Two loose stitches already hold it, before the needle comes: it is cloth that waits to be sewn. */
    private static boolean basted;
    /** A blade leaves straight sides and two points, not an oval. */
    private static double lens(double v) { v = Math.abs(v); return (1 - v) * (1 + .35 * v); }
    private static double edge(double v) { return .35 + .65 * (1 - v * v); }
    /** On the side of a body that looks at the camera, curved with it. {@code turn}: from upright. */
    private static void onBody(double[] b, double share, double turn) {
        mx = b[0] - BenihimeArts.camX; my = b[1] + b[4] * share - BenihimeArts.camY; mz = b[2] - BenihimeArts.camZ; double d = Math.max(.3, Math.hypot(mx, mz)), out = Math.min(d * .5, b[3] * .5 + .06); double fx = mx / d, fz = mz / d; mx -= fx * out; mz -= fz * out; double c = Math.cos(turn), s = Math.sin(turn), sx = -fz, sz = fx; ux = sx * s; uy = c; uz = sz * s; vx = sx * c; vy = -s; vz = sz * c; round = b[3] * .5 + .12;
    }
    /** For who looks out of it: low on the screen, right in front of the eyes. */
    private static void onScreen(double right, double down, double turn) { double d = .8; mx = LOOK[0] * d - SIDE[0] * right * wide * d - UP[0] * down * tall * d; my = LOOK[1] * d - SIDE[1] * right * wide * d - UP[1] * down * tall * d; mz = LOOK[2] * d - SIDE[2] * right * wide * d - UP[2] * down * tall * d; double c = Math.cos(turn), s = Math.sin(turn); ux = UP[0] * c - SIDE[0] * s; uy = UP[1] * c - SIDE[1] * s; uz = UP[2] * c - SIDE[2] * s; vx = -SIDE[0] * c - UP[0] * s; vy = -SIDE[1] * c - UP[1] * s; vz = -SIDE[2] * c - UP[2] * s; round = 0; }
    private static int detail(double away, int many) { return away > FAR ? 0 : away > 15 || many > 5 && away > 7 || many > 10 ? 1 : 2; }

    // ---- Dissection ----
    private static void cut(Minecraft mc, Seam a, double now) {
        double x = a.to.x - BenihimeArts.camX, y = a.to.y + a.lift - BenihimeArts.camY, z = a.to.z - BenihimeArts.camZ, away = away(x, y, z), t = now - a.start, off = Double.isNaN(a.end) ? 0 : smooth((now - a.end) / 6); if (away > 72 || off >= 1) return; double dx = a.to.x - a.from.x, dz = a.to.z - a.from.z, l = Math.max(.1, Math.hypot(dx, dz)); dx /= l; dz /= l;
        for (int k = 0; k < 2; k++) {
            double at = k == 0 ? FIRST_CUT : SECOND_CUT, go = k == 0 ? .5 : 9.5, s = k == 0 ? 1 : -1; if (t < go || t > at + 7) continue; double hx = x + dz * s * 1.5 - dx * .7, hy = y + 2.5, hz = z - dx * s * 1.5 - dz * .7, px, py, pz, wx, wy, wz, slack; hand(mc, a, k);
            if (t < at - 2.5) { double u = smooth((t - go) / (at - 2.5 - go)), arc = Math.sin(Math.PI * u) * 1.8; px = H[0] + (hx - H[0]) * u; py = H[1] + (hy - H[1]) * u + arc; pz = H[2] + (hz - H[2]) * u; double aimed = smooth((t - at + 7) / 4); wx = (hx - H[0]) * (1 - aimed) + (x - hx) * aimed; wy = (hy - H[1] + 1) * (1 - aimed) + (y - hy) * aimed; wz = (hz - H[2]) * (1 - aimed) + (z - hz) * aimed; slack = 1.5; }
            else { double u = (t - at + 2.5) / 2.5; u = u < 1 ? u * u : 1 + .9 * smooth((t - at) / 3); px = hx + (x - hx) * u; py = hy + (y - hy) * u; pz = hz + (z - hz) * u; wx = x - hx; wy = y - hy; wz = z - hz; slack = 1.5 * (1 - smooth(u)); }
            double gone = Math.max(off, smooth((t - at - 2) / 5)), tail = Math.max(.01, away(wx, wy, wz)); if (gone < .9) { if (t < at + 3) pin(px, py, pz, wx, wy, wz, .95, away); double ex = px - wx / tail * .9, ey = py - wy / tail * .9, ez = pz - wz / tail * .9; thread(H[0] + (ex - H[0]) * gone, H[1] + (ey - H[1]) * gone, H[2] + (ez - H[2]) * gone, ex, ey, ez, slack, .017 * (1 - gone), t, k, away); }
        }
        if (!Double.isNaN(a.floor) && away < 48) { double shown = (1 - smooth((t - SECOND_CUT - 2) / 5)) * (1 - off); int n = away > 24 ? 14 : 28; for (int i = 0; i < n && shown > 0; i++) { double in = smooth((t - 1 - 6.0 * i / n) / 2) * shown; if (in <= .05) continue; double turn = i * 2 * Math.PI / n, c = Math.cos(turn), s = Math.sin(turn), fy = a.floor + .05 - BenihimeArts.camY, h = .30 * in; bar(x + c * 4 - s * h, fy, z + s * 4 + c * h, x + c * 4 + s * h, fy, z + s * 4 - c * h, .03, away, INK); } } // as far as it cuts, in running stitch
        for (int k = 0; k < a.times.size(); k++) { // from the cut, a thread goes through each one it reached
            double s = now - a.times.get(k)[0]; var who = a.caught.get(k); if (s < 7 && s >= 0) { double back = smooth((s - 1.5) / 5.5); for (int i = 0; i < Math.min(who.size(), 10); i++) { var b = who.get(i); if (!b.seen) continue; double ex = b.at[0] - BenihimeArts.camX, ey = b.at[1] + b.at[4] * .56 - BenihimeArts.camY, ez = b.at[2] - BenihimeArts.camZ; if (away(ex - x, ey - y, ez - z) < .7) continue; thread(x + (ex - x) * back, y + (ey - y) * back, z + (ez - z) * back, ex, ey, ez, .25 * back, .022 * (1 - .6 * back), t, i, away); } if (light) { float power = BenihimeArts.flash("cut" + a.id + "." + k, Math.max(0, 1 - s / 2.5)); if (power > .02F) shine(x, y, z, .9, HALO, .35 * power); }
                for (int i = 0; i < 3 * sparks && away < FAR; i++) { double turn = hash(i, k + 3) * 6.283; BenihimeArts.splinter(i + k * 9 + a.id, s, x, y, z, Math.cos(turn) * .12, .06 + .1 * hash(i, 7), Math.sin(turn) * .12, .15, away); } }
        }
        double first = a.times.isEmpty() ? Double.NaN : now - a.times.get(0)[0]; if (!Double.isNaN(first) && a.lift < 90 && a.caught.get(0).isEmpty()) { // nobody there: the air itself is cut, and closes again
            double[] air = {a.to.x, y + BenihimeArts.camY - 1, a.to.z, .02, 2}; double shut = 1 - smooth((t - SECOND_CUT - 1) / 6); onBody(air, .5, .6); round = 0; slit(.85, .16 * gash(first) * shut, .07 * shut, 8, 0, laced(first), .02, 3, detail(away, 1), away); if (t >= SECOND_CUT) { onBody(air, .5, -.6); round = 0; slit(.85, .16 * gash(t - SECOND_CUT) * shut, .07 * shut, 8, 0, laced(t - SECOND_CUT), .10, 4, detail(away, 1), away); } }
    }
    /** Whoever carries the laced seam takes more damage. It comes undone, stitch by stitch, when that ends. */
    private static void exposed(Minecraft mc, Seam a, double now) {
        if (light) return; double t = now - a.start, off = Double.isNaN(a.end) || t >= EXPOSED - 1 ? 0 : smooth((now - a.end) / 5); if (off >= 1 || !Double.isNaN(a.end) && t >= EXPOSED - 1 && now - a.end > 1) return; int many = a.bodies.size(); double out = unpicked(t);
        for (int i = 0; i < many; i++) {
            var b = a.bodies.get(i); if (!b.seen) continue; double gone = Math.max(off, Double.isNaN(b.gone) ? 0 : smooth((now - b.gone) / 5)); if (gone >= 1) continue; boolean own = inside(mc, b.id); double x = b.at[0] - BenihimeArts.camX, y = b.at[1] + b.at[4] * .55 - BenihimeArts.camY, z = b.at[2] - BenihimeArts.camZ, away = own ? .8 : away(x, y, z); if (away > 64) continue; int detail = own ? 2 : detail(away, many); double big = Mth.clamp(b.at[4] / 1.95, .5, 2.2), shut = (1 - gone) * (1 - .9 * out);
            for (int k = 0; k < Math.min(2, (int) a.size); k++) { boolean fresh = k == (int) a.size - 1; double age = fresh ? t : t + SECOND_CUT - FIRST_CUT, turn = k == 0 ? .52 : -.52, half = (own ? .30 : .56 * big) * (.75 + .25 * smooth((age + 1) / 2)) * (1 - .5 * out), open = (own ? .06 : .125 * big) * gash(age) * shut, hem = (own ? .034 : .062 * big) * shut; if (own) onScreen(k == 0 ? -.74 : .74, .80, k == 0 ? .85 : -.85); else onBody(b.at, .62, turn); slit(half, open, hem, detail == 0 ? 2 : detail == 1 ? 5 : 8, out, fresh ? laced(age) : 1, own ? k * .02 : .20 + k * .09, i * 5 + k, detail, away);
                if (detail == 2 && age > 8 && !own && k == 0) { on(-half, 0, .27); double ex = qx, ey = qy, ez = qz; for (int j = 0; j < 5; j++) { double u = j / 4.0; set(j, ex + (still ? 0 : Math.sin(now * .3 + j + i) * .05 * u) + vx * u * .12, ey - (.06 + .20 * big) * u * smooth((age - 8) / 4) * (1 - out), ez + vz * u * .12, .011 * (1 - .5 * u)); } cord(5, away, THREAD, WHITE); } }
        }
    }

    // ---- Reconstruction ----
    private static final double[] SHARE = {.68, .49, .28}, TURN = {1.15, -1.0, 1.2};
    private static void mend(Minecraft mc, Seam a, double now) {
        double t = Math.min(now - a.start, 100), off = Double.isNaN(a.end) ? 0 : smooth((now - a.end) / 6), over = Double.isNaN(a.done) ? 0 : now - a.done, fade = Math.max(off, smooth((over - 8) / 7)); if (fade >= 1) return;
        for (var b : a.bodies) {
            if (!b.seen) continue; boolean own = inside(mc, b.id); double x = b.at[0] - BenihimeArts.camX, y = b.at[1] + b.at[4] * .55 - BenihimeArts.camY, z = b.at[2] - BenihimeArts.camZ, away = own ? .8 : away(x, y, z), big = Mth.clamp(b.at[4] / 1.8, .5, 2.2); if (away > 64) return; int detail = own ? 2 : detail(away, 1);
            if (single(a)) { if (own || light || detail == 0) continue; int k = Math.floorMod(a.id, 3); double out = smooth((t - 7) / 6); onBody(b.at, SHARE[k] + .06, k == 1 ? -.9 : .9); slit(.17 * big * smooth(t / 2) * (1 - .5 * out), .045 * big * (1 - smooth((t - 1) / 4)), .02 * big * (1 - out), 4, out, clamp(t / 4), .15, a.id, detail, away); continue; }
            for (int k = 0; k < 3; k++) {
                double at = MEND_PULSE * (k + 1), sew = clamp((t - at + 9) / 7.5), open = wound(k, t), half = own ? .20 : .33 * big, since = t - at; if (own) onScreen((k - 1) * .70, k == 1 ? .50 : .58, k == 0 ? 1.15 : k == 1 ? 1.45 : -1.15); else onBody(b.at, SHARE[k], TURN[k]); double grown = smooth(t / 3); basted = true; slit(half * grown * (1 - .6 * fade), (own ? .045 : .075 * big) * open, (own ? .018 : .05 * big) * grown * (1 - fade), detail == 0 ? 2 : 7, fade, sew, own ? 0 : .16, k * 7, detail, away); basted = false;
                if (since < -9 || since > 6 || off > .5) continue; double taut = pull(t, at, 3);
                if (since < 0) { double u = sew * 2 - 1, hop = Math.sin(t * 2.2); on(u * half, hop * .10 * (own ? .5 : big), .28); double nx = qx, ny = qy, nz = qz; hand(mc, a, k % 2); if (own) { H[0] = nx + (k - 1.01) * -SIDE[0] * 1.2 - UP[0]; H[1] = ny + (k - 1.01) * -SIDE[1] * 1.2 - UP[1]; H[2] = nz + (k - 1.01) * -SIDE[2] * 1.2 - UP[2]; } if (sew < 1) pin(nx, ny, nz, ux + vx * Math.cos(t * 2.2), uy + vy * Math.cos(t * 2.2), uz + vz * Math.cos(t * 2.2), own ? .09 : .34 * big, away); thread(H[0], H[1], H[2], nx, ny, nz, (own ? .1 : .7) * (1 - taut), own ? .004 : .018, t, k, away); }
                else { double gone = smooth(since / 6), reach = (own ? .5 : 1.5 * big) * smooth((since + .6) / 1.4); for (int s = -1; s <= 1; s += 2) { on(half * s * .9, 0, .25); double ex = qx, ey = qy, ez = qz; on((half + reach) * s, (own ? .03 : .22) * s, .25); if (gone < .95) { set(0, ex + (qx - ex) * gone, ey + (qy - ey) * gone, ez + (qz - ez) * gone, (own ? .004 : .02) * (1 - gone)); set(1, (ex + qx) / 2 * (1 - gone) + qx * gone, (ey + qy) / 2 * (1 - gone) + qy * gone, (ez + qz) / 2 * (1 - gone) + qz * gone, (own ? .004 : .02) * (1 - gone)); set(2, qx, qy, qz, 0); cord(3, away, THREAD, WHITE); } } if (light && !own) { float power = BenihimeArts.flash("mend" + a.id + "." + k, Math.max(0, 1 - since / 4)); on(0, 0, .15); if (power > .02F) shine(qx, qy, qz, .75 * big, 0xFFD9DE, .45 * power); } }
            }
        }
    }

    // ---- the way ----
    private static void way(Minecraft mc, Seam a, double now) {
        boolean open = a.task == BenihimeArtS2C.WAY; double over = a.over(), shut = Double.isNaN(over) ? 0 : clamp((now - over) / 7), t = now - a.start; if (shut >= 1) return; Vec3 from = a.from, to = a.to; var who = mc.level.getEntity(a.owner); if (!open && who != null && Double.isNaN(over)) from = who.getPosition(partial);
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z, l = Math.max(.5, away(dx, dy, dz)); dx /= l; dy /= l; dz /= l; double h = Math.hypot(dx, dz), sx = h < .1 ? 1 : -dz / h, sz = h < .1 ? 0 : dx / h, wx = -dy * sz * -1, wy, wz; wx = sz * dy * -1; wy = sz * dx - sx * dz; wz = sx * dy; double wl = Math.max(.01, away(wx, wy, wz)); wx /= wl; wy /= wl; wz /= wl; if (wy < 0) { wx = -wx; wy = -wy; wz = -wz; }
        double x0 = from.x - BenihimeArts.camX, y0 = from.y + 1.12 - BenihimeArts.camY, z0 = from.z - BenihimeArts.camZ, lead = .95 + .45 * Math.abs(dy), k = clamp(-(x0 * dx + y0 * dy + z0 * dz) / l), away = Math.max(.6, away(x0 + dx * l * k, y0 + dy * l * k, z0 + dz * l * k)); if (away > 72) return; double flutter = 0; for (double[] p : a.times) { double s = now - p[0]; if (s >= 0 && s < 12) flutter = Math.max(flutter, 1 - s / 12); }
        if (!light) for (int p = 0; p < a.times.size(); p++) { double s = now - a.times.get(p)[0]; if (s < 0 || s > 7) continue; for (var b : a.caught.get(p)) if (inside(mc, b.id)) { bare = true; gate(LOOK[0] * .75, LOOK[1] * .75, LOOK[2] * .75, LOOK[0], LOOK[1], LOOK[2], -SIDE[0], -SIDE[2], UP[0], UP[1], UP[2], 1 + 2.2 * smooth((s - .5) / 6.5), 0, a.id, now); bare = false; } } // he comes out of the cloth: it is drawn back on both sides of his eyes
        double wave = still ? 0 : Math.sin(now * .9) * flutter * .10; if (!light) for (int g = 0; g < 2; g++) { double grown = open ? 1 : g == 0 ? smooth((t + .5) / 5) : smooth((t - 2.5) / 3.5), d = g == 0 ? lead : l - lead; gate(x0 + dx * d, y0 + dy * d, z0 + dz * d, dx, dy, dz, sx, sz, wx, wy, wz, grown * (1 + .16 * flutter + wave), shut, g + a.id, now); }
        double head = open ? 1 : smooth((t - .5) / (TEAR - .5)), tail = shut, len = l - lead * 2; if (len < .5 || head <= tail) return; int n = away > FAR ? 6 : 20; double lit = 0; double[] c = C;
        for (int i = 0; i < n; i++) { rail(x0, y0, z0, dx, dy, dz, sx, sz, wx, wy, wz, lead + len * (tail + (head - tail) * i / (n - 1)), now, c); set(i, c[0], c[1], c[2], .020); } cord(n, away); if (light) return;
        int many = (int) (len / (away > FAR ? 1.6 : .42)); for (int i = 0; i < many; i++) { double u = (i + .5) / many; if (u < tail || u > head) continue; rail(x0, y0, z0, dx, dy, dz, sx, sz, wx, wy, wz, lead + len * u, now, c); double tall = .13 + .09 * hash(i, a.id), lean = (hash(i, 9) - .5) * .12, jump = 0; for (double[] p : a.times) { double s = now - p[0] - u * 4; if (s > 0 && s < 5) jump = Math.max(jump, 1 - s / 5); } tall *= 1 + .8 * jump; bar(c[0] - wx * tall - dx * lean, c[1] - wy * tall - dy * lean, c[2] - wz * tall - dz * lean, c[0] + wx * tall + dx * lean, c[1] + wy * tall + dy * lean, c[2] + wz * tall + dz * lean, .017, away, INK); }
        if (!open) { rail(x0, y0, z0, dx, dy, dz, sx, sz, wx, wy, wz, lead + len * head, now, c); pin(c[0], c[1], c[2], dx, dy, dz, .8, away); }
        for (double[] p : a.times) { double s = now - p[0]; if (s < 0 || s > 8) continue; double front = smooth(s / 4), back = smooth((s - 2) / 5); for (int j = 0; j < (away > FAR ? 1 : 3); j++) { double turn = j * 2.094; for (int i = 0; i < 8; i++) { double u = back + (front - back) * i / 7, ring = .42 + .1 * j, q = turn + u * 7; set(i, x0 + dx * l * u + (sx * Math.cos(q) + wx * Math.sin(q)) * ring, y0 + dy * l * u + wy * Math.sin(q) * ring, z0 + dz * l * u + (sz * Math.cos(q) + wz * Math.sin(q)) * ring, .03 * Math.sin(Math.PI * i / 7) * (1 - back)); } cord(8, away); } } // who went through
    }
    /** The seam between both curtains, beside the way, waving a little. */
    private static void rail(double x, double y, double z, double dx, double dy, double dz, double sx, double sz, double wx, double wy, double wz, double d, double now, double[] out) { double up = -.15 + .22 * Math.sin(d * 1.15) + (still ? 0 : .04 * Math.sin(now * .12 + d)), side = .62 + .12 * Math.sin(d * .8); out[0] = x + dx * d + sx * side + wx * up; out[1] = y + dy * d + wy * up; out[2] = z + dz * d + sz * side + wz * up; }
    /** Only its curtains, for who is coming through. */
    private static boolean bare;
    /** The air cut from top to bottom and drawn back like a curtain. {@code shut}: laced up from the floor. */
    private static void gate(double x, double y, double z, double dx, double dy, double dz, double sx, double sz, double wx, double wy, double wz, double open, double shut, int seed, double now) {
        double away = Math.max(.3, away(x, y, z)); if (open <= .02) return; mx = x; my = y; mz = z; ux = wx; uy = wy; uz = wz; vx = sx; vy = 0; vz = sz; round = 0; int n = away > FAR ? 4 : away > 16 ? 8 : 12; double half = 1.22 * smooth(open * 1.6), rim = .02 + away * .0015, side = dx * x + dy * y + dz * z > 0 ? 1 : -1;
        for (int i = 0; i < n; i++) {
            double a = i * 2.0 / n - 1, b = (i + 1) * 2.0 / n - 1, oa = gap(a, open, shut), ob = gap(b, open, shut), wa = oa + drape(a, open), wb = ob + drape(b, open); a *= half; b *= half; if (!bare) { corner(a - (i == 0 ? .05 : 0), wa + rim, -.02, DARK); corner(a - (i == 0 ? .05 : 0), -wa - rim, -.02, DARK); corner(b + (i == n - 1 ? .05 : 0), -wb - rim, -.02, DARK); corner(b + (i == n - 1 ? .05 : 0), wb + rim, -.02, DARK); quads++; }
            if (oa + ob > .02 && !bare) { corner(a, oa, .03, INK); corner(a, -oa, .03, INK); corner(b, -ob, .03, INK); corner(b, ob, .03, INK); quads++; if (away < 16) for (int f = -1; f <= 1; f++) { double p = f * .5 + .08 * Math.sin(now * .06 + f), w = .035; corner(a, oa * (p - w), .035, FOLD); corner(a, oa * (p + w), .035, FOLD); corner(b, ob * (p + w), .035, FOLD); corner(b, ob * (p - w), .035, FOLD); quads++; } }
            int folds = away > 16 ? 1 : 3; for (int s = -1; s <= 1; s += 2) { for (int f = 0; f < folds; f++) { double p = f / (double) folds, q = (f + 1.0) / folds, d0 = .01 + .015 * f; int c0 = f % 2 == 0 ? SHADE : CLOTH, c1 = f % 2 == 0 ? CLOTH : SHADE;  fold(a, (oa + (wa - oa) * p) * s, d0, c0, dx, dy, dz, f); fold(b, (ob + (wb - ob) * p) * s, d0, c0, dx, dy, dz, f); fold(b, (ob + (wb - ob) * q) * s, d0, c1, dx, dy, dz, f + 1); fold(a, (oa + (wa - oa) * q) * s, d0, c1, dx, dy, dz, f + 1); quads++; } if (away < FAR) { double w = .035; corner(a, oa * s, .045, IVORY); corner(b, ob * s, .045, IVORY); corner(b, (ob + w) * s, .045, IVORY); corner(a, (oa + w) * s, .045, IVORY); quads++; } }
        }
        int laces = away > FAR ? 3 : 9; for (int i = 0; i < laces; i++) { double u = (i + .5) / laces, v = u * 2 - 1; boolean sewn = shut * 1.3 > u, ends = Math.abs(v) > .74 && !bare; if (!sewn && !ends) continue; double w = gap(v, open, shut) + .10, lean = (hash(i, seed) - .5) * .12; on(v * half - lean, -w, .07); double ex = qx, ey = qy, ez = qz; on(v * half + lean, w, .07); bar(ex, ey, ez, qx, qy, qz, .024, away, sewn ? INK : IVORY); }
    }
    /** The cloth goes back and forth: seen from the side it is a curtain, not a line. */
    private static void fold(double along, double across, double push, int c, double dx, double dy, double dz, int f) { on(along, across, push); double in = f == 0 ? 0 : (f % 2 == 1 ? .08 : -.06); vertex(qx + dx * in, qy + dy * in, qz + dz * in, c, 255); }
    private static double gap(double v, double open, double shut) { double u = (v + 1) / 2; return .56 * open * Math.pow(Math.max(0, 1 - v * v), .7) * (1 - smooth((shut * 1.35 - u) / .3)); }
    private static double drape(double v, double open) { return (.05 + .27 * Math.pow(Math.max(0, 1 - v * v), .6)) * Math.min(1, open); }

    // ---- the last stitch ----
    private static final double[] C = new double[3], W = new double[2], LINE = new double[(STEPS + 1) * 9];
    /** Into C: x, z in the world; the direction across goes to N. */
    private static double nx, nz;
    private static void place(Seam a, double u, double short0) { curve(u, W); double along = W[0] * (1 - short0), across = W[1] * (1 - short0); C[0] = a.to.x + a.ax * along - a.az * across; C[1] = a.to.z + a.az * along + a.ax * across; double slope = 2.5 * Math.cos((u * 2 - 1) * 2.5) / HALF, l = Math.sqrt(1 + slope * slope), tx = (a.ax - a.az * slope) / l, tz = (a.az + a.ax * slope) / l; nx = -tz; nz = tx; }
    private static double ground(Seam a, double u) { double q = clamp(u) * STEPS; int i = (int) Math.min(STEPS - 1, q); return Math.max(a.ground[i], a.ground[i + 1]); }
    private static void line(int i, int k, double x, double y, double z) { LINE[i * 9 + k * 3] = x; LINE[i * 9 + k * 3 + 1] = y; LINE[i * 9 + k * 3 + 2] = z; }
    /** Height of its cloth there: it stands up like a torn curtain, and higher when it is pulled together. */
    private static double height(double u, double t, double after, double loose) { double shut = shut(u, t); return TALL * full(u) * torn(u, t) * (1 + .09 * Math.sin(u * 47) * (1 - shut) - .16 * shut * Math.cos(u * 2 * Math.PI * LACES)) * (1 + .20 * shut + (after < 0 ? .22 * Math.exp(-Math.abs(t - PULSE * (1 + Math.floor(u * 4.999)) - 1)) : .65 * Math.exp(-after / 2.5))) * (1 - smooth((after - 9) / 11)) * (1 - smooth(loose / 8)); }
    private static void edgePoint(Seam a, double u, int side, double t, double after, double loose, double share, double now) { place(a, u, after < 0 ? 0 : .10 * smooth(after / 2)); double shut = shut(u, t), w = Math.max(.03, open(u, t) * (1 - smooth(loose / 8))) + .8 * full(u) * torn(u, t) * (1 - shut) * (1 - smooth(loose / 8)) * share * share + (still ? 0 : .05 * Math.sin(now * .28 + u * 17 + side) * (1 - shut) * share); E[0] = C[0] + nx * w * side - BenihimeArts.camX; E[1] = ground(a, u) + height(u, t, after, loose) * share - BenihimeArts.camY; E[2] = C[1] + nz * w * side - BenihimeArts.camZ; }
    private static final double[] E = new double[3];
    private static void last(Minecraft mc, Seam a, double now) {
        double t = now - a.start, loose = Double.isNaN(a.end) ? 0 : now - a.end, after = Double.isNaN(a.done) ? -1 : now - a.done; if (after < 0) t = Math.min(t, FINAL - .01); else t = FINAL; if (loose > 0) t = Math.min(t, a.end - a.start); if (loose > 8 || after > 20) loose = 99;
        double cx = a.to.x - BenihimeArts.camX, cy = a.to.y - BenihimeArts.camY, cz = a.to.z - BenihimeArts.camZ, k0 = clamp((-(cx * a.ax + cz * a.az) / HALF + 1) / 2), s0 = (k0 * 2 - 1) * HALF, away = Math.max(1, away(cx + a.ax * s0, cy, cz + a.az * s0)); if (away > 80) return; boolean shown = loose < 8;
        if (!light && shown) cloth(a, t, after, loose, now, away); if (shown) laces(a, t, after, loose, now, away); if (after < 6 && loose < 5) threads(mc, a, t, after, loose, now, away);
        double u = needle(t); if (loose <= 0 && t < TORN + 1 && t > .2) { place(a, u, 0); double y = ground(a, u) + .55 + .5 * Math.sin(u * 22) - BenihimeArts.camY, x = C[0] - BenihimeArts.camX, z = C[1] - BenihimeArts.camZ; pin(x, y + .1, z, nz, .32 * Math.cos(u * 22), -nx, 2.0, away); }
        for (int k = 0; k < a.times.size(); k++) { double s = now - a.times.get(k)[0]; if (s > 15) continue; pulse(mc, a, Math.min(k, SECTIONS - 1), s, k == a.times.size() - 1 && after >= 0, a.caught.get(k), t, now, away); }
    }
    private static void cloth(Seam a, double t, double after, double loose, double now, double away) {
        int n = away > LAST_FAR ? 8 : away > FAR ? 12 : away > 20 ? 20 : STEPS; double rim = .03 + away * .0016, hole = after < 0 ? 0 : 1.9; // the ground sinks under it on the last pulse
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i <= n; i++) { double u = i / (double) n; edgePoint(a, u, s, t, after, loose, 1, now); line(i, 2, E[0], E[1], E[2]); edgePoint(a, u, s, t, after, loose, .55, now); line(i, 1, E[0], E[1], E[2]); edgePoint(a, u, s, t, after, loose, 0, now); double mid = Math.abs(u * 2 - 1) * HALF / 6.2; line(i, 0, E[0], E[1] - .3 - hole * Math.max(0, 1 - mid * mid), E[2]); }
            for (int i = 0; i < n; i++) {
                int p = i * 9, q = p + 9; double tall = LINE[p + 7] - LINE[p + 1] + LINE[q + 7] - LINE[q + 1]; if (tall < .64 && torn((i + .5) / n, t) < .02) continue; double tx = LINE[q] - LINE[p], tz = LINE[q + 2] - LINE[p + 2], facing = (tz * LINE[p] - tx * LINE[p + 2]) * s; boolean lining = facing < 0; // which side of the cloth shows
                int dark = (i & 1) == 0 ? 0 : 1, low = lining ? INK : SHADE, middle = lining ? SenkeiSwords.mix(LINING, INK, .35 * dark) : SenkeiSwords.mix(CLOTH, SHADE, .3 + .5 * dark), high = lining ? SenkeiSwords.mix(LINING, SHADE, .6 * (1 - dark)) : SenkeiSwords.mix(CLOTH, SHADE, .45 * dark);
                strip(p, 0, q, low, middle); if (away < FAR) strip(p, 3, q, middle, high); else strip(p, 3, q, middle, CLOTH);
                double h = .055; top(p, q, 0, h, IVORY); if (away < 44) top(p, q, h, h + rim, DARK);
            }
        }
        if (after < 0) { int m = n; for (int i = 0; i < m; i++) { double u = i / (double) m, v = (i + 1.0) / m, wa = open(u, t) * (1 - smooth(loose / 8)), wb = open(v, t) * (1 - smooth(loose / 8)); if (wa + wb < .04) continue; place(a, u, 0); double y = Math.max(ground(a, u), ground(a, v)) + .035 + away * .001 - BenihimeArts.camY, x0 = C[0] - BenihimeArts.camX, z0 = C[1] - BenihimeArts.camZ, n0 = nx, m0 = nz; place(a, v, 0); double x1 = C[0] - BenihimeArts.camX, z1 = C[1] - BenihimeArts.camZ; vertex(x0 + n0 * wa, y, z0 + m0 * wa, INK, 255); vertex(x0 - n0 * wa, y, z0 - m0 * wa, INK, 255); vertex(x1 - nx * wb, y, z1 - nz * wb, INK, 255); vertex(x1 + nx * wb, y, z1 + nz * wb, INK, 255); quads++; } }
    }
    private static void strip(int p, int k, int q, int c0, int c1) { vertex(LINE[p + k], LINE[p + k + 1], LINE[p + k + 2], c0, 255); vertex(LINE[q + k], LINE[q + k + 1], LINE[q + k + 2], c0, 255); vertex(LINE[q + k + 3], LINE[q + k + 4], LINE[q + k + 5], c1, 255); vertex(LINE[p + k + 3], LINE[p + k + 4], LINE[p + k + 5], c1, 255); quads++; }
    private static void top(int p, int q, double low, double high, int c) { vertex(LINE[p + 6], LINE[p + 7] + low, LINE[p + 8], c, 255); vertex(LINE[q + 6], LINE[q + 7] + low, LINE[q + 8], c, 255); vertex(LINE[q + 6], LINE[q + 7] + high, LINE[q + 8], c, 255); vertex(LINE[p + 6], LINE[p + 7] + high, LINE[p + 8], c, 255); quads++; }
    /** Crossed like a corset. They hang while it is open, go straight as it is pulled, and on the end they come out from both ends to the middle. */
    private static final int LACES = 16; private static final double[] KNOT = new double[12];
    private static void laces(Seam a, double t, double after, double loose, double now, double away) {
        int n = away > LAST_FAR ? 5 : away > FAR ? LACES / 2 : LACES; for (int i = 0; i < n; i++) {
            double u = (i + .5) / n, in = smooth((t - 3 - needleAt(u)) / 2.5); if (in <= .02 || full(u) < .3) continue; int k = (int) (u * SECTIONS); double taut = Math.max(pull(t, PULSE * (k + 1), 7), pull(t, FINAL, 7)); if (after > 7 + 9 * full(u) || light) continue; int thread = SenkeiSwords.mix(THREAD, INK, smooth((shut(u, t) - .35) / .35)); if (thread == INK || shut(u, t) >= .7) thread = INK; double r = .36 / n;
            for (int s = -1; s <= (away > LAST_FAR ? -1 : 1); s += 2) {
                boolean plain = away > FAR; double[] q = KNOT; for (int j = 0; j < 4; j++) { int side = j < 2 ? s : -s; double low = j == 0 || j == 3 ? .50 : 1.0, slide = j == 0 ? -1 : j == 1 ? -.62 : j == 2 ? .62 : 1; edgePoint(a, u + r * slide, side, t, after, loose, low, now); double out = .055 + away * .0012; place(a, u + r * slide, 0); q[j * 3] = E[0] + nx * side * out; q[j * 3 + 1] = E[1] + (j == 1 || j == 2 ? .10 : 0); q[j * 3 + 2] = E[2] + nz * side * out; } // through the cloth, over its edge, across, and through again
                int m = plain ? 2 : taut > .9 ? 3 : 5; double dx = q[6] - q[3], dy = q[7] - q[4], dz = q[8] - q[5], half = .040 + .012 * taut; for (int j = 0; j < m; j++) { double w = j / (m - 1.0) * in; set(j, q[3] + dx * w, q[4] + dy * w - Math.sin(Math.PI * w) * .45 * (1 - taut) * full(u) + .02 * s, q[5] + dz * w, half); } cord(m, away, thread, thread == INK ? INK : WHITE); if (plain) continue;
                bar(q[0], q[1], q[2], q[3], q[4], q[5], half * .9, away, thread); if (in > .9) bar(q[6], q[7], q[8], q[9], q[10], q[11], half * .9, away, thread);
            }
        }
    }
    private static double needleAt(double u) { return 1.5 + u * (TORN - 1.5); }
    /** What pulls: two threads from the hands of the doll to the section whose turn it is, and long ones from all around the area. On the last pulse every one of them runs in. */
    private static void threads(Minecraft mc, Seam a, double t, double after, double loose, double now, double away) {
        double gone = Math.max(smooth(loose / 5), smooth((after - 2) / 4)); int k = after >= 0 ? SECTIONS - 1 : Math.min(SECTIONS - 1, (int) (t / PULSE)); double at = PULSE * (k + 1), taut = after >= 0 ? 1 : pull(t, at, 8), went = after >= 0 || k == 0 ? 1 : smooth((t - PULSE * k - 1) / 4);
        for (int s = 0; s < 2; s++) { hand(mc, a, s); double goal = k == 0 && t < TORN ? needle(t) : (k + .3 + .4 * s) / SECTIONS, before = (k - .7 + .4 * s) / SECTIONS, u = after >= 0 ? .4 + .2 * s : went >= 1 || k == 0 ? goal : before + (goal - before) * went; edgePoint(a, clamp(u), s == 0 ? -1 : 1, t, after, loose, .95, now); double hop = went < 1 ? Math.sin(Math.PI * went) * 1.6 : 0; if (t > 1 && gone < .95) thread(H[0] + (E[0] - H[0]) * gone, H[1] + (E[1] - H[1]) * gone, H[2] + (E[2] - H[2]) * gone, E[0], E[1] + hop, E[2], (BenihimeArts.own(a.owner, mc) ? 1.3 : 2.4) * (1 - taut), .022 * (1 - gone), t, s, away); }
        if (light && after < 0) return; int n = away > LAST_FAR ? 3 : away > FAR ? 6 : 16; double run = after < 0 ? 0 : smooth(after / 3.5); if (run >= .97) return; for (int i = 0; i < n; i++) {
            double in = smooth((t - 12 - 30.0 * ((i * 7) % n) / n) / 5) * (1 - smooth(loose / 5)); if (in <= .02) continue; double turn = (i + .5) * 2 * Math.PI / n, x = a.to.x + Math.cos(turn) * 11.6, z = a.to.z + Math.sin(turn) * 11.6, u = clamp((((x - a.to.x) * a.ax + (z - a.to.z) * a.az) / HALF * .82 + 1) / 2), side = (x - a.to.x) * -a.az + (z - a.to.z) * a.ax; edgePoint(a, u, side > 0 ? 1 : -1, t, after, loose, .9, now); double ex = E[0], ey = E[1], ez = E[2]; x -= BenihimeArts.camX; z -= BenihimeArts.camZ; double y = cy(a) + .12, tight = pull(t, FINAL, 9); if (away(ex - x, ey - y, ez - z) < 1.2) continue;
            int m = away > FAR ? 3 : 7; for (int j = 0; j < m; j++) { double q = run + (1 - run) * j / (m - 1.0), w = (1 - q) * in; set(j, ex + (x - ex) * w, ey + (y - ey) * w + Math.sin(Math.PI * w) * .55 * (1 - tight), ez + (z - ez) * w, .022 * (1 - .5 * w)); } cord(m, away); if (light || run > .1 || away > FAR) continue; for (int j = 1; j < 9; j++) { double w = j / 9.0 * in, px = ex + (x - ex) * w, py = ey + (y - ey) * w + Math.sin(Math.PI * w) * .55 * (1 - tight), pz = ez + (z - ez) * w, tick = .13 + .08 * hash(j, i); bar(px, py - tick, pz, px + .05, py + tick, pz, .016, away, INK); } }
    }
    private static double cy(Seam a) { return a.to.y - BenihimeArts.camY; }
    /** One pull: whoever is in the area is caught by a thread to the seam, and bits of thread fly where it closed. The last one does it everywhere. */
    private static void pulse(Minecraft mc, Seam a, int k, double s, boolean all, List<Body> who, double t, double now, double away) {
        if (light && away < 48) { float power = BenihimeArts.flash("last" + a.id + "." + k, Math.max(0, 1 - s / (all ? 4 : 3))); if (power > .02F) for (int i = 0; i < (all ? 5 : 1); i++) { edgePoint(a, all ? .1 + i * .2 : (k + .5) / SECTIONS, 1, t, all ? s : -1, 0, .7, now); shine(E[0], E[1], E[2], all ? 2.6 : 1.9, HALO, (all ? .42 : .32) * power); } }
        if (s < 15 && away < FAR) { int n = (all ? 12 : 4) * sparks; for (int i = 0; i < n; i++) { double u = all ? .04 + .92 * (i + .5) / n : (k + hash(i, k + 21)) / SECTIONS, turn = hash(i, k + 22) * 6.283, push = (all ? .16 : .09) * (.5 + hash(i, k + 23)); edgePoint(a, u, i % 2 == 0 ? 1 : -1, t, all ? 0 : -1, 0, .9, now); BenihimeArts.splinter(i + k * 41 + a.id, s, E[0], E[1], E[2], Math.cos(turn) * push, .10 + .16 * hash(i, 24) * (all ? 1.6 : 1), Math.sin(turn) * push, all ? .30 : .20, away); } }
        for (int i = 0; i < Math.min(who.size(), away > FAR ? 4 : 16); i++) {
            var b = who.get(i); if (!b.seen) continue; double x = b.at[0] - BenihimeArts.camX, y = b.at[1] + b.at[4] * .55 - BenihimeArts.camY, z = b.at[2] - BenihimeArts.camZ, dist = away(x, y, z), gone = smooth((s - 2) / 6), big = Mth.clamp(b.at[4] / 1.95, .5, 2.2); boolean own = inside(mc, b.id); double u = clamp((((b.at[0] - a.to.x) * a.ax + (b.at[2] - a.to.z) * a.az) / HALF + 1) / 2);
            if (gone < .95) { edgePoint(a, u, ((b.at[0] - a.to.x) * -a.az + (b.at[2] - a.to.z) * a.ax) > 0 ? 1 : -1, t, all ? s : -1, 0, .9, now); if (own) y -= .5; if (away(E[0] - x, E[1] - y, E[2] - z) > .5) for (int j = 0; j < (all && dist < 20 ? 2 : 1); j++) thread(x + (E[0] - x) * gone, y + .3 * j + (E[1] - y) * gone, z + (E[2] - z) * gone, E[0], E[1], E[2], .12 * smooth(s / 5), (all ? .024 : .018) * (1 - gone), now, i + j, dist); }
            if (light) continue; double off = smooth((s - (all ? 9 : 7)) / 4); if (off >= 1) continue; int detail = own ? 2 : Math.min(detail(dist, who.size()), all ? 2 : 1); for (int j = 0; j < (all ? 2 : 1); j++) { double turn = (k + j) % 2 == 0 ? .7 : -.7; if (own) onScreen((k + j) % 2 == 0 ? .74 : -.74, .80, (k + j) % 2 == 0 ? -.85 : .85); else onBody(b.at, .62, turn); double shut = 1 - smooth(s / 2); slit((own ? .30 : .52 * big), (own ? .06 : .10 * big) * shut, (own ? .034 : .045 * big) * (1 - off), detail == 0 ? 2 : 7, off, 1, own ? 0 : .20 + .08 * j, i + k, detail, own ? .8 : dist); }
        }
    }

    // ---- warm-up ----
    private static Seam[] dummies;
    /** Computes a frame of each of them somewhere in its life, to be thrown away. */
    static void rehearse(Minecraft mc, int turn, double t) {
        if (dummies == null) { dummies = new Seam[5]; int[] tasks = {BenihimeArtS2C.CUT, BenihimeArtS2C.EXPOSED, BenihimeArtS2C.MEND, BenihimeArtS2C.WAY, BenihimeArtS2C.STITCH}; for (int i = 0; i < 5; i++) { var a = dummies[i] = new Seam(new BenihimeArtS2C(5 + i, -1, tasks[i], 0, new Vec3(0, 0, 1), new Vec3(0, -1, 9), 2, List.of()), 0); a.ax = 1; Arrays.fill(a.ground, -1); a.sounded = STEPS + 1; a.floor = -1; var b = new Body(-2); b.at[1] = -1; b.at[2] = 8; b.at[3] = .6; b.at[4] = 1.95; b.seen = true; a.bodies = List.of(b); a.times.add(new double[]{12}); a.caught.add(List.of(b)); } }
        var a = dummies[turn % 5]; still = false; sparks = 3; LOOK[2] = 1; SIDE[0] = 1; UP[1] = 1; tall = .7; wide = 1.2; ink = true; double at = switch (turn % 5) { case 0 -> t * 1.5; case 2 -> t * 2; case 4 -> t * 3; default -> t; }; if (turn % 5 == 4) { a.done = turn % 3 == 0 ? at - 5 : Double.NaN; a.times.get(0)[0] = at - turn % 6; } draw(mc, a, at); ink = false;
    }
}
