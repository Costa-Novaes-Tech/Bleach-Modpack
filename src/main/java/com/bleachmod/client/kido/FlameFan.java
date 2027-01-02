package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.*;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.client.model.RyujinActionVisuals;
import com.bleachmod.common.visual.FanPath;
import net.minecraft.client.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import java.util.*;
import static com.bleachmod.client.kido.FlameMaterial.*;
import static com.bleachmod.common.visual.FanPath.*;
import static com.bleachmod.common.visual.TaimatsuPath.*;

/**
 * The Leque of the Shikai of Ryujin Jakka (ep. 367, 35 to 38 s; the gesture, ep. 371, 352 s): one short cut, and a wave is born behind his shoulder, curls and runs over all that is before him, from his right to his left. Its white roll is where the rule hurts on that tick; behind it three walls stay for a moment, each farther and taller, and who was taken is a dark shape before them.
 * It stops at whatever stops the rule, and the ground keeps the mark of exactly what was hurt. Where it all is comes from {@link FanPath}.
 */
public final class FlameFan {
    private static final double[] RINGS = {2.2, ARC[0], ARC[1], ARC[2]};
    private static final class Fan {
        final int owner; final double start, x, y, z, fx, fz; double cut = 1e9; int asked; FlameAir.Mark mark; FlameSound.Roar roar; int smoked, heard;
        /** By angle: how far the fire goes; and by angle and ring, the ground and the ceiling there. */ final double[] far = new double[COLUMNS]; final double[][] floor = new double[COLUMNS][4], roof = new double[COLUMNS][4];
        Fan(int owner, double start, Vec3 at, Vec3 way) { this.owner = owner; this.start = start; x = at.x; y = at.y; z = at.z; fx = way.x; fz = way.z; Arrays.fill(far, REACH); for (var r : roof) Arrays.fill(r, 99); }
        double wayX(double a) { a = Math.toRadians(a); return fx * Math.cos(a) + fz * Math.sin(a); } double wayZ(double a) { a = Math.toRadians(a); return fz * Math.cos(a) - fx * Math.sin(a); }
    }
    private static final List<Fan> ALL = new ArrayList<>(); private static final int MOST = 6;
    private FlameFan() { }
    static void clear() { ALL.forEach(FlameFan::hush); ALL.clear(); }
    static boolean any() { return !ALL.isEmpty(); }
    private static void hush(Fan f) { if (f.roar != null) f.roar.wanted = 0; }
    /** Ticks since this body called it, or -1. */ public static double age(int owner, double now) { for (int i = ALL.size() - 1; i >= 0; i--) { var f = ALL.get(i); if (f.owner == owner && f.cut > 1e8) return now - f.start; } return -1; }
    /** How dark its owner is before his own fire. */
    static double stands(int owner, double now) { double k = 0; for (var f : ALL) if (f.owner == owner) { double t = now - f.start; k = Math.max(k, .85 * smooth((t - 5) / 4) * (1 - smooth((t - 22) / 10)) * left(f, now)); } return k; }
    private static double left(Fan f, double now) { return 1 - clamp((now - f.cut) / 6); }
    /** How much of this fire holds a body: from when the front takes it until the walls behind it fall. */
    static double holds(Entity who, double now) {
        double k = 0; for (var f : ALL) { if (who.getId() == f.owner) continue; double dx = who.getX() - f.x, dz = who.getZ() - f.z, r = Math.hypot(dx, dz), t = now - f.start; if (r > REACH + 1 || Math.abs(who.getY() - f.y) > HIGH + .5 || t < FIRST) continue; double a = angle(f, dx, dz), s = since(a, t); if (a > edge(LAST) + 4 || r > far(f, a) + .6) continue; k = Math.max(k, smooth((s + .5) / 1.5) * (1 - smooth((s - 11) / 8)) * left(f, now)); } return k;
    }
    private static double angle(Fan f, double dx, double dz) { return Math.toDegrees(Math.atan2(dx * f.fz - dz * f.fx, dx * f.fx + dz * f.fz)); }
    static void near(Minecraft mc, Set<Integer> to) { for (var f : ALL) { to.add(f.owner); for (var who : mc.level.getEntitiesOfClass(LivingEntity.class, new AABB(f.x - 15, f.y - 4, f.z - 15, f.x + 15, f.y + 6, f.z + 15))) to.add(who.getId()); } }

