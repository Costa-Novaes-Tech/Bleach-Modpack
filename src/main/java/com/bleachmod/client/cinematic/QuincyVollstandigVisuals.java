package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.common.quincy.QuincyFormation;
import com.bleachmod.common.quincy.QuincyVollstandigService;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.*;

/** Luminous Quincy Vollständig Reishi energy wings, 3D tilted Heiligenschein halo, and full-body circular transformation light column. */
@Mod.EventBusSubscriber(modid=Reference.MOD_ID,value=Dist.CLIENT)
public final class QuincyVollstandigVisuals {
    private static final ResourceLocation FEATHER_TEX = Reference.id("textures/entity/vollstandig_reishi_feather.png");
    private record View(long start,Vec3 anchor,float yaw,boolean active,boolean crimson,int steps,long lastShot) { }
    private static final Map<Integer,View> VIEWS=new HashMap<>();
    private static final Set<Integer> BURST_TRIGGERED=new HashSet<>();
    public static boolean active(net.minecraft.client.player.AbstractClientPlayer player){return player!=null&&VIEWS.containsKey(player.getId());}

    /**
     * Native Articulated Humanoid v7 hook: renders fluid, non-blocky luminous Reishi Energy Wings
     * (using alpha-feathered vollstandig_reishi_feather.png with lineage individualism: Classic Cyan vs Imperial Crimson)
     * + floating 3D tilted 28-deg Heiligenschein Halo!
     * Wings fold/rise inside the transformation light column and spread majestically wide the moment the column clears!
     */
    public static void renderOnArticulatedBody(PoseStack chestPose,
                                               PoseStack headPose,
                                               net.minecraft.client.player.AbstractClientPlayer player,
                                               boolean capActive, boolean capCrimson,
                                               MultiBufferSource buffers,
                                               int packedLight, float partialTick) {
        if (player == null || player.isInvisible() || player.isSpectator() || !player.isAlive() || reducedVfx) return;
        if (com.bleachmod.client.compat.OculusShadowState.isShadowPass()) return;
        View v = VIEWS.get(player.getId());
        boolean show = capActive || (v != null && (v.active || (world != null && age(v, partialTick) < 185.0)));
        if (!show) return;

        boolean crimson = v != null ? v.crimson : capCrimson;
        double ageTicks = (v != null && world != null) ? age(v, partialTick) : 240.0;
        float t = player.tickCount + partialTick;

        // Wing emergence envelope: stay tucked & charging inside the light column (age < 156),
        // then sweep majestically RAISED & WIDE OPEN as the column dissolves (age 156..170)!
        float wingReveal = (v != null && world != null)
                ? (float) smooth((ageTicks - 144.0) / 22.0)
                : 1.0F;
        float wingSpread = (v != null && world != null)
                ? Mth.lerp((float) smooth((ageTicks - 154.0) / 16.0), 0.32F, 1.0F)
                : 1.0F;
        float haloEnv = (v != null && world != null)
                ? (float) smooth((ageTicks - 148.0) / 16.0)
                : 1.0F;

        int cr = crimson ? 255 : 72;
        int cg = crimson ? 52  : 224;
        int cb = crimson ? 108 : 255;
        int midR = crimson ? 255 : 178;
        int midG = crimson ? 168 : 246;
        int midB = crimson ? 202 : 255;

        // 1. Fluid Luminous Non-Blocky Reishi Energy Wings + Orbiting Spirit Stars on chest!
        if (chestPose != null && wingReveal > 0.02F) {
            chestPose.pushPose();
            // Anchor cleanly behind shoulder blades (v7 chest bone space: Y=20px, Z=+2.6px)
            chestPose.translate(0.0F, 20.5F / 16.0F, 2.8F / 16.0F);
            Matrix4f cm = chestPose.last().pose();
            Matrix3f cn = chestPose.last().normal();

            VertexConsumer featherVc = buffers.getBuffer(RenderType.entityTranslucent(FEATHER_TEX));
            VertexConsumer glowVc = buffers.getBuffer(RenderType.lightning());

            float flap = Mth.sin(t * 0.13F) * 0.09F;
            float spreadEase = 0.45F + 0.55F * wingSpread;

            // Lineage-specific feather angles, lengths, and widths (6 sculpted primary feathers per side!)
            float[] anglesDeg = crimson
                    ? new float[]{ 56.0F, 40.0F, 25.0F,  9.0F, -7.0F, -24.0F }
                    : new float[]{ 46.0F, 31.0F, 16.0F,  1.0F, -14.0F, -29.0F };
            float[] lengths = crimson
                    ? new float[]{ 1.85F, 2.28F, 2.08F, 1.72F, 1.38F, 1.05F }
                    : new float[]{ 1.72F, 2.15F, 2.02F, 1.70F, 1.36F, 1.02F };
            float[] widths = crimson
                    ? new float[]{ 0.34F, 0.40F, 0.36F, 0.31F, 0.27F, 0.23F }
                    : new float[]{ 0.36F, 0.42F, 0.38F, 0.33F, 0.28F, 0.24F };

            for (int side : new int[]{-1, 1}) {
                // Radiant spiritual nexus glow at each wing shoulder root
                emitStarSpark(glowVc, cm, side * 0.22F, 0.02F, 0.06F, 0.16F * wingReveal,
                        255, 252, 255, (int) (210 * wingReveal), cr, cg, cb, (int) (130 * wingReveal));

                for (int i = 0; i < anglesDeg.length; i++) {
                    // Folded wings angle steeper upward & inward; fully open wings arch grandly wide!
                    float angDeg = Mth.lerp(wingSpread, 72.0F - i * 8.0F, anglesDeg[i]) + flap * (12.0F - i * 1.2F);
                    float angRad = (float) Math.toRadians(angDeg);
                    float len = lengths[i] * spreadEase * wingReveal;
                    float w = widths[i] * (0.72F + 0.28F * wingReveal);

                    // Stagger origin gracefully down the shoulder ridge
                    float x0 = side * (0.16F + i * 0.015F);
                    float y0 = 0.08F - i * 0.075F;
                    float z0 = 0.04F + i * 0.015F;

                    // Sweep outward & gracefully backward (+Z) into a 3D angelic wing bowl!
                    float sweepBack = 0.34F + 0.16F * (1.0F - wingSpread) + i * 0.035F;
                    float x1 = x0 + side * Mth.cos(angRad) * len;
                    float y1 = y0 + Mth.sin(angRad) * len;
                    float z1 = z0 + sweepBack + 0.10F * Mth.sin(t * 0.13F - i * 0.45F);

                    float archY = (0.14F + 0.04F * (anglesDeg.length - i)) * wingSpread;
                    float twistRoll = side * (0.28F + i * 0.05F);

                    // Primary textured translucent Reishi wing feather (Oculus-safe rich saturation!)
                    emitReishiFeatherRibbon(featherVc, cm, cn, x0, y0, z0, x1, y1, z1,
                            w, archY, twistRoll, 7,
                            midR, midG, midB, (int) (238 * wingReveal),
                            cr, cg, cb, (int) (215 * wingReveal));

                    // Luminous additive spine core along every primary feather for spiritual radiance!
                    emitFeatherSpineGlow(glowVc, cm, x0, y0, z0, x1, y1, z1,
                            w * 0.26F, archY, 6,
                            255, 252, 255, (int) (145 * wingReveal),
                            cr, cg, cb, (int) (55 * wingReveal));
                }

                // Imperial Crimson Lineage Individualism: 3 bright inner seraphic wing-crest plumes!
                if (crimson) {
                    float[] innerDeg = { 66.0F, 48.0F, 30.0F };
                    float[] innerLen = { 1.18F, 1.32F, 1.08F };
                    for (int k = 0; k < 3; k++) {
                        float aR = (float) Math.toRadians(Mth.lerp(wingSpread, 78.0F - k * 6.0F, innerDeg[k]) + flap * 10.0F);
                        float len = innerLen[k] * spreadEase * wingReveal;
                        float x0 = side * 0.18F, y0 = 0.10F - k * 0.05F, z0 = 0.00F;
                        float x1 = x0 + side * Mth.cos(aR) * len;
                        float y1 = y0 + Mth.sin(aR) * len;
                        float z1 = z0 + 0.20F;
                        emitReishiFeatherRibbon(featherVc, cm, cn, x0, y0, z0, x1, y1, z1,
                                0.24F * wingReveal, 0.10F * wingSpread, side * 0.20F, 6,
                                255, 236, 242, (int) (235 * wingReveal),
                                255, 92, 138, (int) (195 * wingReveal));
                    }
                }

                // Orbiting clean 4-point Quincy Spirit Stars (replaces blocky floating cubes!)
                int starCount = crimson ? 4 : 3;
                for (int s = 0; s < starCount; s++) {
                    float ph = t * (crimson ? 0.055F : 0.045F) + s * (float) (Math.PI * 2.0 / starCount) + (side > 0 ? 0.0F : 1.57F);
                    float sx = side * (0.78F + 0.58F * (s / (float) starCount) + 0.12F * Mth.cos(ph)) * wingSpread;
                    float sy = 0.35F + 0.42F * Mth.sin(ph) + (s % 2 == 0 ? 0.18F : -0.22F);
                    float sz = 0.28F + 0.14F * Mth.cos(ph * 1.3F);
                    float szStar = (0.085F + 0.025F * Mth.sin(t * 0.28F + s)) * wingReveal;
                    emitStarSpark(glowVc, cm, sx, sy, sz, szStar,
                            255, 252, 255, (int) (230 * wingReveal), cr, cg, cb, (int) (165 * wingReveal));
                }
            }
            chestPose.popPose();
        }

        // 2. Sacred 3D Tilted 28-deg Quincy Heiligenschein Halo floating cleanly above head!
        if (headPose != null && haloEnv > 0.02F) {
            headPose.pushPose();
            // Anchor cleanly above top of head (Y=35.2px in v7 Geo space), tilted 28 deg so clearly visible from eye-level!
            headPose.translate(0.0F, 35.2F / 16.0F, 1.8F / 16.0F);
            headPose.mulPose(Axis.XP.rotationDegrees(-28.0F));
            float spin = crimson ? -t * 1.45F : t * 1.15F;
            headPose.mulPose(Axis.YP.rotationDegrees(spin));
            float hScale = 1.24F * haloEnv * (1.0F + 0.03F * Mth.sin(t * 0.12F));
            headPose.scale(hScale, hScale, hScale);

            VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
            Matrix4f hm = headPose.last().pose();

            // Thick 3D extruded luminous outer halo band (visible from side, front, AND back!)
            emitHaloRing3D(vc, hm, 0.44F, 0.525F, 0.024F, cr, cg, cb, (int) (240 * haloEnv));
            emitHaloRing3D(vc, hm, 0.415F, 0.455F, 0.018F, 255, 252, 255, (int) (248 * haloEnv));
            if (crimson) {
                // Crimson Lineage Individualism: ornate 6-pointed Imperial Star + outer filigree ring!
                emitHaloRing3D(vc, hm, 0.57F, 0.61F, 0.016F, 255, 118, 152, (int) (200 * haloEnv));
                emitHaloStar(vc, hm, 6, 0.68F, 0.115F, 255, 244, 248, (int) (240 * haloEnv), cr, cg, cb, (int) (220 * haloEnv));
            } else {
                // Classic Cyan Lineage Individualism: razor-sharp 5-pointed Sternkreuz + inner ring!
                emitHaloRing3D(vc, hm, 0.26F, 0.305F, 0.016F, 185, 245, 255, (int) (210 * haloEnv));
                emitHaloStar(vc, hm, 5, 0.66F, 0.110F, 245, 253, 255, (int) (240 * haloEnv), cr, cg, cb, (int) (220 * haloEnv));
            }
            headPose.popPose();
        }
    }

