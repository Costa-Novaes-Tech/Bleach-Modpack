package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.BladeTrail;
import com.bleachmod.client.kido.NozarashiArts.*;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.common.network.s2c.NozarashiArtS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

import java.lang.Math;
import java.util.*;
import static com.bleachmod.client.kido.Ink.*;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.client.kido.SealedShow.*;
import static com.bleachmod.client.kido.SteelArts.out;

/**
 * How the arts of the sealed Nozarashi look, tick by tick: a chipped blade that bites the air, a floor that comes up, and reiatsu he does not hold back.
 * The cut follows ch. 108, 109, 112, 145 and 308; the face of the pressure 113 and 310 and ep. 39; the eyepatch 112, 113 and 308 and ep. 244 and 247; the Kendo 311 and ep. 202.
 * Two turns each frame: {@link #solid} is steel, stone and dust, lit by the place; {@link #shining} is reiatsu, with a light of its own. Without the eyepatch the two cuts go from the first to the second.
 */
final class NozarashiShow {
    private static final KidoMesh RIM = KidoMesh.of("nz_rim"), RIM_INK = KidoMesh.of("nz_rim_ink"), RIM_FAR = KidoMesh.of("nz_rim_far"), RIM_FAR_INK = KidoMesh.of("nz_rim_far_ink"), TEAR = KidoMesh.of("nz_tear"), TEAR_INK = KidoMesh.of("nz_tear_ink"), CRACK = KidoMesh.of("nz_crack"), BEAM = KidoMesh.of("nz_beam"), BEAM_INK = KidoMesh.of("nz_beam_ink"), ROCK = KidoMesh.of("ry_stone"), STRAND = KidoMesh.of("nz_hair");
    private static final KidoMesh[] TONGUE = KidoMesh.of("nz_tongue", 3), TONGUE_INK = KidoMesh.of("nz_tongue_ink", 3), LICK = KidoMesh.of("nz_lick", 2), LICK_INK = KidoMesh.of("nz_lick_ink", 2), SLAB_ = KidoMesh.of("nz_slab", 2);
    private static final double MIDDLE = 22, FAR = 44, NOTHING = 64; private static final int STEEL_ = WHITE, GOLD = REIATSU;
    private NozarashiShow() { }

    /** What one art finds in the world once and keeps, besides the floor: when it looked last, how high the air is free over him, and where the face stands. */
    private static final class Kept extends Ink.Floor { double looked = UNKNOWN, above = UNKNOWN; final int[] tones = new int[420]; Kept(Vec3 at) { super(at, 420); color = tone(at.x, at.y - .1, at.z, color); } }
    /** The colour of the block there, as it is seen: what grows takes that of its place. */
    private static int tone(double x, double y, double z, int none) {
        var at = net.minecraft.core.BlockPos.containing(x, y, z); var state = mc.level.getBlockState(at); if (state.isAir()) return none; int map = state.getMapColor(mc.level, at).col, grown = mc.getBlockColors().getColor(state, mc.level, at, 0); if (grown == -1 || grown == 0) return map == 0 ? none : map;
        return (int) ((grown >> 16 & 255) * .62) << 16 | (int) ((grown >> 8 & 255) * .62) << 8 | (int) ((grown & 255) * .62);
    }
    /** What comes up there is a piece of what is there: of the grass, or of the bottom of the crater. */
    private static void from(int slot, double x, double z) { double h = floor(slot, x, z); if (Double.isNaN(h)) return; if (kept.tones[slot] == 0) kept.tones[slot] = 1 + tone(x, h - .05, z, kept.color); ground = kept.tones[slot] - 1; }
    private static Kept kept; private static double clock; private static boolean calm;
    static void begin(Minecraft game, float at) { Ink.begin(game, at, 1.6); dirt = STEEL_; calm = VisualComfort.flash() <= 0; clock = com.bleachmod.client.impact.ImpactClock.now(at); FACES.clear(); }
    static boolean eyes(int entity) { mc = Minecraft.getInstance(); return Ink.eyes(entity, NozarashiArts.through); }

    /** False when there is nothing of it to see from here. */
    private static boolean stage(Art a, double t, boolean shines) {
        if (t < 0) return false; side = a.side; gone = a.gone(t); own = eyes(a.owner); double away = away(a.x, a.y + 1, a.z); if (away > NOTHING || gone >= 1) return false; far = away > MIDDLE; near = 0; for (var b : a.hits) if (eyes(b.id)) near = 1;
        if (!(a.kept instanceof Kept)) a.kept = new Kept(a.from); found = kept = (Kept) a.kept; ground = kept.color; home(a); lit = shines ? 1 : light(wx(0, 1.5), oy, wz(0, 1.5)); dye = shines ? GOLD : STEEL_; return true;
    }
    /** Until the blow is down it is wherever he is, and looks where he looks; then it stays where it landed. */
    private static void home(Art a) { if (a.landed || !a.there) stand(a.from.x, a.from.y, a.from.z, a.yaw); else stand(a.x, a.y, a.z, a.look); }
    /** The crater of the rule opens on the tick of the damage and is told a little later: until it is there, the floor is looked at again. */
    private static void settle(double t, double lands) { double tick = Math.floor(t); if (tick != kept.looked && t < lands + 4) { kept.looked = tick; kept.forget(); Arrays.fill(kept.tones, 0); } }

    static void solid(Art a, double t) {
        if (!stage(a, t, false)) return; boolean all = away(a.from.x, a.from.y + 1, a.from.z) < FAR;
        switch (a.task) {
            case NozarashiArtS2C.CUT -> { if (!a.bare) { swing(a, t, STEEL_); wounds(a, t, STEEL_, -.75, 1, false); } if (all) furrows(a, t, false); }
            case NozarashiArtS2C.PRESSURE -> { if (all) weighed(a, t, false); }
            case NozarashiArtS2C.BARE -> { if (all) burst(a, t); }
            case NozarashiArtS2C.KENDO -> { if (!a.bare) { line(a, t, STEEL_); wounds(a, t, STEEL_, 1.52, 1.35, true); } if (all) split(a, t, false); breath(a, t); }
            default -> { }
        }
        near = 0; open = false;
    }
    static void shining(Art a, double t) {
        if (!stage(a, t, true)) return; boolean all = away(a.from.x, a.from.y + 1, a.from.z) < FAR;
        switch (a.task) {
            case NozarashiArtS2C.CUT -> { if (a.bare) { swing(a, t, GOLD); wounds(a, t, GOLD, -.75, 1, false); if (all) furrows(a, t, true); } }
            case NozarashiArtS2C.PRESSURE -> { if (all) weighed(a, t, true); pressure(a, t, all); }
            case NozarashiArtS2C.BARE -> column(a, t, all);
            case NozarashiArtS2C.KENDO -> { if (a.bare) { line(a, t, GOLD); wounds(a, t, GOLD, 1.52, 1.35, true); if (all) split(a, t, true); } }
            default -> { }
        }
        near = 0; open = false;
    }

