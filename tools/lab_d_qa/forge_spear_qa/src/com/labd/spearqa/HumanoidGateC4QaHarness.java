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
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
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
 * Gate C.4 Isolated Forge 1.20.1 + GeckoLib 4.8.4 QA Harness (ag_d_gate_c4_humanoid_v5):
 * 1. Rebuilt Eat (Apple) & Drink Potion (Healing Potion) — actual item icon / cork directly at mouth, natural 45-52 deg tilt!
 * 2. Rebuilt Boxer Left-Right 1-2 Punch at shoulder height with high chin guard, big shoulder torque & weight shift!
 * 3. New Unique Shovel Digging (plunge -> scoop & toss dirt) & Hoe Tilling (chop & rake-pull soil)!
 * 4. Rebuilt 2-Move Basic Vanilla Sword Combo: Guard -> Strike 1 (high-right to low-left) -> Counter-Strike 2 (low-left backhand return to Guard)!
 * Gated strictly by -Dlabd.humanoidQa.gateC4=true.
 */
@Mod.EventBusSubscriber(modid = LabDSpearQaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HumanoidGateC4QaHarness {
    private static final Logger LOGGER = LoggerFactory.getLogger(HumanoidGateC4QaHarness.class);
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("labd.humanoidQa.gateC4", "false"));
    private static final double ANIM_SPEED = Double.parseDouble(System.getProperty("labd.humanoidQa.animSpeed", "0.25"));
    private static final int WARMUP_TICKS = 35;

    private record Segment(
            String chapterId,
            String title,
            String clipKey,
            String itemKey,
            String camMode,
            int lengthTicks,
            double clipDurationSec,
            String stageMode,
            double actorZ
    ) {}

    private static final List<Segment> SCHEDULE = buildSchedule();
    private static final int TOTAL_TICKS = computeTotalTicks();

    private static List<Segment> buildSchedule() {
        List<Segment> segs = new ArrayList<>();

        // 1. Rebuilt Eat (Apple icon directly to mouth!) & Drink Potion (Bottle cork at mouth, 48 deg pour!)
        segs.add(new Segment("_gap_eat1", "gap", "hold_item", "apple", "front_right_3_4", 10, 1.60, "open", -0.5));
        segs.add(new Segment("01_comer_beber_v5", "01a. Comer Maca (Item na Boca | 3/4)", "eat", "apple", "front_right_3_4", 112, 1.40, "open", -0.5));
        segs.add(new Segment("_gap_eat2", "gap", "hold_item", "apple", "profile_right", 10, 1.60, "open", -0.5));
        segs.add(new Segment("01_comer_beber_v5", "01a. Comer Maca (Item na Boca | Perfil)", "eat", "apple", "profile_right", 112, 1.40, "open", -0.5));
        segs.add(new Segment("_gap_drk1", "gap", "hold_item", "potion", "front_right_3_4", 10, 1.60, "open", -0.5));
        segs.add(new Segment("01_comer_beber_v5", "01b. Beber Pocao (Frasco 48o na Boca | 3/4)", "drink_potion", "potion", "front_right_3_4", 128, 1.60, "open", -0.5));
        segs.add(new Segment("_gap_drk2", "gap", "hold_item", "potion", "profile_right", 10, 1.60, "open", -0.5));
        segs.add(new Segment("01_comer_beber_v5", "01b. Beber Pocao (Frasco 48o na Boca | Perfil)", "drink_potion", "potion", "profile_right", 128, 1.60, "open", -0.5));

        // 2. Rebuilt Boxer Left-Right 1-2 Punch at shoulder height (with big shoulder & weight shift!)
        segs.add(new Segment("_gap_bx1", "gap", "idle", "empty", "mine_3_4", 10, 2.40, "mine_log", 0.20));
        segs.add(new Segment("02_socar_boxeador_v5", "02a. Boxe Esq-Dir Altura Ombro (vs Tronco)", "punch_bare", "empty", "mine_3_4", 72, 0.72, "mine_log", 0.20));
        segs.add(new Segment("_gap_bx2", "gap", "idle", "empty", "front_right_3_4", 10, 2.40, "open", -0.5));
        segs.add(new Segment("02_socar_boxeador_v5", "02b. Boxe Esq-Dir (3/4 Frontal)", "punch_bare", "empty", "front_right_3_4", 72, 0.72, "open", -0.5));

        // 3. New Unique Shovel Digging (plunge -> scoop & toss) & Hoe Tilling (chop & rake-pull)
        segs.add(new Segment("_gap_sh1", "gap", "hold_item", "shovel", "mine_3_4", 10, 1.60, "dirt_mound", 0.05));
        segs.add(new Segment("03_pa_e_enxada_v5", "03a. Pa Cavar e Arremessar Terra (Shovel)", "dig_shovel", "shovel", "mine_3_4", 84, 0.85, "dirt_mound", 0.05));
        segs.add(new Segment("_gap_ho1", "gap", "hold_item", "hoe", "mine_3_4", 10, 1.60, "farmland_plot", 0.05));
        segs.add(new Segment("03_pa_e_enxada_v5", "03b. Enxada Arar e Puxar Solo (Hoe)", "till_hoe", "hoe", "mine_3_4", 72, 0.65, "farmland_plot", 0.05));

        // 4. Rebuilt 2-Move Basic Vanilla Sword Combo: Guard -> Strike 1 -> Return Counter-Strike 2 -> Guard!
        segs.add(new Segment("_gap_sw0", "gap", "basic_sword_idle", "iron_sword", "front_right_3_4", 10, 1.80, "open", -0.5));
        segs.add(new Segment("04_espada_combo_2_golpes_v5", "04a. Espada 1-2: Guarda -> Golpe 1 (3/4)", "basic_sword_swing", "iron_sword", "front_right_3_4", 39, 0.48, "open", -0.5));
        segs.add(new Segment("04_espada_combo_2_golpes_v5", "04b. Espada 1-2: Contra-Golpe 2 -> Guarda (3/4)", "basic_sword_swing_2", "iron_sword", "front_right_3_4", 46, 0.54, "open", -0.5));
        segs.add(new Segment("_gap_sw1", "gap", "basic_sword_idle", "iron_sword", "profile_right", 10, 1.80, "open", -0.5));
        segs.add(new Segment("04_espada_combo_2_golpes_v5", "04c. Espada 1-2: Golpe 1 (Perfil)", "basic_sword_swing", "iron_sword", "profile_right", 39, 0.48, "open", -0.5));
        segs.add(new Segment("04_espada_combo_2_golpes_v5", "04d. Espada 1-2: Contra-Golpe 2 (Perfil)", "basic_sword_swing_2", "iron_sword", "profile_right", 46, 0.54, "open", -0.5));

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

    private static ItemStack makeStack(String itemKey) {
        return switch (itemKey) {
            case "apple" -> new ItemStack(Items.APPLE);
            case "potion" -> PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.HEALING);
            case "shovel" -> new ItemStack(Items.IRON_SHOVEL);
            case "hoe" -> new ItemStack(Items.IRON_HOE);
            case "iron_sword" -> new ItemStack(Items.IRON_SWORD);
            default -> ItemStack.EMPTY;
        };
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
    private static String lastStageMode = "";
    private static String lastItemKey = "";

    private static UUID entityUuid = null;
    private static Path framesDir;
    private static BufferedWriter telemetryWriter;
    private static final ExecutorService PNG_WRITER = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "labd-gatec4-png");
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
        framesDir = gameDir.resolve("gatec4-qa-frames");
        try {
            Files.createDirectories(framesDir);
            telemetryWriter = Files.newBufferedWriter(gameDir.resolve("gatec4_qa_telemetry.jsonl"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed initializing Gate C.4 QA outputs", e);
        }
    }

    private static void applyStageProps(ServerLevel overworld, String stageMode) {
        if (stageMode.equals(lastStageMode)) return;
        lastStageMode = stageMode;
        for (int px = -1; px <= 1; px++) {
            overworld.setBlockAndUpdate(new BlockPos(px, -60, -2), Blocks.AIR.defaultBlockState());
            overworld.setBlockAndUpdate(new BlockPos(px, -59, -2), Blocks.AIR.defaultBlockState());
        }
        if ("mine_log".equals(stageMode)) {
            overworld.setBlockAndUpdate(new BlockPos(0, -60, -2), Blocks.OAK_LOG.defaultBlockState());
            overworld.setBlockAndUpdate(new BlockPos(0, -59, -2), Blocks.OAK_LOG.defaultBlockState());
        } else if ("dirt_mound".equals(stageMode)) {
            overworld.setBlockAndUpdate(new BlockPos(0, -60, -2), Blocks.GRASS_BLOCK.defaultBlockState());
            overworld.setBlockAndUpdate(new BlockPos(-1, -60, -2), Blocks.DIRT.defaultBlockState());
        } else if ("farmland_plot".equals(stageMode)) {
            overworld.setBlockAndUpdate(new BlockPos(0, -60, -2), Blocks.FARMLAND.defaultBlockState());
            overworld.setBlockAndUpdate(new BlockPos(-1, -60, -2), Blocks.DIRT.defaultBlockState());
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
                String worldName = "labd_gatec4_qa_" + System.currentTimeMillis();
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

                for (int dx = -8; dx <= 8; dx++) {
                    for (int dz = -10; dz <= 8; dz++) {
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
                    dummy.moveTo(0.5, -60.0, -0.5, 180.0f, 0.0f);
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
            positionCamera(mc, clientEnt.position(), "front_right_3_4");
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
            ent.setPos(0.5, -60.0, seg.actorZ);
            ent.setYRot(180.0f);
            ent.setYBodyRot(180.0f);
            ent.setYHeadRot(180.0f);
            ent.setDeltaMovement(Vec3.ZERO);
            ent.setClipKey(seg.clipKey);
            if (!seg.itemKey.equals(lastItemKey)) {
                lastItemKey = seg.itemKey;
                ent.setItemSlot(EquipmentSlot.MAINHAND, makeStack(seg.itemKey));
            }
            applyStageProps(overworld, seg.stageMode);
        });

        positionCamera(mc, new Vec3(0.5, -60.0, seg.actorZ), seg.camMode);
        capturePending = true;
    }

    private static void positionCamera(Minecraft mc, Vec3 base, String camMode) {
        double radius = 3.90;
        double lx = base.x;
        double ly = base.y + 0.98;
        double lz = base.z - 0.15;
        double eyeY = base.y + 1.32;
        double cx, cz;
        switch (camMode) {
            case "front" -> { cx = lx; cz = lz - radius; }
            case "back" -> { cx = lx; cz = lz + radius; }
            case "profile_right" -> { cx = lx + radius; cz = lz; }
            case "mine_3_4" -> {
                lz = -0.80;
                cx = lx + 3.85;
                cz = -0.30;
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
                        "{\"tick\":%d,\"chapter_id\":\"%s\",\"title\":\"%s\",\"clip_key\":\"%s\",\"item\":\"%s\",\"gecko_anim\":\"%s\",\"cam\":\"%s\",\"local_tick\":%d,\"seg_ticks\":%d,\"clip_dur_s\":%.2f,\"speed\":%.2f,\"file\":\"%s\"}\n",
                        lastCapturedTick, lastCapturedSeg.chapterId, lastCapturedSeg.title,
                        lastCapturedSeg.clipKey, lastCapturedSeg.itemKey, activeAnim, lastCapturedSeg.camMode,
                        lastCapturedLocalTick, lastCapturedSeg.lengthTicks, lastCapturedSeg.clipDurationSec,
                        ANIM_SPEED, fname
                ));
            } catch (IOException e) {
                LOGGER.warn("Gate C.4 telemetry write error", e);
            }
        }
    }

    private static void finishAndStop(Minecraft mc, MinecraftServer server) {
        finished = true;
        capturePending = false;
        PNG_WRITER.shutdown();
        try {
            boolean done = PNG_WRITER.awaitTermination(120, TimeUnit.SECONDS);
            LOGGER.info("LabD GateC4 HumanoidQA: PNG_WRITER flushed cleanly={}", done);
        } catch (InterruptedException ignored) {
        }
        if (telemetryWriter != null) {
            try {
                telemetryWriter.flush();
                telemetryWriter.close();
            } catch (IOException ignored) {
            }
        }
        LOGGER.info("LabD GateC4 HumanoidQA: Completed all {} ticks cleanly. Stopping client.", TOTAL_TICKS);
        server.execute(() -> server.halt(false));
        mc.execute(mc::stop);
    }
}
