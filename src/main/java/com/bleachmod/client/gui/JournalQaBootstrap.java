package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

/**
 * Opt-in real-client capture of the mission line (M14-05) and the four story bosses. Scripted by client ticks: the
 * three sub-tabs at 1920x1080 and GUI scale 4 as in the approved
 * pictures (difficulty, history, branch, dragged map, reward, "talk to", both swords, no sword, orders), English and
 * a 1280x720 scale 2 frame. Only creates new development saves.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class JournalQaBootstrap {
    private static final String PREFIX = "Journal-QA-";
    private static boolean created;
    private static int ticks;
    private static int next = 30;
    private static int step;
    private static String capture;
    private static int frames;
    private static File evidence;

    private JournalQaBootstrap() {}

    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production
                && Boolean.getBoolean("bleachmod.journalQa")
                && Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize()
                .toString().replace('\\', '/').endsWith("/run/journal-qa");
    }

    private static ServerPlayer serverPlayer(Minecraft mc) {
        return mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
    }

    private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> task) {
        mc.getSingleplayerServer().execute(() -> task.accept(serverPlayer(mc)));
    }

    private record Step(int delay, java.util.function.Consumer<Minecraft> action) {}
    private static List<Step> steps;

    private static void journal(Minecraft mc, String action) {
        if (mc.screen instanceof JournalScreen screen) screen.onAction(action);
        else com.mojang.logging.LogUtils.getLogger().info("Journal QA: no journal open for action {}", action);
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
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            var settings = new LevelSettings(name, GameType.SURVIVAL, false, net.minecraft.world.Difficulty.EASY,
                    true, rules, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(102926, false, false),
                    registry -> registry.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
                            .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
        }
        if (mc.player == null || !mc.hasSingleplayerServer()
                || !mc.getSingleplayerServer().getWorldData().getLevelName().startsWith(PREFIX)) return;
        ticks++;
        if (ticks > 4000) finish("timeout");
        // A slow renderer runs several ticks per frame: no step runs until the last one was drawn and captured.
        if (ticks < next || capture != null || frames < 3) return;
        frames = 0;
        if (steps == null) steps = steps();
        if (step >= steps.size()) finish("complete");
        else {
            var current = steps.get(step++);
            next = ticks + current.delay;
            current.action.accept(mc);
        }
    }

    private static List<Step> steps() {
        List<Step> list = new java.util.ArrayList<>();
        list.add(new Step(10, JournalQaBootstrap::setup));
        for (int i = 0; i < 4; i++) list.add(new Step(5, mc -> mc.setScreen(null)));
        // The first opening asks for the difficulty.
        open(list);
        shot(list, "01-difficulty-choice");
        act(list, mc -> journal(mc, "diff:1"));
        open(list);
        shot(list, "02-history-start");
        // Five done, the sixth accepted with its first objective (picture 03).
        data(list, d -> {
            finishAll(d, SUB, 1, 5);
            accept(d, SUB + ":6");
            d.getPlayerQuestData().getProgress(SUB + ":6").setObjectiveProgress(0, 1);
        });
        open(list);
        shot(list, "03-history-current");
        act(list, mc -> hover(mc, 110, 255));
        shot(list, "03b-closed-arc-tooltip");
        act(list, mc -> { hover(mc, 0, 0); clickPoint(mc, SUB + ":7"); });
        shot(list, "03c-click-locked-mission");
        act(list, mc -> key(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT));
        shot(list, "03d-arrow-back");
        wheel(list, "map-wheel", 411, 300, -1, "pan", "03e-wheel-map");
        wheel(list, "arcs-wheel", 100, 300, -4, "arcFirst", "03f-wheel-arcs");
        act(list, mc -> mouseWheel(mc, 100, 300, 4));
        // The arrows of the scroll bar, down to the last arc.
        for (int i = 0; i < 4; i++) act(list, mc -> click(mc, 228, 472));
        act(list, mc -> require(mc, "arcFirst=4 "));
        shot(list, "03g-arcs-scrolled-to-end");
        for (int i = 0; i < 4; i++) act(list, mc -> click(mc, 228, 138));
        act(list, mc -> require(mc, "arcFirst=0 "));
        // The map dragged to the right: it must clip at the canvas and keep the chosen mission.
        act(list, mc -> drag(mc, MAP_X + 60, MAP_Y + 250, MAP_X + 240, MAP_Y + 250));
        shot(list, "04-map-dragged");
        act(list, mc -> drag(mc, MAP_X + 300, MAP_Y + 250, MAP_X + 30, MAP_Y + 250));
        shot(list, "04b-map-dragged-left");
        data(list, d -> d.getPlayerQuestData().completeQuest(SUB + ":6"));
        open(list);
        shot(list, "05-reward-waiting");
        act(list, mc -> journal(mc, "claim"));
        shot(list, "05b-reward-claimed");
        // An NPC mission still to be taken.
        data(list, d -> {
            d.getPlayerQuestData().getProgress(SUB + ":5").claimReward(0);
            d.getPlayerQuestData().getProgress(SUB + ":6").claimReward(0);
            finishAll(d, SUB, 7, 8);
        });
        open(list);
        shot(list, "06-talk-to");
        act(list, mc -> { click(mc, 790, 513); require(mc, "choosing=true"); });
        shot(list, "06b-footer-difficulty-click");
        act(list, mc -> { click(mc, 674, 455); require(mc, "choosing=false"); });
        // Soul Society: three done, Ikkaku accepted, Yumichika and Jirobo open (picture 04).
        data(list, d -> {
            finishAll(d, SUB, 9, 10);
            finishAll(d, SS, 1, 3);
            accept(d, SS + ":4");
        });
        open(list);
        shot(list, "07-branch");
        act(list, mc -> clickPoint(mc, SS + ":6"));
        shot(list, "07a-click-jirobo");
        act(list, mc -> clickPoint(mc, SS + ":7"));
        shot(list, "07b-click-join-locked");
        act(list, mc -> { click(mc, 117, 155); require(mc, "arc=" + SUB + " "); });
        shot(list, "07d-click-arc");
        act(list, mc -> { click(mc, 117, 205); require(mc, "arc=" + SS + " "); });
        act(list, mc -> { click(mc, 460, 113); require(mc, "tab=ZANPAKUTO"); });
        shot(list, "07e-click-subtab-zanpakuto");
        act(list, mc -> { click(mc, 757, 113); require(mc, "tab=ORDERS"); });
        shot(list, "07f-click-subtab-orders");
        act(list, mc -> { click(mc, 162, 113); require(mc, "tab=HISTORY"); });
        act(list, mc -> journal(mc, "diff_open"));
        shot(list, "07c-difficulty-again");
        act(list, mc -> journal(mc, "diff_close"));
        // Both swords with the voice heard (pictures 05 and 06).
        sword(list, CharacterData.SENBONZAKURA, "08-senbonzakura");
        act(list, mc -> clickPoint(mc, "zanpakuto_senbonzakura:1"));
        shot(list, "08c-click-sword-mission");
        sword(list, CharacterData.BENIHIME, "09-benihime");
        act(list, mc -> { click(mc, 551, 178); require(mc, "tab=ZANPAKUTO"); });
        shot(list, "09b-other-sword");
        // A sword without a story, then no sword at all (picture 07).
        data(list, d -> {
            d.getPlayerQuestData().getProgress("zanpakuto_senbonzakura:1").setStatus(QuestStatus.NOT_STARTED);
            d.getCharacter().bindZanpakuto(CharacterData.RYUJIN);
        });
        open(list);
        act(list, mc -> journal(mc, "sub:1"));
        shot(list, "10-sword-without-story");
        data(list, d -> {
            d.getCharacter().initializeShinigami();
            d.getCharacter().setFirstZanpakutoChosen(false);
            for (String sword : List.of("senbonzakura", "benihime"))
                for (int i = 1; i <= 2; i++) if (d.getPlayerQuestData().getProgress("zanpakuto_" + sword + ":" + i) != null)
                    d.getPlayerQuestData().getProgress("zanpakuto_" + sword + ":" + i).setStatus(QuestStatus.NOT_STARTED);
        });
        open(list);
        act(list, mc -> journal(mc, "sub:1"));
        shot(list, "11-no-sword");
        act(list, mc -> journal(mc, "see_mission"));
        shot(list, "11b-see-mission");
        // Orders: fixtures are fed straight into the client state.
        orders(list, true, 0, "12-orders-empty");
        orders(list, true, 4, "13-orders-cards");
        act(list, mc -> journal(mc, "row:1"));
        shot(list, "13b-orders-offer");
        act(list, mc -> journal(mc, "row:2"));
        shot(list, "13c-orders-claimable");
        act(list, mc -> com.bleachmod.client.gui.JournalScreen.postNotice(
                net.minecraft.network.chat.Component.translatable("message.bleachmod.mission_difficulty.mission_accepted")));
        shot(list, "13d-orders-notice");
        orders(list, true, -1, "13e-orders-chain");
        orders(list, false, 4, "13f-orders-relay");
        // Before the first story mission there is nobody to send orders.
        data(list, d -> d.getPlayerQuestData().getProgress(SUB + ":1").setStatus(QuestStatus.NOT_STARTED));
        orders(list, false, 0, "13g-orders-none");
        data(list, d -> d.getPlayerQuestData().getProgress(SUB + ":1").setStatus(QuestStatus.SUCCESS));
        act(list, mc -> { mc.options.guiScale().set(2); mc.getWindow().setWindowed(1280, 720); mc.resizeDisplay(); });
        list.add(new Step(20, mc -> mc.resizeDisplay()));
        data(list, d -> d.getCharacter().bindZanpakuto(CharacterData.SENBONZAKURA));
        open(list);
        shot(list, "14-1280x720-history");
        act(list, mc -> { mc.options.guiScale().set(4); mc.getWindow().setWindowed(1920, 1080); mc.resizeDisplay(); });
        list.add(new Step(20, mc -> mc.resizeDisplay()));
        // English must fit too.
        list.add(new Step(200, mc -> {
            mc.setScreen(null);
            mc.getLanguageManager().setSelected("en_us");
            mc.options.languageCode = "en_us";
            mc.reloadResourcePacks();
        }));
        open(list);
        shot(list, "15-english-history");
        act(list, mc -> { journal(mc, "sub:1"); });
        shot(list, "15b-english-no-sword");
        orders(list, true, -1, "15c-english-orders");
        list.add(new Step(20, mc -> {
            mc.options.languageCode = "pt_br";
            mc.getLanguageManager().setSelected("pt_br");
            mc.options.save();
        }));
        return list;
    }

    private static final String SUB = "shinigami_substitute", SS = "shinigami_soul_society";
    private static final int MAP_X = 242, MAP_Y = 130;

    private static void act(List<Step> list, java.util.function.Consumer<Minecraft> action) { list.add(new Step(8, action)); }

    private static void shot(List<Step> list, String name) {
        list.add(new Step(12, mc -> {}));
        list.add(new Step(4, mc -> capture = name));
    }

    private static void open(List<Step> list) { list.add(new Step(10, mc -> mc.setScreen(new JournalScreen()))); }

    /** Changes the server's data and syncs it, with the journal closed. */
    private static void data(List<Step> list, java.util.function.Consumer<PlayerData> change) {
        list.add(new Step(20, mc -> {
            mc.setScreen(null);
            server(mc, player -> PlayerCapability.get(player).ifPresent(d -> {
                change.accept(d);
                SyncHelper.full(player);
                SyncHelper.progression(player);
            }));
        }));
    }

    private static void sword(List<Step> list, String identity, String name) {
        data(list, d -> {
            d.getCharacter().bindZanpakuto(identity);
            d.getCharacter().setFirstZanpakutoChosen(true);
            accept(d, "zanpakuto_" + identity + ":1");
            d.getPlayerQuestData().completeQuest("zanpakuto_" + identity + ":1");
            accept(d, "zanpakuto_" + identity + ":2");
            d.getPlayerQuestData().getProgress("zanpakuto_" + identity + ":2").setObjectiveProgress(0, 1);
        });
        open(list);
        act(list, mc -> journal(mc, "sub:1"));
        shot(list, name);
    }

    private static void orders(List<Step> list, boolean ownDevice, int count, String name) {
        list.add(new Step(12, mc -> openOrders(mc, orderFixtures(mc, ownDevice, count))));
        shot(list, name);
    }

    private static void accept(PlayerData data, String key) {
        data.getPlayerQuestData().acceptQuest(key, QuestRegistry.getQuest(key));
    }

    /** Completes missions first..last of a saga; the rewards of all but the fifth are taken. */
    private static void finishAll(PlayerData data, String saga, int first, int last) {
        for (int i = first; i <= last; i++) {
            String key = saga + ":" + i;
            accept(data, key);
            data.getPlayerQuestData().completeQuest(key);
            var progress = data.getPlayerQuestData().getProgress(key);
            progress.markStarterAsauchiGranted();
            for (int reward = 0; reward < QuestRegistry.getQuest(key).getRewards().size(); reward++) progress.claimReward(reward);
        }
    }

    // ---- input, in the art pixels of the layout ----

    private static JournalScreen open(Minecraft mc) {
        if (mc.screen instanceof JournalScreen screen) return screen;
        throw new IllegalStateException("Journal QA: the journal is not open");
    }

    private static void require(Minecraft mc, String expected) {
        String state = open(mc).qaState() + " ";
        com.mojang.logging.LogUtils.getLogger().info("Journal QA check {}: {}", expected, state);
        if (!state.contains(expected)) throw new IllegalStateException("Journal QA: expected " + expected + " in " + state);
    }

    /** Clicks a mission point where the screen draws it and requires the choice to move there. */
    private static void clickPoint(Minecraft mc, String key) {
        var screen = open(mc);
        int[] at = screen.qaPoint(key);
        if (at == null || key.equals(screen.qaSelected()))
            throw new IllegalStateException("Journal QA: cannot click " + key + " in " + screen.qaState());
        com.mojang.logging.LogUtils.getLogger().info("Journal QA click {} at {},{} while {}", key, at[0], at[1], screen.qaSelected());
        click(mc, at[0], at[1]);
        require(mc, "selected=" + key + " ");
    }

    private static void mouseWheel(Minecraft mc, int artX, int artY, int notches) {
        double[] at = screen(mc, artX, artY);
        var screen = open(mc);
        for (int i = 0; i < Math.abs(notches); i++) screen.mouseScrolled(at[0], at[1], Math.signum(notches));
    }

    /** Turns the wheel over a place and requires {@code field} of the screen's state to change. */
    private static void wheel(List<Step> list, String label, int artX, int artY, int notches, String field, String name) {
        act(list, mc -> {
            String before = value(open(mc).qaState(), field);
            mouseWheel(mc, artX, artY, notches);
            String after = value(open(mc).qaState(), field);
            com.mojang.logging.LogUtils.getLogger().info("Journal QA {}: {} {} -> {}", label, field, before, after);
            if (before.equals(after)) throw new IllegalStateException("Journal QA: the wheel did nothing (" + label + ")");
        });
        shot(list, name);
    }

    private static String value(String state, String field) {
        int from = state.indexOf(field + "=") + field.length() + 1;
        return state.substring(from, state.indexOf(' ', from));
    }

    private static double[] screen(Minecraft mc, int artX, int artY) {
        var placement = com.bleachmod.client.gui.layout.LayoutGeometry.place(
                com.bleachmod.client.gui.layout.GuiLayouts.get("journal"),
                mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        return new double[] {placement.toScreenX(artX), placement.toScreenY(artY)};
    }

    private static void click(Minecraft mc, int x, int y) {
        double[] at = screen(mc, x, y);
        if (mc.screen == null) return;
        mc.screen.mouseClicked(at[0], at[1], 0);
        mc.screen.mouseReleased(at[0], at[1], 0);
    }

    private static void drag(Minecraft mc, int x, int y, int toX, int toY) {
        double[] from = screen(mc, x, y), to = screen(mc, toX, toY);
        if (mc.screen == null) return;
        mc.screen.mouseClicked(from[0], from[1], 0);
        mc.screen.mouseDragged(to[0], to[1], 0, to[0] - from[0], to[1] - from[1]);
        mc.screen.mouseReleased(to[0], to[1], 0);
    }

    private static void key(Minecraft mc, int key) {
        if (mc.screen != null) mc.screen.keyPressed(key, 0, 0);
    }

    /** The window of a virtual display never has focus, so the system cursor cannot be moved. */
    private static void hover(Minecraft mc, int artX, int artY) {
        double[] at = screen(mc, artX, artY);
        double scale = mc.getWindow().getGuiScale();
        try {
            for (var axis : java.util.Map.of("xpos", at[0] * scale, "ypos", at[1] * scale).entrySet()) {
                var field = net.minecraft.client.MouseHandler.class.getDeclaredField(axis.getKey());
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, axis.getValue());
            }
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Journal QA mouse", error); }
    }

    private static void openOrders(Minecraft mc, net.minecraft.nbt.CompoundTag fixtures) {
        mc.setScreen(null);
        com.bleachmod.client.order.ClientOrderState.replace(fixtures);
        JournalScreen.openOnOrders();
    }

    /** {@code count} of the four tag fixtures; -1 is a lone plus rescue with a half-eaten chain. */
    private static net.minecraft.nbt.CompoundTag orderFixtures(Minecraft mc, boolean ownDevice, int count) {
        var data = new com.bleachmod.common.order.OrderData();
        data.ownDevice = ownDevice;
        long now = mc.level.getGameTime();
        if (count < 0) {
            var o = fixture(mc, data, "plus_rescue", com.bleachmod.common.order.OrderState.ACTIVE, -90, 40, 0);
            o.arrived = false;
            o.plusChainTicks = 1300;
            data.report.put("purification", 14);
            data.report.put("plus_rescue", 6);
            data.report.put("pack", 4);
            data.report.put("fleeing", 2);
            data.report.put("resolved", 1);
        } else if (count > 0) {
            fixture(mc, data, "fleeing", com.bleachmod.common.order.OrderState.ACTIVE, 90, -110, now + 1800);
            fixture(mc, data, "plus_rescue", com.bleachmod.common.order.OrderState.OFFERED, -60, 30, now + 800);
            var claim = fixture(mc, data, "purification", com.bleachmod.common.order.OrderState.CLAIMABLE, 0, 70, 0);
            claim.spAward = 25;
            claim.fragmentAward = 1;
            fixture(mc, data, "pack", com.bleachmod.common.order.OrderState.MISSED, -120, -50, now);
            data.report.put("purification", 3);
            data.report.put("plus_rescue", 2);
            data.requestReadyAt = now + 3200;
        }
        return data.save();
    }

    private static com.bleachmod.common.order.OrderInstance fixture(Minecraft mc, com.bleachmod.common.order.OrderData data,
            String typeId, com.bleachmod.common.order.OrderState state, int dx, int dz, long expiresAt) {
        var o = new com.bleachmod.common.order.OrderInstance();
        o.type = com.bleachmod.common.order.OrderType.fromId(typeId);
        o.templateId = typeId + "_01";
        o.state = state;
        o.center = mc.player.blockPosition().offset(dx, 0, dz);
        o.expiresAt = expiresAt;
        o.arrivalDayTime = 5667;
        data.add(o);
        return o;
    }

    private static void setup(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        mc.options.guiScale().set(4);
        mc.resizeDisplay();
        mc.getTutorial().stop();
        mc.setScreen(null);
        server(mc, player -> {
            var level = player.serverLevel();
            level.setDayTime(6000);
            level.setWeatherParameters(6000, 0, false, false);
            PlayerCapability.get(player).ifPresent(data -> {
                data.initializeShinigami();
                data.getStatus().setHasCreatedCharacter(true);
                SyncHelper.full(player);
                SyncHelper.progression(player);
            });
            player.setInvulnerable(true);
        });
    }

    private static void finish(String why) {
        com.mojang.logging.LogUtils.getLogger().info("Journal QA {}: {}", why, evidence);
        Minecraft.getInstance().stop();
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled()) return;
        frames++;
        if (capture == null || evidence == null) return;
        var mc = Minecraft.getInstance();
        String name = capture + ".png";
        capture = null;
        try {
            Files.createDirectories(evidence.toPath());
            Screenshot.grab(evidence, name, mc.getMainRenderTarget(), message -> {});
        } catch (Exception error) { throw new IllegalStateException("Journal QA capture", error); }
    }
}
