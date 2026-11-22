package com.labd.spearqa;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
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
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.joml.Matrix4f;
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
 * Gate C.5 Isolated Forge 1.20.1 + GeckoLib 4.8.4 QA Harness (ag_d_gate_c5_humanoid_v6):
 * 1. Tactical Shinigami Crouch: enter -> crouch_idle (Front / 3-4 / Profile) -> FK-synced crouch_walk (0.0309 blk/t) -> exit.
 * 2. Athletic Sprint-to-Crouch Slide: run -> slide_start -> slide_loop (smooth friction decel) -> slide_exit_crouch AND slide_exit_run!
 * 3. Shunpo 4 Directions (Forward, Backward, Left, Right) synced to ShunpoVisuals' exact 8-tick timeline
 *    (0-1.5t origin launch coil, 1.5-4.5t vanish + 10 B&W vertical anime warp streaks, 4.5-8.0t+ directional arrival brake & settle)!
 * Gated strictly by -Dlabd.humanoidQa.gateC5=true.
 */
@Mod.EventBusSubscriber(modid = LabDSpearQaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HumanoidGateC5QaHarness {
    private static final Logger LOGGER = LoggerFactory.getLogger(HumanoidGateC5QaHarness.class);
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("labd.humanoidQa.gateC5", "false"));
    private static final double ANIM_SPEED = Double.parseDouble(System.getProperty("labd.humanoidQa.animSpeed", "0.25"));
    private static final int WARMUP_TICKS = 35;

    private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/misc/white.png");
    // Exact 10 lean B&W vertical anime warp streaks from ShunpoVisuals.java
    private static final float[][] STREAKS = {
            {-0.38F, -0.10F, 0.15F, 1.85F, 0.032F, 1.0F},
            {-0.28F,  0.14F, 0.05F, 1.38F, 0.042F, 0.0F},
            {-0.18F, -0.18F, 0.68F, 1.92F, 0.026F, 1.0F},
            {-0.09F,  0.22F, 0.12F, 1.64F, 0.038F, 0.0F},
            {-0.01F, -0.22F, 0.38F, 1.94F, 0.030F, 1.0F},
            { 0.06F,  0.16F, 0.02F, 1.28F, 0.044F, 0.0F},
            { 0.14F, -0.14F, 0.78F, 1.90F, 0.028F, 1.0F},
            { 0.22F,  0.22F, 0.20F, 1.72F, 0.036F, 0.0F},
            { 0.31F, -0.10F, 0.10F, 1.55F, 0.030F, 1.0F},
            { 0.37F,  0.08F, 0.52F, 1.88F, 0.034F, 0.0F}
    };

    private record Segment(
            String chapterId,
            String title,
            String mode,       // "static", "move_z", "slide_seq", "shunpo_fwd", "shunpo_back", "shunpo_left", "shunpo_right"
            String clipKey,
            String camMode,
            int lengthTicks,
            double clipDurationSec,
            double speedBlkPerTick,
            boolean resetPos
    ) {}

    private static final List<Segment> SCHEDULE = buildSchedule();
    private static final int TOTAL_TICKS = computeTotalTicks();

    private static List<Segment> buildSchedule() {
        List<Segment> segs = new ArrayList<>();

        // 1. Tactical Shinigami Crouch (Enter -> Idle Front/3-4/Profile -> FK-synced Crouch Walk -> Exit)
        segs.add(new Segment("01_agachar_tatico_v6", "01a. Agachar: Entrada (Idle -> Crouch)", "static", "crouch_enter", "front_right_3_4", 24, 0.22, 0.0, true));
        segs.add(new Segment("01_agachar_tatico_v6", "01b. Agachar Parado (Frente)", "static", "crouch_idle", "front", 32, 2.00, 0.0, false));
        segs.add(new Segment("01_agachar_tatico_v6", "01b. Agachar Parado (3/4)", "static", "crouch_idle", "front_right_3_4", 32, 2.00, 0.0, false));
        segs.add(new Segment("01_agachar_tatico_v6", "01b. Agachar Parado (Perfil)", "static", "crouch_idle", "profile_right", 32, 2.00, 0.0, false));
        segs.add(new Segment("01_agachar_tatico_v6", "01c. Caminhada Agachada (3/4 | FK 0.0309)", "move_z", "crouch_walk", "front_right_3_4", 76, 0.95, 0.0309, true));
        segs.add(new Segment("01_agachar_tatico_v6", "01c. Caminhada Agachada (Perfil)", "move_z", "crouch_walk", "profile_right", 76, 0.95, 0.0309, true));
        segs.add(new Segment("01_agachar_tatico_v6", "01d. Levantar (Crouch -> Idle)", "static", "crouch_exit", "front_right_3_4", 24, 0.22, 0.0, true));

        // 2. Athletic Sprint-to-Crouch Slide (Run -> Slide Start -> Slide Loop -> Exit Crouch & Exit Run!)
        segs.add(new Segment("_gap_sl1", "gap", "static", "run_loop", "profile_right", 8, 0.60, 0.0, true));
        segs.add(new Segment("02_deslizar_corrida_v6", "02a. Deslize Completo (Perfil: Correr -> Slide -> Agachar)", "slide_crouch", "run_loop", "profile_right", 136, 1.70, 0.1559, true));
        segs.add(new Segment("_gap_sl2", "gap", "static", "run_loop", "front_right_3_4", 8, 0.60, 0.0, true));
        segs.add(new Segment("02_deslizar_corrida_v6", "02b. Deslize Completo (3/4: Correr -> Slide -> Agachar)", "slide_crouch", "run_loop", "front_right_3_4", 136, 1.70, 0.1559, true));
        segs.add(new Segment("_gap_sl3", "gap", "static", "run_loop", "profile_right", 8, 0.60, 0.0, true));
        segs.add(new Segment("02_deslizar_corrida_v6", "02c. Deslize com Saida para Corrida (Perfil)", "slide_run", "run_loop", "profile_right", 128, 1.60, 0.1559, true));

        // 3. Shunpo 4 Directions synced to ShunpoVisuals 8-tick timeline + real 10 B&W vertical warp streaks!
        segs.add(new Segment("_gap_sh1", "gap", "static", "idle", "shunpo_wide_z", 8, 2.40, 0.0, true));
        segs.add(new Segment("03_shunpo_4_direcoes_v6", "03a. Shunpo Frente (Impulso -> Vanish P&B -> Freio)", "shunpo_fwd", "shunpo_launch", "shunpo_wide_z", 64, 0.80, 0.0, true));
        segs.add(new Segment("_gap_sh2", "gap", "static", "idle", "shunpo_wide_z_back", 8, 2.40, 0.0, true));
        segs.add(new Segment("03_shunpo_4_direcoes_v6", "03b. Shunpo Tras (Recuo Defensivo + Tiras P&B)", "shunpo_back", "shunpo_launch", "shunpo_wide_z_back", 64, 0.80, 0.0, true));
        segs.add(new Segment("_gap_sh3", "gap", "static", "idle", "shunpo_wide_x", 8, 2.40, 0.0, true));
        segs.add(new Segment("03_shunpo_4_direcoes_v6", "03c. Shunpo Esquerda (Esquiva Lateral + Tiras P&B)", "shunpo_left", "shunpo_launch", "shunpo_wide_x", 64, 0.80, 0.0, true));
        segs.add(new Segment("_gap_sh4", "gap", "static", "idle", "shunpo_wide_x_right", 8, 2.40, 0.0, true));
        segs.add(new Segment("03_shunpo_4_direcoes_v6", "03d. Shunpo Direita (Esquiva Lateral + Tiras P&B)", "shunpo_right", "shunpo_launch", "shunpo_wide_x_right", 64, 0.80, 0.0, true));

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

    // Active Shunpo visual streak state for RenderLevelStageEvent
    private static volatile boolean shunpoFxActive = false;
    private static volatile Vec3 shunpoStartPos = Vec3.ZERO;
    private static volatile Vec3 shunpoEndPos = Vec3.ZERO;
    private static volatile float shunpoAgeRealTicks = 0.0F;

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
    private static String lastCapturedSubClip = "idle";
    private static boolean lastCapturedVanished = false;

    private static double actorX = 0.5;
    private static double actorZ = 2.0;

    private static UUID entityUuid = null;
    private static Path framesDir;
    private static BufferedWriter telemetryWriter;
    private static final ExecutorService PNG_WRITER = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "labd-gatec5-png");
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
        Path gameDir = mc.gameDirectory.toPath();
        framesDir = gameDir.resolve("gatec5-qa-frames");
        try {
            Files.createDirectories(framesDir);
            telemetryWriter = Files.newBufferedWriter(gameDir.resolve("gatec5_qa_telemetry.jsonl"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed initializing Gate C.5 QA outputs", e);
        }
    }

    private static float departureIntensityAt(float age) {
        if (age < 0.5F || age >= 5.5F) return 0.0F;
        if (age < 1.5F) return age - 0.5F;
        return Mth.clamp(1.0F - (age - 1.5F) / 4.0F, 0.0F, 1.0F);
    }

    private static float arrivalIntensityAt(float age) {
        if (age < 3.8F || age >= 6.8F) return 0.0F;
        if (age < 4.5F) return (age - 3.8F) / 0.7F;
        return Mth.clamp(1.0F - (age - 4.5F) / 2.3F, 0.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (!ENABLED || !shunpoFxActive || event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        float a = shunpoAgeRealTicks;
        float depAlpha = departureIntensityAt(a);
        float arrAlpha = arrivalIntensityAt(a);
        if (depAlpha <= 0.02F && arrAlpha <= 0.02F) return;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        if (depAlpha > 0.02F) {
            renderWarpStreaks(poseStack, consumer, camPos, shunpoStartPos, depAlpha, a);
        }
        if (arrAlpha > 0.02F) {
            renderWarpStreaks(poseStack, consumer, camPos, shunpoEndPos, arrAlpha, a + 1.7F);
        }
        buffers.endBatch(RenderType.entityTranslucentEmissive(WHITE));
    }

    private static void renderWarpStreaks(PoseStack poseStack, VertexConsumer consumer, Vec3 camPos,
                                          Vec3 center, float intensity, float animTick) {
        double dx = camPos.x - center.x;
        double dz = camPos.z - center.z;
        double len = Math.sqrt(dx * dx + dz * dz);
        double rx = len > 1.0E-4D ? -dz / len : 1.0D;
        double rz = len > 1.0E-4D ? dx / len : 0.0D;

        poseStack.pushPose();
        poseStack.translate(center.x - camPos.x, center.y - camPos.y, center.z - camPos.z);
        Matrix4f mat = poseStack.last().pose();

        for (int i = 0; i < STREAKS.length; i++) {
            float[] s = STREAKS[i];
            float jitter = ((int) (animTick * 2.0F + i * 3) % 3 - 1) * 0.07F;
            float y0 = Math.max(0.0F, s[2] + jitter);
            float y1 = Math.min(2.05F, s[3] + jitter);
            float halfW = s[4] * (0.65F + 0.35F * intensity);
            float cx = s[0];
            float cz = s[1];
            int rgb = s[5] > 0.5F ? 16 : 248;
            int a = (int) ((s[5] > 0.5F ? 220 : 235) * intensity);

            float x0 = (float) (cx - rx * halfW);
            float z0 = (float) (cz - rz * halfW);
            float x1 = (float) (cx + rx * halfW);
            float z1 = (float) (cz + rz * halfW);
            consumer.vertex(mat, x0, y0, z0).color(rgb, rgb, rgb, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
            consumer.vertex(mat, x1, y0, z1).color(rgb, rgb, rgb, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
            consumer.vertex(mat, x1, y1, z1).color(rgb, rgb, rgb, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
            consumer.vertex(mat, x0, y1, z0).color(rgb, rgb, rgb, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
        }
        poseStack.popPose();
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
                String worldName = "labd_gatec5_qa_" + System.currentTimeMillis();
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
            mc.options.fov().set(52);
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

                for (int dx = -12; dx <= 12; dx++) {
                    for (int dz = -18; dz <= 10; dz++) {
                        boolean alt = ((dx + dz) & 1) == 0;
                        var blk = alt ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState();
                        overworld.setBlockAndUpdate(new BlockPos(dx, -61, dz), blk);
                        for (int dy = -60; dy <= -54; dy++) {
                            overworld.setBlockAndUpdate(new BlockPos(dx, dy, dz), Blocks.AIR.defaultBlockState());
                        }
                    }
                }

                HumanoidDummyEntity dummy = LabDSpearQaMod.HUMANOID_DUMMY.get().create(overworld);
                if (dummy != null) {
                    dummy.moveTo(0.5, -60.0, 2.0, 180.0f, 0.0f);
                    dummy.setYBodyRot(180.0f);
                    dummy.setYHeadRot(180.0f);
                    dummy.setClipKey("idle");
                    overworld.addFreshEntity(dummy);
                    entityUuid = dummy.getUUID();
                }
            });
            return;
        }

        HumanoidDummyEntity clientEnt = findClientDummy(mc);
        if (entityUuid == null || mc.screen != null || clientEnt == null) return;

        if (warmupCounter < WARMUP_TICKS) {
            warmupCounter++;
            positionCamera(mc, new Vec3(0.5, -60.0, 2.0), "front_right_3_4");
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
        if (localT == 0 && seg.resetPos) {
            actorX = 0.5;
            actorZ = 2.0;
        }

        String activeClip = seg.clipKey;
        boolean vanished = false;
        Vec3 camTarget = new Vec3(actorX, -60.0, actorZ);
        shunpoFxActive = false;

        if ("move_z".equals(seg.mode)) {
            actorZ -= seg.speedBlkPerTick * ANIM_SPEED;
            camTarget = new Vec3(actorX, -60.0, actorZ);
        } else if ("slide_crouch".equals(seg.mode) || "slide_run".equals(seg.mode)) {
            boolean exitToRun = "slide_run".equals(seg.mode);
            // 0..24: run_loop | 24..40: slide_start | 40..84: slide_loop (smooth friction decel!) | 84..108: exit | 108..end: target state
            if (localT < 24) {
                activeClip = "run_loop";
                actorZ -= 0.1559 * ANIM_SPEED;
            } else if (localT < 40) {
                activeClip = "slide_start";
                actorZ -= 0.195 * ANIM_SPEED;
            } else if (localT < 84) {
                activeClip = "slide_loop";
                double u = (localT - 40) / 44.0;
                double spd = 0.195 * (1.0 - 0.72 * u); // crisp friction deceleration!
                actorZ -= spd * ANIM_SPEED;
            } else if (localT < 108) {
                activeClip = exitToRun ? "slide_exit_run" : "slide_exit_crouch";
                double u = (localT - 84) / 24.0;
                double spd = exitToRun ? (0.06 + 0.10 * u) : (0.05 * (1.0 - u));
                actorZ -= spd * ANIM_SPEED;
            } else {
                activeClip = exitToRun ? "run_loop" : "crouch_idle";
                if (exitToRun) actorZ -= 0.1559 * ANIM_SPEED;
            }
            camTarget = new Vec3(actorX, -60.0, actorZ);
        } else if (seg.mode.startsWith("shunpo_")) {
            // Exact ShunpoVisuals 8-tick real timeline scaled to 0.25x (4 slow ticks = 1 real tick!)
            // 0..1.5t real (0..6 slow): launch coil at start
            // 1.5..4.5t real (6..18 slow): VANISHED + B&W vertical warp streaks at start (0.5..5.5t) & end (3.8..6.8t)
            // 4.5..11.5t real (18..46 slow): materializes at end -> directional arrival brake -> elastic return to idle!
            double dx = 0.0, dz = 0.0;
            String arriveClip = "shunpo_arrive_fwd";
            switch (seg.mode) {
                case "shunpo_fwd" -> { dz = -4.0; arriveClip = "shunpo_arrive_fwd"; }
                case "shunpo_back" -> { dz = 4.0; arriveClip = "shunpo_arrive_back"; }
                case "shunpo_left" -> { dx = -4.0; arriveClip = "shunpo_arrive_left"; }
                case "shunpo_right" -> { dx = 4.0; arriveClip = "shunpo_arrive_right"; }
            }
            Vec3 sPos = new Vec3(0.5, -60.0, 2.0);
            Vec3 ePos = new Vec3(0.5 + dx, -60.0, 2.0 + dz);
            float ageReal = (float) (localT * ANIM_SPEED);
            shunpoStartPos = sPos;
            shunpoEndPos = ePos;
            shunpoAgeRealTicks = ageReal;
            shunpoFxActive = (ageReal >= 0.4F && ageReal <= 7.2F);

            if (ageReal < 1.5F) {
                activeClip = "shunpo_launch";
                actorX = sPos.x; actorZ = sPos.z;
                vanished = false;
            } else if (ageReal < 4.5F) {
                activeClip = "shunpo_launch";
                actorX = ePos.x; actorZ = ePos.z;
                vanished = true;
            } else {
                activeClip = arriveClip;
                actorX = ePos.x; actorZ = ePos.z;
                vanished = false;
            }
            // Frame midpoint between start and end so BOTH origin streaks AND arrival pose stay clearly visible!
            camTarget = sPos.lerp(ePos, 0.55);
        }

        lastCapturedTick = tNow;
        lastCapturedSeg = seg;
        lastCapturedLocalTick = localT;
        lastCapturedSubClip = activeClip;
        lastCapturedVanished = vanished;

        final double fx = actorX;
        final double fz = actorZ;
        final String fClip = activeClip;
        final boolean fVan = vanished;
        server.execute(() -> {
            HumanoidDummyEntity ent = findDummy(overworld);
            if (ent == null) return;
            ent.setPos(fx, -60.0, fz);
            ent.setYRot(180.0f);
            ent.setYBodyRot(180.0f);
            ent.setYHeadRot(180.0f);
            ent.setDeltaMovement(Vec3.ZERO);
            ent.setInvisible(fVan);
            ent.setClipKey(fClip);
        });
        // Also mirror invisibility cleanly on client entity so vanish frame is instantaneous!
        clientEnt.setInvisible(fVan);

        positionCamera(mc, camTarget, seg.camMode);
        capturePending = true;
    }

    private static void positionCamera(Minecraft mc, Vec3 base, String camMode) {
        double radius = 3.95;
        double lx = base.x;
        double ly = base.y + 0.92;
        double lz = base.z;
        double eyeY = base.y + 1.32;
        double cx, cz;
        switch (camMode) {
            case "front" -> { cx = lx; cz = lz - radius; }
            case "back" -> { cx = lx; cz = lz + radius; }
            case "profile_right" -> { cx = lx + radius; cz = lz; }
            case "shunpo_wide_z" -> {
                // Wide side-3/4 framing both origin (z=2) and forward end (z=-2) with all 10 B&W streaks visible!
                cx = lx + 5.1;
                cz = lz - 1.2;
                eyeY = base.y + 1.75;
            }
            case "shunpo_wide_z_back" -> {
                cx = lx + 5.1;
                cz = lz + 1.2;
                eyeY = base.y + 1.75;
            }
            case "shunpo_wide_x" -> {
                // Wide front-3/4 framing both origin (x=0.5) and left end (x=-3.5)!
                cx = lx + 0.8;
                cz = lz - 5.2;
                eyeY = base.y + 1.75;
            }
            case "shunpo_wide_x_right" -> {
                cx = lx - 0.8;
                cz = lz - 5.2;
                eyeY = base.y + 1.75;
            }
            default -> {
                double d = radius * 0.70710678;
                cx = lx + d;
                cz = lz - d;
            }
        }
        double playerFeetY = eyeY - 1.62;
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
        AnimationController<?> ctrl = clientEnt.getAnimatableInstanceCache()
                .getManagerForId(clientEnt.getId())
                .getAnimationControllers()
                .get("humanoid_state_controller");
        if (ctrl != null && ctrl.getCurrentAnimation() != null && ctrl.getCurrentAnimation().animation() != null) {
            activeAnim = ctrl.getCurrentAnimation().animation().name();
        }

        if (telemetryWriter != null) {
            try {
                telemetryWriter.write(String.format(
                        Locale.ROOT,
                        "{\"tick\":%d,\"chapter_id\":\"%s\",\"title\":\"%s\",\"mode\":\"%s\",\"clip_key\":\"%s\",\"gecko_anim\":\"%s\",\"vanished\":%s,\"cam\":\"%s\",\"local_tick\":%d,\"seg_ticks\":%d,\"clip_dur_s\":%.2f,\"speed\":%.2f,\"x\":%.3f,\"z\":%.3f,\"file\":\"%s\"}\n",
                        lastCapturedTick, lastCapturedSeg.chapterId, lastCapturedSeg.title, lastCapturedSeg.mode,
                        lastCapturedSubClip, activeAnim, lastCapturedVanished, lastCapturedSeg.camMode,
                        lastCapturedLocalTick, lastCapturedSeg.lengthTicks, lastCapturedSeg.clipDurationSec,
                        ANIM_SPEED, actorX, actorZ, fname
                ));
            } catch (IOException e) {
                LOGGER.warn("Gate C.5 telemetry write error", e);
            }
        }
    }

    private static void finishAndStop(Minecraft mc, MinecraftServer server) {
        finished = true;
        capturePending = false;
        shunpoFxActive = false;
        PNG_WRITER.shutdown();
        try {
            boolean done = PNG_WRITER.awaitTermination(120, TimeUnit.SECONDS);
            LOGGER.info("LabD GateC5 HumanoidQA: PNG_WRITER flushed cleanly={}", done);
        } catch (InterruptedException ignored) {
        }
        if (telemetryWriter != null) {
            try {
                telemetryWriter.flush();
                telemetryWriter.close();
            } catch (IOException ignored) {
            }
        }
        LOGGER.info("LabD GateC5 HumanoidQA: Completed all {} ticks cleanly. Stopping client.", TOTAL_TICKS);
        server.execute(() -> server.halt(false));
        mc.execute(mc::stop);
    }
}
