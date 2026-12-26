package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.common.data.CharacterData;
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
import org.lwjgl.glfw.GLFW;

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
        String language = System.getProperty("bleachmod.innerWorldQaLang", "pt_br");
        if (!created && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            if (!language.equals(mc.getLanguageManager().getSelected())) {
                mc.getLanguageManager().setSelected(language);
                mc.options.languageCode = language;
                mc.reloadResourcePacks();
                return;
            }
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
        if (ticks > 2400 && phase < 6) finish("timeout in phase " + phase);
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
        mc.options.guiScale().set(3);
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
            if (mc.screen instanceof FirstZanpakutoSceneScreen scene) {
                if (scene.time(0) >= 142 && phaseTicks < 10000) { capture = "03b-scene-last"; phaseTicks = 10000; }
                return;
            }
            if (phaseTicks > 600 && phaseTicks < 10000) finish("meditation ended without the choice screen");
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

    /** Walks the carousel with real key and mouse events: turns, a card to come, the warning, damage and the seal. */
    private static void choice(Minecraft mc) {
        var screen = mc.screen instanceof FirstZanpakutoScreen open ? open : null;
        if (phaseTicks == 1) check("the carousel opened after the scene", screen != null);
        if (screen != null) switch (phaseTicks) {
            case 1 -> capture = "04-join-first";
            case 2 -> capture = "05-join-middle";
            case 5 -> capture = "05b-join-late";
            case 20 -> capture = "06-benihime";
            case 22, 36, 50, 62, 74, 86 -> screen.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0);
            case 23 -> { screen.hold(true); capture = "07-turning"; }
            case 30 -> screen.hold(false);
            case 34 -> capture = "08-senbonzakura";
            case 46 -> capture = "09-hyorinmaru-soon";
            case 47 -> screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
            case 49 -> check("Enter does nothing on a card to come", !screen.asking());
            case 60 -> capture = "10-ryujin-jakka";
            case 72 -> capture = "11-nozarashi";
            case 100 -> {
                // The neighbour on the left is one card back.
                float unit = Math.min(screen.width / 1260F, screen.height / 792F);
                screen.mouseClicked(screen.width / 2F - 311 * unit, screen.height / 2F - 24 * unit, 0);
            }
            case 110 -> {
                check("a click on the neighbour brings it to the center", CharacterData.BENIHIME.equals(screen.selected()));
                screen.keyPressed(GLFW.GLFW_KEY_D, 0, 0);
            }
            case 118 -> screen.keyPressed(GLFW.GLFW_KEY_TAB, 0, 0);
            case 122 -> capture = "12-keyboard-focus";
            case 124 -> screen.keyPressed(GLFW.GLFW_KEY_UP, 0, 0);
            case 126 -> screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
            case 130 -> { check("Enter opens the warning", screen.asking()); capture = "13-warning"; }
            case 132 -> screen.keyPressed(GLFW.GLFW_KEY_TAB, 0, 0);
            case 136 -> capture = "14-warning-focus-seal";
            case 138 -> screen.keyPressed(GLFW.GLFW_KEY_ESCAPE, 0, 0);
            case 142 -> { check("Esc goes back to the carousel", !screen.asking()); capture = "15-back"; }
            case 146 -> mc.getSingleplayerServer().execute(() -> serverPlayer(mc).setHealth(12));
            default -> { }
        }
        if (phaseTicks == 156) {
            check("damage closes the screen", mc.screen == null);
            check("nothing was chosen", mc.player.getInventory().getSelected().is(ModItems.ASAUCHI.get()));
        }
        if (phaseTicks == 190) mc.setScreen(new FirstZanpakutoScreen(null));
        if (screen != null) switch (phaseTicks) {
            case 191 -> {
                com.bleachmod.client.ClientVisualConfig.REDUCE_MOTION.set(true);
                screen.mouseScrolled(0, 0, -1);
                check("with reduced motion the wheel turns at once", CharacterData.SENBONZAKURA.equals(screen.selected()) && !screen.moving());
                com.bleachmod.client.ClientVisualConfig.REDUCE_MOTION.set(false);
                screen.mouseScrolled(0, 0, 1);
                check("the wheel turns back", CharacterData.BENIHIME.equals(screen.selected()) && screen.moving());
            }
            case 198 -> capture = "16-reopened";
            case 200 -> screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
            case 204 -> screen.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0);
            case 206 -> screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
            default -> { }
        }
        if (phaseTicks == 230) {
            check("sealing closes the screen", mc.screen == null);
            check("the sword is in hand", mc.player.getInventory().getSelected().is(ModItems.BENIHIME.get()));
            next();
        }
    }

    private static void check(String what, boolean ok) {
        com.mojang.logging.LogUtils.getLogger().info("Inner world QA {}: {}", ok ? "PASS" : "FAIL", what);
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
