package com.bleachmod.client.light;

import com.bleachmod.Reference;
import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import org.joml.*;
import org.lwjgl.opengl.GL30;
import java.lang.Math;
import java.util.*;

/**
 * The light of our own techniques, with or without a shader pack: what shines leaks out of its border, and paints what is around it.
 * Any technique may use both, on every frame it is on screen: {@link #shine} draws again what shines, apart, and {@link #lamp} sets a light at a place. At the end of the level what shines is blurred in four widths and added, weaker over what is already clear; and each lamp lights ground, walls and bodies by their distance, read from the depth of the picture. It makes no shadows.
 * Each half fails alone: without it the technique is whole, only its light stays inside.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class OwnLight {
    private static final boolean GLOW = !"false".equals(System.getProperty("bleachmod.ownGlow")), FALL = !"false".equals(System.getProperty("bleachmod.ownLight"));
    public static final int LAMPS = 12; private static final int ASKED = 64, WIDTHS = 4;
    /** Of all that were asked for, those that light more of what is near the eyes. */
    private static void choose() { if (lamps.size() <= LAMPS) return; lamps.sort(Comparator.comparingDouble((float[] l) -> -Math.max(l[4], Math.max(l[5], l[6])) * l[3] / (4 + Math.sqrt(l[0] * l[0] + l[1] * l[1] + l[2] * l[2])))); lamps.subList(LAMPS, lamps.size()).clear(); }
    /** For who adds something of its own over the glow: called once, at the end of the level, while the blurred light is still there. */
    private static final List<Runnable> AFTER = new ArrayList<>(); public static void afterGlow(Runnable what) { AFTER.add(what); }
    /** The light of what shines, blurred: each width is half the size of the one before. And what shines itself, whole. */
    public static int wide(int i) { return small[i].getColorTextureId(); } public static int own() { return mask == null || !shining ? 0 : mask.getColorTextureId(); }
    private static ShaderInstance spread, glow, fall, /** Both in one pass, for when there are both: one copy of the picture instead of two. Without it they go one after the other. */ both; private static boolean glowFailed, fallFailed, bothFailed;
    private static TextureTarget mask, copy; private static final TextureTarget[] small = new TextureTarget[WIDTHS], other = new TextureTarget[WIDTHS]; private static VertexBuffer sheet;
    private static boolean shining; private static final List<float[]> lamps = new ArrayList<>();
    /** What the last frame took, in nanoseconds of this thread, for the QA capture. Where both halves go in one pass all of it is in the first. */ public static long glowNs, fallNs;
    /** In the measuring run the card is waited for on both sides, so that the time is the whole of it; elsewhere it costs nothing. Every wait adds its own time to the frame: with fluxoQaWhole only the whole frame is waited for. */
    private static final boolean TIMED = Boolean.getBoolean("bleachmod.fluxoQaBench") && !Boolean.getBoolean("bleachmod.fluxoQaWhole");
    public static long time() { if (TIMED) GL30.glFinish(); return System.nanoTime(); }
    public static long shineNs;
    private OwnLight() { }

    public static boolean glows() { return GLOW && !glowFailed && spread != null && glow != null; }
    public static boolean lights() { return FALL && !fallFailed && fall != null; }

    /** Draws once more, only for its light: {@code draw} sends the same faces from the same place as it has just done, on any stage of the level. What stands before them still hides them. */
    public static void shine(Runnable draw) { bright = true; open(draw); }
    /** What {@link #shine} does, in the same drawing that puts it in the picture: {@code draw} uses programs that write the picture in their first colour and what shines in their second. False, with nothing drawn, when it cannot be done: then it is for who asks to draw it and to call {@link #shine}. */
    public static boolean shineToo(Runnable draw) {
        if (pairFailed || !glows() && !lights()) return false; var main = Minecraft.getInstance().getMainRenderTarget(); if (!main.useDepth) return false; lampsAlone(); if (!shining) return false; bright = true;
        try { boolean first = pair == 0; if (first) pair = GlStateManager.glGenFramebuffers(); GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, pair); GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL30.GL_TEXTURE_2D, main.getColorTextureId(), 0); GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT1, GL30.GL_TEXTURE_2D, mask.getColorTextureId(), 0); GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_TEXTURE_2D, main.getDepthTextureId(), 0);
            if (first) { GL30.glDrawBuffers(new int[]{GL30.GL_COLOR_ATTACHMENT0, GL30.GL_COLOR_ATTACHMENT1}); if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) { pairFailed = true; return false; } } GlStateManager._viewport(0, 0, main.width, main.height); draw.run(); return true;
        } catch (RuntimeException error) { pairFailed = true; LogUtils.getLogger().warn("Drawing and light in one unavailable; in two instead", error); return false; } finally { main.bindWrite(true); }
    }
    /** The picture and what shines, drawn on at the same time. */ private static int pair; private static boolean pairFailed;
    /** Lamps alone, without anything that shines on screen: there is no glow to work out. */
    public static void lampsAlone() { open(() -> { }); }
    private static boolean bright;
    private static void open(Runnable draw) {
        if (!glows() && !lights()) return; var main = Minecraft.getInstance().getMainRenderTarget(); if (!main.useDepth) return; long began = time();
        try { fit(main); GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, mask.frameBufferId); GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_TEXTURE_2D, main.getDepthTextureId(), 0); GlStateManager._viewport(0, 0, main.width, main.height);
            if (!shining) { if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("The depth of the picture cannot be shared"); RenderSystem.colorMask(true, true, true, true); RenderSystem.clearColor(0, 0, 0, 0); RenderSystem.clear(GL30.GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX); shining = true; }
            draw.run();
        } catch (RuntimeException error) { glowFailed = fallFailed = true; LogUtils.getLogger().warn("Own light unavailable; the techniques stay without it", error); } finally { main.bindWrite(true); shineNs = time() - began; }
    }
    /** A light at a place of the world, for this frame: its colour, how far it reaches in blocks and how strong it is right by it. */
    public static void lamp(double x, double y, double z, float red, float green, float blue, double reach, double power) {
        if (!lights() || lamps.size() >= ASKED || power < .01) return; var cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(); lamps.add(new float[]{(float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z), (float) reach, (float) (red * power), (float) (green * power), (float) (blue * power)});
    }

    /** How the camera of this frame turns the world, as the level itself was drawn: with the lean that some scenes give it, which the camera does not keep. */
    private static final Matrix4f seen = new Matrix4f(); private static boolean looked;
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void look(RenderLevelStageEvent e) { if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) { seen.set(e.getPoseStack().last().pose()); looked = true; } }
    /** For who draws at the end of the level, a stage that hands over the stack of the projection and not this one. */
    public static Matrix4f view(RenderLevelStageEvent e) { var cam = e.getCamera(); return looked ? new Matrix4f(seen) : new Matrix4f().rotateX((float) Math.toRadians(cam.getXRot())).rotateY((float) Math.toRadians(cam.getYRot() + 180)); }

    // ---- the end of the level ----
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return; glowNs = fallNs = 0; if (!shining && lamps.isEmpty()) { looked = false; AFTER.clear(); return; } var main = Minecraft.getInstance().getMainRenderTarget();
        boolean blend = GL30.glIsEnabled(GL30.GL_BLEND), deep = GL30.glIsEnabled(GL30.GL_DEPTH_TEST), cull = GL30.glIsEnabled(GL30.GL_CULL_FACE), writes = GL30.glGetBoolean(GL30.GL_DEPTH_WRITEMASK); // what comes after, the hand and the screen, counts on finding all as it was
        RenderSystem.disableDepthTest(); RenderSystem.depthMask(false); RenderSystem.disableCull(); RenderSystem.colorMask(true, true, true, false);
        try {
            draw(main, e);
        } finally { shining = looked = bright = false; lamps.clear(); AFTER.clear(); RenderSystem.colorMask(true, true, true, true); RenderSystem.defaultBlendFunc(); if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend(); if (cull) RenderSystem.enableCull(); else RenderSystem.disableCull(); RenderSystem.depthMask(writes); if (deep) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest(); main.bindWrite(true); }
    }
    private static void draw(RenderTarget main, RenderLevelStageEvent e) {
        boolean falls = shining && !lamps.isEmpty() && lights(), shines = shining && bright && glows();
        boolean done = false; if (falls && shines && both != null && !bothFailed) { long t = time(); try { widths(); copy(main); lamps(both, main, e); wide(both); picture(main); sheet(both, true); done = true; } catch (RuntimeException error) { bothFailed = true; LogUtils.getLogger().warn("Own light in one pass unavailable; in two instead", error); } glowNs = time() - t; }
        if (falls && !done) { long t = time(); try { copy(main); lamps(fall, main, e); picture(main); sheet(fall, true); } catch (RuntimeException error) { fallFailed = true; LogUtils.getLogger().warn("Light on the surroundings unavailable", error); } fallNs = time() - t; }
        if (shines && !done) { long t = time(); try { widths(); copy(main); wide(glow); picture(main); sheet(glow, true); } catch (RuntimeException error) { glowFailed = true; LogUtils.getLogger().warn("Own glow unavailable", error); } glowNs = time() - t; }
        if (shines && !glowFailed) { long t = time(); main.bindWrite(true); AFTER.forEach(Runnable::run); glowNs += time() - t; }
    }
    /** The picture alone, without its depth: the passes at the end read that depth, and a card may give back old pieces of what is still held by the target it draws on (dark squares on the lit ground, on a Mac). */
    private static void picture(RenderTarget main) { if (picture == 0) picture = GlStateManager.glGenFramebuffers(); GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, picture); GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL30.GL_TEXTURE_2D, main.getColorTextureId(), 0); GlStateManager._viewport(0, 0, main.width, main.height); } private static int picture;
    private static void lamps(ShaderInstance with, RenderTarget main, RenderLevelStageEvent e) {
        choose(); var back = new Matrix4f(e.getProjectionMatrix()).mul(view(e)).invert(); with.setSampler("Scene", copy.getColorTextureId()); with.setSampler("Depth", main.getDepthTextureId()); with.setSampler("Own", mask.getColorTextureId()); with.safeGetUniform("Back").set(back); with.safeGetUniform("Many").set(lamps.size());
        for (int k = 0; k < lamps.size(); k++) { var l = lamps.get(k); with.safeGetUniform("Lamp" + k).set(l[0], l[1], l[2], Math.max(.01F, l[3])); with.safeGetUniform("Tint" + k).set(l[4], l[5], l[6], 0F); }
    }
    private static void widths() {
        RenderTarget from = mask; for (int i = 0; i < WIDTHS; i++) { pass(from, small[i], i == 0 ? 2 : 1, 0, 0); from = small[i]; } // each one is half of the one before, all made before any is blurred
        for (int i = 0; i < WIDTHS; i++) { pass(small[i], other[i], 0, 1, 0); pass(other[i], small[i], 0, 0, 1); }
    }
    private static void wide(ShaderInstance with) { with.setSampler("Scene", copy.getColorTextureId()); for (int i = 0; i < WIDTHS; i++) with.setSampler("Wide" + i, small[i].getColorTextureId()); }
    private static void pass(RenderTarget from, RenderTarget to, int kind, float x, float y) { RenderSystem.colorMask(true, true, true, true); to.bindWrite(true); spread.setSampler("From", from.getColorTextureId()); spread.safeGetUniform("Step").set(x / from.width, y / from.height); spread.safeGetUniform("Size").set(1F / from.width, 1F / from.height); spread.safeGetUniform("Kind").set(kind); sheet(spread, false); RenderSystem.colorMask(true, true, true, false); }
    /**
     * The whole picture through one program, added to what is there or in its place. The game remembers the last blend a program's file named, whoever's it was, and sets the one of the next program over what was chosen by hand if it is another:
     * so ours is chosen after the program is in use, and our files name the plain one of the game, which is what the vignette after us counts on.
     */
    private static void sheet(ShaderInstance with, boolean add) { sheet(with, add ? GlStateManager.DestFactor.ONE : null); }
    /** {@code over}: what is left of the picture under it; null puts it in its place. */
    public static void sheet(ShaderInstance with, GlStateManager.DestFactor over) {
        if (sheet == null) { var b = new BufferBuilder(256); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION); b.vertex(-1, -1, 0).endVertex(); b.vertex(1, -1, 0).endVertex(); b.vertex(1, 1, 0).endVertex(); b.vertex(-1, 1, 0).endVertex(); sheet = new VertexBuffer(VertexBuffer.Usage.STATIC); sheet.bind(); sheet.upload(b.end()); }
        sheet.bind(); with.apply(); RenderSystem.blendEquation(GL30.GL_FUNC_ADD); if (over != null) { RenderSystem.enableBlend(); RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, over); } else RenderSystem.disableBlend(); sheet.draw(); with.clear(); VertexBuffer.unbind();
    }
    private static void copy(RenderTarget main) { GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId); GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId); RenderSystem.colorMask(true, true, true, true); GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GL30.GL_COLOR_BUFFER_BIT, GL30.GL_NEAREST); GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, main.frameBufferId); RenderSystem.colorMask(true, true, true, false); }
    private static void fit(RenderTarget main) {
        if (mask != null && mask.width == main.width && mask.height == main.height) return; free(); int w = main.width, h = main.height; mask = target(w, h, false); copy = target(w, h, false); for (int i = 0; i < WIDTHS; i++) { w = Math.max(1, w / 2); h = Math.max(1, h / 2); small[i] = target(w, h, true); other[i] = target(w, h, true); }
    }
    private static TextureTarget target(int w, int h, boolean soft) { var t = new TextureTarget(w, h, false, Minecraft.ON_OSX); t.setFilterMode(soft ? GL30.GL_LINEAR : GL30.GL_NEAREST); return t; }
    private static void free() { for (var t : new TextureTarget[]{mask, copy}) if (t != null) t.destroyBuffers(); for (var all : List.of(small, other)) for (int i = 0; i < WIDTHS; i++) if (all[i] != null) { all[i].destroyBuffers(); all[i] = null; } mask = copy = null; shining = false; }

    @Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class Programs {
        @SubscribeEvent public static void register(RegisterShadersEvent e) { spread = glow = fall = both = null; glowFailed = fallFailed = bothFailed = pairFailed = false; one(e, "own_spread", s -> spread = s); one(e, "own_glow", s -> glow = s); one(e, "own_fall", s -> fall = s); one(e, "own_both", s -> both = s); }
        private static void one(RegisterShadersEvent e, String name, java.util.function.Consumer<ShaderInstance> to) { try { e.registerShader(new ShaderInstance(e.getResourceProvider(), Reference.id(name), DefaultVertexFormat.POSITION), to); } catch (java.io.IOException | RuntimeException error) { LogUtils.getLogger().warn("Own light: {} unavailable", name, error); } }
    }
}
