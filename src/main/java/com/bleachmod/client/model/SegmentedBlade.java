package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.common.visual.BossStrike;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import java.util.function.DoubleFunction;

/** A blade of barbed plates on a cord, drawn along any line from the hand. Closed, the plates sit inside one another; open, they stand apart. */
public final class SegmentedBlade {
    public static final int PLATES = 11;
    private static final RenderType METAL = RenderType.entityCutoutNoCull(Reference.id("textures/entity/impact/segmented_blade.png"));
    /** Outline of one plate, along and across, in plate lengths: a broad back, a barb on each edge and a nose that enters the next one. The last plate is a point. */
    private static final double[][] PLATE = {{-.5, -.13}, {-.08, -.17}, {.04, -.36}, {.34, -.15}, {.5, 0}, {.34, .15}, {.04, .36}, {-.08, .17}, {-.5, .13}}, POINT = {{-.5, -.16}, {-.2, -.18}, {-.1, -.34}, {.15, -.17}, {.8, 0}, {.15, .17}, {-.1, .34}, {-.2, .18}, {-.5, .16}};
    private static final double LONG = 1.0, THICK = .065;
    /** Farther than this only one face of each plate is drawn: the edges and the cord are thinner than a pixel. */
    private static final double FAR = 32;
    private SegmentedBlade() { }

    /** {@code at}: point of the blade so far along it, 0..1, relative to {@code pose}. {@code length} in blocks. {@code size}: 0..1 while it appears. {@code eye}: relative too; plates stuck to it are left out. */
    public static void draw(PoseStack pose, MultiBufferSource buffers, DoubleFunction<Vec3> at, double length, double size, Vec3 eye, int light) {
        var out = buffers.getBuffer(METAL); var m = pose.last(); double open = BossStrike.smooth((length - BossStrike.CLOSED) / 3), gap = length / PLATES; Vec3 last = at.apply(0); boolean far = eye != null && last.distanceToSqr(eye) > FAR * FAR;
        for (int i = 0; i < PLATES; i++) {
            Vec3 center = at.apply((i + .5) / PLATES), next = at.apply(Math.min(1, (i + 1.0) / PLATES)), from = last, way = next.subtract(from); last = next; if (way.lengthSqr() < 1e-8) continue; way = way.normalize();
            Vec3 across = way.cross(new Vec3(0, 1, 0)); across = across.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : across.normalize(); Vec3 up = across.cross(way);
            double roll = (.35 + .30 * Math.sin(i * 1.9)) * open; Vec3 a = across.scale(Math.cos(roll)).add(up.scale(Math.sin(roll))), n = a.cross(way);
            // Nested plates shrink towards the point, or they would share one surface.
            double k = size * (1 - .45 * (1 - open) * i / PLATES) * (1 - .18 * i / PLATES), l = LONG * k * (1 - .35 * (1 - open)); if (eye != null && center.distanceToSqr(eye) < .8) continue; if (open > .02 && !far) cord(out, m, from, next, .024 * size, light); plate(out, m, i == PLATES - 1 ? POINT : PLATE, center, way.scale(l), a.scale(k * .74), n.scale(THICK * k), way, a, n, far, light);
        }
    }
    private static void plate(VertexConsumer out, PoseStack.Pose m, double[][] shape, Vec3 c, Vec3 l, Vec3 w, Vec3 t, Vec3 nl, Vec3 nw, Vec3 nt, boolean far, int light) {
        int n = shape.length;
        for (int side = far ? 1 : -1; side <= 1; side += 2) { Vec3 normal = nt.scale(side); // both faces: four quads from the back edge to the nose
            for (int i = 0; i < n / 2; i++) { double[] a = shape[i], b = shape[i + 1], d = shape[n - 2 - i], e = shape[n - 1 - i]; for (double[] p : new double[][]{a, b, d, e}) vertex(out, m, c.add(l.scale(p[0])).add(w.scale(p[1])).add(t.scale(side)), .5 * (p[0] + .5) * .92 + .02, .5 + p[1] * 1.35, normal, light); }
        }
        if (far) return;
        for (int i = 0; i < n; i++) { double[] a = shape[i], b = shape[(i + 1) % n]; Vec3 pa = c.add(l.scale(a[0])).add(w.scale(a[1])), pb = c.add(l.scale(b[0])).add(w.scale(b[1])), normal = nl.scale(b[1] - a[1]).add(nw.scale(a[0] - b[0])); normal = normal.lengthSqr() < 1e-8 ? nt : normal.normalize();
            vertex(out, m, pa.subtract(t), .55, .1, normal, light); vertex(out, m, pb.subtract(t), .7, .1, normal, light); vertex(out, m, pb.add(t), .7, .3, normal, light); vertex(out, m, pa.add(t), .55, .3, normal, light); }
    }
    private static void cord(VertexConsumer out, PoseStack.Pose m, Vec3 a, Vec3 b, double w, int light) {
        Vec3 way = b.subtract(a), side = way.cross(new Vec3(0, 1, 0)); side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize(); Vec3 up = side.cross(way).normalize();
        for (Vec3 n : new Vec3[]{side, up}) { Vec3 q = n.scale(w), other = n == side ? up : side; vertex(out, m, a.subtract(q), .8, .6, other, light); vertex(out, m, b.subtract(q), .95, .6, other, light); vertex(out, m, b.add(q), .95, .8, other, light); vertex(out, m, a.add(q), .8, .8, other, light); }
    }
    private static void vertex(VertexConsumer out, PoseStack.Pose m, Vec3 p, double u, double v, Vec3 n, int light) {
        out.vertex(m.pose(), (float) p.x, (float) p.y, (float) p.z).color(255, 255, 255, 255).uv((float) u, (float) v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(m.normal(), (float) n.x, (float) n.y, (float) n.z).endVertex();
    }
}
