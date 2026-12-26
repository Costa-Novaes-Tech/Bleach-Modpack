package com.bleachmod.client.world;

import com.bleachmod.Reference;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import java.lang.Math;

/** The sky of the inner world of Senbonzakura: a dusk that never moves, a few stars, and an immense moon at the end of the avenue, cut by the horizon, whose image lies under the water. */
public final class MirrorSky extends DimensionSpecialEffects {
    private static final ResourceLocation MOON = Reference.id("textures/environment/inner_moon.png");
    /** By degrees above the horizon: dark enough for the moon and the edges of the blades to be the light of the place. */
    private static final double[][] SKY = {{0, 0x9A, 0x74, 0xAC}, {5, 0x8D, 0x69, 0xA6}, {13, 0x76, 0x59, 0x98}, {22, 0x5E, 0x4A, 0x86}, {34, 0x3F, 0x33, 0x6D}, {50, 0x24, 0x1D, 0x4B}, {70, 0x15, 0x11, 0x33}, {90, 0x0E, 0x0B, 0x25}};
    /** Below the horizon, where the sky is only seen through the water. Near it the tint of the fog, or the far edge of the water would show as a grey band. */
    private static final double[][] DEEP = {{0, 0x7F, 0x61, 0xA1}, {2, 0x62, 0x4C, 0x8F}, {6, 0x48, 0x37, 0x77}, {14, 0x31, 0x25, 0x5D}, {30, 0x25, 0x1D, 0x47}, {90, 0x1B, 0x15, 0x38}};
    /** Fog, the one a visit begins in, and the light everything is seen in: clear and a little cold. */
    static final float[] FOG = {0x84 / 255F, 0x64 / 255F, 0xA0 / 255F}, DUSK = {0x5A / 255F, 0x49 / 255F, 0x88 / 255F}, LIGHT = {.93F, .915F, 1F};
    private static final float FAR = 100, MOON_HALF = 26, MOON_Y = 9; private static final int ROUND = 48;
    private VertexBuffer dome;

