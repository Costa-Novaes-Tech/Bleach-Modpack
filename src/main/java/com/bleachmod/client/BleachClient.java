package com.bleachmod.client;

import com.bleachmod.Reference;
import com.bleachmod.client.input.ModKeybinds;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.init.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class BleachClient {
    private BleachClient() {
    }

    public static void init(FMLJavaModLoadingContext context) {
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.CLIENT,ClientVisualConfig.SPEC,"bleachmod-client.toml");
        net.minecraftforge.fml.ModLoadingContext.get().registerExtensionPoint(
                net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> new com.bleachmod.client.comfort.VisualComfortScreen(parent)));
        IEventBus modBus = context.getModEventBus();
        modBus.addListener(BleachClient::registerKeys);
        modBus.addListener(BleachClient::registerOverlays);
        modBus.addListener(BleachClient::onClientSetup);
        modBus.addListener(BleachClient::registerReloadListeners);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        ModKeybinds.all().forEach(event::register);
    }

    private static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("bleach_enemy_health", com.bleachmod.client.hud.enemy.EnemyHealthHud.OVERLAY);
        event.registerAboveAll("bleach_player_hud", com.bleachmod.client.hud.ReiatsuHud.OVERLAY);
        event.registerAboveAll("bleach_tracked_quest", com.bleachmod.client.hud.TrackedQuestHud.OVERLAY);
        event.registerAboveAll("bleach_order", com.bleachmod.client.hud.OrderHud.OVERLAY);
        event.registerAboveAll("bleach_lure", com.bleachmod.client.hud.LureHud.OVERLAY);
        event.registerAboveAll("bleach_sphere", com.bleachmod.client.sphere.SphereHud.OVERLAY);
        event.registerAboveAll("bleach_toast", com.bleachmod.client.gui.StoryToastManager.OVERLAY);
        event.registerAboveAll("bleach_damage", com.bleachmod.client.hud.DamageHud.OVERLAY);
        event.registerAboveAll("bleach_zanpakuto_guide", com.bleachmod.client.hud.ZanpakutoHud.OVERLAY);
        event.registerAboveAll("bleach_jinzen", com.bleachmod.client.hud.JinzenHud.OVERLAY);
        event.registerAboveAll("bleach_combat_bar", com.bleachmod.client.hud.posture.CombatBarHud.OVERLAY);
    }

    private static void registerReloadListeners(net.minecraftforge.client.event.RegisterClientReloadListenersEvent event) {
        // Appearance layers come from resource packs; rebuild composed skins after F3+T or a pack change.
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager ->
                com.bleachmod.client.appearance.SkinCompositor.clear());
        // Data-driven HUD layouts (assets/bleachmod/gui_layouts/*.json).
        event.registerReloadListener(com.bleachmod.client.gui.layout.GuiLayouts.INSTANCE);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(BleachClient::registerItemProperties);
        event.enqueueWork(com.bleachmod.client.comfort.VisualComfortEvents::importMinecraftOptions);
        event.enqueueWork(com.bleachmod.client.compat.BetterCombatClientCompat::init);
        event.enqueueWork(com.bleachmod.client.impact.AnimationPause::init);
        event.enqueueWork(com.bleachmod.client.model.ZanpakutoGuardPose::init);
        event.enqueueWork(com.bleachmod.client.model.ZanpakutoReleaseAnimation::init);
        event.enqueueWork(com.bleachmod.client.model.ElementalActionVisuals::init);
        event.enqueueWork(com.bleachmod.client.model.HigashiExecutionVisuals::init);
        event.enqueueWork(com.bleachmod.client.model.SignatureActionVisuals::init);
        event.enqueueWork(com.bleachmod.client.model.SenbonHakuteikenVisuals::init);
        event.enqueueWork(com.bleachmod.client.model.ShunpoVisuals::init);
        event.enqueueWork(com.bleachmod.client.kido.DaigurenBody::init);
        event.enqueueWork(com.bleachmod.client.kido.CrescentBody::init);
        event.enqueueWork(com.bleachmod.client.kido.CrescentThrow::init);
        event.enqueueWork(com.bleachmod.client.cinematic.CinematicDirector::init);
        event.enqueueWork(com.bleachmod.client.cinematic.BenihimeEntranceClient::init);
        event.enqueueWork(com.bleachmod.client.cinematic.HyorinmaruCinematicClient::init);
        event.enqueueWork(com.bleachmod.client.cinematic.QuincyVollstandigVisuals::init);
        event.enqueueWork(com.bleachmod.client.cinematic.SenbonzakuraCinematicClient::init);
        event.enqueueWork(com.bleachmod.client.cinematic.RyujinBankaiEntranceClient::init);
        event.enqueueWork(com.bleachmod.client.berserk.NozarashiStance::init);
        event.enqueueWork(com.bleachmod.client.model.PosturePose::init);
        event.enqueueWork(com.bleachmod.client.model.JinzenSeat::init);
        event.enqueueWork(com.bleachmod.client.input.PostureInput::init);
    }

    private static void registerItemProperties() {
        registerFormProperty(ModItems.ASAUCHI.get());
        registerFormProperty(ModItems.RYUJIN_JAKKA.get());
        registerFormProperty(ModItems.HYORINMARU.get());
        registerFormProperty(ModItems.SENBONZAKURA.get()); registerFormProperty(ModItems.BENIHIME.get()); registerCaneProperty();
        registerFormProperty(ModItems.NOZARASHI.get());
        ItemProperties.register(ModItems.QUINCY_BOW.get(), new net.minecraft.resources.ResourceLocation("pull"), (stack, level, entity, seed) -> {
            if (entity == null || entity.getUseItem() != stack) return 0.0F;
            return (float) (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / (float)com.bleachmod.common.quincy.QuincyBowItem.chargeTicks(entity);
        });
        ItemProperties.register(ModItems.QUINCY_BOW.get(), new net.minecraft.resources.ResourceLocation("pulling"), (stack, level, entity, seed) -> {
            return entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F;
        });
    }

    /** The sealed Benihime closed back into its cane: handle and wood, no blade. */
    private static void registerCaneProperty() {
        ItemProperties.register(ModItems.BENIHIME.get(), Reference.id("cane"), (stack, level, entity, seed) -> {
            if (!(entity instanceof net.minecraft.client.player.AbstractClientPlayer p) || stack != p.getMainHandItem()) return 0.0F;
            String art = com.bleachmod.client.model.SignatureActionVisuals.benihime(p);
            return art != null && com.bleachmod.common.visual.BenihimeChoreography.caneClosed(art, com.bleachmod.client.model.SignatureActionVisuals.age(p, net.minecraft.client.Minecraft.getInstance().getFrameTime())) ? 1.0F : 0.0F;
        });
    }

    private static void registerFormProperty(Item item) {
        ItemProperties.register(item, Reference.id("form"), (stack, level, entity, seed) -> {
            Player player = entity instanceof Player holder ? holder : null;
            if (player == null) {
                return 0.0F;
            }
            return PlayerCapability.get(player).map(data -> {
                String identity = data.getCharacter().getZanpakutoIdentity();
                if (item == ModItems.SENBONZAKURA.get() && !identity.equals(com.bleachmod.common.data.CharacterData.SENBONZAKURA)) return 0.0F;
                if (item == ModItems.HYORINMARU.get() && !identity.equals(com.bleachmod.common.data.CharacterData.HYORINMARU)) return 0.0F;
                if (item == ModItems.RYUJIN_JAKKA.get() && !identity.equals(com.bleachmod.common.data.CharacterData.RYUJIN)) return 0.0F;
                if (item == ModItems.NOZARASHI.get() && !identity.equals(com.bleachmod.common.data.CharacterData.NOZARASHI)) return 0.0F;
                if (item == ModItems.ASAUCHI.get() && !identity.equals(com.bleachmod.common.data.CharacterData.ASAUCHI)) return 0.0F;
                if (item == ModItems.BENIHIME.get() && !identity.equals(com.bleachmod.common.data.CharacterData.BENIHIME)) return 0.0F;
                String form=data.getCharacter().getActiveForm();
                if (item == ModItems.SENBONZAKURA.get() && Reference.FORM_BANKAI.equals(form)
                        && data.getCharacter().getSenbonBlade() > 0 && !(data.getCharacter().getSenbonBlade() == 2 && com.bleachmod.client.particle.HakuteikenLight.lit(player.getId()) < 1)) return data.getCharacter().getSenbonBlade() == 2 ? 4.0F : 3.0F;
                if (Reference.FORM_BANKAI.equals(form)) {
                    return 2.0F;
                }
                if (Reference.FORM_SHIKAI.equals(form)) {
                    return 1.0F;
                }
                return 0.0F;
            }).orElse(0.0F);
        });
    }
}
