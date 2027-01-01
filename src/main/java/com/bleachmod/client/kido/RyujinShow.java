package com.bleachmod.client.kido;

import com.bleachmod.client.kido.RyujinArts.*;
import com.bleachmod.common.network.s2c.RyujinArtS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import org.joml.Vector3f;
import java.util.Arrays;
import static com.bleachmod.client.kido.Ink.*;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.client.kido.SealedShow.*;
import static com.bleachmod.client.kido.SteelArts.out;

/**
 * How the four of the sealed Ryujin Jakka look, tick by tick: a dry brush on paper, and stone. No fire, no heat and no light of its own: that is the Shikai.
 * Nadegiri follows ch. 338 and ep. 226 (the body opens upright, after the cut is over); the rebuff ch. 155 and ep. 55 (bare pencil lines after one arm, earth at his feet); Ikkotsu and Sokotsu ch. 394 and 395 and ep. 294.
 * Places are written as (right, ahead, up) of who strikes. Whatever comes close to the eyes gets thin there: its width times the distance over the room of {@link Ink#begin}.
 */
final class RyujinShow {
    private static final KidoMesh RIFT = KidoMesh.of("ry_rift"), BURST = KidoMesh.of("ry_burst"), BURST_FAR = KidoMesh.of("ry_burst_far");
    private static final KidoMesh[] CHIP = KidoMesh.of("ry_chip", 3);
    private static final double MIDDLE = 22, FAR = 44, NOTHING = 64;
    private RyujinShow() { }

    /** What one art finds in the world once and keeps, besides the floor: when the thrown one passed, where it landed, and the cracks. */
    private static final class Kept extends Ink.Floor { final double[] passed = new double[20], landed = {Double.NaN, 0, 0}; double[][][] cracks; double behind = UNKNOWN; Kept(Vec3 at) { super(at); Arrays.fill(passed, Double.NaN); } }
    private static Kept kept;
    static void begin(Minecraft game, float at) { Ink.begin(game, at, 2.4); }
    private static boolean eyes(int entity) { return Ink.eyes(entity, RyujinArts.through); }

    static void draw(Art a, double t) {
        if (t < 0) return; side = mc.level.getEntity(a.owner) instanceof LivingEntity who && who.getMainArm() == HumanoidArm.LEFT ? -1 : 1; gone = a.gone(t); own = eyes(a.owner); double away = away(a.x, a.y + 1, a.z); if (away > NOTHING || gone >= 1) return; far = away > MIDDLE; boolean all = away < FAR;
        if (!(a.kept instanceof Kept)) a.kept = new Kept(a.from); found = kept = (Kept) a.kept; ground = kept.color; stand(a.from.x, a.from.y, a.from.z, a.yaw); lit = light(wx(0, 1.5), oy, wz(0, 1.5)); for (var b : a.hits) if (eyes(b.id)) near = 1;
        switch (a.task) { case RyujinArtS2C.CUT -> cut(a, t, all); case RyujinArtS2C.REBUFF -> rebuff(a, t, all); case RyujinArtS2C.FIST -> fist(a, t, all); default -> fists(a, t, all); }
        near = 0; open = false;
    }

    /** What a fist leaves in the air: spikes around the way of the blow, that go from the inside out. */
    private static void burst(double x, double y, double z, double dx, double dz, double size, double age, double life, double turn) {
        if (age < 0 || age >= life) return; double g = size * out((age + .25) / 1.4), f = Math.pow(ph(age, 1.2, life), 1.3), c = Math.cos(turn), s = Math.sin(turn), ax = -dz, az = dx; at(x, y, z); axes(ax * c * g, s * g, az * c * g, -ax * s * g, c * g, -az * s * g, dx * g, 0, dz * g); var m = far ? BURST_FAR : BURST; double torn = torn(f * 1.01); put(m, STEEL, BRUSH, torn, 0, 0, 0, pale(), 0); put(m, INK, BRUSH, torn, 0, (.012 + away(x, y, z) * .0009) * Math.min(1, size * 2.4), 0, lit, 0);
    }

