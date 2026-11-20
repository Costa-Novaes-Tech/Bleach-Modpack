package com.labd.spearqa;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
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
 * Gate B Isolated Forge 1.20.1 + GeckoLib 4.8.4 Visual Calibration & Unarmed Locomotion Harness.
 * - Includes 35-tick chunk warmup BEFORE tick 0 so background horizon never pops in on frame 0.
 * - Pre-syncs clip keys on gap segments so frame 0 of every chapter shows exact synced GeckoLib animation.
 * - Async 2-thread PNG encoding for zero dropped ticks.
 * - Gated strictly by -Dlabd.humanoidQa.enabled=true.
 */
@Mod.EventBusSubscriber(modid = LabDSpearQaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HumanoidGateBQaHarness {
    private static final Logger LOGGER = LoggerFactory.getLogger(HumanoidGateBQaHarness.class);
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("labd.humanoidQa.enabled", "false"));
    private static final double ANIM_SPEED = Double.parseDouble(System.getProperty("labd.humanoidQa.animSpeed", "0.25"));
    private static final int WARMUP_TICKS = 35;

    private record Segment(
            String chapterId,
            String title,
            String clipKey,
            String camMode,
            int lengthTicks,
            double clipDurationSec,
            String moveMode
    ) {}

    private static final List<Segment> SCHEDULE = buildSchedule();
    private static final int TOTAL_TICKS = computeTotalTicks();

    private static List<Segment> buildSchedule() {
        List<Segment> segs = new ArrayList<>();
        // 1. 4-angle neutral model turntable (proves clean 32px proportions, face, shihakusho, zero gaps)
        segs.add(new Segment("01_modelo_360", "01. Modelo 3D Humanoide Base (Neutro)", "calib_neutral", "front", 28, 1.00, "static"));
        segs.add(new Segment("01_modelo_360", "01. Modelo 3D Humanoide Base (Neutro)", "calib_neutral", "front_right_3_4", 28, 1.00, "static"));
        segs.add(new Segment("01_modelo_360", "01. Modelo 3D Humanoide Base (Neutro)", "calib_neutral", "profile_left", 28, 1.00, "static"));
        segs.add(new Segment("01_modelo_360", "01. Modelo 3D Humanoide Base (Neutro)", "calib_neutral", "back", 28, 1.00, "static"));

        // 2. Axis & Joint Calibration Proof in Real Forge (proves X/Y/Z signs anatomically!)
        segs.add(new Segment("_gap_c1", "gap", "calib_torso_fwd", "profile_left", 4, 1.00, "static"));
        segs.add(new Segment("02_calibracao_eixos", "02a. Calibracao: Tronco Inclinado p/ FRENTE (+X)", "calib_torso_fwd", "profile_left", 44, 1.00, "static"));
        segs.add(new Segment("_gap_c2", "gap", "calib_knee_bend", "profile_left", 4, 1.00, "static"));
        segs.add(new Segment("02_calibracao_eixos", "02b. Calibracao: Joelho Dobrando p/ TRAS (+X)", "calib_knee_bend", "profile_left", 44, 1.00, "static"));
        segs.add(new Segment("_gap_c3", "gap", "calib_elbow_bend", "profile_left", 4, 1.00, "static"));
        segs.add(new Segment("02_calibracao_eixos", "02c. Calibracao: Cotovelos Dobrando p/ FRENTE (-X)", "calib_elbow_bend", "profile_left", 44, 1.00, "static"));
        segs.add(new Segment("_gap_c4", "gap", "calib_abduct_yaw", "front_right_3_4", 4, 1.00, "static"));
        segs.add(new Segment("02_calibracao_eixos", "02d. Calibracao: Abducao Z + Torcao Y", "calib_abduct_yaw", "front_right_3_4", 44, 1.00, "static"));

        // 3. Unarmed Idle (2.4s -> 96t @ 0.25x for half-cycle + breathe, shown in 3/4 + profile)
        segs.add(new Segment("_gap_idle", "gap", "idle", "front_right_3_4", 6, 2.40, "static"));
        segs.add(new Segment("03_idle", "03. Idle Desarmado (humanoid_idle)", "idle", "front_right_3_4", 96, 2.40, "static"));
        segs.add(new Segment("03_idle", "03. Idle Desarmado (humanoid_idle)", "idle", "profile_left", 96, 2.40, "static"));

        // 4. Unarmed Walk Cycle (0.90s -> 72t per cycle @ 0.25x; 2 full cycles = 144t in both views)
        segs.add(new Segment("_gap_walk1", "gap", "walk_loop", "profile_left", 10, 0.90, "reset_walk"));
        segs.add(new Segment("04_caminhada", "04. Caminhada Desarmada (humanoid_walk_loop)", "walk_loop", "profile_left", 144, 1.80, "walk"));
        segs.add(new Segment("_gap_walk2", "gap", "walk_loop", "front_right_3_4", 10, 0.90, "reset_walk"));
        segs.add(new Segment("04_caminhada", "04. Caminhada Desarmada (humanoid_walk_loop)", "walk_loop", "front_right_3_4", 144, 1.80, "walk"));

        // 5. Unarmed Run Chain: run_start (0.35s=28t) -> 2x run_loop (1.20s=96t) -> run_stop (0.40s=32t)
        segs.add(new Segment("_gap_run1", "gap", "idle", "profile_left", 10, 2.40, "reset_run"));
        segs.add(new Segment("05_corrida", "05. Corrida: Inicio (run_start)", "run_start", "profile_left", 28, 0.35, "run_start"));
        segs.add(new Segment("05_corrida", "05. Corrida: Ciclo (run_loop)", "run_loop", "profile_left", 96, 1.20, "run_loop"));
        segs.add(new Segment("05_corrida", "05. Corrida: Parada (run_stop)", "run_stop", "profile_left", 32, 0.40, "run_stop"));
        segs.add(new Segment("_gap_run2", "gap", "idle", "front_right_3_4", 10, 2.40, "reset_run"));
        segs.add(new Segment("05_corrida", "05. Corrida: Inicio (run_start)", "run_start", "front_right_3_4", 28, 0.35, "run_start"));
        segs.add(new Segment("05_corrida", "05. Corrida: Ciclo (run_loop)", "run_loop", "front_right_3_4", 96, 1.20, "run_loop"));
        segs.add(new Segment("05_corrida", "05. Corrida: Parada (run_stop)", "run_stop", "front_right_3_4", 32, 0.40, "run_stop"));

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

    private static boolean worldLaunched = false;
    private static boolean scenarioInitialized = false;
    private static boolean finished = false;
    private static boolean capturePending = false;

    private static int startupTicks = 0;
    private static int warmupCounter = 0;
    private static int qaTick = 0;
    private static int lastCapturedTick = -1;
    private static Segment lastCapturedSeg = SCHEDULE.get(0);
    private static int lastCapturedLocalTick = 0;

    private static UUID entityUuid = null;
    private static Path framesDir;
    private static BufferedWriter telemetryWriter;
    private static final ExecutorService PNG_WRITER = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "labd-gateb-png");
        t.setDaemon(true);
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
        Path gameDir = mc.gameDirectory.toPath();
        framesDir = gameDir.resolve("gateb-qa-frames");
        try {
            Files.createDirectories(framesDir);
            telemetryWriter = Files.newBufferedWriter(gameDir.resolve("gateb_qa_telemetry.jsonl"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed initializing Gate B QA outputs", e);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || finished || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();

        if (!worldLaunched && mc.level == null) {
            startupTicks++;
            if (mc.getOverlay() == null && mc.screen != null && mc.screen.getClass().getSimpleName().contains("Accessibility")) {
                mc.setScreen(new TitleScreen());
                return;
            }
            if (mc.getOverlay() == null && mc.screen instanceof TitleScreen && startupTicks >= 10) {
                worldLaunched = true;
                String worldName = "labd_gateb_qa_" + System.currentTimeMillis();
                LevelSettings settings = new LevelSettings(
                        worldName, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                        new GameRules(), WorldDataConfiguration.DEFAULT
                );
                mc.createWorldOpenFlows().createFreshLevel(
                        worldName, settings, new WorldOptions(0L, false, false),
                        reg -> reg.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions()
                );
            }
            return;
        }

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (mc.level == null || mc.player == null || server == null) return;

        ServerLevel overworld = server.overworld();
        if (!scenarioInitialized) {
            scenarioInitialized = true;
            initOutputs(mc);
            mc.options.hideGui = true;
            mc.options.fov().set(50);
            mc.options.renderDistance().set(6);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setInvisible(true);
            mc.player.getAbilities().mayfly = true;
            mc.player.getAbilities().flying = true;
            mc.player.noPhysics = true;

            server.execute(() -> {
                overworld.setDayTime(6000L);
                overworld.setWeatherParameters(6000, 0, false, false);
                overworld.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                overworld.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(false, server);

                for (int dx = -10; dx <= 10; dx++) {
                    for (int dz = -26; dz <= 10; dz++) {
                        boolean alt = ((dx + dz) & 1) == 0;
                        var floorBlk = alt ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState();
                        overworld.setBlockAndUpdate(new BlockPos(dx, -61, dz), floorBlk);
                        for (int dy = -60; dy <= -54; dy++) {
                            overworld.setBlockAndUpdate(new BlockPos(dx, dy, dz), Blocks.AIR.defaultBlockState());
                        }
                    }
                }
                // Subtle center line markers flush in floor
                for (int dz = -20; dz <= 6; dz += 4) {
                    overworld.setBlockAndUpdate(new BlockPos(0, -61, dz), Blocks.POLISHED_DIORITE.defaultBlockState());
                }

                HumanoidDummyEntity dummy = LabDSpearQaMod.HUMANOID_DUMMY.get().create(overworld);
                if (dummy != null) {
                    dummy.moveTo(0.5, -60.0, -0.5, 180.0f, 0.0f);
                    dummy.setYBodyRot(180.0f);
                    dummy.setYHeadRot(180.0f);
                    dummy.setClipKey("calib_neutral");
                    overworld.addFreshEntity(dummy);
                    entityUuid = dummy.getUUID();
                }
            });
            return;
        }

        HumanoidDummyEntity clientEnt = findClientDummy(mc);
        if (entityUuid == null || mc.screen != null || clientEnt == null) return;

        // Warmup ticks so chunks & grass horizon load completely before frame 0!
        if (warmupCounter < WARMUP_TICKS) {
            warmupCounter++;
            positionCamera(mc, clientEnt.position(), "front");
            return;
        }

        final int tNow = qaTick++;
        if (tNow >= TOTAL_TICKS) {
            finishAndStop(mc, server);
            return;
        }

        LookupResult lr = lookupTick(tNow);
        Segment seg = lr.seg;
        int localT = lr.localTick;
        lastCapturedTick = tNow;
        lastCapturedSeg = seg;
        lastCapturedLocalTick = localT;

        server.execute(() -> {
            HumanoidDummyEntity ent = findDummy(overworld);
            if (ent == null) return;

            ent.setYRot(180.0f);
            ent.setYBodyRot(180.0f);
            ent.setYHeadRot(180.0f);
            ent.setClipKey(seg.clipKey);

            switch (seg.moveMode) {
                case "reset_walk", "reset_run" -> {
                    ent.setDeltaMovement(Vec3.ZERO);
                    if (localT == 0) ent.moveTo(0.5, -60.0, 4.5, 180.0f, 0.0f);
                }
                case "walk" -> ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -0.105 * ANIM_SPEED);
                case "run_start" -> ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -0.14 * ANIM_SPEED);
                case "run_loop" -> ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -0.22 * ANIM_SPEED);
                case "run_stop" -> {
                    double decay = Math.max(0.0, 1.0 - (localT / (double) seg.lengthTicks));
                    ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -0.10 * ANIM_SPEED * decay);
                }
                default -> ent.setDeltaMovement(Vec3.ZERO);
            }
        });

        positionCamera(mc, clientEnt.position(), seg.camMode);
        capturePending = true;
    }

    private static void positionCamera(Minecraft mc, Vec3 base, String camMode) {
        double radius = 4.20;
        double lx = base.x;
        double ly = base.y + 0.96;
        double lz = base.z;
        // Player eye height in MC 1.20.1 is 1.62 above player feet position!
        double eyeY = base.y + 1.32;
        double playerFeetY = eyeY - 1.62;
        double cx, cz;
        switch (camMode) {
            case "front" -> { cx = lx; cz = lz - radius; }
            case "back" -> { cx = lx; cz = lz + radius; }
            case "profile_left" -> { cx = lx - radius; cz = lz; }
            default -> {
                double d = radius * 0.70710678;
                cx = lx + d;
                cz = lz - d;
            }
        }
        double dx = lx - cx;
        double dy = ly - eyeY;
        double dz = lz - cz;
        float yaw = (float) (Math.atan2(-dx, dz) * 180.0 / Math.PI);
        float pitch = (float) (-Math.atan2(dy, Math.hypot(dx, dz)) * 180.0 / Math.PI);
        mc.player.setPos(cx, playerFeetY, cz);
        mc.player.setPosRaw(cx, playerFeetY, cz);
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
        Path outPng = framesDir.resolve(fname);
        NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        PNG_WRITER.submit(() -> {
            try (img) {
                img.writeToFile(outPng);
            } catch (IOException e) {
                LOGGER.warn("Failed capturing {}", fname, e);
            }
        });

        String activeAnim = "none";
        String ctrlState = "unknown";
        AnimationController<?> ctrl = clientEnt.getAnimatableInstanceCache()
                .getManagerForId(clientEnt.getId())
                .getAnimationControllers()
                .get("humanoid_state_controller");
        if (ctrl != null) {
            ctrlState = String.valueOf(ctrl.getAnimationState());
            if (ctrl.getCurrentAnimation() != null && ctrl.getCurrentAnimation().animation() != null) {
                activeAnim = ctrl.getCurrentAnimation().animation().name();
            }
        }

        if (telemetryWriter != null) {
            try {
                telemetryWriter.write(String.format(
                        Locale.ROOT,
                        "{\"tick\":%d,\"chapter_id\":\"%s\",\"title\":\"%s\",\"clip_key\":\"%s\",\"gecko_anim\":\"%s\",\"ctrl_state\":\"%s\",\"cam\":\"%s\",\"local_tick\":%d,\"seg_ticks\":%d,\"clip_dur_s\":%.2f,\"speed\":%.2f,\"x\":%.3f,\"y\":%.3f,\"z\":%.3f,\"on_ground\":%b,\"file\":\"%s\"}\n",
                        lastCapturedTick,
                        lastCapturedSeg.chapterId,
                        lastCapturedSeg.title,
                        lastCapturedSeg.clipKey,
                        activeAnim,
                        ctrlState,
                        lastCapturedSeg.camMode,
                        lastCapturedLocalTick,
                        lastCapturedSeg.lengthTicks,
                        lastCapturedSeg.clipDurationSec,
                        ANIM_SPEED,
                        clientEnt.getX(), clientEnt.getY(), clientEnt.getZ(),
                        clientEnt.onGround(),
                        fname
                ));
            } catch (IOException e) {
                LOGGER.warn("Gate B telemetry write error", e);
            }
        }
    }

    private static void finishAndStop(Minecraft mc, MinecraftServer server) {
        finished = true;
        PNG_WRITER.shutdown();
        try {
            PNG_WRITER.awaitTermination(30, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }
        if (telemetryWriter != null) {
            try {
                telemetryWriter.flush();
                telemetryWriter.close();
            } catch (IOException ignored) {
            }
        }
        LOGGER.info("LabD GateB HumanoidQA: Completed all {} ticks cleanly. Stopping client.", TOTAL_TICKS);
        server.execute(() -> server.halt(false));
        mc.execute(mc::stop);
    }
}
