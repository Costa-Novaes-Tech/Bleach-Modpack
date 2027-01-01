package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.kido.DaigurenBody.Body;
import com.bleachmod.client.kido.IceBrush.Spine;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.common.visual.*;
import net.minecraft.client.*;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import java.lang.Math;
import static com.bleachmod.client.kido.IceBrush.*;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.client.kido.SteelArts.out;
import static com.bleachmod.common.visual.IceDragonPath.*;

/**
 * What he wears in the Bankai: a small body inside a dragon. The form is that of ch. 170, 208, 209 and 234 (and ep. 60, 104, 120); the finish, the colour and the light are those of the anime of today: bundles of long uneven crystals, deep blue in the shade and almost white at their edges, with cracks and stains inside.
 * Two wings like a mantle, each a thick bone with bundles of crystal under it; the neck of the dragon down the arm of the sword, with the sword in its mouth and a bunch of crystals that opens from the guard; a tail that rises in a ring behind him; a claw, a collar, loose crystals in the air, and three flowers of four violet petals that count what the form has left.
 * Everything hangs from the body as it was posed and drawn ({@link DaigurenBody}), and what hangs comes after it. Shapes are in blocks: x out to that side, y ahead, z up.
 */
final class DaigurenShow {
    private static final KidoMesh[] PLUME = KidoMesh.of("bk_plume", 7), COVER = KidoMesh.of("bk_cover", 5); private static final KidoMesh BONE = KidoMesh.of("bk_bone"), PETALS = KidoMesh.of("bk_petal"), SLIT = KidoMesh.of("bk_slit"), SPEAR = KidoMesh.of("bk_spear"); private static final KidoMesh[] LOOSE = KidoMesh.of("bk_shard", 3);
    private static final double FAR = 34; static final double NOTHING = 120;
    private DaigurenShow() { }

    private static Minecraft mc; private static boolean still; private static double cx, cy, cz, night; private static final Vector3d sun = new Vector3d(); private static double day;
    static void begin(Minecraft game, Vec3 cam, double now, float partial) {
        mc = game; cx = cam.x; cy = cam.y; cz = cam.z; still = VisualComfort.reducedMotion(); time = now; add = 0; bare = false; night = 1 - SealedArts.light(mc, cx, cy, cz); white = .35 + .65 * VisualComfort.flash(); pinch = along = bendX = bendY = bendZ = 0; open = false; near = 0;
        double a = mc.level.getSunAngle(partial); sun.set(-Math.sin(a), Math.cos(a), 0); day = clamp(sun.y * 5 + .55) * (1 - .9 * mc.level.getRainLevel(partial));
    }
    static double night() { return night; }

