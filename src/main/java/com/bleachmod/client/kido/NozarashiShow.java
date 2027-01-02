package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.BladeTrail;
import com.bleachmod.client.kido.NozarashiArts.*;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.common.network.s2c.NozarashiArtS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

import java.lang.Math;
import java.util.*;
import static com.bleachmod.client.kido.Ink.*;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.client.kido.SealedShow.*;
import static com.bleachmod.client.kido.SteelArts.out;
import static com.bleachmod.client.kido.ZarakiLight.four;

/**
 * How the arts of the sealed Nozarashi look, tick by tick: a cut that is one stroke of light, a floor that comes up, and a power that is light and nothing else.
 * The cut follows ep. 20 of the War and 289; the face of the pressure ep. 39, 201 and ch. 113, 310; the eyepatch ep. 39 and 244; the Kendo ep. 202 and ch. 311.
 * Two turns each frame: {@link #solid} is stone and dust, lit by the place; {@link #shining} is light, of {@link ZarakiLight}. With the eyepatch on, his cuts are white and blue; without it they take the lemon of his power.
 */
final class NozarashiShow {
    private static final KidoMesh CRACK = KidoMesh.of("nz_crack"), ROCK = KidoMesh.of("ry_stone"); private static final KidoMesh[] SLAB_ = KidoMesh.of("nz_slab", 2);
    private static final double MIDDLE = 22, FAR = 44, NOTHING = 64; private static final int STEEL_ = WHITE;
    private NozarashiShow() { }
    private static double away(double x, double y, double z) { x -= cam.x; y -= cam.y; z -= cam.z; return Math.sqrt(x * x + y * y + z * z); }

    /** What one art finds in the world once and keeps, besides the floor: when it looked last, how high the air is free over him, and where the face stands. */
    private static final class Kept extends Ink.Floor { double looked = UNKNOWN, above = UNKNOWN; final int[] tones = new int[420]; /** What grows around him: it shakes under the pressure. */ List<BlockPos> plants; Kept(Vec3 at) { super(at, 420); color = tone(at.x, at.y - .1, at.z, color); } }
    /** The colour of the block there, as it is seen: what grows takes that of its place. */
    private static int tone(double x, double y, double z, int none) {
        var at = net.minecraft.core.BlockPos.containing(x, y, z); var state = mc.level.getBlockState(at); if (state.isAir()) return none; int map = state.getMapColor(mc.level, at).col, grown = mc.getBlockColors().getColor(state, mc.level, at, 0); if (grown == -1 || grown == 0) return map == 0 ? none : map;
        return (int) ((grown >> 16 & 255) * .62) << 16 | (int) ((grown >> 8 & 255) * .62) << 8 | (int) ((grown & 255) * .62);
    }
    /** What comes up there is a piece of what is there: of the grass, or of the bottom of the crater. */
    private static void from(int slot, double x, double z) { double h = floor(slot, x, z); if (Double.isNaN(h)) return; if (kept.tones[slot] == 0) kept.tones[slot] = 1 + tone(x, h - .05, z, kept.color); ground = kept.tones[slot] - 1; }
    private static Kept kept;
    static void begin(Minecraft game, float at) { Ink.begin(game, at, 1.6); dirt = EARTH; }
    static boolean eyes(int entity) { mc = Minecraft.getInstance(); return Ink.eyes(entity, NozarashiArts.through); }

    /** False when there is nothing of it to see from here. */
    private static boolean stage(Art a, double t, boolean shines) {
        if (t < 0) return false; side = a.side; gone = a.gone(t); own = eyes(a.owner); double away = away(a.x, a.y + 1, a.z); if (away > NOTHING || gone >= 1) return false; far = away > MIDDLE; near = 0; for (var b : a.hits) if (eyes(b.id)) near = 1;
        if (!(a.kept instanceof Kept)) a.kept = new Kept(a.from); found = kept = (Kept) a.kept; ground = kept.color; home(a); lit = shines ? 1 : light(wx(0, 1.5), oy, wz(0, 1.5)); dye = STEEL_; return true;
    }
    /** Until the blow is down it is wherever he is, and looks where he looks; then it stays where it landed. */
    private static void home(Art a) { if (a.landed || !a.there) stand(a.from.x, a.from.y, a.from.z, a.yaw); else stand(a.x, a.y, a.z, a.look); }
    /** The crater of the rule opens on the tick of the damage and is told a little later: until it is there, the floor is looked at again. */
    private static void settle(double t, double lands) { double tick = Math.floor(t); if (tick != kept.looked && t < lands + 4) { kept.looked = tick; kept.forget(); Arrays.fill(kept.tones, 0); } }

    static void solid(Art a, double t) {
        if (!stage(a, t, false)) return; boolean all = away(a.from.x, a.from.y + 1, a.from.z) < FAR;
        switch (a.task) {
            case NozarashiArtS2C.CUT -> { if (all) furrows(a, t); }
            case NozarashiArtS2C.PRESSURE -> { if (all) weighed(a, t); }
            case NozarashiArtS2C.BARE -> { if (all) burst(a, t); }
            case NozarashiArtS2C.KENDO -> { if (all) split(a, t); breath(a, t); }
            default -> { }
        }
        near = 0; open = false;
    }
    static void shining(Art a, double t) {
        if (!stage(a, t, true)) return; boolean all = away(a.from.x, a.from.y + 1, a.from.z) < FAR;
        switch (a.task) {
            case NozarashiArtS2C.CUT -> { if (all) { burning(a, t); sweptDust(a, t); } swing(a, t); wounds(a, t, -.75, 1); }
            case NozarashiArtS2C.PRESSURE -> pressure(a, t, all);
            case NozarashiArtS2C.BARE -> column(a, t, all);
            case NozarashiArtS2C.KENDO -> { if (all) walls(a, t); line(a, t); wounds(a, t, 1.52, 1.35); if (all) burning(a, t); }
            default -> { }
        }
        near = 0;
    }

