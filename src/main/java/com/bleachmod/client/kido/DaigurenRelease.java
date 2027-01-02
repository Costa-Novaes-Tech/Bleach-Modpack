package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.kido.DaigurenBody.Body;
import com.bleachmod.client.kido.IceBrush.Spine;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.common.visual.HyorinmaruTimeline;
import net.minecraft.client.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import java.util.*;
import static com.bleachmod.client.kido.IceBrush.*;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.client.kido.SteelArts.out;
import static com.bleachmod.common.visual.IceDragonPath.*;

/**
 * The birth of the Bankai on screen (ep. 48, 60, 104, 382; ch. 170): cold at his feet, needles at the guard, and out of the frozen ground one dragon, enormous, that flies around, stops above him, roars, and winds itself around him in rings. It does not go away: its head bites the sword and is his arm, the rings open and are his wings, its end is his tail.
 * Ticks are those of {@link HyorinmaruTimeline}: the voice, the roar, the change of form and the wave that hurts stay where they were. Places are blocks from his feet: x to his right, y ahead, z up.
 */
final class DaigurenRelease {
    /** It leaves the ground; it stops above him; it throws itself down; it is around him and the form changes. */
    static final double RISE = 86, DIVE = 220, BORN = HyorinmaruTimeline.COMMIT; private static final double LONG = 25, WIDE = .96, TURNS = 3.15;
    /** Tick, then place. */
    private static final double[][] WAY = {{82, 0, -7.4, -4.5}, {92, .2, -7.4, 1.2}, {106, 2.2, -7.9, 8.0}, {121, 7.0, -5.2, 12.0}, {137, 8.4, .8, 11.2}, {152, 4.2, 5.0, 8.8}, {167, -3.6, 5.2, 7.4}, {182, -7.4, .4, 8.4}, {194, -4.8, -4.6, 9.2}, {205, -.9, -4.2, 8.6}, {214, .1, -2.9, 7.9}, {DIVE, 0, -2.3, 7.4}};
    private DaigurenRelease() { }

    /** What one release found out and keeps. */
    static final class Kept { final Map<Integer, Double> ground = new HashMap<>(); int heard; double burst = Double.NaN; }
    private static Kept kept; private static double ox, oy, oz, fx, fz, t; private static boolean still;
    private static double wx(double x, double y) { return ox - fz * x + fx * y; }
    private static double wz(double x, double y) { return oz + fx * x + fz * y; }

