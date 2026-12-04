package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.client.compat.OculusShadowState;
import com.bleachmod.client.compat.PhotonPilotBridge;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Zanka no Tachi: Nishi — Zanjitsu Gokui (15,000,000 C Solar Cloak) Renderer for Articulated Humanoid v7.
 *
 * Uses our custom seamless anime flame-lick texture (textures/entity/zanjitsu_flame.png) with live vertical
 * UV scrolling over sculpted continuous organic surfaces faithful to Yamamoto Genryusai's silhouette:
 *  - Zone A: Monumental Broad Arched Multi-Lobe Solar Flame-Wings (~2.05 blocks/side, curved S-arch with wavy lower hem)
 *  - Zone B: Towering Organic Crown Flame Curtain behind neck & shoulders (framing face/head cleanly)
 *  - Zone C: Continuous 16-Sided Sculpted Flared Flame Robe + Curling Lower Skirt Flares (ZERO vertical gap strips!)
 *  - Zone D: Thin Sinuous Vertical Heat-Shimmer Wisp rising straight up off the exact charred katana blade center
 *  - Plus 64 Drifting White-Gold Solar Star-Embers & Heat-Explosion Emergence Burst on Army of the Dead cast!
 */
public final class ZanjitsuGokuiCloakRenderer {
    private static final ResourceLocation FLAME_TEX = Reference.id("textures/entity/zanjitsu_flame.png");

    private static final class CloakTypes extends RenderType {
        private CloakTypes() {
            super("zanjitsu_unused", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, true, () -> {}, () -> {});
        }

        /** Oculus-bloom-safe translucent scrolling anime flame texture (preserves saturated gold/orange/crimson licks!). */
        static final RenderType FLAME_SHEET = RenderType.entityTranslucent(FLAME_TEX);

        /** Controlled additive incandescent white-yellow solar rim, shock-rings & drifting star-sparks. */
        static final RenderType FLAME_GLOW = create(
                "bleach_zanjitsu_glow",
                DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.QUADS,
                8192,
                false,
                true,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                        .setTransparencyState(ADDITIVE_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setOutputState(PARTICLES_TARGET)
                        .createCompositeState(false)
        );
    }

    private record PreviewState(long startTick, int durationTicks) { }
    private static final Map<UUID, PreviewState> PREVIEW = new HashMap<>();
    private static final Map<UUID, Long> LAST_BURST_TICK = new HashMap<>();

    private ZanjitsuGokuiCloakRenderer() { }

    public static void triggerPreview(UUID playerId, int durationTicks) {
        var mc = Minecraft.getInstance();
        if (playerId == null || mc.level == null) return;
        PREVIEW.put(playerId, new PreviewState(mc.level.getGameTime(), Math.max(20, durationTicks)));
    }

    public static void clear() {
        PREVIEW.clear();
        LAST_BURST_TICK.clear();
    }

    public static float[] activeTiming(AbstractClientPlayer player, float partialTick) {
        if (player == null || player.level() == null) return null;
        long now = player.level().getGameTime();
        var minami = ElementalActionVisuals.activeMinami(player);
        if (minami != null) {
            float age = ElementalActionVisuals.age(minami, partialTick);
            if (age >= 0.0F && age < minami.duration()) {
                return new float[]{age, (float) minami.duration()};
            }
        }
        PreviewState pv = PREVIEW.get(player.getUUID());
        if (pv != null) {
            float age = (now - pv.startTick) + partialTick;
            if (age >= 0.0F && age < pv.durationTicks) {
                return new float[]{age, (float) pv.durationTicks};
            }
            if (age >= pv.durationTicks) {
                PREVIEW.remove(player.getUUID());
            }
        }
        return null;
    }

    public static boolean isActive(AbstractClientPlayer player) {
        return activeTiming(player, 0.0F) != null;
    }