    // ---- the wing ----
    private static final double[] A = new double[3], B = new double[3], N = new double[3], D = new double[3]; private static final Rail RAIL = new Rail(); private static final DaigurenShape.Feather F = new DaigurenShape.Feather();
    /** Where each blade is: {@link DaigurenShape}. Here is only what it is made of. {@code side}: 1 the right one, -1 the left. {@code grown}: ticks since it began to come out. */
    private static void wing(Body b, int side, double grown) {
        var w = b.wing(side); var H = w.over; var Z = w.up; var ahead = w.ahead; var C = w.bone; int last = DaigurenShape.SEGMENTS; double through = through(C[12]), bone = smooth(phase(grown, 0, 6));
        for (int k = 0; k < DaigurenShape.ROWS.length; k++) { var row = DaigurenShape.ROWS[k]; if ((far || veil > 0) && k == 2) continue; /* who looks over his own shoulder never sees their front */ for (int i = 0, many = DaigurenShape.Wing.many(k, far); i < many; i++) { if (!w.feather(b, k, i, far, grown, still ? Double.NaN : time, F)) continue;
            var at = F.at; var d = F.way; double l = F.length, off = away(at[0], at[1], at[2]); if (near > 0 && (off < near || away(at[0] + d[0] * l * .5, at[1] + d[1] * l * .5, at[2] + d[2] * l * .5) < near)) continue;
            int sd = F.seed; double u = F.along, late = 1.15 * Math.exp(-Math.max(0, grown - (7 + 8 * u)) / 4.5), heat = row.heat() + .40 * (chance(sd + 5) - .5) + .34 * Math.exp(-u * 7) + .34 * through; // light comes from behind his back, and each bundle has a depth of its own
            at(at[0], at[1], at[2]); axes(d[0] * l, d[1] * l, d[2] * l, F.face[0] * DaigurenShape.THICK, F.face[1] * DaigurenShape.THICK, F.face[2] * DaigurenShape.THICK, F.wide[0] * F.half, F.wide[1] * F.half, F.wide[2] * F.half);
            ice(row.kind() == 0 ? PLUME[(sd * 5 + i) % 7] : COVER[(sd * 3 + i) % 5], SHARD, heat, Math.min(1, late + .22 * through * (row.kind() == 0 ? 1 : .5)), 0, chance(sd * 7L) * 60, k == 0 ? .009 : 0, Math.max(0, off - l * .4)); // the short ones over them are told apart by their lit edges if (b.keeps) b.keep(at, d, l, F.half);
        } }
        // The bone itself, and the splinters along its upper edge.
        RAIL.clear(); int grownTo = Math.max(2, (int) Math.ceil(last * bone)); double lit = Math.min(white, .85 * Math.exp(-Math.max(0, grown - 5) / 4) + .10 * through); for (int i = 0; i < grownTo; i++) { double[] e = C[Math.max(0, i - 1)], f = C[Math.min(last - 1, i + 1)]; double tx = f[0] - e[0], ty = f[1] - e[1], tz = f[2] - e[2], tl = Math.max(1e-6, Math.sqrt(tx * tx + ty * ty + tz * tz)); double ux = (ahead[1] * tz - ahead[2] * ty) / tl, uy = (ahead[2] * tx - ahead[0] * tz) / tl, uz = (ahead[0] * ty - ahead[1] * tx) / tl; if (ux * Z[0] + uy * Z[1] + uz * Z[2] + .4 * (ux * H[0] + uy * H[1] + uz * H[2]) < 0) { ux = -ux; uy = -uy; uz = -uz; } double t = w.at[i], thick = (.285 - .190 * Math.pow(t, .8) + .050 * Math.exp(-Math.pow((t - .46) / .08, 2))) * (i < grownTo - 1 ? 1 : .25); RAIL.add(C[i][0], C[i][1], C[i][2], thick, thick * .92, 1, ux, uy, uz, ahead[0], ahead[1], ahead[2]); RAIL.lit[RAIL.n - 1] = (float) lit; }
        KidoMaterial.along(RAIL); if (near <= 0 || away(C[6][0], C[6][1], C[6][2]) > near + .6) { put(BONE, ICE, SHARD, 0, time / 4, 0, .16, 0, 0); if (!far) put(BONE, INK, SHARD, 0, 0, .014, 0, 1, 0); }
        for (int i = 0, many = far ? 4 : 9; i < many; i++) { double u = .03 + .92 * Math.pow((i + .6 * chance(i * 3L + 1)) / many, 1.25); if (u > bone) break; w.along(u, A); w.along(Math.min(1, u + .03), B); double tx = B[0] - A[0], ty = B[1] - A[1], tz = B[2] - A[2], tl = Math.max(1e-6, Math.sqrt(tx * tx + ty * ty + tz * tz)); tx /= tl; ty /= tl; tz /= tl; double ux = ahead[1] * tz - ahead[2] * ty, uy = ahead[2] * tx - ahead[0] * tz, uz = ahead[0] * ty - ahead[1] * tx, g = ux * Z[0] + uy * Z[1] + uz * Z[2] + .4 * (ux * H[0] + uy * H[1] + uz * H[2]) < 0 ? -1 : 1, up = .16 + .26 * chance(i * 5L + 2), aside = .5 * (chance(i * 7L) - .5), thick = .22 - .14 * u;
            spike(CRYSTAL[(i + side + 1) & 3], A[0] + ux * g * thick, A[1] + uy * g * thick, A[2] + uz * g * thick, tx + ux * g * up + ahead[0] * aside, ty + uy * g * up + ahead[1] * aside, tz + uz * g * up + ahead[2] * aside, (.30 + .50 * chance(i * 9L)) * (1.25 - .55 * u), .085 + .04 * chance(i * 11L), .16, i * .7, .60, lit, 0, i + 40 + side * 20, .008); }
    }
    /** How much of the low sun comes through the ice there to who looks: it lights up against it, as thick glass does. */
    private static double through(double[] p) { double x = p[0] - cx, y = p[1] - cy, z = p[2] - cz, l = Math.max(.01, Math.sqrt(x * x + y * y + z * z)), d = (x * sun.x + y * sun.y + z * sun.z) / l; return d <= 0 ? 0 : day * d * d * d * (1 - clamp(sun.y - .55)); }

    // ---- the tail ----
    private static final Spine LINE = new Spine();
    private static void tail(Body b, double grown, double strike) {
        double g = smooth(phase(grown, 1, 13)); if (g <= .03) return; LINE.clear(); int many = far ? 24 : Spine.MOST; double heavy = DaigurenShape.heavy(strike), flare = strike < 0 ? 0 : Math.exp(-Math.pow((strike - 12.6) / 2.4, 2));
        for (int i = 0; i < many; i++) { double u = i / (many - 1.0); DaigurenShape.spine(b.node, u * g, A); LINE.add(A[0], A[1], A[2], DaigurenShape.radius(u, heavy) * (.4 + .6 * g), Math.min(1, .9 * Math.exp(-Math.max(0, grown - 6 - 6 * u) / 4) + .55 * flare * u)); }
        LINE.close(b.back[0], b.back[1], b.back[2]); double f = near; if (near < 1) near = .35; bare = false; for (int i = 0; i < LINE.n && near > 1; i += 2) bare |= away(LINE.p[i][0], LINE.p[i][1], LINE.p[i][2]) < 1.9; add = .16; serpent(LINE, .86 * (1 + .25 * heavy), 6, .40 * (1 + .35 * heavy), .02, 5, 0); add = 0;
        LINE.at(LINE.length, Q); double l = (.86 + .35 * heavy) * g; at(Q[0] - Q[3] * .10, Q[1] - Q[4] * .10, Q[2] - Q[5] * .10); axes(Q[3] * l, Q[4] * l, Q[5] * l, Q[6] * l * .62, Q[7] * l * .62, Q[8] * l * .62, Q[9] * l * .62, Q[10] * l * .62, Q[11] * l * .62); ice(SPEAR, SHARD, .12, .9 * Math.exp(-Math.max(0, grown - 14) / 4) + .6 * flare, 0, 3, .011, away(Q[0], Q[1], Q[2])); near = f; bare = false;
        if (b.keeps) for (int i = 2; i < many; i += 2) { System.arraycopy(LINE.p[i], 0, A, 0, 3); System.arraycopy(LINE.t[i], 0, D, 0, 3); b.keep(A, D, .5, .11); }
    }
    private static final double[] Q = new double[14];

