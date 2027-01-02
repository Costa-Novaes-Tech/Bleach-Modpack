package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.client.hud.PathTracker;
import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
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

/** Opt-in real-client capture of the character sheet (K), its Zanpakuto tab and the pinned path card. Only creates new development saves. */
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
            mc.options.guiScale().set(4);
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
                    for (var level : java.util.Map.of("zanjutsu", 3, "hakuda", 1, "vitality", 2, "resistance", 1, "reserve", 2, "control", 1).entrySet())
                        for (int i = 0; i < level.getValue() * com.bleachmod.common.CombatBalance.POINTS_PER_LEVEL; i++) {
                            data.getResources().addTrainingPoints(data.getAttributes().cost(level.getKey()));
                            data.getAttributes().purchase(level.getKey(), data.getResources());
                        }
                    data.getResources().addTrainingPoints(2100);
                    character.unlockForm("shikai");
                    ProgressionService.purchaseForm(data, "shikai");
                    ProgressionService.purchaseTechnique(data, "sealed", 1);
                    character.setMastery("zanpakuto", "shikai", 12);
                    ProgressionService.sync(player, data);
                });
            });
        }
        if (ticks > 30 && ticks < 40) mc.setScreen(null);
        if (ticks == 45) mc.setScreen(new CharacterScreen());
        if (ticks == 65) capture = "01-character";
        if (mc.screen instanceof CharacterScreen screen) {
            if (ticks == 70) for (String action : new String[] {"more:0", "more:4", "more:4"}) screen.qaAction(action);
            if (ticks == 75) hover(mc, 508, 191);
            if (ticks == 85) capture = "02-character-picking";
            if (ticks == 90) { hover(mc, 0, 0); screen.qaAction("more:5"); screen.qaAction("less:0"); }
            if (ticks == 97) capture = "02b-character-resistance";
            if (ticks == 100) screen.qaAction("confirm");
            if (ticks == 102) hover(mc, 0, 0);
            if (ticks == 112) capture = "03-character-confirmed";
            if (ticks == 115) screen.qaAction("tab:2");
        }
        if (ticks == 130) capture = "04-zanpakuto-tab";
        if (ticks == 140) {
            var data = PlayerCapability.get(mc.player).orElse(null);
            var entries = com.bleachmod.common.progression.PathModel.build(data);
            entries.stream().filter(e -> e.state() == com.bleachmod.common.progression.PathModel.State.REQUIREMENT
                    || e.state() == com.bleachmod.common.progression.PathModel.State.AVAILABLE)
                    .findFirst().ifPresent(e -> PathTracker.toggle(e.id()));
            mc.setScreen(null);
        }
        if (ticks == 160) capture = "05-hud-tracked-path";
        if (ticks == 175) {
            com.mojang.logging.LogUtils.getLogger().info("Path screen QA complete: {}", evidence);
            mc.stop();
        }
    }

    /** Moves the real cursor to a point of the 920x528 sheet (art pixels). */
    private static void hover(Minecraft mc, int artX, int artY) {
        double scale = mc.getWindow().getGuiScale() / 2, left = mc.getWindow().getWidth() / 2D - 460 * scale, top = mc.getWindow().getHeight() / 2D - 264 * scale;
        try {
            // The window of a virtual display never has focus, so the system cursor cannot be moved.
            for (var axis : java.util.Map.of("xpos", left + artX * scale, "ypos", top + artY * scale).entrySet()) {
                var field = net.minecraft.client.MouseHandler.class.getDeclaredField(axis.getKey());
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, axis.getValue());
            }
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Path screen QA mouse", error); }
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
