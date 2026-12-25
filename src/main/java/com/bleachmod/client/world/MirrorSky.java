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
    /** How dark the far of the world is. Only the sky, its image, the fog and the light around the moon: nothing that stands in the avenue. A is the approved one; B and C are there to be compared. */
    public enum Backdrop {
        A(new double[][]{{0, 0xF6, 0xDC, 0xE6}, {5, 0xEC, 0xCB, 0xDF}, {13, 0xC9, 0xA6, 0xCF}, {22, 0xA4, 0x87, 0xBE}, {34, 0x66, 0x52, 0x96}, {50, 0x35, 0x2B, 0x66}, {70, 0x1D, 0x18, 0x42}, {90, 0x14, 0x10, 0x31}}, 0xDBBAD6, 1, 1),
        B(new double[][]{{0, 0xCD, 0xA6, 0xC8}, {5, 0xBF, 0x96, 0xC1}, {13, 0x9E, 0x7B, 0xB1}, {22, 0x7E, 0x65, 0xA2}, {34, 0x51, 0x40, 0x82}, {50, 0x2C, 0x23, 0x58}, {70, 0x19, 0x14, 0x3B}, {90, 0x11, 0x0D, 0x2B}}, 0xB690BB, .84F, .7F),
        C(new double[][]{{0, 0x9A, 0x74, 0xAC}, {5, 0x8D, 0x69, 0xA6}, {13, 0x76, 0x59, 0x98}, {22, 0x5E, 0x4A, 0x86}, {34, 0x3F, 0x33, 0x6D}, {50, 0x24, 0x1D, 0x4B}, {70, 0x15, 0x11, 0x33}, {90, 0x0E, 0x0B, 0x25}}, 0x8464A0, .68F, .45F);
        /** By degrees above the horizon. */
        final double[][] sky; final float[] fog; final float deep, halo;
        Backdrop(double[][] sky, int fog, float deep, float halo) { this.sky = sky; this.fog = new float[]{(fog >> 16 & 255) / 255F, (fog >> 8 & 255) / 255F, (fog & 255) / 255F}; this.deep = deep; this.halo = halo; }
    }
    /** The approved one unless -Dbleachmod.mirrorBackdrop or /bleachfundo says otherwise. Never kept. */
    private static Backdrop backdrop = Backdrop.valueOf(System.getProperty("bleachmod.mirrorBackdrop", "A"));
    public static Backdrop backdrop() { return backdrop; }
    public static void backdrop(Backdrop b) { backdrop = b; }
    /** Below the horizon, where the sky is only seen through the water. */
    private static final double[][] DEEP = {{0, 0xD2, 0xB4, 0xD8}, {2, 0xA2, 0x8B, 0xC0}, {6, 0x74, 0x61, 0xA2}, {14, 0x4C, 0x3E, 0x82}, {30, 0x36, 0x2B, 0x68}, {90, 0x28, 0x1F, 0x52}};
    /** The fog a visit begins in, and the light everything is seen in: clear and a little cold. */
    static final float[] DUSK = {0x5A / 255F, 0x49 / 255F, 0x88 / 255F}, LIGHT = {.93F, .915F, 1F};
    private static final float FAR = 100, MOON_HALF = 26, MOON_Y = 9; private static final int ROUND = 48;
    private VertexBuffer dome; private Backdrop made;

    public MirrorSky() { super(Float.NaN, true, SkyType.NONE, false, true); }
    @Override public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) { return color; }
    @Override public boolean isFoggyAt(int x, int y) { return false; }
    @Override public boolean renderClouds(ClientLevel level, int ticks, float partial, PoseStack pose, double x, double y, double z, Matrix4f projection) { return true; }
    @Override public boolean renderSnowAndRain(ClientLevel level, int ticks, float partial, LightTexture light, double x, double y, double z) { return true; }
    @Override public void adjustLightmapColors(ClientLevel level, float partial, float darken, float sky, float block, int x, int y, Vector3f colors) { colors.set(LIGHT[0], LIGHT[1], LIGHT[2]); }

    @Override public boolean renderSky(ClientLevel level, int ticks, float partial, PoseStack pose, Camera camera, Matrix4f projection, boolean foggy, Runnable fog) {
        if (made != backdrop) { made = backdrop; if (dome != null) dome.close(); dome = new VertexBuffer(VertexBuffer.Usage.STATIC); var b = new BufferBuilder(16384); dome(b, made); dome.bind(); dome.upload(b.end()); VertexBuffer.unbind(); }
        RenderSystem.depthMask(false); RenderSystem.disableCull(); RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.setShaderColor(1, 1, 1, 1);
        dome.bind(); dome.drawWithShader(pose.last().pose(), projection, GameRenderer.getPositionColorShader()); VertexBuffer.unbind();
        var matrix = pose.last().pose(); var t = Tesselator.getInstance(); var b = t.getBuilder();
        // Its light on the air and on the water.
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE); RenderSystem.setShader(GameRenderer::getPositionColorShader); b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int down = 0; down < 2; down++) for (int i = 0; i < ROUND; i++) { double p = Math.PI * i / ROUND, q = Math.PI * (i + 1) / ROUND; float way = down == 0 ? 1 : -1; float strong = (down == 0 ? .26F : .12F) * made.halo, reach = MOON_HALF * 2.3F;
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
    private static void dome(BufferBuilder b, Backdrop like) {
        // Near the horizon the water takes the tint of the fog, or the far edge of it would show as a grey band; deeper down only its darkness.
        var deep = new double[DEEP.length][4]; for (int i = 0; i < deep.length; i++) { double near = Math.max(0, 1 - DEEP[i][0] / 30); deep[i][0] = DEEP[i][0]; for (int c = 0; c < 3; c++) deep[i][c + 1] = DEEP[i][c + 1] * (near * like.fog[c] / Backdrop.A.fog[c] + (1 - near) * like.deep); }
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); for (int half = 0; half < 2; half++) for (int up = 0; up < 45; up++) for (int i = 0; i < ROUND; i++) { double e0 = 90 * Math.pow(up / 45.0, 1.4), e1 = 90 * Math.pow((up + 1) / 45.0, 1.4); int way = half == 0 ? 1 : -1; var c = half == 0 ? like.sky : deep; point(b, i, e0, way, c); point(b, i + 1, e0, way, c); point(b, i + 1, e1, way, c); point(b, i, e1, way, c); }
        var r = RandomSource.create(11); for (int i = 0; i < 170; i++) { double e = Math.toRadians(24 + 62 * Math.sqrt(r.nextDouble())), a = r.nextDouble() * Math.PI * 2, s = .1 + r.nextDouble() * .17; var at = new Vector3d(Math.cos(e) * Math.sin(a), Math.sin(e), Math.cos(e) * Math.cos(a)); var side = new Vector3d(at.z, 0, -at.x).normalize(s); var over = new Vector3d(at).cross(side).normalize(s); at.mul(96); float bright = .3F + r.nextFloat() * .5F;
            for (int[] k : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) b.vertex(at.x + side.x * k[0] + over.x * k[1], at.y + side.y * k[0] + over.y * k[1], at.z + side.z * k[0] + over.z * k[1]).color(1F, .93F, .97F, bright).endVertex(); }
    }
    private static void point(BufferBuilder b, int i, double up, int way, double[][] colors) {
        double e = Math.toRadians(up), a = Math.PI * 2 * i / ROUND; int k = 0; while (k < colors.length - 2 && colors[k + 1][0] < up) k++; double f = Math.min(1, Math.max(0, (up - colors[k][0]) / (colors[k + 1][0] - colors[k][0])));
        int[] c = new int[3]; for (int n = 0; n < 3; n++) c[n] = (int) Math.round(colors[k][n + 1] + (colors[k + 1][n + 1] - colors[k][n + 1]) * f); b.vertex(Math.cos(e) * Math.sin(a) * FAR, way * Math.sin(e) * FAR, Math.cos(e) * Math.cos(a) * FAR).color(c[0], c[1], c[2], 255).endVertex();
    }
}