    // ---- arms, collar, feet ----
    /** The neck of the dragon comes down from the shoulder; its head closes over the hand, and the star of the guard is whole before its mouth (ch. 170, 234; ep. 120; the anime of today). */
    private static void arm(Body b, double grown, boolean mine) {
        double g = smooth(phase(grown, -2, 3)), flash = .9 * Math.exp(-Math.max(0, grown) / 5), size = .45 * g; if (g <= .05) return; var w = b.blade;
        if (mine) { // only the sword is drawn there: the arm comes to it from his shoulder, under his eyes
            size *= .64; double r0 = b.stand[3] * b.hand, r1 = b.stand[4] * b.hand, eye = mc.getCameraEntity() == null ? 1.62 : mc.getCameraEntity().getEyeHeight(); B[0] = b.stand[0] + r0 * .40 - b.stand[5] * .05; B[1] = b.stand[1] + eye - .52; B[2] = b.stand[2] + r1 * .40 - b.stand[6] * .05; for (int k = 0; k < 3; k++) A[k] = w[k] - w[3 + k] * .34 + (B[k] - w[k]) * .12; N[0] = r0; N[1] = .6; N[2] = r1; neck(b, g, flash, size, .60, false); return;
        }
        b.part(b.main(), b.hand * -1, 9.4, 0, A); b.part(b.main(), b.hand * -1, -2.0, 0, B); b.direction(b.main(), b.hand * -.4, 0, 1, N); neck(b, g, flash, size, 1, true);
    }
    /** From the wrist in A to the shoulder in B, with its back to N, and the head at the blade. */
    private static void neck(Body b, double g, double flash, double size, double wide, boolean spikes) {
        var w = b.blade;
        // The head goes on along the forearm, as in ep. 120: the hand is in its mouth, and the star and the blade stay whole outside it.
        double grip = spikes ? .20 : .15, long_ = 0; for (int q = 0; q < 3; q++) { D[q] = A[q] - B[q]; long_ += D[q] * D[q]; } long_ = Math.sqrt(Math.max(1e-9, long_)); for (int q = 0; q < 3; q++) D[q] = D[q] / long_ * .95 + w[3 + q] * (spikes ? .06 : .30); long_ = Math.sqrt(Math.max(1e-9, D[0] * D[0] + D[1] * D[1] + D[2] * D[2])); double dx = D[0] / long_, dy = D[1] / long_, dz = D[2] / long_;
        double ux = .35 * w[3] + .15 * w[6], uy = 1 + .35 * w[4] + .15 * w[7], uz = .35 * w[5] + .15 * w[8] /* whatever the sword does, its brow is up */, d = ux * dx + uy * dy + uz * dz; ux -= dx * d; uy -= dy * d; uz -= dz * d; long_ = Math.sqrt(Math.max(1e-9, ux * ux + uy * uy + uz * uz)); ux /= long_; uy /= long_; uz /= long_; double x = dy * uz - dz * uy, y = dz * ux - dx * uz, z = dx * uy - dy * ux, nose = .97 * size - grip * .65, gx = w[0] - w[3] * grip, gy = w[1] - w[4] * grip, gz = w[2] - w[5] * grip; if (spikes) { gx = A[0] + dx * .05; gy = A[1] + dy * .05; gz = A[2] + dz * .05; } double lift = (spikes ? .04 : -.06) * size; // where his forearm would be: it is not drawn (DaigurenBody)
        SKULLED.set(x * size, y * size, z * size, 0, dx * size, dy * size, dz * size, 0, ux * size, uy * size, uz * size, 0, gx - dx * nose + ux * lift, gy - dy * nose + uy * lift, gz - dz * nose + uz * lift, 1);
        head(SKULLED, .42 + .05 * Math.sin(time * .11), flash, .46, 1, .012, 11);
        LINE.clear(); double back = nose + (spikes ? .26 : .46) * size; /* it begins inside the nape */ double[] nape = {gx - dx * back, gy - dy * back, gz - dz * back}; for (int i = 0; i < 14; i++) { double u = i / 13.0; for (int q = 0; q < 3; q++) D[q] = nape[q] * (1 - u) + (B[q] - (spikes ? (q == 0 ? dx : q == 1 ? dy : dz) * .07 : 0)) * u; LINE.add(D[0], D[1], D[2], (.195 + .045 * u) * wide * (i == 0 || i == 13 ? .30 : 1), flash); }
        LINE.close(N[0], N[1], N[2]); serpent(LINE, .62 * wide, spikes ? 1 : 5, .34 * wide, .01, 9, 0); bouquet(w, dx, dy, dz, size, flash); if (!spikes) return;
        for (int i = 0, n = far ? 4 : 9; i < n; i++) { double u = .50 + .48 * i / n, a = 2.4 * i, c = Math.cos(a), sn = Math.sin(a), l = (.30 + .34 * chance(i * 7L)) * (.8 + .5 * u) * g; LINE.at(LINE.length * u, Q); for (int k = 0; k < 3; k++) N[k] = Q[6 + k] * c + Q[9 + k] * sn; // a sleeve of broken ice, that points to his shoulder
            spike(CRYSTAL[i & 3], Q[0] + N[0] * .10, Q[1] + N[1] * .10, Q[2] + N[2] * .10, Q[3] * 1.15 + N[0] * .55, Q[4] * 1.15 + N[1] * .55, Q[5] * 1.15 + N[2] * .55, l, .075 + .05 * chance(i * 3L), .22, i, .62 - .4 * chance(i * 5L), flash, 0, 420 + i, .007); }
    }
    /** Crystals that are born at the star of the guard and open back over his hand and up his arm, uneven, as a bunch of flowers (the anime of today). */
    private static void bouquet(double[] w, double dx, double dy, double dz, double size, double flash) {
        double sx = w[4] * dz - w[5] * dy, sy = w[5] * dx - w[3] * dz, sz = w[3] * dy - w[4] * dx, m = 1 / Math.max(.2, Math.sqrt(sx * sx + sy * sy + sz * sz)); for (int i = 0; i < (far ? 4 : 10); i++) { double side = i % 2 == 0 ? 1 : -1, c = side * m * (1.15 + .9 * chance(i * 3L + 2)), l = (.42 + .50 * chance(i * 5L + 1)) * size, low = -.25 + 1.0 * (i / 2) / 4; // a fan to both sides of the star, and under it: the face of the dragon stays free
            spike(CRYSTAL[i & 3], w[0] - w[3] * .04 + sx * side * m * .06, w[1] - w[4] * .04 + sy * side * m * .06, w[2] - w[5] * .04 + sz * side * m * .06, -dx * .8 - w[3] * low + sx * c, -dy * .8 - w[4] * low + sy * c, -dz * .8 - w[5] * low + sz * c, l, l * (.15 + .07 * chance(i * 9L)), 0, i, .62, flash, 0, 440 + i, .006); }
    }
    private static final Matrix4d SKULLED = new Matrix4d(); private static final Body HAND = new Body(-1);
    /** In the space of the hand: the camera is at the origin and looks along -z. Guard, way and back of the blade as it is about to be drawn. */
    static void hand(Vector3f guard, Vector3f way, Vector3f back, int side, double grown) {
        double g = smooth(phase(grown, -2, 3)); if (g <= .05) return; var w = HAND.blade; w[0] = guard.x; w[1] = guard.y; w[2] = guard.z; w[3] = way.x; w[4] = way.y; w[5] = way.z; double ux = back.x - side * .12, uy = back.y + .38, uz = back.z + .30, d = ux * way.x + uy * way.y + uz * way.z; ux -= way.x * d; uy -= way.y * d; uz -= way.z * d; d = Math.max(1e-6, Math.sqrt(ux * ux + uy * uy + uz * uz)); w[6] = ux / d; w[7] = uy / d; w[8] = uz / d; /* turned a little to him, so that he sees an eye */ far = false; near = 0; bare = false; add = 0; HAND.hand = side; double size = .29 * g;
        B[0] = side * .80; B[1] = -1.05; B[2] = -.05; for (int k = 0; k < 3; k++) A[k] = w[k] - w[3 + k] * .30 + (B[k] - w[k]) * .16; N[0] = side * .5; N[1] = .8; N[2] = .2; neck(HAND, g, .9 * Math.exp(-Math.max(0, grown) / 5), size, .50, false);
    }
    /** The other hand: a claw over the hand, and ice up to the elbow. */
    private static void claw(Body b, double grown) {
        double g = smooth(phase(grown, 2, 8)), flash = .9 * Math.exp(-Math.max(0, grown - 3) / 5); if (g <= .05) return; int s = -b.hand; LINE.clear(); for (int i = 0; i < 7; i++) { double u = i / 6.0; b.part(b.other(), s * -1, 10.2 - 5.2 * u * g, 0, A); LINE.add(A[0], A[1], A[2], (.175 + .045 * u) * (i == 0 || i == 6 ? .30 : 1), flash); } b.direction(b.other(), s * -.5, 0, -1, N); LINE.close(N[0], N[1], N[2]); serpent(LINE, .60, 1, .22, .0, 31, 0);
        for (int i = 0; i < 5; i++) { double fx = s * -1 + (i < 4 ? (i - 1.5) * 1.05 : s * 2.1), fz = i < 4 ? -1.5 : -.6; b.part(b.other(), fx, 9.6, fz, A); b.direction(b.other(), (i - 1.5) * .10, 1, -.42, D); spike(BLADE[i & 1], A[0], A[1], A[2], D[0], D[1], D[2], (i < 4 ? .40 : .28) * g, .050, .16, i, 1, flash, 0, 80 + i, .008); }
        for (int i = 0; i < (far ? 4 : 11); i++) { double a = 2.4 * i, c = Math.cos(a), sn = Math.sin(a); b.part(b.other(), s * -1 + c * 1.9, 8.8 - i * .42, sn * 1.9, A); b.direction(b.other(), c * .6, -1.1, sn * .6, D); spike(CRYSTAL[i & 3], A[0], A[1], A[2], D[0], D[1], D[2], (.28 + .24 * chance(i * 5L)) * g, .080, .2, i, .62 - .4 * chance(i * 3L), flash, 0, 90 + i, .007); }
    }
    private static void collar(Body b, double grown) {
        double g = smooth(phase(grown, 1, 7)), flash = .9 * Math.exp(-Math.max(0, grown - 3) / 5); if (g <= .05) return; for (int i = 0, n = far ? 12 : 26; i < n; i++) {
            int s = i % 2 == 0 ? 1 : -1; double u = (i / 2) / (n / 2 - 1.0), x = s * (2.5 + 4.6 * u + .5 * chance(i)), z = 2.4 - 3.6 * chance(i * 3L) * (1 - .25 * u); b.part(b.torso, x, .2 + 1.1 * u, z, A); b.direction(b.torso, s * (.35 + .95 * u), -1.05 + .55 * u, z > 0 ? .55 : -.35, D); spike(i % 3 == 0 ? BLADE[i / 2 & 1] : SPLINT[i & 3], A[0], A[1], A[2], D[0], D[1], D[2], (.42 + .40 * chance(i * 7L)) * (z > 0 ? 1.15 : .60) * g, .082, .22, i, chance(i * 11L) > .4 ? .94 : .60, flash, 0, 300 + i, .008);
        }
        for (int i = 0; i < 6 && !far; i++) { int s = i % 2 == 0 ? 1 : -1, k = i / 2; b.part(b.torso, s * (1.5 + 1.9 * k), .4 + .5 * k, 2.3, A); b.direction(b.torso, s * (.30 + .42 * k), -1, .75, D); spike(CRYSTAL[(i + 1) & 3], A[0], A[1], A[2], D[0], D[1], D[2], (.78 - .12 * k + .18 * chance(i * 5L)) * g, .095, .14, i, .62, flash, 0, 320 + i, .008); } // the great ones behind his neck
        for (int i = 0; i < 5; i++) { double v = .8 + i * 2.2; b.part(b.torso, 0, v, 2.1, A); b.direction(b.torso, 0, -.65, 1, D); spike(BLADE[i & 1], A[0], A[1], A[2], D[0], D[1], D[2], (.34 - .03 * i) * g, .06, .2, 0, .8, flash, 0, 340 + i, .008); } // along the spine
    }
    private static void feet(Body b, double grown) {
        double g = smooth(phase(grown, 2, 8)), flash = .8 * Math.exp(-Math.max(0, grown - 3) / 5); if (g <= .05 || far) return; for (int s = -1; s < 2; s += 2) { var leg = s > 0 ? b.legR : b.legL;
            for (int i = 0; i < 3; i++) { b.part(leg, (i - 1) * 1.35, 11.4, -1.7, A); b.direction(leg, (i - 1) * .25, .10, -1, D); spike(BLADE[i & 1], A[0], A[1], A[2], D[0], D[1], D[2], .25 * g, .052, .2, i, .95, flash, 0, 360 + i + s, .007); }
            for (int i = 0; i < 7; i++) { double a = 6.2832 * i / 7; b.part(leg, Math.sin(a) * 2.05, 10.6 - 2.2 * chance(i * 3L + s), Math.cos(a) * 2.05, A); b.direction(leg, Math.sin(a) * .42, -1, Math.cos(a) * .42, D); spike(SPLINT[i & 3], A[0], A[1], A[2], D[0], D[1], D[2], (.20 + .18 * chance(i * 5L + s)) * g, .050, .25, i, .72 + .25 * chance(i), flash, 0, 370 + i + s, .007); }
        }
    }

