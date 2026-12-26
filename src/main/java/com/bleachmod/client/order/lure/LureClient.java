package com.bleachmod.client.order.lure;

import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.order.ClientOrderState;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.OrderActionC2S;
import com.bleachmod.common.network.s2c.LureStateS2C;
import com.bleachmod.common.order.LureService;
import com.bleachmod.common.order.item.HollowLureItem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client side of the Hollow lure: item renderer, confirmation, boss bar position and camera shake. */
@Mod.EventBusSubscriber(modid = "bleachmod", value = Dist.CLIENT)
public final class LureClient {
    private static long bossBarSeenAt;
    private static int bossBarBottom;

    static {
        HollowLureItem.crushing = stack -> {
            Player player = Minecraft.getInstance().player;
            return player != null && player.isUsingItem() && player.getUseItem() == stack;
        };
    }

    private LureClient() {}

    public static IClientItemExtensions itemExtensions() {
        return new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new LureItemRenderer();
                return renderer;
            }
        };
    }

    /** True when the hold may start; on the first use it opens the confirmation instead. */
    public static boolean mayCrush(Player player) {
        if (ClientOrderState.lure.active
                || LureService.ruleRefusal(player, PlayerCapability.get(player).orElse(null), true) != null) return false;
        if (ClientOrderState.get().lureConfirmed) return true;
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new ConfirmScreen(accepted -> {
            if (accepted) NetworkHandler.sendToServer(new OrderActionC2S(OrderActionC2S.Action.LURE_CONFIRM, null));
            mc.setScreen(null);
        }, Component.translatable("item.bleachmod.hollow_lure"), Component.translatable("bleachmod.lure.confirm")));
        return false;
    }

    /** Lowest pixel of the boss bars drawn in the last moments, or 0. */
    public static int bossBarBottom() {
        return Util.getMillis() - bossBarSeenAt < 250 ? bossBarBottom : 0;
    }

    @SubscribeEvent
    public static void bossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        long now = Util.getMillis();
        int bottom = event.getY() + event.getIncrement();
        bossBarBottom = now - bossBarSeenAt > 40 ? bottom : Math.max(bottom, bossBarBottom);
        bossBarSeenAt = now;
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused() || !ClientOrderState.lure.active || !ClientVisualConfig.ORDER_CAMERA_SHAKE.get()) return;
        float strength = 0;
        if (ClientOrderState.lure.phase == LureStateS2C.Phase.SKY_CRACK) strength = .2F;
        else if (ClientOrderState.lure.phase == LureStateS2C.Phase.MENOS && LureSky.menosAge() < 100) strength = .5F;
        strength *= com.bleachmod.client.comfort.VisualComfort.shake();
        if (strength == 0) return;
        double time = mc.level.getGameTime() + event.getPartialTick();
        event.setPitch(event.getPitch() + (float) Math.sin(time * 2.9) * strength);
        event.setYaw(event.getYaw() + (float) Math.sin(time * 2.1 + 1.3) * strength);
    }
}
