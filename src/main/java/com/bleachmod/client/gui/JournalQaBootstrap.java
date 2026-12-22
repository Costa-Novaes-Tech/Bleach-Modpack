package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestService;
import com.bleachmod.common.quest.RukiaOpeningQuest;
import com.bleachmod.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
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
import java.util.List;

/**
 * Opt-in real-client capture of the mission line (M14-05) and the four story bosses. Scripted by client ticks: the
 * journal flow (difficulty, arcs, accept, refusal, reward, full inventory), then the bosses side by side, then
 * one Menos with its AI on. Only creates new development saves.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class JournalQaBootstrap {
    private static final String PREFIX = "Journal-QA-";
    private static final double LINE_DISTANCE = 14, LINE_GAP = 4;
    private static boolean created;
    private static int ticks;
    private static String capture;
    private static File evidence;
    private static final List<Entity> LINE = new java.util.ArrayList<>();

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
        if (ticks > 1200) finish("timeout");
        script(mc);
    }

    private static void script(Minecraft mc) {
        switch (ticks) {
            case 30 -> setup(mc);
            case 31, 32, 33, 34, 35 -> mc.setScreen(null);
            // 1. First opening: difficulty chooser.
            case 60 -> mc.setScreen(new JournalScreen());
            case 80 -> capture = "01-diary-difficulty-choice";
            // 2. Normal, reopened so the layout starts clean.
            case 85 -> journal(mc, "diff:1");
            case 110 -> mc.setScreen(new JournalScreen());
            case 130 -> capture = "02-diary-three-columns";
            // 3. Arc column scrolled to the end.
            case 135 -> { for (int i = 0; i < 12; i++) mc.screen.mouseScrolled(5, 5, -1); }
            case 150 -> capture = "03-diary-arcs-scrolled";
            // 4. Accept the first mission (server side: the journal button cannot accept a giver mission at distance).
            case 155 -> { mc.setScreen(null); server(mc, JournalQaBootstrap::acceptOpening); }
            case 180 -> mc.setScreen(new JournalScreen());
            case 200 -> capture = "04-diary-mission-accepted";
            // 5. Try to change the difficulty with a mission accepted.
            case 205 -> journal(mc, "diff:2");
            case 215 -> capture = "05-diary-difficulty-refused";
            // 6. Complete on the server: reward pending.
            case 225 -> { mc.setScreen(null); server(mc, JournalQaBootstrap::completeOpening); }
            case 255 -> mc.setScreen(new JournalScreen());
            case 275 -> capture = "06-diary-reward-pending";
            // 7. Full inventory, claim.
            case 280 -> server(mc, p -> { for (int i = 0; i < 36; i++) p.getInventory().items.set(i, new ItemStack(Items.DIRT, 64)); });
            case 295 -> journal(mc, "claim");
            case 312 -> capture = "07-diary-inventory-full";
            // 8. Free a slot, claim.
            case 316 -> server(mc, p -> p.getInventory().items.set(35, ItemStack.EMPTY));
            case 330 -> journal(mc, "claim");
            case 360 -> capture = "08-diary-reward-claimed";
            // 8b. A mission an NPC offers (button reads "Fale com ...") and the two always-present empty sections.
            case 362 -> server(mc, p -> {
                // Mission 2 done on the server, so mission 3 (offered by Sado) opens and needs its NPC.
                PlayerCapability.get(p).ifPresent(data -> data.getPlayerQuestData().completeQuest(RukiaOpeningQuest.ORIHIME_KEY));
                SyncHelper.full(p);
            });
            case 368 -> journal(mc, "row:2");
            case 375 -> capture = "08b-diary-npc-mission";
            case 380 -> journal(mc, "arc:2");
            case 390 -> capture = "08c-diary-zanpakuto-empty";
            case 395 -> journal(mc, "arc:3");
            case 405 -> capture = "08d-diary-orders-empty";
            // 9. Bosses side by side.
            case 415 -> { mc.setScreen(null); mc.options.hideGui = true; server(mc, JournalQaBootstrap::lineUp); }
            case 470 -> capture = "09-bosses-line";
            // 10. One Menos with AI on, aiming at the player.
            case 475 -> { mc.options.hideGui = false; server(mc, JournalQaBootstrap::menosFight); }
            case 530 -> capture = "10-menos-boss-bar-hud";
            case 610 -> capture = "10b-menos-later";
            // 11. Orders tab (Denreishinki): fixtures are fed straight into the client state.
            case 620 -> server(mc, p -> {
                p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(80)).forEach(Entity::discard);
                LINE.clear();
            });
            case 650 -> openOrders(mc, orderFixtures(mc, true, 4));
            case 665 -> capture = "11-orders-all-tags";
            case 670 -> journal(mc, "row:1");
            case 680 -> capture = "12-orders-offer";
            case 682 -> journal(mc, "row:2");
            case 692 -> capture = "13-orders-claimable";
            case 700 -> openOrders(mc, orderFixtures(mc, true, -1));
            case 715 -> capture = "14-orders-plus-rescue-chain";
            case 720 -> { mc.options.guiScale().set(3); mc.resizeDisplay(); openOrders(mc, orderFixtures(mc, true, -1)); }
            case 735 -> capture = "15-orders-gui-scale-3";
            case 740 -> { mc.options.guiScale().set(2); mc.resizeDisplay(); openOrders(mc, orderFixtures(mc, true, 0)); }
            case 755 -> capture = "16-orders-empty";
            case 760 -> openOrders(mc, orderFixtures(mc, false, 4));
            case 775 -> capture = "17-orders-rukia-relay";
            case 785 -> finish("complete");
            default -> { }
        }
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
        mc.options.guiScale().set(2);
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

    private static com.bleachmod.entity.QuestNpcEntity rukia;

    private static void acceptOpening(ServerPlayer player) {
        var level = player.serverLevel();
        rukia = ModEntities.NPC_RUKIA.get().create(level);
        rukia.moveTo(player.getX() + 2, player.getY(), player.getZ(), 90, 0);
        rukia.setQuestContext("karakura_inicio");
        level.addFreshEntity(rukia);
        QuestService.startQuest(player, RukiaOpeningQuest.KEY, rukia);
        SyncHelper.full(player);
    }

    private static void completeOpening(ServerPlayer player) {
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("capability"));
        var q = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
        var p = data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY);
        if (p == null) { com.mojang.logging.LogUtils.getLogger().info("Journal QA: opening quest was not accepted"); return; }
        p.setStoryTargetUuid(rukia.getUUID());
        p.setEncounterStarted(true);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 0, 1);
        QuestService.incrementObjective(player, data, RukiaOpeningQuest.KEY, q, 1, 1);
        RukiaOpeningQuest.dialogue(player, rukia);
        SyncHelper.full(player);
        SyncHelper.progression(player);
    }

    private static Entity spawn(ServerPlayer player, EntityType<?> type, double x, double z, float yaw, boolean noAi) {
        Entity entity = type.create(player.serverLevel());
        entity.moveTo(x, player.getY(), z, yaw, 0);
        entity.setYHeadRot(yaw);
        entity.setYBodyRot(yaw);
        if (entity instanceof Mob mob) mob.setNoAi(noAi);
        boolean added = player.serverLevel().addFreshEntity(entity);
        com.mojang.logging.LogUtils.getLogger().info("Journal QA spawn {} at {} {} {} added={} player={} {} {}",
                type, x, entity.getY(), z, added, player.getX(), player.getY(), player.getZ());
        return entity;
    }

    private static void clearArea(ServerPlayer player) {
        if (rukia != null) rukia.discard();
        player.serverLevel().getEntitiesOfClass(com.bleachmod.entity.QuestNpcEntity.class,
                player.getBoundingBox().inflate(80)).forEach(Entity::discard);
        player.getInventory().clearContent();
        LINE.forEach(Entity::discard);
        LINE.clear();
        player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                player.getBoundingBox().inflate(40)).forEach(Entity::discard);
    }

    private static void lineUp(ServerPlayer player) {
        clearArea(player);
        double x = player.getX(), z = player.getZ();
        player.teleportTo(player.serverLevel(), x, player.getY(), z, 0F, 4F);
        List<EntityType<?>> types = List.of(ModEntities.STORY_SHRIEKER.get(), ModEntities.STORY_GRAND_FISHER.get(),
                ModEntities.STORY_MENOS.get(), ModEntities.STORY_RENJI_KARAKURA.get(), ModEntities.HOLLOW_BOSS.get());
        for (int i = 0; i < types.size(); i++)
            LINE.add(spawn(player, types.get(i), x + (i - 2) * LINE_GAP, z + LINE_DISTANCE, 180F, true));
    }

    private static void menosFight(ServerPlayer player) {
        LINE.forEach(Entity::discard);
        LINE.clear();
        player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), 0F, 4F);
        var menos = spawn(player, ModEntities.STORY_MENOS.get(), player.getX(), player.getZ() + 14, 180F, false);
        menos.getPersistentData().putUUID(Reference.TAG_QUEST_OWNER, player.getUUID());
        if (menos instanceof Mob mob) mob.setTarget(player);
        LINE.add(menos);
    }

    private static void finish(String why) {
        com.mojang.logging.LogUtils.getLogger().info("Journal QA {}: {}", why, evidence);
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
        } catch (Exception error) { throw new IllegalStateException("Journal QA capture", error); }
    }
}
