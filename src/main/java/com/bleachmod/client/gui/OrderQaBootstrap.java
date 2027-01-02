package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.client.order.ClientOrderState;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.LureStateS2C;
import com.bleachmod.common.order.LureService;
import com.bleachmod.common.order.OrderEligibility;
import com.bleachmod.common.order.OrderInstance;
import com.bleachmod.common.order.OrderProgression;
import com.bleachmod.common.order.OrderService;
import com.bleachmod.common.order.OrderState;
import com.bleachmod.common.order.OrderType;
import com.bleachmod.common.order.arrival.OrderArrivalDirector;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Opt-in real-client capture of the Denreishinki ({@code -PorderQa=true}): the alerts, one order of each type from arrival to
 * resolution, the Konso, the device, the lure and the Menos. Steps wait for the real server state, so a slow machine only
 * takes longer. Only creates new development saves.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class OrderQaBootstrap {
    private static final String PREFIX = "Order-QA-";
    private static final int STEP_LIMIT = 1200;

    private record Step(String label, int delay, BooleanSupplier ready, Runnable action) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean created, scripted;
    private static int waited;
    private static String capture;
    private static File evidence;
    private static volatile OrderInstance order;
    /** Keeps the camera on this point while set. */
    private static volatile Vec3 look;
    private static volatile Mob lookMob;

    private OrderQaBootstrap() {}

    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production && Boolean.getBoolean("bleachmod.orderQa")
                && Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize()
                .toString().replace('\\', '/').endsWith("/run/order-qa");
    }

    private static Minecraft mc() { return Minecraft.getInstance(); }

    private static void server(Consumer<ServerPlayer> task) {
        var server = mc().getSingleplayerServer();
        server.execute(() -> task.accept(server.getPlayerList().getPlayer(mc().player.getUUID())));
    }

    private static PlayerData data(ServerPlayer p) { return PlayerCapability.get(p).orElseThrow(IllegalStateException::new); }

    // ---- script helpers ----

    private static void step(String label, int delay, BooleanSupplier ready, Runnable action) {
        STEPS.add(new Step(label, delay, ready, action));
    }

    private static void after(int delay, Runnable action) { step("", delay, () -> true, action); }

    private static void onServer(int delay, Consumer<ServerPlayer> task) { after(delay, () -> server(task)); }

    private static void shot(int delay, String name) {
        after(delay, () -> capture = name);
        after(2, () -> { });
    }

    private static void until(String label, BooleanSupplier ready) { step(label, 0, ready, () -> { }); }

    /** Clears the scene and offers one order {@code distance} blocks south of a fresh spot. */
    private static void offer(OrderType type, int distance) {
        onServer(5, p -> {
            OrderService.clear(p);
            order = null;
            look = null;
            lookMob = null;
            p.setHealth(p.getMaxHealth());
            BlockPos spot = p.blockPosition().offset(300, 0, 0);
            p.serverLevel().getChunk(spot);
            int y = p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, spot.getX(), spot.getZ());
            p.teleportTo(p.serverLevel(), spot.getX() + .5, y, spot.getZ() + .5, 0, 0);
        });
        onServer(60, p -> {
            BlockPos center = p.blockPosition().offset(0, 0, distance);
            p.serverLevel().getChunk(center);
            order = OrderService.offer(p, type, p.level().getGameTime(), () -> center);
        });
        until("offer " + type, () -> order != null && ClientOrderState.get().find(order.id) != null);
    }

    /** Walks into the area: 13 blocks short of the center, facing it. */
    private static void arrive() {
        onServer(5, p -> {
            BlockPos c = order.center;
            p.teleportTo(p.serverLevel(), c.getX() + .5, c.getY(), c.getZ() - 12.5, 0, 0);
            look = Vec3.atBottomCenterOf(c).add(0, 2, 0);
        });
        until("arrival", () -> order.arrived);
    }

    private static Mob hollow() {
        var list = OrderArrivalDirector.hollows(order.id);
        return list.isEmpty() ? null : list.get(0);
    }

    private static void hollowOut(String label) {
        until(label, () -> hollow() != null && !hollow().isNoAi());
    }

    private static void killHollows() {
        onServer(2, p -> OrderArrivalDirector.hollows(order.id).forEach(m -> m.hurt(p.damageSources().playerAttack(p), 10_000)));
    }

    private static void hold(ItemStack stack) {
        onServer(2, p -> {
            p.getInventory().selected = 0;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
            p.getInventory().setItem(0, stack.copy());
        });
    }

    private static void press(boolean down) {
        after(2, () -> {
            if (down) KeyMapping.click(mc().options.keyUse.getKey());
            KeyMapping.set(mc().options.keyUse.getKey(), down);
        });
    }

    // ---- script ----

    private static void script() {
        after(30, OrderQaBootstrap::setup);
        // The class selection screen reopens until the created character reaches the client.
        for (int i = 0; i < 30; i++) after(1, () -> mc().setScreen(null));
        until("character", () -> mc().screen == null);
        // 1. Alerts: Rukia's relay, the pill with the weak signal, then the own device.
        if (Boolean.getBoolean("bleachmod.orderQaGillian")) {
            gillian();
            return;
        }
        offer(OrderType.PURIFICATION, 110);
        shot(30, "01-toast-rukia");
        shot(130, "02-pill-weak-signal");
        onServer(5, p -> {
            data(p).getPlayerQuestData().completeQuest(OrderEligibility.M4_KEY);
            OrderProgression.unlockIfEarned(p, data(p));
            SyncHelper.full(p);
        });
        offer(OrderType.PLUS_RESCUE, 70);
        shot(30, "03-toast-own-device");

        // 2. Purification, the whole arrival.
        hold(new ItemStack(ModItems.ASAUCHI.get()));
        offer(OrderType.PURIFICATION, 60);
        arrive();
        shot(40, "04-arrival-particles");
        until("rift", () -> hollow() != null);
        shot(0, "05-hollow-emerging");
        hollowOut("howl");
        shot(3, "06-hollow-howl");
        after(1, () -> lookMob = hollow());
        shot(25, "07-hollow-fight");
        killHollows();
        until("purified", () -> order.state == OrderState.CLAIMABLE);
        shot(20, "08-order-completed");

        // 3. Plus rescue: chain, Konso, then a soul that turns.
        offer(OrderType.PLUS_RESCUE, 60);
        arrive();
        until("plus", () -> OrderArrivalDirector.plus(order.id) != null);
        onServer(20, p -> {
            var soul = OrderArrivalDirector.plus(order.id);
            p.teleportTo(p.serverLevel(), soul.getX(), soul.getY(), soul.getZ() - 4, 0, 0);
            look = soul.position().add(0, 1.3, 0);
        });
        shot(25, "09-plus-chain-full");
        onServer(2, p -> order.plusChainTicks = order.plusChainTotal / 3);
        shot(25, "10-plus-chain-short");
        hollowOut("rescue hollow");
        killHollows();
        onServer(30, p -> {
            var soul = OrderArrivalDirector.plus(order.id);
            p.teleportTo(p.serverLevel(), soul.getX(), soul.getY(), soul.getZ() - 2, 0, 0);
            lookMob = soul;
        });
        after(15, () -> { });
        press(true);
        after(1, () -> { });
        shot(16, "11-konso-hold");
        until("konso", () -> order.state == OrderState.CLAIMABLE);
        shot(8, "12-soul-ascending");
        press(false);
        after(1, () -> lookMob = null);
        offer(OrderType.PLUS_RESCUE, 60);
        arrive();
        hollowOut("rescue hollow 2");
        onServer(2, p -> order.plusChainTicks = 1);
        until("turned", () -> order.plusTurned);
        shot(12, "13-soul-turned");

        // 4. Pack.
        offer(OrderType.PACK, 60);
        arrive();
        until("pack", () -> order.required >= 3 && OrderArrivalDirector.hollows(order.id).size() >= order.required);
        shot(12, "14-pack");
        after(1, () -> lookMob = hollow());
        killOne();
        shot(20, "15-pack-counter");

        // 5. Fleeing.
        offer(OrderType.FLEEING, 60);
        arrive();
        hollowOut("fleeing hollow");
        onServer(10, p -> hollow().hurt(p.damageSources().playerAttack(p), hollow().getMaxHealth() * .55F));
        until("fleeing", () -> OrderArrivalDirector.fleeing(order.id));
        after(1, () -> lookMob = hollow());
        shot(50, "16-hollow-fleeing");

        // 6. Already resolved.
        offer(OrderType.RESOLVED, 60);
        shot(30, "17-resolved-disguised");
        arrive();
        until("shinigami", () -> OrderArrivalDirector.shinigami(order.id) != null);
        onServer(10, p -> {
            var npc = OrderArrivalDirector.shinigami(order.id);
            p.teleportTo(p.serverLevel(), npc.getX(), npc.getY(), npc.getZ() - 4, 0, 0);
            look = npc.position().add(0, 1.4, 0);
        });
        until("presence", () -> order.state == OrderState.CLAIMABLE);
        shot(15, "18-resolved-shinigami");

        // 7. The journal with the real server data.
        after(10, () -> JournalScreen.openOnOrders());
        shot(30, "19-journal-orders");
        after(5, () -> ((JournalScreen) mc().screen).onAction("order_claim"));
        shot(25, "19b-journal-claimed");
        after(5, () -> mc().setScreen(null));

        // 8. The device: first person closed and open, third person open, belt.
        onServer(5, p -> { OrderService.clear(p); p.getInventory().clearContent(); });
        after(5, () -> { look = null; lookMob = null; });
        hold(new ItemStack(ModItems.DENREISHINKI.get()));
        onServer(5, p -> p.teleportTo(p.serverLevel(), p.getX() + 40, p.getY(), p.getZ(), 0, 0));
        shot(40, "20-device-first-person-closed");
        press(true);
        shot(8, "21-device-first-person-opening");
        shot(25, "22-device-first-person-open");
        after(2, () -> mc().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        shot(15, "23-device-third-person-front");
        after(2, () -> mc().options.setCameraType(CameraType.THIRD_PERSON_BACK));
        shot(15, "24-device-third-person-back");
        press(false);
        after(10, () -> mc().setScreen(null));
        onServer(2, p -> p.getInventory().setItem(3, p.getInventory().removeItemNoUpdate(0)));
        after(2, () -> mc().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        shot(20, "25-device-belt");
        after(2, () -> mc().options.setCameraType(CameraType.FIRST_PERSON));

        // 9. Urahara's trade.
        onServer(5, p -> {
            data(p).getPlayerQuestData().completeQuest(OrderEligibility.LURE_UNLOCK_KEY);
            SyncHelper.full(p);
            p.getInventory().add(new ItemStack(ModItems.MASK_FRAGMENT.get(), 7));
            var npc = ModEntities.NPC_URAHARA.get().create(p.serverLevel());
            npc.moveTo(p.getX(), p.getY(), p.getZ() + 3, 180, 0);
            npc.setQuestContext("karakura_loja");
            p.serverLevel().addFreshEntity(npc);
            look = npc.position().add(0, 1.5, 0);
        });
        after(30, () -> {
            for (var e : mc().level.entitiesForRendering())
                if (e instanceof com.bleachmod.entity.QuestNpcEntity npc && "urahara".equals(npc.getNpcId()))
                    NpcTalkScreen.open("urahara", npc.getId());
        });
        shot(20, "26-urahara-trade");
        after(5, () -> mc().setScreen(null));

        // 10. The lure: item, confirmation, crushing, waves, cracking sky, Menos.
        onServer(5, p -> p.teleportTo(p.serverLevel(), p.getX() + 200, p.getY(), p.getZ(), 0, 0));
        after(5, () -> { look = null; });
        hold(new ItemStack(ModItems.HOLLOW_LURE.get(), 2));
        shot(50, "27-lure-in-hand");
        press(true);
        press(false);
        shot(15, "28-lure-confirmation");
        after(5, () -> mc().setScreen(null));
        onServer(5, p -> { data(p).getOrders().lureConfirmed = true; SyncHelper.orders(p); });
        after(15, () -> { });
        press(true);
        shot(14, "29-lure-crushing");
        until("lure", () -> ClientOrderState.lure.active);
        press(false);
        until("wave", () -> lureEvent() != null && !lureEvent().hollows().isEmpty());
        shot(40, "30-lure-wave");
        onServer(2, p -> { lureEvent().setKills(7); LureService.forceMenos(p); });
        until("sky", () -> ClientOrderState.lure.phase == LureStateS2C.Phase.SKY_CRACK);
        after(1, () -> look = mc().player.position().add(0, 26, 16));
        shot(90, "31-sky-cracking");
        until("menos", () -> ClientOrderState.lure.phase == LureStateS2C.Phase.MENOS);
        after(1, () -> look = mc().player.position().add(0, 22, 16));
        shot(25, "32-garganta");
        after(1, () -> { look = null; lookMob = lureEvent() == null ? null : lureEvent().menos(); });
        onServer(1, p -> {
            var menos = lureEvent().menos();
            Vec3 away = p.position().subtract(menos.position()).multiply(1, 0, 1).normalize().scale(24);
            p.teleportTo(p.serverLevel(), menos.getX() + away.x, menos.getY(), menos.getZ() + away.z, 0, 0);
        });
        shot(40, "33-menos");
        after(20, () -> finish("done"));
    }

    /** Only the rare Gillian order: the warning, the sheet, the rift and the fight ({@code -PorderQaGillian=true}). */
    private static void gillian() {
        after(5, () -> { mc().options.guiScale().set(3); mc().resizeDisplay(); });
        onServer(5, p -> {
            data(p).getPlayerQuestData().completeQuest(OrderEligibility.M4_KEY);
            OrderProgression.unlockIfEarned(p, data(p));
            data(p).getCharacter().setPersonalEra(2);
            SyncHelper.full(p);
        });
        offer(OrderType.PACK, 60);
        onServer(5, p -> {
            OrderService.clear(p);
            BlockPos center = p.blockPosition().offset(0, 0, 60);
            order = OrderService.offerTemplate(p, com.bleachmod.common.order.OrderTemplateRegistry.get("gillian_01"), p.level().getGameTime(), () -> center);
        });
        until("gillian offer", () -> order != null && ClientOrderState.get().find(order.id) != null);
        shot(30, "g1-toast");
        after(10, () -> JournalScreen.openOnOrders());
        shot(30, "g2-journal");
        after(5, () -> mc().setScreen(null));
        hold(new ItemStack(ModItems.ASAUCHI.get()));
        arrive();
        after(1, () -> look = look.add(0, 4, 0));
        until("rift", () -> hollow() != null);
        shot(0, "g3-rift");
        hollowOut("gillian");
        after(1, () -> lookMob = hollow());
        shot(3, "g4-out");
        shot(60, "g5-fight");
        killHollows();
        until("paid", () -> order.state == OrderState.CLAIMABLE);
        shot(15, "g6-completed");
        after(20, () -> finish("done"));
    }

    private static com.bleachmod.common.order.lure.LureEvent lureEvent() { return LureService.find(mc().player.getUUID()); }

    private static void killOne() {
        onServer(2, p -> hollow().hurt(p.damageSources().playerAttack(p), 10_000));
    }

    private static void setup() {
        var mc = mc();
        mc.options.pauseOnLostFocus = false;
        mc.options.guiScale().set(2);
        mc.resizeDisplay();
        mc.getTutorial().stop();
        mc.setScreen(null);
        server(p -> {
            p.serverLevel().setDayTime(12500); // Low sun: the dark effects and the flat ground both stay readable.
            var data = data(p);
            data.initializeShinigami();
            data.getStatus().setHasCreatedCharacter(true);
            data.getPlayerQuestData().completeQuest(OrderEligibility.M1_KEY);
            p.setInvulnerable(true);
            SyncHelper.full(p);
            SyncHelper.progression(p);
        });
    }

    private static void finish(String why) {
        com.mojang.logging.LogUtils.getLogger().info("Order QA {}: {}", why, evidence);
        mc().stop();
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
            mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(102926, false, false),
                    registry -> registry.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
                            .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
        }
        if (mc.player == null || !mc.hasSingleplayerServer()
                || !mc.getSingleplayerServer().getWorldData().getLevelName().startsWith(PREFIX)) return;
        if (!scripted) {
            scripted = true;
            script();
        }
        Vec3 at = lookMob != null && !lookMob.isRemoved() ? lookMob.position().add(0, lookMob.getBbHeight() * .6, 0) : look;
        if (at != null && mc.screen == null) mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, at);
        Step next = STEPS.peek();
        if (next == null || capture != null) return;
        waited++;
        if (waited >= next.delay() && next.ready().getAsBoolean()) {
            STEPS.poll();
            waited = 0;
            next.action().run();
        } else if (waited > STEP_LIMIT) {
            capture = "timeout-" + next.label().replace(' ', '-');
            com.mojang.logging.LogUtils.getLogger().error("Order QA timeout at '{}': order={}", next.label(),
                    order == null ? null : order.save());
            STEPS.poll();
            waited = 0;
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
        } catch (Exception error) { throw new IllegalStateException("Order QA capture", error); }
    }
}