    public MirrorSky() { super(Float.NaN, true, SkyType.NONE, false, true); }
    @Override public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) { return color; }
    @Override public boolean isFoggyAt(int x, int y) { return false; }
    @Override public boolean renderClouds(ClientLevel level, int ticks, float partial, PoseStack pose, double x, double y, double z, Matrix4f projection) { return true; }
    @Override public boolean renderSnowAndRain(ClientLevel level, int ticks, float partial, LightTexture light, double x, double y, double z) { return true; }
    @Override public void adjustLightmapColors(ClientLevel level, float partial, float darken, float sky, float block, int x, int y, Vector3f colors) { colors.set(LIGHT[0], LIGHT[1], LIGHT[2]); }

    @Override public boolean renderSky(ClientLevel level, int ticks, float partial, PoseStack pose, Camera camera, Matrix4f projection, boolean foggy, Runnable fog) {
        if (dome == null) { dome = new VertexBuffer(VertexBuffer.Usage.STATIC); var b = new BufferBuilder(16384); dome(b); dome.bind(); dome.upload(b.end()); VertexBuffer.unbind(); }
        RenderSystem.depthMask(false); RenderSystem.disableCull(); RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.setShaderColor(1, 1, 1, 1);
        dome.bind(); dome.drawWithShader(pose.last().pose(), projection, GameRenderer.getPositionColorShader()); VertexBuffer.unbind();
        var matrix = pose.last().pose(); var t = Tesselator.getInstance(); var b = t.getBuilder();
        // Its light on the air and on the water.
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE); RenderSystem.setShader(GameRenderer::getPositionColorShader); b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int down = 0; down < 2; down++) for (int i = 0; i < ROUND; i++) { double p = Math.PI * i / ROUND, q = Math.PI * (i + 1) / ROUND; float way = down == 0 ? 1 : -1; float strong = down == 0 ? .117F : .054F, reach = MOON_HALF * 2.3F;
            b.vertex(matrix, 0, way * MOON_Y * .4F, FAR).color(1F, .86F, .93F, strong).endVertex(); b.vertex(matrix, (float) Math.cos(p) * reach, way * (float) Math.sin(p) * reach, FAR).color(1F, .8F, .92F, 0F).endVertex(); b.vertex(matrix, (float) Math.cos(q) * reach, way * (float) Math.sin(q) * reach, FAR).color(1F, .8F, .92F, 0F).endVertex(); }
        t.end(); RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader); RenderSystem.setShaderTexture(0, MOON); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float top = MOON_Y + MOON_HALF, cut = top / (2 * MOON_HALF); moon(b, matrix, top, 0, 0, cut, 1, 1);
        // The image: whole near the horizon and lost in the deep, broken in three strips by the still water.
        float[] at = {0, -.7F, -9, -9.8F, -20, -21, -top}; for (int i = 0; i + 1 < at.length; i++) { float shift = i % 2 == 0 ? 0 : 1.6F; strip(b, matrix, at[i], at[i + 1], shift, cut * (1 + at[i] / top), cut * (1 + at[i + 1] / top), .85F * (1 + at[i] / top * .85F), .85F * (1 + at[i + 1] / top * .85F)); }
        t.end();
        float veil = 1 - MirrorWorldClient.open(partial); if (veil > .002F) veil(matrix, veil);
        RenderSystem.enableCull(); RenderSystem.disableBlend(); RenderSystem.depthMask(true); return true;
    }
    private static void moon(BufferBuilder b, Matrix4f m, float y0, float y1, float v0, float v1, float a0, float a1) { strip(b, m, y0, y1, 0, v0, v1, a0, a1); }
    private static void strip(BufferBuilder b, Matrix4f m, float y0, float y1, float shift, float v0, float v1, float a0, float a1) {
        b.vertex(m, -MOON_HALF + shift, y0, FAR).uv(0, v0).color(1, 1, 1, a0).endVertex(); b.vertex(m, MOON_HALF + shift, y0, FAR).uv(1, v0).color(1, 1, 1, a0).endVertex(); b.vertex(m, MOON_HALF + shift, y1, FAR).uv(1, v1).color(1, 1, 1, a1).endVertex(); b.vertex(m, -MOON_HALF + shift, y1, FAR).uv(0, v1).color(1, 1, 1, a1).endVertex();
    }
    /** While the world opens, the far of it is still the fog. */
    private static void veil(Matrix4f m, float a) {
        var c = MirrorWorldClient.fogColor(Minecraft.getInstance().getFrameTime()); RenderSystem.setShader(GameRenderer::getPositionColorShader); var t = Tesselator.getInstance(); var b = t.getBuilder(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); float s = 90;
        float[][] p = {{-s, -s, -s}, {s, -s, -s}, {s, s, -s}, {-s, s, -s}, {-s, -s, s}, {s, -s, s}, {s, s, s}, {-s, s, s}}; int[][] f = {{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 4, 7, 3}, {1, 5, 6, 2}, {3, 2, 6, 7}, {0, 1, 5, 4}}; for (var q : f) for (int i : q) b.vertex(m, p[i][0], p[i][1], p[i][2]).color(c[0], c[1], c[2], a).endVertex(); t.end();
    }
    private static void dome(BufferBuilder b) {
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); for (int half = 0; half < 2; half++) for (int up = 0; up < 45; up++) for (int i = 0; i < ROUND; i++) { double e0 = 90 * Math.pow(up / 45.0, 1.4), e1 = 90 * Math.pow((up + 1) / 45.0, 1.4); int way = half == 0 ? 1 : -1; var c = half == 0 ? SKY : DEEP; point(b, i, e0, way, c); point(b, i + 1, e0, way, c); point(b, i + 1, e1, way, c); point(b, i, e1, way, c); }
        var r = RandomSource.create(11); for (int i = 0; i < 170; i++) { double e = Math.toRadians(24 + 62 * Math.sqrt(r.nextDouble())), a = r.nextDouble() * Math.PI * 2, s = .1 + r.nextDouble() * .17; var at = new Vector3d(Math.cos(e) * Math.sin(a), Math.sin(e), Math.cos(e) * Math.cos(a)); var side = new Vector3d(at.z, 0, -at.x).normalize(s); var over = new Vector3d(at).cross(side).normalize(s); at.mul(96); float bright = .3F + r.nextFloat() * .5F;
            for (int[] k : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) b.vertex(at.x + side.x * k[0] + over.x * k[1], at.y + side.y * k[0] + over.y * k[1], at.z + side.z * k[0] + over.z * k[1]).color(1F, .93F, .97F, bright).endVertex(); }
    }
    private static void point(BufferBuilder b, int i, double up, int way, double[][] colors) {
        double e = Math.toRadians(up), a = Math.PI * 2 * i / ROUND; int k = 0; while (k < colors.length - 2 && colors[k + 1][0] < up) k++; double f = Math.min(1, Math.max(0, (up - colors[k][0]) / (colors[k + 1][0] - colors[k][0])));
        int[] c = new int[3]; for (int n = 0; n < 3; n++) c[n] = (int) Math.round(colors[k][n + 1] + (colors[k + 1][n + 1] - colors[k][n + 1]) * f); b.vertex(Math.cos(e) * Math.sin(a) * FAR, way * Math.sin(e) * FAR, Math.cos(e) * Math.cos(a) * FAR).color(c[0], c[1], c[2], 255).endVertex();
    }
}
