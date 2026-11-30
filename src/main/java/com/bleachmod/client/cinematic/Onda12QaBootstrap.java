package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.particle.BenihimeRenderer;
import com.bleachmod.client.particle.BleachWindEffects;
import com.bleachmod.common.network.s2c.BenihimeFrameS2C;
import com.bleachmod.init.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

import java.io.File;
import java.nio.file.Path;

/**
 * Dev-only visual audit harness for Onda 1 + Onda 2A (rev 2):
 * Runs /fillbiome AFTER chunk teleport so Snowy Blizzard & Desert Sandstorm genuinely fire,
 * uses IronGolem target (survives Peaceful), and captures 9 real Oculus+Photon screenshots
 * including Benihime hair front check, Benihime 3rd-person clearance, and Lock-On reticle.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class Onda12QaBootstrap {
    private static final Logger LOG = LogUtils.getLogger();
    private static int stage = 0;
    private static int waitTicks = 0;
    private static boolean initialized = false;
    private static boolean finished = false;
    private static File outDir;
    private static int qaTargetId = -1;

    private Onda12QaBootstrap() { }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || finished) return;
        if (FMLEnvironment.production || !Boolean.getBoolean("bleachmod.onda12Qa")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.hasSingleplayerServer()) return;
        if (!BenihimeQaBootstrap.automatedFinished()) return;

        if (!initialized) {
            initialized = true;
            Path repoRoot = findRepoRoot(mc.gameDirectory.toPath());
            outDir = repoRoot.resolve("output").resolve("onda1_2a_audit_v2").toFile();
            outDir.mkdirs();

            mc.options.pauseOnLostFocus = false;
            mc.options.renderDistance().set(8);
            mc.options.hideGui = false;
            ClientVisualConfig.ATMOSPHERIC_WIND.set(true);
            ClientVisualConfig.RPG_CAMERA_MODE.set(ClientVisualConfig.RpgCameraMode.OTS);
            ClientVisualConfig.RPG_LOCK_ON.set(true);

            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                server.setDifficulty(Difficulty.NORMAL, true);
                server.overworld().getGameRules().getRule(GameRules.RULE_COMMAND_MODIFICATION_BLOCK_LIMIT).set(500000, server);
                buildArenas(server.overworld());
            });
            stage = 1;
            waitTicks = 45;
            return;
        }

        if (waitTicks > 0) {
            if (stage == 8 && waitTicks == 28 && qaTargetId >= 0) {
                // Lock AFTER teleport packet has arrived so target is within KEEP_RANGE!
                RpgTargetLock.lockForQa(qaTargetId);
            }
            if ((stage == 9 || stage == 10 || stage == 11 || stage == 12) && mc.player != null) {
                Vec3 pos = new Vec3(0.5, -60.0, -6.0);
                Vec3 fwd = Vec3.directionFromRotation(0F, 0F);
                // Proper BenihimeFrameS2C argument order: (owner, kind, origin, end, forward, radius, progress, variant)
                BenihimeRenderer.accept(new BenihimeFrameS2C(mc.player.getId(), BenihimeFrameS2C.QUEEN,
                        pos, pos, fwd, 0F, 0F, 0));
            }
            waitTicks--;
            return;
        }

        switch (stage) {
            case 1 -> {
                // Scene 1: Temperate Rain + subtle extended rain & wind
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = true;
                setup(mc, 0.5, -59.0, 0.5, 0F, 6F, 6000, true, false, ItemStack.EMPTY, "minecraft:plains");
                stage = 2;
                waitTicks = 55;
            }
            case 2 -> {
                grab(mc, "01_temperate_rain_wind.png");
                // Scene 2: Temperate Thunderstorm
                setup(mc, 0.5, -59.0, 0.5, 0F, 6F, 12200, true, true, ItemStack.EMPTY, null);
                stage = 3;
                waitTicks = 55;
            }
            case 3 -> {
                grab(mc, "02_temperate_thunder_gusts.png");
                // Scene 3: Snowy Plains Blizzard (fillbiome applied after teleport when chunks are loaded!)
                setup(mc, 80.5, -59.0, 0.5, 0F, 4F, 6000, true, true, ItemStack.EMPTY, "minecraft:snowy_plains");
                stage = 4;
                waitTicks = 95;
            }
            case 4 -> {
                grab(mc, "03_snow_blizzard.png");
                // Scene 4: Desert Sandstorm — look slightly upwind toward the advancing Haboob Dust Wall!
                double windAngleDeg = Math.toDegrees(com.bleachmod.common.visual.BleachWindModel.windAngle(
                        mc.level.getGameTime() / 20.0, com.bleachmod.common.visual.BleachWindModel.BiomeClimate.DESERT_SANDSTORM));
                // Upwind direction = -windDir -> Minecraft yaw facing (-cos(a), -sin(a))
                float upwindYaw = (float) Math.toDegrees(Math.atan2(Math.cos(Math.toRadians(windAngleDeg)), -Math.sin(Math.toRadians(windAngleDeg))));
                setup(mc, 160.5, -59.0, 8.5, upwindYaw, 4F, 6000, true, true, ItemStack.EMPTY, "minecraft:desert");
                stage = 5;
                waitTicks = 110;
            }
            case 5 -> {
                grab(mc, "04_desert_sandstorm_wall.png");
                // Scene 5: RPG Camera Over-the-Shoulder + Fixed ZanpakutoHud spacing
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 8F);
                setup(mc, 0.5, -60.0, -6.0, 0F, 8F, 6000, false, false, new ItemStack(ModItems.BENIHIME.get()), null);
                stage = 6;
                waitTicks = 45;
            }
            case 6 -> {
                grab(mc, "05_rpg_camera_ots_hud.png");
                // Scene 6: RPG Camera Cave Spring-Arm
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 6F);
                setup(mc, -40.5, -60.0, 4.5, 0F, 6F, 6000, false, false, new ItemStack(ModItems.BENIHIME.get()), null);
                stage = 7;
                waitTicks = 45;
            }
            case 7 -> {
                grab(mc, "06_rpg_camera_cave_springarm.png");
                // Scene 7: Hybrid Lock-On Reticle + Duo Framing on IronGolem (lock fires after teleport!)
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 5F);
                setup(mc, 0.5, -60.0, -35.0, 0F, 5F, 6000, false, false, new ItemStack(ModItems.RYUJIN_JAKKA.get()), null);
                stage = 8;
                waitTicks = 50;
            }
            case 8 -> {
                grab(mc, "07_rpg_lockon_reticle.png");
                RpgTargetLock.clear();
                // Scene 8: Benihime 3rd-person camera clearance (ZERO vertical gray bars!)
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 8F);
                setup(mc, 0.5, -60.0, -6.0, 0F, 8F, 6000, false, false, new ItemStack(ModItems.BENIHIME.get()), null);
                Vec3 pos = new Vec3(0.5, -60.0, -6.0);
                Vec3 fwd = Vec3.directionFromRotation(0F, 0F);
                BenihimeRenderer.beginFollowing(mc.player.getId(), pos, fwd);
                BenihimeRenderer.accept(new BenihimeFrameS2C(mc.player.getId(), BenihimeFrameS2C.QUEEN,
                        pos, pos, fwd, 0F, 0F, 0));
                stage = 9;
                waitTicks = 50;
            }
            case 9 -> {
                grab(mc, "08_benihime_3rdperson_clearance.png");
                // Scene 9a: Benihime front view at t0 (natural gravity-draped hair hugging her body, ZERO antennas!)
                mc.options.hideGui = true;
                RpgCameraController.steerCameraAngles(180F, -10F);
                stage = 10;
                waitTicks = 35;
            }
            case 10 -> {
                grab(mc, "09a_benihime_front_t0.png");
                // Scene 9b: Benihime front view 1.25s later to visually verify fluid continuous hair wave motion!
                stage = 11;
                waitTicks = 25;
            }
            case 11 -> {
                grab(mc, "09b_benihime_front_t1.png");
                // Scene 9c: Benihime 3/4 side profile to verify natural body-hugging drape (zero chest clip, zero forward spears!)
                RpgCameraController.steerCameraAngles(132F, -6F);
                stage = 12;
                waitTicks = 25;
            }
            case 12 -> {
                grab(mc, "09c_benihime_side_profile.png");
                LOG.info("Onda12Qa v2: ALL 11 screenshots saved to {}", outDir.getAbsolutePath());
                finished = true;
                mc.stop();
            }
        }
    }

    private static void buildArenas(ServerLevel level) {
        for (int x = -10; x <= 10; x++) {
            for (int z = 6; z <= 16; z++) {
                if (x >= -4 && x <= 4 && z >= 8 && z <= 14) {
                    level.setBlock(new BlockPos(x, -61, z), Blocks.WATER.defaultBlockState(), 2);
                } else if ((x + z) % 2 == 0) {
                    level.setBlock(new BlockPos(x, -60, z),
                            (x % 3 == 0 ? Blocks.POPPY : Blocks.GRASS).defaultBlockState(), 2);
                }
            }
        }
        placeTree(level, -7, -60, 12, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        placeTree(level, 7, -60, 14, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        placeTree(level, 0, -60, 22, Blocks.OAK_LOG, Blocks.OAK_LEAVES);

        // Snowy arena
        for (int x = 62; x <= 98; x++) {
            for (int z = -12; z <= 32; z++) {
                level.setBlock(new BlockPos(x, -61, z), Blocks.SNOW_BLOCK.defaultBlockState(), 2);
            }
        }
        placeTree(level, 74, -60, 12, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES);
        placeTree(level, 87, -60, 14, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES);

        // Desert arena (wider dunes + sandstone pillars/cacti around all directions for Haboob depth cues!)
        for (int x = 128; x <= 192; x++) {
            for (int z = -24; z <= 40; z++) {
                level.setBlock(new BlockPos(x, -61, z), Blocks.SAND.defaultBlockState(), 2);
                double dist = Math.hypot(x - 160, z - 8);
                if (dist > 11 && dist < 24) {
                    level.setBlock(new BlockPos(x, -60, z), Blocks.SAND.defaultBlockState(), 2);
                }
            }
        }
        int[][] desertLandmarks = {
                {150, 2}, {148, 12}, {154, -4}, {166, 16}, {170, 4}, {144, 6}, {156, 20}
        };
        for (int idx = 0; idx < desertLandmarks.length; idx++) {
            int lx = desertLandmarks[idx][0], lz = desertLandmarks[idx][1];
            int h = 3 + (idx % 3);
            for (int dy = 0; dy < h; dy++) {
                level.setBlock(new BlockPos(lx, -60 + dy, lz),
                        (idx % 2 == 0 ? Blocks.SANDSTONE : Blocks.CUT_SANDSTONE).defaultBlockState(), 2);
            }
        }
        level.setBlock(new BlockPos(156, -60, 12), Blocks.DEAD_BUSH.defaultBlockState(), 2);
        level.setBlock(new BlockPos(152, -60, 6), Blocks.CACTUS.defaultBlockState(), 2);
        level.setBlock(new BlockPos(152, -59, 6), Blocks.CACTUS.defaultBlockState(), 2);
        level.setBlock(new BlockPos(164, -60, 14), Blocks.CACTUS.defaultBlockState(), 2);
        level.setBlock(new BlockPos(164, -59, 14), Blocks.CACTUS.defaultBlockState(), 2);

        // Cave tunnel
        for (int x = -43; x <= -38; x++) {
            for (int y = -61; y <= -56; y++) {
                for (int z = -2; z <= 18; z++) {
                    boolean interior = (x >= -42 && x <= -39 && y >= -60 && y <= -58 && z >= 0 && z <= 16);
                    level.setBlock(new BlockPos(x, y, z), interior ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2);
                }
            }
        }
        level.setBlock(new BlockPos(-41, -58, 6), Blocks.LANTERN.defaultBlockState(), 2);
        level.setBlock(new BlockPos(-41, -58, 13), Blocks.LANTERN.defaultBlockState(), 2);

        // Lock-On target: IronGolem (never despawns on any difficulty!)
        IronGolem golem = EntityType.IRON_GOLEM.create(level);
        if (golem != null) {
            golem.moveTo(0.5, -60.0, -26.5, 180F, 0F);
            golem.setNoAi(true);
            golem.setPersistenceRequired();
            level.addFreshEntity(golem);
            qaTargetId = golem.getId();
        }
        LOG.info("Onda12Qa v2: arenas built, qaTargetId={}", qaTargetId);
    }

    private static void placeTree(ServerLevel level, int cx, int baseY, int cz,
                                  net.minecraft.world.level.block.Block log, net.minecraft.world.level.block.Block leaves) {
        for (int y = 0; y < 5; y++) level.setBlock(new BlockPos(cx, baseY + y, cz), log.defaultBlockState(), 2);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 3; dy <= 5; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) <= (dy == 5 ? 1 : 3)) {
                        BlockPos lp = new BlockPos(cx + dx, baseY + dy, cz + dz);
                        if (level.getBlockState(lp).isAir()) level.setBlock(lp, leaves.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static void setup(Minecraft mc, double x, double y, double z, float yaw, float pitch,
                              long dayTime, boolean rain, boolean thunder, ItemStack held, String biomeId) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            level.setDayTime(dayTime);
            level.setWeatherParameters(rain ? 0 : 12000, rain ? 12000 : 0, rain, thunder);
            var p = server.getPlayerList().getPlayer(uuid);
            if (p != null) {
                p.setItemSlot(EquipmentSlot.MAINHAND, held.copy());
                p.teleportTo(level, x, y, z, yaw, pitch);
                p.setYHeadRot(yaw);
                p.setYBodyRot(yaw);
            }
            if (biomeId != null) {
                int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
                int res = server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
                        "fillbiome " + (bx - 32) + " -64 " + (bz - 32) + " " + (bx + 32) + " -20 " + (bz + 32) + " " + biomeId);
                LOG.info("Onda12Qa v2 fillbiome {} around ({},{}) -> result={}", biomeId, bx, bz, res);
            }
        });
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yHeadRot = yaw;
        mc.player.yBodyRot = yaw;
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(outDir, name, mc.getMainRenderTarget(),
                msg -> LOG.info("Onda12Qa v2 screenshot {} | fps={} | climate={} blizz={} sand={}",
                        name, mc.getFps(), BleachWindEffects.currentClimate(),
                        String.format("%.2f", BleachWindEffects.blizzardIntensity()),
                        String.format("%.2f", BleachWindEffects.sandstormIntensity())));
    }

    private static Path findRepoRoot(Path gameDir) {
        Path p = gameDir.toAbsolutePath().normalize();
        for (int i = 0; i < 4 && p != null; i++) {
            if (p.resolve("build.gradle").toFile().isFile()) return p;
            p = p.getParent();
        }
        return gameDir;
    }
}
