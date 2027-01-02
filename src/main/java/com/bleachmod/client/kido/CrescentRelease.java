package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.kido.CrescentBody.Body;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.common.visual.CrescentPose;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import static com.bleachmod.client.kido.CrescentShow.*;
import static com.bleachmod.client.kido.IceBrush.*;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.client.kido.SteelArts.out;
import static com.bleachmod.common.visual.IceDragonPath.*;

/**
 * The release of the Shikai: the sky closes over him and turns (ep. 132 and 239), plates of ice run out from his feet, three thin rings with a toothed edge climb around him (ep. 48), all of it stops for two ticks, and on the one in which the form changes the rings burst and crystals stand up around him, open ahead of him (ep. 239; the flower of ice of the anime of today).
 * The rule is over at 24; the rest is only picture. It hurts nobody and never goes out more than three blocks, so that it is not taken for an attack; no dragon and no wings, so that it is not taken for the Bankai.
 */
final class CrescentRelease {
    static final double LASTS = 66; private static final double BURST = CrescentPose.COMMIT, HUSH = 12.5;
    private CrescentRelease() { }

    /** What one release found out and keeps: heights of the ground by half blocks, where it began, where he was when it burst, what was already heard. */
    static final class Kept { final Map<Long, Double> ground = new HashMap<>(); final double[] from = new double[7], burst = new double[7]; boolean known, burstKnown, sky; int heard; void begin(double t) { ground.clear(); known = burstKnown = false; heard = t > 6 ? 99 : 0; } }
    private static Kept kept; private static double t; private static double[] o;
    private static double wx(double x, double y) { return o[0] + o[3] * x + o[5] * y; }
    private static double wz(double x, double y) { return o[2] + o[4] * x + o[6] * y; }
    private static double level(double x, double z) { long a = (long) Math.floor(x * 2), c = (long) Math.floor(z * 2); return kept.ground.computeIfAbsent(a << 32 ^ c & 0xFFFFFFFFL, k -> SteelArts.floor(Minecraft.getInstance(), a / 2.0 + .25, kept.from[1], c / 2.0 + .25)); }

    static void draw(Body b, double at, boolean eyes) {
        kept = b.kept; t = at; if (!kept.known) { kept.known = true; System.arraycopy(b.stand, 0, kept.from, 0, 7); var mc = Minecraft.getInstance(); kept.sky = mc.level.canSeeSky(BlockPos.containing(b.stand[0], b.stand[1] + 2.5, b.stand[2])); } boolean whole = Double.isNaN(b.broken); if (!kept.burstKnown && t >= BURST && whole) { kept.burstKnown = true; System.arraycopy(b.stand, 0, kept.burst, 0, 7); }
        double off = away(b.stand[0], b.stand[1] + 1, b.stand[2]); if (off > 90) return; far = off > 30; near = eyes ? .7 : .4; if (whole) sounds(b); o = kept.from; plates(whole ? 0 : t - b.broken); if (t < BURST && !(b.broken > 0 && t - b.broken > 8)) { o = b.stand; rings(eyes, whole ? 0 : t - b.broken); } if (kept.burstKnown) { o = kept.burst; shards(t - BURST, eyes); crown(t - BURST, eyes); } guard(b, eyes); near = 0;
    }

