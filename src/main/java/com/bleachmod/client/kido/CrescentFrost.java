package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.light.OwnLight;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.*;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.bleachmod.common.visual.IceDragonPath.*;

/**
 * Frost on the border of the picture while he releases the Shikai, only for himself and through his own eyes: it closes inward, and breaks with the rings. It lies under everything else on the screen, and the middle, the bars and the techniques stay free.
 * With reduced motion it only fades in and out where it is; with fast graphics it is not there; when the release is broken off it is gone at once.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CrescentFrost {
    private static final ResourceLocation NOISE = Reference.id("textures/kido/kido_noise.png"); private static ShaderInstance shader;
    /** Ticks in which it closes, and in which the last of it is gone after the rings burst. */ static final double FROM = 2, CLOSED = 14, GONE = 7;
    private CrescentFrost() { }

    @SubscribeEvent public static void register(RegisterShadersEvent e) { shader = null; try { e.registerShader(new ShaderInstance(e.getResourceProvider(), Reference.id("crescent_frost"), DefaultVertexFormat.POSITION), s -> shader = s); } catch (java.io.IOException | RuntimeException error) { LogUtils.getLogger().warn("Frost of the release unavailable; it is left out", error); } }
    @SubscribeEvent public static void layer(RegisterGuiOverlaysEvent e) { e.registerBelowAll("crescent_frost", (gui, graphics, partial, width, height) -> draw(partial)); }

    private static void draw(float partial) {
        var mc = Minecraft.getInstance(); if (shader == null || mc.player == null || mc.level == null || !mc.options.getCameraType().isFirstPerson() || mc.getCameraEntity() != mc.player || mc.options.graphicsMode().get() == GraphicsStatus.FAST) return;
        double t = CrescentBody.ownRelease(mc.player, partial), broken = t - com.bleachmod.common.visual.CrescentPose.COMMIT; if (t < FROM || broken > GONE) return; boolean still = VisualComfort.reducedMotion(); double closed = still ? 1 : 1 - Math.pow(1 - clamp((t - FROM) / (CLOSED - FROM)), 1.7), power = still ? smooth((t - FROM) / 8) * (1 - smooth(broken / 5)) : 1; if (power < .01) return;
        var main = mc.getMainRenderTarget(); float least = Math.max(1, Math.min(main.width, main.height)); var eye = mc.gameRenderer.getMainCamera().getPosition();
        shader.setSampler("Noise", mc.getTextureManager().getTexture(NOISE)); shader.safeGetUniform("Shape").set(main.width / least, main.height / least); shader.safeGetUniform("Closed").set((float) closed); shader.safeGetUniform("Broken").set(still ? -1F : (float) broken); shader.safeGetUniform("Power").set((float) power); shader.safeGetUniform("Day").set((float) SealedArts.light(mc, eye.x, eye.y, eye.z)); shader.safeGetUniform("Flash").set(VisualComfort.flash());
        RenderSystem.disableDepthTest(); RenderSystem.depthMask(false); OwnLight.sheet(shader, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA); RenderSystem.defaultBlendFunc(); RenderSystem.depthMask(true); RenderSystem.enableDepthTest();
    }
}
