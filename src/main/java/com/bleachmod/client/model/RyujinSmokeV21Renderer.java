package com.bleachmod.client.model;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.bleachmod.common.visual.RyujinSkullPresentation;
import com.bleachmod.common.visual.RyujinSkullFlow;
import com.bleachmod.common.visual.RyujinBankaiTimeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Isolated Forge 1.20.1 laboratory renderer for P1 (curved patch), P2 (temple/cheek A/B),
 * and P3 (full-head conformal smoke composition + flame-wall connectors).
 * Zero depth writes on smoke layers (COLOR_WRITE only) so sword/terrain behind smoke stay visible.
 */
public final class RyujinSmokeV21Renderer {
    private static final ResourceLocation OBJ_LOC = com.bleachmod.Reference.id("models/effect/ryujin_skull_volume.obj");
    private static final ResourceLocation SKULL_TEX = com.bleachmod.Reference.id("textures/entity/ryujin_bankai_skull.png");
    private static final ResourceLocation MASK_TEX = com.bleachmod.Reference.id("textures/effect/skull_region_mask.png");

    private static final ResourceLocation MASS_TEX = com.bleachmod.Reference.id("textures/effect/smoke_mass_16.png");
    private static final ResourceLocation WISP_TEX = com.bleachmod.Reference.id("textures/effect/smoke_wisp_16.png");
    private static final ResourceLocation EDDY_TEX = com.bleachmod.Reference.id("textures/effect/smoke_eddy_16.png");

    private static RyujinSmokeV21Mesh skullMesh;
    private static boolean loadAttempted = false;

    private static int lastBaseTriangles = 0;
    private static int lastSmokeQuads = 0;
    private static int lastSmokeTriangles = 0;
    private static float sceneOpacity = 1.0f;
    private static final org.joml.Vector3f SCRATCH_CENTER = new org.joml.Vector3f();
    private static final org.joml.Vector3f SCRATCH_FWD = new org.joml.Vector3f();
    private static final org.joml.Vector3f SCRATCH_NORMAL = new org.joml.Vector3f();
    private static final org.joml.Vector3f SCRATCH_VIEW = new org.joml.Vector3f();
    private static SmokeVertex[] scratchSamples = new SmokeVertex[64];

    private static final class Types extends RenderType {
        private Types() {
            super("ryujin_smoke_v21_types", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.TRIANGLES, 256, false, true, () -> {}, () -> {});
        }

        private static TexturingStateShard bindTex1(String name, ResourceLocation loc) {
            return new TexturingStateShard(name,
                    () -> {
                        var tm = Minecraft.getInstance().getTextureManager();
                        tm.bindForSetup(loc);
                        RenderSystem.setShaderTexture(1, loc);
                    },
                    () -> RenderSystem.setShaderTexture(1, 0));
        }

        static final RenderType SKULL_FACE = create("ryujin_v21_skull_face",
                DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.TRIANGLES, 262144, false, true,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(RyujinSmokeV21Material::skullBaseShader))
                        .setTextureState(new TextureStateShard(SKULL_TEX, false, false))
                        .setTexturingState(bindTex1("ryujin_v21_mask_bind", MASK_TEX))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(NO_OVERLAY)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .createCompositeState(false));