    // ---- 1. Nadegiri ----
    private static void cut(Art a, double t, boolean all) {
        double reach = Math.min(6, free(0) - .1);
        // The stroke of the blade, upright; the one who walks takes it with him, and the cut stays where it was made.
        if (t > 4.8 && t < 10.5) {
            if (a.there) stand(a.x, a.y, a.z, a.yaw); double k = Math.pow(ph(t, 4.7, 6.3), 2.6), f = ph(t, 7, 10.5), a0 = 118 - 26 * f, a1 = 118 - 150 * k; int many = far ? 9 : 20;
            if (a0 - a1 > 17) {
                pen(); for (int i = 0; i < many; i++) { double q = Math.toRadians(lerp(a0, a1, i / (many - 1.0))); to(.24, .12 + Math.cos(q) * 2.05, Math.max(.03, 1.32 + Math.sin(q) * 2.05)); } edge((own ? .036 : .055) * (1 - f * .8), .55 * f, wx(.24, .12), oy + 1.32, wz(.24, .12), rx, 0, rz);
                for (int i = 0, all_ = some(11); i < all_; i++) { dry(i, all_, 11, 3, .45, .40); double r = 1.62 + .40 * across; pen(); for (int j = 0; j < 12; j++) { double q = Math.toRadians(lerp(a0, a1, lerp(first, last, j / 11.0))); to(.24, .12 + Math.cos(q) * r, Math.max(.03, 1.32 + Math.sin(q) * r)); } hair((own ? .22 : .40) * dryWide * (1 - .5 * f), dryLook, .12 + .85 * f, 0); }
            }
            stand(a.from.x, a.from.y, a.from.z, a.yaw);
        }
        double k = ph(t, 5.8, 6.8), f = ph(t, 10, 20), end = Math.min(reach, 1.5 + 4.5 * k);
        if (all && k > 0 && f < 1 && end > 1.8) { // it goes on in the floor, to the end of the reach
            int many = 22; for (int pass = 0; pass < 2; pass++) { pen(); for (int i = 0; i < many; i++) { double y = lerp(1.5, end, i / (many - 1.0)), x = .05 + .045 * Math.sin(y * 5.1) * Math.sin(y * 2.3); double h = floor((int) ((y - 1.5) * 4), wx(x, y), wz(x, y)); if (Double.isNaN(h)) break; world(wx(x, y), h, wz(x, y)); } laid(HAIR, (pass == 0 ? .090 : .050) * (1 - .8 * f), pass == 0 ? WHITE_ : BLACK, pass == 0 ? .10 + .85 * f : .90 * f, 0, 1, 0, pass == 0 ? .012 : .020); }
            for (int i = 0, all_ = far ? 0 : some(14); i < all_; i++) { double q = 1.7 + 4 * hash(i, 5), s = i % 2 == 0 ? -1 : 1, l = (.2 + .5 * hash(i, 3)) * clamp((end - q) * 2); if (l < .06) continue; double h = floor((int) ((q - 1.5) * 4), wx(.05, q), wz(.05, q)); if (Double.isNaN(h)) continue; pen(); for (int j = 0; j < 5; j++) { double e = j / 4.0, r = .05 + s * l * e, y = q + l * .5 * e + .05 * Math.sin(e * 9 + i); world(wx(r, y), h, wz(r, y)); } laid(HAIR_FAR, .016 * (1 - f), BLACK, .9 * f, 0, 1, 0, .018); }
        }
        double kk = ph(t, 5.8, 6.9), most = reach, ex = cam.x - wx(0, 3), ez = cam.z - wz(0, 3), beside = Math.abs(ex * rx + ez * rz) / Math.max(.5, Math.sqrt(ex * ex + ez * ez)), ff = Math.max(ph(t, 7.6, 11.5), smooth((beside - .30) / .35)); for (var b : a.hits) if (eyes(b.id)) most = Math.min(most, (cam.x - ox) * fx + (cam.z - oz) * fz - 1);
        if (kk > 0 && ff < 1) for (int i = 0, all_ = some(15); i < all_; i++) { // the sheet of air that parts: thin lines one above the other, for who looks along it; from the side they would only cross who is struck
            double z = .12 + 1.9 * (i + .5 * hash(i, 1)) / all_, from = 1.5 + 1.6 * hash(i, 3) + 3.2 * ff * hash(i, 7), to = Math.min(most, 1.6 + 4.4 * kk * (.75 + .25 * hash(i, 5))); if (to - from < .3) continue; double x = .05 + .02 * (hash(i, 2) - .5); pen(); for (int j = 0; j < 8; j++) { double y = lerp(from, to, j / 7.0); to(x, y, z - .025 * (y - 1.5) * (z - .6)); } hair(i % 3 == 0 ? .034 : .016, i % 3 == 1 ? BLACK : WHITE_, .06 + .9 * ff, 0);
        }
        if (all) {
            for (int c = 0, all_ = some(30); c < all_; c++) { // earth opens to both sides of it, wider where the cut is wider
                int i = pick(c, all_, 30); double s = i % 2 == 0 ? -1 : 1, y = 1.7 + 4.2 * (i + hash(i, 1)) / 30, o = .12 + .20 * hash(i, 3), wide = .7 + .35 * y; if (y > reach) continue; double x = .05 + s * o, px = wx(x, y), pz = wz(x, y), lean = s * (.55 + .7 * hash(i, 2)); spike(i, px, floor((int) ((y - 1.5) * 4), px, pz), pz, rx * lean + fx * .25, .8 + .5 * hash(i, 7), rz * lean + fz * .25, wide * (.22 + .26 * hash(i, 5)), .07 + .07 * hash(i, 9), t - 5.9 - (y - 1.5) * .2, 8 + 3 * hash(i, 4)); }
            for (int c = 0, all_ = loose(10); c < all_; c++) { int i = pick(c, all_, 10) * 3; double s = i % 2 == 0 ? -1 : 1, y = 1.7 + 4.2 * (i + hash(i, 1)) / 30, wide = .7 + .35 * y; if (y > reach) continue; double x = .05 + s * (.3 + wide * .55 * clamp((t - 6) / 5)), px = wx(x, y), pz = wz(x, y); lump(i, px, floor((int) ((y - 1.5) * 4), px, pz) + .02, pz, .12 + .036 * wide, t - 6.2 - (y - 1.5) * .2, 11); }
            if (!far) for (int i = 0, all_ = loose(10); i < all_; i++) { double s = i % 2 == 0 ? -1 : 1, y = 2 + .4 * i; if (y > reach) continue; double px = wx(.05 + s * .1, y), pz = wz(.05 + s * .1, y), h = floor((int) ((y - 1.5) * 4), px, pz), v = s * .05; pebble(i, px, h + .05, pz, rx * v + fx * .02, rz * v + fz * .02, .24 + .1 * hash(i, 1), .05 + .03 * hash(i, 2), t - 6 - .08 * i, 13, h); }
        }
        for (var b : a.hits) if (b.seen() && !eyes(b.id)) opening(b, t - b.t);
    }
    /** The body opens from head to foot, and closes: a black slit with white lips and a few threads across. It stands whatever the body does. */
    private static void opening(Body b, double age) {
        if (age < 0 || age > 13) return; double tall = Math.min(3, b.tall + .02), vx = cam.x - b.x, vz = cam.z - b.z, v = Math.max(.1, Math.sqrt(vx * vx + vz * vz)), off = Math.min(v * .6, b.wide * .5 + .12); vx /= v; vz /= v; double down = out(age / .8), wide = out((age - .6) / 1.8) * (1 - smooth((age - 6) / 6)), fade = 1 - ph(age, 11, 13), big = Math.min(2, b.wide / .6), w = (.005 + .040 * wide) * big, lip = (.016 * fade + .004) * big, old = lit; lit = light(b.x, b.y, b.z);
        pen(); int many = far ? 8 : 20; for (int i = 0; i < many; i++) world(b.x + vx * off, b.y + tall - (tall - .04) * down * i / (many - 1.0), b.z + vz * off); double torn = 1 - fade;
        laid(RIFT, w + lip + .014 * big * fade + v * .0006, BLACK, torn, vx, 0, vz, 0); laid(RIFT, w + lip, WHITE_, torn * .9, vx, 0, vz, .012); if (w > .012) laid(RIFT, w - .004, BLACK, torn, vx, 0, vz, .024);
        if (!far) for (int i = 0; i < 3; i++) { double q = .22 + .62 * (i + .9 * hash(i, b.id % 7)) / 3, half = w * Math.pow(Math.sin(Math.PI * (.04 + .8 * q)), .8); if (half < .015 || age > 5 + 4 * hash(i, 9)) continue; double y = b.y + tall * (1 - q); pen(); for (int j = 0; j < 6; j++) { double e = -1 + j / 2.5; world(b.x + vx * (off + .036) - vz * e * half, y + e * half * (i % 2 == 0 ? -.7 : .9) - .05 * (1 - e * e) * age * .4, b.z + vz * (off + .036) + vx * e * half); } hair(.006, i % 3 == 0 ? PAPER : WHITE_, 0, 0); }
        lit = old;
    }

