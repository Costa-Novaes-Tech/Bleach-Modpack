package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.common.visual.TaimatsuPath;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30;
import java.util.*;

/**
 * What the fire does to the rest of the world, in one pass over the finished picture, with or without a shader pack: the air burns to copper, slowly; it trembles over the heat; the ground that was touched is black and cracked, with embers that cool. Nothing of the world changes, and no block is written.
 */
final class FlameAir {
    private static final int MARKS = 12, HEATS = 3; private static final double FAR = 72;
    /** Burnt ground: {@code fed} is the last tick there was fire over it; its cracks go out in {@code cools} ticks and it is gone in {@code lasts}. */
    static final class Mark { final double x, y, z, clean, cools, lasts; double radius; final double born; double fed; final float seed; /** Only a sector: where its middle looks, and how far its front has gone. */ double arcX, arcZ, arc = Double.NaN; Mark(double x, double y, double z, double radius, double clean, double now, double cools, double lasts) { this.x = x; this.y = y; this.z = z; this.radius = radius; this.clean = clean; born = fed = now; this.cools = cools; this.lasts = lasts; seed = (float) TaimatsuPath.chance(x * 3.1 + z * 7.7); } double black(double now) { return (radius < 1 ? .62 : 1) * TaimatsuPath.smooth((now - born) / 7) * (1 - TaimatsuPath.smooth((now - fed - cools) / Math.max(1, lasts - cools))); } double lit(double now) { return TaimatsuPath.smooth((now - born) / 5) * Math.pow(1 - TaimatsuPath.clamp((now - fed) / cools), 1.4); } }
    private static final List<Mark> ALL = new ArrayList<>(); private record Heat(double x, double y, double z, double wide) { } private static final List<Heat> HEAT = new ArrayList<>();
    private static double sky, skyWas, near, nearWas, wantSky, wantNear, rate; private static TextureTarget copy; private static DynamicTexture none; private static boolean failed;
    private FlameAir() { }
    static void clear() { ALL.clear(); HEAT.clear(); sky = skyWas = near = nearWas = 0; }

    static Mark mark(double x, double y, double z, double radius, double clean, double now, double cools, double lasts) { var m = new Mark(x, y, z, radius, clean, now, cools, lasts); ALL.add(m); if (ALL.size() > 48) ALL.remove(0); return m; }
    static void heat(double x, double y, double z, double wide) { HEAT.add(new Heat(x, y, z, wide)); }
    /** Asks for burnt air for this tick: how much at its middle; whole up to {@code full} blocks from it and none at {@code none}. */
    static void burn(Minecraft mc, double x, double y, double z, double much, double close, double full, double none, double quick) { double d = mc.gameRenderer.getMainCamera().getPosition().distanceTo(new Vec3(x, y, z)), k = 1 - TaimatsuPath.smooth((d - full) / (none - full)); if (much * k > wantSky) { wantSky = much * k; rate = Math.max(rate, quick); } wantNear = Math.max(wantNear, close * k); }

    static void turn(FlameArts.Turning t, double age, double now) {
        if (age < 0) return; double[] at = t.was[Math.floorMod(t.ticks - 1, t.was.length)]; if (age > t.end + 14) return; var mc = Minecraft.getInstance(); double k = age > t.end ? 1 - (age - t.end) / 14 : 1; burn(mc, at[0], at[1] + 3, at[2], .86 * k, .46 * k, 20, 80, 1 / 9.0); HEAT.add(new Heat(at[0], at[1], at[2], 9.5));
        if (age > t.end) return; if (age >= 2 && (t.mark == null || Math.hypot(at[0] - t.marked[0], at[2] - t.marked[2]) > 3 || Math.abs(at[1] - t.marked[1]) > 1)) { t.mark = mark(at[0], at[1], at[2], 9.6, 2.5, now, 150, 260); t.marked = at.clone(); } if (t.mark != null) t.mark.fed = now;
    }
    static void tick(Minecraft mc, double now) {
        ALL.removeIf(m -> now - m.fed > m.lasts); double comfort = .35 + .65 * Math.min(1, VisualComfort.flash() * 2.2); skyWas = sky; nearWas = near; double up = rate > 0 ? rate : 1 / 12.0; sky += Math.max(-1 / 34.0, Math.min(up, wantSky * comfort - sky)); near += Math.max(-1 / 50.0, Math.min(up * .6, wantNear * comfort - near)); wantSky = wantNear = rate = 0; // never at once: it is weather, not a flash
        heats.clear(); heats.addAll(HEAT); HEAT.clear();
    }
    private static final List<Heat> heats = new ArrayList<>();

