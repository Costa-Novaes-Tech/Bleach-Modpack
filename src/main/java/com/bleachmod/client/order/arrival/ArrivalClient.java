package com.bleachmod.client.order.arrival;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.common.network.s2c.OrderCueS2C;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client effects of an order scene: pressure vignette, howl shake and the Konso pose. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ArrivalClient {
    private static final ResourceLocation LAYER = Reference.id("order_konso");
    private static final int VIGNETTE_FADE = 20;
    private static int pressureTicks;
    private static int pressureLength;
    private static int shakeTicks;
    private static int shakeLength;

    private ArrivalClient() { }

    public static void cue(OrderCueS2C msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        switch (msg.cue()) {
            case PRESSURE -> pressureTicks = pressureLength = msg.durationTicks();
            case SHAKE -> {
                if (ClientVisualConfig.ORDER_CAMERA_SHAKE.get()) shakeTicks = shakeLength = msg.durationTicks();
            }
            case KONSO -> {
                if (mc.level.getEntity(msg.entityId()) instanceof AbstractClientPlayer player) {
                    pose(player, msg.durationTicks() > 0);
                    if (msg.durationTicks() == 0 && player == mc.player) KonsoInput.refused();
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    static void pose(AbstractClientPlayer player, boolean on) {
        var data = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER);
        if (!(data instanceof ModifierLayer<?> raw)) return;
        var layer = (ModifierLayer<IAnimation>) raw;
        var animation = on ? PlayerAnimationRegistry.getAnimation(Reference.id("konso")) : null;
        layer.setAnimation(animation == null ? null : new KeyframeAnimationPlayer(animation));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
        if (pressureTicks > 0) pressureTicks--;
        if (shakeTicks > 0) shakeTicks--;
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        if (shakeTicks <= 0) return;
        float strength = 1.6F * shakeTicks / shakeLength * com.bleachmod.client.comfort.VisualComfort.shake();
        double t = (shakeLength - shakeTicks + event.getPartialTick()) * 2.7;
        event.setPitch(event.getPitch() + (float) Math.sin(t) * strength);
        event.setRoll(event.getRoll() + (float) Math.cos(t * 1.3) * strength);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        pressureTicks = 0;
        shakeTicks = 0;
        KonsoInput.reset();
    }

    private static void vignette(GuiGraphics graphics, int width, int height) {
        if (pressureTicks <= 0) return;
        float fade = Math.min(1F, Math.min(pressureTicks, pressureLength - pressureTicks + 1) / (float) VIGNETTE_FADE);
        int bands = 12;
        int depth = Math.max(2, height / 60);
        for (int i = 0; i < bands; i++) {
            int color = (int) (fade * 80 * (bands - i) / bands) << 24 | 0x3A0F5C;
            int inset = i * depth;
            graphics.fill(inset, inset, width - inset, inset + depth, color);
            graphics.fill(inset, height - inset - depth, width - inset, height - inset, color);
            graphics.fill(inset, inset + depth, inset + depth, height - inset - depth, color);
            graphics.fill(width - inset - depth, inset + depth, width - inset, height - inset - depth, color);
        }
    }

    @Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void layers(FMLClientSetupEvent event) {
            event.enqueueWork(() -> PlayerAnimationAccess.REGISTER_ANIMATION_EVENT.register((player, stack) -> {
                var layer = new ModifierLayer<IAnimation>();
                stack.addAnimLayer(4000, layer);
                PlayerAnimationAccess.getPlayerAssociatedData(player).set(LAYER, layer);
            }));
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent event) {
            event.registerBelowAll("order_pressure", (gui, graphics, partial, width, height) -> vignette(graphics, width, height));
            event.registerAboveAll("order_konso", (gui, graphics, partial, width, height) -> KonsoInput.render(graphics, width, height));
        }
    }
}
