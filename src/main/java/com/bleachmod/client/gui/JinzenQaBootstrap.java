package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.common.appearance.AppearanceCatalog;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.c2s.JinzenInputC2S;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Opt-in real-client capture of the first Zanpakuto scene: the seated pose on us and on another player, the camera, the
 * slit, the fall, the arrival and the cards. Only creates new development saves.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class JinzenQaBootstrap {
    private static final String PREFIX = "Jinzen-QA-";
    private static final ArrayDeque<Step> STEPS = new ArrayDeque<>();
    private static boolean created, scripted;
    private static int ticks, shot, waited;
    private static String capture;
    private static File evidence;
    private static RemotePlayer other;

    private record Step(int delay, BooleanSupplier ready, Runnable run) {}

    private JinzenQaBootstrap() {}

    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production
                && Boolean.getBoolean("bleachmod.jinzenQa") && !Boolean.getBoolean("bleachmod.jinzenCases")
                && Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize()
                .toString().replace('\\', '/').endsWith("/run/jinzen-qa");
    }

    private static Minecraft mc() { return Minecraft.getInstance(); }

    private static void after(int delay, Runnable run) { STEPS.add(new Step(delay, () -> true, run)); }

    private static void grab(String name) {
        StoryToastManager.clear();
        mc().gui.getChat().clearMessages(true);
        capture = String.format("%02d-%s", ++shot, name);
        com.mojang.logging.LogUtils.getLogger().info("Jinzen QA shot {}", capture);
    }

    private static void shoot(int delay, String name) {
        after(delay, () -> grab(name));
        after(2, () -> {});
    }

    /** Takes the picture as soon as the scene reaches the tick. */
    private static void sceneShot(float tick, String name) {
        STEPS.add(new Step(0, () -> mc().screen instanceof FirstZanpakutoSceneScreen scene && scene.time(0) >= tick, () -> grab(name)));
    }

    private static void server(int delay, Consumer<ServerPlayer> work) {
        after(delay, () -> mc().getSingleplayerServer().execute(() -> {
            var player = mc().getSingleplayerServer().getPlayerList().getPlayer(mc().player.getUUID());
            work.accept(player);
        }));
    }

    private static void input(int delay, byte input) {
        after(delay, () -> NetworkHandler.sendToServer(new JinzenInputC2S(input)));
    }

    private static void hold(int delay, Item item) {
        server(delay, p -> p.getInventory().setItem(p.getInventory().selected, item == null ? ItemStack.EMPTY : new ItemStack(item)));
    }

    private static void prepare(ServerPlayer player) {
        var data = PlayerCapability.get(player).orElseThrow(IllegalStateException::new);
        data.initializeShinigami();
        data.getPlayerQuestData().completeQuest(FirstZanpakutoChoice.OPENING_QUEST);
        data.getCharacter().setInnerWorldAwakened(true); // Plain meditation: 100 ticks, no noises to answer.
        data.getAppearance().applyDefaults(AppearanceCatalog.get(), Reference.RACE_SHINIGAMI);
        data.getAppearance().setUseVanillaSkin(false);
        QuestRegistry.loadAll(player.server);
        SyncHelper.questRegistry(player);
        SyncHelper.full(player);
        SyncHelper.appearance(player);
        player.serverLevel().setDayTime(6000);
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, new ItemStack(ModItems.ASAUCHI.get()));
        player.connection.teleport(.5, -60, .5, 0F, 8F);
    }

    private static void slim(int delay, boolean value) {
        server(delay, p -> {
            var data = PlayerCapability.get(p).orElseThrow(IllegalStateException::new);
            data.getAppearance().setSlim(value);
            SyncHelper.full(p);
            SyncHelper.appearance(p);
        });
    }

    /** One whole meditation and scene, photographed. */
    private static void scene(String suffix, boolean everything) {
        after(10, () -> mc().setScreen(null)); // A new world may still be showing the class selection.
        input(20, JinzenInputC2S.START);
        shoot(14, "sentado-frente" + suffix);
        if (everything) {
            shoot(30, "respirando" + suffix);
            shoot(36, "respirando-fim" + suffix);
        }
        sceneShot(18, "silencio" + suffix);
        if (everything) sceneShot(36, "fenda" + suffix);
        sceneShot(43, "fenda-aberta" + suffix);
        sceneShot(51, "queda-inicio" + suffix);
        sceneShot(68, "queda-meio" + suffix);
        sceneShot(86, "queda-fim" + suffix);
        sceneShot(112, "chegada" + suffix);
        sceneShot(126, "cartas-inicio" + suffix);
        sceneShot(131, "cartas-meio" + suffix);
        sceneShot(141, "cartas-fim" + suffix);
        STEPS.add(new Step(0, () -> mc().screen instanceof FirstZanpakutoScreen, () -> {}));
        shoot(20, "tela-de-escolha" + suffix);
        after(2, () -> mc().setScreen(null));
    }

    private static void spawnOther(int delay, double z) {
        after(delay, () -> {
            var level = mc().level;
            if (other == null) {
                other = new RemotePlayer(level, new GameProfile(new UUID(7, 7), "Outro"));
                other.setId(700700);
                var look = PlayerCapability.get(mc().player).orElseThrow(IllegalStateException::new).getAppearance().save();
                var data = PlayerCapability.get(other).orElseThrow(IllegalStateException::new);
                data.initializeShinigami();
                data.getAppearance().load(look);
                data.getStatus().setShownMeditating(true);
                other.moveTo(.5, -60, z, 180F, 0F);
                level.addPlayer(other.getId(), other);
            }
            other.moveTo(.5, -60, z, 180F, 0F);
            other.setOnGround(true);
            other.yBodyRot = other.yBodyRotO = other.yHeadRot = other.yHeadRotO = 180F;
        });
    }

    private static void otherHolds(int delay, Item item, boolean armored) {
        after(delay, () -> {
            other.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item == null ? ItemStack.EMPTY : new ItemStack(item));
            other.setItemSlot(EquipmentSlot.HEAD, new ItemStack(armored ? Items.IRON_HELMET : Items.AIR));
            other.setItemSlot(EquipmentSlot.CHEST, new ItemStack(armored ? Items.IRON_CHESTPLATE : Items.AIR));
            other.setItemSlot(EquipmentSlot.LEGS, new ItemStack(armored ? Items.DIAMOND_LEGGINGS : Items.AIR));
            other.setItemSlot(EquipmentSlot.FEET, new ItemStack(armored ? Items.DIAMOND_BOOTS : Items.AIR));
        });
    }

    private static void look(int delay, float yaw, float pitch) {
        server(delay, p -> p.connection.teleport(.5, -60, .5, yaw, pitch));
    }

    private static void script() {
        server(20, JinzenQaBootstrap::prepare);
        after(60, () -> {});
        scene("", true);

        // Cancelled: the legs and arms come back.
        input(20, JinzenInputC2S.START);
        input(30, JinzenInputC2S.STOP);
        after(20, () -> mc().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        shoot(10, "pose-restaurada");
        after(2, () -> mc().options.setCameraType(CameraType.FIRST_PERSON));

        slim(5, true);
        after(30, () -> {});
        scene("-slim", false);
        slim(5, false);

        // Reduced motion: no camera, twenty ticks of dark.
        after(5, () -> ClientVisualConfig.REDUCE_MOTION.set(true));
        input(20, JinzenInputC2S.START);
        shoot(30, "movimento-reduzido-meditando");
        sceneShot(8, "movimento-reduzido-escurecendo");
        STEPS.add(new Step(0, () -> mc().screen instanceof FirstZanpakutoScreen, () -> {}));
        after(5, () -> { mc().setScreen(null); ClientVisualConfig.REDUCE_MOTION.set(false); });

        // Another player, seen from outside.
        hold(10, null);
        look(5, 0F, 24F);
        spawnOther(10, 3.0);
        otherHolds(2, ModItems.ASAUCHI.get(), false);
        shoot(30, "outro-perto");
        otherHolds(2, null, false);
        shoot(10, "outro-sem-espada");
        otherHolds(2, ModItems.ASAUCHI.get(), true);
        shoot(10, "outro-armadura");
        otherHolds(2, ModItems.BENIHIME.get(), false);
        shoot(10, "outro-benihime");
        otherHolds(2, ModItems.SENBONZAKURA.get(), false);
        shoot(10, "outro-senbonzakura");
        after(2, () -> PlayerCapability.get(other).orElseThrow(IllegalStateException::new).getAppearance().setSlim(true));
        shoot(10, "outro-slim");
        after(2, () -> other.moveTo(.5, -60, 3.0, 110F, 0F));
        after(1, () -> other.yBodyRot = other.yBodyRotO = other.yHeadRot = 110F);
        after(1, () -> PlayerCapability.get(other).orElseThrow(IllegalStateException::new).getStatus().setShownMeditating(false));
        after(10, () -> PlayerCapability.get(other).orElseThrow(IllegalStateException::new).getStatus().setShownMeditating(true));
        shoot(20, "outro-lado");
        look(2, 0F, 3F);
        spawnOther(5, 24.5);
        shoot(30, "outro-24-blocos");
        after(2, () -> mc().level.removeEntity(other.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED));

        // The two corrected sealed swords in hand.
        look(5, 0F, 8F);
        for (var sword : new String[]{"benihime", "senbonzakura"}) {
            hold(10, "benihime".equals(sword) ? ModItems.BENIHIME.get() : ModItems.SENBONZAKURA.get());
            shoot(30, "mao-" + sword);
            after(2, () -> mc().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            shoot(10, "mao-3p-" + sword);
            after(2, () -> mc().options.setCameraType(CameraType.FIRST_PERSON));
        }
        after(20, () -> {
            com.mojang.logging.LogUtils.getLogger().info("Jinzen QA complete: {}", evidence);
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
            script();
        }
        if (++ticks > 6000) throw new IllegalStateException("Jinzen QA timeout");
        var step = STEPS.peek();
        if (step == null) return;
        if (step.delay() > 0) {
            STEPS.poll();
            STEPS.addFirst(new Step(step.delay() - 1, step.ready(), step.run()));
        } else if (step.ready().getAsBoolean() || ++waited > 300) {
            if (waited > 300) com.mojang.logging.LogUtils.getLogger().warn("Jinzen QA gave up waiting before shot {}", shot + 1);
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
        } catch (Exception error) { throw new IllegalStateException("Jinzen QA capture", error); }
    }
}