    // ---- flat pieces that turn to who looks ----
    /** Along the places of the pen: the ink a little behind, and the piece. {@code size}: its width, to each side; {@code back}: how far behind the ink stays. */
    private static void band(KidoMesh m, KidoMesh ink, int row, double size, double back, double torn, double flow, double heat) {
        if (n < 2 || (torn = torn(torn)) >= 1) return; if (plain()) { size *= less(torn); torn = 0; } R.clear();
        for (int i = 0; i < n; i++) {
            double[] p = Q[i], a = Q[Math.max(0, i - 1)], b = Q[Math.min(n - 1, i + 1)]; double tx = b[0] - a[0], ty = b[1] - a[1], tz = b[2] - a[2], vx = cam.x - p[0], vy = cam.y - p[1], vz = cam.z - p[2], d = Math.max(.05, Math.sqrt(vx * vx + vy * vy + vz * vz)); vx /= d; vy /= d; vz /= d;
            double ux = ty * vz - tz * vy, uy = tz * vx - tx * vz, uz = tx * vy - ty * vx, l = Math.sqrt(ux * ux + uy * uy + uz * uz); if (l < 1e-6) { ux = 1; uy = uz = 0; l = 1; } double k = Math.max(.12, Math.min(1, d / room)); R.add(p[0], p[1], p[2], size * k, Math.min(back, d * .12), 1, ux / l, uy / l, uz / l, vx, vy, vz);
        }
        open = true; along(R); if (ink != null) put(ink, PEN, row, torn, flow, 0, 0, lit, 0); put(m, row == GOLD ? SLAB : STEEL, row, torn, flow, 0, heat, row == GOLD ? 1 : pale(), 0); open = false;
    }
    /** A lick of reiatsu from the floor or from a body: it whips, splits and comes off at the point. {@code leanX, leanZ}: where it leans in the world, per block of its height; {@code low}: a simple one, for what is far or many. */
    private static void tongue(int i, double x, double y, double z, double h, double w, double t, double leanX, double leanZ, double sway, double torn, boolean low) {
        if (h < .03) return; double seed = i * 2.39, u = still ? seed : t * .62 + seed, tall = h * (1 + .12 * Math.sin(u * 1.7)), vx = cam.x - x, vz = cam.z - z, v = Math.max(.1, Math.sqrt(vx * vx + vz * vz)), ax = vz / v, az = -vx / v; int many = low ? 5 : 8;
        pen(); for (int j = 0; j < many; j++) { double s = j / (many - 1.0), lean = Math.pow(s, 1.35) * tall, sw = .74 * sway * h * Math.pow(s, 1.25) * (Math.sin(s * 5.2 - u * 1.9 + seed) + .5 * Math.sin(s * 11 - u * 3.1 + seed * 3)); world(x + leanX * lean + ax * sw, y + s * tall, z + leanZ * lean + az * sw); }
        band(low ? LICK[i & 1] : TONGUE[i % 3], low ? LICK_INK[i & 1] : TONGUE_INK[i % 3], GOLD, w, low ? .12 : .22, torn, still ? seed : seed - t * .09, calm ? -.22 : 0);
    }
    private static void tongue(int i, double x, double y, double z, double h, double w, double t, double leanX, double leanZ, double sway, double torn) { tongue(i, x, y, z, h, w, t, leanX, leanZ, sway, torn, far); }
    /** A line of light with its border of ink behind it. */
    private static void thread(double size, boolean pale, double torn) { dye = GOLD; hair(size + .014, BLACK, torn, -.02); hair(size, pale && !calm ? WHITE_ : PAPER, torn, 0); }
    /** How many licks of fire these options leave: never so few that the shape is lost. */
    private static int fires(int all) { return (int) Math.ceil(all * (far ? .55 : 1) * (still ? .45 : 1) * (bits == 3 ? 1 : .8)); }

