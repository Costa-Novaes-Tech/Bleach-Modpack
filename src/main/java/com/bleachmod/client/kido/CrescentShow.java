package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.kido.CrescentBody.Body;
import com.bleachmod.common.visual.CrescentChain;
import net.minecraft.client.*;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import static com.bleachmod.client.kido.IceBrush.*;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.client.kido.SteelArts.out;
import static com.bleachmod.common.visual.IceDragonPath.*;

/**
 * How the Shikai of Hyorinmaru looks while it is held: the chain and the crescent, of steel (ch. 132, ep. 104), the cold that leaves the blade in thin ribbons (the anime of today, against Bazz-B), and the crystals a blow leaves along its way (against Cang Du). The ice is the crystal of the Bankai; there is none on him.
 */
final class CrescentShow {
    private static final KidoMesh LINK = KidoMesh.of("cr_link"), MOON = KidoMesh.of("cr_moon"), VEIL = KidoMesh.of("cr_veil"); private static final KidoMesh[] LOOSE = KidoMesh.of("bk_shard", 3);
    private static final double FAR = 30, NOTHING = 90;
    private CrescentShow() { }

    private static Minecraft mc; static boolean still; private static double cx, cy, cz, night, day; private static final Vector3d sun = new Vector3d(); /** Of the sun by day and, weaker, of the moon. */ private static double beam;
    static void begin(Minecraft game, Vec3 cam, double now, float partial) {
        mc = game; cx = cam.x; cy = cam.y; cz = cam.z; still = VisualComfort.reducedMotion(); time = now; add = 0; bare = false; skin = SHARD; night = 1 - SealedArts.light(mc, cx, cy, cz); white = .35 + .65 * VisualComfort.flash(); pinch = along = bendX = bendY = bendZ = 0; open = false; near = 0;
        double a = mc.level.getSunAngle(partial); sun.set(-Math.sin(a), Math.cos(a), 0); day = clamp(sun.y * 5 + .55) * (1 - .9 * mc.level.getRainLevel(partial)); beam = day; if (sun.y < -.05) { sun.negate(); beam = .45 * (1 - mc.level.getRainLevel(partial)); }
    }
    static double night() { return night; }
    static boolean few() { return mc.options.particles().get() == ParticleStatus.MINIMAL; }

    static void draw(Body b, double now, boolean eyes) {
        double off = away(b.stand[0], b.stand[1] + 1, b.stand[2]); if (off > NOTHING) return; far = off > FAR; near = 0; if (now - b.held < 1.6) { if (!CrescentThrow.thrown(b.id, now)) chain(b, now, eyes); if (!far && Double.isNaN(b.ended) && now - b.born > 4) cold(b, now, eyes); } marks(b, now, eyes); near = 0;
    }

