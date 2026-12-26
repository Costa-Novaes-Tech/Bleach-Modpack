package com.bleachmod.client.world;

import com.mojang.blaze3d.vertex.*;

/**
 * The great blade of the inner world, as a mesh: almost straight, curving only in its upper third, its back towards the avenue and its edge away
 * from it, so that the point leans over whoever walks there. Told for the left side, around the middle of its foot, in blocks.
 */
public final class MirrorBlade {
    /** The same numbers as tools/models/mirror/build_mirror.py, which paints it. */
    static final double HIGH = com.bleachmod.common.world.mirror.MirrorWorld.HIGH, WIDE = com.bleachmod.common.world.mirror.MirrorWorld.WIDE, POINT = 13.4, BEND = .9, LEFT = -1.5, TEXTURE = 4;
    private static final int LOW = 5, CURVE = 16; private static final float[] WHITE = {62 / 64F, 2 / 288F};
    private MirrorBlade() { }

    static double bend(double h) { return BEND * Math.pow(h / HIGH, 3); }
    public static double back(double h) { return WIDE / 2 + bend(h); }
    public static double edge(double h) { double u = Math.max(0, (h - POINT) / (HIGH - POINT)); return Math.min(back(h), -WIDE / 2 + WIDE * Math.pow(u, 1.9) + bend(h)); }
    private static double height(int i) { return i <= LOW ? POINT * i / LOW : POINT + (HIGH - POINT) * (i - LOW) / CURVE; }