    // ---- where it can be ----
    private static Vec3 clip(Minecraft mc, Vec3 from, Vec3 to) { var hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation(); }
    /** A part of the places on each tick, while he still gathers it. The rule looks from one block over his feet, and so does this. */
    private static void survey(Minecraft mc, Fan f, int upTo) {
        for (; f.asked < Math.min(COLUMNS, upTo); f.asked++) {
            int j = f.asked; double a = RIGHT + j * GRID, wx = f.wayX(a), wz = f.wayZ(a); var eye = new Vec3(f.x, f.y + 1, f.z); var wall = clip(mc, eye, eye.add(wx * (REACH + .4), 0, wz * (REACH + .4))); f.far[j] = wall == null ? REACH : Math.max(.6, Math.hypot(wall.x - f.x, wall.z - f.z) - .3);
            for (int k = 0; k < 4; k++) { double r = Math.min(RINGS[k], f.far[j]); var at = new Vec3(f.x + wx * r, f.y + 1, f.z + wz * r); var down = clip(mc, at, at.add(0, -4, 0)); var up = clip(mc, at, at.add(0, 12.5, 0)); f.floor[j][k] = (down == null ? f.y - 1 : down.y) - f.y; f.roof[j][k] = up == null ? 99 : up.y - f.y - .06; }
        }
    }
    private static double place(double a) { return Math.max(0, Math.min(COLUMNS - 1.001, (a - RIGHT) / GRID)); }
    private static double far(Fan f, double a) { double p = place(a); int i = (int) p; return Math.min(f.far[i], f.far[i + 1]); }
    private static double of(double[][] what, double a, double r, boolean least) { double p = place(a); int i = (int) p; int k = r < RINGS[1] ? 0 : r < RINGS[2] ? 1 : 2; double q = clamp((r - RINGS[k]) / (RINGS[k + 1] - RINGS[k])), one = what[i][k] + (what[i][k + 1] - what[i][k]) * q, two = what[i + 1][k] + (what[i + 1][k + 1] - what[i + 1][k]) * q; return least ? Math.min(Math.min(what[i][k], what[i][k + 1]), Math.min(what[i + 1][k], what[i + 1][k + 1])) : one + (two - one) * (p - i); }
    private static double floor(Fan f, double a, double r) { return of(f.floor, a, r, false); } private static double roof(Fan f, double a, double r) { return of(f.roof, a, r, true); }

