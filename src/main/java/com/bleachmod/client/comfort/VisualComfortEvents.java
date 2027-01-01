package com.bleachmod.client.comfort;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.AccessibilityOptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Lifecycle of the comfort options: first run import, menu entry and forgetting flash episodes with the world. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class VisualComfortEvents {
    private VisualComfortEvents() { }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { FlashBudget.reset(); }

    /** Top right corner of Minecraft's accessibility screen, clear of its title, list and footer. */
    @SubscribeEvent public static void accessibilityButton(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof AccessibilityOptionsScreen screen)) return;
        event.addListener(Button.builder(Component.translatable("options.bleachmod.comfort.button"),
                        button -> Minecraft.getInstance().setScreen(new VisualComfortScreen(screen)))
                .bounds(screen.width - 84, 6, 80, 20)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("options.bleachmod.comfort.title")))
                .build());
    }

    /** With the cape and the hat, where a player already goes to choose what of his own skin is shown to everybody. */
    @SubscribeEvent public static void skinButton(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof net.minecraft.client.gui.screens.SkinCustomizationScreen screen)) return;
        event.addListener(net.minecraft.client.gui.components.CycleButton.onOffBuilder(ClientVisualConfig.EYEPATCH.get())
                .withTooltip(shown -> net.minecraft.client.gui.components.Tooltip.create(Component.translatable("options.bleachmod.eyepatch.tooltip")))
                .create(screen.width - 154, 6, 150, 20, Component.translatable("options.bleachmod.eyepatch"), (button, shown) -> { ClientVisualConfig.EYEPATCH.set(shown); ClientVisualConfig.SPEC.save(); tellEyepatch(); }));
    }
    @SubscribeEvent public static void login(ClientPlayerNetworkEvent.LoggingIn event) { if (!ClientVisualConfig.EYEPATCH.get()) tellEyepatch(); }
    private static void tellEyepatch() { if (Minecraft.getInstance().getConnection() != null) com.bleachmod.common.network.NetworkHandler.sendToServer(new com.bleachmod.common.network.c2s.EyepatchC2S(ClientVisualConfig.EYEPATCH.get())); }

    /** Client setup: copy Minecraft's accessibility choices once, never again. */
    public static void importMinecraftOptions() {
        if (ClientVisualConfig.COMFORT_IMPORTED.get()) return;
        var options = Minecraft.getInstance().options;
        var choices = ComfortImport.convert(options.hideLightningFlash().get(), options.screenEffectScale().get(),
                options.damageTiltStrength().get(), new ComfortImport.Choices(ClientVisualConfig.FLASHES.get(),
                        ClientVisualConfig.SHAKE.get(), ClientVisualConfig.REDUCE_MOTION.get()));
        ClientVisualConfig.FLASHES.set(choices.flashes());
        ClientVisualConfig.SHAKE.set(choices.shake());
        ClientVisualConfig.REDUCE_MOTION.set(choices.reducedMotion());
        ClientVisualConfig.COMFORT_IMPORTED.set(true);
        ClientVisualConfig.SPEC.save();
    }
}
