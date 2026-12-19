package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.client.hud.PathTracker;
import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.nio.file.Files;

/** Opt-in real-client capture of the path screen (K) and the pinned path card. Only creates new development saves. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class PathScreenQaBootstrap {
    private static boolean created;
    private static int ticks;
    private static String capture;
    private static File evidence;

    private PathScreenQaBootstrap() {}

    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production
                && Boolean.getBoolean("bleachmod.pathScreenQa")
                && Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize()
                .toString().replace('\\', '/').endsWith("/run/path-screen-qa");
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled()) return;
        var mc = Minecraft.getInstance();
        if (!created && mc.screen instanceof TitleScreen) {
            created = true;
            String name = "Path-Screen-QA-" + System.currentTimeMillis();
            evidence = new File(mc.gameDirectory, "evidence/" + name);
            var rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            var settings = new LevelSettings(name, GameType.CREATIVE, false, net.minecraft.world.Difficulty.PEACEFUL,
                    true, rules, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(102926, false, false),
                    registry -> registry.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
                            .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
        }
        if (mc.player == null || !mc.hasSingleplayerServer()
                || !mc.getSingleplayerServer().getWorldData().getLevelName().startsWith("Path-Screen-QA-")) return;
        ticks++;
        if (ticks == 30) {
            mc.options.pauseOnLostFocus = false;
            mc.options.guiScale().set(2);
            mc.resizeDisplay();
            mc.getTutorial().stop();
            mc.setScreen(null);
            mc.getSingleplayerServer().execute(() -> {
                var player = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                PlayerCapability.get(player).ifPresent(data -> {
                    data.initializeShinigami();
                    data.getStatus().setHasCreatedCharacter(true);
                    CharacterData character = data.getCharacter();
                    character.bindZanpakuto(CharacterData.SENBONZAKURA);
                    data.getResources().addTrainingPoints(900);
                    character.unlockForm("shikai");
                    ProgressionService.purchaseForm(data, "shikai");
                    ProgressionService.purchaseTechnique(data, "sealed", 1);
                    character.setMastery("zanpakuto", "shikai", 12);
                    SyncHelper.full(player);
                });
            });
        }
        if (ticks > 30 && ticks < 40) mc.setScreen(null);
        if (ticks == 45) mc.setScreen(new StatusScreen());
        if (ticks == 65) capture = "01-path-view";
        if (ticks == 75 && mc.screen instanceof StatusScreen screen) screen.qaToggleView();
        if (ticks == 90) capture = "02-attribute-view";
        if (ticks == 100) {
            var data = PlayerCapability.get(mc.player).orElse(null);
            var entries = com.bleachmod.common.progression.PathModel.build(data);
            entries.stream().filter(e -> e.state() == com.bleachmod.common.progression.PathModel.State.REQUIREMENT
                    || e.state() == com.bleachmod.common.progression.PathModel.State.AVAILABLE)
                    .findFirst().ifPresent(e -> PathTracker.toggle(e.id()));
            mc.setScreen(null);
        }
        if (ticks == 120) capture = "03-hud-tracked-path";
        if (ticks == 135) {
            com.mojang.logging.LogUtils.getLogger().info("Path screen QA complete: {}", evidence);
            mc.stop();
        }
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled() || capture == null || evidence == null) return;
        var mc = Minecraft.getInstance();
        String name = capture + ".png";
        capture = null;
        try {
            Files.createDirectories(evidence.toPath());
            Screenshot.grab(evidence, name, mc.getMainRenderTarget(), message -> {});
        } catch (Exception error) { throw new IllegalStateException("Path screen QA capture", error); }
    }
}