    // ---- light ----
    /** How much of it is left when the art is cut short. */
    private static float left() { return (float) (1 - gone); }
    /** Along the places of the pen: one stroke. {@code thinner}: 0 whole, 1 nothing left; {@code from}: where it begins by now; {@code straight}: how blunt its ends are. */
    private static void stroke(double half, double thinner, boolean own_, double from, double straight, double power, double off) { ZarakiLight.stroke(Q, 0, n, n, half, false, off, room, four(thinner, own_ ? 1 : 0, from, straight), four(power * left(), 0, 0, 0)); }
    /** The same, lying on the floor; a step in the floor breaks it in two. */
    private static void ember(double half, boolean own_, double power) {
        for (int from = 0; from < n - 1; ) { int to = from + 1; while (to < n && !Double.isNaN(Q[to][1]) && Math.abs(Q[to][1] - Q[to - 1][1]) < .6) to++; ZarakiLight.stroke(Q, from, to, n, half, true, .035, .2, four(1 - clamp(power * 1.6), own_ ? 1 : 0, 0, .9), four(Math.min(1, power * 1.4) * left(), 0, 0, 0)); from = Math.max(to, from + 1); }
    }
    /** A lamp of his power, or of the steel; stronger in the dark, where what it falls on gives little back. */
    private static void lamp(double x, double y, double z, boolean own_, double reach, double power) { if (power <= .005) return; power *= left() * (.35 + .65 * VisualComfort.flash()) * (1 + 1.6 * (1 - light(x, y, z))); if (own_) OwnLight.lamp(x, y, z, 1, .93F, .36F, reach, power); else OwnLight.lamp(x, y, z, .66F, .86F, 1, reach, power); }
    /** Standing upright and turned to who looks, {@code back} blocks behind its place: the way of its x. */
    private static double ux, uz, px_, pz_;
    private static void turned(double x, double z, double back) { double vx = x - cam.x, vz = z - cam.z, v = Math.max(.1, Math.sqrt(vx * vx + vz * vz)); vx /= v; vz /= v; ux = -vz; uz = vx; px_ = x + vx * back; pz_ = z + vz * back; }
    private static void leaves(double x, double y, double z, double back, double reach, double sharp, double white, double soft, double power, double seed) { turned(x, z, back); ZarakiLight.upright(ZarakiLight.BURST, px_, y, pz_, ux, uz, reach, -1, -1, 1, 1, four(sharp, white, soft, 0), four(power * left(), 0, seed, 0), 0); }
    /** Dust that runs over the floor, soft and without any line: {@code age} of {@code life} ticks. */
    private static void puff(int i, double x, double z, double size, double age, double life) {
        if (age <= 0 || age >= life) return; double h = floor(340 + i, x, z); if (Double.isNaN(h)) return; from(340 + i, x, z); double f = age / life, near_ = clamp((away(x, h + .3, z) - 1) / 1.5), wide = size * (.55 + .75 * out(f * 1.6)); turned(x, z, 0);
        ZarakiLight.upright(ZarakiLight.DUST, x, h - .04, z, ux, uz, wide, -1, 0, 1, 1.05, four(.30 + .42 * out(age / 4), f * f * .6 + .35 * f, i * .7 + 1, 1), dusty(light(x, h + .5, z), .92 * near_), 0);
    }
    private static float[] dusty(double bright, double power) { int c = ground; return four(((c >> 16 & 255) / 255.0 * .26 + .68) * bright, ((c >> 8 & 255) / 255.0 * .26 + .665) * bright, ((c & 255) / 255.0 * .26 + .635) * bright, power * left()); }
    private static void mist(double x, double y, double z, double back, double reach, double power, double seed) { turned(x, z, back); ZarakiLight.upright(ZarakiLight.MIST, px_, y, pz_, ux, uz, reach, -1, -1, 1, 1, four(0, 0, 0, 0), four(power * left(), 0, seed, 0), 0); }

    /** A piece of the floor that the blow lifted: half sizes, the way it points, and how it leans to one side. */
    private static void slab(int i, double x, double y, double z, double dx, double dz, double long_, double wide, double thick, double tilt) {
        if (Double.isNaN(y) || long_ < .02) return; double c = Math.cos(tilt), s = Math.sin(tilt), ax = -dz, az = dx; at(x, y, z); axes(dx * long_, 0, dz * long_, -ax * s * thick, c * thick, -az * s * thick, ax * c * wide, s * wide, az * c * wide); var m = SLAB_[i & 1]; put(m, STEEL, KidoMaterial.STONE, torn(0), 0, 0, 0, lit, 0); if (!far) put(m, INK, KidoMaterial.STONE, torn(0), 0, .010 + away(x, y, z) * .0008, 0, lit, 0);
    }
    /** A crack in the floor along the places of the pen: black, wide where it begins, with a pale lip. */
    private static void gash(double size, double torn) {
        for (int from = 0, end = n; from < end - 2; ) { // a step in the floor breaks it in two
            int to = from + 1; while (to < end && Math.abs(Q[to][1] - Q[to - 1][1]) < .6 && !Double.isNaN(Q[to][1])) to++; if (to - from > 2) {
                double k = 1 - .55 * from / (double) end; var keep = new double[to - from][3]; for (int i = from; i < to; i++) keep[i - from] = Q[i].clone(); var all = new double[end][3]; for (int i = 0; i < end; i++) all[i] = Q[i].clone(); pen(); for (var p : keep) world(p[0], p[1], p[2]);
                laid(CRACK, size * k + .020, PAPER, .35 + .65 * torn, 0, 1, 0, .012); laid(CRACK, size * k, BLACK, torn, 0, 1, 0, .018);
                for (int i = 0; i < end; i++) System.arraycopy(all[i], 0, Q[i], 0, 3); n = end; }
            from = Math.max(to, from + 1); }
    }
    /** Broken line on the floor from one place to the other, as (right, ahead), into the pen; {@code slot}: where the heights are kept. */
    private static void jag(int slot, double r0, double a0, double r1, double a1, int many, double amp, double shown, double seed) {
        double dr = r1 - r0, da = a1 - a0, l = Math.sqrt(dr * dr + da * da); pen(); for (int i = 0; i < many; i++) { double s = i / (many - 1.0); if (s > shown + 1e-6 && i > 2) break; double o = (hash(i, seed) - .5) * 2 * amp * Math.min(1, s * 4) * Math.min(1, l / 3), r = r0 + dr * s + da / l * o, a = a0 + da * s - dr / l * o; world(wx(r, a), floor(slot + i, wx(r, a), wz(r, a)), wz(r, a)); }
    }
    /** What is torn from the floor right by the eyes is small there. */
    private static double close(double x, double z) { double d = Math.sqrt((x - cam.x) * (x - cam.x) + (z - cam.z) * (z - cam.z)); return own ? Math.min(1, Math.max(.12, (d - .5) / 2.6)) : 1; }

