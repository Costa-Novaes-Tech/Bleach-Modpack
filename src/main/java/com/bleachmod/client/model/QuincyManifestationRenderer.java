package com.bleachmod.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.renderer.GeoObjectRenderer;

/**
 * Canonical GeckoLib 4.8.4 GeoObjectRenderer for Quincy Manifestation (Vollständig).
 * Performs dual-layer rendering (translucent crystalline body + dedicated fullbright emissive glow),
 * with per-lineage color tinting (Cyan Classic vs. Imperial Crimson) and diagnostic modes.
 */
public final class QuincyManifestationRenderer extends GeoObjectRenderer<QuincyManifestationAnimatable> {

    public enum RenderMode {
        DUAL_LAYER,
        DIFFUSE_ONLY,
        GLOW_ONLY
    }

    private RenderMode renderMode = RenderMode.DUAL_LAYER;
    private Color tintColor = Color.WHITE;

    public QuincyManifestationRenderer() {
        super(new QuincyManifestationModel());
    }

    public void setRenderMode(RenderMode mode) {
        this.renderMode = mode != null ? mode : RenderMode.DUAL_LAYER;
    }

    public RenderMode getRenderMode() {
        return this.renderMode;
    }

    public void setTintColor(int argb) {
        this.tintColor = Color.ofOpaque(argb & 0xFFFFFF);
    }

    @Override
    public Color getRenderColor(QuincyManifestationAnimatable animatable, float partialTick, int packedLight) {
        return tintColor;
    }

    @Override
    public void preRender(PoseStack poseStack, QuincyManifestationAnimatable animatable, BakedGeoModel model, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        // Cancel GeoObjectRenderer's default block-centering translation (+0.5, +0.51, +0.5)
        // so the model origin stays exactly at (0, 0, 0) centered on the player spine!
        poseStack.translate(-0.5F, -0.51F, -0.5F);
    }

    /**
     * Dual-layer manifestation rendering: primary Reishi mesh + dedicated emissive glowmask.
     */
    public void renderManifestation(PoseStack pose, QuincyManifestationAnimatable animatable, MultiBufferSource buffers, float pt, int packedLight) {
        renderManifestation(pose, animatable, buffers, pt, packedLight, 0xFFFFFF);
    }

    /**
     * Lineage-tinted dual-layer manifestation rendering (e.g. Cyan 0x80ECFF vs Crimson 0xFF5A78).
     */
    public void renderManifestation(PoseStack pose, QuincyManifestationAnimatable animatable, MultiBufferSource buffers, float pt, int packedLight, int tintRgb) {
        setTintColor(tintRgb);
        // Layer 1: Translucent crystalline diffuse body
        if (renderMode == RenderMode.DUAL_LAYER || renderMode == RenderMode.DIFFUSE_ONLY) {
            RenderType rtBody = RenderType.entityTranslucent(QuincyManifestationModel.TEX);
            VertexConsumer consumerBody = buffers.getBuffer(rtBody);
            render(pose, animatable, buffers, rtBody, consumerBody, LightTexture.FULL_BRIGHT);
            if (buffers instanceof MultiBufferSource.BufferSource bs) {
                bs.endBatch(rtBody);
            }
        }

        // Layer 2: Dedicated fullbright emissive glowmask
        if (renderMode == RenderMode.DUAL_LAYER || renderMode == RenderMode.GLOW_ONLY) {
            RenderType rtGlow = RenderType.eyes(QuincyManifestationModel.GLOW);
            VertexConsumer consumerGlow = buffers.getBuffer(rtGlow);
            render(pose, animatable, buffers, rtGlow, consumerGlow, LightTexture.FULL_BRIGHT);
            if (buffers instanceof MultiBufferSource.BufferSource bs) {
                bs.endBatch(rtGlow);
            }
        }
        this.tintColor = Color.WHITE;
    }
}