    // ---- the flowers ----
    /** Where they float: one over his head, two higher at his sides, all behind him. */
    private static final double[][] FLOWERS = {{0, -1.05, 3.30, 1}, {1.72, -1.55, 4.16, .88}, {-1.72, -1.55, 4.16, .88}};
    /** They go from the last one; the one over his head is the last to go, petal by petal (ch. 208, 670; ep. 120). */
    private static void flowers(Body b, double grown) {
        var f = b.stand; for (int i = 0; i < 3; i++) { var q = FLOWERS[i]; double born = grown - 30 - 15 * i; if (born <= 0) continue; double k = q[3], bob = still ? 0 : .045 * Math.sin(time * .07 + i * 2); double x = f[0] + f[3] * q[0] + f[5] * q[1], y = f[1] + q[2] + bob, z = f[2] + f[4] * q[0] + f[6] * q[1], turn = still ? 0 : .05 * Math.sin(time * .031 + i * 2), tilt = -.12 + (still ? 0 : .07 * Math.sin(time * .041 + i)); double rx = f[3] * Math.cos(turn) + f[5] * Math.sin(turn), rz = f[4] * Math.cos(turn) + f[6] * Math.sin(turn), fx = -rz, fz = rx; double left = 0, off = away(x, y, z); if (fx * f[5] + fz * f[6] < 0) { fx = -fx; fz = -fz; }
            double nx = fx * Math.cos(tilt), ny = Math.sin(tilt), nz = fz * Math.cos(tilt), vx = -fx * ny, vy = Math.cos(tilt), vz = -fz * ny; // v: up, leaning
            for (int j = 0; j < 4; j++) { double gone = b.gone[i * 4 + j], g = out((born - j * 2.5) / 6); if (g <= 0 || gone >= 1) continue; left++; double a = Math.PI / 2 * j + (still ? 0 : .03 * Math.sin(time * .05 + j)), ca = Math.cos(a), sa = Math.sin(a), ux = vx * ca + rx * sa, uy = vy * ca, uz = vz * ca + rz * sa, sx = rx * ca - vx * sa, sy = -vy * sa, sz = rz * ca - vz * sa, r = .66 * k * (.3 + .7 * g), fall = gone * gone * .5;
                at(x + ux * .02, y + uy * .02 - fall, z + uz * .02); axes(ux * r, uy * r, uz * r, nx * r, ny * r, nz * r, sx * r, sy * r, sz * r); ice(PETALS, PETAL, .04, .8 * (1 - g) + .7 * Math.exp(-Math.pow((gone - .12) / .10, 2)), gone * 1.1, i * 9 + j * 5, .013, off); if (gone < .1) { open = true; put(SLIT, ICE, ICY_INK, 0, 0, 0, 0, 0, 0); open = false; }
                if (gone > 0) for (int e = 0; e < 5; e++) { double h = .35 + .55 * chance(e * 3L + j), side = .5 * (chance(e * 5L + i) - .5), d = gone * 12; spike(SPLINT[e & 3], x + ux * r * h + sx * side * r + nx * .02 * d * (chance(e) - .5), y + uy * r * h + sy * side * r - .012 * d * d * (.4 + chance(e * 7L)), z + uz * r * h + sz * side * r, sx + ux, sy + uy, sz + uz, .16 * (1 - gone), .035, .4, e + d * .2, .6, .5, 0, 900 + e, 0); } }
            if (left > 0) { double glow = (.16 + .30 * night) * left / 4; at(x, y, z); face(.95 * k, .95 * k, 0); open = true; put(STAIN, FLAT_HALO, PETAL, 0, 0, 0, 0, glow, 0); open = false; } }
    }

