package com.bleachmod.client.hud;

import com.bleachmod.client.order.ClientOrderState;
import com.bleachmod.client.order.lure.LureClient;
import com.bleachmod.client.order.lure.LureSky;
import com.bleachmod.common.network.s2c.LureStateS2C;
import com.bleachmod.common.order.item.HollowLureItem;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.entity.StoryMenosEntity;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Lure HUD: crush ring at the crosshair, danger bar, edge arrows, sky warning and the Menos title. */
public final class LureHud {
    private static final int BAR_TOP = 58;
    private static int syncedTicks = -1;
    private static long syncedAt;

    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        ring(graphics, mc, partialTick, width, height);
        ClientOrderState.Lure lure = ClientOrderState.lure;
        if (!lure.active) {
            syncedTicks = -1;
            return;
        }
        arrows(graphics, mc, partialTick, width, height);
        int y = Math.max(BAR_TOP, LureClient.bossBarBottom() + 4);
        Component text = bar(mc, lure);
        int half = Math.max(70, mc.font.width(text) / 2 + 8);
        graphics.fill(width / 2 - half - 1, y - 1, width / 2 + half + 1, y + 15, 0xFFC0392B);
        graphics.fill(width / 2 - half, y, width / 2 + half, y + 14, 0xE03C0A0C);
        graphics.drawCenteredString(mc.font, text, width / 2, y + 3, 0xFFFFD9D6);
        if (lure.phase == LureStateS2C.Phase.SKY_CRACK) {
            boolean bright = mc.level.getGameTime() / 8 % 2 == 0;
            graphics.drawCenteredString(mc.font, Component.translatable("bleachmod.lure.sky_crack"), width / 2, y + 20,
                    bright ? 0xFFF0E8FF : 0xFFB9A4D6);
        } else if (lure.phase == LureStateS2C.Phase.MENOS && LureSky.menosAge() < 100) {
            graphics.pose().pushPose();
            graphics.pose().translate(width / 2F, y + 24, 0);
            graphics.pose().scale(2, 2, 1);
            graphics.drawCenteredString(mc.font, Component.translatable("bleachmod.lure.menos"), 0, 0, 0xFFFFE8E4);
            graphics.pose().popPose();
        }
    };

    private LureHud() {}

    private static Component bar(Minecraft mc, ClientOrderState.Lure lure) {
        long now = mc.level.getGameTime();
        if (lure.remainingTicks != syncedTicks) {
            syncedTicks = lure.remainingTicks;
            syncedAt = now;
        }
        int seconds = (int) Math.max(0, (syncedTicks - (now - syncedAt) + 19) / 20);
        String clock = lure.phase == LureStateS2C.Phase.MENOS ? Component.translatable("bleachmod.lure.menos").getString()
                : seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
        return Component.translatable("bleachmod.lure.danger", lure.kills, clock);
    }

    private static void ring(GuiGraphics graphics, Minecraft mc, float partialTick, int width, int height) {
        if (!mc.player.isUsingItem() || !(mc.player.getUseItem().getItem() instanceof HollowLureItem)) return;
        float progress = Mth.clamp((mc.player.getTicksUsingItem() + partialTick) / HollowLureItem.CRUSH_TICKS, 0, 1);
        int points = 48;
        for (int i = 0; i < points; i++) {
            double angle = i * Math.PI * 2 / points - Math.PI / 2;
            int x = width / 2 + (int) Math.round(Math.cos(angle) * 13), y = height / 2 + (int) Math.round(Math.sin(angle) * 13);
            graphics.fill(x - 1, y - 1, x + 1, y + 1, i < progress * points ? 0xFFE8C547 : 0x50FFFFFF);
        }
    }

    /** Red arrows around the screen for Hollows near the user that are outside the view. */
    private static void arrows(GuiGraphics graphics, Minecraft mc, float partialTick, int width, int height) {
        float yaw = mc.player.getViewYRot(partialTick);
        float radius = Math.min(width, height) * .42F;
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof HollowEntity || entity instanceof StoryMenosEntity) || !entity.isAlive()
                    || entity.distanceToSqr(mc.player) > 48 * 48) continue;
            double dx = entity.getX() - mc.player.getX(), dz = entity.getZ() - mc.player.getZ();
            float relative = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw);
            if (Math.abs(relative) < 40) continue;
            graphics.pose().pushPose();
            graphics.pose().translate(width / 2F, height / 2F, 0);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(relative));
            graphics.pose().translate(0, -radius, 0);
            for (int row = 0; row < 6; row++) graphics.fill(-row - 1, row, row + 1, row + 1, 0xD0E0453A);
            graphics.pose().popPose();
        }
    }
}
