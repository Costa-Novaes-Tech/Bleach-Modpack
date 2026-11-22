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
 * Gate D Isolated Forge 1.20.1 + GeckoLib 4.8.4 QA Harness (`ag_d_gate_d_spear_humanoid_v1`):
 *   1. Armed Shinigami Yari Spear Guard (360) + Armed Walk / Run Chain / Jump-Fall-Land!
 *   2. Full 5-Hit Martial Spear Combo (Thrust, Sweep Cut, Rising Cut, 360 Tornado, Overhead Slam) in 3/4 & Profile!
 *   3. Cross-Gate Verification: Armed Spear + Vanilla Iron Armor!
 * Gated strictly by -Dlabd.humanoidQa.gateD=true.
 */
@Mod.EventBusSubscriber(modid = LabDSpearQaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HumanoidGateDQaHarness {
    private static final Logger LOGGER = LoggerFactory.getLogger(HumanoidGateDQaHarness.class);
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("labd.humanoidQa.gateD", "false"));
    private static final double ANIM_SPEED = Double.parseDouble(System.getProperty("labd.humanoidQa.animSpeed", "0.25"));
    private static final int WARMUP_TICKS = 35;

    private record Segment(
            String chapterId,
            String title,
            String mode,       // "static", "move_z", "run_chain", "jump_arc"
            String clipKey,
            String armorKit,   // "none", "iron"
            String camMode,    // "front", "front_right_3_4", "front_left_3_4", "profile_right", "profile_left", "back_right_3_4"
            int lengthTicks,
            double speedBlkPerTick,
            boolean resetPos
    ) {}

    private static final List<Segment> SCHEDULE = buildSchedule();
    private static final int TOTAL_TICKS = computeTotalTicks();

    private static List<Segment> buildSchedule() {
        List<Segment> segs = new ArrayList<>();

        // 1. Guard 360 + Armed Locomotion (Walk, Run Chain, Jump/Fall/Land)
        segs.add(new Segment("01_lanca_guarda_e_locomocao_d1", "01a. Guarda Armada com Lanca (3/4 Direito)", "static", "spear_guard_idle", "none", "front_right_3_4", 36, 0.0, true));
        segs.add(new Segment("01_lanca_guarda_e_locomocao_d1", "01a. Guarda Armada com Lanca (3/4 Esquerdo)", "static", "spear_guard_idle", "none", "front_left_3_4", 32, 0.0, false));
        segs.add(new Segment("01_lanca_guarda_e_locomocao_d1", "01a. Guarda Armada com Lanca (Frente)", "static", "spear_guard_idle", "none", "front", 28, 0.0, false));
        segs.add(new Segment("01_lanca_guarda_e_locomocao_d1", "01a. Guarda Armada com Lanca (Perfil)", "static", "spear_guard_idle", "none", "profile_right", 28, 0.0, false));
        segs.add(new Segment("01_lanca_guarda_e_locomocao_d1", "01b. Caminhada Armada (2 Maos FK)", "move_z", "spear_walk_loop", "none", "front_right_3_4", 72, 0.0744, true));
        segs.add(new Segment("_gap_rn", "gap", "static", "spear_guard_idle", "none", "front_right_3_4", 6, 0.0, true));
        segs.add(new Segment("01_lanca_guarda_e_locomocao_d1", "01c. Corrida Armada (Start -> Loop -> Stop)", "run_chain", "spear_run_loop", "none", "front_right_3_4", 104, 0.1559, true));
        segs.add(new Segment("_gap_jp", "gap", "static", "spear_guard_idle", "none", "front_right_3_4", 6, 0.0, true));
        segs.add(new Segment("01_lanca_guarda_e_locomocao_d1", "01d. Salto, Queda e Pouso Armado", "jump_arc", "spear_jump_start", "none", "front_right_3_4", 84, 0.0, true));

        // 2. Full 5-Hit Martial Spear Combo (3/4 Frontal + Profile!)
        segs.add(new Segment("_gap_c1", "gap", "static", "spear_guard_idle", "none", "front_right_3_4", 6, 0.0, true));
        segs.add(new Segment("02_lanca_combo_1_a_5_d1", "02a. Combo 1: Estocada Frontal (3/4)", "static", "spear_combo_1_thrust", "none", "front_right_3_4", 46, 0.0, true));
        segs.add(new Segment("_gap_c1p", "gap", "static", "spear_guard_idle", "none", "profile_right", 6, 0.0, true));
        segs.add(new Segment("02_lanca_combo_1_a_5_d1", "02a. Combo 1: Estocada Frontal (Perfil)", "static", "spear_combo_1_thrust", "none", "profile_right", 46, 0.0, true));
        segs.add(new Segment("02_lanca_combo_1_a_5_d1", "02b. Combo 2: Corte Diagonal Descendente (3/4)", "static", "spear_combo_2_sweep_cut", "none", "front_right_3_4", 54, 0.0, true));
        segs.add(new Segment("02_lanca_combo_1_a_5_d1", "02c. Combo 3: Corte Ascendente em Gancho (3/4)", "static", "spear_combo_3_rising_cut", "none", "front_right_3_4", 54, 0.0, true));
        segs.add(new Segment("02_lanca_combo_1_a_5_d1", "02d. Combo 4: Giro 360 Tornado (3/4)", "static", "spear_combo_4_tornado", "none", "front_right_3_4", 72, 0.0, true));
        segs.add(new Segment("02_lanca_combo_1_a_5_d1", "02e. Combo 5: Golpe Pesado Overhead Slam (3/4)", "static", "spear_combo_5_overhead_slam", "none", "front_right_3_4", 80, 0.0, true));
        segs.add(new Segment("_gap_c5p", "gap", "static", "spear_guard_idle", "none", "profile_right", 6, 0.0, true));
        segs.add(new Segment("02_lanca_combo_1_a_5_d1", "02e. Combo 5: Overhead Slam (Perfil)", "static", "spear_combo_5_overhead_slam", "none", "profile_right", 80, 0.0, true));

        // 3. Cross-Gate Verification: Armed Spear + Vanilla Iron Armor!
        segs.add(new Segment("_gap_ar", "gap", "static", "spear_guard_idle", "iron", "front_right_3_4", 8, 0.0, true));
        segs.add(new Segment("03_lanca_com_armadura_ferro_d1", "03a. Lanca + Armadura Ferro (Guarda 3/4)", "static", "spear_guard_idle", "iron", "front_right_3_4", 36, 0.0, true));
        segs.add(new Segment("03_lanca_com_armadura_ferro_d1", "03b. Lanca + Armadura Ferro (Corrida)", "move_z", "spear_run_loop", "iron", "front_right_3_4", 52, 0.1559, true));
        segs.add(new Segment("03_lanca_com_armadura_ferro_d1", "03c. Lanca + Armadura Ferro (Estocada C1)", "static", "spear_combo_1_thrust", "iron", "front_right_3_4", 46, 0.0, true));
        segs.add(new Segment("03_lanca_com_armadura_ferro_d1", "03d. Lanca + Armadura Ferro (Overhead Slam C5)", "static", "spear_combo_5_overhead_slam", "iron", "front_right_3_4", 80, 0.0, true));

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

    private static void equipKit(HumanoidDummyEntity ent, String kit) {
        ent.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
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

    private static int startupTicks = 0;
    private static int warmupCounter = 0;
    private static int qaTick = 0;
    private static int lastCapturedTick = -1;
    private static Segment lastCapturedSeg = SCHEDULE.get(0);
    private static int lastCapturedLocalTick = 0;
    private static String lastCapturedSubClip = "spear_guard_idle";
    private static String lastKitApplied = "";

    private static double actorX = 0.5;
    private static double actorY = -60.0;
    private static double actorZ = 2.0;

    private static UUID entityUuid = null;
    private static Path framesDir;
    private static BufferedWriter telemetryWriter;
    private static final ExecutorService PNG_WRITER = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "labd-gated-png");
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
            framesDir = gameDir.resolve("gated-qa-frames");
            Files.createDirectories(framesDir);
            telemetryWriter = Files.newBufferedWriter(gameDir.resolve("gated_qa_telemetry.jsonl"), StandardCharsets.UTF_8);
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
            LOGGER.info("[GateDQa] Launching flat world for Gate D Spear Humanoid v1 QA...");
            WorldOptions worldOptions = new WorldOptions(2026112204L, false, false);
            LevelSettings settings = new LevelSettings("labd_gated_qa", GameType.SPECTATOR, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("labd_gated_qa", settings, worldOptions, (registries) -> {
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
            mc.options.fov().set(58);

            server.execute(() -> {
                overworld.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                overworld.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
                overworld.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                overworld.setDayTime(5200);

                for (int x = -14; x <= 14; x++) {
                    for (int z = -22; z <= 14; z++) {
                        boolean dark = ((x + z) & 1) == 0;
                        overworld.setBlockAndUpdate(new BlockPos(x, -61, z), dark ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState());
                        for (int y = -60; y <= -54; y++) {
                            overworld.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                        }
                    }
                }
                HumanoidDummyEntity ent = LabDSpearQaMod.HUMANOID_DUMMY.get().create(overworld);
                if (ent != null) {
                    ent.moveTo(0.5, -60.0, 2.0, 180.0f, 0.0f);
                    ent.setYBodyRot(180.0f);
                    ent.setYHeadRot(180.0f);
                    ent.setClipKey("spear_guard_idle");
                    overworld.addFreshEntity(ent);
                    entityUuid = ent.getUUID();
                }
                var sp = server.getPlayerList().getPlayers().isEmpty() ? null : server.getPlayerList().getPlayers().get(0);
                if (sp != null) {
                    sp.setGameMode(GameType.SPECTATOR);
                    sp.teleportTo(overworld, 3.6, -59.5, -1.6, 45.0f, 10.0f);
                }
            });
            return;
        }

        if (warmupCounter < WARMUP_TICKS) {
            warmupCounter++;
            return;
        }

        HumanoidDummyEntity clientEnt = findClientDummy(mc);
        if (clientEnt == null) return;

        if (qaTick >= TOTAL_TICKS) {
            finished = true;
            LOGGER.info("[GateDQa] Capture complete ({} ticks). Flushing PNGs and exiting...", qaTick);
            PNG_WRITER.shutdown();
            try {
                PNG_WRITER.awaitTermination(90, TimeUnit.SECONDS);
                if (telemetryWriter != null) telemetryWriter.close();
            } catch (Exception e) {
                LOGGER.error("[GateDQa] Flush error", e);
            }
            mc.stop();
            return;
        }

        int tNow = qaTick++;
        LookupResult lr = lookupTick(tNow);
        Segment seg = lr.seg;
        int localT = lr.localTick;

        if (localT == 0 && seg.resetPos) {
            actorX = 0.5;
            actorY = -60.0;
            actorZ = 2.0;
        }

        String activeClip = seg.clipKey;
        boolean noGravity = false;
        Vec3 camTarget = new Vec3(actorX, actorY, actorZ);

        if ("move_z".equals(seg.mode)) {
            actorZ -= seg.speedBlkPerTick * ANIM_SPEED;
            camTarget = new Vec3(actorX, actorY, actorZ);
        } else if ("run_chain".equals(seg.mode)) {
            if (localT < 24) {
                activeClip = "spear_run_start";
                double u = localT / 24.0;
                actorZ -= seg.speedBlkPerTick * (0.25 + 0.75 * u) * ANIM_SPEED;
            } else if (localT < 76) {
                activeClip = "spear_run_loop";
                actorZ -= seg.speedBlkPerTick * ANIM_SPEED;
            } else {
                activeClip = "spear_run_stop";
                double u = (localT - 76) / 28.0;
                actorZ -= seg.speedBlkPerTick * (1.0 - u) * ANIM_SPEED;
            }
            camTarget = new Vec3(actorX, actorY, actorZ);
        } else if ("jump_arc".equals(seg.mode)) {
            noGravity = true;
            if (localT < 22) {
                activeClip = "spear_jump_start";
                double u = localT / 22.0;
                actorY = -60.0 + 1.15 * Math.sin(u * Math.PI * 0.5);
                actorZ -= 0.08 * ANIM_SPEED;
            } else if (localT < 58) {
                activeClip = "spear_fall_loop";
                double u = (localT - 22) / 36.0;
                actorY = -60.0 + 1.15 * Math.cos(u * Math.PI * 0.5);
                actorZ -= 0.08 * ANIM_SPEED;
            } else {
                activeClip = "spear_land";
                actorY = -60.0;
                noGravity = false;
            }
            camTarget = new Vec3(actorX, -60.0 + (actorY + 60.0) * 0.45, actorZ);
        }

        lastCapturedTick = tNow;
        lastCapturedSeg = seg;
        lastCapturedLocalTick = localT;
        lastCapturedSubClip = activeClip;

        final double fx = actorX, fy = actorY, fz = actorZ;
        final String fClip = activeClip;
        final String fKit = seg.armorKit;
        final boolean fNoGrav = noGravity;
        server.execute(() -> {
            HumanoidDummyEntity ent = findDummy(overworld);
            if (ent == null) return;
            ent.setNoGravity(fNoGrav);
            ent.setPos(fx, fy, fz);
            ent.setYRot(180.0f);
            ent.setYBodyRot(180.0f);
            ent.setYHeadRot(180.0f);
            ent.setDeltaMovement(Vec3.ZERO);
            ent.setClipKey(fClip);
            if (!fKit.equals(lastKitApplied)) {
                lastKitApplied = fKit;
                equipKit(ent, fKit);
            }
        });

        positionCamera(mc, camTarget, seg.camMode);
        capturePending = true;
    }

    private static void positionCamera(Minecraft mc, Vec3 base, String camMode) {
        // Wider radius (4.65 blocks) so the full 3-block Shinigami Yari spear blade & butt stay cleanly framed in every swing!
        double radius = 4.65;
        double lx = base.x;
        double ly = base.y + 1.02;
        double lz = base.z - 0.25;
        double eyeY = base.y + 1.48;
        double cx, cz;
        switch (camMode) {
            case "front" -> { cx = lx; cz = lz - radius; }
            case "front_left_3_4" -> {
                double d = radius * 0.70710678;
                cx = lx - d;
                cz = lz - d;
            }
            case "profile_left" -> { cx = lx - radius; cz = lz; }
            case "profile_right" -> { cx = lx + radius; cz = lz; }
            default -> { // front_right_3_4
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

        String animName = "none";
        var mgr = clientEnt.getAnimatableInstanceCache().getManagerForId(clientEnt.getId());
        if (mgr != null) {
            AnimationController<?> ctrl = mgr.getAnimationControllers().get("humanoid_state_controller");
            if (ctrl != null && ctrl.getCurrentAnimation() != null && ctrl.getCurrentAnimation().animation() != null) {
                animName = ctrl.getCurrentAnimation().animation().name();
            }
        }

        String fname = String.format(Locale.ROOT, "frame_%04d.png", lastCapturedTick);
        Path outFile = framesDir.resolve(fname);
        NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        PNG_WRITER.submit(() -> {
            try (img) {
                img.writeToFile(outFile);
            } catch (IOException e) {
                LOGGER.error("[GateDQa] Failed writing {}", outFile, e);
            }
        });

        try {
            Segment seg = lastCapturedSeg;
            String line = String.format(Locale.ROOT,
                    "{\"tick\":%d,\"file\":\"%s\",\"chapter_id\":\"%s\",\"title\":\"%s\",\"mode\":\"%s\",\"clip_key\":\"%s\",\"kit\":\"%s\",\"cam\":\"%s\",\"local_tick\":%d,\"seg_ticks\":%d,\"speed\":%.3f,\"gecko_anim\":\"%s\",\"y\":%.3f,\"z\":%.3f}\n",
                    lastCapturedTick, fname, seg.chapterId, seg.title.replace("\"", "'"), seg.mode, lastCapturedSubClip, seg.armorKit, seg.camMode,
                    lastCapturedLocalTick, seg.lengthTicks, ANIM_SPEED, animName, clientEnt.getY(), clientEnt.getZ());
            telemetryWriter.write(line);
        } catch (IOException e) {
            LOGGER.error("[GateDQa] Telemetry write error", e);
        }
    }
}
