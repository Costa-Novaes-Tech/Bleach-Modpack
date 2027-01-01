package com.bleachmod.client.kido;

import com.bleachmod.client.light.OwnLight;
import com.bleachmod.client.model.RyujinSolarShader;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;

/**
 * When what shines by itself is drawn: among the other things of the world; with a shader pack on, after it, because the pack would leave one colour for each corner and take the second drawing, the one of the light, for the first.
 */
final class KidoStage {
    interface Drawing { /** {@code pose}: of the world. {@code late}: after the shader pack. */ void draw(PoseStack pose, boolean late); }
    private KidoStage() { }
    /** Whether this stage of the frame is the one for it. */
    static boolean ours(RenderLevelStageEvent e) { return e.getStage() == (RyujinSolarShader.compositeAfterLevel() ? RenderLevelStageEvent.Stage.AFTER_LEVEL : RenderLevelStageEvent.Stage.AFTER_ENTITIES); }
    static void draw(RenderLevelStageEvent e, Drawing what) {
        boolean late = e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL; var mc = Minecraft.getInstance();
        PoseStack pose = e.getPoseStack(); if (late) { pose = new PoseStack(); pose.mulPoseMatrix(OwnLight.view(e)); } // this stage hands over the stack of the projection
        float fogFrom = RenderSystem.getShaderFogStart(), fogTo = RenderSystem.getShaderFogEnd();
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND), writes = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        if (late) { mc.getMainRenderTarget().bindWrite(false); RenderSystem.backupProjectionMatrix(); RenderSystem.setProjectionMatrix(e.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN); RenderSystem.enableDepthTest(); RenderSystem.depthFunc(515); RenderSystem.depthMask(true); float far = mc.gameRenderer.getRenderDistance(); RenderSystem.setShaderFogStart(far * .8F); RenderSystem.setShaderFogEnd(far); } // the pack leaves the depth closed, and our types only close what they do not use
        try { what.draw(pose, late); } finally { if (late) { RenderSystem.restoreProjectionMatrix(); RenderSystem.setShaderFogStart(fogFrom); RenderSystem.setShaderFogEnd(fogTo); RenderSystem.depthMask(writes); } if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend(); }
    }
}