    // ---- 1. Brutal Cut ----
    /** One stroke where the blade really went: wide, smooth, white from above and blue where it ends. It stays almost a second and only gets thinner, from the tail on. */
    private static void swing(Art a, double t) {
        double lasts = own ? 15 : 22; if (a.sweptCount < 3 || t > lasts) return; double old = ph(t, own ? 6 : 7, lasts), f = own ? .96 : 1.10; near = 0; pen(); for (int i = 0; i < a.sweptCount; i++) trace(a.swept[i], f); smoothed(own ? 14 : 3);
        double thinner = 1 - Math.pow(1 - old, 1.25); stroke(own ? .24 : .46, thinner, a.bare, .30 * old * old, 0, 1 - .5 * ph(t, lasts - 3, lasts), 0);
        for (double at : new double[]{.45, .92}) { double[] p = Q[(int) (at * (n - 1))]; lamp(p[0], p[1], p[2], a.bare, 6.5, .95 * Math.pow(1 - old, 2)); }
    }
    /** The places of the pen without their corners; both ends stay. */
    private static void smoothed(int times) { for (int k = 0; k < times; k++) for (int c = 0; c < 3; c++) { double before = Q[0][c]; for (int i = 1; i < n - 1; i++) { double here = Q[i][c]; Q[i][c] = .25 * before + .5 * here + .25 * Q[i + 1][c]; before = here; } } }
    private static void trace(double[] s, double f) { double o = -.12 + 1.12 * f; world(s[1] + (s[4] - s[1]) * o, s[2] + (s[5] - s[2]) * o, s[3] + (s[6] - s[3]) * o); }

    /** The two outer ones follow the border of what the rule hurts: from beside him to as wide as it is long. The other three share the middle. */
    private static final double[][] FURROWS = {{-.62, .72, -5.05, 4.42}, {-.28, 1.05, -2.35, 4.46}, {0, 1.15, .05, 4.5}, {.28, 1.05, 2.50, 4.40}, {.62, .72, 4.95, 4.45}};
    private static void furrows(Art a, double t) {
        double age = t - a.lands(); if (age < 0) return; settle(t, a.lands()); double fade = ph(t, 34, 44), k = out(age / 2.2);
        for (int j = 0; j < 5; j++) {
            double[] f = FURROWS[j]; boolean outer = j == 0 || j == 4; int many = 14; if (fade < 1) { jag(j * 14, f[0], f[1], f[2], f[3], many, .16, k, j + 40); gash(.085, .95 * fade); }
            double dr = f[2] - f[0], da = f[3] - f[1], l = Math.sqrt(dr * dr + da * da); dr /= l; da /= l; int pieces = outer ? 9 : 7;
            for (int i = 0; i < pieces; i++) {
                double q = (i + .6) / pieces, r = f[0] + dr * l * q, d = f[1] + da * l * q, s = (i + j) % 2 == 0 ? -1 : 1, nr = da * s, na = -dr * s, later = q * 1.9, corner = outer ? 1 - .45 * q : 1; int slot = j * 14 + (int) Math.round(q * 13), id = i * 13 + j * 101;
                double x = wx(r + nr * .17, d + na * .17), z = wz(r + nr * .17, d + na * .17), up = clamp((age - later) / 1.5) * (1 - fade); from(slot, x, z); if (up > 0 && !(far && i % 2 == 1)) slab(id, x, floor(slot, x, z) + .03 + .05 * up - .05 * fade, z, rx * dr + fx * da, rz * dr + fz * da, (.17 + .08 * hash(id, 6)) * (1 - .9 * fade), .15 * (1 - .9 * fade), .06, -s * side * up * (.45 + .35 * hash(id, 8)));
                if (i % 2 == 0 && !far && loose(1) > 0) { double vr = nr * .06 + dr * .05, va = na * .06 + da * .05; pebble(id, wx(r, d), floor(slot, wx(r, d), wz(r, d)) + .05, wz(r, d), rx * vr + fx * va, rz * vr + fz * va, .34 + .2 * hash(id, 9), (.05 + .05 * hash(id, 10)) * close(wx(r, d), wz(r, d)), age - later, 16, floor(slot, wx(r, d), wz(r, d))); }
            }
        }
    }

    /** The blow runs inside what it opened in the floor, and goes out from him to the end. */
    private static void burning(Art a, double t) {
        double age = t - a.lands(); if (age < 0 || age > 11) return; double k = out(age / 2.2), power = Math.pow(1 - age / 11, 1.5); boolean kendo = a.task == NozarashiArtS2C.KENDO; if (kendo) { double l = 1.2 + 3.5 * a.size; jag(0, 0, .75, 0, .75 + l, 18, .06, out(age / 2), 4); ember(.30 * (.6 + .4 * a.size), a.bare, power); for (double at : new double[]{.25, .8}) lamp(wx(0, .75 + l * at), oy + .6, wz(0, .75 + l * at), a.bare, 6, .75 * power); return; }
        for (int j = 0; j < 5; j++) { double[] f = FURROWS[j]; jag(j * 14, f[0], f[1], f[2], f[3], 14, .16, k, j + 40); ember(.17, a.bare, power); } lamp(wx(0, 3), oy + .5, wz(0, 3), a.bare, 6, .7 * power);
    }

    /** What the cut drags along the floor, as wide as what it hurts. */
    private static void sweptDust(Art a, double t) { double age = t - a.lands(); if (age < 0 || age > 20) return; for (int i = 0, all_ = loose(9); i < all_; i++) { double q = Math.toRadians(42 * (2 * (i + .5) / 9 - 1)), late = age - .8 * hash(i, 1), r = 1.5 + 3 * out(late / 7) * (.75 + .25 * hash(i, 7)); puff(i, wx(Math.sin(q) * r, Math.cos(q) * r), wz(Math.sin(q) * r, Math.cos(q) * r), (own ? .52 : .66) + .25 * hash(i, 3), late, 14); } }