    // ---- 2. the rebuff ----
    private static double height(double degrees, double r) { return .72 + 1.05 * (.30 + .20 * r) * Math.pow(clamp((58 - degrees) / 136), 1.2); }
    /** A part of a circle around him, as far as the air is free. False when there is too little of it. */
    private static boolean round(double r, double from, double to, int many, double up) { pen(); for (int i = 0; i < many; i++) { double d = lerp(from, to, i / (many - 1.0)), q = Math.toRadians(d); if (r > free(d)) { if (n > 1) break; n = 0; continue; } to(-Math.sin(q) * r, Math.cos(q) * r, height(d, r) + up); } return n > 2; }
    private static void rebuff(Art a, double t, boolean all) {
        double now = 58 - 136 * ph(t, 4.4, 7.2), f = ph(t, 7.6, 13.5), k = ph(t, 4.4, 7.2); int many = far ? 7 : 14;
        if (k > .02 && f < 1) {
            double narrow = own ? .6 : 1; for (int c = 0, all_ = some(own ? 31 : 46); c < all_; c++) { // the page of the manga: bare pencil lines that follow the blade, and none of them is whole
                int i = own ? c : pick(c, all_, 46); double r = 1.5 + 4.5 * Math.pow(i * .618 % 1, .85), to = now + 3 * hash(i, 1), from = Math.min(58 - 8 * hash(i, 2), to + (34 + 66 * hash(i, 3)) * (1 - .3 * f) + 30 * f); to += 46 * f * hash(i, 5); if (from - to < 5) continue; boolean thick = i % 7 == 0; int look = thick || i % 3 == 0 ? WHITE_ : i % 3 == 1 ? BLACK : GREY;
                if (round(r, from, to, many, 0)) hair(narrow * ((thick ? .045 : .012) + .010 * hash(i, 7)) * (1 - .5 * f), look, (thick ? .26 : .10) + .80 * f, 0); if (look == BLACK && !far && round(r, from, to, many, .03)) hair(narrow * .008, WHITE_, .12 + .85 * f, 0);
            }
            if (a.there) stand(a.x, a.y, a.z, a.yaw); double from = Math.min(58, now + 74);
            if (from - now > 4) { for (int i = 0, all_ = some(12); i < all_; i++) { dry(i, all_, 12, 8, .5, .42); if (round(1.62 + .40 * across, lerp(from, now, first), lerp(from, now, last), 10, 0)) hair(.42 * dryWide * narrow * narrow, dryLook, .14 + .85 * f, 0); } if (round(2.04, from, now, far ? 9 : 18, 0)) edge(.055 * narrow * (1 - .8 * f), .55 * f, ox, oy + 1, oz, 0, 1, 0); }
            stand(a.from.x, a.from.y, a.from.z, a.yaw);
        }
        for (var b : a.hits) if (b.seen() && !eyes(b.id)) struck(b, t - b.t); if (!all) return;
        double q = ph(t, 5.4, 7.2), e = ph(t, 9, 17); if (q > 0 && e < 1 && !own && !far) for (int s = -1; s < 2; s += 2) streaks(some(15), 0, 0, 1.3, 7, s * 8, s * 76, q, e, 5 + s, .012); // from the eye they would stand up like bars
        for (int c = 0, all_ = some(22); c < all_; c++) { // earth opens at both sides of his feet
            int i = pick(c, all_, 22); double s = i % 2 == 0 ? -1 : 1, b = Math.toRadians(62 + 40 * hash(i, 3)) * s, r = .85 + .8 * hash(i, 5), x = -Math.sin(b) * r, y = Math.cos(b) * r - .1, px = wx(x, y), pz = wz(x, y), dr = -Math.sin(b), da = Math.cos(b) * .4 + .15; spike(i, px, floor(i, px, pz), pz, rx * dr + fx * da, 1.15 + .7 * hash(i, 1), rz * dr + fz * da, .55 + Math.pow(hash(i, 7), 1.3), .085 + .075 * hash(i, 9), t - 5.3 - .5 * hash(i, 2) - (s < 0 ? .9 : 0), 11 + 3 * hash(i, 4)); }
        for (int c = 0, all_ = some(30); c < all_; c++) { // and where the air stops
            int i = pick(c, all_, 30); double d = 46 - 92 * (i + hash(i, 1)) / 30, b = Math.toRadians(d), r = 4.6 + 1.3 * hash(i, 3); if (r > free(d) - .2) continue; double x = -Math.sin(b) * r, y = Math.cos(b) * r, px = wx(x, y), pz = wz(x, y), dr = -Math.sin(b) + .35, da = Math.cos(b); spike(i, px, floor(22 + i, px, pz), pz, rx * dr + fx * da, .5 + .4 * hash(i, 2), rz * dr + fz * da, .35 + .55 * hash(i, 7), .08 + .08 * hash(i, 9), t - 5.6 - 1.4 * (46 - d) / 92, 9 + 3 * hash(i, 4)); }
        if (!far) for (int i = 0, all_ = loose(14); i < all_; i++) { double b = Math.toRadians(50 - 100 * hash(i, 3)), r = 1.6 + 3 * hash(i, 7), x = -Math.sin(b), y = Math.cos(b), px = wx(x * r, y * r), pz = wz(x * r, y * r), h = floor(52 + i, px, pz), vr = x * .09 + .03, va = y * .10; pebble(i, px, h + .05, pz, rx * vr + fx * va, rz * vr + fz * va, .26 + .14 * hash(i, 1), .05 + .05 * hash(i, 2), t - 5.8 - hash(i, 4), 15, h); }
    }
    /** The one stroke across the chest of who was pushed away. */
    private static void struck(Body b, double age) {
        if (age < 0 || age > 5) return; double vx = cam.x - b.x, vz = cam.z - b.z, v = Math.max(.1, Math.sqrt(vx * vx + vz * vz)), off = Math.min(v * .6, b.wide * .5 + .14), half = b.wide * .75 * out((age + .4) / 1.2), y = b.y + Math.min(1.25, b.tall * .66); vx /= v; vz /= v; for (int pass = 0; pass < 2; pass++) { pen(); for (int i = 0; i < 8; i++) { double e = -1 + i / 3.5; world(b.x + vx * off - vz * e * half, y + .16 * e * half * 2 + .03 * (1 - e * e), b.z + vz * off + vx * e * half); } hair(pass == 0 ? .040 : .024, pass == 0 ? BLACK : WHITE_, .02 + .95 * ph(age, 1.5, 5), pass * .02); }
    }
    /** Pencil lines on the floor that point to the blow. Degrees are to the left. */
    private static void streaks(int many, double r, double a, double near, double far_, double from, double to, double k, double f, double seed, double w) {
        for (int i = 0; i < many; i++) { double q = Math.toRadians(lerp(from, to, (i + hash(i, seed)) / many)), p = near + (far_ - near) * .55 * hash(i, seed + 3), e = p + (far_ - p) * (.3 + .7 * hash(i, seed + 5)) * k; if (e - p < .1) continue; double h = floor(66 + i % 15 + (seed > 5 ? 15 : 0), wx(r - Math.sin(q) * (p + e) / 2, a + Math.cos(q) * (p + e) / 2), wz(r - Math.sin(q) * (p + e) / 2, a + Math.cos(q) * (p + e) / 2)); if (Double.isNaN(h)) continue; pen(); for (int j = 0; j < 4; j++) { double s = lerp(p, e, j / 3.0), x = r - Math.sin(q) * s, y = a + Math.cos(q) * s; world(wx(x, y), h, wz(x, y)); } laid(HAIR_FAR, w * (.5 + hash(i, seed + 7)), i % 4 == 0 ? WHITE_ : BLACK, .08 + .9 * f, 0, 1, 0, .014 + .0004 * i); }
    }