    // ---- the blow of the tail ----
    /** What it leaves: lines of ice that fly along its way, points that stand up on the ground where its end passed, and the ice on whom it met. They stay where they were born. */
    static final int RING = 30; /** The blow and all it left are over after these ticks. */ static final double LEFT = 66;
    private static double ringAngle(int i) { return -150 + 275 * (i + .5 * chance(i * 3L)) / (RING - 1); }
    private static void blow(Body b, double t) {
        if (t < 0 || t > LEFT) return; double f0 = -Math.sin(b.tailYaw), f1 = Math.cos(b.tailYaw), r0 = -f1 * b.hand, r1 = f0 * b.hand; boolean few = mc.options.particles().get() == ParticleStatus.MINIMAL;
        for (int i = 0; i < RING; i++) { // points on the ground
            double a = ringAngle(i), when = passed(a), d = t - when; if (d < 0) { b.ring[i][3] = 0; continue; } double an = Math.toRadians(a), s = Math.sin(an), c = Math.cos(an); var q = b.ring[i];
            if (q[3] == 0) { double r = DaigurenTail.REACH - .15 - 1.1 * chance(i * 7L); q[0] = b.stand[0] + (r0 * s + f0 * c) * r; q[2] = b.stand[2] + (r1 * s + f1 * c) * r; q[1] = SteelArts.floor(mc, q[0], b.stand[1], q[2]); q[3] = 1; } if (Double.isNaN(q[1])) continue;
            double tx = (r0 * c - f0 * s), tz = (r1 * c - f1 * s), g = out(d / 2.2) * (1 + .15 * Math.sin(Math.PI * clamp((d - 1) / 3))), gone = smooth(phase(d, 26 + 14 * chance(i * 9L), 40 + 14 * chance(i * 9L))), flash = .9 * Math.exp(-d / 2); if (gone >= 1) continue;
            for (int j = 0, n = few ? 1 : far ? 1 : 2 + i % 2; j < n; j++) { double h = (.34 + .62 * Math.pow(chance(i * 11L + j), 1.6)) * (j == 0 ? 1 : .6), ox = (chance(i * 13L + j) - .5) * .5 * j, oz = (chance(i * 15L + j) - .5) * .5 * j; spike(CRYSTAL[(i + j) & 1], q[0] + ox, q[1] - .03, q[2] + oz, tx * (.75 + .5 * chance(i * 17L + j)) + (chance(i * 19L + j) - .5) * .7, .9, tz * (.75 + .5 * chance(i * 17L + j)) + (chance(i * 21L + j) - .5) * .7, h * g, .085 + .05 * chance(i * 23L + j), 0, i, .70, flash, gone * 1.1, i * 3 + j + 700, .010); }
        }
        if (!few && !still) for (int i = 0; i < 34; i++) { // the lines of its way
            double a = -170 + 290 * (i + chance(i * 5L)) / 34, part = .55 + .5 * chance(i * 3L), d = t - DaigurenTail.passes(Math.max(DaigurenTail.FROM, Math.min(DaigurenTail.TO, a)), DaigurenTail.REACH * part) - .2; if (d < 0 || d > 6) continue; double an = Math.toRadians(a + 14 * (1 - Math.exp(-d / 2))), s = Math.sin(an), c = Math.cos(an), r = DaigurenTail.REACH * part * (1 + .02 * d), y = .55 + .75 * chance(i * 7L) + .02 * d, left = 1 - d / 6;
            spike(SPLINT[i & 3], b.stand[0] + (r0 * s + f0 * c) * r, b.stand[1] + y, b.stand[2] + (r1 * s + f1 * c) * r, r0 * c - f0 * s, .06 * (chance(i * 9L) - .4), r1 * c - f1 * s, (.55 + .9 * chance(i * 11L)) * (.4 + .6 * left), .030 * left + .002, .5, 0, .95, .85, 0, 800 + i, 0);
        }
        for (var q : b.bites) bite(q, time - q.at(), b.hand, few);
    }
    private static double passed(double angle) { double low = 0, high = DaigurenTail.ROUND + DaigurenTail.LATE; for (int i = 0; i < 18; i++) { double m = (low + high) / 2; if (DaigurenTail.angle(m, 1) < angle) low = m; else high = m; } return high; }
    private static void bite(DaigurenBody.Bite q, double a, int hand, boolean few) {
        if (a < 0 || a > 34) return; double x = q.x(), y = q.y(), z = q.z(); if (mc.level.getEntity(q.target()) instanceof net.minecraft.world.entity.LivingEntity e) { var at = e.getPosition(mc.getFrameTime()); x = at.x; y = at.y; z = at.z; } boolean own = mc.getCameraEntity() != null && mc.getCameraEntity().getId() == q.target() && mc.options.getCameraType().isFirstPerson() || DaigurenBody.through == q.target(); double size = Math.min(2, Math.max(.6, (q.tall() / 1.8 + q.wide() / .6) / 2)), middle = q.tall() * .48;
        if (!own) for (int i = 0; i < (far ? 4 : 8); i++) { double an = 6.2832 * i / 8 + chance(q.target() + i), c = Math.cos(an), s = Math.sin(an), h = middle + (chance(i * 3L + q.target()) - .5) * .5 * q.tall(), g = out(a / 1.4), gone = smooth(phase(a, 16 + 8 * chance(i * 5L), 26 + 8 * chance(i * 5L))); if (gone < 1) spike(CRYSTAL[i & 1], x + c * q.wide() * .42, y + h, z + s * q.wide() * .42, c, .25 + .5 * (chance(i * 7L) - .3), s, (.34 + .30 * chance(i * 9L)) * size * g, .078 * size, .05, i, .85, .9 * Math.exp(-a / 2), gone, 820 + i, .010); }
        if (!few && a < 15) for (int i = 0, n = far ? 8 : still ? 9 : 22; i < n; i++) { double life = 7 + 8 * chance(i * 15L); if (a > life) continue; double an = 6.2832 * chance(i * 17L), v = .07 + .24 * chance(i * 19L), g = (1 - Math.exp(-a * .28)) / .28, up = .02 + .20 * chance(i * 21L), c = Math.cos(an), s = Math.sin(an), py = y + middle + up * g - .014 * a * a; if (py < y + .04) py = y + .04; spike(SPLINT[i & 3], x + c * v * g, py, z + s * v * g, c * v, up - .028 * a, s * v, .16 + .26 * chance(i * 23L), .042 * (1 - Math.pow(a / life, 3)) + .001, .3, a * .3, .95, .8 * Math.exp(-a / 2.5), 0, 840 + i, .007); }
        if (!own && !still && a < 3.2) sparkle(x, y + middle, z, 1.15 * (1 - a / 3.6), .85 * (1 - a / 3.2));
    }

