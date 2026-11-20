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
 * Gate C Isolated Forge 1.20.1 + GeckoLib 4.8.4 QA Harness:
 * - Polishes verified: clean back-of-neck collar (Costas) + FK stride-matched walk/run pace.
 * - Jump / Fall / Land with synchronized 0.25x parabola & grounded anticipation crouch.
 * - Real WATER tank with transparent glass observation wall for water_tread & swim_loop.
 * - Real STONE_BRICKS wall collision visual audit (idle, walk, run, jump, wall_push against solid wall).
 * Gated strictly by -Dlabd.humanoidQa.gateC=true.
 */
@Mod.EventBusSubscriber(modid = LabDSpearQaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HumanoidGateCQaHarness {
    private static final Logger LOGGER = LoggerFactory.getLogger(HumanoidGateCQaHarness.class);
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("labd.humanoidQa.gateC", "false"));
    private static final double ANIM_SPEED = Double.parseDouble(System.getProperty("labd.humanoidQa.animSpeed", "0.25"));
    private static final int WARMUP_TICKS = 35;

    // FK stride-matched horizontal velocities from d22_gate_c_humanoid_v2.py
    private static final double WALK_BPT = 0.0744;
    private static final double RUN_BPT = 0.1559;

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

        // 1. Polishes check: Back collar (Costas) + Front + FK stride-matched Walk & Run
        segs.add(new Segment("01_polimentos_v2", "01a. Polimento Gola Traseira (Costas)", "calib_neutral", "back", 24, 1.00, "static_origin"));
        segs.add(new Segment("01_polimentos_v2", "01b. Polimento Modelo Frente", "calib_neutral", "front", 20, 1.00, "static_origin"));
        segs.add(new Segment("_gap_w", "gap", "walk_loop", "profile_left", 8, 0.90, "reset_walk"));
        segs.add(new Segment("01_polimentos_v2", "01c. Walk Sincronizado (0.0744 blk/t)", "walk_loop", "profile_left", 144, 1.80, "walk"));
        segs.add(new Segment("_gap_r", "gap", "run_loop", "profile_left", 8, 0.60, "reset_walk"));
        segs.add(new Segment("01_polimentos_v2", "01d. Run Sincronizado (0.1559 blk/t)", "run_loop", "profile_left", 96, 1.20, "run"));

        // 2. Jump -> Fall -> Land -> Idle (Perfil Esquerdo + 3/4 Frontal)
        segs.add(new Segment("_gap_j1", "gap", "idle", "profile_left", 10, 2.40, "reset_origin"));
        segs.add(new Segment("02_salto_queda_pouso", "02. Salto: Impulso (jump_start)", "jump_start", "profile_left", 28, 0.35, "jump_arc"));
        segs.add(new Segment("02_salto_queda_pouso", "02. Queda no Ar (fall_loop)", "fall_loop", "profile_left", 36, 0.45, "jump_arc"));
        segs.add(new Segment("02_salto_queda_pouso", "02. Aterrissagem (land)", "land", "profile_left", 32, 0.40, "land_hold"));
        segs.add(new Segment("02_salto_queda_pouso", "02. Recuperacao Idle", "idle", "profile_left", 16, 0.20, "land_hold"));

        segs.add(new Segment("_gap_j2", "gap", "idle", "front_right_3_4", 10, 2.40, "reset_origin"));
        segs.add(new Segment("02_salto_queda_pouso", "02. Salto: Impulso (jump_start)", "jump_start", "front_right_3_4", 28, 0.35, "jump_arc"));
        segs.add(new Segment("02_salto_queda_pouso", "02. Queda no Ar (fall_loop)", "fall_loop", "front_right_3_4", 36, 0.45, "jump_arc"));
        segs.add(new Segment("02_salto_queda_pouso", "02. Aterrissagem (land)", "land", "front_right_3_4", 32, 0.40, "land_hold"));
        segs.add(new Segment("02_salto_queda_pouso", "02. Recuperacao Idle", "idle", "front_right_3_4", 16, 0.20, "land_hold"));

        // 3. Real Water Tank (x=+12, glass side wall at x=+9): water_tread & swim_loop
        segs.add(new Segment("_gap_wt1", "gap", "water_tread", "water_profile", 10, 1.20, "reset_water_tread"));
        segs.add(new Segment("03_agua_nado", "03a. Agua: Flutuacao (water_tread)", "water_tread", "water_profile", 96, 1.20, "water_tread"));
        segs.add(new Segment("03_agua_nado", "03a. Agua: Flutuacao (water_tread)", "water_tread", "water_3_4", 96, 1.20, "water_tread"));

        segs.add(new Segment("_gap_sw1", "gap", "swim_loop", "water_profile", 10, 0.80, "reset_swim"));
        segs.add(new Segment("03_agua_nado", "03b. Agua: Nado Horizontal (swim_loop)", "swim_loop", "water_profile", 96, 1.20, "swim_move"));
        segs.add(new Segment("_gap_sw2", "gap", "swim_loop", "water_3_4", 10, 0.80, "reset_swim"));
        segs.add(new Segment("03_agua_nado", "03b. Agua: Nado Horizontal (swim_loop)", "swim_loop", "water_3_4", 96, 1.20, "swim_move"));

        // 4. Real Wall Collision Audit (STONE_BRICKS wall at z=-12, face at z=-11.0, entity hitbox stops cleanly at z=-10.70)
        segs.add(new Segment("_gap_wl0", "gap", "walk_loop", "wall_profile", 10, 0.90, "reset_wall_approach"));
        segs.add(new Segment("04_colisao_parede", "04a. Parede: Aproximacao Walk -> Contato", "walk_loop", "wall_profile", 60, 0.75, "wall_walk"));
        segs.add(new Segment("04_colisao_parede", "04b. Parede: Corrida Contra Bloco (run_loop)", "run_loop", "wall_profile", 48, 0.60, "wall_run"));
        segs.add(new Segment("04_colisao_parede", "04c. Parede: Contencao / Apoio (wall_push)", "wall_push", "wall_profile", 64, 0.80, "wall_hold"));
        segs.add(new Segment("04_colisao_parede", "04d. Parede: Salto Junto a Parede (jump_start)", "jump_start", "wall_profile", 28, 0.35, "wall_jump"));
        segs.add(new Segment("_gap_wl1", "gap", "wall_push", "wall_3_4", 8, 0.80, "reset_wall_contact"));
        segs.add(new Segment("04_colisao_parede", "04e. Parede: Contencao 3/4 Lateral (wall_push)", "wall_push", "wall_3_4", 64, 0.80, "wall_hold"));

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
    private static double jumpAirRealTicks = 0.0;
    private static int jumpSegTickCount = 0;

    private static Path framesDir;
    private static BufferedWriter telemetryWriter;
    private static final ExecutorService PNG_WRITER = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "labd-gatec-png");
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
        framesDir = gameDir.resolve("gatec-qa-frames");
        try {
            Files.createDirectories(framesDir);
            telemetryWriter = Files.newBufferedWriter(gameDir.resolve("gatec_qa_telemetry.jsonl"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed initializing Gate C QA outputs", e);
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
                String worldName = "labd_gatec_qa_" + System.currentTimeMillis();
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

                // 1. Main checkerboard walkway & jump area (x=-8..8, z=-16..8)
                for (int dx = -8; dx <= 8; dx++) {
                    for (int dz = -16; dz <= 8; dz++) {
                        boolean alt = ((dx + dz) & 1) == 0;
                        var blk = alt ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState();
                        overworld.setBlockAndUpdate(new BlockPos(dx, -61, dz), blk);
                        for (int dy = -60; dy <= -54; dy++) {
                            overworld.setBlockAndUpdate(new BlockPos(dx, dy, dz), Blocks.AIR.defaultBlockState());
                        }
                    }
                }

                // 2. Solid STONE_BRICKS Wall at z = -12 (x = -1..+2 so left-profile camera at x=-3.6 NEVER clips into the wall!)
                for (int wx = -1; wx <= 2; wx++) {
                    for (int wy = -60; wy <= -57; wy++) {
                        overworld.setBlockAndUpdate(new BlockPos(wx, wy, -12), Blocks.STONE_BRICKS.defaultBlockState());
                    }
                    // Highlight edge stripe flush on floor right in front of wall (z = -11)
                    overworld.setBlockAndUpdate(new BlockPos(wx, -61, -11), Blocks.POLISHED_DIORITE.defaultBlockState());
                }

                // 3. Above-ground Glass-Walled Real Water Tank centered at x = +16 (x=14..18, z=-6..4, y=-60..-58)
                // Elevated 3 blocks above ground so Profile Left camera at x=11 looks straight through GLASS into real WATER!
                for (int tx = 13; tx <= 19; tx++) {
                    for (int tz = -7; tz <= 5; tz++) {
                        overworld.setBlockAndUpdate(new BlockPos(tx, -61, tz), Blocks.SMOOTH_STONE.defaultBlockState());
                        for (int ty = -60; ty <= -55; ty++) {
                            overworld.setBlockAndUpdate(new BlockPos(tx, ty, tz), Blocks.AIR.defaultBlockState());
                        }
                    }
                }
                for (int ty = -60; ty <= -58; ty++) {
                    for (int tz = -6; tz <= 4; tz++) {
                        // Left observation wall (x = 14) = clear GLASS; right wall (x = 18) = STONE_BRICKS
                        overworld.setBlockAndUpdate(new BlockPos(14, ty, tz), Blocks.GLASS.defaultBlockState());
                        overworld.setBlockAndUpdate(new BlockPos(18, ty, tz), Blocks.STONE_BRICKS.defaultBlockState());
                        for (int tx = 15; tx <= 17; tx++) {
                            if (tz == -6 || tz == 4) {
                                overworld.setBlockAndUpdate(new BlockPos(tx, ty, tz), Blocks.GLASS.defaultBlockState());
                            } else {
                                overworld.setBlockAndUpdate(new BlockPos(tx, ty, tz), Blocks.WATER.defaultBlockState());
                            }
                        }
                    }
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

        if (warmupCounter < WARMUP_TICKS) {
            warmupCounter++;
            positionCamera(mc, clientEnt.position(), "back", false);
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
                case "static_origin" -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(Vec3.ZERO);
                }
                case "reset_origin" -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(Vec3.ZERO);
                    jumpAirRealTicks = 0.0;
                    jumpSegTickCount = 0;
                    if (localT == 0) ent.moveTo(0.5, -60.0, -0.5, 180.0f, 0.0f);
                }
                case "reset_walk" -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(Vec3.ZERO);
                    if (localT == 0) ent.moveTo(0.5, -60.0, 4.5, 180.0f, 0.0f);
                }
                case "walk" -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -WALK_BPT * ANIM_SPEED);
                }
                case "run" -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -RUN_BPT * ANIM_SPEED);
                }
                case "jump_arc" -> {
                    // First 9 slow ticks (~0.11s real) = grounded anticipation crouch; ticks 9..63 = smooth airborne parabola!
                    jumpSegTickCount++;
                    if (jumpSegTickCount <= 9) {
                        ent.setNoGravity(false);
                        ent.setDeltaMovement(Vec3.ZERO);
                    } else {
                        ent.setNoGravity(true);
                        ent.setOnGround(false);
                        double curY = ent.getY();
                        jumpAirRealTicks += ANIM_SPEED;
                        double tR = jumpAirRealTicks;
                        // 55 airborne slow ticks = 13.75 real ticks -> peak ~1.65 blocks, clean touch down at tR=13.75!
                        double targetY = -60.0 + Math.max(0.0, (0.48 * tR) - (0.0349 * tR * tR));
                        ent.setDeltaMovement(0.0, targetY - curY, -0.055 * ANIM_SPEED);
                    }
                }
                case "land_hold" -> {
                    ent.setNoGravity(false);
                    ent.setOnGround(true);
                    ent.setDeltaMovement(Vec3.ZERO);
                    if (ent.getY() > -59.98) ent.moveTo(ent.getX(), -60.0, ent.getZ(), 180.0f, 0.0f);
                }
                case "reset_water_tread" -> {
                    ent.setNoGravity(true);
                    ent.setDeltaMovement(Vec3.ZERO);
                    // Water tank spans y=-60..-58 (surface at y=-57.12). Head at +1.5..+2.0 -> entity y=-58.65 puts surface right at upper chest!
                    if (localT == 0) ent.moveTo(16.5, -58.65, -0.5, 180.0f, 0.0f);
                }
                case "water_tread" -> {
                    ent.setNoGravity(true);
                    ent.setDeltaMovement(Vec3.ZERO);
                }
                case "reset_swim" -> {
                    ent.setNoGravity(true);
                    ent.setDeltaMovement(Vec3.ZERO);
                    if (localT == 0) ent.moveTo(16.5, -59.05, 2.6, 180.0f, 0.0f);
                }
                case "swim_move" -> {
                    ent.setNoGravity(true);
                    double nextZ = Math.max(-4.5, ent.getZ() - (0.14 * ANIM_SPEED));
                    ent.setDeltaMovement(0.0, 0.0, nextZ - ent.getZ());
                }
                case "reset_wall_approach" -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(Vec3.ZERO);
                    jumpSegTickCount = 0;
                    jumpAirRealTicks = 0.0;
                    // Start 0.85 blocks before wall contact (wall face at z=-11.0, hitbox edge stops at z=-10.70)
                    if (localT == 0) ent.moveTo(0.5, -60.0, -9.85, 180.0f, 0.0f);
                }
                case "wall_walk" -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -WALK_BPT * ANIM_SPEED * 1.4);
                }
                case "wall_run" -> {
                    ent.setNoGravity(false);
                    ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -RUN_BPT * ANIM_SPEED);
                }
                case "reset_wall_contact" -> {
                    ent.setNoGravity(false);
                    ent.setOnGround(true);
                    ent.setDeltaMovement(Vec3.ZERO);
                    if (localT == 0) ent.moveTo(0.5, -60.0, -10.70, 180.0f, 0.0f);
                }
                case "wall_hold" -> {
                    ent.setNoGravity(false);
                    ent.setOnGround(true);
                    ent.setDeltaMovement(Vec3.ZERO);
                }
                case "wall_jump" -> {
                    jumpSegTickCount++;
                    if (jumpSegTickCount <= 9) {
                        ent.setNoGravity(false);
                        ent.setDeltaMovement(Vec3.ZERO);
                    } else {
                        ent.setNoGravity(true);
                        double curY = ent.getY();
                        jumpAirRealTicks += ANIM_SPEED;
                        double tR = jumpAirRealTicks;
                        double targetY = -60.0 + Math.max(0.0, (0.42 * tR) - (0.04 * tR * tR));
                        ent.setDeltaMovement(0.0, targetY - curY, 0.0);
                    }
                }
            }
        });

        boolean fixedGroundY = "jump_arc".equals(seg.moveMode) || "land_hold".equals(seg.moveMode) || "wall_jump".equals(seg.moveMode);
        positionCamera(mc, clientEnt.position(), seg.camMode, fixedGroundY);
        capturePending = true;
    }

    private static void positionCamera(Minecraft mc, Vec3 base, String camMode, boolean fixedGroundY) {
        double anchorY = fixedGroundY ? -60.0 : base.y;
        double radius = 4.25;
        double lx = base.x;
        double ly = anchorY + 0.96;
        double lz = base.z;
        double eyeY = anchorY + 1.32;

        if ("water_profile".equals(camMode)) {
            radius = 5.40; // outside x=14 glass wall -> x=11.1, clean view through glass!
            lx = base.x;
            ly = -58.35;
            eyeY = -57.75;
        } else if ("water_3_4".equals(camMode)) {
            radius = 4.60;
            lx = base.x;
            ly = -58.45;
            eyeY = -55.90; // elevated 3/4 view looking cleanly through open water top!
        } else if ("wall_profile".equals(camMode)) {
            radius = 4.10;
            lx = base.x;
            ly = -58.95;
            lz = -10.65; // cleanly in front of wall face (-11.0) and outside narrow wall x=[-1..2]!
            eyeY = -58.60;
        } else if ("wall_3_4".equals(camMode)) {
            radius = 3.90;
            lx = base.x;
            ly = -58.95;
            lz = -10.75;
            eyeY = -58.45;
        } else if (fixedGroundY) {
            radius = 5.45; // generous margin for both ground y=-60 and jump apex head y=-56.3!
            ly = -58.45;
            eyeY = -58.15;
        }

        double cx, cz;
        switch (camMode) {
            case "front" -> { cx = lx; cz = lz - radius; }
            case "back" -> { cx = lx; cz = lz + radius; }
            case "profile_left", "water_profile", "wall_profile" -> { cx = lx - radius; cz = lz; }
            case "wall_3_4" -> {
                // Behind-right 3/4 view so stone wall at z=-12 doesn't block the camera!
                double d = radius * 0.70710678;
                cx = lx - d;
                cz = lz + d;
            }
            case "water_3_4" -> {
                double d = radius * 0.70710678;
                cx = lx - d;
                cz = lz - d;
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
                        "{\"tick\":%d,\"chapter_id\":\"%s\",\"title\":\"%s\",\"clip_key\":\"%s\",\"gecko_anim\":\"%s\",\"ctrl_state\":\"%s\",\"cam\":\"%s\",\"local_tick\":%d,\"seg_ticks\":%d,\"clip_dur_s\":%.2f,\"speed\":%.2f,\"x\":%.3f,\"y\":%.3f,\"z\":%.3f,\"on_ground\":%b,\"in_water\":%b,\"file\":\"%s\"}\n",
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
                        clientEnt.isInWater(),
                        fname
                ));
            } catch (IOException e) {
                LOGGER.warn("Gate C telemetry write error", e);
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
        LOGGER.info("LabD GateC HumanoidQA: Completed all {} ticks cleanly. Stopping client.", TOTAL_TICKS);
        server.execute(() -> server.halt(false));
        mc.execute(mc::stop);
    }
}