    // ---- the bare hands ----
    private static final double[] F = new double[3]; private static double small;
    /** Where the knuckles are: (right, ahead, up) of who strikes, or for himself, the same place on his screen as the hand that is drawn apart from the world. */
    private static void knuckles(double r, double a, double u, double hr, double ha, double hu) {
        if (own && KidoHands.world(mc.player, new Vector3f((float) (hr * side), (float) hu, (float) -ha).mul(.8F), partial, F)) { small = .8; return; } small = 1; F[0] = wx(r, a); F[1] = oy + u; F[2] = wz(r, a);
    }
    /** The dust of the foot that pushed him forward. */
    private static void stamp(Art a, double t, double when, int many) { stand(a.from.x, a.from.y, a.from.z, a.yaw); for (int i = 0, all_ = loose(many); i < all_; i++) { double px = wx(.3 * (hash(i, 1) - .5), -.2 + .35 * hash(i, 3)), pz = wz(.3 * (hash(i, 1) - .5), -.2 + .35 * hash(i, 3)); lump(i, px, floor(i, px, pz) + .04, pz, .16 + .10 * hash(i, 2), t - when - .2 * i, 9); } }

    private static void fist(Art a, double t, boolean all) {
        if (all && a.aim != null || !a.hits.isEmpty()) stamp(a, t, 5.8, 7); stand(a.x, a.y, a.z, a.yaw);
        if (t > 6.4 && t < 11 && !own) { double f = ph(t, 8.2, 11), from = -.45 + ph(t, 7.4, 9.5) * 1.1, to = from + (.86 - from) * ph(t, 6.2, 8); if (to - from > .1) for (int i = 0, all_ = some(9); i < all_; i++) { dry(i, all_, 9, 4, .5, .4); pen(); for (int j = 0; j < 8; j++) { double s = lerp(first, last, j / 7.0); to(.16 - .12 * s + .07 * across * .6, lerp(from, to, s), 1.20 + .05 * s + .13 * across); } hair(.15 * dryWide, dryLook, .14 + .85 * f, 0); } }
        knuckles(.02, .92, 1.24, .145, 1.06, -.235); burst(F[0], F[1], F[2], fx, fz, own ? .36 * small : a.hits.isEmpty() ? .38 : .66, t - 8, own ? 3.6 : 4.8, 0);
        for (var b : a.hits) if (b.seen()) carried(b, t, all);
    }
    /** The blow goes through and carries him: straight lines along the way, and the ground answers behind him, as the city did in ep. 294. */
    private static void carried(Body b, double t, boolean all) {
        double went = RyujinArts.went(b) + RyujinArts.ahead(b, t), rose = b.y - b.y0 + RyujinArts.higher(b, t), f = ph(t, b.t + 3.5, b.t + 10.5), ax = -b.wayZ, az = b.wayX, middle = Math.min(1.18, b.tall * .62), wide = Math.max(1, b.wide / .6); boolean inside = eyes(b.id);
        if (t > b.t + .6 && f < 1 && went > .3) for (int c = 0, all_ = some(34); c < all_; c++) {
            int i = pick(c, all_, 34); double q = 6.283 * (i * .618 % 1), r = (.26 + .62 * Math.pow(hash(i, 3), .7)) * wide, end = went + .3, from = .15 + (end - .15) * (.45 * hash(i, 5) + .5 * f * hash(i, 7)), to = from + (end - from) * (.35 + .65 * hash(i, 11)); if (to - from < .5) continue; boolean thick = i % 4 == 0 && !own && !inside;
            pen(); for (int j = 0; j < 8; j++) { double s = j / 7.0, y = lerp(from, to, s), o = Math.cos(q) * r * (1 + .5 * s); world(b.x0 + b.wayX * y + ax * o, Math.max(b.y0 + .05, b.y0 + middle + Math.sin(q) * r * (1 + .4 * s) + rose * clamp(y / Math.max(.5, went))), b.z0 + b.wayZ * y + az * o); } hair(thick ? .040 : .012, i % 4 == 1 || i % 4 == 2 ? BLACK : WHITE_, (thick ? .24 : .08) + .85 * f, 0);
        }
        if (!all) return; for (int i = 0; i < 20; i++) { double y = .4 + 5.8 * (i / 2 + hash(i, 1)) / 10; if (Double.isNaN(kept.passed[i]) && went >= y) kept.passed[i] = t; }
        for (int c = 0, all_ = Math.max(loose(20), some(10)); c < all_; c++) { int i = pick(c, all_, 20); if (Double.isNaN(kept.passed[i])) continue; double y = .4 + 5.8 * (i / 2 + hash(i, 1)) / 10, s = (i % 2 == 0 ? -1 : 1) * (.42 + .35 * hash(i, 3)) * wide, px = b.x0 + b.wayX * y + ax * s, pz = b.z0 + b.wayZ * y + az * s, age = t - kept.passed[i], h = floor(10 + i, px, pz); if (bits > 1) lump(i, px, h + .05, pz, (.24 + .26 * y / 6) * (.8 + .5 * hash(i, 5)), age, 15 + 5 * hash(i, 2)); if (i % 2 == 0) { double v = Math.signum(s); spike(i, px, h, pz, ax * v * .8 + b.wayX * .5, .8, az * v * .8 + b.wayZ * .5, .35 + .4 * hash(i, 4), .06, age, 8); } }
        if (!Double.isNaN(b.landed)) { if (Double.isNaN(kept.landed[0])) { kept.landed[0] = b.x; kept.landed[1] = b.y; kept.landed[2] = b.z; } double age = t - b.landed; if (went > 1) for (int i = 0, all_ = some(12); i < all_; i++) { double q = 6.283 * (i + .8 * hash(i, 1)) / all_, c = Math.cos(q), s = Math.sin(q), px = kept.landed[0] + c * .35, pz = kept.landed[2] + s * .35, h = floor(30 + i, px, pz); spike(i, px, h, pz, c + b.wayX * .5, .9, s + b.wayZ * .5, .28 + .5 * hash(i, 3), .09, age - .6 * hash(i, 5), 9); if (!far && bits > 1) pebble(i, px, h + .05, pz, c * .05, s * .05, .22 + .1 * hash(i, 2), .05, age, 14, h); } }
    }

