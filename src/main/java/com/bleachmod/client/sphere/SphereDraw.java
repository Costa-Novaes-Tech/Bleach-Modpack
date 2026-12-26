package com.bleachmod.client.sphere;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Vector3f;

/** Immediate coloured quads for the barrier and the glow of the orb. */
final class SphereDraw {
    private SphereDraw() {}

    static void state(boolean additive, boolean depth) {
        RenderSystem.enableBlend();
        if (additive) RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        else RenderSystem.defaultBlendFunc();
        if (depth) RenderSystem.enableDepthTest();
        else RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
    }

    static void restore() {
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
    }

    static BufferBuilder quads() {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        return buffer;
    }

    static void end() {
        Tesselator.getInstance().end();
    }

    static void vertex(BufferBuilder buffer, Vector3f p, int rgb, float alpha) {
        buffer.vertex(p.x, p.y, p.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, Math.round(Math.max(0, Math.min(1, alpha)) * 255))
                .endVertex();
    }

    /** A soft round light facing the camera, in the space of the pose. */
    static void glow(PoseStack pose, Vector3f at, float radius, float alpha, boolean depth) {
        var matrix = pose.last().pose();
        state(true, depth);
        var buffer = quads();
        int sides = 24, rings = 4;
        for (int ring = 0; ring < rings; ring++) {
            float r0 = ring / (float) rings, r1 = (ring + 1) / (float) rings;
            for (int i = 0; i < sides; i++) {
                double a = i * Math.PI * 2 / sides, b = (i + 1) * Math.PI * 2 / sides;
                for (int corner = 0; corner < 4; corner++) {
                    float r = corner == 0 || corner == 3 ? r0 : r1;
                    double angle = corner < 2 ? a : b;
                    Vector3f p = matrix.transformPosition(new Vector3f(at.x + (float) Math.cos(angle) * r * radius,
                            at.y + (float) Math.sin(angle) * r * radius, at.z));
                    vertex(buffer, p, 0xCFE6FF, (1 - r) * (1 - r) * alpha);
                }
            }
        }
        end();
        restore();
    }
}
