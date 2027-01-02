package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.cinematic.FirstZanpakutoSceneClient;
import com.bleachmod.client.hud.JinzenHud;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.c2s.JinzenInputC2S;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.common.visual.FirstZanpakutoTimeline;
import com.bleachmod.init.ModItems;
import com.bleachmod.client.model.JinzenSeat;
import com.bleachmod.common.visual.FirstZanpakutoTimeline.Phase;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.lwjgl.glfw.GLFW;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Opt-in real-client checks of the first Zanpakuto scene: skipping, interruptions, walls, noise clicks, frame cost and
 * reduced motion. Every case logs PASS or FAIL lines and takes pictures. Only creates new development saves.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class JinzenCaseQaBootstrap {
    private static final String PREFIX = "Jinzen-Case-";
    /** Each step is polled once per client tick until it answers true. */
    private static final ArrayDeque<BooleanSupplier> STEPS = new ArrayDeque<>();
    private static boolean created, scripted, hudHidden;
    private static int ticks, shot, passes, fails;
    private static String capture, worldName;
    private static File evidence;
    // Camera watch: every rendered frame with the scene camera out.
    private static int cameraFrames, insideFrames;
    private static final EnumSet<Phase> phases = EnumSet.noneOf(Phase.class);
    private static int[] limeFound;
    private static int thinning, leaked;
    // Frame cost.
    private static String timing;
    private static long lastFrame, frameNanos;
    private static int frames;

    private JinzenCaseQaBootstrap() {}

    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production && Boolean.getBoolean("bleachmod.jinzenCases")
                && Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize()
                .toString().replace('\\', '/').endsWith("/run/jinzen-qa");
    }

    private static Minecraft mc() { return Minecraft.getInstance(); }

    private static void log(String line) { com.mojang.logging.LogUtils.getLogger().info("CASE {}", line); }

    // ---- Steps ----

    private static void run(Runnable run) { STEPS.add(() -> { run.run(); return true; }); }

    private static void pause(int count) {
        int[] left = {count};
        STEPS.add(() -> --left[0] <= 0);
    }

    private static void await(String what, BooleanSupplier condition, int limit) {
        int[] waited = {0};
        STEPS.add(() -> {
            if (condition.getAsBoolean()) return true;
            if (++waited[0] < limit) return false;
            fails++;
            log("FAIL gave up waiting for " + what + " (screen " + screenName() + ")");
            return true;
        });
    }

    private static void check(String name, BooleanSupplier condition) {
        pause(4); // Let a frame draw the HUD again after a screen change (software rendering is slow).
        run(() -> {
            boolean ok = condition.getAsBoolean();
            if (ok) passes++; else fails++;
            log((ok ? "PASS " : "FAIL ") + name + (ok ? "" : " [screen " + screenName() + ", camera " + mc().options.getCameraType()
                    + ", out " + FirstZanpakutoSceneClient.cameraOut() + ", hudHidden " + hudHidden + "]"));
        });
    }

    private static void picture(String name) {
        run(() -> {
            StoryToastManager.clear();
            mc().gui.getChat().clearMessages(true);
            capture = String.format("%02d-%s", ++shot, name);
        });
        pause(2);
    }

    /** Runs on the server thread and waits for it. */
    private static void server(Consumer<ServerPlayer> work) {
        CompletableFuture<?>[] job = {null};
        STEPS.add(() -> {
            var server = mc().getSingleplayerServer();
            var id = mc().player.getUUID();
            if (job[0] == null) job[0] = server.submit(() -> work.accept(server.getPlayerList().getPlayer(id)));
            if (!job[0].isDone()) return false;
            job[0].join();
            return true;
        });
    }

    private static PlayerData data(ServerPlayer p) { return PlayerCapability.get(p).orElseThrow(IllegalStateException::new); }

    private static String screenName() { return mc().screen == null ? "none" : mc().screen.getClass().getSimpleName(); }

    private static FirstZanpakutoSceneScreen scene() { return mc().screen instanceof FirstZanpakutoSceneScreen s ? s : null; }

    private static boolean choiceScreen() { return mc().screen instanceof FirstZanpakutoScreen; }

    private static boolean restored(CameraType type) {
        return !FirstZanpakutoSceneClient.cameraOut() && mc().options.getCameraType() == type && scene() == null && !hudHidden;
    }

    private static void start() { run(() -> NetworkHandler.sendToServer(new JinzenInputC2S(JinzenInputC2S.START))); }

    /** Starts a plain meditation and waits for the scene to reach the tick. */
    private static void toScene(float tick) {
        run(() -> mc().setScreen(null));
        pause(5);
        start();
        await("scene tick " + tick, () -> scene() != null && scene().time(0) >= tick, 300);
    }

    private static void key(int key) {
        run(() -> {
            long window = mc().getWindow().getWindow();
            mc().keyboardHandler.keyPress(window, key, 0, GLFW.GLFW_PRESS, 0);
            mc().keyboardHandler.keyPress(window, key, 0, GLFW.GLFW_RELEASE, 0);
        });
    }

    private static void click() {
        Method press = ObfuscationReflectionHelper.findMethod(MouseHandler.class, "m_91530_", long.class, int.class, int.class, int.class);
        try {
            long window = mc().getWindow().getWindow();
            press.invoke(mc().mouseHandler, window, 0, GLFW.GLFW_PRESS, 0);
            press.invoke(mc().mouseHandler, window, 0, GLFW.GLFW_RELEASE, 0);
        } catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
    }

    /** Answers a "load anyway?" question of the game, if one shows up on the way back in. */
    private static boolean confirmed() {
        if (mc().screen instanceof net.minecraft.client.gui.screens.ConfirmScreen confirm) {
            log("c rejoin: answering " + confirm.getTitle().getString());
            confirm.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).findFirst()
                    .ifPresent(button -> ((net.minecraft.client.gui.components.Button) button).onPress());
        }
        return true;
    }

    private static boolean cramped() {
        try {
            var f = FirstZanpakutoSceneClient.class.getDeclaredField("cramped");
            f.setAccessible(true);
            return f.getBoolean(null);
        } catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
    }

    private static long hud(String field) {
        try {
            var f = JinzenHud.class.getDeclaredField(field);
            f.setAccessible(true);
            return ((Number) f.get(null)).longValue();
        } catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
    }

    /** The choice is still pending on the server and can be opened again. */
    private static void pendingAndReopens(String name) {
        boolean[] pending = {false};
        server(p -> pending[0] = FirstZanpakutoChoice.isPending(data(p)) && FirstZanpakutoChoice.openInnerWorld(p));
        await(name + " reopen", JinzenCaseQaBootstrap::choiceScreen, 60);
        check(name + ": choice pending and reopens", () -> pending[0] && choiceScreen());
        run(() -> mc().setScreen(null));
    }

    private static void prepare(ServerPlayer player) {
        var data = data(player);
        data.initializeShinigami();
        data.getPlayerQuestData().completeQuest(FirstZanpakutoChoice.OPENING_QUEST);
        data.getCharacter().setInnerWorldAwakened(true);
        QuestRegistry.loadAll(player.server);
        SyncHelper.questRegistry(player);
        SyncHelper.full(player);
        SyncHelper.appearance(player);
        player.serverLevel().setDayTime(6000);
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, new ItemStack(ModItems.ASAUCHI.get()));
        home(player);
    }

    /** After the change the new player entity must be on its feet. */
    private static void standing(String name) {
        pause(20);
        check(name + ": standing", () -> mc().player != null && JinzenSeat.amount(mc().player, 0) == 0);
    }

    private static void home(ServerPlayer player) {
        player.teleportTo(player.server.overworld(), .5, -60, .5, 0F, 8F);
    }

    private static void heal(ServerPlayer player) { player.setHealth(player.getMaxHealth()); }

    private static void fill(ServerPlayer player, int x0, int y0, int z0, int x1, int y1, int z1, boolean stone) {
        for (var pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1))
            player.server.overworld().setBlockAndUpdate(pos, (stone ? Blocks.LIME_CONCRETE : Blocks.AIR).defaultBlockState());
    }

    // ---- Cases ----

    private static void script() {
        server(JinzenCaseQaBootstrap::prepare);
        pause(60);
        run(() -> {
            mc().setScreen(null);
            ClientVisualConfig.REDUCE_MOTION.set(false);
            ClientVisualConfig.ZANPAKUTO_SCENE_SEEN.set(false);
        });
        skipping();
        damage();
        leaving();
        otherReturns();
        walls();
        noises();
        cost();
        reduced();
        run(() -> {
            log("DONE " + passes + " PASS, " + fails + " FAIL; evidence " + evidence);
            mc().stop();
        });
    }

    private static void skipping() {
        toScene(12);
        key(GLFW.GLFW_KEY_SPACE);
        pause(3);
        check("a first time: Space does not skip", () -> scene() != null && scene().time(0) < 40);
        key(GLFW.GLFW_KEY_ESCAPE);
        pause(3);
        check("a first time: Esc does not skip", () -> scene() != null && scene().time(0) < 40);
        picture("a-primeira-vez-sem-pular");
        await("end of first scene", JinzenCaseQaBootstrap::choiceScreen, 200);
        check("a first time: ends on the choice screen and is marked seen",
                () -> choiceScreen() && ClientVisualConfig.ZANPAKUTO_SCENE_SEEN.get() && !FirstZanpakutoSceneClient.cameraOut());
        for (int k : new int[]{GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_ESCAPE}) {
            String name = k == GLFW.GLFW_KEY_SPACE ? "Space" : "Esc";
            run(() -> mc().setScreen(null));
            toScene(12);
            key(k);
            pause(3);
            check("a second time: " + name + " skips to the choice screen", () -> choiceScreen() && restored(CameraType.FIRST_PERSON));
            picture("a-pulou-" + name.toLowerCase(Locale.ROOT));
        }
        run(() -> mc().setScreen(null));
    }

    private static void damage() {
        // During the meditation itself, with a third-person view to restore.
        run(() -> mc().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        start();
        pause(25);
        check("b meditation: camera is out", FirstZanpakutoSceneClient::cameraOut);
        server(p -> p.hurt(p.damageSources().generic(), 2));
        pause(10);
        check("b damage in meditation: ends, camera and HUD back",
                () -> !JinzenHud.active() && restored(CameraType.THIRD_PERSON_FRONT) && mc().screen == null);
        picture("b-dano-meditando");
        server(p -> {
            heal(p);
            if (!FirstZanpakutoChoice.isPending(data(p))) throw new IllegalStateException("choice lost");
        });
        run(() -> mc().options.setCameraType(CameraType.FIRST_PERSON));
        pause(130);
        for (var at : new Object[][]{{"SILENCE", 8F}, {"FALL", 60F}}) {
            String phase = (String) at[0];
            toScene((Float) at[1]);
            int[] hit = {-1, -1};
            int[] clock = {0};
            float[] when = {0};
            server(p -> p.hurt(p.damageSources().generic(), 2));
            STEPS.add(() -> {
                clock[0]++;
                if (hit[0] < 0 && mc().player.getHealth() < mc().player.getMaxHealth()) {
                    hit[0] = clock[0];
                    when[0] = scene() == null ? -1 : scene().time(0);
                }
                if (scene() != null && clock[0] < 60) return false;
                hit[1] = clock[0];
                return true;
            });
            run(() -> log("b " + phase + ": hit at scene tick " + when[0] + ", closed " + (hit[1] - hit[0]) + " ticks after"));
            check("b damage in " + phase + ": closes in about 4 ticks", () -> hit[0] > 0 && hit[1] - hit[0] >= 3 && hit[1] - hit[0] <= 5);
            pause(3);
            check("b damage in " + phase + ": camera, HUD and controls back", () -> restored(CameraType.FIRST_PERSON) && mc().screen == null);
            picture("b-dano-" + phase.toLowerCase(Locale.ROOT));
            server(JinzenCaseQaBootstrap::heal);
            pendingAndReopens("b damage in " + phase);
            pause(130);
        }
    }

    private static void leaving() {
        run(() -> mc().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        toScene(10);
        server(ServerPlayer::kill);
        await("death screen", () -> mc().screen instanceof DeathScreen, 60);
        check("c death: scene closed, camera type back", () -> !FirstZanpakutoSceneClient.cameraOut()
                && mc().options.getCameraType() == CameraType.THIRD_PERSON_FRONT);
        picture("c-morte");
        run(() -> { mc().player.respawn(); mc().setScreen(null); });
        await("respawn", () -> mc().player != null && mc().player.isAlive() && mc().screen == null, 200);
        pause(20);
        check("c death: after respawn nothing is stuck", () -> restored(CameraType.THIRD_PERSON_FRONT) && mc().screen == null);
        server(p -> { home(p); SyncHelper.full(p); });
        standing("c respawn");
        picture("c-renasceu-de-pe");
        pendingAndReopens("c death");
        pause(130);

        toScene(10);
        server(p -> p.teleportTo(p.server.getLevel(Level.NETHER), .5, 130, .5, 0F, 0F));
        await("nether", () -> mc().level != null && mc().level.dimension() == Level.NETHER && mc().screen == null, 400);
        pause(10);
        check("c dimension change: camera, HUD and controls back", () -> restored(CameraType.THIRD_PERSON_FRONT) && mc().screen == null);
        standing("c dimension change");
        picture("c-dimensao");
        server(p -> { heal(p); home(p); });
        await("overworld", () -> mc().level != null && mc().level.dimension() == Level.OVERWORLD && mc().screen == null, 400);
        pause(20);
        server(p -> { heal(p); SyncHelper.full(p); });
        pendingAndReopens("c dimension change");
        pause(130);

        toScene(50);
        run(() -> {
            mc().level.disconnect();
            mc().clearLevel(new GenericDirtMessageScreen(Component.translatable("menu.savingLevel")));
            mc().setScreen(new TitleScreen());
        });
        pause(20);
        check("c leaving the world: title screen, camera type back, no scene", () -> mc().screen instanceof TitleScreen
                && !FirstZanpakutoSceneClient.cameraOut() && mc().options.getCameraType() == CameraType.THIRD_PERSON_FRONT);
        picture("c-saiu-do-mundo");
        run(() -> mc().createWorldOpenFlows().loadLevel(mc().screen, worldName));
        await("rejoin", () -> confirmed() && mc().player != null && mc().level != null && mc().getSingleplayerServer() != null
                && mc().getSingleplayerServer().getPlayerList().getPlayer(mc().player.getUUID()) != null, 600);
        pause(80);
        run(() -> mc().setScreen(null));
        pause(5);
        check("c rejoin: camera, HUD and controls normal", () -> restored(CameraType.THIRD_PERSON_FRONT) && mc().screen == null);
        standing("c rejoin");
        picture("c-voltou");
        server(p -> { home(p); SyncHelper.full(p); });
        pendingAndReopens("c rejoin");
        run(() -> mc().options.setCameraType(CameraType.FIRST_PERSON));
    }

    /** Another player leaves the range while seated and comes back standing: a new instance with the same id. */
    private static void otherReturns() {
        RemotePlayer[] other = {null};
        run(() -> other[0] = other(true));
        pause(20);
        check("c other player: seated", () -> JinzenSeat.amount(other[0], 0) >= 1);
        run(() -> {
            mc().level.removeEntity(other[0].getId(), Entity.RemovalReason.DISCARDED);
            other[0] = other(false);
        });
        pause(20);
        check("c other player back in range: standing", () -> JinzenSeat.amount(other[0], 0) == 0);
        run(() -> mc().level.removeEntity(other[0].getId(), Entity.RemovalReason.DISCARDED));
    }

    private static RemotePlayer other(boolean meditating) {
        var other = new RemotePlayer(mc().level, new GameProfile(new UUID(7, 7), "Outro"));
        other.setId(700700);
        PlayerCapability.get(other).orElseThrow(IllegalStateException::new).getStatus().setShownMeditating(meditating);
        other.moveTo(.5, -60, 4.5, 180F, 0F);
        mc().level.addPlayer(other.getId(), other);
        return other;
    }

    private record Place(String name, boolean room, int[]... walls) {}

    private static void walls() {
        // The player sits at block (0, -60, 0) facing +z.
        int[] roof = {-5, -58, -5, 5, -58, 6};
        Place[] places = {
                new Place("colada", false, new int[]{-4, -60, 1, 4, -57, 1}),
                new Place("parede-1-bloco", false, new int[]{-4, -60, 2, 4, -57, 2}),
                new Place("parede-2-blocos", true, new int[]{-4, -60, 3, 4, -57, 3}),
                new Place("teto-baixo", true, roof),
                new Place("canto", false, new int[]{-1, -60, 2, 1, -57, 2}, new int[]{-1, -60, -1, -1, -57, 1},
                        new int[]{1, -60, -1, 1, -57, 1}),
                new Place("fossa-1x1", false, new int[]{-1, -60, 1, 1, -59, 1}, new int[]{-1, -60, -1, 1, -59, -1},
                        new int[]{-1, -60, 0, -1, -59, 0}, new int[]{1, -60, 0, 1, -59, 0})};
        for (var place : places) {
            String name = place.name();
            server(p -> {
                home(p);
                for (int[] w : place.walls()) fill(p, w[0], w[1], w[2], w[3], w[4], w[5], true);
            });
            pause(30);
            run(() -> { mc().setScreen(null); cameraFrames = insideFrames = 0; phases.clear(); });
            boolean[] took = {false};
            start();
            pause(30);
            run(() -> took[0] = FirstZanpakutoSceneClient.cameraOut());
            check("d " + name + ": camera " + (place.room() ? "leaves the eyes" : "stays in the eyes"), () -> took[0] == place.room());
            picture("d-" + name + "-meditando");
            if (name.equals("colada")) {
                lime("d colada meditating (detector control)", true);
            }
            await("scene " + name, () -> scene() != null, 200);
            for (var at : new Object[][]{{12F, "silencio"}, {18F, null}, {32F, "fenda"}, {70F, "queda"}, {110F, null}, {134F, null}}) {
                float tick = (Float) at[0];
                await(name + " tick " + tick, () -> scene() == null || scene().time(0) >= tick, 200);
                if (!place.room()) lime("d " + name + " tick " + (int) tick, false);
                if (at[1] != null) picture("d-" + name + "-" + at[1]);
            }
            await("choice " + name, JinzenCaseQaBootstrap::choiceScreen, 300);
            check("d " + name + ": full scene, silence to cards", () -> phases.containsAll(EnumSet.of(Phase.SILENCE, Phase.SLIT,
                    Phase.FALL, Phase.ARRIVAL, Phase.CARDS)));
            run(() -> log("d " + name + ": " + cameraFrames + " camera frames checked, " + insideFrames + " inside a block"));
            check("d " + name + ": camera never inside a block while the world shows", () -> insideFrames == 0);
            check("d " + name + ": camera back at the end", () -> restored(CameraType.FIRST_PERSON));
            run(() -> mc().setScreen(null));
            server(p -> {
                for (int[] w : place.walls()) fill(p, w[0], w[1], w[2], w[3], w[4], w[5], false);
            });
            pause(10);
        }
        // Damage in a cramped scene: back to the eyes before the veil thins.
        server(p -> { home(p); fill(p, -4, -60, 1, 4, -57, 1, true); });
        pause(30);
        toScene(14);
        boolean[] out = {false};
        run(() -> { out[0] = FirstZanpakutoSceneClient.cameraOut(); thinning = leaked = 0; });
        server(p -> p.hurt(p.damageSources().generic(), 2));
        await("cramped interruption", () -> scene() == null, 60);
        check("d interrupted cramped scene: camera was behind the veil, then no thinning frame with it",
                () -> out[0] && thinning > 0 && leaked == 0);
        pause(10);
        check("d interrupted cramped scene: closed, camera and HUD back", () -> restored(CameraType.FIRST_PERSON) && mc().screen == null);
        server(p -> { heal(p); fill(p, -4, -60, 1, 4, -57, 1, false); });
        pause(130);
    }

    /** Looks for the lime of the walls in the frame on screen. */
    private static void lime(String name, boolean expected) {
        int[] found = {-1};
        run(() -> limeFound = found);
        await("frame of " + name, () -> found[0] >= 0, 40);
        run(() -> {
            boolean ok = expected == found[0] > 50;
            if (ok) passes++; else fails++;
            log((ok ? "PASS " : "FAIL ") + name + ": " + found[0] + " wall pixels");
        });
    }

    private static int countLime() {
        try (var image = Screenshot.takeScreenshot(mc().getMainRenderTarget())) {
            int found = 0;
            for (int x = 0; x < image.getWidth(); x += 3) for (int y = 0; y < image.getHeight(); y += 3) {
                int c = image.getPixelRGBA(x, y), r = c & 255, g = c >> 8 & 255, b = c >> 16 & 255;
                if (g > 120 && g > r + 40 && b < g / 2) found++;
            }
            return found;
        }
    }

    private static void noises() {
        for (boolean right : new boolean[]{false, true}) {
            server(p -> {
                data(p).getCharacter().setInnerWorldAwakened(false);
                SyncHelper.full(p);
                home(p);
            });
            pause(20);
            run(() -> mc().setScreen(null));
            start();
            pause(20);
            check("e focus test: meditating with the camera out", () -> JinzenHud.active() && FirstZanpakutoSceneClient.cameraOut());
            if (!right) {
                run(JinzenCaseQaBootstrap::click);
                pause(10);
                boolean[] awake = {true};
                server(p -> awake[0] = data(p).getCharacter().isInnerWorldAwakened());
                check("e wrong click: concentration breaks, camera and HUD back",
                        () -> !awake[0] && !JinzenHud.active() && restored(CameraType.FIRST_PERSON) && mc().screen == null);
                picture("e-clique-errado");
                continue;
            }
            long[] answered = {Long.MIN_VALUE};
            int[] clicks = {0};
            int[] delay = {0};
            STEPS.add(() -> {
                long until = hud("noiseUntil");
                if (until != Long.MIN_VALUE && until != answered[0] && ++delay[0] >= 3) {
                    answered[0] = until;
                    delay[0] = 0;
                    click();
                    clicks[0]++;
                    log("e answered noise " + clicks[0] + " with the camera " + (FirstZanpakutoSceneClient.cameraOut() ? "out" : "in"));
                }
                return !JinzenHud.active();
            });
            boolean[] awake = {false};
            pause(2);
            server(p -> awake[0] = data(p).getCharacter().isInnerWorldAwakened());
            check("e right clicks: three answers pass and the scene starts", () -> clicks[0] == 3 && awake[0] && scene() != null);
            picture("e-acertou");
            await("choice after the test", JinzenCaseQaBootstrap::choiceScreen, 300);
            check("e right clicks: choice screen at the end", () -> choiceScreen() && restored(CameraType.FIRST_PERSON));
            run(() -> mc().setScreen(null));
        }
    }

    private static void measure(String label, BooleanSupplier until) {
        run(() -> { timing = label; frames = 0; frameNanos = 0; lastFrame = 0; });
        await("end of " + label, until, 400);
        run(() -> {
            log(String.format(Locale.ROOT, "f %s: %d frames, %.1f ms per frame", timing, frames, frameNanos / 1e6 / Math.max(1, frames)));
            timing = null;
        });
    }

    private static void cost() {
        run(() -> {
            mc().setScreen(null);
            mc().options.enableVsync().set(false);
            mc().options.framerateLimit().set(260);
        });
        server(JinzenCaseQaBootstrap::home);
        pause(60);
        int[] left = {60};
        measure("game standing still", () -> --left[0] <= 0);
        for (int i = 0; i < 2; i++) {
            toScene(FirstZanpakutoTimeline.SLIT_END + 6);
            measure("FALL", () -> scene() == null || scene().time(0) >= FirstZanpakutoTimeline.FALL_END);
            await("cards", () -> scene() != null && scene().time(0) >= FirstZanpakutoTimeline.ARRIVAL_END + 1, 200);
            measure("CARDS", () -> scene() == null || scene().time(0) >= FirstZanpakutoTimeline.END - 1);
            await("choice", JinzenCaseQaBootstrap::choiceScreen, 100);
            run(() -> mc().setScreen(null));
            pause(20);
        }
    }

    private static void reduced() {
        run(() -> {
            mc().setScreen(null);
            ClientVisualConfig.REDUCE_MOTION.set(true);
            mc().options.setCameraType(CameraType.FIRST_PERSON);
        });
        start();
        pause(30);
        check("g reduced motion: no camera while meditating", () -> JinzenHud.active() && !FirstZanpakutoSceneClient.cameraOut()
                && mc().options.getCameraType() == CameraType.FIRST_PERSON);
        picture("g-meditando");
        await("reduced scene", () -> scene() != null, 200);
        int[] length = {0};
        pause(5);
        picture("g-escurecendo");
        STEPS.add(() -> {
            if (scene() == null) return true;
            length[0] = (int) scene().time(0);
            return false;
        });
        check("g reduced motion: twenty ticks of dark, then the choice screen",
                () -> choiceScreen() && length[0] >= 18 && length[0] <= 20 && restored(CameraType.FIRST_PERSON));
        picture("g-escolha");
        boolean[] pending = {false};
        server(p -> pending[0] = FirstZanpakutoChoice.isPending(data(p)));
        check("g reduced motion: nothing chosen for the player", () -> pending[0]);
        run(() -> { mc().setScreen(null); ClientVisualConfig.REDUCE_MOTION.set(false); });
    }

    // ---- Events ----

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void hud(RenderGuiOverlayEvent.Pre event) {
        if (enabled() && event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) hudHidden = event.isCanceled();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled()) return;
        var mc = mc();
        if (!created && mc.screen instanceof TitleScreen) {
            created = true;
            worldName = PREFIX + System.currentTimeMillis();
            evidence = new File(mc.gameDirectory, "evidence/" + worldName);
            var rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            rules.getRule(GameRules.RULE_KEEPINVENTORY).set(true, null);
            var settings = new LevelSettings(worldName, GameType.SURVIVAL, false, net.minecraft.world.Difficulty.NORMAL,
                    true, rules, WorldDataConfiguration.DEFAULT);
            mc.options.languageCode = "pt_br";
            mc.getLanguageManager().setSelected("pt_br");
            mc.reloadResourcePacks();
            mc.createWorldOpenFlows().createFreshLevel(worldName, settings, new WorldOptions(102926, false, false),
                    registry -> registry.registryOrThrow(Registries.WORLD_PRESET)
                            .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
        }
        if (!scripted) {
            if (mc.player == null || !mc.hasSingleplayerServer()
                    || !mc.getSingleplayerServer().getWorldData().getLevelName().startsWith(PREFIX)) return;
            scripted = true;
            mc.options.pauseOnLostFocus = false;
            mc.options.guiScale().set(3);
            mc.resizeDisplay();
            mc.getTutorial().stop();
            script();
        }
        if (++ticks > 20000) throw new IllegalStateException("Jinzen case QA timeout");
        var step = STEPS.peek();
        if (step != null && step.getAsBoolean()) STEPS.poll();
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled()) return;
        var mc = mc();
        var running = scene();
        if (running != null) phases.add(FirstZanpakutoTimeline.phase(running.time(event.renderTickTime), false));
        if (running != null && running.alpha(event.renderTickTime) < 1) {
            thinning++;
            if (FirstZanpakutoSceneClient.cameraOut()) leaked++;
        }
        if (limeFound != null) {
            limeFound[0] = countLime();
            limeFound = null;
        }
        // In a cramped scene the camera may sit in the wall, behind the opaque veil: the lime check covers those frames.
        if (FirstZanpakutoSceneClient.cameraOut() && mc.level != null && !(running != null && cramped())) {
            Vec3 at = mc.gameRenderer.getMainCamera().getPosition();
            cameraFrames++;
            // The near plane needs a little room around the camera point.
            if (mc.level.getBlockCollisions(null, new AABB(at, at).inflate(.08)).iterator().hasNext()) insideFrames++;
        }
        if (timing != null) {
            long now = System.nanoTime();
            if (lastFrame != 0) { frameNanos += now - lastFrame; frames++; }
            lastFrame = now;
        }
        if (capture == null || evidence == null) return;
        String name = capture + ".png";
        capture = null;
        try {
            Files.createDirectories(evidence.toPath());
            Screenshot.grab(evidence, name, mc.getMainRenderTarget(), message -> {});
        } catch (Exception error) { throw new IllegalStateException("Jinzen case QA capture", error); }
    }
}
