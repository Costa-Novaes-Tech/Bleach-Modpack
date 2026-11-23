package com.labd.spearqa;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.core.animation.AnimationController;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Gate E Isolated Forge 1.20.1 + GeckoLib 4.8.4 QA Harness:
 *   Tests the Opt-In Articulated Skin Layers 3D Matrix across:
 *     1. OFF (Mod Absent / Disabled baseline)
 *     2. ON Full (Classic 4px or Slim 3px) — Front, 3/4, Back, Run, Crouch, Sword Swing
 *     3. ON Partial (Head + Torso only; Arms & Legs toggled OFF)
 *     4. ON Full + Vanilla Iron Armor (verifying auto-suppression & ZERO z-fighting!)
 * Gated strictly by -Dlabd.humanoidQa.gateE=true.
 */
@Mod.EventBusSubscriber(modid = LabDSpearQaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HumanoidGateEQaHarness {
    private static final Logger LOGGER = LoggerFactory.getLogger(HumanoidGateEQaHarness.class);
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("labd.humanoidQa.gateE", "false"));
    private static final boolean SLIM_MODE = Boolean.parseBoolean(System.getProperty("labd.humanoidQa.slim", "false"));
    private static final boolean ACC_MODE = Boolean.parseBoolean(System.getProperty("labd.humanoidQa.accessories", "false"));
    private static final double ANIM_SPEED = Double.parseDouble(System.getProperty("labd.humanoidQa.animSpeed", "0.25"));
    private static final int WARMUP_TICKS = 35;

    private record Segment(
            String chapterId,
            String title,
            String mode,       // "static", "move_z"
            String clipKey,
            String skinMode,   // "off", "full", "partial_ht"
            String armorKit,   // "none", "sword", "iron"
            String camMode,
            int lengthTicks,
            double speedBlkPerTick,
            boolean resetPos
    ) {}

    private static final List<Segment> SCHEDULE = buildSchedule();
    private static final int TOTAL_TICKS = computeTotalTicks();

    private static List<Segment> buildSchedule() {
        List<Segment> segs = new ArrayList<>();
        if (ACC_MODE) {
            segs.add(new Segment("03_acessorios_rosto", "03a. Chifres 3D (Hollow/Arrancar)", "static", "idle", "acc_horns", "none", "front_right_3_4", 24, 0.0, true));
            segs.add(new Segment("03_acessorios_rosto", "03b. Cabelo na Frente do Rosto (Franja)", "static", "idle", "acc_bangs", "none", "front_right_3_4", 24, 0.0, false));
            segs.add(new Segment("03_acessorios_rosto", "03c. Cabelo Espetado 3D", "static", "idle", "acc_spiky", "none", "front_right_3_4", 24, 0.0, false));
            segs.add(new Segment("03_acessorios_rosto", "03d. Barba 3D (Capitao)", "static", "idle", "acc_beard", "none", "front_right_3_4", 24, 0.0, false));
            segs.add(new Segment("03_acessorios_rosto", "03e. Tapa-Olho 3D (Zaraki/Shunsui)", "static", "idle", "acc_eyepatch", "none", "front_right_3_4", 24, 0.0, false));
            segs.add(new Segment("03_acessorios_rosto", "03f. Combo: Capitao Barbudo + Tapa-Olho + Haori 3D", "static", "idle", "acc_captain", "none", "front_right_3_4", 26, 0.0, false));
            segs.add(new Segment("03_acessorios_rosto", "03g. Combo: Arrancar Chifres + Franja no Rosto", "static", "idle", "acc_arrancar", "none", "front_right_3_4", 26, 0.0, false));
            segs.add(new Segment("03_acessorios_rosto", "03h. Combo: Chifres + Cabelo Espetado (Corrida)", "move_z", "run_loop", "acc_hollow_run", "none", "front_right_3_4", 44, 0.1559, true));
            return segs;
        }
        if (SLIM_MODE) {
            segs.add(new Segment("02_skin3d_slim_3px", "02a. Slim 3px + Skin 3D ON (Frente)", "static", "idle", "full", "none", "front", 28, 0.0, true));
            segs.add(new Segment("02_skin3d_slim_3px", "02b. Slim 3px + Skin 3D ON (3/4)", "static", "idle", "full", "none", "front_right_3_4", 28, 0.0, false));
            segs.add(new Segment("02_skin3d_slim_3px", "02c. Slim 3px + Skin 3D ON (Costas)", "static", "idle", "full", "none", "back", 28, 0.0, false));
            segs.add(new Segment("02_skin3d_slim_3px", "02d. Slim 3px + Skin 3D ON (Corrida Articulada)", "move_z", "run_loop", "full", "none", "front_right_3_4", 52, 0.1559, true));
            return segs;
        }
        // Classic 4px Full Opt-In Matrix
        segs.add(new Segment("01_skin3d_classic_matriz", "01a. Skin 3D OFF / Ausente (Base v7)", "static", "idle", "off", "none", "front_right_3_4", 26, 0.0, true));
        segs.add(new Segment("01_skin3d_classic_matriz", "01b. Skin 3D ON Completo (Frente)", "static", "idle", "full", "none", "front", 28, 0.0, true));
        segs.add(new Segment("01_skin3d_classic_matriz", "01b. Skin 3D ON Completo (3/4)", "static", "idle", "full", "none", "front_right_3_4", 28, 0.0, false));
        segs.add(new Segment("01_skin3d_classic_matriz", "01b. Skin 3D ON Completo (Costas Haori 3D)", "static", "idle", "full", "none", "back", 28, 0.0, false));
        segs.add(new Segment("01_skin3d_classic_matriz", "01c. Skin 3D ON: Corrida (Cotovelos & Joelhos)", "move_z", "run_loop", "full", "none", "front_right_3_4", 52, 0.1559, true));
        segs.add(new Segment("01_skin3d_classic_matriz", "01d. Skin 3D ON: Agachado (Coluna & Pernas)", "static", "crouch_idle", "full", "none", "front_right_3_4", 28, 0.0, true));
        segs.add(new Segment("01_skin3d_classic_matriz", "01e. Skin 3D ON: Espada em Combate", "static", "basic_sword_swing", "full", "sword", "front_right_3_4", 42, 0.0, true));
        segs.add(new Segment("01_skin3d_classic_matriz", "01f. Skin 3D Parcial (So Cabeca+Torso)", "static", "idle", "partial_ht", "none", "front_right_3_4", 28, 0.0, true));
        segs.add(new Segment("01_skin3d_classic_matriz", "01g. Skin 3D ON + Armadura Ferro (0 Z-Fight)", "static", "idle", "full", "iron", "front_right_3_4", 28, 0.0, true));
        return segs;
    }

    private static int computeTotalTicks() {
        int s = 0;
        for (Segment seg : SCHEDULE) s += seg.lengthTicks;
        return s;
    }

    private record LookupResult(Segment seg, int localTick) {}

    private static LookupResult lookupTick(int t) {
        int acc = 0;
        for (Segment seg : SCHEDULE) {
            if (t < acc + seg.lengthTicks) return new LookupResult(seg, t - acc);
            acc += seg.lengthTicks;
        }
        Segment last = SCHEDULE.get(SCHEDULE.size() - 1);
        return new LookupResult(last, last.lengthTicks - 1);
    }

    private static void applySkinMode(String skinMode) {
        ArticulatedSkinLayers3DLayer.SLIM_ARMS = SLIM_MODE;
        ArticulatedSkinLayers3DLayer.OVERLAY_TEX = new ResourceLocation(
                LabDSpearQaMod.MOD_ID,
                SLIM_MODE ? "textures/entity/ag_d_gate_e_skin_slim_64.png" : "textures/entity/ag_d_gate_e_skin_classic_64.png"
        );
        ArticulatedSkinLayers3DLayer.ACC_HORNS = false;
        ArticulatedSkinLayers3DLayer.ACC_FACE_BANGS = false;
        ArticulatedSkinLayers3DLayer.ACC_SPIKY_HAIR = false;
        ArticulatedSkinLayers3DLayer.ACC_BEARD = false;
        ArticulatedSkinLayers3DLayer.ACC_EYEPATCH = false;
        switch (skinMode) {
            case "full" -> {
                ArticulatedSkinLayers3DLayer.ENABLED = true;
                ArticulatedSkinLayers3DLayer.ENABLE_HEAD = true;
                ArticulatedSkinLayers3DLayer.ENABLE_TORSO = true;
                ArticulatedSkinLayers3DLayer.ENABLE_ARMS = true;
                ArticulatedSkinLayers3DLayer.ENABLE_LEGS = true;
            }
            case "partial_ht" -> {
                ArticulatedSkinLayers3DLayer.ENABLED = true;
                ArticulatedSkinLayers3DLayer.ENABLE_HEAD = true;
                ArticulatedSkinLayers3DLayer.ENABLE_TORSO = true;
                ArticulatedSkinLayers3DLayer.ENABLE_ARMS = false;
                ArticulatedSkinLayers3DLayer.ENABLE_LEGS = false;
            }
            case "acc_horns" -> {
                ArticulatedSkinLayers3DLayer.ENABLED = true;
                ArticulatedSkinLayers3DLayer.ENABLE_HEAD = false; ArticulatedSkinLayers3DLayer.ENABLE_TORSO = false;
                ArticulatedSkinLayers3DLayer.ENABLE_ARMS = false; ArticulatedSkinLayers3DLayer.ENABLE_LEGS = false;
                ArticulatedSkinLayers3DLayer.ACC_HORNS = true;
            }
            case "acc_bangs" -> {
                ArticulatedSkinLayers3DLayer.ENABLED = true;
                ArticulatedSkinLayers3DLayer.ENABLE_HEAD = false; ArticulatedSkinLayers3DLayer.ENABLE_TORSO = false;
                ArticulatedSkinLayers3DLayer.ENABLE_ARMS = false; ArticulatedSkinLayers3DLayer.ENABLE_LEGS = false;
                ArticulatedSkinLayers3DLayer.ACC_FACE_BANGS = true;
            }
            case "acc_spiky" -> {
                ArticulatedSkinLayers3DLayer.ENABLED = true;
                ArticulatedSkinLayers3DLayer.ENABLE_HEAD = false; ArticulatedSkinLayers3DLayer.ENABLE_TORSO = false;
                ArticulatedSkinLayers3DLayer.ENABLE_ARMS = false; ArticulatedSkinLayers3DLayer.ENABLE_LEGS = false;
                ArticulatedSkinLayers3DLayer.ACC_SPIKY_HAIR = true;
            }
            case "acc_beard" -> {
                ArticulatedSkinLayers3DLayer.ENABLED = true;
                ArticulatedSkinLayers3DLayer.ENABLE_HEAD = false; ArticulatedSkinLayers3DLayer.ENABLE_TORSO = false;
                ArticulatedSkinLayers3DLayer.ENABLE_ARMS = false; ArticulatedSkinLayers3DLayer.ENABLE_LEGS = false;
                ArticulatedSkinLayers3DLayer.ACC_BEARD = true;
            }
            case "acc_eyepatch" -> {
                ArticulatedSkinLayers3DLayer.ENABLED = true;
                ArticulatedSkinLayers3DLayer.ENABLE_HEAD = false; ArticulatedSkinLayers3DLayer.ENABLE_TORSO = false;
                ArticulatedSkinLayers3DLayer.ENABLE_ARMS = false; ArticulatedSkinLayers3DLayer.ENABLE_LEGS = false;
                ArticulatedSkinLayers3DLayer.ACC_EYEPATCH = true;
            }
            case "acc_captain" -> {
                ArticulatedSkinLayers3DLayer.ENABLED = true;
                ArticulatedSkinLayers3DLayer.ENABLE_HEAD = false; ArticulatedSkinLayers3DLayer.ENABLE_TORSO = true;
                ArticulatedSkinLayers3DLayer.ENABLE_ARMS = true; ArticulatedSkinLayers3DLayer.ENABLE_LEGS = true;
                ArticulatedSkinLayers3DLayer.ACC_BEARD = true;
                ArticulatedSkinLayers3DLayer.ACC_EYEPATCH = true;
            }
            case "acc_arrancar" -> {
                ArticulatedSkinLayers3DLayer.ENABLED = true;
                ArticulatedSkinLayers3DLayer.ENABLE_HEAD = false; ArticulatedSkinLayers3DLayer.ENABLE_TORSO = false;
                ArticulatedSkinLayers3DLayer.ENABLE_ARMS = false; ArticulatedSkinLayers3DLayer.ENABLE_LEGS = false;
                ArticulatedSkinLayers3DLayer.ACC_HORNS = true;
                ArticulatedSkinLayers3DLayer.ACC_FACE_BANGS = true;
            }
            case "acc_hollow_run" -> {
                ArticulatedSkinLayers3DLayer.ENABLED = true;
                ArticulatedSkinLayers3DLayer.ENABLE_HEAD = false; ArticulatedSkinLayers3DLayer.ENABLE_TORSO = true;
                ArticulatedSkinLayers3DLayer.ENABLE_ARMS = true; ArticulatedSkinLayers3DLayer.ENABLE_LEGS = true;
                ArticulatedSkinLayers3DLayer.ACC_HORNS = true;
                ArticulatedSkinLayers3DLayer.ACC_SPIKY_HAIR = true;
            }
            default -> ArticulatedSkinLayers3DLayer.ENABLED = false;
        }
    }

    private static void equipKit(HumanoidDummyEntity ent, String kit) {
        ent.setItemSlot(EquipmentSlot.MAINHAND, "sword".equals(kit) ? new ItemStack(Items.IRON_SWORD) : ItemStack.EMPTY);
        if ("iron".equals(kit)) {
            ent.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            ent.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            ent.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            ent.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        } else {
            ent.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            ent.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            ent.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            ent.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        }
    }

    private static boolean worldLaunched = false;
    private static boolean scenarioInitialized = false;
    private static boolean finished = false;
    private static boolean capturePending = false;
    private static int startupTicks = 0, warmupCounter = 0, qaTick = 0, lastCapturedTick = -1, lastCapturedLocalTick = 0;
    private static Segment lastCapturedSeg = SCHEDULE.get(0);
    private static String lastKitApplied = "";
    private static double actorX = 0.5, actorY = -60.0, actorZ = 2.0;
    private static UUID entityUuid = null;
    private static Path framesDir;
    private static BufferedWriter telemetryWriter;
    private static final ExecutorService PNG_WRITER = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "labd-gatee-png");
        t.setDaemon(false);
        return t;
    });

    private static HumanoidDummyEntity findDummy(ServerLevel level) {
        if (entityUuid == null) return null;
        return (level.getEntity(entityUuid) instanceof HumanoidDummyEntity d) ? d : null;
    }

    private static HumanoidDummyEntity findClientDummy(Minecraft mc) {
        if (mc.level == null || entityUuid == null) return null;
        for (var e : mc.level.entitiesForRendering()) {
            if (e instanceof HumanoidDummyEntity d && d.getUUID().equals(entityUuid)) return d;
        }
        return null;
    }

    private static void initOutputs(Minecraft mc) {
        try {
            Path gameDir = mc.gameDirectory.toPath();
            framesDir = gameDir.resolve("gatee-qa-frames");
            Files.createDirectories(framesDir);
            telemetryWriter = Files.newBufferedWriter(gameDir.resolve("gatee_qa_telemetry.jsonl"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || finished || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();

        if (!worldLaunched && mc.screen instanceof TitleScreen) {
            startupTicks++;
            if (startupTicks < 20) return;
            worldLaunched = true;
            WorldOptions worldOptions = new WorldOptions(2026112205L, false, false);
            LevelSettings settings = new LevelSettings("labd_gatee_qa", GameType.SPECTATOR, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("labd_gatee_qa", settings, worldOptions, (registries) -> {
                var preset = registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT);
                return preset.value().createWorldDimensions();
            });
            return;
        }

        if (mc.level == null || mc.player == null) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        ServerLevel overworld = server.overworld();

        if (!scenarioInitialized) {
            scenarioInitialized = true;
            initOutputs(mc);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            mc.options.bobView().set(false);
            mc.options.fov().set(54);

            server.execute(() -> {
                overworld.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                overworld.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
                overworld.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                overworld.setDayTime(5200);
                for (int x = -12; x <= 12; x++) {
                    for (int z = -16; z <= 12; z++) {
                        boolean dark = ((x + z) & 1) == 0;
                        overworld.setBlockAndUpdate(new BlockPos(x, -61, z), dark ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState());
                        for (int y = -60; y <= -55; y++) overworld.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                    }
                }
                HumanoidDummyEntity ent = LabDSpearQaMod.HUMANOID_DUMMY.get().create(overworld);
                if (ent != null) {
                    ent.moveTo(0.5, -60.0, 2.0, 180.0f, 0.0f);
                    ent.setYBodyRot(180.0f);
                    ent.setYHeadRot(180.0f);
                    ent.setClipKey("idle");
                    overworld.addFreshEntity(ent);
                    entityUuid = ent.getUUID();
                }
                var sp = server.getPlayerList().getPlayers().isEmpty() ? null : server.getPlayerList().getPlayers().get(0);
                if (sp != null) {
                    sp.setGameMode(GameType.SPECTATOR);
                    sp.teleportTo(overworld, 3.0, -59.5, -1.0, 45.0f, 10.0f);
                }
            });
            return;
        }

        if (warmupCounter < WARMUP_TICKS) { warmupCounter++; return; }
        HumanoidDummyEntity clientEnt = findClientDummy(mc);
        if (clientEnt == null) return;

        if (qaTick >= TOTAL_TICKS) {
            finished = true;
            ArticulatedSkinLayers3DLayer.ENABLED = false;
            PNG_WRITER.shutdown();
            try {
                PNG_WRITER.awaitTermination(90, TimeUnit.SECONDS);
                if (telemetryWriter != null) telemetryWriter.close();
            } catch (Exception e) {
                LOGGER.error("[GateEQa] Flush error", e);
            }
            mc.stop();
            return;
        }

        int tNow = qaTick++;
        LookupResult lr = lookupTick(tNow);
        Segment seg = lr.seg;
        int localT = lr.localTick;

        if (localT == 0 && seg.resetPos) { actorX = 0.5; actorY = -60.0; actorZ = 2.0; }
        if ("move_z".equals(seg.mode)) actorZ -= seg.speedBlkPerTick * ANIM_SPEED;

        applySkinMode(seg.skinMode);
        lastCapturedTick = tNow;
        lastCapturedSeg = seg;
        lastCapturedLocalTick = localT;

        final double fx = actorX, fy = actorY, fz = actorZ;
        final String fClip = seg.clipKey, fKit = seg.armorKit;
        server.execute(() -> {
            HumanoidDummyEntity ent = findDummy(overworld);
            if (ent == null) return;
            ent.setPos(fx, fy, fz);
            ent.setYRot(180.0f); ent.setYBodyRot(180.0f); ent.setYHeadRot(180.0f);
            ent.setDeltaMovement(Vec3.ZERO);
            ent.setClipKey(fClip);
            if (!fKit.equals(lastKitApplied)) {
                lastKitApplied = fKit;
                equipKit(ent, fKit);
            }
        });

        positionCamera(mc, new Vec3(actorX, actorY, actorZ), seg.camMode);
        capturePending = true;
    }

    private static void positionCamera(Minecraft mc, Vec3 base, String camMode) {
        double radius = 3.45;
        double lx = base.x, ly = base.y + 0.96, lz = base.z, eyeY = base.y + 1.30;
        double cx, cz;
        switch (camMode) {
            case "front" -> { cx = lx; cz = lz - radius; }
            case "back" -> { cx = lx; cz = lz + radius; }
            default -> {
                double d = radius * 0.70710678;
                cx = lx + d; cz = lz - d;
            }
        }
        double playerFeetY = eyeY - 1.62;
        double dx = lx - cx, dy = ly - eyeY, dz = lz - cz;
        float yaw = (float) (Math.atan2(-dx, dz) * 180.0 / Math.PI);
        float pitch = (float) (-Math.atan2(dy, Math.hypot(dx, dz)) * 180.0 / Math.PI);
        mc.player.setPos(cx, playerFeetY, cz); mc.player.setPosRaw(cx, playerFeetY, cz);
        mc.player.xo = cx; mc.player.yo = playerFeetY; mc.player.zo = cz;
        mc.player.setYRot(yaw); mc.player.yRotO = yaw;
        mc.player.setYHeadRot(yaw); mc.player.yHeadRotO = yaw;
        mc.player.setXRot(pitch); mc.player.xRotO = pitch;
    }

    @SubscribeEvent
    public static void onRenderTickEnd(TickEvent.RenderTickEvent event) {
        if (!ENABLED || finished || !capturePending || event.phase != TickEvent.Phase.END) return;
        capturePending = false;
        Minecraft mc = Minecraft.getInstance();
        HumanoidDummyEntity clientEnt = findClientDummy(mc);
        if (mc.level == null || clientEnt == null || framesDir == null || lastCapturedTick < 0) return;

        String fname = String.format(Locale.ROOT, "frame_%04d.png", lastCapturedTick);
        Path outFile = framesDir.resolve(fname);
        NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        PNG_WRITER.submit(() -> {
            try (img) { img.writeToFile(outFile); } catch (IOException e) { LOGGER.error("[GateEQa] Write err", e); }
        });

        try {
            Segment seg = lastCapturedSeg;
            String line = String.format(Locale.ROOT,
                    "{\"tick\":%d,\"file\":\"%s\",\"chapter_id\":\"%s\",\"title\":\"%s\",\"clip_key\":\"%s\",\"skin_mode\":\"%s\",\"slim\":%s,\"kit\":\"%s\",\"cam\":\"%s\",\"local_tick\":%d,\"seg_ticks\":%d,\"speed\":%.3f}\n",
                    lastCapturedTick, fname, seg.chapterId, seg.title.replace("\"", "'"), seg.clipKey, seg.skinMode, SLIM_MODE, seg.armorKit, seg.camMode,
                    lastCapturedLocalTick, seg.lengthTicks, ANIM_SPEED);
            telemetryWriter.write(line);
        } catch (IOException e) {
            LOGGER.error("[GateEQa] Telemetry error", e);
        }
    }
}
