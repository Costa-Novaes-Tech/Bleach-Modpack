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
 * Gate C.6 Isolated Forge 1.20.1 + GeckoLib 4.8.4 QA Harness (ag_d_gate_c6_humanoid_v7):
 * 1. Rebuilt Lateralized Side-Hip Slide (balanced on left hip + grounded support hand) & Two-Footed Lateral Shunpo!
 * 2. Full Vanilla Armor Fitting Matrix: Iron (Front/3-4/Back/Walk/Run/Crouch/Slide), Diamond (+ Sword), Netherite, Gold & Leather!
 * 3. Vanilla Elytra Fitting: Folded on back (Idle/Back/Crouch) + Spread Open in Flight (elytra_glide)!
 * Gated strictly by -Dlabd.humanoidQa.gateC6=true.
 */
@Mod.EventBusSubscriber(modid = LabDSpearQaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HumanoidGateC6QaHarness {
    private static final Logger LOGGER = LoggerFactory.getLogger(HumanoidGateC6QaHarness.class);
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("labd.humanoidQa.gateC6", "false"));
    private static final double ANIM_SPEED = Double.parseDouble(System.getProperty("labd.humanoidQa.animSpeed", "0.25"));
    private static final int WARMUP_TICKS = 35;

    private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/misc/white.png");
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
            String mode,        // "static", "move_z", "slide_crouch", "shunpo_left", "shunpo_right", "elytra_fly"
            String clipKey,
            String armorKit,    // "none", "iron", "diamond_sword", "netherite", "gold", "leather", "elytra_iron"
            String camMode,
            int lengthTicks,
            double speedBlkPerTick,
            boolean resetPos
    ) {}

    private static final List<Segment> SCHEDULE = buildSchedule();
    private static final int TOTAL_TICKS = computeTotalTicks();

    private static List<Segment> buildSchedule() {
        List<Segment> segs = new ArrayList<>();

        // 1. Rebuilt TRUE 4-Point Grounded Lateralized Side-Hip Slide (Multi-Angle 360 Audit!) + Rebuilt Two-Footed Lateral Shunpo
        segs.add(new Segment("01_slide_lateral_e_shunpo_v7", "01a. Slide Lateral 4-Pontos (3/4 Esquerdo - Apoio Mao/Quadril)", "slide_crouch", "run_loop", "none", "front_left_3_4", 124, 0.1559, true));
        segs.add(new Segment("_gap_slr", "gap", "static", "run_loop", "none", "front_right_3_4", 8, 0.0, true));
        segs.add(new Segment("01_slide_lateral_e_shunpo_v7", "01b. Slide Lateral 4-Pontos (3/4 Direito - Perna Frente)", "slide_crouch", "run_loop", "none", "front_right_3_4", 124, 0.1559, true));
        segs.add(new Segment("_gap_slpl", "gap", "static", "slide_loop", "none", "profile_left", 8, 0.0, true));
        segs.add(new Segment("01_slide_lateral_e_shunpo_v7", "01c. Slide Lateral 4-Pontos (Perfil Esquerdo - Apoio)", "static", "slide_loop", "none", "profile_left", 36, 0.0, true));
        segs.add(new Segment("01_slide_lateral_e_shunpo_v7", "01d. Slide Lateral 4-Pontos (Perfil Direito)", "static", "slide_loop", "none", "profile_right", 36, 0.0, false));
        segs.add(new Segment("01_slide_lateral_e_shunpo_v7", "01e. Slide Lateral 4-Pontos (Frente)", "static", "slide_loop", "none", "front", 32, 0.0, false));
        segs.add(new Segment("_gap_shl", "gap", "static", "idle", "none", "shunpo_wide_x", 8, 0.0, true));
        segs.add(new Segment("01_slide_lateral_e_shunpo_v7", "01f. Shunpo Esquerda Corrigido (2 Pes)", "shunpo_left", "shunpo_launch", "none", "shunpo_wide_x", 60, 0.0, true));
        segs.add(new Segment("_gap_shr", "gap", "static", "idle", "none", "shunpo_wide_x_right", 8, 0.0, true));
        segs.add(new Segment("01_slide_lateral_e_shunpo_v7", "01g. Shunpo Direita Corrigido (2 Pes)", "shunpo_right", "shunpo_launch", "none", "shunpo_wide_x_right", 60, 0.0, true));

        // 2. Vanilla Armor Showcase & Articulation Fitting (Iron, Diamond, Netherite, Gold, Leather!)
        segs.add(new Segment("_gap_ar0", "gap", "static", "idle", "iron", "front", 8, 0.0, true));
        segs.add(new Segment("02_armaduras_vanilla_v7", "02a. Armadura de Ferro (Frente)", "static", "idle", "iron", "front", 28, 0.0, true));
        segs.add(new Segment("02_armaduras_vanilla_v7", "02a. Armadura de Ferro (3/4)", "static", "idle", "iron", "front_right_3_4", 28, 0.0, false));
        segs.add(new Segment("02_armaduras_vanilla_v7", "02a. Armadura de Ferro (Costas)", "static", "idle", "iron", "back", 28, 0.0, false));
        segs.add(new Segment("02_armaduras_vanilla_v7", "02b. Armadura de Ferro: Corrida (Articulacao)", "move_z", "run_loop", "iron", "front_right_3_4", 56, 0.1559, true));
        segs.add(new Segment("02_armaduras_vanilla_v7", "02b. Armadura de Ferro: Agachar", "static", "crouch_idle", "iron", "front_right_3_4", 32, 0.0, true));
        segs.add(new Segment("02_armaduras_vanilla_v7", "02b. Armadura de Ferro: Slide Lateral", "static", "slide_loop", "iron", "front_right_3_4", 36, 0.0, true));
        segs.add(new Segment("02_armaduras_vanilla_v7", "02c. Armadura de Diamante + Espada", "static", "basic_sword_swing", "diamond_sword", "front_right_3_4", 44, 0.0, true));
        segs.add(new Segment("02_armaduras_vanilla_v7", "02d. Armadura de Netherite (3/4)", "static", "idle", "netherite", "front_right_3_4", 32, 0.0, true));
        segs.add(new Segment("02_armaduras_vanilla_v7", "02e. Armadura de Ouro (3/4)", "static", "idle", "gold", "front_right_3_4", 28, 0.0, true));
        segs.add(new Segment("02_armaduras_vanilla_v7", "02f. Armadura de Couro (3/4)", "static", "idle", "leather", "front_right_3_4", 28, 0.0, true));

        // 3. Vanilla Elytra (Folded Back/3-4/Crouch + Spread Open Flight Glide!)
        segs.add(new Segment("_gap_el0", "gap", "static", "idle", "elytra_iron", "back", 8, 0.0, true));
        segs.add(new Segment("03_elytra_vanilla_v7", "03a. Elytra Dobrada (Costas)", "static", "idle", "elytra_iron", "back", 32, 0.0, true));
        segs.add(new Segment("03_elytra_vanilla_v7", "03a. Elytra Dobrada (3/4 Traseiro)", "static", "idle", "elytra_iron", "back_right_3_4", 32, 0.0, false));
        segs.add(new Segment("03_elytra_vanilla_v7", "03a. Elytra Dobrada (Agachado Perfil)", "static", "crouch_idle", "elytra_iron", "profile_right", 32, 0.0, false));
        segs.add(new Segment("_gap_el1", "gap", "elytra_fly", "elytra_glide", "elytra_iron", "back_right_3_4", 8, 0.0, true));
        segs.add(new Segment("03_elytra_vanilla_v7", "03b. Elytra em Voo Aberta (3/4 Traseiro)", "elytra_fly", "elytra_glide", "elytra_iron", "back_right_3_4", 56, 0.14, true));
        segs.add(new Segment("03_elytra_vanilla_v7", "03b. Elytra em Voo Aberta (3/4 Frontal)", "elytra_fly", "elytra_glide", "elytra_iron", "front_right_3_4", 56, 0.14, true));
        segs.add(new Segment("03_elytra_vanilla_v7", "03b. Elytra em Voo Aberta (Perfil)", "elytra_fly", "elytra_glide", "elytra_iron", "profile_right", 48, 0.14, true));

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
        switch (kit) {
            case "iron" -> {
                ent.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                ent.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                ent.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                ent.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            }
            case "diamond_sword" -> {
                ent.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                ent.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                ent.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                ent.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
                ent.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
            }
            case "netherite" -> {
                ent.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
                ent.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                ent.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
                ent.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
            }
            case "gold" -> {
                ent.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
                ent.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
                ent.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.GOLDEN_LEGGINGS));
                ent.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
            }
            case "leather" -> {
                ent.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                ent.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
                ent.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
                ent.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
            }
            case "elytra_iron" -> {
                ent.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                ent.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
                ent.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                ent.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            }
            default -> {
                ent.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                ent.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                ent.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
                ent.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            }
        }
    }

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
    private static String lastKitApplied = "";
    private static boolean lastCapturedVanished = false;

    private static double actorX = 0.5;
    private static double actorY = -60.0;
    private static double actorZ = 2.0;

    private static UUID entityUuid = null;
    private static Path framesDir;
    private static BufferedWriter telemetryWriter;
    private static final ExecutorService PNG_WRITER = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "labd-gatec6-png");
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
        framesDir = gameDir.resolve("gatec6-qa-frames");
        try {
            Files.createDirectories(framesDir);
            telemetryWriter = Files.newBufferedWriter(gameDir.resolve("gatec6_qa_telemetry.jsonl"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed initializing Gate C.6 QA outputs", e);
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
        if (depAlpha > 0.02F) renderWarpStreaks(poseStack, consumer, camPos, shunpoStartPos, depAlpha, a);
        if (arrAlpha > 0.02F) renderWarpStreaks(poseStack, consumer, camPos, shunpoEndPos, arrAlpha, a + 1.7F);
        buffers.endBatch(RenderType.entityTranslucentEmissive(WHITE));
    }

    private static void renderWarpStreaks(PoseStack poseStack, VertexConsumer consumer, Vec3 camPos, Vec3 center, float intensity, float animTick) {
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
            int rgb = s[5] > 0.5F ? 16 : 248;
            int a = (int) ((s[5] > 0.5F ? 220 : 235) * intensity);
            float x0 = (float) (s[0] - rx * halfW), z0 = (float) (s[1] - rz * halfW);
            float x1 = (float) (s[0] + rx * halfW), z1 = (float) (s[1] + rz * halfW);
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
                String worldName = "labd_gatec6_qa_" + System.currentTimeMillis();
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
                        for (int dy = -60; dy <= -52; dy++) {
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
            actorY = -60.0;
            actorZ = 2.0;
        }

        String activeClip = seg.clipKey;
        boolean vanished = false;
        boolean noGravity = false;
        Vec3 camTarget = new Vec3(actorX, actorY, actorZ);
        shunpoFxActive = false;

        if ("move_z".equals(seg.mode)) {
            actorZ -= seg.speedBlkPerTick * ANIM_SPEED;
            camTarget = new Vec3(actorX, actorY, actorZ);
        } else if ("elytra_fly".equals(seg.mode)) {
            noGravity = true;
            actorY = -58.3;
            actorZ -= seg.speedBlkPerTick * ANIM_SPEED;
            camTarget = new Vec3(actorX, actorY + 0.4, actorZ);
        } else if ("slide_crouch".equals(seg.mode)) {
            if (localT < 20) {
                activeClip = "run_loop";
                actorZ -= 0.1559 * ANIM_SPEED;
            } else if (localT < 36) {
                activeClip = "slide_start";
                actorZ -= 0.195 * ANIM_SPEED;
            } else if (localT < 80) {
                activeClip = "slide_loop";
                double u = (localT - 36) / 44.0;
                actorZ -= 0.195 * (1.0 - 0.72 * u) * ANIM_SPEED;
            } else if (localT < 104) {
                activeClip = "slide_exit_crouch";
                double u = (localT - 80) / 24.0;
                actorZ -= 0.05 * (1.0 - u) * ANIM_SPEED;
            } else {
                activeClip = "crouch_idle";
            }
            camTarget = new Vec3(actorX, actorY, actorZ);
        } else if ("shunpo_left".equals(seg.mode) || "shunpo_right".equals(seg.mode)) {
            double dx = "shunpo_left".equals(seg.mode) ? -4.0 : 4.0;
            String arriveClip = "shunpo_left".equals(seg.mode) ? "shunpo_arrive_left" : "shunpo_arrive_right";
            Vec3 sPos = new Vec3(0.5, -60.0, 2.0);
            Vec3 ePos = new Vec3(0.5 + dx, -60.0, 2.0);
            float ageReal = (float) (localT * ANIM_SPEED);
            shunpoStartPos = sPos;
            shunpoEndPos = ePos;
            shunpoAgeRealTicks = ageReal;
            shunpoFxActive = (ageReal >= 0.4F && ageReal <= 7.2F);

            if (ageReal < 1.5F) {
                activeClip = "shunpo_launch";
                actorX = sPos.x; actorZ = sPos.z; vanished = false;
            } else if (ageReal < 4.5F) {
                activeClip = "shunpo_launch";
                actorX = ePos.x; actorZ = ePos.z; vanished = true;
            } else {
                activeClip = arriveClip;
                actorX = ePos.x; actorZ = ePos.z; vanished = false;
            }
            camTarget = sPos.lerp(ePos, 0.62);
        }

        lastCapturedTick = tNow;
        lastCapturedSeg = seg;
        lastCapturedLocalTick = localT;
        lastCapturedSubClip = activeClip;
        lastCapturedVanished = vanished;

        final double fx = actorX, fy = actorY, fz = actorZ;
        final String fClip = activeClip;
        final String fKit = seg.armorKit;
        final boolean fVan = vanished;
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
            ent.setInvisible(fVan);
            ent.setClipKey(fClip);
            if (!fKit.equals(lastKitApplied)) {
                lastKitApplied = fKit;
                equipKit(ent, fKit);
            }
        });
        clientEnt.setInvisible(fVan);

        positionCamera(mc, camTarget, seg.camMode);
        capturePending = true;
    }

    private static void positionCamera(Minecraft mc, Vec3 base, String camMode) {
        double radius = 3.95;
        double lx = base.x;
        double ly = base.y + 0.94;
        double lz = base.z;
        double eyeY = base.y + 1.32;
        double cx, cz;
        switch (camMode) {
            case "front" -> { cx = lx; cz = lz - radius; }
            case "back" -> { cx = lx; cz = lz + radius; }
            case "front_left_3_4" -> {
                double d = radius * 0.70710678;
                cx = lx - d;
                cz = lz - d;
            }
            case "back_right_3_4" -> {
                double d = radius * 0.70710678;
                cx = lx + d;
                cz = lz + d;
                eyeY = base.y + 1.48;
            }
            case "profile_left" -> { cx = lx - radius; cz = lz; }
            case "profile_right" -> { cx = lx + radius; cz = lz; }
            case "shunpo_wide_x" -> {
                cx = lx + 0.6;
                cz = lz - 4.7;
                eyeY = base.y + 1.65;
            }
            case "shunpo_wide_x_right" -> {
                cx = lx - 0.6;
                cz = lz - 4.7;
                eyeY = base.y + 1.65;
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
                        "{\"tick\":%d,\"chapter_id\":\"%s\",\"title\":\"%s\",\"mode\":\"%s\",\"clip_key\":\"%s\",\"kit\":\"%s\",\"gecko_anim\":\"%s\",\"vanished\":%s,\"cam\":\"%s\",\"local_tick\":%d,\"seg_ticks\":%d,\"speed\":%.2f,\"file\":\"%s\"}\n",
                        lastCapturedTick, lastCapturedSeg.chapterId, lastCapturedSeg.title, lastCapturedSeg.mode,
                        lastCapturedSubClip, lastCapturedSeg.armorKit, activeAnim, lastCapturedVanished, lastCapturedSeg.camMode,
                        lastCapturedLocalTick, lastCapturedSeg.lengthTicks, ANIM_SPEED, fname
                ));
            } catch (IOException e) {
                LOGGER.warn("Gate C.6 telemetry write error", e);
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
            LOGGER.info("LabD GateC6 HumanoidQA: PNG_WRITER flushed cleanly={}", done);
        } catch (InterruptedException ignored) {
        }
        if (telemetryWriter != null) {
            try {
                telemetryWriter.flush();
                telemetryWriter.close();
            } catch (IOException ignored) {
            }
        }
        LOGGER.info("LabD GateC6 HumanoidQA: Completed all {} ticks cleanly. Stopping client.", TOTAL_TICKS);
        server.execute(() -> server.halt(false));
        mc.execute(mc::stop);
    }
}