    // ---- the cold around him ----
    /** Apart from the ice: it takes the light of the place and gives none. Low by his feet, and where the tail passed. */
    static void air(Body b, double grown, double t, boolean mine) {
        if (mc.options.particles().get() == ParticleStatus.MINIMAL || away(b.stand[0], b.stand[1], b.stand[2]) > 48) return; double lit = .40 + .60 * (1 - night), k = clamp(grown / 20); int n = still ? 5 : 11;
        if (!mine) for (int i = 0; i < n; i++) { double life = 54 + 30 * chance(i * 3L), a = (time + life * chance(i * 5L)) % life, f = a / life, an = 6.2832 * chance(i * 7L + (long) Math.floor((time + life * chance(i * 5L)) / life) * 13), r = .35 + 1.9 * f; puff(b.stand[0] + Math.cos(an) * r, b.stand[1] + .14 + .10 * chance(i * 9L), b.stand[2] + Math.sin(an) * r, .55 + .7 * f, .26 + .22 * f, .36 * k * Math.min(1, a / 10) * (1 - f), i, lit); }
        if (t >= 0 && t < 40) { double f0 = -Math.sin(b.tailYaw), f1 = Math.cos(b.tailYaw), r0 = -f1 * b.hand, r1 = f0 * b.hand; for (int i = 0; i < (still ? 8 : 20); i++) { double an = -140 + 260 * i / 19.0, d = t - passed(an) + .4, life = 14 + 10 * chance(i * 3L); if (d <= 0 || d > life) continue; double f = d / life, q = Math.toRadians(an + 10 * f), s = Math.sin(q), c = Math.cos(q), r = 2.6 + 1.7 * chance(i * 5L) + .5 * f; puff(b.stand[0] + (r0 * s + f0 * c) * r, b.stand[1] + .45 + .5 * chance(i * 7L) - .2 * f, b.stand[2] + (r1 * s + f1 * c) * r, .6 + .9 * Math.sqrt(f), .4 + .5 * Math.sqrt(f), .62 * Math.min(1, d / 1.5) * (1 - f), i + 40, lit); } }
    }
    /** Loose crystals, big and small, that hang in the air around him and turn slowly (the anime of today). */
    private static void afloat(Body b, double grown) {
        if (far || grown < 14) return; int n = mc.options.particles().get() == ParticleStatus.MINIMAL ? 4 : 11; for (int i = 0; i < n; i++) { double g = out((grown - 14 - 2.5 * i) / 10); if (g <= 0) continue; double a = 6.2832 * i * .381966 + (still ? 0 : time * .0045 * (i % 2 == 0 ? 1 : -.7)), r = 1.7 + 2.3 * chance(i * 3L), y = .45 + 3.1 * chance(i * 5L + 1) + (still ? 0 : .12 * Math.sin(time * .045 + i * 2)), l = (i % 4 == 0 ? .52 : .17) + .22 * Math.pow(chance(i * 7L), 2); double x = b.stand[0] + Math.sin(a) * r, z = b.stand[2] + Math.cos(a) * r, turn = still ? i : time * .012 * (1 + chance(i * 9L)) + i; double off = away(x, b.stand[1] + y, z); if (off < (veil > 0 ? 3.4 : 1.6)) continue; // none right before the eyes of who plays
            across(Math.sin(turn) * .45, 1, Math.cos(turn) * .45, 1, 0, .2); l *= g; at(x, b.stand[1] + y, z); axes(W[0] * l, W[1] * l, W[2] * l, W[3] * l, W[4] * l, W[5] * l, W[6] * l, W[7] * l, W[8] * l); ice(LOOSE[i % 3], SHARD, .06 * (i % 3), 0, 0, i * 7, .008, off); }
    }
    /** Needles of frost that come loose from the wings and sink around him. */
    private static void loose(Body b, double grown) {
        if (far || still || mc.options.particles().get() == ParticleStatus.MINIMAL || grown < 16) return; int n = mc.options.particles().get() == ParticleStatus.ALL ? 18 : 9; for (int i = 0; i < n; i++) { double life = 46 + 34 * chance(i * 3L), at = time + life * chance(i * 5L), a = at % life; long turn = (long) Math.floor(at / life) * 31 + i; double f = a / life, out = (chance(turn) - .5) * 5.2, back = -.25 - .8 * chance(turn + 7), x = b.stand[0] + b.stand[3] * out + b.stand[5] * back + .12 * Math.sin(time * .05 + i), z = b.stand[2] + b.stand[4] * out + b.stand[6] * back + .12 * Math.cos(time * .06 + i), y = b.stand[1] + 2.9 * (1 - f) - .1 + .5 * chance(turn + 11), s = (.05 + .07 * chance(turn + 3)) * Math.min(1, Math.min(a / 6, (life - a) / 8)); spike(SPLINT[i & 3], x, y, z, Math.sin(time * .07 + i), .4, Math.cos(time * .07 + i), s, s * .22, .5, time * .1 + i, .95, .35, 0, 860 + i, 0); }
    }