    public static void render(AbstractClientPlayer player,
                              PoseStack chestPose,
                              PoseStack hipsPose,
                              PoseStack bladePose,
                              MultiBufferSource buffers,
                              float partialTick) {
        if (player == null || player.isInvisible() || player.isSpectator() || !player.isAlive()) return;
        if (OculusShadowState.isShadowPass()) return;

        float[] timing = activeTiming(player, partialTick);
        if (timing == null) return;

        float cloakAge = timing[0];
        float duration = timing[1];
        float t = player.tickCount + partialTick;

        float ignite = Mth.clamp(cloakAge / 9.0F, 0.0F, 1.0F);
        float igniteEase = 1.0F - (1.0F - ignite) * (1.0F - ignite) * (1.0F - ignite);
        float fadeOut = Mth.clamp((duration - cloakAge) / 18.0F, 0.0F, 1.0F);
        float env = igniteEase * fadeOut;
        if (env <= 0.01F) return;

        if (cloakAge <= 4.0F) {
            long gt = player.level().getGameTime();
            Long last = LAST_BURST_TICK.get(player.getUUID());
            if (last == null || gt - last > 30L) {
                LAST_BURST_TICK.put(player.getUUID(), gt);
                PhotonPilotBridge.energyBurst(player.position().add(0.0, 1.15, 0.0), 0xFFFFD8, 0xFF7B14, 5.6F, true);
            }
        }

        Minecraft mc = Minecraft.getInstance();
        boolean firstPersonLocal = player == mc.player && mc.options.getCameraType() == CameraType.FIRST_PERSON;
        float alphaScale = firstPersonLocal ? 0.25F : 1.0F;
        float vScroll = -(t * 0.042F);

        VertexConsumer sheetVc = buffers.getBuffer(CloakTypes.FLAME_SHEET);
        VertexConsumer glowVc = buffers.getBuffer(CloakTypes.FLAME_GLOW);

        // =========================================================================
        // 0. HEAT-EXPLOSION EMERGENCE BURST (cloakAge 0..24 ticks!)
        // =========================================================================
        if (cloakAge < 24.0F && hipsPose != null) {
            hipsPose.pushPose();
            hipsPose.translate(0.0F, 12.0F / 16.0F, 0.0F);
            Matrix4f bm = hipsPose.last().pose();
            float bProg = Mth.clamp(cloakAge / 22.0F, 0.0F, 1.0F);
            float bEnv = (float) Math.pow(1.0F - bProg, 1.35);
            for (int rIdx = 0; rIdx < 3; rIdx++) {
                float rDelay = rIdx * 2.5F;
                float rp = Mth.clamp((cloakAge - rDelay) / 18.0F, 0.0F, 1.0F);
                if (rp <= 0.0F || rp >= 1.0F) continue;
                float rad = 0.48F + (2.95F + rIdx * 0.90F) * (1.0F - (1.0F - rp) * (1.0F - rp));
                float ry = -0.60F + rIdx * 0.56F + rp * 0.45F;
                float rw = (0.24F - 0.04F * rIdx) * (1.0F - 0.45F * rp);
                float ra = (1.0F - rp) * (1.0F - rp) * alphaScale;
                emitHorizontalRing(glowVc, bm, ry, rad, rw, 255, 210 - rIdx * 38, 75 - rIdx * 20, (int) (185 * ra));
            }
            for (int i = 0; i < 10; i++) {
                float ang = i * (float) (Math.PI * 2.0 / 10.0) + 0.15F;
                float len = 0.85F + 2.20F * (float) Math.sqrt(bProg);
                float dx = Mth.cos(ang), dz = Mth.sin(ang);
                emitGlowRibbon(glowVc, bm,
                        dx * 0.25F, -0.35F, dz * 0.25F,
                        dx * len, 0.55F + 0.70F * bProg, dz * len,
                        0.32F * bEnv, 6, t * 0.35F + i, 0.14F,
                        255, 224, 115, (int) (175 * bEnv * alphaScale),
                        255, 95, 10, (int) (35 * bEnv * alphaScale));
            }
            hipsPose.popPose();
        }

        // =========================================================================
        // 1. ZONE A & B — MONUMENTAL ARCHED FLAME-WINGS + CROWN FLAME CURTAIN
        // =========================================================================
        if (chestPose != null) {
            chestPose.pushPose();
            chestPose.translate(0.0F, 19.8F / 16.0F, 1.6F / 16.0F);
            Matrix4f cm = chestPose.last().pose();
            Matrix3f cn = chestPose.last().normal();

            float sc = 0.55F + 0.45F * env;
            int bodyA = (int) (242 * env * alphaScale);
            int rimA = (int) (110 * env * alphaScale);

            for (int side : new int[]{-1, 1}) {
                // PRIMARY MONUMENTAL ARCHED FLAME-WING SHEET (broad, organic, sweeping wide & curving softly at tips — exact Yamamoto reference!)
                // Outer rich anime flame sheet (front-facing curved curtain)
                emitArchedFlameWing(sheetVc, cm, cn, side, sc, t, vScroll, 0.08F, 1.00F, 255, 244, 210, bodyA);
                // Secondary slightly offset depth layer (gives lush 3D volume from side & 3/4 angles!)
                emitArchedFlameWing(sheetVc, cm, cn, side, sc * 0.94F, t + 1.4F, vScroll * 1.15F, 0.24F, 0.82F, 255, 218, 165, (int) (bodyA * 0.85F));

                // Soft glowing white-yellow outer sun halo tracing the upper ridge of the flame wing
                float sway = Mth.sin(t * 0.16F + side * 0.9F) * 0.08F;
                emitGlowRibbon(glowVc, cm,
                        side * 0.20F, 0.05F, 0.18F,
                        side * (2.02F * sc), (0.86F + sway) * sc, 0.36F,
                        0.46F * sc, 8, t * 0.24F + side, 0.14F,
                        255, 246, 165, rimA,
                        255, 196, 60, rimA / 4);

                // TOWERING SHOULDER FLAME PLUMES framing both sides of the neck/head!
                emitCurvedFlameCurtain(sheetVc, cm, cn,
                        side * 0.14F, 0.04F, 0.14F,
                        side * (0.64F * sc), 0.12F, 0.22F,
                        1.26F * sc, 0.34F * sc, t * 0.22F + side * 1.3F, vScroll * 1.25F,
                        255, 245, 215, bodyA);
            }

            // CENTRAL CROWN FLAME CURTAIN rising high behind head/nape (framing face cleanly!)
            emitCurvedFlameCurtain(sheetVc, cm, cn,
                    -0.36F * sc, 0.10F, 0.22F,
                     0.36F * sc, 0.10F, 0.22F,
                    1.34F * sc, 0.20F * sc, t * 0.20F, vScroll * 1.30F,
                    255, 246, 220, bodyA);

            chestPose.popPose();
        }

        // =========================================================================
        // 2. ZONE C — CONTINUOUS 16-SIDED SCULPTED FLARED FLAME ROBE + SKIRT FLARES
        // =========================================================================
        if (hipsPose != null) {
            hipsPose.pushPose();
            hipsPose.translate(0.0F, 12.0F / 16.0F, 0.0F);
            Matrix4f hm = hipsPose.last().pose();
            Matrix3f hn = hipsPose.last().normal();

            // Continuous sculpted 16-sided flared flame mantle wrapping smoothly from shoulders down to ankles!
            // Zero vertical gap strips — organic wavy lower hem flaring wide around knees/ankles like Yamamoto's robe!
            emitContinuousFlameRobe(sheetVc, hm, hn, env, alphaScale, firstPersonLocal, t, vScroll, 1.00F, 255, 245, 218, (int) (232 * env * alphaScale));
            // Slightly larger outer wispy heat-veil layer with faster upward flame scroll for animated depth!
            emitContinuousFlameRobe(sheetVc, hm, hn, env, alphaScale, firstPersonLocal, t + 1.8F, vScroll * 1.35F, 1.14F, 255, 224, 172, (int) (138 * env * alphaScale));

            // BROAD CURLING LOWER SKIRT FLAME FLARES sweeping outward & up on both flanks (reference signature!)
            for (int side : new int[]{-1, 1}) {
                emitCurvedFlameCurtain(sheetVc, hm, hn,
                        side * 0.36F, -0.68F, -0.06F,
                        side * (1.22F * env), -0.32F, 0.26F,
                        0.96F * env, 0.26F * env, t * 0.26F + side * 2.1F, vScroll * 1.2F,
                        255, 242, 205, (int) (235 * env * alphaScale));
            }

            // =========================================================================
            // 3. 64 DRIFTING WHITE-GOLD SOLAR STAR-EMBERS AROUND MANTLE
            // =========================================================================
            if (!firstPersonLocal) {
                for (int s = 0; s < 64; s++) {
                    float life = ((t * 0.021F) + s * 0.173F) % 1.0F;
                    float angle = s * 2.39996F + t * 0.025F;
                    float rad = 0.68F + (1.32F * ((s * 37) % 10) / 10.0F) + life * 0.55F;
                    float sx = Mth.cos(angle) * rad * (1.0F + 0.32F * Mth.sin(s));
                    float sz = Mth.sin(angle) * rad * 0.68F + 0.14F;
                    float sy = -0.58F + life * 2.68F + 0.14F * Mth.sin(s * 1.7F);
                    float sparkAlpha = (float) Math.sin(life * Math.PI) * env;
                    float size = (0.025F + 0.018F * (s % 3)) * sparkAlpha;
                    if (size <= 0.004F) continue;
                    emitSparkDiamond(glowVc, hm, sx, sy, sz, size, 255, 252, 206, (int) (228 * sparkAlpha));
                }
            }
            hipsPose.popPose();
        }

        // =========================================================================
        // 4. ZONE D — EXACT BLADE-LOCKED SCORCHED KATANA VERTICAL HEAT WISP!
        //    (bladePose has +Y = exact physical katana axis from tsuba y=-0.03 to tip y=+1.26!)
        // =========================================================================
        if (bladePose != null) {
            bladePose.pushPose();
            Matrix4f bm = bladePose.last().pose();
            Matrix3f bn = bladePose.last().normal();
            // Thin smoldering ember aura hugging the physical blade length (y = 0.04 .. 1.24)
            emitGlowRibbon(glowVc, bm,
                    0.0F, 0.04F, 0.0F,
                    0.0F, 1.24F, 0.0F,
                    0.036F * env, 6, t * 0.42F, 0.012F,
                    255, 196, 48, (int) (185 * env),
                    240, 82, 12, (int) (95 * env));

            // Transform world-up (+Y in root space) into exact blade space so the sinuous flame wisp
            // ALWAYS rises straight upward off the exact center of the scorched blade (y = 0.64), just like the reference!
            Vector3f upLocal = new Vector3f(0.0F, 1.0F, 0.0F).mulTranspose(bn).normalize();
            float midY = 0.64F;
            float wispH = 0.78F * env;
            float ex = upLocal.x * wispH;
            float ey = midY + upLocal.y * wispH;
            float ez = upLocal.z * wispH;

            // Textured sinuous flame tendril + subtle bright sun-gold core
            emitTexturedFlameTendril(sheetVc, bm, bn, 0.0F, midY, 0.0F, ex, ey, ez,
                    0.12F * env, 8, t * 0.42F, 0.045F, vScroll * 1.6F, 255, 248, 215, (int) (235 * env));
            emitGlowRibbon(glowVc, bm, 0.0F, midY, 0.0F, ex, ey, ez,
                    0.052F * env, 7, t * 0.42F, 0.045F,
                    255, 250, 185, (int) (160 * env),
                    255, 155, 32, (int) (35 * env));
            bladePose.popPose();
        }
    }

