package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.light.OwnLight;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/**
 * What the power of Zaraki is made of: light, white in the middle and lemon where it ends, without any line around it. A few wide pieces, flat and open; what is drawn on each one is worked out for each dot of the screen by {@code zaraki_light}.
 * Pieces are seen through, so they go out from the farthest to the closest and leave no depth. Without the program only the strokes remain, in plain colours.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
final class ZarakiLight {
    /** The face of the pressure; a burst of leaves of light; the column of the eyepatch; one wide stroke; dust in points; a low mist; and the weight that falls on a body. The numbers of each are told in the program. */
    static final int FACE = 0, BURST = 1, COLUMN = 2, CUT = 3, DUST = 4, MIST = 5, WEIGHT = 6;
    private static final ResourceLocation STREAKS = Reference.id("textures/kido/kido_noise.png"); private static ShaderInstance program;
    private ZarakiLight() { }
    @SubscribeEvent public static void register(RegisterShadersEvent e) { program = null; try { e.registerShader(new ShaderInstance(e.getResourceProvider(), Reference.id("zaraki_light"), DefaultVertexFormat.NEW_ENTITY), s -> program = s); } catch (java.io.IOException | RuntimeException error) { LogUtils.getLogger().warn("Light of Zaraki unavailable; plain strokes instead", error); } }

    // ---- one frame ----
    /** Corners two by two along the piece: place around the camera, and place in the shape. */
    private static final class Piece { int kind, rows; double away; float[] at; float[] form, show; }
    private static final List<Piece> PIECES = new ArrayList<>(); private static BufferBuilder out; private static VertexBuffer faces; private static double cx, cy, cz, time; static int quads;
    static void begin(double camX, double camY, double camZ, double ticks) { cx = camX; cy = camY; cz = camZ; time = ticks; quads = 0; PIECES.clear(); }
    static float[] four(double a, double b, double c, double d) { return new float[]{(float) a, (float) b, (float) c, (float) d}; }
    /** A piece that stands upright: its origin is that place of the world, {@code rx, rz} the way of its x, and one of its measures is {@code unit} blocks. {@code behind}: it is sorted as if it were that much farther. */
    static void upright(int kind, double x, double y, double z, double rx, double rz, double unit, double x0, double y0, double x1, double y1, float[] form, float[] show, double behind) { upright(kind, x, y, z, rx, rz, unit, unit, x0, y0, x1, y1, form, show, behind); }
    static void upright(int kind, double x, double y, double z, double rx, double rz, double unit, double tall, double x0, double y0, double x1, double y1, float[] form, float[] show, double behind) {
        if (show[0] <= .004 && kind != DUST) return; var p = new Piece(); p.kind = kind; p.rows = 2; p.form = form; p.show = show; p.at = new float[20]; int k = 0;
        for (double v : new double[]{y0, y1}) for (double u : new double[]{x0, x1}) { p.at[k++] = (float) (x + rx * u * unit - cx); p.at[k++] = (float) (y + v * tall - cy); p.at[k++] = (float) (z + rz * u * unit - cz); p.at[k++] = (float) u; p.at[k++] = (float) v; }
        double my = Math.max(y + y0 * tall, Math.min(y + y1 * tall, cy)); p.away = Math.sqrt((x - cx) * (x - cx) + (my - cy) * (my - cy) + (z - cz) * (z - cz)) + behind; PIECES.add(p);
    }
    /** A stroke along places of the world, from number {@code from} up to {@code to} of {@code all}: turned to who looks, or lying on the floor. {@code half}: from its middle to its border, in blocks; {@code off}: how far off its places, towards the eyes or up; {@code room}: closer to the eyes than this it gets thin. */
    static void stroke(double[][] q, int from, int to, int all, double half, boolean flat, double off, double room, float[] form, float[] show) {
        if (to - from < 2 || half < .002 || show[0] <= .004) return; var p = new Piece(); p.kind = CUT; p.rows = to - from; p.form = form; p.show = show; p.at = new float[p.rows * 10]; p.away = 1e9; int k = 0;
        for (int i = from; i < to; i++) {
            double[] c = q[i], a = q[Math.max(from, i - 1)], b = q[Math.min(to - 1, i + 1)]; double tx = b[0] - a[0], ty = b[1] - a[1], tz = b[2] - a[2], vx = cx - c[0], vy = cy - c[1], vz = cz - c[2], d = Math.max(.05, Math.sqrt(vx * vx + vy * vy + vz * vz)); vx /= d; vy /= d; vz /= d; p.away = Math.min(p.away, d - (flat ? 0 : off)); double lift = flat ? off + d * .0012 : Math.min(off, d * .5); if (flat) { vx = vz = 0; vy = 1; }
            double ux = ty * vz - tz * vy, uy = tz * vx - tx * vz, uz = tx * vy - ty * vx, l = Math.sqrt(ux * ux + uy * uy + uz * uz); if (l < 1e-6) { ux = 0; uy = 1; uz = 0; l = 1; } double w = half * Math.max(.10, Math.min(1, d / room)) / l, u = i / (all - 1.0);
            for (int s = -1; s < 2; s += 2) { p.at[k++] = (float) (c[0] + vx * lift + ux * w * s - cx); p.at[k++] = (float) (c[1] + vy * lift + uy * w * s - cy); p.at[k++] = (float) (c[2] + vz * lift + uz * w * s - cz); p.at[k++] = (float) u; p.at[k++] = s; }
        }
        PIECES.add(p);
    }
    /** Puts all of it in the picture, and then what of it is light. */
    static void end() {
        if (PIECES.isEmpty()) return; PIECES.sort(Comparator.comparingDouble((Piece p) -> -p.away)); for (var p : PIECES) for (int i = 0; i < 4; i++) p.show[i] = Math.max(0, Math.min(1, p.show[i])); // each goes as one byte: more than 1 would come back as almost nothing
        boolean plain = program == null || KidoMaterial.PLAIN; if (out == null) out = new BufferBuilder(1 << 16); out.begin(VertexFormat.Mode.QUADS, plain ? DefaultVertexFormat.POSITION_COLOR : DefaultVertexFormat.NEW_ENTITY);
        for (var p : PIECES) { if (plain && p.kind != CUT && p.kind != COLUMN) continue; int overlay = whole(p.form[0]) & 0xFFFF | whole(p.form[1]) << 16, light = whole(p.form[2]) & 0xFFFF | whole(p.form[3]) << 16; for (int i = 0; i + 1 < p.rows; i++) { for (int c : new int[]{i * 2, i * 2 + 1, i * 2 + 3, i * 2 + 2}) corner(p, c * 5, overlay, light, plain); quads++; } }
        PIECES.clear(); var built = out.endOrDiscardIfEmpty(); if (built == null) return; if (faces == null) faces = new VertexBuffer(VertexBuffer.Usage.DYNAMIC); faces.bind(); faces.upload(built); VertexBuffer.unbind(); send(plain, false); if (!plain && VisualComfort.flash() > 0) OwnLight.shine(() -> send(false, true)); else OwnLight.lampsAlone();
    }
    private static int whole(float v) { return (int) Math.max(-32000, Math.min(32000, v * 512)); }
    private static void corner(Piece p, int k, int overlay, int light, boolean plain) {
        float[] a = p.at; if (!plain) { out.vertex(a[k], a[k + 1], a[k + 2], p.show[0], p.show[1], p.show[2], p.show[3], a[k + 3] + p.kind * 64, a[k + 4], overlay, light, 0, 1, 0); return; } // which shape goes with the place in it: a shader pack works the normals out again
        float s = p.show[0] * (p.kind == CUT ? .7F * (1 - p.form[0]) : .35F); boolean own = p.kind == COLUMN || p.form[1] > .5F; out.vertex(a[k], a[k + 1], a[k + 2]).color((own ? 1 : .85F) * s, (own ? 1 : .94F) * s, (own ? .62F : 1) * s, s).endVertex();
    }
    private static void send(boolean plain, boolean light) {
        var with = plain ? GameRenderer.getPositionColorShader() : program; if (with == null) return; RenderSystem.enableDepthTest(); RenderSystem.depthFunc(515); RenderSystem.disableCull(); RenderSystem.depthMask(false);
        if (!plain) { RenderSystem.setShaderTexture(0, STREAKS); net.minecraft.client.Minecraft.getInstance().getTextureManager().getTexture(STREAKS).setFilter(true, false); with.safeGetUniform("Time").set((float) (time % 24000)); with.safeGetUniform("Light").set(light ? 1F : 0F); with.safeGetUniform("Calm").set(VisualComfort.flash() > 0 ? 0F : 1F); with.apply(); } // its file names a blend, and the game sets it over ours the first time: so ours comes after
        RenderSystem.enableBlend(); if (light) RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA); else RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(() -> with); faces.bind(); faces.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), with); VertexBuffer.unbind(); RenderSystem.depthMask(true); RenderSystem.enableCull(); RenderSystem.disableBlend(); RenderSystem.defaultBlendFunc();
    }
}
