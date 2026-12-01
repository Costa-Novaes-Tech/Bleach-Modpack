package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.appearance.AppearanceClient;
import com.bleachmod.client.particle.BleachVfxRenderer;
import com.bleachmod.common.appearance.AppearanceCatalog;
import com.bleachmod.common.appearance.AppearanceData;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.VfxBurstS2C;
import com.bleachmod.common.quincy.QuincyData;
import com.bleachmod.common.visual.ReiatsuVfxPalette;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.commands.DevKitService;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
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
 * DEV-ONLY Onda 3C Visual Verification Harness (-Dbleachmod.onda3cQa=true).
 * Captures 8 real-gameplay video chapters + 24 keyframes into output/onda3c_audit/ verifying EVERY
 * Onda 3C fix with live Forge + Oculus + Photon 1.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class Onda3cQaBootstrap {
    private static final Logger LOG = LogUtils.getLogger();
    private static final boolean ENABLED = !FMLEnvironment.production && Boolean.getBoolean("bleachmod.onda3cQa");

    private record Chapter(String id, int warmupTicks, int captureTicks) { }

    private static final List<Chapter> CHAPTERS = List.of(
            new Chapter("01_yari_3d_e_combo_5_golpes", 24, 96),
            new Chapter("02_quincy_ads_mira_e_arco_carmesim", 16, 84),
            new Chapter("03_zanpakutos_individuais_v7", 14, 230),
            new Chapter("04_acessorios_3d_sem_conflito", 14, 60),
            new Chapter("05_tempestade_areia_envolvente", 38, 68),
            new Chapter("06_vollstandig_explosao_de_luz", 14, 66),
            new Chapter("07_vfx_led_neon_e_photon", 14, 72),
            new Chapter("08_sobrevivencia_parry_dano_inventario", 16, 72)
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
    private static AppearanceData baseLook;

    private Onda3cQaBootstrap() { }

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
        driveChapterTick(mc, ch, tickInChapter);

        if (tickInChapter > ch.warmupTicks()) {
            int capTick = tickInChapter - ch.warmupTicks();
            captureFrame(mc, ch, capTick);
            logMetric(mc, ch, capTick);
        }

        if (tickInChapter >= ch.warmupTicks() + ch.captureTicks()) {
            cleanupChapter(mc);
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
        rootOut = repoRoot.resolve("output").resolve("onda3c_audit");
        framesRoot = rootOut.resolve("frames");
        try {
            Files.createDirectories(framesRoot);
            metricsWriter = Files.newBufferedWriter(rootOut.resolve("metrics.csv"), StandardCharsets.UTF_8);
            metricsWriter.write("chapter,tick,fps,v7_enabled,cam_mode,x,y,z,yaw,pitch,hurt_time\n");
        } catch (IOException e) {
            LOG.error("Onda3cQa: failed creating output dir", e);
            finished = true;
            return;
        }
        ioPool = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "Onda3cQa-PNGWriter");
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

        baseLook = new AppearanceData();
        baseLook.applyDefaults(AppearanceCatalog.get(), "shinigami");
        baseLook.setUseVanillaSkin(false);
        baseLook.setSkinLayers3d(true);
        baseLook.setAccSpikyHair(true);
        baseLook.setAccEyepatch(true);
        baseLook.setHairColor(0x1C1C24);
        AppearanceClient.preview(mc.player.getUUID(), baseLook);

        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            server.setDifficulty(Difficulty.NORMAL, true);
            ServerLevel level = server.overworld();
            level.getGameRules().getRule(GameRules.RULE_COMMAND_MODIFICATION_BLOCK_LIMIT).set(500000, server);
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            // Build desert floor at (60, -61, 0) for enveloping sandstorm chapter
            for (int dx = -24; dx <= 24; dx++) {
                for (int dz = -24; dz <= 24; dz++) {
                    level.setBlock(new BlockPos(60 + dx, -61, dz), Blocks.SAND.defaultBlockState(), 3);
                }
            }
            for (int[] dune : new int[][]{{48, -8}, {72, -10}, {54, 14}, {68, 12}}) {
                level.setBlock(new BlockPos(dune[0], -60, dune[1]), Blocks.SANDSTONE.defaultBlockState(), 3);
                level.setBlock(new BlockPos(dune[0], -59, dune[1]), Blocks.SANDSTONE.defaultBlockState(), 3);
            }
        });
        LOG.info("Onda3cQa initialized -> {}", rootOut.toAbsolutePath());
    }

    private static void startChapter(Minecraft mc, int idx) {
        chapterIdx = idx;
        tickInChapter = 0;
        frameIndex = 0;
        Chapter ch = CHAPTERS.get(idx);
        try {
            Files.createDirectories(framesRoot.resolve(ch.id()));
        } catch (IOException ignored) { }

        LOG.info("=== Onda3cQa START CHAPTER {}/{}: {} ===", idx + 1, CHAPTERS.size(), ch.id());
        mc.setScreen(null);
        mc.options.hideGui = false;
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        ClientVisualConfig.ARTICULATED_HUMANOID.set(true);
        ClientVisualConfig.RPG_CAMERA_MODE.set(ClientVisualConfig.RpgCameraMode.OTS);
        BleachVfxRenderer.clear();
        QuincyVollstandigVisuals.accept(mc.player.getId(), new CompoundTag());
        AppearanceClient.preview(mc.player.getUUID(), baseLook);

        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            var sp = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
            if (sp == null) return;
            ServerLevel level = sp.serverLevel();
            sp.setGameMode(GameType.CREATIVE);
            sp.getAbilities().flying = false;
            sp.onUpdateAbilities();
            sp.setHealth(sp.getMaxHealth());
            sp.stopUsingItem();
            for (Entity e : level.getEntities(sp, new AABB(sp.blockPosition()).inflate(48))) {
                if (e instanceof HollowEntity) e.discard();
            }
            for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                sp.setItemSlot(slot, ItemStack.EMPTY);
            }
            sp.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

            switch (ch.id()) {
                case "01_yari_3d_e_combo_5_golpes" -> {
                    level.setDayTime(5500);
                    level.setWeatherParameters(6000, 0, false, false);
                    applyShinigami(sp, CharacterData.RYUJIN);
                    sp.teleportTo(level, 0.5, -60.0, 0.5, 0.0F, 6.0F);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SHINIGAMI_YARI.get()));
                }
                case "02_quincy_ads_mira_e_arco_carmesim" -> {
                    level.setDayTime(6000);
                    level.setWeatherParameters(6000, 0, false, false);
                    applyQuincy(sp, QuincyData.KIT_CRIMSON);
                    sp.teleportTo(level, 0.5, -60.0, 0.5, 0.0F, 4.0F);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.QUINCY_BOW.get()));
                }
                case "03_zanpakutos_individuais_v7" -> {
                    level.setDayTime(5800);
                    level.setWeatherParameters(6000, 0, false, false);
                    applyShinigami(sp, CharacterData.RYUJIN);
                    sp.teleportTo(level, 0.5, -60.0, 0.5, 0.0F, 6.0F);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
                }
                case "04_acessorios_3d_sem_conflito" -> {
                    level.setDayTime(5600);
                    level.setWeatherParameters(6000, 0, false, false);
                    applyShinigami(sp, CharacterData.RYUJIN);
                    sp.teleportTo(level, 0.5, -60.0, 0.5, 180.0F, 8.0F);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                }
                case "05_tempestade_areia_envolvente" -> {
                    level.setDayTime(6200);
                    sp.teleportTo(level, 60.5, -60.0, 0.5, 0.0F, 4.0F);
                    // Safe fillbiome volume: 97 * 45 * 97 = 423,405 < 500,000!
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
                            "fillbiome 12 -64 -48 108 -20 48 minecraft:desert");
                    level.setWeatherParameters(0, 6000, true, true);
                    applyShinigami(sp, CharacterData.RYUJIN);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
                }
                case "06_vollstandig_explosao_de_luz" -> {
                    level.setDayTime(17500); // Night sky so emissive light pillar + Oculus bloom shine dramatically!
                    level.setWeatherParameters(6000, 0, false, false);
                    applyQuincy(sp, QuincyData.KIT_CLASSIC);
                    sp.teleportTo(level, 0.5, -60.0, 0.5, 0.0F, 6.0F);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.QUINCY_BOW.get()));
                }
                case "07_vfx_led_neon_e_photon" -> {
                    level.setDayTime(6000);
                    level.setWeatherParameters(6000, 0, false, false);
                    applyShinigami(sp, CharacterData.RYUJIN);
                    sp.teleportTo(level, 0.5, -60.0, 0.5, 0.0F, 8.0F);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
                }
                case "08_sobrevivencia_parry_dano_inventario" -> {
                    level.setDayTime(6000);
                    level.setWeatherParameters(6000, 0, false, false);
                    applyShinigami(sp, CharacterData.RYUJIN);
                    sp.setGameMode(GameType.SURVIVAL);
                    sp.setHealth(sp.getMaxHealth());
                    sp.teleportTo(level, 0.5, -60.0, 0.5, 0.0F, 8.0F);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
                    HollowEntity h = ModEntities.HOLLOW.get().create(level);
                    if (h != null) {
                        h.moveTo(0.5, -60.0, 3.0, 180.0F, 0.0F);
                        h.setTarget(sp);
                        level.addFreshEntity(h);
                    }
                }
            }
            SyncHelper.full(sp);
            SyncHelper.appearance(sp);
        });
    }

    private static void applyShinigami(net.minecraft.server.level.ServerPlayer sp, String identity) {
        PlayerCapability.get(sp).ifPresent(d -> {
            DevKitService.shinigami(sp, d, identity);
            DevKitService.cheatsAll(sp, d);
        });
    }

    private static void applyQuincy(net.minecraft.server.level.ServerPlayer sp, String kitId) {
        PlayerCapability.get(sp).ifPresent(d -> {
            DevKitService.quincy(sp, d, kitId);
            d.getStatus().clearCooldowns();
            d.getResources().setCurrentReiatsu(d.getResources().getMaxReiatsu());
        });
    }

    private static void driveChapterTick(Minecraft mc, Chapter ch, int t) {
        var p = mc.player;
        var server = mc.getSingleplayerServer();
        int cap = t - ch.warmupTicks();

        switch (ch.id()) {
            case "01_yari_3d_e_combo_5_golpes" -> {
                // Orbit slowly around front-side so 3D Yari blade & full 5-hit combo arcs are unmistakably clear
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                p.setYRot(-28.0F + (t * 0.45F));
                p.yBodyRot = p.getYRot();
                p.setXRot(8.0F);
                // Space 5 strikes by 18 ticks each so every 15-20 tick animation plays completely!
                if (cap == 4 || cap == 22 || cap == 40 || cap == 58 || cap == 76) {
                    p.swing(InteractionHand.MAIN_HAND);
                }
            }
            case "02_quincy_ads_mira_e_arco_carmesim" -> {
                // First 8 ticks: quincy_bow_idle; ticks 9..34: front 3/4 view showing 3D Crimson Bow + IK bowstring draw + release!
                // Remaining ticks: 3rd-person OTS back view proving ADS camera zoom + QuincyAimHud crosshair & charge ring!
                if (cap < 36) {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                    p.setYRot(-28.0F);
                    p.yBodyRot = -28.0F;
                    p.setXRot(6.0F);
                } else {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    p.setYRot(0.0F);
                    p.yBodyRot = 0.0F;
                    p.setXRot(4.0F);
                }
                boolean holdBow = (cap >= 9 && cap <= 30) || (cap >= 38 && cap <= 66);
                mc.options.keyUse.setDown(holdBow);
                if ((cap == 9 || cap == 38) && mc.gameMode != null) {
                    mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
                }
                if ((cap == 31 || cap == 67) && mc.gameMode != null) {
                    mc.gameMode.releaseUsingItem(p);
                }
            }
            case "03_zanpakutos_individuais_v7" -> {
                // 42 ticks per Zanpakutō: 8t idle stance + full 3-hit individual combo (slash_1, slash_2, slash_3)!
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                p.setYRot(-30.0F + (float) Math.sin(cap * 0.07) * 24.0F);
                p.yBodyRot = p.getYRot();
                p.setXRot(6.0F);
                // 1. Ryūjin Jakka (2H Imperial Kendo: Chūdan idle -> R->L cleave -> L->R cut -> Jōdan Overhead Slam)
                if (cap == 1) switchZanpakuto(server, CharacterData.RYUJIN, ModItems.RYUJIN_JAKKA.get());
                if (cap == 9 || cap == 20 || cap == 31) p.swing(InteractionHand.MAIN_HAND);
                // 2. Benihime (1H Fencing: Saya hip idle -> Deep lunge -> Crimson backhand -> Rising Chikasumi)
                if (cap == 45) switchZanpakuto(server, CharacterData.BENIHIME, ModItems.BENIHIME.get());
                if (cap == 53 || cap == 64 || cap == 75) p.swing(InteractionHand.MAIN_HAND);
                // 3. Hyōrinmaru (2H Agile Prodigy: Low Waki-gamae -> Diag frost -> Rising uppercut -> Spin)
                if (cap == 89) switchZanpakuto(server, CharacterData.HYORINMARU, ModItems.HYORINMARU.get());
                if (cap == 97 || cap == 108 || cap == 119) p.swing(InteractionHand.MAIN_HAND);
                // 4. Senbonzakura (1H Aristocrat: Left hand BEHIND BACK across vertical guard + all 3 surgical strikes!)
                if (cap == 133) switchZanpakuto(server, CharacterData.SENBONZAKURA, ModItems.SENBONZAKURA.get());
                if (cap == 141 || cap == 152 || cap == 163) p.swing(InteractionHand.MAIN_HAND);
                // 5. Nozarashi (1H Wild Beast brawler fist -> Hit 1/2 wild swings -> Hit 3 2H KENDO SKY-SPLITTER!)
                if (cap == 176) switchZanpakuto(server, CharacterData.NOZARASHI, ModItems.NOZARASHI.get());
                if (cap == 183 || cap == 197 || cap == 211) p.swing(InteractionHand.MAIN_HAND);
            }
            case "04_acessorios_3d_sem_conflito" -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                p.setYRot(180.0F + (float) Math.sin(t * 0.08) * 32.0F);
                p.yBodyRot = p.getYRot();
                p.setXRot(8.0F);
                if (t == 4) {
                    // Test hair:ichigo with custom dark color + ALL 5 3D accessories (proves zero orange bleed, zero Hat/Eyepatch z-conflict!)
                    AppearanceData fullAcc = new AppearanceData();
                    fullAcc.applyDefaults(AppearanceCatalog.get(), "shinigami");
                    fullAcc.setUseVanillaSkin(false);
                    fullAcc.setSkinLayers3d(true);
                    fullAcc.setHairColor(0x1C1C24);
                    fullAcc.setAccHorns(true);
                    fullAcc.setAccFaceBangs(true);
                    fullAcc.setAccSpikyHair(true);
                    fullAcc.setAccBeard(true);
                    fullAcc.setAccEyepatch(true);
                    AppearanceClient.preview(p.getUUID(), fullAcc);
                }
                if (cap == 22) {
                    // Also verify "Original" (hairColor = -1) auto-matches Ichigo orange (#FF7B14) on 3D hair/bangs/beard!
                    AppearanceData autoMatch = new AppearanceData();
                    autoMatch.applyDefaults(AppearanceCatalog.get(), "shinigami");
                    autoMatch.setUseVanillaSkin(false);
                    autoMatch.setSkinLayers3d(true);
                    autoMatch.setHairColor(AppearanceData.PIECE_DEFAULT);
                    autoMatch.setAccSpikyHair(true);
                    autoMatch.setAccFaceBangs(true);
                    autoMatch.setAccEyepatch(true);
                    AppearanceClient.preview(p.getUUID(), autoMatch);
                }
                if (cap == 40) {
                    // Toggle v7 OFF to prove VanillaPlayerSkinLayers3DLayer mirrors 3D accessories onto vanilla PlayerModel!
                    ClientVisualConfig.ARTICULATED_HUMANOID.set(false);
                }
            }
            case "05_tempestade_areia_envolvente" -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                // Slowly sweep camera 220 degrees across the desert to prove 360-degree enveloping sandstorm + Haboob wall!
                p.setYRot(-60.0F + cap * 3.2F);
                p.yBodyRot = p.getYRot();
                p.setXRot(4.0F);
            }
            case "06_vollstandig_explosao_de_luz" -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                p.setYRot(-20.0F + cap * 0.45F);
                p.yBodyRot = p.getYRot();
                p.setXRot(4.0F);
                if (cap == 1) {
                    // Start right at buildup age=144 so age=160 COMMIT light explosion hits right at cap=17!
                    CompoundTag tag = new CompoundTag();
                    tag.putInt("age", 144);
                    tag.putBoolean("active", true);
                    tag.putBoolean("crimson", false);
                    tag.putDouble("x", p.getX());
                    tag.putDouble("y", p.getY());
                    tag.putDouble("z", p.getZ());
                    tag.putInt("shotAge", 120);
                    tag.putFloat("yaw", p.getYRot());
                    tag.putInt("steps", 3);
                    QuincyVollstandigVisuals.accept(p.getId(), tag);
                }
                if (cap == 17) {
                    // Exact COMMIT burst synced with QuincyVollstandigService!
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.REISHI_PILLAR,
                            ReiatsuVfxPalette.Palette.QUINCY_REISHI, p.position(), 3.2F, 1.45F));
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.SHOCKWAVE_BLAST,
                            ReiatsuVfxPalette.Palette.QUINCY_GOLD, p.position().add(0, 0.9, 0), 3.6F, 1.25F));
                    server.execute(() -> {
                        var sp = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
                        if (sp != null) {
                            sp.serverLevel().sendParticles(ParticleTypes.FLASH, sp.getX(), sp.getY() + 1.3, sp.getZ(), 2, 0.1, 0.1, 0.1, 0.0);
                            sp.serverLevel().sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 64, 1.6, 2.8, 1.6, 0.24);
                        }
                    });
                }
            }
            case "07_vfx_led_neon_e_photon" -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                p.setYRot(0.0F);
                p.yBodyRot = 0.0F;
                p.setXRot(8.0F);
                Vec3 fwd = p.position().add(0, 0.4, 6.2);
                if (cap == 2) {
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.SHOCKWAVE_BLAST,
                            ReiatsuVfxPalette.Palette.RYUJIN_SOLAR, fwd.add(-3.2, 0, 0), 4.0F, 1.35F));
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.REISHI_PILLAR,
                            ReiatsuVfxPalette.Palette.QUINCY_REISHI, fwd.add(0, 0, 1.2), 3.6F, 1.35F));
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.CRIMSON_BURST,
                            ReiatsuVfxPalette.Palette.BENIHIME_CRIMSON, fwd.add(3.2, 0, 0), 3.8F, 1.35F));
                }
                if (cap == 36) {
                    // Switch to night to verify Oculus Bloom + LED-neon luminescence at night!
                    server.execute(() -> server.overworld().setDayTime(17800));
                }
                if (cap == 40) {
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.SHOCKWAVE_BLAST,
                            ReiatsuVfxPalette.Palette.RYUJIN_SOLAR, fwd.add(-3.2, 0, 0), 4.0F, 1.35F));
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.REISHI_PILLAR,
                            ReiatsuVfxPalette.Palette.QUINCY_REISHI, fwd.add(0, 0, 1.2), 3.6F, 1.35F));
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.CRIMSON_BURST,
                            ReiatsuVfxPalette.Palette.BENIHIME_CRIMSON, fwd.add(3.2, 0, 0), 3.8F, 1.35F));
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.PARRY_SPARK,
                            ReiatsuVfxPalette.Palette.PARRY_CLASH, fwd.add(0, 1.2, -2.0), 2.4F, 1.4F));
                }
            }
            case "08_sobrevivencia_parry_dano_inventario" -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                p.setYRot(0.0F);
                p.yBodyRot = 0.0F;
                p.setXRot(8.0F);
                // Phase A (cap 1..24): Survival Guard active -> Hollow attack triggers real Perfect Parry!
                if (cap == 2) {
                    server.execute(() -> {
                        var sp = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
                        if (sp == null) return;
                        PlayerCapability.get(sp).ifPresent(d -> {
                            d.getGuard().request(sp.level().getGameTime());
                            SyncHelper.resources(sp);
                        });
                    });
                }
                if (cap == 6) {
                    server.execute(() -> {
                        var sp = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
                        if (sp == null) return;
                        HollowEntity h = sp.serverLevel().getEntitiesOfClass(HollowEntity.class, new AABB(sp.blockPosition()).inflate(10))
                                .stream().findFirst().orElse(null);
                        if (h != null) sp.hurt(sp.damageSources().mobAttack(h), 4.0F);
                    });
                }
                // Phase B (cap 26..46): Drop guard + front camera + take real Survival hit -> red hurtTime flash + hurt_recoil on v7!
                if (cap == 26) {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                    p.setYRot(-24.0F);
                    p.yBodyRot = -24.0F;
                    server.execute(() -> {
                        var sp = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
                        if (sp == null) return;
                        PlayerCapability.get(sp).ifPresent(d -> {
                            d.getGuard().release();
                            SyncHelper.resources(sp);
                        });
                    });
                }
                if (cap == 30) {
                    server.execute(() -> {
                        var sp = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
                        if (sp != null) sp.hurt(sp.damageSources().generic(), 2.0F);
                    });
                }
                // Phase C (cap 48..72): Real Survival InventoryScreen showing Articulated Humanoid v7 preview!
                if (cap == 48) {
                    mc.setScreen(new InventoryScreen(p));
                }
            }
        }
    }

    private static void switchZanpakuto(net.minecraft.server.MinecraftServer server, String id, net.minecraft.world.item.Item item) {
        server.execute(() -> {
            var sp = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
            if (sp == null) return;
            applyShinigami(sp, id);
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            SyncHelper.full(sp);
        });
    }

    private static void cleanupChapter(Minecraft mc) {
        mc.setScreen(null);
        mc.options.keyUse.setDown(false);
        ClientVisualConfig.ARTICULATED_HUMANOID.set(true);
        if (mc.player != null) {
            mc.player.stopUsingItem();
            mc.player.setSprinting(false);
        }
        QuincyVollstandigVisuals.accept(mc.player.getId(), new CompoundTag());
        var server = mc.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
                if (sp != null) {
                    PlayerCapability.get(sp).ifPresent(d -> {
                        d.getStatus().setActionCharging(false);
                        d.getGuard().release();
                    });
                    sp.setGameMode(GameType.CREATIVE);
                    sp.getAbilities().flying = false;
                    sp.onUpdateAbilities();
                }
            });
        }
    }

    private static void captureFrame(Minecraft mc, Chapter ch, int capTick) {
        frameIndex++;
        int fNum = frameIndex;
        Path frameFile = framesRoot.resolve(ch.id()).resolve(String.format(Locale.ROOT, "frame_%04d.png", fNum));
        int k1 = Math.max(4, ch.captureTicks() / 6);
        int k2 = Math.max(8, ch.captureTicks() / 2);
        int k3 = Math.max(12, (ch.captureTicks() * 5) / 6);
        Path keyframeFile = (capTick == k1 || capTick == k2 || capTick == k3)
                ? rootOut.resolve(String.format(Locale.ROOT, "%s_key_%02d.png", ch.id(), capTick == k1 ? 1 : (capTick == k2 ? 2 : 3)))
                : null;
        try {
            NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            ioPool.execute(() -> {
                try (NativeImage owned = img) {
                    owned.writeToFile(frameFile);
                    if (keyframeFile != null) owned.writeToFile(keyframeFile);
                } catch (Exception ex) {
                    LOG.warn("Onda3cQa: failed writing frame {}", frameFile, ex);
                }
            });
        } catch (Exception ex) {
            LOG.warn("Onda3cQa: screenshot capture failed at {}:{}", ch.id(), capTick, ex);
        }
    }

    private static void logMetric(Minecraft mc, Chapter ch, int capTick) {
        if (metricsWriter == null || mc.player == null) return;
        try {
            var p = mc.player;
            metricsWriter.write(String.format(Locale.ROOT,
                    "%s,%d,%d,%s,%s,%.2f,%.2f,%.2f,%.1f,%.1f,%d\n",
                    ch.id(), capTick, mc.getFps(),
                    ClientVisualConfig.ARTICULATED_HUMANOID.get(),
                    ClientVisualConfig.RPG_CAMERA_MODE.get().name(),
                    p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot(), p.hurtTime));
        } catch (IOException ignored) { }
    }

    private static void finishHarness(Minecraft mc) {
        finished = true;
        LOG.info("=== Onda3cQa COMPLETE! Flushing frames... ===");
        if (ioPool != null) {
            ioPool.shutdown();
            try { ioPool.awaitTermination(45, TimeUnit.SECONDS); } catch (InterruptedException ignored) { }
        }
        if (metricsWriter != null) {
            try { metricsWriter.close(); } catch (IOException ignored) { }
        }
        mc.stop();
    }

    private static Path findRepoRoot(Path gameDir) {
        Path cur = gameDir.toAbsolutePath().normalize();
        for (int i = 0; i < 5 && cur != null; i++) {
            if (Files.exists(cur.resolve("build.gradle"))) return cur;
            cur = cur.getParent();
        }
        return gameDir.toAbsolutePath().normalize();
    }
}
