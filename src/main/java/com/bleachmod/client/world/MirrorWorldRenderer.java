package com.bleachmod.client.world;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.common.world.mirror.MirrorWorld;
import com.bleachmod.server.world.BleachDimensions;
import com.mojang.blaze3d.platform.GlStateManager.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import java.util.function.Consumer;

/**
 * Everything of the inner world of Senbonzakura that is not a block: the blades, the trees seen in the water, the trees that come apart, the petals
 * and the rings. Meshes are made once and kept in the card; what lies under the water is drawn before it, so the water covers it.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class MirrorWorldRenderer {
    private static final ResourceLocation STEEL = Reference.id("textures/entity/inner_blade.png"), PETAL = Reference.id("textures/entity/inner_petal.png");
    private static ShaderInstance shader; private static VertexBuffer steel, light, sword, swordLight; private static final VertexBuffer[] TREES = new VertexBuffer[MirrorWorld.VARIANTS];
    /** Time spent handing all of it over in the last frame, for whoever measures. */
    public static long costNs;
    private MirrorWorldRenderer() { }

    @Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void sky(RegisterDimensionSpecialEffectsEvent e) { e.register(BleachDimensions.INNER_WORLD_SENBONZAKURA.location(), new MirrorSky()); }
        @SubscribeEvent public static void shaders(RegisterShadersEvent e) {
            try { e.registerShader(new ShaderInstance(e.getResourceProvider(), Reference.id("inner_mirror"), DefaultVertexFormat.POSITION_COLOR_TEX), s -> shader = s); } catch (java.io.IOException | RuntimeException error) { LogUtils.getLogger().error("Inner world of Senbonzakura: its shader is missing, the blades will not be seen", error); }
        }
        /** The trees carry places of the atlas: they are made again with it. */
        @SubscribeEvent public static void atlas(TextureStitchEvent.Post e) { if (e.getAtlas().location().equals(TextureAtlas.LOCATION_BLOCKS)) RenderSystem.recordRenderCall(() -> { for (int i = 0; i < TREES.length; i++) if (TREES[i] != null) { TREES[i].close(); TREES[i] = null; } }); }
    }
    private static VertexBuffer mesh(Consumer<VertexConsumer> shape) { var b = new BufferBuilder(1 << 16); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX); shape.accept(b); var mesh = new VertexBuffer(VertexBuffer.Usage.STATIC); mesh.bind(); mesh.upload(b.end()); VertexBuffer.unbind(); return mesh; }
    private static VertexBuffer tree(int variant) { return TREES[variant] == null ? TREES[variant] = mesh(to -> MirrorTreeMesh.build(variant, to)) : TREES[variant]; }

    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        boolean under = e.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES, over = e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES;
        if (!under && !over || !MirrorWorldClient.here() || MirrorWorldClient.floor == null || shader == null) return; long began = System.nanoTime(); var mc = Minecraft.getInstance(); float partial = e.getPartialTick();
        if (steel == null) { steel = mesh(MirrorBlade::steel); light = mesh(MirrorBlade::light); sword = mesh(MirrorBlade::sword); swordLight = mesh(MirrorBlade::swordLight); } if (under) for (int i = 0; i < TREES.length; i++) tree(i);
        var target = over && mc.levelRenderer.getParticlesTarget() != null ? mc.levelRenderer.getParticlesTarget() : mc.getMainRenderTarget(); target.bindWrite(false);
        RenderSystem.enableDepthTest(); RenderSystem.depthFunc(515); RenderSystem.disableCull(); RenderSystem.enableBlend(); var eye = e.getCamera().getPosition(); var draw = new Draw(e, eye);
        if (under) { below(draw, partial); above(draw, partial); } else { shine(draw, partial, false); rings(draw, partial); petals(draw, partial, false); }
        RenderSystem.setShaderColor(1, 1, 1, 1); RenderSystem.defaultBlendFunc(); RenderSystem.disableBlend(); RenderSystem.enableCull(); RenderSystem.depthMask(true); VertexBuffer.unbind(); mc.getMainRenderTarget().bindWrite(false); costNs = (under ? 0 : costNs) + System.nanoTime() - began;
    }
    private record Draw(RenderLevelStageEvent e, Vec3 eye) {
        /** From the left side of the avenue, right side up, to wherever this one stands. */
        Matrix4f at(double x, double y, double z, boolean mirrored, boolean below) { return new Matrix4f(e.getPoseStack().last().pose()).translate((float) (x - eye.x), (float) (y - eye.y), (float) (z - eye.z)).scale(mirrored ? -1 : 1, below ? -1 : 1, 1); }
        boolean seen(double x, double z, double y0, double y1, double half) { return e.getFrustum().isVisible(new net.minecraft.world.phys.AABB(x - half, y0, z - half, x + half, y1, z + half)); }
        void mesh(VertexBuffer mesh, Matrix4f at, float rise, float dissolve, float drift, boolean glow) {
            shader.safeGetUniform("Cut").set(1F); shader.safeGetUniform("Rise").set(rise); shader.safeGetUniform("Dissolve").set(dissolve); shader.safeGetUniform("Drift").set(drift); shader.safeGetUniform("Glow").set(glow ? 1F : 0F); mesh.bind(); mesh.drawWithShader(at, e.getProjectionMatrix(), shader);
        }
    }
    private static void tint(float k) {
        // The light of this place as the blocks get it, with the brightness chosen by the player.
        float gamma = Minecraft.getInstance().options.gamma().get().floatValue(); var c = MirrorSky.LIGHT; float[] out = new float[3]; for (int i = 0; i < 3; i++) { float bright = 1 - (float) Math.pow(1 - c[i], 4); out[i] = Mth.lerp(.04F, Mth.lerp(gamma, c[i], bright), .75F) * k; } RenderSystem.setShaderColor(out[0], out[1], out[2], 1);
    }
    private static double water() { return MirrorWorldClient.floor.getY() + 1; }

    /** What the water shows: the blade each tree is, and after the name, the tree each blade was. */
    private static void below(Draw d, float partial) {
        RenderSystem.depthMask(true); RenderSystem.defaultBlendFunc(); double y = water();
        for (int pair = 0; pair < MirrorWorld.PAIRS; pair++) for (int side = -1; side <= 1; side += 2) { var foot = MirrorWorldClient.foot(pair, side); if (!d.seen(foot.x, foot.z, y - 19, y, 11)) continue; float k = MirrorWorldClient.change(pair, partial);
            if (k < 1) { tint(1.5F); RenderSystem.setShaderTexture(0, STEEL); d.mesh(steel, d.at(foot.x, y, foot.z, side > 0, true), sink(k), fade(k), 0, false); }
            if (k > .3F) { tint(.8F); RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS); float come = 1 - Mth.clamp((k - .3F) / .7F, 0, 1); d.mesh(tree(MirrorWorld.variant(pair, side)), treeAt(d, pair, side, true), 0, come, .0001F, false); }
        }
        shine(d, partial, true); var mc = Minecraft.getInstance(); float mine = Mth.clamp((MirrorWorldClient.nameAge(partial) - 44) / 30, 0, 1);
        if (mine > 0 && mc.player != null && !mc.player.isSpectator()) { mine = mine * mine * (3 - 2 * mine); var at = mc.player.getPosition(partial); boolean calm = VisualComfort.reducedMotion(); double deep = at.y - y; if (deep < 4) {
            // It comes up from the deep and stops at the sole; as deep below the water as its owner is above it.
            var m = d.at(at.x, y - Math.max(0, deep), at.z, false, true).rotateY((float) Math.toRadians(mc.player.getViewYRot(partial))); tint(1.5F); RenderSystem.setShaderTexture(0, STEEL); d.mesh(sword, m, calm ? 0 : (1 - mine) * 7, calm ? 1 - mine : 0, 0, false);
            RenderSystem.depthMask(false); RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE); RenderSystem.setShaderColor(1, 1, 1, 1.9F * mine); d.mesh(swordLight, m, calm ? 0 : (1 - mine) * 7, 0, 0, true); RenderSystem.depthMask(true); RenderSystem.defaultBlendFunc(); } }
        petals(d, partial, true);
    }
    private static Matrix4f treeAt(Draw d, int pair, int side, boolean below) { return d.at(MirrorWorldClient.floor.getX() + (side < 0 ? -MirrorWorld.SIDE : MirrorWorld.SIDE + 1), water() - (below ? -1 : 1), MirrorWorldClient.floor.getZ() + MirrorWorld.foot(pair), side > 0, below); }
    /** The trees that are coming apart, over the real ones until those are gone, and the blades that rise in their place. */
    private static void above(Draw d, float partial) {
        if (MirrorWorldClient.nameAge(partial) < 0) return; RenderSystem.depthMask(true); RenderSystem.defaultBlendFunc(); double y = water(); boolean calm = VisualComfort.reducedMotion();
        for (int pair = 0; pair < MirrorWorld.PAIRS; pair++) for (int side = -1; side <= 1; side += 2) { var foot = MirrorWorldClient.foot(pair, side); if (!d.seen(foot.x, foot.z, y, y + 20, 11)) continue; float k = MirrorWorldClient.change(pair, partial); if (MirrorWorldClient.nameAge(partial) < pair * MirrorWorld.BEAT) continue;
            if (k < 1) { tint(1); RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS); RenderSystem.polygonOffset(-1, -1); RenderSystem.enablePolygonOffset(); d.mesh(tree(MirrorWorld.variant(pair, side)), treeAt(d, pair, side, false), 0, Math.max(.0001F, (k - .2F) / .75F), calm ? .0001F : 1, false); RenderSystem.disablePolygonOffset(); }
            if (k > .15F) { tint(1); RenderSystem.setShaderTexture(0, STEEL); d.mesh(steel, d.at(foot.x, y, foot.z, side > 0, false), calm ? 0 : rise(k), calm ? 1 - rise01(k) : 0, 0, false); }
        }
    }
    private static float rise01(float k) { float t = Mth.clamp((k - .15F) / .85F, 0, 1); return 1 - (1 - t) * (1 - t) * (1 - t); }
    private static float rise(float k) { return (rise01(k) - 1) * (MirrorWorld.HIGH + .2F); }
    private static float sink(float k) { return VisualComfort.reducedMotion() ? 0 : -Mth.clamp(k / .7F, 0, 1) * (MirrorWorld.HIGH + .2F); }
    private static float fade(float k) { return VisualComfort.reducedMotion() ? k : 0; }
    private static void shine(Draw d, float partial, boolean below) {
        RenderSystem.depthMask(false); RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE); RenderSystem.setShaderTexture(0, STEEL); double y = water();
        for (int pair = 0; pair < MirrorWorld.PAIRS; pair++) for (int side = -1; side <= 1; side += 2) { float k = MirrorWorldClient.change(pair, partial); if (below ? k >= 1 : k <= .15F) continue; var foot = MirrorWorldClient.foot(pair, side); if (!d.seen(foot.x, foot.z, below ? y - 20 : y, below ? y : y + 20, 4)) continue;
            // The water takes half of what is under it.
            boolean calm = VisualComfort.reducedMotion(); RenderSystem.setShaderColor(1, 1, 1, below ? 1.9F * (1 - k) : calm ? rise01(k) : 1); d.mesh(light, d.at(foot.x, y, foot.z, side > 0, below), below ? sink(k) : calm ? 0 : rise(k), 0, 0, true); }
        RenderSystem.defaultBlendFunc(); RenderSystem.depthMask(true);
    }
    /** Quads made anew each frame, all with one call. */
    private static void batch(Draw d, ResourceLocation texture, boolean glow, Consumer<BufferBuilder> shape) {
        shader.safeGetUniform("Cut").set(0F); shader.safeGetUniform("Rise").set(0F); shader.safeGetUniform("Dissolve").set(0F); shader.safeGetUniform("Drift").set(0F); shader.safeGetUniform("Glow").set(glow ? 1F : 0F); RenderSystem.setShaderTexture(0, texture); RenderSystem.setShaderColor(1, 1, 1, 1); RenderSystem.setShader(() -> shader);
        var b = Tesselator.getInstance().getBuilder(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX); shape.accept(b); var made = b.endOrDiscardIfEmpty(); if (made == null) return; var view = RenderSystem.getModelViewStack(); view.pushPose(); view.mulPoseMatrix(d.e.getPoseStack().last().pose()); RenderSystem.applyModelViewMatrix(); BufferUploader.drawWithShader(made); view.popPose(); RenderSystem.applyModelViewMatrix();
    }
    private static final int PARTS = 36; private static final float[] COS = new float[PARTS + 1], SIN = new float[PARTS + 1]; static { for (int i = 0; i <= PARTS; i++) { COS[i] = (float) Math.cos(Math.PI * 2 * i / PARTS); SIN[i] = (float) Math.sin(Math.PI * 2 * i / PARTS); } }
    /** Each wave is a line of light with a soft slope inside, and a second, weaker one after it. */
    private static void rings(Draw d, float partial) {
        if (MirrorWorldClient.rings.isEmpty()) return; RenderSystem.depthMask(false); RenderSystem.defaultBlendFunc(); boolean calm = VisualComfort.reducedMotion(); float y = (float) (water() + .015 - d.eye.y);
        batch(d, STEEL, true, b -> { for (var r : MirrorWorldClient.rings) { float t = (r.age + partial) / r.life; if (t >= 1) continue; float x = (float) (r.x - d.eye.x), z = (float) (r.z - d.eye.z), strong = (float) MirrorSteps.strength(t, calm), line = (float) MirrorSteps.line(t);
            for (int k = 0; k < 2; k++) { float late = k == 0 ? t : t - .12F; if (late <= 0) continue; float size = r.reach * (float) MirrorSteps.size(late, calm) * (k == 0 ? 1 : .6F), a = Math.min(1, strong * (k == 0 ? 1.15F : .6F)); circle(b, x, y, z, size, .058F * line, a, k == 0 ? Math.min(size * .5F, .55F) : 0); } } });
        RenderSystem.depthMask(true);
    }
    /** The line is widened where it is seen nearly edge on, so that it does not vanish at the height of the eyes. */
    private static void circle(BufferBuilder b, float x, float y, float z, float size, float line, float a, float slope) {
        float[] in = new float[PARTS + 1], out = new float[PARTS + 1];
        for (int i = 0; i <= PARTS; i++) { float px = x + COS[i] * size, pz = z + SIN[i] * size, far = (float) Math.sqrt(px * px + pz * pz), along = far < .01F ? 0 : Math.abs(px * COS[i] + pz * SIN[i]) / far, steep = Math.abs(y) / (float) Math.sqrt(far * far + y * y); float wide = Math.max(line, far * .0035F) * (1 + along * Math.min(2.2F, .55F / Math.max(.12F, steep) - .55F)); out[i] = size + wide * .5F; in[i] = Math.max(0, size - wide * .5F); }
        for (int i = 0; i < PARTS; i++) {
            dot(b, x + COS[i] * in[i], y, z + SIN[i] * in[i], a); dot(b, x + COS[i + 1] * in[i + 1], y, z + SIN[i + 1] * in[i + 1], a); dot(b, x + COS[i + 1] * out[i + 1], y, z + SIN[i + 1] * out[i + 1], a); dot(b, x + COS[i] * out[i], y, z + SIN[i] * out[i], a);
            if (slope > 0) { float p = Math.max(0, in[i] - slope), q = Math.max(0, in[i + 1] - slope); dot(b, x + COS[i] * p, y, z + SIN[i] * p, 0); dot(b, x + COS[i + 1] * q, y, z + SIN[i + 1] * q, 0); dot(b, x + COS[i + 1] * in[i + 1], y, z + SIN[i + 1] * in[i + 1], a * .3F); dot(b, x + COS[i] * in[i], y, z + SIN[i] * in[i], a * .3F); }
        }
    }
    private static void dot(BufferBuilder b, double x, double y, double z, float a) { b.vertex(x, y, z).color(.93F, .88F, 1F, a).uv(62 / 64F, 2 / 288F).endVertex(); }
    /** Petals over the water; and in the water, for each of them, a splinter of steel. */
    private static void petals(Draw d, float partial, boolean below) {
        if (MirrorWorldClient.petals.isEmpty()) return; RenderSystem.defaultBlendFunc(); double water = water();
        batch(d, below ? STEEL : PETAL, false, b -> { for (var p : MirrorWorldClient.petals) { if (below && p.wet >= 0) continue; double x = Mth.lerp(partial, p.ox, p.x) - d.eye.x, y = Mth.lerp(partial, p.oy, p.y), z = Mth.lerp(partial, p.oz, p.z) - d.eye.z; if (below) y = 2 * water - y; y -= d.eye.y;
            float turn = p.turn + (p.wet >= 0 ? 0 : (p.age + partial) * p.spin), left = Mth.clamp(Math.min((p.life - p.age - partial) / 14, p.wet >= 0 ? (40 - p.wet - partial) / 40 : 1), 0, 1), s = p.size * (p.wet >= 0 ? left : Math.min(1, left)); double cx = Math.cos(turn) * s, cz = Math.sin(turn) * s, tilt = p.wet >= 0 ? 0 : Math.sin(turn * .7 + 1) * s, flat = p.wet >= 0 ? s : Math.cos(turn * .7 + 1) * s; double ox = -Math.sin(turn) * flat, oz = Math.cos(turn) * flat; if (below) { ox *= .28; oz *= .28; tilt *= .28; }
            float u0 = below ? 61 / 64F : 0, u1 = below ? 62 / 64F : 1, v0 = below ? 1 / 288F : 0, v1 = below ? 2 / 288F : 1, r = below ? .78F : 1, g = below ? .8F : 1, a = 1;
            b.vertex(x - cx - ox, y - tilt, z - cz - oz).color(r, g, 1F, a).uv(u0, v0).endVertex(); b.vertex(x + cx - ox, y - tilt, z + cz - oz).color(r, g, 1F, a).uv(u1, v0).endVertex(); b.vertex(x + cx + ox, y + tilt, z + cz + oz).color(r, g, 1F, a).uv(u1, v1).endVertex(); b.vertex(x - cx + ox, y + tilt, z - cz + oz).color(r, g, 1F, a).uv(u0, v1).endVertex(); } });
    }
}
