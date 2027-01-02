package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.RukiaOpeningQuest;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.function.Consumer;

/**
 * Opt-in real-client capture of the NPC talk box: Rukia's offer and return, Yoruichi's training in each state, Urahara's
 * lure and a long mission. Right clicks the NPCs and answers with the keyboard and the mouse. Only creates new development saves.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class NpcTalkQaBootstrap {
    private static final String PREFIX = "NpcTalk-QA-";
    private static final ArrayDeque<Step> STEPS = new ArrayDeque<>();
    private static boolean created, scripted;
    private static int ticks, shot, npcId;
    private static String capture, npc;
    private static File evidence;

    private record Step(int delay, Runnable run) {}

    private NpcTalkQaBootstrap() {}

    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production
                && Boolean.getBoolean("bleachmod.npcTalkQa")
                && Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize()
                .toString().replace('\\', '/').endsWith("/run/npc-talk-qa");
    }

    private static Minecraft mc() { return Minecraft.getInstance(); }

    private static void after(int delay, Runnable run) { STEPS.add(new Step(delay, run)); }

    private static void shoot(int delay, String name) {
        after(delay, () -> {
            StoryToastManager.clear();
            var text = mc().screen instanceof NpcTalkScreen ? "" : " (no talk box: " + mc().screen + ")";
            capture = String.format("%02d-%s", ++shot, name);
            com.mojang.logging.LogUtils.getLogger().info("NpcTalk QA shot {}{}", capture, text);
        });
        after(4, () -> {});
    }

    private static void server(int delay, Consumer<ServerPlayer> work) {
        after(delay, () -> mc().getSingleplayerServer().execute(() -> {
            var player = mc().getSingleplayerServer().getPlayerList().getPlayer(mc().player.getUUID());
            work.accept(player);
            SyncHelper.full(player);
            SyncHelper.progression(player);
        }));
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
    }

    /** Takes every other quest NPC away and stands this one in front of the player, on a floor of its own. */
    private static void stage(ServerPlayer player, ServerLevel level, String id, String context) {
        for (var each : player.server.getAllLevels()) {
            var old = new ArrayList<Entity>();
            for (var entity : each.getAllEntities()) if (entity instanceof QuestNpcEntity) old.add(entity);
            old.forEach(Entity::discard);
        }
        int y = -60;
        player.teleportTo(level, .5, y, .5, 0F, 4F);
        var entity = ModEntities.questNpcs().get(id).get().create(level);
        entity.moveTo(.5, y, 3.4, 180F, 0F);
        entity.setYHeadRot(180F);
        entity.setYBodyRot(180F);
        entity.setQuestContext(context);
        level.addFreshEntity(entity);
        npc = id;
        npcId = entity.getId();
    }

    /** The right click a player would give. */
    private static void talk(int delay) {
        after(delay, () -> {
            mc().setScreen(null);
            var target = mc().level.getEntity(npcId);
            if (target == null) throw new IllegalStateException("NPC " + npc + " never reached the client");
            mc().gameMode.interact(mc().player, target, InteractionHand.MAIN_HAND);
        });
    }

    private static void read(int delay) {
        after(delay, () -> { if (mc().screen instanceof NpcTalkScreen talk) talk.qaRead(); });
    }

    private static void key(int delay, int key) {
        after(delay, () -> { if (mc().screen != null) mc().screen.keyPressed(key, 0, 0); });
    }

    /** A left click, in GUI points of the 1260x792 window. */
    private static void click(int delay, double x, double y) {
        after(delay, () -> { if (mc().screen != null) mc().screen.mouseClicked(x, y, 0); });
    }

    private static void look(int delay, String name) {
        read(delay);
        shoot(8, name);
    }

    private static void script() {
        server(20, p -> {
            var d = data(p);
            d.initializeShinigami();
            // Keeps the roaming Shunpo mentor out of the first pictures.
            d.getSkills().registerOrUpdate("shunpo", 1);
            d.getSkills().setSkillLevel("shunpo", 1);
            stage(p, p.serverLevel(), "rukia", "karakura_inicio");
        });
        // Rukia: the offer, accepted with Enter.
        talk(60);
        look(20, "rukia-oferta");
        key(2, GLFW.GLFW_KEY_ENTER);
        look(40, "rukia-aceita");
        after(2, () -> mc().setScreen(null));
        server(10, p -> {
            var progress = data(p).getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
            progress.setObjectiveProgress(0, 1);
            progress.setObjectiveProgress(1, 1);
            progress.setStoryTargetUuid(p.serverLevel().getEntity(npcId).getUUID());
            progress.setEncounterStarted(true);
        });
        talk(20);
        look(20, "rukia-volta");
        key(2, GLFW.GLFW_KEY_1);
        look(60, "rukia-recebeu");
        server(2, p -> com.mojang.logging.LogUtils.getLogger().info("NpcTalk QA claimed: {}",
                data(p).getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY).isStarterAsauchiGranted()));

        // Yoruichi: one dodge, three, learning with the keyboard and the learned state.
        server(10, p -> {
            var d = data(p);
            d.getSkills().load(new com.bleachmod.common.data.SkillsData().save());
            d.getResources().consumeTrainingPoints(d.getResources().getTrainingPoints());
            d.getResources().addTrainingPoints(450);
            d.getStatus().recordValidDodge();
            p.getInventory().clearContent();
            stage(p, p.serverLevel(), "yoruichi", "");
        });
        talk(40);
        look(20, "yoruichi-1-de-3");
        after(2, () -> mc().setScreen(null));
        server(5, p -> { data(p).getStatus().recordValidDodge(); data(p).getStatus().recordValidDodge(); });
        talk(20);
        look(20, "yoruichi-pronta");
        key(2, GLFW.GLFW_KEY_1);
        look(30, "yoruichi-acabou-de-aprender");
        after(2, () -> mc().setScreen(null));
        talk(20);
        look(20, "yoruichi-aprendida");

        // Yoruichi of the Soul Society: training and mission.
        server(10, p -> {
            var d = data(p);
            d.getSkills().load(new com.bleachmod.common.data.SkillsData().save());
            d.getResources().addTrainingPoints(450 - d.getResources().getTrainingPoints());
            QuestRegistry.sagaQuestKeys("shinigami_substitute").forEach(d.getPlayerQuestData()::completeQuest);
            QuestRegistry.sagaQuestKeys("shinigami_soul_society").stream()
                    .takeWhile(k -> !k.equals("shinigami_soul_society:13")).forEach(d.getPlayerQuestData()::completeQuest);
            // A flat development world has no Soul Society: this session's catalog brings the drill to the Overworld.
            var catalog = JsonParser.parseString(QuestRegistry.serializeQuests()).getAsJsonArray();
            for (var entry : catalog) {
                var json = entry.getAsJsonObject();
                if (json.has("story") && "MAIN-SS-PREP-01".equals(json.getAsJsonObject("story").get("id").getAsString()))
                    json.getAsJsonObject("story").addProperty("dimension", "minecraft:overworld");
            }
            QuestRegistry.installServer(QuestRegistry.parse(QuestRegistry.serializeSagas(), catalog.toString()));
            SyncHelper.questRegistry(p);
            stage(p, p.serverLevel(), "yoruichi", "ss_treino");
        });
        talk(60);
        look(20, "yoruichi-treino-e-missao");
        key(2, GLFW.GLFW_KEY_2);
        look(10, "yoruichi-missao-em-preparacao");
        after(2, () -> mc().setScreen(null));

        // Urahara: the lure beside a mission, then the longest mission given by an NPC.
        server(10, p -> {
            var quests = data(p).getPlayerQuestData();
            quests.load(new com.bleachmod.common.quest.PlayerQuestData().save());
            for (int id : new int[]{1, 2, 3, 6}) quests.completeQuest("shinigami_substitute:" + id);
            p.getInventory().clearContent();
            p.getInventory().items.set(9, new ItemStack(ModItems.MASK_FRAGMENT.get(), 4));
            stage(p, p.server.overworld(), "urahara", "karakura_loja");
        });
        talk(60);
        look(20, "urahara-lista-com-isca");
        key(2, GLFW.GLFW_KEY_DOWN);
        shoot(6, "urahara-isca-destacada");
        key(2, GLFW.GLFW_KEY_ENTER);
        look(8, "urahara-isca-falta");
        after(2, () -> mc().setScreen(null));
        server(5, p -> {
            var quests = data(p).getPlayerQuestData();
            for (int id : new int[]{4, 5, 7, 8}) quests.completeQuest("shinigami_substitute:" + id);
            stage(p, p.serverLevel(), "urahara", "karakura_campo");
        });
        talk(60);
        look(20, "urahara-segunda-lista");
        key(2, GLFW.GLFW_KEY_1);
        look(10, "missao-texto-comprido");

        // The mouse: back to the list, the lure by hovering and clicking, the wheel over the parchment and Esc.
        click(2, 341, 165);
        shoot(8, "mouse-outro-pedido");
        after(2, () -> { if (mc().screen != null) mc().screen.mouseMoved(335, 155); });
        shoot(6, "mouse-passa-na-isca");
        click(2, 335, 155);
        look(8, "mouse-abre-a-isca");
        after(2, () -> { if (mc().screen != null) mc().screen.mouseScrolled(60, 120, -1); });
        key(4, GLFW.GLFW_KEY_ESCAPE);
        after(4, () -> com.mojang.logging.LogUtils.getLogger().info("NpcTalk QA Esc closed: {}", mc().screen == null));
        // A click while the line is still being written shows all of it.
        talk(10);
        click(9, 200, 230);
        shoot(3, "clique-completa-a-fala");
        after(20, () -> {
            com.mojang.logging.LogUtils.getLogger().info("NpcTalk QA complete: {}", evidence);
            mc().stop();
        });
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled()) return;
        var mc = mc();
        if (!created && mc.screen instanceof TitleScreen) {
            created = true;
            String name = PREFIX + System.currentTimeMillis();
            evidence = new File(mc.gameDirectory, "evidence/" + name);
            var rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            var settings = new LevelSettings(name, GameType.SURVIVAL, false, net.minecraft.world.Difficulty.NORMAL,
                    true, rules, WorldDataConfiguration.DEFAULT);
            String language = System.getProperty("bleachmod.npcTalkQaLang", "pt_br");
            mc.options.languageCode = language;
            mc.getLanguageManager().setSelected(language);
            mc.reloadResourcePacks();
            mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(102926, false, false),
                    registry -> registry.registryOrThrow(Registries.WORLD_PRESET)
                            .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
        }
        if (mc.player == null || !mc.hasSingleplayerServer()
                || !mc.getSingleplayerServer().getWorldData().getLevelName().startsWith(PREFIX)) return;
        if (!scripted) {
            scripted = true;
            mc.options.pauseOnLostFocus = false;
            mc.options.guiScale().set(3);
            mc.resizeDisplay();
            mc.getTutorial().stop();
            script();
        }
        if (++ticks > 6000) throw new IllegalStateException("NpcTalk QA timeout");
        var step = STEPS.peek();
        if (step == null) return;
        if (step.delay() > 0) {
            STEPS.poll();
            STEPS.addFirst(new Step(step.delay() - 1, step.run()));
        } else {
            STEPS.poll();
            step.run().run();
        }
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled() || capture == null || evidence == null) return;
        String name = capture + ".png";
        capture = null;
        try {
            Files.createDirectories(evidence.toPath());
            Screenshot.grab(evidence, name, mc().getMainRenderTarget(), message -> {});
        } catch (Exception error) { throw new IllegalStateException("NpcTalk QA capture", error); }
    }
}
