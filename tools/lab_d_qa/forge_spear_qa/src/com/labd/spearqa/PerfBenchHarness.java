package com.labd.spearqa;

import com.mojang.blaze3d.platform.NativeImage;
import com.sun.management.OperatingSystemMXBean;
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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = LabDSpearQaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PerfBenchHarness {
    private static final Logger LOGGER = LoggerFactory.getLogger(PerfBenchHarness.class);
    private static final String SCENARIO = System.getProperty("labd.perfBench.scenario", "").trim();
    private static final int WARMUP_TICKS = Integer.getInteger("labd.perfBench.warmupTicks", 60);
    private static final int MEASURE_TICKS = Integer.getInteger("labd.perfBench.measureTicks", 200);
    private static final String QA_VER = System.getProperty("labd.spearQa.version", "v11");

    private static boolean worldLaunched = false;
    private static boolean scenarioInitialized = false;
    private static boolean worldReadyForMeasure = false;
    private static boolean measuring = false;
    private static boolean screenshotPending = false;
    private static volatile boolean screenshotDone = false;
    private static boolean finished = false;

    private static int startupTicks = 0;
    private static int tickCounter = 0;

    private static final List<UUID> dummyUuids = new ArrayList<>();
    private static final List<Double> frameDeltasMs = new ArrayList<>(4096);
    private static final List<Double> cpuSamplesPct = new ArrayList<>(256);
    private static final List<Double> heapUsedSamplesMb = new ArrayList<>(256);

    private static long lastRenderNs = -1L;
    private static long measureStartWallNs = 0L;
    private static long measureEndWallNs = 0L;
    private static long measureStartCpuNs = 0L;
    private static long measureEndCpuNs = 0L;
    private static long measureStartGcCount = 0L;
    private static long measureStartGcTimeMs = 0L;
    private static long measureEndGcCount = 0L;
    private static long measureEndGcTimeMs = 0L;
    private static double maxHeapCommittedMb = 0.0;
    private static double maxNonHeapMb = 0.0;

    private static BufferedWriter tickCsv;

    private static long totalGcCount() {
        long sum = 0L;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            long c = gc.getCollectionCount();
            if (c >= 0) sum += c;
        }
        return sum;
    }

    private static long totalGcTimeMs() {
        long sum = 0L;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            long t = gc.getCollectionTime();
            if (t >= 0) sum += t;
        }
        return sum;
    }

    private static void initOutputs(Minecraft mc) {
        Path gameDir = mc.gameDirectory.toPath();
        try {
            tickCsv = Files.newBufferedWriter(gameDir.resolve("perf_bench_ticks.csv"), StandardCharsets.UTF_8);
            tickCsv.write("tick,phase,cpu_pct,heap_used_mb,heap_committed_mb,non_heap_mb,frames_so_far\n");
        } catch (IOException e) {
            throw new RuntimeException("Failed initializing perf_bench_ticks.csv", e);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (SCENARIO.isEmpty() || finished || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();

        if (!worldLaunched && mc.level == null) {
            startupTicks++;
            if (mc.getOverlay() == null && mc.screen != null && mc.screen.getClass().getSimpleName().contains("Accessibility")) {
                mc.setScreen(new TitleScreen());
                return;
            }
            if (mc.getOverlay() == null && mc.screen instanceof TitleScreen && startupTicks >= 10) {
                worldLaunched = true;
                String worldName = "labd_perf_" + System.currentTimeMillis();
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
            mc.options.simulationDistance().set(6);

            boolean thirdPersonPlayer = SCENARIO.startsWith("S6_skinlayers");
            if (thirdPersonPlayer) {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                mc.player.setInvisible(false);
                mc.player.getAbilities().mayfly = false;
                mc.player.getAbilities().flying = false;
                mc.player.noPhysics = false;
            } else {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.player.setInvisible(true);
                mc.player.getAbilities().mayfly = true;
                mc.player.getAbilities().flying = true;
                mc.player.noPhysics = true;
            }

            server.execute(() -> {
                overworld.setDayTime(6000L);
                overworld.setWeatherParameters(6000, 0, false, false);
                overworld.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                overworld.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(false, server);

                for (int dx = -10; dx <= 10; dx++) {
                    for (int dz = -12; dz <= 8; dz++) {
                        overworld.setBlockAndUpdate(new BlockPos(dx, -61, dz), Blocks.SMOOTH_STONE.defaultBlockState());
                        for (int dy = -60; dy <= -55; dy++) {
                            overworld.setBlockAndUpdate(new BlockPos(dx, dy, dz), Blocks.AIR.defaultBlockState());
                        }
                    }
                }

                if ("S1_no_animation".equals(SCENARIO) || SCENARIO.startsWith("S6_skinlayers")) {
                    // 0 SpearDummyEntity spawned
                } else if ("S5_multi_16".equals(SCENARIO)) {
                    String[] clips = {"guard_idle", "run_loop", "combo_chain", "guard_idle"};
                    int idx = 0;
                    for (int gx = -2; gx <= 1; gx++) {
                        for (int gz = -2; gz <= 1; gz++) {
                            SpearDummyEntity d = LabDSpearQaMod.SPEAR_DUMMY.get().create(overworld);
                            if (d != null) {
                                d.moveTo(0.5 + gx * 1.4, -60.0, -1.0 + gz * 1.4, 180.0f, 0.0f);
                                d.setYBodyRot(180.0f);
                                d.setYHeadRot(180.0f);
                                d.setClipKey(clips[idx % clips.length]);
                                overworld.addFreshEntity(d);
                                dummyUuids.add(d.getUUID());
                                idx++;
                            }
                        }
                    }
                } else {
                    String clipKey = switch (SCENARIO) {
                        case "S2_guard_idle" -> "guard_idle";
                        case "S3_run_loop" -> "run_loop";
                        case "S4_combo_chain" -> "combo_chain";
                        default -> "guard_idle";
                    };
                    SpearDummyEntity d = LabDSpearQaMod.SPEAR_DUMMY.get().create(overworld);
                    if (d != null) {
                        d.moveTo(0.5, -60.0, -0.5, 180.0f, 0.0f);
                        d.setYBodyRot(180.0f);
                        d.setYHeadRot(180.0f);
                        d.setClipKey(clipKey);
                        overworld.addFreshEntity(d);
                        dummyUuids.add(d.getUUID());
                    }
                }
                worldReadyForMeasure = true;
            });
            return;
        }

        if (!worldReadyForMeasure || mc.screen != null) return;

        // Keep fixed deterministic observer camera (zero teleport jitter inside window)
        if (SCENARIO.startsWith("S6_skinlayers")) {
            mc.player.setPos(0.5, -60.0, 0.5);
            mc.player.xo = 0.5; mc.player.yo = -60.0; mc.player.zo = 0.5;
            mc.player.setYRot(180.0f); mc.player.yRotO = 180.0f;
            mc.player.yHeadRot = 180.0f; mc.player.yHeadRotO = 180.0f;
            mc.player.setXRot(8.0f); mc.player.xRotO = 8.0f;
        } else {
            double cx = "S5_multi_16".equals(SCENARIO) ? 5.2 : 3.45;
            double cy = "S5_multi_16".equals(SCENARIO) ? -57.2 : -58.55;
            double cz = "S5_multi_16".equals(SCENARIO) ? -5.8 : -3.85;
            double lx = 0.5, ly = "S5_multi_16".equals(SCENARIO) ? -59.0 : -59.25, lz = "S5_multi_16".equals(SCENARIO) ? -1.5 : -0.65;
            double dx = lx - cx, dy = ly - cy, dz = lz - cz;
            float yaw = (float) (Math.atan2(-dx, dz) * 180.0 / Math.PI);
            float pitch = (float) (-Math.atan2(dy, Math.hypot(dx, dz)) * 180.0 / Math.PI);
            mc.player.setPos(cx, cy, cz);
            mc.player.setPosRaw(cx, cy, cz);
            mc.player.xo = cx; mc.player.yo = cy; mc.player.zo = cz;
            mc.player.setYRot(yaw); mc.player.yRotO = yaw;
            mc.player.yHeadRot = yaw; mc.player.yHeadRotO = yaw;
            mc.player.setXRot(pitch); mc.player.xRotO = pitch;
        }

        // Wait until all spawned dummy entities exist on client renderer before starting warmup
        if (!dummyUuids.isEmpty()) {
            int seen = 0;
            for (var e : mc.level.entitiesForRendering()) {
                if (e instanceof SpearDummyEntity) seen++;
            }
            if (seen < dummyUuids.size()) return;
        }

        int tNow = tickCounter++;
        OperatingSystemMXBean os = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
        MemoryMXBean mem = ManagementFactory.getMemoryMXBean();

        if (tNow == WARMUP_TICKS) {
            measuring = true;
            lastRenderNs = -1L;
            measureStartWallNs = System.nanoTime();
            measureStartCpuNs = os.getProcessCpuTime();
            measureStartGcCount = totalGcCount();
            measureStartGcTimeMs = totalGcTimeMs();
        } else if (tNow == WARMUP_TICKS + MEASURE_TICKS) {
            measuring = false;
            measureEndWallNs = System.nanoTime();
            measureEndCpuNs = os.getProcessCpuTime();
            measureEndGcCount = totalGcCount();
            measureEndGcTimeMs = totalGcTimeMs();
            screenshotPending = true;
            return;
        } else if (tNow > WARMUP_TICKS + MEASURE_TICKS && (screenshotDone || tNow > WARMUP_TICKS + MEASURE_TICKS + 120)) {
            writeResultsAndStop(mc, server);
            return;
        } else if (tNow > WARMUP_TICKS + MEASURE_TICKS) {
            return;
        }

        double cpuPct = Math.max(0.0, os.getProcessCpuLoad() * 100.0);
        double heapUsedMb = mem.getHeapMemoryUsage().getUsed() / (1024.0 * 1024.0);
        double heapCommMb = mem.getHeapMemoryUsage().getCommitted() / (1024.0 * 1024.0);
        double nonHeapMb = mem.getNonHeapMemoryUsage().getUsed() / (1024.0 * 1024.0);

        if (measuring) {
            cpuSamplesPct.add(cpuPct);
            heapUsedSamplesMb.add(heapUsedMb);
            maxHeapCommittedMb = Math.max(maxHeapCommittedMb, heapCommMb);
            maxNonHeapMb = Math.max(maxNonHeapMb, nonHeapMb);
        }

        if (tickCsv != null) {
            try {
                tickCsv.write(String.format(
                        Locale.ROOT,
                        "%d,%s,%.2f,%.2f,%.2f,%.2f,%d\n",
                        tNow, measuring ? "measure" : "warmup", cpuPct, heapUsedMb, heapCommMb, nonHeapMb, frameDeltasMs.size()
                ));
            } catch (IOException e) {
                LOGGER.warn("Tick CSV write error", e);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderTickEnd(TickEvent.RenderTickEvent event) {
        if (SCENARIO.isEmpty() || finished || event.phase != TickEvent.Phase.END) return;
        if (measuring) {
            long now = System.nanoTime();
            if (lastRenderNs >= 0L) {
                frameDeltasMs.add((now - lastRenderNs) / 1_000_000.0);
            }
            lastRenderNs = now;
        } else if (screenshotPending) {
            screenshotPending = false;
            Minecraft mc = Minecraft.getInstance();
            Path outPng = mc.gameDirectory.toPath().resolve("perf_verify_" + SCENARIO + ".png");
            try (NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                img.writeToFile(outPng);
            } catch (IOException e) {
                LOGGER.warn("Verification screenshot write failed", e);
            } finally {
                screenshotDone = true;
            }
        }
    }

    private static double percentile(double[] sorted, double p) {
        if (sorted.length == 0) return 0.0;
        double idx = (p / 100.0) * (sorted.length - 1);
        int lo = (int) Math.floor(idx);
        int hi = (int) Math.ceil(idx);
        if (lo == hi) return sorted[lo];
        double f = idx - lo;
        return sorted[lo] * (1.0 - f) + sorted[hi] * f;
    }

    private static void writeResultsAndStop(Minecraft mc, MinecraftServer server) {
        finished = true;
        try {
            if (tickCsv != null) {
                tickCsv.flush();
                tickCsv.close();
            }
            double[] arr = new double[frameDeltasMs.size()];
            double sum = 0.0;
            for (int i = 0; i < frameDeltasMs.size(); i++) {
                arr[i] = frameDeltasMs.get(i);
                sum += arr[i];
            }
            Arrays.sort(arr);
            double meanMs = arr.length > 0 ? sum / arr.length : 0.0;
            double var = 0.0;
            for (double v : arr) var += (v - meanMs) * (v - meanMs);
            double stddevMs = arr.length > 0 ? Math.sqrt(var / arr.length) : 0.0;

            double wallS = (measureEndWallNs - measureStartWallNs) / 1_000_000_000.0;
            double cpuTimeMs = (measureEndCpuNs - measureStartCpuNs) / 1_000_000.0;
            double cpuMean = cpuSamplesPct.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            double cpuMax = cpuSamplesPct.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
            double heapMean = heapUsedSamplesMb.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            double heapMax = heapUsedSamplesMb.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);

            String json = String.format(
                    Locale.ROOT,
                    "{\n" +
                    "  \"scenario\": \"%s\",\n" +
                    "  \"qa_version\": \"%s\",\n" +
                    "  \"skinlayers3d_loaded\": %b,\n" +
                    "  \"warmup_ticks\": %d,\n" +
                    "  \"measure_ticks\": %d,\n" +
                    "  \"gecko_entity_count\": %d,\n" +
                    "  \"wall_duration_s\": %.4f,\n" +
                    "  \"render_frame_intervals\": %d,\n" +
                    "  \"render_frames_total\": %d,\n" +
                    "  \"jvm_rendertick_frame_time_ms\": {\n" +
                    "    \"mean\": %.3f,\n" +
                    "    \"p50\": %.3f,\n" +
                    "    \"p95\": %.3f,\n" +
                    "    \"p99\": %.3f,\n" +
                    "    \"min\": %.3f,\n" +
                    "    \"max\": %.3f,\n" +
                    "    \"stddev\": %.3f\n" +
                    "  },\n" +
                    "  \"process_cpu_pct_mean\": %.2f,\n" +
                    "  \"process_cpu_pct_max\": %.2f,\n" +
                    "  \"process_cpu_time_ms_delta\": %.2f,\n" +
                    "  \"heap_used_mb_mean\": %.2f,\n" +
                    "  \"heap_used_mb_max\": %.2f,\n" +
                    "  \"heap_committed_mb_max\": %.2f,\n" +
                    "  \"non_heap_mb_max\": %.2f,\n" +
                    "  \"gc_count_delta\": %d,\n" +
                    "  \"gc_time_ms_delta\": %d\n" +
                    "}\n",
                    SCENARIO, QA_VER, ModList.get().isLoaded("skinlayers3d"),
                    WARMUP_TICKS, MEASURE_TICKS, dummyUuids.size(), wallS,
                    arr.length, arr.length + 1,
                    meanMs, percentile(arr, 50.0), percentile(arr, 95.0), percentile(arr, 99.0),
                    arr.length > 0 ? arr[0] : 0.0, arr.length > 0 ? arr[arr.length - 1] : 0.0, stddevMs,
                    cpuMean, cpuMax, cpuTimeMs, heapMean, heapMax, maxHeapCommittedMb, maxNonHeapMb,
                    measureEndGcCount - measureStartGcCount, measureEndGcTimeMs - measureStartGcTimeMs
            );
            Files.writeString(mc.gameDirectory.toPath().resolve("perf_bench_result.json"), json, StandardCharsets.UTF_8);
            LOGGER.info("LabD PerfBench COMPLETE scenario={} frames={} p50={}ms p95={}ms cpu={}pct",
                    SCENARIO, arr.length + 1, String.format(Locale.ROOT, "%.2f", percentile(arr, 50.0)),
                    String.format(Locale.ROOT, "%.2f", percentile(arr, 95.0)), String.format(Locale.ROOT, "%.1f", cpuMean));
        } catch (IOException e) {
            LOGGER.error("Failed writing perf_bench_result.json", e);
        }
        server.execute(() -> server.halt(false));
        mc.execute(mc::stop);
    }
}