    // ---- where it is ----
    private static final double[] V = new double[3];
    private static double slope(int i, int k) { int a = Math.max(0, i - 1), b = Math.min(WAY.length - 1, i + 1); return (WAY[b][k] - WAY[a][k]) / (WAY[b][0] - WAY[a][0]); }
    /** The place its head had at tick {@code at}, as the rings are now, at {@code now}: once it is around him they close on him. */
    private static void place(double at, double now, double[] to) {
        if (at <= DIVE) { if (now > 226) { place(DIVE + 1e-4, now, to); double a = to[0], b = to[1], c = to[2], w = Math.exp(-(DIVE - at) / 11); place(at, 0, to); to[0] += a * w; to[1] += (b + 2.3) * w; to[2] += (c - 7.4) * w; return; } int i = 0; while (i < WAY.length - 2 && WAY[i + 1][0] < at) i++; double h = WAY[i + 1][0] - WAY[i][0], u = clamp((at - WAY[i][0]) / h), u2 = u * u, u3 = u2 * u; for (int k = 1; k < 4; k++) to[k - 1] = (2 * u3 - 3 * u2 + 1) * WAY[i][k] + (u3 - 2 * u2 + u) * h * slope(i, k) + (3 * u2 - 2 * u3) * WAY[i + 1][k] + (u3 - u2) * h * slope(i + 1, k); return; }
        double u = clamp((at - DIVE) / (BORN - DIVE)), e = .35 * u + .65 * u * u, an = Math.PI + 2 * Math.PI * TURNS * e, tight = smooth((now - 226) / 9), r = (2.3 + .5 * Math.sin(Math.PI * u) - 1.25 * u) * (1 - tight) + (1.18 + .16 * Math.sin(u * 9) - .30 * smooth((u - .86) / .14)) * tight, high = (7.4 - 6.7 * Math.pow(u, .9)) * (1 - tight) + (2.85 - 2.45 * u + .55 * smooth((u - .85) / .15)) * tight; to[0] = Math.sin(an) * r; to[1] = Math.cos(an) * r; to[2] = high;
    }
    private static final int STEPS = 318; private static final double[] RUN = new double[STEPS + 1];
    static { double[] a = new double[3], b = new double[3]; place(82, 0, a); for (int i = 1; i <= STEPS; i++) { place(82 + i * .5, 0, b); RUN[i] = RUN[i - 1] + Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); System.arraycopy(b, 0, a, 0, 3); } }
    private static double run(double at) { double p = Math.max(0, Math.min(STEPS, (at - 82) * 2)); int i = Math.min(STEPS - 1, (int) p); return RUN[i] + (RUN[i + 1] - RUN[i]) * (p - i); }
    private static double when(double run) { if (run <= 0) return 82; int low = 0, high = STEPS; while (high - low > 1) { int m = (low + high) / 2; if (RUN[m] < run) low = m; else high = m; } return 82 + .5 * (low + (RUN[high] > RUN[low] ? (run - RUN[low]) / (RUN[high] - RUN[low]) : 0)); }
    /** It is huge in the sky and only as thick as an arm around him. */
    private static double size(double at) { return 1 - .70 * smooth((at - DIVE) / 8); }

    // ---- one frame ----
    static void draw(Kept k, Vec3 anchor, Vec3 way, double elapsed, Body b, boolean eyes) {
        kept = k; ox = anchor.x; oy = anchor.y; oz = anchor.z; fx = way.x; fz = way.z; t = elapsed; still = VisualComfort.reducedMotion(); double off = away(ox, oy + 4, oz); if (off > 130) return; far = off > 60; near = eyes ? 1.2 : 0; boolean few = Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL;
        if (Double.isNaN(k.burst) && t >= BORN && (b != null && !Double.isNaN(b.born) || t > BORN + 5)) k.burst = t; sounds();
        needles(b); sheet(); cold(few); wave(few); crown(); if (!Double.isNaN(k.burst)) rings(t - k.burst, few); else if (!eyes || t < DIVE) dragon(b); near = 0; // the rings are not for the eyes in the middle of them: they would see only that
    }
    /** The air of it, apart. */
    static void air(Kept k, Vec3 anchor, Vec3 way, double elapsed) {
        kept = k; ox = anchor.x; oy = anchor.y; oz = anchor.z; fx = way.x; fz = way.z; t = elapsed; still = VisualComfort.reducedMotion(); if (Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL || away(ox, oy, oz) > 90) return; double lit = .45 + .55 * (1 - DaigurenShow.night()); int n = still ? 9 : 22;
        for (int i = 0; i < n && t < 130; i++) { double born = 4 + 60 * chance(i * 3L), life = 46 + 26 * chance(i * 5L), a = t - born, f = a / life; if (f <= 0 || f >= 1) continue; double an = 6.2832 * chance(i * 7L), r = .4 + 4.4 * f; puff(wx(Math.sin(an) * r, Math.cos(an) * r - f), oy + .20 + .12 * chance(i * 9L), wz(Math.sin(an) * r, Math.cos(an) * r - f), .8 + 1.1 * f, .34 + .26 * f, .62 * Math.min(1, a / 8) * (1 - f), i, lit); } // it pours from him over the ground
        for (int i = 0; i < n; i++) { double a = t - RISE - 2 - 5 * chance(i * 11L), life = 34 + 20 * chance(i * 13L), f = a / life; if (f <= 0 || f >= 1) continue; double an = 6.2832 * chance(i * 15L), r = 1 + 4.5 * (1 - Math.exp(-3 * f)); puff(wx(Math.sin(an) * r, -7.4 + Math.cos(an) * r), oy + .5 + 2.6 * chance(i * 17L) * f, wz(Math.sin(an) * r, -7.4 + Math.cos(an) * r), 1.4 + 1.6 * f, .9 + .9 * f, .70 * Math.min(1, a / 3) * (1 - f), i + 30, lit); } // where it broke the ground
        double d = front(); if (d > 0) for (int i = 0, m = still ? 16 : 44; i < m; i++) { double y = d - 6 * Math.pow(chance(i * 19L + (long) (d / 9)), 1.5), age = (d - y) / 1.5, x = (chance(i * 21L) - .5) * 2 * (1 + Math.max(0, y)) * .92; if (y < 3 || y > 36) continue; double gone = Math.max(t > 260 ? smooth((t - 260) / 14) : 0, 1 - clamp((away(wx(x, y), oy + 1, wz(x, y)) - 4) / 5)); puff(wx(x, y), level((int) Math.round(x * 2), (int) Math.round(y * 2)) + .55 + .2 * age, wz(x, y), 1.3 + .25 * age, .70 + .15 * age, .56 * (1 - age / 5) * (1 - gone), i + 60, lit); }
        if (!Double.isNaN(k.burst)) { double a = t - k.burst; for (int i = 0; i < n; i++) { double life = 20 + 16 * chance(i * 23L), f = a / life; if (f <= 0 || f >= 1) continue; double an = 6.2832 * i / n, r = 1.3 + 3.4 * (1 - Math.exp(-3 * f)); puff(wx(Math.sin(an) * r, Math.cos(an) * r), oy + .4 + 2.2 * chance(i * 25L) - .3 * f, wz(Math.sin(an) * r, Math.cos(an) * r), .9 + 1.3 * f, .7 + .8 * f, .70 * (1 - f), i + 110, lit); } }
    }
    static void lamps(Kept k, Vec3 anchor, Vec3 way, double elapsed) {
        if (!OwnLight.lights() || elapsed < RISE) return; kept = k; ox = anchor.x; oy = anchor.y; oz = anchor.z; fx = way.x; fz = way.z; t = elapsed; double power = .55 + .55 * DaigurenShow.night(); if (!Double.isNaN(k.burst)) { double a = t - k.burst; lamp(0, 0, 2.4, 12, 2.1 * Math.exp(-a / 7) * (VisualComfort.flash() < 1 ? .4 : 1)); return; }
        double head = run(Math.min(t, BORN)); for (int i = 0; i < 5; i++) { double at = when(head - 1 - i * 4.5); if (at <= 84) break; place(at, t, V); lamp(V[0], V[1], V[2], i == 0 ? 11 : 9, power * (i == 0 ? 1.3 : .8) * (1 + 1.4 * light(i * 4.5))); }
    }
    private static void lamp(double x, double y, double z, double reach, double power) { OwnLight.lamp(wx(x, y), oy + z, wz(x, y), .561F, .816F, .925F, reach, power); }

    // ---- the dragon ----
    private static final Spine LINE = new Spine(); private static final double[] Q = new double[14];
    /** The light runs from its end to its head while it gathers breath; the rings turn white as they close. */
    private static double light(double b) { double run = (t - 205) / 11, wave = .80 * Math.exp(-Math.pow((1 - b / LONG - run * 1.15) / .13, 2)) * (run > 0 && run < 1.3 ? 1 : 0); return Math.min(1, Math.max(wave, Math.max(.45 * Math.exp(-Math.pow((t - 217) / 3.0, 2)), smooth((t - 233 - b * .08) / 6)))); }
    private static void dragon(Body b) {
        if (t < 83 || still && t < 214) return; double at0 = Math.min(t, BORN), head = run(at0), hold = smooth((t - 235) / 5); double[] bite = hold > 0 && b != null && time - b.held < 1.6 ? b.blade : null; LINE.clear();
        for (int i = 0; i < Spine.MOST; i++) { double d = LONG * i / (Spine.MOST - 1.0), run = head - d; if (run <= 0) break; double at = when(run); place(at, t, V); double k = size(at), r = WIDE * k * Math.min(1, .66 + d * .16) * (1 - .88 * Math.pow(d / LONG, 2.6)); if (at < DIVE) { V[0] += .42 * Math.sin(d * .62 - t * .16) * clamp(d / 5) * (1 - hold); V[2] += .36 * Math.cos(d * .52 - t * .14) * clamp(d / 5) * (1 - hold); }
            double x = wx(V[0], V[1]), y = oy + V[2], z = wz(V[0], V[1]); if (bite != null) { double w = hold * Math.exp(-d / 1.1); x += (bite[0] - bite[3] * .76 - x) * w; y += (bite[1] - bite[4] * .76 - y) * w; z += (bite[2] - bite[5] * .76 - z) * w; /* behind the star: its mouth ends there */ } LINE.add(x, y, z, r, light(d)); }
        if (LINE.n < 3) return; LINE.close(0, 1, 0); double k = size(at0); serpent(LINE, 2.05 * k, 8, 1.15 * k, .5 * k, 3, 0);
        double step = .62 * k + .08; for (int i = 0, n = Math.min(60, (int) (LINE.length * .8 / step)); i < n && !far; i++) { LINE.at(.5 * k + i * step, Q); at(Q[0], Q[1], Q[2]); double l = step / .34 * 1.05; axes(Q[3] * l, Q[4] * l, Q[5] * l, Q[6] * Q[12], Q[7] * Q[12], Q[8] * Q[12], Q[9] * Q[12], Q[10] * Q[12], Q[11] * Q[12]); ice(SCUTE, SHARD, 0, Q[13], 0, i * 5, .014 * k, away(Q[0], Q[1], Q[2])); }
        // The head looks where it goes; above him it turns to the front and roars.
        LINE.at(0, Q); double dx = -Q[3], dy = -Q[4], dz = -Q[5], face = smooth((t - 198) / 10) * (1 - smooth((t - 223) / 3)), gx = fx, gy = -.30 - .18 * smooth((t - 214) / 3), gz = fz; dx += (gx - dx) * face; dy += (gy - dy) * face; dz += (gz - dz) * face; if (bite != null) { dx += (bite[3] - dx) * hold; dy += (bite[4] - dy) * hold; dz += (bite[5] - dz) * hold; } double l = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz)); dx /= l; dy /= l; dz /= l;
        double ux = 0, uy = 1, uz = 0, d = dy; if (bite != null && hold > .5) { ux = bite[6]; uy = bite[7]; uz = bite[8]; d = ux * dx + uy * dy + uz * dz; } ux -= dx * d; uy -= dy * d; uz -= dz * d; l = Math.sqrt(ux * ux + uy * uy + uz * uz); if (l < .05) { ux = fx; uy = 0; uz = fz; d = ux * dx + uz * dz; ux -= dx * d; uy -= dy * d; uz -= dz * d; l = Math.max(1e-6, Math.sqrt(ux * ux + uy * uy + uz * uz)); } ux /= l; uy /= l; uz /= l;
        double big = 2.15 * k * (1 - .10 * hold), x = dy * uz - dz * uy, y = dz * ux - dx * uz, z = dx * uy - dy * ux, jaw = .22 + .12 * Math.sin(t * .2) + .95 * smooth((t - 214) / 2.5) * (1 - smooth((t - 221) / 5)) + .6 * smooth((t - 232) / 5); head(new Matrix4d(x * big, y * big, z * big, 0, dx * big, dy * big, dz * big, 0, ux * big, uy * big, uz * big, 0, Q[0] + dx * .35 * big, Q[1] + dy * .35 * big, Q[2] + dz * .35 * big, 1), Math.min(1.05, jaw), light(0), 1, 1, .033 * k + .004, 21);
    }
    /** It is around him: the rings break outward, and where they were his wings open. */
    private static void rings(double a, boolean few) {
        if (a > 40) return; for (int i = 0, n = few ? 50 : still ? 60 : 150; i < n; i++) {
            double life = 16 + 20 * chance(i * 3L); if (a > life) continue; double at = when(run(BORN) - LONG * .92 * (i + .5) / n); place(at, BORN, V); double rr = Math.max(.4, Math.sqrt(V[0] * V[0] + V[1] * V[1])), nx = V[0] / rr, ny = V[1] / rr, go = (1 - Math.exp(-a * .24)) / .24 * (still ? .5 : 1), v = .10 + .26 * chance(i * 5L), up = .03 + .11 * chance(i * 7L), fall = Math.max(0, a - 3), left = 1 - smooth((a - life + 8) / 8), j = .3 * (chance(i * 9L) - .5);
            double x = V[0] + nx * v * go + j, y = V[1] + ny * v * go - j, z = Math.max(.06, V[2] + up * go - .016 * fall * fall), sx = -ny * .8 + nx * .6, sy = nx * .8 + ny * .6, spin = still ? 0 : a * .22 * (chance(i * 11L) - .5), px = wx(x, y), pz = wz(x, y); spike(i % 3 == 0 ? BLADE[i & 1] : SPLINT[i & 3], px, oy + z, pz, -fz * sx + fx * sy + spin, .25 + up + spin * .5, fx * sx + fz * sy - spin, (.30 + .55 * chance(i * 13L)) * (.4 + .6 * left), (.05 + .06 * chance(i * 15L)) * left + .002, .4, i + spin, .70 + .3 * chance(i * 17L), .95 * Math.exp(-a / 3), .5 * (1 - left), i + 1000, .012); }
        if (!still && a < 5) sparkle(wx(0, .3), oy + 1.5, wz(0, .3), 4.2 * (1 - a / 6), .8 * (1 - a / 5));
    }

    // ---- what the ground does ----
    /** Height of the ground at half blocks from his feet, looked up once. */
    private static double level(int x, int y) { return kept.ground.computeIfAbsent(x * 1000 + y, k -> { double h = SteelArts.floor(Minecraft.getInstance(), wx(x * .5, y * .5), oy, wz(x * .5, y * .5)); return Double.isNaN(h) ? oy : h; }); }
    private static double front() { double reach = HyorinmaruTimeline.BREATH_REACH * clamp((HyorinmaruTimeline.motionAge(t) - 105) / 24); return t < 212 || t > 276 ? 0 : reach; }
    /** The voice leaves the guard in needles of ice (ep. 60). */
    private static void needles(Body b) {
        if (t < 24 || t > 74 || b == null || time - b.held > 1.6) return; var w = b.blade; for (int i = 0; i < 26; i++) { double g = out((t - 24 - 1.5 * chance(i * 3L)) / 3), gone = smooth(phase(t, 48 + 12 * chance(i * 5L), 60 + 12 * chance(i * 5L))); if (g <= 0 || gone >= 1) continue; double a = 6.2832 * i * .381966, c = Math.cos(a), s = Math.sin(a), lean = -.25 + .75 * chance(i * 7L), x = w[4] * w[8] - w[5] * w[7], y = w[5] * w[6] - w[3] * w[8], z = w[3] * w[7] - w[4] * w[6]; spike(i % 4 == 0 ? BLADE[i >> 2 & 1] : SPLINT[i & 3], w[0] + (w[6] * c + x * s) * .05, w[1] + (w[7] * c + y * s) * .05, w[2] + (w[8] * c + z * s) * .05, w[6] * c + x * s + w[3] * lean, w[7] * c + y * s + w[4] * lean, w[8] * c + z * s + w[5] * lean, (.22 + .46 * Math.pow(chance(i * 9L), 1.5)) * g, .026, .06, i, .95, .9 * Math.exp(-(t - 24) / 4), gone, 1100 + i, .006); }
    }
    /** Plates of ice close over the ground from his feet outward, thick and pale, leaning on one another; they go back the same way. One that would hang from a step is not there. */
    private static void sheet() {
        if (t < 30) return; int n = far ? 90 : 210; for (int i = 0; i < n; i++) {
            double a = 6.2832 * i * .381966, r = Math.sqrt((i + .6) / n), x = Math.sin(a) * r * 9.6 + .5 * (chance(i * 3L) - .5), y = -4 * Math.min(1, r * 1.6) + Math.cos(a) * r * 12.4 + .5 * (chance(i * 5L) - .5), d = t - 32 - 52 * r - 5 * chance(i * 7L), gone = smooth(phase(t, 342 + 34 * (1 - r) + 8 * chance(i * 9L), 366 + 28 * (1 - r) + 6 * chance(i * 9L))); if (d < 0 || gone >= 1) continue; int hx = (int) Math.round(x * 2), hy = (int) Math.round(y * 2); double h = level(hx, hy); if (Math.abs(level(hx + 1, hy) - h) > .1 || Math.abs(level(hx - 1, hy) - h) > .1 || Math.abs(level(hx, hy + 1) - h) > .1 || Math.abs(level(hx, hy - 1) - h) > .1) continue;
            double g = out(d / 5), size = (.62 + .46 * chance(i * 11L)) * (.25 + .75 * g) * (far ? 1.5 : 1) * (r > .86 ? .8 : 1), tall = (.030 + .10 * Math.pow(chance(i * 13L), 2)) * g * (1 - .8 * gone) + .006, turn = 6.2832 * chance(i * 15L), c = Math.cos(turn), s = Math.sin(turn), px = wx(x, y), pz = wz(x, y); at(px, h + .004, pz); axes(s * size, 0, c * size, 0, tall, 0, c * size, 0, -s * size); ice(FLOE[i % 5], SHARD, -.34 + .60 * (chance(i * 17L) - .5), .75 * Math.exp(-d / 4), gone * 1.15, chance(i * 19L) * 60, .009, away(px, h, pz)); }
    }
    /** Ridges stand up on it in bunches, more of them at its border, and melt when it is over. */
    private static void cold(boolean few) {
        if (t < 40) return; for (int i = 0, n = few ? 16 : far ? 22 : 38; i < n; i++) {
            double a = 6.2832 * i * .381966, r = Math.pow((i + 1.5) / n, .36), x = Math.sin(a) * r * 9.4, y = -4 + Math.cos(a) * r * 12.2, d = t - 46 - 44 * r, gone = smooth(phase(t, 346 + 30 * (1 - r), 372 + 26 * (1 - r))); if (d < 0 || gone >= 1 || Math.hypot(x, y) < 1.7 || Math.hypot(x, y + 7.4) < 2.4) continue; double g = out(d / 5), h = (.42 + 1.05 * Math.pow(chance(i * 3L), 1.8)) * (.5 + .6 * r), px = wx(x, y), pz = wz(x, y), py = level((int) Math.round(x * 2), (int) Math.round(y * 2)) - .04, lx = (chance(i * 5L) - .5) * .9, lz = (chance(i * 7L) - .5) * .9;
            for (int j = 0; j < 3 + i % 3; j++) spike(CRYSTAL[(i + j) & 1], px + (j == 0 ? 0 : (chance(i * 9L + j) - .5) * .7), py, pz + (j == 0 ? 0 : (chance(i * 11L + j) - .5) * .7), lx + (j == 0 ? 0 : (chance(i * 13L + j) - .5) * 1.3), 1, lz + (j == 0 ? 0 : (chance(i * 15L + j) - .5) * 1.3), h * g * (j == 0 ? 1 : .55), .12 + .09 * chance(i * 17L + j), 0, i, .70, .5 * Math.exp(-d / 4), gone * 1.1, 1200 + i * 6 + j, .011); }
    }
    /** What the roar throws ahead: it hurts on the same front (see {@code HyorinmaruCinematicService}). */
    private static void wave(boolean few) {
        if (t < 212 || t > 312) return; double d = t > 276 ? HyorinmaruTimeline.BREATH_REACH : front(); for (int i = 0, n = few ? 40 : far ? 60 : 130; i < n; i++) { double y = 2.2 + 33.8 * (i + chance(i * 3L)) / n, x = (chance(i * 5L) - .5) * 2 * (1 + y) * .95; if (y > d) break; double born = 2 * (105 + 24 * y / HyorinmaruTimeline.BREATH_REACH), a = t - born, gone = smooth(phase(a, 14 + 10 * chance(i * 7L), 30 + 12 * chance(i * 7L))); if (a < 0 || gone >= 1) continue; double g = out(a / 3) * (1 + .18 * Math.sin(Math.PI * clamp((a - 1) / 4))), h = (.45 + 1.15 * Math.pow(chance(i * 9L), 1.8)), px = wx(x, y), pz = wz(x, y), py = level((int) Math.round(x * 2), (int) Math.round(y * 2)) - .05, lean = .55 + .5 * chance(i * 11L), side = (chance(i * 13L) - .5) * .8;
            for (int j = 0; j < 1 + i % 2; j++) spike(CRYSTAL[2 + (i + j) % 2], px + j * .3 * (chance(i * 15L) - .5), py, pz + j * .3, fx * lean - fz * (side + j * .5), .95, fz * lean + fx * (side + j * .5), h * g * (j == 0 ? 1 : .6), .13 + .08 * chance(i * 17L), 0, i, .66, .55 * Math.exp(-a / 2), gone * 1.1, 1500 + i * 2 + j, .013); }
    }
    /** The ground opens where it comes out. */
    private static void crown() {
        double a = t - RISE + 2; if (a < 0 || still) return; for (int i = 0; i < 34; i++) { double d = a - 2.4 * chance(i * 3L), gone = smooth(phase(t, 262 + 26 * chance(i * 5L), 290 + 30 * chance(i * 5L))); if (d < 0 || gone >= 1) continue; double an = 6.2832 * i * .381966, r = 1.25 + 1.35 * chance(i * 7L), x = Math.sin(an) * r, y = -7.4 + Math.cos(an) * r, g = out(d / 3.5) * (1 + .12 * Math.sin(Math.PI * clamp((d - 2) / 5))), lean = .45 + .7 * chance(i * 9L), h = (1.1 + 2.4 * Math.pow(chance(i * 11L), 1.4)); spike(CRYSTAL[2 + i % 2], wx(x, y), level((int) Math.round(x * 2), (int) Math.round(y * 2)) - .08, wz(x, y), -fz * Math.sin(an) * lean + fx * Math.cos(an) * lean, 1, fx * Math.sin(an) * lean + fz * Math.cos(an) * lean, h * g, .24 + .20 * chance(i * 13L), 0, i, .66, .9 * Math.exp(-d / 4), gone * 1.1, 1800 + i, .018); }
    }

    // ---- the sky ----
    /** How closed the sky is for who stands here: it darkens while the cold gathers and opens again when he has said the name. Only over those who are near; the weather of the world does not change. */
    static double gloom(Vec3 anchor, double elapsed, Vec3 cam) { return smooth((elapsed - 34) / 70) * (1 - smooth((elapsed - 318) / 70)) * (1 - smooth((Math.sqrt(anchor.distanceToSqr(cam)) - 40) / 30)); }

    // ---- what is heard, besides the voices, the roar and the music ----
    private static void sounds() {
        double[] cue = {24, 46, 66, RISE + 1, 104, 150, 192, 224, 229, 233, 237, 270, 285, 300}; while (kept.heard < cue.length && t >= cue[kept.heard]) { int i = kept.heard++; if (t > cue[i] + 4 || still && i >= 3 && i < 7) continue; switch (i) {
            case 0 -> play(SoundEvents.AMETHYST_CLUSTER_BREAK, 0, 1, .9F, .9F); case 1, 2 -> play(SoundEvents.POWDER_SNOW_BREAK, -2, .3, 1, .5F + .1F * i); case 3 -> { play(SoundEvents.GLASS_BREAK, -7, 1, 2, .5F); play(SoundEvents.ENDER_DRAGON_FLAP, -7, 2, 2, .5F); } case 4, 5, 6 -> play(SoundEvents.ENDER_DRAGON_FLAP, 0, 9, 2.2F, .52F + .06F * (i - 4));
            case 7, 8, 9, 10 -> play(SoundEvents.ENDER_DRAGON_FLAP, 0, 4 - (i - 7), 1.5F, .75F + .16F * (i - 7)); default -> play(SoundEvents.AMETHYST_BLOCK_CHIME, -1, 3, 1.4F, .7F + .12F * (i - 11)); } }
    }
    private static void play(SoundEvent what, double y, double z, float volume, float pitch) { Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(what, SoundSource.PLAYERS, volume, pitch, RandomSource.create(), wx(0, y), oy + z, wz(0, y))); }
}
