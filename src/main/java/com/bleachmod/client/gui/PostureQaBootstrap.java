package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.client.input.ModKeybinds;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.SyncHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

/**
 * Opt-in real-client capture of the combat posture ({@code -PpostureQa=true}, size with postureQaWidth/postureQaHeight).
 * Presses the real key mappings and lets the server answer. Only creates new development saves.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class PostureQaBootstrap {
    private static final String PREFIX = "Posture-QA-";

    private record Step(int delay, Runnable action) { }

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean created, scripted;
    private static int waited;
    private static String capture;
    private static float pitch = 4;

    private PostureQaBootstrap() { }

    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production && Boolean.getBoolean("bleachmod.postureQa")
                && mc().gameDirectory.toPath().toAbsolutePath().normalize().toString().replace('\\', '/').endsWith("/run/posture-qa");
    }

    private static Minecraft mc() { return Minecraft.getInstance(); }

    // ---- script helpers ----

    private static void after(int delay, Runnable action) { STEPS.add(new Step(delay, action)); }

    private static void onServer(int delay, Consumer<ServerPlayer> task) {
        after(delay, () -> {
            var server = mc().getSingleplayerServer();
            server.execute(() -> task.accept(server.getPlayerList().getPlayer(mc().player.getUUID())));
        });
    }

    private static PlayerData data(ServerPlayer p) { return PlayerCapability.get(p).orElseThrow(IllegalStateException::new); }

    private static void sync(ServerPlayer p) {
        SyncHelper.full(p);
        SyncHelper.progression(p);
        SyncHelper.resources(p);
    }

    private static void command(ServerPlayer p, String text) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), text);
    }

    private static void shot(int delay, String name) {
        after(delay, () -> capture = name);
        after(1, () -> { });
    }

    private static void slot(int index) { after(2, () -> mc().player.getInventory().selected = index); }

    private static void press(int delay, KeyMapping key, int heldTicks) {
        after(delay, () -> {
            KeyMapping.click(key.getKey());
            KeyMapping.set(key.getKey(), true);
        });
        after(heldTicks, () -> KeyMapping.set(key.getKey(), false));
    }

    private static void camera(CameraType type) {
        after(2, () -> {
            mc().options.setCameraType(type);
            mc().options.fov().set(type.isFirstPerson() ? 70 : 40);
            pitch = type.isFirstPerson() ? 4 : 8;
        });
    }

    /** Mastery 45: slots 1 to 3 open, 4 locked; {@code bought} of them paid for. */
    private static void kit(String identity, String form, int bought) {
        onServer(3, p -> {
            var character = data(p).getCharacter();
            command(p, "clear @s");
            character.bindZanpakuto(identity);
            for (String each : new String[]{"sealed", "shikai", "bankai"}) {
                character.unlockForm(each);
                character.purchaseForm(each);
                character.setMastery("zanpakuto", each, bought >= 4 ? 100 : 45);
                for (int i = 1; i <= bought; i++) character.purchaseTechnique(each, i);
            }
            form(p, form);
            String[] bar = {"bleachmod:" + identity, "iron_pickaxe", "iron_axe", "cobblestone 64", "torch 32", "bread 12",
                    "bleachmod:denreishinki", "oak_planks 48", "cooked_beef 5"};
            for (int i = 0; i < bar.length; i++) command(p, "item replace entity @s hotbar." + i + " with " + bar[i]);
            data(p).getStatus().clearCooldowns();
            data(p).getResources().setCurrentReiatsu(data(p).getResources().getMaxReiatsu());
            sync(p);
        });
        slot(1);
        after(15, () -> { });
    }

    private static void form(ServerPlayer p, String form) {
        data(p).getCharacter().setActiveForm("zanpakuto", form);
        data(p).getCharacter().setSelectedForm("zanpakuto", form);
    }

    private static void refill() {
        onServer(1, p -> {
            data(p).getStatus().clearCooldowns();
            data(p).getResources().setCurrentReiatsu(data(p).getResources().getMaxReiatsu());
            sync(p);
        });
    }

    private static void hollow() {
        onServer(1, p -> {
            command(p, "kill @e[type=!player]");
            command(p, "summon bleachmod:hollow 0 -60 9 {NoAI:1b,Rotation:[180f,0f],Health:500f}");
        });
    }

    // ---- script ----

    private static void script() {
        var slots = ModKeybinds.combatSlots();
        after(30, PostureQaBootstrap::setup);
        // The class selection screen reopens until the created character reaches the client.
        for (int i = 0; i < 40; i++) after(1, () -> mc().setScreen(null));

        // 1. Common hotbar, then the bar in each form, drawn with the real key.
        for (String form : new String[]{"sealed", "shikai", "bankai"}) {
            kit("senbonzakura", form, "bankai".equals(form) ? 4 : 2);
            hollow();
            if ("sealed".equals(form)) shot(20, "01-explore");
            press(5, ModKeybinds.POSTURE, 2);
            shot(22, "02-" + form + "-names");
            shot(70, "03-" + form);
        }

        // 2. Slot states and refusals.
        press(5, slots[1], 2);
        shot(25, "04-in-use");
        shot(35, "05-continuation");
        shot(90, "06-cooldown");
        press(2, slots[1], 2);
        shot(1, "07-refusal-cooldown");
        refill();
        onServer(2, p -> { data(p).getResources().setCurrentReiatsu(12); sync(p); });
        shot(10, "08-no-energy");
        press(2, slots[3], 2);
        shot(1, "09-refusal-energy");
        // An identity with no earlier purchases.
        kit("hyorinmaru", "shikai", 2);
        press(5, ModKeybinds.POSTURE, 2);
        press(90, slots[2], 2);
        shot(1, "10-refusal-purchase");
        press(40, slots[3], 2);
        shot(1, "11-refusal-mastery");
        after(40, () -> KeyMapping.set(ModKeybinds.GUARD.getKey(), true));
        press(8, slots[0], 2);
        shot(1, "12-refusal-guard");
        after(2, () -> KeyMapping.set(ModKeybinds.GUARD.getKey(), false));
        press(40, ModKeybinds.KIDO, 2);
        shot(1, "13-refusal-kido");
        kit("ryujin_jakka", "sealed", 2);
        press(5, ModKeybinds.POSTURE, 2);
        press(80, slots[2], 2);
        shot(1, "14-no-technique");
        kit("asauchi", "sealed", 0);
        press(5, ModKeybinds.POSTURE, 2);
        shot(80, "15-asauchi");

        // Names with the guard up, the visual-only option and a horse under the bar.
        kit("senbonzakura", "shikai", 4);
        press(5, ModKeybinds.POSTURE, 2);
        after(6, () -> KeyMapping.set(ModKeybinds.GUARD.getKey(), true));
        shot(12, "28-guard-names");
        after(2, () -> KeyMapping.set(ModKeybinds.GUARD.getKey(), false));
        after(2, () -> com.bleachmod.client.ClientVisualConfig.COMBAT_BAR.set(false));
        press(70, slots[0], 2);
        shot(6, "29-bar-off-technique");
        after(2, () -> com.bleachmod.client.ClientVisualConfig.COMBAT_BAR.set(true));
        onServer(60, p -> {
            var horse = net.minecraft.world.entity.EntityType.HORSE.create(p.serverLevel());
            horse.moveTo(p.getX(), p.getY(), p.getZ(), 0, 0);
            horse.setTamed(true);
            horse.equipSaddle(null);
            p.serverLevel().addFreshEntity(horse);
            p.startRiding(horse, true);
        });
        after(20, () -> mc().options.keyJump.setDown(true));
        shot(8, "30-horse");
        after(1, () -> mc().options.keyJump.setDown(false));
        onServer(2, p -> { var horse = p.getVehicle(); p.stopRiding(); if (horse != null) horse.discard(); p.teleportTo(0, -60, 0); });
        after(20, () -> { });

        // 3. Form change, frame by frame.
        kit("senbonzakura", "shikai", 4);
        press(5, ModKeybinds.POSTURE, 2);
        onServer(90, p -> { form(p, "bankai"); SyncHelper.full(p); });
        for (int i = 0; i < 8; i++) shot(1, "16-transition-" + i);
        shot(20, "17-transition-names");
        press(60, ModKeybinds.POSTURE, 2);
        shot(25, "18-form-kept-sheathed");

        // 4. Fists, with a full hotbar.
        press(5, ModKeybinds.POSTURE, 8);
        shot(20, "19-hakuda-first-person");
        after(2, () -> mc().options.keyAttack.setDown(true));
        after(1, () -> KeyMapping.click(mc().options.keyAttack.getKey()));
        for (int i = 0; i < 6; i++) shot(1, "20-hakuda-punch-" + i);
        after(1, () -> mc().options.keyAttack.setDown(false));
        onServer(1, p -> command(p, "kill @e[type=!player]"));
        camera(CameraType.THIRD_PERSON_FRONT);
        shot(30, "21-hakuda-third-person");
        press(2, ModKeybinds.POSTURE, 2);
        shot(25, "22-sheathed");
        press(2, ModKeybinds.POSTURE, 2);
        shot(3, "23-drawing");
        shot(30, "24-drawn");
        onServer(1, p -> { form(p, "sealed"); SyncHelper.full(p); });
        shot(30, "25-drawn-sealed");
        kit("nozarashi", "shikai", 4);
        camera(CameraType.THIRD_PERSON_BACK);
        shot(25, "26-back");
        camera(CameraType.FIRST_PERSON);

        // 5. Quincy with the bow.
        onServer(3, p -> {
            command(p, "clear @s");
            command(p, "bleachdev kit quincy");
            command(p, "clear @s");
            command(p, "item replace entity @s hotbar.0 with bleachmod:quincy_bow");
            data(p).getStatus().setHasCreatedCharacter(true);
            sync(p);
        });
        slot(1);
        after(20, () -> mc().setScreen(null));
        press(5, ModKeybinds.POSTURE, 2);
        shot(20, "27-quincy");
        after(20, () -> mc().stop());
    }

    private static void setup() {
        var mc = mc();
        mc.options.pauseOnLostFocus = false;
        mc.options.guiScale().set(2);
        mc.options.bobView().set(false);
        mc.resizeDisplay();
        mc.getTutorial().stop();
        onServerNow(p -> {
            var data = data(p);
            data.initializeShinigami();
            data.getStatus().setHasCreatedCharacter(true);
            p.setInvulnerable(true);
            command(p, "time set 1000");
            command(p, "tp @s 0 -60 0 0 4");
            sync(p);
        });
    }

    private static void onServerNow(Consumer<ServerPlayer> task) {
        var server = mc().getSingleplayerServer();
        server.execute(() -> task.accept(server.getPlayerList().getPlayer(mc().player.getUUID())));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled()) return;
        var mc = mc();
        if (!created && mc.screen instanceof TitleScreen) {
            created = true;
            String name = PREFIX + System.currentTimeMillis();
            var rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            mc.createWorldOpenFlows().createFreshLevel(name, new LevelSettings(name, GameType.SURVIVAL, false,
                            net.minecraft.world.Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT),
                    new WorldOptions(102926, false, false),
                    registry -> registry.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
                            .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
        }
        if (mc.player == null || !mc.hasSingleplayerServer()
                || !mc.getSingleplayerServer().getWorldData().getLevelName().startsWith(PREFIX)) return;
        if (!scripted) {
            scripted = true;
            script();
        }
        mc.getToasts().clear();
        // A body turned to the side reads better from the front.
        boolean first = mc.options.getCameraType().isFirstPerson();
        mc.player.setYRot(0);
        mc.player.setXRot(pitch);
        mc.player.setYHeadRot(0);
        mc.player.yBodyRot = first ? 0 : 34;
        Step next = STEPS.peek();
        if (next == null || capture != null || ++waited < next.delay()) return;
        STEPS.poll();
        waited = 0;
        next.action().run();
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled() || capture == null) return;
        String name = capture + ".png";
        capture = null;
        var window = mc().getWindow();
        File folder = new File(mc().gameDirectory, "evidence/" + window.getWidth() + "x" + window.getHeight());
        folder.mkdirs();
        Screenshot.grab(folder, name, mc().getMainRenderTarget(), message -> { });
    }
}
