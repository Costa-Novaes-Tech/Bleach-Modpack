package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.appearance.AppearanceClient;
import com.bleachmod.client.gui.BleachGraphicsScreen;
import com.bleachmod.client.gui.CharacterAppearanceScreen;
import com.bleachmod.client.particle.BenihimeRenderer;
import com.bleachmod.client.particle.BleachVfxRenderer;
import com.bleachmod.common.appearance.AppearanceCatalog;
import com.bleachmod.common.appearance.AppearanceData;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.BenihimeFrameS2C;
import com.bleachmod.common.network.s2c.VfxBurstS2C;
import com.bleachmod.common.quincy.QuincyArrowEntity;
import com.bleachmod.common.quincy.QuincyData;
import com.bleachmod.common.quincy.QuincyTechniqueService;
import com.bleachmod.common.quincy.QuincyVollstandigService;
import com.bleachmod.common.visual.BleachWindModel;
import com.bleachmod.common.visual.ReiatsuVfxPalette;
import com.bleachmod.entity.HollowBossEntity;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.commands.DevKitService;
import com.bleachmod.server.events.FormModeHandler;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * DEV-ONLY Complete Multi-Wave Real Gameplay Audit Harness (Ondas 1, 2A, 2B, 3A, 3B).
 * Strictly gated by -Dbleachmod.fullAuditQa=true. Zero production gameplay modifications.
 *
 * Captures 16 separate real-time video chapters (PNG frame sequences encoded to MP4 + PNG keyframes)
 * and logs FPS & state telemetry per tick to output/auditoria_completa_ondas_1_3/metrics.csv.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class FullAuditQaBootstrap {
    private static final Logger LOG = LogUtils.getLogger();
    private static final boolean ENABLED = !FMLEnvironment.production && Boolean.getBoolean("bleachmod.fullAuditQa");

    private record Chapter(String id, int warmupTicks, int captureTicks) { }

    private static final List<Chapter> CHAPTERS = List.of(
            new Chapter("01_onda1_chuva_e_vento", 22, 56),
            new Chapter("02_onda1_benihime_bankai", 16, 60),
            new Chapter("03_onda1_ryujin_bankai", 16, 64),
            new Chapter("04_onda2a_nevasca_bioma", 34, 48),
            new Chapter("05_onda2a_tempestade_areia", 38, 52),
            new Chapter("06_onda2a_camera_360_caverna_lockon", 18, 64),
            new Chapter("07_onda2b_menu_grafico_e_vfx", 14, 52),
            new Chapter("08_onda2b_combate_parry_hollow", 16, 60),
            new Chapter("09_onda3a_criador_e_inventario", 16, 56),
            new Chapter("10_onda3a_v7_locomocao_e_armadura", 16, 76),
            new Chapter("11_onda3a_lanca_yari_5_combos", 14, 72),
            new Chapter("12_onda3a_npcs_3d_interacao", 18, 56),
            new Chapter("13_onda3b_katana_combos_guarda_dualwield", 16, 76),
            new Chapter("14_onda3b_voo_e_reacoes", 16, 60),
            new Chapter("15_onda3b_quincy_classic_vs_crimson", 16, 76),
            new Chapter("16_onda3b_quincy_vollstandig_e_fps", 16, 60)
    );

    private static boolean initialized = false;
    private static boolean finished = false;
    private static int chapterIdx = -1;
    private static int tickInChapter = 0;
    private static int frameIndex = 0;
    private static Path rootOut;
    private static Path framesRoot;
    private static BufferedWriter metricsWriter;
    private static ExecutorService ioPool;
    private static AppearanceData auditLook;
    private static int lockTargetId = -1;

    private FullAuditQaBootstrap() { }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END || finished) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.hasSingleplayerServer()) return;
        if (!BenihimeQaBootstrap.automatedFinished()) return;

        if (!initialized) {
            initHarness(mc);
            return;
        }

        if (chapterIdx < 0) {
            startChapter(mc, 0);
            return;
        }

        Chapter ch = CHAPTERS.get(chapterIdx);
        tickInChapter++;

        // Execute per-tick live actions inside the active chapter
        driveChapterTick(mc, ch, tickInChapter);

        // Capture frames AFTER warmup
        if (tickInChapter > ch.warmupTicks()) {
            int capTick = tickInChapter - ch.warmupTicks();
            captureFrame(mc, ch, capTick);
            logMetric(mc, ch, capTick);
        }

        // Advance to next chapter when complete
        if (tickInChapter >= ch.warmupTicks() + ch.captureTicks()) {
            cleanupChapter(mc, ch);
            int next = chapterIdx + 1;
            if (next >= CHAPTERS.size()) {
                finishHarness(mc);
            } else {
                startChapter(mc, next);
            }
        }
    }

    private static void initHarness(Minecraft mc) {
        initialized = true;
        Path repoRoot = findRepoRoot(mc.gameDirectory.toPath());
        rootOut = repoRoot.resolve("output").resolve("auditoria_completa_ondas_1_3");
        framesRoot = rootOut.resolve("frames");
        try {
            Files.createDirectories(framesRoot);
            metricsWriter = Files.newBufferedWriter(rootOut.resolve("metrics.csv"), StandardCharsets.UTF_8);
            metricsWriter.write("chapter,tick,fps,v7_enabled,cam_mode,x,y,z,yaw,pitch,on_ground,hurt_time,reiatsu\n");
        } catch (IOException e) {
            LOG.error("FullAuditQa: failed creating output dir", e);
            finished = true;
            return;
        }
        ioPool = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "FullAuditQa-PNGWriter");
            t.setDaemon(true);
            return t;
        });

        mc.options.pauseOnLostFocus = false;
        mc.options.renderDistance().set(8);
        mc.options.hideGui = false;
        mc.getToasts().clear();
        ClientVisualConfig.ATMOSPHERIC_WIND.set(true);
        ClientVisualConfig.RPG_CAMERA_MODE.set(ClientVisualConfig.RpgCameraMode.OTS);
        ClientVisualConfig.RPG_LOCK_ON.set(true);
        ClientVisualConfig.COMBAT_FEEL.set(true);
        ClientVisualConfig.ARTICULATED_HUMANOID.set(true);

        auditLook = new AppearanceData();
        auditLook.applyDefaults(AppearanceCatalog.get(), "shinigami");
        auditLook.setUseVanillaSkin(false);
        auditLook.setSkinLayers3d(true);
        auditLook.setAccSpikyHair(true);
        auditLook.setAccEyepatch(true);
        auditLook.setHairColor(0x1E222E);
        AppearanceClient.preview(mc.player.getUUID(), auditLook);

        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            server.setDifficulty(Difficulty.NORMAL, true);
            ServerLevel level = server.overworld();
            level.getGameRules().getRule(GameRules.RULE_COMMAND_MODIFICATION_BLOCK_LIMIT).set(500000, server);
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            buildAuditArenas(level);
        });
        LOG.info("FullAuditQa initialized -> {}", rootOut.toAbsolutePath());
    }

    private static void buildAuditArenas(ServerLevel level) {
        // Arena 1 (0, -60, 0): Grass, tall grass & foliage pillars for wind/rain audit
        for (int dx = -12; dx <= 12; dx += 2) {
            for (int dz = -12; dz <= 12; dz += 2) {
                if (Math.abs(dx) <= 3 && Math.abs(dz) <= 3) continue;
                level.setBlock(new BlockPos(dx, -60, dz), Blocks.GRASS.defaultBlockState(), 3);
            }
        }
        for (int[] tree : new int[][]{{-6, 6}, {6, 6}, {-8, -4}, {8, -4}}) {
            int tx = tree[0], tz = tree[1];
            for (int dy = 0; dy < 4; dy++) level.setBlock(new BlockPos(tx, -60 + dy, tz), Blocks.OAK_LOG.defaultBlockState(), 3);
            for (int lx = -2; lx <= 2; lx++) {
                for (int lz = -2; lz <= 2; lz++) {
                    for (int ly = 3; ly <= 5; ly++) {
                        if (Math.abs(lx) + Math.abs(lz) <= 3) {
                            level.setBlock(new BlockPos(tx + lx, -60 + ly, tz + lz), Blocks.OAK_LEAVES.defaultBlockState(), 3);
                        }
                    }
                }
            }
        }
        // Cave / Wall Arena (-40, -60, 4) for spring-arm camera test
        for (int x = -43; x <= -37; x++) {
            for (int z = 0; z <= 8; z++) {
                level.setBlock(new BlockPos(x, -56, z), Blocks.STONE.defaultBlockState(), 3);
                if (x == -43 || x == -37 || z == 0) {
                    for (int y = -60; y <= -57; y++) {
                        level.setBlock(new BlockPos(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
                    }
                }
            }
        }
        // Water pool (14, -61, 0..10) for swim test
        for (int x = 12; x <= 17; x++) {
            for (int z = -2; z <= 10; z++) {
                level.setBlock(new BlockPos(x, -61, z), Blocks.WATER.defaultBlockState(), 3);
                level.setBlock(new BlockPos(x, -62, z), Blocks.WATER.defaultBlockState(), 3);
                level.setBlock(new BlockPos(x, -63, z), Blocks.STONE.defaultBlockState(), 3);
            }
        }
    }

    private static void startChapter(Minecraft mc, int idx) {
        chapterIdx = idx;
        tickInChapter = 0;
        frameIndex = 0;
        Chapter ch = CHAPTERS.get(idx);
        try {
            Files.createDirectories(framesRoot.resolve(ch.id()));
        } catch (IOException e) {
            LOG.error("Failed creating frame dir for {}", ch.id(), e);
        }
        LOG.info("FullAuditQa === START CHAPTER {}/{}: {} ===", idx + 1, CHAPTERS.size(), ch.id());

        releaseAllKeys(mc);
        mc.setScreen(null);
        mc.getToasts().clear();
        RpgTargetLock.clear();
        BleachVfxRenderer.clear();
        ClientVisualConfig.ARTICULATED_HUMANOID.set(true);
        ClientVisualConfig.RPG_CAMERA_MODE.set(ClientVisualConfig.RpgCameraMode.OTS);
        AppearanceClient.preview(mc.player.getUUID(), auditLook);
        clearNearbyEntities(mc);

        switch (ch.id()) {
            case "01_onda1_chuva_e_vento" -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                setupEnvAndPlayer(mc, 0.5, -59.0, 0.5, 0F, 6F, 6000, true, true, "minecraft:plains");
                setEquipment(mc, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
            }
            case "02_onda1_benihime_bankai" -> {
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 8F);
                setupEnvAndPlayer(mc, 0.5, -60.0, -6.0, 0F, 8F, 6000, false, false, null);
                setShinigamiKit(mc, CharacterData.BENIHIME, false);
                Vec3 pos = new Vec3(0.5, -60.0, -6.0);
                Vec3 fwd = Vec3.directionFromRotation(0F, 0F);
                BenihimeRenderer.beginFollowing(mc.player.getId(), pos, fwd);
                BenihimeRenderer.accept(new BenihimeFrameS2C(mc.player.getId(), BenihimeFrameS2C.QUEEN, pos, pos, fwd, 0F, 0F, 0));
            }
            case "03_onda1_ryujin_bankai" -> {
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 6F);
                setupEnvAndPlayer(mc, 0.5, -60.0, -18.0, 0F, 6F, 13500, false, false, null);
                setShinigamiKit(mc, CharacterData.RYUJIN, true);
            }
            case "04_onda2a_nevasca_bioma" -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                setupEnvAndPlayer(mc, 80.5, -59.0, 0.5, 0F, 4F, 6000, true, true, "minecraft:snowy_plains");
                setEquipment(mc, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
            }
            case "05_onda2a_tempestade_areia" -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                double windAngleDeg = Math.toDegrees(BleachWindModel.windAngle(
                        mc.level.getGameTime() / 20.0, BleachWindModel.BiomeClimate.DESERT_SANDSTORM));
                float upwindYaw = (float) Math.toDegrees(Math.atan2(Math.cos(Math.toRadians(windAngleDeg)), -Math.sin(Math.toRadians(windAngleDeg))));
                setupEnvAndPlayer(mc, 160.5, -59.0, 8.5, upwindYaw, 4F, 6000, true, true, "minecraft:desert");
            }
            case "06_onda2a_camera_360_caverna_lockon" -> {
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 8F);
                setupEnvAndPlayer(mc, -40.5, -60.0, 5.5, 0F, 6F, 6000, false, false, null);
                setShinigamiKit(mc, CharacterData.SENBONZAKURA, false);
                spawnHollowForLockOn(mc, -40.5, -60.0, 12.5);
            }
            case "07_onda2b_menu_grafico_e_vfx" -> {
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 6F);
                setupEnvAndPlayer(mc, 0.5, -60.0, -6.0, 0F, 6F, 6000, false, false, null);
                setShinigamiKit(mc, CharacterData.RYUJIN, false);
                mc.setScreen(new BleachGraphicsScreen());
            }
            case "08_onda2b_combate_parry_hollow" -> {
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 8F);
                setupEnvAndPlayer(mc, 0.5, -60.0, -28.0, 0F, 8F, 6000, false, false, null);
                setShinigamiKit(mc, CharacterData.RYUJIN, false);
                spawnLiveHollowForCombat(mc, 0.5, -60.0, -23.5);
            }
            case "09_onda3a_criador_e_inventario" -> {
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                setupEnvAndPlayer(mc, 0.5, -60.0, -6.0, 0F, 4F, 6000, false, false, null);
                setEquipment(mc, new ItemStack(ModItems.RYUJIN_JAKKA.get()), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
                var server = mc.getSingleplayerServer();
                var uuid = mc.player.getUUID();
                server.execute(() -> {
                    var p = server.getPlayerList().getPlayer(uuid);
                    if (p != null) PlayerCapability.get(p).ifPresent(d -> {
                        d.getAppearance().load(auditLook.save());
                        d.getAppearance().setAccHorns(true);
                        SyncHelper.full(p);
                    });
                });
                mc.setScreen(new CharacterAppearanceScreen("shinigami", false));
            }
            case "10_onda3a_v7_locomocao_e_armadura" -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(-25F, 10F);
                setupEnvAndPlayer(mc, 0.5, -60.0, -14.0, 0F, 8F, 6000, false, false, null);
                setEquipment(mc, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
            }
            case "11_onda3a_lanca_yari_5_combos" -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                setupEnvAndPlayer(mc, 0.5, -60.0, -14.0, 0F, 4F, 6000, false, false, null);
                setEquipment(mc, new ItemStack(ModItems.SHINIGAMI_YARI.get()), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
            }
            case "12_onda3a_npcs_3d_interacao" -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                setupEnvAndPlayer(mc, -2.5, -60.0, -28.0, 0F, 4F, 6000, false, false, null);
                setEquipment(mc, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
                spawnNpcSemicircle(mc, 0.5, -60.0, -23.0);
            }
            case "13_onda3b_katana_combos_guarda_dualwield" -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                setupEnvAndPlayer(mc, 0.5, -60.0, -14.0, 0F, 5F, 6000, false, false, null);
                setShinigamiKit(mc, CharacterData.RYUJIN, false);
                // Put Ryujin in inv slot 1 first to show sheathed hip scabbard!
                setEquipment(mc, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
                setInvSlot1(mc, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
            }
            case "14_onda3b_voo_e_reacoes" -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                setupEnvAndPlayer(mc, 0.5, -56.5, -14.0, 0F, 6F, 6000, false, false, null);
                setShinigamiKit(mc, CharacterData.HYORINMARU, false);
                setFlying(mc, true);
            }
            case "15_onda3b_quincy_classic_vs_crimson" -> {
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(-12F, 6F);
                setupEnvAndPlayer(mc, 0.5, -60.0, -16.0, 0F, 5F, 6000, false, false, null);
                setQuincyKit(mc, QuincyData.KIT_CLASSIC);
            }
            case "16_onda3b_quincy_vollstandig_e_fps" -> {
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 6F);
                setupEnvAndPlayer(mc, 0.5, -60.0, -16.0, 0F, 5F, 6000, false, false, null);
                setQuincyKit(mc, QuincyData.KIT_CRIMSON);
                grantAndActivateVollstandig(mc);
            }
        }
    }

    private static void driveChapterTick(Minecraft mc, Chapter ch, int t) {
        int capT = t - ch.warmupTicks();
        switch (ch.id()) {
            case "01_onda1_chuva_e_vento" -> {
                // Smooth 180 deg pan across chunks; switch to night halfway
                float yaw = capT <= 0 ? 0F : (capT * 3.2F);
                mc.player.setYRot(yaw);
                mc.player.yHeadRot = yaw;
                if (capT == 28) setDayTime(mc, 18000);
            }
            case "02_onda1_benihime_bankai" -> {
                Vec3 pos = mc.player.position();
                Vec3 fwd = Vec3.directionFromRotation(0F, 0F);
                BenihimeRenderer.accept(new BenihimeFrameS2C(mc.player.getId(), BenihimeFrameS2C.QUEEN, pos, pos, fwd, 0F, 0F, 0));
                if (capT >= 1 && capT <= 24) {
                    mc.options.keyUp.setDown(true);
                    RpgCameraController.steerCameraAngles(capT * 1.5F, 6F);
                } else if (capT == 25) {
                    mc.options.keyUp.setDown(false);
                    mc.options.hideGui = true;
                } else if (capT > 25) {
                    // Orbit smoothly to front view of Benihime marionette & hair
                    RpgCameraController.steerCameraAngles(180F + (capT - 42) * 1.6F, -8F);
                }
            }
            case "03_onda1_ryujin_bankai" -> {
                if (capT == 32) {
                    // Orbit slightly to show skull/fire depth
                    RpgCameraController.steerCameraAngles(24F, 4F);
                }
                if (capT == 52) {
                    // Descend back to sealed form to test clean return to v7!
                    var server = mc.getSingleplayerServer();
                    var uuid = mc.player.getUUID();
                    server.execute(() -> {
                        var p = server.getPlayerList().getPlayer(uuid);
                        if (p != null) PlayerCapability.get(p).ifPresent(d -> FormModeHandler.descend(p, d));
                    });
                }
            }
            case "04_onda2a_nevasca_bioma" -> {
                if (capT > 0) {
                    mc.options.keyUp.setDown(capT <= 24);
                    float yaw = capT * 2.5F;
                    mc.player.setYRot(yaw);
                    mc.player.yHeadRot = yaw;
                }
            }
            case "05_onda2a_tempestade_areia" -> {
                if (capT > 0) {
                    mc.options.keyUp.setDown(capT <= 28);
                    float yaw = mc.player.getYRot() + 1.8F;
                    mc.player.setYRot(yaw);
                    mc.player.yHeadRot = yaw;
                }
            }
            case "06_onda2a_camera_360_caverna_lockon" -> {
                if (capT >= 1 && capT <= 18) {
                    // 360 orbit in OTS
                    RpgCameraController.steerCameraAngles(capT * 20F, 8F);
                } else if (capT == 19) {
                    // Back into cave for spring-arm check
                    RpgCameraController.steerCameraAngles(0F, 6F);
                    teleportPlayer(mc, -40.5, -60.0, 2.2, 0F, 6F);
                } else if (capT == 34) {
                    // Step out and engage Lock-On on Hollow
                    teleportPlayer(mc, -40.5, -60.0, 7.5, 0F, 5F);
                } else if (capT == 38 && lockTargetId >= 0) {
                    RpgTargetLock.lockForQa(lockTargetId);
                } else if (capT >= 40) {
                    mc.options.keyLeft.setDown(true);
                }
            }
            case "07_onda2b_menu_grafico_e_vfx" -> {
                if (capT == 20) {
                    mc.setScreen(null);
                    mc.options.hideGui = true;
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                    teleportPlayer(mc, 0.5, -59.0, -6.0, 0F, 5F);
                } else if (capT == 24) {
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.SHOCKWAVE_BLAST,
                            ReiatsuVfxPalette.Palette.RYUJIN_SOLAR, new Vec3(0.5, -59.2, 5.5), 4.4F, 1.35F));
                } else if (capT == 36) {
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.REISHI_PILLAR,
                            ReiatsuVfxPalette.Palette.QUINCY_REISHI, new Vec3(-3.5, -60.0, 6.0), 3.4F, 1.3F));
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.CRIMSON_BURST,
                            ReiatsuVfxPalette.Palette.BENIHIME_CRIMSON, new Vec3(4.0, -59.2, 6.0), 3.8F, 1.3F));
                }
            }
            case "08_onda2b_combate_parry_hollow" -> {
                if (capT == 8 || capT == 14) {
                    requestGuard(mc, true);
                } else if (capT == 22) {
                    requestGuard(mc, false);
                    triggerSwing(mc);
                } else if (capT == 34) {
                    triggerDodge(mc);
                } else if (capT == 44) {
                    triggerSwing(mc);
                }
            }
            case "09_onda3a_criador_e_inventario" -> {
                // Keep CharacterAppearanceScreen open for first 28 frames, then switch to real InventoryScreen!
                if (capT == 28) {
                    mc.setScreen(new InventoryScreen(mc.player));
                }
            }
            case "10_onda3a_v7_locomocao_e_armadura" -> {
                if (capT >= 1 && capT <= 14) {
                    mc.options.keyUp.setDown(true);
                    mc.options.keySprint.setDown(false);
                } else if (capT >= 15 && capT <= 28) {
                    mc.options.keyUp.setDown(true);
                    mc.options.keySprint.setDown(true);
                    if (capT == 22) mc.options.keyJump.setDown(true);
                    else mc.options.keyJump.setDown(false);
                } else if (capT >= 29 && capT <= 42) {
                    mc.options.keySprint.setDown(false);
                    mc.options.keyJump.setDown(false);
                    mc.options.keyShift.setDown(true);
                    mc.options.keyUp.setDown(true);
                } else if (capT == 43) {
                    releaseAllKeys(mc);
                    // Drop into water pool for real swim animation!
                    teleportPlayer(mc, 14.5, -61.5, 0.5, 0F, 6F);
                    mc.options.keyUp.setDown(true);
                    mc.options.keySprint.setDown(true);
                } else if (capT == 58) {
                    releaseAllKeys(mc);
                    // Equip full Netherite armor on dry land
                    teleportPlayer(mc, 0.5, -60.0, -14.0, 0F, 6F);
                    RpgCameraController.steerCameraAngles(150F, 8F);
                    setEquipment(mc, new ItemStack(ModItems.RYUJIN_JAKKA.get()), ItemStack.EMPTY,
                            new ItemStack(Items.NETHERITE_HELMET), new ItemStack(Items.NETHERITE_CHESTPLATE),
                            new ItemStack(Items.NETHERITE_LEGGINGS), new ItemStack(Items.NETHERITE_BOOTS));
                } else if (capT == 67) {
                    // Swap chestplate for Elytra
                    RpgCameraController.steerCameraAngles(20F, 10F);
                    setEquipment(mc, new ItemStack(ModItems.RYUJIN_JAKKA.get()), ItemStack.EMPTY,
                            new ItemStack(Items.NETHERITE_HELMET), new ItemStack(Items.ELYTRA),
                            new ItemStack(Items.NETHERITE_LEGGINGS), new ItemStack(Items.NETHERITE_BOOTS));
                }
            }
            case "11_onda3a_lanca_yari_5_combos" -> {
                if (capT >= 1 && capT <= 14) {
                    mc.options.keyUp.setDown(true);
                } else if (capT == 15) {
                    releaseAllKeys(mc);
                    requestGuard(mc, true);
                } else if (capT == 24) {
                    requestGuard(mc, false);
                    triggerSwing(mc); // Combo 1
                } else if (capT == 34 || capT == 44 || capT == 54 || capT == 64) {
                    triggerSwing(mc); // Combos 2, 3, 4, 5
                }
            }
            case "12_onda3a_npcs_3d_interacao" -> {
                // Strafe right in front of the 6 NPCs so their heads rotate to follow the player
                if (capT > 0) {
                    double x = -3.0 + (capT / 56.0) * 7.0;
                    teleportPlayer(mc, x, -60.0, -28.0, 0F, 4F);
                }
            }
            case "13_onda3b_katana_combos_guarda_dualwield" -> {
                if (capT == 12) {
                    // Draw sword into main hand -> 3-hit combo!
                    setInvSlot1(mc, ItemStack.EMPTY);
                    setEquipment(mc, new ItemStack(ModItems.RYUJIN_JAKKA.get()), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
                } else if (capT == 16 || capT == 25 || capT == 34) {
                    triggerSwing(mc); // Katana 1, 2, 3 finisher
                } else if (capT == 44) {
                    requestGuard(mc, true); // Katana Guard
                } else if (capT == 52) {
                    requestGuard(mc, false);
                    setActionCharging(mc, true); // Reiatsu Charge stance
                } else if (capT == 60) {
                    setActionCharging(mc, false);
                    // Dual-Wield (Senbon + Benihime)
                    setEquipment(mc, new ItemStack(ModItems.SENBONZAKURA.get()), new ItemStack(ModItems.BENIHIME.get()),
                            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
                } else if (capT == 66) {
                    triggerSwing(mc); // Dual-Wield Slash!
                } else if (capT == 71) {
                    // Zaraki Nozarashi carry check
                    setShinigamiKit(mc, CharacterData.NOZARASHI, false);
                    setEquipment(mc, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
                    setInvSlot1(mc, new ItemStack(ModItems.NOZARASHI.get()));
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                }
            }
            case "14_onda3b_voo_e_reacoes" -> {
                if (capT >= 12 && capT <= 24) {
                    mc.options.keyUp.setDown(true);
                    mc.options.keySprint.setDown(true); // air_sprint
                } else if (capT >= 25 && capT <= 35) {
                    releaseAllKeys(mc);
                    mc.options.keyShift.setDown(true); // air_descend
                } else if (capT == 36) {
                    releaseAllKeys(mc);
                    setFlying(mc, false);
                    teleportPlayer(mc, 0.5, -60.0, -14.0, 0F, 5F);
                } else if (capT == 40) {
                    triggerHurt(mc); // hurt_recoil + red flash
                } else if (capT == 48) {
                    triggerDodge(mc); // dodge_dash
                } else if (capT == 55) {
                    triggerGuardBreak(mc); // guard_break_stagger
                }
            }
            case "15_onda3b_quincy_classic_vs_crimson" -> {
                if (capT >= 2 && capT <= 14) {
                    mc.options.keyUse.setDown(true); // Classic bow aim
                } else if (capT == 15) {
                    mc.options.keyUse.setDown(false); // Classic bow release
                } else if (capT == 20) {
                    executeQuincySlot(mc, 1); // Seele Schneider
                } else if (capT == 28) {
                    executeQuincySlot(mc, 2); // Licht Regen
                } else if (capT == 38) {
                    // Switch to 2nd Quincy Kit (Crimson Sternritter)!
                    setQuincyKit(mc, QuincyData.KIT_CRIMSON);
                } else if (capT >= 42 && capT <= 52) {
                    mc.options.keyUse.setDown(true); // Crimson bow aim
                } else if (capT == 53) {
                    mc.options.keyUse.setDown(false); // Crimson bow release
                } else if (capT == 58) {
                    executeQuincySlot(mc, 1); // Blut Lanze
                } else if (capT == 64) {
                    executeQuincySlot(mc, 3); // Blut Vene Step
                } else if (capT == 70) {
                    executeQuincySlot(mc, 4); // Heilig Nova
                }
            }
            case "16_onda3b_quincy_vollstandig_e_fps" -> {
                if (capT == 20) {
                    // End Vollstandig & measure FPS with v7 ON
                    stopVollstandig(mc);
                    ClientVisualConfig.ARTICULATED_HUMANOID.set(true);
                } else if (capT == 40) {
                    // Switch v7 OFF to compare FPS against vanilla!
                    ClientVisualConfig.ARTICULATED_HUMANOID.set(false);
                }
            }
        }
    }

    private static void cleanupChapter(Minecraft mc, Chapter ch) {
        releaseAllKeys(mc);
        mc.setScreen(null);
        RpgTargetLock.clear();
        setFlying(mc, false);
        requestGuard(mc, false);
        setActionCharging(mc, false);
        stopVollstandig(mc);
        if ("03_onda1_ryujin_bankai".equals(ch.id())) {
            var server = mc.getSingleplayerServer();
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                if (p != null) PlayerCapability.get(p).ifPresent(d -> DevKitService.resetCombat(p, d, true));
            });
        }
        LOG.info("FullAuditQa === END CHAPTER {} ({} frames captured) ===", ch.id(), frameIndex);
    }

    private static void finishHarness(Minecraft mc) {
        finished = true;
        releaseAllKeys(mc);
        AppearanceClient.endPreview();
        ClientVisualConfig.ARTICULATED_HUMANOID.set(true);
        try {
            if (metricsWriter != null) metricsWriter.close();
        } catch (IOException ignored) { }
        if (ioPool != null) {
            ioPool.shutdown();
            try {
                ioPool.awaitTermination(30, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) { }
        }
        LOG.info("FullAuditQa: ALL 16 CHAPTERS COMPLETE -> {}", rootOut.toAbsolutePath());
        mc.stop();
    }

    private static void captureFrame(Minecraft mc, Chapter ch, int capTick) {
        frameIndex++;
        NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        Path target = framesRoot.resolve(ch.id()).resolve(String.format(Locale.ROOT, "frame_%04d.png", frameIndex));
        ioPool.submit(() -> {
            try {
                img.writeToFile(target);
            } catch (IOException e) {
                LOG.error("Failed writing frame {}", target, e);
            } finally {
                img.close();
            }
        });
    }

    private static void logMetric(Minecraft mc, Chapter ch, int capTick) {
        if (metricsWriter == null || mc.player == null) return;
        float reiatsu = PlayerCapability.get(mc.player).map(d -> d.getResources().getCurrentReiatsu()).orElse(-1F);
        try {
            metricsWriter.write(String.format(Locale.ROOT,
                    "%s,%d,%d,%s,%s,%.2f,%.2f,%.2f,%.1f,%.1f,%s,%d,%.1f\n",
                    ch.id(), capTick, mc.getFps(),
                    ClientVisualConfig.ARTICULATED_HUMANOID.get(),
                    ClientVisualConfig.RPG_CAMERA_MODE.get().name(),
                    mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    mc.player.getYRot(), mc.player.getXRot(),
                    mc.player.onGround(), mc.player.hurtTime, reiatsu));
        } catch (IOException ignored) { }
    }

    // --- Helper routines (all server-authoritative where needed) ---

    private static void releaseAllKeys(Minecraft mc) {
        mc.options.keyUp.setDown(false);
        mc.options.keyDown.setDown(false);
        mc.options.keyLeft.setDown(false);
        mc.options.keyRight.setDown(false);
        mc.options.keySprint.setDown(false);
        mc.options.keyJump.setDown(false);
        mc.options.keyShift.setDown(false);
        mc.options.keyUse.setDown(false);
        if (mc.player != null) mc.player.stopUsingItem();
    }

    private static void setupEnvAndPlayer(Minecraft mc, double x, double y, double z, float yaw, float pitch,
                                          long dayTime, boolean rain, boolean thunder, String biome) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            level.setDayTime(dayTime);
            level.setWeatherParameters(rain ? 0 : 12000, rain ? 12000 : 0, rain, thunder);
            var p = server.getPlayerList().getPlayer(uuid);
            if (p != null) {
                p.setDeltaMovement(Vec3.ZERO);
                p.teleportTo(level, x, y, z, yaw, pitch);
                p.setYHeadRot(yaw);
                p.setYBodyRot(yaw);
                if (biome != null) {
                    int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
                    String cmd = String.format(Locale.ROOT, "fillbiome %d -64 %d %d 120 %d %s",
                            bx - 48, bz - 48, bx + 48, bz + 48, biome);
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), cmd);
                }
            }
        });
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yHeadRot = yaw;
        mc.player.yBodyRot = yaw;
    }

    private static void teleportPlayer(Minecraft mc, double x, double y, double z, float yaw, float pitch) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p != null) {
                p.teleportTo(server.overworld(), x, y, z, yaw, pitch);
                p.setYHeadRot(yaw);
                p.setYBodyRot(yaw);
            }
        });
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yHeadRot = yaw;
        mc.player.yBodyRot = yaw;
    }

    private static void setDayTime(Minecraft mc, long time) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> server.overworld().setDayTime(time));
    }

    private static void setEquipment(Minecraft mc, ItemStack main, ItemStack off,
                                     ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p == null) return;
            p.setItemSlot(EquipmentSlot.MAINHAND, main.copy());
            p.setItemSlot(EquipmentSlot.OFFHAND, off.copy());
            p.setItemSlot(EquipmentSlot.HEAD, head.copy());
            p.setItemSlot(EquipmentSlot.CHEST, chest.copy());
            p.setItemSlot(EquipmentSlot.LEGS, legs.copy());
            p.setItemSlot(EquipmentSlot.FEET, feet.copy());
        });
    }

    private static void setInvSlot1(Minecraft mc, ItemStack stack) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p != null) {
                p.getInventory().setItem(1, stack.copy());
                PlayerCapability.get(p).ifPresent(d -> {
                    d.getCharacter().setCarryState(stack.isEmpty() ? 0 : 1);
                    SyncHelper.appearance(p);
                });
            }
        });
    }

    private static void setShinigamiKit(Minecraft mc, String identity, boolean triggerBankai) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p == null) return;
            PlayerCapability.get(p).ifPresent(d -> {
                DevKitService.shinigami(p, d, identity);
                DevKitService.cheatsAll(p, d);
                if (triggerBankai) {
                    d.getCharacter().setSelectedForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_BANKAI);
                    FormModeHandler.attemptTransform(p, d);
                }
                SyncHelper.full(p);
                SyncHelper.appearance(p);
            });
        });
    }

    private static void setQuincyKit(Minecraft mc, String kitId) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p == null) return;
            PlayerCapability.get(p).ifPresent(d -> {
                DevKitService.quincy(p, d, kitId);
                d.getStatus().clearCooldowns();
                d.getResources().setCurrentReiatsu(d.getResources().getMaxReiatsu());
                SyncHelper.full(p);
                SyncHelper.appearance(p);
            });
        });
    }

    private static void executeQuincySlot(Minecraft mc, int slot) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p == null) return;
            PlayerCapability.get(p).ifPresent(d -> {
                d.getStatus().clearCooldowns();
                d.getResources().setCurrentReiatsu(d.getResources().getMaxReiatsu());
                QuincyTechniqueService.executeSlot(p, d, slot, 1, 0);
            });
        });
    }

    private static void grantAndActivateVollstandig(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p == null) return;
            PlayerCapability.get(p).ifPresent(d -> {
                d.getQuincy().grantVollstandig();
                d.getResources().setCurrentReiatsu(d.getResources().getMaxReiatsu());
                QuincyVollstandigService.toggle(p, d);
                SyncHelper.full(p);
                SyncHelper.appearance(p);
            });
        });
    }

    private static void stopVollstandig(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p == null) return;
            PlayerCapability.get(p).ifPresent(d -> QuincyVollstandigService.stop(p, d));
        });
    }

    private static void requestGuard(Minecraft mc, boolean active) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p == null) return;
            PlayerCapability.get(p).ifPresent(d -> {
                if (active) d.getGuard().request(server.overworld().getGameTime());
                else d.getGuard().release();
                SyncHelper.full(p);
                SyncHelper.appearance(p);
            });
        });
    }

    private static void setActionCharging(Minecraft mc, boolean charging) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p == null) return;
            PlayerCapability.get(p).ifPresent(d -> {
                d.getStatus().setActionCharging(charging);
                SyncHelper.full(p);
            });
        });
    }

    private static void setFlying(Minecraft mc, boolean flying) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p == null) return;
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = flying;
            p.onUpdateAbilities();
        });
        if (mc.player != null) mc.player.getAbilities().flying = flying;
    }

    private static void triggerSwing(Minecraft mc) {
        if (mc.player != null) mc.player.swing(InteractionHand.MAIN_HAND);
    }

    private static void triggerHurt(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p != null) {
                p.hurt(server.overworld().damageSources().generic(), 2.0F);
                p.setHealth(p.getMaxHealth());
            }
        });
    }

    private static void triggerDodge(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p != null) PlayerCapability.get(p).ifPresent(d -> {
                d.getStatus().beginDodge(new Vec3(0, 0, 1), server.overworld().getGameTime());
                SyncHelper.full(p);
            });
        });
    }

    private static void triggerGuardBreak(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(uuid);
            if (p != null) PlayerCapability.get(p).ifPresent(d -> {
                d.getGuard().request(server.overworld().getGameTime());
                d.getGuard().absorb(999.0F);
                SyncHelper.full(p);
                SyncHelper.appearance(p);
            });
        });
    }

    private static void spawnHollowForLockOn(Minecraft mc, double x, double y, double z) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            HollowEntity h = ModEntities.HOLLOW.get().create(level);
            if (h != null) {
                h.moveTo(x, y, z, 180F, 0F);
                h.setNoAi(true);
                level.addFreshEntity(h);
                lockTargetId = h.getId();
            }
        });
    }

    private static void spawnLiveHollowForCombat(Minecraft mc, double x, double y, double z) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            HollowEntity h = ModEntities.HOLLOW.get().create(level);
            if (h != null) {
                h.moveTo(x, y, z, 180F, 0F);
                h.setNoAi(false); // LIVE AI so we observe real Hollow approach & attack!
                level.addFreshEntity(h);
            }
        });
    }

    private static void spawnNpcSemicircle(Minecraft mc, double cx, double y, double cz) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            List<String> ids = List.of("kenpachi", "kyoraku", "ulquiorra", "ichigo", "rukia", "byakuya");
            for (int i = 0; i < ids.size(); i++) {
                var reg = ModEntities.questNpcs().get(ids.get(i));
                if (reg == null || !reg.isPresent()) continue;
                QuestNpcEntity npc = reg.get().create(level);
                if (npc == null) continue;
                double offset = (i - 2.5) * 1.45;
                npc.moveTo(cx + offset, y, cz + Math.abs(offset) * 0.25, 180F, 0F);
                npc.setNoAi(false); // Live look-at-player AI so heads turn!
                level.addFreshEntity(npc);
            }
        });
    }

    private static void clearNearbyEntities(Minecraft mc) {
        lockTargetId = -1;
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            AABB box = new AABB(-220, -64, -120, 220, 120, 120);
            for (Entity e : level.getEntitiesOfClass(Entity.class, box)) {
                if (e instanceof HollowEntity || e instanceof HollowBossEntity || e instanceof QuestNpcEntity
                        || e instanceof QuincyArrowEntity) {
                    e.discard();
                }
            }
        });
    }

    private static Path findRepoRoot(Path gameDir) {
        Path p = gameDir.toAbsolutePath().normalize();
        for (int i = 0; i < 4 && p != null; i++) {
            if (p.resolve("build.gradle").toFile().isFile()) return p;
            p = p.getParent();
        }
        return gameDir;
    }
}