    /** What it leaves on a body: the same stroke, across it, and a few sparks as wide as they are bright (ep. 20 of the War); never blood. */
    private static void wounds(Art a, double t, double tilt, double big) {
        for (var b : a.hits) {
            double age = t - b.t; if (!b.seen() || eyes(b.id) || age < 0 || age > 14) continue; double grown = big * Mth.clamp(b.tall / 1.9, .6, 2), vx = cam.x - b.x, vz = cam.z - b.z, v = Math.max(.1, Math.sqrt(vx * vx + vz * vz)); vx /= v; vz /= v; double off = Math.min(v * .6, b.wide * .5 + .12), cx = b.x + vx * off, cy = b.y + b.tall * .62, cz = b.z + vz * off, hx = vz, hz = -vx, c = Math.cos(tilt) * side, s = Math.sin(tilt), g = out(age / 1.1), f = ph(age, 1.5, 14);
            pen(); for (int j = 0; j < 11; j++) { double e = (1 - j / 5.0) * .74 * grown * g, bow = .08 * grown * (1 - Math.pow(j / 5.0 - 1, 2)); world(cx + hx * (e * c - bow * s * side), cy + e * s + bow * c * side, cz + hz * (e * c - bow * s * side)); } stroke(.145 * grown, 1 - Math.pow(1 - f, 1.3), a.bare, .2 * f, 0, 1, .05); lamp(cx + vx * .3, cy, cz + vz * .3, a.bare, 3.5, .7 * (1 - f) * (1 - f));
            for (int i = 0, all_ = some(7); i < all_ && age < 9; i++) { double life = 5 + 4 * hash(i, 3), q = age / life; if (q >= 1 || age < 1.6) continue; double turn = tilt + Math.PI + (hash(i, 5) - .5) * 1.5, go = (.28 + .30 * hash(i, 7)) * grown, dr = Math.cos(turn) * side * go, du = Math.sin(turn) * (tilt > 1 ? -.9 : 1) * go + .10, out_ = (.10 + .12 * hash(i, 9)); pen(); for (int j = 0; j < 5; j++) { double e = Math.max(0, age - .8 * (1 - q) * j / 4.0), e2 = e * (1 - .03 * e); world(cx + hx * dr * e2 + vx * out_ * e2, cy + du * e2 - .022 * e * e, cz + hz * dr * e2 + vz * out_ * e2); } stroke(.042 * grown, q * .7, a.bare, 0, 0, 1, 0); }
        }
    }