    // ---- on each tick ----
    static void tick(Minecraft mc, double now) {
        for (int owner : RyujinActionVisuals.casters()) {
            var v = RyujinActionVisuals.fan(owner); if (v == null || !(mc.level.getEntity(owner) instanceof AbstractClientPlayer)) continue; double old = mc.level.getGameTime() - v.start(), start = now - old; if (ALL.stream().anyMatch(f -> f.owner == owner && Math.abs(f.start - start) < 12)) continue;
            if (ALL.size() >= MOST) hush(ALL.remove(0)); ALL.add(new Fan(owner, start, v.origin(), v.forward()));
        }
        for (var it = ALL.iterator(); it.hasNext(); ) {
            var f = it.next(); double t = now - f.start; if (t > ENDS || now - f.cut > 8) { hush(f); it.remove(); continue; }
            if (f.cut > 1e8 && t < LAST && t > 1 && RyujinActionVisuals.fan(f.owner) == null) f.cut = now; // somebody broke his guard: what was not born yet is not born
            survey(mc, f, (int) ((t + 1) * 12)); double front = edge(t), k = left(f, now); sound(mc, f, t, now);
            FlameAir.burn(mc, f.x + f.wayX(0) * 6, f.y + 2, f.z + f.wayZ(0) * 6, .74 * smooth((t - 3) / 4) * (1 - smooth((t - 24) / 16)) * k, .40 * smooth((t - 4) / 4) * (1 - smooth((t - 22) / 14)) * k, 16, 64, 1 / 6.0); if (t > 4 && t < 34) FlameAir.heat(f.x + f.wayX(front * .5) * 8, f.y, f.z + f.wayZ(front * .5) * 8, 6);
            if (t >= FIRST - 1 && f.cut > 1e8) { if (f.mark == null) { f.mark = FlameAir.mark(f.x, f.y, f.z, REACH + .5, CLEAN, now, 100, 190); f.mark.arcX = f.fx; f.mark.arcZ = f.fz; } if (t <= LAST + 8) f.mark.fed = now; f.mark.arc = Math.min(edge(LAST), front); }
            if (f.smoked < 3 && k > .9) { double a = -44 + 48 * f.smoked; if (since(a, t) >= 15) { f.smoked++; double r = Math.min(10.5, far(f, a) - 1); if (r > 2) FlameEmbers.smoke(f.x + f.wayX(a) * r, f.y + floor(f, a, r) + .6, f.z + f.wayZ(a) * r, Math.min(4, r * .4), Math.min(6, roof(f, a, r) * .7), 13, now); } }
        }
    }
    /** A breath drawn in, his foot, and then the wave, which goes from one ear to the other. */
    private static void sound(Minecraft mc, Fan f, double t, double now) {
        double own = FlameArts.eyes(mc) == f.owner ? .62 : 1, y = f.y + 1.2; if (f.cut < 1e8) { hush(f); return; }
        if (f.heard == 0) { f.heard = 1; if (t < 3) { FlameSound.play(mc, SoundEvents.FIRECHARGE_USE, f.x, y, f.z, (float) (.55 * own), .42F); } }
        if (f.heard == 1 && t >= 5) { f.heard = 2; if (t < 9) { FlameSound.play(mc, SoundEvents.GENERIC_EXPLODE, f.x, f.y, f.z, (float) (1.5 * own), .58F); FlameSound.play(mc, SoundEvents.PLAYER_ATTACK_SWEEP, f.x, y, f.z, (float) (1.1 * own), .50F); } }
        if (f.heard == 2 && t >= FIRST) { f.heard = 3; double a = edge(t); if (t < 12) { f.roar = FlameSound.roar(mc, FlameSound.FIRE, .70F, .45F, f.x + f.wayX(a) * 5, y, f.z + f.wayZ(a) * 5); FlameSound.play(mc, SoundEvents.FIRECHARGE_USE, f.x + f.wayX(a) * 4, y, f.z + f.wayZ(a) * 4, (float) (1.6 * own), .50F); FlameSound.play(mc, SoundEvents.ENDER_DRAGON_FLAP, f.x + f.wayX(a) * 4, y, f.z + f.wayZ(a) * 4, (float) (1.5 * own), .48F); FlameSound.play(mc, SoundEvents.BLAZE_SHOOT, f.x, y, f.z, (float) (.9 * own), .44F); } }
        if (f.heard == 3 && t >= 13) { f.heard = 4; FlameSound.play(mc, SoundEvents.ENDER_DRAGON_FLAP, f.x + f.wayX(0) * 8, y, f.z + f.wayZ(0) * 8, (float) (1.3 * own), .40F); }
        if (f.heard == 4 && t >= LAST + 6) { f.heard = 5; FlameSound.play(mc, SoundEvents.FIRE_EXTINGUISH, f.x + f.wayX(60) * 6, y, f.z + f.wayZ(60) * 6, .55F, .45F); }
        if (f.roar != null) { double a = edge(t); f.roar.move(f.x + f.wayX(a) * 5, y + 1, f.z + f.wayZ(a) * 5); f.roar.wanted = (float) ((t > LAST + 10 ? 0 : 2.3 * (1 - .6 * smooth((t - LAST) / 8))) * own); }
    }