    /**
     * Emits a continuous sculpted 16-sided flared flame robe wrapping smoothly around the player from upper chest
     * down to the ankles, with live upward UV scrolling and organic wavy flame hem (ZERO separated vertical strips!).
     */
    private static void emitContinuousFlameRobe(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                                float env, float alphaScale, boolean firstPersonLocal,
                                                float t, float vScroll, float radScale,
                                                int r, int g, int b, int baseAlpha) {
        if (baseAlpha <= 3) return;
        int segs = 16;
        int rings = 6;
        // Sculpted hourglass-to-flared-hem profile: hugs upper chest, opens around waist, flares dramatically at ankles!
        float[] ringY = { -0.68F, -0.40F, -0.10F,  0.18F,  0.44F,  0.68F };
        float[] ringR = {  0.88F,  0.68F,  0.54F,  0.47F,  0.44F,  0.38F };
        float[] ringA = {  0.96F,  1.00F,  0.96F,  0.86F,  0.68F,  0.15F };

        for (int ri = 0; ri < rings - 1; ri++) {
            float y0 = ringY[ri], y1 = ringY[ri + 1];
            float r0 = ringR[ri] * radScale * (0.65F + 0.35F * env);
            float r1 = ringR[ri + 1] * radScale * (0.65F + 0.35F * env);
            float v0 = 1.0F - (ri / (float) (rings - 1)) * 0.85F + vScroll;
            float v1 = 1.0F - ((ri + 1) / (float) (rings - 1)) * 0.85F + vScroll;

            for (int i = 0; i < segs; i++) {
                float a0 = i * (float) (Math.PI * 2.0 / segs);
                float a1 = (i + 1) * (float) (Math.PI * 2.0 / segs);
                float s0 = Mth.sin(a0), c0 = Mth.cos(a0); // +Z = back, -Z = front
                float s1 = Mth.sin(a1), c1 = Mth.cos(a1);
                float avgZ = (c0 + c1) * 0.5F;
                if (firstPersonLocal && avgZ < -0.25F) continue;

                // Keep front chest slightly more translucent so the player's body & 1H Bankai sword arm stay crisp!
                float frontFade = (avgZ < -0.40F && ri >= 2) ? 0.58F : (avgZ < -0.40F ? 0.82F : 1.0F);
                int alpha0 = (int) (baseAlpha * ringA[ri] * frontFade);
                int alpha1 = (int) (baseAlpha * ringA[ri + 1] * frontFade);

                // Subtle organic heat undulation along robe silhouette
                float w00 = 1.0F + 0.08F * Mth.sin(t * 0.24F + a0 * 3.0F + ri);
                float w10 = 1.0F + 0.08F * Mth.sin(t * 0.24F + a1 * 3.0F + ri);
                float w01 = 1.0F + 0.08F * Mth.sin(t * 0.24F + a0 * 3.0F + (ri + 1));
                float w11 = 1.0F + 0.08F * Mth.sin(t * 0.24F + a1 * 3.0F + (ri + 1));

                // Tile texture cleanly 4x around circumference so flame tongues look crisp & never stretched
                float u0 = (i / (float) segs) * 4.0F;
                float u1 = ((i + 1) / (float) segs) * 4.0F;

                float x00 = s0 * r0 * w00, z00 = c0 * r0 * w00;
                float x10 = s1 * r0 * w10, z10 = c1 * r0 * w10;
                float x11 = s1 * r1 * w11, z11 = c1 * r1 * w11;
                float x01 = s0 * r1 * w01, z01 = c0 * r1 * w01;

                emitTexturedQuadDoubleSided(vc, mat, norm,
                        x00, y0, z00, u0, v0, r, g, b, alpha0,
                        x10, y0, z10, u1, v0, r, g, b, alpha0,
                        x11, y1, z11, u1, v1, r, g, b, alpha1,
                        x01, y1, z01, u0, v1, r, g, b, alpha1);
            }
        }
    }