    private static void fists(Art a, double t, boolean all) {
        if (all && a.aim != null || !a.hits.isEmpty()) stamp(a, t, 7.8, 6); stand(a.x, a.y, a.z, a.yaw); Body b = a.aim; boolean broke = b != null && !Double.isNaN(b.t);
        if (t > 8.2 && t < 12 && !own) for (int o = 0; o < 2; o++) { double q = ph(t, 10, 12), to = .85, from = to - 1.5 + q; to = from + (to - from) * ph(t, 8, 10); if (to - from > .1) for (int i = 0, all_ = some(6); i < all_; i++) { dry(i, all_, 6, 4 + o, .5, .4); pen(); for (int j = 0; j < 7; j++) to((o == 0 ? .10 : -.10) + .05 * across * .6, lerp(from, to, lerp(first, last, j / 6.0)), (o == 0 ? 1.36 : 1.02) + .09 * across); hair(.10 * dryWide, dryLook, .15 + .85 * q, 0); } }
        for (int o = 0; o < 2; o++) { knuckles(o == 0 ? .10 : -.10, .90, o == 0 ? 1.36 : 1.02, o == 0 ? .215 : -.175, .96, o == 0 ? -.20 : -.40); if (t < 12.4) burst(F[0], F[1], F[2], fx, fz, .20 * small, t - 10, 2.2, o * .5); if (broke) burst(F[0], F[1], F[2], fx, fz, (own ? .30 : .62) * small, t - b.t, 5, .3 + o * .7); }
        if (b != null && b.seen() && !Double.isNaN(a.held) && !eyes(b.id)) cracks(b, t - a.held, broke ? t - b.t : t - a.held - 4);
        if (broke && b.seen()) scattered(b, t - b.t, all);
        if (all && !far && !own && t > 10) { double f = ph(t, 17, 23); if (f < 1) streaks(some(22), 0, -.1, .5, 1.5, 110, 250, ph(t, 10, 11.5), f, 9, .018); }
    }
    /** Nothing moves but the cracks: from under each fist over the chest, round the corner and along the side, on the box of whatever body it is. */
    private static void cracks(Body b, double age, double over) {
        double k = ph(age, 0, 3.7), f = ph(over, -.05, .7); if (k <= 0 || f >= 1) return; double high = Math.min(2, b.tall / 1.86); boolean slim = b.tall > b.wide * 2.2; double q = Math.toRadians(b.yaw), facing = Math.abs(-Math.sin(q) * fx + Math.cos(q) * fz), hw = b.wide * (slim ? facing > .7 ? .45 : .30 : .5), deep = b.wide * (slim ? facing > .7 ? .235 : .42 : .5), old = lit; lit = light(b.x, b.y, b.z);
        if (kept.cracks == null) { kept.cracks = new double[34][][]; for (int i = 0; i < 34; i++) kept.cracks[i] = crack(i, hw, deep, high, b.tall); }
        for (int c = 0, all_ = some(34); c < all_; c++) { var line = kept.cracks[c]; if (line.length < 3) continue; double shown = (line.length - 1) * clamp(k * 1.25 - .25 * hash(c, 1)); if (shown < .3) continue; double size = (c % 3 == 0 ? .0115 : .0062) * (1 + .5 * ph(age, 3, 4)) * Math.sqrt(high), nx = -fx, nz = -fz;
            // the part over the front and the part along the side lie on different faces
            for (int part = 0; part < 2; part++) { pen(); for (int i = 0; i < line.length && i <= shown + 1; i++) { boolean round = line[i][3] > 0; if (round == (part == 0) && !(part == 1 && i + 1 < line.length && line[i + 1][3] > 0)) continue; double[] p = line[i]; double s = i > shown ? shown - Math.floor(shown) : 1; double[] o = line[Math.max(0, i - 1)]; double r = lerp(o[0], p[0], s), d = lerp(o[1], p[1], s), u = lerp(o[2], p[2], s); world(b.x + rx * r + fx * d, b.y + u, b.z + rz * r + fz * d); }
                if (n < 2) continue; double v = part == 0 ? 0 : Math.signum(line[line.length - 1][0]); laid(HAIR, size + .0062, BLACK, .95 * f, part == 0 ? nx : rx * v, 0, part == 0 ? nz : rz * v, .010); laid(HAIR, size, WHITE_, .95 * f, part == 0 ? nx : rx * v, 0, part == 0 ? nz : rz * v, .020); } }
        lit = old;
    }
    /** One crack: right, ahead (from the middle of the body), up, and whether it is already on the side. */
    private static double[][] crack(int i, double hw, double deep, double high, double tall) {
        double a = 6.283 * ((i * .618 + .1 * hash(i, 1)) % 1), l = (.55 + .65 * hash(i, 3)) * high, x0 = (i % 2 == 1 ? .10 : -.10) * high, z0 = (i % 2 == 1 ? 1.36 : 1.02) * high; var all = new double[12][]; int many = 0;
        for (int j = 0; j < 12; j++) { double s = j / 11.0 * l, u = x0 + Math.cos(a) * s + (j > 0 ? .11 * (hash(i * 31 + j / 2, 2) - .5) * high : 0), z = z0 + Math.sin(a) * s * .95 + (j > 0 ? .05 * (hash(i * 17 + j, 4) - .5) * high : 0), y = -deep, round = 0; if (Math.abs(u) > hw) { y += Math.abs(u) - hw; u = Math.copySign(hw, u); round = 1; } if (y > deep || z < .1 || z > tall - .02) break; all[many++] = new double[]{u, y, z, round}; }
        return Arrays.copyOf(all, many);
    }
    /** What was inside goes out behind him: slabs and long dry strokes, and the earth after them. */
    private static void scattered(Body b, double age, boolean all) {
        if (kept.behind == Kept.UNKNOWN) { var from = new Vec3(b.x0, b.y0 + 1.1, b.z0); var hit = mc.level.clip(new ClipContext(from, from.add(b.wayX * 6, 0, b.wayZ * 6), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); kept.behind = hit.getType() == HitResult.Type.MISS ? 6 : hit.getLocation().distanceTo(from) - .15; }
        double high = Math.min(1.2, b.tall * .65), back = b.wide * .27, most = kept.behind, ax = -b.wayZ, az = b.wayX, wide = Math.max(1, b.wide / .6);
        for (int c = 0, all_ = some(60); c < all_; c++) {
            int i = pick(c, all_, 60); double q = 6.283 * (i * .618 % 1), r = .75 * Math.sqrt(hash(i, 3)), dx = Math.cos(q) * r, dy = Math.sin(q) * r + .12, l = Math.sqrt(1 + dx * dx + dy * dy), life = 7 + 6 * hash(i, 7), old = age - .25 * hash(i, 1); if (old <= 0 || old >= life) continue; double run = (.75 + .95 * hash(i, 5)) * 3 * (1 - Math.exp(-old * .42)) / l, y = back + run; if (y > most) { y = most; } double s = (.07 + .15 * Math.pow(hash(i, 11), 2)) * (1 - Math.pow(old / life, 3)) * Math.sqrt(wide);
            double px = b.x0 + b.wayX * y + ax * dx * run * wide, pz = b.z0 + b.wayZ * y + az * dx * run * wide, py = Math.max(b.y0 + .05, b.y0 + high + dy * run - .010 * old * old), spin = still ? i : i + old * .55, e = i * 2.3; if (away(px, py, pz) < .8) continue; at(px, py, pz); aim(Math.cos(spin) * Math.cos(e), Math.sin(spin), Math.cos(spin) * Math.sin(e), s * 1.5, s * 1.5, s * 1.5, i + old * .4); boolean dark = i % 3 == 0; var m = CHIP[i % 3]; put(m, dark ? PEN : STEEL, BRUSH, torn(0), 0, 0, 0, dark ? lit : pale(), 0); if (!far) { if (dark) { put(m, INK, BRUSH, torn(0), 0, .004, 0, lit, 0); } else put(m, INK, BRUSH, torn(0), 0, .010 + away(px, py, pz) * .0008, 0, lit, 0); }
        }
        double g = out(age / 2.2), f = ph(age, 2, 7); if (f < 1) for (int c = 0, all_ = some(30); c < all_; c++) { int i = pick(c, all_, 30); double q = 6.283 * ((i * .618 + .2) % 1), r = .7 * Math.pow(hash(i, 8), .6) * wide, l = Math.min(most - back, (1.4 + 2 * hash(i, 5)) * g), from = .05 + .6 * f * hash(i, 1); if (l < .2) continue; pen(); for (int j = 0; j < 8; j++) { double s = lerp(from, 1, j / 7.0), y = back + s * l, o = Math.cos(q) * r * s * 1.2; world(b.x0 + b.wayX * y + ax * o, Math.max(b.y0 + .04, b.y0 + high + Math.sin(q) * r * s * 1.1 + .1 * s), b.z0 + b.wayZ * y + az * o); } hair(i % 5 == 0 ? .05 : .018, i % 3 == 1 ? BLACK : WHITE_, (i % 5 == 0 ? .26 : .08) + .85 * f, 0); }
        if (!all) return; for (int c = 0, all_ = some(18); c < all_; c++) { int i = pick(c, all_, 18); double s = i % 2 == 0 ? -1 : 1, o = s * (.3 + .25 * hash(i, 1)), y = .2 + 1.6 * hash(i, 3), px = b.x0 + b.wayX * y + ax * o, pz = b.z0 + b.wayZ * y + az * o; if (y > most) continue; spike(i, px, floor(10 + i, px, pz), pz, ax * s * .8 + b.wayX * .9, .7 + .5 * hash(i, 2), az * s * .8 + b.wayZ * .9, .5 + .6 * hash(i, 7), .08 + .08 * hash(i, 9), age - .8 * hash(i, 4), 10 + 3 * hash(i, 6)); }
        for (int i = 0, all_ = loose(8); i < all_; i++) { double s = (i % 2 == 0 ? -1 : 1) * (.4 + .5 * hash(i, 1)), y = .4 + 1.6 * hash(i, 3), px = b.x0 + b.wayX * y + ax * s, pz = b.z0 + b.wayZ * y + az * s; if (y > most) continue; lump(i + 50, px, floor(30 + i, px, pz) + .05, pz, .24 + .14 * hash(i, 2), age - .5 - hash(i, 4), 13); }
    }
}