    // ---- steel ----
    private static final double[] D = new double[3], U = new double[3];
    private static void steel(KidoMesh m, double heat, double lit, double ink, double off) { put(m, STEEL, KidoMaterial.WHITE, 0, 0, 0, heat, lit, 0); if (!far) put(m, INK, KidoMaterial.WHITE, 0, 0, ink(ink, off, 0), 0, .25 + .75 * lit, 0); }
    /** How much of the sun the flat side of the crescent gives back to who looks. */
    static double glint(double[] p, double[] n) { double ex = cx - p[0], ey = cy - p[1], ez = cz - p[2], el = Math.max(1e-6, Math.sqrt(ex * ex + ey * ey + ez * ez)), t = 2 * (ex * n[0] + ey * n[1] + ez * n[2]) / el, g = Math.max(0, (n[0] * t - ex / el) * sun.x + (n[1] * t - ey / el) * sun.y + (n[2] * t - ez / el) * sun.z); return beam * Math.pow(g, 18); }
    private static void chain(Body b, double now, boolean eyes) {
        var c = b.chain; var at = c.at; if (c.out < .05 || Double.isNaN(b.born)) return; double lit = Math.max(.28, SealedArts.light(mc, at[4][0], at[4][1] + .3, at[4][2])); int last = CrescentChain.NODES - 2;
        for (int i = 0; i < last; i++) { double shown = clamp(c.out - i); if (shown < .2) continue; double[] p = at[i], q = at[i + 1]; double x = (p[0] + q[0]) / 2, y = (p[1] + q[1]) / 2, z = (p[2] + q[2]) / 2, off = away(x, y, z); if (off < (eyes ? .22 : .12)) continue; double l = CrescentChain.PITCH * 1.46 * c.size;
            across(q[0] - p[0], q[1] - p[1], q[2] - p[2], b.stand[3] * .8 + b.stand[5] * .6, .05, b.stand[4] * .8 + b.stand[6] * .6); int s = i % 2 == 0 ? 3 : 6, o = 9 - s; at(x, y, z); axes(W[0] * l, W[1] * l, W[2] * l, W[s] * l, W[s + 1] * l, W[s + 2] * l, W[o] * l, W[o + 1] * l, W[o + 2] * l); steel(LINK, .04 * (chance(i * 3L) - .5), lit, .0055, off); }
        double[] p = at[last], q = at[last + 1]; double shown = clamp(c.out / 2), off = away(p[0], p[1], p[2]); if (off < (eyes ? .35 : .15)) return; double dx = q[0] - p[0], dy = q[1] - p[1], dz = q[2] - p[2], l = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz)); dx /= l; dy /= l; dz /= l;
        // Its flat side is to the front and turns a little, as what hangs from a chain does; on the ground it lies on it.
        double flat = 1 - Math.abs(dy), turn = still ? .35 : .35 + .55 * Math.sin(now * .027 + b.id), fx = b.stand[5] * Math.cos(turn) + b.stand[3] * Math.sin(turn), fz = b.stand[6] * Math.cos(turn) + b.stand[4] * Math.sin(turn); double nx = fx * (1 - flat), ny = flat, nz = fz * (1 - flat), d = nx * dx + ny * dy + nz * dz; nx -= dx * d; ny -= dy * d; nz -= dz * d; d = Math.sqrt(nx * nx + ny * ny + nz * nz); if (d < 1e-3) { nx = b.stand[3]; ny = 0; nz = b.stand[4]; d = 1; } nx /= d; ny /= d; nz /= d;
        double w = CrescentChain.WIDE * shown * c.size, shine = glint(p, new double[]{nx, ny, nz});
        at(p[0], p[1], p[2]); axes(dx * w, dy * w, dz * w, nx * w, ny * w, nz * w, (dy * nz - dz * ny) * w, (dz * nx - dx * nz) * w, (dx * ny - dy * nx) * w); steel(MOON, .45 * shine, Math.min(1, lit + .25 * shine), .0085, off); if (shine > .5 && !still && !far) sparkle(p[0] + dx * w * .3, p[1] + dy * w * .3, p[2] + dz * w * .3, .30, (shine - .5) * 1.2);
    }

    // ---- what its cold does to the air ----
    /** A point of the blade, 0 at the guard and 1 at its tip. */
    private static void on(Body b, double u, double[] to) { for (int k = 0; k < 3; k++) to[k] = b.blade[k] + b.blade[3 + k] * b.length * u; }
    private static void cold(Body b, double now, boolean eyes) {
        if (!still) { double a = (now + b.id * 17) % 78; if (a < 11) { on(b, a / 11, D); sparkle(D[0], D[1], D[2], .24, .75 * Math.sin(Math.PI * a / 11)); } } // a light runs along the steel now and then
        if (few() || still || eyes) return; for (int i = 0; i < 7; i++) { double life = 34 + 20 * chance(i * 3L), at = now + life * chance(i * 5L), a = at % life; long turn = (long) Math.floor(at / life) * 31 + i; double f = a / life; on(b, .1 + .9 * chance(turn), D); double x = D[0] + .30 * (chance(turn + 1) - .5), z = D[2] + .30 * (chance(turn + 2) - .5), y = D[1] - .62 * f, s = (.035 + .055 * chance(turn + 3)) * Math.min(1, Math.min(a / 5, (life - a) / 7)); spike(SPLINT[i & 3], x, y, z, Math.sin(now * .09 + i), .5, Math.cos(now * .09 + i), s, s * .30, .5, now * .12 + i, .95, .35, 0, 40 + i, 0); } // needles of frost, falling
    }
    /** Where the blade went by the air is ice for a moment: a row of crystals, thrown a little outward, that stands still, cracks and falls. */
    private static void marks(Body b, double now, boolean eyes) {
        double old = near; near = eyes ? 1.15 : .5; for (var m : b.marks) { double a = now - m.at; if (a < 0 || a > 26) continue; int sd = m.seed; double r = chance(sd * 11L), g = out(a / 1.5) * (1 + .22 * Math.sin(Math.PI * clamp((a - .8) / 2.4))), stay = 8 + 5 * r, gone = smooth(phase(a, stay, stay + 9)), fall = Math.max(0, a - stay + 2), y = -.011 * fall * fall, flash = .95 * Math.exp(-a / 2.4), size = (eyes ? .55 : 1) * (.20 + .34 * Math.pow(chance(sd * 5L), 1.5)), by = .010 * a * (1 - .5 * a / 26); if (gone >= 1) continue;
            for (int j = 0, n = far || few() ? 1 : 3; j < n; j++) { double k = j == 0 ? 1 : .55 - .1 * j, sx = chance(sd * 13L + j) - .5, sy = chance(sd * 15L + j) - .5, sz = chance(sd * 17L + j) - .5, o = j == 0 ? .1 : .18; spike(CRYSTAL[(sd + j) & 3], m.p[0] + m.out[0] * by + sx * o, m.p[1] + m.out[1] * by + sy * o + y, m.p[2] + m.out[2] * by + sz * o, m.out[0] * .9 - m.way[0] * .55 + sx * 1.3, m.out[1] * .9 - m.way[1] * .55 + sy * 1.3, m.out[2] * .9 - m.way[2] * .55 + sz * 1.3, size * k * g, size * k * (.17 + .08 * chance(sd * 19L + j)), .40, sd + j, .16 + .42 * chance(sd * 21L + j), flash, gone * 1.05, sd + j, .008); }
            if (!far && !few() && sd % 3 == 0) { double v = .055 * (1 - Math.exp(-a * .2)) / .2, q = now * .09 + sd, l = .10 + .09 * r, x = m.p[0] + m.way[0] * v + m.out[0] * v * .6, yy = m.p[1] + m.way[1] * v + m.out[1] * v * .6 - .006 * a * a, z = m.p[2] + m.way[2] * v + m.out[2] * v * .6, off = away(x, yy, z); if (off > near) { across(Math.sin(q), .6, Math.cos(q), .3, .2, 1); l *= 1 - gone; at(x, yy, z); axes(W[0] * l, W[1] * l, W[2] * l, W[3] * l, W[4] * l, W[5] * l, W[6] * l, W[7] * l, W[8] * l); ice(LOOSE[sd % 3], SHARD, -.05, flash * .7, 0, sd, .006, off); } }
        } near = old;
    }
    private static final Rail LINE = new Rail(); private static final double[][] P = new double[11][3];
    /** A ribbon of cold air along the places in P, {@code n} of them, always flat to who looks. */
    private static void ribbon(int n, double from, double to, double left, int seed, double lit) {
        if (left < .03) return; LINE.clear(); for (int i = 0; i < n; i++) { double[] a = P[Math.max(0, i - 1)], c = P[Math.min(n - 1, i + 1)], p = P[i]; across(c[0] - a[0], c[1] - a[1], c[2] - a[2], cx - p[0], cy - p[1], cz - p[2]); double w = from + (to - from) * i / (n - 1); LINE.add(p[0], p[1], p[2], w, w, 1, W[6], W[7], W[8], W[3], W[4], W[5]); } KidoMaterial.along(LINE); put(VEIL, DUST, FROST, .92 - .84 * left, seed * .37 - time * .006, 0, 0, lit, 0);
    }
    /** Apart from the steel and the ice: it takes the light of the place and gives none. */
    static void air(Body b, double now) {
        double off = away(b.stand[0], b.stand[1] + 1, b.stand[2]); if (few() || off > 40) return; double lit = .42 + .58 * (1 - night); far = false; near = 0;
        if (now - b.held < 1.6 && !Double.isNaN(b.born) && Double.isNaN(b.ended) && now - b.born > 6) for (int i = 0, n = still ? 1 : 4; i < n; i++) {
            double life = 40 + 22 * chance(i * 3L + 1), at = now + life * (i + .5 * chance(i * 5L)) / n, a = at % life, f = a / life; long turn = (long) Math.floor(at / life) * 13 + i; double u = .18 + .74 * chance(turn), an = 6.2832 * chance(turn + 3), side = Math.cos(an), fore = Math.sin(an), l = (.45 + .75 * chance(turn + 5)) * out(f * 1.6), low = -.55 - .5 * chance(turn + 7); on(b, u, D); if (b.eyes) l *= .45;
            double hx = b.stand[3] * side + b.stand[5] * fore, hz = b.stand[4] * side + b.stand[6] * fore; for (int k = 0; k < 11; k++) { double s = k / 10.0, wave = (.03 + .10 * s) * Math.sin(s * 6.5 - now * .11 + turn), h = s * l * (1 - .35 * s); P[k][0] = D[0] + hx * h - hz * wave; P[k][1] = D[1] + low * l * s * s + .04 * Math.sin(s * 5 - now * .09) * s + .10 * l * s; P[k][2] = D[2] + hz * h + hx * wave; }
            ribbon(11, b.eyes ? .012 : .022, (b.eyes ? .05 : .085) + .04 * f, .80 * Math.sin(Math.PI * Math.pow(f, .7)), (int) turn, lit); }
        int k = 0; for (var m : b.marks) { double a = now - m.at; if (a < 0 || a > 16 || m.seed % 2 != 0 || still && k++ % 2 == 0) continue; double f = a / 16; puff(m.p[0] - m.way[0] * .2 * f, m.p[1] - m.way[1] * .2 * f - .20 * f, m.p[2] - m.way[2] * .2 * f, .24 + .42 * f, .18 + .30 * f, (b.eyes ? .30 : .52) * Math.min(1, a / 1.5) * (1 - f), m.seed, lit); }
        if (!b.eyes && !Double.isNaN(b.born) && Double.isNaN(b.ended)) for (int i = 0; i < (still ? 2 : 5); i++) { double life = 50 + 26 * chance(i * 7L), at = now + life * chance(i * 9L), a = at % life, f = a / life, an = 6.2832 * chance((long) Math.floor(at / life) * 7 + i), r = .25 + .75 * f; puff(b.stand[0] + Math.cos(an) * r, b.stand[1] + .10, b.stand[2] + Math.sin(an) * r, .36 + .34 * f, .15 + .10 * f, .22 * Math.min(1, a / 10) * (1 - f), i + 20, lit); }
    }
}
