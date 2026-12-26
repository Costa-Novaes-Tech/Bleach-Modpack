package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.comfort.VisualComfortScreen;
import com.bleachmod.client.gui.layout.ArtScreen;
import com.bleachmod.client.gui.layout.GuiLayout;
import com.bleachmod.client.gui.layout.GuiLayouts;
import com.bleachmod.client.gui.layout.LayoutGeometry;
import com.bleachmod.common.data.PlayerCapability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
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

/**
 * Opt-in real-client capture of the three character screens: origin choice, appearance and visual comfort. Every state is
 * reached through real screen events (click, drag, wheel, arrows, Tab, Enter, Esc). Only creates new development saves.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ClassSelectionQaBootstrap {
    private static final String PREFIX = "Class-Selection-QA-";
    private static final ArrayDeque<Step> STEPS = new ArrayDeque<>();
    private static boolean scripted;
    private static int ticks, shot, waited;
    private static String capture;
    private static File evidence;

    private record Step(int delay, BooleanSupplier ready, Runnable run) {}

    private ClassSelectionQaBootstrap() { }

    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production
                && Boolean.getBoolean("bleachmod.classSelectionQa")
                && Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize()
                .toString().replace('\\', '/').endsWith("/run/class-selection-qa");
    }

    private static Minecraft mc() { return Minecraft.getInstance(); }

    private static void after(int delay, Runnable run) { STEPS.add(new Step(delay, () -> true, run)); }

    private static void await(BooleanSupplier ready) { STEPS.add(new Step(5, ready, () -> {})); }

    private static void shoot(String name) {
        after(8, () -> capture = String.format("%02d-%s", ++shot, name));
        after(4, () -> {});
    }

    private static void require(boolean condition, String label) {
        if (!condition) throw new IllegalStateException("Class selection QA failed: " + label);
        com.mojang.logging.LogUtils.getLogger().info("Class selection QA PASS: {}", label);
    }

    private static void check(BooleanSupplier condition, String label) {
        after(3, () -> require(condition.getAsBoolean(), label));
    }

    // ---- events ----

    /** Screen point of art pixel (ax, ay) inside an element of the layout. */
    private static double[] at(String layoutId, String element, double ax, double ay) {
        GuiLayout layout = GuiLayouts.get(layoutId);
        var screen = mc().screen;
        var placement = LayoutGeometry.place(layout, screen.width, screen.height);
        for (var each : layout.elements()) if (each.common().id().equals(element))
            return new double[]{placement.toScreenX((float) (each.common().x() + ax)), placement.toScreenY((float) (each.common().y() + ay))};
        throw new IllegalStateException("No element " + element + " in " + layoutId);
    }

    /** The window never has focus under a virtual display, so the pointer is written where the game reads it. */
    private static void cursor(double x, double y) {
        double scale = mc().getWindow().getGuiScale();
        try {
            for (String[] axis : new String[][]{{"xpos", String.valueOf(x * scale)}, {"ypos", String.valueOf(y * scale)}}) {
                var field = net.minecraft.client.MouseHandler.class.getDeclaredField(axis[0]);
                field.setAccessible(true);
                field.setDouble(mc().mouseHandler, Double.parseDouble(axis[1]));
            }
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Class selection QA pointer", error); }
        if (mc().screen != null) mc().screen.mouseMoved(x, y);
    }

    private static void away() { after(2, () -> cursor(1, 1)); }

    private static void hover(String layout, String element, double ax, double ay) {
        after(3, () -> { double[] p = at(layout, element, ax, ay); cursor(p[0], p[1]); });
    }

    private static void click(String layout, String element, double ax, double ay) {
        after(3, () -> {
            double[] p = at(layout, element, ax, ay);
            cursor(p[0], p[1]);
            var screen = mc().screen;
            screen.mouseClicked(p[0], p[1], 0);
            screen.mouseReleased(p[0], p[1], 0);
        });
    }

    private static void wheel(String layout, String element, double delta) {
        after(3, () -> { double[] p = at(layout, element, 60, 10); cursor(p[0], p[1]); mc().screen.mouseScrolled(p[0], p[1], delta); });
    }

    private static void drag(String layout, String element, double fromX, double fromY, double toX, double toY) {
        after(3, () -> {
            double[] a = at(layout, element, fromX, fromY), b = at(layout, element, toX, toY);
            var screen = mc().screen;
            cursor(a[0], a[1]);
            screen.mouseClicked(a[0], a[1], 0);
            screen.mouseDragged(b[0], b[1], 0, b[0] - a[0], b[1] - a[1]);
            screen.mouseReleased(b[0], b[1], 0);
        });
    }

    private static void key(int key) {
        after(3, () -> { if (mc().screen != null) mc().screen.keyPressed(key, 0, 0); });
    }

    /** Tab until the control {@code id} has the focus. */
    private static void tabTo(String id) {
        away();
        after(3, () -> {
            for (int i = 0; i < 30 && !id.equals(focused()); i++) mc().screen.keyPressed(GLFW.GLFW_KEY_TAB, 0, 0);
            require(id.equals(focused()), "Tab reaches " + id);
        });
    }

    private static String focused() {
        GuiEventListener listener = mc().screen == null ? null : mc().screen.getFocused();
        return listener instanceof ArtScreen.Target target ? target.id() : null;
    }

    /** What the narrator would read for a control; holds its current value. */
    private static String said(String id) {
        for (var child : mc().screen.children())
            if (child instanceof ArtScreen.Target target && target.id().equals(id)) return target.getMessage().getString();
        throw new IllegalStateException("No control " + id);
    }

    private static boolean created() {
        return PlayerCapability.get(mc().player).map(d -> d.getStatus().hasCreatedCharacter()).orElse(false);
    }

    private static String worn(String category) {
        return PlayerCapability.get(mc().player).map(d -> d.getAppearance().piece(category)).orElse("");
    }

    // ---- script ----

    private static final String RACE = "race_select", LOOK = "appearance", COMFORT = "visual_comfort";
    private static String remembered;

    private static void changes(String id, Runnable action, String label) {
        after(3, () -> remembered = said(id));
        action.run();
        check(() -> !said(id).equals(remembered), label);
    }

    private static void comfortScript() {
        after(3, () -> {
            ClientVisualConfig.FLASHES.set(VisualComfort.FlashMode.REDUCED);
            ClientVisualConfig.REDUCE_MOTION.set(false);
            ClientVisualConfig.SHAKE.set(50);
            ClientVisualConfig.HIT_PAUSE.set(true);
            ClientVisualConfig.AREA_WARNING.set(VisualComfort.AreaWarning.NORMAL);
            mc().setScreen(new VisualComfortScreen(mc().screen));
        });
        away();
        shoot("conforto-claroes");
        click(COMFORT, "flashes_off", 60, 14);
        check(() -> ClientVisualConfig.FLASHES.get() == VisualComfort.FlashMode.OFF, "click turns flashes off");
        shoot("conforto-claroes-desligados");
        click(COMFORT, "flashes_full", 60, 14);
        shoot("conforto-claroes-completos");
        tabTo("row1");
        key(GLFW.GLFW_KEY_RIGHT);
        check(() -> ClientVisualConfig.SHAKE.get() == 55, "right raises the shake by 5");
        drag(COMFORT, "row1", 100, 38, 330, 38);
        check(() -> ClientVisualConfig.SHAKE.get() > 60, "drag raises the shake");
        shoot("conforto-tremor");
        click(COMFORT, "motion_reduced", 60, 14);
        check(() -> ClientVisualConfig.REDUCE_MOTION.get(), "click reduces motion");
        shoot("conforto-movimento");
        drag(COMFORT, "row1", 100, 38, 330, 38);
        check(() -> ClientVisualConfig.SHAKE.get() > 60, "shake is locked and kept with reduced motion");
        shoot("conforto-tremor-travado");
        click(COMFORT, "motion_full", 60, 14);
        click(COMFORT, "pause_off", 60, 14);
        check(() -> !ClientVisualConfig.HIT_PAUSE.get(), "click turns the hit pause off");
        shoot("conforto-pausa");
        click(COMFORT, "area_high_contrast", 60, 14);
        check(() -> ClientVisualConfig.AREA_WARNING.get() == VisualComfort.AreaWarning.HIGH_CONTRAST, "high contrast area");
        shoot("conforto-aviso-de-area");
        tabTo("row5");
        after(2, () -> remembered = said("row5"));
        key(GLFW.GLFW_KEY_LEFT);
        check(() -> !said("row5").equals(remembered), "left changes the HUD size");
        key(GLFW.GLFW_KEY_RIGHT);
        shoot("conforto-tamanho-do-hud");
        tabTo("done");
        shoot("conforto-concluido-com-foco");
    }

    private static void script() {
        // Without a world: the options screen of the mod list opens from the title screen.
        comfortScript();
        key(GLFW.GLFW_KEY_ESCAPE);
        check(() -> mc().screen instanceof TitleScreen, "Esc goes back to the title screen");

        after(10, ClassSelectionQaBootstrap::createWorld);
        await(() -> mc().player != null && mc().screen instanceof ConfirmRaceScreen);
        after(20, () -> {
            mc().getTutorial().stop();
            mc().getToasts().clear();
        });
        away();
        shoot("raca-sem-destaque");
        hover(RACE, "card0", 100, 120);
        shoot("raca-shinigami");
        hover(RACE, "card2", 100, 120);
        shoot("raca-quincy");
        hover(RACE, "card1", 100, 120);
        shoot("raca-hollow-bloqueada");
        click(RACE, "card1", 100, 120);
        click(RACE, "card3", 100, 330);
        key(GLFW.GLFW_KEY_ESCAPE);
        check(() -> mc().screen instanceof ConfirmRaceScreen, "locked cards and Esc do nothing");
        tabTo("card3");
        key(GLFW.GLFW_KEY_ENTER);
        check(() -> mc().screen instanceof ConfirmRaceScreen, "Enter on a locked card does nothing");
        shoot("raca-fullbringer-teclado");
        key(GLFW.GLFW_KEY_LEFT);
        check(() -> "card2".equals(focused()), "left goes to the previous card");
        key(GLFW.GLFW_KEY_ENTER);
        check(() -> mc().screen instanceof CharacterAppearanceScreen, "Enter on Quincy opens the appearance");
        hover(LOOK, "piece1", 60, 10);
        shoot("aparencia-quincy");
        click(LOOK, "back", 90, 18);
        check(() -> mc().screen instanceof ConfirmRaceScreen && !created(), "back returns without creating");
        click(RACE, "card0", 100, 120);
        check(() -> mc().screen instanceof CharacterAppearanceScreen, "click on Shinigami opens the appearance");
        hover(LOOK, "piece1", 60, 10);
        shoot("aparencia-shinigami");
        changes("piece1", () -> click(LOOK, "piece1", 600, 26), "right arrow changes the hair");
        changes("piece1", () -> click(LOOK, "piece1", 148, 26), "left arrow changes the hair");
        changes("piece1", () -> click(LOOK, "piece1", 170 + 6 * 46 + 20, 26), "a miniature picks that hair");
        changes("piece0", () -> wheel(LOOK, "piece0", -1), "the wheel changes the outfit");
        changes("color1", () -> click(LOOK, "color1", 140 + 104 + 38 + 10, 14), "a swatch changes the hair color");
        changes("color0", () -> click(LOOK, "color0", 140 + 38 * 4 + 10, 14), "a swatch changes the skin");
        tabTo("piece2");
        changes("piece2", () -> key(GLFW.GLFW_KEY_RIGHT), "right changes the eyes");
        changes("piece2", () -> key(GLFW.GLFW_KEY_ENTER), "Enter goes to the next eyes");
        shoot("aparencia-teclado-na-linha");
        click(LOOK, "slim", 40, 15);
        drag(LOOK, "preview", 60, 120, 120, 120);
        shoot("aparencia-slim-girado");
        click(LOOK, "random", 60, 18);
        shoot("aparencia-aleatorio");
        click(LOOK, "reset", 50, 18);
        tabTo("confirm");
        shoot("aparencia-foco-no-confirmar");
        click(LOOK, "skin", 100, 15);
        away();
        shoot("aparencia-minha-skin");
        click(LOOK, "skin", 100, 15);
        key(GLFW.GLFW_KEY_ESCAPE);
        check(() -> mc().screen instanceof CharacterAppearanceScreen, "Esc does not leave the creation");
        click(LOOK, "confirm", 100, 20);
        await(() -> mc().screen == null && created());
        check(() -> "outfit:rukia".equals(worn("outfit")), "the Shinigami was created with the reset look");

        after(20, () -> mc().setScreen(new CharacterAppearanceScreen("shinigami", false)));
        away();
        shoot("aparencia-editar");
        click(LOOK, "piece0", 600, 26);
        key(GLFW.GLFW_KEY_ESCAPE);
        check(() -> mc().screen == null && "outfit:rukia".equals(worn("outfit")), "Esc cancels the edit");
        comfortScript();
        click(COMFORT, "done", 110, 18);
        check(() -> mc().screen == null, "Done closes");
        after(10, () -> {
            ClientVisualConfig.FLASHES.set(VisualComfort.FlashMode.REDUCED);
            ClientVisualConfig.AREA_WARNING.set(VisualComfort.AreaWarning.NORMAL);
            ClientVisualConfig.HIT_PAUSE.set(true);
            ClientVisualConfig.SHAKE.set(50);
            com.mojang.logging.LogUtils.getLogger().info("Class selection QA complete: {}", evidence);
            mc().stop();
        });
    }

    private static void createWorld() {
        String name = PREFIX + System.currentTimeMillis();
        var rules = new GameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        var settings = new LevelSettings(name, GameType.CREATIVE, false, net.minecraft.world.Difficulty.PEACEFUL,
                true, rules, WorldDataConfiguration.DEFAULT);
        mc().createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(102826, false, false),
                registry -> registry.registryOrThrow(Registries.WORLD_PRESET)
                        .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled()) return;
        var mc = mc();
        if (!scripted) {
            if (!(mc.screen instanceof TitleScreen)) return;
            scripted = true;
            String language = System.getProperty("bleachmod.classSelectionQaLang", "pt_br");
            evidence = new File(mc.gameDirectory, "evidence/" + language + "-" + mc.getWindow().getScreenWidth()
                    + "x" + mc.getWindow().getScreenHeight() + "-" + System.currentTimeMillis());
            mc.options.pauseOnLostFocus = false;
            mc.options.guiScale().set(3);
            mc.options.languageCode = language;
            mc.getLanguageManager().setSelected(language);
            mc.reloadResourcePacks();
            mc.resizeDisplay();
            after(100, () -> {});
            await(() -> mc().getOverlay() == null);
            after(40, () -> {});
            script();
        }
        mc.getToasts().clear();
        if (++ticks > 6000) throw new IllegalStateException("Class selection QA timeout");
        var step = STEPS.peek();
        if (step == null) return;
        if (step.delay() > 0) {
            STEPS.poll();
            STEPS.addFirst(new Step(step.delay() - 1, step.ready(), step.run()));
        } else if (step.ready().getAsBoolean()) {
            waited = 0;
            STEPS.poll();
            step.run().run();
        } else if (++waited > 1200) throw new IllegalStateException("Class selection QA never got ready, screen " + mc.screen);
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled() || capture == null || evidence == null) return;
        String name = capture + ".png";
        capture = null;
        try {
            Files.createDirectories(evidence.toPath());
            Screenshot.grab(evidence, name, mc().getMainRenderTarget(), message -> { });
        } catch (Exception error) { throw new IllegalStateException("Class selection QA capture", error); }
    }
}