    // ---- all of it ----
    /** {@code grown}: ticks since it began to come out. {@code strike}: ticks since the blade called the tail, or -1. {@code mine}: seen through his own eyes, where only the tail of a blow is there. */
    /** The camera of the game is at the back of our own player and looks where he looks: not one of a scene, which may have taken that view to stand in front of him. */
    private static boolean shoulder() { if (mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK || mc.getCameraEntity() != mc.player) return false; var look = mc.gameRenderer.getMainCamera().getLookVector(); var his = mc.player.getViewVector(mc.getFrameTime()); var eye = mc.player.getEyePosition(mc.getFrameTime()); return look.x() * his.x + look.y() * his.y + look.z() * his.z > .9 && eye.distanceToSqr(cx, cy, cz) < 49 && (cx - eye.x) * his.x + (cy - eye.y) * his.y + (cz - eye.z) * his.z < 0; /* a scene moves the camera and not the way it says it looks */ }
    /** Who looks over his own shoulder sees them a little more closed, and through them around where he looks, so that whom he fights stays in sight. */ static double closed() { return shoulder() ? .30 : 0; }
    static void draw(Body b, double grown, double strike, boolean mine, boolean own) {
        double away = away(b.stand[0], b.stand[1] + 1.2, b.stand[2]); if (away > NOTHING) return; far = away > FAR; boolean eyes = !own && (mc.options.getCameraType().isFirstPerson() || DaigurenBody.through >= 0); near = mine ? .5 : own ? .95 : eyes ? 1.2 : .7; /* nothing right before the eyes of who fights him */ b.keeps = !mine && !far; b.kept = 0;
        double blow = time - b.tail; if (mine) { if (strike >= 0) tail(b, grown, strike); near = .5; blow(b, blow); near = 0; if (time - b.held < 1.6) arm(b, grown, true); return; }
        blow(b, blow); loose(b, grown); arm(b, grown, false); claw(b, grown); collar(b, grown); feet(b, grown); if (own && shoulder()) { var look = mc.gameRenderer.getMainCamera().getLookVector(); aheadX = look.x(); aheadY = look.y(); aheadZ = look.z(); veil = .86; } afloat(b, grown); wing(b, 1, grown); wing(b, -1, grown); if (veil > 0) leastVeil = .42; tail(b, grown, strike); veil = leastVeil = 0; near = 0; flowers(b, grown);
    }
    static void lamps(Body b, double grown, double strike, boolean mine) {
        if (!OwnLight.lights() || mine) return; double burst = 2.2 * Math.exp(-Math.max(0, grown) / 7), k = .30 + .50 * night; OwnLight.lamp(b.stand[0] - b.stand[5] * .9, b.stand[1] + 1.9, b.stand[2] - b.stand[6] * .9, .561F, .816F, .925F, 7, k + burst * (white < 1 ? .4 : 1)); if (strike >= 0) { var q = b.node[DaigurenShape.NODES - 2]; OwnLight.lamp(q[0], q[1] + .1, q[2], .561F, .816F, .925F, 5, 1.1 * smooth(phase(strike, 3, 7)) * (1 - smooth(phase(strike, 15, 22)))); }
    }
    /** When the form ends, everything he wore breaks where it was: splinters that hold the shape for a moment, and fall. */
    static void broken(Body b, double a) {
        if (a > 34) return; far = away(b.stand[0], b.stand[1] + 1, b.stand[2]) > FAR; near = .7; double floor = b.stand[1] + .03; var all = b.pieces; for (int i = 0; i < b.broke; i++) { if (still && i % 2 == 1) continue; var q = all[i]; double life = 14 + 18 * chance(i * 23L); if (a > life) continue; double run = (1 - Math.exp(-a * .30)) / .30, fall = Math.max(0, a - 1.5 - 4 * chance(i * 37L)), v = still ? .02 : .045 + .05 * chance(i * 29L), ox = q[0] - b.stand[0], oz = q[2] - b.stand[2], ol = Math.max(.3, Math.sqrt(ox * ox + oz * oz)), left = 1 - smooth((a - life + 7) / 7);
            for (int j = 0; j < 2; j++) { double u = .25 + .5 * j, x = q[0] + q[3] * q[6] * u + ox / ol * v * run, z = q[2] + q[5] * q[6] * u + oz / ol * v * run, y = q[1] + q[4] * q[6] * u + .012 * run - .019 * fall * fall; boolean lies = y < floor; if (lies) y = floor; double spin = still ? 0 : (chance(i * 41L + j) - .5) * .30 * (lies ? 6 : a); spike(j == 0 ? SPLINT[i & 3] : BLADE[i & 1], x, y, z, q[3] + spin * q[5], lies ? q[4] * .1 : q[4] + spin * .4, q[5] - spin * q[3], q[6] * .62 * (.45 + .55 * left), Math.min(.13, q[7] * .5) * left + .001, .5, i + spin, .55 + .4 * chance(i * 43L), .95 * Math.exp(-a / 2), .5 * (1 - left), i + j * 300, .011); } }
        near = 0;
    }
}
