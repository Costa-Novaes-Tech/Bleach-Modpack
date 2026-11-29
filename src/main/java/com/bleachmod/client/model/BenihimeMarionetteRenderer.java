package com.bleachmod.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;

/**
 * Canonical GeckoLib 4.8.4 GeoObjectRenderer for Kannonbiraki Benihime Aratame (Pass 7).
 *
 * Calibrated anchors (at DEFAULT_SCALE = 1.25F, 1 px = 0.078125 blocks):
 *   - ENTRANCE_BACK_OFFSET = 8.8 -> curtain at Z_behind = +4.39, final pelvis at Z_behind = +5.05,
 *     final head at Z_behind = +1.24 right behind/above the kneeling player, palms flat at Y = 0!
 *   - COMBAT_BACK_OFFSET   = 5.0 -> seamless handoff from entrance tick 560 into idle_living/crawl_walk!
 */
public final class BenihimeMarionetteRenderer extends GeoObjectRenderer<BenihimeMarionetteAnimatable> {
    public static final float DEFAULT_SCALE = 1.25F;
    public static final double ENTRANCE_BACK_OFFSET = 13.5;
    public static final double COMBAT_BACK_OFFSET = 5.4;

    private static BenihimeMarionetteRenderer instance;
    private float renderAlpha = 1.0F;

    public BenihimeMarionetteRenderer() {
        super(new BenihimeMarionetteModel());
    }

    public static BenihimeMarionetteRenderer shared() {
        if (instance == null) {
            instance = new BenihimeMarionetteRenderer();
        }
        return instance;
    }

    @Override
    public software.bernie.geckolib.core.object.Color getRenderColor(BenihimeMarionetteAnimatable animatable,
                                                                     float partialTick, int packedLight) {
        return software.bernie.geckolib.core.object.Color.ofRGBA(1.0F, 1.0F, 1.0F, renderAlpha);
    }

    @Override
    public void preRender(PoseStack poseStack, BenihimeMarionetteAnimatable animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender,
                partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        // Cancel GeoObjectRenderer's default block-centering translation (+0.5, +0.51, +0.5)
        // so the model's crimson kimono and flat palms rest flush at local Y = 0!
        poseStack.translate(-0.5F, -0.51F, -0.5F);
    }

    /**
     * Renders the articulated 3D marionette facing {@code forward} at {@code cameraRelativeOrigin}.
     */
    public void renderMarionette(PoseStack poseStack, BenihimeMarionetteAnimatable animatable,
                                 MultiBufferSource buffers, Vec3 cameraRelativeOrigin,
                                 Vec3 forward, float scale, float verticalGrowth, int packedLight) {
        renderMarionette(poseStack, animatable, buffers, cameraRelativeOrigin, forward, scale, verticalGrowth, packedLight, 1.0F);
    }

    /**
     * Renders the articulated 3D marionette facing {@code forward} at {@code cameraRelativeOrigin},
     * with smooth translucency fade when {@code alpha < 1.0F} to prevent camera obstruction.
     */
    public void renderMarionette(PoseStack poseStack, BenihimeMarionetteAnimatable animatable,
                                 MultiBufferSource buffers, Vec3 cameraRelativeOrigin,
                                 Vec3 forward, float scale, float verticalGrowth, int packedLight, float alpha) {
        if (animatable == null || cameraRelativeOrigin == null || forward == null) {
            return;
        }
        float safeAlpha = Math.max(0.0F, Math.min(1.0F, alpha));
        if (safeAlpha <= 0.03F) {
            return;
        }
        float safeScale = Math.max(0.05F, scale);
        float safeGrowth = Math.max(0.01F, Math.min(1.0F, verticalGrowth));
        // Model faces -Z in Bedrock/GeckoLib coordinates: rotate +Y by atan2(-fx, -fz) so -Z aligns with forward!
        float yawDeg = (float) Math.toDegrees(Math.atan2(-forward.x, -forward.z));

        // Maintain readable theatrical lighting even inside Benihime's dark penumbra
        int blockLight = Math.max(11, LightTexture.block(packedLight));
        int skyLight = Math.max(12, LightTexture.sky(packedLight));
        int theatricalLight = LightTexture.pack(blockLight, skyLight);

        poseStack.pushPose();
        poseStack.translate(cameraRelativeOrigin.x, cameraRelativeOrigin.y, cameraRelativeOrigin.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(yawDeg));
        poseStack.scale(safeScale, safeScale * safeGrowth, safeScale);

        RenderType renderType = safeAlpha >= 0.99F
                ? RenderType.entityCutoutNoCull(BenihimeMarionetteModel.TEX)
                : RenderType.entityTranslucent(BenihimeMarionetteModel.TEX);
        VertexConsumer consumer = buffers.getBuffer(renderType);
        this.renderAlpha = safeAlpha;
        try {
            render(poseStack, animatable, buffers, renderType, consumer, theatricalLight);
            if (buffers instanceof MultiBufferSource.BufferSource bs) {
                bs.endBatch(renderType);
            }
        } finally {
            this.renderAlpha = 1.0F;
        }
        poseStack.popPose();
    }

    /**
     * Emits a delicate two-plane crossed crimson surgical thread with catenary sag between two camera-relative points.
     * Color format matches BenihimeGeometry / BenihimeEntranceClient (0xRRGGBBAA).
     */
    public static void emitSurgicalThread(VertexConsumer consumer, Matrix4f matrix,
                                          Vec3 start, Vec3 end, double halfWidth,
                                          int rgba, double sag, int segments) {
        int segs = Math.max(2, segments);
        int r = (rgba >>> 24) & 0xFF;
        int g = (rgba >>> 16) & 0xFF;
        int b = (rgba >>> 8) & 0xFF;
        int a = rgba & 0xFF;
        if (a <= 2) {
            return;
        }
        Vec3 prev = start;
        for (int i = 1; i <= segs; i++) {
            double t = (double) i / segs;
            double dip = 4.0 * t * (1.0 - t) * sag;
            Vec3 cur = start.lerp(end, t).add(0.0, -dip, 0.0);
            Vec3 dir = cur.subtract(prev);
            double len = dir.length();
            if (len > 1.0e-5) {
                Vec3 unit = dir.scale(1.0 / len);
                Vec3 ref = Math.abs(unit.y) < 0.92 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
                Vec3 sideA = unit.cross(ref).normalize().scale(halfWidth);
                Vec3 sideB = unit.cross(sideA).normalize().scale(halfWidth);
                emitQuad(consumer, matrix, prev.add(sideA), prev.subtract(sideA), cur.subtract(sideA), cur.add(sideA), r, g, b, a);
                emitQuad(consumer, matrix, prev.add(sideB), prev.subtract(sideB), cur.subtract(sideB), cur.add(sideB), r, g, b, a);
            }
            prev = cur;
        }
    }

    private static void emitQuad(VertexConsumer c, Matrix4f m,
                                 Vec3 v1, Vec3 v2, Vec3 v3, Vec3 v4,
                                 int r, int g, int b, int a) {
        c.vertex(m, (float) v1.x, (float) v1.y, (float) v1.z).color(r, g, b, a).endVertex();
        c.vertex(m, (float) v2.x, (float) v2.y, (float) v2.z).color(r, g, b, a).endVertex();
        c.vertex(m, (float) v3.x, (float) v3.y, (float) v3.z).color(r, g, b, a).endVertex();
        c.vertex(m, (float) v4.x, (float) v4.y, (float) v4.z).color(r, g, b, a).endVertex();
    }
}