    // ---- one frame ----
    private static final double[][] W = new double[24][4]; private static final double[] P = new double[2], A = new double[6];
    static void draw(Minecraft mc, double now, float partial, Vec3 cam) {
        for (var f : ALL) {
            double t = now - f.start, k = left(f, now), away = cam.distanceTo(new Vec3(f.x, f.y + 2, f.z)); if (t < 1 || away > 110 || k <= 0) continue; boolean still = VisualComfort.reducedMotion(); double calm = still ? .5 : 1, gone = 1 - k; var less = mc.options.particles().get();
            if (t < BURNS) { walls(f, t, calm, gone, away); foot(f, t, calm, gone, cam, away); } if (t < LAST + 9) { roll(f, t, calm, gone, cam, away); sweep(f, t, gone, cam); gather(f, t, calm, gone, cam); }
            if (less != ParticleStatus.MINIMAL && t > FIRST && t < ENDS - 6) for (int i = 0; i < 3; i++) { double a = -46 + 48 * i, s = since(a, t), r = Math.min(8.4, far(f, a) * .6); if (s > 0) FlameEmbers.climb(f.x + f.wayX(a) * r, f.y + floor(f, a, r), f.z + f.wayZ(a) * r, .3, 5, Math.min(7.5, roof(f, a, r) - .3), away > 40 ? 10 : 24, 11 + i * 7, now, smooth(s / 3) * (1 - smooth((t - 34) / 20)) * k, .040); }
            if (t > 4 && t < LAST + 10) { double a = edge(t), lit = smooth((t - 4) / 3) * (1 - lost(t)) * k; for (double r : new double[]{4.6, 10.6}) { double q = Math.min(r, far(f, a) - .4); if (q > 1) OwnLight.lamp(f.x + f.wayX(a) * q, f.y + floor(f, a, q) + 2.2, f.z + f.wayZ(a) * q, 1, .55F, .21F, r < 6 ? 12 : 19, (r < 6 ? 2.0 : 3.0) * lit); } }
        }
    }
    /** Nothing burns right before the eyes of anyone. */ private static double open(int i) { double d = Math.sqrt(X[i] * X[i] + Y[i] * Y[i] + Z[i] * Z[i]); return 1 - smooth((d - 1.1) / 1.3); }
    /** Blocks once round the roll, in its middle. */ private static final double ROUND = 19;
    /** The wave that breaks: one sheet from its foot behind, over the top and round into itself. Pale where it is low enough to hurt; over that it opens in lobes, and the sky is seen through it. */
    private static void roll(Fan f, double t, double calm, double gone, Vec3 cam, double away) {
        double g = grown(t), over = Math.max(lost(t), gone), front = edge(t), thin = FlameArts.eyes(Minecraft.getInstance()) == f.owner ? .32 : 0; if (g < .02 || over >= 1) return; int n = away > 50 ? 20 : away > 18 ? 31 : 37, c = away > 50 ? 11 : away > 18 ? 19 : 29; double end = Math.min(REACH + .2, 1 + 13.4 * smooth((t - 3) / 3.4));
        for (int i = 0; i < n; i++) { double s = i / (n - 1.0); cut(s, P); for (int j = 0; j < c; j++) {
            double v = j / (c - 1.0), r = CLEAN + (end - CLEAN) * Math.pow(v, .92), lobe = smooth(s / .2), swell = 1 + lobe * (.08 * Math.sin(r * 1.35 - t * .55 * calm + s * 5) + .06 * Math.sin(r * 2.6 + t * .8 * calm - s * 9)), high = crest(r) * g * swell, wide = thick(r) * g * (1 + .5 * (swell - 1)), mid = front - Math.toDegrees(AHEAD * thick(r) * g / r), ahead = P[0] * wide * (1 + .18 * Math.sin(r * .9 + t * .3)), a = Math.min(mid + Math.toDegrees(ahead / Math.max(2.4, r)), front + 1.5), limit = Math.min(far(f, a), Math.min(far(f, front - 1), far(f, front - 7))), q = Math.min(r, limit), low = floor(f, a, q), top = roof(f, a, q) - low; int k = i * c + j; // what a wall stops it stops whole: no piece of it hangs behind
            double h = Math.min(P[1] * high, top); at(k, f.x + f.wayX(a) * q, f.y + low + h - .04, f.z + f.wayZ(a) * q); U[k] = (float) (s * ROUND - t * .55 * calm); V[k] = (float) r; // the same everywhere along it, or its drawing would be pulled like cloth
            double hurts = 1 - .85 * smooth((h - HIGH * .8) / 1.8), open = .62 * smooth((h - HIGH - .4) / Math.max(1.5, high - HIGH - .4)) * smooth((r - 3) / 3), side = Math.min(Math.min((r - CLEAN) * 1.1, (end - r) * .9), s * 1.6 * (high + wide) * .8), pressed = P[1] * high > top - .5 ? smooth((t - LAST + 3) / 4) : 0, torn = Math.max(over * 1.02, Math.max(Math.max(open(k), pressed), r > limit + .5 ? 1 : 0)); look(k).set(1.5 * hurts, thin, 0, 2 * open, torn, Math.min(4, side + .2), 1.3);
        } }
        sheet(n, c, WAVE, 61, Double.NaN, 0);
        // along its crest, tongues that the speed tears back
        for (int j = 0; j < (away > 50 ? 9 : 20); j++) { double per = (6 + 4 * chance(j * 3)) / calm, e = t + per * chance(j * 7), q = e % per / per; int gen = (int) (e / per), m = 11; double r = CLEAN + .6 + (end - CLEAN - .6) * Math.sqrt(chance(gen * 5 + j * 3)), high = crest(r) * g, a0 = front - Math.toDegrees(AHEAD * 1.1 * thick(r) * g / r), big = chance(gen * 3 + j), len = (1.0 + 2.6 * big * big) * (.5 + r / 14); if (r > far(f, a0) || roof(f, a0, r) < high + .8) continue; double low = floor(f, a0, r);
            for (int i = 0; i < m; i++) { double s = i / (m - 1.0), a = a0 - Math.toDegrees(len * s * (.5 + q) / r); W[i][0] = f.wayX(a) * r; W[i][1] = low + high * (.86 + .1 * big) + len * .62 * Math.pow(s, 1.3) * (.4 + q) + .12 * Math.sin(s * 6 - t); W[i][2] = f.wayZ(a) * r; W[i][3] = (.22 + .34 * big) * Math.pow(1 - s, .8) * Math.min(1, s * 4 + .3) * Math.sqrt(Math.sin(Math.PI * q)) + .002; } FlameBody.flame(f.x, f.y, f.z, W, m, cam, t * .4, 1.9, .9, 1, .55, Math.max(over, .5 * q * q), .24, 62 + j, ALIVE); }
    }
    /** What stays behind the front: three closed walls on arcs. */
    private static void walls(Fan f, double t, double calm, double gone, double away) {
        double front = Math.min(edge(t), edge(LAST) + 2), from = FROM - 7; if (front <= from + 1) return; boolean plain = FlameMaterial.plain();
        for (int w = 0; w < 3; w++) { double r = ARC[w]; int c = Math.max(3, Math.min(44, (int) ((front - from) / (away > 50 ? 8 : 4)) + 2)), n = w == 2 ? 15 : 6; boolean some = false;
            for (int j = 0; j < c; j++) { double a = from + (front - from) * j / (c - 1), s = since(Math.max(a, FROM + WINDOW), t), limit = far(f, a), q = w == 2 ? Math.min(r, limit) : r, low = floor(f, a, q), top = roof(f, a, q) - low, ends = clamp((a - from) / (w == 2 ? 16 : 9)) * clamp((edge(LAST) + 2 - a) / (w == 2 ? 11 : 8) + (w == 2 ? .04 : .2)), high = WALLS[w] * wall(w, s) * Math.pow(ends, .6) * (1 + .08 * Math.sin(a * .21 + t * .25 * calm) + .06 * Math.sin(a * .53 - t * .41 * calm)); if (limit < r - .2) { if (w < 2) high = 0; else high *= .5; } double step = (front - from) / (c - 1); boolean jump = w == 2 && Math.max(Math.abs(far(f, a + step) - limit), Math.abs(far(f, a - step) - limit)) > 1.5; if (high > .1) some = true; double lost = Math.max(gone, smooth((s - HOLD[w]) / FALL[w]));
                for (int i = 0; i < n; i++) { double u = w == 2 ? Math.pow(i / (n - 1.0), 1.6) : i / (n - 1.0), h = u * Math.min(high, top), in = (.18 * Math.sin(h * .9 - t * .36 * calm + a * .13) + .55 * u * u) * u * (w == 2 ? 1 : .4); int k = i * c + j; at(k, f.x + f.wayX(a) * (q - in), f.y + low + h - .05, f.z + f.wayZ(a) * (q - in)); double scale = w == 2 ? 1 : 1.7; U[k] = (float) ((h - t * .46 * calm) * scale); V[k] = (float) (Math.toRadians(a - front) * r * scale * .6); look(k).set(0, 1 - u * Math.min(1, top / Math.max(.1, high)), 0, plain || w < 2 ? 0 : 2 * clamp(1 - h / 1.7), Math.max(Math.max(jump ? 1 : lost * .98, open(k)), plain ? Math.pow(u, 5) : 0), Math.max(0, high - h) * scale, 0); } }
            if (some) sheet(n, c, WALL, 72 + w, Double.NaN, 0); if (some && w == 2) ground(f, r, from, front, t, gone);
        }
    }
    /** The far wall and the ground run into each other (ep. 371, 367 to 371 s): the stone under it is lit, and low white tongues lick it on both sides. */
    private static void ground(Fan f, double r, double from, double front, double t, double gone) {
        int c = Math.max(3, Math.min(44, (int) ((front - from) / 4) + 2)); for (int i = 0; i < 3; i++) for (int j = 0; j < c; j++) { double a = from + (front - from) * j / (c - 1), s = since(Math.max(a, FROM + WINDOW), t), d = Math.min(r + (i - 1) * 3.4, far(f, a) < REACH - .1 ? far(f, a) : 99); int k = i * c + j; at(k, f.x + f.wayX(a) * d, f.y + floor(f, a, Math.min(d, REACH)) + .05, f.z + f.wayZ(a) * d); U[k] = (float) j; V[k] = i - 1; look(k).set(0, 0, wall(2, s) * clamp((a - from) / 12) * clamp((edge(LAST) + 2 - a) / 12) * (1 - gone), 0, 0, 1, 0); }
        sheet(3, c, LIGHT, 78, Double.NaN, 0);
    }
    /** Right under the roll the ground takes fire, and low tongues stay where it went. */
    private static void foot(Fan f, double t, double calm, double gone, Vec3 cam, double away) {
        double front = edge(t), over = Math.max(lost(t), gone); if (t > 4.5 && over < 1) for (int j = 0; j < (away > 50 ? 12 : 28); j++) { double per = 3.5 + 3 * chance(j * 9), e = t + per * chance(j * 7), q = e % per / per; int gen = (int) (e / per); double r = CLEAN + .2 + (Math.min(REACH, far(f, front)) - CLEAN - .2) * chance(gen * 5 + j * 3); if (r > far(f, front)) continue; int m = 9; double big = chance(gen * 3 + j), high = (.25 + 1.35 * big * big) * (.7 + r / 20) * Math.sin(Math.PI * Math.min(1, q + .2)), a0 = front - Math.toDegrees((1.3 * chance(gen * 7 + j) - .2) / r); double low = floor(f, a0, r);
            for (int i = 0; i < m; i++) { double s = i / (m - 1.0), a = a0 + Math.toDegrees((.35 * s - (.5 + .7 * big) * s * s) / r); W[i][0] = f.wayX(a) * r; W[i][1] = low + high * s - .05; W[i][2] = f.wayZ(a) * r; W[i][3] = (.12 + .20 * big) * Math.pow(1 - s, .8) * Math.min(1, s * 4 + .4) + .002; } FlameBody.flame(f.x, f.y, f.z, W, m, cam, t * .5, 2.9, .8, 1, .5, Math.max(over, .4 * q * q), .16, 80 + j, ALIVE); }
        for (int j = 0; j < (away > 50 ? 30 : 76); j++) { double per = 5 + 5 * chance(j * 13), e = t + per * chance(j * 7), q = e % per / per; int gen = (int) (e / per); double a = FROM - 4 + 146 * (j + chance(gen * 3 + j)) / (away > 50 ? 30 : 76), s = since(Math.max(a, FROM + WINDOW), t); if (s <= .5 || s > HOLD[2] + FALL[2] * .75 || a > edge(LAST) + 1 || far(f, a) < REACH - .1) continue; // the foot of the far wall
            int m = 9; double big = chance(gen * 5 + j * 3), out = chance(j * 17) < .6 ? 1 : -1, r = ARC[2] + out * .12, high = (.45 + 1.9 * big * big) * Math.sin(Math.PI * Math.min(1, q + .2)) * wall(2, s), lean = out * (.10 + .45 * chance(gen + j * 5)), low = floor(f, a, REACH);
            for (int i = 0; i < m; i++) { double u = i / (m - 1.0), d = r + lean * u * (1.5 - u), b = a + Math.toDegrees(.22 * Math.sin(u * 4 - t * .5 * calm + j) * u / r); W[i][0] = f.wayX(b) * d; W[i][1] = low + high * u - .05; W[i][2] = f.wayZ(b) * d; W[i][3] = (.10 + .15 * big) * Math.pow(1 - u, .9) * Math.min(1, u * 4 + .6) + .002; } FlameBody.flame(f.x, f.y, f.z, W, m, cam, t * .35, 3.2, 1, 1, .5, Math.max(gone, .5 * q * q), .14, 150 + j, ALIVE); }
        for (int j = 0; j < (away > 50 ? 14 : 30); j++) { double a = FROM + 150 * (j + chance(j * 3)) / 30, s = since(Math.max(a, FROM + WINDOW), t), life = 12 + 12 * chance(j * 5), q = s / life; if (s <= 0 || q >= 1 || a > edge(LAST)) continue; double r = 2.2 + 11.4 * Math.sqrt(chance(j * 11)); if (r > far(f, a) - .2) continue; int m = 9; double high = (.5 + .8 * chance(j * 7)) * Math.sin(Math.PI * Math.min(1, q + .25)), low = floor(f, a, r);
            for (int i = 0; i < m; i++) { double u = i / (m - 1.0), b = a + Math.toDegrees(.16 * Math.sin(u * 4 - t * .5 * calm + j) * u / r); W[i][0] = f.wayX(b) * r; W[i][1] = low + high * u - .05; W[i][2] = f.wayZ(b) * r; W[i][3] = (.14 + .10 * chance(j)) * Math.pow(1 - u, .8) * Math.min(1, u * 5 + .4) + .002; } FlameBody.flame(f.x, f.y, f.z, W, m, cam, t * .3, 3.4, .5, 1, .7, Math.max(gone, .6 * q * q), .14, 96 + j, ALIVE); }
    }
    /** The cut itself: threads of fire that his arm draws around him, thin as a stroke of ink (ep. 371, 351.7 s; ep. 372, 45.4 s). The fire is behind him, and his body is what is seen. */
    private static void sweep(Fan f, double t, double gone, Vec3 cam) {
        boolean own = FlameArts.eyes(Minecraft.getInstance()) == f.owner; int m = W.length; for (int j = 0; j < (own ? 5 : 10); j++) { double late = j == 0 ? 0 : .8 * chance(j * 7), to = -84 + 190 * clamp((t - 5.4 - late) / 4), run = (j == 0 ? 105 : 30 + 70 * chance(j * 3)) * (1 - .7 * smooth((t - 9) / 3)), fade = Math.max(gone, smooth((t - 9 - chance(j)) / 2.5)); if (t < 5.5 + late || fade >= 1) continue;
            double r0 = j == 0 ? 2.45 : 1.8 + 1.5 * chance(j * 11), y = (own ? .55 : .80) + (j == 0 ? 0 : 1.0 * (chance(j * 5) - .5)), drop = .5 * (chance(j * 19) - .5), wide = j == 0 ? .050 : .012 + .024 * chance(j * 17);
            for (int i = 0; i < m; i++) { double s = i / (m - 1.0), a = Math.max(-96, to - run * s), r = r0 + .35 * s * s * (chance(j * 23) - .3) + .05 * Math.sin(s * 7 + j); W[i][0] = f.wayX(a) * r; W[i][1] = y + drop * s + .05 * Math.sin(s * 9 - t * .4 + j); W[i][2] = f.wayZ(a) * r; W[i][3] = wide * Math.pow(Math.sin(Math.PI * Math.min(1, .06 + .94 * s)), .7) + .002; } FlameBody.flame(f.x, f.y, f.z, W, m, cam, t * .8, 3.2, 1.5, 1, .3, fade, 0, 68 + j * 9, BAND); }
    }
    /** Before the cut the fire runs in behind his shoulder, and everything gets small; then it leaves his blade and becomes the wave. */
    private static void gather(Fan f, double t, double calm, double gone, Vec3 cam) {
        if (t < 7) for (int j = 0; j < 20; j++) { double g = clamp(t / 5.5), q = clamp(t / 5.5 * 1.3 - .3 * chance(j)); if (q <= 0) continue; int m = 20; double a = -112 + 84 * (chance(j * 3) - .5), far = 3.6 * (1 - q) + 1.0, high = .15 + 1.9 * chance(j * 5);
            for (int i = 0; i < m; i++) { double s = i / (m - 1.0), r = far + 3.4 * s * (1 - .45 * q), b = a - 46 * s * (1 - .5 * q) + 24 * q; W[i][0] = f.wayX(b) * r; W[i][1] = high * (.3 + .7 * q) + .5 * s * (1 - q) + .5 * q; W[i][2] = f.wayZ(b) * r; W[i][3] = (.018 + .022 * q + .022 * chance(j * 9)) * Math.pow(Math.sin(Math.PI * Math.min(1, s * .94 + .03)), .6) * smooth(t / 1.5) * (1 - smooth((t - 5) / 1.6)) + .002; } FlameBody.flame(f.x, f.y, f.z, W, m, cam, -t * .5, 3.4, .5 + .6 * g, 1, .35, gone, 0, 110 + j % 9, BAND); }
        if (t > 3 && t < 7.4 && FlameArts.eyes(Minecraft.getInstance()) != f.owner && BladeTrail.point(f.owner, A)) { double front = edge(t), fade = Math.max(gone, smooth((t - 5.8) / 1.5)), r1 = 3.4, tx = A[0] - f.x, ty = A[1] - f.y, tz = A[2] - f.z, ex = f.wayX(front - 12) * r1, ez = f.wayZ(front - 12) * r1, ey = crest(r1) * .8; int m = 16;
            for (int i = 0; i < m; i++) { double s = i / (m - 1.0), b = 4 * s * (1 - s), mx = f.wayX(front - 40) * .7, mz = f.wayZ(front - 40) * .7; W[i][0] = tx + (ex - tx) * s + mx * b; W[i][1] = ty + (ey - ty) * s + .35 * b; W[i][2] = tz + (ez - tz) * s + mz * b; W[i][3] = (.06 + .22 * s) * Math.pow(Math.max(0, 1 - s * s), .7) + .002; } FlameBody.flame(f.x, f.y, f.z, W, m, cam, t * .7 * calm, 1.9, .9, .9, .2, fade, .26, 118, ALIVE); }
        if (t > 5 && t < 15) for (int j = 0; j < 18; j++) { double q = (t - 5) / (4 + 5 * chance(j * 3)); if (q >= 1) continue; double a = 360.0 * (j + 1.6 * chance(j)) / 18, r = .5 + (.7 + .9 * chance(j * 7)) * out(q), high = (.15 + .55 * Math.pow(chance(j * 5), 2)) * Math.sin(Math.PI * Math.min(1, q + .25)); int m = 8; // his foot
            for (int i = 0; i < m; i++) { double s = i / (m - 1.0), d = r + .35 * s; W[i][0] = f.wayX(a) * d; W[i][1] = high * s - .05; W[i][2] = f.wayZ(a) * d; W[i][3] = (.07 + .10 * chance(j * 11)) * Math.pow(1 - s, .8) * Math.min(1, s * 5 + .4) + .002; } FlameBody.flame(f.x, f.y, f.z, W, m, cam, t * .4, 3.4, .8, 1, .6, Math.max(gone, q * q), .12, 128 + j, ALIVE); }
    }
}
