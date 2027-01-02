package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.*;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.client.model.RyujinActionVisuals;
import com.bleachmod.common.visual.LancePath;
import net.minecraft.client.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import java.util.*;
import static com.bleachmod.client.kido.FlameMaterial.*;
import static com.bleachmod.common.visual.LancePath.*;
import static com.bleachmod.common.visual.TaimatsuPath.*;

/**
 * The Rajada of the Shikai of Ryujin Jakka (ep. 372, 51.5 to 54.1 s): the point of his sword on the ground, one line of light, and one thick lance of fire that runs along it and bursts in a star on whoever it takes. Its point is where the rule hurts on that tick.
 * It is a small blow that comes back every few seconds: it lights what it passes, and the sky and the colour of the world stay as they are. (There, everything goes dark for it.)
 * One shape, and not many strokes: what is around it is only the line it follows and one thread.
 */
public final class FlameLance {
    private record Star(int who, double x, double y, double z, double born, double big) { }
    private static final class Lance {
        final int owner; final double start, x, y, z, fx, fz; double cut = 1e9, far = REACH + .9; boolean wall; /** The ground along its way, by block. */ final double[] floor = new double[11]; final List<Star> stars = new ArrayList<>(); final FlameAir.Mark[] marks = new FlameAir.Mark[5]; int heard; boolean smoked, burst;
        Lance(int owner, double start, Vec3 at, Vec3 way) { this.owner = owner; this.start = start; x = at.x; y = at.y; z = at.z; fx = way.x; fz = way.z; }
        double ground(double r) { r = Mth.clamp(r, 0, floor.length - 1.001); int i = (int) r; return floor[i] + (floor[i + 1] - floor[i]) * (r - i); }
    }
    private static final List<Lance> ALL = new ArrayList<>(); private static final int MOST = 8; /** Height of its middle over the ground. */ private static final double UP = .78;
    private FlameLance() { }
    static void clear() { ALL.clear(); }
    static boolean any() { return !ALL.isEmpty(); }
    /** Ticks since this body called it, or -1. */ public static double age(int owner, double now) { for (int i = ALL.size() - 1; i >= 0; i--) { var l = ALL.get(i); if (l.owner == owner && l.cut > 1e8) return now - l.start; } return -1; }
    private static double left(Lance l, double now) { return 1 - clamp((now - l.cut) / 5); }
    /** Whoever it struck stands dark before the star. */
    static double holds(Entity who, double now) { double k = 0; for (var l : ALL) for (var s : l.stars) if (s.who == who.getId()) k = Math.max(k, smooth((now - s.born) / 1.2) * (1 - smooth((now - s.born - 6) / 6))); return k; }
    static void near(Set<Integer> to) { for (var l : ALL) { to.add(l.owner); for (var s : l.stars) if (s.who >= 0) to.add(s.who); } }
    /** The server says that this body took fire: if a lance is there, it was the lance. */
    static void caught(int id, double now) {
        var mc = Minecraft.getInstance(); if (mc.level == null || !(mc.level.getEntity(id) instanceof LivingEntity who)) return;
        for (var l : ALL) { double t = now - l.start, dx = who.getX() - l.x, dz = who.getZ() - l.z, along = dx * l.fx + dz * l.fz, side = Math.abs(dx * l.fz - dz * l.fx); if (t < FIRST - 1 || t > LAST + 4 || along < -1.5 || along > REACH + 2.5 || side > 2.6 || l.owner == id || l.stars.stream().anyMatch(s -> s.who == id)) continue;
            l.stars.add(new Star(id, who.getX() - l.fx * .25, who.getY() + Math.min(1.25, who.getBbHeight() * .62), who.getZ() - l.fz * .25, now, 1)); hit(mc, l, who.getX(), who.getY() + 1, who.getZ(), 1); return; }
    }
    private static void hit(Minecraft mc, Lance l, double x, double y, double z, double much) { FlameSound.play(mc, SoundEvents.GENERIC_EXPLODE, x, y, z, (float) (1.0 * much), .92F); FlameSound.play(mc, SoundEvents.FIRECHARGE_USE, x, y, z, (float) (1.1 * much), .62F); }