    /**
     * Emits Yamamoto's signature broad, sweeping arched multi-lobe Solar Flame-Wing using zanjitsu_flame.png!
     * Curves grandly outward to ±2.05 blocks with a billowing upper flame crest and curving outer tip (ZERO rigid V-sticks!).
     */
    private static void emitArchedFlameWing(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                            int side, float sc, float t, float vScroll,
                                            float zBase, float heightScale,
                                            int r, int g, int b, int baseAlpha) {
        if (baseAlpha <= 3) return;
        int segs = 10;
        float span = 2.08F * sc;

        float[] bx = new float[segs + 1], by = new float[segs + 1], bz = new float[segs + 1];
        float[] tx = new float[segs + 1], ty = new float[segs + 1], tz = new float[segs + 1];

        for (int i = 0; i <= segs; i++) {
            float u = i / (float) segs;
            float flutter = Mth.sin(t * 0.22F - u * 4.2F + side * 1.1F) * 0.075F * u;
            float x = side * (0.14F + span * u);
            // Arch gracefully upward to peak around u=0.55, then curve majestically outward & slightly downward at wingtip!
            float archCurve = Mth.sin(u * (float) Math.PI * 0.84F) * 0.82F - 0.14F * u * u;
            float lowerY = (-0.28F + archCurve * 0.92F + flutter) * sc;
            // Broad billowing flame sheet thickness (thickest across mid-wing, tapering cleanly at tip!)
            float bandH = (0.68F + 0.42F * Mth.sin(u * (float) Math.PI * 0.92F)) * (1.0F - 0.58F * u * u) * heightScale * sc;
            float upperY = lowerY + bandH + 0.08F * Mth.cos(t * 0.26F - u * 5.0F) * sc;

            // Graceful 3D bowl sweep backward (+Z) so wings read dramatic from front, side, AND back!
            float zBot = zBase + 0.24F * u + 0.14F * u * u + flutter * 0.4F;
            float zTop = zBot + 0.12F * Mth.sin(u * (float) Math.PI) + 0.05F;

            bx[i] = x; by[i] = lowerY; bz[i] = zBot;
            tx[i] = x + side * 0.08F * u; ty[i] = upperY; tz[i] = zTop;
        }

        for (int i = 0; i < segs; i++) {
            float u0 = (i / (float) segs) * 2.2F;
            float u1 = ((i + 1) / (float) segs) * 2.2F;
            float tipFade0 = i == 0 ? 0.85F : (1.0F - 0.20F * (i / (float) segs));
            float tipFade1 = (i + 1) == segs ? 0.25F : (1.0F - 0.20F * ((i + 1) / (float) segs));
            int aBot0 = (int) (baseAlpha * tipFade0);
            int aBot1 = (int) (baseAlpha * tipFade1);
            int aTop0 = (int) (baseAlpha * 0.92F * tipFade0);
            int aTop1 = (int) (baseAlpha * 0.92F * tipFade1);

            float vBot = 0.96F + vScroll;
            float vTop = 0.04F + vScroll;

            emitTexturedQuadDoubleSided(vc, mat, norm,
                    bx[i],     by[i],     bz[i],     u0, vBot, r, g, b, aBot0,
                    bx[i + 1], by[i + 1], bz[i + 1], u1, vBot, r, g, b, aBot1,
                    tx[i + 1], ty[i + 1], tz[i + 1], u1, vTop, r, g, b, aTop1,
                    tx[i],     ty[i],     tz[i],     u0, vTop, r, g, b, aTop0);
        }
    }

