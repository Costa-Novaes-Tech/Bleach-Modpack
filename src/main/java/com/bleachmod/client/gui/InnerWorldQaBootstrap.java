package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.c2s.JinzenInputC2S;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.common.technique.JinzenService;
import com.bleachmod.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.nio.file.Files;

/**
 * Opt-in real-client capture of the Inner World flow (phase 1.4 g/g2): the path line, the Jinzen ring, a focus-test noise,
 * the choice screen and the sword in hand afterwards. Only creates new development saves.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class InnerWorldQaBootstrap {
    private static final String PREFIX = "Inner-World-QA-";
    private static boolean created;
    private static int ticks, phaseTicks, noiseSeen = -1, answered = -1;
    private static int phase;
    private static String capture;
    private static File evidence;

    private InnerWorldQaBootstrap() {}

    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production
                && Boolean.getBoolean("bleachmod.innerWorldQa")
                && Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize()
                .toString().replace('\\', '/').endsWith("/run/inner-world-qa");
    }

    private static void next() { phase++; phaseTicks = 0; }

    private static ServerPlayer serverPlayer(Minecraft mc) {
        return mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled()) return;
        var mc = Minecraft.getInstance();
        if (!created && mc.screen instanceof TitleScreen) {
            created = true;
            String name = PREFIX + System.currentTimeMillis();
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
                || !mc.getSingleplayerServer().getWorldData().getLevelName().startsWith(PREFIX)) return;
        ticks++;
        phaseTicks++;
        if (ticks > 2400) finish("timeout in phase " + phase);
        switch (phase) {
            case 0 -> { if (ticks == 30) setup(mc); if (ticks > 30 && ticks < 40) mc.setScreen(null); if (ticks == 45) next(); }
            case 1 -> { if (phaseTicks == 1) mc.setScreen(new ZanpakutoPathScreen()); if (phaseTicks == 20) capture = "01-path-first-zanpakuto"; if (phaseTicks == 30) { mc.setScreen(null); next(); } }
            case 2 -> { if (phaseTicks == 20) { NetworkHandler.sendToServer(new JinzenInputC2S(JinzenInputC2S.START)); next(); } }
            case 3 -> focusTest(mc);
            case 4 -> choice(mc);
            case 5 -> {
                if (phaseTicks == 30) capture = "07-sword-in-hand";
                if (phaseTicks == 40) mc.setScreen(new ZanpakutoPathScreen());
                if (phaseTicks == 60) capture = "08-path-after-choice";
                if (phaseTicks == 70) finish("complete");
            }
            default -> { }
        }
    }

    private static void setup(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        mc.options.guiScale().set(2);
        mc.resizeDisplay();
        mc.getTutorial().stop();
        mc.setScreen(null);
        mc.getSingleplayerServer().execute(() -> {
            var player = serverPlayer(mc);
            PlayerCapability.get(player).ifPresent(data -> {
                data.initializeShinigami();
                data.getStatus().setHasCreatedCharacter(true);
                data.getResources().addTrainingPoints(300);
                data.getPlayerQuestData().completeQuest(FirstZanpakutoChoice.OPENING_QUEST);
                player.getInventory().selected = 0;
                player.getInventory().items.set(0, new ItemStack(ModItems.ASAUCHI.get()));
                SyncHelper.full(player);
                SyncHelper.progression(player);
            });
        });
    }

    /** Answers each noise of the focus test from the server session; captures the ring and the first noise. */
    private static void focusTest(Minecraft mc) {
        if (mc.screen instanceof FirstZanpakutoScreen) { next(); return; }
        if (phaseTicks == 20) capture = "02-jinzen-focus-ring";
        var session = JinzenService.session(serverPlayer(mc));
        if (session == null) {
            if (phaseTicks > 300) finish("meditation ended without the choice screen");
            return;
        }
        int window = session.openWindow(mc.getSingleplayerServer().overworld().getGameTime());
        if (window >= 0 && window != noiseSeen) { noiseSeen = window; phaseTicks = Math.max(phaseTicks, 21); }
        if (noiseSeen >= 0 && noiseSeen != answered && window == noiseSeen) {
            if (noiseSeen == 0 && capture == null && answered < 0 && phaseTicks > 0) capture = "03-jinzen-noise";
            answered = noiseSeen;
            NetworkHandler.sendToServer(new JinzenInputC2S(JinzenInputC2S.RESPOND));
        }
    }

    private static void choice(Minecraft mc) {
        if (!(mc.screen instanceof FirstZanpakutoScreen screen)) {
            if (phaseTicks > 60) next();
            return;
        }
        if (phaseTicks == 10) capture = "04-choice-screen";
        if (phaseTicks == 20) screen.qaSelect(com.bleachmod.common.data.CharacterData.BENIHIME);
        if (phaseTicks == 30) capture = "05-choice-selected";
        if (phaseTicks == 35) screen.qaConfirm();
        if (phaseTicks == 45) capture = "06-choice-confirm-armed";
        if (phaseTicks == 50) { screen.qaConfirm(); next(); }
    }

    private static void finish(String why) {
        com.mojang.logging.LogUtils.getLogger().info("Inner world QA {}: {}", why, evidence);
        Minecraft.getInstance().stop();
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
        } catch (Exception error) { throw new IllegalStateException("Inner world QA capture", error); }
    }
}