    // ---- three rings of ice around him ----
    private static final KidoMesh BAND = KidoMesh.of("cr_band"); private static final int PARTS = 44; private static final double[][] RING = {{.42, 1.62, 2.6, .07}, {1.26, 1.76, 4.2, -.10}, {2.02, 1.52, 5.8, .16}}; // height, radius, tick, lean
    /** Through his own eyes the last one would cross what he looks at: for him it is higher and all of them are thinner. */ private static boolean own;
    /** A place of the ribbon, from his feet, and the way it runs there: {@code u} is 0 at its head and 1 at its end. Each ring is an open turn that runs, slows down and stands still. */
    private static void place(int r, double u, double at, double[] to) { var q = RING[r]; double run = Math.min(at, HUSH), d = run - q[2], spin = 1.9 * r + .42 * (d - .5 * d * d / (2 * (HUSH - q[2] + 2))) * (still ? .25 : 1), a = spin - u * 5.3, rad = q[1] * (.80 + .20 * out(d / 4)) + .10 * Math.sin(u * 7 + r); to[0] = Math.sin(a) * rad; to[1] = Math.cos(a) * rad; to[2] = (q[0] + (own && r == 2 ? .42 : 0)) * (.45 + .55 * out(d / 6)) + q[3] * Math.sin(a + r) * rad + .16 * (1 - u); to[3] = Math.cos(a); to[4] = -Math.sin(a); }
    /** Half the height of the ribbon there, in blocks: full in its middle and thin at both ends, and as far as it has grown it is whole. */
    private static double thick(double u, double grown) { double head = clamp(u / (.42 * Math.max(.1, grown))), end = clamp((grown - u) / Math.max(.05, .58 * grown)); return (own ? .060 : .096) * (.08 + .92 * Math.pow(head, .6)) * Math.pow(end, .62) * (far ? 1.6 : 1); }
    private static final double[] V = new double[5]; private static final Rail LINE = new Rail();
    /** One body each, without a gap, that runs around him (ep. 48, 305 s); its teeth are part of it ({@code cr_band}). */
    private static void rings(boolean eyes, double broken) {
        own = eyes; for (int r = 0; r < 3; r++) { double d = t - RING[r][2]; if (d <= 0 || few() && r == 1) continue; double grown = out(d / 5), hush = smooth((t - HUSH) / 2), fall = broken > 0 ? .02 * broken * broken : 0; LINE.clear();
            for (int i = 0; i < Rail.MOST; i++) { double u = i / (Rail.MOST - 1.0), on = Math.min(u, grown); place(r, on, t, V); double w = u > grown ? .0004 : Math.max(.0004, thick(u, grown)), x = wx(V[0], V[1]), z = wz(V[0], V[1]), rad = Math.max(.1, Math.hypot(x - o[0], z - o[2])); LINE.add(x, o[1] + Math.max(.05, V[2] - fall), z, w * .62, w, clamp(w / .05), (x - o[0]) / rad, 0, (z - o[2]) / rad, 0, 1, 0); LINE.lit[LINE.n - 1] = (float) Math.min(white, Math.max(.70 * Math.exp(-Math.max(0, d - u * 5) / 1.8), .34 * hush)); }
            KidoMaterial.along(LINE); double torn = broken > 0 ? broken / 8 : 0; put(BAND, ICE, SHARD, torn, (time + r * 20) / 4, 0, 0, 0, 0); if (!far && torn <= 0) put(BAND, INK, SHARD, 0, 0, .006, 0, 1, 0);
            if (far || few() || still || broken > 0) continue; for (int i = 0; i < 12; i++) { double late = RING[r][2] + 1.5 + 7 * chance(r * 50L + i), a = t - late, life = 7 + 5 * chance(r * 50L + i * 3L); if (a < 0 || a > life) continue; double u = .08 + .8 * chance(r * 50L + i * 5L); place(r, u, late, V); double rad = Math.max(.3, Math.hypot(V[0], V[1])), go = .05 * (1 - Math.exp(-a * .2)) / .2, k = 1 + go * (1 + chance(i * 7L)) / rad, x = wx(V[0] * k, V[1] * k), z = wz(V[0] * k, V[1] * k), left = Math.min(1, (life - a) / 3), s = a * .3 * (chance(i * 9L) - .5); spike(SPLINT[i & 3], x, o[1] + V[2] + .012 * a + .10 * (chance(i * 11L) - .5), z, (x - o[0]) * .4 + s, .9, (z - o[2]) * .4 - s, (.06 + .08 * chance(i * 13L)) * left, .020 * left + .002, .5, i, .55, .4, 0, 1000 + r * 20 + i, .004); } } // bits that came loose from its border hang in the air
    }
    /** It cracks where it stood: on the first tick the pieces are still the ribbon, one against the other, and then each goes its own way. */
    private static void shards(double a, boolean eyes) {
        if (a > 22) return; own = eyes; for (int r = 0; r < 3; r++) { if (few() && r == 1) continue; for (int i = 0, n = few() ? 12 : still ? 18 : far ? 20 : PARTS; i < n; i++) { int sd = r * 60 + i; double life = 9 + 12 * chance(sd * 3L); if (a > life) continue; double u = (i + .5) / n, w = thick(u, 1); place(r, u, HUSH, V); double free = smooth((a - .4 - 1.4 * chance(sd * 19L)) / 2.5), run = Math.max(0, a - .5), go = (1 - Math.exp(-run * .30)) / .30 * (still ? .4 : 1), v = .07 + .17 * chance(sd * 5L), up = .02 + .14 * chance(sd * 7L), rad = Math.max(.3, Math.hypot(V[0], V[1])), x = V[0] * (1 + v * go / rad), y = V[1] * (1 + v * go / rad), h = Math.max(.05, V[2] + up * go - .016 * run * run), left = 1 - smooth((a - life + 5) / 5), spin = still ? 0 : run * .5 * (chance(sd * 9L) - .5), px = wx(x, y), pz = wz(x, y), tx = -(o[3] * V[3] + o[5] * V[4]), tz = -(o[4] * V[3] + o[6] * V[4]), ox = (px - o[0]) / rad, oz = (pz - o[2]) / rad, whole = 5.3 * rad / n;
            for (int j = 0; j < (far || few() ? 1 : 2); j++) spike(j == 0 ? BLADE[i & 1] : SPLINT[i & 3], px, o[1] + h + j * .05 * go, pz, tx * (1 - free) + (ox + spin) * free, (up * 2.2 - .05 * run + spin * .4) * free + (j == 0 ? 0 : .22) * (1 - free), tz * (1 - free) + (oz - spin) * free, (whole * 1.7 * (1 - free) + (.20 + .30 * chance(sd * 11L + j)) * free) * (.4 + .6 * left) * (j == 0 ? 1 : .7), (w * 1.7 * (1 - free) + (.040 + .05 * chance(sd * 13L + j)) * free) * left + .002, .5, i + spin, .30 + .40 * chance(sd * 15L + j), (eyes ? .5 : .85) * Math.exp(-a / 2.2), 0, 1400 + sd + j * 200, .006); } }
    }