    /** Emits a broad curved vertical flame curtain (used for Crown flames & lower curling skirt flares). */
    private static void emitCurvedFlameCurtain(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                               float x0, float y0, float z0,
                                               float x1, float y1, float z1,
                                               float height, float archBack, float phase, float vScroll,
                                               int r, int g, int b, int baseAlpha) {
        if (baseAlpha <= 3) return;
        int segs = 6;
        for (int i = 0; i < segs; i++) {
            float f0 = i / (float) segs;
            float f1 = (i + 1) / (float) segs;
            float bx0 = Mth.lerp(f0, x0, x1);
            float by0 = Mth.lerp(f0, y0, y1);
            float bz0 = Mth.lerp(f0, z0, z1) + Mth.sin(f0 * (float) Math.PI) * archBack;
            float bx1 = Mth.lerp(f1, x0, x1);
            float by1 = Mth.lerp(f1, y0, y1);
            float bz1 = Mth.lerp(f1, z0, z1) + Mth.sin(f1 * (float) Math.PI) * archBack;

            float w0 = Mth.sin(phase + f0 * 4.5F) * 0.07F;
            float w1 = Mth.sin(phase + f1 * 4.5F) * 0.07F;
            float h0 = height * (0.72F + 0.28F * Mth.sin(f0 * (float) Math.PI));
            float h1 = height * (0.72F + 0.28F * Mth.sin(f1 * (float) Math.PI));

            float u0 = f0 * 1.4F;
            float u1 = f1 * 1.4F;
            float vBot = 0.96F + vScroll;
            float vTop = 0.04F + vScroll;

            emitTexturedQuadDoubleSided(vc, mat, norm,
                    bx0, by0, bz0, u0, vBot, r, g, b, baseAlpha,
                    bx1, by1, bz1, u1, vBot, r, g, b, baseAlpha,
                    bx1 + w1, by1 + h1, bz1 + 0.08F, u1, vTop, r, g, b, (int) (baseAlpha * 0.85F),
                    bx0 + w0, by0 + h0, bz0 + 0.08F, u0, vTop, r, g, b, (int) (baseAlpha * 0.85F));
        }
    }

