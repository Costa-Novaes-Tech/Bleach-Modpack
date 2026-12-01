package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.appearance.AppearanceClient;
import com.bleachmod.client.gui.BleachGraphicsScreen;
import com.bleachmod.common.appearance.AppearanceCatalog;
import com.bleachmod.common.appearance.AppearanceData;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.quincy.QuincyArrowEntity;
import com.bleachmod.common.quincy.QuincyData;
import com.bleachmod.common.quincy.QuincyTechniqueService;
import com.bleachmod.entity.HollowBossEntity;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;
import com.mojang.logging.LogUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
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
 * Full Onda 3 (3A + 3B) Critical Visual Audit Harness (8 real Oculus + Photon captures):
 *  1) Katana v7 Idle + Restored Waist Scabbard (ZanpakutoSheathLayer on v7) + Skin Layers 3D
 *  2) Katana Guard Stance (katana_guard_idle staying on v7, front-3/4 angle)
 *  3) Dual-Wield Stance (two Zanpakuto in both hand sockets on v7)
 *  4) 2nd Quincy Kit (Sternritter Crimson) HUD + Quincy Bow Aim (quincy_bow_aim) + Crimson Arrow
 *  5) 2nd Quincy Kit Heilig Nova + Blut Lanze crimson Reishi burst in daylight
 *  6) Spiritual Air Flight / Hover on v7 (air_hover_idle)
 *  7) Hollow + Hollow Boss + Iconic NPCs 3D showcase
 *  8) Graphics/Shaders/Camera Menu (O) with the 6th row ("Modelo 3D v7: ON")
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class Onda3bQaBootstrap {
    private static final Logger LOG = LogUtils.getLogger();
    private static int stage = 0;
    private static int waitTicks = 0;
    private static boolean initialized = false;
    private static boolean finished = false;
    private static File outDir;
    private static AppearanceData previewLook;

    private Onda3bQaBootstrap() { }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || finished) return;
        if (FMLEnvironment.production || !Boolean.getBoolean("bleachmod.onda3bQa")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.hasSingleplayerServer()) return;
        if (!BenihimeQaBootstrap.automatedFinished()) return;

        if (!initialized) {
            initialized = true;
            Path repoRoot = findRepoRoot(mc.gameDirectory.toPath());
            outDir = repoRoot.resolve("output").resolve("onda3_full_audit").toFile();
            outDir.mkdirs();

            mc.options.pauseOnLostFocus = false;
            mc.options.renderDistance().set(8);
            mc.options.hideGui = false;
            mc.getToasts().clear();
            ClientVisualConfig.ARTICULATED_HUMANOID.set(true);
            ClientVisualConfig.RPG_CAMERA_MODE.set(ClientVisualConfig.RpgCameraMode.OTS);

            previewLook = new AppearanceData();
            previewLook.applyDefaults(AppearanceCatalog.get(), "shinigami");
            previewLook.setUseVanillaSkin(false);
            previewLook.setSkinLayers3d(true);
            previewLook.setAccSpikyHair(true);
            previewLook.setAccEyepatch(true);
            previewLook.setHairColor(0x1E222E);
            AppearanceClient.preview(mc.player.getUUID(), previewLook);

            stage = 1;
            waitTicks = 25;
            return;
        }

        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        switch (stage) {
            case 1 -> {
                // Scene 1: Katana v7 Idle + Restored Waist Scabbard (empty mouth while held, or sheathed when empty hand!)
                // Put Ryujin Jakka in inventory slot 1 (not held) so full sheathed katana hangs cleanly at waist!
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(-35F, 8F);
                setupShinigami(mc, 0.5, -60.0, 0.5, 0F, 6F, CharacterData.RYUJIN,
                        ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(ModItems.RYUJIN_JAKKA.get()), false, false);
                stage = 2;
                waitTicks = 25;
            }
            case 2 -> {
                grab(mc, "01_katana_sheath_and_idle_v7.png");
                // Scene 2: Katana Guard Stance (katana_guard_idle on v7, front-3/4 angle!)
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                setupShinigami(mc, 0.5, -60.0, 0.5, 0F, 5F, CharacterData.RYUJIN,
                        new ItemStack(ModItems.RYUJIN_JAKKA.get()), ItemStack.EMPTY, ItemStack.EMPTY, true, false);
                stage = 3;
                waitTicks = 6;
            }
            case 3 -> {
                grab(mc, "02_katana_guard_stance_v7.png");
                // Scene 3: Dual-Wield Idle (sword in BOTH hands on v7!)
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                setupShinigami(mc, 0.5, -60.0, 0.5, 0F, 5F, CharacterData.SENBONZAKURA,
                        new ItemStack(ModItems.SENBONZAKURA.get()), new ItemStack(ModItems.BENIHIME.get()), ItemStack.EMPTY, false, false);
                stage = 4;
                waitTicks = 20;
            }
            case 4 -> {
                grab(mc, "03_katana_dual_wield_v7.png");
                // Scene 4: 2nd Quincy Kit (Sternritter Crimson) HUD + Bow Aim (quincy_bow_aim) + Crimson Arrow!
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(-18F, 6F);
                setupQuincyCrimson(mc, 0.5, -60.0, 0.5, 0F, 4F, true, false);
                mc.options.keyUse.setDown(true);
                stage = 5;
                waitTicks = 18;
            }
            case 5 -> {
                grab(mc, "04_quincy_crimson_bow_aim_hud.png");
                mc.options.keyUse.setDown(false);
                // Scene 5: Quincy Crimson Blut Lanze + Heilig Nova burst in daylight!
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 5F);
                setupQuincyCrimson(mc, 0.5, -60.0, 0.5, 0F, 5F, false, true);
                stage = 6;
                waitTicks = 6;
            }
            case 6 -> {
                grab(mc, "05_quincy_crimson_heilig_nova.png");
                // Scene 6: Spiritual Air Flight / Hover on v7 (elevated 3.5 blocks in mid-air!)
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                setupShinigami(mc, 0.5, -56.5, 0.5, 0F, 8F, CharacterData.HYORINMARU,
                        new ItemStack(ModItems.HYORINMARU.get()), ItemStack.EMPTY, ItemStack.EMPTY, false, true);
                stage = 7;
                waitTicks = 22;
            }
            case 7 -> {
                grab(mc, "06_air_flight_hover_v7.png");
                // Scene 7: Hollow + Hollow Boss + Iconic NPCs showcase
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                setupShinigami(mc, 0.5, -60.0, 0.5, 0F, 4F, CharacterData.RYUJIN,
                        ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, false, false);
                spawnCombatLineup(mc);
                stage = 8;
                waitTicks = 28;
            }
            case 8 -> {
                grab(mc, "07_hollow_boss_and_npcs_audit.png");
                // Scene 8: In-game Graphics, Shaders & Camera Menu (O) showing new "Modelo 3D v7: ON" row!
                mc.options.hideGui = false;
                mc.setScreen(new BleachGraphicsScreen());
                stage = 9;
                waitTicks = 20;
            }
            case 9 -> {
                grab(mc, "08_graphics_menu_with_v7_toggle.png");
                mc.setScreen(null);
                AppearanceClient.endPreview();
                LOG.info("Onda3bQa: ALL 8 screenshots saved to {}", outDir.getAbsolutePath());
                finished = true;
                mc.stop();
            }
        }
    }

    private static void setupShinigami(Minecraft mc, double x, double y, double z, float yaw, float pitch,
                                       String identity, ItemStack main, ItemStack off, ItemStack invSword,
                                       boolean guard, boolean flying) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            level.setDayTime(6000);
            level.setWeatherParameters(12000, 0, false, false);
            var p = server.getPlayerList().getPlayer(uuid);
            if (p == null) return;
            p.stopUsingItem();
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = flying;
            p.onUpdateAbilities();
            p.setDeltaMovement(Vec3.ZERO);
            p.setItemSlot(EquipmentSlot.MAINHAND, main.copy());
            p.setItemSlot(EquipmentSlot.OFFHAND, off.copy());
            p.getInventory().setItem(1, invSword.copy());
            PlayerCapability.get(p).ifPresent(d -> {
                d.getCharacter().setRace(Reference.RACE_SHINIGAMI);
                d.getCharacter().bindZanpakuto(identity);
                d.getCharacter().setCarryState(invSword.isEmpty() ? 0 : 1);
                if (guard) d.getGuard().request(level.getGameTime());
                else d.getGuard().release();
                SyncHelper.full(p);
                SyncHelper.appearance(p);
            });
            p.teleportTo(level, x, y, z, yaw, pitch);
            p.setYHeadRot(yaw);
            p.setYBodyRot(yaw);
        });
        mc.player.stopUsingItem();
        mc.player.getAbilities().flying = flying;
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yHeadRot = yaw;
        mc.player.yBodyRot = yaw;
    }

    private static void setupQuincyCrimson(Minecraft mc, double x, double y, double z, float yaw, float pitch,
                                           boolean drawBow, boolean triggerNova) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            level.setDayTime(6000);
            level.setWeatherParameters(12000, 0, false, false);
            var p = server.getPlayerList().getPlayer(uuid);
            if (p == null) return;
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.QUINCY_BOW.get()));
            p.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            p.getInventory().setItem(1, ItemStack.EMPTY);
            p.teleportTo(level, x, y, z, yaw, pitch);
            p.setYHeadRot(yaw);
            p.setYBodyRot(yaw);
            PlayerCapability.get(p).ifPresent(d -> {
                d.getCharacter().setRace(Reference.RACE_QUINCY);
                d.getQuincy().setKitId(QuincyData.KIT_CRIMSON);
                d.getGuard().release();
                d.getStatus().clearCooldowns();
                d.getResources().setCurrentReiatsu(d.getResources().getMaxReiatsu());
                SyncHelper.full(p);
                SyncHelper.appearance(p);
                if (drawBow) {
                    p.startUsingItem(InteractionHand.MAIN_HAND);
                    // Also spawn a crimson Reishi arrow flying cleanly ahead for visual verification
                    QuincyArrowEntity arrow = new QuincyArrowEntity(level, p);
                    arrow.configureBlutLanze();
                    arrow.setPos(x + 0.35, y + 1.45, z + 3.8);
                    arrow.setDeltaMovement(0, 0, 0.25);
                    level.addFreshEntity(arrow);
                }
                if (triggerNova) {
                    p.stopUsingItem();
                    QuincyTechniqueService.executeBlutLanze(p, d);
                    QuincyTechniqueService.executeHeiligNova(p, d);
                }
            });
        });
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yHeadRot = yaw;
        mc.player.yBodyRot = yaw;
        if (drawBow) mc.player.startUsingItem(InteractionHand.MAIN_HAND);
        else mc.player.stopUsingItem();
    }

    private static void spawnCombatLineup(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            ServerLevel level = server.overworld();
            HollowEntity hollow = ModEntities.HOLLOW.get().create(level);
            if (hollow != null) {
                hollow.moveTo(-2.6, -60.0, 6.2, 180F, 0F);
                hollow.setYHeadRot(180F);
                hollow.setYBodyRot(180F);
                hollow.setNoAi(true);
                level.addFreshEntity(hollow);
            }
            HollowBossEntity boss = ModEntities.HOLLOW_BOSS.get().create(level);
            if (boss != null) {
                boss.moveTo(0.8, -60.0, 8.8, 180F, 0F);
                boss.setYHeadRot(180F);
                boss.setYBodyRot(180F);
                boss.setNoAi(true);
                level.addFreshEntity(boss);
            }
            var kenpachiReg = ModEntities.questNpcs().get("kenpachi");
            if (kenpachiReg != null && kenpachiReg.isPresent()) {
                QuestNpcEntity k = kenpachiReg.get().create(level);
                if (k != null) {
                    k.moveTo(3.2, -60.0, 5.6, 180F, 0F);
                    k.setYHeadRot(180F);
                    k.setYBodyRot(180F);
                    k.setNoAi(true);
                    level.addFreshEntity(k);
                }
            }
        });
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(outDir, name, mc.getMainRenderTarget(),
                msg -> LOG.info("Onda3bQa screenshot {} | fps={}", name, mc.getFps()));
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
