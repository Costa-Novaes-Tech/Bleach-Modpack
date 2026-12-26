package com.bleachmod.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** Small immediate quads for the first Zanpakuto scene and cards: gradients, tinted textures, silhouettes and ripples. */
final class SceneDraw {
    private SceneDraw() { }

    private static void blend() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
    }

    /** Vertical gradient; colors are ARGB. */
    /** A vertical gradient between two horizontal edges of different widths. */
    static void trapezoid(GuiGraphics g, float topLeft, float topRight, float y0,
                          float bottomLeft, float bottomRight, float y1, int top, int bottom) {
        blend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        color(b.vertex(m, topLeft, y0, 0), top);
        color(b.vertex(m, bottomLeft, y1, 0), bottom);
        color(b.vertex(m, bottomRight, y1, 0), bottom);
        color(b.vertex(m, topRight, y0, 0), top);
        BufferUploader.drawWithShader(b.end());
    }

    static void gradient(GuiGraphics g, float x0, float y0, float x1, float y1, int top, int bottom) {
        blend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        color(b.vertex(m, x0, y0, 0), top);
        color(b.vertex(m, x0, y1, 0), bottom);
        color(b.vertex(m, x1, y1, 0), bottom);
        color(b.vertex(m, x1, y0, 0), top);
        BufferUploader.drawWithShader(b.end());
    }

    private static void color(VertexConsumer v, int argb) {
        v.color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24).endVertex();
    }

    /** Starts a batch of flat rectangles: add them with {@link #rect} and draw once with {@link #endRects}. */
    static BufferBuilder beginRects() {
        blend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        return b;
    }

    static void rect(BufferBuilder b, Matrix4f m, float x0, float y0, float x1, float y1, int argb) {
        color(b.vertex(m, x0, y0, 0), argb);
        color(b.vertex(m, x0, y1, 0), argb);
        color(b.vertex(m, x1, y1, 0), argb);
        color(b.vertex(m, x1, y0, 0), argb);
    }

    static void endRects() { BufferUploader.drawWithShader(Tesselator.getInstance().getBuilder().end()); }

    /** A texture region (0..1) stretched over a rectangle, multiplied by an ARGB tint. */
    static void texture(GuiGraphics g, ResourceLocation texture, float x0, float y0, float x1, float y1,
                        float u0, float v0, float u1, float v1, int argb) {
        texture(g, texture, x0, y0, x1, y1, u0, v0, u1, v1, argb, argb);
    }

    static void texture(GuiGraphics g, ResourceLocation texture, float x0, float y0, float x1, float y1,
                        float u0, float v0, float u1, float v1, int top, int bottom) {
        BufferBuilder b = beginTexture(texture);
        Matrix4f m = g.pose().last().pose();
        vertex(b, m, x0, y0, u0, v0, top);
        vertex(b, m, x0, y1, u0, v1, bottom);
        vertex(b, m, x1, y1, u1, v1, bottom);
        vertex(b, m, x1, y0, u1, v0, top);
        BufferUploader.drawWithShader(b.end());
    }

    /** A convex polygon cut out of a texture: {@code xy} in screen space, {@code uv} matching it. */
    static void polygon(GuiGraphics g, ResourceLocation texture, float[] xy, float[] uv, int argb) {
        blend();
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, texture);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR_TEX);
        for (int i = 0; i < xy.length; i += 2) vertex(b, m, xy[i], xy[i + 1], uv[i], uv[i + 1], argb);
        BufferUploader.drawWithShader(b.end());
    }

    private static BufferBuilder beginTexture(ResourceLocation texture) {
        blend();
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        return b;
    }

    private static void vertex(BufferBuilder b, Matrix4f m, float x, float y, float u, float v, int argb) {
        b.vertex(m, x, y, 0).color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24).uv(u, v).endVertex();
    }

    /**
     * Soft light around a texture's opaque pixels: the silhouette in one flat color, drawn a few times around itself.
     * Uses the vanilla outline shader, so no shader of ours.
     */
    static void silhouette(GuiGraphics g, ResourceLocation texture, float x0, float y0, float x1, float y1,
                           float u0, float v0, float u1, float v1, float radius, int rgb, float alpha) {
        if (alpha <= 0) return;
        blend();
        RenderSystem.setShader(GameRenderer::getRendertypeOutlineShader);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShaderColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, alpha / 6);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        for (int ring = 1; ring <= 2; ring++) for (int i = 0; i < 12; i++) {
            double a = (i + ring * .5) * Math.PI / 6;
            float dx = (float) Math.cos(a) * radius * ring / 2, dy = (float) Math.sin(a) * radius * ring / 2;
            vertex(b, m, x0 + dx, y0 + dy, u0, v0, -1);
            vertex(b, m, x0 + dx, y1 + dy, u0, v1, -1);
            vertex(b, m, x1 + dx, y1 + dy, u1, v1, -1);
            vertex(b, m, x1 + dx, y0 + dy, u1, v0, -1);
        }
        BufferUploader.drawWithShader(b.end());
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    /** Ellipse outlines on still water around (x, y): ripple q has radius q * rx and fades with q. */
    static void ripples(GuiGraphics g, float x, float y, float rx, int count, float line, int rgb, float alpha) {
        blend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int segments = 56;
        for (int q = 1; q <= count; q++) {
            int c = (int) (alpha * 230 / q) << 24 | rgb;
            float ax = rx * q, ay = rx * q * .2F;
            for (int i = 0; i < segments; i++) {
                double a0 = i * Math.PI * 2 / segments, a1 = (i + 1) * Math.PI * 2 / segments;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                color(b.vertex(m, x + c0 * ax, y + s0 * ay, 0), c);
                color(b.vertex(m, x + c0 * (ax - line), y + s0 * (ay - line * .7F), 0), c);
                color(b.vertex(m, x + c1 * (ax - line), y + s1 * (ay - line * .7F), 0), c);
                color(b.vertex(m, x + c1 * ax, y + s1 * ay, 0), c);
            }
        }
        BufferUploader.drawWithShader(b.end());
    }

    /** A soft horizontal light: full along the middle of the rectangle, gone {@code spread} above and below it. */
    static void bar(GuiGraphics g, float x0, float y0, float x1, float y1, float spread, int rgb, float alpha) {
        int full = (int) (alpha * 200) << 24 | rgb, none = rgb;
        gradient(g, x0, y0 - spread, x1, y0, none, full);
        gradient(g, x0, y1, x1, y1 + spread, full, none);
        gradient(g, x0, y0, x1, y1, (int) (alpha * 255) << 24 | 0xECFCFF, (int) (alpha * 255) << 24 | 0xECFCFF);
    }
}