    /** After what is drawn late, and before the light of our own is added to the picture. */
    static void render(RenderLevelStageEvent e) {
        if (failed) return; var mc = Minecraft.getInstance(); if (mc.level == null || mc.level != FlameArts.world) return; float partial = e.getPartialTick(); double now = ImpactClock.now(partial); var cam = e.getCamera().getPosition();
        if (FlameArts.drawn > 0 && FlameMaterial.halo != null && OwnLight.own() > 0) OwnLight.afterGlow(FlameAir::halo);
        double a = skyWas + (sky - skyWas) * partial, b = nearWas + (near - nearWas) * partial; var marks = ALL.stream().filter(m -> m.radius / 9 * 60 + 12 > cam.distanceTo(new Vec3(m.x, m.y, m.z)) && m.black(now) > .01).sorted(Comparator.comparingDouble(m -> cam.distanceTo(new Vec3(m.x, m.y, m.z)) - m.radius)).limit(MARKS).toList(); var hot = heats.stream().filter(h -> cam.distanceTo(new Vec3(h.x, h.y, h.z)) < Math.min(FAR, 8 + h.wide * 8)).sorted(Comparator.comparingDouble(h -> cam.distanceTo(new Vec3(h.x, h.y, h.z)) - h.wide)).limit(HEATS).toList();
        if (FlameMaterial.air == null || FlameMaterial.plain() || a < .005 && b < .005 && marks.isEmpty() && hot.isEmpty() && (FlameArts.drawn < 1 || FlameShapes.none())) return; long began = OwnLight.time(); boolean simple = a < .005 && b < .005 && hot.isEmpty(); var main = mc.getMainRenderTarget(); if (!main.useDepth) return;
        boolean blend = GL30.glIsEnabled(GL30.GL_BLEND), deep = GL30.glIsEnabled(GL30.GL_DEPTH_TEST), cull = GL30.glIsEnabled(GL30.GL_CULL_FACE), writes = GL30.glGetBoolean(GL30.GL_DEPTH_WRITEMASK);
        try {
            if (copy == null || copy.width != main.width || copy.height != main.height) { if (copy != null) copy.destroyBuffers(); copy = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX); copy.setFilterMode(GL30.GL_LINEAR); } if (none == null) { none = new DynamicTexture(1, 1, true); none.upload(); }
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId); GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId); RenderSystem.colorMask(true, true, true, true); GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, simple ? GL30.GL_DEPTH_BUFFER_BIT : GL30.GL_COLOR_BUFFER_BIT | GL30.GL_DEPTH_BUFFER_BIT, GL30.GL_NEAREST); main.bindWrite(true); // the depth too: what is read must not be what is bound
            RenderSystem.disableDepthTest(); RenderSystem.depthMask(false); RenderSystem.disableCull(); RenderSystem.colorMask(true, true, true, false); var with = FlameMaterial.air; int own = OwnLight.own();
            with.setSampler("Scene", copy.getColorTextureId()); with.setSampler("Depth", copy.getDepthTextureId()); with.setSampler("Own", own > 0 ? own : none.getId()); with.setSampler("Veins", FlameMaterial.veins()); var back = new Matrix4f(e.getProjectionMatrix()).mul(OwnLight.view(e)).invert(); with.safeGetUniform("Back").set(back); if (FlameArts.drawn > 0 && own > 0 && !FlameShapes.none()) { int depth = copy.getDepthTextureId(); float tan = e.getProjectionMatrix().m11() / 2; OwnLight.afterGlow(() -> FlameShapes.render(depth, back, tan, now)); }
            with.safeGetUniform("Cam").set((float) wrap(cam.x), (float) cam.y, (float) wrap(cam.z)); with.safeGetUniform("Time").set((float) (now % 24000)); with.safeGetUniform("Burnt").set((float) a, (float) b); with.safeGetUniform("Shimmer").set(VisualComfort.reducedMotion() ? 0F : 1F); with.safeGetUniform("Scorches").set(marks.size()); with.safeGetUniform("Night").set((float) (1 - SealedArts.light(mc, cam.x, cam.y + 1, cam.z)));
            for (int i = 0; i < HEATS; i++) { if (i < hot.size()) { var h = hot.get(i); with.safeGetUniform("Heat" + i).set((float) (h.x - cam.x), (float) (h.y - cam.y), (float) (h.z - cam.z), (float) h.wide); } else with.safeGetUniform("Heat" + i).set(0F, 0F, 0F, 0F); }
            for (int i = 0; i < marks.size(); i++) { var m = marks.get(i); with.safeGetUniform("Mark" + i).set((float) (m.x - cam.x), (float) (m.y - cam.y), (float) (m.z - cam.z), (float) m.radius); with.safeGetUniform("Glow" + i).set((float) m.clean, (float) m.black(now), (float) m.lit(now), m.seed); }
            int arcs = 0; for (int i = 0; i < marks.size() && arcs < 2; i++) { var m = marks.get(i); if (!Double.isNaN(m.arc)) with.safeGetUniform("Arc" + arcs++).set((float) m.arcX, (float) m.arcZ, (float) m.arc, (float) (i + 1)); } for (; arcs < 2; arcs++) with.safeGetUniform("Arc" + arcs).set(0F, 0F, 0F, 0F);
            with.safeGetUniform("Simple").set(simple ? 1 : 0); OwnLight.sheet(with, simple ? GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA : null);
        } catch (RuntimeException error) { failed = true; LogUtils.getLogger().warn("The air of the fire is unavailable", error); } finally { RenderSystem.colorMask(true, true, true, true); RenderSystem.defaultBlendFunc(); if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend(); if (cull) RenderSystem.enableCull(); else RenderSystem.disableCull(); RenderSystem.depthMask(writes); if (deep) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest(); main.bindWrite(true); }
        FlameArts.airNs = OwnLight.time() - began;
    }
    /** Inside one repetition of both pictures that are laid on the ground, so that no cell is lost far from the middle of the world. */ private static double wrap(double v) { return v - Math.floor(v / 64) * 64; }
    private static void halo() { var with = FlameMaterial.halo; with.setSampler("Wide1", OwnLight.wide(1)); with.setSampler("Wide2", OwnLight.wide(2)); with.setSampler("Wide3", OwnLight.wide(3)); with.setSampler("Own", OwnLight.own()); with.safeGetUniform("Power").set(.85F); OwnLight.sheet(with, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA); }
}
