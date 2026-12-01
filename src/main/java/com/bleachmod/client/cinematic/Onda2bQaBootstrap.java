package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.gui.BleachGraphicsScreen;
import com.bleachmod.client.particle.BleachVfxRenderer;
import com.bleachmod.common.network.s2c.VfxBurstS2C;
import com.bleachmod.common.visual.ReiatsuVfxPalette;
import com.bleachmod.init.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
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
 * Dev-only visual audit harness for Onda 2B (Items 9, 10, 11):
 * Captures 5 real Oculus + Photon screenshots proving:
 *  1) In-game Bleach Graphics, Shaders & Camera Menu (LayoutScreen)
 *  2) Daylight Solar Shockwave Blast (calibrated contrast)
 *  3) Daylight Quincy Reishi Pillar + Benihime Crimson Burst side-by-side
 *  4) Midnight Multi-Palette Explosion Showcase (bloom calibration without wash-out)
 *  5) Third-person RPG OTS Perfect Parry Clash Spark
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class Onda2bQaBootstrap {
    private static final Logger LOG = LogUtils.getLogger();
    private static int stage = 0;
    private static int waitTicks = 0;
    private static boolean initialized = false;
    private static boolean finished = false;
    private static File outDir;

    private Onda2bQaBootstrap() { }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || finished) return;
        if (FMLEnvironment.production || !Boolean.getBoolean("bleachmod.onda2bQa")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.hasSingleplayerServer()) return;
        if (!BenihimeQaBootstrap.automatedFinished()) return;

        if (!initialized) {
            initialized = true;
            Path repoRoot = findRepoRoot(mc.gameDirectory.toPath());
            outDir = repoRoot.resolve("output").resolve("onda2b_audit").toFile();
            outDir.mkdirs();

            mc.options.pauseOnLostFocus = false;
            mc.options.renderDistance().set(8);
            mc.options.hideGui = false;
            ClientVisualConfig.RPG_CAMERA_MODE.set(ClientVisualConfig.RpgCameraMode.OTS);
            ClientVisualConfig.COMBAT_FEEL.set(true);

            stage = 1;
            waitTicks = 30;
            return;
        }

        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        switch (stage) {
            case 1 -> {
                // Scene 1: Open in-game Bleach Graphics, Shaders & Camera Menu
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                setup(mc, 0.5, -60.0, 0.5, 0F, 8F, 6000, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
                mc.setScreen(new BleachGraphicsScreen());
                stage = 2;
                waitTicks = 25;
            }
            case 2 -> {
                grab(mc, "01_graphics_menu_screen.png");
                mc.setScreen(null);
                // Scene 2: Position player first, then trigger daylight Ryujin Solar Shockwave Blast
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                setup(mc, 0.5, -59.0, 0.5, 0F, 6F, 6000, ItemStack.EMPTY);
                stage = 3;
                waitTicks = 15;
            }
            case 3 -> {
                BleachVfxRenderer.clear();
                BleachVfxRenderer.accept(new VfxBurstS2C(
                        ReiatsuVfxPalette.Style.SHOCKWAVE_BLAST, ReiatsuVfxPalette.Palette.RYUJIN_SOLAR,
                        new Vec3(0.5, -59.4, 11.0), 4.6F, 1.35F));
                stage = 4;
                waitTicks = 7;
            }
            case 4 -> {
                grab(mc, "02_vfx_day_ryujin_blast.png");
                // Scene 3: Daylight Quincy Reishi Pillar + Benihime Crimson Burst side-by-side
                BleachVfxRenderer.clear();
                BleachVfxRenderer.accept(new VfxBurstS2C(
                        ReiatsuVfxPalette.Style.REISHI_PILLAR, ReiatsuVfxPalette.Palette.QUINCY_REISHI,
                        new Vec3(-4.0, -60.0, 12.5), 3.4F, 1.30F));
                BleachVfxRenderer.accept(new VfxBurstS2C(
                        ReiatsuVfxPalette.Style.CRIMSON_BURST, ReiatsuVfxPalette.Palette.BENIHIME_CRIMSON,
                        new Vec3(5.0, -59.2, 12.5), 4.0F, 1.35F));
                stage = 5;
                waitTicks = 8;
            }
            case 5 -> {
                grab(mc, "03_vfx_day_quincy_and_benihime.png");
                // Scene 4: Midnight Multi-Palette Showcase (Oculus + Photon night calibration)
                setup(mc, 0.5, -59.0, 0.5, 0F, 5F, 18000, ItemStack.EMPTY);
                stage = 6;
                waitTicks = 25;
            }
            case 6 -> {
                BleachVfxRenderer.clear();
                BleachVfxRenderer.accept(new VfxBurstS2C(
                        ReiatsuVfxPalette.Style.REISHI_PILLAR, ReiatsuVfxPalette.Palette.QUINCY_REISHI,
                        new Vec3(-5.0, -60.0, 13.0), 3.4F, 1.30F));
                BleachVfxRenderer.accept(new VfxBurstS2C(
                        ReiatsuVfxPalette.Style.SHOCKWAVE_BLAST, ReiatsuVfxPalette.Palette.RYUJIN_SOLAR,
                        new Vec3(0.5, -59.2, 13.5), 4.2F, 1.30F));
                BleachVfxRenderer.accept(new VfxBurstS2C(
                        ReiatsuVfxPalette.Style.CRIMSON_BURST, ReiatsuVfxPalette.Palette.BENIHIME_CRIMSON,
                        new Vec3(6.0, -59.2, 13.0), 3.8F, 1.30F));
                stage = 7;
                waitTicks = 8;
            }
            case 7 -> {
                grab(mc, "04_vfx_night_bloom_showcase.png");
                // Scene 5: 3rd-person RPG OTS Perfect Parry Clash Spark
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 6F);
                setup(mc, 0.5, -60.0, 0.5, 0F, 6F, 6000, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
                stage = 8;
                waitTicks = 20;
            }
            case 8 -> {
                BleachVfxRenderer.clear();
                BleachVfxRenderer.accept(new VfxBurstS2C(
                        ReiatsuVfxPalette.Style.PARRY_SPARK, ReiatsuVfxPalette.Palette.PARRY_CLASH,
                        new Vec3(0.5, -58.6, 1.9), 2.1F, 1.35F));
                stage = 9;
                waitTicks = 4;
            }
            case 9 -> {
                grab(mc, "05_vfx_parry_clash_combat.png");
                LOG.info("Onda2bQa: ALL 5 screenshots saved to {}", outDir.getAbsolutePath());
                finished = true;
                mc.stop();
            }
        }
    }

    private static void setup(Minecraft mc, double x, double y, double z, float yaw, float pitch, long dayTime, ItemStack held) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            level.setDayTime(dayTime);
            level.setWeatherParameters(12000, 0, false, false);
            var p = server.getPlayerList().getPlayer(uuid);
            if (p != null) {
                p.setItemSlot(EquipmentSlot.MAINHAND, held.copy());
                p.teleportTo(level, x, y, z, yaw, pitch);
                p.setYHeadRot(yaw);
                p.setYBodyRot(yaw);
            }
        });
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yHeadRot = yaw;
        mc.player.yBodyRot = yaw;
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(outDir, name, mc.getMainRenderTarget(),
                msg -> LOG.info("Onda2bQa screenshot {} | fps={}", name, mc.getFps()));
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
