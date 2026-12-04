package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.appearance.AppearanceClient;
import com.bleachmod.client.lod.HorizonLodRenderer;
import com.bleachmod.client.model.SkinLayers3DMeshBuilder;
import com.bleachmod.client.particle.BleachVfxRenderer;
import com.bleachmod.client.particle.WeaponSlashTrailRenderer;
import com.bleachmod.common.appearance.AppearanceCatalog;
import com.bleachmod.common.appearance.AppearanceData;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.VfxBurstS2C;
import com.bleachmod.common.visual.HumanoidClipResolver;
import com.bleachmod.common.visual.ReiatsuVfxPalette;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.commands.DevKitService;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Deterministic CPU+GPU real frame-time profiler for Onda 4A (Item 17).
 * Measures pure render frame times (VSync OFF, unlimited FPS, zero PNG writes during sampling!)
 * across 3 heavy stress scenes under Forge + Embeddium + Oculus + Photon 1:
 *  1) v7_and_14_npcs_3d   : Articulated v7 player + 14 QuestNpcEntity models with 3D skin layers & accessories
 *  2) desert_sandstorm_360: Full 360-degree enveloping desert sandstorm + Haboob wall
 *  3) combat_vfx_storm    : Concurrent LED-Neon VFX bursts + 3D slash trails + active v7 sword combat
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class Onda4PerfQaBootstrap {
    private static final Logger LOG = LogUtils.getLogger();
    private static final boolean ENABLED = !FMLEnvironment.production && Boolean.getBoolean("bleachmod.onda4PerfQa");
    private static final String LABEL = System.getProperty("bleachmod.onda4PerfLabel", "baseline");

    private record Scene(String id, int warmupTicks, int sampleTicks) { }

    private static final boolean LOD_MODE = LABEL.startsWith("lod_");
    private static final boolean POLISH_MODE = LABEL.startsWith("polish_");
    private static final boolean AUDIT_DUALWIELD_MODE = LABEL.startsWith("audit_dualwield_");
    private static final boolean AUDIT_VFX_MODE = LABEL.startsWith("audit_vfx_");
    private static final boolean AUDIT_ANIM_MODE = LABEL.startsWith("audit_anim_") || AUDIT_DUALWIELD_MODE || AUDIT_VFX_MODE;

    private static final List<Scene> SCENES = AUDIT_VFX_MODE
            ? List.of(
                new Scene("audit_warmup", 50, 5),
                new Scene("vfx_01_hakuteiken_3d_wings", 2, 208),
                new Scene("vfx_02_quincy_vollstandig_3d", 2, 208),
                new Scene("vfx_03_quincy_bow_progressive_draw", 2, 208),
                new Scene("vfx_04_ryujin_zanjitsu_gokui_army", 2, 208)
            )
            : AUDIT_DUALWIELD_MODE
            ? List.of(
                new Scene("audit_warmup", 50, 5),
                new Scene("06_sword_nozarashi_combo", 2, 208),
                new Scene("06b_sword_dualwield_5hit_combo", 2, 288)
            )
            : AUDIT_ANIM_MODE
            ? List.of(
                new Scene("audit_warmup", 50, 5),
                new Scene("01_locomotion_walk_sprint_jump", 2, 208),
                new Scene("02_sword_ryujin_combo_guard", 2, 208),
                new Scene("03_sword_benihime_combo", 2, 208),
                new Scene("04_sword_hyorinmaru_combo", 2, 208),
                new Scene("05_sword_senbonzakura_combo", 2, 208),
                new Scene("06_sword_nozarashi_combo", 2, 208),
                new Scene("06b_sword_dualwield_5hit_combo", 2, 288),
                new Scene("07_shinigami_yari_5hit_combo", 2, 208),
                new Scene("08_quincy_bow_skills_vollstandig", 2, 208),
                new Scene("09_bankai_hyorinmaru_wings_ryusenka", 2, 208),
                new Scene("10_bankai_senbonzakura_hakuteiken", 2, 208),
                new Scene("11_bankai_benihime_marionette_v8", 2, 208),
                new Scene("12_bankai_ryujin_skills_release", 2, 208)
            )
            : LOD_MODE
            ? List.of(
                new Scene("lod_warmup", 220, 10),
                new Scene("01_day_lod_off", 40, 80),
                new Scene("02_day_lod_on_18c", 70, 80),
                new Scene("03_ground_rpg_18c", 50, 80),
                new Scene("04_sunset_lod_on_18c", 50, 80),
                new Scene("05_night_lod_on_18c", 50, 80),
                new Scene("06_day_lod_on_24c", 90, 80)
            )
            : POLISH_MODE
            ? List.of(
                new Scene("polish_warmup", 70, 5),
                new Scene("01_hyorinmaru_bankai_v7_wings", 22, 18),
                new Scene("02_senbonzakura_bankai_v7_drop", 22, 18),
                new Scene("03_benihime_bankai_v7_5seg_hair", 30, 18),
                new Scene("04_ryujin_skill_lockon_v7", 20, 18),
                new Scene("05_quincy_crimson_skill_lockon_v7", 20, 18),
                new Scene("06_quincy_vollstandig_v7_ascend", 24, 18)
            )
            : List.of(
                new Scene("warmup_settle", 100, 10),
                new Scene("v7_and_14_npcs_3d", 50, 100),
                new Scene("desert_sandstorm_360", 55, 100),
                new Scene("combat_vfx_storm", 40, 100)
            );

    private static final List<String> NPC_ROSTER = List.of(
            "kenpachi", "kyoraku", "ichigo", "renji", "hitsugaya", "grimmjow", "ulquiorra",
            "rukia", "byakuya", "aizen", "uryuu", "yoruichi", "nel", "starrk"
    );

    private static boolean initialized = false;
    private static boolean finished = false;
    private static int sceneIdx = -1;
    private static int tickInScene = 0;
    private static boolean samplingNow = false;
    private static long lastFrameNs = 0L;
    private static final List<Double> frameMsSamples = new ArrayList<>(4096);
    private static final JsonObject report = new JsonObject();
    private static final JsonObject scenesJson = new JsonObject();

    private Onda4PerfQaBootstrap() { }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (!ENABLED || finished || event.phase != TickEvent.Phase.END) return;
        if (AUDIT_ANIM_MODE && sceneIdx >= 0 && sceneIdx < SCENES.size()) {
            Scene sc = SCENES.get(sceneIdx);
            if (!"audit_warmup".equals(sc.id()) && tickInScene >= 2) {
                Path mp4 = resolveRepoRoot(Minecraft.getInstance())
                        .resolve("output").resolve(LABEL).resolve("videos").resolve(sc.id() + ".mp4");
                RyujinQaVideoRecorder.captureTo(sc.id(), mp4);
            }
        }
        if (!samplingNow) return;
        long now = System.nanoTime();
        if (lastFrameNs != 0L) {
            double ms = (now - lastFrameNs) / 1_000_000.0;
            if (ms > 0.2 && ms < 2000.0) {
                frameMsSamples.add(ms);
            }
        }
        lastFrameNs = now;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || finished || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.hasSingleplayerServer()) return;
        if (!BenihimeQaBootstrap.automatedFinished()) return;

        if (!initialized) {
            init(mc);
            return;
        }
        if (sceneIdx < 0) {
            startScene(mc, 0);
            return;
        }

        Scene sc = SCENES.get(sceneIdx);
        tickInScene++;
        driveScene(mc, sc, tickInScene);

        if (tickInScene == sc.warmupTicks()) {
            frameMsSamples.clear();
            lastFrameNs = 0L;
            samplingNow = true;
            LOG.info("Onda4Perf [{}] SAMPLING START: {}", LABEL, sc.id());
        } else if (tickInScene >= sc.warmupTicks() + sc.sampleTicks()) {
            samplingNow = false;
            if (AUDIT_ANIM_MODE) {
                RyujinQaVideoRecorder.finish();
                releaseAuditInputs(mc);
            }
            recordSceneStats(mc, sc);
            if (LOD_MODE && !sc.id().equals("lod_warmup")) {
                captureLodScreenshot(mc, sc.id(), "item23_lod");
            } else if (POLISH_MODE && !sc.id().equals("polish_warmup")) {
                captureLodScreenshot(mc, sc.id(), "onda_final_polish");
            }
            if (sceneIdx + 1 < SCENES.size()) {
                startScene(mc, sceneIdx + 1);
            } else {
                finishAndExit(mc);
            }
        }
    }

    private static void init(Minecraft mc) {
        initialized = true;
        mc.options.pauseOnLostFocus = false;
        mc.options.enableVsync().set(false);
        mc.options.framerateLimit().set(260);
        mc.options.renderDistance().set(8);
        mc.options.hideGui = false;
        mc.getToasts().clear();
        ClientVisualConfig.ATMOSPHERIC_WIND.set(true);
        ClientVisualConfig.RPG_CAMERA_MODE.set(ClientVisualConfig.RpgCameraMode.OTS);
        ClientVisualConfig.ARTICULATED_HUMANOID.set(true);
        if (AUDIT_ANIM_MODE) {
            ClientVisualConfig.BENIHIME_CAMERA.set(false);
        }

        AppearanceData look = new AppearanceData();
        look.applyDefaults(AppearanceCatalog.get(), "shinigami");
        look.setUseVanillaSkin(false);
        look.setSkinLayers3d(true);
        look.setAccSpikyHair(true);
        look.setAccFaceBangs(true);
        look.setAccEyepatch(true);
        look.setHairColor(0x1C1C24);
        AppearanceClient.preview(mc.player.getUUID(), look);

        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            server.setDifficulty(Difficulty.PEACEFUL, true);
            ServerLevel level = server.overworld();
            level.getGameRules().getRule(GameRules.RULE_COMMAND_MODIFICATION_BLOCK_LIMIT).set(500000, server);
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            if (AUDIT_ANIM_MODE) {
                for (int dx = -12; dx <= 12; dx++) {
                    for (int dz = -10; dz <= 42; dz++) {
                        boolean alt = (((dx + 100) / 2) + ((dz + 100) / 2)) % 2 == 0;
                        level.setBlock(new BlockPos(dx, -61, dz),
                                (alt ? Blocks.SMOOTH_QUARTZ : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState(), 3);
                    }
                }
            } else if (!LOD_MODE) {
                for (int dx = -24; dx <= 24; dx++) {
                    for (int dz = -24; dz <= 24; dz++) {
                        level.setBlock(new BlockPos(60 + dx, -61, dz), Blocks.SAND.defaultBlockState(), 3);
                    }
                }
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
                        "fillbiome 12 -64 -48 108 -20 48 minecraft:desert");
            }
        });
        report.addProperty("label", LABEL);
        report.add("scenes", scenesJson);
        LOG.info("Onda4Perf initialized [label={}]", LABEL);
    }

    private static void startScene(Minecraft mc, int idx) {
        sceneIdx = idx;
        tickInScene = 0;
        samplingNow = false;
        Scene sc = SCENES.get(idx);
        mc.setScreen(null);
        mc.options.setCameraType(LOD_MODE ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
        mc.options.hideGui = LOD_MODE;
        if (POLISH_MODE) {
            RpgTargetLock.clear();
            mc.options.hideGui = false;
        }
        if (AUDIT_ANIM_MODE) {
            RpgTargetLock.clear();
            releaseAuditInputs(mc);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.hideGui = true;
            com.bleachmod.client.particle.BenihimeRenderer.clearImmediate();
            if (mc.player != null) {
                QuincyVollstandigVisuals.accept(mc.player.getId(), new net.minecraft.nbt.CompoundTag());
            }
        }
        if (LOD_MODE) {
            switch (sc.id()) {
                case "01_day_lod_off" -> {
                    ClientVisualConfig.DISTANT_HORIZON_LOD.set(false);
                }
                case "02_day_lod_on_18c", "03_ground_rpg_18c", "04_sunset_lod_on_18c", "05_night_lod_on_18c", "lod_warmup" -> {
                    ClientVisualConfig.DISTANT_HORIZON_LOD.set(true);
                    ClientVisualConfig.DISTANT_HORIZON_RADIUS.set(18);
                    HorizonLodRenderer.invalidateAllRegions();
                }
                case "06_day_lod_on_24c" -> {
                    ClientVisualConfig.DISTANT_HORIZON_LOD.set(true);
                    ClientVisualConfig.DISTANT_HORIZON_RADIUS.set(24);
                    HorizonLodRenderer.invalidateAllRegions();
                }
            }
        }
        BleachVfxRenderer.clear();
        WeaponSlashTrailRenderer.clear();

        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            var sp = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
            if (sp == null) return;
            ServerLevel level = sp.serverLevel();
            sp.setGameMode(GameType.CREATIVE);
            sp.getAbilities().flying = false;
            sp.onUpdateAbilities();
            // Clear previous NPCs
            for (Entity e : level.getEntities(sp, new AABB(sp.blockPosition()).inflate(80))) {
                if (e instanceof QuestNpcEntity) e.discard();
            }
            PlayerCapability.get(sp).ifPresent(d -> {
                DevKitService.shinigami(sp, d, CharacterData.RYUJIN);
                DevKitService.cheatsAll(sp, d);
            });
            SyncHelper.full(sp);
            SyncHelper.appearance(sp);
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));

            switch (sc.id()) {
                case "warmup_settle" -> {
                    level.setDayTime(5500);
                    level.setWeatherParameters(6000, 0, false, false);
                    sp.teleportTo(level, 0.5, -60.0, 0.5, 0.0F, 6.0F);
                }
                case "v7_and_14_npcs_3d" -> {
                    level.setDayTime(5500);
                    level.setWeatherParameters(6000, 0, false, false);
                    sp.teleportTo(level, 0.5, -60.0, 0.5, 0.0F, 6.0F);
                    // Spawn 14 Bleach QuestNpcEntities in a tight semicircle in front of the player (+Z)
                    for (int i = 0; i < NPC_ROSTER.size(); i++) {
                        var reg = ModEntities.questNpcs().get(NPC_ROSTER.get(i));
                        if (reg == null) continue;
                        QuestNpcEntity npc = reg.get().create(level);
                        if (npc == null) continue;
                        int row = i / 7;
                        int col = i % 7;
                        double x = (col - 3) * 1.9;
                        double z = 5.5 + row * 2.8;
                        npc.moveTo(x, -60.0, z, 180.0F, 0.0F);
                        npc.setYHeadRot(180.0F);
                        npc.setNoAi(true);
                        level.addFreshEntity(npc);
                    }
                }
                case "desert_sandstorm_360" -> {
                    level.setDayTime(6000);
                    sp.teleportTo(level, 60.5, -60.0, 0.5, 0.0F, 4.0F);
                    level.setWeatherParameters(0, 6000, true, true);
                }
                case "combat_vfx_storm" -> {
                    level.setDayTime(6000);
                    level.setWeatherParameters(6000, 0, false, false);
                    sp.teleportTo(level, 0.5, -60.0, 0.5, 0.0F, 6.0F);
                }
                case "lod_warmup", "01_day_lod_off", "02_day_lod_on_18c", "03_ground_rpg_18c", "04_sunset_lod_on_18c", "05_night_lod_on_18c", "06_day_lod_on_24c" -> {
                    boolean groundRpg = "03_ground_rpg_18c".equals(sc.id());
                    int px = groundRpg ? -22 : 0;
                    int pz = groundRpg ? 18 : 0;
                    int surfaceY = Math.max(70, level.getHeight(Heightmap.Types.WORLD_SURFACE, px, pz));
                    double eyeY = groundRpg ? (surfaceY + 4.0) : (surfaceY + 42.0);
                    float yaw = groundRpg ? -48.0F : -35.0F;
                    float pitch = groundRpg ? 4.0F : 8.0F;
                    long time = switch (sc.id()) {
                        case "04_sunset_lod_on_18c" -> 12550L;
                        case "05_night_lod_on_18c" -> 18000L;
                        default -> 5800L;
                    };
                    level.setDayTime(time);
                    level.setWeatherParameters(6000, 0, false, false);
                    sp.getAbilities().mayfly = true;
                    sp.getAbilities().flying = true;
                    sp.onUpdateAbilities();
                    sp.teleportTo(level, px + 0.5, eyeY, pz + 0.5, yaw, pitch);
                }
                case "polish_warmup", "01_hyorinmaru_bankai_v7_wings", "02_senbonzakura_bankai_v7_drop",
                        "03_benihime_bankai_v7_5seg_hair", "04_ryujin_skill_lockon_v7",
                        "05_quincy_crimson_skill_lockon_v7", "06_quincy_vollstandig_v7_ascend" -> {
                    level.setWeatherParameters(6000, 0, false, false);
                    level.setDayTime("03_benihime_bankai_v7_5seg_hair".equals(sc.id()) ? 13200L : 5800L);
                    sp.teleportTo(level, 0.5, -60.0, 0.5, 0.0F, 6.0F);
                    for (Entity e : level.getEntities(sp, new AABB(sp.blockPosition()).inflate(60))) {
                        if (e instanceof net.minecraft.world.entity.monster.Zombie || e instanceof QuestNpcEntity) e.discard();
                    }
                    PlayerCapability.get(sp).ifPresent(d -> {
                        switch (sc.id()) {
                            case "01_hyorinmaru_bankai_v7_wings" -> {
                                DevKitService.shinigami(sp, d, CharacterData.HYORINMARU);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_BANKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HYORINMARU.get()));
                            }
                            case "02_senbonzakura_bankai_v7_drop" -> {
                                DevKitService.shinigami(sp, d, CharacterData.SENBONZAKURA);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_BANKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SENBONZAKURA.get()));
                            }
                            case "03_benihime_bankai_v7_5seg_hair" -> {
                                DevKitService.shinigami(sp, d, CharacterData.BENIHIME);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_BANKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BENIHIME.get()));
                            }
                            case "04_ryujin_skill_lockon_v7" -> {
                                DevKitService.shinigami(sp, d, CharacterData.RYUJIN);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SHIKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
                                var dummy = new net.minecraft.world.entity.monster.Zombie(level);
                                dummy.moveTo(0.5, -60.0, 8.5, 180.0F, 0.0F);
                                dummy.setNoAi(true);
                                level.addFreshEntity(dummy);
                            }
                            case "05_quincy_crimson_skill_lockon_v7", "06_quincy_vollstandig_v7_ascend" -> {
                                DevKitService.quincy(sp, d, "crimson");
                                DevKitService.cheatsAll(sp, d);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.QUINCY_BOW.get()));
                                if ("05_quincy_crimson_skill_lockon_v7".equals(sc.id())) {
                                    var dummy = new net.minecraft.world.entity.monster.Zombie(level);
                                    dummy.moveTo(0.5, -60.0, 9.5, 180.0F, 0.0F);
                                    dummy.setNoAi(true);
                                    level.addFreshEntity(dummy);
                                }
                            }
                        }
                    });
                    SyncHelper.full(sp);
                    SyncHelper.appearance(sp);
                }
                case "audit_warmup", "01_locomotion_walk_sprint_jump", "02_sword_ryujin_combo_guard",
                        "03_sword_benihime_combo", "04_sword_hyorinmaru_combo", "05_sword_senbonzakura_combo",
                        "06_sword_nozarashi_combo", "06b_sword_dualwield_5hit_combo", "07_shinigami_yari_5hit_combo", "08_quincy_bow_skills_vollstandig",
                        "09_bankai_hyorinmaru_wings_ryusenka", "10_bankai_senbonzakura_hakuteiken",
                        "11_bankai_benihime_marionette_v8", "12_bankai_ryujin_skills_release",
                        "vfx_01_hakuteiken_3d_wings", "vfx_02_quincy_vollstandig_3d",
                        "vfx_03_quincy_bow_progressive_draw", "vfx_04_ryujin_zanjitsu_gokui_army" -> {
                    level.setWeatherParameters(6000, 0, false, false);
                    level.setDayTime("11_bankai_benihime_marionette_v8".equals(sc.id()) ? 12800L : 5500L);
                    sp.teleportTo(level, 0.5, -60.0, 0.5, 0.0F, 0.0F);
                    sp.setDeltaMovement(Vec3.ZERO);
                    sp.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                    PlayerCapability.get(sp).ifPresent(d -> {
                        d.getGuard().reset();
                        d.getStatus().stopDodge();
                        d.getQuincy().setVollstandigActive(false);
                        switch (sc.id()) {
                            case "audit_warmup", "01_locomotion_walk_sprint_jump" -> {
                                DevKitService.shinigami(sp, d, CharacterData.RYUJIN);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SEALED);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                            }
                            case "02_sword_ryujin_combo_guard" -> {
                                DevKitService.shinigami(sp, d, CharacterData.RYUJIN);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SHIKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
                            }
                            case "03_sword_benihime_combo" -> {
                                DevKitService.shinigami(sp, d, CharacterData.BENIHIME);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SHIKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BENIHIME.get()));
                            }
                            case "04_sword_hyorinmaru_combo" -> {
                                DevKitService.shinigami(sp, d, CharacterData.HYORINMARU);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SHIKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HYORINMARU.get()));
                            }
                            case "05_sword_senbonzakura_combo" -> {
                                DevKitService.shinigami(sp, d, CharacterData.SENBONZAKURA);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SHIKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SENBONZAKURA.get()));
                            }
                            case "06_sword_nozarashi_combo" -> {
                                DevKitService.shinigami(sp, d, CharacterData.NOZARASHI);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SHIKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.NOZARASHI.get()));
                            }
                            case "06b_sword_dualwield_5hit_combo" -> {
                                DevKitService.shinigami(sp, d, CharacterData.RYUJIN);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SEALED);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
                                sp.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.ASAUCHI.get()));
                            }
                            case "07_shinigami_yari_5hit_combo" -> {
                                DevKitService.shinigami(sp, d, CharacterData.RYUJIN);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SEALED);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SHINIGAMI_YARI.get()));
                            }
                            case "08_quincy_bow_skills_vollstandig" -> {
                                DevKitService.quincy(sp, d, "crimson");
                                DevKitService.cheatsAll(sp, d);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.QUINCY_BOW.get()));
                                sp.getInventory().add(new ItemStack(net.minecraft.world.item.Items.ARROW, 16));
                            }
                            case "09_bankai_hyorinmaru_wings_ryusenka" -> {
                                DevKitService.shinigami(sp, d, CharacterData.HYORINMARU);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_BANKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HYORINMARU.get()));
                            }
                            case "10_bankai_senbonzakura_hakuteiken" -> {
                                DevKitService.shinigami(sp, d, CharacterData.SENBONZAKURA);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_BANKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SENBONZAKURA.get()));
                            }
                            case "11_bankai_benihime_marionette_v8" -> {
                                DevKitService.shinigami(sp, d, CharacterData.BENIHIME);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_BANKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BENIHIME.get()));
                            }
                            case "12_bankai_ryujin_skills_release", "vfx_04_ryujin_zanjitsu_gokui_army" -> {
                                DevKitService.shinigami(sp, d, CharacterData.RYUJIN);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_BANKAI);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
                            }
                            case "vfx_01_hakuteiken_3d_wings" -> {
                                DevKitService.shinigami(sp, d, CharacterData.SENBONZAKURA);
                                DevKitService.cheatsAll(sp, d);
                                d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_BANKAI);
                                d.getCharacter().setSenbonBlade(2);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SENBONZAKURA.get()));
                            }
                            case "vfx_02_quincy_vollstandig_3d", "vfx_03_quincy_bow_progressive_draw" -> {
                                DevKitService.quincy(sp, d, "crimson");
                                DevKitService.cheatsAll(sp, d);
                                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.QUINCY_BOW.get()));
                                sp.getInventory().add(new ItemStack(net.minecraft.world.item.Items.ARROW, 32));
                            }
                        }
                    });
                    SyncHelper.full(sp);
                    SyncHelper.appearance(sp);
                }
            }
        });
    }

    private static void driveScene(Minecraft mc, Scene sc, int t) {
        var p = mc.player;
        if (p == null) return;
        if (AUDIT_ANIM_MODE) {
            driveAuditScene(mc, sc, t);
            return;
        }
        if (POLISH_MODE) {
            boolean frontCam = "01_hyorinmaru_bankai_v7_wings".equals(sc.id())
                    || "02_senbonzakura_bankai_v7_drop".equals(sc.id())
                    || "03_benihime_bankai_v7_5seg_hair".equals(sc.id())
                    || "06_quincy_vollstandig_v7_ascend".equals(sc.id());
            mc.options.setCameraType(frontCam ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
            p.setYRot(0.0F);
            p.yBodyRot = 0.0F;
            p.setXRot(frontCam ? 2.0F : 4.0F);
            if (t == 12) {
                switch (sc.id()) {
                    case "01_hyorinmaru_bankai_v7_wings" -> com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "ryusenka", 26);
                    case "02_senbonzakura_bankai_v7_drop" -> com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "bankai_senbonzakura", 28);
                    case "03_benihime_bankai_v7_5seg_hair" -> {
                        com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "bankai_benihime", 28);
                        if (mc.hasSingleplayerServer()) {
                            var s = mc.getSingleplayerServer();
                            s.execute(() -> {
                                var sp = s.getPlayerList().getPlayers().stream().findFirst().orElse(null);
                                if (sp != null) com.bleachmod.common.technique.BenihimeEntranceService.begin(sp);
                            });
                        }
                    }
                    case "04_ryujin_skill_lockon_v7" -> {
                        for (var e : mc.level.entitiesForRendering()) {
                            if (e instanceof net.minecraft.world.entity.monster.Zombie) { RpgTargetLock.lockForQa(e.getId()); break; }
                        }
                        com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "flame_tornado", 24);
                        BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.SHOCKWAVE_BLAST.ordinal(), ReiatsuVfxPalette.Palette.RYUJIN_SOLAR.ordinal(), p.getX(), p.getY() + 0.3, p.getZ() + 4.5, 3.2F, 1.15F));
                    }
                    case "05_quincy_crimson_skill_lockon_v7" -> {
                        for (var e : mc.level.entitiesForRendering()) {
                            if (e instanceof net.minecraft.world.entity.monster.Zombie) { RpgTargetLock.lockForQa(e.getId()); break; }
                        }
                        com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "heilig_nova", 24);
                        BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.REISHI_PILLAR.ordinal(), ReiatsuVfxPalette.Palette.BENIHIME_CRIMSON.ordinal(), p.getX(), p.getY() + 0.2, p.getZ() + 5.5, 3.4F, 1.25F));
                    }
                    case "06_quincy_vollstandig_v7_ascend" -> {
                        com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "bankai_quincy", 28);
                        BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.REISHI_PILLAR.ordinal(), ReiatsuVfxPalette.Palette.QUINCY_REISHI.ordinal(), p.getX(), p.getY() + 0.1, p.getZ(), 3.6F, 1.2F));
                    }
                }
            }
            return;
        }
        if (LOD_MODE) {
            boolean groundRpg = "03_ground_rpg_18c".equals(sc.id());
            mc.options.setCameraType(groundRpg ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
            mc.options.hideGui = !groundRpg;
            float yaw = groundRpg ? (-48.0F + (float) Math.sin(t * 0.04) * 14.0F) : -35.0F;
            p.setYRot(yaw);
            p.yBodyRot = yaw;
            p.setXRot(groundRpg ? 4.0F : 8.0F);
            return;
        }
        switch (sc.id()) {
            case "v7_and_14_npcs_3d" -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                p.setYRot((float) Math.sin(t * 0.04) * 12.0F);
                p.yBodyRot = p.getYRot();
                p.setXRot(6.0F);
            }
            case "desert_sandstorm_360" -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                p.setYRot(-40.0F + t * 1.6F);
                p.yBodyRot = p.getYRot();
                p.setXRot(4.0F);
            }
            case "combat_vfx_storm" -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                p.setYRot(0.0F);
                p.yBodyRot = 0.0F;
                p.setXRot(6.0F);
                if (t % 12 == 0) {
                    p.swing(InteractionHand.MAIN_HAND);
                    WeaponSlashTrailRenderer.triggerMeleeSlash(p, HumanoidClipResolver.WeaponKind.SWORD,
                            CharacterData.RYUJIN, false, (t / 12) % 3);
                }
                if (t % 16 == 4) {
                    Vec3 base = p.position();
                    // 3 bursts in front of camera + 3 bursts behind camera (tests frustum culling!)
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.SHOCKWAVE_BLAST.ordinal(), ReiatsuVfxPalette.Palette.RYUJIN_SOLAR.ordinal(), base.x - 3.0, base.y + 0.2, base.z + 7.0, 2.8F, 1.0F));
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.REISHI_PILLAR.ordinal(), ReiatsuVfxPalette.Palette.QUINCY_REISHI.ordinal(), base.x, base.y + 0.2, base.z + 8.5, 2.6F, 1.0F));
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.CRIMSON_BURST.ordinal(), ReiatsuVfxPalette.Palette.BENIHIME_CRIMSON.ordinal(), base.x + 3.0, base.y + 0.2, base.z + 7.0, 2.8F, 1.0F));
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.SHOCKWAVE_BLAST.ordinal(), ReiatsuVfxPalette.Palette.RYUJIN_SOLAR.ordinal(), base.x - 3.0, base.y + 0.2, base.z - 9.0, 2.8F, 1.0F));
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.REISHI_PILLAR.ordinal(), ReiatsuVfxPalette.Palette.QUINCY_REISHI.ordinal(), base.x, base.y + 0.2, base.z - 10.0, 2.6F, 1.0F));
                    BleachVfxRenderer.accept(new VfxBurstS2C(ReiatsuVfxPalette.Style.CRIMSON_BURST.ordinal(), ReiatsuVfxPalette.Palette.BENIHIME_CRIMSON.ordinal(), base.x + 3.0, base.y + 0.2, base.z - 9.0, 2.8F, 1.0F));
                }
            }
        }
    }

    private static void recordSceneStats(Minecraft mc, Scene sc) {
        int n = frameMsSamples.size();
        double[] arr = new double[n];
        double sum = 0.0;
        for (int i = 0; i < n; i++) {
            arr[i] = frameMsSamples.get(i);
            sum += arr[i];
        }
        Arrays.sort(arr);
        double avgMs = n > 0 ? sum / n : 0.0;
        double avgFps = avgMs > 0.0 ? 1000.0 / avgMs : 0.0;
        double p50 = n > 0 ? arr[(int) (n * 0.50)] : 0.0;
        double p95 = n > 0 ? arr[Math.min(n - 1, (int) (n * 0.95))] : 0.0;
        double p99 = n > 0 ? arr[Math.min(n - 1, (int) (n * 0.99))] : 0.0;
        double low1Fps = p99 > 0.0 ? 1000.0 / p99 : 0.0;

        JsonObject sObj = new JsonObject();
        sObj.addProperty("frames", n);
        sObj.addProperty("avg_fps", round2(avgFps));
        sObj.addProperty("avg_ms", round2(avgMs));
        sObj.addProperty("p50_ms", round2(p50));
        sObj.addProperty("p95_ms", round2(p95));
        sObj.addProperty("p99_ms", round2(p99));
        sObj.addProperty("low1_fps", round2(low1Fps));

        if ("v7_and_14_npcs_3d".equals(sc.id()) && mc.player != null) {
            var meshes = SkinLayers3DMeshBuilder.getArticulatedMeshes(mc.player.getSkinTextureLocation(), "slim".equals(mc.player.getModelName()));
            sObj.addProperty("player_skin3d_quads", SkinLayers3DMeshBuilder.countQuads(meshes));
            int npcQuads = 0;
            for (var e : mc.level.entitiesForRendering()) {
                if (e instanceof QuestNpcEntity npc) {
                    var rl = mc.getEntityRenderDispatcher().getRenderer(npc).getTextureLocation(npc);
                    npcQuads += SkinLayers3DMeshBuilder.countQuads(SkinLayers3DMeshBuilder.getVanillaNpcMeshes(rl));
                }
            }
            sObj.addProperty("npcs_14_skin3d_quads", npcQuads);
        }

        if (LOD_MODE) {
            Runtime rt = Runtime.getRuntime();
            double usedHeapMb = (rt.totalMemory() - rt.freeMemory()) / (1024.0 * 1024.0);
            sObj.addProperty("lod_enabled", ClientVisualConfig.DISTANT_HORIZON_LOD.get());
            sObj.addProperty("lod_radius_chunks", ClientVisualConfig.DISTANT_HORIZON_RADIUS.get());
            sObj.addProperty("lod_draw_calls", HorizonLodRenderer.getLastDrawCalls());
            sObj.addProperty("lod_quads_drawn", HorizonLodRenderer.getLastQuadsDrawn());
            sObj.addProperty("lod_cpu_ms", round2(HorizonLodRenderer.getLastCpuNanos() / 1_000_000.0));
            sObj.addProperty("lod_cached_chunks", HorizonLodRenderer.getCachedChunkCount());
            sObj.addProperty("lod_active_regions", HorizonLodRenderer.getActiveRegionCount());
            sObj.addProperty("used_heap_mb", round2(usedHeapMb));
        }

        scenesJson.add(sc.id(), sObj);
        LOG.info("Onda4Perf [{}] SCENE {}: frames={} avg_fps={} avg_ms={} p95_ms={} p99_ms={} low1_fps={}",
                LABEL, sc.id(), n, round2(avgFps), round2(avgMs), round2(p95), round2(p99), round2(low1Fps));
    }

    private static void captureLodScreenshot(Minecraft mc, String sceneId, String subDir) {
        try {
            Path repo = mc.gameDirectory.toPath().toAbsolutePath().normalize();
            while (repo != null && !Files.exists(repo.resolve("build.gradle"))) repo = repo.getParent();
            Path outDir = (repo != null ? repo : mc.gameDirectory.toPath()).resolve("output").resolve(subDir);
            Files.createDirectories(outDir);
            Screenshot.grab(outDir.toFile(), sceneId + ".png", mc.getMainRenderTarget(), msg ->
                    LOG.info("Onda4Perf [{}] SAVED SHOT -> {}/{}.png", LABEL, outDir.toAbsolutePath(), sceneId));
        } catch (Exception e) {
            LOG.error("Onda4Perf failed capturing screenshot {}", sceneId, e);
        }
    }

    private static Path resolveRepoRoot(Minecraft mc) {
        Path repo = mc.gameDirectory.toPath().toAbsolutePath().normalize();
        while (repo != null && !Files.exists(repo.resolve("build.gradle"))) repo = repo.getParent();
        return repo != null ? repo : mc.gameDirectory.toPath();
    }

    private static void releaseAuditInputs(Minecraft mc) {
        mc.options.keyUp.setDown(false);
        mc.options.keyDown.setDown(false);
        mc.options.keyLeft.setDown(false);
        mc.options.keyRight.setDown(false);
        mc.options.keyShift.setDown(false);
        mc.options.keyJump.setDown(false);
        mc.options.keyUse.setDown(false);
        if (mc.player != null) {
            mc.player.setSprinting(false);
            if (mc.player.isUsingItem()) mc.player.stopUsingItem();
            setClientGuard(mc, false);
            PlayerCapability.get(mc.player).ifPresent(d -> {
                d.getStatus().stopDodge();
                d.getQuincy().setVollstandigActive(false);
            });
        }
    }

    private static void setClientGuard(Minecraft mc, boolean active) {
        if (mc.player == null) return;
        PlayerCapability.get(mc.player).ifPresent(d -> {
            net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
            tag.putFloat("posture", 100.0F);
            tag.putBoolean("active", active);
            tag.putInt("breakTicks", 0);
            d.getGuard().readSnapshot(tag);
        });
    }

    private static void resetAuditPlayerPos(Minecraft mc) {
        if (!mc.hasSingleplayerServer()) return;
        var s = mc.getSingleplayerServer();
        s.execute(() -> {
            var sp = s.getPlayerList().getPlayers().stream().findFirst().orElse(null);
            if (sp != null) {
                sp.setDeltaMovement(Vec3.ZERO);
                sp.teleportTo(sp.serverLevel(), 0.5, -60.0, 0.5, 0.0F, 0.0F);
            }
        });
    }

    private static void grabAuditShot(Minecraft mc, String fileName) {
        captureLodScreenshot(mc, fileName, LABEL + "/shots");
    }

    private static void driveAuditScene(Minecraft mc, Scene sc, int t) {
        var p = mc.player;
        if (p == null) return;
        if ("audit_warmup".equals(sc.id())) {
            RpgCameraController.setQaOrbit(true, -148.0F, 8.0F, 3.6F, -0.35F);
            p.setYRot(0.0F);
            p.yBodyRot = 0.0F;
            p.yHeadRot = 0.0F;
            p.setXRot(0.0F);
            return;
        }
        int at = t - 2; // 0..(sampleTicks-1) split across 4 canonical angles
        if (at < 0) return;
        int ticksPerAngle = Math.max(52, sc.sampleTicks() / 4);
        int angleIdx = Math.min(3, at / ticksPerAngle);
        int lt = (at % ticksPerAngle) + 1;

        // Lock character facing +Z (0 deg) so all 4 diagnostic angles are geometrically consistent
        p.setYRot(0.0F);
        p.yBodyRot = 0.0F;
        p.yHeadRot = 0.0F;
        p.setXRot(0.0F);

        // 4 canonical angles: A1 Front-Right 3/4 (-148), A2 Right Profile (-90), A3 Left Profile (+90), A4 Back RPG (0)
        float[] yaws = new float[]{-148.0F, -90.0F, 90.0F, 0.0F};
        float[] pitches = new float[]{8.0F, 5.0F, 5.0F, 10.0F};
        float dist = switch (sc.id()) {
            case "07_shinigami_yari_5hit_combo", "08_quincy_bow_skills_vollstandig", "vfx_03_quincy_bow_progressive_draw" -> 4.0F;
            case "06b_sword_dualwield_5hit_combo" -> 3.85F;
            case "09_bankai_hyorinmaru_wings_ryusenka", "vfx_01_hakuteiken_3d_wings", "vfx_02_quincy_vollstandig_3d" -> 5.2F;
            case "vfx_04_ryujin_zanjitsu_gokui_army" -> 5.8F;
            case "10_bankai_senbonzakura_hakuteiken", "12_bankai_ryujin_skills_release" -> 4.5F;
            case "11_bankai_benihime_marionette_v8" -> 6.3F;
            default -> 3.55F;
        };
        float height = "11_bankai_benihime_marionette_v8".equals(sc.id()) ? 0.35F
                : "09_bankai_hyorinmaru_wings_ryusenka".equals(sc.id()) ? -0.22F : -0.36F;
        if ("06b_sword_dualwield_5hit_combo".equals(sc.id())) {
            // Front-Right 3/4, Front-Left 3/4, Right Profile, Back RPG — optimal for inspecting both blades!
            yaws = new float[]{-148.0F, 148.0F, -90.0F, 0.0F};
        }
        RpgCameraController.setQaOrbit(true, yaws[angleIdx], pitches[angleIdx], dist, height);

        if (lt == 1) {
            releaseAuditInputs(mc);
            resetAuditPlayerPos(mc);
        }

        String shotPrefix = sc.id() + "_A" + (angleIdx + 1);
        switch (sc.id()) {
            case "01_locomotion_walk_sprint_jump" -> {
                if (angleIdx == 0) { // A1 Front 3/4: Walk -> Sprint -> Jump
                    mc.options.keyUp.setDown(lt >= 2 && lt <= 40);
                    p.setSprinting(lt >= 17 && lt <= 40);
                    if (lt == 41) { mc.options.keyUp.setDown(false); p.setSprinting(false); p.jumpFromGround(); }
                    if (lt == 28) grabAuditShot(mc, shotPrefix + "_sprint_front34");
                    if (lt == 44) grabAuditShot(mc, sc.id() + "_B1_jump_front34");
                } else if (angleIdx == 1) { // A2 Right Profile: Walk -> Sprint -> Crouch-Walk
                    mc.options.keyUp.setDown(lt >= 2 && lt <= 50);
                    p.setSprinting(lt >= 17 && lt <= 35);
                    mc.options.keyShift.setDown(lt >= 37 && lt <= 50);
                    if (lt == 10) grabAuditShot(mc, sc.id() + "_B2_walk_right");
                    if (lt == 26) grabAuditShot(mc, shotPrefix + "_sprint_right");
                    if (lt == 45) grabAuditShot(mc, sc.id() + "_B3_crouch_right");
                } else if (angleIdx == 2) { // A3 Left Profile: Sprint -> Dodge Dash
                    mc.options.keyUp.setDown(lt >= 2 && lt <= 32);
                    p.setSprinting(lt >= 2 && lt <= 32);
                    if (lt == 35) {
                        mc.options.keyUp.setDown(false); p.setSprinting(false);
                        PlayerCapability.get(p).ifPresent(d -> d.getStatus().beginDodge(new Vec3(0, 0, 1), mc.level.getGameTime()));
                    }
                    if (lt == 45) PlayerCapability.get(p).ifPresent(d -> d.getStatus().stopDodge());
                    if (lt == 20) grabAuditShot(mc, shotPrefix + "_sprint_left");
                    if (lt == 38) grabAuditShot(mc, sc.id() + "_B4_dodge_left");
                } else { // A4 Back RPG: Walk -> Sprint -> Jump
                    mc.options.keyUp.setDown(lt >= 2 && lt <= 40);
                    p.setSprinting(lt >= 17 && lt <= 40);
                    if (lt == 41) { mc.options.keyUp.setDown(false); p.setSprinting(false); p.jumpFromGround(); }
                    if (lt == 28) grabAuditShot(mc, shotPrefix + "_sprint_back");
                }
            }
            case "02_sword_ryujin_combo_guard" -> {
                if (lt == 8 || lt == 20 || lt == 32) p.swing(InteractionHand.MAIN_HAND);
                if (lt == 43) setClientGuard(mc, true);
                if (lt == 51) setClientGuard(mc, false);
                if (angleIdx == 0 && lt == 4) grabAuditShot(mc, sc.id() + "_B1_idle_front34");
                if (angleIdx == 0 && lt == 12) grabAuditShot(mc, shotPrefix + "_slash1_front34");
                if (angleIdx == 1 && lt == 24) grabAuditShot(mc, shotPrefix + "_slash2_right");
                if (angleIdx == 2 && lt == 36) grabAuditShot(mc, shotPrefix + "_slash3_left");
                if (angleIdx == 3 && lt == 47) grabAuditShot(mc, shotPrefix + "_guard_back");
            }
            case "03_sword_benihime_combo" -> {
                if (lt == 8 || lt == 20 || lt == 32) p.swing(InteractionHand.MAIN_HAND);
                if (lt == 42) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "nake", 12);
                if (angleIdx == 0 && lt == 4) grabAuditShot(mc, sc.id() + "_B1_idle_front34");
                if (angleIdx == 0 && lt == 12) grabAuditShot(mc, shotPrefix + "_slash1_front34");
                if (angleIdx == 1 && lt == 24) grabAuditShot(mc, shotPrefix + "_slash2_right");
                if (angleIdx == 2 && lt == 36) grabAuditShot(mc, shotPrefix + "_slash3_left");
                if (angleIdx == 3 && lt == 46) grabAuditShot(mc, shotPrefix + "_nake_back");
            }
            case "04_sword_hyorinmaru_combo" -> {
                if (lt == 8 || lt == 20 || lt == 32) p.swing(InteractionHand.MAIN_HAND);
                if (lt == 42) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "glacial_zone", 12);
                if (angleIdx == 0 && lt == 4) grabAuditShot(mc, sc.id() + "_B1_idle_front34");
                if (angleIdx == 0 && lt == 12) grabAuditShot(mc, shotPrefix + "_slash1_front34");
                if (angleIdx == 1 && lt == 24) grabAuditShot(mc, shotPrefix + "_slash2_right");
                if (angleIdx == 2 && lt == 36) grabAuditShot(mc, shotPrefix + "_slash3_left");
                if (angleIdx == 3 && lt == 46) grabAuditShot(mc, shotPrefix + "_glacial_back");
            }
            case "05_sword_senbonzakura_combo" -> {
                if (lt == 8 || lt == 20 || lt == 32) p.swing(InteractionHand.MAIN_HAND);
                if (lt == 42) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "petal_stream", 12);
                if (angleIdx == 0 && lt == 4) grabAuditShot(mc, sc.id() + "_B1_idle_front34");
                if (angleIdx == 0 && lt == 12) grabAuditShot(mc, shotPrefix + "_slash1_front34");
                if (angleIdx == 1 && lt == 24) grabAuditShot(mc, shotPrefix + "_slash2_right");
                if (angleIdx == 2 && lt == 4) grabAuditShot(mc, shotPrefix + "_idle_left_handback");
                if (angleIdx == 3 && lt == 46) grabAuditShot(mc, shotPrefix + "_conductor_back");
            }
            case "06_sword_nozarashi_combo" -> {
                if (lt == 8 || lt == 20 || lt == 32) p.swing(InteractionHand.MAIN_HAND);
                if (lt == 43) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "brutal_cut", 10);
                if (angleIdx == 0 && lt == 4) grabAuditShot(mc, sc.id() + "_B1_idle_front34");
                if (angleIdx == 0 && lt == 13) grabAuditShot(mc, shotPrefix + "_slash1_front34");
                if (angleIdx == 1 && lt == 25) grabAuditShot(mc, shotPrefix + "_slash2_right");
                if (angleIdx == 2 && lt == 37) grabAuditShot(mc, shotPrefix + "_slash3_left");
                if (angleIdx == 3 && lt == 47) grabAuditShot(mc, shotPrefix + "_brutal_back");
            }
            case "06b_sword_dualwield_5hit_combo" -> {
                // Full 72 ticks per angle -> ALL 5 distinct Dual-Wield hits play 100% uninterrupted!
                // Hit 1 (X-Cross): lt=4 | Hit 2 (Alt Horiz): lt=18 | Hit 3 (Twin Rising): lt=32 | Hit 4 (Cyclone 360): lt=46 | Hit 5 (Twin Slam): lt=59
                if (lt == 4 || lt == 18 || lt == 32 || lt == 46 || lt == 59) p.swing(InteractionHand.MAIN_HAND);
                if (angleIdx == 0 && lt == 2) grabAuditShot(mc, sc.id() + "_B1_idle_frontright");
                if (angleIdx == 0 && lt == 8) grabAuditShot(mc, shotPrefix + "_hit1_xcross");
                if (angleIdx == 0 && lt == 23) grabAuditShot(mc, shotPrefix + "_hit2_althoriz");
                if (angleIdx == 1 && lt == 38) grabAuditShot(mc, shotPrefix + "_hit3_twinrising");
                if (angleIdx == 2 && lt == 51) grabAuditShot(mc, shotPrefix + "_hit4_cyclone360");
                if (angleIdx == 3 && lt == 66) grabAuditShot(mc, shotPrefix + "_hit5_twinslam_back");
            }
            case "07_shinigami_yari_5hit_combo" -> {
                if (angleIdx == 3 && lt <= 16) {
                    mc.options.keyUp.setDown(lt >= 2 && lt <= 15);
                    p.setSprinting(lt >= 2 && lt <= 15);
                    if (lt == 11) grabAuditShot(mc, sc.id() + "_B2_yari_run_back");
                    if (lt == 16) { mc.options.keyUp.setDown(false); p.setSprinting(false); }
                } else {
                    if (lt == 6 || lt == 15 || lt == 24 || lt == 33 || lt == 42) p.swing(InteractionHand.MAIN_HAND);
                }
                if (angleIdx == 0 && lt == 3) grabAuditShot(mc, sc.id() + "_B1_yari_idle_front34");
                if (angleIdx == 0 && lt == 9) grabAuditShot(mc, shotPrefix + "_hit1_thrust_front34");
                if (angleIdx == 1 && lt == 19) grabAuditShot(mc, shotPrefix + "_hit2_sweep_right");
                if (angleIdx == 2 && lt == 37) grabAuditShot(mc, shotPrefix + "_hit4_tornado_left");
                if (angleIdx == 3 && lt == 46) grabAuditShot(mc, shotPrefix + "_hit5_slam_back");
            }
            case "08_quincy_bow_skills_vollstandig" -> {
                if (angleIdx < 3) {
                    if (lt == 8) {
                        mc.options.keyUse.setDown(true);
                        if (mc.gameMode != null) mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
                    }
                    if (lt == 22) {
                        mc.options.keyUse.setDown(false);
                        if (mc.gameMode != null) mc.gameMode.releaseUsingItem(p);
                    }
                    if (lt == 28) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "seele_schneider", 12);
                    if (lt == 41) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "heilig_nova", 12);
                    if (angleIdx == 0 && lt == 16) grabAuditShot(mc, shotPrefix + "_bow_aim_front34");
                    if (angleIdx == 1 && lt == 16) grabAuditShot(mc, shotPrefix + "_bow_aim_right");
                    if (angleIdx == 2 && lt == 33) grabAuditShot(mc, shotPrefix + "_seele_left");
                } else {
                    if (lt == 2) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "bankai_quincy", 22);
                    if (lt == 26) {
                        PlayerCapability.get(p).ifPresent(d -> d.getQuincy().setVollstandigActive(true));
                        net.minecraft.nbt.CompoundTag vtag = new net.minecraft.nbt.CompoundTag();
                        vtag.putInt("age", 180);
                        vtag.putDouble("x", p.getX());
                        vtag.putDouble("y", -58.2);
                        vtag.putDouble("z", p.getZ());
                        vtag.putFloat("yaw", 0.0F);
                        vtag.putBoolean("active", true);
                        vtag.putBoolean("crimson", true);
                        vtag.putInt("steps", 3);
                        vtag.putInt("shotAge", 40);
                        QuincyVollstandigVisuals.accept(p.getId(), vtag);
                        p.getAbilities().flying = true;
                        p.setPos(p.getX(), -58.2, p.getZ());
                    }
                    if (lt == 12) grabAuditShot(mc, shotPrefix + "_vollstandig_release_back");
                    if (lt == 38) grabAuditShot(mc, sc.id() + "_B1_vollstandig_hover_back");
                }
            }
            case "09_bankai_hyorinmaru_wings_ryusenka" -> {
                if (angleIdx == 0) {
                    if (lt == 3) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "bankai_hyorinmaru", 22);
                    if (lt == 27) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "ryusenka", 22);
                    if (lt == 13) grabAuditShot(mc, shotPrefix + "_release_front34");
                    if (lt == 36) grabAuditShot(mc, sc.id() + "_B1_ryusenka_front34");
                } else if (angleIdx == 1) {
                    mc.options.keyUp.setDown(lt >= 16 && lt <= 48);
                    p.setSprinting(lt >= 26 && lt <= 48);
                    if (lt == 36) grabAuditShot(mc, shotPrefix + "_wings_sprint_right");
                } else if (angleIdx == 2) {
                    if (lt == 4) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "hydra_assault", 20);
                    if (lt == 28 || lt == 40) p.swing(InteractionHand.MAIN_HAND);
                    if (lt == 14) grabAuditShot(mc, shotPrefix + "_hydra_left");
                } else {
                    mc.options.keyUp.setDown(lt >= 18 && lt <= 46);
                    p.setSprinting(lt >= 28 && lt <= 46);
                    if (lt == 10) grabAuditShot(mc, shotPrefix + "_wings_tail_back");
                }
            }
            case "10_bankai_senbonzakura_hakuteiken" -> {
                if (lt == 3) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "bankai_senbonzakura", 22);
                if (lt == 28) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "hakuteiken", 22);
                if (angleIdx == 0 && lt == 13) grabAuditShot(mc, shotPrefix + "_drop_front34");
                if (angleIdx == 1 && lt == 37) grabAuditShot(mc, shotPrefix + "_hakuteiken_right");
                if (angleIdx == 2 && lt == 13) grabAuditShot(mc, shotPrefix + "_drop_left");
                if (angleIdx == 3 && lt == 37) grabAuditShot(mc, shotPrefix + "_hakuteiken_back");
            }
            case "11_bankai_benihime_marionette_v8" -> {
                if (t == 3) {
                    com.bleachmod.client.particle.BenihimeRenderer.beginFollowing(p.getId(), p.position(), new Vec3(0, 0, 1));
                }
                if (t % 10 == 0) {
                    com.bleachmod.client.particle.BenihimeRenderer.accept(
                            new com.bleachmod.common.network.s2c.BenihimeFrameS2C(
                                    p.getId(), com.bleachmod.common.network.s2c.BenihimeFrameS2C.QUEEN,
                                    p.position(), p.position(), new Vec3(0, 0, 1), 1.0F, 1.0F, 0));
                }
                if (angleIdx == 0) {
                    if (lt == 3) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "bankai_benihime", 22);
                    if (lt == 28) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "dissection", 20);
                    if (lt == 14) grabAuditShot(mc, shotPrefix + "_marionette_front34");
                } else if (angleIdx == 1) {
                    mc.options.keyUp.setDown(lt >= 5 && lt <= 30);
                    if (lt == 34) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "reconstruction", 16);
                    if (lt == 20) grabAuditShot(mc, shotPrefix + "_hair_walk_right");
                } else if (angleIdx == 2) {
                    if (lt == 6) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "dissection", 20);
                    if (lt == 16) grabAuditShot(mc, shotPrefix + "_dissection_left");
                } else {
                    mc.options.keyUp.setDown(lt >= 5 && lt <= 24);
                    if (lt == 30) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "bankai_benihime", 20);
                    if (lt == 18) grabAuditShot(mc, shotPrefix + "_marionette_back");
                }
            }
            case "12_bankai_ryujin_skills_release" -> {
                if (angleIdx == 0) {
                    if (lt == 3) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "bankai_ryujin", 22);
                    if (lt == 28) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "flame_barrage", 20);
                    if (lt == 13) grabAuditShot(mc, shotPrefix + "_release_front34");
                } else if (angleIdx == 1) {
                    if (lt == 3) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "flame_tornado", 22);
                    if (lt == 28) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "higashi", 22);
                    if (lt == 13) grabAuditShot(mc, shotPrefix + "_pillar_slam_right");
                } else if (angleIdx == 2) {
                    if (lt == 3) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "flame_barrage", 22);
                    if (lt == 28) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "sealed_cut", 18);
                    if (lt == 13) grabAuditShot(mc, shotPrefix + "_barrage_left");
                } else {
                    if (lt == 3) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "higashi", 22);
                    if (lt == 28) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "bankai_ryujin", 22);
                    if (lt == 14) grabAuditShot(mc, shotPrefix + "_higashi_back");
                }
            }
            case "vfx_01_hakuteiken_3d_wings" -> {
                if (lt == 10) com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), "hakuteiken", 28);
                if (lt == 42) p.swing(InteractionHand.MAIN_HAND);
                if (angleIdx == 0 && lt == 20) grabAuditShot(mc, shotPrefix + "_hakuteiken_front34");
                if (angleIdx == 1 && lt == 20) grabAuditShot(mc, shotPrefix + "_hakuteiken_right");
                if (angleIdx == 2 && lt == 20) grabAuditShot(mc, shotPrefix + "_hakuteiken_left");
                if (angleIdx == 3 && lt == 20) grabAuditShot(mc, shotPrefix + "_hakuteiken_back");
            }
            case "vfx_02_quincy_vollstandig_3d" -> {
                boolean isCrimson = angleIdx < 2; // A1/A2 = Crimson lineage, A3/A4 = Classic Cyan lineage!
                if (lt == 2) {
                    PlayerCapability.get(p).ifPresent(d -> d.getQuincy().setVollstandigActive(true));
                    net.minecraft.nbt.CompoundTag vtag = new net.minecraft.nbt.CompoundTag();
                    // Starts at age=136: lt 2..25 shows full-body circular Transformation Light Column covering player,
                    // lt 26..39 shows column clearing in a burst, lt 40..51 shows player emerged cleanly with raised wings!
                    vtag.putInt("age", 136);
                    vtag.putDouble("x", p.getX());
                    vtag.putDouble("y", -58.4);
                    vtag.putDouble("z", p.getZ());
                    vtag.putFloat("yaw", 0.0F);
                    vtag.putBoolean("active", true);
                    vtag.putBoolean("crimson", isCrimson);
                    vtag.putInt("steps", 3);
                    vtag.putInt("shotAge", 40);
                    QuincyVollstandigVisuals.accept(p.getId(), vtag);
                    p.getAbilities().flying = true;
                    p.setPos(p.getX(), -58.4, p.getZ());
                }
                if (angleIdx == 0 && lt == 14) grabAuditShot(mc, shotPrefix + "_crimson_column_front34");
                if (angleIdx == 0 && lt == 44) grabAuditShot(mc, shotPrefix + "_crimson_wings_front34");
                if (angleIdx == 1 && lt == 44) grabAuditShot(mc, shotPrefix + "_crimson_wings_right");
                if (angleIdx == 2 && lt == 14) grabAuditShot(mc, shotPrefix + "_cyan_column_left");
                if (angleIdx == 2 && lt == 44) grabAuditShot(mc, shotPrefix + "_cyan_wings_left");
                if (angleIdx == 3 && lt == 44) grabAuditShot(mc, shotPrefix + "_cyan_wings_back");
            }
            case "vfx_03_quincy_bow_progressive_draw" -> {
                if (lt == 5) {
                    mc.options.keyUse.setDown(true);
                    if (mc.gameMode != null) mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
                }
                if (lt == 32) {
                    mc.options.keyUse.setDown(false);
                    if (mc.gameMode != null) mc.gameMode.releaseUsingItem(p);
                }
                if (angleIdx == 0 && lt == 7)  grabAuditShot(mc, shotPrefix + "_pull00_front34");
                if (angleIdx == 0 && lt == 16) grabAuditShot(mc, shotPrefix + "_pull50_front34");
                if (angleIdx == 0 && lt == 28) grabAuditShot(mc, shotPrefix + "_pull100_front34");
                if (angleIdx == 1 && lt == 26) grabAuditShot(mc, shotPrefix + "_pull100_right");
                if (angleIdx == 2 && lt == 26) grabAuditShot(mc, shotPrefix + "_pull100_left");
                if (angleIdx == 3 && lt == 26) grabAuditShot(mc, shotPrefix + "_pull100_back");
            }
            case "vfx_04_ryujin_zanjitsu_gokui_army" -> {
                if (angleIdx == 0 && lt == 4 && mc.hasSingleplayerServer()) {
                    var s = mc.getSingleplayerServer();
                    s.execute(() -> {
                        var sp = s.getPlayerList().getPlayers().stream().findFirst().orElse(null);
                        if (sp != null) {
                            PlayerCapability.get(sp).ifPresent(d -> {
                                d.getStatus().setCooldownsDisabled(true);
                                d.getResources().setCostsDisabled(true);
                                com.bleachmod.common.technique.TechniqueService.executeSlot(sp, d, 3);
                            });
                        }
                    });
                }
                // Showcase the new aggressive 1-handed Ryujin Bankai stance & 3-hit combo inside the Solar Cloak!
                if (angleIdx >= 1 && (lt == 16 || lt == 30 || lt == 42)) {
                    p.swing(InteractionHand.MAIN_HAND);
                }
                if (angleIdx == 0 && lt == 10) grabAuditShot(mc, shotPrefix + "_heat_explosion_front34");
                if (angleIdx == 0 && lt == 34) grabAuditShot(mc, shotPrefix + "_cloak_1h_front34");
                if (angleIdx == 1 && lt == 20) grabAuditShot(mc, shotPrefix + "_cloak_1h_slash_right");
                if (angleIdx == 2 && lt == 24) grabAuditShot(mc, shotPrefix + "_cloak_1h_left");
                if (angleIdx == 3 && lt == 24) grabAuditShot(mc, shotPrefix + "_cloak_1h_back");
            }
        }
    }

    private static void finishAndExit(Minecraft mc) {
        finished = true;
        if (AUDIT_ANIM_MODE) {
            RyujinQaVideoRecorder.finish();
            releaseAuditInputs(mc);
            RpgCameraController.setQaOrbit(false, 0.0F, 0.0F, 3.6F, 0.0F);
        }
        try {
            Path repo = mc.gameDirectory.toPath().toAbsolutePath().normalize();
            while (repo != null && !Files.exists(repo.resolve("build.gradle"))) repo = repo.getParent();
            Path outDir = (repo != null ? repo : mc.gameDirectory.toPath()).resolve("output").resolve("onda4_perf");
            Files.createDirectories(outDir);
            Path outFile = outDir.resolve("benchmark_" + LABEL + ".json");
            Files.writeString(outFile, new GsonBuilder().setPrettyPrinting().create().toJson(report));
            LOG.info("Onda4Perf [{}] WROTE REPORT -> {}", LABEL, outFile.toAbsolutePath());
        } catch (Exception e) {
            LOG.error("Onda4Perf failed writing report", e);
        }
        mc.stop();
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
