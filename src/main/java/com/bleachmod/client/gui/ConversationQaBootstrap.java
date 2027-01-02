package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.entity.ZanpakutoSpiritEntity;
import com.bleachmod.server.world.InnerWorldService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.InteractionHand;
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
 * Opt-in real-client capture of the first conversation with a spirit, from the right click to the next mission, asking for
 * the name on the way. Only creates new development saves.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ConversationQaBootstrap {
    private static final String PREFIX = "Conversation-QA-";
    private static final String IDENTITY = System.getProperty("bleachmod.conversationQaIdentity", "senbonzakura");
    private static boolean created;
    private static int ticks, phase, phaseTicks, shot;
    private static String capture;
    private static File evidence;

    private ConversationQaBootstrap() {}

    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production
                && Boolean.getBoolean("bleachmod.conversationQa")
                && Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize()
                .toString().replace('\\', '/').endsWith("/run/conversation-qa");
    }

    private static void next() { phase++; phaseTicks = 0; }

    private static void shoot(String what) { capture = String.format("%s-%02d-%s", IDENTITY, ++shot, what); }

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
            var settings = new LevelSettings(name, GameType.SURVIVAL, false, net.minecraft.world.Difficulty.PEACEFUL,
                    true, rules, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(102926, false, false),
                    registry -> registry.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
                            .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
        }
        if (mc.player == null || !mc.hasSingleplayerServer()
                || !mc.getSingleplayerServer().getWorldData().getLevelName().startsWith(PREFIX)) return;
        ticks++;
        phaseTicks++;
        if (ticks > 1200) finish("timeout in phase " + phase);
        var talk = mc.screen instanceof ConversationScreen screen ? screen : null;
        switch (phase) {
            case 0 -> { if (ticks == 30) setup(mc); if (ticks > 30 && ticks < 40) mc.setScreen(null); if (ticks == 60) next(); }
            case 1 -> {
                if (phaseTicks == 1) mc.getSingleplayerServer().execute(() -> {
                    var player = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                    PlayerCapability.get(player).ifPresent(data -> com.mojang.logging.LogUtils.getLogger()
                            .info("Conversation QA enter: {}", InnerWorldService.enter(player, data, IDENTITY)));
                });
                if (phaseTicks == 120) { shoot("before"); next(); }
            }
            case 2 -> {
                if (phaseTicks == 10) for (var entity : mc.level.entitiesForRendering())
                    if (entity instanceof ZanpakutoSpiritEntity) mc.gameMode.interact(mc.player, entity, InteractionHand.MAIN_HAND);
                if (talk != null) next();
            }
            // Four lines, the third one caught while it is being written.
            case 3, 4, 5, 6 -> {
                if (phase == 5 && phaseTicks == 9) shoot("writing");
                if (phaseTicks == 60) shoot(phase == 6 ? "replies" : "line");
                if (phaseTicks == 66) { if (talk != null) { if (phase == 6) talk.qaPick(1); else talk.qaGoOn(); } next(); }
            }
            case 7 -> { if (phaseTicks == 60) shoot("name-asked"); if (phaseTicks == 66) { if (talk != null) talk.qaGoOn(); next(); } }
            case 8 -> { if (phaseTicks == 30) shoot("last-writing"); if (phaseTicks == 80) shoot("last"); if (phaseTicks == 86) { if (talk != null) talk.qaGoOn(); next(); } }
            case 9 -> { if (phaseTicks == 10) shoot("after"); if (phaseTicks == 20) finish(mc.screen == null ? "complete" : "the box stayed open"); }
            default -> { }
        }
    }

    private static void setup(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        mc.options.guiScale().set(Integer.getInteger("bleachmod.conversationQaScale", 3));
        mc.resizeDisplay();
        mc.getTutorial().stop();
        mc.setScreen(null);
        mc.getSingleplayerServer().execute(() -> {
            var player = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
            PlayerCapability.get(player).ifPresent(data -> {
                data.initializeShinigami();
                data.getStatus().setHasCreatedCharacter(true);
                data.getPlayerQuestData().completeQuest(FirstZanpakutoChoice.OPENING_QUEST);
                FirstZanpakutoChoice.choose(data, IDENTITY);
                player.getInventory().selected = 0;
                player.getInventory().items.set(0, new ItemStack(FirstZanpakutoChoice.sword(FirstZanpakutoChoice.option(IDENTITY).orElseThrow())));
                SyncHelper.full(player);
                SyncHelper.progression(player);
            });
        });
    }

    private static void finish(String why) {
        com.mojang.logging.LogUtils.getLogger().info("Conversation QA {}: {}", why, evidence);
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
        } catch (Exception error) { throw new IllegalStateException("Conversation QA capture", error); }
    }
}
