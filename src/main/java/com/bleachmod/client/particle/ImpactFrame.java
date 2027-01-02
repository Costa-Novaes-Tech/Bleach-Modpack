package com.bleachmod.client.particle;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.*;
import com.bleachmod.client.impact.ImpactClock;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * The impact frame of a summit technique (IF-11): for a tenth of a second the world behind the fighters goes dark and loses its color, and they stay sharp. It is a gray veil between the terrain, already drawn, and the bodies, not yet drawn.
 * Never white, once per use, only on the screen of who hit and of who was hit. It asks the budget of flashes, follows that option, and is not there with less motion.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ImpactFrame {
    private static final double HOLD = 2, OUT = 1.5; private static final int VEIL = 0x15121F; private static final float DEEP = .86F;
    private static Object key; private static double start = -1e9;
    private ImpactFrame() { }
    public static void start(Object who, double now) { if (VisualComfort.reducedMotion()) return; key = who; start = now; }
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (key == null || e.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) return; double since = ImpactClock.now(e.getPartialTick()) - start; float raw = since < 0 ? 0 : (float) Math.max(0, Math.min(1, 1 - (since - HOLD) / OUT)), level = FlashBudget.level(key, raw); if (raw <= 0) { key = null; return; } if (level <= .01F) return;
        var projection = RenderSystem.getProjectionMatrix(); var sorting = RenderSystem.getVertexSorting(); RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z); var view = RenderSystem.getModelViewStack(); view.pushPose(); view.setIdentity(); RenderSystem.applyModelViewMatrix();
        RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.disableDepthTest(); RenderSystem.depthMask(false); RenderSystem.disableCull(); RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var out = Tesselator.getInstance().getBuilder(); out.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); int a = (int) (255 * DEEP * level), r = VEIL >> 16 & 255, g = VEIL >> 8 & 255, b = VEIL & 255; for (float[] q : new float[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) out.vertex(q[0], q[1], 0).color(r, g, b, a).endVertex(); BufferUploader.drawWithShader(out.end());
        RenderSystem.enableCull(); RenderSystem.depthMask(true); RenderSystem.enableDepthTest(); RenderSystem.disableBlend(); view.popPose(); RenderSystem.applyModelViewMatrix(); RenderSystem.setProjectionMatrix(projection, sorting);
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { key = null; }
}
