package com.bleachmod.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;

/** The figure of the character sheet: one corner per attribute, the purchased points filled in and the picked ones dotted. */
final class AttributeRadar {
    private static final int BACK = 0xAA020A1E, RING = 0xFF1A4478, EDGE = 0xFF2C7FD6, FILL = 0x78148CFF;
    private static final int GLOW = 0xFF38D8FF, LINE = 0xFFE6FCFF, DARK = 0xFF021026, PICKED = 0xFFFFE066;
    private static final int RINGS = 4;
    /** One ring holds at least two levels of points, and the figure only rescales by whole levels per ring. */
    private static final int STEP = RINGS * com.bleachmod.common.CombatBalance.POINTS_PER_LEVEL;

    private AttributeRadar() {}

    /** The points on the outer ring: the smallest multiple of {@link #STEP} that holds every corner, never under 80. */
    static int scale(int[] now, int[] then) {
        int highest = 0;
        for (int i = 0; i < now.length; i++) highest = Math.max(highest, Math.max(now[i], then[i]));
        return (int) Math.max(2 * STEP, ((long) highest + STEP - 1) / STEP * STEP);
    }

    static void draw(GuiGraphics g, float cx, float cy, float radius, int[] now, int[] then) {
        int sides = now.length, scale = scale(now, then);
        float[][] outer = new float[sides][], own = new float[sides][], next = new float[sides][];
        boolean changed = false;
        for (int i = 0; i < sides; i++) {
            outer[i] = corner(cx, cy, i, sides, radius);
            own[i] = corner(cx, cy, i, sides, radius * now[i] / scale);
            next[i] = corner(cx, cy, i, sides, radius * then[i] / scale);
            changed |= then[i] != now[i];
        }
        fan(g, cx, cy, corners(cx, cy, sides, radius * 1.05F), BACK);
        for (int ring = 1; ring <= RINGS; ring++) loop(g, corners(cx, cy, sides, radius * ring / RINGS), 1, ring == RINGS ? EDGE : RING);
        for (float[] c : outer) line(g, cx, cy, c[0], c[1], 1, RING);
        fan(g, cx, cy, own, FILL);
        loop(g, own, 3, GLOW);
        loop(g, own, 1, LINE);
        if (changed) for (int i = 0; i < sides; i++) {
            int j = (i + 1) % sides;
            if (then[i] != now[i] || then[j] != now[j]) dots(g, next[i], next[j]);
        }
        for (float[] c : own) { square(g, c, 3, DARK); square(g, c, 2, LINE); }
        for (int i = 0; i < sides; i++) if (then[i] != now[i]) square(g, next[i], 3, PICKED);
    }

    private static float[] corner(float cx, float cy, int i, int sides, float radius) {
        double angle = i * 2 * Math.PI / sides;
        return new float[] {cx + (float) Math.sin(angle) * radius, cy - (float) Math.cos(angle) * radius};
    }

    private static float[][] corners(float cx, float cy, int sides, float radius) {
        float[][] all = new float[sides][];
        for (int i = 0; i < sides; i++) all[i] = corner(cx, cy, i, sides, radius);
        return all;
    }

    private static void square(GuiGraphics g, float[] at, int half, int color) {
        int x = Math.round(at[0]), y = Math.round(at[1]);
        g.fill(x - half, y - half, x + half, y + half, color);
    }

    private static void loop(GuiGraphics g, float[][] points, float width, int color) {
        for (int i = 0; i < points.length; i++) {
            float[] a = points[i], b = points[(i + 1) % points.length];
            line(g, a[0], a[1], b[0], b[1], width, color);
        }
    }

    private static void dots(GuiGraphics g, float[] a, float[] b) {
        float length = (float) Math.hypot(b[0] - a[0], b[1] - a[1]);
        for (float at = 0; at < length; at += 5) {
            float from = at / length, to = Math.min(1, (at + 3) / length);
            line(g, a[0] + (b[0] - a[0]) * from, a[1] + (b[1] - a[1]) * from, a[0] + (b[0] - a[0]) * to, a[1] + (b[1] - a[1]) * to, 2, PICKED);
        }
    }

    private static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float width, int color) {
        float length = (float) Math.hypot(x1 - x0, y1 - y0);
        if (length < .01F) return;
        float nx = -(y1 - y0) / length * width / 2, ny = (x1 - x0) / length * width / 2;
        shape(g, VertexFormat.Mode.TRIANGLE_FAN, color, x0 + nx, y0 + ny, x0 - nx, y0 - ny, x1 - nx, y1 - ny, x1 + nx, y1 + ny);
    }

    private static void fan(GuiGraphics g, float cx, float cy, float[][] points, int color) {
        float[] flat = new float[points.length * 2 + 4];
        flat[0] = cx;
        flat[1] = cy;
        for (int i = 0; i <= points.length; i++) {
            flat[2 + i * 2] = points[i % points.length][0];
            flat[3 + i * 2] = points[i % points.length][1];
        }
        shape(g, VertexFormat.Mode.TRIANGLE_FAN, color, flat);
    }

    private static void shape(GuiGraphics g, VertexFormat.Mode mode, int color, float... xy) {
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var pose = g.pose().last().pose();
        var buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(mode, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < xy.length; i += 2) buffer.vertex(pose, xy[i], xy[i + 1], 0)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.enableCull();
    }
}