    // ---- 2. Spiritual Pressure ----
    /** The floor under it: cracks as far as the rule reaches, and what is loose floats. */
    private static void weighed(Art a, double t) {
        double fade = ph(t, 56, 66); if (fade >= 1) return; double k = out(ph(t, .3, 4.5));
        for (int i = 0; i < 13; i++) { double q = 6.283 * (i + .55 * hash(i, 3)) / 13, l = i % 3 == 0 ? 6 : 3.6 + 2 * hash(i, 7), s = Math.sin(q), c = Math.cos(q); jag(i * 12, .35 * s, .35 * c, l * s, l * c, 12, .30, k, i + 60); gash(.085, .95 * fade); }
        for (int p = 0, all_ = loose(46); p < all_ && !far; p++) { int i = pick(p, all_, 46); double q = 6.283 * hash(i, 5), r = .8 + 5.1 * Math.pow(hash(i, 11), .6), late = .4 + r * .55, g = out((t - late) / 9), fall = 1 - Math.pow(ph(t, 28 + 3 * hash(i, 1), 32 + 3 * hash(i, 1)), 2), x = wx(Math.sin(q) * r, Math.cos(q) * r), z = wz(Math.sin(q) * r, Math.cos(q) * r), h = floor(160 + i, x, z), size = (.035 + .06 * hash(i, 7)) * Math.min(1, (1 - fade) * 2); if (g <= 0 || Double.isNaN(h) || away(x, h + .5, z) < 1) continue;
            double up = ((.25 + 1.5 * Math.pow(hash(i, 2), 1.6)) * g - (still ? 0 : .10 * Math.sin(t * .4 + i) * g)) * fall, spin = still ? i : i + t * .06 * g; at(x, h + up + size * .6, z); aim(Math.cos(spin) * Math.cos(i), Math.sin(spin), Math.cos(spin) * Math.sin(i), size, size * .8, i); put(ROCK, STEEL, KidoMaterial.STONE, torn(0), 0, 0, 0, lit, 0); put(ROCK, INK, KidoMaterial.STONE, torn(0), 0, .008, 0, lit, 0); }
    }
    /** Whole pieces of the floor that come off, lean and hang there, and what grows, that bows away from him and shakes: the strength is told by the world, not by a colour. Only pictures: the floor stays where it is. */
    static void lifted(Art a, double t, com.mojang.blaze3d.vertex.PoseStack pose) {
        if (a.task != NozarashiArtS2C.PRESSURE || t < 0 || t > 58 || !stage(a, t, false) || far) return; stand(a.from.x, a.from.y, a.from.z, a.yaw); var buffers = mc.renderBuffers().bufferSource(); double back = (1 - gone);
        for (int i = 0, all_ = bits < 2 ? 0 : still ? 4 : 8; i < all_; i++) {
            double q = 6.283 * (i + .6 * hash(i, 21)) / all_, r = 2 + 3.2 * hash(i, 23), x = wx(Math.sin(q) * r, Math.cos(q) * r), z = wz(Math.sin(q) * r, Math.cos(q) * r), h = floor(220 + i, x, z), late = .8 + r * .7, g = out((t - late) / 6) * (1 - Math.pow(ph(t, 27 + 3 * hash(i, 1), 32 + 3 * hash(i, 1)), 2)) * back; if (g <= .01 || Double.isNaN(h) || away(x, h, z) < (own ? 3.4 : 1.6)) continue;
            var at = BlockPos.containing(x, h - .05, z); var state = mc.level.getBlockState(at); if (!state.isCollisionShapeFullBlock(mc.level, at) || state.getRenderShape() != RenderShape.MODEL) continue; float size = (float) (.55 + .40 * hash(i, 25)); double up = (.20 + .55 * hash(i, 27)) * g + (still ? 0 : .025 * Math.sin(t * .5 + i * 2) * g), lean = (.16 + .30 * hash(i, 29)) * g;
            pose.pushPose(); pose.translate(x - cam.x, h + up - .03 - cam.y, z - cam.z); pose.mulPose(new org.joml.Quaternionf().rotationAxis((float) lean, (float) -(z - oz) , 0, (float) (x - ox))); pose.mulPose(com.mojang.math.Axis.YP.rotation((float) (hash(i, 31) * 1.2 + (still ? 0 : t * .004 * (i % 2 == 0 ? 1 : -1))))); pose.scale(size, size * .55F, size); pose.translate(-.5, -1, -.5); block(state, at, at.above(), pose, buffers); pose.popPose();
        }
        if (kept.plants == null) { kept.plants = new ArrayList<>(); var middle = BlockPos.containing(a.from); for (var p : BlockPos.betweenClosed(middle.offset(-5, -1, -5), middle.offset(5, 1, 5))) { var state = mc.level.getBlockState(p); if (state.getBlock() instanceof BushBlock && !(state.getBlock() instanceof DoublePlantBlock) && kept.plants.size() < 48) kept.plants.add(p.immutable()); } }
        for (var p : kept.plants) {
            var state = mc.level.getBlockState(p); if (!(state.getBlock() instanceof BushBlock)) continue; double x = p.getX() + .5, z = p.getZ() + .5, dx = x - ox, dz = z - oz, r = Math.max(.3, Math.sqrt(dx * dx + dz * dz)); if (r > 6) continue; double k = out((t - r * .5) / 3) * (1 - ph(t, 40, 56)) * back, shake = still ? 0 : .09 * Math.sin(t * 2.6 + p.getX() * 1.7 + p.getZ() * 2.3); if (k <= .01) continue; var o = state.getOffset(mc.level, p);
            pose.pushPose(); pose.translate(x + o.x - cam.x, p.getY() + o.y - cam.y, z + o.z - cam.z); pose.mulPoseMatrix(new org.joml.Matrix4f().m10((float) (dx / r * (.42 + shake) * k)).m12((float) (dz / r * (.42 - shake) * k))); pose.scale(1.06F, 1.04F, 1.06F); pose.translate(-.5, 0, -.5); block(state, p, p, pose, buffers); pose.popPose();
        }
        buffers.endBatch();
    }
    private static void block(BlockState state, BlockPos at, BlockPos lit, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers) {
        var r = mc.getBlockRenderer(); var model = r.getBlockModel(state); int c = mc.getBlockColors().getColor(state, mc.level, at, 0), light = net.minecraft.client.renderer.LevelRenderer.getLightColor(mc.level, lit); var none = net.minecraftforge.client.model.data.ModelData.EMPTY;
        for (var type : model.getRenderTypes(state, net.minecraft.util.RandomSource.create(42), none)) r.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(net.minecraftforge.client.RenderTypeHelper.getEntityRenderType(type, false)), state, model, c == -1 ? 1 : (c >> 16 & 255) / 255F, c == -1 ? 1 : (c >> 8 & 255) / 255F, c == -1 ? 1 : (c & 255) / 255F, light, OverlayTexture.NO_OVERLAY, none, type);
    }
    /** Where the face stands: its foot, the way it looks, half its width and its height. */
    private record Face(double x, double y, double z, double nx, double nz, double half, double tall, double scale, double seed, double grown, double leaves, double t) { }
    /** For who uses it, over the heads of who he looks at (ch. 310): ten blocks ahead, or right before the wall, smaller, so that it fills the same of the view. For everybody else, behind him (113), turned a little to who looks: of its edge nothing would be seen. */
    private static Face face(Art a, double t) {
        double grown = smooth(ph(t, .5, 6)), leaves = smooth(ph(t, 26, 36)); if (grown <= 0 || leaves >= 1) return null;
        if (own) {
            stand(a.x, a.y, a.z, a.yaw); double eye = 1.62, far_ = 10.6, best = far_; var from = new Vec3(ox, oy + eye, oz);
            for (double[] to : new double[][]{{0, 2.6}, {0, 7.6}, {-2.6, 5}, {2.6, 5}}) { var end = new Vec3(wx(to[0], far_), oy + to[1], wz(to[0], far_)); var hit = mc.level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); if (hit.getType() != HitResult.Type.MISS) best = Math.min(best, hit.getLocation().distanceTo(from) / end.distanceTo(from) * far_ - .5); }
            double k = Math.max(.12, best / far_); return new Face(wx(0, far_ * k), oy + eye + (2.2 - eye) * k, wz(0, far_ * k), -fx, -fz, 3.3 * k, 6 * k, k, a.seed, grown, leaves, t);
        }
        stand(a.from.x, a.from.y, a.from.z, a.yaw); var from = new Vec3(ox, oy + 1.8, oz); var hit = mc.level.clip(new ClipContext(from, new Vec3(wx(0, -2.4), oy + 1.8, wz(0, -2.4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); double back = hit.getType() == HitResult.Type.MISS ? 1.9 : Math.max(.3, hit.getLocation().distanceTo(from) - .5);
        double x = wx(0, -back), z = wz(0, -back), want = Math.atan2(cam.z - z, cam.x - x), is = Math.atan2(fz, fx), turn = Mth.wrapDegrees((float) Math.toDegrees(want - is)), by = Math.toRadians(Mth.clamp(turn, -60, 60)) ; return new Face(x, oy + .75, z, Math.cos(is + by), Math.sin(is + by), 2.6, 5.5, 1, a.seed, grown, leaves, t);
    }
    private static void pressure(Art a, double t, boolean all) {
        double k = out(t / 4), e = smooth(ph(t, 26, 36)), low = 1 - ph(t, 44, 60), power = k * (1 - e); stand(a.x, a.y, a.z, own ? a.look : a.yaw);
        if (all) { double fade = Math.pow(1 - ph(t, 6, 40), 1.4); stand(a.from.x, a.from.y, a.from.z, a.yaw); for (int i = 0; i < 13; i++) { double q = 6.283 * (i + .55 * hash(i, 3)) / 13, l = i % 3 == 0 ? 6 : 3.6 + 2 * hash(i, 7), s = Math.sin(q), c = Math.cos(q); jag(i * 12, .35 * s, .35 * c, l * s, l * c, 12, .30, out(ph(t, .3, 4.5)), i + 60); ember(.17, true, fade); } stand(a.x, a.y, a.z, own ? a.look : a.yaw); }
        if (!own) { mist(a.x, a.y + .35, a.z, .5, 4.2, .62 * k * (1 - .6 * e) * low, a.seed * .11); leaves(a.x, a.y + 1.0, a.z, .45, 1.9, .8, .45, .7, .75 * power, 3); }
        if (all) for (int i = 0, all_ = loose(11); i < all_; i++) { double q = 6.283 * (i + .6 * hash(i, 1)) / 11, age = t - .4 - .8 * hash(i, 5), r = 1.0 + 4.4 * out(age / 13) * (.8 + .2 * hash(i, 3)); puff(i, a.from.x + Math.sin(q) * r, a.from.z + Math.cos(q) * r, (own ? .6 : .8) + .3 * hash(i, 7), age, 14); }
        var f = face(a, t); if (f != null) skull(f, a);
        int held = 0; for (var b : a.hits) if (b.seen() && !eyes(b.id) && held++ < 12) weight(b, t - b.t);
        lamp(a.x, a.y + 1.3, a.z, true, 9, (own ? .7 : 1.15) * power + .25 * k * low);
    }
    /** One moment of the face: when, how open its eyes are, how they slant, how open the mouth is, how far it has run down, and its size. Only teeth first; then it looks angry; then it is hollow; then it melts (ep. 39 and 201). */
    private static final double[][] LOOKS = {{0, .50, .10, 1.50, .10, 1.35}, {5, .60, .20, 1.50, .25, 1.25}, {8, 1, -.42, .90, .45, 1.05}, {13, 1.02, -.45, 1.15, .70, 1.02}, {16, 1.22, .12, .25, .85, 1}, {21, 1.25, .05, .45, 1.10, 1}, {24, 1.05, -.50, 1.30, 1.50, 1.03}, {36, 1.20, -.30, 2, 2.40, 1.08}};
    private static double[] look(double t) { int i = 0; while (i < LOOKS.length - 2 && t >= LOOKS[i + 1][0]) i++; double[] a = LOOKS[i], b = LOOKS[i + 1], c = new double[6]; double k = smooth((t - a[0]) / (b[0] - a[0])); for (int j = 0; j < 6; j++) c[j] = lerp(a[j], b[j], k); return c; }
    private static void skull(Face f, Art a) {
        double ex = f.nz, ez = -f.nx, t = still ? 17 : f.t, there = f.grown * (1 - f.leaves); var l = look(t);
        ZarakiLight.upright(ZarakiLight.BURST, f.x - f.nx * .35 * f.scale, f.y + f.tall * .44, f.z - f.nz * .35 * f.scale, ex, ez, f.tall * .98, -1, -1, 1, 1, four(.9, .5, .9, 0), four(.66 * there * left(), 0, f.seed * .13, 0), .3);
        ZarakiLight.upright(ZarakiLight.FACE, f.x, f.y + .30 * f.tall * (1 - l[5]), f.z, ex, ez, f.tall * l[5], -.66, -.14, .66, 1.25, four(l[1], l[2], l[3], l[4]), four(f.grown * left(), f.leaves, f.seed * .13, 0), 0);
        for (double up : new double[]{.35, .8}) lamp(f.x + f.nx * 1.1 * f.scale, f.y + f.tall * up, f.z + f.nz * 1.1 * f.scale, true, 12 * Math.max(.5, f.scale), 1.5 * there);
    }
    /** The air falls on the body, lit: one wide veil that comes down behind it, and its own light. That is the slowness, for as long as it lasts. */
    private static void weight(Body b, double age) {
        double k = ph(age, .5, 3) * (1 - ph(age, 52, 60)), first_ = Math.exp(-Math.max(0, age - 4) / 9); if (k <= 0) return; double high = Math.max(2.4, b.tall * 1.7); turned(b.x, b.z, b.wide * .5 + .15);
        ZarakiLight.upright(ZarakiLight.WEIGHT, px_, b.y, pz_, ux, uz, .62 + b.wide * .6, high * 1.25, -1, 0, 1, 1, four(0, 0, 0, 0), four(k * (.45 + .50 * first_), 0, b.id % 11 * .09, 0), 0);
        mist(b.x, b.y + .25, b.z, b.wide * .5 + .1, 1.3, k * (.25 + .45 * first_), b.id % 7 * .13); lamp(b.x, b.y + b.tall + .5, b.z, true, 3.2, k * (.35 + .9 * first_));
    }

    // ---- 3. The eyepatch ----
    private static final double COLUMN = 4.6;
    /** Shards and stones that the first burst lifts. */
    private static void burst(Art a, double t) {
        double age = t - COLUMN; if (age < 0) return; stand(a.from.x, a.from.y, a.from.z, a.yaw); double fade = ph(t, 40, 50);
        if (fade < 1) for (int i = 0; i < 12; i++) { double q = 6.283 * i / 12 + hash(i, 1), l = 1.3 + 1.4 * hash(i, 3), s = Math.sin(q), c = Math.cos(q); jag(i * 7, .3 * s, .3 * c, l * s, l * c, 7, .2, out(age / 3), i + 90); gash(.05, .95 * fade); }
        for (int c = 0, all_ = loose(26); c < all_ && !far; c++) { int i = pick(c, all_, 26); double q = 6.283 * hash(i, 5), r = (.7 + 1.9 * hash(i, 11)) * .6, s = Math.sin(q), co = Math.cos(q), x = wx(s * r, co * r), z = wz(s * r, co * r); pebble(i, x, floor(90 + i, x, z) + .05, z, (rx * s + fx * co) * .07, (rz * s + fz * co) * .07, .55 + .35 * hash(i, 1), (.035 + .05 * hash(i, 7)) * close(x, z), age, 20, floor(90 + i, x, z)); }
    }
    /** A column with a white heart and two threads that go around it by corners (ep. 39), out of a burst that leaves only his shape (ep. 244). It ends by going up: its foot comes off the floor. From inside, it climbs on both sides of the view. */
    private static void column(Art a, double t, boolean all) {
        stand(a.x, a.y, a.z, own ? a.look : a.yaw); double k = out(ph(t, COLUMN, COLUMN + 1.6)), e = ph(t, 13, 20), left = 1 - e, old = ph(t, 14, 40);
        if (!own && t > 2.6 && t < 9) { double l = ph(t, 2.6, 4.6) * (1 - ph(t, 6, 9)); stand(a.x, a.y, a.z, a.look); leaves(wx(.12 * side, .1), a.y + 1.62, wz(.12 * side, .1), .30, .75, 1, .7, .4, .9 * l, 5); stand(a.x, a.y, a.z, a.yaw); } // before the strap gives, the eye already lets some through
        if (k <= 0) return;
        if (all && old < 1) { stand(a.from.x, a.from.y, a.from.z, a.yaw); for (int i = 0; i < 12; i++) { double q = 6.283 * i / 12 + hash(i, 1), l = 1.3 + 1.4 * hash(i, 3), s = Math.sin(q), c = Math.cos(q); jag(i * 7, .3 * s, .3 * c, l * s, l * c, 7, .2, out((t - COLUMN) / 3), i + 90); ember(.13, true, Math.pow(1 - old, 1.5)); } stand(a.x, a.y, a.z, own ? a.look : a.yaw); }
        if (e >= 1) return; double swell = 1 + .35 * Math.exp(-Math.max(0, t - COLUMN - 1) / 2.5), lifts = e <= 0 ? -1 : 15 * smooth(e);
        if (kept.above == Floor.UNKNOWN) { var from = new Vec3(a.x, a.y + 1, a.z); var hit = mc.level.clip(new ClipContext(from, from.add(0, 14, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); kept.above = hit.getType() == HitResult.Type.MISS ? 15 : hit.getLocation().y - a.y; }
        double high = Math.min(kept.above, 15), top = kept.above < 15 ? high + 3 : 15 * k + .5;
        if (!own) {
            leaves(a.x, a.y + 1.15, a.z, .75, 2.9 * swell * k, 1, 1, .15, Math.min(1, 1.6 * left), 2); mist(a.x, a.y + .4, a.z, .5, 4.5, .8 * k * left, 4);
            turned(a.x, a.z, .60); ZarakiLight.upright(ZarakiLight.COLUMN, px_, a.y, pz_, ux, uz, 1, -2, -.2, 2, high, four(.56 * swell * (1 - .45 * e), 1.25, lifts, top), four(1, 0, a.seed * .11, 0), .05);
        } else for (int s = -1; s < 2; s += 2) { double x = wx(s * 1.75, 1.25), z = wz(s * 1.75, 1.25); turned(x, z, 0); ZarakiLight.upright(ZarakiLight.COLUMN, x, a.y, z, ux, uz, 1, -1.2, -.2, 1.2, Math.min(high, 8), four(.36 * (1 - .5 * e), 0, lifts * .5, top), four(.92, 0, s * .2 + .5, 0), 0); }
        lamp(a.x, a.y + 1.6, a.z, true, 13, (own ? 1.1 : 1.9) * k * left); lamp(a.x, a.y + 5, a.z, true, 13, (own ? .7 : 1.2) * k * left);
    }
    /** What stays while the eyepatch is off: a burst that never closes behind him and a mist at his feet, the lower the less reiatsu is left, and the blade lit from behind. Once a second some of it comes off, which is the price. From inside, only the blade and the fist. */
    static void aura(AbstractClientPlayer p, double level, double now) {
        if (level <= .01) return; double x = Mth.lerp(partial, p.xo, p.getX()), y = Mth.lerp(partial, p.yo, p.getY()), z = Mth.lerp(partial, p.zo, p.getZ()), away = away(x, y + 1, z); if (away > NOTHING) return;
        own = eyes(p.getId()); far = away > MIDDLE; side = p.getMainArm() == HumanoidArm.LEFT ? -1 : 1; gone = 0; near = 0; double t = still ? 40 : now % 7200, flick = level > .25 || still ? 1 : .55 + .45 * (Math.sin(t * 2.3) > -.2 ? 1 : 0), lv = (.12 + .88 * level) * flick * (1 + .07 * Math.sin(t * .31));
        if (!own && !p.isSwimming() && !p.isFallFlying()) { double low = p.isCrouching() ? .8 : 1; leaves(x, y + 1.0 * low, z, .38, (1.15 + .85 * lv) * low, .9, .62, .65, .45 + .40 * lv, p.getId() % 9 * .1); mist(x, y + .3, z, .30, 1.5 + 1.5 * lv, .35 + .35 * lv, .3); }
        if (away < FAR && (own && NozarashiArts.through < 0 ? NozarashiHands.blade(p, partial, BLADE) : BladeTrail.point(p.getId(), BLADE))) {
            double gx = BLADE[3], gy = BLADE[4], gz = BLADE[5], dx = BLADE[0] - gx, dy = BLADE[1] - gy, dz = BLADE[2] - gz; pen(); for (int i = 0; i < 9; i++) { double q = -.02 + 1.10 * i / 8; world(gx + dx * q, gy + dy * q, gz + dz * q); } stroke((own ? .135 : .17) * (.6 + .4 * lv), still ? 0 : .10 + .08 * Math.sin(t * .9), true, 0, .6, .55 + .45 * lv, own ? -.05 : -.10);
            if (own) mist(gx - dx * .06, gy - dy * .06, gz - dz * .06, .08, .30, .75 * lv, .7);
            double shred = t % 20 / 9; int which = (int) (t / 20); if (shred < 1 && !still) { double q = .55 + .4 * hash(which, 3), up = .10 + (own ? .35 : .9) * shred; leaves(gx + dx * q + .12 * Math.sin(shred * 5 + which), gy + dy * q + up, gz + dz * q, .05, (own ? .10 : .34) * (1 - shred * .5), 1, .5, .5, .9 * (1 - shred), which % 9 * .1); }
        }
        if (!own || level > .6) lamp(x, y + 1.1, z, true, 6, .75 * lv);
    }
    private static final double[] BLADE = new double[6];

    // ---- 4. Kendo ----
    /** One band of light as high as the blow, from the sky to the floor (ep. 201 and 202). It passes at once and stays there, thinner and thinner. */
    private static void line(Art a, double t) {
        double k = ph(t, 11.1, 12.3), old = ph(t, 13.5, 24); if (k <= 0 || old >= 1) return; double power = .72 + .28 * a.size, r = 3.35 * power, head = 125 - 158 * k, begin = 125 - 40 * old * old; if (begin - head < 8) return; int many = far ? 14 : 26; near = 0;
        pen(); for (int i = 0; i < many; i++) { double q = Math.toRadians(lerp(begin, head, i / (many - 1.0))); to(0, .35 + Math.cos(q) * r, Math.max(.03, 1.25 + Math.sin(q) * r)); } stroke((own ? .40 : .68) * power, 1 - Math.pow(1 - old, 1.3), a.bare, 0, .42, 1, 0);
        for (double at : new double[]{.35, .8}) { double[] p = Q[(int) (at * (n - 1))]; lamp(p[0], p[1], p[2], a.bare, 8, .85 * Math.pow(1 - old, 2)); }
    }
    /** Dust stands beside them and never before them: how much of a heap is left where it would hide who strikes or who is struck from who looks. */
    private static double beside(Art a, double x, double z, double wide) { double left = own ? 1 : clear(a.x, a.z, x, z, wide); for (var b : a.hits) if (b.seen()) left = Math.min(left, clear(b.x, b.z, x, z, wide)); return left; }
    private static double clear(double bodyX, double bodyZ, double x, double z, double wide) {
        double bx = bodyX - cam.x, bz = bodyZ - cam.z, body = Math.max(.1, Math.sqrt(bx * bx + bz * bz)), dx = x - cam.x, dz = z - cam.z, ahead = (dx * bx + dz * bz) / body; if (ahead > body + .2) return 1; // behind him it hides nothing
        return .06 + .94 * smooth((Math.abs(dx * bz - dz * bx) / body - .35 - wide * .25) / (own ? .25 : .45 + wide * .55));
    }
    /** What it throws out of the floor, on both sides of the gap: two walls of dust in points, higher than he is, that open, hang and come apart. */
    private static void walls(Art a, double t) {
        double age = t - a.lands(); if (age < 0 || age > 30 || bits < 2) return; double power = .55 + .45 * a.size, l = 1.2 + 3.5 * a.size; int all_ = far || still ? 3 : 5;
        for (int s = -1; s < 2; s += 2) for (int i = 0; i < all_; i++) {
            double q = (i + .35 + .3 * hash(i, s + 3)) / all_, late = age - q * 2.2; if (late <= 0) continue; double high = (3.5 + 1.7 * hash(i, s + 5)) * power * (own ? .50 + .45 * q : 1), wide = .60 + high * .22, up = out(late / 4.5), e = ph(late, 5 + 3 * hash(i, 7), 24), x = s * (.28 + wide * .72 + .035 * late), y = .75 + q * l, px = wx(x, y), pz = wz(x, y), h = floor(320 + i * 2 + (s > 0 ? 1 : 0), px, pz); if (Double.isNaN(h)) continue; from(320 + i * 2 + (s > 0 ? 1 : 0), px, pz);
            double bright = light(px, h + 1, pz), near_ = clamp((away(px, h + 1, pz) - .9) / 1.2); turned(px, pz, 0); ZarakiLight.upright(ZarakiLight.DUST, px, h - .05, pz, ux, uz, wide, high * 1.1, -1, 0, 1, 1.12, four(up * (1 + .10 * e), e, 1 + i + (s > 0 ? 5 : 0), 0), dusty(bright, near_ * beside(a, px, pz, wide)), 0);
        }
    }
    /** And so is the floor: a gap ahead, and two rows of slabs that lean away from it, as long as the breath that went into it. */
    private static void split(Art a, double t) {
        double age = t - a.lands(); if (age < 0) return; settle(t, a.lands()); double power = a.size, l = 1.2 + 3.5 * power, g = out(age / 2), fade = ph(t, 58, 70), from = .75, strong = .6 + .4 * power;
        if (fade < 1) { jag(0, 0, from, 0, from + l, 18, .06, g, 4); gash(.20 * strong, .95 * fade); }
        for (int i = 0; i < 11 && fade < 1; i++) for (int s = -1; s < 2; s += 2) { double q = (i + .5) / 11, late = age - q * 1.6; if (q * l > l * g + .1 || late < 0) continue; int id = i * 2 + (s > 0 ? 1 : 0); double up = out(late / 2) * (1 - fade), some = .5 + .5 * hash(id, 3), w = .26 * (1 - .35 * q) * (.7 + .3 * power), x = s * (.20 + w * .8), y = from + .03 + q * l, px = wx(x, y), pz = wz(x, y), turn = .10 * (hash(id, 7) - .5); from(20 + id, px, pz); slab(id, px, floor(20 + id, px, pz) + .02 + .12 * up * some - .06 * fade, pz, fx + rx * turn, fz + rz * turn, l / 24 * (1 - .9 * fade), w * (1 - .9 * fade), .07, -s * side * up * (.34 + .30 * some)); }
        for (int c = 0, all_ = loose(14); c < all_ && !far; c++) { int i = pick(c, all_, 44); double q = hash(i, 3), s = (i + i / 2) % 2 == 0 ? -1 : 1, late = age - q * 1.8, x = s * (.12 + .2 * hash(i, 1)), y = from + .05 + q * l, px = wx(x, y), pz = wz(x, y), h = floor(44 + i, px, pz), vr = s * (.05 + .10 * hash(i, 2)); from(44 + i, px, pz); pebble(i, px, h + .05, pz, rx * vr + fx * .02, rz * vr + fz * .02, .34 + .25 * hash(i, 4), (.05 + .05 * hash(i, 6)) * close(px, pz), late, 18, h); }
    }
    /** All his wind went into it: two breaths, seen. */
    private static void breath(Art a, double t) {
        if (t < 20.5 || t > 38 || far || bits < 2 || !a.there) return; stand(a.x, a.y, a.z, a.look); int old = ground; ground = 0xFFFFFF;
        for (double b : new double[]{20.5, 26.5}) for (int i = 0; i < 4; i++) { double age = t - b - i * .5; if (age < 0 || age >= 9) continue; double f = age / 9, x = .05 * (hash(i, 1) - .5) * (1 + 4 * f), y = .62 + .10 + .5 * f, px = wx(x, y), pz = wz(x, y), up = 1.32 + .05 - .10 * f + .10 * f * f; if (own) continue; PaperDust.add(i, px, oy + up, pz, .05 + .13 * f, (hash(i, 3) - .5), .25 + .75 * f, ground); }
        ground = old;
    }

}
