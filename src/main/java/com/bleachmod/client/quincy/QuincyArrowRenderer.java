package com.bleachmod.client.quincy;

import com.bleachmod.Reference;
import com.bleachmod.common.quincy.QuincyArrowEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Dedicated renderer for Quincy Reishi spiritual arrows.
 * Replaces vanilla wooden/feathered arrow with a multi-planar fullbright Reishi beam:
 * brilliant white core, glowing cyan halo, sleek tapered tail, and emissive lighting.
 */
public class QuincyArrowRenderer extends ArrowRenderer<QuincyArrowEntity> {
    public static final ResourceLocation TEXTURE = Reference.id("textures/entity/projectiles/quincy_arrow.png");
    public static volatile boolean reducedVfx = false;

    public QuincyArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(QuincyArrowEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(QuincyArrowEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();

        float yRot = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        float xRot = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());

        // Align local coordinates along projectile flight vector
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(xRot));

        // Visual origin continuity at release: blend from the bowstring nock position
        // into the authoritative flight trajectory over the first 2 ticks (~0.1s).
        // Authoritative server physics/trajectory are completely untouched.
        if (entity.tickCount < 3) {
            float blend = (entity.tickCount + partialTick) / 3.0F;
            if (blend < 1.0F) {
                float factor = 1.0F - blend;
                // Offset between right-hand bow nock and authoritative eye spawn point:
                // Local X is forward (+0.15m), Local Y is vertical (-0.24m down to chest), Local Z is lateral (+0.22m to bow nock)
                poseStack.translate(0.15F * factor, -0.24F * factor, 0.22F * factor);
            }
        }

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(getTextureLocation(entity)));
        renderBeamGeometry(poseStack, consumer, reducedVfx, entity.isCrimson());

        poseStack.popPose();
        // Do NOT call super.render() to prevent rendering the vanilla wooden/feathered arrow
    }

    public static void renderBeamGeometry(PoseStack poseStack, VertexConsumer consumer, boolean reduced) {
        renderBeamGeometry(poseStack, consumer, reduced, false);
    }

    public static void renderBeamGeometry(PoseStack poseStack, VertexConsumer consumer, boolean reduced, boolean crimson) {
        int fullBright = LightTexture.FULL_BRIGHT;
        int haloR = crimson ? 255 : 100, haloG = crimson ? 58 : 220, haloB = crimson ? 72 : 255, haloA = crimson ? 210 : 190;
        int coreR = 255, coreG = crimson ? 240 : 255, coreB = crimson ? 205 : 255;
        int wakeR = crimson ? 255 : 90, wakeG = crimson ? 130 : 210, wakeB = crimson ? 48 : 255, wakeA = crimson ? 165 : 140;

        // Multi-planar crossed quads (4 planes at 0, 45, 90, 135 deg) for 3D visibility from all camera angles
        for (int p = 0; p < 4; p++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(p * 45.0F));
            PoseStack.Pose cur = poseStack.last();
            Matrix4f curPose = cur.pose();
            Matrix3f curNormal = cur.normal();

            // 1. Outer luminous halo (cyan for Classic Kojaku, crimson-gold for Sternritter Crimson)
            if (!reduced) {
                renderQuad(consumer, curPose, curNormal,
                        -0.45F, 0.45F, -0.075F, 0.075F, 0.0F,
                        haloR, haloG, haloB, haloA, fullBright);
            }

            // 2. Inner brilliant core (dense Reishi beam)
            renderQuad(consumer, curPose, curNormal,
                    -0.42F, 0.48F, -0.03F, 0.03F, 0.0F,
                    coreR, coreG, coreB, 255, fullBright);

            // 3. Short trailing wake
            renderTaperQuad(consumer, curPose, curNormal,
                    -0.75F, -0.45F, 0.0F, 0.06F, 0.0F,
                    wakeR, wakeG, wakeB, wakeA, 0, fullBright);

            poseStack.popPose();
        }
    }

    public static void renderQuad(VertexConsumer consumer, Matrix4f pose, Matrix3f normal,
                                  float minX, float maxX, float minY, float maxY, float z,
                                  int r, int g, int b, int a, int light) {
        // Front face
        vertex(consumer, pose, normal, minX, minY, z, 0.0F, 0.0F, 0, 0, 1, r, g, b, a, light);
        vertex(consumer, pose, normal, maxX, minY, z, 1.0F, 0.0F, 0, 0, 1, r, g, b, a, light);
        vertex(consumer, pose, normal, maxX, maxY, z, 1.0F, 1.0F, 0, 0, 1, r, g, b, a, light);
        vertex(consumer, pose, normal, minX, maxY, z, 0.0F, 1.0F, 0, 0, 1, r, g, b, a, light);

        // Back face (two-sided visibility)
        vertex(consumer, pose, normal, minX, maxY, z, 0.0F, 1.0F, 0, 0, -1, r, g, b, a, light);
        vertex(consumer, pose, normal, maxX, maxY, z, 1.0F, 1.0F, 0, 0, -1, r, g, b, a, light);
        vertex(consumer, pose, normal, maxX, minY, z, 1.0F, 0.0F, 0, 0, -1, r, g, b, a, light);
        vertex(consumer, pose, normal, minX, minY, z, 0.0F, 0.0F, 0, 0, -1, r, g, b, a, light);
    }

    private static void renderTaperQuad(VertexConsumer consumer, Matrix4f pose, Matrix3f normal,
                                       float tailX, float headX, float tailHalfW, float headHalfW, float z,
                                       int r, int g, int b, int headA, int tailA, int light) {
        // Tapered wake behind the arrow
        vertex(consumer, pose, normal, tailX, -tailHalfW, z, 0.0F, 0.0F, 0, 0, 1, r, g, b, tailA, light);
        vertex(consumer, pose, normal, headX, -headHalfW, z, 1.0F, 0.0F, 0, 0, 1, r, g, b, headA, light);
        vertex(consumer, pose, normal, headX,  headHalfW, z, 1.0F, 1.0F, 0, 0, 1, r, g, b, headA, light);
        vertex(consumer, pose, normal, tailX,  tailHalfW, z, 0.0F, 1.0F, 0, 0, 1, r, g, b, tailA, light);

        vertex(consumer, pose, normal, tailX,  tailHalfW, z, 0.0F, 1.0F, 0, 0, -1, r, g, b, tailA, light);
        vertex(consumer, pose, normal, headX,  headHalfW, z, 1.0F, 1.0F, 0, 0, -1, r, g, b, headA, light);
        vertex(consumer, pose, normal, headX, -headHalfW, z, 1.0F, 0.0F, 0, 0, -1, r, g, b, headA, light);
        vertex(consumer, pose, normal, tailX, -tailHalfW, z, 0.0F, 0.0F, 0, 0, -1, r, g, b, tailA, light);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f pose, Matrix3f normal,
                               float x, float y, float z, float u, float v,
                               float nx, float ny, float nz,
                               int r, int g, int b, int a, int light) {
        consumer.vertex(pose, x, y, z)
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normal, nx, ny, nz)
                .endVertex();
    }
}
