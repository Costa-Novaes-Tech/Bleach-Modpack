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
 * Slow-motion (0.25x native GeckoLib AnimationController speed) detailed Forge 1.20.1 capture harness.
 * Gated strictly by -Dlabd.spearQa.slowCapture=true so existing ForgeQaHarness & PerfBenchHarness remain untouched.
 */
@Mod.EventBusSubscriber(modid = LabDSpearQaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SlowVideoQaHarness {
    private static final Logger LOGGER = LoggerFactory.getLogger(SlowVideoQaHarness.class);
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("labd.spearQa.slowCapture", "false"));
    private static final double ANIM_SPEED = Double.parseDouble(System.getProperty("labd.spearQa.animSpeed", "0.25"));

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
        // 1. Guard idle (2.0s clip -> 8.0s at 0.25x)
        segs.add(new Segment("01_guard_idle", "01. Guarda / Idle (spear_guard_idle)", "guard_idle", "front_right_3_4", 90, 2.00, "static"));
        segs.add(new Segment("01_guard_idle", "01. Guarda / Idle (spear_guard_idle)", "guard_idle", "profile_left", 90, 2.00, "static"));

        // 2. Combo 1 Thrust (0.8s -> 64t @0.25x, +8t hold)
        segs.add(new Segment("02_combo_1", "02. Combo 1: Estocada (combo_1_thrust)", "combo_1", "front_right_3_4", 72, 0.80, "static"));
        segs.add(new Segment("_gap_1a", "Transicao Guarda", "guard_idle", "profile_left", 10, 2.00, "static"));
        segs.add(new Segment("02_combo_1", "02. Combo 1: Estocada (combo_1_thrust)", "combo_1", "profile_left", 72, 0.80, "static"));
        segs.add(new Segment("_gap_1b", "Transicao Guarda", "guard_idle", "front_right_3_4", 10, 2.00, "static"));

        // 3. Combo 2 Spin Downcut (1.2s -> 96t @0.25x, +8t hold)
        segs.add(new Segment("03_combo_2", "03. Combo 2: Giro Descendente (combo_2_spin_downcut)", "combo_2", "front_right_3_4", 104, 1.20, "static"));
        segs.add(new Segment("_gap_2a", "Transicao Guarda", "guard_idle", "profile_left", 10, 2.00, "static"));
        segs.add(new Segment("03_combo_2", "03. Combo 2: Giro Descendente (combo_2_spin_downcut)", "combo_2", "profile_left", 104, 1.20, "static"));
        segs.add(new Segment("_gap_2b", "Transicao Guarda", "guard_idle", "front_right_3_4", 10, 2.00, "static"));

        // 4. Combo 3 Rising Cut (0.9s -> 72t @0.25x, +8t hold)
        segs.add(new Segment("04_combo_3", "04. Combo 3: Corte Ascendente (combo_3_rising_cut)", "combo_3", "front_right_3_4", 80, 0.90, "static"));
        segs.add(new Segment("_gap_3a", "Transicao Guarda", "guard_idle", "profile_left", 10, 2.00, "static"));
        segs.add(new Segment("04_combo_3", "04. Combo 3: Corte Ascendente (combo_3_rising_cut)", "combo_3", "profile_left", 80, 0.90, "static"));
        segs.add(new Segment("_gap_3b", "Transicao Guarda", "guard_idle", "front_right_3_4", 10, 2.00, "static"));

        // 5. Combo 4 Tornado (1.0s -> 80t @0.25x, +8t hold)
        segs.add(new Segment("05_combo_4", "05. Combo 4: Tornado / Varredura (combo_4_tornado)", "combo_4", "front_right_3_4", 88, 1.00, "static"));
        segs.add(new Segment("_gap_4a", "Transicao Guarda", "guard_idle", "profile_left", 10, 2.00, "static"));
        segs.add(new Segment("05_combo_4", "05. Combo 4: Tornado / Varredura (combo_4_tornado)", "combo_4", "profile_left", 88, 1.00, "static"));
        segs.add(new Segment("_gap_4b", "Transicao Guarda", "guard_idle", "front_right_3_4", 10, 2.00, "static"));

        // 6. Combo 5 Overhead Slam (1.4s -> 112t @0.25x, +8t hold)
        segs.add(new Segment("06_combo_5", "06. Combo 5: Golpe Vertical (combo_5_overhead_slam)", "combo_5", "front_right_3_4", 120, 1.40, "static"));
        segs.add(new Segment("_gap_5a", "Transicao Guarda", "guard_idle", "profile_left", 10, 2.00, "static"));
        segs.add(new Segment("06_combo_5", "06. Combo 5: Golpe Vertical (combo_5_overhead_slam)", "combo_5", "profile_left", 120, 1.40, "static"));
        segs.add(new Segment("_gap_5b", "Transicao Guarda", "guard_idle", "front_right_3_4", 12, 2.00, "static"));

        // 7. Continuous Combo 1..5 chain (5.3s -> 424t @0.25x, +12t settle)
        segs.add(new Segment("07_combo_chain", "07. Sequencia Continua Combo 1 -> 5", "combo_chain", "front_right_3_4", 436, 5.30, "static"));
        segs.add(new Segment("_gap_run", "Preparar Corrida", "guard_idle", "profile_left", 12, 2.00, "reset_run"));

        // 8. Run cycle: run_start (0.3s=24t) + 2x run_loop (1.2s=96t) + run_stop (0.4s=32t) in both angles
        segs.add(new Segment("08_corrida", "08. Corrida: Inicio (run_start)", "run_start", "profile_left", 24, 0.30, "run_start"));
        segs.add(new Segment("08_corrida", "08. Corrida: Ciclo (run_loop)", "run_loop", "profile_left", 96, 1.20, "run_loop"));
        segs.add(new Segment("08_corrida", "08. Corrida: Parada (run_stop)", "run_stop", "profile_left", 32, 0.40, "run_stop"));
        segs.add(new Segment("_gap_run2", "Preparar Corrida 3/4", "guard_idle", "front_right_3_4", 12, 2.00, "reset_run"));
        segs.add(new Segment("08_corrida", "08. Corrida: Inicio (run_start)", "run_start", "front_right_3_4", 24, 0.30, "run_start"));
        segs.add(new Segment("08_corrida", "08. Corrida: Ciclo (run_loop)", "run_loop", "front_right_3_4", 96, 1.20, "run_loop"));
        segs.add(new Segment("08_corrida", "08. Corrida: Parada (run_stop)", "run_stop", "front_right_3_4", 32, 0.40, "run_stop"));
        segs.add(new Segment("_gap_jump1", "Preparar Salto", "guard_idle", "profile_left", 12, 2.00, "reset_origin"));

        // 9. Jump / Fall / Land synchronized to 0.25x parabola
        segs.add(new Segment("09_salto_pouso", "09. Salto (jump_start)", "jump_start", "profile_left", 28, 0.35, "jump_arc"));
        segs.add(new Segment("09_salto_pouso", "09. Queda no Ar (fall_loop)", "fall_loop", "profile_left", 32, 0.40, "jump_arc"));
        segs.add(new Segment("09_salto_pouso", "09. Aterrissagem (land)", "land", "profile_left", 32, 0.40, "land_hold"));
        segs.add(new Segment("_gap_jump2", "Preparar Salto 3/4", "guard_idle", "front_right_3_4", 12, 2.00, "reset_origin"));
        segs.add(new Segment("09_salto_pouso", "09. Salto (jump_start)", "jump_start", "front_right_3_4", 28, 0.35, "jump_arc"));
        segs.add(new Segment("09_salto_pouso", "09. Queda no Ar (fall_loop)", "fall_loop", "front_right_3_4", 32, 0.40, "jump_arc"));
        segs.add(new Segment("09_salto_pouso", "09. Aterrissagem (land)", "land", "front_right_3_4", 32, 0.40, "land_hold"));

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
            if (t < acc + seg.lengthTicks) {
                return new LookupResult(seg, t - acc);
            }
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
    private static int qaTick = 0;
    private static int lastCapturedTick = -1;
    private static Segment lastCapturedSeg = SCHEDULE.get(0);
    private static int lastCapturedLocalTick = 0;

    private static UUID entityUuid = null;
    private static double jumpArcRealTicks = 0.0;
    private static Path framesDir;
    private static BufferedWriter telemetryWriter;
    private static final ExecutorService PNG_WRITER = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "labd-slow-png");
        t.setDaemon(true);
        return t;
    });

    private static SpearDummyEntity findDummy(ServerLevel level) {
        if (entityUuid == null) return null;
        return (level.getEntity(entityUuid) instanceof SpearDummyEntity d) ? d : null;
    }

    private static SpearDummyEntity findClientDummy(Minecraft mc) {
        if (mc.level == null || entityUuid == null) return null;
        for (var e : mc.level.entitiesForRendering()) {
            if (e instanceof SpearDummyEntity d && d.getUUID().equals(entityUuid)) return d;
        }
        return null;
    }

    private static void initOutputs(Minecraft mc) {
        Path gameDir = mc.gameDirectory.toPath();
        framesDir = gameDir.resolve("slow-qa-frames");
        try {
            Files.createDirectories(framesDir);
            telemetryWriter = Files.newBufferedWriter(gameDir.resolve("slow_qa_telemetry.jsonl"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed initializing SlowVideoQaHarness outputs", e);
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
                String worldName = "labd_slow_qa_" + System.currentTimeMillis();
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

                // Clean 1x1m checkerboard stone/deepslate grid around walkway (-10..10, -24..10) so foot displacement is unmistakable
                for (int dx = -10; dx <= 10; dx++) {
                    for (int dz = -24; dz <= 10; dz++) {
                        boolean alt = ((dx + dz) & 1) == 0;
                        var floorBlk = alt ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState();
                        overworld.setBlockAndUpdate(new BlockPos(dx, -61, dz), floorBlk);
                        for (int dy = -60; dy <= -54; dy++) {
                            overworld.setBlockAndUpdate(new BlockPos(dx, dy, dz), Blocks.AIR.defaultBlockState());
                        }
                    }
                }
                // Flush inlaid gold target reference marker on floor at (0, -61, -3) & (0, -61, -4) (no taller wall blocking camera)
                overworld.setBlockAndUpdate(new BlockPos(0, -61, -3), Blocks.GOLD_BLOCK.defaultBlockState());
                overworld.setBlockAndUpdate(new BlockPos(0, -61, -4), Blocks.CRIMSON_PLANKS.defaultBlockState());

                SpearDummyEntity dummy = LabDSpearQaMod.SPEAR_DUMMY.get().create(overworld);
                if (dummy != null) {
                    dummy.moveTo(0.5, -60.0, -0.5, 180.0f, 0.0f);
                    dummy.setYBodyRot(180.0f);
                    dummy.setYHeadRot(180.0f);
                    dummy.setClipKey("guard_idle");
                    overworld.addFreshEntity(dummy);
                    entityUuid = dummy.getUUID();
                }
            });
            return;
        }

        if (entityUuid == null || mc.screen != null || findClientDummy(mc) == null) return;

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
            SpearDummyEntity ent = findDummy(overworld);
            if (ent == null) return;

            ent.setYRot(180.0f);
            ent.setYBodyRot(180.0f);
            ent.setYHeadRot(180.0f);
            ent.setClipKey(seg.clipKey);

            switch (seg.moveMode) {
                case "reset_run" -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(Vec3.ZERO);
                    if (localT == 0) {
                        ent.moveTo(0.5, -60.0, 4.0, 180.0f, 0.0f);
                    }
                }
                case "reset_origin" -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(Vec3.ZERO);
                    jumpArcRealTicks = 0.0;
                    if (localT == 0) {
                        ent.moveTo(0.5, -60.0, -0.5, 180.0f, 0.0f);
                    }
                }
                case "run_start" -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -0.14 * ANIM_SPEED);
                }
                case "run_loop" -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -0.23 * ANIM_SPEED);
                }
                case "run_stop" -> {
                    ent.setNoGravity(false);
                    double decay = Math.max(0.0, 1.0 - (localT / (double) seg.lengthTicks));
                    ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -0.09 * ANIM_SPEED * decay);
                }
                case "jump_arc" -> {
                    ent.setNoGravity(true);
                    ent.setOnGround(false);
                    double curY = ent.getY();
                    jumpArcRealTicks += ANIM_SPEED;
                    double tR = jumpArcRealTicks;
                    // Real Minecraft jump ~0.42..0.48 initial vy, g=0.08 -> peak around t=6 real ticks (~1.25 blocks high), landing near t=15 real ticks (60 slow ticks)
                    double targetY = -60.0 + Math.max(0.0, (0.50 * tR) - (0.0333 * tR * tR));
                    double dy = targetY - curY;
                    ent.setDeltaMovement(0.0, dy, -0.055 * ANIM_SPEED);
                }
                case "land_hold" -> {
                    ent.setNoGravity(false);
                    ent.setOnGround(true);
                    ent.setDeltaMovement(Vec3.ZERO);
                    if (ent.getY() > -59.98) {
                        ent.moveTo(ent.getX(), -60.0, ent.getZ(), 180.0f, 0.0f);
                    }
                }
                default -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(Vec3.ZERO);
                }
            }
        });

        SpearDummyEntity clientEnt = findClientDummy(mc);
        if (clientEnt != null) {
            Vec3 base = clientEnt.position();
            double anchorY = ("jump_arc".equals(seg.moveMode) || "land_hold".equals(seg.moveMode)) ? -60.0 : base.y;
            double radius = ("jump_arc".equals(seg.moveMode) || "land_hold".equals(seg.moveMode)) ? 6.00 : 5.60;
            double lx = base.x;
            double ly = anchorY + 0.72;
            double lz = base.z - 0.40;
            double cy = anchorY + 1.15;
            double cx, cz;
            if ("profile_left".equals(seg.camMode)) {
                cx = lx - radius;
                cz = lz;
            } else {
                double d = radius * 0.70710678;
                cx = lx + d;
                cz = lz - d;
            }
            double dx = lx - cx;
            double dy = ly - cy;
            double dz = lz - cz;
            float yaw = (float) (Math.atan2(-dx, dz) * 180.0 / Math.PI);
            float pitch = (float) (-Math.atan2(dy, Math.hypot(dx, dz)) * 180.0 / Math.PI);
            mc.player.setPos(cx, cy, cz);
            mc.player.setPosRaw(cx, cy, cz);
            mc.player.xo = cx; mc.player.yo = cy; mc.player.zo = cz;
            mc.player.setYRot(yaw); mc.player.yRotO = yaw;
            mc.player.setYHeadRot(yaw); mc.player.yHeadRotO = yaw;
            mc.player.setXRot(pitch); mc.player.xRotO = pitch;
        }
        capturePending = true;
    }

    @SubscribeEvent
    public static void onRenderTickEnd(TickEvent.RenderTickEvent event) {
        if (!ENABLED || finished || !capturePending || event.phase != TickEvent.Phase.END) return;
        capturePending = false;

        Minecraft mc = Minecraft.getInstance();
        SpearDummyEntity clientEnt = findClientDummy(mc);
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
                .get("spear_state_controller");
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
                LOGGER.warn("Slow telemetry write error", e);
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
        LOGGER.info("LabD SlowVideoQA: Completed all {} ticks cleanly. Stopping client.", TOTAL_TICKS);
        server.execute(() -> server.halt(false));
        mc.execute(mc::stop);
    }
}
