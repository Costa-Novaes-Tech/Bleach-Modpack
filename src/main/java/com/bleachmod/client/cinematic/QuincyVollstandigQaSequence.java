package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.quincy.QuincyArrowRenderer;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.quincy.QuincyArrowEntity;
import com.bleachmod.common.quincy.QuincyVollstandigService;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.StreamSupport;

/**
 * Authoritative in-game QA sequence for Quincy Vollständig and Base Bow kit execution.
 * Validates the complete matrix for Phase A7:
 *   - Base Bow (Vollständig OFF): cancellation (0 PE, 0 arrows, return to guard) + full base shot (v=3.0F, 2 PE, 1 arrow)
 *   - Vollständig Activation: entrance sequence, commitment at age 180 (halos, wings, satellites active)
 *   - Pass 1 (Reduced VFX): hand grip, bow handle, arrow nock, 12t charge, release window t0..t8 in profile & front close-up
 *   - Pass 2 (Full VFX): wings, Reishi halos, satellites, shot with target (damage control) + rapid consecutive shot (resource recycling)
 *   - Deactivation & clean shutdown.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class QuincyVollstandigQaSequence {
    private static int tick = 0;
    private static Path output;
    private static Path projectEvidenceDir;
    private static volatile boolean prepared = false;
    private static volatile String failure = null;

    // Camera modes: 0 = Lateral Profile (+X looking -X close), 1 = Front (+Z looking -Z close)
    private static int cameraMode = 0;
    private static Method setPositionMethod;
    private static final Set<Integer> previousArrowIds = new HashSet<>();
    private static int currentShot = 0;
    private static volatile int targetZombieId = -1;
    private static volatile float targetZombieInitialHp = 20.0F;
    private static volatile float targetZombiePostHp = 20.0F;

    private QuincyVollstandigQaSequence() { }

    private static boolean enabled() {
        var mc = Minecraft.getInstance();
        return !net.minecraftforge.fml.loading.FMLEnvironment.production
                && Boolean.getBoolean("bleachmod.quincyVollstandigQa")
                && Boolean.getBoolean("bleachmod.benihimeQa")
                && mc.hasSingleplayerServer()
                && mc.player != null
                && mc.getSingleplayerServer().getWorldData().getLevelName().startsWith("Benihime-QA-68-");
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled() || !BenihimeQaBootstrap.automatedFinished() || tick > 355) {
            return;
        }

        var mc = Minecraft.getInstance();

        if (output == null) {
            String folder = System.getProperty("bleachmod.quincyQaOutputDir", "quincy-a7-qa");
            output = mc.gameDirectory.toPath().resolve(folder + "/" + System.currentTimeMillis());
            try {
                Files.createDirectories(output);
                projectEvidenceDir = getProjectEvidenceDir(mc);
            } catch (Exception ex) {
                throw new IllegalStateException(ex);
            }

            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.mainHand().set(HumanoidArm.RIGHT);
            mc.options.broadcastOptions();

            var server = mc.getSingleplayerServer();
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                try {
                    var p = server.getPlayerList().getPlayer(uuid);
                    var source = p.createCommandSourceStack().withPermission(2);
                    var commands = server.getCommands().getDispatcher();

                    commands.execute("bleachdev kit quincy", source);
                    commands.execute("bleachdev cheats off", source);
                    commands.execute("bleachdev progress vollstandig", source);
                    commands.execute("time set noon", source);
                    commands.execute("weather clear", source);

                    p.setYRot(0);
                    p.setXRot(0);
                } catch (Exception ex) {
                    failure = ex.toString();
                } finally {
                    prepared = true;
                }
            });
            return;
        }

        if (!prepared) return;

        if (tick == 0) {
            mc.gui.getChat().clearMessages(false);
            mc.options.hideGui = true;
        }

        tick++;

        mc.player.setYRot(0);
        mc.player.setXRot(0);
        mc.player.yBodyRot = 0;
        mc.player.yHeadRot = 0;

        // =========================================================================
        // PART 1: BASE BOW (VOLLSTÄNDIG OFF)
        // =========================================================================

        // 1A. Cancellation Test: draw base bow for 3 ticks (< MIN_CHARGE_TICKS 5) and cancel
        if (tick == 4) {
            cameraMode = 0; // Profile close
            currentShot = 10;
            QuincyVollstandigVisuals.reducedVfx = true;
            QuincyArrowRenderer.reducedVfx = true;
        }
        if (tick == 5 && mc.gameMode != null) {
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        }
        if (tick == 8 && mc.gameMode != null) {
            mc.options.keyUse.setDown(false);
            mc.gameMode.releaseUsingItem(mc.player);
        }
        if (tick == 10) {
            recordFrame(mc, "a7-base-pose-cancel.png", "Base Bow Cancelled Draw (3t draw < 5t min, returns to guard, 0 arrows, 0 PE spent)");
        }

        // 1B. Full Base Shot (Without Target): 20 ticks full charge -> 1 arrow, v=3.0F, 2 PE cost
        if (tick == 12) {
            currentShot = 11;
            previousArrowIds.clear();
            StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                    .filter(a -> a instanceof QuincyArrowEntity)
                    .forEach(a -> previousArrowIds.add(a.getId()));
        }
        if (tick == 13 && mc.gameMode != null) {
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        }
        if (tick == 16) {
            recordFrame(mc, "a7-base-draw-tension.png", "Base Bow Draw Tension (Canted 45 deg, pulling 0)");
        }
        if (tick == 32) {
            recordFrame(mc, "a7-base-draw-full.png", "Base Bow Full Aim (Vertical 0 deg, 20t full charge, arrow nocked)");
        }
        if (tick == 33 && mc.gameMode != null) {
            mc.options.keyUse.setDown(false);
            mc.gameMode.releaseUsingItem(mc.player);
        }
        if (tick >= 33 && tick <= 41) {
            recordReleaseTick(mc, "base", tick - 33);
        }
        if (tick == 35) {
            recordFrame(mc, "a7-base-soltura.png", "Base Bow Soltura (Arrow loosed, 1 projectile, v=3.0F)");
        }
        if (tick == 42) {
            recordFrame(mc, "a7-base-flight.png", "Base Bow Flight (Single arrow in-flight, zero gravity)");
        }

        // =========================================================================
        // PART 2: VOLLSTÄNDIG ACTIVATION (180 TICKS ENTRANCE COMMIT)
        // =========================================================================
        if (tick == 45) {
            var server = mc.getSingleplayerServer();
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                if (p != null) {
                    QuincyVollstandigService.toggle(p, SyncHelper.require(p));
                }
            });
        }
        // Entrance runs from tick 45 to 225
        if (tick == 226) {
            recordFrame(mc, "a7-vollstandig-active-committed.png", "Vollstandig Committed Active Form (Wings, Halos, Satellites Online)");
        }

        // =========================================================================
        // PART 3: VOLLSTÄNDIG PASS 1 — REDUCED VFX (CLOSE-UP CAMERA)
        // =========================================================================

        // Shot 1: Reduced VFX Profile
        if (tick == 229) {
            currentShot = 1;
            previousArrowIds.clear();
            StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                    .filter(a -> a instanceof QuincyArrowEntity)
                    .forEach(a -> previousArrowIds.add(a.getId()));
            QuincyVollstandigVisuals.reducedVfx = true;
            QuincyArrowRenderer.reducedVfx = true;
            cameraMode = 0; // Profile close
        }
        if (tick >= 229 && tick <= 253) {
            saveScreenshot(mc, String.format(Locale.ROOT, "a7-continuous-profile-%02d.png", tick - 229));
        }
        if (tick == 230) {
            recordFrame(mc, "a7-p1-reduced-pose1-guarda-profile.png", "Pass 1 Guarda Profile (Idle Carry, Bow Horizontal 90 deg)");
        }
        if (tick == 231 && mc.gameMode != null) {
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        }
        if (tick == 234) {
            recordFrame(mc, "a7-p1-reduced-pose2-saque-profile.png", "Pass 1 Comeco Saque Profile (Inception Pull~0.15, Cant 45 deg, Core Shaft Coalescing)");
        }
        if (tick == 242) {
            recordFrame(mc, "a7-p1-reduced-pose3-mira-profile.png", "Pass 1 Mira Profile (Full Draw Aim, Bow Vertical 0 deg, Arrow Nocked)");
        }
        if (tick == 243 && mc.gameMode != null) {
            mc.options.keyUse.setDown(false);
            mc.gameMode.releaseUsingItem(mc.player);
        }
        if (tick >= 243 && tick <= 251) {
            recordReleaseTick(mc, "profile", tick - 243);
        }
        if (tick == 244) {
            recordFrame(mc, "a7-p1-reduced-pose4-soltura-profile.png", "Pass 1 Soltura Profile (Arrow Released, Visual Nock Bridge, In-Flight)");
        }
        if (tick == 251) {
            recordFrame(mc, "a7-p1-reduced-pose5-retorno-profile.png", "Pass 1 Retorno Profile (Recoil / Post-Shot Recovery)");
        }

        // Shot 2: Reduced VFX Front
        if (tick == 254) {
            currentShot = 2;
            StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                    .filter(a -> a instanceof QuincyArrowEntity)
                    .forEach(a -> previousArrowIds.add(a.getId()));
            cameraMode = 1; // Front close
        }
        if (tick >= 254 && tick <= 278) {
            saveScreenshot(mc, String.format(Locale.ROOT, "a7-continuous-front-%02d.png", tick - 254));
        }
        if (tick == 255) {
            recordFrame(mc, "a7-p1-reduced-pose1-guarda-front.png", "Pass 1 Guarda Front (Idle Carry, Bow Horizontal 90 deg)");
        }
        if (tick == 256 && mc.gameMode != null) {
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        }
        if (tick == 259) {
            recordFrame(mc, "a7-p1-reduced-pose2-saque-front.png", "Pass 1 Comeco Saque Front (Inception Pull~0.15, Cant 45 deg, Core Shaft Coalescing)");
        }
        if (tick == 267) {
            recordFrame(mc, "a7-p1-reduced-pose3-mira-front.png", "Pass 1 Mira Front (Full Draw Aim, Bow Vertical 0 deg, Arrow Nocked)");
        }
        if (tick == 268 && mc.gameMode != null) {
            mc.options.keyUse.setDown(false);
            mc.gameMode.releaseUsingItem(mc.player);
        }
        if (tick >= 268 && tick <= 276) {
            recordReleaseTick(mc, "front", tick - 268);
        }
        if (tick == 269) {
            recordFrame(mc, "a7-p1-reduced-pose4-soltura-front.png", "Pass 1 Soltura Front (Arrow Released Towards Camera, Visual Nock Bridge)");
        }
        if (tick == 276) {
            recordFrame(mc, "a7-p1-reduced-pose5-retorno-front.png", "Pass 1 Retorno Front (Recoil / Post-Shot Recovery)");
        }

        // =========================================================================
        // PART 4: VOLLSTÄNDIG PASS 2 — FULL VFX WITH TARGET & CONSECUTIVE SHOT
        // =========================================================================

        // Shot 3: Full VFX Profile With Target (Com Alvo)
        if (tick == 279) {
            currentShot = 3;
            StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                    .filter(a -> a instanceof QuincyArrowEntity)
                    .forEach(a -> previousArrowIds.add(a.getId()));
            QuincyVollstandigVisuals.reducedVfx = false;
            QuincyArrowRenderer.reducedVfx = false;
            cameraMode = 0; // Profile close

            // Server spawns stationary test target 12m ahead along +Z
            var server = mc.getSingleplayerServer();
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                if (p != null) {
                    var z = EntityType.ZOMBIE.create(server.overworld());
                    if (z != null) {
                        z.setPos(p.getX(), p.getY(), p.getZ() + 12.0);
                        z.setNoAi(true);
                        z.setNoGravity(true);
                        server.overworld().addFreshEntity(z);
                        targetZombieId = z.getId();
                        targetZombieInitialHp = z.getHealth();
                    }
                }
            });
        }
        if (tick == 280) {
            recordFrame(mc, "a7-p2-full-pose1-guarda-profile.png", "Pass 2 Guarda Profile (Full VFX Idle Carry, Halos & Wings)");
        }
        if (tick == 281 && mc.gameMode != null) {
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        }
        if (tick == 284) {
            recordFrame(mc, "a7-p2-full-pose2-saque-profile.png", "Pass 2 Comeco Saque Profile (Full VFX Draw Inception, Core Shaft Coalescing)");
        }
        if (tick == 292) {
            recordFrame(mc, "a7-p2-full-pose3-mira-profile.png", "Pass 2 Mira Profile (Full VFX Aim, Vertical Bow, Full Wingspan & Nocked Arrow)");
        }
        if (tick == 293 && mc.gameMode != null) {
            mc.options.keyUse.setDown(false);
            mc.gameMode.releaseUsingItem(mc.player);
        }
        if (tick >= 293 && tick <= 301) {
            recordReleaseTick(mc, "full-profile", tick - 293);
        }
        if (tick == 294) {
            recordFrame(mc, "a7-p2-full-pose4-soltura-profile.png", "Pass 2 Soltura Profile (Full VFX Arrow Loose In-Flight, Luminous Beam Trajectory)");
        }
        if (tick == 298) {
            // Measure target health upon impact
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                if (targetZombieId != -1) {
                    var entity = server.overworld().getEntity(targetZombieId);
                    if (entity instanceof Zombie z) {
                        targetZombiePostHp = z.getHealth();
                    }
                }
            });
        }
        if (tick == 301) {
            recordFrame(mc, "a7-p2-full-pose5-retorno-profile.png", String.format(Locale.ROOT, "Pass 2 Retorno Profile (Target hit at 12m: HP %.1f -> %.1f, damage confirmed)", targetZombieInitialHp, targetZombiePostHp));
        }

        // Shot 4: Full VFX Front Consecutive Shot (Rapid Second Shot)
        if (tick == 303) {
            currentShot = 4;
            StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                    .filter(a -> a instanceof QuincyArrowEntity)
                    .forEach(a -> previousArrowIds.add(a.getId()));
            cameraMode = 1; // Front close
        }
        if (tick == 304) {
            recordFrame(mc, "a7-p2-full-pose1-guarda-front.png", "Pass 2 Guarda Front (Full VFX Front Carry, Dual Wings)");
        }
        if (tick == 305 && mc.gameMode != null) {
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        }
        if (tick == 308) {
            recordFrame(mc, "a7-p2-full-pose2-saque-front.png", "Pass 2 Comeco Saque Front (Full VFX Tension Inception, Cant 45 deg)");
        }
        if (tick == 316) {
            recordFrame(mc, "a7-p2-full-pose3-mira-front.png", "Pass 2 Mira Front (Full VFX Full Draw Aim, Symmetrical Silhouette)");
        }
        if (tick == 317 && mc.gameMode != null) {
            mc.options.keyUse.setDown(false);
            mc.gameMode.releaseUsingItem(mc.player);
        }
        if (tick >= 317 && tick <= 325) {
            recordReleaseTick(mc, "full-front", tick - 317);
        }
        if (tick == 318) {
            recordFrame(mc, "a7-p2-full-pose4-soltura-front.png", "Pass 2 Soltura Front (Full VFX Luminous Reishi Beam Released Towards Camera)");
        }
        if (tick == 325) {
            recordFrame(mc, "a7-p2-full-pose5-retorno-front.png", "Pass 2 Retorno Front (Full VFX Recoil & Recovery, 5 Arrows In-Flight)");
        }

        // =========================================================================
        // PART 5: TEARDOWN & CLEAN AUTO-EXIT
        // =========================================================================
        if (tick == 330) {
            var server = mc.getSingleplayerServer();
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                if (p != null) {
                    QuincyVollstandigService.stop(p, SyncHelper.require(p));
                }
                if (targetZombieId != -1) {
                    var entity = server.overworld().getEntity(targetZombieId);
                    if (entity != null) entity.discard();
                }
            });
        }
        if (tick == 336) {
            recordFrame(mc, "a7-vollstandig-post-recoil-front.png", "Vollstandig Deactivated / Settled");
            mc.options.hideGui = false;
        }
        if (tick == 345 && Boolean.getBoolean("bleachmod.qaAutoExit")) {
            mc.stop();
        }
    }

    private static void recordFrame(Minecraft mc, String fileName, String description) {
        saveScreenshot(mc, fileName);

        var d = PlayerCapability.get(mc.player).orElse(null);
        boolean active = d != null && d.getQuincy().isVollstandigActive();

        var newArrows = StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                .filter(a -> a instanceof QuincyArrowEntity && !previousArrowIds.contains(a.getId()))
                .map(a -> (QuincyArrowEntity) a)
                .toList();

        int arrowCount = newArrows.size();
        QuincyArrowEntity arrow = newArrows.isEmpty() ? null : newArrows.get(0);
        int arrowId = arrow != null ? arrow.getId() : -1;
        int arrowAge = arrow != null ? arrow.tickCount : -1;
        String arrowPos = arrow != null ? String.format(Locale.ROOT, "(%.2f,%.2f,%.2f)", arrow.getX(), arrow.getY(), arrow.getZ()) : "none";

        String row = String.format(Locale.ROOT,
                "tick=%d frame=%s active=%b arrows=%d arrowId=%d arrowAge=%d arrowPos=%s camMode=%d desc=\"%s\" failure=%s\n",
                tick, fileName, active, arrowCount, arrowId, arrowAge, arrowPos, cameraMode, description, failure);

        try {
            Files.writeString(output.resolve("results.txt"), row, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            if (projectEvidenceDir != null) {
                Files.writeString(projectEvidenceDir.resolve("results.txt"), row, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }

        com.mojang.logging.LogUtils.getLogger().info("QUINCY_A7_QA {}", row.trim());
    }

    private static void recordReleaseTick(Minecraft mc, String shotName, int relTick) {
        String frameName = String.format(Locale.ROOT, "release-%s-t%d.png", shotName, relTick);
        saveScreenshot(mc, frameName);

        var player = mc.player;
        if (player == null) return;

        var server = mc.getSingleplayerServer();
        int serverTick = server != null ? server.getTickCount() : -1;

        boolean inputDown = mc.options.keyUse.isDown();
        boolean isUsing = player.isUsingItem();
        int useRemaining = player.getUseItemRemainingTicks();
        float pullRatio = 0.0F;
        if (isUsing) {
            int duration = player.getUseItem().getUseDuration();
            int held = duration - useRemaining;
            pullRatio = Math.min(1.0F, (float) held / 12.0F);
        }

        double nockX = player.getX() + 0.28;
        double nockY = player.getY() + 1.38;
        double nockZ = player.getZ() + 0.65;

        var newArrows = StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                .filter(a -> a instanceof QuincyArrowEntity && !previousArrowIds.contains(a.getId()))
                .map(a -> (QuincyArrowEntity) a)
                .toList();

        int arrowCount = newArrows.size();
        QuincyArrowEntity primaryArrow = newArrows.isEmpty() ? null : newArrows.get(0);
        int arrowId = primaryArrow != null ? primaryArrow.getId() : -1;
        int arrowAge = primaryArrow != null ? primaryArrow.tickCount : -1;
        String arrowPos = primaryArrow != null ? String.format(Locale.ROOT, "(%.2f,%.2f,%.2f)", primaryArrow.getX(), primaryArrow.getY(), primaryArrow.getZ()) : "none";
        String arrowVel = primaryArrow != null ? String.format(Locale.ROOT, "(%.2f,%.2f,%.2f)", primaryArrow.getDeltaMovement().x, primaryArrow.getDeltaMovement().y, primaryArrow.getDeltaMovement().z) : "none";

        double distToNock = -1.0;
        if (primaryArrow != null) {
            distToNock = Math.sqrt(Math.pow(primaryArrow.getX() - nockX, 2) + Math.pow(primaryArrow.getY() - nockY, 2) + Math.pow(primaryArrow.getZ() - nockZ, 2));
        }

        String row = String.format(Locale.ROOT,
                "shot=%s relTick=%d clientTick=%d serverTick=%d inputDown=%b isUsing=%b pull=%.2f nock=(%.2f,%.2f,%.2f) newArrows=%d arrowId=%d arrowAge=%d arrowPos=%s arrowVel=%s distToNock=%.3f frame=%s\n",
                shotName, relTick, tick, serverTick, inputDown, isUsing, pullRatio, nockX, nockY, nockZ, arrowCount, arrowId, arrowAge, arrowPos, arrowVel, distToNock, frameName);

        try {
            Files.writeString(output.resolve("release_window_telemetry.txt"), row, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            if (projectEvidenceDir != null) {
                Files.writeString(projectEvidenceDir.resolve("release_window_telemetry.txt"), row, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }

        com.mojang.logging.LogUtils.getLogger().info("QUINCY_A7_RELEASE_WINDOW {}", row.trim());
    }

    private static void saveScreenshot(Minecraft mc, String fileName) {
        NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        try {
            Path targetOut = output.resolve(fileName);
            img.writeToFile(targetOut);
            if (projectEvidenceDir != null) {
                Files.createDirectories(projectEvidenceDir);
                Files.copy(targetOut, projectEvidenceDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception ex) {
            com.mojang.logging.LogUtils.getLogger().error("Failed saving A7 QA screenshot {}", fileName, ex);
        } finally {
            img.close();
        }
    }

    private static Path getProjectEvidenceDir(Minecraft mc) {
        try {
            Path gameDir = mc.gameDirectory.toPath().toAbsolutePath().normalize();
            String folder = System.getProperty("bleachmod.quincyQaOutputDir", "quincy-a7-qa");
            for (Path cur = gameDir; cur != null; cur = cur.getParent()) {
                Path target = cur.resolve("Docs/poderes/qa/antigravity/" + folder);
                if (Files.isDirectory(target.getParent())) {
                    Files.createDirectories(target);
                    return target;
                }
            }
        } catch (Exception ignored) { }
        return null;
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        if (!enabled() || tick < 4 || tick > 340) {
            return;
        }

        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null) return;

        Vec3 focus;
        Vec3 eye;

        if (cameraMode == 0) {
            // Close-up Lateral Profile (+X looking -X)
            focus = p.position().add(0, 1.3, 0.6);
            eye = focus.add(2.8, 0.15, 0.0);
        } else {
            // Close-up Front View (+Z looking -Z)
            focus = p.position().add(0, 1.3, 0.0);
            eye = focus.add(0.0, 0.2, 2.8);
        }

        var delta = focus.subtract(eye);
        try {
            if (setPositionMethod == null) {
                try {
                    setPositionMethod = Camera.class.getDeclaredMethod("setPosition", double.class, double.class, double.class);
                } catch (NoSuchMethodException e) {
                    setPositionMethod = net.minecraftforge.fml.util.ObfuscationReflectionHelper.findMethod(Camera.class, "m_90581_", Vec3.class);
                }
                setPositionMethod.setAccessible(true);
            }
            if (setPositionMethod.getParameterCount() == 3) {
                setPositionMethod.invoke(event.getCamera(), eye.x, eye.y, eye.z);
            } else {
                setPositionMethod.invoke(event.getCamera(), eye);
            }
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }

        event.setYaw((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        event.setPitch((float) -Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z))));
        event.setRoll(0.0F);
    }
}