    /** Steel: from the edge, which has no thickness, over the ridge to the back. */
    static void steel(VertexConsumer to) {
        double[] thick = {0, .2, .3, .2}; float[] shade = {1, .96F, .84F};
        for (int i = 0; i < LOW + CURVE; i++) { double a = height(i), b = height(i + 1);
            for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 3; k++) {
                float s = shade[k] * (side < 0 ? 1 : .94F); corner(to, k, a, side * thick[k], s); corner(to, k + 1, a, side * thick[k + 1], s); corner(to, k + 1, b, side * thick[k + 1], s); corner(to, k, b, side * thick[k], s);
            }
            corner(to, 3, a, -.2, .7F); corner(to, 3, a, .2, .7F); corner(to, 3, b, .2, .7F); corner(to, 3, b, -.2, .7F);
        }
    }
    private static double across(int k, double h) { double e = edge(h), w = back(h) - e; return k == 0 ? e : k == 3 ? back(h) : k == 1 ? e + Math.min(.66, w * .4) : e + Math.max(Math.min(.66, w * .4), w - 1); }
    private static void corner(VertexConsumer to, int k, double h, double z, float s) {
        double x = across(k, h), slim = Math.min(1, (back(h) - edge(h)) / .8); to.vertex(x, h, z * slim).color(s, s, s, 1).uv((float) ((x - LEFT) / TEXTURE), (float) (1 - h / HIGH)).endVertex();
    }
    /** Pink light all around the outline, brighter at the edge, in the plane of the blade: nothing turns with the eye. */
    static void light(VertexConsumer to) {
        for (int i = 0; i < LOW + CURVE; i++) { double a = height(i), b = height(i + 1);
            band(to, edge(a), a, edge(b), b, -1, 1.7, .75F * soft(a), .75F * soft(b)); band(to, back(a), a, back(b), b, 1, 1.2, .5F * soft(a), .5F * soft(b));
        }
        double x = back(HIGH); for (int k = 0; k < 6; k++) { double p = Math.PI * k / 6, q = Math.PI * (k + 1) / 6; glow(to, x, HIGH, .16F); glow(to, x + Math.cos(p) * .8, HIGH + Math.sin(p) * .8, 0); glow(to, x + Math.cos(q) * .8, HIGH + Math.sin(q) * .8, 0); glow(to, x, HIGH, .16F); }
    }
    /** Both sides meet at the point: each gives way there, or it would be a blot. */
    private static float soft(double h) { return (float) (1 - .72 * Math.max(0, Math.min(1, (h - HIGH + 2.4) / 2.4))); }
    private static void band(VertexConsumer to, double x0, double y0, double x1, double y1, int way, double reach, float s0, float s1) {
        double[] far = {0, .12, .45, 1}; float[] left = {1, .55F, .2F, 0};
        for (int k = 0; k < 3; k++) { glow(to, x0 + way * reach * far[k], y0, s0 * left[k]); glow(to, x0 + way * reach * far[k + 1], y0, s0 * left[k + 1]); glow(to, x1 + way * reach * far[k + 1], y1, s1 * left[k + 1]); glow(to, x1 + way * reach * far[k], y1, s1 * left[k]); }
    }
    private static void glow(VertexConsumer to, double x, double y, float a) { to.vertex(x, y, 0).color(.93F, .47F, 1F, a).uv(WHITE[0], WHITE[1]).endVertex(); }

    // ---- the sword of whoever has heard the name ----

    /** A sword hanging point down from the sole of its owner; +y is down, so that it is drawn like everything else that is seen in the water. */
    static void sword(VertexConsumer to) {
        box(to, -.055, .04, -.05, .055, .62, .05, .62F, .53F, .84F); for (int k = 0; k < 4; k++) box(to, -.062, .09 + k * .14, -.057, .062, .13 + k * .14, .057, .40F, .32F, .62F);
        box(to, -.15, .62, -.13, .15, .68, .13, .62F, .45F, .27F); box(to, -.05, .68, -.045, .05, .74, .045, .86F, .72F, .45F);
        for (int side = -1; side <= 1; side += 2) { float s = side < 0 ? 1 : .92F;
            flat(to, -.075, .74, -.02, .74, -.02, 2.02, -.075, 1.92, side * .016, .97F * s, .93F * s, 1F * s); flat(to, -.02, .74, .055, .74, .055, 2.12, -.02, 2.02, side * .016, .66F * s, .69F * s, .85F * s);
        }
    }
    static void swordLight(VertexConsumer to) {
        double[] ys = {.66, .95, 1.75, 2.4}; float[] a = {0, .5F, .5F, 0}; double[] reach = {.12, .34, .34, .08};
        for (int i = 0; i < 3; i++) for (int way = -1; way <= 1; way += 2) for (int k = 0; k < 2; k++) { double x = way < 0 ? -.075 : .055, n = k / 2.0, f = (k + 1) / 2.0; float in = k == 0 ? 1 : .35F, out = k == 0 ? .35F : 0; glow(to, x + way * reach[i] * n, ys[i], a[i] * in); glow(to, x + way * reach[i] * f, ys[i], a[i] * out); glow(to, x + way * reach[i + 1] * f, ys[i + 1], a[i + 1] * out); glow(to, x + way * reach[i + 1] * n, ys[i + 1], a[i + 1] * in); }
    }
    private static void flat(VertexConsumer to, double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3, double z, float r, float g, float b) { plain(to, x0, y0, z, r, g, b); plain(to, x1, y1, z, r, g, b); plain(to, x2, y2, z, r, g, b); plain(to, x3, y3, z, r, g, b); }
    private static void plain(VertexConsumer to, double x, double y, double z, float r, float g, float b) { to.vertex(x, y, z).color(r, g, b, 1).uv(WHITE[0], WHITE[1]).endVertex(); }
    private static void box(VertexConsumer to, double x0, double y0, double z0, double x1, double y1, double z1, float r, float g, float b) {
        flat(to, x0, y0, x1, y0, x1, y1, x0, y1, z0, r, g, b); flat(to, x0, y0, x1, y0, x1, y1, x0, y1, z1, r * .9F, g * .9F, b * .9F);
        for (double x : new double[]{x0, x1}) { plain(to, x, y0, z0, r * .8F, g * .8F, b * .8F); plain(to, x, y0, z1, r * .8F, g * .8F, b * .8F); plain(to, x, y1, z1, r * .8F, g * .8F, b * .8F); plain(to, x, y1, z0, r * .8F, g * .8F, b * .8F); }
        for (double y : new double[]{y0, y1}) { plain(to, x0, y, z0, r * .7F, g * .7F, b * .7F); plain(to, x1, y, z0, r * .7F, g * .7F, b * .7F); plain(to, x1, y, z1, r * .7F, g * .7F, b * .7F); plain(to, x0, y, z1, r * .7F, g * .7F, b * .7F); }
    }
}
