package com.bleachmod.client.hud;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.hud.posture.CombatBarHud;
import com.bleachmod.common.data.PlayerCapability;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The hunger bar as ten rice balls; with the combat bar up they sit over the item belt. Hunger itself is vanilla. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class FoodHud {
    private static final ResourceLocation TEXTURE = Reference.id("textures/gui/hud/food.png");
    private static final int CELL = 9, COUNT = 10;
    /** What stays above the belt (air, the bar messages) starts over the rice balls. */
    private static final int BELT_ROOM = 50;
    private static boolean onBelt;

    private FoodHud() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void replace(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay() != VanillaGuiOverlay.FOOD_LEVEL.type()) return;
        onBelt = false;
        var mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.gui instanceof ForgeGui gui) || mc.options.hideGui || !gui.shouldDrawSurvivalElements()
                || mc.player.getVehicle() != null && mc.player.getVehicle().showVehicleHealth()) return;
        if (!PlayerCapability.get(mc.player).map(d -> d.isDataLoaded() && d.getStatus().hasCreatedCharacter()).orElse(false)) return;
        event.setCanceled(true);
        int width = event.getWindow().getGuiScaledWidth(), height = event.getWindow().getGuiScaledHeight();
        if (CombatBarHud.beltVisible(width)) {
            onBelt = true;
            gui.rightHeight = Math.max(gui.rightHeight, BELT_ROOM);
            return;
        }
        draw(event.getGuiGraphics(), width / 2F + 10, height - gui.rightHeight, 81);
        gui.rightHeight += 10;
    }

    /** The combat bar draws over the vanilla overlays, so it asks for the rice balls after its own background. */
    public static void belt(GuiGraphics g, float left, float right, float bottom) {
        if (onBelt) draw(g, left, bottom - CELL * scale(right - left), right - left);
        onBelt = false;
    }

    /** Whole size while neighbours only share their outline. */
    static float scale(float span) {
        return Math.min(1F, span / (CELL + (COUNT - 1) * 7.4F));
    }

    private static void draw(GuiGraphics g, float x, float y, float span) {
        var player = Minecraft.getInstance().player;
        var food = player.getFoodData();
        int level = food.getFoodLevel(), kind = player.hasEffect(MobEffects.HUNGER) ? 3 : 0;
        // As in vanilla: without saturation the row trembles, more often the emptier it is.
        boolean trembles = food.getSaturationLevel() <= 0 && player.tickCount % (level * 3 + 1) == 0 && !ClientVisualConfig.REDUCE_MOTION.get();
        float scale = scale(span), step = (span - CELL * scale) / (COUNT - 1);
        RenderSystem.enableBlend();
        for (int i = 0; i < COUNT; i++) {
            int cell = kind + Math.max(0, Math.min(2, level - i * 2));
            int shift = trembles ? (player.tickCount * 31 + i * 17) % 3 - 1 : 0;
            g.pose().pushPose();
            g.pose().translate(x + i * step, y + shift, 0);
            g.pose().scale(scale, scale, 1);
            g.blit(TEXTURE, 0, 0, cell * CELL, 0, CELL, CELL, CELL * 6, CELL);
            g.pose().popPose();
        }
    }
}
