package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.light.OwnLight;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30;

/**
 * What the fire of Ryujin Jakka is made of. Open sheets with few corners; the drawing, and the tongues of the border, are worked out for each dot of the screen by {@code flame_body}.
 * A sheet is a grid: along the fire and across it. It has to stand without glow and without light; both are added by {@link OwnLight}. Without the program the same grid goes out in colours of its own, soft and never in squares.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
final class FlameMaterial {
    static final int BAND = 0, SHELL = 1, LEAF = 2, LIGHT = 3, ALIVE = 4, CURTAIN = 5, WALL = 6, WAVE = 7, LANCE = 8;
    static final ResourceLocation VEINS = Reference.id("textures/kido/flame.png");
    private static ShaderInstance body; static ShaderInstance air, halo, shape;
    private FlameMaterial() { }

    @SubscribeEvent public static void register(RegisterShadersEvent e) {
        body = air = halo = shape = null; one(e, "flame_body", DefaultVertexFormat.NEW_ENTITY, s -> body = s); one(e, "flame_air", DefaultVertexFormat.POSITION, s -> air = s); one(e, "flame_halo", DefaultVertexFormat.POSITION, s -> halo = s); one(e, "flame_shape", DefaultVertexFormat.POSITION, s -> shape = s);
    }
    private static void one(RegisterShadersEvent e, String name, VertexFormat format, java.util.function.Consumer<ShaderInstance> to) { try { e.registerShader(new ShaderInstance(e.getResourceProvider(), Reference.id(name), format), to); } catch (java.io.IOException | RuntimeException error) { LogUtils.getLogger().warn("Flame: {} unavailable", name, error); } }
    static boolean plain() { return KidoMaterial.PLAIN || body == null; }

    /** The picture of the veins, with smaller copies of itself: from far its strokes would be thinner than a dot of the screen. */
    private static final class Veins extends SimpleTexture {
        Veins() { super(VEINS); }
        @Override public void load(ResourceManager from) throws java.io.IOException {
            super.load(from); Runnable small = () -> { bind(); GL30.glTexParameteri(GL30.GL_TEXTURE_2D, GL30.GL_TEXTURE_MAX_LEVEL, 5); GL30.glGenerateMipmap(GL30.GL_TEXTURE_2D); GL30.glTexParameteri(GL30.GL_TEXTURE_2D, GL30.GL_TEXTURE_MIN_FILTER, GL30.GL_LINEAR_MIPMAP_LINEAR); GL30.glTexParameteri(GL30.GL_TEXTURE_2D, GL30.GL_TEXTURE_MAG_FILTER, GL30.GL_LINEAR); GL30.glTexParameteri(GL30.GL_TEXTURE_2D, GL30.GL_TEXTURE_WRAP_S, GL30.GL_REPEAT); GL30.glTexParameteri(GL30.GL_TEXTURE_2D, GL30.GL_TEXTURE_WRAP_T, GL30.GL_REPEAT); };
            if (RenderSystem.isOnRenderThreadOrInit()) small.run(); else RenderSystem.recordRenderCall(small::run);
        }
    }
    static int veins() { var all = Minecraft.getInstance().getTextureManager(); if (!(all.getTexture(VEINS, null) instanceof Veins)) all.register(VEINS, new Veins()); return all.getTexture(VEINS).getId(); }

    // ---- one frame ----
    private static BufferBuilder out, soft; private static VertexBuffer faces, veil; private static boolean plain; private static double cx, cy, cz; static int quads; private static double time;
    static void begin(double camX, double camY, double camZ, double ticks) {
        if (out == null) { out = new BufferBuilder(1 << 20); soft = new BufferBuilder(1 << 16); } cx = camX; cy = camY; cz = camZ; time = ticks; quads = 0; plain = plain();
        out.begin(VertexFormat.Mode.QUADS, plain ? DefaultVertexFormat.POSITION_COLOR : DefaultVertexFormat.NEW_ENTITY); soft.begin(VertexFormat.Mode.QUADS, plain ? DefaultVertexFormat.POSITION_COLOR : DefaultVertexFormat.NEW_ENTITY);
    }
    /** {@code light}: also the light that leaks from it, when the place for it is open. */
    static void end(boolean light) {
        if (faces == null) { faces = new VertexBuffer(VertexBuffer.Usage.DYNAMIC); veil = new VertexBuffer(VertexBuffer.Usage.DYNAMIC); } var a = out.endOrDiscardIfEmpty(); var b = soft.endOrDiscardIfEmpty(); if (a != null) { faces.bind(); faces.upload(a); } if (b != null) { veil.bind(); veil.upload(b); } VertexBuffer.unbind(); if (a == null && b == null) return;
        if (b != null) send(veil, false, true); if (a != null) send(faces, false, false); if (light && a != null) OwnLight.shine(() -> send(faces, true, false));
    }
    private static void send(VertexBuffer what, boolean light, boolean added) {
        var with = plain ? GameRenderer.getPositionColorShader() : body; if (with == null) return; RenderSystem.enableDepthTest(); RenderSystem.depthFunc(515); RenderSystem.disableCull(); RenderSystem.depthMask(!light && !added);
        if (!plain) { int veins = veins(); RenderSystem.setShaderTexture(0, veins); with.safeGetUniform("Time").set((float) (time % 24000)); with.safeGetUniform("Light").set(light ? 1F : 0F); }
        if (!plain) with.apply(); // its file names a blend, and the game sets it over ours the first time: so ours comes after
        if (added || !light && !plain) { RenderSystem.enableBlend(); RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE); } else RenderSystem.disableBlend();
        RenderSystem.setShader(() -> with); what.bind(); what.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), with); VertexBuffer.unbind(); RenderSystem.depthMask(true); RenderSystem.enableCull(); RenderSystem.disableBlend(); RenderSystem.defaultBlendFunc();
    }

    // ---- one sheet: n places along, c across ----
    private static final int MOST = 4096; static final float[] X = new float[MOST], Y = new float[MOST], Z = new float[MOST]; private static final boolean[] FRONT = new boolean[MOST]; private static final float[] NX = new float[MOST], NY = new float[MOST], NZ = new float[MOST];
    /** Blocks along (already run) and across; and by row or by corner, the look: see the fields of {@link Look}. */ static final float[] U = new float[MOST], V = new float[MOST];
    private static final Look[] L = new Look[MOST]; static { for (int i = 0; i < MOST; i++) L[i] = new Look(); }
    /** lead: how much it goes ahead; full: yellow or red; hot: heat of its own; inner: how open from behind; torn: 0 whole, 1 gone; half, teeth: from its middle to its border and how far its tongues go, in blocks. */
    static final class Look { float lead, full, hot, inner, torn, half, teeth; void set(double lead, double full, double hot, double inner, double torn, double half, double teeth) { this.lead = (float) lead; this.full = (float) full; this.hot = (float) hot; this.inner = (float) inner; this.torn = (float) torn; this.half = (float) half; this.teeth = (float) teeth; } }
    static Look look(int i) { return L[i]; }
    static void at(int i, double x, double y, double z) { X[i] = (float) (x - cx); Y[i] = (float) (y - cy); Z[i] = (float) (z - cz); }
    /** {@code ax}, {@code az}: the front of the sheet looks away from this axis. Not a number: it has no inside. */
    static void sheet(int n, int c, int kind, int seed, double ax, double az) {
        float gx = (float) (ax - cx), gz = (float) (az - cz); boolean turned = !Double.isNaN(ax);
        for (int i = 0; i < n; i++) for (int j = 0; j < c; j++) {
            int a = Math.max(0, i - 1) * c + j, b = Math.min(n - 1, i + 1) * c + j, d = i * c + Math.max(0, j - 1), e = i * c + Math.min(c - 1, j + 1), k = i * c + j; float ux = X[b] - X[a], uy = Y[b] - Y[a], uz = Z[b] - Z[a], vx = X[e] - X[d], vy = Y[e] - Y[d], vz = Z[e] - Z[d], x = uy * vz - uz * vy, y = uz * vx - ux * vz, z = ux * vy - uy * vx, l = (float) Math.sqrt(x * x + y * y + z * z); l = l < 1e-9F ? 0 : 1 / l; if (turned && x * (X[k] - gx) + z * (Z[k] - gz) < 0) l = -l; NX[k] = x * l; NY[k] = y * l; NZ[k] = z * l; FRONT[k] = l >= 0;
        }
        for (int i = 0; i + 1 < n; i++) for (int j = 0; j + 1 < c; j++) { int a = i * c + j, b = a + 1, d = a + c + 1, e = a + c; if (gone(a) && gone(b) && gone(d) && gone(e) || hidden < 1e8 && Y[a] < hidden && inward(a) && inward(b) && inward(d) && inward(e)) continue; if (FRONT[a]) quad(a, e, d, b, kind, seed); else quad(a, b, d, e, kind, seed); } // its front goes counter-clockwise
    }
    /** Under this height, from the eyes, a face that looks away from them is behind the rest of its piece and is left out. */ static float hidden = 1e9F;
    private static boolean inward(int i) { return NX[i] * X[i] + NY[i] * Y[i] + NZ[i] * Z[i] > 0; }
    private static boolean gone(int i) { return L[i].torn >= .99F || L[i].half + L[i].teeth < .004F; }
    static void quad(int a, int b, int d, int e, int kind, int seed) {
        if (plain) { plain(a, b, d, e, kind, seed); return; } var to = kind == LIGHT ? soft : out; corner(to, a, kind, seed); corner(to, b, kind, seed); corner(to, d, kind, seed); corner(to, e, kind, seed); quads++;
    }
    private static void corner(BufferBuilder to, int i, int kind, int seed) {
        var l = L[i]; to.vertex(X[i], Y[i], Z[i], unit(l.lead / 1.5F), unit(l.full), unit(l.hot), unit(l.inner / 2), U[i], V[i], (int) (Math.max(0, Math.min(2, l.torn)) * 1024) | (kind * 256 + (seed & 255)) << 16, Math.min(32000, (int) (l.half * 1024)) | Math.min(32000, (int) (l.teeth * 1024)) << 16, NX[i], NY[i], NZ[i]);
    }
    private static float unit(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    // ---- without the program ----
    private static final int[] TONES = {0xA81C07, 0xE4500C, 0xFB8A12, 0xFFD637, 0xFFFBC4}; private static final double[] CUTS = {0, .25, .45, .68, .95};
    private static final int[] FOUR = new int[4]; private static final int[] COLOUR = new int[4];
    /** Each corner has its own colour and the card mixes them: broad strokes that run, no squares. From behind, only strips of it stay. */
    private static void plain(int a, int b, int d, int e, int kind, int seed) {
        FOUR[0] = a; FOUR[1] = b; FOUR[2] = d; FOUR[3] = e; if (kind == LIGHT) { for (int k = 0; k < 4; k++) { var l = L[FOUR[k]]; double p = Math.max(0, 1 - Math.abs(V[FOUR[k]])) * l.hot; int i = FOUR[k]; soft.vertex(X[i], Y[i], Z[i]).color((float) p, (float) (p * .62), (float) (p * .30), (float) (p * .7)).endVertex(); } quads++; return; }
        double stay = 1; boolean behind = NX[a] * X[a] + NY[a] * Y[a] + NZ[a] * Z[a] > 0; for (int k = 0; k < 4; k++) {
            int i = FOUR[k]; var l = L[i]; if (kind == LEAF) { COLOUR[k] = l.hot > .66 ? TONES[4] : l.hot > .4 ? TONES[3] : TONES[1]; continue; } double reach = Math.max(.02, l.half + l.teeth * .5), side = kind == BAND || kind == ALIVE || kind == CURTAIN || kind == LANCE ? Math.abs(V[i]) / reach : 0, u = U[i] + seed * 3.7, run = .5 + .5 * Math.sin(u * 1.15 + V[i] * 2.1 + 1.3 * Math.sin(u * .41 + seed)), heat = .40 + .42 * l.full + .55 * l.lead * (.5 + .5 * run) + (run - .5) * .55 - side * side * .55;
            double torn = behind ? Math.max(l.torn, l.inner) : l.torn; if (behind && l.inner > 1.5) stay = -1; stay = Math.min(stay, 1.02 - torn - (1 - (kind == BAND || kind == CURTAIN ? Math.pow(Math.abs(V[i]) / reach, 2) : run)) * torn * .9 - .25 * torn * run); COLOUR[k] = tone(heat);
        }
        if (stay < 0) return; for (int k = 0; k < 4; k++) { int i = FOUR[k], c = COLOUR[k]; out.vertex(X[i], Y[i], Z[i]).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex(); } quads++;
    }
    private static int tone(double heat) { heat = Math.max(0, Math.min(.95, heat)); int k = 0; while (k < 3 && heat >= CUTS[k + 1]) k++; double f = (heat - CUTS[k]) / (CUTS[k + 1] - CUTS[k]); int a = TONES[k], b = TONES[k + 1], c = 0; for (int s = 0; s <= 16; s += 8) c |= (int) ((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s; return c; }
}