    /** Emits a sculpted curved 3D feathered Reishi wing ribbon using vollstandig_reishi_feather.png (double-sided!). */
    private static void emitReishiFeatherRibbon(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                                float x0, float y0, float z0,
                                                float x1, float y1, float z1,
                                                float halfW, float archY, float rollRad, int segs,
                                                int r0, int g0, int b0, int a0,
                                                int r1, int g1, int b1, int a1) {
        if (a0 <= 3 && a1 <= 3) return;
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4F) return;

        Vector3f dir = new Vector3f(dx / len, dy / len, dz / len);
        Vector3f sideA = new Vector3f(dir).cross(new Vector3f(0.0F, 0.0F, 1.0F));
        if (sideA.lengthSquared() < 1e-4F) sideA.set(0.0F, 1.0F, 0.0F);
        else sideA.normalize();
        Vector3f sideB = new Vector3f(dir).cross(sideA).normalize();
        // Roll the feather blade gracefully so it reads thick & volumetric from front, side, AND back angles!
        float cR = Mth.cos(rollRad), sR = Mth.sin(rollRad);
        float nx = sideA.x * cR + sideB.x * sR;
        float ny = sideA.y * cR + sideB.y * sR;
        float nz = sideA.z * cR + sideB.z * sR;

        float px = x0, py = y0, pz = z0;
        float pV = 1.0F;
        int pr = r0, pg = g0, pb = b0, pa = a0;

