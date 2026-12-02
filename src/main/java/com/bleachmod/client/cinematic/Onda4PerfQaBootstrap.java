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

    private static final List<Scene> SCENES = LOD_MODE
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
        if (!ENABLED || finished || !samplingNow || event.phase != TickEvent.Phase.END) return;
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
            if (!LOD_MODE) {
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
            }
        });
    }

    private static void driveScene(Minecraft mc, Scene sc, int t) {
        var p = mc.player;
        if (p == null) return;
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

    private static void finishAndExit(Minecraft mc) {
        finished = true;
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