    // ---- on each tick ----
    private static Vec3 clip(Minecraft mc, Vec3 from, Vec3 to) { var hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation(); }
    static void tick(Minecraft mc, double now) {
        for (int owner : RyujinActionVisuals.casters()) {
            var v = RyujinActionVisuals.cast(owner, "flame_barrage"); if (v == null || !(mc.level.getEntity(owner) instanceof AbstractClientPlayer)) continue; double old = mc.level.getGameTime() - v.start(), start = now - old; if (ALL.stream().anyMatch(l -> l.owner == owner && Math.abs(l.start - start) < 12)) continue;
            if (ALL.size() >= MOST) ALL.remove(0); var l = new Lance(owner, start, v.origin(), v.forward()); ALL.add(l); var wall = clip(mc, new Vec3(l.x, l.y + .6, l.z), new Vec3(l.x + l.fx * (REACH + .5), l.y + .6, l.z + l.fz * (REACH + .5))); if (wall != null) { l.wall = true; l.far = Math.max(.9, Math.hypot(wall.x - l.x, wall.z - l.z) - .12); }
            for (int i = 0; i < l.floor.length; i++) { double r = Math.min(i, l.far); var down = clip(mc, new Vec3(l.x + l.fx * r, l.y + 1, l.z + l.fz * r), new Vec3(l.x + l.fx * r, l.y - 3, l.z + l.fz * r)); l.floor[i] = down == null ? 0 : Math.max(-.6, down.y - l.y); } // it goes straight, as the rule does, and only leans on the ground a little
        }
        for (var it = ALL.iterator(); it.hasNext(); ) {
            var l = it.next(); double t = now - l.start, k = left(l, now); if (t > ENDS || now - l.cut > 7) { it.remove(); continue; } if (l.cut > 1e8 && t < LAST && t > 1 && RyujinActionVisuals.cast(l.owner, "flame_barrage") == null) l.cut = now; // somebody broke his guard
            double own = FlameArts.eyes(mc) == l.owner ? .62 : 1, tip = tip(t, l.far), px = l.x + l.fx * tip, pz = l.z + l.fz * tip, py = l.y + l.ground(tip) + UP; if (t > 6 && t < 24) FlameAir.heat(l.x + l.fx * tip * .6, l.y, l.z + l.fz * tip * .6, 4);
            if (l.cut < 1e8) continue;
            if (l.heard == 0 && t >= TOUCHES - 1.2) { l.heard = 1; if (t < 5) { FlameSound.play(mc, SoundEvents.GRINDSTONE_USE, l.x, l.y, l.z, (float) (.30 * own), .62F); FlameSound.play(mc, SoundEvents.FIRECHARGE_USE, l.x, l.y, l.z, (float) (.35 * own), .50F); } }
            if (l.heard == 1 && t >= FIRST - .6) { l.heard = 2; if (t < 10) { FlameSound.play(mc, SoundEvents.BLAZE_SHOOT, l.x + l.fx * 2, l.y + 1, l.z + l.fz * 2, (float) (1.0 * own), .58F); FlameSound.play(mc, SoundEvents.ENDER_DRAGON_FLAP, l.x + l.fx * 3, l.y + 1, l.z + l.fz * 3, (float) (1.2 * own), .72F); FlameSound.play(mc, SoundEvents.PLAYER_ATTACK_SWEEP, l.x, l.y + 1, l.z, (float) (.9 * own), .62F); } }
            for (int i = 0; i < l.marks.length; i++) { double r = .7 + i * 1.75; if (r > l.far - .3) break; if (l.marks[i] == null && t >= FIRST && tip >= r) l.marks[i] = FlameAir.mark(l.x + l.fx * r, l.y + l.ground(r), l.z + l.fz * r, 1.28, 0, now, 70, 150); else if (l.marks[i] != null && t < LAST + 4) l.marks[i].fed = now; }
            if (!l.burst && t >= arrives(l.far)) { l.burst = true; if (l.stars.isEmpty()) { double off = l.wall ? .30 : 0; l.stars.add(new Star(-1, px - l.fx * off, py, pz - l.fz * off, now, l.wall ? .9 : .66)); hit(mc, l, px, py, pz, l.wall ? .8 : .45); } }
            if (!l.smoked && t > LAST + 5 && k > .9) { l.smoked = true; double r = Math.min(l.far - .4, 6); if (r > 1) FlameEmbers.smoke(l.x + l.fx * r, l.y + l.ground(r) + .5, l.z + l.fz * r, 1.3, 3, 8, now); }
        }
    }