    // ---- what the ground does ----
    /** Plates close over the ground from his feet outward and go back the same way. One that would hang from a step is not there. */
    private static void plates(double broken) {
        int n = far ? 30 : 96; for (int i = 0; i < n; i++) { double a = 6.2832 * i * .381966, r = Math.sqrt((i + .5) / n), x = Math.sin(a) * r * 2.75 + .22 * (chance(i * 3L) - .5), y = Math.cos(a) * r * 2.75 + .22 * (chance(i * 5L) - .5), d = t - 2.5 - 8.5 * r - 1.5 * chance(i * 7L), gone = broken > 0 ? smooth(broken / 14) : smooth(phase(t, 44 + 12 * (1 - r) + 4 * chance(i * 9L), 54 + 10 * (1 - r) + 2 * chance(i * 9L))); if (d < 0 || gone >= 1) continue; double px = wx(x, y), pz = wz(x, y), h = level(px, pz); if (!(Math.abs(level(px + .4, pz) - h) < .1 && Math.abs(level(px - .4, pz) - h) < .1 && Math.abs(level(px, pz + .4) - h) < .1 && Math.abs(level(px, pz - .4) - h) < .1)) continue;
            double g = out(d / 3), size = (.19 + .20 * chance(i * 11L)) * (.3 + .7 * g) * (far ? 1.5 : 1), tall = (.020 + .06 * Math.pow(chance(i * 13L), 2)) * g * (1 - .8 * gone) + .005, turn = 6.2832 * chance(i * 15L), c = Math.cos(turn), s = Math.sin(turn); at(px, h + .004, pz); axes(s * size, 0, c * size, 0, tall, 0, c * size, 0, -s * size); ice(FLOE[i % 5], SHARD, -.42 + .66 * (chance(i * 17L) - .5), Math.max(.85 * Math.exp(-d / 2.5), .5 * Math.exp(-Math.pow((t - BURST) / 1.6, 2))), gone * 1.15, chance(i * 19L) * 60, .008, away(px, h, pz)); }
    }
    /** Crystals stand up around him in bunches, higher behind him, and none ahead: who is there sees him. They crack at different hours. */
    private static void crown(double a, boolean eyes) {
        int n = few() ? 9 : far ? 12 : 20; for (int i = 0; i < n; i++) { double an = Math.toRadians(42 + 276 * (i + .5 + .5 * (chance(i * 3L) - .5)) / n), back = .5 - .5 * Math.cos(an), r = 1.45 + 1.0 * chance(i * 5L), x = Math.sin(an) * r, y = Math.cos(an) * r, d = a - .9 * chance(i * 7L), end = 22 + 14 * chance(i * 9L), gone = smooth(phase(d, end, end + 11)); if (d < 0 || gone >= 1) continue; double px = wx(x, y), pz = wz(x, y), h = level(px, pz); if (Double.isNaN(h) || Math.abs(h - o[1]) > 1.1) continue;
            double g = out(d / 1.8) * (1 + .30 * Math.sin(Math.PI * clamp((d - .8) / 3))), tall = (.46 + .80 * Math.pow(chance(i * 11L), 1.3)) * (.72 + .55 * back) * (eyes ? .8 : 1), lean = .42 + .45 * chance(i * 13L), flash = Math.max(.95 * Math.exp(-d / 2.8), .30 * Math.exp(-Math.pow((d - end + 1.5) / 1, 2))), ox = (px - o[0]) / r, oz = (pz - o[2]) / r;
            for (int j = 0, m = far ? 2 : 4; j < m; j++) { double k = j == 0 ? 1 : .62 - .10 * j, side = j == 0 ? 0 : (j % 2 == 0 ? .6 : -.6) * (.7 + .6 * chance(i * 15L + j)), q = j == 0 ? 0 : .13; spike(CRYSTAL[(j == 0 ? 2 : 0) + (i + j) % 2], px + oz * side * q, h - .05, pz - ox * side * q, ox * lean + oz * side, 1, oz * lean - ox * side, tall * k * g, tall * (.155 - .015 * j), 0, i + j, .26 + .34 * chance(i * 17L + j), flash, gone * 1.1, 1700 + i * 5 + j, .012); } }
        if (a < 9 && !few() && !eyes) for (int i = 0; i < (still ? 6 : 16); i++) { double an = Math.toRadians(36 + 288 * (i + .5) / 16), life = 6 + 3 * chance(i * 19L), f = a / life; if (f >= 1) continue; double r = 1.35 + .9 * f, x = Math.sin(an) * r, y = Math.cos(an) * r, h = .2 + (1.1 + 1.5 * chance(i * 21L)) * out(f) - .5 * f * f; spike(BLADE[i & 1], wx(x, y), o[1] + h, wz(x, y), (wx(x, y) - o[0]) * .30, 1.3 - 1.1 * f, (wz(x, y) - o[2]) * .30, (.75 + .5 * chance(i * 23L)) * (1 - f * f), .050 * (1 - f) + .004, .6, i, .6, .7 * (1 - f), 0, 1900 + i, .007); } // tongues that leap up with it
    }
    /** The guard lights up, and frost opens along the blade. */
    private static void guard(Body b, boolean eyes) {
        if (time - b.held > (eyes ? 1.6 : .3)) return; /* no sword, no frost on it: at once, when he puts it away in the middle */ var w = b.blade; double a = t - BURST; if (a > -1 && a < 6 && !still) sparkle(w[0], w[1], w[2], eyes ? .5 : 1.3 * (1 - Math.abs(a - .6) / 7), .9 * Math.exp(-Math.pow((a - .6) / 1.8, 2))); if (eyes) return;
        for (int i = 0; i < 20; i++) { double born = 3 + 8 * i / 20.0, g = out((t - born) / 2), gone = smooth(phase(t, BURST + 1 + 4 * chance(i * 3L), BURST + 8 + 5 * chance(i * 3L))); if (g <= 0 || gone >= 1) continue; double u = .05 + .87 * i / 20, s = i % 2 == 0 ? 1 : -1, x = w[0] + w[3] * b.length * u, y = w[1] + w[4] * b.length * u, z = w[2] + w[5] * b.length * u, c = .55 * s * chance(i * 5L), bx = w[4] * w[8] - w[5] * w[7], by = w[5] * w[6] - w[3] * w[8], bz = w[3] * w[7] - w[4] * w[6]; spike(CRYSTAL[i & 3], x, y, z, w[3] * .8 + w[6] * s + bx * c, w[4] * .8 + w[7] * s + by * c, w[5] * .8 + w[8] * s + bz * c, (.07 + .11 * Math.pow(chance(i * 7L), 2)) * g * (1 - .4 * u), .022, .2, i, .45, .7 * Math.exp(-(t - born) / 3), gone * 1.1, 1950 + i, .004); }
    }