    /** Emits a sinuous crossed-plane flame tendril rising off the scorched Zanka no Tachi blade! */
    private static void emitTexturedFlameTendril(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                                 float x0, float y0, float z0,
                                                 float x1, float y1, float z1,
                                                 float baseW, int segs, float phase, float waveAmp, float vScroll,
                                                 int r, int g, int b, int baseAlpha) {
        if (baseAlpha <= 3) return;
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4F) return;
        Vector3f axis = new Vector3f(dx / len, dy / len, dz / len);
        Vector3f ref = Math.abs(axis.y) < 0.9F ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
        Vector3f sideA = new Vector3f(axis).cross(ref).normalize();
        Vector3f sideB = new Vector3f(axis).cross(sideA).normalize();

        float px = x0, py = y0, pz = z0, pw = baseW * 0.85F, pv = 0.96F + vScroll;
        int pa = baseAlpha;
        for (int s = 1; s <= segs; s++) {
            float u = s / (float) segs;
            float wave = Mth.sin(u * 6.0F - phase) * waveAmp * u;
            float wave2 = Mth.cos(u * 5.0F - phase * 1.1F) * waveAmp * 0.65F * u;
            float cx = Mth.lerp(u, x0, x1) + sideA.x * wave + sideB.x * wave2;
            float cy = Mth.lerp(u, y0, y1) + sideA.y * wave + sideB.y * wave2;
            float cz = Mth.lerp(u, z0, z1) + sideA.z * wave + sideB.z * wave2;
            float cw = baseW * (1.0F - 0.72F * u);
            float cv = Mth.lerp(u, 0.96F, 0.04F) + vScroll;
            int ca = (int) (baseAlpha * (1.0F - 0.55F * u));

            for (Vector3f n : new Vector3f[]{sideA, sideB}) {
                emitTexturedQuadDoubleSided(vc, mat, norm,
                        px - n.x * pw, py - n.y * pw, pz - n.z * pw, 0.15F, pv, r, g, b, pa,
                        px + n.x * pw, py + n.y * pw, pz + n.z * pw, 0.85F, pv, r, g, b, pa,
                        cx + n.x * cw, cy + n.y * cw, cz + n.z * cw, 0.85F, cv, r, g, b, ca,
                        cx - n.x * cw, cy - n.y * cw, cz - n.z * cw, 0.15F, cv, r, g, b, ca);
            }
            px = cx; py = cy; pz = cz; pw = cw; pv = cv; pa = ca;
        }
    }

