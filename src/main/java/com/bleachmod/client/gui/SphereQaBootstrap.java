package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.quest.CampaignMission;
import com.bleachmod.common.quest.CannonSphere;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestService;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.google.gson.JsonParser;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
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
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Opt-in real-client capture of the cannon orb: taking it from Kukaku, the three states in first and third person, the
 * burst, ready, the launch and the night. Only creates new development saves.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class SphereQaBootstrap {
    private static final String PREFIX = "Sphere-QA-";
    private static final String KEY = CampaignMission.Activity.CANNON.key();
    private static final ArrayDeque<Step> STEPS = new ArrayDeque<>();
    private static boolean created, scripted;
    private static int ticks, shot, npcId, waited;
    private static volatile double force;
    private static volatile boolean ready;
    private static String capture;
    private static File evidence;

    private record Step(int delay, BooleanSupplier ready, Runnable run) {}

    private SphereQaBootstrap() {}

    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production
                && Boolean.getBoolean("bleachmod.sphereQa")
                && Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize()
                .toString().replace('\\', '/').endsWith("/run/sphere-qa");
    }

    private static Minecraft mc() { return Minecraft.getInstance(); }

    private static void after(int delay, Runnable run) { STEPS.add(new Step(delay, () -> true, run)); }

    private static void shoot(int delay, String name) {
        after(delay, () -> {
            StoryToastManager.clear();
            mc().gui.getChat().clearMessages(true);
            capture = String.format("%02d-%s", ++shot, name);
            com.mojang.logging.LogUtils.getLogger().info("Sphere QA shot {} force {}", capture, force);
        });
        after(1, () -> {});
    }

    private static void server(int delay, Consumer<ServerPlayer> work) {
        after(delay, () -> mc().getSingleplayerServer().execute(() -> {
            var player = mc().getSingleplayerServer().getPlayerList().getPlayer(mc().player.getUUID());
            work.accept(player);
            SyncHelper.progression(player);
        }));
    }

    /** Holds the use key until the server's force reaches the value, then takes the pictures while still holding. */
    private static void holdTo(double target, String name) {
        after(2, () -> {
            mc().setScreen(null);
            mc().options.keyUse.setDown(true);
        });
        STEPS.add(new Step(1, () -> force >= target, () -> {}));
        shoot(0, name);
    }

    private static void release(int settle) {
        after(1, () -> mc().options.keyUse.setDown(false));
        STEPS.add(new Step(settle, () -> force <= 0, () -> {}));
    }

    private static void view(CameraType camera) {
        after(2, () -> mc().options.setCameraType(camera));
    }

    private static void talk(int delay) {
        after(delay, () -> {
            mc().setScreen(null);
            mc().gameMode.interact(mc().player, mc().level.getEntity(npcId), InteractionHand.MAIN_HAND);
        });
    }

    private static void key(int delay, int key) {
        after(delay, () -> { if (mc().screen != null) mc().screen.keyPressed(key, 0, 0); });
    }

    private static void read(int delay) {
        after(delay, () -> { if (mc().screen instanceof NpcTalkScreen talk) talk.qaRead(); });
    }

    /** Facing away from Kukaku, for the pictures of the courtyard. */
    private static void turn(int delay, float yaw, float pitch) {
        server(delay, p -> p.connection.teleport(.5, -60, .5, yaw, pitch));
    }

    private static void prepare(ServerPlayer player) {
        var level = player.serverLevel();
        var data = PlayerCapability.get(player).orElseThrow(IllegalStateException::new);
        data.initializeShinigami();
        data.getPlayerQuestData().completeQuest("shinigami_substitute:10");
        data.getPlayerQuestData().completeQuest("shinigami_soul_society:2");
        var root = player.server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve(Reference.MOD_ID);
        try {
            var file = root.resolve("quests/shinigami_soul_society/03.json");
            var json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            json.getAsJsonObject("story").addProperty("dimension", "minecraft:overworld"); // The disposable QA world is flat.
            Files.writeString(file, json.toString());
            // Long enough that no single picture of the other states finishes the exercise.
            Files.writeString(root.resolve("campaign_sites.json"), "{\"" + KEY + "\":{\"arena_radius\":5,\"arrival\":[30,-60,30],"
                    + "\"sphere\":{\"hold_ticks\":60}}}");
            QuestRegistry.loadAll(player.server);
        } catch (java.io.IOException error) { throw new IllegalStateException("Could not configure the disposable QA world", error); }
        SyncHelper.questRegistry(player);
        SyncHelper.full(player);
        level.setDayTime(6000);
        player.connection.teleport(.5, -60, .5, 0F, 4F);
        QuestNpcEntity kukaku = ModEntities.questNpcs().get("kukaku").get().create(level);
        kukaku.moveTo(.5, -60, 3.4, 180F, 0F);
        kukaku.setYHeadRot(180F);
        kukaku.setYBodyRot(180F);
        kukaku.setQuestContext("ss_canhao");
        level.addFreshEntity(kukaku);
        npcId = kukaku.getId();
    }

    private static void script() {
        server(20, SphereQaBootstrap::prepare);
        server(20, p -> QuestService.startQuest(p, KEY, (QuestNpcEntity) p.serverLevel().getEntity(npcId)));
        talk(40);
        read(20);
        shoot(8, "conversa-entrega");
        key(2, GLFW.GLFW_KEY_1);
        server(30, p -> p.connection.teleport(.5, -60, -1.0, 180F, 4F));
        shoot(40, "na-mao");
        holdTo(30, "fraca");
        release(20);
        holdTo(60, "na-medida");
        release(20);
        holdTo(86, "forte-demais");
        holdTo(100, "forte-cheia");
        STEPS.add(new Step(1, () -> force <= 0, () -> {}));
        shoot(2, "estouro");
        release(40);

        view(CameraType.THIRD_PERSON_FRONT);
        holdTo(30, "3p-fraca");
        release(20);
        holdTo(60, "3p-na-medida");
        release(20);
        holdTo(86, "3p-forte");
        release(20);
        view(CameraType.THIRD_PERSON_BACK);
        holdTo(60, "3p-costas");
        release(20);
        after(2, () -> ClientVisualConfig.FLASHES.set(VisualComfort.FlashMode.REDUCED));
        view(CameraType.FIRST_PERSON);
        holdTo(86, "forte-claroes-reduzidos");
        release(20);
        after(2, () -> ClientVisualConfig.FLASHES.set(VisualComfort.FlashMode.FULL));

        server(2, p -> p.serverLevel().setDayTime(18000));
        view(CameraType.THIRD_PERSON_FRONT);
        holdTo(60, "noite-3p");
        release(20);
        view(CameraType.FIRST_PERSON);
        holdTo(30, "noite-fraca");
        release(20);
        holdTo(60, "noite-na-medida");
        release(20);
        holdTo(86, "noite-forte");
        release(20);
        server(2, p -> p.serverLevel().setDayTime(6000));
        after(20, () -> {});
        STEPS.add(new Step(1, () -> {
            if (force < 55) mc().options.keyUse.setDown(true);
            else if (force > 65) mc().options.keyUse.setDown(false);
            return ready;
        }, () -> mc().options.keyUse.setDown(true)));
        shoot(6, "pronta");
        release(20);

        turn(4, 0F, 4F);
        talk(30);
        read(20);
        shoot(8, "conversa-pronta");
        key(2, GLFW.GLFW_KEY_1);
        shoot(4, "canhao-clarao");
        after(30, () -> {
            ClientVisualConfig.FLASHES.set(VisualComfort.FlashMode.REDUCED);
            com.mojang.logging.LogUtils.getLogger().info("Sphere QA complete: {}", evidence);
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
            mc.options.languageCode = "pt_br";
            mc.getLanguageManager().setSelected("pt_br");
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
            ClientVisualConfig.FLASHES.set(VisualComfort.FlashMode.FULL);
            script();
        }
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(id);
            if (player == null) return;
            force = CannonSphere.reading(player).force();
            var progress = PlayerCapability.get(player).map(data -> data.getPlayerQuestData().getProgress(KEY)).orElse(null);
            ready = progress != null && progress.getObjectiveProgress(0) > 0;
        });
        if (++ticks > 12000) throw new IllegalStateException("Sphere QA timeout");
        var step = STEPS.peek();
        if (step == null) return;
        if (step.delay() > 0) {
            STEPS.poll();
            STEPS.addFirst(new Step(step.delay() - 1, step.ready(), step.run()));
        } else if (step.ready().getAsBoolean() || ++waited > 600) {
            if (waited > 600) com.mojang.logging.LogUtils.getLogger().warn("Sphere QA gave up waiting at force {}", force);
            waited = 0;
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
        } catch (Exception error) { throw new IllegalStateException("Sphere QA capture", error); }
    }
}