    /** A piece of the floor that the blow lifted: half sizes, the way it points, and how it leans to one side. */
    private static void slab(int i, double x, double y, double z, double dx, double dz, double long_, double wide, double thick, double tilt) {
        if (Double.isNaN(y) || long_ < .02) return; double c = Math.cos(tilt), s = Math.sin(tilt), ax = -dz, az = dx; at(x, y, z); axes(dx * long_, 0, dz * long_, -ax * s * thick, c * thick, -az * s * thick, ax * c * wide, s * wide, az * c * wide); var m = SLAB_[i & 1]; put(m, STEEL, KidoMaterial.STONE, torn(0), 0, 0, 0, lit, 0); if (!far) put(m, INK, KidoMaterial.STONE, torn(0), 0, .010 + away(x, y, z) * .0008, 0, lit, 0);
    }
    /** A crack in the floor along the places of the pen: black, wide where it begins, with a pale lip; {@code glow}: what still burns inside, in the shining turn. */
    private static void gash(double size, double torn, boolean shines, double glow) {
        for (int from = 0, end = n; from < end - 2; ) { // a step in the floor breaks it in two
            int to = from + 1; while (to < end && Math.abs(Q[to][1] - Q[to - 1][1]) < .6 && !Double.isNaN(Q[to][1])) to++; if (to - from > 2) {
                double k = 1 - .55 * from / (double) end; var keep = new double[to - from][3]; for (int i = from; i < to; i++) keep[i - from] = Q[i].clone(); var all = new double[end][3]; for (int i = 0; i < end; i++) all[i] = Q[i].clone(); pen(); for (var p : keep) world(p[0], p[1], p[2]);
                if (shines) { if (glow > .03) laid(CRACK, size * .46 * k, WHITE_, 1 - glow, 0, 1, 0, .026); } else { laid(CRACK, size * k + .020, PAPER, .35 + .65 * torn, 0, 1, 0, .012); laid(CRACK, size * k, BLACK, torn, 0, 1, 0, .018); }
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
    /** The rim of the cut, where the chipped edge really went: bitten, with one scratch for each chip, and nothing inside. */
    private static void swing(Art a, double t, int row) {
        if (a.sweptCount < 2 || t > 11) return; double end = Math.min(t, NozarashiArts.SWUNG), begin = end - 2.4 * (1 - .5 * ph(t, NozarashiArts.SWUNG, 11)), torn = .8 * ph(t, 7.3, 11), long_ = own ? 1.12 : 1.32, wide = own ? .62 : 1.5;
        int last = a.sweptCount - 1, first = last; while (first > 0 && a.swept[first - 1][0] >= begin) first--; int many = last - first + 1; if (many < 2) return;
        rim(a, last, many, long_, row, wide * .150, torn); rim(a, last, many, long_ * .90, row, wide * .060, torn);
        strand = STRAND; for (int i = 0; i < 6; i++) { double f = .45 + (long_ * .86 - .45) * (i + .5) / 6 + .04 * (hash(i, 7) - .5); int from = (int) (many * .10 * hash(i, 3)), to = many - (int) (many * .5 * hash(i, 5)); if (to - from < 2) continue; pen(); for (int j = from; j < to && n < Q.length; j++) trace(a.swept[last - j], f); dye = row; if (row == GOLD) lit = 1; hair(wide * (.007 + .012 * hash(i, 11)), i % 2 == 0 ? BLACK : WHITE_, .15 + torn, .01); } strand = HAIR;
    }
    private static void trace(double[] s, double f) { double o = -.12 + 1.12 * f; world(s[1] + (s[4] - s[1]) * o, s[2] + (s[5] - s[2]) * o, s[3] + (s[6] - s[3]) * o); }
    private static void rim(Art a, int last, int many, double f, int row, double size, double torn) { near = 0; pen(); for (int j = 0; j < many; j++) trace(a.swept[last - j], f); band(far ? RIM_FAR : RIM, far ? RIM_FAR_INK : RIM_INK, row, size, .03, torn, a.seed, row == GOLD && calm ? -.2 : 0); }

    /** The two outer ones follow the border of what the rule hurts: from beside him to as wide as it is long. The other three share the middle. */
    private static final double[][] FURROWS = {{-.62, .72, -5.05, 4.42}, {-.28, 1.05, -2.35, 4.46}, {0, 1.15, .05, 4.5}, {.28, 1.05, 2.50, 4.40}, {.62, .72, 4.95, 4.45}};
    private static void furrows(Art a, double t, boolean shines) {
        double age = t - a.lands(); if (age < 0) return; settle(t, a.lands()); double fade = ph(t, 34, 44), k = out(age / 2.2);
        for (int j = 0; j < 5; j++) {
            double[] f = FURROWS[j]; boolean outer = j == 0 || j == 4; int many = 14; if (fade < 1) { jag(j * 14, f[0], f[1], f[2], f[3], many, .16, k, j + 40); gash(.085, .95 * fade, shines, .9 * (1 - clamp(age / 5))); } if (shines) continue;
            double dr = f[2] - f[0], da = f[3] - f[1], l = Math.sqrt(dr * dr + da * da); dr /= l; da /= l; int pieces = outer ? 9 : 7;
            for (int i = 0; i < pieces; i++) {
                double q = (i + .6) / pieces, r = f[0] + dr * l * q, d = f[1] + da * l * q, s = (i + j) % 2 == 0 ? -1 : 1, nr = da * s, na = -dr * s, later = q * 1.9, corner = outer ? 1 - .45 * q : 1; int slot = j * 14 + (int) Math.round(q * 13), id = i * 13 + j * 101;
                for (int m = 0, both = some(2); m < both; m++) { int h = id + m * 7; double x = wx(r + .18 * (hash(h, 0) - .5), d + .18 * (hash(h, 1) - .5)), z = wz(r + .18 * (hash(h, 0) - .5), d + .18 * (hash(h, 1) - .5)), c = close(x, z), out_ = .25 + .6 * hash(h, 4), sr = nr * out_ + dr * .45, sa = na * out_ + da * .45;
                    spike(h, x, floor(slot, x, z), z, rx * sr + fx * sa, 1, rz * sr + fz * sa, c * corner * 1.2 * (.45 + Math.pow(hash(h, 2), 1.2)) * (1.2 - .45 * q), c * (.085 + .075 * hash(h, 3)), age - later, 8 + 3 * hash(h, 5)); }
                double x = wx(r + nr * .17, d + na * .17), z = wz(r + nr * .17, d + na * .17), up = clamp((age - later) / 1.5) * (1 - fade); from(slot, x, z); if (up > 0 && !(far && i % 2 == 1)) slab(id, x, floor(slot, x, z) + .03 + .05 * up - .05 * fade, z, rx * dr + fx * da, rz * dr + fz * da, (.17 + .08 * hash(id, 6)) * (1 - .9 * fade), .15 * (1 - .9 * fade), .06, -s * side * up * (.45 + .35 * hash(id, 8)));
                if (i % 2 == 0 && !far && loose(1) > 0) { double vr = nr * .06 + dr * .05, va = na * .06 + da * .05; pebble(id, wx(r, d), floor(slot, wx(r, d), wz(r, d)) + .05, wz(r, d), rx * vr + fx * va, rz * vr + fz * va, .34 + .2 * hash(id, 9), (.05 + .05 * hash(id, 10)) * close(wx(r, d), wz(r, d)), age - later, 16, floor(slot, wx(r, d), wz(r, d))); }
            }
        }
        if (!shines) for (int i = 0, all_ = loose(16); i < all_; i++) { double q = Math.toRadians(43 * (2 * hash(i, 13) - 1)), r = 1.4 + 3 * hash(i, 7), x = wx(Math.sin(q) * r, Math.cos(q) * r), z = wz(Math.sin(q) * r, Math.cos(q) * r); lump(i, x, floor(70 + i, x, z) + .10, z, .24 * close(x, z), age - r / 3, 15); }
    }

    /** What the chipped blade leaves on a body: three uneven tears side by side, or one, straight; splinters, and never blood. */
    private static void wounds(Art a, double t, int row, double tilt, double big, boolean clean) {
        for (var b : a.hits) {
            double age = t - b.t; if (!b.seen() || eyes(b.id) || age < 0 || age > 12) continue; double grown = big * Mth.clamp(b.tall / 1.9, .6, 2), vx = cam.x - b.x, vz = cam.z - b.z, v = Math.max(.1, Math.sqrt(vx * vx + vz * vz)); vx /= v; vz /= v; double off = Math.min(v * .6, b.wide * .5 + .10), cx = b.x + vx * off, cy = b.y + b.tall * .62, cz = b.z + vz * off, hx = vz, hz = -vx, c = Math.cos(tilt) * side, s = Math.sin(tilt), g = out(age / 1.1), f = clamp((age - 3) / 9), old = lit; if (row == STEEL_) lit = light(b.x, b.y, b.z);
            for (int k = clean ? 0 : -1; k <= (clean ? 0 : 1); k++) { double o = k * .17 * grown, l = grown * (k == 0 ? .72 : .5), w = grown * (clean ? .085 : k == 0 ? .066 : .040) * (1 - f); pen(); for (int j = 0; j < 9; j++) { double e = -1 + j / 4.0, along = .10 * k + e * l * g; world(cx + hx * (along * c - o * s * side), cy + along * s + o * c * side, cz + hz * (along * c - o * s * side)); } band(TEAR, TEAR_INK, row, w, .02, .5 * f, k * .3, 0); }
            for (int i = 0, all_ = some(16); i < all_; i++) { // splinters
                double turn = i % 2 == 0 ? -1 : 1, q = 2 * hash(i, 3) - 1, start = age - .2 * (i % 4), along = 1.5 * Math.signum(q) * Math.sqrt(Math.abs(q)), across_ = turn * .55, near_ = .5 * hash(i, 7), l = grown * (.35 + .8 * Math.pow(hash(i, 5), 1.6)); if (start < 0 || start > 7) continue; double go = out(start / 1.6), back = clamp((start - 1.4) / 5.6), from = .92 * Math.pow(back, 1.3);
                double dr = along * c - across_ * s * side, du = along * s + across_ * c * side, m = Math.max(.2, Math.sqrt(dr * dr + du * du + near_ * near_)), sx = cx + hx * q * .5 * grown * c, sy = cy + q * .5 * grown * s, sz = cz + hz * q * .5 * grown * c; pen(); for (int j = 0; j < 5; j++) { double e = (from + (1 - from) * j / 4) * l * go / m; world(sx + (hx * dr + vx * near_) * e, sy + du * e - .2 * l * Math.pow(e / Math.max(.1, l), 2), sz + (hz * dr + vz * near_) * e); }
                dye = row; double w = grown * (.010 + .026 * Math.pow(hash(i, 11), 2)) * (1 - back * .5); hair(w + .010, BLACK, back * .55, -.01); hair(w, WHITE_, back * .55, 0); }
            lit = old;
        }
    }

    // ---- 2. Spiritual Pressure ----
    /** The floor under it: cracks as far as the rule reaches, and what is loose floats. */
    private static void weighed(Art a, double t, boolean shines) {
        double fade = ph(t, 56, 66); if (fade >= 1) return; double k = out(ph(t, .3, 4.5));
        for (int i = 0; i < 13; i++) { double q = 6.283 * (i + .55 * hash(i, 3)) / 13, l = i % 3 == 0 ? 6 : 3.6 + 2 * hash(i, 7), s = Math.sin(q), c = Math.cos(q); jag(i * 12, .35 * s, .35 * c, l * s, l * c, 12, .30, k, i + 60); gash(.075, .95 * fade, shines, .85 * (1 - ph(t, 4, 30))); }
        if (shines) return;
        for (int p = 0, all_ = loose(46); p < all_ && !far; p++) { int i = pick(p, all_, 46); double q = 6.283 * hash(i, 5), r = .8 + 5.1 * Math.pow(hash(i, 11), .6), late = .4 + r * .55, g = out((t - late) / 9), fall = 1 - Math.pow(ph(t, 28 + 3 * hash(i, 1), 32 + 3 * hash(i, 1)), 2), x = wx(Math.sin(q) * r, Math.cos(q) * r), z = wz(Math.sin(q) * r, Math.cos(q) * r), h = floor(160 + i, x, z), size = (.035 + .06 * hash(i, 7)) * Math.min(1, (1 - fade) * 2); if (g <= 0 || Double.isNaN(h) || away(x, h + .5, z) < 1) continue;
            double up = ((.25 + 1.5 * Math.pow(hash(i, 2), 1.6)) * g - (still ? 0 : .10 * Math.sin(t * .4 + i) * g)) * fall, spin = still ? i : i + t * .06 * g; at(x, h + up + size * .6, z); aim(Math.cos(spin) * Math.cos(i), Math.sin(spin), Math.cos(spin) * Math.sin(i), size, size * .8, i); put(ROCK, STEEL, KidoMaterial.STONE, torn(0), 0, 0, 0, lit, 0); put(ROCK, INK, KidoMaterial.STONE, torn(0), 0, .008, 0, lit, 0); }
        for (int i = 0, all_ = loose(18); i < all_; i++) { double q = 6.283 * (i + hash(i, 1)) / 18, r = .9 + 4.6 * clamp((t - .3 * hash(i, 2)) / 7) * (.75 + .25 * hash(i, 3)), x = wx(Math.sin(q) * r, Math.cos(q) * r), z = wz(Math.sin(q) * r, Math.cos(q) * r); lump(i + 40, x, oy + .10, z, .28 * close(x, z), t - .4 - .8 * hash(i, 5), 11); }
    }
    /** Where the face stands: its foot, the way it looks, half its width and its height. */
    private record Face(double x, double y, double z, double nx, double nz, double half, double tall, double scale, double seed, double grown, double leaves, double t) { }
    private static final List<Face> FACES = new ArrayList<>();
    /** For who uses it, over the heads of who he looks at (ch. 310): ten blocks ahead, or right before the wall, smaller, so that it fills the same of the view. For everybody else, behind him (113), turned a little to who looks: of its edge nothing would be seen. */
    private static Face face(Art a, double t) {
        double grown = out(ph(t, 1, 6)), leaves = ph(t, 26, 36); if (grown <= 0 || leaves >= 1) return null;
        if (own) {
            stand(a.x, a.y, a.z, a.yaw); double eye = 1.62, far_ = 10.6, best = far_; var from = new Vec3(ox, oy + eye, oz);
            for (double[] to : new double[][]{{0, 2.6}, {0, 7.6}, {-2.6, 5}, {2.6, 5}}) { var end = new Vec3(wx(to[0], far_), oy + to[1], wz(to[0], far_)); var hit = mc.level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); if (hit.getType() != HitResult.Type.MISS) best = Math.min(best, hit.getLocation().distanceTo(from) / end.distanceTo(from) * far_ - .5); }
            double k = Math.max(.12, best / far_); return new Face(wx(0, far_ * k), oy + eye + (2.2 - eye) * k, wz(0, far_ * k), -fx, -fz, 3.3 * k, 6 * k, k, a.seed, grown, leaves, t);
        }
        stand(a.from.x, a.from.y, a.from.z, a.yaw); var from = new Vec3(ox, oy + 1.8, oz); var hit = mc.level.clip(new ClipContext(from, new Vec3(wx(0, -2.4), oy + 1.8, wz(0, -2.4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); double back = hit.getType() == HitResult.Type.MISS ? 1.9 : Math.max(.3, hit.getLocation().distanceTo(from) - .5);
        double x = wx(0, -back), z = wz(0, -back), want = Math.atan2(cam.z - z, cam.x - x), is = Math.atan2(fz, fx), turn = Mth.wrapDegrees((float) Math.toDegrees(want - is)), by = Math.toRadians(Mth.clamp(turn, -45, 45)) ; return new Face(x, oy + .75, z, Math.cos(is + by), Math.sin(is + by), 2.6, 5.5, 1, a.seed, grown, leaves, t);
    }
    private static void pressure(Art a, double t, boolean all) {
        double k = out(t / 4), e = ph(t, 26, 36), big = 1 - .55 * ph(t, 8, 26); stand(a.x, a.y, a.z, own ? a.look : a.yaw);
        // off his body, low and wide: it opens outwards, and does not climb as when the eyepatch is off
        if (all) for (int c = 0, all_ = fires(26); c < all_; c++) { int i = pick(c, all_, 26); double q = 6.283 * (i + .5 * hash(i, 1)) / 26, r = .40 + .55 * hash(i, 3), s = Math.sin(q), co = Math.cos(q); if (own && co > .10) continue; tongue(i, wx(s * r, co * r), oy + .02, wz(s * r, co * r), (1 + 1.5 * hash(i, 5)) * k * big * (1 - e), .11 + .10 * hash(i, 7), t, (rx * s + fx * co) * .55, (rz * s + fz * co) * .55, .16, .05, far || i % 2 == 1); }
        if (own) for (int c = 0, all_ = fires(12); c < all_; c++) { int i = c; double s = i % 2 == 0 ? -1 : 1, x = s * (.62 + .10 * (i / 2) + .05 * hash(i, 1)), y = .85 + .16 * (i / 2), lean = s * .55; tongue(i + 30, wx(x, y), oy + .92 + .02 * (i / 2), wz(x, y), (.30 + .32 * hash(i, 3)) * .84 * k * big * (1 - e), .042 + .022 * hash(i, 5), t, rx * lean + fx * .25, rz * lean + fz * .25, .20, .05, false); }
        var face = face(a, t); if (face != null) { FACES.add(face); crown(face, t); }
        int held = 0; for (var b : a.hits) if (b.seen() && !eyes(b.id) && held++ < 12) weight(b, t - b.t, a.hits.size());
        double power = k * (1 - e) * VisualComfort.flash(); OwnLight.lamp(a.x, a.y + 1.2, a.z, 1, .86F, .28F, 8, .55 * power);
    }
    /** The top of the head and the cheeks come off as fire, and more of it stands around the jaw. */
    private static void crown(Face f, double t) {
        double ex = f.nz, ez = -f.nx, e = f.leaves, w = f.half, k = f.grown; boolean simple = true;
        for (int c = 0, all_ = fires(24); c < all_; c++) { int i = pick(c, all_, 24); double q = -2 + 4 * (i + .5) / 24, x = Math.sin(q * .78) * .90, z = Math.abs(q) < 1.9 ? .62 + .36 * Math.cos(q * .78) : .40, d = .55 * w * (Math.sqrt(Math.max(0, 1 - x * x * .6724)) - .55), h = f.tall * (.16 + .20 * hash(i, 3)) * clamp((k * 1.35 - z) * 2.6) * (1 - e); tongue(i + 90, f.x + ex * x * w + f.nx * d, f.y + z * f.tall - .10 * f.tall, f.z + ez * x * w + f.nz * d, h, .068 * w * (.7 + .6 * hash(i, 5)), t, ex * x * .25, ez * x * .25, .18, .04, simple); }
        for (int c = 0, all_ = fires(22); c < all_; c++) { int i = pick(c, all_, 22); double u = (i + .5 * hash(i, 1)) / 22 * 2 - 1, wide = (own ? 1.45 : 1) * f.scale, low = own ? .30 + .70 * smooth((Math.abs(u) - .20) / .5) : 1, h = (2.2 + 3.4 * hash(i, 3) * (1 - .5 * Math.abs(u))) * wide * k * (1 - e) * low, x = u * 3 * wide, back = own ? -.3 * f.scale : -.4 - .5 * Math.abs(u); // for himself it leaves the middle free, where he aims
            tongue(i + 400, f.x + ex * x + f.nx * back, oy, f.z + ez * x + f.nz * back, h, (.22 + .17 * hash(i, 5)) * wide, t * .7, ex * u * .2, ez * u * .2, .12, .16, simple); }
    }
    /** The air falls on the body: strokes that come down and end at the floor. That is the slowness, for as long as it lasts. */
    private static void weight(Body b, double age, int many) {
        double k = ph(age, .5, 3) * (1 - ph(age, 54, 60)), first_ = Math.exp(-Math.max(0, age - 3) / 6); if (k <= 0) return; double high = Math.max(2.2, b.tall * 1.9), r0 = Math.max(.55, b.wide * .9); dye = GOLD;
        for (int i = 0, all_ = (int) Math.ceil(fires(20) * Math.min(1, 5.0 / many)); i < all_; i++) {
            int s = i + b.id % 50 * 3; double q = 6.283 * hash(s, 7), r = r0 * (.55 + .7 * hash(s, 3)), per = 7 + 5 * hash(s, 1), u = still ? hash(s, 5) * .7 : ((age + per * hash(s, 5)) % per) / per, top = high * (1 - u) + .2, l = (.7 + 1.1 * hash(s, 11)) * (.5 + .5 * first_), end = Math.max(.02, top - l), x = b.x + Math.cos(q) * r, z = b.z + Math.sin(q) * r; if (top - end < .05) continue;
            pen(); for (int j = 0; j < 4; j++) world(x, b.y + lerp(top, end, j / 3.0), z); double w = (.013 + .030 * Math.pow(hash(s, 13), 2)) * (.7 + .8 * first_) * k; hair(w, i % 5 < 2 ? BLACK : i % 5 < 4 ? PAPER : WHITE_, .12 + .5 * (1 - first_) * (1 - k), 0);
        }
    }

    // ---- 3. The eyepatch ----
    private static final double COLUMN = 4.6;
    /** Shards and stones that the first burst lifts. */
    private static void burst(Art a, double t) {
        double age = t - COLUMN; if (age < 0) return; stand(a.from.x, a.from.y, a.from.z, a.yaw); double fade = ph(t, 40, 50);
        if (fade < 1) for (int i = 0; i < 12; i++) { double q = 6.283 * i / 12 + hash(i, 1), l = 1.3 + 1.4 * hash(i, 3), s = Math.sin(q), c = Math.cos(q); jag(i * 7, .3 * s, .3 * c, l * s, l * c, 7, .2, out(age / 3), i + 90); gash(.05, .95 * fade, false, 0); }
        for (int c = 0, all_ = loose(26); c < all_ && !far; c++) { int i = pick(c, all_, 26); double q = 6.283 * hash(i, 5), r = (.7 + 1.9 * hash(i, 11)) * .6, s = Math.sin(q), co = Math.cos(q), x = wx(s * r, co * r), z = wz(s * r, co * r); pebble(i, x, floor(90 + i, x, z) + .05, z, (rx * s + fx * co) * .07, (rz * s + fz * co) * .07, .55 + .35 * hash(i, 1), (.035 + .05 * hash(i, 7)) * close(x, z), age, 20, floor(90 + i, x, z)); }
        for (int c = 0, all_ = some(14); c < all_; c++) { int i = c * 2 + 1; double q = 6.283 * hash(i, 5), r = .7 + 1.9 * hash(i, 11), s = Math.sin(q), co = Math.cos(q), x = wx(s * r, co * r), z = wz(s * r, co * r), k = close(x, z); spike(i, x, floor(120 + c, x, z), z, (rx * s + fx * co) * .7, 1, (rz * s + fz * co) * .7, k * (.4 + .6 * hash(i, 3)), k * .07, age - .3, 9); }
    }
    /** A narrow beam with threads around it (ch. 113), out of a crown of fire on the floor. From inside it only climbs on both sides of the view. */
    private static void column(Art a, double t, boolean all) {
        stand(a.x, a.y, a.z, own ? a.look : a.yaw); double k = out(ph(t, COLUMN, COLUMN + 1.6)), e = ph(t, 13, 20);
        if (!own && t > 2.6 && t < 9) { double l = ph(t, 2.6, 4.6) * (1 - ph(t, 6, 9)); stand(a.x, a.y, a.z, a.look); for (int i = 0; i < 2; i++) { double right = .12 * side; tongue(i + 260, wx(right + .03 * i, .25), oy + 1.60 + .02 * i, wz(right + .03 * i, .25), (.22 + .16 * i) * l * (t > 4.4 ? 1.7 : 1), .030 * l + .008, t, (rx * side * .45 - fx * .55), (rz * side * .45 - fz * .55), .25, 0, true); } stand(a.x, a.y, a.z, a.yaw); } // before the strap gives, the eye already lets some through
        if (k <= 0 || e >= 1) return;
        if (all) { double fade = ph(t, 14, 40); stand(a.from.x, a.from.y, a.from.z, a.yaw); for (int i = 0; i < 12 && fade < 1; i++) { double q = 6.283 * i / 12 + hash(i, 1), l = 1.3 + 1.4 * hash(i, 3), s = Math.sin(q), c = Math.cos(q); jag(i * 7, .3 * s, .3 * c, l * s, l * c, 7, .2, out((t - COLUMN) / 3), i + 90); gash(.05, 0, true, .8 * (1 - fade)); } stand(a.x, a.y, a.z, own ? a.look : a.yaw); }
        if (kept.above == Floor.UNKNOWN) { var from = new Vec3(a.x, a.y + 1, a.z); var hit = mc.level.clip(new ClipContext(from, from.add(0, 14, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); kept.above = hit.getType() == HitResult.Type.MISS ? 15 : hit.getLocation().y - a.y; }
        double high = Math.min(15 * k, kept.above), left = (1 - e);
        if (!own) {
            double wx_ = a.x - cam.x, wz_ = a.z - cam.z, wl = Math.max(1, Math.sqrt(wx_ * wx_ + wz_ * wz_)), bx = a.x + wx_ / wl * .55, bz = a.z + wz_ / wl * .55; // right behind him, for whoever looks: his face is seen
            pen(); int many = 20; for (int i = 0; i < many; i++) world(bx, a.y + high * i / (many - 1.0), bz); double torn = .10 + .85 * e; band(BEAM, BEAM_INK, GOLD, .54 * (1 - .62 * e), .30, torn, still ? 0 : -t * .22, calm ? -.20 : 0);
            strand = STRAND; for (int j = 0; j < 4; j++) { double up = Math.min(high, 7.5 + 2 * hash(j, 3)), turns = 7.5 + 2 * hash(j, 1); pen(); for (int i = 0; i < 40; i++) { double s = i / 39.0, q = s * turns + j * 1.7 - (still ? 0 : t * .42), r = (.66 + .34 * Math.pow(Math.sin(s * 9 + j * 2), 2)) * (1 - .3 * s); world(a.x + Math.cos(q) * r, a.y + s * up + .1, a.z + Math.sin(q) * r); } thread(.034 * left, j % 2 == 0, .06 + .6 * e); } strand = HAIR;
            if (all) for (int c = 0, all_ = fires(30); c < all_; c++) { int i = pick(c, all_, 30); double q = 6.283 * (i + .5 * hash(i, 1)) / 30, r = .5 + .75 * hash(i, 3), s = Math.sin(q), co = Math.cos(q); tongue(i + 120, wx(s * r, co * r), oy, wz(s * r, co * r), (.7 + 1.5 * hash(i, 5)) * k * left, .11 + .11 * hash(i, 7), t, (rx * s + fx * co) * .45, (rz * s + fz * co) * .45, .16, .04, far || i % 2 == 1); }
        } else {
            for (int c = 0, all_ = fires(34); c < all_; c++) { int i = pick(c, all_, 34); double s = i % 2 == 0 ? -1 : 1, x = s * (.62 + .85 * hash(i, 3)), y = .75 + .7 * hash(i, 5), per = 5 + 3 * hash(i, 1), u = still ? hash(i, 7) : ((t + per * hash(i, 7)) % per) / per, from = .7 + 2 * u, l = .5 + .7 * hash(i, 11); pen(); for (int j = 0; j < 6; j++) { double q = j / 5.0; to(x + .03 * Math.sin(q * 3 + t + i), y, from + q * l); } thread((.006 + .017 * hash(i, 13)) * left * k, i % 3 == 0, .08); }
            for (int c = 0, all_ = fires(14); c < all_; c++) { double s = c % 2 == 0 ? -1 : 1, x = s * (.56 + .11 * (c / 2)), y = .85 + .1 * (c / 2); tongue(c + 150, wx(x, y), oy + .90, wz(x, y), (.34 + .34 * hash(c, 3)) * 1.2 * k * left, .046 + .024 * hash(c, 5), t, rx * s * .25 + fx * .1, rz * s * .25 + fz * .1, .14, .04, false); }
        }
        OwnLight.lamp(a.x, a.y + 1.6, a.z, 1, .86F, .28F, 10, .8 * k * left * VisualComfort.flash());
    }
    /** What stays while the eyepatch is off: the outline of his body and the edge of the sword burn, the lower the less reiatsu is left; once a second a shred comes off, which is the price. From inside, only the blade and the fist. */
    static void aura(AbstractClientPlayer p, double level, double now) {
        if (level <= .01) return; double x = Mth.lerp(partial, p.xo, p.getX()), y = Mth.lerp(partial, p.yo, p.getY()), z = Mth.lerp(partial, p.zo, p.getZ()), away = away(x, y + 1, z); if (away > NOTHING) return;
        own = eyes(p.getId()); far = away > MIDDLE; side = p.getMainArm() == HumanoidArm.LEFT ? -1 : 1; gone = 0; near = 0; lit = 1; dye = GOLD; double t = still ? 40 : now % 7200, flick = level > .25 || still ? 1 : .55 + .45 * (Math.sin(t * 2.3) > -.2 ? 1 : 0), lv = (.12 + .88 * level) * flick * (1 + .10 * Math.sin(t * .31));
        if (!own && !p.isSwimming() && !p.isFallFlying()) {
            double vx = x - cam.x, vz = z - cam.z, v = Math.max(.1, Math.sqrt(vx * vx + vz * vz)), ex, ez; vx /= v; vz /= v; ex = -vz; ez = vx; double low = p.isCrouching() ? .8 : 1;
            for (int c = 0, all_ = away > FAR ? 6 : (int) Math.ceil(fires(20) * (.45 + .55 * level)); c < all_; c++) { int i = pick(c, all_, 20), row = i % 5; double s = i / 5 % 2 == 0 ? -1 : 1, high = new double[]{0, .55, 1.05, 1.50, 1.62}[row] * low, o = s * new double[]{.52, .50, .54, .30, .16}[row] * (.62 + .5 * hash(i, 3)), back = .34 + .1 * hash(i, 1), h = (.62 + .50 * hash(i, 7)) * lv * (row > 2 ? 1.25 : 1); tongue(i + 7, x + ex * o + vx * back, y + high, z + ez * o + vz * back, h, new double[]{.13, .12, .12, .12, .11}[row] * (.7 + .5 * hash(i, 5)), t, ex * s * .16, ez * s * .16, .13, .03, true); }
            if (level > .4 && away < FAR) for (int i = 0, all_ = fires(7); i < all_; i++) { double o = -.50 + i / 6.0 + .16 * (hash(i, 5) - .5), back = -.18 - .24 * hash(i, 7); tongue(i + 77, x + ex * o + vx * back, y, z + ez * o + vz * back, (.10 + .52 * Math.pow(hash(i, 2), 1.6)) * lv, .045 + .045 * hash(i, 11), t, 0, 0, .15, .03, true); }
        }
        if (away < FAR && BladeTrail.point(p.getId(), BLADE)) {
            double gx = BLADE[3], gy = BLADE[4], gz = BLADE[5], dx = BLADE[0] - gx, dy = BLADE[1] - gy, dz = BLADE[2] - gz, l = Math.max(.05, Math.sqrt(dx * dx + dy * dy + dz * dz)), small = own ? .62 : 1;
            for (int c = 0, all_ = fires(own ? 10 : 9); c < all_; c++) { double q = (c + .3 + .4 * hash(c, 1)) / all_; tongue(c + 50, gx + dx * q, gy + dy * q - .03, gz + dz * q, (.26 + .28 * hash(c, 3)) * lv * (own ? .60 : 1) * (1 - .3 * q), (.050 + .026 * hash(c, 7)) * small, t, dx / l * .25, dz / l * .25, .16, .03, true); }
            pen(); for (int i = 0; i < 9; i++) { double q = .02 + 1.01 * i / 8; world(gx + dx * q, gy + dy * q, gz + dz * q); } double w = (own ? .012 : .019) * (.45 + .55 * lv); dye = GOLD; hair(w * 2 + .004, PAPER, .05, .008); hair(w, calm ? PAPER : WHITE_, 0, .016);
            if (own) for (int i = 0; i < 4; i++) { double back = .08 + .07 * i; tongue(i + 90, gx - dx / l * back, gy - dy / l * back, gz - dz / l * back, (.13 + .11 * hash(i, 3)) * lv, .026, t, .15 * ex(dx, l), .15 * ex(dz, l), .16, .03, true); }
            double shred = t % 20 / 9; int which = (int) (t / 20); if (shred < 1 && !still) { double q = .55 + .4 * hash(which, 3), up = .10 + (own ? .55 : 1.1) * shred; tongue(which % 90 + 200, gx + dx * q + .12 * Math.sin(shred * 5 + which), gy + dy * q + up, gz + dz * q, (own ? .22 : .42) * (1 - shred * .6), (own ? .030 : .066) * (1 - shred * .7), t, .1, .1, .3, shred * shred, true); }
        }
        if (!own || level > .6) OwnLight.lamp(x, y + 1.1, z, 1, .86F, .28F, 5, .22 * lv * VisualComfort.flash());
    }
    private static final double[] BLADE = new double[6]; private static double ex(double d, double l) { return d / l; }

    // ---- 4. Kendo ----
    /** One straight line from the sky to the floor. It passes, and what was one is two. */
    private static void line(Art a, double t, int row) {
        double k = ph(t, 11.1, 12.3), leaves = ph(t, 14, 20); if (k <= 0 || leaves >= 1) return; double power = a.size, r = 3.35 * (.72 + .28 * power), head = 125 - 158 * k, tail = Math.min(125, head + 118 * Math.min(1, k * 1.6) * (1 - .35 * leaves)), opened = out(ph(t, 12.4, 16)); if (tail - head < 6) return; int many = far ? 14 : 26;
        near = 0; for (int s = 1; s >= (opened > 0 ? -1 : 1); s -= 2) { pen(); for (int i = 0; i < many; i++) { double u = i / (many - 1.0), q = Math.toRadians(lerp(head, tail, u)), x = opened > 0 ? s * (.02 + .62 * opened) * (1 - .5 * u) : 0; to(x, .35 + Math.cos(q) * r, Math.max(.03, 1.25 + Math.sin(q) * r)); } band(far ? RIM_FAR : RIM, far ? RIM_FAR_INK : RIM_INK, row, (opened <= 0 ? .21 : .11 * (1 - opened * .6)) * (.75 + .25 * power) * (own ? .8 : 1), .03, .75 * leaves, 3, row == GOLD && calm ? -.2 : 0); }
        dye = row; strand = STRAND; for (int c = 0, all_ = some(20); c < all_; c++) { int i = pick(c, all_, 20); double s = i % 2 == 0 ? -1 : 1, rr = r * (.62 + .44 * hash(i, 3)), x = s * (.03 + .30 * hash(i, 5)) * (1 + 2.4 * opened), from = .25 * hash(i, 7), to = 1 - .5 * hash(i, 11); pen(); for (int j = 0; j < 18; j++) { double q = Math.toRadians(lerp(head, tail, lerp(from, to, j / 17.0))); to(x, .35 + Math.cos(q) * rr, Math.max(.03, 1.25 + Math.sin(q) * rr)); } hair((.006 + .016 * hash(i, 13)) * (1 - leaves * .6), i % 3 == 0 ? BLACK : WHITE_, .1 + .7 * leaves, 0); } strand = HAIR;
    }
    /** And so is the floor: a gap ahead, and two rows of slabs that lean away from it, as long as the breath that went into it. */
    private static void split(Art a, double t, boolean shines) {
        double age = t - a.lands(); if (age < 0) return; settle(t, a.lands()); double power = a.size, l = 1.2 + 3.5 * power, g = out(age / 2), fade = ph(t, 58, 70), from = .75, strong = .6 + .4 * power;
        if (fade < 1) { jag(0, 0, from, 0, from + l, 18, .06, g, 4); gash(.20 * strong, .95 * fade, shines, .9 * (1 - clamp(age / 9))); } if (shines) return;
        for (int i = 0; i < 11 && fade < 1; i++) for (int s = -1; s < 2; s += 2) { double q = (i + .5) / 11, late = age - q * 1.6; if (q * l > l * g + .1 || late < 0) continue; int id = i * 2 + (s > 0 ? 1 : 0); double up = out(late / 2) * (1 - fade), some = .5 + .5 * hash(id, 3), w = .26 * (1 - .35 * q) * (.7 + .3 * power), x = s * (.20 + w * .8), y = from + .03 + q * l, px = wx(x, y), pz = wz(x, y), turn = .10 * (hash(id, 7) - .5); from(20 + id, px, pz); slab(id, px, floor(20 + id, px, pz) + .02 + .12 * up * some - .06 * fade, pz, fx + rx * turn, fz + rz * turn, l / 24 * (1 - .9 * fade), w * (1 - .9 * fade), .07, -s * side * up * (.34 + .30 * some)); }
        for (int c = 0, all_ = some(44); c < all_; c++) { int i = pick(c, all_, 44); double q = hash(i, 3), s = (i + i / 2) % 2 == 0 ? -1 : 1, late = age - q * 1.8, x = s * (.12 + .2 * hash(i, 1)), y = from + .05 + q * l, px = wx(x, y), pz = wz(x, y), k = close(px, pz), h = floor(44 + i, px, pz), sr = s * (.45 + .7 * hash(i, 11)); spike(i, px, h, pz, rx * sr + fx * .15, 1, rz * sr + fz * .15, k * 1.15 * (.55 + 1.05 * Math.pow(hash(i, 5), 1.3)) * strong * (1.1 - .4 * q), k * (.085 + .07 * hash(i, 7)), late, 9 + 3 * hash(i, 9)); from(44 + i, px, pz); if (i % 2 == 0 && !far && loose(1) > 0) { double vr = s * (.05 + .10 * hash(i, 2)); pebble(i, px, h + .05, pz, rx * vr + fx * .02, rz * vr + fz * .02, .34 + .25 * hash(i, 4), (.05 + .05 * hash(i, 6)) * k, late, 18, h); } }
        for (int i = 0, all_ = loose(16); i < all_; i++) { double q = hash(i, 7), s = i % 2 == 0 ? -1 : 1, x = s * (.5 + .8 * hash(i, 1) + .05 * age), y = from + .15 + q * l, px = wx(x, y), pz = wz(x, y); lump(i + 60, px, floor(90 + i, px, pz) + .12, pz, .22 * close(px, pz), age - q * 2, 18); }
    }
    /** All his wind went into it: two breaths, seen. */
    private static void breath(Art a, double t) {
        if (t < 20.5 || t > 38 || far || bits < 2 || !a.there) return; stand(a.x, a.y, a.z, a.look); int old = ground; ground = 0xFFFFFF;
        for (double b : new double[]{20.5, 26.5}) for (int i = 0; i < 4; i++) { double age = t - b - i * .5; if (age < 0 || age >= 9) continue; double f = age / 9, x = .05 * (hash(i, 1) - .5) * (1 + 4 * f), y = .62 + .10 + .5 * f, px = wx(x, y), pz = wz(x, y), up = 1.32 + .05 - .10 * f + .10 * f * f; if (own) continue; PaperDust.add(i, px, oy + up, pz, .05 + .13 * f, (hash(i, 3) - .5), .25 + .75 * f, ground); }
        ground = old;
    }

    // ---- the face ----
    private static final ResourceLocation SKULL = Reference.id("textures/kido/nozarashi_skull.png"); private static final int GRID = 12, FRAMES = 12, ACROSS = 4, DOWN = 3; private static final double[][] RELIEF = new double[GRID + 1][GRID + 1];
    static { // a mask in relief: round from side to side, hollow at the eyes, with a brow
        for (int j = 0; j <= GRID; j++) for (int i = 0; i <= GRID; i++) { double u = -1.12 + 2.24 * i / GRID, v = -.04 + 1.16 * j / GRID, a = Math.abs(u), eye = Math.exp(-Math.pow((a - .375) / .26, 2) - Math.pow((v - .51) / .11, 2)), nose = Math.exp(-Math.pow(a / .14, 2) - Math.pow((v - .38) / .07, 2)); RELIEF[j][i] = .55 * (Math.sqrt(Math.max(0, 1 - u * u * .6724)) - .5) - .13 * eye - .05 * nose + .05 * Math.exp(-Math.pow((v - .64) / .05, 2)); }
    }
    /** After the rest of what shines: one picture on a grid, with strokes that run up. What each dot of it holds says when it goes, as in the dust. */
    static int skulls() {
        if (FACES.isEmpty()) return 0; for (var f : FACES) skull(f, 1); float glow = .30F * VisualComfort.flash(); if (glow > 0) OwnLight.shine(() -> { for (var f : FACES) skull(f, glow * (float) Math.pow(1 - f.leaves, 2)); }); int faces = FACES.size() * GRID * GRID; FACES.clear(); return faces;
    }
    private static final float[][] AT = new float[(GRID + 1) * (GRID + 1)][4];
    private static void skull(Face f, float light) {
        var buffers = mc.renderBuffers().bufferSource(); var type = KidoMaterial.picture(SKULL); if (type == null) return; var out = buffers.getBuffer(type); double ex = f.nz, ez = -f.nx, t = still ? 0 : f.t; int frame = (int) Math.floorMod((long) Math.floor(t / 2), FRAMES);
        for (int j = 0; j <= GRID; j++) for (int i = 0; i <= GRID; i++) { double u = -1.12 + 2.24 * i / GRID, v = -.04 + 1.16 * j / GRID, wave = .012 * Math.sin(v * 13 - t * .5) + .05 * f.leaves * Math.sin(v * 9 - t * .6), x = (u + wave) * f.half, d = RELIEF[j][i] * f.half, gone = Math.max(1 - (f.grown * 1.35 - v) * 5, f.leaves <= 0 ? 0 : .22 + .86 * f.leaves); float[] q = AT[j * (GRID + 1) + i]; q[0] = (float) (f.x + ex * x + f.nx * d - cam.x); q[1] = (float) (f.y + v * f.tall - cam.y); q[2] = (float) (f.z + ez * x + f.nz * d - cam.z); q[3] = (float) Math.max(.1, Math.min(1, gone)); }
        for (int j = 0; j < GRID; j++) for (int i = 0; i < GRID; i++) for (int k = 0; k < 4; k++) { int a = i + (k == 1 || k == 2 ? 1 : 0), b = j + (k > 1 ? 1 : 0); float[] q = AT[b * (GRID + 1) + a]; out.vertex(q[0], q[1], q[2]).color(light, light * (light < 1 ? .88F : 1), light * (light < 1 ? .22F : 1), q[3]).uv((frame % ACROSS + a / (float) GRID) / ACROSS, (frame / ACROSS + 1 - b / (float) GRID) / DOWN).endVertex(); }
        buffers.endBatch(type);
    }
}