        static final RenderType SKULL_REAR = create("ryujin_v21_skull_rear",
                DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.TRIANGLES, 131072, false, true,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(RyujinSmokeV21Material::skullBaseShader))
                        .setTextureState(new TextureStateShard(SKULL_TEX, false, false))
                        .setTexturingState(bindTex1("ryujin_v21_mask_bind_rear", MASK_TEX))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(NO_OVERLAY)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));

        static final RenderType SKULL_OCCLUDER = create("ryujin_v21_skull_occluder",
                DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.TRIANGLES, 32768, false, true,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(RyujinSmokeV21Material::skullBaseShader))
                        .setTextureState(new TextureStateShard(SKULL_TEX, false, false))
                        .setTexturingState(bindTex1("ryujin_v21_mask_bind_occ", MASK_TEX))
                        .setTransparencyState(NO_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(NO_OVERLAY)
                        .setWriteMaskState(DEPTH_WRITE)
                        .createCompositeState(false));

        static final RenderType THROAT = create("ryujin_v21_throat",
                DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES, 32768, false, true,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));

        static final RenderType CORE = create("ryujin_v21_core",
                DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES, 32768, false, true,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(RyujinSmokeV21Material::coreShader))
                        .setTransparencyState(NO_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));

        static final RenderType SMOKE_MASS = createSmokeType("ryujin_v21_smoke_mass", MASS_TEX);
        static final RenderType SMOKE_WISP = createSmokeType("ryujin_v21_smoke_wisp", WISP_TEX);
        static final RenderType SMOKE_EDDY = createSmokeType("ryujin_v21_smoke_eddy", EDDY_TEX);

        static final RenderType TEST_SOLAR_DISK = create("ryujin_v21_solar_probe",
                DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES, 16384, false, true,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .createCompositeState(false));

        private static RenderType createSmokeType(String name, ResourceLocation primaryTex) {
            return create(name,
                    DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 131072, false, true,
                    CompositeState.builder()
                            .setShaderState(new ShaderStateShard(RyujinSmokeV21Material::smokeShader))
                            .setTextureState(new TextureStateShard(primaryTex, false, false))
                            .setTexturingState(bindTex1(name + "_eddy1", EDDY_TEX))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setLightmapState(LIGHTMAP)
                            .setOverlayState(NO_OVERLAY)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false));
        }
    }

    private RyujinSmokeV21Renderer() {}

    public static void clear() {
        skullMesh = null;
        loadAttempted = false;
        lastBaseTriangles = 0;
        lastSmokeQuads = 0;
        lastSmokeTriangles = 0;
    }

    public static int lastBaseTriangles() { return lastBaseTriangles; }
    public static int lastSmokeQuads() { return lastSmokeQuads; }
    public static int lastSmokeTriangles() { return lastSmokeTriangles; }

    private static RyujinSmokeV21Mesh ensureSkullLoaded() {
        if (!loadAttempted) {
            loadAttempted = true;
            try (var in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(OBJ_LOC).open()) {
                skullMesh = RyujinSmokeV21Mesh.read(new InputStreamReader(in, StandardCharsets.UTF_8));
                com.mojang.logging.LogUtils.getLogger().info("Loaded reference skull OBJ: {} triangles", skullMesh.triangles().size());
            } catch (IOException | RuntimeException e) {
                com.mojang.logging.LogUtils.getLogger().error("Could not load reference skull OBJ", e);
            }
        }
        return skullMesh;
    }

    private static void configureSmokeShader(double ageTicks, int actorSeed, float gustStrength, float smokeRate) {
        var shader = RyujinSmokeV21Material.smokeShader();
        if (shader == null) return;
        shader.safeGetUniform("SceneSeconds").set((float) (ageTicks * 0.05));
        shader.safeGetUniform("OwnerSeed").set((float) (Math.floorMod(actorSeed, 97) * 0.317));
        shader.safeGetUniform("GustStrength").set(gustStrength);
        shader.safeGetUniform("SmokeRate").set(smokeRate);
        shader.safeGetUniform("SceneOpacity").set(sceneOpacity);
    }

    private static void configureBaseShader(PoseStack pose, float outerScale, float rearAlpha,
                                            double ageTicks, int actorSeed, float flowStrength) {
        var shader = RyujinSmokeV21Material.skullBaseShader();
        if (shader == null) return;
        var center = new org.joml.Vector3f(0.0f, 18.0f, 0.0f);
        pose.last().pose().transformPosition(center);
        var fwd = new org.joml.Vector3f(0.0f, 0.0f, 1.0f);
        pose.last().normal().transform(fwd);
        float cLen = center.length();
        float fLen = fwd.length();
        float frontDot = (cLen > 1.0e-4f && fLen > 1.0e-4f)
                ? Math.abs(center.div(cLen).dot(fwd.div(fLen)))
                : 1.0f;
        shader.safeGetUniform("BaseOuterScale").set(outerScale);
        shader.safeGetUniform("RearShellAlpha").set(rearAlpha);
        shader.safeGetUniform("FrontViewDot").set(frontDot);
        shader.safeGetUniform("SceneOpacity").set(sceneOpacity);
        shader.safeGetUniform("SceneSeconds").set((float) (ageTicks * .05));
        shader.safeGetUniform("OwnerPhase").set(Math.floorMod(actorSeed, 97) * .317F);
        shader.safeGetUniform("FlowStrength").set(flowStrength);
    }

    /**
     * P1 Gate: Single smooth curved cylindrical arc patch centered at (0, -55, 0)
     * demonstrating slow drift (ticks 0..100) vs localized gust (ticks 100..200) across 3 atlas families.
     */
    public static void renderP1CurvedSample(PoseStack pose, Vec3 camera, double ageTicks, int actorSeed, boolean driftOn, boolean gustOn) {
        lastBaseTriangles = 0;
        lastSmokeQuads = 0;
        lastSmokeTriangles = 0;

        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        double radius = 3.2;
        double height = 4.2;
        Vec3 center = new Vec3(0.0, -56.5, 0.0).subtract(camera);

        pose.pushPose();
        pose.translate(center.x, center.y, center.z);

        // Layer 1: Slow cohesive dark mass on curved volumetric shell (+/-85 deg) (5x4 grid = 20 quads)
        emitCurvedPatch(buffers.getBuffer(Types.SMOKE_MASS), pose, radius, height, -1.48, 1.48, 5, 4,
                ageTicks, actorSeed, 0, driftOn, gustOn, 0.05, 0.90f, 0.0f);
        configureSmokeShader(ageTicks, actorSeed, gustOn ? (float) RyujinSmokeV21Wind.regionGust(ageTicks, actorSeed, 0, true) : 0.0f, 5.2f);
        buffers.endBatch(Types.SMOKE_MASS);

        // Layer 2: Shear wisps curving tightly along the volumetric arc (5x3 grid = 15 quads)
        emitCurvedPatch(buffers.getBuffer(Types.SMOKE_WISP), pose, radius + 0.05, height * 1.06, -1.35, 1.35, 5, 3,
                ageTicks, actorSeed, 1, driftOn, gustOn, 0.18, 0.80f, 0.30f);
        configureSmokeShader(ageTicks, actorSeed + 17, gustOn ? (float) RyujinSmokeV21Wind.regionGust(ageTicks, actorSeed, 1, true) : 0.0f, 6.8f);
        buffers.endBatch(Types.SMOKE_WISP);

        // Layer 3: Localized eddy curl near upper-right edge (3x3 grid = 9 quads)
        emitCurvedPatch(buffers.getBuffer(Types.SMOKE_EDDY), pose, radius + 0.09, height * 0.78, 0.0, 1.42, 3, 3,
                ageTicks, actorSeed, 2, driftOn, gustOn, 0.34, 0.74f, 0.60f);
        configureSmokeShader(ageTicks, actorSeed + 31, gustOn ? (float) RyujinSmokeV21Wind.regionGust(ageTicks, actorSeed, 2, true) : 0.0f, 7.6f);
        buffers.endBatch(Types.SMOKE_EDDY);

        pose.popPose();
        lastSmokeQuads = 20 + 15 + 9;
        lastSmokeTriangles = lastSmokeQuads * 2;
    }

    private static void emitCurvedPatch(VertexConsumer out, PoseStack pose, double radius, double height,
                                        double angMin, double angMax, int segU, int segV,
                                        double ageTicks, int actorSeed, int regionId,
                                        boolean driftOn, boolean gustOn, double phaseOffset, float alphaScale, float yBase) {
        var mat = pose.last().pose();
        var normMat = pose.last().normal();
        for (int j = 0; j < segV; j++) {
            float v0 = (float) j / segV;
            float v1 = (float) (j + 1) / segV;
            for (int i = 0; i < segU; i++) {
                float u0 = (float) i / segU;
                float u1 = (float) (i + 1) / segU;
                emitCurvedVert(out, mat, normMat, radius, height, angMin, angMax, u0, v0, ageTicks, actorSeed, regionId, driftOn, gustOn, phaseOffset, alphaScale, yBase);
                emitCurvedVert(out, mat, normMat, radius, height, angMin, angMax, u0, v1, ageTicks, actorSeed, regionId, driftOn, gustOn, phaseOffset, alphaScale, yBase);
                emitCurvedVert(out, mat, normMat, radius, height, angMin, angMax, u1, v1, ageTicks, actorSeed, regionId, driftOn, gustOn, phaseOffset, alphaScale, yBase);
                emitCurvedVert(out, mat, normMat, radius, height, angMin, angMax, u1, v0, ageTicks, actorSeed, regionId, driftOn, gustOn, phaseOffset, alphaScale, yBase);
            }
        }
    }

    private static void emitCurvedVert(VertexConsumer out, org.joml.Matrix4f mat, org.joml.Matrix3f normMat,
                                       double radius, double height, double angMin, double angMax,
                                       float u, float v, double ageTicks, int actorSeed, int regionId,
                                       boolean driftOn, boolean gustOn, double phaseOffset, float alphaScale, float yBase) {
        double ang = angMin + (angMax - angMin) * u;
        double domeR = radius - 0.65 * (v - 0.42) * (v - 0.42);
        Vec3 base = new Vec3(domeR * Math.sin(ang), yBase + v * height, domeR * Math.cos(ang));
        Vec3 disp = RyujinSmokeV21Wind.displacement(ageTicks, actorSeed, regionId, u, v, driftOn, gustOn).scale(0.065);
        Vec3 p = base.add(disp);
        double edgeFade = Math.sin(Math.PI * Math.max(0.05, Math.min(0.95, u))) * Math.sin(Math.PI * Math.max(0.05, Math.min(0.95, v)));
        int a = Math.max(0, Math.min(255, (int) (255.0 * alphaScale * Math.pow(edgeFade, 0.35))));
        int ph = Math.max(0, Math.min(255, (int) (phaseOffset * 255.0)));
        int gw = Math.max(0, Math.min(255, (int) (255.0 * Math.sin(Math.PI * u) * v)));
        out.vertex(mat, (float) p.x, (float) p.y, (float) p.z)
                .color(235, 232, 238, a)
                .uv(u, 1.0f - v)
                .overlayCoords(ph, gw)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normMat, (float) Math.sin(ang), 0.15f, (float) Math.cos(ang))
                .endVertex();
    }

    /**
     * P2 Gate & P3 Gate: Renders reference OBJ (optionally attenuated in outer regions)
     * plus conformal living smoke patches.
     * mode: "p2_off", "p2_on" (left temple/cheekbone only), or "p3_full" (whole head + rear + wall columns).
     */
    public static boolean renderBankai(PoseStack pose, Vec3 camera, Vec3 anchor, Vec3 forward,
                                       double ageTicks, int actorSeed) {
        if (!RyujinSmokeV21Material.active()) return false;
        lastBaseTriangles = 0;
        lastSmokeQuads = 0;
        lastSmokeTriangles = 0;
        var frame = RyujinSkullPresentation.sample(ageTicks);
        if (RyujinSkullPresentation.smoke(ageTicks) < .001 || anchor.distanceToSqr(camera) > 128 * 128) return true;
        if (ensureSkullLoaded() == null) return false;
        sceneOpacity = (float) RyujinSkullPresentation.smoke(ageTicks);
        renderSkullComposition(pose, camera, anchor, forward, ageTicks, actorSeed,
                .88f, .38f, frame.jawOpen());
        return true;
    }

    private static void renderSkullComposition(PoseStack pose, Vec3 camera, Vec3 anchor, Vec3 forward,
                                               double ageTicks, int actorSeed, float baseOuterScale,
                                               float rearAlpha, double jawOpen) {
        lastBaseTriangles = 0;
        lastSmokeQuads = 0;
        lastSmokeTriangles = 0;

        var mesh = ensureSkullLoaded();
        if (mesh == null) return;

        double lift = RyujinSmokeV21Mesh.jawLift(jawOpen);
        var faceFlow = RyujinSkullFlow.sample(ageTicks, actorSeed, RyujinSkullFlow.enabled());
        Vec3 at = anchor.subtract(forward.scale(26.0)).add(0.0, -2.0, 0.0).subtract(camera);

        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();

        // Optional solar probe inside open mouth (to prove mask/mouth depth clearance without hiding jaw teeth)
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.scale(1.25F, 0.625F, 1.0F);

        renderInterior(buffers.getBuffer(Types.THROAT), pose, ageTicks, actorSeed);
        buffers.endBatch(Types.THROAT);
        // Rejected visually on 2026-11-23: keep this experiment out of normal playtests.
        if (RyujinSmokeV21Material.opaqueCoreExperimentReady()) {
            renderInterior(buffers.getBuffer(Types.CORE), pose, ageTicks, actorSeed);
            buffers.endBatch(Types.CORE);
        }

        // 1. Throat concave mouth-interior shade (strictly confined inside open jaws so zero black plane sticks out behind/below)
        var cavity = buffers.getBuffer(Types.THROAT);
        for (var t : mesh.triangles()) {
            if (!t.part().equals("throat")) continue;
            emitThroatVert(cavity, pose, t.part(), t.a(), jawOpen, lift);
            emitThroatVert(cavity, pose, t.part(), t.b(), jawOpen, lift);
            emitThroatVert(cavity, pose, t.part(), t.c(), jawOpen, lift);
            lastBaseTriangles++;
        }
        buffers.endBatch(Types.THROAT);

        // 2. Reference OBJ shell (Rear first, Face second with depth mask)
        for (int pass = 0; pass < 2; pass++) {
            var type = (pass == 0) ? Types.SKULL_REAR : Types.SKULL_FACE;
            var out = buffers.getBuffer(type);
            for (var t : mesh.triangles()) {
                if (t.part().equals("throat")) continue;
                boolean back = t.part().equals("cranium_rear") || t.part().equals("lower_jaw_depth");
                if (back != (pass == 0)) continue;
                emitSkullTriVert(out, pose, t.part(), t.a(), jawOpen, lift, back, faceFlow, ageTicks, actorSeed);
                emitSkullTriVert(out, pose, t.part(), t.b(), jawOpen, lift, back, faceFlow, ageTicks, actorSeed);
                emitSkullTriVert(out, pose, t.part(), t.c(), jawOpen, lift, back, faceFlow, ageTicks, actorSeed);
                lastBaseTriangles++;
            }
            configureBaseShader(pose, baseOuterScale, rearAlpha, ageTicks, actorSeed, faceFlow.strength());
            buffers.endBatch(type);
        }

        // 3. Conformal living smoke layers (COLOR_WRITE only)
        renderP3FullHeadAndConnectors(buffers, pose, ageTicks, actorSeed, jawOpen, lift);

        // 4. Depth-only organic bite/rear occlusion mask linked to cranium and lower jaw.
        // Painted after smoke layers with colorMask=false so zero black oval appears on the sky,
        // while still blocking the sun & corona behind the rear/lateral volume during and after the bite.
        renderBiteOccluder(buffers, pose, baseOuterScale, rearAlpha, ageTicks, actorSeed, faceFlow.strength(), jawOpen, lift);

        pose.popPose();
    }

    private static void emitThroatVert(VertexConsumer cavity, PoseStack pose, String part, RyujinSmokeV21Mesh.Vertex v,
                                       double jawOpen, double lift) {
        Vec3 p = RyujinSmokeV21Mesh.pose(part, v.at(), jawOpen, lift);
        double zMask = RyujinSmokeV21Wind.smoothstep(0.0, 1.8, v.at().z) * (1.0 - RyujinSmokeV21Wind.smoothstep(3.2, 6.2, v.at().z));
        double xMask = 1.0 - RyujinSmokeV21Wind.smoothstep(8.5, 13.5, Math.abs(v.at().x));
        double yMask = RyujinSmokeV21Wind.smoothstep(3.2, 6.8, v.at().y);
        int alpha = (int) (185.0 * zMask * xMask * yMask * sceneOpacity);
        cavity.vertex(pose.last().pose(), (float) p.x, (float) p.y, (float) p.z).color(7, 6, 7, alpha).endVertex();
    }

    /** Shell indices: 0=rear cranium, 1=rear jaw, 2/3=upper flanks (+/-X), 4/5=jaw flanks (+/-X). */
    static Vec3 occluderPoint(int shell, float u, float v, double jawOpen, double lift) {
        return switch (shell) {
            case 0 -> {
                double a = (u - 0.5) * Math.PI * 1.24;
                double taper = 1.0 - 0.14 * v * v;
                double x = 22.0 * Math.sin(a) * taper;
                double y = 1.0 + 37.0 * v;
                double z = 6.0 + 11.5 * Math.cos(a) * taper;
                yield RyujinSmokeV21Mesh.pose("cranium_rear", new Vec3(x, y, z), jawOpen, lift);
            }
            case 1 -> {
                double a = (u - 0.5) * Math.PI * 1.24;
                double taper = 0.88 + 0.12 * v;
                double x = 21.0 * Math.sin(a) * taper;
                double y = -10.5 + 22.0 * v;
                double z = 5.8 + 11.0 * Math.cos(a) * taper;
                yield RyujinSmokeV21Mesh.pose("lower_jaw_depth", new Vec3(x, y, z), jawOpen, lift);
            }
            case 2, 3 -> {
                double sign = shell == 2 ? 1.0 : -1.0;
                double x = sign * (17.5 + 3.0 * Math.sin(u * Math.PI));
                double y = 2.0 + 30.0 * v;
                double z = -7.5 + 15.5 * u;
                yield RyujinSmokeV21Mesh.pose("cranium_face", new Vec3(x, y, z), jawOpen, lift);
            }
            default -> {
                double sign = shell == 4 ? 1.0 : -1.0;
                double x = sign * (15.5 + 4.5 * Math.sin(u * Math.PI));
                double y = -10.5 + 21.5 * v;
                double z = -7.5 + 15.5 * u;
                yield RyujinSmokeV21Mesh.pose("lower_jaw_depth", new Vec3(x, y, z), jawOpen, lift);
            }
        };
    }

    static double occluderCoverage(int shell, float u, float v) {
        double edgeU = Math.pow(Math.max(0.0, Math.sin(Math.PI * u)), 0.42);
        return switch (shell) {
            case 0 -> edgeU * RyujinSmokeV21Wind.smoothstep(0.0, 0.12, v) * (1.0 - RyujinSmokeV21Wind.smoothstep(0.76, 1.0, v));
            case 1 -> edgeU * RyujinSmokeV21Wind.smoothstep(0.0, 0.08, v) * (1.0 - RyujinSmokeV21Wind.smoothstep(0.86, 1.0, v));
            case 2, 3 -> edgeU * RyujinSmokeV21Wind.smoothstep(0.0, 0.14, v) * (1.0 - RyujinSmokeV21Wind.smoothstep(0.80, 1.0, v));
            default -> edgeU * RyujinSmokeV21Wind.smoothstep(0.0, 0.08, v) * (1.0 - RyujinSmokeV21Wind.smoothstep(0.86, 1.0, v));
        };
    }

    private static void renderBiteOccluder(net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,
                                           PoseStack pose, float baseOuterScale, float rearAlpha,
                                           double ageTicks, int actorSeed, float flowStrength,
                                           double jawOpen, double lift) {
        var out = buffers.getBuffer(Types.SKULL_OCCLUDER);
        emitOccluderShell(out, pose, 0, 10, 5, ageTicks, actorSeed, jawOpen, lift);
        emitOccluderShell(out, pose, 1, 10, 4, ageTicks, actorSeed, jawOpen, lift);
        emitOccluderShell(out, pose, 2, 4, 3, ageTicks, actorSeed, jawOpen, lift);
        emitOccluderShell(out, pose, 3, 4, 3, ageTicks, actorSeed, jawOpen, lift);
        emitOccluderShell(out, pose, 4, 4, 3, ageTicks, actorSeed, jawOpen, lift);
        emitOccluderShell(out, pose, 5, 4, 3, ageTicks, actorSeed, jawOpen, lift);
        configureBaseShader(pose, baseOuterScale, rearAlpha, ageTicks, actorSeed, flowStrength);
        buffers.endBatch(Types.SKULL_OCCLUDER);
    }

    private static void emitOccluderShell(VertexConsumer out, PoseStack pose, int shell, int segU, int segV,
                                          double ageTicks, int actorSeed, double jawOpen, double lift) {
        var mat = pose.last().pose();
        var normMat = pose.last().normal();
        int cols = segU + 1;
        int needed = cols * (segV + 1);
        if (scratchSamples.length < needed) scratchSamples = new SmokeVertex[needed];
        for (int j = 0; j <= segV; j++) {
            float v = (float) j / segV;
            for (int i = 0; i <= segU; i++) {
                float u = (float) i / segU;
                Vec3 base = occluderPoint(shell, u, v, jawOpen, lift);
                Vec3 p = RyujinSmokeBody.move(base, ageTicks, actorSeed);
                double cov = occluderCoverage(shell, u, v) * RyujinSmokeBody.growth(ageTicks, base.y);
                int alpha = Math.max(0, Math.min(255, (int) (255.0 * cov)));
                scratchSamples[j * cols + i] = new SmokeVertex(p, Vec3.ZERO, u, v, alpha, 255, 255);
            }
        }
        for (int j = 0; j < segV; j++) {
            for (int i = 0; i < segU; i++) {
                SmokeVertex a = scratchSamples[j * cols + i];
                SmokeVertex b = scratchSamples[(j + 1) * cols + i];
                SmokeVertex c = scratchSamples[(j + 1) * cols + i + 1];
                SmokeVertex d = scratchSamples[j * cols + i + 1];
                emitOccluderVert(out, mat, normMat, a);
                emitOccluderVert(out, mat, normMat, b);
                emitOccluderVert(out, mat, normMat, c);
                emitOccluderVert(out, mat, normMat, a);
                emitOccluderVert(out, mat, normMat, c);
                emitOccluderVert(out, mat, normMat, d);
                lastBaseTriangles += 2;
            }
        }
    }

    private static void emitOccluderVert(VertexConsumer out, org.joml.Matrix4f mat, org.joml.Matrix3f normMat, SmokeVertex s) {
        Vec3 p = s.p();
        out.vertex(mat, (float) p.x, (float) p.y, (float) p.z)
                .color(0, 0, 0, s.alpha())
                .uv(s.u(), s.v())
                .overlayCoords(255, 255)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normMat, 0.0f, 0.0f, 1.0f)
                .endVertex();
    }

    private static void emitSkullTriVert(VertexConsumer out, PoseStack pose, String part, RyujinSmokeV21Mesh.Vertex v,
                                         double jawOpen, double lift, boolean back, RyujinSkullFlow.Frame flow, double tick, int seed) {
        float smokeRegion = back ? 0 : RyujinSkullFlow.mask(v.u(), v.v());
        Vec3 subtle = RyujinSkullFlow.deform(v.at(), v.u(), v.v(), smokeRegion, flow);
        Vec3 source = v.at().add(subtle.subtract(v.at()).scale(4.0));
        Vec3 p = RyujinSmokeBody.move(RyujinSmokeV21Mesh.pose(part, source, jawOpen, lift), tick, seed);
        double facing = Math.abs(v.normal().z);
        double tint = back ? 0.34 : 0.60 + 0.16 * facing;
        int r = (int) (255.0 * tint), g = (int) (255.0 * tint), b = (int) (255.0 * (tint + 0.02));
        double fade = 1.0;
        if (back) {
            if (part.equals("cranium_rear")) {
                double y = (v.at().y - 26.0) / 16.0;
                fade = Math.max(0.0, 1.0 - y * y) * Math.max(0.06, 1.0 - Math.abs(v.at().x) / 29.0);
            } else {
                // Fade lower_jaw_depth cleanly before Z=+3.5 so no exposed black fin protrudes behind the mandible
                double y = (v.at().y - 4.0) / 6.0;
                double zFade = Math.max(0.0, 1.0 - Math.max(0.0, v.at().z + 0.5) / 4.2);
                fade = Math.max(0.0, 1.0 - y * y) * Math.max(0.05, 1.0 - Math.abs(v.at().x) / 24.0) * zFade;
            }
        }
        double formation = back ? RyujinSmokeBody.growth(tick, p.y)
                : RyujinSkullPresentation.sample(tick).opacity();
        int alpha = Math.max(0, Math.min(255, (int) (255.0 * fade * formation)));
        out.vertex(pose.last().pose(), (float) p.x, (float) p.y, (float) p.z)
                .color(r, g, b, alpha)
                .uv(v.u(), v.v())
                .overlayCoords(0, back ? 255 : 0)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.last().normal(), (float) v.normal().x, (float) v.normal().y, (float) v.normal().z)
                .endVertex();
    }

    /** P2: Smoke transferred specifically to left temple & cheekbone (positive X in local skull coordinates). */
    private static void renderP2TempleAndCheek(net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,
                                               PoseStack pose, double ageTicks, int actorSeed, double jawOpen) {
        double lift = RyujinSmokeV21Mesh.jawLift(jawOpen);
        var massOut = buffers.getBuffer(Types.SMOKE_MASS);
        emitConformalSkullPatch(massOut, pose, "temple_left", 4, 3, ageTicks, actorSeed, 1, 0.10, 0.92f, 94, jawOpen, lift);
        emitConformalSkullPatch(massOut, pose, "cheek_left", 4, 3, ageTicks, actorSeed, 2, 0.34, 0.92f, 94, jawOpen, lift);
        configureSmokeShader(ageTicks, actorSeed + 5, (float) RyujinSmokeV21Wind.regionGust(ageTicks, actorSeed, 1, true), 5.6f);
        buffers.endBatch(Types.SMOKE_MASS);

        var wispOut = buffers.getBuffer(Types.SMOKE_WISP);
        emitConformalSkullPatch(wispOut, pose, "temple_left", 4, 3, ageTicks, actorSeed, 1, 0.44, 0.80f, 118, jawOpen, lift);
        emitConformalSkullPatch(wispOut, pose, "cheek_left", 4, 3, ageTicks, actorSeed, 2, 0.62, 0.84f, 118, jawOpen, lift);
        configureSmokeShader(ageTicks, actorSeed + 19, (float) RyujinSmokeV21Wind.regionGust(ageTicks, actorSeed, 2, true), 6.8f);
        buffers.endBatch(Types.SMOKE_WISP);

        var eddyOut = buffers.getBuffer(Types.SMOKE_EDDY);
        emitConformalSkullPatch(eddyOut, pose, "temple_left_eddy", 3, 2, ageTicks, actorSeed, 3, 0.74, 0.56f, 126, jawOpen, lift);
        configureSmokeShader(ageTicks, actorSeed + 37, (float) RyujinSmokeV21Wind.regionGust(ageTicks, actorSeed, 3, true), 7.8f);
        buffers.endBatch(Types.SMOKE_EDDY);

        lastSmokeQuads = 24 + 24 + 6;
        lastSmokeTriangles = lastSmokeQuads * 2;
    }

    /** P3: Full conformal coverage: crown/forehead, both temples/cheeks, tracking jaw, asymmetric rear, and 4 flame-wall pillars. */
    private static void renderP3FullHeadAndConnectors(net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,
                                                      PoseStack pose, double ageTicks, int actorSeed, double jawOpen, double lift) {
        float avgGust = (float) ((RyujinSmokeV21Wind.regionGust(ageTicks, actorSeed, 0, true)
                + RyujinSmokeV21Wind.regionGust(ageTicks, actorSeed, 1, true)
                + RyujinSmokeV21Wind.regionGust(ageTicks, actorSeed, 4, true)) / 3.0);

        // Pass A: Slow cohesive smoke mass wrapping forehead, temples, cheekbones, rear amorphous volume, and jaw sides
        var massOut = buffers.getBuffer(Types.SMOKE_MASS);
        emitConformalSkullPatch(massOut, pose, "crown", 5, 3, ageTicks, actorSeed, 0, 0.05, 1.00f, 82, jawOpen, lift);           // 15 quads
        emitConformalSkullPatch(massOut, pose, "temple_left", 4, 3, ageTicks, actorSeed, 1, 0.17, 1.00f, 82, jawOpen, lift);     // 12 quads
        emitConformalSkullPatch(massOut, pose, "temple_right", 4, 3, ageTicks, actorSeed, 2, 0.29, 1.00f, 82, jawOpen, lift);    // 12 quads
        emitConformalSkullPatch(massOut, pose, "cheek_left", 4, 2, ageTicks, actorSeed, 1, 0.41, 0.98f, 84, jawOpen, lift);      // 8 quads
        emitConformalSkullPatch(massOut, pose, "cheek_right", 4, 2, ageTicks, actorSeed, 2, 0.53, 0.98f, 84, jawOpen, lift);     // 8 quads
        emitConformalSkullPatch(massOut, pose, "rear_upper", 4, 3, ageTicks, actorSeed, 3, 0.61, 0.98f, 74, jawOpen, lift);      // 12 quads
        emitConformalSkullPatch(massOut, pose, "rear_mid", 4, 2, ageTicks, actorSeed, 7, 0.67, 1.00f, 64, jawOpen, lift);        // 8 quads
        emitConformalSkullPatch(massOut, pose, "rear_core", 4, 2, ageTicks, actorSeed, 4, 0.76, 1.00f, 52, jawOpen, lift);       // 8 quads
        emitConformalSkullPatch(massOut, pose, "rear_side_left", 3, 3, ageTicks, actorSeed, 1, 0.22, 0.98f, 72, jawOpen, lift);  // 9 quads
        emitConformalSkullPatch(massOut, pose, "rear_side_right", 3, 3, ageTicks, actorSeed, 2, 0.54, 0.98f, 72, jawOpen, lift); // 9 quads
        emitConformalSkullPatch(massOut, pose, "rear_lower", 4, 3, ageTicks, actorSeed, 4, 0.72, 0.96f, 74, jawOpen, lift);      // 12 quads
        emitConformalSkullPatch(massOut, pose, "rear_jaw_base", 4, 3, ageTicks, actorSeed, 5, 0.48, 1.00f, 66, jawOpen, lift);   // 12 quads
        emitConformalSkullPatch(massOut, pose, "rear_jaw_inner", 4, 2, ageTicks, actorSeed, 6, 0.27, 1.00f, 52, jawOpen, lift);  // 8 quads
        emitConformalSkullPatch(massOut, pose, "jaw_left", 4, 2, ageTicks, actorSeed, 5, 0.81, 0.98f, 82, jawOpen, lift);        // 8 quads
        emitConformalSkullPatch(massOut, pose, "jaw_right", 4, 2, ageTicks, actorSeed, 6, 0.91, 0.98f, 82, jawOpen, lift);       // 8 quads
        emitConformalSkullPatch(massOut, pose, "jaw_chin_left", 3, 2, ageTicks, actorSeed, 5, 0.36, 0.94f, 78, jawOpen, lift);   // 6 quads
        emitConformalSkullPatch(massOut, pose, "jaw_chin_right", 3, 2, ageTicks, actorSeed, 6, 0.64, 0.94f, 78, jawOpen, lift);  // 6 quads
        configureSmokeShader(ageTicks, actorSeed, avgGust, 5.4f);
        buffers.endBatch(Types.SMOKE_MASS);

        // Pass B: Shear upward wisps on crown, temples, cheeks, jaw, rear asymmetric tails, and 4 columns rising from flame wall
        var wispOut = buffers.getBuffer(Types.SMOKE_WISP);
        emitConformalSkullPatch(wispOut, pose, "crown", 4, 3, ageTicks, actorSeed, 0, 0.57, 0.88f, 102, jawOpen, lift);          // 12 quads
        emitConformalSkullPatch(wispOut, pose, "temple_left", 4, 2, ageTicks, actorSeed, 1, 0.63, 0.90f, 104, jawOpen, lift);    // 8 quads
        emitConformalSkullPatch(wispOut, pose, "temple_right", 4, 2, ageTicks, actorSeed, 2, 0.81, 0.90f, 104, jawOpen, lift);   // 8 quads
        emitConformalSkullPatch(wispOut, pose, "cheek_left", 4, 3, ageTicks, actorSeed, 2, 0.21, 0.92f, 108, jawOpen, lift);     // 12 quads
        emitConformalSkullPatch(wispOut, pose, "cheek_right", 4, 3, ageTicks, actorSeed, 3, 0.37, 0.92f, 108, jawOpen, lift);    // 12 quads
        emitConformalSkullPatch(wispOut, pose, "jaw_left", 4, 2, ageTicks, actorSeed, 5, 0.29, 0.90f, 96, jawOpen, lift);        // 8 quads
        emitConformalSkullPatch(wispOut, pose, "jaw_right", 4, 2, ageTicks, actorSeed, 6, 0.71, 0.90f, 96, jawOpen, lift);       // 8 quads
        emitConformalSkullPatch(wispOut, pose, "rear_trail_a", 4, 4, ageTicks, actorSeed, 6, 0.61, 0.66f, 102, jawOpen, lift);   // 16 quads
        emitConformalSkullPatch(wispOut, pose, "rear_trail_b", 4, 4, ageTicks, actorSeed, 7, 0.79, 0.66f, 102, jawOpen, lift);   // 16 quads
        emitConformalSkullPatch(wispOut, pose, "rear_jaw_wisp", 4, 3, ageTicks, actorSeed, 5, 0.14, 0.88f, 90, jawOpen, lift);   // 12 quads
        // 4 curved wall-to-skull rising columns anchoring lateral smoke to base fire wall
        emitConformalSkullPatch(wispOut, pose, "pillar_left_front", 2, 5, ageTicks, actorSeed, 1, 0.11, 0.88f, 104, jawOpen, lift);  // 10 quads
        emitConformalSkullPatch(wispOut, pose, "pillar_right_front", 2, 5, ageTicks, actorSeed, 2, 0.49, 0.88f, 104, jawOpen, lift); // 10 quads
        emitConformalSkullPatch(wispOut, pose, "pillar_left_rear", 2, 4, ageTicks, actorSeed, 4, 0.31, 0.82f, 100, jawOpen, lift);   // 8 quads
        emitConformalSkullPatch(wispOut, pose, "pillar_right_rear", 2, 4, ageTicks, actorSeed, 5, 0.67, 0.82f, 100, jawOpen, lift);  // 8 quads
        configureSmokeShader(ageTicks, actorSeed + 23, avgGust, 6.8f);
        buffers.endBatch(Types.SMOKE_WISP);

        // Pass C: Localized eddies on brow, temple edges, chin/jaw, and rear tail for gust breakups
        var eddyOut = buffers.getBuffer(Types.SMOKE_EDDY);
        emitConformalSkullPatch(eddyOut, pose, "temple_left_eddy", 3, 2, ageTicks, actorSeed, 1, 0.44, 0.80f, 118, jawOpen, lift);  // 6 quads
        emitConformalSkullPatch(eddyOut, pose, "temple_right_eddy", 3, 2, ageTicks, actorSeed, 2, 0.87, 0.80f, 118, jawOpen, lift); // 6 quads
        emitConformalSkullPatch(eddyOut, pose, "crown_eddy", 3, 2, ageTicks, actorSeed, 0, 0.25, 0.78f, 114, jawOpen, lift);        // 6 quads
        emitConformalSkullPatch(eddyOut, pose, "jaw_chin_left", 3, 2, ageTicks, actorSeed, 5, 0.42, 0.80f, 94, jawOpen, lift);      // 6 quads
        emitConformalSkullPatch(eddyOut, pose, "jaw_chin_right", 3, 2, ageTicks, actorSeed, 6, 0.83, 0.80f, 94, jawOpen, lift);     // 6 quads
        configureSmokeShader(ageTicks, actorSeed + 41, avgGust, 7.8f);
        buffers.endBatch(Types.SMOKE_EDDY);

        lastSmokeQuads = (15 + 12 + 12 + 8 + 8 + 12 + 8 + 8 + 9 + 9 + 12 + 12 + 8 + 8 + 8 + 6 + 6)
                + (12 + 8 + 8 + 12 + 12 + 8 + 8 + 16 + 16 + 12 + 10 + 10 + 8 + 8) + (6 + 6 + 6 + 6 + 6);
        lastSmokeTriangles = lastSmokeQuads * 2;
    }

    private static Vec3 evalRegionPoint(String region, float u, float v, double jawOpen, double lift) {
        return switch (region) {
            case "crown" -> {
                double x = (-22.0 + 44.0 * u) * (1.0 - 0.14 * v);
                double y = 30.5 + 3.5 * Math.sin(Math.PI * u) + 11.5 * v;
                double z = -10.0 + 23.0 * v + 3.5 * (x / 22.0) * (x / 22.0);
                yield RyujinSmokeV21Mesh.pose("cranium_face", new Vec3(x, y, z), jawOpen, lift);
            }
            case "temple_left" -> {
                // Anchors strictly outside eye sockets (|X|>=19.2 at eye Y, sweeping smoothly behind into rear dome)
                double x = 19.2 + 4.8 * Math.sin(u * Math.PI * 0.68) - 1.4 * Math.pow(v, 1.5);
                double y = 21.5 + 17.5 * v;
                double z = -10.8 + 24.5 * u;
                yield RyujinSmokeV21Mesh.pose("cranium_face", new Vec3(x, y, z), jawOpen, lift);
            }
            case "temple_right" -> {
                double x = -(19.2 + 4.8 * Math.sin(u * Math.PI * 0.68) - 1.4 * Math.pow(v, 1.5));
                double y = 21.5 + 17.5 * v;
                double z = -10.8 + 24.5 * u;
                yield RyujinSmokeV21Mesh.pose("cranium_face", new Vec3(x, y, z), jawOpen, lift);
            }
            case "temple_left_eddy" -> {
                double x = 19.0 + 4.0 * Math.sin(u * Math.PI * 0.72);
                double y = 24.5 + 12.5 * v;
                double z = -5.5 + 15.0 * u;
                yield RyujinSmokeV21Mesh.pose("cranium_face", new Vec3(x, y, z), jawOpen, lift);
            }
            case "temple_right_eddy" -> {
                double x = -(19.0 + 4.0 * Math.sin(u * Math.PI * 0.72));
                double y = 24.5 + 12.5 * v;
                double z = -5.5 + 15.0 * u;
                yield RyujinSmokeV21Mesh.pose("cranium_face", new Vec3(x, y, z), jawOpen, lift);
            }
            case "cheek_left" -> {
                // Anchors outside eye/maxilla on cheekbone (x=18.2..23.8, z=-10.8..+11.7) and overlaps temple_left at y=21.5..25
                double x = 18.2 + 5.6 * Math.sin(u * Math.PI * 0.65);
                double y = 10.8 + 14.2 * v;
                double z = -10.8 + 22.5 * u;
                yield RyujinSmokeV21Mesh.pose("cranium_face", new Vec3(x, y, z), jawOpen, lift);
            }
            case "cheek_right" -> {
                double x = -(18.2 + 5.6 * Math.sin(u * Math.PI * 0.65));
                double y = 10.8 + 14.2 * v;
                double z = -10.8 + 22.5 * u;
                yield RyujinSmokeV21Mesh.pose("cranium_face", new Vec3(x, y, z), jawOpen, lift);
            }
            case "jaw_left" -> {
                // Attached to lower_jaw pivot wrapping full jaw side to back without protruding blade
                double x = 14.5 + 7.5 * Math.sin(u * Math.PI * 0.72);
                double y = -2.0 + 13.0 * v;
                double z = -8.5 + 21.0 * u;
                yield RyujinSmokeV21Mesh.pose("lower_jaw_depth", new Vec3(x, y, z), jawOpen, lift);
            }
            case "jaw_right" -> {
                double x = -(14.5 + 7.5 * Math.sin(u * Math.PI * 0.72));
                double y = -2.0 + 13.0 * v;
                double z = -8.5 + 21.0 * u;
                yield RyujinSmokeV21Mesh.pose("lower_jaw_depth", new Vec3(x, y, z), jawOpen, lift);
            }
            case "jaw_chin_left" -> {
                double x = 6.0 + 13.0 * u;
                double y = -4.0 + 9.5 * v;
                double z = -7.5 + 16.5 * u;
                yield RyujinSmokeV21Mesh.pose("lower_jaw_depth", new Vec3(x, y, z), jawOpen, lift);
            }
            case "jaw_chin_right" -> {
                double x = -(6.0 + 13.0 * u);
                double y = -4.0 + 9.5 * v;
                double z = -7.5 + 16.5 * u;
                yield RyujinSmokeV21Mesh.pose("lower_jaw_depth", new Vec3(x, y, z), jawOpen, lift);
            }
            case "rear_upper", "crown_eddy" -> {
                double a = (u - 0.5) * Math.PI * 0.96;
                double taper = 1.0 - 0.18 * Math.pow(v, 1.5);
                double x = 25.0 * Math.sin(a) * taper;
                double y = 21.0 + 21.0 * v;
                double z = 8.0 + 13.0 * Math.cos(a) * taper + 2.0 * v;
                yield RyujinSmokeV21Mesh.pose("cranium_rear", new Vec3(x, y, z), jawOpen, lift);
            }
            case "rear_mid" -> {
                double a = (u - 0.5) * Math.PI * 0.92;
                double x = 24.0 * Math.sin(a);
                double y = 14.5 + 18.0 * v;
                double z = 3.5 + 14.0 * Math.cos(a) + 1.5 * Math.sin(Math.PI * v);
                yield RyujinSmokeV21Mesh.pose("cranium_rear", new Vec3(x, y, z), jawOpen, lift);
            }
            case "rear_core" -> {
                double a = (u - 0.5) * Math.PI * 0.84;
                double x = 21.0 * Math.sin(a);
                double y = 11.0 + 25.0 * v;
                double z = 0.5 + 14.0 * Math.cos(a);
                yield RyujinSmokeV21Mesh.pose("cranium_rear", new Vec3(x, y, z), jawOpen, lift);
            }
            case "rear_side_left" -> {
                double x = 14.0 + 8.5 * Math.sin(u * Math.PI);
                double y = 10.5 + 28.0 * v;
                double z = -5.5 + 25.0 * u;
                yield RyujinSmokeV21Mesh.pose("cranium_rear", new Vec3(x, y, z), jawOpen, lift);
            }
            case "rear_side_right" -> {
                double x = -(14.0 + 8.5 * Math.sin(u * Math.PI));
                double y = 10.5 + 28.0 * v;
                double z = -5.5 + 25.0 * u;
                yield RyujinSmokeV21Mesh.pose("cranium_rear", new Vec3(x, y, z), jawOpen, lift);
            }
            case "rear_lower" -> {
                double a = (u - 0.5) * Math.PI * 0.90;
                double taper = 0.84 + 0.16 * v;
                double x = 23.5 * Math.sin(a) * taper;
                double y = 1.5 + 23.0 * v;
                double z = 7.5 + 12.2 * Math.cos(a) * taper + 1.5 * v;
                yield RyujinSmokeV21Mesh.pose("cranium_rear", new Vec3(x, y, z), jawOpen, lift);
            }
            case "rear_jaw_base" -> {
                double a = (u - 0.5) * Math.PI * 0.92;
                double taper = 0.84 + 0.16 * v;
                double x = 22.8 * Math.sin(a) * taper;
                double y = -8.5 + 25.0 * v;
                double z = 7.6 + 12.4 * Math.cos(a) * taper + 1.0 * v;
                yield RyujinSmokeV21Mesh.pose("lower_jaw_depth", new Vec3(x, y, z), jawOpen, lift);
            }
            case "rear_jaw_inner" -> {
                double a = (u - 0.5) * Math.PI * 0.86;
                double taper = 0.86 + 0.14 * v;
                double x = 20.8 * Math.sin(a) * taper;
                double y = -6.5 + 24.5 * v;
                double z = 4.6 + 11.8 * Math.cos(a) * taper;
                yield RyujinSmokeV21Mesh.pose("lower_jaw_depth", new Vec3(x, y, z), jawOpen, lift);
            }
            case "rear_jaw_wisp" -> {
                double a = (u - 0.5) * Math.PI * 0.90;
                double x = 23.2 * Math.sin(a) * (0.88 + 0.12 * v);
                double y = -7.0 + 27.0 * v;
                double z = 9.2 + 12.2 * Math.cos(a) + 1.8 * v;
                yield RyujinSmokeV21Mesh.pose("lower_jaw_depth", new Vec3(x, y, z), jawOpen, lift);
            }
            case "rear_trail_a" -> {
                double taper = 1.0 - 0.35 * v;
                double x = (-14.0 + 22.0 * u) * taper + 2.5 * Math.sin(v * 2.4);
                double y = 21.0 + 15.5 * v;
                double z = 11.0 + 10.0 * Math.pow(v, 0.85);
                yield RyujinSmokeV21Mesh.pose("cranium_rear", new Vec3(x, y, z), jawOpen, lift);
            }
            case "rear_trail_b" -> {
                double taper = 1.0 - 0.35 * v;
                double x = (-9.0 + 22.0 * u) * taper - 2.5 * Math.sin(v * 2.1);
                double y = 11.5 + 15.5 * v;
                double z = 10.5 + 10.5 * Math.pow(v, 0.85);
                yield RyujinSmokeV21Mesh.pose("cranium_rear", new Vec3(x, y, z), jawOpen, lift);
            }
            case "pillar_left_front" -> {
                double x = 18.0 + 7.5 * u + 1.8 * Math.sin(v * Math.PI);
                double y = 1.5 + 26.5 * v;
                double z = -2.0 + 4.0 * Math.cos(v * 2.0) - 3.0 * v;
                yield new Vec3(x, y, z);
            }
            case "pillar_right_front" -> {
                double x = -(18.0 + 7.5 * u + 1.8 * Math.sin(v * Math.PI));
                double y = 1.5 + 26.5 * v;
                double z = -2.0 + 4.0 * Math.cos(v * 2.0) - 3.0 * v;
                yield new Vec3(x, y, z);
            }
            case "pillar_left_rear" -> {
                double x = 16.0 + 9.0 * u;
                double y = 1.5 + 25.5 * v;
                double z = 8.5 + 7.0 * (1.0 - v);
                yield new Vec3(x, y, z);
            }
            default -> { // pillar_right_rear
                double x = -(16.0 + 9.0 * u);
                double y = 1.5 + 25.5 * v;
                double z = 8.5 + 7.0 * (1.0 - v);
                yield new Vec3(x, y, z);
            }
        };
    }

    private static void emitConformalSkullPatch(VertexConsumer out, PoseStack pose, String region,
                                                int segU, int segV, double ageTicks, int actorSeed,
                                                int regionId, double phaseOffset, float alphaScale, int tint,
                                                double jawOpen, double lift) {
        var mat = pose.last().pose();
        var normMat = pose.last().normal();
        int cols = segU + 1;
        int needed = cols * (segV + 1);
        if (scratchSamples.length < needed) scratchSamples = new SmokeVertex[needed];
        var samples = scratchSamples;
        for (int y = 0; y <= segV; y++) {
            for (int x = 0; x <= segU; x++) {
                samples[y * cols + x] = sampleSkullSmoke(region, (float) x / segU, (float) y / segV,
                        ageTicks, actorSeed, regionId, phaseOffset, alphaScale, jawOpen, lift);
            }
        }
        for (int j = 0; j < segV; j++) {
            for (int i = 0; i < segU; i++) {
                emitSmokeVertex(out, mat, normMat, samples[j * cols + i], tint);
                emitSmokeVertex(out, mat, normMat, samples[(j + 1) * cols + i], tint);
                emitSmokeVertex(out, mat, normMat, samples[(j + 1) * cols + i + 1], tint);
                emitSmokeVertex(out, mat, normMat, samples[j * cols + i + 1], tint);
            }
        }
    }

    private record SmokeVertex(Vec3 p,Vec3 normal,float u,float v,int alpha,int phase,int gust) { }
    private static SmokeVertex sampleSkullSmoke(
                                           String region, float u, float v, double ageTicks, int actorSeed,
                                           int regionId, double phaseOffset, float alphaScale,
                                           double jawOpen, double lift) {
        Vec3 base = evalRegionPoint(region, u, v, jawOpen, lift);
        Vec3 disp = RyujinSmokeV21Wind.displacement(ageTicks, actorSeed, regionId, u, v, true, true).scale(0.45);
        Vec3 p = RyujinSmokeBody.move(base, ageTicks, actorSeed).add(disp.scale(.45));
        Vec3 du = evalRegionPoint(region, Math.min(1.0f, u + 0.02f), v, jawOpen, lift)
                .subtract(evalRegionPoint(region, Math.max(0.0f, u - 0.02f), v, jawOpen, lift));
        Vec3 dv = evalRegionPoint(region, u, Math.min(1.0f, v + 0.02f), jawOpen, lift)
                .subtract(evalRegionPoint(region, u, Math.max(0.0f, v - 0.02f), jawOpen, lift));
        Vec3 norm = du.cross(dv);
        if (norm.lengthSqr() < 1.0e-6) norm = new Vec3(0.0, 1.0, 0.0);
        else norm = norm.normalize();
        double edgeFade = Math.sin(Math.PI * u) * Math.sin(Math.PI * v);
        int a = Math.max(0, Math.min(255, (int) (255.0 * alphaScale * RyujinSmokeBody.growth(ageTicks, base.y) * Math.pow(Math.max(0.0, edgeFade), .8))));
        int ph = Math.max(0, Math.min(255, (int) (phaseOffset * 255.0)));
        int gw = Math.max(0, Math.min(255, (int) (255.0 * Math.sin(Math.PI * u) * v)));
        return new SmokeVertex(p,norm,u,v,a,ph,gw);
    }

    private static void emitSmokeVertex(VertexConsumer out,org.joml.Matrix4f mat,org.joml.Matrix3f normMat,SmokeVertex s,int tint) {
        Vec3 p=s.p(),norm=s.normal();
        out.vertex(mat, (float) p.x, (float) p.y, (float) p.z)
                .color(tint, Math.max(0, tint - 2), Math.min(255, tint + 4), s.alpha())
                .uv(s.u(), 1.0f - s.v())
                .overlayCoords(s.phase(), s.gust())
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normMat, (float) norm.x, (float) norm.y, (float) norm.z)
                .endVertex();
    }

    private static void renderInterior(VertexConsumer out, PoseStack pose, double tick, int seed) {
        // Closed low-cost inner volume. Front is recessed behind eyes/nose/mouth.
        var mat = pose.last().pose();
        var normMat = pose.last().normal();
        for (int row = 0; row < 10; row++) {
            for (int col = 0; col < 20; col++) {
                double u = col / 20.0, v = row / 10.0;
                Vec3 a = RyujinSmokeBody.core(u, v), b = RyujinSmokeBody.core(u + .05, v);
                Vec3 c = RyujinSmokeBody.core(u + .05, v + .1), d = RyujinSmokeBody.core(u, v + .1);
                emitInteriorVert(out, mat, normMat, a, tick, seed);
                emitInteriorVert(out, mat, normMat, b, tick, seed);
                emitInteriorVert(out, mat, normMat, c, tick, seed);
                emitInteriorVert(out, mat, normMat, a, tick, seed);
                emitInteriorVert(out, mat, normMat, c, tick, seed);
                emitInteriorVert(out, mat, normMat, d, tick, seed);
                lastBaseTriangles += 2;
            }
        }
    }

    private static void emitInteriorVert(VertexConsumer out, org.joml.Matrix4f mat, org.joml.Matrix3f normMat,
                                         Vec3 p, double tick, int seed) {
        double density = RyujinSmokeBody.growth(tick, p.y) * sceneOpacity;
        Vec3 moved = RyujinSmokeBody.move(p, tick, seed);
        var normal = SCRATCH_NORMAL.set((float) (p.x / (22 * 22)), (float) ((p.y - 23) / (18 * 18)), (float) ((p.z - 9) / (11 * 11)));
        normMat.transform(normal).normalize();
        var view = SCRATCH_VIEW.set((float) moved.x, (float) moved.y, (float) moved.z);
        mat.transformPosition(view);
        float facing = Math.abs(normal.dot(view.normalize()));
        density *= RyujinBankaiTimeline.smooth((facing - .12) / .65);
        int shade = (int) (12 + 6 * Math.sin(p.x * .22 + p.y * .18 + tick * .025));
        out.vertex(mat, (float) moved.x, (float) moved.y, (float) moved.z)
                .color(shade, shade, shade + 2, (int) (210 * density)).endVertex();
    }

    private static void emitProbeSphere(VertexConsumer out, PoseStack pose, Vec3 center, float radius) {
        var mat = pose.last().pose();
        int stacks = 12, slices = 20;
        for (int i = 0; i < stacks; i++) {
            double phi0 = Math.PI * (-0.5 + (double) i / stacks);
            double phi1 = Math.PI * (-0.5 + (double) (i + 1) / stacks);
            for (int j = 0; j < slices; j++) {
                double th0 = 2.0 * Math.PI * j / slices;
                double th1 = 2.0 * Math.PI * (j + 1) / slices;
                Vec3 p00 = spherePt(center, radius, phi0, th0);
                Vec3 p10 = spherePt(center, radius, phi1, th0);
                Vec3 p11 = spherePt(center, radius, phi1, th1);
                Vec3 p01 = spherePt(center, radius, phi0, th1);
                putProbeVert(out, mat, p00); putProbeVert(out, mat, p10); putProbeVert(out, mat, p11);
                putProbeVert(out, mat, p00); putProbeVert(out, mat, p11); putProbeVert(out, mat, p01);
            }
        }
    }

    private static Vec3 spherePt(Vec3 c, float r, double phi, double th) {
        return c.add(r * Math.cos(phi) * Math.cos(th), r * Math.sin(phi), r * Math.cos(phi) * Math.sin(th));
    }

    private static void putProbeVert(VertexConsumer out, org.joml.Matrix4f mat, Vec3 p) {
        out.vertex(mat, (float) p.x, (float) p.y, (float) p.z).color(255, 228, 128, 245).endVertex();
    }
}