    // ---- air and light ----
    static void air(Body b, double at) {
        kept = b.kept; t = at; if (few() || !kept.known || away(b.stand[0], b.stand[1], b.stand[2]) > 80) return; o = kept.from; double lit = .42 + .58 * (1 - night()); boolean broken = !Double.isNaN(b.broken);
        for (int i = 0, n = still ? 7 : 18; i < n; i++) { double born = 1 + 11 * chance(i * 3L), life = 20 + 16 * chance(i * 5L), f = (t - born) / life; if (f <= 0 || f >= 1) continue; double an = 6.2832 * chance(i * 7L), r = .35 + 2.1 * out(f); puff(wx(Math.sin(an) * r, Math.cos(an) * r), o[1] + .16 + .10 * chance(i * 9L), wz(Math.sin(an) * r, Math.cos(an) * r), .50 + .60 * f, .22 + .18 * f, .62 * Math.min(1, (t - born) / 4) * (1 - f), i, lit); } // the cold pours from him over the ground
        if (kept.burstKnown) { o = kept.burst; double a = t - BURST; for (int i = 0, n = still ? 7 : 20; i < n; i++) { double life = 14 + 16 * chance(i * 11L), f = a / life; if (f <= 0 || f >= 1) continue; double an = 6.2832 * i / n, r = 1.2 + 2.0 * (1 - Math.exp(-3 * f)); puff(wx(Math.sin(an) * r, Math.cos(an) * r), o[1] + .30 + 1.1 * chance(i * 13L) * (.4 + f), wz(Math.sin(an) * r, Math.cos(an) * r), .6 + .9 * f, .45 + .5 * f, .66 * (1 - f) * (Math.cos(an) > .5 ? .45 : 1), i + 40, lit); } }
    }
    /** Three arms of cloud turn over him and close, from their border to the middle; apart, because they are darker and bluer than the cold air. */
    static void clouds(Body b, double at) {
        kept = b.kept; t = at; if (few() || still || !kept.known || !kept.sky || com.bleachmod.client.model.RyujinSolarShader.shaderPackActive()) return; /* the sky of a pack stays open: there they would be a stain on it */ double k = gloom(b, t, null); if (k < .03) return; o = kept.from; double dark = .16 + .26 * (1 - night()); for (int i = 0; i < 84; i++) { double r0 = 1.4 + 15.5 * Math.pow((i + .5) / 84, .62), r = r0 * (1.25 - .25 * smooth(t / 14)), a = 2.0944 * (i % 3) + 2.1 * Math.log(r0) + .34 * (chance(i * 9L) - .5) + t * (.050 + .16 / r0), wide = 1.7 + .17 * r0 + .9 * chance(i * 3L), in = smooth((t - 1 - 6 * (1 - r0 / 17)) / 6); puff(o[0] + Math.sin(a) * r, o[1] + 13 + 1.8 * chance(i * 5L) + .05 * r0, o[2] + Math.cos(a) * r, wide * 1.5, wide * .8, .95 * k * in, i + 70, dark * (.75 + .6 * chance(i * 7L))); }
    }
    static void lamps(Body b, double at) {
        if (!OwnLight.lights() || at > 40) return; double flash = VisualComfort.flash() < 1 ? .4 : 1, n = night(), a = at - BURST, calm = smooth(at / 5) * (1 - smooth((at - HUSH) / 2) * .6); if (a < 0) OwnLight.lamp(b.stand[0] + b.stand[5] * .4, b.stand[1] + 1.2, b.stand[2] + b.stand[6] * .4, .46F, .76F, .96F, 5, (.55 + .5 * n) * calm * (Double.isNaN(b.broken) ? 1 : 0)); else { double ahead = b.eyes ? 2.6 : 0; OwnLight.lamp(b.stand[0] + b.stand[5] * ahead, b.stand[1] + (b.eyes ? .5 : 1.3), b.stand[2] + b.stand[6] * ahead, .46F, .76F, .96F, b.eyes ? 6 : 8, ((b.eyes ? .8 : 2.1) * Math.exp(-a / 3.5) * flash + .45 * n * (1 - smooth((a - 10) / 14)))); } // through his own eyes it stands ahead of him and is weaker: beside his arm it would burn it white
    }
    /** The sky closes in half a second and opens again: about two seconds in all. {@code cam} null: for who stands right there. */
    static double gloom(Body b, double at, Vec3 cam) { double k = smooth((at - 1) / 9) * (1 - smooth((at - 22) / 20)); if (!Double.isNaN(b.broken)) k *= 1 - smooth((at - b.broken) / 8); return cam == null ? k : k * .92 * (1 - smooth((Math.sqrt(cam.distanceToSqr(b.stand[0], b.stand[1], b.stand[2])) - 32) / 24)); }

    private static void sounds(Body b) {
        double[] cue = {1, 3, BURST, BURST + .1, BURST + 4, 44, 52}; while (kept.heard < cue.length && t >= cue[kept.heard]) { int i = kept.heard++; if (t > cue[i] + 3) continue; double[] p = {b.stand[0], b.stand[1] + 1, b.stand[2]}; switch (i) {
            case 0 -> CrescentBody.sound(SoundEvents.POWDER_SNOW_BREAK, p, .9F, .55F); case 1 -> CrescentBody.sound(SoundEvents.AMETHYST_CLUSTER_BREAK, p, .6F, 1.25F); case 2 -> CrescentBody.sound(SoundEvents.AMETHYST_BLOCK_BREAK, p, 1.2F, .62F); case 3 -> CrescentBody.sound(SoundEvents.PLAYER_HURT_FREEZE, p, .7F, .6F); case 4 -> CrescentBody.sound(SoundEvents.PLAYER_ATTACK_SWEEP, p, .5F, .7F); default -> CrescentBody.sound(SoundEvents.AMETHYST_BLOCK_STEP, p, .8F, .6F); } }
    }
}