        for (int s = 1; s <= segs; s++) {
            float u = s / (float) segs;
            float arch = Mth.sin(u * (float) Math.PI) * archY;
            float backCurve = u * u * 0.18F;
            float cx = Mth.lerp(u, x0, x1);
            float cy = Mth.lerp(u, y0, y1) + arch;
            float cz = Mth.lerp(u, z0, z1) + backCurve;

            float cV = 1.0F - u;
            int cr = (int) Mth.lerp(u, r0, r1);
            int cg = (int) Mth.lerp(u, g0, g1);
            int cb = (int) Mth.lerp(u, b0, b1);
            int ca = (int) Mth.lerp(u, a0, a1);

            float lx0 = px - nx * halfW, ly0 = py - ny * halfW, lz0 = pz - nz * halfW;
            float rx0 = px + nx * halfW, ry0 = py + ny * halfW, rz0 = pz + nz * halfW;
            float lx1 = cx - nx * halfW, ly1 = cy - ny * halfW, lz1 = cz - nz * halfW;
            float rx1 = cx + nx * halfW, ry1 = cy + ny * halfW, rz1 = cz + nz * halfW;

            // Front face
            vc.vertex(mat, lx0, ly0, lz0).color(pr, pg, pb, pa).uv(0.0F, pV).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
            vc.vertex(mat, rx0, ry0, rz0).color(pr, pg, pb, pa).uv(1.0F, pV).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
            vc.vertex(mat, rx1, ry1, rz1).color(cr, cg, cb, ca).uv(1.0F, cV).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
            vc.vertex(mat, lx1, ly1, lz1).color(cr, cg, cb, ca).uv(0.0F, cV).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
            // Back face
            vc.vertex(mat, lx1, ly1, lz1).color(cr, cg, cb, ca).uv(0.0F, cV).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
            vc.vertex(mat, rx1, ry1, rz1).color(cr, cg, cb, ca).uv(1.0F, cV).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
            vc.vertex(mat, rx0, ry0, rz0).color(pr, pg, pb, pa).uv(1.0F, pV).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
            vc.vertex(mat, lx0, ly0, lz0).color(pr, pg, pb, pa).uv(0.0F, pV).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();

            px = cx; py = cy; pz = cz;
            pV = cV;
            pr = cr; pg = cg; pb = cb; pa = ca;
        }
    }

    /** Additive white-hot inner Reishi light spine along each feather's curved centerline. */
    private static void emitFeatherSpineGlow(VertexConsumer vc, Matrix4f mat,
                                             float x0, float y0, float z0,
                                             float x1, float y1, float z1,
                                             float baseW, float archY, int segs,
                                             int r0, int g0, int b0, int a0,
                                             int r1, int g1, int b1, int a1) {
        if (a0 <= 3 && a1 <= 3) return;
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4F) return;
        Vector3f dir = new Vector3f(dx / len, dy / len, dz / len);
        Vector3f s1 = new Vector3f(dir).cross(new Vector3f(0.0F, 0.0F, 1.0F));
        if (s1.lengthSquared() < 1e-4F) s1.set(0.0F, 1.0F, 0.0F);
        else s1.normalize();
        Vector3f s2 = new Vector3f(dir).cross(s1).normalize();

        float px = x0, py = y0, pz = z0, pw = baseW * 0.75F;
        int pr = r0, pg = g0, pb = b0, pa = a0;
        for (int s = 1; s <= segs; s++) {
            float u = s / (float) segs;
            float cx = Mth.lerp(u, x0, x1);
            float cy = Mth.lerp(u, y0, y1) + Mth.sin(u * (float) Math.PI) * archY;
            float cz = Mth.lerp(u, z0, z1) + u * u * 0.18F;
            float cw = baseW * (1.0F - u * 0.85F);
            int cr = (int) Mth.lerp(u, r0, r1);
            int cg = (int) Mth.lerp(u, g0, g1);
            int cb = (int) Mth.lerp(u, b0, b1);
            int ca = (int) Mth.lerp(u, a0, a1);

            for (Vector3f n : new Vector3f[]{s1, s2}) {
                vc.vertex(mat, px - n.x * pw, py - n.y * pw, pz - n.z * pw).color(pr, pg, pb, pa).endVertex();
                vc.vertex(mat, px + n.x * pw, py + n.y * pw, pz + n.z * pw).color(pr, pg, pb, pa).endVertex();
                vc.vertex(mat, cx + n.x * cw, cy + n.y * cw, cz + n.z * cw).color(cr, cg, cb, ca).endVertex();
                vc.vertex(mat, cx - n.x * cw, cy - n.y * cw, cz - n.z * cw).color(cr, cg, cb, ca).endVertex();

                vc.vertex(mat, cx - n.x * cw, cy - n.y * cw, cz - n.z * cw).color(cr, cg, cb, ca).endVertex();
                vc.vertex(mat, cx + n.x * cw, cy + n.y * cw, cz + n.z * cw).color(cr, cg, cb, ca).endVertex();
                vc.vertex(mat, px + n.x * pw, py + n.y * pw, pz + n.z * pw).color(pr, pg, pb, pa).endVertex();
                vc.vertex(mat, px - n.x * pw, py - n.y * pw, pz - n.z * pw).color(pr, pg, pb, pa).endVertex();
            }
            px = cx; py = cy; pz = cz; pw = cw;
            pr = cr; pg = cg; pb = cb; pa = ca;
        }
    }

    /** Crisp 3D 4-pointed glowing Quincy energy star spark (replaces blocky floating cubes!). */
    private static void emitStarSpark(VertexConsumer vc, Matrix4f m, float x, float y, float z, float r,
                                      int r0, int g0, int b0, int a0, int r1, int g1, int b1, int a1) {
        if (a0 <= 3) return;
        float w = r * 0.24F;
        // Vertical ray
        vc.vertex(m, x - w, y, z).color(r0, g0, b0, a0).endVertex();
        vc.vertex(m, x + w, y, z).color(r0, g0, b0, a0).endVertex();
        vc.vertex(m, x, y + r * 1.45F, z).color(r1, g1, b1, a1).endVertex();
        vc.vertex(m, x, y + r * 1.45F, z).color(r1, g1, b1, a1).endVertex();
        vc.vertex(m, x + w, y, z).color(r0, g0, b0, a0).endVertex();
        vc.vertex(m, x - w, y, z).color(r0, g0, b0, a0).endVertex();
        vc.vertex(m, x, y - r * 1.45F, z).color(r1, g1, b1, a1).endVertex();
        vc.vertex(m, x, y - r * 1.45F, z).color(r1, g1, b1, a1).endVertex();
        // Horizontal ray
        vc.vertex(m, x, y - w, z).color(r0, g0, b0, a0).endVertex();
        vc.vertex(m, x, y + w, z).color(r0, g0, b0, a0).endVertex();
        vc.vertex(m, x + r * 1.25F, y, z).color(r1, g1, b1, a1).endVertex();
        vc.vertex(m, x + r * 1.25F, y, z).color(r1, g1, b1, a1).endVertex();
        vc.vertex(m, x, y + w, z).color(r0, g0, b0, a0).endVertex();
        vc.vertex(m, x, y - w, z).color(r0, g0, b0, a0).endVertex();
        vc.vertex(m, x - r * 1.25F, y, z).color(r1, g1, b1, a1).endVertex();
        vc.vertex(m, x - r * 1.25F, y, z).color(r1, g1, b1, a1).endVertex();
        // Z-cross ray so visible from side angles
        vc.vertex(m, x, y, z - w).color(r0, g0, b0, a0).endVertex();
        vc.vertex(m, x, y, z + w).color(r0, g0, b0, a0).endVertex();
        vc.vertex(m, x, y + r * 1.45F, z).color(r1, g1, b1, a1).endVertex();
        vc.vertex(m, x, y + r * 1.45F, z).color(r1, g1, b1, a1).endVertex();
        vc.vertex(m, x, y, z + w).color(r0, g0, b0, a0).endVertex();
        vc.vertex(m, x, y, z - w).color(r0, g0, b0, a0).endVertex();
        vc.vertex(m, x, y - r * 1.45F, z).color(r1, g1, b1, a1).endVertex();
        vc.vertex(m, x, y - r * 1.45F, z).color(r1, g1, b1, a1).endVertex();
    }

    /** 3D extruded Heiligenschein ring (flat disc + vertical outer/inner rim wall so crisp from EVERY camera angle!). */
    private static void emitHaloRing3D(VertexConsumer vc, Matrix4f m, float rIn, float rOut, float halfH, int r, int g, int b, int a) {
        if (a <= 3) return;
        int segs = 28;
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (Math.PI * 2.0 * i / segs);
            float a1 = (float) (Math.PI * 2.0 * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            // Horizontal ring (double-sided)
            vc.vertex(m, c0 * rIn, 0.0F, s0 * rIn).color(r, g, b, a).endVertex();
            vc.vertex(m, c0 * rOut, 0.0F, s0 * rOut).color(r, g, b, a).endVertex();
            vc.vertex(m, c1 * rOut, 0.0F, s1 * rOut).color(r, g, b, a).endVertex();
            vc.vertex(m, c1 * rIn, 0.0F, s1 * rIn).color(r, g, b, a).endVertex();

            vc.vertex(m, c1 * rIn, 0.0F, s1 * rIn).color(r, g, b, a).endVertex();
            vc.vertex(m, c1 * rOut, 0.0F, s1 * rOut).color(r, g, b, a).endVertex();
            vc.vertex(m, c0 * rOut, 0.0F, s0 * rOut).color(r, g, b, a).endVertex();
            vc.vertex(m, c0 * rIn, 0.0F, s0 * rIn).color(r, g, b, a).endVertex();

            // Vertical 3D outer rim band (makes the halo bold & visible even at low horizontal camera angles!)
            vc.vertex(m, c0 * rOut, -halfH, s0 * rOut).color(r, g, b, a).endVertex();
            vc.vertex(m, c1 * rOut, -halfH, s1 * rOut).color(r, g, b, a).endVertex();
            vc.vertex(m, c1 * rOut,  halfH, s1 * rOut).color(r, g, b, a).endVertex();
            vc.vertex(m, c0 * rOut,  halfH, s0 * rOut).color(r, g, b, a).endVertex();

            vc.vertex(m, c1 * rOut, -halfH, s1 * rOut).color(r, g, b, a).endVertex();
            vc.vertex(m, c0 * rOut, -halfH, s0 * rOut).color(r, g, b, a).endVertex();
            vc.vertex(m, c0 * rOut,  halfH, s0 * rOut).color(r, g, b, a).endVertex();
            vc.vertex(m, c1 * rOut,  halfH, s1 * rOut).color(r, g, b, a).endVertex();
        }
    }

    private static void emitHaloStar(VertexConsumer vc, Matrix4f m, int points, float outerR, float baseHalfW,
                                     int r0, int g0, int b0, int a0, int r1, int g1, int b1, int a1) {
        for (int i = 0; i < points; i++) {
            float ang = (float) (Math.PI * 2.0 * i / points);
            float dx = Mth.cos(ang), dz = Mth.sin(ang);
            float px = -dz * baseHalfW, pz = dx * baseHalfW;
            float tipX = dx * outerR, tipZ = dz * outerR;
            // Double-sided horizontal star ray
            vc.vertex(m, -px, 0.0F, -pz).color(r0, g0, b0, a0).endVertex();
            vc.vertex(m,  px, 0.0F,  pz).color(r0, g0, b0, a0).endVertex();
            vc.vertex(m, tipX, 0.0F, tipZ).color(r1, g1, b1, a1).endVertex();
            vc.vertex(m, tipX, 0.0F, tipZ).color(r1, g1, b1, a1).endVertex();

            vc.vertex(m,  px, 0.0F,  pz).color(r0, g0, b0, a0).endVertex();
            vc.vertex(m, -px, 0.0F, -pz).color(r0, g0, b0, a0).endVertex();
            vc.vertex(m, tipX, 0.0F, tipZ).color(r1, g1, b1, a1).endVertex();
            vc.vertex(m, tipX, 0.0F, tipZ).color(r1, g1, b1, a1).endVertex();
        }
    }
    private static net.minecraft.client.multiplayer.ClientLevel world;
    private static CameraType previous;
    private static java.lang.reflect.Method setPosition;
    public static volatile boolean reducedVfx = false;
    private QuincyVollstandigVisuals() { }
    public static void init(){dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(Reference.id("quincy_entrance"),4100,Pose::new);}
    private static final class Pose implements dev.kosmx.playerAnim.api.layered.IAnimation {
        private final net.minecraft.client.player.AbstractClientPlayer player;
        Pose(net.minecraft.client.player.AbstractClientPlayer player){this.player=player;}
        @Override public void setupAnim(float partial) { }
        @Override public boolean isActive(){var v=VIEWS.get(player.getId());return world==player.level()&&player.isAlive()&&v!=null&&age(v,0)<180;}
        @Override public dev.kosmx.playerAnim.core.util.Vec3f get3DTransform(String part,dev.kosmx.playerAnim.api.TransformType type,float partial,dev.kosmx.playerAnim.core.util.Vec3f value){
            var v=VIEWS.get(player.getId());if(v==null||!isActive()||type!=dev.kosmx.playerAnim.api.TransformType.ROTATION)return value;
            double t=age(v,partial);float weight=(float)(smooth(t/20)*(1-smooth((t-155)/25)));
            boolean left=player.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT;
            boolean bow=part.equals(left?"leftArm":"rightArm"),string=part.equals(left?"rightArm":"leftArm");
            if(!bow&&!string)return value;
            float x=bow?-1.45F:-1.65F,y=(left?-1:1)*(bow?-.35F:.75F),z=0;
            return new dev.kosmx.playerAnim.core.util.Vec3f(Mth.lerp(weight,value.getX(),x),Mth.lerp(weight,value.getY(),y),Mth.lerp(weight,value.getZ(),z));
        }
    }
    public static void accept(int id,CompoundTag tag){
        var mc=Minecraft.getInstance();if(mc.level==null)return;
        if(world!=mc.level){clear();world=mc.level;}
        if(!tag.contains("age")){VIEWS.remove(id);BURST_TRIGGERED.remove(id);if(mc.player!=null&&id==mc.player.getId())restore();return;}
        VIEWS.put(id,new View(world.getGameTime()-tag.getInt("age"),new Vec3(tag.getDouble("x"),tag.getDouble("y"),tag.getDouble("z")),tag.getFloat("yaw"),tag.getBoolean("active"),tag.getBoolean("crimson"),tag.getInt("steps"),world.getGameTime()-tag.getInt("shotAge")));
    }
    public static int steps(int id){var v=VIEWS.get(id);return v==null?0:v.steps;}
    private static double age(View v,double partial){return world.getGameTime()-v.start+partial;}
    private static View local(){var mc=Minecraft.getInstance();return mc.player==null?null:VIEWS.get(mc.player.getId());}
    private static void restore(){if(previous!=null){Minecraft.getInstance().options.setCameraType(previous);previous=null;}}
    private static void clear(){restore();VIEWS.clear();BURST_TRIGGERED.clear();world=null;}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();
        if(mc.level==null||world!=mc.level){clear();return;}
        VIEWS.entrySet().removeIf(v->world.getEntity(v.getKey())==null);
        var v=local();if(v==null||age(v,0)>=QuincyVollstandigService.ENTRANCE||!mc.player.isAlive())restore();
        else if(previous==null){previous=mc.options.getCameraType();mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);}
    }
    @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles e){
        if(RpgCameraController.isQaOrbitActive())return;
        var mc=Minecraft.getInstance();var v=local();if(previous==null||v==null||world!=mc.level)return;
        double t=age(v,e.getPartialTick());if(t>=180)return;
        Vec3 forward=Vec3.directionFromRotation(0,v.yaw),focus=v.anchor.add(0,1.4,0);
        double opening=smooth(t/40),wide=smooth((t-55)/90),exit=smooth((t-160)/20);
        Vec3 eye=focus.add(forward.scale(Mth.lerp(wide,Mth.lerp(opening,4,2.6),7))).add(0,Mth.lerp(wide,.2,1),0);
        Vec3 normal=mc.player.getEyePosition();
        if(previous!=CameraType.FIRST_PERSON)normal=normal.add(mc.player.getLookAngle().scale(previous==CameraType.THIRD_PERSON_FRONT?4:-4));
        eye=eye.lerp(normal,exit);focus=focus.lerp(normal.add(mc.player.getLookAngle().scale(previous==CameraType.THIRD_PERSON_FRONT?-8:8)),exit);
        var hit=world.clip(new net.minecraft.world.level.ClipContext(mc.player.getEyePosition(),eye,net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,mc.player));
        if(hit.getType()!=net.minecraft.world.phys.HitResult.Type.MISS)eye=hit.getLocation().lerp(mc.player.getEyePosition(),.1);
        try{if(setPosition==null)setPosition=net.minecraftforge.fml.util.ObfuscationReflectionHelper.findMethod(Camera.class,"m_90581_",Vec3.class);setPosition.invoke(e.getCamera(),eye);}
        catch(ReflectiveOperationException|RuntimeException failure){restore();return;}
        Vec3 delta=focus.subtract(eye);e.setYaw((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));e.setPitch((float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance())));e.setRoll(0);
    }
    private static double smooth(double t){t=Mth.clamp(t,0,1);return t*t*(3-2*t);}
    @SubscribeEvent public static void overlay(RenderGuiOverlayEvent.Pre e){var v=local();if(previous!=null&&v!=null&&world==Minecraft.getInstance().level&&age(v,0)<180)e.setCanceled(true);}
    @SubscribeEvent public static void gui(RenderGuiEvent.Post e){
        var v=local();if(previous==null||v==null)return;var mc=Minecraft.getInstance();double age=age(v,mc.getFrameTime());
        if(age>=188)return;var g=e.getGuiGraphics();int w=mc.getWindow().getGuiScaledWidth(),h=mc.getWindow().getGuiScaledHeight();
        // Radiant luminous flash right at the Vollständig COMMIT light-explosion moment (age 154..176)
        if(age>=152&&age<=178){
            double fT=(age-152.0)/26.0;
            float flashEnv=(float)Math.sin(Mth.clamp(fT,0.0,1.0)*Math.PI);
            int fa=Math.max(0,Math.min(138,(int)(flashEnv*flashEnv*138.0F)));
            if(fa>2){
                int flashCol=v.crimson?(fa<<24)|0xFFD2DC:(fa<<24)|0xD6F6FF;
                g.fill(0,0,w,h,flashCol);
            }
        }
        if(age<180){
            int band=(int)(h*.07*Math.min(smooth(age/12),1-smooth((age-160)/20)));
            g.fill(0,0,w,band,0xFF081322);g.fill(0,h-band,w,h,0xFF081322);
            if(age>55&&age<155)g.drawCenteredString(mc.font,"Vollständig",w/2,h-band-20,v.crimson?0xFFD0DE:0xCCF7FF);
        }
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        var mc=Minecraft.getInstance();if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES||world!=mc.level||mc.player==null||reducedVfx)return;
        var type=RenderType.lightning();var buffers=mc.renderBuffers().bufferSource();var out=buffers.getBuffer(type);var matrix=e.getPoseStack().last().pose();Vec3 camera=e.getCamera().getPosition();int count=0;
        for(var entry:VIEWS.entrySet()){
            if(++count>16)break;var entity=world.getEntity(entry.getKey());if(entity==null||!entity.isAlive()||entity.distanceToSqr(mc.player)>64*64)continue;
            var v=entry.getValue();double age=age(v,e.getPartialTick());if(!v.active&&age>=180)continue;
            Vec3 pos=entity.getPosition(e.getPartialTick());
            int wingR=v.crimson?255:110,wingG=v.crimson?68:218,wingB=v.crimson?112:255;

            // Full-Body Circular Transformation Light Column (age 10..176):
            // Covers a complete circular area around the player from ground to sky during buildup (age 10..162),
            // then dissolves cleanly in a radiant burst (age 162..176) revealing the player with raised wings!
            float beamEnv = 0.0F;
            float clearProg = 0.0F;
            if (age >= 10.0 && age <= 176.0) {
                float rise = (float) smooth((age - 10.0) / 14.0);
                if (age > 160.0) {
                    clearProg = (float) Mth.clamp((age - 160.0) / 16.0, 0.0, 1.0);
                }
                float fall = (float) Math.pow(1.0F - clearProg, 1.5);
                beamEnv = rise * fall;
            }
            if (beamEnv > 0.01F) {
                if (age >= 158.0 && BURST_TRIGGERED.add(entry.getKey())) {
                    com.bleachmod.client.compat.PhotonPilotBridge.energyBurst(
                            pos.add(0, 1.3, 0), v.crimson ? 0xFFE8EE : 0xECFAFF, v.crimson ? 0xFF345E : 0x3CD2FF, 5.4F, true);
                }
                Vec3 rel = pos.subtract(camera);
                // Anchor column cleanly down to floor beneath hovering player!
                Vec3 colBase = rel.add(0.0, -1.65, 0.0);
                float spinRad = (float) ((world.getGameTime() + e.getPartialTick()) * (v.crimson ? -0.055 : 0.045));
                double colH = 68.0;
                // Wide circular column enveloping the entire player + full area around them (expands slightly as it clears!)
                double outerR = (1.48 + 0.55 * clearProg) * (0.35 + 0.65 * Math.min(1.0, (age - 10.0) / 14.0));
                double innerR = (1.02 + 0.35 * clearProg) * (0.35 + 0.65 * Math.min(1.0, (age - 10.0) / 14.0));

                // 1) Wide smooth 20-sided translucent lineage-colored circular light column wall
                circularColumn(out, matrix, colBase, outerR, colH, spinRad, wingR, wingG, wingB, (int) (112 * beamEnv));
                // 2) Luminous bright white-tinted inner transformation curtain covering the player completely!
                circularColumn(out, matrix, colBase, innerR, colH, -spinRad * 0.7F, 255, 252, 255, (int) (132 * beamEnv));
                // 3) Glowing circular ground sigil ring defining the full transformation area around the player
                ringQuad(out, matrix, colBase.add(0, 0.06, 0), outerR + 0.08, 0.16, 255, 252, 255, (int) (210 * beamEnv));
                ringQuad(out, matrix, colBase.add(0, 0.08, 0), outerR * 0.72, 0.10, wingR, wingG, wingB, (int) (185 * beamEnv));
                // 4) 4 crisp rising spiral light ribbons climbing up the circular column wall
                for (int rib = 0; rib < 4; rib++) {
                    double baseAng = spinRad * 1.8 + rib * (Math.PI * 0.5);
                    double rx0 = Math.cos(baseAng) * (outerR * 0.94);
                    double rz0 = Math.sin(baseAng) * (outerR * 0.94);
                    double rx1 = Math.cos(baseAng + 0.16) * (outerR * 0.94);
                    double rz1 = Math.sin(baseAng + 0.16) * (outerR * 0.94);
                    int ra = (int) (155 * beamEnv);
                    out.vertex(matrix, (float) (colBase.x + rx0), (float) colBase.y, (float) (colBase.z + rz0)).color(255, 252, 255, ra).endVertex();
                    out.vertex(matrix, (float) (colBase.x + rx1), (float) colBase.y, (float) (colBase.z + rz1)).color(255, 252, 255, ra).endVertex();
                    out.vertex(matrix, (float) (colBase.x + rx1), (float) (colBase.y + colH), (float) (colBase.z + rz1)).color(wingR, wingG, wingB, ra / 3).endVertex();
                    out.vertex(matrix, (float) (colBase.x + rx0), (float) (colBase.y + colH), (float) (colBase.z + rz0)).color(wingR, wingG, wingB, ra / 3).endVertex();
                }
            }

            // 5) Crisp outward emergence shock-rings right as the light column finishes and the wings flare open (age 158..188)!
            if (age >= 158.0 && age <= 190.0) {
                Vec3 rel = pos.subtract(camera);
                for (int ring = 0; ring < 3; ring++) {
                    double rProg = Mth.clamp((age - 158.0 - ring * 3.5) / 24.0, 0.0, 1.0);
                    if (rProg <= 0.0 || rProg >= 1.0) continue;
                    double rad = 1.15 + (4.2 + ring * 1.1) * (1.0 - Math.pow(1.0 - rProg, 2.4));
                    double ry = -0.35 + ring * 1.05 + rProg * 1.45;
                    int ra = (int) (205 * (1.0 - rProg));
                    ringQuad(out, matrix, rel.add(0, ry, 0), rad, 0.15 * (1.0 - 0.45 * rProg), ring == 0 ? 255 : wingR, ring == 0 ? 252 : wingG, ring == 0 ? 255 : wingB, ra);
                }
            }
        }
        buffers.endBatch(type);
    }

    /** Smooth 20-sided circular full-body transformation light column (double-sided & uniform radiant luminance!). */
    private static void circularColumn(VertexConsumer out, Matrix4f m, Vec3 c, double r, double h, float rotRad,
                                       int cr, int cg, int cb, int alpha) {
        if (alpha <= 3 || r <= 0.02) return;
        int sides = 20;
        int topA = Math.max(0, (int) (alpha * 0.58));
        float y0 = (float) c.y, y1 = (float) (c.y + h);
        for (int i = 0; i < sides; i++) {
            double a0 = rotRad + Math.PI * 2.0 * i / sides;
            double a1 = rotRad + Math.PI * 2.0 * (i + 1) / sides;
            float x0 = (float) (c.x + Math.cos(a0) * r), z0 = (float) (c.z + Math.sin(a0) * r);
            float x1 = (float) (c.x + Math.cos(a1) * r), z1 = (float) (c.z + Math.sin(a1) * r);
            out.vertex(m, x0, y0, z0).color(cr, cg, cb, alpha).endVertex();
            out.vertex(m, x1, y0, z1).color(cr, cg, cb, alpha).endVertex();
            out.vertex(m, x1, y1, z1).color(cr, cg, cb, topA).endVertex();
            out.vertex(m, x0, y1, z0).color(cr, cg, cb, topA).endVertex();
            // Back winding so inner wall glows smoothly too!
            out.vertex(m, x1, y0, z1).color(cr, cg, cb, alpha).endVertex();
            out.vertex(m, x0, y0, z0).color(cr, cg, cb, alpha).endVertex();
            out.vertex(m, x0, y1, z0).color(cr, cg, cb, topA).endVertex();
            out.vertex(m, x1, y1, z1).color(cr, cg, cb, topA).endVertex();
        }
    }
    private static void diamond(VertexConsumer out,org.joml.Matrix4f m,Vec3 c,Vec3 axis,Vec3 a,Vec3 b,int r,int g,int bl,int alpha){
        if(alpha<=3)return;
        Vec3[] ring={c.add(a),c.add(b),c.subtract(a),c.subtract(b)};
        for(int sign:new int[]{-1,1})for(int i=0;i<4;i++){
            Vec3 tip=c.add(axis.scale(sign));for(Vec3 p:new Vec3[]{tip,ring[i],ring[(i+1)%4],tip})out.vertex(m,(float)p.x,(float)p.y,(float)p.z).color(r,g,bl,alpha).endVertex();
        }
    }
    private static void pillar(VertexConsumer out,org.joml.Matrix4f m,Vec3 c,double r,double h,int cr,int cg,int cb,int alpha){
        if(alpha<=3||r<=0.02)return;
        int sides=14;int topA=Math.max(0,alpha/4);
        for(int i=0;i<sides;i++){
            double a0=Math.PI*2.0*i/sides,a1=Math.PI*2.0*(i+1)/sides;
            Vec3 b0=c.add(Math.cos(a0)*r,0,Math.sin(a0)*r),b1=c.add(Math.cos(a1)*r,0,Math.sin(a1)*r);
            Vec3 t1=b1.add(0,h,0),t0=b0.add(0,h,0);
            out.vertex(m,(float)b0.x,(float)b0.y,(float)b0.z).color(cr,cg,cb,alpha).endVertex();
            out.vertex(m,(float)b1.x,(float)b1.y,(float)b1.z).color(cr,cg,cb,alpha).endVertex();
            out.vertex(m,(float)t1.x,(float)t1.y,(float)t1.z).color(cr,cg,cb,topA).endVertex();
            out.vertex(m,(float)t0.x,(float)t0.y,(float)t0.z).color(cr,cg,cb,topA).endVertex();
        }
    }
    private static void ringQuad(VertexConsumer out,org.joml.Matrix4f m,Vec3 c,double r,double w,int cr,int cg,int cb,int alpha){
        if(alpha<=3)return;
        int segs=24;double in=Math.max(0.05,r-w),ex=r+w;
        for(int i=0;i<segs;i++){
            double a0=Math.PI*2.0*i/segs,a1=Math.PI*2.0*(i+1)/segs;
            double c0=Math.cos(a0),s0=Math.sin(a0),c1=Math.cos(a1),s1=Math.sin(a1);
            out.vertex(m,(float)(c.x+c0*in),(float)c.y,(float)(c.z+s0*in)).color(cr,cg,cb,alpha).endVertex();
            out.vertex(m,(float)(c.x+c0*ex),(float)c.y,(float)(c.z+s0*ex)).color(cr,cg,cb,alpha).endVertex();
            out.vertex(m,(float)(c.x+c1*ex),(float)c.y,(float)(c.z+s1*ex)).color(cr,cg,cb,alpha).endVertex();
            out.vertex(m,(float)(c.x+c1*in),(float)c.y,(float)(c.z+s1*in)).color(cr,cg,cb,alpha).endVertex();
        }
    }
}