    // ---- one frame ----
    private static final double[][] W = new double[24][4]; private static final double[] A = new double[6];
    /** A tongue drawn towards the eyes: {@code w} are its places from its point to its tail and half its width on each; its border is where that width ends. */
    private static void blade(Lance l, int n, Vec3 cam, double run, double heat, double torn, double teeth, int seed) { blade(l, n, cam, run, heat, torn, teeth, seed, 0); }
    /** {@code length}: it is the lance itself, so long; its shape and its barbs are worked out for each dot, inside of this strip. */
    private static void blade(Lance l, int n, Vec3 cam, double run, double heat, double torn, double teeth, int seed, double length) {
        double u = 0; int c = 5; for (int i = 0; i < n; i++) { double[] p = W[i], b = W[Math.max(0, i - 1)], d = W[Math.min(n - 1, i + 1)]; if (i > 0) u += Math.sqrt(Math.pow(p[0] - b[0], 2) + Math.pow(p[1] - b[1], 2) + Math.pow(p[2] - b[2], 2)); double tx = d[0] - b[0], ty = d[1] - b[1], tz = d[2] - b[2], ex = cam.x - l.x - p[0], ey = cam.y - l.y - p[1], ez = cam.z - l.z - p[2], sx = ty * ez - tz * ey, sy = tz * ex - tx * ez, sz = tx * ey - ty * ex, q = 1 / Math.max(1e-6, Math.sqrt(sx * sx + sy * sy + sz * sz));
            for (int j = 0; j < c; j++) { double v = (j - 2) / 2.0, dv = v * p[3]; int k = i * c + j; at(k, l.x + p[0] + sx * q * dv, l.y + p[1] + sy * q * dv, l.z + p[2] + sz * q * dv); U[k] = (float) (u - run); V[k] = (float) dv; double close = Math.sqrt(X[k] * X[k] + Y[k] * Y[k] + Z[k] * Z[k]); look(k).set(heat, i / (n - 1.0), 0, length / 4, Math.max(torn, 1 - smooth((close - 1.3) / 1.5)), p[3], teeth * Math.min(1, p[3] / .3)); } }
        sheet(n, c, LANCE, seed, Double.NaN, 0);
    }
    static void draw(Minecraft mc, double now, float partial, Vec3 cam) {
        for (var l : ALL) {
            double t = now - l.start, gone = 1 - left(l, now), away = cam.distanceTo(new Vec3(l.x + l.fx * 4, l.y + 1, l.z + l.fz * 4)); if (t < 1 || away > 100 || gone >= 1) continue; boolean own = FlameArts.eyes(mc) == l.owner; double calm = VisualComfort.reducedMotion() ? .5 : 1;
            sword(l, t, gone, cam, own); line(l, t, gone, cam); lance(l, t, calm, gone, cam); behind(l, t, calm, gone, cam, away);
            for (var s : l.stars) star(l, s, now - s.born, gone, cam);
            if (t > FIRST - .5 && t < LAST + 7) { double r = tip(t, l.far), lit = smooth((t - 5.5) / 1.5) * (1 - lost(t, l.far)) * (1 - gone); OwnLight.lamp(l.x + l.fx * (r - .6), l.y + l.ground(r) + 1, l.z + l.fz * (r - .6), 1, .60F, .24F, 10, 1.05 * lit); }
        }
    }
    /** His sword touches the ground: one point of light, and then the fire comes out of the steel in few thick pieces. */
    private static void sword(Lance l, double t, double gone, Vec3 cam, boolean own) {
        if (own || t < TOUCHES - .6 || t > 10 || !BladeTrail.point(l.owner, A)) return; double px = A[0] - l.x, py = A[1] - l.y, pz = A[2] - l.z, gx = A[3] - l.x, gy = A[4] - l.y, gz = A[5] - l.z, k = smooth((t - TOUCHES + .6) / .8) * (1 - smooth((t - 7.5) / 2.2)); if (k < .02) return;
        for (int j = 0; j < 3; j++) { double on = j == 0 ? 0 : .10 + .38 * (j - 1), since = t - (j == 0 ? TOUCHES : 4 + .35 * j); if (since < 0) continue; double len = (j == 0 ? .8 : .7 + .4 * chance(j * 7)) * out(since / 2), bx = px + (gx - px) * on, by = Math.max(.05, py + (gy - py) * on), bz = pz + (gz - pz) * on, rise = j == 0 ? .25 : .10 + .25 * chance(j * 3); int n = 10;
            for (int i = 0; i < n; i++) { double s = 1 - i / (n - 1.0); W[i][0] = bx + l.fx * len * s; W[i][1] = by + rise * s * s + .06 * Math.sin(s * 5 - t); W[i][2] = bz + l.fz * len * s; W[i][3] = (.10 + .12 * chance(j * 5)) * Math.pow(Math.sin(Math.PI * (.06 + .88 * (1 - s))), .7) * k + .002; } blade(l, n, cam, -t * .35, .5, Math.max(gone, smooth((since - 2.6) / 2.4)), .10, 40 + j); }
    }
    /** The one line it will follow. */
    private static void line(Lance l, double t, double gone, Vec3 cam) {
        if (t < LINE || t > arrives(l.far) + 1) return; double to = LancePath.line(t, l.far), from = t < FIRST ? 0 : Math.min(to, tip(t, l.far) - .3), fade = Math.max(gone, smooth((t - arrives(l.far) + 1) / 1.5)); if (to - from < .1) return; int n = 12; for (int i = 0; i < n; i++) { double s = i / (n - 1.0), r = from + (to - from) * (1 - s) * (1 - s); W[i][0] = l.fx * r; W[i][1] = l.ground(r) + UP * smooth((r + .9) / 3.4); W[i][2] = l.fz * r; W[i][3] = .060 * Math.min(1, .25 + 6 * s) + .002; } blade(l, n, cam, 0, 1.5, fade, 0, 30);
    }
    /** The lance: one strip that looks at the eyes, and in it one body with its barbs. */
    private static void lance(Lance l, double t, double calm, double gone, Vec3 cam) {
        double lost = Math.max(lost(t, l.far), gone); if (t < FIRST - .7 || lost >= 1) return; double grow = smooth((t - FIRST + .7) / 1.2), tip = tip(t, l.far) * (t < FIRST ? grow : 1), len = Math.max(.6, body(t, l.far)), rx = -l.fz, rz = l.fx; int n = 24;
        for (int i = 0; i < n; i++) { double s = i / (n - 1.0), r = tip - len * s; W[i][0] = l.fx * r; W[i][1] = l.ground(r) + UP - .22 * s * s; W[i][2] = l.fz * r; W[i][3] = Math.min(1.12, .05 + len * s * .75); } blade(l, n, cam, t * .9 * calm, 1, lost, 0, 31, len);
        if (tip > 1.8) { double big = .44 + .10 * Math.sin(t * .8); int m = 22; for (int i = 0; i < m; i++) { double s = i / (m - 1.0), r = tip + .3 - 3.6 * s; W[i][0] = l.fx * r + rx * big * Math.sin(2.7 * s); W[i][1] = l.ground(r) + UP + .58 * Math.sin(2.9 * s); W[i][2] = l.fz * r + rz * big * Math.sin(2.7 * s); W[i][3] = .026 * Math.pow(Math.sin(Math.PI * (.04 + .92 * s)), .5) + .002; } blade(l, m, cam, 0, 1.2, lost, 0, 44); } // one thread over it, and no more
    }
    /** What stays on its way: a few tongues, no two alike, where the fire happened to take. */
    private static void behind(Lance l, double t, double calm, double gone, Vec3 cam, double away) {
        double rx = -l.fz, rz = l.fx; for (int j = 0; j < 8; j++) { int h = j * 13 + Math.floorMod((int) (l.start * 3), 89); double r = 7.9 * (j + 1.5 * chance(h) - .25) / 8, size = chance(h + 1); size *= size; double since = t - FIRST - (r - .9) - .6 - 4 * chance(h + 2), life = 4 + 13 * chance(h + 3) * (.4 + .6 * size), q = since / life; if (r < .5 || r > l.far - .2 || q <= 0 || q >= 1) continue; double side = (chance(h + 4) - .5) * 1.7, high = (.22 + 1.35 * size) * out(since / 2.2) * (1 - .45 * q), lean2 = (chance(h + 5) - .3) * 1.1, over = (chance(h + 6) - .5) * .8; int m = 10;
            for (int i = 0; i < m; i++) { double s = i / (m - 1.0), sway = .10 * Math.sin(s * 4 - t * .6 * calm + h) * s; W[i][0] = l.fx * (r + lean2 * s * s * high) + rx * (side + over * s * s * high + sway); W[i][1] = l.ground(r) + high * s - .05; W[i][2] = l.fz * (r + lean2 * s * s * high) + rz * (side + over * s * s * high + sway); W[i][3] = (.07 + .15 * size) * Math.pow(1 - s, .85) * Math.min(1, s * 5 + .3) + .002; } FlameBody.flame(l.x, l.y, l.z, W, m, cam, t * .45 * calm, 2.4, .9, 1, .5, Math.max(gone, smooth((q - .45) / .55)), .18, 50 + j, ALIVE); }
        if (t > FIRST + 2 && t < ENDS - 14) { double r = Math.min(4, l.far * .5); FlameEmbers.climb(l.x + l.fx * r, l.y + l.ground(r), l.z + l.fz * r, .2, 2.6, 3.4, away > 40 ? 6 : 14, 23, t + l.start, smooth((t - 8) / 3) * (1 - smooth((t - 22) / 10)) * (1 - gone), .036); }
    }
    /** The star it opens: wide rays behind whoever was struck, who stays a dark shape before them, and a small white one where it went in (ep. 372, 53.8 to 54.1 s). Seen from wherever it is seen. Who is struck sees past it. */
    private static void star(Lance l, Star s, double since, double gone, Vec3 cam) {
        double lost = Math.max(starLost(since), gone), open = LancePath.star(since); if (since <= 0 || lost >= 1) return; double cx = s.x - l.x, cy = s.y - l.y, cz = s.z - l.z, vx = cam.x - s.x, vy = cam.y - s.y, vz = cam.z - s.z, q = 1 / Math.max(.2, Math.sqrt(vx * vx + vy * vy + vz * vz)); vx *= q; vy *= q; vz *= q; double rx = vz, rz = -vx, rl = 1 / Math.max(1e-4, Math.hypot(rx, rz)); rx *= rl; rz *= rl; double ux = vy * rz, uy = vz * rx - vx * rz, uz = -vy * rx; if (uy < 0) { ux = -ux; uy = -uy; uz = -uz; } boolean mine = s.who >= 0 && s.who == FlameArts.eyes(Minecraft.getInstance());
        double close = cam.distanceTo(new Vec3(s.x, s.y, s.z)), torn = Math.max(lost, 1 - smooth((close - 1.6) / 1.5)); if (mine || torn >= .98) return;
        for (int layer = 0; layer < 2; layer++) { double far = (layer == 0 ? 2.75 : .95) * s.big * open, back = s.who < 0 ? .10 + .12 * layer : layer == 0 ? -.55 : .34, wide = far * 1.06; for (int k = 0; k < 4; k++) { double x = (k % 2 == 0 ? -1 : 1) * wide, y = (k < 2 ? -1 : 1) * wide; at(k, l.x + cx + rx * x + ux * y + vx * back, l.y + cy + uy * y + vy * back, l.z + cz + rz * x + uz * y + vz * back); U[k] = (float) x; V[k] = (float) y; look(k).set(layer == 0 ? 0 : 1.5, far / 3, 1, 0, torn, 1, 0); }
            sheet(2, 2, LANCE, Math.floorMod(s.who * 5 + (int) (l.start * 3), 200) + layer, Double.NaN, 0); }
        OwnLight.lamp(s.x, s.y, s.z, 1, .66F, .30F, 7.5 * s.big, 1.25 * s.big * smooth(since / .8) * (1 - lost));
    }
}
