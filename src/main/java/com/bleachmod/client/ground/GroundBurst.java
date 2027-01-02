package com.bleachmod.client.ground;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.common.network.s2c.AreaWarningS2C;
import com.bleachmod.common.visual.*;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.*;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import java.util.function.DoubleBinaryOperator;

/**
 * How an announced attack ends, instead of Minecraft's white explosion discs. The warning already tells every client the place and the tick, so nothing else is sent:
 * down the crack of Nozarashi runs a red light, and the threads of Benihime's last stitch snap into red sparks. An attack that was interrupted never gets here.
 */
final class GroundBurst {
    private static final int THREADS = 24, SPARKS = 4; private static final double STEP = .5, SNAP = 6, SPARK = 13;
    /** Farther than this the crack is its red bed alone. */
    private static final double FAR = 32;
    /** Tick of the warning on which it happens. */
    final float at; private final WarningArea area; private final double[] middle, branch;
    private GroundBurst(float at, WarningArea area, double[] middle, double[] branch) { this.at = at; this.area = area; this.middle = middle; this.branch = branch; }

    /** Null when this attack has no ending of its own. {@code height}: of the ground at an offset from the center, no number where the drawing has to stop. */
    static GroundBurst of(AreaWarningS2C m, DoubleBinaryOperator height) {
        var a = m.area(); if (m.motif() == AreaWarningS2C.STITCH && a.shape() == WarningArea.CIRCLE && m.hold() > 0) return new GroundBurst(m.fill() + m.hold(), a, null, null);
        if (m.motif() != AreaWarningS2C.CRACK || a.shape() != WarningArea.LINE) return null; int n = (int) (a.reach() / STEP) + 1; double[] middle = new double[n], branch = new double[n];
        for (int i = 0; i < n; i++) { middle[i] = at(a, i * STEP, CrackLine.middle(i * STEP, a.width() / 2), height); branch[i] = at(a, i * STEP, CrackLine.branch(i * STEP, a.width() / 2), height); }
        return new GroundBurst(m.fill(), a, middle, branch);
    }
    private static double x(WarningArea a, double along, double side) { double yaw = Math.toRadians(a.yaw()); return -Math.sin(yaw) * along + Math.cos(yaw) * side; }
    private static double z(WarningArea a, double along, double side) { double yaw = Math.toRadians(a.yaw()); return Math.cos(yaw) * along + Math.sin(yaw) * side; }
    private static double at(WarningArea a, double along, double side, DoubleBinaryOperator height) { return height.applyAsDouble(x(a, along, side), z(a, along, side)); }

    void draw(float t, Vec3 center, Vec3 cam, Matrix4f m, VertexConsumer out) {
        double ox = center.x - cam.x, oy = center.y - cam.y, oz = center.z - cam.z; if (middle == null) threads(t - at, ox, oy, oz, m, out); else crack(t - at, ox, oy, oz, m, out);
    }

    // ---- the light in the crack: a dark red bed, a bright thread in it, and a low curtain so it also reads from eye height ----
    private void crack(double since, double ox, double oy, double oz, Matrix4f m, VertexConsumer out) {
        if (since < -CrackLine.RUN || since > CrackLine.LIFE) return; double half = area.width() / 2, reach = area.reach(); boolean still = VisualComfort.reducedMotion(); boolean far = ox * ox + oy * oy + oz * oz > FAR * FAR; float light = far ? 0 : VisualComfort.flash(); int layers = far ? 1 : 2;
        for (int i = 0; i + 1 < middle.length; i++) {
            double a = i * STEP, b = a + STEP, u = a / CrackLine.STRETCH - Math.floor(a / CrackLine.STRETCH);
            double ga = glow(since, a / reach, still), gb = glow(since, b / reach, still); if (ga <= 0 && gb <= 0) continue;
            piece(a, CrackLine.middle(a, half), middle[i], ga, b, CrackLine.middle(b, half), middle[i + 1], gb, .30, light, layers, ox, oy, oz, m, out);
            if (!far && u + STEP / CrackLine.STRETCH <= CrackLine.BRANCH) piece(a, CrackLine.branch(a, half), branch[i], ga * (1 - u), b, CrackLine.branch(b, half), branch[i + 1], gb * (1 - u - STEP / CrackLine.STRETCH), .16, light * .5F, layers, ox, oy, oz, m, out);
        }
    }
    /** Less motion: the whole crack at once, on the tick of the damage. */
    private static double glow(double since, double share, boolean still) { return still ? since < 0 ? 0 : CrackLine.glow(since + CrackLine.passes(.5), .5) : CrackLine.glow(since, share); }
    private void piece(double a, double sa, double ha, double ga, double b, double sb, double hb, double gb, double wide, float light, int layers, double ox, double oy, double oz, Matrix4f m, VertexConsumer out) {
        if (Double.isNaN(ha) || Double.isNaN(hb)) return; double ax = ox + x(area, a, sa), ay = oy + ha + .03, az = oz + z(area, a, sa), bx = ox + x(area, b, sb), by = oy + hb + .03, bz = oz + z(area, b, sb), dx = bx - ax, dz = bz - az, l = Math.max(.01, Math.hypot(dx, dz)), nx = -dz / l, nz = dx / l;
        for (int layer = 0; layer < layers; layer++) {
            double wa = wide * ga * (layer == 0 ? 1 : .34), wb = wide * gb * (layer == 0 ? 1 : .34), up = layer * .008; int c = layer == 0 ? 0xC20E14 : 0xFF8A5C;
            quad(ax - nx * wa, ay + up, az - nz * wa, ax + nx * wa, ay + up, az + nz * wa, bx + nx * wb, by + up, bz + nz * wb, bx - nx * wb, by + up, bz - nz * wb, c, 235 * Math.min(1, ga * 1.4), 235 * Math.min(1, gb * 1.4), m, out);
        }
        double ca = 1.0 * ga, cb = 1.0 * gb; if (light <= 0) return; int alpha = (int) (60 + 70 * light);
        vertex(ax, ay, az, 0xE8241C, alpha * ga, m, out); vertex(bx, by, bz, 0xE8241C, alpha * gb, m, out); vertex(bx, by + cb, bz, 0x9C0A12, 0, m, out); vertex(ax, ay + ca, az, 0x9C0A12, 0, m, out); GroundGlyph.cells++;
    }