    private static void emitGlowRibbon(VertexConsumer vc, Matrix4f mat,
                                       float x0, float y0, float z0,
                                       float x1, float y1, float z1,
                                       float baseWidth, int segments,
                                       float phase, float waveAmp,
                                       int r0, int g0, int b0, int a0,
                                       int r1, int g1, int b1, int a1) {
        if (a0 <= 3 && a1 <= 3) return;
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4F) return;

        Vector3f axis = new Vector3f(dx / len, dy / len, dz / len);
        Vector3f ref = Math.abs(axis.y) < 0.9F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f sideA = new Vector3f(axis).cross(ref).normalize();
        Vector3f sideB = new Vector3f(axis).cross(sideA).normalize();

        float px = x0, py = y0, pz = z0;
        float prevW = baseWidth * 0.72F;
        int pr = r0, pg = g0, pb = b0, pa = a0;

        for (int s = 1; s <= segments; s++) {
            float u = s / (float) segments;
            float arch = Mth.sin(u * (float) Math.PI) * 0.16F * len;
            float waveA = Mth.sin(u * 5.2F - phase) * waveAmp * u;
            float waveB = Mth.cos(u * 4.4F - phase * 1.15F) * waveAmp * 0.55F * u;

            float cx = Mth.lerp(u, x0, x1) + sideA.x * waveA + sideB.x * (waveB + arch * 0.35F);
            float cy = Mth.lerp(u, y0, y1) + arch * 0.30F + sideA.y * waveA;
            float cz = Mth.lerp(u, z0, z1) + sideA.z * waveA + sideB.z * (waveB + arch * 0.35F);

            float widthProfile = u < 0.25F
                    ? Mth.lerp(u / 0.25F, 0.72F, 1.0F)
                    : (float) Math.pow(1.0F - (u - 0.25F) / 0.75F, 1.32);
            float cw = baseWidth * widthProfile;

            int cr = (int) Mth.lerp(u, r0, r1);
            int cg = (int) Mth.lerp(u, g0, g1);
            int cb = (int) Mth.lerp(u, b0, b1);
            int ca = (int) Mth.lerp(u, a0, a1);

            emitGlowQuad(vc, mat,
                    px - sideA.x * prevW, py - sideA.y * prevW, pz - sideA.z * prevW, pr, pg, pb, pa,
                    px + sideA.x * prevW, py + sideA.y * prevW, pz + sideA.z * prevW, pr, pg, pb, pa,
                    cx + sideA.x * cw,    cy + sideA.y * cw,    cz + sideA.z * cw,    cr, cg, cb, ca,
                    cx - sideA.x * cw,    cy - sideA.y * cw,    cz - sideA.z * cw,    cr, cg, cb, ca);

            px = cx; py = cy; pz = cz;
            prevW = cw;
            pr = cr; pg = cg; pb = cb; pa = ca;
        }
    }

    private static void emitHorizontalRing(VertexConsumer vc, Matrix4f mat, float y, float r, float w,
                                           int cr, int cg, int cb, int ca) {
        if (ca <= 3) return;
        int segs = 24;
        float rin = Math.max(0.05F, r - w);
        float rout = r + w;
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (Math.PI * 2.0 * i / segs);
            float a1 = (float) (Math.PI * 2.0 * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            emitGlowQuad(vc, mat,
                    c0 * rin, y, s0 * rin, cr, cg, cb, ca,
                    c0 * rout, y, s0 * rout, cr, cg, cb, ca / 3,
                    c1 * rout, y, s1 * rout, cr, cg, cb, ca / 3,
                    c1 * rin, y, s1 * rin, cr, cg, cb, ca);
        }
    }

    private static void emitSparkDiamond(VertexConsumer vc, Matrix4f mat, float x, float y, float z, float s,
                                         int r, int g, int b, int a) {
        if (a <= 4) return;
        emitGlowQuad(vc, mat,
                x - s, y, z, r, g, b, a,
                x, y + s * 1.4F, z, r, g, b, a,
                x + s, y, z, r, g, b, a,
                x, y - s * 1.4F, z, r, g, b, a);
        emitGlowQuad(vc, mat,
                x, y, z - s, r, g, b, a,
                x, y + s * 1.4F, z, r, g, b, a,
                x, y, z + s, r, g, b, a,
                x, y - s * 1.4F, z, r, g, b, a);
    }

    private static void emitTexturedQuadDoubleSided(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                                    float x0, float y0, float z0, float u0, float v0, int r0, int g0, int b0, int a0,
                                                    float x1, float y1, float z1, float u1, float v1, int r1, int g1, int b1, int a1,
                                                    float x2, float y2, float z2, float u2, float v2, int r2, int g2, int b2, int a2,
                                                    float x3, float y3, float z3, float u3, float v3, int r3, int g3, int b3, int a3) {
        // Front face
        vc.vertex(mat, x0, y0, z0).color(r0, g0, b0, a0).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x1, y1, z1).color(r1, g1, b1, a1).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x2, y2, z2).color(r2, g2, b2, a2).uv(u2, v2).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x3, y3, z3).color(r3, g3, b3, a3).uv(u3, v3).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        // Back face (double-sided!)
        vc.vertex(mat, x3, y3, z3).color(r3, g3, b3, a3).uv(u3, v3).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x2, y2, z2).color(r2, g2, b2, a2).uv(u2, v2).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x1, y1, z1).color(r1, g1, b1, a1).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x0, y0, z0).color(r0, g0, b0, a0).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
    }

    private static void emitGlowQuad(VertexConsumer vc, Matrix4f mat,
                                     float x0, float y0, float z0, int r0, int g0, int b0, int a0,
                                     float x1, float y1, float z1, int r1, int g1, int b1, int a1,
                                     float x2, float y2, float z2, int r2, int g2, int b2, int a2,
                                     float x3, float y3, float z3, int r3, int g3, int b3, int a3) {
        vc.vertex(mat, x0, y0, z0).color(r0, g0, b0, a0).endVertex();
        vc.vertex(mat, x1, y1, z1).color(r1, g1, b1, a1).endVertex();
        vc.vertex(mat, x2, y2, z2).color(r2, g2, b2, a2).endVertex();
        vc.vertex(mat, x3, y3, z3).color(r3, g3, b3, a3).endVertex();
    }
}
