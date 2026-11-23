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
import java.util.Locale;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = LabDSpearQaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ForgeQaHarness {
    private static final Logger LOGGER = LoggerFactory.getLogger(ForgeQaHarness.class);
    private static final boolean AUTO_RUN = Boolean.parseBoolean(System.getProperty("labd.spearQa.auto", "true"));
    private static final String QA_VER = System.getProperty("labd.spearQa.version", "v6");
    private static final int C3_EXTRA = ("v9".equals(QA_VER) || "v10".equals(QA_VER) || "v11".equals(QA_VER)) ? 2 : 0;
    private static final int C4_EXTRA = ("v9".equals(QA_VER) || "v10".equals(QA_VER) || "v11".equals(QA_VER)) ? -4 : ("v8".equals(QA_VER) ? 4 : 0);

    private static boolean worldLaunched = false;
    private static boolean scenarioInitialized = false;
    private static boolean finished = false;
    private static boolean capturePending = false;

    private static int qaTick = 0;
    private static UUID entityUuid = null;
    private static String currentPhase = "init";
    private static String currentClip = "guard_idle";
    private static String currentCam = "front_right";

    private static Path framesDir;
    private static BufferedWriter telemetryWriter;

    private static int startupTicks = 0;

    private static void initOutputDirs(Minecraft mc) {
        if (framesDir != null) return;
        Path gameDir = mc.gameDirectory.toPath();
        framesDir = gameDir.resolve("spear-qa-frames");
        try {
            Files.createDirectories(framesDir);
            telemetryWriter = Files.newBufferedWriter(gameDir.resolve("forge_qa_telemetry.jsonl"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create QA output dir", e);
        }
    }

    private static SpearDummyEntity findDummy(ServerLevel level) {
        if (entityUuid == null) return null;
        if (level.getEntity(entityUuid) instanceof SpearDummyEntity e) {
            return e;
        }
        return null;
    }

    private static SpearDummyEntity findClientDummy(Minecraft mc) {
        if (mc.level == null || entityUuid == null) return null;
        for (var e : mc.level.entitiesForRendering()) {
            if (e instanceof SpearDummyEntity d && d.getUUID().equals(entityUuid)) {
                return d;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!AUTO_RUN || finished || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (!worldLaunched && mc.level == null) {
            startupTicks++;
            if (startupTicks == 1 || startupTicks % 40 == 0) {
                LOGGER.info("LabD Spear QA startup tick={} screen={} overlay={}",
                        startupTicks,
                        mc.screen == null ? "null" : mc.screen.getClass().getName(),
                        mc.getOverlay() == null ? "null" : mc.getOverlay().getClass().getName());
            }
            if (mc.getOverlay() == null && mc.screen != null && mc.screen.getClass().getSimpleName().contains("Accessibility")) {
                mc.setScreen(new TitleScreen());
                return;
            }
            if (mc.getOverlay() == null && mc.screen instanceof TitleScreen && startupTicks >= 10) {
                worldLaunched = true;
                String worldName = "labd_spear_qa_" + System.currentTimeMillis();
                LOGGER.info("LabD Spear QA: Creating fresh Superflat world {}", worldName);
                LevelSettings settings = new LevelSettings(
                        worldName,
                        GameType.CREATIVE,
                        false,
                        Difficulty.PEACEFUL,
                        true,
                        new GameRules(),
                        WorldDataConfiguration.DEFAULT
                );
                mc.createWorldOpenFlows().createFreshLevel(
                        worldName,
                        settings,
                        new WorldOptions(0L, false, false),
                        reg -> reg.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(WorldPresets.FLAT)
                                .value()
                                .createWorldDimensions()
                );
            }
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (mc.level == null || mc.player == null || server == null) return;

        ServerLevel overworld = server.overworld();
        if (!scenarioInitialized) {
            scenarioInitialized = true;
            initOutputDirs(mc);
            mc.options.hideGui = true;
            mc.options.fov().set(50);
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

                // Clear floor cleanly; target post will be toggled on ONLY for lateral/3-4 combat shots so front & run views stay 100% unobstructed
                for (int dx = -8; dx <= 8; dx++) {
                    for (int dz = -10; dz <= 6; dz++) {
                        overworld.setBlockAndUpdate(new BlockPos(dx, -61, dz), Blocks.SMOOTH_STONE.defaultBlockState());
                        for (int dy = -60; dy <= -55; dy++) {
                            overworld.setBlockAndUpdate(new BlockPos(dx, dy, dz), Blocks.AIR.defaultBlockState());
                        }
                    }
                }

                SpearDummyEntity dummy = LabDSpearQaMod.SPEAR_DUMMY.get().create(overworld);
                if (dummy != null) {
                    dummy.moveTo(0.5, -60.0, -0.5, 180.0f, 0.0f);
                    dummy.setYBodyRot(180.0f);
                    dummy.setYHeadRot(180.0f);
                    dummy.setClipKey("guard_idle");
                    overworld.addFreshEntity(dummy);
                    entityUuid = dummy.getUUID();
                    LOGGER.info("LabD Spear QA: Spawned SpearDummyEntity {} facing North (-Z)", entityUuid);
                }
            });
            return;
        }

        if (entityUuid == null || mc.screen != null) return;

        // Wait until client actually sees the entity rendered in level before starting tick 0
        if (findClientDummy(mc) == null) return;

        // Advance deterministic QA script
        final int tickNow = qaTick++;
        if (tickNow > 280 + C4_EXTRA) {
            finishAndStop(mc, server);
            return;
        }

        // Update server entity clip + physics + locomotion test
        server.execute(() -> {
            SpearDummyEntity ent = findDummy(overworld);
            if (ent == null) return;

            ent.setYRot(180.0f);
            ent.setYBodyRot(180.0f);
            ent.setYHeadRot(180.0f);

            // Toggle target post ONLY during combat combos (side/3-4 views) so front guard & locomotion never sit behind the pillar
            if (tickNow == 39) {
                overworld.setBlockAndUpdate(new BlockPos(0, -60, -4), Blocks.CRIMSON_PLANKS.defaultBlockState());
                overworld.setBlockAndUpdate(new BlockPos(0, -59, -4), Blocks.GOLD_BLOCK.defaultBlockState());
            } else if (tickNow == 165 + C4_EXTRA) {
                overworld.setBlockAndUpdate(new BlockPos(0, -60, -4), Blocks.AIR.defaultBlockState());
                overworld.setBlockAndUpdate(new BlockPos(0, -59, -4), Blocks.AIR.defaultBlockState());
            }

            if (tickNow < 40) {
                currentPhase = "guard_idle_angles";
                currentClip = "guard_idle";
            } else if (tickNow < 56) {
                currentPhase = "combo_1_thrust";
                currentClip = "combo_1";
            } else if (tickNow < 80) {
                currentPhase = "combo_2_spin_downcut";
                currentClip = "combo_2";
            } else if (tickNow < 96 + C3_EXTRA) {
                currentPhase = "combo_3_rising_cut";
                currentClip = "combo_3";
            } else if (tickNow < 122 + C4_EXTRA) {
                currentPhase = "combo_4_tornado";
                currentClip = "combo_4";
            } else if (tickNow < 151 + C4_EXTRA) {
                currentPhase = "combo_5_overhead_slam";
                currentClip = "combo_5";
            } else if (tickNow < 166 + C4_EXTRA) {
                currentPhase = "post_combo_guard";
                currentClip = "guard_idle";
                ent.moveTo(0.5, -60.0, 1.5, 180.0f, 0.0f);
            } else if (tickNow < 172 + C4_EXTRA) {
                currentPhase = "loco_run_start";
                currentClip = "run_start";
                ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -0.14);
            } else if (tickNow < 188 + C4_EXTRA) {
                currentPhase = "loco_run_loop";
                currentClip = "run_loop";
                ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -0.23);
            } else if (tickNow < 196 + C4_EXTRA) {
                currentPhase = "loco_run_stop";
                currentClip = "run_stop";
                ent.setDeltaMovement(0.0, ent.getDeltaMovement().y, -0.05);
            } else if (tickNow == 196 + C4_EXTRA) {
                currentPhase = "loco_jump_start";
                currentClip = "jump_start";
                ent.setDeltaMovement(0.0, 0.52, -0.04);
                ent.hasImpulse = true;
            } else if (tickNow < 204 + C4_EXTRA) {
                currentPhase = "loco_jump_start";
                currentClip = "jump_start";
            } else if (tickNow < 222 + C4_EXTRA) {
                if (ent.onGround() && ent.getDeltaMovement().y <= 0.0) {
                    currentPhase = "loco_land";
                    currentClip = "land";
                } else {
                    currentPhase = "loco_fall_loop";
                    currentClip = "fall_loop";
                }
            } else if (tickNow < 232 + C4_EXTRA) {
                currentPhase = "loco_land_settle";
                currentClip = "guard_idle";
                ent.setDeltaMovement(Vec3.ZERO);
                ent.moveTo(0.5, -60.0, 0.5, 180.0f, 0.0f);
            } else if (tickNow < 242 + C4_EXTRA) {
                currentPhase = "interrupt_mid_combo2";
                currentClip = "combo_2";
            } else if (tickNow < 262 + C4_EXTRA) {
                currentPhase = "interrupt_recovery_guard";
                currentClip = "guard_idle";
            } else {
                currentPhase = "f5_third_person_check";
                currentClip = "guard_idle";
            }
            ent.setClipKey(currentClip);
        });

        // Position spectator camera cleanly on client around entity with constant standardized framing (FOV=50, R=3.80m)
        SpearDummyEntity clientEnt = findClientDummy(mc);
        if (clientEnt != null && mc.player != null) {
            Vec3 base = clientEnt.position();
            if (tickNow >= 262 + C4_EXTRA) {
                // Separate F5 camera perspective check (own framing, NOT mixed into standardized full-body grid)
                mc.options.setCameraType((tickNow < 271 + C4_EXTRA) ? CameraType.THIRD_PERSON_BACK : CameraType.THIRD_PERSON_FRONT);
                currentCam = (tickNow < 271 + C4_EXTRA) ? "f5_third_person_back" : "f5_third_person_front";
                double fx = base.x;
                double fy = base.y + 0.15;
                double fz = base.z + 1.05;
                mc.player.setPos(fx, fy, fz);
                mc.player.xo = fx; mc.player.yo = fy; mc.player.zo = fz;
                mc.player.setYRot(180.0f);
                mc.player.yRotO = 180.0f;
                mc.player.yHeadRot = 180.0f;
                mc.player.yHeadRotO = 180.0f;
                mc.player.setXRot(8.0f);
                mc.player.xRotO = 8.0f;
            } else {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                double cx, cy, cz;
                double lx = base.x;
                double ly = base.y + 1.00;
                double lz = base.z - 0.35;
                cy = base.y + 1.18;
                if (tickNow >= 10 && tickNow < 20) {
                    currentCam = "front";
                    cx = lx; cz = lz - 3.80;
                } else if ((tickNow >= 20 && tickNow < 30) || (tickNow >= 40 && tickNow < 56) || (tickNow >= 122 + C4_EXTRA && tickNow < 151 + C4_EXTRA) || (tickNow >= 171 + C4_EXTRA && tickNow < 222 + C4_EXTRA)) {
                    currentCam = "profile_left";
                    cx = lx - 3.80; cz = lz;
                } else if (tickNow >= 30 && tickNow < 40) {
                    currentCam = "back";
                    cx = lx; cz = lz + 3.80;
                } else {
                    currentCam = "front_right_3_4";
                    cx = lx + 2.68; cz = lz - 2.68;
                }
                double dx = lx - cx;
                double dy = ly - cy;
                double dz = lz - cz;
                double hdist = Math.hypot(dx, dz);
                float yaw = (float) (Math.atan2(-dx, dz) * 180.0 / Math.PI);
                float pitch = (float) (-Math.atan2(dy, hdist) * 180.0 / Math.PI);
                mc.player.setPos(cx, cy, cz);
                mc.player.setPosRaw(cx, cy, cz);
                mc.player.xo = cx; mc.player.yo = cy; mc.player.zo = cz;
                mc.player.setYRot(yaw);
                mc.player.yRotO = yaw;
                mc.player.setYHeadRot(yaw);
                mc.player.yHeadRotO = yaw;
                mc.player.setXRot(pitch);
                mc.player.xRotO = pitch;
            }
        }
        capturePending = true;
    }

    @SubscribeEvent
    public static void onRenderTickEnd(TickEvent.RenderTickEvent event) {
        if (!AUTO_RUN || finished || !capturePending || event.phase != TickEvent.Phase.END) return;
        capturePending = false;
        Minecraft mc = Minecraft.getInstance();
        SpearDummyEntity clientEnt = findClientDummy(mc);
        if (mc.level == null || clientEnt == null || framesDir == null) return;

        int tickIdx = Math.max(0, qaTick - 1);
        String fname = String.format(Locale.ROOT, "frame_%04d.png", tickIdx);
        Path outPng = framesDir.resolve(fname);

        try (NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            img.writeToFile(outPng);
        } catch (IOException e) {
            LOGGER.warn("Failed writing screenshot {}", fname, e);
        }

        // Inspect live GeckoLib AnimationController state on client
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
                        "{\"tick\":%d,\"phase\":\"%s\",\"clip_key\":\"%s\",\"gecko_anim\":\"%s\",\"ctrl_state\":\"%s\",\"x\":%.3f,\"y\":%.3f,\"z\":%.3f,\"on_ground\":%b,\"cam\":\"%s\",\"file\":\"%s\"}\n",
                        tickIdx, currentPhase, currentClip, activeAnim, ctrlState,
                        clientEnt.getX(), clientEnt.getY(), clientEnt.getZ(),
                        clientEnt.onGround(), currentCam, fname
                ));
            } catch (IOException e) {
                LOGGER.warn("Telemetry write error", e);
            }
        }
    }

    private static void finishAndStop(Minecraft mc, MinecraftServer server) {
        finished = true;
        if (telemetryWriter != null) {
            try {
                telemetryWriter.flush();
                telemetryWriter.close();
            } catch (IOException ignored) {
            }
        }
        LOGGER.info("LabD Spear QA: Completed all 281 ticks cleanly. Stopping client.");
        server.execute(() -> server.halt(false));
        mc.execute(mc::stop);
    }
}