    // ---- the threads: tight on the tick of the last cut, then each breaks in the middle, both ends spring back and the break throws sparks ----
    private void threads(double since, double ox, double oy, double oz, Matrix4f m, VertexConsumer out) {
        if (since < 0 || since > SPARK + 1) return; boolean still = VisualComfort.reducedMotion(); double r = area.reach();
        int sparks = switch (Minecraft.getInstance().options.particles().get()) { case ALL -> SPARKS; case DECREASED -> SPARKS / 2; case MINIMAL -> 1; }; if (still) sparks = Math.min(sparks, 1);
        for (int i = 0; i < THREADS; i++) {
            double turn = i * Math.PI * 2 / THREADS, c = Math.cos(turn), s = Math.sin(turn), t = since - 1.2 * hash(i, 1), broke = .3 + .45 * hash(i, 2), rise = .45 + .9 * Math.sin(Math.PI * broke);
            if (t < 0) { line(ox + c * .3, oy + .5, oz + s * .3, ox + c * r, oy + .15, oz + s * r, .03, 0xF04A66, 230, m, out); continue; }
            double left = 1 - BossStrike.smooth(t / SNAP); if (left > 0) for (int end = 0; end < 2; end++) { // each half shrinks towards its own knot, and curls up as it goes
                double from = end == 0 ? .3 / r : 1, tip = from + (broke - from) * left, px = 0, py = 0, pz = 0;
                for (int k = 0; k <= 4; k++) { double u = k / 4.0, d = (from + (tip - from) * u) * r, curl = still ? 0 : .8 * u * u * (1 - left), x = ox + c * d - s * curl * (end == 0 ? 1 : -1), y = oy + .35 + (rise - .35) * u * left + curl * .9, z = oz + s * d + c * curl * (end == 0 ? 1 : -1);
                    if (k > 0) line(px, py, pz, x, y, z, .034 * (1 - .4 * u), k == 4 && t < 2 ? 0xFFB49A : 0xD83453, 230 * left, m, out); px = x; py = y; pz = z; }
            }
            for (int k = 0; k < sparks; k++) { double life = SPARK * (.55 + .4 * hash(i, 7 + k)), age = t / life; if (age >= 1) break;
                double way = turn + (hash(i, 20 + k) - .5) * 5, push = still ? 0 : (.08 + .16 * hash(i, 30 + k)), run = (1 - Math.exp(-.18 * t)) / .18, up = still ? 0 : .10 + .16 * hash(i, 40 + k), x = ox + c * broke * r + Math.cos(way) * push * run, z = oz + s * broke * r + Math.sin(way) * push * run, y = Math.max(oy + .06, oy + rise + up * run * 1.6 - .017 * t * t);
                double drag = Math.exp(-.18 * t), tail = still ? .1 : .7 + .5 * (1 - age), vx = Math.cos(way) * push * drag, vz = Math.sin(way) * push * drag, vy = up * drag * 1.6 - .034 * t; if (y <= oy + .061) vy = 0;
                line(x, y, z, x - vx * tail, y - vy * tail + .03, z - vz * tail, .09 * (1 - age * .6), age < .18 ? 0xFF7A50 : age < .65 ? 0xF0283A : 0x8E1524, 240 * Math.min(1, (1 - age) * 2.5), m, out); }
        }
    }
    private static double hash(int x, int y) { long h = x * 374761393L + y * 668265263L; h = (h ^ (h >> 13)) * 1274126177L; return ((h ^ (h >> 16)) & 1023) / 1023.0; }

    /** A thread always turns its width to the camera, and is never thinner than a pixel or so. */
    private static void line(double ax, double ay, double az, double bx, double by, double bz, double wide, int color, double alpha, Matrix4f m, VertexConsumer out) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, nx = dy * az - dz * ay, ny = dz * ax - dx * az, nz = dx * ay - dy * ax, l = Math.sqrt(nx * nx + ny * ny + nz * nz), away = Math.sqrt(ax * ax + ay * ay + az * az); if (l < 1e-5 || away < .7) return; double w = Math.max(wide, away * .0016) / l; nx *= w; ny *= w; nz *= w;
        quad(ax - nx, ay - ny, az - nz, ax + nx, ay + ny, az + nz, bx + nx, by + ny, bz + nz, bx - nx, by - ny, bz - nz, color, alpha, alpha, m, out);
    }
    private static void quad(double ax, double ay, double az, double bx, double by, double bz, double cx, double cy, double cz, double dx, double dy, double dz, int color, double from, double to, Matrix4f m, VertexConsumer out) {
        vertex(ax, ay, az, color, from, m, out); vertex(bx, by, bz, color, from, m, out); vertex(cx, cy, cz, color, to, m, out); vertex(dx, dy, dz, color, to, m, out); GroundGlyph.cells++;
    }
    private static void vertex(double x, double y, double z, int c, double alpha, Matrix4f m, VertexConsumer out) { out.vertex(m, (float) x, (float) y, (float) z).color(c >> 16 & 255, c >> 8 & 255, c & 255, (int) Math.max(0, Math.min(255, alpha))).endVertex(); }
}
