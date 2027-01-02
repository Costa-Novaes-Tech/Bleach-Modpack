package com.bleachmod.client.order;

import com.bleachmod.Reference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Red diamond with the distance above the tracked order's area. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class OrderMarkerRenderer {
    private static final double HEIGHT = 4;
    /** Far markers are pulled in to this range, so they stay inside the render distance. */
    private static final double DRAW_RANGE = 48;

    private OrderMarkerRenderer() {}

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var mc = Minecraft.getInstance();
        var order = OrderClientEvents.trackedOrder();
        if (order == null || mc.player == null || mc.level == null || mc.options.hideGui
                || !order.dimension.equals(mc.level.dimension().location())) return;
        Vec3 camera = event.getCamera().getPosition();
        Vec3 offset = Vec3.atBottomCenterOf(order.center).add(0, HEIGHT, 0).subtract(camera);
        double distance = offset.length();
        double flat = Math.hypot(order.center.getX() + .5 - mc.player.getX(), order.center.getZ() + .5 - mc.player.getZ());
        int alpha = (int) (255 * Mth.clamp((flat - 4) / 6, 0, 1));
        if (alpha < 8 || distance < 1) return;
        Vec3 drawn = distance > DRAW_RANGE ? offset.scale(DRAW_RANGE / distance) : offset;
        float scale = (float) (0.025 * Math.max(1, Math.min(distance, DRAW_RANGE) / 10));

        var pose = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(drawn.x, drawn.y, drawn.z);
        pose.mulPose(event.getCamera().rotation());
        pose.scale(-scale, -scale, scale);
        text(mc, "◆", -18, 2F, alpha, pose, buffers);
        // Distance to the area, rounded: the signal never pins the Hollow itself.
        text(mc, Math.round(flat / 10) * 10 + " m", 4, 1F, alpha, pose, buffers);
        pose.popPose();
        buffers.endBatch();
    }

    private static void text(Minecraft mc, String text, int y, float size, int alpha,
                             com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(0, y, 0);
        pose.scale(size, size, 1);
        mc.font.drawInBatch(text, -mc.font.width(text) / 2F, 0, alpha << 24 | 0xE8584C, false, pose.last().pose(),
                buffers, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
        pose.popPose();
    }
}
